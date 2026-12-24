# -*- coding: utf-8 -*-
"""Shared parts of the single-rotor helicopters (Mi-24, AH-64, RAH-66): lofts, rotors, stores, paint.
y = height above ground on the wheels, stations s run from the nose, z = s - mast."""
from hardlib import *
MAST=0.
def setup(mast): global MAST; MAST=mast; M.CG_S,M.WL=mast,0.
Pt=lambda x,y,s:(x,y,s-MAST)
class Body:
    """Superellipse sections. eu/el: how square the upper and the lower half are, numbers or functions of s."""
    def __init__(b,W,TP,BT,mid=.5,eu=2.8,el=3.,n=36):
        f=lambda v:v if callable(v) else (lambda s:v); b.W,b.TP,b.BT=map(smooth,(W,TP,BT)); b.mid,b.eu,b.el,b.n=f(mid),f(eu),f(el),n
    def pt(b,s,j,o=0.):
        a=2*math.pi*j/b.n; c,q=math.cos(a),math.sin(a); e=2/(b.eu(s) if q>=0 else b.el(s)); t,l=b.TP(s),b.BT(s); y0=l+(t-l)*b.mid(s)
        return Pt(math.copysign(abs(c)**e,c)*(b.W(s)+o),y0+math.copysign(abs(q)**e,q)*((t-y0) if q>=0 else (y0-l))+(o*q),s)
    def rib(b,s,o=0.): return [b.pt(s,j,o) for j in range(b.n)]
    def strip(b,ss,j0,j1,p,kind="skin",o=0.,out=None,den=1.): grid(p,[[b.pt(s,j,o) for j in range(j0,j1+1)] for s in ss],kind=kind,out=out or "radial",den=den)
def caps(p,rib,kind="skin",out=(0,0,-1)):
    c=np.mean(np.array(rib),0); grid(p,[rib,[tuple(c)]*len(rib)],True,kind,out)
def dome(p,ss,w,sill,top,kind="glass",e=2.4,n=16,o=0.,t0=0.,t1=1.,den=1.3,out=(0,1,-.2)):
    """Bubble canopy: ribs from sill to sill."""
    def r(s):
        L=[]
        for k in range(n+1):
            t=math.pi*(t0+(t1-t0)*k/n); c,q=math.cos(t),math.sin(t); L.append(Pt(math.copysign(abs(c)**(2/e),c)*(w(s)+o),sill(s)+abs(q)**(2/e)*(top(s)-sill(s)+o),s))
        return L
    grid(p,[r(s) for s in ss],kind=kind,out=out,den=den)
def oval(p,x,tab,kind="skin",sg=1,n=24,out="radial"): grid(p,[[Pt((x+dx+math.copysign(abs(math.cos(t))**.85,math.cos(t))*a)*sg,y+math.copysign(abs(math.sin(t))**.85,math.sin(t))*b,s) for t in np.linspace(0,2*math.pi,n+1)[:-1]] for s,dx,y,a,b in tab],True,kind,out)
def foilpts(LE,TE,fs): return [LE+(TE-LE)*f for f in fs]
def plane(p,rows,kind="skin",fs=(0,.03,.10,.25,.45,.7,1),cap=True):
    """Wing, fin or tailplane from rows of (leading edge, trailing edge, thickness): any direction in space."""
    R=[(V3(a),V3(b),t) for a,b,t in rows]; span=R[-1][0]-R[0][0]; ch=R[0][1]-R[0][0]; nn=np.cross(span,ch); nn/=np.linalg.norm(nn)
    for u in (1,-1): grid(p,[[tuple(a+(b-a)*f+nn*u*(t*M.T(f)*.5+.004)) for f in fs] for a,b,t in R],out=tuple(nn*u),kind=kind)
    if cap:
        for (a,b,t),o in ((R[-1],span),(R[0],-span)): grid(p,[[tuple(a+(b-a)*f+nn*u*(t*M.T(f)*.5+.004)) for f in fs] for u in (1,-1)],out=tuple(o),kind=kind)
        grid(p,[[tuple(b+nn*u*.004) for a,b,t in R] for u in (1,-1)],out=tuple(ch),kind=kind)
def rotor(R,n,chord,root=.62,tip="square",hub="steel",cuff="dark",hr=.24):
    """Parts hub, blade, disc. The blade lies along +X with the leading edge at -Z."""
    part("hub"); lathe("hub",[(-.12,.10),(-.10,hr),(.08,hr),(.11,hr*.62),(.17,hr*.55),(.19,.002)],hub,22,"y")
    for k in range(n):
        a=2*math.pi*k/n; d=V3((math.cos(a),0,-math.sin(a))); c=np.cross(d,(0,1,0))
        cyl("hub",tuple(d*.12),tuple(d*(root+.05)),.07,hub,10); box("hub",tuple(d*(root*.80)),(root*.16,.06,.085),cuff,rot((0,1,0),math.degrees(a)),.015)
        cyl("hub",tuple(d*root*.7+V3((0,-.24,0))+c*.13),tuple(d*root*.7+V3((0,.03,0))+c*.13),.018,hub,6); cyl("hub",tuple(d*root*.95+c*-.09),tuple(d*root*.55+c*-.16),.022,hub,6)
    part("blade"); C=chord/2; st=[(root,.10,.055),(root+.22,.13,.05),(root+.62,C,.042),(R*.35,C,.036),(R*.55,C*.99,.031),(R*.78,C*.98,.027),(R*.90,C*.97,.023)]; off=[0]*7
    if tip=="swept": st+=[(R*.945,C*.88,.019),(R*.975,C*.72,.015),(R,C*.42,.009)]; off+=[C*.30,C*.75,C*1.45]
    else: st+=[(R*.985,C*.96,.020),(R,C*.93,.012)]; off+=[0,0]
    foil=lambda x,c,t,o,sg:[(x,sg*max(.003,2.0*t*(math.sqrt(f)*1.1*(1-f)+.02)),o-c*.55+2*c*f) for f in (0,.04,.12,.25,.45,.7,1)]
    for sg in (1,-1): grid("blade",[foil(x,c,t,o,sg) for (x,c,t),o in zip(st,off)],kind="blade",out=(0,sg,0),den=.8)
    part("disc"); grid("disc",[[(math.cos(t)*r,0,math.sin(t)*r) for t in np.linspace(0,2*math.pi,49)[:-1]] for r in (.7,R*.4,R*.7,R*.91,R)],True,"glass",(0,1,0),.25)
def tailrotor(c,R,angles,chord,sg=-1,hubr=.12,kind="blade"):
    """Turns about the X axis. c: hub centre; sg: the side it sits on."""
    c=V3(c); part("trotor",tuple(c),(1,0,0)); lathe("trotor",[(-.10,hubr*.6),(-.08,hubr),(.08,hubr),(.12,hubr*.5),(.13,.002)] if sg>0 else [(-.13,.002),(-.12,hubr*.5),(-.08,hubr),(.08,hubr),(.10,hubr*.6)],"steel",16,"x",tuple(c))
    for a0 in angles:
        a=math.radians(a0); d=V3((0,math.cos(a),math.sin(a))); e=V3((0,-math.sin(a),math.cos(a)))
        cyl("trotor",tuple(c+d*.05),tuple(c+d*R*.24),.035,"steel",8)
        for u in (1,-1): grid("trotor",[[tuple(c+d*r+e*(chord*k*(q-.45))+V3((u*max(.003,.016*math.sin(math.pi*min(1,q*1.15+.03)))+(q-.45)*chord*k*.22,0,0))) for q in (0,.08,.25,.5,.75,1)] for r,k in ((R*.22,.7),(R*.34,1),(R*.7,1),(R*.97,1),(R,.9))],kind=kind,out=(u,0,0),den=1.1)
    part("tdisc",tuple(c)); grid("tdisc",[[tuple(c+V3((0,math.cos(t)*r,math.sin(t)*r))) for t in np.linspace(0,2*math.pi,33)[:-1]] for r in (.15,R*.5,R*.85,R)],True,"glass",(sg,0,0),.35)
def rocketpod(n,x,y,s0,s1,r,rings,kind="pod",tail=.75):
    """Launcher with a drilled front plate. rings: (radius, count, phase)."""
    q=s1-(s1-s0)*.12
    lathe(n,[(s0-MAST,r*.90),(s0+.04-MAST,r),(q-MAST,r),(s1-MAST,r*tail),(s1+.04-MAST,.002)],kind,28,"z",(x,y,0)); lathe(n,[(s0-MAST,r*.90),(s0-.005-MAST,.002)],kind,28,"z",(x,y,0),(0,0,-1))
    for R,k,p in rings:
        for i in range(k):
            a=2*math.pi*i/k+p; c=(x+math.cos(a)*R,y+math.sin(a)*R,0); lathe(n,[(s0-.012-MAST,r*.115),(s0-.012-MAST,.002)],"bore",10,"z",c,(0,0,-1)); lathe(n,[(s0-.006-MAST,r*.137),(s0-.018-MAST,r*.137),(s0-.018-MAST,r*.115)],"steel",10,"z",c)
def tubes(n,cs,s0,s1,r,kind="tube"):
    for cx,cy in cs: lathe(n,[(s0+.03-MAST,r*.88),(s0+.05-MAST,r),(s1-.02-MAST,r),(s1-MAST,r*.88)],kind,16,"z",(cx,cy,0)); lathe(n,[(s0+.035-MAST,r*.88),(s0-MAST,.002)],"cap",16,"z",(cx,cy,0),(0,0,-1)); lathe(n,[(s1-.005-MAST,r*.88),(s1-.005-MAST,.002)],"dark",16,"z",(cx,cy,0),(0,0,1))
def hellfire(n,x,y,s0,L=1.63,r=.089):
    z=lambda s:s-MAST; lathe(n,[(z(s0),.002),(z(s0+.02),r*.45),(z(s0+.07),r*.80),(z(s0+.13),r)],"lens",16,"z",(x,y,0)); lathe(n,[(z(s0+.13),r),(z(s0+L-.03),r),(z(s0+L),r*.8),(z(s0+L),.002)],"missile",16,"z",(x,y,0))
    lathe(n,[(z(s0+.42),r*1.03),(z(s0+.46),r*1.03)],"yellow",16,"z",(x,y,0))
    for k in range(4):
        a=math.radians(45+90*k); d=V3((math.cos(a),math.sin(a),0))
        for f0,f1,h in ((.30,.42,.05),(L-.42,L-.05,.10)):
            c=V3((x,y,0)); q=[c+d*r*.9+V3((0,0,z(s0+f0))),c+d*(r+h)+V3((0,0,z(s0+f0+.10))),c+d*(r+h)+V3((0,0,z(s0+f1))),c+d*r*.9+V3((0,0,z(s0+f1)))]; w=np.cross(d,(0,0,1))
            for u in (1,-1): quad(n,*[tuple(v+w*u*.004) for v in q],"missile",w*u)
def crew(n,x,y,s,visor=True):
    """Head centre at x, y, s."""
    part(n); M.blob(n,(x,y-.33,s+.05),(.22,.27,.16),"suit"); M.blob(n,(x,y,s),(.13,.14,.15),"helmet"); M.blob(n,(x,y-.01,s-.08),(.112,.075,.13),"visor")
    for sg in (-1,1): cyl(n,Pt(x+sg*.20,y-.26,s),Pt(x+sg*.17,y-.50,s-.30),.055,"suit",8)
def seat(n,x,y,s): box(n,Pt(x,y-.36,s+.26),(.21,.38,.05),"dark",bev=.03); box(n,Pt(x,y+.05,s+.24),(.12,.09,.05),"dark",bev=.03); box(n,Pt(x,y-.66,s+.03),(.21,.05,.22),"dark",bev=.02)
def panel(n,x,y,s,w,k=2):
    """Instrument panel with screens facing the crew."""
    box(n,Pt(x,y,s),(w,.14,.06),"dark",bev=.03)
    for i in range(k): c=x+(i-(k-1)/2)*w*1.7/k; h=w*.72/k; quad(n,Pt(c-h,y+.10,s+.062),Pt(c+h,y+.10,s+.062),Pt(c+h,y-.10,s+.062),Pt(c-h,y-.10,s+.062),"screen",(0,0,1))
def leg(d,x,s,top,r,w,twin=0.,lean=0.,brace=None):
    """Undercarriage leg named d: strut from height top at station s+lean down to the axle."""
    n=part("gear_"+d,Pt(x,top,s+lean)); m=V3(Pt(x,top,s+lean)); a=V3(Pt(x,r,s)); h=m+(a-m)*.55; cyl(n,tuple(m),tuple(h),.06,"steel",12); cyl(n,tuple(h),tuple(a),.042,"chrome",12)
    if brace: cyl(n,Pt(*brace),tuple(m+(a-m)*.6),.03,"steel",8)
    cyl(n,tuple(a-V3((twin+.05,0,0))),tuple(a+V3((twin+.05,0,0))),.035,"steel",8); n=part("wheel_"+d,Pt(x,r,s))
    for q in ((-twin,twin) if twin else (0,)): M.wheel(n,x+q,s,r,w)
# ==================================================================== paint
def waves(seed):
    r=np.random.default_rng(seed); K=r.normal(size=(24,3));K/=np.linalg.norm(K,axis=1,keepdims=True);F=r.uniform(.9,2.6,24);Q=r.uniform(0,6.28,24)
    return lambda X,Y,Z,a,b,sc=1.:sum(np.sin((X*K[i,0]+Y*K[i,1]+Z*K[i,2])*F[i]*sc+Q[i]) for i in range(a,b))/math.sqrt(b-a)
def label(t,h=64):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); w=int(f.getlength(t)); im=Image.new("L",(w,h+14),0); ImageDraw.Draw(im).text((0,0),t,255,font=f); return np.array(im)/255.
def stamp(c,u,v,ok,im,col,a=.92):
    h,w=im.shape; i=np.clip((v*h).astype(int),0,h-1); j=np.clip((u*w).astype(int),0,w-1); m=(im[i,j]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
def star(c,X,Y,ok,r,red=(176,34,30.),rim=(226,224,214.)):
    a=np.arctan2(X,Y); q=np.hypot(X,Y); k=(a+math.pi/5)%(2*math.pi/5)-math.pi/5; R=math.sin(math.radians(162))/np.sin(math.radians(162)-np.abs(k)); m=ok&(q<r*R); e=ok&(q<r*1.22*R)
    return np.where(m[...,None],np.array(red),np.where(e[...,None],np.array(rim),c))
def rrect(A,B,a0,a1,b0,b1,r): return np.hypot(np.maximum(np.abs(A-(a0+a1)/2)-(a1-a0)/2+r,0),np.maximum(np.abs(B-(b0+b1)/2)-(b1-b0)/2+r,0))-r      # signed distance to a rounded rectangle
FLAT=dict(dark=(40,43,45),steel=(96,97,94),chrome=(176,178,178),burnt=(70,58,50),bore=(16,16,16),tyre=(38,38,38),hub=(110,118,110),radome=(52,57,60),frame=(58,66,70),screen=(24,74,60),suit=(74,82,58),
 helmet=(196,198,192),visor=(24,28,34),lens=(28,54,72),pod=(92,100,88),tube=(88,96,76),cap=(48,52,46),navl=(190,20,16),navr=(20,170,60),blade=(44,47,49),glass=(74,92,92),missile=(52,58,50),yellow=(206,170,40),inner=(74,92,88),bench=(96,84,58))
def plain(k,g,X,Y,Z,U,V,wave,grain,R,flat=FLAT,tip=(196,164,52.)):
    """Everything that is not painted skin."""
    Z=Z-MAST; c=np.ones(X.shape+(3,))*np.array(flat.get(k,(90,90,90)),float); pt=g["part"]
    if k=="blade" and pt=="blade": c=np.where((Z<-.115)[...,None],np.array((92,94,94.)),c); c=np.where((X>R*.90)[...,None]&(X<R*.96)[...,None],np.array(tip),c)
    if k=="blade" and pt=="trotor":
        P0=PARTS["trotor"]["pivot"]; q=np.hypot(Y-P0[1],Z-P0[2]); m=q.max(); c=np.where(((q>m*.78)&(q<m*.92))[...,None],np.array(tip),c)
    if k=="lens": c=c*(.7+.9*np.clip(1-V-.35*U,0,1))[...,None]
    if k=="screen": c=c*(.8+.5*(((V*9)%1<.2)|((U*5)%1<.08)))[...,None]
    if k=="glass" and pt in("disc","tdisc"):
        q=np.hypot(X,Z) if pt=="disc" else np.hypot(Y-PARTS[pt]["pivot"][1],Z-PARTS[pt]["pivot"][2]); m=R if pt=="disc" else q.max(); c=np.where(((q>m*.90)&(q<m*.97))[...,None],np.array((150,128,52.)),np.array((40,43,45.)))
    elif k=="glass": c=c*(.85+.35*np.clip(1-V,0,1))[...,None]
    if k=="tyre": c=c*(1+.1*wave(X,Y,Z,2,12,30))[...,None]
    if k in("tube","pod","missile"): c=c*(1+.05*wave(X,Y,Z,4,16,5))[...,None]
    return c+grain*1.6
PARTS=M.PARTS
