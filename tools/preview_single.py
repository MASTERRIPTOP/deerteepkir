"""Assembled single-rotor helicopter: JET=mi24|ah64|rah66 python3 preview_single.py sheet.png [details.png]"""
import sys
from preview_mesh import *
import preview_mesh as PM
SPEC={"mi24":(4.08,5),"superhind":(4.08,5),"ah64":(3.92,4),"rah66":(3.52,5),"ec665":(3.86,4),"mi26":(7.62,8),"grom":(3.62,4,4.66)}
def rotors(ang=12.,cone=2.):
    base={k:PM.F.pop(k) for k in("hub","blade")}; [PM.F.pop(k,None) for k in("disc@glass","tdisc@glass")]; V0,N0,T0=PM.V,PM.N,PM.T; vs,ns,ts=[V0],[N0],[T0];off=[len(V0)];new=[]; y,n=SPEC[KEY][:2]
    def put(k,R):
        q=np.array(base[k]); vs.append(V0[q].reshape(-1,3)@R.T+(0,y,0)); ns.append(N0[q].reshape(-1,3)@R.T); ts.append(T0[q].reshape(-1,2)); new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist()); off[0]+=len(q)*4
    put("hub",rod((0,1,0),ang))
    for k in range(n): put("blade",rod((0,1,0),ang+360/n*k)@rod((0,0,1),cone))
    for y in SPEC[KEY][2:]:
        put("hub",rod((0,1,0),ang+30))
        for k in range(n): put("blade",rod((0,1,0),ang+30+360/n*k)@rod((0,0,1),cone))
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts)); PM.F["rot"]=new; PM.meta["rot"]=PM.meta["body"]
if __name__=="__main__":
    rotors(); v=view
    sheet(sys.argv[1],[[v(-140,12,1200,640)],[v(90,0,1200,480)],[v(38,18,1200,640)],[v(180,89.9,600,620),v(180,2,600,420)]],1200)
    if len(sys.argv)>2:
        P={"mi24":{"cabup_r":95,"cablo_r":-95,"cabup_l":-95,"cablo_l":95},"superhind":{"cabup_r":95,"cablo_r":-95,"cabup_l":-95,"cablo_l":95},"rah66":{"bay_r":116,"bay_l":-116}}.get(KEY,{})
        sheet(sys.argv[2],[[v(-145,12,1000,700,zoom=2.8,cen=(0,1.9,-3.6))],[v(-75,4,1000,640,zoom=2.6,cen=(1.5,1.6,0),pose=P)],[v(150,8,1000,640,zoom=2.6,cen=(0,2.6,7))]],1000)
