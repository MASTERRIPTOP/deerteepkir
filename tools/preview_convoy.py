"""JET=<id> python3 preview_convoy.py out.png : an army vehicle with its wheels on."""
import os,sys,copy
from preview_mesh import *
import preview_mesh as PM
import convoy
def build(steer=0.,az=0.,el=0.):
    s=convoy.F[KEY][0]; w=PM.F.pop("wheel"); B,BN,T0=PM.V,PM.N,PM.T; V0,N0=B.copy(),BN.copy(); vs,ns,ts=[V0],[N0],[T0]; off=len(V0); new=[]
    if "mount" in PM.meta:
        P=np.array(PM.meta["mount"]["pivot"]);Hh=np.array(PM.meta["gun"]["pivot"]);Ra=rod((0,1,0),az);Re=rod((1,0,0),el)
        for g in list(PM.F):
            i=np.unique(np.array(PM.F[g])); b=g.split("@")[0]
            if b=="gun": V0[i]=(V0[i]-Hh)@Re.T+Hh;N0[i]=N0[i]@Re.T
            if b in("gun","mount"): V0[i]=(V0[i]-P)@Ra.T+P;N0[i]=N0[i]@Ra.T
    q=np.array(w)
    for i,z in enumerate(s.axles):
        for sg in(-1,1): R=rod((0,1,0),(0 if sg>0 else 180)+(steer*(1 if i==0 else .6) if i<s.steer else 0)); vs.append(B[q].reshape(-1,3)@R.T+np.array((sg*s.tx,s.R,z)));ns.append(BN[q].reshape(-1,3)@R.T);ts.append(T0[q].reshape(-1,2));new+=(np.arange(len(q)*4).reshape(-1,4)+off).tolist();off+=len(q)*4
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts)); PM.F["inst"]=new; PM.meta["inst"]=PM.meta["body"]
if __name__=="__main__":
    build(16,-14,6); sheet(sys.argv[1],[[view(-145,14,760,480),view(35,18,760,480)]],1520)
