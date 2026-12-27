"""Desenho das páginas do livro de missões: cada ramo vira um quadro com nome em cima, e os quadros se encaixam em fileiras da mesma largura.

Quem usa é tools/gerar_quests.py. Aqui ficam a posição das missões, os fundos, e as faixas com o nome dos ramos
(PNG pequenos em kubejs/assets/soberania/textures/gui/missoes, porque o FTB Quests não escreve texto no mapa).
"""
import math, random, re, struct, unicodedata, zlib

TEXTURAS = 'kubejs/assets/soberania/textures/gui/missoes'
# No zoom normal um botão tem 24 pontos e o passo da grade tem 28: posição conta em passos, tamanho de imagem conta em botões.
BOTAO, PASSO = 24, 28
PASSO_X, PASSO_Y = 1.5, 1.6
LARGURA = 21.0                              # cabe na tela sem andar para os lados (1920x1080, interface 3)
FAIXA, VAO, MARGEM, PE = 0.72, 0.4, 0.5, 0.4   # altura da faixa do nome, distância entre quadros, respiro dos lados, respiro embaixo
PAPEIS = {'abertura': ('gear', 1.5), 'marco': ('hexagon', 1.3), 'fim': ('gear', 1.8), 'opcional': ('diamond', 1.0), 'comum': (None, 1.0)}

# ── letras de 5x7, só maiúsculas ──
LETRAS = {
    'A': '.###.|#...#|#...#|#####|#...#|#...#|#...#', 'B': '####.|#...#|#...#|####.|#...#|#...#|####.', 'C': '.###.|#...#|#....|#....|#....|#...#|.###.',
    'D': '####.|#...#|#...#|#...#|#...#|#...#|####.', 'E': '#####|#....|#....|####.|#....|#....|#####', 'F': '#####|#....|#....|####.|#....|#....|#....',
    'G': '.###.|#...#|#....|#.###|#...#|#...#|.###.', 'H': '#...#|#...#|#...#|#####|#...#|#...#|#...#', 'I': '###|.#.|.#.|.#.|.#.|.#.|###',
    'J': '....#|....#|....#|....#|....#|#...#|.###.', 'K': '#...#|#..#.|#.#..|##...|#.#..|#..#.|#...#', 'L': '#....|#....|#....|#....|#....|#....|#####',
    'M': '#...#|##.##|#.#.#|#...#|#...#|#...#|#...#', 'N': '#...#|##..#|#.#.#|#..##|#...#|#...#|#...#', 'O': '.###.|#...#|#...#|#...#|#...#|#...#|.###.',
    'P': '####.|#...#|#...#|####.|#....|#....|#....', 'Q': '.###.|#...#|#...#|#...#|#.#.#|#..#.|.##.#', 'R': '####.|#...#|#...#|####.|#.#..|#..#.|#...#',
    'S': '.####|#....|#....|.###.|....#|....#|####.', 'T': '#####|..#..|..#..|..#..|..#..|..#..|..#..', 'U': '#...#|#...#|#...#|#...#|#...#|#...#|.###.',
    'V': '#...#|#...#|#...#|#...#|#...#|.#.#.|..#..', 'W': '#...#|#...#|#...#|#...#|#.#.#|##.##|#...#', 'X': '#...#|#...#|.#.#.|..#..|.#.#.|#...#|#...#',
    'Y': '#...#|#...#|.#.#.|..#..|..#..|..#..|..#..', 'Z': '#####|....#|...#.|..#..|.#...|#....|#####',
    '0': '.###.|#...#|#..##|#.#.#|##..#|#...#|.###.', '1': '.#.|##.|.#.|.#.|.#.|.#.|###', '2': '.###.|#...#|....#|..##.|.#...|#....|#####',
    '3': '.###.|#...#|....#|..##.|....#|#...#|.###.', '4': '...#.|..##.|.#.#.|#..#.|#####|...#.|...#.', '5': '#####|#....|####.|....#|....#|#...#|.###.',
    '6': '..##.|.#...|#....|####.|#...#|#...#|.###.', '7': '#####|....#|...#.|..#..|..#..|..#..|..#..', '8': '.###.|#...#|#...#|.###.|#...#|#...#|.###.', '9': '.###.|#...#|#...#|.####|....#|...#.|.##..',
    ' ': '...|...|...|...|...|...|...', '-': '....|....|....|####|....|....|....', '—': '.....|.....|.....|#####|.....|.....|.....', "'": '#|#|.|.|.|.|.', ',': '.|.|.|.|.|#|#', '.': '.|.|.|.|.|.|#', ':': '.|#|.|.|.|#|.',
}
ACENTOS = {'\u0301': ('...#.', '..#..'), '\u0300': ('.#...', '..#..'), '\u0302': ('..#..', '.#.#.'), '\u0303': ('.##.#', '#..#.'), '\u0308': ('.....', '.#.#.')}


def escrever(texto):
    """Texto → linhas de 0/1/2 (vazio, letra, sombra), com uma linha de folga para a sombra. Sobra em cima para acento e embaixo para cedilha."""
    colunas = []
    for ch in texto.upper():
        base, *marcas = unicodedata.normalize('NFD', ch)
        if base not in LETRAS: raise SystemExit(f'quadros.py: falta desenhar a letra "{ch}" de "{texto}"')
        corpo = LETRAS[base].split('|'); larg = len(corpo[0]); topo, pe = ['.' * larg] * 2, ['.' * larg] * 2
        for m in marcas:
            if m == '\u0327': pe = ['..#..', '.#...']
            else: topo = list(ACENTOS[m]) if larg == 5 else [l[1:4] for l in ACENTOS[m]]
        g = topo + corpo + pe; colunas += [[l[i] == '#' for l in g] for i in range(larg)] + [[False] * 11]
    w = len(colunas); px = [[0] * w for _ in range(12)]
    for x, col in enumerate(colunas):
        for y, v in enumerate(col):
            if v:
                px[y][x] = 1
                if x + 1 < w and px[y + 1][x + 1] == 0: px[y + 1][x + 1] = 2
    for x, col in enumerate(colunas):
        for y, v in enumerate(col):
            if v: px[y][x] = 1
    return px


def png(px):
    cru = b''.join(b'\0' + b''.join({0: b'\0\0\0\0', 1: b'\xff\xff\xff\xff', 2: b'\0\0\0\x90'}[v] for v in l) for l in px)
    bloco = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    return b'\x89PNG\r\n\x1a\n' + bloco(b'IHDR', struct.pack('>IIBBBBB', len(px[0]), len(px), 8, 6, 0, 0, 0)) + bloco(b'IDAT', zlib.compress(cru, 9)) + bloco(b'IEND', b'')


def pontos(dados):
    """Só os pontos do PNG: a compressão pode variar de uma máquina para outra sem a imagem mudar."""
    i = 8; o = b''; cab = b''
    while i < len(dados):
        n = struct.unpack('>I', dados[i:i + 4])[0]; t = dados[i + 4:i + 8]
        if t == b'IHDR': cab = dados[i + 8:i + 8 + n]
        if t == b'IDAT': o += dados[i + 8:i + 8 + n]
        i += 12 + n
    return cab + zlib.decompress(o)


apelido = lambda t: 'faixa_' + re.sub('[^a-z0-9]+', '_', unicodedata.normalize('NFD', t.lower()).encode('ascii', 'ignore').decode()).strip('_')


# ── posição dentro do quadro ──
def alinhar(querido, larg, folga):
    """Põe os pontos o mais perto possível do lugar querido, na ordem dada, sem encostar um no outro."""
    des = [0.0]
    for i in range(1, len(larg)): des.append(des[-1] + folga(larg[i - 1], larg[i]))
    blocos = []
    for q, d in zip(querido, des):
        blocos.append([q - d, 1])
        while len(blocos) > 1 and blocos[-2][0] >= blocos[-1][0]:
            v, n = blocos.pop(); u, m = blocos.pop(); blocos.append([(u * m + v * n) / (m + n), m + n])
    base = [v for v, n in blocos for _ in range(n)]
    return [b + d for b, d in zip(base, des)]


def sujeira(pos, pais, tam):
    """Quanto o desenho atrapalha: linha por cima de missão, linhas que se cruzam, e largura como desempate."""
    L = [(pos[p], pos[n], p, n) for n in pos for p in pais[n]]; nota = 0.0
    for a, b, p, n in L:
        dx, dy = b[0] - a[0], b[1] - a[1]
        for m, c in pos.items():
            if m in (p, n): continue
            t = max(0, min(1, ((c[0] - a[0]) * dx + (c[1] - a[1]) * dy) / (dx * dx + dy * dy)))
            nota += 4 * (math.hypot(c[0] - a[0] - t * dx, c[1] - a[1] - t * dy) < tam[m] / 2 + 0.05)
    lado = lambda a, b, c: (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])
    for i, (a, b, p, n) in enumerate(L):
        for c, d, q, m in L[i + 1:]:
            if len({p, n, q, m}) == 4 and lado(a, b, c) * lado(a, b, d) < 0 and lado(c, d, a) * lado(c, d, b) < 0: nota += 1
    xs = [x for x, _ in pos.values()]; return nota + 0.03 * (max(xs) - min(xs))


def arvore(nomes, pais, tam):
    """Tenta a ordem do arquivo e, se sobrar linha torta, algumas outras. O sorteio tem semente fixa: a mesma fonte dá sempre o mesmo desenho."""
    melhor = None
    for i in range(60):
        ordem = list(nomes)
        if i: random.Random(i).shuffle(ordem)
        pos = desenhar(ordem, pais, tam, 0.7 if i < 40 else 1.0); nota = sujeira(pos, pais, tam) + (0.5 if i else 0)
        if melhor is None or nota < melhor[0]: melhor = (nota, pos)
        if not i and nota < 1: break
    return melhor[1]


def desenhar(nomes, pais, tam, aperto):
    """Um pedaço ligado: uma camada por profundidade, ordem que cruza menos linhas, filho embaixo da média dos pais."""
    filhos = {n: [m for m in nomes if n in pais[m]] for n in nomes}; prof = {}
    def nivel(n):
        if n not in prof: prof[n] = max((nivel(p) + 1 for p in pais[n]), default=0)
        return prof[n]
    for n in nomes: nivel(n)
    for n in nomes:                                    # entrada solta desce para perto de quem ela abre
        if not pais[n] and filhos[n]: prof[n] = min(prof[f] for f in filhos[n]) - 1
    viz = {n: set() for n in nomes}; cam = {}; larg = dict(tam)
    for n in nomes: cam.setdefault(prof[n], []).append(n)
    for n in nomes:
        for p in pais[n]:                              # linha que pula camada guarda o lugar dela no meio do caminho
            ant = p
            for y in range(prof[p] + 1, prof[n]):
                v = (p, n, y); viz[v] = set(); larg[v] = 0.3; cam[y].append(v); viz[ant].add(v); viz[v].add(ant); ant = v
            viz[ant].add(n); viz[n].add(ant)
    ys = sorted(cam); lado = {n: y for y in ys for n in cam[y]}
    def cruzadas():
        t = 0
        for y in ys[:-1]:
            o = {n: i for i, n in enumerate(cam[y + 1])}; l = [(i, o[m]) for i, n in enumerate(cam[y]) for m in viz[n] if lado[m] == y + 1]
            t += sum(1 for i, a in enumerate(l) for b in l[i + 1:] if (a[0] - b[0]) * (a[1] - b[1]) < 0)
        return t
    melhor = (cruzadas(), {y: list(cam[y]) for y in ys})
    for volta in range(12):
        for y in (ys[1:] if volta % 2 == 0 else ys[-2::-1]):
            v = y - 1 if volta % 2 == 0 else y + 1; o = {n: i for i, n in enumerate(cam[v])}; aqui = {n: i for i, n in enumerate(cam[y])}
            def meio(n):
                l = [o[m] for m in viz[n] if lado[m] == v]; return sum(l) / len(l) if l else aqui[n] * len(cam[v]) / max(1, len(cam[y]))
            cam[y].sort(key=lambda n: (meio(n), aqui[n]))
        if (c := cruzadas()) < melhor[0]: melhor = (c, {y: list(cam[y]) for y in ys})
    cam = melhor[1]; folga = lambda a, b: max(PASSO_X * (aperto if min(a, b) < 0.5 else 1), (a + b) / 2 + 0.3); x = {}
    for y in ys:
        for n, v in zip(cam[y], alinhar([0.0] * len(cam[y]), [larg[n] for n in cam[y]], folga)): x[n] = v
    for volta in range(41):                            # desce olhando os pais, sobe olhando os filhos; acaba descendo, para corrente sair reta
        for y in (ys if volta % 2 == 0 else ys[::-1]):
            perto = {n: [x[m] for m in viz[n] if (lado[m] < y) == (volta % 2 == 0)] for n in cam[y]}
            quer = [sum(perto[n]) / len(perto[n]) if perto[n] else x[n] for n in cam[y]]
            for n, v in zip(cam[y], alinhar(quer, [larg[n] for n in cam[y]], folga)): x[n] = v
    alt = {}; y0 = 0.0
    for i, y in enumerate(ys):
        m = max((tam[n] for n in cam[y] if n in tam), default=1)
        if i: y0 += max(PASSO_Y, (m + ant) / 2 + 0.5)
        alt[y] = y0; ant = m
    return {n: (x[n], alt[prof[n]]) for n in nomes}


def quadro(nomes, pais, tam):
    """Junta os pedaços soltos do ramo lado a lado. Devolve as posições a partir de (0, 0) e a largura e a altura do conteúdo."""
    falta = list(nomes); pedacos = []
    while falta:
        p = [falta[0]]
        for n in p: p += [m for m in falta if m not in p and (m in pais[n] or n in pais[m])]
        pedacos.append([n for n in nomes if n in p]); falta = [n for n in falta if n not in p]
    teto = 7.5 if all(len(p) == 1 for p in pedacos) else 13.0
    pos = {}; cx = cy = alto = larg = 0.0
    for p in pedacos:
        a = arvore(p, pais, tam); e = min(a[n][0] - tam[n] / 2 for n in p); d = max(a[n][0] + tam[n] / 2 for n in p)
        t = min(a[n][1] - tam[n] / 2 for n in p); b = max(a[n][1] + tam[n] / 2 for n in p)
        if cx and cx + d - e > teto: cx, cy, alto = 0.0, cy + alto + 0.6, 0.0
        for n in p: pos[n] = (cx + a[n][0] - e, cy + a[n][1] - t)
        larg = max(larg, cx + d - e); alto = max(alto, b - t); cx += d - e + 0.5
    return pos, larg, cy + alto


def pagina(quadros, pais, tam):
    """quadros = {nome: [missões]} na ordem do livro. Devolve posição de cada missão e as caixas [(nome, x, y, largura, altura)]."""
    dados = []
    for nome, ns in quadros.items():
        pos, w, h = quadro(ns, {n: [p for p in pais[n] if p in ns] for n in ns}, tam)
        dados.append((nome, pos, w, h, max(w + 2 * MARGEM, len(escrever(nome)[0]) / PASSO + 0.7 if nome else 0)))
    n = len(dados); minimo = max(d[4] for d in dados); melhor = None
    alvo = max(minimo, min(LARGURA, sum(d[4] for d in dados) + VAO * (n - 1)))
    larguras = sorted({max(minimo, w / 2) for w in range(8, int(alvo * 2) + 1)} | {alvo})
    for total in larguras:
        custo = [0.0] + [None] * n; corte = [0] * (n + 1)
        for j in range(1, n + 1):
            for i in range(j):
                usa = sum(d[4] for d in dados[i:j]) + VAO * (j - i - 1)
                if usa > total + 1e-6: continue
                alt = max(d[3] for d in dados[i:j]) + FAIXA + VAO + PE + 0.35
                vazio = total * alt - sum((d[4]) * (d[3] + FAIXA + PE) for d in dados[i:j])
                if custo[j] is None or custo[i] + vazio + total * 0.6 < custo[j]: custo[j], corte[j] = custo[i] + vazio + total * 0.6, i
        filas = []; j = n
        while j: filas.insert(0, dados[corte[j]:j]); j = corte[j]
        altura = sum(max(d[3] for d in f) + FAIXA + VAO + PE + 0.35 for f in filas); nota = custo[n] + 20 * max(0, altura - 11.5)   # o que passa da altura da tela pesa mais que espaço vazio
        if melhor is None or nota < melhor[0]: melhor = (nota, total, filas)
    _, total, filas = melhor; onde = {}; caixas = []; y = 0.0
    for f in filas:
        sobra = (total - sum(d[4] for d in f) - VAO * (len(f) - 1)) / len(f); alt = FAIXA + 0.35 + max(d[3] for d in f) + PE; x = 0.0
        for nome, pos, w, h, minw in f:
            larg = minw + sobra; caixas.append((nome, x, y, larg, alt)); dx = x + (larg - w) / 2; dy = y + FAIXA + 0.35
            for m, (a, b) in pos.items(): onde[m] = (round(dx + a, 2), round(dy + b, 2))
            x += larg + VAO
        y += alt + VAO
    return onde, caixas, (total, y - VAO)


def imagens(caixas, cor):
    """Fundo escuro, faixa na cor do grupo e o nome do ramo. Os três ficam atrás das missões."""
    r = []; k = PASSO / BOTAO
    def poe(img, x, y, w, h, c, a, o): r.append(dict(alpha=a, color=c, height=h, image=f'soberania:textures/gui/missoes/{img}.png', order=o, rotation=0.0, width=w, x=x, y=y))
    for nome, x, y, w, h in caixas:
        poe('quadro', x + w / 2, y + h / 2, w * k, h * k, 0x000000, 80, 0); poe('quadro', x + w / 2, y + FAIXA / 2, w * k, FAIXA * k, cor, 70, 1)
        if nome:
            px = len(escrever(nome)[0]); poe(apelido(nome), x + 0.3 + px / PASSO / 2, y + FAIXA / 2, px / BOTAO, 12 / BOTAO, 0xFFFFFF, 255, 2)
    return r


def texturas(nomes):
    return {'quadro.png': png([[1] * 4 for _ in range(4)])} | {apelido(n) + '.png': png(escrever(n)) for n in nomes if n}
