"""python3 h_bikes.py [id ...]: the pit bikes with all they need besides pixels: shape and skin, where the hands lie, names, items."""
import sys,json,os,shutil
a_=sys.argv[1:]; sys.argv=["x"]
import h_auto,h_auto6,convoy
import meshlib as M
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/"); PIT="komar osa yula bloha kabanchik motylek sarancha sverchok".split()
f3=lambda v:[round(float(x),4) for x in v]
for k in(a_ or PIT):
    h_auto.build(k); s=convoy.F[k][0]; w=M.PARTS["swheel"]; g=h_auto6.HANDS; e=s.seats[0]
    c=dict(parts=dict(swheel=dict(pivot=f3(w["pivot"]),axis=f3(w["axis"]))),crew=[dict(eye=f3((0,e[2]+.64,e[3]+.02)),yaw=0.0,scale=.8,helmet="truck",r=dict(part="swheel",at=f3(g)),l=dict(part="swheel",at=f3((-g[0],g[1],g[2]))))],screens=[],gauges=[],lamps=[])
    open(R+"cabins/%s.json"%k,"w").write(json.dumps(c,separators=(",",":"))); shutil.copy(R+"cabins/enduro.bin",R+"cabins/%s.bin"%k)
    for d,j in(("items",{"model":{"type":"minecraft:model","model":"monolith_f35b:item/"+k}}),("models/item",{"parent":"minecraft:item/generated","textures":{"layer0":"monolith_f35b:item/"+k}})): open(R+"%s/%s.json"%(d,k),"w").write(json.dumps(j,indent=2))
for l,q in(("ru_ru","ru"),("en_us","en")):
    p=R+"lang/%s.json"%l; raw=open(p,encoding="utf-8").read(); d=json.loads(raw); o={}; new={k:getattr(convoy.F[k][0],q) for k in PIT}
    for x,v in d.items():
        if x.split(".")[-1] in new and x.split(".")[0] in("entity","item"): continue
        o[x]=v
        if x=="item.monolith_f35b.enduro":
            for k,n in new.items(): o["entity.monolith_f35b."+k]=n; o["item.monolith_f35b."+k]=n
    open(p,"w",encoding="utf-8").write(json.dumps(o,ensure_ascii=False,indent=2)+("\n" if raw.endswith("\n") else "")); print(l,len(d),"->",len(o))
