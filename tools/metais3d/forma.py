"""Peças em cubos do jogo: a forma, a pintura e uma vista fora do jogo. Usado por armaduras.py.

Pixels do modelo do jogador, dentro de cada membro: x para a esquerda dele, y para baixo, -z para a frente. Medidas de caixa em múltiplos de meio pixel: a textura tem 2 pontos por pixel.
A metade de baixo da textura é só o brilho, nos mesmos lugares: o jogo desenha a peça outra vez com ela, sempre acesa."""
import math, random
import numpy as np
from PIL import Image
D = 2


# ── contas ──
def vezes(a, b): return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def giro(rx, ry, rz):
    """Rz Ry Rx, a ordem do ModelPart; graus."""
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    x = [[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]]; y = [[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]]
    z = [[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]]; return vezes(z, vezes(y, x))


def graus(m):
    y = math.asin(max(-1, min(1, -m[2][0]))); return tuple(round(math.degrees(v), 3) for v in (math.atan2(m[2][1], m[2][2]), y, math.atan2(m[1][0], m[0][0])))


def rampa(*cores):
    """Tons do escuro ao claro, de #rrggbb."""
    return [tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) for c in cores]
def tom(r, t):
    t = max(0, min(len(r) - 1, round(t * 2) / 2)); i = int(t); f = t - i
    return r[i] if not f else tuple(round(r[i][e] + (r[i + 1][e] - r[i][e]) * f) for e in range(3))


class Peca:
    def __init__(s, jogo, nome, membro, vaga, o=(0, 0, 0), g=(0, 0, 0), mov='', i=0, fase=0, mae=None, roda=0):
        if roda: g = graus(vezes(giro(*g), giro(0, roda, 0)))          # antes de tudo, em volta do próprio comprimento: a lasca mostra a quina
        s.nome, s.membro, s.vaga, s.o, s.g, s.mov, s.i, s.fase, s.mae, s.jogo, s.caixas = nome, membro, vaga, o, g, mov, i, fase, mae, jogo, []
    def caixa(s, x0, x1, y0, y1, z0, z1, mat, *det, fim=None, esc=(1, 1), vai=(0, 0)):
        """Uma caixa, pintada com o material e depois com cada detalhe, na ordem.
        fim ('x0', 'y1'...) é a ponta que muda de forma: esc é quanto sobra da largura dela nos outros dois eixos (0 acaba em bico) e vai, para onde ela entorta."""
        w, h, d = x1 - x0, y1 - y0, z1 - z0; uv, luz = s.jogo.pintar(w, h, d, mat, det); s.jogo.n += 1; g = .02 * (s.jogo.n * 5 % 8)       # g: duas chapas nunca ficam no mesmo plano, que é o que faz a imagem tremer
        a, b = [x0 - g, y0 - g, z0 - g], [x1 + g, y1 + g, z1 + g]; cantos = [[(a, b)[k[e]][e] for e in range(3)] for k in ((0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0), (0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1))]
        if fim:
            e = 'xyz'.index(fim[0]); alvo = (a, b)[int(fim[1])][e]
            for c in cantos:
                if c[e] == alvo:
                    for o, k, v in zip([x for x in range(3) if x != e], esc, vai): m = (a[o] + b[o]) / 2; c[o] = m + (c[o] - m) * k + v
        s.caixas.append(dict(uv=uv, t=(w, h, d), cantos=[tuple(c) for c in cantos], luz=luz)); return s
    def espelho(s, nome, membro, mae=None):
        q = Peca(s.jogo, nome, membro, s.vaga, (-s.o[0], s.o[1], s.o[2]), (s.g[0], -s.g[1], -s.g[2]), s.mov, s.i, s.fase, mae)
        q.caixas = [dict(c, cantos=[(-x - .01, y, z) for x, y, z in c['cantos']]) for c in s.caixas]; return q


class Jogo:
    """Todas as peças de um metal, na mesma textura."""
    def __init__(s, nome, lado=256, alto=80, semente=5):
        s.nome, s.L, s.A, s.pecas, s.ac = nome, lado, alto, [], random.Random(semente); s.tex = np.zeros((alto * D, lado * D, 4), np.uint8); s.luz = np.zeros_like(s.tex); s.prat = [0, 0, 0]; s.cache = {}; s.n = 0
    def peca(s, nome, membro, vaga, **k): p = Peca(s, nome, membro, vaga, **k); s.pecas.append(p); return p
    def espelhar(s, *pecas):
        """O outro lado: braço e perna trocam de membro; no corpo e na cabeça, só de x."""
        novas = {}
        for p in pecas:
            q = p.espelho(p.nome + '_e', p.membro.replace('right', 'left'), novas.get(p.mae)); novas[p] = q; s.pecas.append(q)
    def lugar(s, w, h):
        if s.prat[0] + w > s.L: s.prat = [0, s.prat[1] + s.prat[2], 0]
        u, v = s.prat[0], s.prat[1]; s.prat[0] += w; s.prat[2] = max(s.prat[2], h); assert v + h <= s.A, 'textura cheia: ' + s.nome; return u, v
    def pintar(s, w, h, d, mat, det):
        chave = (w, h, d, mat, det)
        if chave in s.cache: return s.cache[chave]
        u, v = s.lugar(math.ceil(2 * (w + d)), math.ceil(h + d)); aceso = False
        for nome, x, y, l, a in (('topo', u + d, v, w, d), ('base', u + d + w, v, w, d), ('dir', u, v + d, d, h), ('frente', u + d, v + d, w, h), ('esq', u + d + w, v + d, d, h), ('tras', u + 2 * d + w, v + d, w, h)):
            f = Face(s, nome, round(x * D), round(y * D), max(1, round(l * D)), max(1, round(a * D))); mat(f)
            for q in det: q(f)
            aceso |= f.aceso
        s.cache[chave] = ((u, v), aceso); return s.cache[chave]
    def imagem(s): return Image.fromarray(np.concatenate([s.tex, s.luz]))


class Face:
    def __init__(s, jogo, nome, x, y, L, A): s.jogo, s.nome, s.x, s.y, s.L, s.A, s.ac, s.aceso = jogo, nome, x, y, L, A, jogo.ac, False
    def p(s, i, j, cor):
        if 0 <= i < s.L and 0 <= j < s.A: s.jogo.tex[s.y + j, s.x + i] = (*cor, 255); s.jogo.luz[s.y + j, s.x + i] = 0
    def brilha(s, i, j, cor):
        if 0 <= i < s.L and 0 <= j < s.A: s.jogo.tex[s.y + j, s.x + i] = (*cor, 255); s.jogo.luz[s.y + j, s.x + i] = (*cor, 255); s.aceso = True
    def fura(s, i, j):
        if 0 <= i < s.L and 0 <= j < s.A: s.jogo.tex[s.y + j, s.x + i] = 0; s.jogo.luz[s.y + j, s.x + i] = 0


# ── materiais ── cada um pinta a face inteira
LUZ_DA_FACE = dict(topo=4.3, frente=3.3, dir=2.9, esq=2.9, tras=2.9, base=1.4)
def metal(r, base=0, gasto=.10, risco=.0):
    """Chapa: clara em cima, escura embaixo, quina viva, marcas de uso nas bordas."""
    def f(q):
        for j in range(q.A):
            linha = q.ac.uniform(-.2, .2)
            for i in range(q.L):
                t = LUZ_DA_FACE[q.nome] + base - 1.1 * (j / max(1, q.A - 1) - .35) + linha + q.ac.uniform(-.12, .12)
                if q.L > 2 and q.A > 2:
                    if j == 0: t += 1.2
                    elif j == q.A - 1: t -= 1.1
                    if i == 0: t += .5
                    elif i == q.L - 1: t -= .5
                    if min(i, j, q.L - 1 - i, q.A - 1 - j) <= 1 and q.ac.random() < gasto: t += 1.1
                    elif q.ac.random() < risco: t -= .8
                q.p(i, j, tom(r, t))
    return f
def pano(r, prega=5, base=0):
    def f(q):
        for j in range(q.A):
            for i in range(q.L):
                k = (i + (j // 7) % 2) % prega; q.p(i, j, tom(r, LUZ_DA_FACE[q.nome] + base - .3 + (.8 if k == 1 else -.9 if k == prega - 1 else 0) - .9 * j / max(1, q.A) + q.ac.uniform(-.2, .2)))
    return f
def cristal(r, luz):
    """Pedra lapidada: cada face tem um lado claro e um escuro, quina viva e, nas largas, um risco de luz em diagonal."""
    def f(q):
        for j in range(q.A):
            for i in range(q.L):
                v = j / max(1, q.A - 1); lado = i < q.L / 2 - (0 if q.L > 4 else 0)
                if q.nome == 'base': q.p(i, j, tom(r, 1.5)); continue
                if q.nome == 'topo': q.brilha(i, j, luz[0] if min(i, j) == 0 else luz[1]); continue
                if q.L > 2 and i == 0: cor = luz[0]
                elif q.L > 4 and (i + j) % 9 in (0, 1) and v < .8: cor = luz[0]
                elif lado: cor = luz[1]
                else: cor = luz[2]
                if v > .75 and q.A > 5: cor = tuple(round(a * .7 + b * .3) for a, b in zip(cor, tom(r, 1.5)))
                q.brilha(i, j, cor)
    return f
def aceso(luz):
    """Luz pura: o fio claro ao longo do comprimento e a cor quente em volta."""
    def f(q):
        for j in range(q.A):
            for i in range(q.L):
                a, n = (j, q.A) if q.L >= q.A else (i, q.L); q.brilha(i, j, luz[0] if (a == 0 if n <= 2 else 0 < a < n - 1) else luz[1])
    return f


# ── detalhes ── vão por cima do material
def so(faces, det):
    """O detalhe só nestas faces: f frente, t tras, d dir, e esq, c topo, b base."""
    nomes = {'f': 'frente', 't': 'tras', 'd': 'dir', 'e': 'esq', 'c': 'topo', 'b': 'base'}; quais = {nomes[x] for x in faces}
    def f(q):
        if q.nome in quais: det(q)
    return f
def friso(r, lados='tblr', larg=1):
    """Debrum de outro metal na borda, com quina clara e a sombra que ele faz na chapa."""
    def f(q):
        if q.L < 3 or q.A < 3: return
        for j in range(q.A):
            for i in range(q.L):
                dist = min([99] + [v for l, v in (('t', j), ('b', q.A - 1 - j), ('l', i), ('r', q.L - 1 - i)) if l in lados])
                if dist < larg: q.p(i, j, tom(r, LUZ_DA_FACE[q.nome] + .3 + (.9 if dist == 0 and ('t' in lados and j == 0 or 'l' in lados and i == 0) else 0) - 1.1 * j / q.A + q.ac.uniform(-.35, .35)))
                elif dist == larg and min(q.L, q.A) > 6: x, y = q.x + i, q.y + j; q.jogo.tex[y, x, :3] = (q.jogo.tex[y, x, :3] * .72).astype(np.uint8)
    return f
def rebites(r, passo=0, m=2):
    """Um em cada canto; com passo, também ao longo das bordas de cima e de baixo."""
    def f(q):
        if q.L < 6 or q.A < 5: return
        xs = {m, q.L - 1 - m} | (set(range(m, q.L - m, passo)) if passo else set())
        for i in xs:
            for j in {m, q.A - 1 - m}: q.p(i, j, tom(r, 4.6)); q.p(i, j + 1, tom(r, .4)) if j + 1 < q.A else None
    return f
def sulco(r, m=2):
    """Moldura gravada a buril: linha escura e o fio de luz embaixo dela."""
    def f(q):
        if q.L < 2 * m + 4 or q.A < 2 * m + 4: return
        for i in range(m, q.L - m): q.p(i, m, tom(r, .3)); q.p(i, q.A - 1 - m, tom(r, 4.4))
        for j in range(m, q.A - m): q.p(m, j, tom(r, .5)); q.p(q.L - 1 - m, j, tom(r, 3.9))
    return f
def traco(luz, desenho, halo=True):
    """Desenho aceso, em linhas de texto, no meio da face: # miolo, + meio, o fraco. Com halo, a chapa em volta pega a cor."""
    def f(q):
        l, a = max(map(len, desenho)), len(desenho)
        if q.L < l or q.A < a: return
        x, y = (q.L - l) // 2, (q.A - a) // 2; pontos = {(x + i, y + j): c for j, linha in enumerate(desenho) for i, c in enumerate(linha) if c in '#+o'}
        if halo:
            for i, j in pontos:
                for e, g in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if (i + e, j + g) not in pontos and 0 <= i + e < q.L and 0 <= j + g < q.A: v = q.jogo.tex[q.y + j + g, q.x + i + e]; v[:3] = (v[:3] * .55 + np.array(luz[2]) * .3).astype(np.uint8)
        for (i, j), c in pontos.items(): q.brilha(i, j, luz['#+o'.index(c)])
    return f
def grade(luz, r, passo=3):
    """Boca de forno: barras escuras e o fogo atrás."""
    def f(q):
        for j in range(1, q.A - 1):
            for i in range(1, q.L - 1):
                if i % passo == 0: q.p(i, j, tom(r, 1 + 1.5 * (j < 3)))
                else: q.brilha(i, j, luz[0] if j > q.A * .55 else luz[1] if j > q.A * .25 else luz[2])
    return f
def veio(luz, m=2, ramos=0):
    """Fio aceso no meio, de cima a baixo, com ramos para os lados."""
    def f(q):
        if q.L < 3 or q.A < 5: return
        c = q.L // 2
        for j in range(m, q.A - m): q.brilha(c, j, luz[0 if j % 5 == 2 else 1])
        for k in range(ramos):
            j = m + 1 + (q.A - 2 * m - 2) * (k + 1) // (ramos + 1)
            for e in range(1, c - 1): q.brilha(c - e, j - e, luz[1 if e < 3 else 2]); q.brilha(c + e, j - e, luz[1 if e < 3 else 2])
    return f
def ponta(corte, lado='b'):
    """Recorta os cantos de baixo (b) ou de cima (t) em bico, por transparência."""
    def f(q):
        if q.nome not in ('frente', 'tras'): return
        for k in range(corte):
            j = q.A - 1 - k if lado == 'b' else k
            for i in range(corte - k): q.fura(i, j); q.fura(q.L - 1 - i, j)
    return f


# ── vista ──
MEMBROS = dict(head=(0, 0, 0), body=(0, 0, 0), right_arm=(-5, 2, 0), left_arm=(5, 2, 0), right_leg=(-1.9, 12, 0), left_leg=(1.9, 12, 0))
SEM_GIRO = giro(0, 0, 0)
def faces(c):
    """As seis faces: quatro cantos, os pontos da textura e a direção para fora. O jogo faz a mesma conta (RoyalArmorShape.java)."""
    (w, h, d), (u, v), k = c['t'], c['uv'], [np.array(p, float) for p in c['cantos']]; meio = sum(k) / 8
    for (p, q, r, t), u1, v1, u2, v2 in (((5, 4, 0, 1), u + d, v, u + d + w, v + d), ((2, 3, 7, 6), u + d + w, v + d, u + d + 2 * w, v), ((0, 4, 7, 3), u, v + d, u + d, v + d + h),
                                         ((1, 0, 3, 2), u + d, v + d, u + d + w, v + d + h), ((5, 1, 2, 6), u + d + w, v + d, u + 2 * d + w, v + d + h), ((4, 5, 6, 7), u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h)):
        pts = [k[p], k[q], k[r], k[t]]; n = np.cross(pts[2] - pts[0], pts[3] - pts[1]); l = np.linalg.norm(n)
        if l < 1e-6: continue
        n = n / l; yield pts, ((u2, v1), (u1, v1), (u1, v2), (u2, v2)), n if n @ (sum(pts) / 4 - meio) > 0 else -n


class Vista:
    """Sem perspectiva, com a luz das criaturas do jogo. escuro=True mostra só o que acende."""
    def __init__(s, larg, alto, escala, yaw, pitch=8, centro=(0, 8, 0), escuro=False):
        s.L, s.A, s.e, s.c, s.escuro = larg, alto, escala, centro, escuro; s.m = np.array(giro(pitch, 0, 0)) @ np.array(giro(0, yaw, 0))
        s.z = np.full((alto, larg), 1e9); s.cor = np.zeros((alto, larg, 4), np.float32); s.l0, s.l1 = (np.array(v) / np.linalg.norm(v) for v in ((.2, -1, -.7), (-.2, -1, .7)))
    def quad(s, pts, uvs, n, tex, k, brilho):
        P = (s.m @ (np.array(pts, float) - np.array(s.c)).T).T * s.e; P[:, 0] += s.L / 2; P[:, 1] += s.A / 2; n = np.array(n)
        luz = 1 if brilho else min(1, .4 + .6 * (max(0, n @ s.l0) + max(0, n @ s.l1)))
        if s.escuro and not brilho: luz *= .13
        H, W = tex.shape[:2]; us, vs = [x[0] * k for x in uvs], [x[1] * k for x in uvs]
        for tri in ((0, 1, 2), (2, 3, 0)):              # como a placa de vídeo: dois triângulos
            o, a, b = P[tri[0]], P[tri[1]] - P[tri[0]], P[tri[2]] - P[tri[0]]; det = a[0] * b[1] - a[1] * b[0]
            if abs(det) < 1e-6: continue
            T = P[list(tri)]; x0, x1 = max(0, int(T[:, 0].min())), min(s.L, int(T[:, 0].max()) + 2); y0, y1 = max(0, int(T[:, 1].min())), min(s.A, int(T[:, 1].max()) + 2)
            if x0 >= x1 or y0 >= y1: continue
            X, Y = np.meshgrid(np.arange(x0, x1) + .5 - o[0], np.arange(y0, y1) + .5 - o[1]); S = (X * b[1] - Y * b[0]) / det; R = (Y * a[0] - X * a[1]) / det
            ok = (S >= -1e-9) & (R >= -1e-9) & (S + R <= 1 + 1e-9); Z = o[2] + S * a[2] + R * b[2] - (.02 if brilho else 0); ok &= Z < s.z[y0:y1, x0:x1]
            m = lambda c: np.clip(c[tri[0]] + S * (c[tri[1]] - c[tri[0]]) + R * (c[tri[2]] - c[tri[0]]), min(c), max(c) - 1e-3)
            cor = tex[np.clip(m(vs), 0, H - 1).astype(int), np.clip(m(us), 0, W - 1).astype(int)]; ok &= cor[..., 3] > 25
            alvo = s.cor[y0:y1, x0:x1]; alvo[ok] = np.concatenate([np.clip(cor[..., :3] * luz, 0, 255), np.full(cor.shape[:2] + (1,), 255)], -1)[ok]; s.z[y0:y1, x0:x1][ok] = Z[ok]
    def caixas(s, lista, m, o, tex, k, brilho=0):
        M = np.array(m); o = np.array(o, float)
        for c in lista:
            for pts, uvs, n in faces(c): s.quad([M @ np.array(p) + o for p in pts], uvs, M @ np.array(n), tex, k, brilho)
    def jogo(s, j, pose=None, vagas=None, mexe=None):
        """pose: giro de cada membro; mexe(peca) devolve (deslocamento, giro) a mais, como a animação faria."""
        lugar = {}
        for p in j.pecas:
            if vagas and p.vaga not in vagas: continue
            if p.mae is not None: m0, o0 = lugar[p.mae]
            else: m0, o0 = np.array(giro(*(pose or {}).get(p.membro, (0, 0, 0)))), np.array(MEMBROS[p.membro], float)
            do, dg = mexe(p) if mexe else ((0, 0, 0), (0, 0, 0)); m = m0 @ np.array(giro(*[a + b for a, b in zip(p.g, dg)])); o = m0 @ (np.array(p.o, float) + np.array(do)) + o0; lugar[p] = (m, o)
            s.caixas(p.caixas, m, o, j.tex, D); s.caixas([c for c in p.caixas if c['luz']], m, o, j.luz, D, 1)
    def corpo(s, pele, pose=None):
        B = [('head', -4, -8, -4, 8, 8, 8, 0, 0), ('body', -4, 0, -2, 8, 12, 4, 16, 16), ('right_arm', -3, -2, -2, 4, 12, 4, 40, 16), ('left_arm', -1, -2, -2, 4, 12, 4, 32, 48), ('right_leg', -2, 0, -2, 4, 12, 4, 0, 16), ('left_leg', -2, 0, -2, 4, 12, 4, 16, 48)]
        for n, x, y, z, w, h, d, u, v in B: s.caixas([dict(uv=(u, v), t=(w, h, d), cantos=[(x + w * a, y + h * b, z + d * c) for a, b, c in ((0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0), (0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1))])], giro(*(pose or {}).get(n, (0, 0, 0))), MEMBROS[n], pele, 1)
    def imagem(s): return Image.fromarray(s.cor.astype(np.uint8))
