"""Assembled Ka-52 with both rotors, as HeliRenderer draws it."""
import os; os.environ["JET"]="ka52"
from preview_mesh import *
import preview_mesh as PM
LY,UY=3.86,4.72
def rotors(ang=12.,cone=3.,disc=False):
    base={k:PM.F.pop(k) for k in("hub","blade")}; d=PM.F.pop("disc@glass",None) or PM.F.pop("disc",None); V0,N0,T0=PM.V,PM.N,PM.T; vs,ns,ts=[V0],[N0],[T0];off=[len(V0)];new=[]
    def put(k,R,t,mir=1):
        q=np.array(base[k]);S=np.diag((1,1,mir)); q=q if mir>0 else q[:,::-1]; vs.append((V0[q].reshape(-1,3)@S)@R.T+t);ns.append((N0[q].reshape(-1,3)@S)@R.T);ts.append(T0[q].reshape(-1,2));new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist());off[0]+=len(q)*4
    for y,s in((LY,1),(UY,-1)):
        put("hub",rod((0,1,0),s*ang),(0,y,0))
        for k in range(3): put("blade",rod((0,1,0),s*ang+120*k)@rod((0,0,1),cone),(0,y,0),s)
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts)); PM.F["rot"]=new; PM.meta["rot"]=PM.meta["body"]
if __name__=="__main__":
    rotors(); v=view; ng=dict(gear=False)
    sheet(sys.argv[1],[[v(-140,12,1200,640)],[v(90,0,1200,480)],[v(38,20,1200,640)],[v(180,89.9,600,620),v(180,2,600,420)]],1200)
    if len(sys.argv)>2: sheet(sys.argv[2],[[v(-145,12,1000,700,zoom=3,cen=(0,2.1,-2.6))],[v(-60,-8,1000,640,zoom=2.6,cen=(1.5,1.6,0))],[v(150,8,1000,640,zoom=2.6,cen=(0,2.6,5))]],1000)
