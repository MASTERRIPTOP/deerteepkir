"""Preview of the assembled tank: wheels and track links instanced exactly as TankRenderer does it."""
import os,sys; os.environ.setdefault("JET","t90m")
from preview_mesh import *
import preview_mesh as PM
WZ=[-2.17+.855*i for i in range(6)]; RW=.375; TH=.040; ID=(-3.00,.73,.29); SP=(2.98,.72,.295); LINKS=104; TX=1.395; ROLL,RY=(-1.72,0,1.72),.885; SW=("sprocket","idler")
if KEY=="m2a3": WZ=[-1.95+.78*i for i in range(6)]; RW=.305; SP=(2.62,.74,.255); ID=(-2.66,.80,.275); TX=1.34; ROLL,RY=(-1.4,.1,1.5),.90; SW=("idler","sprocket")
if KEY=="raskol": WZ=[-2.45+.98*i for i in range(6)]; RW=.40; SP=(3.18,.80,.31); ID=(-3.16,.82,.31); TX=1.47; ROLL,RY=(-1.95,0,1.95),1.00
STAG=0.
if KEY=="prigovor": WZ=[-2.45+.98*i for i in range(6)]; RW=.40; SP=(3.18,.80,.31); ID=(-3.16,.82,.31); TX=1.47; ROLL,RY=(-1.95,0,1.95),1.00
if KEY=="centurion": WZ=[-2.88+.96*i for i in range(7)]; RW=.42; SP=(3.68,.86,.33); ID=(-3.66,.88,.33); TX=1.62; ROLL,RY=(-2.4,-.8,.8,2.4),1.07
if KEY=="jagdtiger": WZ=[-2.12+.53*i for i in range(9)]; RW=.40; SP=(2.98,.70,.32); ID=(-3.12,.84,.40); TX=1.39; ROLL=(); SW=("idler","sprocket"); STAG=.115
if KEY=="fv4005": WZ=[-2.20+.88*i for i in range(6)]; RW=.40; SP=(3.10,.78,.31); ID=(-3.08,.80,.30); TX=1.33; ROLL,RY=(-2.1,-.7,.7,2.1),1.02
if KEY=="sprut": WZ=[-1.98+.66*i for i in range(7)]; RW=.30; SP=(2.86,.72,.26); ID=(-2.88,.70,.25); TX=1.28; ROLL,RY=(-1.6,-.2,1.2),.84
import fleet
if KEY in fleet.K:
    _k=fleet.K[KEY]; WZ=_k["wheels"]; RW=_k["rw"]; q=lambda t:(t[0],t[1],t[2]); SP=q(_k["rear"]); ID=q(_k["front"]); TX=_k["tx"]; ROLL,RY=_k["rollers"],_k["ry"]; SW=("sprocket","idler") if _k["drive"]=="rear" else ("idler","sprocket"); STAG=_k["stag"]
def belt(dy=(0,)*9):
    """Closed track path (z,y) around sprocket, idler, wheels."""
    C=[SP,ID]+[(z,RW+2*TH-.035+d,RW) for z,d in zip(WZ,dy)]; C=[(z,y,r+TH) for z,y,r in C]; n=len(C); seg=[]
    for i in range(n):
        a,b=C[i],C[(i+1)%n]; D=np.array((b[0]-a[0],b[1]-a[1]));L=np.hypot(*D);d=D/L;s=(a[2]-b[2])/L;nn=np.array((d[1],-d[0]))*math.sqrt(1-s*s)+d*s
        seg.append((np.array(a[:2])+nn*a[2],np.array(b[:2])+nn*b[2],nn))
    P=[]
    for i in range(n):
        a,b,nn=seg[i]
        if i==0: P+=[a+(b-a)*t+np.array((0,-.030*abs(math.sin(t*math.pi*4)))) for t in np.linspace(0,1,33)]
        else: P+=[a,b]
        c=C[(i+1)%n]; n2=seg[(i+1)%n][2]; a0=math.atan2(nn[1],nn[0]); da=(math.atan2(n2[1],n2[0])-a0+math.pi)%(2*math.pi)-math.pi
        if da<0 and i<2: da+=2*math.pi
        if da>0.05: P+=[np.array(c[:2])+c[2]*np.array((math.cos(a0+da*t),math.sin(a0+da*t))) for t in np.linspace(0,1,max(2,int(da/.12)))[1:-1]]
    return np.array(P+[P[0]])
def instance(phase=0.,dy=(0,)*9):
    base={k:PM.F.pop(k) for k in("road","idler","sprocket","roller","link") if k in PM.F}; V0,N0,T0=PM.V,PM.N,PM.T; vs,ns,ts=[V0],[N0],[T0]; off=[len(V0)]; new=[]
    def put(k,R,t):
        q=np.array(base[k]); vs.append(V0[q].reshape(-1,3)@R.T+t); ns.append(N0[q].reshape(-1,3)@R.T); ts.append(T0[q].reshape(-1,2)); new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist()); off[0]+=len(q)*4
    B=belt(dy); L=np.r_[0,np.cumsum(np.hypot(*np.diff(B,axis=0).T))]; LINKS=globals()["LINKS"]=fleet.K[KEY]["links"] if KEY in fleet.K else 104 if KEY=="t90m" else {"raskol":100,"jagdtiger":92,"fv4005":100,"sprut":104,"centurion":110,"prigovor":100}.get(KEY,round(L[-1]/.152)); print(LINKS,"track length %.2f pitch %.4f"%(L[-1],L[-1]/LINKS))
    for sg,x_ in [(q,x) for x in [TX]+([fleet.K[KEY]["x2"]] if KEY in fleet.K and fleet.K[KEY]["x2"] else []) for q in(-1,1)]:
        X=sg*x_; F=rod((0,1,0),0 if sg>0 else 180)
        for i,(z,d) in enumerate(zip(WZ,dy)): put("road",F,(X+sg*STAG*(1 if i%2==0 else -1),RW+2*TH-.035+d,z))
        put(SW[1],F,(X,ID[1],ID[0]));put(SW[0],F,(X,SP[1],SP[0]))
        for z in ROLL: put("roller",F,(X,RY,z))
        for i in range(LINKS):
            s=((i+phase)/LINKS%1)*L[-1]; j=min(np.searchsorted(L,s,"right")-1,len(B)-2); u=(s-L[j])/max(L[j+1]-L[j],1e-9); p=B[j]+(B[j+1]-B[j])*u; d=(B[j+1]-B[j])/max(L[j+1]-L[j],1e-9)
            put("link",rod((1,0,0),math.degrees(math.atan2(-d[1],d[0]))),(X,p[1],p[0]))
    PM.V,PM.N,PM.T=np.concatenate(vs),np.concatenate(ns),np.concatenate(ts); PM.F["gear_all"]=new; PM.meta["gear_all"]=PM.meta["hull"]
if __name__=="__main__":
    instance(); o=sys.argv[1]; T={}
    v=lambda *a,**k:view(*a,**k)
    sheet(o,[[v(-140,14,1200,640)],[v(90,0,1200,420)],[v(40,20,1200,640)],[v(180,89.9,600,900),v(180,3,600,450)]],1200)
    if len(sys.argv)>2: sheet(sys.argv[2],[[v(-150,18,1000,700,zoom=2.6,cen=(0,1.7,-1.2))],[v(-100,4,1000,560,zoom=2.4,cen=(1.5,.8,-1.6))],[v(35,30,1000,700,zoom=2.4,cen=(0,1.7,1.6))]],1000)
