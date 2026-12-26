"""export.py kind id out.npz [gear up: 1]: the triangles of a machine as it stands, its picture"""
import sys,os
import numpy as np
kind,key,out=sys.argv[1:4]; H="/home/claude/hundred/tools"; os.environ["JET"]=key; os.environ.setdefault("REAL","0"); sys.path.insert(0,H); sys.argv=["x"]; sys.dont_write_bytecode=True
import h_sheet; v,y=h_sheet.pose(kind,key); PM=sys.modules["preview_mesh"]; P=[];U=[];G=[];L=[]
FLY=os.environ.get("FLY")
for g in PM.F:
    b=g.split("@")[0]
    if b.startswith("flame") or (FLY and (b.startswith("gear") and kind=="jet" or b.startswith("wheel") and kind=="jet")): continue
    q=np.array(PM.F[g]).reshape(-1,4) if len(PM.F[g]) else None
    if q is None: continue
    t=np.concatenate([q[:,[0,1,2]],q[:,[0,2,3]]]); P.append(PM.V[t]); u=PM.T[t].copy(); u[...,1]=1-u[...,1]; U.append(u); G.append(np.full(len(t),"@glass" in g)); L+= [b]*len(t)
P=np.concatenate(P).astype(np.float32); print(key,len(P),P.reshape(-1,3).min(0).round(2),P.reshape(-1,3).max(0).round(2)); np.savez(out,P=P,U=np.concatenate(U).astype(np.float32),G=np.concatenate(G),tex=PM.tex,names=np.array(L))
