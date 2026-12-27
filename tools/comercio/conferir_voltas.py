"""Procura voltas com lucro: comprar na capital, transformar (quantas receitas forem) e vender por mais, à capital, aos anões, aos aldeões ou à guilda.
Uso: python3 -I tools/comercio/conferir_voltas.py receitas_dump.json [passos=4] [mostrar=40] [--tetos] [--ver item,item]
O despejo vem de sonda_receitas.js, num servidor de teste. Com --tetos, grava em tetos.json até quanto a capital pode pagar pelo que daria lucro;
montar_lojas.py respeita, e se roda os dois até não sobrar nenhuma.
Num pack técnico, com máquinas e passos bastantes, quase tudo sai de madeira e pedra: isso é produção, e quem segura é a cota por dia e a bolsa.
Aqui se procura a volta curta, de até tantas receitas em seguida, a partir do que se compra pronto.
O custo é otimista de propósito: água, lava, mel, energia e combustível de graça, sorte sempre na média. Se nem assim há lucro, não há volta.
Receita que leva outro líquido (metal derretido, sopro de dragão) fica de fora: o preço do líquido não dá para ler. Sai com erro se a capital pagar por uma volta."""
import collections, json, math, pathlib, re, sys
AQUI = pathlib.Path(__file__).resolve().parent; DADOS = AQUI.parent.parent / 'config/openloader/packs/soberania-data/data/soberania'
D = json.load(open(sys.argv[1], encoding='utf-8')); TAGS, EXISTE = D['tags'], set(D['pilha']); fora = json.load(open(AQUI / 'compradores_de_fora.json', encoding='utf-8'))
# De graça para quem joga: entra a custo zero e não conta como compra
LIVRE = {'minecraft:water_bucket', 'minecraft:lava_bucket'}
# Receita que só leva isto (pedregulho que vira pepita de ouro, cascalho lavado) é produção sem fim, com loja ou sem loja: fica de fora
BASE = LIVRE | {'minecraft:' + i for i in 'cobblestone cobbled_deepslate stone deepslate dirt coarse_dirt grass_block sand red_sand gravel netherrack ice snowball snow_block clay clay_ball soul_sand soul_soil granite diorite andesite tuff calcite blackstone basalt smooth_basalt magma_block end_stone moss_block mud sandstone red_sandstone glass stick bamboo kelp'.split()}
FARTO = re.compile(r'minecraft:(\w+_(planks|log|stem|leaves|sapling)|barrel|chest|ladder)')     # madeira: idem
SAI = re.compile(r'^(result|results|output|outputs|item_?outputs?|main_?output|output_?items?|byproducts?|by_products?|secondary_?outputs?|secondaries|products?|drops?|extra|slag|rolled_?results?|left_?over|bonus|optional_?result|chance_?output|result_?item|resultitems?|gas_?result)$', re.I)
FORA = {'type', 'category', 'group', 'conditions', 'neoforge:conditions', 'fabric:load_conditions', 'id_recipe', 'transitional_item', 'transitionalItem', 'ritual_dummy', 'display', 'icon', 'research', 'advancement'}
OU = {'ingredient', 'base', 'addition', 'template', 'items', 'values', 'children', 'item'}; TEXTO = OU | {'input', 'item_input', 'main_input', 'mainInput', 'reagent', 'catalyst'}
# Plantar, criar e minerar é produzir, não transformar. O combinador do Mekanism refaz o minério com 5 pós, e há moedores que tiram mais de 5 dele:
# isso já multiplica diamante sozinho, com loja ou sem loja, e o que segura é a cota por dia.
PRODUZ = re.compile(r'plant|crop|cloche|soil|insolat|tree_|miner|mining_lens|quarry|laser_drill|bee_|spawn|channeling|scry|market|_trade|catalyz|almostunified|farm|chicken|fishing|fluid_generator|stone_?work|nucleosynth|particle_collision|tool_modification')   # os últimos gastam antimatéria, acelerador e ferramenta
REFAZ_MINERIO = re.compile(r'mekanism:processing/.*/to_.*ore|mekanism:processing/.*/to_ore|ore_to_ore')
LIQUIDO = re.compile(r'"(?:fluid|fluids|FluidName|fluid_tag|fluidTag|chemical)":\s*(?:\{[^{}]*?"(?:id|tag|fluid)":\s*)?"([^"]+)"'); BARATO = re.compile(r'water|lava|steam|milk|lubricant|latex|creosote|plant|seed|bio|sewage|meat|oxygen|hydrogen|chlorine|sulf|redstone|carbon|salt|brine|ethene|oil|tea|chocolate|resin|sap|syrup|juice')
def liquido_caro(j): return [f for k, v in j.items() if not SAI.match(k) and 'output' not in k.lower() for f in LIQUIDO.findall(json.dumps({k: v})) if not BARATO.search(f)]
def num(x, p=1): return x if isinstance(x, (int, float)) and not isinstance(x, bool) and x > 0 else p
def simples(x):
    if isinstance(x, str): return [x] if x in EXISTE else TAGS.get(x[1:], []) if x[:1] == '#' else None
    if isinstance(x, dict):
        t = x.get('tag')
        if isinstance(t, str): return TAGS.get(t.lstrip('#'), [])
        for k in ('item', 'id', 'items'):
            if isinstance(x.get(k), str) and (x[k] in EXISTE or x[k][:1] == '#'): return simples(x[k])
    return None
def entra(x, chave=None):
    """Lista de (alternativas, quantidade)."""
    s = simples(x)
    if s is not None:
        n = num(x.get('count', x.get('amount', 1))) if isinstance(x, dict) else 1
        if isinstance(x, dict) and (x.get('consume') is False or x.get('consumed') is False or x.get('probability') == 0): return []
        return [(s, n)] if s else [((), 1)]
    if isinstance(x, list):
        p = [entra(y) for y in x]
        if chave in OU and all(len(q) == 1 for q in p) and p: return [(tuple(i for q in p for i in q[0][0]), min(q[0][1] for q in p))]
        return [e for q in p for e in q]
    if isinstance(x, dict):
        n = num(x.get('count', x.get('amount', 1))) if any(k in x for k in ('ingredient', 'basePredicate', 'children', 'items')) else 1; fora_ = []
        for k, v in x.items():
            if k in FORA or SAI.match(k) or not isinstance(v, (dict, list, str)) or (isinstance(v, str) and k not in TEXTO): continue
            fora_ += entra(v, k)
        return [(a, q * n) for a, q in fora_]
    return []
def sai(x, chance=1.0):
    """Lista de (item, quantidade média)."""
    if isinstance(x, str): return [(x, chance)] if x in EXISTE else []
    if isinstance(x, list): return [e for y in x for e in sai(y, chance)]
    if isinstance(x, dict):
        c = x.get('chance', x.get('probability')); chance *= c if isinstance(c, (int, float)) and not isinstance(c, bool) and 0 < c <= 1 else 1
        n = x.get('count', x.get('amount', 1)); n = (n.get('max', n.get('max_inclusive', 1)) if isinstance(n, dict) else n); n = max(num(n), num(x.get('max', 1)) if 'min' in x else 1)
        if 'minAmount' in x: n = (num(x['minAmount']) + num(x.get('maxAmount', 1))) / 2
        for k in ('id', 'item'):
            if isinstance(x.get(k), str) and x[k] in EXISTE: return [(x[k] + '#' if x.get('components') else x[k], n * chance)]
        if isinstance(x.get('tag'), str) and TAGS.get(x['tag']): return [(TAGS[x['tag']][0], n * chance)]
        return [(i, q * (n if k in ('item', 'stack', 'result', 'output', 'base') else 1)) for k, v in x.items() if isinstance(v, (dict, list)) and k not in FORA and k not in ('ingredient', 'input') for i, q in sai(v, chance)]
    return []
def ler(rid, j):
    out = collections.Counter()
    for k, v in j.items():
        if SAI.match(k):
            for i, q in sai(v): out[i] += q
    if not out: return None
    if isinstance(j.get('pattern'), list) and isinstance(j.get('key'), dict):
        c = collections.Counter(ch for l in j['pattern'] for ch in l if ch != ' '); ing = [(a, q * n) for ch, n in c.items() for a, q in entra(j['key'].get(ch, []), 'ingredient')]
    else: ing = entra({k: v for k, v in j.items()})
    if isinstance(j.get('charge'), (int, float)) and 'alkahestry' in j.get('type', ''): ing.append((('minecraft:redstone',), j['charge']))
    laco = j.get('loops') if 'sequenced' in j.get('type', '') else None
    if laco: ing = ing[:1] + [(a, q * laco) for a, q in ing[1:] if a]; meio = simples(j.get('transitional_item', j.get('transitionalItem'))) or []; ing = [(a, q) for a, q in ing if not set(a) & set(meio)]
    return rid, j.get('type', ''), ing, dict(out)
R = [r for r in (ler(i, j) for i, j in ((i, json.loads(t)) for i, t in D['receitas']) if not PRODUZ.search(j.get('type', '')) and not REFAZ_MINERIO.search(i) and not liquido_caro(j)) if r]
SEM_ENTRADA = [r for r in R if not r[2]]; R = [r for r in R if r[2] and not all(set(a) and set(a) <= BASE for a, q in r[2])]

vendem, compram = {}, {}
for f in sorted((DADOS / 'shops').glob('*.json')):
    d = json.load(open(f, encoding='utf-8'))
    for g in d.get('sells', []):
        if 'components' in g['item']: continue
        u = g['price'] / g['item']['count']; i = g['item']['id']; vendem[i] = min(vendem.get(i, (math.inf,)), (u, f.stem))
    for g in d.get('buys', []): u = g['price'] / g['item']['count']; i = g['item']['id']; compram[i] = max(compram.get(i, (0,)), (u, f.stem))
guilda = {}; MOEDA = {'tensura:bronze_coin': 1, 'tensura:silver_coin': 10, 'tensura:gold_coin': 250, 'tensura:stellar_gold_coin': 2500}
for f in (DADOS / 'guild_tasks').glob('*.json'):
    d = json.load(open(f, encoding='utf-8'))
    if d.get('required_item') and d['reward_item'] in MOEDA: guilda[d['required_item']] = (MOEDA[d['reward_item']] * d['reward_count'] / d['amount'], d['amount'], f.stem)

custo = {i: v[0] for i, v in vendem.items()}; via = {i: ('comprado de ' + v[1],) for i, v in vendem.items()}; comprou = {i: i not in BASE and not FARTO.fullmatch(i) for i in custo}
for i in LIVRE: custo[i] = 0; comprou[i] = False; via[i] = ('de graça',)
BIT = {i: 1 << n for n, i in enumerate(sorted(EXISTE))}; antes = {i: 0 for i in custo}          # do que cada um é feito, para ninguém ser feito de si mesmo
def total(ing):
    t = 0; b = False; de = 0
    for a, q in ing:
        m = min(((custo[i], i) for i in a if i in custo), default=None)
        if m is None: return None
        t += m[0] * q; b |= comprou[m[1]]; de |= antes.get(m[1], 0) | BIT.get(m[1], 0)
    return t, b, de
PASSOS = int(sys.argv[2]) if len(sys.argv) > 2 and sys.argv[2].isdigit() else 4; sozinhos = {}
for voltas in range(1, PASSOS + 1):                   # cada passada só enxerga o que a anterior fez: uma receita a mais por vez
    novos = {}
    for rid, tipo, ing, out in R:
        c = total(ing)
        if c is None: continue
        for i, q in out.items():
            if c[0] / q >= min(custo.get(i, math.inf), novos.get(i, (math.inf,))[0]) - 1e-9: continue
            if c[2] & BIT.get(i, 0): sozinhos[i] = rid; continue
            novos[i] = (c[0] / q, c[1], c[2], (rid, ing, out))
    for i, (v, b, de, r) in novos.items(): custo[i] = v; comprou[i] = b; antes[i] = de; via[i] = r
    if not novos: break
print(f'{len(R)} receitas lidas, {len(SEM_ENTRADA)} sem ingrediente legível; {len(vendem)} itens à venda, {len(compram)} comprados; {len(custo)} itens dão para fazer com o que se compra, em até {voltas} receitas seguidas')
print('itens que o próprio pack multiplica sozinho, com loja ou sem loja (só a cota por dia segura):', *[f'{i} ({r})' for i, r in sorted(sozinhos.items()) if i in compram])
def caminho(i, n=0, visto=()):
    if n > 5 or i in visto: return ''
    v = via.get(i, ('?',)); s = f"\n{'   ' * n}   {i} a {custo.get(i, 0):.3f} — {v[0]}"
    if len(v) > 1:
        for a, q in v[1]:
            m = min(((custo[k], k) for k in a if k in custo), default=None)
            if m and (comprou[m[1]] or '--ver' in sys.argv): s += caminho(m[1], n + 1, visto + (i,))
    return s
nossas, alheias, parte = [], [], {}
for i, (p, quem) in compram.items():
    if i in custo and comprou[i] and p > custo[i] * 1.0001: nossas.append((p - custo[i], i, p, quem, caminho(i)))
for rid, tipo, ing, out in R:                         # receita com várias saídas: soma tudo o que ela dá
    if len(out) < 2: continue
    c = total(ing); g = sum(compram.get(i, (0,))[0] * q for i, q in out.items())
    if c and c[1] and g > c[0] * 1.0001 and not any(compram.get(i, (0,))[0] * q > c[0] for i, q in out.items()): nossas.append((g - c[0], rid, g, 'soma das saídas', f'\n   entra por {c[0]:.3f}, sai {out}')); parte.update({i: compram[i][0] * c[0] / g * .9 for i in out if i in compram})
for i, v in fora['anoes'].items():
    for k in (TAGS[i[1:]] if i[0] == '#' else [i]):
        if k in custo and comprou[k] and v > custo[k] * 1.0001: alheias.append((v - custo[k], k, v, 'anões', caminho(k)))
for i, (v, n, nome) in guilda.items():
    if i in custo and v > custo[i] and comprou.get(i): print(f'guilda: {nome} paga {v * n:.0f} por {n}x {i}, que se faz com {custo[i] * n:.1f} de material comprado (é trabalho, e um contrato por vez)')
TETOS = AQUI / 'tetos.json'
if '--tetos' in sys.argv:
    t = json.load(open(TETOS, encoding='utf-8')) if TETOS.exists() else {}
    for g, i, p, quem, cam in nossas:
        if quem != 'soma das saídas': t[i] = min(t.get(i, math.inf), round(custo[i] * .8, 4))
    for i, v in parte.items(): t[i] = min(t.get(i, math.inf), round(v, 4))
    json.dump(dict(sorted(t.items())), open(TETOS, 'w', encoding='utf-8'), indent=1, ensure_ascii=False)
mostra = int(sys.argv[3]) if len(sys.argv) > 3 and sys.argv[3].isdigit() else 40
for nome, l in (('voltas com lucro em que a capital paga', nossas), ('voltas em que quem paga são os anões do Tensura', alheias)):
    l.sort(key=lambda a: -a[0]); print(f'\n{len(l)} {nome}')
    for g, i, p, quem, cam in l[:mostra]: print(f'* {i}: {quem} paga {p:.3f}, lucro {g:.3f} por unidade{cam}')
if '--ver' in sys.argv:
    for i in sys.argv[sys.argv.index('--ver') + 1].split(','): print(caminho(i))
sys.exit(bool(nossas))
