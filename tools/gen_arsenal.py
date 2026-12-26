"""The catalogue of the menu, menu/arsenal.json. The machines of the first hundred stand there as they measured themselves in a test run; those of the second hundred
are added from their tables: figures.json comes from tools/Figures.java (see there), the aircraft from h_jets.py.   python3 tools/gen_arsenal.py figures.json"""
import json,sys,os
F=sys.argv[1]; sys.argv=["x"]; H=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,H); R=os.path.join(H,"../src/main/resources/assets/monolith_f35b/")
COPY={"wheel","road","idler","sprocket","roller","link","rwheel","fwheel","swheelx"}                      # drawn where the wheels are, not where they lie in the file
def box(n,up,skip=("flame","disc","ramp","rocket","booster","chute","spark","net","tdisc")):
    v=[]; g=""; b=[9e9]*3+[-9e9]*3
    for l in open((os.environ.get("MASTERS") or R)+"meshes/%s.obj"%n):
        if l[:2]=="v ": v.append(tuple(map(float,l.split()[1:4])))
        elif l[:2]=="g ": g=l[2:].strip().split("@")[0]
        elif l[:2]=="f " and g not in COPY and not g.startswith(skip):
            for q in l.split()[1:]:
                p=v[int(q.split("/")[0])-1]
                for i in range(3): b[i]=min(b[i],p[i]); b[i+3]=max(b[i+3],p[i])
    if up: b[1]=0                                                                                     # on wheels it stands on the ground, whatever hangs down in the file
    b[1]-=up; b[4]-=up; return [round(x,2) for x in b]
import h_all,h_jets
d=json.load(open(R+"menu/arsenal.json")); f=json.load(open(F)); new=h_all.ids()
for k,(o,_) in h_jets.Jt.items(): f[k]=dict(group="jet",mass=sum(o["mass"]),kmh=0,seats=len(o["seats"]),up=o["wl"],arms=[["w_"+a[0],a[2]] for a in o["arms"]])
for k in new: v=f[k]; d[k]=dict(group=v["group"],box=box(k,v["up"]),mass=v["mass"],kmh=v["kmh"],seats=v["seats"],arms=v["arms"])
O={"tank":0,"gun":1,"ifv":2,"heli":3,"jet":4,"rocket":5,"sea":6,"car":7,"drone":8}
keys=sorted(d,key=lambda k:O[d[k]["group"]]); open(R+"menu/arsenal.json","w").write("{\n"+",\n".join('"%s": %s'%(k,json.dumps(d[k],separators=(",",":"))) for k in keys)+"\n}\n"); print(len(d),"machines,",len(new),"of the second hundred")
