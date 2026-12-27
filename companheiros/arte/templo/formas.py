"""Formas do templo: ruído, grade de blocos, telhados curvos, portais, lanternas, árvores, nuvens, pontes e o lobo de pedra.
Convenção: x cresce para leste, z para sul, y para cima. A grade guarda o estado completo de cada bloco."""
import math
from comum import partir, cubo_cheio, nome_curto

AR = 'minecraft:air'
def M(b): return b if ':' in b else 'minecraft:' + b

# ---------- ruído ----------
def _h(x, y, z, sal=0):
    h = (x * 374761393 + y * 668265263 + z * 2147483647 + sal * 1274126177) & 0xffffffff
    h = ((h ^ h >> 13) * 1274126177) & 0xffffffff
    return ((h ^ h >> 16) & 0xffff) / 65535
def acaso(x, y, z, sal=0): return _h(int(x), int(y), int(z), sal)
def _s(t): return t * t * (3 - 2 * t)
def suave3(x, y, z, sal=0):
    """Ruído contínuo de 0 a 1."""
    a, b, c = math.floor(x), math.floor(y), math.floor(z); u, v, w = _s(x - a), _s(y - b), _s(z - c); r = 0
    for i in (0, 1):
        for j in (0, 1):
            for k in (0, 1): r += _h(a + i, b + j, c + k, sal) * (u if i else 1 - u) * (v if j else 1 - v) * (w if k else 1 - w)
    return r
def fbm(x, y, z, sal=0, n=3):
    r = t = 0; p = 1
    for i in range(n): r += p * suave3(x, y, z, sal + i); t += p; p *= .5; x *= 2.03; y *= 2.03; z *= 2.03
    return r / t
def escolhe(lista, x, y, z, sal=0):
    r = acaso(x, y, z, sal) * sum(p for _, p in lista)
    for b, p in lista:
        r -= p
        if r < 0: return b
    return lista[-1][0]

# ---------- estados ----------
def esc(mat, facing, half='bottom'): return '%s_stairs[facing=%s,half=%s,shape=straight,waterlogged=false]' % (M(mat), facing, half)
def laje(mat, tipo='bottom'): return '%s_slab[type=%s,waterlogged=false]' % (M(mat), tipo)
def folha(t): return M(t) + '_leaves[distance=7,persistent=true,waterlogged=false]' if not t.startswith('aether:') else t + '_leaves[distance=7,persistent=true,waterlogged=false]'
def madeira(t): return M(t) + '_wood[axis=y]'
LANT, LANT_P = 'minecraft:lantern[hanging=false,waterlogged=false]', 'minecraft:lantern[hanging=true,waterlogged=false]'
CORR = 'minecraft:chain[axis=y,waterlogged=false]'

# ---------- paleta ----------
VERM = 'dyenamics:persimmon_concrete'                                                     # vermelhão dos portais
eVERM = 'dyenamicsandfriends:regions_unexplored_persimmon_painted'                        # escada, laje e tábua no mesmo tom
OURO, OUROL, OUROV = 'minecraft:honeycomb_block', 'minecraft:yellow_concrete', 'minecraft:ochre_froglight[axis=y]'   # dourado sem valor de troca
BRASA, LARANJA = 'minecraft:shroomlight', 'minecraft:orange_concrete'
NEGRO, eNEGRO = 'minecraft:polished_blackstone', 'minecraft:polished_blackstone'
ARDO, eARDO = 'minecraft:deepslate_tiles', 'minecraft:deepslate_tile'
TELHA, eTELHA = 'minecraft:dark_prismarine', 'minecraft:dark_prismarine'
BRANCO, eBRANCO, TIJ, PILAR, LISO = 'minecraft:smooth_quartz', 'minecraft:smooth_quartz', 'minecraft:quartz_bricks', 'minecraft:quartz_pillar[axis=y]', 'minecraft:white_concrete'
PEDRA, PEDRAT, PEDRAM, ePEDRAT = 'aether:holystone', 'aether:holystone_bricks', 'aether:mossy_holystone', 'aether:holystone_brick'
GRAMA, TERRA = 'aether:aether_grass_block[snowy=false]', 'aether:aether_dirt'
AGUA = 'minecraft:water[level=0]'

DIR = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
OPP = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}

class Grade(dict):
    """Blocos por posição. por() não passa por cima do que já existe quando sobre=False."""
    def por(g, x, y, z, b, sobre=True):
        c = (int(x), int(y), int(z))
        if sobre or c not in g:
            if b is None: g.pop(c, None)
            else: g[c] = M(b)
    def caixa(g, x0, y0, z0, x1, y1, z1, b, sobre=True):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): g.por(x, y, z, b(x, y, z) if callable(b) else b, sobre)

# ---------- telhado por campo de altura ----------
def telhado(g, alt, mat, cheio, beira=None, sobre=True, degrau=True):
    """alt: {(x, z): altura do topo em meios blocos}. Fecha o vão até o vizinho mais baixo; meia altura vira laje e degrau de um bloco vira escada."""
    for (x, z), t in alt.items():
        viz = {d: alt.get((x + a, z + b)) for d, (a, b) in DIR.items()}
        baixo = min([v for v in viz.values() if v is not None] + [t]); borda = any(v is None for v in viz.values())
        m, c = (beira if borda and beira else (mat, cheio)); fundo = min(baixo, t - 1) // 2
        if t % 2: g.por(x, t // 2, z, laje(m), sobre); topo = t // 2 - 1
        else:
            sobe = [d for d in ('north', 'south', 'east', 'west') if viz[d] is not None and viz[d] >= t + 2]; topo = t // 2 - 2
            if sobe and degrau: g.por(x, t // 2 - 1, z, esc(m, sobe[0]), sobre)
            elif borda or fundo >= t // 2 - 1: g.por(x, t // 2 - 1, z, laje(m, 'top') if borda else c, sobre)
            else: g.por(x, t // 2 - 1, z, c, sobre)
        for y in range(fundo, topo + 1): g.por(x, y, z, c, sobre)
def quatro_aguas(x0, z0, x1, z1, y, alto, curva=1.55, ponta=1.6, cume=None):
    """Telhado de quatro águas com beiral que sobe nos cantos. cume = 'x' ou 'z' deixa a cumeeira correr nesse eixo. Devolve o campo de altura."""
    cx, cz = (x0 + x1) / 2, (z0 + z1) / 2; hx, hz = (x1 - x0) / 2, (z1 - z0) / 2; n = min(hx, hz); alt = {}
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            dx, dz = hx - abs(x - cx), hz - abs(z - cz); d = min(dx, dz); t = d / n if n else 1
            canto = (abs(x - cx) / hx) ** 3.5 * (abs(z - cz) / hz) ** 3.5 if hx and hz else 0; quina = ponta * canto
            alt[x, z] = round(2 * (y + .5 + alto * t ** curva + quina))
    return alt
def cumeeira(g, alt, eixo, mat=ARDO, remate=OURO):
    """Linha escura no ponto mais alto, com remates dourados que sobem nas pontas."""
    t = max(alt.values()); cs = sorted(c for c, v in alt.items() if v >= t - 1); y = t // 2 + t % 2
    k = 0 if eixo == 'x' else 1; meio = sorted({c[1 - k] for c in cs}); m = meio[len(meio) // 2]; cs = [c for c in cs if c[1 - k] == m]; a, b = min(c[k] for c in cs), max(c[k] for c in cs)
    for q in range(a - 1, b + 2):
        x, z = (q, m) if k == 0 else (m, q); fim = q in (a - 1, b + 1); g.por(x, y - (1 if t % 2 else 0), z, mat); g.por(x, y, z, remate if fim else mat)
        if fim: g.por(x, y + 1, z, laje('dyenamicsandfriends:regions_unexplored_honey_painted'))
    return y

# ---------- portal ----------
def torii(g, cx, y, z, m, alto, esp=1, corda=False, base=0, ouro=True):
    """Portal vermelhão de frente para o sul. m = distância do centro ao pilar; esp = 0 pilar de 1, 1 pilar de 3. base = quanto os pés descem abaixo de y."""
    nuki, topo = y + round(alto * .74), y + alto
    for s in (-1, 1):
        px = cx + s * m
        for a in range(-esp, esp + 1):
            for b in range(-esp, esp + 1):
                q = abs(a) + abs(b)
                for k in range(y - base, topo): g.por(px + a, k, z + b, NEGRO if k < y + 1 + esp else OURO if esp and k == y + 1 + esp and q == 1 else VERM)
        e = esp + 1                                                                      # sapata e anel do pilar
        for a in range(-e, e + 1):
            for b in range(-e, e + 1):
                if max(abs(a), abs(b)) == e and (esp == 0 or abs(a) + abs(b) < 2 * e): g.por(px + a, y, z + b, laje(eNEGRO), False)
        if esp:
            for a in range(-e, e + 1):
                for b in range(-e, e + 1):
                    if max(abs(a), abs(b)) == e and abs(a) + abs(b) < 2 * e: g.por(px + a, topo - 1, z + b, laje(eVERM, 'top'), False)
    alc = m + 2 + 2 * esp; gr = 1 if esp else 0                                          # travessa que passa por dentro dos pilares
    for x in range(cx - alc + 1, cx + alc):
        for k in range(gr + 1): g.por(x, nuki + k, z, VERM)
    for s in (-1, 1):
        if esp: g.por(cx + s * (alc - 1), nuki, z, OURO); g.por(cx + s * (alc - 1), nuki + 1, z, OURO)
    for k in range(nuki + gr + 1, topo):                                                 # placa central
        for a in range(-gr, gr + 1): g.por(cx + a, k, z, OURO if ouro else VERM)
    if esp:
        for k in range(nuki + 3, topo - 1): g.por(cx, k, z + 1, OUROV)
    L = m + 4 + 3 * esp; larg = esp                                                      # viga de cima, curva nas pontas
    for x in range(cx - L, cx + L + 1):
        t = abs(x - cx) / L; sobe = round(2 * (1.1 + esp * .9) * t ** 3.2); h = 2 * topo + sobe; corpo = 2 + 2 * esp
        if t > .97 and esp: corpo -= 1
        for b in range(-larg, larg + 1):
            for q in range(h, h + corpo, 1):
                if q % 2 == 0 and q + 1 < h + corpo: g.por(x, q // 2, z + b, VERM)
                elif q % 2 == 1 and q == h: g.por(x, q // 2, z + b, laje(eVERM, 'top'))
                elif q % 2 == 0: g.por(x, q // 2, z + b, laje(eVERM))
        for b in range(-larg - 1, larg + 2) if esp else (0,):                            # capa escura
            q = h + corpo
            if q % 2: g.por(x, q // 2, z + b, laje(eARDO, 'top') if abs(b) > larg else ARDO)
            else: g.por(x, q // 2, z + b, laje(eARDO))
        if esp and abs(x - cx) == L:
            for b in range(-larg, larg + 1): g.por(x, (h + corpo) // 2, z + b, OURO)
    if corda:                                                                            # corda de palha com tiras brancas
        a0 = m - esp - 1
        for x in range(cx - a0, cx + a0 + 1):
            t = abs(x - cx) / a0; k = nuki - 1 - round(1.4 * (1 - t * t)); g.por(x, k, z, 'minecraft:hay_block[axis=x]')
            if (x - cx) % 4 == 2 or (x - cx) % 4 == -2:
                g.por(x, k - 1, z, 'minecraft:white_stained_glass_pane[east=false,north=false,south=false,waterlogged=false,west=false]')

# ---------- lanternas ----------
def lanterna_pedra(g, x, y, z, grande=False):
    """Lanterna de pedra: pé, casa de luz e chapéu."""
    if not grande:
        g.por(x, y, z, 'minecraft:polished_diorite'); g.por(x, y + 1, z, 'minecraft:diorite_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]'); g.por(x, y + 2, z, OUROV); g.por(x, y + 3, z, laje(eARDO)); return
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            q = abs(a) + abs(b); g.por(x + a, y, z + b, 'minecraft:polished_diorite')
            if q == 0:
                for k in (1, 2): g.por(x, y + k, z, PILAR)
                g.por(x, y + 4, z, BRASA); g.por(x, y + 5, z, ARDO); g.por(x, y + 6, z, laje('dyenamicsandfriends:regions_unexplored_honey_painted'))
            if q: g.por(x + a, y + 3, z + b, laje('minecraft:polished_diorite', 'top')); 
            else: g.por(x, y + 3, z, 'minecraft:polished_diorite')
            if q == 1: g.por(x + a, y + 4, z + b, OUROV); g.por(x + a, y + 5, z + b, esc(eARDO, {(1, 0): 'west', (-1, 0): 'east', (0, 1): 'north', (0, -1): 'south'}[a, b]))
            if q == 2: g.por(x + a, y + 4, z + b, 'minecraft:polished_diorite'); g.por(x + a, y + 5, z + b, laje(eARDO))
def lanterna_poste(g, x, y, z, alto=4, lado=None):
    """Poste vermelhão com lanterna pendurada para o lado."""
    for k in range(alto): g.por(x, y + k, z, VERM if k else NEGRO)
    a, b = DIR[lado or 'south']; g.por(x, y + alto, z, laje(eVERM)); g.por(x + a, y + alto, z + b, laje(eVERM)); g.por(x, y + alto - 1, z, VERM)
    g.por(x + a, y + alto, z + b, eVERM + '_planks'); g.por(x, y + alto, z, eVERM + '_planks'); g.por(x + a, y + alto - 1, z + b, LANT_P)

# ---------- árvores ----------
def linha(p, q):
    n = max(1, math.ceil(max(abs(q[i] - p[i]) for i in range(3)) * 1.3))
    return [tuple(round(p[i] + (q[i] - p[i]) * t / n) for i in range(3)) for t in range(n + 1)]
def copa(g, x, y, z, r, a, fol, sal, piso=None):
    R = math.ceil(r)
    for i in range(-R, R + 1):
        for j in range(-math.ceil(a), math.ceil(a) + 1):
            for k in range(-R, R + 1):
                d = (i / r) ** 2 + (j / (a if j > 0 else a * .7)) ** 2 + (k / r) ** 2
                if d <= 1.05 - .42 * acaso(x + i, y + j, z + k, sal) and (piso is None or y + j >= piso): g.por(x + i, y + j, z + k, fol(x + i, y + j, z + k) if callable(fol) else fol, False)
def arvore(g, x, y, z, alto, sal, lenho='cherry', fol='cherry', larga=1.0, livre=4, inclina=None):
    """Árvore de tronco torto e copa em nuvens. livre = altura sem folha acima do chão."""
    w = madeira(lenho) if not lenho.startswith('aether:') else lenho; L = folha(fol) if isinstance(fol, str) else fol
    ang = 2 * math.pi * acaso(x, 0, z, sal); dx, dz = inclina or (math.cos(ang) * alto * .22, math.sin(ang) * alto * .22)
    p0, p1, p2 = (x, y - 1, z), (x - dx * .4, y + alto * .4, z - dz * .4), (x + dx, y + alto * .8, z + dz)
    tronco = linha(p0, p1) + linha(p1, p2); grossa = alto >= 9
    for c in tronco:
        g.por(*c, w)
        if grossa and c[1] < y + alto * .42: g.por(c[0] + 1, c[1], c[2], w); g.por(c[0], c[1], c[2] + 1, w); g.por(c[0] + 1, c[1], c[2] + 1, w)
    n = 4 if grossa else 3; r = alto * .34 * larga
    copa(g, *map(round, (p2[0], p2[1] + r * .35, p2[2])), r, r * .62, L, sal, y + livre)
    for i in range(n):
        a = ang + 2 * math.pi * i / n + .7; c = (p2[0] + math.cos(a) * alto * .42 * larga, y + alto * (.62 + .14 * acaso(i, sal, x)), p2[2] + math.sin(a) * alto * .42 * larga); m = tuple(p1[j] + (p2[j] - p1[j]) * .45 for j in range(3))
        for q in linha(m, c): g.por(*q, w)
        copa(g, round(c[0]), round(c[1] + r * .3), round(c[2]), r * .82, r * .5, L, sal + i, y + livre)
def nuvem(g, x, y, z, r, sal, b='aether:cold_aercloud', cheia=.85):
    """Nuvem achatada, de várias bolas."""
    for i in range(5):
        a = 2 * math.pi * acaso(i, sal, 1); d = r * .75 * acaso(i, sal, 2); q = r * (.45 + .3 * acaso(i, sal, 3)); cx, cz = x + math.cos(a) * d * 1.5, z + math.sin(a) * d
        for u in range(math.floor(cx - q * 1.4), math.ceil(cx + q * 1.4) + 1):
            for w in range(math.floor(cz - q), math.ceil(cz + q) + 1):
                e = 1 - ((u - cx) / (q * 1.4)) ** 2 - ((w - cz) / q) ** 2
                if e > 0:
                    h = max(1, round(q * cheia * math.sqrt(e)))
                    for k in range(-((h + 1) // 2), h): g.por(u, y + k, w, b, False)

# ---------- lobo de pedra ----------
def lobo(g, x, y, z, lado):
    """Lobo branco sentado, olhando para o sul, com marcas vermelhas e o disco dourado nas costas. lado = -1 ou 1 vira a cauda e as marcas."""
    corpo = {}
    def elip(c, r, b=BRANCO):
        for i in range(math.floor(c[0] - r[0]), math.ceil(c[0] + r[0]) + 1):
            for j in range(math.floor(c[1] - r[1]), math.ceil(c[1] + r[1]) + 1):
                for k in range(math.floor(c[2] - r[2]), math.ceil(c[2] + r[2]) + 1):
                    if sum(((v - c[n]) / r[n]) ** 2 for n, v in enumerate((i, j, k))) <= 1: corpo[i, j, k] = b
    def cx(a, b, m=BRANCO):
        for i in range(a[0], b[0] + 1):
            for j in range(a[1], b[1] + 1):
                for k in range(a[2], b[2] + 1): corpo[i, j, k] = m
    for s in (-1, 1): elip((s * 2.1, 2.2, -2.2), (1.9, 2.7, 3.1)); cx((min(s * 2, s * 3), 0, 0), (max(s * 2, s * 3), 0, 2))
    for t in range(9): elip((0, 2.6 + t * .75, -2.4 + t * .42), (2.6 - t * .03, 2.5, 2.5))
    elip((0, 7.4, 2.0), (2.3, 2.8, 2.0)); elip((0, 10, 1.6), (2.2, 2.2, 2.1))
    for s in (-1, 1): cx((min(s, s * 2), 0, 2), (max(s, s * 2), 5, 3)); cx((min(s, s * 2), 0, 4), (max(s, s * 2), 0, 4))
    cx((-2, 11, 0), (2, 13, 4)); cx((-1, 11, 5), (1, 12, 6)); cx((-1, 14, 1), (1, 14, 3)); cx((0, 11, 7), (0, 11, 7))
    corpo[0, 12, 7] = NEGRO; corpo[0, 12, 6] = BRANCO
    for s in (-1, 1): cx((min(s * 3, s * 2), 10, 0), (max(s * 3, s * 2), 12, 1)); corpo[s * 2, 14, 1] = BRANCO; corpo[s * 2, 15, 1] = VERM; corpo[s * 2, 16, 1] = BRANCO; corpo[s * 2, 15, 0] = BRANCO; corpo[s * 2, 14, 0] = BRANCO; corpo[s, 13, 5] = NEGRO; corpo[s * 2, 13, 5] = None
    for s in (-1, 1): corpo[s * 2, 13, 4] = NEGRO; corpo[s, 13, 5] = None; corpo[s * 2, 12, 4] = VERM; corpo[s * 3, 11, 1] = VERM; corpo[s * 2, 14, 2] = VERM
    for k in (2, 3): corpo[0, 14, k] = VERM
    corpo[0, 13, 4] = VERM
    for i, (j, k) in enumerate(((1, -5), (1, -6), (2, -7), (3, -8), (4, -8), (5, -8), (6, -7), (7, -7))):  # cauda em chama
        r = (1.2, 1.4, 1.6, 1.8, 1.8, 1.6, 1.2, .8)[i]; elip((lado * i * .35, j, k), (r, r, r), BRANCO if i < 5 else VERM if i < 7 else NEGRO)
    sup = [c for c, b in corpo.items() if b == BRANCO and (c[0] + (1 if c[0] >= 0 else -1), c[1], c[2]) not in corpo]
    for c in sup:                                                                         # marcas nos ombros e na coxa
        a, j, k = c
        if abs(a) >= 2 and (5 <= j <= 8 and (j + k) % 3 == 0 and -1 <= k <= 2 or j <= 4 and abs(math.hypot(j - 2.5, k + 2) - 1.8) < .5): corpo[c] = VERM
    for i in range(-6, 7):                                                                # disco
        for j in range(-6, 7):
            r = math.hypot(i, j); a = math.degrees(math.atan2(j, i)) % 45
            if 3.4 <= r < 4.6: corpo.setdefault((i, 9 + j, -4), OURO if (i * 3 + j) % 4 else OUROV)
            elif 4.6 <= r < 6.6 and (a + (r - 4.6) * 14) % 45 < 24: corpo.setdefault((i, 9 + j, -4), BRASA if r < 5.5 else LARANJA)
    for (i, j, k), b in corpo.items():
        if b: g.por(x + i, y + j, z + k, b)

# ---------- ponte ----------
def ponte(g, p, q, larg=1, arco=2):
    """Ponte em arco entre dois pontos no mesmo eixo; p e q = (x, y do piso, z). O piso anda de meio em meio bloco."""
    k = 0 if p[2] == q[2] else 2; n = abs(q[k] - p[k]); s = 1 if q[k] > p[k] else -1; h0, h1 = 2 * (p[1] + 1), 2 * (q[1] + 1); alvo = [h0 + (h1 - h0) * i / n + 2 * arco * math.sin(math.pi * i / n) for i in range(n + 1)]; h = [h0]
    for i in range(1, n + 1): h.append(h[-1] + max(-1, min(1, round(alvo[i] - h[-1]))))
    for i in range(n - 1, -1, -1):                                                       # volta: encaixa no fim sem degrau maior que meio
        lim = h1 + (n - i)
        if h[i] > lim: h[i] = lim
        if h[i] < h1 - (n - i): h[i] = h1 - (n - i)
    for i in range(n + 1):
        t = h[i]; a = p[k] + s * i
        for w in range(-larg - 1, larg + 2):
            c = (a, p[2] + w) if k == 0 else (p[0] + w, a); lado = abs(w) == larg + 1
            m = VERM if lado else None
            if lado:
                y = t // 2 + (0 if t % 2 else -1); g.por(c[0], y, c[1], VERM); g.por(c[0], y - 1, c[1], laje(eVERM, 'top'), False)
                if i % 4 == 0: g.por(c[0], y + 1, c[1], VERM); g.por(c[0], y + 2, c[1], OURO if i in (0, n) or i % 8 else OUROV)
                else: g.por(c[0], y + 1, c[1], 'minecraft:crimson_fence[east=false,north=false,south=false,waterlogged=false,west=false]')
            else:
                if t % 2: g.por(c[0], t // 2, c[1], laje(eVERM)); g.por(c[0], t // 2 - 1, c[1], laje(eARDO, 'top'), False)
                else: g.por(c[0], t // 2 - 1, c[1], eVERM + '_planks')
                for u in (1, 2, 3):
                    v = (c[0], (t + 1) // 2 - 1 + u, c[1])
                    if v in g and 'stairs' not in g[v]: g.pop(v)

# ---------- ligações ----------
def _macico(w, d):
    if w is None: return False
    if cubo_cheio(w) and 'leaves' not in w and 'aercloud' not in w: return True
    n, p = partir(w); return 'stairs' in n and p.get('facing') == d or '_slab' in n and p.get('type') == 'double'
def conectar(g):
    """Liga placas, cercas e muros aos vizinhos e calcula o canto das escadas, como o jogo faria."""
    ordem = ('north', 'east', 'south', 'west'); nome = lambda s: nome_curto(s) if s else ''; PLACA = lambda n: n.endswith('_pane') or n.endswith('_bars')
    for (x, y, z), s in list(g.items()):
        n0 = s.split('[')[0]; n = n0.split(':')[1]
        if not (PLACA(n) or n.endswith('_fence') or n.endswith('_wall')): continue
        lig = {}
        for d in ordem:
            w = g.get((x + DIR[d][0], y, z + DIR[d][1])); k = nome(w)
            if PLACA(n): lig[d] = PLACA(k) or k.endswith('_wall') or _macico(w, OPP[d])
            elif n.endswith('_fence'): lig[d] = k.endswith('_fence') or _macico(w, OPP[d])
            else: lig[d] = k.endswith('_wall') or PLACA(k) or _macico(w, OPP[d])
        if n.endswith('_wall'):
            a = g.get((x, y + 1, z)); alto = a is not None and (_macico(a, 'north') or nome(a).endswith('_wall'))
            reto = lig['north'] and lig['south'] and not lig['east'] and not lig['west'] or lig['east'] and lig['west'] and not lig['north'] and not lig['south']
            up = not reto or a is not None and not _macico(a, 'north'); r = 'tall' if alto else 'low'
            g[x, y, z] = '%s[east=%s,north=%s,south=%s,up=%s,waterlogged=false,west=%s]' % (n0, r if lig['east'] else 'none', r if lig['north'] else 'none', r if lig['south'] else 'none', str(up).lower(), r if lig['west'] else 'none')
        else: g[x, y, z] = '%s[east=%s,north=%s,south=%s,waterlogged=false,west=%s]' % ((n0,) + tuple(str(bool(lig[d])).lower() for d in ordem[1:2] + ordem[:1] + ordem[2:]))
    esq = {'north': 'west', 'west': 'south', 'south': 'east', 'east': 'north'}
    def e(c):
        s = g.get(c)
        if s and '_stairs[' in s: p = partir(s)[1]; return p['facing'], p['half']
    novo = {}
    for (x, y, z), s in g.items():
        t = e((x, y, z)) if '_stairs[' in s else None
        if not t: continue
        f, h = t; forma = 'straight'; ig = lambda d: e((x + DIR[d][0], y, z + DIR[d][1])) == (f, h)
        q = e((x + DIR[f][0], y, z + DIR[f][1]))
        if q and q[1] == h and q[0] not in (f, OPP[f]) and not ig(OPP[q[0]]): forma = 'outer_left' if q[0] == esq[f] else 'outer_right'
        else:
            q = e((x + DIR[OPP[f]][0], y, z + DIR[OPP[f]][1]))
            if q and q[1] == h and q[0] not in (f, OPP[f]) and not ig(q[0]): forma = 'inner_left' if q[0] == esq[f] else 'inner_right'
        novo[x, y, z] = s.replace('shape=straight', 'shape=' + forma)
    g.update(novo)
