"""Antes e depois dos baús, em bronzes. Uso: python -I comparar.py <antes.jsonl> <depois.jsonl> <faixas.json> [id de tabela ...]"""
import collections, json, math, re, statistics as st, sys
A, B = ({s['id']: s for s in map(json.loads, open(p))} for p in sys.argv[1:3]); F = json.load(open(sys.argv[3]))
erros = [(i, s['erro']) for i, s in B.items() if 'erro' in s]; print('erros depois:', erros)
ok = [i for i in F if i in A and i in B and 'erro' not in A[i] and 'erro' not in B[i]]
def linha(nome, ids):
    m = lambda S, k: round(st.mean(S[i][k] for i in ids))
    return f"| {nome} | {len(ids)} | " + ' | '.join(f'{m(A, k)} → {m(B, k)}' for k in ('media', 'mediana', 'pior', 'p90', 'melhor', 'pilhas')) + ' |'
print('| | baús | média | mediana | pior | 1 em 10 | melhor | pilhas |\n|---|---|---|---|---|---|---|---|')
for n in (1, 2, 3, 4): print(linha(f'faixa {n}', [i for i in ok if F[i][1] == n]))
g = collections.defaultdict(list)
for i in ok: g[(F[i][0], F[i][1])].append(i)
for k in sorted(g): print(linha(f'{k[0]} {k[1]}', g[k]))
# Lixo: que parte das pilhas não presta. Baú sem faixa = vila, casa e o que ainda não tem linha em baus.toml
if all('lixo_pilhas' in B[i] for i in ok):
    grupos = {**{f'faixa {n}': [i for i in ok if F[i][1] == n] for n in (1, 2, 3, 4)}, 'sem faixa': [i for i in A if i in B and i not in F and 'erro' not in A[i] and 'erro' not in B[i]]}
    grupos['todos'] = sum(grupos.values(), [])
    print('\n| | baús | pilhas que são lixo | baús com algum lixo | pilhas por baú | baú vazio | passam de 27 pilhas |\n|---|---|---|---|---|---|---|')
    for nome, ids in grupos.items():
        if not ids: continue
        parte = lambda S: sum(S[i].get('lixo_pilhas', 0) for i in ids) / max(1e-9, sum(S[i]['pilhas'] for i in ids)); med = lambda S, k: st.mean(S[i].get(k, 0) for i in ids)
        print(f'| {nome} | {len(ids)} | ' + ' | '.join(f'{f(A)} → {f(B)}' for f in (lambda S: f'{parte(S):.1%}', lambda S: f"{med(S, 'lixo_baus'):.0%}", lambda S: f"{med(S, 'pilhas'):.1f}", lambda S: f"{med(S, 'vazios'):.2%}", lambda S: f"{med(S, 'transborda'):.1%}")) + ' |')
    todos = grupos['todos']
    print('ainda com lixo:', [(i, B[i]['lixo_pilhas']) for i in todos if B[i]['lixo_pilhas'] > 0][:20])
    print('mais vazios que antes:', [(i, A[i]['vazios'], B[i]['vazios']) for i in todos if B[i]['vazios'] > A[i]['vazios'] + .005][:20])
    print('mais sujos antes:', [(i, f"{A[i]['lixo_pilhas'] / A[i]['pilhas']:.0%}") for i in sorted((i for i in todos if A[i]['pilhas'] > 1), key=lambda i: -A[i]['lixo_pilhas'] / A[i]['pilhas'])[:15]])
    print('mediana fora de 10%:', [(i, A[i]['mediana'], B[i]['mediana']) for i in ok if abs(B[i]['mediana'] - A[i]['mediana']) > .1 * max(A[i]['mediana'], 20)][:40])
print('\ntransbordam (mais de 27 pilhas) em mais de 1 a cada 10:', [(i, A[i].get('transborda'), B[i]['transborda']) for i in ok if B[i].get('transborda', 0) > .1])
# Item que não está na lista de lixo e quase sumiu dos baús: é defeito da limpeza (foi assim que as poções do Tensura apareceram)
lixo = {l.split('\t')[0] for l in open(re.sub(r'[^/]*$', '', sys.argv[3]) + 'lixo.txt')}; quantos = [collections.Counter(), collections.Counter()]
for c, S in zip(quantos, (A, B)):
    for i in A.keys() & B.keys():
        for x, a in S[i].get('itens', {}).items(): c[x.split('#')[0]] += a[0]
print('fora da lista de lixo e caiu mais de 30%:', [(x, round(n, 2), round(quantos[1][x], 2)) for x, n in quantos[0].most_common() if x not in lixo and n > .5 and quantos[1][x] < .7 * n])
tem = lambda S, i, r: 1 - math.prod(1 - a[0] for x, a in S[i]['itens'].items() if re.search(r, x))
for nome, r in (('relíquia (Artifacts, Relics, Reliquary)', '^(artifacts|relics|reliquary):'), ('ósmio', 'osmium'), ('minério ou metal de mod', '^(?!minecraft:).*(ingot|raw_|_ore)'), ('item do Tensura', '^tensura:'), ('equipamento com afixo', '#(common|uncommon|rare|epic|mythic)')):
    print(nome, {n: f'{st.mean(tem(A, i, r) for i in ok if F[i][1] == n):.0%} → {st.mean(tem(B, i, r) for i in ok if F[i][1] == n):.0%}' for n in (1, 2, 3, 4)})
print('mais ricos:', [(i, round(B[i]['media'])) for i in sorted(ok, key=lambda i: -B[i]['media'])[:25]])
print('pioraram na mediana:', [(i, A[i]['mediana'], B[i]['mediana']) for i in ok if B[i]['mediana'] < A[i]['mediana'] * .9][:25])
V = {}
for i in sys.argv[4:]:
    s = B[i]; print('\n##', i, {k: s[k] for k in ('media', 'pior', 'p10', 'mediana', 'p90', 'melhor', 'pilhas', 'pilhas_max')})
    print('  ', ' | '.join(f'{x} {a[0]:.1%} x{a[1] / a[0] if a[0] else 0:.1f}' for x, a in sorted(s['itens'].items(), key=lambda t: -t[1][0])[:45]))

if len(sys.argv) == 4:
    with open('baus-antes-e-depois.csv', 'w') as f:
        f.write('tabela,tema,faixa,media_antes,media_depois,mediana_antes,mediana_depois,pior_antes,pior_depois,melhor_antes,melhor_depois\n')
        for i in sorted(ok, key=lambda i: (F[i][1], F[i][0], i)): f.write(','.join(map(str, [i, *F[i]] + [round(x) for k in ('media', 'mediana', 'pior', 'melhor') for x in (A[i][k], B[i][k])])) + '\n')
