"""Monta a capital da Tecnocracia Stifler e grava um .schem (Sponge v2). Desenho próprio, feito só por este código.
Uso: python3 -I gerar_capital.py capital.schem [--rascunho]
Mesma saída sempre: a variação vem de um hash da posição, sem sorteio. --rascunho pula a luz invisível (só para ver o desenho)."""
import sys, time
sys.path.insert(0, __import__('os').path.dirname(__import__('os').path.abspath(__file__))); sys.dont_write_bytecode = True
from pecas import *
import edificios as ed
import castelo as cas
from comum import ilhas

L, C, G = 257, 128, 6             # largura, coluna central, y do chão dentro do schem
N = 80                            # a cidadela avança isto para o norte: aqui z vai de -N a L - 1; no schem soma-se N
LZ = L + N
def lado_pos(s, d, r):
    """s ao longo do lado r (0 norte, 1 leste, 2 sul, 3 oeste), d de fora para dentro."""
    x, z = girar_pos(s, d, *((L, LZ) if r % 2 == 0 else (LZ, L)), r); return x, z - N
LADOS = [(L, C), (LZ, C + N), (L, C), (LZ, L - 1 - C)]      # comprimento e coluna do portão de cada lado
R = 37                            # raio da praça
m = Obra()                        # o mundo; y = 0 é a rua

# =============== chão ===============
AVENIDA = mix(('polished_andesite', 5), ('create:polished_cut_andesite', 4), ('create:cut_andesite_bricks', 3))
RUA = mix(('tuff_bricks', 5), ('polished_tuff', 4), ('create:cut_andesite_bricks', 2), sal=1)
RONDA = mix(('stone_bricks', 5), ('tuff_bricks', 3), ('polished_tuff', 3), sal=2)
PATIO = mix(('create:small_limestone_bricks', 5), ('create:cut_limestone', 3), sal=3)
FABRIL = mix(('immersiveengineering:concrete_tile', 5), ('immersiveengineering:concrete', 3), ('polished_tuff', 2), sal=4)
def terreno():
    for x in range(L):
        for z in range(-N, L):
            for y in range(-G, 0): m.b[x, y, z] = 'minecraft:stone' if y < -2 else 'minecraft:dirt'
            m.b[x, 0, z] = 'minecraft:grass_block[snowy=false]'
def piso(x0, z0, x1, z1, mat, meio_fio=None):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b = meio_fio if meio_fio and (x in (x0, x1) or z in (z0, z1)) else mat
            m.por(x, 0, z, b)
def veio(x, z):
    """Veio de mana no chão: vidro roxo com luz embaixo."""
    m.por(x, 0, z, VR); m.por(x, -1, z, FROG if (x + z) % 2 == 0 else 'amethyst_block')
def ruas():
    for r in range(4):                                                           # ronda por dentro do muro
        for s in range(10, LADOS[r][0] - 10):
            for d in range(10, 16): x, z = lado_pos(s, d, r); m.por(x, 0, z, 'polished_deepslate' if d in (10, 15) else RONDA)
    for q in ((23, 88, 80, 92), (177, 88, 233, 92), (80, 23, 86, 122), (170, 23, 176, 122), (86, 134, 90, 233), (168, 134, 171, 233), (23, 167, 118, 171), (138, 167, 233, 171), (23, 201, 85, 204), (48, 134, 52, 233)): piso(*q, RUA)
    piso(16, 18, 240, 22, RUA); piso(118, -N + 16, 138, -N + 25, PATIO, 'polished_deepslate')
    for t in range(L):
        for w in range(-6, 7):
            mat = 'polished_deepslate' if abs(w) == 6 else PERGP if abs(w) == 5 else AVENIDA
            if t < C - 25 or t > C + 25:
                m.por(t, 0, C + w, mat)
                if t > C: m.por(C + w, 0, t, mat)
            if t < 23: m.por(C + w, 0, t - N, mat)
        if (t < C - 25 or t > C + 25):
            veio(t, C)
            if t > C: veio(C, t)
            if t < 23: veio(C, t - N)
def praca():
    for x, z in disco(C, C, R):
        dx, dz = x - C, z - C; d = math.hypot(dx, dz); t = math.atan2(dz, dx); k = 24
        b = PATIO(x, 0, z)
        if d > R - .8: b = 'polished_deepslate'
        elif d > 31.6 and math.cos(t * k) > .15 and d < 34.3: b = COBRE
        elif 27.4 <= d <= 31.6: b = COBRE if not 28.9 < d < 30.1 else 'waxed_exposed_cut_copper'
        elif 26.2 <= d < 27.4 or 34.3 < d < 35.3: b = OCRE
        elif 9.5 < d < 26.2 and min(abs(math.sin(t * 2 + math.pi / 2 * 0)) * d / 2, abs(math.cos(t * 2)) * d / 2) < 1.1: b = 'polished_deepslate' if abs(math.sin(t * 2)) * d / 2 < 1.1 else 'create:cut_andesite_bricks'
        elif 8.3 < d <= 9.5: b = OCRE
        elif d <= 8.3: b = RUNAM if 6.2 < d else MAGO if (abs(dx) + abs(dz)) > 6 else 'ars_nouveau:smooth_gilded_sourcestone_alternating' if d > 3 else MARMC if d > 1.2 else MARMR
        if any(math.hypot(dx - 29.5 * math.cos(k * math.pi / 8), dz - 29.5 * math.sin(k * math.pi / 8)) < .75 for k in range(16)): b = FROGA
        m.por(x, 0, z, b)
    for k in range(4, R + 1):
        for f, (a, b) in DIR.items():
            if k > 9: veio(C + a * k, C + b * k)
    cas.monumentos_da_praca(m)
    for dx, dz, g, cor, npc, tema in ((-28, -13, 3, 'red', None, 'flor'), (28, -13, 1, 'purple', 'mercador_de_mapas', 'mapa'), (-28, 13, 3, 'yellow', 'cambista', 'moeda'), (28, 13, 1, 'cyan', None, 'fruta'), (-14, 27, 2, 'orange', None, 'tecido'), (14, 27, 2, 'magenta', None, 'cristal')):
        o = ed.barraca(cor, npc, tema); X, Z = (9, 6) if g % 2 == 0 else (6, 9); o.colar(m, C + dx - X // 2, 0, C + dz - Z // 2, g, 9, 6)
    for dx, dz, t in ((-24, 24, 'purple'), (24, 24, 'purple')):
        x, z = C + dx, C + dz
        for u, v in disco(x, z, 3): m.por(u, 1, v, laje('polished_deepslate')) if (u, v) in anel(x, z, 3) else (m.por(u, 0, v, 'grass_block[snowy=false]'), m.por(u, 1, v, mistura(FLORES, u, 6, v)))
        arvore(m, x, z, t, 6, 3.2)
    for k in range(16):                                                          # luzes em volta da praça
        t = (k + .5) * math.pi / 8; x, z = C + round(math.cos(t) * 33.4), C + round(math.sin(t) * 33.4); poste(m, x, z, tipo='mana')

# =============== muralha: desenha o lado norte (fora = z 0) e gira ===============
TOPO = 12                         # bloco em que se anda na muralha
def lado(n, c):
    o = Obra()
    for s in range(n):
        k = s - c; v = abs(k)
        for d in range(3, 9):
            for y in range(-4, TOPO + 1):
                if v <= 3 and 1 <= y <= (9 if v <= 1 else 8 if v == 2 else 7): o.por(s, y, d, AR); continue
                if 4 <= d <= 7 and y < TOPO: b = 'deepslate[axis=y]'
                elif y <= 1: b = 'polished_deepslate'
                elif y == 2 or y == TOPO - 1: b = OCREB if y == 2 else COBRE
                elif y == TOPO: b = 'polished_andesite' if 3 <= d <= 8 else PERGP
                else: b = mistura([(PERG, 7), ('create:cut_limestone', 1), (PERGM, 2)], s, y, d)
                o.por(s, y, d, b)
            if v <= 3: o.por(s, 0, d, AVENIDA)
        if v > 14:
            q = v % 12
            if q == 0:                                                           # contraforte de aço
                for y in range(-4, TOPO): o.por(s, y, 2, 'polished_deepslate' if y <= 1 else ACO); o.por(s, y, 9, 'polished_deepslate' if y <= 1 else ACO)
                o.por(s, TOPO, 2, LATAO); o.por(s, TOPO, 9, LATAO)
            elif q in (5, 6, 7):                                                 # janela de mana, acesa por trás
                for y in range(4, 10):
                    for d, e in ((3, 4), (8, 7)):
                        if q == 6 and 5 <= y <= 8: o.por(s, y, d, VR); o.por(s, y, e, FROG if y % 2 else 'amethyst_block')
                        else: o.por(s, y, d, FERRO)
            if q != 0: o.por(s, TOPO, 2, esc(ePERGP, 'south', 'top')); o.por(s, TOPO, 9, esc(ePERGP, 'north', 'top'))
        else: o.por(s, TOPO, 2, PERGP); o.por(s, TOPO, 9, PERGP)
        o.por(s, TOPO + 1, 2, FUNDA)
        if k % 4 in (0, 1): o.por(s, TOPO + 2, 2, FUNDA); o.por(s, TOPO + 3, 2, laje(OCRE))
        else: o.por(s, TOPO + 2, 2, laje('deepslate_tile'))
        if v % 12 == 0 and v > 14: o.por(s, TOPO + 1, 9, LATAO); o.por(s, TOPO + 2, 9, LANT)
        else: o.por(s, TOPO + 1, 9, GLATAO)
    for k in (-198, -132, -66, 66, 132, 198):                                    # torres do meio de cada pano
        if 40 < c + k < n - 40: ed.torre_do_muro(o, c + k)
    for sinal in (-1, 1): ed.torre_do_portao(o, c + sinal * 10, sinal)
    ed.corpo_do_portao(o, c, AVENIDA)
    for i in range(13):                                                          # escada para o alto do muro
        for d in (9, 10):
            s = c - 26 - i
            for y in range(1, 1 + i): o.por(s, y, d, 'polished_deepslate' if (y + s) % 5 else FUNDA)
            o.por(s, 1 + i, d, esc('polished_deepslate', 'west'))
            for y in range(2 + i, 16): o.por(s, y, d, AR)
    for s in (c - 39, c - 40, c - 38):
        o.por(s, TOPO + 1, 9, AR)
        if s != c - 38: o.por(s, TOPO, 9, PERGP); o.por(s, TOPO, 10, PERGP); o.por(s, TOPO + 1, 10, GLATAO)
    o.por(c - 41, TOPO + 1, 10, GLATAO); o.por(c - 41, TOPO, 10, PERGP)
    return o
def muralha():
    pronto = {}
    for r, k in enumerate(LADOS):
        o = pronto.setdefault(k, lado(*k))
        for (s, y, d), b in o.b.items():
            if 10 <= s < k[0] - 10: x, z = lado_pos(s, d, r); m.b[x, y, z] = girar_estado(b, r)
    for r in range(4): x, z = lado_pos(9, 9, r); ed.torre_de_canto(m, x, z, (1 if x < C else -1, 1 if z < 0 else -1))

# =============== ferrovia suspensa: anel por dentro do muro ===============
VIA = 11                          # y do tabuleiro; os trilhos ficam em VIA + 1
def ferrovia():
    a, b, a_ = 19, L - 20, 19 - N
    for r in range(4):
        n, c = LADOS[r]
        for s in range(17, n - 17):
            for d in range(17, 22):
                if s < d or s > n - 1 - d: continue
                borda = d in (17, 21); x, z = lado_pos(s, d, r)
                m.por(x, VIA, z, ACO if borda else 'create:railway_casing' if d == 19 else ANDAIME)
                if borda: m.por(x, VIA + 1, z, GFERRO if s % 6 else LATAO); m.por(x, VIA - 1, z, viga('x' if r % 2 == 0 else 'z')) if s % 12 != 8 else None
            if 19 < s < n - 20:
                x, z = lado_pos(s, 19, r); m.por(x, VIA + 1, z, 'rail[shape=%s,waterlogged=false]' % ('east_west' if r % 2 == 0 else 'north_south'))
            v = abs(s - c)
            if v % 12 == 9 and 25 < s < n - 26:                                    # pilares, fora das avenidas
                for y in range(1, VIA): x, z = lado_pos(s, 19, r); m.por(x, y, z, 'polished_deepslate' if y < 3 else FERRO if y % 4 else LATAO)
                for d, f in ((18, 'south'), (20, 'north')):
                    x, z = lado_pos(s, d, r); m.por(x, VIA - 1, z, girar_estado(esc('polished_deepslate', f, 'top'), r)); m.por(x, 1, z, girar_estado(esc('polished_deepslate', f), r))
                x, z = lado_pos(s + 1, 19, r); m.por(x, VIA - 1, z, viga('x' if r % 2 == 0 else 'z')); m.por(x, VIA - 2, z, LANT_P)
                x, z = lado_pos(s - 1, 19, r); m.por(x, VIA - 1, z, viga('x' if r % 2 == 0 else 'z')); m.por(x, VIA - 2, z, LANT_P)
    for x, z, sh in ((a, a_, 'south_east'), (b, a_, 'south_west'), (b, b, 'north_west'), (a, b, 'north_east')):
        m.por(x, VIA + 1, z, 'rail[shape=%s,waterlogged=false]' % sh)
        for y in range(1, VIA): m.por(x, y, z, 'polished_deepslate' if y < 3 else FERRO)
    ed.trem(m, 60, VIA + 1, 19 - N, 'x', 'purple'); ed.trem(m, 237, VIA + 1, 60, 'z', 'purple'); ed.trem(m, 150, VIA + 1, 237, 'x', 'cyan'); ed.trem(m, 19, VIA + 1, 160, 'z', 'orange')

# =============== canal e lago ===============
def canal():
    def agua(x, z, fundo=2):
        for y in range(-fundo, 0): m.por(x, y, z, 'water[level=0]')
        m.por(x, 0, z, AR); m.por(x, -fundo - 1, z, 'prismarine_bricks' if (x + z) % 7 else 'sea_lantern')
    for z in range(40, 185):
        for x in range(207, 213):
            if x in (207, 212):
                for y in range(-3, 0): m.por(x, y, z, 'polished_deepslate')
                m.por(x, 0, z, PERGP)
                if z % 8 == 4: m.por(x, 1, z, LATAO); m.por(x, 2, z, LANT)
                else: m.por(x, 1, z, GLATAO)
            else: agua(x, z)
    for x in range(207, 213):
        for y in range(-3, 1): m.por(x, y, 40, 'polished_deepslate')
        m.por(x, 1, 40, GLATAO)
    for z0, z1 in ((87, 93), (121, 135), (166, 172)):                               # pontes
        for z in range(z0, z1 + 1):
            for x in range(206, 214):
                m.por(x, 0, z, (AVENIDA if z0 == 121 else RUA)); m.por(x, 1, z, AR); m.por(x, 2, z, AR)
                if z in (z0, z1): m.por(x, 1, z, GLATAO if x not in (206, 213) else LATAO); (m.por(x, 2, z, LANT) if x in (206, 213) else None)
    for x in range(206, 214): veio(x, C)

# =============== distritos ===============
def por_predio(nome, o, x0, z0, giro, X, Z):
    """Cola um prédio e abre a calçada em volta da base."""
    o.colar(m, x0, 0, z0, giro, X, Z); AREAS[nome] = (x0, z0) + ((x0 + X - 1, z0 + Z - 1) if giro % 2 == 0 else (x0 + Z - 1, z0 + X - 1))
AREAS = {}
def distritos():
    piso(23, 23, 79, 87, mix(('polished_tuff', 4), ('tuff_bricks', 3), ('ars_nouveau:sourcestone_small_bricks', 1), sal=5)); piso(177, 23, 233, 87, FABRIL); 
    piso(177, 93, 205, 121, FABRIL); piso(214, 93, 233, 121, FABRIL); piso(53, 93, 79, 121, PATIO)
    piso(91, 172, 118, 233, PATIO); piso(214, 135, 233, 166, FABRIL)
    cas.cidadela(m); cas.esplanada(m)
    ed.academia(m, por_predio)
    ed.industria(m, por_predio)
    ed.centro(m, por_predio)
    ed.bairros(m, por_predio)
    ed.jardins(m, por_predio)
def postes():
    for i in list(range(26, 92, 11)) + list(range(166, 234, 11)):
        for s in (-7, 7):
            if i > C: poste(m, C + s, i, -1 if s > 0 else 1, 0)
            poste(m, i, C + s, 0, -1 if s > 0 else 1)
    for z in range(26, 120, 12): poste(m, 79, z, 1, 0); poste(m, 177, z, -1, 0)
    for x in range(26, 80, 11): poste(m, x, 93, 0, -1); poste(m, x, 172, 0, -1); poste(m, x, 205, 0, -1)
    for x in range(180, 234, 11): poste(m, x, 93, 0, -1); poste(m, x, 172, 0, -1)
    for z in range(138, 234, 12): poste(m, 91, z, -1, 0); poste(m, 172, z, -1, 0); poste(m, 53, z, -1, 0)
    for r in range(4):
        for i in range(24, LADOS[r][0] - 22, 14): x, z = lado_pos(i, 16, r); a, b = lado_pos(i, 15, r); poste(m, x, z, a - x, b - z)

# =============== acabamento ===============
FEIRANTES = [(n, x, 176 + 6 * k, yaw) for x, yaw, ala in ((95, 270, ('feira_construcao', 'feira_sementes', 'feira_pecas', 'feira_mana', 'feira_mantimentos')),       # galeria: a ala oeste vende ao jogador
                                                          (115, 90, ('compra_colheitas', 'compra_minerios', 'compra_madeira_pedra', 'compra_espolios', 'compra_curiosidades')))   # e a leste compra dele
             for k, n in enumerate(ala)] + [('feira_flores', 100, 115, 270), ('feira_criacao', 155, 141, 90), ('feira_armazem', 114, 154, 180), ('feira_reliquias', 142, 154, 180)]          # barracas da praça
def marcadores():
    m.npc['capital'] = (C, 1, C)
    for n, x, z, yaw in FEIRANTES: m.npc[n] = (x, 1, z); m.yaw[n] = yaw              # atrás do balcão, de frente para o freguês
    for i, (x, y, z) in sorted(m.npc.items()):
        if apoio(m.b.get((x, y - 1, z))) != 1.0: print('AVISO: chão ruim para', i, m.ler(x, y - 1, z))
        m.por(x, y, z, 'soberania:marcador'); m.por(x, y + 1, z, AR)
def soltar(g):
    n = 0
    while True:
        r = [c for c in list(g) if solto(g, c)]
        for c in r: del g[c]
        n += len(r)
        if not r: return n
def pendurar(g):
    """Lustre que ficou longe do teto ganha corrente até ele."""
    ok = {(x, y + G, z + N) for x, y, z in m.voa}; s = set(ilhas(g, ok)[0]); n = 0
    while s:
        q = [s.pop()]; gr = q[:]
        while q:
            x, y, z = q.pop()
            for k in [k for k in s if max(abs(k[0] - x), abs(k[1] - y), abs(k[2] - z)) == 1]: s.remove(k); q.append(k); gr.append(k)
        t = max(c[1] for c in gr); al = [c for c in gr if c[1] == t]; x, _, z = sorted(al)[len(al) // 2]; y = t + 1
        while y < t + 20 and (x, y, z) not in g: y += 1
        if y == t + 20: print('AVISO: sem teto em', (x, t, z)); [g.pop(c) for c in gr]; continue
        for k in range(t + 1, y): g[x, k, z] = M(corrente())
        n += 1
    return n
def iluminar(g, H):
    """Onde ainda sobra escuro (sótãos, telhados, cantos), põe o bloco invisível minecraft:light."""
    lim = (L, H, LZ); luz = calcular_luz(g, lim); n = 0; esc_ = sorted(c for c in lugares_de_monstro(g, lim) if luz.get(c, 0) < 2)
    for x, y, z in esc_:
        if luz.get((x, y, z), 0) >= 2: continue
        q = (x, y + 1, z) if (x, y + 1, z) not in g else (x, y, z)
        if q in g: continue
        g[q] = 'minecraft:light[level=14,waterlogged=false]'; n += 1; espalhar(g, luz, [(q, 14)], lim)
    return len(esc_), n
def main():
    saida = sys.argv[1]; t = time.time(); rasc = '--rascunho' in sys.argv
    terreno(); ruas(); canal(); praca(); distritos(); muralha(); ferrovia(); ed.estacao(m); postes(); marcadores()
    g = {(x, y + G, z + N): b for (x, y, z), b in m.b.items() if b != AR and 0 <= x < L and -N <= z < L and y + G >= 0}
    print('desenho em %.0f s' % (time.time() - t)); print('soltos removidos', soltar(g), 'lustres presos', pendurar(g)); conectar(g)
    H = max(c[1] for c in g) + 3
    if not rasc: print('células escuras, luzes invisíveis:', *iluminar(g, H))
    bl = [g.get((x, y, z), AR) for y in range(H) for z in range(LZ) for x in range(L)]
    bes = [(x, y + G, z + N, 'soberania:marcador', {'npc': i.split('#')[0], **({'yaw': m.yaw[i]} if i in m.yaw else {})}) for i, (x, y, z) in sorted(m.npc.items(), key=lambda t: t[1][1::-1])]
    gravar_schem(saida, L, H, LZ, bl, bes)
    open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'flutuantes.txt'), 'w').write('# Blocos que flutuam de propósito (x y z no schem). Escrito por gerar_capital.py.\n' + ''.join('%d %d %d\n' % (x, y + G, z + N) for x, y, z in sorted(m.voa)))
    print('altura %d, blocos %d, paleta %d, bytes %d, %.0f s' % (H, len(g), len(set(bl)), os.path.getsize(saida), time.time() - t))
if __name__ == '__main__': main()
