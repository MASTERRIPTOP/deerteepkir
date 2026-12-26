# -*- coding: utf-8 -*-
"""The machines in the manner of the game: one texel of a skin is one sixteenth of a block, and light falls on planes, not on curves.
python3 pixel.py [-o tree] <id> [id ...]: takes the smooth mesh and skin of this tree and writes the ones the game gets (without -o in their place; never do that twice).
Every piece of the old sheet is scaled down by itself and gets its place on a new, small sheet."""
import sys,os,io,re,zlib
import numpy as np, cv2
from PIL import Image
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components
H=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,H)
import json,shrink,thin,letters5,blocky,lowpoly
RAW=os.environ.get("RAW","/tmp/raw")
A=os.path.normpath(os.path.join(H,"../src/main/resources/assets/monolith_f35b"))
DEBUG=os.environ.get("DEBUG"); TOL=float(os.environ.get("TOL",".0045")); WHOLE={"flag"}; FORCE=os.environ.get("FORCE")
def lively(c,sat=1.2,gain=1.06,gam=.80):
    """The colours of the game are brighter than those of a photograph."""
    g=c.mean(-1,keepdims=True); return np.clip(255*(np.clip(g+(c-g)*sat,0,255)/255)**gam*gain,0,255)
def flat_(n,k=2.):
    q=np.round(n*k)/k; l=np.linalg.norm(q,axis=-1,keepdims=True); return np.where(l>.3,q/np.maximum(l,1e-6),n)
def read(key,A=A):
    V=[];T=[];N=[];F=[];G=[]
    for l in open(A+"/meshes/%s.obj"%key):
        a=l[:2]
        if a=="v ": V.append(l[2:].split())
        elif a=="vt": T.append(l[3:].split())
        elif a=="vn": N.append(l[3:].split())
        elif a=="g ": G.append((l[2:].strip(),len(F)))
        elif a=="f ": f=l[2:].replace("/"," ").split(); F.append(f if len(f)==12 else f+f[-3:])
    return np.array(V,np.float64),np.array(T,np.float64),np.array(N,np.float64),np.array(F,np.int64).reshape(-1,4,3)-1,G
def grain_of(size):
    """Pixels to a block: a big machine has those of the blocks, what is held in a hand has finer ones."""
    return 16 if size>=3.2 else 32 if size>=1.3 else 64
FINE=dict(mortar120=32,mortar82=32,agro=32,quad=64)
LARGEST=1024                                                               # a sheet is never bigger, twice that for ships and airlifters; what does not fit gets coarser pixels
def save(a,p):
    """A picture of at most 256 colours; glass keeps a few of its own."""
    h,w=a.shape[:2]; g=a[...,3]<255; n=0; cols=[]; al=[]; idx=np.zeros((h,w),np.uint8)
    if len(np.unique(a[...,3]))>9: a=a.copy(); a[...,3]=np.where(g,np.clip(np.round(a[...,3]/36.)*36,0,252),255); g=a[...,3]<255
    if g.any():
        u=a[g].reshape(-1,1,4); k=np.unique(u[:,0,3]); n=0
        for v in k:                                                        # every strength of glass gets up to twelve colours
            m=g&(a[...,3]==v); q=Image.fromarray(a[m][:,:3].reshape(-1,1,3)).quantize(max(2,min(12,96//len(k))),method=Image.MEDIANCUT,dither=0); pal=np.array(q.getpalette()[:768]).reshape(-1,3); i=np.array(q).reshape(-1); c=int(i.max())+1
            idx[m]=n+i; cols+=pal[:c].tolist(); al+=[int(v)]*c; n+=c
            if n>120: raise ValueError("glass of too many kinds")
    q=Image.fromarray(a[~g][:,:3].reshape(-1,1,3)).quantize(256-n,method=Image.MEDIANCUT,dither=0); pal=np.array(q.getpalette()[:768]).reshape(-1,3); i=np.array(q).reshape(-1); c=int(i.max())+1; idx[~g]=n+i; cols+=pal[:c].tolist(); al+=[255]*c
    im=Image.fromarray(idx,"P"); im.putpalette(sum(cols,[])); im.save(p,"PNG",optimize=True,**(dict(transparency=bytes(al)) if n else {}))
def spots(Q,P,N,w,h):
    """Where in the world every texel of a tile lies and which way it looks. Q: corners of the quads on the tile, P: in the world, N: their normals."""
    pos=np.full((h,w,3),np.nan); nrm=np.zeros((h,w,3))
    for q,p,n in zip(Q,P,N):
        g=np.cross(p[2]-p[0],p[3]-p[1]); g=g/max(1e-12,np.linalg.norm(g)); g=-g if g@n.mean(0)<0 else g
        for t in((0,1,2),(0,2,3)):
            a,b,c=q[list(t)]; d=(b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0])
            if abs(d)<1e-9: continue
            x0,x1=max(0,int(min(a[0],b[0],c[0])-1)),min(w,int(max(a[0],b[0],c[0])+2)); y0,y1=max(0,int(min(a[1],b[1],c[1])-1)),min(h,int(max(a[1],b[1],c[1])+2))
            if x1<=x0 or y1<=y0: continue
            X,Y=np.meshgrid(np.arange(x0,x1)+.5,np.arange(y0,y1)+.5); u=((X-a[0])*(c[1]-a[1])-(Y-a[1])*(c[0]-a[0]))/d; v=((b[0]-a[0])*(Y-a[1])-(b[1]-a[1])*(X-a[0]))/d; m=(u>-.03)&(v>-.03)&(u+v<1.03)
            pos[y0:y1,x0:x1][m]=(p[t[0]]+(p[t[1]]-p[t[0]])*u[...,None]+(p[t[2]]-p[t[0]])*v[...,None])[m]; nrm[y0:y1,x0:x1][m]=g
    return pos,nrm
def write(t,Q,P,N,marks,n,name=""):
    """Words on a painted panel: the paint stays as coarse as it is, the letters are a little finer."""
    h,w=t.shape[:2]; lo,hi=P.reshape(-1,3).min(0),P.reshape(-1,3).max(0); K=4; big=None
    for m in marks:
        size=[v for v in(1/64,1/32,3/64,1/16,3/32,1/8,3/16) if v>=1/(2*n)-1e-9]; e=max(size[0],m["e"]) if "e" in m else min(size,key=lambda v:abs(v-m["h"]/5*1.04))
        if m["h"]<5*size[0]*.5 or not name.startswith(m.get("part","")): continue
        b=letters5.word(m["t"]); W=b.shape[1]*e/2+e; i,j=m["i"],m["j"]
        if hi[i]<m["x"]-W or lo[i]>m["x"]+W or hi[j]<m["y"]-3.5*e or lo[j]>m["y"]+3.5*e: continue
        if big is None: big=np.repeat(np.repeat(t,K,0),K,1); pos,nrm=spots(Q*K,P,N,w*K,h*K)
        f=-1 if m["turn"] else 1; c=np.floor((np.nan_to_num(pos[...,i],nan=1e6)-m["x"])*m["fl"]*f/e+b.shape[1]/2).astype(int); r=np.floor(2.5-(np.nan_to_num(pos[...,j],nan=1e6)-m["y"])*m["up"]*f/e).astype(int)
        k=(c>=0)&(c<b.shape[1])&(r>=0)&(r<5)&(nrm[...,m["n"]]*(m["sg"] or 1)>.25)&(np.abs(np.nan_to_num(pos[...,m["n"]]))>=m.get("min",0)-.01); k[k]=b[r[k],c[k]]; big[k,:3]=lively(np.array(m["col"],np.float32)[None])[0]
    return t if big is None else big
def wipe(img,own,box,mine,Q,P,N,part,names,marks):
    """Smooth letters are taken off the sheet, the paint around them closes over the spot."""
    for i,q_ in enumerate(mine):
        nm=names[part[q_[0]]]; L=[m for m in marks if nm.startswith(m["part"])]
        if not L or "@glass" in nm: continue
        p=P[q_].reshape(-1,3); lo,hi=p.min(0),p.max(0); L=[m for m in L if hi[2]>m["x"]-m["box"][0] and lo[2]<m["x"]+m["box"][0] and hi[1]>m["box"][2] and lo[1]<m["box"][1] and max(-lo[0],hi[0])>m["min"]]
        if not L: continue
        (x0,y0),(x1,y1)=box[i]; pos,nrm=spots(Q[q_]-(x0,y0),P[q_],N[q_],x1-x0,y1-y0); X,Y,Z=[np.nan_to_num(pos[...,k],nan=1e6) for k in range(3)]; k=np.zeros(X.shape,bool)
        for m in L: k|=(np.abs(Z-m["x"])<m["box"][0])&(Y<m["box"][1])&(Y>m["box"][2])&(np.abs(X)>m["min"]-.01)&(X*m["sg"]>0)&(np.abs(X)<1e5)
        if k.any():
            a=img[y0:y1,x0:x1]; k=cv2.dilate(k.astype(np.uint8),np.ones((3,3),np.uint8)); ys,xs=np.nonzero(k); r=14; u0,u1,v0,v1=max(0,xs.min()-r),xs.max()+r,max(0,ys.min()-r),ys.max()+r; b=np.clip(a[v0:v1,u0:u1,:3],0,255).astype(np.uint8); g=(k[v0:v1,u0:u1]>0)|(own[y0:y1,x0:x1][v0:v1,u0:u1]!=i); z=cv2.inpaint(b,g.astype(np.uint8),4,cv2.INPAINT_TELEA); w=k[v0:v1,u0:u1]>0; a[v0:v1,u0:u1,:3][w]=z[w]
def tablet(text,Q,P,N,lie,bg=None,fg=None):
    """A number plate or a lit sign."""
    if bg and np.ptp(P[...,0])<3.6*np.ptp(P[...,1]): text=text.split()[0]
    ru=not bg and len(text.replace(" ",""))==6 and text[1:].strip()[:3].isdigit()
    if ru: b=letters5.plate(text)
    else: a=letters5.word(text.replace(" ","") if len(text)>7 and not bg else text); b=np.zeros((7,a.shape[1]+4),int); b[1:6,2:-2]=a
    H,W=b.shape; w,h=(W*2,H*2) if lie else (H*2,W*2); pos,nrm=spots(Q*(w,h),P,N,w,h); X,Y=pos[...,0],pos[...,1]; ok=~np.isnan(X)
    if not ok.any(): return None
    x0,x1,y0,y1=P[...,0].min(),P[...,0].max(),P[...,1].min(),P[...,1].max(); a=np.where(ok,(X-x0)/max(1e-6,x1-x0),0); a=a if nrm[ok][:,2].mean()>0 else 1-a; v=np.where(ok,1-(Y-y0)/max(1e-6,y1-y0),0)
    k=b[np.clip((v*H).astype(int),0,H-1),np.clip((a*W).astype(int),0,W-1)]; o=np.full((h,w,4),255,np.uint8); o[...,:3]=np.array((bg or (226,226,218),fg or (24,24,28),(110,112,116)),np.uint8)[k]; return o
STILL=("body","mesh","hull","inside")
def backs(P,n,pt,names):
    """1 for every quad nobody ever sees from behind, because what is behind it is closed on all sides: the game leaves it out when it is turned away. Parts that move are
    judged by themselves, the hull with everything that stands on it."""
    g=np.cross(P[:,2]-P[:,0],P[:,3]-P[:,1]); g/=np.maximum(1e-12,np.linalg.norm(g,axis=1,keepdims=True)); d=(g*n).sum(1); g*=np.where(d<0,-1,1)[:,None]; tri=lambda z:np.ascontiguousarray(np.concatenate([z[:,[0,1,2]],z[:,[0,2,3]]]).astype(np.float32))
    one=np.zeros(len(P),np.uint8); clear=np.array([("@glass" in x) for x in names]); p=blocky.p
    for i,x in enumerate(names):
        w=pt==i
        if clear[i] or not w.any(): continue
        T=tri(P[~clear[pt] if x in STILL else w]); Q=np.ascontiguousarray(P[w].astype(np.float32)); K=np.ascontiguousarray(g[w].astype(np.float32)); o=np.zeros(len(Q),np.uint8); blocky.L.shut(p(T),len(T),p(Q),p(K),len(Q),48,p(o)); one[w]=o
    one[np.abs(d)<.3]=0; return one
def pack(want):
    """Shelves, the tall ones laid down: which are turned, where each one goes, how large the sheet has to be."""
    c=len(want); turn=want[:,1]>want[:,0]; wh=np.where(turn[:,None],want[:,::-1],want); order=np.lexsort((-wh[:,0],-wh[:,1])); Z=32; W=wh.tolist()
    while True:
        x=y=row=0; at=np.zeros((c,2),int); ok=True
        for i in order:
            w,h=W[i]
            if x+w>Z: x=0; y+=row; row=0
            if w>Z or y+h>Z: ok=False; break
            at[i]=(x,y); x+=w; row=max(row,h)
        if ok: return turn,wh,at,Z
        Z=Z*2
BOOK=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"words.json")))      # words painted on the smooth skins of the older machines, see meshlib.wordbook
STEPS=8; GRAIN=.07; LINE=5.; FAR=float(os.environ.get("FAR","1.5")); FARSAG=float(os.environ.get("FARSAG",".36")); MOST=int(os.environ.get("MOST","9000")); NETS=set()      # how much a fold may spoil and how far off the old surface the new one may lie, in pixels; more faces than MOST and a machine is folded
def average(a,ok,line):
    """Many little points to one pixel. a: h,w,k,4  ok: h,w,k. Dark lines are kept, they are what gives a door its edge."""
    d=ok.sum(2); m=(a*ok[...,None]).sum(2)/np.maximum(d,1e-4)[...,None]; bad=d<1e-3
    if line: l=a[...,:3].mean(-1); u=m[...,:3].mean(-1)[...,None]; e=(u-l)/(u+7); q=ok*(1+line*np.where(e>.12,e,0)+line*.35*np.where(e<-.25,-e,0)); m=np.where(bad[...,None],m,(a*q[...,None]).sum(2)/np.maximum(q.sum(2),1e-4)[...,None])
    return m,bad
def spread(b,bad):
    """The colour of the neighbours for whatever has none."""
    if not bad.any() or bad.all(): return b
    g=(~bad).astype(np.float32); h,w=bad.shape
    for _ in range(max(h,w)):
        if g.all(): break
        k=cv2.blur(g,(3,3),borderType=cv2.BORDER_CONSTANT).reshape(h,w); s=cv2.blur(b*g[...,None],(3,3),borderType=cv2.BORDER_CONSTANT).reshape(h,w,-1); new=(g==0)&(k>1e-3); b[new]=s[new]/k[new][:,None]; g[new]=1
    return b
def tones(b,al,rs,grain,steps):
    """The last touch: steps of light and shade, the hue stays; one looks through glass, not at it."""
    h,w=b.shape[:2]; b[...,3]=al[0] if al.min()==al.max() else np.where(b[...,3]>=236,255,b[...,3])
    if al.max()<250: b[...,:3]=b[...,:3].mean((0,1),keepdims=True)
    else: q=b[...,:3].mean(-1,keepdims=True); z=1+(rs.random((h,w,1))-.5)*2*grain; st=steps*np.clip(q/90,.45,1); b[...,:3]*=(np.floor(q*z/st)+.5)*st/np.maximum(q,1)
    return np.clip(b,0,255).astype(np.uint8)
def unit(g): return g/np.maximum(np.linalg.norm(g,axis=1,keepdims=True),1e-12)
ROUND=("wheel","rwheel","fwheel","road","idler","sprocket","roller","mrotor","trotor","hub","reel")
CLEAR=("disc","hud","beam","scope","glow","flame")                          # what stays see-through from afar
AWAY=("inside","driver","seat","pilot","copilot","swheel","stick","yoke","dash","gunner","commander","cable")      # what nobody can make out from afar
def fold(P,n,src,cost,off,tiny,away):
    """The triangles of one part, fewer of them. -> places, corners, the quads they came from"""
    V,F,of,_=lowpoly.tris(P,n)
    if not len(F): return None
    t=lowpoly.thick(V,F); lim=np.maximum(.02,np.minimum(off,.6*t)) if away else np.minimum(off,np.maximum(.0025,.3*t)); V,F,fr=lowpoly.fold(V,F,cost,lim); of=of[fr]      # rods and panes stay as thick as they are
    if len(F) and tiny: l=lowpoly.shells(F,len(V)); d=np.sort(lowpoly.boxes(V,F,l),1); k=((d[:,2]>tiny)&((d[:,2]>tiny*3)|(d[:,0]>tiny*.45)))[l] if away else (d[:,2]>tiny)[l]; F,of=F[k],of[k]
    return (V,F,src[of]) if len(F) else None
def wheel(P,sides=10):
    """From afar a wheel is a prism. None where these are not one wheel (or two on one axle)."""
    lo,hi=P.reshape(-1,3).min(0),P.reshape(-1,3).max(0); d=hi-lo
    if not(.9<d[1]/max(1e-6,d[2])<1.11 and d[0]<1.6*d[1]): return None
    r=d[1]/2*.99; a=(np.arange(sides)+.5)*2*np.pi/sides; ring=np.stack([(lo+hi)[1]/2-np.cos(a)*r,(lo+hi)[2]/2+np.sin(a)*r],1); V=np.concatenate([np.concatenate([np.full((sides,1),x),ring],1) for x in(lo[0],hi[0])]); F=[]
    for i in range(sides): j=(i+1)%sides; F+=[(i,j,sides+j),(i,sides+j,sides+i)]
    for i in range(1,sides-1): F+=[(0,i+1,i),(sides,sides+i,sides+i+1)]
    F=np.array(F,np.int32); g=np.cross(V[F[:,1]]-V[F[:,0]],V[F[:,2]]-V[F[:,0]]); out=V[F].mean(1)-(lo+hi)/2; b=(g*out).sum(1)<0; F[b]=F[b][:,::-1]; return V,F
def plate(P):
    """From afar two links of a track are one: a belt of four sides, twice as long as a link."""
    lo,hi=P.reshape(-1,3).min(0),P.reshape(-1,3).max(0); c=(lo+hi)/2; lo[2],hi[2]=c[2]-(hi[2]-lo[2])*.98,c[2]+(hi[2]-lo[2])*.98; V=np.array([(x,y,z) for x in(lo[0],hi[0]) for y in(lo[1],hi[1]) for z in(lo[2],hi[2])])
    F=np.array([(0,1,3),(0,3,2),(4,6,7),(4,7,5),(2,3,7),(2,7,6),(0,4,5),(0,5,1)],np.int32); g=np.cross(V[F[:,1]]-V[F[:,0]],V[F[:,2]]-V[F[:,0]]); b=(g*(V[F].mean(1)-c)).sum(1)<0; F[b]=F[b][:,::-1]; return V,F
def across(V,F): return unit(np.cross(V[F[:,1]]-V[F[:,0]],V[F[:,2]]-V[F[:,0]]))
def work(key,out=A,n=None,line=LINE,grain=GRAIN,steps=STEPS,src=A,far=True):
    if open(src+"/textures/entity/%s_mesh.skin"%key,"rb").read(4)==b"\x89PNG" and not FORCE: print(key,"is in pixels already"); return
    V,T,N,F,G=read(key,src); img=np.array(shrink.load(src+"/textures/entity/%s_mesh.skin"%key)); S=img.shape[0]; assert img.shape[1]==S
    global LARGEST; flat=lambda z:flat_(z,2. if size<24 else 4.)               # the long curves of a ship take more tones, or its side looks like a quilt
    size=np.ptp(V[np.unique(F[:,:,0])],0).max(); LARGEST=2048 if size>40 else 1024; n=n or FINE.get(key) or grain_of(size); uv=T[F[:,:,1]].copy(); uv[...,1]=1-uv[...,1]; P=V[F[:,:,0]]; m=len(F); N0=N[F[:,:,2]]; nq=unit(N0.mean(1))
    part=np.zeros(m,int)
    for i,(nm,b) in enumerate(G): part[b:]=i
    names=[a for a,b in G]; mid=np.clip((uv.mean(1)*S).astype(int),0,S-1); clearq=img[mid[:,1],mid[:,0],3]<250      # one sees through these
    q=np.round(uv*S*8).astype(np.int64)+64; _,f=np.unique(q[...,0]*(1<<24)+q[...,1],return_inverse=True); f=f.reshape(m,4); k=f.max()+1
    _,lab=connected_components(coo_matrix((np.ones(3*m,np.int8),(np.repeat(f[:,0],3),f[:,1:].reshape(-1))),shape=(k,k)),directed=False); lab=lab[f[:,0]]; _,lab=np.unique(lab,return_inverse=True); c=lab.max()+1
    lo=np.full((c,2),9.); hi=np.full((c,2),-9.)
    for i in range(4): np.minimum.at(lo,lab,uv[:,i]); np.maximum.at(hi,lab,uv[:,i])
    # how many metres a step along the sheet is, both ways
    L=np.zeros((c,2)); D=np.zeros((c,2))
    for i in range(4):
        d=np.abs(uv[:,(i+1)%4]-uv[:,i]); l=np.linalg.norm(P[:,(i+1)%4]-P[:,i],axis=1)
        for a in(0,1): s=(d[:,a]>4*d[:,1-a])&(l>1e-6); np.add.at(L[:,a],lab[s],l[s]); np.add.at(D[:,a],lab[s],d[s,a])
    mean=np.sqrt(np.bincount(lab,.5*np.linalg.norm(np.cross(P[:,2]-P[:,0],P[:,3]-P[:,1]),axis=1),c)/np.maximum(np.bincount(lab,.5*np.abs((uv[:,2,0]-uv[:,0,0])*(uv[:,3,1]-uv[:,1,1])-(uv[:,2,1]-uv[:,0,1])*(uv[:,3,0]-uv[:,1,0])),c),1e-14)); M=np.where(D>1e-9,L/np.maximum(D,1e-12),mean[:,None])
    box=np.stack([np.floor(lo*S+.02),np.ceil(hi*S-.02)],1).astype(int); box=np.clip(box,0,S); box[:,1]=np.maximum(box[:,1],box[:,0]+1); box[:,0]=np.minimum(box[:,0],S-1); box[:,1]=np.minimum(box[:,1],S)
    # which texel belongs to whom
    own=np.full((S,S),-1,np.int32); pts=np.round((uv*S-.5)*16).astype(np.int32)
    for i in range(m): cv2.fillConvexPoly(own,pts[i],int(lab[i]),cv2.LINE_8,4)
    kind=[""]*c; words={}
    if os.path.exists(RAW+"/%s.json"%key) and src==A:
        at_={(int(x),int(y)):k_ for x,y,w,h,k_ in json.load(open(RAW+"/%s.json"%key))}; kind=[at_.get((int(round(lo[i,0]*S)),int(round(lo[i,1]*S))),"") for i in range(c)]
        at_l=json.load(open(RAW+"/%s.json"%key)); B_=np.array([z[:4] for z in at_l],float)      # a patch with a window cut out of it starts elsewhere than the whole one did
        for i in [i for i in range(c) if not kind[i]]:
            x_,y_=lo[i]*S; z=np.flatnonzero((B_[:,0]<=x_+1)&(B_[:,1]<=y_+1)&(B_[:,0]+B_[:,2]>=hi[i,0]*S-1)&(B_[:,1]+B_[:,3]>=hi[i,1]*S-1))
            if len(z): kind[i]=at_l[z[0]][4]
        if os.path.exists(RAW+"/%s.words.json"%key): words=json.load(open(RAW+"/%s.words.json"%key))
    takes=lambda k:k.startswith("paint") or k in words.get("on",())                 # what a word may be written on
    old=BOOK.get(key) if not words.get("marks") else None
    if old:                                                                      # machines whose letters are painted on: these come off, ours go on
        L_=[]
        for q in old: w=letters5.word(q["t"]).shape[1]; e_=max([v for v in(1/32,3/64,1/16,3/32,1/8,5/32,3/16) if v*w<=q["w"]*1.05 and 5*v<=q["h"]*1.25] or [1/32]); h_=5*e_; L_+=[dict(t=q["t"],i=2,j=1,n=0,sg=g,x=q["z"],y=q["y"]-.46*q["h"],h=h_,turn=False,fl=-g,up=1,col=q["c"],e=e_,part=q["p"],min=q["x"],box=(q["w"]/2+.02,q["y"]-.10*q["h"],q["y"]-.88*q["h"])) for g in(-1,1)]
        words=dict(signs={},on=("","era","tube","tarp","canvas","dark"),marks=L_)
    o_=np.argsort(lab,kind="stable"); e_=np.searchsorted(lab[o_],np.arange(c+1)); mine=[o_[e_[i]:e_[i+1]] for i in range(c)]
    src_=img.astype(np.float32); src_[...,:3]=lively(src_[...,:3]); rs=np.random.default_rng(zlib.crc32(key.encode()))
    if old: wipe(src_,own,box,mine,uv*S,P,N0,part,names,words["marks"])
    A0=thin.work(P,uv,N0,lab,TOL*min(2.5,max(.4,size/5))) if key not in WHOLE else (P,uv,N0,np.arange(m)); most=MOST+max(0,size-14)*120; nets=len(A0[0])<=most or key in NETS
    # small things that have to be read keep their faces and get finer pixels: number plates, dials, gauges, lit signs. A machine that is light enough keeps all of them
    glass=np.zeros(c,bool); glass[lab[clearq]]=True
    def pieces(n):
        done={}
        for i in range(c):
            (x0,y0),(x1,y1)=box[i]; a_=(hi-lo)[i]*M[i]; w,h=np.minimum(np.maximum(1,np.round(a_*n)),(x1-x0,y1-y0)).astype(int)
            sign=words.get("signs",{}).get(kind[i]) or (words.get("number") and [words["number"]] if kind[i]=="number" else None) if words else None
            if sign:
                q_=mine[i]; t_=tablet(sign[0],(uv[q_]-lo[i])/(hi[i]-lo[i]),P[q_],N0[q_],np.abs(np.corrcoef(uv[q_][...,0].reshape(-1),P[q_][...,0].reshape(-1))[0,1])>.5,*sign[1:])
                if t_ is not None: done[i]=t_; continue
            small=n==16 and .0015<a_[0]*a_[1]<.40 and not kind[i].startswith("paint") and w*h*4<=(x1-x0)*(y1-y0)
            if not(nets or small or glass[i]): continue
            a=src_[y0:y1,x0:x1]; ok=(own[y0:y1,x0:x1]==i).astype(np.float32)
            if ok.sum()<1: ok[:]=1
            if glass[i] and a[...,3][ok>0].max()<250: done[i]=np.clip((a*ok[...,None]).sum((0,1),keepdims=True)/ok.sum(),0,255).astype(np.uint8); done[i][...,3]=a[...,3][ok>0][0]; continue      # one looks through glass, not at it
            R=lambda z:cv2.resize(z,(int(w),int(h)),interpolation=cv2.INTER_AREA).reshape(h,w,-1); d=R(ok); b=R(a*ok[...,None])/np.maximum(d,1e-4); k_=1
            if small: u=cv2.resize(b[...,:3].mean(-1),(x1-x0,y1-y0),interpolation=cv2.INTER_NEAREST); r_=np.sqrt((((a[...,:3].mean(-1)-u)*ok)**2).sum()/ok.sum()); k_=min(4 if r_>44 else 2,(x1-x0)//w,(y1-y0)//h) if r_>26 else 1
            if k_>1: w,h=w*k_,h*k_; d=R(ok); b=R(a*ok[...,None])/np.maximum(d,1e-4)
            elif not(nets or glass[i]): continue
            bad=d[...,0]<.02
            if line and (x1-x0)*(y1-y0)>4*w*h: u=cv2.resize(b[...,:3].mean(-1),(x1-x0,y1-y0),interpolation=cv2.INTER_NEAREST); e=(u-a[...,:3].mean(-1))/(u+7); q=ok*(1+line*np.where(e>.12,e,0)+line*.35*np.where(e<-.25,-e,0)); b=np.where(bad[...,None],b,R(a*q[...,None])/np.maximum(R(q),1e-4))
            t_=tones(spread(b,bad),a[...,3][ok>0] if (ok>0).any() else a[...,3].reshape(-1),rs,grain,steps)
            if words and takes(kind[i]) and words["marks"]: q_=mine[i]; t_=write(t_,(uv[q_]-lo[i])/(hi[i]-lo[i])*(w,h),P[q_],N0[q_],words["marks"],n,names[part[q_[0]]])
            done[i]=t_
        return done
    tri=lambda z:np.concatenate([z[:,[0,1,2]],z[:,[0,2,3]]]); still=[x in STILL for x in names]; nn_=len(names); flatly=set()
    def parts(todo,cost,off,tiny,away,look=True):
        """Every part folded, glass and the rest apart; what nobody can see is gone."""
        R={}
        for i,nm in enumerate(names):
            base=nm.split("@")[0]
            if away and nm.split("@")[0].rstrip("0123456789").startswith(AWAY): continue
            for cl in(0,1):
                w=np.flatnonzero((part==i)&todo&(clearq==bool(cl))); ring=nm.startswith(ROUND) and not away
                if away and len(w) and not cl and base in("link","wheel","rwheel","fwheel","road","idler","sprocket","roller","wheel_l","wheel_r","wheel_nose"):
                    q=plate(P[w]) if base=="link" else wheel(P[w])
                    if q: v_,f_=q; R[i,cl]=(v_,f_,w[np.zeros(len(f_),int)]); flatly.add(i); continue
                if len(w): k=fold(P[w],nq[w],w,cost*(.12 if ring else 1),off*(.4 if ring else 1),tiny,away); k and R.__setitem__((i,cl),k)
        if not look: return R                                                  # only to count them
        hull=[V[F] for (i,cl),(V,F,o) in R.items() if still[i] and not cl]
        if not away: rest=np.flatnonzero(~todo&~clearq&np.array(still)[part]); hull.append(tri(P[rest]))
        for (i,cl),(V,F,o) in list(R.items()):
            if cl: continue
            occ=np.concatenate(hull) if still[i] else V[F]; k=~lowpoly.buried(occ,V[F][:,[0,1,2,2]],across(V,F),64 if size<30 else 40,max(.12,size/110)); R[i,cl]=(V,F[k],o[k])
        return {k:v for k,v in R.items() if len(v[1])}
    def coat(R,n,S_,line,grain,away,X,tiles):
        """The folded parts laid out and coloured."""
        s=1./n
        for i,nm in enumerate(names):
            if away and not any((i,cl) in R for cl in(0,1)): w=np.flatnonzero(part==i)[:1]; X.append((np.repeat(P[w,:1],4,1),np.zeros((1,4,2)),np.zeros(1,int),np.array([[0.,1.,0.]]),np.array([i+nn_]))); continue      # a mark: nothing to be drawn
            for cl in(0,1):
                if (i,cl) not in R: continue
                v,f,of=R[i,cl]; g=across(v,f); fn=flat_(g); ax=lowpoly.way(fn); ch,cc=lowpoly.charts(v,f,ax,s,LARGEST-2); tl=lowpoly.tiles(v,f,ch,ax,cc,s); pos,tr,fl,off=lowpoly.points(v,f,ch,ax,tl,s,S_); on=fl>0
                w=np.flatnonzero((part==i)&(clearq==bool(cl))); t_=tri(P[w]); q_=np.concatenate([w,w]); g_=np.cross(t_[:,1]-t_[:,0],t_[:,2]-t_[:,0]); k=np.linalg.norm(g_,axis=1)>1e-10; g_=unit(g_); g_*=np.where((g_*nq[q_]).sum(1)<0,-1,1)[:,None]
                u_,b_=lowpoly.colours(t_[k],g_[k],np.concatenate([uv[w][:,[0,1,2]],uv[w][:,[0,2,3]]])[k].reshape(-1,6),pos[on],g[tr[on]],.3 if away and i in flatly else min(.05,s*.8))
                q_=q_[k][np.maximum(b_,0)]; x_,y_=[np.clip((u_[:,z]*S).astype(int),0,S-1) for z in(0,1)]; no=own[y_,x_]!=lab[q_]; x_[no],y_[no]=mid[q_[no],0],mid[q_[no],1]; col=np.zeros((len(pos),4),np.float32); col[on]=src_[y_,x_]      # never the colour of a neighbour on the old sheet
                pr,o1=lowpoly.pairs(f,np.unique(np.concatenate([np.round(fn*10),ch[:,None]],1),axis=0,return_inverse=True)[1].reshape(-1)); Q=v[pr]; fq=flat(unit(np.cross(Q[:,2]-Q[:,0],Q[:,3]-Q[:,1]))); c1=ch[o1]; U=lowpoly.UV[ax[o1]//2]; r=np.arange(len(pr))[:,None]; e=np.arange(4)[None]; R_=np.stack([Q[r,e,U[:,:1]],Q[r,e,U[:,1:]]],-1)*n; R_=(R_-tl[c1][:,None,:2])/tl[c1][:,None,2:]
                first=len(tiles); order=np.argsort(c1,kind="stable"); cut=np.searchsorted(c1[order],np.arange(cc+1)); dark=cl and away and not nm.startswith(CLEAR)
                for j in range(cc):
                    w_,h_=tl[j,2:]; a=col[off[j]:off[j+1]].reshape(h_,S_,w_,S_,4).transpose(0,2,1,3,4).reshape(h_,w_,S_*S_,4); fj=fl[off[j]:off[j+1]].reshape(h_,S_,w_,S_).transpose(0,2,1,3).reshape(h_,w_,S_*S_)
                    full=(fj==2).any(2); ok=np.where(full[...,None],fj==2,fj==1).astype(np.float32); m_,bad=average(a,ok,0 if cl else line); al=a[...,3][ok>0]; al=al if len(al) else np.array([255.])
                    if dark: al=np.array([255.]); m_[...,:3]=m_[...,:3]*.30+np.array([16,21,25]); m_[...,3]=255
                    t=tones(spread(m_,bad),al,rs,grain,steps); mj=order[cut[j]:cut[j+1]]
                    if words and words["marks"] and not away and not cl and len(mj) and np.average([takes(kind[lab[z]]) for z in of[o1[mj]]],weights=1e-9+np.linalg.norm(np.cross(Q[mj][:,2]-Q[mj][:,0],Q[mj][:,3]-Q[mj][:,1]),axis=1))>.4: t=write(t,R_[mj]*(w_,h_),Q[mj],np.repeat(fq[mj][:,None],4,1),words["marks"],n,nm)
                    tiles.append(t)
                X.append((Q,R_,c1+first,fq,np.full(len(pr),i+(nn_ if away else 0))))
    while np.maximum(1,np.round((hi-lo)*M*n)).prod(1).sum()>LARGEST**2*.80 or ((hi-lo)*M*n).max()>LARGEST: n*=.92      # a first guess for the giants
    S_=6 if size<14 else 4 if size<34 else 3
    while True:                                                                 # a sheet has its limits: giants get coarser pixels
        done=pieces(n); keep=np.ones(m,bool) if nets else np.isin(lab,list(done)); tiles=[done[i] for i in done]; num={i:j for j,i in enumerate(done)}; X=[]      # faces: places, where on their tile, which tile, normal, name
        if keep.any():
            P_,uv_,N_,of=A0 if nets else thin.work(P[keep],uv[keep],N0[keep],lab[keep],TOL*min(2.5,max(.4,size/5))); of=of if nets else np.flatnonzero(keep)[of]; l=lab[of]
            X.append((P_,(uv_-lo[l][:,None])/np.maximum(hi-lo,1e-9)[l][:,None],np.array([num[i] for i in l]),flat(unit(N_.mean(1))),part[of]))
        if not nets:
            for fine,sag in((.004,.07),(.010,.10),(.025,.13),(.05,.16),(.08,.20),(.14,.25)):      # as little as it takes
                if sum(len(k[1]) for k in parts(~keep,fine/n**4,sag/n,.45/n,False,False).values())*.56+keep.sum()*.8<most: break
            near=parts(~keep,fine/n**4,sag/n,.45/n,False)
            coat(near,n,S_,line,grain,False,X,tiles)
        if far: coat(parts(np.ones(m,bool),FAR/(n/2)**4,FARSAG*2/n,3./n,True),n/2,S_,line*.4,grain*.8,True,X,tiles)
        want=np.array([(t.shape[1],t.shape[0]) for t in tiles])
        if want.prod(1).sum()<LARGEST**2 and want.max()<=LARGEST and pack(want)[3]<=LARGEST: break
        n*=.92
    P,r,lab,fn,pt=[np.concatenate(x) for x in zip(*X)]; m=len(P); all_n=names+[a+"~" for a in names]; one=np.zeros(m,np.uint8)
    for z in(0,1):
        w=(pt>=nn_)==(z==1)
        if w.any(): one[w]=backs(P[w],fn[w],pt[w]-z*nn_,names)
    if far:                                                                     # where little is saved the near one stays
        cnt=np.bincount(pt,minlength=2*nn_); drop=[i for i in range(nn_) if cnt[i+nn_]>max(1,.7*cnt[i])]; w=~np.isin(pt,[i+nn_ for i in drop]); P,r,lab,fn,pt,one=[x[w] for x in(P,r,lab,fn,pt,one)]
        u=np.unique(lab); lab=np.searchsorted(u,lab); tiles=[tiles[i] for i in u]; want=want[u]; m=len(P)
    o_=np.lexsort((one,pt)); P,r,lab,fn,pt,one=[x[o_] for x in(P,r,lab,fn,pt,one)]
    # a small sheet: the tall ones lie down
    turn,wh,at,Z=pack(want)
    sheet=np.zeros((Z,Z,4),np.uint8); sheet[...,3]=255; sheet[...,:3]=90
    for i,t in enumerate(tiles): t=t.transpose(1,0,2) if turn[i] else t; x,y=at[i]; sheet[y:y+t.shape[0],x:x+t.shape[1]]=t
    e=.05; r=np.where(turn[lab][:,None,None],r[...,::-1],r); w_=wh[lab][:,None]; nuv=(at[lab][:,None]+np.clip(r*w_,e,w_-e))/Z
    un,ni=np.unique(np.round(fn,3),axis=0,return_inverse=True); ni=np.repeat(ni.reshape(-1,1),4,1)
    ut,ti=np.unique(np.round(nuv.reshape(-1,2)*Z*64).astype(np.int64),axis=0,return_inverse=True); ti=ti.reshape(m,4); uv_,vi=np.unique(np.round(P.reshape(-1,3)*1e5).astype(np.int64),axis=0,return_inverse=True); vi=vi.reshape(m,4)
    os.makedirs(out+"/meshes",exist_ok=True); os.makedirs(out+"/textures/entity",exist_ok=True); o=io.StringIO()
    np.savetxt(o,uv_/1e5,"v %.5f %.5f %.5f"); np.savetxt(o,np.stack([ut[:,0]/(Z*64.),1-ut[:,1]/(Z*64.)],1),"vt %.6f %.6f"); np.savetxt(o,un,"vn %.3f %.3f %.3f"); J=np.stack([vi,ti,ni],-1).reshape(m,12)+1
    for i,nm in enumerate(all_n):
        if (pt==i).any():
            o.write("g %s\n"%nm)
            for k in(0,1):
                w=(pt==i)&(one==k)
                if w.any(): o.write("s %d\n"%k); np.savetxt(o,J[w],"f %d/%d/%d %d/%d/%d %d/%d/%d %d/%d/%d")
    p=out+"/meshes/%s.obj"%key
    if os.path.islink(p): os.remove(p)
    open(p,"w").write(o.getvalue()); p=out+"/textures/entity/%s_mesh.skin"%key
    if os.path.islink(p): os.remove(p)
    was=os.path.getsize(src+"/textures/entity/%s_mesh.skin"%key)>>10; save(sheet,p)
    q=out+"/meshes/%s_parts.json"%key; js=json.load(open(src+"/meshes/%s_parts.json"%key)); js.pop("afar",None)
    if (pt>=nn_).any(): js["afar"]=round(34*16/n,1)                             # from here on two pixels fall on one of the screen
    if os.path.islink(q): os.remove(q)
    json.dump(js,open(q,"w"),ensure_ascii=False,separators=(",",":"))
    print("%-11s %.1f m, %d -> %d faces (%.0f%% shut behind), from afar %d, %.3g pixels to a block, %d pieces, sheet %d -> %d px, skin %d -> %d KB"%(key,size,len(F),(pt<nn_).sum(),100*one[pt<nn_].mean(),(pt>=nn_).sum(),n,len(tiles),S,Z,was,os.path.getsize(p)>>10),flush=True)
if __name__=="__main__":
    a=sys.argv[1:]; out=A
    if a[:1]==["-o"]:
        out=a[1]+"/src/main/resources/assets/monolith_f35b"; a=a[2:]; os.makedirs(out,exist_ok=True); os.makedirs(os.path.join(out,"../../../../../tools"),exist_ok=True); t=os.path.normpath(os.path.join(out,"../../../../../tools"))
        for f in os.listdir(H):
            if f!="__pycache__" and not os.path.lexists(t+"/"+f): os.symlink(H+"/"+f,t+"/"+f)
    for k in a: work(k,out,far=k not in WHOLE)
