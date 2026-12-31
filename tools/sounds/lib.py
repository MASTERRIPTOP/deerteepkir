import os,subprocess,sys,numpy as np
from PIL import Image,ImageDraw
from scipy.signal import butter,sosfilt,sosfiltfilt,resample_poly,stft,fftconvolve
SR=48000; S=os.environ.get("SND","snd").rstrip("/")+"/"
def load(p,sr=SR,ch=1):
    """any file as one channel of floats"""
    if not p.startswith("/"): p=S+p
    r=subprocess.run(["ffmpeg","-v","error","-i",p,"-ac",str(ch),"-ar",str(sr),"-f","f32le","-"],capture_output=True)
    x=np.frombuffer(r.stdout,np.float32).copy()
    if ch>1: x=x.reshape(-1,ch)
    return x
def spec(x,sr=SR,W=360,H=170,lo=30,hi=20000,db=80):
    n=2048; hop=max(1,len(x)//W)
    if len(x)<n: x=np.pad(x,(0,n-len(x)))
    w=np.hanning(n); fr=np.arange(0,max(1,len(x)-n),hop)[:W]
    M=np.stack([np.abs(np.fft.rfft(x[i:i+n]*w)) for i in fr],1) if len(fr) else np.zeros((n//2+1,1))
    f=np.geomspace(lo,hi,H); k=f/(sr/2)*(n//2); a=np.floor(k).astype(int); b=np.minimum(a+1,n//2); t=(k-a)[:,None]; M=M[a]*(1-t)+M[b]*t
    D=20*np.log10(M+1e-9); D-=D.max(); D=np.clip(1+D/db,0,1)[::-1]
    c=np.stack([np.clip(D*2.2-.6,0,1),np.clip(D*1.9-.75,0,1)**1.2,np.clip(np.where(D<.5,D*1.6,1.6-D*1.4),0,1)],-1); im=np.zeros((H,W,3)); im[:,:c.shape[1]]=c; return (im*255).astype(np.uint8)
def wave(x,W=360,H=46):
    im=np.full((H,W,3),18,np.uint8); n=max(1,len(x)//W); m=np.abs(x).max()+1e-9
    for i in range(W):
        s=x[i*n:(i+1)*n]
        if len(s)==0: break
        a,b=int(H/2*(1-s.max()/m*.98)),int(H/2*(1-s.min()/m*.98)); im[a:b+1,i]=(120,210,150)
    return im
def sheet(items,out,cols=4,W=360,hi=20000):
    """items: (label, samples)"""
    T=[]
    for lab,x in items:
        if len(x)==0: x=np.zeros(4800)
        a=np.concatenate([np.full((14,W,3),40,np.uint8),spec(x,W=W,hi=hi),wave(x,W=W)],0); im=Image.fromarray(a); d=ImageDraw.Draw(im); pk=np.abs(x).max(); rms=np.sqrt((x**2).mean()); d.text((2,1),"%s  %.2fs pk%.2f rms%.0f"%(lab[:44],len(x)/SR,pk,20*np.log10(rms+1e-9)),fill=(255,255,160)); T.append(np.array(im))
    while len(T)%cols: T.append(np.zeros_like(T[0]))
    Image.fromarray(np.concatenate([np.concatenate([np.pad(q,((3,3),(3,3),(0,0))) for q in T[i:i+cols]],1) for i in range(0,len(T),cols)],0)).save(out,quality=88)
def bp(x,lo=None,hi=None,o=4,sr=SR,zero=False):
    s=butter(o,[lo,hi] if lo and hi else (lo or hi),"band" if lo and hi else "high" if lo else "low",fs=sr,output="sos"); return (sosfiltfilt if zero else sosfilt)(s,x)
def norm(x,p=.95): return x*(p/(np.abs(x).max()+1e-12))
def fade(x,a=.002,b=.02):
    x=x.copy(); n=int(a*SR); m=int(b*SR)
    if n: x[:n]*=np.linspace(0,1,n)
    if m: x[-m:]*=np.linspace(1,0,m)**1.5
    return x
def pitch(x,k):
    """played k times as fast"""
    n=int(len(x)/k); return np.interp(np.arange(n)*k,np.arange(len(x)),x).astype(np.float32) if k<=1 else np.interp(np.arange(n)*k,np.arange(len(x)),bp(x,hi=SR/2/k*.95)).astype(np.float32)
def mix(*p,n=None):
    """(samples, gain, seconds late) laid over one another"""
    L=n or max(int(q[2]*SR)+len(q[0]) for q in p); y=np.zeros(L)
    for x,g,t in p:
        i=int(t*SR); e=min(L,i+len(x)); y[i:e]+=x[:e-i]*g
    return y
def sat(x,k=1.5): return np.tanh(x*k)/np.tanh(k)
def tail(x,t0,t1):
    """dies away between t0 and t1"""
    t=np.arange(len(x))/SR; return x*np.clip((t1-t)/(t1-t0),0,1)**2
def onset(x,k=.2):
    m=np.abs(x).max(); i=np.argmax(np.abs(x)>m*k); return i
def cut(x,a,b=None): return x[int(a*SR):int(b*SR) if b else None]
