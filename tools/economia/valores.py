"""Calcula a tabela única de valores. Uso: python -I valores.py <pasta economia/ do servidor de teste>
Entram ancoras.toml, itens.toml e o despejo da sonda (receitas, itens, tags). Saem valores.csv (os escolhidos) e, na pasta do despejo,
valores.txt (tudo o que tem valor, para o simulador de baús). Valor = custo da receita mais barata + trabalho; matéria-prima vem das âncoras."""
import collections, csv, difflib, json, math, pathlib, re, sys, tomllib
AQUI = pathlib.Path(__file__).resolve().parent; D = pathlib.Path(sys.argv[1])
ITENS = {i['id']: i for i in map(json.loads, open(D / 'itens.jsonl'))}; TAGS = json.load(open(D / 'tags.json'))
REC = [json.loads(l) for l in open(D / 'receitas.jsonl')]
ancora = {}
TUDO = tomllib.load(open(AQUI / 'ancoras.toml', 'rb')); ANAO, DADO = TUDO.pop('anao'), set(TUDO.pop('precisa_de_dado')['itens'].split())
for nome, t in TUDO.items(): ancora |= t
LISTA = tomllib.load(open(AQUI / 'itens.toml', 'rb')); grupos, NOVOS = LISTA['g'], LISTA.get('novo', [])

# O que sobra de cada minério repetido, pela mesma regra do Almost Unified do pack
def unificados():
    cfg = {}
    for f in (AQUI.parent.parent / 'config/almostunified/unification').glob('*.json'): cfg = json.load(open(f))
    pri = cfg['mod_priorities']; fica = {}
    for molde in cfg['tags']:
        rx = re.compile('^' + re.escape(molde).replace(r'\{material\}', '([a-z0-9_]+)') + '$')
        for t, its in TAGS.items():
            its = [i for i in its if i not in cfg['ignored_items']]
            if not rx.match(t) or len(its) < 2: continue
            for p in pri:
                bons = [i for i in its if i.split(':')[0] == p]
                if bons: fica.update({i: min(bons, key=len) for i in its if i not in bons}); break
    return fica
UNI = unificados()

NAO = re.compile(r'theurgy:(reform|incub|accum|liquef|ferment|digest|distil|calcin|catal)|planting|nucleosynth|spawner|spawning|bee_|beehive|matter_cannon|salvag|recycl|disassembly|reprocessor|crop$|soil|cloche|animal_|replicat|uncraft|pigment|painting|color_change|client_recipe|frame$|'
                 r'market|matter|mining_lens|laser_drill|occultism:miner|quarry|deep_drill|mineral_mix|unpack|crystallize|spirit_trade|tree_poll|generator|heat|fuel|fluidizer|glyph$|_removal|goo|blockgen|channeling|particle_collision|amadron|item_ban|placement|tap_extract|haunting')
SAIDA = ('result', 'results', 'output', 'outputs', 'item_output', 'item_outputs', 'main_output', 'mainOutput', 'output_item', 'secondaries', 'secondary_output', 'secondaryOutput', 'byproduct', 'byproducts', 'ritual_dummy', 'transitional_item', 'extra', 'slag')
LIXO = ('type', 'category', 'group', 'conditions', 'fluid', 'fluid_input', 'fluid_inputs', 'fluidInput', 'fluid_outputs', 'fluid_output', 'chemical_input', 'pentacle_id', 'ritual_type', 'item_to_use', 'entity_to_summon', 'entity_to_sacrifice', 'neoforge:conditions', 'tool', 'display')
def folha(x):
    """Um ingrediente vira ([alternativas], quantidade) ou None se não der para ler."""
    if isinstance(x, str):
        if x.startswith('#'): return (TAGS.get(x[1:], []), 1)
        return ([x], 1) if x in ITENS else None
    if isinstance(x, list):
        p = [folha(y) for y in x]; alt = [i for q in p if q for i in q[0]]
        return (alt, 1) if alt else None
    if not isinstance(x, dict): return None
    n = x.get('count', x.get('amount', 1)); n = n if isinstance(n, (int, float)) and n > 0 else 1
    if 'components' in x or str(x.get('type', '')).endswith((':component', 'components', ':difference', 'without_component')) and 'items' in x: return ([], n)
    if x.get('consume') is False or x.get('catalyst') is True: return None
    if 'tag' in x and isinstance(x['tag'], str):
        t = TAGS.get(x['tag']); return (t, n) if t is not None else None
    for k in ('item', 'items', 'id'):
        if k in x:
            v = x[k]; v = v if isinstance(v, list) else [v]; alt = []
            for y in v:
                q = folha(y)
                if q: alt += q[0]
            return (alt, n) if alt else None
    for k in ('ingredient', 'basePredicate', 'base', 'stack', 'value'):
        if k in x and isinstance(x[k], (dict, str, list)):
            q = folha(x[k])
            if q: return (q[0], q[1] * n)
    return None
def colhe(x, fora):
    q = folha(x) if not isinstance(x, list) else None
    if q: fora.append(q); return
    if isinstance(x, list):
        for y in x: colhe(y, fora) if not isinstance(y, list) else fora.append(folha(y) or ([], 1))
    elif isinstance(x, dict):
        for k, v in x.items():
            if k not in LIXO and k not in SAIDA and not isinstance(v, (int, float, bool, str)): colhe(v, fora)
def acha_saida(r):
    for k in SAIDA[:9]:
        v = r.get(k)
        if v is None: continue
        v = v if isinstance(v, list) else [v]
        for y in v[:1]:
            if isinstance(y, str): return y, 1, False
            if isinstance(y, dict):
                z = y
                while isinstance(z.get('item'), dict) or isinstance(z.get('stack'), dict): z = z.get('item') if isinstance(z.get('item'), dict) else z['stack']
                i = z.get('id') or z.get('item'); c = z.get('count', y.get('count', y.get('amount', 1)))
                if not isinstance(i, str): return None
                ch = y.get('chance', y.get('probability', 1))
                return (i, c if isinstance(c, (int, float)) else 1, bool(z.get('components'))) if ch == 1 or not isinstance(ch, (int, float)) else None
    return None
def ler(r):
    j = r.get('r')
    if not isinstance(j, dict): return None
    s = acha_saida(j)
    if s is None and r.get('sai'): s = (r['sai'], r['qtd'], False)
    if not s or s[0] not in ITENS or s[2]: return None
    if 'pattern' in j and isinstance(j.get('key'), dict):
        ch = {k: folha(v) for k, v in j['key'].items()}; c = collections.Counter(''.join(''.join(l) for l in j['pattern'])); c.pop(' ', None); ing = []
        for k, n in c.items():
            q = ch.get(k)
            if q is None: return None
            ing.append((q[0], q[1] * n))
    else:
        ing = []
        for k, v in j.items():
            if k in LIXO or k in SAIDA or isinstance(v, (int, float, bool)): continue
            if isinstance(v, str): 
                if v in ITENS and k not in ('id', 'texture', 'model'): ing.append(([v], 1))
                continue
            colhe(v, ing)
        if j.get('type') == 'create:sequenced_assembly':
            meio = (j.get('transitional_item') or {}).get('id'); laco = j.get('loops', 5); ing = [folha(j['ingredient'])] + [(q[0], q[1] * laco) for p in j['sequence'] for i in p['ingredients'][1:] for q in [folha(i)] if q and meio not in q[0]]
    ing = [q for q in ing if q]
    if any(s[0] in q[0] for q in ing): return None  # multiplica o próprio item: não diz quanto ele vale
    q = QUIM.search(json.dumps(j.get('chemical_input', '')))
    extra = next((v for k, v in INFUSAO.items() if q and k in q[1]), 0) * float((j.get('chemical_input') or {}).get('amount', 0)) if q else 0
    if extra: ing.append((['@bronze'], extra))
    return (r['id'], r['tipo'], s[0], s[1], ing, segunda(r, j)) if ing else None
# Infusões do Mekanism, em bronzes por mB (10 mB = 1 pó ou 80 mB = 1 item enriquecido)
QUIM = re.compile(r'"(?:tag|chemical)": "([^"]+)"'); INFUSAO = dict(redstone=.04, carbon=.04, diamond=.25, refined_obsidian=.3, gold=.06, tin=.02)
DESFAZ = re.compile(r'casting|sawing|sawmill|macerat|crush|pulver|grind|milling|melting|recycl|centrifug|cutting$|unpack|purif|inject|dissol|squeez|extract|compress.*tile|conversion|alchemytable|athanor|alkahestry|botany|sag_mill|slicing|thermo|packer|woodcutting|ether|forge_hammer')
BARATO = re.compile(r'water|lava|steam|honey|milk|lubricant|latex|source|creosote|plant|seed|bio|sewage|meat|essence|blood|mana|starlight')
def segunda(r, j):
    """Receita que só vale se não houver outra: a que desmonta, a de molde e a que leva líquido caro (o líquido não entra na conta)."""
    if DESFAZ.search(r['tipo']) or 'alkahest' in r['id'] or 'casting' in r['id']: return True
    e = {k: v for k, v in j.items() if k not in SAIDA}; f = re.findall(r'"(?:fluid|FluidName|fluid_tag|id|tag|fluids)": "([^"]+)"', json.dumps({k: v for k, v in e.items() if 'fluid' in k.lower()}))
    return any(not BARATO.search(x) for x in f)
lidas = [x for x in (ler(r) for r in REC if not NAO.search(r['tipo'])) if x]

def trabalho(t): return 1.05 if t.startswith(('minecraft:', 'farmersdelight', 'pamhc2')) else 1.25 if re.search(r'fusion|ritual|altar|awaken|array|empower|infus|alchemy|cauldron', t) else 1.1
for u, f in UNI.items():
    if u in ancora and f not in ancora: ancora[f] = ancora[u]
valor = {i: float(v) for i, v in ancora.items() if i in ITENS}
for u, f in UNI.items():
    if f in valor: valor[u] = valor[f]
# O mesmo material em outra forma vale a sua parte do lingote (ou da gema), venha de onde vier
do_material = {}
for t in TAGS:
    m = re.match(r'c:(?:ingots|gems)/([a-z_0-9]+)$', t)
    if not m: continue
    v = [valor[i] for i in TAGS[t] if i in valor]
    if not v: continue
    for forma, q in (('ingots', 1), ('gems', 1), ('dusts', 1), ('nuggets', 1 / 9), ('tiny_dusts', 1 / 9), ('storage_blocks', 9), ('plates', 1.1), ('raw_materials', .9), ('gears', 4.4)):
        for i in TAGS.get(f'c:{forma}/{m[1]}', []):
            if i not in valor and i not in do_material and i in ITENS and (forma != 'storage_blocks' or 'raw' not in i): do_material[i] = min(v) * (q if m[1] not in ('quartz', 'amethyst', 'certus_quartz') or forma != 'storage_blocks' else 4)
valor |= do_material
valor['@bronze'] = 1.0
fixo = set(valor); origem = {i: 'ancora' for i in valor}
por_item = collections.defaultdict(list)
for n, x in enumerate(lidas):
    for q in x[4]:
        for i in q[0]: por_item[i].append(n)
def custo(x):
    t = 0
    for alt, n in x[4]:
        v = [valor[i] for i in alt if i in valor]
        if not v: return None
        t += min(v) * n
    return t * trabalho(x[1]) / x[3]
def rodada(parados, com_segunda):
    fila = collections.deque(n for n, x in enumerate(lidas) if com_segunda or not x[5]); dentro = set(fila); novos = 0
    while fila:
        n = fila.popleft(); dentro.discard(n); x = lidas[n]; s = x[2]
        if s in parados: continue
        c = custo(x)
        if c is None or c <= 0 or c >= valor.get(s, math.inf) * (1 - 1e-6): continue
        novos += s not in valor; valor[s] = c; origem[s] = x[0]
        for m in por_item[s]:
            if m not in dentro and (com_segunda or not lidas[m][5]): fila.append(m); dentro.add(m)
    return novos
# Primeiro as receitas de fazer; o que ficou sem valor tenta as outras; o que já tem valor não baixa mais
for _ in range(6):
    if not rodada(set(valor), False) + rodada(set(valor), True): break
valor.pop('@bronze')

# O que o reino trava: a própria trava e o que leva uma dentro
travas = {x[2] for x in (ler(r) for r in REC if r['id'].startswith(('soberania:trava/', 'soberania:componente/', 'soberania:coroa/'))) if x} | {'minecraft:air'}
travas |= {json.dumps(r.get('r', {})) and r.get('sai') for r in REC if r['id'].startswith(('soberania:trava/', 'soberania:componente/')) and r.get('sai')}
sem_trava = {i for i in valor if i in fixo and i not in travas}; mudou = True
while mudou:
    mudou = False
    for x in lidas:
        if x[2] in sem_trava or x[2] in travas: continue
        if all(any(i in sem_trava for i in a) for a, n in x[4] if a != ['@bronze']): sem_trava.add(x[2]); mudou = True

# Recurso sem fim: quem produz
farm = collections.defaultdict(set)
ALVO = lambda j: [i for i in re.findall(r'"([a-z0-9_]+:[a-z0-9_/]+)"', json.dumps(j)) if i in ITENS]
for r in REC:
    j = r.get('r') or {}; t = r['tipo']; s = r.get('sai')
    if t == 'productivebees:centrifuge':
        for o in j.get('outputs', []): 
            for i in ALVO(o): farm[i].add('abelhas')
            for g in re.findall(r'"tag": "([^"]+)"', json.dumps(o)): 
                for i in TAGS.get(g, [])[:1]: farm[i].add('abelhas')
    elif t in ('industrialforegoing:laser_drill_ore',):
        for i in ALVO(j.get('output')) + [i for g in re.findall(r'"tag": "([^"]+)"', json.dumps(j.get('output'))) for i in TAGS.get(g, [])]: farm[i].add('laser')
    elif t == 'occultism:miner': 
        for i in ALVO(j.get('result')): farm[i].add('mineradora')
    elif t == 'modern_industrialization:quarry':
        for i in ALVO(j.get('item_outputs')): farm[i].add('mineradora')
    elif t == 'botanypots:crop' or t.endswith(':cloche'):
        for i in ALVO(j): farm[i].add('plantio')
    elif s and re.match(r'mysticalag(riculture|radditions):.*essence', r['id']) and '_essence' in json.dumps(j) and s.split(':')[0] not in ('mysticalagriculture',):
        farm[s].add('mystical')
        if 'insanium' in json.dumps(j) or s in ('minecraft:nether_star', 'minecraft:dragon_egg'): farm[s].add('mystical agradditions')
for l in map(json.loads, open(D / 'loot.jsonl')):
    if l['tipo'] != 'minecraft:entity' or re.search(r'wither$|dragon|boss|warden|cataclysm|elder|queen|king|lich|naga|hydra|ur_ghast|minoshroom', l['id'].split('/')[-1] + l['id'].split(':')[0]): continue
    for i in ALVO(l.get('t')): farm[i].add('monstros')
minas = set()
for m in re.findall(r'c:ores/([a-z_]+)', ' '.join(TAGS)):
    for t in ('c:raw_materials/', 'c:ingots/', 'c:gems/', 'c:dusts/'): minas |= set(TAGS.get(t + m, []))
for i in minas | {'minecraft:coal', 'minecraft:redstone', 'minecraft:lapis_lazuli', 'minecraft:quartz'}: farm[i].add('mineradora')
# A farm passa do material para o derivado do mesmo material (minério, bruto, lingote, pepita)
for t, its in list(TAGS.items()):
    m = re.match(r'c:(ores|raw_materials|ingots|gems|dusts)/([a-z_]+)$', t)
    if m:
        junto = [i for p in ('ores', 'raw_materials', 'ingots', 'gems', 'dusts') for i in TAGS.get(f'c:{p}/{m[2]}', [])]; f = set().union(*(farm[i] for i in junto if i in farm))
        if f:
            for i in junto: farm[i] |= f
# O que se faz só com coisa sem fim também é sem fim (carne assada, pão, bloco de ferro)
A_VONTADE = {'minecraft:' + i for i in 'cobblestone stone cobbled_deepslate dirt sand red_sand gravel clay_ball netherrack basalt obsidian ice snowball glass oak_log spruce_log birch_log flint bowl bucket water_bucket milk_bucket glass_bottle charcoal andesite'.split()}
vivos = {i for i in farm if farm[i]} | A_VONTADE; mudou = True
while mudou:
    mudou = False
    for x in lidas:
        if x[2] not in vivos and all(any(i in vivos for i in a) for a, n in x[4] if a != ['@bronze']): vivos.add(x[2]); mudou = True
def bonito(v): return round(v, 2 if v < 10 else 1 if v < 100 else 0)
# Teto diário de venda, em bronzes por jogador: quanto mais automático, menor
def compra(v, f): return v * (0.25 if f & {'mystical', 'abelhas', 'laser', 'mineradora'} else 0.4 if f else 0.5)
linhas, falta, semv, trocados, vistos = [], [], [], [], set()
for g in grupos:
    for i in g['itens'].split():
        if i not in ITENS:
            m, n = i.split(':'); perto = difflib.get_close_matches(i, [k for k in ITENS if k.startswith(m + ':')], 4, 0.6); falta.append((i, perto)); continue
        if i in UNI and UNI[i] != i: trocados.append((i, UNI[i])); i = UNI[i]
        if i in vistos: continue
        vistos.add(i); onde = [] if g['onde'] == 'nunca' else g['onde'].split(); v = valor.get(i)
        tem = 'e trava' if i in travas or g['onde'] == 'nunca' else 'contem trava' if i not in sem_trava else ''
        if tem == 'e trava' and i != 'soberania:selo_de_vassalagem': onde = []
        elif tem and i not in fixo: onde = [o for o in onde if o == 'loja']
        if v is None:
            semv.append(i)
            continue
        f = farm.get(i, set()) or ({'feito de infinito'} if i in vivos else set())
        linhas.append(dict(id=i, mod=i.split(':')[0], categoria=g['categoria'], assunto=g['assunto'], camada=g['camada'], valor=bonito(v), loja=bonito(max(v * (1.5 if g['camada'] < 3 else 1.8), ANAO.get(i, 0) * 1.2)) if 'loja' in onde else '',
            compra=bonito(compra(v, f)) if 'compra' in onde else '', teto_dia={1: 60, 2: 150, 3: 400, 4: 1000}[g['camada']] if 'compra' in onde else '',
            infinito='+'.join(sorted(f)) or 'nao', onde='+'.join(onde) or 'nunca', trava=tem or 'nao', origem=origem[i], pilha=ITENS[i]['max'], dado='sim' if i in DADO else 'nao', anao=ANAO.get(i, '')))
for g in NOVOS:
    for i, v in (p.rsplit('=', 1) for p in g['itens'].split()):
        if i in vistos: continue
        v = float(v); linhas.append(dict(id=i, mod=i.split(':')[0], categoria=g['categoria'], assunto=g['assunto'], camada=g['camada'], valor=bonito(v), loja='', compra=bonito(compra(v, {g['infinito']})) if 'compra' in g['onde'] else '',
            teto_dia={1: 60, 2: 150, 3: 400, 4: 1000}[g['camada']] if 'compra' in g['onde'] else '', infinito=g['infinito'], onde=g['onde'], trava='nao', origem='outra frente', pilha=64, dado='nao', anao=''))
# Comprar tudo na loja, fazer uma receita e vender para a capital não pode dar lucro. Receita com ingrediente que a loja não vende
# fica de fora: a distância entre loja e compra (de 3 a 6 vezes) cobre o que as máquinas multiplicam no caminho.
L = {l['id']: l for l in linhas}; preco = {i: float(l['loja']) for i, l in L.items() if l['loja'] != ''} | {i: valor[i] for i in A_VONTADE if i in valor}; custo, de = dict(preco), {}
for x in lidas:
    if x[5]: continue
    c = 0
    for a, n in x[4]:
        v = [preco[i] for i in a if i in preco] if a != ['@bronze'] else [1]
        if not v: c = None; break
        c += min(v) * n
    if c and c / x[3] < custo.get(x[2], 9e9): custo[x[2]] = c / x[3]; de[x[2]] = x[0]
lucro = [(round(l['compra'] / custo[i], 2), de.get(i), i) for i, l in L.items() if l['compra'] != '' and i in custo and l['compra'] > custo[i] * 1.001]
corta = {i: custo[i] * .95 for _, _, i in lucro}
if '--lucro' in sys.argv: print(*sorted(lucro, reverse=True), sep='\n')
for i, teto in corta.items():
    l = L[i]
    if teto >= .4 * l['compra']: l['compra'] = bonito(teto)
    else: l['compra'] = l['teto_dia'] = ''; l['onde'] = '+'.join(o for o in l['onde'].split('+') if o != 'compra')
print('davam lucro da loja para a venda e foram acertados:', len(corta), sorted((i, L[i]['compra']) for i in corta)[:40] if len({type(L[i]['compra']) for i in corta}) < 2 else sorted(corta)[:60])
linhas.sort(key=lambda l: (l['categoria'], l['assunto'], l['camada'], l['valor'], l['id']))
with open(AQUI / 'valores.csv', 'w', newline='', encoding='utf-8') as f:
    w = csv.DictWriter(f, list(linhas[0]), lineterminator='\n'); w.writeheader(); w.writerows(linhas)
enc = json.load(open(D / 'encantamentos.json')); RARO = {'minecraft:mending': 60, 'minecraft:silk_touch': 40, 'minecraft:fortune': 25, 'minecraft:looting': 25}
with open(D / 'valores.txt', 'w') as f:
    for i, v in sorted(valor.items()): f.write(f'{i}\t{v:.4f}\n')
    for i, m in enc.items(): f.write(f'enc:{i}\t{RARO.get(i, 8 if m > 3 else 15)}\n')
    for r, v in dict(common=6, uncommon=20, rare=70, epic=220, mythic=700).items(): f.write(f'raridade:{r}\t{v}\n')
print('escolhidos', len(linhas), '| mods', len({l['mod'] for l in linhas}), '| com valor no registro', len(valor), 'de', len(ITENS), '| receitas lidas', len(lidas), 'de', len(REC))
print('camadas', dict(collections.Counter(l['camada'] for l in linhas)), '| infinitos', sum(l['infinito'] != 'nao' for l in linhas), '| travas', dict(collections.Counter(l['trava'] for l in linhas)))
for t, l in (('NÃO EXISTE', falta), ('TROCADO PELO UNIFICADO', trocados), ('SEM VALOR (falta âncora)', semv)): print(f'\n{t} ({len(l)}):', *([f'{a} → {b}' for a, b in l] if l and isinstance(l[0], tuple) else l), sep='\n  ' if l and isinstance(l[0], tuple) else ' ')
ruins = [i for i in ancora if i not in ITENS]; print('\nâncoras que não existem:', ruins)
if '--raiz' in sys.argv:  # que matéria-prima sem âncora está segurando os itens sem valor
    porsaida = collections.defaultdict(list); [porsaida[x[2]].append(x) for x in lidas]; culpa = collections.Counter(); ex = {}
    def raiz(i, vis):
        if i in vis: return set()
        vis.add(i); rs = porsaida.get(i)
        if not rs: return {i}
        out = set()
        for x in rs[:6]:
            for a, n in x[4]:
                if a and not any(k in valor for k in a): out |= raiz(a[0], vis)
                elif not a: out.add('(componente)')
        return out
    for i in semv:
        for k in raiz(i, set()): culpa[k] += 1; ex.setdefault(k, []).append(i)
    print('\nRAÍZES:', *[f'{k} {n}: {", ".join(ex[k][:3])}' for k, n in culpa.most_common(150)], sep='\n  ')
if '--explica' in sys.argv:  # de onde saiu o valor de um item
    porid = {x[0]: x for x in lidas}
    def explica(i, n=0):
        print('  ' * n + f'{i} = {valor.get(i, 0):.3f} ({origem.get(i)})')
        x = porid.get(origem.get(i))
        if x and n < 7:
            for a, q in x[4]:
                v = [k for k in a if k in valor]
                if v: m = min(v, key=lambda k: valor[k]); print('  ' * n + f' {q}x', end=''); explica(m, n + 1)
    for i in sys.argv[sys.argv.index('--explica') + 1].split(','): explica(i)
