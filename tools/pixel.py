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
import json,shrink,thin,letters5,blocky
RAW=os.environ.get("RAW","/tmp/raw")
A=os.path.normpath(os.path.join(H,"../src/main/resources/assets/monolith_f35b"))
DEBUG=os.environ.get("DEBUG"); TOL=float(os.environ.get("TOL",".0045")); WHOLE=set(); FORCE=os.environ.get("FORCE")
def lively(c,sat=1.2,gain=1.06,gam=.80):
    """The colours of the game are brighter than those of a photograph."""
    g=c.mean(-1,keepdims=True); return np.clip(255*(np.clip(g+(c-g)*sat,0,255)/255)**gam*gain,0,255)
def flat(n,k=2.):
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
LARGEST=1024                                                               # a sheet is never bigger; giants get coarser pixels instead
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
def write(t,Q,P,N,marks,n):
    """Words on a painted panel: the paint stays as coarse as it is, the letters are a little finer."""
    h,w=t.shape[:2]; lo,hi=P.reshape(-1,3).min(0),P.reshape(-1,3).max(0); K=4; big=None
    for m in marks:
        size=[v for v in(1/64,1/32,3/64,1/16,3/32,1/8,3/16) if v>=1/(2*n)-1e-9]; e=min(size,key=lambda v:abs(v-m["h"]/5*1.04))
        if m["h"]<5*size[0]*.5: continue
        b=letters5.word(m["t"]); W=b.shape[1]*e/2+e; i,j=m["i"],m["j"]
        if hi[i]<m["x"]-W or lo[i]>m["x"]+W or hi[j]<m["y"]-3.5*e or lo[j]>m["y"]+3.5*e: continue
        if big is None: big=np.repeat(np.repeat(t,K,0),K,1); pos,nrm=spots(Q*K,P,N,w*K,h*K)
        f=-1 if m["turn"] else 1; c=np.floor((np.nan_to_num(pos[...,i],nan=1e6)-m["x"])*m["fl"]*f/e+b.shape[1]/2).astype(int); r=np.floor(2.5-(np.nan_to_num(pos[...,j],nan=1e6)-m["y"])*m["up"]*f/e).astype(int)
        k=(c>=0)&(c<b.shape[1])&(r>=0)&(r<5)&(nrm[...,m["n"]]*(m["sg"] or 1)>.25); k[k]=b[r[k],c[k]]; big[k,:3]=lively(np.array(m["col"],np.float32)[None])[0]
    return t if big is None else big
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
def work(key,out=A,n=None,line=5.,grain=.07,steps=8,src=A,planes=True):
    if open(src+"/textures/entity/%s_mesh.skin"%key,"rb").read(4)==b"\x89PNG" and not FORCE: print(key,"is in pixels already"); return
    V,T,N,F,G=read(key,src); img=np.array(shrink.load(src+"/textures/entity/%s_mesh.skin"%key)); S=img.shape[0]; assert img.shape[1]==S
    size=np.ptp(V[np.unique(F[:,:,0])],0).max(); n=n or FINE.get(key) or grain_of(size); uv=T[F[:,:,1]].copy(); uv[...,1]=1-uv[...,1]; P=V[F[:,:,0]]; m=len(F)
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
    while True:
        want=np.clip(np.round((hi-lo)*M*n),1,None); want=np.minimum(want,np.maximum(1,np.round((hi-lo)*S))).astype(int)
        if want.prod(1).sum()<LARGEST**2 and want.max()<=LARGEST and pack(want)[3]<=LARGEST: break
        n=n*.92
    # which texel belongs to whom
    own=np.full((S,S),-1,np.int32); pts=np.round((uv*S-.5)*16).astype(np.int32)
    for i in range(m): cv2.fillConvexPoly(own,pts[i],int(lab[i]),cv2.LINE_8,4)
    kind=[""]*c; words={}
    if os.path.exists(RAW+"/%s.json"%key) and src==A:
        at_={(int(x),int(y)):k_ for x,y,w,h,k_ in json.load(open(RAW+"/%s.json"%key))}; kind=[at_.get((int(round(lo[i,0]*S)),int(round(lo[i,1]*S))),"") for i in range(c)]
        if os.path.exists(RAW+"/%s.words.json"%key): words=json.load(open(RAW+"/%s.words.json"%key))
    mine=[None]*c
    if words: o_=np.argsort(lab,kind="stable"); e_=np.searchsorted(lab[o_],np.arange(c+1)); mine=[o_[e_[i]:e_[i+1]] for i in range(c)]
    N0=N[F[:,:,2]]; src_=img.astype(np.float32); src_[...,:3]=lively(src_[...,:3]); tiles=[]; rs=np.random.default_rng(zlib.crc32(key.encode()))
    for i in range(c):
        (x0,y0),(x1,y1)=box[i]; w,h=want[i]; a=src_[y0:y1,x0:x1]; w=min(w,x1-x0); h=min(h,y1-y0); ok=(own[y0:y1,x0:x1]==i).astype(np.float32)
        if ok.sum()<1: ok[:]=1
        R=lambda z:cv2.resize(z,(int(w),int(h)),interpolation=cv2.INTER_AREA).reshape(h,w,-1)
        d=R(ok); b=R(a*ok[...,None])/np.maximum(d,1e-4); bad=d[...,0]<.02
        a_=(hi-lo)[i]*M[i]
        sign=words.get("signs",{}).get(kind[i]) or (words.get("number") and [words["number"]] if kind[i]=="number" else None) if words else None
        if sign:
            q_=mine[i]; t_=tablet(sign[0],(uv[q_]-lo[i])/(hi[i]-lo[i]),P[q_],N0[q_],np.abs(np.corrcoef(uv[q_][...,0].reshape(-1),P[q_][...,0].reshape(-1))[0,1])>.5,*sign[1:])
            if t_ is not None: tiles.append(t_); want[i]=(t_.shape[1],t_.shape[0]); continue
        if n==16 and a_[0]*a_[1]<.40 and not kind[i].startswith("paint") and w*h*4<=(x1-x0)*(y1-y0):               # number plates, dials, gauges: small things that have to be read get finer pixels
            u=cv2.resize(b[...,:3].mean(-1),(x1-x0,y1-y0),interpolation=cv2.INTER_NEAREST); r_=np.sqrt((((a[...,:3].mean(-1)-u)*ok)**2).sum()/ok.sum()); k_=1
            if r_>26: k_=min(4 if r_>44 else 2,(x1-x0)//w,(y1-y0)//h)
            if DEBUG and r_>20: print("   piece %d: %.2f x %.2f m, rms %.0f -> x%d"%(i,*a_,r_,k_))
            if k_>1: w,h=w*k_,h*k_; d=R(ok); b=R(a*ok[...,None])/np.maximum(d,1e-4); bad=d[...,0]<.02
        if line and (x1-x0)*(y1-y0)>4*w*h:                                     # dark lines are kept, they are what gives a door its edge
            u=cv2.resize(b[...,:3].mean(-1),(x1-x0,y1-y0),interpolation=cv2.INTER_NEAREST); e=(u-a[...,:3].mean(-1))/(u+7); q=ok*(1+line*np.where(e>.12,e,0)+line*.35*np.where(e<-.25,-e,0)); d2=R(q); b2=R(a*q[...,None])/np.maximum(d2,1e-4); b=np.where(bad[...,None],b,b2)
        if bad.any() and not bad.all():
            g=(~bad).astype(np.float32)
            for _ in range(24):
                if g.all(): break
                k_2=cv2.blur(g,(3,3),borderType=cv2.BORDER_CONSTANT); s=cv2.blur(b*g[...,None],(3,3),borderType=cv2.BORDER_CONSTANT).reshape(h,w,-1); new=(g==0)&(k_2>1e-3); b[new]=s[new]/k_2[new][:,None]; g[new]=1
        al=a[...,3][ok>0] if (ok>0).any() else a[...,3].reshape(-1); b[...,3]=al[0] if al.min()==al.max() else np.where(b[...,3]>=236,255,b[...,3])
        if al.max()<250: b[...,:3]=b[...,:3].mean((0,1),keepdims=True)                                             # one looks through glass, not at it
        else: q_=b[...,:3].mean(-1,keepdims=True); z=1+(rs.random((h,w,1))-.5)*2*grain; st=steps*np.clip(q_/90,.45,1); b[...,:3]*=(np.floor(q_*z/st)+.5)*st/np.maximum(q_,1)      # steps of light and shade, the hue stays
        t_=np.clip(b,0,255).astype(np.uint8)
        if words and kind[i].startswith("paint") and words["marks"]: q_=mine[i]; t_=write(t_,(uv[q_]-lo[i])/(hi[i]-lo[i])*(w,h),P[q_],N0[q_],words["marks"],n)
        tiles.append(t_); want[i]=(t_.shape[1],t_.shape[0])
    N4=N[F[:,:,2]]; of=np.arange(m)
    if TOL>0 and key not in WHOLE:                                             # fewer faces: what is lost is smaller than a tenth of a pixel
        P,uv,N4,of=thin.work(P,uv,N4,lab,TOL*min(2.5,max(.4,size/5))); lab=lab[of]; m=len(P)
    part=np.zeros(len(F),int)
    for i,(nm,b) in enumerate(G): part[b:]=i
    fn=(lambda a:a/np.maximum(np.linalg.norm(a,axis=1,keepdims=True),1e-9))(N4.mean(1)); fn=flat(fn) if planes else fn; one=backs(P,fn,part[of],[a for a,b in G])
    o_=np.lexsort((one,part[of])); one=one[o_]; P,uv,N4,of,lab=P[o_],uv[o_],N4[o_],of[o_],lab[o_]; pt=part[of]
    # a small sheet: the tall ones lie down
    turn,wh,at,Z=pack(want)
    sheet=np.zeros((Z,Z,4),np.uint8); sheet[...,3]=255; sheet[...,:3]=90
    for i in range(c): t=tiles[i].transpose(1,0,2) if turn[i] else tiles[i]; x,y=at[i]; sheet[y:y+t.shape[0],x:x+t.shape[1]]=t
    e=.05; r=(uv-lo[lab][:,None])/np.maximum(hi-lo,1e-9)[lab][:,None]; r=np.where(turn[lab][:,None,None],r[...,::-1],r); w_=wh[lab][:,None]; nuv=(at[lab][:,None]+e+r*(w_-2*e))/Z
    fn=fn[o_]
    if planes: un,ni=np.unique(np.round(fn,3),axis=0,return_inverse=True); ni=np.repeat(ni.reshape(-1,1),4,1)
    else: un,ni=np.unique(np.round(N4.reshape(-1,3),3),axis=0,return_inverse=True); ni=ni.reshape(-1,4)
    ut,ti=np.unique(np.round(nuv.reshape(-1,2)*Z*64).astype(np.int64),axis=0,return_inverse=True); ti=ti.reshape(m,4); uv_,vi=np.unique(np.round(P.reshape(-1,3)*1e5).astype(np.int64),axis=0,return_inverse=True); vi=vi.reshape(m,4)
    os.makedirs(out+"/meshes",exist_ok=True); os.makedirs(out+"/textures/entity",exist_ok=True); g=dict((a,b) for b,a in G); o=io.StringIO()
    np.savetxt(o,uv_/1e5,"v %.5f %.5f %.5f"); np.savetxt(o,np.stack([ut[:,0]/(Z*64.),1-ut[:,1]/(Z*64.)],1),"vt %.6f %.6f"); np.savetxt(o,un,"vn %.3f %.3f %.3f"); J=np.stack([vi,ti,ni],-1).reshape(m,12)+1
    for i,(nm,b) in enumerate(G):
        if (pt==i).any():
            o.write("g %s\n"%nm)
            for k in(0,1):
                w=(pt==i)&(one==k)
                if w.any(): o.write("s %d\n"%k); np.savetxt(o,J[w],"f %d/%d/%d %d/%d/%d %d/%d/%d %d/%d/%d")
    p=out+"/meshes/%s.obj"%key
    if os.path.islink(p): os.remove(p)
    open(p,"w").write(o.getvalue()); p=out+"/textures/entity/%s_mesh.skin"%key
    if os.path.islink(p): os.remove(p)
    save(sheet,p)
    if out!=src:
        q=out+"/meshes/%s_parts.json"%key
        if not os.path.lexists(q): os.symlink(src+"/meshes/%s_parts.json"%key,q)
    print("%-11s %.1f m, %d -> %d faces (%.0f%% shut behind), %.3g pixels to a block, %d pieces, sheet %d -> %d px, skin %d -> %d KB"%(key,size,len(F),m,100*one.mean(),n,c,S,Z,os.path.getsize(src+"/textures/entity/%s_mesh.skin"%key)>>10,os.path.getsize(p)>>10),flush=True)
if __name__=="__main__":
    a=sys.argv[1:]; out=A
    if a[:1]==["-o"]:
        out=a[1]+"/src/main/resources/assets/monolith_f35b"; a=a[2:]; os.makedirs(out,exist_ok=True); os.makedirs(os.path.join(out,"../../../../../tools"),exist_ok=True); t=os.path.normpath(os.path.join(out,"../../../../../tools"))
        for f in os.listdir(H):
            if f!="__pycache__" and not os.path.lexists(t+"/"+f): os.symlink(H+"/"+f,t+"/"+f)
    for k in a: work(k,out)
