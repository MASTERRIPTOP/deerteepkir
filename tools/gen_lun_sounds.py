"""Eight turbojets, water under the hull, a Moskit leaving its container. Synthesised. Needs scipy and ffmpeg."""
from soundlib import *
r=np.random.default_rng(903)
def loop(x,n):                                   # crossfade the tail into the head: no click
    k=np.linspace(0,1,n); y=x[:-n].copy(); y[:n]=x[:n]*np.sqrt(k)+x[-n:]*np.sqrt(1-k); return y
def keep(n,x,peak=.9): x=x*peak/np.abs(x).max(); wavfile.write("/tmp/s.wav",SR,(x*32767).astype(np.int16)); subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-ac","1","-c:a","libvorbis","-q:a","4",O+n+".ogg"],check=True)
t=T(6); w=r.normal(size=t.size)
x=f(w,hi=110)*5+f(w,110,700)*1.6*(1+.25*np.sin(2*np.pi*.7*t))+f(w,900,3800)*.30
for k,q in enumerate((612,619,627,633,641,646,652,660)): x+=.045*np.sin(2*np.pi*q*t+1.5*np.sin(2*np.pi*(.2+.07*k)*t))+.02*np.sin(2*np.pi*q*3.01*t)
keep("lun_engine",loop(np.tanh(x/np.abs(x).max()*1.8),SR//2))
t=T(5); w=r.normal(size=t.size); a=1+.45*f(r.normal(size=t.size),hi=3)/.004*.004/np.abs(f(r.normal(size=t.size),hi=3)).max()
x=(f(w,250,2600)*1.2+f(w,2600,9000)*.5+f(w,hi=160)*2.2)*(1+.35*np.sin(2*np.pi*1.3*t)*np.sin(2*np.pi*.4*t))*a
keep("lun_water",loop(x,SR//2),.8)
t=T(4.6); w=r.normal(size=t.size); on=np.clip((t-.16)/.05,0,1)
x=f(w,1500)*np.exp(-t*30)*1.3+sweep(t,140,42,10)*np.exp(-t*7)*2+on*(f(w,hi=170)*5*np.exp(-t*.85)+f(w,170,2200)*1.7*np.exp(-t*1.1)+f(w,2500,8000)*.6*np.exp(-t*1.9))*(1+.2*np.sign(np.sin(2*np.pi*41*t)))
save("moskit",x)
