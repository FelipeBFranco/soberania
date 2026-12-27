"""Pincel das peles dos moradores: rampas de cor, sombra por face e por material, camada de fora e mapa de brilho. Quem desenha cada um é o skins_da_corte.py."""
import colorsys, math, os, struct, zlib

CAIXAS = {  # u, v, largura, altura, fundo na textura 64 x 64; [0] corpo, [1] camada de fora
    'cabeca': ((0, 0, 8, 8, 8), (32, 0, 8, 8, 8)), 'corpo': ((16, 16, 8, 12, 4), (16, 32, 8, 12, 4)),
    'braco_d': ((40, 16, 4, 12, 4), (40, 32, 4, 12, 4)), 'braco_e': ((32, 48, 4, 12, 4), (48, 48, 4, 12, 4)),
    'perna_d': ((0, 16, 4, 12, 4), (0, 32, 4, 12, 4)), 'perna_e': ((16, 48, 4, 12, 4), (0, 48, 4, 12, 4))}
FACES = ('dir', 'frente', 'esq', 'tras', 'cima', 'baixo')
VOLTA = ('dir', 'frente', 'esq', 'tras')
LUZ = {'frente': .25, 'dir': -.35, 'esq': -.45, 'tras': -.55, 'cima': .9, 'baixo': -1.7}

def acaso(*n):
    """De 0 a 1, sempre o mesmo para os mesmos números."""
    h = 2166136261
    for k in n: h = ((h ^ (int(k) & 0xffff)) * 16777619) & 0xffffffff
    h ^= h >> 13; h = (h * 1274126177) & 0xffffffff
    return ((h ^ (h >> 16)) & 0xffff) / 65535
def hexa(c): return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) if isinstance(c, str) else tuple(c)
def mistura(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))
def rampa(base, contraste=1.0):
    """Nove tons, do escuro (0) ao claro (8). A sombra puxa para o violeta e a luz para o dourado, como na capital."""
    h, s, v = colorsys.rgb_to_hsv(*(k / 255 for k in hexa(base))); fora = []
    for i in range(9):
        t = (i - 4) / 4 * contraste; alvo = .74 if t < 0 else .12; f = abs(t) * (.16 if t < 0 else .12)
        d = ((alvo - h + .5) % 1) - .5; hh = (h + d * f) % 1
        ss = min(1, s * (1 + .22 * -t) + (.05 * -t if t < 0 else 0)); vv = v * (1 + .62 * t) if t < 0 else v + (1 - v) * .46 * t + v * .10 * t
        fora.append(tuple(round(255 * k) for k in colorsys.hsv_to_rgb(hh, max(0, ss), max(.015, min(1, vv)))))
    return fora

class Material:
    def __init__(s, base, tipo='pano', contraste=1.0): s.r = rampa(base, contraste); s.tipo = tipo
    def cor(s, nivel):
        """nivel -4 a 4, em meios passos: poucos tons, como pintura à mão."""
        k = max(0, min(8, round((nivel + 4) * 2) / 2)); a = int(k)
        return s.r[a] if a == k else tuple(round(c) for c in mistura(s.r[a], s.r[a + 1], .5))
    def nivel(s, x, y, l, a, face, semente):
        n = LUZ[face] + (0 if face in ('cima', 'baixo') else .55 - 1.25 * y / max(1, a - 1))
        if face in VOLTA and l > 2 and x in (0, l - 1): n -= .45                          # a quina dobra para longe
        if s.tipo == 'pano':
            n += (.55 if (x * 5 + semente) % 7 in (0, 3) else -.45 if (x * 5 + semente) % 7 == 5 else 0) * (.35 + .65 * y / max(1, a))    # dobras que crescem para baixo
            n += (acaso(x, y, semente) - .5) * .55
        elif s.tipo == 'metal':
            n += 1.25 if x + y in (1, 2) and face != 'baixo' else -.7 if y == a - 1 else 0; n += .5 if (x - y) % 6 == 1 else 0; n += (acaso(x, y, semente) - .5) * .35
        elif s.tipo == 'couro': n += (acaso(x // 2, y // 2, semente) - .5) * 1.1 + (acaso(x, y, semente) - .5) * .5
        elif s.tipo == 'pele': n = n * .62 + (acaso(x, y, semente) - .5) * .28
        elif s.tipo == 'cabelo': n += (.9 if acaso(x, semente) > .68 else -.65 if acaso(x, semente) < .3 else 0) + (acaso(x, y, semente) - .5) * .7
        elif s.tipo == 'pelo': n += (acaso(x, y, semente) - .5) * 2.2
        return n

class Pele:
    def __init__(s, semente, fino=False): s.px = [(0, 0, 0, 0)] * 4096; s.luz = [(0, 0, 0, 0)] * 4096; s.semente = semente; s.fino = fino
    def caixa(s, parte, fora):
        u, v, l, a, f = CAIXAS[parte][fora]
        return (u, v, 3 if s.fino and parte.startswith('braco') else l, a, f)
    def face(s, parte, face, fora=0):
        u, v, l, a, f = s.caixa(parte, fora)
        return {'cima': (u + f, v, l, f), 'baixo': (u + f + l, v, l, f), 'dir': (u, v + f, f, a), 'frente': (u + f, v + f, l, a), 'esq': (u + f + l, v + f, f, a), 'tras': (u + 2 * f + l, v + f, l, a)}[face]
    def _i(s, parte, face, x, y, fora):
        X, Y, l, a = s.face(parte, face, fora)
        return (Y + y) * 64 + X + x if 0 <= x < l and 0 <= y < a else None
    def ponto(s, parte, face, x, y, m, dn=0, fora=0):
        """Um pixel do material, com a sombra do lugar mais dn."""
        i = s._i(parte, face, x, y, fora)
        if i is None: return
        X, Y, l, a = s.face(parte, face, fora)
        s.px[i] = m.cor(m.nivel(x, y, l, a, face, s.semente + sum(map(ord, parte[:4])) + 7 * fora) + dn) + (255,); s.luz[i] = (0, 0, 0, 0)
    def area(s, parte, face, x, y, l, a, m, dn=0, fora=0):
        for j in range(y, y + a):
            for i in range(x, x + l): s.ponto(parte, face, i, j, m, dn, fora)
    def volta(s, parte, y, a, m, dn=0, fora=0, faces=VOLTA):
        for f in faces: s.area(parte, f, 0, y, 9, a, m, dn, fora)
    def toda(s, parte, m, dn=0, fora=0): s.volta(parte, 0, 12, m, dn, fora, FACES)
    def apaga(s, parte, face, x, y, l=1, a=1, fora=1):
        for j in range(y, y + a):
            for i in range(x, x + l):
                k = s._i(parte, face, i, j, fora)
                if k is not None: s.px[k] = s.luz[k] = (0, 0, 0, 0)
    def brilho(s, parte, face, x, y, cor, forca=1.0, fora=0, miolo=0.0):
        """Pixel de runa, lente ou cristal: aceso no escuro."""
        i = s._i(parte, face, x, y, fora)
        if i is None: return
        c = mistura(hexa(cor), (255, 255, 255), miolo); s.px[i] = tuple(round(k) for k in c) + (255,); s.luz[i] = tuple(round(k * forca) for k in c) + (255,)
    def desenho(s, parte, face, x, y, linhas, chave, fora=0):
        """Desenho por letras: '.' pula; a letra leva a (material, dn) ou a uma cor de brilho ('#rrggbb', força[, miolo])."""
        for j, linha in enumerate(linhas):
            for i, c in enumerate(linha):
                if c == '.' or c == ' ': continue
                q = chave[c]
                if isinstance(q, Material): s.ponto(parte, face, x + i, y + j, q, 0, fora)
                elif isinstance(q[0], Material): s.ponto(parte, face, x + i, y + j, q[0], q[1], fora)
                else: s.brilho(parte, face, x + i, y + j, q[0], q[1], fora, q[2] if len(q) > 2 else 0)
    def sombra(s, parte, face, x, y, l, a, quanto, fora=0):
        """Escurece o que já está pintado: a sombra de uma peça sobre outra."""
        for j in range(y, y + a):
            for i in range(x, x + l):
                k = s._i(parte, face, i, j, fora)
                if k is not None and s.px[k][3]:
                    r, g, b, al = s.px[k]; s.px[k] = (round(r * (1 - quanto)), round(g * (1 - quanto)), round(b * (1 - quanto * .8)), al)
    def gravar(s, pasta, nome):
        png(os.path.join(pasta, nome + '.png'), s.px)
        aceso = os.path.join(pasta, nome + '_brilho.png')
        if any(p[3] for p in s.luz): png(aceso, s.luz)
        elif os.path.exists(aceso): os.remove(aceso)

def png(caminho, px, l=64, a=64):
    linhas = b''.join(b'\0' + b''.join(bytes(p) for p in px[y * l:(y + 1) * l]) for y in range(a))
    ch = lambda t, c: struct.pack('>I', len(c)) + t + c + struct.pack('>I', zlib.crc32(t + c))
    open(caminho, 'wb').write(b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', l, a, 8, 6, 0, 0, 0)) + ch(b'IDAT', zlib.compress(linhas, 9)) + ch(b'IEND', b''))
