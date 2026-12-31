"""The helicopters of the second hundred with their rotors on, one above the other or one behind the other."""
from preview_mesh import *
import preview_mesh as PM
import h_helis2 as h_helis
k_=h_helis.H_[KEY][0]
def rotors(ang=17.,cone=2.,short=1.):
    base={k:PM.F.pop(k) for k in("hub","blade")}; [PM.F.pop(k,None) for k in("disc@glass","tdisc@glass")]; V0,N0,T0=PM.V,PM.N,PM.T; vs,ns,ts=[V0],[N0],[T0];off=[len(V0)];new=[]; t=k_.get("tandem",0)
    for j in range(2 if k_.get("coax") else 1):
        y,z=(k_["low"],-t) if j==0 else (k_["top"],t); m=np.diag((1,1,-1.)) if j==1 or k_.get("clockwise") else np.eye(3)
        def put(k,R): q=np.array(base[k]); vs.append((V0[q].reshape(-1,3)*((short,1,1) if k=="blade" else (1,1,1)))@(m@R).T+(0,y,z)); ns.append(N0[q].reshape(-1,3)@(m@R).T); ts.append(T0[q].reshape(-1,2)); new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist()); off[0]+=len(q)*4
        put("hub",rod((0,1,0),ang+j*30)); [put("blade",rod((0,1,0),ang+j*30+360/k_["blades"]*b)@rod((0,0,1),cone)) for b in range(k_["blades"])]
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts)); PM.F["rot"]=new; PM.meta["rot"]=PM.meta["body"]
import os
if os.environ.get("OPEN"):                                 # doors slid back, the ramp down
    for g in list(PM.F):
        n=g.split("@")[0]; I=np.unique(np.array(PM.F[g]))
        if n.startswith("slide_"): PM.V[I]+=(0,0,k_.get("slide",0))
        if n=="ramp": p=np.array((0,.56,11.2-k_["mast"])); a=k_.get("turn",.72); c_,s_=np.cos(a),np.sin(a); q=PM.V[I]-p; PM.V[I]=np.stack([q[:,0],q[:,1]*c_-q[:,2]*s_,q[:,1]*s_+q[:,2]*c_],1)+p
