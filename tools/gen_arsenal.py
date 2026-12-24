"""The catalogue of the menu: figures/arsenal.json (written by the vehicles themselves in a test run) plus what was not in that run. python3 tools/gen_arsenal.py figures.json"""
import json, sys, os
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/")
def box(n, skip=("flame","disc","ramp","rocket","booster","chute","spark")):
    v=[]; g=""; b=[9e9]*3+[-9e9]*3
    for l in open(R+"meshes/%s.obj"%n):
        if l[:2]=="v ": v.append(tuple(map(float,l.split()[1:4])))
        elif l[:2]=="g ": g=l[2:].strip()
        elif l[:2]=="f " and not g.startswith(skip):
            for q in l.split()[1:]:
                p=v[int(q.split("/")[0])-1]
                for i in range(3): b[i]=min(b[i],p[i]); b[i+3]=max(b[i+3],p[i])
    return b
def low(n,cg): b=box(n); b[1]-=cg; b[4]-=cg; return [round(x,2) for x in b]
d=json.load(open(sys.argv[1]))
D="geran2 46 lancet 62 orlan 40 liutyi 46 palianytsia 104 bober 44 tu141 112 kosa 42 lis 72 lucas 48 switchblade 56 mq9 66 tb2 44 harop 64 quad 18 agro 10".split()
for n,v in zip(D[::2],D[1::2]): d[n]=dict(group="drone",box=low(n,0),mass=0,kmh=round(int(v)*3.6),seats=0,arms=[["w_maverick",4]] if n in ("mq9","tb2") else [])
d["c17"]=dict(group="jet",box=low("c17",4.90),mass=183000,kmh=0,seats=26,arms=[["w_mk82",24],["w_gbu31",8],["w_moab",1]])
d["an124"]=dict(group="jet",box=low("an124",4.70),mass=295000,kmh=0,seats=24,arms=[["w_fab500",48],["w_fab3000",10],["w_foab",2]])
d["iskander"]=dict(group="rocket",box=low("iskander",1.55),mass=42000,kmh=70,seats=3,arms=[["iskander",2]])
for k,v in d.items():
    if v["group"]=="sea" and k!="lun" and k not in ("raptor","jetski"): v["mass"]={"karakurt":870000,"varshavyanka":3100000,"zubr":555000}[k]
O={"tank":0,"gun":1,"ifv":2,"heli":3,"jet":4,"rocket":5,"sea":6,"car":7,"drone":8}
keys=sorted(d,key=lambda k:O[d[k]["group"]]); os.makedirs(R+"menu",exist_ok=True)
open(R+"menu/arsenal.json","w").write("{\n"+",\n".join('"%s": %s'%(k,json.dumps(d[k],separators=(",",":"))) for k in keys)+"\n}\n"); print(len(d))
