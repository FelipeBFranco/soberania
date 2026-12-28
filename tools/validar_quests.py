"""Confere as quests fora do jogo.

    python3 -I tools/validar_quests.py                                   estrutura: ids, dependências, laços, textos, posições, fonte = gerado
    python3 -I tools/validar_quests.py <registro_dump.json> <travas_dump.json> [capitulo ...]
        também: o que as quests citam existe no jogo, dá para fabricar, e não pede componente de uma era à frente

Os dois despejos saem de tools/sonda_registro.js e tools/sonda_travas.js num servidor de teste.
Item sem receita pode ser natural, saque ou troca: vira aviso, e some com `sem_receita = "de onde vem"` na quest.
"""
import collections, copy, glob, json, os, re, subprocess, sys
sys.stdout.reconfigure(encoding='utf-8'); sys.dont_write_bytecode = True
AQUI = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, AQUI)
import gerar_quests as G
arg = sys.argv[1:]; dumps = [a for a in arg if a.endswith('.json')]; so = [a for a in arg if not a.endswith('.json')]
erros, avisos = [], []
caps = G.carregar(so); ids = json.load(open(os.path.join(G.FONTE, 'ids.json'), encoding='utf-8')) if os.path.exists(os.path.join(G.FONTE, 'ids.json')) else {}
externas = json.load(open(os.path.join(G.FONTE, 'externas.json'), encoding='utf-8'))
tabelas = G.carregar_tabelas(); G.numerar_tabelas(tabelas, ids)
nomes = {c['_nome']: {q['nome'] for q in c['q']} for c in caps}
E = lambda o, m: erros.append(f'{o}: {m}'); A = lambda o, m: avisos.append(f'{o}: {m}')

# estrutura
for c in caps:
    cap = c['_nome']
    for k in ('titulo', 'dica', 'grupo', 'icone', 'ordem', 'prefixo', 'era'):
        if k not in c: E(cap, f'falta {k}')
    if c.get('grupo') not in G.GRUPOS: E(cap, f"grupo desconhecido {c.get('grupo')}"); continue
    if len(c['titulo']) > 31: E(cap, f"título com {len(c['titulo'])} letras, o limite é 31: alarga a barra lateral")
    if ruim := {q['papel'] for q in c['q'] if 'papel' in q} - set(G.quadros.PAPEIS): E(cap, f'papel desconhecido {ruim}'); continue
    pagina = copy.deepcopy(c); G.enxugar(pagina); G.posicionar(pagina); onde = {q['nome']: (q['_x'], q['_y'], G.tamanho(q)) for q in pagina['q']}
    lugar = {}
    for q in c['q']:
        o = f"{cap}:{q.get('nome')}"
        for k in ('nome', 'titulo', 'sub', 'texto', 'tarefas', 'premios'):
            if not q.get(k): E(o, f'falta {k}')
        if sobra := set(q) - {'nome', 'titulo', 'sub', 'texto', 'tarefas', 'premios', 'depende', 'minimo', 'ramo', 'cartao', 'papel', 'icone', 'opcional', 'escondida', 'so_quando_abrir', 'sem_receita', 'era'}: E(o, f'campo desconhecido {sobra}')
        txt = '\n'.join(q.get('texto', []))
        if len(txt) < 90: E(o, 'texto curto demais')
        if len(txt) > 1100: A(o, f'texto longo ({len(txt)})')
        if re.search(r'&[^0-9a-fk-or\s]', txt): E(o, 'código de cor inválido (use "&&" ou "e" no lugar de &)')
        if len(re.findall(r'&[0-9a-fk-o]', txt)) > txt.count('&r'): A(o, 'cor aberta sem &r')
        for d in q.get('depende', []):
            cd, _, qd = d.partition(':')
            if d not in nomes[cap] and d not in externas and not (cd in nomes and qd in nomes[cd]): E(o, f'dependência inexistente "{d}"')
        p = onde[q['nome']]
        for n, r in lugar.items():
            if (r[0] - p[0]) ** 2 + (r[1] - p[1]) ** 2 < ((r[2] + p[2]) / 2) ** 2: E(o, f'em cima de {n}')
        lugar[q['nome']] = p
        for i, t in enumerate(q.get('tarefas', [])):
            try: G.tarefa(t, '0', o)
            except (SystemExit, IndexError, ValueError) as e: E(o, f'tarefa "{t}": {e}')
        for t in q.get('premios', []):
            try: G.premio(t, '0', o)
            except (SystemExit, IndexError, ValueError) as e: E(o, f'prêmio "{t}": {e}')
usadas = {}
for c in caps:
    for q in c['q']:
        for t in q.get('premios', []):
            if t.split()[0] in ('sorteio', 'opcoes'): usadas.setdefault(t.split()[1], []).append(f"{c['_nome']}:{q['nome']}")
a_mao = '\n'.join(open(f, encoding='utf-8').read() for f in glob.glob(G.SAIDA + '/chapters/*.snbt'))
for n, t in tabelas.items():
    ks = [G.entrada(x)[0] for x in t['itens']]
    if rep := {k for k in ks if ks.count(k) > 1}: E(n, f'entrada repetida na tabela: {rep}')
    if not ks: E(n, 'tabela vazia')
    if not so and n not in usadas and str(int(G.SORTEIOS[n], 16)) not in a_mao: A(n, 'tabela que nenhuma missão usa')
grafo = {f"{c['_nome']}:{q['nome']}": [d if ':' in d else f"{c['_nome']}:{d}" for d in q.get('depende', [])] for c in caps for q in c['q']}
cor = {}
def anda(n):
    cor[n] = 1
    for d in grafo.get(n, []):
        if cor.get(d) == 1: E(n, f'laço com {d}')
        elif d not in cor: anda(d)
    cor[n] = 2
for n in grafo:
    if n not in cor: anda(n)

# ids repetidos em todo o livro, inclusive nos capítulos escritos à mão
vistos = collections.Counter(re.findall(r'\bid: "([0-9A-F]{16})"', '\n'.join(open(f, encoding='utf-8').read() for f in glob.glob(G.SAIDA + '/**/*.snbt', recursive=True) if '/lang/' not in f)))
for i, n in vistos.items():
    if n > 1: erros.append(f'id repetido {i} ({n}x)')
if not so:
    r = subprocess.run([sys.executable, '-I', os.path.join(AQUI, 'gerar_quests.py'), '--conferir'], capture_output=True, text=True, encoding='utf-8')
    if r.returncode: erros.append('fonte e gerado diferentes, rode tools/gerar_quests.py: ' + (r.stdout + r.stderr).strip())

# contra o jogo
if len(dumps) == 2:
    reg = json.load(open(dumps[0], encoding='utf-8')); receitas = json.load(open(dumps[1], encoding='utf-8'))['r']
    R = {k: set(reg[k]) for k in ('item', 'entity', 'structure', 'biome', 'dimension')}; R['avanco'] = {a[0] for a in reg['advancement']}
    feitos = {r[2] for r in receitas}; tudo = feitos | {i for r in receitas for l in r[3] for i in l}
    SOLTO = re.compile(r'^minecraft:|raw_|_ore$|_ingot$|_crystal$|_log$|_nugget$|_dust$')
    base = {i for i in tudo if i not in feitos or SOLTO.search(i)}
    def alcanca(sem):
        ok = base - {sem}; resta = [r for r in receitas if r[2] != sem and r[3]]; mudou = True
        while mudou:
            mudou = False; fica = []
            for r in resta:
                if all(any(i in ok for i in l) for l in r[3]): mudou |= r[2] not in ok; ok.add(r[2])
                else: fica.append(r)
            resta = fica
        return ok
    cheio = alcanca('')
    COMP = {'soberania:peca_de_mestre': 1, 'soberania:sigilo_arcano': 2, 'soberania:coracao_do_reino': 3}
    pede = {k: cheio - alcanca(k) for k in COMP}
    # era de verdade da missão: a do capítulo, ou a do componente que ela e as de trás já pediram
    Q = {f"{c['_nome']}:{q['nome']}": (c, q) for c in caps for q in c['q']}
    itens = lambda q: {G.parte(t)[0][1] for t in q['tarefas'] if t.split()[0] in ('item', 'consome')}
    era_de = {}
    def era(n):
        if n not in era_de:
            c, q = Q[n]; era_de[n] = max([q.get('era', c['era'])] + [COMP[k] for k in COMP for i in itens(q) if i == k or i in pede[k]])
            de_tras = [era(d) for d in grafo[n] if d in Q]
            if de_tras: era_de[n] = max(era_de[n], min(de_tras) if q.get('minimo') else max(de_tras))
        return era_de[n]
    travados = {r[2] for r in receitas if r[0].startswith('soberania:trava/')}
    filhas = {}
    for n, ds in grafo.items():
        for d in ds: filhas.setdefault(d, []).append(n)
    def premio_bom(o, i, e):
        if i not in R['item']: return E(o, f'prêmio não existe: {i}')
        if i == 'soberania:coracao_do_reino' or i in travados: E(o, f'prêmio dá de graça o que o reino trava: {i}')
        for k in COMP:
            if i in pede[k] and COMP[k] > e: E(o, f'prêmio {i} pede {k}, da Era {COMP[k]}, e a missão é da Era {e}')
    for n, t in tabelas.items():
        if t['icone'] not in R['item']: E(n, f"ícone não existe: {t['icone']}")
        mao = [i for i, f in enumerate(('era_0_despertar', 'era_1_po')) if str(int(G.SORTEIOS[n], 16)) in open(os.path.join(G.SAIDA, 'chapters', f + '.snbt'), encoding='utf-8').read()]
        e = min(mao + [era(o) for o in usadas.get(n, [])], default=4)
        for x in t['itens']:
            k = G.entrada(x)[0]
            if ':' in k and not k.startswith('gema '): premio_bom(f'tabela {n}', k, e)
    for n, (c, q) in Q.items():
        for t in q.get('premios', []):
            p = t.split()
            if p[0] == 'grimorio' and G.GRIMORIO not in R['item']: E(n, 'o Grimório não existe neste despejo')
            if p[0] != 'item': continue
            premio_bom(n, p[1], era(n))
            for f in filhas.get(n, []):
                if p[1] in itens(Q[f][1]) and not p[1].startswith('minecraft:'): E(n, f'prêmio {p[1]} é o que a missão seguinte, {f}, manda fazer')
    for c in caps:
        if so and c['_nome'] not in so: continue
        for q in c['q']:
            o = f"{c['_nome']}:{q['nome']}"; sr = q.get('sem_receita')
            for t in q['tarefas'] + q.get('premios', []):
                p, _ = G.parte(t); alvo = p[1] if len(p) > 1 else ''
                tipo = {'item': 'item', 'consome': 'item', 'avanco': 'avanco', 'mata': 'entity', 'dimensao': 'dimension', 'bioma': 'biome', 'estrutura': 'structure'}.get(p[0])
                if tipo and alvo not in R[tipo]: E(o, f'{tipo} não existe: {alvo}')
                elif tipo == 'item' and t in q['tarefas']:
                    if alvo not in feitos and not sr and not alvo.startswith('minecraft:'): A(o, f'sem receita: {alvo} (confira de onde vem)')
                    elif alvo in feitos and alvo not in cheio and not sr: A(o, f'talvez infabricável: {alvo}')
                    for k, era in COMP.items():
                        if (alvo in pede[k] or alvo == k) and era > q.get('era', c['era']): A(o, f'{alvo} pede {k}, da Era {era}, num capítulo da Era {c["era"]}')
            if q.get('icone') and q['icone'] not in R['item']: E(o, f"ícone não existe: {q['icone']}")
        if c['icone'] not in R['item']: E(c['_nome'], f"ícone não existe: {c['icone']}")
if so: erros = [e for e in erros if e.split(':')[0] in so or e.startswith('id rep')]; avisos = [a for a in avisos if a.split(':')[0] in so]
print(*(f'ERRO  {e}' for e in erros), *(f'aviso {a}' for a in avisos), sep='\n')
print(f"{len(caps)} capítulos da fonte, {sum(len(c['q']) for c in caps)} quests, {len(vistos)} ids no livro: " + (f'{len(erros)} erro(s)' if erros else 'sem erro') + f', {len(avisos)} aviso(s)')
sys.exit(bool(erros))
