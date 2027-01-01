#!/usr/bin/env python3
"""trim.py <id ...>: what of an inside stands out through the skin of a machine is cut off, cell by cell, and what shows from outside in the arches of its wheels gets a dark back.

A cell goes only if all of this is so: from it one sees the open sky, the skin lies right behind it on the way in, and nobody who sits in the machine can see it."""
import sys,os,json,numpy as np
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import preview_cabin as P
from rays import Rays,tri
A=P.A; HERE=os.path.dirname(os.path.abspath(__file__)); IN=("in_rooms","lit_rooms","inside"); AWAY=("wheel","track","disc","blade","gun","mount","whip","link","lit_ext","lit_pool","flame","rotor","prop","radar")
OPEN=("rys","skorpion","shmel","m72","purga","lyagushka","krot","himars_bed")
SKY=np.array([(x,y,z) for x,y,z in [(np.cos(a),.09,np.sin(a)) for a in np.arange(8)*np.pi/4]+[(np.cos(a)*.8,.6,np.sin(a)*.8) for a in np.arange(8)*np.pi/4]+[(0,1,0)]],float); SKY/=np.linalg.norm(SKY,axis=1)[:,None]
def hull(key): return {g:np.asarray(q,float) for g,q in P.obj(key).items() if not g.endswith("~") and not g.startswith(AWAY)}
def eyes(key,J=None):
    E=[q["eye"] for q in (J or {}).get("crew",[])]; f=os.path.join(HERE,"..","src","flighttest","resources","salons.txt")
    if os.path.exists(f):
        for l in open(f):
            w=l.split()
            if len(w)>3 and w[0]==key: E.append([float(x) for x in w[1:4]])
    E=np.array(E,float).reshape(-1,3); return np.concatenate([E+np.array(d) for d in((0,0,0),(.12,0,0),(-.12,0,0),(0,.07,0),(0,-.10,0),(0,0,-.14))]) if len(E) else E
class Skin:
    def __init__(s,R,E):
        s.all=Rays(np.concatenate([tri(q) for g,q in R.items()])); s.solid=Rays(np.concatenate([tri(q) for g,q in R.items() if "@glass" not in g])); s.out=Rays(np.concatenate([tri(q) for g,q in R.items() if "@glass" not in g and not g.startswith(IN)]))
        if len(E):                                                              # a head out of its hatch sees the roof and does not count
            D,_=s.all.cast(np.repeat(E,len(SKY),0),np.tile(SKY,(len(E),1)),1e-3,None,True); E=E[((D<0).reshape(len(E),-1).mean(1)<.5)]
        s.E=E
    def stands_out(s,p,deep=.12):
        """For points: does one see the sky from here, with the skin right behind, while nobody inside sees it?"""
        n,m=len(p),len(SKY); o=(p[:,None]+SKY[None]*6e-4).reshape(-1,3); d=np.broadcast_to(SKY[None],(n,m,3)).reshape(-1,3); D,_=s.all.cast(o,d,6e-4,None,True); free=(D<0).reshape(n,m); r=np.zeros(n,bool); c=np.nonzero(free.any(1))[0]
        if not len(c): return r
        i,j=np.nonzero(free[c]); D,_=s.out.cast(p[c][i]+SKY[j]*1e-3,-SKY[j],0.,deep)                # what lies in the very plane of the skin flickers against it: it stands out too
        ok=np.zeros(len(c),bool); np.logical_or.at(ok,i,D>=0); c=c[ok]
        for k in range(0,len(c),20000):
            q=c[k:k+20000]; v=p[q][:,None]-s.E[None]; l=np.linalg.norm(v,axis=2); D,_=s.solid.cast(np.broadcast_to(s.E[None],v.shape).reshape(-1,3),(v/l[...,None]).reshape(-1,3),1e-3,(l-.0025).ravel(),True); r[q]=~((D<0).reshape(l.shape).any(1))
        return r
    def push(s,p,most=.035):
        """Where the points have to go to lie behind the skin again, for those that stand out by a little."""
        r=s.stands_out(p,most+.01); i=np.nonzero(r)[0]; q=p.copy()
        if not len(i): return q
        n,m=len(i),len(SKY); D,_=s.all.cast((p[i][:,None]+SKY[None]*6e-4).reshape(-1,3),np.broadcast_to(SKY[None],(n,m,3)).reshape(-1,3),6e-4,None,True); free=(D<0).reshape(n,m); B,_=s.out.cast(np.repeat(p[i],m,0)+np.tile(SKY,(n,1))*1e-3,np.broadcast_to(-SKY[None],(n,m,3)).reshape(-1,3),0.,most+1e-3); B=np.where((B>=0).reshape(n,m)&free,B.reshape(n,m),9.); j=B.argmin(1); b=B[np.arange(n),j]; ok=b<9; q[i[ok]]-=SKY[j[ok]]*(b[ok]+.0035)[:,None]; return q
ST=np.array([(a,b) for a in(.06,.5,.94) for b in(.06,.5,.94)])
def at(Q,a,b): return (Q[:,0]*(1-a)+Q[:,1]*a)*(1-b)+(Q[:,3]*(1-a)+Q[:,2]*a)*b
def cut(Q,s,least=.05):
    """Q (n,4,k): the quads that stay: corners that stand out a little go back under the skin, what still stands out is cut off in pieces."""
    keep=[]; gone=0.
    if not len(Q): return Q,gone
    n=np.cross(Q[:,1,:3]-Q[:,0,:3],Q[:,2,:3]-Q[:,0,:3]); l=np.linalg.norm(n,axis=1); warp=np.abs(((Q[:,3,:3]-Q[:,0,:3])*n).sum(1))/np.maximum(l,1e-12); w=(warp>.0015)&(l>1e-10)
    if w.any(): a=Q[w]; Q=np.concatenate([Q[~w],a[:,[0,1,2,2]],a[:,[0,2,3,3]]])                          # a warped one is drawn as two triangles, and so it is looked at
    u,i=np.unique(np.round(Q[...,:3].reshape(-1,3),5),axis=0,return_inverse=True); u_=s.push(u); mv=np.abs(u_-u).max(1)>1e-6
    if mv.any(): Q=Q.copy(); k=i.reshape(-1); q=Q[...,:3].reshape(-1,3); q[mv[k]]=u_[k[mv[k]]]; Q[...,:3]=q.reshape(len(Q),4,3)
    while len(Q):
        p=np.stack([at(Q,a,b)[:,:3] for a,b in ST],1); k=s.stands_out(p.reshape(-1,3)).reshape(len(Q),-1); n=k.sum(1); lu=np.maximum(np.linalg.norm(Q[:,1,:3]-Q[:,0,:3],axis=1),np.linalg.norm(Q[:,2,:3]-Q[:,3,:3],axis=1)); lv=np.maximum(np.linalg.norm(Q[:,3,:3]-Q[:,0,:3],axis=1),np.linalg.norm(Q[:,2,:3]-Q[:,1,:3],axis=1)); L=np.maximum(lu,lv)
        out=(n==9)|((n>=2)&(L<least)); stay=(n==0)|((n<2)&(L<least)); keep.append(Q[stay]); gone+=float((lu*lv)[out].sum()); M=Q[~out&~stay]; u=(lu>=lv)[~out&~stay]
        if not len(M): break
        a,b=M[u],M[~u]; h01,h32=(a[:,0]+a[:,1])/2,(a[:,3]+a[:,2])/2; h03,h12=(b[:,0]+b[:,3])/2,(b[:,1]+b[:,2])/2
        Q=np.concatenate([np.stack([a[:,0],h01,h32,a[:,3]],1),np.stack([h01,a[:,1],a[:,2],h32],1),np.stack([b[:,0],b[:,1],h12,h03],1),np.stack([h03,h12,b[:,2],b[:,3]],1)])
    return (np.concatenate(keep) if keep else Q),gone
def backs(Q,s,c,black,top):
    """A dark back for what one sees from outside below the seats: through the arches and under the sills."""
    p=Q[...,:3].mean(1); n=np.cross(Q[:,2,:3]-Q[:,0,:3],Q[:,3,:3]-Q[:,1,:3]); a=np.linalg.norm(n,axis=1); ok=(a>2e-4)&(p[:,1]<top); n=n/np.maximum(a,1e-9)[:,None]; e=s.E[((p[:,None]-s.E[None])**2).sum(2).argmin(1)]; f=np.sign(((e-p)*n).sum(1)); f[f==0]=1; n=n*f[:,None]; r=np.zeros(len(Q),bool); i=np.nonzero(ok)[0]
    if not len(i): return Q[:0]
    for d in((1,0,0),(-1,0,0),(.93,0,.36),(.93,0,-.36),(-.93,0,.36),(-.93,0,-.36),(.96,-.28,0),(-.96,-.28,0),(.94,.34,0),(-.94,.34,0)):
        d=np.array(d); back=(n[i]@d)<-.12; j=i[back]
        if len(j): D,_=s.all.cast(p[j]+d*8e-4,d[None],6e-4,None,True); r[j[D<0]]=True
    B=Q[r].copy(); B[...,:3]-=n[r][:,None]*.007; B[...,3]=black[0]; B[...,4]=black[1]; B[...,5:8]=-n[r][:,None]; B[...,8]=.16; return B
def cabin(key,say=True):
    if key in OPEN or os.path.exists(A+"/cabins/%s_t.bin"%key) or key.endswith(("_t","_r")) or not os.path.exists(A+"/meshes/%s.obj"%key): return
    J=json.load(open(A+"/cabins/%s.json"%key)); R=hull(key)
    if not any("@glass" in g for g in R): return
    P._cache.clear(); C=P.cabin(key); E=eyes(key,J); s=Skin(R,E)
    if not len(s.E): return
    at_=json.load(open(A+"/cabins/atlas.json")); w,h=at_["size"]; b=at_["uv"]["dark"]; black=((b[0]+b[2]/2)/w,(b[1]+b[3]/2)/h); n0=sum(map(len,C.values())); gone=0.; add=0
    for g in list(C):
        if "@glass" in g or not len(C[g]) or g.startswith(("swheel","pedal","helmet","yoke","stick")): continue
        q=np.asarray(C[g],float); q=q[(np.abs(q[...,3]-black[0])+np.abs(q[...,4]-black[1])).max(1)>4e-5]              # the backs of the last time
        q,a=cut(q,s); gone+=a
        if g in("body","fine"):
            b_=backs(q,s,None,black,s.E[:,1].min()-.42); add+=len(b_); q=np.concatenate([q,b_])
        C[g]=q.astype(np.float32)
    P.write_cabin(key,C); P._cache.clear()
    if say: print("%-9s cabin: %5d -> %5d quads, %6.0f cm2 stood out, %d dark backs"%(key,n0,sum(map(len,C.values())),gone*1e4,add),flush=True)
def rooms(key,say=True):
    """The same for the lining and the lamps that belong to the hull."""
    f=A+"/meshes/%s.obj"%key; J=json.load(open(A+"/cabins/%s.json"%key)) if os.path.exists(A+"/cabins/%s.json"%key) else {}; E=eyes(key,J); R=hull(key)
    if not len(E) or key in OPEN or not any(g.startswith(IN) for g in R): return
    s=Skin(R,E)
    if not len(s.E): return
    L=open(f).read().rstrip("\n").split("\n"); num={"v":0,"vt":0,"vn":0}; V={"v":[],"vt":[],"vn":[]}
    for l in L:
        t=l.split(" ",1)[0]
        if t in V: V[t].append([float(x) for x in l.split()[1:]])
    V={k:np.array(v) for k,v in V.items()}; g=None; Q=[]; I=[]
    for i,l in enumerate(L):
        if l[:2]=="g ": g=l[2:].strip()
        elif l[:2]=="f " and g.startswith(IN) and not g.endswith("~") and "@glass" not in g:
            c=[[int(x) for x in a.split("/")] for a in l.split()[1:]]; c=c if len(c)==4 else c+[c[-1]]; Q.append([np.concatenate([V["v"][a[0]-1],V["vt"][a[1]-1],V["vn"][a[2]-1]]) for a in c]); I.append((i,g))
    if not Q: return
    Q=np.array(Q); p=np.stack([at(Q,a,b)[:,:3] for a,b in np.concatenate([ST,[(0,0),(0,1),(1,0),(1,1)]])],1); k=s.stands_out(p.reshape(-1,3)).reshape(len(Q),-1); hit=np.nonzero(k.any(1))[0]
    if not len(hit): return
    dead={I[i][0] for i in hit}; new={}; gone=0.; n1=0
    for g in sorted({I[i][1] for i in hit}):
        q,a=cut(Q[[i for i in hit if I[i][1]==g]],s); gone+=a; new[g]=q; n1+=len(q)
    o=[]; done=set(); nv=[len(V["v"]),len(V["vt"]),len(V["vn"])]; tail=[]
    for g,q in new.items():
        if not len(q): continue
        tail.append("g "+g)
        for x in q:
            for y in x: tail.append("v %.5f %.5f %.5f"%tuple(y[:3])); tail.append("vt %.6f %.6f"%tuple(y[3:5])); tail.append("vn %.4f %.4f %.4f"%tuple(y[5:8]))
            tail.append("f "+" ".join("%d/%d/%d"%(nv[0]+j+1,nv[1]+j+1,nv[2]+j+1) for j in range(4))); nv=[a+4 for a in nv]
    L=[l for i,l in enumerate(L) if i not in dead]; open(f+".new","w").write("\n".join(L+tail)+"\n"); os.replace(f+".new",f); P._cache.clear()
    if say: print("%-9s rooms: %d quads stood out, %.0f cm2 gone, %d pieces stay"%(key,len(hit),gone*1e4,n1),flush=True)
if __name__=="__main__":
    for k in sys.argv[1:]:
        if os.path.exists(A+"/meshes/%s.obj"%k): rooms(k)
        if os.path.exists(A+"/cabins/%s.bin"%k): cabin(k)
