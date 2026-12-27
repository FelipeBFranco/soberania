"""A Engrenagem das Duas Metades, o monumento da praça: uma roda dentada em pé, meio enterrada na rua, por onde a avenida passa. A metade oeste é forjada em cobre e latão;
a leste, do mesmo tamanho e com os mesmos dentes, é cristal de mana. Os lados são os da cidadela: máquinas a oeste, magia a leste.
É vazada para emoldurar o castelo, e baixa para as torres passarem por cima dela a quem chega do portão sul. No alto há um vão entre dentes, e não um dente, para não tapar o relógio.
As luzes de dentro ficam nos raios da Roda do Dharma do Imperador.
Coordenadas da roda: a para o leste e b para cima, a partir do eixo; q é a profundidade (norte negativo, sul positivo)."""
from pecas import *

EIXO = 5                                     # y do eixo na praça: quanto menor, mais enterrada
RI, RE, RD = 6.6, 9.75, 12.5                 # raio do vão, do aro e da ponta dos dentes
DENTES = 12
GRELHA, JUNTA, CANO = 'waxed_copper_grate[waterlogged=false]', 'waxed_oxidized_chiseled_copper', 'create:waxed_oxidized_copper_tiles'
def botao(f): return 'polished_blackstone_button[face=wall,facing=%s,powered=false]' % f
def broto(f): return 'amethyst_cluster[facing=%s,waterlogged=false]' % f

def polar(a, b, n=DENTES, meio=.5):
    """Raio, distância ao eixo do dente mais próximo, altura ao longo desse eixo e o número do dente. meio=0 mede a partir dos vãos entre os dentes."""
    d, t, p = math.hypot(a, b), math.atan2(b, a), 2 * math.pi / n; k = round(t / p - meio); e = t - (k + meio) * p
    return d, abs(d * math.sin(e)), d * math.cos(e), k % n
def metal(a, b, q):
    """A costura entre as metades não é reta: o cristal cresce para dentro do cobre."""
    return a < (0, 1, -1, 0, 0, -1, 1)[(b * 2 + q) % 7]
def dente(a, b): d, u, h, _ = polar(a, b); return d > RE and h <= RD and u <= 1.5
def bloco(a, b, q):
    """O que vai em cada célula da roda, ou None."""
    d, u, h, k = polar(a, b); fora = abs(q) == 1; m = metal(a, b, q); nervura = polar(a, b, DENTES, 0)[1] < .6
    if d < RI or d > RE and not dente(a, b): return None
    if d > RE:
        if m: return OCRE if h > RD - 1.2 else COBRE
        if h > RD - 1.2: return None if fora and u > .8 else 'amethyst_block'
        return 'amethyst_block' if u > .8 else VR if fora else FROG
    if a == 0 and b > 0: return VR if fora else FROG                             # a costura acesa no alto
    if abs(a) == 1 and b > 0: return OCRE
    if d > RE - 1:
        if m: return BULBO if u < .6 and fora else COBRE
        return FROG if not fora and u < 1.6 else 'amethyst_block' if ruido(a, b, q, 7) < .75 else VR
    if d > RI + 1:
        if m: return (ACOP if fora else FERRO) if nervura else GRELHA if fora else FROGA
        return RUNAM if nervura else VR if fora else FROG
    if m: return OCRE
    return RUNA
def roda(o, x, z):
    for a in range(-14, 15):
        for b in range(-EIXO - 5, 15):
            for q in (-1, 0, 1):
                s = bloco(a, b, q)
                if s: o.por(x + a, EIXO + b, z + q, s)
def acabamento(o, x, z):
    """Escadas que arredondam os cantos, rebites no cobre, brotos no cristal e, no vão, as luzes nos raios da roda."""
    cheio = lambda a, b: bloco(a, b, 0) is not None
    for a in range(-14, 15):
        for b in range(1 - EIXO, 15):
            d, u, h, k = polar(a, b); y = EIXO + b; sa = 1 if a > 0 else -1; sb = 1 if b > 0 else -1; lado = 'east' if a > 0 else 'west'
            for q in (-1, 0, 1):
                if a and b and not cheio(a, b) and d < RI and cheio(a + sa, b) and cheio(a, b + sb): o.se(x + a, y, z + q, esc(OCRE if a < 0 else FONTE, lado, 'top' if b > 0 else 'bottom'))
                if a < 0 and b > 0 and not cheio(a, b) and RE < d < RE + 1.2 and cheio(a + 1, b) and cheio(a, b - 1) and not dente(a + 1, b) and not dente(a, b - 1): o.se(x + a, y, z + q, esc(eCOBRE, 'east'))
            for q, f in ((2, 'south'), (-2, 'north')):
                s = o.ler(x + a, y, z + q // 2)
                if s == M(COBRE) and a < 0 and RE - 1 < d < RE and polar(a, b, 24)[1] < .5: o.se(x + a, y, z + q, botao(f))
            if a > 1 and d > RE - 1 and b > 0 and o.ler(x + a, y, z) == M('amethyst_block') and o.livre(x + a, y + 1, z) and ruido(a, b, 0, 33) < .8: o.por(x + a, y + 1, z, broto('up'))
    for q in (-2, 2):                                                             # a engrenagem da casa, no fecho
        for a, b in ((0, 1), (0, -1), (1, 0), (-1, 0)): o.por(x + a, EIXO + 8 + b, z + q, COBRE)
        o.por(x, EIXO + 8, z + q, FROG)
    for a, b, s in ((-6, 0, FROGA), (-4, 4, FROGA), (4, 4, FROG), (6, 0, FROG)): o.por(x + a, EIXO + b, z, s)
def piso(o, x, z):
    """A roda entra na rua: no meio da passagem o vidro mostra a parte que continua embaixo, acesa pelo veio de mana da avenida."""
    for a in range(-4, 5):
        for q in (-2, 2): o.por(x + a, 0, z + q, OCRE); [o.por(x + a, y, z + q, FERRO) for y in (-1, -2)]
        for q in (-1, 0, 1):
            for y in (0, -1):
                if bloco(a, y - EIXO, q) is None: o.por(x + a, y, z + q, AR if y else 'create:framed_glass')
    for q in (-2, -1, 0, 1, 2): o.por(x, 0, z + q, VR); o.por(x, -1, z + q, FROG)
def sapata(o, x, z, s):
    """O pé de cada lado: caixa de ardósia com friso de latão, um banco de almofadas e degraus em volta."""
    base = mix(('polished_deepslate', 5), ('deepslate_bricks', 3), ('deepslate_tiles', 1), sal=22)
    for a in range(5, 12):
        for q in range(-3, 4):
            if a > 5: o.se(x + s * a, 1, z + q, base(x + s * a, 1, z + q))
            else: o.se(x + s * a, 1, z + q, esc('polished_deepslate', 'east' if s > 0 else 'west'))
            if a > 5 and abs(q) < 3: o.se(x + s * a, 2, z + q, base(x + s * a, 2, z + q)); o.se(x + s * a, 3, z + q, laje(OCRE)) if abs(q) == 2 else None
        for q, f in ((-4, 'south'), (4, 'north')):
            if q > 0 and a > 9: continue                                         # ali começa a barraca
            if a in (5, 9 if q > 0 else 11): o.por(x + s * a, 1, z + q, 'moss_block'); o.por(x + s * a, 2, z + q, {5: 'allium', 9: 'white_tulip', 11: 'cornflower'}[a])
            else: o.por(x + s * a, 1, z + q, esc('polished_deepslate', f))
def forja(o, x, z):
    """Pé oeste: os canos que alimentam a roda, com a válvula acesa. Baixos, para não tapar o dente do lado."""
    for q in (3, -3):
        n = q // 3
        cano(o, [(x - 11, 2, z + q), (x - 11, 3, z + q), (x - 9, 3, z + q), (x - 9, 3, z + q - n)], CANO, JUNTA)
        o.por(x - 9, 2, z + q, FERRO); o.por(x - 10, 4, z + q, BULBO); o.por(x - 11, 4, z + q, RAIO)
def jardim_de_cristal(o, x, z):
    """Pé leste: o cristal brota da base, no lugar em que do outro lado passam os canos."""
    for q in (3, -3):
        for a, h in ((9, 1), (10, 3), (11, 2)):
            for y in range(2, 2 + h): o.por(x + a, y, z + q, 'amethyst_block' if y == 1 + h else VR)
            o.por(x + a, 2 + h, z + q, broto('up'))
def oferendas(o, x, z):
    """Almofadas no banco e o que o povo deixa nele."""
    for q in (3, -3):
        for a, s in ((-8, 'create:orange_seat[waterlogged=false]'), (-7, 'create:orange_seat[waterlogged=false]'), (-6, 'potted_allium' if q > 0 else LANT), (6, LANT if q > 0 else 'potted_oxeye_daisy'), (7, 'create:purple_seat[waterlogged=false]'), (8, 'create:purple_seat[waterlogged=false]')): o.se(x + a, 2, z + q, s)
    for a, q, s in ((-6, 2, vela('white', 3)), (-6, -2, vela('orange', 2)), (6, 2, vela('purple', 3)), (6, -2, vela('white', 2))):
        o.por(x + a, 3, z + q, OCRE); o.se(x + a, 4, z + q, s)
def monumento(o, x, z):
    roda(o, x, z); piso(o, x, z)
    for s in (-1, 1): sapata(o, x, z, s)
    forja(o, x, z); jardim_de_cristal(o, x, z); oferendas(o, x, z); acabamento(o, x, z)
