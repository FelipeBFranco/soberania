"""Monta a capital do Soberania (160x160) com blueprints medievais do MineColonies e grava um .schem (Sponge v2).
Uso: python3 -I gerar_capital.py minecolonies-1.1.x-1.21.1.jar capital.schem
Mesma entrada, mesma saída (sem sorteio: a variação vem de um hash da posição). Créditos e licença em LEIA.md."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
from comum import *

L = 160            # lado da planta
G = 6              # y do bloco de chão dentro do schem (o jogador pisa em G+1)
H = 48             # altura do schem
C = 80             # coluna central (x e z) da praça
AR = 'minecraft:air'
grade = {}         # (x,y,z) -> estado (ausente = ar)
bes = {}           # (x,y,z) -> (id, dados)
predios = []       # (nome, x0, z0, x1, z1, planta)
npcs = {}          # id -> (x,y,z)

def ruido(x, y, z, sal=0):
    h = (x * 374761393 + y * 668265263 + z * 2147483647 + sal * 1274126177) & 0xffffffff
    h = ((h ^ h >> 13) * 1274126177) & 0xffffffff
    return ((h ^ h >> 16) & 0xffff) / 65536
def mistura(lista, x, y, z, sal=0):
    r = ruido(x, y, z, sal) * sum(p for _, p in lista)
    for b, p in lista:
        r -= p
        if r < 0: return b
    return lista[-1][0]
def M(b): return b if ':' in b else 'minecraft:' + b
def por(x, y, z, b, be=None):
    if 0 <= x < L and 0 <= z < L and 0 <= y < H:
        c = (x, y, z); bes.pop(c, None); b = M(b)
        if b == AR: grade.pop(c, None)
        else: grade[c] = b
        if be: bes[c] = be
def ler(x, y, z): return grade.get((x, y, z), AR)
def caixa(x0, y0, z0, x1, y1, z1, b):
    for y in range(y0, y1 + 1):
        for z in range(z0, z1 + 1):
            for x in range(x0, x1 + 1): por(x, y, z, b(x, y, z) if callable(b) else b)

# =============== 1. conversão dos blocos dos blueprints ===============
# telhas do Domum Ornamentum -> família vanilla de cor mais próxima (escolhida pela cor média das texturas e pelo conjunto)
TELHA = {'red_brick_extra': 'mangrove', 'brick_extra': 'mangrove', 'orange_brick_extra': 'brick', 'black_brick_extra': 'polished_blackstone_brick', 'gray_brick_extra': 'deepslate_tile',
         'light_gray_brick_extra': 'deepslate_brick', 'brown_brick_extra': 'dark_oak', 'purple_brick_extra': 'crimson', 'magenta_brick_extra': 'crimson', 'blue_brick_extra': 'dark_prismarine',
         'blue_cobblestone_extra': 'dark_prismarine', 'light_blue_brick_extra': 'warped', 'cyan_brick_extra': 'dark_prismarine', 'green_brick_extra': 'waxed_oxidized_cut_copper',
         'cobblestone_extra': 'cobblestone', 'mossy_cobblestone_extra': 'mossy_cobblestone', 'white_brick_extra': 'diorite', 'yellow_brick_extra': 'sandstone', 'glass': 'smooth_stone',
         'brown_bricks': 'mud_brick', 'cream_bricks': 'sandstone', 'beige_bricks': 'smooth_sandstone', 'beige_stone_bricks': 'smooth_sandstone', 'cream_stone_bricks': 'sandstone',
         'brown_stone_bricks': 'mud_brick', 'red_wool': 'crimson', 'purpur_pillar': 'purpur', 'purpur_block': 'purpur'}
MADEIRAS = ('dark_oak', 'oak', 'spruce', 'birch', 'jungle', 'acacia', 'mangrove', 'cherry', 'crimson', 'warped', 'bamboo')
SEM_ESCADA = {'smooth_stone': 'stone', 'deepslate_tiles': 'deepslate_tile', 'waxed_cut_copper': 'waxed_cut_copper'}
SEM_MURO = {'end_stone_brick', 'mud_brick', 'andesite', 'brick', 'stone_brick', 'cobblestone', 'mossy_cobblestone', 'deepslate_tile', 'deepslate_brick', 'sandstone', 'red_nether_brick', 'granite', 'diorite'}
def raiz(mat, tipo):
    """Nome-base vanilla (sem _stairs/_slab/...) para um material de textura."""
    m = mat.split(':')[1]
    if m in TELHA: m = TELHA[m]
    else:
        w = madeira(m)
        if w: m = w
        elif m.endswith('bricks') or m.endswith('tiles'): m = m[:-1]
    if tipo == 'wall':
        m = {'smooth_sandstone': 'sandstone', 'polished_andesite': 'andesite', 'polished_diorite': 'diorite'}.get(m, m)
        if m not in SEM_MURO: m = 'stone_brick'
    if tipo == 'stairs': m = SEM_ESCADA.get(m, m)
    return m
def madeira(m):
    m = m.replace('stripped_', '')
    for w in MADEIRAS:
        if m.startswith(w + '_'): return w
ENXAIMEL = {'plain', 'framed', 'side_framed', 'side_framed_horizontal', 'double_crossed', 'one_crossed_lr', 'one_crossed_rl', 'horizontal_plain', 'up_gated', 'down_gated', 'squarepillar', 'blockypillar'}
SEM_VALOR = {'gold_block': 'honeycomb_block', 'diamond_block': 'light_blue_concrete', 'emerald_block': 'green_concrete', 'lapis_block': 'blue_concrete', 'iron_block': 'light_gray_concrete',
             'obsidian': 'polished_blackstone', 'coal_block': 'black_concrete', 'lava': 'shroomlight', 'wither_skeleton_skull': 'skeleton_skull', 'scaffolding': 'oak_fence',
             'enchanting_table': 'cartography_table', 'redstone_wire': 'air', 'tripwire_hook': 'air', 'barrier': 'air'}
CABANA = {'blacksmith': 'smithing_table', 'baker': 'crafting_table', 'cook': 'crafting_table', 'alchemist': 'cartography_table', 'library': 'bookshelf', 'townhall': 'bookshelf', 'fletcher': 'fletching_table', 'dyer': 'loom'}
def converter(s, te):
    """Devolve (estado, block_entity) só com blocos vanilla/Domum Ornamentum; None = deixa o terreno como está."""
    n, p = partir(s); mod, b = n.split(':')
    q = te.get('textureData') if te else None
    if mod == 'structurize': return None
    if mod == 'minecolonies':
        f = p.get('facing', 'north')
        if b.startswith('blockhut'): return M(CABANA.get(b[8:], 'cartography_table') if b[8:] != 'dyer' else 'loom[facing=%s]' % f), None
        if 'rack' in b or b in ('barrel_block', 'blockstash'): return 'domum_ornamentum:blockbarreldeco_standing[facing=%s,waterlogged=false]' % (f if f in HOR else 'north'), None
        if b == 'colony_wall_banner': return 'minecraft:red_wall_banner[facing=%s]' % f, None
        if 'grave' in b: return 'minecraft:mossy_stone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]', None
        if b == 'composted_dirt': return 'minecraft:coarse_dirt', None
        return AR, None        # controladores de decoração, portões (viram vão aberto), marcos, obra
    if mod == 'domum_ornamentum':
        if not q:
            if b in ENXAIMEL: raise ValueError('enxaimel sem textura: ' + s)
            if b == 'shingle': return juntar('minecraft:brick_stairs', p), None
            return s, None
        v = list(q.values())
        if b == 'shingle': return juntar('minecraft:%s_stairs' % raiz(q.get('minecraft:block/clay', v[-1]), 'stairs'), p), None
        if b == 'shingle_slab': return juntar('minecraft:%s_slab' % raiz(v[0], 'slab'), {'type': 'bottom', 'waterlogged': p.get('waterlogged', 'false')}), None
        if b == 'vanilla_stairs_compat': return juntar('minecraft:%s_stairs' % raiz(v[0], 'stairs'), p), None
        if b == 'vanilla_slab_compat': return juntar('minecraft:%s_slab' % raiz(v[0], 'slab'), p), None
        if b == 'vanilla_wall_compat': return juntar('minecraft:%s_wall' % raiz(v[0], 'wall'), p), None
        if b == 'vanilla_fence_compat': return juntar('minecraft:%s_fence' % (madeira(v[0].split(':')[1]) or 'nether_brick'), p), None
        if b == 'vanilla_fence_gate_compat': return juntar('minecraft:%s_fence_gate' % (madeira(v[0].split(':')[1]) or 'spruce'), {**p, 'open': 'true'}), None
        if b in ('panel', 'fancy_trapdoors', 'vanilla_trapdoors_compat'):
            p = {k: x for k, x in p.items() if k != 'type'}; p.setdefault('powered', 'false')
            return juntar('minecraft:%s_trapdoor' % (madeira(v[0].split(':')[1]) or 'spruce'), p), None
        if b == 'fancy_door': return juntar('minecraft:%s_door' % (madeira(v[0].split(':')[1]) or 'spruce'), {k: x for k, x in p.items() if k != 'type'}), None
        if b == 'blockpaperwall': return juntar('minecraft:white_stained_glass_pane', p), None
        if 'light' in b: return M(v[-1].split(':')[1] if v[-1] in ('minecraft:glowstone', 'minecraft:sea_lantern', 'minecraft:shroomlight') else 'sea_lantern'), None
        if b in ENXAIMEL:
            d = {k: ('minecraft:honeycomb_block' if x == 'minecraft:gold_block' else x) for k, x in q.items()}
            if len(set(d.values())) == 1 and b != 'squarepillar' and b != 'blockypillar': return v[0], None      # moldura e fundo iguais: o bloco puro basta
            return s, ('domum_ornamentum:materially_retexturable', {'textureData': d})
        raise ValueError('domum sem regra: ' + s)
    b = SEM_VALOR.get(b, b)
    if b == 'air': return AR, None
    if b == 'fire': return 'minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]', None
    if b.endswith('concrete_powder'): return M(b[:-7]), None
    if b == 'iron_door': b = 'spruce_door'
    if b in ('gravel', 'sand'): b = 'andesite'
    if n.split(':')[1] in SEM_VALOR and b != 'skeleton_skull':
        if b == 'oak_fence': return 'minecraft:oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]', None
        return M(b), None
    if b.endswith('_leaves'): p = {**p, 'persistent': 'true'}
    if 'fence_gate' in b: p = {**p, 'open': 'true'}
    be = None
    if b.endswith('banner') and te and te.get('patterns'): be = ('minecraft:banner', {'patterns': Lista({'pattern': k['pattern'], 'color': k['color']} for k in te['patterns'])})
    return juntar(M(b), p), be

# =============== 2. colocação dos prédios ===============
JAR = None
def construir(nome, arq, x0, z0, chao, giro=0, sem_borda=False):
    pl = ler_blueprint(JAR, arq).girada(giro); X, Z = pl.X, pl.Z; portao = {}
    coberto = lambda x, y, z: any(not (pl.b[x, k, z].startswith(('structurize:blocksub', 'minecraft:air'))) for k in range(y + 1, pl.Y))
    for (x, y, z), s in pl.b.items():
        if sem_borda and (x in (0, X - 1) or z in (0, Z - 1)): continue
        wy = y - chao + G
        if wy < 1: continue
        r = converter(s, pl.te.get((x, y, z)))
        if r is None: continue
        if r[0] == AR and wy <= G and not s.startswith('minecolonies:gate'):      # não abrir buraco no gramado; só poço de escada coberto
            if not coberto(x, y, z) or (wy == G and (y == 0 or converter(pl.b[x, y - 1, z], pl.te.get((x, y - 1, z))) is None)): continue
        if s.startswith('minecolonies:gate'): portao[x, wy, z] = 1
        por(x0 + x, wy, z0 + z, r[0], r[1])
    for (x, y, z) in portao:                                                     # portão do MineColonies -> vão aberto com a grade recolhida no topo
        if (x, y + 1, z) not in portao:
            ew = (x + 1, y, z) in portao or (x - 1, y, z) in portao
            por(x0 + x, y, z0 + z, 'iron_bars[east=%s,north=%s,south=%s,waterlogged=false,west=%s]' % ((str(ew).lower(), str(not ew).lower()) + (str(not ew).lower(), str(ew).lower())))
    predios.append((nome, x0, z0, x0 + X - 1, z0 + Z - 1, arq))

O, E, D, B = 'medievaloak/', 'medievalspruce/', 'medievaldarkoak/', 'medievalbirch/'
F, K = 'fundamentals/', 'craftsmanship/'
# nome, blueprint, x0, z0, y do chão dentro do blueprint, giro (quartos horários), frente
PREDIOS = [
    ('castelo', O + F + 'alttownhall5', 63, 14, 6, 0),
    ('templo', O + 'education/library5', 12, 39, 2, 0),
    ('guilda', O + F + 'townhall5', 43, 53, 4, 0),
    ('quartel', O + 'military/altbarracks5', 29, 11, 5, 0),
    ('taverna', O + F + 'cook5', 33, 85, 1, 3),
    ('alquimista', O + K + 'luxury/alchemist5', 106, 56, 1, 1),
    ('ferraria', O + K + 'metallurgy/altblacksmith5', 103, 86, 0, 1, True),
    ('padaria', O + K + 'luxury/baker5', 59, 102, 6, 3),
    ('tinturaria', D + K + 'luxury/dyer5', 85, 102, 1, 1),
    ('escola', E + 'education/school5', 86, 121, 2, 2),
    ('monumento', O + 'mystic/mysticalsite5', 109, 122, 2, 0),
    # casas
    ('casa', E + F + 'builder5', 12, 27, 5, 1),
    ('casa', B + F + 'altresidence5', 105, 41, 1, 1),
    ('casa', O + F + 'altresidence5', 105, 26, 1, 1),
    ('casa', E + F + 'residence5', 105, 11, 1, 1),
    ('casa', O + F + 'residence5', 134, 11, 1, 3),
    ('casa', D + F + 'altresidence5', 134, 26, 1, 3),
    ('casa', B + F + 'residence5', 134, 41, 1, 3),
    ('casa', E + F + 'altresidence5', 128, 60, 2, 0),
    ('casa', B + F + 'altresidence5', 12, 85, 1, 2),
    ('casa', O + F + 'residence5', 11, 101, 1, 3),
    ('casa', D + F + 'residence5', 128, 85, 2, 2),
    ('casa', O + F + 'grachtenpand5', 130, 104, 6, 0),
    ('casa', E + F + 'residence5', 12, 119, 1, 2),
    ('casa', O + F + 'altresidence5', 33, 119, 1, 2),
    ('casa', D + F + 'residence3', 48, 119, 2, 2),
    ('casa', B + F + 'residence5', 62, 119, 1, 2),
    ('casa', B + F + 'altresidence5', 12, 134, 1, 0),
    ('casa', E + F + 'residence3', 33, 134, 1, 0),
    ('casa', O + F + 'residence5', 48, 134, 1, 0),
    ('casa', D + F + 'altresidence5', 62, 134, 1, 0),
    ('casa', E + F + 'altresidence5', 133, 119, 2, 3),
    ('casa', O + F + 'altresidence5', 133, 134, 1, 3),
]

# =============== 3. chão, ruas e muralha ===============
AVENIDA = [('stone_bricks', 40), ('cobblestone', 12), ('andesite', 20), ('polished_andesite', 14), ('cracked_stone_bricks', 8), ('mossy_stone_bricks', 5)]
RUA = [('cobblestone', 38), ('andesite', 26), ('stone_bricks', 20), ('cracked_stone_bricks', 6), ('mossy_cobblestone', 10)]
RONDA = [('gravel', 34), ('cobblestone', 24), ('coarse_dirt', 14), ('dirt_path', 18), ('andesite', 10)]
TRILHA = [('dirt_path', 60), ('gravel', 20), ('coarse_dirt', 10), ('cobblestone', 10)]
MURO = [('stone_bricks', 62), ('cracked_stone_bricks', 10), ('andesite', 9), ('cobblestone', 8), ('mossy_stone_bricks', 7), ('stone', 4)]
MURO_BAIXO = [('stone_bricks', 40), ('mossy_stone_bricks', 22), ('cobblestone', 16), ('mossy_cobblestone', 12), ('andesite', 10)]
A0, A1 = 76, 83      # avenidas: x (ou z) de 76 a 83
P0, P1 = 60, 99      # praça: 60..99 nos dois eixos
def esc(mat, facing, half='bottom'): return '%s_stairs[facing=%s,half=%s,shape=straight,waterlogged=false]' % (mat, facing, half)
def laje(mat, tipo='bottom'): return '%s_slab[type=%s,waterlogged=false]' % (mat, tipo)
def cerca(mat='spruce', **k): return '%s_fence[east=%s,north=%s,south=%s,waterlogged=false,west=%s]' % ((mat,) + tuple(str(bool(k.get(d))).lower() for d in ('e', 'n', 's', 'w')))
def mureta(mat='stone_brick', up=True, **k): return '%s_wall[east=%s,north=%s,south=%s,up=%s,waterlogged=false,west=%s]' % (mat, k.get('e', 'none'), k.get('n', 'none'), k.get('s', 'none'), str(up).lower(), k.get('w', 'none'))
LAMP, LAMP_P = 'lantern[hanging=false,waterlogged=false]', 'lantern[hanging=true,waterlogged=false]'
def folha(t): return '%s_leaves[distance=7,persistent=true,waterlogged=false]' % t
def tronco(t, eixo='y'): return '%s_log[axis=%s]' % (t, eixo)

def terreno():
    for x in range(L):
        for z in range(L):
            for y in range(G): por(x, y, z, 'stone' if y < 3 else 'dirt')
            por(x, G, z, 'grass_block[snowy=false]')
def pavimento(x0, z0, x1, z1, mat, meio_fio=None):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b = mistura(mat, x, 0, z)
            if meio_fio and (x in (x0, x1) or z in (z0, z1)): b = meio_fio
            por(x, G - 1, z, 'stone'); por(x, G, z, b)
RUAS = [  # x0, z0, x1, z1, material
    (7, 7, 152, 10, RONDA), (7, 149, 152, 152, RONDA), (7, 11, 10, 148, RONDA), (149, 11, 152, 148, RONDA),    # ronda por dentro da muralha
    (58, 11, 61, 59, RUA), (99, 11, 102, 59, RUA),                                                             # ruas ao lado do castelo
    (27, 84, 31, 148, RUA), (11, 115, 148, 118, RUA), (127, 84, 127, 100, RUA), (104, 74, 126, 75, RUA),
    (11, 21, 28, 26, RUA), (56, 21, 57, 26, RUA),                                                              # portões do quartel
    (62, 49, 98, 59, AVENIDA), (A0, 0, A1, 10, AVENIDA), (A0, P1 + 1, A1, 159, AVENIDA), (0, A0, P0 - 1, A1, AVENIDA), (P1 + 1, A0, 159, A1, AVENIDA)]
def ruas():
    for r in RUAS: pavimento(*r)
    for z in list(range(P1 + 1, 154)): por(A0, G, z, 'polished_andesite'); por(A1, G, z, 'polished_andesite')
    for x in list(range(6, P0)) + list(range(P1 + 1, 154)): por(x, G, A0, 'polished_andesite'); por(x, G, A1, 'polished_andesite')
    for x in range(P0, P1 + 1):                                  # praça: anéis de pedra e uma rosa dos ventos no meio
        for z in range(P0, P1 + 1):
            d = max(abs(x - C), abs(z - C)); r2 = (x - C) ** 2 + (z - C) ** 2
            b = mistura(AVENIDA, x, 1, z)
            if x in (P0, P1) or z in (P0, P1): b = 'polished_andesite'
            if 40 <= r2 <= 56: b = 'polished_andesite'
            elif r2 < 40:
                b = 'polished_diorite' if abs(x - C) == abs(z - C) or x == C or z == C else ('smooth_stone' if r2 < 12 else 'stone_bricks')
                if r2 <= 1: b = 'chiseled_stone_bricks'
            por(x, G - 1, z, 'stone'); por(x, G, z, b)

# ---- muralha: desenha o lado norte (fora = z 0) numa faixa e gira para os quatro lados ----
MA = G + 10          # altura em que se anda na muralha (pés); o topo do bloco é MA-1
def lado_muralha():
    f = {}
    def p(s, d, y, b): f[s, y, d] = M(b)
    def pedra(s, y, d): return mistura(MURO_BAIXO if y <= G + 2 else MURO, s, y, d, 7)
    def vao(s, y): return 77 <= s <= 82 and G < y <= G + (6 if 78 <= s <= 81 else 5)
    for s in range(L):
        for y in range(G - 3, MA):
            for d in range(1, 5):
                if not vao(s, y): p(s, d, y, pedra(s, y, d))
        if s % 8 == 3 and not 68 <= s <= 91:                                   # contrafortes
            for y in range(G - 3, G + 7): p(s, 0, y, pedra(s, y, 0))
            p(s, 0, G + 7, esc('stone_brick', 'south'))
        p(s, 0, MA - 1, esc('stone_brick', 'south', 'top')); p(s, 0, MA, pedra(s, MA, 0))
        if s % 4 in (0, 1): p(s, 0, MA + 1, pedra(s, MA + 1, 0)); p(s, 0, MA + 2, laje('stone_brick'))
        else: p(s, 0, MA + 1, laje('stone_brick'))
        p(s, 5, MA - 1, esc('stone_brick', 'north', 'top'))
        p(s, 5, MA, mureta('stone_brick', s % 6 == 0, e='low', w='low'))
        if s % 6 == 0: p(s, 5, MA + 1, LAMP)
        if s % 12 == 6 and not 66 <= s <= 93: p(s, 5, G + 4, 'wall_torch[facing=south]')
        if s % 8 == 7 and not 68 <= s <= 91:                                   # seteiras
            for y in (G + 5, G + 6): p(s, 1, y, 'iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]')
    # piso da passagem
    for s in range(77, 83):
        for d in range(0, 9): p(s, d, G, mistura(AVENIDA, s, 0, d))
    # torres do portão e de meio de lado
    def torre(s0, s1, d1, topo, telhado=None, porta=None):
        for s in range(s0, s1 + 1):
            for d in range(0, d1 + 1):
                borda = s in (s0, s1) or d in (0, d1); canto = s in (s0, s1) and d in (0, d1)
                for y in range(G - 3, topo + 1):
                    if canto and y > G + 1: b = 'polished_andesite' if y % 4 == 0 else 'stone_bricks'
                    elif borda or y <= G or y in (MA - 1, topo): b = pedra(s, y, d)
                    else: b = AR
                    p(s, d, y, b)
        for d in range(2, 4):                                                 # portas para o caminho da muralha
            for y in (MA, MA + 1):
                if s0 > 0: p(s0, d, y, AR)
                p(s1, d, y, AR)
                if s0 == 0: p(d, d1, y, AR)                                  # torre de canto: sai também para o lado vizinho
        m = (s0 + s1) // 2; ps = porta or m
        if topo > MA + 4:
            for y in (MA + 3, MA + 4): p(m, 0, y, 'iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]')
        for y in (G + 5, G + 6): p(m, 0, y, 'iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]')
        p(m, d1 - 1, MA + 2, 'wall_torch[facing=north]')
        p(m, d1 // 2, MA + 3 if topo > MA + 4 else topo - 1, LAMP_P if topo <= MA + 4 else AR)
        # porta térrea para o lado de dentro e escada de mão por dentro
        for y in (G + 1, G + 2): p(ps, d1, y, AR)
        p(m, d1 - 1, G + 4, 'wall_torch[facing=north]')
        for y in range(G + 1, topo + 1): p(s0 + 1, 1, y, 'ladder[facing=east,waterlogged=false]')
        # ameias
        for s in range(s0, s1 + 1):
            for d in range(0, d1 + 1):
                if s in (s0, s1) or d in (0, d1):
                    p(s, d, topo + 1, pedra(s, topo + 1, d))
                    if (s + d) % 2 == 0: p(s, d, topo + 2, laje('stone_brick'))
        if telhado: cone(s0, s1, d1, topo, telhado, p)
        else: p(m, d1 // 2, topo + 1, LAMP)
    def cone(s0, s1, d1, topo, mat, p):
        y = topo + 3
        for (s, d) in ((s0, 0), (s1, 0), (s0, d1), (s1, d1)): p(s, d, topo + 2, 'stone_bricks')
        a, b, c, e = s0, s1, 0, d1
        while a <= b and c <= e:
            for s in range(a, b + 1):
                for d in range(c, e + 1):
                    if a == b and c == e: p(s, d, y, '%s_planks' % 'dark_oak'); p(s, d, y + 1, 'lightning_rod[facing=up,powered=false,waterlogged=false]')
                    elif d == c: p(s, d, y, esc(mat, 'south'))
                    elif d == e: p(s, d, y, esc(mat, 'north'))
                    elif s == a: p(s, d, y, esc(mat, 'east'))
                    elif s == b: p(s, d, y, esc(mat, 'west'))
            for s, d, sh, fc in ((a, c, 'outer_right', 'east'), (b, c, 'outer_right', 'south'), (b, e, 'outer_right', 'west'), (a, e, 'outer_right', 'north')):
                if a < b: p(s, d, y, '%s_stairs[facing=%s,half=bottom,shape=%s,waterlogged=false]' % (mat, fc, sh))
            a += 1; b -= 1; c += 1; e -= 1; y += 1
    torre(68, 76, 8, G + 15, 'mangrove'); torre(83, 91, 8, G + 15, 'mangrove')
    torre(35, 43, 8, G + 13, None); torre(116, 124, 8, G + 13, None)
    torre(0, 8, 8, G + 15, 'dark_prismarine', 6)                               # o canto direito vem do lado seguinte ao girar
    # corpo sobre a passagem, grade recolhida, lanternas e estandartes
    for s in range(77, 83):
        for d in range(1, 9):
            p(s, d, MA - 1, pedra(s, MA - 1, d))
            for y in (MA - 2, MA - 3):
                if d > 4: p(s, d, y, pedra(s, y, d))
        for y in range(G + 5, G + 7):
            if vao(s, y): p(s, 2, y, 'iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]')
        p(s, 8, MA, pedra(s, MA, 8)); p(s, 5, MA, AR); p(s, 5, MA + 1, AR)
        for d in (6, 7): p(s, d, MA, AR)
    for s, fc in ((77, 'east'), (82, 'west')):
        for d in range(1, 9): p(s, d, G + 6, esc('stone_brick', 'west' if s == 77 else 'east', 'top'))
        p(s, 2, G + 6, 'stone_bricks')
    for d in (4, 7): p(79, d, G + 6, LAMP_P); p(80, d, G + 6, LAMP_P)
    for s in (77, 82):                                                         # fachada de fora: lanternas em corrente, estandartes e moldura do arco
        p(s, 0, G + 8, 'chain[axis=y,waterlogged=false]'); p(s, 0, G + 7, LAMP_P)
    for s in (79, 80): p(s, 0, G + 8, 'red_wall_banner[facing=north]')
    for s in range(77, 83):
        if s in (77, 82): p(s, 1, G + 6, 'polished_andesite')
        p(s, 1, G + 7, 'polished_andesite' if s not in (79, 80) else 'chiseled_stone_bricks')
    for s in (74, 85): p(s, 9, G + 6, 'red_wall_banner[facing=south]'); p(s, 9, G + 3, 'wall_torch[facing=south]')
    # escada de pedra para subir à muralha, encostada por dentro
    for i in range(0, 9):
        s = 52 - i
        for d in (6, 7):
            for y in range(G + 1, G + 1 + i): p(s, d, y, pedra(s, y, d))
            p(s, d, G + 1 + i, esc('stone_brick', 'west'))
            for y in range(G + 2 + i, MA + 3): p(s, d, y, AR)
    for s in (44, 45): p(s, 5, MA, AR); p(s, 5, MA + 1, AR)
    return f
def muralha():
    f = lado_muralha()
    for r in range(4):
        for (s, y, d), b in f.items():
            x, z = girar_pos(s, d, L, L, r)
            por(x, y, z, girar_estado(b, r))
    # os cantos são desenhados por último para o fim de um lado não cortar a torre do outro
    for r in range(4):
        for (s, y, d), b in f.items():
            if s <= 8 and d <= 8:
                x, z = girar_pos(s, d, L, L, r); por(x, y, z, girar_estado(b, r))

# =============== 4. praça, barracas, árvores e enfeites ===============
def arvore(x, z, t='oak', h=5, r=2.4):
    for y in range(G + 1, G + 1 + h): por(x, y, z, tronco(t))
    por(x, G, z, 'dirt'); cy = G + h + 1; k = int(r + 1)
    for dx in range(-k, k + 1):
        for dz in range(-k, k + 1):
            for dy in range(-2, k + 1):
                q = dx * dx + dz * dz + (dy * 1.15) ** 2 + ruido(x + dx, cy + dy, z + dz, 3) * 1.6
                if q <= r * r + .8 and ler(x + dx, cy + dy, z + dz) == AR: por(x + dx, cy + dy, z + dz, folha(t))
def pinheiro(x, z, h=9):
    for y in range(G + 1, G + 1 + h): por(x, y, z, tronco('spruce'))
    por(x, G, z, 'podzol[snowy=false]')
    for i, y in enumerate(range(G + 1 + h, G + 2, -1)):
        r = [0, 1, 1, 2, 1, 2, 2, 3, 2, 3, 3][min(i, 10)]
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if abs(dx) + abs(dz) <= r + (r > 1) and ler(x + dx, y, z + dz) == AR: por(x + dx, y, z + dz, folha('spruce'))
def poste(x, z, dx=0, dz=0):
    """Poste de luz com braço para o lado (dx,dz). Só entra se a coluna estiver livre."""
    if any(ler(x + dx * i, y, z + dz * i) != AR for i in (0, 1) for y in range(G + 1, G + 6)) or ler(x, G, z) in (AR, 'minecraft:water[level=0]'): return False
    por(x, G + 1, z, mureta('stone_brick')); por(x, G + 2, z, cerca()); por(x, G + 3, z, cerca())
    por(x, G + 4, z, cerca(e=dx > 0, w=dx < 0, s=dz > 0, n=dz < 0)); por(x + dx, G + 4, z + dz, cerca(e=dx < 0, w=dx > 0, s=dz < 0, n=dz > 0))
    por(x + dx, G + 3, z + dz, LAMP_P)
    return True
def peca(p, x0, z0, giro):
    """Coloca uma peça desenhada (dict (x,y,z)->bloco, frente = sul) girada, com o canto em x0,z0."""
    X = max(c[0] for c in p) + 1; Z = max(c[2] for c in p) + 1; tr = lambda x, z: tuple(a + b for a, b in zip(girar_pos(x, z, X, Z, giro), (x0, z0)))
    for (x, y, z), b in p.items():
        q = tr(x, z); por(q[0], G + y, q[1], girar_estado(M(b), giro))
    return tr
def barraca(x0, z0, giro, cor, itens, npc=None):
    """Barraca 7x5, balcão na frente (sul antes do giro), vendedor entre o balcão e o fundo, laterais abertas."""
    p = {}
    for x in range(7):
        for z in range(5): p[x, 0, z] = 'spruce_planks' if 0 < x < 6 and 0 < z < 3 else 'polished_andesite'
    for x in (0, 6):
        for z in (0, 4):
            for y in (1, 2, 3): p[x, y, z] = cerca()
    for x in range(1, 6): p[x, 1, 3] = 'stripped_spruce_log[axis=x]' if x % 2 else 'barrel[facing=up,open=false]'; p[x, 1, 0] = 'spruce_planks'; p[x, 2, 0] = 'spruce_trapdoor[facing=north,half=bottom,open=true,powered=false,waterlogged=false]'
    for i, b in enumerate(itens):
        if b: p[1 + i, 2, 3] = b
    for x in range(7):
        c = cor if x % 2 == 0 else 'white'
        for z in (0, 1): p[x, 5, z] = c + '_wool'
        for z in (2, 3, 4): p[x, 4, z] = c + '_wool'
        p[x, 4, 0] = cerca(e=x < 6, w=x > 0); p[x, 4, 1] = AR
    p[1, 3, 2] = LAMP_P; p[5, 3, 2] = LAMP_P
    tr = peca(p, x0, z0, giro)
    if npc: q = tr(3, 2); npcs[npc] = (q[0], G + 1, q[1])
    predios.append(('barraca', x0, z0, *(v + d for v, d in zip((x0, z0), (6, 4) if giro % 2 == 0 else (4, 6))), 'desenho próprio'))
def fonte(cx, cz):
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            d = max(abs(dx), abs(dz)); canto = abs(dx) == 3 and abs(dz) == 3
            if canto: por(cx + dx, G + 1, cz + dz, laje('polished_andesite')); continue
            if d == 3: por(cx + dx, G + 1, cz + dz, 'chiseled_stone_bricks' if dx == 0 or dz == 0 else 'stone_bricks')
            else: por(cx + dx, G, cz + dz, 'prismarine_bricks'); por(cx + dx, G + 1, cz + dz, 'water[level=0]')
    for y in (G + 1, G + 2): por(cx, y, cz, 'polished_andesite')
    por(cx, G, cz, 'sea_lantern')
    for a, b, fc in ((1, 0, 'west'), (-1, 0, 'east'), (0, 1, 'north'), (0, -1, 'south')): por(cx + a, G + 3, cz + b, esc('stone_brick', fc, 'top'))
    por(cx, G + 3, cz, 'chiseled_stone_bricks'); por(cx, G + 4, cz, mureta('stone_brick')); por(cx, G + 5, cz, LAMP)
def canteiro(x0, z0, x1, z1, sal=0, borda=None):
    """Grama com flores e tufos; borda opcional de sebe."""
    FL = [('short_grass', 40), ('poppy', 9), ('dandelion', 9), ('cornflower', 8), ('oxeye_daisy', 8), ('azure_bluet', 7), ('allium', 6), ('white_tulip', 5), ('fern', 8)]
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if ler(x, G, z).startswith('minecraft:grass_block') and ler(x, G + 1, z) == AR:
                if borda and (x in (x0, x1) or z in (z0, z1)): por(x, G + 1, z, folha(borda)); continue
                r = ruido(x, 5, z, sal)
                if r < .24: por(x, G + 1, z, mistura(FL, x, 6, z, sal))
def banco(x, z, facing): por(x, G + 1, z, esc('spruce', facing))
def enfeite(arq, x0, z0, giro=0, chao=-1):
    pl = ler_blueprint(JAR, arq).girada(giro)
    for (x, y, z), s in pl.b.items():
        r = converter(s, pl.te.get((x, y, z)))
        if r is None or r[0] == AR or y - chao < 1 and y - chao + G < G: continue
        por(x0 + x, y - chao + G, z0 + z, r[0], r[1])
MISC = 'medievaloak/decorations/misc/'
def praca():
    fonte(71, 67)
    enfeite(MISC + 'small_well', 84, 63)
    barraca(P0 + 2, 65, 3, 'red', ['potted_poppy', 'cake[bites=0]', None, 'hay_block[axis=y]', 'potted_cornflower'], None)
    barraca(P1 - 6, 65, 1, 'blue', ['potted_blue_orchid', None, 'cartography_table', None, 'lantern[hanging=false,waterlogged=false]'], 'mercador_de_mapas')
    barraca(P0 + 2, 88, 3, 'yellow', ['honeycomb_block', None, 'chiseled_stone_bricks', None, 'yellow_candle[candles=3,lit=false,waterlogged=false]'], 'cambista')
    barraca(P1 - 6, 88, 1, 'green', ['melon', 'pumpkin', None, 'melon', 'potted_red_mushroom'], None)
    barraca(69, P1 - 5, 2, 'orange', ['orange_wool', 'white_wool', None, 'magenta_wool', 'light_blue_wool'], None)
    barraca(84, P1 - 5, 2, 'purple', ['potted_allium', 'purple_candle[candles=2,lit=false,waterlogged=false]', None, 'amethyst_block', 'potted_fern'], None)
    for x, z, t in ((69, 87, 'oak'), (90, 87, 'oak'), (69, 74, 'birch'), (90, 74, 'birch')):   # canteiros com árvore e bancos
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if max(abs(dx), abs(dz)) == 2: por(x + dx, G + 1, z + dz, laje('stone_brick'))
                else: por(x + dx, G, z + dz, 'grass_block[snowy=false]'); por(x + dx, G + 1, z + dz, AR)
        arvore(x, z, t, 5, 2.5)
        for dx, dz in ((1, 0), (-1, 1), (0, -1), (1, 1)): por(x + dx, G + 1, z + dz, mistura([('poppy', 1), ('oxeye_daisy', 1), ('dandelion', 1)], x + dx, 0, z + dz))
    por(C, G + 1, C, AR)

def mobiliar():
    # jardim em frente e atrás do castelo
    for x0, x1 in ((63, 72), (87, 96)):
        for x in range(x0, x1 + 1):
            for z in range(51, 58): por(x, G, z, 'grass_block[snowy=false]')
        arvore((x0 + x1) // 2, 54, 'cherry', 5, 2.8); canteiro(x0, 51, x1, 57, 2, 'oak')
    # parque a leste
    for x in range(122, 132):
        for z in range(28, 50):
            r = ((x - 126.5) / 4.6) ** 2 + ((z - 39) / 8.5) ** 2 + ruido(x, 1, z, 9) * .12
            if r < .78: por(x, G, z, 'water[level=0]'); por(x, G - 1, z, 'clay' if ruido(x, 2, z) < .5 else 'sand')
            elif r < 1.15: por(x, G, z, mistura([('grass_block[snowy=false]', 5), ('coarse_dirt', 2), ('moss_block', 3)], x, 3, z))
    for x, z in ((125, 36), (128, 42), (126, 40)): por(x, G + 1, z, 'lily_pad')
    for x, z, t, h, r in ((125, 14, 'oak', 6, 3), (130, 21, 'birch', 6, 2.3), (124, 24, 'oak', 5, 2.5), (130, 53, 'oak', 6, 2.9), (123, 54, 'birch', 6, 2.3), (142, 63, 'oak', 5, 2.6), (145, 70, 'birch', 6, 2.3),
                          (15, 14, 'oak', 6, 3), (24, 14, 'birch', 6, 2.2), (16, 113, 'birch', 6, 2.2), (23, 79, 'oak', 5, 2.2), (47, 113, 'oak', 5, 2.5), (54, 113, 'birch', 6, 2.2), (117, 113, 'oak', 6, 2.8), (106, 113, 'birch', 6, 2.2),
                          (146, 89, 'oak', 5, 2.5), (145, 97, 'birch', 6, 2.2), (124, 90, 'oak', 5, 2.4), (88, 114, 'birch', 6, 2.0), (111, 146, 'oak', 5, 2.3), (126, 146, 'birch', 6, 2.2), (28, 57, 'oak', 5, 2)):
        if ler(x, G, z).startswith('minecraft:grass') and all(ler(x + a, y, z + b) == AR for a in (-1, 0, 1) for b in (-1, 0, 1) for y in range(G + 1, G + h + 2)): arvore(x, z, t, h, r)
    for x, z, h in ((60, 12, 9), (12, 62, 10), (12, 45, 9), (121, 18, 10), (147, 58, 9), (131, 112, 9), (147, 147, 9)):
        if ler(x, G, z).startswith('minecraft:grass') and all(ler(x + a, y, z + b) == AR for a in (-1, 0, 1) for b in (-1, 0, 1) for y in range(G + 1, G + h)): pinheiro(x, z, h)
    # pátio de treino do quartel
    for x in range(12, 27):
        for z in range(11, 20):
            if ler(x, G + 1, z) == AR: por(x, G, z, mistura([('coarse_dirt', 4), ('dirt_path', 3), ('gravel', 2)], x, 0, z))
    for x in (18, 20, 22): por(x, G + 1, 12, 'hay_block[axis=y]'); por(x, G + 2, 12, 'target[power=0]')
    for arq, x, z, g in (('big_log_cart', 118, 104, 0), ('small_wheat_cart', 38, 112, 0), ('roofed_carriage', 86, 113, 0), ('small_log_cart', 21, 28, 0)):
        pl = ler_blueprint(JAR, MISC + arq).girada(g)
        if all(ler(x + a, y, z + b) == AR for a in range(pl.X) for b in range(pl.Z) for y in range(G + 1, G + 5)): enfeite(MISC + arq, x, z, g)
    canteiro(11, 11, 148, 148, 1)

def retoques():
    for z in (46, 63):                                           # passagem na grade do cemitério do templo (a cripta ficava sem acesso)
        for y in (G + 1, G + 2): por(37, y, z, AR)

def postes():
    for i in list(range(6, 160, 9)):
        for a, b, d in ((A0 - 1, i, (1, 0)), (A1 + 1, i, (-1, 0))):
            if i > P1 + 2 or i < 10: poste(a, i, *d)
        for a, b, d in ((A0 - 1, i, (0, 1)), (A1 + 1, i, (0, -1))):
            if i > P1 + 2 or i < P0 - 2: poste(i, a, *d)
    for z in range(13, 58, 11): poste(57, z, 1, 0); poste(103, z, -1, 0)
    for x in range(14, 149, 10): poste(x, 114, 0, 1); poste(x + 4, 119, 0, -1)
    for z in range(88, 148, 11): poste(26, z, 1, 0); poste(32, z + 5, -1, 0)
    for i in range(14, 149, 12): poste(11, i, -1, 0); poste(148, i, 1, 0); poste(i, 11, 0, -1); poste(i, 148, 0, 1)
    for x, z in ((74, 74), (86, 74), (74, 86), (86, 86)): poste(x, z, 1 if x < C else -1, 0)
    for x, z in ((62, 62), (97, 62), (62, 97), (97, 97), (80 - 13, 80 - 5), (80 + 12, 80 - 5), (67, 85), (92, 85)): poste(x, z, 1 if x < C else -1, 0)

# =============== 5. trilhas, NPCs, luz e gravação ===============
CALCADA = ('stone_bricks', 'cobblestone', 'andesite', 'polished_andesite', 'cracked_stone_bricks', 'mossy_stone_bricks', 'mossy_cobblestone', 'gravel', 'coarse_dirt', 'dirt_path')
est = lambda x, y, z: grade.get((x, y, z))
dentro_mapa = lambda x, z: 0 <= x < L and 0 <= z < L
def trilhas():
    """Liga a entrada de cada prédio à rua mais próxima por um caminho de terra batida."""
    alc = caminhar(est, [(C, G + 1, C)], dentro_mapa)
    ocup = set()
    for _, x0, z0, x1, z1, _a in predios: ocup.update((x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1))
    ini = [c for c in alc if c[1] == G + 1 and (c[0], c[2]) not in ocup and partir(ler(c[0], G, c[2]))[0].split(':')[1] in CALCADA]
    v = caminhar(est, sorted(ini), dentro_mapa)
    for nome, x0, z0, x1, z1, arq in predios:
        if nome in ('barraca', 'castelo'): continue
        cel = [c for c in v if x0 <= c[0] <= x1 and z0 <= c[2] <= z1 and G + 1 <= c[1] <= G + 3 and '_door[' in ler(*c)] or [c for c in v if x0 <= c[0] <= x1 and z0 <= c[2] <= z1 and G + 1 <= c[1] <= G + 4 and any((c[0], y, c[2]) in grade for y in range(c[1] + 2, c[1] + 12))]
        c = min(cel, key=lambda c: (v[c][0], c))
        while c:
            for a, b in ((0, 0), (1, 0), (0, 1)):
                x, z = c[0] + a, c[2] + b
                if ler(x, G, z).startswith('minecraft:grass_block') and apoio(ler(x, G + 1, z)) is None and c[1] == G + 1:
                    por(x, G, z, mistura(TRILHA, x, 0, z)); por(x, G + 1, z, AR)
            c = v[c][1]
NPCS = {'rei': (80, 10, 30), 'capitao': (76, 7, 50), 'guilda': (51, 7, 66), 'ferreiro': (110, 8, 99), 'padeiro': (65, 7, 109), 'alquimista': (112, 8, 66), 'sacerdote': (24, 9, 48), 'taverneiro': (41, 7, 94), 'engenheiro': (77, 9, 32), 'mago_da_corte': (83, 9, 32)}
def marcadores():
    por(80, 9, 30, 'red_nether_bricks')                          # degrau do trono: chão cheio para o rei
    npcs.update(NPCS); npcs['capital'] = (C, G + 1, C)
    for i, (x, y, z) in sorted(npcs.items()):
        if apoio(est(x, y - 1, z)) != 1.0: raise ValueError('chão ruim para ' + i)
        por(x, y, z, 'soberania:marcador', ('soberania:marcador', {'npc': i}))
def soltar():
    """Tira o que cairia sozinho ao colar (tocha sem parede, flor sem terra, meia porta) e tapa água que escorreria."""
    n = 0
    while True:
        r = [c for c in list(grade) if solto(grade, c)]
        for c in r: por(*c, AR)
        n += len(r)
        if not r: break
    for c, q in list(vazamentos(grade)): por(*q, 'stone_bricks') if q[1] < c[1] else por(*c, AR); n += 1
    return n
def iluminar():
    """Onde ainda sobra escuro (sótãos, telhados, cantos), põe o bloco invisível minecraft:light."""
    lim = (L, H, L); luz = calcular_luz(grade, lim); n = 0
    esc = sorted(c for c in lugares_de_monstro(grade, lim) if luz.get(c, 0) < 2)
    for x, y, z in esc:
        if luz.get((x, y, z), 0) >= 2: continue
        q = (x, y + 1, z) if (x, y + 1, z) not in grade else (x, y, z)
        if q in grade: continue
        grade[q] = 'minecraft:light[level=14,waterlogged=false]'; n += 1; espalhar(grade, luz, [(q, 14)], lim)
    return len(esc), n
def main():
    global JAR
    JAR = sys.argv[1]; saida = sys.argv[2]
    terreno(); ruas(); muralha()
    for p in PREDIOS: construir(*p)
    praca(); retoques(); postes(); trilhas(); mobiliar(); marcadores()
    print('soltos removidos', soltar()); print('células escuras, luzes invisíveis:', *iluminar())
    gravar(saida)
def gravar(saida):
    H = max(c[1] for c in grade) + 2                              # corta o ar que sobra em cima
    bl = [grade.get((x, y, z), AR) for y in range(H) for z in range(L) for x in range(L)]
    gravar_schem(saida, L, H, L, bl, [(x, y, z, i, d) for (x, y, z), (i, d) in sorted(bes.items(), key=lambda t: (t[0][1], t[0][2], t[0][0]))])
    print('blocos', sum(1 for b in bl if b != AR), 'paleta', len(set(bl)), 'block entities com dados', len(bes), 'bytes', os.path.getsize(saida))
if __name__ == '__main__': main()
