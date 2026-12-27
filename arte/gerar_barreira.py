"""Brilho de quem a barreira do reino desfaz: veios de energia em tons de cinza, sem emenda, só com a biblioteca padrão. Uso: python -I arte/gerar_barreira.py

A cor (roxo e dourado) vem do código, em Dissolve.java. Uma textura com cor própria mudaria o roxo.
"""
import math, os, random, struct, zlib
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
SAIDA = os.path.join(RAIZ, 'bridge/src/main/resources/assets/soberania_bridge/textures/entity/brilho_da_barreira.png')
N = 64
sorte = random.Random(257337)
PONTOS = [(sorte.random() * N, sorte.random() * N) for _ in range(22)]


def tom(x, y):
    """Os veios correm na divisa entre as células de cada ponto."""
    perto = sorted(math.hypot(min(abs(x - a), N - abs(x - a)), min(abs(y - b), N - abs(y - b))) for a, b in PONTOS)
    borda = perto[1] - perto[0]
    return 255 if borda < 1 else 195 if borda < 2.2 else 155 if borda < 4 else 130


linhas = b''.join(b'\0' + b''.join(bytes((t, t, t, 255)) for t in (tom(x + .5, y + .5) for x in range(N))) for y in range(N))
pedaco = lambda nome, dados: struct.pack('>I', len(dados)) + nome + dados + struct.pack('>I', zlib.crc32(nome + dados))
with open(SAIDA, 'wb') as f:
    f.write(b'\x89PNG\r\n\x1a\n' + pedaco(b'IHDR', struct.pack('>IIBBBBB', N, N, 8, 6, 0, 0, 0)) + pedaco(b'IDAT', zlib.compress(linhas, 9)) + pedaco(b'IEND', b''))
