"""Puts the new sounds into a tree of the mod and writes sounds.json: every event with its takes and how far the game itself would carry it."""
import sys,os,re,json,glob,shutil
T=sys.argv[1]; A=T+"/src/main/resources/assets/monolith_f35b/"; O=os.environ.get("SND","snd").rstrip("/")+"/out/"; J=json.load(open(A+"sounds.json"))
src=open(T+"/src/main/java/com/monolith/f35b/MonolithF35B.java",encoding="utf-8").read(); rng={a:int(float(b)) for a,b in re.findall(r'sound\("(\w+)", (\d+)\)',src)}
files={}
for f in sorted(glob.glob(O+"**/*.ogg",recursive=True)):
    n=os.path.relpath(f,O)[:-4]; m=re.match(r"(.*?)_(\d)$",n); files.setdefault(m.group(1) if m else n,[]).append(n)
gone=set()
for k,v in files.items():
    ev=k.replace("/","_"); e=J.get(ev,{}); old=[s if isinstance(s,str) else s["name"] for s in e.get("sounds",[])]
    for s in old:
        p=s.split(":")[1]
        if p not in v and not os.path.exists(O+p+".ogg"): gone.add(p)
    e["sounds"]=["monolith_f35b:"+n for n in v]; J[ev]=e
for k,e in J.items():
    r=rng.get(k,0)
    if r>16 and not k.startswith("os_"): e["sounds"]=[dict({"name":s} if isinstance(s,str) else s,attenuation_distance=r) for s in e["sounds"]]
for k,v in files.items():
    for n in v: os.makedirs(os.path.dirname(A+"sounds/"+n),exist_ok=True); shutil.copy(O+n+".ogg",A+"sounds/"+n+".ogg")
used={ (s if isinstance(s,str) else s["name"]).split(":")[1] for e in J.values() for s in e["sounds"]}
for p in sorted(gone):
    if p not in used and os.path.exists(A+"sounds/"+p+".ogg"): os.remove(A+"sounds/"+p+".ogg"); print("gone",p)
miss=[p for p in used if not os.path.exists(A+"sounds/"+p+".ogg")]; print("missing",miss); json.dump(J,open(A+"sounds.json","w",encoding="utf-8"),ensure_ascii=False,indent=2); print(len(J),"events",len(used),"files",sum(os.path.getsize(A+"sounds/"+p+".ogg") for p in used)//1024,"KB")
