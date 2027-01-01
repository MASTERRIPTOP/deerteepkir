# -*- coding: utf-8 -*-
"""gen_boot.py <id>...: gives a machine a boot that opens. Until now most back doors were a picture on a closed wall, and the saloons had no lid at all.
A lid is cut out of the finished skin along straight planes (nothing of the paint is lost: what is cut keeps its place in the picture), a wall behind a door gets a hole, and behind both
stands a bay with a floor, walls and a lip. Works on the meshes as pixel.py leaves them; ORIG=<folder> holds them as they were before, so that it can be run again."""
import os,sys,json,math,collections
import numpy as np
H=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,H); A=H+"/../src/main/resources/assets/monolith_f35b/"; ORIG=os.environ.get("ORIG","/home/claude/work/boot/meshes")
import shrink
V3=lambda *a:np.array(a,float)
class Obj:
    """A mesh as lists of faces: every face four corners of eight numbers (place, picture, normal), and whether nothing can be seen from behind it."""
    def __init__(s,f):
        V,T,N=[],[],[]; s.G=collections.OrderedDict(); g=None; shut=0
        for l in open(f):
            q=l.split()
            if not q: continue
            if q[0]=="v": V.append([float(x) for x in q[1:]])
            elif q[0]=="vt": T.append([float(x) for x in q[1:]])
            elif q[0]=="vn": N.append([float(x) for x in q[1:]])
            elif q[0]=="g": g=q[1]; s.G.setdefault(g,[])
            elif q[0]=="s": shut=int(q[1])
            elif q[0]=="f": s.G[g].append((np.array([V[a]+T[b]+N[c] for a,b,c in([int(i)-1 for i in k.split("/")] for k in q[1:])],float),shut))
    def save(s,f):
        ix=[{},{},{}]; out=[[],[],[]]; F=[]
        def at(k,t):
            if t not in ix[k]: ix[k][t]=len(ix[k])+1; out[k].append(t)
            return ix[k][t]
        for g,q in s.G.items():
            if not q: continue
            F.append("g "+g); was=None
            for p,shut in sorted(q,key=lambda e:-e[1]):
                if shut!=was: F.append("s %d"%shut); was=shut
                F.append("f "+" ".join("%d/%d/%d"%(at(0,"%.5f %.5f %.5f"%tuple(c[:3])),at(1,"%.6f %.6f"%tuple(c[3:5])),at(2,"%.4f %.4f %.4f"%tuple(c[5:8]))) for c in p))
        open(f,"w").write("\n".join(["v "+t for t in out[0]]+["vt "+t for t in out[1]]+["vn "+t for t in out[2]]+F)+"\n")
def split(P,n,d):
    """A polygon by the plane n.p = d: what lies on the side of more, and what on the other."""
    s=P[:,:3]@n-d
    if (s>=-1e-6).all(): return P,None
    if (s<=1e-6).all(): return None,P
    I,O=[],[]
    for i in range(len(P)):
        a,b,x,y=P[i],P[(i+1)%len(P)],s[i],s[(i+1)%len(P)]
        if x>=0: I.append(a)
        if x<=0: O.append(a)
        if x*y<0: c=a+(b-a)*(x/(x-y)); I.append(c); O.append(c)
    return np.array(I),np.array(O)
def area(P): c=P[:,:3]; return .5*np.linalg.norm(sum(np.cross(c[i]-c[0],c[i+1]-c[0]) for i in range(1,len(c)-1)))
def cut(P,planes):
    """-> what lies within all the planes, and the pieces outside."""
    o=[]
    for n,d in planes:
        P,q=split(P,n,d)
        if q is not None and len(q)>2 and area(q)>1e-7: o.append(q)
        if P is None: return None,o
    return (P if len(P)>2 and area(P)>1e-7 else None),o
def quads(P):
    """A flat polygon as faces with four corners."""
    n=len(P)
    if n==3: return [P[[0,1,2,2]]]
    o=[]; i=1
    while i+2<n: o.append(P[[0,i,i+1,i+2]]); i+=2
    if i+1<n: o.append(P[[0,i,i+1,i+1]])
    return o
def box(x0,x1,y0,y1,z0,z1): return [(V3(1,0,0),x0),(V3(-1,0,0),-x1),(V3(0,1,0),y0),(V3(0,-1,0),-y1),(V3(0,0,1),z0),(V3(0,0,-1),-z1)]
def wedge(poly,ax,lo=None,hi=None):
    """A convex outline seen along an axis (y: from above as x z; z: from behind as x y), counter-clockwise or not, between two heights."""
    i,j,k={"y":(0,2,1),"z":(0,1,2),"x":(2,1,0)}[ax]; c=np.mean(poly,0); o=[]
    for a,b in zip(poly,list(poly[1:])+[poly[0]]):
        n=np.array((-(b[1]-a[1]),b[0]-a[0]),float); n/=np.linalg.norm(n); n=n if n@(c-np.array(a))>0 else -n; q=np.zeros(3); q[i],q[j]=n; o.append((q,float(n@np.array(a))))
    e=np.zeros(3); e[k]=1.
    if lo is not None: o.append((e,lo))
    if hi is not None: o.append((-e,-hi))
    return o
class Boot:
    def __init__(s,k):
        s.k=k; s.o=Obj(ORIG+"/%s.obj"%k); s.j=json.load(open(ORIG+"/%s_parts.json"%k)); s.P=s.j.get("parts",s.j); im=np.array(shrink.load(A+"textures/entity/%s_mesh.skin"%k)); s.tex=im; s.px=im.shape[0]
    def take(s,prisms,to=None,groups=("body",),keep=None):
        """Cuts out of the skin what lies in one of the prisms; it becomes a part of its own, or goes. keep(face): stays whatever happens."""
        got=[]
        for g in groups:
            left=[]
            for f,shut in s.o.G.get(g,[]):
                if keep and keep(f): left.append((f,shut)); continue
                rest=[f if np.abs(f[2]-f[3]).max()>1e-9 else f[:3]]; mine=[]
                for pr in prisms:
                    nxt=[]
                    for P in rest: i,o=cut(P,pr); mine+=[i] if i is not None else []; nxt+=o
                    rest=nxt
                if not mine: left.append((f,shut)); continue
                for P in rest: left+=[(q,0) for q in quads(P)]
                got+=[(q,0) for P in mine for q in quads(P)]
            s.o.G[g]=left
        if to: s.o.G.setdefault(to,[]); s.o.G[to]+=got; 
        return got
    def near(s,pts,gap):
        """Faces of the skin round an opening can now be seen from behind."""
        lo,hi=pts
        for g in ("body",): s.o.G[g]=[(f,0 if shut and (f[:,:3].max(0)>lo-gap).all() and (f[:,:3].min(0)<hi+gap).all() else shut) for f,shut in s.o.G[g]]
    # ---- things that are new
    def patch(s,name,test,dens=None):
        """A piece of the picture to take cloth, paint or rubber from: the largest face of a group that passes the test. -> corner and size in the picture, pixels to a metre."""
        best=None
        for g in name if isinstance(name,(list,tuple)) else [name]:
            for f,_ in s.o.G.get(g,[]):
                n=f[:,5:8].mean(0)
                if not test(f[:,:3],n): continue
                t=f[:,3:5]; a=np.ptp(t[:,0])*np.ptp(t[:,1])
                if best is None or a>best[0]: best=(a,f)
        assert best,(s.k,name); f=best[1]; t=f[:,3:5]; e=np.linalg.norm(f[1,:3]-f[0,:3]); d=np.linalg.norm(t[1]-t[0])/max(e,1e-6)
        return dict(o=t.min(0),s=np.ptp(t,0),d=d)
    def flat(s,rgb,tol=40):
        """One pixel of about this colour, for whatever is a line rather than a face."""
        a=s.tex[:,:,:3].astype(int); q=np.abs(a-np.array(rgb)).sum(2)+(s.tex[:,:,3]<250)*999; i=np.unravel_index(q.argmin(),q.shape); return dict(o=np.array(((i[1]+.3)/s.px,1-(i[0]+.7)/s.px)),s=np.array((.4/s.px,.4/s.px)),d=1e-3)
    def quad(s,part,pts,mat,n=None,seed=0):
        """Four corners, the picture cut from the patch in its own scale; faces larger than the patch are laid out of several."""
        p=[V3(*q) for q in pts]; u=np.linalg.norm(p[1]-p[0]); v=np.linalg.norm(p[3]-p[0]); N=np.cross(p[1]-p[0],p[3]-p[0]); N/=np.linalg.norm(N)+1e-12
        if n is not None and N@np.array(n)<0: N=-N
        d=mat["d"]; nu,nv=max(1,math.ceil(u*d/mat["s"][0]-1e-6)),max(1,math.ceil(v*d/mat["s"][1]-1e-6)); L=s.o.G.setdefault(part,[])
        at=lambda a,b:p[0]*(1-a)*(1-b)+p[1]*a*(1-b)+p[2]*a*b+p[3]*(1-a)*b
        for i in range(nu):
            for j in range(nv):
                w=min(u/nu*d,mat["s"][0]),min(v/nv*d,mat["s"][1]); r=np.random.RandomState(seed*97+i*7+j); q=1./s.px; o=mat["o"]+np.floor((mat["s"]-np.array(w))*r.rand(2)/q)*q if d>.01 else mat["o"]
                c=[(i/nu,j/nv,0,0),((i+1)/nu,j/nv,1,0),((i+1)/nu,(j+1)/nv,1,1),(i/nu,(j+1)/nv,0,1)]
                L.append((np.array([list(at(a,b))+[o[0]+x*w[0],o[1]+y*w[1]]+list(N) for a,b,x,y in c]),0))
    def slab(s,part,c,h,mat,seed=0,faces="xXyYzZ"):
        x,y,z=c; a,b,d=h
        for f,q,n in(("x",((x-a,y-b,z-d),(x-a,y-b,z+d),(x-a,y+b,z+d),(x-a,y+b,z-d)),(-1,0,0)),("X",((x+a,y-b,z-d),(x+a,y-b,z+d),(x+a,y+b,z+d),(x+a,y+b,z-d)),(1,0,0)),("y",((x-a,y-b,z-d),(x+a,y-b,z-d),(x+a,y-b,z+d),(x-a,y-b,z+d)),(0,-1,0)),
                     ("Y",((x-a,y+b,z-d),(x+a,y+b,z-d),(x+a,y+b,z+d),(x-a,y+b,z+d)),(0,1,0)),("z",((x-a,y-b,z-d),(x+a,y-b,z-d),(x+a,y+b,z-d),(x-a,y+b,z-d)),(0,0,-1)),("Z",((x-a,y-b,z+d),(x+a,y-b,z+d),(x+a,y+b,z+d),(x-a,y+b,z+d)),(0,0,1))):
            if f in faces: s.quad(part,q,mat,n,seed+ord(f))
    def bay(s,x0,x1,y0,y1,z0,z1,floor,wall,open_="Z",part="body",seed=1):
        """A room without the side that is open: x X the sides, y Y floor and roof, z Z the ends."""
        F_=dict(x=(((x0,y0,z0),(x0,y0,z1),(x0,y1,z1),(x0,y1,z0)),(1,0,0)),X=(((x1,y0,z0),(x1,y0,z1),(x1,y1,z1),(x1,y1,z0)),(-1,0,0)),y=(((x0,y0,z0),(x1,y0,z0),(x1,y0,z1),(x0,y0,z1)),(0,1,0)),
                Y=(((x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1)),(0,-1,0)),z=(((x0,y0,z0),(x1,y0,z0),(x1,y1,z0),(x0,y1,z0)),(0,0,1)),Z=(((x0,y0,z1),(x1,y0,z1),(x1,y1,z1),(x0,y1,z1)),(0,0,-1)))
        for f,(q,n) in F_.items():
            if f not in open_: s.quad(part,q,floor if f=="y" else wall,n,seed+ord(f))
    def solid(s,groups=("body",)):
        """The skin as it was, for asking how high it stands somewhere."""
        q=[f for g in groups for f,_ in s.o.G.get(g,[])]; P=np.array([f[:,:3] for f in q]); s.T=np.concatenate([P[:,[0,1,2]],P[:,[0,2,3]]]); return s
    def ray(s,o,d,far=1e9):
        a=s.T[:,0];e1=s.T[:,1]-a;e2=s.T[:,2]-a; d=np.array(d,float); h=np.cross(np.broadcast_to(d,e2.shape),e2); D_=(e1*h).sum(1); ok=np.abs(D_)>1e-12; f=np.where(ok,1/np.where(ok,D_,1),0); q=np.array(o,float)-a; u=f*(q*h).sum(1); c=np.cross(q,e1); v=f*(c@d); t=f*(e2*c).sum(1)
        w=ok&(u>=-1e-6)&(v>=-1e-6)&(u+v<=1+1e-6)&(t>1e-6); t=np.where(w,t,far); return float(t.min())
    def top(s,x,z): return 5-s.ray((x,5,z),(0,-1,0))
    def back(s,x,y,z=9.): return z-s.ray((x,y,z),(0,0,-1))
    def front(s,x,y,z=-9.): return z+s.ray((x,y,z),(0,0,1))
    def sheet(s,part,ax,U,W,off,mat,sg=1,seed=0):
        """The inner side of a lid: laid under the skin at some distance, seen along an axis (y: U is x and W is z; z: U is x and W is y, sg -1 from the front)."""
        g=[[V3(u,s.top(u,w)-off,w) if ax=="y" else V3(u,w,(s.back(u,w)-off) if sg>0 else (s.front(u,w)+off)) for u in U] for w in W]
        for j in range(len(W)-1):
            for i in range(len(U)-1): s.quad(part,(g[j][i],g[j][i+1],g[j+1][i+1],g[j+1][i]),mat,(0,-1,0) if ax=="y" else (0,0,-sg),seed+i*13+j)
        return g
    def clear(s,x0,x1,y0,y1,z0,z1,groups=("body","inside")):
        """Whatever stood where the bay comes."""
        s.take([box(x0,x1,y0,y1,z0,z1)],None,groups)
    def lip(s,part,ring,inward,mat):
        """A strip along an opening, so that the skin has a thickness."""
        for i in range(len(ring)):
            a,b=V3(*ring[i]),V3(*ring[(i+1)%len(ring)]); w=V3(*inward); s.quad(part,(a,b,b+w,a+w),mat,None,i)
    def hinge(s,part,p,ax,open_):
        """Where it turns, about what, and how far when it is wide open."""
        for n in (part,part+"@glass"):
            if n in s.o.G or n==part: s.P[n]=dict(pivot=[float(q) for q in p],axis=[float(q) for q in ax],open=float(open_))
    def gate(s,part="tailgate"): t=np.concatenate([f for f,_ in s.o.G[part]]); return t[:,:3].min(0),t[:,:3].max(0)
    def side(s,left=True,x=None,z=None,open_=1.85,part="tailgate"):
        """A door that swings on a post, not one that falls into the mud."""
        lo,hi=s.gate(part); s.hinge(part,((lo[0] if left else hi[0]) if x is None else x,(lo[1]+hi[1])/2,lo[2] if z is None else z),(0,1,0),-open_ if left else open_)
    def twins(s,x=0.,open_=1.95):
        """One picture of two leaves becomes two leaves."""
        for g in ("tailgate","tailgate@glass"):
            if g not in s.o.G: continue
            t="@glass" if "@" in g else ""; s.take([box(-9,x,-9,9,-99,99)],"gate_l"+t,(g,)); s.o.G["gate_r"+t]=s.o.G.pop(g); s.o.G.pop(g+"~",None)
        s.P.pop("tailgate",None); s.P.pop("tailgate@glass",None); s.side(True,open_=open_,part="gate_l"); s.side(False,open_=open_,part="gate_r")
    def inner(s,mat,z0,z1,y0=0.,y1=9.,xmin=.5,t=.014,groups=("body",),roof=False):
        """The sides seen from within: without the letters painted on them. The same faces a finger's breadth farther in, windows and all."""
        new=[]
        for g in groups:
            for i,(f,_) in enumerate(s.o.G.get(g,[])):
                c=f[:,:3].mean(0); n=f[:,5:8].mean(0); side=abs(n[0])>.38 and c[0]*n[0]>0 and abs(c[0])>xmin; up=roof and n[1]>.75 and c[1]>y1-.45
                if not (side or up) or not(z0<c[2]<z1 and y0<c[1]<y1): continue
                q=f[::-1].copy(); q[:,:3]-=n/np.linalg.norm(n)*t; q[:,5:8]=-n; uv=np.stack([q[:,2],q[:,1] if side else q[:,0]],1)*mat["d"]; w=np.ptp(uv,0); k=np.minimum(1.,mat["s"]*.98/np.maximum(w,1e-9)); r_=np.random.RandomState(i); o=mat["o"]+(mat["s"]-w*k)*r_.rand(2); q[:,3:5]=o+(uv-uv.min(0))*k; new.append((q,0))
        s.o.G["body"]+=new
    def hole(s,x0,x1,y0,y1,deep=.30,out=.05,groups=("body","inside"),poly=None,to=None):
        """The wall behind a door goes; where the door was only drawn on it, it goes with the door (to)."""
        s.solid(); z=s.back((x0+x1)/2+.01,y0+.12); s.take([wedge(poly or [(x0,y0),(x1,y0),(x1,y1),(x0,y1)],"z",z-deep,z+out)],to,groups); s.near((V3(x0-.2,y0-.2,z-3),V3(x1+.2,y1+.2,z+.1)),.0); return z
    def done(s):
        s.o.save(A+"meshes/%s.obj"%s.k); json.dump(s.j,open(A+"meshes/%s_parts.json"%s.k,"w"),separators=(",",":")) ; print("%-10s %d faces"%(s.k,sum(len(q) for q in s.o.G.values())))
D={}
def boot(f): D[f.__name__.strip("_")]=f; return f
def saloon(s,x=.60):
    """Vega, the taxi and the police: the lid with the plate on it."""
    s.solid(); z=1.725; low=.705; w=.325; cloth=s.patch("inside",lambda p,n:n[1]>.9 and p[:,1].max()<.45); dark=s.flat((24,25,27))
    xs=[-.59,-.30,0,.30,.59]; T=lambda a,b:s.top(a,b)-.03
    side=[(sg,[(T(sg*x,q),q) for q in(1.13,1.42,1.72,2.02,2.12)]) for sg in(-1,1)]; deck=[[V3(a,1.0,1.12) for a in xs],[V3(a,1.0,1.60) for a in xs],[V3(a,T(a,1.72),1.72) for a in xs]]
    pr=[wedge([(-x,z),(x,z),(x+.02,2.10),(x-.02,2.40),(-x+.02,2.40),(-x-.02,2.10)],"y",.965,1.3),wedge([(-w,low),(w,low),(w+.01,1.10),(-w-.01,1.10)],"z",2.02,2.45)]
    s.clear(-.60,.60,.44,.94,1.12,2.10); s.take(pr,"boot"); s.sheet("boot","y",[-.575,-.30,0,.30,.575],[1.75,1.90,2.02,2.10],.022,cloth); g=s.sheet("boot","z",[-.31,0,.31],[.72,.85,.965],.055,cloth); s.quad("boot",(g[-1][0],g[-1][-1],V3(.31,s.top(.31,2.10)-.022,2.10),V3(-.31,s.top(-.31,2.10)-.022,2.10)),cloth,(0,-1,0),3)
    s.quad("body",((-x,.44,1.12),(x,.44,1.12),(x,.44,2.13),(-x,.44,2.13)),cloth,(0,1,0),1); s.quad("body",((-x,.44,1.12),(x,.44,1.12),(x,1.02,1.12),(-x,1.02,1.12)),cloth,(0,0,1),2)
    for sg,L in side:
        for (y0,a),(y1,b) in zip(L,L[1:]): s.quad("body",((sg*x,.44,a),(sg*x,.44,b),(sg*x,min(y1,.985),b),(sg*x,min(y0,.985),a)),cloth,(-sg,0,0),int(a*10))
        s.quad("body",((sg*w,.44,2.13),(sg*x,.44,2.12),(sg*x,.955,2.115),(sg*w,.955,2.15)),cloth,(0,0,-1),6+sg)
    s.quad("body",((-w,.44,2.13),(w,.44,2.13),(w,low,2.17),(-w,low,2.17)),cloth,(0,0,-1),5)
    for r0,r1 in zip(deck,deck[1:]):
        for i in range(4): s.quad("body",(r0[i],r0[i+1],r1[i+1],r1[i]),cloth,(0,-1,0),i)
    s.quad("body",((-w,low,2.17),(w,low,2.17),(w,low,s.back(.1,low)-.004),(-w,low,s.back(.1,low)-.004)),dark,(0,1,0))
    s.near((V3(-.7,.4,1.1),V3(.7,1.15,2.3)),.05); s.hinge("boot",(0,s.top(0,z)-.01,z),(1,0,0),-1.20)
@boot
def vega(s): saloon(s)
@boot
def taxi(s): saloon(s)
@boot
def patrol(s): saloon(s)
def rows(s,part,A_,mat,n,seed=0):
    for a,b in zip(A_,A_[1:]):
        for i in range(len(a)-1): s.quad(part,(a[i],a[i+1],b[i+1],b[i]),mat,n,seed+i)
@boot
def bizon(s):
    """The deck between the louvres and the lamps, with the spoiler on it."""
    s.solid(); x=.60; z=1.735; cloth=s.patch("inside",lambda p,n:n[1]>.9 and p[:,1].max()<.5); dark=s.flat((22,22,24)); xs=[-.58,-.30,0,.30,.58]; T=lambda a,b:s.top(a,b)-.03
    s.clear(-.60,.60,.44,.90,1.14,2.36); s.take([wedge([(-x,z),(x,z),(x,2.47),(-x,2.47)],"y",.925,1.4),box(-.95,.95,.955,1.3,2.13,2.6)],"boot")
    g=s.sheet("boot","y",xs,[z+.02,1.90,2.05,2.12],.022,cloth); s.quad("boot",(g[-1][0],g[-1][-1],V3(.58,.930,2.40),V3(-.58,.930,2.40)),cloth,(0,-1,0),3)
    s.quad("body",((-x,.46,1.14),(x,.46,1.14),(x,.46,2.38),(-x,.46,2.38)),cloth,(0,1,0),1); s.quad("body",((-x,.46,1.14),(x,.46,1.14),(x,1.0,1.14),(-x,1.0,1.14)),cloth,(0,0,1),2); s.quad("body",((-x,.46,2.38),(x,.46,2.38),(x,.915,2.40),(-x,.915,2.40)),cloth,(0,0,-1),4)
    for sg in(-1,1): s.quad("body",((sg*x,.46,1.14),(sg*x,.46,2.38),(sg*x,.925,2.40),(sg*x,1.0,1.14)),cloth,(-sg,0,0),5)
    rows(s,"body",[[V3(a,1.0,1.14) for a in xs],[V3(a,1.0,1.62) for a in xs],[V3(a,T(a,1.73),1.73) for a in xs]],cloth,(0,-1,0))
    s.quad("body",((-x,.915,2.40),(x,.915,2.40),(x,.922,s.back(.1,.915)-.004),(-x,.922,s.back(.1,.915)-.004)),dark,(0,1,0)); s.near((V3(-.7,.4,1.1),V3(.7,1.3,2.5)),.05); s.hinge("boot",(0,s.top(0,z)-.01,z),(1,0,0),-1.10)
@boot
def vihr(s):
    """The engine sits behind him, so the boot is in front."""
    s.solid(); q=[(-.60,-.94),(.60,-.94),(.40,-1.99),(-.40,-1.99)]; cloth=s.patch("inside",lambda p,n:n[1]>.9 and p[:,1].max()<.5); dark=s.flat((22,22,24)); f=lambda z:.60+(z+.94)*(.20/1.05); T=lambda a,b:s.top(a,b)-.03
    Z=[-.97,-1.20,-1.45,-1.70,-1.96]; W=[-1,-.5,0,.5,1]; x=.44; s.clear(-.44,.44,.24,.50,-1.93,-1.0); s.take([wedge(q,"y",.45,1.3)],"boot"); rows(s,"boot",[[V3(a*(f(z)-.025),s.top(a*(f(z)-.025),z)-.022,z) for a in W] for z in Z],cloth,(0,-1,0))
    b=lambda z:min(x,f(z)-.02)
    rows(s,"body",[[V3(-b(q),.25,q),V3(b(q),.25,q)] for q in Z],cloth,(0,1,0),1); s.quad("body",((-x,.25,-.97),(x,.25,-.97),(x,T(x,-.96),-.96),(-x,T(x,-.96),-.96)),cloth,(0,0,-1),2); s.quad("body",((-b(-1.96),.25,-1.96),(b(-1.96),.25,-1.96),(b(-1.96),T(0,-1.97),-1.97),(-b(-1.96),T(0,-1.97),-1.97)),cloth,(0,0,1),3)
    for sg in(-1,1):
        for a,c in zip(Z,Z[1:]): s.quad("body",((sg*b(a),.25,a),(sg*b(c),.25,c),(sg*b(c),T(b(c),c),c),(sg*b(a),T(b(a),a),a)),cloth,(-sg,0,0),4); s.quad("body",((sg*b(a),T(b(a),a),a),(sg*b(c),T(b(c),c),c),(sg*f(c),T(f(c),c)+.012,c),(sg*f(a),T(f(a),a)+.012,a)),dark,(0,1,0),5)
    s.near((V3(-.7,.2,-2.05),V3(.7,.9,-.9)),.05); s.hinge("boot",(0,s.top(0,-.945)-.01,-.945),(1,0,0),1.05)
@boot
def lyagushka(s):
    """An amphibian keeps its things under the bow, the spare wheel lies on the lid."""
    s.solid(); x=.40; z=-.735; cloth=s.patch(["inside","body"],lambda p,n:n[1]>.9 and p[:,1].max()<.55); dark=s.flat((30,32,28)); H=lambda b:.98+(b+.71)*(.15/1.04); xs=[-.385,0,.385]; Z=[-.755,-1.15,-1.60]
    s.clear(-.39,.39,.40,.80,-1.58,-.78); s.take([box(-x,x,.70,1.6,-1.62,z)],"boot"); rows(s,"boot",[[V3(a,H(b)-.03,b) for a in xs] for b in Z],cloth,(0,-1,0))
    s.quad("body",((-x,.42,-.76),(x,.42,-.76),(x,.42,-1.58),(-x,.42,-1.58)),cloth,(0,1,0),1); s.quad("body",((-x,.42,-.76),(x,.42,-.76),(x,H(z)-.02,z),(-x,H(z)-.02,z)),cloth,(0,0,-1),2); s.quad("body",((-x,.42,-1.58),(x,.42,-1.58),(x,H(-1.62)-.02,-1.62),(-x,H(-1.62)-.02,-1.62)),cloth,(0,0,1),3)
    for sg in(-1,1): s.quad("body",((sg*x,.42,-.76),(sg*x,.42,-1.58),(sg*x,H(-1.62)-.015,-1.62),(sg*x,H(z)-.015,z)),cloth,(-sg,0,0),4)
    s.near((V3(-.5,.4,-1.7),V3(.5,1.0,-.7)),.05); s.hinge("boot",(0,.975,z),(1,0,0),1.0)
@boot
def muha(s):
    """The box behind the saddle."""
    s.solid(); x=.345; cloth=s.patch(["inside","body"],lambda p,n:n[1]>.9); dark=s.flat((26,28,24)); s.take([box(-.40,.40,1.005,1.3,.80,1.16)],"boot")
    s.bay(-.325,.325,.90,1.0,.87,1.085,dark,dark,"Y"); s.quad("boot",((-.33,1.045,.865),(.33,1.045,.865),(.33,1.045,1.09),(-.33,1.045,1.09)),dark,(0,-1,0)); s.near((V3(-.4,.8,.8),V3(.4,1.2,1.2)),.02); s.hinge("boot",(0,1.005,.845),(1,0,0),-1.70)
def bare(s):
    """The letters were painted right through the car, so they stood on the backs of the benches as well: plain wood there."""
    wood=lambda f:(lambda c:c[0]>c[2]+50 and c[1]<.78*c[0])(s.tex[np.clip(((1-f[:,4].mean())*s.px).astype(int),0,s.px-1),np.clip((f[:,3].mean()*s.px).astype(int),0,s.px-1),:3].astype(int)); m=None; L=s.o.G["inside" if "inside" in s.o.G else "body"]
    best=max((f for f,_ in L if f[:,5:8].mean(0)[1]>.95 and wood(f)),key=lambda f:np.ptp(f[:,3])*np.ptp(f[:,4])); t=best[:,3:5]; m=dict(o=t.min(0),s=np.ptp(t,0)); up=abs(t[1]-t[0]); e=abs(best[1,:3]-best[0,:3]); swap=(up[0]>up[1])!=(e[2]>e[0]); d=np.linalg.norm(t[1]-t[0])/max(1e-6,np.linalg.norm(best[1,:3]-best[0,:3]))
    for i,(f,sh) in enumerate(L):
        n=f[:,5:8].mean(0); h=np.ptp(f[:,1]); l=np.ptp(f[:,2])
        if abs(n[0])<.8 or not .2<h<.7 or l<.8 or not wood(f): continue
        q=f.copy(); a,b=(f[:,2]-f[:,2].min())*d,(f[:,1]-f[:,1].min())*d
        if swap: a,b=b,a
        k=np.minimum(1,m["s"]/np.maximum((np.ptp(a),np.ptp(b)),1e-9)); q[:,3]=m["o"][0]+a*k[0]; q[:,4]=m["o"][1]+b*k[1]; L[i]=(q,sh)
def paint(s,y=1.8): return s.patch("body",lambda p,n:n[1]>.95 and p[:,1].min()>y)
@boot
def taiga(s):
    q=s.o.G["tailgate"]; s.o.G["body"]+=[e for e in q if e[0][:,2].mean()<0]; s.o.G["tailgate"]=[e for e in q if e[0][:,2].mean()>0]; s.side(True)
@boot
def baton(s): s.side(False)
@boot
def kaban(s): bare(s); s.side(True); m=paint(s); s.hole(-.53,.53,.90,2.13); s.inner(m,-.9,2.6)
@boot
def tigr(s): m=paint(s); s.hole(-.50,.50,.80,1.94,to="tailgate"); s.side(True,-.50,2.60); s.inner(m,.6,2.6)
@boot
def sanitar(s): bare(s); s.twins(); m=paint(s); s.hole(-.77,.77,1.03,2.33); s.inner(m,-.6,2.8)
@boot
def kuznets(s): s.side(True); m=paint(s); s.hole(-.59,.59,1.41,2.55); s.inner(m,-1.2,3.7)
@boot
def titan(s): s.twins(); s.hole(-1.15,1.15,1.65,2.55)
@boot
def dalny(s): s.twins(); m=s.patch("body",lambda p,n:n[1]>.95 and p[:,1].min()>3.5); f=s.patch("inside",lambda p,n:n[1]>.9); s.hole(-1.20,1.20,1.30,3.84); s.bay(-1.215,1.215,1.315,3.80,-2.05,4.58,f,m,"Z")
@boot
def mamont(s): bare(s); m=paint(s,2.6); s.hole(-.55,.55,1.41,2.70); s.inner(m,-1.0,3.1)
@boot
def utes(s): bare(s); m=paint(s,2.6); s.hole(-.82,.82,1.45,2.82); s.inner(m,-1.6,3.8)
@boot
def tayfun(s): m=paint(s,2.6); s.hole(-.74,.74,1.50,2.68,to="tailgate"); s.inner(m,-1.6,3.9)
@boot
def maxxpro(s): m=paint(s,2.6); s.hole(-.41,.41,1.62,2.74,to="tailgate"); s.side(True,-.47,2.96); s.inner(m,-1.0,3.0)
@boot
def strazh(s): bare(s); m=paint(s,2.0); s.hole(-.88,.88,1.02,2.11); s.inner(m,-1.6,3.6); f=s.flat((52,54,56)); s.quad("body",((-.93,1.03,-1.6),(.93,1.03,-1.6),(.93,1.03,3.52),(-.93,1.03,3.52)),f,(0,1,0))
@boot
def bars(s): m=paint(s,1.6); s.hole(-.67,.67,.97,1.29); f=s.flat((44,45,47)); s.bay(-.68,.68,.96,1.33,1.50,2.385,f,f,"Z")
@boot
def humvee(s): m=paint(s,1.6); s.hole(-.43,.43,.70,1.22,to="tailgate"); s.side(True,-.44,2.33); f=s.patch("inside",lambda p,n:n[1]>.9); s.bay(-.47,.47,.69,1.26,1.50,2.30,f,f,"ZY"); s.quad("body",((-.47,1.26,1.50),(.47,1.26,1.50),(.47,1.235,2.30),(-.47,1.235,2.30)),f,(0,-1,0))
@boot
def pozharka(s):
    """A shutter: it goes up and rolls itself away under the roof."""
    lo,hi=s.gate(); s.hinge("tailgate",(0,hi[1],lo[2]),(1,0,0),0); s.P["tailgate"]["roll"]=1; z=s.hole(-.655,.655,1.11,2.09); m=s.flat((150,152,156)); f=s.flat((92,95,100)); b=s.flat((58,60,64))
    s.bay(-.67,.67,1.10,2.10,2.72,z-.004,f,m,"Z"); s.slab("body",(0,1.60,2.98),(.665,.012,.26),b,3); s.slab("body",(0,1.62,2.99),(.012,.48,.27),b,4)
if __name__=="__main__":
    for k in sys.argv[1:] or list(D): b=Boot(k); D[k](b); b.done()
