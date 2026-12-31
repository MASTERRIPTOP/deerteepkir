"""The drones of gen_uav_mesh.py on their catapults and in flight: JET=<key> python3 preview_uav.py out.png"""
import sys
from preview_mesh import *
import preview_mesh as PM, copy
RAMP={"palianytsia":(1.45,.9,16),"bober":(1.45,1.0,12),"lucas":(1.30,1.0,14),"geran2":(1.35,1.1,14),"lancet":(1.10,.6,18),"switchblade":(.78,.25,35),"harop":(1.50,.8,14),"tb2":(1.32,0,0),"mq9":(1.70,0,0),"geran3":(1.40,1.1,14),"geran4":(1.40,1.1,14),"geran5":(1.62,1.5,13),"filin":(2.04,.2,11.2)}
PYL={"tb2":((1.20,-.09,.0),(2.35,-.09,.0)),"mq9":((1.55,-.43,-.10),(2.75,-.38,-.10))}
def hang():
    if KEY not in PYL or "rocket" not in PM.F: return
    q=np.array(PM.F.pop("rocket")); vs,ns,ts,new=[PM.V],[PM.N],[PM.T],[]; o=len(PM.V)
    for x,y,z in PYL[KEY]:
        for sg in (-1,1): vs.append(PM.V[q].reshape(-1,3)+(sg*x,y,z)); ns.append(PM.N[q].reshape(-1,3)); ts.append(PM.T[q].reshape(-1,2)); new+=(np.arange(len(q)*4).reshape(-1,4)+o).tolist(); o+=len(q)*4
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts)); PM.F["arms"]=new; PM.meta["arms"]=PM.meta["body"]
if __name__=="__main__":
    v=view; hang()
    if KEY=="terminal": sheet(sys.argv[1],[[v(200,18,620,640),v(20,14,620,640)],[v(180,35,1240,760,zoom=2.4,cen=(0,1.0,0))]],1240); sys.exit()
    ramp=PM.F.pop("ramp",None); rows=[[v(38,18,1200,560)],[v(-148,14,1200,560)],[v(180,89.9,600,560),v(180,-89.9,600,560)],[v(90,0,800,300),v(180,2,400,300)]]
    if ramp:
        y,z,p=RAMP[KEY]; R=rod((1,0,0),p); own=sorted({i for g in PM.F for q in PM.F[g] for i in q}); PM.V=PM.V.copy(); PM.N=PM.N.copy(); PM.V[own]=PM.V[own]@R.T+(0,y,z); PM.N[own]=PM.N[own]@R.T; PM.F["ramp"]=ramp; PM.F.pop("wings",None); rows.append([v(-50,12,1200,620)])
    sheet(sys.argv[1],rows,1200)
