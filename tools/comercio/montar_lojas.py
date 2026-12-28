"""Monta as lojas dos moradores: catálogo (catalogo.py) + tabela da economia (tools/economia/valores.csv) -> data/soberania/shops/<id>.json.
Uso: python3 -I tools/comercio/montar_lojas.py [valores.txt]
valores.txt é o cálculo completo da economia (valores.py). Com ele, o valor do que está no catálogo e fora de valores.csv é copiado para extras.csv,
que basta para montar de novo sem o servidor de teste."""
import csv, json, math, pathlib, re, sys
AQUI = pathlib.Path(__file__).resolve().parent; RAIZ = AQUI.parent.parent; sys.path.insert(0, str(AQUI)); sys.dont_write_bytecode = True
from catalogo import VENDE, COMPRA, COMO, NAO_COMPRA, PISO
SAIDA = RAIZ / 'config/openloader/packs/soberania-data/data/soberania/shops'; MOEDA = {'tensura:bronze_coin': 1, 'tensura:silver_coin': 10, 'tensura:gold_coin': 250, 'tensura:stellar_gold_coin': 2500}
T = {l['id']: l for l in csv.DictReader(open(AQUI.parent / 'economia/valores.csv', encoding='utf-8'))}; EX = AQUI / 'extras.csv'
tudo = dict((a, float(b)) for a, b in (l.rstrip('\n').split('\t') for l in open(sys.argv[1], encoding='utf-8'))) if len(sys.argv) > 1 else {l['id']: float(l['valor']) for l in csv.DictReader(open(EX, encoding='utf-8'))}
fora = json.load(open(AQUI / 'compradores_de_fora.json', encoding='utf-8')); usados, avisos = {}, []
TETOS = json.load(open(AQUI / 'tetos.json', encoding='utf-8')) if (AQUI / 'tetos.json').exists() else {}      # acima disto, comprar pronto e transformar daria lucro
def cheio(i): return i if ':' in i else 'minecraft:' + i
def valor(i):
    if i in T: return float(T[i]['valor'])
    v = tudo.get(i)
    if not v:
        for molde, ref, vezes in COMO:
            if re.fullmatch(molde, i.removeprefix('minecraft:')):
                r = float(T[ref]['valor']) if ref in T else tudo.get(ref)
                if r: v = r * vezes
                break
    if v: usados[i] = v
    return v
# Piso de venda: acima do que anão ou contrato da guilda paga pela mesma coisa
piso = {i: v * 1.25 for i, v in fora['anoes'].items() if i[0] != '#'}
for i, v in PISO.items(): piso[cheio(i)] = max(piso.get(cheio(i), 0), v)
for f in (SAIDA.parent / 'guild_tasks').glob('*.json'):
    d = json.load(open(f, encoding='utf-8')); i = d.get('required_item')
    if i and d['reward_item'] in MOEDA: piso[i] = max(piso.get(i, 0), MOEDA[d['reward_item']] * d['reward_count'] / d['amount'] * 1.2)
def lote(preco, pilha, alvo):
    n = 1
    while n < pilha and preco * n < alvo: n = min(pilha, n * 2)
    return n
PILHA = {}
def pilha(i): return int(T[i]['pilha']) if i in T else PILHA.get(i, 1 if re.search(r'pickaxe|sword|helmet|chestplate|leggings|boots|_bed$|bucket|potion|saddle|armor|spawn_egg|backpack|fishing_rod|shears|psu_|disc', i) and not i.endswith('spawn_egg') else 64)
def partes(p):
    m = re.fullmatch(r'([^*@]+)(?:\*(\d+))?(?:@(\d+))?', p); return cheio(m[1]), int(m[2] or 0), int(m[3] or 0)
def itens(l): return [(*partes(p), None, None, None, 1) for p in l.split()] if isinstance(l, str) else [(cheio(i), 1, 0, c, k, enc, n) for i, c, k, enc, n in l]

def vende(npc):
    saida, vistos = [], set()
    for grupo, lista in VENDE[npc]:
        for i, n, q, comp, chave, enc, vezes in itens(lista):
            if (i, chave) in vistos: avisos.append(f'{npc}: {i} repetido'); continue
            vistos.add((i, chave)); t = T.get(i); v = valor(i) if not enc else tudo.get(enc, 0) * vezes ** .8
            if enc and v: usados[enc] = tudo[enc]
            if not v: avisos.append(f'{npc}: sem valor para {i}'); continue
            if t and 'loja' not in t['onde'].split('+'): avisos.append(f'{npc}: a economia não deixa vender {i} ({t["onde"]}, {t["trava"]})'); continue
            if t and t.get('dado') == 'sim' and not comp: avisos.append(f'{npc}: {i} sai vazio sem componente'); continue
            camada = int(t['camada']) if t else 1; p = v * (1.5 if camada < 3 else 1.8); p = max(p, piso.get(i, 0), 4 if i == 'minecraft:potion' else 0)
            n = n or lote(p, min(pilha(i), 4) if npc == 'engenheiro' else pilha(i), 4); preco = math.ceil(p * n - 1e-9); q = q or (16 if preco <= 15 else 8 if preco <= 60 else 4 if preco <= 250 else 2 if preco <= 1000 else 1)
            g = {'item': {'id': i, 'count': n}, 'price': preco, 'quota': q, 'group': grupo}
            if comp: g['item']['components'] = comp; g['id'] = chave
            saida.append(g)
    return saida

def compra(npc):
    bolsa, grupos = COMPRA[npc]; saida, vistos = [], set()
    for grupo, assuntos, mais in grupos:
        linhas = [l['id'] for l in T.values() if f"{l['categoria']}/{l['assunto']}" in assuntos and l['compra']] + [cheio(p) for p in mais.split()]
        for i in sorted(dict.fromkeys(linhas), key=lambda i: -(valor(i) or 0)):
            if i in vistos or i in NAO_COMPRA: continue
            vistos.add(i); v = valor(i); t = T.get(i)
            if not v: avisos.append(f'{npc}: sem valor para {i}'); continue
            if t and not t['compra']: avisos.append(f'{npc}: a economia não deixa comprar {i}'); continue
            p = float(t['compra']) if t and t['compra'] else v * (.25 if npc == 'compra_madeira_pedra' else .4); teto = int(t['teto_dia']) if t and t['teto_dia'] else {'compra_madeira_pedra': 25, 'compra_curiosidades': 150}.get(npc, 60)
            p = min(p, TETOS.get(i, math.inf)); n = lote(p, pilha(i), 3); preco = math.floor(p * n + 1e-9)
            if preco < 1:
                if npc != 'compra_madeira_pedra' and i != 'minecraft:rotten_flesh': avisos.append(f'{npc}: {i} não vale um bronze a pilha'); continue
                preco = 1; teto = 6
            if preco > bolsa: avisos.append(f'{npc}: {i} custa {preco}, mais que a bolsa'); continue
            saida.append({'item': {'id': i, 'count': n}, 'price': preco, 'quota': max(1, round(min(teto, bolsa) / 2.1 / preco)), 'group': grupo})
    return bolsa, saida

if __name__ == '__main__':
    dump = AQUI.parent.parent.parent / 'plano-024/receitas_dump.json'
    if dump.exists(): PILHA.update(json.load(open(dump, encoding='utf-8'))['pilha'])
    SAIDA.mkdir(parents=True, exist_ok=True); lojas = {n: {'sells': vende(n)} for n in VENDE}
    for n in COMPRA: b, l = compra(n); lojas[n] = {'purse': b, 'buys': l}
    conhecidos = set(PILHA)
    for n, l in lojas.items():
        for g in l.get('sells', []) + l.get('buys', []):
            if conhecidos and g['item']['id'] not in conhecidos: avisos.append(f"{n}: não existe {g['item']['id']}")
            if conhecidos and g['item']['count'] > PILHA.get(g['item']['id'], 64): g['item']['count'] = PILHA[g['item']['id']]; avisos.append(f"{n}: lote maior que a pilha em {g['item']['id']}")
        with open(SAIDA / f'{n}.json', 'w', encoding='utf-8') as f:
            f.write('{\n' + (f'  "purse": {l["purse"]},\n' if 'purse' in l else '') + ',\n'.join(f'  "{k}": [\n    ' + ',\n    '.join(json.dumps(g, ensure_ascii=False) for g in l[k]) + '\n  ]' for k in ('sells', 'buys') if k in l) + '\n}\n')
    if len(sys.argv) > 1:
        with open(EX, 'w', newline='', encoding='utf-8') as f:
            w = csv.writer(f, lineterminator='\n'); w.writerow(('id', 'valor')); w.writerows((i, round(v, 5)) for i, v in sorted(usados.items()))
    print({n: len(l.get('sells', l.get('buys'))) for n, l in lojas.items()}, 'total', sum(len(l.get('sells', l.get('buys'))) for l in lojas.values())); print(len(avisos), 'avisos', *avisos, sep='\n  ')
