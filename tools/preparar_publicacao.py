"""Monta a pasta publicar/ com tudo que sobe no CurseForge (ver docs/curseforge/passo-a-passo.md). Uso: python -I tools/preparar_publicacao.py (aceita as opções do montar_curseforge)"""
import glob, os, re, shutil, subprocess, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
import mods_proprios
JARS = None
if '--jars' in sys.argv: i = sys.argv.index('--jars') + 1; JARS = sys.argv[i] = os.path.abspath(sys.argv[i])
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
subprocess.run([sys.executable, '-I', 'tools/montar_curseforge.py', *sys.argv[1:]], check=True)
v = re.search(r'^version = "(.*)"', open('pack.toml', encoding='utf-8').read(), re.M)[1]
fotos = glob.glob('arte/galeria/*.jpg'); os.makedirs('publicar/2-pack/galeria', exist_ok=True)
for m, d in mods_proprios.MODS.items():
    if not (e := mods_proprios.entrada(m)): continue
    pasta = 'publicar/' + d['pasta']; shutil.rmtree(pasta, ignore_errors=True); os.makedirs(pasta)
    shutil.copy(f'docs/curseforge/{m}.md', pasta + '/pagina.md'); shutil.copy(d['icone'], pasta + '/icone.png')
    for f in [f for f in fotos if d['fotos'] in f]: shutil.copy(f, pasta); fotos.remove(f)
    b = mods_proprios.baixar(e['filename'], e['download'], JARS); open(f"{pasta}/{e['filename']}", 'wb').write(b)
    if erros := mods_proprios.conferir_jar(b, e['filename']): sys.exit('\n'.join(erros))
for a, b in [('docs/curseforge/pack.md', '2-pack/pagina.md'), ('arte/icone-400.png', '2-pack/icone.png'),
             (f'soberania-{v}-curseforge.zip', f'2-pack/soberania-{v}-curseforge.zip'), ('docs/curseforge/passo-a-passo.md', 'passo-a-passo.md')]: shutil.copy(a, 'publicar/' + b)
for f in fotos: shutil.copy(f, 'publicar/2-pack/galeria/')
shutil.copy('arte/banner.jpg', 'publicar/2-pack/galeria/1-capa.jpg')
for r, _, fs in os.walk('publicar'): [print(os.path.join(r, f), os.path.getsize(os.path.join(r, f)) // 1024, 'KB') for f in fs]
