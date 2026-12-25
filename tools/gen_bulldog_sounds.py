"""The shot of the 40 mm launcher (a hollow thump, not a crack) and a grenade going into its chamber, synthesised. Needs scipy and ffmpeg."""
import os,subprocess,numpy as np
from scipy.signal import butter,sosfilt
from scipy.io import wavfile
SR=44100; r=np.random.default_rng(630); O=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/sounds/")
T=lambda s:np.arange(int(s*SR))/SR
def f(x,lo=None,hi=None): return sosfilt(butter(3,[lo,hi] if lo and hi else (lo or hi),"band" if lo and hi else "high" if lo else "low",fs=SR,output="sos"),x)
def sweep(t,a,b,k): return np.sin(2*np.pi*np.cumsum(b+(a-b)*np.exp(-t*k))/SR)
def put(x,at,y): i=int(at*SR); n=min(len(y),len(x)-i); x[i:i+n]+=y[:n]
def save(n,x,peak=.95):
    x=np.tanh(x/np.abs(x).max()*1.5); x*=peak/np.abs(x).max(); x[-1500:]*=np.linspace(1,0,1500); wavfile.write("/tmp/s.wav",SR,(x*32767).astype(np.int16))
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-ac","1","-c:a","libvorbis","-q:a","4",O+n+".ogg"],check=True)
def tick(fr,dur=.05,k=90): t=T(dur); return (np.sin(2*np.pi*fr*t)+.5*np.sin(2*np.pi*fr*1.52*t))*np.exp(-t*k)+f(r.normal(size=len(t)),3000)*np.exp(-t*260)*.8
# the shot: the hammer, the low-pressure charge in a wide tube, the cylinder turning on
t=T(.85); x=np.zeros(len(t))
x+=sweep(t,250,58,26)*np.exp(-t*11)*1.25
x+=f(r.normal(size=len(t)),None,900)*np.exp(-t*34)*1.3
x+=np.sin(2*np.pi*392*t)*np.exp(-t*20)*.38+np.sin(2*np.pi*612*t)*np.exp(-t*30)*.2     # the tube rings
x+=f(r.normal(size=len(t)),200,2400)*np.exp(-t*7)*.10*(t>.03)                           # what comes back from the ground
put(x,0,tick(2100,.03,220)*.5); put(x,.20,tick(1650,.05,120)*.28); put(x,.235,tick(2400,.04,160)*.2)
save("bulldog_shot",x)
# a grenade into its chamber: it slides in over the rifling and seats with a click
t=T(.36); x=np.zeros(len(t))
s=T(.15); put(x,.0,f(r.normal(size=len(s)),1500,5200)*np.sin(np.pi*s/.15)**2*.35*(1+.5*np.sin(2*np.pi*46*s)))
put(x,.15,tick(1250,.07,75)*.9); put(x,.165,sweep(T(.06),300,120,60)*np.exp(-T(.06)*55)*.6); put(x,.25,tick(2900,.04,170)*.42)
save("bulldog_load",x,.8)
