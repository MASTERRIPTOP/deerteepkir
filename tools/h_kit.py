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
