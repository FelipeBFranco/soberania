"""A estátua do Imperador Nero na praça: em pé, o indicador da mão esquerda para o céu, o punho direito no coração, um pé no degrau e a capa ao vento.
Escala: um bloco por pixel da skin. Coordenadas da figura: x para a esquerda dela (leste), y para cima (0 é o tampo do pedestal), z para a frente (sul).
Só pedra, concreto, barro e luz: nada que queime. O povo deixou flores, velas e bolo no pé dela."""
from pecas import *

# armadura preta, latão nas bordas, linhas violetas acesas; pele e cabelo da skin
PLACA, PLACAC, VINCO = 'gray_concrete', 'cyan_terracotta', 'black_concrete'
OURO, OUROS = 'yellow_terracotta', 'brown_terracotta'
LINHA, GEMA = VM, FROG                       # vidro magenta, que ganha luz atrás em acender()
PELE, BOCA, BRANCO, PRETO = 'white_terracotta', 'terracotta', 'quartz_block', 'black_concrete'
RUIVO, RUIVOS = 'red_concrete', 'nether_wart_block'
CAPA, CAPAS, FORRO = 'purple_concrete', FONTE, MAGO
LUZ = 'light[level=14,waterlogged=false]'
BASE = mix(('polished_deepslate', 5), ('deepslate_bricks', 3), ('deepslate_tiles', 1), sal=22)
ALT = 10                                     # tampo do pedestal: a figura pisa em y = ALT
Q = 16                                       # altura do quadril; o tronco e a cabeça sobem junto
LETRAS = {'N': ('#...#', '##..#', '#.#.#', '#..##', '#...#'), 'E': ('###', '#..', '##.', '#..', '###'), 'R': ('##.', '#.#', '##.', '#.#', '#.#'), 'O': ('###', '#.#', '#.#', '#.#', '###'),
          'V': ('#...#', '#...#', '.#.#.', '.#.#.', '..#..'), 'I': ('#', '#', '#', '#', '#'), 'D': ('##.', '#.#', '#.#', '#.#', '##.')}

class Figura(dict):
    """Células da figura, na escala dela. As peças de depois cobrem as de antes."""
    def caixa(s, x0, x1, y0, y1, z0, z1, b):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    m = b(x, y, z) if callable(b) else b
                    if m: s[x, y, z] = m
    def membro(s, a, b, larg, prof, cintas=(), linha=None):
        """Membro de pé, do ponto a (embaixo) ao b (em cima): cada camada é um retângulo que anda com a inclinação. cintas = alturas de latão; linha = alturas da linha acesa."""
        for y in range(a[1], b[1] + 1):
            t = (y - a[1]) / max(1, b[1] - a[1]); x0 = round(a[0] + (b[0] - a[0]) * t); z0 = round(a[2] + (b[2] - a[2]) * t)
            for x in range(x0, x0 + larg):
                for z in range(z0, z0 + prof):
                    quina = x in (x0, x0 + larg - 1) and z in (z0, z0 + prof - 1); meio = x == x0 + larg // 2
                    s[x, y, z] = OURO if y in cintas else LINHA if linha and linha[0] <= y <= linha[1] and (meio and z == z0 + prof - 1 or z == z0 + prof // 2 and x in (x0, x0 + larg - 1)) else VINCO if quina else PLACAC if z == z0 + prof - 1 else PLACA

def joelho(f, x0, y, z):
    f.caixa(x0, x0 + 3, y, y + 3, z, z, OURO); f.caixa(x0 + 1, x0 + 2, y + 1, y + 2, z, z, GEMA)
def pernas(f):
    # a esquerda, reta, segura o peso; a direita vai à frente e sobe no degrau
    f.membro((1, 0, -4), (1, Q, -3), 5, 5, (8, 14), (3, 6))
    f.caixa(1, 5, 0, 2, -4, 3, lambda x, y, z: None if y == 2 and z > 1 else OURO if y == 0 else PLACA); joelho(f, 1, 7, 2)
    f.membro((-6, 3, 3), (-6, 12, 3), 5, 5, (12,), (6, 9)); f.membro((-6, 10, 2), (-5, Q, -3), 5, 5, (14,))
    f.caixa(-6, -2, 3, 5, 3, 8, lambda x, y, z: None if y == 5 and z > 7 else OURO if y == 3 else PLACA); joelho(f, -6, 10, 8)
def tronco(f):
    f.caixa(-5, 5, Q - 1, Q + 1, -3, 2, lambda x, y, z: OURO if y == Q + 1 else PLACA)
    for x in range(-2, 3): f.caixa(x, x, Q - 6 + abs(x), Q, 3, 3, OURO if abs(x) == 2 else CAPA)                  # saiote
    f.caixa(-1, 1, Q, Q + 2, 3, 3, OURO); f[0, Q + 1, 3] = GEMA
    for y in range(Q + 2, Q + 14):
        k = y - Q; w = 4 if k < 5 else 5 if k < 7 else 6
        f.caixa(-w, w, y, y, -3, 2 if k < 6 else 3, VINCO if k < 6 and k % 2 else PLACA)
        if 6 <= k < 13: f.caixa(1 - w, w - 1, y, y, 4, 4, OURO if k in (6, 12) else PLACAC)
    for i in range(5): f[-1 - i, Q + 7 + i, 4] = f[1 + i, Q + 7 + i, 4] = LINHA
    f.caixa(-3, 3, Q + 14, Q + 15, -3, 3, lambda x, y, z: OURO if y == Q + 15 else VINCO if x % 2 else PLACA)       # gola
def ombreiras(f):
    for s in (-1, 1):
        def m(x, y, z):
            a = abs(x); k = y - Q
            if k == 15 and (a > 10 or abs(z) > 3) or a == 11 and abs(z) == 4: return None
            if k in (9, 13) or k == 15 and a == 6: return OURO
            return LINHA if k == 11 and (abs(z) in (1, 2) or a in (8, 9)) else PLACA
        f.caixa(s * 6, s * 11, Q + 9, Q + 15, -4, 4, m)
        f.caixa(s * 8, s * 9, Q + 16, Q + 16, -1, 1, OURO); f.caixa(s * 8, s * 9, Q + 17, Q + 18, 0, 0, GEMA)
def braco_do_ceu(f):
    """O esquerdo, com o antebraço na vertical; a mão dourada fecha e estica o indicador."""
    f.membro((7, Q + 11, -2), (11, Q + 19, -2), 5, 5, (Q + 18,), (Q + 15, Q + 17)); f.membro((11, Q + 19, -2), (11, Q + 29, -2), 5, 5, (Q + 19, Q + 28), (Q + 21, Q + 26))
    y = Q + 30
    f.caixa(11, 15, y, y, -2, 2, VINCO)
    f.caixa(10, 15, y + 1, y + 5, -2, 3, lambda x, yy, z: None if yy == y + 5 and x == 15 else OUROS if z == 3 and x in (12, 14) and yy > y + 1 else OURO)   # dedos dobrados
    f.caixa(9, 12, y + 1, y + 2, 4, 4, OURO); f.caixa(9, 9, y + 1, y + 2, 0, 4, OURO); f.caixa(10, 13, y + 3, y + 3, 4, 4, OUROS)                             # polegar por cima
    f.caixa(10, 11, y + 6, y + 16, 0, 2, lambda x, yy, z: OUROS if yy == y + 10 else OURO); f.caixa(10, 11, y + 17, y + 17, 0, 1, FROGA)
def braco_do_coracao(f):
    f.membro((-12, Q + 4, 1), (-11, Q + 12, -2), 5, 5, (Q + 8,))
    f.caixa(-12, -8, Q + 2, Q + 5, 1, 6, lambda x, y, z: OURO if y == Q + 2 or z == 6 and x == -12 else PLACA)       # cotoveleira
    for x in range(-9, 1):
        y = Q + 3 + (x + 9) // 3
        f.caixa(x, x, y, y + 4, 3, 8, lambda a, b, z: OURO if x in (-9, 0) or b in (y, y + 4) and z == 8 else LINHA if b == y + 2 and z == 8 and -8 < x < -1 else PLACAC if z == 8 else PLACA)
    f.caixa(1, 5, Q + 6, Q + 11, 3, 9, lambda x, y, z: OUROS if z == 9 and y - Q in (7, 9) and x > 1 else OURO); f.caixa(2, 4, Q + 12, Q + 12, 5, 9, OURO)
def cabeca(f):
    Y = Q + 16; recuo = lambda y: 1 - (y > 5) - (y > 9)                                                             # queixo erguido: a testa recua
    def p(x, y, z, b): f[x, Y + y, z + recuo(y)] = b
    for y in range(0, 11):
        for x in range(-4, 5):
            if y == 0 and abs(x) == 4: continue
            for z in range(-4, 5): p(x, y, z, PELE)
    for s in (-1, 1):
        for y in (4, 5): p(s * 2, y, 4, PRETO); p(s * 3, y, 4, BRANCO)
    for x in (-1, 0, 1): p(x, 1, 4, BOCA)
    fios = lambda x, z: RUIVOS if (x * 2 + z * 3) % 5 in (1, 3) else RUIVO
    franja = {-4: 4, -3: 6, -2: 7, -1: 6, 0: 4, 1: 5, 2: 7, 3: 6, 4: 4}                                             # no plano do rosto, para não tapar os olhos de quem olha de baixo
    for y in range(-2, 12):
        for x in range(-5, 6):
            for z in range(-6, 5):
                borda = abs(x) == 5 or z <= -5 or y >= 10
                if y == 11 and (abs(x) == 5 or z in (-6, 4)): continue
                if z == 4 and y >= franja.get(x, 3): p(x, y, z, fios(x, z))
                elif borda and (y >= 9 or z <= -5 and y >= -1 - (x % 3 == 0) or abs(x) == 5 and y >= (3 if z > 3 else 1 if z > 1 else 0 if z > -2 else -1)): p(x, y, z, fios(x, z))
    for x in range(-6, 7):                                                                                          # tiara
        for z in range(-7, 6):
            if (abs(x) == 6) != (z in (-7, 5)): p(x, 8, z, OURO)
    for y in (7, 8, 9, 10): f.caixa(-1, 1, Y + y, Y + y, 5 + recuo(8), 5 + recuo(8), OURO)
    for y in (8, 9): f[0, Y + y, 5 + recuo(8)] = GEMA
def roda(f, y=Q + 36, R=6):
    """A Roda do Dharma, deitada como no jogo: oito raios e oito cabos. Flutua sem tocar em nada."""
    cel = []
    for a in range(-R - 2, R + 3):
        for b in range(-R - 2, R + 3):
            d = math.hypot(a, b); raio = a == 0 or b == 0 or abs(a) == abs(b); aro = R - 1.3 < d <= R + .4
            if not (d <= 1.5 or aro or raio and d <= R + 2.1): continue
            for k in ((0, 1) if aro or d <= 1.5 else (0,)): f[a, y + k, b - 1] = FROGA if d == 0 or raio and aro and d > R - .6 and k == 0 else OURO; cel.append((a, y + k, b - 1))
    return cel
def capa(f):
    """Pano solto dos ombros para trás e para o oeste, em pregas, com a engrenagem do império nas costas."""
    N, K = 160, 260; topo = Q + 13; melhor = {}
    for i in range(N + 1):
        v = i / N; meia = 6.5 + 3 * v
        for j in range(K + 1):
            u = j / K * 2 - 1; onda = math.sin(u * 7 + v * 2.4 + .6); gx, gy = u * meia, (v - .42) * (topo - 3); d = math.hypot(gx, gy)
            x = gx - 3.2 * v ** 2; y = topo - (topo - 3) * v + 3 * v ** 3 * (.5 - u * .5); z = -4.4 - 5.4 * v ** 1.2 + 1.4 * v ** .7 * onda * min(1, max(0, (d - 5) / 3))
            m = OURO if abs(gx) > meia - .9 or v > .965 else CAPAS if onda < -.72 and d > 6.5 else CAPA
            c = (round(x), round(y), round(z)); e = (x - c[0]) ** 2 + (y - c[1]) ** 2 + (z - c[2]) ** 2
            if e < melhor.get(c, (9,))[0]: melhor[c] = e, m
    for (x, y, z), (e, m) in melhor.items():
        a, b = x, y - topo + 11; d = math.hypot(a, b)                                                               # engrenagem com o miolo aceso
        if d < 1.5: m = FROG
        elif 2.5 < d < 4.4 or d < 6.2 and (min(abs(a), abs(b)) <= 1 and d > 4 or abs(a) == abs(b) and d > 4 or abs(abs(a) - abs(b)) == 1 and 4 < d < 5.2): m = OURO
        f.setdefault((x, y, z), m)
    for x, y, z in melhor: f.setdefault((x, y, z + 1), FORRO)
VIZ = [(1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)]
def perto(c): return [(c[0] + a, c[1] + b, c[2] + d) for a, b, d in VIZ]
def acender(f):
    """Atrás de cada linha de vidro vai a luz; vidro que ficou coberto vira placa."""
    for c in [c for c, b in f.items() if b == LINHA]:
        if all(q in f for q in perto(c)): f[c] = PLACA
    for c in [c for c, b in f.items() if b == LINHA]:
        for q in perto(c):
            if f.get(q, LINHA) != LINHA and all(k in f for k in perto(q)): f[q] = FROG
def figura():
    f = Figura(); pernas(f); tronco(f); ombreiras(f); braco_do_coracao(f); braco_do_ceu(f); cabeca(f); voa = roda(f); capa(f); acender(f)
    return f, voa

# ---------- pedestal ----------
def escrever(o, texto, x, y, z, passo, b):
    """Letras de 5 de altura em relevo; passo = 1 lê-se do sul, -1 do norte."""
    a = x - passo * ((sum(len(LETRAS[c][0]) + 1 for c in texto) - 1) // 2)
    for c in texto:
        for i, l in enumerate(LETRAS[c]):
            for k, p in enumerate(l):
                if p == '#': o.por(a + passo * k, y + 4 - i, z, b)
        a += passo * (len(LETRAS[c][0]) + 1)
def pedestal(o, x, z):
    """Degrau do povo, haste recuada com veios acesos e o bloco da inscrição, mais largo, com a cornija."""
    o.caixa(x - 6, 1, z - 6, x + 6, 1, z + 6, 'polished_deepslate'); o.contorno(x - 6, z - 6, x + 6, z + 6, 1, 1, OCRE)
    o.caixa(x - 4, 2, z - 4, x + 4, 3, z + 4, BASE); o.anel_esc(x - 5, z - 5, x + 5, z + 5, 3, 'polished_deepslate', 'top')
    o.caixa(x - 7, 4, z - 6, x + 7, 8, z + 6, 'polished_blackstone'); o.contorno(x - 7, z - 6, x + 7, z + 6, 4, 4, 'polished_deepslate')
    for s in (-1, 1):
        for y in range(4, 9): o.por(x + s * 8, y, z - 6, OCRE); o.por(x + s * 8, y, z + 6, OCRE)
        for a in (-3, 0, 3): o.caixa(x + s * 7, 5, z + a, x + s * 7, 7, z + a, VR); o.caixa(x + s * 6, 5, z + a, x + s * 6, 7, z + a, FROG)
        o.caixa(x + s * 8, 4, z - 5, x + s * 8, 4, z + 5, esc('polished_deepslate', 'west' if s > 0 else 'east', 'top'))
    o.caixa(x - 8, 9, z - 7, x + 8, 9, z + 7, OCRE); o.caixa(x - 6, 9, z - 5, x + 6, 9, z + 5, BASE)
    o.caixa(x - 7, ALT, z + 2, x - 1, ALT + 2, z + 8, BASE); o.contorno(x - 7, z + 2, x - 1, z + 8, ALT + 2, ALT + 2, OCRE); o.caixa(x - 7, 9, z + 8, x - 1, 9, z + 8, esc(OCRE, 'north', 'top'))
    escrever(o, 'NERO', x, 4, z + 7, 1, OURO); escrever(o, 'DIVO', x, 4, z - 7, -1, OURO)
def oferendas(o, x, z):
    """O que o povo deixa no degrau: canteiro nas quinas, velas, lanternas, vasos e um bolo que ninguém teve coragem de provar."""
    cores = ('purple', 'white', 'magenta', 'yellow', 'purple', 'red'); vasos = ('potted_allium', 'potted_red_tulip', 'potted_white_tulip', 'potted_azure_bluet')
    for a in range(-6, 7):
        for b in range(-6, 7):
            r, k = max(abs(a), abs(b)), min(abs(a), abs(b)); c = x + a, z + b; n = ruido(c[0], 2, c[1], 7)
            if r < 5 or not o.livre(c[0], 2, c[1]): continue
            if k >= 4: o.por(c[0], 1, c[1], 'grass_block[snowy=false]'); o.por(c[0], 2, c[1], mistura((('allium', 4), ('red_tulip', 3), ('white_tulip', 3), ('pink_tulip', 2), ('azure_bluet', 2), ('cornflower', 2)), c[0], 6, c[1], 8))
            elif k == 3 and r == 6: o.por(c[0], 2, c[1], LANT)
            elif k <= 2 and n < (.55 if r == 6 else .8) and k + r != 6: o.por(c[0], 2, c[1], vasos[int(n * 97) % 4] if n < .22 else vela(cores[int(n * 131) % 6], 2 + int(n * 53) % 3))
    for b in (-6, 6): o.por(x, 2, z + b, 'cake[bites=0]')
    for a in (-8, 8):
        for b in (-7, 7): o.por(x + a, ALT, z + b, LANT)
# luz invisível, para o rosto, as mãos, a capa e as letras se lerem à noite
FOCOS = [(-3, Q + 19, 8), (3, Q + 19, 8), (0, Q + 3, 9), (-4, Q + 7, 11), (7, Q + 8, 9), (13, Q + 32, 6), (8, Q + 37, 3), (13, Q + 40, 1), (17, Q + 25, 0), (13, Q + 23, 5), (0, Q + 32, 1), (0, Q + 20, -9), (-4, Q + 9, -9), (5, Q + 9, -9), (-6, Q, -13), (4, Q, -13),
         (0, 6, 5), (-6, -3, 9), (0, -3, 9), (6, -3, 9), (-6, -3, -9), (0, -3, -9), (6, -3, -9)]
def estatua(o, x, z):
    pedestal(o, x, z); oferendas(o, x, z); f, voa = figura()
    for (a, b, c), m in f.items(): o.por(x + a, ALT + b, z + c, m)
    o.marcar_voo(*[(x + a, ALT + b, z + c) for a, b, c in voa])
    for a, b, c in FOCOS: o.se(x + a, ALT + b, z + c, LUZ)
