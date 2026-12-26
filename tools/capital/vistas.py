"""Desenha vistas (cima, isométrica, corte) de um capital.schem em PNG.
Uso: python3 -I vistas.py capital.schem pasta_de_saida [--cliente 1.21.1.jar] [--domum domum-ornamentum.jar]
As cores saem da média das texturas dos jars; sem eles, de uma cor neutra por bloco."""
import json, os, sys, zipfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
from comum import *

ESPECIAL = {'water': 'water_still', 'grass_block': 'grass_block_top', 'dirt_path': 'dirt_path_top', 'farmland': 'farmland_moist', 'barrel': 'barrel_side',
            'blockbarreldeco_standing': 'barrel_dec/barrel_side', 'blockbarreldeco_onside': 'barrel_dec/barrel_side', 'chest': 'oak_planks', 'snow': 'snow',
            'campfire': 'campfire_fire', 'soul_campfire': 'soul_campfire_fire', 'smooth_quartz': 'quartz_block_bottom', 'quartz': 'quartz_block_side', 'wall_torch': 'torch',
            'smooth_sandstone': 'sandstone_top', 'smooth_red_sandstone': 'red_sandstone_top', 'smooth_stone': 'smooth_stone', 'lectern': 'lectern_top', 'bookshelf': 'bookshelf',
            'furnace': 'furnace_front', 'iron_bars': 'iron_bars', 'water_cauldron': 'cauldron_side', 'petrified_oak': 'oak_planks', 'hay_block': 'hay_block_side',
            'marcador': 'redstone_block', 'brick': 'bricks', 'nether_brick': 'nether_bricks', 'stone_brick': 'stone_bricks'}
TINTA = {'grass_block', 'short_grass', 'tall_grass', 'fern', 'large_fern', 'vine', 'water'}
class Cores:
    def __init__(s, jars=()):
        s.z = [zipfile.ZipFile(j) for j in jars if j and os.path.exists(j)]
        s.nomes = [set(z.namelist()) for z in s.z]; s.c = {}
    def textura(s, t):
        for z, n in zip(s.z, s.nomes):
            for ns in ('minecraft', 'domum_ornamentum'):
                for pre in ('', 'extra/', 'brick/'):
                    k = 'assets/%s/textures/block/%s%s.png' % (ns, pre, t)
                    if k in n:
                        L, A, px = ler_png(z.read(k)); px = [q for q in px if q[3] > 100]
                        if px: return tuple(sum(q[i] for q in px) // len(px) for i in range(3))
    def de(s, nome):
        nome = nome.split(':')[-1]
        if nome in s.c: return s.c[nome]
        b = nome.replace('waxed_', '')
        for suf in ('_stairs', '_slab', '_wall', '_fence_gate', '_fence', '_pressure_plate', '_button', '_carpet', '_wall_hanging_sign', '_hanging_sign', '_wall_sign', '_sign', '_wall_banner', '_banner', '_bed'):
            if b.endswith(suf): b = b[:-len(suf)]; break
        c = None
        for t in (ESPECIAL.get(b), b, ESPECIAL.get(nome), nome, b + 's', b + '_planks', b + '_wool', b + '_block', b + '_side', b + '_top', b + '_front', b + '_door_top', b + '_bottom', b.replace('_wood', '_log'),
                  b.replace('potted_', ''), b.replace('infested_', ''), b + '_stage3', b + '_stage7'):
            c = t and s.textura(t)
            if c: break
        c = c or (150, 120, 150)
        if b in TINTA or b.endswith('leaves') and 'cherry' not in b and 'azalea' not in b: m = {'water': (70, 120, 230)}.get(b, (130, 190, 90)); c = tuple(min(255, c[i] * m[i] // 255 + (0 if b != 'water' else 20)) for i in range(3))
        s.c[nome] = c
        return c

DX = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
FINOS = ('torch', 'lantern', 'chain', 'candle', 'button', 'lever', 'sign', 'rod', 'pot', 'end_rod')
PLANTAS = ('grass', 'fern', 'tulip', 'poppy', 'dandelion', 'orchid', 'allium', 'bluet', 'daisy', 'cornflower', 'lily', 'rose', 'peony', 'lilac', 'sunflower', 'mushroom', 'sapling', 'wheat', 'carrots', 'potatoes', 'beetroots', 'bush', 'sugar_cane', 'bamboo', 'stem', 'dead', 'azure', 'potted', 'roots', 'web', 'coral', 'wither', 'crop', 'rail', 'wire', 'vine')
_cx = {}
def caixas(s):
    """Caixas (x0,y0,z0,x1,y1,z1) que aproximam o desenho do bloco; None = cubo cheio."""
    if s in _cx: return _cx[s]
    n, p = partir(s); n = n.split(':')[1]; r = None; f = p.get('facing')
    if 'stairs' in n or n == 'shingle':
        y0, y1 = (0, .5) if p.get('half') != 'top' else (.5, 1); dx, dz = DX[f]; sh = p.get('shape', 'straight')
        a = [0, 0, 1, 1]
        if dx > 0: a[0] = .5
        if dx < 0: a[2] = .5
        if dz > 0: a[1] = .5
        if dz < 0: a[3] = .5
        r = [(0, y0, 0, 1, y1, 1)]; o = .5 - y0
        e = {'left': (dz, -dx), 'right': (-dz, dx)}.get(sh.split('_')[-1])
        if e:
            q = [0, 0, 1, 1]
            if e[0] > 0: q[0] = .5
            if e[0] < 0: q[2] = .5
            if e[1] > 0: q[1] = .5
            if e[1] < 0: q[3] = .5
            if sh.startswith('outer'): a = [max(a[0], q[0]), max(a[1], q[1]), min(a[2], q[2]), min(a[3], q[3])]
            else: r.append((q[0], o, q[1], q[2], o + .5, q[3]))
        r.append((a[0], o, a[1], a[2], o + .5, a[3]))
    elif 'slab' in n: r = {'top': [(0, .5, 0, 1, 1, 1)], 'double': None}.get(p.get('type'), [(0, 0, 0, 1, .5, 1)])
    elif 'trapdoor' in n or n == 'panel':
        if p.get('open') == 'true':
            dx, dz = DX[f]; r = [(.8 if dx < 0 else 0, 0, .8 if dz < 0 else 0, .2 if dx > 0 else 1, 1, .2 if dz > 0 else 1)]
        else: r = [(0, .8, 0, 1, 1, 1)] if p.get('half') == 'top' else [(0, 0, 0, 1, .2, 1)]
    elif n.endswith('door'):
        dx, dz = DX[f]; r = [(.8 if dx < 0 else 0, 0, .8 if dz < 0 else 0, .2 if dx > 0 else 1, 1, .2 if dz > 0 else 1)]
    elif 'carpet' in n or 'plate' in n or n in ('rail', 'snow', 'lily_pad'): r = [(0, 0, 0, 1, .08, 1)]
    elif 'bed' in n and 'bedrock' not in n: r = [(0, 0, 0, 1, .55, 1)]
    elif 'fence' in n or n.endswith('_wall') or n.endswith('pane') or n == 'iron_bars' or n.startswith('vanilla_wall') or n == 'blockpaperwall':
        g = .25 if 'wall' in n else .12; h = 1
        r = [(.5 - g, 0, .5 - g, .5 + g, 1, .5 + g)]
        for d, (dx, dz) in DX.items():
            if p.get(d) in ('true', 'low', 'tall'):
                r.append((0 if dx < 0 else .5 - g / 2 if not dx else .5, .1, 0 if dz < 0 else .5 - g / 2 if not dz else .5, 1 if dx > 0 else .5 + g / 2 if not dx else .5, .9, 1 if dz > 0 else .5 + g / 2 if not dz else .5))
    elif 'wall_banner' in n: dx, dz = DX[f]; r = [(.85 if dx < 0 else 0, 0, .85 if dz < 0 else 0, .15 if dx > 0 else 1, 1, .15 if dz > 0 else 1)]
    elif 'banner' in n: r = [(.2, 0, .4, .8, 1, .6)]
    elif n == 'ladder': dx, dz = DX[f]; r = [(.9 if dx < 0 else 0, 0, .9 if dz < 0 else 0, .1 if dx > 0 else 1, 1, .1 if dz > 0 else 1)]
    elif any(k in n for k in FINOS) and 'block' not in n: r = [(.35, 0, .35, .65, .65, .65)]
    elif any(k in n for k in PLANTAS) and 'block' not in n and 'mushroom_stem' not in n: r = [(.3, 0, .3, .7, .7, .7)]
    elif 'campfire' in n: r = [(0, 0, 0, 1, .4, 1)]
    elif n == 'water': r = [(0, 0, 0, 1, .9, 1)]
    elif n in ('dirt_path', 'farmland'): r = [(0, 0, 0, 1, .94, 1)]
    _cx[s] = r
    return r
AR = ('minecraft:air', 'minecraft:cave_air', 'minecraft:light', 'structurize:', 'minecraft:barrier')
vazio = lambda s: s is None or s.startswith(AR)

class Tela:
    def __init__(s, L, A, fundo=(205, 220, 235)): s.L, s.A = L, A; s.c = [bytearray(bytes(fundo) * A) for _ in range(L)]
    def coluna(s, x, y0, y1, cor):
        if 0 <= x < s.L:
            y0 = max(0, y0); y1 = min(s.A, y1)
            if y1 > y0: s.c[x][y0 * 3:y1 * 3] = bytes(cor) * (y1 - y0)
    def ret(s, x0, y0, x1, y1, cor):
        for x in range(int(x0), int(x1)): s.coluna(x, int(y0), int(y1), cor)
    def gravar(s, arq):
        o = bytearray(s.L * s.A * 3)
        for x, c in enumerate(s.c):
            for k in range(3): o[x * 3 + k::s.L * 3] = c[k::3]
        gravar_png(arq, s.L, s.A, o)
tom = lambda c, f: tuple(max(0, min(255, int(v * f))) for v in c)

def iso(pl, cores, arq, w=4, ymax=None, ymin=0, chao=None):
    """Vista isométrica de sudeste (mostra as faces sul e leste). w = meia largura do losango em pixels; altura do bloco = w."""
    X, Z = pl.X, pl.Z; b = pl.b; Y = min(pl.Y, ymax + 1) if ymax is not None else pl.Y; h = w * 1.15
    t = Tela(int((X + Z) * w) + 4, int((X + Z) * w / 2 + Y * h) + 6); ox = Z * w + 2; oy = Y * h + 2
    cheio = lambda c: c[1] < Y and not vazio(b.get(c)) and caixas(b[c]) is None
    for (x, y, z) in sorted((c for c, s in b.items() if not vazio(s) and ymin <= c[1] < Y), key=lambda c: (c[1], c[0] + c[2])):
        s = b[x, y, z]; cx = caixas(s)
        if cx is None and cheio((x + 1, y, z)) and cheio((x, y + 1, z)) and cheio((x, y, z + 1)): continue
        base = cores.de(partir(s)[0]); mold = None
        q = pl.te.get((x, y, z), {}).get('textureData')
        if q:
            v = [cores.de(k) for k in q.values()]
            base = v[-1]
            if len(v) > 1 and 'shingle' not in s: mold = v[0]
            if s.startswith('domum_ornamentum:shingle_slab'): base = v[0]
        if chao is not None and y == chao: base = tom(base, .97)
        r = .97 + ((x * 7 + z * 13 + y * 5) % 5) * .015
        for (x0, y0, z0, x1, y1, z1) in cx or ((0, 0, 0, 1, 1, 1),):
            x0 += x; x1 += x; z0 += z; z1 += z; hy0 = (y + y0) * h; hy1 = (y + y1) * h
            a, m, e, tr = (x0 - z1) * w, (x1 - z1) * w, (x1 - z0) * w, (x0 - z0) * w
            ct, cs, cl = tom(base, 1.12 * r), tom(base, .84 * r), tom(base, .64 * r)
            for px in range(round(a), max(round(a) + 1, round(e))):
                u = (px + .5) / w
                if px + .5 < m: d = (u + 2 * z1) * w / 2; cor = cs
                else: d = (2 * x1 - u) * w / 2; cor = cl
                up = ((2 * x0 - u) if px + .5 < tr else (u + 2 * z0)) * w / 2
                if mold and (px - round(a) in (0, round(e) - round(a) - 1) or abs(px + .5 - m) < 1): cor = tom(mold, .8 if px + .5 < m else .6)
                yb, yt = round(d - hy0 + oy), round(d - hy1 + oy)
                t.coluna(px + int(ox), yt, max(yb, yt + 1), cor)
                if mold: t.coluna(px + int(ox), yt, yt + 1, tom(mold, .85)); t.coluna(px + int(ox), yb - 1, yb, tom(mold, .7))
                t.coluna(px + int(ox), round(up - hy1 + oy), yt, ct)
    t.gravar(arq)

def cima(pl, cores, arq, e=6, ymax=None, marcas=()):
    """Vista de cima sombreada pela altura (ou corte, com ymax)."""
    Y = pl.Y - 1 if ymax is None else ymax; t = Tela(pl.X * e, pl.Z * e, (0, 0, 0)); alt = {}
    for x in range(pl.X):
        for z in range(pl.Z):
            y = Y
            while y >= 0 and vazio(pl.b.get((x, y, z))): y -= 1
            alt[x, z] = y
    for (x, z), y in alt.items():
        if y < 0: continue
        s = pl.b[x, y, z]; c = cores.de(partir(s)[0]); q = pl.te.get((x, y, z), {}).get('textureData')
        if q: c = cores.de(list(q.values())[-1])
        d = alt.get((x - 1, z), y) + alt.get((x, z - 1), y) - 2 * y
        f = (1.0 + max(-.3, min(.3, -d * .07))) * ((.75 + .5 * y / max(1, pl.Y)) if ymax is None else (.55 + .45 * max(0, 1 - (Y - y) / 4)))
        t.ret(x * e, z * e, (x + 1) * e, (z + 1) * e, tom(c, f)); n = partir(s)[0]
        if ymax is not None and y == Y and caixas(s): t.ret(x * e + e // 3, z * e + e // 3, (x + 1) * e - e // 3, (z + 1) * e - e // 3, tom(c, 1.5 if 'door' not in n else .2))
    for x, z, cor in marcas: t.ret(x * e - 1, z * e - 1, (x + 1) * e + 1, (z + 1) * e + 1, cor)
    t.gravar(arq)

def frente(pl, cores, arq, lado, e=6):
    """Elevação: projeta a cidade vista de um lado ('south', 'west'...), mais longe = mais claro."""
    N = pl.X if lado in ('south', 'north') else pl.Z; P = pl.Z if lado in ('south', 'north') else pl.X; t = Tela(N * e, pl.Y * e)
    for y in range(pl.Y):
        for i in range(N):
            for k in range(P):
                c = {'south': (i, y, P - 1 - k), 'north': (N - 1 - i, y, k), 'west': (k, y, i), 'east': (P - 1 - k, y, N - 1 - i)}[lado]
                s = pl.b.get(c)
                if vazio(s): continue
                q = pl.te.get(c, {}).get('textureData'); cor = cores.de(list(q.values())[-1] if q else partir(s)[0]); v = k / P * .6
                t.ret(i * e, (pl.Y - 1 - y) * e, (i + 1) * e, (pl.Y - y) * e, tuple(int(a * (1 - v) + b2 * v) for a, b2 in zip(cor, (205, 220, 235))))
                break
    t.gravar(arq)

def carregar(arq):
    d, X, Y, Z, bl = ler_schem(arq); pl = Planta(X, Y, Z); i = 0
    for y in range(Y):
        for z in range(Z):
            for x in range(X):
                if bl[i] != 'minecraft:air': pl.b[x, y, z] = bl[i]
                i += 1
    for t in d['BlockEntities']: pl.te[tuple(t['Pos'])] = t
    return pl
def opcoes(args):
    pos, op = [], {}; i = 0
    while i < len(args):
        if args[i].startswith('--'): op[args[i][2:]] = args[i + 1]; i += 2
        else: pos.append(args[i]); i += 1
    return pos, op
if __name__ == '__main__':
    pos, op = opcoes(sys.argv[1:]); pl = carregar(pos[0]); pasta = pos[1]; os.makedirs(pasta, exist_ok=True)
    base = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
    co = Cores([op.get('cliente', os.path.expanduser('~/Documents/curseforge/minecraft/Install/versions/1.21.1/1.21.1.jar')),
                op.get('domum', os.path.join(base, 'teste/servidor/mods/domum-ornamentum-1.0.236-snapshot-main.jar'))])
    G = int(op.get('chao', 6)); marcas = [(c[0], c[2], (255, 0, 0)) for c, t in pl.te.items() if t.get('Id') == 'soberania:marcador']
    so = op.get('so', 'cima,terreo,sudeste,noroeste,sul,oeste').split(',')
    if 'cima' in so: cima(pl, co, pasta + '/cima.png', 7)
    if 'terreo' in so: cima(pl, co, pasta + '/planta-do-terreo.png', 7, G + 2, marcas)
    if 'sudeste' in so: iso(pl, co, pasta + '/isometrica-sudeste.png', 5, ymin=G)
    if 'noroeste' in so: iso(pl.girada(2), co, pasta + '/isometrica-noroeste.png', 5, ymin=G)
    if 'sul' in so: frente(pl, co, pasta + '/elevacao-sul.png', 'south', 8)
    if 'oeste' in so: frente(pl, co, pasta + '/elevacao-oeste.png', 'west', 8)
