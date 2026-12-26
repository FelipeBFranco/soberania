"""Desenha as skins do Otto Rendel e do Lúcio Arcano a partir das skins próprias da guilda e do alquimista. Uso: python3 tools/capital/skins_da_corte.py"""
import colorsys, os, struct, sys, zlib
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import comum
DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../bridge/src/main/resources/assets/soberania_bridge/textures/entity/npc/')

def ler(nome): return list(comum.ler_png(open(DIR + nome + '.png', 'rb').read())[2])
def gravar(nome, px):
    linhas = b''.join(b'\0' + b''.join(bytes(p) for p in px[y * 64:(y + 1) * 64]) for y in range(64))
    ch = lambda t, c: struct.pack('>I', len(c)) + t + c + struct.pack('>I', zlib.crc32(t + c))
    open(DIR + nome + '.png', 'wb').write(b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', 64, 64, 8, 6, 0, 0, 0)) + ch(b'IDAT', zlib.compress(linhas, 9)) + ch(b'IEND', b''))
def tingir(px, de, ate, matiz, sat, brilho, onde=lambda x, y: True):
    """Troca a cor dos pixels cuja matiz está entre de e ate (graus), guardando o claro e escuro do desenho."""
    for i, (r, g, b, a) in enumerate(px):
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        if a and s > .25 and de <= h * 360 <= ate and onde(i % 64, i // 64):
            px[i] = tuple(round(c * 255) for c in colorsys.hsv_to_rgb(matiz / 360, sat, min(1, v * brilho))) + (a,)
def pintar(px, x, y, w, h, cor):
    for j in range(h):
        for i in range(w):
            k = 1 - .10 * ((i * 7 + j * 13) % 3) / 2
            px[(y + j) * 64 + x + i] = tuple(int(c * k) for c in cor) + (255,)

LATAO, LENTE, COURO = (201, 152, 62), (126, 205, 214), (74, 48, 30)
cabeca = lambda x, y: y < 16
corpo = lambda x, y: y >= 16

otto = ler('guilda')
tingir(otto, 80, 170, 24, .50, 1.05, corpo)                         # túnica verde vira couro
tingir(otto, 5, 24, 30, .08, 1.05, lambda x, y: cabeca(x, y) and (y < 11 or not 8 <= x < 16))   # cabelo ruivo vira grisalho
for i, (r, g, b, a) in enumerate(otto):                              # as mechas do rosto também
    if i // 64 < 16 and a and r and (r - b) / r > .68: otto[i] = tuple(round(max(r, g, b) * k) for k in (1, .97, .92)) + (a,)
pintar(otto, 32, 9, 32, 2, COURO)                                   # correia dos óculos, em volta da cabeça
for x in (40, 45): pintar(otto, x, 8, 3, 3, LATAO); pintar(otto, x + 1, 9, 1, 1, LENTE)
pintar(otto, 23, 21, 1, 7, LATAO)                                   # botões de latão
gravar('engenheiro', otto)

lucio = ler('alquimista')
tingir(lucio, 90, 175, 46, .62, 1.0)                                # faixa verde vira dourada
tingir(lucio, 240, 300, 216, .72, 1.25, lambda x, y: not (y == 12 and 8 <= x < 16))   # roxo vira azul profundo
pintar(lucio, 8, 14, 8, 2, (214, 214, 220)); pintar(lucio, 9, 13, 6, 1, (198, 198, 206)); pintar(lucio, 11, 14, 2, 1, (150, 96, 84))
pintar(lucio, 22, 36, 4, 4, (208, 208, 216)); pintar(lucio, 23, 40, 2, 2, (198, 198, 206))      # barba comprida sobre o peito
gravar('mago_da_corte', lucio)
