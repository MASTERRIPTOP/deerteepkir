"""Pickups with their wheels on: JET=v9|shakal|shershen python3 preview_pickup.py out.png [details.png]"""
import os,sys,copy
from preview_mesh import *
import preview_mesh as PM
SPEC={"v9":(1.68,.41,.83,None),"shakal":(1.545,.43,.79,None),"shershen":(1.50,.41,.76,None)}
S0=(PM.V,PM.N,PM.T,copy.deepcopy(PM.F))
def build(steer=0.,az=0.,el=0.):
    a,R,tx,_=SPEC[KEY]; PM.V,PM.N,PM.T=S0[:3]; PM.F.clear(); PM.F.update(copy.deepcopy(S0[3])); w={k:PM.F.pop(k) for k in("wheel","cap") if k in PM.F}; B,BN,T0=PM.V,PM.N,PM.T; V0,N0=B.copy(),BN.copy(); vs,ns,ts=[V0],[N0],[T0];off=[len(V0)];new=[]
    if "mount" in PM.meta:
        P=np.array(PM.meta["mount"]["pivot"]);H=np.array(PM.meta["gun"]["pivot"]);Ra=rod((0,1,0),az);Re=rod((1,0,0),el)
        for g in list(PM.F):
            i=np.unique(np.array(PM.F[g])); b=g.split("@")[0]
            if b=="gun": V0[i]=(V0[i]-H)@Re.T+H;N0[i]=N0[i]@Re.T
            if b in("gun","mount"): V0[i]=(V0[i]-P)@Ra.T+P;N0[i]=N0[i]@Ra.T
    def put(k,f,R):
        q=np.array(w[k]);vs.append(f(B[q].reshape(-1,3)));ns.append(BN[q].reshape(-1,3)@R.T);ts.append(T0[q].reshape(-1,2));new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist());off[0]+=len(q)*4
    for z in(-a,a):
        for sg in(-1,1): Q=rod((0,1,0),(0 if sg>0 else 180)+(steer if z<0 else 0)); put("wheel",lambda v,Q=Q,z=z,sg=sg:v@Q.T+np.array((sg*tx,R,z)),Q)
    if "cap" in w:
        from gen_shershen_mesh import TUBES
        for x,y,z in TUBES: put("cap",lambda v,x=x,y=y,z=z:(((v+np.array((x,y,z))-H)@Re.T+H)-P)@Ra.T+P,Ra@Re)
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts)); PM.F["inst"]=new; PM.meta["inst"]=PM.meta["body"]
if __name__=="__main__":
    build(18); v=view
    sheet(sys.argv[1],[[v(-145,12,1200,680)],[v(90,0,1200,480)],[v(35,16,1200,680)],[v(180,1,600,520),v(0,1,600,520)]],1200)
    if len(sys.argv)>2: build(0,40,12); sheet(sys.argv[2],[[v(-160,6,1000,640,zoom=2.3,cen=(.3,1.1,-2.0))],[v(-90,8,1000,640,zoom=1.9,cen=(.9,1.2,0),pose={"door_fr":-62,"door_rr":-55,"tailgate":88})],[v(20,38,1000,640,zoom=1.6,cen=(0,1.4,1.4),pose={"tailgate":88})]],1000)
