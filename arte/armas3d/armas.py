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

# as mesmas rachaduras e veias nas outras ferramentas; x vale para os dois lados
FENDAS_MACHADO = [q for u in (1, -1) for q in (((3.4, 16.5 + u), (4.6, 16.5 + u * 2.9), .16, .04), ((4.6, 16.5 + u * 2.9), (6.4, 16.5 + u * 4.0), .06, -.06), ((4.6, 16.5 + u * 2.9), (5.0, 16.5 + u * 4.8), .06, -.08),
                  ((6.4, 16.5 + u * 4.0), (6.9, 16.5 + u * 6.2), .02, -.1), ((7.2, 16.5 + u), (7.9, 16.5 + u * 2.6), .14, -.04))]
FENDAS_PA = [((.6, 17.0), (1.9, 18.2), .14, 0), ((.7, 20.6), (2.0, 21.9), .16, .04), ((2.0, 21.9), (2.9, 21.7), .05, -.08), ((2.0, 21.9), (2.1, 23.6), .05, -.08), ((.6, 24.0), (1.5, 25.0), .12, -.04)]
FENDAS_PICO = [((3.5, 17.7), (3.9, 19.0), .04, -.1), ((7.0, 16.6), (7.7, 17.9), .08, -.08)]
VEIAS_MACHADO = [((2, 16), (11.4, 16), .2, -.02)] + [q for u in (1, -1) for q in (((2.8, 16 + u * 1.2), (8.0, 16 + u * 8.0), .14, -.08), ((6.6, 16), (8.6, 16 + u * 1.4), .06, -.1))]
ARCO_PICO = [(2.3, 17.5), (4.5, 18.2), (7.0, 18.1), (9.6, 16.7), (11.8, 14.2), (13.4, 10.6)]
VEIAS_PICO = [(a, b, .16 - .04 * i, .12 - .04 * i) for i, (a, b) in enumerate(zip(ARCO_PICO, ARCO_PICO[1:]))]

MATERIAIS = {
    # Stiflerita
    'grafite': M.metal(G, .44), 'grafite_escuro': M.metal(G, .24, forca=.1), 'chapa': M.metal(G, .40, veio=(.9, .22, .9), forca=.2, risco=.07, semente=21),
    'chapa_rachada': M.rachado(M.metal(G, .40, veio=(.9, .22, .9), forca=.2, risco=.07, semente=21), FENDAS), 'gume': M.fio_de_corte(G, .80),
    'ouro_velho': M.metal(O, .56, forca=.2, semente=31), 'ouro_rebite': M.rebites(M.metal(O, .5, forca=.2, semente=31), O, passo=2.4),
    'grafite_rebite': M.rebites(M.metal(G, .5), O, passo=2.6, desvio=0),
    'couro': M.couro, 'brasa': M.fogo(B, .48, forca=.7, luz_=.7), 'brasa_viva': M.fogo(B, .58, forca=.4, luz_=.6),
    **{f'chapa_{n}': M.rachado(M.metal(G, .40, veio=(.9, .22, .9), forca=.2, risco=.07, semente=21), q) for n, q in (('machado', FENDAS_MACHADO), ('pa', FENDAS_PA), ('pico', FENDAS_PICO))},
    # Velarita
    'veia_machado': M.cristal(veia=VEIAS_MACHADO), 'veia_pico': M.cristal(veia=VEIAS_PICO), 'veia_reta': M.cristal(veia=[((0, 18), (0, 30), .3, .02)]),
    'cristal': M.cristal(), 'cristal_veia': M.cristal(veia=VEIAS), 'cristal_claro': M.cristal(claro=.13, luz_=.2), 'fratura': M.gema(M.CIANO, .7), 'energia': M.fogo(M.CIANO, .7, forca=.4, luz_=.6, semente=17),
    'prata': M.metal(M.PRATA, .55, semente=41), 'prata_escura': M.metal(M.PRATA, .28, semente=41), 'cabo_indigo': M.enrolado(M.INDIGO, M.PRATA), 'ciano': M.gema(M.CIANO),
    # Soberânio
    'marfim': M.metal(M.MARFIM, .62, veio=(.8, .2, .8), forca=.14, fio=.2, some=.3, risco=.03, semente=51), 'marfim_gume': M.fio_de_corte(M.MARFIM, .84), 'marfim_lamina': M.metal(M.MARFIM, .60, veio=(.8, .2, .8), forca=.14, fio=.2, some=.3, risco=.03, semente=51, luz_=.5), 'marfim_fio': M.fio_de_corte(M.MARFIM, .84, luz_=.5),
    # nas ferramentas o marfim é um tom mais claro; o da espada foi aprovado e não muda
    'marfim_claro': M.metal(M.MARFIM, .72, veio=(.8, .2, .8), forca=.14, fio=.2, some=.3, risco=.03, semente=51), 'marfim_lamina_clara': M.metal(M.MARFIM, .68, veio=(.8, .2, .8), forca=.14, fio=.2, some=.3, risco=.03, semente=51, luz_=.5), 'ouro': M.metal(M.OURO, .56, forca=.18, semente=61),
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
    a, b = np.array([*raiz[:2], 0.0]), np.array([*ponta[:2], 0.0]); a[0] *= s; b[0] *= s; L = np.linalg.norm(b - a); d = (b - a) / L; n = np.array([-d[1], d[0], 0]) * s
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


# --- as outras ferramentas: mesma ideia do metal, na forma que se reconhece de longe. O gume do machado e da enxada fica em -x, que é o lado que bate. ---
def barra(p, pontos, mat, tampas=(True, True)):
    """Barra que segue pontos do plano xy: (x, y, meia largura, meia espessura). Lados: 0 e 2 de cima e de baixo, 1 e 3 frente e trás."""
    q = [np.array([a[0], a[1], 0.0]) for a in pontos]; R = []
    for i, (x, y, h, e) in enumerate(pontos):
        d = q[min(i + 1, len(q) - 1)] - q[max(i - 1, 0)]; d /= np.linalg.norm(d); n = np.array([-d[1], d[0], 0]) * (-1 if d[0] < 0 else 1); z = np.array([0, 0, e])
        R.append([q[i] + n * h - z, q[i] + n * h + z, q[i] - n * h + z, q[i] - n * h - z])
    return p.liga(R, mat, tampas=tampas)


def chapa(p, cortes, mat, m=None, em=(0, 0, 0)):
    """Chapa que cresce para -x: cortes (distância, y de baixo, y de cima, meia espessura). O último trecho é o gume."""
    return p.liga([[(-x, a, z), (-x, b, z), (-x, b, -z), (-x, a, -z)] for x, a, b, z in cortes], mat, m=m, em=em)


def crescente(p, cortes, mat, fio=.09):
    """Lâmina de machado, de baixo para cima, com o gume em -x: cortes (y, x das costas, x do chanfro, x do gume, meia espessura[, queda]).
    Lados: 0 frente, 1 chanfro da frente, 2 gume, 3 chanfro de trás, 4 trás, 5 costas."""
    R = []
    for c in cortes:
        y, b, g, e, t = c[:5]; q = c[5] if len(c) > 5 else 0; f = min(fio, t)
        R.append([(-b, y + q * b, t), (-g, y + q * g, t), (-e, y + q * e, f), (-e, y + q * e, -f), (-g, y + q * g, -t), (-b, y + q * b, -t)])
    return p.liga(R, mat)


def haste(p, topo, corpo, pega, anel, base=-6.5, r=.85, nos=(7.5,)):
    """Cabo comprido das ferramentas, com a pega onde fica a mão."""
    p.torno([(2.8, r), (topo, r)], 8, corpo); p.torno([(-4, r + .2), (3.2, r + .2)], 8, pega)
    for y in (-4.1, 3.2, *nos): p.torno([(y - .45, r + .55), (y + .45, r + .55)], 8, anel)
    p.torno([(base - .4, r * .5), (base + .3, r + .75), (base + 1.4, r + .85), (-4.5, r + .1)], 6, anel)


def base_stiflerita():
    c = Parte('cabo'); haste(c, 15.5, 'grafite', 'couro', 'ouro_velho'); return c


def bloco_da_forja(c, y=17.0, w=4.2, h=5.0):
    """O bloco do meio: grafite, cinta de ouro e a brasa olhando para os dois lados."""
    c.caixa((0, y, 0), (w, h, 4.0), 'grafite', chanfro=.6); c.caixa((0, y - h / 2, 0), (w + .7, 1.0, 4.6), 'ouro_velho'); c.caixa((0, y + h / 2, 0), (w + .7, 1.0, 4.6), 'ouro_velho')
    for s in (-1, 1): c.torno([(0, 1.35), (.5, 1.35), (.9, .85)], 6, lambda l, t: 'brasa_viva' if t or l < 0 else 'ouro_velho', m=rot('x', 90 * s), em=(0, y, s * 1.95))


def picareta_de_stiflerita():
    c = base_stiflerita(); bloco_da_forja(c); miolo = Parte('miolo'); fora = [c, miolo]
    for s, lado in ((-1, 'esquerda'), (1, 'direita')):
        arco = lambda d: [(s * 1.9, 17.2 + d), (s * 5.2, 17.0 + d), (s * 8.6, 15.4 + d * .9), (s * 11.6, 12.4 + d * .5)]
        barra(miolo, [(x, y, h, .75) for (x, y), h in zip(arco(0), (.7, .8, .65, .2))], 'brasa')
        a = Parte(lado, (s * 2, 17, 0), abre=(0, .45, 0)); barra(a, [(x, y, h, e) for (x, y), h, e in zip(arco(1.35), (.95, 1.0, .85, .3), (1.5, 1.4, 1.1, .3))], lambda l, t: 'gume' if t == 2 or l == 0 else 'chapa_pico')
        b = Parte(lado + '_baixo', (s * 2, 17, 0), abre=(0, -.35, 0)); barra(b, [(x, y, h, e) for (x, y), h, e in zip(arco(-1.35), (.8, .85, .7, .25), (1.5, 1.4, 1.1, .3))], lambda l, t: 'gume' if t == 2 else 'chapa_pico')
        fora += [a, b]; barra(c, [(s * 5.3, 14.2, .85, 1.75), (s * 5.7, 19.4, .85, 1.75)], 'ouro_velho')
    return fora


def machado_de_stiflerita():
    c = base_stiflerita(); bloco_da_forja(c, 16.5, 4.0, 6.2)
    c.caixa((3.2, 16.5, 0), (2.6, 4.0, 3.0), 'grafite'); c.caixa((5.0, 16.5, 0), (1.6, 5.0, 3.8), 'ouro_velho')
    miolo = Parte('miolo'); chapa(miolo, [(1.8, 16.0, 17.0, .8), (6, 15.9, 17.1, .7), (10.6, 16.0, 17.0, .4)], 'brasa')
    m = lambda l, t: {1: 'gume', 2: 'gume', 3: 'gume', 5: 'grafite_escuro', -1: 'grafite_escuro', -2: 'grafite_escuro'}.get(l, 'chapa_machado')
    cima = Parte('cima', (0, 16.5, 0), abre=(0, .55, 0)); crescente(cima, [(17.1, 1.9, 8.4, 11.0, 1.4), (18.8, 1.9, 8.3, 10.9, 1.4), (20.4, 3.4, 8.0, 10.4, 1.3), (22.6, 5.6, 7.8, 9.4, 1.0), (25.2, 6.9, 7.2, 7.5, .3)], m)
    baixo = Parte('baixo', (0, 16.5, 0), abre=(0, -.55, 0)); crescente(baixo, [(6.6, 6.6, 6.9, 7.2, .3), (9.4, 5.2, 7.7, 9.5, 1.0), (12.0, 3.4, 8.0, 10.6, 1.3), (14.2, 1.9, 8.3, 11.0, 1.4), (15.9, 1.9, 8.4, 11.0, 1.4)], m)
    c.caixa((-4.2, 16.5, 0), (1.5, 9.4, 3.5), 'ouro_velho')
    return [c, miolo, cima, baixo]


def pa_de_stiflerita():
    c = base_stiflerita(); c.caixa((0, 14.6, 0), (4.6, 3.2, 3.4), 'grafite', chanfro=.5); c.caixa((0, 16.0, 0), (6.4, 1.1, 3.6), 'ouro_velho')
    for s in (-1, 1): c.torno([(0, 1.0), (.4, 1.0), (.7, .6)], 6, lambda l, t: 'brasa_viva' if t or l < 0 else 'ouro_velho', m=rot('x', 90 * s), em=(0, 14.5, s * 1.65))
    miolo = Parte('miolo'); miolo.lamina([(15.8, -.9, -.7, .7, .9, .45), (23.5, -.8, -.6, .6, .8, .45), (26, -.2, -.1, .1, .2, .2)], 'brasa')
    lado = lambda l, t: {0: 'gume', 4: 'gume', 7: 'gume', 1: 'chapa_pa', 5: 'chapa_pa', -1: 'grafite', -2: 'gume'}.get(l, 'grafite_escuro')
    e = Parte('esquerda', (0, 16, 0), abre=(-.45, 0, 0))
    e.lamina([(16.2, -3.6, -2.6, -.8, -.55, 1.0), (18.4, -4.4, -3.1, -.6, -.35, 1.0), (22.6, -4.4, -3.0, -.85, -.6, .95), (25.4, -3.2, -2.0, -.55, -.35, .8), (28.0, -.4, -.3, -.12, -.06, .2)], lado, fio=.15)
    for s in (-1, 1): c.caixa((0, 19.2, s * 1.1), (6.8, 1.3, .6), 'ouro_velho'); c.caixa((s * 4.3, 19.2, 0), (1.0, 1.8, 2.2), 'ouro_velho')
    return [c, miolo, e, e.espelho('direita', abre=(.45, 0, 0))]


def enxada_de_stiflerita():
    c = base_stiflerita(); bloco_da_forja(c, 17.0, 3.8, 4.4); c.caixa((2.6, 17, 0), (1.8, 3.0, 2.8), 'ouro_velho')
    miolo = Parte('miolo'); barra(miolo, [(-1.7, 17.2, .6, .7), (-5.4, 17.0, .6, .7), (-8.6, 15.2, .5, .5), (-10.0, 12.6, .2, .3)], 'brasa')
    cima = Parte('cima', (0, 17, 0), abre=(0, .4, 0)); barra(cima, [(-1.7, 18.4, .9, 1.4), (-5.6, 18.2, .95, 1.4), (-9.6, 16.0, .8, 1.7), (-11.4, 11.4, .15, 2.0)], lambda l, t: 'gume' if t == 2 else 'chapa_pico')
    baixo = Parte('baixo', (0, 17, 0), abre=(0, -.3, 0)); barra(baixo, [(-1.7, 16.0, .7, 1.4), (-5.2, 15.7, .7, 1.4), (-7.6, 14.3, .5, 1.5), (-9.2, 11.8, .12, 1.8)], lambda l, t: 'gume' if t == 2 else 'chapa')
    barra(c, [(-4.6, 14.5, .7, 1.75), (-4.8, 19.6, .7, 1.75)], 'ouro_velho')
    return [c, miolo, cima, baixo]


def base_velarita(topo=13.5):
    c = Parte('cabo'); haste(c, topo, 'cabo_indigo', 'cabo_indigo', 'prata', base=-5.6)
    g = Parte('gema', (0, -8, 0), boia=((0, .25, 0), 80, 0), gira=('y', 160)); g.cristal((0, -10, 0), (0, -6.6, 0), 1.8, 1.8, 'ciano', ombro=.5); return [c, g]


def garra(c, y, r=2.2, h=3.4):
    """Quatro dedos de prata em volta do núcleo, que flutua sem tocar neles."""
    c.torno([(y - 2.0, 1.2), (y - 1.2, 1.7), (y - .7, 1.2)], 8, 'prata')
    for k in range(4): c.liga([[(-w, yy, z), (w, yy, z), (w, yy, z - .7), (-w, yy, z - .7)] for yy, w, z in ((y - 1.4, .5, 1.6), (y + h * .25, .55, r + .35), (y + h * .7, .4, r + .1), (y + h, .06, r - .7))], 'prata', m=rot('y', 45 + 90 * k))


def nucleo(y, t=3.0):
    n = Parte('nucleo', (0, y, 0), gira=('y', 120), boia=((0, .2, 0), 90, 0)); n.cristal((0, y - t * .75, 0), (0, y + t * .75, 0), t, t, 'ciano', ombro=.5); return n


def caco(nome, a, b, w, e, i, ab, vira=0, mat='cristal', **k):
    """Um cristal solto, entre dois pontos."""
    a, b = np.array([*a, 0.0]), np.array([*b, 0.0]); p = Parte(nome, (a + b) / 2, boia=((0, .22, 0), 90, .17 * i), abre=ab, **k); p.cristal(a, b, w, e, mat, ombro=.35, vira=vira); return p


def arco(nome, pontos, de, ate, corte0, corte1, mat, **k):
    """Um pedaço da lâmina curva de cristal: pontos (x, y, meia altura, meia espessura), do trecho de até ate (0 a 1), com as pontas cortadas na diagonal."""
    q = np.array(pontos, float); c = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(q[:, :2], axis=0), axis=1))]); c /= c[-1]
    no = lambda s: np.array([np.interp(s, c, q[:, i]) for i in range(4)])
    def anel(s, corte):
        fora = []
        for n, z in ((1, 0), (.35, 1), (-.35, 1), (-1, 0), (-.35, -1), (.35, -1)):
            a = no(np.clip(s + corte * n, 0, 1)); d = no(min(s + .06, 1))[:2] - no(max(s - .06, 0))[:2]; d /= np.linalg.norm(d); f = np.array([-d[1], d[0]]) * (-1 if d[0] < 0 else 1)
            fora.append([*(a[:2] + f * n * a[2]), z * a[3]])
        return fora
    S = [de] + [x for x in c if de + .05 < x < ate - .05] + [ate]; p = Parte(nome, (*no((de + ate) / 2)[:2], 0), **k)
    p.liga([anel(s, corte0 if i == 0 else corte1 if i == len(S) - 1 else 0) for i, s in enumerate(S)], mat); return p


# frente e trás com a veia; o corte mostra a fratura acesa
FACES_ARCO = lambda l, t: {-1: 'fratura', -2: 'fratura', 0: 'cristal_claro', 5: 'cristal_claro', 1: 'veia_pico', 4: 'veia_pico'}.get(l, 'cristal')


def picareta_de_velarita():
    """A lâmina em arco partida em três de cada lado: o mesmo cristal da espada, curvado."""
    f = base_velarita(); garra(f[0], 15.4); f.append(nucleo(16.8))
    for s in (-1, 1):
        pts = [(s * x, y, h, e) for (x, y), h, e in zip(ARCO_PICO, (1.5, 1.9, 2.0, 1.7, 1.15, .04), (1.0, 1.3, 1.35, 1.15, .8, .04))]
        for i, (a, b, c0, c1) in enumerate(((0, .34, 0, .035), (.39, .68, .035, -.035), (.73, 1, -.035, 0))):
            f.append(arco(f'arco{i}{"e" if s < 0 else "d"}', pts, a, b, c0, c1, FACES_ARCO, boia=((0, .12 * i + .04, 0), 90, -.12 * i), abre=(s * (.2 + .75 * i), .15 - .35 * i, 0)))
    return f


def machado_de_velarita():
    f = base_velarita(); garra(f[0], 14.6); f.append(nucleo(16.0))
    m = lambda l, t: {1: 'cristal_claro', 2: 'cristal_claro', 3: 'cristal_claro', 5: 'fratura', -1: 'fratura', -2: 'fratura'}.get(l, 'veia_machado')
    for i, (c, ab) in enumerate((([(6.0, 6.6, 6.9, 7.2, .2), (9.0, 4.6, 7.4, 9.6, .9), (12.2, 2.9, 7.8, 10.7, 1.2, .1)], (-.8, -1.0, 0)),
                                 ([(13.1, 2.7, 7.9, 11.0, 1.2, .1), (15.6, 2.7, 8.2, 11.6, 1.25, 0), (17.6, 2.7, 7.9, 11.0, 1.2, -.1)], (-1.6, 0, 0)), ([(18.5, 2.9, 7.8, 10.7, 1.2, -.1), (21.6, 4.6, 7.4, 9.6, .9), (24.8, 6.6, 6.9, 7.2, .2)], (-.8, 1.0, 0)))):
        p = Parte(f'gume{i}', (-6, 16, 0), boia=((-.18, 0, 0), 90, .2 * i), abre=ab); crescente(p, c, m); f.append(p)
    f.append(caco('contra0', (2.4, 16.8), (7.2, 18.4), 2.4, 2.0, 1, (.7, .3, 0), mat='cristal_claro')); f.append(caco('contra1', (2.6, 14.8), (5.6, 13.4), 1.6, 1.4, 2, (.6, -.3, 0)))
    return f


def pa_de_velarita():
    f = base_velarita(12.6); c = f[0]; c.torno([(12.2, 1.3), (13.2, 1.7), (14.0, 1.1)], 8, 'prata')
    for s in (-1, 1): barra(c, [(s * .9, 13.4, .8, .9), (s * 3.2, 14.4, .7, .8), (s * 4.6, 16.6, .1, .1)], 'prata')
    n = Parte('nucleo'); n.torno([(13.6, .55), (22, .45)], 4, 'energia'); f.append(n)
    face = lambda l, t: {-1: 'fratura', -2: 'fratura', 1: 'cristal_veia', 5: 'cristal_veia', 2: 'cristal', 6: 'cristal'}.get(l, 'cristal_claro')
    for i, (c, ab) in enumerate((([(15.0, -2.2, -1.0, 1.0, 2.2, .9, 0), (17.6, -3.9, -1.5, 1.5, 3.9, 1.15, 0), (20.4, -4.1, -1.6, 1.6, 4.1, 1.05, .34)], (0, 0, 0)), ([(21.7, -4.1, -1.6, 1.6, 4.1, 1.05, .34), (24.2, -3.3, -1.2, 1.2, 3.3, .9, 0), (28.0, -.08, -.03, .03, .08, .08, 0)], (0, 1.4, 0)))):
        p = Parte(f'lamina{i}', (0, 18, 0), boia=((0, .2 * i + .03, 0), 90, 0), abre=ab); p.lamina(c, face); f.append(p)
    return f


def enxada_de_velarita():
    f = base_velarita(); garra(f[0], 15.4); f.append(nucleo(16.8))
    pts = [(-x, y, h, e) for (x, y), h, e in zip([(2.3, 17.5), (4.6, 18.2), (7.4, 18.0), (9.8, 16.4), (11.2, 14.0), (12.0, 10.8)], (1.4, 1.7, 1.75, 1.5, 1.0, .1), (1.0, 1.3, 1.6, 2.1, 2.5, 2.6))]
    for i, (a, b, c0, c1) in enumerate(((0, .42, 0, .04), (.47, 1, .04, 0))): f.append(arco(f'arco{i}', pts, a, b, c0, c1, FACES_ARCO, boia=((0, .16 * i + .04, 0), 90, -.12 * i), abre=(-.3 - .9 * i, .1 - .3 * i, 0)))
    f.append(caco('contra', (2.2, 17.2), (6.0, 18.4), 2.0, 1.8, 2, (.6, .3, 0), mat='cristal_claro')); return f


def halo(y, r, gordo=.8, n=12, sobe=1.6):
    h = Parte('halo', (0, y, 0), gira=('y', 200), tomba=('z', 13), boia=((0, .2, 0), 100, 0), abre=(0, sobe, 0)); h.argola(r, gordo, .75, n, 'sol', em=(0, y, 0))
    for k in range(6): h.liga([[(-w, yy, z), (w, yy, z), (w, -yy, z), (-w, -yy, z)] for w, yy, z in ((.45, .35, r - .2), (.55, .35, r + .3), (.03, .03, r + (1.5 if k % 2 == 0 else .9)))], 'sol', m=rot('y', 60 * k), em=(0, y, 0))
    return h


def base_soberanio(topo=15.2):
    c = Parte('cabo'); haste(c, topo, 'marfim', 'cabo_real', 'ouro', base=-5.4); c.torno([(-7.6, .2), (-6.8, 1.0), (-5.8, 1.0)], 8, 'violeta'); return c


def sol(c, y, r=2.3, z=.7):
    for s in (1, -1): c.torno([(0, r), (.75, r), (1.05, r * .8)], 8, 'ouro', m=rot('x', 90 * s), em=(0, y, s * z)); c.torno([(0, r * .54), (.5, r * .48), (.95, r * .2)], 8, 'violeta', m=rot('x', 90 * s), em=(0, y, s * (z + .9)))
    c.caixa((0, y, 0), (r * 1.7, r * 1.5, z * 2.2), 'ouro')


def coroa(c, y, r=1.9, k=6, h=2.4):
    for i in range(k): c.liga([[(-w, yy, z), (w, yy, z), (w, yy, z - .5), (-w, yy, z - .5)] for yy, w, z in ((y, r * .55, r), (y + 1.2, r * .6, r + .3), (y + (h if i % 2 == 0 else h * .7), .08, r + .6))], 'ouro_claro' if i % 2 == 0 else 'ouro', m=rot('y', 360 / k * i))


def picareta_de_soberanio():
    c = base_soberanio(); sol(c, 16.6); coroa(c, 18.2); f = [c]
    for s, nome in ((-1, 'asa_e'), (1, 'asa_d')):
        a = Parte(nome, (s * 1.8, 16.6, 0), vira=('z', 1.0, s * 8, 110))
        barra(a, [(s * 1.6, 17.0, 1.35, .95), (s * 5.4, 17.4, 1.25, .85), (s * 9.2, 15.8, .95, .65), (s * 12.8, 11.8, .06, .06)], lambda l, t: 'marfim_gume' if t == 2 else 'marfim')
        barra(a, [(s * 1.6, 18.5, .5, 1.3), (s * 5.7, 18.9, .5, 1.2), (s * 9.9, 16.9, .45, .95), (s * 13.4, 11.9, .06, .06)], 'ouro_claro')
        for z in (1, -1): a.liga([[(s * x, y - h, z * e), (s * x, y + h, z * e), (s * x, y + h, z * .3), (s * x, y - h, z * .3)] for x, y, h, e in ((2.2, 17.0, .4, 1.2), (5.6, 17.3, .38, 1.1), (9.2, 15.7, .25, .85), (10.8, 14.0, .05, .5))], 'luz_violeta')
        pena(a, s, (2.0, 15.6), (8.2, 13.2), 1.3, .6); pena(a, s, (1.8, 14.8), (5.4, 12.0), 1.1, .5); f.append(a)
    return f + [halo(9.6, 3.0)]


def machado_de_soberanio():
    c = base_soberanio(); sol(c, 16.4); coroa(c, 18.0)
    a = Parte('lamina', (-1.8, 16.4, 0), abre=(-.6, 0, 0))
    crescente(a, [(5.6, 6.0, 6.2, 6.4, .15), (8.4, 5.6, 7.6, 9.6, .8), (11.4, 4.2, 8.2, 10.8, .95), (14.4, 1.6, 8.4, 11.3, 1.0), (16.4, 1.6, 8.5, 11.5, 1.0), (18.4, 1.6, 8.4, 11.3, 1.0), (21.4, 4.2, 8.2, 10.8, .95), (24.4, 5.6, 7.6, 9.6, .8), (27.2, 6.0, 6.2, 6.4, .15)],
              lambda l, t: {1: 'marfim_fio', 2: 'marfim_fio', 3: 'marfim_fio', 5: 'ouro_claro'}.get(l, 'marfim_lamina'))
    for s in (1, -1):
        a.liga([[(-x, y0, s * z), (-x, y1, s * z), (-x, y1, s * .4), (-x, y0, s * .4)] for x, y0, y1, z in ((2, 15.8, 17.0, 1.45), (6.4, 15.9, 16.9, 1.4), (8.4, 16.35, 16.45, 1.1))], 'luz_violeta')
        for u in (1, -1): a.liga([[(-x, 16.4 + u * y0, s * z), (-x, 16.4 + u * y1, s * z), (-x, 16.4 + u * y1, s * .4), (-x, 16.4 + u * y0, s * .4)] for x, y0, y1, z in ((2, 1.2, 2.1, 1.35), (4.6, 2.2, 3.2, 1.3), (6.6, 5.0, 6.2, 1.2), (6.9, 8.6, 8.8, .9))], 'ouro')
    b = Parte('asa_d', (1.8, 16.4, 0), vira=('z', 1.2, 14, 110))
    for r, p, w in (((1.4, 15.4), (5.4, 13.8), 1.4), ((1.5, 16.4), (7.0, 16.6), 1.6), ((1.5, 17.4), (7.4, 20.0), 1.8)): pena(b, 1, r, p, w, .7)
    return [c, a, b, halo(9.4, 3.0)]


def pa_de_soberanio():
    c = base_soberanio(13); c.torno([(12.4, 1.3), (13.4, 1.9), (14.6, 1.6)], 8, 'ouro'); coroa(c, 14.2, 1.8, 6, 2.6)
    for s in (1, -1): c.torno([(0, 1.0), (.5, .9), (.9, .3)], 8, 'violeta', m=rot('x', 90 * s), em=(0, 13.6, s * 1.4))
    l = Parte('lamina'); face = lambda q, t: {1: 'marfim_lamina', 5: 'marfim_lamina', -1: 'ouro', 3: 'ouro', 7: 'ouro'}.get(q, 'marfim_fio')
    l.lamina(fatia([(14.4, -1.8, -.9, .9, 1.8, .85), (17.2, -4.0, -2.4, 2.4, 4.0, .9), (22.2, -4.2, -2.5, 2.5, 4.2, .85), (25.4, -2.6, -1.4, 1.4, 2.6, .65), (28.2, -.1, -.05, .05, .1, .08)], 2.4), face, fio=.3)
    for s in (1, -1): l.liga([[(-w, y, s * z), (w, y, s * z), (w, y, s * .4), (-w, y, s * .4)] for y, w, z in ((15, .5, 1.25), (22.4, .4, 1.15), (26, .05, .7))], 'luz_violeta')
    return [c, l, halo(9.2, 3.0)]


def enxada_de_soberanio():
    c = base_soberanio(); sol(c, 16.6, 2.0); coroa(c, 18.0, 1.7)
    a = Parte('asa_e', (-1.6, 16.6, 0), vira=('z', 1.0, -7, 110))
    barra(a, [(-1.4, 17.0, 1.2, .9), (-5.6, 17.6, 1.15, 1.0), (-9.4, 15.8, .95, 1.3), (-11.4, 11.0, .08, 1.5)], lambda l, t: 'marfim_gume' if t == 2 else 'marfim')
    barra(a, [(-1.4, 18.4, .45, 1.25), (-5.9, 19.0, .45, 1.3), (-10.2, 16.9, .4, 1.55), (-12.0, 11.2, .06, 1.6)], 'ouro_claro')
    for z in (1, -1): a.liga([[(-x, y - h, z * e), (-x, y + h, z * e), (-x, y + h, z * .3), (-x, y - h, z * .3)] for x, y, h, e in ((2.0, 17.1, .38, 1.15), (5.6, 17.4, .35, 1.25), (8.4, 16.0, .06, 1.2))], 'luz_violeta')
    pena(a, -1, (1.8, 15.4), (6.8, 13.0), 1.2, .6)
    b = Parte('asa_d', (1.6, 16.6, 0), vira=('z', 1.0, 10, 110)); pena(b, 1, (1.4, 16.6), (5.2, 18.6), 1.5, .7)
    return [c, a, b, halo(9.6, 3.0)]


# --- paxel: uma alabarda. O machado de um lado, o bico da picareta do outro e a pá na ponta, em volta do mesmo miolo. ---
def ponta_de_pa(y, w, alto, t=.95):
    """Metade esquerda da pá que coroa o paxel, da base para a ponta."""
    return [(y, -w * .62, -w * .45, -.6, -.4, t), (y + alto * .22, -w, -w * .66, -.55, -.35, t), (y + alto * .58, -w * .92, -w * .6, -.7, -.5, t * .9), (y + alto, -.3, -.22, -.1, -.05, .2)]


def paxel_de_stiflerita():
    c = base_stiflerita(); bloco_da_forja(c, 16.5, 4.2, 5.6)
    m = lambda l, t: {1: 'gume', 2: 'gume', 3: 'gume', 5: 'grafite_escuro', -1: 'grafite_escuro', -2: 'grafite_escuro'}.get(l, 'chapa_machado')
    miolo = Parte('miolo'); chapa(miolo, [(1.8, 16.0, 17.0, .8), (6, 15.9, 17.1, .7), (10.0, 16.0, 17.0, .4)], 'brasa')
    barra(miolo, [(1.9, 17.0, .7, .75), (5.2, 16.8, .8, .75), (8.4, 15.2, .65, .75), (11.2, 12.2, .2, .75)], 'brasa')
    miolo.lamina([(19.4, -.8, -.6, .6, .8, .42), (25.6, -.7, -.5, .5, .7, .42), (28, -.2, -.1, .1, .2, .2)], 'brasa')
    cima = Parte('cima', (0, 16.5, 0), abre=(-.2, .5, 0)); crescente(cima, [(17.1, 1.9, 7.8, 10.4, 1.35), (19.0, 2.6, 7.7, 10.2, 1.3), (21.2, 4.9, 7.4, 9.2, 1.0), (23.6, 6.5, 6.8, 7.1, .3)], m)
    baixo = Parte('baixo', (0, 16.5, 0), abre=(-.2, -.5, 0)); crescente(baixo, [(8.2, 6.2, 6.5, 6.8, .3), (11.0, 4.6, 7.4, 9.2, 1.0), (13.8, 2.3, 7.7, 10.3, 1.3), (15.9, 1.9, 7.8, 10.4, 1.35)], m)
    c.caixa((-3.9, 16.5, 0), (1.4, 8.4, 3.4), 'ouro_velho')
    arco_ = lambda d: [(1.9, 17.0 + d), (5.2, 16.8 + d), (8.4, 15.2 + d * .9), (11.2, 12.2 + d * .5)]
    a = Parte('bico', (2, 17, 0), abre=(.1, .4, 0)); barra(a, [(x, y, h, e) for (x, y), h, e in zip(arco_(1.35), (.95, 1.0, .85, .3), (1.5, 1.4, 1.1, .3))], lambda l, t: 'gume' if t == 2 or l == 0 else 'chapa_pico')
    b = Parte('bico_baixo', (2, 17, 0), abre=(.1, -.3, 0)); barra(b, [(x, y, h, e) for (x, y), h, e in zip(arco_(-1.35), (.8, .85, .7, .25), (1.5, 1.4, 1.1, .3))], lambda l, t: 'gume' if t == 2 else 'chapa_pico')
    barra(c, [(5.1, 14.0, .8, 1.75), (5.5, 19.2, .8, 1.75)], 'ouro_velho')
    lado = lambda l, t: {0: 'gume', 4: 'gume', 7: 'gume', 1: 'chapa_pa', 5: 'chapa_pa', -1: 'grafite', -2: 'gume'}.get(l, 'grafite_escuro')
    e = Parte('pa_esquerda', (0, 19, 0), abre=(-.35, .2, 0)); e.lamina(ponta_de_pa(19.4, 3.3, 10.4), lado, fio=.15)
    for s in (-1, 1): c.caixa((0, 21.0, s * 1.05), (5.4, 1.1, .5), 'ouro_velho')
    return [c, miolo, cima, baixo, a, b, e, e.espelho('pa_direita', abre=(.35, .2, 0))]


def paxel_de_velarita():
    f = base_velarita(); garra(f[0], 14.8); f.append(nucleo(16.2))
    m = lambda l, t: {1: 'cristal_claro', 2: 'cristal_claro', 3: 'cristal_claro', 5: 'fratura', -1: 'fratura', -2: 'fratura'}.get(l, 'veia_machado')
    for i, (c, ab) in enumerate((([(7.6, 6.2, 6.5, 6.8, .2), (10.4, 4.4, 7.2, 9.2, .9), (13.6, 2.8, 7.6, 10.4, 1.2, .1)], (-.8, -.8, 0)), ([(14.6, 2.7, 7.7, 10.7, 1.2, .1), (17.6, 2.7, 7.7, 10.7, 1.2, -.1)], (-1.5, 0, 0)), ([(18.6, 2.8, 7.6, 10.4, 1.2, -.1), (21.4, 4.6, 7.2, 9.2, .9), (24.2, 6.2, 6.5, 6.8, .2)], (-.8, .8, 0)))):
        p = Parte(f'gume{i}', (-6, 16, 0), boia=((-.16, 0, 0), 90, .2 * i), abre=ab); crescente(p, c, m); f.append(p)
    pts = [(x, y - .6, h, e) for (x, y), h, e in zip(ARCO_PICO, (1.4, 1.75, 1.85, 1.6, 1.1, .04), (1.0, 1.25, 1.3, 1.1, .8, .04))]
    for i, (a, b, c0, c1) in enumerate(((0, .45, 0, .035), (.5, 1, .035, 0))): f.append(arco(f'bico{i}', pts, a, b, c0, c1, FACES_ARCO, boia=((0, .14 * i + .04, 0), 90, -.12 * i), abre=(.2 + .8 * i, .1 - .3 * i, 0)))
    face = lambda l, t: {-1: 'fratura', -2: 'fratura', 1: 'veia_reta', 5: 'veia_reta', 2: 'cristal', 6: 'cristal'}.get(l, 'cristal_claro')
    p = Parte('pa', (0, 21, 0), boia=((0, .25, 0), 90, .5), abre=(0, 1.3, 0)); p.lamina([(20.0, -.9, -.4, .4, .9, .7, 0), (22.0, -2.9, -1.1, 1.1, 2.9, 1.1, 0), (25.2, -2.7, -1.0, 1.0, 2.7, 1.0, 0), (30.4, -.08, -.03, .03, .08, .08, 0)], face); f.append(p)
    return f


def paxel_de_soberanio():
    c = base_soberanio(); sol(c, 16.4)
    a = Parte('lamina', (-1.8, 16.4, 0), abre=(-.6, 0, 0))
    crescente(a, [(7.2, 5.8, 6.0, 6.2, .15), (9.8, 5.2, 7.2, 9.0, .8), (12.4, 3.6, 7.7, 10.1, .95), (15.0, 1.6, 7.9, 10.6, 1.0), (16.4, 1.6, 8.0, 10.8, 1.0), (17.8, 1.6, 7.9, 10.6, 1.0), (20.4, 3.6, 7.7, 10.1, .95), (23.0, 5.2, 7.2, 9.0, .8), (25.6, 5.8, 6.0, 6.2, .15)],
              lambda l, t: {1: 'marfim_fio', 2: 'marfim_fio', 3: 'marfim_fio', 5: 'ouro_claro'}.get(l, 'marfim_lamina'))
    for s in (1, -1):
        a.liga([[(-x, y0, s * z), (-x, y1, s * z), (-x, y1, s * .4), (-x, y0, s * .4)] for x, y0, y1, z in ((2, 15.8, 17.0, 1.45), (6.0, 15.9, 16.9, 1.4), (7.9, 16.35, 16.45, 1.1))], 'luz_violeta')
        for u in (1, -1): a.liga([[(-x, 16.4 + u * y0, s * z), (-x, 16.4 + u * y1, s * z), (-x, 16.4 + u * y1, s * .4), (-x, 16.4 + u * y0, s * .4)] for x, y0, y1, z in ((2, 1.2, 2.1, 1.35), (4.3, 2.2, 3.2, 1.3), (6.1, 4.6, 5.7, 1.2), (6.4, 7.6, 7.8, .9))], 'ouro')
    b = Parte('asa_d', (1.8, 16.4, 0), vira=('z', 1.0, 8, 110))
    barra(b, [(1.6, 16.8, 1.3, .95), (5.2, 17.1, 1.2, .85), (8.8, 15.5, .9, .65), (12.2, 11.6, .06, .06)], lambda l, t: 'marfim_gume' if t == 2 else 'marfim')
    barra(b, [(1.6, 18.2, .5, 1.3), (5.5, 18.5, .5, 1.2), (9.5, 16.6, .45, .95), (12.8, 11.7, .06, .06)], 'ouro_claro')
    for z in (1, -1): b.liga([[(x, y - h, z * e), (x, y + h, z * e), (x, y + h, z * .3), (x, y - h, z * .3)] for x, y, h, e in ((2.2, 16.8, .4, 1.2), (5.4, 17.0, .38, 1.1), (8.8, 15.4, .25, .85), (10.4, 13.7, .05, .5))], 'luz_violeta')
    pena(b, 1, (1.8, 15.0), (6.6, 12.6), 1.2, .55)
    coroa(c, 18.2, 1.6, 6, 2.2)
    l = Parte('pa', (0, 19, 0), abre=(0, .8, 0)); face = lambda q, t: {1: 'marfim_lamina', 5: 'marfim_lamina', -1: 'ouro', 3: 'ouro', 7: 'ouro'}.get(q, 'marfim_fio')
    l.lamina(fatia([(18.8, -1.3, -.7, .7, 1.3, .8), (21.4, -3.0, -1.7, 1.7, 3.0, .85), (25.4, -2.9, -1.6, 1.6, 2.9, .75), (30.6, -.1, -.05, .05, .1, .08)], 2.4), face, fio=.3)
    for s in (1, -1): l.liga([[(-w, y, s * z), (w, y, s * z), (w, y, s * .4), (-w, y, s * .4)] for y, w, z in ((19.4, .45, 1.15), (25.0, .38, 1.05), (28.4, .05, .7))], 'luz_violeta')
    return [c, a, b, l, halo(9.2, 3.0)]


def cetro_da_coroa():
    """Uma coroa na ponta de um cetro: cinco pontas, cinco ferramentas, em volta do cristal da liga, que flutua no meio."""
    c = Parte('cabo'); haste(c, 14.0, 'marfim', 'cabo_real', 'ouro', base=-6.5, nos=(8.2,)); c.torno([(-9.4, .2), (-8.3, 1.1), (-7.0, 1.1)], 8, 'violeta')
    c.torno([(11.6, 1.2), (12.4, 1.7), (13.2, 1.2)], 8, 'ouro_claro')
    c.torno([(13.0, 1.2), (14.0, 2.4), (15.0, 3.5)], 10, 'ouro_claro'); c.torno([(15.0, 3.7), (16.9, 3.7)], 10, 'marfim'); c.torno([(16.8, 3.95), (17.4, 3.95)], 10, 'ouro_claro'); c.torno([(14.8, 3.95), (15.3, 3.95)], 10, 'ouro_claro')
    for k in range(5): m = rot('y', 72 * k); c.torno([(0, .8), (.45, .7), (.75, .25)], 6, 'violeta', m=m @ rot('x', 90), em=np.array(m) @ (0, 16.05, 3.5))
    f = [c]
    for k in range(5):
        m = rot('y', 72 * k); d = m @ np.array([0, 0, 1.0]); p = Parte(f'ponta{k}', d * 3.5 + (0, 17.2, 0), abre=tuple(d * 1.2 + (0, .3, 0)))
        # a ponta: marfim por fora, com a quina no meio, e ouro por dentro e na ponta
        p.liga([[(-w, y, z), (0, y, z + .5), (w, y, z), (0, y, z - g)] for y, w, z, g in ((17.2, 1.9, 3.2, .4), (18.6, 1.55, 3.5, .5), (20.2, 1.8, 3.9, .6), (22.0, 1.25, 4.5, .55), (25.4, .05, 5.5, .05))], lambda l, t: ('ouro_claro' if t == 3 else 'marfim_lamina') if l in (0, 1) else 'ouro_claro', m=m); f.append(p)
    g = Parte('cristal', (0, 23.4, 0), gira=('y', 140), boia=((0, .35, 0), 90, 0), abre=(0, 1.4, 0)); g.cristal((0, 18.6, 0), (0, 29.4, 0), 4.4, 4.4, 'violeta', ombro=.42); f.append(g)
    return f + [halo(11.0, 3.2)]


FERRAMENTAS = ('espada', 'picareta', 'machado', 'pa', 'enxada')
def cristais_de_velarita():
    """Prisão de cristal: cacos que saem do chão em volta do alvo e se fecham sobre ele. A origem é o chão."""
    f = []; face = lambda l, t: {0: 'cristal_claro', 3: 'fratura'}.get(l, 'cristal')
    for i, (a, r, h, w, fecha) in enumerate(((0, 9, 25, 6, 4.5), (52, 10, 16, 4.6, 2), (100, 9, 21, 5.4, 3.5), (150, 10, 14, 4.2, 1.5), (192, 9, 23, 5.8, 4), (246, 10, 17, 4.6, 2.5), (300, 9.5, 20, 5.2, 3))):
        p = Parte(f'cristal{i}'); p.cristal((r, -4, 0), (r - fecha, h, 0), w, w * .85, face, ombro=.45, cauda=.75, m=rot('y', a)); f.append(p)
        q = Parte(f'broto{i}'); q.cristal((r + 2.4, -2, 0), (r + 4.4, h * .36, 0), w * .55, w * .5, 'cristal_claro', ombro=.4, cauda=.7, m=rot('y', a + 16)); f.append(q)
    return f


def corte_de_soberanio():
    """Corte de luz: um crescente fino, com o fio violeta na frente (x negativo) e a cauda aberta."""
    p = Parte('corte'); n = 12; c = []
    for i in range(-n, n + 1):
        y = i * 2.2; frente = 15 - y * y / 58; tras = min(9.5 - y * y / 95, frente - .25); c.append((y, tras, tras + (frente - tras) * .45, frente, max(.08, .9 * (1 - (i / n) ** 2))))
    crescente(p, c, lambda l, t: {1: 'luz_violeta', 2: 'luz_violeta', 3: 'luz_violeta'}.get(l, 'sol')); return [p]


CLAROS = {'marfim': 'marfim_claro', 'marfim_lamina': 'marfim_lamina_clara'}


def _clareia(faz):
    def f():
        partes = faz()
        for p in partes:
            for q in p.faces: q.mat = CLAROS.get(q.mat, q.mat)
        return partes
    return f


# As três espadas foram aprovadas pelo Felipe em 27/12: forma e cor não mudam.
ARMAS = {n: globals()[n] if n.startswith('espada') else _clareia(globals()[n]) for n in [f'{f}_de_{m}' for m in ('stiflerita', 'velarita', 'soberanio') for f in FERRAMENTAS] + [f'paxel_de_{m}' for m in ('stiflerita', 'velarita', 'soberanio')] + ['cetro_da_coroa']}

# O que os poderes deixam no mundo por um instante. Só a malha: não são itens.
EFEITOS = {n: globals()[n] for n in ('cristais_de_velarita', 'corte_de_soberanio')}
