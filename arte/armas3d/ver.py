"""Desenha as armas fora do jogo, com a mesma luz que o jogo dá às entidades, para conferir antes de abrir o Minecraft."""
import math
import numpy as np
from PIL import Image
from malha import rot

L0, L1 = (np.array(v) / np.linalg.norm(v) for v in ((.2, 1, -.7), (-.2, 1, .7)))


def onda(t, along): return 1.0


def move(p, t, golpe):
    """A mesma conta de ToolMotion.java: devolve (matriz, deslocamento) da parte no tique t; golpe vai de 0 a 1."""
    m = p.mov; R = np.eye(3); d = np.zeros(3)
    fase = lambda per, f=0: 2 * math.pi * ((t % per) / per + f)
    if 'boia' in m: v, per, f = m['boia']; d = d + np.array(v) * math.sin(fase(per, f))
    if 'abre' in m: d = d + np.array(m['abre']) * golpe
    if 'gira' in m: e, per = m['gira']; R = R @ rot(e, math.degrees(fase(abs(per))) * (1 if per > 0 else -1))
    if 'vira' in m: e, parado, aberto, per = m['vira']; R = rot(e, parado * math.sin(fase(per)) + aberto * golpe) @ R
    if 'tomba' in m: e, g = m['tomba']; R = rot(e, g) @ R
    return R, d


def desenha(partes, tex, bri, vista, escala, tam, centro=(0, 0, 0), t=0, golpe=0, fundo=(38, 34, 46), claro=1.0, ss=2, persp=0, brilho=1.0, pulso=None):
    W, H = tam[0] * ss, tam[1] * ss; k = escala * ss
    T, B = np.asarray(tex)[..., :3].astype(float), np.asarray(bri)[..., :3].astype(float); th, tw = T.shape[:2]
    img = np.empty((H, W, 3)); img[:] = fundo; zb = np.full((H, W), -1e9); luz = np.zeros((H, W, 3))
    for p in partes:
        R, d = move(p, t, golpe); piv = np.array(p.pivo, float); M = vista @ R
        base = vista @ (piv + d - np.array(centro, float))
        for f in p.faces:
            v = (f.v - piv) @ M.T + base; n = M @ f.n
            if persp: s = persp / (persp - v[:, 2]); v = np.c_[v[:, 0] * s, v[:, 1] * s, v[:, 2]]
            a, b = v[2] - v[0], v[3] - v[1]
            if a[0] * b[1] - a[1] * b[0] <= 0: continue
            nm = R @ f.n; sh = min(1, .4 + .6 * (max(0, nm @ L0) + max(0, nm @ L1))) * claro
            if f.aceso: sh = 1
            X, Y = W / 2 + v[:, 0] * k, H / 2 - v[:, 1] * k
            for tri in ((0, 1, 2), (0, 2, 3)):
                x, y, z = X[list(tri)], Y[list(tri)], v[list(tri), 2]; uv = f.uv[list(tri)] * (tw, th)
                a0, a1, b0, b1 = max(0, int(x.min())), min(W, int(x.max()) + 2), max(0, int(y.min())), min(H, int(y.max()) + 2)
                det = (y[1] - y[2]) * (x[0] - x[2]) + (x[2] - x[1]) * (y[0] - y[2])
                if a0 >= a1 or b0 >= b1 or abs(det) < 1e-9: continue
                gx, gy = np.meshgrid(np.arange(a0, a1) + .5, np.arange(b0, b1) + .5)
                l0 = ((y[1] - y[2]) * (gx - x[2]) + (x[2] - x[1]) * (gy - y[2])) / det; l1 = ((y[2] - y[0]) * (gx - x[2]) + (x[0] - x[2]) * (gy - y[2])) / det; l2 = 1 - l0 - l1
                Z = l0 * z[0] + l1 * z[1] + l2 * z[2]; dentro = (l0 >= -1e-6) & (l1 >= -1e-6) & (l2 >= -1e-6) & (Z > zb[b0:b1, a0:a1])
                if not dentro.any(): continue
                tu = np.clip((l0 * uv[0, 0] + l1 * uv[1, 0] + l2 * uv[2, 0]).astype(int), 0, tw - 1); tv = np.clip((l0 * uv[0, 1] + l1 * uv[1, 1] + l2 * uv[2, 1]).astype(int), 0, th - 1)
                g = brilho * (pulso(f, p, t, golpe) if pulso else (.12 if 'marfim' in f.mat else .8))
                img[b0:b1, a0:a1][dentro] = np.minimum(255, T[tv, tu][dentro] * sh); luz[b0:b1, a0:a1][dentro] = B[tv, tu][dentro] * g; zb[b0:b1, a0:a1][dentro] = Z[dentro]
    img = np.minimum(255, img + luz)
    return Image.fromarray(img.astype(np.uint8)).resize(tam, Image.LANCZOS)


def vista(guinada, caimento=0, giro=0): return rot('z', giro) @ rot('x', caimento) @ rot('y', guinada)
