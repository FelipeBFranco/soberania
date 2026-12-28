"""Como cada material das armas é pintado: tom pela posição no espaço, borda clara em cima e escura embaixo, desgaste, e a luz que ele solta."""
import numpy as np
from malha import ruido


def rampa(*hexas): return np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in hexas], float)


GRAFITE = rampa('15161c', '20222a', '2d3039', '3b3f4a', '4c515e', '646b7a', '8a93a3', 'b4bcc9')
OURO_VELHO = rampa('3a2110', '5c3716', '85541f', 'ad7629', 'cf9a3c', 'e8bf62', 'fbe39a')
COURO = rampa('1c1113', '2b1a19', '3d2622', '52342c', '6a4638')
BRASA = rampa('5a1206', '96230a', 'd2470e', 'f37a17', 'ffae35', 'ffdc7a', 'fff6d0')
ROXO = rampa('24093f', '3b1468', '55209a', '7236c4', '9558e2', 'b985f5', 'dcbcff', 'f6ebff')
PRATA = rampa('34385a', '565d85', '7d86b0', 'a5aed0', 'c9d1ea', 'e8edfb', 'ffffff')
CIANO = rampa('0d4a78', '1579a8', '22aed4', '4fd8ee', '9ef2fb', 'e6ffff')
INDIGO = rampa('141029', '1f1940', '2d2558', '3f3575', '564a94')
MARFIM = rampa('86623a', 'b8935c', 'dcbc84', 'f2dba8', 'fdecc4', 'fff5d9', 'fffdf2')
OURO = rampa('6b3b0c', '9a5c14', 'c78322', 'e8a935', 'fbcb55', 'ffe68c', 'fffbd8')
VIOLETA = rampa('2e0f58', '4c1a8c', '6f2cc0', '9549e6', 'b978fa', 'dcb2ff', 'f8ecff')
LUZ_SOL = rampa('e8a935', 'fbcb55', 'ffe68c', 'fff3c0', 'ffffff')


def tinge(r, tom):
    return r[np.clip(np.round(tom * (len(r) - 1)), 0, len(r) - 1).astype(int)]


def _sai(cor, luz=None):
    return cor.astype(np.uint8), (np.zeros_like(cor) if luz is None else np.clip(luz, 0, 255)).astype(np.uint8)


def metal(r, base=.42, veio=(1.2, .35, 1.2), forca=.16, fio=.24, some=.22, risco=.05, semente=1, luz_=0):
    """Metal batido: manchas compridas, borda viva em cima, sombra embaixo e um risco claro aqui e ali."""
    def f(P, n, borda, luz, fu, fv):
        t = base + forca * (ruido(P, veio, semente) - .5) + .07 * (ruido(P, (2, 2, 2), semente + 5) - .5) + .10 * (fv - .5)
        fora = borda < .5
        t = np.where(fora, t + np.where(luz > 0, fio * luz, some * luz), t)
        t = np.where((ruido(P, (2, .6, 2), semente + 9) > 1 - risco) & ~fora, t + .2, t)
        c = tinge(r, t); return _sai(c, c * luz_)
    return f


def fio_de_corte(r, base=.72, semente=3, luz_=0):
    """O chanfro afiado: claro, com dentes de uso."""
    def f(P, n, borda, luz, fu, fv):
        t = base + .16 * (ruido(P, (1, .8, 1), semente) - .5) + np.where(borda < .5, .16 * np.sign(luz + .3), 0)
        c = tinge(r, t); return _sai(c, c * luz_)
    return f


def couro(P, n, borda, luz, fu, fv):
    """Tira enrolada no cabo, na diagonal."""
    volta = (P[..., 1] * 1.0 + (P[..., 0] - P[..., 2]) * .35) % 1.6
    t = np.where(volta < .45, .05, np.where(volta < .95, .85, .5)) + .12 * (ruido(P, (2, 2, 2), 4) - .5)
    return _sai(tinge(COURO, t))


def enrolado(r, fita, passo=2.0):
    """Cabo com fita metálica em espiral."""
    def f(P, n, borda, luz, fu, fv):
        volta = (P[..., 1] + (P[..., 0] - P[..., 2]) * .5) % passo
        cor = tinge(r, .45 + .3 * (ruido(P, (2, 1, 2), 6) - .5) + np.where(borda < .5, .2 * luz, 0))
        return _sai(np.where((volta < .55)[..., None], tinge(fita, np.where(borda < .5, .85, .62)), cor))
    return f


def _raios(P, linhas):
    """Distância no plano xy até o traço mais perto, com a largura dele descontada."""
    d = np.full(P.shape[:2], 99.0); q = np.stack([np.abs(P[..., 0]), P[..., 1]], -1)
    for (x0, y0), (x1, y1), g0, g1 in linhas:
        a, e = np.array([x0, y0]), np.array([x1 - x0, y1 - y0]); s = np.clip(((q - a) @ e) / (e @ e), 0, 1)
        d = np.minimum(d, np.linalg.norm(q - a - s[..., None] * e, axis=-1) - (g0 + (g1 - g0) * s))
    return d


def rachado(fundo, linhas, rampa_luz=BRASA, meio=.9, halo=.42, forca=.9):
    """Um material com rachaduras acesas por cima: miolo claro, beira escura."""
    def f(P, n, borda, luz, fu, fv):
        cor, br = fundo(P, n, borda, luz, fu, fv); d = _raios(P, linhas)
        t = np.where(d < -.12, meio, np.where(d < .12, .55, .2)); aceso = d < halo; c = tinge(rampa_luz, t)
        beira = (d >= halo) & (d < halo + .45)
        cor = np.where(aceso[..., None], c, np.where(beira[..., None], cor * .55, cor))
        return _sai(cor, np.where(aceso[..., None], c * forca * np.where(d < .12, 1, .45)[..., None], 0))
    return f


def fogo(r=BRASA, base=.6, escala=(1.6, .7, 1.6), forca=.6, luz_=1.0, semente=7):
    """Matéria toda acesa, com manchas."""
    def f(P, n, borda, luz, fu, fv):
        t = base + forca * (ruido(P, escala, semente) - .5) + .15 * (ruido(P, (2, 2, 2), semente + 1) - .5)
        c = tinge(r, t); return _sai(c, c * luz_ * np.clip(t + .25, .2, 1)[..., None])
    return f


def cristal(r=ROXO, base=.42, veia=None, semente=11, luz_=.14, claro=.0):
    """Facetas lisas: escuro embaixo e claro na ponta, um reflexo largo na diagonal, quina clara e, se houver, a veia acesa."""
    def f(P, n, borda, luz, fu, fv):
        lado = .16 * n[1] - .10 * np.sign(n[0]) * (abs(n[0]) > .3) + .04 * np.sign(n[2])
        diag = (P[..., 1] + P[..., 0] * 1.3 + 40) % 7.5
        t = base + claro + lado + .012 * (P[..., 1] - 18) + np.where(diag < 1.1, .22, np.where((diag > 1.8) & (diag < 2.3), .14, 0))
        t = np.where(borda < .5, t + .17, t); cor = tinge(r, np.clip(t, 0, 1)); br = cor * luz_
        if veia:
            d = _raios(P, veia); a = d < .16; c = tinge(CIANO, np.where(d < -.05, .85, .45)); cor = np.where(a[..., None], c, cor); br = np.where(a[..., None], c * .55, br)
        return _sai(cor, br)
    return f


def gema(r, luz_=.75, semente=13):
    def f(P, n, borda, luz, fu, fv):
        t = .5 + .22 * (n[1] * .7 - n[0] * .5) + .3 * (ruido(P, (2, 2, 2), semente) - .5) + np.where(borda < .5, .25 * luz, 0)
        c = tinge(r, np.clip(t, 0, 1)); return _sai(c, c * luz_)
    return f


def rebites(fundo, r, passo=2.0, desvio=0.0, eixo=0, cruz=1, alvo=0.0, meio=.55):
    """Cabeças de rebite em fila numa face."""
    def f(P, n, borda, luz, fu, fv):
        cor, br = fundo(P, n, borda, luz, fu, fv); a = (np.abs(P[..., eixo]) + desvio) % passo - passo / 2; b = P[..., cruz] - alvo
        dentro = (np.abs(a) < meio) & (np.abs(b) < meio); topo = dentro & (b > 0)
        cor = np.where(dentro[..., None], tinge(r, np.where(topo, .95, .55)), cor); return cor.astype(np.uint8), br
    return f
