"""A company setting down its boots: many heels within a few hundredths of a second on hard ground, the clink of slings after them. Synthesised. Needs scipy and ffmpeg."""
import os,subprocess,numpy as np
from scipy.signal import butter,sosfilt
from scipy.io import wavfile
SR=44100; r=np.random.default_rng(77); O=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/sounds/")
T=lambda s:np.arange(int(s*SR))/SR
def f(x,lo=None,hi=None): return sosfilt(butter(3,[lo,hi] if lo and hi else (lo or hi),"band" if lo and hi else "high" if lo else "low",fs=SR,output="sos"),x)
def put(x,at,y): i=int(at*SR); n=min(len(y),len(x)-i); x[i:i+n]+=y[:n]
def boot():
    t=T(.16); fr=r.uniform(62,96); y=np.sin(2*np.pi*fr*t*(1-.9*t))*np.exp(-t*38)*.9                  # the heel in the ground
    y+=f(r.normal(size=len(t)),r.uniform(500,900),r.uniform(2400,4200))*np.exp(-t*r.uniform(45,70))*.75    # the sole
    g=T(.11); s=f(r.normal(size=len(g)),1800,6500)*np.exp(-((g-.045)/.026)**2)*.16; y[:len(s)]+=s; return y*r.uniform(.5,1)  # grit under it
for k in range(1,4):
    x=np.zeros(int(.46*SR))
    for _ in range(34): put(x,.02+abs(r.normal(0,.016)),boot())
    for _ in range(9):
        t=T(.05); fr=r.uniform(2600,5200); put(x,.06+r.uniform(0,.16),np.sin(2*np.pi*fr*t)*np.exp(-t*90)*r.uniform(.05,.16))                     # slings and buckles
    x=np.tanh(x/np.abs(x).max()*1.6); x*=.9/np.abs(x).max(); x[-2500:]*=np.linspace(1,0,2500); wavfile.write("/tmp/s.wav",SR,(x*32767).astype(np.int16))
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-ac","1","-c:a","libvorbis","-q:a","4",O+"march_step_%d.ogg"%k],check=True)
