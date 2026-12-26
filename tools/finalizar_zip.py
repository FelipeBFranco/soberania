"""Põe a imagem do pack no .zip do CurseForge (o packwiz não faz isso). Uso: python tools/finalizar_zip.py soberania-X.Y.Z.zip"""
import json, os, sys, zipfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
import mods_proprios
p = sys.argv[1]; img = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'arte', 'icone.png'); alvo = 'profileImage/soberania.png'
with zipfile.ZipFile(p) as e, zipfile.ZipFile(p + '.tmp', 'w', zipfile.ZIP_DEFLATED, compresslevel=6) as s:
    n = len(e.namelist())
    for i in e.infolist():
        d = e.read(i)
        if i.filename == 'manifest.json': m = json.loads(d); m['image'] = alvo; d = json.dumps(m, ensure_ascii=False, indent=2).encode()
        elif i.filename == alvo: n -= 1; continue
        s.writestr(i.filename, d, zipfile.ZIP_STORED if i.filename.endswith('.jar') else zipfile.ZIP_DEFLATED)
    s.write(img, alvo)
with zipfile.ZipFile(p + '.tmp') as z: assert z.testzip() is None and len(z.namelist()) == n + 1; m = json.loads(z.read('manifest.json'))
assert not (e := mods_proprios.conferir_zip(zipfile.ZipFile(p + '.tmp'))), e
os.replace(p + '.tmp', p); print('ok', p, m['name'], m['version'], m['image'], len(m['files']), 'mods')
