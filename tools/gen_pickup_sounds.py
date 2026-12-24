"""Petrol six, horn, car door, skidding tyres and the 12.7 mm gun, synthesised. Needs scipy and ffmpeg."""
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
def loop(x,n=6000): k=np.linspace(0,1,n); x=x.copy(); x[:n]=x[:n]*np.sqrt(k)+x[-n:]*np.sqrt(1-k); return x[:-n]
def keep(n,x,peak=.8):
    x=np.tanh(x/np.abs(x).max()*1.5); x*=peak/np.abs(x).max(); wavfile.write("/tmp/s.wav",SR,(x*32767).astype(np.int16)); subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-ac","1","-c:a","libvorbis","-q:a","4",O+n+".ogg"],check=True)
r=np.random.default_rng(9)
# engine at 2000 rpm: 100 firings a second, cylinders not quite alike, whole cycles so that the loop closes
s=2.0; t=T(s); F=100; cyl=1+.16*r.normal(size=6); ph=t*F; i=np.floor(ph).astype(int); u=ph-i
pulse=np.exp(-u*7)*np.sin(2*np.pi*u*1.0+.3)*cyl[i%6]
w=r.normal(size=t.size); x=f(pulse,hi=900)*2.2+f(pulse,700,2600)*.5+f(w,900,5000)*.10*(.6+.4*np.sin(2*np.pi*F*t))+np.sin(2*np.pi*50*t)*.25+.05*np.sin(2*np.pi*1150*t)
keep("pickup_engine",np.tile(x,3)[int(SR*s):int(SR*s*2)],.75)
t=T(1.0); h=sum(np.sign(np.sin(2*np.pi*q*t))*a for q,a in((400,.5),(500,.5))); save("car_horn",f(h,250,3200)*np.minimum(1,t*60)*np.minimum(1,(1-t)*30),.7)
t=T(.5); w=r.normal(size=t.size); save("car_door",f(w,hi=260)*np.exp(-t*26)*6+f(w,900,3200)*np.exp(-t*60)*1.2+np.where(t>.045,1,0)*f(w,1500,5000)*np.exp(-np.maximum(t-.045,0)*70)*.8+sweep(t,130,55,25)*np.exp(-t*20),.8)
t=T(2.2); w=r.normal(size=t.size); q=980+60*np.sin(2*np.pi*3*t)+f(w,hi=12)*900; x=np.sin(2*np.pi*np.cumsum(q)/SR)*.6+np.sin(2*np.pi*np.cumsum(q*1.51)/SR)*.3+f(w,700,2600)*.9; keep("tyre_skid",loop(x),.6)
t=T(.75); w=r.normal(size=t.size); save("hmg",f(w,1800)*np.exp(-t*90)*1.7+f(w,150,1500)*np.exp(-t*20)*1.6+f(w,hi=170)*np.exp(-t*9)*3+sweep(t,170,48,22)*np.exp(-t*13)*2,.95)
