"""Gather the game's own pictures, letters and short sounds for the workplace: no music, no records, few languages."""
import glob, json, os, shutil
home = os.path.expanduser("~")
root = [d for d in (home + "/.gradle/caches/fabric-loom/assets",) if os.path.isdir(d)][0]
print(os.listdir(root + "/indexes"))
idx = max(glob.glob(root + "/indexes/*.json"), key=os.path.getmtime)
o = json.load(open(idx))["objects"]
os.makedirs("kit/assets/indexes", exist_ok=True)
keep = {}
for k, v in o.items():
    if k.startswith(("minecraft/sounds/music/", "minecraft/sounds/records/", "minecraft/sounds/ambient/", "realms/")): continue
    if k.startswith("minecraft/lang/") and not k.endswith(("ru_ru.json", "de_de.json", "en_gb.json")): continue
    keep[k] = v
    h = v["hash"]; d = "kit/assets/objects/" + h[:2]; os.makedirs(d, exist_ok=True); shutil.copy(root + "/objects/" + h[:2] + "/" + h, d)
json.dump({"objects": keep}, open("kit/assets/indexes/" + os.path.basename(idx), "w"))
print(len(keep), "of", len(o), sum(v["size"] for v in keep.values()) / 1e6, "MB")
