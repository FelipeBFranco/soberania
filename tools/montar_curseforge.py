"""Monta o .zip só com arquivos do CurseForge, para importar no app deles e publicar de lá. Uso: python -I tools/montar_curseforge.py [--sem-conferir] [--jars <pasta>]

Os mods vindos do Modrinth são trocados pelos equivalentes de tools/curseforge-mapa.json (nome do jar → [projeto, arquivo]).
Jar sem equivalente vai em overrides/mods e é avisado: o CurseForge recusa pacotes com mods de fora.
--jars usa os jars dessa pasta em vez de baixar (ensaio, antes de publicar um mod próprio). O hash é conferido do mesmo jeito.
"""
import glob, json, os, re, subprocess, sys, tomllib, urllib.request, zipfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
import mods_proprios
JARS = os.path.abspath(sys.argv[sys.argv.index('--jars') + 1]) if '--jars' in sys.argv else None
sys.stdout.reconfigure(encoding='utf-8')
R = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')); os.chdir(R)
campo = lambda t, k: (re.search(rf'^{k} = "?([^"\n]*)"?', t, re.M) or [None, None])[1]
mapa = json.load(open('tools/curseforge-mapa.json', encoding='utf-8')); pack = open('pack.toml', encoding='utf-8').read(); v = campo(pack, 'version')
arquivos, fora, ruins, links = [], [], [], {}   # links: jar → [download] do packwiz
# Pack sem um mod próprio, com um mais velho que o código ou sem os créditos não sai daqui.
if problemas := mods_proprios.conferir_fonte() + [p for m in mods_proprios.MODS for l in mods_proprios.conferir_entrada(m) for p in l]: sys.exit('\n'.join(problemas))
for f in sorted(glob.glob('mods/*.pw.toml')):
    t = open(f, encoding='utf-8').read(); jar = campo(t, 'filename'); links[jar] = tomllib.loads(t)['download']
    if 'metadata:curseforge' in t: par = [int(campo(t, 'project-id')), int(campo(t, 'file-id'))]
    else: par = mapa.get(jar)
    if par: arquivos.append((jar, *par))
    else: fora.append(jar)
def confere(a):
    jar, p, i = a
    d = json.load(urllib.request.urlopen(urllib.request.Request(f'https://www.curseforge.com/api/v1/mods/{p}/files/{i}', headers={'User-Agent': 'Mozilla/5.0'}), timeout=30)).get('data') or {}
    return None if d.get('fileName') == jar else (jar, p, i, d.get('fileName'))
if '--sem-conferir' not in sys.argv:
    from concurrent.futures import ThreadPoolExecutor
    with ThreadPoolExecutor(6) as ex: ruins = [r for r in ex.map(confere, arquivos) if r]
# Arquivo que o CurseForge ainda não entrega (em análise ou retirado) vai dentro do zip, se tivermos de onde baixar.
for r in [r for r in ruins if r[3] is None and 'url' in links[r[0]]]: ruins.remove(r); arquivos.remove(r[:3]); fora.append(r[0])
assert not ruins, f'arquivos que não batem no CurseForge: {ruins}'
assert len({p for _, p, _ in arquivos}) == len(arquivos), 'projeto repetido'
m = {'minecraft': {'version': campo(pack, 'minecraft'), 'modLoaders': [{'id': 'neoforge-' + campo(pack, 'neoforge'), 'primary': True}], 'recommendedRam': 10240}, 'manifestType': 'minecraftModpack', 'manifestVersion': 1,
     'name': campo(pack, 'name'), 'version': v, 'author': campo(pack, 'author'), 'files': [{'projectID': p, 'fileID': i, 'required': True} for _, p, i in arquivos], 'overrides': 'overrides', 'image': 'profileImage/soberania.png'}
saida = f'soberania-{v}-curseforge.zip'
with zipfile.ZipFile(saida, 'w', zipfile.ZIP_DEFLATED) as z:
    z.writestr('manifest.json', json.dumps(m, ensure_ascii=False, indent=2)); z.write('arte/icone.png', m['image'])
    for f in subprocess.run(['git', 'ls-files', 'config', 'kubejs'], capture_output=True, text=True, encoding='utf-8').stdout.split('\n'):
        if f: z.write(f, 'overrides/' + f)
    for jar in fora: z.writestr('overrides/mods/' + jar, mods_proprios.baixar(jar, links[jar], JARS), zipfile.ZIP_STORED)
if erros := mods_proprios.conferir_zip(zipfile.ZipFile(saida)): os.remove(saida); sys.exit('zip apagado:\n' + '\n'.join(erros))
print(f'{saida}: {len(arquivos)} mods do CurseForge, {os.path.getsize(saida) // 2**20} MB'); [print('  FORA DO CURSEFORGE (precisa de projeto lá):', j) for j in fora]
