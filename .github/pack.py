"""Puts the modpack together: asks Modrinth for the newest builds for our version of the game, checks them against each other, writes a .mrpack that only points at other people's files.
With [zip] in the commit message it also writes the packs as plain zips, ready to be unpacked into the game's folder.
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
main = None; shaders = []
for p in SHADERS:
    v = [x for x in versions(p, "iris", False) if any(g.startswith("1.21") for g in x["game_versions"])]
    if not v: print("-- no shader", p); continue
    f = next((f for f in v[0]["files"] if f["primary"]), v[0]["files"][0]); b = get(f["url"], True); assert hashlib.sha512(b).hexdigest() == f["hashes"]["sha512"]; entry("shaderpacks/" + f["filename"], f); open(RUN + "/shaderpacks/" + f["filename"], "wb").write(b); print("shader %-28s %s" % (p, f["filename"])); shaders.append({"slug": p, "f": f, "b": b, "pid": v[0]["project_id"], "ver": v[0]["version_number"]})
    if p == MAIN: main = f["filename"]
loader = next(x["version"] for x in get("https://meta.fabricmc.net/v2/versions/loader") if x["stable"]); print("loader", loader)
here = os.path.dirname(os.path.abspath(__file__)); over = {}
for r, _, l in os.walk(here + "/pack"):
    for n in l: over[os.path.relpath(os.path.join(r, n), here + "/pack")] = open(os.path.join(r, n), "rb").read()
def subset(on): return files if on else [f for f in files if not re.search(r"particle|leaves|visual|ambient|creativecore|Reimagined|BSL|photon", f["path"], re.I)]
def write(name, title, on):
    o = dict(over)
    if not on: o["options.txt"] = o["options.txt"].replace(b"renderDistance:12", b"renderDistance:8").replace(b"simulationDistance:8", b"simulationDistance:6").replace(b"entityDistanceScaling:1.5", b"entityDistanceScaling:1.0")
    o["config/iris.properties"] = ("enableShaders=%s\nshaderPack=%s\nmaxShadowRenderDistance=%d\ncolorSpace=SRGB\ndisableUpdateMessage=true\n" % (str(on).lower(), main, 16 if on else 8)).encode()
    fs = subset(on)
    idx = {"formatVersion": 1, "game": "minecraft", "versionId": VER, "name": title, "summary": "Вся техника MONOLITH, прицелы, меню, звук, свет и шейдеры", "files": fs, "dependencies": {"minecraft": MC, "fabric-loader": loader}}
    with zipfile.ZipFile(name, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(idx, ensure_ascii=False, indent=1)); [z.writestr("overrides/" + k, v) for k, v in o.items()]; z.write(OUR, "overrides/mods/" + os.path.basename(OUR), zipfile.ZIP_STORED)
    print(name, len(fs), "files", os.path.getsize(name) >> 20, "MB"); return o
o = write("MONOLITH-ULTRA-%s.mrpack" % VER, "MONOLITH ULTRA", True); l = write("MONOLITH-LITE-%s.mrpack" % VER, "MONOLITH LITE", False)

# ---- the same packs as plain zips, for launchers that take no .mrpack: unpacked into the game's folder they are ready to play.
# A pack only points at other people's files. A zip carries copies of them, so only what its licence lets be passed on goes in;
# everything else gets a link in a page inside the zip, and a mod that needs one of those stays out with it.
FREE = set("mit apache-2.0 lgpl-2.1 lgpl-2.1-only lgpl-2.1-or-later lgpl-3.0 lgpl-3.0-only lgpl-3.0-or-later gpl-2.0 gpl-2.0-only gpl-2.0-or-later gpl-3.0 gpl-3.0-only gpl-3.0-or-later mpl-2.0 cc0-1.0 unlicense bsd-2-clause bsd-3-clause isc zlib 0bsd polyform-shield-1.0.0 licenseref-polyform-shield-1.0.0 licenseref-polyform-shield-1.0".split())      # PolyForm Shield lets copies be passed on, with the address of its terms
NOTE = {"xaeros-minimap": "мини-карта", "xaeros-world-map": "карта мира", "jade": "подсказка, на что смотришь", "entityculling": "не рисует то, чего не видно: выше FPS", "3dskinlayers": "объёмный второй слой скина",
        "not-enough-animations": "анимации рук со стороны", "complementary-unbound": "шейдер, главный в сборке", "complementary-reimagined": "шейдер", "bsl-shaders": "шейдер", "photon-shader": "шейдер", "makeup-ultra-fast-shaders": "лёгкий шейдер",
        "sound-physics-remastered": "эхо и глухой звук за стеной", "presence-footsteps": "звук шагов", "lambdynamiclights": "свет от факела в руке", "fallingleaves": "падающие листья", "visuality": "мелкие эффекты", "particle-rain": "дождь и снег частицами",
        "ambientsounds": "звуки природы", "jei": "рецепты", "mouse-tweaks": "удобная мышь в инвентаре", "appleskin": "сытость еды", "modmenu": "список модов", "dynamic-fps": "бережёт заряд, когда игра свёрнута"}
def about(pid):
    p = get("https://api.modrinth.com/v2/project/%s" % pid) or {}; l = p.get("license") or {}
    return {"title": p.get("title") or pid, "slug": p.get("slug") or pid, "lic": l.get("id") or "?", "name": l.get("name") or l.get("id") or "?", "url": l.get("url") or ("https://polyformproject.org/licenses/shield/1.0.0" if "polyform-shield" in (l.get("id") or "").lower() else ""), "src": p.get("source_url") or "", "kind": p.get("project_type") or "mod"}
def plain(name, title, on, o):
    paths = {f["path"] for f in subset(on)}
    pool = [m for m in mods if "mods/" + m.f["filename"] in paths]; keep = [m for m in pool if m.free]
    while True:
        ids = {m.v["project_id"] for m in keep}; gone = [m for m in keep if any(d["dependency_type"] == "required" and d.get("project_id") and d["project_id"] not in ids for d in m.v["dependencies"])]
        if not gone: break
        for m in gone: keep.remove(m); print("   stays out with what it needs:", m.slug)
    sh = [x for x in shaders if "shaderpacks/" + x["f"]["filename"] in paths]; shk = [x for x in sh if x["free"] and any(m.slug == "iris" for m in keep)]      # a shader without Iris is dead weight
    out = [("mods", m.info, m.f) for m in pool if m not in keep] + [("shaderpacks", x["info"], x["f"]) for x in sh if x not in shk]
    shown = main if any(x["f"]["filename"] == main for x in shk) else shk[0]["f"]["filename"] if shk else main; lit = on and bool(shk)
    o = dict(o); o["config/iris.properties"] = ("enableShaders=%s\nshaderPack=%s\nmaxShadowRenderDistance=%d\ncolorSpace=SRGB\ndisableUpdateMessage=true\n" % (str(lit).lower(), shown, 16 if on else 8)).encode()
    t = ["MONOLITH %s %s: сборка в zip" % (title.split()[-1], VER), "", "Как поставить",
         "1. В лаунчере должны стоять Minecraft %s и Fabric (загрузчик %s или новее)." % (MC, loader),
         "2. Убери из папки mods игры старые моды или начни с пустой папки: два одинаковых мода игра не запустит.",
         "3. Распакуй этот архив прямо в папку игры (.minecraft или папка сборки в лаунчере). Папки mods, config%s лягут на место." % (" и shaderpacks" if shk else ""), "",
         "Файл options.txt заменит твои настройки и клавиши на настройки сборки: так шейдеры, карта и прицелы не спорят за клавиши.", "Не хочешь менять свои: не распаковывай его.", "",
         "Что внутри", "- MONOLITH %s: вся техника и физика, один файл." % VER, "- Fabric API и другие моды, всего %d: скорость, графика, звук, удобства." % len(keep)]
    if shk: t.append("- Шейдеры: %s. %s" % (", ".join(x["info"]["title"] for x in shk), "Включены сразу, F10 выключает." if lit else "Выключены, F10 включает."))
    if out: t += ["", "Чего нет", "В архив не вошло: %s." % ", ".join(i["title"] for _, i, _ in out), "У них лицензии, по которым копии раздавать нельзя или можно только с оговорками, либо они не работают без таких модов.", "Всё это не обязательно, игра идёт и без них.", "Ссылки лежат в файле ДОКАЧАТЬ.html: скачал и положил в mods%s." % (" или shaderpacks" if any(d == "shaderpacks" for d, _, _ in out) else "")]
    t += ["", "Чьи моды внутри и на каких условиях: ЛИЦЕНЗИИ.txt."]
    lic = ["Чужие моды и шейдеры в этом архиве лежат без изменений, как их выложили авторы на modrinth.com.", ""]
    for i, f, v in [(m.info, m.f, m.v["version_number"]) for m in keep] + [(x["info"], x["f"], x["ver"]) for x in shk]:
        lic.append("- %s %s (%s)\n  лицензия: %s%s\n  страница: https://modrinth.com/%s/%s%s" % (i["title"], v, f["filename"], i["name"], " " + i["url"] if i["url"] else "", i["kind"], i["slug"], "\n  исходники: " + i["src"] if i["src"] else ""))
    esc = lambda q: q.replace("&", "&amp;").replace("<", "&lt;").replace('"', "&quot;")
    page = ['<!doctype html><html lang="ru"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>MONOLITH: докачать</title>',
            "<style>body{background:#0b0c0e;color:#e9e5dc;font:17px/1.45 system-ui,sans-serif;margin:0;padding:18px;max-width:720px}h1{font-size:22px;color:#ffc46a}p{color:#b9b5ab}a{display:block;margin:10px 0;padding:14px 16px;background:#16181c;border-left:4px solid #ffb03a;color:#fff;text-decoration:none}a b{display:block;font-size:18px}a span{color:#b9b5ab;font-size:14px}</style>",
            "<h1>Что не вошло в архив</h1><p>У этих модов и шейдеров лицензии, по которым копии раздавать нельзя или можно только с оговорками, поэтому здесь только ссылки на их файлы с modrinth.com. Всё это не обязательно. Нажми, скачай и положи в названную папку игры.</p>"]
    for d, i, f in out: page.append('<a href="%s"><b>%s</b><span>%sкласть в папку %s · %s</span></a>' % (esc(f["url"]), esc(i["title"]), esc(NOTE[i["slug"]] + " · " if i["slug"] in NOTE else ""), d, esc(f["filename"])))
    with zipfile.ZipFile(name, "w", zipfile.ZIP_STORED) as z:
        z.write(OUR, "mods/" + os.path.basename(OUR))
        for m in keep: z.writestr("mods/" + m.f["filename"], m.b)
        for x in shk: z.writestr("shaderpacks/" + x["f"]["filename"], x["b"])
        for k, v in o.items(): z.writestr(k, v)
        z.writestr("ПРОЧТИ.txt", "\r\n".join(t) + "\r\n"); z.writestr("ЛИЦЕНЗИИ.txt", "\r\n".join(lic).replace("\n  ", "\r\n  ") + "\r\n")
        if out: z.writestr("ДОКАЧАТЬ.html", "\n".join(page) + "\n")
    print(name, 1 + len(keep), "mods", len(shk), "shaders inside,", len(out), "left as links:", [i["slug"] for _, i, _ in out], os.path.getsize(name) >> 20, "MB")
    return o, {os.path.basename(OUR)} | {m.f["filename"] for m in keep} | {x["f"]["filename"] for x in shk}, shown if lit else ""
if "[zip]" in os.environ.get("MSG", ""):
    for x in mods + shaders:
        i = about(x.v["project_id"] if isinstance(x, Mod) else x["pid"]); free = i["lic"].lower() in FREE
        if isinstance(x, Mod): x.info, x.free = i, free
        else: x["info"], x["free"] = i, free
        print("licence %-30s %-34s %s" % (i["slug"], i["lic"], "in the zip" if free else "a link only"))
    zu = plain("MONOLITH-ULTRA-%s.zip" % VER, "MONOLITH ULTRA", True, o); zl = plain("MONOLITH-LITE-%s.zip" % VER, "MONOLITH LITE", False, l)
    o, keep, main = zl if "[lite]" in os.environ.get("MSG", "") else zu                                  # the zip is what is played this time, exactly what is in it
    for d in ("mods", "shaderpacks"): [os.remove(os.path.join(RUN, d, n)) for n in os.listdir(os.path.join(RUN, d)) if n not in keep]
    print("plays the zip", sorted(os.listdir(RUN + "/mods")), sorted(os.listdir(RUN + "/shaderpacks")), "shader on:", main or "none")
elif "[lite]" in os.environ.get("MSG", ""):                                                           # this time the light one is played
    keep = {f["path"].split("/")[1] for f in json.loads(zipfile.ZipFile("MONOLITH-LITE-%s.mrpack" % VER).read("modrinth.index.json"))["files"]}; o = l
    for d in ("mods", "shaderpacks"): [os.remove(os.path.join(RUN, d, n)) for n in os.listdir(os.path.join(RUN, d)) if n not in keep]
    print("plays", sorted(os.listdir(RUN + "/mods")))
for k, v in o.items():
    p = os.path.join(RUN, k); os.makedirs(os.path.dirname(p), exist_ok=True)
    if k != "options.txt": open(p, "wb").write(v)
open(RUN + "/shader.txt", "w").write(main or "")
