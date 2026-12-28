"""Gera os capítulos do FTB Quests a partir de tools/quests/*.toml (formato em tools/quests/LEIA.md).

    python3 -I tools/gerar_quests.py              gera config/ftbquests/quests (capítulos, grupos e lang) e as faixas com o nome dos ramos
    python3 -I tools/gerar_quests.py --conferir   só confere se o que está no repositório bate com a fonte

Os ids ficam em tools/quests/ids.json e nunca são renumerados: id trocado apaga o progresso de quem já joga.
"""
import glob, json, os, re, subprocess, sys, tomllib
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
import quadros
sys.stdout.reconfigure(encoding='utf-8')
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
FONTE, SAIDA = os.path.join(RAIZ, 'tools/quests'), os.path.join(RAIZ, 'config/ftbquests/quests')
A_MAO = os.path.join(FONTE, 'a_mao/mapa.toml')
# Na ordem da barra lateral. São os mesmos nomes do Livro da Soberania e do guia. A cor é do título e das faixas dos capítulos do grupo.
# O id 0A000000000000E2 era do antigo grupo "Pilares" e não volta a ser usado.
GRUPOS = {
    'comeco': ('0A000000000000E3', '&eComece aqui&r', 0xFFE066),
    'eras': ('0A000000000000E1', '&6Eras — a história&r', 0xFFAA00),
    'evolucao': ('0A000000000000E4', '&aEvolução — o seu poder&r', 0x55DD66),
    'reino': ('0A000000000000E5', '&cReino — a sua colônia&r', 0xFF5555),
    'ferro': ('0A000000000000E6', '&fFerro — máquinas e forja&r', 0xC8D2DC),
    'mana': ('0A000000000000E7', '&dMana — magia&r', 0xE066FF),
    'mundo': ('0A000000000000E8', '&bMundo — lugares e bichos&r', 0x55DDFF),
}
TABELAS = {'trouxa': 'F1', 'bolsa': 'F2', 'escolha': 'F3', 'dadiva': 'F4'}
GRIMORIO = 'soberania:grimorio_do_destino'
SORTEIOS = {}   # nome → id da tabela de tools/quests/tabelas.toml; numerar_tabelas() preenche

s = lambda t: '"' + t.replace('\\', '\\\\').replace('"', '\\"') + '"'
num = lambda v: f'{round(v, 2)}d'


def parte(txt):
    """'item create:shaft 8 | Título' → (['item', 'create:shaft', '8'], 'Título')"""
    corpo, _, titulo = txt.partition(' | ')
    return corpo.split(), titulo.strip()


def tarefa(txt, tid, onde):
    p, titulo = parte(txt); t, a = p[0], p[1:]; c = {'id': s(tid)}
    if t in ('item', 'consome'):
        n = int(a[1]) if len(a) > 1 else 1; c |= {'item': f'{{ count: 1, id: {s(a[0])} }}', 'type': s('item')}
        if n > 1: c['count'] = f'{n}L'
        if t == 'consome': c['consume_items'] = 'true'
    elif t == 'avanco': c |= {'advancement': s(a[0]), 'criterion': s(''), 'type': s('advancement')}
    elif t == 'mata': c |= {'entity': s(a[0]), 'value': f'{int(a[1]) if len(a) > 1 else 1}L', 'type': s('kill')}
    elif t == 'dimensao': c |= {'dimension': s(a[0]), 'type': s('dimension')}
    elif t == 'bioma': c |= {'biome': s(a[0]), 'type': s('biome')}
    elif t == 'estrutura': c |= {'structure': s(a[0]), 'type': s('structure')}
    elif t == 'marcar': c['type'] = s('checkmark'); titulo = titulo or ' '.join(a)
    elif t == 'ep': c |= {'existence': s('MAX_EP'), 'value': f'{int(a[0])}L', 'type': s('tensura_ftb:existence_value')}
    elif t == 'habilidade': c |= {'ability': s(a[0]), 'status': s(a[1] if len(a) > 1 else 'LEARNT'), 'type': s('tensura_ftb:ability')}
    elif t == 'raca': c |= {'race': s(a[0]), 'type': s('tensura_ftb:race')}
    elif t == 'guilda': c['type'] = s('tensura_guild:join_guild')
    elif t == 'desperta': c |= {'status': s(a[0]), 'type': s('tensura_ftb:awakening')}
    elif t == 'espirito': c |= {'element': s(a[0]), 'level': s(a[1]), 'type': s('tensura_ftb:spirit')}
    elif t == 'existencia': c |= {'existence': s(a[0]), 'value': f'{int(a[1])}L', 'type': s('tensura_ftb:existence_value')}
    elif t == 'exp_guilda': c |= {'target_experience': f'{int(a[0])}L', 'type': s('tensura_guild:adventure_experience')}
    elif t == 'contrato': c |= {'rank_filter': s(a[0] if a else 'any'), 'type': s('tensura_guild:complete_guild_task')}
    elif t == 'encomenda': c['type'] = s('tensura_guild:complete_dwarf_task')
    else: raise SystemExit(f'{onde}: tarefa desconhecida "{txt}"')
    if titulo: c['title'] = s(titulo)
    return c


def premio(txt, rid, onde):
    p, titulo = parte(txt); t, a = p[0], p[1:]; c = {'id': s(rid)}
    if t == 'xp': c |= {'type': s('xp'), 'xp': a[0]}  # pontos, não níveis
    elif t == 'item': c |= {'item': f'{{ count: {int(a[1]) if len(a) > 1 else 1}, id: {s(a[0])} }}', 'type': s('item')}
    elif t in TABELAS: c |= {'exclude_from_claim_all': 'true', 'table_id': f'{int("0A000000000000" + TABELAS[t], 16)}L', 'type': s('choice' if t == 'escolha' else 'random')}
    elif t in ('sorteio', 'opcoes'):
        if a[0] not in SORTEIOS: raise SystemExit(f'{onde}: a tabela "{a[0]}" não está em tabelas.toml')
        c |= {'exclude_from_claim_all': 'true', 'table_id': f'{int(SORTEIOS[a[0]], 16)}L', 'type': s('random' if t == 'sorteio' else 'choice')}
    elif t == 'grimorio': c |= {'item': f'{{ count: 1, id: {s(GRIMORIO)} }}', 'type': s('item')}
    elif t == 'ep': c |= {'existence': s('MAX_EP'), 'type': s('tensura_ftb:existence_value'), 'value': a[0]}
    else: raise SystemExit(f'{onde}: prêmio desconhecido "{txt}"')
    if titulo: c['title'] = s(titulo)
    return c


def chave(txt):
    """O que identifica a tarefa ou o prêmio: tipo e alvo, sem quantidade nem título. Mudar a quantidade não troca o id."""
    p, titulo = parte(txt)
    return ' '.join([p[0], titulo or ' '.join(p[1:])] if p[0] == 'marcar' else [p[0]] + [x for x in p[1:2] if not x.isdigit()])


def carregar(so=()):
    caps = []
    for f in sorted(glob.glob(glob.escape(FONTE) + '/*.toml')):
        if f.endswith('tabelas.toml'): continue
        try: c = tomllib.loads(open(f, encoding='utf-8').read())
        except tomllib.TOMLDecodeError as e:
            if so and os.path.basename(f)[:-5] not in so: continue
            raise SystemExit(f'{os.path.basename(f)}: {e}')
        c['_nome'] = os.path.basename(f)[:-5]; caps.append(c)
    return caps


def numerar(caps, ids):
    for c in caps:
        d = ids.setdefault(c['_nome'], {}); usados = [v['n'] for v in d.values()]; n = max(usados, default=0)
        for q in c['q']:
            if q['nome'] not in d: n += 1; d[q['nome']] = {'n': n, 't': {}, 'p': {}}
            e = d[q['nome']]
            for campo, lista in (('t', q['tarefas']), ('p', q.get('premios', []))):
                vistos = {}; chaves = []
                for x in lista:
                    k = chave(x); vistos[k] = vistos.get(k, 0) + 1; chaves.append(k + (f' #{vistos[k]}' if vistos[k] > 1 else ''))
                # prêmio trocado fica no id do que saiu: quem já pegou o antigo não ganha de novo, quem não pegou recebe o novo
                vagos = sorted((k for k in e[campo] if k not in chaves), key=e[campo].get) if campo == 'p' else []
                for k in chaves:
                    if k not in e[campo]: e[campo][k] = e[campo].pop(vagos.pop(0)) if vagos else max(e[campo].values(), default=0) + 1


def carregar_tabelas(): return tomllib.loads(open(os.path.join(FONTE, 'tabelas.toml'), encoding='utf-8').read())


def numerar_tabelas(tabelas, ids):
    """Mesmo cuidado das missões: tabela e entrada têm número próprio, que não muda quando a lista muda."""
    d = ids.setdefault('_tabelas', {})
    for nome, t in tabelas.items():
        e = d.setdefault(nome, {'n': max((x['n'] for x in d.values()), default=0) + 1, 'e': {}})
        for x in t['itens']:
            if (k := entrada(x)[0]) not in e['e']: e['e'][k] = max(e['e'].values(), default=0) + 1
        SORTEIOS[nome] = f"7A0000000{e['n']:03X}0000"


def entrada(txt):
    """'mod:item 3 5' → chave, quantidade e peso. Também 'ep 200 5' e 'gema apotheosis:core/solar flawed 2'."""
    p = txt.split()
    return (' '.join(p[:3]), 1, float(p[3])) if p[0] == 'gema' else ('ep ' + p[1], int(p[1]), float(p[2])) if p[0] == 'ep' else (p[0], int(p[1]), float(p[2]))


def escrever_tabela(nome, t, ids, ordem):
    e = ids['_tabelas'][nome]; L = []
    for x in t['itens']:
        k, n, peso = entrada(x); i = f"7A0000000{e['n']:03X}{e['e'][k]:04X}"; w = f'weight: {peso}f'
        if k.startswith('ep '): L.append(f'\t\t{{ existence: "MAX_EP", icon: {{ id: "tensura:high_quality_magic_crystal" }}, id: {s(i)}, title: "+{n} Pontos de Existência", type: "tensura_ftb:existence_value", value: {n}, {w} }}')
        elif k.startswith('gema '): L.append(f'\t\t{{ id: {s(i)}, item: {{ components: {{ "apotheosis:gem": {s(k.split()[1])}, "apotheosis:purity": {s(k.split()[2])} }}, count: 1, id: "apotheosis:gem" }}, {w} }}')
        else: L.append(f'\t\t{{ id: {s(i)}, item: {{ count: {n}, id: {s(k)} }}, {w} }}')
    return '\n'.join(['{', '\ticon: {', f"\t\tid: {s(t['icone'])}", '\t}', f'\tid: {s(SORTEIOS[nome])}', f"\tloot_size: {t.get('sorteia', 1)}", f'\torder_index: {ordem}', '\trewards: [', *L, '\t]', f"\ttitle: {s(t['titulo'])}", '}', ''])


def id_de(pref, tipo, n, sub=0): return f'{pref}0000000{tipo}{n:03X}{sub:03X}'


def secao(q): return q.get('cartao', q.get('ramo', ''))


def tamanho(q): return quadros.PAPEIS[q.get('papel', 'comum')][1]


def papeis(c):
    """Forma por função, igual no livro todo: a primeira abre, e o que é opcional num capítulo que não é todo opcional vira losango."""
    misto = not all(q.get('opcional') for q in c['q'][1:])
    for i, q in enumerate(c['q']):
        if i == 0: q.setdefault('papel', 'abertura')
        elif q.get('opcional') and misto: q.setdefault('papel', 'opcional')


def posicionar(c):
    """Um quadro por ramo (ou por `cartao`). Rode depois de enxugar, para o desenho seguir as linhas que ficaram."""
    papeis(c); quadro_de = {}
    for q in c['q']: quadro_de.setdefault(secao(q), []).append(q['nome'])
    if 'A Porta' in quadro_de: quadro_de['A Porta'] = quadro_de.pop('A Porta')   # a Porta fecha a página
    Q = {q['nome']: q for q in c['q']}
    onde, c['_caixas'], c['_medida'] = quadros.pagina(quadro_de, {n: [d for d in q.get('depende', []) if d in Q] for n, q in Q.items()}, {n: tamanho(q) for n, q in Q.items()})
    for n, q in Q.items(): q['_x'], q['_y'] = onde[n]


def enxugar(c):
    """Tira dependência que outra já garante. Com `laterais = "texto"` no capítulo, a que vem de outro ramo vira "Veja antes" no texto,
    quando a quest já tem pai no próprio ramo: linha comprida cruzando a tela não ajuda ninguém."""
    Q = {q['nome']: q for q in c['q']}; ramo = lambda n: Q[n].get('ramo', '')
    def acima(n, visto):
        for d in Q[n].get('depende', []) if n in Q and not Q[n].get('minimo') else []:
            if d not in visto: visto.add(d); acima(d, visto)
        return visto
    novo = {}
    for n, q in Q.items():
        deps = q.get('depende', [])
        if not q.get('minimo'): deps = [d for d in deps if not any(d in acima(o, set()) for o in deps if o != d)]
        longe = [d for d in deps if d in Q and ramo(d) != ramo(n)] if c.get('laterais') == 'texto' and not q.get('minimo') else []
        if longe and any(d in Q and ramo(d) == ramo(n) for d in deps):
            deps = [d for d in deps if d not in longe]
            aviso = '&7Veja antes: ' + ', '.join(re.sub('&.', '', Q[d]['titulo']) for d in longe) + '.&r'
            t = q['texto']; i = next((k for k, l in enumerate(t) if l.startswith('&7Dica')), len(t))
            q['texto'] = t[:i] + [aviso, ''] + t[i:] if i < len(t) else t + ['', aviso]
        novo[n] = deps
    for n, deps in novo.items():
        if Q[n].get('depende'): Q[n]['depende'] = deps


def fundo(c):
    return ['\timages: ['] + ['\t\t{ ' + ', '.join(f'{k}: {s(v) if isinstance(v, str) else num(v) if isinstance(v, float) else v}' for k, v in i.items()) + ' }'
                              for i in quadros.imagens(c['_caixas'], GRUPOS[c['grupo']][2])] + ['\t]']


def arrumar_a_mao(nome, m, txt):
    """Capítulo escrito direto em SNBT: só a posição, a forma, o fundo e a apresentação saem daqui (tools/quests/a_mao/mapa.toml). Texto, tarefas e prêmios ficam como estão."""
    corte = '\n\t\t{\n'; ini = txt.index('\tquests: ['); cab, corpo = txt[:ini], txt[ini:]
    corpo = corpo[:corpo.rindex('\n\t\t}\n\t]') + 4]; topo, *blocos = corpo.split(corte)
    pega = lambda b, k: (re.search(rf'^\t\t\t{k}: (.*)$', b, re.M) or [None, None])[1]
    Q = {}
    for b in blocos:
        i = pega(b, 'id').strip('"'); Q[i[-3:]] = {'nome': i[-3:], '_id': i, '_b': b, 'depende': [x[-3:] for x in re.findall('"(\\w+)"', pega(b, 'dependencies') or '') if x[:-3] == i[:-3]],
                                                   '_fora': bool(pega(b, 'dependencies')), 'opcional': bool(pega(b, 'optional')), 'escondida': bool(pega(b, 'hide_until_deps_complete'))}
    def acima(n): return {x for d in Q[n]['depende'] for x in {d} | acima(d)}
    # só no desenho: a dependência que outra já garante não puxa a missão para o lado. No SNBT ela continua como está
    direta = {n: [d for d in q['depende'] if not any(d in acima(o) for o in q['depende'] if o != d)] for n, q in Q.items()}
    for n, q in Q.items(): q['depende'] = direta[n]
    for r in m['ramo']:
        for n in r['missoes']: Q[n]['ramo'] = r['nome']
    if sem := [n for n in Q if 'ramo' not in Q[n]]: raise SystemExit(f'{nome}: missão fora do mapa: {sem}')
    for p, ns in m.get('papel', {}).items():
        for n in ns: Q[n]['papel'] = p
    for n, i in m.get('icone', {}).items(): Q[n]['icone'] = i
    c = m | {'_nome': nome, 'q': [Q[n] for r in m['ramo'] for n in r['missoes']]}; posicionar(c); saida = []
    for q in Q.values():
        b = re.sub(r'^\t\t\t(x|y|shape|size|hide_dependency_lines|icon_scale): .*\n', '', q['_b'], flags=re.M); forma, tam = quadros.PAPEIS[q.get('papel', 'comum')]
        if q['_fora'] and (not q['depende'] or any(secao(Q[d]) != secao(q) for d in q['depende'])): b = re.sub(r'^\t\t\tid: ', '\t\t\thide_dependency_lines: true\n\\g<0>', b, count=1, flags=re.M)
        if q.get('icone') and not pega(b, 'icon'): b = re.sub(r'^\t\t\tid: ', f"\t\t\ticon: {{\n\t\t\t\tid: {s(q['icone'])}\n\t\t\t}}\n\\g<0>", b, count=1, flags=re.M)
        if q.get('papel') == 'opcional': b = re.sub(r'^\t\t\tid: ', f'\t\t\ticon_scale: {num(0.8)}\n\\g<0>', b, count=1, flags=re.M)
        if forma: b = re.sub(r'^\t\t\tsubtitle: ', f'\t\t\tshape: {s(forma)}\n\t\t\tsize: {num(tam)}\n\\g<0>', b, count=1, flags=re.M)
        saida.append(re.sub(r'^\t\t\ttitle: .*\n', f"\\g<0>\t\t\tx: {num(q['_x'])}\n\t\t\ty: {num(q['_y'])}\n", b, count=1, flags=re.M))
    cab = re.sub(r'^\t(autofocus_id|group|order_index|quest_links): .*\n', '', re.sub(r'^\timages: \[\n.*?^\t\]\n', '', cab, flags=re.M | re.S), flags=re.M)
    cab = re.sub(r'^\tfilename: .*\n', f"\\g<0>\tgroup: {s(GRUPOS[m['grupo']][0])}\n", cab, flags=re.M) + '\n'.join([*fundo(c), f"\torder_index: {m['ordem']}", '\tquest_links: [ ]', ''])
    return c, cab + corte.join([topo, *saida]) + '\n'.join(['\n\t]', '\tsubtitle: [', f"\t\t{s(m['dica'])}", '\t]', f"\ttitle: {s(m['titulo'])}", '}', ''])


def escrever(c, ids, externas, prefixos):
    pref = c['prefixo']; d = ids[c['_nome']]; onde = c['_nome']; L = []
    def ref(dep):
        if dep in d and any(q['nome'] == dep for q in c['q']): return id_de(pref, 1, d[dep]['n'])
        if dep in externas: return externas[dep]
        cap, _, q = dep.partition(':')
        if cap in ids and q in ids[cap]: return id_de(prefixos[cap], 1, ids[cap][q]['n'])
        raise SystemExit(f'{onde}: dependência "{dep}" não existe')
    L.append('{')
    L += ['\tdefault_hide_dependency_lines: false', '\tdefault_quest_shape: ""', f'\tfilename: {s(onde)}', f"\tgroup: {s(GRUPOS[c['grupo']][0])}",
          '\ticon: {', f"\t\tid: {s(c['icone'])}", '\t}', f'\tid: {s(id_de(pref, 0, 0))}', *fundo(c), f"\torder_index: {c['ordem']}"]
    if c.get('modo'): L.append(f"\tprogression_mode: {s(c['modo'])}")
    L += ['\tquest_links: [ ]', '\tquests: [']
    ramo_de = {q['nome']: secao(q) for q in c['q']}
    for q in c['q']:
        e = d[q['nome']]; n = e['n']; deps = q.get('depende', []); o = f"{onde}:{q['nome']}"; L.append('\t\t{')
        if deps: L.append('\t\t\tdependencies: [' + ' '.join(s(ref(x)) for x in deps) + ']')
        L += ['\t\t\tdescription: ['] + [f'\t\t\t\t{s(t)}' for t in q['texto']] + ['\t\t\t]']
        if q.get('escondida'): L.append('\t\t\thide_until_deps_complete: true')
        elif q.get('so_quando_abrir'): L.append('\t\t\thide_until_deps_visible: true')
        # linha que sai do quadro não aparece: passe o mouse na missão para ver de onde ela vem
        if any(ramo_de.get(x) != secao(q) for x in deps if x in ramo_de) or deps and not any(x in ramo_de for x in deps): L.append('\t\t\thide_dependency_lines: true')
        if q.get('papel') == 'opcional': L.append(f'\t\t\ticon_scale: {num(0.8)}')   # o losango corta os cantos do ícone
        if q.get('icone'): L += ['\t\t\ticon: {', f"\t\t\t\tid: {s(q['icone'])}", '\t\t\t}']
        L.append(f'\t\t\tid: {s(id_de(pref, 1, n))}')
        if q.get('minimo'): L.append(f"\t\t\tmin_required_dependencies: {q['minimo']}")
        if q.get('opcional'): L.append('\t\t\toptional: true')
        for campo, lista, faz, tipo, nome in (('p', q.get('premios', []), premio, 3, 'rewards'), ('t', q['tarefas'], tarefa, 2, 'tasks')):
            if not lista: continue
            if nome == 'tasks':
                forma, tam = quadros.PAPEIS[q.get('papel', 'comum')]
                if forma: L += [f'\t\t\tshape: {s(forma)}', f'\t\t\tsize: {num(tam)}']
                if q.get('sub'): L.append(f"\t\t\tsubtitle: {s(q['sub'])}")
            vistos = {}; L.append(f'\t\t\t{nome}: [')
            for x in lista:
                k = chave(x); vistos[k] = vistos.get(k, 0) + 1; k += f' #{vistos[k]}' if vistos[k] > 1 else ''
                campos = faz(x, id_de(pref, tipo, n, e[campo][k]), o)
                L += ['\t\t\t\t{'] + [f'\t\t\t\t\t{a}: {campos[a]}' for a in sorted(campos)] + ['\t\t\t\t}']
            L.append('\t\t\t]')
        L += [f"\t\t\ttitle: {s(q['titulo'])}", f"\t\t\tx: {num(q['_x'])}", f"\t\t\ty: {num(q['_y'])}", '\t\t}']
    L += ['\t]', '\tsubtitle: [', f"\t\t{s(c['dica'])}", '\t]', f"\ttitle: {s(c['titulo'])}", '}']
    return '\n'.join(L) + '\n'


def main():
    conferir = '--conferir' in sys.argv; caps = carregar(); arq = os.path.join(FONTE, 'ids.json')
    ids = json.load(open(arq, encoding='utf-8')) if os.path.exists(arq) else {}; antes = json.dumps(ids, sort_keys=True)
    externas = json.load(open(os.path.join(FONTE, 'externas.json'), encoding='utf-8'))
    for c in caps:
        nomes = [q['nome'] for q in c['q']]; rep = {n for n in nomes if nomes.count(n) > 1}
        if rep: raise SystemExit(f"{c['_nome']}: nome repetido {rep}")
    tabelas = carregar_tabelas(); numerar_tabelas(tabelas, ids); numerar(caps, ids); prefixos = {c['_nome']: c['prefixo'] for c in caps}
    if len(set(prefixos.values())) < len(caps): raise SystemExit('prefixo repetido entre capítulos')
    erros = []
    if conferir and json.dumps(ids, sort_keys=True) != antes: erros.append('ids.json desatualizado')
    sai = {}; todos = list(caps); lugar = {}
    for c in caps: enxugar(c); posicionar(c); sai[os.path.join(SAIDA, 'chapters', c['_nome'] + '.snbt')] = escrever(c, ids, externas, prefixos)
    for nome, m in tomllib.loads(open(A_MAO, encoding='utf-8').read()).items():
        f = os.path.join(SAIDA, 'chapters', nome + '.snbt'); c, sai[f] = arrumar_a_mao(nome, m, open(f, encoding='utf-8').read()); todos.append(c)
    for c in todos:
        if (k := (c['grupo'], c['ordem'])) in lugar: raise SystemExit(f"{c['_nome']} e {lugar[k]}: mesma ordem no grupo {k[0]}")
        lugar[k] = c['_nome']
    for i, (nome, t) in enumerate(tabelas.items()): sai[os.path.join(SAIDA, 'reward_tables', f'sorteio_{nome}.snbt')] = escrever_tabela(nome, t, ids, i + 10)
    sobra = [f for f in glob.glob(glob.escape(os.path.join(SAIDA, 'reward_tables')) + '/sorteio_*.snbt') if f not in sai]
    sai[os.path.join(SAIDA, 'chapter_groups.snbt')] = '\n'.join(['{', '\tchapter_groups: ['] + [f'\t\t{{\n\t\t\tid: {s(i)}\n\t\t\ttitle: {s(n)}\n\t\t}}' for i, n, _ in GRUPOS.values()] + ['\t]', '}', ''])
    arte = {os.path.join(RAIZ, quadros.TEXTURAS, n): d for n, d in quadros.texturas({b[0] for c in todos for b in c['_caixas']}).items()}
    velhas = [f for f in glob.glob(glob.escape(os.path.join(RAIZ, quadros.TEXTURAS)) + '/*.png') if f not in arte]
    if conferir:
        erros += [f'{os.path.basename(f)} diferente da fonte' for f, txt in sai.items() if not os.path.exists(f) or open(f, encoding='utf-8').read() != txt]
        erros += [f'{os.path.basename(f)}: faixa diferente da fonte' for f, d in arte.items() if not os.path.exists(f) or quadros.pontos(open(f, 'rb').read()) != quadros.pontos(d)]
        erros += [f'{os.path.basename(f)}: faixa que nenhum capítulo usa' for f in velhas] + [f'{os.path.basename(f)}: tabela que não está em tabelas.toml' for f in sobra]
    else:
        for f, txt in sai.items(): open(f, 'w', encoding='utf-8', newline='\n').write(txt)
        os.makedirs(os.path.join(RAIZ, quadros.TEXTURAS), exist_ok=True)
        for f, d in arte.items():
            if not os.path.exists(f) or quadros.pontos(open(f, 'rb').read()) != quadros.pontos(d): open(f, 'wb').write(d)
        for f in velhas + sobra: os.remove(f)
    if conferir:
        print('\n'.join(erros) or f'{len(todos)} capítulos iguais à fonte'); sys.exit(bool(erros))
    with open(arq, 'w', encoding='utf-8', newline='\n') as h: json.dump(ids, h, ensure_ascii=False, indent=1, sort_keys=True); h.write('\n')
    print(f"{len(caps)} capítulos, {sum(len(c['q']) for c in caps)} quests e {len(tabelas)} tabelas geradas, {len(todos) - len(caps)} capítulos à mão arrumados, {len(arte)} texturas")
    subprocess.run([sys.executable, '-I', os.path.join(RAIZ, 'tools/ftbquests_lang.py')], check=True)


if __name__ == '__main__': main()
