import json,os,time,sys
from PIL import Image
sys.stdout.reconfigure(encoding='utf-8')
S=os.path.dirname(os.path.abspath(__file__)); C=S+'/cli'; F=C+'/kubejs/controle.json'
def _env(j,alvo=None,lim=50):
    i=json.load(open(F,encoding='utf-8'))['id']+1; j['id']=i; t0=time.time()
    json.dump(j,open(F+'.tmp','w',encoding='utf-8')); os.replace(F+'.tmp',F)
    while time.time()-t0<lim:
        time.sleep(.3)
        if alvo:
            if os.path.exists(alvo) and os.path.getmtime(alvo)>=t0:
                try: return Image.open(alvo).convert('RGB').copy()
                except Exception: continue
        elif time.time()-t0>1.0: return i
    print('TEMPO ESGOTADO',alvo)
def cmd(*c): _env({'server':list(c)})
def js(code):
    _env({'js':code}); time.sleep(.5)
    l=[x for x in open(C+'/logs/kubejs/server.log',encoding='utf-8',errors='replace') if '[ctl] js' in x]; print(l[-1].strip()[:700] if l else 'sem retorno')
def foto(nome,cam=None,espera=60,fov=None):
    if cam: cmd(f'tp @a {cam}')
    return _env({'fotos':[{'nome':nome,'espera':espera,'fov':fov}]},f'{C}/screenshots/{nome}.png')
def folha(ims):
    n=len(ims); c=1 if n==1 else 2; w=1280 if n==1 else 800; h=w*9//16
    s=Image.new('RGB',(w*c,h*((n+c-1)//c)))
    for i,im in enumerate(ims): s.paste(im.resize((w,h),Image.LANCZOS),(w*(i%c),h*(i//c)))
    s.save(C+'/folha.png')
def colar(lista,pack='Medieval Dark Oak'):
    js("(function(){let SP=Java.loadClass('com.ldtteam.structurize.storage.StructurePacks'),RM=Java.loadClass('com.ldtteam.structurize.api.RotationMirror'),CH=Java.loadClass('com.ldtteam.structurize.placement.structure.CreativeStructureHandler'),PL=Java.loadClass('com.ldtteam.structurize.placement.StructurePlacer'),OP=Java.loadClass('com.ldtteam.structurize.operations.PlaceStructureOperation'),MG=Java.loadClass('com.ldtteam.structurize.management.Manager'),BP=Java.loadClass('net.minecraft.core.BlockPos');let l=server.overworld(),r=[];"+json.dumps(lista)+".forEach(a=>{try{let b=SP['getBlueprint(java.lang.String,java.lang.String,net.minecraft.core.HolderLookup$Provider)'](a[5]||"+json.dumps(pack)+",a[0]+'.blueprint',server.registryAccess());let m=RM[a[4]];b.setRotationMirror(m,l);let h=new CH(l,new BP(a[1],a[2],a[3]),b,m,true);MG.addToQueue(new OP(new PL(h),server.players[0]));r.push('ok')}catch(e){r.push(a[0]+': '+String(e).substring(0,160))}});return r.join(' ; ')})()")
def rampa(c,eixo,ini,n,incl,a,b,passo):
    for d in range(n):
        p=ini+passo*d; h=72+int(d*incl); q=(lambda y1,y2:f'{p} {y1} {a} {p} {y2} {b}') if eixo=='x' else (lambda y1,y2:f'{a} {y1} {p} {b} {y2} {p}')
        c.append(f'fill {q(h,125)} minecraft:air')
        for m in ('stone','dirt','andesite','granite','diorite','coarse_dirt'): c.append(f'fill {q(h-1,h-1)} minecraft:grass_block replace minecraft:{m}')
