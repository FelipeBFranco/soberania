"""Pega arquivo quebrado antes de entrar na main (roda em todo pull request). Uso: python -I tools/validar_pack.py

Confere: índice do packwiz em dia, JSON e TOML válidos, mods sem repetição, sintaxe do KubeJS, quests iguais à fonte, nada de sonda de teste nem jar no repositório,
mods próprios coerentes, código deles fora do índice e o crédito dos modelos do Cobblemon onde tem que estar.
"""
import glob, hashlib, json, os, re, shutil, subprocess, sys, tomllib
sys.stdout.reconfigure(encoding='utf-8')
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
import mods_proprios
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
erros, avisos = mods_proprios.conferir_fonte(), []
rastreados = [f for f in subprocess.run(['git', 'ls-files', '-z'], capture_output=True, check=True).stdout.decode('utf-8').split('\0') if f and os.path.exists(f)]
sha = lambda f: hashlib.sha256(open(f, 'rb').read()).hexdigest()

for f in rastreados:
    try:
        if f.endswith(('.json', '.mcmeta')): json.loads(open(f, encoding='utf-8-sig').read())
        elif f.endswith('.toml') and 'templates/' not in f: tomllib.loads(open(f, encoding='utf-8').read())
    except Exception as e: erros.append(f'{f}: {e}')
    if f.endswith('.jar') and 'gradle-wrapper' not in f: erros.append(f'{f}: jar não entra no repositório')
    if f.startswith('kubejs/') and os.path.basename(f).startswith('zz_'): erros.append(f'{f}: sonda de teste não vai para o pack')

pack = tomllib.loads(open('pack.toml', encoding='utf-8').read())
if sha('index.toml') != pack['index']['hash']: erros.append('pack.toml: índice desatualizado; rode packwiz refresh')
indice = {a['file']: a['hash'] for a in tomllib.loads(open('index.toml', encoding='utf-8').read())['files']}
for f, h in indice.items():
    if not os.path.exists(f): erros.append(f'index.toml: {f} não existe; rode packwiz refresh')
    elif f not in rastreados: erros.append(f'index.toml: {f} está no índice mas fora do git')
    elif sha(f) != h: erros.append(f'index.toml: {f} mudou; rode packwiz refresh')
erros += [f'{f}: fora do índice; rode packwiz refresh' for f in rastreados if f.startswith(('config/', 'kubejs/', 'mods/')) and f not in indice]

for m in mods_proprios.MODS:
    if n := sum(f.startswith(m + '/') for f in indice): erros.append(f'index.toml: {n} arquivos de {m}/ iriam para os jogadores; ponha {m}/ no .packwizignore')
    e, a = mods_proprios.conferir_entrada(m); erros += e; avisos += a

jars = {}
for f in glob.glob('mods/*.pw.toml'):
    m = tomllib.loads(open(f, encoding='utf-8').read())
    if m['filename'] in jars: erros.append(f'{f}: mesmo arquivo de {jars[m["filename"]]}')
    jars[m['filename']] = f

if node := shutil.which('node'):
    for f in rastreados:
        if f.startswith('kubejs/') and f.endswith('.js'):
            r = subprocess.run([node, '--check', f], capture_output=True, text=True, encoding='utf-8')
            if r.returncode: erros.append(f'{f}: {r.stderr.strip().splitlines()[0]} {[l for l in r.stderr.splitlines() if "Error" in l][:1]}')
else: print('aviso: node não encontrado, sintaxe do KubeJS não conferida')

for cmd in (['tools/gerar_quests.py', '--conferir'], ['tools/ftbquests_lang.py', '--conferir']):
    r = subprocess.run([sys.executable, '-I', *cmd], capture_output=True, text=True, encoding='utf-8')
    if r.returncode: erros.append(f'{cmd[0]}: {(r.stdout + r.stderr).strip()}; rode python -I tools/gerar_quests.py')
ids = {}
for f in glob.glob('config/ftbquests/quests/chapters/*.snbt'):
    t = open(f, encoding='utf-8').read()
    for i in re.findall(r'\bid: "([0-9A-F]{16})"', t):
        if i in ids: erros.append(f'{f}: id {i} repetido (também em {ids[i]})')
        ids[i] = f
    for a in set(re.findall(r'advancement: "soberania:([^"]+)"', t)):
        if not os.path.exists(f'config/openloader/packs/soberania-data/data/soberania/advancement/{a}.json'): erros.append(f'{f}: avanço soberania:{a} não existe')

print(*(f'aviso: {a}' for a in avisos), *(f'ERRO  {e}' for e in erros), sep='\n')
print(f'{len(rastreados)} arquivos, {len(indice)} no índice, {len(jars)} mods: ' + (f'{len(erros)} erro(s)' if erros else 'tudo certo'))
sys.exit(bool(erros))
