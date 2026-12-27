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

# guarda imperial: desenhado do zero. Elmo fechado de ferro escuro com viseira de mana, couraça com núcleo de cristal, tabardo roxo e latão
FERRO, ACO, SOMBRA, ROXO, ROXOE, MANA, LUZ = (58, 60, 70), (84, 88, 100), (36, 37, 45), (104, 44, 150), (74, 30, 112), (190, 96, 246), (244, 214, 255)
g = [(0, 0, 0, 0)] * 4096
CAIXAS = {'cabeca': (0, 0, 8, 8, 8), 'elmo': (32, 0, 8, 8, 8), 'corpo': (16, 16, 8, 12, 4), 'tabardo': (16, 32, 8, 12, 4), 'braco_d': (40, 16, 4, 12, 4), 'ombro_d': (40, 32, 4, 12, 4),
          'braco_e': (32, 48, 4, 12, 4), 'ombro_e': (48, 48, 4, 12, 4), 'perna_d': (0, 16, 4, 12, 4), 'greva_d': (0, 32, 4, 12, 4), 'perna_e': (16, 48, 4, 12, 4), 'greva_e': (0, 48, 4, 12, 4)}
def lado(parte, face):
    u, v, l, a, f = CAIXAS[parte]
    return {'cima': (u + f, v, l, f), 'baixo': (u + f + l, v, l, f), 'dir': (u, v + f, f, a), 'frente': (u + f, v + f, l, a), 'esq': (u + f + l, v + f, f, a), 'tras': (u + 2 * f + l, v + f, l, a)}[face]
def faces(parte, x, y, w, h, cor, quais=('frente', 'dir', 'esq', 'tras')):
    for q in quais:
        X, Y, l, a = lado(parte, q); k = {'frente': 1, 'cima': 1.08, 'dir': .9, 'esq': .9, 'tras': .84, 'baixo': .7}[q]
        x0 = max(0, x); pintar(g, X + x0, Y + y, min(w, l - x0), min(h, a - y), tuple(min(255, c * k) for c in cor))
def toda(parte, cor): faces(parte, 0, 0, 9, 99, cor, ('frente', 'dir', 'esq', 'tras', 'cima', 'baixo'))
toda('cabeca', SOMBRA); faces('cabeca', 1, 3, 6, 2, MANA, ('frente',)); faces('cabeca', 2, 3, 1, 1, LUZ, ('frente',)); faces('cabeca', 5, 3, 1, 1, LUZ, ('frente',))
faces('elmo', 0, 0, 8, 8, ACO); faces('elmo', 0, 0, 8, 8, ACO, ('cima',)); faces('elmo', 0, 7, 8, 1, LATAO); faces('elmo', 0, 2, 8, 1, FERRO); faces('elmo', 3, 0, 2, 3, LATAO, ('frente',)); faces('elmo', 3, 0, 2, 8, ROXO, ('cima',)); faces('elmo', 3, 0, 2, 7, ROXO, ('tras',))
X, Y, _, _ = lado('elmo', 'frente')
for x in range(1, 7):
    for y in (3, 4): g[(Y + y) * 64 + X + x] = (0, 0, 0, 0)                    # abertura da viseira
for x in (2, 5): pintar(g, X + x, Y + 5, 1, 2, SOMBRA)                          # respiros
pintar(g, X + 3, Y + 4, 2, 3, LATAO)
toda('corpo', FERRO); faces('corpo', 0, 0, 8, 1, LATAO); faces('corpo', 1, 1, 6, 5, ACO, ('frente', 'tras')); faces('corpo', 0, 8, 8, 1, LATAO); faces('corpo', 0, 9, 8, 3, SOMBRA)
faces('corpo', 2, 2, 4, 4, LATAO, ('frente',)); faces('corpo', 3, 3, 2, 2, MANA, ('frente',)); faces('corpo', 3, 3, 1, 1, LUZ, ('frente',))
faces('tabardo', 2, 6, 4, 6, ROXO, ('frente',)); faces('tabardo', 2, 6, 1, 6, LATAO, ('frente',)); faces('tabardo', 5, 6, 1, 6, LATAO, ('frente',)); faces('tabardo', 0, 1, 8, 11, ROXO, ('tras',)); faces('tabardo', 0, 11, 8, 1, LATAO, ('tras',)); faces('tabardo', 3, 4, 2, 2, LATAO, ('tras',))
for m, n, p, q in (('braco_d', 'ombro_d', 'perna_d', 'greva_d'), ('braco_e', 'ombro_e', 'perna_e', 'greva_e')):
    toda(m, SOMBRA); faces(m, 0, 4, 4, 1, ROXOE); faces(m, 0, 7, 4, 5, ACO); faces(m, 0, 7, 4, 1, LATAO); faces(m, 0, 11, 4, 1, FERRO)
    faces(n, 0, 0, 4, 4, ACO); faces(n, 0, 0, 4, 4, ACO, ('cima',)); faces(n, 0, 3, 4, 1, LATAO); faces(n, 1, 1, 2, 1, MANA)
    toda(p, SOMBRA); faces(p, 0, 0, 4, 4, ROXOE); faces(p, 0, 5, 4, 7, FERRO); faces(p, 1, 5, 2, 2, LATAO, ('frente',)); faces(p, 0, 10, 4, 2, ACO)
    faces(q, 0, 0, 4, 5, ROXO, ('tras',)); faces(q, 0, 4, 4, 1, LATAO, ('tras',)); faces(q, 0, 9, 4, 1, LATAO)
gravar('guarda_imperial', g)
