"""Gun, repulsor and pulse of the Raskol, synthesised. Needs scipy and ffmpeg."""
import os,subprocess,numpy as np
from scipy.signal import butter,sosfilt
from scipy.io import wavfile
SR=44100; r=np.random.default_rng(152); O=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/sounds/")
T=lambda s:np.arange(int(s*SR))/SR
def f(x,lo=None,hi=None): return sosfilt(butter(3,[lo,hi] if lo and hi else (lo or hi),"band" if lo and hi else "high" if lo else "low",fs=SR,output="sos"),x)
def sweep(t,a,b,k): return np.sin(2*np.pi*np.cumsum(b+(a-b)*np.exp(-t*k))/SR)
def save(n,x,peak=.95):
    x=np.tanh(x/np.abs(x).max()*1.6); x*=peak/np.abs(x).max(); x[-2000:]*=np.linspace(1,0,2000); wavfile.write("/tmp/s.wav",SR,(x*32767).astype(np.int16))
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-ac","1","-c:a","libvorbis","-q:a","4",O+n+".ogg"],check=True)
t=T(3.4); w=r.normal(size=t.size)
x=f(w,2500)*np.exp(-t*60)*1.6+f(w,120,1800)*np.exp(-t*9)*1.5+f(w,hi=140)*np.exp(-t*2.6)*5+sweep(t,110,30,9)*np.exp(-t*4.5)*2.2
for d,g in((.21,.30),(.43,.20),(.78,.13)): n=int(d*SR); x[n:]+=f(x[:-n],hi=900)*g
save("raskol_shot",x)
t=T(1.1); w=r.normal(size=t.size); save("repulse",sweep(t,900,60,11)*np.exp(-t*6)+f(w,300,3500)*np.exp(-t*8)*1.4+sweep(t,95,38,8)*np.exp(-t*4)*1.3)
t=T(3.2); w=r.normal(size=t.size); up=np.clip(t/.35,0,1)
c=sum(np.sin(2*np.pi*q*t+3*np.sin(2*np.pi*q*.013*t)) for q in(50,100,152,303))*.25
x=sweep(t,200,2600,5)*np.exp(-((t-.25)/.14)**2)*.5+np.where(t>.33,1,0)*(sweep(np.maximum(t-.33,0),1500,34,7)*np.exp(-np.maximum(t-.33,0)*2.4)*1.5+f(w,hi=300)*np.exp(-np.maximum(t-.33,0)*3)*2)+c*np.exp(-t*1.5)*(.5+.5*np.sign(np.sin(2*np.pi*23*t+4*np.sin(9*t))))*.7*up
x+=f(w,4000)*(r.random(t.size)>.9985).astype(float)*8*np.exp(-t)
save("emp",x)
# plasma cutter of the Centurion-M: overlapping bursts, played twice a second
t=T(1.0); w=r.normal(size=t.size); e=np.clip(t/.12,0,1)*np.clip((1-t)/.45,0,1)
x=e*(f(w,1800,7000)*.9+sum(np.sin(2*np.pi*q*t+2.5*np.sin(2*np.pi*37*t))/k for k,q in enumerate((92,184,371,742),1))*.55*(.7+.3*np.sign(np.sin(2*np.pi*61*t)))+f(w,hi=220)*1.6)
save("plasma",x,.7)
