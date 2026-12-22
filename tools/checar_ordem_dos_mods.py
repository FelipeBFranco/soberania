import zipfile,glob,io,os,re,tomllib
M={}
def scan(z,nome):
    ns=z.namelist()
    if 'META-INF/neoforge.mods.toml' in ns:
        try: t=tomllib.loads(z.read('META-INF/neoforge.mods.toml').decode('utf-8','replace'))
        except Exception as e: t={}; print('toml',nome,e)
        ids=[m['modId'] for m in t.get('mods',[])]; dep={}
        for i in ids:
            for d in (t.get('dependencies') or {}).get(i,[]): dep[d['modId']]=(d.get('type','required'),d.get('ordering','NONE'))
        refs=set()
        for n in ns:
            if n.endswith('.class'):
                b=z.read(n)
                for k,p in (('manascore_skill',b'manasmods/manascore/skill'),('manascore_race',b'manasmods/manascore/race'),('manascore_storage',b'manasmods/manascore/storage'),('manascore_attribute',b'manasmods/manascore/attribute'),('tensura',b'manasmods/tensura/')):
                    if p in b: refs.add(k)
        for i in ids: M[i]=(nome,dep,refs)
    for n in ns:
        if n.endswith('.jar'): scan(zipfile.ZipFile(io.BytesIO(z.read(n))),nome+'>'+n.split('/')[-1])
for f in glob.glob('mods/*.jar'): scan(zipfile.ZipFile(f),os.path.basename(f))
def alcanca(i,alvo,v=None):
    v=v or set()
    if i in v or i not in M: return False
    v.add(i); d=M[i][1]
    return any(o=='AFTER' and (k==alvo or alcanca(k,alvo,v)) for k,(t,o) in d.items())
for i,(n,d,r) in sorted(M.items()):
    falta=[k for k in r if k!=i and not i.startswith('manascore') and not alcanca(i,k)]
    if falta: print(i,'falta depois de',falta,'| declarado',{k:v for k,v in d.items() if 'manas' in k or k=='tensura'})
print('BARRIERS',M['tensurabarriers'][1]); print('SKILL',M['manascore_skill'][1])
