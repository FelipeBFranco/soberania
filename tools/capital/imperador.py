"""Desenha a pose e a armadura do Imperador Nero, feitas do zero, para vestir por cima da skin de quem o rei.json indicar. Uso: python3 tools/capital/imperador.py

Pixels do modelo do jogador: x para a esquerda dele, y para baixo (chão em 24), -z para a frente. O jogo (EmperorModel.java) e o Vistas.java leem o mesmo imperador.json.
Em cada parte, "skin" são pedaços do corpo, pintados pela skin 64x64 da pessoa (as fileiras do meio de cada membro se repetem na dobra), e "boxes" é a armadura, com textura própria.
A armadura fica a mais de .25 do corpo e .5 da cabeça: é onde a skin tem a segunda camada.
Quem quiser mudar a pose mexe nos pontos de POSE; os giros saem deles."""
import json, math, os, random, struct, zlib
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../bridge/src/main/resources/assets/soberania_bridge/')
METAL, FERRO, GRAFITE, LATAO, ROXO, CRISTAL = (96, 100, 122), (56, 58, 73), (34, 34, 44), (222, 170, 70), (104, 40, 156), (170, 74, 240)
PLACA, SOMBRA, BRONZE = (52, 53, 68), (32, 32, 42), (150, 108, 46)      # a armadura e a arma: preto, grafite e latão envelhecido, este só nas bordas
CLARO, LUZ = (216, 146, 255), (250, 232, 255)
VELHO, ENERGIA = (190, 134, 54), (150, 62, 236)                       # da arma: latão envelhecido em chapa e a energia do cristal de mana, de miolo quase branco
LT, AT, D = 256, 192, 2                                               # textura do modelo e pontos por pixel
TEX, BRILHO = [(0, 0, 0, 0)] * (LT * AT * D * D), [(0, 0, 0, 0)] * (LT * AT * D * D); acaso = random.Random(11)

# ---------- contas ----------
def vezes(a, b): return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def rx(g): s, c = math.sin(math.radians(g)), math.cos(math.radians(g)); return [[1, 0, 0], [0, c, -s], [0, s, c]]
def ry(g): s, c = math.sin(math.radians(g)), math.cos(math.radians(g)); return [[c, 0, s], [0, 1, 0], [-s, 0, c]]
def rz(g): s, c = math.sin(math.radians(g)), math.cos(math.radians(g)); return [[c, -s, 0], [s, c, 0], [0, 0, 1]]
def levar(m, p, o=(0, 0, 0)): return [sum(m[i][k] * p[k] for k in range(3)) + o[i] for i in range(3)]
def graus(m):                                                         # Rz Ry Rx, a ordem do ModelPart
    y = math.asin(max(-1, min(1, -m[2][0]))); return [round(math.degrees(v), 3) for v in (math.atan2(m[2][1], m[2][2]), y, math.atan2(m[1][0], m[0][0]))]
def rumo(a, b, torcer=0):
    """Giro que leva o membro, desenhado para baixo, de a até b; torcer gira em volta do próprio eixo."""
    d = [b[i] - a[i] for i in range(3)]; n = math.sqrt(sum(v * v for v in d)); d = [v / n for v in d]
    return vezes(rz(math.degrees(math.atan2(-d[0], d[1]))), vezes(rx(math.degrees(math.asin(d[2]))), ry(torcer))), n

def eixo(a, b, frente):
    """O mesmo, mas com a frente do membro virada para onde se pede."""
    d = [b[i] - a[i] for i in range(3)]; n = math.sqrt(sum(v * v for v in d)); y = [v / n for v in d]
    k = sum(frente[i] * y[i] for i in range(3)); z = [k * y[i] - frente[i] for i in range(3)]; m = math.sqrt(sum(v * v for v in z)); z = [v / m for v in z]
    x = [y[1] * z[2] - y[2] * z[1], y[2] * z[0] - y[0] * z[2], y[0] * z[1] - y[1] * z[0]]
    return [[x[i], y[i], z[i]] for i in range(3)], n

# ---------- textura ----------
prat = [0, 0, 0]
def lugar(w, h):
    if prat[0] + w > LT: prat[0], prat[1], prat[2] = 0, prat[1] + prat[2], 0
    u, v = prat[0], prat[1]; prat[0] += w; prat[2] = max(prat[2], h); assert v + h <= AT, 'textura cheia'
    return u, v
def tom(c, k): return tuple(max(0, min(255, round(v * k))) for v in c) + (255,)
def pintar(u, v, w, h, d, cor, friso, det):
    """As seis faces abertas de uma caixa, na ordem do jogo: em cima topo e base; embaixo direita, frente, esquerda e costas."""
    for nome, x0, y0, l, a in (('topo', u + d, v, w, d), ('base', u + d + w, v, w, d), ('dir', u, v + d, d, h), ('frente', u + d, v + d, w, h), ('esq', u + d + w, v + d, d, h), ('tras', u + 2 * d + w, v + d, w, h)):
        L, A = max(1, round(l * D)), max(1, round(a * D)); X, Y = round(x0 * D), round(y0 * D)
        def p(i, j, c, luz=False):
            if 0 <= i < L and 0 <= j < A:
                c = c if len(c) == 4 else c + (255,); k = (Y + j) * LT * D + X + i; TEX[k] = c
                BRILHO[k] = c if luz else (0, 0, 0, 0)
        for j in range(A):
            for i in range(L):
                if cor == CRISTAL: f = (i + j) % 7; p(i, j, LUZ + (255,) if f == 3 and j % 3 != 2 else tom(CRISTAL, (.74, .9, 1.12, 1.25, 1.2, 1, .84)[f]), True); continue
                if cor == ENERGIA:                                       # em faixas ao longo de x: miolo claro, beira violeta, e um halo só violeta; no canto as faixas dobram
                    dobra = friso == 'canto' and nome in ('frente', 'tras'); q = max(i if nome == 'frente' else L - 1 - i, j) if dobra else j
                    t = 1 if friso == 'fio' or nome in ('topo', 'base') or friso == 'canto' and not dobra else abs(q - (A - 1) / 2) / ((A - 1) / 2); t = max(.45 if friso == 'ponta' else 0, t - .2) / .8
                    c = tuple(LUZ[e] + (CLARO[e] - LUZ[e]) * t * 2.5 if t < .4 else CLARO[e] + (ENERGIA[e] - CLARO[e]) * (t - .4) / .6 for e in range(3)); p(i, j, tom(c, 1), True); BRILHO[(Y + j) * LT * D + X + i] = tom(ENERGIA, .7); continue
                k = 1 + acaso.uniform(-.045, .045)
                if cor == VELHO and acaso.random() < .16: k *= .84                       # manchas de uso
                if cor == ROXO: k *= 1.12 if i % 5 == 1 else .82 if i % 5 == 3 else 1      # pregas do pano
                elif L > 3 and A > 3: k *= 1.3 if j == 0 else .7 if j == A - 1 else 1.12 if i == 0 else .84 if i == L - 1 else 1
                p(i, j, tom(cor, k))
        if friso and cor in (PLACA, SOMBRA, VELHO) and L > 2 and A > 2:                            # filete de um ponto
            for i in range(L):
                for j in range(A):
                    if ('b' in friso and j == A - 1) or ('t' in friso and j == 0) or ('l' in friso and i in (0, L - 1)): p(i, j, tom(cor if cor == VELHO else BRONZE, 1.15 * (1 + acaso.uniform(-.06, .06)) if cor != VELHO else .62))
        elif friso and L > 5 and A > 3:
            for i in range(L):
                for j in range(A):
                    if ('b' in friso and j >= A - 2) or ('t' in friso and j < 2) or ('l' in friso and (i < 2 or i >= L - 2)): p(i, j, tom(LATAO, (1.12 if j in (0, A - 2) else .86) * (1 + acaso.uniform(-.04, .04))))
        if det: det(nome, L, A, p)

# ---------- peças ----------
PARTES, RECUO = [], -1                                                # leva tudo para a frente: a roda não pode tocar o encosto
def parte(nome, o=(0, 0, 0), m=None, grupo='corpo'):
    PARTES.append({'name': nome, 'group': grupo, 'pivot': [round(o[0], 3), round(o[1], 3), round(o[2] + (RECUO if grupo == 'corpo' else 0), 3)], 'rotation': graus(m) if m else [0, 0, 0], 'skin': [], 'boxes': []}); return PARTES[-1]
def sangrar(u, v, w, h):
    """Estende a pintura para os pontos vazios do pedaço: uma medida quebrada mostraria a beira transparente."""
    for passo in (1, -1):
        for y in range(v * D, (v + h) * D)[::passo]:
            for x in range(u * D, (u + w) * D)[::passo]:
                k = y * LT * D + x
                if TEX[k][3]: continue
                for q, dentro in ((k - passo, u * D <= x - passo < (u + w) * D), (k - passo * LT * D, v * D <= y - passo < (v + h) * D)):
                    if dentro and TEX[q][3]: TEX[k], BRILHO[k] = TEX[q], BRILHO[q]; break
def caixa(p, x0, x1, y0, y1, z0, z1, cor, friso='', det=None):
    w, h, d = x1 - x0, y1 - y0, z1 - z0; a, b = math.ceil(2 * (w + d)), math.ceil(h + d); u, v = lugar(a, b); pintar(u, v, w, h, d, cor, friso, det)
    if p['group'] not in ('corpo', 'cabeca'): sangrar(u, v, a, b)
    p['boxes'].append({'uv': [u, v], 'from': [round(x0, 3), round(y0, 3), round(z0, 3)], 'size': [round(w, 3), round(h, 3), round(d, 3)]})
def pele(p, camadas, w, d, l0, l1, y, braco=False):
    """Fileiras l0 a l1 de um membro (0 em cima, 12 embaixo), a partir de y. Mãos e pés ficam dentro da armadura."""
    for (u, v), g in zip(camadas, (0, .25)):
        p['skin'].append({'uv': [u, v + l0], 'from': [-w / 2, round(y, 3), -d / 2], 'size': [w, l1 - l0, d], 'grow': g, 'arm': braco})
def par(p, x0, x1, *a, **k): caixa(p, x0, x1, *a, **k); caixa(p, -x1, -x0, *a, **k)

def fio(*lados):                                                      # linha de mana no meio, de cima a baixo
    def f(n, L, A, p):
        if n in lados:
            for j in range(2, A - 2): p(L // 2, j, LUZ if j % 4 == 1 else CLARO, True); L > 7 and p(L // 2 - 1, j, CRISTAL, True)
    return f
def fio_deitado(*lados):
    def f(n, L, A, p):
        if n in lados:
            for i in range(2, L - 2): p(i, A // 2, LUZ if i % 5 == 1 else CLARO, True)
    return f
def veio(*lados):                                                     # filete de cristal, com um nó claro de vez em quando
    def f(n, L, A, p):
        if n in lados:
            for j in range(2, A - 2): p(L // 2, j, CLARO if j % 6 == 3 else CRISTAL, True)
    return f
def veio_apagado(*lados):                                             # sulco violeta, aceso só nos nós
    def f(n, L, A, p):
        if n in lados:
            for j in range(1, A - 1): p(L // 2, j, CLARO if j % 12 == 6 else tom(ROXO, .62), j % 12 == 6)
    return f
def circuito(n, L, A, p):
    """Trilhas de circuito: apagadas na maior parte, acesas nos nós."""
    if L < 6 or A < 4: return
    for i in range(1, L - 1):
        for j in range(1, A - 1):
            if j == A // 2 and i < L * .55 or i == int(L * .55) and A // 4 <= j <= A // 2 or j == A // 4 and i > L * .55: p(i, j, tom(ROXO, 1.25), True)
    for i, j in ((1, A // 2), (int(L * .55), A // 2), (L - 2, A // 4)): p(i, j, CLARO, True)
RUNAS = ('.#.', '#.#', '.#.'), ('#.#', '.#.', '...', '.#.'), ('.#.', '...', '###'), ('###', '...', '#.#')
def runas(*lados):
    def f(n, L, A, p):
        if n not in lados: return
        for k in range((L - 1) // 5):
            x, r = 1 + (L - 5 * ((L - 1) // 5)) // 2 + 5 * k, RUNAS[k % 4]; y = max(0, (A - len(r)) // 2)
            for j, linha in enumerate(r):
                for i, c in enumerate(linha):
                    if c == '#': p(x + i, y + j, CLARO if k % 2 else CRISTAL, True)
    return f
def gravadas(*lados):
    """Runas em pé, uma em cima da outra ou lado a lado, abertas a buril no latão: o fundo escuro e a mana dentro."""
    def f(n, L, A, p):
        if n not in lados: return
        deitado = L > A; c, t = (L, A) if deitado else (A, L); q = (c - 1) // 4
        for k in range(q):
            r, x, y = RUNAS[k % 4][:3], (c - 4 * q + 1) // 2 + 4 * k, (t - 3) // 2
            for j in range(3):
                for i in range(3):
                    if r[j][i] == '#': p(*((x + i, y + j) if deitado else (y + i, x + j)), CLARO if k % 3 == 1 else CRISTAL, True)
    return f
def nucleo(n, L, A, p):
    """Couraça: núcleo de cristal em losango, com aro de latão e veios que sobem para os ombros."""
    if n == 'tras': return
    if n != 'frente': return veio('dir', 'esq')(n, L, A, p)
    cx, cy = (L - 1) / 2, A / 2 - .5
    for j in range(A):
        for i in range(L):
            r = abs(i - cx) + abs(j - cy)
            if r <= 3.2: p(i, j, LUZ if r < 1.3 else CLARO if r < 2.3 else CRISTAL, True)
            elif r <= 4.6: p(i, j, tom(BRONZE, 1.2 if j < cy else .85))
            elif abs(abs(i - cx) - (cy - j) - 4) < .6 and j < cy - 1: p(i, j, CRISTAL, True)
            elif i in (int(cx), int(cx) + 1) and j > cy + 4: p(i, j, tom(BRONZE, .95))
def gomos(n, L, A, p):
    for j in range(1, A, 3):
        for i in range(L): p(i, j, tom(PLACA, 1.15))
def manopla(n, L, A, p):
    """Quatro dedos separados por sulcos, com os nós de latão."""
    for i in range(L):
        for j in range(A):
            if i in (L // 4, L // 2, L - 1 - L // 4): p(i, j, tom(GRAFITE, .7))
            elif n not in ('topo', 'base') and j in (2, 3): p(i, j, tom(BRONZE, 1.15 if j == 2 else .85))
def roda(n, L, A, p):
    """Emblema da casa no pano: engrenagem com cristal no meio."""
    if n != 'frente': return
    cx, cy = int(L * .3) + .5, int(A / 2) - .5                                         # para o lado que a perna de apoio não tapa
    for j in range(A):
        for i in range(L):
            r, a = math.hypot(i - cx, j - cy), math.atan2(j - cy, i - cx)
            if r < 1.2: p(i, j, LUZ, True)
            elif 2.2 <= r < 3.6 or 3.6 <= r < 4.8 and math.cos(8 * a) > .1: p(i, j, tom(LATAO, 1.05))

# ---------- pose ----------
QUADRIL, TRONCO = (0, 15.4, 6), vezes(rz(-7), rx(9))                  # inclinado para o braço que apoia o queixo e um pouco para a frente
no_tronco = lambda x, y, z: levar(TRONCO, (x, y, z), QUADRIL)
PESCOCO, CABECA = no_tronco(0, -14, -.4), vezes(rz(-9), vezes(ry(4), rx(17)))
na_cabeca = lambda x, y, z: levar(CABECA, (x, y, z), PESCOCO)
OMBRO_D, OMBRO_E = no_tronco(-6.1, -12, 0), no_tronco(6.1, -12, 0)
COTOVELO_D, PULSO_D, QUEIXO = (-10.2, 9.1, -1.6), na_cabeca(-2.6, 3.4, -2.8), na_cabeca(-1.9, .2, -2.5)
COTOVELO_E, PULSO_E, PONTA_E = (10.2, 9.5, 5), (10.2, 9.5, -.6), (10.4, 10.7, -3.3)
ANCA_E, JOELHO_E, PE_E = (2.6, 14.9, 4.6), (4.2, 15, -3.4), (4.4, 21.6, -3.8)              # perna de apoio, pé firme no chão
ANCA_D, JOELHO_D, PE_D = (-2.6, 14.4, 3.6), (-5.8, 12.9, -5), (4, 10.3, -4.8)              # a outra em "4": joelho aberto, tornozelo em cima do joelho de apoio
TORSO, BRACO, PERNA = ((16, 16), (16, 32)), {'d': ((40, 16), (40, 32)), 'e': ((32, 48), (48, 48))}, {'d': ((0, 16), (0, 32)), 'e': ((16, 48), (0, 48))}      # skin e segunda camada

def trono():
    t = parte('assento')
    caixa(t, -12.5, 12.5, 22, 24, -.5, 15.5, FERRO, 't')
    caixa(t, -8, 8, 17.6, 22, .5, 15, METAL, 'l'); caixa(t, -7.5, 7.5, 16.8, 17.6, -.2, 12, ROXO)
    caixa(t, -8, 8, -1.5, 16.8, 12, 15, METAL, 'tl', fio('tras')); caixa(t, -5.5, 5.5, 1, 15, 11.4, 12, ROXO, 'tlb')
    par(t, 8, 11.5, 3, 13, 12.4, 15, FERRO, 'tl', fio('frente')); par(t, 8.7, 10.3, -4, 3, 12.9, 14.5, CRISTAL)
    caixa(t, -4.5, 4.5, -3.1, -1.5, 12.2, 14.8, LATAO)
    par(t, 8.4, 11.8, 12.9, 22, .5, 13, FERRO, 'lb', fio_deitado('dir', 'esq')); par(t, 7.8, 12.4, 11.7, 12.9, -2, 13, LATAO); par(t, 8.8, 11.4, 12.9, 15.5, -1.4, .5, CRISTAL)
def pano():
    p = parte('pano'); caixa(p, -6.5, 6.5, 16.9, 23.8, -.9, -.2, ROXO, 'bl', roda)          # frente do assento: fundo roxo para as pernas
    caixa(p, 12.5, 13.2, 11.3, 22, 2.5, 11.5, ROXO, 'b'); caixa(p, 7.4, 13.2, 11.1, 11.7, 7.8, 11.5, ROXO)   # manto que cai por fora do braço esquerdo
def tronco():
    t = parte('tronco', QUADRIL, TRONCO); pele(t, TORSO, 8, 4, 5, 12, -7); pele(t, TORSO, 8, 4, 0, 7, -14)
    caixa(t, -4.6, 4.6, -1.8, .4, -2.6, 2.6, SOMBRA, 't'); caixa(t, -1.6, 1.6, -2.3, .8, -3.1, -2.6, BRONZE); caixa(t, -.8, .8, -1.5, 0, -3.3, -3.1, CRISTAL)      # cinto
    caixa(t, -4.7, 4.7, -10.6, -4.6, -3.2, 2.7, PLACA, 'tb', nucleo)                        # couraça: a gola e a gravata da skin aparecem acima dela
    caixa(t, -3.4, 3.4, -4.6, -1.8, -2.9, 2.5, SOMBRA, '', circuito)                        # ventre em gomos escuros
    par(t, 2.5, 4.4, -14.3, -10.6, -2.8, 2.7, SOMBRA, 'l')                                  # alças
    par(t, 4.6, 5.4, -16.4, -13.6, 0, 3.4, PLACA, 't'); caixa(t, -5.4, 5.4, -16.8, -13.6, 3.1, 4.1, PLACA, 't', fio_deitado('tras'))   # gola baixa, atrás da nuca
    caixa(t, -6, 6, -13.6, .5, 2.9, 3.9, ROXO, 'b')                                         # manto entre as costas e o encosto
    for s in (-1, 1):                                                                       # ombreiras em três lâminas pretas, com runas e aresta de cristal
        x = lambda a, b: (min(s * a, s * b), max(s * a, s * b))
        caixa(t, *x(4.6, 10.2), -15.2, -12.8, -3.6, 3.6, PLACA, 'b', runas('frente', 'dir' if s < 0 else 'esq')); caixa(t, *x(5.4, 10.8), -12.8, -10.8, -3.2, 3.2, SOMBRA, 'b'); caixa(t, *x(5.2, 9.2), -16.4, -15.2, -2.4, 2.4, SOMBRA, 't')
        caixa(t, *x(6.2, 8.2), -18.2, -16.4, -1, 1, CRISTAL); caixa(t, *x(9.4, 10.6), -17.6, -13, -1.4, 1.4, GRAFITE); caixa(t, *x(9.2, 10.8), -18.2, -17.4, -.9, .9, BRONZE)
def braco(lado, ombro, cotovelo, pulso, ponta):
    m, n = rumo(ombro, cotovelo); b = parte('braco_' + lado, ombro, m); pele(b, BRACO[lado], 4, 4, 0, 9, -2, True)
    caixa(b, -2.5, 2.5, 2.6, 4.4, -2.5, 2.5, SOMBRA, 'tb')
    c = parte('cotovelo_' + lado, cotovelo, m); caixa(c, -2.9, 2.9, -2, 2.7, -2.9, 2.9, PLACA, 'tb', circuito); caixa(c, -1.2, 1.2, 2.7, 3.2, -1.2, 1.2, BRONZE)
    m, n = rumo(cotovelo, pulso); a = parte('antebraco_' + lado, cotovelo, m); l = min(9, round(n + .6)); pele(a, BRACO[lado], 4, 4, 9 - l, 9, n + .6 - l, True)
    caixa(a, -2.6, 2.6, 1.8, n - 2.2, -2.6, 2.6, SOMBRA, 'tb', veio('frente', 'tras', 'dir', 'esq'))
    m, n = rumo(pulso, ponta); h = parte('mao_' + lado, pulso, m)
    caixa(h, -2.4, 2.4, n - 3, n + .1, -2.4, 2.4, PLACA, '', manopla); caixa(h, -2.6, 2.6, n - 3.6, n - 2.7, -2.6, 2.6, BRONZE)      # manopla fechada, para a mão não se confundir com o rosto
def dedo():                                                           # indicador da manopla direita, ao longo do rosto
    d = parte('dedo', na_cabeca(-5.1, .8, -4), vezes(CABECA, rx(180))); caixa(d, -.6, .6, 0, 3.6, -.6, .6, PLACA); caixa(d, -.7, .7, 1.4, 2, -.7, .7, BRONZE)
def perna(lado, anca, joelho, pe, frente_coxa, frente_canela, giro_pe):
    m, n = eixo(anca, joelho, frente_coxa); c = parte('coxa_' + lado, anca, m); pele(c, PERNA[lado], 4, 4, 0, 9, n - 8.4)
    caixa(c, -2.2, 2.2, n * .25, n - 1.8, -2.9, -2.3, PLACA, 'tbl', circuito); par(c, 2.3, 2.9, n * .35, n - 2.2, -1.6, 1.6, SOMBRA, 'b')
    m, n = eixo(joelho, pe, frente_canela); j = parte('canela_' + lado, joelho, m); pele(j, PERNA[lado], 4, 4, 1, 9, n - 7.6)
    caixa(j, -2.5, 2.5, -2.2, 1.6, -3, 2.4, PLACA, 'tb', circuito); caixa(j, -1.5, 1.5, -1.7, 1.2, -3.4, -3, BRONZE); caixa(j, -.8, .8, -1, .6, -3.7, -3.4, CRISTAL)
    caixa(j, -2.2, 2.2, 1.9, n - .7, -3, -2.3, PLACA, 'bl', veio('frente')); caixa(j, -2.4, 2.4, n * .5, n - .9, -2.5, 2.5, SOMBRA, 'tb', runas('dir', 'esq'))
    b = parte('bota_' + lado, pe, giro_pe); caixa(b, -2.4, 2.4, -.8, 2.4, -4.6, 2.5, SOMBRA, 'b', veio('topo')); caixa(b, -1.9, 1.9, .3, 2.4, -6.2, -4.6, PLACA, 'tb'); caixa(b, -1.4, 1.4, -1.3, -.8, -3.6, -2.4, GRAFITE)
# O Desmontador Arcano flutua à esquerda do imperador, de perfil para a escadaria: o cabo desce por fora do braço de pedra do trono e a cabeça passa por cima da lanterna.
# 'yaw' é o descanso, quanto oscila para cada lado e em quantos tiques; 'blade' são os cantos do fio da lâmina, de onde saem as fagulhas. O Disassembler.java e o Vistas.java leem daqui.
ARMA = {'pivot': [35, -21.5, -6], 'bob': [1.3, 150], 'yaw': [14, 20, 260], 'beat': 70, 'flow': 60, 'blade': [[5.6, 7.2], [11.8, 1], [6.4, -4.4]]}
def arma():
    """Um Atomic Disassembler forjado no reino, desenhado do zero: x para a lâmina, y 0 no eixo do cano, cabo para baixo até 40."""
    c = parte('cabo', grupo='arma')
    caixa(c, -.75, .75, 9.5, 31.4, -.75, .75, PLACA, '', veio_apagado('frente', 'tras', 'dir', 'esq'))
    for y in (12.4, 21, 29.4): caixa(c, -1, 1, y, y + .7, -1, 1, SOMBRA)
    caixa(c, -1.3, 1.3, 30.4, 31.4, -1.3, 1.3, GRAFITE); caixa(c, -1.85, 1.85, 31.4, 36, -1.85, 1.85, PLACA); caixa(c, -2, 2, 35.4, 37.6, -2, 2, VELHO, 'tb', gravadas('frente', 'tras', 'dir', 'esq'))      # ponteira
    caixa(c, -1.8, 1.8, 37.6, 39.3, -1.8, 1.8, SOMBRA); caixa(c, -1.3, 1.3, 39.3, 39.9, -1.3, 1.3, GRAFITE)
    caixa(c, -1.9, 1.7, 1.9, 9.8, -1.7, 1.7, PLACA, 'b'); caixa(c, -1.4, -.8, 2.5, 3.1, -1.9, 1.9, VELHO); caixa(c, -1.4, -.8, 8.2, 8.8, -1.9, 1.9, VELHO); caixa(c, -1.5, 1.3, 9.8, 10.5, -1.3, 1.3, SOMBRA); caixa(c, -.3, 1.2, 5, 8.6, -1.95, 1.95, GRAFITE, '', veio('frente', 'tras'))      # apoio
    caixa(c, -2.9, -1.9, 4.3, 10.5, -1.15, 1.15, VELHO, 'tb', gravadas('dir')); caixa(c, -2.6, -1.9, 5.2, 9.6, -1.4, 1.4, SOMBRA)
    caixa(c, -8, -1.9, 1.9, 3.6, -1.25, 1.25, PLACA); caixa(c, -8, -6.2, .5, 1.9, -1.25, 1.25, PLACA); caixa(c, -7.5, -6.7, 2.3, 3.1, -1.45, 1.45, VELHO)
    h = parte('cano', grupo='arma')
    caixa(h, -13.6, -5, -.85, .85, -.85, .85, PLACA); caixa(h, -15.2, -13.6, -1, 1, -1, 1, SOMBRA); caixa(h, -9.6, -8.9, -1.05, 1.05, -1.05, 1.05, SOMBRA); caixa(h, -11.8, -10.2, .85, 1.9, -.95, .95, SOMBRA)
    caixa(h, -5.9, 5.4, -1.9, 1.1, -1.2, 1.2, GRAFITE)                                                                              # berço do motor
    caixa(h, 5.4, 7.2, -2.3, 1.1, -1.35, 1.35, PLACA); caixa(h, 5.8, 6.6, -1.5, -.7, -1.5, 1.5, VELHO)                              # pescoço
    q = parte('garganta', (6.1, -.3, 0), rz(45), 'arma'); caixa(q, 0, 3.2, -.95, .95, -1.1, 1.1, PLACA); caixa(q, 2.6, 3.4, -1.05, 1.05, -1.2, 1.2, SOMBRA)
    eixo_do_motor = (0, -.75, 0); m = parte('motor', eixo_do_motor, rx(45), 'arma')
    caixa(m, -5.3, 5, -2.5, 2.5, -2.5, 2.5, VELHO, 'l'); caixa(m, 5, 5.5, -2.1, 2.1, -2.1, 2.1, SOMBRA); caixa(m, -5.8, -5.3, -2.1, 2.1, -2.1, 2.1, SOMBRA)
    caixa(m, -1.7, 0, -2.65, 2.65, -2.65, 2.65, BRONZE, '', gravadas('topo', 'base', 'frente', 'tras'))
    for k in range(4):                                                                                                              # em cada face, a janela do núcleo e a engrenagem da casa
        g = vezes(rx(90 * k), rx(45)); f = parte('face_%d' % k, eixo_do_motor, g, 'arma')
        for y in (-1.7, 1.2): caixa(f, -5, -2.1, y, y + .5, -2.8, -2.5, PLACA)
        for x in (-5, -2.6): caixa(f, x, x + .5, -1.2, 1.2, -2.8, -2.5, PLACA)
        n = parte('nucleo_%d' % k, eixo_do_motor, g, 'pulso'); caixa(n, -4.5, -2.6, -1.2, 1.2, -2.62, -2.4, CRISTAL)
        for t in range(2):
            d = parte('engrenagem_%d_%d' % (k, t), levar(g, (2.5, 0, 0), eixo_do_motor), vezes(g, rz(45 * t)), 'arma'); z = -2.8 + .03 * t
            caixa(d, -2.1, 2.1, -.42, .42, z, -2.5, SOMBRA); caixa(d, -.42, .42, -2.1, 2.1, z, -2.5, SOMBRA); caixa(d, -1.4, 1.4, -1.4, 1.4, z - .06, -2.5, PLACA)
        n = parte('cubo_%d' % k, levar(g, (2.5, 0, 0), eixo_do_motor), g, 'pulso'); caixa(n, -.55, .55, -.55, .55, -2.95, -2.5, CRISTAL)
    # a energia, em pedaços na ordem em que ela corre: por baixo do cano, pelo pé da lâmina e em volta do C
    pedacos = []
    def energia(o=(0, 0, 0), m=None): pedacos.append(parte('energia_%02d' % len(pedacos), o, m, 'energia')); return pedacos[-1]
    e = energia(); caixa(e, -15.2, -13.6, 1.1, 2.7, -.5, .5, ENERGIA, 'ponta'); caixa(e, -13.6, -11.8, 1.1, 4.3, -.5, .5, ENERGIA)
    for x in (-11.8, -8.5, -5.2, -1.9): caixa(energia(), x, x + 3.3, 1.1, 4.3, -.5, .5, ENERGIA)
    e = energia(); caixa(e, 1.4, 5.7, 5, 7.5, -.5, .5, ENERGIA); caixa(e, 1.4, 2.4, 1.1, 5, -.5, .5, ENERGIA, 'fio')
    (x0, y0), (x1, y1), (x2, y2) = ARMA['blade']; w = 2.5; c = math.dist((x0, y0), (x1, y1)) - w; n = c / 3                        # os dois braços fazem ângulo reto: na ponta, um quadrado liga as faixas
    for k in range(3): e = energia((x0, y0, 0), rz(-45)); caixa(e, n * k, n * (k + 1), -w, 0, -.75, .75, ENERGIA); caixa(e, n * k, n * (k + 1), 0, .5, -.25, .25, ENERGIA, 'fio')
    e = energia((x0, y0, 0), rz(-45)); caixa(e, c, c + w, -w, 0, -.75, .75, ENERGIA, 'canto'); caixa(e, c, c + w + .5, 0, .5, -.25, .25, ENERGIA, 'fio'); caixa(e, c + w, c + w + .5, -w, 0, -.25, .25, ENERGIA, 'fio')
    n = (math.dist((x2, y2), (x1, y1)) - w) / 2
    for k in (1, 0): e = energia((x2, y2, 0), rz(45)); caixa(e, n * k, n * (k + 1), 0, w, -.75, .75, ENERGIA); caixa(e, n * k, n * (k + 1), -.5, 0, -.25, .25, ENERGIA, 'fio')
def diadema():
    d = parte('diadema', (0, 0, 0), None, 'cabeca')                   # aro fino por fora do cabelo: rosto e cabelo são os da skin
    caixa(d, -5, 5, -6.9, -6.1, -5, -4.6, LATAO); caixa(d, -5, 5, -6.9, -6.1, 4.6, 5, LATAO); par(d, 4.6, 5, -6.9, -6.1, -4.6, 4.6, LATAO)
    caixa(d, -.9, .9, -8, -5.4, -5.3, -4.8, LATAO); caixa(d, -.5, .5, -7.5, -5.9, -5.6, -5.3, CRISTAL)

def png(nome, px):
    L, A = LT * D, AT * D; linhas = b''.join(b'\0' + b''.join(bytes(p) for p in px[y * L:(y + 1) * L]) for y in range(A)); ch = lambda t, c: struct.pack('>I', len(c)) + t + c + struct.pack('>I', zlib.crc32(t + c))
    open(ASSETS + 'textures/entity/' + nome + '.png', 'wb').write(b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', L, A, 8, 6, 0, 0, 0)) + ch(b'IDAT', zlib.compress(linhas, 9)) + ch(b'IEND', b''))

if __name__ == '__main__':
    trono(); pano(); tronco(); braco('d', OMBRO_D, COTOVELO_D, PULSO_D, QUEIXO); braco('e', OMBRO_E, COTOVELO_E, PULSO_E, PONTA_E); dedo()
    perna('e', ANCA_E, JOELHO_E, PE_E, (0, -1, 0), (.1, 0, -1), ry(-8)); perna('d', ANCA_D, JOELHO_D, PE_D, (-.2, -1, 0), (0, -.6, -1), eixo((0, 0, 0), (1, -.12, .25), (.2, -.55, -1))[0]); diadema(); arma()
    os.makedirs(ASSETS + 'models/entity', exist_ok=True); cab = {'texture': [LT, AT], 'scale': 1.6, 'head': {'pivot': [round(PESCOCO[0], 3), round(PESCOCO[1], 3), round(PESCOCO[2] + RECUO, 3)], 'rotation': graus(CABECA)}, 'weapon': ARMA}
    open(ASSETS + 'models/entity/imperador.json', 'w', encoding='utf-8').write(json.dumps(cab, indent=2)[:-2] + ',\n  "parts": [\n' + ',\n'.join('    ' + json.dumps(p) for p in PARTES) + '\n  ]\n}\n')
    png('imperador', TEX); png('imperador_brilho', BRILHO); d = lambda a, b: round(math.dist(a, b), 1)
    print(sum(len(p['boxes']) for p in PARTES), 'caixas; textura até', prat[1] + prat[2], '; braços', d(OMBRO_D, COTOVELO_D), d(COTOVELO_D, PULSO_D), d(PULSO_D, QUEIXO), d(OMBRO_E, COTOVELO_E), d(COTOVELO_E, PULSO_E), d(PULSO_E, PONTA_E), '; pernas', d(ANCA_E, JOELHO_E), d(JOELHO_E, PE_E), d(ANCA_D, JOELHO_D), d(JOELHO_D, PE_D), '; pescoço', [round(v, 1) for v in PESCOCO])
