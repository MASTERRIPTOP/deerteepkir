# -*- coding: utf-8 -*-
"""Fewer faces for the same machine: edges fold up where it shows least, and the new faces get a sheet of their own, one pixel of the world to a pixel of the sheet."""
import os,ctypes,subprocess
import numpy as np
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components
H=os.path.dirname(os.path.abspath(__file__)); SO="/tmp/lowpoly.so"
if not os.path.exists(SO) or os.path.getmtime(SO)<os.path.getmtime(H+"/lowpoly.c"): subprocess.check_call(["gcc","-O3","-march=native","-ffast-math","-fno-finite-math-only","-w","-shared","-fPIC","-o",SO,H+"/lowpoly.c","-lm"])
L=ctypes.CDLL(SO); D=ctypes.c_double; FL=ctypes.c_float; p=lambda a:a.ctypes.data_as(ctypes.c_void_p)
def tris(P,N):
    """Quads as triangles that look the way their normals say. -> places, corners, from which quad."""
    m=len(P); T=np.concatenate([P[:,[0,1,2]],P[:,[0,2,3]]]); of=np.concatenate([np.arange(m)]*2); g=np.cross(T[:,1]-T[:,0],T[:,2]-T[:,0]); a=np.linalg.norm(g,axis=1); k=a>1e-10; T,of,g=T[k],of[k],g[k]
    back=(g*N[of]).sum(1)<0; T[back]=T[back][:,::-1]; q,i=np.unique(np.round(T.reshape(-1,3)*2500).astype(np.int64),axis=0,return_inverse=True); i=i.reshape(-1); V=np.zeros((len(q),3)); c=np.bincount(i); 
    for j in range(3): V[:,j]=np.bincount(i,T.reshape(-1,3)[:,j])/c
    F=i.reshape(-1,3).astype(np.int32); k=(F[:,0]!=F[:,1])&(F[:,1]!=F[:,2])&(F[:,0]!=F[:,2]); return V,F[k],of[k],T[k]
def shells(F,nv):
    m=len(F); _,l=connected_components(coo_matrix((np.ones(2*m,np.int8),(np.repeat(F[:,0],2),F[:,1:].reshape(-1))),shape=(nv,nv)),directed=False); _,l=np.unique(l[F[:,0]],return_inverse=True); return l
def boxes(V,F,l):
    c=l.max()+1; lo=np.full((c,3),1e9); hi=-lo
    for i in range(3): np.minimum.at(lo,l,V[F[:,i]]); np.maximum.at(hi,l,V[F[:,i]])
    return hi-lo
def fold(V,F,cost,most,rim=2.,turn=.25):
    V=np.ascontiguousarray(V,np.float64).copy(); F=np.ascontiguousarray(F,np.int32).copy(); fr=np.zeros(len(F),np.int32); n=L.fold(p(V),len(V),p(F),len(F),D(cost),p(np.ascontiguousarray(np.broadcast_to(most,len(V)),np.float64)),D(rim),D(turn),p(fr)); return V,F[:n].copy(),fr[:n].copy()
def buried(occ,Q,N,rays=64,step=.12):
    o=np.zeros(len(Q),np.uint8)
    if len(Q): occ=np.ascontiguousarray(occ,np.float32); Q=np.ascontiguousarray(Q,np.float32); N=np.ascontiguousarray(N,np.float32); L.buried(p(occ),len(occ),p(Q),p(N),len(Q),rays,FL(step),p(o))
    return o>0
def way(n):
    """The side each face is seen from: 0..5, x- x+ y- y+ z- z+."""
    a=np.abs(n)*np.array([1.,1.02,1.01]); k=a.argmax(1); return (k*2+(n[np.arange(len(n)),k]>0)).astype(np.int32)
UV=np.array([[2,1],[0,2],[0,1]])
def charts(V,F,ax,s,most):
    o=np.zeros(len(F),np.int32); V=np.ascontiguousarray(V,np.float64); F=np.ascontiguousarray(F,np.int32); c=L.charts(p(V),p(F),len(F),p(np.ascontiguousarray(ax,np.int32)),D(s),int(most),p(o)); return o,c
def pairs(F,same):
    F=np.ascontiguousarray(F,np.int32); q=np.zeros((len(F),4),np.int32); of=np.zeros(len(F),np.int32); n=L.pairs(p(F),len(F),p(np.ascontiguousarray(same,np.int32)),p(q),p(of)); return q[:n],of[:n]
def colours(occ,G,uv,P,Dn,over):
    o=np.zeros((len(P),2),np.float32); w=np.zeros(len(P),np.int32); a=[np.ascontiguousarray(x,np.float32) for x in(occ,G,uv,P,Dn)]; L.colours(p(a[0]),p(a[1]),p(a[2]),len(occ),p(a[3]),p(a[4]),len(P),FL(over),p(o),p(w)); return o,w
def points(V,F,ch,ax,tile,s,S):
    """The world under every little point of every tile (S by S of them to a pixel)."""
    n=(tile[:,2].astype(np.int64)*tile[:,3])*S*S; off=np.concatenate([[0],np.cumsum(n)]); m=int(off[-1]); pos=np.zeros((m,3),np.float32); tri=np.zeros(m,np.int32); fl=np.zeros(m,np.uint8); di=np.zeros(m,np.float32); a=[np.ascontiguousarray(V,np.float64)]+[np.ascontiguousarray(x,np.int32) for x in(F,ch,ax,tile)]; o=np.ascontiguousarray(off,np.int64)
    L.points(p(a[0]),p(a[1]),p(a[2]),p(a[3]),len(F),p(a[4]),p(o),D(s),S,p(pos),p(tri),p(fl),p(di)); return pos,tri,fl,off
def tiles(V,F,ch,ax,c,s):
    """Which pixels of the world every piece covers: u0 v0 w h."""
    u=UV[ax//2]; r=np.arange(len(F)); lo=np.full((c,2),1e9); hi=-lo
    for k in range(3):
        q=V[F[:,k]]; x=np.stack([q[r,u[:,0]],q[r,u[:,1]]],1)/s; np.minimum.at(lo,ch,x); np.maximum.at(hi,ch,x)
    a=np.floor(lo+1e-4).astype(int); b=np.maximum(a+1,np.ceil(hi-1e-4).astype(int)); return np.concatenate([a,b-a],1)
def thick(V,F):
    """For every corner: how thick the thing is there, the thinnest of the faces round it."""
    T=np.ascontiguousarray(V[F],np.float32); g=np.cross(T[:,1]-T[:,0],T[:,2]-T[:,0]); g=np.ascontiguousarray(g/np.maximum(1e-12,np.linalg.norm(g,axis=1,keepdims=True)),np.float32); c=np.ascontiguousarray(T.mean(1),np.float32); o=np.zeros(len(F),np.float32); L.thick(p(T),len(T),p(c),p(g),len(F),p(o)); r=np.full(len(V),9.)
    for k in range(3): np.minimum.at(r,F[:,k],o)
    return r
