# -*- coding: utf-8 -*-
"""Shapes that whole families of tanks share: the low Soviet hull, cast turrets, bricks and wedges of reactive armour, plain welded hulls of the big war."""
from tanklib import *
import tanklib as TL
def ring(k,y,w,f,b,ex=.72,ez=.85,n=44,z=0.):
    """One closed ring of a casting: half width, reach forward and back of the turret axis; ex, ez below 1 make it squarer."""
    r=[]
    for t in np.linspace(0,2*math.pi,n+1)[:-1]:
        c,q=math.cos(t),math.sin(t); r.append((np.sign(c)*w*abs(c)**ex,y,k.tz+z+np.sign(q)*(f if q<0 else b)*abs(q)**ez))
    return r
def cast(k,L,kind="paint"): loft(T,[ring(k,*a) for a in L],kind)
def begin_turret(k,r): TP[0]=(0,k.TY,k.tz); k.ring(r); part(T,TP[0],(0,1,0))
def back_to_turret(): part(T,TP[0],(0,1,0))
def sov_hull(k,XI=1.06,nose=.96,lower=.46,sl=1.44,fender=1.09,fz=.30):
    """Low tub with a long sloped front, thin shelves over the tracks."""
    h=k.hl; RD=k.deck
    tub([(-h,nose),(-h+.12,nose+.12),(-h+sl,RD-.02),(1.3,RD),(h-.20,RD),(h,1.14),(h-.20,.60),(h-.50,lower,"dark"),(-h+.70,lower),(-h+.10,nose-.18)],XI)
    for sg in(-1,1): prism(B,[(-h+fz,fender-.05),(-h+fz,fender),(h-.10,fender+.03),(h-.10,fender-.02)],sg*(XI-.04),sg*k.xf,"paint"); quad(B,(sg*XI,fender,-h+sl*.7),(sg*XI,fender,h-.2),(sg*XI,RD,h-.2),(sg*XI,RD,-h+sl),"paint",(sg,0,0))
def shelf(k,sg,items,y,XI=1.08):
    """Along one shelf: (z0,z1,height,kind) with kind box, tank (fuel, rounded, with straps), rack."""
    xo=k.xf-.01
    for z0,z1,h,w in items:
        x0=xo-w[1] if isinstance(w,tuple) else XI; w=w[0] if isinstance(w,tuple) else w; xm=(x0+xo)/2; a=(xo-x0)/2; zm=(z0+z1)/2; b=(z1-z0)/2
        if w=="box":
            box(B,(sg*xm,y+h/2,zm),(a,h/2,b),"paint",bev=.02); box(B,(sg*xm,y+h-.035,zm),(a+.006,.008,b+.006),"dark")
            for q in(-.6,.6): box(B,(sg*(xo+.004),y+h-.05,zm+b*q),(.010,.032,.022),"steel")
        elif w=="tank":
            prof=[(-a,0),(-a,h*.78),(-a*.55,h),(a*.55,h),(a,h*.78),(a,0)]
            for (p0,q0),(p1,q1) in zip(prof,prof[1:]): n=(sg*(q1-q0),p1-p0+1e-6,0); quad(B,(sg*(xm+p0),y+q0,z0),(sg*(xm+p0),y+q0,z1),(sg*(xm+p1),y+q1,z1),(sg*(xm+p1),y+q1,z0),"paint",(sg*(q1-q0),-(p0-p1)*1.,0))
            for z,s in((z0,-1),(z1,1)): grid(B,[[(sg*(xm+p),y+q,z) for p,q in prof],[(sg*xm,y+h*.4,z)]*6],kind="paint",out=(0,0,s))
            for z in(z0+b*.5,z1-b*.5): box(B,(sg*xm,y+h*.5,z),(a+.008,h*.505,.018),"dark")
            lathe(B,[(y+h-.01,.045),(y+h+.03,.045),(y+h+.035,.002)],"steel",12,"y",(sg*(xm-a*.3),0,z0+.18),(0,1,0))
        elif w=="rack": rails(B,sg*(xo-.02),y,z0,z1,h,4); rails(B,sg*(x0+.02),y,z0,z1,h,3); box(B,(sg*xm,y+h*.5,zm),(a*.8,h*.45,b*.9),"canvas",bev=.05)
def sov_back(k,drums=.24,log=True,vents=True,y=None):
    """Engine deck with grilles, fuel drums and the beam behind."""
    h=k.hl; RD=k.deck
    if vents: louvres(B,0,RD+.005,h-2.0,h-1.15,.88,9); louvres(B,0,RD+.005,h-.95,h-.30,.80,6)
    for x in(-.62,.62): box(B,(x,RD+.012,h-2.45),(.34,.014,.30),"paint",bev=.006); box(B,(x,RD+.03,h-2.45),(.05,.012,.012),"steel")
    if drums:
        r=drums; yy=y or 1.24
        for sg in(-1,1):
            lathe(B,[(sg*.07,.002),(sg*.08,r-.03),(sg*.11,r),(sg*.36,r),(sg*.37,r+.012),(sg*.40,r+.012),(sg*.41,r),(sg*.68,r),(sg*.69,r+.012),(sg*.72,r+.012),(sg*.73,r),(sg*.98,r),(sg*1.01,r-.03),(sg*1.02,.002)],"paint",22,"x",(0,yy,h+r+.03)); [box(B,(sg*x,yy-r*.45,h+.06),(.025,r*.75,.12),"dark") for x in(.3,.8)]
    if log: lathe(B,[(-1.38,.002),(-1.37,.115),(1.37,.115),(1.38,.002)],"wood",14,"x",(0,.90,h+.13)); [box(B,(x,.90,h+.13),(.018,.125,.125),"dark") for x in(-1.0,0,1.0)]
def glacis(k,nose=.96,sl=1.44):
    """A point on the front plate: x and the way up from the nose (0) to the deck (1)."""
    h=k.hl; RD=k.deck; return lambda x,t:(x,nose+.12+(RD-.02-nose-.12)*t,-h+.12+(sl-.12)*t)
def gplate(k,x0,x1,t0,t1,nu,nv,th=.06,kind="era",**q): g=glacis(k,**q); plate(B,[g(x0,t0),g(x1,t0),g(x1,t1),g(x0,t1)],(0,.9,-.35),nu,nv,th,kind)
def splash(k,t=.45,**q):
    g=glacis(k,**q); a,b=g(0,t),g(.92,t-.16)
    for sg in(-1,1): m=((a[0]+sg*b[0])/2,(a[1]+b[1])/2+.05,(a[2]+b[2])/2); d=math.degrees(math.atan2(b[2]-a[2],b[0]))*-sg; box(B,m,(.48,.055,.012),"paint",rot((0,1,0),d))
def cheeks(O,P,ya,yb,spec,kind="era"):
    """Reactive armour over a turret: spec = side index -> (columns, rows, thickness)."""
    for i,(nu,nv,th) in spec.items(): clad(O,P,ya,yb,i,nu,nv,th,kind)
def bricks(k,O,y,rows,w=.25,h=.14,th=.07,lean=8,kind="era",skip=()):
    """Small bricks standing along a half outline, both sides."""
    for sg in(-1,1):
        for j in range(rows):
            for i,((x0,z0),(x1,z1)) in enumerate(zip(O,O[1:])):
                if i in skip: continue
                L=math.hypot(x1-x0,z1-z0); n=max(1,int(L/(w+.01)))
                for u in range(n):
                    t=(u+.5)/n; q=(lerp_(x0,x1,t)-j*.02,y+j*(h+.02),lerp_(z0,z1,t)); a=math.degrees(math.atan2(z1-z0,x1-x0)); box(T,(sg*q[0],q[1]+h/2,q[2]),(L/n/2-.006,h/2,th/2),kind,rot((0,1,0),-sg*a)@rot((1,0,0),lean),bev=.012)
def lerp_(a,b,t): return a+(b-a)*t
def searchlight(p,x,y,z,r=.17,k=None):
    lathe(p,[(z+.16,.002),(z+.15,r*.6),(z+.02,r),(z-.10,r),(z-.10,r*.92)],"paint",26,"z",(x,y,0)); lathe(p,[(z-.085,r*.92),(z-.095,.002)],"lens",24,"z",(x,y,0),(0,0,-1)); box(p,(x,y-r-.04,z),(.05,.06,.06),"dark")
def aa_gun(x,y,z,L=1.05): pintle(x,y,z,big=True,L=L); back_to_turret()
def snorkel(x,y,z,L=1.9,r=.085): cyl(T,(x-L/2,y,z),(x+L/2,y,z),r,"paint",16); [box(T,(x+d,y,z),(.02,r+.01,r+.01),"dark") for d in(-L*.32,L*.32)]
def rubber_skirts(k,pan,y0=.60,y1=1.08,th=.018): skirts(k.xo-.02,pan,y0,y1,th,"rubber",cut=.12,bev=.004)
def common_front(k,y=.74,ty=1.2): hooks(.72,y,-k.hl+.04); hooks(.62,.68,k.hl-.16,1); tails(1.40,ty,k.hl-.08)
def gunbase(k,zf,w=.30,h=.24,r=.19):
    """Canvas boot and block where the barrel leaves a cast turret."""
    part("gun",(0,k.gy,k.gz),(1,0,0)); prism("gun",[(zf,k.gy-h*.6),(zf,k.gy+h*.6),(zf+.30,k.gy+h),(k.gz+.25,k.gy+h),(k.gz+.25,k.gy-h),(zf+.30,k.gy-h)],-w,w); lathe("gun",[(zf+.01,r),(zf-.16,r*.86),(zf-.20,r*.62)],"rubber",24,"z",(0,k.gy,0))
def sheet_views():
    pass
# ---------------------------------------------------------------- fighting vehicles
from spglib import cradle,howitzer,brake,lock,door,floor
import h_dims
def arches(AX,R,x0,x1,r=None,y=None):
    """Wheel wells under an overhanging side, axles and springs."""
    r=r or R+.12; y=y or R
    for sg in(-1,1):
        f=lambda t,x,z:(x,y+math.sin(t)*r,z-math.cos(t)*r)
        for z in AX:
            for j in range(6):
                t0,t1=[math.radians(14+(j+i)*25.4) for i in(0,1)]; m=(t0+t1)/2; quad(B,f(t0,sg*x0,z),f(t0,sg*x1,z),f(t1,sg*x1,z),f(t1,sg*x0,z),"dark",(0,-math.sin(m),math.cos(m)))
            cyl(B,(sg*(x0-.25),R,z),(sg*(x0+.20),R,z),.085,"dark",12); cyl(B,(sg*(x0-.02),R+.04,z-.36),(sg*(x0+.12),R,z),.05,"steel",8); cyl(B,(sg*(x0+.05),R+.02,z+.10),(sg*(x0+.02),R+.62,z+.16),.045,"steel",8)
def side_arched(AX,R,r,x,y0,y1,z0,z1,kind="paint",y=None):
    """Side wall with half round cut-outs over the wheels."""
    y=y or R; Z=sorted(set([z0,z1]+[float(np.clip(a+math.cos(t)*r,z0,z1)) for a in AX for t in np.linspace(0,math.pi,13)]))
    def low(z):
        v=y0
        for a in AX:
            q=r*r-(z-a)**2
            if q>0: v=max(v,y+math.sqrt(q))
        return min(v,y1-.02)
    for sg in(-1,1): grid(B,[[(sg*(x[0] if isinstance(x,tuple) else x),low(z),z) for z in Z],[(sg*(x[1] if isinstance(x,tuple) else x),y1,z) for z in Z]],out=(sg,0,0),kind=kind)
def autogun(k,zf,r0=.050,r1=.030,brk=None,w=.17,h=.15,x=0.,sleeve_=.45,box_=True):
    """Automatic gun: block that rises with it, thin barrel with a heavy root, flash hider."""
    part("gun",(0,k.gy,k.gz),(1,0,0))
    if box_: prism("gun",[(zf,k.gy-h*.7),(zf,k.gy+h*.7),(zf+.30,k.gy+h),(k.gz+.10,k.gy+h),(k.gz+.10,k.gy-h),(zf+.30,k.gy-h)],x-w,x+w)
    part("barrel",(0,k.gy,k.gz),(1,0,0)); g=k.gy; cyl("barrel",(x,g,zf+.04),(x,g,zf-sleeve_),r0,"barrel",16); cyl("barrel",(x,g,zf-sleeve_),(x,g,k.mz+.16),r1,"barrel",14,r2=r1*.88)
    b=brk or r1*1.75; lathe("barrel",[(k.mz+.22,r1*.9),(k.mz+.20,b),(k.mz+.02,b),(k.mz,b*.8),(k.mz,r1*.55)],"barrel",16,"z",(x,g,0)); lathe("barrel",[(k.mz-.001,r1*.55),(k.mz-.002,.002)],"bore",12,"z",(x,g,0),(0,0,-1)); [box("barrel",(x+sg*b*.92,g,k.mz+.11),(.006,b*.35,.05),"bore") for sg in(-1,1)]
def missiles(k,P,L=1.25,r=.085,kind="tube",frame=True,caps="red"):
    """Launch tubes that rise with the gun; P: (x,y) of each, z: middle."""
    part("atgm",(0,k.gy,k.gz),(1,0,0))
    for x,y,z in P:
        cyl("atgm",(x,y,z-L/2),(x,y,z+L/2),r,kind,18); lathe("atgm",[(z-L/2-.02,r*1.08),(z-L/2+.08,r*1.12),(z-L/2+.10,r)],"dark",18,"z",(x,y,0)); lathe("atgm",[(z-L/2-.005,r*.92),(z-L/2-.02,.002)],caps,18,"z",(x,y,0),(0,0,-1)); lathe("atgm",[(z+L/2,r*.92),(z+L/2+.01,.002)],"dark",18,"z",(x,y,0),(0,0,1)); lathe("atgm",[(z+L*.2,r*1.1),(z+L*.2+.06,r*1.1)],"dark",18,"z",(x,y,0))
    back_to_turret()
def back_doors(x,y0,y1,z,lean=0.,ports=True):
    """Two doors at the back."""
    quad(B,(-x-.02,y0-.02,z-.012),(x+.02,y0-.02,z-.012),(x+.02,y1+.02,z-.012-lean),(-x-.02,y1+.02,z-.012-lean),"bore",(0,0,1))
    for sg in(-1,1):
        p=part("rdoor_"+("l" if sg<0 else "r"),(sg*(x+.02),(y0+y1)/2,z),(0,1,0)); q=[(sg*.015,y0,z),(sg*x,y0,z),(sg*x,y1,z-lean),(sg*.015,y1,z-lean)]; plate(p,q,(0,0,1),1,1,.06,"paint",gap=0,bev=.02); pair(p,q,(0,0,1),"dark","dark")
        if ports: lathe(p,[(z+.055-lean*.6,.09),(z+.085-lean*.6,.08),(z+.09-lean*.6,.002)],"paint",16,"z",(sg*x*.55,y0+(y1-y0)*.70,0),(0,0,1)); box(p,(sg*.08,y0+(y1-y0)*.45,z+.075-lean*.45),(.05,.014,.012),"steel"); [cyl(p,(sg*(x-.01),y0+(y1-y0)*t,z+.03),(sg*(x-.01),y0+(y1-y0)*t+.12,z+.03),.022,"steel",8) for t in(.12,.75)]
    part(B)
def back_ramp(x,y0,y1,z,lean=0.,wdoor=True):
    """One ramp hinged below."""
    quad(B,(-x-.02,y0,z-.012),(x+.02,y0,z-.012),(x+.02,y1,z-.012-lean),(-x-.02,y1,z-.012-lean),"bore",(0,0,1)); p=part("ramp",(0,y0,z),(1,0,0)); q=[(-x,y0,z),(x,y0,z),(x,y1,z-lean),(-x,y1,z-lean)]; plate(p,q,(0,0,1),1,1,.07,"paint",gap=0,bev=.02); pair(p,q,(0,0,1),"dark","dark")
    if wdoor: c=lambda u,v:tuple(bil(q,u,v)+V3((0,0,.072))); plate(p,[c(.52,.12),c(.88,.12),c(.88,.88),c(.52,.88)],(0,0,1),1,1,.02,"paint",gap=0,bev=.008)
    [cyl(p,(s*x*.7-.10,y0+.02,z+.05),(s*x*.7+.10,y0+.02,z+.05),.035,"steel",10) for s in(-1,1)]; part(B)
def vision(x,y,z,yaw=0,w=.10): scope(B,x,y,z,w,yaw)
def ports(sg,x,y,zs,p=B):
    for z in zs: lathe(p,[(sg*.0,.085),(sg*.025,.08),(sg*.03,.002)],"paint",14,"x",(sg*x,y,z),(sg,0,0)); box(p,(sg*x*.985,y+.24,z),(.035,.055,.10),"dark",bev=.01)
def wavebreaker(y,z,x,h=.36,ang=30):
    R=rot((1,0,0),ang); box(B,(0,y,z),(x,.018,h),"paint",R,bev=.01); [box(B,tuple(V3((s*x*.6,y,z))+R@V3((0,.03,0))),(.03,.014,h*.9),"dark",R) for s in(-1,1)]
def rwheels(k,w=.17,rim=.56,lugs=20,bolts=10): tyre_wheel(k.rw,w,rim,lugs,bolts); FLAT.update(tube=(92,98,74),mirror=(126,144,156))
FLAT.update(tube=(92,98,74))
