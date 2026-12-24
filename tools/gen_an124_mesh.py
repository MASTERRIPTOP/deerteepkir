# -*- coding: utf-8 -*-
"""MONOLITH An-124 "Ruslan" in METRES and in full size: 69 long, 73 across, 21 high. y = height above the ground on the wheels.
The nose swings up, the front ramp unfolds, the tail opens; the hold inside is real: 6.4 wide, 4.4 high, floor at 2.05."""
from helilib import *
import helilib as L
S0=33.0; setup(S0); M.TEX=4096
FL_Y,HW,CEIL,HOLD0,HOLD1=2.05,3.2,6.45,8.6,46.0          # hold: floor, half width, ceiling, first and last station
SPLIT=6.62                                                # the nose opens below this height
W_=smooth([(0,.12),(.5,.95),(1.5,1.75),(3,2.55),(5,3.25),(7.5,3.72),(10,3.85),(44,3.85),(50,3.45),(56,2.55),(61,1.55),(65,.70),(67.4,.16)])
T_=smooth([(0,4.35),(.5,5.05),(1.5,5.75),(3,6.45),(4.2,7.15),(5.4,8.35),(6.6,9.10),(8.5,9.55),(12,9.70),(44,9.70),(50,9.62),(56,9.40),(61,9.05),(65,8.70),(67.4,8.35)])
B_=smooth([(0,4.05),(.5,3.30),(1.5,2.60),(3,1.95),(5,1.45),(7.5,1.18),(10,1.10),(43,1.10),(46,1.35),(50,2.55),(56,5.05),(61,6.75),(65,7.75),(67.4,8.12)])
EU,EL=(lambda s:2.3+.5*min(1,s/9)),(lambda s:2.4+1.2*min(1,s/8)-1.2*max(0,min(1,(s-44)/12)))
def ymid(s): b,t=B_(s),T_(s); return b+(t-b)*(.40+.10*max(0,min(1,(s-44)/14)))
def pt(s,a,o=0.):
    """a runs round the section from the right side over the top; o = offset outwards."""
    c,q=math.cos(a),math.sin(a); e=2/(EU(s) if q>=0 else EL(s)); m=ymid(s); h=(T_(s)-m) if q>=0 else (m-B_(s))
    return Pt(math.copysign(abs(c)**e,c)*(W_(s)+o),m+math.copysign(abs(q)**e,q)*(h+o),s)
def ang(s,y):
    """Angle on the right side at which the section reaches this height."""
    m=ymid(s); h=(T_(s)-m) if y>=m else (m-B_(s)); q=max(-1,min(1,(y-m)/h)); e=2/(EU(s) if q>=0 else EL(s)); return math.asin(math.copysign(abs(q)**(1/e),q))
def ring(p,ss,o=0.,n=56,kind="skin",**k): grid(p,[[pt(s,a,o) for a in np.linspace(0,2*math.pi,n+1)[:-1]] for s in ss],True,kind,**k)
def arc(p,ss,lo,hi,n=30,o=0.,kind="skin",out=(0,1,0),**k):
    """Part of the section between two angles given as functions of the station."""
    grid(p,[[pt(s,a,o) for a in np.linspace(lo(s),hi(s),n+1)] for s in ss],kind=kind,out=out,**k)
# ---------------------------------------------------------------- nose that swings up
NOSE=8.4; ysp=lambda s:min(T_(s)-.02,SPLIT); up=lambda s:ang(s,ysp(s)) if T_(s)>SPLIT+.03 else math.pi/2
SE=min((s for s in np.arange(2.5,4.5,.002) if T_(s)>SPLIT+.031))
part("visor",Pt(0,SPLIT+.05,6.6),(1,0,0)); vs_=[0,.12,.3,.6,1,1.5,2.1,2.8,SE-.004,SE,SE+.08,3.7,4.0,4.6,5.3,6.0,6.8,7.6,NOSE]
arc("visor",vs_,lambda s:math.pi-up(s),lambda s:2*math.pi+up(s),46,out=(0,-1,-.3),den=1.15); caps("visor",[pt(0,a) for a in np.linspace(0,2*math.pi,25)[:-1]],"skin")
arc("visor",[2.6,3.4,4.0,4.6,5.3,6.0,6.8,7.6,NOSE],lambda s:math.pi-up(s),lambda s:2*math.pi+up(s),40,-.22,"inner",(0,1,0),den=.7)
grid("visor",[[pt(NOSE,a,o) for a in np.linspace(math.pi-up(NOSE),2*math.pi+up(NOSE),41)] for o in (0,-.22)],kind="frame",out=(0,0,1))
for s in (3.6,4.8,6.0,7.2): grid("visor",[[pt(s+d,a,-.24-e) for a in np.linspace(math.pi-up(s),2*math.pi+up(s),33)] for d,e in ((-.06,0),(-.06,.12),(.06,.12),(.06,0))],kind="rib",out=(0,1,0),den=.6)
for sg in (-1,1): cyl("visor",Pt(sg*1.05,5.9,7.4),Pt(sg*1.05,3.1,3.6),.09,"steel",10); M.blob("visor",(sg*1.35,2.55,2.25),(.22,.16,.14),"lampg",12,8)
# ---------------------------------------------------------------- flight deck above it
part("body"); ds=[SE,SE+.08,3.7,3.95,4.35,4.7,5.1,5.6,6.1,6.6,7.2,7.8,NOSE]; hi=lambda s:ang(s,max(SPLIT,min(T_(s)-.01,SPLIT)))
arc("body",ds,lambda s:up(s),lambda s:math.pi-up(s),32,out=(0,1,-.3),den=1.3)
grid("body",[[Pt(x*(abs(pt(s,up(s))[0])-.03),SPLIT+.01,s) for x in np.linspace(-1,1,9)] for s in ds],kind="dark",out=(0,-1,0),den=.5)
# ---------------------------------------------------------------- fuselage; the belly is open where the tail doors are
SS=[NOSE,9.2,10,12,14,17,20,24,28,32,36,40,43,45.5]
ring("body",SS,den=1.0)
TAIL1=57.6; yd=lambda s:B_(s)+(ymid(s)-B_(s))*np.interp(s,[45.5,47,52,56,TAIL1],[.42,.62,.66,.52,.10]); sd=lambda s:ang(s,yd(s)); ts=[45.5,46.5,48,49.5,51,52.5,54,55.5,56.6,TAIL1]
arc("body",ts,lambda s:sd(s),lambda s:math.pi-sd(s),44); ring("body",[TAIL1,59,61,63,64.6,66,66.9,67.4],n=44); caps("body",[pt(67.4,a) for a in np.linspace(0,2*math.pi,25)[:-1]],"dark",(0,0,1))
for sg,d in ((-1,"l"),(1,"r")):                       # clamshells under the tail, hinged along their upper edge
    a=pt(46.2,sd(46.2)); b=pt(56,sd(56)); a,b=[(sg*p[0],p[1],p[2]) for p in (a,b)]; part("petal_"+d,a,tuple(V3(b)-V3(a)))
    for o,k,w in ((0.,"skin",-1),(-.16,"inner",1)): grid("petal_"+d,[[(sg*p[0],p[1],p[2]) for p in [pt(s,t,o) for t in np.linspace(-math.pi/2,sd(s),13)]] for s in ts],kind=k,out=(sg*w*.4,w,0))
    grid("petal_"+d,[[(sg*p[0]+(0 if o else 0),p[1],p[2]) for p in [pt(s,-math.pi/2,o) for s in ts]] for o in (0.,-.16)],kind="frame",out=(-sg,0,0))
# ---------------------------------------------------------------- the hold
def inner(s0,s1,ends):
    ss=np.linspace(s0,s1,int((s1-s0)/3)+2); prof=[(-HW,FL_Y),(-HW,4.4),(-HW+.05,5.4),(-2.6,CEIL-.18),(-1.7,CEIL),(0,CEIL+.06),(1.7,CEIL),(2.6,CEIL-.18),(HW-.05,5.4),(HW,4.4),(HW,FL_Y)]
    for a,b in zip(prof,prof[1:]): grid("body",[[Pt(*a,s),Pt(*b,s)] for s in ss],kind="inner",out=(-(a[0]+b[0])/2,-(a[1]+b[1])/2+4.2,0),den=.55)
    grid("body",[[Pt(x,FL_Y,s) for x in np.linspace(-HW,HW,7)] for s in ss],kind="floor",out=(0,1,0),den=.8)
    for s in np.arange(s0+.6,s1,2.05):
        for sg in (-1,1): box("body",Pt(sg*(HW-.05),4.1,s),(.06,1.95,.07),"rib")
        box("body",Pt(0,CEIL-.02,s),(2.5,.07,.07),"rib")
inner(HOLD0-.2,HOLD1,0)
for s,o in ((NOSE,-1),(HOLD1,1)):                      # the frame between skin and hold
    n=40; A_=np.linspace(0,2*math.pi,n+1)[:-1]; q=[pt(s,a,-.01) for a in A_]; h=[Pt(max(-HW,min(HW,p[0])),max(FL_Y,min(CEIL,p[1])),s) for p in q]; grid("body",[q,h],True,"frame",(0,0,o))
for sg in (-1,1):
    grid("body",[[Pt(sg*(HW-.42),FL_Y+.46,s),Pt(sg*(HW-.02),FL_Y+.46,s)] for s in (14,40)],kind="bench",out=(0,1,0)); grid("body",[[Pt(sg*(HW-.42),FL_Y+.46,s),Pt(sg*(HW-.42),FL_Y+.34,s)] for s in (14,40)],kind="bench",out=(-sg,0,0))
    cyl("body",Pt(sg*2.35,CEIL-.22,HOLD0),Pt(sg*2.35,CEIL-.22,HOLD1),.07,"yellow",8)
    for s in np.arange(10,46,3.1): box("body",Pt(sg*1.4,CEIL-.03,s),(.16,.025,.45),"lampw")
    for s in np.arange(10,45.5,2.4): lathe("body",[(FL_Y+.004,.10),(FL_Y+.02,.09),(FL_Y+.021,.04)],"steel",10,"y",(sg*2.55,0,s-S0))
for s in (15,31): box("body",Pt(0,CEIL-.28,s),(2.5,.10,.22),"yellow",bev=.03); box("body",Pt(.8,CEIL-.52,s),(.30,.16,.24),"dark",bev=.04); cyl("body",Pt(.8,CEIL-.66,s),Pt(.8,CEIL-1.3,s),.02,"steel",6)
# front ramp in two leaves, standing folded behind the nose; rear ramp of one leaf that also closes the hold
part("rampf1",Pt(0,FL_Y,HOLD0-.25),(1,0,0)); box("rampf1",Pt(0,FL_Y-.07,HOLD0-2.35),(HW-.1,.07,2.1),"floor"); [box("rampf1",Pt(0,FL_Y+.02,HOLD0-.7-i*.42),(HW-.25,.018,.035),"steel") for i in range(9)]
part("rampf2",Pt(0,FL_Y,HOLD0-4.45),(1,0,0)); box("rampf2",Pt(0,FL_Y-.06,HOLD0-6.35),(HW-.1,.055,1.9),"floor"); [box("rampf2",Pt(0,FL_Y+.02,HOLD0-4.8-i*.42),(HW-.25,.018,.035),"steel") for i in range(8)]
part("rampr",Pt(0,FL_Y,HOLD1),(1,0,0)); box("rampr",Pt(0,FL_Y-.08,HOLD1+3.4),(HW-.25,.08,3.4),"floor"); [box("rampr",Pt(0,FL_Y+.02,HOLD1+.3+i*.42),(HW-.4,.018,.035),"steel") for i in range(16)]
# ---------------------------------------------------------------- wing: high, swept, drooping towards the tips
FW=(0,.012,.04,.10,.20,.33,.48,.66); SLAT=.0
LEs=smooth([(0,20.6),(3.6,22.6),(14,29.4),(26,37.3),(36.6,44.4)]); CH=smooth([(0,15.4),(3.6,13.9),(14,9.0),(26,6.3),(36.6,3.7)]); WY=lambda x:9.18-.052*x-.0003*x*x; TH=lambda x:(1.75 if x<2 else 1.68-.036*(x-2))
def foil(f): return M.T(f)/.52
def wing(p,xs,sg,f0,f1,n,kind="wing",dy=0.):
    fs=[f0+(f1-f0)*(1-math.cos(math.pi*i/n))/2 for i in range(n+1)] if f0==0 else list(np.linspace(f0,f1,n+1)); P_=lambda x,f,u:Pt(sg*x,WY(x)+dy+u*TH(x)*CH(x)/CH(3.6)*foil(f)*.5*(1.18 if u>0 else .82)+.10*math.sin(math.pi*f)*0,LEs(x)+CH(x)*f)
    for u in (1,-1): grid(p,[[P_(x,f,u) for f in fs] for x in xs],kind=kind,out=(0,u,0),den=.95)
    for f,o in ((f0,-1),(f1,1)):
        if f>0: grid(p,[[P_(x,f,u) for x in xs] for u in (1,-1)],kind=kind,out=(0,0,o),den=.6)
    for x,o in ((xs[0],-1),(xs[-1],1)): grid(p,[[P_(x,f,u) for f in fs] for u in (1,-1)],kind=kind,out=(sg*o,0,0),den=.6)
XW=[0,1.8,3.6,6,9,12,15,18,21,24,27,30,33,35.6,36.6]
for sg,d in ((-1,"l"),(1,"r")):
    wing("body",XW,sg,0,.70,12); grid("body",[[Pt(sg*(3.55-.35*q),WY(3.6)-1.35*(1-q)+.35*q*0,s) for q in (0,.5,1)] for s in (21.5,24,28,32,36.5)],kind="skin",out=(sg,-.3,0))
    # wing box fairing on the back
    for a,b,n_ in ((4.3,13.2,"flap1_"),(13.5,23.4,"flap2_"),(23.8,33.6,"ail_")):
        xs=np.linspace(a,b,5); m=(a+b)/2; p0=V3(Pt(sg*a,WY(a),LEs(a)+CH(a)*.702)); p1=V3(Pt(sg*b,WY(b),LEs(b)+CH(b)*.702)); part(n_+d,tuple((p0+p1)/2),tuple((p1-p0)*sg)); wing(n_+d,list(xs),sg,.702,1.0,5)
    part("body"); wing("body",[33.8,35.0,36.6],sg,.70,1.0,4); wing("body",[1.0,4.1],sg,.70,1.0,4); wing("body",[13.24,13.46],sg,.70,1.0,3); wing("body",[23.45,23.75],sg,.70,1.0,3)
    for x in (6.5,10.5,16,20.5): oval("body",x,[(LEs(x)+CH(x)*q,0,WY(x)-.55*(1-.012*x)-dyy,a,b) for q,dyy,a,b in ((.45,.0,.02,.02),(.52,.10,.16,.20),(.70,.22,.22,.32),(.90,.26,.20,.28),(1.08,.16,.10,.13),(1.16,.10,.02,.02))],"skin",sg,14)
    M.blob("body",(sg*36.68,WY(36.6),46.0),(.10,.12,.40),"navl" if sg<0 else "navr",10,6)
    # spoilers: panels that stand up after touchdown
    for i,(a,b) in enumerate(((5,8.6),(8.8,12.8),(14,18.4),(18.6,23))):
        q=lambda x,f:Pt(sg*x,WY(x)+TH(x)*CH(x)/CH(3.6)*foil(f)*.5*1.18+.03,LEs(x)+CH(x)*f); part("spl%d_%s"%(i,d),q((a+b)/2,.575),tuple((V3(q(b,.575))-V3(q(a,.575)))*sg)); grid("spl%d_%s"%(i,d),[[q(x,f) for f in (.575,.64,.70)] for x in (a,(a+b)/2,b)],kind="wing",out=(0,1,0)); grid("spl%d_%s"%(i,d),[[tuple(V3(q(x,f))-V3((0,.025,0))) for f in (.575,.64,.70)] for x in (a,(a+b)/2,b)],kind="dark",out=(0,-1,0),den=.4)
# ---------------------------------------------------------------- four D-18T
def engine(sg,x,n):
    zf=LEs(x)-4.7; y=WY(x)-2.72; z=lambda s:s-S0
    lathe("body",[(z(zf+.02),1.22),(z(zf-.08),1.32),(z(zf+.04),1.42),(z(zf+.5),1.52),(z(zf+1.6),1.58),(z(zf+3.0),1.50),(z(zf+3.9),1.34)],"cowl",36,"z",(sg*x,y,0)); lathe("body",[(z(zf+.02),1.22),(z(zf+.8),1.18),(z(zf+1.15),1.18)],"duct",36,"z",(sg*x,y,0),"in",)
    part("fan%d"%n,Pt(sg*x,y,zf+1.1),(0,0,1)); lathe("fan%d"%n,[(z(zf+1.12),1.18),(z(zf+1.12),.02)],"fan",40,"z",(sg*x,y,0),(0,0,-1)); lathe("fan%d"%n,[(z(zf+1.12),.36),(z(zf+.85),.27),(z(zf+.62),.12),(z(zf+.55),.002)],"spin",20,"z",(sg*x,y,0)); part("body")
    lathe("body",[(z(zf+3.9),1.34),(z(zf+3.6),1.22),(z(zf+3.55),.92)],"bore",36,"z",(sg*x,y,0),(0,0,1)); lathe("body",[(z(zf+3.55),.98),(z(zf+4.6),.92),(z(zf+5.7),.68),(z(zf+6.1),.60)],"hot",30,"z",(sg*x,y,0)); lathe("body",[(z(zf+6.1),.60),(z(zf+5.7),.52),(z(zf+5.65),.20)],"bore",30,"z",(sg*x,y,0),(0,0,1)); lathe("body",[(z(zf+5.65),.32),(z(zf+6.3),.22),(z(zf+6.9),.01)],"hot",20,"z",(sg*x,y,0))
    part("rev%d"%n,Pt(sg*x,y,zf+2.9),(0,0,1)); lathe("rev%d"%n,[(z(zf+2.35),1.575),(z(zf+3.0),1.53),(z(zf+3.86),1.375)],"cowl2",36,"z",(sg*x,y,0)); part("body")
    pl=[(V3(Pt(sg*x,y+1.30,zf+1.9)),V3(Pt(sg*x,y+.80,zf+6.6)),1.6),(V3(Pt(sg*x,y+2.05,zf+3.1)),V3(Pt(sg*x,y+1.9,zf+8.6)),1.4),(V3(Pt(sg*x,WY(x)-.05,LEs(x)-.55)),V3(Pt(sg*x,WY(x)-.25,LEs(x)+CH(x)*.62)),1.2)]; plane("body",pl,"cowl",cap=False)
for n,(sg,x) in enumerate(((-1,21.6),(-1,12.4),(1,12.4),(1,21.6))): engine(sg,x,n)
# ---------------------------------------------------------------- tail
def tailplane(p,xs,sg,f0,f1):
    le=lambda x:56.6+.70*(x-1); ch=lambda x:7.9-.40*(x-1); y=lambda x:8.55+.02*x; th=lambda x:.90-.05*x; fs=np.linspace(0,1,8)**1.5*(f1-f0)+f0 if f0==0 else np.linspace(f0,f1,5)
    q=lambda x,f,u:Pt(sg*x,y(x)+u*th(x)*foil(f)*.5+.0,le(x)+ch(x)*f)
    for u in (1,-1): grid(p,[[q(x,f,u) for f in fs] for x in xs],kind="wing",out=(0,u,0))
    for f,o in ((fs[0],-1),(fs[-1],1)): grid(p,[[q(x,f,u) for x in xs] for u in (1,-1)],kind="wing",out=(0,0,o),den=.6)
    for x,o in ((xs[0],-1),(xs[-1],1)): grid(p,[[q(x,f,u) for f in fs] for u in (1,-1)],kind="wing",out=(sg*o,0,0),den=.6)
    return q
for sg,d in ((-1,"l"),(1,"r")):
    q=tailplane("body",[.6,3,6,9,11.7],sg,0,.69); a,b=V3(q(2.4,.70,0)),V3(q(11.6,.70,0)); part("elev_"+d,tuple((a+b)/2),tuple((b-a)*sg)); tailplane("elev_"+d,[2.4,5,8,11.6],sg,.692,1.0); part("body")
FI=[(9.0,51.6,64.0,1.05),(12,55.4,65.4,.92),(15.5,59.1,67.1,.76),(19,62.8,68.7,.58),(20.9,64.9,69.6,.46)]
def fin(p,f0,f1,rows):
    fs=np.linspace(0,1,8)**1.5*(f1-f0)+f0 if f0==0 else np.linspace(f0,f1,5)
    for u in (1,-1): grid(p,[[Pt(u*t*foil(f)*.5,y,a+(b-a)*f) for f in fs] for y,a,b,t in rows],kind="fin",out=(u,0,0))
    for f,o in ((fs[0],-1),(fs[-1],1)): grid(p,[[Pt(u*t*foil(f)*.5,y,a+(b-a)*f) for y,a,b,t in rows] for u in (1,-1)],kind="fin",out=(0,0,o),den=.6)
    y,a,b,t=rows[-1]; grid(p,[[Pt(u*t*foil(f)*.5,y,a+(b-a)*f) for f in fs] for u in (1,-1)],kind="fin",out=(0,1,0)); y,a,b,t=rows[0]; grid(p,[[Pt(u*t*foil(f)*.5,y,a+(b-a)*f) for f in fs] for u in (1,-1)],kind="fin",out=(0,-1,0))
fin("body",0,.70,FI); a,b=V3(Pt(0,9.7,60.6)),V3(Pt(0,20.9,68.2)); part("rudder",tuple((a+b)/2),tuple(b-a)); fin("rudder",.7015,1.0,[(9.12,51.75,64.05,1.04)]+FI[1:]); part("body")
grid("body",[[Pt(x,y,s) for x,y in ((-.02,T_(s)-.05),(0,yy),(.02,T_(s)-.05))] for s,yy in ((45,9.75),(49,10.2),(52.5,11.1),(55.4,12.2))],kind="fin",out=(1,0,0))
# ---------------------------------------------------------------- undercarriage: five twin axles a side, two pairs in the nose
for sg,d in ((-1,"l"),(1,"r")):
    ss=[27.5,28.6,30.5,33,37,41,43.5,45.2]; k_=[.05,.55,.92,1,1,.92,.55,.05]
    grid("body",[[Pt(sg*(3.0+1.62*k*max(0,math.cos(t))**.7+.45*k*0),2.35+1.32*math.sin(t)*(.35+.65*k),s) for t in np.linspace(-math.pi/2,math.pi/2,13)] for s,k in zip(ss,k_)],kind="skin",out=(sg,0,0),den=1.1)
    for i in range(5):
        s=30.6+2.75*i-.6; n=part("gear_m%d%s"%(i,d),Pt(sg*3.55,2.2,s)); cyl(n,Pt(sg*3.55,2.4,s),Pt(sg*3.55,.95,s-.05),.17,"steel",14); cyl(n,Pt(sg*3.55,1.2,s),Pt(sg*3.55,.64,s),.12,"chrome",12); cyl(n,Pt(sg*3.0,.64,s),Pt(sg*4.1,.64,s),.09,"steel",10); cyl(n,Pt(sg*3.55,1.8,s+.9),Pt(sg*3.55,.85,s+.05),.07,"steel",8)
        n=part("wheel_m%d%s"%(i,d),Pt(sg*3.55,.64,s)); [M.wheel(n,sg*3.55+o,s,.64,.24) for o in (-.46,.46)]
    n=part("gear_n"+d,Pt(sg*.95,1.9,11.2)); cyl(n,Pt(sg*.95,2.1,11.2),Pt(sg*.95,.62,11.0),.13,"steel",14); cyl(n,Pt(sg*.55,.56,11.0),Pt(sg*1.35,.56,11.0),.07,"steel",10); cyl(n,Pt(sg*.95,1.6,12.2),Pt(sg*.95,.8,11.1),.06,"steel",8); lathe(n,[(.0,.09),(.05,.09),(.05,.002)],"lampg",12,"z",(sg*.95,1.25,10.8-S0),(0,0,-1))
    n=part("wheel_n"+d,Pt(sg*.95,.56,11.0)); [M.wheel(n,sg*.95+o,11.0,.56,.19) for o in (-.33,.33)]
    n=part("door_n"+d,Pt(sg*1.75,B_(11)+.06,11.2),(0,0,1)); box(n,Pt(sg*.88,B_(11)+.02,11.2),(.86,.03,1.25),"skin",bev=.01)
    n=part("door_m"+d,Pt(sg*4.35,1.04,36.2),(0,0,1)); box(n,Pt(sg*3.55,1.02,36.2),(.80,.02,6.6),"skin",bev=.01)
part("body"); box("body",Pt(0,1.30,11.2),(1.7,.12,1.25),"dark"); [box("body",Pt(sg*3.55,1.14,36.2),(.85,.08,6.7),"dark") for sg in (-1,1)]
# crew, instruments, aerials
part("cab"); box("cab",Pt(0,6.72,7.0),(1.9,.05,1.4),"dark"); box("cab",Pt(0,7.45,5.95),(1.35,.28,.16),"dark",bev=.06); [quad("cab",Pt(x-.2,7.66,6.12),Pt(x+.2,7.66,6.12),Pt(x+.2,7.28,6.12),Pt(x-.2,7.28,6.12),"screen",(0,0,1)) for x in (-1,-.5,0,.5,1)]; box("cab",Pt(0,7.05,6.8),(.2,.28,.6),"dark",bev=.04)
for x,n in ((-.72,"pilot_l"),(.72,"pilot_r")): seat("cab",x,8.12,7.15); crew(n,x,8.12,7.15)
part("body"); [cyl("body",Pt(0,9.6,s),Pt(0,10.15,s+.25),.03,"dark",6) for s in (13,17,40)]; M.blob("body",(0,9.78,15),(.16,.14,.30),"red",12,8); M.blob("body",(0,1.0,24),(.16,.14,.30),"red",12,8); oval("body",0,[(17.8,0,9.62,.02,.02),(18.6,0,9.72,.5,.25),(20.5,0,9.75,.6,.30),(22.2,0,9.68,.3,.12)],"radome")

wave=waves(124); WHITE,LOW,BLUE,YEL=np.array((226,229,230.)),np.array((150,156,160.)),np.array((34,74,138.)),np.array((232,184,46.)); MONO,TYPE,REG=label("МОНОЛИТ"),label("Ан-124 Руслан"),label("МА-124")
FLT={**L.FLAT,"cowl":(206,210,212),"cowl2":(196,200,202),"duct":(96,100,104),"spin":(58,60,62),"hot":(96,86,78),"red":(196,40,30),"radome":(210,212,208),"inner":(166,170,160),"rib":(140,146,136),"floor":(98,102,100),"frame":(92,98,100),"bench":(120,60,44),"lampw":(250,248,226),"lampg":(240,240,220),"yellow":(220,172,40),"dark":(44,47,50)}
def windows(Z,Y,ax,X):
    """Panes of the flight deck: six across the front, one behind on each side. Returns signed distance."""
    t=np.degrees(np.arctan2(ax,1.0)); d=np.full(X.shape,9.)
    lo,hi_=np.interp(Z,[4.6,5.0,5.6,6.6,8.2],[7.22,7.28,7.42,7.62,7.72]),np.interp(Z,[4.6,5.0,5.5,6.0,7.0,8.2],[7.36,7.82,8.32,8.52,8.60,8.52])
    for a,b,z0,z1 in ((.05,.74,4.52,5.62),(.83,1.52,4.56,5.74)): d=np.minimum(d,np.maximum.reduce([a-ax,ax-b,z0-Z,Z-z1]))
    for z0,z1 in ((5.55,6.30),(6.42,7.30),(7.42,8.15)): d=np.minimum(d,np.maximum.reduce([1.58-ax,z0-Z,Z-z1,lo-Y,Y-hi_]))
    return d
HOLE=(255,0,255)
def painter(g,k,X,Y,Z,ax_,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt_=g["part"]; sd=np.where(X>0,-1,1)
    if k in("skin","wing","fin"):
        e=np.clip(wave(X*.25,Y*.25,Z*.25,0,8,.8)*.5+.5,0,1)[...,None]; c=WHITE*(1-.05*e); side=np.abs(Ny)<.85
        if k=="wing": c=np.where((Ny<0)[...,None],LOW*1.05,np.array((186,191,194.)))*(1-.05*e)
        ln=np.zeros(X.shape,bool); hole=np.zeros(X.shape,bool)
        if k=="skin":
            c=np.where((Y<3.55)[...,None],LOW*(1-.06*e),c); band=np.interp(Z,[0,8,46,60],[4.05,3.95,3.95,8.2]); d=Y-band; m=(ax_>.05)&(Z<62)
            c=np.where(((d>-.40)&(d<.30)&m)[...,None],BLUE,c); c=np.where(((d>.42)&(d<.58)&m)[...,None],YEL,c)
            for z in np.arange(2.4,66,2.05): ln|=np.abs(Z-z)<px
            for y in (2.6,5.6,7.4,8.8): ln|=(np.abs(Y-y)<px)&side
            if pt_ in("body","visor"):
                ok=(ax_>1.0)&(ax_<4.2)&(np.abs(Ny)<.75); c=stamp(c,(sd*(Z-16.6)+4.6)/9.2,(7.45-Y)/1.55,ok&(Z>11.5)&(Z<21.6),MONO,(30,62,120)); c=stamp(c,(sd*(Z-49.0)+2.2)/4.4,(7.7-Y)/.72,ok&(Z>46.6)&(Z<51.4),REG,(40,48,58))
                w=windows(Z,Y,ax_,X); q=(Z>4.3)&(Z<8.3)&(Y>7.0)&(pt_=="body"); c=np.where((q&(w<.05))[...,None],np.array((70,76,82.)),c); hole=q&(w<0)
                for z in np.arange(23.5,45,1.9): c=np.where((ok&(np.hypot(Z-z,Y-8.35)<.17))[...,None],np.array((34,46,56.)),c); c=np.where((ok&(np.abs(np.hypot(Z-z,Y-8.35)-.21)<.035))[...,None],c*.7,c)
                for z,y0,y1 in ((10.4,4.6,6.5),(47.2,5.2,7.0)): q=rrect(Z,Y,z-.48,z+.48,y0,y1,.18); c=np.where((ok&(np.abs(q)<.035))[...,None],c*.55,c)
                if pt_=="visor": c=np.where((np.hypot(Y-4.2,X)<1.15)[...,None]&(Z<1.3)[...,None],np.array((66,70,74.)),c)
            c=c*(1-.16*np.clip((2.2-Y)/1.2,0,1))[...,None]
        if k=="wing":
            for x in np.arange(4,37,2.3): ln|=np.abs(ax_-x)<px
            q=(ax_-3.6)/33; le=np.interp(ax_,[3.6,14,26,36.6],[22.6,29.4,37.3,44.4]); ch=np.interp(ax_,[3.6,14,26,36.6],[13.9,9,6.3,3.7]); f=(Z-le)/ch
            if pt_=="body": c=np.where(((f<.055)&(Z<48))[...,None],np.array((206,208,208.)),c); ln|=(np.abs(f-.14)<px*.12)|(np.abs(f-.57)<px*.12)
        if k=="fin":
            h=Y-9; c=np.where((h>3.0)[...,None],BLUE*(1-.04*e),c); c=np.where((np.abs(h-2.75)<.18)[...,None],YEL,c); c=star(c,Z-64.4,Y-16.2,ax_<2,1.25,(232,184,46),(232,236,240)) if pt_=="body" or pt_=="rudder" else c
            for y in np.arange(11,21,2.1): ln|=np.abs(Y-y)<px
        c=np.where(ln[...,None],c*.80,c); return np.where(hole[...,None],np.array(HOLE,float),c*(1+.020*wave(X,Y,Z,12,24,1.4))[...,None]+grain*1.1)
    if k=="fan":
        P0=PARTS[pt_]["pivot"]; a=np.arctan2(Y-P0[1],X-P0[0]); q=np.hypot(Y-P0[1],X-P0[0]); b=((a/(2*math.pi)*33+q*.9)%1); return (np.array((62,66,70.))*(.45+.95*b)[...,None])*(1-.3*(q<.45))[...,None]+grain
    if k=="inner":
        c=np.array(FLT["inner"],float)*(1+.03*wave(X,Y,Z,2,12,1))[...,None]; q=((Z%2.05)<.05)|(((Y-2)%1.1)<.03); return np.where(q[...,None],c*.82,c)+grain
    if k=="floor":
        c=np.array(FLT["floor"],float)*(1+.06*wave(X,Y,Z,2,12,3))[...,None]; q=(np.abs(X)%.8<.03)|(Z%1.0<.02); c=np.where(q[...,None],c*.75,c); return np.where((np.abs(ax_-2.95)<.06)[...,None],np.array(YEL),c)+grain
    return plain(k,g,X,Y,Z,U,V,wave,grain,1,FLT)
if __name__=="__main__":
    import shrink
    keep=shrink.save
    def clear(im,out):
        a=np.array(im); m=(a[...,0]==255)&(a[...,1]==0)&(a[...,2]==255); print("clear texels",m.sum()); a[m]=(30,40,48,0); keep(Image.fromarray(a),out)
    shrink.save=clear; M.finish("an124",painter,96)
