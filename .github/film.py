"""For the trial client that shoots a film: Sodium, Iris and shaders from Modrinth, laid beside it on the build machine. They are looked through, nothing of them is kept or passed on.
python3 .github/film.py run_dir shader[,shader...]"""
import hashlib, json, os, sys, time, urllib.parse, urllib.request, zipfile
RUN, PACKS = sys.argv[1], [p for p in sys.argv[2].split(",") if p]; MC = "1.21.11"; UA = {"User-Agent": "MASTERRIPTOP/deerteepkir film (github.com/MASTERRIPTOP/deerteepkir)"}
def get(u, raw=False):
    for i in range(6):
        try:
            with urllib.request.urlopen(urllib.request.Request(u, headers=UA), timeout=90) as r: b = r.read(); return b if raw else json.loads(b)
        except Exception as e: print("  again", u, e); time.sleep(4 * (i + 1))
    sys.exit("not to be had: " + u)
def newest(p, loader, game):
    q = "loaders=" + urllib.parse.quote(json.dumps([loader])) + ("&game_versions=" + urllib.parse.quote(json.dumps([MC])) if game else "")
    v = [x for x in get("https://api.modrinth.com/v2/project/%s/version?%s" % (p, q)) if game or any(g.startswith("1.21") for g in x["game_versions"])]
    return sorted(v, key=lambda x: {"release": 0, "beta": 1}.get(x["version_type"], 2))[0]
def lay(v, d):
    f = next((f for f in v["files"] if f["primary"]), v["files"][0]); b = get(f["url"], True); assert hashlib.sha512(b).hexdigest() == f["hashes"]["sha512"]
    os.makedirs(os.path.join(RUN, d), exist_ok=True); open(os.path.join(RUN, d, f["filename"]), "wb").write(b); print(d, f["filename"], v["version_type"]); return f["filename"]
if PACKS:
    for m in ("sodium", "iris"): lay(newest(m, "fabric", True), "mods")
    names = [lay(newest(p, "iris", False), "shaderpacks") for p in PACKS]
    os.makedirs(RUN + "/config", exist_ok=True); open(RUN + "/config/iris.properties", "w").write("enableShaders=true\nshaderPack=%s\nmaxShadowRenderDistance=16\ncolorSpace=SRGB\ndisableUpdateMessage=true\n" % names[0])
    open(RUN + "/config/sodium-options.json", "w").write('{"quality":{"weather_quality":"DEFAULT","leaves_quality":"FANCY","enable_vignette":false},"advanced":{"enable_memory_tracing":false,"use_advanced_staging_buffers":true,"cpu_render_ahead_limit":3},"performance":{"chunk_builder_threads":0,"always_defer_chunk_updates_v2":false,"animate_only_visible_textures":true,"use_entity_culling":false,"use_fog_occlusion":false,"use_block_face_culling":true,"use_no_error_g_l_context":true},"notifications":{"has_cleared_donation_button":true,"has_seen_donation_prompt":true}}')
    # what can be set in the shader, by the names it gives itself: read, not kept
    z = zipfile.ZipFile(os.path.join(RUN, "shaderpacks", names[0])); o = open(RUN + "/shader-options.txt", "w", encoding="utf-8")
    for n in z.namelist():
        if n.endswith((".glsl", ".fsh", ".vsh", ".csh")):
            for l in z.read(n).decode("utf8", "replace").splitlines():
                if "//[" in l.replace(" ", "") and ("#define" in l or "const " in l): o.write(n + ": " + l.strip() + "\n")
        if n.endswith("shaders.properties"): o.write("\n".join(l for l in z.read(n).decode("utf8", "replace").splitlines() if l.startswith("profile.")) + "\n")
    o.close()
    # how the shader is set for the film: a line is "all KEY=VALUE" or "sky3 KEY=VALUE" for one group alone, "feast* KEY=VALUE" for all that begin so
    here = os.path.join(os.path.dirname(os.path.abspath(__file__)), "film-shader.txt")
    if os.path.exists(here):
        who = os.environ.get("TEST_ONLY", ""); want = [l.split()[1] for l in open(here) if len(l.split()) == 2 and (l.split()[0] in ("all", who) or l.split()[0].endswith("*") and who.startswith(l.split()[0][:-1]))]
        if want: open(os.path.join(RUN, "shaderpacks", names[0] + ".txt"), "w").write("\n".join(want) + "\n"); print("shader settings:", want)
# the friend in the New Year's film wears what he wears in the game: his skin as everybody is served it, looked at and not kept
if os.environ.get("TEST_ONLY", "").startswith("feast"): open(os.path.join(RUN, "mate.png"), "wb").write(get("https://textures.minecraft.net/texture/a64dab0e360d6470b790417e38953bcb6d621c45fe9b0772d53ef0c8a92f53c6", True))
