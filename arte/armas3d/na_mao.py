"""Como a arma fica na mão, fora do jogo: refaz as contas do jogo para a primeira e a terceira pessoa. Uso: python na_mao.py saida.png arma [arma...]"""
import json, sys
import numpy as np
from PIL import Image
from malha import Parte, Face, atlas, rot
import armas, gerar, ver


def T(x, y, z): m = np.eye(4); m[:3, 3] = (x, y, z); return m
def R(e, g): m = np.eye(4); m[:3, :3] = rot(e, g); return m
def S(*s): return np.diag([*s, 1.0])


def vista_do_item(nome, ctx, esq):
    d = gerar.vistas(nome)[ctx]; a, b, c = d['rotation']; x, y, z = (np.array(d['translation']) / 16); k = -1 if esq else 1
    return T(k * x, y, z) @ R('x', a) @ R('y', k * b) @ R('z', k * c) @ S(*d['scale']) @ S(1 / 16, 1 / 16, 1 / 16)


def leva(partes, M, t=12, golpe=0):
    fora = []
    for p in partes:
        r, d = ver.move(p, t, golpe); q = Parte(p.nome); piv = np.array(p.pivo)
        for f in p.faces:
            v = (f.v - piv) @ r.T + piv + d; v = np.c_[v, np.ones(4)] @ M.T; g = Face(v[:, :3] * 16, f.mat); g.uv = f.uv; g.aceso = f.mat in gerar.ACESOS; q.faces.append(g)
        fora.append(q)
    return fora


def boneco(braco):
    corpo = Parte('corpo'); cx = lambda x, y, z, w, h, d: corpo.caixa((-(x + w / 2), 24 - (y + h / 2), z + d / 2), (w, h, d), 'grafite_escuro')
    cx(-4, -8, -4, 8, 8, 8); cx(-4, 0, -2, 8, 12, 4); cx(-4, 12, -2, 4, 12, 4); cx(0, 12, -2, 4, 12, 4)
    for s in (-1, 1):
        b = Parte('b'); b.caixa((0, 4, 0), (4, 12, 4), 'couro'); M = S(-1, -1, 1) @ T(0, -1.5, 0) @ T(s * 5 / 16, 2 / 16, 0) @ R('x', braco if s < 0 else 0) @ T(s / 16, 0, 0) @ S(1 / 16, 1 / 16, 1 / 16)
        for f in b.faces: corpo.faces.append(Face(((np.c_[f.v, np.ones(4)] @ M.T)[:, :3] * 16), f.mat))
    return [corpo]


def terceira(nome, partes, braco=-18, esq=False):
    s = 1 if esq else -1
    M = S(-1, -1, 1) @ T(0, -1.5, 0) @ T(s * 5 / 16, 2 / 16, 0) @ R('x', braco) @ R('x', -90) @ R('y', 180) @ T(-s * -1 / 16 if False else (-1 if esq else 1) / 16, .125, -.625)
    return leva(partes, M @ vista_do_item(nome, 'thirdperson_lefthand' if esq else 'thirdperson_righthand', esq))


def primeira(nome, partes, esq=False):
    k = -1 if esq else 1; return leva(partes, T(k * .56, -.52, -.72) @ vista_do_item(nome, 'firstperson_lefthand' if esq else 'firstperson_righthand', esq))


if __name__ == '__main__':
    nomes = sys.argv[2:]; P = {n: armas.ARMAS[n]() for n in nomes}; extra = {'boneco': boneco(-18)}; tx, br = atlas({**P, **extra}, armas.MATERIAIS); W = 420; F = Image.new('RGB', (W * 4 + 100, W * len(nomes)))
    for i, n in enumerate(nomes):
        cena = extra['boneco'] + terceira(n, P[n]) + terceira(n, P[n], 0, True)
        for j, v in enumerate((ver.vista(180 + 35, 12), ver.vista(-60, 8), ver.vista(90 + 180, 0))): F.paste(ver.desenha(cena, tx, br, v, 7.5, (W, W), (0, 18, 0)), (j * W, i * W))
        # primeira pessoa: câmera na origem, campo de 70 graus
        ps = [q for e in (False, True) for q in primeira(n, P[n], e)]; H = 295; foc = H / 2 / np.tan(np.radians(35))
        for q in ps:
            for f in q.faces: z = np.minimum(f.v[:, 2] / 16, -.05); f.v = np.c_[f.v[:, 0] / 16 / -z, f.v[:, 1] / 16 / -z, 1 / z * -1]
        F.paste(ver.desenha(ps, tx, br, np.eye(3), foc, (W + 100, H)), (3 * W, i * W + 60))
    F.save(sys.argv[1])
