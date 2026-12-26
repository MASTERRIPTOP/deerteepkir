"""Engines of the A-10 and the B-2, and the GAU-8. Needs scipy and ffmpeg."""
import os,subprocess,numpy as np
from scipy.signal import butter,sosfiltfilt,sosfilt
from scipy.io import wavfile
SR=44100; r=np.random.default_rng(8); O=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/sounds/")
def f(x,lo=None,hi=None): return sosfilt(butter(3,[lo,hi] if lo and hi else (lo or hi),"band" if lo and hi else "high" if lo else "low",fs=SR,output="sos"),x)
def save(n,x,peak=.92,drive=1.3):
    x=np.tanh(x/np.abs(x).max()*drive); x*=peak/np.abs(x).max(); wavfile.write("/tmp/s.wav",SR,(x*32767).astype(np.int16)); subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-ac","1","-c:a","libvorbis","-q:a","4",O+n+".ogg"],check=True)
def loop(x,s=.5): k=int(s*SR); w=np.linspace(0,1,k); y=x[:-k].copy(); y[:k]=x[:k]*np.sqrt(w)+x[-k:]*np.sqrt(1-w); return y
N=int(4.5*SR); t=np.arange(N)/SR; w=r.normal(size=N)
# high bypass fan: a hollow howl with a beating pair of tones on top
h=lambda q,b:sum(np.sin(2*np.pi*(q+d)*t+1.5*np.sin(2*np.pi*b*t))/(1+abs(d)*.1) for d in(-3.5,0,4))
save("a10_engine",loop(f(w,hi=260)*3+f(w,500,1600)*.9+.10*h(820,.5)+.07*h(1640,.5)+.05*h(2460,.7)+f(w,3000,7000)*.15))
save("b2_engine",loop(f(w,hi=130)*7+f(w,130,420)*2.0+f(w,420,900)*.35))
# 65 shots a second run together into one tearing note
N=int(2.5*SR); x=np.zeros(N+SR); shot_n=int(.10*SR); ts=np.arange(shot_n)/SR
for i in range(int(2.5*65)):
    k=int((i+r.normal()*.03)*SR/65) ; k=max(0,k); s=r.normal(size=shot_n); s=f(s,90,2600)*np.exp(-ts*75)*2.4+np.sin(2*np.pi*(65+60*np.exp(-ts*60))*ts)*np.exp(-ts*45)*1.5; x[k:k+shot_n]+=s*(1+.1*r.normal())
save("gau8",loop(x[int(.1*SR):N],.2),drive=2.2)
N=int(2.6*SR); t=np.arange(N)/SR; w=r.normal(size=N); e=f(w,60,700)*np.exp(-t*2.2)*1.4+f(w,hi=160)*np.exp(-t*1.6)*4
for d,g in((.31,.5),(.72,.3)): k=int(d*SR); e[k:]+=e[:-k]*g*.6
e[-4000:]*=np.linspace(1,0,4000); e[:900]*=np.linspace(0,1,900); save("gau8_end",e,.7)
