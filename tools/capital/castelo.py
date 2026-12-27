"""A cidadela do imperador Nero, a esplanada com a escadaria e os monumentos da praça.
Coordenadas do mundo (y = 0 é a rua; o eixo é x = 128; a praça fica ao sul). O castelo é simétrico: desenha-se a metade oeste e espelha-se."""
from pecas import *

C = 128
B = 10                                        # piso da cidadela; os pés ficam em B + 1
F = B + 1
PEDRA = mix((PERG, 7), ('create:cut_limestone', 2), (PERGM, 2), sal=21)
BASE = mix(('polished_deepslate', 5), ('deepslate_bricks', 3), ('deepslate_tiles', 1), sal=22)
LAJEADO = mix((PERG, 3), ('create:cut_limestone', 4), (PERGP, 4), sal=9)
TELHADO = lambda x, y, z: RUNA if y % 7 == 0 else FONTEP if ruido(x, y, z, 5) < .25 else FONTE

# ---------- ferramentas ----------
def espelhar(h, dest):
    """Copia a metade oeste e a sua imagem do outro lado do eixo."""
    troca = {'east': 'west', 'west': 'east'}; cache = {}
    def st(s):
        if '[' not in s: return s
        if s not in cache:
            n, p = partir(s); q = dict(p)
            if p.get('facing') in troca: q['facing'] = troca[p['facing']]
            if p.get('hinge'): q['hinge'] = 'left' if p['hinge'] == 'right' else 'right'
            cache[s] = juntar(n, q)
        return cache[s]
    for (x, y, z), s in h.b.items():
        if x <= C: dest.b[x, y, z] = s; dest.b[2 * C - x, y, z] = st(s) if x < C else s
    for x, y, z in h.voa: dest.voa.add((x, y, z)); dest.voa.add((2 * C - x, y, z))
def ogiva(w, k, base):
    """Contorno de arco quebrado: meia-largura w, reto até base; k abre os centros. Devolve dentro(dx, y) e o y do bico."""
    return (lambda dx, y: abs(dx) <= w if y <= base else (abs(dx) + k) ** 2 + (y - base) ** 2 <= (w + k + .3) ** 2), base + int(math.sqrt((w + k + .3) ** 2 - k * k))
def arcada(o, face, a, fixo, y0, w, base, k=None, vidro=JOURO, moldura=OCRE, fundo=None, prof=1, mainel=0, travessa=0):
    """Janela em ogiva centrada em a. fundo = luz atrás do vidro (janela cega)."""
    dx, dz = DIR[face]; P = (lambda s, y, d=0: (s, y, fixo + dz * d)) if dz else (lambda s, y, d=0: (fixo + dx * d, y, s))
    k = w * .6 if k is None else k; den, bico = ogiva(w, k, base); fo, bf = ogiva(w + 1, k, base)
    for y in range(y0 - 1, bf + 1):
        for u in range(-w - 1, w + 2):
            if y >= y0 and den(u, y):
                v = vidro
                if mainel and u % mainel == 0 and abs(u) < w: v = moldura
                if travessa and (y - y0) % travessa == travessa - 1: v = moldura
                o.por(*P(a + u, y), v)
                for q in range(1, prof): o.por(*P(a + u, y, -q), AR)
                if fundo: o.por(*P(a + u, y, -prof), fundo if (u + y) % 2 == 0 else 'amethyst_block')
            elif fo(u, y): o.por(*P(a + u, y), moldura); o.por(*P(a + u, y, 1), moldura) if not den(u, y) and y >= y0 else None
    return bico
def ameias(o, face, a0, a1, fixo, y, prof=4):
    """Mata-cães, parapeito e ameias no alto de um pano; y = piso onde se anda."""
    dx, dz = DIR[face]; P = (lambda s, yy, d=0: (s, yy, fixo + dz * d)) if dz else (lambda s, yy, d=0: (fixo + dx * d, yy, s))
    for a in range(a0, a1 + 1):
        o.por(*P(a, y - 1, 1), esc(ePERGP, OPP[face], 'top')) if a % 2 else None
        o.por(*P(a, y, 1), OCRE); o.por(*P(a, y + 1, 1), FUNDA)
        if a % 4 in (0, 1): o.por(*P(a, y + 2, 1), FUNDA); o.por(*P(a, y + 3, 1), laje(OCRE))
        else: o.por(*P(a, y + 2, 1), laje('deepslate_tile'))
def pano(o, face, a0, a1, fixo, y1, prof=4, passo=10, dentro=True):
    """Muralha da cidadela: base escura, contrafortes de aço em degraus e fendas de mana acesas."""
    dx, dz = DIR[face]; P = (lambda s, y, d=0: (s, y, fixo + dz * d)) if dz else (lambda s, y, d=0: (fixo + dx * d, y, s))
    for a in range(a0, a1 + 1):
        q = (a - C) % passo if dz else a % passo
        for d in range(-prof + 1, 1):
            for y in range(-1, y1 + 1):
                b = BASE if y < 5 else COBRE if y in (5, y1 - 2) else 'polished_andesite' if y == y1 else PEDRA
                o.por(*P(a, y, d), b if d in (0, -prof + 1) or y in (y1, y1 - 1) else 'deepslate[axis=y]')
        if q in (0, 1):
            for y in range(-1, y1 - 1):
                o.por(*P(a, y, 1), BASE if y < 5 else ACO if y % 6 else LATAO)
                if y < y1 - 7: o.por(*P(a, y, 2), BASE if y < 5 else ACO)
                elif y == y1 - 7: o.por(*P(a, y, 2), esc(ePERGP, OPP[face]))
                if y < 5: o.por(*P(a, y, 3), BASE)
                elif y == 5: o.por(*P(a, y, 3), esc('polished_deepslate', OPP[face]))
        elif q in (5, 6):
            for y in range(7, y1 - 3): o.por(*P(a, y), VR); o.por(*P(a, y, -1), FROG if y % 3 == 0 else 'amethyst_block')
            o.por(*P(a, 6), OCRE); o.por(*P(a, y1 - 3), OCRE)
        if dentro: o.por(*P(a, y1 + 1, -prof + 1), GLATAO if q not in (0,) else LATAO)
        if dentro and q == 0: o.por(*P(a, y1 + 2, -prof + 1), LANT)
    ameias(o, face, a0, a1, fixo, y1, prof)
def torre(o, x, z, r, y1, hr, y0=-1, vaos=11, sino=1.3, topo=6, cor=TELHADO):
    """Torre redonda: nervuras de aço, fendas acesas, mata-cães, ameias, lanterna e agulha com cristal."""
    def pele(a, y, b):
        t = math.atan2(b - z, a - x); eixo = a == x or b == z
        if y < 5: return BASE(a, y, b)
        if eixo and (y - y0) % vaos in (4, 5, 6, 7) and y < y1 - 4: return VR
        if y in (5, y1 - 2) or (y - y0) % (vaos * 2) == vaos * 2 - 1: return COBRE
        return PEDRA(a, y, b)
    a_ = set(anel(x, z, r))
    for u, v in disco(x, z, r):
        for y in range(y0, y1 + 1):
            if (u, v) in a_: o.por(u, y, v, pele)
            elif (abs(u - x) == r - 1 and v == z or abs(v - z) == r - 1 and u == x) and (y - y0) % vaos in (4, 5, 6, 7) and y < y1 - 4: o.por(u, y, v, FROG if y % 2 else 'amethyst_block')
            else: o.por(u, y, v, 'deepslate[axis=y]' if y > y0 + 1 else BASE)
    for u, v in set(disco(x, z, r + 1)) - set(disco(x, z, r)):                    # nervuras e sapata
        t = math.atan2(v - z, u - x)
        for y in range(y0, y1 - 1):
            if y < 4: o.por(u, y, v, BASE)
            elif abs(math.cos(t * 2)) * (r + 1) < 1.5: o.por(u, y, v, ACO if y % 6 else LATAO)
    beiral(o, x, z, r + 2, y1 - 1, ePERGP); cheia(o, x, z, r + 1, y1 - 1, y1 - 1, PERGP); cheia(o, x, z, r + 2, y1, y1, OCRE); cheia(o, x, z, r + 1, y1, y1, 'polished_andesite')
    for u, v in anel(x, z, r + 2):
        k = int((math.atan2(v - z, u - x) + math.pi) * (r + 2) / 2); o.por(u, y1 + 1, v, FUNDA); o.por(u, y1 + 2, v, FUNDA if k % 2 else laje('deepslate_tile'))
        if k % 2: o.por(u, y1 + 3, v, laje(OCRE))
    q = r - 1; c_ = set(anel(x, z, q))
    for u, v in disco(x, z, q):                                                   # lanterna
        for y in range(y1 + 1, y1 + topo + 1):
            t = math.atan2(v - z, u - x); pil = abs(math.sin(t * 4)) * q < 1.2
            o.por(u, y, v, (PERGC if pil or y > y1 + topo - 1 else JOURO if y > y1 + 1 else OCRE) if (u, v) in c_ else FROG if (u, v) == (x, z) else AR)
    y = y1 + topo + 1
    beiral(o, x, z, q + 1, y - 1, ePERGP); faixa(o, x, z, q + 1, y, OCRE); agulha(o, x, z, q + 1, y, hr, cor, sino, oco=False, nerv=OCRE); faixa(o, x, z, q + 1, y, OCRE)
    t = y + hr - 2
    for u, v in disco(x, z, 1): o.por(u, t, v, LATAO)
    cristal(o, x, z, t + 1, max(5, r), max(1.1, r * .22)); return t + 1 + max(5, r)
def torre_quadrada(o, x0, z0, x1, z1, y0, y1, hr, faces=('south', 'north', 'west', 'east')):
    """Torre quadrada com contrafortes nas quinas, lancetas acesas e agulha de quatro águas."""
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2; w = x1 - x0
    o.contorno(x0, z0, x1, z1, y0, y1, lambda x, y, z: BASE(x, y, z) if y < y0 + 5 else PEDRA(x, y, z)); o.ar(x0 + 1, y0, z0 + 1, x1 - 1, y1 - 1, z1 - 1)
    for y in range(y0 + 16, y1, 17): o.contorno(x0, z0, x1, z1, y, y, COBRE); o.contorno(x0, z0, x1, z1, y + 1, y + 1, OCRE); o.anel_esc(x0 - 1, z0 - 1, x1 + 1, z1 + 1, y, ePERGP, 'top')
    for x, dx in ((x0, 1), (x1, -1)):                                            # quinas
        for z, dz in ((z0, 1), (z1, -1)):
            for y in range(y0, y1 + 1):
                for i in range(-1, 3):
                    for j in range(-1, 3):
                        if i < 1 or j < 1: o.por(x + dx * i, y, z + dz * j, BASE if y < y0 + 5 else LATAO if (y - y0) % 17 == 16 else ACO)
    for f in faces:
        a, fx = (cx, z1 if f == 'south' else z0) if DIR[f][1] else (cz, x1 if f == 'east' else x0)
        for y in range(y0 + 6, y1 - 12, 17): arcada(o, f, a, fx, y, 1, y + 6, vidro=VR, fundo=FROG)
    o.caixa(x0, y1, z0, x1, y1, z1, PERGP); o.anel_esc(x0 - 2, z0 - 2, x1 + 2, z1 + 2, y1, ePERGP, 'top'); o.contorno(x0 - 1, z0 - 1, x1 + 1, z1 + 1, y1, y1, OCRE)
    for f, a, b, fx in (('south', x0 - 2, x1 + 2, z1 + 1), ('north', x0 - 2, x1 + 2, z0 - 1), ('east', z0 - 2, z1 + 2, x1 + 1), ('west', z0 - 2, z1 + 2, x0 - 1)):
        ameias(o, f, a, b, fx, y1)
    for x, z in ((x0 - 1, z0 - 1), (x1 + 1, z0 - 1), (x0 - 1, z1 + 1), (x1 + 1, z1 + 1)):  # pináculos
        o.caixa(x - 1, y1, z - 1, x + 1, y1 + 5, z + 1, PERGP); o.caixa(x - 1, y1 + 6, z - 1, x + 1, y1 + 6, z + 1, OCRE); agulha(o, x, z, 1, y1 + 7, 7, FONTE, .8, oco=False); o.por(x, y1 + 14, z, rod())
    y = y1 + 1; a, b, c, d = x0 + 1, z0 + 1, x1 - 1, z1 - 1
    for i in range(hr):                                                          # agulha: sobe mais do que fecha
        k = int((1 - (1 - i / hr) ** 1.25) * w / 2)
        p, q, r, s = a + k, b + k, c - k, d - k
        if p > r or q > s: break
        o.caixa(p, y + i, q, r, y + i, s, TELHADO)
        for u, v in ((p, q), (r, q), (p, s), (r, s)): o.por(u, y + i, v, OCRE)
    o.caixa(cx, y + hr - 3, cz, cx, y + hr, cz, LATAO); cristal(o, cx, cz, y + hr, 7, 1.6); return y + hr + 7
def estandarte(o, face, a, fixo, y1, h, w=2):
    """Bandeira imperial de lã: campo roxo, orla dourada e a engrenagem com o cristal."""
    dx, dz = DIR[face]; P = (lambda s, y, d=0: (s, y, fixo + dz * d)) if dz else (lambda s, y, d=0: (fixo + dx * d, y, s))
    for u in range(-w - 1, w + 2): o.por(*P(a + u, y1 + 1), LATAO if abs(u) == w + 1 else 'stripped_dark_oak_log[axis=%s]' % ('x' if dz else 'z'))
    ce = y1 - h * 2 // 5
    for y in range(y1 - h + 1, y1 + 1):
        for u in range(-w, w + 1):
            if y - (y1 - h) <= abs(abs(u) - w // 2) and w > 1: continue        # rabo de andorinha
            d = math.hypot(u, y - ce); b = 'yellow_wool' if abs(u) == w else 'purple_wool'
            if d < 2.3 and w > 1: b = 'orange_wool' if d > 1.2 else 'magenta_wool' if d > .5 else 'white_wool'
            o.por(*P(a + u, y), b)
def pistao(o, x, z, y0, h, curso, r=2):
    """Pistão monumental: cilindro de aço com cintas, haste de latão e cabeçote."""
    cheia(o, x, z, r + 1, y0, y0, BASE); cheia(o, x, z, r + 1, y0 + 1, y0 + 1, FERRO)
    for y in range(y0 + 2, y0 + h):
        for u, v in disco(x, z, r): o.por(u, y, v, COBRE if (y - y0) % 5 == 0 else ACO)
        if (y - y0) % 5 == 2: o.por(x, y, z + r, FROGA)
    for u, v in anel(x, z, r + 1): o.por(u, y0 + h, v, LATAO)
    cheia(o, x, z, r, y0 + h, y0 + h, FERRO)
    for y in range(y0 + h + 1, y0 + h + curso): cheia(o, x, z, 1, y, y, 'waxed_copper_block' if (y - y0) % 3 else LATAOB)
    cheia(o, x, z, r, y0 + h + curso, y0 + h + curso + 1, FERRO); faixa(o, x, z, r, y0 + h + curso, LATAO)
def reator(o, x, z, y, h=14, r=3, R=5):
    """Reator de cristal: berço de ferro, quatro garras, anéis de cobre e o cristal aceso."""
    cheia(o, x, z, R + 1, y, y, BASE); faixa(o, x, z, R + 1, y, OCRE); cheia(o, x, z, R - 1, y + 1, y + 1, FERRO); faixa(o, x, z, R - 1, y + 1, LATAO); cheia(o, x, z, 2, y + 2, y + 2, RUNA)
    for a, b in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        for i in range(h):
            t = i / (h - 1); k = round((R - .6) * .75 * (1 - .75 * t ** 3))
            o.por(x + a * k, y + 1 + i, z + b * k, ACOP if i % 5 else LATAO); 
            if i < h - 3: o.por(x + a * (k + 1), y + 1 + i, z + b * k, ACO) ; o.por(x + a * k, y + 1 + i, z + b * (k + 1), ACO)
    for yy, m in ((y + 4, COBRE), (y + h - 3, OCRE)):
        for u, v in anel(x, z, R - 1): o.por(u, yy, v, m) if o.livre(u, yy, v) else None
    cristal(o, x, z, y + 3, h + 1, r)
def obelisco(o, x, z, h=22, y=1):
    """Obelisco de ferro escuro com veio de mana nas quatro faces e cristal na ponta."""
    o.caixa(x - 3, y, z - 3, x + 3, y, z + 3, BASE); o.anel_esc(x - 3, z - 3, x + 3, z + 3, y, 'polished_deepslate'); o.caixa(x - 2, y + 1, z - 2, x + 2, y + 2, z + 2, PERGP); o.contorno(x - 2, z - 2, x + 2, z + 2, y + 2, y + 2, OCRE)
    o.anel_esc(x - 2, z - 2, x + 2, z + 2, y + 3, OCRE)
    for yy in range(y + 3, y + h):
        fino = yy > y + h * .72
        for a in range(-1, 2):
            for b in range(-1, 2):
                if fino and abs(a) + abs(b) == 2: continue
                q = abs(a) + abs(b); o.por(x + a, yy, z + b, FROG if q == 0 else VR if q == 1 and (yy - y) % 6 not in (0,) else RUNA if q == 1 else 'polished_deepslate' if (yy - y) % 6 else LATAO)
    for f, (a, b) in DIR.items(): o.por(x + a, y + h, z + b, esc(OCRE, OPP[f]))
    o.por(x, y + h, z, LATAO); cristal(o, x, z, y + h + 1, 5, 1.2)

# ---------- autômato colossal ----------
def colosso(o, x, z, y):
    """Autômato de guarda, de frente para o sul, mãos no punho da espada. 27 de altura."""
    A, P, O, N = ACO, PERGP, OCRE, ACOP
    for s in (-1, 1):
        o.caixa(x + s * 3 - 1, y, z - 2, x + s * 3 + 1, y + 1, z + 2, N); o.caixa(x + s * 3 - 1, y + 2, z - 1, x + s * 3 + 1, y + 9, z + 1, A)   # pernas
        o.caixa(x + s * 3 - 1, y + 5, z + 2, x + s * 3 + 1, y + 6, z + 2, O); o.caixa(x + s * 3 - 1, y + 2, z + 2, x + s * 3 + 1, y + 4, z + 2, P)
        o.por(x + s * 3, y + 6, z + 2, FROGA); o.por(x + s * 3, y + 5, z + 2, LATAO)
        o.caixa(x + s * 7 - 1, y + 13, z - 1, x + s * 7 + 1, y + 20, z + 1, A); o.caixa(x + s * 7 - 1, y + 12, z, x + s * 7 + 1, y + 13, z + 3, N)   # braços
        o.caixa(min(x + s * 6, x + s * 2), y + 12, z + 3, max(x + s * 6, x + s * 2), y + 13, z + 4, A); o.caixa(min(x + s, x + s * 2), y + 11, z + 4, max(x + s, x + s * 2), y + 14, z + 5, O)
        for u, v in disco(x + s * 7, z, 3):                                      # ombreiras
            o.por(u, y + 20, v, COBRE); o.por(u, y + 21, v, O) if math.hypot(u - x - s * 7, v - z) < 2.6 else None
            if math.hypot(u - x - s * 7, v - z) < 1.5: o.por(u, y + 22, v, RUNA)
        o.por(x + s * 7, y + 23, z, 'amethyst_block'); o.por(x + s * 7, y + 24, z, rod())
        cano(o, [(x + s * 3, y + 14, z - 3), (x + s * 3, y + 20, z - 3)]); o.por(x + s * 3, y + 21, z - 3, LANT)
    o.caixa(x - 4, y + 10, z - 2, x + 4, y + 11, z + 2, N); o.caixa(x - 4, y + 11, z + 2, x + 4, y + 11, z + 2, O)
    o.caixa(x - 4, y + 12, z - 2, x + 4, y + 20, z + 2, A); o.caixa(x - 5, y + 16, z - 2, x + 5, y + 20, z + 2, A); o.caixa(x - 5, y + 20, z - 2, x + 5, y + 20, z + 2, O)
    engrenagem(o, x, y + 17, z + 3, 2.6, 'z', aro=O, raio=COBRE, cubo=FROG, dentes=8, esp=1.1)
    for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): o.por(x + a, y + 17 + b, z + 3, FROG if not a and not b else VR)
    o.caixa(x - 1, y + 21, z - 1, x + 1, y + 21, z + 1, N); o.caixa(x - 2, y + 22, z - 2, x + 2, y + 26, z + 2, A); o.caixa(x - 2, y + 22, z + 2, x + 2, y + 23, z + 2, P)   # cabeça
    o.caixa(x - 2, y + 24, z + 1, x + 2, y + 24, z + 1, FROG); o.caixa(x - 2, y + 24, z + 2, x + 2, y + 24, z + 2, VM); o.caixa(x, y + 22, z + 3, x, y + 23, z + 3, O); o.caixa(x - 2, y + 25, z + 2, x + 2, y + 25, z + 2, O)
    o.caixa(x, y + 27, z - 2, x, y + 27, z + 2, O); o.caixa(x, y + 28, z - 3, x, y + 28, z + 1, 'purple_wool'); o.caixa(x, y + 24, z - 3, x, y + 27, z - 3, 'purple_wool')
    for yy in range(y, y + 11): o.caixa(x - 1 if yy > y + 1 else x, yy, z + 5, x + 1 if yy > y + 1 else x, yy, z + 5, FERRO); o.por(x, yy, z + 5, VR); o.por(x, yy, z + 4, FROG if yy > y + 1 else FERRO)
    o.caixa(x - 4, y + 11, z + 5, x + 4, y + 11, z + 5, O); o.caixa(x, y + 12, z + 5, x, y + 15, z + 5, N); o.por(x, y + 16, z + 5, 'amethyst_block')
    for u in range(-4, 5):                                                       # capa
        for k in range(18): o.por(x + u, y + 19 - k, z - 3 - (k > 8) - (k > 14), 'purple_wool' if abs(u) < 4 else 'yellow_wool') if o.livre(x + u, y + 19 - k, z - 3 - (k > 8) - (k > 14)) else None

# ---------- cidadela ----------
def plataforma(h):
    """O maciço em que tudo se apoia: terraço de z -56 a 14 e o pátio de honra avançado até z 47."""
    for x in range(28, C + 1):
        for z in range(-56, 48):
            if x < 86 and z > 14: continue
            for y in range(-1, B + 1): h.por(x, y, z, LAJEADO if y == B else 'deepslate[axis=y]')
    pano(h, 'north', 28, C, -56, 20); pano(h, 'west', -56, 14, 28, 20); pano(h, 'south', 28, 85, 14, 20)
    # frente do pátio de honra: arcos cegos acesos, sem muro alto
    for face, a0, a1, fx in (('west', 15, 47, 86), ('south', 86, 104, 47)):
        dx, dz = DIR[face]; P = (lambda s, y, d=0: (s, y, fx + dz * d)) if dz else (lambda s, y, d=0: (fx + dx * d, y, s))
        for a in range(a0, a1 + 1):
            for y in range(-1, B): h.por(*P(a, y), BASE if y < 3 else PEDRA)
            q = (a - a0) % 8
            if q == 0:
                for y in range(-1, B): h.por(*P(a, y, 1), BASE if y < 3 else ACO if y != 6 else LATAO)
                h.por(*P(a, 0, 2), BASE); h.por(*P(a, 1, 2), esc('polished_deepslate', OPP[face]))
            h.por(*P(a, B, 1), OCRE); h.por(*P(a, B - 1, 1), esc(ePERGP, OPP[face], 'top')) if q else None
            h.por(*P(a, B + 1, 1), LATAO if q == 0 else GLATAO); h.por(*P(a, B + 2, 1), LANT) if q == 0 else None
        for a in range(a0 + 4, a1 - 2, 8): arcada(h, face, a, fx, 2, 2, 5, vidro=VR, fundo=FROG)
def escadaria(o):
    """De z 48 a 71: dez degraus de dois passos com um patamar no meio; 49 de largura, com veio de mana no eixo."""
    z = 48; y = B
    def linha(z, y, degrau):
        for x in range(104, 153):
            k = abs(x - C)
            for yy in range(-1, y): o.por(x, yy, z, 'deepslate[axis=y]')
            if degrau: o.por(x, y, z, esc('ars_nouveau:smooth_sourcestone' if k <= 3 else OCRE if k in (4, 23, 24) else ePERGP, 'north'))
            else: o.por(x, y, z, (VR if k == 0 else RUNAM if k <= 2 else MAGO) if k <= 3 else OCRE if k in (4, 23, 24) else PERGP)
            if not degrau and k in (4, 14, 24) and (z % 4 == 1 or k == 4): o.por(x, y, z, FROGA if k == 14 else FROG)
            if not degrau and k == 0: o.por(x, y - 1, z, FROG)
    for i in range(10):
        linha(z, y, True); y -= 1; z += 1; linha(z, y, False); z += 1
        if i == 4:
            for _ in range(4): linha(z, y, False); z += 1
    for s in (-1, 1):                                                            # guarda-corpos com pedestais
        for q in range(48, z):
            alto = B if q < 53 else 5 if q < 64 else 2
            for x in (C + s * 25, C + s * 26, C + s * 27):
                for yy in range(-1, alto + 1): o.por(x, yy, q, BASE if yy < 3 else PEDRA)
                o.por(x, alto + 1, q, OCRE if x != C + s * 26 else PERGP)
        for q, alto in ((50, B), (59, 5), (69, 2)):
            x = C + s * 26; o.caixa(x - 1, alto + 1, q - 1, x + 1, alto + 3, q + 1, 'polished_deepslate'); o.anel_esc(x - 2, q - 2, x + 2, q + 2, alto + 4, OCRE, 'top'); o.caixa(x - 1, alto + 4, q - 1, x + 1, alto + 4, q + 1, OCRE)
            cristal(o, x, q, alto + 5, 7, 1.6)
def alas(h):
    """Alas das máquinas: salão único atrás de três janelões, para se ver tudo de fora."""
    x0, x1, z0, z1, y1 = 46, 97, -40, -6, 44
    h.contorno(x0, z0, x1, z1, F, y1, lambda x, y, z: BASE(x, y, z) if y < F + 3 else PEDRA(x, y, z)); h.contorno(x0 + 1, z0 + 1, x1 - 1, z1 - 1, F, y1, PEDRA); h.ar(x0 + 2, F, z0 + 2, x1 - 2, y1 - 1, z1 - 2)
    for y, b in ((F + 3, COBRE), (y1 - 4, COBRE), (y1 - 3, OCRE)): h.contorno(x0, z0, x1, z1, y, y, b)
    for x in (55, 71, 87):
        for f, fx in (('south', z1), ('north', z0)): arcada(h, f, x, fx, F + 5, 5, F + 19, k=4, vidro=JOURO, prof=2, mainel=3, travessa=6)
    for z in (-29, -17): arcada(h, 'west', z, x0, F + 5, 3, F + 19, vidro=JOURO, prof=2, mainel=2, travessa=6)
    for x in (47, 63, 79, 95):                                                   # contrafortes em três recuos
        for f, zz, d in (('south', z1, 1), ('north', z0, -1)):
            for w in (-1, 0, 1):
                for k, alto in ((1, 42), (2, 34), (3, 24)):
                    for y in range(F, alto + 1): h.por(x + w, y, zz + d * k, BASE if y < F + 4 else LATAO if y % 9 == 0 else ACO)
                    h.por(x + w, alto + 1, zz + d * k, esc(ePERGP, OPP[f]))
    h.caixa(x0, y1, z0, x1, y1, z1, PERGP); h.anel_esc(x0 - 1, z0 - 1, x1 + 1, z1 + 1, y1 - 1, ePERGP, 'top')
    for f, a, b, fx in (('south', x0 - 1, x1, z1), ('north', x0 - 1, x1, z0), ('west', z0 - 1, z1 + 1, x0)): ameias(h, f, a, b, fx, y1)
    yy, a, b, c, d = mansarda(h, x0 + 3, z0 + 3, x1, z1 - 3, y1 + 1, 'ars_nouveau:sourcestone', 5, 0, FUNDA, GLATAO)
    for x in (55, 71, 87):
        bobina(h, x, -23, yy + 1, 11, 2)
        for f, zz, d in (('south', z1 - 3, 1), ('north', z0 + 3, -1)):           # águas-furtadas
            h.caixa(x - 2, y1 + 1, zz - 4 if d > 0 else zz, x + 2, y1 + 6, zz if d > 0 else zz + 4, PERGP); arcada(h, f, x, zz, y1 + 2, 1, y1 + 4, vidro=VR, fundo=FROG)
            for i in range(4):
                for q in range(6):
                    v = zz + d - d * q
                    if i < 3: h.por(x - 3 + i, y1 + 6 + i, v, esc('ars_nouveau:sourcestone', 'east')); h.por(x + 3 - i, y1 + 6 + i, v, esc('ars_nouveau:sourcestone', 'west')); [h.por(u, y1 + 6 + i, v, FONTE) for u in range(x - 2 + i, x + 3 - i)]
                    else: h.por(x, y1 + 9, v, laje(OCRE))
def corpo(h):
    """O palácio: nave do trono no meio, naves laterais e paredes de 50 de altura."""
    x0, z0, z1, y1 = 98, -42, 22, 60
    for x in range(x0, C + 1):
        for z in range(z0, z1 + 1):
            for y in range(F, y1 + 1):
                borda = x < x0 + 2 or z < z0 + 2 or z > z1 - 2
                nave = x > 111; dentro_ = False
                if not borda:
                    if nave: dentro_ = y < 43 or ((x - C) / 16.6) ** 2 + ((y - 42) / 14.6) ** 2 <= 1
                    elif 100 <= x <= 109: dentro_ = y < 25 or 26 <= y < 56
                if dentro_: h.por(x, y, z, AR)
                else: h.por(x, y, z, BASE if y < F + 4 and borda else PERGP if y == 25 else (COBRE if (z + 42) % 8 in (0, 1) else (FROG if y % 4 else FROGA) if (z + 42) % 8 == 4 and y % 2 == 0 else VR if 50 < y < 58 and abs(x - C) < 8 else PERG) if nave and not borda and y > 42 else PEDRA)
    for z in range(-34, 20, 8):                                                  # arcos entre a nave e as laterais
        den, bico = ogiva(2, 2, F + 8); de2, _ = ogiva(2, 2, 36)
        for d in range(-3, 4):
            for y in range(F, 42):
                for x in (110, 111):
                    if den(d, y) or 27 <= y and de2(d, y): h.por(x, y, z + d, AR)
                    elif abs(d) == 3 and y > F + 8 or y in (25, 26): h.por(x, y, z + d, OCRE)
            h.por(111, 27, z + d, GLATAO) if abs(d) < 3 else None
    for z in range(-38, 24, 8):                                                  # feixes de colunas
        if z > 20: continue
        for y in range(F, 43):
            m = BASE if y < F + 2 else OCRE if y in (F + 2, 41, 42) else LATAO if y % 12 == 0 else PERGC
            for a, b in ((112, 0), (113, 0), (112, 1), (112, -1), (111, 0)): h.por(a, y, z + b, m)
        h.por(114, 20, z, viga('x')); h.por(115, 20, z, LATAO); h.por(115, 19, z, FROG); h.por(115, 18, z, laje(OCRE, 'top')); h.por(114, 32, z, viga('x')); h.por(115, 32, z, LATAO); h.por(115, 31, z, FROG); h.por(115, 30, z, laje(OCRE, 'top')); h.por(114, 43, z, FROGA); h.por(114, 14, z, FROG); h.por(114, 13, z, esc(OCRE, 'west', 'top')); h.por(114, 15, z, esc(OCRE, 'west'))
    for z in (-34, -26, -18, -10): arcada(h, 'west', z, x0, 46, 2, 52, vidro=JOURO, prof=2)
    for z in (-1, 7): arcada(h, 'west', z, x0, F + 6, 2, 32, vidro=JOURO, prof=2, travessa=6); arcada(h, 'west', z, x0, 44, 2, 52, vidro=JOURO, prof=2)
    for x in (105,): arcada(h, 'north', x, z0, F + 6, 2, 36, vidro=JOURO, prof=2, travessa=6)
    for x in (103, 111):
        for y in range(F, 57): h.por(x, y, z0 - 1, BASE if y < F + 4 else ACO if y % 9 else LATAO); h.por(x, y, z0 - 2, BASE if y < F + 4 else ACO) if y < 40 else None
    h.anel_esc(x0 - 1, z0 - 1, 2 * C - x0 + 1, z1 + 1, y1 - 1, ePERGP, 'top')
    for f, a, b, fx in (('north', x0 - 1, C, z0), ('west', z0 - 1, z1 + 1, x0)): ameias(h, f, a, b, fx, y1)
    # telhado sobre a frente, com a empena de 19 de altura
    for i in range(19):
        x = 109 + i
        for z in range(3, 26): h.por(x, 61 + i, z, esc('ars_nouveau:sourcestone', 'east') if i % 5 != 4 else esc(OCRE, 'east'))
        for z in range(3, 25):
            for q in range(x + 1, C + 1): h.por(q, 61 + i, z, PEDRA if z >= 22 else AR if z != 3 else PEDRA)
    for z in range(3, 26): h.por(C, 80, z, LATAO if z % 4 else FROGA)
    # passagem para a ala
    for z in range(-23, -16):
        for y in range(F, F + 10):
            den, _ = ogiva(2, 2, F + 5)
            for x in range(95, 100): h.por(x, y, z, AR if den(z + 20, y) else OCRE)
def frontao(o):
    """Eixo da fachada: portal em ogivas, relógio-rosácea, galeria e olho de cristal na empena."""
    for d, w in ((0, 6), (1, 7), (2, 8), (3, 9), (4, 10)):                          # arquivoltas
        z = 22 + d; den, _ = ogiva(w, 4, F + 10); fora, bico = ogiva(w + 1, 4, F + 10)
        for y in range(F, bico + 1):
            for u in range(-w - 1, w + 2):
                if den(u, y):
                    o.por(C + u, y, z, AR)
                    if d == 0: [o.por(C + u, y, q, AR) for q in (20, 21)]
                elif fora(u, y): o.por(C + u, y, z, (OCRE, 'polished_deepslate', PERGC if y <= F + 10 else RUNA, OCRE, ACO)[d] if y > F + 1 else 'polished_deepslate')
        if d == 4:
            for y in range(F, bico + 3):
                for u in range(-13, 14):
                    if not fora(u, y) and abs(u) <= 13 - max(0, y - F - 17): [o.por(C + u, y, q, PERG if q < 26 else PEDRA) for q in range(23, 27)]
            for i in range(14):                                                      # guarda-pó
                y = F + 18 + i
                for s in (-1, 1): 
                    for q in range(23, 28): o.por(C + s * (13 - i), y, q, esc(OCRE, 'west' if s > 0 else 'east')) if i < 13 else o.por(C, y, q, LATAO)
    den, bico = ogiva(6, 4, F + 10)                                              # tímpano: vidro e engrenagem
    for u in range(-6, 7):
        for y in range(F + 11, bico + 1):
            if den(u, y): o.por(C + u, y, 22, VR); o.por(C + u, y, 21, FROG if (u + y) % 3 == 0 else VM)
        o.por(C + u, F + 11, 22, OCRE); o.por(C + u, F + 11, 23, OCRE); o.por(C + u, F + 10, 22, GFERRO if u % 2 else LATAO); o.por(C + u, F + 11, 21, OCRE)
    engrenagem(o, C, F + 14, 23, 3, 'z', aro=LATAO, raio=LATAO, cubo=FROG, dentes=10, esp=1.2)
    # rosácea-relógio
    Y = 51
    for u in range(-15, 16):
        for v in range(-9, 16): o.por(C + u, Y + v, 22, PEDRA) if abs(u) < 17 and Y + v < 61 else None
    for s in (-1, 1): engrenagem(o, C + s * 15, Y - 9, 23, 4, 'z', aro=OCRE, raio=FERRO, dentes=10, esp=1.4, giro=.2); engrenagem(o, C + s * 15, Y + 9, 23, 3, 'z', aro='waxed_oxidized_cut_copper', raio=FERRO, dentes=8, esp=1.3)
    for u in range(-3, 4):                                                       # olho da empena
        for v in range(-3, 4):
            d = math.hypot(u, v)
            if d <= 3.4: o.por(C + u, 73 + v, 24, OCRE if d > 2.5 else VR); o.por(C + u, 73 + v, 23, FROG)
    for x in range(C - 18, C + 19): o.por(x, 60, 24, OCRE); o.por(x, 59, 24, esc(ePERGP, 'north', 'top')); o.por(x, 60, 23, PERGP); o.por(x, 59, 23, PERGP)
    engrenagem(o, C, Y, 24, 12, 'z', aro=COBRE, raio=ACO, cubo=ACO, dentes=24, esp=2.4, furo=False)
    for u in range(-10, 11):
        for v in range(-10, 11):
            d = math.hypot(u, v); t = math.atan2(v, u)
            if d <= 9.6: o.por(C + u, Y + v, 25, OCRE if d > 8.8 or abs(d - 4.5) < .5 else ACO if abs(math.sin(t * 6)) * d < .5 and d > 4 else 'smooth_quartz' if d > 4.5 else VR); o.por(C + u, Y + v, 24, FROG if d < 4 else 'smooth_quartz')
    for k in range(12): t = k * math.pi / 6; o.por(C + round(math.sin(t) * 7.2), Y + round(math.cos(t) * 7.2), 25, FROGA)
    for t, c in ((-math.pi / 3, 5), (math.pi / 6, 8)):
        for i in range(c * 2 + 1): o.por(C + round(math.sin(t) * i / 2), Y + round(math.cos(t) * i / 2), 26, 'polished_blackstone')
    o.por(C, Y, 26, LATAO)
    for u in range(-1, 2):                                                       # o relógio se prende à parede
        for v in range(-1, 2): o.por(C + u, Y + v, 23, FERRO)
    for u, h_ in ((-14, 2), (-10, 5), (-6, 9), (6, 9), (10, 5), (14, 2)):       # lancetas cegas da empena
        arcada(o, 'south', C + u, 24, 63, 1, 63 + h_, k=1, vidro=VR, fundo=FROG) if abs(u) < 14 else None
def grande_torre(o):
    """Torre do Coração: da cumeeira aos 118, câmara aberta com as rodas e, no alto, o cristal do império entre os anéis."""
    x0, x1, z0, z1 = 111, 145, -32, 2; cz = -15; y1 = 97
    o.caixa(x0, 60, z0, x1, 60, z1, PERGP); o.contorno(x0, z0, x1, z1, 61, y1, PEDRA); o.contorno(x0 + 1, z0 + 1, x1 - 1, z1 - 1, 61, y1, PEDRA); o.ar(x0 + 2, 61, z0 + 2, x1 - 2, y1 - 1, z1 - 2)
    for y in (62, 90): o.contorno(x0, z0, x1, z1, y, y, COBRE); o.contorno(x0, z0, x1, z1, y + 1, y + 1, OCRE)
    for f, a, fx in (('south', C, z1), ('north', C, z0), ('west', cz, x0), ('east', cz, x1)):
        for k in (-9, 0, 9): arcada(o, f, a + k, fx, 66, 2, 82 if k else 84, vidro=VR, prof=2, travessa=8); 
        dx, dz = DIR[f]
        for k in (-14, -13, -5, -4, 4, 5, 13, 14):
            for y in range(61, 95):
                q = (a + k, y, fx + dz) if dz else (fx + dx, y, a + k); o.por(*q, ACO if y % 9 else LATAO)
    for y in range(61, y1): cheia(o, C, cz, 4, y, y, lambda a, b, c: FERRO if math.hypot(a - C, c - cz) > 3.2 and b % 6 == 0 else VR if math.hypot(a - C, c - cz) > 3.2 else FROG)
    for y, R, g in ((68, 11, 0), (76, 13, .2), (84, 11, .4)): engrenagem(o, C, y, cz, R, 'y', aro=COBRE, esp=2.2, giro=g)
    o.caixa(x0, y1, z0, x1, y1, z1, PERGP); o.anel_esc(x0 - 2, z0 - 2, x1 + 2, z1 + 2, y1, ePERGP, 'top'); o.contorno(x0 - 1, z0 - 1, x1 + 1, z1 + 1, y1, y1, OCRE); o.anel_esc(x0 - 1, z0 - 1, x1 + 1, z1 + 1, y1 - 1, ePERGP, 'top')
    for f, a, b, fx in (('south', x0 - 2, x1 + 2, z1 + 1), ('north', x0 - 2, x1 + 2, z0 - 1), ('east', z0 - 2, z1 + 2, x1 + 1), ('west', z0 - 2, z1 + 2, x0 - 1)): ameias(o, f, a, b, fx, y1)
    for x in (x0, x1):                                                           # torreões das quinas
        for z in (z0, z1): torre(o, x, z, 4, 102, 16, y0=58, vaos=10, topo=5)
    # câmara aberta
    for x, z in disco(C, cz, 13):
        an = math.hypot(x - C, z - cz) > 11.6; t = math.atan2(z - cz, x - C); pil = abs(math.sin(t * 4)) * 13 < 1.9
        for y in range(98, 117): o.por(x, y, z, (ACO if y % 6 else LATAO) if an and pil and y < 113 else (OCRE if y in (98, 113) else PERGP if y > 113 or y == 99 else AR) if an else AR)
        o.por(x, 116, z, PERGP); o.por(x, 97, z, RUNAM if math.hypot(x - C, z - cz) < 8 else PERGP)
    for y in range(98, 116): cheia(o, C, cz, 3, y, y, lambda a, b, c: FROG if math.hypot(a - C, c - cz) < 1.5 else VR if (a + b + c) % 4 else 'amethyst_block')
    engrenagem(o, C, 103, cz, 9, 'y', aro=COBRE, esp=2); engrenagem(o, C, 109, cz, 8, 'y', aro='waxed_oxidized_cut_copper', esp=2, giro=.3)
    beiral(o, C, cz, 15, 116, ePERGP); beiral(o, C, cz, 14, 115, eCOBRE); cheia(o, C, cz, 14, 116, 116, PERGP); faixa(o, C, cz, 14, 117, FUNDA)
    for x, z in anel(C, cz, 14):
        if int((math.atan2(z - cz, x - C) + math.pi) * 7) % 2: o.por(x, 118, z, FUNDA); o.por(x, 119, z, laje(OCRE))
    # coroa: oito garras curvas, anéis e o cristal
    cheia(o, C, cz, 9, 117, 117, FERRO); cheia(o, C, cz, 7, 118, 118, RUNA); faixa(o, C, cz, 9, 117, LATAO); cheia(o, C, cz, 4, 119, 119, LATAO)
    for k in range(8):
        t = k * math.pi / 4 + math.pi / 8
        for i in range(60):
            s = i / 59; rr = 9 + 5 * math.sin(s * math.pi * .75) - 5 * s; x, z, y = C + rr * math.cos(t), cz + rr * math.sin(t), 117 + s * 19
            for a, b in ((0, 0), (1, 0), (0, 1)): o.por(round(x) + a * (1 if x < C else -1), round(y), round(z) + b * (1 if z < cz else -1), ACOP if int(y) % 5 else LATAO)
    cristal(o, C, cz, 120, 30, 5.2)
    cel = []
    for a in range(-14, 15):
        for b in range(-14, 15):
            d = math.hypot(a, b)
            if 11.6 <= d < 13.2: cel += [(C + a, 134 + b, cz, COBRE if (a + b) % 5 else LATAO), (C, 134 + b, cz + a, COBRE if (a + b) % 5 else LATAO)]
            if 12.2 <= d < 13.9: cel.append((C + a, 134, cz + b, OCRE if (a - b) % 6 else FROGA))
    for x, y, z, b in cel: 
        if y > 117 and o.livre(x, y, z): o.por(x, y, z, b)
    for f, (a, b) in DIR.items():
        for k in range(5, 13): o.por(C + a * k, 134, cz + b * k, LATAO if k % 3 else COBRE)
def salao_do_trono(o):
    """Eixo de mana, lustres-engrenagem, estrado de cinco degraus, trono sob a grande roda e o vitral do norte."""
    for x in range(100, 157):
        for z in range(-40, 23):
            k = abs(x - C)
            if o.ler(x, F, z) != AR: continue
            o.por(x, B, z, (MARMR if k == 0 else MAGO) if k <= 2 else RUNAM if k == 3 else (FROGA if z % 4 == 0 else OCRE) if k == 4 else (FROG if z % 4 == 0 else 'polished_deepslate') if k == 9 else VR if k == 15 else ('polished_deepslate' if (x // 2 + z // 2) % 2 else PERGP) if k < 15 else PERGP if (x + z) % 2 else 'create:polished_cut_andesite')
            if k == 15: o.por(x, B - 1, z, FROG)
            if k <= 2 and -18 < z < 20: o.por(x, F, z, 'purple_carpet' if k < 2 else 'yellow_carpet')
    for z in (-26, -10, 6):                                                      # lustres
        R = 6; engrenagem(o, C, 40, z, R, 'y', aro=LATAO, raio=FERRO, cubo=FROG, dentes=12, esp=1.4)
        for k in range(8): t = k * math.pi / 4; o.por(C + round(math.cos(t) * R), 39, z + round(math.sin(t) * R), FROGA if k % 2 else FROG)
        for y in range(41, 56): o.por(C, y, z, corrente()) if o.livre(C, y, z) else None
        cristal(o, C, z, 35, 4, 1.2); o.por(C, 39, z, LATAO)
    for s in (-1, 1): estandarte(o, 'north', C + s * 11, 19, 38, 20, 2); o.por(C + s * 11, 40, 19, FROGA)
    # estrado
    for i in range(5):
        r, zf = 11 - i, -19 - i * 2
        for x in range(C - r, C + r + 1):
            for z in range(-40, zf + 1):
                y = F + i; o.por(x, y, z, (esc(ePERGP, 'north') if z == zf else esc(ePERGP, 'east') if x == C - r else esc(ePERGP, 'west') if x == C + r else RUNAM if abs(x - C) < 4 else PERGP))
        for x in (C - r + 1, C + r - 1):
            if i % 2 == 0: o.por(x, F + i, zf - 1, FROG)
        for x in (C - 5, C - 2, C + 2, C + 5): o.por(x, F + i, zf - 1, FROGA) if abs(x - C) < r else None
    t = F + 5                                                                    # pés no alto do estrado
    for u in range(-4, 5):                                                       # espaldar
        for y in range(t, t + 15 - abs(u) * 2 + (3 if abs(u) == 4 else 0)): o.caixa(C + u, y, -34, C + u, y, -33, 'polished_deepslate' if abs(u) == 4 else OCRE if abs(u) == 3 else VR if y > t + 1 else LATAO)
        if abs(u) < 3: o.caixa(C + u, t + 2, -35, C + u, t + 9, -35, FROG)
    for s in (-1, 1):
        o.caixa(C + s * 2, t, -32, C + s * 2, t + 1, -31, 'polished_deepslate'); o.por(C + s * 2, t + 2, -31, LANT); o.por(C + s * 2, t + 2, -32, FROGA); [o.por(C + s * 4, y, -33, FROG) for y in (t + 1, t + 4, t + 7)]
    o.caixa(C - 1, t, -32, C + 1, t, -32, esc(OCRE, 'north')); 
    engrenagem(o, C, t + 11, -36, 9, 'z', aro=COBRE, raio=LATAO, cubo=FROG, dentes=20, esp=2); cel = engrenagem(o, C, t + 11, -37, 6, 'z', aro=OCRE, raio=ACO, cubo=LATAO, dentes=14, esp=1.5)
    for y in range(F, t + 3): o.caixa(C - 1, y, -37, C + 1, y, -36, FERRO)
    for s in (-1, 1): reator(o, C + s * 11, -34, F - 1, 15, 2.6, 4)
    for u, w, b in ((0, 5, 38), (-10, 2, 34), (10, 2, 34)): arcada(o, 'north', C + u, -42, F + 6, w, b, k=4 if w > 2 else 2, vidro=VR if not w % 2 else VM, prof=2, mainel=2 if w > 2 else 0, travessa=7)
    for z in range(-34, 20, 8):                                                  # arandelas da galeria e luz no chão das naves
        for s in (-1, 1):
            for y in (24, 41): o.por(C + s * 16, y, z, FROGA); o.por(C + s * 16, y - 1, z, esc(OCRE, 'west' if s < 0 else 'east', 'top')) if o.livre(C + s * 16, y - 1, z) else None
            o.por(C + s * 23, B, z, FROGA if s < 0 else FROG)
    for z in range(22, 27):                                                      # o eixo de mana passa por baixo do portal
        for x in range(C - 4, C + 5): k = abs(x - C); o.por(x, B, z, VR if k == 0 else RUNAM if k <= 2 else MAGO if k == 3 else OCRE); o.por(x, B - 1, z, FROG) if k == 0 else None
    # naves laterais: oeste engenharia, leste arcana
    for z in (-34, -26, -10, -2, 6, 14):
        maquina(o, 100, F, z - 2, 2, 5, 5, z); bobina(o, 102, z + 3, F, 4, 0) if z not in (14, -10) else None
        estante(o, 156, z - 2, 155, z + 2, F, 6)
        if z != 14: o.por(154, F, z + 3, FONTEP); o.por(154, F + 1, z + 3, 'amethyst_cluster[facing=up,waterlogged=false]')
        for x in (105, 151):
            for y in range(20, 25): o.por(x, y, z, corrente())
            o.por(x, 19, z, LATAO); [o.por(x + a, 19, z + b, FROG if x > C else FROGA) for a, b in DIR.values()]
    for y in range(F, 26): o.por(109, y, 17, PEDRA); o.por(108, y, 17, 'create:brass_ladder[facing=west,waterlogged=false]')
def salas_das_alas(o):
    """Oeste: casa das máquinas. Leste: o grande reator de cristal."""
    for x0, x1 in ((48, 95), (161, 208)):
        for x in range(x0, x1 + 1):
            for z in range(-38, -7): o.por(x, B, z, (FERRO if (x % 8 == 0 or z % 8 == 0) else 'immersiveengineering:concrete_tile') if x < C else (RUNA if (x % 8 == 0 or z % 8 == 0) else MAGOG))
        for x in range(x0 + 4, x1, 8):
            o.caixa(x, 42, -38, x, 43, -8, viga('z') if x < C else 'stripped_dark_oak_log[axis=z]')
            for z in (-32, -23, -14): o.por(x, 41, z, FROGA if x < C else FROG); [o.por(x, k, z, corrente()) for k in range(31, 41)] if z == -23 and x in (x0 + 12, x0 + 36) else None
            for z in (-37, -30, -20, -9): o.por(x, B, z, FROGA if x < C else FROG)
            for z, f in ((-38, 'north'), (-8, 'south')):
                for y in (13, 20): o.por(x, y, z, FROGA if x < C else FROG); o.por(x, y - 1, z, esc(OCRE, f, 'top')); o.por(x, y + 1, z, esc(OCRE, f))
    # oeste
    for x, y, R, g, a in ((60, 26, 11, 0, COBRE), (77, 22, 8, .3, OCRE), (87, 31, 6, .1, 'waxed_oxidized_cut_copper')):
        for z in (-29, -28): engrenagem(o, x, y, z, R, 'z', aro=a, esp=2.4, giro=g)
        o.caixa(x, y, -37, x, y, -24, FERRO); cheia_z(o, x, y, -27, 2, LATAO); o.por(x, y, -23, FROGA)
        for q in (-36, -25): o.caixa(x, F, q, x, y - 1, q, ACO); o.caixa(x - 1, F, q, x + 1, F + 1, q, BASE)
    for x in (56, 64, 72, 80): pistao(o, x, -15, B, 9, 8 + (x // 8) % 2 * 4, 2)
    o.caixa(54, 33, -15, 82, 33, -15, viga('x'))
    maquina(o, 89, F, -36, 6, 7, 5, 4); maquina(o, 49, F, -37, 3, 9, 6, 7); cano(o, [(91, 18, -31), (91, 18, -27), (91, 36, -27), (70, 36, -27)])
    # leste
    x = 184; z = -23
    for u, v in disco(x, z, 9): o.por(u, B, v, RUNAM if math.hypot(u - x, v - z) > 7 else VR if (u + v) % 3 == 0 else 'ars_nouveau:smooth_gilded_sourcestone_alternating'); o.por(u, B - 1, v, FROG)
    reator(o, x, z, B, 25, 4.6, 8)
    for y, R in ((19, 10), (29, 11)):
        cel = [(u, y, v) for u, v in disco(x, z, R) if math.hypot(u - x, v - z) > R - 1.2]
        for c in cel: o.por(*c, COBRE if (c[0] + c[2]) % 5 else FROGA) if o.livre(*c) else None
        o.marcar_voo(*cel)
        for a, b in ((R, 0), (-R, 0), (0, R), (0, -R)): [o.por(x + a, yy, z + b, corrente()) for yy in range(y + 1, 44) if o.livre(x + a, yy, z + b)]
    for s in (-1, 1):
        for q in (-1, 1): cx, cz = x + s * 17, z + q * 10; bobina(o, cx, cz, F, 10, 2)
        estante(o, x + s * 22, -36, x + s * 22, -30, F, 6)
def cheia_z(o, cx, cy, cz, r, b):
    for a, c in disco(0, 0, r): o.por(cx + a, cy + c, cz, b)
def patio_de_honra(h):
    """Entre a escadaria e o portal: reatores nos cantos, postes, e as máquinas à mostra ao pé das alas."""
    reator(h, 94, 38, B, 14, 3.2, 5)
    for z in (28, 34, 40, 46):
        x = 112
        for y in range(F, F + 4): h.por(x, y, z, 'polished_deepslate' if y == F else 'ars_additions:sourcestone_wall')
        h.por(x, F + 4, z, FROG); h.por(x, F + 5, z, laje(OCRE))
    for z in range(27, 48):
        for x in range(C - 4, C + 1): k = C - x; h.por(x, B, z, VR if k == 0 else RUNAM if k <= 2 else MAGO if k == 3 else OCRE); h.por(x, B - 1, z, FROG) if k == 0 else None
    for z in (18, 24, 30): h.por(88, B, z, FROGA)
    for x in (92, 97, 102, 107): h.por(x, B, 31, FROGA)
    for x in range(90, 124, 8): h.por(x, B, 46, FROGA)
    for x in (34, 40): h.por(x, B, 2, FROGA)
    for x in range(52, 94, 8): h.por(x, B, 6, FROGA)
    for x in (55, 71): pistao(h, x, 3, B, 13, 9, 3)                               # máquinas junto às alas
    for x in (63, 82): bobina(h, x, 3, F, 15, 2)
def cidadela(m):
    h = Obra(); plataforma(h); alas(h); corpo(h); patio_de_honra(h)
    torre(h, 98, -42, 7, 82, 24, y0=F)                                           # quinas do norte do palácio
    torre(h, 46, -6, 5, 54, 18, y0=F); torre(h, 46, -40, 5, 54, 18, y0=F)        # pontas das alas
    torre(h, 30, 12, 8, 38, 24); torre(h, 30, -54, 8, 38, 24); torre(h, 84, 15, 6, 34, 20)   # muralha
    torre(h, 78, -56, 5, 30, 15); torre(h, 28, -21, 5, 30, 15); 
    torre_quadrada(h, 95, 10, 108, 25, F, 84, 26)                                # torres da fachada
    estandarte(h, 'south', 102, 27, 44, 26, 3)
    engrenagem(h, 102, 69, 26, 5, 'z', aro=COBRE, raio=LATAO, cubo=FROG, dentes=12, esp=1.6)
    for x in (63, 79): estandarte(h, 'south', x, -2, 36, 20, 1)
    espelhar(h, m); frontao(m); grande_torre(m); salao_do_trono(m); salas_das_alas(m); escadaria(m)
    m.npc['rei'] = (C, F + 5, -29); m.npc['engenheiro'] = (C - 20, F, -10); m.npc['mago_da_corte'] = (C + 20, F, -10); m.npc['capitao'] = (C + 7, F, 32)
    guardas(m)
def guardas(m):
    """Postos: escadaria, pátio, portal, trono e os quatro portões. O número é a direção do olhar."""
    postos = [(s * 21, 1, 73, 0) for s in (-1, 1)] + [(s * 21, 6, 60, 0) for s in (-1, 1)] + [(s * 21, F, 46, 0) for s in (-1, 1)] + [(s * 12, F, 30, 0) for s in (-1, 1)] \
        + [(s * 6, F, 28, 0) for s in (-1, 1)] + [(s * 5, F, 10, -s * 90) for s in (-1, 1)] + [(s * 5, F, -10, -s * 90) for s in (-1, 1)] + [(s * 6, F, -17, 0) for s in (-1, 1)]
    n = 0
    def por(x, y, z, yaw):
        nonlocal n
        n += 1; k = 'guarda_imperial#%02d' % n; m.npc[k] = (x, y, z); m.yaw[k] = yaw % 360
    for u, y, z, yaw in postos: por(C + u, y, z, 90 if yaw == -90 else 270 if yaw == 90 else yaw)
    for s in (-1, 1): por(C + s * 3, 1, 252, 0); por(C + s * 3, 1, -76, 180); por(252, 1, C + s * 3, 270); por(4, 1, C + s * 3, 90)  # na passagem, não nas casas ao lado

# ---------- esplanada ----------
def esplanada(m):
    for x in range(87, 170):
        for z in range(15, 92):
            if m.ler(x, 1, z) == AR and (z > 47) and m.ler(x, 0, z).startswith('minecraft:grass'):
                k = abs(x - C); m.por(x, 0, z, (VR if k == 0 else RUNAM if k <= 2 else MAGO) if k <= 3 else OCRE if k in (4, 23) else ('create:small_limestone_bricks' if (x + z) % 9 else 'polished_deepslate') if k < 23 else 'grass_block[snowy=false]')
                if k == 0: m.por(x, -1, z, FROG)
    for s in (-1, 1):
        X = C + s * 33                                                          # colossos nos pedestais
        m.caixa(X - 8, 0, 56, X + 8, 6, 70, BASE); m.contorno(X - 8, 56, X + 8, 70, 3, 5, PEDRA); m.caixa(X - 8, 6, 56, X + 8, 6, 70, PERGP); m.contorno(X - 8, 56, X + 8, 70, 6, 6, OCRE); m.anel_esc(X - 9, 55, X + 9, 71, 6, ePERGP, 'top'); m.anel_esc(X - 9, 55, X + 9, 71, 1, 'polished_deepslate')
        for u in range(-3, 4): m.por(X + u, 4, 70, VR if abs(u) < 3 else OCRE); m.por(X + u, 4, 69, FROG)
        colosso(m, X, 61, 7)
        for z in (75, 86): obelisco(m, C + s * 27, z, 20)
        x0 = C + s * 14                                                         # espelhos d'água
        for x in range(x0 - 4, x0 + 5):
            for z in range(74, 89):
                if abs(x - x0) == 4 or z in (74, 88): m.por(x, 0, z, PERGP); m.por(x, 1, z, laje(OCRE)); m.por(x, -1, z, 'polished_deepslate'); m.por(x, -2, z, 'polished_deepslate')
                else: m.por(x, 0, z, 'water[level=0]'); m.por(x, -1, z, 'sea_lantern' if (x + z) % 5 == 0 else 'prismarine_bricks')
        for z in (77, 81, 85): m.por(x0, 0, z, RUNA); m.por(x0, -1, z, FROG); cristal(m, x0, z, 1, 4, 1.1)
        for a, b, t in ((37, 76, 'purple'), (37, 86, 'cherry')): arvore(m, C + s * a, b, t, 6, 3)
        for z in range(72, 91):
            for k in range(31, 41):
                if m.ler(C + s * k, 0, z).startswith('minecraft:grass') and m.livre(C + s * k, 1, z) and ruido(C + s * k, 5, z, 3) < .4: m.por(C + s * k, 1, z, mistura(FLORES, C + s * k, 6, z, 4))

# ---------- praça ----------
def monumentos_da_praca(m):
    """Astrolábio Imperial sobre o centro, obeliscos nas diagonais, rodas na saída do castelo e a estátua de Nero ao sul."""
    for a, b in ((1, 1), (1, -1), (-1, 1), (-1, -1)):                            # quatro arcos que se encontram no alto
        m.caixa(C + a * 11 - 1, 1, C + b * 11 - 1, C + a * 11 + 1, 2, C + b * 11 + 1, BASE); m.anel_esc(C + a * 11 - 2, C + b * 11 - 2, C + a * 11 + 2, C + b * 11 + 2, 1, OCRE)
        for i in range(80):
            t = i / 79; k = 11 * math.cos(t * math.pi / 2 * .72) ; y = 2 + 24 * math.sin(t * math.pi / 2 * .95); x, z, yy = C + round(a * k), C + round(b * k), round(y)
            for p, q in ((0, 0), (a, 0), (0, b)): m.por(x + p, yy, z + q, (ACOP if yy % 6 else LATAO) if (p, q) == (0, 0) else ACO)
        obelisco(m, C + a * 18, C + b * 20, 24)
    # coroa aberta: o céu sobre o centro fica livre, senão quem renasce iria parar em cima dela
    engrenagem(m, C, 26, C, 9, 'y', aro=COBRE, raio=AR, cubo=AR, dentes=18, esp=2.2)
    for x, z in disco(C, C, 9):
        d = math.hypot(x - C, z - C)
        if 7.2 < d < 8.3: m.por(x, 27, z, OCRE if (x + z) % 4 else FROGA)
        if 4.2 < d < 5.4: m.por(x, 34, z, LATAO if (x - z) % 3 else FROG); m.por(x, 35, z, laje(OCRE))
    for a, b in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        cristal(m, C + a * 5, C + b * 5, 27, 11, 2.2)
        for i in range(8): m.por(C + a * (6 - i // 3), 27 + i, C + b * (6 - i // 3), ACOP if i % 3 else LATAO)
    for s in (-1, 1):                                                            # máquinas de saída: rodas nos cantos e bobinas junto ao eixo
        x, z = C + s * 26, C - 24; cheia(m, x, z, 4, 1, 1, BASE); faixa(m, x, z, 4, 1, 'polished_deepslate'); m.caixa(x - 3, 2, z - 1, x + 3, 2, z + 1, PERGP); m.contorno(x - 3, z - 1, x + 3, z + 1, 2, 2, OCRE)
        engrenagem(m, x, 9, z, 5, 'z', aro=COBRE, raio=LATAO, cubo=FROG, dentes=12, esp=1.4); engrenagem(m, x + s * 2, 6, z - 1, 2, 'z', aro=OCRE, raio=FERRO, dentes=8, esp=1.1); m.caixa(x, 3, z, x, 4, z, FERRO)
        x, z = C + s * 14, C - 31; cheia(m, x, z, 2, 1, 1, BASE); faixa(m, x, z, 2, 1, OCRE); bobina(m, x, z, 2, 9, 1)
    estatua(m, C, C + 24)
def estatua(o, x, z):
    """Nero de pé, coroa e capa, a mão na bengala de cristal; de frente para o portão sul."""
    for i, (r, b) in enumerate(((6, BASE), (5, BASE), (4, PERGP), (4, PERGP), (4, OCRE))):
        o.caixa(x - r, 1 + i, z - r, x + r, 1 + i, z + r, b)
    o.anel_esc(x - 6, z - 6, x + 6, z + 6, 1, 'polished_deepslate'); o.anel_esc(x - 5, z - 5, x + 5, z + 5, 2, 'polished_deepslate'); o.anel_esc(x - 5, z - 5, x + 5, z + 5, 5, ePERGP, 'top')
    for f, (a, b) in DIR.items(): o.por(x + a * 4, 4, z + b * 4, FROG); o.por(x + a * 4, 3, z + b * 4, RUNA)
    y = 6; T, S, O = MARM, ACO, OCRE
    for s in (-1, 1): o.caixa(x + s * 2 - (s < 0), y, z - 1, x + s * 2 + (s > 0), y, z + 2, ACOP); o.caixa(x + s * 2 - (s < 0), y + 1, z - 1, x + s * 2 + (s > 0), y + 6, z + 1, T); o.caixa(x + s * 2 - (s < 0), y + 4, z + 1, x + s * 2 + (s > 0), y + 4, z + 1, O)
    o.caixa(x - 3, y + 7, z - 1, x + 3, y + 14, z + 1, T); o.caixa(x - 3, y + 7, z - 1, x + 3, y + 7, z + 1, O); o.caixa(x, y + 8, z + 1, x, y + 13, z + 1, O); o.por(x, y + 12, z + 2, 'amethyst_block')
    for s in (-1, 1): o.caixa(x + s * 4, y + 13, z - 1, x + s * 5, y + 14, z + 1, O); o.caixa(x + s * 4, y + 9, z - 1, x + s * 5, y + 12, z + 1, T)
    o.caixa(x + 4, y + 9, z + 1, x + 5, y + 10, z + 3, T); o.caixa(x + 5, y, z + 4, x + 5, y + 12, z + 4, ACOP); o.por(x + 5, y + 10, z + 4, LATAO); cristal(o, x + 5, z + 4, y + 13, 5, 1.3)
    o.caixa(x - 5, y + 8, z - 1, x - 4, y + 8, z + 1, PERGP)
    o.caixa(x - 1, y + 15, z, x + 1, y + 15, z, PERGP); o.caixa(x - 2, y + 16, z - 2, x + 2, y + 19, z + 1, PERGP); o.caixa(x - 2, y + 18, z - 2, x + 2, y + 19, z - 1, ACOP); o.por(x - 1, y + 18, z + 1, FROG); o.por(x + 1, y + 18, z + 1, FROG)
    o.contorno(x - 2, z - 2, x + 2, z + 1, y + 20, y + 20, O)
    for a in (-2, 0, 2): o.por(x + a, y + 21, z + 1, O); o.por(x + a, y + 21, z - 2, O)
    o.por(x, y + 22, z + 1, 'amethyst_block')
    for u in range(-4, 5):                                                       # capa
        for k in range(15): o.por(x + u, y + 14 - k, z - 2 - (k > 6) - (k > 11), 'purple_wool' if abs(u) < 4 and k < 14 else 'yellow_wool')
