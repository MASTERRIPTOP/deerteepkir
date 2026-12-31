from kit import *
E="esc50/audio/"
def ring(L,S_,seed=1):
    """noise that goes round without a seam: made of whole turns, with the spectrum S_(f) in amplitude"""
    n=int(L*SR); f=np.fft.rfftfreq(n,1/SR); r=np.random.default_rng(seed); X=np.maximum(S_(np.maximum(f,1.)),0)*np.exp(1j*r.uniform(0,2*np.pi,len(f)))*r.rayleigh(1,len(f)); X[0]=0; y=np.fft.irfft(X,n); return y/ y.std()
def slow(L,lo,hi,depth,seed=2):
    """a swell in dB that also goes round"""
    x=ring(L,lambda f:((f>=lo)&(f<=hi))*1.,seed); return 10**(np.clip(x,-2.2,2.2)*depth/20)
def steep(x,b,k=6):
    """a loud wave overtakes itself: its fronts grow steep and it tears, as the noise behind a burner does"""
    n=len(x); t=np.arange(n,dtype=float)
    for _ in range(k): x=np.interp((t-b*x)%n,np.arange(n+1),np.r_[x,x[0]])
    return x
def tone(L,f,a=1.,wob=0.,rate=3.,seed=3):
    """one note, a whole number of turns, that wanders a little"""
    n=int(L*SR); f=round(f*L)/L; t=np.arange(n)/SR; w=ring(L,lambda q:((q>.2)&(q<rate))*1.,seed)*wob if wob else 0; ph=np.cumsum(w)/SR*f if wob else 0; ph=ph-t/L*ph[-1] if wob else 0; return a*np.sin(2*np.pi*(f*t+ph))
def bell(f,m,w): return np.exp(-(np.log2(f/m)/w)**2)
def jet(L,peak,up=1.4,down=1.05,tear=0.,seed=1,floor=0.):
    y=ring(L,lambda f:1/((peak/f)**up+(f/peak)**down)*(f>22),seed)
    if tear: y=steep(y,tear*SR/1000/6/2.4)
    return y/ y.std()
def flat(x,f0,w=.22,to=None):
    """an engine that slowed down while it was recorded, brought back to one speed"""
    from scipy.signal import hilbert
    b=bp(x,f0*(1-w),f0*(1+w),3,zero=True); ph=np.unwrap(np.angle(hilbert(b))); ph=np.maximum.accumulate(ph); n=int(.02*SR); ph=np.convolve(np.r_[np.full(n,ph[0]),ph,np.full(n,ph[-1])],np.ones(n)/n,"same")[n:-n]; T_=np.arange(ph[n],ph[-n],2*np.pi*(to or f0)/SR); return np.interp(np.interp(T_,ph,np.arange(len(x))),np.arange(len(x)),x)
def rd(p,k=1.): return src(p,k,on=False)
def slap(x,k=.7,a=.004,b=.09):
    """the edges of a beat brought out"""
    from scipy.signal import lfilter
    e=np.abs(x); f=lfilter([1-np.exp(-1/(SR*a))],[1,-np.exp(-1/(SR*a))],np.r_[e,e])[len(e):]; s=lfilter([1-np.exp(-1/(SR*b))],[1,-np.exp(-1/(SR*b))],np.r_[e,e])[len(e):]; return x*np.clip((f/(s+1e-6)),.25,4)**k
def go(x,a,L,db=-14,w=.08,find=.05,lev=.8):
    y,q=seam(x,a,L,w,find); y=level(y,.35,lev) if lev else y; return loud(y,db),q
if __name__=="__main__":
    J={}; Q={}
    # ---- jets
    L=5.; g=slow(L,.3,7,1.3,11); J["f35b_engine"]=loud((1.*jet(L,310,1.3,1.0,.55,21)*g+.30*ring(L,lambda f:bell(f,2900,.55),22)*slow(L,.5,9,1.5,23)+tone(L,2870,.10,.004,4,24)+tone(L,2870*1.032,.05,.004,4,25)+tone(L,5740,.04,.004,4,26)),-13)
    J["su57_engine"]=loud(1.*jet(L,240,1.25,.95,.75,31)*slow(L,.3,8,1.7,32)+.26*ring(L,lambda f:bell(f,2500,.6),33)*slow(L,.5,9,1.6,34)+tone(L,2380,.09,.004,4,35)+tone(L,2426,.09,.004,4,36)+tone(L,4806,.03,.004,4,37),-13)
    J["a10_engine"]=loud(.62*jet(L,420,1.2,1.2,0,41)*slow(L,.3,6,1.2,42)+.45*ring(L,lambda f:bell(f,1750,.35),43)*slow(L,.8,6,2.4,44)+tone(L,1740,.42,.006,5,45)+tone(L,1782,.30,.006,5,46)+tone(L,3480,.14,.006,5,47)+tone(L,870,.12,.006,5,48),-14)
    J["b2_engine"]=loud(1.*jet(L,130,1.2,1.35,.2,51)*slow(L,.2,3,1.6,52)+.16*ring(L,lambda f:bell(f,950,.7),53)+.05*ring(L,lambda f:bell(f,3000,.5),54),-13)
    J["lun_engine"]=loud(1.*jet(L,150,1.15,.95,.6,61)*slow(L,.3,6,1.8,62)+.22*ring(L,lambda f:bell(f,2100,.5),63)+tone(L,2010,.05,.004,4,64)+tone(L,2044,.05,.004,4,65)+tone(L,1975,.05,.004,4,66),-13)
    J["f35b_afterburner"]=loud(steep(1.*jet(L,150,1.2,.92,1.15,71)*slow(L,.4,12,2.2,72),.35*SR/1000/6)+.20*ring(L,lambda f:bell(f,1500,1.3),73)*slow(L,6,30,3.0,74),-12)
    J["jet_idle"]=loud(.34*ring(L,lambda f:bell(f,1900,1.3),81)*slow(L,.4,5,1.0,82)+.30*jet(L,260,1.2,1.2,0,83)+tone(L,1890,.20,.003,3,84)+tone(L,3160,.26,.003,3,85)+tone(L,3208,.13,.003,3,86)+tone(L,6320,.09,.003,3,87)+tone(L,945,.07,.003,3,88),-16)
    J["f35b_liftfan"]=loud(.95*jet(L,240,1.1,.95,.5,91)*slow(L,.5,14,2.0,92)+sum(tone(L,790*k,.34/k**.8,.004,5,93+k) for k in(1,2,3,4,5))+.35*ring(L,lambda f:bell(f,1300,.9),99)*slow(L,8,40,2.5,98),-13)
    J["jet_cockpit"]=loud(.8*ring(L,lambda f:1/((180/f)**1.2+(f/180)**1.55)*(f>35),101)*slow(L,.2,2,1.0,102)+.22*ring(L,lambda f:bell(f,2600,1.2),103)+tone(L,400,.035)+tone(L,800,.02)+tone(L,2870,.03,.003,3,104),-18)
    # from afar: the land and the air have taken all but the roll of it, and it swells and sinks as the wind will have it
    fly=rd(E+"5-215447-A-47.wav",.72); L=7.; a=jet(L,140,1.3,1.7,.5,111)*slow(L,.25,2.2,4.2,112)*slow(L,3,9,1.8,113); q=np.resize(level(bp(fly,60,1500,2),.5,1.),len(a)); q,_=seam(np.r_[q,q],.1,L,.3,.0); q=np.resize(q,len(a)); J["jet_far"]=loud(a+.55*q/q.std()*slow(L,.3,2,3.,114),-13)
    # ---- blades
    r1=rd(E+"4-175000-B-40.wav",1.29); r2=rd("helicopter-sfx/heli_0.ogg",1.356); r2=r2[int(9.0*SR):int(13.6*SR)]; r1=r1[:int(3.75*SR)]; n=min(len(r1),len(r2)); c=np.correlate(np.abs(bp(r2,60,900))[:n],np.abs(bp(r1,60,900))[:SR],"valid"); k=int(np.argmax(c[:int(SR/16)])); r2=r2[k:]; n=min(len(r1),len(r2)); mixd=slap(level(r1[:n],.4,.7),.55)/r1[:n].std()+.55*bp(r2[:n],90,None,1)/r2[:n].std(); J["heli_rotor"],Q["heli_rotor"]=go(mixd,.12,2.9,-13,.06,.05,.6)
    r3=rd(E+"3-150979-B-40.wav",.82); r3=level(bp(r3,28,700,2),.5,1.); J["heli_far"],Q["heli_far"]=go(slap(r3,.5),.2,4.2,-13,.09,.05,.8)
    L=4.; J["heli_turbine"]=loud(.5*ring(L,lambda f:bell(f,2600,.9),121)*slow(L,.5,9,1.2,122)+tone(L,3010,.36,.0025,3,123)+tone(L,3055,.2,.0025,3,124)+tone(L,6020,.13,.0025,3,125)+tone(L,1505,.14,.0025,3,126)+tone(L,623,.16,.0025,3,127)+tone(L,1246,.08,.0025,3,128)+.25*jet(L,300,1.2,1.2,0,129),-16)
    # ---- diesels: a lorry's six cylinders as they were recorded, slowed until they are a tank's twelve
    d1=rd(E+"5-243783-A-44.wav",.80); d2=rd(E+"5-243773-B-44.wav",.62); d3=rd(E+"3-128160-A-44.wav",.62); n=min(len(d1),len(d2),len(d3)); m=.9*level(d1[:n],.4,1)/d1[:n].std()+.95*bp(level(d2[:n],.4,1),30,1400,1)/d2[:n].std()+.35*bp(d3[:n],500,None,1)/d3[:n].std(); t=np.arange(n)/SR; f0=29.; ex=sum((1.0 if k%6==0 else .42 if k%3==0 else .2)/(1+(k*f0/2/150)**1.4)*np.sin(2*np.pi*k*f0/2*t+k*1.7) for k in range(1,60)); m=steep(np.r_[m+.75*ex/ex.std()],.18*SR/1000/6); m=m+.05*np.sin(2*np.pi*2310*t+3*np.sin(2*np.pi*.7*t)); J["tank_engine"],Q["tank_engine"]=go(m,.1,4.6,-13,.12,.05,.8)
    J["truck_engine"],Q["truck_engine"]=go(level(rd(E+"3-128160-A-44.wav",.92),.4,1)/.16+1.1*(lambda z:z/z.std())(np.resize(bp(rd(E+"5-243773-A-44.wav",.80),35,900,1),int(5*SR/.92))),.1,4.4,-14,.1,.05,.8)
    J["pickup_engine"],Q["pickup_engine"]=go((lambda a,b:a/a.std()+.8*b[:len(a)]/b.std())(level(rd(E+"3-154758-A-44.wav",1.),.4,1),np.resize(bp(rd(E+"4-186936-A-44.wav",1.9),40,900,1),5*SR)),.1,4.3,-14,.1,.05,.8)
    J["bike_engine"],Q["bike_engine"]=go(slap(level(rd(E+"3-119455-A-44.wav",1.),.4,1),.35),.1,3.9,-14,.11,.05,.5)
    cs=flat(level(rd(E+"2-68391-B-41.wav",1.)[int(1.0*SR):int(4.6*SR)],.3,1.),158.,.24,158.); J["bike_two"],Q["bike_two"]=go(pitch(cs,.72),.2,3.2,-14,.05,.05,.9)
    s1=pitch(cs,.80); J["drone_piston"],Q["drone_piston"]=go(steep(s1/s1.std(),.12*SR/1000/6)+.35*np.roll(s1/s1.std(),977),.2,3.3,-13,.05,.05,.9)
    # ---- propellers
    p1=level(rd(E+"1-36929-A-47.wav",1.),.35,1.); t=np.arange(len(p1))/SR; J["piston_engine"],Q["piston_engine"]=go(steep(p1/p1.std()+.5*sum(np.sin(2*np.pi*84.7*k*t+k)/k**.9 for k in range(1,9)),.15*SR/1000/6),.3,3.6,-13,.14,.05,.8)
    L=4.; pr=0
    for e,(f0,a) in enumerate(((50.,1.),(50.5,.85),(49.75,.9),(50.25,.8))):
        for k in range(1,40): pr=pr+a*(1.35 if k%2==0 else 1.)/(1+(k*f0/330)**1.55)*tone(L,k*f0,(k*f0)/(k*f0+42),.0008,2,200+e*50+k)*np.cos(.7*k*e)
    pr=pr/pr.std(); J["turboprop_engine"]=loud(steep(pr,.55*SR/1000/6)+.34*ring(L,lambda f:bell(f,420,1.2),131)*(.55+.45*np.abs(np.sin(np.pi*50*np.arange(int(L*SR))/SR))**2)*2+.12*ring(L,lambda f:bell(f,2600,.9),132)*2+tone(L,2150,.10,.002,3,133)+tone(L,2162,.08,.002,3,134),-13)
    # four small motors, never two alike, always hunting for their speed
    L=4.; q=0
    for e,(f0,a) in enumerate(((212,1.),(219,.9),(205,.95),(226,.85))):
        for k,b in ((1,.5),(2,1.),(3,.45),(4,.6),(6,.35),(8,.22),(12,.12),(16,.07)): q=q+a*b*tone(L,f0*k,1.,.012,7,300+e*20)
    J["drone_electric"]=loud(q/q.std()+.35*ring(L,lambda f:bell(f,3800,1.),141)*slow(L,3,20,2.,142),-16)
    q=0
    for k,b in ((1,.25),(2,.5),(4,1.),(5,.3),(8,.55),(12,.2),(16,.16)): q=q+b*tone(L,118*k,1.,.003,3,340)
    J["bike_electric"]=loud(q/q.std()+.30*ring(L,lambda f:bell(f,1400,1.4),145)+tone(L,2360,.25,.003,3,341)+tone(L,2431,.12,.003,3,342),-17)
    for k,v in J.items(): put(k,v,4)
    print({k:round(v,2) for k,v in Q.items()})
    sheet([(k,np.r_[v,v][:max(len(v),int(1.6*len(v)))]) for k,v in J.items()],"/tmp/s_made3.jpg",8,226)
    print(sum(os.path.getsize(f) for f in glob.glob(OUT+"**/*.ogg",recursive=True))//1024,"KB")
