# -*- coding: utf-8 -*-
"""Cars with real bodies: a cage of a few dozen quads becomes one rounded surface (Catmull-Clark with creases). Windows, lamps, grilles and doors are cut out of it,
everything that sits on it (seals, handles, trims) finds the surface by a ray. Metres, y above ground, front is -Z, z = 0 at the mean of the axles."""
from armylib import *
import ctypes,subprocess,shrink
_H=os.path.dirname(os.path.abspath(__file__)); _SO="/tmp/bake.so"
def _lib():
    if not os.path.exists(_SO) or os.path.getmtime(_SO)<os.path.getmtime(_H+"/bake.c"): subprocess.check_call(["gcc","-O3","-march=native","-ffast-math","-shared","-fPIC","-o",_SO,_H+"/bake.c","-lpthread","-lm"])
    return ctypes.CDLL(_SO)
_L=_lib(); _p=lambda a:a.ctypes.data_as(ctypes.c_void_p)
unit=lambda v:v/np.maximum(np.linalg.norm(v,axis=-1,keepdims=True),1e-12)
# ======================================================================= the cage
class Cage:
    def __init__(c): c.V=[]; c.G=[]; c.T=[]; c.S={}; c.ix={}
    def v(c,p):
        k=tuple(round(float(q),4) for q in p)
        if k not in c.ix: c.ix[k]=len(c.V); c.V.append([float(q) for q in p])
        return c.ix[k]
    def f(c,a,b,d,e,tag=None):
        if len({a,b,d,e})<4: return
        c.G.append(np.array([[a,b],[e,d]])); c.T.append(tag)
    def crease(c,a,b,s=2.): c.S[(min(a,b),max(a,b))]=max(s,c.S.get((min(a,b),max(a,b)),0))
    def lap(c,V,G,S):
        """One step of the subdivision."""
        n=len(V); F=np.concatenate([np.stack([g[:-1,:-1],g[:-1,1:],g[1:,1:],g[1:,:-1]],-1).reshape(-1,4) for g in G]); fp=V[F].mean(1)
        e=np.sort(np.stack([F,np.roll(F,-1,1)],-1).reshape(-1,2),1); key=e[:,0]*n+e[:,1]; u,inv,cnt=np.unique(key,return_inverse=True,return_counts=True); a,b=u//n,u%n; m=len(u); face=np.repeat(np.arange(len(F)),4)
        s=np.zeros(m); s[cnt==1]=99.
        if S: k=np.array([q[0]*n+q[1] for q in S]); w=np.array(list(S.values()),float); j=np.searchsorted(u,k); ok=(j<m)&(u[np.minimum(j,m-1)]==k); s[j[ok]]=np.maximum(s[j[ok]],w[ok])
        mid=(V[a]+V[b])/2; fs=np.zeros((m,3)); np.add.at(fs,inv,fp[face]); sm=(V[a]+V[b]+fs)/(2+cnt)[:,None]; t=np.clip(s,0,1)[:,None]; ep=sm*(1-t)+mid*t
        val=np.zeros(n); np.add.at(val,a,1); np.add.at(val,b,1); R=np.zeros((n,3)); np.add.at(R,a,mid); np.add.at(R,b,mid); nf=np.zeros(n); Q=np.zeros((n,3)); np.add.at(nf,F.ravel(),1); np.add.at(Q,F.ravel(),np.repeat(fp,4,0)); vv=np.maximum(val,1)[:,None]; Q/=np.maximum(nf,1)[:,None]; R/=vv
        vs=(Q+2*R+(vv-3)*V)/vv; h=s>0; k=np.zeros(n); sv=np.zeros(n); O=np.zeros((n,3))
        for x,y in((a,b),(b,a)): np.add.at(k,x[h],1); np.add.at(sv,x[h],np.minimum(s[h],1)); np.add.at(O,x[h],V[y[h]])
        sv/=np.maximum(k,1); hard=np.where((k==2)[:,None],(6*V+O)/8,V); t=np.where(k>=2,sv,0)[:,None]; vp=vs*(1-t)+hard*t; W=np.concatenate([vp,ep,fp]); eid=lambda x,y:n+np.searchsorted(u,np.minimum(x,y)*n+np.maximum(x,y)); G2=[]; o=n+m
        for g in G:
            r,c_=g.shape; q=np.empty((2*r-1,2*c_-1),int); q[::2,::2]=g; q[::2,1::2]=eid(g[:,:-1],g[:,1:]); q[1::2,::2]=eid(g[:-1],g[1:]); q[1::2,1::2]=o+np.arange((r-1)*(c_-1)).reshape(r-1,c_-1); o+=(r-1)*(c_-1); G2.append(q)
        S2={}
        for i in np.flatnonzero((s>1)&(s<90)): x=n+i; S2[(min(a[i],x),max(a[i],x))]=s[i]-1; S2[(min(b[i],x),max(b[i],x))]=s[i]-1
        for i in np.flatnonzero((s>=90)&(cnt>1)): x=n+i; S2[(min(a[i],x),max(a[i],x))]=99.; S2[(min(b[i],x),max(b[i],x))]=99.
        return W,G2,S2
    def orient(c):
        """All quads turned the same way round, so that the normals of neighbours add up."""
        E={}; F=[(int(g[0,0]),int(g[0,1]),int(g[1,1]),int(g[1,0])) for g in c.G]
        for i,f in enumerate(F):
            for k in range(4): a,b=f[k],f[(k+1)%4]; E.setdefault((min(a,b),max(a,b)),[]).append((i,a<b))
        flip=[None]*len(F)
        for s in range(len(F)):
            if flip[s] is not None: continue
            flip[s]=False; st=[s]
            while st:
                i=st.pop(); f=F[i]
                for k in range(4):
                    a,b=f[k],f[(k+1)%4]; L=E[(min(a,b),max(a,b))]
                    if len(L)!=2: continue
                    for j,d in L:
                        if j!=i and flip[j] is None: flip[j]=((a<b)!=flip[i])==d; st.append(j)
        c.G=[g.T.copy() if q else g for g,q in zip(c.G,flip)]
    def smooth(c,level=2,fit=3,group=None):
        """-> [(tag, points, normals)], one square patch for every quad of the cage. fit: the surface goes through the points of the cage."""
        c.orient(); T0=np.array(c.V,float); V0=T0.copy()
        def go(V):
            W,G,S=V,c.G,c.S
            for _ in range(level): W,G,S=c.lap(W,G,S)
            return W,G
        W,G=go(V0)
        for _ in range(fit if level else 0): V0=V0+(T0-W[:len(T0)])*.9; W,G=go(V0)
        def norms(gs):
            N=np.zeros_like(W)
            for g in gs: P_=W[g]; a=P_[1:,1:]-P_[:-1,:-1]; b=P_[1:,:-1]-P_[:-1,1:]; n=np.cross(a,b); [np.add.at(N,q.ravel(),n.reshape(-1,3)) for q in(g[:-1,:-1],g[1:,1:],g[1:,:-1],g[:-1,1:])]
            return unit(N)
        if group is None: N=norms(G); return [(t,W[g],N[g]) for t,g in zip(c.T,G)]
        ks=[group(t) for t in c.T]; NN={k:norms([g for g,q in zip(G,ks) if q==k]) for k in set(ks)}; return [(t,W[g],NN[k][g]) for t,g,k in zip(c.T,G,ks)]
def turn(P,N,to):
    """Normals that look away from a point (or along a direction)."""
    P=np.asarray(P); s=np.sign((N*(P-np.array(to))).sum()); return N*(s if s else 1)
def emit(p,P_,N,kind,den=1.):
    if p not in M.PARTS: part(p)
    M.GRIDS.append(dict(part=p,G=np.array(P_,float),closed=False,kind=kind,out="radial",den=den,hole=None,NF=np.array(N,float)))
def loft(p,rings,kind,level=1,caps=(1,1),fit=2,crease=(),ends=0.,den=1.,to=None,kinds=None):
    """A closed skin over rings of the same even number of points: seats, housings, tanks. crease: (index of the point, sharpness)."""
    c=Cage(); R=[[c.v(q) for q in r] for r in rings]; K=len(R[0])
    for i in range(len(R)-1):
        for j in range(K): c.f(R[i][j],R[i][(j+1)%K],R[i+1][(j+1)%K],R[i+1][j],("s",i,j))
        for j,s in crease: c.crease(R[i][j],R[i+1][j],s)
    for e,r in((0,R[0]),(1,R[-1])):
        if not caps[e]: continue
        for j in range(K//2-1): c.f(r[j],r[j+1],r[K-2-j],r[K-1-j],("c",e,j))
        if ends: [c.crease(r[j],r[(j+1)%K],ends) for j in range(K)]
    cen=np.mean([np.mean(np.array(r,float),0) for r in rings],0); X=c.smooth(level,fit); sg=np.sign(sum((N*(P_-np.mean([np.array(q,float) for q in rings[min(len(rings)-1,max(0,t[1]))]],0) if t[0]=="s" else P_-cen)).sum() for t,P_,N in X)) or 1
    for t,P_,N in X: emit(p,P_,N*sg,kinds(t) if kinds else kind,den)
def rbox(p,c,h,kind,b=.02,R=None,level=0,den=1.,taper=(1.,1.)):
    """A box with rounded edges; taper shrinks the top in x and z."""
    R=np.eye(3) if R is None else R; c=V3(c); b=min(b,min(h)*.95); ax=[[-q,-q+b,q-b,q] for q in h]; g=Cage()
    def at(i,j,k):
        o=[i in(0,3),j in(0,3),k in(0,3)]; q=[ax[0][i],ax[1][j],ax[2][k]]; m=sum(o)
        if m>=2:                                                                                   # edges and corners lie on the round
            s=(1-1/math.sqrt(m))*b
            for a in range(3):
                if o[a]: q[a]-=math.copysign(s,q[a])
        f=(q[1]+h[1])/(2*h[1]); q[0]*=1+(taper[0]-1)*f; q[2]*=1+(taper[1]-1)*f; return g.v(c+R@V3(q))
    for s in(0,3):
        for i in range(3):
            for j in range(3):
                for m in((lambda a,b_:at(s,a,b_)),(lambda a,b_:at(a,s,b_)),(lambda a,b_:at(a,b_,s))):
                    q=[m(i,j),m(i+1,j),m(i+1,j+1),m(i,j+1)]
                    if len(set(q))==4: g.f(*q,(s,i,j))
    X=g.smooth(level,1); sg=np.sign(sum((N*(P_-c)).sum() for t,P_,N in X)) or 1; [emit(p,P_,N*sg,kind,den) for t,P_,N in X]
def torus(p,c,r,q,kind,ax=(0,0,1),n=28,m=8,a0=0.,a1=2*math.pi):
    d=unit(V3(ax)); u=unit(np.cross(d,(1,0,0) if abs(d[0])<.9 else (0,1,0))); w=np.cross(d,u); C=V3(c); T=np.linspace(a0,a1,n+1); B=np.linspace(0,2*math.pi,m+1); P_=np.array([[C+(u*math.cos(t)+w*math.sin(t))*(r+q*math.cos(b))+d*q*math.sin(b) for t in T] for b in B]); N=np.array([[(u*math.cos(t)+w*math.sin(t))*math.cos(b)+d*math.sin(b) for t in T] for b in B]); emit(p,P_,N,kind)
def pipe(p,pts,r,kind,m=8,n=3):
    """A bent tube through points."""
    Q=[V3(q) for q in pts]; L=[]
    for i in range(len(Q)-1):
        a,b,c,d=Q[max(0,i-1)],Q[i],Q[i+1],Q[min(len(Q)-1,i+2)]
        for t in np.linspace(0,1,n+1)[:-1]: L.append(.5*((2*b)+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    L.append(Q[-1]); L=np.array(L); D=unit(np.gradient(L,axis=0)); u=unit(np.cross(D[0],(0,1,.01) if abs(D[0][1])<.9 else (1,0,0))); P_=[];N=[]
    for q,d in zip(L,D): u=unit(u-d*(u@d)); w=np.cross(d,u); o=[u*math.cos(t)+w*math.sin(t) for t in np.linspace(0,2*math.pi,m+1)]; P_.append([q+k*r for k in o]); N.append(o)
    emit(p,P_,N,kind); [grid(p,[P_[e][:-1],[tuple(L[e])]*m],True,kind,tuple(s*D[e])) for e,s in((0,-1),(-1,1))]
# ======================================================================= the body
def rounded(poly,r,n=4):
    """Corners of a convex outline made round."""
    Q=[V3(q) for q in poly]; O=[]; k=len(Q); rr=r if hasattr(r,"__len__") else [r]*k
    for i in range(k):
        a,b,c=Q[i-1],Q[i],Q[(i+1)%k]; u,w=a-b,c-b; lu,lw=np.linalg.norm(u),np.linalg.norm(w); u/=lu; w/=lw; q=math.acos(np.clip(u@w,-1,1)); d=min(rr[i]/max(1e-6,math.tan(q/2)),lu*.48,lw*.48)
        if rr[i]<=0 or q>3.0: O.append(tuple(b)); continue
        p0,p1=b+u*d,b+w*d
        for t in np.linspace(0,1,n+1): O.append(tuple((1-t)**2*p0+2*t*(1-t)*b+t*t*p1))
    return dense(O)
def dense(O,step=.075,closed=True):
    """No side longer than a step, so that a line laid on a round body does not dive under it."""
    R=[]
    for a,b in zip(O,O[1:]+(O[:1] if closed else [])):
        m=max(1,int(math.ceil(math.hypot(b[0]-a[0],b[1]-a[1])/step))); R+=[(a[0]+(b[0]-a[0])*i/m,a[1]+(b[1]-a[1])*i/m) for i in range(m)]
    return R if closed else R+[O[-1]]
AX={"x":(2,1),"y":(0,2),"z":(0,1)}                  # what is right and up when somebody looks along an axis
class Auto(Car):
    """Everything a car is made of. Subclasses are not needed: a car is a function that calls these."""
    def __init__(s,**k): super().__init__(**k); s.cuts=[]; s.moves=[]; s.lines=[]; s.fills=[]; s._sk=None; s.skins=[]
    # ------------------------------------------------------------------ shell
    def shell(s,Z,ring,jc,part_="body",kind="paint",level=2,caps=(1,1),bulge=(.05,.04),long={},across={},corner=(0,0),kindf=None,fit=3,group=None,bottom=False,edge=None,cx=0.):
        """Z: stations; ring(i): half outline [(x,y,dz) .. (0,y,dz)] from the sill to the middle of the top; jc: index of the corner between flank and top at the ends."""
        c=Cage(); A_=[[(-x,y,z+d) for x,y,d in ring(i)]+[(x,y,z+d) for x,y,d in ring(i)[-2::-1]] for i,z in enumerate(Z)]; R=[[c.v(q) for q in r] for r in A_]; K=len(R[0]); n=(K-1)//2
        for i in range(len(R)-1):
            for j in range(K-1): c.f(R[i][j],R[i][j+1],R[i+1][j+1],R[i+1][j],("b",i,min(j,K-2-j),-1 if j<n else 1))
            for j,q in long.items():
                q=q if isinstance(q,tuple) else (q,0,99)
                if q[1]<=i<q[2]: c.crease(R[i][j],R[i+1][j],q[0]); c.crease(R[i][K-1-j],R[i+1][K-1-j],q[0])
            if bottom: c.f(R[i][0],R[i+1][0],R[i+1][K-1],R[i][K-1],("u",i,0,0)); c.crease(R[i][0],R[i+1][0],3); c.crease(R[i][K-1],R[i+1][K-1],3)
        for i,q in across.items(): q=q if isinstance(q,tuple) else (q,0,99); [c.crease(R[i][j],R[i][j+1],q[0]) for j in range(K-1) if q[1]<=min(j,K-2-j)<q[2]]
        for e in(0,1):
            if not caps[e]: continue
            r=A_[0 if e==0 else -1]; ids=R[0 if e==0 else -1]; W=K-1-2*jc; o=-1 if e==0 else 1; top=[V3(q) for q in r[jc:K-jc]]; gx=[(q[0]-top[0][0])/(top[-1][0]-top[0][0]) for q in top]; P_=[]
            for j in range(jc+1):
                l,m=V3(r[j]),V3(r[K-1-j]); row=[]
                for k in range(W+1):
                    if k in(0,W): row.append(ids[j if k==0 else K-1-j]); continue
                    if j==jc: row.append(ids[jc+k]); continue
                    u=gx[k]; t=j/jc; q=l*(1-u)+m*u; bl=(top[k]-(top[0]*(1-u)+top[-1]*u)); be=bulge[e][j] if hasattr(bulge[e],"__len__") else bulge[e]; q=q+np.array((0,bl[1]*t,0)); q[2]+=bl[2]*t+o*be*(1-(2*u-1)**2)*(1-t*.6 if not hasattr(bulge[e],"__len__") else 1); row.append(c.v(q))
                P_.append(row)
            for j in range(jc):
                for k in range(W): c.f(P_[j][k],P_[j][k+1],P_[j+1][k+1],P_[j+1][k],("f" if e==0 else "r",j,min(k,W-1-k),-1 if k<W/2 else 1))
            if corner[e]:
                for j in range(jc): c.crease(ids[j],ids[j+1],corner[e]); c.crease(ids[K-1-j],ids[K-2-j],corner[e])
                if edge: [c.crease(ids[jc+k],ids[jc+k+1],edge[e]) for k in range(W)]
        if s.__dict__.get("tweak"): s.tweak(c,R)
        X=c.smooth(level,fit,group); cen=np.array(c.V).mean(0); out=[]; way=0
        for t,P_,N in X: m=P_.reshape(-1,3).mean(0); ref=V3((0,cen[1],m[2])) if t[0]=="b" else cen; way+=np.sign((N*(P_-ref)).sum())
        for t,P_,N in X:
            k=kindf(t) if kindf else kind; N=N*(1 if way>=0 else -1); P_=P_+np.array((cx,0,0)) if cx else P_; out.append((t,P_,N))
            if k: emit(part_,P_,N,k)
        s.skins.append(out); s._sk=None; return out
    def lining(s,z0,z1,belt,light=(172,168,160),dark=(50,51,54),off=.012,p="inside",kind="lining"):
        """The inner side of the last shell: cloth above the belt, plastic below; windows are cut out of it and doors take their part along."""
        s.linkeys=s.__dict__.get("linkeys") or set(); s.lin=s.__dict__.get("lin") or []; s.lin.append((z0,z1,belt,light,dark))
        for t,P_,N in s.skins[-1]:
            m=P_.reshape(-1,3).mean(0)
            if t[0]!="u" and z0<=m[2]<=z1: Q=P_-N*off; emit(p,Q,-N,kind); s.linkeys.add((round(float(Q.sum()),5),Q.shape[0]))
    # ------------------------------------------------------------------ rays
    def _tri(s):
        if s._sk is None:
            P_=[];N=[]
            for o in s.skins:
                for t,p,n in o:
                    if t[0]=="u": continue
                    f=lambda a:np.stack([a[:-1,:-1],a[:-1,1:],a[1:,1:],a[:-1,:-1],a[1:,1:],a[1:,:-1]],2).reshape(-1,3,3); P_.append(f(p)); N.append(f(n))
            s._sk=(np.concatenate(P_),np.concatenate(N))
        return s._sk
    def ray(s,O,D):
        """First hit from O along D: points, normals, ok."""
        T,N=s._tri(); O=np.atleast_2d(np.asarray(O,float)); D=np.broadcast_to(unit(np.asarray(D,float)),O.shape); P_=np.zeros(O.shape); M_=np.zeros(O.shape); ok=np.zeros(len(O),bool); a=T[:,0]; e1=T[:,1]-a; e2=T[:,2]-a
        for i in range(len(O)):
            p=np.cross(D[i],e2); det=(e1*p).sum(1); det=np.where(np.abs(det)<1e-12,1e-12,det); q=O[i]-a; u=(q*p).sum(1)/det; c=np.cross(q,e1); w=(D[i]*c).sum(1)/det; t=(e2*c).sum(1)/det; m=(u>-1e-6)&(w>-1e-6)&(u+w<1+1e-6)&(t>0)
            if not m.any(): continue
            k=np.flatnonzero(m)[t[m].argmin()]; ok[i]=True; P_[i]=O[i]+D[i]*t[k]; n=N[k,0]*(1-u[k]-w[k])+N[k,1]*u[k]+N[k,2]*w[k]; M_[i]=n/np.linalg.norm(n)
        return P_,M_,ok
    def on(s,ax,Q,sg=1):
        """Points of an outline as seen along an axis, put on the skin. ax: x (sg = side), y (from above), z (sg -1: from the front)."""
        Q=np.atleast_2d(np.asarray(Q,float)); O=np.zeros((len(Q),3)); D=np.zeros(3)
        if ax=="x": O[:,2],O[:,1]=Q[:,0],Q[:,1]; O[:,0]=sg*9; D[0]=-sg
        elif ax=="y": O[:,0],O[:,2]=Q[:,0],Q[:,1]; O[:,1]=9; D[1]=-1
        else: O[:,0],O[:,1]=Q[:,0],Q[:,1]; O[:,2]=sg*30; D[2]=-sg
        P_,N,ok=s.ray(O,D)
        if not ok.all():                                                                   # beside the car: the nearest that has been found
            if not ok.any(): raise ValueError(("nothing there",ax,Q[:3]))
            g=np.flatnonzero(ok)
            for i in np.flatnonzero(~ok): j=g[((Q[g]-Q[i])**2).sum(1).argmin()]; P_[i]=P_[j]; N[i]=N[j]
        return P_,N
    def at(s,ax,a,b,sg=1): P_,N=s.on(ax,[(a,b)],sg); return P_[0],N[0]
    # ------------------------------------------------------------------ openings
    def hole(s,ax,poly,sg=1,only=("body",),rng=None): s.cuts.append((ax,sg,[tuple(q) for q in poly],only,rng))
    def pane(s,p,ax,poly,sg=1,inset=.010,kind="glass",grow=.006,rings=3):
        """A sheet that follows the skin inside an outline."""
        B=[V3(q) for q in poly]; c=sum(B)/len(B); rows=[]; norm=[]
        for t in np.linspace(0,1,rings+1): L=[c+(b-c)*(t*(1+grow/max(.05,np.linalg.norm(b-c))) if t==1 else t if t else .001) for b in B]+[c+(B[0]-c)*(t*(1+grow/max(.05,np.linalg.norm(B[0]-c))) if t==1 else t if t else .001)]; P_,N=s.on(ax,L,sg); rows.append(P_-N*inset); norm.append(N)
        emit(p,rows,norm,kind)
    def seal(s,p,ax,poly,sg=1,w=.014,h=.0055,inset=.012,kind="rubber",closed=True):
        """A rubber lip round an opening."""
        w*=.56; h*=.62; B=[V3(q) for q in poly]; k=len(B); n=[]
        for i in range(k): t=B[(i+1)%k]-B[i-1]; n.append(V3((t[1],-t[0]))/max(1e-9,np.linalg.norm(t)))
        c=sum(B)/k; n=[q*(1 if q@(b-c)>0 else -1) for q,b in zip(n,B)]; B=B+B[:1]; n=n+n[:1]; a=s.on(ax,[b+q*w for b,q in zip(B,n)],sg); m=s.on(ax,[b+q*w*.45 for b,q in zip(B,n)],sg); i_=s.on(ax,B,sg); E=np.array([s.lift(ax,q,sg) for q in n]); rows=[a[0]+a[1]*.0004,a[0]+a[1]*h*.7,m[0]+m[1]*h,i_[0]+i_[1]*h*.5,i_[0]-i_[1]*inset]; nn=[unit(a[1]+E*1.4),unit(a[1]+E*.5),m[1],unit(i_[1]-E*.9),-E]; emit(p,rows,nn,kind)
    @staticmethod
    def lift(ax,q,sg): v=np.zeros(3); i,j=AX[ax]; v[i],v[j]=q[0],q[1]; return v
    def window(s,p,ax,poly,sg=1,r=.03,inset=.010,w=.014,kind="rubber",glass="glass",only=("body",),n=4,rng=None):
        """An outline with its glass and its seal."""
        q=rounded(poly,r,n) if r else dense(list(poly)); s.hole(ax,q,sg,only,rng); s.pane(p,ax,q,sg,inset,glass); s.seal(p,ax,q,sg,w,.0055,inset+.004,kind); return q
    def well(s,p,ax,poly,sg=-1,depth=.05,shrink_=.82,kind="black",back="black",r=.02,lens=None,trim=None,tw=.008,n=4,d=None):
        """A recess: hole, funnel, back wall; a lens flush with the skin if asked for."""
        q=rounded(poly,r,n) if r else dense(list(poly)); s.hole(ax,q,sg); B=q+q[:1]; P_,N=s.on(ax,B,sg); dr=np.zeros(3) if d is None else V3(d)
        if d is None: dr[{"x":0,"y":1,"z":2}[ax]]=-sg
        c=P_.mean(0)+dr*depth; I=c+(P_-P_.mean(0))*shrink_; I=I-dr*((I-c)@dr)[:,None]; m=unit(np.cross(np.gradient(P_,axis=0),dr)); m*=np.sign((m*(P_.mean(0)-P_)).sum()) or 1; emit(p,[P_,I],[m,m],kind); 
        if back in s.FLATBACK:                                                                 # a drawn surface wants a straight sheet, not a fan
            i,j=AX[ax]; lo,hi=I.min(0),I.max(0); C4=[]
            for a,b in((0,0),(1,0),(1,1),(0,1)): v=I.mean(0).copy(); v[i]=(lo,hi)[a][i]; v[j]=(lo,hi)[b][j]; C4.append(tuple(v))
            quad(p,*C4,back,tuple(-dr))
        else: emit(p,[I,np.repeat(I.mean(0)[None],len(I),0)],np.broadcast_to(-dr,(2,len(I),3)),back)
        if lens: s.pane(p if lens in("glass","clear") else lens[0],ax,q,sg,.002,lens if lens in("glass","clear") else lens[1])
        if trim: s.seal("body",ax,q,sg,tw,.005,.012,trim)
        return c,-dr
    FLATBACK={"shutter","mesh","led_"}
    def door(s,p,ax,poly,sg=1,only=("body",)):
        """What lies inside the outline belongs to a part that swings."""
        s.moves.append((ax,sg,[tuple(q) for q in poly],p,only)); s.gap(ax,poly,sg)
    def gap(s,ax,poly,sg=0,w=.0045,closed=True): s.lines.append((ax,sg,np.array(list(poly)+(list(poly)[:1] if closed else []),float),w))
    # ------------------------------------------------------------------ things on the skin
    def strip(s,p,ax,path,w,h,kind,sg=1,taper=False,n=None):
        """A moulding along a line on the skin."""
        B=[V3(q) for q in (path if n else dense([tuple(q) for q in path],.075,False))]
        if n: L=np.concatenate([[0],np.cumsum([np.linalg.norm(b-a) for a,b in zip(B,B[1:])])]); B=[V3((np.interp(t,L,[q[0] for q in B]),np.interp(t,L,[q[1] for q in B]))) for t in np.linspace(0,L[-1],n)]
        k=len(B); T=[unit(B[min(k-1,i+1)]-B[max(0,i-1)]) for i in range(k)]; n_=[V3((-t[1],t[0])) for t in T]; f=[1. if not taper else min(1,min(i,k-1-i)*.6+.25) for i in range(k)]; rows=[];nn=[]
        for o,e,b in((-1,0,-1.4),(-.86,.75,-.7),(-.35,1,-.1),(.35,1,.1),(.86,.75,.7),(1,0,1.4)): P_,N=s.on(ax,[q+m*w*o*g for q,m,g in zip(B,n_,f)],sg); E=np.array([s.lift(ax,m,sg) for m in n_]); rows.append(P_+N*(h*e*np.array(f)[:,None]+.0005)); nn.append(unit(N+E*b))
        emit(p,rows,nn,kind)
        for e in(0,-1): c=[r[e] for r in rows]; grid(p,[c,[tuple(np.mean(c,0))]*len(c)],kind=kind,out=tuple(s.lift(ax,T[e],sg)*(-1 if e==0 else 1)))
    def pull(s,p,z,y,sg,l=.095,h=.014,kind="paint",dark=True):
        """A door handle over its dish."""
        P_,N=s.at("x",z,y,sg); t=V3((0,0,1)); u=unit(np.cross(N,t)*sg); u=u*np.sign(u[1] or 1)
        if dark: s.fills.append(("x",sg,(z,y-.004),(l*.62,.026),(.30,.30,.32)))
        f=lambda a,b,d:tuple(P_+t*a+u*b+N*d); K=[(-1,.2),(-.6,1),(.6,1),(1,.2),(.6,-.8),(-.6,-.8)]; loft(p,[[f(a,b*h,d+q*.004) for b,q in((-1,0),(-.9,1),(.0,1.6),(.9,1),(1,0),(0,-.6))] for a,d in((-l,.004),(-l*.82,.024),(0,.030),(l*.82,.024),(l,.004))],kind,1)
    def ears(s,p,z,y,sg,kind="paint",size=(.115,.075,.06),arm=.075,lean=.12,tall=1.,glass="mirror"):
        """A door mirror: foot, rounded housing, the glass looking back."""
        P_,N=s.at("x",z,y,sg); a,b,c=size; b*=tall; o=P_+V3((sg*(arm+a*.55),b*.55,.015)); pipe(p,[P_-V3((sg*.02,.0,0)),P_+V3((sg*arm*.5,.012,.01)),o-V3((sg*a*.4,b*.55,0))],.017,"plastic",8); R=[]
        for t,q in((-1.,.50),(-.80,.86),(-.2,1.),(.45,.98),(.86,.80),(1.,.50)): x=o[0]+sg*t*a; k=lean*t; R.append([(x,o[1]+b*q*v,o[2]+c*w*(q if w<0 else 1)+k*c) for v,w in((-1,.55),(-1.02,.0),(-.62,-.92),(0,-1.15),(.62,-.92),(1.02,.0),(1,.55),(0,.60))])
        loft(p,R,kind,1); q=[(o[0]+sg*t*a*.88,o[1]+b*.84*v,o[2]+c*.64+lean*t*c) for t,v in((-1,-1),(1,-1),(1,1),(-1,1))]; quad(p,*q,glass,(0,0,1))
    def wiper(s,x0,l,z,sg=1,ax="y",up=.0):
        """Arm and blade lying on the windscreen; (x0,z) is the pin, l the length."""
        A_,N=s.at(ax,x0,z,-1); e=(x0+sg*l,z+up); L=[s.at(ax,x0+(e[0]-x0)*t,z+(e[1]-z)*t,-1) for t in np.linspace(.0,1,7)]; pipe("body",[q+n*(.012 if i else .02) for i,(q,n) in enumerate(L)],.0055,"black",5,1); B=[s.at(ax,x0+(e[0]-x0)*t,z+(e[1]-z)*t+.02,-1) for t in np.linspace(.28,1.04,6)]; pipe("body",[q+n*.008 for q,n in B],.0065,"rubber",5,1); lathe("body",[(-.01,.016),(.02,.016),(.028,.002)],"black",10,"y",tuple(A_))
    def plate(s,ax,x,y,sg=-1,w=.26,h=.057,lift=.012,frame="black"):
        """A number plate; the letters are painted by the painter."""
        P_,N=s.at("z",x,y,sg); u=V3((1,0,0)); v=unit(np.cross(N,u)); v=v*np.sign(v[1]); c=P_+N*lift; f=lambda a,b,d:tuple(c+u*a+v*b+N*d); rbox("body",tuple(c-N*.004),(w+.012,h+.012,.007),frame,.006,np.stack([u,v,N],1)); quad("body",f(-w,-h,.0045),f(w,-h,.0045),f(w,h,.0045),f(-w,h,.0045),"number",tuple(N),4.)
    def arch(s,kind="black",lip=.010,w=.020,depth=.34,ra=None,only=("body",),axles=None):
        """Openings for the wheels: cut, rolled edge, closed well behind."""
        Ra=ra or s.Ra; y0=s.R+s.up; s.archr=Ra; s.archin=(s.W_ if hasattr(s,"W_") else s.half)-depth-.012
        for a in axles or s.axles:
            for sg in(-1,1):
                T=np.linspace(0,math.pi,21); q=[(a-math.cos(t)*Ra,y0+math.sin(t)*Ra) for t in T]; low=[(a+Ra,y0-.5),(a-Ra,y0-.5)]; s.hole("x",q+low,sg,only); path=[(a-Ra,y0-.02)]+q+[(a+Ra,y0-.02)]
                out=[(a+(z-a)*(1+w/Ra),y0+(y-y0)*(1+w/Ra)) for z,y in path]; P0,N0=s.on("x",out,sg); P1,N1=s.on("x",path,sg); E=np.array([(0,(y-y0)/Ra,(z-a)/Ra) for z,y in path]); x=V3((sg,0,0)); emit("body",[P0+N0*.0004,P0*.3+P1*.7+x*lip*.8,P1+x*lip,P1+x*(lip*.4)-E*.004,P1-x*.03-E*.004],[unit(N0+E*.6),unit(N0+E*.3),x+E*0,unit(x-E),-E],s.__dict__.get("archkind",kind))
                c=s.W_-depth if hasattr(s,"W_") else P1[:,0].mean()*sg-depth; I=P1.copy(); I[:,0]=sg*c; emit("body",[P1-x*.02,I],[-E,-E],"well"); emit("body",[I,np.repeat([[sg*c,y0,a]],len(I),0)],np.broadcast_to(x,(2,len(I),3)),"well")
    # ------------------------------------------------------------------ inside
    def seat(s,x,y,z,kind="seat",w=.24,h=.60,head=True,bolster=.05,lean=14,foot=True,p="inside",belt=True,rail=None):
        """(x,y,z): the hips. A cushion and a back with side bolsters, a head rest on two posts."""
        y-=.10; L=math.radians(lean); C=lambda a,b,q:(x+a,y+b,z+q); R=[]
        for q,t,k in((-.30,.030,.88),(-.26,.055,.98),(-.05,.050,1),(.14,.046,1),(.22,.040,.96)): R.append([C(-w*k,-.07,q),C(-w*k,t+bolster*.8,q),C(-w*.66*k,t+bolster,q),C(-w*.50*k,t,q),C(w*.50*k,t,q),C(w*.66*k,t+bolster,q),C(w*k,t+bolster*.8,q),C(w*k,-.07,q)])
        loft(p,R,kind,1); B=lambda a,u,d:(x+a,y+.02+u*math.cos(L)-d*math.sin(L)*0,z+.20+u*math.sin(L)+d); R=[]
        for u,k,d,b in((-.02,.86,.02,.3),(.06,.96,.0,.8),(.22,1.,-.010,1),(.40,1.,.0,1),(h*.86,.90,.012,.7),(h,.70,.02,.2)): R.append([B(-w*k,u,.085),B(-w*k,u,-.030-bolster*b),B(-w*.68*k,u,-.040-bolster*b),B(-w*.50*k,u,d-.02),B(w*.50*k,u,d-.02),B(w*.68*k,u,-.040-bolster*b),B(w*k,u,-.030-bolster*b),B(w*k,u,.085)])
        loft(p,R,kind,1)
        if head: rbox(p,B(0,h+.10,.02),(.115,.075,.040),kind,.030,rot((1,0,0),lean)); [cyl(p,B(q,h-.04,.045),B(q,h+.06,.03),.006,"chrome",6) for q in(-.05,.05)]
        if foot: rbox(p,C(0,-.12,.0),(w*.82,.05,.20),"plastic",.02); [box(p,C(q,-.19,0),(.018,.03,.26),"steel") for q in(-w*.7,w*.7)]
        if belt: q=1 if x>0 else -1; pipe(p,[B(q*w*.92,h*.98,-.01),B(q*w*.35,h*.62,-.075-bolster*.4),B(-q*w*.55,.10,-.10-bolster*.3)],.010,"belt",4,2)
    def bench_seat(s,x0,x1,y,z,kind="seat",h=.56,heads=(),lean=16,p="inside"):
        """A sofa from wall to wall."""
        y-=.10; m=(x0+x1)/2; w=(x1-x0)/2; L=math.radians(lean); U=np.linspace(-1,1,7)
        def bar(prof): loft(p,[[(m+u*w,yy,zz) for yy,zz in prof(u)] for u in U],kind,1,ends=1.)
        bar(lambda u:[(y-.09,z-.28),(y+.035+.02*u*u,z-.30),(y+.060+.02*u*u,z-.18),(y+.045,z+.10),(y+.03,z+.24),(y-.09,z+.22)]); f=lambda v,d:(y+v*math.cos(L),z+.20+v*math.sin(L)+d); bar(lambda u:[f(-.02,.09),f(-.02,-.03),f(.20,-.055-.02*u*u),f(h*.8,-.04-.02*u*u),f(h,.0),f(h*.96,.09)])
        for q in heads: rbox(p,(q,)+f(h+.075,.03),(.105,.055,.035),kind,.026,rot((1,0,0),lean))
    def helm(s,x,y,z,r=.185,tilt=26,spokes=3,kind="leather",p="swheel",col=True):
        a=math.radians(tilt); d=V3((0,math.sin(a),math.cos(a))); part(p,(x,y,z),tuple(d)); c=V3((x,y,z)); torus(p,c,r,.0155,kind,d,30,8); u=V3((1,0,0)); v=np.cross(d,u); f=lambda a_,b_,q:tuple(c+u*a_+v*b_+d*q)
        loft(p,[[f(math.cos(t)*k*.072,math.sin(t)*k*.060,q) for t in np.linspace(0,2*math.pi,9)[:-1]] for q,k in((-.045,.7),(-.02,1.),(.006,.95),(.016,.55))],"plastic",1); A_={3:(0,180,270),4:(20,160,200,340),2:(0,180)}[spokes]
        for t in A_: t=math.radians(t); e=V3((math.cos(t),math.sin(t))); n=V3((-e[1],e[0])); loft(p,[[f(*(e*q+n*w*b),h_-.012) for b,h_ in((-1,-.006),(-1,.006),(1,.006),(1,-.006))] for q,w in((.055,.022),(r*.6,.015),(r-.006,.018))],"alloy",0,fit=0)
        if col: cyl("inside",tuple(c-d*.04),tuple(c-d*.34),.030,"plastic",10); [pipe("inside",[tuple(c-d*.09),f(q*.09,.02,-.09),f(q*.17,.035,-.08)],.008,"plastic",6,2) for q in(-1,1)]
    def dash(s,W,y,z,xd=None,kind="trim",deep=.30,low=.34,screen=True,vents=True,hood=True,glove=True,flat=False):
        """Dashboard from wall to wall: soft top, a hood over the clocks, a screen, vents."""
        U=np.linspace(-1,1,9); xd=xd if xd is not None else -W*.45
        def prof(u): x=u*W; b=math.exp(-((x-xd)/.20)**2) if hood else 0; k=.05*(1-abs(u))*(0 if flat else 1); return [(x,y-low,z-deep),(x,y-.02-.02*u*u,z-deep-.06),(x,y+.050*b+.012,z-.10-k),(x,y+.048*b+.004,z+.030*b-k),(x,y-.055+.01*b,z+.012*b-k),(x,y-.17,z+.02-k),(x,y-low*.92,z-.05-k),(x,y-low,z-.16)]
        loft("inside",[prof(u) for u in U],kind,1,ends=1.); q=lambda x0,x1,y0,y1,d,k,den=1.:quad("inside",(x0,y0,z+d),(x1,y0,z+d),(x1,y1,z+d+.004),(x0,y1,z+d+.004),k,(0,.1,1),den)
        s.live=dict(clock=[xd,y-.080,z+.036,.165,.055]+([0,y-.076,z+.0155,.112,.064] if screen else [])); 
        if hood: q(xd-.165,xd+.165,y-.135,y-.025,.034,"clocks",4.)
        if screen: rbox("inside",(0,y-.075,z+.0),(.125,.075,.014),"black",.010); q(-.112,.112,y-.140,y-.012,.0155,"nav",4.); rbox("inside",(0,y-.205,z-.01),(.11,.030,.02),"plastic",.008); [lathe("inside",[(z+.012,.017),(z+.032,.015),(z+.034,.002)],"alloy",12,"z",(a,y-.205,0)) for a in(-.08,0,.08)]
        if vents: [(rbox("inside",(a,y-.075,z-.018),(.055,.030,.02),"black",.012),[box("inside",(a,y-.095+.014*i,z+.004),(.046,.0022,.006),"plastic") for i in range(4)]) for a in(-W*.86,W*.86,.20,-.20) if abs(a-xd)>.21]
        if glove: s.fills.append(None)
        # a shelf on to the glass or the bonnet and a wall down to the floor behind it: no daylight from under the dashboard
        zf=z-deep-.06; yt=y-.030; end=zf
        for t in np.arange(.03,1.3,.03):
            try: P_,N=s.at("y",0,zf-t)
            except ValueError: break
            if P_[1]<yt+.014: break
            end=zf-t
        for x in(0,W*.44,W*.88,-W*.44,-W*.88):                       # a flat nose: the wall stays behind the skin at its corners too
            for q in(.02,.14,.28,.42):
                try: end=max(end,min(zf-.002,s.at("z",x,yt-q,-1)[0][2]+.055))
                except ValueError: pass
        P_,N,ok=s.ray(np.array([[0,-3.,end]]),np.array((0,1.,0))); yb=min(P_[0][1]+.03 if ok.all() else 9,y-low-.24); w,v=W*.955,W*.88
        quad("inside",(-w,yt,zf+.03),(w,yt,zf+.03),(v,yt,end),(-v,yt,end),"black",(0,1,0),.6); quad("inside",(-v,yt,end),(v,yt,end),(v,yb,end),(-v,yb,end),"black",(0,0,1),.5)
        for q_ in(-1,1): quad("inside",(q_*w,yt,zf+.03),(q_*v,yt,end),(q_*v,yb,end),(q_*w,yb,zf+.03),"black",(-q_,0,0),.5); quad("inside",(q_*w,y-low,zf+.03),(q_*w,y-low,z+.10),(q_*w,yb,z+.10),(q_*w,yb,zf+.03),"black",(-q_,0,0),.5)
        quad("inside",(-v,yb+.012,end),(v,yb+.012,end),(w,yb+.012,z+.42),(-w,yb+.012,z+.42),"black",(0,1,0),.5)
    def console(s,y0,y1,z0,z1,w=.10,lever=True,kind="trim",brake=True):
        """Between the seats: tray, gear lever, arm rest."""
        loft("inside",[[(-w*k,y0,z),(-w*k,h,z),(-w*.7*k,h+.014,z),(w*.7*k,h+.014,z),(w*k,h,z),(w*k,y0,z)] for z,h,k in((z0,y1-.02,.9),(z0+.08,y1,1),((z0+z1)/2,y1-.01,1),(z1-.16,y1+.03,1),(z1,y1+.03,.95))],kind,1,ends=1.); zz=(z0*.55+z1*.45); rbox("inside",(0,y1+.012,z0+.10),(w*.6,.006,.06),"black",.004)
        if lever: loft("inside",[[(math.cos(t)*r,y1+h,zz+math.sin(t)*r) for t in np.linspace(0,2*math.pi,9)[:-1]] for h,r in((.0,.050),(.03,.036),(.07,.016))],"leather",1); cyl("inside",(0,y1+.05,zz),(0,y1+.13,zz+.01),.007,"chrome",7); rbox("inside",(0,y1+.155,zz+.012),(.020,.026,.022),"leather",.016,None,1)
        if brake: cyl("inside",(.05,y1+.02,zz+.20),(.05,y1+.075,zz+.02),.011,"plastic",7)
    def card(s,p,sg,z0,z1,y0,y1,off=.045,kind="trim",rest=True,belt=None):
        """The inner side of a door."""
        U,V_=np.linspace(z0,z1,7),np.linspace(0,1,6); g=[]; 
        for v in V_: P_,N=s.on("x",[(z,y0+((belt(z) if belt else y1)-y0)*v) for z in U],sg); P_=P_.copy(); P_[:,0]-=sg*(off+.02*math.sin(v*math.pi)); g.append(P_)
        n=np.broadcast_to(V3((-sg,.05,0)),(len(V_),len(U),3)); emit(p,g,n,kind)
        if rest: a=g[3][2]*.5+g[3][5]*.5; m=(z0+z1)/2; rbox(p,(a[0]-sg*.030,a[1]-.02,m+.02),(.035,.022,(z1-z0)*.30),kind,.016,None,1); rbox(p,(a[0]-sg*.030,a[1]+.004,m-(z1-z0)*.16),(.022,.004,.045),"black",.003); rbox(p,(g[4][2][0]-sg*.012,g[4][2][1],g[4][2][2]),(.008,.010,.045),"chrome",.006); rbox(p,(g[1][3][0]-sg*.025,g[1][3][1]+.02,m),(.026,.05,(z1-z0)*.30),kind,.016)
    def pedals(s,x,y,z,n=3): [(rbox("inside",(x+d,y,z),(.032 if i<2 else .024,.028,.007),"rubber",.006,rot((1,0,0),-35)),cyl("inside",(x+d,y+.02,z-.01),(x+d,y+.20,z-.10),.008,"steel",6)) for i,d in enumerate((-.10,-.01,.09)[3-n:])]
    def planks(s,W,y,z0,z1,kind="carpet",under=True,box="trim"):
        """The floor; where the wheels are it gets narrow and climbs over them."""
        w=s.__dict__.get("archin",9.); t=s.R+s.up+s.__dict__.get("archr",0)+.014; r=s.__dict__.get("archr",0)+.016; B=sorted((max(z0,a-r),min(z1,a+r)) for a in s.axles if w<W and t>y+.02 and a+r>z0 and a-r<z1); L=[]; z=z0
        for a,b in B: L+=[(z,a,W),(a,b,w)]; z=b
        L.append((z,z1,W))
        for a,b,q in L:
            if b-a<.005: continue
            quad("inside",(-q,y,a),(q,y,a),(q,y,b),(-q,y,b),kind,(0,1,0))
            if under: quad("inside",(-q,y-.03,a),(q,y-.03,a),(q,y-.03,b),(-q,y-.03,b),"under",(0,-1,0))
        for a,b in B:
            for g in(-1,1): quad("inside",(g*w,y,a),(g*w,y,b),(g*w,t,b),(g*w,t,a),box,(-g,0,0)); quad("inside",(g*w,t,a),(g*w,t,b),(g*W,t,b),(g*W,t,a),box,(0,1,0)); [quad("inside",(g*w,y,z),(g*W,y,z),(g*W,t,z),(g*w,t,z),box,(0,0,o)) for z,o in((a,-1),(b,1)) if z0<z<z1]
    # ------------------------------------------------------------------ under the car
    def chassis(s,z0,z1,w=.42,y=None,pipe_=True,pipe_x=.36,pipe_z=None):
        y=y or s.R+.06; [rbox("body",(sg*w,y-.03,(z0+z1)/2),(.04,.045,(z1-z0)/2),"under",.012) for sg in(-1,1)]
        for a in s.axles:
            cyl("body",(-s.tx+s.tw,s.R,a),(s.tx-s.tw,s.R,a),.030,"steel",8); rbox("body",(.04,s.R,a),(.13,.10,.13),"under",.05)
            for sg in(-1,1): cyl("body",(sg*(s.tx-s.tw-.06),s.R-.05,a),(sg*(s.tx-s.tw-.13),s.R+.34,a+.03),.030,"steel",8); torus("body",(sg*(s.tx-s.tw-.09),s.R+.16,a+.015),.045,.010,"steel",(0,1,0),14,5); lathe("body",[(sg*(s.tx-s.tw*.42),s.R*.42),(sg*(s.tx-s.tw*.30),s.R*.42),(sg*(s.tx-s.tw*.30),.03)],"disc",22,"x",(0,s.R,a),(sg,0,0)); rbox("body",(sg*(s.tx-s.tw*.36),s.R+.01,a+(.30 if a<0 else -.30)*s.R),(s.tw*.14,s.R*.17,s.R*.10),"caliper",.012)
        if pipe_: z=pipe_z or z1+.10; pipe("body",[(.10,y-.05,s.axles[0]+.2),(.12,y-.09,0),(pipe_x*.6,y-.07,s.axles[-1]-.35),(pipe_x,y-.08,z-.35)],.026,"steel",7,3); rbox("body",(pipe_x,y-.08,z-.42),(.10,.075,.20),"steel",.05)
    def tips(s,x,y,z,r=.034,n=1,both=True,kind="chrome",oval=1.):
        for sg in((-1,1) if both else (1,)):
            for i in range(n): c=(sg*(x+i*r*2.5),y,0); lathe("body",[(z-.14,r*.9),(z,r),(z+.004,r*.94),(z-.05,r*.84),(z-.12,.002)],kind,18,"z",c); lathe("body",[(z-.045,r*.84),(z-.05,.002)],"soot",16,"z",c,(0,0,1))
    def whip2(s,ax,x,z,h=.30,lean=.10): P_,N=s.at("y",x,z); part("whip"); lathe("whip",[(0,.022),(.012,.022),(.03,.010),(.05,.006)],"black",12,"y",tuple(P_)); cyl("whip",tuple(P_+V3((0,.04,.005))),tuple(P_+V3((0,h,lean))),.0035,"black",5,r2=.002)
    def fin(s,x,z,l=.10,kind="paint"): P_,N=s.at("y",x,z); loft("body",[[(x+a*k,P_[1]+b*h,z+q) for a,b in((-.022,-.1),(-.010,.8),(0,1),(.010,.8),(.022,-.1),(0,-.1))] for q,k,h in((-l,.2,.002),(-l*.5,1,.018),(l*.35,.9,.055),(l*.8,.3,.052),(l*.95,.15,.01))],kind,1)
# ======================================================================= wheels
def alloy(R,w,rim=.68,style="y5",tread="road",p="wheel",bolts=5,col="alloy",ring=None,dish=.25):
    """One wheel round the origin, outer side +X: tyre with a bulging wall, rim, spokes."""
    if p not in M.PARTS: part(p)
    r=R*rim; S=[(-w*.80,r*.98),(-w*.98,r*1.03),(-w*1.04,(r+R)*.5),(-w*1.0,R*.93),(-w*.90,R*.978),(-w*.72,R)]; T_=S+[(-w*.36,R*1.004),(0,R*1.006),(w*.36,R*1.004)]+[(-a,b) for a,b in S[::-1]]; n=36
    f=lambda o,q,t:(o,math.sin(t)*q,math.cos(t)*q); TT=np.linspace(0,2*math.pi,n+1); Pr=np.array(T_); d=unit(np.gradient(Pr,axis=0)); nr=np.stack([-d[:,1],d[:,0]],1); nr*=np.sign((nr[:,1]).sum())
    a,b=5,len(T_)-6
    for i0,i1,k,dn in((0,a+1,"wall",1.2),(a,b+1,tread,1.),(b,len(T_),"wall",1.2)): emit(p,[[f(o,q,t) for t in TT] for o,q in T_[i0:i1]],[[(m[0],math.sin(t)*m[1],math.cos(t)*m[1]) for t in TT] for m in nr[i0:i1]],k,dn)
    lip=[(w*.78,r*1.0),(w*.86,r*.985),(w*.84,r*.955),(w*.70,r*.93),(w*.10,r*.86),(-w*.55,r*.84)]; lathe(p,lip,col,n,"x",(0,0,0),"in"); lathe(p,[(-w*.80,r*.99),(-w*.55,r*.84)],col,n,"x",(0,0,0),"in"); lathe(p,[(-w*.30,r*.84),(-w*.32,.002)],"disc" if style!="steel" else "steelrim",26,"x",(0,0,0),(1,0,0))
    if ring: lathe(p,[(w*.862,r*.985),(w*.842,r*.955)],ring,n,"x",(0,0,0),(1,0,0))
    h=w*(.62-dish*.4); q=r*.17
    def spoke(t,w0,w1,h0,h1,r0,r1,k=col,th=.13,bend=0.):
        c,s_=math.cos(t),math.sin(t); g=lambda rr,b,o:(o,s_*rr+c*b,c*rr-s_*b); rows=[]
        for u in(0,.35,.72,1.): rr=r0+(r1-r0)*u; ww=(w0+(w1-w0)*u)*r; hh=h0+(h1-h0)*u; o=bend*math.sin(u*math.pi)*r; rows.append([g(rr,-ww+o,hh-th*w),g(rr,-ww*.94+o,hh-.012*w*4),g(rr,-ww*.62+o,hh),g(rr,ww*.62+o,hh),g(rr,ww*.94+o,hh-.012*w*4),g(rr,ww+o,hh-th*w)])
        loft(p,rows,k,0,caps=(0,0),fit=0)
    A_=lambda m,o=0:[2*math.pi*(i+o)/m for i in range(m)]
    if style=="y5":
        for t in A_(5): spoke(t,.15,.105,h,w*.52,q*.8,r*.62); [spoke(t+e*.17,.066,.052,w*.52,w*.78,r*.56,r*.95) for e in(-1,1)]
    elif style=="s10": [spoke(t+e*.085,.045,.040,h,w*.80,q*.8,r*.95) for t in A_(5) for e in(-1,1)]
    elif style=="s5": [spoke(t,.17,.12,h,w*.78,q*.8,r*.95) for t in A_(5)]
    elif style=="s6": [spoke(t,.13,.10,h,w*.76,q*.8,r*.95) for t in A_(6)]
    elif style=="multi": [spoke(t,.034,.026,h,w*.80,q*.8,r*.95) for t in A_(14)]
    elif style=="turbine": [spoke(t,.05,.055,h,w*.80,q*.8,r*.95,bend=.10) for t in A_(12)]
    elif style in("steel","cap"):
        k="steelrim" if style=="steel" else "alloy"; lathe(p,[(w*.30,r*.88),(w*.12,r*.72),(w*.42,r*.52),(w*.48,r*.40),(w*.38,r*.24),(w*.38,.002)] if style=="steel" else [(w*.70,r*.93),(w*.80,r*.80),(w*.82,r*.55),(w*.72,r*.30),(w*.74,.002)],k,n,"x",(0,0,0),(1,0,0))
        for t in A_(8 if style=="steel" else 10):
            for j in(0,): c=(w*(.20 if style=="steel" else .815),math.sin(t)*r*.62,math.cos(t)*r*.62); lathe(p,[(c[0]+w*.02,r*.070),(c[0]+w*.021,.002)],"black",10,"x",(0,c[1],c[2]),(1,0,0))
    if style not in("cap",):
        lathe(p,[(h-.10*w,q*1.25),(h+.02*w,q*1.18),(h+.05*w,q*.95),(h+.02*w,q*.72)],col if style!="steel" else "steelrim",20,"x",(0,0,0),(1,0,0)); lathe(p,[(h+.02*w,q*.62),(h+.09*w,q*.58),(h+.11*w,q*.40),(h+.11*w,.002)],"cap",18,"x",(0,0,0),(1,0,0))
        for t in A_(bolts,.5): c=(math.sin(t)*q*.98,math.cos(t)*q*.98); lathe(p,[(h+.01*w,q*.15),(h+.10*w,q*.14),(h+.11*w,.002)],"chrome",6,"x",(0,c[0],c[1]),(1,0,0))
    lathe(p,[(-w*.76,r*.95),(-w*.70,.002)],"under",18,"x",(0,0,0),(-1,0,0))
# ======================================================================= paint
KIND=dict(lining=(172,168,160),clear=(206,216,224),clearred=(200,40,36),rubber=(22,23,24),black=(26,27,29),plastic=(38,40,43),chrome=(196,200,204),alloy=(176,180,184),steel=(112,116,120),steelrim=(58,60,64),disc=(150,150,148),caliper=(168,40,34),soot=(12,12,12),under=(30,30,31),well=(20,20,21),trim=(48,49,52),seat=(58,60,64),leather=(34,32,32),carpet=(34,34,36),liner=(196,192,184),belt=(26,26,28),
 mirror=(150,168,182),glass=(34,44,50),cap=(60,62,66),wall=(28,28,29),road=(33,33,34),mud=(36,35,33),lampback=(150,154,158),lens=(214,222,228),reflect=(206,210,214),led=(250,252,255),lamp=(250,248,236),redlamp=(208,24,20),redback=(120,14,14),amber=(232,132,24),brass=(186,148,70),wood=(112,78,48),cloth=(70,72,76),paint2=(230,230,226),number=(236,236,232),clocks=(16,18,20),nav=(18,24,32),grey=(110,114,118),white=(228,230,228),orange=(214,96,30),blue=(40,90,190),bluebeam=(60,120,255),redbeam=(255,52,40),yellow=(230,180,40),sign=(250,206,40),canvas=(84,84,60),crate=(92,96,66),carbon=(40,42,46),gold=(190,150,70),net=(60,66,60))
def env(N):
    """What a polished surface shows: a bright sky above, a dark road below, a sharp line between them."""
    y=N[...,1]; sky=np.array((196,214,236.))+(np.array((250,252,255.))-np.array((196,214,236.)))*np.clip(1-y*1.4,0,1)[...,None]; gr=np.array((58,56,54.))+np.array((60,56,50.))*np.clip(1+y*2.2,0,1)[...,None]*.5; t=np.clip((y-.0)*9+.5,0,1)[...,None]; return gr*(1-t)+sky*t
def _dist(X,Y,L,w):
    """Distance of every texel to a broken line."""
    d=np.full(X.shape,9.)
    for (x0,y0),(x1,y1) in zip(L[:-1],L[1:]):
        if X.min()>max(x0,x1)+w*4 or X.max()<min(x0,x1)-w*4 or Y.min()>max(y0,y1)+w*4 or Y.max()<min(y0,y1)-w*4: continue
        dx,dy=x1-x0,y1-y0; q=dx*dx+dy*dy; t=np.clip(((X-x0)*dx+(Y-y0)*dy)/max(q,1e-12),0,1); d=np.minimum(d,np.hypot(X-x0-dx*t,Y-y0-dy*t))
    return d
def _txt(text,h=64,col=(20,24,40)):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); b=f.getbbox(text); im=Image.new("L",(b[2]-b[0]+4,b[3]-b[1]+4),0); ImageDraw.Draw(im).text((2-b[0],2-b[1]),text,fill=255,font=f); return np.array(im,float)/255
def painter(s,base=(40,70,140),two=None,metal=.5,number="М 001 ОН",over=None,kinds={},marks=(),seams=(),matt=0.,signs={}):
    """base: colour of the body; two(X,Y,Z,N,part) -> colours or None; marks: (axis, side, text or picture, x, y, height, colour)."""
    C={**KIND,**kinds}; base=np.array(base,float)
    # words are drawn by pixel.py in letters of whole pixels, here they only are written down
    s.words=dict(number=number,signs=signs,marks=[dict(t=t,i=AX[a][0],j=AX[a][1],n="xyz".index(a),sg=sg,x=x0,y=y0,h=abs(h),turn=h<0,fl=(-1 if a in("x","z") and sg<0 else 1)*(-1 if a=="x" else 1),up=1 if a!="y" else -1,col=list(col)) for a,sg,t,x0,y0,h,col in marks if isinstance(t,str)]); marks=[m for m in marks if not isinstance(m[2],str)]
    def f(g,k,X,Y,Z,ax,Ny,U,V,px):
        N=g.get("_n"); r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); sh=X.shape
        if N is None: N=np.stack([np.zeros_like(Ny),Ny,np.zeros_like(Ny)],-1)
        N=unit(N)
        if k in("paint","paint2"):
            c=np.ones(sh+(3,))*(base if k=="paint" else np.array(C["paint2"],float))
            if two is not None:
                t=two(X,Y,Z,N,g["part"],k)
                if t is not None: c=np.asarray(t,float)*np.ones(sh+(3,))
            for a,sg,im,x0,y0,h,col in marks:
                i,j=AX[a]; Q=(X,Y,Z); u,v=Q[i],Q[j]; n=N[...,{"x":0,"y":1,"z":2}[a]]
                m=(n*sg>.25) if sg else np.abs(n)>.25
                if not m.any(): continue
                im_=_txt(im) if isinstance(im,str) else im; w=h*im_.shape[1]/im_.shape[0]; fl=-1 if a in("x","z") and sg<0 else 1
                if a=="x": fl=-fl
                a_=(u-x0)*fl/w+.5; b_=.5-(v-y0)/h*(1 if a!="y" else -1); m&=(a_>0)&(a_<1)&(b_>0)&(b_<1)
                if m.any(): t=np.zeros(sh); t[m]=im_[np.clip((b_[m]*im_.shape[0]).astype(int),0,im_.shape[0]-1),np.clip((a_[m]*im_.shape[1]).astype(int),0,im_.shape[1]-1)]; c=c*(1-t[...,None])+np.array(col,float)*t[...,None]
            ny=N[...,1]; e=env(N); c=c*(.97+.03*np.clip(ny,-1,1)[...,None])
            for a,sg,L,w in s.lines:
                n=N[...,{"x":0,"y":1,"z":2}[a]]; i,j=AX[a]; Q=(X,Y,Z); m=(n*sg>.22) if sg else np.abs(n)>.22
                if not m.any(): continue
                d=_dist(Q[i],Q[j],L,w); t=np.where(m,np.clip((w*.62+px*.7-d)/(2*px),0,1),0); hl=np.where(m,np.clip((w*2.1+px-d)/(2*px),0,1),0)*(1-t); c=c*(1-.74*t[...,None]); c=c*(1+.07*hl[...,None])
            for q in s.fills:
                if q is None: continue
                a,sg,(x0,y0),(rx,ry),col=q; n=N[...,{"x":0,"y":1,"z":2}[a]]; i,j=AX[a]; Q=(X,Y,Z); d=((np.abs(Q[i]-x0)/rx)**3+(np.abs(Q[j]-y0)/ry)**3)**(1/3); t=np.where(n*sg>.2,np.clip((1.05-d)*6,0,1),0)[...,None]; c=c*(1-t)+c*np.array(col)*t
            if over: c=over(c,g,k,X,Y,Z,N,U,V,px)
            return c+r.normal(0,.7,sh)[...,None]
        c=np.ones(sh+(3,))*np.array(C.get(k,FLAT.get(k,(90,90,90))),float); w_,h_=g["w"],g["h"]
        if k in("chrome","mirror","reflect","alloy","cap","gold","lampback"): c=c*(.97+.03*N[...,1:2])
        elif k=="clear": c=c*.7+env(N)*.3
        elif k=="glass": y=N[...,1]; e=env(N); c=c*.55+e*.34
        elif k in("rubber","black","plastic","trim","under","well","caliper","grey","white","orange","blue","yellow","crate","steel","steelrim","belt"): c=c*(.92+.10*N[...,1:2])*(1+.03*np.sin(U*w_*900)*np.sin(V*h_*900))[...,None]
        elif k in("seat","cloth","leather"):
            y=N[...,1:2]; c=c*(.92+.14*np.clip(y,0,1)); sx=np.abs((X*11)%1-.5)<.045 if k!="leather" else None
            if k=="cloth": c=c*(1+.10*np.sign(np.sin(X*700)*np.sin((Y+Z)*700)))[...,None]
            else: c=c*(1+.05*noise3_(X*90,Y*90,Z*90))[...,None]
            if sx is not None: st=np.abs(((X+.5)*8.5)%1-.5)>.47; c=np.where((st&(np.abs(N[...,0])<.5))[...,None],c*.72,c)
        elif k=="lining":
            for z0,z1,b_,li,da in s.lin: m=(Z>=z0-.05)&(Z<=z1+.05); u=np.clip((Y-b_)/.006+.5,0,1)[...,None]; c=np.where(m[...,None],np.array(da,float)*(1-u)+np.array(li,float)*u,c)
            c=c*(1+.05*np.sign(np.sin(X*420)*np.sin((Y+Z)*420)))[...,None]*(.94+.06*N[...,1:2])
        elif k=="carpet": c=c*(1+.16*r.normal(0,1,sh))[...,None]
        elif k=="disc": q=np.hypot(Y-g["G"][...,1].mean() if g["part"]!="wheel" else Y,Z-g["G"][...,2].mean() if g["part"]!="wheel" else Z); c=c*(.86+.10*np.sin(q*900))[...,None]; c=c*(1-.55*((np.sin(np.arctan2(Y,Z)*18+q*60)>.93)))[...,None]
        elif k=="wall":
            q=np.hypot(Y,Z); t=(q-q.min())/max(1e-6,q.max()-q.min()); c=c*(.92+.16*np.exp(-((t-.18)/.05)**2)+.10*np.exp(-((t-.80)/.05)**2))[...,None]; a=np.arctan2(Y,Z); im=_TYRE; u=((a/(2*math.pi))*3)%1; v=(t-.36)/.26; m=(v>0)&(v<1)&(u<.62); x=np.clip((u/.62*im.shape[1]).astype(int),0,im.shape[1]-1); yy=np.clip(((1-v)*im.shape[0]).astype(int),0,im.shape[0]-1); c=np.where((m&(im[yy,x]>.5))[...,None],c*1.75,c); c=np.where(((t>.86)&(np.sin(a*90)>.2))[...,None],c*.72,c)
        elif k in("road","mud"):
            a=np.arctan2(Y,Z); w=np.abs(X)/max(1e-6,np.abs(g["G"][...,0]).max()); g1=(np.abs(w-.30)<.05)|(np.abs(w-.70)<.045) if k=="road" else np.zeros(sh,bool); sp=np.abs(((a*(38 if k=="road" else 13)+w*(5 if k=="road" else 2.2)*np.sign(X+1e-9))/(2*math.pi)*2*math.pi/1.)%1-.5)>(.40 if k=="road" else .30); c=np.where((g1|(sp&(w>.34)))[...,None],c*.42,c*1.05)
        elif k=="number":
            c=c*1.; im=_txt(number,96); a=(X-X.min())/max(1e-6,np.ptp(X)); b=(Y-Y.min())/max(1e-6,np.ptp(Y)); fl=N[...,2].mean()>0; a=a if fl else 1-a; e=(a<.012)|(a>.988)|(b<.06)|(b>.94); u=(a-.06)/.66; v=1-(b-.16)/.68; m=(u>0)&(u<1)&(v>0)&(v<1); t=np.zeros(sh); t[m]=im[np.clip((v[m]*im.shape[0]).astype(int),0,im.shape[0]-1),np.clip((u[m]*im.shape[1]).astype(int),0,im.shape[1]-1)]; c=c*(1-t[...,None])+np.array((22,24,30.))*t[...,None]; im=_txt("77",80); u=(a-.79)/.15; v=1-(b-.40)/.46; m=(u>0)&(u<1)&(v>0)&(v<1); t=np.zeros(sh); t[m]=im[np.clip((v[m]*im.shape[0]).astype(int),0,im.shape[0]-1),np.clip((u[m]*im.shape[1]).astype(int),0,im.shape[1]-1)]; c=c*(1-t[...,None])+np.array((22,24,30.))*t[...,None]; c=np.where((e|(np.abs(a-.755)<.006))[...,None],np.array((26,28,34.)),c); fl_=(a>.80)&(a<.93)&(b>.14)&(b<.32); q=((b-.14)/.18*3).astype(int); c=np.where(fl_[...,None],np.where((q==2)[...,None],np.array((236,236,236.)),np.where((q==1)[...,None],np.array((40,70,170.)),np.array((200,36,36.)))),c)
        elif k=="clocks":
            a=(X-X.min())/max(1e-6,np.ptp(X)); b=(Y-Y.min())/max(1e-6,np.ptp(Y)); asp=np.ptp(X)/max(1e-6,np.ptp(Y))
            for x0,frac in((.24,.62),(.76,.35)):
                u=(a-x0)*asp; v=b-.50; q=np.hypot(u,v); t=np.arctan2(u,v); ring=np.abs(q-.42)<.018; tick=(q>.33)&(q<.41)&(np.abs((t*8/math.pi)%1-.5)>.42)&(np.abs(t)<2.4); nd=(q<.36)&(np.abs(np.arctan2(np.sin(t-(frac*4.6-2.3)),np.cos(t-(frac*4.6-2.3))))*q<.014); c=np.where(ring[...,None],np.array((120,150,170.)),c); c=np.where(tick[...,None],np.array((226,232,236.)),c); c=np.where(nd[...,None],np.array((236,60,36.)),c)
            m=(np.abs(a-.5)<.085)&(np.abs(b-.5)<.34); c=np.where(m[...,None],np.array((26,60,80.))+np.array((60,120,140.))*((np.sin(b*60)>.55)&(np.abs(a-.5)<.06))[...,None],c)
        elif k=="nav":
            a=(X-X.min())/max(1e-6,np.ptp(X)); b=(Y-Y.min())/max(1e-6,np.ptp(Y)); c=np.array((30,44,56.))+np.array((10,16,18.))*b[...,None]; rd=(np.abs(a-.35-.18*np.sin(b*5))<.022)|(np.abs(b-.42-.10*np.sin(a*7))<.022)|(np.abs(a-.78)<.012)|(np.abs(b-.80)<.012); c=np.where(rd[...,None],np.array((150,164,176.)),c); c=np.where((np.abs(a-.35-.18*np.sin(b*5))<.010)[...,None]&(b<.6)[...,None],np.array((60,150,250.)),c); c=np.where((np.hypot((a-.36-.18*math.sin(3.0))*1.7,b-.6)<.05)[...,None],np.array((250,190,50.)),c); c=np.where((b<.10)[...,None],np.array((18,22,28.)),c)
        elif k in("redlamp","redback","amber","lens"): c=c*(.80+.34*((np.sin(U*w_*420)>0)^(np.sin(V*h_*420)>0)))[...,None]
        elif k=="carbon": c=c*(1+.22*np.sign(np.sin((X+Y)*260)*np.sin((Z-Y)*260)))[...,None]
        elif k=="wood": c=c*(1+.14*np.sin(X*160+5*np.sin(Z*3)))[...,None]
        if over: c=over(c,g,k,X,Y,Z,N,U,V,px)
        return c+r.normal(0,1.0,sh)[...,None]
    return f
def noise3_(x,y,z): return np.sin(x*1.7+np.sin(y*2.1))*np.sin(y*1.3+np.sin(z*1.9))*np.sin(z*1.5+np.sin(x*2.3))
_TYRE=_txt("MONOLITH  RT 55",48)
# ======================================================================= the last station of the line
def _prism(poly):
    P_=np.array(poly,float); c=P_.mean(0); L=[]
    for a,b in zip(P_,np.roll(P_,-1,0)):
        n=np.array((b[1]-a[1],-(b[0]-a[0]))); l=np.linalg.norm(n)
        if l<1e-7: continue
        n/=l; d=-(n@a); s=1 if n@c+d<0 else -1; L.append((n*s,d*s))
    return L
def _split(q,L,i,j):
    """A polygon against a convex outline -> what is inside, [what is outside]."""
    out=[]
    for n,d in L:
        e=q[:,i]*n[0]+q[:,j]*n[1]+d
        if (e<=1e-6).all(): continue
        if (e>=-1e-6).all(): out.append(q); return None,out
        I,X=[],[]; k=len(q)
        for a in range(k):
            b=(a+1)%k; (X if e[a]>0 else I).append(q[a])
            if (e[a]>0)!=(e[b]>0): m=q[a]+(q[b]-q[a])*(e[a]/(e[a]-e[b])); I.append(m); X.append(m)
        if len(X)>2: out.append(np.array(X))
        q=np.array(I)
        if len(q)<3: return None,out
    return q,out
def rework(key,s):
    """Cuts the openings into the written mesh and hands the doors over to parts of their own."""
    path=os.path.join(M.A,"meshes/%s.obj"%key); V=[];T=[];N=[];G={};g="mesh"
    for l in open(path):
        if l[:2]=="v ": V.append(l[2:].split())
        elif l[:3]=="vt ": T.append(l[3:].split())
        elif l[:3]=="vn ": N.append(l[3:].split())
        elif l[:2]=="g ": g=l[2:].strip()
        elif l[:2]=="f ": G.setdefault(g,[]).append([[int(a)-1 for a in q.split("/")] for q in l[2:].split()])
    V,T,N=[np.array(q,float) for q in(V,T,N)]; R={g:[np.concatenate([V[[q[0] for q in f]],T[[q[1] for q in f]],N[[q[2] for q in f]]],1) for f in L] for g,L in G.items()}; skin={id(q) for q in ()}; shell=s.__dict__.get("shellparts",("body",))
    lins=s.__dict__.get("linkeys") or ()
    def each(ax,sg,poly,only,act,rng=None):
        L=_prism(poly); i,j={"x":(2,1),"y":(0,2),"z":(0,1)}[ax]; k={"x":0,"y":1,"z":2}[ax]; P_=np.array(poly); lo,hi=P_.min(0),P_.max(0)
        for p in tuple(only)+(("inside",) if lins and "body" in only else ()):
            if p not in R: continue
            keep=[]
            for q in R[p]:
                li=bool(lins) and s.islin(q)
                if p=="inside" and not li: keep.append(q); continue
                if q[:,i].max()<lo[0] or q[:,i].min()>hi[0] or q[:,j].max()<lo[1] or q[:,j].min()>hi[1] or (q[:,5+k].mean()*(-sg if li else sg)<.08) or not s.isskin(q) or (rng and not rng[0]<=q[:,k].mean()<=rng[1]) or (ax=="x" and q[:,0].mean()*sg<0): keep.append(q); continue
                a,b=_split(q,L,i,j); keep+=b
                if a is not None: act(a)
            R[p]=keep
    for ax,sg,poly,only,rng in s.cuts: each(ax,sg,poly,only,lambda a:None,rng)
    for ax,sg,poly,p,only in s.moves: each(ax,sg,poly,only,lambda a:R.setdefault(p,[]).append(a))
    vs=[];ix={};F_={}
    for g,L in R.items():
        for q in L:
            m=len(q); tris=[q] if m==4 else [np.stack([q[0],q[i],q[i+1],q[min(i+2,m-1)]]) for i in range(1,m-1,2)]
            for t in tris:
                r=[]
                for v in t:
                    k=tuple(np.round(v,5))
                    if k not in ix: ix[k]=len(vs)+1; vs.append(v)
                    r.append(ix[k])
                if len(set(r))>2: F_.setdefault(g,[]).append(r)
    with open(path,"w") as o:
        o.write("# MONOLITH ARSENAL\n"); vs=np.array(vs); o.write("".join("v %.4f %.4f %.4f\n"%tuple(v[:3]) for v in vs)+"".join("vt %.5f %.5f\n"%tuple(v[3:5]) for v in vs)+"".join("vn %.4f %.4f %.4f\n"%tuple(v[5:]) for v in vs))
        for g,L in F_.items(): o.write("g %s\n"%g+"".join("f "+" ".join("%d/%d/%d"%(k,k,k) for k in r)+"\n" for r in L))
    json.dump({"parts":{p:M.PARTS[p.split("@")[0]] for p in F_}},open(os.path.join(M.A,"meshes/%s_parts.json"%key),"w"),indent=1); print(key,"faces",sum(map(len,F_.values())),"parts",len(F_))
def _isskin(s,q):
    """Only what the shell itself is made of may be cut: its texture lies in known places."""
    u,v=q[:,3].mean(),q[:,4].mean(); x,y=u*M.TEX,(1-v)*M.TEX; return s._map[int(np.clip(y,0,M.TEX-1)),int(np.clip(x,0,M.TEX-1))]
Auto.isskin=_isskin
def _islin(s,q): u,v=q[:,3].mean(),q[:,4].mean(); x,y=u*M.TEX,(1-v)*M.TEX; return s._lmap[int(np.clip(y,0,M.TEX-1)),int(np.clip(x,0,M.TEX-1))]
Auto.islin=_islin
def finish(key,s,paint,alpha=118,tex=2048,kmax=8.,skinkinds=("paint","paint2"),style=None):
    """Paint, write, cut, age."""
    M.TEX=tex; M.DEN=44.; raw=os.environ.get("RAW","/tmp/raw"); os.makedirs(raw,exist_ok=True); n=[id(g["G"]) for g in M.GRIDS]; shell=set()
    for o in s.skins:
        for t,P_,N in o: shell.add((round(float(P_.sum()),5),P_.shape[0]))
    M.finish(key,paint,alpha,kmax=kmax); s._map=np.zeros((tex,tex),bool); s._lmap=np.zeros((tex,tex),bool); lk=s.__dict__.get("linkeys") or (); L=[]
    for g,(x,y,w,h,rot_) in zip(M.GRIDS,[M.PL[i] for i in range(len(M.GRIDS))]):
        L.append((x,y,w,h,g["kind"]))
        if "NF" in g and (round(float(g["G"].sum()),5),g["G"].shape[0]) in shell: s._map[max(0,y-2):y+h+2,max(0,x-2):x+w+2]=True
        if lk and (round(float(g["G"].sum()),5),g["G"].shape[0]) in lk: s._map[max(0,y-2):y+h+2,max(0,x-2):x+w+2]=True; s._lmap[max(0,y-2):y+h+2,max(0,x-2):x+w+2]=True
    json.dump(L,open(raw+"/%s.json"%key,"w")); json.dump(s.__dict__.get("words") or {},open(raw+"/%s.words.json"%key,"w"),ensure_ascii=False); rework(key,s); p=raw+"/%s.npy"%key
    if os.path.exists(p): os.remove(p)
    if style: import h_bake; h_bake.bake(key,style)
