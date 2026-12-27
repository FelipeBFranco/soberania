"""Confere um capital.schem sem abrir o jogo. Sai com código 1 se algo reprovar.
Uso: python3 -I conferir_capital.py capital.schem --registro registro_dump.json --mods pasta_dos_mods [--cliente 1.21.1.jar]"""
import collections, glob, json, os, sys, zipfile
AQUI = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, AQUI); sys.dont_write_bytecode = True
from comum import *
import letreiros

G, L, LZ, C, CZ = 6, 257, 337, 128, 208      # chão, largura, comprimento e a praça (x, z)
GUARDA, GUARDAS = 'guarda_imperial', range(16, 29)
NPCS = ['rei', 'capitao', 'guilda', 'cambista', 'ferreiro', 'padeiro', 'alquimista', 'mercador_de_mapas', 'sacerdote', 'taverneiro', 'engenheiro', 'mago_da_corte',
        'feira_construcao', 'feira_sementes', 'feira_pecas', 'feira_mana', 'feira_mantimentos', 'compra_colheitas', 'compra_minerios', 'compra_madeira_pedra', 'compra_espolios', 'compra_curiosidades',
        'feira_flores', 'feira_criacao', 'feira_armazem', 'feira_reliquias']
MARCA = 'soberania:marcador'; LUZ = 'minecraft:light[level=14,waterlogged=false]'
PROIBIDO = ('structurize:', 'minecolonies:', 'domum_ornamentum:', 'byzantine', 'stylecolonies', 'tensura', 'mekanism:', 'botania:', 'minecraft:tnt', 'spawner', 'command_block', 'structure_block', 'structure_void', 'jigsaw', 'barrier', 'portal', 'lava', 'minecraft:fire', 'bedrock',
            'beacon', 'vault', 'dragon_egg', 'gold_block', 'diamond_block', 'emerald_block', 'netherite', 'minecraft:iron_block', 'lapis_block', 'brass_block', 'steel_block', 'storage_', '_ore', 'ancient_debris', 'chest', 'barrel', 'shulker', 'furnace', 'smoker', 'hopper', 'dispenser', 'dropper',
            'crafter', 'lectern', 'enchanting', 'brewing', 'anvil', 'crafting_table', 'smithing', 'stonecutter', 'grindstone', 'generator', 'steam_engine', 'motor', 'capacitor', 'mechanical_', 'gearbox', 'tank', 'source_jar', 'relay', 'bell', 'jukebox', 'observer', 'piston', 'redstone_block', 'sculk')
# famílias de blocos de mod usadas na cidade; nenhuma cria block entity (conferido nas classes dos jars)
MOD_OK = {'create': ('_stairs', '_slab', '_bricks', 'cut_', 'pillar', 'framed_glass', 'window_pane', 'casing', '_bars', 'brass_ladder', 'metal_girder', 'seat', 'industrial_iron_block', 'shingles', '_tiles'),
          'immersiveengineering': ('sheetmetal_', 'concrete', 'clinker_brick', 'steel_scaffolding_standard', 'treated_wood_packaged', 'light_engineering', 'rs_engineering'),
          'ars_nouveau': ('sourcestone', 'archwood_planks', 'archwood_leaves', 'archwood_log', 'archwood_stairs', 'archwood_door', 'archwood_slab'), 'astralsorcery': ('marble_',), 'forbidden_arcanus': ('deorum_glass_pane', 'deorum_door'),
          'factory_blocks': ('exhaust', 'metalbox', 'small_pipes', 'factory', 'grate', 'circuit'), 'ars_additions': ('sourcestone_wall',)}
# propriedades que o blockstate do jar não cita, mas o bloco tem (padrão do jogo para a família; as do Create vistas nas classes)
NAO_CITA = {'waterlogged': ('_stairs', '_slab', '_wall', '_fence', '_pane', '_bars', '_leaves', '_trapdoor', '_candle', '_seat', 'metal_girder', 'amethyst_cluster', 'campfire', 'chain', 'lantern', 'copper_grate', ':light', 'lightning_rod', ':rail'), 'facing': ('_bed', '_wall_banner'), 'occupied': ('_bed',), 'part': ('_bed',),
            'powered': ('_door', '_trapdoor'), 'axis': ('metal_girder',), 'power': (':target',), 'signal_fire': ('campfire',), 'distance': ('_leaves',), 'persistent': ('_leaves',), 'level': (':water',)}
SEM_ITEM = {'minecraft:air', 'minecraft:water', 'minecraft:light', 'minecraft:water_cauldron'}
TEM_BE = ('banner', '_bed', 'sign', 'campfire', 'skull', 'beehive', 'comparator', 'decorated_pot', 'chiseled_bookshelf', 'conduit', 'daylight')
def blockstates(nomes, mods, cli):
    """Propriedades e valores citados no blockstate de cada bloco, lidos dentro dos jars."""
    porns = collections.defaultdict(set); achados = {}
    for n in nomes: a, b = n.split(':'); porns[a].add(b)
    def anda(w, cond):
        if isinstance(w, list): [anda(t, cond) for t in w]
        elif isinstance(w, dict):
            for a, t in w.items():
                if a in ('OR', 'AND'): anda(t, cond)
                else: cond.extend([a, u] for u in str(t).lower().split('|'))
    for j in [cli] + sorted(glob.glob(os.path.join(glob.escape(mods), '*.jar'))):
        with zipfile.ZipFile(j) as zp:
            tem = set(zp.namelist())
            for a, bs in porns.items():
                for b in bs:
                    k = 'assets/%s/blockstates/%s.json' % (a, b)
                    if k not in tem or a + ':' + b in achados: continue
                    q = json.loads(zp.read(k)); cond = []; v = collections.defaultdict(set)
                    for t in q.get('variants', {}): cond += [u.split('=') for u in t.split(',') if '=' in u]
                    for t in q.get('multipart', []): anda(t.get('when', {}), cond)
                    for p, t in cond: v[p].add(t)
                    achados[a + ':' + b] = v
    return achados
# portas e alçapões que o jogador abre com a mão (o BlockSetType deles deixa). Ferro, ouro e deorum só abrem com redstone; porta do Create tem block entity.
COM_A_MAO = tuple('minecraft:' + n for n in ('oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'bamboo', 'crimson', 'warped', 'copper', 'exposed_copper', 'weathered_copper', 'oxidized_copper',
                  'waxed_copper', 'waxed_exposed_copper', 'waxed_weathered_copper', 'waxed_oxidized_copper')) + ('ars_nouveau:archwood',)
DIREITA = {'north': (1, 0), 'east': (0, 1), 'south': (-1, 0), 'west': (0, -1)}   # à direita de quem entra, olhando para onde a porta olha
FRENTE = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
def portas_erradas(grade, v):
    """[(posição, motivo)] de toda porta, portão ou alçapão que não funcionaria no jogo. v: casas alcançadas a pé."""
    r = []; ler = lambda x, y, z: partir(grade[x, y, z]) if (x, y, z) in grade else (None, {})
    for (x, y, z), s in sorted(grade.items()):
        n, p = partir(s)
        if n.endswith(('_door', '_trapdoor')) and n.rsplit('_', 1)[0] not in COM_A_MAO: r.append(((x, y, z), 'não abre com a mão: ' + n)); continue
        if n.endswith(('_door', '_trapdoor', '_fence_gate')) and p.get('powered') == 'true': r.append(((x, y, z), 'nasce energizada')); continue
        if not n.endswith('_door') or p['half'] != 'lower': continue
        m, q = ler(x, y + 1, z)
        if m != n or q != {**p, 'half': 'upper'}: r.append(((x, y, z), 'as metades não combinam')); continue
        if p['open'] != 'false': r.append(((x, y, z), 'nasce aberta'))
        a, b = DIREITA[p['facing']]; viz = {}
        for lado, k in (('esquerda', -1), ('direita', 1)):
            m, q = ler(x + a * k, y, z + b * k)
            if m and m.endswith('_door'): viz[lado] = (m, q)
        if len(viz) == 2: r.append(((x, y, z), 'três portas em fila'))
        for lado, (m, q) in viz.items():
            meu, dele = ('left', 'right') if lado == 'direita' else ('right', 'left')
            if m != n or q['facing'] != p['facing'] or q['half'] != p['half']: r.append(((x, y, z), 'par desigual'))
            elif p['hinge'] != meu or q['hinge'] != dele: r.append(((x, y, z), 'dobradiça no meio do par'))
        a, b = FRENTE[p['facing']]
        for lado, k in (('dentro', 1), ('fora', -1)):
            c = (x + a * k, z + b * k)
            if not any((c[0], h, c[1]) in v and apoio(grade.get((c[0], y + 1, c[1]))) is None for h in (y, y - 1)): r.append(((x, y, z), 'passagem tapada do lado de ' + lado))
    return r
def main():
    arg = sys.argv[1:]; op = {arg[i][2:]: arg[i + 1] for i in range(len(arg) - 1) if arg[i].startswith('--')}
    arq = arg[0]; cli = op.get('cliente', os.path.expanduser('~/Documents/curseforge/minecraft/Install/versions/1.21.1/1.21.1.jar'))
    falhas = []
    def linha(ok, txt, extra=''):
        print(('ok     ' if ok else 'FALHOU ') + txt + (' ' + str(extra) if extra != '' else ''))
        if not ok: falhas.append(txt)
    d, X, Y, Z, bl = ler_schem(arq); tam = os.path.getsize(arq)
    linha((X, Z) == (L, LZ) and len(bl) == X * Y * Z, 'tamanho %dx%dx%d, %d células' % (X, Y, Z, len(bl))); linha(Y <= 160, 'altura %d: a rua pode ficar até y %d sem o castelo passar do teto do mundo (o CapitalSite recusa terreno mais alto)' % (Y, 319 - Y + G))
    linha(d['Version'] == 2 and d['DataVersion'] == 3955, 'Sponge v2, DataVersion 3955'); linha(tam < 1e6, 'arquivo de %d KB (limite 1 MB)' % (tam // 1024))
    grade = {(i % X, i // (X * Z), i // X % Z): s for i, s in enumerate(bl) if s != 'minecraft:air'}
    cont = collections.Counter(bl); est = lambda x, y, z: grade.get((x, y, z)); dentro = lambda x, z: 0 <= x < X and 0 <= z < Z
    # blocos e estados
    itens = set(json.load(open(op['registro']))['item']); nomes = {partir(s)[0] for s in cont}; props = blockstates(nomes - {MARCA}, op['mods'], cli)
    ruins = sorted(n for n in nomes if n != MARCA and (n not in props or n not in itens and n not in SEM_ITEM and ':potted_' not in n and not n.endswith('_wall_banner'))); linha(not ruins, 'os %d blocos existem no registro do pack e têm blockstate nos jars (menos o marcador, que é do nosso mod)' % len(nomes), ruins[:9] if ruins else '')
    erros = [s for s in cont for n, p in [partir(s)] if n in props and any(a in props[n] and t not in props[n][a] and t not in ('false', 'none') and a not in ('level', 'age') for a, t in p.items())]; linha(not erros, 'todo valor de propriedade existe no blockstate', erros[:5] if erros else '')
    sobra = sorted({(n, a) for s in cont for n, p in [partir(s)] if n in props for a in p if a not in props[n] and not n.endswith(NAO_CITA.get(a, ('?',)))}); linha(not sobra, 'nenhuma propriedade que o bloco não tenha (viraria ar no jogo)', sobra[:6] if sobra else '')
    fol = [s for s in cont if 'leaves' in s and 'persistent=true' not in s]; linha(not fol, 'folhas não caem', fol if fol else '')
    incompl = [s for s in cont for n, p in [partir(s)] if n in props and set(props[n]) - set(p)]; linha(not incompl, 'nenhum estado com propriedade faltando', incompl[:8] if incompl else '')
    pro = sorted(n for n in nomes if any(k in n for k in PROIBIDO)); linha(not pro, 'nenhum bloco proibido (máquina, inventário, minério, metal nobre, colônia, gerador, spawner)', pro if pro else '')
    est_ = sorted(n for n in nomes for a, b in [n.split(':')] if a not in ('minecraft', 'soberania') and not any(k in b for k in MOD_OK.get(a, ()))); linha(not est_, 'blocos de mod só das famílias decorativas conferidas', est_ if est_ else '')
    # block entities
    bes = d['BlockEntities']; pos = {tuple(t['Pos']): t for t in bes}; linha(len(pos) == len(bes) and all(grade.get(c) == MARCA for c in pos), 'block entities do arquivo: só os %d marcadores' % len(bes))
    impl = collections.Counter(partir(s)[0].split(':')[1] for s in grade.values() if s.startswith('minecraft:') and any(k in partir(s)[0] for k in TEM_BE) and 'potted' not in s); total = sum(impl.values()) + len(pos)
    linha(total < 400, 'block entities no mundo: %d' % total, dict(impl))
    # marcadores e caminhos
    postos = {c: t for c, t in pos.items() if t['npc'] == GUARDA}
    mk = {t['npc']: c for c, t in pos.items() if t['Id'] == MARCA and c not in postos}; linha(sorted(mk) == sorted(NPCS + ['capital']) and cont[MARCA] == len(NPCS) + 1 + len(postos), '%d moradores + praça: %d marcadores, sem contar a guarda' % (len(NPCS), len(mk)))
    ceu = [y for y in range(G + 1, Y) if any(est(C + a, y, CZ + b) not in (None, MARCA) for a in (-1, 0, 1) for b in (-1, 0, 1))]; linha(not ceu, 'céu aberto sobre a chegada (quem renasce cai no bloco mais alto da coluna)', ceu[:3] if ceu else '')
    linha(mk.get('capital') == (C, G + 1, CZ), 'marcador da praça no centro da planta', mk.get('capital'))
    v = caminhar(est, [(C, G + 1, CZ)], dentro)
    for n in NPCS:
        c = mk.get(n)
        if not c: linha(False, 'morador ' + n + ' ausente'); continue
        x, y, z = c; linha(apoio(est(x, y - 1, z)) == 1.0 and est(x, y + 1, z) in (None, LUZ) and c in v, 'morador %-17s %s, relativo ao centro (%+d, %+d, %+d), %s passos da praça' % (n, c, x - C, y - G - 1, z - CZ, v[c][0] if c in v else 'SEM CAMINHO'))
    maus = [c for c in postos if not (apoio(est(c[0], c[1] - 1, c[2])) == 1.0 and est(c[0], c[1] + 1, c[2]) in (None, LUZ) and c in v)]
    linha(len(postos) in GUARDAS and not maus, 'guarda: %d postos, todos em chão firme e com caminho a pé' % len(postos), maus if maus else '')
    def livre(c, yaw):                                   # o guarda não olha para uma parede
        a, b = {0: (0, 1), 90: (-1, 0), 180: (0, -1), 270: (1, 0)}[yaw]; return all(apoio(est(c[0] + a * k, c[1] + 1, c[2] + b * k)) is None for k in (1, 2, 3))
    cegos = [c for c, t in postos.items() if t.get('yaw') not in (0, 90, 180, 270) or not livre(c, t['yaw'])]; linha(not cegos, 'guarda: todos têm direção e três blocos livres à frente', cegos if cegos else '')
    meio = [(C, LZ - 5), (C, 4), (L - 5, CZ), (4, CZ)]; sem = [p for p in meio if sum(abs(c[0] - p[0]) <= 3 and abs(c[2] - p[1]) <= 3 for c in postos) != 2]  # à vista de quem passa, não nas casas ao lado
    linha(not sem, 'guarda: dois dentro da passagem de cada um dos quatro portões', sem if sem else '')
    salas = {'sala do trono': (112, 144, 44, 98), 'nave oeste': (100, 109, 44, 98), 'nave leste': (147, 156, 44, 98), 'ala das máquinas': (48, 95, 42, 72), 'ala do cristal': (161, 208, 42, 72), 'pátio de honra': (88, 168, 108, 126)}
    for n, (x0, x1, z0, z1) in salas.items(): q = sum((x, 17, z) in v for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)); linha(q > (x1 - x0 + 1) * (z1 - z0 + 1) * .4, '%s: %d casas de chão alcançadas a pé' % (n, q))
    vao, vaz_ = range(C - 3, C + 4), range(CZ - 3, CZ + 4); por = {'norte': [(x, G + 1, 0) for x in vao], 'sul': [(x, G + 1, Z - 1) for x in vao], 'oeste': [(0, G + 1, z) for z in vaz_], 'leste': [(X - 1, G + 1, z) for z in vaz_]}
    for n, cs in por.items(): q = [v[c][0] for c in cs if c in v]; linha(len(q) == 7, 'portão %s: sai da cidade a pé, vão de %d' % (n, len(q)), '%d passos' % min(q) if q else '')
    muro = caminhar(lambda x, y, z: 'minecraft:stone' if any(z == c[2] and x == c[0] for cs in por.values() for c in cs) and y <= G + 9 else est(x, y, z), [(C, G + 1, CZ)], dentro)   # tampa os vãos e tenta sair
    fora = sorted({(c[0], c[2]) for c in muro if c[0] in (0, X - 1) or c[2] in (0, Z - 1)}); linha(not fora, 'muralha contínua: com os portões tampados ninguém sai a pé', fora[:4] if fora else '')
    portas = [c for c, s in grade.items() if '_door[' in s and 'half=lower' in s]; semp = [c for c in portas if c not in v]; linha(not semp, '%d portas, todas com acesso a pé' % len(portas), semp if semp else '')
    ruim = portas_erradas(grade, v); linha(not ruim, 'portas: abrem com a mão, pares com as dobradiças nas pontas, metades iguais, passagem livre dos dois lados', ruim[:8] if ruim else '')
    mal = letreiros.errados(grade); linha(not mal, '%d letreiros: com texto nas duas línguas, no ar e à vista de quem chega' % len(letreiros.LETREIROS), mal[:8] if mal else '')
    camas = [c for c, s in grade.items() if '_bed[' in s and 'part=foot' in s]; semc = [c for c in camas if not any((c[0] + a, c[1] + e, c[2] + b) in v for a in (-1, 0, 1) for b in (-1, 0, 1) for e in (0, 1))]; linha(not semc, '%d camas, todas alcançáveis (os andares de cima têm escada que funciona)' % len(camas), semc if semc else '')
    # física
    sol = [(c, r) for c in grade for r in [solto(grade, c)] if r]; linha(not sol, 'nenhum bloco solto (flor, porta, cama, lanterna, trilho, tapete)', sol[:5] if sol else '')
    fl = {tuple(map(int, t.split())) for t in open(os.path.join(AQUI, 'flutuantes.txt'), encoding='utf-8') if t.strip() and t[0] != '#'}; il, nf = ilhas(grade, fl); linha(not il, 'nada flutuando sem querer (%d blocos de cristal flutuam de propósito)' % nf, (len(il), [(c, grade[c]) for c in il[:6]]) if il else '')
    vaz = list(vazamentos(grade)); linha(not vaz, 'nenhuma água escorrendo; sem lava', [(a, b, est(*b)) for a, b in vaz[:4]] if vaz else '')
    # luz
    luz = calcular_luz(grade, (X, Y, Z)); lug = list(lugares_de_monstro(grade, (X, Y, Z))); esc_ = [c for c in lug if luz.get(c, 0) == 0]
    linha(not esc_, 'luz de bloco > 0 em %d lugares onde caberia um monstro' % len(lug), (len(esc_), esc_[:5]) if esc_ else ''); inv = sum(n for s, n in cont.items() if s.startswith('minecraft:light[')); print('       menor luz nesses lugares: %d; luzes invisíveis (minecraft:light): %d' % (min(luz.get(c, 0) for c in lug), inv))
    furo = [(x, z) for x in range(X) for z in range(Z) if (x, 0, z) not in grade]; linha(not furo, 'fundação fechada por baixo', furo[:4] if furo else '')
    print('       blocos %d (%d do chão da rua para cima), paleta %d estados' % (len(grade), sum(c[1] > G for c in grade), len(cont))); print('       mais usados:', ', '.join('%s %d' % (n.split(':')[1], q) for n, q in collections.Counter(partir(s)[0] for c, s in grade.items() if c[1] >= G).most_common(14)))
    print('REPROVADO: %d' % len(falhas) if falhas else 'APROVADO'); return 1 if falhas else 0
if __name__ == '__main__': sys.exit(main())
