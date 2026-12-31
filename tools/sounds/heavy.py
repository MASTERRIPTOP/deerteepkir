from kit import *
A="sidekick/gun/automatic/"; R="sidekick/gun/rifle/"; P="sidekick/gun/pistol/"; G="sidekick/gun/shotgun/"; E="esc50/audio/"
def lay(L,*p): return mix(*p,n=int(L*SR))
def rubble(L,seed=0,dens=26,lo=900,k=1.):
    """earth, stones and splinters that come down again"""
    r=np.random.default_rng(seed); y=np.zeros(int(L*SR)); S_=[load(f) for f in sorted(glob.glob(S+"oga/*/75-cc0-breaking-falling-hit-sfx/*/*.ogg"))[:40]]; S_=[s[onset(s):][:int(.5*SR)] for s in S_ if len(s)>2000]
    for t in np.sort(r.gamma(2.2,.33,int(dens*L))):
        if t>L-.3: continue
        s=S_[r.integers(len(S_))]; s=pitch(s,r.uniform(.7,1.6)); s=bp(s,lo*r.uniform(.5,1.4),None,1); i=int(t*SR); s=s[:len(y)-i]; y[i:i+len(s)]+=fade(s/ (np.abs(s).max()+1e-9),0,.03)*r.uniform(.12,1)**2*np.exp(-t/(.55*L))
    return norm(y)*k
def boom(L,hits,sub=(46,21,.35,1.),roar=.6,rc=700,drive=3.4,wet=.5,irk=.7,deb=0.,seed=1,cr=0.,hp=34,fall=(.17,.26,.24),bark=.75):
    """hits: recordings pulled down; sub: the push; roar: the fire and dust that rolls; deb: what falls back; fall: how fast the blow dies, how much is left then, and for what part of the length that goes on"""
    n=int(L*SR); y=np.zeros(n); t=np.arange(n)/SR
    for p,k,g,at in hits: x=bp(src(p,k)[:n],hp,None,2); i=int(at*SR); x=x[:n-i]; y[i:i+len(x)]+=g*punch(x,3.)
    d1,left,d2=fall; mid=punch(bp(y,230,2600,2),6.)*(np.exp(-t/(d1*.9))+.2*np.exp(-t/(L*d2)))          # the bark: all that the small speaker of a phone can play of it
    q=thump(sub[0],sub[1],sub[2],L=min(L,sub[2]*6),k=6); y[:len(q)]+=sub[3]*q
    r=np.random.default_rng(seed); w=r.normal(size=n); w1=bp(w,max(35,hp),rc,2); w1/=np.abs(w1).max(); w2=bp(w,rc*.6,rc*4,1); w2/=np.abs(w2).max(); wob=1+.35*np.interp(t,np.arange(0,L+.2,.045),r.normal(size=int(L/.045)+6)[:len(np.arange(0,L+.2,.045))]); e=np.minimum(1,t/.012)*np.exp(-(t/(L*.20))**.85)*np.clip(wob,.2,2); y+=roar*(w1*e*1.5+w2*e*np.exp(-t/(L*.06))*.7)
    if cr: c=bp(w,2200,None,2); y+=cr*norm(c)*np.exp(-t/.018)
    y=punch(y,drive*.7)*((1-left)*np.exp(-(t/d1)**1.15)+left*np.exp(-t/(L*d2)))*(1-.35*bark)+bark*mid; y=outdoors(y,wet,irk,min(3.4,L),max(32,hp),rc*5)[:n]
    if deb: z=rubble(L,seed,30,700); y+=deb*np.r_[np.zeros(int(.12*SR)),z][:n]
    return end(punch(y,1.35),L,.55)
def dull(x,m,L,wet=.7,k=.6,sub=None):
    y=far(x,m,wet*.8,k,3.4); z=bp(y,160,900,2); y=y*.62+.62*punch(z,2.2)
    if sub is not None: q=thump(*sub[:3],L=sub[2]*5,k=5,a=.02); y=np.r_[y,np.zeros(max(0,len(q)-len(y)))]; y[:len(q)]+=sub[3]*q
    return end(punch(y,1.4),L,.6)
if __name__=="__main__":
    J={}; C="cannon-fire/cannon_fire_0.ogg"; B="25-cc0-bang-firework-sfx/*/"; T_="esc50/audio/"
    sh=[(R+"springfield-1917-3006-near-shot1.flac",R+"mosin-nagant-near-shot2.flac",G+"nova-near-shot1.flac"),(R+"mosin-nagant-near-shot3.flac",R+"springfield-1917-3006-near-shot2.flac",G+"mossberg-near-shot1.flac"),(R+"tikka-near-shot1.flac",R+"arisaka-near-shot1.flac",G+"charles-daly-12ga-near-shot1.flac")]
    J["tank_shot"]=[boom(3.4,[(a,.42,1.,0),(b,.55,.7,.002),(c,.30,.9,.004),(C,.85,.5,.01)],(52,25,.24,1.25),.55,620,3.8,.42,.62,0,i,.35,30,(.20,.24,.22)) for i,(a,b,c) in enumerate(sh)]
    J["tank_shot_far"]=[dull(boom(3.0,[(a,.36,1.,0),(c,.26,.9,.004)],(44,22,.3,1.),.5,500,3.2,.6,.55,0,i+5),900,4.6,.8,.5,(40,24,.4,.8)) for i,(a,b,c) in enumerate(sh)]
    # inside the turret the blow comes through the steel, then the breech opens and the case falls into its bin
    met=lambda p,k,a=0.,L=.6: fade(src(p,k)[int(a*SR):int((a+L)*SR)],0,.12)
    J["tank_shot_in"]=[end(punch(lay(2.2,(bp(boom(1.4,[(a,.40,1.,0),(c,.30,.8,.003)],(58,30,.16,1.4),.35,420,3.6,.0,.7,0,i),30,900,1),1.,0),(met("mechanical-sounds/clank1.wav",.62),.42,.34),(met("metal-impact-sounds/thud3.wav",.62),.30,.56),(met("metal-impact-sounds/thud2.wav",.7),.35,.58),(met("steam-release-sounds/*/steam hisses - Marker #2.wav",.9,0,.7),.10,.42)),1.7),2.2,.3) for i,(a,b,c) in enumerate(sh)]
    J["raskol_shot"]=[boom(4.4,[(a,.33,1.,0),(c,.24,1.,.003),(C,.62,.7,.01)],(42,21,.38,1.4),.7,520,4.2,.5,.52,.12,i+20,.3,28,(.30,.28,.24)) for i,(a,b,c) in enumerate(sh[:2])]
    J["bushmaster"]=[boom(1.25,[(a,.66,1.,0),(c,.52,.6,.002)],(76,38,.075,.9),.28,900,3.8,.36,.8,0,i+30,.22,46,(.10,.20,.26)) for i,(a,b,c) in enumerate(sh)]
    J["heli_cannon"]=[boom(1.05,[(b,.70,1.,0),(c,.58,.5,.002)],(84,42,.062,.8),.25,1000,3.8,.33,.85,0,i+40,.22,50,(.085,.18,.26)) for i,(a,b,c) in enumerate(sh)]
    J["hmg"]=[boom(.95,[(a,.82,1.,0),(b,.86,.4,.001)],(92,48,.048,.75),.18,1100,4.0,.34,.9,0,i+50,.15,55,(.075,.18,.26)) for i,(a,b,c) in enumerate(sh)]
    J["tank_mg"]=[boom(.62,[(a,1.0,1.,0)],(110,58,.035,.5),.12,1300,4.2,.30,1.,0,i+60,.12,60,(.06,.16,.3)) for i,a in enumerate((A+"ak-47-near-shot2.flac",R+"mosin-nagant-near-shot1.flac",A+"ak-47-near-shot4.flac"))]
    J["rifle"]=[boom(.95,[(a,k,1.,0)],(115,58,.034,.45),.12,1300,4.4,.36,1.,0,i+70,.12,60,(.07,.18,.28)) for i,(a,k) in enumerate(((A+"ak-47-near-shot1.flac",1.02),(A+"ak-47-near-shot3.flac",1.0),(R+"ar-15-near-shot1.flac",.97)))]
    J["cannon_far"]=[dull(boom(1.4,[(a,.62,1.,0),(c,.5,.6,.002)],(70,36,.09,.8),.25,900,3.4,.4,.8,0,i+80),420,2.6,.75,.7,(60,38,.12,.5)) for i,(a,b,c) in enumerate(sh)]
    J["mortar"]=[end(punch(lay(1.9,(punch(src(G+"nova-near-shot1.flac",.42),2.6),.7,0),(thump(96,52,.11,L=.7,k=14),1.2,0),(bp(src(B+"cannon_02.ogg",.7),60,1800,1),.6,.004),(bp(noise(1.2),500,2600,1)*env(int(1.2*SR),.05,.28),.20,.03)),2.2),1.9,.5),end(punch(lay(1.9,(punch(src(G+"mossberg-near-shot1.flac",.40),2.6),.7,0),(thump(90,49,.12,L=.7,k=13),1.2,0),(bp(src(B+"cannon_01.ogg",.7),60,1800,1),.6,.004),(bp(noise(1.2),500,2600,1)*env(int(1.2*SR),.05,.28),.20,.03)),2.2),1.9,.5)]
    ex=[("battle-at-sea/cannon_hit_1.ogg",C,G+"nova-near-shot1.flac"),("various-sound-effects-0/dull_explosion.wav",C,G+"mossberg-near-shot1.flac"),("chunky-explosion/*.mp3",C,G+"charles-daly-12ga-near-shot1.flac")]
    J["blast"]=[boom(3.6,[(c,.34,1.,0),(a,.95,.75,.008),(b,.7,.5,.004)],(50,24,.28,1.2),.8,760,3.8,.46,.62,.26,i+90,.35,30,(.34,.30,.26)) for i,(a,b,c) in enumerate(ex)]
    J["blast_far"]=[dull(boom(3.2,[(c,.3,1.,0),(a,.8,.7,.01)],(42,20,.4,1.),.7,480,3.,.6,.55,0,i+95),1000,5.4,.85,.5,(38,22,.5,.9)) for i,(a,b,c) in enumerate(ex)]
    th=[E+"3-144891-B-19.wav",E+"5-156999-A-19.wav",E+"4-156993-A-19.wav"]
    def big(i):
        a,b,c=ex[i]; y=boom(7.5,[(c,.24,1.,0),(a,.62,.9,.012),(b,.5,.7,.006),("ship-sinking/ship_destroyed_0.ogg",.8,.35,.15)],(38,19,.6,1.4),1.,560,4.2,.6,.45,.30,i+100,.3,26,(.75,.36,.24)); z=src(th[i],.72); z=bp(z,25,1600,1); z=punch(z,3.)[:int(6.6*SR)]; z*=np.minimum(1,np.arange(len(z))/(.5*SR)); return end(punch(lay(7.5,(y,1.,0),(z,.30,.7)),1.2),7.5,.55)
    J["blast_big"]=[big(0),big(1)]
    J["blast_big_far"]=[end(punch(lay(9.,(dull(big(i)[:int(4*SR)],1600,7.,.9,.42,(32,17,1.,1.1)),1.,0),(bp(punch(src(th[i],.55),2.5),22,420,2)[:int(8*SR)],.55,.4)),1.6),9.,.6) for i in(0,1)]
    for k,v in J.items():
        for i,y in enumerate(v): put("%s_%d"%(k,i+1),y)
    sheet([("%s_%d"%(k,i+1),y) for k,v in J.items() for i,y in enumerate(v)],"/tmp/s_made2.jpg",8,226)
    print(sum(os.path.getsize(f) for f in glob.glob(OUT+"**/*.ogg",recursive=True))//1024,"KB")
