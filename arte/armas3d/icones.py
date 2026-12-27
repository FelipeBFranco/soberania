"""O ícone de 16 pixels, tirado da própria malha: cada pixel fica com a cor que mais aparece nele, e um contorno escuro fecha a silhueta."""
import numpy as np
from PIL import Image
import ver
from malha import rot

CONTORNO = {'stiflerita': (15, 16, 22), 'velarita': (24, 9, 44), 'soberanio': (62, 38, 22), 'coroa': (62, 38, 22)}


def h(c): return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


# As espadas têm detalhe demais para 16 pixels: o ícone é desenhado à parte, na diagonal. s anda do cabo para a ponta, d atravessa a lâmina.
def _stiflerita(s, d):
    if s <= -12: return 'e8bf62' if d <= 0 else 'ad7629'
    if s <= -8: return ('6a4638' if s % 4 < 2 else '3d2622') if abs(d) <= 1 else None
    if s <= -5: return None if abs(d) > 6 else ('fbe39a' if d < -4 else 'cf9a3c') if abs(d) >= 5 else ('ffae35' if abs(d) <= 1 else '4c515e' if d < 0 else '2d3039')
    if s > 13 - abs(d) * 1.4 or abs(d) > 3: return None
    if s in (2, 3): return 'e8bf62' if d < 0 else 'ad7629'
    if d == 0: return 'ffdc7a' if s % 6 < 3 else 'f37a17'
    return {-1: '3b3f4a', -2: '646b7a', -3: 'b4bcc9', 1: '2d3039', 2: '4c515e', 3: '8a93a3'}[d] if not (abs(d) == 1 and s % 8 == 0) else 'd2470e'


def _velarita(s, d):
    if s <= -13: return '4fd8ee' if d <= 0 else '1579a8'
    if s <= -8: return ('bbc3da' if s % 4 < 2 else '2d2558') if abs(d) <= 1 and s > -12 else None
    r = abs(d)
    if r <= 5 and s in (-6, -5) or r in (5, 6) and -6 < s <= -2: return 'e8edfb' if d < 0 else 'a5aed0'
    if s < -4 or s > 14 - r * 1.8 or r > 3: return None
    if s - d in (1, 2, 7, 8) and r: return None if r == 3 else '24093f'
    if d == 0: return '9ef2fb'
    return {-1: 'b985f5', -2: 'dcbcff', -3: 'f6ebff', 1: '7236c4', 2: '9558e2', 3: '55209a'}[d]


def _soberanio(s, d):
    r = abs(d)
    if s <= -13: return 'dcb2ff' if d <= 0 else '6f2cc0'
    if s <= -8: return ('e8a935' if s % 4 < 1 else '6f2cc0') if r <= 1 and s > -12 else None
    if s <= -4 and r <= 1: return 'dcb2ff' if d <= 0 else '9549e6'
    if 2 <= r <= 7 and -7 + (r - 2) * .9 <= s <= -4.6 + (r - 2) * .9: return ('ffe68c' if d < 0 else 'e8a935') if s < -5.6 + (r - 2) * .9 else ('fff5d9' if d < 0 else 'f2dba8')
    if s <= -4 or s > 14 - r * 1.8 or r > 2: return None
    if s <= -2: return 'fbcb55' if d < 0 else 'c78322'
    return {0: 'b978fa' if s < 10 else 'fff5d9', -1: 'fffdf2', -2: 'fff5d9', 1: 'f2dba8', 2: 'dcbc84'}[d]


ESPADAS = {'espada_de_stiflerita': _stiflerita, 'espada_de_velarita': _velarita, 'espada_de_soberanio': _soberanio}


def icone(nome, partes, T, B, lado=16):
    if nome in ESPADAS:
        fora = np.zeros((16, 16, 4), np.uint8)
        for y in range(1, 15):
            for x in range(1, 15):
                c = ESPADAS[nome](x - y, x + y - 15)
                if c: fora[y, x] = (*h(c), 255)
        return contorna(fora, nome)
    K = 16; v = rot('z', -45)
    pts = np.concatenate([(f.v @ v.T)[:, :2] for p in partes for f in p.faces]); a, b = pts.min(0), pts.max(0); esc = (lado - 2) / max(b - a); c = v.T @ np.array([*(a + b) / 2, 0])
    chave = (255, 0, 255); g = np.asarray(ver.desenha(partes, T, B, v, esc * K, (lado * K, lado * K), c, fundo=chave, ss=1, claro=1.25)).astype(int)
    fora = np.zeros((lado, lado, 4), np.uint8)
    for y in range(lado):
        for x in range(lado):
            q = g[y * K:y * K + K, x * K:x * K + K].reshape(-1, 3); q = q[~((q == chave).all(1))]
            if len(q) < K * K * .42: continue
            grupos, n = np.unique(q // 40, axis=0, return_counts=True); m = q[(q // 40 == grupos[n.argmax()]).all(1)].mean(0); fora[y, x] = (*m, 255)
    return contorna(fora, nome)


def contorna(fora, nome):
    cheio = fora[..., 3] > 0; viz = np.zeros_like(cheio)
    viz[1:] |= cheio[:-1]; viz[:-1] |= cheio[1:]; viz[:, 1:] |= cheio[:, :-1]; viz[:, :-1] |= cheio[:, 1:]
    fora[viz & ~cheio] = (*CONTORNO[nome.split('_')[-1]], 255)
    return Image.fromarray(fora)
