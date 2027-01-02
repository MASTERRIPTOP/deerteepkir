# -*- coding: utf-8 -*-
"""Building kit for the armour. Units are model pixels, sixteen to the metre; feet at 0, front is -Z, +X is the right hand.
Pieces have rounded edges and smooth normals; every texel knows where it is on the body, so camouflage runs on from piece to piece and pieces shade each other."""
import json,math,os,zlib,ctypes
import numpy as np
from PIL import Image,ImageDraw,ImageFont
H=os.path.dirname(os.path.abspath(__file__)); A=os.path.join(H,"../src/main/resources/assets/monolith_f35b"); D=2          # two texels to a model pixel: the look of the game, sharp enough for pouches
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
# ================================================================= materials: one texel is half a model pixel, so everything is said with single texels
def ix(s): return np.floor(s.X*D+1e-6).astype(int),np.floor(s.Y*D+1e-6).astype(int)
def rim(s,a,t=1.16,l=1.07,b=.72,ri=.84):
    x,y=ix(s); w,h=x.max(),y.max()
    if h>1: a=np.where((y==0)[...,None],a*t,a); a=np.where((y==h)[...,None],a*b,a)
    if w>2: a=np.where((x==0)[...,None],a*l,a); a=np.where((x==w)[...,None],a*ri,a)
    return a
GEAR=dict(emr=("4a5038","3a3f30"),multi=("7a7355","6b664d"),mm14=("7a7458","5a563f"),fleck=("4a5038","33382a"),mtp=("756c4c","5c5639"),cce=("6e6046","4d4632"),xing=("5c5a3e","4b4a35"),autumn=("4a3d2c","3a3022"),gray=("45494d","33373a"),night=("28303a","1e242c"),black=("26282b","1b1d1f"),olive=("4e5034","3c3e28"),tan=("8a7550","6b5a3c"),snow=("a4a8a4","7c807c"),zone=("5a5f60","3c4143"))
POUCH="4a5038 7a7355 7a7458 756c4c 6e6046 5c5a3e 4e5034".split(); STRAP="3a3f30 6b664d 6b674f 3b4030 6b6447 5f5640 4b4a35 44462e 5a563f 33382a 5c5639 4d4632 3c3e28 33362a 5c5740 2c2e2a".split()
def cloth(s,c): return hx(c)*(1+.10*s.nz(1.6,.8,1.6,5)+.09*s.nz(3.2,3.2,3.2,8)+.045*s.r.normal(0,1,s.X.shape))[...,None]
def quilt(s,c): x,y=ix(s); return cloth(s,c)*np.where(x%3==2,.70,np.where(x%3==0,1.12,1.0))[...,None]
VAR=None                                                    # another camouflage than the own one, see variants()
CAMO=dict(zone=("a3a6a1","6b7071","34393c","cfd1cb"),olive=("5a5c3c","52543a","484a30","646644"),tan=("a08a62","8a7550","6e5c3e","b8a278"),snow=("c9ccc8","a9adab","6d7270","e2e4e0"),emr=("5c6040","3b4430","25291f","7a7250"),multi=("80775a","5f6446","4a3f2f","a3987a"),black=("26282b","1d1f22","17181a","2f3236"),autumn=("5e4e38","40352a","2a2820","75654a"),gray=("4b4f53","3a3e42","292c2f","5d6266"),night=("2b323a","20262d","171b20","38414b"),mm14=("857f62","67674b","46422f","a19a7e"),fleck=("565c3e","36432c","5c4232","20241a"),mtp=("7d7552","4f5c38","4b3b28","a99e76"),cce=("8a7a59","5c5d3d","56402e","a69673"),xing=("6c6b4a","4c4e36","3b3428","8d8762"))
SCALE=dict(zone=1.55,fleck=.62,mtp=1.15,cce=1.35,mm14=.85)
def camo(s,kind,tex=True):
    kind=VAR or kind; c=[hx(q) for q in CAMO[kind]]; q=.5; P=np.floor(s.P/q+1e-3)*q+q/2; sx,sy=(2.6,1.5) if kind not in("multi","mtp") else (3.0,1.2); z=SCALE.get(kind,1); sx,sy=sx*z,sy*z; n=s.nz(sx,sy,sx,21,P)+.8*s.nz(.9,.6,.9,22,P); m=s.nz(2.2,1.3,2.2,23,P)+.8*s.nz(.9,.6,.9,24,P); a=np.broadcast_to(c[0],s.P.shape).copy(); a=np.where((n>.10)[...,None],c[1],a); a=np.where((m>.50)[...,None],c[2],a); a=np.where((m<-.66)[...,None],c[3],a); return a*(1+.035*s.r.normal(0,1,n.shape))[...,None]
def fab(s,c): return camo(s,c[5:]) if isinstance(c,str) and c.startswith("camo:") else cloth(s,c)
def molle(s,c): x,y=ix(s); a=fab(s,c); on=(y>0)&(y<y.max())&(x>0)&(x<x.max()); a=np.where(on[...,None],a*np.where(y%3==1,1.18,np.where(y%3==2,.98,.62))[...,None],a); return np.where((on&(x%4==2)&(y%3!=0))[...,None],a*.80,a)
def pouch(s,c):
    x,y=ix(s); w,h=x.max(),y.max(); f=max(1,round((h+1)*.38)); a=rim(s,fab(s,c)); a=np.where((y==f)[...,None],a*.55,a); a=np.where((y<f)[...,None],a*1.10,a)
    if w>=2 and h>=3: a=np.where(((np.abs(x-w/2)<=.5)&(y==f))[...,None],hx("17181a"),a)
    return a
def strap(s,c): return rim(s,hx(c)*(1+.06*s.r.normal(0,1,s.X.shape))[...,None],1.15,1,.75,1)
def hard(s,c,worn=1.,bare="8a8c8a"):
    base=camo(s,c[5:]) if isinstance(c,str) and c.startswith("camo:") else np.broadcast_to(hx(c),s.P.shape); x,y=ix(s); w,h=x.max(),y.max(); a=base*(1.08-.18*s.Y/s.H+.05*s.nz(2,2,2,31)+.03*s.r.normal(0,1,s.X.shape))[...,None]; a=rim(s,a,1.28,1.12,.62,.78); e=(x==0)|(y==0)|(x==w)|(y==h); m=e&(s.r.random(x.shape)<.09*worn); return np.where(m[...,None],a*.5+hx(bare)*.45,a)
def metal(s,c): x,y=ix(s); a=hx(c)*(1+.05*s.r.normal(0,1,s.X.shape))[...,None]; return rim(s,a,1.35,1.15,.60,.75)
def poly(s,c): return rim(s,hx(c)*(1+.05*s.r.normal(0,1,s.X.shape))[...,None],1.30,1.12,.70,.80)
def rubber(s,c): return rim(s,hx(c)*(1+.07*s.nz(1.5,1.5,1.5,61)+.03*s.r.normal(0,1,s.X.shape))[...,None],1.12,1.05,.78,.88)
def leather(s,c): return rim(s,hx(c)*(1+.12*s.nz(1.3,.9,1.3,71)+.05*s.r.normal(0,1,s.X.shape))[...,None],1.16,1.06,.70,.82)
def grass(s,c): x,y=ix(s); c=[hx(q) for q in(("4a4f33","5d5a3a","39402b","6d6546") if c is None else c)]; n=s.nz(.55,3.0,.55,81); a=np.where((n>.20)[...,None],c[1],np.where((n<-.25)[...,None],c[2],c[0])); a=np.where((n>.62)[...,None],c[3],a); return a*(1+.07*s.r.normal(0,1,n.shape))[...,None]
def lens(s,c): x,y=ix(s); w,h=x.max(),y.max(); a=hx(c)*(1.30-.7*(s.X/s.W+s.Y/s.H)/2)[...,None]; d=(x+y)%7; a=np.where((d==1)[...,None],a*.45+np.array((205,214,220))*.5,a); return np.where((d==3)[...,None],a*.75+np.array((205,214,220))*.22,a) if w>2 else np.where(((x==0)&(y==0))[...,None],np.array((210,218,222.)),a)
def led(s,c): return np.broadcast_to(hx(c),s.P.shape)*1.
def vent(s,c): x,y=ix(s); a=poly(s,c); return np.where(((x%2==1)&(y>0)&(y<max(1,y.max())))[...,None],a*.35,a)
MATS={f.__name__:f for f in(cloth,quilt,fab,molle,pouch,strap,hard,metal,poly,rubber,leather,grass,lens,led,vent)}
# ================================================================= marks: f(s,a,g)
FONT={"0":"111 101 101 101 111","4":"101 101 111 001 001","5":"111 100 111 001 111","Р":"111 101 111 100 100","Э":"110 001 111 001 110","Б":"111 100 111 101 111","р":"000 110 101 110 100","Т":"111 010 010 010 010","В":"110 101 110 101 110","1":"010 110 010 010 111","2":"111 001 111 100 111","Д":"011 101 101 101 111","И":"101 101 111 111 101","П":"111 101 101 101 101","-":"000 000 111 000 000"}
def text(t,h=1.2,c="8f8c78",x=.5,y=.5,bg=None):             # short words in letters of five texels, long ones as a name tape
    ok=len(t)<=4 and all(q in FONT for q in t)
    def f(s,a,g):
        H_,W_=a.shape[:2]
        if ok:
            R=[""]*5
            for q in t:
                for i,z in enumerate(FONT[q].split()): R[i]+=z+"0"
            m=np.array([[int(v) for v in q[:-1]] for q in R],bool)
            if m.shape[0]<=H_-1 and m.shape[1]<=W_: y0,x0=int((H_-5)*y),(W_-m.shape[1])//2; q=np.zeros((H_,W_),bool); q[y0:y0+5,x0:x0+m.shape[1]]=m; a[q]=a[q]*.2+hx(c)*.8; return
        if W_>=8 and h>=.5: y0=min(H_-2,max(1,int((H_-2)*y))); a[y0:y0+2,2:W_-2]=hx(bg or "1c1e1d")*1.0; a[y0,3:W_-3:2]=hx(c)*.85
    f.once=True; return f
def area(x0,y0,x1,y1,c,lit=False,k=1.):
    def f(s,a,g):
        h,w=a.shape[:2]; X0,Y0=int(round(x0*w)),int(round(y0*h)); X1,Y1=max(X0+1,int(round(x1*w))),max(Y0+1,int(round(y1*h))); q=(slice(min(Y0,h-1),Y1),slice(min(X0,w-1),X1)); a[q]=a[q]*(1-k)+hx(c)*k
        if lit: g[q]=(*hx(c),255)
    return f
FLAGC=dict(w="e4e4dc",b="2f5fbe",r="c92c24",y="f0c52c",k="131416",g="f0c04a",e="2f8a3c",c="22a4c6",o="e27c22")
def grid_(P):
    def f(s,a,g):
        h,w=a.shape[:2]; H_,W_=len(P),len(P[0]); y0,x0=max(0,(h-H_)//2),max(0,(w-W_)//2)
        for j in range(min(H_,h-y0)):
            for i in range(min(W_,w-x0)):
                if P[j][i]!=".": a[y0+j,x0+i]=hx(FLAGC[P[j][i]])*(.97 if (i+j)%2 else 1.03)
    f.once=True; return f
# ten texels wide, six or seven high; the order is that of Look.FLAGS
BIG=dict(ru=["w"*10]*2+["b"*10]*2+["r"*10]*2,us="bwbwrrrrrr/wbwbwwwwww/bwbwrrrrrr/wwwwwwwwww/rrrrrrrrrr/wwwwwwwwww/rrrrrrrrrr".split("/"),ua=["b"*10]*3+["y"*10]*3,de=["k"*10]*2+["r"*10]*2+["y"*10]*2,gb="wbbwrrwbbw/bwbwrrwbwb/wwwwrrwwww/rrrrrrrrrr/wwwwrrwwww/bwbwrrwbwb/wbbwrrwbbw".split("/"),fr=["bbbwwwwrrr"]*6,cn="rryrryrrrr/ryyyrryrrr/rryrrryrrr/ryryryrrrr/rrrrrrrrrr/rrrrrrrrrr".split("/"),il="wwwwwwwwww/bbbbbbbbbb/wwwwbbwwww/wwwbwwbwww/wwwwbbwwww/bbbbbbbbbb/wwwwwwwwww".split("/"),
 by="wrrrrrrrrr/rwrrrrrrrr/wrrrrrrrrr/rwrrrrrrrr/wreeeeeeee/rweeeeeeee".split("/"),kz="cccccccccc/ccccyycccc/cccyyyyccc/cccyyyyccc/ccccyycccc/ccyyyyyycc/cccccccccc".split("/"),pl=["w"*10]*3+["r"*10]*3,it=["eeewwwwrrr"]*6,jp="wwwwwwwwww/wwwwrrwwww/wwwrrrrwww/wwwrrrrwww/wwwwrrwwww/wwwwwwwwww".split("/"),tr="rrrrrrrrrr/rrwwwrrrrr/rwwrrrwrrr/rwwrrwwwrr/rwwrrrwrrr/rrwwwrrrrr/rrrrrrrrrr".split("/"),**{"in":"oooooooooo/oooooooooo/wwwwbbwwww/wwwwbbwwww/eeeeeeeeee/eeeeeeeeee".split("/")},mono="kkkkkkkkkk/kkkkcckkkk/kkkkcckkkk/kkkcccckkk/kkkcccckkk/kkkcccckkk/kkcccccckk".split("/"),
 es=["r"*10,"y"*10,"yyrryyyyyy","yyrryyyyyy","y"*10,"r"*10],nl=["r"*10]*2+["w"*10]*2+["b"*10]*2,be=["kkkyyyyrrr"]*6,at=["r"*10]*2+["w"*10]*2+["r"*10]*2,ch="rrrrrrrrrr/rrrrwwrrrr/rrwwwwwwrr/rrwwwwwwrr/rrrrwwrrrr/rrrrrrrrrr".split("/"),se="bbbyybbbbb/bbbyybbbbb/yyyyyyyyyy/yyyyyyyyyy/bbbyybbbbb/bbbyybbbbb".split("/"),fi="wwwbbwwwww/wwwbbwwwww/bbbbbbbbbb/bbbbbbbbbb/wwwbbwwwww/wwwbbwwwww".split("/"),gr="bbwbbbbbbb/wwwwwwwwww/bbwbbbbbbb/bbwbbwwwww/bbbbbbbbbb/wwwwwwwwww/bbbbbbbbbb".split("/"),
 rs="rrrrrrrrrr/rrwrrrrrrr/bbrbbbbbbb/bbwbbbbbbb/wwwwwwwwww/wwwwwwwwww".split("/"),bg=["w"*10]*2+["e"*10]*2+["r"*10]*2,ro=["bbbyyyyrrr"]*6,am=["r"*10]*2+["b"*10]*2+["o"*10]*2,uz="cccccccccc/cwwccccccc/rrrrrrrrrr/wwwwwwwwww/rrrrrrrrrr/eeeeeeeeee/eeeeeeeeee".split("/"),br="eeeeeeeeee/eeeeyyeeee/eeyybbyyee/eyybbbbyye/eeyybbyyee/eeeeyyeeee/eeeeeeeeee".split("/"),kr="wkwwwwwwkw/kwwwwwwwwk/wwwwrrwwww/wwwrrrbwww/wwwwbbwwww/kwwwwwwwwk/wkwwwwwwkw".split("/"),ca="rrwwwwwwrr/rrwwrrwwrr/rrwrrrrwrr/rrwrrrrwrr/rrwwrrwwrr/rrwwwwwwrr".split("/"))
RANKS=["...../...../ggggg/...../...../.....","...../..g../.g.g./g...g/...../.....","..g../.g.g./g...g/..g../.g.g./g...g","..g../.ggg./gg.gg/g...g/...../ggggg","...../..g../ggggg/.ggg./.g.g./.....","..g../.ggg./..g../...../ggggg/.....","..g../ggggg/.ggg./.g.g./...../ggggg","..g../ggggg/.ggg./.g.g./ggggg/ggggg"]
def marks_sheet():
    """Flags, ranks and armbands, 128 by 128: Marks.java puts them on whatever is worn."""
    a=np.zeros((128,128,3)); r=np.random.default_rng(3); k=hx("17191b")
    def put(x,y,w,h,P):
        a[y:y+h,x:x+w]=k
        for j,q in enumerate(P):
            for i,c in enumerate(q):
                if c!=".": a[y+1+j,x+1+i]=hx(FLAGC[c])
    for i,P in enumerate(BIG.values()): put(i%8*12,i//8*9 if i<16 else 46+i//8*9,12,len(P)+2,P)
    for i,P in enumerate(RANKS): put(i*8,24,7,8,P.split("/"))
    for i,c in enumerate(("17191b","e4e4dc","c92c24","2f5fbe","f0c52c","2f8a3c","e27c22")): a[40:48,i*8:i*8+8]=hx(c); a[40,i*8:i*8+8]*=1.12; a[47,i*8:i*8+8]*=.7
    a*=1+.03*r.normal(0,1,a.shape[:2])[...,None]; Image.fromarray(np.clip(a,0,255).astype(np.uint8)).save(A+"/textures/entity/marks.png")
def flag(n,x=.5,y=.5):                                      # a patch of eight by five texels
    P=dict(ru="wwwwwwww/wwwwwwww/bbbbbbbb/rrrrrrrr/rrrrrrrr",us="bbbrrrrr/bbbwwwww/bbbrrrrr/wwwwwwww/rrrrrrrr",ua="bbbbbbbb/bbbbbbbb/bbbbbbbb/yyyyyyyy/yyyyyyyy",de="kkkkkkkk/kkkkkkkk/rrrrrrrr/yyyyyyyy/yyyyyyyy",gb="bwbrrbwb/wbwrrwbw/rrrrrrrr/wbwrrwbw/bwbrrbwb",fr="bbbwwrrr/bbbwwrrr/bbbwwrrr/bbbwwrrr/bbbwwrrr",cn="ryrrrrrr/yyyryrrr/ryrrrrrr/rrrryrrr/rrrrrrrr",il="wwwwwwww/bbbbbbbb/wwwbbwww/bbbbbbbb/wwwwwwww")[n].split("/"); C=FLAGC
    def f(s,a,g):
        h,w=a.shape[:2]; y0,x0=max(0,int((h-5)*y)),max(0,int((w-8)*x))
        for j in range(min(5,h-y0)):
            for i in range(min(8,w-x0)): a[y0+j,x0+i]=hx(C[P[j][i]])*(.96 if (i+j)%2 else 1.04)
    f.once=True; return f
def seam(ys=(),xs=(),k=.62,w=0):
    def f(s,a,g):
        h,w_=a.shape[:2]
        if len(ys)>5: a[1::2]*=.60; return
        for y in ys:
            if h>3: a[min(h-2,int(y*h))]*=k
        for x in xs:
            if w_>3: a[:,min(w_-2,int(x*w_))]*=k
    return f
def bolts(r=0,i=0):
    def f(s,a,g):
        h,w=a.shape[:2]
        if h>5 and w>5:
            for y in(1,h-2):
                for x in(1,w-2): a[y,x]=a[y,x]*1.55+18
    return f
def slots(n=4,y0=.3,y1=.7,w=0):
    def f(s,a,g): h,w_=a.shape[:2]; a[int(y0*h):max(int(y0*h)+1,int(y1*h)),1:w_-1:2]*=.28
    return f
def holes(rows=2,n=5,r=0,y0=.35,y1=.7):
    def f(s,a,g):
        h,w=a.shape[:2]
        for j in range(rows): a[min(h-1,int(h*(y0+(y1-y0)*(j/max(1,rows-1))))),1+(j%2 if w>6 else 0):w-1:2]*=.25
    return f
def cut(x0,y0,x1,y1):
    def f(s,a,g): h,w=a.shape[:2]; a[int(round(y0*h)):int(round(y1*h)),int(round(x0*w)):int(round(x1*w))]=-1
    return f
def ragged(deep=.8,seed=1):
    def f(s,a,g): h,w=a.shape[:2]; r=np.random.default_rng(seed); [a.__setitem__((slice(h-int(n),h),x),-1) for x,n in enumerate(r.integers(0,int(deep*D)+1,w)) if n]
    return f
# ================================================================= the kit
FD={"front":((-1,0,0),(0,-1,0),(0,0,-1)),"back":((1,0,0),(0,-1,0),(0,0,1)),"right":((0,0,-1),(0,-1,0),(1,0,0)),"left":((0,0,1),(0,-1,0),(-1,0,0)),"top":((-1,0,0),(0,0,-1),(0,1,0)),"bottom":((-1,0,0),(0,0,1),(0,-1,0))}
class Kit:
    def __init__(s,key): s.key,s.sf,s.so,s.cnt=key,[],[],{}
    def solid(s,part,c,R,h,r,mir):
        q=np.concatenate([c,R.reshape(-1),h,[r]]); s.so.append(q)
        if mir: M=np.diag((-1.,1,1)); s.so.append(np.concatenate([M@c,(M@R).reshape(-1),h,[r]]))
    def add(s,part,P,N,xs,ys,mat,col,on=(),mir=False):
        on=tuple(on); plain=tuple(q for q in on if not getattr(q,"once",False)); a=(part,P,N,np.array(xs,float),np.array(ys,float),mat,col)
        if mir and len(plain)<len(on): s.sf.append(a+(on,(1,))); s.sf.append(a+(plain,(-1,)))      # words are not mirrored onto the other side
        else: s.sf.append(a+(on,(1,-1) if mir else (1,)))
    def box(s,part,p,z,mat,col,r=0,infl=0.,rot=(),piv=None,taper=(1,1),shift=(0,0),on={},skip=(),face={},solid=True,two=False,puff=0.):
        """p: least corner, z: size. Everything stands square on a grid of half pixels; only grass hangs at an angle."""
        p,z=np.array(p,float)-infl,np.array(z,float)+2*infl; c=p+z/2; loose=mat=="grass" and rot
        if np.sort(z)[1]<.45 and mat not in("led",): return
        if not loose: rot=()
        if not solid and mat in("leather","strap") and z.min()<.9: return
        q=lambda v:np.round(v*2)/2; z=np.maximum(q(z),.5); p=q(c-z/2); n=s.cnt.get(part,0); s.cnt[part]=n+1; e=.004*n+(.17 if s.key in("ru","us","ua","de","gb","fr","cn","il") else .03 if s.key[:2]=="l_" else .3 if s.key[:2]=="b_" else 0); p=p-e; z=z+2*e; h=z/2; c=p+h; pv=c; R=np.eye(3)
        for a,d in rot: R=Rm(a,d)@R
        if solid: s.solid(part,c,R,h,.05,two)
        for f,(U,V,W) in FD.items():
            if f in skip: continue
            U,V,W=map(np.array,(U,V,W)); hu,hv=abs(U)@h,abs(V)@h; P=np.array([[U*a*hu+V*b*hv+W*(abs(W)@h) for a in(-1,1)] for b in(-1,1)])@R.T+c; m,k=face.get(f,(mat,col)); o=on.get(f,()); o=o if isinstance(o,(list,tuple)) else (o,); s.add(part,P,np.broadcast_to(R@W,P.shape),[0,2*hu],[0,2*hv],m,k,tuple(t for t in o if t),two)
    def pair(s,part,p,z,mat,col,**k): s.box(part+"R" if part in("arm","thigh","shin") else part,p,z,mat,col,two=True,**k)
    def dome(s,part,c,rad,low,mat,col,e=0,on=(),n=0,solid=True):
        """A helmet of boxes: the crown down to the brow, sides and neck lower, a smaller lid on top."""
        q=lambda v:round(v*2)/2; rx,rz=q(rad[0]),q(rad[2]); top=q(c[1]+rad[1])-.5; fr,sd,bk=q(low(0)),q(low(math.pi/2)),q(low(math.pi)); on={"front":on} if on else {}
        s.box(part,(-rx,fr,-rz),(2*rx,top-fr,2*rz),mat,col,on=on); y=min(sd,fr-.5); s.pair(part,(rx-1,y,-rz+1.5),(1,fr-y+.5,2*rz-1.5),mat,col); y=min(bk,fr-.5); s.box(part,(-rx,y,rz-1),(2*rx,fr-y+.5,1),mat,col); s.box(part,(-rx+1,top,-rz+1),(2*rx-2,.5,2*rz-2),mat,col)
    def grid(s,part,P,mat,col,on=(),wrap=False,cen=None,two=False):
        P=np.array(P,float); du=np.roll(P,-1,1)-np.roll(P,1,1) if wrap else np.gradient(P,axis=1)
        if wrap: du[:,0]=du[:,-1]=P[:,1]-P[:,-2]
        dv=np.gradient(P,axis=0); N=np.cross(du,dv); L=np.linalg.norm(N,axis=-1,keepdims=True); N=np.where(L>1e-7,N/np.maximum(L,1e-9),(0,1.,0)); cen=P.reshape(-1,3).mean(0) if cen is None else np.array(cen,float); 
        if ((P-cen)*N).sum()<0: N=-N; 
        N=np.where(L>1e-7,N,(0,1.,0)); xs=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(P,axis=1),axis=-1).max(0))]); ys=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(P,axis=0),axis=-1).max(1))]); s.add(part,P,N,xs,ys,mat,col,on if isinstance(on,(list,tuple)) else (on,),two)
    def tube(s,part,pts,r,mat,col,n=8,cap=True,two=False,on=(),lens_=None,solid=True):
        """Round things become square ones: one box from end to end of every straight stretch."""
        pts=np.array(pts,float); r=np.full(len(pts),r) if np.isscalar(r) else np.array(r,float)
        if r.max()<.30 and not cap: return
        if r.max()<.24 or part!="torso" and len(pts)>4 and r.max()<.3: return
        if len(pts)>3 and mat=="rubber" and not cap: r=np.maximum(r,.5)
        a=0
        while a<len(pts)-1:                                 # stretches of one thickness and direction in one piece
            b=a+1
            while b<len(pts)-1 and abs(r[b]-r[a])<.30 and np.linalg.norm(np.cross(pts[b]-pts[a],pts[b+1]-pts[b]))<.35*np.linalg.norm(pts[b]-pts[a])*np.linalg.norm(pts[b+1]-pts[b]): b+=1
            A_,B_=pts[a],pts[b]; w=max(.25,r[a:b+1].max() if b-a<3 else np.median(r[a:b+1])); d=np.abs(B_-A_); k=int(d.argmax()); 
            if d[k]<.3 and b<len(pts)-1: a=b; continue
            h=np.full(3,w); lo=np.minimum(A_,B_)-h; hi=np.maximum(A_,B_)+h; lo[k],hi[k]=min(A_[k],B_[k])-(.0 if cap else w*.5),max(A_[k],B_[k])+(.0 if cap else w*.5); m=(A_+B_)/2
            for q in range(3):
                if q!=k and d[q]<1.2: lo[q],hi[q]=m[q]-w,m[q]+w
            f={}
            if lens_ and b==len(pts)-1: f[("right" if B_[0]>A_[0] else "left") if k==0 else ("top" if B_[1]>A_[1] else "bottom") if k==1 else ("back" if B_[2]>A_[2] else "front")]=("lens",lens_)
            s.box(part,lo,hi-lo,mat,col,face=f,two=two,on={q:on for q in("front","back","right","left")} if on else {},solid=solid); a=b
    # --------------------------------------------------------------- painting and writing
    def write(s):
        SO=f32(np.array(s.so)); ims=[]
        for q,(part,P,N,xs,ys,mat,col,on,mir) in enumerate(s.sf):
            W,Hh=xs[-1],ys[-1]; w,h=max(1,round(W*D)),max(1,round(Hh*D)); X,Y=np.meshgrid((np.arange(w)+.5)/w*W,(np.arange(h)+.5)/h*Hh); j=np.clip(np.searchsorted(xs,X[0],"right")-1,0,len(xs)-2); i=np.clip(np.searchsorted(ys,Y[:,0],"right")-1,0,len(ys)-2)
            fu=((X[0]-xs[j])/(xs[j+1]-xs[j]+1e-9))[None,:,None]; fv=((Y[:,0]-ys[i])/(ys[i+1]-ys[i]+1e-9))[:,None,None]; S=lambda M:M[i][:,j]*(1-fu)*(1-fv)+M[i][:,j+1]*fu*(1-fv)+M[i+1][:,j]*(1-fu)*fv+M[i+1][:,j+1]*fu*fv
            f=Sf(); f.P,f.N,f.X,f.Y,f.W,f.H=S(P),S(N),X,Y,W,Hh; f.E=np.minimum(np.minimum(X,W-X),np.minimum(Y,Hh-Y)); f.r=np.random.default_rng(zlib.crc32(("%s%d"%(s.key,q)).encode()))
            kw={}; m=mat
            if isinstance(m,tuple): m,kw=m
            if VAR and m=="grass": col=CAMO[VAR]
            elif VAR and isinstance(col,str): col=GEAR[VAR][0] if col in POUCH else GEAR[VAR][1] if col in STRAP else col
            a=np.array(MATS[m](f,col,**kw),float); g=np.zeros((h,w,4))
            for o in on: o(f,a,g)
            if m=="led": g[...,:3]=a; g[...,3]=255
            sh=np.empty(h*w,np.float32); NN=f.N/(np.linalg.norm(f.N,axis=-1,keepdims=True)+1e-9); al.ao(h*w,ptr(f32(f.P)),ptr(f32(NN)),len(SO),ptr(SO),ptr(sh)); hole=a[...,0]<0
            k=np.round(np.clip(1.04-.62*sh.reshape(h,w),.36,1.04)*9)/9; a=a*1.30*k[...,None]; a=255*(np.clip(a,0,255)/255)**.86; im=np.dstack([np.clip(a,0,255),np.where(hole,0,255)]).astype(np.uint8); ims.append((im,g.astype(np.uint8) if g[...,3].any() else None))
        flat=[(q,0) for q in range(len(ims))]+[(q,1) for q in range(len(ims)) if ims[q][1] is not None]; flat.sort(key=lambda t:-ims[t[0]][0].shape[0]); TW=TH=128; pos={}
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
                    for j in range(c): V.append((P[i,j,0]*m/16,P[i,j,1]/16,P[i,j,2]/16)); NN.append((N[i,j,0]*m,N[i,j,1],N[i,j,2])); U.append(((x+.01+xs[j]/xs[-1]*(w-.02))/T,1-(y+.01+ys[i]/ys[-1]*(h-.02))/T))
                for i in range(r-1):
                    for j in range(c-1):
                        k=[b+i*c+j,b+i*c+j+1,b+(i+1)*c+j+1,b+(i+1)*c+j]
                        C=[np.array(V[z-1]) for z in k]
                        if np.linalg.norm(np.cross(C[2]-C[0],C[3]-C[1]))<1e-9: continue
                        G.setdefault(pt+("Glow" if l else ""),[]).append(k)
        alp=img[...,3]; o=Image.fromarray(img[...,:3]).quantize(72,method=Image.Quantize.MEDIANCUT,kmeans=3,dither=Image.Dither.NONE); i=np.array(o); i[alp==0]=255; pal=o.getpalette()[:765]; pal+=[0]*(768-len(pal)); o=Image.fromarray(i,"P"); o.putpalette(pal); o.save(A+"/textures/entity/suit_%s%s.png"%(s.key,"-"+VAR if VAR else ""),transparency=255)
        with open(A+"/meshes/suit_%s.obj"%s.key,"w") as f:
            f.write("".join("v %.4f %.4f %.4f\n"%v for v in V)+"".join("vt %.5f %.5f\n"%t for t in U)+"".join("vn %.2f %.2f %.2f\n"%tuple(n) for n in NN))
            for p,L in G.items(): f.write("g %s\n"%p+"".join("f "+" ".join("%d/%d/%d"%(k,k,k) for k in q)+"\n" for q in L))
        json.dump({"parts":{p:{"pivot":[v/16 for v in JOINT[p.replace("Glow","")]],"axis":[1,0,0]} for p in G}},open(A+"/meshes/suit_%s_parts.json"%s.key,"w"))
        s.V,s.U,s.N,s.G,s.img=np.array(V),np.array(U),np.array(NN),G,np.dstack([np.array(o.convert("RGB")),alp]); print("%-14s %5d quads  %4d texture"%(s.key,sum(map(len,G.values())),T)); return s
def variants(k):
    """The same piece in every camouflage: the sheet is laid out by size alone, so one mesh serves them all."""
    global VAR
    if not any(isinstance(q[6],str) and q[6].startswith("camo:") for q in k.sf): return
    for VAR in GEAR: k.write()
    VAR=None; k.write()
# ================================================================= pictures of it
def dummy(full=False):
    d=Kit("dummy"); V=[];N=[];G={}
    for pt,p,z in(("head",(-4,24,-4),(8,8,8)),)+((("torso",(-4,12,-2),(8,12,4)),("armR",(4,12,-2),(4,12,4)),("armL",(-8,12,-2),(4,12,4)),("thighR",(0,6,-2),(3.9,6,4)),("thighL",(-3.9,6,-2),(3.9,6,4)),("shinR",(0,0,-2),(3.9,6,4)),("shinL",(-3.9,0,-2),(3.9,6,4))) if full else ()):
        for n,(U,Vv,W) in FD.items():
            U,Vv,W=map(np.array,(U,Vv,W)); h=np.array(z)/2; c=np.array(p)+h; b=len(V)+1
            for a,e in((-1,-1),(1,-1),(1,1),(-1,1)): V.append((c+U*a*h+Vv*e*h+W*h)/16); N.append(W)
            G.setdefault(pt,[]).append([b,b+1,b+2,b+3])
    d.V,d.N,d.U,d.G,d.img=np.array(V),np.array(N,float),np.full((len(V),2),.5),G,np.full((2,2,4),255,np.uint8); d.img[...,:3]=(168,130,104); return d
def pic(kits,yaw,pitch,W,HH,parts=None,bg=(98,104,110),pose={},ss=2,body=True):
    img=np.ones((HH*ss,W*ss,3),np.float32)*np.array(bg,np.float32); zb=np.full((HH*ss,W*ss),1e9,np.float32); y,p=math.radians(yaw),math.radians(pitch); f=np.array((math.sin(y)*math.cos(p),-math.sin(p),math.cos(y)*math.cos(p))); r=np.cross(f,(0,1,0)); r/=np.linalg.norm(r); u=np.cross(r,f); L=[]
    for k in ([dummy(any(q.key[-2:] in("ru","us","ua","de","gb","fr","cn","il") for q in kits))] if body else [])+list(kits):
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
