"""Desenha a pele do guarda imperial, aprovada: elmo fechado de ferro escuro com viseira de mana, couraça com núcleo de cristal, tabardo roxo e latão."""
import os
from pincel import png
DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../bridge/src/main/resources/assets/soberania_bridge/textures/entity/npc/')
def pintar(px, x, y, w, h, cor):
    for j in range(h):
        for i in range(w):
            k = 1 - .10 * ((i * 7 + j * 13) % 3) / 2
            px[(y + j) * 64 + x + i] = tuple(int(c * k) for c in cor) + (255,)
LATAO = (201, 152, 62)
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
png(DIR + 'guarda_imperial.png', g)
