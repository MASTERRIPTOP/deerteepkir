# -*- coding: utf-8 -*-
"""python3 h_scale.py: machines that are drawn bigger than they were modelled, and the rider on them.

The two-wheelers were built to the size of real ones, and a player of this game is not built like a man: he is as broad as he is long in the leg, and on a
real pit bike he looks like a bear on a child's toy. h_scale.json says for each of them how much bigger it is in the game and how big its rider is drawn.
This puts that into everything that was written at the modelled size: the mesh and its decals, the pivots of its parts, where the rider's eyes and hands
are, the box in the arsenal, the width of its tyres, and its collision hull. The table of specs gets it from convoy.py java, which reads the same file.
What has been done is written into <id>_parts.json, so running this twice changes nothing, and a mesh that a generator has just written anew (it writes
the modelled size) is scaled again by the next run. Run it after h_bikes.py / h_auto.py, then convoy.py java."""
import os, sys, json, re, gzip, struct, subprocess
H = os.path.dirname(os.path.abspath(__file__)); R = os.path.join(H, "../src/main/resources/"); A = R + "assets/monolith_f35b/"
SC = json.load(open(os.path.join(H, "h_scale.json")))
f4 = lambda v: round(float(v), 4)
def obj(path, k):
    if not os.path.exists(path): return
    out = []
    for l in open(path):
        if l[:2] == "v ": x, y, z = (float(q) * k for q in l.split()[1:4]); l = "v %.4f %.4f %.4f\n" % (x, y, z)
        out.append(l)
    open(path, "w").write("".join(out))
done = []
for i, (s, rs) in SC.items():
    pj = A + "meshes/%s_parts.json" % i; P = json.load(open(pj)); was = P.get("scale", 1.0); k = s / was
    C = json.load(open(A + "cabins/%s.json" % i)); rw = C["crew"][0].get("scale", .8) if C.get("crew") else rs
    if abs(k - 1) < 1e-6 and abs(rw - rs) < 1e-6: continue
    if abs(k - 1) > 1e-6:
        obj(A + "meshes/%s.obj" % i, k); obj(A + "meshes/%s_decal.obj" % i, k)
        for p in P["parts"].values(): p["pivot"] = [f4(v * k) for v in p["pivot"]]
        P["scale"] = s; json.dump(P, open(pj, "w"), indent=1)
        for p in C.get("parts", {}).values(): p["pivot"] = [f4(v * k) for v in p["pivot"]]
    for c in C.get("crew", []):
        o = c.get("scale", .8) / .8; e = c["eye"]; seat = [e[0] * k, (e[1] - .64 * o) * k, (e[2] - .02 * o) * k]; n = rs / .8
        c["eye"] = [f4(seat[0]), f4(seat[1] + .64 * n), f4(seat[2] + .02 * n)]; c["scale"] = rs
        for h in ("r", "l"):
            if h in c: c[h]["at"] = [f4(v * k) for v in c[h]["at"]]
    open(A + "cabins/%s.json" % i, "w").write(json.dumps(C, separators=(",", ":")))
    if abs(k - 1) > 1e-6:
        m = A + "menu/arsenal.json"; raw = open(m, encoding="utf-8").read(); J = json.loads(raw)
        if i in J and "box" in J[i]:
            old = json.dumps(J[i]["box"]); J[i]["box"] = [round(v * k, 2) for v in J[i]["box"]]
            pat = re.compile(r'("%s"\s*:\s*\{.*?"box"\s*:\s*)\[[^\]]*\]' % re.escape(i), re.S); new = pat.sub(lambda q: q.group(1) + json.dumps(J[i]["box"]).replace(" ", "" if ", " not in raw else " "), raw, 1)
            json.loads(new); open(m, "w", encoding="utf-8").write(new)
        t = R + "data/monolith_f35b/tyres.txt"; L = open(t).read().split("\n")
        for n_, l in enumerate(L):
            w = l.split()
            if len(w) == 4 and w[0] == i: L[n_] = "%s %s %s %s" % (i, ("%.2f" % (float(w[1]) * k)).rstrip("0").rstrip("."), w[2], w[3])
        open(t, "w").write("\n".join(L))
        done.append(i)
    print(i, "x%.3f" % k, "rider", rs)
if done:                                                             # their hulls, and only theirs: the others stay byte for byte what they are
    sys.argv = ["x"]; sys.path.insert(0, H); import gen_hulls as G
    G.holds(); p = R + "data/monolith_f35b/hulls.bin"; b = gzip.decompress(open(p, "rb").read()); n = struct.unpack(">H", b[:2])[0]; i = 2; recs = {}; order = []
    for _ in range(n):
        s0 = i; l = b[i]; name = b[i + 1:i + 1 + l].decode(); i += 1 + l; parts = b[i]; i += 1
        for _p in range(parts):
            i += 1 + b[i]; i += 24; c, x0, z0, nx, nz = struct.unpack(">3f2H", b[i:i + 16]); i += 16; cnt = b[i:i + nx * nz]; i += nx * nz + sum(cnt) * 4
        recs[name] = b[s0:i]; order.append(name)
    assert i == len(b)
    for k_ in done: recs[k_] = G.hulls(k_)[0]; print("hull", k_, len(recs[k_]))
    open(p, "wb").write(gzip.compress(struct.pack(">H", len(order)) + b"".join(recs[q] for q in order), 9, mtime=0))
