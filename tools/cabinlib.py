# -*- coding: utf-8 -*-
"""Kit for cabins: seats, sticks, dashboards, switches, straps. Metres, in the vehicle's own model space: nose -Z, right +X, up +Y.
A cabin is written as cabins/<key>.bin (quads with texture, normal and baked shade) and cabins/<key>.json (hinges, crew, live screens and needles)."""
import json,math,os,struct,ctypes
import numpy as np
import cabinatlas as CA
from preview_cabin import L as CL,fp,write_cabin
A=CA.A; _,UV,ITEMS=CA.pack(False) if not os.path.exists("/tmp/cab/atlas.json") else (None,None,None)
if UV is None: _j=json.load(open("/tmp/cab/atlas.json")); UV,ITEMS=_j["uv"],_j["items"]
TW,TH=CA.N,CA.NH; V=lambda *a:np.array(a,float); PPM=512.          # texture pixels to a metre
def nz(v): v=np.asarray(v,float); return v/(np.linalg.norm(v)+1e-12)
def rot(ax,deg):
    x,y,z=nz(ax); a=math.radians(deg); c,s=math.cos(a),math.sin(a); C=1-c
    return np.array([[c+x*x*C,x*y*C-z*s,x*z*C+y*s],[y*x*C+z*s,c+y*y*C,y*z*C-x*s],[z*x*C-y*s,z*y*C+x*s,c+z*z*C]])
class F:
    """A place with directions: r right, u up, n towards the viewer."""
    def __init__(f,o,r=(1,0,0),u=(0,1,0)): f.o=np.array(o,float); f.r=nz(r); f.n=nz(np.cross(f.r,nz(u))); f.u=np.cross(f.n,f.r)
    def at(f,x,y,z=0.): return f.o+f.r*x+f.u*y+f.n*z
    def sub(f,x,y,z=0.,tilt=0.,turn=0.):
        M=rot(f.r,tilt)@rot(f.u,turn); g=F(f.at(x,y,z)); g.r,g.u,g.n=M@f.r,M@f.u,M@f.n; return g
    @property
    def R(f): return np.stack([f.r,f.u,f.n],1)
def tilted(o,back=0.,turn=0.):
    """Facing backwards along +Z (towards the crew); back: top leans away from the crew, degrees."""
    M=rot((0,1,0),turn)@rot((1,0,0),-back); g=F(o); g.r,g.u,g.n=M@V(1,0,0),M@V(0,1,0),M@V(0,0,1); return g
def under(y,x,z0,z1,mat): return ((-x,y,z1),(-x,y,z0),(x,y,z0),(x,y,z1),mat,(0,1,0))
# where a floor ended short of the wall, or a roof short of what stands behind it, one saw the road and the sky: a sheet a finger's breadth behind closes it
FILL=dict(tigr=[under(.748,1.10,1.05,2.64,"grey")],baton=[under(.668,.95,.66,2.12,"carpb")],humvee=[under(.610,.72,1.18,2.34,"dark")],marshrut=[under(.708,1.27,-5.0,4.9,"grey")],sanitar=[under(.955,.95,2.25,2.95,"grey")],vihr=[under(.160,.96,.50,.98,"carpd")],
    himars=[((sg*1.02,2.60,-1.418),(sg*1.21,2.60,-1.418),(sg*1.21,1.60,-1.418),(sg*1.02,1.60,-1.418),"dark",(0,0,-1)) for sg in(-1,1)],
    dalny=[((-1.08,3.078,-3.432),(1.08,3.078,-3.432),(1.08,2.985,-3.432),(-1.08,2.985,-3.432),"dark",(0,0,1))],
    granit=[((-1.80,4.312,-3.57),(-.555,4.312,-3.57),(-.555,4.292,-1.785),(-1.80,4.292,-1.785),"grey",(0,-1,0)),((-1.80,4.300,-1.788),(-.555,4.300,-1.788),(-.555,4.262,-1.788),(-1.80,4.262,-1.788),"grey",(0,0,-1))],          # the canopy of the body stood for a ceiling, yellow as it is
    mamont=[((sg*.49,2.76,3.056),(sg*.61,2.76,3.056),(sg*.62,2.16,3.066),(sg*.50,2.16,3.066),"sand",(0,0,-1)) for sg in(-1,1)],
    kovsh=[((-.56,3.307,-.605),(.56,3.307,-.605),(.56,3.307,-.440),(-.56,3.307,-.440),"grey",(0,-1,0))],
    bizon=[q for sg in(-1,1) for q in(((sg*.615,1.035,-.93),(sg*.80,1.035,-.53),(sg*.80,.78,-.53),(sg*.615,.78,-.93),"dark",(-sg,0,1)),((sg*.690,.985,-.63),(sg*.800,.985,-.43),(sg*.800,.900,-.43),(sg*.690,.900,-.63),"dark",(-sg,0,1)),((sg*.728,.955,-.62),(sg*.772,.955,-.415),(sg*.772,.905,-.415),(sg*.728,.905,-.62),"dark",(-sg,0,1)))])
class Cabin:
    def __init__(c,key): c.key=key; c.q={}; c.piv={}; c.crew=[]; c.screens=[]; c.gauges=[]; c.lamps=[]; c.rng=np.random.default_rng(len(key)*77+5); c.cell=.13
    def part(c,n,pivot=(0,0,0),axis=(1,0,0)): c.piv[n]=(tuple(map(float,pivot)),tuple(map(float,nz(axis)))); c.q.setdefault(n,[]); return n
    def raw(c,p,P4,uv,N): c.q.setdefault(p,[]).append((np.array(P4,float),np.array(uv,float),np.array(N,float)))
    def _uv(c,mat,u,v): x,y,w,h=UV[mat]; return ((x+.5+u*(w-1))/TW,(y+.5+v*(h-1))/TH)
    def quad(c,p,a,b,d,e,mat,out=None,N=None,cell=None):
        """Corners a b d e go round, a top left. Cut into cells so that shade and texture stay fine."""
        cell=cell or c.cell; a,b,d,e=(np.asarray(q,float) for q in (a,b,d,e)); lu=max(np.linalg.norm(b-a),np.linalg.norm(d-e)); lv=max(np.linalg.norm(e-a),np.linalg.norm(d-b))
        if lu<1e-6 or lv<1e-6: return
        if N is None:
            n=np.cross(b-a,e-a)+np.cross(d-e,d-b); 
            if np.linalg.norm(n)<1e-12: return
            n=nz(n)
            if out is not None and n@np.asarray(out,float)<0: n=-n
            N=[n]*4
        x,y,w,h=UV[mat]; tu,tv=w/PPM,h/PPM; nu,nv=max(1,math.ceil(lu/cell-1e-6)),max(1,math.ceil(lv/cell-1e-6)); cu,cv=min(lu/nu,tu),min(lv/nv,tv)
        ou,ov=float(a@nz(b-a) if lu>1e-6 else 0)%tu,float(a@nz(e-a))%tv; f=lambda s,t:(a*(1-s)+b*s)*(1-t)+(e*(1-s)+d*s)*t; g=lambda s,t:nz((N[0]*(1-s)+N[1]*s)*(1-t)+(N[3]*(1-s)+N[2]*s)*t)
        for i in range(nu):
            s0=(ou+i*cu)%tu
            if s0+cu>tu: s0=tu-cu
            for j in range(nv):
                t0=(ov+j*cv)%tv
                if t0+cv>tv: t0=tv-cv
                S=((i/nu,j/nv),((i+1)/nu,j/nv),((i+1)/nu,(j+1)/nv),(i/nu,(j+1)/nv)); U=[c._uv(mat,q/tu,r/tv) for q,r in ((s0,t0),(s0+cu,t0),(s0+cu,t0+cv),(s0,t0+cv))]
                c.raw(p,[f(*s) for s in S],U,[g(*s) for s in S])
    def decal(c,p,f,w,h,name,n=2):
        """A picture on frame f, centred, w by h."""
        for i in range(n):
            for j in range(n):
                S=((i/n,j/n),((i+1)/n,j/n),((i+1)/n,(j+1)/n),(i/n,(j+1)/n)); c.raw(p,[f.at((s-.5)*w,(.5-t)*h) for s,t in S],[c._uv(name,s,t) for s,t in S],[f.n]*4)
    def grid(c,p,G,mat,closed=False,out=None,smooth=True):
        """A net of points; normals from its neighbours, facing away from the middle or towards out."""
        G=np.array(G,float); G=np.concatenate([G,G[:,:1]],1) if closed else G; n,m=G.shape[:2]; du=np.zeros_like(G); dv=np.zeros_like(G)
        du[:,1:-1]=G[:,2:]-G[:,:-2]; du[:,0]=G[:,1]-G[:,0]; du[:,-1]=G[:,-1]-G[:,-2]
        if closed: du[:,0]=du[:,-1]=G[:,1]-G[:,-2]
        if n>2: dv[1:-1]=G[2:]-G[:-2]
        dv[0]=G[1]-G[0]; dv[-1]=G[-1]-G[-2]; N=np.cross(du,dv); l=np.linalg.norm(N,axis=2,keepdims=True); bad=l[...,0]<1e-10; N=N/(l+1e-12)
        if bad.any():
            for i,j in zip(*np.where(bad)): k=[N[a,b] for a in range(max(0,i-1),min(n,i+2)) for b in range(m) if not bad[a,b]]; N[i,j]=nz(np.sum(k,0)) if k else (0,1,0)
        mid=G.reshape(-1,3).mean(0); s=(N*(G-mid)).sum() if out is None else (N*np.asarray(out,float)).sum()
        if s<0: N=-N
        for i in range(n-1):
            for j in range(m-1): c.quad(p,G[i,j],G[i,j+1],G[i+1,j+1],G[i+1,j],mat,N=[N[i,j],N[i,j+1],N[i+1,j+1],N[i+1,j]] if smooth else None,out=(G[i,j]+G[i+1,j+1])/2-mid if out is None else out)
    def box(c,p,o,h,mat,R=None,bev=.004,top=None,skip=""):
        """h: half sizes along x y z; top: (sx, sz) shrinks the upper face. skip: faces that cannot be seen, of 'x X y Y z Z'."""
        R=np.eye(3) if R is None else np.asarray(R); o=np.asarray(o,float); h=np.asarray(h,float); b=min(bev,h.min()*.6); ts=top or (1,1)
        def P(x,y,z,s): k=(1,1) if y<0 else ts; q=V(x*(h[0]*k[0]-(0 if s==0 else b)),y*(h[1]-(0 if s==1 else b)),z*(h[2]*k[1]-(0 if s==2 else b))); return o+R@q
        for ax in range(3):
            i,j=[(1,2),(2,0),(0,1)][ax]
            for sg in (-1,1):
                if "xyz"[ax] in skip and sg<0 or "XYZ"[ax] in skip and sg>0: continue
                q=[]
                for u,v in ((-1,1),(1,1),(1,-1),(-1,-1)): t=[0,0,0]; t[ax]=sg; t[i]=u; t[j]=v; q.append(P(*t,ax))
                n=np.zeros(3); n[ax]=sg
                if ax!=1: q=[P(*[(sg if k==ax else (u if k!=1 else v)) for k in range(3)],ax) for u,v in ((-1,1),(1,1),(1,-1),(-1,-1))]
                c.quad(p,*q,mat,out=R@n)
        if b<.0015: return
        for ax in range(3):                               # the edges along this axis
            i,j=[(1,2),(2,0),(0,1)][ax]
            for si in (-1,1):
                for sj in (-1,1):
                    q=[]
                    for u,s in ((-1,i),(1,i),(1,j),(-1,j)): t=[0,0,0]; t[ax]=u; t[i]=si; t[j]=sj; q.append(P(*t,s))
                    n=np.zeros(3); n[i],n[j]=si,sj; c.quad(p,*q,mat,out=R@n,cell=.3)
    def lathe(c,p,o,ax,pr,mat,n=16,smooth=True):
        """pr: (height along the axis, radius)."""
        ax=nz(ax); e=nz(np.cross(ax,(0,0,1) if abs(ax[2])<.9 else (1,0,0))); g=np.cross(ax,e); o=np.asarray(o,float); T=np.linspace(0,2*math.pi,n+1)[:-1]
        G=[[o+ax*h+(e*math.cos(t)+g*math.sin(t))*r for t in T] for h,r in pr]
        for a,b,(h0,r0),(h1,r1) in zip(G[:-1],G[1:],pr[:-1],pr[1:]):       # every band flat along the axis, round about it
            sl=nz(V(r1-r0,h1-h0)); 
            for j in range(n):
                k=(j+1)%n; t0,t1=T[j],T[j]+2*math.pi/n; nn=lambda t:nz((e*math.cos(t)+g*math.sin(t))*sl[1]-ax*sl[0]) if sl[1]>=0 else nz((e*math.cos(t)+g*math.sin(t))*-sl[1]+ax*sl[0])
                N=[nn(t0),nn(t1),nn(t1),nn(t0)]
                if abs(h1-h0)<1e-7: s=1 if r1<r0 else -1; N=[ax*s]*4
                c.quad(p,a[j],a[k],b[k],b[j],mat,N=N,cell=.2)
    def cyl(c,p,a,b,r,mat,n=12,r2=None,cap=True,bev=0.):
        a,b=np.asarray(a,float),np.asarray(b,float); l=np.linalg.norm(b-a); r2=r if r2 is None else r2; e=min(bev,l*.4,r*.8,r2*.8)
        pr=([(0,1e-4)] if cap else [])+([(0,r-e),(e,r)] if e else [(0,r)])+([(l-e,r2),(l,r2-e)] if e else [(l,r2)])+([(l,1e-4)] if cap else []); c.lathe(p,a,b-a,pr,mat,n)
    def tube(c,p,pts,r,mat,n=8,sub=4):
        """A bent pipe or cable through the points."""
        P=[np.asarray(q,float) for q in pts]; Q=[]
        if len(P)>2 and sub>1:
            E=[2*P[0]-P[1]]+P+[2*P[-1]-P[-2]]
            for i in range(1,len(E)-2):
                for k in range(sub): t=k/sub; Q.append(.5*((2*E[i])+(E[i+1]-E[i-1])*t+(2*E[i-1]-5*E[i]+4*E[i+1]-E[i+2])*t*t+(3*E[i]-E[i-1]-3*E[i+1]+E[i+2])*t**3))
            Q.append(P[-1])
        else: Q=P
        d=nz(Q[1]-Q[0]); e=nz(np.cross(d,(0,1,0) if abs(d[1])<.9 else (1,0,0))); G=[]
        for i,q in enumerate(Q): d=nz(Q[min(i+1,len(Q)-1)]-Q[max(i-1,0)]); e=nz(e-d*(e@d)); f=np.cross(d,e); rr=r[min(i,len(r)-1)] if isinstance(r,(list,tuple)) else r; G.append([q+(e*math.cos(t)+f*math.sin(t))*rr for t in np.linspace(0,2*math.pi,n+1)[:-1]])
        for a,b,qa,qb in zip(G[:-1],G[1:],Q[:-1],Q[1:]):
            for j in range(n): k=(j+1)%n; c.quad(p,a[j],a[k],b[k],b[j],mat,N=[nz(a[j]-qa),nz(a[k]-qa),nz(b[k]-qb),nz(b[j]-qb)],cell=.2)
        for g,q,s in ((G[0],Q[0],Q[0]-Q[1]),(G[-1],Q[-1],Q[-1]-Q[-2])): 
            for j in range(0,n,2): c.quad(p,g[j],g[(j+1)%n],g[(j+2)%n],q,mat,out=s,cell=.2)
    def pillow(c,p,o,h,mat,R=None,e=(.45,.45),n=16,m=9,crease=0.):
        """Soft box: a superellipsoid. crease: depth of the seams across it."""
        R=np.eye(3) if R is None else np.asarray(R); o=np.asarray(o,float); sp=lambda v,k:math.copysign(abs(v)**k,v); G=[]
        for i in range(m):
            b=-math.pi/2+math.pi*i/(m-1); row=[]
            for j in range(n): t=2*math.pi*j/n; x,y,z=sp(math.cos(b),e[1])*sp(math.cos(t),e[0]),sp(math.cos(b),e[1])*sp(math.sin(t),e[0]),sp(math.sin(b),e[1]); row.append(o+R@V(x*h[0],y*h[1],z*h[2]))
            G.append(row)
        c.grid(p,G,mat,True)
    def strap(c,p,pts,w,mat="strap",side=(1,0,0),out=(0,0,-1),th=.004):
        P=[np.asarray(q,float) for q in pts]; s=nz(side)*w/2
        for a,b in zip(P[:-1],P[1:]):
            n=nz(np.cross(b-a,s)); n=n if n@np.asarray(out,float)>0 else -n; k=n*th; c.quad(p,a-s+k,a+s+k,b+s+k,b-s+k,mat,out=n)
            for g in (-1,1): c.quad(p,a+s*g+k,b+s*g+k,b+s*g,a+s*g,mat,out=s*g,cell=.3)
    # -------------------------------------------------------------- switches and instruments
    def toggle(c,p,f,s=1.,guard=False,down=False):
        p=_fine(p)
        c.lathe(p,f.o,f.n,[(0,.0062*s),(.004*s,.0062*s),(.0055*s,.0030*s)],"metal",6); d=nz(f.n*1+f.u*(-.55 if down else .55)); c.cyl(p,f.at(0,0,.004*s),f.at(0,0,.004*s)+d*.017*s,.0021*s,"metal",4,.0032*s)
        if guard: R=f.R@rot((1,0,0),-14); c.box(p,f.at(0,.004*s,.016*s),(.0085*s,.014*s,.0045*s),"red",R,.002)
    def knob(c,p,f,r,h=None):
        p=_fine(p)
        h=h or r*1.05; c.lathe(p,f.o,f.n,[(0,r*1.12),(h*.2,r*1.05),(h*.24,r*.93),(h,r*.80),(h,1e-4)],"gripr",8); a=c.rng.uniform(-2,2); d=f.u*math.cos(a)+f.r*math.sin(a); q=f.at(0,0,h+.0006); s=np.cross(f.n,d)*r*.08; c.quad(p,q+d*r*.8-s,q+d*r*.8+s,q+d*r*.15+s,q+d*r*.15-s,"white",out=f.n,cell=1)
    def panel(c,p,f,w,name,h=None,th=.006,items=True):
        """A switch panel of the atlas with its knobs and levers standing up from it."""
        x,y,pw,ph=UV[name]; h=h or w*ph/pw; c.box(p,f.at(0,0,-th/2+.0005),(w/2,h/2,th/2),"dark",f.R,.002,skip="z"); c.decal(p,f.sub(0,0,.0012),w-.001,h-.001,name)
        if not items: return
        for it in ITEMS.get(name,[]):
            g=f.sub((it[1]-.5)*w,(.5-it[2])*h,.0012); k=it[0]
            if k in("toggle","guard"): c.toggle(p,g,min(1.15,w/.17),k=="guard",c.rng.random()<.35)
            elif k=="knob": c.knob(p,g,it[3]*w)
            elif k=="cb":
                q=it[3]*w*.8; T=[g.at(a*q,b*q,.0055) for a,b in ((-1,1),(1,1),(1,-1),(-1,-1))]; c.quad(_fine(p),*T,"rubber",out=g.n)
                for i in range(4): c.quad(_fine(p),T[i],T[(i+1)%4],T[(i+1)%4]-g.n*.0055,T[i]-g.n*.0055,"rubber",out=(T[i]+T[(i+1)%4])/2-g.o)
            elif k=="button" and w*it[3]>.012: c.raw_button(p,g,w*it[3],h*it[4],f,w,h,name,it)
    def raw_button(c,p,g,w,h,f,W,H,name,it):
        p=_fine(p)
        t=.0028; q=[(-1,1),(1,1),(1,-1),(-1,-1)]; k=.93; u=lambda a,b:c._uv(name,it[1]+a*it[3]/2*k,it[2]-b*it[4]/2*k); c.raw(p,[g.at(a*w/2*k,b*h/2*k,t) for a,b in q],[u(a,b) for a,b in q],[g.n]*4)
        for i in range(4): a,b=q[i],q[(i+1)%4]; n=nz(g.r*(a[0]+b[0])+g.u*(a[1]+b[1])); c.raw(p,[g.at(a[0]*w/2*k,a[1]*h/2*k,t),g.at(b[0]*w/2*k,b[1]*h/2*k,t),g.at(b[0]*w/2,b[1]*h/2,0),g.at(a[0]*w/2,a[1]*h/2,0)],[u(a[0]*.98,a[1]*.9),u(b[0]*.98,b[1]*.9),u(b[0]*.98,b[1]*.9),u(a[0]*.98,a[1]*.9)],[n]*4)
    def mfd(c,p,f,w,page,h=None,frame=True):
        """A screen in a frame of keys. page: what it shows, see Screens.java."""
        h=h or w; 
        if frame:
            c.box(p,f.at(0,0,.004),(w/2,h/2,.008),"dark",f.R,.003,skip="z"); c.decal(p,f.sub(0,0,.0125),w-.004,h-.004,"bezel",3); k=.768; g=f.sub(0,(.5-124/256)*h,.0145)
            for it in ITEMS["bezel"]: c.raw_button(p,f.sub((it[1]-.5)*(w-.004),(.5-it[2])*(h-.004),.0125),(w-.004)*it[3],(h-.004)*it[4],f,w,h,"bezel",it)
            c.screen(page,g,w*k,h*k)
        else: c.box(p,f.at(0,0,.002),(w/2+.008,h/2+.008,.006),"dark",f.R,.003,skip="z"); c.screen(page,f.sub(0,0,.0092),w,h)
    def screen(c,page,f,w,h): c.screens.append(dict(page=page,c=_r(f.o),u=_r(f.r*w/2),v=_r(f.u*h/2)))
    def gauge(c,p,f,r,name,kind=None):
        """Round instrument: ring, face, glass edge and a live needle. kind: the value it follows."""
        c.lathe(p,f.o,f.n,[(-.002,r*1.06),(.007,r*1.06),(.010,r*.99),(.010,r*.90),(.0035,r*.86)],"dark",20); g=f.sub(0,0,.0035); n=12
        for k in range(n//2):                              # the face as three-cornered pairs
            t=[2*math.pi*(2*k+q)/n for q in (0,1,2)]; P=[(0,0)]+[(math.cos(a),math.sin(a)) for a in t]; c.raw(p,[g.at(x*r*.90,y*r*.90) for x,y in P],[c._uv("g_"+name,.5+x*.45,.5-y*.45) for x,y in P],[f.n]*4)
        for k in range(4): a=math.pi/4+k*math.pi/2; c.lathe(_fine(p),f.at(math.cos(a)*r*1.22,math.sin(a)*r*1.22,0),f.n,[(0,.0040),(.0015,.0040),(.0022,1e-4)],"metal",6)
        c.gauges.append(dict(kind=kind or name,c=_r(f.at(0,0,.006)),u=_r(f.r*r*.9),v=_r(f.u*r*.9)))
    def lamp(c,p,f,r,col,kind): c.lathe(p,f.o,f.n,[(0,r*1.3),(.003,r*1.3),(.004,r)],"metal",10); c.lamps.append(dict(kind=kind,c=_r(f.at(0,0,.0045)),u=_r(f.r*r),v=_r(f.u*r),col=col))
    # -------------------------------------------------------------- output
    def finish(c,rays=int(os.environ.get('RAYS',72)),reach=.42,extra=None,check=True):
        """Bakes the shade, then writes both files. extra: more triangles that keep light away (the hull)."""
        for q in FILL.get(c.key,()): c.quad('body',*q[:4],q[4],out=q[5],cell=.45)
        if c.key=="himars":                                                       # the posts of the windscreen from within: rubber over the edges of the panes
            for sg in(-1,1): t,b=np.array((sg*.323,2.630,-3.100)),np.array((sg*.3545,2.000,-3.368)); v=t-b; n=np.cross((1,0,0),v); n/=np.linalg.norm(n); n=n if n[2]>0 else -n; x=np.array((1.,0,0)); R=np.stack([x,v/np.linalg.norm(v),n],1); c.box('body',(t+b)/2+n*.004,(.046,np.linalg.norm(v)/2,.011),"dark",R,bev=.004)
        T=[];
        for n,qs in c.q.items():
            if "@glass" in n or "helmet" in n: continue
            for P4,_,_ in qs: T+=[P4[[0,1,2]],P4[[0,2,3]]]
        T=np.array(T).reshape(-1,3,3)
        if not len(T): T=np.zeros((1,3,3))
        if extra is not None and len(extra): T=np.concatenate([T,extra])
        ctr=T.mean(1); rad=np.linalg.norm(T-ctr[:,None],axis=2).max(1); tr=np.concatenate([T[:,0],T[:,1]-T[:,0],T[:,2]-T[:,0]],1).astype(np.float32); cc=np.concatenate([ctr,rad[:,None]],1).astype(np.float32)
        i=np.arange(rays)+.5; z=1-2*i/rays; a=math.pi*(1+5**.5)*i; d=np.stack([np.sqrt(1-z*z)*np.cos(a),z,np.sqrt(1-z*z)*np.sin(a)],1).astype(np.float32); tot=0
        out={}; names=[n for n in c.q if c.q[n]]
        for n in names:
            qs=c.q[n]; P=np.array([q[0] for q in qs]); U=np.array([q[1] for q in qs]); N=np.array([q[2] for q in qs]); k=len(qs); tot+=k; s=np.ones((k,4),np.float32)
            if "@glass" not in n and not n.startswith("helmet"):
                Q=(P*.94+P.mean(1,keepdims=True)*.06).reshape(-1,3); key=np.round(np.concatenate([Q,N.reshape(-1,3)],1),3); _,ix,inv=np.unique(key,axis=0,return_index=True,return_inverse=True); p=np.ascontiguousarray(Q[ix].astype(np.float32)); nn=np.ascontiguousarray(N.reshape(-1,3)[ix].astype(np.float32)); o=np.zeros(len(p),np.float32)
                CL.ao(len(p),fp(p),fp(nn),len(tr),fp(np.ascontiguousarray(tr)),fp(np.ascontiguousarray(cc)),rays,fp(np.ascontiguousarray(d)),ctypes.c_float(reach),fp(o)); s=(.34+.66*np.clip(o,0,1)**.85)[inv.reshape(-1)].reshape(k,4)
            out[n]=np.concatenate([P,U,N,s[...,None]],2)
        write_cabin(c.key,out); json.dump(dict(parts={n:dict(pivot=_r(c.piv[n][0]),axis=_r(c.piv[n][1])) for n in c.piv},crew=c.crew,screens=c.screens,gauges=c.gauges,lamps=c.lamps),open(A+"/cabins/"+c.key+".json","w"),separators=(",",":"))
        import trim; trim.cabin(c.key,say=False)                                 # and what stands out through the skin goes
        print("%-9s %5d quads, %d parts, %d screens, %d needles"%(c.key,tot,len(names),len(c.screens),len(c.gauges)))
_fine=lambda p:"fine" if p=="body" else p
def _r(v): return [round(float(x),4) for x in v]
