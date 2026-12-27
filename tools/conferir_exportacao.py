"""Confere o .zip exportado pelo CurseForge App contra o pacote montado aqui, antes de subir no site.
Uso: python -I tools/conferir_exportacao.py "publicar/2-pack/<exportado>.zip" publicar/2-pack/soberania-X.Y.Z-curseforge.zip"""
import collections, json, os, sys, zipfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); sys.dont_write_bytecode = True
import mods_proprios
sys.stdout.reconfigure(encoding='utf-8')
z, r = (zipfile.ZipFile(p) for p in sys.argv[1:3]); m, mr = (json.loads(x.read('manifest.json')) for x in (z, r))
par = lambda m: {(f['projectID'], f['fileID']) for f in m['files']}
N, limpo = set(z.namelist()), lambda b: b.replace(b'\r', b'').strip()
falta = [n for n in r.namelist() if n.startswith('overrides/') and n not in N]; jars = [n for n in N if n.endswith('.jar')]
print({k: v for k, v in m.items() if k != 'files'}); print('zip íntegro:', z.testzip() is None, '| mods:', len(m['files']), 'de', len(mr['files']))
print('mods faltando:', par(mr) - par(m), '| sobrando:', par(m) - par(mr), '| jars embutidos:', jars, '| opcionais:', [f for f in m['files'] if not f.get('required')])
print('pastas:', dict(collections.Counter('/'.join(n.split('/')[:2]) for n in N))); print('arquivos nossos faltando:', falta)
print('alterados pelo jogo:', [n for n in r.namelist() if n.startswith('overrides/') and n in N and limpo(z.read(n)) != limpo(r.read(n))])
senha = 'overrides/config/resourceful-config-web.json' in N; print('senha local (resourceful-config-web.json):', 'FOI JUNTO' if senha else 'não foi')
creditos = mods_proprios.conferir_zip(z); print('créditos:', creditos or 'em ordem')
print('PODE SUBIR' if par(m) == par(mr) and not falta and not jars and not creditos else 'NÃO SUBIR')
