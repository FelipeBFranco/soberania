"""Malha das armas 3D: peças feitas de anéis ligados um ao outro (chapa, cristal, cabo, argola), a textura pintada face a face e o
atlas. Medidas em pixels de modelo (16 por bloco). A peça fica de pé: y sobe do cabo para a ponta, x é a largura, z a espessura; a origem é a mão."""
import math, zlib
import numpy as np
from PIL import Image

DENS = 2  # pixels de textura por pixel de modelo


def rot(eixo, graus):
    a = math.radians(graus); c, s = math.cos(a), math.sin(a)
    return np.array({'x': [[1, 0, 0], [0, c, -s], [0, s, c]], 'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]], 'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[eixo], float)


class Face:
    __slots__ = ('v', 'mat', 'n', 'uv', 'brilha', 'aceso', 'viva')

    def __init__(self, v, mat):
        self.v = np.array(v, float); self.mat = mat; self.brilha = self.aceso = False; self.viva = (True,) * 4
        n = np.cross(self.v[2] - self.v[0], self.v[3] - self.v[1]); self.n = n / (np.linalg.norm(n) or 1)


class Parte:
    """Um pedaço que se mexe inteiro. mov: ver ToolMotion no bridge."""

    def __init__(self, nome, pivo=(0, 0, 0), **mov):
        self.nome, self.pivo, self.mov, self.faces = nome, tuple(pivo), mov, []

    # --- formas ---
    def liga(self, aneis, mat, tampas=(True, True), m=None, em=(0, 0, 0)):
        """Liga anéis de mesmo número de cantos. mat: material, ou função (lado, trecho) -> material; lado -1 e -2 são as tampas."""
        g = mat if callable(mat) else (lambda lado, trecho: mat)
        R = [np.array(a, float) for a in aneis]
        if m is not None: R = [a @ np.array(m).T for a in R]
        R = [a + np.array(em, float) for a in R]; k = len(R[0])
        for i in range(len(R) - 1):
            meio = (R[i].mean(0) + R[i + 1].mean(0)) / 2
            for j in range(k):
                q = [R[i][j], R[i][(j + 1) % k], R[i + 1][(j + 1) % k], R[i + 1][j]]
                self.poe(q, g(j, i), meio)
        dentro = (R[0].mean(0) + R[-1].mean(0)) / 2
        for ponta, a, lado in ((0, R[0], -1), (1, R[-1], -2)):
            if not tampas[ponta]: continue
            perto = R[1].mean(0) if ponta == 0 else R[-2].mean(0)
            for t in range(1, k - 1, 2):
                self.poe([a[0], a[t], a[t + 1], a[(t + 2) % k] if t + 2 < k else a[0]], g(lado, 0), perto)
        return self

    def poe(self, q, mat, de_dentro=None):
        if mat is None: return
        q = [np.array(p, float) for p in q]
        f = Face(q, mat)
        area = np.linalg.norm(np.cross(f.v[2] - f.v[0], f.v[3] - f.v[1])) / 2
        if area < 0.004: return
        if de_dentro is not None and np.dot(f.n, f.v.mean(0) - de_dentro) < 0: f = Face([q[0], q[3], q[2], q[1]], mat)
        self.faces.append(f)

    def caixa(self, c, t, mat, m=None, afina=(1, 1), chanfro=0):
        """Caixa de centro c e tamanho t; afina encolhe o topo em x e z; chanfro corta os quatro cantos em pé."""
        x, y, z = (np.array(t) / 2)
        def anel(yy, fx, fz):
            X, Z, h = x * fx, z * fz, chanfro
            if not h: return [(-X, yy, Z), (X, yy, Z), (X, yy, -Z), (-X, yy, -Z)]
            return [(-X, yy, Z - h), (-X + h, yy, Z), (X - h, yy, Z), (X, yy, Z - h), (X, yy, -Z + h), (X - h, yy, -Z), (-X + h, yy, -Z), (-X, yy, -Z + h)]
        return self.liga([anel(-y, 1, 1), anel(y, *afina)], mat, m=m, em=c)

    def torno(self, perfil, lados, mat, achata=1, giro=None, m=None, em=(0, 0, 0)):
        """Peça redonda: perfil é uma lista de (y, raio)."""
        g = 180 / lados if giro is None else giro
        an = [math.radians(g + 360 * i / lados) for i in range(lados)]
        return self.liga([[(r * math.sin(a), y, r * math.cos(a) * achata) for a in an] for y, r in perfil], mat, m=m, em=em)

    def lamina(self, cortes, mat, fio=0.1, m=None, em=(0, 0, 0), tampas=(True, True)):
        """Lâmina de dois gumes. corte: (y, x do gume esquerdo, x do plano esquerdo, x do plano direito, x do gume direito, meia espessura[, inclinação do corte]).
        Lados: 0 e 2 chanfros da frente, 1 plano da frente, 3 gume direito, 4 e 6 chanfros de trás, 5 plano de trás, 7 gume esquerdo."""
        R = []
        for c in cortes:
            y, a, b, d, e, t = c[:6]; s = c[6] if len(c) > 6 else 0; f = min(fio, t)
            R.append([(a, y + s * a, f), (b, y + s * b, t), (d, y + s * d, t), (e, y + s * e, f), (e, y + s * e, -f), (d, y + s * d, -t), (b, y + s * b, -t), (a, y + s * a, -f)])
        return self.liga(R, mat, m=m, em=em, tampas=tampas)

    def cristal(self, base, ponta, largura, espessura, mat, ombro=0.3, cauda=0.0, m=None, em=(0, 0, 0), vira=0):
        """Cristal de seis lados entre dois pontos do plano xy: engrossa até o ombro e fecha em ponta. cauda: quanto a base já tem de largura (0 = ponta dupla)."""
        b, p = np.array(base, float), np.array(ponta, float); L = np.linalg.norm(p - b); d = (p - b) / L
        lado = np.array([d[1], -d[0], 0]); prof = np.array([0, 0, 1.0])
        if vira: a = math.radians(vira); lado, prof = lado * math.cos(a) + prof * math.sin(a), prof * math.cos(a) - lado * math.sin(a)
        seis = [(-1, 0), (-.45, 1), (.45, 1), (1, 0), (.45, -1), (-.45, -1)]
        def anel(t, k): return [b + d * L * t + lado * u * largura / 2 * k + prof * v * espessura / 2 * k for u, v in seis]
        return self.liga([anel(0, max(cauda, .02)), anel(ombro, 1), anel(ombro + (1 - ombro) * .45, .8), anel(1, .02)], mat, m=m, em=em, tampas=(cauda > 0, False))

    def argola(self, raio, larg, esp, lados, mat, m=None, em=(0, 0, 0)):
        """Argola deitada em volta do eixo y."""
        for i in range(lados):
            a0, a1 = (2 * math.pi * k / lados for k in (i, i + 1))
            def anel(a):
                s, c = math.sin(a), math.cos(a)
                return [(r * s, y, r * c) for r, y in ((raio, -larg / 2), (raio, larg / 2), (raio - esp, larg / 2), (raio - esp, -larg / 2))]
            self.liga([anel(a0), anel(a1)], mat, tampas=(False, False), m=m, em=em)
        return self

    def espelho(self, nome, eixo='x', **troca):
        """A mesma parte do outro lado."""
        k = 'xyz'.index(eixo); s = np.ones(3); s[k] = -1
        p = Parte(nome, np.array(self.pivo) * s, **{**self.mov, **troca})
        for f in self.faces: p.faces.append(Face((f.v * s)[::-1], f.mat))
        return p


# --- textura ---
def quinas(partes, graus=16):
    """Marca quais bordas de cada face são quina de verdade: entre duas faces quase no mesmo plano não se pinta borda."""
    limite = math.cos(math.radians(graus))
    for p in partes:
        dono = {}; ch = lambda a: tuple(np.round(a, 2))
        for f in p.faces:
            for i in range(4): dono.setdefault(frozenset((ch(f.v[i]), ch(f.v[(i + 1) % 4]))), []).append(f)
        for f in p.faces: f.viva = tuple(not any(g is not f and np.dot(g.n, f.n) > limite for g in dono[frozenset((ch(f.v[i]), ch(f.v[(i + 1) % 4])))]) for i in range(4))


def ruido(p, escala, semente):
    """Ruído em blocos, igual para pontos simétricos."""
    q = np.floor(np.abs(p) * np.array(escala) + 1e-4).astype(np.int64)
    h = (q[..., 0] * 374761393 + q[..., 1] * 668265263 + q[..., 2] * 2147483647 + semente * 974711) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535


def pinta(face, materiais):
    v, n = face.v, face.n
    sobe = np.array([0, 1.0, 0]); sobe = sobe - n * np.dot(sobe, n)
    if np.linalg.norm(sobe) < 0.35: sobe = np.array([1.0, 0, 0]); sobe = sobe - n * np.dot(sobe, n)
    if np.linalg.norm(sobe) < 0.35: sobe = np.array([0, 0, 1.0]); sobe = sobe - n * np.dot(sobe, n)
    sobe /= np.linalg.norm(sobe); lado = np.cross(sobe, n)
    o = v[0]; U = (v - o) @ lado; V = (v - o) @ sobe
    u0, v1 = U.min(), V.max(); w, h = max(np.ptp(U), .01), max(np.ptp(V), .01)
    tw, th = max(1, round(w * DENS)), max(1, round(h * DENS))
    gx, gy = np.meshgrid((np.arange(tw) + .5) / tw * w + u0, v1 - (np.arange(th) + .5) / th * h)
    P = o + gx[..., None] * lado + gy[..., None] * sobe
    # distância até cada borda da face, com o lado para onde ela olha
    borda = np.full(gx.shape, 99.0); luz = np.zeros(gx.shape); cx, cy = U.mean(), V.mean()
    for i in range(4):
        a, b = np.array([U[i], V[i]]), np.array([U[(i + 1) % 4], V[(i + 1) % 4]]); e = b - a; L = np.linalg.norm(e)
        if L < .2 or not face.viva[i]: continue
        nn = np.array([-e[1], e[0]]) / L
        if np.dot(nn, a - (cx, cy)) < 0: nn = -nn
        d = np.maximum(-((gx - a[0]) * nn[0] + (gy - a[1]) * nn[1]), 0)
        perto = d < borda; borda = np.where(perto, d, borda); luz = np.where(perto, nn[1] * .8 - nn[0] * .45, luz)
    cor, brilho = materiais[face.mat](P, n, borda, luz, (gx - u0) / w, (v1 - gy) / h)
    uv = np.stack([(U - u0) / w * tw, (v1 - V) / h * th], -1)
    return cor, brilho, uv


def atlas(armas, materiais, largura=512):
    """Pinta todas as faces e devolve (textura, brilho). Cada face ganha a sua uv, de 0 a 1."""
    unicas, lista = {}, []
    for partes in armas.values():
        quinas(partes)
        for p in partes:
            for f in p.faces:
                cor, br, uv = pinta(f, materiais); f.brilha = bool(br.any()); f.uv = uv
                chave = (cor.shape, zlib.crc32(cor.tobytes()), zlib.crc32(br.tobytes()))
                if chave not in unicas: unicas[chave] = [cor, br, None]
                lista.append((f, unicas[chave]))
    x = y = alto = 0
    for u in sorted(unicas.values(), key=lambda u: (-u[0].shape[0], -u[0].shape[1])):
        h, w = u[0].shape[:2]
        if x + w + 2 > largura: x, y, alto = 0, y + alto, 0
        u[2] = (x + 1, y + 1); x += w + 2; alto = max(alto, h + 2)
    altura = 64
    while altura < y + alto: altura *= 2
    T = np.zeros((altura, largura, 4), np.uint8); B = np.zeros((altura, largura, 4), np.uint8); B[..., 3] = 255
    for cor, br, (px, py) in unicas.values():
        h, w = cor.shape[:2]
        # um pixel de sobra em volta, para a borda não pegar a cor do vizinho
        T[py - 1:py + h + 1, px - 1:px + w + 1, :3] = np.pad(cor, ((1, 1), (1, 1), (0, 0)), 'edge'); T[py - 1:py + h + 1, px - 1:px + w + 1, 3] = 255
        B[py - 1:py + h + 1, px - 1:px + w + 1, :3] = np.pad(br, ((1, 1), (1, 1), (0, 0)), 'edge')
    for f, u in lista: f.uv = (f.uv + u[2]) / (largura, altura)
    return Image.fromarray(T), Image.fromarray(B)
