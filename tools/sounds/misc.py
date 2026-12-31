from engines import *
A="sidekick/gun/automatic/"; R="sidekick/gun/rifle/"; G="sidekick/gun/shotgun/"
from heavy import boom,dull,rubble,lay
def one(p,k=1.,L=None,f=.05,hp=None): x=src(p,k); x=x[:int(L*SR)] if L else x; x=bp(x,hp,None,2) if hp else x; return fade(norm(x,1.),0,min(f,len(x)/SR*.5))
def burn(L,peak,rise,hold_,fall,tear=.9,go_=1.,seed=1,hiss=.3):
    """a motor that lights, burns and goes away: its roar sinks and dulls with the distance"""
    n=int(L*SR); t=np.arange(n)/SR; y=jet(L,peak,1.2,.9,tear,seed)*slow(L,2,25,1.8,seed+1); z=ring(L,lambda f:bell(f,peak*9,1.4),seed+2); e=np.minimum(1,t/rise)*np.where(t<hold_,1,np.exp(-(t-hold_)/fall)); d=np.clip(t/L,0,1)*go_
    out=np.zeros(n); B=[(9000,0),(4200,.2),(2000,.45),(1000,.7),(520,1.01)]
    for (fc,a),(fd,b) in zip(B,B[1:]): w=np.clip(1-np.abs(d-a)/(b-a),0,1); out+=w*bp(y+hiss*z,30,fc,2)
    w=np.clip((d-.7)/.31,0,1); out+=w*bp(y,30,520,2); return out/out.std()*e
def hits(L,rate,pool,seed,jit=.12,lo=.35):
    r=np.random.default_rng(seed); n=int(L*SR); y=np.zeros(n); N=int(round(L*rate))
    for j in range(N):
        i=int((j+r.normal()*jit)*n/N)%n; s=pool[r.integers(len(pool))]; s=pitch(s,r.uniform(.88,1.14))*r.uniform(lo,1.)**1.6; idx=(i+np.arange(len(s)))%n; np.add.at(y,idx,s)
    return y
if __name__=="__main__":
    J={}; M="100-cc0-metal-and-wood-sfx/*/"; metal=sorted(glob.glob(S+"oga/*/100-cc0-metal-and-wood-sfx/*/*metal*.ogg")); print(len(metal),[os.path.basename(m) for m in metal[:70:6]])
    pool=[]
    for f in metal[:60]:
        x=load(f)
        if len(x)>1500: x=x[onset(x):][:int(.16*SR)]; pool.append(fade(bp(x,250,None,1)/ (np.abs(x).max()+1e-9),0,.08))
    # ---- tracks: links that beat on the wheels, pins that squeal, the ground that takes the weight
    L=4.2; low=[fade(thump(82,55,.035,L=.12)*.9+.0,0,.03) for _ in range(2)]; sq=level(bp(rd(E+"4-165845-B-45.wav",.85),1300,5200,2),.6,.6); sq=np.resize(sq,int(L*SR)); q,_=seam(np.r_[sq,sq],.0,L,.2,0.); q=np.resize(q,int(L*SR))
    J["tank_tracks"]=loud(1.*norm(hits(L,11.4,pool,5,.10,.3))*3.2+1.1*norm(hits(L,11.4,low,6,.05,.6))*3.+.6*jet(L,95,1.3,1.6,0,7)*slow(L,1,9,2.,8)+.30*q/q.std()*slow(L,.4,3,4.,9),-15)
    # ---- a turret's drive
    L=3.; J["tank_turret"]=loud(sum(tone(L,f,a,.003,4,400+i) for i,(f,a) in enumerate(((118,.5),(236,.9),(354,.35),(708,.5),(1416,.3),(2124,.14),(2832,.1))))+.5*ring(L,lambda f:bell(f,900,1.3),410)*slow(L,10,30,2.,411)+.35*jet(L,120,1.2,1.4,0,412),-17)
    # ---- starters
    def crank(L_,rate,f0,seed): t=np.arange(int(L_*SR))/SR; w=(.45+.55*np.abs(np.sin(np.pi*rate*t))**1.5); return sum(a*np.sin(2*np.pi*f0*k*(t+.004*np.sin(2*np.pi*rate*t)))for k,a in((1,.6),(2,1.),(3,.5),(5,.35),(8,.2)))*w+ .6*bp(np.random.default_rng(seed).normal(size=len(t)),400,3000,1)*w
    te=load("out/tank_engine.ogg"); tl=np.r_[te,te]
    c1=norm(crank(1.7,6.5,92,1)); air=norm(bp(noise(.9),900,7000,1)*env(int(.9*SR),.01,.25)); up=pitch(tl[:int(3.4*SR)],.78)[:int(3.3*SR)]; up=up*np.clip(np.arange(len(up))/(.35*SR),0,1); up[:int(.8*SR)]*=1+.9*np.exp(-np.arange(int(.8*SR))/(.25*SR))
    J["tank_start"]=end(punch(lay(4.9,(air,.35,0),(one("metal-impact-sounds/thud2.wav",.6),.5,.02),(fade(c1,.03,.15),.42,.12),(norm(up),.85,1.65)),1.4),4.9,.25)
    n=int(9.5*SR); t=np.arange(n)/SR
    def spool(L_,f,seed,p=1.6):
        n=int(L_*SR); t=np.arange(n)/SR; k=np.clip(t/(L_*.92),0,1)**p; y=0
        for m,a in((1,.5),(1.013,.3),(2,.35),(3.02,.16)): y=y+a*np.sin(2*np.pi*np.cumsum(f*m*(.06+.94*k))/SR)
        w=np.random.default_rng(seed).normal(size=n); b=bp(w,120,900,1)*k*.9+bp(w,900,6000,1)*k**1.5*.55; return y*np.minimum(1,.15+k*1.2)*np.minimum(1,t/.4)*.8+b/np.abs(b).max()*1.6*k
    J["jet_start"]=end(punch(lay(9.,(spool(9.,3100,1),1.,0),(jet(9.,130,1.2,1.2,.3,2)*np.clip((np.arange(int(9*SR))/SR-3.4)/2.5,0,1)**2,.28,0),(boom(1.,[(G+"nova-near-shot1.flac",.35,.5,0)],(60,34,.1,.6),.4,400,2.5,.2,.7,0,3,0,30),.25,3.35)),1.3),9.,.12)
    hr=load("out/heli_rotor.ogg"); hr=np.resize(hr,int(12*SR)); k=np.clip(np.arange(int(8.4*SR))/(7.6*SR),0,1); ph=np.cumsum(.16+.84*k**1.2); ro=np.interp(ph%len(hr),np.arange(len(hr)),hr)*(.12+.88*k**1.3)
    J["heli_start"]=end(punch(lay(8.4,(spool(8.4,2900,4,1.3),.55,0),(ro,1.05,0),(fade(norm(crank(1.4,5.,140,5)),.03,.4),.18,.1)),1.25),8.4,.08)
    # ---- mechanics
    cl=lambda n_,k=1.,L_=.5,f=.12: one("mechanical-sounds/%s.wav"%n_,k,L_,f)
    J["tank_load"]=end(punch(lay(3.1,(one("chain-winch-sounds/*/winch - Marker #6.wav",.8,1.2,.2),.22,0),(cl("lightclunk1",.6),.6,.05),(one("metal-impact-sounds/thud2.wav",.55,.6,.2),.85,.95),(norm(bp(noise(.5),300,2600,1)*env(int(.5*SR),.12,.14)),.30,1.15),(one("metal-impact-sounds/thud3.wav",.5,.7,.2),1.,1.62),(cl("clank1",.62,.8,.3),.55,1.95),(one("metal-interactions/*/*/metal_interaction1.wav",.7),.5,2.25)),1.7),3.1,.15)
    J["tank_hit"]=[end(punch(lay(2.2,(boom(1.3,[(G+"nova-near-shot1.flac",.45,.9,0)],(66,34,.12,.9),.4,700,3.4,.3,.7,.25,s,.4,36),1.,0),(one(p,k_,1.4,.7),.62,.004),(one("metal-impact-sounds/thud3.wav",.5,.8,.4),.6,.0)),1.6),2.2,.4) for s,p,k_ in((11,"metal-impact-sounds/bong1.wav",.55),(12,"battle-at-sea/cannon_hit_cannon_1.ogg",.7),(13,"metal-impact-sounds/bong1.wav",.68))]
    J["jet_servo"]=end(punch(lay(1.6,(fade(tone(1.4,420,.6,.004,5,1)+tone(1.4,840,.5,.004,5,2)+tone(1.4,2520,.2,.004,5,3)+.5*ring(1.4,lambda f:bell(f,1500,1.2),4),.08,.12)*.35,1.,0),(cl("lightclunk2",.8,.3),.5,.01),(cl("clank1",.8,.4,.2),.45,1.34)),1.2),1.6,.1)
    J["ramp"]=end(punch(lay(4.6,(fade(tone(4.,142,.7,.004,4,5)+tone(4.,284,.6,.004,4,6)+tone(4.,852,.25,.004,4,7)+.6*ring(4.,lambda f:bell(f,700,1.4),8)*slow(4.,3,12,2,9),.15,.3)*.35,1.,.15),(one("iron-door/iron_door_0.ogg",.6,1.2,.4),.30,.0),(one("metal-impact-sounds/thud2.wav",.45,.9,.4),1.,4.02),(cl("rattle1",.7,.6,.3),.4,4.05)),1.5),4.6,.1)
    J["gate"]=end(punch(lay(2.9,(fade(.5*ring(2.2,lambda f:bell(f,420,1.6),20)*slow(2.2,4,16,3,21)+tone(2.2,96,.5,.004,4,22),.1,.25)*.35,1.,.05),(hits(2.2,9.,pool[:12],23,.2,.2)*.55,.8,.05),(one("various-sound-effects/*/grind_metal.wav",.7,1.6,.4),.18,.3),(one("metal-impact-sounds/thud3.wav",.42,.8,.4),1.,2.12),(cl("clank1",.55,.8,.4),.6,2.16)),1.5),2.9,.12)
    J["car_door"]=[end(punch(one(p,k_,None,.05),1.8),.62,.3) for p,k_ in(("cardoorsfx/door_closing.wav",1.),("cardoorsfx/door_closing.wav",.9))]
    hn=load(S+E+"2-125520-A-43.wav"); hn=norm(hn[int(1.30*SR):int(2.75*SR)]); J["car_horn"]=end(punch(fade(hn,.012,.10),1.5),1.35,.08)
    # ---- sirens as they stand on their poles
    w=load(S+E+"5-133989-A-42.wav"); wB=load(S+E+"5-133989-B-42.wav"); J["air_siren"]=end(punch(outdoors(norm(np.r_[w[:-int(.05*SR)]*1.,wB]),.35,.8,3.,120,5000)[:int(10.4*SR)],1.3),10.4,.12)
    pw=load(S+E+"2-70936-A-42.wav"); y,_=seam(np.r_[pw,pw],.02,4.55,.03,.05); J["police_wail"]=loud(y,-13)
    # ---- rockets and missiles
    J["rocket"]=[end(punch(lay(2.4,(burn(2.4,330,.012,.10,.42,1.0,1.1,s,.5)*.33,1.,0),(boom(.6,[(R+"ar-15-near-shot1.flac",.6,.6,0)],(96,52,.05,.6),.2,900,3.,.2,.9,0,s,.2,50),.65,0)),1.7),2.4,.3) for s in(31,34,37)]
    J["atgm"]=[end(punch(lay(3.4,(boom(.9,[(G+"mossberg-near-shot1.flac",.6,.9,0)],(90,48,.07,.8),.3,900,3.2,.3,.8,0,s,.2,45),.9,0),(burn(3.2,280,.05,.35,.75,.9,1.05,s,.45)*.32,1.,.13)),1.6),3.4,.25) for s in(41,44)]
    J["himars_launch"]=[end(punch(lay(6.4,(boom(1.6,[(G+"nova-near-shot1.flac",.3,1.,0)],(56,28,.24,1.1),.6,620,3.6,.4,.6,0,s,.3,32),.9,0),(outdoors(burn(6.2,170,.03,.8,1.25,1.25,1.05,s,.45)*.33,.4,.6,3.)[:int(6.2*SR)],1.,.02),(rubble(2.5,s,16,900),.10,.35)),1.7),6.4,.25) for s in(51,54)]
    J["launch_far"]=[end(punch(outdoors(bp(burn(6.8,120,.35,1.4,1.7,.8,.5,s,.1),28,700,2)*.33,.6,.5,3.4)[:int(7.*SR)],1.6),7.,.35) for s in(57,)]
    J["moskit"]=end(punch(lay(5.6,(boom(1.4,[(G+"nova-near-shot1.flac",.33,1.,0)],(62,32,.2,1.),.6,640,3.6,.4,.6,0,61,.3,34),.9,0),(burn(5.4,210,.05,1.1,1.1,1.1,1.05,62,.45)*.33,1.,.04)),1.7),5.6,.25)
    J["oreshnik_launch"]=end(punch(lay(12.,(boom(3.,[(G+"nova-near-shot1.flac",.24,1.,0)],(44,22,.6,1.3),.9,480,4.,.6,.5,0,71,.2,26),.9,.25),(outdoors(burn(11.6,105,1.1,4.6,2.1,1.3,.95,72,.35)*.34,.5,.5,3.4)[:int(11.6*SR)],1.,.1)),1.6),12.,.25)
    n=int(2.3*SR); t=np.arange(n)/SR; f=np.interp(t,[0,.6,1.9,2.3],[2350,2050,1120,820]); w=np.random.default_rng(7).normal(size=n); wh=np.zeros(n)
    for i in range(0,n,1200): s=w[max(0,i-2400):i+3600]; fc=f[i]; b=bp(s,fc*.82,fc*1.2,2)[min(i,2400):][:2400]; wd=np.hanning(2400)[:len(b)]; wh[i:i+len(b)]+=b*wd
    J["incoming"]=end(punch(fade((wh/wh.std()*.22+.16*np.sin(2*np.pi*np.cumsum(f*.5)/SR)+.12*np.sin(2*np.pi*np.cumsum(f)/SR))*np.clip(t/1.7,.05,1)**1.6,.02,.05),1.3),2.3,.05)
    # ---- the seven barrels of the Avenger: 65 a second, so close that they are one torn note
    L=2.; sh=[fade(punch(bp(src(p,k_),70,None,2)[:int(.05*SR)],3.),0,.02) for p,k_ in((A+"ak-47-near-shot1.flac",.62),(A+"ak-47-near-shot2.flac",.60),(R+"ar-15-near-shot2.flac",.55),(R+"mosin-nagant-near-shot1.flac",.62))]; g=hits(L,65,sh,81,.035,.8); J["gau8"]=loud(steep(g/g.std(),.5*SR/1000/6)+.18*ring(L,lambda f:bell(f,1400,1.5),82)+tone(L,65,.5)+tone(L,130,.45)+tone(L,195,.3),-11.5)
    J["gau8_far"]=loud(bp(np.r_[g,g],55,900,2)[len(g):]/bp(g,55,900,2).std()*slow(L,1,6,2.,83)+.5*jet(L,120,1.2,1.5,.4,84),-13)
    g2=np.resize(load("out/gau8.ogg") if os.path.exists(OUT+"gau8.ogg") else J["gau8"],int(.22*SR)); J["gau8_end"]=end(punch(outdoors(fade(norm(g2),.0,.06),.75,.55,3.4,50,2600),1.7),3.,.5)
    J["bulldog_shot"]=[end(punch(lay(1.2,(one(P_,k_,.5,.25),.6,0),(thump(150,72,.06,L=.4,k=16),1.1,0),(norm(bp(noise(.35),400,3200,1)*env(int(.35*SR),.004,.06)),.35,.005),(cl("lightclunk1",1.1,.2),.25,.09)),1.9),1.2,.4) for P_,k_ in((G+"model-12-near-shot2.flac",.6),(G+"nova-near-shot2.flac",.58),(G+"mossberg-near-shot2.flac",.6))]
    J["bulldog_load"]=end(punch(lay(.9,(one("gun-reload-sounds/shotguncock_0.wav",.85,.5,.1),.8,.0),(cl("lightclunk2",.8,.25),.8,.36),(one("2-gun-reloads/*/gun_reload.1.ogg",.9,.5,.1),.6,.42)),1.6),.9,.15)
    # ---- wheels on the ground, tyres, water
    J["jet_touch"]=end(punch(lay(1.3,(norm(bp(noise(.5),500,4200,1)*env(int(.5*SR),.01,.09)),.45,0),(thump(74,46,.09,L=.5,k=12),1.,0),(one("metal-impact-sounds/thud2.wav",.6,.5,.2),.4,.02),(norm(jet(1.2,110,1.2,1.4,0,1)*env(int(1.2*SR),.05,.35)),.4,.03)),1.7),1.3,.4)
    J["jet_touch_hard"]=end(punch(lay(2.,(norm(bp(noise(.6),400,4200,1)*env(int(.6*SR),.006,.12)),.5,0),(thump(62,36,.16,L=.8,k=10),1.2,0),(one("metal-impact-sounds/thud3.wav",.42,.8,.3),.8,.01),(cl("rattle1",.6,.8,.4),.6,.05),(cl("clank1",.5,.8,.4),.4,.12)),2.),2.,.4)
    J["tyre_burst"]=end(punch(lay(1.5,(one("25-cc0-bang-firework-sfx/*/bang_02.ogg",.9,.8,.4),1.,0),(thump(120,60,.06,L=.3,k=15),.8,0),(norm(bp(noise(1.2),900,8000,1)*env(int(1.2*SR),.01,.28)),.40,.03)),2.),1.5,.3)
    L=3.; w=norm(ring(L,lambda f:bell(f,820,.10)+.7*bell(f,1640,.08)+.4*bell(f,2460,.08)+.35*bell(f,1050,.1),91))*slow(L,6,45,3.5,92); J["tyre_skid"]=loud(steep(w/w.std(),.5*SR/1000/6)+.45*ring(L,lambda f:bell(f,1500,1.8),93),-15)
    se=level(rd(E+"5-208810-A-11.wav",1.),.8,.9); q,_=seam(np.r_[se,se],.1,4.6,.35,0.); q=np.resize(q,int(4.6*SR)); J["lun_water"]=loud(q/q.std()+.7*ring(4.6,lambda f:bell(f,700,2.2),95)*slow(4.6,.5,6,3.,96)+.3*jet(4.6,110,1.2,1.3,0,97),-15)
    J["water_jet"]=loud(ring(3.,lambda f:bell(f,1500,1.9),101)*slow(3.,3,25,2.2,102)+.5*ring(3.,lambda f:bell(f,320,1.2),103)*slow(3.,2,9,3.,104),-16)
    for k,v in J.items():
        for i,y in enumerate(v if isinstance(v,list) else [v]): put(k if not isinstance(v,list) else "%s_%d"%(k,i+1),y)
    sheet([("%s_%d"%(k,i+1),y) for k,v in J.items() for i,y in enumerate(v if isinstance(v,list) else [v])],"/tmp/s_made4.jpg",9,200)
    print(sum(os.path.getsize(f) for f in glob.glob(OUT+"**/*.ogg",recursive=True))//1024,"KB")
