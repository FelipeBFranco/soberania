"""Anel da Adaptabilidade (engrenagem de ferro, runas de mana e clarão, lado a lado), só com a biblioteca padrão. Uso: python -I arte/gerar_anel.py [folha.png]

Com um nome de arquivo, grava também uma folha de conferência: um passo comum em cima, a imunidade embaixo.
"""
import math, os, struct, sys, zlib
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
D = os.path.join(RAIZ, 'bridge/src/main/resources/assets/soberania_bridge/textures/effect')
N = 96; DENTES = 12; PASSO = 360 / DENTES
cor = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
ESCURO, FERRO, CLARO, LUZ = cor('1c1426'), cor('7c8494'), cor('aeb5c2'), cor('ecf0f6')
COBRE, OURO, BRILHO = cor('a6681e'), cor('e2a436'), cor('ffe280')
MANA, MANA_CLARA = cor('9254dc'), cor('d6aaff')
# Seis runas inventadas, 5 × 5, uma a cada dois dentes.
RUNAS = ['..#.. .###. #.#.# ..#.. .###.', '#...# .#.#. ..#.. ..#.. #####', '#.### #.#.. ###.. ..#.# ..###', '..#.. .#.#. #...# .#.#. #.#.#', '##.## .#.#. .###. .#.#. ##.##', '###.. ..#.. #.#.# ..#.. ..###']
RUNAS = [r.split() for r in RUNAS]
def polar(x, y, partes):
    """Raio, a parte da volta em que o ponto cai e o desvio e a altura dele vistos do meio dessa parte."""
    dx, dy = x + .5 - N / 2, y + .5 - N / 2; passo = 360 / partes
    ang = (math.degrees(math.atan2(dx, -dy)) + passo / 2) % 360   # 0 no topo, no sentido do relógio
    lado = math.radians(ang % passo - passo / 2); r = math.hypot(dx, dy)
    return r, int(ang // passo), r * math.sin(lado), r * math.cos(lado)
def ferro(x, y):
    r, dente, desvio, alto = polar(x, y, DENTES); meia = 6.4 - max(0, alto - 40) * .3   # dente reto, um pouco mais fino na ponta
    if r < 33 or (r > 41 and (alto > 47 or abs(desvio) > meia)): return None
    if r < 34 or (r > 40 and (alto > 46 or abs(desvio) > meia - 1)): return ESCURO
    if dente == 0 and alto > 37: return BRILHO if alto > 44 else OURO   # um dente de ouro, para o giro aparecer
    if 36 <= r < 38: return MANA_CLARA if abs(desvio) < 2 else MANA if abs(desvio) < 7 else ESCURO   # veio de mana no meio do ferro
    if r < 35: return LUZ
    return LUZ if alto > 45 else CLARO if r < 36 or alto > 42 else FERRO
def runas(x, y):
    r, n, desvio, alto = polar(x, y, len(RUNAS))
    if 31 <= r < 32.5 or 17 <= r < 18: return OURO
    if 30 <= r < 31: return COBRE
    c, l = math.floor(desvio / 2 + 2.5), math.floor((29.2 - alto) / 2)
    if 0 <= c < 5 and 0 <= l < 5 and RUNAS[n][l][c] == '#': return BRILHO if l < 3 else OURO
    if abs(math.hypot(abs(desvio) - 12.3, alto - 21.2)) < 1.3: return MANA_CLARA   # um ponto de mana entre as runas
    return None
def clarao(x, y):
    r, _, desvio, _ = polar(x, y, DENTES)
    f = math.exp(-((r - 28) / 8.5) ** 2) * (.8 + .2 * math.cos(desvio / r * 24)) * min(1, max(0, (47 - r) / 9))
    return BRILHO + (round(f * 200),) if f > .02 else None
def png(arq, L, A, px):
    ponto = lambda c: bytes(4) if c is None else bytes(c) if len(c) == 4 else bytes(c) + b'\xff'
    bruto = b''.join(b'\0' + b''.join(ponto(px.get((x, y))) for x in range(L)) for y in range(A))
    bloco = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    open(arq, 'wb').write(b'\x89PNG\r\n\x1a\n' + bloco(b'IHDR', struct.pack('>2I5B', L, A, 8, 6, 0, 0, 0)) + bloco(b'IDAT', zlib.compress(bruto, 9)) + bloco(b'IEND', b''))
def cola(folha, px, celula, cx, cy, meio, giro, alfa):
    """Desenha uma célula da textura girada (sentido do relógio) na folha, como o jogo faz."""
    s, c = math.sin(math.radians(giro)), math.cos(math.radians(giro)); alcance = int(meio * 1.42) + 1
    for y in range(-alcance, alcance):
        for x in range(-alcance, alcance):
            u, v = math.floor(((x * c + y * s) / meio + 1) * N / 2), math.floor(((-x * s + y * c) / meio + 1) * N / 2)
            p = px.get((celula * N + u, v)) if 0 <= u < N and 0 <= v < N else None
            fundo = folha.get((cx + x, cy + y))
            if p and fundo:
                a = alfa * (p[3] / 255 if len(p) == 4 else 1); folha[cx + x, cy + y] = tuple(round(q * a + w * (1 - a)) for q, w in zip(p, fundo))
def boneco(folha, cx, cy, z):
    """Silhueta de jogador, com z pontos por pixel da skin e o topo da cabeça em cy."""
    for x0, y0, l, a, c in ((-4, 0, 8, 8, (178, 132, 104)), (-4, 8, 8, 12, (70, 92, 128)), (-8, 8, 4, 12, (160, 118, 92)), (4, 8, 4, 12, (160, 118, 92))):
        for y in range(y0 * z, (y0 + a) * z):
            for x in range(x0 * z, (x0 + l) * z): folha[cx + x, cy + y] = c
if __name__ == '__main__':
    os.makedirs(D, exist_ok=True)
    px = {(x + i * N, y): f(x, y) for i, f in enumerate((ferro, runas, clarao)) for y in range(N) for x in range(N)}
    png(f'{D}/anel_da_adaptacao.png', 3 * N, N, px)
    if len(sys.argv) > 1:
        z = 5; bloco = 16 * z; L, A = 1300, 660; folha = {(x, y): (58, 74, 66) if y < 330 else (34, 36, 48) for x in range(L) for y in range(A)}
        # opacidade, giro e tamanho em cinco momentos: surge, parado, passa do ponto, assenta, some
        for i, (alfa, giro, tam) in enumerate(((.4, 0, .75), (1, 0, 1), (1, 33, 1), (1, 30, 1), (.35, 30, 1))):
            for cy, k in ((130, 1), (480, 1.45)):
                cx = 130 + i * 260; meio = .75 * bloco * k * tam
                if k > 1 and i: cola(folha, px, 2, cx, cy, meio * (1 + i * .16), 0, 1 - i * .22)
                cola(folha, px, 0, cx, cy, meio, giro, alfa); cola(folha, px, 1, cx, cy, meio, -giro, alfa)
                boneco(folha, cx, cy + round(.1 * bloco), z)
        png(sys.argv[1], L, A, folha)
    print('anel pronto')
