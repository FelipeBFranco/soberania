"""Peças de construção da capital: volume, telhados, paredes com ritmo, engrenagens, cristais, luzes, móveis e o acerto final das ligações.
Convenção: y = 0 é o bloco da rua (os pés ficam em y = 1); a frente de toda obra é o sul (z maior); o norte é z menor."""
import math
from comum import *

AR = 'minecraft:air'
def M(b): return b if ':' in b else 'minecraft:' + b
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
def mix(*lista, sal=0): return lambda x, y, z: mistura(lista, x, y, z, sal)

# ---------- estados ----------
def esc(mat, facing, half='bottom'):
    """Escada; facing é o lado alto. O canto sai em conectar()."""
    if mat.startswith('immersiveengineering:'): mat = mat.replace(':', ':stairs_') ; s = mat
    else: s = mat + '_stairs'
    return '%s[facing=%s,half=%s,shape=straight,waterlogged=false]' % (s, facing, half)
def laje(mat, tipo='bottom'):
    s = mat.replace(':', ':slab_') if mat.startswith('immersiveengineering:') else mat + '_slab'
    return '%s[type=%s,waterlogged=false]' % (s, tipo)
def alca(mat, facing, half='bottom', open='true'): return '%s_trapdoor[facing=%s,half=%s,open=%s,powered=false,waterlogged=false]' % (mat, facing, half, open)
def viga(eixo): return {'y': 'create:metal_girder[axis=y,bottom=false,top=false,waterlogged=false,x=false,z=false]', 'x': 'create:metal_girder[axis=x,bottom=false,top=false,waterlogged=false,x=true,z=false]',
                        'z': 'create:metal_girder[axis=z,bottom=false,top=false,waterlogged=false,x=false,z=true]'}[eixo]
def folha(t): return ('%s_leaves[distance=7,persistent=true,waterlogged=false]' if t.startswith('ars') else 'minecraft:%s_leaves[distance=7,persistent=true,waterlogged=false]') % t
def corrente(eixo='y'): return 'chain[axis=%s,waterlogged=false]' % eixo
def rod(facing='up'): return 'end_rod[facing=%s]' % facing
def vela(cor='purple', n=3): return '%s_candle[candles=%d,lit=true,waterlogged=false]' % (cor, n)
LANT, LANT_P = 'lantern[hanging=false,waterlogged=false]', 'lantern[hanging=true,waterlogged=false]'
FROG, FROGA = 'pearlescent_froglight[axis=y]', 'ochre_froglight[axis=y]'
BULBO = 'waxed_copper_bulb[lit=true,powered=false]'
RAIO = 'lightning_rod[facing=up,powered=false,waterlogged=false]'

# ---------- paleta ----------
PERG, PERGP, PERGM, PERGC = 'create:cut_limestone_bricks', 'create:polished_cut_limestone', 'create:small_limestone_bricks', 'create:limestone_pillar[axis=y]'   # pergaminho
ePERG, ePERGP = 'create:cut_limestone_brick', 'create:polished_cut_limestone'
OCRE, OCREB = 'create:polished_cut_ochrum', 'create:cut_ochrum_bricks'                          # latão em pedra
LATAO, LATAOB = 'create:brass_casing', 'honeycomb_block'                                         # dourado vivo sem usar metal de valor
FERRO, ACO, ACOP, FUNDA = 'create:industrial_iron_block', 'immersiveengineering:sheetmetal_steel', 'immersiveengineering:sheetmetal_colored_black', 'deepslate_tiles'   # ferro escuro
ANDAIME = 'immersiveengineering:steel_scaffolding_standard'
FONTE, FONTEG, FONTEP = 'ars_nouveau:sourcestone', 'ars_nouveau:sourcestone_large_bricks', 'ars_nouveau:sourcestone_small_bricks'   # roxo escuro
MAGO, MAGOG = 'ars_nouveau:smooth_sourcestone', 'ars_nouveau:smooth_sourcestone_large_bricks'  # roxo claro
RUNA, RUNAM = 'ars_nouveau:gilded_sourcestone_mosaic', 'ars_nouveau:smooth_gilded_sourcestone_mosaic'
MARM, MARMR, MARMC = 'astralsorcery:marble_bricks', 'astralsorcery:marble_runed', 'astralsorcery:marble_chiseled'
COBRE, COBRET, TELHA = 'waxed_cut_copper', 'create:waxed_copper_tiles', 'create:waxed_copper_shingles'
eCOBRE, eTELHA, eTELHAO, eTELHAW, eTELHAE = 'waxed_cut_copper', 'create:waxed_copper_shingle', 'create:waxed_oxidized_copper_shingle', 'create:waxed_weathered_copper_shingle', 'create:waxed_exposed_copper_shingle'
VR, VM, VT = 'purple_stained_glass', 'magenta_stained_glass', 'tinted_glass'
JOURO, JFERRO, JORN, JROXA, JLISA = 'forbidden_arcanus:deorum_glass_pane', 'create:industrial_iron_window_pane', 'create:ornate_iron_window_pane', 'purple_stained_glass_pane', 'create:framed_glass_pane'
GLATAO, GCOBRE, GFERRO = 'create:brass_bars', 'create:copper_bars', 'iron_bars'
# telhado -> bloco cheio correspondente
CHEIO = {eTELHA: TELHA, eTELHAO: 'create:waxed_oxidized_copper_shingles', eTELHAW: 'create:waxed_weathered_copper_shingles', eTELHAE: 'create:waxed_exposed_copper_shingles', 'deepslate_tile': 'deepslate_tiles',
         'ars_nouveau:sourcestone': FONTE, FONTEG: FONTEG, FONTEP: FONTEP, MAGOG: MAGOG, MAGO: MAGO, 'ars_nouveau:smooth_sourcestone_small_bricks': 'ars_nouveau:smooth_sourcestone_small_bricks', 'waxed_cut_copper': COBRE, 'waxed_oxidized_cut_copper': 'waxed_oxidized_cut_copper',
         ePERG: PERG, ePERGP: PERGP, OCRE: OCRE, 'polished_deepslate': 'polished_deepslate', 'deepslate_brick': 'deepslate_bricks', 'polished_blackstone_brick': 'polished_blackstone_bricks', 'create:waxed_copper_tile': COBRET, 'create:waxed_oxidized_copper_tile': 'create:waxed_oxidized_copper_tiles',
         'brick': 'bricks', 'stone_brick': 'stone_bricks', 'spruce': 'spruce_planks', 'dark_oak': 'dark_oak_planks', 'polished_tuff': 'polished_tuff', 'tuff_brick': 'tuff_bricks', 'create:cut_scoria_brick': 'create:cut_scoria_bricks', 'polished_andesite': 'polished_andesite', 'immersiveengineering:concrete': 'immersiveengineering:concrete'}

DIR = {'south': (0, 1), 'north': (0, -1), 'east': (1, 0), 'west': (-1, 0)}
OPP = {'south': 'north', 'north': 'south', 'east': 'west', 'west': 'east'}
LADO = {'south': 'east', 'north': 'west', 'east': 'north', 'west': 'south'}      # direita de quem olha a fachada de frente

class Obra:
    """Volume com origem própria. Colar gira e desloca. Os marcadores (npc) e as áreas acompanham."""
    def __init__(s): s.b = {}; s.npc = {}; s.voa = set(); s.areas = {}; s.yaw = {}   # yaw: para onde olha o guarda (0 sul, 90 oeste, 180 norte, 270 leste)
    def por(s, x, y, z, b): s.b[x, y, z] = M(b(x, y, z) if callable(b) else b)
    def ler(s, x, y, z): return s.b.get((x, y, z), AR)
    def livre(s, x, y, z): return s.b.get((x, y, z), AR) == AR
    def se(s, x, y, z, b):
        if s.livre(x, y, z): s.por(x, y, z, b)
    def caixa(s, x0, y0, z0, x1, y1, z1, b):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                for x in range(x0, x1 + 1): s.por(x, y, z, b)
    def ar(s, x0, y0, z0, x1, y1, z1): s.caixa(x0, y0, z0, x1, y1, z1, AR)
    def contorno(s, x0, z0, x1, z1, y0, y1, b):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1): s.por(x, y, z0, b); s.por(x, y, z1, b)
            for z in range(z0 + 1, z1): s.por(x0, y, z, b); s.por(x1, y, z, b)
    def anel_esc(s, x0, z0, x1, z1, y, mat, half='bottom', fora=True):
        """Anel de escadas; fora=True: o lado alto aponta para dentro (beiral/telhado)."""
        for x in range(x0, x1 + 1): s.por(x, y, z0, esc(mat, 'south' if fora else 'north', half)); s.por(x, y, z1, esc(mat, 'north' if fora else 'south', half))
        for z in range(z0 + 1, z1): s.por(x0, y, z, esc(mat, 'east' if fora else 'west', half)); s.por(x1, y, z, esc(mat, 'west' if fora else 'east', half))
    def marcar_voo(s, *cels): s.voa.update(cels)
    def colar(s, dest, x0, y0, z0, giro=0, X=None, Z=None):
        """Cola em dest com o canto (já girado) em x0,z0. X e Z são o tamanho da planta antes do giro."""
        def tr(x, y, z):
            a, b = girar_pos(x, z, X, Z, giro) if giro else (x, z)
            return x0 + a, y0 + y, z0 + b
        for (x, y, z), b in s.b.items(): dest.b[tr(x, y, z)] = girar_estado(b, giro)
        for k, c in s.npc.items(): dest.npc[k] = tr(*c)
        for c in s.voa: dest.voa.add(tr(*c))
        return tr

# ---------- formas ----------
def disco(cx, cz, r):
    q = (r + .4) ** 2; n = int(r + 1)
    return [(x, z) for x in range(cx - n, cx + n + 1) for z in range(cz - n, cz + n + 1) if (x - cx) ** 2 + (z - cz) ** 2 <= q]
def anel(cx, cz, r):
    d = set(disco(cx, cz, r)); return [c for c in d if any((c[0] + a, c[1] + b) not in d for a, b in DIR.values())]
def cheia(o, cx, cz, r, y0, y1, b):
    for x, z in disco(cx, cz, r):
        for y in range(y0, y1 + 1): o.por(x, y, z, b)
def tubo(o, cx, cz, r, y0, y1, b, oco=True):
    a = set(anel(cx, cz, r))
    for x, z in disco(cx, cz, r):
        for y in range(y0, y1 + 1):
            if (x, z) in a: o.por(x, y, z, b)
            elif oco: o.por(x, y, z, AR)
def casca(o, dentro, cx, cz, r, y0, y1, b, oco=True):
    """Superfície de um sólido dado por dentro(dx, y, dz)."""
    n = int(r + 2)
    for y in range(y0, y1 + 1):
        for dx in range(-n, n + 1):
            for dz in range(-n, n + 1):
                if not dentro(dx, y, dz): continue
                if y > y0 and all(dentro(dx + a, y, dz + c) for a, c in DIR.values()) and dentro(dx, y + 1, dz):
                    if oco: o.por(cx + dx, y, cz + dz, AR)
                elif y == y0 and all(dentro(dx + a, y, dz + c) for a, c in DIR.values()):
                    if oco: o.por(cx + dx, y, cz + dz, AR)
                else: o.por(cx + dx, y, cz + dz, b)
def cupula(o, cx, cz, r, y, h, b, nerv=None, n=8, oco=True):
    """Cúpula de raio r e altura h; nerv = bloco das nervuras."""
    def mat(x, yy, z):
        if nerv:
            a = math.atan2(z - cz, x - cx); k = abs(math.sin(a * n / 2)) * math.hypot(x - cx, z - cz)
            if k < .62 * n / 2 and math.hypot(x - cx, z - cz) > 1.5: return nerv
        return b(x, yy, z) if callable(b) else b
    casca(o, lambda dx, yy, dz: dx * dx + dz * dz + ((yy - y) * (r + .4) / h) ** 2 <= (r + .4) ** 2, cx, cz, r, y, y + h, mat, oco)
def agulha(o, cx, cz, r, y, h, b, p=1.0, oco=True, nerv=None):
    """Telhado cônico; p > 1 deixa a ponta mais fina (curva de sino)."""
    def rr(yy): t = (yy - y) / h; return (r + .4) * max(0, 1 - t) ** p if t <= 1 else -1
    def mat(x, yy, z):
        if nerv and (x == cx or z == cz): return nerv
        return b(x, yy, z) if callable(b) else b
    casca(o, lambda dx, yy, dz: yy <= y + h and dx * dx + dz * dz <= rr(yy) ** 2, cx, cz, r, y, y + h, mat, oco)
def faixa(o, cx, cz, r, y, b):
    for x, z in anel(cx, cz, r): o.por(x, y, z, b)
def beiral(o, cx, cz, r, y, mat, half='top'):
    """Anel de escadas em volta de uma torre redonda (cornija)."""
    d = set(disco(cx, cz, r - 1))
    for x, z in anel(cx, cz, r):
        if (x, z) in d: continue
        a, b = x - cx, z - cz; f = ('west' if a > 0 else 'east') if abs(a) >= abs(b) else ('north' if b > 0 else 'south')
        o.por(x, y, z, esc(mat, f, half))

# ---------- telhados ----------
def duas_aguas(o, x0, z0, x1, z1, y, mat, eixo='x', beira=1, lado=1, oitao=None, cume=None, forro=None):
    """Telhado de duas águas com a cumeeira no eixo dado. Devolve o y da cumeeira."""
    g = (lambda a, b: (a, b)) if eixo == 'x' else (lambda a, b: (b, a)); a0, a1, b0, b1 = (x0, x1, z0, z1) if eixo == 'x' else (z0, z1, x0, x1); f0, f1 = ('south', 'north') if eixo == 'x' else ('east', 'west'); i = 0
    while True:
        p, q = b0 - beira + i, b1 + beira - i; yy = y - beira + i + 0
        if p > q: break
        for a in range(a0 - lado, a1 + lado + 1):
            if p == q: x, z = g(a, p); o.por(x, yy, z, cume or laje(mat)); continue
            x, z = g(a, p); o.por(x, yy, z, esc(mat, f0)); x, z = g(a, q); o.por(x, yy, z, esc(mat, f1))
        for a in range(a0, a1 + 1):
            for b in range(p + 1, q):
                x, z = g(a, b)
                if a in (a0, a1):
                    if oitao and yy >= y: o.por(x, yy, z, oitao)
                elif yy >= y: o.por(x, yy, z, AR)
        if p == q or q - p == 1:
            if q - p == 1:
                for a in range(a0 - lado, a1 + lado + 1):
                    for b in (p, q): x, z = g(a, b); o.por(x, yy + 1, z, cume or laje(mat))
                yy += 1
            return yy
        i += 1
def quatro_aguas(o, x0, z0, x1, z1, y, mat, beira=1, alto=99, tampa=None):
    """Telhado de quatro águas; com alto menor, para num terraço. Devolve (y, x0, z0, x1, z1) do topo."""
    a, b, c, d = x0 - beira, z0 - beira, x1 + beira, z1 + beira; yy = y; n = 0
    while a <= c and b <= d and n < alto:
        if a == c or b == d or c - a == 1 and d - b == 1 and False:
            o.caixa(a, yy, b, c, yy, d, laje(mat)); return yy, a, b, c, d
        for x in range(a, c + 1): o.por(x, yy, b, esc(mat, 'south')); o.por(x, yy, d, esc(mat, 'north'))
        for z in range(b + 1, d): o.por(a, yy, z, esc(mat, 'east')); o.por(c, yy, z, esc(mat, 'west'))
        if a + 1 <= c - 1 and b + 1 <= d - 1 and yy > y: o.ar(a + 1, yy, b + 1, c - 1, yy, d - 1)
        a += 1; b += 1; c -= 1; d -= 1; yy += 1; n += 1
    if n >= alto and a <= c and b <= d: o.caixa(a, yy, b, c, yy, d, tampa or laje(mat))
    return yy, a, b, c, d
def mansarda(o, x0, z0, x1, z1, y, mat, passos=3, beira=1, tampa=None, crista=None):
    """Parte íngreme (dois para cima, um para dentro) e topo baixo. Devolve (y, x0, z0, x1, z1) do topo."""
    a, b, c, d = x0 - beira, z0 - beira, x1 + beira, z1 + beira; ch = CHEIO[mat]; yy = y
    o.anel_esc(a, b, c, d, yy, mat); a += 1; b += 1; c -= 1; d -= 1; yy += 1
    for i in range(passos):
        o.contorno(a, b, c, d, yy, yy, ch); o.anel_esc(a, b, c, d, yy + 1, mat)
        if c - a > 1 and d - b > 1: o.ar(a + 1, yy, b + 1, c - 1, yy + 1, d - 1)
        a += 1; b += 1; c -= 1; d -= 1; yy += 2
        if a > c or b > d: return yy, a, b, c, d
    o.caixa(a, yy, b, c, yy, d, tampa or ch)
    if crista:
        for x in range(a, c + 1): o.por(x, yy + 1, b, crista); o.por(x, yy + 1, d, crista)
        for z in range(b, d + 1): o.por(a, yy + 1, z, crista); o.por(c, yy + 1, z, crista)
    return yy, a, b, c, d
def serra(o, x0, z0, x1, z1, y, mat, vidro, passo=6, parede=ACO):
    """Telhado de fábrica: dentes com vidro virado para o norte."""
    z = z1
    while z - passo + 1 >= z0 - 1:
        n = passo
        for i in range(n):
            zz = z - i; yy = y + i // 1 if i < n - 1 else y + n - 2
            if i == n - 1:
                for x in range(x0, x1 + 1):
                    for k in range(y, y + n - 1): o.por(x, k, zz, parede if x in (x0, x1) or k == y or (x - x0) % 5 == 0 else vidro)
                    o.por(x, y + n - 1, zz, laje(mat))
            else:
                for x in range(x0 - 1, x1 + 2): o.por(x, yy, zz, esc(mat, 'north'))
                for x in range(x0, x1 + 1):
                    for k in range(y, yy): o.por(x, k, zz, parede if x in (x0, x1) else AR)
        z -= n
    return z
def abobada(o, x0, z0, x1, z1, y, h, b, nerv=None, eixo='z', passo=5, tampas=True):
    """Abóbada de berço ao longo do eixo; nervuras a cada passo."""
    if eixo == 'x':
        t = Obra(); abobada(t, z0, x0, z1, x1, y, h, b, nerv, 'z', passo, tampas)
        for (x, yy, z), s in t.b.items(): o.b[z, yy, x] = trocar_eixo(s)
        return
    c = (x0 + x1) / 2; r = (x1 - x0) / 2 + .4; dentro = lambda x, yy: ((x - c) / r) ** 2 + ((yy - y) / (h + .4)) ** 2 <= 1
    for z in range(z0, z1 + 1):
        fim = z in (z0, z1)
        for x in range(x0, x1 + 1):
            for yy in range(y, y + h + 1):
                if not dentro(x, yy): continue
                pele = not (dentro(x - 1, yy) and dentro(x + 1, yy) and dentro(x, yy + 1))
                if pele: o.por(x, yy, z, nerv if nerv and (fim or (z - z0) % passo == 0) else b)
                elif fim and tampas: o.por(x, yy, z, nerv if (x - x0) % 4 == 0 and nerv else b)
                else: o.por(x, yy, z, AR)
def trocar_eixo(s):
    n, p = partir(s); q = dict(p); t = {'east': 'south', 'south': 'east', 'west': 'north', 'north': 'west'}
    if p.get('facing') in t: q['facing'] = t[p['facing']]
    if p.get('axis') in ('x', 'z'): q['axis'] = 'z' if p['axis'] == 'x' else 'x'
    return juntar(n, q)

# ---------- prédio com ritmo ----------
def marcos(a, b, vao):
    """Posições dos pilares entre a e b, com vãos perto do pedido."""
    n = max(1, round((b - a) / vao)); return sorted({round(a + (b - a) * i / n) for i in range(n + 1)})
def fachada(o, face, a0, a1, fixo, y0, h, e, vao=None, pular=(), terreo=False):
    """Uma parede com pilares salientes, janelas centradas em cada vão, peitoril e verga. a = coordenada ao longo da parede."""
    dx, dz = DIR[face]; P = (lambda a, y, d=0: (a, y, fixo + dz * d)) if dz else (lambda a, y, d=0: (fixo + dx * d, y, a))
    ms = marcos(a0, a1, vao or e['vao']); par, pil = e['parede'], e.get('pilar'); L, A = e['jan']; peit = e.get('peitoril', 2 if not terreo else 2)
    for a in range(a0, a1 + 1):
        for y in range(y0, y0 + h): o.por(*P(a, y), e['base'] if terreo and y < y0 + e.get('rodape', 1) else par)
    if pil:
        for a in ms:
            for y in range(y0 - (1 if terreo else 0), y0 + h):
                o.por(*P(a, y, 1 if e.get('sal', 1) else 0), e['base'] if terreo and y <= y0 + e.get('rodape', 1) - 1 else pil)
    for i in range(len(ms) - 1):
        if i in pular: continue
        m0, m1 = ms[i], ms[i + 1]; livre = m1 - m0 - 1; w = min(L, livre - (0 if e.get('justo') else 2))
        if w < 1: continue
        if (livre - w) % 2: w += 1 if w < L + 1 and w + 1 <= livre else -1
        s = m0 + 1 + (livre - w) // 2; alt = min(A, h - peit - 1)
        for a in range(s, s + w):
            for k in range(alt): o.por(*P(a, y0 + peit - 1 + k), e['vidro'])
            if e.get('soleira'): o.por(*P(a, y0 + peit - 2, 1), esc(e['soleira'], OPP[face], 'top')) if e.get('sal', 1) else None
            if e.get('verga'): o.por(*P(a, y0 + peit - 1 + alt, 1), laje(e['verga'], 'bottom') if e.get('sal', 1) else e['verga'])
        if e.get('moldura'):
            for k in range(alt):
                for a in (s - 1, s + w): o.por(*P(a, y0 + peit - 1 + k), e['moldura'])
            for a in range(s - 1, s + w + 1): o.por(*P(a, y0 + peit - 1 + alt), e['moldura'])
        if e.get('arco') and w >= 3 and alt >= 3:
            for a, f in ((s, 0), (s + w - 1, 1)):
                fc = (('west', 'east') if dz else ('north', 'south'))[f]; o.por(*P(a, y0 + peit - 2 + alt), esc(e['arco'], fc, 'top'))
def cornija(o, x0, z0, x1, z1, y, mat, friso=None, fora=1):
    """Friso no plano da parede e cornija saliente (escada de cabeça para baixo)."""
    if friso: o.contorno(x0, z0, x1, z1, y, y, friso)
    o.anel_esc(x0 - fora, z0 - fora, x1 + fora, z1 + fora, y, mat, 'top')
def predio(o, x0, z0, x1, z1, alturas, e, piso='spruce_planks', y0=1, pular=None, soalho=None, cornijas=True, teto=True):
    """Caixa habitável: paredes com ritmo, pisos, cornija entre andares e luz no teto. Devolve o y logo acima do último andar."""
    o.caixa(x0, y0 - 1, z0, x1, y0 - 1, z1, soalho or piso); y = y0
    for i, h in enumerate(alturas):
        o.ar(x0 + 1, y, z0 + 1, x1 - 1, y + h - 1, z1 - 1); t = i == 0 and y0 <= 3; pu = pular or {}
        for f, a, b, c in (('south', x0, x1, z1), ('north', x0, x1, z0), ('east', z0, z1, x1), ('west', z0, z1, x0)):
            fachada(o, f, a, b, c, y, h, e, pular=pu.get((f, i), ()), terreo=t)
        y += h
        if i < len(alturas) - 1 or teto: o.caixa(x0 + 1, y - 1, z0 + 1, x1 - 1, y - 1, z1 - 1, piso)
        if cornijas and e.get('cornija'): cornija(o, x0, z0, x1, z1, y - 1, e['cornija'], e.get('friso'))
        luz_teto(o, x0 + 1, z0 + 1, x1 - 1, z1 - 1, y - 2, e.get('lustre', LANT_P))
    return y
def luz_teto(o, x0, z0, x1, z1, y, b=LANT_P, passo=7):
    for x in meios(x0, x1, passo):
        for z in meios(z0, z1, passo): o.se(x, y, z, b)
def meios(a, b, passo):
    n = max(1, round((b - a + 1) / passo)); return [a + int((b - a + 1) * (i + .5) / n) for i in range(n)]
def porta(o, x, y, z, face, mat='create:brass', dupla=False, arco=None):
    """Porta (ou par) na parede; face = para onde olha quem sai. No par, x e z são a folha da esquerda de quem está fora; as dobradiças ficam nas pontas.
    Só material que abre com a mão: o deorum e as portas de ferro e de ouro só abrem com redstone."""
    mat = {'create:brass': 'waxed_copper', 'create:copper': 'waxed_oxidized_copper', 'create:andesite': 'waxed_weathered_copper', 'create:framed_glass': 'waxed_exposed_copper'}.get(mat, mat)   # as portas do Create têm block entity
    r = LADO[face]; dx, dz = DIR[r]
    for k, h in (((0, 'left'), (1, 'right')) if dupla else ((0, 'left'),)):
        a, b = x + dx * k, z + dz * k
        for q, half in ((0, 'lower'), (1, 'upper')): o.por(a, y + q, b, '%s_door[facing=%s,half=%s,hinge=%s,open=false,powered=false]' % (mat, OPP[face], half, h))
        if arco: o.por(a, y + 2, b, arco)
def lance(o, x, z, y0, n, sobe, mat, larg=1, vao=True, base=None, corrimao=None):
    """Lance de escada de n degraus a partir de (x, y0, z), subindo para 'sobe'; larg cresce para a direita de quem sobe."""
    dx, dz = DIR[sobe]; rx, rz = {'north': (1, 0), 'south': (-1, 0), 'east': (0, 1), 'west': (0, -1)}[sobe]
    for i in range(n):
        for w in range(larg):
            a, b = x + dx * i + rx * w, z + dz * i + rz * w; o.por(a, y0 + i, b, esc(mat, sobe))
            if base:
                for k in range(y0, y0 + i): o.por(a, k, b, base)
            elif i: o.por(a, y0 + i - 1, b, esc(mat, OPP[sobe], 'top'))
            if vao:
                for k in range(1, 4): o.por(a, y0 + i + k, b, AR)

# ---------- enfeites de ferro ----------
def engrenagem(o, cx, cy, cz, R, eixo, aro=COBRE, raio=FERRO, cubo=LATAO, dentes=None, esp=2, giro=0.0, furo=True):
    """Roda dentada num plano; eixo = 'x', 'y' ou 'z' (a normal). Blocos cheios."""
    n = dentes or max(8, int(R * 1.7) // 2 * 2); r = int(R + 3); cel = []
    for a in range(-r, r + 1):
        for b in range(-r, r + 1):
            d = math.hypot(a, b); t = math.atan2(b, a) + giro; m = None
            if d <= R + .4: m = aro if d > R - esp + .4 else cubo if d <= max(1, R * .22) + .3 else raio if min(abs(math.sin(t * 3)) * d, 9) < .75 else None
            elif d <= R + 1.7 and math.cos(t * n) > .25: m = aro
            if m is None and not furo and d <= R: m = 'waxed_copper_grate[waterlogged=false]'
            if m: q = {'x': (cx, cy + a, cz + b), 'y': (cx + a, cy, cz + b), 'z': (cx + a, cy + b, cz)}[eixo]; o.por(*q, m); cel.append(q)
    return cel
def relogio(o, cx, cy, cz, R, face, fundo='smooth_quartz', aro=LATAOB, luz=True):
    """Mostrador na parede: disco claro com 12 marcas e ponteiros em ferro; luz atrás das marcas."""
    dx, dz = DIR[face]; r = R + 1; rx, rz = DIR[LADO[face]]
    for a in range(-r, r + 1):
        for b in range(-r, r + 1):
            d = math.hypot(a, b)
            if d > R + .45: continue
            x, z = cx + rx * a, cz + rz * a; m = aro if d > R - .6 else fundo; o.por(x, cy + b, z, m)
    for k in range(12):
        t = k * math.pi / 6; a, b = round(math.sin(t) * (R - 1.7)), round(math.cos(t) * (R - 1.7)); o.por(cx + rx * a, cy + b, cz + rz * a, FROGA if k % 3 == 0 else BULBO)
    for t, c in ((-math.pi / 3, R * .5), (math.pi / 6, R * .72)):                            # dez e dez
        for i in range(int(c * 2) + 1): a, b = round(math.sin(t) * i / 2), round(math.cos(t) * i / 2); o.por(cx + rx * a + dx, cy + b, cz + rz * a + dz, 'polished_blackstone')
    o.por(cx + dx, cy, cz + dz, LATAOB)
def chamine(o, cx, cz, y0, h, r=2, mat='immersiveengineering:clinker_brick', banda=ACO, fumo=True):
    """Chaminé redonda que afina, com cintas de aço e boca de cobre."""
    for y in range(y0, y0 + h):
        rr = r + (1 if y < y0 + 3 else 0) if h > 12 else r; b = banda if (y - y0) % 7 == 5 else mat
        for x, z in disco(cx, cz, rr): o.por(x, y, z, b if (x, z) in anel(cx, cz, rr) or y < y0 + h - 2 else AR)
    t = y0 + h
    for x, z in anel(cx, cz, r + 1): o.por(x, t - 1, z, esc(eCOBRE, ('west' if x > cx else 'east') if abs(x - cx) >= abs(z - cz) else ('north' if z > cz else 'south'), 'top'))
    for x, z in disco(cx, cz, r):
        if (x, z) in anel(cx, cz, r): o.por(x, t, z, laje(eCOBRE))
        else: o.por(x, t - 2, z, 'hay_block[axis=y]'); o.por(x, t - 1, z, AR)
    if fumo: o.por(cx, t - 1, cz, 'campfire[facing=south,lit=true,signal_fire=true,waterlogged=false]')
def cano(o, pts, b=COBRET, junta='waxed_chiseled_copper'):
    """Cano grosso (um bloco) por uma lista de pontos alinhados, com junta em cada dobra."""
    for p, q in zip(pts, pts[1:]):
        n = max(abs(q[i] - p[i]) for i in range(3))
        for k in range(n + 1): c = tuple(p[i] + (q[i] - p[i]) * k // max(1, n) for i in range(3)); o.por(*c, junta if k in (0, n) or k % 6 == 0 else b)
def bobina(o, cx, cz, y, h=7, r=1):
    """Bobina elétrica: núcleo de ferro, anéis de cobre e ponta acesa."""
    for i in range(h):
        if r and i % 2 == 0: [o.por(x, y + i, z, 'waxed_copper_block') for x, z in disco(cx, cz, r)]
        o.por(cx, y + i, cz, FERRO)
        if r and i % 2: [o.por(cx + a, y + i, cz + b, laje(eCOBRE)) for a, b in ()]
    o.por(cx, y + h, cz, FROG)
    for f, (a, b) in DIR.items(): o.por(cx + a, y + h, cz + b, rod(f))
    o.por(cx, y + h + 1, cz, rod())
def cristal(o, cx, cz, y, h, r, voa=False, miolo=True):
    """Cristal facetado: ametista por fora, vidro roxo nas quinas e miolo aceso."""
    cel = []; m = y + h * (.62 if not voa else .5)
    for yy in range(y, y + h + 1):
        t = (yy - y) / max(1, m - y) if yy <= m else (y + h - yy) / max(1, y + h - m); rr = r * (.35 + .65 * t if yy <= m and not voa else t)
        n = int(rr + 1)
        for a in range(-n, n + 1):
            for b in range(-n, n + 1):
                d = abs(a) + abs(b)
                if d > rr + .3: continue
                pele = d + 1 > rr + .3; s = (VR if (a == 0 or b == 0) or (a + b + yy) % 3 == 0 else 'amethyst_block') if pele else (FROG if miolo else VR)
                if yy in (y, y + h) and rr < 1: s = 'amethyst_block' if yy == y else VR
                o.por(cx + a, yy, cz + b, s); cel.append((cx + a, yy, cz + b))
    if voa: o.marcar_voo(*cel)
    return cel

# ---------- luz de rua, plantas ----------
def poste(o, x, z, dx=0, dz=0, tipo='ferro', h=5):
    """Poste de rua. ferro: viga com braço e lampião; mana: pedestal roxo com luz perolada."""
    if any(not o.livre(x, y, z) for y in range(1, h + 1)): return False
    if tipo == 'mana':
        o.por(x, 1, z, RUNA); o.por(x, 2, z, 'ars_additions:sourcestone_wall'); o.por(x, 3, z, 'ars_additions:sourcestone_wall'); o.por(x, 4, z, FROG); o.por(x, 5, z, laje(FONTE)); return True
    o.por(x, 1, z, 'polished_deepslate')
    for y in range(2, h): o.por(x, y, z, viga('y'))
    o.por(x, h, z, LATAO)
    if tipo == 'duplo': bs = ((dz, dx), (-dz, -dx)) if dx or dz else ((1, 0), (-1, 0))
    else: bs = ((dx, dz),)
    for a, b in bs:
        if a or b: o.por(x + a, h, z + b, viga('x' if a else 'z')); o.por(x + a, h - 1, z + b, LANT_P)
        else: o.por(x, h + 1, z, LANT)
    return True
def arvore(o, x, z, t='oak', h=5, r=2.5, y0=0):
    tr = ('ars_nouveau:%s_archwood_log[axis=y]' if t in ('purple', 'blue') else '%s_log[axis=y]') % t; fo = folha('ars_nouveau:%s_archwood' % t if t in ('purple', 'blue') else t)
    o.por(x, y0, z, 'dirt')
    for y in range(y0 + 1, y0 + 1 + h): o.por(x, y, z, tr)
    cy = y0 + h + 1; k = int(r + 1)
    for a in range(-k, k + 1):
        for b in range(-k, k + 1):
            for c in range(-2, k + 1):
                if a * a + b * b + (c * 1.15) ** 2 + ruido(x + a, cy + c, z + b, 3) * 1.6 <= r * r + .8: o.se(x + a, cy + c, z + b, fo)
FLORES = [('short_grass', 26), ('allium', 14), ('azure_bluet', 8), ('oxeye_daisy', 7), ('cornflower', 8), ('fern', 9), ('white_tulip', 6), ('lily_of_the_valley', 6), ('pink_tulip', 6)]
def canteiro(o, x0, z0, x1, z1, borda=None, dens=.35, y0=0, sal=0):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            o.por(x, y0, z, 'grass_block[snowy=false]')
            if borda and (x in (x0, x1) or z in (z0, z1)): o.por(x, y0 + 1, z, borda)
            elif ruido(x, 5, z, sal) < dens: o.por(x, y0 + 1, z, mistura(FLORES, x, 6, z, sal))

# ---------- móveis ----------
def mesa(o, x, y, z, mat='dark_oak'): o.se(x, y, z, mat + '_fence'); o.se(x, y + 1, z, mat + '_pressure_plate[powered=false]')
def cadeira(o, x, y, z, enc, mat='dark_oak'): o.se(x, y, z, esc(mat, enc))
def assento(o, x, y, z, cor='purple'): o.se(x, y, z, 'create:%s_seat[waterlogged=false]' % cor)
def cama(o, x, y, z, facing, cor='purple'):
    dx, dz = DIR[facing]
    if o.livre(x, y, z) and o.livre(x + dx, y, z + dz): o.por(x, y, z, '%s_bed[facing=%s,occupied=false,part=foot]' % (cor, facing)); o.por(x + dx, y, z + dz, '%s_bed[facing=%s,occupied=false,part=head]' % (cor, facing)); return True
def estante(o, x0, z0, x1, z1, y, h=3, b='bookshelf'):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            for k in range(h): o.se(x, y + k, z, b)
def tapete(o, x0, z0, x1, z1, y, cor='purple', borda=None):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1): o.se(x, y, z, '%s_carpet' % (borda if borda and (x in (x0, x1) or z in (z0, z1)) else cor))
def bancada(o, x0, z0, x1, z1, y, corpo='dark_oak_planks', tampo='polished_deepslate', enfeites=()):
    k = 0
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            if o.livre(x, y, z): o.por(x, y, z, corpo if k % 2 else tampo); (enfeites and enfeites[k % len(enfeites)] and o.se(x, y + 1, z, enfeites[k % len(enfeites)])); k += 1
VASOS = ['potted_allium', 'potted_blue_orchid', 'potted_fern', 'potted_oxeye_daisy', 'potted_azalea_bush', 'potted_white_tulip']
MAQ = ['immersiveengineering:light_engineering', 'factory_blocks:factory', 'factory_blocks:metalbox', 'factory_blocks:small_pipes', 'immersiveengineering:rs_engineering', 'factory_blocks:circuit', 'factory_blocks:exhaust', 'create:copper_casing', 'create:railway_casing', 'factory_blocks:grate']
def maquina(o, x0, y, z0, w, h, d, sal=0):
    """Máquina parada: blocos de painel com quinas de aço, sem função."""
    for a in range(w):
        for b in range(h):
            for c in range(d):
                q = sum((a in (0, w - 1), b in (0, h - 1), c in (0, d - 1))); o.se(x0 + a, y + b, z0 + c, FERRO if q >= 2 and w > 2 else MAQ[int(ruido(x0 + a, y + b, z0 + c, sal) * len(MAQ))])
def quarto(o, x0, z0, x1, z1, y, cor='purple', mat='dark_oak', sal=0):
    """Dormitório no retângulo interno (cantos inclusos)."""
    None
    cama(o, x0, y, z0 + 1, 'north', cor); o.se(x0 + 1, y, z0, mat + '_planks'); o.se(x0 + 1, y + 1, z0, vela('white', 2))
    estante(o, x1, z0, x1, min(z0 + 1, z1), y, 2); o.se(x1, y, z1, mat + '_planks'); o.se(x1, y + 1, z1, VASOS[sal % 6])
def sala(o, x0, z0, x1, z1, y, cor='purple', mat='dark_oak', sal=0):
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    mesa(o, cx, y, cz, mat); cadeira(o, cx - 1, y, cz, 'west', mat); cadeira(o, cx + 1, y, cz, 'east', mat)
    estante(o, x0, z0, min(x0 + 1, x1), z0, y, 3); o.se(x0, y, z1, 'moss_block'); o.se(x0, y + 1, z1, 'azalea')
def cozinha(o, x0, z0, x1, z1, y, mat='dark_oak', sal=0):
    bancada(o, x0, z0, x1, z0, y, mat + '_planks', 'polished_deepslate', ['potted_fern', None, vela('white', 1), None, 'flower_pot'])
    o.por(x0, y, z0, 'water_cauldron[level=3]'); o.se(x0, y + 1, z0, AR)

# ---------- acerto final ----------
PLACA = lambda n: n.endswith('_pane') or n.endswith('_bars')
def _macico(s, vindo):
    """A face do bloco virada para o vizinho segura placa, cerca e muro? vindo = lado do vizinho visto deste bloco."""
    if s is None: return False
    n, p = partir(s); n = n.split(':')[1]
    if 'stairs' in n: return p.get('facing') == vindo
    if 'slab' in n: return p.get('type') == 'double'
    if 'leaves' in n or 'metal_girder' in n or n in ('melon', 'pumpkin', 'barrier') or 'jack_o' in n or 'carved_pumpkin' in n: return False
    return cubo_cheio(s)
def conectar(g):
    """Liga placas, grades, cercas e muros aos vizinhos e calcula o canto das escadas, como o jogo faria."""
    ordem = ('north', 'east', 'south', 'west'); nome = lambda s: s.split('[')[0].split(':')[1] if s else ''
    for (x, y, z), s in list(g.items()):
        n0 = s.split('[')[0]; n = n0.split(':')[1]
        if PLACA(n) or n.endswith('_fence') or n.endswith('_wall') and 'blocks:' not in n0:
            v = {d: g.get((x + DIR[d][0], y, z + DIR[d][1])) for d in ordem}; lig = {}
            for d in ordem:
                w = v[d]; k = nome(w)
                if PLACA(n): lig[d] = PLACA(k) or k.endswith('_wall') and not k.endswith('_banner') or _macico(w, OPP[d])
                elif n.endswith('_fence'): lig[d] = k.endswith('_fence') and ('steel' in k) == ('steel' in n) or k.endswith('_fence_gate') or _macico(w, OPP[d])
                else: lig[d] = k.endswith('_wall') and 'banner' not in k or PLACA(k) or k.endswith('_fence_gate') or _macico(w, OPP[d])
            if n.endswith('_wall'):
                a = g.get((x, y + 1, z)); ka = nome(a); alto = a is not None and (_macico(a, 'north') or ka.endswith('_wall'))
                reto = (lig['north'] and lig['south'] and not lig['east'] and not lig['west']) or (lig['east'] and lig['west'] and not lig['north'] and not lig['south'])
                up = not reto or a is not None and not _macico(a, 'north'); r = 'tall' if alto else 'low'
                g[x, y, z] = '%s[east=%s,north=%s,south=%s,up=%s,waterlogged=false,west=%s]' % ((n0,) + tuple(r if lig[d] else 'none' for d in ('east', 'north', 'south')) + (str(up).lower(), r if lig['west'] else 'none'))
            else: g[x, y, z] = '%s[east=%s,north=%s,south=%s,waterlogged=false,west=%s]' % ((n0,) + tuple(str(bool(lig[d])).lower() for d in ('east', 'north', 'south', 'west')))
        elif 'metal_girder' in n and 'axis=y' in s:
            t, b = nome(g.get((x, y + 1, z))), nome(g.get((x, y - 1, z)))
            q = {d: 'metal_girder' in nome(g.get((x + DIR[d][0], y, z + DIR[d][1]))) for d in ordem}
            g[x, y, z] = 'create:metal_girder[axis=y,bottom=%s,top=%s,waterlogged=false,x=%s,z=%s]' % tuple(str(k).lower() for k in ('metal_girder' in b, 'metal_girder' in t, False, False))
    esq = {'north': 'west', 'west': 'south', 'south': 'east', 'east': 'north'}
    def e(c):
        s = g.get(c)
        if s and '_stairs[' in s or s and ':stairs_' in s: p = partir(s)[1]; return p['facing'], p['half']
    novo = {}
    for (x, y, z), s in g.items():
        t = e((x, y, z)) if 'stairs' in s else None
        if not t: continue
        f, h = t; forma = 'straight'; ig = lambda d: (lambda q: q == (f, h))(e((x + DIR[d][0], y, z + DIR[d][1])))
        q = e((x + DIR[f][0], y, z + DIR[f][1]))
        if q and q[1] == h and q[0] not in (f, OPP[f]) and not ig(OPP[q[0]]): forma = 'outer_left' if q[0] == esq[f] else 'outer_right'
        else:
            q = e((x + DIR[OPP[f]][0], y, z + DIR[OPP[f]][1]))
            if q and q[1] == h and q[0] not in (f, OPP[f]) and not ig(q[0]): forma = 'inner_left' if q[0] == esq[f] else 'inner_right'
        if forma != 'straight': novo[x, y, z] = s.replace('shape=straight', 'shape=' + forma)
    g.update(novo)
