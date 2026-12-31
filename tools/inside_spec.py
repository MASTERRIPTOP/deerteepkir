# -*- coding: utf-8 -*-
"""What the interiors need to know of every armoured machine: read out of Fleet.java, TankModel.java and the meshes, so that there is one truth."""
import json,os,re
import numpy as np
H=os.path.dirname(os.path.abspath(__file__)); R=os.path.normpath(os.path.join(H,"..","src","main")); A=R+"/resources/assets/monolith_f35b"; J=R+"/java/com/monolith/f35b"
def _nums(t): return [float(eval(q,{"__builtins__":{}})) for q in t.split(",") if q.strip()]
def _spec(b):
    d={}
    for m in re.finditer(r"\bs\.(\w+) = (new V3\(([^)]*)\)|new double\[\]\{([^}]*)\}|Math\.toRadians\(([^)]*)\)|(true|false)|([-\d.eE+/ ]+));",b):
        k=m[1]; d[k]=_nums(m[3]) if m[3] is not None else _nums(m[4]) if m[4] is not None else np.radians(float(m[5])) if m[5] is not None else m[6]=="true" if m[6] else float(eval(m[7],{"__builtins__":{}}))
    return d
def _kind(b):
    d={}
    for m in re.finditer(r"\bk\.(\w+) = (?:\"(\w+)\"|(true|false)|new double\[\]\{([^}]*)\}|([-\d.eE+]+));",b):
        d[m[1]]=m[2] if m[2] is not None else m[3]=="true" if m[3] else _nums(m[4]) if m[4] is not None else float(m[5])
    return d
def table():
    T={}; f=open(J+"/physics/Fleet.java",encoding="utf-8").read()
    for b in f.split("k = new Kind();")[1:]: k=_kind(b); k.update(_spec(b)); T[k["id"]]=k
    f=open(J+"/physics/TankModel.java",encoding="utf-8").read(); p=re.split(r"\n\s+(?:Spec )?s = ([A-Z0-9]+);",f)
    for n,b in zip(p[1::2],p[2::2]): d=_spec(b.split("\n    }")[0]); d["id"]=n.lower(); T[d["id"]]=d
    for q in T.values():
        q.setdefault("turretX",0.); q.setdefault("yaw",9.); q.setdefault("auto",q["id"] in("t90m","raskol","prigovor","centurion","sprut","m2a3","btr4")); q.setdefault("ifv",q["id"] in("m2a3","btr4")); q.setdefault("arty",False); q.setdefault("legs",False); q.setdefault("wheeled",False); q.setdefault("squad",6. if q["id"]=="m2a3" else 7. if q["id"]=="btr4" else 0.); q.setdefault("punch",1.); q.setdefault("recoilLen",.3)
    return T
def mesh(k):
    """Boxes of the parts and their hinges."""
    V=[]; F={}; g="mesh"
    for l in open(A+"/meshes/"+k+".obj"):
        p=l.split()
        if not p: continue
        if p[0]=="v": V.append([float(q) for q in p[1:4]])
        elif p[0]=="g": g=p[1]
        elif p[0]=="f" and "~" not in g: F.setdefault(g,set()).update(int(c.split("/")[0])-1 for c in p[1:])
    V=np.array(V); j=json.load(open(A+"/meshes/"+k+"_parts.json")); P=j.get("parts",j)
    return {g:(V[list(i)].min(0),V[list(i)].max(0)) for g,i in F.items()},{g:np.array(q["pivot"],float) for g,q in P.items() if isinstance(q,dict) and "pivot" in q},V,{g:np.array(sorted(i)) for g,i in F.items()}
if __name__=="__main__":
    T=table(); print(len(T))
    for k,q in T.items():
        if not os.path.exists(A+"/meshes/"+k+".obj"): print(k,"no mesh"); continue
        B,P,V,I=mesh(k); t=B.get("turret"); h=B["hull"]; print("%-12s %s auto %d squad %d crewhatch %s hull y %.2f..%.2f z %.2f..%.2f w %.2f | turret piv %s x %.2f..%.2f y %.2f..%.2f z %.2f..%.2f | gun %.2f %.2f eye %s yaw %.2f"%(k,"ifv" if q["ifv"] else "spg" if q["arty"] else "tank",q["auto"],q["squad"],"y" if "hullhatch" in B else "-",h[0][1],h[1][1],h[0][2],h[1][2],h[1][0],np.round(P.get("turret",np.zeros(3)),2),t[0][0],t[1][0],t[0][1],t[1][1],t[0][2],t[1][2],q["gunY"],q["gunZ"],q["eye"],q["yaw"]))
