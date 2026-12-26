"""Flat-sided building blocks (boxes, bricks, lathes, extrusions) on top of meshlib."""
import meshlib as M
from meshlib import *
part,grid=M.part,M.grid
V3=lambda p:np.array(p,float)
def quad(p,a,b,c,d,kind,out,den=1.):            # a-b / d-c, flat shaded
    grid(p,[[a,b],[d,c]],out=tuple(out),kind=kind,den=den)
def box(p,c,h,kind="paint",R=None,bev=0.,top=None):
    """Box with chamfered edges on +Y. R: 3x3 rotation about the box centre."""
    R=np.eye(3) if R is None else R; c=V3(c); a,b,e=h
    f=lambda x,y,z:tuple(c+R@V3((x,y,z)))
    o=lambda v:tuple(R@V3(v)); t=b-bev
    quad(p,f(-a+bev,b,-e+bev),f(a-bev,b,-e+bev),f(a-bev,b,e-bev),f(-a+bev,b,e-bev),top or kind,o((0,1,0)))
    quad(p,f(-a,-b,-e),f(a,-b,-e),f(a,-b,e),f(-a,-b,e),kind,o((0,-1,0)))
    for sx,sz in ((1,0),(-1,0),(0,1),(0,-1)):
        if sx: P0=[(sx*a,-b,-e),(sx*a,-b,e),(sx*a,t,e),(sx*a,t,-e)]; Q=[(sx*a,t,-e),(sx*a,t,e),(sx*(a-bev),b,e-bev),(sx*(a-bev),b,-e+bev)]
        else:  P0=[(-a,-b,sz*e),(a,-b,sz*e),(a,t,sz*e),(-a,t,sz*e)]; Q=[(-a,t,sz*e),(a,t,sz*e),(a-bev,b,sz*(e-bev)),(-a+bev,b,sz*(e-bev))]
        quad(p,*[f(*v) for v in P0],kind,o((sx,0,sz)))
        if bev: quad(p,*[f(*v) for v in Q],kind,o((sx,1,sz)))
def rot(ax,deg):
    a=V3(ax)/np.linalg.norm(ax);c,s=math.cos(math.radians(deg)),math.sin(math.radians(deg));K=np.array([[0,-a[2],a[1]],[a[2],0,-a[0]],[-a[1],a[0],0]]);return np.eye(3)+s*K+(1-c)*K@K
def bil(q,u,v): a,b,c,d=map(V3,q); return a*(1-u)*(1-v)+b*u*(1-v)+c*u*v+d*(1-u)*v
def tiles(p,q,nu,nv,th,gap=.012,kind="era",bev=.012,lift=0.):
    """Raised bricks laid on the quad q=(a,b,c,d); outward side is given by the winding a->b->c."""
    a,b,c,d=map(V3,q); n=np.cross(b-a,d-a); n/=np.linalg.norm(n); lu,lv=np.linalg.norm(b-a),np.linalg.norm(d-a)
    for i in range(nu):
        for j in range(nv):
            g=lambda e:[bil(q,(i+su)/nu+(-1 if su else 1)*(gap+e)/lu,(j+sv)/nv+(-1 if sv else 1)*(gap+e)/lv) for su,sv in ((0,0),(1,0),(1,1),(0,1))]
            B=[x+n*lift for x in g(0)];T=[x+n*(th-bev+lift) for x in g(0)];U=[x+n*(th+lift) for x in g(bev)]
            quad(p,*map(tuple,U),kind,n)
            for k in range(4):
                m=(k+1)%4; o=np.cross(B[m]-B[k],n)
                quad(p,tuple(B[k]),tuple(B[m]),tuple(T[m]),tuple(T[k]),kind,o); quad(p,tuple(T[k]),tuple(T[m]),tuple(U[m]),tuple(U[k]),kind,o+n*.1)
def cyl(p,a,b,r,kind="steel",n=16,r2=None,cap=True):
    a,b=V3(a),V3(b);d=(b-a)/np.linalg.norm(b-a);u=np.cross(d,(1,0,0) if abs(d[0])<.9 else (0,1,0));u/=np.linalg.norm(u);v=np.cross(d,u);r2=r if r2 is None else r2
    c=lambda o,R:[tuple(o+(u*math.cos(t)+v*math.sin(t))*R) for t in np.linspace(0,2*math.pi,n+1)[:-1]]
    grid(p,[c(a,r),c(b,r2)],True,kind)
    if cap: grid(p,[c(a,r),c(a,.002)],True,kind,tuple(-d)); grid(p,[c(b,r2),c(b,.002)],True,kind,tuple(d))
def lathe(p,pr,kind,n=28,ax="x",c=(0,0,0),out="radial"):
    f=(lambda o,r,t:(c[0]+o,c[1]+math.sin(t)*r,c[2]+math.cos(t)*r)) if ax=="x" else (lambda o,r,t:(c[0]+math.cos(t)*r,c[1]+math.sin(t)*r,c[2]+o)) if ax=="z" else (lambda o,r,t:(c[0]+math.cos(t)*r,c[1]+o,c[2]+math.sin(t)*r))
    grid(p,[[f(o,r,t) for t in np.linspace(0,2*math.pi,n+1)[:-1]] for o,r in pr],True,kind,out)
def sweep(p,prof,x0,x1,kind="paint"):            # (z,y) outline extruded across x, outline clockwise seen from +X... outward by centroid
    cz=np.mean([q[0] for q in prof]);cy=np.mean([q[1] for q in prof])
    for (z0,y0),(z1,y1),k in prof_edges(prof,kind):
        n=np.array((0,z1-z0,-(y1-y0)));m=np.array((0,(y0+y1)/2-cy,(z0+z1)/2-cz)); n=n*np.sign(n@m)
        xs=np.linspace(x0,x1,5); grid(p,[[(x,y0,z0) for x in xs],[(x,y1,z1) for x in xs]],out=tuple(n),kind=k)
def prof_edges(prof,kind): return [(prof[i][:2],prof[(i+1)%len(prof)][:2],prof[i][2] if len(prof[i])>2 else kind) for i in range(len(prof))]

