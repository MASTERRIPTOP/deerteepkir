"""What the new machines cost in the assembly shop, by weight and by how clever they are. python3 h_recipes.py rewrites their part of factory.txt."""
import os,re,sys
sys.argv=["x"]
import fleet,convoy,h_rigs,h_all
P=os.path.join(h_all.H,"../src/main/resources/data/monolith_f35b/factory.txt"); s=open(P).read(); M="# the second hundred\n"; s=s.split(M)[0].rstrip("\n")+"\n"; o=[]
OLD="t35 kv1 ferdinand isu152 is3 kv2 ft17 tiger1 panther pz4 maus sherman t55a t62m type74 katyusha brdm2 m72 gvozdika akatsiya shilka strela10 grad s125 zu23".split(); NEWEST="abramsx kurganets derivatsia t80bvm k2 t72b3 ariete t15 puma lynx boxer koalitsiya k9 m270 tor buk irist s500 s350 nasams thaad".split()
def line(i,tab,sec,**k): o.append("%s %s %d "%(i,tab,sec)+" ".join("%s=%d"%(q if ":" in q else "part_"+q,v) for q,v in k.items() if v>0))
clever=lambda i:1 if i in OLD else 7 if i in NEWEST else 4
for i in h_all.D["tanks"]: m=fleet.K[i]["mass"]; line(i,"tanks",18+int(m*.36),steel=min(56,max(5,int(m*.62))),engine=2 if m>25 else 1,board=clever(i),gun=1 if i in OLD else 2)
for i in h_all.D["ifv"]: m=fleet.K[i]["mass"]; line(i,"tanks",16+int(m*.45),steel=max(6,int(m*.55)),engine=2 if m>16 else 1,board=clever(i),gun=1,rocket=2 if fleet.K[i].get("tubes") else 0)
for i in h_all.D["guns"]: m=fleet.K[i]["mass"]; line(i,"guns",20+int(m*.4),steel=int(m*.45),engine=2,board=clever(i)-1 or 1,gun=3)
for i in h_all.D["rigs"]: k=h_rigs.R_[i][0]; m=k["mass"]/1000; sam="sam" in k["flags"]; line(i,"guns",18+int(m*.6),steel=max(5,int(m*.42)),engine=2 if m>15 else 1,board=(12 if i in NEWEST else 6) if sam else 6 if i in("shilka","zu23") else clever(i),gun=2 if k.get("muzzles") else 0,rocket=min(14,len(k["tubes"])//2+2) if k["tubes"] else 0)
TOOL=dict(DIG=(2,2),DOZE=(2,1),SCOOP=(2,1),LIFT=(2,2),PLOUGH=(1,1),REAP=(2,2),TRENCH=(2,1),BRIDGE=(2,2),HOSE=(1,1),FUEL=(1,1),TIP=(2,1))
for i in h_all.D["cars"]:
    c=convoy.F[i][0]; m=c.mass/1000; e,b=TOOL.get(c.role,(1,1)); line(i,"cars",max(5,int(6+m*.8)),steel=max(1,int(1+m*.6)),engine=e if m>9 else 1,board=b+(1 if hasattr(c,"weapon") else 0)+(1 if c.__dict__.get("siren") else 0),gun=1 if hasattr(c,"weapon") else 0)
for q,tab in(("helis","helis"),("jets","jets"),("ships","navy")):
    for i in h_all.D[q]:
        import json; J=json.load(open(os.path.join(h_all.H,"h_cost.json"))); o.append("%s %s"%(i,J[i]))
open(P,"w").write(s+M+"\n".join(o)+"\n"); print(len(o),"recipes"); print("\n".join(o[::6]))
