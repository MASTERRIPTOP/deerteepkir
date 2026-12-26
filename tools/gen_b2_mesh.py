# -*- coding: utf-8 -*-
"""B-2A Spirit in metres: span 52.4, length 21.0. s = distance from the nose, x = half span, y over the wing plane.
Every edge of the planform is parallel to one of the two leading edges, as on the real aircraft."""
from hardlib import *
M.CG_S,M.WL=11.6,3.05
K=math.tan(math.radians(33)); HS=26.2; LEN=21.03; C0=4.4                       # C0: chord of the outer panel
KA=4.6; KB=8.3; KC=(LEN-C0)/(2*K)-KA+KB                                        # notch, point, notch of the double W
XT=HS-C0/(2*K)                                                                 # where the raked tip begins
le=lambda x:K*x
def te(x):
    x=abs(x)
    if x<=KA: return LEN-K*x
    if x<=KB: return LEN-K*KA+K*(x-KA)
    if x<=KC: return LEN-2*K*KA+2*K*KB-K*x
    if x<=XT: return K*x+C0
    return K*XT+C0-K*(x-XT)
print("kinks %.2f %.2f %.2f %.2f area %.0f"%(KA,KB,KC,XT,2*np.trapezoid([te(x)-le(x) for x in np.linspace(0,HS,2000)],np.linspace(0,HS,2000))))
el=lambda x:float(np.interp(abs(x),[0,KA,KB,KC,XT,HS],[1.7,1.55,1.7,1.45,1.35,0]))  # elevon chord
TU=smooth([(0,.95),(4,.90),(8,.66),(13,.42),(20,.27),(26.2,.09)]); TL=smooth([(0,.60),(5,.55),(9,.40),(14,.26),(20,.17),(26.2,.05)])
def sh(f): f=min(max(f,0),1); return 1.42*(f**.62)*(1-f)**.72*(1.25-.25*f)
HC=smooth([(0,0),(1.2,.02),(2.2,.22),(3.0,.62),(4.0,1.00),(5.4,1.18),(7.5,1.10),(10,.84),(13,.48),(16,.16),(18.5,0),(21.1,0)])
HW=smooth([(0,1.3),(2.5,1.75),(4.5,2.15),(8,2.45),(13,2.3),(21,1.9)])
NC=smooth([(0,0),(8.3,0),(9.0,.22),(10.2,.62),(12,.62),(14.2,.38),(16.6,.03),(21.1,0)])
def bump(d,p=2.): return max(0,1-d*d)**p
def top(x,s):
    x=abs(x); l,t=le(x),te(x); f=(s-l)/max(t-l,1e-6); y=TU(x)*sh(f)
    e=min(1,max(0,(s-l)/1.6)); hump=HC(s)*bump(x/HW(s),1.35)*(e*e*(3-2*e)); nac=NC(s)*bump((x-3.95)/1.95,1.0)
    return y+(hump**2.5+nac**2.5)**.4
BD=smooth([(0,0),(1.5,.12),(3.5,.62),(6,.92),(12,.94),(15,.70),(18,.18),(20,0),(21.1,0)])
def bot(x,s):
    x=abs(x); l,t=le(x),te(x); f=(s-l)/max(t-l,1e-6); y=TL(x)*sh(f)*.9
    a=min(1,max(0,(s-l)/2.4)); b=min(1,max(0,(t-s)/2.6)); w=(a*a*(3-2*a))*(b*b*(3-2*b))
    return -y-BD(s)*w*bump(x/7.6,1.1)
# ------------------------------------------------------------------ the wing, one smooth sheet above and one below
WIN=[.07,.92,1.00,1.66]                                                          # window posts
half=sorted(set([0]+WIN+[.45,1.3,2.0,2.4,2.9,3.4,3.95,4.4,KA,5.3,6.1,6.9,7.6,KB,9.2,10.2,11.4,12.7,KC,15.2,16.8,18.5,20.3,22,XT,24.0,24.9,25.6,HS-.12]))
half=[h for i,h in enumerate(half) if i==0 or h-half[i-1]>.03]; xs=[-h for h in half[::-1]]+half[1:]
fr=np.array([0,.0025,.008,.018,.034,.055,.078,.100,.122,.142,.162,.183,.206,.235,.27,.31,.355,.405,.455,.51,.56,.61,.66,.71,.76,.81,.86,.91,.955,1.0])
def row(fn,off=0): 
    out=[]
    for f in fr:
        r=[]
        for x in xs:
            a=abs(x); l=le(a); e=te(a)-el(a); s=l+f*(e-l); r.append(P(x,fn(x,s)+off,s))
        out.append(r)
    return out
FW0,FW1=8,12                                                                    # window rows in the fraction table
def pane(c):
    m=(abs(xs[c])+abs(xs[c+1]))/2; return .07<m<.92 or 1.0<m<1.66
part("body")
grid("body",row(top),out=(0,1,0),kind="top",hole=lambda r,c:FW0<=r<FW1 and pane(c))
G=np.array(row(top,-.012)); cols=[c for c in range(len(xs)-1) if pane(c)]
runs=[]; 
for c in cols:
    if runs and runs[-1][1]==c: runs[-1][1]=c+1
    else: runs.append([c,c+1])
part("window")
for a,b in runs: grid("window",G[FW0:FW1+1,a:b+1],out=(0,1,0),kind="glass",den=1.3)
# bottom: own rows, straight across in the middle so that bays and wells are rectangles
SB=[0,.12,.35,.7,1.15,1.7,2.4,3.0,3.55,4.9,6.0,7.0,8.6,10.2,11.8,13.4,14.4,15.4,16.4,17.4]
BAY=(7.0,13.4)
xb=sorted(set([0,.16,1.0,1.92,2.6,3.4,KA-.0,5.35,6.95,7.6,KB,9.2,10.2,11.4,12.7,KC,15.2,16.8,18.5,20.3,22,XT,24.0,24.9,25.6,HS-.12])); xsb=[-h for h in xb[::-1]]+xb[1:]
def brow():
    out=[]
    n=len(SB)
    for i,S in enumerate(SB):
        r=[]
        for x in xsb:
            a=abs(x); l=le(a); e=te(a)-el(a); f=i/(n-1)
            straight=l*max(0,1-S/6.0)+S if a<7.7 else 0
            # beyond the bays the rows follow the chord
            lin=l+(e-l)*(S/SB[-1])**1.0; k=min(1,max(0,(a-7.6)/3.0))
            s=lin*k+(min(straight,e-(e-l)*.0) if a<7.7 else lin)*(1-k)
            if a<7.7: s=min(max(s,l),e-.0); 
            if i==n-1: s=e
            r.append(P(x,bot(x,s),s))
        out.append(r)
    return out
Bq=brow()
def mid(c): return (abs(xsb[c])+abs(xsb[c+1]))/2
def bhole(r,c):
    s0,s1=SB[r],SB[r+1]; m=mid(c)
    if BAY[0]<=s0 and s1<=BAY[1] and .16<m<1.92: return True
    if 11.8<=s0 and s1<=15.4 and 5.35<m<6.95: return True                      # main wells
    return s0>=3.55 and s1<=6.0 and m<1.0                                       # nose well
grid("body",Bq,out=(0,-1,0),kind="belly",hole=bhole)
# trailing edge face between the elevons is closed by the elevons themselves; close the gap at the hinge
fu=lambda x:le(abs(x))+(te(abs(x))-el(abs(x))-le(abs(x)))
grid("body",[[P(x,top(x,fu(x)),fu(x)) for x in xs],[P(x,bot(x,fu(x)),fu(x)) for x in xs]],out=(0,0,1),kind="edge",den=.4)
def surf(name,x0,x1,ut=1.,lt=1.,k=6,kind="top"):
    """moving trailing edge between two span stations"""
    s0,s1=fu(x0),fu(x1); p=np.array(P(x0,0,s0)); q=np.array(P(x1,0,s1)); a=q-p; a=a if a[0]>0 else -a
    if name not in M.PARTS: part(name,tuple(p),tuple(a))
    X=np.linspace(x0,x1,k); U,L=[],[]
    for x in X:
        s=s0+(s1-s0)*(x-x0)/(x1-x0); t=te(x); yu,yl=top(x,s),bot(x,s); g=[0,.25,.5,.75,.93,1]
        U.append([P(x,(yu*(1-f)+.012*(1 if f<1 else .4))*ut,s+(t-s)*f) for f in g]); L.append([P(x,(yl*(1-f)-.012*(1 if f<1 else .4))*lt,s+(t-s)*f) for f in g])
    grid(name,U,out=(0,1,0),kind="top" if ut else "inner"); grid(name,L,out=(0,-1,0),kind="belly" if lt else "inner")
    d=1 if x1>x0 else -1
    grid(name,[U[0],L[0]],out=(-d,0,0),kind="edge"); grid(name,[U[-1],L[-1]],out=(d,0,0),kind="edge")
    grid(name,[[r[0] for r in U],[r[0] for r in L]],out=(0,0,-1),kind="edge")
gap=.016
surf("beaver_l",-KA+.88,-.005,k=5); surf("beaver_r",.005,KA-.88,k=5)
for n in("beaver_l","beaver_r"): M.PARTS[n]={"pivot":list(P(0,0,LEN-1.9)),"axis":[1.,0.,0.]}
for sg,d in ((-1,"l"),(1,"r")):
    surf("fixed_"+d,sg*(KA-.86),sg*KA,k=2); surf("fixed_"+d,sg*KA,sg*(KA+.7),k=2)
    surf("elevC_"+d,sg*(KA+.72),sg*(KB-gap)); surf("elevB_"+d,sg*(KB+gap),sg*(KC-gap)); xm=KC+(XT-KC)*.46
    surf("elevA_"+d,sg*(KC+gap),sg*(xm-gap)); surf("ruddU_"+d,sg*(xm+gap),sg*(XT-gap),1.,0.); surf("ruddD_"+d,sg*(xm+gap),sg*(XT-gap),0.,1.)
    # raked tip closes the wing
    X=np.linspace(XT,HS-.12,5); grid("body",[[P(sg*x,top(x,fu(x)),fu(x)) for x in X],[P(sg*x,0,te(x)) for x in X]],out=(0,1,0),kind="top"); grid("body",[[P(sg*x,bot(x,fu(x)),fu(x)) for x in X],[P(sg*x,0,te(x)) for x in X]],out=(0,-1,0),kind="belly")
    # ---------------------------------------------------------- engine inlets: a scalloped lip standing on the wing
    tri=lambda x:abs(((x-2.62)/1.36)%1*2-1)                                     # two teeth
    ix=np.linspace(2.62,5.34,17); lip=lambda x:7.05+.50*(x-2.62)*.35+.62*(1-tri(x))
    hh=lambda x:.66*max(0,1-abs((x-3.98)/1.385)**5)**.6
    n=part("inlet_"+d)
    def shell(x,q):                                                              # melts into the engine hump behind the lip
        w=min(1,max(0,(q-1.0)/3.2)); w=w*w*(3-2*w); b=top(x,lip(x)+q); return max(b+.012,(top(x,lip(x))+hh(x)*(1+.10*math.sin(min(1,q/1.2)*math.pi/2)))*(1-w)+(b+.012)*w)
    grid(n,[[P(sg*x,shell(x,q),lip(x)+q) for x in ix] for q in (0,.10,.35,.8,1.2,1.7,2.3,3.0,3.6,4.2)],out=(0,1,0),kind="top")
    fl=lambda x,q:min(top(x,lip(x)+q)+.045,shell(x,q)-.02); ce=lambda x,q:max(fl(x,q),shell(x,q)-.06)
    grid(n,[[P(sg*x,shell(x,0),lip(x)) for x in ix],[P(sg*x,ce(x,.05),lip(x)+.05) for x in ix]],out=(0,0,-1),kind="lip")
    grid(n,[[P(sg*x,ce(x,q),lip(x)+q) for x in ix] for q in(.05,.35,.8,1.2)],out=(0,-1,0),kind="duct"); grid(n,[[P(sg*x,fl(x,q),lip(x)+q) for x in ix] for q in(.0,.35,.8,1.2)],out=(0,1,0),kind="duct")
    grid(n,[[P(sg*x,fl(x,1.2),lip(x)+1.2) for x in ix],[P(sg*x,ce(x,1.2),lip(x)+1.2) for x in ix]],out=(0,0,-1),kind="fan")
    # exhausts: flat troughs lying on the wing in front of the notches
    n=part("exhaust_"+d); ex=np.linspace(2.75,5.15,13); v=lambda x:15.35+.42*abs(x-3.95)
    T=lambda q,dy:[P(sg*x,top(x,v(x)+q)+dy*max(0,1-abs((x-3.95)/1.2)**6)+.012,v(x)+q) for x in ex]
    grid(n,[T(-1.1,.0),T(-.6,.13),T(-.05,.26),T(0,.25)],out=(0,1,0),kind="top"); grid(n,[T(0,.25),T(.0,.02)],out=(0,0,1),kind="burner"); grid(n,[T(-.02,.004),T(.6,.004),T(1.2,.004),T(1.75,.004)],out=(0,1,0),kind="hot")
    # ---------------------------------------------------------- weapons bay
    b0,b1=.16,1.92; s0,s1=BAY; n=part("baybox_"+d); yt=.18; q=lambda x,y,s:P(sg*x,y,s)
    quad(n,q(b0,yt,s0),q(b1,yt,s0),q(b1,yt,s1),q(b0,yt,s1),"bay",(0,-1,0)); yo=lambda x,s:bot(x,s)+.02
    for x,o in((b0,sg),(b1,-sg)): S=np.linspace(s0,s1,6); grid(n,[[q(x,yt,s) for s in S],[q(x,yo(x,s),s) for s in S]],out=(o,0,0),kind="bay")
    for s,o in((s0,1),(s1,-1)): quad(n,q(b0,yt,s),q(b1,yt,s),q(b1,yo(b1,s),s),q(b0,yo(b0,s),s),"bay",(0,0,o))
    xm2=1.02
    for nm,h,x0,x1,ax in (("bayIn_",b0,b0,xm2-.02,sg),("bayOut_",b1,xm2+.02,b1,-sg)):
        S=np.linspace(s0+.02,s1-.02,8); X=np.linspace(x0,x1,4); ym=bot(h,(s0+s1)/2)
        n=part(nm+d,P(sg*h,ym,10),(0,0,ax)); grid(n,[[q(x,bot(x,s)-.004,s) for x in X] for s in S],out=(0,-1,0),kind="belly"); grid(n,[[q(x,bot(x,s)+.05,s) for x in X] for s in S],out=(0,1,0),kind="white")
    # rotary launcher with bombs: st1_ guided 2000 lb, st2_ the big one shares the bay
    i0=0 if sg<0 else 1
    cyl("baybox_"+d,q(1.04,-.36,s0+.3),q(1.04,-.36,s1-.3),.11,"steel",12)
    for j in range(4):
        a=math.radians(45+90*j); n=part("st1_%d"%(i0+2*j)); cx,cy=1.04+math.cos(a)*.40,-.36+math.sin(a)*.33
        for s in (s0+.35,):
            lathe(n,[(0,.004),(.10,.05),(.45,.145),(.9,.20),(2.5,.20),(3.1,.15),(3.5,.10),(3.55,.004)],"bomb",16,"z",q(cx,cy,s+.6))
            for k in range(4):
                b=math.radians(45+90*k); c,sn=math.cos(b),math.sin(b); quad(n,*[q(cx+c*r0,cy+sn*r0,s+z0) for r0,z0 in((.08,3.5),(.32,3.75),(.32,4.1),(.08,4.1))],"bomb",(-sn*sg,c,0))
    # ---------------------------------------------------------- main gear, four wheels, and its barn door
    n=part("well_"+d); w0,w1,z0,z1=5.35,6.95,11.8,15.4
    quad(n,q(w0,.25,z0),q(w1,.25,z0),q(w1,.25,z1),q(w0,.25,z1),"bay",(0,-1,0))
    for x,o in((w0,sg),(w1,-sg)): S=np.linspace(z0,z1,5); grid(n,[[q(x,.25,s) for s in S],[q(x,bot(x,s)+.01,s) for s in S]],out=(o,0,0),kind="bay")
    for s,o in((z0,1),(z1,-1)): quad(n,q(w0,.25,s),q(w1,.25,s),q(w1,bot(w1,s),s),q(w0,bot(w0,s),s),"bay",(0,0,o))
    g=part("gear_"+d,P(sg*6.15,-.1,12.3)); gy=-M.WL
    tube(g,(sg*6.15,.1,12.3),(sg*6.15,-1.65,13.5),.17); tube(g,(sg*6.15,-1.5,13.42),(sg*6.15,gy+.55,13.7),.115,"chrome"); tube(g,(sg*6.15,gy+.52,12.95),(sg*6.15,gy+.52,14.45),.10); tube(g,(sg*6.15,-1.2,13.2),(sg*6.15,.15,14.9),.07); tube(g,(sg*5.75,-1.25,13.25),(sg*5.55,.1,12.6),.05)
    w=part("wheel_"+d,P(sg*6.15,gy+.52,13.7)); 
    for z in (12.98,14.42):
        for dx in (-.36,.36): wheel("whA_"+d if z<13.7 else "whB_"+d,sg*6.15+dx,z,.52,.17) if False else None
    for nm,z in (("wheelA_",12.98),("wheelB_",14.42)):
        w=part(nm+d,P(sg*6.15,gy+.52,z))
        for dx in (-.36,.36): wheel(w,sg*6.15+dx,z,.52,.17)
    del M.PARTS["wheel_"+d]
    # the door: sawtooth edges, hinged on the outboard side
    n=part("mainDoor_"+d,P(sg*w1,bot(w1,13.6),13.6),(0,0,1)); S=[z0,z0+.9,z0+1.8,z0+2.7,z1]; zz=[0,.30,0,.30,0]
    for off,k,o in((-.006,"belly",-1),(.05,"white",1)): grid(n,[[q(x,bot(x,s)+off,s) for x in (w0-j2+ (0),(w0+w1)/2,w1)] for s,j2 in zip(S,zz)],out=(0,o,0),kind=k)
    n=part("noseDoor_"+d,P(sg*1.0,bot(1.0,4.8),4.8),(0,0,1))
    for off,k,o in((-.006,"belly",-1),(.04,"white",1)): grid(n,[[q(x,bot(x,s)+off,s) for x in (.01,.5,1.0)] for s in np.linspace(3.55,6.0,5)],out=(0,o,0),kind=k)
n=part("nosewell"); 
quad(n,P(-1,.1,3.55),P(1,.1,3.55),P(1,.1,6),P(-1,.1,6),"bay",(0,-1,0))
for x,o in((-1,1),(1,-1)): S=np.linspace(3.55,6,4); grid(n,[[P(x,.1,s) for s in S],[P(x,bot(x,s)+.01,s) for s in S]],out=(o,0,0),kind="bay")
for s,o in((3.55,1),(6,-1)): X=np.linspace(-1,1,5); grid(n,[[P(x,.1,s) for x in X],[P(x,bot(x,s),s) for x in X]],out=(0,0,o),kind="bay")
g=part("gear_nose",P(0,-.2,5.6)); gy=-M.WL
tube(g,(0,-.1,5.6),(0,-1.5,4.95),.12); tube(g,(0,-1.4,5.0),(0,gy+.42,4.75),.08,"chrome"); tube(g,(-.26,gy+.42,4.75),(.26,gy+.42,4.75),.06); tube(g,(0,-1.2,5.05),(0,-.15,4.2),.055); slab(g,(0,-1.25,4.85),(.16,.07,.05),"lamp")
w=part("wheel_nose",P(0,gy+.42,4.75)); wheel(w,-.27,4.75,.42,.13); wheel(w,.27,4.75,.42,.13)
# ------------------------------------------------------------------ flight deck
part("deck"); y0=-.05
quad("deck",P(-1.7,y0,2.6),P(1.7,y0,2.6),P(1.7,y0,6.3),P(-1.7,y0,6.3),"floor",(0,1,0)); X=np.linspace(-1.75,1.75,9); grid("deck",[[P(x,y0,6.3) for x in X],[P(x,top(x,6.3)-.02,6.3) for x in X]],out=(0,0,-1),kind="wall")
box("deck",P(0,.38,3.42),(1.45,.20,.16),"dash",rot((1,0,0),-14),.03); box("deck",P(0,.60,3.30),(1.47,.03,.22),"shroud",bev=.015); box("deck",P(0,.18,4.4),(.20,.22,.85),"dash",bev=.03)
for x in (-1.1,-.78,-.46,.46,.78,1.1): quad("deck",*[tuple(np.array(P(x,.38,3.605))+rot((1,0,0),-14)@V3(v)) for v in((-.13,.13,0),(.13,.13,0),(.13,-.13,0),(-.13,-.13,0))],"mfd",(0,.2,1),5.)
def seat(p,x,man):
    slab(p,(x,.52,5.02),(.27,.36,.07),"seat"); slab(p,(x,.95,5.02),(.15,.10,.07),"seat"); slab(p,(x,.16,4.72),(.27,.09,.28),"seat")
    if man: blob(p,(x,.48,4.80),(.25,.27,.16),"suit"); blob(p,(x,.86,4.76),(.14,.15,.16),"helmet"); blob(p,(x,.85,4.69),(.12,.08,.14),"visor")
seat("deck",-.62,False); seat("deck",.62,False); part("pilot"); seat("pilot",-.62,True); part("copilot"); seat("copilot",.62,True)
# air data ports and the star
SKIN=np.array((74,78,84.)); BEL=np.array((92,96,102.))
flat=dict(metal=(150,154,156),chrome=(206,210,214),lip=(44,46,50),duct=(30,31,34),fan=(16,17,19),edge=(48,50,54),seat=(54,58,54),suit=(78,88,66),helmet=(206,208,206),visor=(22,26,34),tyre=(34,34,36),hub=(190,192,192),lamp=(250,246,220),bay=(206,208,204),white=(214,216,212),bomb=(92,100,76),steel=(120,124,126),floor=(40,42,46),wall=(58,62,68),dash=(34,36,40),shroud=(24,25,28),mfd=(20,60,44),inner=(150,42,36),burner=(52,44,40),hot=(78,71,66))
rg=np.random.default_rng(2); font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",90)
def lab(t): 
    w=int(font.getlength(t)); im=Image.new("L",(w,110),0); ImageDraw.Draw(im).text((0,2),t,255,font=font); return np.array(im)/255.
MO=lab("MONOLITH"); NO=lab("88-0332")
def stamp(c,u,v,ok,im,col,a=.8):
    h,w=im.shape; m=(im[np.clip((v*h).astype(int),0,h-1),np.clip((u*w).astype(int),0,w-1)]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*100)%2**31)
    if k in("top","belly"):
        c=np.ones(X.shape+(3,))*(SKIN if k=="top" else BEL)
        c=c*(1+.035*np.sin(X*.8+Z*.55)+.030*np.sin(X*.33-Z*1.1)+.02*np.sin(X*2.1)*np.sin(Z*1.7))[...,None]
        ln=np.zeros(X.shape,bool); d=max(px,.018)
        a=ax*K-Z; b=ax*K+Z                                                       # panel joints run along the two sweep directions only
        for q in np.arange(-20,20,3.1): ln|=np.abs(a-q)<d
        for q in np.arange(3,40,4.3): ln|=(np.abs(b-q)<d)
        for q in (6.0,10.5,15.5,20.2): ln|=np.abs(ax-q)<d
        c=c*np.where(ln,.80,1.)[...,None]
        ed=Z-ax*K; c=np.where((ed<.55)[...,None],c*.80,c)                          # dark leading edge
        tape=np.abs(ed-.58)<.05; c=np.where(tape[...,None],c*1.22,c)
        if k=="top":
            hot=np.clip(1-np.abs(ax-3.95)/1.5,0,1)*np.clip((Z-15.2)/1.2,0,1); c=c*(1-.25*hot[...,None])
            w=(ax<1.72)&(Z>2.0)&(Z<4.9)&(Ny<.97); 
            y=np.abs(ax-7.0); c=stamp(c,(X-9.4)/3.4,(Z-10.2)/1.0+0,X>0,MO,(96,99,104)); c=stamp(c,(X+12.4)/2.8,(Z-10.6)/.9,X<0,NO,(96,99,104))
            tz=(np.abs(ax-5.35)<.03)&(Z>7)&(Z<15.5); c=np.where(tz[...,None],(120,44,40),c)
        c=c+r.normal(0,1.2,X.shape)[...,None]; return c
    if k=="glass": return np.ones(X.shape+(3,))*np.array((34,38,44.))+np.clip(Y-1.2,0,1)[...,None]*60
    c=np.ones(X.shape+(3,))*np.array(flat[k],float)
    if k=="duct": c=c*np.clip(1.5-(Z-7.2)/1.4,.3,1.4)[...,None]
    if k=="hot": c=c*(1-.35*np.clip((Z-15.4)/1.8,0,1)+.05*np.sin(X*26))[...,None]
    if k=="bay": c=c*(.82+.10*np.sin(Z*9)*np.sin(X*9)+.0*Y)[...,None]; c=np.where(((np.abs((Z*1.2)%1-.5)<.03)|(np.abs((Y*2.2)%1-.5)<.03))[...,None],c*.7,c)
    if k=="bomb": c=np.where((np.abs(Z-9.0)<.05)[...,None],(210,176,60),c)
    if k=="mfd": c=c*(1+1.6*((np.sin(U*31)*np.sin(V*23))>.35))[...,None]+(((np.abs(U-.5)<.02)|(np.abs(V-.5)<.02))[...,None]*np.array((40,150,90)))
    if k=="tyre": c=c*np.where(np.abs((V*9)%1-.5)<.08,.6,1.)[...,None]
    return c+r.normal(0,1.5,X.shape)[...,None]
M.finish("b2",painter,glass_alpha=150)
