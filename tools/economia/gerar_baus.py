"""Gera o acréscimo dos baús das masmorras a partir de baus.toml e valores.csv.
Uso: python -I gerar_baus.py <pasta economia/ do servidor de teste> [--lista]
A quantidade de cada item sai do valor dele: o barato vem em pilha, o caro vem um só e mais raro. --lista mostra quem ficou sem faixa."""
import csv, fnmatch, json, pathlib, shutil, sys, tomllib, collections
AQUI = pathlib.Path(__file__).parent; DUMP = pathlib.Path(sys.argv[1])
DADOS = AQUI.parents[1] / 'config/openloader/packs/soberania-data/data'
C = tomllib.load(open(AQUI / 'baus.toml', 'rb'))
ITENS = {r['id']: r for r in csv.DictReader(open(AQUI / 'valores.csv')) if 'bau' in r['onde']}
ESP = C['especial']; COM_DADO = {i for i, r in ITENS.items() if r['dado'] == 'sim'}
# O que os anões compram caro não pode vir aos montes no baú
vale = lambda r: max(float(r['valor']), float(r['anao'] or 0) / 2)
faltam = set()

# Lixo: a lista de baus.toml vira etiquetas de item; aqui ela também impede que o próprio acréscimo traga lixo
LIXO = C['lixo']; TAGS = json.loads((DUMP / 'tags.json').read_text())
abre = lambda l: {i for x in l for i in (TAGS.get(x[1:], []) if x[0] == '#' else [x])}
RARAS = sorted(i for i in TAGS['minecraft:saplings'] if i.split(':')[0] in LIXO['mudas_raras'])
GUARDA = abre(LIXO['guarda']) | set(RARAS)
SEMPRE, DA_2, FRACO = abre(LIXO['sempre']) - GUARDA, abre(LIXO['da_faixa_2']) - GUARDA, abre(LIXO['equipamento']) - GUARDA

def grupo(texto):
    """Ids, especiais ou categoria:assunto[:camada] num só grupo → [(nome, valor)]"""
    sai, resto = [], texto
    cats = sorted({f"{r['categoria']}:{r['assunto']}" for r in ITENS.values()}, key=len, reverse=True)
    for c in cats:
        while (p := (' ' + resto + ' ').find(' ' + c)) >= 0 and (' ' + resto + ' ')[p + 1 + len(c)] in ' :':
            fim = p + len(c); cam = None
            if resto[fim:fim + 1] == ':': cam = resto[fim + 1]; fim += 2
            sai += [(i, vale(r)) for i, r in ITENS.items() if f"{r['categoria']}:{r['assunto']}" == c and (cam is None or r['camada'] == cam) and i not in COM_DADO]
            resto = (resto[:p] + resto[fim:]).strip()
    for i in resto.split():
        if i in ESP: sai.append((i, ESP[i]['vale']))
        elif i in ITENS and i not in COM_DADO: sai.append((i, vale(ITENS[i])))
        else: faltam.add(i)
    return sai

def entradas(grupos, alvo, teto=24, fora=frozenset(), caro=14):
    """Um sorteio vale, em média, o alvo. Cada grupo tem a mesma chance, menos o que só tem coisa cara, que sai menos"""
    dentro = [[(i, v, 1 if i in ESP else int(ITENS[i]['pilha'])) for i, v in dict(grupo(g)).items() if v > 0 and alvo / 40 <= v <= alvo * caro and i not in SEMPRE and i not in FRACO and i not in fora] for g in grupos]
    def monta(t):
        sai = []
        for es in dentro:
            for i, v, pilha in es:
                m = min(t / v, pilha, teto); a, b = (max(1, round(m * .6)), max(2, min(pilha, round(m * 1.4)))) if m >= 1.5 else (1, 1)
                sai.append((i, v, a, b, min(1, t / v) / len(es)))
        return sai
    media = lambda l: sum(p * v * (a + b) / 2 for i, v, a, b, p in l) / sum(p for *_, p in l)
    lo, hi = alvo / 20, alvo * 3
    for _ in range(40):
        t = (lo + hi) / 2
        if media(monta(t)) > alvo: hi = t
        else: lo = t
    sai, fim = [], monta(lo)
    for i, v, a, b, p in fim:
        e = {'type': 'minecraft:item', 'name': ESP[i]['item'] if i in ESP else i}; f = list(ESP[i]['funcoes']) if i in ESP else []
        if b > 1: f.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}})
        if f: e['functions'] = f
        e['weight'] = max(1, round(5000 * p)); sai.append(e)
    return sai

def sorteios(r): return r[0] if r[0] == r[1] else {'type': 'minecraft:uniform', 'min': r[0], 'max': r[1]}
def chance(p): return [{'condition': 'minecraft:random_chance', 'chance': p}]

nome_de = lambda tema, n, enxuta: f'{tema}_{n}' + ('_enxuta' if enxuta else '')
def tabela(tema, n, enxuta=False):
    F, T = C['faixa'][str(n)], C['tema'][tema]
    ps = [{'rolls': 1, 'entries': entradas(T['itens'], F['tema_vale'] * 2.5)} if enxuta else {'rolls': sorteios(F['tema']), 'entries': entradas(T['itens'], F['tema_vale'])}]
    if not T.get('so_tema') and not enxuta:
        ps.append({'rolls': sorteios(F['minerio']), 'entries': entradas(C['minerios'][str(n)], F['minerio_vale'])})
        ps.append({'rolls': 1, 'conditions': chance(F['chance_fardo']), 'entries': entradas(C['minerios']['fardo'], F['fardo_vale'], 40)})
    if not T.get('so_tema'):
        ps.append({'rolls': 1, 'conditions': chance(F['chance_reliquia']), 'entries': entradas(C['reliquias']['todas'] + T.get('reliquias', []) * 2, F['reliquia_vale'])})
        ps.append({'rolls': 1, 'conditions': chance(F['chance_apotheosis']), 'entries': [
            {'type': 'apotheosis:random_affix_item', 'rarities': ['apotheosis:' + r for r in F['raridades']], 'weight': 3, 'quality': 0}, {'type': 'apotheosis:random_gem', 'weight': 2, 'quality': 0}]})
    assert all(p['entries'] for p in ps), (tema, n, 'sorteio vazio')
    return {'type': 'minecraft:chest', 'pools': [{'bonus_rolls': 0, **p} for p in ps], 'random_sequence': 'soberania:baus/' + nome_de(tema, n, enxuta)}

def troca(tema, n):
    """O que entra no lugar de uma pilha de lixo: uma pilha só, do tema ou minério, de valor baixo para não mudar o total do baú"""
    T = C['tema'][tema]; gs = T['itens'] + ([] if T.get('so_tema') else C['minerios'][str(n)] + C['minerios']['fardo'])
    es = entradas(gs, C['faixa'][str(n)]['troca_vale'], 16, DA_2, 4); assert es, (tema, n)
    return {'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': es}], 'random_sequence': f'soberania:baus/troca/{tema}_{n}'}

TABS = [json.loads(l) for l in open(DUMP / 'loot.jsonl')]; todas = {t['id'] for t in TABS}
baus = {t['id'] for t in TABS if t['tipo'] == 'minecraft:chest' or 'chest' in t['id']}
uso = AQUI / 'baus_nas_estruturas.txt'
if uso.exists(): baus |= todas & set(uso.read_text().split())
casa = lambda i, ps: any(fnmatch.fnmatchcase(i, p) for p in ps)
fora = {i for i in todas if casa(i, C['fora']['tabelas']) and i not in C['fora']['menos']}
onde = {}
for l in C['lugar']:
    for i in sorted(baus - fora):
        if i not in onde and casa(i, l['tabelas']) and not casa(i, l.get('menos', [])): onde[i] = (l['tema'], l['faixa'])
    for p in l['tabelas']:
        if '*' not in p and p not in todas: onde.setdefault(p, (l['tema'], l['faixa']))

T, M = DADOS / 'soberania/loot_table/baus', DADOS / 'soberania/loot_modifiers/baus'
for p in (T, M): shutil.rmtree(p, ignore_errors=True); p.mkdir(parents=True)
grava = lambda p, d: p.write_text(json.dumps(d, ensure_ascii=False, separators=(',', ':')) + '\n')
def soma(nome, ids, tab):
    ids = sorted(ids); c = [{'condition': 'neoforge:loot_table_id', 'loot_table_id': i} for i in ids]
    grava(M / f'{nome}.json', {'type': 'neoforge:add_table', 'conditions': [{'condition': 'minecraft:any_of', 'terms': c}], 'table': f'soberania:baus/{tab}'})
    lista.append(f'soberania:baus/{nome}')
lista, por = [], collections.defaultdict(list)
herda = set(C['herda']['tabelas'])
for i, k in onde.items():
    if i not in herda: por[(*k, i in C['enxutos']['tabelas'])].append(i)
for k, ids in sorted(por.items()):
    nome = nome_de(*k); grava(T / f'{nome}.json', tabela(*k)); soma(nome, ids, nome)
# Limpeza dos baús: etiquetas de lixo e, para cada baú, de onde sai a troca. Baú sem faixa (vila, casa, mod novo) usa o tema geral
E = DADOS / 'soberania/tags/item'; E.mkdir(parents=True, exist_ok=True)
pos = lambda l: {'values': [{'id': x, 'required': False} for x in l]}
for nome, l in (('lixo_de_bau', LIXO['sempre']), ('lixo_em_bau_bom', LIXO['da_faixa_2']), ('equipamento_fraco', LIXO['equipamento']), ('util_em_bau', LIXO['guarda'] + RARAS)):
    (E / f'{nome}.json').write_text(json.dumps(pos(l), indent=2) + '\n')
(T / 'troca').mkdir(); trocas = collections.defaultdict(list)
for i, k in sorted(onde.items()): trocas[k].append(i)
for k in sorted({*trocas, ('geral', 1)}): grava(T / 'troca' / f'{k[0]}_{k[1]}.json', troca(*k))
L = DADOS / 'soberania/limpeza_de_baus'; L.mkdir(exist_ok=True)
(L / 'padrao.json').write_text(json.dumps({'trocas': LIXO['trocas'], 'minimo': LIXO['minimo'], 'outros': {'faixa': 1, 'troca': 'soberania:baus/troca/geral_1'},
    'fixos': [{'item': i, 'quantos': int(n)} for i, n in (x.split() for x in LIXO['fixos'])],
    'vazios': LIXO['vazios'],
    'lugares': [{'faixa': n, 'troca': f'soberania:baus/troca/{t}_{n}', 'baus': ids} for (t, n), ids in sorted(trocas.items())]}, indent=1) + '\n')
(DUMP / 'lixo.txt').write_text(''.join(f'{i}\t{c}\n' for c, l in (('sempre', SEMPRE), ('faixa2', DA_2), ('fraco', FRACO)) for i in sorted(l)))
# As sementes do Herbs and Harvest só existiam em baú: saem de lá e passam a ser vendidas no Mercado do Farming for Blockheads, 1 esmeralda cada
R = DADOS / 'soberania/recipe/mercado'; shutil.rmtree(R, ignore_errors=True); R.mkdir(parents=True)
P = DADOS / 'soberania/market_presets'; P.mkdir(exist_ok=True)
grava(P / 'sementes.json', {'enabled': True, 'payment': {'ingredient': {'item': 'minecraft:emerald'}, 'count': 1}})
for i in LIXO['so_no_mercado']:
    grava(R / f"{i.split(':')[1]}.json", {'neoforge:conditions': [{'type': 'neoforge:item_exists', 'item': i}], 'type': 'farmingforblockheads:market', 'category': 'farmingforblockheads:seeds', 'preset': 'soberania:sementes', 'result': {'item': i}})
vale_algo = sorted((i, ITENS[i]['valor']) for i in SEMPRE | FRACO if i in ITENS and float(ITENS[i]['valor']) >= 2)
print('lixo:', len(SEMPRE), 'sempre,', len(DA_2), 'da faixa 2,', len(FRACO), 'equipamentos; guardados:', len(GUARDA), '| no lixo e com valor na tabela:', vale_algo)
g = DADOS / 'neoforge/loot_modifiers/global_loot_modifiers.json'; g.parent.mkdir(parents=True, exist_ok=True)
velho = [e for e in json.loads(g.read_text())['entries'] if not e.startswith('soberania:baus/')] if g.exists() else []
g.write_text(json.dumps({'replace': False, 'entries': velho + lista}, indent=2) + '\n')
# Para medir: todo baú com faixa e também os de vila, casa e os que ainda não têm faixa
nao_bau = ('*:blocks/*', '*:entities/*', '*:pots/*', '*:dispensers/*', '*dispenser*', '*:spawners/*', '*:inject/*', '*:archaeology/*', 'soberania*:*', '*/empty', '*:empty')
gerados = {i for i in baus if not casa(i, nao_bau)}
(DUMP / 'faixas.json').write_text(json.dumps({i: list(k) for i, k in sorted(onde.items())}))
(DUMP / 'tabelas.txt').write_text('\n'.join(sorted((set(onde) & todas) | gerados)) + '\n')
print('baús com faixa:', len(onde), '| tabelas novas:', len(por) + len(trocas) + 1, '| por faixa:', dict(sorted(collections.Counter(k[1] for k in onde.values()).items())), '| ainda sem o mod:', len(set(onde) - todas))
print('ids que não servem:', sorted(faltam))
if '--lista' in sys.argv:
    s = sorted(baus - fora - set(onde)); print('sem faixa:', len(s)); print(' '.join(s))
