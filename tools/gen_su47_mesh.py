# -*- coding: utf-8 -*-
"""Su-47 Berkut (S-37) in metres: length 22.6 with the probe, span 15.2, height 6.3, wing swept 20 degrees forward.
s = distance from the nose tip, x = half span, y over the wing plane."""
from hardlib import *
M.CG_S,M.WL=12.6,2.15
CGS=M.CG_S
W =smooth([(0,.02),(.25,.15),(.7,.33),(1.4,.52),(2.3,.68),(3.4,.82),(4.6,.92),(5.8,.98),(6.8,1.06),(7.6,1.30),(8.6,1.70),(9.8,2.02),(11.5,2.12),(15,2.12),(17.5,2.05),(19.4,1.90)])
YC=smooth([(0,-.30),(1,-.24),(2.5,-.12),(4.5,0),(7,.06),(19.4,0)])
TC=smooth([(0,-.28),(.25,-.13),(.7,.05),(1.4,.24),(2.3,.42),(3.4,.60),(4.6,.74),(5.8,.86),(7,1.02),(8.2,1.10),(10,1.02),(12,.86),(14.5,.66),(17,.44),(19.4,.22)])
BC=smooth([(0,-.32),(.25,-.45),(.7,-.60),(1.4,-.74),(2.3,-.86),(3.4,-.94),(4.6,-.98),(6,-.98),(7.5,-.94),(9,-.86),(12,-.70),(15,-.52),(17.5,-.38),(19.4,-.2)])
BW=smooth([(0,.02),(6.8,1.06),(8,1.14),(10,1.15),(13,1.05),(16,.85),(19.4,.6)])
EX=smooth([(0,.55),(5,.60),(6.8,.8),(8.6,1.25),(11,1.5),(19.4,1.7)])
PT=smooth([(0,0),(6.4,0),(7.6,.10),(10,.26),(14,.30),(17.5,.22),(19.4,.03)])
NT=smooth([(0,0),(10,0),(12.5,.22),(15.5,.42),(18,.40),(19.4,.34)])
def body(x,s,up):
    w=W(s); f=min(1.0,abs(x)/w); yc=YC(s); b=w if s<=6.8 else min(w,BW(s)); g=min(1.0,abs(x)/b)
    if up:
        hump=(TC(s)-yc)*max(0,1-g*g)**EX(s); pl=PT(s)*max(0,1-f**4)**.8; nac=NT(s)*math.exp(-((abs(x)-1.02)/.50)**2)*max(0,1-f**6)
        return yc+(hump**3+pl**3+nac**3)**(1/3)
    e=.52 if s<6 else .52+min(1,(s-6)/3)*.28
    return yc-((max(0,yc-BC(s))*max(0,1-g**2.2)**e)**3+(PT(s)*.8*max(0,1-f**4)**.8)**3)**(1/3)
SS=[0,.1,.25,.45,.7,1,1.4,1.85,2.3,2.8,3.4,4,4.6,5.2,5.8,6.3,6.8,7.2,7.6,8,8.4,8.8,9.3,9.8,10.4,11,11.8,12.6,13.4,14.2,15,15.8,16.6,17.4,18.1,18.8,19.4]
NCc=15; fr=[math.sin(math.pi/2*(k/NCc))*.55+.45*k/NCc for k in range(NCc+1)]; cols=[-f for f in fr[::-1]]+fr[1:]
part("body")
grid("body",[[P(c*W(s),body(c*W(s),s,True),s) for c in cols] for s in SS],out=(0,1,0),kind="top",den=1.2)
grid("body",[[P(c*W(s),body(c*W(s),s,False),s) for c in cols] for s in SS],out=(0,-1,0),kind="belly",den=1.2)
part("probe"); grid("probe",[[P(r*math.cos(a),-.30+r*math.sin(a),s) for a in np.linspace(0,2*math.pi,7)[:-1]] for s,r in ((-1.5,.006),(-.9,.018),(-.3,.026),(.12,.05))],True,"metal")
# ---------------------------------------------------- engines side by side, quarter-round inlets under the root extensions
NX=smooth([(8.4,1.36),(10,1.34),(13,1.14),(16,1.02),(19.6,1.0)]); NY=smooth([(8.4,-.52),(10,-.54),(12.5,-.52),(15,-.36),(17.5,-.18),(19.6,-.10)])
NW=smooth([(8.4,.60),(10,.64),(12.5,.70),(15,.72),(17.5,.70),(19.6,.64)]); NH=smooth([(8.4,.56),(10,.62),(12.5,.66),(15,.70),(17.5,.70),(19.6,.64)]); NE=smooth([(8.4,3.4),(10,3.2),(12.5,2.8),(15,2.3),(17.5,2.05),(19.6,2)])
def nrib(sg,s,inset=0,n=28):
    r=[]
    for k in range(n):
        a=2*math.pi*(k+.5)/n; c,q=math.cos(a),math.sin(a); e=2/NE(s); u=math.copysign(abs(c)**e,c); v=math.copysign(abs(q)**e,q); fade=max(0,1-(s-8.4)/2.2)
        r.append(P(sg*(NX(s)+u*(NW(s)-inset)),NY(s)+v*(NH(s)-inset),s+fade*(-.34*v+.10*u)))
    return r
for sg,d in ((-1,"l"),(1,"r")):
    n=part("nacelle_"+d)
    grid(n,[nrib(sg,s) for s in (8.4,8.55,9.0,9.7,10.6,11.6,12.8,14,15.2,16.4,17.6,18.6,19.6)],True,"nac")
    grid(n,[nrib(sg,8.4),nrib(sg,8.4,.05)],True,"lip",(0,0,-1)); grid(n,[nrib(sg,8.4+q,.05+q*.05) for q in (0,.25,.7,1.4,2.2)],True,"duct","in",.5); grid(n,[nrib(sg,10.6,.15),nrib(sg,10.6,.50)],True,"fan",(0,0,-1))
    x,y=NX(19.6),NY(19.6); z=part("nozzle_"+d,P(sg*x,y,19.5))
    def ring(s,r,n=32,ser=0): return [P(sg*x+math.cos(2*math.pi*k/n)*r,y+math.sin(2*math.pi*k/n)*r,s+(ser if k%2 else 0)) for k in range(n)]
    grid(z,[ring(19.45,.62),ring(19.7,.645),ring(20.05,.63),ring(20.4,.57),ring(20.66,.50,ser=.09)],True,"nozzle",den=1.6)
    grid(z,[ring(20.66,.50,ser=.09),ring(20.65,.47),ring(20.1,.38),ring(19.8,.53),ring(19.5,.53)],True,"hot","in"); grid(z,[ring(19.51,.53),ring(19.51,.02)],True,"burner",(0,0,1))
    f=part("flame_"+d,P(sg*x,y,19.5)); grid(f,[ring(s,r,16) for s,r in ((19.8,.38),(20.7,.42),(21.8,.35),(23.1,.22),(24.4,.02))],True,"flame")
    # tail booms carrying the fins and the stabilators; the left one is longer, as on the prototype
    L=21.1 if sg<0 else 20.2; bw=smooth([(13.0,.03),(14.2,.22),(16,.32),(18.5,.30),(L-.4,.20),(L,.03)]); bh=smooth([(13,.03),(14.2,.22),(16,.32),(18.5,.29),(L-.4,.18),(L,.03)])
    n=part("boom_"+d); grid(n,[[P(sg*1.98+math.cos(a)*bw(s),.06+math.sin(a)*bh(s),s) for a in np.linspace(0,2*math.pi,17)[:-1]] for s in np.linspace(13,L,13)],True,"skin")
# ------------------------------------------------------------------ flying surfaces
def skew(name,prof,xs,fa,fb,m=6,tc=.045,kt="top",kb="belly",caps=(1,1),y=lambda x:0.):
    """lifting surface between chord fractions; prof(x) -> (leading edge, trailing edge)"""
    U,L=[],[]; sg=1 if xs[-1]>0 else -1
    for x in xs:
        l,t=prof(abs(x)); c=t-l; a,b=fa(abs(x)),fb(abs(x)); fs=[a+(b-a)*(1-math.cos(math.pi*i/m))/2 for i in range(m+1)]
        U.append([P(x,y(abs(x))+M.T(f)*tc*c*.5+.004,l+c*f) for f in fs]); L.append([P(x,y(abs(x))-M.T(f)*tc*c*.5-.004,l+c*f) for f in fs])
    grid(name,U,out=(0,1,0),kind=kt); grid(name,L,out=(0,-1,0),kind=kb)
    for A0,B0,o in ((U[0],L[0],(-sg,0,0)),(U[-1],L[-1],(sg,0,0)),([r[0] for r in U],[r[0] for r in L],(0,0,-1)),([r[-1] for r in U],[r[-1] for r in L],(0,0,1))): grid(name,[A0,B0],out=o,kind="edge")
def hinge(sg,prof,x0,x1,f,y=0.):
    q=[np.array(P(sg*x,y,prof(x)[0]+f(x)*(prof(x)[1]-prof(x)[0]))) for x in (x0,x1)]; a=q[1]-q[0]; return tuple(q[0]),tuple(a if a[0]>0 else -a)
X0,X1=2.45,7.58
wing=lambda x:(12.15-.40*(x-X0),17.35-.86*(x-X0))
zero=lambda x:0.; one=lambda x:1.
for sg,d in ((-1,"l"),(1,"r")):
    n=part("wing_"+d); c=lambda x:wing(x)[1]-wing(x)[0]; S=lambda a,b,k:[sg*x for x in np.linspace(a,b,k)]
    LF=lambda x:.55/c(x); TF=lambda x:1-(1.25-.12*(x-X0))/c(x)
    skew(n,wing,S(1.75,X0+.1,3),zero,one,12); skew(n,wing,S(X0+.1,7.0,8),LF,TF,8); skew(n,wing,S(7.0,X1,3),zero,one,8)
    p,a=hinge(sg,wing,X0+.1,7.0,LF); part("lef_"+d,p,a); skew("lef_"+d,wing,S(X0+.12,6.99,7),zero,lambda x:LF(x)-.002,4)
    p,a=hinge(sg,wing,X0+.1,4.9,TF); part("flap_"+d,p,a); skew("flap_"+d,wing,S(X0+.12,4.89,4),lambda x:TF(x)+.002,one,4)
    p,a=hinge(sg,wing,4.9,7.0,TF); part("aileron_"+d,p,a); skew("aileron_"+d,wing,S(4.91,6.98,4),lambda x:TF(x)+.002,one,4)
    # root extension: a sharp 75 degree strake from the canard to the wing
    def strake(x): q=(x-1.0)/1.55; return (7.6+4.6*q**1.15,13.2)
    skew("wing_"+d,strake,S(1.0,2.55,7),zero,one,8,tc=.028)
    can=lambda x:(7.85+1.18*(x-1.35),9.85+.72*(x-1.35)); part("canard_"+d,P(sg*1.35,.16,9.0)); skew("canard_"+d,can,S(1.35,3.75,6),zero,one,10,tc=.05,y=lambda x:.16)
    stb=lambda x:(17.7+1.02*(x-2.1),20.35+.38*(x-2.1)); part("stab_"+d,P(sg*2.1,0,19.2)); skew("stab_"+d,stb,S(2.1,4.35,6),zero,one,10,tc=.05)
    # fins canted three degrees, with a rudder
    k=math.radians(3); up=np.array((sg*math.sin(k),math.cos(k),0)); nv=np.array((sg*math.cos(k),-math.sin(k),0)); base=np.array(P(sg*1.98,.20,0))
    fin=lambda h:(15.0+.92*h+(.22 if h>3.6 else 0),19.45+.28*h)
    H=[0,.6,1.3,2.1,2.9,3.5,3.78]
    def frow(h,off=0): l,t=fin(h); return (tuple(base+up*h+np.array((0,0,l))),t-l,tuple(nv))
    part("tail_"+d); surface("tail_"+d,[frow(h) for h in H[:1]+[.25]],0,1,10,"fin","fin",tc=.055); surface("tail_"+d,[frow(h) for h in [.25,.6,1.3,2.1,2.9]],0,.70,9,"fin","fin",tc=.055); surface("tail_"+d,[frow(h) for h in [2.9,3.5,3.78]],0,1,10,"fin","fin",tc=.055)
    a0=base+up*.25+np.array((0,0,fin(.25)[0]+.70*(fin(.25)[1]-fin(.25)[0]))); a1=base+up*2.9+np.array((0,0,fin(2.9)[0]+.70*(fin(2.9)[1]-fin(2.9)[0])))
    part("rudder_"+d,tuple(a0),tuple(a1-a0)); surface("rudder_"+d,[frow(h) for h in [.27,.9,1.6,2.3,2.88]],.703,1,5,"fin","fin",tc=.055)
    # missiles on the pylons: 1 = long R-77 under the wing, 2 = guided bombs under the body
    def missile(nm,x,y,s,L,r,k,fins,col="msl"):
        part(nm); c=P(x,y,s); lathe(nm,[(0,.003),(.12*L/3.6,r*.55),(.35*L/3.6,r),(L*.97,r),(L,.8*r),(L+.004,.003)],col,14,"z",c)
        for z,h,w,sw in fins:
            for q in range(4):
                b=math.radians(45+90*q); cc,sn=math.cos(b),math.sin(b); quad(nm,*[P(x+cc*R,y+sn*R,s+zz) for R,zz in((r*.9,z),(r+h,z+sw),(r+h,z+w),(r*.9,z+w))],col,(-sn,cc,0))
    i0=0 if sg<0 else 1
    for j,x in enumerate((5.6,4.2)):
        l,t=wing(x); z=l+.35; box("wing_"+d,P(sg*x,-.24,z+1.05),(.045,.17,1.0),"skin",bev=.02); missile("st1_%d"%(i0+2*j),sg*x,-.52,z-.55,3.6,.10,"msl",((1.3,.12,1.0,.35),(3.2,.22,.32,.18)))
    box("wing_"+d,P(sg*2.75,-.26,14.1),(.05,.18,1.0),"skin",bev=.02); missile("st2_%d"%i0,sg*2.75,-.68,12.7,3.1,.20,"bomb",((.35,.16,.35,.2),(2.45,.26,.55,.2)),"bomb")
    # wing tip rail with a short missile
    box("wing_"+d,P(sg*(X1+.04),0,11.6),(.05,.06,1.5),"metal",bev=.02); missile("st1_%d"%(i0+4),sg*(X1+.20),0,10.0,2.9,.085,"msl",((.35,.13,.25,.12),(2.45,.20,.40,.2)))
# ------------------------------------------------------------------ cockpit
CW=smooth([(3.75,.08),(4.1,.34),(4.7,.47),(5.5,.53),(6.5,.50),(7.4,.38),(8.2,.14)]); CT=smooth([(3.75,.64),(4.1,.90),(4.7,1.20),(5.3,1.42),(5.9,1.49),(6.6,1.43),(7.4,1.27),(8.2,1.10)])
def crib(s,o=0,n=18):
    w=CW(s)+o; b=body(w,s,True)-.05; return [P(-math.cos(math.pi*k/n)*w,b+math.sin(math.pi*k/n)**.86*(CT(s)+o-b),s) for k in range(n+1)]
part("windscreen"); grid("windscreen",[crib(s) for s in (3.75,3.9,4.1,4.4,4.7,4.95)],kind="glass",out=(0,1,0),den=1.5)
part("canopy"); grid("canopy",[crib(s) for s in (4.95,5.25,5.6,6,6.4,6.8,7.2)],kind="glass",out=(0,1,0),den=1.5); grid("canopy",[crib(s,.006) for s in (7.2,7.5,7.85,8.2)],kind="top",out=(0,1,0))
part("frame"); grid("frame",[crib(s,.014) for s in (4.88,4.95)],kind="frame",out=(0,1,0)); grid("canopy",[crib(s,.014) for s in (4.96,5.03)],kind="frame",out=(0,1,0)); grid("canopy",[crib(s,.012) for s in (7.12,7.21)],kind="frame",out=(0,1,0))
part("pilot"); yy=.20
slab("pilot",(0,.72+yy,6.20),(.22,.26,.07),"seat"); slab("pilot",(0,1.02+yy,6.20),(.13,.08,.08),"seat"); slab("pilot",(0,.66+yy*.7,5.10),(.33,.10,.09),"seat"); blob("pilot",(0,.70+yy,5.98),(.24,.22,.15),"suit"); blob("pilot",(0,.97+yy,5.96),(.13,.14,.15),"helmet"); blob("pilot",(0,.96+yy,5.89),(.112,.075,.13),"visor")
part("irst"); blob("irst",(.22,body(.22,3.6,True)+.05,3.6),(.12,.12,.13),"irst")
box("body",P(-.98,.12,8.2),(.05,.07,.42),"metal",bev=.03)                                 # gun fairing in the left root
# ------------------------------------------------------------------ landing gear
G=-M.WL
g=part("gear_nose",P(0,-.60,7.0)); tube(g,(0,-.60,7.0),(0,-1.4,7.0),.09); tube(g,(0,-1.3,7.0),(0,G+.35,7.0),.06,"chrome"); tube(g,(-.24,G+.35,7.0),(.24,G+.35,7.0),.045); tube(g,(0,-1.25,6.97),(0,-.7,6.1),.04); slab(g,(0,-1.1,6.88),(.12,.06,.04),"lamp")
w=part("wheel_nose",P(0,G+.35,7.0)); wheel(w,-.22,7.0,.35,.11); wheel(w,.22,7.0,.35,.11)
for sg,d in ((-1,"l"),(1,"r")):
    part("noseDoor_"+d,P(sg*.32,-.95,7.0),(0,0,1)); grid("noseDoor_"+d,[[P(sg*x,body(x,s,False)-.012,s) for x in np.linspace(.01,.32,4)] for s in np.linspace(6.0,7.35,6)],kind="belly",out=(0,-1,0))
    g=part("gear_"+d,P(sg*2.0,-.25,13.9)); tube(g,(sg*2.0,-.2,13.9),(sg*2.18,-1.15,14.0),.11); tube(g,(sg*2.18,-1.1,14.0),(sg*2.24,G+.52,14.05),.075,"chrome"); tube(g,(sg*2.05,G+.52,14.05),(sg*2.40,G+.52,14.05),.06); tube(g,(sg*2.16,-1.05,13.98),(sg*2.0,-.3,12.9),.045)
    w=part("wheel_"+d,P(sg*2.38,G+.52,14.05)); wheel(w,sg*2.38,14.05,.52,.17)
    part("mainDoor_"+d,P(sg*2.42,-.16,13.6),(0,0,1)); grid("mainDoor_"+d,[[P(sg*x,-.20-.02*(2.42-x),s) for x in (1.85,2.15,2.42)] for s in (12.7,13.6,14.6)],kind="belly",out=(0,-1,0))
# instrument panel for the pilot's own eyes
def panel(s,y,w):
    part("dash"); box("dash",P(0,y,s),(w,.10,.10),"dash",rot((1,0,0),-12),.02); box("dash",P(0,y+.115,s-.06),(w*1.02,.018,.17),"dash",bev=.012)
    R=rot((1,0,0),-12)
    for x in (-w*.62,0,w*.62): quad("dash",*[tuple(np.array(P(x,y,s))+R@V3((a*.10,b*.075,.103))) for a,b in((-1,1),(1,1),(1,-1),(-1,-1))],"mfd",(0,.2,1),4.)
    box("dash",P(0,y+.17,s-.12),(.09,.045,.10),"dash",bev=.01)
    for sg in(-1,1): quad("dash",*[P(sg*.075,y+a,s-.13+b) for a,b in((.20,.0),(.20,.05),(.40,.13),(.40,.08))],"dash",(sg,0,0)) if False else None
    quad("dash",P(-.10,y+.215,s-.15),P(.10,y+.215,s-.15),P(.10,y+.36,s-.03),P(-.10,y+.36,s-.03),"glass",(0,.4,1))
panel(5.30,.90,.42)
# ------------------------------------------------------------------ paint: the blue-black of the prototype, white radome and tips
flat=dict(dash=(38,40,44),mfd=(18,58,42),metal=(170,174,178),chrome=(222,226,230),lip=(92,98,108),duct=(34,36,41),edge=(40,44,54),seat=(50,54,52),suit=(74,84,66),helmet=(226,229,232),visor=(24,28,36),irst=(34,40,58),tyre=(38,38,40),hub=(96,140,104),lamp=(250,246,220),frame=(38,42,50),burner=(120,66,40),fan=(26,28,32),msl=(222,224,222),bomb=(120,136,132))
font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",110); nm=Image.new("L",(170,130),0); ImageDraw.Draw(nm).text((8,0),"01",255,font=font); nm=np.array(nm)
def star(u,v,r):
    a=np.arctan2(u,v); d=np.hypot(u,v)/r; k=math.pi/5; q=np.abs(((a+k)%(2*k))-k); x,y=d*np.cos(q),d*np.sin(q); bx,by=.382*math.cos(k),.382*math.sin(k); return (bx-1)*y-by*(x-1)
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*100)%2**31); p=g["part"]
    if k in("top","belly","skin","nac","fin"):
        c=np.ones(X.shape+(3,))*np.array((44,50,64.) if k!="belly" else (40,45,57.))
        c=c*(1+.05*np.sin(Z*1.9+X*1.1)+.04*np.sin(Z*.7-X*2.6))[...,None]
        ln=np.zeros(X.shape,bool); q0=max(px,.012)
        if k!="fin":
            for q in (3.1,4.9,6.6,8.1,9.6,11.2,12.8,14.4,16.0,17.6,18.9): ln|=np.abs(Z-q)<q0
            for q in (.62,1.6,2.9,4.1,5.3,6.4): ln|=(np.abs(ax-q)<q0)&(Z>7.4)
        else:
            for q in (1.2,2.2,3.1): ln|=np.abs(Y-q)<q0
        c=np.where(ln[...,None],c*1.38,c)
        if p=="body": n=np.clip((1.95-Z)*40,0,1)[...,None]; c=c*(1-n)+np.array((222,225,226.))*n
        if k=="fin": n=np.clip((Y-3.10)*40,0,1)[...,None]; c=c*(1-n)+np.array((222,225,226.))*n
        if p.startswith("canard"): e=(Z-(7.85+1.18*(ax-1.35)))<.16; c=np.where(e[...,None],(214,218,220),c)
        if p.startswith("boom"): n=np.clip((Z-20.55)*40,0,1)[...,None]*(X[...,None]<0); c=c*(1-n)+np.array((222,225,226.))*n
        def mark(uu,vv,rr):
            nonlocal c
            for q,col in ((rr*1.24,(236,238,238)),(rr*1.0,(204,30,34))): c=np.where((star(uu,vv,q)>0)[...,None],np.array(col,float),c)
        if k in("top","belly") and p.startswith("wing"): mark(ax-5.35,-(Z-13.45),.46)
        if k=="fin": mark(Z-17.75,Y-1.75,.36)
        if k=="belly" and p=="body" or k=="top" and p=="body":
            uu=np.where(X<0,(Z-3.05)/.80,1-(Z-3.05)/.80); vv=1-(Y+.62)/.56; ok=(uu>0)&(uu<1)&(vv>0)&(vv<1)&(np.abs(Ny)<.9)
            t=nm[np.clip((vv*130).astype(int),0,129),np.clip((uu*170).astype(int),0,169)]>120; c=np.where((ok&t)[...,None],np.array((230,232,232.)),c)
        if p=="body" and k=="top": q=(ax<.42)&(Z>4.6)&(Z<7.2); c=np.where(q[...,None],np.array((34,38,42.)),c)
        c=c*(1-.25*np.clip((Z-18.2)/1.4,0,1)*(ax<2.0))[...,None]
        e=(np.minimum(U,1-U)*g["w"]<.012)|(np.minimum(V,1-V)*g["h"]<.012)
        if any(p.startswith(q) for q in("wing","lef","flap","ail","can","stab","noseD","mainD","rudd")): c=np.where(e[...,None],c*.6,c)
        return c+r.normal(0,1.0,X.shape)[...,None]
    if k=="glass": t=np.clip((Y-.7)/.7,0,1)[...,None]; return np.array((84,80,60.))*(1-t)+np.array((150,146,118.))*t
    if k in("nozzle","hot"):
        t=np.clip((Z-19.45)/1.2,0,1)[...,None]; c=np.array((140,136,132.))*(1-t)+np.array((86,76,72.))*t; c=c*np.where(np.abs((U*32)%1-.5)>.44,.55,1.)[...,None]
        for q in (19.7,20.05,20.4): c=c*np.where(np.abs(Z-q)<.012,.6,1.)[...,None]
        return c*.42 if k=="hot" else c
    if k=="flame": t=np.clip((Z-19.8)/4.4,0,1)[...,None]; return np.array((190,205,255.))*(1-t)+np.array((255,120,40.))*t
    c=np.ones(X.shape+(3,))*np.array(flat[k],float)
    if k=="duct": c=c*np.clip(1.1-(Z-8.4)/1.6,.12,1)[...,None]
    if k=="mfd": c=c*(1+1.5*((np.sin(U*31)*np.sin(V*23))>.35))[...,None]+(((np.abs(U-.5)<.02)|(np.abs(V-.5)<.02))[...,None]*np.array((40,150,90)))
    if k=="tyre": c=c*np.where(np.abs((V*9)%1-.5)<.08,.6,1.)[...,None]
    if k=="msl": c=np.where(((V>.52)&(V<.55)|(V>.30)&(V<.325))[...,None],(150,40,36),c)
    return c+r.normal(0,1.2,X.shape)[...,None]
M.finish("su47",painter)
