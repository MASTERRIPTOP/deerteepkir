"""Synthesis helpers for the sound generators. Needs scipy and ffmpeg."""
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
