"""Gera os capítulos do FTB Quests a partir de tools/quests/*.toml (formato em tools/quests/LEIA.md).

    python3 -I tools/gerar_quests.py              gera config/ftbquests/quests/chapters/*.snbt e o lang
    python3 -I tools/gerar_quests.py --conferir   só confere se o que está no repositório bate com a fonte

Os ids ficam em tools/quests/ids.json e nunca são renumerados: id trocado apaga o progresso de quem já joga.
"""
import glob, json, os, re, subprocess, sys, tomllib
sys.stdout.reconfigure(encoding='utf-8')
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
FONTE, SAIDA = os.path.join(RAIZ, 'tools/quests'), os.path.join(RAIZ, 'config/ftbquests/quests')
GRUPOS = {'eras': '0A000000000000E1', 'pilares': '0A000000000000E2', 'ajuda': '0A000000000000E3', 'tensura': '0A000000000000E4'}
TABELAS = {'trouxa': 'F1', 'bolsa': 'F2', 'escolha': 'F3', 'dadiva': 'F4'}
ESPACO_X, ESPACO_Y, FOLGA, LARGURA = 1.5, 1.75, 1.5, 27.0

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
    for f in sorted(glob.glob(os.path.join(FONTE, '*.toml'))):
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
                vistos = {}
                for x in lista:
                    k = chave(x); vistos[k] = vistos.get(k, 0) + 1; k += f' #{vistos[k]}' if vistos[k] > 1 else ''
                    if k not in e[campo]: e[campo][k] = max(e[campo].values(), default=0) + 1


def id_de(pref, tipo, n, sub=0): return f'{pref}0000000{tipo}{n:03X}{sub:03X}'


def posicionar(c):
    """Árvore por ramo: o primeiro pai dentro do ramo manda; ramos lado a lado, quebrando linha quando fica largo."""
    qs = c['q']; ramos = {}
    for q in qs: ramos.setdefault(q.get('ramo', ''), []).append(q)
    cx = cy = alto = 0.0
    for nome, lista in ramos.items():
        nomes = {q['nome']: q for q in lista}; filhos = {k: [] for k in nomes}; raizes = []; prof = {}
        def nivel(k, trilha=()):
            if k in trilha: raise SystemExit(f"{c['_nome']}: laço de dependência em {k}")
            if k not in prof: prof[k] = max((nivel(d, trilha + (k,)) + 1 for d in nomes[k].get('depende', []) if d in nomes), default=0)
            return prof[k]
        for q in lista:
            nivel(q['nome']); pais = [d for d in q.get('depende', []) if d in nomes]
            (filhos[max(pais, key=lambda p: prof[p])] if pais else raizes).append(q['nome'])
        prox = {}; pos = {}
        def poe(k):
            for f in filhos[k]: poe(f)
            y = prof[k]; x = sum(pos[f] for f in filhos[k]) / len(filhos[k]) if filhos[k] else prox.get(y, 0.0)
            falta = prox.get(y, 0.0) - x
            if falta > 0:
                x += falta
                def empurra(j):
                    for f in filhos[j]: pos[f] += falta; prox[prof[f]] = max(prox.get(prof[f], 0.0), pos[f] + 1); empurra(f)
                empurra(k)
            pos[k] = x; prox[y] = x + 1
        for r in raizes:
            piso = max(prox.values(), default=0.0)
            for y in range(0, 40): prox[y] = max(prox.get(y, 0.0), piso)
            poe(r)
        x0 = min(pos.values()); larg = (max(pos.values()) - x0) * ESPACO_X; fundo = max(prof.values()) * ESPACO_Y
        if cx > 0 and cx + larg > LARGURA: cx, cy, alto = 0.0, cy + alto + ESPACO_Y + FOLGA, 0.0
        for k, q in nomes.items():
            q['_x'], q['_y'] = q.get('x', cx + (pos[k] - x0) * ESPACO_X), q.get('y', cy + prof[k] * ESPACO_Y)
        cx += larg + ESPACO_X + FOLGA; alto = max(alto, fundo)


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


def escrever(c, ids, externas, prefixos):
    pref = c['prefixo']; d = ids[c['_nome']]; onde = c['_nome']; L = []
    def ref(dep):
        if dep in d and any(q['nome'] == dep for q in c['q']): return id_de(pref, 1, d[dep]['n'])
        if dep in externas: return externas[dep]
        cap, _, q = dep.partition(':')
        if cap in ids and q in ids[cap]: return id_de(prefixos[cap], 1, ids[cap][q]['n'])
        raise SystemExit(f'{onde}: dependência "{dep}" não existe')
    L += ['{', '\tdefault_hide_dependency_lines: false', '\tdefault_quest_shape: ""', f'\tfilename: {s(onde)}', f"\tgroup: {s(GRUPOS[c['grupo']])}",
          '\ticon: {', f"\t\tid: {s(c['icone'])}", '\t}', f'\tid: {s(id_de(pref, 0, 0))}', f"\torder_index: {c['ordem']}"]
    if c.get('modo'): L.append(f"\tprogression_mode: {s(c['modo'])}")
    L += ['\tquest_links: [ ]', '\tquests: [']
    ramo_de = {q['nome']: q.get('ramo', '') for q in c['q']}
    for q in c['q']:
        e = d[q['nome']]; n = e['n']; deps = q.get('depende', []); o = f"{onde}:{q['nome']}"; L.append('\t\t{')
        if deps: L.append('\t\t\tdependencies: [' + ' '.join(s(ref(x)) for x in deps) + ']')
        L += ['\t\t\tdescription: ['] + [f'\t\t\t\t{s(t)}' for t in q['texto']] + ['\t\t\t]']
        if q.get('escondida'): L.append('\t\t\thide_until_deps_complete: true')
        elif q.get('so_quando_abrir'): L.append('\t\t\thide_until_deps_visible: true')
        if deps and all(ramo_de.get(x) != q.get('ramo', '') for x in deps): L.append('\t\t\thide_dependency_lines: true')
        if q.get('icone'): L += ['\t\t\ticon: {', f"\t\t\t\tid: {s(q['icone'])}", '\t\t\t}']
        L.append(f'\t\t\tid: {s(id_de(pref, 1, n))}')
        if q.get('minimo'): L.append(f"\t\t\tmin_required_dependencies: {q['minimo']}")
        if q.get('opcional'): L.append('\t\t\toptional: true')
        for campo, lista, faz, tipo, nome in (('p', q.get('premios', []), premio, 3, 'rewards'), ('t', q['tarefas'], tarefa, 2, 'tasks')):
            if not lista: continue
            if nome == 'tasks':
                if q.get('forma'): L.append(f"\t\t\tshape: {s(q['forma'])}")
                if q.get('tamanho'): L.append(f"\t\t\tsize: {num(float(q['tamanho']))}")
                if q.get('sub'): L.append(f"\t\t\tsubtitle: {s(q['sub'])}")
            vistos = {}; L.append(f'\t\t\t{nome}: [')
            for x in lista:
                k = chave(x); vistos[k] = vistos.get(k, 0) + 1; k += f' #{vistos[k]}' if vistos[k] > 1 else ''
                campos = faz(x, id_de(pref, tipo, n, e[campo][k]), o)
                L += ['\t\t\t\t{'] + [f'\t\t\t\t\t{a}: {campos[a]}' for a in sorted(campos)] + ['\t\t\t\t}']
            L.append('\t\t\t]')
        L += [f"\t\t\ttitle: {s(q['titulo'])}", f"\t\t\tx: {num(q['_x'])}", f"\t\t\ty: {num(q['_y'])}", '\t\t}']
    L += ['\t]', f"\ttitle: {s(c['titulo'])}", '}']
    return '\n'.join(L) + '\n'


def main():
    conferir = '--conferir' in sys.argv; caps = carregar(); arq = os.path.join(FONTE, 'ids.json')
    ids = json.load(open(arq, encoding='utf-8')) if os.path.exists(arq) else {}; antes = json.dumps(ids, sort_keys=True)
    externas = json.load(open(os.path.join(FONTE, 'externas.json'), encoding='utf-8'))
    for c in caps:
        nomes = [q['nome'] for q in c['q']]; rep = {n for n in nomes if nomes.count(n) > 1}
        if rep: raise SystemExit(f"{c['_nome']}: nome repetido {rep}")
    numerar(caps, ids); prefixos = {c['_nome']: c['prefixo'] for c in caps}
    if len(set(prefixos.values())) < len(caps): raise SystemExit('prefixo repetido entre capítulos')
    erros = []
    if conferir and json.dumps(ids, sort_keys=True) != antes: erros.append('ids.json desatualizado')
    for c in caps:
        posicionar(c); enxugar(c); txt = escrever(c, ids, externas, prefixos); f = os.path.join(SAIDA, 'chapters', c['_nome'] + '.snbt')
        if conferir:
            if not os.path.exists(f) or open(f, encoding='utf-8').read() != txt: erros.append(f"{c['_nome']}.snbt diferente da fonte")
        else: open(f, 'w', encoding='utf-8', newline='\n').write(txt)
    if conferir:
        print('\n'.join(erros) or f'{len(caps)} capítulos iguais à fonte'); sys.exit(bool(erros))
    with open(arq, 'w', encoding='utf-8', newline='\n') as h: json.dump(ids, h, ensure_ascii=False, indent=1, sort_keys=True); h.write('\n')
    print(f"{len(caps)} capítulos, {sum(len(c['q']) for c in caps)} quests geradas")
    subprocess.run([sys.executable, '-I', os.path.join(RAIZ, 'tools/ftbquests_lang.py')], check=True)


if __name__ == '__main__': main()
