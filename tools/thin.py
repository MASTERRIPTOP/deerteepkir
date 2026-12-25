# -*- coding: utf-8 -*-
"""Fewer faces for the same shape. Nearly every piece of a skin is a regular net of quads; a line of such a net is taken out where the surface stays within `tol` metres of what it was.
Lines that run on from one piece into the next go together, so no cracks open between them.   lines(P, uv, lab, tol) -> faces to keep and their new corners"""
import heapq
import numpy as np
def nets(P,uv,N,lab):
    """The regular ones among the pieces: corners by row and column, and which quads they were."""
    o=np.argsort(lab,kind="stable"); ed=np.flatnonzero(np.diff(lab[o],prepend=-1,append=lab.max()+1)); out=[]; rest=[]
    q=np.round(uv*2048*16).astype(np.int64)
    for a,b in zip(ed[:-1],ed[1:]):
        s=o[a:b]
        if len(s)<2: rest.append(s); continue
        x,y=q[s,:,0],q[s,:,1]; U=np.unique(x); W=np.unique(y); nu,nv=len(U),len(W)
        if (nu-1)*(nv-1)!=len(s) or len(s)<2: rest.append(s); continue
        i=np.searchsorted(U,x); j=np.searchsorted(W,y); c0=i.min(1); r0=j.min(1)
        if (np.ptp(i,1)!=1).any() or (np.ptp(j,1)!=1).any() or len(np.unique(r0*(nu-1)+c0))!=len(s): rest.append(s); continue
        p=np.zeros((nv,nu,3)); n=np.zeros((nv,nu,3)); t=np.zeros((nv,nu,2)); ii,jj=i.reshape(-1),j.reshape(-1); p[jj,ii]=P[s].reshape(-1,3); n[jj,ii]=N[s].reshape(-1,3); t[jj,ii]=uv[s].reshape(-1,2)
        if np.abs(p[jj,ii]-P[s].reshape(-1,3)).max()>2e-4: rest.append(s); continue                       # two places of the hull share a place on the sheet
        # which way round a quad is written: the first one tells, all the others have to agree
        k=np.array([(i[0,e]-c0[0],j[0,e]-r0[0]) for e in range(4)]); w=np.stack([i-c0[:,None],j-r0[:,None]],-1)
        turn=np.zeros(len(s),int); good=False
        for z in range(4): turn=np.where((w==np.roll(k,-z,0)[None]).all((1,2)),z,turn); good=good|(w==np.roll(k,-z,0)[None]).all((1,2))
        if not np.all(good): rest.append(s); continue
        out.append(dict(P=p,N=n,T=t,nu=nu,nv=nv,first=k,part=s[0]))
    return out,(np.concatenate(rest) if rest else np.zeros(0,int))
def lines(G,tol,held=.002):
    """Marks in every net which rows and columns stay: g['ku'], g['kv']."""
    at={}; key=lambda p:tuple(np.round(p*5000).astype(int))
    for i,g in enumerate(G):
        nu,nv=g["nu"],g["nv"]; g["ku"]=np.ones(nu,bool); g["kv"]=np.ones(nv,bool); K=np.round(g["P"]*5000).astype(np.int64); g["K"]=K
        for r in range(nv):
            for c in (range(nu) if r in(0,nv-1) else (0,nu-1)): at.setdefault(tuple(K[r,c]),[]).append((i,r,c))
    up={}
    def root(a):
        while up.setdefault(a,a)!=a: up[a]=up[up[a]]; a=up[a]
        return a
    pin={}
    for i,g in enumerate(G):
        nu,nv=g["nu"],g["nv"]
        for d,n in((0,nu),(1,nv)):
            for j in range(1,n-1):
                me=(i,d,j); a=root(me); ends=((0,j),(nv-1,j)) if d==0 else ((j,0),(j,nu-1))
                for r,c in ends:
                    if len(at[tuple(g["K"][r,c])])<2: pin.setdefault(me,[]).append((r,c))                    # an edge that ends against the middle of something else
                    for (i2,r2,c2) in at[tuple(g["K"][r,c])]:
                        if i2==i and (r2,c2)==(r,c): continue
                        h=G[i2]; er=r2 in(0,h["nv"]-1); ec=c2 in(0,h["nu"]-1)
                        if er and ec: pin.setdefault(me,[]).append((r,c))
                        elif er: b=root((i2,0,c2)); a=root(me); up[a]=b
                        elif ec: b=root((i2,1,r2)); a=root(me); up[a]=b
    loops={}
    for i,g in enumerate(G):
        for d,n in((0,g["nu"]),(1,g["nv"])):
            for j in range(1,n-1): loops.setdefault(root((i,d,j)),[]).append((i,d,j))
    def err(L):
        """How far the surface moves when all the lines of this loop go at once."""
        by={}; e=0.
        for i,d,j in L: by.setdefault((i,d),[]).append(j)
        for (i,d),js in by.items():
            g=G[i]; k=(g["ku"] if d==0 else g["kv"]).copy(); P=g["P"] if d==0 else g["P"].transpose(1,0,2); X=g["T"][0,:,0] if d==0 else g["T"][:,0,1]; k[js]=False
            if P.shape[1]>=5 and np.linalg.norm(P[:,0]-P[:,-1],axis=-1).max()<1e-4 and k.sum()<9: return 9.          # a tube keeps eight sides
            K=np.flatnonzero(k); done=set(); rows=np.flatnonzero(g["kv"] if d==0 else g["ku"])
            for j in js:
                b=np.searchsorted(K,j); l,r=K[b-1],K[b]
                if l in done: continue
                done.add(l); A,B=P[:,l],P[:,r]; m=P[:,l+1:r]; ab=B-A; l2=np.maximum((ab*ab).sum(-1),1e-12); t=np.clip(((m-A[:,None])*ab[:,None]).sum(-1)/l2[:,None],0,1); D=np.linalg.norm(A[:,None]+t[...,None]*ab[:,None]-m,axis=-1); e=max(e,D.max())
                tw=np.linalg.norm(A[rows[:-1]]+B[rows[1:]]-B[rows[:-1]]-A[rows[1:]],axis=-1).max()/4                              # a quad is drawn as two triangles: on one that narrows the picture bends
                if tw>.016: return 9.
                w=(X[l+1:r]-X[l])/(X[r]-X[l]); e=max(e,(np.abs(t-w[None])*np.sqrt(l2)[:,None]).max()*.45)            # the picture must not slip along the surface either
                for q_ in range(l+1,r):
                    for (rr,cc) in pin.get((i,d,q_),()) if q_ in js else (): q=(rr if d==0 else cc); e=max(e,D[q,q_-l-1]*tol/held)
                if e>tol*3: return e
        return e
    H=[(err(L),a) for a,L in loops.items()]; heapq.heapify(H); gone=0
    while H:
        e,a=heapq.heappop(H)
        if e>tol: break
        now=err(loops[a])
        if now>e+1e-7: heapq.heappush(H,(now,a)); continue
        for i,d,j in loops[a]: (G[i]["ku"] if d==0 else G[i]["kv"])[j]=False
        gone+=1
    return gone
def work(P,uv,N,lab,tol):
    """P m,4,3  uv m,4,2  N m,4,3 (normals), lab: piece of every quad -> the same for fewer quads, and from which quad each came."""
    G,rest=nets(P,uv,N,lab); lines(G,tol); A=[P[rest]]; B=[uv[rest]]; C=[N[rest]]; S=[rest]
    for g in G:
        r=np.flatnonzero(g["kv"]); c=np.flatnonzero(g["ku"]); R,Q=np.meshgrid(np.arange(len(r)-1),np.arange(len(c)-1),indexing="ij"); R,Q=R.reshape(-1),Q.reshape(-1); k=g["first"]
        rr=np.stack([r[R+k[e,1]] for e in range(4)],1); cc=np.stack([c[Q+k[e,0]] for e in range(4)],1); A.append(g["P"][rr,cc]); B.append(g["T"][rr,cc]); C.append(g["N"][rr,cc]); S.append(np.full(len(R),g["part"]))
    return np.concatenate(A),np.concatenate(B),np.concatenate(C),np.concatenate(S)
