"""Takes back into the hull whatever of a cabin sticks out of it: walls at the corners of a nose, the panel under the roof, feet under the belly. python3 cab_fit.py [key ...]
It may be run again and again, after gen_cabins.py for the same key. What is inside already stays where it is."""
import sys,os,glob,json
import numpy as np
from preview_cabin import obj,cabin,write_cabin,A
M=.03
LIMIT=float(os.environ.get('LIMIT','.72'))                              # what would have to go further than that has met something else than its skin
SKIN=("body","windows","hull","cab","door","ramp","roof","nose","canopy","glass","skin","chassis","frame","hood","front")
def lines(P,T,ax,lim):
    """For lines through the points P along the axis: the first and the last place where they meet the triangles, no further than lim from the middle of all points."""
    u,v=[i for i in range(3) if i!=ax]; a,b,c=T[:,0],T[:,1],T[:,2]; lo=np.full(len(P),np.inf); hi=np.full(len(P),-np.inf); d=(b[:,u]-a[:,u])*(c[:,v]-a[:,v])-(b[:,v]-a[:,v])*(c[:,u]-a[:,u]); k=np.abs(d)>1e-9; a,b,c,d=a[k],b[k],c[k],d[k]; o=np.argsort(P[:,v]); tv0=np.minimum(np.minimum(a[:,v],b[:,v]),c[:,v]); tv1=np.maximum(np.maximum(a[:,v],b[:,v]),c[:,v])
    for i in range(0,len(P),400):
        w=o[i:i+400]; p=P[w]; s=(tv1>=p[:,v].min()-1e-4)&(tv0<=p[:,v].max()+1e-4); A1,B1,C1,D1=a[s],b[s],c[s],d[s]
        if not len(A1): continue
        pu=p[:,u][:,None]; pv=p[:,v][:,None]; w1=((pu-A1[:,u])*(C1[:,v]-A1[:,v])-(pv-A1[:,v])*(C1[:,u]-A1[:,u]))/D1; w2=((B1[:,u]-A1[:,u])*(pv-A1[:,v])-(B1[:,v]-A1[:,v])*(pu-A1[:,u]))/D1; m=(w1>=-1e-4)&(w2>=-1e-4)&(w1+w2<=1.0001); h=A1[:,ax]+w1*(B1[:,ax]-A1[:,ax])+w2*(C1[:,ax]-A1[:,ax]); m&=(h>=lim[0])&(h<=lim[1])
        lo[w]=np.where(m,h,np.inf).min(1); hi[w]=np.where(m,h,-np.inf).max(1)
    return lo,hi
WAYS=os.environ.get("WAYS","012")                                                       # which axes the corners may go along (ch47: 0, its roof is too odd)
def squeeze(P,T,box,front):
    """New places for the points: the shortest way in along one of the axes, a few times over. box: how far on each axis the skin is looked for."""
    Q=P.copy()
    for turn in range(4):
        go=np.full((len(Q),3),np.inf); to=Q.copy(); says=np.zeros((len(Q),3),int)                    # 1: inside, 2: outside, 0: there is no skin on that line
        for ax,room in ((0,.10),(1,.25),(2,.30)):
            if str(ax) not in WAYS: continue
            a,b=lines(Q,T,ax,box[ax]); ok=np.isfinite(a)&np.isfinite(b)&(b-a>room); q=Q[:,ax]; low=ok&(q<a+.004); high=ok&(q>b-.004)
            if ax==2 and not front: low[:]=False
            if ax==2: high[:]=False                                                                   # nobody looks in from behind
            t=np.where(low,a+M,np.where(high,b-M,q)); to[:,ax]=t; go[:,ax]=np.where(low|high,np.abs(t-q),np.inf); says[:,ax]=np.where(~ok,0,np.where(low|high,2,1))
        out=(says==2).any(1)&((says==1).sum(1)<(2 if len(WAYS)>1 else 9))
        if not out.any(): break
        w=go.argmin(1); r=np.where(out)[0]; Q[r,w[r]]=to[r,w[r]]
    return Q
def shell(H):
    """The body alone, without what is hung on it: of all pieces that hang together those that fill at least a tenth of the largest."""
    n=len(H); _,I=np.unique(np.round(H.reshape(-1,3),3),axis=0,return_inverse=True); I=I.reshape(n,4); lab=np.arange(I.max()+1)
    while True:
        m=lab[I].min(1); new=lab.copy(); np.minimum.at(new,I.reshape(-1),np.repeat(m,4)); new=new[new]
        if (new==lab).all(): break
        lab=new
    L=lab[I[:,0]]; ids=np.unique(L); size=[np.prod(np.maximum(H[L==i].reshape(-1,3).max(0)-H[L==i].reshape(-1,3).min(0),.02)) for i in ids]; big=ids[np.array(size)>.10*max(size)]; return H[np.isin(L,big)]
BARE=("ah6",)                                                                  # benches, pylons and skids of these belong to the body's part
def panel(k,C,T):
    """The switches over the pilots' heads: lowered as a whole until they are under the roof; where nothing would be left over a head they go."""
    e=json.load(open(A+"/cabins/"+k+".json"))["crew"][0]["eye"]
    def which(q): p=q[...,:3].astype(np.float64); c=p.mean(1); return (np.abs(c[:,0])<.30)&(p[...,1].min(1)>e[1]+.24)&(c[:,1]<e[1]+.70)&(np.abs(c[:,2]-e[2]+.05)<.44)
    q=C["body"]; m=which(q)
    if m.sum()<8 or m.sum()>2500: return
    P=q[m][...,:3].astype(np.float64).reshape(-1,3); y0,y1=lines(P,T,1,(e[1]-.2,e[1]+1.6)); ok=np.isfinite(y1); down=(P[ok][:,1]-(y1[ok]-M)).max() if ok.any() else 0
    if down<=0: return
    gone=P[:,1].min()-down<e[1]+.24
    for g in ("body","fine"):
        if g not in C: continue
        q=C[g]; m=which(q)
        if gone: C[g]=q[~m]; continue
        q=q.copy(); w=q[m]; w[...,1]-=down; q[m]=w; C[g]=q
    print("%-12s the panel over the heads "%k+("goes" if gone else "%.2f lower"%down))
def fit(k,only=None):
    H=[q[...,:3] for g,q in obj(k).items() if len(q) and "~" not in g and (g.split("@")[0].startswith(only or SKIN))]                    # ~: what is drawn from afar
    if not H: print(k,"no skin among",list(obj(k))[:12]); return 0
    H=np.concatenate(H).astype(np.float64); H=np.concatenate([shell(H)]+[q[...,:3].astype(np.float64) for g,q in obj(k).items() if len(q) and g.startswith("windows") and "~" not in g]) if k in BARE else H; T=np.concatenate([H[:,[0,1,2]],H[:,[0,2,3]]]); C=cabin(k); panel(k,C,T); V=np.concatenate([q[...,:3].reshape(-1,3) for q in C.values() if len(q)]).astype(np.float64); lo,hi=V.min(0),V.max(0); hw=max(abs(lo[0]),hi[0])+.30; box=((-hw,hw),(lo[1]-.5,hi[1]+.6),(lo[2]-3.0,hi[2]+.2))
    tl,th=T.min(1),T.max(1); near=((th>lo-.05)&(tl<hi+.05)); T=T[near.sum(1)>=2]; U,inv=np.unique(np.round(V,4),axis=0,return_inverse=True); N=squeeze(U,T,box,True); W=N[inv.reshape(-1)]; W=np.where(np.linalg.norm(W-V,axis=1,keepdims=True)>LIMIT,V,W); d=np.linalg.norm(W-V,axis=1); i=0; moved=(d>.002).sum()
    if not moved:
        print("%-12s the rest of it is inside"%k); write_cabin(k,C); return 0
    for g,q in C.items():
        n=q.shape[0]*4
        if n: q=q.copy(); w=W[i:i+n].reshape(-1,4,3); m=d[i:i+n].reshape(-1,4)>.002; q[...,:3][m]=w[m]; C[g]=q
        i+=n
    if k in BARE:                                                              # a corner of a small thing that found no way in: the thing goes
        for g,q in C.items():
            if not len(q): continue
            v=q[...,:3].astype(np.float64); y0,_=lines(v.reshape(-1,3),T,1,box[1]); b=(np.isfinite(y0)&(v.reshape(-1,3)[:,1]<y0-.08)).reshape(-1,4).any(1)&(np.linalg.norm(v.max(1)-v.min(1),axis=1)<.35); C[g]=q[~b]
    j=json.load(open(A+"/cabins/"+k+".json")); far=[]
    for kind in ("screens","gauges","lamps"):
        for s in j.get(kind,()):
            if "u" not in s: continue
            c,u,v=(np.array(s[x],float) for x in "cuv"); P=np.array([c,c+u,c-u,c+v,c-v]); S=squeeze(P,T,box,False); e=np.abs(S-P).max()
            if e>.006: far.append("%s %.2f"%(s.get("page",s.get("kind","lamp")),e))
    write_cabin(k,C); print("%-12s %d of %d corners taken in, by %.2f at most%s"%(k,moved,len(V),d.max(),"; screens in the way: "+", ".join(far) if far else "")); return moved
if __name__=="__main__":
    for k in sys.argv[1:]: fit(k)
