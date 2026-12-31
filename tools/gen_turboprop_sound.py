"""Four turboprops at work, four seconds that repeat without a seam: every frequency fits a whole number of times. The propellers are not quite in step, and that is the slow throb one knows them by."""
from soundlib import *
L_=4.0; t=T(L_); n=len(t); r=np.random.default_rng(95); y=np.zeros(n)
for e,(f0,g) in enumerate(((50.0,1.0),(50.5,.85),(49.75,.9),(50.25,.8))):                       # blades past the fuselage, one note for each engine
    for k in range(1,40):
        q=k*f0; w=g*(1.35 if k%2==0 else 1.0)/(1+(q/330)**1.55)*(q/(q+42)); y+=w*np.sin(2*np.pi*q*t+r.uniform(0,6.28)+.22*np.sin(2*np.pi*.25*r.integers(1,6)*t+r.uniform(0,6.28)))
def band(mid,wide):                                                                             # noise round one note, seamless because it is made of whole turns
    S=np.fft.rfft(r.normal(size=n)); F=np.fft.rfftfreq(n,1/SR); S*=np.exp(-((np.log2(np.maximum(F,1)/mid))/wide)**2); z=np.fft.irfft(S,n); return z/np.abs(z).max()
beat=.55+.45*np.abs(np.sin(np.pi*50*t))**2; whine=sum(a*np.sin(2*np.pi*q*t+.6*np.sin(2*np.pi*.5*t+a*9)) for q,a in((2150,.5),(2162,.4),(3225,.22),(4300,.10)))
y=np.tanh(1.5*y/np.abs(y).max())+.34*band(420,1.2)*beat+.13*band(2600,.9)*beat+.055*whine
y=np.tanh(y*1.25/np.abs(y).max()*1.2); y*=.86/np.abs(y).max(); wavfile.write("/tmp/s.wav",SR,(y*32767).astype(np.int16))
subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-ac","1","-c:a","libvorbis","-q:a","4",O+"turboprop_engine.ogg"],check=True)
