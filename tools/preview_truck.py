"""Assembled HIMARS with wheels and tube caps, as TruckRenderer draws it."""
import os; os.environ["JET"]="himars"
from preview_mesh import *
import preview_mesh as PM
AX=[-2.35,1.15,2.55]; CY=1.98; CENT=[((i-1)*.385,CY+(.5-j)*.385) for j in range(2) for i in range(3)]
def build(az=0.,el=0.,steer=0.,caps=6):
    base={k:PM.F.pop(k) for k in("cap","wheel")}; V0,N0,T0=PM.V.copy(),PM.N.copy(),PM.T; vs,ns,ts=[V0],[N0],[T0];off=[len(V0)];new=[]
    Ra=rod((0,1,0),az);Re=rod((1,0,0),el);T=np.array((0,1.225,2.05));H=np.array((0,1.66,2.82)); L=lambda v:((((v-H)@Re.T+H)-T)@Ra.T+T)
    for g in list(PM.F):
        i=np.unique(np.array(PM.F[g]))
        if g=="table": V0[i]=(V0[i]-T)@Ra.T+T;N0[i]=N0[i]@Ra.T
        if g in("cage","pod"): V0[i]=L(V0[i]);N0[i]=N0[i]@Re.T@Ra.T
    B0,BN=PM.V,PM.N
    def put(k,f,R):
        q=np.array(base[k]);vs.append(f(B0[q].reshape(-1,3)));ns.append(BN[q].reshape(-1,3)@R.T);ts.append(T0[q].reshape(-1,2));new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist());off[0]+=len(q)*4
    for z in AX:
        for sg in(-1,1): R=rod((0,1,0),(0 if sg>0 else 180)+(steer if z<0 else 0)); put("wheel",lambda v,R=R,z=z,sg=sg:v@R.T+np.array((sg*1.01,.60,z)),R)
    for x,y in CENT[:caps]: put("cap",lambda v,x=x,y=y:L(v+np.array((x,y,-.90))),Ra@Re)
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts));PM.F["inst"]=new;PM.meta["inst"]=PM.meta["body"]
if __name__=="__main__":
    a=sys.argv; import copy; S=(PM.V,PM.N,PM.T,copy.deepcopy(PM.F))
    build(); A=[view(-142,14,1200,640),view(90,0,1200,520)]; PM.V,PM.N,PM.T=S[:3];PM.F=copy.deepcopy(S[3]); globals()["F"]=PM.F
    build(-60,52,18); sheet(a[1],[[A[0]],[A[1]],[view(38,14,1200,760)],[view(180,89.9,600,760),view(180,3,600,600)]],1200)
