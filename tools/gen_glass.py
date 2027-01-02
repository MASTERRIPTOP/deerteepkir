# -*- coding: utf-8 -*-
"""The windows of every machine one can be shot through: which part they sit in, how large they are, what stops at them. Taken from the meshes as they are drawn.
Writes data/monolith_f35b/glass.bin.   python3 gen_glass.py [id ...] (with ids: only shows them)"""
import os,sys,re,json,gzip,struct
import numpy as np
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/"); A=R+"assets/monolith_f35b/"
# 0: any bullet goes through. 1: holds a rifle until it is worn. 2: thick as a hand, only the large calibres get through at once
ARMOUR={1:"tigr humvee kaban strazh bars bobr shchuka btm3 himars pantsir s400 topol iskander krasukha dome irist smerch ah64 ec665 rah66 grom ah1z su25 il2 su34 a10 karakurt gorshkov admiral zubr raptor varshavyanka lun",
        2:"mamont utes tayfun maxxpro brdm2 btr82 btr4 fuchs m270 buk tos strela10 mi28 ka52 ka50 mi24 superhind"}
CLS={k:c for c,l in ARMOUR.items() for k in l.split()}
NOT=("headlight","taillight","disc","tdisc","hud","scope","beam","glow","lamp","slamps","hlamps","optic","sight","mirror","beacon","flame","eye","lens","nav","beamglow")
def load(f):
    V=[];P={};g=None
    for l in open(f):
        if l[:2]=="v ": V.append([float(q) for q in l.split()[1:4]])
        elif l[:2]=="g ": g=l[2:].strip()
        elif l[:2]=="f ": P.setdefault(g,[]).append([int(q.split("/")[0])-1 for q in l.split()[1:5]])
    V=np.array(V); return {k:V[np.array(q)] for k,q in P.items() if k[-1:]!="~"}
def windows(key,least=.035):
    P=load(A+"meshes/%s.obj"%key); out=[]
    for name,q in P.items():
        if not name.endswith("@glass") or name[:-6].rstrip("_0123456789lr").rstrip("_") in NOT or name.startswith(NOT): continue
        k=np.round(q.reshape(-1,3)*400).astype(np.int64); _,i=np.unique(k,axis=0,return_inverse=True); i=i.reshape(-1,4); n=i.max()+1; _,lab=connected_components(coo_matrix((np.ones(3*len(i),np.int8),(np.repeat(i[:,0],3),i[:,1:].reshape(-1))),shape=(n,n)),directed=False); lab=lab[i[:,0]]; W=[]
        for c in np.unique(lab):
            w=q[lab==c]; g=np.cross(w[:,2]-w[:,0],w[:,3]-w[:,1])/2; ar=np.linalg.norm(g,axis=1); 
            if ar.sum()<1e-6: continue
            g=g*np.where(g@g[ar.argmax()]<0,-1,1)[:,None]; m=(w.mean(1)*ar[:,None]).sum(0)/ar.sum(); W.append([w,m,g.sum(0)/np.linalg.norm(g.sum(0)),ar.sum()])
        W.sort(key=lambda w:-w[3]); keep=[]
        for w in W:                                                              # the two faces of one pane are one window
            for v in keep:
                if np.linalg.norm(w[1]-v[1])<.10+.05*(v[3]>1) and abs(w[2]@v[2])>.8: break
            else: keep.append(w)
        for w,m,n,a in keep:
            if a<least: continue
            out.append((name[:-6],w,m,n,a))
    if out: C=sum(o[2]*o[4] for o in out)/sum(o[4] for o in out)-(0,.25,0); out=[(p,w,m,-n if n@(m-C)<0 else n,a) for p,w,m,n,a in out]      # they look away from whoever sits between them
    return out
CARS=set(q for f in("Convoy","Pickup") for q in re.findall(r'new Spec\("([a-z0-9_]+)"',open(R+"../java/com/monolith/f35b/physics/%s.java"%f).read()))
def lamps(key,W):
    """The headlights and the tail lamps of a car with windows: one flat pane a side, at the front of the lowest lamp there. The little covers of glass some of them have are no windows."""
    if key not in CARS or not W: return W
    P=load(A+"meshes/%s.obj"%key); L=[]; top=max(o[2][1] for o in W)
    for part,s in(("headlight",-1),("taillight",1)):
        if part not in P: continue
        q=P[part]; c=q.mean(1); one=np.ptp(q[...,0])<.4
        for side in((0,) if one else(-1,1)):
            w=q if one else q[c[:,0]*side>0]
            if not len(w): continue
            z=(w[...,2]*s).max(1); w=w[z>z.max()-.35]; y=w[...,1].min(1); w=w[y<y.min()+.45]; lo,hi=w.reshape(-1,3).min(0),w.reshape(-1,3).max(0); m=(lo+hi)/2; r=np.maximum((hi-lo)/2,(.09,.07,0)); x0,x1,y0,y1=m[0]-r[0],m[0]+r[0],m[1]-r[1],m[1]+r[1]; e=(hi[2] if s>0 else lo[2])+s*.012
            L.append((part,np.array([[(x0,y0,e),(x1,y0,e),(x1,y1,e),(x0,y1,e)]]),np.array((m[0],m[1],e)),np.array((0.,0.,float(s))),4*r[0]*r[1]))
    W=[o for o in W if not(o[4]<.2 and(o[2][1]<top-.45 or any(np.linalg.norm(o[2]-l[2])<.35 for l in L)))]
    return W+L if W else W
if __name__=="__main__":
    ars=json.load(open(A+"menu/arsenal.json")); ids=sys.argv[1:] or [k for k,v in ars.items() if v["group"] not in("tank","gun","drone") and os.path.exists(A+"meshes/%s.obj"%k)]; b=b""; n=0; L=[]
    for k in ids:
        W=lamps(k,windows(k,.06 if ars[k]["group"]=="ifv" else .035))
        if sys.argv[1:]: print(k,CLS.get(k,0)); [print("   %-14s %.2f m2 at %s looks %s, %d quads"%(p,a,m.round(2),x.round(2),len(w))) for p,w,m,x,a in W]
        if not W or len(W)>250: print(k,"none" if not W else "too many",len(W)); continue
        n+=1; L.append((k,len(W))); s=k.encode(); b+=struct.pack(">B",len(s))+s+struct.pack(">BB",CLS.get(k,0),len(W))
        for p,w,m,x,a in W: s=p.encode(); b+=struct.pack(">B",len(s))+s+struct.pack(">ffffH",*x,a,len(w))+w.astype(">f4").tobytes()
    if not sys.argv[1:]:
        o=gzip.compress(struct.pack(">H",n)+b,9,mtime=0); open(R+"data/monolith_f35b/glass.bin","wb").write(o); print(n,"machines,",sum(q for _,q in L),"windows,",len(o),"bytes"); print(" ".join("%s:%d"%q for q in L))
