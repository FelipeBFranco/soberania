"""Desenha o Fuzil Arcano dos guardas (modelo e textura, feitos do zero) e calcula como ele fica nas mãos. Uso: python3 tools/capital/fuzil_arcano.py

O cano aponta para -z, em cima é +y, o meio é x = 8. A pose dos braços vem do GuardPose.java: mudou lá, rode de novo."""
import json, math, os, random, re, struct, zlib
AQUI = os.path.dirname(os.path.abspath(__file__)); BRIDGE = os.path.join(AQUI, '../../bridge/src/main/')
ASSETS = BRIDGE + 'resources/assets/soberania/'; POSE = BRIDGE + 'java/io/github/felipebfranco/soberania/bridge/client/GuardPose.java'
METAL, FERRO, GRAFITE, LATAO, CRISTAL, RUNA = 'metal', 'ferro', 'grafite', 'latao', 'cristal', 'runa'
COR = {METAL: (74, 77, 92), FERRO: (48, 49, 61), GRAFITE: (29, 29, 37), LATAO: (204, 154, 62), CRISTAL: (158, 66, 232)}
CLARO, LUZ = (214, 140, 255), (250, 230, 255)

P = []
def caixa(x0, x1, y0, y1, z0, z1, mat, giro=None, det=None):
    """giro = (ângulo, y, z) em volta de x; det pinta detalhes nas laterais."""
    P.append(((x0, y0, z0), (x1, y1, z1), mat, giro, det))
def meio(l, *a, **k): caixa(8 - l / 2, 8 + l / 2, *a, **k)

# coronha: tubo, corpo que desce para trás e soleira
meio(2.2, 10.6, 12.8, 17, 24, GRAFITE); meio(2.6, 10.2, 13.2, 18.6, 19.4, LATAO)
meio(3, 9.6, 13.8, 21, 29.4, METAL, det='coronha'); meio(2.6, 7.6, 9.6, 24, 29.4, FERRO); meio(2.6, 5.6, 7.6, 26.6, 29.4, FERRO)
meio(3.4, 5.2, 14.2, 29.4, 30.6, LATAO)
# caixa da culatra, com a câmara de cristal nos dois lados
meio(3.4, 10.4, 14, 5, 18, METAL, det='culatra'); meio(3, 7.8, 10.4, 6.2, 17.6, FERRO, det='baixo')
meio(3.7, 11, 13, 8.2, 13.6, CRISTAL); meio(3.9, 13, 13.4, 7.8, 14, LATAO); meio(3.9, 10.6, 11, 7.8, 14, LATAO)
meio(4.4, 12.6, 13.6, 16.6, 17.4, GRAFITE)
# punho, guarda-mato e gatilho
meio(2.4, 1.8, 8.4, 14.2, 17, GRAFITE, giro=(-22.5, 8, 15.6), det='punho')
meio(1.2, 5.4, 6, 11.4, 15, LATAO); meio(1, 6, 7.8, 13, 13.6, LATAO)
# carregador curvo de cristal: três gomos, cada um mais à frente
meio(3, 6.6, 8.2, 6.4, 11.8, LATAO)
meio(2.4, 3.6, 6.8, 6.8, 11.2, CRISTAL); meio(2.4, .4, 4.2, 6.2, 10.6, CRISTAL, giro=(22.5, 4, 8.6)); meio(2.4, -2.6, .9, 4.4, 8.8, CRISTAL, giro=(22.5, .9, 6.8))
meio(2.9, -3.4, -2.4, 4.1, 9.1, LATAO, giro=(22.5, .9, 6.8))
# trilho e mira
meio(1.8, 13.7, 14.7, -5.4, 17, GRAFITE)
for z in range(-5, 17, 2): meio(2.3, 14.4, 15, z, z + 1, FERRO)
for z in (7.4, 13): meio(2, 14.8, 16, z, z + 1.4, LATAO)
meio(2.8, 15.8, 18.6, 7, 14.6, GRAFITE); meio(3.5, 15.4, 19, 4.4, 7, METAL); meio(3.3, 15.5, 18.9, 14.6, 16.2, METAL)
meio(2.5, 15.9, 18.5, 4.2, 4.4, CRISTAL); meio(2.3, 16, 18.4, 16.2, 16.4, CRISTAL); meio(1.2, 18.6, 19.5, 10, 11.4, LATAO)
# guarda-mão com runas acesas
meio(3.8, 9.8, 13.8, -6, 4.4, FERRO, det='guarda'); meio(4.2, 9.5, 14.1, 4.2, 5.2, LATAO); meio(4.2, 9.5, 14.1, -6.8, -5.8, LATAO)
meio(4, 10.4, 13.2, -5.4, 3.8, RUNA)
# cano, massa de mira e quebra-chama
meio(1.6, 11, 12.6, -14, -6.8, METAL); meio(.9, 12.8, 13.6, -9.6, -6.8, GRAFITE)
meio(2, 10.6, 14, -10.6, -9, FERRO); meio(1.2, 14, 16.4, -10.3, -9.3, FERRO); meio(.5, 16.4, 17.2, -10, -9.6, LATAO)
meio(2.4, 10.6, 13, -15.4, -13.4, LATAO); meio(1.4, 11.1, 12.5, -15.7, -15.3, CRISTAL)

# ---------- textura ----------
L = 128; TEX = [(0, 0, 0, 0)] * (L * L); acaso = random.Random(7); prat = [0, 0, 0]
def lugar(w, h):
    if prat[0] + w > L: prat[0], prat[1], prat[2] = 0, prat[1] + prat[2], 0
    x, y = prat[0], prat[1]; prat[0] += w; prat[2] = max(prat[2], h); assert y + h <= L, 'textura cheia'
    return x, y
def tom(c, k): return tuple(max(0, min(255, round(v * k))) for v in c) + (255,)
def pintar(mat, w, h, det, lado):
    x0, y0 = lugar(w, h); lateral = lado in ('east', 'west')
    for j in range(h):
        for i in range(w):
            if mat == RUNA: c = (0, 0, 0, 0)
            elif mat == CRISTAL:                                          # facetas largas em diagonal, com um brilho fino
                f = (i + j) % 9; c = LUZ + (255,) if f == 4 and j % 3 != 2 else tom(COR[CRISTAL], (.72, .8, 1, 1.18, 1.3, 1.3, 1.1, .92, .8)[f])
            else:
                k = 1 + acaso.uniform(-.05, .05); f = COR[mat]
                if w > 2 and h > 2: k *= 1.38 if j == 0 else .72 if j == h - 1 else 1.12 if i == 0 else .86 if i == w - 1 else 1
                c = tom(f, k)
            TEX[(y0 + j) * L + x0 + i] = c
    def p(i, j, c): 
        if 0 <= i < w and 0 <= j < h: TEX[(y0 + j) * L + x0 + i] = c if len(c) == 4 else c + (255,)
    if mat == RUNA and lateral:                                           # um fio de mana que passa por losangos
        for i in range(w):
            n, d = i % 6 - 3, h // 2
            for j in range(h):
                if abs(n) + abs(j - d) == 2: p(i, j, CLARO)
                elif j == d and abs(n) in (0, 3): p(i, j, LUZ)
    if lateral and det == 'coronha':
        for i in range(2, w - 2): p(i, h // 2, tom(COR[LATAO], 1))
    if lateral and det == 'punho':
        for j in range(1, h - 1, 2):
            for i in range(w): p(i, j, tom(COR[GRAFITE], 1.5))
    if lateral and det == 'baixo':
        for i, j in ((1, 1), (w - 2, 1), (w // 2, h - 2)): p(i, j, tom(COR[LATAO], 1.1))
    if lateral and det == 'culatra':
        for i in (1, w - 2): p(i, 1, tom(COR[LATAO], 1.15))
    return [x0 * 16 / L, y0 * 16 / L, (x0 + w) * 16 / L, (y0 + h) * 16 / L]

def modelo():
    el = []
    for a, b, mat, giro, det in P:
        d = [b[i] - a[i] for i in range(3)]; assert min(a) >= -16 and max(b) <= 32, (a, b)
        faces = {}
        for lado, (l, h) in {'north': (0, 1), 'south': (0, 1), 'west': (2, 1), 'east': (2, 1), 'up': (0, 2), 'down': (0, 2)}.items():
            if mat == RUNA and lado not in ('east', 'west'): continue
            faces[lado] = {'uv': pintar(mat, *((19, 5) if mat == RUNA else (max(1, round(d[l])), max(1, round(d[h])))), det, lado), 'texture': '#t'}
        e = {'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b]}
        if giro: e['rotation'] = {'angle': giro[0], 'axis': 'x', 'origin': [8, giro[1], giro[2]]}
        if mat in (CRISTAL, RUNA): e['shade'] = False; e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
        e['faces'] = faces; el.append(e)
    return el

# ---------- matrizes ----------
def mul(a, b): return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]
def desl(x, y, z): return [[1, 0, 0, x], [0, 1, 0, y], [0, 0, 1, z], [0, 0, 0, 1]]
def rot(e, g):
    s, c = math.sin(math.radians(g)), math.cos(math.radians(g)); i, j = {'x': (1, 2), 'y': (2, 0), 'z': (0, 1)}[e]; m = desl(0, 0, 0)
    m[i][i] = m[j][j] = c; m[i][j] = -s; m[j][i] = s; return m
def inv(m):                                                          # só giro e deslocamento
    r = [[m[j][i] for j in range(3)] for i in range(3)]; t = [-sum(r[i][k] * m[k][3] for k in range(3)) for i in range(3)]
    return [r[i] + [t[i]] for i in range(3)] + [[0, 0, 0, 1]]
def euler(m):
    y = math.asin(max(-1, min(1, m[0][2]))); return [round(math.degrees(v), 2) for v in (math.atan2(-m[1][2], m[2][2]), y, math.atan2(-m[0][1], m[0][0]))]
def aplicar(m, p): return [sum(m[i][k] * (list(p) + [1])[k] for k in range(4)) for i in range(3)]

# Onde o fuzil fica no corpo, em pixels do modelo do jogador (x para a esquerda do guarda, y para baixo, -z para a frente)
ESCALA, DESCIDA, MEIO, NO_PEITO = .47, 33, (8, 9.5, 7.5), (.6, 8.2, -6.8)
PUNHO, GUARDA_MAO = (8, 5, 16.2), (8, 10, 0)
def alvo():
    c, s = math.cos(math.radians(DESCIDA)), math.sin(math.radians(DESCIDA))
    m = [[0, s, -c, 0], [0, -c, -s, 0], [-1, 0, 0, 0], [0, 0, 0, 1]]           # colunas: direita, cima, trás do fuzil
    return mul(desl(*NO_PEITO), m)
def no_corpo(p): return aplicar(alvo(), [(p[i] - MEIO[i]) * ESCALA for i in range(3)])
def braco(lado, graus): return mul(desl(-5 if lado == 'RIGHT' else 5, 2, 0), mul(rot('z', graus[2]), mul(rot('y', graus[1]), rot('x', graus[0]))))
def mirar(lado, p):
    """Giro x e y que leva o meio da mão ao ponto."""
    melhor = min(((math.dist(aplicar(braco(lado, (x, y, 0)), (-1 if lado == 'RIGHT' else 1, 9, 0)), p), x, y) for x in range(-110, 0) for y in range(-70, 71)))
    return melhor[1:], round(melhor[0], 2)
def pose(lado): return [float(v) for v in re.search(lado + r'_ARM = \{([^}]*)\}', open(POSE, encoding='utf-8').read()).group(1).replace('F', '').split(',')]

def mostrar():
    mao = mul(braco('RIGHT', pose('RIGHT')), mul(rot('x', -90), mul(rot('y', 180), desl(1, 2, -10))))
    d = mul(inv(mao), alvo()); t = [d[i][3] - sum(d[i][k] * ESCALA * (MEIO[k] - 8) for k in range(3)) for i in range(3)]
    na_mao = {'rotation': euler(d), 'translation': [round(v, 2) for v in t], 'scale': [ESCALA] * 3}
    vitrine = lambda g, e: {'rotation': euler(mul(rot('z', g), rot('y', -90))), 'translation': [0, 0, 0], 'scale': [e] * 3}
    return {'thirdperson_righthand': na_mao, 'thirdperson_lefthand': na_mao, 'firstperson_righthand': {'rotation': [0, 4, 0], 'translation': [1, 2.5, 1], 'scale': [.55] * 3}, 'firstperson_lefthand': {'rotation': [0, 4, 0], 'translation': [1, 2.5, 1], 'scale': [.55] * 3},
            'gui': vitrine(38, .42), 'fixed': {'rotation': [0, 90, 0], 'translation': [0, 0, 0], 'scale': [.5] * 3}, 'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [.35] * 3}}

if __name__ == '__main__':
    for lado, p in (('RIGHT', PUNHO), ('LEFT', GUARDA_MAO)): print(lado, 'mão pede', [round(v, 1) for v in no_corpo(p)], 'melhor giro', *mirar(lado, no_corpo(p)), '| no Java', pose(lado))
    j = {'gui_light': 'front', 'texture_size': [L, L], 'textures': {'t': 'soberania:item/fuzil_arcano', 'particle': 'soberania:item/fuzil_arcano'}, 'elements': modelo(), 'display': mostrar()}
    os.makedirs(ASSETS + 'models/item', exist_ok=True)
    corpo = ',\n'.join('    ' + json.dumps(e) for e in j['elements']); j['elements'] = '@'
    open(ASSETS + 'models/item/fuzil_arcano.json', 'w', encoding='utf-8').write(json.dumps(j, indent=2, ensure_ascii=False).replace('"@"', '[\n' + corpo + '\n  ]') + '\n')
    linhas = b''.join(b'\0' + b''.join(bytes(p) for p in TEX[y * L:(y + 1) * L]) for y in range(L)); ch = lambda t, c: struct.pack('>I', len(c)) + t + c + struct.pack('>I', zlib.crc32(t + c))
    open(ASSETS + 'textures/item/fuzil_arcano.png', 'wb').write(b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', L, L, 8, 6, 0, 0, 0)) + ch(b'IDAT', zlib.compress(linhas, 9)) + ch(b'IEND', b''))
    print(len(P), 'peças; textura usada até a linha', prat[1] + prat[2])
