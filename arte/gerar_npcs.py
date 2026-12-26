"""Roupas (skins 64×64) dos habitantes da capital, só com a biblioteca padrão. Uso: python -I arte/gerar_npcs.py [folha.png]

Com um nome de arquivo, grava também uma folha de conferência com frente e costas de todos.
"""
import os, struct, sys, zlib
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
D = os.path.join(RAIZ, 'bridge/src/main/resources/assets/soberania_bridge/textures/entity/npc')
# canto (u, v) da caixa, largura, altura e fundo de cada parte do corpo; a segunda camada fica por cima da primeira
PARTES = {'cabeca': (0, 0, 8, 8, 8), 'chapeu': (32, 0, 8, 8, 8), 'corpo': (16, 16, 8, 12, 4), 'casaco': (16, 32, 8, 12, 4), 'braco_d': (40, 16, 4, 12, 4), 'manga_d': (40, 32, 4, 12, 4),
          'braco_e': (32, 48, 4, 12, 4), 'manga_e': (48, 48, 4, 12, 4), 'perna_d': (0, 16, 4, 12, 4), 'calca_d': (0, 32, 4, 12, 4), 'perna_e': (16, 48, 4, 12, 4), 'calca_e': (0, 48, 4, 12, 4)}
cor = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def tom(c, f): return tuple(max(0, min(255, round(v * f))) for v in c)
def ruido(x, y, n): return ((x * 73856093 ^ y * 19349663 ^ n * 83492791) >> 5) % 100 / 100
class Skin:
    def __init__(s, n): s.p = {}; s.n = n
    def face(s, parte, lado):
        u, v, l, a, f = PARTES[parte]
        return {'cima': (u + f, v, l, f), 'baixo': (u + f + l, v, l, f), 'dir': (u, v + f, f, a), 'frente': (u + f, v + f, l, a), 'esq': (u + f + l, v + f, f, a), 'tras': (u + 2 * f + l, v + f, l, a)}[lado]
    def ponto(s, parte, lado, x, y, c, f=1.0):
        X, Y, l, a = s.face(parte, lado)
        if 0 <= x < l and 0 <= y < a: s.p[X + x, Y + y] = tom(c, f * (0.94 + 0.12 * ruido(X + x, Y + y, s.n)))
    def caixa(s, parte, c, y0=0, y1=99, tampas=True):
        for lado, luz in ('frente', 1.0), ('dir', .9), ('esq', .9), ('tras', .86):
            _, _, l, a = s.face(parte, lado)
            for y in range(y0, min(y1, a)):
                for x in range(l): s.ponto(parte, lado, x, y, c, luz * (1.04 - .16 * y / a) * (.93 if x in (0, l - 1) else 1))
        if tampas:
            for lado, luz in ('cima', 1.05), ('baixo', .75):
                _, _, l, a = s.face(parte, lado)
                for y in range(a):
                    for x in range(l): s.ponto(parte, lado, x, y, c, luz)
def linha(y, passos, fundo):
    for dx, c in passos: yield y, dx, c
def skin(n, pele, cabelo, olhos, tunica, calca, bota, cinto=None, barba=0, longo=False, careca=False, avental=None, gola=None, coroa=False, elmo=None, capuz=None, faixa=None, manga=None, manto=None, chapeu=None, saia=False, bigode=False):
    s = Skin(n); P, C, T, K, B = map(cor, (pele, cabelo, tunica, calca, bota))
    s.caixa('cabeca', P)
    if not careca:
        for x in range(8):
            for y in range(8): s.ponto('cabeca', 'cima', x, y, C)
            for y in range(8 if longo else 6): s.ponto('cabeca', 'tras', x, y, C, .9)
            s.ponto('cabeca', 'frente', x, 0, C); 
            if x in (0, 1, 6, 7) or n % 2 and x < 5: s.ponto('cabeca', 'frente', x, 1, C)
        for y in range(1, 7 if longo else 4): s.ponto('cabeca', 'frente', 0, y, C); s.ponto('cabeca', 'frente', 7, y, C)
        for lado in 'dir', 'esq':
            for x in range(8):
                tras = x if lado == 'esq' else 7 - x
                for y in range(8 if longo else 3 + (tras > 3) * 2): s.ponto('cabeca', lado, x, y, C, .92)
    sob = tom(C if not careca else P, .75); branco = (240, 240, 236); iris = cor(olhos)
    for x in 1, 2, 5, 6: s.ponto('cabeca', 'frente', x, 3, sob)
    for x, c in (1, branco), (2, iris), (5, iris), (6, branco): s.ponto('cabeca', 'frente', x, 4, c)
    for x in 3, 4: s.ponto('cabeca', 'frente', x, 5, P, .86); s.ponto('cabeca', 'frente', x, 6, tom(P, .72))
    if barba:
        for y in range(8 - barba, 8):
            for x in range(8):
                if y == 5 and 2 <= x <= 5 or y == 6 and 3 <= x <= 4: continue
                s.ponto('cabeca', 'frente', x, y, C, .95)
        for lado in 'dir', 'esq':
            for x in range(4):
                for y in range(5, 8): s.ponto('cabeca', lado, 7 - x if lado == 'dir' else x, y, C, .9)
        for x in range(8): s.ponto('cabeca', 'baixo', x, 7, C, .8)
        if barba > 3:
            for y in range(3):
                for x in range(1 + y // 2, 7 - y // 2): s.ponto('casaco', 'frente', x, y, C, .95)
    if bigode:
        for x in 2, 3, 4, 5: s.ponto('cabeca', 'frente', x, 5, C)
    s.caixa('corpo', T); M = cor(manga) if manga else T
    for b in 'braco_d', 'braco_e': s.caixa(b, M, 0, 10); s.caixa(b, P, 10, 12, False); [s.ponto(b, 'baixo', x, y, P, .8) for x in range(4) for y in range(4)]
    for b in 'perna_d', 'perna_e': s.caixa(b, T if saia else K, 0, 8 if not saia else 10); s.caixa(b, B, 8 if not saia else 10, 12, False); [s.ponto(b, 'baixo', x, y, B, .7) for x in range(4) for y in range(4)]
    def volta(parte, y, c, f=1.0):
        for lado in 'frente', 'dir', 'esq', 'tras':
            for x in range(s.face(parte, lado)[2]): s.ponto(parte, lado, x, y, cor(c), f)
    if cinto: volta('corpo', 8, cinto); s.ponto('corpo', 'frente', 3, 8, (222, 184, 72)); s.ponto('corpo', 'frente', 4, 8, (222, 184, 72))
    if gola:
        for lado in 'frente', 'tras':
            for x in range(8):
                for y in range(2 if x in (0, 1, 6, 7) else 1): s.ponto('corpo', lado, x, y, cor(gola))
        for b in 'braco_d', 'braco_e': volta(b, 9, gola)
    if faixa:
        for y in range(12):
            for x in 3, 4: s.ponto('corpo', 'frente', x, y, cor(faixa))
    if avental:
        for y in range(2, 12):
            for x in range(1, 7): s.ponto('casaco', 'frente', x, y, cor(avental), 1 - .02 * y)
        for x in 1, 6: s.ponto('casaco', 'frente', x, 0, cor(avental), .85); s.ponto('casaco', 'frente', x, 1, cor(avental), .85)
        for p, x0 in ('calca_d', 1), ('calca_e', 0):
            for y in range(5):
                for x in range(3): s.ponto(p, 'frente', x0 + x, y, cor(avental), .9)
    if manto:
        s.caixa('casaco', cor(manto), tampas=False)
        for x in range(2, 6):
            for y in range(12): s.p.pop((PARTES['casaco'][0] + 4 + x, PARTES['casaco'][1] + 4 + y), None)
        for x in 1, 6:
            for y in range(12): s.ponto('casaco', 'frente', x, y, (238, 232, 220))
        for b in 'manga_d', 'manga_e': s.caixa(b, cor(manto), 0, 4); volta(b, 4, 'eee8dc')
        for p in 'calca_d', 'calca_e':
            for lado in ('tras', 'dir') if p == 'calca_d' else ('tras', 'esq'):
                for y in range(9):
                    for x in range(4): s.ponto(p, lado, x, y, cor(manto) if y < 8 else (238, 232, 220), .9)
    if coroa:
        O = (232, 190, 62)
        for lado in 'frente', 'dir', 'esq', 'tras':
            for x in range(8):
                for y in range(3):
                    if y or x % 2 == 0: s.ponto('chapeu', lado, x, y, O if y < 2 else tom(O, .82))
            s.ponto('chapeu', lado, 2, 1, (196, 40, 52)); s.ponto('chapeu', lado, 5, 1, (54, 96, 200))
    if elmo:
        E = cor(elmo); s.caixa('chapeu', E, 0, 3)
        for lado in 'dir', 'esq', 'tras':
            for x in range(8):
                for y in range(3, 7): 
                    if lado == 'tras' or (x if lado == 'esq' else 7 - x) > 1: s.ponto('chapeu', lado, x, y, E, .85)
        for y in 3, 4: s.ponto('chapeu', 'frente', 0, y, E); s.ponto('chapeu', 'frente', 7, y, E)
    if capuz or chapeu:
        H = cor(capuz or chapeu); s.caixa('chapeu', H, 0, 2)
        for lado in 'dir', 'esq', 'tras':
            for x in range(8):
                for y in range(2, 8 if capuz else 3): s.ponto('chapeu', lado, x, y, H, .85)
        for y in range(2, 8 if capuz else 2): s.ponto('chapeu', 'frente', 0, y, H, .9); s.ponto('chapeu', 'frente', 7, y, H, .9)
        for x in range(8 if chapeu else 0): s.ponto('chapeu', 'frente', x, 2, H, .7)
        for lado in 'baixo',:
            for x in range(8):
                for y in range(8): s.p.pop((32 + 16 + x, y), None)
    return s
QUEM = {
    'rei': dict(pele='e2b48c', cabelo='cfcac0', olhos='3c5a8c', tunica='7a1f2b', calca='3a2a26', bota='4a2f1c', cinto='5a3a1a', barba=4, coroa=True, manto='8c1c30', faixa='d8b24a'),
    'capitao': dict(pele='a8714a', cabelo='2a1a14', olhos='3a2a18', tunica='5d6672', calca='34414f', bota='26221f', cinto='3a2a1a', longo=True, elmo='9aa4b0', gola='2f5a8c', manga='7c8794'),
    'guilda': dict(pele='d8a47c', cabelo='8c3a1c', olhos='2f7a4a', tunica='2f5a40', calca='3a3026', bota='3a2a1c', cinto='7a5a2a', longo=True, gola='d8c48c', saia=True),
    'cambista': dict(pele='efc8a0', cabelo='4a3018', olhos='4a3a1a', tunica='5a3a78', calca='2c2436', bota='1f1a24', cinto='c89a3a', bigode=True, chapeu='3a2450', gola='d8b24a'),
    'ferreiro': dict(pele='8c5a3a', cabelo='1f1612', olhos='2a1c12', tunica='6e6256', calca='3c342e', bota='2a2420', avental='5a3a22', longo=True, manga='8c5a3a'),
    'padeiro': dict(pele='f0c8a4', cabelo='e6e2da', olhos='4a6a8c', tunica='c8a878', calca='6a5238', bota='4a3624', avental='f2eee4', barba=2, chapeu='f6f3ec'),
    'alquimista': dict(pele='c89a7c', cabelo='3a4a3a', olhos='6a3a9c', tunica='3a2a5a', calca='2a2040', bota='1c1626', capuz='4a3478', longo=True, faixa='7ac8a0', saia=True),
    'mercador_de_mapas': dict(pele='b8845c', cabelo='5a3c20', olhos='2a4a3a', tunica='8c6a3a', calca='4a4a34', bota='5a3a20', cinto='3a2614', barba=3, chapeu='5c6a3a', gola='c8b48c'),
    'sacerdote': dict(pele='e8bc98', cabelo='9a9088', olhos='5a4a3a', tunica='e8e2d2', calca='e0d8c4', bota='6a4a2c', cinto='8c6a3a', careca=True, faixa='c89a3a', saia=True),
    'taverneiro': dict(pele='e0a888', cabelo='b8622c', olhos='3a6a3a', tunica='8c3a34', calca='4a2c28', bota='3a241c', avental='e2d8c0', longo=True, manga='ecdcc4', saia=True),
    'emissario': dict(pele='caa07c', cabelo='1c1a22', olhos='7a2a2a', tunica='26364e', calca='1c2434', bota='14161e', cinto='a8a8b4', bigode=True, chapeu='1c2a40', gola='c8ccd8', faixa='a8a8b4'),
}
def png(arq, L, A, px):
    bruto = b''.join(b'\0' + b''.join(bytes(px.get((x, y), (0, 0, 0)) + (255 if (x, y) in px else 0,)) for x in range(L)) for y in range(A))
    bloco = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    open(arq, 'wb').write(b'\x89PNG\r\n\x1a\n' + bloco(b'IHDR', struct.pack('>2I5B', L, A, 8, 6, 0, 0, 0)) + bloco(b'IDAT', zlib.compress(bruto, 9)) + bloco(b'IEND', b''))
def vista(s, lado, ox, oy, folha, z):
    espelho = lado == 'tras'
    for cam in (('cabeca', 4, 0), ('corpo', 4, 8), ('braco_d', 0, 8), ('braco_e', 12, 8), ('perna_d', 4, 20), ('perna_e', 8, 20)), (('chapeu', 4, 0), ('casaco', 4, 8), ('manga_d', 0, 8), ('manga_e', 12, 8), ('calca_d', 4, 20), ('calca_e', 8, 20)):
        for parte, px, py in cam:
            X, Y, l, a = s.face(parte, lado)
            if espelho: px = 16 - px - l
            for y in range(a):
                for x in range(l):
                    c = s.p.get((X + x, Y + y))
                    if c: folha.update({(ox + (px + x) * z + i, oy + (py + y) * z + j): c for i in range(z) for j in range(z)})
if __name__ == '__main__':
    os.makedirs(D, exist_ok=True); folha = {(x, y): (96, 120, 96) for x in range(11 * 110) for y in range(430)}
    for n, (nome, k) in enumerate(QUEM.items()):
        s = skin(n, **k); png(f'{D}/{nome}.png', 64, 64, s.p); vista(s, 'frente', n * 110 + 7, 10, folha, 6); vista(s, 'tras', n * 110 + 7, 220, folha, 6)
    if len(sys.argv) > 1: png(sys.argv[1], 1210, 430, folha)
    print(len(QUEM), 'roupas')
