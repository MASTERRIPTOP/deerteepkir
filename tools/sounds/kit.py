from lib import *
import glob
OUT=S+"out/"; rng=np.random.default_rng(9160)
def src(p,k=1.,a=None,b=None,on=True,lead=.0015,hi_sr=True):
    """a recording from its first strong moment, played k times as fast; slowed down it is read at 96 kHz so that its highs stay"""
    q=glob.glob(S+p) or glob.glob(S+"oga/*/"+p); assert q,p
    if k<1 and hi_sr and p.startswith("sidekick"): x=load(q[0],int(SR/k)) if SR/k<=96000 else np.interp(np.arange(int(len(y:=load(q[0],96000))/(96000*k/SR)))*(96000*k/SR),np.arange(len(y)),y)
    else: x=load(q[0]); x=pitch(x,k) if k!=1 else x
    x=np.asarray(x,np.float64)
    if a is not None or b is not None: x=x[int((a or 0)*SR):int(b*SR) if b else None]
    if on: i=max(0,onset(x)-int(lead*SR)); x=x[i:]
    return x/ (np.abs(x).max()+1e-12)
def punch(x,d=4.,p=.95):
    """as loud as a loud thing: the first blow is held down, what follows comes up"""
    y=np.tanh(x/np.abs(x).max()*d); return y*(p/np.abs(y).max())
def env(n,a,d,s=0.,p=1.):
    t=np.arange(n)/SR; return np.minimum(1,t/max(a,1e-5))*np.exp(-(t/d)**p)*(1-s)+s*np.minimum(1,t/max(a,1e-5))
def thump(f0,f1,d,L=None,a=.0015,k=9.):
    """air that is pushed: a note that falls from f0 to f1 and dies in d seconds"""
    L=L or d*4; t=np.arange(int(L*SR))/SR; f=f1+(f0-f1)*np.exp(-t*k); return np.sin(2*np.pi*np.cumsum(f)/SR)*np.minimum(1,t/a)*np.exp(-t/d)
def noise(L,lo=None,hi=None,o=2):
    x=rng.normal(size=int(L*SR)); return norm(bp(x,lo,hi,o) if lo or hi else x,1.)
def ir(p="sidekick/gun/rifle/mosin-nagant-mid-shot1.flac",a=.055,b=3.2,k=1.):
    x=src(p,k); x=x[int(a*SR):int(b*SR)]; x=x*np.minimum(1,np.arange(len(x))/(.02*SR)); return x/np.sqrt((x**2).sum())
_IR={}
def outdoors(x,wet=.25,k=1.,L=3.,lo=60,hi=None):
    """the answer of the land: hills and a wood's edge, taken from what followed a real shot"""
    if k not in _IR: _IR[k]=ir(k=k)
    h=_IR[k][:int(L*SR)]; y=fftconvolve(np.r_[x,np.zeros(len(h))],h)[:len(x)+len(h)]; y=bp(y,lo,hi,2); y*=wet*np.abs(x).max()/(np.abs(y).max()+1e-9); y[:len(x)]+=x; return y
def far(x,m,wet=.8,k=.8,L=4.):
    """the same m metres away: what the air has eaten of it, and more land in it"""
    fc=max(180,5200/(1+m/140)); y=bp(bp(x,hi=fc,o=2),hi=fc*1.6,o=2); return outdoors(norm(y),wet,k,L,45,fc*1.5)
def end(x,L,r=.25): x=x[:int(L*SR)]; return tail(x,L*(1-r),L)
def seam(x,a,L,w=.08,find=.06):
    """a piece that goes round without a mark: its length is moved to where the end looks most like the beginning"""
    i=int(a*SR); n=int(w*SR); best=(-2,0); ref=x[i:i+n]; ref=ref-ref.mean(); er=np.sqrt((ref**2).sum())+1e-9
    lo,hi=int(L*(1-find)*SR),int(L*(1+find)*SR); hi=min(hi,len(x)-i-n-1)
    seg=x[i+lo:i+hi+n]; c=np.correlate(seg,ref,"valid"); e=np.sqrt(np.convolve(seg**2,np.ones(n),"valid"))+1e-9; r=c/(e*er); j=int(np.argmax(r)); M=lo+j
    y=x[i:i+M].copy(); t=np.linspace(0,1,n); q=r[j]
    if q>.55: y[:n]=x[i:i+n]*t+x[i+M:i+M+n]*(1-t)
    else: y[:n]=x[i:i+n]*np.sin(t*np.pi/2)+x[i+M:i+M+n]*np.cos(t*np.pi/2)
    return y,q
def level(y,win=.35,k=.8):
    """evens out the swells of a recording so that a loop does not breathe"""
    n=int(win*SR); e=np.sqrt(np.convolve(np.r_[y[-n:]**2,y**2,y[:n]**2],np.ones(n)/n,"same")[n:-n])+1e-9; g=(np.median(e)/e)**k; return y*g
def loud(y,db=-14.,pk=.92):
    y=y-y.mean(); r=np.sqrt((y**2).mean()); y=y*(10**(db/20)/r); m=np.abs(y).max()
    if m>pk: y=np.where(np.abs(y)>pk*.6,np.sign(y)*(pk*.6+(pk*.4)*np.tanh((np.abs(y)-pk*.6)/(pk*.4))),y)
    return y
import tempfile
def put(name,x,q=4,sr=48000):
    x=np.asarray(x,np.float32); assert np.isfinite(x).all(),name; assert np.abs(x).max()<=1.0,(name,np.abs(x).max())
    os.makedirs(os.path.dirname(OUT+name) or ".",exist_ok=True); r=subprocess.run(["ffmpeg","-y","-v","error","-f","f32le","-ar",str(SR),"-ac","1","-i","-","-ar",str(sr),"-map_metadata","-1","-c:a","libvorbis","-q:a",str(q),OUT+name+".ogg"],input=x.tobytes(),capture_output=True); assert r.returncode==0,r.stderr
    return name
