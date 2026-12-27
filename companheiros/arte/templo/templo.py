"""O desenho do Templo do Okami: a ilha, a subida, a arena, o santuário e o disco do sol.
Eixo norte-sul em x = 99. O jogador chega pelo sul (z grande) e sobe para o norte, até o disco."""
from formas import *

LADO, ALTURA = 200, 144
SUL = 6                             # na saída tudo anda 6 blocos para o sul, para caber a rocha atrás do disco
CX, CZ = 99, 54                     # centro da arena
A, B2, B1, CHE = 66, 54, 42, 34      # bloco do chão: arena, pátio de cima, pátio de baixo, chegada
LIVRE = 24.5                        # raio livre da arena
VIDRO = 'aether:quicksoil_glass'
g = Grade(); voa = []; baus = []; quedas = []; topo = {}; fundo = {}; piso = {}

# ---------- ilha ----------
BOLAS = ((99, 52, 45), (99, 22, 28), (99, 112, 36), (99, 145, 28), (99, 171, 16))
def dentro(x, z):
    """Distância até a borda da ilha (positiva por dentro)."""
    s = sum(math.exp(-(math.hypot(x - a, z - b) - r) / 5) for a, b, r in BOLAS)
    return 5 * math.log(s) + (fbm(x / 13, 0, z / 13, 11) - .5) * 9
def rampa(z):
    q = ((90, A), (103, B2), (125, B2), (138, B1), (158, B1), (167, CHE), (300, CHE))
    if z <= q[0][0]: return A
    for (a, u), (b, v) in zip(q, q[1:]):
        if z <= b: return u + (v - u) * _s((z - a) / (b - a))
    return CHE
from formas import _s
def ilha():
    for x in range(LADO):
        for z in range(-SUL + 1, LADO - SUL):
            e = dentro(x, z)
            if e <= 0: continue
            r = math.hypot(x - CX, z - CZ); h = rampa(z) + (fbm(x / 9, 1, z / 9, 21) - .5) * 3.2 - max(0, 6 - e) * .75
            if r > 39 and z < 92: h -= (r - 39) * .22
            topo[x, z] = round(h)
    for (x, z), n in list(piso.items()):
        if (x, z) in topo: topo[x, z] = n
    for (x, z), t in topo.items():
        e = max(.5, dentro(x, z)); p = 4 + e * .82 + 13 * math.exp(-(math.hypot(x - CX, z - CZ) / 13) ** 2) + (fbm(x / 15, 2, z / 15, 31, 2) - .5) * (3 + e * .9) + (fbm(x / 6, 5, z / 6, 35, 2) - .5) * min(4 + e, 11)
        fundo[x, z] = max(12, round(min(t - 2, rampa(z) - p)))
    for (x, z), t in topo.items():
        f = fundo[x, z]; pav = (x, z) in piso; viz = [topo.get((x + a, z + b), -99) for a, b in DIR.values()]; bruto = min(v for v in viz)
        for y in range(f, t + 1):
            d = t - y
            if pav: b = PEDRAT if d > 0 or bruto < t - 1 else TIJ
            elif d == 0: b = GRAMA
            elif d <= 2 + acaso(x, 0, z, 3) * 2: b = TERRA
            else:
                q = fbm(x / 7, y / 5, z / 7, 41); b = PEDRAM if q > .6 else 'minecraft:calcite' if q < .33 and fbm(x / 20, y / 3, z / 20, 43) > .45 else PEDRA
            if not pav and d > 0 and bruto < y and any(v >= y + 40 for v in viz) is False and d <= 2 and acaso(x, y, z, 5) < .5: b = PEDRAM
            g[x, y, z] = M(b)
def veios():
    """Veios de luz na rocha de baixo: clareiam a barriga da ilha, que não pega sol."""
    for (x, z), f in fundo.items():
        if dentro(x, z) < 3: continue
        alto = max([fundo.get((x + a, z + b), f) for a, b in DIR.values()])
        for y in range(f, min(alto, f + 9) + 1):
            if abs(fbm(x / 11, y / 11, z / 11, 91, 2) - .5) < .015: g.por(x, y, z, OUROV if acaso(x, y, z, 92) < .6 else BRASA)
def luz_de_baixo():
    """Luz invisível sob a rocha: sem ela a barriga da ilha fica preta no jogo."""
    for x in range(CX - 48, CX + 49, 7):
        for z in range(0, 190, 7):
            fs = [fundo[x + a, z + b] for a in (-1, 0, 1) for b in (-1, 0, 1) if (x + a, z + b) in fundo]
            if fs and min(fs) > 3: g.por(x, min(fs) - 3, z, 'minecraft:light[level=13,waterlogged=false]', False)
def coracao():
    """Cristal dourado na ponta de baixo: o sol visto por quem olha de baixo."""
    x, z = CX, CZ; y0 = max(fundo[x + a, z + b] for a in range(-6, 7) for b in range(-6, 7))
    for j in range(-y0, 6):
        r = 7.8 * (1 + (j - 5) / (y0 + 6)) ** .75
        for i in range(-8, 9):
            for k in range(-8, 9):
                d = max(abs(i), abs(k), (abs(i) + abs(k)) * .72)
                if d <= r and y0 + j >= 0:
                    aresta = abs(abs(i) - abs(k)) <= .5 or min(abs(i), abs(k)) == 0
                    g.por(x + i, y0 + j, z + k, BRASA if d < r * .45 else OURO if j % 6 == 0 else OUROL if aresta else OUROV)
    for n in range(10):                                                                  # lascas em volta
        a = 2 * math.pi * n / 10 + .2; q = 9 + 5 * acaso(n, 1, 1); u, w = round(x + math.cos(a) * q), round(z + math.sin(a) * q); f = fundo.get((u, w), 20); h = 4 + int(5 * acaso(n, 2, 2))
        for j in range(-h, 3):
            g.por(u, f + j, w, OUROV if j % 3 == 0 else OURO)
            if j > -h * .4:
                for i, k in DIR.values(): g.por(u + i, f + j, w + k, VIDRO if (i + j) % 2 else OURO)
def raizes():
    """Trepadeiras e raízes de luz penduradas na barriga da ilha."""
    for (x, z), f in fundo.items():
        q = acaso(x, 7, z, 51)
        if q < .012 and dentro(x, z) > 4:
            n = 3 + int(9 * acaso(x, 8, z, 52))
            for k in range(1, n + 1): g.por(x, f - k, z, CORR if k < n else LANT_P, False)

# ---------- chão marcado ----------
def disco_chao(cx, cz, r, n):
    for x in range(math.floor(cx - r), math.ceil(cx + r) + 1):
        for z in range(math.floor(cz - r), math.ceil(cz + r) + 1):
            if math.hypot(x - cx, z - cz) <= r: piso[x, z] = n
def ret_chao(x0, z0, x1, z1, n):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1): piso[x, z] = n
def marcar():
    disco_chao(CX, CZ, 34.2, A); ret_chao(CX - 20, 3, CX + 20, 28, A); ret_chao(CX - 14, 80, CX + 14, 90, A); disco_chao(CX - 20, 84, 5.6, A); disco_chao(CX + 20, 84, 5.6, A)
    ret_chao(CX - 13, 91, CX + 13, 102, B2)
    for x in range(CX - 26, CX + 27):
        for z in range(103, 126):
            if not (abs(x - CX) > 20 and (z < 106 or z > 122)): piso[x, z] = B2
    ret_chao(CX - 11, 126, CX + 11, 137, B1)
    for x in range(CX - 21, CX + 22):
        for z in range(138, 159):
            if not (abs(x - CX) > 16 and (z < 140 or z > 156)): piso[x, z] = B1
    ret_chao(CX - 9, 159, CX + 9, 166, CHE); disco_chao(CX, 174, 12.4, CHE)
def lances():
    """As três escadarias, com guarda-corpo em degraus e lanternas."""
    for z0, n, hi, w in ((91, 12, A, 10), (126, 12, B2, 8), (159, 8, B1, 6)):
        for i in range(n):
            z, y = z0 + i, hi - i
            for x in range(CX - w - 3, CX + w + 4):
                s = abs(x - CX)
                g.caixa(x, hi - n, z, x, y - 1, z, PEDRAT)
                if s <= w: g.por(x, y, z, esc('minecraft:quartz' if s > 2 else eVERM, 'north') if s != 3 else esc('dyenamicsandfriends:regions_unexplored_honey_painted', 'north'))
                else:
                    g.por(x, y, z, PEDRAT); g.por(x, y + 1, z, TIJ if s > w + 1 or s == w + 1 else PEDRAT); g.por(x, y + 2, z, laje('minecraft:quartz') if s != w + 2 else laje(eARDO))
            if i % 4 == 1:
                for s in (-1, 1): x = CX + s * (w + 2); g.por(x, y + 2, z, 'minecraft:polished_diorite'); lanterna_pedra(g, x, y + 3, z)
        for s in (-1, 1):                                                                # pilares de arranque
            for z, y in ((z0 - 1, hi), (z0 + n, hi - n)):
                x = CX + s * (w + 2)
                for a in (-1, 0, 1):
                    for b in (-1, 0, 1):
                        g.caixa(x + a, y + 1, z + b, x + a, y + 3, z + b, TIJ if abs(a) + abs(b) < 2 else PILAR); g.por(x + a, y + 4, z + b, laje(eARDO))
                g.por(x, y + 4, z, OUROV); g.por(x, y + 5, z, laje(eARDO))

# ---------- pisos ----------
def piso_arena():
    """Sol desenhado no chão: disco, espiral de oito chamas e anéis. Tudo no mesmo nível."""
    for x in range(CX - 36, CX + 37):
        for z in range(CZ - 36, 92):
            r = math.hypot(x - CX, z - CZ); a = math.degrees(math.atan2(z - CZ, x - CX))
            if (x, z) not in piso or r > 34.2: continue
            b = TIJ
            if r < 1.6: b = OURO
            elif r < 3.6: b = TIJ
            elif r < 4.7: b = VERM
            elif r < 11.6:
                f = (a + (r - 4.7) * 9) % 45; larg = 30 * (1 - (r - 4.7) / 7.6)
                b = (OUROL if f < larg * .45 else OURO) if f < larg else 'minecraft:calcite' if (x + z) % 2 else TIJ
            elif r < 12.7: b = VERM
            elif r < 17.4: b = 'minecraft:calcite' if (x + z) % 2 else 'minecraft:polished_diorite'
            elif r < 18.5: b = OURO if int((a % 360) / 7.5) % 2 else OUROL
            elif r < 23.5: b = 'minecraft:polished_diorite' if min(a % 15, 15 - a % 15) * math.pi / 180 * r < .55 else TIJ if int((a % 360) / 15) % 2 else 'minecraft:calcite'
            elif r < 24.6: b = VERM
            elif r < 26.5: b = 'minecraft:polished_diorite'
            else: b = 'minecraft:cherry_planks' if r < 32 else PEDRAT
            g.por(x, A, z, b)
    for n in range(24):                                                                  # luz embutida, rente ao chão
        for r in (18, 24.1):
            if r == 18 and n % 2: continue
            t = math.radians(n * 15 + 7.5); g.por(round(CX + math.cos(t) * r), A, round(CZ + math.sin(t) * r), OUROV)
    for n in range(8): t = math.radians(n * 45 + 22.5); g.por(round(CX + math.cos(t) * 11.9), A, round(CZ + math.sin(t) * 11.9), OUROV)
    g.por(CX, A + 1, CZ, 'soberania_companheiros:altar_do_sol[estado=dormindo]')
def piso_patios():
    for (x, z), n in piso.items():
        s = abs(x - CX)
        if n == B2 and 103 <= z <= 125 or n == B1 and 138 <= z <= 158:
            b = TIJ
            if s <= 1: b = VERM
            elif s == 2: b = OURO if z % 3 == 0 else OUROL
            elif s <= 5: b = BRANCO if (x + z) % 2 else TIJ
            elif s == 6: b = 'minecraft:polished_diorite'
            else: b = escolhe((('minecraft:calcite', 4), ('minecraft:polished_diorite', 1), (TIJ, 3)), x, n, z, 61)
            g.por(x, n, z, b)
        elif n == CHE and z >= 167:
            r = math.hypot(x - CX, z - 174); g.por(x, n, z, OURO if r < 1.5 else BRANCO if r < 3.4 else VERM if r < 4.5 else TIJ if r < 8 else 'minecraft:polished_diorite' if r < 9 else escolhe((('minecraft:calcite', 3), (TIJ, 3), (PEDRAT, 1)), x, n, z, 62))
            if 8 < r < 9 and (x - CX) % 6 == 0: g.por(x, n, z, OUROV)
        elif n == A and z >= 88 and s <= 14: g.por(x, n, z, VERM if s <= 1 else OURO if s == 2 else TIJ)
def muretas():
    """Parapeito na beira de todo piso alto, fora das passagens."""
    for (x, z), n in list(piso.items()):
        if n == A and (z < 88 or abs(x - CX) <= 13) or n in (B2, B1, CHE) and (91 <= z <= 102 or 126 <= z <= 137 or 159 <= z <= 166): continue
        s = abs(x - CX); viz = [(x + a, z + b) for a in (-1, 0, 1) for b in (-1, 0, 1) if a or b]
        if all(piso.get(v, -99) >= n or piso.get(v) is not None and v[1] != z and s <= 14 for v in viz): continue
        if n == CHE and x < CX and 171 <= z <= 177: continue                              # saída para a ponte
        if s <= 12 and any(z == q for q in (103, 125, 138, 158, 90)): continue
        g.por(x, n + 1, z, TIJ); g.por(x, n + 2, z, laje(eARDO) if (x + z) % 5 else OUROV)
        if not (x + z) % 5: g.por(x, n + 3, z, laje(eARDO))

# ---------- claustro ----------
def polar(x, z): return math.hypot(x - CX, z - CZ), math.degrees(math.atan2(z - CZ, x - CX)) % 360
def vao(x, z): return abs(x - CX) <= 11 and z > CZ or abs(x - CX) <= 15 and z < CZ
def claustro():
    """Galeria coberta em volta da arena: abrigo contra ataque à distância e parede contra o vazio."""
    alt = {}
    for x in range(CX - 36, CX + 37):
        for z in range(CZ - 36, CZ + 37):
            r, a = polar(x, z); k = a % 15
            if vao(x, z): continue
            if 31.4 <= r < 33.4:                                                         # parede de fora
                poste = abs(k - 7.5) > 6.2
                for y in range(A + 1, A + 8):
                    d = y - A; b = VERM if poste or d in (3, 7) else PEDRAT if d < 3 else LISO
                    if d in (4, 5, 6) and 4.4 < k < 10.6 and not poste: b = 'minecraft:white_stained_glass' if d != 5 else VIDRO
                    g.por(x, y, z, b)
            if 26.4 <= r < 27.45: g.por(x, A + 7, z, VERM)
            if 24.9 <= r <= 35.6:
                q = int(abs(r - 30.2) / .92); alt[x, z] = 2 * (A + 7) + (9, 8, 6, 4, 3, 2)[min(q, 5)]
    for n in range(24):
        t = math.radians(n * 15); u, w = CX + math.cos(t) * 26.9, CZ + math.sin(t) * 26.9
        if vao(round(u), round(w)): continue
        largo = n % 3 == 0
        for x in range(round(u) - 3, round(u) + 4):
            for z in range(round(w) - 3, round(w) + 4):
                r, a = polar(x, z); q = abs((a - n * 15 + 180) % 360 - 180) * math.pi / 180 * r
                if 26.3 <= r < 27.5 and q < (1.75 if largo else .6) or (x, z) == (round(u), round(w)):
                    for y in range(A + 1, A + 8): g.por(x, y, z, NEGRO if y == A + 1 else (PEDRAT if largo and y < A + 5 and (x, z) != (round(u), round(w)) else VERM) if y < A + 6 or not largo else VERM)
        for e in (0, 1):                                                                 # lanternas entre as colunas
            s = math.radians(n * 15 + 7.5); rr = 29; x, z = round(CX + math.cos(s) * rr), round(CZ + math.sin(s) * rr)
            if not vao(x, z): g.por(x, A + 7, z, eVERM + '_planks'); g.por(x, A + 6, z, LANT_P)
    telhado(g, alt, eTELHA, TELHA, (eARDO, ARDO), sobre=False, degrau=False)
    for (x, z), t in alt.items():
        r, a = polar(x, z)
        if 29.7 <= r < 30.75:
            y = t // 2 + t % 2; nn = min(a % 15, 15 - a % 15) * math.pi / 180 * r < .8; g.por(x, y, z, OURO if nn else ARDO)
            if nn: g.por(x, y + 1, z, laje('dyenamicsandfriends:regions_unexplored_honey_painted'))
def torres_do_portao():
    """Duas torres de dois telhados ao lado do Portal do Sol."""
    for s in (-1, 1):
        x, z = CX + s * 20, 84
        for i in range(-4, 5):
            for k in range(-4, 5):
                q = max(abs(i), abs(k)); canto = abs(i) == 4 and abs(k) == 4
                for y in range(A - 4, A + 17):
                    d = y - A
                    if q == 4 and d <= 9: b = PEDRAT if d < 4 else VERM if canto or d in (4, 9) else LISO if abs(i) not in (0, 1) and abs(k) not in (0, 1) or d in (5,) else VIDRO
                    elif q <= 3 and d <= 0: b = PEDRAT
                    elif q == 3 and 9 < d <= 16: b = VERM if abs(i) == abs(k) or d in (10, 16) else LISO if min(abs(i), abs(k)) > 1 or d == 11 else VIDRO
                    else: continue
                    g.por(x + i, y, z + k, b)
        a1 = quatro_aguas(x - 6, z - 6, x + 6, z + 6, A + 9, 3.2, 1.3, 1.6); a1 = {c: v for c, v in a1.items() if max(abs(c[0] - x), abs(c[1] - z)) > 2}
        telhado(g, a1, eTELHA, TELHA, (eARDO, ARDO)); g.caixa(x - 2, A + 10, z - 2, x + 2, A + 16, z + 2, None)
        a2 = quatro_aguas(x - 6, z - 6, x + 6, z + 6, A + 16, 6.5, 1.5, 1.9); telhado(g, a2, eTELHA, TELHA, (eARDO, ARDO))
        for k in range(5): g.por(x, A + 23 + k, z, OURO if k < 3 else OUROV if k == 3 else 'minecraft:end_rod[facing=up]')
        for i in range(-1, 2): g.por(x + i, A + 23, z, OURO); g.por(x, A + 23, z + i, OURO)
        for y in range(A + 1, A + 15): g.por(x, y, z, BRASA if y in (A + 5, A + 14) else VERM)

# ---------- santuário e disco ----------
SOL = (CX, 104)
def santuario():
    y0 = A + 3
    for x in range(CX - 17, CX + 18):
        for z in range(5, 24):
            s = abs(x - CX)
            if s <= 12 and z >= 21: g.caixa(x, A + 1, z, x, A + 23 - z, z, PEDRAT); g.por(x, A + 24 - z, z, esc('minecraft:quartz' if s > 2 else eVERM, 'north'))
            elif z <= 20 or s > 12: g.caixa(x, A + 1, z, x, y0 - 1, z, PEDRAT); g.por(x, y0, z, 'minecraft:cherry_planks' if 8 <= z <= 19 and s <= 14 else TIJ)
    for s in (-1, 1):                                                                    # muro entre o claustro e o santuário
        for z in range(18, 31):
            for x in (CX + s * 16, CX + s * 17):
                for y in range(A + 1, A + 8): g.por(x, y, z, VERM if y in (A + 3, A + 7) or z % 4 == 2 else PEDRAT if y < A + 3 else LISO)
                g.por(x, A + 8, z, ARDO); 
            g.por(CX + s * 15, A + 8, z, laje(eTELHA)); g.por(CX + s * 18, A + 8, z, laje(eTELHA)); g.por(CX + s * 16, A + 9, z, laje(eTELHA)); g.por(CX + s * 17, A + 9, z, laje(eTELHA))
    for x in (-14, -9, -4, 4, 9, 14):                                                    # colunas da frente e do fundo
        for z in (19, 8):
            for y in range(y0 + 1, y0 + 10): g.por(CX + x, y, z, NEGRO if y == y0 + 1 else OURO if y == y0 + 9 else VERM)
    for z in range(8, 20):
        for s in (-1, 1):
            for y in range(y0 + 1, y0 + 10):
                if (CX + s * 14, y, z) not in g: g.por(CX + s * 14, y, z, VERM if z in (8, 13, 19) or y in (y0 + 5, y0 + 9) else LISO if y < y0 + 5 else VIDRO if z % 3 else LISO)
    for x in range(-14, 15):
        for y in range(y0 + 1, y0 + 10):
            if (CX + x, y, 8) not in g: g.por(CX + x, y, 8, VERM if y in (y0 + 5, y0 + 9) else LISO)
        g.por(CX + x, y0 + 9, 19, VERM if abs(x) not in (4, 9, 14) else OURO); g.por(CX + x, y0 + 8, 19, VERM if abs(x) > 9 or abs(x) in (4, 5, 8, 9) else laje(eVERM, 'top'))
    alt = quatro_aguas(CX - 19, 3, CX + 19, 24, y0 + 9, 9.5, 1.5, 2.2); telhado(g, alt, eTELHA, TELHA, (eARDO, ARDO)); 
    yc = cumeeira(g, alt, 'x')
    for s in (-1, 1):                                                                    # traves cruzadas nas pontas da cumeeira
        x = CX + s * 8
        for k in range(5):
            for q in (-1, 1): g.por(x, yc + k, 13 + q * (k - 1), VERM if k < 4 else OURO)
    for x in range(CX - 5, CX + 6, 5):
        for q in (-1, 0, 1): g.por(x, yc + 1, 13 + q, OURO)
    for i in range(-4, 5):                                                               # espelho do sol, dentro
        for j in range(-4, 5):
            r = math.hypot(i, j)
            if r < 4.4: g.por(CX + i, y0 + 5 + j, 9, OUROV if r < 2.4 else OUROL if r < 3.2 else OURO)
    for x in range(CX - 4, CX + 5): g.por(x, y0 + 1, 10, TIJ); g.por(x, y0 + 1, 11, esc('minecraft:quartz', 'north'))
    for i, x in enumerate((-4, -3, 3, 4)): g.por(CX + x, y0 + 2, 10, 'minecraft:%s_candle[candles=%d,lit=true,waterlogged=false]' % (('orange', 'white')[i % 2], 3 + i % 2))
    for x in (-11, -6, 0, 6, 11): g.por(CX + x, y0 + 9, 14, eVERM + '_planks'); g.por(CX + x, y0 + 8, 14, CORR); g.por(CX + x, y0 + 7, 14, LANT_P)
    for x in (-11, 11): bau(CX + x, y0 + 1, 9, 'south', 'santuario')
def disco():
    """O grande sol: miolo claro, oito braços em espiral, aro duplo e chamas curvas. Três blocos de espessura."""
    cx, cy = SOL
    for x in range(cx - 29, cx + 30):
        for y in range(cy - 29, cy + 30):
            i, j = x - cx, y - cy; r = math.hypot(i, j); a = math.degrees(math.atan2(j, i)) % 360; b = rel = None
            if r < 4.6: b, rel = OUROV, 2
            elif r < 6: b, rel = OURO, 2
            elif r < 9.4: b, rel = OUROL if (a + r * 10) % 30 < 15 else OURO, 1
            elif r < 10.6: b, rel = VERM, 1
            elif r < 14:
                f = (a - (r - 10) * 9) % 45
                if f < 17: b, rel = OURO if 4 < f < 13 else OUROL, 0
            elif r < 15.2: b, rel = OURO, 2
            elif r < 17.8:
                k = a % 22.5; b, rel = OUROV if abs(k - 11.25) * math.pi / 180 * r < 1.1 and 15.6 < r < 17.6 else VERM, 1
            elif r < 19.2: b, rel = OURO, 2
            else:
                p = (a + (r - 19) * 3.4) % 45; lon = abs(p - 22.5); alcance, meia = (28.5, 11.5) if True else (0, 0)
                q = (a + 22.5 + (r - 19) * 3.0) % 45; lon2 = abs(q - 22.5)
                def lingua(l, fim, larg): t = (r - 19) / (fim - 19); return t < 1 and l * math.pi / 180 * r < larg * (1 - t) ** .75
                if lingua(lon, 28.8, 5.2): b, rel = BRASA if lingua(lon, 27, 2.6) else LARANJA if lingua(lon, 28, 4) else VERM, 0
                elif lingua(lon2, 24.5, 3.8): b, rel = OUROL if lingua(lon2, 23, 1.8) else LARANJA, 0
            if b is None: continue
            for z in range(3, 6 + rel): g.por(x, y, z, b if z > 3 or b not in (OUROV,) else OURO, sobre=True if z >= 3 and y > A + 12 else False)
    for s in (-1, 1):                                                                    # pilares que seguram o disco, por trás
        for y in range(A + 1, 108):
            w = 1 if y < 88 else 0
            for a in range(-w, w + 1): g.por(cx + s * 16 + a, y, 2, VERM if y % 12 else OURO, False); g.por(cx + s * 16 + a, y, 1 if w else 2, PEDRAT if y < A + 14 else VERM, False)
        g.por(cx + s * 16, 108, 2, OURO)
    for y in (88, 104):
        for x in range(cx - 18, cx + 19): g.por(x, y, 2, VERM, False)

# ---------- pátios ----------
LOOT = 'soberania_companheiros:chests/templo_do_okami/'
def bau(x, y, z, facing, qual): g.por(x, y, z, 'minecraft:chest[facing=%s,type=single,waterlogged=false]' % facing); baus.append(((x, y, z), LOOT + qual))
def canteiro(x0, z0, x1, z1, y, sal):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b = x in (x0, x1) or z in (z0, z1)
            g.por(x, y, z, PEDRAT if b else GRAMA)
            if b: g.por(x, y + 1, z, laje(ePEDRAT))
            elif acaso(x, y, z, sal) < .5: g.por(x, y + 1, z, petala(x, z), False)
def petala(x, z): return 'minecraft:pink_petals[facing=%s,flower_amount=%d]' % (('north', 'east', 'south', 'west')[int(acaso(x, 1, z, 71) * 3.99)], 1 + int(acaso(x, 2, z, 72) * 3.99))
def tanque(x0, z0, x1, z1, y):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b = x in (x0, x1) or z in (z0, z1); g.por(x, y - 1, z, PEDRAT); g.por(x, y, z, TIJ if b else AGUA)
            if b: g.por(x, y + 1, z, laje('minecraft:quartz'))
def casa(x0, z0, x1, z1, y, h, aberta, alto=4.2):
    """Pavilhão pequeno de colunas; aberta = lado sem parede ('' = todos abertos)."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            canto = x in (x0, x1) and z in (z0, z1); lado = 'west' if x == x0 else 'east' if x == x1 else 'north' if z == z0 else 'south' if z == z1 else None
            g.por(x, y, z, 'minecraft:cherry_planks' if lado is None else PEDRAT)
            for k in range(1, h + 1):
                if canto: g.por(x, y + k, z, NEGRO if k == 1 else VERM)
                elif lado and k == h: g.por(x, y + k, z, VERM)
                elif lado and aberta and lado != aberta: g.por(x, y + k, z, PEDRAT if k == 1 else VIDRO if k in (3, 4) and (x + z) % 3 else LISO)
    alt = quatro_aguas(x0 - 2, z0 - 2, x1 + 2, z1 + 2, y + h, alto, 1.4, 1.4); telhado(g, alt, eTELHA, TELHA, (eARDO, ARDO)); cumeeira(g, alt, 'x' if x1 - x0 >= z1 - z0 else 'z')
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2; g.por(cx, y + h, cz, eVERM + '_planks'); g.por(cx, y + h - 1, cz, LANT_P)
def patio_de_baixo():
    y = B1; tanque(CX - 18, 144, CX - 12, 150, y + 1)                                     # casa da água
    for x, z in ((-19, 143), (-11, 143), (-19, 151), (-11, 151)): g.caixa(CX + x, y + 1, z, CX + x, y + 6, z, VERM); g.por(CX + x, y + 1, z, NEGRO)
    for x in range(-19, -10): g.por(CX + x, y + 6, 143, VERM); g.por(CX + x, y + 6, 151, VERM)
    for z in range(143, 152): g.por(CX - 19, y + 6, z, VERM); g.por(CX - 11, y + 6, z, VERM)
    alt = quatro_aguas(CX - 21, 141, CX - 9, 153, y + 6, 4.6, 1.4, 1.5); telhado(g, alt, eTELHA, TELHA, (eARDO, ARDO)); cumeeira(g, alt, 'z'); g.por(CX - 15, y + 6, 147, eVERM + '_planks'); g.por(CX - 15, y + 5, 147, LANT_P)
    casa(CX + 11, 143, CX + 19, 151, y, 5, 'west')                                        # casa de chá: camas, fogueira e um baú
    for z in (145, 147): g.por(CX + 17, y + 1, z, 'minecraft:white_bed[facing=east,occupied=false,part=foot]'); g.por(CX + 18, y + 1, z, 'minecraft:white_bed[facing=east,occupied=false,part=head]')
    g.por(CX + 14, y, 147, 'minecraft:campfire[facing=west,lit=true,signal_fire=false,waterlogged=false]'); bau(CX + 17, y + 1, 150, 'north', 'chegada')
    for s in (-1, 1):
        canteiro(CX + s * 9 - 1, 153, CX + s * 9 + 1 + 1, 156, y, 63 + s); lanterna_pedra(g, CX + s * 8, y + 1, 141, True)
        arvore(g, CX + s * 9, y + 1, 155, 8, 80 + s, larga=.8, livre=4, inclina=(s * 2.4, 1))
def patio_de_cima():
    y = B2
    for s in (-1, 1):
        lobo_base(CX + s * 17, y, 107, s)
        canteiro(CX + s * 20 - 5, 114, CX + s * 20 + 5, 122, y, 66 + s); arvore(g, CX + s * 20, y + 1, 118, 13, 90 + s, larga=1.0, livre=6, inclina=(s * 3.2, 2))
        for z in (113, 123): lanterna_pedra(g, CX + s * 10, y + 1, z, True)
    bau(CX - 24, y + 1, 111, 'east', 'patio'); bau(CX + 24, y + 1, 111, 'west', 'patio')
def lobo_base(x, y, z, s):
    for i in range(-5, 6):
        for k in range(-4, 6):
            b = abs(i) == 5 or k in (-4, 5); g.por(x + i, y + 1, z + k, PEDRAT)
            if not b: g.por(x + i, y + 2, z + k, TIJ); g.por(x + i, y + 3, z + k, OURO if abs(i) == 4 or k in (-3, 4) else TIJ)
    lobo(g, x, y + 4, z, s)

# ---------- caminho de ilhotas ----------
ILHOTAS = ((68, 176, 31, 7.5), (43, 172, 26, 8), (41, 144, 20, 7.5), (30, 119, 14, 7.5), (28, 92, 9, 8.5))
def ilhota(cx, cz, t, r, sal, funda=1.25):
    for x in range(math.floor(cx - r - 3), math.ceil(cx + r + 3) + 1):
        for z in range(math.floor(cz - r - 3), math.ceil(cz + r + 3) + 1):
            e = r - math.hypot(x - cx, z - cz) + (fbm(x / 5, 3, z / 5, sal) - .5) * 4.5
            if e <= 0 or not (0 <= x < LADO and -SUL <= z < LADO - SUL): continue
            f = max(0, round(t - 2 - e * funda - 5 * max(0, fbm(x / 3, 4, z / 3, sal) - .5) * min(e, 5)))
            for y in range(f, t + 1): g.por(x, y, z, GRAMA if y == t else TERRA if y >= t - 2 else PEDRAM if fbm(x / 5, y / 4, z / 5, 41) > .56 else PEDRA, False)
def caminho():
    for n, (x, z, t, r) in enumerate(ILHOTAS): ilhota(x, z, t, r, 100 + n, 1.25 if t > 12 else .8); voa.append((x, t, z))
    I = ILHOTAS
    ponte(g, (CX - 12, CHE, 175), (74, 31, 175), 1, 1.5); ponte(g, (62, 31, 174), (50, 26, 174), 1, 1.2)
    ponte(g, (42, 26, 165), (42, 20, 150), 1, 1); ponte(g, (35, 20, 143 - 5), (35, 14, 124), 1, 1); ponte(g, (29, 14, 113), (29, 9, 99), 1, 1)
    for (x0, z0), (x1, z1), y in (((73, 175), (62, 174), 31), ((50, 174), (42, 166), 26), ((42, 149), (35, 139), 20), ((35, 124), (29, 114), 14), ((29, 98), (28, 88), 9)):
        for x, _, z in linha((x0, 0, z0), (x1, 0, z1)):
            for a in (-1, 0, 1):
                for b in (-1, 0, 1):
                    if (x + a, y, z + b) in g and g[x + a, y, z + b].startswith('aether:aether_grass'): g.por(x + a, y, z + b, escolhe(((PEDRAT, 3), (PEDRAM, 2), ('minecraft:calcite', 2)), x + a, y, z + b, 73))
    for x, z, y in ((66, 171, 31), (46, 177, 26), (38, 170, 26), (45, 146, 20), (37, 147, 20), (26, 121, 14), (34, 119, 14), (24, 90, 9), (33, 94, 9)): lanterna_pedra(g, x, y + 1, z)
    arvore(g, 69, 32, 181, 8, 120, larga=.95, livre=4, inclina=(-1, 2)); arvore(g, 38, 27, 176, 9, 121, larga=1, livre=5, inclina=(-3, 2)); arvore(g, 45, 21, 141, 7, 122, 'cherry', larga=.9, livre=4, inclina=(3, -1)); arvore(g, 25, 15, 116, 7, 123, 'aether:golden_oak_wood[axis=y]', 'aether:golden_oak', .9, 4, (-2, -1))
    torii(g, 28, 10, 90, 3, 8, 0)
    # cais: a queda-d'água dele é a subida para quem está nas ilhas de baixo
    x, z, t, r = I[4]; bica(x - 1, t, z - 6, 'north', 3)
def bica(x, y, z, lado, larg=3):
    """Poço raso que transborda pela beira. No mundo, a queda desce até achar terra; dá para subir nadando por ela."""
    a, b = DIR[lado]; k = 0
    ilha_ = lambda u, w: any((u, y - j, w) in g for j in range(1, 14))
    px, pz = (1, 0) if a == 0 else (0, 1); m = larg // 2
    fim = max(q for q in range(24) if any(ilha_(x + a * q + px * w, z + b * q + pz * w) for w in range(-m, m + 1)))
    for q in range(-1, fim + 1):
        for w in range(-m - 1, m + 2):
            c = (x + a * q + px * w, z + b * q + pz * w); beira = abs(w) == m + 1 or q == -1
            g.por(c[0], y - 1, c[1], PEDRAT); g.por(c[0], y, c[1], PEDRAT if beira else AGUA)
            for j in range(2, 9):
                if (c[0], y - j, c[1]) in g and g[c[0], y - j, c[1]] != GRAMA and 'petals' not in g[c[0], y - j, c[1]]: break
                g.por(c[0], y - j, c[1], PEDRAM if j > 2 else PEDRAT)
            for u in range(1, 4):
                if (c[0], y + u, c[1]) in g and 'leaves' not in g[c[0], y + u, c[1]]: g.pop((c[0], y + u, c[1]))
            if beira and (q in (-1, fim)) and abs(w) == m + 1: lanterna_pedra(g, c[0], y + 1, c[1])
    for w in range(-m, m + 1): quedas.append((x + a * (fim + 1) + px * w, y, z + b * (fim + 1) + pz * w))
def satelites():
    """Ilhas pequenas em volta, só de enfeite."""
    for n, (x, z, t, r, k) in enumerate(((172, 44, 74, 8, 0), (181, 98, 50, 7, 1), (164, 152, 38, 9, 2), (22, 34, 80, 7.5, 1), (140, 186, 26, 6, 0), (186, 14, 92, 6, 2))):
        ilhota(x, z, t, r, 130 + n, 1.6); voa.append((x, t, z))
        if k == 0: arvore(g, x, t + 1, z, 9, 140 + n, larga=1.05, livre=4)
        elif k == 1: arvore(g, x - 1, t + 1, z, 8, 140 + n, 'aether:golden_oak_wood[axis=y]', 'aether:golden_oak', 1, 4); lanterna_pedra(g, x + 3, t + 1, z + 2)
        else: torii(g, x, t + 1, z, 3, 8, 0); lanterna_pedra(g, x + 4, t + 1, z - 3)
def nuvens():
    cai = {(x + a, z + b) for x, _, z in quedas for a in (-2, -1, 0, 1, 2) for b in (-2, -1, 0, 1, 2)}; antes = set(g)
    for n, (x, y, z, r) in enumerate(((52, 44, 30, 9), (150, 46, 34, 10), (156, 40, 74, 8), (44, 42, 70, 8), (146, 32, 118, 9), (62, 30, 140, 7), (134, 22, 158, 8), (118, 12, 176, 7), (172, 24, 128, 8), (14, 60, 60, 7), (176, 62, 70, 7), (12, 30, 150, 8), (60, 14, 190, 7))): nuvem(g, x, y, z, r, 150 + n)
    for c in [c for c in g if c not in antes and (c[0], c[2]) in cai]: del g[c]

# ---------- verde ----------
def verde():
    """Mato, flores e árvores no que sobrou de grama, longe dos pisos."""
    arv = []
    for (x, z), t in sorted(topo.items()):
        if (x, z) in piso or g.get((x, t, z)) != GRAMA or (x, t + 1, z) in g: continue
        e = dentro(x, z); q = acaso(x, 9, z, 77); perto = min((max(abs(x - a), abs(z - b)) for a, b in PISO_BORDA), default=99)
        if e > 3.2 and perto >= 3 and all(math.hypot(x - a, z - b) > 8.5 for a, b in arv) and q < .3: arv.append((x, z)); continue
        if q < .5: g.por(x, t + 1, z, petala(x, z))
        elif q < .66: g.por(x, t + 1, z, 'minecraft:short_grass')
        elif q < .69: g.por(x, t + 1, z, 'aether:white_flower')
        elif q < .71: g.por(x, t + 1, z, 'aether:purple_flower')
    for x, z in arv:
        t = topo[x, z]; q = acaso(x, 3, z, 78); d = math.hypot(x - CX, z - (CZ if z < 92 else z)) or 1; fora = ((x - CX) / d, (z - CZ) / d if z < 92 else 0); alto = 8 + int(4 * acaso(x, 4, z, 79))
        l, f = ('cherry', 'cherry') if q < .74 else ('aether:golden_oak_wood[axis=y]', 'aether:golden_oak') if q < .9 else ('cherry', 'biomeswevegone:white_sakura')
        arvore(g, x, t + 1, z, alto, x * 7 + z, l, f, 1.0, 4, (fora[0] * 3, fora[1] * 3))
PISO_BORDA = []

def montar():
    marcar(); ilha(); PISO_BORDA.extend((x, z) for x, z in piso if any((x + a, z + b) not in piso for a, b in DIR.values()))
    piso_patios(); lances(); piso_arena(); veios(); coracao(); luz_de_baixo(); raizes(); muretas()
    claustro(); torres_do_portao(); santuario(); disco()
    torii(g, CX, A + 1, 88, 12, 24, 1)                                        # Portal do Sol
    torii(g, CX, CHE + 1, 168, 9, 20, 1, corda=True)                                      # portal da chegada
    torii(g, CX, B1 + 1, 138, 11, 23, 1)                                                  # portal do segundo lance
    patio_de_baixo(); patio_de_cima(); verde(); caminho(); satelites()
    for s, z in ((-1, 62), (1, 62), (-1, 38), (1, 38)): bica(CX + s * 38, topo_de(CX + s * 38, z), z, 'west' if s < 0 else 'east', 5 if z == 62 else 3)
    for s in (-1, 1): bica(CX + s * 29, topo_de(CX + s * 29, 116), 116, 'west' if s < 0 else 'east', 3)
    nuvens(); conectar(g)
    return g
def topo_de(x, z): return topo[x, z]
