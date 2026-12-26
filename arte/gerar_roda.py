"""Roda do dharma da Adaptabilidade: a textura do modelo e o clarão, só com a biblioteca padrão. Uso: python -I arte/gerar_roda.py

As caixas são as de DharmaWheelModel.java: canto na textura, largura, altura e fundo.
"""
import math, os, struct, zlib
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
D = os.path.join(RAIZ, 'bridge/src/main/resources/assets/soberania_bridge/textures/entity')
cor = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
TONS = [cor(h) for h in ('4e3414', '7d5820', 'ab8032', 'cfa548', 'ecd07c')]   # dourado envelhecido, do fundo dos sulcos ao friso
def ruido(x, y, n): return ((x * 73856093 ^ y * 19349663 ^ n * 83492791) >> 5) % 100 / 100
def caixa(px, u, v, l, a, f, topo, lado):
    """Pinta as seis faces abertas de uma caixa: topo e base em cima, os quatro lados embaixo. topo(x, z) e lado(x, y) dizem o tom."""
    L, A, F = math.ceil(l), math.ceil(a), math.ceil(f)
    for y in range(F + A):
        for x in range(2 * (L + F)):
            t = topo((x - F) % L, y) if y < F else lado(x, y - F)
            r = ruido(u + x, v + y, 7); t += (r > .86) - (r < .12)   # pátina
            px[u + x, v + y] = TONS[max(0, min(4, t))]
def textura():
    px = {}
    caixa(px, 0, 0, 2.8, 2, 2, lambda x, z: 3 if z == 0 else 1, lambda x, y: 3 if y == 0 else 2)          # aro
    caixa(px, 0, 7, 2.8, 2.3, 2, lambda x, z: 4 if x == 1 else 2, lambda x, y: (3, 2, 1)[y])              # emenda do aro com o raio
    caixa(px, 12, 0, 1, 1, 4.5, lambda x, z: 3 if z % 2 else 2, lambda x, y: 2)                           # raio
    caixa(px, 24, 0, 3, 3, 3, lambda x, z: 2 if x == z == 1 else 3, lambda x, y: (3, 1, 2)[y])            # cubo
    caixa(px, 36, 0, 2, 4.5, 2, lambda x, z: 4, lambda x, y: 3)                                           # pino do cubo
    caixa(px, 12, 7, 1, 1, .5, lambda x, z: 1, lambda x, y: 1)                                            # colo da ponta
    caixa(px, 24, 7, 2, 2, 1.25, lambda x, z: 3 + (z == 0), lambda x, y: 3 - y)                           # ponta
    caixa(px, 36, 7, 1, 1, .75, lambda x, z: 4, lambda x, y: 4)                                           # bico
    return px
def clarao(n):
    """É somado à imagem do jogo: preto não aparece, e o brilho está na própria cor."""
    px = {}
    for y in range(n):
        for x in range(n):
            dx, dy = (x + .5) / n * 2 - 1, (y + .5) / n * 2 - 1; r = math.hypot(dx, dy)
            raios = .55 + .45 * abs(math.cos(4 * math.atan2(dy, dx))) ** 6   # um para cada raio da roda
            f = (.75 * math.exp(-(r / .3) ** 2) + .6 * math.exp(-(r / .55) ** 2) * raios) * max(0, 1 - r) ** .7
            px[x, y] = tuple(min(255, round(c * f)) for c in cor('ffd070'))
    return px
def png(arq, L, A, px):
    bruto = b''.join(b'\0' + b''.join(bytes(px.get((x, y), (0, 0, 0))) + (b'\xff' if (x, y) in px else b'\0') for x in range(L)) for y in range(A))
    bloco = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    open(arq, 'wb').write(b'\x89PNG\r\n\x1a\n' + bloco(b'IHDR', struct.pack('>2I5B', L, A, 8, 6, 0, 0, 0)) + bloco(b'IDAT', zlib.compress(bruto, 9)) + bloco(b'IEND', b''))
if __name__ == '__main__':
    os.makedirs(D, exist_ok=True)
    png(f'{D}/roda_do_dharma.png', 64, 16, textura()); png(f'{D}/clarao_da_roda.png', 64, 64, clarao(64))
    print('roda pronta')
