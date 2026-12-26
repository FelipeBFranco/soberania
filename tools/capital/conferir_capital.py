"""Confere um capital.schem sem abrir o jogo. Sai com código 1 se algo reprovar.
Uso: python3 -I conferir_capital.py capital.schem [--registro registro_dump.json] [--mods pasta_dos_mods] [--cliente 1.21.1.jar]"""
import collections, glob, json, os, sys, zipfile
AQUI = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, AQUI); sys.dont_write_bytecode = True
from comum import *

G, L = 6, 160
NPCS = ['rei', 'capitao', 'guilda', 'cambista', 'ferreiro', 'padeiro', 'alquimista', 'mercador_de_mapas', 'sacerdote', 'taverneiro', 'engenheiro', 'mago_da_corte']
MARCA = 'soberania:marcador'
PROIBIDO = ('structurize:', 'minecolonies:', 'byzantine', 'stylecolonies', 'tensura', 'minecraft:tnt', 'minecraft:spawner', 'minecraft:trial_spawner', 'command_block', 'structure_block', 'structure_void', 'jigsaw',
            'barrier', 'portal', 'minecraft:lava', 'minecraft:fire', 'minecraft:bedrock', 'beacon', 'gold_block', 'diamond_block', 'emerald_block', 'netherite_block', 'iron_block', 'lapis_block', 'minecraft:vault', 'dragon_egg')
SEM_ITEM = {'minecraft:air', 'minecraft:water', 'minecraft:wall_torch', 'minecraft:redstone_wall_torch', 'minecraft:soul_wall_torch'}
TEM_BE = ('chest', 'barrel', 'banner', '_bed', 'sign', 'furnace', 'smoker', 'campfire', 'bell', 'lectern', 'brewing_stand', 'hopper', 'skull', 'jukebox', 'enchanting_table', 'beehive', 'dispenser', 'dropper', 'comparator', 'shulker_box', 'decorated_pot', 'chiseled_bookshelf', 'crafter')
def main():
    arg = sys.argv[1:]; op = {arg[i][2:]: arg[i + 1] for i in range(len(arg) - 1) if arg[i].startswith('--')}
    arq = arg[0]; base = os.path.join(AQUI, '..', 'teste')
    reg = op.get('registro', os.path.join(base, 'consulta/registro_dump.json')); mods = op.get('mods', os.path.join(base, 'servidor/mods'))
    cli = op.get('cliente', os.path.expanduser('~/Documents/curseforge/minecraft/Install/versions/1.21.1/1.21.1.jar'))
    falhas = []
    def linha(ok, txt, extra=''):
        print(('ok     ' if ok else 'FALHOU ') + txt + (' ' + str(extra) if extra != '' else ''))
        if not ok: falhas.append(txt)
    d, X, Y, Z, bl = ler_schem(arq); tam = os.path.getsize(arq)
    linha((X, Z) == (L, L) and len(bl) == X * Y * Z, 'tamanho %dx%dx%d, %d células' % (X, Y, Z, len(bl)))
    linha(d['Version'] == 2 and d['DataVersion'] == 3955, 'Sponge v2, DataVersion 3955'); linha(tam < 3e6, 'arquivo de %d KB (limite 3 MB)' % (tam // 1024))
    grade = {}; i = 0
    for y in range(Y):
        for z in range(Z):
            for x in range(X):
                if bl[i] != 'minecraft:air': grade[x, y, z] = bl[i]
                i += 1
    cont = collections.Counter(bl); est = lambda x, y, z: grade.get((x, y, z)); dentro = lambda x, z: 0 <= x < X and 0 <= z < Z
    # ids e propriedades
    itens = set(json.load(open(reg))['item']); nomes = {partir(s)[0] for s in cont}
    jars = {'minecraft': [cli]}; props = {}
    for n in nomes:
        m, b = n.split(':')
        if m == 'soberania': continue
        if m not in jars: jars[m] = [j for j in glob.glob(os.path.join(glob.escape(mods), '*.jar')) if m.split('_')[0] in os.path.basename(j)]
        for j in jars[m]:
            if not os.path.exists(j): continue
            zp = zipfile.ZipFile(j); k = 'assets/%s/blockstates/%s.json' % (m, b)
            if k in zp.namelist():
                q = json.loads(zp.read(k)); v = collections.defaultdict(set); cond = []
                for a in q.get('variants', {}): cond += [t.split('=') for t in a.split(',') if '=' in t]
                def anda(w):
                    if isinstance(w, list): [anda(t) for t in w]
                    elif isinstance(w, dict):
                        for a, t in w.items():
                            if a in ('OR', 'AND'): anda(t)
                            else: cond.extend([a, u] for u in str(t).lower().split('|'))
                for t in q.get('multipart', []): anda(t.get('when', {}))
                for a, t in cond: v[a].add(t)
                props[n] = v; break
    erros = [s for s in cont for n, p in [partir(s)] if n in props and any(a in props[n] and t not in props[n][a] and not (t in ('false', 'none') or a in ('level', 'age')) for a, t in p.items())]
    falt = sorted(n for n in nomes if n not in props and n not in ('soberania:marcador',))
    ruins = sorted(n for n in nomes if n not in itens and n not in props and n not in SEM_ITEM and n != MARCA); linha(not ruins, 'todos os %d blocos existem no registro do pack ou nos jars (menos o marcador, que vem do nosso mod)' % len(nomes), ruins[:8] if ruins else '')
    linha(not erros, 'valores das propriedades batem com os blockstates (%d de %d blocos conferidos)' % (len(props), len(nomes)), erros[:5] if erros else '')
    if falt: print('       sem blockstate para conferir:', falt[:12])
    # giro: propriedades que faltam
    incompl = [s for s in cont for n, p in [partir(s)] if n in props and set(props[n]) - set(p)]
    linha(not incompl, 'nenhum estado com propriedade faltando', incompl[:5] if incompl else '')
    pro = sorted(n for n in nomes if any(k in n for k in PROIBIDO)); linha(not pro, 'nenhum bloco proibido ou de lógica de colônia', pro if pro else '')
    # block entities
    bes = d['BlockEntities']; pos = {tuple(t['Pos']): t for t in bes}; linha(len(pos) == len(bes), 'nenhuma posição de block entity repetida')
    domum = {c for c, s in grade.items() if s.startswith('domum_ornamentum:') and partir(s)[0].split(':')[1] in ('plain', 'framed', 'side_framed', 'side_framed_horizontal', 'double_crossed', 'one_crossed_lr', 'one_crossed_rl', 'horizontal_plain', 'up_gated', 'down_gated', 'squarepillar', 'blockypillar', 'shingle', 'shingle_slab', 'panel')}
    semtex = [c for c in domum if 'textureData' not in pos.get(c, {})]; linha(not semtex, '%d blocos do Domum Ornamentum com textura' % len(domum), semtex[:3] if semtex else '')
    tx = sorted({b for t in bes for b in t.get('textureData', {}).values() if b not in itens}); linha(not tx, 'texturas do Domum Ornamentum existem no registro', tx if tx else '')
    orf = [c for c, t in pos.items() if c not in grade or t['Id'].startswith('domum') != grade[c].startswith('domum')]; linha(not orf, 'todo block entity está sobre o bloco certo', orf[:3] if orf else '')
    impl = [c for c, s in grade.items() if s.startswith('minecraft:') and any(k in partir(s)[0] for k in TEM_BE) and 'potted' not in s and not partir(s)[0].endswith('barrel_deco')]
    total = len(set(impl) | set(pos)); linha(total < 3000, 'block entities no mundo: %d (%d com dados no arquivo; %d criados pelo próprio bloco, como baú e cama)' % (total, len(bes), len(set(impl) - set(pos))))
    # marcadores
    m = {t['npc']: c for c, t in pos.items() if t['Id'] == MARCA}; linha(sorted(m) == sorted(NPCS + ['capital']) and cont[MARCA] == len(NPCS) + 1, '%d NPCs + capital: %d marcadores' % (len(NPCS), len(m)))
    linha(m.get('capital') == (80, G + 1, 80), 'marcador da capital no centro da praça', m.get('capital'))
    v = caminhar(est, [(80, G + 1, 80)], dentro)
    for n in NPCS:
        c = m.get(n)
        if not c: linha(False, 'npc ' + n + ' ausente'); continue
        x, y, z = c; cheio = apoio(est(x, y - 1, z)) == 1.0; ar = est(x, y + 1, z) in (None, 'minecraft:light[level=14,waterlogged=false]')
        linha(cheio and ar and c in v, 'npc %-17s %s, relativo ao centro (%+d, %+d, %+d), %s passos da praça' % (n, c, x - 80, y - G - 1, z - 80, v[c][0] if c in v else 'SEM CAMINHO'))
    por = {'norte': [(x, G + 1, 0) for x in range(77, 83)], 'sul': [(x, G + 1, Z - 1) for x in range(77, 83)], 'oeste': [(0, G + 1, z) for z in range(77, 83)], 'leste': [(X - 1, G + 1, z) for z in range(77, 83)]}
    for n, cs in por.items():
        q = [v[c][0] for c in cs if c in v]; linha(len(q) == 6, 'portão %s: sai da cidade a pé, vão de %d' % (n, len(q)), '%d passos' % min(q) if q else '')
    borda = {(x, z) for x in range(X) for z in (0, Z - 1)} | {(x, z) for z in range(Z) for x in (0, X - 1)}
    fora = sorted({(c[0], c[2]) for c in v if (c[0], c[2]) in borda and c[1] <= G + 3} - {(c[0], c[2]) for cs in por.values() for c in cs}); linha(not fora, 'muralha contínua: ninguém sai a pé fora dos portões', fora[:4] if fora else '')
    portas = [c for c, s in grade.items() if '_door[' in s and 'half=lower' in s]; semp = [c for c in portas if c not in v]; linha(not semp, '%d portas, todas com acesso a pé' % len(portas), semp if semp else '')
    # física
    sol = [(c, r) for c in grade for r in [solto(grade, c)] if r]; linha(not sol, 'nenhum bloco solto (tocha, flor, porta, cama, areia)', sol[:5] if sol else '')
    vaz = list(vazamentos(grade)); linha(not vaz, 'nenhuma água escorrendo', vaz[:3] if vaz else '')
    # luz
    luz = calcular_luz(grade, (X, Y, Z)); lug = list(lugares_de_monstro(grade, (X, Y, Z))); esc = [c for c in lug if luz.get(c, 0) == 0]
    linha(not esc, 'luz de bloco > 0 em %d lugares onde caberia um monstro' % len(lug), esc[:5] if esc else ''); print('       menor luz nesses lugares: %d; luzes invisíveis (minecraft:light): %d' % (min(luz.get(c, 0) for c in lug), sum(n for s, n in cont.items() if s.startswith('minecraft:light['))))
    furo = [(x, z) for x in range(X) for z in range(Z) if (x, 0, z) not in grade or (x, 1, z) not in grade and not any((x, y, z) in grade for y in (2, 3))]; linha(not furo, 'fundação fechada por baixo', furo[:4] if furo else '')
    print('       blocos %d, paleta %d' % (len(grade), len(cont))); print('       mais usados:', ', '.join('%s %d' % (n.split(':')[1], q) for n, q in collections.Counter(partir(s)[0] for s in grade.values()).most_common(12)))
    print('REPROVADO: %d' % len(falhas) if falhas else 'APROVADO'); return 1 if falhas else 0
if __name__ == '__main__': sys.exit(main())
