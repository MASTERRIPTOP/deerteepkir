# -*- coding: utf-8 -*-
"""Looks into a vehicle from any point: hull mesh with the cabin's cuts, the cabin itself, and a crew of boxes to check the size of things."""
import json,math,os,sys,ctypes,struct,subprocess
import numpy as np
from PIL import Image
H=os.path.dirname(os.path.abspath(__file__)); A=os.path.normpath(os.path.join(H,"..","src","main","resources","assets","monolith_f35b")); SO="/tmp/cab/cabrast.so"
if not os.path.exists(SO): os.makedirs("/tmp/cab",exist_ok=True); subprocess.check_call(["gcc","-O3","-march=native","-ffast-math","-shared","-fPIC",H+"/cabrast.c","-o",SO])
L=ctypes.CDLL(SO); FP=ctypes.POINTER(ctypes.c_float); fp=lambda a:a.ctypes.data_as(FP)
_cache={}
def tex(n):
    if n not in _cache: _cache[n]=np.ascontiguousarray(np.array(Image.open(A+"/textures/entity/"+n+".png").convert("RGBA")))
    return _cache[n]
def obj(k):
    """parts -> (quads, 4, 8): x y z u v nx ny nz"""
    if ("o",k) in _cache: return _cache["o",k]
    V,T,N,F=[],[],[],{}; g="mesh"
    for l in open(A+"/meshes/"+k+".obj"):
        p=l.split()
        if not p: continue
        if p[0]=="v": V.append([float(q) for q in p[1:4]])
        elif p[0]=="vt": T.append([float(p[1]),1-float(p[2])])
        elif p[0]=="vn": N.append([float(q) for q in p[1:4]])
        elif p[0]=="g": g=p[1]
        elif p[0]=="f" and len(p)==5: F.setdefault(g,[]).append([[int(q)-1 for q in c.split("/")] for c in p[1:]])
    V,T,N=np.array(V,np.float32),np.array(T,np.float32),np.array(N,np.float32); R={}
    for g,f in F.items(): f=np.array(f); R[g]=np.concatenate([V[f[...,0]],T[f[...,1]],N[f[...,2]]],-1)
    _cache["o",k]=R; return R
def cut(R,cuts):
    """cuts: boxes [x0,y0,z0,x1,y1,z1] (mirrored if the last flag is set) with an optional list of parts; quads whose centre is inside go."""
    O={}
    for g,q in R.items():
        c=q[...,:3].mean(1); keep=np.ones(len(q),bool)
        for b in cuts:
            if b.get("not") and any(g.startswith(n) for n in b["not"]) or b.get("parts") and not any(g.startswith(n) for n in b["parts"]): continue
            a=b["box"]; keep&=~((c[:,0]>a[0])&(c[:,0]<a[3])&(c[:,1]>a[1])&(c[:,1]<a[4])&(c[:,2]>a[2])&(c[:,2]<a[5]))
        if keep.any(): O[g]=q[keep]
    return O
# file: parts, origin, then for each part its name, the number of quads, and four corners each: place in quarters of a millimetre from the origin, texture in 1/65535, normal in 1/127, shade in 1/255
VT=np.dtype([("p",">i2",3),("t",">u2",2),("n","i1",3),("s","u1")])
def _cols(w):
    """Every value in a row of its own, corner one as the step from the quad before, the others as steps from corner one: packs three times as small. Undone by CabinMesh.rows."""
    c=len(w)//56; w=np.frombuffer(w,np.uint8).reshape(c,4,14); P=np.frombuffer(w[:,:,:10].tobytes(),">u2").reshape(c,4,5).astype(np.int32); D=P.copy(); D[:,1:]=P[:,1:]-P[:,:1]; D[1:,0]=P[1:,0]-P[:-1,0]; D=(D&0xFFFF).astype(np.uint16); o=[]
    for a in range(5):
        for k in range(4): o+=[(D[:,k,a]>>8).astype(np.uint8).tobytes(),(D[:,k,a]&255).astype(np.uint8).tobytes()]
    N=w[:,:,10:14].astype(np.int32); M=N.copy(); M[:,1:]=N[:,1:]-N[:,:1]; M[1:,0]=N[1:,0]-N[:-1,0]; M=(M&255).astype(np.uint8)
    return b"".join(o+[M[:,k,a].tobytes() for a in range(4) for k in range(4)])
def _rows(b):
    c=len(b)//56; b=np.frombuffer(b,np.uint8); at=0; P=np.zeros((c,4,5),np.int64); N=np.zeros((c,4,4),np.int64)
    for a in range(5):
        for k in range(4): d=(b[at:at+c].astype(np.int64)<<8)|b[at+c:at+2*c]; at+=2*c; P[:,k,a]=np.cumsum(d) if k==0 else P[:,0,a]+d
    for a in range(4):
        for k in range(4): d=b[at:at+c].astype(np.int64); at+=c; N[:,k,a]=np.cumsum(d) if k==0 else N[:,0,a]+d
    w=np.zeros((c,4,14),np.uint8); P&=0xFFFF; w[:,:,0:10:2]=P>>8; w[:,:,1:10:2]=P&255; w[:,:,10:]=N&255; return w.tobytes()
def pack_cabin(b):
    """An old file as a new one."""
    n,=struct.unpack(">H",b[:2])
    if n>>8&2: return b
    o=14; R=[struct.pack(">H",n|512)+b[2:14]]
    for _ in range(n&255): l,=struct.unpack(">H",b[o:o+2]); c,=struct.unpack(">i",b[o+2+l:o+6+l]); a=o+6+l; R+=[b[o:a],_cols(b[a:a+c*56])] if c else [b[o:a]]; o=a+c*56
    return b"".join(R)
def write_cabin(k,parts):
    al=[q[...,:3].reshape(-1,3) for q in parts.values() if len(q)]; o=(np.concatenate(al).min(0)+np.concatenate(al).max(0))/2 if al else np.zeros(3); far=bool(al) and np.abs(np.concatenate(al)-o).max()>8.1; f=1000 if far else 4000; b=[struct.pack(">H3f",len(parts)|(256 if far else 0),*o)]
    for n,q in parts.items():
        v=np.zeros(q.shape[:2],VT); v["p"]=np.round((q[...,:3]-o)*f); v["t"]=np.round(np.clip(q[...,3:5],0,1)*65535); v["n"]=np.round(q[...,5:8]*127); v["s"]=np.round(np.clip(q[...,8],0,1)*255); e=n.encode(); b.append(struct.pack(">H",len(e))+e+struct.pack(">i",len(q))+v.tobytes())
    open(A+"/cabins/"+k+".bin","wb").write(pack_cabin(b"".join(b)))
def cabin(k):
    b=open(A+"/cabins/"+k+".bin","rb").read(); n,*org=struct.unpack(">H3f",b[:14]); o=14; R={}; f=1000. if n>>8&1 else 4000.; cols=n>>8&2; n&=255
    for _ in range(n):
        l=struct.unpack(">H",b[o:o+2])[0]; name=b[o+2:o+2+l].decode(); o+=2+l; c=struct.unpack(">i",b[o:o+4])[0]; o+=4; raw=b[o:o+c*56]; v=np.frombuffer(_rows(raw) if cols and c else raw,VT,c*4).reshape(c,4); o+=c*4*VT.itemsize
        R[name]=np.concatenate([v["p"]/f+np.array(org),v["t"]/65535.,v["n"]/127.,v["s"][...,None]/255.],-1).astype(np.float32)
    return R
def boxes(eye,scale=.86,yaw=0,head=(0,0),hands=None,headless=False):
    """A sitting player with his eyes at eye; returns coloured boxes as list of (8 corners, colour)."""
    px=.05859375*scale; ny=eye[1]-4*px+ .02*scale; E=np.array([eye[0],eye[1]-(1.62-1.4063)*scale,eye[2]]); out=[]
    def R(ax,a):
        c,s=math.cos(a),math.sin(a); return np.array({"x":[[1,0,0],[0,c,-s],[0,s,c]],"y":[[c,0,s],[0,1,0],[-s,0,c]],"z":[[c,-s,0],[s,c,0],[0,0,1]]}[ax])
    W=R("y",-yaw)
    def b(piv,lo,hi,rx,ry,rz,col,sy=1):
        q=np.array([[x,y,z] for x in(lo[0],hi[0]) for y in(lo[1]*sy,hi[1]*sy) for z in(lo[2],hi[2])],float); q=q@(R("z",rz)@R("y",ry)@R("x",rx)).T+np.array(piv); q=q*px; q=np.stack([q[:,0]*1,-q[:,1],q[:,2]],1); out.append((q@W.T+E,col))
    if not headless: b((0,0,0),(-4,-8,-4),(4,0,4),head[1],head[0],0,(200,150,120))
    b((0,0,0),(-4,0,-2),(4,12,2),0,0,0,(70,95,60))
    for sg in(1,-1):
        rx,ry,sy=-math.pi/5,0,1
        if hands and hands[0 if sg>0 else 1] is not None:
            h=(np.array(hands[0 if sg>0 else 1],float)-E)@W; h=np.array([h[0],-h[1],h[2]])/px; d=h-np.array([sg*5.,2.,0.]); n=np.linalg.norm(d); d/=n; rx=-math.acos(max(-1,min(1,d[1]))); ry=math.atan2(-d[0],-d[2]); sy=n/9.; sy=max(.75,min(1.3,sy))
        b((sg*5,2,0),(-1 if sg>0 else -3,-2/sy,-2),(3 if sg>0 else 1,10,2),rx,ry,0,(60,85,52),sy)
        b((sg*1.9,12,0),(-2,0,-2),(2,12,2),-1.4137,-sg*math.pi/10*.5,0,(50,55,60))
    return out
WH=np.full((4,4,4),255,np.uint8)
def boxquads(bs):
    Q=[]
    for q,c in bs:
        for f in ((0,1,3,2),(4,6,7,5),(0,4,5,1),(2,3,7,6),(0,2,6,4),(1,5,7,3)):
            p=q[list(f)]; n=np.cross(p[1]-p[0],p[2]-p[0]); n/=np.linalg.norm(n)+1e-9
            if n@(p.mean(0)-q.mean(0))<0: n=-n
            Q.append((p,n,c))
    return Q
def light(n,ao=None):
    s=.45+.55*np.clip(n@np.array((.1617,.8085,-.5659)),0,1)+.55*np.clip(n@np.array((-.1617,.8085,.5659)),0,1); s=np.minimum(s,1); return s if ao is None else s*ao
def look(eye,yaw=0,pitch=0,fov=70,W=960,H=600,layers=(),people=()):
    """layers: (dict of quads n,4,8+ , texture name, 'solid'|'glass')"""
    img=np.zeros((H,W,3),np.float32); g=np.linspace(0,1,H)[:,None,None]; img[:]=np.array((150,185,225))*(1-g*.35)+0; img[int(H*.62):]*=1
    zb=np.zeros((H,W),np.float32); y,p=math.radians(yaw),math.radians(pitch); f=H*.5/math.tan(math.radians(fov)/2)
    fw=np.array((math.sin(y)*math.cos(p),math.sin(p),-math.cos(y)*math.cos(p))); r=np.array((math.cos(y),0,math.sin(y))); u=np.cross(r,fw); M=np.stack([r,u,-fw]); eye=np.array(eye,float)
    def go(q,sh,uv,t,mode):
        if not len(q): return
        c=((q-eye)@M.T); v=np.concatenate([c,uv,sh[...,None]],-1).astype(np.float32); tri=np.ascontiguousarray(np.concatenate([v[:,[0,1,2]],v[:,[0,2,3]]]))
        if mode: tri=np.ascontiguousarray(tri[np.argsort(tri[:,:,2].mean(1))])
        L.draw(len(tri),fp(tri),ctypes.c_float(f),W,H,t.ctypes.data_as(ctypes.POINTER(ctypes.c_ubyte)),t.shape[1],t.shape[0],mode,fp(img),fp(zb))
    for mode in (0,1):
        for R,t,al in layers:
            for g,q in R.items():
                if ("@glass" in g)!=(mode==1): continue
                ao=q[...,8] if q.shape[-1]>8 else None; sh=light(q[...,5:8],None if ao is None else np.where(ao>1.5,1,ao)); 
                if ao is not None: sh=np.where(ao>1.5,1.,sh)
                go(q[...,:3],sh,q[...,3:5],tex(t),mode)
        if mode==0:
            for bs in people:
                for p,n,c in boxquads(bs): t=np.ones((2,2,4),np.uint8)*255; t[...,:3]=c; go(p[None],np.full((1,4),light(n)),np.full((1,4,2),.5),np.ascontiguousarray(t),0)
    return Image.fromarray(np.clip(img,0,255).astype(np.uint8))
