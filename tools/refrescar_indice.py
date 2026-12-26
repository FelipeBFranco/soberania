"""Equivalente local do `packwiz refresh` (este Mac não tem packwiz). Uso: python3 -I refrescar_indice.py <repo> [--conferir]"""
import hashlib, os, re, subprocess, sys, fnmatch
repo = sys.argv[1]; os.chdir(repo)
sha = lambda f: hashlib.sha256(open(f, 'rb').read()).hexdigest()
ign = [l.strip() for l in open('.packwizignore', encoding='utf-8') if l.strip() and not l.startswith('#')]
def ignorado(f):
    for p in ign:
        if p.endswith('/') and f.startswith(p): return True
        if fnmatch.fnmatch(f, p) or f == p: return True
    return f in ('pack.toml', 'index.toml') or f.startswith('.')
# arquivos: rastreados + novos não ignorados pelo git
ls = subprocess.run(['git', 'ls-files', '-z', '--cached', '--others', '--exclude-standard'], capture_output=True, check=True).stdout.decode().split('\0')
arqs = sorted(f for f in ls if f and os.path.exists(f) and not ignorado(f))
txt = 'hash-format = "sha256"\n'
for f in arqs:
    txt += f'\n[[files]]\nfile = "{f}"\nhash = "{sha(f)}"\n'
    if f.startswith('mods/') and f.endswith('.pw.toml'): txt += 'metafile = true\n'
velho = open('index.toml', encoding='utf-8').read()
if '--conferir' in sys.argv:
    print('IGUAL' if velho == txt else 'DIFERENTE'); 
    if velho != txt:
        import difflib
        for l in list(difflib.unified_diff(velho.splitlines(), txt.splitlines(), lineterm='', n=1))[:40]: print(l)
    sys.exit(0)
open('index.toml', 'w', encoding='utf-8', newline='\n').write(txt)
h = hashlib.sha256(txt.encode()).hexdigest()
p = open('pack.toml', encoding='utf-8').read()
p2 = re.sub(r'(\[index\][^\[]*?hash = ")[0-9a-f]{64}', lambda m: m.group(1) + h, p, flags=re.S)
open('pack.toml', 'w', encoding='utf-8', newline='\n').write(p2)
print('índice com', len(arqs), 'arquivos; hash', h[:12])
