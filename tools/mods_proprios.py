"""O que é comum aos mods próprios do pack (bridge/ e companheiros/), e a trava dos créditos do companheiros.

Os modelos dos bichos vêm do Cobblemon, sob Creative Commons Atribuição-NãoComercial 3.0: nada sai sem o crédito e o texto da licença.
Uso: python -I tools/mods_proprios.py <jar, zip ou texto> ...      confere arquivos prontos (o jar, o zip do pack, as notas da versão)
"""
import glob, hashlib, io, os, re, sys, tomllib, urllib.request, zipfile
MODS = {'bridge': {'pasta': '1-mod', 'icone': 'arte/icone-bridge-400.png', 'fotos': 'vassalos'},
        'companheiros': {'pasta': '1-mod-companheiros', 'icone': 'arte/icone-companheiros-400.png', 'fotos': 'companheiros'}}
RELEASES = 'https://github.com/FelipeBFranco/soberania/releases/download'
PAGINAS = ['README.md', 'docs/curseforge/pack.md', 'docs/curseforge/companheiros.md']
CREDITO = {'os autores (Cobblemon Team)': r'cobblemon team', 'o link do Cobblemon': r'https://(www\.)?(cobblemon\.com|gitlab\.com/cable-mc)',
           'o link da licença': r'https://creativecommons\.org/licenses/by-nc/3\.0', 'que não pode haver uso comercial': r'uso comercial|não[- ]?comercial',
           'o que foi mudado': r'adaptad|mudad|mudan|alterad|modificad', 'que não há vínculo com o Cobblemon': r'vínculo'}

def valor(m, k): return re.search(rf'^{k}=(.*)$', open(f'{m}/gradle.properties', encoding='utf-8').read(), re.M)[1].strip()
caminho = lambda m: f'mods/soberania-{m}.pw.toml'
def entrada(m): return tomllib.loads(open(caminho(m), encoding='utf-8').read()) if os.path.exists(caminho(m)) else None
def existe(m): return os.path.exists(f'{m}/gradle.properties') or os.path.exists(caminho(m))

def conferir_texto(nome, t):
    falta = [k for k, r in CREDITO.items() if not re.search(r, t, re.I)]
    return [f'{nome}: o crédito dos modelos não diz {", ".join(falta)}'] if falta else []

def conferir_jar(b, nome):
    """Só o companheiros precisa de crédito dentro do jar."""
    if 'companheiros' not in nome: return []
    with zipfile.ZipFile(io.BytesIO(b)) as z:
        c = [n for n in z.namelist() if n.split('/')[-1] == 'CREDITOS.md']
        if not c: return [f'{nome}: sem CREDITOS.md dentro']
        lic = any(b'CREATIVE COMMONS PUBLIC LICENSE' in z.read(n) for n in z.namelist() if re.search('licen', n.split('/')[-1], re.I))
        return conferir_texto(f'{nome} > {c[0]}', z.read(c[0]).decode('utf-8')) + ([] if lic else [f'{nome}: sem o texto da licença Creative Commons dentro'])

def conferir_zip(z): return [e for n in z.namelist() if n.endswith('.jar') and 'companheiros' in n.split('/')[-1] for e in conferir_jar(z.read(n), n.split('/')[-1])]

def conferir_fonte():
    """Créditos no repositório: arquivo, licença e páginas públicas. Só vale quando o companheiros está nele."""
    if not existe('companheiros'): return []
    erros = [e for p in PAGINAS for e in (conferir_texto(p, open(p, encoding='utf-8').read()) if os.path.exists(p) else [f'{p}: falta a página, com o crédito dos modelos'])]
    if os.path.isdir('companheiros'):
        c = 'companheiros/CREDITOS.md'; erros += conferir_texto(c, open(c, encoding='utf-8').read()) if os.path.exists(c) else [f'{c}: não existe']
        textos = [f for f in glob.glob('companheiros/**/*', recursive=True) if 'licen' in os.path.basename(f).lower() and '/build/' not in f and os.path.isfile(f)]
        if not any(b'CREATIVE COMMONS PUBLIC LICENSE' in open(f, 'rb').read() for f in textos): erros.append('companheiros/: falta o texto da licença Creative Commons dos modelos')
    return erros

def conferir_entrada(m):
    """(erros, avisos). A entrada em mods/ tem que ser coerente; ficar atrás do código é normal até publicar."""
    e, p = entrada(m), caminho(m); v = valor(m, 'mod_version') if os.path.exists(f'{m}/gradle.properties') else None
    if e is None: return [], [f'{m} {v} ainda não está no pack: sh tools/publicar_mod.sh {m} "notas"'] if v else []
    d = e['download']; n = re.fullmatch(rf'soberania_{m}-([0-9][0-9.]*)\.jar', e['filename'])
    if not n: return [f"{p}: nome de arquivo estranho, {e['filename']}"], []
    erros = [] if d['url'] == f"{RELEASES}/{m}-v{n[1]}/{e['filename']}" else [f'{p}: o endereço e o arquivo não são da mesma versão']
    if d['hash-format'] != 'sha256' or not re.fullmatch('[0-9a-f]{64}', d['hash']): erros.append(f'{p}: hash inválido')
    if v is None: erros.append(f'{p}: o código do mod não está em {m}/')
    return erros, [f'o pack usa {m} {n[1]} e o código está em {v}: sh tools/publicar_mod.sh {m} "notas"'] if v and n[1] != v else []

def baixar(nome, d, jars=None):
    """O jar de uma entrada de mods/, com o hash conferido. Com `jars`, vale o arquivo dessa pasta, se existir."""
    local = os.path.join(jars, nome) if jars else ''
    b = open(local, 'rb').read() if local and os.path.exists(local) else urllib.request.urlopen(d['url'], timeout=120).read()
    if hashlib.new(d['hash-format'], b).hexdigest() != d['hash']: sys.exit(f'{nome}: não bate com o hash do pack')
    return b

if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf-8'); erros = []
    for p in sys.argv[1:]:
        b = open(p, 'rb').read(); n = os.path.basename(p)
        erros += conferir_jar(b, n) if p.endswith('.jar') else conferir_zip(zipfile.ZipFile(p)) if p.endswith('.zip') else conferir_texto(n, b.decode('utf-8'))
    print(*(f'ERRO  {e}' for e in erros) if erros else ['créditos em ordem'], sep='\n'); sys.exit(bool(erros))
