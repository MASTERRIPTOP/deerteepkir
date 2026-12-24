# -*- coding: utf-8 -*-
"""Building kit for the armour. Units are model pixels, sixteen to the metre; feet at 0, front is -Z, +X is the right hand.
Pieces have rounded edges and smooth normals; every texel knows where it is on the body, so camouflage runs on from piece to piece and pieces shade each other."""
import json,math,os,zlib,ctypes
import numpy as np
from PIL import Image,ImageDraw,ImageFont
H=os.path.dirname(os.path.abspath(__file__)); A=os.path.join(H,"../src/main/resources/assets/monolith_f35b"); D=9
JOINT=dict(head=(0,24,0),torso=(0,24,0),armR=(5,22,0),armL=(-5,22,0),thighR=(1.9,12,0),thighL=(-1.9,12,0),shinR=(1.9,6,0),shinL=(-1.9,6,0),cape=(0,23,3.4))
def clib(n):
    if not os.path.exists(H+"/lib%s.so"%n) or os.path.getmtime(H+"/lib%s.so"%n)<os.path.getmtime(H+"/%s.c"%n): os.system("gcc -O3 -ffast-math -shared -fPIC %s/%s.c -o %s/lib%s.so -lm"%(H,n,H,n))
    return ctypes.CDLL(H+"/lib%s.so"%n)
rl,al=clib("rast"),clib("suitao"); ptr=lambda a:a.ctypes.data_as(ctypes.c_void_p); F=ctypes.c_float; f32=lambda a:np.ascontiguousarray(a,np.float32)
hx=lambda s:np.array([int(s[i:i+2],16) for i in(0,2,4)],float) if isinstance(s,str) else np.array(s,float)
def Rm(ax,d):
    c,s=math.cos(math.radians(d)),math.sin(math.radians(d)); return np.array({"x":[[1,0,0],[0,c,-s],[0,s,c]],"y":[[c,0,s],[0,1,0],[-s,0,c]],"z":[[c,-s,0],[s,c,0],[0,0,1]]}[ax])
class Sf:                                                   # what a material sees: P where, N outward, X,Y from the upper left corner, W,H size, E distance to the rim, all in model pixels
    def nz(s,sx,sy=None,sz=None,seed=0,P=None):
        P=s.P if P is None else P; o=np.empty(P.shape[:2],np.float32); al.noise(o.size,ptr(f32(P)),F(sx),F(sy or sx),F(sz or sx),int(seed),ptr(o)); return o
# ================================================================= materials
def weave(s,k=.05): x,y=(s.X*D).astype(int),(s.Y*D).astype(int); return 1+k*(((x+y)&1)*2-1)+.5*k*s.r.normal(0,1,s.X.shape)
def folds(s,k=.16): n=s.nz(2.2,.75,2.2,5)+.5*s.nz(.9,2.4,.9,6); return 1+k*np.clip(n,-.8,.8)+.10*np.clip(s.nz(3.4,3.4,3.4,8),-1,1)
def cloth(s,c,seam=True):
    a=hx(c)*(weave(s)*folds(s))[...,None]; q=((np.abs((s.X%1.1)-.55)<.05)|(np.abs((s.Y%1.1)-.55)<.05)); a=np.where(q[...,None],a*1.05,a); a=np.where((s.E<.20)[...,None]&bool(seam),a*.80,a); return a
def quilt(s,c): a=cloth(s,c,False); d=np.abs((s.X%1.55)/1.55-.5)*2; return a*(1.10-.42*d**6-.10*d)[...,None]
CAMO=dict(emr=("5c6040","3b4430","25291f","7a7250"),emrd=("8c8263","6b6247","3c3a2c","a59a78"),multi=("80775a","5f6446","4a3f2f","a3987a","30302a"),black=("26282b","1d1f22","17181a","2f3236"),autumn=("564a38","40352a","2a2820","685a44"),gray=("4b4f53","3a3e42","292c2f","5d6266"),night=("2b323a","20262d","171b20","38414b"))
def camo(s,kind,tex=True):
    c=[hx(q) for q in CAMO[kind]]
    if kind in("multi",):
        n1,n2,n3=s.nz(3.0,1.7,3.0,11)+.4*s.nz(1.1,.7,1.1,12),s.nz(2.6,1.3,2.6,13)+.45*s.nz(.9,.5,.9,14),s.nz(1.5,.55,1.5,15)+.3*s.nz(.6,.3,.6,16); a=np.broadcast_to(c[0],s.P.shape).copy(); t=np.clip((n1-.02)*4,0,1)[...,None]; a=a*(1-t)+c[1]*t; t=np.clip((s.nz(4,2.2,4,17)-.25)*3,0,1)[...,None]*.7; a=a*(1-t)+c[3]*t; a=np.where((n2>.50)[...,None],c[2],a); a=np.where((n3>.66)[...,None],c[3]*1.08,a); a=np.where((n3<-.78)[...,None],c[4],a)
    else:
        q=1/3.; P=np.floor(s.P/q)*q+q/2; n=s.nz(2.4,1.5,2.4,21,P)+.75*s.nz(.75,.5,.75,22,P); m=s.nz(1.9,1.2,1.9,23,P)+.8*s.nz(.7,.45,.7,24,P); a=np.broadcast_to(c[0],s.P.shape).copy(); a=np.where((n>.12)[...,None],c[1],a); a=np.where((m>.55)[...,None],c[2],a); a=np.where((m<-.72)[...,None],c[3],a)
    return a*(weave(s,.04)*folds(s,.12))[...,None]*(.80 if False else 1) if tex else a
def fab(s,c): return camo(s,c[5:]) if isinstance(c,str) and c.startswith("camo:") else cloth(s,c)
def molle(s,c,p=1.32):                                      # bag cloth with rows of webbing, bar-tacked every inch and a half
    a=fab(s,c); y=((s.Y-.35)%p)/p; on=(y<.60)&(s.X>.22)&(s.X<s.W-.22)&(s.Y>.35)&(s.Y<s.H-.3); a=np.where(on[...,None],a*(1.16-.22*y/.60)[...,None],a*.80); a=np.where((on&(y>.52))[...,None],a*.60,a); a=np.where((on&(y<.08))[...,None],a*1.10,a); x=(s.X%1.45)/1.45; a=np.where((on&(np.abs(x-.5)<.06))[...,None],a*.62,a); return a
def pouch(s,c):
    a=fab(s,c); f=s.H*.36; a=np.where((np.abs(s.Y-f)<.10)[...,None],a*.45,a); a=np.where(((s.Y>f)&(s.Y<f+.35))[...,None],a*.75,a); a=np.where((s.Y<f)[...,None],a*1.07,a); m=np.abs(s.X-s.W/2); a=np.where(((m<.34)&(s.Y<f+.55)&(s.Y>.1))[...,None],a*.70,a); a=np.where(((m<.40)&(np.abs(s.Y-f-.25)<.26))[...,None],hx("1b1c1d")*(1.3-(s.Y-f)*.6)[...,None],a); st=(np.abs(s.E-.22)<.05)&(((s.X+s.Y)*D).astype(int)%3>0); return np.where(st[...,None],a*1.22+4,np.where((s.E<.12)[...,None],a*.78,a))
def strap(s,c): a=hx(c)*(1+.05*s.r.normal(0,1,s.X.shape)+.08*np.sin(s.X*16)*(s.W<s.H)+.08*np.sin(s.Y*16)*(s.W>=s.H))[...,None]; st=(np.abs(s.E-.18)<.05)&(((s.X+s.Y)*D).astype(int)%3>0); return np.where(st[...,None],a*1.35+6,np.where((s.E<.1)[...,None],a*.75,a))
def hard(s,c,worn=1.,bare="8a8c8a"):                        # paint on a plate: dust low down, bare metal along the rims, scratches
    base=camo(s,c[5:],False) if isinstance(c,str) and c.startswith("camo:") else np.broadcast_to(hx(c),s.P.shape); n=s.nz(1.8,1.8,1.8,31); f=s.nz(.35,.35,.35,32); a=base*(1+.06*n+.05*f+.025*s.r.normal(0,1,n.shape))[...,None]*(1.07-.16*s.Y/s.H)[...,None]; a=a*(1-.10*np.clip(s.nz(1.0,3.5,1.0,33),0,1))[...,None]
    if worn: w=(s.E<.13+.16*np.clip(f+.35*n,0,1))&(f+.6*n>.12/worn); a=np.where(w[...,None],a*.62+hx(bare)*(.24+.10*f)[...,None],a); q=s.nz(.16,2.2,.16,34)+.4*s.nz(.8,.8,.8,35); a=np.where((q>1.02/worn**.2)[...,None],a*.80+hx(bare)*.13,a)
    return np.where(((s.E>.30)&(s.E<.38)&(min(s.W,s.H)>2.2))[...,None],a*.86,a)
def metal(s,c): n=s.nz(.25,3,.25,41)*(s.W<s.H)+s.nz(3,.25,3,42)*(s.W>=s.H); a=hx(c)*(1+.10*n+.06*s.nz(1,1,1,43)+.03*s.r.normal(0,1,n.shape))[...,None]; return np.where((s.E<.10)[...,None],a*1.28,a)
def poly(s,c): a=hx(c)*(1+.05*s.nz(.7,.7,.7,51)+.045*s.r.normal(0,1,s.X.shape))[...,None]; return np.where((s.E<.09)[...,None],a*1.20,a)
def rubber(s,c): return hx(c)*(1+.09*s.nz(1.2,1.2,1.2,61)+.02*s.r.normal(0,1,s.X.shape))[...,None]
def leather(s,c): n=s.nz(.32,.32,.32,71); a=hx(c)*(1+.11*n+.12*s.nz(1.5,1.0,1.5,72)+.02*s.r.normal(0,1,n.shape))[...,None]; a=np.where((s.nz(.5,.18,.5,73)>.62)[...,None],a*.80,a); st=(np.abs(s.E-.26)<.05)&(((s.X+s.Y)*D).astype(int)%3>0); return np.where(st[...,None],a*1.4+8,a)
def grass(s,c): c=[hx(q) for q in(("4a4f33","5d5a3a","39402b","6d6546") if c is None else c)]; n=s.nz(.30,2.6,.30,81); m=s.nz(1.3,1.6,1.3,82); a=np.where((n>.25)[...,None],c[1],np.where((n<-.30)[...,None],c[2],c[0])); a=np.where((m+.4*n>.62)[...,None],c[3],a); return a*(1+.20*s.nz(.18,1.6,.18,83)+.05*s.r.normal(0,1,n.shape))[...,None]
def lens(s,c): u=(s.X/s.W+s.Y/s.H)/2; a=hx(c)*(1.55-1.35*u)[...,None]; g=np.exp(-((u-.24)/.07)**2)*.55+np.exp(-((u-.40)/.03)**2)*.25; return a*(1-g[...,None])+np.array((196,206,212))*g[...,None]
def led(s,c): return np.broadcast_to(hx(c),s.P.shape)*1.
def vent(s,c): a=poly(s,c); return np.where((((s.X%.62)<.34)&(s.E>.25))[...,None],a*.25,a)
def mail(s,c): x,y=s.X*3.2,s.Y*3.2; q=np.abs(np.sin((x+np.floor(y)%2*.5)*math.pi))*np.abs(np.sin(y*math.pi)); return hx(c)*(.45+.95*q)[...,None]
MATS={f.__name__:f for f in(cloth,quilt,fab,molle,pouch,strap,hard,metal,poly,rubber,leather,grass,lens,led,vent,mail)}
# ================================================================= marks: f(s,a,g)
def font(px,bold=True):
    for n in("DejaVuSansCondensed-Bold.ttf","DejaVuSans-Bold.ttf","LiberationSans-Bold.ttf"):
        for d in("/usr/share/fonts/truetype/dejavu/","/usr/share/fonts/truetype/liberation/",""):
            try: return ImageFont.truetype(d+n,px)
            except OSError: pass
    return ImageFont.load_default()
def text(t,h=1.2,c="8f8c78",x=.5,y=.5,bg=None):             # stencilled words; h: height of a letter
    def f(s,a,g):
        k=4; ft=font(max(4,int(h*D*k*1.35))); b=ft.getbbox(t); im=Image.new("L",(b[2]-b[0]+2*k,b[3]-b[1]+2*k),0); ImageDraw.Draw(im).text((k-b[0],k-b[1]),t,255,font=ft); w,hh=max(1,im.width//k),max(1,im.height//k)
        if w>a.shape[1]-2: hh=max(1,hh*(a.shape[1]-2)//w); w=a.shape[1]-2
        m=np.asarray(im.resize((w,hh),Image.BOX))/255.; y0,x0=int((a.shape[0]-hh)*y),int((a.shape[1]-w)*x); y0=max(0,y0); m=m[:a.shape[0]-y0]; hh=len(m)
        if bg: p=D//3; a[max(0,y0-p):y0+hh+p,max(0,x0-p):x0+w+p]=a[max(0,y0-p):y0+hh+p,max(0,x0-p):x0+w+p]*.15+hx(bg)*.85
        q=a[y0:y0+hh,x0:x0+w]; a[y0:y0+hh,x0:x0+w]=q*(1-m[...,None]*.88)+hx(c)*m[...,None]*.88
    f.once=True; return f
def area(x0,y0,x1,y1,c,lit=False,k=1.):                     # a rectangle in shares of the face
    def f(s,a,g): m=(s.X>x0*s.W)&(s.X<x1*s.W)&(s.Y>y0*s.H)&(s.Y<y1*s.H); a[m]=a[m]*(1-k)+hx(c)*k; lit and g.__setitem__(m,(*hx(c),255))
    return f
def seam(ys=(),xs=(),k=.55,w=.07):
    def f(s,a,g):
        for y in ys: a[np.abs(s.Y-y*s.H)<w]*=k
        for x in xs: a[np.abs(s.X-x*s.W)<w]*=k
    return f
def bolts(r=.17,i=.55):
    def f(s,a,g):
        for x in(i,s.W-i):
            for y in(i,s.H-i): d=np.hypot(s.X-x,s.Y-y); a[d<r*1.35]*=.55; m=d<r; a[m]=hx("77797a")*(1.15-(s.Y-y+r)[m]*1.2)[:,None]
    return f
def slots(n=4,y0=.3,y1=.7,w=.16):
    def f(s,a,g):
        for i in range(n): x=s.W*(i+1)/(n+1); a[(np.abs(s.X-x)<w)&(s.Y>y0*s.H)&(s.Y<y1*s.H)]*=.18
    return f
def holes(rows=2,n=5,r=.16,y0=.35,y1=.7):
    def f(s,a,g):
        for j in range(rows):
            for i in range(n): a[np.hypot(s.X-s.W*(i+1)/(n+1),s.Y-s.H*(y0+(y1-y0)*(j/max(1,rows-1))))<r]*=.15
    return f
def cut(x0,y0,x1,y1):                                       # an opening
    def f(s,a,g): a[(s.X>x0*s.W)&(s.X<x1*s.W)&(s.Y>y0*s.H)&(s.Y<y1*s.H)]=-1
    return f
def ragged(deep=.8,seed=1):
    def f(s,a,g): r=np.random.default_rng(seed); n=int(s.W*2)+2; e=np.interp(s.X,np.linspace(0,s.W,n),r.uniform(0,deep,n)); a[s.Y>s.H-e]=-1
    return f
# ================================================================= the kit
FD={"front":((-1,0,0),(0,-1,0),(0,0,-1)),"back":((1,0,0),(0,-1,0),(0,0,1)),"right":((0,0,-1),(0,-1,0),(1,0,0)),"left":((0,0,1),(0,-1,0),(-1,0,0)),"top":((-1,0,0),(0,0,-1),(0,1,0)),"bottom":((-1,0,0),(0,0,1),(0,-1,0))}
class Kit:
    def __init__(s,key): s.key,s.sf,s.so=key,[],[]
    def solid(s,part,c,R,h,r,mir):
        q=np.concatenate([c,R.reshape(-1),h,[r]]); s.so.append(q)
        if mir: M=np.diag((-1.,1,1)); s.so.append(np.concatenate([M@c,(M@R).reshape(-1),h,[r]]))
    def add(s,part,P,N,xs,ys,mat,col,on=(),mir=False):
        on=tuple(on); plain=tuple(q for q in on if not getattr(q,"once",False)); a=(part,P,N,np.array(xs,float),np.array(ys,float),mat,col)
        if mir and len(plain)<len(on): s.sf.append(a+(on,(1,))); s.sf.append(a+(plain,(-1,)))      # words are not mirrored onto the other side
        else: s.sf.append(a+(on,(1,-1) if mir else (1,)))
    def box(s,part,p,z,mat,col,r=.45,infl=0.,rot=(),piv=None,taper=(1,1),shift=(0,0),on={},skip=(),face={},solid=True,two=False,puff=0.):
        """p: least corner, z: size, r: rounding, taper: how wide the top is, shift: and how far it leans, puff: how much the faces swell."""
        two=two or False; p,z=np.array(p,float)-infl,np.array(z,float)+2*infl; h=z/2; c=p+h; r=min(r,*(h*.98)); pv=c if piv is None else np.array(piv,float); R=np.eye(3)
        for a,d in rot: R=Rm(a,d)@R
        cc=R@(c-pv)+pv
        if solid: s.solid(part,cc,R,h*np.array(((1+taper[0])/2,1,(1+taper[1])/2)),r,two)
        for n,(U,V,W) in FD.items():
            if n in skip: continue
            U,V,W=map(np.array,(U,V,W)); hu,hv=abs(U)@h,abs(V)@h; bk=lambda q:np.array([-q,-(q-r),q-r,q]) if puff==0 else np.array([-q,-(q-r),-(q-r)*.5,0,(q-r)*.5,q-r,q])
            u,v=bk(hu),bk(hv); Q=u[None,:,None]*U+v[:,None,None]*V+W*(abs(W)@h); I=np.clip(Q,-(h-r),h-r); d=Q-I; N=d/np.linalg.norm(d,axis=-1,keepdims=True); P=I+N*r
            if puff: P=P+W*(puff*np.cos(u/hu*math.pi/2)[None,:]*np.cos(v/hv*math.pi/2)[:,None])[...,None]
            t=((P[...,1]/h[1]+1)/2)[...,None]; P=np.concatenate([P[...,:1]*(1+(taper[0]-1)*t)+shift[0]*t,P[...,1:2],P[...,2:]*(1+(taper[1]-1)*t)+shift[1]*t],-1); P=(P+c-pv)@R.T+pv; N=N@R.T
            m,k=face.get(n,(mat,col)); o=on.get(n,()); o=o if isinstance(o,(list,tuple)) else (o,); s.add(part,P,N,u+hu,v+hv,m,k,tuple(q for q in o if q),two)
    def pair(s,part,p,z,mat,col,**k): s.box(part+"R" if part in("arm","thigh","shin") else part,p,z,mat,col,two=True,**k)
    def dome(s,part,c,rad,low,mat,col,e=(4.,4.6),on=(),n=(9,28),solid=True,inner=None):
        """A shell over the head: squarish ellipsoid cut off below at low(angle), angle 0 in front, going to the right hand."""
        c=np.array(c,float); rx,ry,rz=rad; nl,na=n; A_=np.linspace(-math.pi,math.pi,na+1); sg=lambda v,q:np.sign(v)*np.abs(v)**q; P=np.zeros((nl+1,na+1,3))
        for j,a in enumerate(A_):
            y1=low(a); t1=(y1-c[1])/ry; 
            for i in range(nl+1):
                f=i/nl; t=1-(1-t1)*(f**1.35 if t1>0 else f**1.35); t=min(1.,max(-1,t)); k=(1-abs(t)**e[1])**(1/e[1]) if t>0 else 1.; P[i,j]=c+np.array((sg(math.sin(a),2/e[0])*rx*k,t*ry,-sg(math.cos(a),2/e[0])*rz*k))
        s.grid(part,P,mat,col,on,wrap=True,cen=c)
        if solid: s.solid(part,c+np.array((0,ry*.28,0)),np.eye(3),np.array((rx*.97,ry*.70,rz*.97)),1.8,False)
    def grid(s,part,P,mat,col,on=(),wrap=False,cen=None,two=False):
        P=np.array(P,float); du=np.roll(P,-1,1)-np.roll(P,1,1) if wrap else np.gradient(P,axis=1)
        if wrap: du[:,0]=du[:,-1]=P[:,1]-P[:,-2]
        dv=np.gradient(P,axis=0); N=np.cross(du,dv); L=np.linalg.norm(N,axis=-1,keepdims=True); N=np.where(L>1e-7,N/np.maximum(L,1e-9),(0,1.,0)); cen=P.reshape(-1,3).mean(0) if cen is None else np.array(cen,float); 
        if ((P-cen)*N).sum()<0: N=-N; 
        N=np.where(L>1e-7,N,(0,1.,0)); xs=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(P,axis=1),axis=-1).max(0))]); ys=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(P,axis=0),axis=-1).max(1))]); s.add(part,P,N,xs,ys,mat,col,on if isinstance(on,(list,tuple)) else (on,),two)
    def tube(s,part,pts,r,mat,col,n=8,cap=True,two=False,on=(),lens_=None,solid=True):
        """Round thing along points; r one radius or one for each. lens_: glass on the far end."""
        pts=np.array(pts,float); r=np.full(len(pts),r) if np.isscalar(r) else np.array(r,float); G=[]; u=None
        for i,p in enumerate(pts):
            d=pts[min(i+1,len(pts)-1)]-pts[max(i-1,0)]; d/=np.linalg.norm(d)+1e-9
            if u is None: u=np.cross(d,(0,1,0) if abs(d[1])<.9 else (1,0,0))
            u=u-d*(u@d); u/=np.linalg.norm(u); w=np.cross(d,u); G.append([p+r[i]*(u*math.cos(t)+w*math.sin(t)) for t in np.linspace(0,2*math.pi,n+1)])
        G=np.array(G); N=np.array([[(q-p)/(np.linalg.norm(q-p)+1e-9) for q in g] for g,p in zip(G,pts)]); xs=np.linspace(0,2*math.pi*r.max(),n+1); ys=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(pts,axis=0),axis=1))+1e-3*np.arange(1,len(pts))]); s.add(part,G,N,xs,ys,mat,col,on if isinstance(on,(list,tuple)) else (on,),two)
        if solid:
            for a,b,q in zip(pts,pts[1:],r):
                d=b-a; L=np.linalg.norm(d); 
                if L<1e-3: continue
                d/=L; x=np.cross(d,(0,1,0) if abs(d[1])<.9 else (1,0,0)); x/=np.linalg.norm(x); s.solid(part,(a+b)/2,np.stack([x,d,np.cross(x,d)],1),np.array((q,L/2,q)),q*.6,two)
        if cap:
            for i,e in((0,1),(-1,-2)):
                d=pts[i]-pts[e]; d/=np.linalg.norm(d); m,k=(("lens",lens_) if lens_ and i==-1 else (mat,col)); g=G[i][:-1]; q=max(4,n//2*2); C=pts[i]
                # a disc as a grid of two halves
                P=np.stack([g[np.arange(0,n//2+1)],np.array([C]*(n//2+1)),g[(-np.arange(0,n//2+1))%n]]); NN=np.broadcast_to(d,P.shape); w=2*r[i]; s.add(part,P,NN,np.linspace(0,w,n//2+1),[0,r[i],2*r[i]],m,k,(),two)
    # --------------------------------------------------------------- painting and writing
    def write(s):
        SO=f32(np.array(s.so)); ims=[]
        for q,(part,P,N,xs,ys,mat,col,on,mir) in enumerate(s.sf):
            W,Hh=xs[-1],ys[-1]; w,h=max(2,round(W*D)),max(2,round(Hh*D)); X,Y=np.meshgrid((np.arange(w)+.5)/w*W,(np.arange(h)+.5)/h*Hh); j=np.clip(np.searchsorted(xs,X[0],"right")-1,0,len(xs)-2); i=np.clip(np.searchsorted(ys,Y[:,0],"right")-1,0,len(ys)-2)
            fu=((X[0]-xs[j])/(xs[j+1]-xs[j]+1e-9))[None,:,None]; fv=((Y[:,0]-ys[i])/(ys[i+1]-ys[i]+1e-9))[:,None,None]; S=lambda M:M[i][:,j]*(1-fu)*(1-fv)+M[i][:,j+1]*fu*(1-fv)+M[i+1][:,j]*(1-fu)*fv+M[i+1][:,j+1]*fu*fv
            f=Sf(); f.P,f.N,f.X,f.Y,f.W,f.H=S(P),S(N),X,Y,W,Hh; f.E=np.minimum(np.minimum(X,W-X),np.minimum(Y,Hh-Y)); f.r=np.random.default_rng(zlib.crc32(("%s%d"%(s.key,q)).encode()))
            kw={}; m=mat
            if isinstance(m,tuple): m,kw=m
            a=np.array(MATS[m](f,col,**kw),float); g=np.zeros((h,w,4))
            for o in on: o(f,a,g)
            if m=="led": g[...,:3]=a; g[...,3]=255
            sh=np.empty(h*w,np.float32); NN=f.N/(np.linalg.norm(f.N,axis=-1,keepdims=True)+1e-9); al.ao(h*w,ptr(f32(f.P)),ptr(f32(NN)),len(SO),ptr(SO),ptr(sh)); hole=a[...,0]<0
            a=a*1.30*np.clip(1.04-.70*sh.reshape(h,w),.26,1.04)[...,None]; a=255*(np.clip(a,0,255)/255)**.86; im=np.dstack([np.clip(a,0,255),np.where(hole,0,255)]).astype(np.uint8); ims.append((im,g.astype(np.uint8) if g[...,3].any() else None))
        flat=[(q,0) for q in range(len(ims))]+[(q,1) for q in range(len(ims)) if ims[q][1] is not None]; flat.sort(key=lambda t:-ims[t[0]][0].shape[0]); TW=TH=512; pos={}
        while True:
            X=Y=row=0; ok=True; pos={}
            for t in flat:
                h,w=ims[t[0]][t[1]].shape[0]+2,ims[t[0]][t[1]].shape[1]+2
                if X+w>TW: X=0; Y+=row; row=0
                if Y+h>TH or w>TW: ok=False; break
                pos[t]=(X+1,Y+1); X+=w; row=max(row,h)
            if ok: break
            TW*=2; TH=TW
        T=TW; img=np.zeros((T,T,4),np.uint8); V,U,NN,G=[],[],[],{}
        for (q,l),(x,y) in pos.items():
            a=ims[q][l]; h,w=a.shape[:2]; img[y-1:y+h+1,x-1:x+w+1]=np.pad(a,((1,1),(1,1),(0,0)),"edge"); part,P,N,xs,ys,mat,col,on,mir=s.sf[q]; r,c=P.shape[:2]; P=P+N*.02 if l else P
            for m in mir:
                pt=part if m>0 else part.replace("armR","armL").replace("thighR","thighL").replace("shinR","shinL"); b=len(V)+1
                for i in range(r):
                    for j in range(c): V.append((P[i,j,0]*m/16,P[i,j,1]/16,P[i,j,2]/16)); NN.append((N[i,j,0]*m,N[i,j,1],N[i,j,2])); U.append(((x+.03+xs[j]/xs[-1]*(w-.06))/T,1-(y+.03+ys[i]/ys[-1]*(h-.06))/T))
                for i in range(r-1):
                    for j in range(c-1):
                        k=[b+i*c+j,b+i*c+j+1,b+(i+1)*c+j+1,b+(i+1)*c+j]
                        C=[np.array(V[z-1]) for z in k]
                        if np.linalg.norm(np.cross(C[2]-C[0],C[3]-C[1]))<1e-9: continue
                        G.setdefault(pt+("Glow" if l else ""),[]).append(k)
        alp=img[...,3]; o=Image.fromarray(img[...,:3]).quantize(255,method=Image.Quantize.MEDIANCUT,kmeans=2); i=np.array(o); i[alp==0]=255; pal=o.getpalette()[:765]; pal+=[0]*(768-len(pal)); o=Image.fromarray(i,"P"); o.putpalette(pal); o.save(A+"/textures/entity/suit_%s.png"%s.key,transparency=255)
        with open(A+"/meshes/suit_%s.obj"%s.key,"w") as f:
            f.write("".join("v %.4f %.4f %.4f\n"%v for v in V)+"".join("vt %.5f %.5f\n"%t for t in U)+"".join("vn %.2f %.2f %.2f\n"%tuple(n) for n in NN))
            for p,L in G.items(): f.write("g %s\n"%p+"".join("f "+" ".join("%d/%d/%d"%(k,k,k) for k in q)+"\n" for q in L))
        json.dump({"parts":{p:{"pivot":[v/16 for v in JOINT[p.replace("Glow","")]],"axis":[1,0,0]} for p in G}},open(A+"/meshes/suit_%s_parts.json"%s.key,"w"))
        s.V,s.U,s.N,s.G,s.img=np.array(V),np.array(U),np.array(NN),G,np.dstack([np.array(o.convert("RGB")),alp]); print("%-14s %5d quads  %4d texture"%(s.key,sum(map(len,G.values())),T)); return s
# ================================================================= pictures of it
def dummy():
    d=Kit("dummy"); V=[];N=[];G={}
    for pt,p,z in(("head",(-4,24,-4),(8,8,8)),):
        for n,(U,Vv,W) in FD.items():
            U,Vv,W=map(np.array,(U,Vv,W)); h=np.array(z)/2; c=np.array(p)+h; b=len(V)+1
            for a,e in((-1,-1),(1,-1),(1,1),(-1,1)): V.append((c+U*a*h+Vv*e*h+W*h)/16); N.append(W)
            G.setdefault(pt,[]).append([b,b+1,b+2,b+3])
    d.V,d.N,d.U,d.G,d.img=np.array(V),np.array(N,float),np.full((len(V),2),.5),G,np.full((2,2,4),255,np.uint8); d.img[...,:3]=(168,130,104); return d
def pic(kits,yaw,pitch,W,HH,parts=None,bg=(98,104,110),pose={},ss=2,body=True):
    img=np.ones((HH*ss,W*ss,3),np.float32)*np.array(bg,np.float32); zb=np.full((HH*ss,W*ss),1e9,np.float32); y,p=math.radians(yaw),math.radians(pitch); f=np.array((math.sin(y)*math.cos(p),-math.sin(p),math.cos(y)*math.cos(p))); r=np.cross(f,(0,1,0)); r/=np.linalg.norm(r); u=np.cross(r,f); L=[]
    for k in ([dummy()] if body else [])+list(kits):
        for g,q in k.G.items():
            b=g.replace("Glow","")
            if parts and b not in parts: continue
            q=np.array(q)-1; v,n=k.V,k.N; ch=[b,"thigh"+b[-1]] if b.startswith("shin") else [b]
            for nm in ch:
                if nm in pose: R=Rm("x",pose[nm]); pv=np.array(JOINT[nm])/16; v=(v-pv)@R.T+pv; n=n@R.T
            if g.endswith("Glow"): n=np.tile((0,1.,0),(len(n),1))
            t=np.concatenate([q[:,[0,1,2]],q[:,[0,2,3]]]); L.append((k,v[t],n[t],k.U[t]))
    P=np.concatenate([q[1].reshape(-1,3) for q in L]); X,Y=P@r,P@u; s=min(W*ss*.94/(X.max()-X.min()),HH*ss*.94/(Y.max()-Y.min())); cx,cy=(X.max()+X.min())/2,(Y.max()+Y.min())/2
    for k,v,n,t in L:
        S=np.stack([(v@r-cx)*s+W*ss/2,HH*ss/2-(v@u-cy)*s,v@f],2); arr=[f32(S),f32(n),f32(t),np.zeros(len(t),np.uint8)]; tx=np.ascontiguousarray(k.img); rl.rast(len(S),*[ptr(a) for a in arr],W*ss,HH*ss,ptr(tx),k.img.shape[0],ptr(img),ptr(zb))
    return np.clip(img,0,255).reshape(HH,ss,W,ss,3).mean((1,3)).astype(np.uint8)
