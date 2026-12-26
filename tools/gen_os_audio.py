"""What the stations play before the user puts in his own songs: three instrumentals, the buzzer, a beacon; and the noises of the computer. Everything is synthesized here."""
from soundlib import *
from scipy.signal import sosfilt,butter
import json
OUT=os.path.join(O,"../os/radio/"); os.makedirs(OUT,exist_ok=True)
G=np.random.default_rng(77)
hz=lambda n:440*2**((n-69)/12)
def env(n,a,d,s=0.,r=.02):
    t=np.arange(n)/SR; e=np.minimum(1,t/max(a,1e-4))*(s+(1-s)*np.exp(-t/d)); k=min(n,int(r*SR)); e[-k:]*=np.linspace(1,0,k); return e
def saw(fr,n,ph=0.): p=(np.arange(n)*fr/SR+ph)%1; dt=fr/SR; y=2*p-1; i=p<dt; q=p[i]/dt; y[i]-=q+q-q*q-1; i=p>1-dt; q=(p[i]-1)/dt; y[i]-=q*q+q+q+1; return y
def sq(fr,n): return (saw(fr,n)-saw(fr,n,.5))*.5
class Tape:
    def __init__(s,sec): s.l=np.zeros(int(sec*SR)); s.r=np.zeros(int(sec*SR))
    def add(s,t,x,g=1.,pan=0.):
        i=int(t*SR); 
        if i>=len(s.l): return
        x=x[:len(s.l)-i]; s.l[i:i+len(x)]+=x*g*np.sqrt((1-pan)/2)*1.41; s.r[i:i+len(x)]+=x*g*np.sqrt((1+pan)/2)*1.41
def echo(x,d,k,n=4):
    y=x.copy(); q=int(d*SR)
    for i in range(1,n+1): y[q*i:]+=x[:-q*i]*k**i
    return y
def hall(x,s=1.6,m=.22,seed=1):
    n=int(s*SR); r=np.random.default_rng(seed).normal(size=n)*np.exp(-np.arange(n)/SR*4.2/s); r=f(r,250,5200); N=1<<int(np.ceil(np.log2(len(x)+n))); w=np.fft.irfft(np.fft.rfft(x,N)*np.fft.rfft(r,N),N)[:len(x)]; return x+w/np.abs(w).max()*np.abs(x).max()*m
def kick(): t=T(.32); return np.sin(2*np.pi*np.cumsum(46+130*np.exp(-t*34))/SR)*np.exp(-t*9)+.3*f(G.normal(size=len(t)),1500)*np.exp(-t*190)
def snare(): t=T(.26); return .8*f(G.normal(size=len(t)),900,9000)*np.exp(-t*17)+.6*np.sin(2*np.pi*186*t)*np.exp(-t*26)
def hat(o=0): t=T(.05+.2*o); return f(G.normal(size=len(t)),7000)*np.exp(-t*(70-52*o))
def tom(fr): t=T(.4); return np.sin(2*np.pi*np.cumsum(fr*(1+.6*np.exp(-t*20)))/SR)*np.exp(-t*8)
def pad(ns,n,cut=1400):
    y=0
    for k in ns:
        for d in (-.09,.0,.11): y=y+saw(hz(k+d),n,G.random())
    return f(y,120,cut)*env(n,.5,30,.9,.6)/len(ns)/2
def out(n,t,q="3",peak=.9):
    a=np.stack([hall(t.l,seed=1),hall(t.r,seed=2)],1); k=int(1.2*SR); a[-k:]*=np.linspace(1,0,k)[:,None]; a[:400]*=np.linspace(0,1,400)[:,None]
    a=np.tanh(a/np.percentile(np.abs(a),99.7)*1.1); a*=peak/np.abs(a).max(); wavfile.write("/tmp/s.wav",SR,(a*32767).astype(np.int16))
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-c:a","libvorbis","-q:a",q,OUT+n+".ogg"],check=True); return int(len(a)*1000/SR)
def drums(tp,bars,beat,t0=0,style="rock",g=1.):
    K,S,H,Q=kick(),snare(),hat(),hat(1)
    for b in range(bars):
        for i in range(16):
            t=t0+(b*4+i/4)*beat
            if style=="rock":
                if i in (0,6,8) or (b%4==3 and i==14): tp.add(t,K,.95*g)
                if i in (4,12) or (b%4==3 and i in (13,15)): tp.add(t,S,.6*g)
                if i%2==0: tp.add(t,Q if i==14 else H,.17*g,.35)
                elif G.random()<.35: tp.add(t,H,.08*g,.35)
            elif style=="march":
                if i in (0,8): tp.add(t,K,.95*g)
                if i in (4,12): tp.add(t,S,.62*g)
                if i in (6,7,10,14,15): tp.add(t,S,(.14+.12*(i%2==0))*g,.2)
            else:
                if i%4==0: tp.add(t,K,.9*g)
                if i%4==2: tp.add(t,Q,.13*g,-.3)
                if i in (4,12): tp.add(t,S,.42*g)
                if i%2: tp.add(t,H,.08*g,.4)
def song1():
    """Night watch: slow, minor, a riff of the guitar under a wide sky."""
    beat=60/88; bars=32; tp=Tape(bars*4*beat+2.5); ch=[(45,(57,60,64)),(41,(53,57,60)),(48,(55,60,64)),(43,(55,59,62))]
    for b in range(bars):
        r,c=ch[b//2%4]; n=int(4*beat*SR); t=b*4*beat; tp.add(t,pad([x for x in c],n+int(.4*SR),900+25*b),.55)
        if b>=4:
            for i in range(8): m=int(beat/2*SR*.92); tp.add(t+i*beat/2,f(np.tanh((saw(hz(r-12),m)+.6*sq(hz(r-12),m))*1.4),40,520+300*(i%4==0))*env(m,.004,.25,.4),.62)
        if b>=8:
            for i,k in enumerate((0,7,12,7,10,7,12,15)): m=int(beat/2*SR); x=f(np.tanh((saw(hz(r+k),m)+saw(hz(r+k+.07),m)+saw(hz(r+k+7),m)*.7)*2.4),180,2600)*env(m,.004,.32,.15); tp.add(t+i*beat/2,x,.20,-.4 if i%2 else .4)
        if b>=16:
            mel=[(0,69,1.5),(1.5,72,.5),(2,71,1),(3,67,1),(4,69,2.5),(6.5,64,.5),(7,67,1)] if b%4==0 else [(0,72,1.5),(1.5,74,.5),(2,76,1.5),(3.5,74,.5),(4,71,3)] if b%4==2 else []
            for q,k,l in mel: m=int(l*beat*SR*1.1); v=np.arange(m)/SR; x=np.sin(2*np.pi*np.cumsum(hz(k)*(1+.006*np.sin(2*np.pi*5.2*v)*np.minimum(1,v*2)))/SR); x=f(np.tanh(x*2.2+.5*saw(hz(k),m)),200,3400)*env(m,.03,2.4,.5,.12); tp.add(t+q*beat,echo(np.pad(x,(0,int(1.6*SR))),beat*.75,.36),.24,.1)
    drums(tp,bars-6,beat,4*4*beat); return out("night_watch",tp)
def song2():
    """The column: a march of drums, low brass and a bright answer above it."""
    beat=60/112; bars=36; tp=Tape(bars*4*beat+2.2); ch=[(38,(62,65,69)),(38,(62,65,69)),(34,(58,62,65)),(36,(60,64,67)),(38,(62,65,69)),(43,(58,62,67)),(45,(57,61,64)),(38,(62,65,69))]
    def brass(k,l,b=1.): m=int(l*beat*SR); y=sum(saw(hz(k+d),m,G.random()) for d in (-.05,.0,.06)); t=np.arange(m)/SR; lo=f(y,60,700); hi=f(y,60,2600*b); w=np.minimum(1,t*9)*np.exp(-t*.7); return (lo*(1-w)+hi*w)*env(m,.03,3,.55,.07)
    for b in range(bars):
        r,c=ch[b%8]; t=b*4*beat
        for q in (0,1,2,3): tp.add(t+q*beat,brass(r if q%2==0 else r+7,.55),.34)
        if b>=4:
            for q in (1,3): 
                for k in c: tp.add(t+q*beat,brass(k-12,.4),.12,.25)
        if b>=8 and b%2==0:
            mel={0:[(0,74,1),(1,69,.5),(1.5,74,.5),(2,77,1.5),(3.5,76,.5),(4,74,1),(5,72,1),(6,74,2)],2:[(0,70,1),(1,74,1),(2,77,1.5),(3.5,79,.5),(4,76,2),(6,72,2)],4:[(0,74,1),(1,77,1),(2,81,2),(4,79,1),(5,77,.5),(5.5,76,.5),(6,74,2)],6:[(0,73,1),(1,76,1),(2,79,1),(3,76,1),(4,74,3.5)]}[b%8]
            for q,k,l in mel: tp.add(t+q*beat,brass(k-(0 if b>=24 else 12),l*.95,1.3),.32,-.12); b>=16 and tp.add(t+q*beat,brass(k-5-12,l*.95,1.),.17,.2)
        if b%8==7: 
            for i in range(4): tp.add(t+(3+i/4)*beat,tom(150-i*18),.5,i*.3-.45)
    drums(tp,bars,beat,0,"march"); return out("the_column",tp)
def song3():
    """Radar room: fast arpeggios of an old synthesizer."""
    beat=60/124; bars=44; tp=Tape(bars*4*beat+2.2); ch=[(40,(64,67,71,76)),(36,(64,67,72,76)),(43,(62,67,71,74)),(38,(62,66,69,74))]
    for b in range(bars):
        r,c=ch[b//2%4]; t=b*4*beat
        for i in range(16):
            m=int(beat/4*SR*1.6); k=c[(0,1,2,3,2,1,3,2)[i%8]]+(12 if i%5==0 else 0); x=f(sq(hz(k),m),200,1200+2600*(.5-.5*np.cos(b/8*2*np.pi)))*env(m,.003,.11); tp.add(t+i*beat/4,x,.26,np.sin(i*1.3+b)*.6)
            if b>=4: m=int(beat/4*SR*.9); tp.add(t+i*beat/4,f(saw(hz(r-12+(12 if i%4==2 else 0)),m),40,640)*env(m,.003,.12,.2),.58)
        if b>=8: tp.add(t,pad(c[:3],int(4.2*beat*SR),1500),.34)
        if b>=16 and b%4==0:
            for q,k,l in [(0,83,3),(3,81,1),(4,79,3),(7,78,1),(8,79,2),(10,76,2),(12,74,4)]: m=int(l*beat*SR); v=np.arange(m)/SR; x=f(sq(hz(k),m)*.5+saw(hz(k+.06),m)*.5,300,3800)*env(m,.02,1.6,.4,.1); tp.add(t+q*beat,echo(np.pad(x,(0,SR)),beat*.75,.4),.17)
    drums(tp,bars-6,beat,4*4*beat,"disco"); return out("radar_room",tp)
def buzzer():
    """In the manner of the station on 4625 kHz: a hoarse buzz every other second, now and then a line of morse."""
    n=60; t=T(n); y=np.zeros_like(t)
    for s in np.arange(0,44,2.35): i=int(s*SR); m=int(1.22*SR); q=np.arange(m)/SR; x=np.tanh((sq(126.5,m)+.7*saw(252.4,m)+.3*sq(505,m))*1.6)*(1+.18*np.sin(2*np.pi*21*q))*env(m,.03,9,.9,.06); y[i:i+m]+=x
    M=dict(zip("ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789",".- -... -.-. -.. . ..-. --. .... .. .--- -.- .-.. -- -. --- .--. --.- .-. ... - ..- ...- .-- -..- -.-- --.. ----- .---- ..--- ...-- ....- ..... -.... --... ---.. ----.".split())); p=46.; u=.075
    for ch in "MONOLITH 4625":
        if ch==" ": p+=u*5; continue
        for c in M[ch]: m=int(u*(3 if c=="-" else 1)*SR); i=int(p*SR); q=np.arange(m)/SR; y[i:i+m]+=1.1*np.sin(2*np.pi*812*q)*env(m,.004,9,1,.005); p+=u*(4 if c=="-" else 2)
        p+=u*2
    s=f(G.normal(size=len(t)),300,3000)*(.16+.06*np.sin(2*np.pi*.13*t)); y=f(y*(.85+.15*np.sin(2*np.pi*.09*t)),320,2700)+s*2.2; y=np.tanh(y/np.abs(y).max()*2)*.8
    wavfile.write("/tmp/s.wav",SR,(y*32767).astype(np.int16)); subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-ac","1","-ar","22050","-c:a","libvorbis","-q:a","2",OUT+"buzzer.ogg"],check=True); return int(n*1000)
def noises():
    t=T(.16); save("os_note",(np.sin(2*np.pi*1318*t)*(t<.07)+np.sin(2*np.pi*1760*t)*(t>=.07))*np.exp(-((t%.07)*14)),.55)
    t=T(.34); save("os_open",np.sin(2*np.pi*np.cumsum(420+900*np.minimum(1,t/.16))/SR)*np.exp(-t*9)+.3*np.sin(2*np.pi*2640*t)*np.exp(-t*24),.5)
    t=T(.05); save("os_shutter",f(G.normal(size=int(.13*SR)),1200,8000)*np.exp(-(np.arange(int(.13*SR))/SR%.07)*90),.6)
    t=T(1.25); m=f(G.normal(size=len(t)),60,900)*(.35+.25*np.sin(2*np.pi*31*t))*np.minimum(1,t*12)*np.clip((1.05-t)*9,0,1); h=np.sin(2*np.pi*(92+18*t)*t)*.25*np.minimum(1,t*8)*np.clip((1.05-t)*9,0,1); k=np.maximum(0,t-1.02); m+=h+(t>1.02)*(np.sin(2*np.pi*74*k)*np.exp(-k*26)*1.3+f(G.normal(size=len(t)),300,3000)*np.exp(-k*60)*.8); m+=f(G.normal(size=len(t)),800,4000)*np.exp(-t*70)*.8; save("gate",m,.8)
    t=T(1.5); b=np.sin(2*np.pi*np.cumsum(58+150*np.exp(-t*30))/SR)*np.exp(-t*7)*1.2+f(G.normal(size=len(t)),80,1400)*np.exp(-t*16)+.35*np.sin(2*np.pi*640*t)*np.exp(-t*13)+.25*np.sin(2*np.pi*1130*t)*np.exp(-t*18); b+=.22*f(G.normal(size=len(t)),60,500)*np.exp(-t*2.6); save("mortar",np.tanh(b*1.5),.95)
    subprocess.run(["ffmpeg","-y","-loglevel","error","-f","lavfi","-i","anullsrc=r=44100:cl=mono","-t","0.5","-c:a","libvorbis",O+"os_stream.ogg"],check=True)
if __name__=="__main__":
    a,b,c,z=song1(),song2(),song3(),buzzer(); noises(); D=os.path.join(O,"../../../data/monolith_f35b/stations.txt")
    tv=os.path.join(O,"../os/tv/monolith.avi"); ms=0
    if os.path.exists(tv): h=open(tv,"rb").read(200); i=h.index(b"avih"); ms=int.from_bytes(h[i+8:i+12],"little")*int.from_bytes(h[i+24:i+28],"little")//1000
    open(D,"w").write("# written by tools/gen_os_audio.py\nradio monolith 101.7 Монолит FM|Monolith FM\n- Ночной дозор|Night watch night_watch.ogg %d\n- Колонна|The column the_column.ogg %d\n- Радарный пост|Radar room radar_room.ogg %d\nradio buzzer 92.4 Жужжалка 4625|The Buzzer 4625\n- УВБ-76|UVB-76 buzzer.ogg %d\n"%(a,b,c,z)+("tv monolith_tv 101.7 МОНОЛИТ ТВ|MONOLITH TV\n- Техника МОНОЛИТ|The machines monolith.avi %d\n"%ms if ms else ""))
    print(open(D).read())
