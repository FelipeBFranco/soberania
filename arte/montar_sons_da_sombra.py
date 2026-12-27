import glob,os,sys
import numpy as np, soundfile as sf
R=44100; out=sys.argv[1]; os.makedirs(out,exist_ok=True)
def ler(n):
    f=[x for x in glob.glob('**/*.wav',recursive=True) if os.path.basename(x)==n][0]; x,r=sf.read(f,always_2d=True); x=x.mean(1)
    if r!=R: x=np.interp(np.arange(int(len(x)*R/r))*r/R,np.arange(len(x)),x)
    e=np.abs(x); i=np.argmax(e>e.max()*.02); x=x[i:]; return x/np.abs(x).max()
def corte(x,d,fim): x=x[:int(d*R)].copy(); n=int(fim*R); x[-n:]*=np.cos(np.linspace(0,np.pi/2,n))**2; x[:200]*=np.linspace(0,1,200); return x
def mistura(*p):
    L=max(len(x)+int(t*R) for x,t,g in p); y=np.zeros(L)
    for x,t,g in p: i=int(t*R); y[i:i+len(x)]+=g*x
    return y
def salva(n,y):
    y=np.tanh(1.3*y/np.abs(y).max())*.86; sf.write(f'{out}/{n}.ogg',y.astype('f4'),R,format='OGG',subtype='VORBIS')
    S=np.abs(np.fft.rfft(y))**2; f=np.fft.rfftfreq(len(y),1/R); b=lambda a,c:100*S[(f>=a)&(f<c)].sum()/S.sum()
    print('%-14s %.1fs  <60Hz %.0f%%  60-250 %.0f%%  250-1000 %.0f%%  >2000 %.1f%%  rms %.2f'%(n,len(y)/R,b(0,60),b(60,250),b(250,1000),b(2000,R),np.sqrt((y*y).mean())))
rugido=ler('monster_roar.wav'); m7=ler('Mid 7.wav'); m8=ler('Mid 8.wav'); vb1=ler('Very Bassy 1.wav'); b5=ler('Bassy 5.wav'); b4=ler('Bassy 4.wav')
salva('surgir',mistura((corte(b5,2.6,1.4),0,.8),(corte(rugido,2.8,1.3),.25,1)))
salva('surgir_todas',mistura((corte(b5,4.5,2),0,1),(corte(m7,4.5,2),.15,.7),(corte(rugido,4.2,2),.3,1),(corte(rugido,3.5,2)*.6,.75,1)))
v=corte(m8,1.8,.9)[::-1]; salva('voltar',mistura((v,0,.9),(corte(vb1,1.4,1),1.65,.8)))
salva('sombra_morta',mistura((corte(vb1,2.6,1.6),0,1),(corte(b4,2.6,1.5),.08,.7)))
