"""Peças comuns: NBT, estado de bloco, rotação, .schem (Sponge v2), caminhada, luz e física. Só stdlib."""
import gzip, os, struct, zlib

# ---------- NBT ----------
def ler_nbt(d):
    if d[:2] == b'\x1f\x8b': d = gzip.decompress(d)
    p = 0
    num = {1: ('>b', 1), 2: ('>h', 2), 3: ('>i', 4), 4: ('>q', 8), 5: ('>f', 4), 6: ('>d', 8)}
    def nome():
        nonlocal p
        n = struct.unpack_from('>H', d, p)[0]; p += 2 + n
        return d[p - n:p].decode('utf-8', 'replace')
    def val(t):
        nonlocal p
        if t in num:
            f, n = num[t]; p += n
            return struct.unpack_from(f, d, p - n)[0]
        if t == 8: return nome()
        if t == 7:
            n = struct.unpack_from('>i', d, p)[0]; p += 4 + n
            return d[p - n:p]
        if t in (11, 12):
            n = struct.unpack_from('>i', d, p)[0]; p += 4; c, s = {11: ('i', 4), 12: ('q', 8)}[t]
            v = list(struct.unpack_from('>%d%s' % (n, c), d, p)); p += n * s
            return v
        if t == 9:
            e = d[p]; n = struct.unpack_from('>i', d, p + 1)[0]; p += 5
            return [val(e) for _ in range(n)]
        if t == 10:
            o = {}
            while True:
                e = d[p]; p += 1
                if e == 0: return o
                k = nome(); o[k] = val(e)
        raise ValueError('tag %d' % t)
    t = d[0]; p = 1; nome()
    return val(t)

def _txt(s): b = s.encode(); return struct.pack('>H', len(b)) + b
def _val(v):
    """(tipo, bytes). int -> TAG_Int, str -> String, dict -> Compound, list de int -> IntArray, bytes -> ByteArray, list de dict -> List."""
    if isinstance(v, bool): return 1, bytes([v])
    if isinstance(v, Curto): return 2, struct.pack('>h', v)
    if isinstance(v, int): return 3, struct.pack('>i', v)
    if isinstance(v, str): return 8, _txt(v)
    if isinstance(v, (bytes, bytearray)): return 7, struct.pack('>i', len(v)) + bytes(v)
    if isinstance(v, dict): return 10, b''.join(bytes([t]) + _txt(k) + c for k, (t, c) in ((k, _val(x)) for k, x in v.items())) + b'\0'
    if isinstance(v, Lista): return 9, bytes([10]) + struct.pack('>i', len(v)) + b''.join(_val(x)[1] for x in v)
    if isinstance(v, list): return 11, struct.pack('>i', len(v)) + b''.join(struct.pack('>i', x) for x in v)
    raise TypeError(type(v))
class Curto(int): pass
class Lista(list): pass
def escrever_nbt(nome, v): return b'\x0a' + _txt(nome) + _val(v)[1]

# ---------- estado de bloco: 'mod:bloco[a=b,c=d]' ----------
def partir(s):
    if '[' not in s: return s, {}
    n, r = s[:-1].split('[', 1)
    return n, dict(x.split('=') for x in r.split(','))
def juntar(n, p): return n + ('[' + ','.join('%s=%s' % (k, p[k]) for k in sorted(p)) + ']' if p else '')

HOR = ['north', 'east', 'south', 'west']
_TRILHO = {'north_south': 'east_west', 'east_west': 'north_south', 'ascending_north': 'ascending_east', 'ascending_east': 'ascending_south',
           'ascending_south': 'ascending_west', 'ascending_west': 'ascending_north', 'north_east': 'south_east', 'south_east': 'south_west',
           'south_west': 'north_west', 'north_west': 'north_east'}
_cache_giro = {}
def girar_estado(s, r):
    """Gira o estado r quartos de volta no sentido horário visto de cima (norte -> leste)."""
    r %= 4
    if not r or '[' not in s: return s
    if (s, r) in _cache_giro: return _cache_giro[s, r]
    n, p = partir(s); q = dict(p)
    if p.get('facing') in HOR: q['facing'] = HOR[(HOR.index(p['facing']) + r) % 4]
    if r % 2 and p.get('axis') in ('x', 'z'): q['axis'] = 'z' if p['axis'] == 'x' else 'x'
    if r % 2 and p.get('x') in ('true', 'false') and p.get('z') in ('true', 'false'): q['x'], q['z'] = p['z'], p['x']   # viga metálica do Create
    if 'rotation' in p: q['rotation'] = str((int(p['rotation']) + 4 * r) % 16)
    if all(h in p for h in HOR):
        for i, h in enumerate(HOR): q[HOR[(i + r) % 4]] = p[h]
    if p.get('shape') in _TRILHO:
        for _ in range(r): q['shape'] = _TRILHO[q['shape']]
    _cache_giro[s, r] = juntar(n, q)
    return _cache_giro[s, r]
def girar_pos(x, z, X, Z, r):
    for _ in range(r % 4): x, z, X, Z = Z - 1 - z, x, Z, X
    return x, z

# ---------- .schem ----------
def gravar_schem(arq, X, Y, Z, blocos, bes):
    """blocos: lista de estados na ordem y,z,x; bes: lista de (x,y,z,id,dados)."""
    pal = {}
    for s in blocos: pal.setdefault(s, len(pal))
    saida = bytearray()
    for s in blocos:
        v = pal[s]
        while v > 127: saida.append(v & 127 | 128); v >>= 7
        saida.append(v)
    raiz = {'Version': 2, 'DataVersion': 3955, 'Width': Curto(X), 'Height': Curto(Y), 'Length': Curto(Z), 'Offset': [0, 0, 0],
            'PaletteMax': len(pal), 'Palette': pal, 'BlockData': saida,
            'BlockEntities': Lista({'Id': i, 'Pos': [x, y, z], **d} for x, y, z, i, d in bes)}
    with open(arq, 'wb') as f: f.write(gzip.compress(escrever_nbt('Schematic', raiz), 9, mtime=0))
def ler_schem(arq):
    d = ler_nbt(open(arq, 'rb').read()); X, Y, Z = d['Width'], d['Height'], d['Length']
    pal = {i: s for s, i in d['Palette'].items()}; bd = d['BlockData']; out = []; i = 0
    while i < len(bd):
        v = k = 0
        while True:
            c = bd[i]; i += 1; v |= (c & 127) << k; k += 7
            if not c & 128: break
        out.append(pal[v])
    return d, X, Y, Z, out

# ---------- PNG ----------
def ler_png(d):
    """PNG 8 bits (ou paleta/cinza de 1 a 8 bits), sem entrelaçar -> (L, A, lista de (r,g,b,a))."""
    p = 8; idat = b''; plte = b''; trns = b''
    while p < len(d):
        n = struct.unpack_from('>I', d, p)[0]; t = d[p + 4:p + 8]; c = d[p + 8:p + 8 + n]; p += 12 + n
        if t == b'IHDR': L, A, bits, tipo = struct.unpack('>IIBB', c[:10])
        elif t == b'PLTE': plte = c
        elif t == b'tRNS': trns = c
        elif t == b'IDAT': idat += c
    can = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[tipo]; raw = zlib.decompress(idat); lb = (L * can * bits + 7) // 8; bpp = max(1, can * bits // 8)
    ant = bytearray(lb); out = []; q = 0
    for _ in range(A):
        f = raw[q]; ln = bytearray(raw[q + 1:q + 1 + lb]); q += 1 + lb
        for i in range(lb):
            a = ln[i - bpp] if i >= bpp else 0; b = ant[i]; c = ant[i - bpp] if i >= bpp else 0
            if f == 1: ln[i] = ln[i] + a & 255
            elif f == 2: ln[i] = ln[i] + b & 255
            elif f == 3: ln[i] = ln[i] + (a + b) // 2 & 255
            elif f == 4:
                e = a + b - c; pa, pb, pc = abs(e - a), abs(e - b), abs(e - c)
                ln[i] = ln[i] + (a if pa <= pb and pa <= pc else b if pb <= pc else c) & 255
        ant = ln
        if bits < 8: am = [(ln[i * bits // 8] >> (8 - bits - i * bits % 8)) & ((1 << bits) - 1) for i in range(L)]
        elif bits == 16: am = ln[::2]
        else: am = ln
        for x in range(L):
            if tipo == 3:
                k = am[x]; out.append((plte[3 * k], plte[3 * k + 1], plte[3 * k + 2], trns[k] if k < len(trns) else 255))
            elif tipo == 0: k = am[x] * 255 // ((1 << min(bits, 8)) - 1); out.append((k, k, k, 255))
            elif tipo == 2: out.append((am[3 * x], am[3 * x + 1], am[3 * x + 2], 255))
            elif tipo == 4: out.append((am[2 * x],) * 3 + (am[2 * x + 1],))
            else: out.append(tuple(am[4 * x:4 * x + 4]))
    return L, A, out

# ---------- andar ----------
_FLORES = ('tulip', 'poppy', 'dandelion', 'orchid', 'allium', 'azure_bluet', 'daisy', 'cornflower', 'lily_of_the_valley', 'rose_bush', 'peony', 'lilac', 'sunflower', 'sapling')
_PASSA = {'air', 'cave_air', 'light', 'marcador', 'structure_void', 'blocksubstitution', 'fire', 'soul_fire', 'short_grass', 'tall_grass', 'fern', 'large_fern', 'dead_bush', 'sugar_cane', 'vine', 'rail', 'powered_rail', 'lever',
          'redstone_wire', 'tripwire', 'glow_lichen', 'moss_carpet', 'red_mushroom', 'brown_mushroom', 'wheat', 'carrots', 'potatoes', 'beetroots', 'small_amethyst_bud'}
_FIM = ('_torch', '_carpet', '_pressure_plate', '_button', '_sign', '_banner', 'ladder', '_door', '_sapling', '_roots', '_rail')
_ALTO = ('chain', 'end_rod', 'lightning_rod', 'amethyst_cluster', 'flower_pot', 'brewing_stand', 'azalea_bush', 'campfire', 'soul_campfire')
_ap = {}
def nome_curto(s): return s.split('[')[0].split(':')[-1]
def apoio(s):
    """None = dá para atravessar; número = altura do topo em que se pisa (0..1.5) dentro da célula; 9 = nem pisar."""
    if s is None: return None
    if s in _ap: return _ap[s]
    n, p = partir(s); n = n.split(':')[1]; r = 1.0
    if 'trapdoor' in n: r = None if p.get('open') == 'true' or p.get('half') != 'top' else 1.0
    elif n.startswith('potted_') or n == 'flower_pot' or n in _ALTO or 'candle' in n or 'lantern' in n and n != 'sea_lantern' and 'jack' not in n: r = 9.0 if 'campfire' in n else 1.5
    elif n in _PASSA or n == 'torch' or n.endswith(_FIM) or n.endswith('fence_gate') or any(n == f or n.endswith('_' + f) for f in _FLORES): r = None
    elif n in ('water', 'lava', 'powder_snow'): r = 9.0
    elif 'slab' in n: r = .5 if p.get('type') == 'bottom' else 1.0
    elif n.endswith('_seat'): r = .5
    elif n == 'snow': r = None if p.get('layers') == '1' else 1.0
    elif n.endswith('_fence') or n.endswith('_wall') or n == 'vanilla_wall_compat': r = 1.5
    elif n.endswith('_bed'): r = .56
    _ap[s] = r
    return r
_VAZADO = ('glass', 'pane', 'bars', 'window', 'grate', 'leaves', 'ice', 'trapdoor', 'door', 'girder', 'scaffolding', 'cauldron', 'chest', 'bell', 'anvil', 'hopper', 'azalea', 'lectern', 'composter', 'skull', 'cake')
def cubo_cheio(s):
    """Cubo inteiro: segura placa e cerca do lado."""
    if s is None: return False
    n = nome_curto(s)
    return apoio(s) == 1.0 and not any(k in n for k in ('stairs', 'slab', 'pane', 'bars', 'trapdoor', 'girder', 'cauldron', 'chest', 'bell', 'anvil', 'hopper', 'azalea', 'lectern', 'composter', 'skull', 'cake', 'farmland', 'dirt_path'))
def caminhar(estado, inicios, dentro, limite=10 ** 7):
    """Busca em largura a pé: anda 1 bloco, sobe até 1, desce até 3, portas abertas. estado(x,y,z) -> bloco. Devolve {celula dos pés: (distância, anterior)}."""
    livre = lambda x, y, z: apoio(estado(x, y, z)) is None
    def piso(x, y, z):
        a = apoio(estado(x, y - 1, z))
        return None if a is None or a > 1.5 else y - 1 + a
    vis = {}; fila = []
    for c in inicios:
        if c not in vis and livre(*c) and livre(c[0], c[1] + 1, c[2]) and piso(*c) is not None: vis[c] = (0, None); fila.append(c)
    i = 0
    while i < len(fila) and i < limite:
        x, y, z = c = fila[i]; i += 1; h = piso(x, y, z); d = vis[c][0] + 1
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            u, v = x + dx, z + dz
            if not dentro(u, v): continue
            for ny in (y + 1, y, y - 1, y - 2, y - 3):
                if (u, ny, v) in vis: break
                if not (livre(u, ny, v) and livre(u, ny + 1, v)): 
                    if ny <= y: break
                    continue
                q = piso(u, ny, v)
                if q is None: continue
                if q - h > 1.0: continue
                if ny > y and not livre(x, y + 2, z): continue
                if not all(livre(u, k, v) for k in range(ny, y + 2)): break
                vis[u, ny, v] = (d, c); fila.append((u, ny, v)); break
    return vis

# ---------- luz de bloco ----------
_LUZ = {l.split()[0]: int(l.split()[1]) for l in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'luzes.txt'), encoding='utf-8') if l.strip() and l[0] != '#'}
_cl = {}
def luz_emitida(s):
    if s in _cl: return _cl[s]
    n, p = partir(s); r = _LUZ.get(n, 0)
    if n == 'minecraft:light': r = int(p.get('level', 15))
    elif 'candle' in n and p.get('lit') == 'true': r = 3 * int(p.get('candles', 1))
    elif p.get('lit') == 'false': r = 0
    _cl[s] = r
    return r
_co = {}
def custo_luz(s):
    """Quanto a luz perde ao entrar no bloco; 99 = opaco. Escada e laje contam como opacas (pior caso)."""
    if s is None: return 1
    if s in _co: return _co[s]
    n = nome_curto(s); a = apoio(s)
    if a is None or a in (1.5, .56): r = 1
    elif 'leaves' in n or n == 'water' or n.endswith('ice'): r = 2
    elif n != 'tinted_glass' and any(k in n for k in _VAZADO): r = 1
    else: r = 99
    _co[s] = r
    return r
def espalhar(grade, luz, fontes, limites):
    X, Y, Z = limites; fila = [[] for _ in range(16)]
    for c, v in fontes:
        if v > luz.get(c, 0): luz[c] = v; fila[v].append(c)
    for v in range(15, 1, -1):
        for x, y, z in fila[v]:
            if luz.get((x, y, z)) != v: continue
            for q in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)):
                if not (0 <= q[0] < X and 0 <= q[1] < Y and 0 <= q[2] < Z): continue
                w = v - custo_luz(grade.get(q))
                if w > luz.get(q, 0): luz[q] = w; fila[w].append(q)
def calcular_luz(grade, limites):
    luz = {}; espalhar(grade, luz, [(c, luz_emitida(s)) for c, s in grade.items() if luz_emitida(s)], limites)
    return luz
_cn = {}
def piso_de_monstro(s):
    """O topo do bloco sustenta o nascimento de um monstro?"""
    if s in _cn: return _cn[s]
    n, p = partir(s); n = n.split(':')[1]
    if 'slab' in n or 'stairs' in n: r = p.get('type') in ('top', 'double') or p.get('half') == 'top'
    else: r = apoio(s) == 1.0 and not any(k in n for k in _VAZADO) and luz_emitida(s) < 14
    _cn[s] = r
    return r
def lugares_de_monstro(grade, limites):
    """Células de pés onde um monstro de 2 blocos caberia."""
    Y = limites[1]
    for (x, y, z), s in grade.items():
        if y + 2 < Y and piso_de_monstro(s) and apoio(grade.get((x, y + 1, z))) is None and apoio(grade.get((x, y + 2, z))) is None: yield (x, y + 1, z)

# ---------- blocos que caem ou se soltam ao colar ----------
TERRA = ('aether_grass_block', 'aether_dirt', 'grass_block', 'dirt', 'coarse_dirt', 'podzol', 'moss_block', 'farmland', 'rooted_dirt', 'mud', 'mycelium')
_FLOR = ('short_grass', 'tall_grass', 'fern', 'large_fern', 'tulip', 'poppy', 'dandelion', 'orchid', 'allium', 'bluet', 'daisy', 'cornflower', 'lily_of_the_valley', 'rose_bush', 'peony', 'lilac', 'sunflower', 'sapling', 'azalea')
OPOSTO = {'north': (0, 1), 'south': (0, -1), 'east': (-1, 0), 'west': (1, 0)}   # onde está o bloco em que a peça de parede se prende
CAI = ('sand', 'red_sand', 'gravel', 'anvil', 'chipped_anvil', 'damaged_anvil', 'pointed_dripstone')
def solto(grade, c):
    """Motivo pelo qual o bloco em c se soltaria ao receber atualização, ou None."""
    s = grade[c]; n, p = partir(s); n = n.split(':')[1]; x, y, z = c
    tem = lambda q: q in grade and apoio(grade[q]) is not None
    base = grade.get((x, y - 1, z)); nb = partir(base)[0].split(':')[1] if base else None
    if n in CAI or n.endswith('concrete_powder'): return None if tem((x, y - 1, z)) else 'cai'
    if n.startswith('potted') or n.endswith('leaves') or n.endswith('_block'): return None
    if n in ('torch', 'redstone_torch', 'soul_torch', 'candle', 'cake') or n.endswith('_candle') or n.endswith('pressure_plate') or 'rail' == n or n.endswith('_sign') and 'rotation' in p and 'hanging' not in n: return None if tem((x, y - 1, z)) else 'sem chão'
    if n.endswith('lantern') and 'hanging' in p: return None if tem((x, y + (1 if p['hanging'] == 'true' else -1), z)) else 'sem apoio'
    if n.endswith('carpet') and 'floating' not in n: return None if base else 'sem chão'
    if n == 'amethyst_cluster':
        d = {'up': (0, -1, 0), 'down': (0, 1, 0), 'north': (0, 0, 1), 'south': (0, 0, -1), 'east': (-1, 0, 0), 'west': (1, 0, 0)}[p['facing']]
        return None if cubo_cheio(grade.get((x + d[0], y + d[1], z + d[2]))) else 'sem apoio'
    if n == 'lily_pad': return None if nb == 'water' else 'sem água'
    if 'wall_torch' in n or n.endswith('wall_banner') or n.endswith('wall_sign') and 'hanging' not in n or n.endswith('ladder') or n.endswith('button') and p.get('face') == 'wall' or n == 'lever' and p.get('face') == 'wall':
        d = OPOSTO[p['facing']]
        return None if tem((x + d[0], y, z + d[1])) else 'sem parede'
    if n in ('lever',) or n.endswith('button'): return None if tem((x, y + (1 if p.get('face') == 'ceiling' else -1), z)) else 'sem apoio'
    if n.endswith('_door'):
        o = grade.get((x, y + (1 if p['half'] == 'lower' else -1), z))
        if not o or partir(o)[0] != partir(s)[0] or partir(o)[1]['half'] == p['half']: return 'meia porta'
        return None if p['half'] == 'upper' or tem((x, y - 1, z)) else 'sem chão'
    if n.endswith('_bed'):
        k = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}[p['facing']]; k = k if p['part'] == 'foot' else (-k[0], -k[1]); o = grade.get((x + k[0], y, z + k[1]))
        return None if o and partir(o)[0] == partir(s)[0] and partir(o)[1]['part'] != p['part'] else 'meia cama'
    if p.get('half') in ('upper', 'lower') and any(k in n for k in _FLOR):
        o = grade.get((x, y + (1 if p['half'] == 'lower' else -1), z))
        if not o or partir(o)[0] != partir(s)[0] or partir(o)[1].get('half') == p['half']: return 'meia planta'
        if p['half'] == 'upper': return None
    if any(n == k or n.endswith('_' + k) for k in _FLOR): return None if nb in TERRA else 'sem terra'
    if n == 'dead_bush': return None if nb in TERRA or nb and ('terracotta' in nb or 'sand' in nb) else 'sem terra'
    if n in ('red_mushroom', 'brown_mushroom'): return None if tem((x, y - 1, z)) else 'sem chão'
    if n == 'vine':
        ok = p.get('up') == 'true' and tem((x, y + 1, z)) or any(p.get(h) == 'true' and (tem((x + a, y, z + b)) or 'vine' in grade.get((x, y + 1, z), '')) for h, (a, b) in (('north', (0, -1)), ('south', (0, 1)), ('east', (1, 0)), ('west', (-1, 0))))
        return None if ok else 'sem parede'
    return None
def vazamentos(grade):
    """Água parada com vizinho por onde escorreria."""
    for (x, y, z), s in grade.items():
        if s.startswith('minecraft:water['):
            for q in ((x + 1, y, z), (x - 1, y, z), (x, y, z + 1), (x, y, z - 1), (x, y - 1, z)):
                v = grade.get(q)
                if v is None or apoio(v) is None and 'sign' not in v and 'door' not in v: yield (x, y, z), q; break
def ilhas(grade, soltos_ok):
    """Grupos de blocos que não se ligam ao chão (encostando por face ou aresta) e não estão na lista dos que flutuam de propósito."""
    viz = [(a, b, c) for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1) if 0 < abs(a) + abs(b) + abs(c) < 3]
    visto = {c for c in grade if c[1] <= 6}; fila = list(visto)
    while fila:
        x, y, z = fila.pop()
        for a, b, c in viz:
            q = (x + a, y + b, z + c)
            if q in grade and q not in visto: visto.add(q); fila.append(q)
    return [c for c, s in grade.items() if c not in visto and c not in soltos_ok and not s.startswith('minecraft:light[')], sum(c not in visto for c in soltos_ok if c in grade)
