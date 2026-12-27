"""Desenha a lateral da Legião das Sombras: moldura, nichos, marcas de estado e números. Só usa a biblioteca padrão.

As posições daqui são as mesmas de LegionPanel.java.
"""
import math, os, struct, zlib

L, A = 96, 64
px = [(0, 0, 0, 0)] * (L * A)


def cor(h, a=255):
    return (h >> 16 & 255, h >> 8 & 255, h & 255, a)


FORA, FIO, FIO_CLARO, FUNDO = 0x06040B, 0x553A8C, 0x8A62D6, 0x130E1E
OURO, OURO_CLARO, OURO_ESCURO = 0xFFC84A, 0xFFF0B0, 0x8A5A14
PALETA = {
    'o': cor(FORA), 'f': cor(FUNDO), 'e': cor(FIO), 'E': cor(FIO_CLARO),
    'v': cor(0xB06BFF), 'V': cor(0xE6CCFF), 'd': cor(0x6A3FB0),
    'g': cor(OURO), 'G': cor(OURO_CLARO), 'm': cor(OURO_ESCURO),
    'p': cor(0xB9AED2), 'P': cor(0xF1EBFF), 'q': cor(0x6E6388),
    'r': cor(0xE05A5A), 'R': cor(0xFFB0A0), 'x': cor(0x8C2F3C), 'k': cor(0x241A38),
}


def ponto(x, y, c):
    if 0 <= x < L and 0 <= y < A:
        px[y * L + x] = c


def desenho(x0, y0, linhas):
    for y, linha in enumerate(linhas):
        for x, letra in enumerate(linha):
            if letra in PALETA:
                ponto(x0 + x, y0 + y, PALETA[letra])


def mistura(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


# Colunas da peça: 4 é o fio da moldura, 9 a 12 a vida, 13 a 32 o nicho do retrato.
LARGURA = 33


def fio(x):
    """O fio de cima perde a luz a caminho da borda da tela."""
    return mistura(cor(FIO_CLARO), cor(0x2C2047), min(1, max(0, (x - 6) / 22)))


# Remate de cima: a moldura termina em duas labaredas de sombra.
for y in range(4, 8):
    for x in range(4, LARGURA):
        ponto(x, y, cor(FORA) if y == 4 else fio(x) if y == 5 else cor(FUNDO))
desenho(0, 0, [
    '......o.........',
    '.....oVo...o....',
    '.....oEfo.oEo...',
    '....oEffoooEfo..',
    '...oEfffEEEffooo',
    '...oEffffffffEEE',
    '...oEfffffffffff',
    '...oEfffffffffff'])

# Remate de baixo, para quando a peça não termina na borda da tela.
for x in range(4, LARGURA):
    ponto(x, 8, fio(x))
    ponto(x, 9, cor(FORA))
ponto(3, 8, cor(FORA))

# O corpo, que se repete para baixo.
for i in range(8):
    y = 12 + i
    for x in range(3, LARGURA):
        ponto(x, y, cor(FORA if x == 3 else FIO_CLARO if x == 4 else 0x20163A if x == 5 else FUNDO))

# Encaixes das marcas, 9 por 9: o comum e o do escolhido.
desenho(36, 0, [
    '....o....',
    '...oeo...',
    '..oekeo..',
    '.oekkkeo.',
    'oekkkkkeo',
    '.oekkkeo.',
    '..oekeo..',
    '...oeo...',
    '....o....'])
desenho(46, 0, [
    '....o....',
    '...oGo...',
    '..ogkgo..',
    '.ogkkkgo.',
    'oGkkkkkgo',
    '.ogkkkmo.',
    '..ogkmo..',
    '...omo...',
    '....o....'])

# Marcas de 7 por 7, no meio do encaixe: em campo, na sombra, recarga, preso e vazio.
desenho(36, 10, [
    '.......',
    '...V...',
    '..VvV..',
    '.VvvvV.',
    '..vvd..',
    '...d...',
    '.......'])
desenho(43, 10, [
    '.......',
    '.......',
    '...q...',
    '..q.q..',
    '...q...',
    '.......',
    '.......'])
desenho(50, 10, [
    '.......',
    '..PPP..',
    '...p...',
    '...P...',
    '...p...',
    '..PPP..',
    '.......'])
desenho(57, 10, [
    '.......',
    '...R...',
    '..R.R..',
    '..rrr..',
    '..rkr..',
    '..xxx..',
    '.......'])
desenho(64, 10, [
    '.......',
    '.......',
    '...o...',
    '..oqo..',
    '...o...',
    '.......',
    '.......'])

# Marcas grandes, por cima do retrato de quem não pode vir: cadeado e ampulheta, 9 por 11.
desenho(72, 0, [
    '..ooooo..',
    '.oRRRRro.',
    '.oRooRro.',
    '.oRo.oro.',
    'ooooooooo',
    'oRrrrrrxo',
    'orrookrxo',
    'orrookrxo',
    'orrrorrxo',
    'oxxxxxxxo',
    'ooooooooo'])
desenho(82, 0, [
    'ooooooooo',
    'oPPPPPPpo',
    'ooqkkkqoo',
    '.oqPPpqo.',
    '..oqPqo..',
    '...oPo...',
    '..oqPqo..',
    '.oqkPkqo.',
    'ooqPPpqoo',
    'opppppppo',
    'ooooooooo'])

# Nichos de 20 por 20, com um halo atrás do retrato, para os escuros aparecerem.
TONS = {
    0: [0x2A1B4A, 0x3A2664, 0x4E3486, 0x6847AE, 0x8660D2, 0xA47FEA],  # em campo
    1: [0x1C1630, 0x251D3E, 0x30264F, 0x3D3163, 0x4B3D78, 0x5A4A8C],  # na sombra
    2: [0x08070C, 0x0A0910, 0x0D0B14, 0x100E19, 0x14111F, 0x181525],  # em recarga
    3: [0x0B070B, 0x0F080D, 0x150A11, 0x1C0D16, 0x25101B, 0x301420],  # preso
}
TRAMA = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
for qual, tons in TONS.items():
    for y in range(20):
        for x in range(20):
            longe = math.hypot((x - 10) / 13, (y - 11) / 13) if qual < 2 else math.hypot((x - 9.5) / 12, (y - 21) / 15)
            luz = max(0, 1 - longe) * (len(tons) - 0.6)
            passo = min(len(tons) - 1, int(luz + (TRAMA[y % 4][x % 4] + 0.5) / 16 * 0.9))
            c = tons[passo]
            if x == 0:
                c = FORA
            ponto(qual * 20 + x, 22 + y, cor(c))
    if qual == 3:  # elos de corrente cruzando o fundo
        for i in range(20):
            for y in (i, 19 - i):
                if x and i % 4 != 3 and i:
                    ponto(60 + i, 22 + y, cor(0x4A2230 if i % 4 == 1 else 0x35182A))

# Números de 3 por 5, com contorno pronto: cada um ocupa 5 por 7, e o m, no fim, 7 por 7.
LETRAS = {
    '0': '### #.# #.# #.# ###', '1': '.#. ##. .#. .#. ###', '2': '### ..# ### #.. ###', '3': '### ..# .## ..# ###', '4': '#.# #.# ### ..# ..#',
    '5': '### #.. ### ..# ###', '6': '### #.. ### #.# ###', '7': '### ..# ..# .#. .#.', '8': '### #.# ### #.# ###', '9': '### #.# ### ..# ###',
    's': '... .## #.. ..# ##.', 'h': '#.. #.. ##. #.# #.#', 'm': '..... ##.#. #.#.# #.#.# #.#.#',
}
for i, (letra, forma) in enumerate(LETRAS.items()):
    linhas = forma.split()
    cheio = {(x, y) for y in range(5) for x in range(len(linhas[0])) if linhas[y][x] == '#'}
    for y in range(-1, 6):
        for x in range(-1, len(linhas[0]) + 1):
            if (x, y) in cheio:
                ponto(i * 5 + 1 + x, 45 + y, (255, 255, 255, 255))
            elif any((x + dx, y + dy) in cheio for dx in (-1, 0, 1) for dy in (-1, 0, 1)):
                ponto(i * 5 + 1 + x, 45 + y, (6, 4, 11, 235))


def png(arq, larg, alt, pontos):
    bruto = b''.join(b'\0' + b''.join(bytes(pontos[y * larg + x]) for x in range(larg)) for y in range(alt))
    def parte(t, d):
        return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    with open(arq, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + parte(b'IHDR', struct.pack('>IIBBBBB', larg, alt, 8, 6, 0, 0, 0)) + parte(b'IDAT', zlib.compress(bruto, 9)) + parte(b'IEND', b''))


raiz = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
base = next(p for p in (os.path.join(raiz, 'src/main/resources'), os.path.join(raiz, 'bridge/src/main/resources')) if os.path.isdir(p))
destino = os.path.join(base, 'assets/soberania_bridge/textures/gui')
os.makedirs(destino, exist_ok=True)
png(os.path.join(destino, 'legiao_lateral.png'), L, A, px)
