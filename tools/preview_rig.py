"""The big launchers put together exactly as RigRenderer does it: JET=topol|pantsir|tos python3 preview_rig.py out.png"""
import os,sys
from preview_mesh import *
import preview_mesh as PM, copy
SPEC={"topol":dict(ax=(-7.55,-5.35,-3.15,-.95,1.25,3.45,5.65,7.85),R=.80,tx=1.36,turn=(1,.72,.42,0,0,-.25,-.5,-.75),table=(0,0,0),hinge=(0,2.02,9.05)),
 "pantsir":dict(ax=(-3.95,-2.05,1.95,3.40),R=.62,tx=1.03,turn=(1,.72,0,0),table=(0,1.9,2.35),hinge=(0,3.62,2.35)),
 "s400":dict(ax=(-4.60,-2.65,2.30,4.25),R=.66,tx=1.16,turn=(1,.70,0,0),table=(0,0,0),hinge=(0,1.62,5.60)),
 "gepard":dict(ax=(),R=0,tx=0,turn=(),table=(0,1.62,.15),hinge=(0,2.44,.25)),
 "dome":dict(ax=(-3.95,-2.05,1.95,3.40),R=.62,tx=1.03,turn=(1,.72,0,0),table=(0,1.5,2.35),hinge=(0,1.95,3.45)),
 "krasukha":dict(ax=(-3.95,-2.05,1.95,3.40),R=.62,tx=1.03,turn=(1,.72,0,0),table=(0,1.7,2.35),hinge=(0,3.20,2.35)),
 "fuchs":dict(ax=(-2.32,-.57,1.48),R=.63,tx=1.285,turn=(1,.60,0),table=(0,0,0),hinge=(0,2.4,1.05)),
 "iskander":dict(ax=(-4.60,-2.40,1.50,3.70),R=.66,tx=1.16,turn=(1,.70,0,0),table=(0,0,0),hinge=(0,1.90,5.75)),
 "tos":dict(ax=(),R=0,tx=0,turn=(),table=(0,1.40,-.10),hinge=(0,1.95,1.75))}
S0=(PM.V,PM.N,PM.T,copy.deepcopy(PM.F))
def build(az=0.,el=0.,steer=0.,jack=0.,lid=0.,missile=None,radar=0.,caps=24):
    s=SPEC[KEY]; PM.V,PM.N,PM.T=S0[:3]; PM.F.clear(); PM.F.update(copy.deepcopy(S0[3])); inst={k:PM.F.pop(k) for k in("wheel","jack","ram0","ram1","ram2","missile","cap") if k in PM.F}
    B0,BN,T0=PM.V,PM.N,PM.T; V0,N0=B0.copy(),BN.copy(); vs,ns,ts=[V0],[N0],[T0];off=[len(V0)];new=[]
    Ra=rod((0,1,0),az);Re=rod((1,0,0),el);T=np.array(s["table"],float);H=np.array(s["hinge"],float); L=lambda v:(((v-H)@Re.T+H)-T)@Ra.T+T; top=lambda v:(v-T)@Ra.T+T
    for g in list(PM.F):
        i=np.unique(np.array(PM.F[g])); b=g.split("@")[0]
        if b=="lid" and lid: p=np.array(PM.meta[g]["pivot"]);R=rod((1,0,0),lid);V0[i]=(V0[i]-p)@R.T+p;N0[i]=N0[i]@R.T
        if b=="radar" and radar: p=np.array(PM.meta[g]["pivot"]);R=rod((0,1,0),radar);V0[i]=(V0[i]-p)@R.T+p;N0[i]=N0[i]@R.T
        if b in("cage","pod","lid","guns"): V0[i]=L(V0[i]);N0[i]=N0[i]@Re.T@Ra.T
        elif b in("table","track") or b=="radar" and KEY not in("s400","dome"): V0[i]=top(V0[i]);N0[i]=N0[i]@Ra.T
    def put(k,f,R):
        q=np.array(inst[k]);vs.append(f(B0[q].reshape(-1,3)));ns.append(BN[q].reshape(-1,3)@R.T);ts.append(T0[q].reshape(-1,2));new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist());off[0]+=len(q)*4
    for z,k in zip(s["ax"],s["turn"]):
        for sg in(-1,1): R=rod((0,1,0),(0 if sg>0 else 180)+steer*k); put("wheel",lambda v,R=R,z=z,sg=sg:v@R.T+np.array((sg*s["tx"],s["R"],z)),R)
    I=np.eye(3)
    if KEY=="topol":
        for z in(-6.45,-2.06,2.36,6.76):
            for sg in(-1,1): put("jack",lambda v,z=z,sg=sg:v+np.array((sg*.86,.22-.58*jack,z)),I)
        if missile is None: put("missile",lambda v:L(v+np.array((0,3.02,6.4))),Ra@Re)
        else: R=rod((1,0,0),90); put("missile",lambda v:v@R.T+np.array((0,missile,10.05)),R)
    if KEY=="iskander":
        for z in(-3.40,5.05):
            for sg in(-1,1): put("jack",lambda v,z=z,sg=sg:v+np.array((sg*1.12,.22-.58*jack,z)),I)
        for g in list(PM.F):
            if g[:5]=="roof_": i=np.unique(np.array(PM.F[g])); p=np.array(PM.meta[g]["pivot"]); R=rod((0,0,1),(110 if g[5]=="l" else -110)*jack); V0[i]=(V0[i]-p)@R.T+p; N0[i]=N0[i]@R.T
    if KEY=="s400":
        for z in(-3.62,5.45):
            for sg in(-1,1): put("jack",lambda v,z=z,sg=sg:v+np.array((sg*1.02,.22-.58*jack,z)),I)
    if "ram0" in inst:
        xs,a,b,l,n=((-.53,.53),(1.50,1.6),(1.72,3.6),1.9,3) if KEY=="iskander" else ((0,),(1.45,.9),(1.90,3.3),2.5,3) if KEY=="s400" else ((0,),(1.62,2.0),(1.95,5.3),3.3,3) if KEY=="topol" else ((-.45,.45),(1.62,-.35),(1.80,1.0),1.25,2)
        for x in xs:
            p=np.array((x,*a));d=L(np.array((x,*b)))-top(p);m=np.linalg.norm(d);u=Ra.T@(d/m);R=Ra@rod((1,0,0),math.degrees(math.atan2(-u[1],u[2])))
            for k in range(n): o=top(p)+d/m*max(0,(m-l)*k/(n-1)); put("ram%d"%k,lambda v,o=o:v@R.T+o,R)
    if "cap" in inst:
        import json as J; pts=PM.CAPS[:caps]
        for p in pts: put("cap",lambda v,p=p:L(v+np.array(p)),Ra@Re)
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts))
    if new: PM.F["inst"]=new;PM.meta["inst"]={"pivot":[0,0,0],"axis":[1,0,0]}
if KEY in("tos","gepard"):
    import preview_tank_gear as TG
    _b=build
    def build(**k): _b(**k); TG.instance(PM)
if KEY in("pantsir","tos","s400","dome","iskander"):
    import importlib; PM.CAPS=importlib.import_module("riglib_caps").CAPS[KEY]
if __name__=="__main__":
    o=sys.argv[1]
    if KEY=="iskander":
        for z in(-3.40,5.05):
            for sg in(-1,1): put("jack",lambda v,z=z,sg=sg:v+np.array((sg*1.12,.22-.58*jack,z)),I)
        for g in list(PM.F):
            if g[:5]=="roof_": i=np.unique(np.array(PM.F[g])); p=np.array(PM.meta[g]["pivot"]); R=rod((0,0,1),(110 if g[5]=="l" else -110)*jack); V0[i]=(V0[i]-p)@R.T+p; N0[i]=N0[i]@R.T
    if KEY=="s400":
        build(); A=[view(-140,14,1200,620),view(90,0,1200,360),view(40,12,1200,620)]; build(el=90,jack=1,radar=40); A+=[view(-140,8,600,900),view(35,8,600,900)]
        sheet(o,[[A[0]],[A[1]],[A[2]],[A[3],A[4]]],1200)
    elif KEY=="topol":
        build(jack=0); A=[view(-140,14,1300,600),view(90,0,1300,330)]
        build(el=90,jack=1,lid=-115,missile=14); A+=[view(-140,8,650,900)]; build(el=60,jack=1,lid=-115); A+=[view(60,6,650,900)]
        sheet(o,[[A[0]],[A[1]],[A[2],A[3]]],1300)
    else:
        build(); A=[view(-140,14,1200,700),view(90,0,1200,480)]
        build(az=50,el=45 if KEY=="tos" else 55,steer=20,radar=30,caps=18 if KEY=="tos" else 9); A+=[view(-150,10,600,640),view(30,16,600,640)]
        build(az=0,el=0); A+=[view(180,2,600,560),view(0,2,600,560),view(180,89.9,500,800),view(150,18,700,800,zoom=1.9,cen=(0,2.6,0))]
        sheet(o,[[A[0]],[A[1]],[A[2],A[3]],[A[4],A[5]],[A[6],A[7]]],1200)
