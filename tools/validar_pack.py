"""Pega arquivo quebrado antes de entrar na main (roda em todo pull request). Uso: python -I tools/validar_pack.py

Confere: índice do packwiz em dia, JSON e TOML válidos, mods sem repetição, sintaxe do KubeJS, nada de sonda de teste nem jar no repositório.
"""
import glob, hashlib, json, os, shutil, subprocess, sys, tomllib
sys.stdout.reconfigure(encoding='utf-8')
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
erros = []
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

print(*(f'ERRO  {e}' for e in erros), sep='\n')
print(f'{len(rastreados)} arquivos, {len(indice)} no índice, {len(jars)} mods: ' + (f'{len(erros)} erro(s)' if erros else 'tudo certo'))
sys.exit(bool(erros))
