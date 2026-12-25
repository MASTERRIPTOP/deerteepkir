"""The launchers of the second hundred put together as RigRenderer does it."""
import copy
from preview_mesh import *
import preview_mesh as PM
import h_rigs
k_=h_rigs.R_[KEY][0]; S0=(PM.V,PM.N,PM.T,copy.deepcopy(PM.F))
def build(az=0.,el=0.,steer=0.,jack=0.,caps=99):
    PM.V,PM.N,PM.T=S0[:3]; PM.F.clear(); PM.F.update(copy.deepcopy(S0[3])); k=k_; m=k["mount"]
    inst={n:PM.F.pop(n) for n in("wheel","jack","ram0","ram1","ram2","cap","road","idler","sprocket","roller","link") if n in PM.F}
    B0,BN,T0=PM.V,PM.N,PM.T; V0,N0=B0.copy(),BN.copy(); vs,ns,ts=[V0],[N0],[T0]; off=[len(V0)]; new=[]
    Ra=rod((0,1,0),az); Re=rod((1,0,0),el); T=np.array((0,0,m[0]),float); Hh=np.array((0,m[1],m[2]),float); L=lambda v:(((v-Hh)@Re.T+Hh)-T)@Ra.T+T; top=lambda v:(v-T)@Ra.T+T
    for g in list(PM.F):
        i=np.unique(np.array(PM.F[g])); b=g.split("@")[0]
        if b in("cage","pod","lid","guns"): V0[i]=L(V0[i]); N0[i]=N0[i]@Re.T@Ra.T
        elif b in("table","track","radar"): V0[i]=top(V0[i]); N0[i]=N0[i]@Ra.T
    def put(n,f,R): q=np.array(inst[n]); vs.append(f(B0[q].reshape(-1,3))); ns.append(BN[q].reshape(-1,3)@R.T); ts.append(T0[q].reshape(-1,2)); new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist()); off[0]+=len(q)*4
    I=np.eye(3)
    if "wheel" in inst:
        for z,t in zip(k["axle"],k.get("turn",[0]*9)):
            for sg in(-1,1): R=rod((0,1,0),(0 if sg>0 else 180)+steer*t); put("wheel",lambda v,R=R,z=z,sg=sg:v@R.T+np.array((sg*k["tx"],k["R"],z)),R)
    if "jack" in inst:
        for z in k["jackZ"]:
            for sg in(-1,1): put("jack",lambda v,z=z,sg=sg:v+np.array((sg*k["jackX"],.22-.58*jack,z)),I)
    if "ram0" in inst and k.get("ram"):
        r=k["ram"]
        for x in r["x"]:
            p=np.array((x+r["foot"][0],r["foot"][1],r["foot"][2]),float); d=L(np.array((x+r["head"][0],r["head"][1],r["head"][2]),float))-top(p); n=np.linalg.norm(d); u=Ra.T@(d/n); R=Ra@rod((1,0,0),math.degrees(math.atan2(-u[1],u[2])))
            for i in range(r["n"]): o=top(p)+d/n*max(0,(n-r["len"])*i/(r["n"]-1)); put("ram%d"%i,lambda v,o=o:v@R.T+o,R)
    if "cap" in inst:
        for p in k["tubes"][:caps]: put("cap",lambda v,p=p:L(v+np.array(p)),Ra@Re)
    if "road" in inst:
        import preview_tank as P, fleet
        P.WZ=k["axle"]; P.RW=k["R"]; P.SP=k["rear_"]; P.ID=k["front_"]; P.TX=k["tx"]; P.ROLL,P.RY=k["rollers"],k["ry"]; links=fleet.pitch_links(dict(rw=k["R"],rear=k["rear_"],front=k["front_"],wheels=k["axle"])); B=P.belt((0,)*len(P.WZ)); S=np.r_[0,np.cumsum(np.hypot(*np.diff(B,axis=0).T))]
        for sg in(-1,1):
            X=sg*k["tx"]; F_=rod((0,1,0),0 if sg>0 else 180); at=lambda n,y,z:put(n,lambda v:v@F_.T+np.array((X,y,z)),F_)
            for z in k["axle"]: at("road",k["R"]+.045,z)
            at("idler",k["front_"][1],k["front_"][0]); at("sprocket",k["rear_"][1],k["rear_"][0]); [at("roller",k["ry"],z) for z in k["rollers"]]
            for i in range(links):
                s=i/links*S[-1]; j=min(np.searchsorted(S,s,"right")-1,len(B)-2); u=(s-S[j])/max(S[j+1]-S[j],1e-9); p=B[j]+(B[j+1]-B[j])*u; d=(B[j+1]-B[j])/max(S[j+1]-S[j],1e-9); R=rod((1,0,0),math.degrees(math.atan2(-d[1],d[0]))); put("link",lambda v,R=R,p=p:v@R.T+np.array((X,p[1],p[0])),R)
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts))
    if new: PM.F["inst"]=new; PM.meta["inst"]={"pivot":[0,0,0],"axis":[1,0,0]}
