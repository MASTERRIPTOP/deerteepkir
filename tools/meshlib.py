"""Shared lofting, UV and painting tools for the MONOLITH aircraft meshes."""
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
def grid(p,ribs,closed=False,kind="skin",out="radial",den=1.0,hole=None):
    """out: 'radial' | 'in' | a direction the surface must face"""
    GRIDS.append(dict(part=p,G=np.array(ribs,float),closed=closed,kind=kind,out=out,den=den,hole=hole))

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
def tube(p,a,b,r,kind="metal",n=10):
    a=np.array(P(*a));b=np.array(P(*b));d=(b-a)/np.linalg.norm(b-a); u=np.cross(d,(1,0,0) if abs(d[0])<.9 else (0,1,0)); u/=np.linalg.norm(u); v=np.cross(d,u)
    grid(p,[[tuple(c+u*math.cos(t)*r+v*math.sin(t)*r) for t in np.linspace(0,2*math.pi,n+1)[:-1]] for c in (a,b)],True,kind)
def wheel(p,x,s,R,w):
    y=-WL+R; n=22
    pr=((-1,.55),(-1,.80),(-.8,.95),(-.45,1),(.45,1),(.8,.95),(1,.80),(1,.55))
    c=lambda off,r:[P(x+off*w,y+math.sin(t)*r*R,s+math.cos(t)*r*R) for t in np.linspace(0,2*math.pi,n+1)[:-1]]
    grid(p,[c(o,r) for o,r in pr],True,"tyre")
    for q in (-1,1): grid(p,[c(q*.95,.56),c(q*.72,.40),c(q*.80,.02)],True,"hub",(q,0,0))
# ======================================================= mesh assembly + UV
DEN=44.0
SHEER=dict(glass=0,clear=44,armg=132)                    # what can be looked through, and how much of it is there
def seglen(G,ax): return np.linalg.norm(np.diff(G,axis=ax),axis=2)
def prepare():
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
        if g.get("NF") is not None: g["N"]=g["NF"]
def pack(k):
    sz=[(max(4,int(g["w"]*DEN*k*g["den"])),max(4,int(g["h"]*DEN*k*g["den"]))) for g in GRIDS]; rot=[h>w for w,h in sz]
    o=sorted(range(len(sz)),key=lambda i:-min(sz[i])); x=y=2; row=0; out={}
    for i in o:
        w,h=max(sz[i]),min(sz[i])
        if x+w+4>TEX: x=2;y+=row+4;row=0
        if y+h+4>TEX or w+4>TEX: return None
        out[i]=(x,y,w,h,rot[i]); x+=w+4; row=max(row,h)
    return out
def wordbook(key,L):
    """What is written on the machine and where, for pixel.py: it wipes the smooth letters off and sets its own. With WORDS_ONLY nothing else is made."""
    import json,letters5
    if L:
        f=os.path.join(os.path.dirname(os.path.abspath(__file__)),"words.json"); d=json.load(open(f)) if os.path.exists(f) else {}
        d[key]=[dict(p=p,t=t,z=round(float(z),3),w=round(float(w),3),y=round(float(y),3),h=round(float(h),3),x=round(float(x),3),c=[int(q) for q in c]) for p,t,z,w,y,h,x,c in L if str(t).strip() and h>.02 and x<5]
        open(f,"w").write("{\n"+",\n".join(json.dumps(k)+": "+json.dumps(d[k],ensure_ascii=False) for k in sorted(d) if d[k])+"\n}\n")
    if os.environ.get("WORDS_ONLY"): print(key,len(L),"words",flush=True); os._exit(0)
def finish(key,painter,glass_alpha=120,kmax=2.4):
    """Pack the UV atlas, paint every texel from its 3-D position, write obj + parts + texture."""
    global PL
    wordbook(key,getattr(painter,"marks",()))
    prepare()
    for k in np.arange(kmax,.3,-.05):
        PL=pack(k)
        if PL: break
    print("texel density %.0f px/m"%(DEN*k)); px=.6/(DEN*k)
    img=np.zeros((TEX,TEX,4),np.uint8); img[...,3]=255; img[...,:3]=(110,114,120)
    for i,g in enumerate(GRIDS):
        x,y,w,h,rot=PL[i]; Q,Nn=g["Q"],g["N"]; pad=2
        a=np.clip((np.arange(-pad,w+pad)+.5)/w,0,1); b=np.clip((np.arange(-pad,h+pad)+.5)/h,0,1)
        A0,B0=np.meshgrid(a,b); U,V=(B0,A0) if rot else (A0,B0)
        fj=np.interp(U,g["lu"],np.arange(len(g["lu"]))); fi=np.interp(V,g["lv"],np.arange(len(g["lv"])))
        i0=np.minimum(fi.astype(int),Q.shape[0]-2); j0=np.minimum(fj.astype(int),Q.shape[1]-2); u=(fj-j0)[...,None]; v=(fi-i0)[...,None]
        S=lambda M:M[i0,j0]*(1-u)*(1-v)+M[i0,j0+1]*u*(1-v)+M[i0+1,j0]*(1-u)*v+M[i0+1,j0+1]*u*v
        Pp=S(Q); X=Pp[...,0]; Y=Pp[...,1]-WL; Z=Pp[...,2]+CG_S; ax=np.abs(X); k=g["kind"]; Ny=S(Nn)[...,1]
        g["_n"]=S(Nn); c=painter(g,k,X,Y,Z,ax,Ny,U,V,px); del g["_n"]
        img[y-pad:y+h+pad,x-pad:x+w+pad,:3]=np.clip(c,0,255)
        if k in SHEER: img[y-pad:y+h+pad,x-pad:x+w+pad,3]=glass_alpha if k=="glass" else SHEER[k]
    if os.path.isdir("/tmp/raw"): np.save("/tmp/raw/%s.npy"%key,img); json.dump([(*PL[i][:4],g["kind"]) for i,g in enumerate(GRIDS)],open("/tmp/raw/%s.json"%key,"w"))      # clean, for h_bake.py
    out=os.path.join(A,"textures/entity/%s_mesh.skin"%key)
    import shrink; shrink.save(Image.fromarray(img),out)
    # ======================================================= write
    os.makedirs(os.path.join(A,"meshes"),exist_ok=True)
    vs,ts,ns,fs=[],[],[],{}
    for i,g in enumerate(GRIDS):
        x,y,w,h,rot=PL[i]; Q=g["Q"]; n,m=Q.shape[:2]; b=len(vs)+1
        for r in range(n):
            for c in range(m):
                a,bb=(g["lv"][r],g["lu"][c]) if rot else (g["lu"][c],g["lv"][r])
                vs.append(Q[r,c]); ts.append(((x+a*w)/TEX,1-(y+bb*h)/TEX)); ns.append(g["N"][r,c])
        L=fs.setdefault(g["part"]+("" if g["kind"] not in SHEER else "@glass"),[])
        for r in range(n-1):
            for c in range(m-1):
                if g["hole"] and g["hole"](r,c): continue
                q=[b+r*m+c,b+r*m+c+1,b+(r+1)*m+c+1,b+(r+1)*m+c]; L.append(q if g["flip"] else q[::-1])
    # winding: counter-clockwise seen from outside
    def wind(q):
        p=[np.array(vs[k-1]) for k in q]; nn=np.cross(p[2]-p[0],p[3]-p[1]); return q if nn@sum(ns[k-1] for k in q)>=0 else q[::-1]
    with open(os.path.join(A,"meshes/%s.obj"%key),"w") as f:
        f.write("# MONOLITH ARSENAL\n")
        for v in vs:f.write("v %.4f %.4f %.4f\n"%tuple(v))
        for t in ts:f.write("vt %.5f %.5f\n"%t)
        for q in ns:f.write("vn %.4f %.4f %.4f\n"%tuple(q))
        for p,L in fs.items():
            f.write("g %s\n"%p)
            for q in L:f.write("f "+" ".join("%d/%d/%d"%(k,k,k) for k in wind(q))+"\n")
    json.dump({"parts":{p:PARTS[p.split("@")[0]] for p in fs}},open(os.path.join(A,"meshes/%s_parts.json"%key),"w"),indent=1)
    V=np.array(vs)
    print("verts",len(vs),"quads",sum(map(len,fs.values())),"parts",len(fs))
    print("span %.2f  height %.2f  z %.2f..%.2f"%(np.ptp(V[:,0]),V[:,1].max(),V[:,2].min()+CG_S,V[:,2].max()+CG_S))
