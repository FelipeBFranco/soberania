"""Círculo mágico da passagem para o Império, em tons de cinza, só com a biblioteca padrão. Uso: python -I arte/gerar_circulo.py

Quatro peças de 128 numa folha de 256: o anel de runas, a estrela, a coroa e a faixa lisa. Cada uma gira e acende por conta própria, e a cor
(roxo e dourado) vem do código, em PassageScenes.java.
"""
import math, os, struct, zlib
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
SAIDA = os.path.join(RAIZ, 'bridge/src/main/resources/assets/soberania_bridge/textures/entity/circulo_do_imperio.png')
P = 128
# As runas são nossas: traços numa caixa de -1 a 1, de pé para quem está no centro.
RUNAS = [[(0, -1, 0, 1), (0, 1, .7, .3), (0, .2, .7, -.5)], [(0, -1, 0, 1), (0, .9, -.7, .3), (0, .9, .7, .3), (0, -.1, -.7, -.7)], [(-.7, 0, 0, 1), (0, 1, .7, 0), (.7, 0, 0, -1), (0, -1, -.7, 0)],
         [(0, -1, 0, 1), (-.7, .5, .7, .5), (-.5, -.4, .5, -.4)], [(-.7, 1, 0, .1), (.7, 1, 0, .1), (0, .1, 0, -1)], [(-.6, -1, 0, 1), (0, 1, .6, -1), (-.3, -.1, .9, -.1)],
         [(-.6, 1, .6, 1), (.6, 1, -.6, -1), (-.6, -1, .6, -1), (.6, -1, -.6, 1)], [(-.6, -1, -.6, .4), (-.6, .4, 0, 1), (0, 1, .6, .4), (.6, .4, .6, -1), (0, -.6, 0, .3)]]


def girar(x, y, a): return x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a)
def traco(x, y, t):
    ax, ay, bx, by = t; dx, dy = bx - ax, by - ay
    k = max(0, min(1, ((x - ax) * dx + (y - ay) * dy) / ((dx * dx + dy * dy) or 1)))
    return math.hypot(x - ax - k * dx, y - ay - k * dy)


def peca(aros, tracos, discos=()):
    """aros: (raio, meia espessura, força); tracos: (x0, y0, x1, y1, meia espessura, força); discos: (x, y, raio). Devolve a luz de cada ponto, de 0 a 1."""
    quadro = [[0] * P for _ in range(P)]
    borda = 1.1 / P
    def luz(d, meia, forca): return forca * max(max(0, min(1, (meia - d) / borda + .5)), .34 * max(0, 1 - max(0, d - meia) / .05) ** 2)
    for j in range(P):
        for i in range(P):
            x, y = (i + .5) / P * 2 - 1, 1 - (j + .5) / P * 2
            r = math.hypot(x, y); v = 0
            for raio, meia, forca in aros: v = max(v, luz(abs(r - raio), meia, forca))
            for t in tracos:
                if min(t[0], t[2]) - .08 < x < max(t[0], t[2]) + .08 and min(t[1], t[3]) - .08 < y < max(t[1], t[3]) + .08: v = max(v, luz(traco(x, y, t[:4]), t[4], t[5]))
            for a, b, raio in discos: v = max(v, luz(math.hypot(x - a, y - b) - raio, 0, 1))
            quadro[j][i] = v if r < .995 else 0
    return quadro


def anel():
    tracos = []
    for n in range(20):
        a = n * math.tau / 20
        for x0, y0, x1, y1 in RUNAS[n * 3 % len(RUNAS)]:
            (p, q), (s, t) = girar(x0 * .042, .815 + y0 * .055, -a), girar(x1 * .042, .815 + y1 * .055, -a)
            tracos.append((p, q, s, t, .0085, 1))
    return peca([(.945, .013, 1), (.905, .006, .7), (.72, .009, .9)], tracos)


def estrela():
    v = [(math.sin(k * math.tau / 8) * .82, math.cos(k * math.tau / 8) * .82) for k in range(8)]
    linhas = [(*v[k], *v[(k + 3) % 8], .0095, .95) for k in range(8)]
    raios = [(math.sin(a) * .28, math.cos(a) * .28, math.sin(a) * .20, math.cos(a) * .20, .007, .8) for a in (math.tau * (k + .5) / 8 for k in range(8))]
    return peca([(.94, .008, .8), (.29, .009, 1), (.12, .007, .8)], linhas + raios, [(x, y, .035) for x, y in v])


def coroa():
    base, alto = -.30, .34
    c = [(-.46, base), (.46, base), (.56, .22), (.24, -.02), (0, alto), (-.24, -.02), (-.56, .22)]
    linhas = [(*c[k], *c[(k + 1) % 7], .022, 1) for k in range(7)] + [(-.46, base - .13, .46, base - .13, .022, 1)]
    pontas = [(math.sin(a) * .74, math.cos(a) * .74, math.sin(a) * .88, math.cos(a) * .88, .014, .9) for a in (math.tau * k / 16 for k in range(16))]
    return peca([(.94, .018, 1), (.70, .010, .8)], linhas + pontas, [(-.56, .30, .05), (0, alto + .09, .06), (.56, .30, .05), (0, base + .16, .045)])


def faixa(): return peca([(.90, .035, 1)], [])


pecas = [anel(), estrela(), coroa(), faixa()]
linhas = b''
for j in range(2 * P):
    linhas += b'\0'
    for i in range(2 * P):
        v = pecas[j // P * 2 + i // P][j % P][i % P]
        t = round(205 + 50 * v) if v else 255
        linhas += bytes((t, t, t, round(255 * v)))
pedaco = lambda nome, dados: struct.pack('>I', len(dados)) + nome + dados + struct.pack('>I', zlib.crc32(nome + dados))
with open(SAIDA, 'wb') as f:
    f.write(b'\x89PNG\r\n\x1a\n' + pedaco(b'IHDR', struct.pack('>IIBBBBB', 2 * P, 2 * P, 8, 6, 0, 0, 0)) + pedaco(b'IDAT', zlib.compress(linhas, 9)) + pedaco(b'IEND', b''))
