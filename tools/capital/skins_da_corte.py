"""Desenha as peles dos moradores da capital: gente da Tecnocracia, metade oficina e metade magia. Ferro escuro, roxo e ouro para todos; cada ofício
traz a sua cor, as suas ferramentas e as suas runas. Tudo sai deste código: nenhuma pele de fora. O imperador e o guarda têm arquivo próprio.
Uso: python3 tools/capital/skins_da_corte.py [nome ...]   e depois folha_de_peles.py para ver."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pincel import Pele, Material, VOLTA, FACES, hexa, mistura
DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../bridge/src/main/resources/assets/soberania_bridge/textures/entity/npc/')

FERRO, ACO, NEGRO = Material('#474b5e', 'metal'), Material('#7d849a', 'metal'), Material('#2b2838', 'pano')
OURO, COBRE, LATAO = Material('#d0993a', 'metal'), Material('#b9683f', 'metal'), Material('#b58b45', 'metal')
ROXO, COURO, COUROE = Material('#5d2c8c', 'pano'), Material('#6b4630', 'couro'), Material('#3d2a26', 'couro')
MANA, BRASA, VERDE, AZUL, CIANO, ROSA, AMBAR, RUBRO = '#b762ff', '#ff8b3d', '#5dea9c', '#5cb4ff', '#62f0ea', '#ff86cf', '#ffd45c', '#ff5566'
BRANCO = Material('#dfdde8', 'pele', .8)
PELES = {'clara': '#eebf9f', 'rosada': '#e6ab8c', 'morena': '#c58a63', 'parda': '#a56c48', 'negra': '#74482f', 'retinta': '#553424', 'oliva': '#cfa274'}

# ---------- rosto ----------
class Gente(Pele):
    def __init__(s, semente, pele, olho, mulher=False, idade=0, boca=None):
        super().__init__(semente, mulher); s.m = Material(PELES[pele], 'pele', .9); s.mulher = mulher; s.toda('cabeca', s.m); m = s.m
        for f, o in (('dir', 3), ('esq', 4)): s.area('cabeca', f, o - 1 if f == 'dir' else o - 1, 4, 2, 2, m, .5); s.ponto('cabeca', f, o - 1 if f == 'dir' else o, 5, m, -1)     # orelhas
        rubor = Material(mistura(hexa(PELES[pele]), (216, 78, 84), .30), 'pele', .8); boca = Material(boca or mistura(hexa(PELES[pele]), (150, 40, 52), .55 if mulher else .38), 'pele', .8)
        for x in (1, 6): s.ponto('cabeca', 'frente', x, 5, rubor, .1)
        for x in (3, 4): s.ponto('cabeca', 'frente', x, 5, m, -.5 if x == 3 else -.9); s.ponto('cabeca', 'frente', x, 4, m, .5); s.ponto('cabeca', 'frente', x, 6, boca, .3)
        if not mulher: s.ponto('cabeca', 'frente', 2, 6, boca, .1); s.area('cabeca', 'frente', 0, 7, 8, 1, m, -.5)
        for x in (0, 7): s.ponto('cabeca', 'frente', x, 6, m, -.5); s.ponto('cabeca', 'frente', x, 7, m, -.9)
        for x, i in ((1, 2), (6, 5)): s.ponto('cabeca', 'frente', x, 4, BRANCO, .8); s.ponto('cabeca', 'frente', i, 4, Material(olho, 'pele'), 0)
        if idade:
            for x in (1, 2, 5, 6): s.ponto('cabeca', 'frente', x, 5, m, -.8 if x in (2, 5) else -.35)
            s.ponto('cabeca', 'frente', 2, 2, m, -.5); s.ponto('cabeca', 'frente', 5, 2, m, -.5)
        for q in ('braco_d', 'braco_e'): s.toda(q, m)
    def sobrancelha(s, m, forte=0):
        for x in (1, 2, 5, 6): s.ponto('cabeca', 'frente', x, 3, m, -.6 + forte)
    def cilios(s, m):
        for x in (1, 6): s.ponto('cabeca', 'frente', x, 3, m, -1.4)
        for x in (2, 5): s.ponto('cabeca', 'frente', x, 3, m, -.9)
    def barba(s, m, linhas, fora=0):
        s.desenho('cabeca', 'frente', 0, 8 - len(linhas), linhas, {'b': (m, 0), 'B': (m, .9), 'e': (m, -1)}, fora)
    def lados(s, d, l, y, a, m, dn=0, fora=0, parte='cabeca'):
        """Pinta os dois lados; d conta da frente para trás."""
        _, _, w, _ = s.face(parte, 'dir', fora); s.area(parte, 'dir', w - d - l, y, l, a, m, dn, fora); s.area(parte, 'esq', d, y, l, a, m, dn, fora)
    def casco(s, m, nuca=8, costeleta=5, franja=(), fora=0):
        """Cabelo rente: alto, nuca até a linha nuca, lado de trás inteiro e, na frente do rosto, a franja por letras."""
        s.area('cabeca', 'cima', 0, 0, 8, 8, m, 0, fora); s.area('cabeca', 'tras', 0, 0, 8, nuca, m, 0, fora)
        s.lados(0, 3, 0, costeleta, m, 0, fora); s.lados(3, 2, 0, 4, m, 0, fora); s.lados(5, 3, 0, nuca, m, 0, fora)
        s.desenho('cabeca', 'frente', 0, 0, franja, {'c': (m, 0), 'C': (m, 1), 'e': (m, -1)}, fora)
    def oculos(s, aro, lente, y=4, fora=1, correia=None):
        if correia: s.area('cabeca', 'frente', 0, y, 8, 1, correia, 0, fora); s.lados(0, 8, y, 1, correia, 0, fora); s.area('cabeca', 'tras', 0, y, 8, 1, correia, 0, fora)
        for x in (1, 5):
            s.area('cabeca', 'frente', x - (x == 5) * 0, y - 1, 2, 1, aro, .6, fora); s.area('cabeca', 'frente', x, y + 1, 2, 1, aro, -.6, fora)
            s.brilho('cabeca', 'frente', x, y, lente, .9, fora, .45); s.brilho('cabeca', 'frente', x + 1, y, lente, .75, fora)
        s.ponto('cabeca', 'frente', 0, y, aro, 0, fora); s.ponto('cabeca', 'frente', 7, y, aro, 0, fora); s.ponto('cabeca', 'frente', 3, y, aro, .4, fora); s.ponto('cabeca', 'frente', 4, y, aro, 0, fora)
    def implante(s, cor, lado='esq', metal=FERRO):
        """Placa na têmpora com uma runa acesa."""
        x = 0 if lado == 'esq' else 6
        s.area('cabeca', lado, x, 3, 2, 3, metal, .4); s.brilho('cabeca', lado, x + (lado == 'esq'), 4, cor, 1, 0, .2); s.ponto('cabeca', 'frente', 7 if lado == 'esq' else 0, 4, metal, .6)
    def olho_de_vidro(s, cor, lado=1):
        a, b = (6, 5) if lado else (1, 2); s.ponto('cabeca', 'frente', a, 4, FERRO, 0); s.brilho('cabeca', 'frente', b, 4, cor, 1, 0, .35)
        for x in (a, b): s.ponto('cabeca', 'frente', x, 3, FERRO, .4); s.ponto('cabeca', 'frente', x, 5, FERRO, -.5)
    def tatuagem(s, cor, pontos, forca=.8):
        for x, y in pontos: s.brilho('cabeca', 'frente', x, y, cor, forca)

    # ---------- roupa ----------
    def macacao(s, tronco, pernas, mangas=None, mao=None, manga=12):
        """Roupa de baixo. manga: até que linha do braço ela vai; o resto é mão ou luva."""
        s.toda('corpo', tronco)
        for q in ('perna_d', 'perna_e'): s.toda(q, pernas); s.area(q, 'esq' if q == 'perna_d' else 'dir', 0, 0, 4, 12, pernas, -.6)
        for q in ('braco_d', 'braco_e'):
            for f in VOLTA: s.area(q, f, 0, 0, 4, manga, mangas or tronco)
            s.area(q, 'cima', 0, 0, 4, 4, mangas or tronco)
            if mao: s.volta(q, manga, 12 - manga, mao); s.area(q, 'baixo', 0, 0, 4, 4, mao)
    def costura(s, cor, forca=.55):
        """Circuitos finos na roupa, de cima a baixo."""
        for y in (1, 2, 3): s.brilho('corpo', 'frente', 1, y, cor, forca); s.brilho('corpo', 'frente', 6, y, cor, forca)
        for q, f in (('perna_d', 'dir'), ('perna_e', 'esq')):
            for y in (2, 3, 4, 6): s.brilho(q, f, 2 if f == 'dir' else 1, y, cor, forca)
    def luvas(s, m, y=8, punho=None, cor=None):
        for q in ('braco_d', 'braco_e'):
            s.volta(q, y, 12 - y, m, 0, 0); s.area(q, 'baixo', 0, 0, 4, 4, m)
            s.volta(q, y, 1, punho or m, .7, 1); s.volta(q, y + 1, 1, punho or m, -.4, 1)
            if cor: s.brilho(q, 'dir' if q == 'braco_d' else 'esq', 1, y, cor, .9, 1); s.brilho(q, 'dir' if q == 'braco_d' else 'esq', 2, y, cor, .9, 1, .4)
    def botas(s, m, y=7, cano=None, sola=None, joelho=None):
        for q in ('perna_d', 'perna_e'):
            s.volta(q, y, 12 - y, m); s.area(q, 'baixo', 0, 0, 4, 4, m, -1); s.volta(q, y, 1, cano or m, .6, 1); s.volta(q, 11, 1, NEGRO, -.8)
            s.volta(q, 10, 1, m, .5, 1, ('frente',))
            if sola: [s.brilho(q, f, x, 11, sola, .7) for f, x in (('frente', 1), ('frente', 2), ('dir', 1), ('esq', 2))]
            if joelho: s.area(q, 'frente', 0, 4, 4, 2, joelho, .3, 1); s.ponto(q, 'frente', 1, 4, joelho, 1.4, 1)
    def cinto(s, m, fivela=OURO, y=9, bolsas=None, frascos=()):
        s.volta('corpo', y, 1, m, .3, 1); s.volta('corpo', y + 1, 1, m, -.8, 1)
        s.area('corpo', 'frente', 3, y, 2, 2, fivela, .6, 1); s.sombra('corpo', 'frente', 0, y + 2, 8, 1, .25)
        if bolsas:
            for x in (0, 6): s.area('corpo', 'frente', x, y, 2, 2, bolsas, .4 - (x > 0) * .3, 1); s.ponto('corpo', 'frente', x, y, bolsas, 1.2, 1)
            for f in ('dir', 'esq'): s.area('corpo', f, 1, y, 2, 2, bolsas, 0, 1)
        for x, cor in frascos: s.brilho('corpo', 'frente', x, y + 1, cor, .9, 1, .15); s.ponto('corpo', 'frente', x, y, ACO, .9, 1)
    def gola(s, m, borda=None, cor=None, aberta=True):
        s.volta('corpo', 0, 1, m, .8, 1)
        if aberta: s.apaga('corpo', 'frente', 3, 0, 2, 1)
        if borda: s.ponto('corpo', 'frente', 2, 0, borda, .9, 1); s.ponto('corpo', 'frente', 5, 0, borda, .3, 1); s.volta('corpo', 1, 1, borda, 0, 1, ('dir', 'esq', 'tras'))
        if cor: s.brilho('corpo', 'frente', 2, 1, cor, .9, 1); s.brilho('corpo', 'frente', 5, 1, cor, .9, 1)
    def casaco(s, m, borda, saia=8, abertura=2, mangas=9, cor=None, barra=None):
        """Sobretudo na camada de fora, aberto na frente, com aba até a altura saia das pernas."""
        a = abertura // 2
        for f in ('dir', 'esq', 'tras'): s.area('corpo', f, 0, 0, 8, 12, m, 0, 1)
        s.area('corpo', 'frente', 0, 0, 4 - a, 12, m, 0, 1); s.area('corpo', 'frente', 4 + a, 0, 4 - a, 12, m, 0, 1)
        for y in range(1, 12): s.ponto('corpo', 'frente', 3 - a, y, borda, .2, 1); s.ponto('corpo', 'frente', 4 + a, y, borda, -.3, 1); s.sombra('corpo', 'frente', 4 - a, y, 1, 1, .35); s.sombra('corpo', 'frente', 3 + a, y, 1, 1, .2)
        s.area('corpo', 'cima', 0, 0, 8, 4, m, 0, 1)
        for q in ('braco_d', 'braco_e'):
            if mangas: s.volta(q, 0, mangas, m, 0, 1); s.area(q, 'cima', 0, 0, 4, 4, m, 0, 1); s.volta(q, mangas - 1, 1, borda, .3, 1)
        for q in ('perna_d', 'perna_e'):
            for f in VOLTA: s.area(q, f, 0, 0, 4, saia, m, -.2, 1)
            dentro = (3, 2) if q == 'perna_d' else (0, 1)
            s.apaga(q, 'frente', dentro[0], 0, 1, saia)
            if abertura > 2: s.apaga(q, 'frente', dentro[1], 0, 1, saia)
            s.volta(q, saia - 1, 1, barra or borda, .1, 1)
            if saia > 0: s.apaga(q, 'frente', dentro[0], saia - 1, 1, 1)
        if cor:                                                                             # runas na barra e nas costas
            for f in ('dir', 'tras', 'esq'):
                for x in range(4):
                    if (x + (f == 'tras')) % 2 == 0: s.brilho('perna_d', f, x, saia - 2, cor, .75, 1); s.brilho('perna_e', f, 3 - x, saia - 2, cor, .75, 1)
    def colete(s, m, borda, a=8, fechado=True):
        for f in VOLTA: s.area('corpo', f, 0, 0, 8, a, m, 0, 1)
        s.volta('corpo', a - 1, 1, borda, 0, 1); s.area('corpo', 'cima', 0, 0, 8, 4, m, .2, 1)
        if fechado:
            for y in range(1, a - 1): s.ponto('corpo', 'frente', 4, y, m, -1.4, 1)
        else: s.apaga('corpo', 'frente', 3, 0, 2, a - 1)
    def peitoral(s, m, borda, cor, linhas=None):
        """Couraça curta com um cristal no meio."""
        for f in ('frente', 'tras'): s.area('corpo', f, 0, 0, 8, 6, m, 0, 1)
        s.lados(0, 4, 0, 5, m, -.2, 1, 'corpo')
        s.desenho('corpo', 'frente', 0, 0, linhas or ['oo.nn.oo', '.oommoo.', '..oglo..', '..oggo..', '.nnoonn.', 'oooooooo'],
                  {'o': (borda, .4), 'm': (m, 1), 'n': (m, -.8), 'g': (cor, 1), 'l': (cor, 1, .7)}, 1)
        s.area('corpo', 'tras', 0, 5, 8, 1, borda, 0, 1); s.area('corpo', 'tras', 3, 1, 2, 4, m, -1, 1)
        for y in (1, 2, 3): s.brilho('corpo', 'tras', 3, y, cor, .7, 1)
        s.sombra('corpo', 'frente', 0, 6, 8, 1, .3)
    def ombreiras(s, m, borda, cor=None, quais='de', a=3):
        for k in quais:
            q = 'braco_' + k; l = 'dir' if k == 'd' else 'esq'
            s.volta(q, 0, a, m, .3, 1); s.area(q, 'cima', 0, 0, 4, 4, m, .4, 1); s.volta(q, a, 1, borda, 0, 1); s.sombra(q, 'frente', 0, a + 1, 4, 1, .25)
            if cor: s.brilho(q, l, 1, 1, cor, 1, 1, .3); s.brilho(q, l, 2, 1, cor, .8, 1); s.brilho(q, 'frente', 1, 1, cor, .8, 1)
    def avental(s, m, borda, y0=3, saia=6, alca=COUROE):
        s.area('corpo', 'frente', 1, y0, 6, 12 - y0, m, .2, 1); s.area('corpo', 'frente', 1, y0, 6, 1, borda, .5, 1)
        s.lados(0, 2, 8, 4, m, -.2, 1, 'corpo')
        for y in range(0, y0): s.ponto('corpo', 'frente', 1, y, alca, .4, 1); s.ponto('corpo', 'frente', 6, y, alca, 0, 1)
        for i in range(4): s.ponto('corpo', 'tras', 1 + i, i, alca, .2, 1); s.ponto('corpo', 'tras', 6 - i, i, alca, .2, 1)
        s.area('corpo', 'tras', 0, 8, 8, 1, alca, 0, 1)
        for q, f in (('perna_d', 'dir'), ('perna_e', 'esq')):
            s.area(q, 'frente', 0, 0, 4, saia, m, .1, 1); s.area(q, f, 2 if f == 'dir' else 0, 0, 2, saia, m, -.2, 1); s.area(q, 'frente', 0, saia - 1, 4, 1, borda, 0, 1)
    def capa(s, m, borda, cor=None, ate=10, ombro=True):
        s.area('corpo', 'tras', 0, 0, 8, 12, m, .2, 1)
        for x in (0, 7): s.area('corpo', 'tras', x, 0, 1, 12, borda, .1, 1)
        for q in ('perna_d', 'perna_e'): s.area(q, 'tras', 0, 0, 4, ate, m, -.1, 1); s.area(q, 'tras', 0, ate - 1, 4, 1, borda, 0, 1)
        if ombro: s.area('corpo', 'cima', 0, 0, 8, 4, m, .2, 1); s.volta('corpo', 0, 1, borda, .6, 1)
        if cor: s.desenho('corpo', 'tras', 2, 3, ['.gg.', 'g..g', 'g.lg', '.gg.', '.g..'], {'g': (cor, .85), 'l': (cor, 1, .6)}, 1)
    def bandoleira(s, m, cargas=(), dn=0):
        for i in range(8):
            y = 1 + i; s.ponto('corpo', 'frente', i, y, m, .3 + dn, 1); s.ponto('corpo', 'frente', i, y + 1, m, -.6 + dn, 1); s.ponto('corpo', 'tras', 7 - i, y, m, dn, 1); s.ponto('corpo', 'tras', 7 - i, y + 1, m, dn - .6, 1)
        for i, cor in cargas: s.brilho('corpo', 'frente', i, 1 + i, cor, 1, 1, .2)
    def cachecol(s, m, ponta=None):
        s.volta('corpo', 0, 2, m, .5, 1); s.area('corpo', 'cima', 0, 0, 8, 4, m, 0, 1); s.volta('cabeca', 7, 1, m, .1, 1)
        if ponta: s.area('corpo', 'frente', ponta, 2, 2, 5, m, 0, 1); s.ponto('corpo', 'frente', ponta, 6, m, -1, 1)
    def capuz(s, m, borda, boca=(1, 6)):
        """Capuz solto na camada de fora, com o rosto livre."""
        for f in ('cima', 'tras'): s.area('cabeca', f, 0, 0, 8, 8, m, 0, 1)
        s.lados(0, 8, 0, 8, m, 0, 1); s.area('cabeca', 'frente', 0, 0, 8, 2, m, .2, 1); s.area('cabeca', 'frente', 1, 1, 6, 1, borda, .4, 1)
        for y in range(2, 8): s.ponto('cabeca', 'frente', 0, y, borda, .1, 1); s.ponto('cabeca', 'frente', 7, y, borda, -.3, 1)
        s.sombra('cabeca', 'frente', 1, 2, 6, 1, .3)
    def runas(s, parte, face, x, y, linhas, cor, forca=.85, fora=1): s.desenho(parte, face, x, y, linhas, {'g': (cor, forca), 'l': (cor, 1, .6), 'f': (cor, .5)}, fora)

GENTE = {}
def pessoa(f): GENTE[f.__name__] = f; return f

# ---------- os que já moravam aqui ----------
@pessoa
def alquimista():            # Zuleica: frascos acesos, luvas de borracha arcana, mecha verde
    p = Gente(11, 'oliva', '#3fae74', True); c = Material('#2a1f3d', 'cabelo'); j = Material('#3c2b57', 'pano'); v = Material('#2f7d5a', 'cabelo', 1.1)
    p.casco(c, 8, 8, ['cccccccc', 'ccCccvcc'.replace('v', 'c'), 'cc....cc', 'c......c']); p.cilios(c); p.casco(c, 8, 8, ['cCcccccc', 'cc.....c', 'c......c', 'c......c', 'c......c', '.......c'], 1)
    for y in range(0, 6): p.ponto('cabeca', 'frente', 0, y, v, .8, 1)
    p.lados(0, 1, 0, 8, v, .4, 1); p.oculos(LATAO, VERDE, 1, 1, COUROE)
    p.macacao(NEGRO, NEGRO); p.casaco(j, OURO, 8, 2, 8, VERDE); p.gola(j, OURO, VERDE); p.luvas(Material('#2c6a57', 'couro'), 8, OURO); p.botas(COUROE, 7, OURO, VERDE)
    p.cinto(COUROE, OURO, 8, None, ((0, VERDE), (1, MANA), (6, BRASA), (7, CIANO))); p.bandoleira(COUROE, ((2, VERDE), (4, MANA)))
    return p
@pessoa
def cambista():              # Tobias: monóculo de contar moeda, colete com cifras, cartola baixa de lentes
    p = Gente(12, 'clara', '#6a4a2a'); c = Material('#4a3020', 'cabelo'); v = Material('#4b2470', 'pano')
    p.casco(c, 7, 5, ['cccccccc', 'cccccccc', 'c......c']); p.sobrancelha(c, .4); p.barba(c, ['.bBbbBb.', 'e......e', '...bb...'])
    p.volta('cabeca', 0, 3, v, 0, 1); p.area('cabeca', 'cima', 0, 0, 8, 8, v, 0, 1); p.volta('cabeca', 2, 1, OURO, .3, 1); p.brilho('cabeca', 'frente', 3, 2, AMBAR, 1, 1, .4); p.brilho('cabeca', 'frente', 4, 2, AMBAR, .9, 1)
    p.ponto('cabeca', 'frente', 7, 4, OURO, .6, 1); p.ponto('cabeca', 'frente', 6, 3, OURO, .9, 1); p.ponto('cabeca', 'frente', 5, 3, OURO, .6, 1); p.ponto('cabeca', 'frente', 6, 5, OURO, 0, 1); p.brilho('cabeca', 'frente', 6, 4, AMBAR, .9, 1, .5)
    camisa = Material('#cfc4b2', 'pano'); p.macacao(camisa, NEGRO, camisa, p.m, 10); p.colete(v, OURO, 9)
    p.desenho('corpo', 'frente', 0, 1, ['o......o', '.o....o.', '..o..o..', '...oo...', '........', '.oo..oo.'], {'o': (OURO, .5)}, 1)
    for y in (3, 5, 7): p.brilho('corpo', 'frente', 3, y, AMBAR, .9, 1, .3)
    p.ombreiras(FERRO, OURO, AMBAR, 'e'); p.luvas(p.m, 9, OURO, AMBAR); p.cinto(COUROE, OURO, 9, COURO); p.botas(NEGRO, 8, OURO)
    p.runas('corpo', 'tras', 2, 2, ['.ll.', 'g..g', 'g..g', '.gg.'], AMBAR)
    return p
@pessoa
def capitao():               # General Valka Ferraz: armadura negra de comando, manto roxo, cicatriz, diadema de mana
    p = Gente(13, 'parda', '#b87430', True, 1); c = Material('#2a1c1c', 'cabelo')
    p.casco(c, 6, 5, ['cccccccc', 'cC....cc', 'c......c']); p.sobrancelha(c, .2); p.cilios(c); p.casco(c, 5, 3, ['cCcccccc', 'c......c'], 1); p.area('cabeca', 'tras', 2, 1, 4, 5, c, .6, 1)
    for x, y in ((5, 2), (6, 5), (6, 6)): p.ponto('cabeca', 'frente', x, y, Material('#d99a80', 'pele'), 1.2)
    p.volta('cabeca', 2, 1, FERRO, .5, 1); p.brilho('cabeca', 'frente', 3, 2, MANA, 1, 1, .6); p.brilho('cabeca', 'frente', 4, 2, MANA, 1, 1, .2); p.area('cabeca', 'frente', 2, 1, 4, 1, OURO, .5, 1); p.ponto('cabeca', 'frente', 2, 2, OURO, .3, 1); p.ponto('cabeca', 'frente', 5, 2, OURO, 0, 1)
    p.macacao(NEGRO, NEGRO); p.peitoral(FERRO, OURO, MANA); p.capa(ROXO, OURO, MANA, 11); p.volta('corpo', 0, 1, OURO, .4, 1, ('frente',)); p.ombreiras(FERRO, OURO, MANA, 'de', 4)
    for q in ('braco_d', 'braco_e'): p.volta(q, 7, 5, FERRO); p.area(q, 'baixo', 0, 0, 4, 4, FERRO); p.volta(q, 7, 1, OURO, .3, 1); p.volta(q, 8, 2, ACO, 0, 1); p.brilho(q, 'frente', 1, 8, MANA, .9, 1)
    for q in ('perna_d', 'perna_e'): p.volta(q, 0, 4, FERRO, -.2, 1, ('dir', 'frente', 'esq')); p.volta(q, 3, 1, OURO, 0, 1, ('dir', 'frente', 'esq')); p.area(q, 'frente', 1, 0, 2, 3, ROXO, .3, 1)
    p.cinto(NEGRO, OURO, 8); p.botas(FERRO, 6, OURO, MANA, ACO)
    return p
@pessoa
def engenheiro():            # Otto Rendel: grisalho, óculos de lente azul na testa, sobretudo de couro com engrenagens, braço de latão
    p = Gente(14, 'rosada', '#4b7f8f', False, 1); c = Material('#a7a4a6', 'cabelo')
    p.casco(c, 7, 7, ['cc.cc.cc', 'c......c', 'c......c']); p.sobrancelha(c, .8); p.barba(c, ['.bBbbBb.', 'bb....bb', 'bbbBBbbb']); p.casco(c, 7, 4, ['cCc.cCcc'], 1)
    p.oculos(LATAO, AZUL, 1, 1, COUROE); p.macacao(Material('#7a6a58', 'pano'), NEGRO); p.casaco(COURO, LATAO, 9, 2, 8, BRASA); p.gola(COURO, LATAO)
    q = 'braco_e'; p.toda(q, LATAO); p.volta(q, 0, 12, LATAO, -.2, 1); p.area(q, 'cima', 0, 0, 4, 4, LATAO, .4, 1)
    for y in (3, 7): p.volta(q, y, 1, FERRO, -.4, 1)
    for f in ('esq', 'frente'): p.brilho(q, f, 1, 5, AZUL, 1, 1, .5); p.brilho(q, f, 2, 5, AZUL, .8, 1); p.brilho(q, f, 1, 9, BRASA, .8, 1)
    p.volta(q, 9, 3, FERRO); p.luvas(COUROE, 8, LATAO); p.volta(q, 8, 4, FERRO, 0, 0); p.cinto(COUROE, LATAO, 8, COURO); p.botas(COUROE, 7, LATAO, None, LATAO)
    p.desenho('corpo', 'tras', 1, 2, ['.o.oo.o.'[1:7], 'oo..oo', 'o.gg.o', 'o.gg.o', 'oo..oo', '.oooo.'], {'o': (LATAO, .5), 'g': (BRASA, 1, .3)}, 1)
    return p
@pessoa
def ferreiro():              # Bruna do Malho: avental de placas com fornalha no peito, braços de fuligem, moicano trançado
    p = Gente(15, 'negra', '#c07a30', True); c = Material('#1d1517', 'cabelo'); b = Material('#5a4a48', 'couro')
    p.casco(c, 4, 3, ['..cccc..', '..cCcc..']); p.lados(3, 5, 0, 3, c, -.6); p.cilios(c); p.area('cabeca', 'cima', 2, 0, 4, 8, c, .8, 1); p.area('cabeca', 'frente', 2, 0, 4, 1, c, 1, 1); p.area('cabeca', 'tras', 2, 0, 4, 8, c, .3, 1)
    for y in (2, 5): p.area('cabeca', 'tras', 2, y, 4, 1, COBRE, .5, 1)
    p.implante(BRASA, 'esq', COBRE); p.tatuagem(BRASA, ((1, 6), (1, 7)), .7)
    p.macacao(Material('#4a3b3e', 'pano'), NEGRO, p.m, p.m, 1); p.avental(b, COBRE, 2, 8); p.ombreiras(FERRO, COBRE, BRASA, 'd', 4)
    p.desenho('corpo', 'frente', 2, 4, ['oooo', 'oglo', 'ollo', 'oggo', 'oooo'], {'o': (FERRO, 0), 'g': (BRASA, 1), 'l': (BRASA, 1, .65)}, 1)
    for q in ('perna_d', 'perna_e'):
        for x in (0, 2): p.brilho(q, 'frente', x + (q == 'perna_e'), 6, BRASA, .75, 1)
    p.luvas(COUROE, 7, COBRE, BRASA); p.cinto(COUROE, COBRE, 10); p.botas(FERRO, 8, COBRE, BRASA, FERRO)
    for q, f in (('braco_d', 'dir'), ('braco_e', 'esq')): p.brilho(q, f, 1, 5, BRASA, .7); p.brilho(q, f, 2, 6, BRASA, .6)
    return p
@pessoa
def guilda():                # Mestra Odila: ruiva de coque, casaca verde-escura de gala, fichas holográficas
    p = Gente(16, 'clara', '#3f8f5a', True, 0, '#b04a4a'); c = Material('#a3451f', 'cabelo'); j = Material('#1f4d42', 'pano')
    p.casco(c, 7, 6, ['cccccccc', 'ccC..ccc', 'cc....cc', 'c.......']); p.cilios(c); p.casco(c, 4, 3, ['cCCcccCc', 'cC.....c'], 1); p.area('cabeca', 'tras', 2, 1, 4, 4, c, .9, 1); p.area('cabeca', 'tras', 2, 5, 4, 1, OURO, .3, 1)
    for x in (1, 5): p.ponto('cabeca', 'frente', x, 5, OURO, .6, 1); p.ponto('cabeca', 'frente', x + 1, 5, OURO, 0, 1); p.brilho('cabeca', 'frente', x, 4, CIANO, .55, 1, .2); p.apaga('cabeca', 'frente', x, 4)
    camisa = Material('#d8cfc0', 'pano'); p.macacao(camisa, NEGRO); p.casaco(j, OURO, 7, 2, 9, CIANO); p.gola(j, OURO, CIANO); p.luvas(NEGRO, 10, OURO)
    p.ombreiras(j, OURO, CIANO, 'de', 2); p.cinto(COUROE, OURO, 8, COURO); p.botas(COUROE, 6, OURO)
    for q in ('braco_e',): p.runas(q, 'frente', 0, 5, ['ggg.', 'f.f.', 'gfg.'], CIANO); p.runas(q, 'esq', 0, 5, ['.ggg', '.f.f', '.gfg'], CIANO)
    p.desenho('corpo', 'frente', 1, 3, ['o', 'g'], {'o': (OURO, .8), 'g': (CIANO, 1, .4)}, 1)
    p.runas('corpo', 'tras', 2, 2, ['gggg', 'f..f', 'gggg', 'f..f'], CIANO, .7)
    return p
@pessoa
def mago_da_corte():         # Lúcio Arcano: manto azul-noite de constelações, barba branca, capuz com fio de prata
    p = Gente(17, 'rosada', '#7a5cff', False, 1); c = Material('#dcdbe6', 'cabelo', .8); j = Material('#1f2f6b', 'pano')
    p.casco(c, 8, 8, ['cccccccc', 'c......c', 'c......c']); p.sobrancelha(c, 1); p.barba(c, ['.bBBBBb.', 'bb.bb.bb', 'bbbBBbbb']); p.barba(c, ['b......b', 'bB....Bb', 'bbBbbBbb'], 1)
    p.capuz(j, ACO); p.brilho('cabeca', 'frente', 3, 0, AZUL, 1, 1, .5); p.brilho('cabeca', 'frente', 4, 0, AZUL, 1, 1); p.barba(c, ['..BbbB..', '.bBbbBb.'], 1)
    p.macacao(Material('#182250', 'pano'), Material('#182250', 'pano')); p.casaco(j, ACO, 11, 2, 11, AZUL); p.area('corpo', 'frente', 2, 0, 4, 4, c, .2, 1); p.area('corpo', 'frente', 3, 4, 2, 2, c, -.3, 1)
    p.ombreiras(FERRO, ACO, AZUL, 'de', 3); p.cinto(NEGRO, OURO, 8); p.botas(NEGRO, 9, ACO)
    for f, pts in (('tras', ((1, 2), (3, 3), (5, 2), (6, 5), (4, 6), (2, 7), (5, 9))),): [p.brilho('corpo', f, x, y, AZUL, .9, 1, .5 if (x + y) % 2 else .1) for x, y in pts]
    for q in ('braco_d', 'braco_e'): p.runas(q, 'dir' if q == 'braco_d' else 'esq', 1, 5, ['g.', '.l', 'g.', 'fg'], AZUL)
    for q in ('perna_d', 'perna_e'): p.brilho(q, 'frente', 1, 3, AZUL, .7, 1, .3); p.brilho(q, 'tras', 2, 5, AZUL, .8, 1)
    return p
@pessoa
def mercador_de_mapas():     # Caio das Rotas: viajante de poncho, visor de navegação, mapa de luz no braço
    p = Gente(18, 'morena', '#3f6f5a'); c = Material('#3a2718', 'cabelo'); j = Material('#7a5a2e', 'pano'); v = Material('#4d5a34', 'pano')
    p.casco(c, 7, 7, ['cccccccc', 'cc.cc.cc', 'c.......']); p.sobrancelha(c, .2); p.barba(c, ['e......e', '.ebbbbe.']); p.casco(c, 6, 4, ['cCccCccc', '.c..c...'], 1)
    p.area('cabeca', 'frente', 0, 4, 3, 1, FERRO, .5, 1); p.lados(0, 8, 4, 1, FERRO, 0, 1); p.area('cabeca', 'tras', 0, 4, 8, 1, FERRO, 0, 1); p.brilho('cabeca', 'frente', 1, 4, CIANO, .95, 1, .4); p.brilho('cabeca', 'frente', 2, 4, CIANO, .8, 1); p.area('cabeca', 'frente', 0, 3, 3, 1, FERRO, .8, 1)
    p.macacao(NEGRO, Material('#3c3a2c', 'pano')); p.casaco(v, j, 6, 2, 0); p.cachecol(j, 1)
    for q in ('braco_d', 'braco_e'): p.volta(q, 0, 6, j, 0, 1); p.area(q, 'cima', 0, 0, 4, 4, j, .2, 1); p.volta(q, 5, 1, OURO, 0, 1)
    p.luvas(COUROE, 8, LATAO); p.runas('braco_e', 'esq', 0, 6, ['gggg', 'g.lg', 'gf.g', 'gggg'], CIANO); p.runas('braco_e', 'frente', 0, 6, ['ggg.', '..g.', 'l.g.', 'ggg.'], CIANO, .7)
    p.cinto(COURO, LATAO, 8, COURO); p.botas(COURO, 6, LATAO, None, COUROE); p.area('corpo', 'tras', 1, 2, 6, 7, COURO, .3, 1); p.area('corpo', 'tras', 1, 1, 6, 2, j, .8, 1); p.area('corpo', 'tras', 3, 5, 2, 2, LATAO, .4, 1); p.brilho('corpo', 'tras', 3, 5, CIANO, 1, 1)
    return p
@pessoa
def padeiro():               # Seu Anselmo: touca com anel de calor, avental claro de tecido térmico, luva de forno rúnica
    p = Gente(19, 'rosada', '#4b7fb8', False, 1); c = Material('#e2dfdc', 'cabelo', .8); t = Material('#e9e2d2', 'pano', .9); j = Material('#8f5f34', 'pano')
    p.casco(c, 7, 6, ['cccccccc', 'c......c']); p.sobrancelha(c, 1); p.barba(c, ['BbBbbBbB', 'bB.bb.Bb', '.bbBBbb.']); p.barba(c, ['.B.bb.B.', '........', '..bBBb..'], 1)
    p.volta('cabeca', 0, 2, t, .5, 1); p.area('cabeca', 'cima', 0, 0, 8, 8, t, .3, 1); p.volta('cabeca', 2, 1, OURO, .2, 1)
    for x in (2, 3, 4, 5): p.brilho('cabeca', 'frente', x, 2, BRASA, .9, 1, .5 if x in (3, 4) else .1)
    p.macacao(j, NEGRO, j, p.m, 9); p.avental(t, OURO, 3, 7); p.desenho('corpo', 'frente', 2, 5, ['.oo.', 'ogго'.replace('г', 'g').replace('о', 'o'), 'ollo', '.oo.'], {'o': (OURO, .3), 'g': (BRASA, 1, .2), 'l': (BRASA, 1, .6)}, 1)
    p.luvas(Material('#a23d2e', 'pano'), 8, OURO, BRASA); p.botas(COURO, 8, OURO); p.volta('braco_d', 5, 1, OURO, .2, 1); p.volta('braco_e', 5, 1, OURO, .2, 1)
    return p
@pessoa
def sacerdote():             # Irmão Lauro: túnica branca com a Roda, tatuagens de luz na cabeça raspada
    p = Gente(20, 'oliva', '#7a5230'); t = Material('#e4dfd6', 'pano', .9); s2 = Material('#cfc6e2', 'pano'); c = Material('#5a4030', 'cabelo')
    p.sobrancelha(c, 0); p.tatuagem(AMBAR, ((3, 1), (4, 1), (3, 0), (4, 0)), .8); [p.brilho('cabeca', 'cima', x, y, AMBAR, .75) for x, y in ((3, 7), (4, 7), (3, 5), (4, 5), (2, 4), (5, 4), (2, 3), (5, 3), (3, 2), (4, 2))]
    p.macacao(s2, s2); p.casaco(t, OURO, 11, 2, 10, AMBAR); p.cachecol(ROXO); p.area('corpo', 'frente', 1, 2, 1, 10, ROXO, .3, 1); p.area('corpo', 'frente', 6, 2, 1, 10, ROXO, -.1, 1)
    for y in (4, 7, 10): p.brilho('corpo', 'frente', 1, y, AMBAR, .9, 1, .3); p.brilho('corpo', 'frente', 6, y, AMBAR, .9, 1, .3)
    p.volta('cabeca', 7, 1, ROXO, 0, 1); p.apaga('cabeca', 'frente', 2, 7, 4, 1)
    p.runas('corpo', 'tras', 1, 2, ['..gg..', '.g..g.', 'g.ll.g', 'g.ll.g', '.g..g.', '..gg..'], AMBAR); p.cinto(ROXO, OURO, 9); p.botas(COUROE, 10, OURO)
    return p
@pessoa
def taverneiro():            # Dona Firmina: vestido vinho com corpete de latão, torneira de vapor no cinto, tranças
    p = Gente(21, 'morena', '#5a8f3f', True, 0, '#b23b4a'); c = Material('#6e3218', 'cabelo'); j = Material('#7d2338', 'pano'); t = Material('#d9ccb8', 'pano')
    p.casco(c, 8, 6, ['cccccccc', 'cc.C..cc', 'c......c']); p.cilios(c); p.casco(c, 4, 8, ['cCccccCc', 'c......c', 'c......c', 'c......c'], 1)
    for x in (0, 7): p.area('corpo', 'frente', x, 0, 1, 5, c, .5, 1); p.ponto('corpo', 'frente', x, 5, OURO, .8, 1)
    p.volta('cabeca', 1, 1, OURO, .3, 1); p.brilho('cabeca', 'frente', 2, 1, ROSA, 1, 1, .4); p.brilho('cabeca', 'frente', 5, 1, ROSA, 1, 1, .4)
    p.macacao(j, NEGRO, t, p.m, 7); p.volta('braco_d', 5, 2, t, .6, 1); p.volta('braco_e', 5, 2, t, .6, 1)
    p.volta('corpo', 4, 5, COUROE, .3, 1, ('frente', 'dir', 'esq')); p.area('corpo', 'tras', 0, 4, 8, 5, COUROE, .2, 1)
    for y in (4, 6, 8): p.ponto('corpo', 'frente', 3, y, OURO, .8, 1); p.ponto('corpo', 'frente', 4, y, OURO, .2, 1)
    p.area('corpo', 'frente', 1, 4, 1, 5, LATAO, .5, 1); p.area('corpo', 'frente', 6, 4, 1, 5, LATAO, 0, 1); p.cinto(COUROE, LATAO, 9, None, ((1, ROSA), (6, AMBAR)))
    for q in ('perna_d', 'perna_e'): p.volta(q, 0, 9, j, 0, 1); p.volta(q, 8, 1, OURO, 0, 1); p.area(q, 'frente', 0, 0, 4, 7, t, -.1, 1)
    p.luvas(p.m, 9, LATAO); p.botas(COUROE, 8, LATAO)
    return p
@pessoa
def emissario():             # de outra nação: casaca de viagem azul-aço, meia-máscara de respiro, selo no peito
    p = Gente(22, 'oliva', '#8f3f3f'); c = Material('#23242c', 'cabelo'); j = Material('#34506e', 'pano')
    p.casco(c, 7, 6, ['cccccccc', 'c.cccc.c', 'c......c']); p.sobrancelha(c, .2); p.area('cabeca', 'frente', 1, 6, 6, 2, ACO, 0, 1); p.lados(0, 2, 6, 2, FERRO, 0, 1); p.brilho('cabeca', 'frente', 2, 6, CIANO, .8, 1); p.brilho('cabeca', 'frente', 5, 6, CIANO, .8, 1)
    p.volta('cabeca', 0, 2, j, 0, 1); p.area('cabeca', 'cima', 0, 0, 8, 8, j, 0, 1); p.volta('cabeca', 1, 1, ACO, .5, 1); p.brilho('cabeca', 'frente', 3, 1, CIANO, 1, 1, .5)
    p.macacao(NEGRO, NEGRO); p.casaco(j, ACO, 9, 2, 9, CIANO); p.gola(j, ACO, CIANO); p.capa(Material('#26384f', 'pano'), ACO, None, 9, False); p.luvas(NEGRO, 9, ACO); p.botas(NEGRO, 6, ACO); p.cinto(NEGRO, ACO, 8)
    p.ombreiras(ACO, FERRO, CIANO, 'd', 3); p.desenho('corpo', 'frente', 5, 3, ['ol', 'go'], {'o': (ACO, .8), 'g': (CIANO, .9), 'l': (CIANO, 1, .5)}, 1)
    return p
@pessoa
def caravaneiro():           # gente de estrada: capuz de areia, respirador, lona e correias
    p = Gente(23, 'parda', '#c08a3c'); j = Material('#a58556', 'pano'); c = Material('#2a1d18', 'cabelo')
    p.casco(c, 7, 5, ['cccccccc', 'c......c']); p.sobrancelha(c, 0); p.capuz(j, COURO); p.oculos(COBRE, AMBAR, 4, 1); p.area('cabeca', 'frente', 1, 6, 6, 2, Material('#7a5b3a', 'pano'), .2, 1)
    p.macacao(Material('#5a4a38', 'pano'), Material('#4b3f33', 'pano')); p.casaco(j, COURO, 8, 2, 8); p.cachecol(Material('#8a3f2c', 'pano'), 5); p.bandoleira(COUROE, ((3, AMBAR),)); p.cinto(COUROE, COBRE, 9, COURO); p.luvas(COURO, 8, COBRE); p.botas(COURO, 6, COUROE)
    return p
@pessoa
def guarda_do_posto():       # posto de estrada das outras nações: ferro simples, visor âmbar
    p = Gente(24, 'morena', '#4a3a2a'); c = Material('#2c211b', 'cabelo'); j = Material('#4a5462', 'pano')
    p.casco(c, 7, 5, ['cccccccc']); p.sobrancelha(c, .2); p.barba(c, ['e......e', '.e....e.'])
    p.area('cabeca', 'cima', 0, 0, 8, 8, ACO, 0, 1); p.volta('cabeca', 0, 3, ACO, 0, 1); p.lados(1, 7, 3, 3, ACO, -.3, 1); p.area('cabeca', 'tras', 0, 3, 8, 4, ACO, -.3, 1); p.volta('cabeca', 2, 1, FERRO, -.3, 1); p.brilho('cabeca', 'frente', 2, 2, AMBAR, .9, 1); p.brilho('cabeca', 'frente', 5, 2, AMBAR, .9, 1)
    p.macacao(j, NEGRO); p.peitoral(ACO, FERRO, AMBAR); p.ombreiras(ACO, FERRO, None, 'de', 3); p.luvas(COUROE, 8, FERRO); p.cinto(COUROE, ACO, 8, COUROE); p.botas(FERRO, 7, ACO, None, ACO)
    for q in ('perna_d', 'perna_e'): p.volta(q, 0, 3, j, 0, 1)
    return p

# ---------- a feira: quem vende ----------
@pessoa
def feira_construcao():      # Mestre Quirino: capacete de obra com lanterna, colete de sinalização rúnico, bigodão
    p = Gente(31, 'parda', '#3f5f7f', False, 1); c = Material('#7d7672', 'cabelo'); j = Material('#c9791f', 'pano'); k = Material('#e0a02c', 'metal')
    p.casco(c, 7, 6, ['cccccccc', 'c......c']); p.sobrancelha(c, .4); p.barba(c, ['bBBbbBBb', 'b......b', '........']); p.barba(c, ['.bBbbBb.', 'b......b', '........'], 1)
    p.area('cabeca', 'cima', 0, 0, 8, 8, k, 0, 1); p.volta('cabeca', 0, 2, k, 0, 1); p.volta('cabeca', 2, 1, FERRO, .4, 1); p.area('cabeca', 'cima', 3, 0, 2, 8, FERRO, .4, 1); p.area('cabeca', 'frente', 3, 0, 2, 2, FERRO, .8, 1); p.brilho('cabeca', 'frente', 3, 1, AMBAR, 1, 1, .7); p.brilho('cabeca', 'frente', 4, 1, AMBAR, 1, 1, .4)
    p.macacao(Material('#4a4f63', 'pano'), Material('#3a3d4f', 'pano')); p.colete(j, FERRO, 8)
    for f in ('frente', 'tras'): [p.brilho('corpo', f, x, 5, AMBAR, .8, 1, .4) for x in range(8) if x != 4]
    for x in (1, 6): [p.brilho('corpo', 'frente', x, y, AMBAR, .8, 1, .4) for y in (1, 2, 3, 4)]
    p.cinto(COURO, LATAO, 9, COURO); p.luvas(COURO, 8, k); p.botas(COURO, 7, FERRO, None, k); p.ombreiras(FERRO, k, None, 'd', 3)
    return p
@pessoa
def feira_sementes():        # Jandira Broto: cachos com folhas acesas, estufa portátil nas costas
    p = Gente(32, 'negra', '#6abf4f', True, 0, '#a8434a'); c = Material('#33201a', 'cabelo', 1.2); j = Material('#2f6b43', 'pano'); t = Material('#8a6a3e', 'pano')
    p.casco(c, 8, 8, ['cccccccc', 'cCc..cCc', 'c......c', 'c......c']); p.cilios(c); p.casco(c, 7, 7, ['CcCccCcC', 'cC.cC.Cc', 'C......c', 'c......C', 'c......c'], 1)
    for f, x, y in (('frente', 1, 0), ('frente', 6, 1), ('dir', 3, 1), ('esq', 5, 2), ('tras', 3, 2), ('tras', 6, 4)): p.brilho('cabeca', f, x, y, VERDE, .85, 1, .2)
    p.macacao(t, Material('#4a3d2c', 'pano'), t, p.m, 6); p.avental(j, LATAO, 4, 6); p.runas('corpo', 'frente', 2, 6, ['.lg.', 'g..g', '.gg.', '.g..'], VERDE)
    p.volta('braco_d', 5, 1, LATAO, .3, 1); p.volta('braco_e', 5, 1, LATAO, .3, 1); p.luvas(Material('#7b8a3c', 'couro'), 9, LATAO); p.botas(COURO, 6, j, None, None); p.cinto(COUROE, LATAO, 10, None, ((0, VERDE), (7, VERDE)))
    p.area('corpo', 'tras', 1, 1, 6, 7, LATAO, 0, 1); [p.brilho('corpo', 'tras', x, y, VERDE, .7, 1, .15 * ((x * y) % 4)) for x in range(2, 6) for y in range(2, 7) if (x + y) % 3]
    return p
@pessoa
def feira_pecas():           # Tília Rebite: mecânica de macacão roxo, óculos no rosto, graxa e braço cheio de ferramentas
    p = Gente(33, 'clara', '#7f5fbf', True); c = Material('#c46a9c', 'cabelo'); j = Material('#4d3a78', 'pano'); g = Material('#2a2430', 'couro')
    p.casco(c, 6, 5, ['cccccccc', 'cCcccc.c', 'c......c']); p.cilios(c); p.casco(c, 3, 3, ['CccCccCc', 'c.c....c'], 1); p.area('cabeca', 'tras', 1, 0, 2, 3, c, 1, 1); p.area('cabeca', 'tras', 5, 0, 2, 3, c, .8, 1)
    p.oculos(COBRE, CIANO, 2, 1, g); p.ponto('cabeca', 'frente', 6, 6, g, 0); p.ponto('cabeca', 'frente', 1, 5, g, .5)
    camisa = Material('#b9b3c4', 'pano'); p.macacao(camisa, j, camisa, p.m, 5); p.area('corpo', 'frente', 1, 3, 6, 9, j, .3, 1); p.area('corpo', 'tras', 0, 5, 8, 7, j, 0, 1); p.lados(0, 4, 6, 6, j, 0, 1, 'corpo')
    for y in range(0, 4): p.ponto('corpo', 'frente', 1, y, j, .8, 1); p.ponto('corpo', 'frente', 6, y, j, .4, 1); p.ponto('corpo', 'tras', 2, y + 1, j, .4, 1); p.ponto('corpo', 'tras', 5, y + 1, j, .4, 1)
    p.ponto('corpo', 'frente', 1, 3, COBRE, 1, 1); p.ponto('corpo', 'frente', 6, 3, COBRE, 1, 1); p.area('corpo', 'frente', 3, 4, 3, 2, j, -1, 1); p.ponto('corpo', 'frente', 4, 4, ACO, 1, 1); p.brilho('corpo', 'frente', 3, 4, CIANO, .9, 1)
    q = 'braco_d'; p.volta(q, 6, 6, FERRO, 0, 1); p.volta(q, 6, 1, COBRE, .5, 1); p.volta(q, 9, 1, COBRE, 0, 1); p.runas(q, 'dir', 1, 7, ['gl'], CIANO); p.runas(q, 'frente', 0, 7, ['.gl'], CIANO)
    p.volta('braco_e', 8, 4, g); p.volta('braco_e', 8, 1, COBRE, .4, 1); p.cinto(COURO, COBRE, 8, COURO); p.botas(g, 7, COBRE, CIANO, FERRO)
    return p
@pessoa
def feira_mana():            # Ícaro Vésper: aprendiz de mago, cabelo prateado, manto lilás de cristal e olhos acesos
    p = Gente(34, 'clara', '#b762ff'); c = Material('#c9c4e6', 'cabelo'); j = Material('#56308a', 'pano'); k = Material('#2b2350', 'pano')
    p.casco(c, 7, 7, ['cccccccc', 'cC.ccCcc', 'c...c..c']); p.sobrancelha(c, .4); p.casco(c, 6, 5, ['CcCccCcc', 'c.cC.c.c', '...c....'], 1); p.brilho('cabeca', 'frente', 2, 4, MANA, .9, 0, .3); p.brilho('cabeca', 'frente', 5, 4, MANA, .9, 0, .3); p.tatuagem(MANA, ((6, 6),), .7)
    p.macacao(k, k); p.casaco(j, OURO, 9, 2, 10, MANA); p.gola(k, OURO, MANA)
    p.area('braco_d', 'cima', 0, 0, 4, 4, FERRO, .6, 1); p.volta('braco_d', 0, 2, FERRO, .2, 1); [p.brilho('braco_d', f, x, y, MANA, 1, 1, .5 if y == 0 else .1) for f, x, y in (('dir', 1, 0), ('dir', 2, 1), ('frente', 1, 0), ('frente', 2, 1), ('cima', 1, 1), ('cima', 2, 2), ('tras', 1, 1))]
    p.cinto(NEGRO, OURO, 8, None, ((1, MANA), (6, AZUL))); p.botas(NEGRO, 8, OURO, MANA); p.runas('corpo', 'tras', 2, 2, ['..l.', '.gg.', 'g.lg', '.gg.', '..g.', 'f..f'], MANA)
    for q in ('braco_d', 'braco_e'): p.runas(q, 'dir' if q == 'braco_d' else 'esq', 1, 5, ['g.', 'gl', '.g'], MANA)
    return p
@pessoa
def feira_mantimentos():     # Nhá Celeste: avó de lenço, avental de bordado aceso, ampolas de poção na bandoleira
    p = Gente(35, 'parda', '#5a3a24', True, 1); c = Material('#b9b2b4', 'cabelo'); j = Material('#8a3b5c', 'pano'); t = Material('#e0d6c4', 'pano')
    p.casco(c, 7, 6, ['cccccccc', 'cC....Cc', 'c......c']); p.sobrancelha(c, .6); p.cilios(Material('#5a4a48', 'cabelo'))
    p.area('cabeca', 'cima', 0, 0, 8, 8, j, 0, 1); p.area('cabeca', 'frente', 0, 0, 8, 1, j, .6, 1); p.lados(0, 8, 0, 3, j, 0, 1); p.area('cabeca', 'tras', 0, 0, 8, 6, j, 0, 1); p.area('cabeca', 'tras', 3, 5, 2, 3, j, .8, 1); [p.brilho('cabeca', 'frente', x, 0, ROSA, .7, 1, .3) for x in (1, 4, 6)]
    p.oculos(OURO, AMBAR, 4, 1); [p.apaga('cabeca', 'frente', x, 3) for x in (1, 2, 5, 6)]
    p.macacao(j, Material('#4a2436', 'pano')); p.avental(t, OURO, 3, 8); p.bandoleira(COURO, ((1, VERDE), (3, RUBRO), (5, AZUL))); p.cinto(COURO, OURO, 9, COURO)
    for q in ('perna_d', 'perna_e'): p.volta(q, 0, 9, j, -.1, 1, ('dir', 'esq', 'tras')); [p.brilho(q, 'frente', x, 6, ROSA, .7, 1, .3) for x in (0, 2)]
    p.luvas(p.m, 9, OURO); p.volta('braco_d', 7, 2, t, .4, 1); p.volta('braco_e', 7, 2, t, .4, 1); p.botas(COUROE, 9, OURO)
    return p
@pessoa
def feira_flores():          # Rosalva: cabelo-de-rosa, casaco claro com pétalas de luz
    p = Gente(36, 'morena', '#d05a9a', True, 0, '#c23f6a'); c = Material('#7a2f5a', 'cabelo'); j = Material('#d98cb0', 'pano', .9); k = Material('#3b2a4a', 'pano')
    p.casco(c, 8, 8, ['cccccccc', 'cccC..cc', 'cc.....c', 'c......c']); p.cilios(c); p.casco(c, 8, 8, ['CcccCccc', 'cc.....c', 'c......c', 'c......c', 'c......c', 'c......c'], 1); p.area('corpo', 'tras', 1, 0, 6, 4, c, .1, 1)
    p.desenho('cabeca', 'frente', 5, 0, ['gl', 'lg'], {'g': (ROSA, .9), 'l': (AMBAR, 1, .4)}, 1); p.desenho('cabeca', 'esq', 0, 0, ['lg.', 'g..'], {'g': (ROSA, .9), 'l': (AMBAR, 1, .4)}, 1)
    p.macacao(k, k); p.casaco(j, OURO, 7, 2, 7, ROSA); p.gola(j, OURO); p.area('corpo', 'tras', 1, 0, 6, 4, c, .1, 1); p.luvas(Material('#4d7a4a', 'couro'), 8, OURO, VERDE); p.cinto(COURO, OURO, 8, None, ((0, ROSA), (1, AMBAR), (6, CIANO), (7, VERDE))); p.botas(COUROE, 6, OURO)
    for f, x, y in (('frente', 1, 3), ('frente', 6, 5), ('tras', 2, 6), ('tras', 5, 8), ('tras', 1, 9)): p.brilho('corpo', f, x, y, ROSA, .8, 1, .3)
    return p
@pessoa
def feira_criacao():         # Baltazar: tratador grande, gola de pelo, coleira rúnica e cicatriz de garra
    p = Gente(37, 'rosada', '#4f8f3f'); c = Material('#8a4a22', 'cabelo'); j = Material('#4f5b36', 'couro'); f2 = Material('#c9b08a', 'pelo')
    p.casco(c, 8, 7, ['cccccccc', 'cCccccCc', 'c......c']); p.sobrancelha(c, .3); p.barba(c, ['b......b', 'bBbbbbBb', 'bbBbbBbb'][0:3]); p.ponto('cabeca', 'frente', 3, 6, Material('#a0524a', 'pele')); p.ponto('cabeca', 'frente', 4, 6, Material('#a0524a', 'pele'))
    p.casco(c, 8, 6, ['cCccCccc', 'c......c'], 1); p.barba(c, ['b......b', 'bbBbbBbb'], 1); [p.ponto('cabeca', 'frente', x, y, Material('#d08a78', 'pele'), 1) for x, y in ((1, 3), (1, 5))]
    p.macacao(Material('#6a5a44', 'pano'), Material('#4a4036', 'pano'), None, p.m, 9); p.colete(j, COURO, 10, False); p.volta('corpo', 0, 2, f2, .4, 1); p.area('corpo', 'cima', 0, 0, 8, 4, f2, .3, 1)
    for q in ('braco_d', 'braco_e'): p.volta(q, 0, 2, f2, .3, 1); p.area(q, 'cima', 0, 0, 4, 4, f2, .3, 1)
    p.bandoleira(COURO, ((2, VERDE), (5, VERDE))); p.luvas(COURO, 7, COUROE); p.volta('braco_e', 7, 4, COUROE, .5, 1); p.brilho('braco_e', 'esq', 1, 8, VERDE, .9, 1); p.brilho('braco_e', 'esq', 2, 9, VERDE, .9, 1); p.cinto(COUROE, LATAO, 10, COURO); p.botas(COURO, 6, f2)
    return p
@pessoa
def feira_armazem():         # Hermes Gaveta: magro, mochila-cofre de latão, visor de inventário
    p = Gente(38, 'retinta', '#c9a13a'); c = Material('#17120f', 'cabelo'); j = Material('#3b5f6e', 'pano')
    p.casco(c, 5, 4, ['cccccccc', 'c......c']); p.sobrancelha(c, .3); p.barba(c, ['........', '..e..e..', '...bb...']); p.area('cabeca', 'cima', 1, 1, 6, 6, c, .8, 1)
    p.area('cabeca', 'frente', 0, 3, 8, 1, FERRO, .7, 1); [p.brilho('cabeca', 'frente', x, 4, AMBAR, .8, 1, .5 if x in (1, 5) else .1) for x in range(1, 7)]; p.lados(0, 8, 3, 1, FERRO, 0, 1); p.lados(0, 2, 4, 1, FERRO, 0, 1); p.area('cabeca', 'tras', 0, 3, 8, 1, FERRO, 0, 1)
    p.macacao(Material('#c8b48c', 'pano'), NEGRO); p.colete(j, LATAO, 9)
    for x, y in ((1, 2), (5, 2), (1, 5), (5, 5)): p.area('corpo', 'frente', x, y, 2, 2, LATAO, .2, 1); p.ponto('corpo', 'frente', x, y + 1, COUROE, 0, 1); p.brilho('corpo', 'frente', x + 1, y, AMBAR, .8, 1)
    p.area('corpo', 'tras', 0, 1, 8, 9, LATAO, .1, 1); [p.area('corpo', 'tras', 1, y, 6, 2, COURO, .2, 1) for y in (2, 5)]; [p.brilho('corpo', 'tras', x, y, AMBAR, 1, 1, .3) for x in (3, 4) for y in (3, 6)]
    p.luvas(NEGRO, 9, LATAO); p.cinto(COUROE, LATAO, 10, COURO); p.botas(COUROE, 7, LATAO, AMBAR)
    return p
@pessoa
def feira_reliquias():       # Madame Íris: véu escuro, joias acesas, olho de vidro rubro
    p = Gente(39, 'oliva', '#8f2f4f', True, 0, '#8a2040'); c = Material('#1a1420', 'cabelo'); j = Material('#3a1538', 'pano'); v = Material('#6b1f3f', 'pano')
    p.casco(c, 8, 8, ['cccccccc', 'ccc..ccc', 'cc....cc', 'c......c', 'c......c']); p.cilios(c); p.olho_de_vidro(RUBRO, 1); p.capuz(j, OURO); p.brilho('cabeca', 'frente', 3, 0, RUBRO, 1, 1, .5); p.brilho('cabeca', 'frente', 4, 0, RUBRO, 1, 1); [p.ponto('cabeca', 'frente', x, 1, OURO, .8, 1) for x in range(1, 7)]
    p.macacao(v, v); p.casaco(j, OURO, 11, 2, 10, RUBRO); p.desenho('corpo', 'frente', 1, 1, ['o....o', '.o..o.', '..lg..'], {'o': (OURO, .8), 'l': (RUBRO, 1, .5), 'g': (RUBRO, 1)}, 1)
    p.cinto(COUROE, OURO, 7, None, ((1, MANA), (2, AZUL), (5, VERDE), (6, AMBAR))); p.botas(NEGRO, 10, OURO); p.luvas(NEGRO, 9, OURO)
    [p.brilho(q, 'frente', x, 10, cor, .9) for q, x, cor in (('braco_d', 1, RUBRO), ('braco_e', 1, MANA), ('braco_e', 2, AMBAR))]; p.runas('corpo', 'tras', 1, 3, ['..gg..', '.g..g.', 'g.ll.g', '.g..g.', '..gg..'], RUBRO)
    return p

# ---------- a feira: quem compra ----------
@pessoa
def compra_colheitas():      # Zeferino: chapéu de palha com placas solares, camisa crua, foice de luz bordada
    p = Gente(41, 'negra', '#5a3a20', False, 1); c = Material('#6d6663', 'cabelo'); h = Material('#c9a552', 'pelo', .8); t = Material('#cdbb94', 'pano'); j = Material('#3f5f7a', 'pano')
    p.casco(c, 6, 5, ['cccccccc', 'c......c']); p.sobrancelha(c, .4); p.barba(c, ['........', 'e.bbbb.e', '.bBBBBb.'])
    p.area('cabeca', 'cima', 0, 0, 8, 8, h, .2, 1); p.volta('cabeca', 0, 2, h, .2, 1); p.volta('cabeca', 2, 1, h, -1.2, 1); p.volta('cabeca', 1, 1, ROXO, .3, 1); [p.brilho('cabeca', 'cima', x, y, AZUL, .5, 1, .1) for x in (2, 3, 5, 6) for y in (2, 3, 5, 6)]
    p.macacao(t, j, t, p.m, 8); p.area('corpo', 'frente', 1, 4, 6, 8, j, .3, 1); p.area('corpo', 'tras', 0, 6, 8, 6, j, 0, 1); p.lados(0, 4, 7, 5, j, 0, 1, 'corpo')
    for y in range(4): p.ponto('corpo', 'frente', 1, y, j, .7, 1); p.ponto('corpo', 'frente', 6, y, j, .3, 1); p.ponto('corpo', 'tras', 2, y + 1, j, .4, 1); p.ponto('corpo', 'tras', 5, y + 1, j, .4, 1); p.ponto('corpo', 'tras', 2, y + 2, j, .4, 1); p.ponto('corpo', 'tras', 5, y + 2, j, .4, 1)
    p.ponto('corpo', 'frente', 1, 4, LATAO, 1, 1); p.ponto('corpo', 'frente', 6, 4, LATAO, 1, 1); p.runas('corpo', 'frente', 2, 6, ['.gg.', '...g', '..lg'], VERDE); p.luvas(COURO, 9, COUROE); p.volta('braco_d', 7, 2, t, .6, 1); p.volta('braco_e', 7, 2, t, .6, 1); p.botas(COURO, 6, COUROE); p.cinto(COURO, LATAO, 10)
    return p
@pessoa
def compra_minerios():       # Dagmar Filão: mineira de exotraje, lanterna no capacete, pó de pedra e broca de mana
    p = Gente(42, 'rosada', '#5a7f9f', True); c = Material('#d9b45a', 'cabelo'); j = Material('#5a4a78', 'pano'); g = Material('#6a5f5c', 'couro')
    p.casco(c, 8, 6, ['cccccccc', 'cc....cc', 'c......c']); p.cilios(Material('#7a5a2a', 'cabelo')); [p.area('corpo', 'frente', x, 0, 1, 4, c, .4, 1) for x in (0, 7)]
    p.area('cabeca', 'cima', 0, 0, 8, 8, FERRO, 0, 1); p.volta('cabeca', 0, 3, FERRO, .1, 1); p.volta('cabeca', 2, 1, OURO, .1, 1); p.area('cabeca', 'frente', 2, 0, 4, 2, ACO, .5, 1); [p.brilho('cabeca', 'frente', x, y, CIANO, 1, 1, .75 if x == 3 else .45) for x in (3, 4) for y in (0, 1)]; p.apaga('cabeca', 'frente', 0, 2, 0, 0)
    p.ponto('cabeca', 'frente', 6, 6, g, 0); p.ponto('cabeca', 'frente', 1, 5, g, .4); p.macacao(j, NEGRO)
    p.peitoral(FERRO, OURO, CIANO, ['oo....oo', '.oo..oo.', '..ommo..', '..oglo..', '.nnoonn.', 'nnnnnnnn']); [p.area('corpo', 'frente', x, 0, 1, 4, c, .4, 1) for x in (0, 7)]; p.ombreiras(ACO, OURO, CIANO, 'd', 4); p.ombreiras(FERRO, OURO, None, 'e', 2)
    for q, l in (('braco_d', 'dir'), ('braco_e', 'esq')): p.volta(q, 6, 6, FERRO, .1, 1); p.volta(q, 6, 1, OURO, .2, 1); p.brilho(q, l, 1, 8, CIANO, .9, 1); p.brilho(q, l, 2, 8, CIANO, .9, 1, .4)
    p.volta('braco_d', 9, 3, FERRO); p.volta('braco_e', 9, 3, FERRO); p.cinto(COUROE, OURO, 8, COURO, ()); p.botas(FERRO, 6, OURO, CIANO, ACO)
    return p
@pessoa
def compra_madeira_pedra():  # Tomé Cavaco: lenhador de serraria a vapor, camisa xadrez, protetor de ouvido
    p = Gente(43, 'clara', '#5f7f4f'); c = Material('#c4672a', 'cabelo'); a, b = Material('#8a2f33', 'pano'), Material('#3a2430', 'pano')
    p.casco(c, 7, 7, ['cccccccc', 'cCcccc.c', 'c......c']); p.sobrancelha(c, .3); p.barba(c, ['b......b', 'bBb..bBb', 'bbBbbBbb']); p.barba(c, ['........', 'b......b', '.bBbbBb.'], 1); p.casco(c, 5, 3, ['cCccCccc'], 1)
    p.area('cabeca', 'cima', 0, 3, 8, 2, FERRO, .4, 1); p.lados(3, 2, 0, 3, FERRO, 0, 1); p.lados(2, 4, 3, 3, OURO, 0, 1); p.brilho('cabeca', 'dir', 4, 4, BRASA, .8, 1); p.brilho('cabeca', 'esq', 3, 4, BRASA, .8, 1)
    p.macacao(a, Material('#3f4a63', 'pano'), a, p.m, 9)
    for q in ('corpo', 'braco_d', 'braco_e'):
        for f in VOLTA:
            _, _, l, h = p.face(q, f)
            for x in range(l):
                for y in range(h if q == 'corpo' else 9):
                    if (x % 3 == 1) != (y % 4 == 2): p.ponto(q, f, x, y, b, .2)
                    elif x % 3 == 1: p.ponto(q, f, x, y, b, -.9)
    for y in range(9): p.ponto('corpo', 'frente', 1, y, COURO, .5, 1); p.ponto('corpo', 'frente', 6, y, COURO, .1, 1); p.ponto('corpo', 'tras', 2, y, COURO, .2, 1); p.ponto('corpo', 'tras', 5, y, COURO, .2, 1)
    p.cinto(COURO, FERRO, 9, COURO); p.luvas(COURO, 8, COUROE, BRASA); p.botas(COURO, 6, COUROE, None, FERRO); p.ombreiras(COURO, COUROE, BRASA, 'e', 3)
    return p
@pessoa
def compra_espolios():       # Rurik Presa: caçador de monstros, olho de vidro, ombro de osso e escamas, manto rasgado
    p = Gente(44, 'morena', '#8f2f2f'); c = Material('#1f1a20', 'cabelo'); o = Material('#d8cdb0', 'metal', .8); j = Material('#4a2b2e', 'couro'); e = Material('#3f6a5a', 'metal')
    p.casco(c, 5, 3, ['..cccc..', '..cCcc..', '...cc...']); p.lados(3, 5, 0, 3, p.m, -.8); p.sobrancelha(c, 0); p.barba(c, ['........', 'e.e..e.e', '.ebbbbe.']); p.olho_de_vidro(RUBRO, 0); [p.ponto('cabeca', 'frente', 5, y, Material('#e0a288', 'pele'), 1) for y in (2, 3, 5, 6)]
    p.area('cabeca', 'cima', 2, 0, 4, 8, c, .7, 1); p.area('cabeca', 'frente', 2, 0, 4, 1, c, 1, 1); p.area('cabeca', 'tras', 2, 0, 4, 6, c, .3, 1)
    p.macacao(NEGRO, NEGRO, None, p.m, 9); p.colete(j, COUROE, 9)
    for y in range(1, 8, 2): [p.ponto('corpo', 'frente', x + (y // 2) % 2, y, e, .6, 1) for x in range(0, 8, 2)]
    p.volta('braco_d', 0, 4, o, 0, 1); p.area('braco_d', 'cima', 0, 0, 4, 4, o, .4, 1); [p.ponto('braco_d', f, x, 1, NEGRO, -1, 1) for f, x in (('dir', 1), ('dir', 3), ('frente', 1))]; p.brilho('braco_d', 'dir', 1, 1, RUBRO, 1, 1); p.brilho('braco_d', 'frente', 1, 1, RUBRO, 1, 1); p.volta('braco_d', 4, 1, o, -1.2, 1)
    p.capa(Material('#352030', 'pano'), COUROE, None, 9, False); [p.apaga(q, 'tras', x, y) for q, x, y in (('perna_d', 1, 8), ('perna_d', 3, 8), ('perna_d', 1, 7), ('perna_e', 0, 8), ('perna_e', 2, 8), ('perna_e', 2, 7))]
    [p.ponto('corpo', 'frente', x, 0, o, .8, 1) for x in (1, 3, 4, 6)]; [p.ponto('corpo', 'frente', x, 1, o, 0, 1) for x in (3, 4)]; p.cinto(COUROE, o, 9, COURO, ()); p.luvas(COUROE, 7, o, RUBRO); p.botas(COUROE, 6, j, None, e)
    return p
@pessoa
def compra_curiosidades():   # Professora Selene: catedrática, cabelo branco curto, lupa flutuante, casaco de laboratório com estrelas
    p = Gente(45, 'retinta', '#5cb4ff', True); c = Material('#e6e3ee', 'cabelo', .8); j = Material('#dad7e6', 'pano', .9); k = Material('#33285a', 'pano')
    p.casco(c, 5, 5, ['cccccccc', 'ccCccc.c', 'cc.....c']); p.cilios(Material('#3a2c30', 'cabelo')); p.casco(c, 4, 4, ['CccCcccC', 'cCc....c', 'c.......'], 1); p.implante(AZUL, 'esq', OURO)
    p.desenho('cabeca', 'frente', 4, 3, ['ooo', 'lgo', 'ooo'], {'o': (OURO, .6), 'l': (AZUL, .8, .7), 'g': (AZUL, .7, .2)}, 1)
    p.macacao(k, k); p.casaco(j, ROXO, 9, 2, 10, AZUL); p.gola(j, OURO, AZUL); p.cinto(NEGRO, OURO, 8, None, ((1, AZUL), (6, MANA))); p.luvas(NEGRO, 10, OURO); p.botas(NEGRO, 7, OURO)
    p.area('corpo', 'frente', 5, 3, 2, 2, ROXO, .3, 1); p.brilho('corpo', 'frente', 5, 3, AMBAR, .9, 1); p.brilho('corpo', 'frente', 6, 3, CIANO, .9, 1); p.runas('corpo', 'tras', 1, 2, ['l....g', '.g..g.', '..ll..', '.g..g.', 'g....l'], AZUL)
    for q in ('braco_d', 'braco_e'): p.volta(q, 7, 1, ROXO, .3, 1)
    return p

if __name__ == '__main__':
    for nome in sys.argv[1:] or GENTE: GENTE[nome]().gravar(DIR, nome)
    print(len(sys.argv[1:] or GENTE), 'peles')
