"""Ícone da habilidade única Domador das Sombras, 32 x 32, só com a biblioteca padrão. Uso: python -I arte/gerar_domador.py

Uma sombra encapuzada de olhos acesos, coroada, que sai da poça escura aos pés do dono, com outras duas atrás dela.
"""
import os, struct, zlib
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ALVO = os.path.join(RAIZ, 'bridge/src/main/resources/assets/soberania/textures/skill/unique/domador_das_sombras.png')
cor = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
MOLDURA, FUNDO = cor('0a0711'), [cor(h) for h in ('1a1030', '24163d', '331f57', '46297a')]   # do canto ao clarão atrás dela
CAPA = [cor(h) for h in ('08050e', '130c20', '21163a')]
FIO, OLHO, BRASA = cor('8a4fd8'), cor('f3e6ff'), cor('c79aff')
OURO = [cor(h) for h in ('8a5f1e', 'd9a441', 'ffe08a')]
# Meia largura da figura em cada linha, do topo do capuz à barra da capa.
FRENTE = {8: 1, 9: 2, 10: 3, 11: 4, 12: 4, 13: 5, 14: 5, 15: 5, 16: 5, 17: 5, 18: 6, 19: 7, 20: 8, 21: 8, 22: 9, 23: 9, 24: 9, 25: 10}
ATRAS = {13: 1, 14: 2, 15: 3, 16: 3, 17: 3, 18: 3, 19: 4, 20: 5, 21: 5, 22: 5, 23: 6, 24: 6, 25: 6}
def ruido(x, y, n): return ((x * 73856093 ^ y * 19349663 ^ n * 83492791) >> 5) % 100 / 100
def figura(px, cx, linhas, tons, fio):
    for y, m in linhas.items():
        for x in range(cx - m, cx + m):
            beira = x in (cx - m, cx + m - 1) or y == min(linhas)
            px[x, y] = fio if beira else tons[1 if (x + y) % 5 == 0 and y > 18 else 0]
def olhos(px, xs, y, claro, brasa):
    for x in xs: px[x, y] = claro; px[x, y + 1] = brasa
def icone():
    px = {}
    for y in range(1, 31):
        for x in range(1, 31):
            d = ((x - 15.5) ** 2 + (y - 14) ** 2) ** .5 + ruido(x, y, 3) * 2
            px[x, y] = FUNDO[3 if d < 7 else 2 if d < 11 else 1 if d < 15 else 0]
    for i in range(1, 31):
        for p in ((i, 0), (i, 31), (0, i), (31, i)): px[p] = MOLDURA
        for p in ((i, 1), (1, i)): px[p] = FUNDO[2]
    for cx in (7, 25):
        figura(px, cx, ATRAS, CAPA[1:], FUNDO[3]); olhos(px, (cx - 2, cx + 1), 17, BRASA, FIO)
    figura(px, 16, FRENTE, CAPA, FIO)
    for y in range(12, 18):
        for x in range(13, 19): px[x, y] = CAPA[0]
    olhos(px, (13, 14, 17, 18), 14, OLHO, BRASA)
    for x, y, t in ((12, 6, 2), (12, 7, 1), (15, 5, 2), (16, 5, 2), (15, 6, 1), (16, 6, 1), (19, 6, 2), (19, 7, 1)): px[x, y] = OURO[t]
    for x in range(12, 20): px[x, 8] = OURO[1 if x % 3 else 2]; px[x, 9] = OURO[0]
    for y, m in ((25, 9), (26, 13), (27, 14), (28, 13), (29, 9)):
        for x in range(16 - m, 16 + m): px[x, y] = CAPA[0] if y in (26, 27) else CAPA[1]
    for x in range(4, 28):
        if ruido(x, 1, 5) > .55: px[x, 26 if x % 2 else 28] = FIO
    return px
def png(arq, L, A, px):
    linhas = b''.join(b'\0' + b''.join(bytes((*px[x, y], 255)) if (x, y) in px else b'\0\0\0\0' for x in range(L)) for y in range(A))
    parte = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    os.makedirs(os.path.dirname(arq), exist_ok=True)
    with open(arq, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + parte(b'IHDR', struct.pack('>2I5B', L, A, 8, 6, 0, 0, 0)) + parte(b'IDAT', zlib.compress(linhas, 9)) + parte(b'IEND', b''))
if __name__ == '__main__': png(ALVO, 32, 32, icone())
