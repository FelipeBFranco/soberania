"""O desenho de cada arma. Uma ideia por metal: Stiflerita é uma chapa de forja rachada ao meio, com a brasa dentro; Velarita é uma lâmina de
cristal partida que a magia segura no ar; Soberânio é uma lâmina que nasce de uma coroa, entre duas asas, com o halo em volta."""
import math
import numpy as np
from malha import Parte, rot
import materiais as M

G, O, B = M.GRAFITE, M.OURO_VELHO, M.BRASA
FENDAS = [((.6, 10.2), (2.2, 11.4), .16, .02), ((2.2, 11.4), (2.5, 13), .05, -.1), ((.6, 15.8), (1.7, 14.6), .14, 0), ((.7, 19.4), (2.0, 20.8), .18, .04), ((2.0, 20.8), (3.1, 20.6), .05, -.08),
          ((2.0, 20.8), (2.2, 22.6), .05, -.08), ((.6, 24.2), (1.8, 25.2), .14, -.04)]
VEIAS = [((0, 5), (0, 30), .3, .02)] + [((0, y), (1.9, y + 2.6), .12, -.12) for y in (9, 16.5, 24)]

MATERIAIS = {
    # Stiflerita
    'grafite': M.metal(G, .44), 'grafite_escuro': M.metal(G, .24, forca=.1), 'chapa': M.metal(G, .40, veio=(.9, .22, .9), forca=.2, risco=.07, semente=21),
    'chapa_rachada': M.rachado(M.metal(G, .40, veio=(.9, .22, .9), forca=.2, risco=.07, semente=21), FENDAS), 'gume': M.fio_de_corte(G, .80),
    'ouro_velho': M.metal(O, .56, forca=.2, semente=31), 'ouro_rebite': M.rebites(M.metal(O, .5, forca=.2, semente=31), O, passo=2.4),
    'grafite_rebite': M.rebites(M.metal(G, .5), O, passo=2.6, desvio=0),
    'couro': M.couro, 'brasa': M.fogo(B, .48, forca=.7, luz_=.7), 'brasa_viva': M.fogo(B, .58, forca=.4, luz_=.6),
    # Velarita
    'cristal': M.cristal(), 'cristal_veia': M.cristal(veia=VEIAS), 'cristal_claro': M.cristal(claro=.13, luz_=.2), 'fratura': M.gema(M.CIANO, .7), 'energia': M.fogo(M.CIANO, .7, forca=.4, luz_=.6, semente=17),
    'prata': M.metal(M.PRATA, .55, semente=41), 'prata_escura': M.metal(M.PRATA, .28, semente=41), 'cabo_indigo': M.enrolado(M.INDIGO, M.PRATA), 'ciano': M.gema(M.CIANO),
    # Soberânio
    'marfim': M.metal(M.MARFIM, .62, veio=(.8, .2, .8), forca=.14, fio=.2, some=.3, risco=.03, semente=51), 'marfim_gume': M.fio_de_corte(M.MARFIM, .84), 'marfim_lamina': M.metal(M.MARFIM, .60, veio=(.8, .2, .8), forca=.14, fio=.2, some=.3, risco=.03, semente=51, luz_=.5), 'marfim_fio': M.fio_de_corte(M.MARFIM, .84, luz_=.5), 'ouro': M.metal(M.OURO, .56, forca=.18, semente=61),
    'ouro_claro': M.metal(M.OURO, .76, forca=.14, semente=61), 'cabo_real': M.enrolado(M.VIOLETA[:5], M.OURO, 2.2), 'violeta': M.gema(M.VIOLETA), 'luz_violeta': M.fogo(M.VIOLETA, .66, forca=.3, luz_=.7, semente=19), 'sol': M.fogo(M.LUZ_SOL, .42, forca=.5, luz_=.4, semente=23),
}


def espada_de_stiflerita():
    cabo = Parte('cabo')
    cabo.torno([(-3.6, 1.0), (3.6, 1.1)], 8, 'couro')
    for y, r in ((-3.7, 1.45), (0, 1.3), (3.3, 1.5)): cabo.torno([(y - .45, r), (y + .45, r)], 8, 'ouro_velho')
    cabo.torno([(-7.0, .9), (-6.4, 1.9), (-5.0, 2.1), (-4.1, 1.3)], 6, lambda l, t: 'ouro_velho' if t == 1 else 'grafite')
    cabo.torno([(-7.5, .6), (-6.9, .9)], 6, 'brasa_viva')
    # guarda: uma bigorna atravessada, com as pontas em ouro
    cabo.caixa((0, 5.6, 0), (5.2, 4.0, 4.0), 'grafite', chanfro=.6)
    cabo.caixa((0, 7.4, 0), (6.4, 1.0, 4.4), 'ouro_velho')
    for s in (-1, 1):
        cabo.liga([[(s * x, y - h / 2, z), (s * x, y + h / 2, z), (s * x, y + h / 2, -z), (s * x, y - h / 2, -z)] for x, y, h, z in ((2.4, 5.7, 2.6, 1.5), (5.2, 6.2, 2.2, 1.2), (7.0, 7.0, 3.4, 1.7))], 'grafite')
        cabo.liga([[(s * x, y - h / 2, z), (s * x, y + h / 2, z), (s * x, y + h / 2, -z), (s * x, y - h / 2, -z)] for x, y, h, z in ((6.9, 7.1, 4.4, 2.0), (8.5, 7.6, 4.8, 2.0))], 'ouro_velho')
        cabo.torno([(0, 1.25), (.5, 1.25), (.9, .8)], 6, lambda l, t: 'brasa_viva' if t or l < 0 else 'ouro_velho', m=rot('x', 90 * s), em=(0, 5.5, s * 1.9))
    # o miolo aceso, entre as duas metades da lâmina
    miolo = Parte('miolo')
    miolo.lamina([(7.6, -1.3, -1, 1, 1.3, .55), (26.6, -1.1, -.8, .8, 1.1, .55), (29.2, -.3, -.2, .2, .3, .2)], 'brasa')
    lado = lambda l, t: {0: 'gume', 4: 'gume', 6: 'grafite_escuro', 2: 'grafite_escuro', 1: 'chapa_rachada', 5: 'chapa_rachada', 3: 'grafite_escuro', 7: 'gume', -1: 'grafite', -2: 'gume'}[l]
    rasgo = [(7.8, .5), (9.6, .75), (11.2, .3), (13.6, .8), (15.4, .35), (18.2, .85), (20.4, .4), (23.2, .7), (25.4, .3)]
    def largura(y): return 4.1 - .5 * math.sin((y - 7.8) / 17.6 * math.pi) + (.35 if y > 24 else 0)
    esq = Parte('esquerda', (0, 8, 0), abre=(-.55, .15, 0))
    cortes = [(y, -largura(y), -largura(y) + 1.5, -g - .25, -g, 1.25) for y, g in rasgo] + [(28.2, -3.3, -2.0, -.45, -.25, 1.0), (31.4, -.5, -.4, -.12, -.06, .25)]
    esq.lamina(cortes, lado, fio=.16)
    dire = esq.espelho('direita', abre=(.55, .15, 0))
    # duas braçadeiras seguram as metades
    for y in (9.6, 18.6):
        w = largura(y) + .55
        for s in (-1, 1): cabo.caixa((0, y, s * 1.35), (2 * w - 1.6, 1.8, .7), 'ouro_rebite')
        for s in (-1, 1): cabo.caixa((s * w, y, 0), (1.3, 2.4, 2.6), 'ouro_velho')
    return [cabo, miolo, esq, dire]


def espada_de_velarita():
    cabo = Parte('cabo')
    cabo.torno([(-3.8, .85), (0, 1.05), (3.8, .9)], 8, 'cabo_indigo')
    cabo.torno([(-4.6, 1.3), (-3.8, 1.3)], 8, 'prata'); cabo.torno([(3.6, 1.3), (4.6, 1.6), (5.4, 1.1)], 8, 'prata')
    for a in range(4): cabo.caixa((0, -5.3, 1.15), (.6, 2.0, .6), 'prata', m=rot('y', 45 + 90 * a) , afina=(1, 1)) if False else None
    # guarda: um crescente de prata que abraça o primeiro cristal
    for s in (-1, 1):
        an = []
        for k in range(7):
            a = math.radians(-90 + 21 * k); r = 5.4; g = (1.5, 1.55, 1.45, 1.25, 1.0, .65, .12)[k]; c = np.array([s * r * math.cos(a) * 1.05, 10.2 + r * math.sin(a), 0]); f = np.array([s * math.cos(a), math.sin(a), 0])
            an.append([c - f * g * .8, c + np.array([0, 0, g * .75]), c + f * g * .8, c - np.array([0, 0, g * .75])])
        cabo.liga(an, lambda l, t: 'prata' if l in (0, 3) else 'prata_escura')
    gema = Parte('gema', (0, -7, 0), boia=((0, .25, 0), 80, 0), gira=('y', 160))
    gema.cristal((0, -9.2, 0), (0, -4.9, 0), 2.2, 2.2, 'ciano', ombro=.5)
    nucleo = Parte('nucleo'); nucleo.torno([(5.2, .62), (25, .5)], 4, 'energia')
    partes = [cabo, gema, nucleo]
    # a lâmina: três pedaços do mesmo cristal, cortados na diagonal
    face = lambda l, t: {-1: 'fratura', -2: 'fratura', 3: 'cristal_claro', 7: 'cristal_claro', 0: 'cristal_claro', 2: 'cristal', 4: 'cristal_claro', 6: 'cristal'}.get(l, 'cristal_veia')
    for i, (c, ab) in enumerate((
        ([(6.2, -.9, -.5, .5, .9, .7, 0), (9.0, -2.6, -1.1, 1.1, 2.6, 1.35, 0), (13.4, -2.9, -1.2, 1.2, 2.9, 1.3, .42)], (0, 0, 0)),
        ([(14.5, -2.9, -1.2, 1.2, 2.9, 1.3, .42), (17.6, -3.3, -1.3, 1.3, 3.3, 1.35, 0), (21.6, -2.6, -1.05, 1.05, 2.6, 1.15, -.5)], (0, .9, 0)),
        ([(22.8, -2.6, -1.05, 1.05, 2.6, 1.15, -.5), (25.4, -2.7, -1.0, 1.0, 2.7, 1.1, 0), (28.6, -1.6, -.6, .6, 1.6, .8, 0), (32.6, -.08, -.03, .03, .08, .08, 0)], (0, 2.0, 0)))):
        p = Parte(f'lamina{i}', (0, c[0][0], 0), boia=((0, .16 * i + .02, 0), 90, -.12 * i), abre=ab); p.lamina(c, face, fio=.1); partes.append(p)
    # estilhaços soltos ao lado, que se abrem no golpe
    for i, (x, y, L, inc, w) in enumerate(((4.6, 13.2, 7.2, 9, 1.7), (4.9, 20.6, 5.4, 6, 1.4))):
        for s in (-1, 1):
            q = Parte(f'lasca{i}{"e" if s < 0 else "d"}', (s * x, y, 0), boia=((s * .12, .3, 0), 100, .25 * i + (.5 if s > 0 else 0)), abre=(s * 1.6, .8, 0), vira=('z', 1.5, -s * 16, 120))
            a = math.radians(inc) * s; d = np.array([math.sin(a), math.cos(a), 0]); o = np.array([s * x, y, 0])
            q.cristal(o - d * L * .45, o + d * L * .55, w, w * .8, 'cristal_claro', ombro=.38); partes.append(q)
    return partes


def fatia(cortes, passo):
    """Mais cortes entre os cortes, para a luz poder correr pela lâmina."""
    fora = []
    for a, b in zip(cortes, cortes[1:]):
        n = max(1, round((b[0] - a[0]) / passo)); fora += [tuple(np.array(a) + (np.array(b) - np.array(a)) * i / n) for i in range(n)]
    return fora + [cortes[-1]]


def pena(p, s, raiz, ponta, larg, esp, z=0):
    """Uma pena de metal: marfim com a frente em ouro."""
    a, b = np.array(raiz, float), np.array(ponta, float); a[0] *= s; b[0] *= s; L = np.linalg.norm(b - a); d = (b - a) / L; n = np.array([-d[1], d[0], 0]) * s
    def anel(t, w0, w1, e, curva):
        c = a + d * L * t + n * curva
        return [c - n * w0 + (0, 0, z), c + (0, 0, z + e), c + n * w1 + (0, 0, z), c + (0, 0, z - e)]
    p.liga([anel(0, larg * .5, larg * .4, esp, 0), anel(.35, larg * .62, larg * .45, esp, -.10 * L * .5), anel(.72, larg * .45, larg * .4, esp * .8, -.06 * L * .5), anel(1, .05, .05, .06, .10 * L * .5)], lambda l, t: 'ouro_claro' if l in (0, 3) else 'marfim')


def espada_de_soberanio():
    cabo = Parte('cabo')
    cabo.torno([(-3.6, .95), (3.6, .95)], 8, 'cabo_real')
    cabo.torno([(-4.3, 1.4), (-3.5, 1.4)], 8, 'ouro'); cabo.torno([(3.3, 1.4), (4.2, 1.7)], 8, 'ouro')
    cabo.torno([(-7.0, .3), (-6.3, 1.25), (-5.2, 1.25), (-4.4, .7)], 8, 'violeta')
    for k in range(4): cabo.liga([[(x * 1.0 - .25, y, z) , (x + .25, y, z), (x + .25, y, z - .45), (x - .25, y, z - .45)] for x, y, z in ((0, -4.2, 1.35), (0, -5.4, 1.75), (0, -6.8, 1.2))], 'ouro', m=rot('y', 45 + 90 * k))
    # o sol da guarda
    for s in (1, -1):
        cabo.torno([(0, 2.5), (.75, 2.5), (1.05, 2.0)], 8, 'ouro', m=rot('x', 90 * s), em=(0, 6.2, s * .7)); cabo.torno([(0, 1.35), (.5, 1.2), (.95, .5)], 8, 'violeta', m=rot('x', 90 * s), em=(0, 6.2, s * 1.6))
    cabo.caixa((0, 6.2, 0), (4.2, 3.4, 1.6), 'ouro')
    asas = []
    for s, nome in ((-1, 'asa_e'), (1, 'asa_d')):
        a = Parte(nome, (s * 1.8, 6.2, 0), vira=('z', 1.2, s * 14, 110))
        pena(a, s, (1.6, 5.4), (6.4, 5.8), 1.7, .75) if False else None
        for raiz, ponta, w, e, z in (((1.4, 5.2, 0), (6.6, 4.9, 0), 1.7, .7, 0), ((1.5, 6.2, 0), (8.6, 7.6, 0), 2.0, .85, 0), ((1.5, 7.3, 0), (9.2, 11.2, 0), 2.2, 1.0, 0)): pena(a, s, raiz, ponta, w, e, z)
        asas.append(a)
    # a coroa de onde a lâmina nasce
    for k in range(8):
        h = 2.9 if k % 2 == 0 else 1.7
        cabo.liga([[(-w, y, z), (w, y, z), (w, y, z - .5), (-w, y, z - .5)] for y, w, z in ((7.6, .95, 2.1), (9.0, 1.05, 2.45), (9.0 + h, .08, 2.75))], 'ouro_claro' if k % 2 == 0 else 'ouro', m=rot('y', 45 * k) @ np.diag([1, 1, 1.0]))
    lam = Parte('lamina')
    face = lambda l, t: {1: 'marfim_lamina', 5: 'marfim_lamina', -1: 'ouro'}.get(l, 'marfim_fio')
    lam.lamina(fatia([(7.6, -1.5, -.95, .95, 1.5, .95), (12, -1.75, -.95, .95, 1.75, 1.0), (20, -1.7, -.9, .9, 1.7, .95), (26.4, -2.2, -.9, .9, 2.2, .9), (29, -1.5, -.6, .6, 1.5, .7), (33, -.06, -.02, .02, .06, .06)], 1.6), face, fio=.1)
    # nervura de ouro com o fio de luz no meio
    for s in (1, -1):
        for x in (-1, 1): lam.liga([[(x * .62 - .22, y, s * z), (x * .62 + .22, y, s * z), (x * .62 + .22, y, s * .5), (x * .62 - .22, y, s * .5)] for y, z in ((8, 1.25), (25.4, 1.2))] + [[(0 * x - .05, 28.4, s * 1.0), (.05, 28.4, s * 1.0), (.05, 28.4, s * .5), (-.05, 28.4, s * .5)]], 'ouro')
    luz = Parte('luz'); luz.lamina([(8, -.45, -.4, .4, .45, 1.12), (25.4, -.4, -.35, .35, .4, 1.08), (27.8, -.06, -.02, .02, .06, .9)], 'luz_violeta')
    halo = Parte('halo', (0, 14.6, 0), gira=('y', 200), tomba=('z', 13), boia=((0, .25, 0), 100, 0), abre=(0, 2.4, 0))
    halo.argola(5.4, 1.0, .9, 16, 'sol', em=(0, 14.6, 0))
    for k in range(8):
        r = rot('y', 45 * k); L = 1.9 if k % 2 == 0 else 1.1
        halo.liga([[(-w, y, z), (w, y, z), (w, -y, z), (-w, -y, z)] for w, y, z in ((.55, .42, 5.2), (.7, .42, 5.8), (.03, .03, 5.7 + L))], 'sol', m=r, em=(0, 14.6, 0))
    return [cabo, *asas, lam, luz, halo]


ARMAS = {f.__name__: f for f in (espada_de_stiflerita, espada_de_velarita, espada_de_soberanio)}
