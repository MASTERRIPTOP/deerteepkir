"""Road wheels and track links for a T-72 family hull, on top of whatever preview_rig has built."""
import math,numpy as np
from preview_mesh import rod
WZ=[-2.17+.855*i for i in range(6)]; RW=.375; TH=.040; ID=(-3.00,.73,.29); SP=(2.98,.72,.295); LINKS=104; TX=1.395; ROLL,RY=(-1.72,0,1.72),.885
from preview_mesh import KEY
if KEY=="gepard": WZ=[-2.1+.7*i for i in range(7)]; RW=.33; ID=(-3.02,.78,.28); SP=(2.98,.80,.30); LINKS=100; TX=1.36; ROLL,RY=(-1.75,-.35,1.05,2.2),.96
def belt():
    C=[SP,ID]+[(z,RW+2*TH-.035,RW) for z in WZ]; C=[(z,y,r+TH) for z,y,r in C]; n=len(C); seg=[]
    for i in range(n):
        a,b=C[i],C[(i+1)%n]; D=np.array((b[0]-a[0],b[1]-a[1]));L=np.hypot(*D);d=D/L;s=(a[2]-b[2])/L;nn=np.array((d[1],-d[0]))*math.sqrt(1-s*s)+d*s; seg.append((np.array(a[:2])+nn*a[2],np.array(b[:2])+nn*b[2],nn))
    P=[]
    for i in range(n):
        a,b,nn=seg[i]; P+=[a+(b-a)*t+np.array((0,-.030*abs(math.sin(t*math.pi*4)))) for t in np.linspace(0,1,33)] if i==0 else [a,b]
        c=C[(i+1)%n]; n2=seg[(i+1)%n][2]; a0=math.atan2(nn[1],nn[0]); da=(math.atan2(n2[1],n2[0])-a0+math.pi)%(2*math.pi)-math.pi
        if da<0 and i<2: da+=2*math.pi
        if da>0.05: P+=[np.array(c[:2])+c[2]*np.array((math.cos(a0+da*t),math.sin(a0+da*t))) for t in np.linspace(0,1,max(2,int(da/.12)))[1:-1]]
    return np.array(P+[P[0]])
import preview_mesh as PM0
SRC=(PM0.V.copy(),PM0.N.copy(),PM0.T.copy(),{k:np.array(PM0.F[k]) for k in("road","idler","sprocket","roller","link") if k in PM0.F})
def instance(PM):
    V0,N0,T0,base=SRC; [PM.F.pop(k,None) for k in base]; vs,ns,ts=[PM.V],[PM.N],[PM.T]; off=[len(PM.V)]; new=[]
    def put(k,R,t): q=base[k]; vs.append(V0[q].reshape(-1,3)@R.T+t); ns.append(N0[q].reshape(-1,3)@R.T); ts.append(T0[q].reshape(-1,2)); new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist()); off[0]+=len(q)*4
    B=belt(); L=np.r_[0,np.cumsum(np.hypot(*np.diff(B,axis=0).T))]
    for sg in(-1,1):
        X=sg*TX; F=rod((0,1,0),0 if sg>0 else 180)
        for z in WZ: put("road",F,(X,RW+2*TH-.035,z))
        put("idler",F,(X,ID[1],ID[0]));put("sprocket",F,(X,SP[1],SP[0]))
        for z in ROLL: put("roller",F,(X,RY,z))
        for i in range(LINKS):
            s=(i/LINKS)*L[-1]; j=min(np.searchsorted(L,s,"right")-1,len(B)-2); u=(s-L[j])/max(L[j+1]-L[j],1e-9); p=B[j]+(B[j+1]-B[j])*u; d=(B[j+1]-B[j])/max(L[j+1]-L[j],1e-9); put("link",rod((1,0,0),math.degrees(math.atan2(-d[1],d[0]))),(X,p[1],p[0]))
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts)); PM.F["gear_all"]=new; PM.meta["gear_all"]={"pivot":[0,0,0],"axis":[1,0,0]}
