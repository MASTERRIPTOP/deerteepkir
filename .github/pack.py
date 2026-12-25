"""Puts the modpack together: asks Modrinth for the newest builds for our version of the game, checks them against each other, writes a .mrpack that only points at other people's files.
python3 .github/pack.py our.jar run_dir version"""
import hashlib, io, json, os, re, sys, time, urllib.parse, urllib.request, zipfile
OUR, RUN, VER = sys.argv[1:4]; MC = "1.21.11"; UA = {"User-Agent": "MASTERRIPTOP/deerteepkir modpack build (github.com/MASTERRIPTOP/deerteepkir)"}
CORE = "fabric-api sodium iris lithium ferrite-core entityculling immediatelyfast modmenu moreculling dynamic-fps badoptimizations sodium-extra reeses-sodium-options".split()
FEEL = "sound-physics-remastered presence-footsteps lambdynamiclights 3dskinlayers not-enough-animations fallingleaves visuality particle-rain ambientsounds".split()
HELP = "jade jei mouse-tweaks appleskin xaeros-minimap xaeros-world-map".split()        # no voice chat from outside: the mod has its own, with a radio and an intercom
SHADERS = ["complementary-unbound", "complementary-reimagined", "bsl-shaders", "photon-shader", "makeup-ultra-fast-shaders"]
MAIN = "complementary-unbound"
def get(u, raw=False):
    for i in range(5):
        try:
            with urllib.request.urlopen(urllib.request.Request(u, headers=UA), timeout=90) as r: b = r.read(); return b if raw else json.loads(b)
        except Exception as e:
            if getattr(e, "code", 0) == 404: return None
            print("  again", u, e); time.sleep(4 * (i + 1))
    return None
def versions(p, loader="fabric", game=True):
    q = "loaders=" + urllib.parse.quote(json.dumps([loader])) + ("&game_versions=" + urllib.parse.quote(json.dumps([MC])) if game else "")
    v = get("https://api.modrinth.com/v2/project/%s/version?%s" % (p, q)) or []
    return sorted(v, key=lambda x: ({"release": 0, "beta": 1}.get(x["version_type"], 2)))             # the list comes newest first, the sort keeps that
def num(s): return [int(x) for x in re.findall(r"\d+", re.split(r"[+]", s)[0])[:4]]
def cmp(a, b): a, b = num(a), num(b); n = max(len(a), len(b)); a += [0] * (n - len(a)); b += [0] * (n - len(b)); return (a > b) - (a < b)
def ok(ver, pred):
    """Does a version satisfy a predicate of the loader (a string, all words must hold; a list, one of them)?"""
    if isinstance(pred, list): return any(ok(ver, p) for p in pred)
    for w in pred.split():
        if w == "*": continue
        m = re.match(r"(>=|<=|>|<|=|~|\^)?(.*)", w); o, t = m.group(1) or "=", m.group(2)
        if re.search(r"[xX*]", t): k = num(re.split(r"\.?[xX*]", t)[0]); r = num(ver)[:len(k)] == k
        elif o == "~": k = num(t); r = cmp(ver, t) >= 0 and num(ver)[:2] == k[:2]
        elif o == "^": k = num(t); r = cmp(ver, t) >= 0 and num(ver)[:1] == k[:1]
        else: c = cmp(ver, t); r = {">=": c >= 0, "<=": c <= 0, ">": c > 0, "<": c < 0, "=": c == 0}[o]
        if not r: return False
    return True
class Mod:
    def __init__(s, slug, why): s.slug, s.why, s.all, s.i = slug, why, versions(slug), 0; s.load() if s.all else None
    def load(s):
        s.v = s.all[s.i]; s.f = next((f for f in s.v["files"] if f["primary"]), s.v["files"][0]); s.b = get(s.f["url"], True); assert hashlib.sha512(s.b).hexdigest() == s.f["hashes"]["sha512"]
        s.meta = {}
        def walk(z, top):
            z = zipfile.ZipFile(io.BytesIO(z))
            if "fabric.mod.json" not in z.namelist(): return
            j = json.loads(z.read("fabric.mod.json").decode("utf8", "replace"), strict=False); s.meta[j["id"]] = (j.get("version", "0"), j.get("breaks", {}), j.get("depends", {}), top)
            for p in j.get("provides", []): s.meta.setdefault(p, (j.get("version", "0"), {}, {}, False))
            for q in j.get("jars", []):
                try: walk(z.read(q["file"]), False)
                except Exception: pass
        walk(s.b, True)
mods, todo, seen = [], [(p, "") for p in CORE + FEEL + HELP], set()
while todo:
    p, why = todo.pop(0)
    if p in seen: continue
    seen.add(p); m = Mod(p, why)
    if not m.all: print("-- no build of %s for %s %s" % (p, MC, why)); continue
    if m.v["project_id"] in [x.v["project_id"] for x in mods]: continue
    mods.append(m); seen.add(m.v["project_id"]); print("%-28s %-34s %s %s" % (p, m.v["version_number"], m.v["version_type"], why))
    for d in m.v["dependencies"]:
        if d["dependency_type"] == "required" and d.get("project_id") and d["project_id"] not in [x.v["project_id"] for x in mods]: todo.append((d["project_id"], "for " + p))
# what one mod says against another: step back to an older build of the one that complains, until all agree
for turn in range(60):
    have = {}; [have.setdefault(k, (v[0], m)) for m in mods for k, v in m.meta.items()]; bad = None
    for m in mods:
        for k, (v, breaks, depends, top) in m.meta.items():
            for q, p in (breaks or {}).items():
                if q in have and have[q][1] is not m and ok(have[q][0], p): bad = (m, "%s %s breaks %s %s" % (k, v, q, have[q][0])); break
            for q, p in (depends or {}).items():
                if top and q in have and have[q][1] is not m and not ok(have[q][0], p): bad = bad or (have[q][1], "%s %s wants %s %s, there is %s" % (k, v, q, p, have[q][0]))
            if bad: break
        if bad: break
    if not bad: break
    m, why = bad; print("!!", why)
    if m.i + 1 >= len(m.all) or m.i > 12:
        if m.slug in ("fabric-api", "sodium", "iris"): sys.exit("cannot settle: " + why)
        print("   out:", m.slug); mods.remove(m); continue
    m.i += 1; m.load(); print("   ->", m.slug, m.v["version_number"])
files = []; os.makedirs(RUN + "/mods", exist_ok=True); os.makedirs(RUN + "/shaderpacks", exist_ok=True)
def entry(path, f, client="required", server="unsupported"): files.append({"path": path, "hashes": {"sha1": f["hashes"]["sha1"], "sha512": f["hashes"]["sha512"]}, "env": {"client": client, "server": server}, "downloads": [f["url"]], "fileSize": f["size"]})
for m in mods:
    entry("mods/" + m.f["filename"], m.f)
    if m.slug != "fabric-api": open(RUN + "/mods/" + m.f["filename"], "wb").write(m.b)              # the test client brings its own
main = None
for p in SHADERS:
    v = [x for x in versions(p, "iris", False) if any(g.startswith("1.21") for g in x["game_versions"])]
    if not v: print("-- no shader", p); continue
    f = next((f for f in v[0]["files"] if f["primary"]), v[0]["files"][0]); b = get(f["url"], True); assert hashlib.sha512(b).hexdigest() == f["hashes"]["sha512"]; entry("shaderpacks/" + f["filename"], f); open(RUN + "/shaderpacks/" + f["filename"], "wb").write(b); print("shader %-28s %s" % (p, f["filename"]))
    if p == MAIN: main = f["filename"]
loader = next(x["version"] for x in get("https://meta.fabricmc.net/v2/versions/loader") if x["stable"]); print("loader", loader)
here = os.path.dirname(os.path.abspath(__file__)); over = {}
for r, _, l in os.walk(here + "/pack"):
    for n in l: over[os.path.relpath(os.path.join(r, n), here + "/pack")] = open(os.path.join(r, n), "rb").read()
def write(name, title, on):
    o = dict(over); o["config/iris.properties"] = ("enableShaders=%s\nshaderPack=%s\nmaxShadowRenderDistance=%d\ncolorSpace=SRGB\ndisableUpdateMessage=true\n" % (str(on).lower(), main, 16 if on else 8)).encode()
    fs = files if on else [f for f in files if not re.search(r"particle|leaves|visual|ambient|creativecore|Reimagined|BSL|photon", f["path"], re.I)]
    idx = {"formatVersion": 1, "game": "minecraft", "versionId": VER, "name": title, "summary": "Вся техника MONOLITH, прицелы, меню, звук, свет и шейдеры", "files": fs, "dependencies": {"minecraft": MC, "fabric-loader": loader}}
    with zipfile.ZipFile(name, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(idx, ensure_ascii=False, indent=1)); [z.writestr("overrides/" + k, v) for k, v in o.items()]; z.write(OUR, "overrides/mods/" + os.path.basename(OUR), zipfile.ZIP_STORED)
    print(name, len(fs), "files", os.path.getsize(name) >> 20, "MB"); return o
o = write("MONOLITH-ULTRA-%s.mrpack" % VER, "MONOLITH ULTRA", True); l = write("MONOLITH-LITE-%s.mrpack" % VER, "MONOLITH LITE", False)
if "[lite]" in os.environ.get("MSG", ""):                                                             # this time the light one is played
    keep = {f["path"].split("/")[1] for f in json.loads(zipfile.ZipFile("MONOLITH-LITE-%s.mrpack" % VER).read("modrinth.index.json"))["files"]}; o = l
    for d in ("mods", "shaderpacks"): [os.remove(os.path.join(RUN, d, n)) for n in os.listdir(os.path.join(RUN, d)) if n not in keep]
    print("plays", sorted(os.listdir(RUN + "/mods")))
for k, v in o.items():
    p = os.path.join(RUN, k); os.makedirs(os.path.dirname(p), exist_ok=True)
    if k != "options.txt": open(p, "wb").write(v)
open(RUN + "/shader.txt", "w").write(main or "")
