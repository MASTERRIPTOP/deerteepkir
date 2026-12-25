# -*- coding: utf-8 -*-
"""MONOLITH Su-57, smooth mesh, second build. Written in METRES from the real layout:
length ~20 m, span 14.1 m, 47-48 deg leading edges, fins canted 26 deg.
s = distance from the nose tip, x = half span, y = height over the wing plane.
Outputs meshes/su57.obj, meshes/su57_parts.json, textures/entity/su57_mesh.skin"""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
H=os.path.dirname(os.path.abspath(__file__))
A=os.path.normpath(os.path.join(H,"..","src","main","resources","assets","monolith_f35b"))
if not os.path.isdir(A): A="/home/claude/monolith_f35b/src/main/resources/assets/monolith_f35b"
TEX=2048
CG_S, WL = 11.0, 2.0          # CG station, height of the wing plane (and CG) above ground
def P(x,y,s): return (x,WL+y,s-CG_S)
def ip(tab,s): return float(np.interp(s,[t[0] for t in tab],[t[1] for t in tab]))
def smooth(tab):              # C1 interpolation (monotone cubic): no kinks between stations
    X=np.array([t[0] for t in tab],float); Y=np.array([t[1] for t in tab],float)
    h=np.diff(X); d=np.diff(Y)/h; m=np.zeros(len(X)); m[0],m[-1]=d[0],d[-1]
    for i in range(1,len(X)-1):
        if d[i-1]*d[i]>0:
            a=2*h[i]+h[i-1]; b=h[i]+2*h[i-1]; m[i]=(a+b)/(a/d[i-1]+b/d[i])
    def f(s):
        s=min(max(s,X[0]),X[-1]); i=min(int(np.searchsorted(X,s,side='right'))-1,len(h)-1)
        t=(s-X[i])/h[i]
        return float((2*t**3-3*t*t+1)*Y[i]+(t**3-2*t*t+t)*h[i]*m[i]+(3*t*t-2*t**3)*Y[i+1]+(t**3-t*t)*h[i]*m[i+1])
    return f

PARTS={}; GRIDS=[]
def part(n,pivot=None,axis=(1,0,0)):
    a=np.array(axis,float); a/=np.linalg.norm(a)
    PARTS[n]={"pivot":[round(float(v),4) for v in (pivot or (0,0,0))],"axis":[round(float(v),5) for v in a]}
    return n
def grid(p,ribs,closed=False,kind="skin",out="radial",den=1.0):
    """out: 'radial' | 'in' | a direction the surface must face"""
    GRIDS.append(dict(part=p,G=np.array(ribs,float),closed=closed,kind=kind,out=out,den=den))

# ================================================================ blended body
W =smooth([(0,.02),(.25,.13),(.7,.29),(1.3,.45),(2,.60),(3,.77),(4,.90),(5,.98),(6,1.04),(6.8,1.14),(7.6,1.42),(8.6,1.95),(9.6,2.38),(10.6,2.55),(13,2.6),(15.5,2.58),(17,2.48),(18.3,2.3)])
YC=smooth([(0,-.20),(1,-.15),(2.5,-.08),(4.5,-.02),(6.5,0),(18.3,0)])
TC=smooth([(0,-.18),(.25,-.07),(.7,.06),(1.3,.20),(2,.33),(3,.46),(4,.54),(5,.60),(6,.68),(7,.82),(8,.86),(9.5,.82),(11.5,.72),(14,.54),(16,.40),(18.3,.22)])
BC=smooth([(0,-.22),(.25,-.31),(.7,-.42),(1.3,-.54),(2,-.65),(3,-.76),(4,-.83),(5,-.87),(6,-.88),(7,-.86),(8,-.80),(9.5,-.72),(12,-.68),(15,-.60),(17,-.42),(18.3,-.2)])
BW=smooth([(0,.02),(6,1.04),(7,1.12),(8,1.2),(10,1.25),(13,1.15),(16,.95),(18.3,.7)])
EX=smooth([(0,.62),(5,.66),(6.5,.8),(8.5,1.4),(11,1.7),(18.3,1.8)])
PT=smooth([(0,0),(6,0),(8,.10),(10,.24),(14,.27),(16.5,.20),(18.3,.02)])
NT=smooth([(0,0),(9.5,0),(12,.20),(15,.36),(17,.36),(18.3,.30)])
def body(x,s,up):
    w=W(s); f=min(1.0,abs(x)/w); yc=YC(s); b=w if s<=6 else min(w,BW(s)); g=min(1.0,abs(x)/b)
    if up:
        hump=(TC(s)-yc)*max(0,1-g*g)**EX(s)
        pl=PT(s)*max(0,1-f**4)**.8
        nac=NT(s)*math.exp(-((abs(x)-1.42)/.46)**2)*max(0,1-f**6)
        return yc+(hump**3+pl**3+nac**3)**(1/3)
    e=.55 if s<6 else .55+min(1,(s-6)/3)*.25
    return yc-((max(0,yc-BC(s))*max(0,1-g**2.2)**e)**3+(PT(s)*.8*max(0,1-f**4)**.8)**3)**(1/3)
SS=[0,.1,.25,.45,.7,1,1.35,1.75,2.2,2.7,3.2,3.7,4.2,4.7,5.2,5.7,6.2,6.6,7,7.4,7.8,8.2,8.6,9,9.5,10,10.6,11.2,12,12.8,13.6,14.4,15.2,16,16.6,17.2,17.8,18.3]
NC=15
fr=[math.sin(math.pi/2*(k/NC))**1.0*.55+.45*k/NC for k in range(NC+1)]
cols=[-f for f in fr[::-1]]+fr[1:]
part("body")
grid("body",[[P(c*W(s),body(c*W(s),s,True),s) for c in cols] for s in SS],out=(0,1,0),kind="top",den=1.25)
grid("body",[[P(c*W(s),body(c*W(s),s,False),s) for c in cols] for s in SS],out=(0,-1,0),kind="belly",den=1.25)
part("probe"); grid("probe",[[P(r*math.cos(a),-.2+r*math.sin(a),s) for a in np.linspace(0,2*math.pi,7)[:-1]] for s,r in ((-.75,.006),(-.4,.018),(.12,.03))],True,"metal")

# ============================================= nacelles, intakes, round nozzles
NX=smooth([(8.2,1.40),(10,1.43),(13,1.45),(16,1.42),(18.4,1.38)])
NY=smooth([(8.2,-.62),(10,-.64),(12.5,-.60),(15,-.42),(17,-.24),(18.4,-.18)])
NW=smooth([(8.2,.55),(10,.60),(12.5,.65),(15,.67),(17,.65),(18.4,.60)])
NH=smooth([(8.2,.50),(10,.55),(12.5,.60),(15,.65),(17,.65),(18.4,.60)])
NE=smooth([(8.2,7),(10,5.5),(12.5,3.6),(15,2.5),(17,2.05),(18.4,2)])
def nrib(sg,s,inset=0,n=28):
    r=[]
    for k in range(n):
        a=2*math.pi*(k+.5)/n; c,q=math.cos(a),math.sin(a); e=2/NE(s)
        u=math.copysign(abs(c)**e,c); v=math.copysign(abs(q)**e,q)
        fade=max(0,1-(s-8.2)/2.2)                      # raked, swept lip
        r.append(P(sg*(NX(s)+u*(NW(s)-inset)),NY(s)+v*(NH(s)-inset),s+fade*(-.42*v+.22*u)))
    return r
for sg,d in ((-1,"l"),(1,"r")):
    n=part("nacelle_"+d)
    grid(n,[nrib(sg,s) for s in (8.2,8.35,8.8,9.5,10.4,11.4,12.5,13.6,14.8,16,17,17.8,18.4)],True,"nac")
    grid(n,[nrib(sg,8.2),nrib(sg,8.2,.05)],True,"lip",(0,0,-1))
    grid(n,[nrib(sg,8.2+q,.05+q*.05) for q in (0,.25,.7,1.4,2.2)],True,"duct","in",.5)
    grid(n,[nrib(sg,10.4,.15),nrib(sg,10.4,.50)],True,"fan",(0,0,-1))
    x,y=NX(18.4),NY(18.4)
    z=part("nozzle_"+d,P(sg*x,y,18.35))
    def ring(s,r,n=32,ser=0): return [P(sg*x+math.cos(2*math.pi*k/n)*r,y+math.sin(2*math.pi*k/n)*r,s+(ser if k%2 else 0)) for k in range(n)]
    grid(z,[ring(18.3,.575),ring(18.55,.60),ring(18.85,.585),ring(19.15,.53),ring(19.36,.47,ser=.09)],True,"nozzle",den=1.6)
    grid(z,[ring(19.36,.47,ser=.09),ring(19.35,.44),ring(18.9,.36),ring(18.6,.50),ring(18.35,.50)],True,"hot","in")
    grid(z,[ring(18.36,.50),ring(18.36,.02)],True,"burner",(0,0,1))
    f=part("flame_"+d,P(sg*x,y,18.35)); grid(f,[ring(s,r,16) for s,r in ((18.6,.36),(19.4,.40),(20.4,.33),(21.6,.2),(22.8,.02))],True,"flame")
# central sting between the engines
SW=smooth([(14.5,.62),(16.5,.60),(18,.48),(19.2,.30),(19.95,.10)]); SU=smooth([(14.5,.40),(16.5,.36),(18,.26),(19.2,.12),(19.95,.02)]); SD=smooth([(14.5,-.5),(16.5,-.44),(18,-.34),(19.2,-.24),(19.95,-.12)])
part("sting"); grid("sting",[[P(math.cos(a)*SW(s),(SU(s)+SD(s))/2+math.sin(a)*(SU(s)-SD(s))/2,s) for a in np.linspace(0,2*math.pi,19)[:-1]] for s in (14.5,15.5,16.5,17.3,18,18.6,19.2,19.6,19.85,19.95)],True,"skin")

# ======================================================= flying surfaces
def T(f): return 2.6*(math.sqrt(max(f,0)+.0004)*.62-.62*f)*(1-.12*f)   # 0..1 shape, sharp trailing edge
def surface(name,rows,a,b,n,top="top",bot="belly",tc=.045,cap=True):
    """rows: list of (origin fn data) = (pLE, chord, normal, tscale); a..b = chord fraction covered"""
    U,L=[],[]
    fs=[a+(b-a)*(1-math.cos(math.pi*k/n))/2 for k in range(n+1)]
    for (p,ch,nv) in rows:
        p=np.array(p,float); nv=np.array(nv,float)
        U.append([tuple(p+np.array((0,0,ch*f))+nv*(T(f)*tc*ch*.5+.004)) for f in fs])
        L.append([tuple(p+np.array((0,0,ch*f))-nv*(T(f)*tc*ch*.5+.004)) for f in fs])
    nv=rows[0][2]
    grid(name,U,out=tuple(nv),kind=top); grid(name,L,out=tuple(-np.array(nv)),kind=bot)
    if cap:
        mid=np.array(rows[-1][0])-np.array(rows[0][0]); mid[2]=0
        grid(name,[U[-1],L[-1]],out=tuple(mid),kind="edge"); grid(name,[U[0],L[0]],out=tuple(-mid),kind="edge")
        grid(name,[[r[0] for r in U],[r[0] for r in L]],out=(0,0,-1),kind="edge"); grid(name,[[r[-1] for r in U],[r[-1] for r in L]],out=(0,0,1),kind="edge")
wl=lambda x: 9.0+1.085*(x-2.3)
wt=lambda x: 15.75-.10*(x-2.3)
def wrow(sg,x): return (P(sg*x,-.02*(x-2.3),wl(x)),wt(x)-wl(x),(0,1,0))
def hinge(sg,x0,x1,f):
    p=np.array(P(sg*x0,0,wl(x0)+f(x0)*(wt(x0)-wl(x0)))); q=np.array(P(sg*x1,0,wl(x1)+f(x1)*(wt(x1)-wl(x1))))
    a=q-p; a=a if a[0]>0 else -a; return tuple(p),tuple(a)
for sg,d in ((-1,"l"),(1,"r")):
    n=part("wing_"+d)
    def strip(name,x0,x1,fa,fb,k,m=6):
        rows=[]; U=[];L=[]
        for x in np.linspace(x0,x1,k):
            p,ch,nv=wrow(sg,x); a,b=fa(x),fb(x)
            fs=[a+(b-a)*(1-math.cos(math.pi*i/m))/2 for i in range(m+1)]
            tc=.050-.012*(x-2.3)/4.75
            U.append([(p[0],p[1]+T(f)*tc*ch*.5+.004,p[2]+ch*f) for f in fs]); L.append([(p[0],p[1]-T(f)*tc*ch*.5-.004,p[2]+ch*f) for f in fs])
        grid(name,U,out=(0,1,0),kind="top"); grid(name,L,out=(0,-1,0),kind="belly")
        for A0,B0,o in ((U[0],L[0],(-sg,0,0)),(U[-1],L[-1],(sg,0,0)),([r[0] for r in U],[r[0] for r in L],(0,0,-1)),([r[-1] for r in U],[r[-1] for r in L],(0,0,1))): grid(name,[A0,B0],out=o,kind="edge")
    ch=lambda x: wt(x)-wl(x)
    LF=lambda x: .62*(1-.10*(x-2.3))/ch(x)               # leading edge flap chord, metres
    TF=lambda x: 1-(1.35-.17*(x-2.3))/ch(x)
    zero=lambda x:0.0; one=lambda x:1.0
    strip(n,2.2,2.62,zero,one,2,12); strip(n,2.62,6.62,LF,TF,7,8); strip(n,6.62,7.05,zero,one,3,8)
    p,a=hinge(sg,2.62,6.62,LF); part("lef_"+d,p,a); strip("lef_"+d,2.63,6.61,zero,lambda x:LF(x)-.002,7,4)
    p,a=hinge(sg,2.62,4.7,TF); part("flap_"+d,p,a); strip("flap_"+d,2.64,4.68,lambda x:TF(x)+.002,one,4,4)
    p,a=hinge(sg,4.7,6.62,TF); part("aileron_"+d,p,a); strip("aileron_"+d,4.71,6.60,lambda x:TF(x)+.002,one,4,4)
    # LEVCON: movable vortex controller over the intake
    lp=np.array(P(sg*1.35,.02,8.55)); lq=np.array(P(sg*2.62,.02,9.75)); a=lq-lp; a=a if a[0]>0 else -a
    part("levcon_"+d,tuple(lp),tuple(a))
    rows=[]
    for x in np.linspace(1.0,2.72,6):
        q=(x-1.0)/1.72; le=6.35+2.55*q**.93; te=8.75+1.05*q
        rows.append((P(sg*x,.0,le),te-le,(0,1,0)))
    surface("levcon_"+d,rows,0,1,7,tc=.07)
    # all-moving stabilator
    rows=[(P(sg*x,-.05,15.95+1.03*(x-2.35)),(18.95+.19*(x-2.35))-(15.95+1.03*(x-2.35)),(0,1,0)) for x in np.linspace(2.35,5.2,6)]
    part("stab_"+d,P(sg*2.35,-.05,17.7)); surface("stab_"+d,rows,0,1,10,tc=.05)
    # all-moving fin, canted 26 deg
    c=math.radians(26); up=np.array((sg*math.sin(c),math.cos(c),0)); nv=np.array((sg*math.cos(c),-math.sin(c),0))
    base=np.array(P(sg*2.2,.30,0))
    rows=[]
    for h in np.linspace(0,2.5,6):
        le=15.05+.93*h; te=17.75+.30*h
        if h>2.45: le+=.10
        rows.append((tuple(base+up*h+np.array((0,0,le))),te-le,tuple(nv)))
    part("tail_"+d,tuple(base+np.array((0,0,16.9))),tuple(up)); surface("tail_"+d,rows,0,1,10,"fin","fin",tc=.05)
    # fin root fairing
    fw=smooth([(13.4,.02),(14.2,.16),(15.5,.21),(17.3,.19),(18.5,.04)]); fh=smooth([(13.4,.02),(14.2,.17),(15.5,.24),(17.3,.22),(18.5,.05)])
    n=part("finbase_"+d); grid(n,[[P(sg*2.2+math.cos(a)*fw(s),.12+math.sin(a)*fh(s),s) for a in np.linspace(0,2*math.pi,13)[:-1]] for s in (13.4,13.8,14.3,15,16,17,17.8,18.5)],True,"skin")
    # side weapon bay fairing under the wing root
    bw=smooth([(9.7,.02),(10.4,.17),(11.5,.24),(13.6,.24),(14.7,.02)]); bh=smooth([(9.7,.02),(10.4,.18),(11.5,.28),(13.6,.26),(14.7,.02)])
    n=part("sidebay_"+d); grid(n,[[P(sg*2.75+c0*bw(s),-.09+v*bh(s),s) for c0,v in ((-1.5,.3),(-1.0,-.45),(-.35,-1),(.35,-1),(1.0,-.45),(1.5,.3))] for s in (9.7,10,10.4,11,11.8,12.8,13.6,14.2,14.7)],kind="belly",out=(0,-1,0))

# ================================================================ cockpit
CW=smooth([(3.35,.10),(3.7,.34),(4.2,.46),(5,.52),(6,.50),(6.8,.40),(7.6,.16)])
CT=smooth([(3.35,.50),(3.7,.74),(4.2,1.00),(4.8,1.19),(5.3,1.24),(6,1.18),(6.8,1.03),(7.6,.87)])
def crib(s,o=0,n=18):
    w=CW(s)+o; b=body(w,s,True)-.05
    return [P(-math.cos(math.pi*k/n)*w,b+math.sin(math.pi*k/n)**.86*(CT(s)+o-b),s) for k in range(n+1)]
part("windscreen"); grid("windscreen",[crib(s) for s in (3.35,3.5,3.7,3.95,4.2,4.4)],kind="glass",out=(0,1,0),den=1.5)
part("canopy"); grid("canopy",[crib(s) for s in (4.4,4.7,5,5.3,5.6,6,6.4,6.75)],kind="glass",out=(0,1,0),den=1.5)
grid("canopy",[crib(s,.006) for s in (6.75,7,7.3,7.6)],kind="top",out=(0,1,0)); 
part("frame"); grid("frame",[crib(s,.014) for s in (4.34,4.40)],kind="frame",out=(0,1,0))
grid("canopy",[crib(s,.014) for s in (4.41,4.47)],kind="frame",out=(0,1,0)); grid("canopy",[crib(s,.012) for s in (6.68,6.76)],kind="frame",out=(0,1,0))
def blob(p,c,r,kind,n=12,m=7):
    grid(p,[[P(c[0]+math.sin(b)*math.cos(a)*r[0],c[1]+math.sin(b)*math.sin(a)*r[1],c[2]-math.cos(b)*r[2]) for a in np.linspace(0,2*math.pi,n+1)[:-1]] for b in np.linspace(.03,math.pi-.03,m)],True,kind)
def slab(p,c,h,kind):
    x,y,s=c;a,b,e=h
    for ax,o in (((0,1,2),(0,0,1)),((1,2,0),(1,0,0)),((2,0,1),(0,1,0))):
        for sg in (-1,1):
            q=[]
            for u in (-1,1):
                r=[]
                for v in (-1,1):
                    t=[0,0,0]; t[ax[0]]=u;t[ax[1]]=v;t[ax[2]]=sg; r.append(P(x+t[0]*a,y+t[1]*b,s+t[2]*e))
                q.append(r)
            grid(p,q,out=tuple(sg*v for v in o),kind=kind)
part("pilot")
slab("pilot",(0,.72,5.62),(.22,.26,.07),"seat"); slab("pilot",(0,1.02,5.62),(.13,.08,.08),"seat"); slab("pilot",(0,.66,4.52),(.33,.10,.09),"seat")
blob("pilot",(0,.70,5.40),(.24,.22,.15),"suit"); blob("pilot",(0,.97,5.38),(.13,.14,.15),"helmet"); blob("pilot",(0,.96,5.31),(.112,.075,.13),"visor")
part("irst"); blob("irst",(.20,body(.2,3.25,True)+.05,3.25),(.115,.115,.125),"irst")

# ================================================================ landing gear
def tube(p,a,b,r,kind="metal",n=10):
    a=np.array(P(*a));b=np.array(P(*b));d=(b-a)/np.linalg.norm(b-a); u=np.cross(d,(1,0,0) if abs(d[0])<.9 else (0,1,0)); u/=np.linalg.norm(u); v=np.cross(d,u)
    grid(p,[[tuple(c+u*math.cos(t)*r+v*math.sin(t)*r) for t in np.linspace(0,2*math.pi,n+1)[:-1]] for c in (a,b)],True,kind)
def wheel(p,x,s,R,w):
    y=-WL+R; n=22
    pr=((-1,.55),(-1,.80),(-.8,.95),(-.45,1),(.45,1),(.8,.95),(1,.80),(1,.55))
    c=lambda off,r:[P(x+off*w,y+math.sin(t)*r*R,s+math.cos(t)*r*R) for t in np.linspace(0,2*math.pi,n+1)[:-1]]
    grid(p,[c(o,r) for o,r in pr],True,"tyre")
    for q in (-1,1): grid(p,[c(q*.95,.56),c(q*.72,.40),c(q*.80,.02)],True,"hub",(q,0,0))
g=part("gear_nose",P(0,-.55,6.2)); tube(g,(0,-.55,6.2),(0,-1.25,6.2),.085); tube(g,(0,-1.2,6.2),(0,-1.66,6.2),.055,"chrome"); tube(g,(-.24,-1.66,6.2),(.24,-1.66,6.2),.045); tube(g,(0,-1.15,6.17),(0,-.62,5.35),.04); slab(g,(0,-1.02,6.08),(.12,.06,.04),"lamp")
w=part("wheel_nose",P(0,-WL+.33,6.2)); wheel(w,-.21,6.2,.33,.10); wheel(w,.21,6.2,.33,.10)
for sg,d in ((-1,"l"),(1,"r")):
    part("noseDoor_"+d,P(sg*.30,-.84,6.2),(0,0,1)); 
    dr=lambda s0,s1,x0,x1:[[P(sg*x,body(x,s,False)-.012,s) for x in np.linspace(x0,x1,4)] for s in np.linspace(s0,s1,6)]
    grid("noseDoor_"+d,dr(5.2,6.5,.01,.30),kind="belly",out=(0,-1,0))
    g=part("gear_"+d,P(sg*2.35,-.25,12.75)); tube(g,(sg*2.35,-.2,12.75),(sg*2.45,-1.05,12.85),.105); tube(g,(sg*2.45,-1.0,12.85),(sg*2.5,-1.53,12.9),.07,"chrome"); tube(g,(sg*2.3,-1.53,12.9),(sg*2.62,-1.53,12.9),.06); tube(g,(sg*2.44,-1.0,12.84),(sg*2.35,-.3,11.8),.045); tube(g,(sg*2.44,-1.0,12.84),(sg*2.0,-.45,12.8),.045)
    w=part("wheel_"+d,P(sg*2.62,-WL+.48,12.9)); wheel(w,sg*2.62,12.9,.48,.155)
    part("mainDoor_"+d,P(sg*2.98,-.30,12.4),(0,0,1))
    grid("mainDoor_"+d,[[P(sg*x,-.385+.05*(x-2.4),s) for x in (2.4,2.7,2.98)] for s in (11.6,12.4,13.4)],kind="belly",out=(0,-1,0))

# ======================================================= mesh assembly + UV
DEN=44.0
def seglen(G,ax): return np.linalg.norm(np.diff(G,axis=ax),axis=2)
for g in GRIDS:
    G=g["G"]
    if g["closed"]: G=np.concatenate([G,G[:,:1]],1)
    g["Q"]=G; n,m=G.shape[:2]
    lu=np.concatenate([[0],np.cumsum(np.maximum(seglen(G,1).max(0),1e-4))]); lv=np.concatenate([[0],np.cumsum(np.maximum(seglen(G,0).max(1),1e-4))])
    g["lu"],g["lv"]=lu/lu[-1],lv/lv[-1]; g["w"],g["h"]=lu[-1],lv[-1]
    # vertex normals
    a=G[1:,1:]-G[:-1,:-1]; b=G[1:,:-1]-G[:-1,1:]; F=np.cross(a,b); N=np.zeros_like(G)
    N[:-1,:-1]+=F;N[1:,1:]+=F;N[1:,:-1]+=F;N[:-1,1:]+=F
    if g["closed"]: t=N[:,0]+N[:,-1]; N[:,0]=t;N[:,-1]=t
    o=g["out"]
    if isinstance(o,str):
        r=G-g["G"].mean(1,keepdims=True); sgn=np.sign((N*r).sum())*(1 if o=="radial" else -1)
    else: sgn=np.sign((N*np.array(o)).sum())
    g["flip"]=sgn<0
    N*=sgn if sgn else 1; L=np.linalg.norm(N,axis=2,keepdims=True); g["N"]=np.where(L>1e-12,N/np.maximum(L,1e-12),(0,1,0))
def pack(k):
    sz=[(max(4,int(g["w"]*DEN*k*g["den"])),max(4,int(g["h"]*DEN*k*g["den"]))) for g in GRIDS]; rot=[h>w for w,h in sz]
    o=sorted(range(len(sz)),key=lambda i:-min(sz[i])); x=y=2; row=0; out={}
    for i in o:
        w,h=max(sz[i]),min(sz[i])
        if x+w+4>TEX: x=2;y+=row+4;row=0
        if y+h+4>TEX or w+4>TEX: return None
        out[i]=(x,y,w,h,rot[i]); x+=w+4; row=max(row,h)
    return out
for k in np.arange(2.4,.3,-.05):
    PL=pack(k)
    if PL: break
print("texel density %.0f px/m"%(DEN*k))

# ======================================================= painting by position
LIGHT,DARK,BELLY=np.array((146,160,175.)),np.array((78,91,107.)),np.array((172,187,200.))
flat={"metal":(188,192,196),"chrome":(222,226,230),"lip":(96,106,118),"duct":(40,43,48),"edge":(96,107,120),"seat":(50,54,52),"suit":(74,84,66),"helmet":(226,229,232),"visor":(24,28,36),"irst":(34,40,58),"tyre":(38,38,40),"hub":(96,140,104),"lamp":(250,246,220),"frame":(70,80,92),"burner":(120,66,40),"fan":(30,32,36)}
def tri(v): return np.abs((v%1)*2-1)
def star(u,v,r):
    a=np.arctan2(u,v); d=np.hypot(u,v)/r; t=np.abs((a%(2*math.pi/5))-math.pi/5); R=.382*math.sin(math.radians(36))
    k=math.pi/5; q=np.abs(((a+k)%(2*k))-k)
    x,y=d*np.cos(q),d*np.sin(q); ax,ay=1,0; bx,by=.382*math.cos(k),.382*math.sin(k)
    return (bx-ax)*(y-ay)-(by-ay)*(x-ax)   # >0 inside
font=None
for f in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf","/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"):
    if os.path.exists(f): font=ImageFont.truetype(f,110); break
nm=Image.new("L",(170,130),0); ImageDraw.Draw(nm).text((8,0),"57",255,font=font or ImageFont.load_default()); nm=np.array(nm)
rng=np.random.default_rng(57)
img=np.zeros((TEX,TEX,4),np.uint8); img[...,3]=255; img[...,:3]=(110,122,136)
for i,g in enumerate(GRIDS):
    x,y,w,h,rot=PL[i]; Q,Nn=g["Q"],g["N"]; pad=2
    a=np.clip((np.arange(-pad,w+pad)+.5)/w,0,1); b=np.clip((np.arange(-pad,h+pad)+.5)/h,0,1)
    A0,B0=np.meshgrid(a,b); U,V=(B0,A0) if rot else (A0,B0)
    fj=np.interp(U,g["lu"],np.arange(len(g["lu"]))); fi=np.interp(V,g["lv"],np.arange(len(g["lv"])))
    i0=np.minimum(fi.astype(int),Q.shape[0]-2); j0=np.minimum(fj.astype(int),Q.shape[1]-2); u=(fj-j0)[...,None]; v=(fi-i0)[...,None]
    S=lambda M:M[i0,j0]*(1-u)*(1-v)+M[i0,j0+1]*u*(1-v)+M[i0+1,j0]*(1-u)*v+M[i0+1,j0+1]*u*v
    Pp=S(Q); X=Pp[...,0]; Y=Pp[...,1]-WL; Z=Pp[...,2]+CG_S; ax=np.abs(X); k=g["kind"]; Ny=S(Nn)[...,1]
    if k in ("top","belly","skin","nac","fin"):
        # big angular two tone pattern: dark back, light edges
        field=1.05-ax*.46+.75*(tri(Z*.155+.12)-.5)+.55*(tri(ax*.42-Z*.10)-.5)
        if k=="fin": field=.5-(Y-.9)*.55+.5*(tri(Z*.4)-.5)
        m=np.clip(field*18,0,1)[...,None]; c=LIGHT*(1-m)+DARK*m
        if k!="fin":
            dn=np.clip((.12-Ny)*7,0,1)[...,None]; c=c*(1-dn)+BELLY*dn
        nose=np.clip((1.55-Z)*25,0,1)[...,None]; c=c*(1-nose)+np.array((168,177,186.))*nose
        ln=np.zeros_like(X,bool); px=.6/(DEN*GRIDS[i]["den"]*1.0)
        if k!="fin":
            for q in (1.55,3.1,4.9,6.9,8.1,9.3,10.7,12.1,13.5,14.7,16.1,17.4): ln|=np.abs(Z-q)<px
            for q in (.62,1.25,2.05,3.4,4.7,5.8): ln|=(np.abs(ax-q)<px)&(Z>6.9)
            if k=="belly": ln|=((np.abs(ax-.42)<px)|(ax<px))&(Z>8.9)&(Z<16.4)     # tandem main bays
        else:
            ln|=np.abs(Y-1.0)<px; ln|=np.abs(Y-2.0)<px
        c=c*np.where(ln,.80,1.)[...,None]
        # soot near the engines, grime
        c=c*(1-.18*np.clip((Z-16.8)/1.6,0,1)*(ax<2.2))[...,None]
        c=c*(1+.022*np.sin(Z*3.1+X*1.7)+.018*np.sin(Z*.9-X*4.3))[...,None]+rng.normal(0,.9,X.shape)[...,None]
        def mark(uu,vv,r):
            global c
            for rr,col in ((r*1.22,(208,212,216)),(r*1.10,(28,58,130)),(r*1.0,(196,30,34))):
                c=np.where((star(uu,vv,rr)>0)[...,None],np.array(col,float),c)
        if k in("top","belly") and g["part"].startswith("wing"): mark(ax-4.75,-(Z-13.15),.42)
        if k=="fin": mark(Z-17.05,Y-1.55,.30)
        if (k=="belly" and g["part"]=="body") or k=="nac":
            z0,y0=(4.35,-.60) if k=="belly" else (9.7,-.98)
            uu=np.where(X<0,(Z-z0)/.85,1-(Z-z0)/.85); vv=1-(Y-y0)/.58
            ok=(uu>0)&(uu<1)&(vv>0)&(vv<1)&(np.abs(Ny)<.93)&((k=="belly")|(ax>1.75))
            t=nm[np.clip((vv*130).astype(int),0,129),np.clip((uu*170).astype(int),0,169)]>120
            c=np.where((ok&t)[...,None],np.array((190,34,36.)),c)
        if g["part"]=="body" and k=="top":                      # cockpit floor under the glass
            q=(ax<.40)&(Z>4.05)&(Z<6.6); c=np.where(q[...,None],np.array((36,40,44.)),c)
        e=(np.minimum(U,1-U)*g["w"]<.012)|(np.minimum(V,1-V)*g["h"]<.012)
        if any(g["part"].startswith(q) for q in("wing","lef","flap","ail","lev","stab","noseD","mainD")): c=c*np.where(e,.62,1.)[...,None]
    elif k=="glass":
        t=np.clip((Y-.5)/.7,0,1)[...,None]; c=np.array((92,84,58.))*(1-t)+np.array((150,146,118.))*t
    elif k in("nozzle","hot"):
        t=np.clip((Z-18.3)/1.15,0,1)[...,None]; c=np.array((150,146,142.))*(1-t)+np.array((96,84,80.))*t
        c=c*np.where(np.abs((U*32)%1-.5)>.44,.55,1.)[...,None]
        for q in (18.55,18.85,19.15): c=c*np.where(np.abs(Z-q)<.012,.6,1.)[...,None]
        if k=="hot": c=c*.42
    elif k=="flame":
        t=np.clip((Z-18.6)/4.2,0,1)[...,None]; c=np.array((190,205,255.))*(1-t)+np.array((255,120,40.))*t
    else:
        c=np.ones(X.shape+(3,))*np.array(flat[k],float)
        if k=="duct": c=c*np.clip(1.1-(Z-8.2)/1.6,.12,1)[...,None]
        if k=="tyre": c=c*np.where(np.abs((V*9)%1-.5)<.08,.6,1.)[...,None]
        if k=="burner": c=c*np.where((np.hypot(ax-1.38,Y+.18)*9%1)<.35,.5,1.)[...,None]
    img[y-pad:y+h+pad,x-pad:x+w+pad,:3]=np.clip(c,0,255)
    if k=="glass": img[y-pad:y+h+pad,x-pad:x+w+pad,3]=120
import shrink; shrink.save(Image.fromarray(img),os.path.join(A,"textures/entity/su57_mesh.skin"))

# ======================================================= write
os.makedirs(os.path.join(A,"meshes"),exist_ok=True)
vs,ts,ns,fs=[],[],[],{}
for i,g in enumerate(GRIDS):
    x,y,w,h,rot=PL[i]; Q=g["Q"]; n,m=Q.shape[:2]; b=len(vs)+1
    for r in range(n):
        for c in range(m):
            a,bb=(g["lv"][r],g["lu"][c]) if rot else (g["lu"][c],g["lv"][r])
            vs.append(Q[r,c]); ts.append(((x+a*w)/TEX,1-(y+bb*h)/TEX)); ns.append(g["N"][r,c])
    L=fs.setdefault(g["part"]+("" if g["kind"]!="glass" else "@glass"),[])
    for r in range(n-1):
        for c in range(m-1):
            q=[b+r*m+c,b+r*m+c+1,b+(r+1)*m+c+1,b+(r+1)*m+c]; L.append(q if g["flip"] else q[::-1])
# winding: counter-clockwise seen from outside
def wind(q):
    p=[np.array(vs[k-1]) for k in q]; nn=np.cross(p[2]-p[0],p[3]-p[1]); return q if nn@sum(ns[k-1] for k in q)>=0 else q[::-1]
with open(os.path.join(A,"meshes/su57.obj"),"w") as f:
    f.write("# MONOLITH Su-57\n")
    for v in vs:f.write("v %.4f %.4f %.4f\n"%tuple(v))
    for t in ts:f.write("vt %.5f %.5f\n"%t)
    for q in ns:f.write("vn %.4f %.4f %.4f\n"%tuple(q))
    for p,L in fs.items():
        f.write("g %s\n"%p)
        for q in L:f.write("f "+" ".join("%d/%d/%d"%(k,k,k) for k in wind(q))+"\n")
json.dump({"parts":{p:PARTS[p.split("@")[0]] for p in fs}},open(os.path.join(A,"meshes/su57_parts.json"),"w"),indent=1)
V=np.array(vs)
print("verts",len(vs),"quads",sum(map(len,fs.values())),"parts",len(fs))
print("span %.2f  height %.2f  z %.2f..%.2f"%(np.ptp(V[:,0]),V[:,1].max(),V[:,2].min()+CG_S,19.95))
