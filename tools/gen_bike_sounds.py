"""Three small engines, two seconds each that repeat without a seam: a single with four strokes, a child's two-stroke, an electric motor. Played slower they idle, faster they howl."""
from soundlib import *
def save(name,x,peak):                                      # without the fade of soundlib: the end runs on into the beginning
    x=x/np.abs(x).max()*peak; wavfile.write("/tmp/s.wav",SR,(x*32767).astype(np.int16)); subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-ac","1","-c:a","libvorbis","-q:a","4",O+name+".ogg"],check=True)
L_=2.0; t=T(L_); n=len(t); F_=np.fft.rfftfreq(n,1/SR)
def ring(x,f,q):
    """What a pipe does to a pop: a resonance at f, all round the loop."""
    H=1/(1+1j*q*(F_/f-f/np.maximum(F_,1e-6))); H[0]=0; return np.fft.irfft(np.fft.rfft(x)*H,n)
def low(x,f,k=2): return np.fft.irfft(np.fft.rfft(x)/(1+(F_/f)**(2*k))**.5,n)
def high(x,f,k=2): return np.fft.irfft(np.fft.rfft(x)*(F_/f)**k/(1+(F_/f)**(2*k))**.5,n)
def pops(F,seed,wild,sharp,skip=0.):
    """F strokes a second, no two alike."""
    r=np.random.default_rng(seed); m=int(round(F*L_)); x=np.zeros(n); w=r.normal(size=n)
    for i in range(m):
        a=(i+r.normal(0,wild*.05))/m*n; k=(np.arange(n)-a)%n/SR; g=1+wild*r.normal(); g*=(1-skip) if i%2 else 1; x+=g*np.exp(-k*sharp)*(np.sin(2*np.pi*k*sharp*.32)+.35*w*np.exp(-k*sharp*1.6))*(k<.08)
    return x
# four strokes, 36 pops a second: a dry crack in the open pipe, the pot knocks between them
p=pops(36,4,.10,210); r=np.random.default_rng(7); w=r.normal(size=n)
y=1.0*ring(p,118,1.6)+.95*ring(p,265,2.2)+.62*ring(p,610,2.6)+.30*ring(p,1500,2.0); tick=pops(72,9,.25,900); y=y/np.abs(y).max()+.10*high(tick,1800)/np.abs(high(tick,1800)).max()+.05*high(w,1500)*(.4+.6*low(np.abs(p),60)/np.abs(low(np.abs(p),60)).max())
save("bike_engine",np.tanh(1.9*y),.85)
# two strokes, 92 a second: a tin bee, every other one a little weaker
p=pops(92,11,.16,520,.22); w=np.random.default_rng(13).normal(size=n); y=.8*ring(p,230,1.8)+1.0*ring(p,690,3.0)+.75*ring(p,1450,2.6)+.35*ring(p,3100,2.2); y=y/np.abs(y).max()+.045*high(w,2200)
save("bike_two",np.tanh(1.7*y),.8)
# a motor: field and gears whine, the chain runs under it
f=lambda q:round(q*L_)/L_
y=sum(a*np.sin(2*np.pi*f(q)*t+ph+.25*np.sin(2*np.pi*f(6)*t)) for q,a,ph in((410,.55,0),(820,.34,1.),(1230,.30,2.),(1231,.18,.4),(2460,.10,1.7),(3280,.05,.3))); w=np.random.default_rng(17).normal(size=n); y+=.35*ring(w,900,1.2)/np.abs(ring(w,900,1.2)).max()*(.7+.3*np.sin(2*np.pi*f(31)*t))
save("bike_electric",y,.55)
