"""The machines in the manner of the game.
python3 blocky.py pixels|cubes <out tree> <pixels to a block> <id> [id ...]: takes meshes and skins of this tree, writes them into another one."""
import sys,os,json,ctypes,subprocess,time
import numpy as np
from PIL import Image
H=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,H)
import shrink,h_bake
SO="/tmp/blocky.so"
if not os.path.exists(SO) or os.path.getmtime(SO)<max(os.path.getmtime(H+"/blocky.c"),os.path.getmtime(H+"/bake.c")): subprocess.check_call(["gcc","-O3","-march=native","-ffast-math","-shared","-fPIC","-o",SO,H+"/blocky.c","-lpthread","-lm"])
L=ctypes.CDLL(SO); F=ctypes.c_float; p=lambda a:a.ctypes.data_as(ctypes.c_void_p); A=h_bake.A
def tree(o):
    O=o+"/src/main/resources/assets/monolith_f35b"; os.makedirs(O+"/meshes",exist_ok=True); os.makedirs(O+"/textures/entity",exist_ok=True)
    os.makedirs(o+"/tools",exist_ok=True)                                  # a folder of its own: "tools/.." has to lead into this tree
    for f in os.listdir(H):
        if f!="__pycache__" and not os.path.lexists(o+"/tools/"+f): os.symlink(H+"/"+f,o+"/tools/"+f)
    return O
def clean(key):
    a=np.array(shrink.load(A+"/textures/entity/%s_mesh.skin"%key)); a[...,3]=np.where(a[...,3]>=128,255,a[...,3]); return np.ascontiguousarray(a)
def lively(a,sat=1.2,gain=1.06):
    """The colours of the game are brighter than those of a photograph."""
    c=a[...,:3].astype(np.float32); g=c.mean(-1,keepdims=True); c=np.clip(g+(c-g)*sat,0,255)/255; a[...,:3]=np.clip(255*c**.80*gain,0,255); return a
def flat(N,k=2.):
    """Light falls on planes, not on curves."""
    q=np.round(N*k)/k; l=np.linalg.norm(q,axis=-1,keepdims=True); return np.where(l>.3,q/np.maximum(l,1e-6),N)
def pixels(key,O,n,line=5.,grain=.07,steps=8,planes=True):
    R=h_bake.load(key); img=lively(clean(key)); part=np.concatenate([np.full(len(R[g]),i,np.int32) for i,g in enumerate(R)]); T=np.ascontiguousarray(np.concatenate([R[g] for g in R]).reshape(-1,24)); out=np.zeros_like(img); sh=np.zeros(len(T),np.int32)
    L.shells(p(T),p(part),len(T),p(sh)); c=L.pixels(p(T),p(sh),len(T),p(img),img.shape[0],p(out),F(1./n),F(line),F(grain),steps); shrink.save(Image.fromarray(out),O+"/textures/entity/%s_mesh.skin"%key,95)
    for e in(".obj","_parts.json"):
        q=O+"/meshes/"+key+e
        if os.path.lexists(q): os.remove(q)
        if e==".obj" and planes:
            V=[]; N=[]; o=open(q,"w")
            for l in open(A+"/meshes/"+key+e):
                if l[:2]=="v ": V.append([float(x) for x in l[2:].split()]); o.write(l)
                elif l[:3]=="vn ": N.append([float(x) for x in l[3:].split()])
                elif l[:2]=="f ":
                    f=[[int(x) for x in c.split("/")] for c in l[2:].split()]; m=np.mean([N[c[2]-1] for c in f],0); m=flat(m/max(1e-6,np.linalg.norm(m))); o.write("vn %.3f %.3f %.3f\n"%tuple(m)); flat.n=getattr(flat,"n",0)+1; o.write("f "+" ".join("%d/%d/%d"%(c[0],c[1],flat.n) for c in f)+"\n")
                else: o.write(l)
            o.close(); flat.n=0
        else: os.symlink(A+"/meshes/"+key+e,q)
    print(key,"pixels",c)
ROUND=("wheel","rwheel","fwheel","road","idler","sprocket","roller","link","mrotor","trotor","hub","blade","tdisc","disc","reel","prop")
def cubes(key,O,n,grain=.05,steps=6):
    t0=time.time(); R=h_bake.load(key); img=lively(clean(key)); meta=json.load(open(A+"/meshes/%s_parts.json"%key)); s=1./n; E=[]; tot=0; own=[g for g in R if g.split("@")[0].rstrip("0123456789_lr").startswith(ROUND)]; rest=[g for g in R if g not in own]
    for J in [rest]+[[g] for g in own]:
        if not J: continue
        T=np.ascontiguousarray(np.concatenate([R[g] for g in J]).reshape(-1,24)); who=np.concatenate([np.full(len(R[g]),i,np.int32) for i,g in enumerate(J)]); base=[g.split("@")[0] for g in J]; st=("mesh","body","hull","inside"); names=sorted(set(base)-set(st))
        body=np.array([0 if b in st else 1+names.index(b) for b in base],np.int32); glass=np.array(["@glass" in g for g in J],np.int32); rank=np.array([1 if "@glass" in g else 0 if g=="inside" else 3 if b in st else 2 for g,b in zip(J,base)],np.int32); org=np.zeros(3,np.float32)
        mr,mp=400000,6000000; r=np.zeros((mr,7),np.int32); px=np.zeros((mp,4),np.uint8); k=ctypes.c_int(0)
        c=L.cubes(p(T),p(who),len(T),p(body),p(glass),p(rank),p(img),img.shape[0],F(s),p(org),F(grain),steps,mr,p(r),mp,p(px),ctypes.byref(k))
        if c<0: print(key,J,"too big",c); continue
        o=0; tot+=c
        for q in r[:c].copy(): a_=q[5]*q[6]; E.append((J[q[0]],q[1:],px[o:o+a_].reshape(q[6],q[5],4).copy(),org)); o+=a_
    # every rectangle gets its own pixels; one texel to a pixel
    order=sorted(range(len(E)),key=lambda i:(-max(E[i][1][4:]),-min(E[i][1][4:]))); area=sum(int(e[1][4])*int(e[1][5]) for e in E); S=64
    while True:
        x=y=row=0; put={}; ok=True
        for i in order:
            w,h=int(E[i][1][4]),int(E[i][1][5]); t=h>w; a,b=(h,w) if t else (w,h)
            if x+a>S: x=0; y+=row; row=0
            if y+b>S or a>S: ok=False; break
            put[i]=(x,y,t); x+=a; row=max(row,b)
        if ok: break
        S*=2
    sheet=np.zeros((S,S,4),np.uint8); sheet[...,3]=255; vs,ts,fs=[],[],{}; e=.02
    for i,(g,q,px,org) in enumerate(E):
        x,y,t=put[i]; d,l,u,v,w,h=[int(a) for a in q]; b=px.transpose(1,0,2) if t else px; sheet[y:y+b.shape[0],x:x+b.shape[1]]=b
        a=d//2; U=2 if a==0 else 0; V=2 if a==1 else 1; C=[]
        for (i_,j_) in((0,0),(1,0),(1,1),(0,1)):
            c=[0,0,0]; c[a]=l*s+org[a]; c[U]=(u+i_*w)*s+org[U]; c[V]=(v+j_*h)*s+org[V]; tu,tv=(j_,i_) if t else (i_,j_); W_,H_=(h,w) if t else (w,h); C.append((c,((x+e+tu*(W_-2*e))/S,1-(y+e+tv*(H_-2*e))/S)))
        n_=np.cross(np.subtract(C[1][0],C[0][0]),np.subtract(C[2][0],C[0][0])); k=len(vs)+1
        for c,t_ in C: vs.append(c); ts.append(t_)
        f=[k,k+1,k+2,k+3]; f=f if (n_[a]>0)==bool(d&1) else f[::-1]; fs.setdefault(g,[]).append((f,d+1))
    with open(O+"/meshes/%s.obj"%key,"w") as o:
        for v in vs: o.write("v %.5f %.5f %.5f\n"%tuple(v))
        for v in ts: o.write("vt %.6f %.6f\n"%v)
        for v in((-1,0,0),(1,0,0),(0,-1,0),(0,1,0),(0,0,-1),(0,0,1)): o.write("vn %d %d %d\n"%v)
        for g,L_ in fs.items():
            o.write("g %s\n"%g)
            for f,n_ in L_: o.write("f "+" ".join("%d/%d/%d"%(i,i,n_) for i in f)+"\n")
    json.dump(meta,open(O+"/meshes/%s_parts.json"%key,"w")); b=__import__("io").BytesIO(); Image.fromarray(sheet).save(O+"/textures/entity/%s_mesh.skin"%key,"PNG")
    print("%-10s cubes: %d faces (was %d triangles), sheet %d px, %d KB, %.1f s"%(key,tot,sum(map(len,R.values())),S,os.path.getsize(O+"/textures/entity/%s_mesh.skin"%key)>>10,time.time()-t0),flush=True)
if __name__=="__main__":
    how,o,n=sys.argv[1],sys.argv[2],float(sys.argv[3]); O=tree(o)
    for k in sys.argv[4:]: globals()[how](k,O,n)
