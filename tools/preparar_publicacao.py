"""Monta a pasta publicar/ com tudo que sobe no CurseForge (ver docs/curseforge/passo-a-passo.md). Uso: python -I tools/preparar_publicacao.py"""
import glob, os, re, shutil, subprocess, sys, urllib.request
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
subprocess.run([sys.executable, '-I', 'tools/montar_curseforge.py', *sys.argv[1:]], check=True)
v = re.search(r'^version = "(.*)"', open('pack.toml', encoding='utf-8').read(), re.M)[1]
t = open('mods/soberania-bridge.pw.toml', encoding='utf-8').read(); jar, url = (re.search(rf'^{k} = "(.*)"', t, re.M)[1] for k in ('filename', 'url'))
os.makedirs('publicar/1-mod', exist_ok=True); os.makedirs('publicar/2-pack/galeria', exist_ok=True)
for a, b in [('docs/curseforge/bridge.md', '1-mod/pagina.md'), ('arte/icone-bridge-400.png', '1-mod/icone.png'), ('docs/curseforge/pack.md', '2-pack/pagina.md'), ('arte/icone-400.png', '2-pack/icone.png'),
             (f'soberania-{v}-curseforge.zip', f'2-pack/soberania-{v}-curseforge.zip'), ('docs/curseforge/passo-a-passo.md', 'passo-a-passo.md')]: shutil.copy(a, 'publicar/' + b)
for f in glob.glob('arte/galeria/*.jpg'): shutil.copy(f, 'publicar/1-mod/' if 'vassalos' in f else 'publicar/2-pack/galeria/')
shutil.copy('arte/banner.jpg', 'publicar/2-pack/galeria/1-capa.jpg'); open('publicar/1-mod/' + jar, 'wb').write(urllib.request.urlopen(url).read())
for r, _, fs in os.walk('publicar'): [print(os.path.join(r, f), os.path.getsize(os.path.join(r, f)) // 1024, 'KB') for f in fs]
