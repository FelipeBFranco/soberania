"""O ícone de 16 pixels, desenhado à parte: a malha tem detalhe demais para caber. Um contorno escuro fecha a silhueta."""
import numpy as np
from PIL import Image

CONTORNO = {'stiflerita': (15, 16, 22), 'velarita': (24, 9, 44), 'soberanio': (62, 38, 22), 'coroa': (62, 38, 22)}


def h(c): return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


# As peças ficam na diagonal. s anda do cabo para a ponta, d atravessa a lâmina.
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


# As outras ferramentas: a mesma silhueta nos três metais, com as cores e a marca de cada um.
# borda clara, borda, corpo, corpo escuro, enfeite claro, enfeite escuro, luz clara, luz, cabo claro, cabo escuro
CORES = {'stiflerita': ('b4bcc9', '8a93a3', '4c515e', '2d3039', 'e8bf62', 'ad7629', 'ffdc7a', 'f37a17', '6a4638', '3d2622'),
         'velarita': ('f6ebff', 'dcbcff', '9558e2', '55209a', 'e8edfb', 'a5aed0', '9ef2fb', '22aed4', '564a94', '2d2558'),
         'soberanio': ('fffdf2', 'fff5d9', 'f2dba8', 'dcbc84', 'ffe68c', 'c78322', 'dcb2ff', '9549e6', 'f2dba8', '6f2cc0')}


def _cabo(C, s, d, topo):
    """Cabo na diagonal, com o pomo na ponta de baixo e um anel no meio."""
    if s > topo or d not in (0, 1) and not (s <= -9 and abs(d) <= 1): return None
    if s <= -11: return C[6] if d <= 0 else C[7]
    if s <= -9: return C[4] if d <= 0 else C[5]
    if s in (-3, -2): return C[4] if d == 0 else C[5]
    return C[8] if d == 0 else C[9]


def _braco(C, metal, x, y, lado):
    """Meio arco da picareta, em três fios: borda, luz e corpo. x corre do meio (12) para a ponta (3)."""
    fio = y - 1
    if not (0 <= fio <= 2 and (5, 3, 6)[fio] <= x <= (10, 12, 12)[fio]): return None
    if metal == 'velarita' and x in (6, 9): return C[3] if fio == 1 else None
    if metal == 'stiflerita' and x == 8: return C[4] if lado < 0 else C[5]
    if fio == 0: return C[4] if metal == 'soberanio' else C[0] if lado < 0 else C[1]
    if fio == 1: return C[1] if x <= 4 else (C[6] if x % 3 else C[7]) if metal != 'soberanio' else C[0] if lado < 0 else C[2]
    return C[2] if lado < 0 and metal != 'stiflerita' else C[3] if metal != 'soberanio' else C[7]


def _miolo(C, s, d): return (C[6] if d <= 0 else C[7]) if 7 <= s <= 9 and abs(d) <= 1 else (C[4] if d < 0 else C[5]) if 6 <= s <= 10 and abs(d) <= 2 else None


def _picareta(C, metal, x, y):
    return _miolo(C, x - y, x + y - 15) or _braco(C, metal, x, y, -1) or _braco(C, metal, 15 - y, 15 - x, 1) or _cabo(C, x - y, x + y - 15, 8)


def _enxada(C, metal, x, y):
    s, d = x - y, x + y - 15
    if 3 <= x <= 5 and 2 <= y <= 5 and x - 3 <= 5 - y + 1: return C[0] if x == 3 or y == 5 else C[1] if x == 4 else C[2]
    return _miolo(C, s, d) or _braco(C, metal, x, y, -1) or (C[4] if d <= 3 else C[5]) * (s in (7, 8, 9) and 3 <= d <= 4) or _cabo(C, s, d, 8)


def _machado(C, metal, x, y):
    s, d = x - y, x + y - 15; r = abs(s - 3); meia = 1.6 - .85 * (d + 2)
    if -8 <= d <= -2 and r <= meia:
        if metal == 'velarita' and r == 2 and d > -7: return C[3]
        if d <= -7 or r + 2 > meia and d <= -4: return C[0] if s >= 3 else C[1]
        if metal == 'stiflerita' and d == -2: return C[4] if s > 3 else C[5]
        if r == 0 or metal == 'stiflerita' and r in (2, 3) and d == -5 or r == 1 and d % 2 and metal != 'soberanio': return C[6] if d < -4 else C[7]
        return C[4] if metal == 'soberanio' and d == -3 else C[2] if s > 3 else C[3]
    if 1 <= s <= 5 and abs(d) <= 1: return (C[6] if d <= 0 else C[7]) if 2 <= s <= 4 else C[4] if d < 0 else C[5]
    if 2 <= d <= 3 and 2 <= s <= 4: return C[1] if metal == 'velarita' else C[4] if s > 2 else C[5]
    return _cabo(C, s, d, 6)


def _pa(C, metal, x, y):
    s, d = x - y, x + y - 15; r = abs(d); largo = 3 if 5 <= s <= 9 else 2 if s in (4, 10) else 13 - s
    if s in (2, 3) and r <= 2: return C[4] if d <= 0 else C[5]
    if 4 <= s <= 13 and r <= largo:
        if metal == 'velarita' and s - d in (7, 8) and r: return C[3]
        if metal == 'stiflerita' and s == 5: return C[4] if d <= 0 else C[5]
        if d == 0 and s < 12: return C[6] if s % 4 < 2 else C[7]
        if r == largo: return C[0] if d < 0 else C[1]
        return C[7] if metal == 'stiflerita' and s % 4 == 0 else C[2] if d < 0 else C[3]
    return _cabo(C, s, d, 3)


def _paxel(C, metal, x, y):
    s, d = x - y, x + y - 15; r = abs(d); q = abs(s - 1); meia = 1.6 - .8 * (d + 2)
    if 7 <= s <= 13 and r <= (2 if 8 <= s <= 10 else 1 if s in (7, 11, 12) else 0): return C[6] if d == 0 and s < 12 else C[0] if d < 0 or s == 13 else C[2] if metal != 'stiflerita' else C[1]
    if -7 <= d <= -2 and q <= meia:
        if metal == 'velarita' and q == 2 and d > -6: return C[3]
        if d <= -6 or q + 2 > meia and d <= -4: return C[0] if s >= 1 else C[1]
        if metal == 'stiflerita' and d == -2: return C[4] if s > 1 else C[5]
        if q == 0 or metal == 'stiflerita' and q == 2 and d == -4: return C[6] if d < -3 else C[7]
        return C[4] if metal == 'soberanio' and d == -3 else C[2] if s > 1 else C[3]
    if -1 <= s <= 5 and r <= 1: return (C[6] if d <= 0 else C[7]) if 1 <= s <= 3 else C[4] if d < 0 else C[5]
    # o bico desce para a direita
    alto = {2: 3, 3: 3, 4: 3, 5: 2, 6: 1, 7: 0, 8: -2}.get(d)
    if alto is not None and alto - (2 if d < 7 else 1) <= s <= alto: return C[4] if metal == 'soberanio' and s == alto else C[5] if metal == 'stiflerita' and d == 4 else C[0] if s == alto else C[6] if s == alto - 1 and d < 7 else C[3]
    return _cabo(C, s, d, 1)


def _cetro(C, metal, x, y):
    s, d = x - y, x + y - 15; r = abs(d)
    if 4 <= s <= 13 and r <= (1 if 6 <= s <= 11 else 0): return 'f8ecff' if d < 0 or s >= 12 else C[6] if d == 0 else C[7]
    if s in (2, 3) and r <= 4: return C[7] if r == 0 else C[6] if r == 3 else C[4] if d < 0 else C[5]
    if 4 <= s <= 10 and 2 <= r <= 5 and r >= 2 + (s - 4) * .4 and r <= 4.2 + (s - 4) * .25: return C[4] if s >= 8 else C[0] if d < 0 else C[2]
    if s in (0, 1) and r <= 2: return C[4] if d <= 0 else C[5]
    return _cabo(C, s, d, 1)


DESENHO = {'picareta': _picareta, 'machado': _machado, 'pa': _pa, 'enxada': _enxada, 'paxel': _paxel, 'cetro': _cetro}


def icone(nome):
    peca, metal = nome.split('_')[0], nome.split('_')[-1].replace('coroa', 'soberanio')
    cor = {'stiflerita': _stiflerita, 'velarita': _velarita, 'soberanio': _soberanio}[metal]; fora = np.zeros((16, 16, 4), np.uint8)
    for y in range(1, 15):
        for x in range(1, 15):
            c = cor(x - y, x + y - 15) if peca == 'espada' else DESENHO[peca](CORES[metal], metal, x, y)
            if c: fora[y, x] = (*h(c), 255)
    return contorna(fora, nome)


def contorna(fora, nome):
    cheio = fora[..., 3] > 0; viz = np.zeros_like(cheio)
    viz[1:] |= cheio[:-1]; viz[:-1] |= cheio[1:]; viz[:, 1:] |= cheio[:, :-1]; viz[:, :-1] |= cheio[:, 1:]
    fora[viz & ~cheio] = (*CONTORNO[nome.split('_')[-1]], 255)
    return Image.fromarray(fora)
