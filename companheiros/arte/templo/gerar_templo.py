"""Monta o templo e escreve as peças e os dados de geração do mundo no mod.
Uso: python3 -I gerar_templo.py [--vistas arquivo.schem] [--so-vistas]"""
import gzip, json, math, os, shutil, struct, sys, time
AQUI = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, AQUI); sys.dont_write_bytecode = True
from templo import *
from comum import gravar_schem, solto, calcular_luz, lugares_de_monstro, espalhar, partir, caminhar

RES = os.path.join(AQUI, '..', '..', 'src', 'main', 'resources'); NS, ID = 'soberania_companheiros', 'templo_do_okami'
PX, PY, PZ = 40, 48, 40             # tamanho das peças; o bloco de estrutura do jogo edita até 48
BASE = 104                          # altura no mundo da camada y = 0 da planta: o relevo do Aether não passa de y 107 e quase nunca chega lá
MEIO = (2, 1, 2)                    # peça inicial
SEPARA, ESPACO = 28, 56             # em chunks

# ---------- acabamento ----------
def soltar(g):
    n = {}
    while True:
        r = [c for c in list(g) if solto(g, c)]
        for c in r: k = g.pop(c).split('[')[0]; n[k] = n.get(k, 0) + 1
        if not r: return n
def pendurar(g):
    """Lanterna, corrente ou suporte que não toca em nada: sobe até o teto; sem teto por perto, sai."""
    n = [0, 0]; viz = [(i, j, k) for i in (-1, 0, 1) for j in (-1, 0, 1) for k in (-1, 0, 1) if (i, j, k) != (0, 0, 0)]; pend = lambda s: 'lantern[' in s or 'chain[' in s or '_painted_planks' in s; visto = set()
    for c0 in sorted(c for c, s in g.items() if pend(s)):
        if c0 in visto or c0 not in g: continue
        q = [c0]; visto.add(c0); preso = False
        for x, y, z in q:
            for i, j, k in viz:
                c = (x + i, y + j, z + k)
                if c in g and c not in visto:
                    if pend(g[c]): visto.add(c); q.append(c)
                    else: preso = True
                elif c in g and not pend(g[c]): preso = True
        if preso: continue
        x, y, z = max(q, key=lambda c: c[1]); s = g[x, y, z]; s = 'minecraft:chain[axis=y,waterlogged=false]' if 'lantern' in s else s; h = next((k for k in range(1, 9) if (x, y + k, z) in g), None)
        if h is None: n[1] += 1; [g.pop(c) for c in q]
        else: n[0] += 1; [g.por(x, y + k, z, s) for k in range(1, h)]
    return n
def iluminar(g):
    """Onde caberia um monstro no escuro, e onde o chão da arena e o caminho ficariam apagados, põe o bloco invisível minecraft:light."""
    lim = (LADO, ALTURA, LADO); luz = calcular_luz(g, lim); n = 0; ax, ay, az = CX, A + 1, CZ + SUL
    anda = caminhar(lambda x, y, z: g.get((x, y, z)), [(ax + 3, ay, az)], lambda x, z: 0 <= x < LADO and 0 <= z < LADO)
    def minimo(c): return 9 if math.hypot(c[0] - ax, c[2] - az) <= 25 and c[1] == ay else 6 if c in anda and (c[0] < 62 or 'grass' not in g.get((c[0], c[1] - 1, c[2]), '')) else 2
    lug = set(lugares_de_monstro(g, lim)) | set(anda)
    for x, y, z in sorted(lug, key=lambda c: (-minimo(c), c)):
        if luz.get((x, y, z), 0) >= minimo((x, y, z)): continue
        q = (x, y + 1, z) if (x, y + 1, z) not in g else (x, y, z)
        if q in g: continue
        v = 14 if minimo((x, y, z)) > 2 else 12; g[q] = 'minecraft:light[level=%d,waterlogged=false]' % v; n += 1; espalhar(g, luz, [(q, v)], lim)
    return n
def planta():
    g = montar(); s = soltar(g), pendurar(g); mexe = lambda c: (c[0], c[1], c[2] + SUL)
    b = {mexe(c): v for c, v in g.items()}; g.clear(); g.update((c, v) for c, v in sorted(b.items()) if 0 <= c[0] < LADO and 0 <= c[1] < ALTURA and 0 <= c[2] < LADO)
    baus[:] = [(mexe(c), q) for c, q in baus]; quedas[:] = map(mexe, quedas); voa[:] = map(mexe, voa)
    return g, s, iluminar(g)

# ---------- NBT de estrutura ----------
def _t(s): b = s.encode(); return struct.pack('>H', len(b)) + b
def _v(v):
    if isinstance(v, int): return 3, struct.pack('>i', v)
    if isinstance(v, str): return 8, _t(v)
    if isinstance(v, list):
        if not v: return 9, b'\0' + struct.pack('>i', 0)
        q = [_v(i) for i in v]; return 9, bytes([q[0][0]]) + struct.pack('>i', len(v)) + b''.join(b for _, b in q)
    o = b''
    for k in v: t, b = _v(v[k]); o += bytes([t]) + _t(k) + b
    return 10, o + b'\0'
def gravar_nbt(arq, v):
    with open(arq, 'wb') as f: f.write(gzip.compress(b'\x0a\0\0' + _v(v)[1], 9, mtime=0))
def nome_peca(p): return '%s/p%d%d%d' % ((ID,) + p)
VIZ6 = {'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0), 'south': (0, 0, 1), 'north': (0, 0, -1)}
CONTRA = {'east': 'west', 'west': 'east', 'up': 'down', 'down': 'up', 'south': 'north', 'north': 'south'}
def orient(d): return d + '_north' if d in ('up', 'down') else d + '_up'
def pecas(g):
    """Corta a planta em peças e liga todas a partir da do meio, sempre pelo caminho mais curto."""
    cel = {}
    for c, s in g.items(): cel.setdefault((c[0] // PX, c[1] // PY, c[2] // PZ), {})[c[0] % PX, c[1] % PY, c[2] % PZ] = s
    pai = {MEIO: None}; fila = [MEIO]
    for p in fila:
        for d, v in VIZ6.items():
            q = tuple(p[i] + v[i] for i in range(3))
            if q in cel and q not in pai: pai[q] = (p, d); fila.append(q)
    falta = set(cel) - set(pai)
    assert not falta, 'peça sem ligação: %s' % falta
    enc = {p: {} for p in pai}                                                           # encaixes: peça -> {posição: nbt}
    def livre(p, c): return c not in enc[p] and not any(k in cel[p].get(c, '') for k in ('chest', '_bed', 'campfire', 'altar_do_sol'))
    for q, w in pai.items():
        if not w: continue
        p, d = w; lim = (PX, PY, PZ); e = [i for i in range(3) if VIZ6[d][i]][0]; o = [i for i in range(3) if i != e]
        cands = sorted(((a, b) for a in range(2, lim[o[0]] - 2) for b in range(2, lim[o[1]] - 2)), key=lambda t: (abs(t[0] - 20) + abs(t[1] - 20), t))
        for a, b in cands:
            cp, cq = [0] * 3, [0] * 3; cp[o[0]] = cq[o[0]] = a; cp[o[1]] = cq[o[1]] = b; pos = VIZ6[d][e] > 0; cp[e], cq[e] = (lim[e] - 1, 0) if pos else (0, lim[e] - 1); cp, cq = tuple(cp), tuple(cq)
            if livre(p, cp) and livre(q, cq): break
        n = NS + ':' + nome_peca(q); vazio = 'minecraft:empty'
        fim = lambda k, c: cel[k].get(c, 'minecraft:structure_void')
        enc[p][cp] = (orient(d), {'id': 'minecraft:jigsaw', 'name': vazio, 'target': n, 'pool': n, 'final_state': fim(p, cp), 'joint': 'aligned', 'placement_priority': 0, 'selection_priority': 0})
        enc[q][cq] = (orient(CONTRA[d]), {'id': 'minecraft:jigsaw', 'name': n, 'target': vazio, 'pool': vazio, 'final_state': fim(q, cq), 'joint': 'aligned', 'placement_priority': 0, 'selection_priority': 0})
    saque = dict(baus); saida = {}
    for p in pai:
        pal = {}; bl = []; tudo = dict(cel[p])
        for c, (o, n) in enc[p].items(): tudo[c] = 'minecraft:jigsaw[orientation=%s]' % o
        for c in sorted(tudo, key=lambda c: (c[1], c[2], c[0])):
            s = tudo[c]; i = pal.setdefault(s, len(pal)); b = {'pos': list(c), 'state': i}; mundo = (c[0] + p[0] * PX, c[1] + p[1] * PY, c[2] + p[2] * PZ)
            if c in enc[p]: b['nbt'] = enc[p][c][1]
            elif mundo in saque: b['nbt'] = {'id': 'minecraft:chest', 'LootTable': saque[mundo]}
            bl.append(b)
        def est(s): n, q = partir(s); return {'Name': n, **({'Properties': q} if q else {})}
        saida[p] = {'DataVersion': 3955, 'size': [PX, PY, PZ], 'palette': [est(s) for s in pal], 'blocks': bl, 'entities': []}
    return saida

# ---------- dados ----------
def grava_json(rel, v):
    a = os.path.join(RES, rel); os.makedirs(os.path.dirname(a), exist_ok=True)
    with open(a, 'w', encoding='utf-8') as f: json.dump(v, f, ensure_ascii=False, indent=2); f.write('\n')
SO_AETHER = {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': 'aether'}]}
SEM_BICHO = ('aether:aether_aerwhale', 'aether:aether_darkness_monster', 'aether:aether_sky_monster', 'aether:aether_surface_monster', 'ambient', 'axolotls', 'creature', 'misc', 'monster', 'underground_water_creature', 'water_ambient', 'water_creature')
def dados(ps):
    d = 'data/%s/' % NS
    for p in ps: grava_json(d + 'worldgen/template_pool/%s.json' % nome_peca(p), {'name': NS + ':' + nome_peca(p), 'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': NS + ':' + nome_peca(p), 'projection': 'rigid', 'processors': 'minecraft:empty'}}]})
    grava_json(d + 'worldgen/structure/%s.json' % ID, {**SO_AETHER, 'type': 'minecraft:jigsaw', 'biomes': '#%s:has_structure/%s' % (NS, ID), 'step': 'top_layer_modification', 'terrain_adaptation': 'none',
        'spawn_overrides': {k: {'bounding_box': 'full', 'spawns': []} for k in SEM_BICHO}, 'start_pool': NS + ':' + nome_peca(MEIO), 'size': 12, 'start_height': {'absolute': BASE + MEIO[1] * PY + 1},   # o jogo desce a primeira peça 1 bloco
        'max_distance_from_center': 116, 'use_expansion_hack': False, 'liquid_settings': 'ignore_waterlogging'})
    grava_json(d + 'worldgen/structure_set/%s.json' % ID, {**SO_AETHER, 'structures': [{'structure': NS + ':' + ID, 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'spacing': ESPACO, 'separation': SEPARA, 'salt': 1477301926, 'exclusion_zone': {'other_set': 'aether:silver_and_gold_dungeons', 'chunk_count': 12}}})
    grava_json(d + 'tags/worldgen/biome/has_structure/%s.json' % ID, {'values': [{'id': '#aether:is_aether', 'required': False}]})
    grava_json(d + 'tags/worldgen/structure/%s.json' % ID, {'values': [{'id': NS + ':' + ID, 'required': False}]})
    def it(n, a, b, w, *f): return {'type': 'minecraft:item', 'name': n, 'weight': w, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}] + list(f)}
    pocao = lambda p: {'function': 'minecraft:set_potion', 'id': 'minecraft:' + p}; livro = lambda a, b: {'type': 'minecraft:item', 'name': 'minecraft:book', 'weight': 3, 'functions': [{'function': 'minecraft:enchant_with_levels', 'levels': {'type': 'minecraft:uniform', 'min': a, 'max': b}, 'options': '#minecraft:on_random_loot'}]}
    def mesa(n, *rs): grava_json(d + 'loot_table/chests/%s/%s.json' % (ID, n), {**SO_AETHER, 'type': 'minecraft:chest', 'pools': [{'rolls': r if isinstance(r, int) else {'type': 'minecraft:uniform', 'min': r[0], 'max': r[1]}, 'entries': e} for r, e in rs]})
    mesa('chegada', (1, [it('minecraft:potion', 1, 1, 1, pocao('fire_resistance'))]), ((4, 6), [it('minecraft:bread', 3, 6, 6), it('minecraft:golden_carrot', 2, 4, 3), it('aether:blue_berry', 4, 9, 6), it('minecraft:arrow', 12, 24, 5), it('aether:ambrosium_shard', 4, 9, 4), it('minecraft:potion', 1, 1, 3, pocao('healing')), it('aether:healing_stone', 1, 1, 2)]))
    mesa('patio', ((4, 6), [it('minecraft:iron_ingot', 3, 8, 6), it('minecraft:gold_ingot', 2, 6, 4), it('aether:zanite_gemstone', 2, 5, 5), it('aether:ambrosium_shard', 6, 14, 5), it('minecraft:experience_bottle', 2, 6, 3), it('minecraft:bone', 3, 8, 4), it('minecraft:cherry_sapling', 1, 2, 3), it('minecraft:potion', 1, 1, 2, pocao('fire_resistance')), livro(10, 18)]))
    mesa('santuario', (1, [it('minecraft:golden_apple', 1, 2, 1)]), ((4, 6), [it('minecraft:diamond', 1, 2, 2), it('minecraft:gold_ingot', 4, 9, 5), it('minecraft:emerald', 2, 6, 4), it('aether:zanite_gemstone', 3, 6, 5), it('minecraft:experience_bottle', 4, 9, 4), it('minecraft:name_tag', 1, 1, 2), it('minecraft:saddle', 1, 1, 2), livro(15, 25)]))
    for l, t in (('pt_br', 'Templo do Okami'), ('en_us', 'Temple of the Okami')): grava_json('assets/soberania_templo/lang/%s.json' % l, {'structure.%s.%s' % (NS, ID): t})
def main():
    t = time.time(); g, s, n = planta(); print('planta em %.0f s: %d blocos, soltos removidos %s e pendurados [presos, tirados] %s, luzes invisíveis postas %d' % (time.time() - t, len(g), *s, n))
    if '--vistas' in sys.argv:
        v = dict(g)
        for x, y, z in quedas:
            v[x, y, z] = 'minecraft:water[level=1]'
            for k in range(y - 1, -1, -1):
                if (x, k, z) in g and 'light' not in g[x, k, z]: break
                v[x, k, z] = 'minecraft:water[level=8]'
        gravar_schem(sys.argv[sys.argv.index('--vistas') + 1], LADO, ALTURA, LADO, [v.get((x, y, z), AR) for y in range(ALTURA) for z in range(LADO) for x in range(LADO)], [])
    if '--so-vistas' in sys.argv: return
    ps = pecas(g); pasta = os.path.join(RES, 'data', NS, 'structure', ID)
    for a in (pasta, os.path.join(RES, 'data', NS, 'worldgen', 'template_pool', ID)): shutil.rmtree(a, ignore_errors=True)
    os.makedirs(pasta)
    for p, v in ps.items(): gravar_nbt(os.path.join(RES, 'data', NS, 'structure', nome_peca(p) + '.nbt'), v)
    dados(ps); print('%d peças, %d KB, %.0f s' % (len(ps), sum(os.path.getsize(os.path.join(pasta, f)) for f in os.listdir(pasta)) // 1024, time.time() - t))
if __name__ == '__main__': main()
