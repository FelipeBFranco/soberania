"""Prédios da capital. Cada função desenha numa Obra própria (frente = sul) ou direto no mundo m."""
from pecas import *

# ---------- estilos ----------
GOV = dict(parede=PERG, base='polished_deepslate', rodape=2, pilar=PERGC, cornija=ePERGP, friso=OCRE, vidro=JOURO, jan=(2, 4), vao=5, peitoril=2, soleira=ePERGP, verga=OCRE)
ARC = dict(parede=MARM, base=FONTEG, rodape=2, pilar=FONTE, cornija=MAGO, friso=RUNA, vidro=JROXA, jan=(2, 5), vao=5, peitoril=2, soleira=FONTEP, verga=MAGO, arco=MARM.replace('_bricks', '_BRK'))
ARC.pop('arco')
FAB = dict(parede='create:cut_scoria_bricks', base='polished_deepslate', rodape=2, pilar=ACO, cornija=eCOBRE, friso=COBRE, vidro=JFERRO, jan=(3, 4), vao=6, peitoril=2, soleira='polished_deepslate', verga='polished_deepslate')
GUI = dict(parede='deepslate_bricks', base='polished_blackstone', rodape=2, pilar='stripped_dark_oak_log[axis=y]', cornija='dark_oak', friso=OCRE, vidro=JOURO, jan=(2, 3), vao=5, peitoril=2, soleira='dark_oak', verga='dark_oak')
CASAS = {
    'perg': dict(parede=PERGM, base='tuff_bricks', rodape=2, pilar='stripped_dark_oak_log[axis=y]', cornija='dark_oak', vidro=JORN, jan=(2, 2), vao=4, peitoril=2, soleira='dark_oak', verga='dark_oak'),
    'tijolo': dict(parede='bricks', base='polished_deepslate', rodape=2, pilar=PERGP, cornija=ePERGP, vidro=JFERRO, jan=(2, 2), vao=4, peitoril=2, soleira=ePERGP, verga=ePERGP),
    'cal': dict(parede='calcite', base='deepslate_bricks', rodape=2, pilar=ACO, cornija='deepslate_tile', vidro=JLISA, jan=(2, 2), vao=4, peitoril=2, soleira='deepslate_tile', verga='deepslate_tile'),
    'cobre': dict(parede='create:cut_scoria_bricks', base='polished_deepslate', rodape=2, pilar='waxed_exposed_cut_copper', cornija=eCOBRE, vidro=JOURO, jan=(2, 2), vao=4, peitoril=2, soleira=eCOBRE, verga=eCOBRE),
    'mago': dict(parede=MARM, base=FONTEG, rodape=2, pilar=MAGO, cornija=MAGO, vidro=JROXA, jan=(2, 2), vao=4, peitoril=2, soleira=MAGO, verga=MAGO),
    'ocre': dict(parede=OCREB, base='deepslate_tiles', rodape=2, pilar='polished_deepslate', cornija='polished_deepslate', vidro=JORN, jan=(2, 2), vao=4, peitoril=2, soleira='polished_deepslate', verga='polished_deepslate'),
}

# ---------- praça ----------
def fonte(m, cx, cz):
    """Fonte com engrenagem de cobre e cristal no alto."""
    r = 6
    for x, z in disco(cx, cz, r):
        b = (x, z) in anel(cx, cz, r)
        if b: m.por(x, 0, z, 'polished_deepslate'); m.por(x, 1, z, PERGP)
        else: m.por(x, 0, z, 'sea_lantern' if (x - cx) % 4 == 0 and (z - cz) % 4 == 0 else 'prismarine_bricks'); m.por(x, 1, z, 'water[level=0]')
    for a, b in ((r, 0), (-r, 0), (0, r), (0, -r)): m.por(cx + a, 2, cz + b, LATAO); m.por(cx + a, 3, cz + b, LANT)
    tubo(m, cx, cz, 2, 0, 3, PERGP, False); cheia(m, cx, cz, 1, 0, 3, FERRO); engrenagem(m, cx, 4, cz, 3, 'y', esp=1.5); m.por(cx, 4, cz, LATAO); m.por(cx, 5, cz, LATAO); cristal(m, cx, cz, 6, 7, 1.4)
    for f, (a, b) in DIR.items(): m.por(cx + a, 5, cz + b, esc(OCRE, OPP[f]))
def relogio_da_praca(m, cx, cz):
    """Relógio de quatro faces num pilar de ferro."""
    for x in range(-1, 2):
        for z in range(-1, 2):
            m.por(cx + x, 1, cz + z, 'polished_deepslate'); m.por(cx + x, 2, cz + z, esc('polished_deepslate', 'west' if x > 0 else 'east' if x < 0 else 'north' if z > 0 else 'south') if x or z else FERRO)
    for y in range(3, 7): m.por(cx, y, cz, FERRO if y % 2 else LATAO)
    for y in range(7, 12):
        for x in range(-2, 3):
            for z in range(-2, 3):
                q = max(abs(x), abs(z))
                if q == 2 and abs(x) == abs(z): b = FERRO
                elif q == 2: b = LATAO if y in (7, 11) else FROGA if (abs(x) + abs(z) == 2 and y == 9) or (abs(x) + abs(z) == 3 and y != 9 and False) else 'smooth_quartz'
                else: b = FERRO
                m.por(cx + x, y, cz + z, b)
    for f, (a, b) in DIR.items():
        x, z = cx + a * 3, cz + b * 3; e = LADO[f]; m.por(x, 9, z, 'polished_blackstone_button[face=wall,facing=%s,powered=false]' % f); m.por(x, 10, z, alca('dark_oak', f, 'bottom')); m.por(x + DIR[e][0], 9, z + DIR[e][1], alca('dark_oak', f, 'bottom'))
    m.anel_esc(cx - 3, cz - 3, cx + 3, cz + 3, 12, 'ars_nouveau:sourcestone'); m.caixa(cx - 2, 12, cz - 2, cx + 2, 12, cz + 2, FONTE); m.anel_esc(cx - 2, cz - 2, cx + 2, cz + 2, 13, 'ars_nouveau:sourcestone'); m.anel_esc(cx - 1, cz - 1, cx + 1, cz + 1, 14, 'ars_nouveau:sourcestone'); m.por(cx, 13, cz, FONTE); m.por(cx, 14, cz, LATAO); m.por(cx, 15, cz, FROG); m.por(cx, 16, cz, rod())
    m.anel_esc(cx - 2, cz - 2, cx + 2, cz + 2, 6, OCRE, 'top')
def barraca(cor, npc=None, tema='flor'):
    """Quiosque de ferro e latão com toldo listrado; 9 x 6, balcão ao sul."""
    o = Obra()
    for x in range(9):
        for z in range(6): o.por(x, 0, z, 'polished_deepslate' if x in (0, 8) or z in (0, 5) else 'dark_oak_planks')
    for x in (0, 8):
        for z in (1, 4):
            for y in (1, 2, 3): o.por(x, y, z, viga('y'))
    for x in range(1, 8): o.por(x, 1, 4, 'dark_oak_planks' if x % 2 else LATAO); o.por(x, 1, 1, 'dark_oak_planks'); o.por(x, 2, 1, 'bookshelf' if tema in ('mapa', 'moeda') and x % 2 else 'dark_oak_planks'); o.por(x, 3, 1, 'dark_oak_planks')
    o.por(7, 1, 4, AR); o.por(7, 2, 1, 'dark_oak_planks')
    itens = {'flor': ['potted_allium', 'potted_blue_orchid', None, 'potted_pink_tulip', 'potted_fern', 'potted_oxeye_daisy'], 'mapa': [vela('purple', 2), None, None, None, 'potted_fern', None], 'moeda': [vela('yellow', 3), None, None, None, None, 'potted_dandelion'],
             'fruta': ['melon', None, 'pumpkin', None, 'melon', None], 'tecido': ['purple_wool', None, 'orange_wool', 'cyan_wool', None, 'white_wool'], 'cristal': ['amethyst_cluster[facing=up,waterlogged=false]', None, 'amethyst_block', None, 'amethyst_cluster[facing=up,waterlogged=false]', vela('magenta', 3)]}[tema]
    for i, b in enumerate(itens):
        if b: o.por(1 + i, 2, 4, b)
    if tema == 'cristal':
        for x in (1, 5): o.por(x, 1, 4, 'amethyst_block')
    for x in range(-0, 9):
        c = cor if x % 2 == 0 else 'white'
        for z, y in ((0, 5), (1, 5), (2, 5), (3, 5), (4, 4), (5, 4)): o.por(x, y, z, c + '_wool') if z < 5 else o.por(x, 4, 5, c + '_wool')
    for x in range(9): o.por(x, 4, 1, viga('x') if 0 < x < 8 else LATAO); o.se(x, 6, 2, LATAO if x in (0, 4, 8) else AR)
    o.por(2, 4, 3, LANT_P); o.por(6, 4, 3, LANT_P); o.por(2, 4, 2, AR)
    for x in (4,): o.por(x, 7, 2, LANT)
    if npc: o.npc[npc] = (4, 1, 3)
    o.ar(1, 1, 2, 7, 3, 3); o.b = {k: v for k, v in o.b.items()}
    return o

# ---------- muralha ----------
def torre_do_muro(o, cs):
    """Torre quadrada com bobina elétrica; a ronda atravessa."""
    a, b, c, d = cs - 6, cs + 6, 0, 12; T = 21
    for x in range(a, b + 1):
        for z in range(c, d + 1):
            borda = x in (a, b) or z in (c, d); canto = (x - a < 2 or b - x < 2) and (z - c < 2 or d - z < 2)
            for y in range(-4, T + 1):
                if canto and borda: q = 'polished_deepslate' if y <= 2 else ACO
                elif borda: q = 'polished_deepslate' if y <= 2 else COBRE if y in (3, 12) else (mistura([(PERG, 7), (PERGM, 2)], x, y, z))
                elif y in (0, 12, T): q = 'polished_andesite' if y else 'tuff_bricks'
                elif y < 0: q = 'stone'
                else: q = AR
                o.por(x, y, z, q)
    for f, fx in (('n', c), ('s', d)):
        for y in list(range(6, 11)) + list(range(15, 19)):
            for x in (cs - 1, cs, cs + 1): o.por(x, y, fx, VR if x == cs else FERRO)
        for y in (7, 9, 16, 18): o.por(cs, y, fx + (1 if f == 'n' else -1), FROG)
    for x in (a, b):
        for z in (5, 6):
            for y in (13, 14, 15): o.por(x, y, z, AR)
        for y in range(15, 19): o.por(x, y, 9, VR)
    for y in (1, 2): o.por(cs, y, d, AR); o.por(cs + 1, y, d, AR)
    o.por(cs, 3, d, LATAO); o.por(cs + 1, 3, d, LATAO)
    for y in range(1, T + 1): o.por(cs + 4, y, c + 1, 'create:brass_ladder[facing=south,waterlogged=false]')
    for y in (4, 11, 17): o.por(cs - 3, y if y != 11 else 11, 6, LANT_P if y != 4 else AR)
    o.por(cs - 3, 20, 6, LANT_P)
    cornija(o, a, c, b, d, T, ePERGP, OCRE, 0); o.caixa(a + 1, T, c + 1, b - 1, T, d - 1, 'polished_andesite'); o.por(cs + 4, T, c + 1, 'create:brass_ladder[facing=south,waterlogged=false]')
    for x in range(a, b + 1):
        for z in (c, d): o.por(x, T, z, OCRE); o.por(x, T + 1, z, FUNDA if (x - a) % 3 != 1 else laje('deepslate_tile'))
    for z in range(c, d + 1):
        for x in (a, b): o.por(x, T, z, OCRE); o.por(x, T + 1, z, FUNDA if (z - c) % 3 != 1 else laje('deepslate_tile'))
    for x in (a, b):
        for z in (c, d): o.por(x, T + 2, z, LATAO); o.por(x, T + 3, z, LANT)
    cheia(o, cs, 6, 3, T + 1, T + 1, 'polished_deepslate'); cheia(o, cs, 6, 2, T + 2, T + 2, LATAO); bobina(o, cs, 6, T + 3, 8, 1); faixa(o, cs, 6, 2, T + 7, COBRE)
def torre_do_portao(o, cs, sinal):
    a, b, c, d = cs - 6, cs + 6, 0, 12; T = 25
    for x in range(a, b + 1):
        for z in range(c, d + 1):
            borda = x in (a, b) or z in (c, d); canto = (x - a < 2 or b - x < 2) and (z - c < 2 or d - z < 2)
            for y in range(-4, T + 1):
                if canto and borda: q = 'polished_deepslate' if y <= 3 else PERGC if (x in (a, b) and z in (c, d)) else ACO
                elif borda: q = 'polished_deepslate' if y <= 3 else OCRE if y in (4, 12, T) else PERG
                elif y in (0, 12, T): q = 'polished_andesite' if y else 'tuff_bricks'
                elif y < 0: q = 'stone'
                else: q = AR
                o.por(x, y, z, q)
    for fx, dz in ((c, 1), (d, -1)):
        for y in list(range(6, 11)) + list(range(15, 23)):
            for x in range(cs - 2, cs + 3): o.por(x, y, fx, FERRO if abs(x - cs) == 2 else JROXA if y < 12 else VR)
            if y > 12 and y % 3 == 0: o.por(cs, y, fx + dz, FROG)
        for x in range(cs - 2, cs + 3): o.por(x, 23, fx, OCRE); o.por(x, 5, fx, OCRE)
        for y in range(24, 25): pass
    for x in (a, b):
        for z in (5, 6):
            for y in (13, 14, 15): o.por(x, y, z, AR)
        for y in range(16, 23):
            for z in (9, 10): o.por(x, y, z, VR)
    for y in (1, 2): o.por(cs, y, d, AR); o.por(cs + 1, y, d, AR)
    o.por(cs, 3, d, LATAO); o.por(cs + 1, 3, d, LATAO)
    for y in range(1, T): o.por(cs + 4, y, c + 1, 'create:brass_ladder[facing=south,waterlogged=false]')
    o.por(cs - 3, 11, 6, LANT_P); o.por(cs - 3, 24, 6, LANT_P); o.por(cs - 3, 1, 3, 'dark_oak_planks'); estante(o, cs - 4, 1, cs - 1, 1, 1, 3)
    y, p, q, r, s = mansarda(o, a, c, b, d, T, 'ars_nouveau:sourcestone', 4, 0, FONTE); y, *_ = quatro_aguas(o, p, q, r, s, y + 1, 'ars_nouveau:sourcestone', 0)
    for x in range(cs - 1, cs + 2):
        for z in range(5, 8): o.por(x, y - 1, z, LATAO)
    cristal(o, cs, 6, y, 9, 1.7)
    for x in (a, b):
        for z in (c, d): o.por(x, T, z, LATAO); o.por(x, T + 1, z, 'polished_deepslate'); o.por(x, T + 2, z, LANT)
def corpo_do_portao(o, cs, avenida):
    """Passadiço sobre a passagem, com a grade recolhida e a engrenagem do império."""
    for x in range(cs - 3, cs + 4):
        for z in range(1, 12):
            v = abs(x - cs); alto = 9 if v <= 1 else 8 if v == 2 else 7
            for y in range(alto + 1, 13): o.por(x, y, z, OCRE if z in (1, 11) and y == alto + 1 else PERG if z in (1, 11) else 'polished_deepslate')
            o.por(x, 0, z, avenida)
            for y in range(1, alto + 1): o.por(x, y, z, AR)
            for y in range(13, 20): o.por(x, y, z, (PERG if y < 18 else COBRE) if z in (1, 11) else PERGP if y == 19 else AR)
        for z in (1, 11): o.por(x, 20, z, laje(OCRE)); 
        o.por(x, 8 if abs(x - cs) <= 2 else 7, 4, GLATAO); o.por(x, 9, 4, GLATAO) if abs(x - cs) <= 1 else None
        for z in range(2, 11): o.por(x, 19, z, 'polished_andesite')
    for z in (3, 9): o.por(cs, 9, z, LANT_P)
    o.por(cs, 18, 6, LANT_P)
    for z, f in ((0, 'north'), (12, 'south')): engrenagem(o, cs, 15, z, 3, 'z', aro=COBRE, raio=LATAO, cubo=LATAOB, dentes=8, esp=1.2); o.por(cs, 15, z, FROG)
def torre_de_canto(m, cx, cz, s):
    """Torre redonda com cristal preso por quatro garras: os pilares da barreira da cidade."""
    r = 9; T = 26
    for x, z in disco(cx, cz, r):
        borda = (x, z) in set(anel(cx, cz, r)); t = math.atan2(z - cz, x - cx); nerv = abs(math.sin(t * 4)) * r < 1.0
        for y in range(-4, T + 1):
            if borda: b = 'polished_deepslate' if y <= 3 else OCREB if y in (4, 13) else COBRE if y == T - 1 else ACO if nerv else VR if (6 <= y <= 10 or 16 <= y <= 22) and abs(math.cos(t * 4)) * r < 1.0 else FERRO if (6 <= y <= 10 or 16 <= y <= 22) and abs(math.cos(t * 4)) * r < 4 else PERG
            elif y in (0, 12, T): b = 'polished_andesite'
            elif y < 0: b = 'stone'
            else: b = AR
            m.por(x, y, z, b)
    for x, z in disco(cx, cz, r - 1):                                             # luz atrás do vidro
        if (x, z) in set(anel(cx, cz, r - 1)) and abs(math.cos(math.atan2(z - cz, x - cx) * 4)) * r < 1.4:
            for y in (7, 9, 17, 20): m.por(x, y, z, FROG)
    for k in range(0, 11):
        for w in (-4, -3):
            for y in (13, 14, 15): m.por(cx + s[0] * k, y, cz + s[1] * w, AR); m.por(cx + s[0] * w, y, cz + s[1] * k, AR)
    for y in (1, 2):
        for k in (3, 4): m.por(cx + s[0] * 8, y, cz + s[1] * k, AR); m.por(cx + s[0] * 9, y, cz + s[1] * k, AR); m.por(cx + s[0] * 7, y, cz + s[1] * k, AR)
    f = 'south' if s[1] < 0 else 'north'; zl = cz + (r - 1) * (1 if s[1] < 0 else -1)
    for y in range(1, T + 1): m.por(cx, y, zl, 'create:brass_ladder[facing=%s,waterlogged=false]' % OPP[f]); m.por(cx, y, zl + (1 if s[1] < 0 else -1), m.ler(cx, y, zl + (1 if s[1] < 0 else -1)) if m.ler(cx, y, zl + (1 if s[1] < 0 else -1)) not in (AR, M(VR)) else FERRO)
    for y in (11, 25): m.por(cx + 3, y, cz, LANT_P); m.por(cx - 3, y, cz, LANT_P)
    beiral(m, cx, cz, r + 1, T, ePERGP)
    for i, (x, z) in enumerate(sorted(anel(cx, cz, r), key=lambda c: math.atan2(c[1] - cz, c[0] - cx))): m.por(x, T, z, OCRE); m.por(x, T + 1, z, FUNDA); (m.por(x, T + 2, z, FUNDA if i % 6 < 3 else laje('deepslate_tile')))
    cheia(m, cx, cz, 4, T + 1, T + 1, 'polished_deepslate'); cheia(m, cx, cz, 3, T + 2, T + 2, RUNA); cheia(m, cx, cz, 2, T + 3, T + 3, LATAO)
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for y, k in ((2, 4), (3, 5), (4, 5), (5, 5), (6, 5), (7, 5), (8, 4), (9, 4)): m.por(cx + a * k, T + y, cz + b * k, COBRE if y not in (2, 9) else LATAO)
        m.por(cx + a * 4, T + 10, cz + b * 4, rod())
    cristal(m, cx, cz, T + 4, 15, 2.6)

# ---------- trem ----------
def trem(m, x, y, z, eixo, cor):
    """Locomotiva e dois vagões parados sobre o trilho."""
    P = (lambda a, b, h: (x + a, y + h, z + b)) if eixo == 'x' else (lambda a, b, h: (x + b, y + h, z + a)); vid = 'create:framed_glass' if cor != 'purple' else VR; ch = 'immersiveengineering:sheetmetal_colored_' + cor; lat = ('north', 'south') if eixo == 'x' else ('west', 'east')
    for v in range(3):
        a0 = v * 10
        for a in range(9):
            for b in (-1, 0, 1):
                m.por(*P(a0 + a, b, 1), 'polished_deepslate' if b else 'create:railway_casing')
                for h in (2, 3): m.por(*P(a0 + a, b, h), (ch if h == 2 or a in (0, 8) else vid if a % 4 != 0 else LATAO) if b or a in (0, 8) else AR)
                m.por(*P(a0 + a, b, 4), LATAO if b == 0 and a in (2, 6) else 'polished_deepslate')
            for b in (-1, 1):
                if a in (1, 2, 6, 7): m.por(*P(a0 + a, b, 0), 'polished_blackstone')
        m.por(*P(a0 + 4, 0, 3), FROGA)
        if v < 2: m.por(*P(a0 + 9, 0, 1), FERRO)
    for h in (2, 3): m.por(*P(28, 0, h), LATAO)
    m.por(*P(29, 0, 1), LATAO); m.por(*P(29, 0, 2), 'ochre_froglight[axis=y]')
    for h in (5, 6): m.por(*P(24, 0, h), FERRO)

# ---------- palácio ----------
def palacio(m, X0, Z0):
    o = Obra(); cx = 40; B = 4                                                  # B = topo do pódio
    patio = mix((PERG, 3), ('create:cut_limestone', 4), (PERGP, 4), sal=9)
    # pódio
    for x in range(2, 79):
        for z in range(2, 51):
            for y in range(0, B + 1): o.por(x, y, z, patio if y == B else 'polished_deepslate' if y < 3 else FUNDA if x % 6 else LATAO) if x in (2, 78) or z in (2, 50) or y == B else o.por(x, y, z, 'deepslate[axis=y]')
    o.anel_esc(1, 1, 79, 51, B, ePERGP, 'top')
    for x in range(1, 80):
        for z in (1, 51):
            if not (26 < x < 54 and z == 51): o.por(x, B + 1, z, laje(OCRE)) if x % 6 else (o.por(x, B + 1, z, LATAO), o.por(x, B + 2, z, LANT))
    for z in range(2, 51):
        for x in (1, 79): o.por(x, B + 1, z, laje(OCRE)) if z % 6 else (o.por(x, B + 1, z, LATAO), o.por(x, B + 2, z, LANT))
    for i in range(B + 1):                                                       # escadaria
        for x in range(28, 53):
            for y in range(0, B - i): o.por(x, y, 51 + i, 'deepslate[axis=y]')
            o.por(x, B - i, 51 + i, esc(ePERGP, 'north') if abs(x - cx) > 2 else esc('ars_nouveau:smooth_sourcestone', 'north')) if B - i > 0 else None
            for y in range(B - i + 1, 9): o.por(x, y, 51 + i, AR) if B - i > 0 else None
        for x in (26, 27, 53, 54):
            for y in range(0, B + 2): o.por(x, y, 51 + i, 'polished_deepslate' if y < B + 1 else OCRE)
    for x in (26, 27, 53, 54):
        for y in range(6, 8): o.por(x, y, 55, PERGP)
    for x in (26, 53):
        o.caixa(x, 6, 54, x + 1, 7, 55, PERGP); o.caixa(x, 8, 54, x + 1, 8, 55, LATAO); cristal(o, x, 54, 9, 5, 1); 
    f = B + 1                                                                    # nível dos pés dentro do palácio
    # alas laterais
    ala = dict(GOV, vao=5, jan=(2, 3))
    for lado_, (a, b) in (('o', (6, 25)), ('l', (55, 74))):
        y = predio(o, a, 8, b, 42, [6, 5, 5], ala, 'dark_oak_planks', f, soalho=PERGP); yy, p, q, r, s = mansarda(o, a, 8, b, 42, y, 'ars_nouveau:sourcestone', 2, 1, FUNDA, GLATAO)
        for zz in (13, 21, 29, 37):                                              # águas-furtadas
            for xx, fc in (((a, 'west'), (b, 'east'))):
                d = DIR[fc][0]; o.caixa(min(xx, xx - d * 3), y + 1, zz - 1, max(xx, xx - d * 3), y + 3, zz + 1, PERGP); o.por(xx, y + 2, zz, JOURO); o.por(xx, y + 1, zz, JOURO); o.ar(min(xx - d, xx - d * 3), y + 1, zz, max(xx - d, xx - d * 3), y + 2, zz)
                for k in range(-1, 4):
                    o.por(xx - d * k, y + 3, zz - 1 - 0, esc('ars_nouveau:sourcestone', 'south')); o.por(xx - d * k, y + 3, zz + 1, esc('ars_nouveau:sourcestone', 'north')); o.por(xx - d * k, y + 4, zz, laje(OCRE)); o.por(xx - d * k, y + 3, zz, FONTE)
        for zz in (12, 25, 38): bobina(o, (p + r) // 2, zz, yy + 1, 3, 0)
        lance(o, b - 1 if lado_ == 'o' else a + 1, 11, f, 6, 'south', 'dark_oak', base='dark_oak_planks'); lance(o, b - 1 if lado_ == 'o' else a + 1, 20, f + 6, 5, 'south', 'dark_oak', base='dark_oak_planks')
    # grande torre: base
    e1 = dict(GOV, vao=6, jan=(3, 9), peitoril=16, pilar=ACO, sal=1, moldura=OCRE); 
    o.caixa(28, B, 6, 52, B, 30, PERGP); o.ar(29, f, 7, 51, 33, 29)
    for fc, a, b, c in (('south', 28, 52, 30), ('north', 28, 52, 6), ('east', 6, 30, 52), ('west', 6, 30, 28)): fachada(o, fc, a, b, c, f, 30, e1, terreo=True)
    def quina(a, b, c, d, y0, y1, mat, n=2):
        for x, dx in ((a, 1), (b, -1)):
            for z, dz in ((c, 1), (d, -1)):
                for i in range(-1, n):
                    for j in range(-1, n):
                        if i < 0 or j < 0 or (i == 0 or j == 0):
                            for y in range(y0, y1 + 1): o.por(x + dx * i, y, z + dz * j, mat if (y - y0) % 10 != 9 else LATAO)
    quina(28, 52, 6, 30, f, 34, ACO, 3)
    cornija(o, 28, 6, 52, 30, 34, ePERGP, COBRE); cornija(o, 28, 6, 52, 30, 35, ePERGP, OCRE, 2); o.caixa(27, 35, 5, 53, 35, 31, PERGP); o.anel_esc(26, 4, 54, 32, 35, ePERGP, 'top')
    for x in range(26, 55):
        for z in (4, 32): o.por(x, 36, z, GLATAO if (x - 26) % 7 else LATAO)
    for z in range(4, 33):
        for x in (26, 54): o.por(x, 36, z, GLATAO if (z - 4) % 7 else LATAO)
    for x in (27, 53):
        for z in (5, 31): o.caixa(x - 1, 36, z - 1, x + 1, 38, z + 1, PERGP); o.caixa(x - 1, 39, z - 1, x + 1, 39, z + 1, LATAO); cristal(o, x, z, 40, 8, 1.4)
    # corpo do relógio
    a, b, c, d = 30, 50, 8, 28
    o.contorno(a, c, b, d, 36, 57, PERG); o.ar(a + 1, 36, c + 1, b - 1, 57, d - 1); quina(a, b, c, d, 36, 58, ACO, 3)
    for y in (36, 37): o.contorno(a, c, b, d, y, y, 'polished_deepslate')
    for y in (38, 54): o.contorno(a, c, b, d, y, y, COBRE)
    for x, z, fc in ((40, d, 'south'), (40, c, 'north'), (b, 18, 'east'), (a, 18, 'west')):
        dx, dz = DIR[fc]; relogio(o, x + dx, 46, z + dz, 7, fc); rx, rz = DIR[LADO[fc]]
        engr = engrenagem(o, x, 46, z, 8, 'z' if dz else 'x', aro=COBRE, raio=PERG, cubo=PERG, dentes=16, esp=1.4)
        for k in range(-1, 2): o.por(x + dx + rx * k, 55, z + dz + rz * k, LATAO); o.por(x + dx + rx * k, 37, z + dz + rz * k, LATAO)
    cornija(o, a, c, b, d, 58, ePERGP, OCRE); o.caixa(a - 1, 59, c - 1, b + 1, 59, d + 1, PERGP); o.anel_esc(a - 2, c - 2, b + 2, d + 2, 59, ePERGP, 'top')
    for x in range(a - 2, b + 3):
        for z in (c - 2, d + 2): o.por(x, 60, z, GLATAO if (x - a) % 6 != 4 else LATAO)
    for z in range(c - 2, d + 3):
        for x in (a - 2, b + 2): o.por(x, 60, z, GLATAO if (z - c) % 6 != 4 else LATAO)
    # câmara aberta com o coração da torre
    for x, z in disco(cx, 18, 8):
        an = (x, z) in set(anel(cx, 18, 8)); t = math.atan2(z - 18, x - cx)
        for y in range(60, 73): o.por(x, y, z, (ACO if abs(math.sin(t * 4)) * 8 < 1.6 else (PERGP if y == 60 or y > 70 else JOURO if y in (61,) else AR)) if an else AR)
        o.por(x, 73, z, PERGP)
    for y in range(60, 86):
        for x, z in disco(cx, 18, 2): o.por(x, y, z, VR if (x, z) in anel(cx, 18, 2) else FROG if (x, z) == (cx, 18) else VM)
    engrenagem(o, cx, 64, 18, 6, 'y', esp=1.6); engrenagem(o, cx, 69, 18, 5, 'y', aro='waxed_oxidized_cut_copper', esp=1.6, giro=.3); 
    beiral(o, cx, 18, 10, 73, ePERGP); beiral(o, cx, 18, 9, 72, eCOBRE); faixa(o, cx, 18, 9, 73, OCRE)
    agulha(o, cx, 18, 9, 74, 22, lambda x, y, z: FONTE if y % 5 else RUNA, 1.25, oco=False, nerv=OCRE)
    for y in range(84, 88):
        for x, z in disco(cx, 18, 3): o.por(x, y, z, FONTE if y < 86 else LATAO)
    for y in range(88, 97 + 15): 
        for x, z in disco(cx, 18, 4): o.por(x, y, z, AR)
    # esfera armilar e cristal do império
    cristal(o, cx, 18, 88, 22, 3.4)
    ce = 98
    for a_ in range(-12, 13):
        for b_ in range(-12, 13):
            dd = math.hypot(a_, b_)
            if 9.6 <= dd < 10.8:
                o.por(cx + a_, ce + b_, 18, COBRE if (a_ + b_) % 5 else LATAO); o.por(cx, ce + b_, 18 + a_, COBRE if (a_ + b_) % 5 else LATAO)
            if 10.6 <= dd < 11.8: o.por(cx + a_, ce, 18 + b_, OCRE if (a_ - b_) % 6 else FROGA)
    for y in (108, 109, 110, 111): o.por(cx, y, 18, LATAO if y < 110 else RAIO)
    for sx, sz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for y, k in ((86, 3), (87, 3), (88, 2)): o.por(cx + sx * k, y, 18 + sz * k, LATAO)
        for k in range(1, 5): o.por(cx + sx * k, 88, 18 + sz * k, LATAO if k < 4 else COBRE)
    # nave: salão do trono com abóbada de vidro
    en = dict(GOV, vao=5, jan=(3, 9), peitoril=3, pilar=PERGC, moldura=OCRE)
    o.caixa(26, B, 30, 54, B, 46, PERGP); o.ar(27, f, 30, 53, 22, 45)
    for fc, a, b, c in (('south', 26, 54, 46), ('east', 30, 46, 54), ('west', 30, 46, 26)): fachada(o, fc, a, b, c, f, 18, en, terreo=True, pular=(2, 3) if fc == 'south' else ())
    cornija(o, 26, 30, 54, 46, 22, ePERGP, COBRE)
    abobada(o, 26, 31, 54, 47, 23, 10, VR, COBRE, 'z', 4); 
    for z in range(31, 48): o.por(cx, 34, z, LATAO if z % 4 != 3 else FROG) if o.ler(cx, 33, z) != AR else None
    engrenagem(o, cx, 26, 48, 5, 'z', aro=COBRE, raio=LATAO, cubo=LATAO, dentes=12, esp=1.5); o.por(cx, 26, 48, FROG); o.caixa(26, 23, 47, 54, 23, 47, OCRE)
    # pórtico
    for x in (28, 32, 36, 44, 48, 52):
        for y in range(f, 18): o.por(x, y, 49, PERGC); o.por(x, y, 49, PERGC)
        for u, v in ((1, 0), (-1, 0), (0, 1), (0, -1)): o.por(x + u, f, 49 + v, esc(ePERGP, {(1, 0): 'west', (-1, 0): 'east', (0, 1): 'north', (0, -1): 'south'}[u, v])); o.por(x + u, 17, 49 + v, esc(OCRE, {(1, 0): 'west', (-1, 0): 'east', (0, 1): 'north', (0, -1): 'south'}[u, v], 'top'))
    o.caixa(26, 18, 47, 54, 19, 50, PERGP); o.caixa(26, 19, 47, 54, 19, 50, OCRE); o.anel_esc(25, 47, 55, 51, 19, ePERGP, 'top'); o.caixa(26, 19, 47, 54, 19, 50, PERGP)
    for x in range(25, 56): o.por(x, 20, 51, GLATAO if (x - cx) % 5 else LATAO)
    for x in (34, 46): o.por(x, 17, 49, LANT_P); o.por(x, 17, 47, LANT_P)
    for x in range(37, 44):                                                      # portal
        for y in range(f, 14): o.por(x, y, 46, OCRE if x in (37, 43) or y == 13 else AR if y < 11 else JOURO)
    for x in (37, 43): o.por(x, 10, 47, 'purple_wall_banner[facing=south]')
    for z in (46,): 
        for x in range(38, 43): o.por(x, f + 5 + 0, z, OCRE)
    for x in range(9, 24, 5):
        for q in (x, 80 - x): o.por(q, B, 44, FROGA); o.por(q, B, 48, FROG)
    for x in (30, 34, 46, 50): o.por(x, B, 48, FROG)
    # torreões de frente
    for x in (8, 72):
        tubo(o, x, 44, 5, f, 26, lambda a, y, b, X=x: 'polished_deepslate' if y < f + 2 else COBRE if y in (11, 19) else JOURO if (a - X, b - 44) in ((0, 5), (5, 0), (-5, 0), (1, 5), (-1, 5), (5, 1), (-5, 1), (5, -1), (-5, -1)) and y % 8 in (5, 6, 7) else PERG)
        for y in (B, 11, 19, 26): cheia(o, x, 44, 4, y, y, 'dark_oak_planks')
        for y in (10, 18, 25): o.por(x, y, 44, LANT_P)
        beiral(o, x, 44, 6, 27, ePERGP); cheia(o, x, 44, 5, 27, 27, OCRE); cupula(o, x, 44, 5, 28, 6, FONTE, OCRE, 8); cheia(o, x, 44, 1, 34, 34, LATAO); cristal(o, x, 44, 35, 6, 1.1)
        sx = 1 if x < cx else -1
        for y in (f, f + 1): o.por(x + sx * 4, y, 41, AR); o.por(x + sx * 4, y, 42, AR); o.por(x + sx * 3, y, 41, AR); o.por(x + sx * 5, y, 42, AR); o.por(x + sx * 3, y, 40, AR); o.por(x + sx * 4, y, 40, AR); o.por(x + sx * 2, y, 40, AR); o.por(x + sx * 3, y, 42, AR)
    interior_do_palacio(o, cx, f); o.npc['capitao'] = (cx + 6, f, 48)
    # jardim da frente
    o.colar(m, X0, 0, Z0)
    for x0, x1 in ((X0 + 2, X0 + 22), (X0 + 58, X0 + 78)):
        canteiro(m, x0, Z0 + 53, x1, Z0 + 61, folha('azalea'), .4); c = (x0 + x1) // 2
        arvore(m, c - 6, Z0 + 57, 'purple', 5, 2.6); arvore(m, c + 6, Z0 + 57, 'purple', 5, 2.6)
        for u, v in disco(c, Z0 + 57, 2): m.por(u, 1, v, 'polished_deepslate')
        cheia(m, c, Z0 + 57, 1, 2, 2, LATAO); engrenagem(m, c, 6, Z0 + 57, 3, 'z', dentes=8, esp=1.3); m.por(c, 6, Z0 + 57, FROG); m.por(c, 3, Z0 + 57, FERRO)
def interior_do_palacio(o, cx, f):
    # abre a nave para a base da torre
    for x in range(31, 50):
        for y in range(f, 18): o.por(x, y, 30, AR if x not in (31, 49) and y < 17 else OCRE)
    o.caixa(29, 19, 7, 51, 19, 29, 'dark_oak_planks'); o.caixa(29, 18, 7, 51, 18, 29, AR)
    for x in range(29, 52):
        for z in range(7, 30):
            if (x - cx) % 6 == 0 or (z - 18) % 6 == 0: o.por(x, 18, z, 'stripped_dark_oak_log[axis=%s]' % ('z' if (x - cx) % 6 == 0 else 'x'))
    for x in range(cx - 6, cx + 7, 6):
        for z in (12, 18, 24): o.por(x, 18, z, FROG) if x != cx else None
    for x in (cx - 5, cx + 5): o.por(x, f + 6, 6, FROG); o.por(x, f + 5, 7, esc(OCRE, 'north', 'top')); o.por(x, f + 6, 7, FROG); o.por(x, f + 7, 7, esc(OCRE, 'north'))
    xadrez = lambda x, y, z: 'polished_deepslate' if (x + z) % 2 else PERGP
    for z in range(7, 46):
        for x in range(27 if z > 30 else 29, 54 if z > 30 else 52): o.por(x, f - 1, z, xadrez)
        for x in range(cx - 3, cx + 4):
            o.por(x, f - 1, z, RUNAM if abs(x - cx) == 3 else MAGO)
            if abs(x - cx) <= 2 and z > 15: o.por(x, f, z, 'purple_carpet' if abs(x - cx) < 2 else 'yellow_carpet')
    for z in (16, 22, 28, 34, 40):                                               # colunata acesa
        for x in (cx - 8, cx + 8):
            for y in range(f, 18): o.por(x, y, z, PERGC if y not in (f, f + 1, 17) else 'polished_deepslate' if y != 17 else OCRE)
            if z < 30: o.por(x, 17, z, OCRE)
            s = 1 if x < cx else -1; o.por(x + s, f + 3, z, FROG); o.por(x + s, f + 4, z, esc(OCRE, 'west' if s > 0 else 'east')); o.por(x + s, f + 2, z, esc(OCRE, 'west' if s > 0 else 'east', 'top'))
            for u, v in ((0, 1), (0, -1)): o.por(x + u, 17, z + v, esc(OCRE, 'north' if v > 0 else 'south', 'top'))
        if z > 30:
            for x in (cx - 8, cx + 8):
                for y in range(18, 23): o.por(x, y, z, PERGC if y < 22 else OCRE)
    for z in (36, 42):                                                           # lustres
        for y in range(20, 32): o.por(cx, y, z, corrente()) if o.ler(cx, y, z) == AR else None
        for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): o.por(cx + a, 19, z + b, LATAO if not a and not b else FROG)
    for z in (13, 20, 26): o.por(cx, 17, z, corrente()); o.por(cx, 16, z, LATAO); [o.por(cx + a, 16, z + b, viga('x' if a else 'z')) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]; [o.por(cx + a, 15, z + b, LANT_P) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
    # estrado e trono
    for i, (r_, z1) in enumerate(((7, 15), (5, 14), (4, 13))):
        y = f + i
        for x in range(cx - r_, cx + r_ + 1):
            for z in range(8, z1 + 1): o.por(x, y, z, esc(ePERGP, 'north') if z == z1 else esc(ePERGP, 'east') if x == cx - r_ else esc(ePERGP, 'west') if x == cx + r_ else RUNAM)
    t = f + 3
    for x in range(cx - 2, cx + 3):                                              # espaldar de ferro e cristal
        for y in range(t, t + 8 - abs(x - cx)): o.por(x, y, 8, 'polished_deepslate' if abs(x - cx) == 2 else VR if y > t + 1 else LATAO)
    for x in (cx - 1, cx, cx + 1): o.por(x, t + 3, 7, FROG); o.por(x, t + 5, 7, FROG)
    engrenagem(o, cx, t + 6, 7, 4, 'z', aro=COBRE, raio=LATAO, cubo=FROG, dentes=10, esp=1.3)
    o.por(cx, t, 9, esc(OCRE, 'north')); o.por(cx - 1, t, 9, LATAO); o.por(cx + 1, t, 9, LATAO); o.por(cx - 2, t, 9, 'polished_deepslate'); o.por(cx + 2, t, 9, 'polished_deepslate'); o.por(cx - 2, t + 1, 9, LANT); o.por(cx + 2, t + 1, 9, LANT)
    o.npc['rei'] = (cx, t, 11); o.npc['engenheiro'] = (cx - 6, f, 18); o.npc['mago_da_corte'] = (cx + 6, f, 18)
    # canto do engenheiro (oeste) e do mago (leste)
    maquina(o, 29, f, 9, 1, 5, 8, 3); maquina(o, 30, f, 10, 1, 3, 5, 5); engrenagem(o, 30, f + 8, 13, 3, 'x', dentes=8, esp=1.2); bancada(o, 31, 20, 31, 24, f, enfeites=[None, vela('yellow', 2), None, 'potted_fern'])
    cano(o, [(29, 14, 20), (29, 14, 27), (29, f, 27)]); bobina(o, 31, 27, f, 4, 0)
    estante(o, 51, 9, 51, 14, f, 5); cheia(o, 49, 21, 2, f - 1, f - 1, RUNA); o.por(49, f - 1, 21, FROG); o.por(49, f, 21, AR)
    for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2)): o.por(49 + a, f, 21 + b, vela('purple', 3)) if o.ler(49 + a, f, 21 + b) == AR else None
    estante(o, 51, 24, 51, 28, f, 4); o.por(49, f, 27, FONTEP); o.por(49, f + 1, 27, 'amethyst_cluster[facing=up,waterlogged=false]')
    # estandartes nas colunas da nave
    for z in (34, 40):
        for x, s in ((26, 'east'), (54, 'west')): pass
    # portas para as alas
    for x0, x1 in ((25, 26), (54, 55)):
        for x in (x0, x1):
            for z in (32, 33):
                for y in (f, f + 1, f + 2): o.por(x, y, z, AR)
            for y in range(f, f + 4): o.por(x, y, 31, OCRE); o.por(x, y, 34, OCRE)
            for z in (32, 33): o.por(x, f + 3, z, OCRE)
    # ala oeste: arquivo, gabinetes, dormitórios; ala leste: sala de guerra, laboratório, hóspedes
    for z in range(10, 41, 5): estante(o, 8, z, 12, z, f, 4); estante(o, 15, z, 18, z, f, 4)
    for z in (12, 22, 32): mesa(o, 13, f, z); cadeira(o, 13, f, z + 1, 'south')
    for z in (13, 21, 29, 37):
        bancada(o, 9, z, 11, z, f + 6, 'dark_oak_planks', 'dark_oak_planks', [None, vela('white', 2), 'potted_fern']); cadeira(o, 10, f + 6, z - 1, 'north'); estante(o, 7, z - 2, 7, z + 1, f + 6, 3)
        cama(o, 8, f + 11, z, 'west'); o.se(8, f + 11, z + 1, 'dark_oak_planks'); o.se(8, f + 12, z + 1, vela('white', 1)); cama(o, 16, f + 11, z, 'east') if z != 21 else None
    for z in range(18, 32): o.por(66, f, z, 'dark_oak_planks'); o.por(65, f, z, 'dark_oak_planks'); o.por(67, f, z, 'dark_oak_planks')
    for z in range(18, 32):
        for x in (65, 66, 67): o.por(x, f + 1, z, mistura([('green_carpet', 5), ('lime_carpet', 2), ('blue_carpet', 3), ('light_gray_carpet', 2)], x // 2, 0, z // 3))
        if z % 2 == 0: cadeira(o, 64, f, z, 'west'); cadeira(o, 68, f, z, 'east')
    estante(o, 73, 12, 73, 38, f, 3)
    for z in (12, 20, 28, 36): maquina(o, 71, f + 6, z, 3, 3, 3, z); bancada(o, 62, z, 66, z, f + 6, 'smooth_stone', 'polished_deepslate', [None, vela('purple', 1), None, 'amethyst_cluster[facing=up,waterlogged=false]'])
    for z in (13, 21, 29, 37): cama(o, 72, f + 11, z, 'east'); o.se(72, f + 11, z + 1, 'dark_oak_planks'); o.se(72, f + 12, z + 1, vela('white', 1)); cama(o, 62, f + 11, z, 'west')
    # torre: conselho, sala do relógio, coração
    for y in range(f, 35): o.por(29, y, 28, 'create:brass_ladder[facing=east,waterlogged=false]')
    for y in range(f, 35): o.por(28, y, 28, PERG) if 'pane' in o.ler(28, y, 28) else None
    o.caixa(29, 34, 7, 51, 34, 29, 'dark_oak_planks'); o.por(29, 34, 28, 'create:brass_ladder[facing=east,waterlogged=false]'); o.por(29, 19, 28, 'create:brass_ladder[facing=east,waterlogged=false]')
    for x, z in disco(cx, 18, 4): o.por(x, 20, z, 'dark_oak_slab[type=top,waterlogged=false]')
    for k in range(12): a = k * math.pi / 6; x, z = cx + round(6 * math.cos(a)), 18 + round(6 * math.sin(a)); assento(o, x, 20, z)
    luz_teto(o, 30, 8, 50, 28, 33); estante(o, 34, 7, 46, 7, 20, 4)
    o.por(29, 35, 28, 'create:brass_ladder[facing=east,waterlogged=false]'); o.por(28, 35, 28, PERGP)
    for y in (36, 37): o.por(30, y, 27, AR); o.por(30, y, 26, AR)
    for y in range(36, 61): o.por(32, y, 12, FERRO); o.por(33, y, 12, 'create:brass_ladder[facing=east,waterlogged=false]')
    o.caixa(31, 35, 9, 49, 35, 27, 'dark_oak_planks'); o.caixa(31, 58, 9, 49, 58, 27, 'dark_oak_planks')
    for y in (58, 59): o.por(33, y, 12, 'create:brass_ladder[facing=east,waterlogged=false]')
    for x in range(34, 47, 4): o.por(x, 46, 18, FERRO)
    o.caixa(32, 46, 18, 48, 46, 18, viga('x')); o.caixa(cx, 46, 9, cx, 46, 27, viga('z')); engrenagem(o, cx, 46, 18, 5, 'y', esp=1.6); o.caixa(cx, 36, 18, cx, 57, 18, FERRO); engrenagem(o, cx, 41, 18, 4, 'y', aro='waxed_oxidized_cut_copper', esp=1.4); engrenagem(o, cx, 52, 18, 6, 'y', esp=1.6)
    luz_teto(o, 32, 10, 48, 26, 57); 

# ---------- academia arcana (noroeste) ----------
def torre_mago(m, cx, cz, r, h, telha=MAGO, corpo=MARM, orbita=3, porta_='south'):
    """Torre de mago: fuste claro com espiral de runas, sala bojuda no alto, telhado em sino e cristais em órbita."""
    for x, z in disco(cx, cz, r + 1): m.por(x, 0, z, FONTEG); m.por(x, 1, z, esc(FONTEP, ('west' if x > cx else 'east') if abs(x - cx) >= abs(z - cz) else ('north' if z > cz else 'south'))) if (x, z) in anel(cx, cz, r + 1) else None
    an = set(anel(cx, cz, r))
    for x, z in disco(cx, cz, r):
        t = math.atan2(z - cz, x - cx) / (2 * math.pi)
        for y in range(1, h + 1):
            if (x, z) in an: k = (t * 14 + y) % 14; m.por(x, y, z, FONTEG if y <= 2 else RUNA if k < 1.6 else VR if k > 6.4 and k < 7.6 and y % 3 else corpo)
            else: m.por(x, y, z, 'ars_nouveau:archwood_planks' if y % 7 == 0 else AR)
    s = r + 2; b = h + 1
    beiral(m, cx, cz, r + 1, h - 1, FONTEP); beiral(m, cx, cz, s, h, FONTEP); cheia(m, cx, cz, s, b, b, FONTEG); a2 = set(anel(cx, cz, s))
    for x, z in disco(cx, cz, s):
        t = math.atan2(z - cz, x - cx)
        for y in range(b + 1, b + 7): m.por(x, y, z, (FONTE if abs(math.sin(t * 4)) * s < 1.1 else RUNA if y in (b + 1, b + 6) else JROXA) if (x, z) in a2 else AR)
    beiral(m, cx, cz, s + 1, b + 7, telha); cheia(m, cx, cz, s, b + 7, b + 7, telha); agulha(m, cx, cz, s, b + 8, s * 2 + 4, telha, 1.35, nerv=OCRE); tp = b + 8 + s * 2 + 4
    m.por(cx, tp - 1, cz, LATAO); m.por(cx, tp, cz, LATAO); m.por(cx, tp + 1, cz, FROG); m.por(cx, tp + 2, cz, rod())
    f = DIR[porta_]; g = LADO[porta_]
    for k in (0, 1): m.por(cx + f[0] * (r + 1), 1 + k, cz + f[1] * (r + 1), AR)
    m.por(cx + f[0] * r, 3, cz + f[1] * r, RUNA); porta(m, cx + f[0] * r, 1, cz + f[1] * r, porta_, 'ars_nouveau:archwood')
    l = OPP[porta_]; d = DIR[l]                                                  # escada de mão na parede oposta à porta
    for y in range(1, b + 2): m.por(cx + d[0] * (r - 1), y, cz + d[1] * (r - 1), 'create:brass_ladder[facing=%s,waterlogged=false]' % porta_); m.por(cx + d[0] * r, y, cz + d[1] * r, corpo if y <= h else FONTEG)
    for y in range(7, h, 7): m.por(cx, y - 1, cz, LANT_P); estante(m, cx - r + 1, cz, cx - r + 1, cz + 1, y + 1, 3) if (y // 7) % 2 else estante(m, cx + r - 1, cz - 1, cx + r - 1, cz, y + 1, 2)
    m.por(cx, b + 6, cz, corrente()); m.por(cx, b + 5, cz, FROG); cristal(m, cx + 1, cz + 1, b + 1, 4, 1) if s > 6 else m.por(cx + 1, b + 1, cz + 1, FROG)
    for x, z in ((cx - s + 1, cz), (cx + s - 1, cz)): estante(m, x, z - 1, x, z + 1, b + 1, 3)
    for k in range(orbita):
        a = k * 2 * math.pi / orbita + r; cristal(m, cx + round(math.cos(a) * (s + 5)), cz + round(math.sin(a) * (s + 5)), b + 3 + k * 4, 5, 1, voa=True)
    return b
def ponte_de_luz(m, x0, z0, x1, z1, y):
    """Passarela de vidro roxo iluminada, reta, com guarda-corpo de latão."""
    ex = z0 == z1
    for t in range(min(x0, x1) if ex else min(z0, z1), (max(x0, x1) if ex else max(z0, z1)) + 1):
        for w in range(-2, 3):
            x, z = (t, z0 + w) if ex else (x0 + w, t)
            if abs(w) == 2: m.por(x, y, z, OCRE); m.por(x, y + 1, z, GLATAO); m.se(x, y - 1, z, esc(OCRE, {(True, 2): 'north', (True, -2): 'south', (False, 2): 'west', (False, -2): 'east'}[ex, w], 'top'))
            else:
                m.por(x, y, z, VR); m.por(x, y - 1, z, FROG if w == 0 and t % 3 == 0 else VM if w == 0 else AR) if w == 0 else None
                for k in (1, 2, 3): m.por(x, y + k, z, AR)
def academia(m, por):
    # ----- santuário da fonte -----
    cx, cz = 51, 48; r = 13
    for x, z in disco(cx, cz, r + 3): m.por(x, 1, z, MARM if (x, z) not in anel(cx, cz, r + 3) else esc(FONTEP, ('west' if x > cx else 'east') if abs(x - cx) >= abs(z - cz) else ('north' if z > cz else 'south'))); 
    an = set(anel(cx, cz, r))
    for x, z in disco(cx, cz, r):
        t = math.atan2(z - cz, x - cx); d = math.hypot(x - cx, z - cz); pil = abs(math.sin(t * 6)) * r < 1.3; jan = abs(math.cos(t * 6)) * r < 2.6
        for y in range(2, 15):
            if (x, z) in an: m.por(x, y, z, FONTEG if y <= 3 else RUNA if y == 13 else FONTE if pil else MARMC if y == 12 else JROXA if jan and 5 <= y <= 11 else MARM)
            else: m.por(x, y, z, AR)
        m.por(x, 1, z, RUNAM if 7.2 < d < 8.4 or d < 1.6 and False else MAGO if d < 3 else FROG if abs(d - 5) < .5 and abs(math.sin(t * 4)) < .2 else VR if abs(d - 5) < .5 else MARM if (x + z) % 2 else FONTEP)
    for k in range(12):                                                          # contrafortes
        t = k * math.pi / 6; x, z = cx + round(math.cos(t) * (r + 1)), cz + round(math.sin(t) * (r + 1))
        for y in range(2, 13): m.por(x, y, z, FONTE if y > 3 else FONTEG)
        m.por(x, 13, z, LATAO); m.por(x, 14, z, LANT)
    beiral(m, cx, cz, r + 1, 14, MAGO); faixa(m, cx, cz, r, 14, RUNA)
    for k in range(12): t = k * math.pi / 6; m.por(cx + round(math.cos(t) * (r + 1)), 14, cz + round(math.sin(t) * (r + 1)), LATAO); m.por(cx + round(math.cos(t) * (r + 1)), 15, cz + round(math.sin(t) * (r + 1)), LANT)
    cupula(m, cx, cz, r - 1, 15, 11, MAGO, OCRE, 12)
    tubo(m, cx, cz, 3, 25, 30, lambda x, y, z: OCRE if y in (25, 30) else VR); beiral(m, cx, cz, 4, 30, OCRE); agulha(m, cx, cz, 3, 31, 6, FONTE, 1.2); m.por(cx, 37, cz, LATAO); cristal(m, cx, cz, 38, 7, 1.3)
    # nave de entrada
    a, b, c, d = cx - 6, cx + 6, cz + 12, cz + 23
    for x in range(a, b + 1):
        for z in range(c, d + 1):
            for y in range(1, 11): 
                bd = x in (a, b) or z == d
                if (x - cx) ** 2 + (z - cz) ** 2 <= (r - .6) ** 2: continue
                m.por(x, y, z, MARM if y == 1 else (FONTEG if y <= 3 else RUNA if y == 10 else FONTE if (z - d) % 4 == 0 and x in (a, b) or x in (a, b) and z == d else JROXA if x in (a, b) and (z - d) % 4 == 2 and 5 <= y <= 8 else MARM) if bd else AR)
    abobada(m, a, c + 1, b, d, 11, 6, MAGO, OCRE, 'z', 4); 
    for z in range(cz + 14, d, 4): [m.por(x, 7, z, FROG) or m.por(x, 6, z, esc(OCRE, f_, 'top')) or m.por(x, 8, z, esc(OCRE, f_)) for x, f_ in ((a + 1, 'west'), (b - 1, 'east'))]
    for x, y in ((q[0], q[1]) for q in disco(cx, 12, 3)):
        m.por(x, y, d, VR if (x, y) not in anel(cx, 12, 3) else RUNA); m.por(x, y, d - 1, AR)
    m.por(cx, 12, d, FROG); m.por(cx, 12, d - 2, FROG); m.por(cx, 13, d - 2, corrente()); m.por(cx, 14, d - 2, corrente()); m.por(cx, 15, d - 2, corrente())
    for x in range(cx - 4, cx + 5):                                               # abre a nave para a rotunda
        for y in range(2, 10):
            for z in range(cz + 11, cz + 14): m.por(x, y, z, AR if abs(x - cx) < 4 and y < 9 else RUNA) if (x, z) in an or m.ler(x, y, z) != AR else None
    for i in range(1, 3): 
        for x in range(cx - 4, cx + 5): m.por(x, 1, d + 1, esc(FONTEP, 'north')); 
    porta(m, cx, 2, d, 'south', 'ars_nouveau:archwood', True); m.caixa(cx - 1, 4, d, cx + 2, 4, d, RUNA)
    for y in (2, 3): m.por(cx - 1, y, d, FONTE); m.por(cx + 2, y, d, FONTE)
    for x in (cx - 4, cx + 4):                                                   # lancetas de cristal dos dois lados da porta
        for y in range(4, 10): m.por(x, y, d, VR if 4 < y < 9 else RUNA); m.por(x - 1, y, d, FONTE); m.por(x + 1, y, d, FONTE)
        m.por(x, 3, d + 1, LATAO); m.por(x, 4, d + 1, LANT); m.por(x, 2, d + 1, FONTE)
    for x in (cx - 1, cx, cx + 1, cx + 2): m.por(x, 5, d + 1, laje(FONTEP)); m.por(x, 7, d, RUNA if x in (cx, cx + 1) else MARMC)
    for x in (cx - 8, cx + 8):                                                   # agulhas da fachada
        tubo(m, x, d - 1, 2, 1, 17, lambda X, y, Z: FONTEG if y <= 3 else RUNA if y in (10, 17) else VR if (X == x or Z == d - 1) and y in (6, 7, 13, 14) else MARM, False); beiral(m, x, d - 1, 3, 18, MAGO); cheia(m, x, d - 1, 2, 18, 18, MAGO); agulha(m, x, d - 1, 2, 19, 11, FONTE, 1.1); m.por(x, 30, d - 1, LATAO); m.por(x, 31, d - 1, rod())
    # interior do santuário
    for k in range(8):
        t = (k + .5) * math.pi / 4; x, z = cx + round(math.cos(t) * 9), cz + round(math.sin(t) * 9)
        for y in range(2, 15): m.por(x, y, z, FONTE if y in (2, 14) else 'create:calcite_pillar[axis=y]')
        m.por(x, 15, z, LATAO); m.por(x, 13, z + (1 if z < cz else -1), LANT_P) if m.ler(x, 14, z + (1 if z < cz else -1)) != AR else None
    for i, q in enumerate((4, 3)): cheia(m, cx, cz - 5, q, 2 + i, 2 + i, RUNAM if i else FONTEG); beiral(m, cx, cz - 5, q + 1, 2 + i, FONTEP, 'bottom')
    cristal(m, cx, cz - 5, 4, 10, 2)
    m.npc['sacerdote'] = (cx, 2, cz + 1)
    for z in range(cz + 4, cz + 9, 2):
        for x in list(range(cx - 6, cx - 2)) + list(range(cx + 3, cx + 7)): m.se(x, 2, z, esc('ars_nouveau:archwood', 'south'))
    for a_, b_ in ((-3, 0), (3, 0)): m.se(cx + a_, 2, cz + b_, FONTEP); m.se(cx + a_, 3, cz + b_, vela('purple', 4))
    for y in range(18, 25): m.por(cx, y, cz + 2, corrente())
    for u, v in disco(cx, cz + 2, 1): m.por(u, 17, v, FROG if (u, v) != (cx, cz + 2) else LATAO)
    # ----- grande biblioteca -----
    o = Obra(); e = dict(ARC, vao=6, jan=(3, 4)); y = predio(o, 1, 1, 11, 38, [6, 6], e, 'ars_nouveau:archwood_planks', 1, soalho=FONTEP, pular={('west', 0): (2, 3)}, teto=False)
    o.ar(2, 11, 2, 10, 12, 37); abobada(o, 1, 1, 11, 38, y, 6, VR, OCRE, 'z', 4); 
    for z in range(5, 35, 6): estante(o, 8, z, 10, z, 1, 4); estante(o, 2, z, 3, z, 1, 4); estante(o, 8, z + 3, 10, z + 3, 7, 3); estante(o, 2, z + 3, 4, z + 3, 7, 3); mesa(o, 9, 1, z + 2); cadeira(o, 9, 1, z + 3, 'south')
    for z in range(8, 33, 8): o.ar(5, 6, z - 2, 7, 6, z + 2); [o.se(5 + k, 7, zz, GLATAO) for k in (0, 1, 2) for zz in (z - 3, z + 3)]; [o.se(q, 7, z + k, GLATAO) for q in (4, 8) for k in range(-2, 3)]
    for z in (4, 12, 20, 28, 35): o.por(6, 17, z, corrente()); o.por(6, 16, z, LANT_P)
    lance(o, 2, 30, 1, 6, 'south', 'ars_nouveau:archwood', base='ars_nouveau:archwood_planks'); o.ar(2, 7, 28, 3, 9, 36)
    porta(o, 1, 1, 19, 'west', 'ars_nouveau:archwood', True); o.caixa(1, 3, 18, 1, 3, 21, RUNA); o.caixa(0, 4, 17, 0, 4, 22, esc(FONTEP, 'east', 'top'))
    for z in (19, 18): o.ar(0, 1, z, 0, 2, z)
    por('biblioteca', o, 67, 25, 0, 13, 40)
    # ----- observatório -----
    x0, z0, r = 34, 33, 8; an = set(anel(x0, z0, r)); H = 27
    for x, z in disco(x0, z0, r):
        t = math.atan2(z - z0, x - x0); pil = abs(math.sin(t * 4)) * r < 1.2
        for y in range(1, H + 1): m.por(x, y, z, (FONTEG if y <= 3 else COBRE if y in (10, 19, H) else ACO if pil else VR if abs(math.cos(t * 4)) * r < 1.5 and y % 9 in (4, 5, 6, 7) else PERG) if (x, z) in an else 'dark_oak_planks' if y in (10, 19, H) else AR)
    beiral(m, x0, z0, r + 1, H, eCOBRE); beiral(m, x0, z0, r + 2, H + 1, eCOBRE); cheia(m, x0, z0, r + 1, H + 1, H + 1, 'polished_deepslate')
    for x, z in anel(x0, z0, r + 2): m.por(x, H + 2, z, GLATAO)
    cupula(m, x0, z0, r, H + 2, 9, 'create:waxed_oxidized_copper_tiles', COBRE, 8)
    for y in range(H + 3, H + 12):                                                # fenda e telescópio, para o sudeste
        for k in range(2, 11):
            for w in (-1, 0, 1):
                x, z = x0 + k, z0 + k + w
                if m.ler(x, y, z) != AR and y > H + 4: m.por(x, y, z, AR)
    for k in range(0, 13):
        x, y, z = x0 + (k * 7) // 10, H + 4 + (k * 8) // 10, z0 + (k * 7) // 10
        for u, v, w in ((0, 0, 0), (1, 0, 0), (0, 0, 1), (0, 1, 0), (1, 1, 0), (0, 1, 1)): m.por(x + u, y + v, z + w, COBRET if k % 4 else LATAO)
    m.por(x, y + 1, z + 1, VR); m.por(x + 1, y + 1, z, VR); m.por(x + 1, y + 1, z + 1, VR); cheia(m, x0, z0, 2, H + 2, H + 3, FERRO)
    for y in range(1, H + 2): m.por(x0 - r + 1, y, z0, 'create:brass_ladder[facing=east,waterlogged=false]'); m.por(x0 - r, y, z0, FERRO)
    for y in (9, 18, 26): luz_teto(m, x0 - 3, z0 - 3, x0 + 3, z0 + 3, y)
    for y in (1, 11, 20): estante(m, x0 - 2, z0 - r + 1, x0 + 2, z0 - r + 1, y, 3); mesa(m, x0 + 2, y, z0 + 2); cadeira(m, x0 + 3, y, z0 + 2, 'east')
    engrenagem(m, x0, 12, z0, 3, 'y', dentes=8, esp=1.3); m.por(x0, 11, z0, FERRO)
    porta(m, x0, 1, z0 + r, 'south', 'create:copper'); m.por(x0, 3, z0 + r, LATAO); m.por(x0, H + 2, z0 + r, AR); m.por(x0, H + 3, z0 + r, AR); m.por(x0, H + 2, z0 + r - 1, AR); m.por(x0, H + 3, z0 + r - 1, AR)
    # ----- torres e pontes -----
    torre_mago(m, 31, 60, 5, 30, FONTE); torre_mago(m, 31, 79, 4, 21, MAGO, orbita=2, porta_='east'); torre_mago(m, 73, 77, 4, 26, MAGO, porta_='west')
    ponte_de_luz(m, 32, 42, 32, 55, 19); ponte_de_luz(m, 31, 65, 31, 75, 14)
    for x, y, z in ((32, 20, 41), (32, 20, 55), (31, 15, 65), (31, 15, 75)):
        for k in (0, 1): m.por(x, y + k, z, AR)
    # ----- jardim de cristais -----
    for x, z, h, r in ((40, 78, 11, 2), (43, 82, 6, 1.2), (40, 83, 5, 1), (62, 79, 12, 2.2), (65, 84, 6, 1.2), (59, 84, 5, 1)):
        for u, v in disco(x, z, 2): m.por(u, 0, v, 'moss_block')
        cristal(m, x, z, 1, h, r)
    for x0, x1 in ((38, 47), (55, 67)):
        for x in range(x0, x1 + 1):
            for z in range(76, 87):
                if m.livre(x, 1, z): 
                    m.por(x, 0, z, 'moss_block' if ruido(x, 0, z) < .4 else 'grass_block[snowy=false]')
                    if x in (x0, x1) or z in (76, 86): m.por(x, 1, z, laje(FONTEP))
                    elif ruido(x, 5, z) < .4: m.por(x, 1, z, mistura([('allium', 4), ('short_grass', 4), ('fern', 2), ('amethyst_cluster[facing=up,waterlogged=false]', 0), ('blue_orchid', 3)], x, 6, z))
    for x, z in ((47, 80), (55, 80)): poste(m, x, z, tipo='mana') if m.livre(x, 1, z) else None
    for z in range(72, 88): m.por(cx, 0, z, VR); m.por(cx, -1, z, FROG if z % 2 else 'amethyst_block')

# ---------- indústria (nordeste) ----------
def gasometro(m, cx, cz, r, h, cor=VR):
    for x, z in disco(cx, cz, r):
        t = math.atan2(z - cz, x - cx)
        for y in range(0, h + 1):
            if (x, z) in anel(cx, cz, r): m.por(x, y, z, 'polished_deepslate' if y <= 1 else COBRE if y in (2, h) else ACOP if abs(math.sin(t * 4)) * r < .9 else cor if 4 <= y <= h - 3 and abs(math.cos(t * 4)) * r < 1.2 else 'immersiveengineering:sheetmetal_iron')
            elif y in (0, h): m.por(x, y, z, 'polished_deepslate')
            else: m.por(x, y, z, FROG if y % 3 == 1 and (x, z) in anel(cx, cz, r - 1) else 'amethyst_block' if (x, z) in anel(cx, cz, r - 1) else AR)
    cupula(m, cx, cz, r - 1, h + 1, 3, 'immersiveengineering:sheetmetal_iron', COBRE, 8, oco=False); m.por(cx, h + 4, cz, LATAO); m.por(cx, h + 5, cz, LANT)
    for k in range(8):
        t = (k + .5) * math.pi / 4; x, z = cx + round(math.cos(t) * (r + 1.6)), cz + round(math.sin(t) * (r + 1.6))
        for y in range(1, h + 5): m.por(x, y, z, viga('y'))
        m.por(x, h + 5, z, LATAO)
    for x, z in anel(cx, cz, r + 1.6): m.se(x, h + 4, z, COBRE)
def torre_tesla(m, cx, cz, h=16):
    cheia(m, cx, cz, 3, 0, 1, 'polished_deepslate'); cheia(m, cx, cz, 2, 2, 2, LATAO)
    for y in range(3, h):
        for x, z in disco(cx, cz, 1): m.por(x, y, z, 'waxed_copper_block' if y % 2 else FERRO)
    beiral(m, cx, cz, 2, h - 1, eCOBRE)
    for x, z in anel(cx, cz, 3): m.por(x, h, z, COBRE); m.por(x, h + 1, z, COBRE)
    cheia(m, cx, cz, 2, h, h + 1, FERRO); cheia(m, cx, cz, 1, h + 2, h + 2, LATAO); m.por(cx, h + 3, cz, FROG); m.por(cx, h + 4, cz, rod())
    for x, z, f in ((4, 0, 'east'), (-4, 0, 'west'), (0, 4, 'south'), (0, -4, 'north')): m.por(cx + x, h, cz + z, rod(f))
def industria(m, por):
    # ----- casa de força -----
    o = Obra(); e = dict(FAB, vao=6, jan=(3, 6)); y = predio(o, 1, 1, 25, 21, [10], e, 'polished_deepslate', 1, pular={('south', 0): (1, 2)}, soalho='immersiveengineering:concrete_tile', teto=False)
    abobada(o, 1, 1, 25, 21, y, 7, TELHA, ACO, 'x', 6)
    for x in range(3, 24): o.por(x, y + 8, 11, LATAO if x % 6 == 1 else 'create:framed_glass'); o.por(x, y + 8, 10, 'create:framed_glass'); o.por(x, y + 8, 12, 'create:framed_glass'); o.por(x, y + 9, 11, laje('deepslate_tile')); o.ar(x, y + 7, 10, x, y + 7, 12)
    for x in range(10, 17):                                                      # portão largo
        for yy in range(1, 8): o.por(x, yy, 21, OCRE if x in (10, 16) or yy == 7 else AR if yy < 6 else JFERRO)
    for x0 in (3, 11, 19):                                                       # geradores
        maquina(o, x0, 1, 3, 5, 4, 5, x0); engrenagem(o, x0 + 2, 7, 5, 3, 'z', dentes=8, esp=1.2); o.por(x0 + 2, 5, 5, FERRO); o.por(x0 + 2, 6, 5, FERRO); cano(o, [(x0 + 2, 5, 3), (x0 + 2, 9, 3), (x0 + 2, 9, 1)]); cristal(o, x0 + 2, 11, 1, 6, 1.2); [o.por(x0 + 2 + a, 1, 11 + b, 'polished_deepslate') for a in (-1, 0, 1) for b in (-1, 0, 1) if a and b]
    for z in (15, 18): maquina(o, 2, 1, z, 2, 3, 2, z); maquina(o, 22, 1, z, 3, 3, 2, z + 9)
    for x in (4, 13, 22): 
        for z in (8, 16): o.por(x, y + 4, z, viga('x')); o.por(x, y + 3, z, corrente()); o.por(x, y + 2, z, LANT_P)
    for z in range(2, 21): o.se(7, y - 1, z, viga('z')); o.se(19, y - 1, z, viga('z'))
    for x in (1, 25):
        for z in (4, 11, 18): pass
    por('casa de força', o, 178, 31, 0, 27, 23)
    for x, h in ((183, 38), (191, 44), (199, 38)): chamine(m, x, 27, 1, h, 2)
    for x in (183, 191, 199): cano(m, [(x, 8, 29), (x, 8, 32)])
    torre_tesla(m, 181, 59); torre_tesla(m, 201, 59)
    gasometro(m, 185, 74, 6, 13); gasometro(m, 200, 74, 6, 13, 'cyan_stained_glass')
    cano(m, [(185, 9, 67), (185, 9, 62), (191, 9, 62), (191, 9, 53)]); cano(m, [(200, 9, 67), (200, 9, 64), (195, 9, 64), (195, 9, 53)])
    for x, z in ((185, 63), (191, 57), (200, 65), (195, 58)):
        for y in range(1, 9): m.se(x, y, z, viga('y'))
    # ----- fábrica de engrenagens -----
    o = Obra(); e = dict(FAB, parede='create:cut_andesite_bricks', vao=6, jan=(4, 5)); o.caixa(1, 0, 1, 19, 0, 36, 'immersiveengineering:concrete_tile')
    y = predio(o, 1, 1, 19, 36, [9], e, 'polished_deepslate', 1, pular={('south', 0): (1,), ('west', 0): (3,)}, soalho='immersiveengineering:concrete_tile', teto=False)
    serra(o, 1, 1, 19, 36, y, 'create:waxed_exposed_copper_shingle', 'create:framed_glass', 6)
    for x in range(7, 14):
        for yy in range(1, 6): o.por(x, yy, 36, OCRE if x in (7, 13) or yy == 5 else AR)
    for z in range(16, 21):
        for yy in range(1, 6): o.por(1, yy, z, OCRE if z in (16, 20) or yy == 5 else AR); o.por(0, yy, z, AR) if 0 < yy < 5 else None
    for i, z in enumerate((5, 13, 23, 31)): maquina(o, 14, 1, z - 1, 4, 3, 3, z); engrenagem(o, 16, 6, z, 3, 'x' if i % 2 else 'z', dentes=8, esp=1.2); o.por(16, 4, z, FERRO); o.por(16, 5, z, FERRO) if i % 2 == 0 else None; bancada(o, 5, z, 7, z, 1, 'smooth_stone', 'polished_deepslate', ['waxed_copper_block', None, None])
    for z in range(2, 36): o.se(10, 8, z, viga('z'))
    for z in range(4, 36, 6): o.por(10, 7, z, LANT_P); o.por(4, 8, z, LANT_P) if o.ler(4, 9, z) != AR else None
    engrenagem(o, 10, 13, 37, 5, 'z', dentes=12, esp=1.6); o.por(10, 13, 37, FROG); o.caixa(8, 10, 36, 12, 16, 36, FERRO)
    por('fábrica', o, 214, 26, 0, 21, 38)
    chamine(m, 229, 24, 1, 32, 1, 'bricks')
    cano(m, [(204, 9, 40), (214, 9, 40)]); cano(m, [(204, 9, 43), (214, 9, 43)], 'create:waxed_oxidized_copper_tiles')
    for z in (40, 43):
        for x in (206, 213):
            for y in range(1, 9): m.por(x, y, z, viga('y'))
    # ----- roda d'água no canal -----
    for x in (209, 210): engrenagem(m, x, 4, 56, 6, 'x', aro='dark_oak_planks', raio='stripped_dark_oak_log[axis=y]', cubo=LATAO, dentes=12, esp=1.4)
    for x in range(205, 215): m.por(x, 4, 56, FERRO)
    for x in (205, 206, 213, 214):
        for y in range(0, 4): m.por(x, y, 56, 'polished_deepslate')
    # ----- cais e guindaste -----
    for x in (216, 222):
        for z in (70, 78):
            for y in range(1, 15): m.por(x, y, z, ANDAIME)
            m.por(x, 0, z, 'polished_deepslate')
    for z in (70, 78):
        for x in range(205, 230): m.por(x, 15, z, viga('x'))
    for x in range(205, 230, 3): 
        for z in range(71, 78): m.por(x, 15, z, viga('z'))
    m.caixa(215, 16, 72, 220, 16, 76, 'polished_deepslate'); m.caixa(215, 17, 72, 220, 19, 76, 'immersiveengineering:sheetmetal_colored_orange'); m.caixa(216, 18, 72, 219, 18, 76, 'create:framed_glass'); m.caixa(215, 20, 72, 220, 20, 76, laje('deepslate_tile')); m.ar(216, 17, 73, 219, 19, 75); m.por(217, 19, 74, LANT_P)
    m.caixa(208, 14, 73, 211, 14, 75, FERRO)
    for y in range(8, 14): m.por(209, y, 74, corrente()) 
    m.caixa(208, 5, 73, 210, 7, 75, 'dark_oak_planks'); m.caixa(208, 7, 73, 210, 7, 75, LATAO)
    for i, (x, z, h, b) in enumerate(((224, 68, 3, 'immersiveengineering:treated_wood_packaged'), (227, 68, 2, 'spruce_planks'), (230, 69, 3, 'dark_oak_planks'), (225, 73, 2, 'dark_oak_planks'), (229, 74, 3, 'immersiveengineering:treated_wood_packaged'), (225, 80, 3, 'spruce_planks'), (229, 81, 2, 'immersiveengineering:treated_wood_packaged'), (216, 82, 2, 'spruce_planks'))):
        for a in range(3):
            for c in range(3):
                for y in range(1, 1 + h): m.por(x + a, y, z + c, b if (a + c + y) % 4 else 'stripped_spruce_log[axis=y]')
        m.por(x + 1, h + 1, z + 1, LANT)

# ---------- centro ----------
def centro(m, por):
    guilda(m, por); forja(m, por); taverna(m, por); quartel(m, por); alquimista(m, por); dirigivel(m); mercado(m, por); padaria(m, por); cantos_da_praca(m)
def guilda(m, por):
    o = Obra(); e = dict(GUI, vao=5, jan=(2, 3)); a, b, c, d = 2, 23, 2, 21; y = predio(o, a, c, b, d, [6, 5], e, 'dark_oak_planks', 1, soalho='polished_deepslate', pular={('south', 0): (1, 2)})
    duas_aguas(o, a, c, b, d, y, 'deepslate_tile', 'z', 1, 1, PERGM, OCRE)
    for z in (d, c):                                                             # empena com janela e enxaimel de latão
        s = 1 if z == d else -1; q = [(x, v) for x, v in disco((a + b) // 2, y + 4, 2)]
        for x, v in q: o.por(x, v, z, JOURO)
        for k in range(0, 9): o.por(a + 1 + k, y + k, z, 'stripped_dark_oak_log[axis=y]'); o.por(b - 1 - k, y + k, z, 'stripped_dark_oak_log[axis=y]')
    for z in (7, 15):                                                            # trapeiras
        for x, f in ((a + 2, 'west'), (b - 2, 'east')):
            dx = DIR[f][0]; o.caixa(min(x, x - dx * 3), y + 1, z - 1, max(x, x - dx * 3), y + 3, z + 1, PERGM); o.por(x, y + 2, z, JOURO)
            for k in range(-1, 5): o.por(x - dx * k, y + 4, z - 1, esc('deepslate_tile', 'south')); o.por(x - dx * k, y + 4, z + 1, esc('deepslate_tile', 'north')); o.por(x - dx * k, y + 4, z, 'deepslate_tiles'); o.por(x - dx * k, y + 5, z, laje(OCRE))
    xm = (a + b) // 2
    porta(o, xm, 1, d, 'south', 'forbidden_arcanus:deorum', True); o.caixa(xm - 1, 3, d, xm + 2, 3, d, LATAO)
    for x in range(xm - 3, xm + 5): o.por(x, 5, d + 2, laje('dark_oak', 'bottom')); o.por(x, 5, d + 1, laje('dark_oak', 'bottom')); 
    for x in (xm - 3, xm + 4): 
        for v in range(1, 5): o.por(x, v, d + 2, 'stripped_dark_oak_log[axis=y]')
        o.por(x, 6, d + 2, LANT); o.por(x, 5, d + 2, 'dark_oak_planks')
    for x in (xm - 5, xm + 6): o.por(x, 9, d + 2 - 1, 'purple_wall_banner[facing=south]') if o.livre(x, 9, d + 1) and o.livre(x, 8, d + 1) else None
    # torreão
    for x, z in ((23, 21),):
        tubo(o, x, z, 4, 1, 20, lambda X, v, Z: 'polished_blackstone' if v <= 2 else OCRE if v in (6, 12, 20) else JOURO if (X == x or Z == z) and v % 7 in (2, 3, 4) else 'deepslate_bricks'); 
        for v in (0, 6, 12): cheia(o, x, z, 3, v, v, 'dark_oak_planks')
        for v in (5, 11, 19): o.por(x, v, z, LANT_P)
        beiral(o, x, z, 5, 20, 'dark_oak'); cheia(o, x, z, 4, 21, 21, 'deepslate_tiles'); agulha(o, x, z, 4, 21, 12, 'deepslate_tiles', 1.15, nerv=OCRE); o.por(x, 33, z, LATAO); o.por(x, 34, z, FROG)
        for v in (1, 2): o.por(x - 3, v, z - 2, AR); o.por(x - 2, v, z - 3, AR); o.por(x - 4, v, z - 2, AR); o.por(x - 2, v, z - 4, AR); o.por(x - 3, v, z - 3, AR); o.por(x - 2, v, z - 2, AR)
        for v in range(1, 14): o.por(x, v, z + 3, 'create:brass_ladder[facing=north,waterlogged=false]'); o.por(x, v, z + 4, 'deepslate_bricks')
    # salão: balcão, quadro de contratos, mesas
    for x in range(6, 17): o.por(x, 1, 6, 'dark_oak_planks' if x % 2 else LATAO)
    for z in (4, 5): o.por(6, 1, z, 'dark_oak_planks')
    o.por(8, 2, 6, vela('purple', 3)); o.por(14, 2, 6, 'potted_fern'); o.npc['guilda'] = (11, 1, 5)
    for x in range(5, 18):
        for v in range(2, 5): o.se(x, v, 3, 'stripped_spruce_wood[axis=y]' if x in (5, 17) or v == 4 else 'bookshelf' if x % 4 == 0 else 'spruce_planks'); 
        o.se(x, 1, 3, 'dark_oak_planks')
    for x, z in ((6, 12), (6, 17), (18, 11)): mesa(o, x, 1, z); [cadeira(o, x + p, 1, z + q, f) for p, q, f in ((1, 0, 'east'), (-1, 0, 'west'), (0, 1, 'south'), (0, -1, 'north'))]
    lance(o, 21, 4, 1, 6, 'south', 'dark_oak', base='dark_oak_planks'); o.ar(20, 7, 4, 21, 9, 10)
    for x in (5, 9, 13): cama(o, x, 7, 4, 'north', 'purple'); o.se(x + 1, 7, 3, 'dark_oak_planks'); o.se(x + 1, 8, 3, vela('white', 1))
    for z in (12, 16): mesa(o, 8, 7, z); cadeira(o, 7, 7, z, 'west'); cadeira(o, 9, 7, z, 'east'); estante(o, 3, z, 3, z + 2, 7, 3)
    por('guilda', o, 53, 95, 0, 28, 26)
def forja(m, por):
    o = Obra(); e = dict(FAB, vao=6, jan=(3, 4)); a, b, c, d = 1, 25, 1, 17; y = predio(o, a, c, b, d, [9], e, 'polished_deepslate', 1, pular={('south', 0): (0, 1, 2, 3)}, soalho='polished_deepslate', teto=False)
    duas_aguas(o, a, c, b, d, y, 'create:waxed_weathered_copper_shingle', 'x', 1, 1, 'create:cut_scoria_bricks', OCRE)
    for i in range(4):                                                           # boca aberta em arcos
        x0 = a + 6 * i
        for x in range(x0 + 1, x0 + 6):
            for v in range(1, 8): o.por(x, v, d, AR if v < 6 or (v == 6 and x0 + 1 < x < x0 + 5) else COBRE)
        for x, f in ((x0 + 1, 'west'), (x0 + 5, 'east')): o.por(x, 6, d, esc(eCOBRE, f, 'top'))
    for x in range(6, 21, 7):                                                    # fornos com metal em brasa (vidro sobre luz)
        o.caixa(x - 2, 1, 2, x + 2, 6, 4, 'polished_blackstone_bricks'); o.caixa(x - 1, 2, 4, x + 1, 4, 4, 'orange_stained_glass'); o.caixa(x - 1, 2, 3, x + 1, 4, 3, 'shroomlight'); o.caixa(x - 2, 5, 4, x + 2, 5, 4, COBRE); o.por(x, 1, 5, 'orange_stained_glass'); o.por(x, 0, 5, 'shroomlight'); o.por(x, 0, 6, 'orange_stained_glass'); o.por(x, -1, 6, 'shroomlight'); o.por(x, 0, 7, 'orange_stained_glass'); o.por(x, -1, 7, 'shroomlight'); o.por(x, 1, 5, AR); o.por(x, 0, 5, 'orange_stained_glass'); o.por(x, -1, 5, 'shroomlight')
        o.por(x - 2, 1, 9, 'polished_blackstone_wall'); o.por(x - 2, 2, 9, laje('polished_blackstone')); o.por(x + 1, 1, 9, 'water_cauldron[level=3]')
    for x in (3, 13, 23): o.por(x, 8, 9, LANT_P) if o.ler(x, 9, 9) != AR else (o.por(x, 12, 9, viga('x')), o.por(x, 11, 9, corrente()), o.por(x, 10, 9, corrente()), o.por(x, 9, 9, LANT_P))
    for z in (4, 13): [o.por(x, 9, z, viga('x')) for x in range(a + 1, b)]; [o.por(x, 8, z, LANT_P) for x in (7, 19)]
    bancada(o, 3, 14, 9, 14, 1, 'smooth_stone', 'polished_deepslate', ['waxed_copper_block', None, None, LANT, None]); maquina(o, 21, 1, 12, 3, 3, 3, 8); o.npc['ferreiro'] = (13, 1, 13)
    engrenagem(o, 13, y + 4, d + 1, 3, 'z', dentes=8, esp=1.3); o.por(13, y + 4, d + 1, FROG)
    por('forja', o, 178, 97, 0, 27, 19)
    for x in (184, 198): chamine(m, x, 97, 8, 26, 1, 'bricks')
    for x, z in ((180, 118), (203, 118)): m.caixa(x - 1, 1, z - 1, x + 1, 2, z + 1, 'dark_oak_planks'); m.por(x, 3, z, LANT)
def taverna(m, por):
    o = Obra(); e = dict(CASAS['perg'], vao=5, jan=(3, 3), parede=PERGM); a, b, c, d = 2, 27, 2, 19; y = predio(o, a, c, b, d, [6, 5], e, 'spruce_planks', 1, pular={('south', 0): (2,)}, soalho='spruce_planks')
    yy, p, q, r, s = mansarda(o, a, c, b, d, y, eTELHA, 3, 1); duas_aguas(o, p, q, r, s, yy + 1, eTELHA, 'x', 0, 0, TELHA, OCRE)
    for x in (7, 14, 22):
        for z, f in ((d, 'south'), (c, 'north')):
            dz = DIR[f][1]; o.caixa(x - 1, y + 1, min(z, z - dz * 2), x + 1, y + 3, max(z, z - dz * 2), PERGM); o.por(x, y + 2, z, JOURO); o.por(x, y + 3, z, JOURO); o.ar(x, y + 1, min(z - dz, z - dz * 3), x, y + 3, max(z - dz, z - dz * 3))
            for k in range(-1, 4): o.por(x - 1, y + 4, z - dz * k, esc(eTELHA, 'east')); o.por(x + 1, y + 4, z - dz * k, esc(eTELHA, 'west')); o.por(x, y + 4, z - dz * k, TELHA); o.por(x, y + 5, z - dz * k, laje(OCRE))
    xm = 14; porta(o, xm, 1, d, 'south', 'spruce', True); o.caixa(xm - 1, 3, d, xm + 2, 3, d, 'dark_oak_planks')
    for x in range(a + 1, b):                                                    # varanda sobre a calçada
        for z in (d + 1, d + 2, d + 3): o.por(x, 6, z, 'dark_oak_planks' if z < d + 3 else laje('dark_oak', 'top')); o.por(x, 7, z, AR) if z < d + 3 else o.por(x, 7, z, 'dark_oak_fence')
    for z in (d + 1, d + 2): o.por(a + 1, 7, z, 'dark_oak_fence'); o.por(b - 1, 7, z, 'dark_oak_fence')
    for x in range(a + 1, b, 5):
        for v in range(1, 6): o.por(x, v, d + 3, 'stripped_dark_oak_log[axis=y]')
        o.por(x, 5, d + 2, LANT_P)
    for v in (7, 8): o.por(17, v, d, AR)
    porta(o, 17, 7, d, 'south', 'spruce')
    # salão: balcão, barris de cobre, lareira, mesas
    for z in range(4, 14): o.por(6, 1, z, 'dark_oak_planks' if z % 2 else 'stripped_spruce_log[axis=y]'); 
    for z in (5, 8, 11): o.por(6, 2, z, [vela('yellow', 2), 'potted_dandelion', LANT][z % 3])
    for z in range(3, 14): o.por(3, 1, z, 'spruce_planks'); o.por(3, 2, z, 'waxed_copper_block' if z % 3 == 0 else 'spruce_planks'); o.por(3, 3, z, 'bookshelf' if z % 3 else 'dark_oak_planks')
    o.npc['taverneiro'] = (5, 1, 9)
    for x in (10, 15, 20):
        for z in (6, 11, 15): 
            if (x, z) != (15, 15): mesa(o, x, 1, z, 'spruce'); [cadeira(o, x + p, 1, z + q_, f, 'spruce') for p, q_, f in ((1, 0, 'east'), (-1, 0, 'west'), (0, 1, 'south'))]; o.por(x, 5, z, LANT_P)
    o.caixa(12, 1, 2, 16, 5, 3, 'bricks'); chamine(o, 14, 1, 1, 24, 1, 'bricks', ACO); o.caixa(13, 1, 3, 15, 3, 3, 'orange_stained_glass'); o.caixa(13, 1, 2, 15, 3, 2, 'shroomlight'); o.ar(12, 1, 4, 16, 3, 4)
    lance(o, 25, 10, 1, 6, 'north', 'spruce', base='spruce_planks'); o.ar(24, 7, 4, 25, 9, 10)
    for x in (4, 9, 14): cama(o, x, 7, 4, 'north', 'orange'); o.se(x + 1, 7, 3, 'spruce_planks'); o.se(x + 1, 8, 3, vela('white', 1)); mesa(o, x + 2, 7, 8, 'spruce')
    for z in range(3, 11): [o.se(x, v, z, 'spruce_planks') for x in (7, 12) for v in range(7, 10)]
    por('taverna', o, 55, 137, 2, 30, 24)
    for x in range(56, 84, 7): canteiro(m, x, 163, x + 4, 165, None, .6, sal=x)
def quartel(m, por):
    o = Obra(); e = dict(FAB, parede='deepslate_bricks', cornija='polished_deepslate', friso=OCRE, verga=OCRE, pilar='polished_deepslate', vidro=GFERRO, vao=5, jan=(1, 3)); y = predio(o, 1, 1, 24, 13, [6, 5], e, 'spruce_planks', 1, pular={('south', 0): (2,)}, soalho='polished_andesite')
    for x in range(1, 25):
        for z in (1, 13): o.por(x, y, z, 'deepslate_bricks'); o.por(x, y + 1, z, 'deepslate_bricks' if x % 3 else laje('deepslate_brick'))
    for z in range(1, 14):
        for x in (1, 24): o.por(x, y, z, 'deepslate_bricks'); o.por(x, y + 1, z, 'deepslate_bricks' if z % 3 else laje('deepslate_brick'))
    for x, z in ((2, 2), (23, 2)):
        o.caixa(x - 2, 0, z - 2, x + 2, 16, z + 2, 'deepslate_bricks'); o.ar(x - 1, 1, z - 1, x + 1, 15, z + 1); [o.por(x, v, z + 2, VR) for v in (8, 9, 13, 14)]; [o.por(x + s, v, z, VR) for v in (8, 9, 13, 14) for s in (-2, 2)]; cornija(o, x - 2, z - 2, x + 2, z + 2, 16, 'polished_deepslate', OCRE); quatro_aguas(o, x - 2, z - 2, x + 2, z + 2, 17, 'ars_nouveau:sourcestone', 1); o.por(x, 21, z, LATAO); o.por(x, 20, z, LATAO); o.por(x, 15, z, LANT_P); o.por(x, 7, z, LANT_P); o.por(x, 8, z, 'spruce_planks')
        for v in (1, 2): o.por(x + (1 if x < 9 else -1), v, z + 2, AR); o.por(x + (2 if x < 9 else -2), v, z + 1, AR); o.por(x + (1 if x < 9 else -1), v, z + 1, AR)
    o.caixa(2, y, 2, 23, y, 12, 'polished_andesite')
    porta(o, 12, 1, 13, 'south', 'dark_oak', True); o.caixa(11, 3, 13, 14, 3, 13, OCRE)
    for x in range(5, 21, 3): cama(o, x, 7, 3, 'north', 'red'); 
    for x in range(6, 21, 3): cama(o, x, 7, 10, 'south', 'red')
    for x in (6, 9): mesa(o, x, 1, 6, 'spruce'); cadeira(o, x, 1, 7, 'south', 'spruce'); cadeira(o, x, 1, 5, 'north', 'spruce')
    for x in range(14, 21): o.se(x, 1, 2, 'spruce_planks'); o.se(x, 2, 2, GFERRO); o.se(x, 3, 2, GFERRO)
    lance(o, 22, 11, 1, 6, 'north', 'spruce', base='spruce_planks'); o.ar(21, 7, 5, 22, 9, 11)
    por('quartel', o, 24, 137, 2, 26, 15)
    piso = mix(('coarse_dirt', 3), ('packed_mud', 3), ('gravel', 0), ('tuff', 2), sal=6)
    for x in range(25, 47):
        for z in range(153, 165): m.por(x, 0, z, piso if 25 < x < 46 and 153 < z < 164 else 'polished_deepslate'); (m.por(x, 1, z, 'dark_oak_fence') if (x in (25, 46) or z == 164) and not (x == 46 and 157 <= z <= 160) else None)
    for x in (28, 32, 36, 40): m.por(x, 1, 162, 'hay_block[axis=y]'); m.por(x, 2, 162, 'target[power=0]')
    for x, z in ((30, 156), (37, 156)): m.por(x, 1, z, 'dark_oak_fence'); m.por(x, 2, z, 'hay_block[axis=y]'); m.por(x, 3, z, 'carved_pumpkin[facing=south]')
    for x, z in ((25, 164), (46, 164), (25, 153), (46, 153)): m.por(x, 1, z, 'polished_deepslate'); m.por(x, 2, z, LANT)
def alquimista(m, por):
    """Laboratório com o grande alambique de vidro no telhado."""
    o = Obra(); e = dict(ARC, vao=5, jan=(2, 3), parede=PERG, friso=COBRE, cornija=eCOBRE); a, b, c, d = 2, 22, 2, 16; y = predio(o, a, c, b, d, [6, 5], e, 'ars_nouveau:archwood_planks', 1, soalho=FONTEP, pular={('south', 0): (2,)})
    o.caixa(a, y, c, b, y, d, 'polished_deepslate'); cornija(o, a, c, b, d, y, FONTEP); 
    for x in range(a, b + 1):
        for z in (c, d): o.por(x, y + 1, z, GLATAO if (x - a) % 5 else LATAO)
    for z in range(c, d + 1):
        for x in (a, b): o.por(x, y + 1, z, GLATAO if (z - c) % 7 else LATAO)
    # alambique
    cx, cz, cy = 9, 9, y + 9
    for f in ((3, 3), (-3, 3), (3, -3), (-3, -3)):
        for v in range(y + 1, y + 6): o.por(cx + f[0], v, cz + f[1], FERRO)
    for x, z in anel(cx, cz, 4): o.por(x, y + 5, z, COBRE)
    casca(o, lambda dx, v, dz: dx * dx + dz * dz + (v - cy) ** 2 <= 5.4 ** 2, cx, cz, 5, cy - 5, cy + 5, lambda x, v, z: 'create:framed_glass' if v > cy + 1 else VM)
    cheia(o, cx, cz, 2, cy - 5, cy - 5, COBRE); 
    for x, z in disco(cx, cz, 4):
        for v in range(cy - 3, cy + 1): o.por(x, v, z, (VM if v < cy else 'magenta_stained_glass') if (x, z) != (cx, cz) else FROG)
    tubo(o, cx, cz, 1, cy + 5, cy + 8, COBRE, False); cano(o, [(cx, cy + 9, cz), (cx + 7, cy + 9, cz), (cx + 9, cy + 9, cz), (cx + 9, y + 5, cz)]); tubo(o, cx + 9, cz, 2, y + 1, y + 5, lambda x, v, z: COBRE if v in (y + 1, y + 5) else VR); cheia(o, cx + 9, cz, 1, y + 2, y + 4, FROG); o.por(cx, y + 2, cz, 'shroomlight'); o.por(cx, y + 1, cz, 'polished_blackstone')
    porta(o, 14, 1, d, 'south', 'ars_nouveau:archwood', True); o.por(14, 3, d, RUNA); o.por(15, 3, d, RUNA)
    # laboratório
    for x in range(8, 17): o.por(x, 1, 7, FONTEP if x % 2 else 'dark_oak_planks')
    for x, b_ in ((8, vela('magenta', 3)), (10, 'potted_blue_orchid'), (14, 'amethyst_cluster[facing=up,waterlogged=false]'), (16, 'potted_red_mushroom')): o.por(x, 2, 7, b_)
    estante(o, 7, 3, 17, 3, 1, 3); o.npc['alquimista'] = (12, 1, 5)
    for z in (11, 13): bancada(o, 4, z, 6, z, 1, 'smooth_stone', 'polished_deepslate', ['potted_crimson_fungus', None, vela('purple', 2)])
    o.por(18, 1, 12, 'water_cauldron[level=3]'); o.por(19, 1, 12, 'water_cauldron[level=2]')
    lance(o, 20, 12, 1, 6, 'north', 'ars_nouveau:archwood', base='ars_nouveau:archwood_planks'); o.ar(19, 7, 6, 20, 9, 12)
    cama(o, 5, 7, 4, 'north', 'magenta'); estante(o, 8, 3, 12, 3, 7, 3); mesa(o, 9, 7, 8); cadeira(o, 10, 7, 8, 'east'); 
    por('alquimista', o, 178, 137, 2, 25, 18)
    # estufas de ervas
    for k, x0 in enumerate((178, 192)):
        x1 = x0 + 11; 
        for x in range(x0, x1 + 1):
            for z in range(156, 166):
                bd = x in (x0, x1) or z in (156, 165); m.por(x, 0, z, 'polished_deepslate' if bd else 'moss_block' if x not in (x0 + 5, x0 + 6) else PERGP); 
                for y in (1, 2, 3): m.por(x, y, z, (PERGP if y == 1 else OCRE if (x - x0) % 11 == 0 and (z - 156) % 9 == 0 else 'create:framed_glass') if bd else AR)
                if not bd and x not in (x0 + 5, x0 + 6): m.por(x, 1, z, mistura([('allium', 3), ('blue_orchid', 3), ('fern', 3), ('lily_of_the_valley', 2), ('red_mushroom', 0), ('pink_tulip', 2)], x, 1, z))
        abobada(m, x0, 156, x1, 165, 4, 4, 'create:framed_glass', COBRE, 'z', 3); porta(m, x0 + 5, 1, 156, 'north', 'create:framed_glass', True); m.por(x0 + 5, 3, 156, OCRE); m.por(x0 + 4, 3, 156, OCRE); m.por(x0 + 5, 7, 160, LANT_P)
def dirigivel(m):
    """Mastro de atracação e o dirigível do império."""
    cx, cz = 222, 158; T = 31
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            q = max(abs(x - cx), abs(z - cz)); canto = abs(x - cx) == 4 and abs(z - cz) == 4
            for y in range(0, 7): m.por(x, y, z, 'polished_deepslate' if y == 0 or canto else (PERG if y < 6 else COBRE) if q == 4 else AR if y < 6 else 'polished_deepslate')
    for y in (3, 4): 
        for x, z in ((cx - 4, cz), (cx + 4, cz), (cx, cz + 4)): [m.por(x + (k if z != cz else 0), y, z + (k if z == cz else 0), VR) for k in (-1, 0, 1)]
    porta(m, cx, 1, cz - 4, 'north', 'create:brass', True); m.caixa(cx - 2, 3, cz - 4, cx + 1, 3, cz - 4, OCRE)
    for y in range(7, T):
        for x, z in ((-3, -3), (3, -3), (-3, 3), (3, 3)): m.por(cx + x, y, cz + z, FERRO if y % 6 else LATAO)
        k = y % 6
        for a in range(-2, 3):
            if y % 6 == 0:
                for x, z in ((a, -3), (a, 3), (-3, a), (3, a)): m.por(cx + x, y, cz + z, viga('x' if abs(z) == 3 else 'z'))
            elif abs(a) == abs(k - 3):
                for x, z in ((a, -3), (a, 3), (-3, a), (3, a)): m.por(cx + x, y, cz + z, ANDAIME)
        m.por(cx, y, cz, FERRO)
    seq = [(-2, -2), (-1, -2), (0, -2), (1, -2), (2, -2), (2, -1), (2, 0), (2, 1), (2, 2), (1, 2), (0, 2), (-1, 2), (-2, 2), (-2, 1), (-2, 0), (-2, -1)]   # escada em caracol
    fc = lambda i: 'east' if i % 16 < 4 else 'south' if i % 16 < 8 else 'west' if i % 16 < 12 else 'north'
    for y in range(1, 7): m.ar(cx - 3, y, cz - 3, cx + 3, y, cz + 3) if y < 6 else None
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4): m.por(x, 6, z, AR) if max(abs(x - cx), abs(z - cz)) < 3 else None
    for y in range(1, 7): m.por(cx, y, cz, FERRO)
    y = 1; i = 1
    while y <= T:
        a, b = seq[i % 16]
        if i % 4 == 0: m.por(cx + a, y - 1, cz + b, 'polished_deepslate'); 
        else: m.por(cx + a, y, cz + b, esc('polished_deepslate', fc(i))); y += 1
        for v in range(1, 3): m.por(cx + a, y - 1 + v, cz + b, AR)
        i += 1
    ult = (cx + a, cz + b)
    for x in range(cx - 5, cx + 6):
        for z in range(cz - 5, cz + 6):
            q = max(abs(x - cx), abs(z - cz)); poco = max(abs(x - cx), abs(z - cz)) == 2 and not (x == cx and z == cz)
            if q >= 3 or q <= 1: m.por(x, T, z, 'polished_deepslate' if q < 5 else OCRE)
            if q == 5 and not (x == cx - 0 and False): m.por(x, T + 1, z, GLATAO if (x + z) % 5 else LATAO)
            elif q < 5: [m.por(x, T + v, z, AR) for v in (1, 2, 3)] if q > 0 else None
    for j in range(0, 6): 
        a_, b_ = seq[(i + j) % 16]; m.por(cx + a_, T, cz + b_, 'polished_deepslate') if j < 5 else None
    for y in range(T + 1, T + 9): m.por(cx, y, cz, FERRO if y < T + 8 else LATAO)
    m.por(cx, T + 9, cz, LANT)
    for x, z in ((cx - 5, cz - 5), (cx + 5, cz - 5), (cx - 5, cz + 5), (cx + 5, cz + 5)): m.por(x, T + 1, z, LATAO); m.por(x, T + 2, z, LANT)
    for y in (5, 13, 21, 28): 
        for a, b in ((3, 0), (-3, 0)): m.se(cx + a, y, cz + b, LANT_P) if m.ler(cx + a, y + 1, cz + b) != AR else None
    for y in range(9, T, 6): m.por(cx + 1, y, cz, rod('east')); m.por(cx - 1, y, cz, rod('west'))
    # casco
    ax, ay, az, RL, RR = 206, T + 14, 151, 26, 8
    def dentro(dx, y, dz): t = dz / RL; return abs(t) <= 1 and dx * dx + (y - ay) ** 2 <= (RR * (1 - abs(t) ** 2.4) ** .6 + .3) ** 2
    for dz in range(-RL, RL + 1):
        for dx in range(-RR - 1, RR + 2):
            for y in range(ay - RR - 1, ay + RR + 2):
                if not dentro(dx, y, dz): continue
                if all(dentro(dx + p, y + q, dz + r) for p, q, r in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))): continue
                t = math.atan2(y - ay, dx); b = 'purple_wool' if int((t + math.pi) / (math.pi / 6) + .01) % 2 else 'purple_concrete'
                if dz in (-14, 0, 14): b = OCRE
                if abs(dz) >= RL - 2: b = LATAO
                if y == ay and abs(dz) < 22: b = FROGA if dz % 5 == 0 else OCRE
                m.por(ax + dx, y, az + dz, b)
    for s_ in (-1, 1):                                                           # lemes na popa e hélices
        for k in range(0, 8):
            for h in range(1, 6 - k // 2): m.por(ax + s_ * (3 + h), ay, az - RL + 1 + k, 'magenta_wool' if h < 5 - k // 2 else OCRE); m.por(ax, ay + s_ * (3 + h), az - RL + 1 + k, 'magenta_wool' if h < 5 - k // 2 else OCRE)
    # gôndola
    gy = ay - RR - 6
    for x in range(ax - 2, ax + 3):
        for z in range(az - 11, az + 12):
            bd = abs(x - ax) == 2 or z in (az - 11, az + 11)
            m.por(x, gy, z, 'dark_oak_planks' if not bd else LATAO); m.por(x, gy - 1, z, esc('dark_oak', 'west' if x > ax else 'east', 'top') if abs(x - ax) == 2 else 'dark_oak_planks')
            for y in range(gy + 1, gy + 4): m.por(x, y, z, ('dark_oak_planks' if y == gy + 1 or (z - az) % 4 == 0 else JOURO) if bd else AR)
            m.por(x, gy + 4, z, 'dark_oak_planks' if not bd else LATAO)
    for z in (az - 9, az - 3, az + 3, az + 9):
        for x in (ax - 2, ax + 2): [m.por(x, y, z, viga('y')) for y in range(gy + 5, ay - RR + 3) if not str(m.ler(x, y, z)).startswith('minecraft:purple')]
        m.por(ax, gy + 3, z, LANT_P)
    for z in (az - 7, az, az + 7): assento(m, ax - 1, gy + 1, z); assento(m, ax - 1, gy + 1, z + 1)
    m.por(ax, gy + 1, az + 10, FERRO); m.por(ax, gy + 2, az + 10, vela('yellow', 1))
    for s_ in (-1, 1): 
        m.caixa(min(ax + s_ * 3, ax + s_ * 6), gy + 2, az - 6, max(ax + s_ * 3, ax + s_ * 6), gy + 2, az - 6, viga('x')); m.caixa(ax + s_ * 7 - 1, gy + 1, az - 8, ax + s_ * 7 + 1, gy + 3, az - 4, COBRE); engrenagem(m, ax + s_ * 7, gy + 2, az - 9, 2, 'z', aro=FERRO, raio=FERRO, cubo=LATAO, dentes=4, esp=.6)
    # passarela do mastro à gôndola
    for x in range(ax + 2, cx - 4):
        for w in (-1, 0, 1): m.por(x, T, cz + w, 'dark_oak_planks' if not w else LATAO); [m.por(x, T + v, cz + w, AR if not w else GLATAO if v == 1 and x > ax + 2 else AR) for v in (1, 2, 3)] if x > ax + 2 else None
        m.por(x, T - 1, cz, viga('x'))
    for v in (1, 2): m.por(cx - 5, T + v, cz, AR); m.por(ax + 2, gy + v, cz, AR)
def mercado(m, por):
    """Galeria de ferro e vidro, aberta dos lados, com bancas dentro."""
    x0, x1, z0, z1 = 93, 117, 173, 204
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1): m.por(x, 0, z, 'polished_deepslate' if (x - x0) % 6 == 0 or (z - z0) % 6 == 0 else PERGP)
    for z in range(z0, z1 + 1, 6):
        for x in (x0, x0 + 6, x1 - 6, x1):
            for y in range(1, 9 if x in (x0, x1) else 12): m.por(x, y, z, 'polished_deepslate' if y == 1 else viga('y') if y < 8 else FERRO)
            m.por(x, 8, z, LATAO)
    for z in range(z0, z1 + 1):
        for x in (x0, x1): m.por(x, 9, z, COBRE); m.por(x, 8, z, viga('z')) if (z - z0) % 6 else None
        for x in (x0 + 6, x1 - 6): m.por(x, 11, z, viga('z')) if (z - z0) % 6 else None; m.por(x, 12, z, COBRE); m.por(x, 13, z, 'create:framed_glass'); m.por(x, 14, z, COBRE)
        for k in range(1, 6):
            for x, s in ((x0 + k, 1), (x1 - k, -1)): m.por(x, 9 + (k + 1) // 2, z, FERRO if (z - z0) % 6 == 0 else 'create:framed_glass' if k % 2 else 'create:framed_glass'); (m.por(x, 9 + (k + 1) // 2 - 1, z, 'create:framed_glass') if k % 2 and k > 1 and (z - z0) % 6 else None)
    abobada(m, x0 + 6, z0, x1 - 6, z1, 15, 6, 'create:framed_glass', COBRE, 'z', 6)
    for z in (z0, z1): engrenagem(m, (x0 + x1) // 2, 17, z + (1 if z == z1 else -1), 3, 'z', dentes=8, esp=1.3); m.por((x0 + x1) // 2, 17, z + (1 if z == z1 else -1), FROG)
    for z in range(z0 + 3, z1, 6): m.por(105, 20, z, corrente()); m.por(105, 19, z, corrente()); m.por(105, 18, z, FROG)
    for i, z in enumerate(range(z0 + 1, z1 - 4, 6)):
        for x, g, c in ((x0 + 1, 3, ('red', 'orange', 'green', 'magenta', 'yellow')[i % 5]), (x1 - 5, 1, ('blue', 'purple', 'cyan', 'lime', 'pink')[i % 5])):
            o = Obra(); 
            for a in range(5): o.por(a, 1, 3, 'dark_oak_planks' if a % 2 else 'stripped_spruce_log[axis=y]'); o.por(a, 1, 0, 'dark_oak_planks'); o.por(a, 2, 0, 'bookshelf' if a % 2 else 'dark_oak_planks'); [o.por(a, 5, b, (c if a % 2 else 'white') + '_wool') for b in range(4)]; o.por(a, 4, 4, (c if a % 2 else 'white') + '_wool')
            for a in (0, 4): [o.por(a, y, 3, 'dark_oak_fence') for y in (2, 3, 4)]; [o.por(a, y, 0, 'dark_oak_fence') for y in (3, 4)]
            o.por(4, 1, 2, AR); o.por(2, 4, 1, LANT_P)
            for a, b in ((1, ['potted_fern', 'melon', 'purple_wool', 'potted_allium', 'amethyst_cluster[facing=up,waterlogged=false]'][i % 5]), (2, None), (3, ['pumpkin', 'potted_blue_orchid', 'waxed_copper_block', vela('orange', 3), 'hay_block[axis=x]'][(i + (g == 1) * 2) % 5])):
                if b: o.por(a, 2, 3, b)
            o.colar(m, x, 0, z, g, 5, 5)
def padaria(m, por):
    o = Obra(); e = dict(CASAS['perg'], parede=PERGP, base='bricks', pilar='stripped_spruce_log[axis=y]', cornija='spruce', soleira='spruce', verga='spruce', vao=5, jan=(3, 3)); a, b, c, d = 2, 18, 2, 14; y = predio(o, a, c, b, d, [5, 5], e, 'spruce_planks', 1, pular={('south', 0): (1,)}, soalho='bricks')
    duas_aguas(o, a, c, b, d, y, eTELHA, 'x', 1, 1, PERGP, OCRE); porta(o, 9, 1, d, 'south', 'spruce', True); o.caixa(8, 3, d, 11, 3, d, 'spruce_planks')
    for x in range(3, 18): o.por(x, 4, d + 1, ('yellow' if x % 2 else 'white') + '_wool'); o.por(x, 3, d + 2, ('yellow' if x % 2 else 'white') + '_wool') if x % 6 != 9 else None
    for x in range(12, 17): o.por(x, 1, 8, 'spruce_planks'); 
    o.por(12, 2, 8, 'hay_block[axis=x]'); o.por(15, 2, 8, vela('yellow', 2)); o.npc['padeiro'] = (13, 1, 6)
    for x in (13, 16): o.caixa(x - 1, 1, 2, x + 1, 4, 3, 'bricks') if x == 13 else None
    chamine(o, 13, 1, 1, 19, 1, 'bricks', ACO); o.caixa(12, 2, 3, 14, 3, 3, 'orange_stained_glass'); o.caixa(12, 2, 2, 14, 3, 2, 'shroomlight')
    for z in (5, 7, 9): bancada(o, 3, z, 3, z, 1, 'spruce_planks', 'spruce_planks', ['potted_dandelion']); mesa(o, 6, 1, z + 2, 'spruce') if z != 7 else None
    lance(o, 4, 3, 1, 5, 'east', 'spruce', base='spruce_planks'); o.ar(4, 6, 3, 9, 8, 4); quarto(o, 12, 4, 16, 10, 6, 'yellow', 'spruce'); mesa(o, 6, 6, 9, 'spruce'); cadeira(o, 7, 6, 9, 'east', 'spruce')
    por('padaria', o, 99, 211, 3, 21, 18)
def cantos_da_praca(m):
    """Jardins de bolso nos quatro cantos entre a praça redonda e as ruas."""
    for sx, sz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        for a in range(8, 37):
            for b in range(8, 40 if sz > 0 else 36):
                x, z = 128 + sx * a, 128 + sz * b
                if a * a + b * b <= 39.5 ** 2 or not m.ler(x, 0, z).startswith('minecraft:grass') or not m.livre(x, 1, z): continue
                if a * a + b * b <= 40.6 ** 2: m.por(x, 1, z, folha('azalea'))
                elif ruido(x, 5, z, 4) < .4: m.por(x, 1, z, mistura(FLORES, x, 6, z, 4))
        t = 'cherry' if sx * sz > 0 else 'purple'
        for a, b in ((33, 30), (26, 35 if sz < 0 else 36), (35, 22)):
            x, z = 128 + sx * a, 128 + sz * b
            if m.ler(x, 0, z).startswith('minecraft:grass'): m.por(x, 1, z, AR); arvore(m, x, z, t, 5, 2.6)

# ---------- casas ----------
def casa(w, d, alt, est, telh, extra=(), seed=0, topo=None):
    """Casa com frente ao sul; margem de 2 em volta. Devolve (obra, X, Z)."""
    o = Obra(); e = dict(CASAS[est]); a, b, c, dd = 2, w + 1, 2, d + 1; n = max(1, round((w - 1) / e['vao'])); n += 0 if n % 2 else -1; n = max(1, n); e['vao'] = (w - 1) / n; xm = (a + b) // 2
    mad = {'perg': 'spruce', 'tijolo': 'dark_oak', 'cal': 'birch', 'cobre': 'dark_oak', 'mago': 'ars_nouveau:archwood', 'ocre': 'spruce'}[est]; mt = mad if ':' not in mad else 'dark_oak'; cor = ['purple', 'orange', 'cyan', 'red', 'yellow', 'magenta', 'light_blue'][seed % 7]
    pl = 'ars_nouveau:archwood_planks' if est == 'mago' else mad + '_planks'; y = predio(o, a, c, b, dd, alt, e, pl, 1, pular={('south', 0): (n // 2,)}, soalho=pl)
    pt = {'perg': 'spruce', 'tijolo': 'create:andesite', 'cal': 'create:copper', 'cobre': 'create:brass', 'mago': 'ars_nouveau:archwood', 'ocre': 'forbidden_arcanus:deorum'}[est]; porta(o, xm, 1, dd, 'south', pt); o.por(xm, 3, dd, OCRE)
    for x in (xm - 1, xm, xm + 1): o.por(x, 4, dd + 1, laje(e['cornija'], 'bottom'))
    o.se(xm - 1, 3, dd + 1, LANT_P); mtel = topo or 'deepslate_tile'; ot = e['parede']; ye = y
    if telh == 'aguas': ye = duas_aguas(o, a, c, b, dd, y, mtel, 'x', 1, 1, ot, OCRE)
    elif telh == 'frontal':
        ye = duas_aguas(o, a, c, b, dd, y, mtel, 'z', 1, 1, ot, OCRE)
        for v in (1, 2): o.por(xm, y + v, dd, e['vidro']); o.por(xm, y + v, c, e['vidro'])
    elif telh == 'mansarda':
        ye, p, q, r, s = mansarda(o, a, c, b, dd, y, mtel, 2, 1, None, GLATAO if 'terraco' in extra else None)
        if 'terraco' not in extra and r - p > 1 and s - q > 1: ye, *_ = quatro_aguas(o, p, q, r, s, ye + 1, mtel, 0, 2, CHEIO[mtel])
        for x in ((xm,) if w < 12 else (xm - 3, xm + 3)): o.caixa(x - 1, y + 1, dd - 1, x + 1, y + 3, dd, ot); o.por(x, y + 2, dd, e['vidro']); [o.por(x + k, y + 4, z, esc(mtel, 'east' if k < 0 else 'west') if k else CHEIO[mtel]) for k in (-1, 0, 1) for z in (dd - 2, dd - 1, dd, dd + 1)]; o.por(x, y + 2, dd - 1, AR)
    elif telh == 'quatro': ye, *_ = quatro_aguas(o, a, c, b, dd, y, mtel, 1); o.por(xm, ye, (c + dd) // 2, LATAO); o.por(xm, ye + 1, (c + dd) // 2, RAIO)
    elif telh == 'cupula':
        o.caixa(a, y, c, b, y, dd, 'polished_deepslate'); o.anel_esc(a - 1, c - 1, b + 1, dd + 1, y, e['cornija'], 'top'); rr = min(w, d) // 2 - 1; zc = (c + dd) // 2; tubo(o, xm, zc, rr, y + 1, y + 2, lambda X, v, Z: e['vidro'] if (X + Z) % 3 and v == y + 2 else e['parede']); cupula(o, xm, zc, rr, y + 3, rr, CHEIO[mtel], OCRE, 8); ye = y + 3 + rr; o.por(xm, ye + 1, zc, LATAO); o.por(xm, ye + 2, zc, FROG)
        for x in range(a - 1 + 1, b + 1): [o.por(x, y + 1, z, GLATAO) for z in (c, dd)]
        for z in range(c, dd + 1): [o.por(x, y + 1, z, GLATAO) for x in (a, b)]
        for x in (a, b): [o.por(x, y + 1, z, LATAO) for z in (c, dd)]; [o.por(x, y + 2, z, LANT) for z in (c, dd)]
    if 'chamine' in extra:
        x, z = b - 2, c - 1; o.caixa(x, 0, z, x + 1, ye + 2, z, 'bricks'); o.por(x, ye + 3, z, 'brick_wall'); o.por(x + 1, ye + 3, z, 'brick_wall'); 
    if 'torreta' in extra:
        x, z = (b, dd); tubo(o, x, z, 2, 1, y + 3, lambda X, v, Z: e['base'] if v <= 2 else OCRE if v == y + 3 or v == alt[0] else e['vidro'] if (X == x or Z == z) and v % 5 in (2, 3) else e['parede']); [cheia(o, x, z, 1, v, v, pl) for v in (0, alt[0], y - 1)]; beiral(o, x, z, 3, y + 3, mtel); cheia(o, x, z, 2, y + 4, y + 4, CHEIO[mtel]); agulha(o, x, z, 2, y + 4, 7, CHEIO[mtel], 1.1); o.por(x, y + 11, z, LATAO); o.por(x, y + 12, z, rod()); o.por(x, y + 2, z, LANT_P); o.por(x, y + 3, z, CHEIO[mtel])
        [o.por(x - 1, v, z - 1, AR) for v in (1, 2, alt[0] + 1, alt[0] + 2)]; o.por(x, alt[0] - 1, z, LANT_P)
        for v0 in (1, alt[0] + 1): [o.por(x - 1, v0 + k, z - 1, AR) for k in (0, 1)]; [o.por(x - 2, v0 + k, z - 1, AR) for k in (0, 1)]; [o.por(x - 1, v0 + k, z - 2, AR) for k in (0, 1)]
    if 'varanda' in extra and len(alt) > 1:
        v = alt[0]; 
        for x in range(xm - 2, xm + 3): o.por(x, v, dd + 1, 'polished_deepslate'); o.por(x, v, dd + 2, esc('polished_deepslate', 'north', 'top')); o.por(x, v + 1, dd + 2, GLATAO); o.por(x, 4, dd + 1, AR) if v != 4 else None
        for x in (xm - 2, xm + 2): o.por(x, v + 1, dd + 1, GLATAO)
        [o.por(xm + k, v + q, dd, AR) for k in (0,) for q in (1, 2)]; porta(o, xm, v + 1, dd, 'south', pt); o.por(xm, v + 3, dd, ot); o.por(xm - 1, 3, dd + 1, AR); o.se(xm - 1, v - 1, dd + 1, LANT_P)
    if 'caldeira' in extra:                                                      # anexo com caldeira de cobre e canos
        x = a - 1; tubo(o, x, c + 3, 1, 1, 5, 'waxed_copper_block', False); o.por(x, 6, c + 3, COBRE); cano(o, [(x, 6, c + 3), (x, y + 1, c + 3)]); o.por(x, y + 2, c + 3, laje(eCOBRE)); o.por(x - 1, 3, c + 3, LATAO)
    if 'bobina' in extra: bobina(o, xm if telh != 'aguas' else a + 2, (c + dd) // 2, ye + 1, 4, 0)
    if 'cristal' in extra: cristal(o, xm, (c + dd) // 2, ye + 1, 6, 1.1)
    if 'toldo' in extra:
        for x in range(a + 1, b): o.por(x, 4, dd + 1, (cor if x % 2 else 'white') + '_wool'); o.por(x, 3, dd + 2, (cor if x % 2 else 'white') + '_wool')
        o.por(xm - 1, 3, dd + 1, LANT_P)
    if 'jardim' in extra: [o.por(x, 1, dd + 1, folha('flowering_azalea')) for x in list(range(a + 1, xm - 1)) + list(range(xm + 2, b)) if o.livre(x, 1, dd + 1)]
    # dentro
    h0 = alt[0]; m_ = 'dark_oak' if est == 'mago' else mt
    if len(alt) > 1:
        lance(o, a + 1, c + 1, 1, h0, 'east', 'dark_oak' if est == 'mago' else mt, base=pl); o.ar(a + 1, h0 + 1, c + 1, min(a + h0 + 2, b - 1), h0 + 3, c + 2)
        if len(alt) > 2: lance(o, b - 1, c + 1 + 1, h0 + 1, alt[1], 'south', 'dark_oak' if est == 'mago' else mt, base=pl) if d > alt[1] + 3 else lance(o, a + 1, dd - 1, h0 + 1, alt[1], 'east', mt, base=pl)
        quarto(o, b - 4, dd - 5, b - 1, dd - 1, h0 + 1, cor, m_, seed) if len(alt) == 2 else mesa(o, xm, h0 + 1, dd - 3, m_)
        if len(alt) > 2: quarto(o, a + 2, c + 2, a + 5, c + 6, h0 + alt[1] + 1, cor, m_, seed)
        estante(o, a + 1, dd - 2, a + 1, dd - 1, h0 + 1, 3)
    else: quarto(o, a + 1, c + 1, a + 4, c + 5, 1, cor, m_, seed)
    cozinha(o, b - 3, c + 1 + (2 if len(alt) > 1 and w < 12 else 0), b - 1, c + 1, 1, m_, seed) if w >= 9 and h0 + a + 2 < b - 3 or len(alt) == 1 else bancada(o, b - 1, c + 4, b - 1, c + 6, 1, m_ + '_planks', 'polished_deepslate', [VASOS[seed % 6], None, vela('white', 2)])
    mesa(o, xm - 2, 1, dd - 3, m_); cadeira(o, xm - 3, 1, dd - 3, 'west', m_); tapete(o, xm, dd - 4, xm + 1, dd - 2, 1, cor)
    return o, w + 4, d + 4
def bairros(m, por):
    A, F, MA, Q, CU = 'aguas', 'frontal', 'mansarda', 'quatro', 'cupula'; TL, TO, TW, TE, DT, SR, MR, OX = eTELHA, eTELHAO, eTELHAW, eTELHAE, 'deepslate_tile', 'ars_nouveau:sourcestone', MAGO, 'create:waxed_oxidized_copper_tile'
    L_ = [  # x0, z0, giro, largura, fundo, andares, estilo, telhado, material, extras
        (22, 172, 2, 9, 9, [5, 5], 'perg', F, TL, ('chamine',)), (35, 172, 2, 9, 9, [5, 5, 4], 'cal', MA, SR, ('varanda',)), (54, 172, 2, 13, 9, [5, 5], 'tijolo', MA, DT, ('torreta', 'chamine')), (71, 172, 2, 11, 9, [5, 5], 'mago', CU, OX, ('cristal',)[:0]),
        (22, 186, 0, 9, 11, [5, 5, 4], 'tijolo', F, TO, ('chamine', 'jardim')), (35, 186, 0, 9, 11, [5, 5], 'ocre', Q, DT, ('toldo',)), (54, 186, 0, 11, 11, [5, 5, 4], 'cobre', MA, TW, ('varanda', 'caldeira', 'bobina')), (69, 186, 0, 13, 11, [5, 5], 'perg', A, TO, ('jardim', 'chamine')),
        (22, 205, 2, 9, 11, [5, 5], 'cobre', A, TL, ('caldeira', 'chamine')), (35, 205, 2, 9, 11, [5, 5, 4], 'mago', F, MR, ('varanda',)), (54, 205, 2, 13, 11, [5, 5], 'cal', Q, SR, ('torreta', 'jardim')), (71, 205, 2, 11, 11, [5, 5, 4], 'ocre', F, TO, ('varanda', 'chamine')),
        (22, 220, 0, 9, 9, [5, 5, 4], 'cal', CU, 'create:waxed_copper_tile', ()), (35, 220, 0, 9, 9, [5, 5], 'tijolo', A, TE, ('chamine', 'toldo')), (54, 220, 0, 11, 9, [5, 5, 4], 'perg', MA, TW, ('varanda',)), (69, 220, 0, 13, 9, [5, 5], 'cobre', F, DT, ('caldeira', 'jardim')),
        (138, 173, 1, 13, 11, [5, 5, 5], 'cal', MA, SR, ('varanda', 'bobina')), (138, 190, 1, 11, 11, [5, 5], 'cobre', CU, OX, ('caldeira',)), (138, 205, 1, 13, 11, [5, 5, 4], 'tijolo', F, DT, ('varanda', 'chamine')), (138, 221, 1, 9, 11, [5, 5], 'mago', Q, MR, ('cristal',)),
        (153, 173, 3, 13, 11, [5, 5], 'perg', A, TW, ('chamine', 'jardim')), (153, 190, 3, 11, 11, [5, 5, 4], 'ocre', MA, DT, ('varanda',)), (153, 205, 3, 13, 11, [5, 5], 'cal', F, TL, ('torreta', 'jardim')), (153, 221, 3, 9, 11, [5, 5, 4], 'cobre', Q, TO, ('caldeira',)),
        (23, 94, 2, 11, 9, [5, 5], 'mago', MA, SR, ('torreta',)), (38, 94, 2, 9, 9, [5, 5, 4], 'cal', F, MR, ('varanda',)), (23, 107, 0, 13, 9, [5, 5], 'mago', CU, OX, ('jardim',)), (40, 107, 0, 9, 9, [5, 5], 'perg', A, MR, ('chamine',))]
    for i, (x, z, g, w, d, alt, est, telh, mat, ex) in enumerate(L_):
        o, X, Z = casa(w, d, alt, est, telh, ex, i * 5 + 1, mat); por('casa %d' % (i + 1), o, x, z, g, X, Z)

# ---------- jardins mecânicos (sudeste) ----------
def jardins(m, por):
    lx, lz = 208, 199
    q = lambda x, z: ((x - lx) / 21.5) ** 2 + ((z - lz) / 14.5) ** 2 + ruido(x // 3, 1, z // 3, 9) * .10
    for x in range(180, 236):
        for z in range(174, 234):
            v = q(x, z)
            if v < 1 and x < 234:
                f = 3 if v < .6 else 2
                for y in range(-f, 0): m.por(x, y, z, 'water[level=0]')
                m.por(x, 0, z, AR); m.por(x, -f - 1, z, 'sea_lantern' if (x * 3 + z * 5) % 23 == 0 else 'clay')
                for y in range(1, 3): m.por(x, y, z, AR)
            elif v < 1.28 and x < 235: m.por(x, 0, z, PERGP if v > 1.1 else 'polished_deepslate'); m.por(x, 1, z, AR); m.por(x, 2, z, AR)
    for x in range(207, 213):
        for z in (184, 185, 186): 
            if x in (207, 212): continue
            [m.por(x, y, z, 'water[level=0]') for y in (-2, -1)]; m.por(x, 0, z, AR); m.por(x, -3, z, 'prismarine_bricks'); m.por(x, 1, z, AR)
    for x in range(205, 215):                                                     # ponte onde o canal encontra o lago
        for z in (181, 182, 183): m.por(x, 0, z, PERGP if 206 < x < 213 else PERGP); m.por(x, 1, z, AR); (m.por(x, 1, z, GLATAO) if z in (181, 183) and 206 < x < 213 else None); 
    # ilha com o coreto do cristal
    for x, z in disco(lx, lz, 7):
        for y in range(-4, 1): m.por(x, y, z, 'polished_deepslate' if (x, z) in anel(lx, lz, 7) else 'stone' if y else PERGM)
        for y in (1, 2): m.por(x, y, z, AR)
    for x, z in disco(lx, lz, 5): m.por(x, 0, z, RUNAM if (x, z) in anel(lx, lz, 5) else MAGO if (x + z) % 2 else PERGP)
    for k in range(8):
        t = (k + .5) * math.pi / 4; x, z = lx + round(math.cos(t) * 5), lz + round(math.sin(t) * 5)
        for y in range(1, 8): m.por(x, y, z, 'polished_deepslate' if y == 1 else 'create:brass_casing' if y == 7 else PERGC)
    for x, z in anel(lx, lz, 5): m.por(x, 8, z, OCRE)
    beiral(m, lx, lz, 6, 8, eTELHAO); cupula(m, lx, lz, 5, 9, 5, 'create:waxed_oxidized_copper_shingles', OCRE, 8); m.por(lx, 14, lz, LATAO); m.por(lx, 15, lz, LATAO); cristal(m, lx, lz, 16, 5, 1)
    cheia(m, lx, lz, 1, 1, 1, RUNA); cristal(m, lx, lz, 2, 5, 1)
    for z in range(lz - 16, lz - 6):                                              # pontes para a ilha
        for x in range(lx - 1, lx + 2): m.por(x, 0, z, 'dark_oak_planks'); m.por(x, 1, z, AR); m.por(x, 2, z, AR)
        for x in (lx - 2, lx + 2): m.por(x, 0, z, LATAO); m.por(x, 1, z, GLATAO)
    for z in range(lz + 7, lz + 17):
        for x in range(lx - 1, lx + 2): m.por(x, 0, z, 'dark_oak_planks'); m.por(x, 1, z, AR); m.por(x, 2, z, AR)
        for x in (lx - 2, lx + 2): m.por(x, 0, z, LATAO); m.por(x, 1, z, GLATAO)
    for x, z in ((196, 194), (222, 205), (199, 206), (219, 192)): m.por(x, 0, z, 'lily_pad') if m.ler(x, -1, z).startswith('minecraft:water') else None
    # grande estufa
    gx, gz, r = 187, 219, 12
    for x, z in disco(gx, gz, r):
        b = (x, z) in set(anel(gx, gz, r)); d = math.hypot(x - gx, z - gz); t = math.atan2(z - gz, x - gx)
        m.por(x, 0, z, 'polished_deepslate' if b else PERGP if abs(x - gx) < 2 or abs(z - gz) < 2 or 6 < d < 7.5 else 'moss_block' if ruido(x, 0, z) < .4 else 'grass_block[snowy=false]')
        for y in range(1, 5): m.por(x, y, z, (PERGP if y == 1 else OCRE if y == 4 else FERRO if abs(math.sin(t * 6)) * r < 1.1 else 'create:framed_glass') if b else AR)
    cupula(m, gx, gz, r, 5, 12, 'create:framed_glass', COBRE, 12); cheia(m, gx, gz, 2, 17, 17, LATAO); cristal(m, gx, gz, 18, 6, 1.2)
    for f, (a, b) in DIR.items():
        e = LADO[f]
        for k in (-1, 0, 1): x, z = gx + a * r + DIR[e][0] * k, gz + b * r + DIR[e][1] * k; [m.por(x, y, z, AR if y < 4 else OCRE) for y in (1, 2, 3, 4)]
    for x, z, t, h in ((gx - 5, gz - 5, 'purple', 5), (gx + 5, gz + 5, 'blue', 5), (gx + 5, gz - 5, 'cherry', 4), (gx - 5, gz + 5, 'jungle', 6)): arvore(m, x, z, t, h, 2.2)
    for x, z in disco(gx, gz, r - 1):
        if m.livre(x, 1, z) and ('grass_block' in m.ler(x, 0, z) or 'moss' in m.ler(x, 0, z)) and ruido(x, 7, z) < .5: m.por(x, 1, z, mistura([('fern', 3), ('blue_orchid', 3), ('allium', 3), ('azalea', 1), ('short_grass', 3), ('pink_tulip', 2)], x, 8, z))
    cheia(m, gx, gz, 1, 1, 1, RUNA); m.por(gx, 2, gz, LATAO); engrenagem(m, gx, 3, gz, 2, 'y', dentes=8, esp=1); m.por(gx, 4, gz, FROG)
    # canteiro em forma de engrenagem
    cx, cz, R_ = 188, 186, 8
    for a in range(-11, 12):
        for b in range(-11, 12):
            d = math.hypot(a, b); t = math.atan2(b, a); x, z = cx + a, cz + b
            if q(x, z) < 1.28 or d > 10.8: continue
            if d <= R_ + .4 or math.cos(t * 12) > .25 and d <= 10: 
                if d > R_ - 1.5: m.por(x, 0, z, 'grass_block[snowy=false]'); m.por(x, 1, z, folha('azalea' if (a + b) % 3 else 'flowering_azalea'))
                elif abs(math.sin(t * 3)) * d < .9 or d < 2.4: m.por(x, 0, z, PERGP)
                else: m.por(x, 0, z, 'grass_block[snowy=false]'); m.por(x, 1, z, ['allium', 'orange_tulip', 'cornflower', 'pink_tulip', 'oxeye_daisy', 'lily_of_the_valley'][int((t + math.pi) / (math.pi / 3)) % 6])
    for k in range(3): [m.por(cx + round(math.cos(k * math.pi / 3 * 1 + (0)) * s * j), 1, cz + round(math.sin(k * math.pi / 3) * s * j), AR) for s in (-1, 1) for j in range(1, 12) if 'leaves' in m.ler(cx + round(math.cos(k * math.pi / 3) * s * j), 1, cz + round(math.sin(k * math.pi / 3) * s * j))] if k == 0 else None
    m.por(cx, 1, cz, 'polished_deepslate'); m.por(cx, 2, cz, LATAO); engrenagem(m, cx, 5, cz, 2, 'z', dentes=8, esp=1); m.por(cx, 3, cz, FERRO); m.por(cx, 5, cz, FROG)
    # moinho mecânico
    x0, z0 = 222, 224
    for y in range(0, 17):
        r = 5 if y < 5 else 4 if y < 12 else 3; tubo(m, x0, z0, r, y, y, 'polished_deepslate' if y < 2 else OCRE if y in (5, 12) else (PERGM))
        if y in (0, 6, 12): cheia(m, x0, z0, r - 1, y, y, 'spruce_planks')
    beiral(m, x0, z0, 4, 17, eTELHA); cheia(m, x0, z0, 3, 17, 17, TELHA); cupula(m, x0, z0, 3, 18, 4, TELHA, OCRE, 8); m.por(x0, 23, z0, LATAO); m.por(x0, 24, z0, RAIO)
    m.caixa(x0, 15, z0 - 8, x0, 15, z0 - 2, FERRO); 
    for (a, b), (u, v) in (((1, 0), (0, 1)), ((0, 1), (-1, 0)), ((-1, 0), (0, -1)), ((0, -1), (1, 0))):   # quatro pás de lona
        for i in range(1, 11):
            m.por(x0 + a * i, 15 + b * i, z0 - 7, 'stripped_dark_oak_log[axis=%s]' % ('x' if a else 'y'))
            for w in (1, 2):
                if i > 2: m.por(x0 + a * i + u * w, 15 + b * i + v * w, z0 - 7, 'purple_wool' if i in (3, 10) else 'white_wool' if i % 3 or w == 1 else 'dark_oak_planks')
    m.por(x0, 15, z0 - 7, LATAO); m.por(x0, 15, z0 - 8, LATAOB); porta(m, x0 - 5, 1, z0, 'west', 'spruce'); m.por(x0 - 5, 3, z0, OCRE)
    for y in (5, 11): m.por(x0, y, z0, LANT_P)
    for y in range(1, 13): m.por(x0, y, z0 + 3 if y > 4 else z0 + 3, 'create:brass_ladder[facing=north,waterlogged=false]'); m.por(x0, y, z0 + 4, PERGM)
    maquina(m, x0 + 1, 1, z0 - 2, 2, 2, 2, 5); engrenagem(m, x0, 8, z0 - 1, 2, 'y', dentes=8, esp=1); m.por(x0, 7, z0 - 1, FERRO)
    # arvoredo e canteiros soltos
    for x, z, t, h, r in ((176, 175, 'cherry', 5, 2.6), (201, 178, 'purple', 5, 2.4), (228, 178, 'cherry', 5, 2.6), (221, 180, 'purple', 5, 2.4), (203, 222, 'cherry', 5, 2.6), (206, 230, 'purple', 6, 2.6), (175, 204, 'cherry', 5, 2.4), (212, 228, 'cherry', 5, 2.4), (175, 231, 'purple', 5, 2.4), (232, 215, 'cherry', 5, 2.0)):
        if m.ler(x, 0, z).startswith('minecraft:grass') and m.livre(x, 1, z) and m.livre(x, 5, z): arvore(m, x, z, t, h, r)
    for x in range(173, 235):
        for z in range(173, 234):
            if m.ler(x, 0, z).startswith('minecraft:grass') and m.livre(x, 1, z) and ruido(x, 5, z, 8) < .26: m.por(x, 1, z, mistura(FLORES, x, 6, z, 8))

# ---------- estação (leste) ----------
def estacao(m):
    """Saguão no térreo, plataforma na altura do anel suspenso e cobertura de vidro sobre a via."""
    x0, x1, z0, z1 = 215, 233, 94, 120; o = Obra(); e = dict(GOV, vao=6, jan=(3, 6), parede=PERG, pilar=ACO, friso=COBRE); X, Z = x1 - x0 + 1, z1 - z0 + 1
    y = predio(o, 0, 0, X - 1, Z - 1, [11], e, 'polished_deepslate', 1, soalho=PERGP, pular={('west', 0): (1, 2), ('south', 0): (1,)})
    for z in range(9, 18):                                                       # entrada pelo oeste
        for yy in range(1, 9): o.por(0, yy, z, OCRE if z in (9, 17) or yy == 8 else AR if yy < 6 and z != 13 else FERRO if z == 13 else JOURO)
        o.por(-1, 1, z, AR) if o.ler(-1, 1, z) != AR else None
    for x in range(7, 12):
        for yy in range(1, 6): o.por(x, yy, Z - 1, OCRE if x in (7, 11) or yy == 5 else AR); o.por(x, yy, Z, AR)
    # escadarias para a plataforma
    for z in (2, 3, 4): 
        for i in range(11): o.por(4 + i, 1 + i, z, esc('polished_deepslate', 'east')); [o.por(4 + i, k, z, 'polished_deepslate') for k in range(1, 1 + i)]; [o.por(4 + i, 2 + i + k, z, AR) for k in range(4)]
    for i in range(11): o.por(4 + i, 2 + i, 5, GLATAO); o.por(4 + i, 1 + i, 5, 'polished_deepslate')
    for x in range(3, 15): [o.por(x, 12, z, AR) for z in (2, 3, 4) if x > 3]; o.por(x, 12, 5, GLATAO)
    for z in range(9, 25, 4):
        for x in (6, 12): cadeira(o, x, 1, z, 'south'); cadeira(o, x + 1, 1, z, 'south')
    bancada(o, 15, 9, 15, 17, 1, 'dark_oak_planks', LATAO, [LANT, None, 'potted_fern', None]); estante(o, 17, 9, 17, 17, 1, 4)
    for x in (4, 14):
        for z in (8, 14, 20): o.se(x, 10, z, LANT_P)
    o.colar(m, x0, 0, z0)
    P = 11                                                                       # bloco do piso da plataforma
    for x in range(x0, 235):
        for z in range(z0, z1 + 1):
            if not (x0 + 4 <= x <= x0 + 14 and z0 + 2 <= z <= z0 + 4) or x >= x0 + 15: m.por(x, P, z, PERGP if x < 233 else 'yellow_concrete' if x == 234 else 'polished_deepslate')
            if x == x0 + 4 + 10 and z0 + 2 <= z <= z0 + 4: m.por(x, P, z, esc('polished_deepslate', 'east'))
    for z in range(z0, z1 + 1):
        m.por(235, P + 1, z, AR); m.por(234, P - 1, z, viga('z'))
        for k in (1, 2, 3): m.por(234, P + k, z, AR); m.por(233, P + k, z, AR)
    for z in list(range(z0, z1 + 1, 13)):                                        # nave de vidro
        for x in (x0, 240):
            for yy in range(1 if x == 240 else P + 1, 18): m.por(x, yy, z, FERRO if yy % 6 else LATAO)
    for z in range(z0, z1 + 1):
        m.por(x0, 18, z, COBRE); m.por(240, 18, z, COBRE)
        for yy in range(P + 1, 18): 
            if (z - z0) % 13: m.por(x0, yy, z, PERG if yy == P + 1 else JOURO if (z - z0) % 13 not in (6, 7) or yy != 17 else OCRE)
    abobada(m, x0, z0, 240, z1, 18, 9, 'create:framed_glass', COBRE, 'z', 13 // 2, tampas=False)
    for z in (z0, z1):
        for x in range(x0 + 1, 234): m.por(x, P + 1, z, GLATAO)
        engrenagem(m, (x0 + 240) // 2, 24, z + (1 if z == z1 else -1), 3, 'z', dentes=8, esp=1.3); m.por((x0 + 240) // 2, 24, z + (1 if z == z1 else -1), FROG); m.caixa(x0 + 1, 18, z, 239, 18, z, COBRE)
    for z in range(z0 + 3, z1, 7):
        for yy in (24, 25, 26): m.por(224, yy, z, corrente()) if m.ler(224, 27, z) != AR else None
        m.por(224, 23, z, FROG)
        for x in (219, 229): assento(m, x, P + 1, z, 'purple'); assento(m, x, P + 1, z + 1, 'purple')
    for z in (z0 + 8, z0 + 18): m.por(232, P + 1, z, FERRO); m.por(232, P + 2, z, FERRO); m.por(232, P + 3, z, LATAO); m.por(232, P + 4, z, LANT)
