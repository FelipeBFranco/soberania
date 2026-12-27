"""Confere o templo pelo que está gravado no mod: monta as peças como o jigsaw do jogo e testa o resultado.
Uso: python3 -I conferir_templo.py --mods pasta --registro registro_dump.json [--cliente 1.21.1.jar] [--altar pasta de recursos do mod com o altar_do_sol]"""
import collections, glob, gzip, json, math, os, sys, zipfile
AQUI = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, AQUI); sys.dont_write_bytecode = True
from comum import *
RES = os.path.normpath(os.path.join(AQUI, '..', '..', 'src', 'main', 'resources')); NS, ID = 'soberania_companheiros', 'templo_do_okami'; D = os.path.join(RES, 'data', NS)
ALTAR = NS + ':altar_do_sol'
PISA = {'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0), 'south': (0, 0, 1), 'north': (0, 0, -1)}
CONTRA = {'east': 'west', 'west': 'east', 'up': 'down', 'down': 'up', 'south': 'north', 'north': 'south'}
VALIOSO = ('diamond_block', 'gold_block', 'emerald_block', 'netherite', 'iron_block', 'beacon', 'zanite_block', 'gravitite', 'spawner', 'ancient_debris', '_ore', 'command_block', 'lapis_block', 'raw_')
ruins = []
def linha(ok, t, extra=''):
    print(('ok    ' if ok else 'ERRO  ') + t + (': %s' % (extra,) if extra != '' else ''))
    if not ok: ruins.append(t)
def js(*p): return json.load(open(os.path.join(D, *p), encoding='utf-8'))
def blockstates(nomes, mods, cli, altar):
    porns = collections.defaultdict(set); achados = {}
    for n in nomes: a, b = n.split(':'); porns[a].add(b)
    def anda(w, cond):
        if isinstance(w, list): [anda(t, cond) for t in w]
        elif isinstance(w, dict):
            for a, t in w.items():
                if a in ('OR', 'AND'): anda(t, cond)
                else: cond.extend([a, u] for u in str(t).lower().split('|'))
    def le(nome, dado):
        q = json.loads(dado); cond = []; v = collections.defaultdict(set)
        for t in q.get('variants', {}): cond += [u.split('=') for u in t.split(',') if '=' in u]
        for t in q.get('multipart', []): anda(t.get('when', {}), cond)
        for p, t in cond: v[p].add(t)
        achados[nome] = v
    for j in [cli] + sorted(glob.glob(os.path.join(glob.escape(mods), '*.jar'))):
        with zipfile.ZipFile(j) as zp:
            tem = set(zp.namelist())
            for a, bs in porns.items():
                for b in bs:
                    k = 'assets/%s/blockstates/%s.json' % (a, b)
                    if k in tem and a + ':' + b not in achados: le(a + ':' + b, zp.read(k))
    if altar:
        f = os.path.join(altar, 'assets', NS, 'blockstates', 'altar_do_sol.json')
        if os.path.exists(f): le(ALTAR, open(f).read())
    return achados
# propriedades de verdade que o desenho do bloco não cita, com os valores que o jogo aceita
BOOL = {'true', 'false'}; NAO_CITA = {'waterlogged': BOOL, 'powered': BOOL, 'occupied': BOOL, 'signal_fire': BOOL, 'persistent': BOOL, 'distance': set('1234567'), 'level': {str(i) for i in range(16)},
    'facing': {'north', 'south', 'east', 'west'}, 'part': {'head', 'foot'}, 'type': {'single', 'left', 'right'}, 'axis': {'x', 'y', 'z'}, 'hanging': BOOL, 'open': BOOL, 'in_wall': BOOL}

def montar_pecas():
    """O jigsaw do jogo: da peça inicial para as filhas, encaixe com encaixe. Devolve {posição: estado}, {posição: nbt}, caixas, profundidade."""
    est = js('worldgen', 'structure', ID + '.json')
    def poca(p): e = js('worldgen', 'template_pool', p.split(':')[1] + '.json')['elements']; assert len(e) == 1 and e[0]['element']['projection'] == 'rigid', p; return e[0]['element']['location']
    cache = {}
    def peca(l):
        if l not in cache:
            v = ler_nbt(gzip.decompress(open(os.path.join(D, 'structure', l.split(':')[1] + '.nbt'), 'rb').read())); v = v[1] if isinstance(v, tuple) else v
            cache[l] = v
        return cache[l]
    y0 = est['start_height']['absolute'] - 1; caixas = []; mundo = {}; nbts = {}; fila = [(poca(est['start_pool']), (0, y0, 0), 0)]; fundo = 0; usados = set(); perdidos = []
    while fila:
        l, o, prof = fila.pop(0); v = peca(l); usados.add(l); tam = tuple(v['size']); cx = (o, tuple(o[i] + tam[i] for i in range(3))); fundo = max(fundo, prof)
        for outra in caixas: assert any(cx[1][i] <= outra[0][i] or outra[1][i] <= cx[0][i] for i in range(3)), 'peças se cruzam: ' + l
        caixas.append(cx); pal = [juntar(p['Name'], p.get('Properties', {})) for p in v['palette']]
        for b in v['blocks']:
            p = tuple(o[i] + b['pos'][i] for i in range(3)); s = pal[b['state']]; n = b.get('nbt')
            if s.startswith('minecraft:jigsaw'):
                f = s.split('orientation=')[1].rstrip(']').split('_')[0]
                if n['pool'] != 'minecraft:empty':
                    fl = poca(n['pool']); w = peca(fl); achou = None
                    for c in w['blocks']:
                        t = juntar(w['palette'][c['state']]['Name'], w['palette'][c['state']].get('Properties', {}))
                        if t.startswith('minecraft:jigsaw') and c['nbt']['name'] == n['target'] and t.split('orientation=')[1].rstrip(']') == CONTRA[f] + ('_north' if f in ('up', 'down') else '_up'): achou = c
                    if not achou or prof + 1 > est['size']: perdidos.append(fl)
                    else: fila.append((fl, tuple(p[i] + PISA[f][i] - achou['pos'][i] for i in range(3)), prof + 1))
                s = n['final_state']
                if s == 'minecraft:structure_void': continue
            elif n: nbts[p] = n
            mundo[p] = s
    return mundo, nbts, caixas, fundo, usados, perdidos, cache, est

def main():
    a = sys.argv[1:]; op = {a[i][2:]: a[i + 1] for i in range(0, len(a), 2)}; cli = op.get('cliente', os.path.expanduser('~/Documents/curseforge/minecraft/Install/versions/1.21.1/1.21.1.jar'))
    import gerar_templo as G
    mundo, nbts, caixas, fundo, usados, perdidos, cache, est = montar_pecas()
    print('--- peças e geração')
    arqs = {NS + ':%s/%s' % (ID, f[:-4]) for f in os.listdir(os.path.join(D, 'structure', ID))}
    linha(not perdidos and usados == arqs, 'todas as peças se encaixam (%d, profundidade %d de %d)' % (len(usados), fundo, est['size']), sorted(set(perdidos) | arqs - usados) or '')
    linha(all(max(v['size']) <= 48 for v in cache.values()), 'nenhuma peça passa de 48 de lado', '%sx%sx%s' % tuple(max(v['size'][i] for v in cache.values()) for i in range(3)))
    linha(all(v['DataVersion'] == 3955 for v in cache.values()), 'DataVersion 3955 (1.21.1) em todas')
    m, M = [min(c[0][i] for c in caixas) for i in range(3)], [max(c[1][i] for c in caixas) for i in range(3)]; ini = caixas[0]; meio = [(ini[0][i] + ini[1][i]) // 2 for i in range(3)]
    linha(all(m[i] >= meio[i] - est['max_distance_from_center'] and M[i] <= meio[i] + est['max_distance_from_center'] + 1 for i in range(3)), 'cabe no max_distance_from_center', est['max_distance_from_center'])
    x0, z0, x1, z1 = m[0], m[2], M[0] - 1, M[2] - 1; piores = [(x0, z0, x1, z1), (-z1, x0, -z0, x1), (-x1, -z1, -x0, -z0), (z0, -x1, z1, -x0)]          # os 4 giros em volta do canto do chunk
    alc = max(max(-(q[0] // 16), -(q[1] // 16), q[2] // 16, q[3] // 16) for q in piores); linha(alc <= 8, 'nos 4 giros fica a no máximo 8 chunks do início (mais que isso sairia cortado)', '%d chunks' % alc)
    linha(m[1] >= 0 and M[1] <= 256, 'cabe na altura do Aether (0 a 256)', 'y %d a %d' % (min(p[1] for p in mundo), max(p[1] for p in mundo)))
    planta, _, _ = G.planta(); g = {(x - m[0], y - G.BASE, z - m[2]): s for (x, y, z), s in mundo.items()}; ent = {(x - m[0], y - G.BASE, z - m[2]): n for (x, y, z), n in nbts.items()}
    dif = [c for c in set(g) | set(planta) if g.get(c) != planta.get(c)]; linha(not dif, 'montado, é igual à planta, bloco por bloco (%d)' % len(g), dif[:4] if dif else '')
    cs = js('worldgen', 'structure_set', ID + '.json'); p = cs['placement']; linha(p['separation'] < p['spacing'] and 1 <= p['exclusion_zone']['chunk_count'] <= 16 and cs['structures'][0]['structure'] == '%s:%s' % (NS, ID), 'conjunto de estruturas coerente', 'espaçamento %d, separação %d chunks' % (p['spacing'], p['separation']))
    linha(js('tags', 'worldgen', 'structure', ID + '.json')['values'][0]['id'] == '%s:%s' % (NS, ID) and est['biomes'] == '#%s:has_structure/%s' % (NS, ID) and js('tags', 'worldgen', 'biome', 'has_structure', ID + '.json')['values'][0]['id'] == '#aether:is_aether', 'tags de estrutura e de bioma (só #aether:is_aether)')
    ae = zipfile.ZipFile(glob.glob(os.path.join(glob.escape(op['mods']), 'aether-*.jar'))[0]); nomes = set(ae.namelist()); linha('data/aether/worldgen/structure_set/silver_and_gold_dungeons.json' in nomes and 'data/aether/tags/worldgen/biome/is_aether.json' in nomes, 'o conjunto e a tag do Aether citados existem no jar')

    print('--- blocos'); cont = collections.Counter(g.values()); nb = {partir(s)[0] for s in cont}; itens = set(json.load(open(op['registro']))['item']); bs = blockstates(nb, op['mods'], cli, op.get('altar'))
    falta = sorted(n for n in nb if n not in bs and n not in ('minecraft:light',) and n != ALTAR); linha(not falta, 'todo bloco existe nos jars do pack (%d tipos, %d estados)' % (len(nb), len(cont)), falta or '')
    semitem = sorted(n for n in nb if n not in itens and n not in ('minecraft:water', 'minecraft:light', ALTAR)); linha(not semitem, 'todos no registro do servidor', semitem or '')
    print('      ' + ('altar_do_sol conferido no ramo do outro agente' if ALTAR in bs else 'altar_do_sol ainda não está neste ramo: sem ele o centro fica vazio'))
    mau = [(s, k, v) for s in cont for n, q in [partir(s)] if n in bs for k, v in q.items() if v not in (bs[n][k] if k in bs[n] else NAO_CITA.get(k, ())) and not (k in HOR and (n.endswith('_wall') and v == 'none' or n.endswith(('_fence', '_pane')) and v in BOOL))]; linha(not mau, 'toda propriedade e todo valor existem', mau[:6] or '')
    caro = sorted({n for n in nb if any(k in n for k in VALIOSO)}); linha(not caro, 'nenhum bloco valioso para minerar', caro or '')
    vb = [(c, partir(s)[0]) for c, s in g.items() if s.startswith('minecraft:chest')]; tab = {n['LootTable'] for n in ent.values() if 'LootTable' in n}
    linha(all('LootTable' in ent.get(c, {}) for c, _ in vb) and all(os.path.exists(os.path.join(D, 'loot_table', t.split(':')[1] + '.json')) for t in tab), 'todo baú tem saque próprio', '%d baús, %d tabelas' % (len(vb), len(tab)))
    it = set()
    def anda(v):
        if isinstance(v, dict):
            if v.get('type') == 'minecraft:item': it.add(v['name'])
            [anda(w) for w in v.values()]
        elif isinstance(v, list): [anda(w) for w in v]
    for t in tab: anda(js('loot_table', t.split(':')[1] + '.json'))
    linha(it <= itens, 'os itens do saque existem', sorted(it - itens) or len(it))

    print('--- arena'); X, Y, Z = G.LADO, G.ALTURA, G.LADO; ax, ay, az = next(c for c, s in g.items() if s.startswith(ALTAR)); print('      altar na planta em %s, no mundo y %d' % ((ax, ay, az), ay + G.BASE))
    ch = lambda c: g.get(c) is None or 'light' in g[c] and g[c].startswith('minecraft:light')
    disco = [(x, z) for x in range(ax - 26, ax + 27) for z in range(az - 26, az + 27) if math.hypot(x - ax, z - az) <= 24.5]
    f = [(x, ay - 1, z) for x, z in disco if not cubo_cheio(g.get((x, ay - 1, z)))]; linha(not f, 'chão plano e inteiro em %d blocos de diâmetro' % 49, f[:5] or '')
    f = [(x, y, z) for x, z in disco for y in range(ay, ay + 24) if not ch((x, y, z)) and (x, y, z) != (ax, ay, az)]; linha(not f, '24 de altura livre sobre todo o chão', f[:5] or '')
    f = [(x, z) for x, z in disco if any(not ch((x, y, z)) for y in range(ay + 24, Y))]; print('      céu aberto em %.0f%% da arena' % (100 - 100 * len(f) / len(disco)))
    ab = [c for c in ((ax + i, ay + j, az + k) for i in range(-2, 3) for j in range(4) for k in range(-2, 3)) if not ch(c) and c != (ax, ay, az)]; linha(not ab, '5 x 5 x 4 livres em volta do altar')
    lz = calcular_luz(g, (X, Y, Z)); k = [lz.get((x, ay, z), 0) for x, z in disco if (x, z) != (ax, az)]; linha(min(k) >= 7, 'luz própria no chão da arena, mesmo de noite', 'mínima %d, média %.1f' % (min(k), sum(k) / len(k)))
    est_ = lambda x, y, z: g.get((x, y, z)); den = lambda x, z: 0 <= x < X and 0 <= z < Z
    roda = caminhar(est_, [(ax + 3, ay, az)], lambda x, z: den(x, z) and math.hypot(x - ax, z - az) <= 36)
    f = [(x, z) for x, z in disco if (x, ay, z) not in roda and (x, z) != (ax, az)]; linha(not f, 'nenhum canto da arena prende: anda-se por toda ela', f[:5] or '')
    fuga = [c for c in roda if c[2] < az + 24 and not any(cubo_cheio(g.get((c[0], y, c[2]))) or g.get((c[0], y, c[2])) for y in range(c[1] - 1, c[1] - 4, -1))]; linha(not fuga, 'da arena não se anda para o vazio', fuga[:4] or '')
    # borda: de qualquer lugar pisável da arena e da galeria, o vizinho sem chão tem de estar fechado
    beira = [c for c in roda for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (c[0] + dx, c[1], c[2] + dz) not in roda and math.hypot(c[0] + dx - ax, c[2] + dz - az) <= 35 and apoio(g.get((c[0] + dx, c[1], c[2] + dz))) is None and apoio(g.get((c[0] + dx, c[1] + 1, c[2] + dz))) is None and not any((c[0] + dx, y, c[2] + dz) in roda or g.get((c[0] + dx, y - 1, c[2] + dz)) for y in range(c[1], c[1] - 5, -1))]
    linha(not beira, 'a borda da arena e da galeria é fechada', beira[:4] or '')

    print('--- subida'); cais = min(G.voa, key=lambda v: v[1] if v[0] < 60 else 999); ini = [(x, y, z) for x in range(cais[0] - 7, cais[0] + 8) for z in range(cais[2] - 7, cais[2] + 8) for y in range(cais[1] - 2, cais[1] + 4)]
    vis = caminhar(est_, ini, den); alvo = min(((vis[c][0], c) for c in ((ax + i, ay, az + k) for i in (-1, 0, 1) for k in (-1, 0, 1)) if c in vis), default=None)
    linha(alvo is not None, 'do ancoradouro ao altar dá para ir a pé, sem pular mais de um bloco nem usar nada', '%d passos, de y %d a y %d no mundo' % (alvo[0], cais[1] + G.BASE, ay + G.BASE) if alvo else '')
    f = [c for c, _ in vb if not any((c[0] + i, c[1] + j, c[2] + k) in vis for i in (-1, 0, 1) for k in (-1, 0, 1) for j in (-1, 0, 1))]; linha(not f, 'todo baú se alcança a pé', f or '')
    if alvo:
        c = alvo[1]; cam = []
        while c: cam.append(c); c = vis[c][1]
        esc = [c for c in cam if lz.get(c, 0) < 5]; linha(not esc, 'caminho todo iluminado', esc[:4] or 'mínima %d' % min(lz.get(c, 0) for c in cam))
    preso = []                                                                   # quem nada até o alto de uma queda sai andando
    for q in G.quedas:
        poca = [c for c in ((q[0] + i, q[1], q[2] + k) for i in (-1, 0, 1) for k in (-1, 0, 1)) if g.get(c, '').startswith('minecraft:water')]; visto = set(poca)
        for x, y, z in poca:
            for c in ((x + 1, y, z), (x - 1, y, z), (x, y, z + 1), (x, y, z - 1)):
                if g.get(c, '').startswith('minecraft:water') and c not in visto: visto.add(c); poca.append(c)
        if not any((x + i, y + j, z + k) in vis for x, y, z in poca for i in (-1, 0, 1) for k in (-1, 0, 1) for j in (0, 1)): preso.append(q)
    linha(not preso, 'quem sobe nadando por qualquer queda sai no caminho do templo', preso or '')

    print('--- acabamento'); s = [(c, solto(g, c)) for c in g if solto(g, c)]; linha(not s, 'nada cai nem se solta', s[:4] or '')
    esc = [c for c in lugares_de_monstro(g, (X, Y, Z)) if lz.get(c, 0) == 0]; linha(not esc, 'nenhum lugar escuro onde caiba um monstro', len(esc) if esc else '')
    ag = [c for c in vazamentos(g)]; q = set(G.quedas); f = [(c, o) for c, o in ag if o not in q]; linha(not f, 'a água só sai pelas %d bocas das quedas' % len(q), f[:4] or '')
    f = []                                                                       # ilhas soltas de blocos: as ilhotas, as nuvens e nada mais
    resto = {c for c, s in g.items() if not s.startswith('minecraft:light[')}; perto = [(i, j, k) for i in (-1, 0, 1) for j in (-1, 0, 1) for k in (-1, 0, 1) if (i, j, k) != (0, 0, 0)]; grupos = []
    while resto:
        s0 = resto.pop(); fila = [s0]
        for x, y, z in fila:
            for i, j, k in perto:
                c = (x + i, y + j, z + k)
                if c in resto: resto.discard(c); fila.append(c)
        grupos.append(fila)
    nv = il = 0
    for q in grupos:
        if all('aercloud' in g[c] for c in q): nv += 1
        elif any(abs(c[0] - v[0]) <= 2 and abs(c[2] - v[2]) <= 2 and abs(c[1] - v[1]) <= 3 for v in G.voa for c in q) or len(q) > 50000: il += 1
        else: f.append((len(q), q[0], g[q[0]]))
    linha(not f, 'nada flutua sem querer (%d ilhas, %d nuvens)' % (il, nv), sorted(f, reverse=True)[:6] or '')
    print('--- %s' % ('TUDO CERTO' if not ruins else '%d PROBLEMA(S): %s' % (len(ruins), '; '.join(ruins)))); sys.exit(bool(ruins))
if __name__ == '__main__': main()
