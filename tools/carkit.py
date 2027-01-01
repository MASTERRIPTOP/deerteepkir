# -*- coding: utf-8 -*-
"""The inside of a car: seats with bolsters and seams, a dashboard with a radio, doors with arm rests, a wheel worth holding, a mirror, visors, mats.
What the hull had there (its group "inside") leaves the mesh, the linings stay. The cars themselves are in saloons.py."""
import json, math, os
import numpy as np
from cabinkit import *
from cabinlib import _r, _fine
from PIL import Image, ImageDraw, ImageFilter
from preview_cabin import obj, _cache
CA_ = CA
# ------------------------------------------------------------------ cloth, leather, wood and the pictures, laid into the empty fields of the atlas
def _cells(w, h, k, seed, amp): r = np.random.default_rng(seed); g = (r.random((h // k + 1, w // k + 1)) - .5) * 2 * amp; return np.repeat(np.repeat(g, k, 0), k, 1)[:h, :w]
def _tile(col, seed, k=8, amp=.07, f=None, w=128, h=112, fine=0.):
    g = np.ones((h, w, 3)) * np.array(col, float) * (1 + _cells(w, h, k, seed, amp))[..., None]
    if fine: g *= (1 + _cells(w, h, 4, seed + 7, fine))[..., None]
    Y, X = np.mgrid[0:h, 0:w]
    if f is not None: g = f(g, X, Y)
    return Image.fromarray(np.clip(np.floor(g / 5) * 5 + 2, 0, 255).astype(np.uint8)).convert("RGBA")
def _cord(g, X, Y): return g * (1 - .16 * ((X % 16) < 4) + .05 * ((X % 16) > 11))[..., None]
def _dots(g, X, Y): return g * (1 - .45 * (((X % 8) < 2) & ((Y % 8) < 2)) + .0 * X)[..., None]
def _wood(g, X, Y):
    a = np.sin((Y // 4) * 1.9 + np.sin((X // 8) * .35) * 1.3) * .16 + np.sin((Y // 4) * .55 + 2 + np.sin((X // 8) * .22)) * .12; return g * (1 + a)[..., None]
def _twill(g, X, Y): a = ((X // 4 + Y // 4) % 4) < 2; b = ((X // 16 + Y // 16) % 2) == 0; return g * np.where(a ^ b, 1.28, .78)[..., None]
def _shine(g, X, Y): return g * (.84 + .22 * np.sin(Y / 112. * math.pi * 3) + .05 * ((Y // 4) % 2))[..., None]
def _plaid(g, X, Y):
    a = (X // 4) % 16; b = (Y // 4) % 14; r = np.where((a < 6)[..., None], np.array((150, 34, 30.)), np.array((40, 38, 40.))); s = np.where((b < 6)[..., None], np.array((150, 34, 30.)), np.array((40, 38, 40.))); q = (r + s) / 2; q = np.where((a == 8)[..., None] | (b == 9)[..., None], np.array((214, 196, 150.)), q); return q * (g / 128.)
def _bus(g, X, Y):
    r = np.random.default_rng(91); k = r.random((28, 32)); K = np.repeat(np.repeat(k, 4, 0), 4, 1); g = np.where((K > .93)[..., None], np.array((214, 120, 40.)), g); g = np.where(((K > .86) & (K <= .93))[..., None], np.array((70, 150, 170.)), g); return np.where((K < .05)[..., None], np.array((196, 190, 170.)), g)
def _blue(g, X, Y): return g * (1 + .10 * (((X // 4 + Y // 4) % 3) == 0))[..., None]
def _beads(g, X, Y): d = np.hypot((X % 16) - 7.5, (Y % 16) - 7.5); return g * np.where(d < 6.5, 1.08 - .035 * d, .28)[..., None]
def _rib(g, X, Y): return g * (1 - .35 * ((X % 16) < 5))[..., None]
NEW = dict(velb=((172, 150, 116), 1, 4, .07, _cord), velg=((112, 114, 120), 2, 4, .07, _cord), leab=((42, 41, 43), 3, 8, .06, _dots), lear=((138, 30, 28), 4, 8, .06, None), leat=((150, 92, 52), 5, 8, .07, None), wood=((112, 64, 36), 6, 8, .04, _wood), carbon=((46, 48, 53), 7, 4, .03, _twill),
           chrome=((212, 216, 220), 8, 8, .02, _shine), plaid=((128, 128, 128), 9, 4, .06, _plaid), carpd=((46, 45, 48), 10, 4, .18, None), carpb=((84, 68, 52), 11, 4, .16, None), feltl=((184, 176, 160), 12, 4, .035, None), clothb=((38, 44, 66), 13, 4, .08, _bus), clotw=((62, 78, 106), 14, 4, .07, _blue), vinb=((98, 72, 50), 15, 8, .05, None))
NEW2 = dict(beads=((150, 104, 60), 16, 4, .05, _beads), leam=((40, 39, 41), 17, 8, .05, None), leac=((206, 194, 168), 18, 8, .05, None), ribb=((30, 31, 33), 19, 4, .05, _rib), gummy=((52, 54, 58), 20, 4, .06, None), leag=((96, 98, 102), 21, 8, .06, None), velr=((120, 36, 34), 22, 4, .07, _cord), clotg=((84, 88, 80), 23, 4, .08, _blue), vins=((166, 146, 110), 24, 8, .05, None))
S3 = 3
def _pan(w, h, bg, rad=3): im = Image.new("RGBA", (w * S3, h * S3), (0, 0, 0, 255)); d = ImageDraw.Draw(im); d.rectangle((0, 0, w * S3, h * S3), fill=bg); d.rectangle((0, 0, w * S3 - 1, h * S3 - 1), outline=tuple(int(c * .5) for c in bg), width=S3); return im, d
def _t(d, x, y, t, s, col, an="mm"): d.text((x * S3, y * S3), t, fill=col, font=CA_.font(int(s * S3)), anchor=an)
def _rr(d, x0, y0, x1, y1, col, out=None, rad=2): d.rounded_rectangle((x0 * S3, y0 * S3, x1 * S3, y1 * S3), rad * S3, fill=col, outline=out, width=S3)
def _cc(d, x, y, r, col, out=None): d.ellipse(((x - r) * S3, (y - r) * S3, (x + r) * S3, (y + r) * S3), fill=col, outline=out, width=S3)
def _hex(d, x, y, r, col, w=2):
    P = [(x + math.sin(k * math.pi / 3) * r, y - math.cos(k * math.pi / 3) * r) for k in range(7)]; d.line([(a * S3, b * S3) for a, b in P], fill=col, width=w * S3, joint="curve"); d.line([(a * S3, b * S3) for a, b in ((x - r * .45, y + r * .45), (x - r * .45, y - r * .40), (x, y + r * .08), (x + r * .45, y - r * .40), (x + r * .45, y + r * .45))], fill=col, width=w * S3, joint="curve")
def pictures():
    o = {}; done = lambda n, im, w, h: o.__setitem__(n, im.resize((w, h), Image.LANCZOS)); K = (26, 27, 30); W_ = (222, 224, 216)
    im, d = _pan(180, 50, (22, 23, 25)); _rr(d, 46, 6, 134, 27, (8, 20, 26), (70, 74, 78)); _t(d, 90, 16.5, "FM 102.5", 15, (120, 220, 255)); [(_cc(d, x, 25, 13, (44, 46, 50), (120, 122, 124)), _cc(d, x, 25, 9, (16, 17, 18)), d.line((x * S3, 25 * S3, (x + 5) * S3, 18 * S3), fill=W_, width=2 * S3)) for x in (23, 157)]
    for i in range(6): _rr(d, 47 + i * 14.6, 32, 59 + i * 14.6, 43, (52, 54, 58), (10, 10, 10), 1); _t(d, 53 + i * 14.6, 37.5, str(i + 1), 8, W_)
    done("cradio", im, 180, 50)
    im, d = _pan(180, 50, (30, 31, 34))
    for i, (x, t) in enumerate(((32, "°C"), (90, ""), (148, "%"))):
        for k in range(9): a = math.radians(-225 + 270 * k / 8); c = (70, 130, 240) if i == 0 and k < 4 else (230, 70, 50) if i == 0 and k > 4 else W_; d.line(((x + math.cos(a) * 17) * S3, (26 + math.sin(a) * 17) * S3, (x + math.cos(a) * 21) * S3, (26 + math.sin(a) * 21) * S3), fill=c, width=2 * S3)
        _cc(d, x, 26, 14, (54, 56, 60), (120, 122, 124)); _cc(d, x, 26, 9, (20, 21, 23)); a = (-2.2, -.6, 1.0)[i]; d.line((x * S3, 26 * S3, (x + math.cos(a) * 12) * S3, (26 + math.sin(a) * 12) * S3), fill=W_, width=2 * S3)
    for x in (61, 119): _rr(d, x - 7, 6, x + 7, 18, (52, 54, 58), (12, 12, 12), 1); _rr(d, x - 7, 32, x + 7, 44, (52, 54, 58), (12, 12, 12), 1); d.line(((x - 4) * S3, 12 * S3, (x + 4) * S3, 12 * S3), fill=(255, 170, 50), width=2 * S3); _cc(d, x, 38, 2.5, (110, 220, 120))
    done("climat", im, 180, 50)
    im, d = _pan(180, 50, (36, 38, 40)); _t(d, 36, 9, "СГУ-200", 9, W_)
    for i, (t, c) in enumerate((("МАЯК", (40, 90, 220)), ("ВОЙ", (200, 40, 32)), ("РЯВК", (210, 130, 30)), ("ФАРА", (60, 140, 70)))): _rr(d, 8 + i * 28, 17, 33 + i * 28, 33, c, (12, 12, 12), 2); _t(d, 20.5 + i * 28, 25, t, 7.5, (255, 255, 255)); _cc(d, 20.5 + i * 28, 40, 2.6, (255, 60, 40) if i < 2 else (60, 70, 62))
    _rr(d, 124, 8, 172, 42, (16, 17, 18), (90, 92, 94)); [d.line((128 * S3, (13 + i * 5) * S3, 168 * S3, (13 + i * 5) * S3), fill=(60, 62, 64), width=2 * S3) for i in range(6)]; done("sirenp", im, 180, 50)
    im, d = _pan(170, 54, (16, 18, 20)); d.rectangle((0, 0, 170 * S3, 26 * S3), fill=(122, 158, 200)); d.rectangle((0, 24 * S3, 170 * S3, 54 * S3), fill=(86, 112, 66)); [d.rectangle((0, y * S3, 170 * S3, (y + 2) * S3), fill=c) for y, c in ((22, (150, 176, 204)), (26, (104, 128, 80)))]; d.polygon([(72 * S3, 24 * S3), (98 * S3, 24 * S3), (128 * S3, 54 * S3), (42 * S3, 54 * S3)], fill=(92, 92, 94)); [d.rectangle((84 * S3, (28 + i * 7) * S3, 86 * S3, (31 + i * 7) * S3), fill=(220, 220, 210)) for i in range(4)]
    for x in (34, 136): _rr(d, x - 15, 30, x + 15, 60, (30, 31, 34), None, 5); _rr(d, x - 9, 20, x + 9, 31, (30, 31, 34), None, 4)
    d.polygon([(0, 0), (22 * S3, 0), (6 * S3, 54 * S3), (0, 54 * S3)], fill=(34, 35, 38)); d.polygon([(170 * S3, 0), (148 * S3, 0), (164 * S3, 54 * S3), (170 * S3, 54 * S3)], fill=(34, 35, 38)); d.rectangle((0, 0, 170 * S3, 5 * S3), fill=(40, 41, 44)); im.alpha_composite(Image.new("RGBA", im.size, (200, 220, 240, 26))); done("mirr", im, 170, 54)
    im, d = _pan(130, 54, (28, 29, 31)); _rr(d, 8, 8, 122, 30, (26, 4, 4), (80, 82, 84)); _t(d, 66, 19, "0247.50", 19, (255, 56, 36)); _t(d, 20, 40, "ТАКСИ", 8, (250, 206, 40), "lm"); [(_rr(d, 62 + i * 15, 35, 74 + i * 15, 47, c, (10, 10, 10), 1)) for i, c in enumerate(((60, 150, 70), (210, 170, 40), (190, 50, 40), (70, 72, 76)))]; done("taxim", im, 130, 54)
    im, d = _pan(96, 54, (232, 228, 214)); _rr(d, 6, 8, 32, 46, (150, 170, 190), (90, 92, 94), 1); _cc(d, 19, 22, 7, (206, 160, 126)); d.rectangle((10 * S3, 31 * S3, 28 * S3, 45 * S3), fill=(50, 60, 84)); d.rectangle((12 * S3, 14 * S3, 26 * S3, 19 * S3), fill=(60, 44, 34)); _t(d, 64, 13, "ВОДИТЕЛЬ", 9, (30, 32, 36)); [d.line((40 * S3, (23 + i * 7) * S3, (88 - i * 9) * S3, (23 + i * 7) * S3), fill=(110, 112, 116), width=2 * S3) for i in range(4)]; done("licen", im, 96, 54)
    im, d = _pan(92, 92, (30, 31, 33)); _cc(d, 46, 46, 42, (20, 21, 22), (84, 86, 88))
    for a in range(-5, 6):
        for b in range(-5, 6):
            if math.hypot(a, b) < 5.4: _cc(d, 46 + a * 7, 46 + b * 7, 2.1, (6, 6, 7))
    _cc(d, 46, 46, 9, (70, 72, 74), (110, 112, 114)); done("speak", im, 92, 92)
    im, d = _pan(64, 64, (30, 31, 33)); _cc(d, 32, 32, 30, (36, 37, 40), (150, 152, 154)); _hex(d, 32, 32, 19, (232, 178, 44), 3); done("emblm", im, 64, 64)
    im, d = _pan(64, 64, (24, 25, 27)); _cc(d, 32, 32, 30, (18, 19, 20), (160, 162, 164)); [d.line((x0 * S3, y0 * S3, x1 * S3, y1 * S3), fill=W_, width=2 * S3) for x0, y0, x1, y1 in ((20, 20, 20, 44), (32, 20, 32, 44), (44, 20, 44, 44), (20, 32, 44, 32))]; [_t(d, x, y, t, 10, W_) for x, y, t in ((20, 13, "1"), (32, 13, "3"), (44, 13, "5"), (20, 51, "2"), (32, 51, "4"), (45, 51, "R"))]; done("gearp", im, 64, 64)
    im, d = _pan(84, 64, (240, 238, 230)); d.rectangle((5 * S3, 5 * S3, 79 * S3, 52 * S3), fill=(246, 168, 92)); d.rectangle((5 * S3, 5 * S3, 79 * S3, 22 * S3), fill=(240, 120, 84)); _cc(d, 52, 30, 9, (255, 232, 160)); d.rectangle((5 * S3, 38 * S3, 79 * S3, 52 * S3), fill=(70, 74, 110)); [(_cc(d, x, 30, 3.4, (40, 30, 34)), d.rectangle(((x - 4) * S3, 33 * S3, (x + 4) * S3, 47 * S3), fill=(40, 30, 34))) for x in (24, 35)]; done("photo", im, 84, 64)
    im, d = _pan(110, 44, (34, 35, 38)); [(_rr(d, x, 8, x + 20, 36, (54, 56, 60), (12, 12, 12), 3), d.line(((x + 5) * S3, 22 * S3, (x + 15) * S3, 22 * S3), fill=(14, 14, 15), width=3 * S3), d.polygon([((x + 10) * S3, 12 * S3), ((x + 6) * S3, 17 * S3), ((x + 14) * S3, 17 * S3)], fill=W_)) for x in (6, 31, 56, 82)]; done("wsw", im, 110, 44)
    im, d = _pan(70, 92, (236, 232, 218)); _t(d, 35, 12, "ТАРИФ", 12, (190, 30, 26)); [(_t(d, 8, 28 + i * 13, a, 9, (30, 32, 36), "lm"), _t(d, 62, 28 + i * 13, b, 9, (30, 32, 36), "rm")) for i, (a, b) in enumerate((("посадка", "100"), ("км", "25"), ("ночь", "35"), ("багаж", "50"), ("собака", "0")))]; done("tarif", im, 70, 92)
    im, d = _pan(150, 50, (28, 29, 31)); _rr(d, 8, 7, 70, 27, (10, 34, 16), (80, 82, 84)); _t(d, 39, 17, "CH 15", 13, (110, 255, 140)); [(_cc(d, x, 17, 8, (46, 48, 52), (120, 122, 124)), d.line((x * S3, 17 * S3, (x + 3) * S3, 11 * S3), fill=W_, width=2 * S3)) for x in (86, 108, 130)]; [_rr(d, 8 + i * 17, 33, 21 + i * 17, 43, (56, 58, 62), (12, 12, 12), 1) for i in range(8)]; done("cbset", im, 150, 50)
    im, d = _pan(120, 90, (14, 18, 26)); _rr(d, 5, 5, 115, 20, (30, 52, 96), None, 1); _t(d, 60, 12.5, "ДЕЖУРНАЯ ЧАСТЬ", 9, (220, 230, 245)); [(d.rectangle((8 * S3, (27 + i * 11) * S3, 13 * S3, (32 + i * 11) * S3), fill=c), d.line((18 * S3, (29.5 + i * 11) * S3, (104 - (i * 17) % 40) * S3, (29.5 + i * 11) * S3), fill=(150, 170, 200), width=3 * S3)) for i, c in enumerate(((230, 60, 50), (90, 200, 110), (90, 200, 110), (230, 180, 60), (90, 200, 110)))]; done("laptop", im, 120, 90)
    return o
def paints():
    """Once: everything that is there stays where it is."""
    f = A + "/cabins/atlas.json"; j = json.load(open(f)); png = A + "/textures/entity/cabin.png"; P_ = pictures(); im = None
    spots = {}; x = 4
    for n in NEW: spots[n] = (x, 1994, 128, 112); x += 134
    for i, n in enumerate(NEW2): spots[n] = (524 + i * 134 if i < 9 else 0, 414, 128, 96)
    x = 784
    for n in ("cradio", "climat", "sirenp", "mirr", "taxim", "licen"): spots[n] = (x, 976, P_[n].width, P_[n].height); x += P_[n].width + 5
    x = 1332
    for n in ("speak", "emblm", "gearp", "photo", "wsw", "tarif", "cbset"): spots[n] = (x, 1892, P_[n].width, P_[n].height); x += P_[n].width + 5
    spots["laptop"] = (1960, 1436, 116, 90)
    if all(j["uv"].get(k) == list(v) for k, v in spots.items()) and os.environ.get("REPAINT") is None: UV.update({k: v for k, v in j["uv"].items() if k not in UV or k in spots}); return
    im = Image.open(png).convert("RGBA")
    for n, (x, y, w, h) in spots.items():
        if n in NEW or n in NEW2: q = _tile(*(NEW.get(n) or NEW2[n])[:4], (NEW.get(n) or NEW2[n])[4], w, h)
        else: q = P_[n].resize((w, h), Image.LANCZOS) if P_[n].size != (w, h) else P_[n]
        a = np.array(im.crop((x, y, x + w, y + h)).convert("RGB")).astype(int); old = j["uv"].get(n) == [x, y, w, h]; assert old or (np.abs(a - 20).max() == 0), ("not empty", n, x, y)
        big = Image.new("RGBA", (w + 4, h + 4)); big.paste(q, (2, 2)); b = np.array(big); b[:2] = b[2:3]; b[-2:] = b[-3:-2]; b[:, :2] = b[:, 2:3]; b[:, -2:] = b[:, -3:-2]; im.paste(Image.fromarray(b), (x - 2, y - 2)); j["uv"][n] = [x, y, w, h]
    im.save(png, optimize=True); json.dump(j, open(f, "w"), ensure_ascii=False, separators=(",", ":")); UV.update({k: v for k, v in j["uv"].items() if k not in UV or k in spots}); print("atlas: %d new fields" % len(spots))
# ------------------------------------------------------------------ rays against a hull
def tri(q): return np.concatenate([q[:, [0, 1, 2]], q[:, [0, 2, 3]]])
def cast(T, o, d, lo=1e-4):
    """Distance to the first triangle from o along d, or None."""
    o = np.asarray(o, float); d = nz(d); e1, e2 = T[:, 1] - T[:, 0], T[:, 2] - T[:, 0]; h = np.cross(d, e2); a = (e1 * h).sum(1); ok = np.abs(a) > 1e-10; f = np.where(ok, 1 / np.where(ok, a, 1), 0); s = o - T[:, 0]; u = f * (s * h).sum(1); q = np.cross(s, e1); v = f * (q @ d); t = f * (e2 * q).sum(1); k = ok & (u > -1e-6) & (v > -1e-6) & (u + v < 1 + 1e-6) & (t > lo); return float(t[k].min()) if k.any() else None
# ------------------------------------------------------------------ taking the old furniture out of a hull
def pieces(Q):
    """Quads that hang together by their corners. Q: (n,4,3) -> lists of their numbers."""
    ids = np.unique(np.round(Q.reshape(-1, 3), 3), axis=0, return_inverse=True)[1].reshape(-1, 4); par = list(range(int(ids.max()) + 1))
    def up(a):
        while par[a] != a: par[a] = par[par[a]]; a = par[a]
        return a
    for q in ids:
        a = up(q[0])
        for b in q[1:]:
            b = up(b)
            if a != b: par[b] = a
    G = {}
    for i, q in enumerate(ids): G.setdefault(up(q[0]), []).append(i)
    return list(G.values())
def strip(key, rooms, doors=(), keep=None, parts=("inside",), say=False, slivers=(), crumbs=(), walls=()):
    """rooms: boxes (x0,y0,z0,x1,y1,z1); a whole piece of the groups in parts that lies in one of them leaves the mesh, unless keep(lo,hi) holds it. doors: (part, belt): what stands out of a door's skin
    towards the room leaves it. The old wheel goes too. Every other line of the mesh stays."""
    f = A + "/meshes/" + key + ".obj"; L = open(f).read().rstrip("\n").split("\n"); P = np.array([l[2:].split() for l in L if l[:2] == "v "], float); g = None; drop = set(); D = dict((n, b) for n, b in doors); R = obj(key); skin = {n: tri(R[n][..., :3].astype(float)) for n in D}; W_ = {}
    for i, l in enumerate(L):
        if l[:2] == "g ":
            g = l[2:].strip()
            if g in ("swheel", "swheel~"): drop.add(i)
        elif g in ("swheel", "swheel~") and l[:2] in ("f ", "s "): drop.add(i)
        elif l[:2] == "f " and (g in parts or g in D or g == "in_rooms" and (slivers or crumbs or walls)):
            C = l[2:].split(); q = P[[int(c.split("/")[0]) - 1 for c in (C if len(C) == 4 else (C + C[-1:])[:4])]]
            if g in parts or g == "in_rooms": W_.setdefault(g, []).append((i, q)); continue
            m = q.mean(0); b = D[g](m[2]) if callable(D[g]) else D[g]
            if q[:, 1].max() > b: continue
            sg = 1 if m[0] > 0 else -1; t = cast(skin[g], (sg * 4., m[1], m[2]), (-sg, 0, 0))
            if t is not None and (4. - t) - abs(m[0]) > .030: drop.add(i)
    for g, W in W_.items():
        if g == "in_rooms" and walls: drop |= {i for i, q in W if any(all(q[:, k].min() >= r[k] and q[:, k].max() <= r[3 + k] for k in range(3)) for r in walls)}; W = [w for w in W if w[0] not in drop]           # a partition goes sheet by sheet
        if not W: continue
        Q = np.array([q for _, q in W]); stay = []; rooms_ = rooms if g in parts else slivers            # slivers: where what a later hand laid on the old beams goes too
        for G in pieces(Q):
            lo, hi = Q[G].reshape(-1, 3).min(0), Q[G].reshape(-1, 3).max(0)
            if any(lo[k] >= r[k] and hi[k] <= r[3 + k] for r in rooms_ for k in range(1)) and any(all(lo[k] >= r[k] and hi[k] <= r[3 + k] for k in range(3)) for r in rooms_) and not (keep is not None and keep(lo, hi)) or g == "in_rooms" and len(G) < 5 and any(all(lo[k] >= r[k] and hi[k] <= r[3 + k] for k in range(3)) for r in crumbs): drop |= {W[i][0] for i in G}
            else: stay.append((len(G), lo, hi))
        if say and g in parts: print("    stays in", g); [print("     ", n, np.round(lo, 2), np.round(hi, 2)) for n, lo, hi in sorted(stay, key=lambda q: -q[0])[:40]]
    if not drop: return 0
    K = [l for i, l in enumerate(L) if i not in drop]; use = [set(), set(), set()]
    for l in K:
        if l[:2] == "f ":
            for q in l[2:].split():
                for w, a in enumerate(q.split("/")): use[w].add(int(a))
    num = [{a: i + 1 for i, a in enumerate(sorted(u))} for u in use]; at = [0, 0, 0]; out = []
    for l in K:
        w = ("v ", "vt", "vn").index(l[:2]) if l[:2] in ("v ", "vt", "vn") else -1
        if w >= 0:
            at[w] += 1
            if at[w] in num[w]: out.append(l)
        elif l[:2] == "f ": out.append("f " + " ".join("/".join(str(num[w][int(a)]) for w, a in enumerate(q.split("/"))) for q in l[2:].split()))
        else: out.append(l)
    open(f, "w").write("\n".join(out) + "\n"); m = A + "/meshes/" + key + "_parts.json"; j = json.load(open(m)); j.get("parts", j).pop("swheel", None); json.dump(j, open(m, "w"), separators=(",", ":")); _cache.clear(); return len(drop)
def sink(key, W, fl, z0, z1, part="body", up=.42):
    """Beams of the frame and pipes that came up through the floor of the room go down under it: whole pieces longer than half a metre that lie along the car."""
    f = A + "/meshes/" + key + ".obj"; L = open(f).read().rstrip("\n").split("\n"); P = np.array([l[2:].split() for l in L if l[:2] == "v "], float); g = None; I = []; Q = []; add = []; idx = {}
    for i, l in enumerate(L):
        if l[:2] == "g ": g = l[2:].strip()
        elif l[:2] == "f " and g == part: C = l[2:].split(); I.append(i); Q.append(P[[int(c.split("/")[0]) - 1 for c in (C + C[-1:])[:4]]])
    Q = np.array(Q); n = 0
    for G in pieces(Q):
        q = Q[G].reshape(-1, 3); lo, hi = q.min(0), q.max(0)
        if max(abs(lo[0]), abs(hi[0])) > W - .05 or hi[2] - lo[2] < .55 or hi[2] < z0 + .2 or lo[2] > z1 - .2 or not fl - .005 < hi[1] < fl + up or lo[1] < fl - .30 or (hi[0] - lo[0]) * (hi[1] - lo[1]) > .09: continue
        dy = hi[1] - fl + .035; n += 1
        for k in G:
            C = [c.split("/") for c in L[I[k]][2:].split()]
            for c in C:
                a = int(c[0])
                if (a, n) not in idx: w = P[a - 1]; add.append("v %.4f %.4f %.4f" % (w[0], w[1] - dy, w[2])); idx[a, n] = len(P) + len(add)
                c[0] = str(idx[a, n])
            L[I[k]] = "f " + " ".join("/".join(c) for c in C)
    if not n: return 0
    last = max(i for i, l in enumerate(L) if l[:2] == "v "); L[last + 1:last + 1] = add; open(f, "w").write("\n".join(L) + "\n"); _cache.clear(); return n
# ------------------------------------------------------------------ seats
def pad(c, p, f, w, l, A_, B_, bol=.040, a0=.62, th=.055, rows=5, crown=.010, seam="black", pipe=None, side=True, round_=.10):
    """A cushion on frame f: r across, u along it, n out of the cloth. w: half the width, l: length from f.o. A_: the middle, B_: the bolsters."""
    a = np.concatenate([np.linspace(-1, -a0, 6)[:-1], np.linspace(-a0, a0, 7), np.linspace(a0, 1, 6)[1:]]); b = np.array([0, .035, .10, .25, .42, .60, .78, .90, .965, 1.])
    def H(x, t):
        s = max(0, (abs(x) - a0) / (1 - a0)); up = bol * math.sin(min(1, s * 1.55) * math.pi / 2); e = max(0, (s - .62) / .38); up -= (bol + th * .55) * e * e; lo = min(t, 1 - t) / round_; q = math.sqrt(max(0, 1 - max(0, 1 - lo) ** 2)); return (th + up + crown * (1 - min(1, abs(x) / a0) ** 2)) * (.25 + .75 * q)
    G = [[f.at(x * w, t * l, H(x, t)) for x in a] for t in b]; k0, k1 = 5, 11
    c.grid(p, [r[k0:k1 + 1] for r in G], A_, out=f.n); c.grid(p, [r[:k0 + 1] for r in G], B_, out=f.n); c.grid(p, [r[k1:] for r in G], B_, out=f.n)
    for sg, i in ((-1, 0), (1, len(a) - 1)) if side else ():
        for j in range(len(b) - 1): c.quad(p, G[j][i], G[j + 1][i], f.at(sg * w * .97, b[j + 1] * l, -.02), f.at(sg * w * .97, b[j] * l, -.02), B_, out=f.r * sg)
    for t, s in ((0, -1), (1, 1)): c.quad(p, f.at(-w * .97, t * l, H(0, t)), f.at(w * .97, t * l, H(0, t)), f.at(w * .95, t * l, -.02), f.at(-w * .95, t * l, -.02), B_, out=f.u * s)
    fine = _fine(p)
    for sg in (-1, 1):                                                          # the seam between the two cloths
        P_ = [f.at(sg * a0 * w, t * l, H(a0, t) + .0012) for t in (.06, .25, .5, .75, .94)]
        for q, r in zip(P_[:-1], P_[1:]): c.quad(fine, q - f.r * .0028, q + f.r * .0028, r + f.r * .0028, r - f.r * .0028, pipe or seam, out=f.n, cell=.5)
    for k in range(1, rows):
        t = .06 + .88 * k / rows; P_ = [f.at(x * w, t * l, H(x, t) + .0012) for x in np.linspace(-a0, a0, 5)]
        for q, r in zip(P_[:-1], P_[1:]): c.quad(fine, q - f.u * .0022, r - f.u * .0022, r + f.u * .0022, q + f.u * .0022, seam, out=f.n, cell=.5)
    return H
def bucket(c, x, y, z, pal, fl, w=.245, h=.60, lean=14, out=None, belt=None, net=True, head=True, air=False, arm=False, posts="chrome"):
    """One seat; (x,y,z) is where the hips are. out: which side the door is."""
    p = "body"; A_, B_ = pal["seat"]; out = out if out is not None else (-1 if x < 0 else 1); y0 = y - .10; L = math.radians(lean); pipe = pal.get("pipe")
    f = F((x, y0 - .045, z + .235), (1, 0, 0), (0, .07, -1)); pad(c, p, f, w, .545, A_, B_, .036, pipe=pipe)
    c.box(p, (x, y0 - .070, z - .035), (w * .93, .030, .235), "dark", bev=.010); hb = (y0 - .10 - fl) / 2
    if air:                                                                     # bellows on a plate
        c.box(p, (x, fl + .014, z - .01), (w * .80, .014, .23), "dark", bev=.005); n_ = 4; y_, h_ = fl + .028, (y0 - .100 - fl - .028) / n_; c.lathe(p, (x, y_, z), (0, 1, 0), [(0, .105)] + [q for k in range(n_) for q in ((h_ * (k + .5), .148), (h_ * (k + 1), .110))], "gripr", 16); c.box(p, (x, y0 - .108, z - .01), (w * .88, .012, .24), "metal", bev=.004)
        c.cyl(p, (x + out * w * .95, y0 - .075, z - .16), (x + out * (w + .055), y0 - .075, z - .16), .012, "gripr", 9)
    elif hb > .02:
        for sg in (-1, 1): c.box(p, (x + sg * w * .72, fl + .012, z - .02), (.018, .012, .27), "metal", bev=.003); [c.box(p, (x + sg * w * .72, fl + .012 + hb, z + q), (.014, hb, .030), "dark", bev=.004) for q in (-.17, .15)]
        c.box(p, (x, fl + hb * .8, z - .255), (w * .66, .008, .010), "metal", bev=.002)
    g = F((x, y0 + .015, z + .245), (-1, 0, 0), (0, math.cos(L), math.sin(L))); pad(c, p, g, w * .985, h, A_, B_, .046, pipe=pipe, rows=6, crown=.006)
    c.box(p, g.at(0, h * .49, -.032), (w * .93, h * .475, .026), pal.get("shell", "dark"), g.R, .014)
    if net: c.pillow(p, g.at(0, h * .30, -.064), (w * .68, h * .20, .014), B_, g.R, (.35, .5), 12, 7); c.box(p, g.at(0, h * .505, -.066), (w * .69, .010, .010), pal.get("band", "strap"), g.R, .003)
    if head:
        c.pillow(p, g.at(0, h + .112, .012), (w * .50, .074, .044), A_ if pal.get("headmat", True) else B_, g.R, (.42, .55), 16, 9); [c.cyl(p, g.at(q, h - .035, -.006), g.at(q, h + .075, .002), .0066, posts, 8) for q in (-.055, .055)]; [c.cyl(p, g.at(q, h - .004, -.005), g.at(q, h + .010, -.004), .012, "dark", 8) for q in (-.055, .055)]
    c.lathe(p, (x + out * (w + .002), y0 + .035, z + .235), (out, 0, 0), [(0, .034), (.014, .034), (.020, .027), (.021, 1e-4)], "dark", 14)
    for sg in (-1, 1) if arm == 2 else (-out,) if arm else (): q = V(x + sg * (w + .030), y0 + .205, z + .07); c.pillow(p, q, (.030, .024, .150), B_, rot((1, 0, 0), 3), (.6, .5), 12, 7); c.box(p, q + V(-sg * .004, -.022, .135), (.012, .020, .030), "dark", bev=.004)
    # the lock by the tunnel; the belt itself hangs at the pillar
    q = V(x - out * (w + .022), y0 + .025, z + .165); c.box(p, q, (.010, .050, .017), "dark", rot((1, 0, 0), 16), .004); c.box(_fine(p), q + V(0, .049, .012), (.0085, .004, .011), "red", rot((1, 0, 0), 16), .001)
    if belt:
        X, yt, zt = belt; P_ = [(X, yt, zt), (X - out * .004, (yt + y0) / 2, zt + .012), (X - out * .008, y0 - .06, zt + .020)]; c.strap(p, P_, .042, "strap" if pal.get("belt") is None else pal["belt"], (0, 0, 1), (-out, 0, 0), .0025); c.box(p, (X, yt + .01, zt), (.010, .032, .030), "dark", bev=.006); c.box(p, (X - out * .010, (yt * .55 + y0 * .45), zt + .008), (.005, .022, .026), "metal", bev=.003); c.cyl(p, (X - out * .004, y0 - .075, zt + .02), (X - out * .020, y0 - .075, zt + .02), .018, "dark", 10)
def sofa(c, x0, x1, y, z, pal, fl, h=.56, lean=16, heads=(), arm=True, n=2, locks=True, base=True, back=.25, deep=.56):
    """From wall to wall, a place for each of n, a lower piece with an arm rest between."""
    p = "body"; A_, B_ = pal["seat"]; m = (x0 + x1) / 2; W = (x1 - x0) / 2; y0 = y - .10; L = math.radians(lean); pipe = pal.get("pipe"); mw = .105 if arm and n == 2 else 0.; hw = (W - mw) / n
    f = F((m, y0 - .045, z + back), (1, 0, 0), (0, .06, -1)); g = F((m, y0 + .015, z + back), (-1, 0, 0), (0, math.cos(L), math.sin(L)))
    cs = [m + sg * (mw + hw) for sg in (-1, 1)] if n == 2 else [x0 + hw * (2 * i + 1) for i in range(n)]
    for q in cs: pad(c, p, F(f.o + V(q - m, 0, 0), f.r, f.u), hw * .995, deep, A_, B_, .014, .74, pipe=pipe); pad(c, p, F(g.o + V(q - m, 0, 0), g.r, g.u), hw * .995, h, A_, B_, .016, .74, pipe=pipe, rows=6)
    if mw: pad(c, p, F(f.o, f.r, f.u), mw * .99, deep - .01, B_, B_, .0, .7, .050, rows=3, crown=.014); pad(c, p, F(g.o, g.r, g.u), mw * .99, h * .98, B_, B_, .0, .7, .050, rows=2, crown=.014); c.box(p, g.at(0, h * .78, .062), (mw * .55, .006, .006), pal.get("trim", "dark"), g.R, .002)
    c.box(p, (m, y0 - .005, z + back - .010), (W * .98, .030, .035), B_, bev=.006)
    if base: c.box(p, (m, (y0 - .05 + fl) / 2, z - .02), (W * .985, max(.01, (y0 - .05 - fl) / 2), .255), pal.get("carpet", "carpd"), bev=.010)
    c.box(p, g.at(0, h * .48, -.040), (W * .98, h * .48, .030), pal.get("carpet", "carpd"), g.R, .010)
    for q in heads: c.pillow(p, g.at(-(q - m), h + .075, .028 if lean < 9 else .010), (.118, .056, .036), A_, g.R, (.42, .55), 16, 8); [c.cyl(p, g.at(-(q - m) + e, h - .03, -.004), g.at(-(q - m) + e, h + .05, .002), .006, "chrome", 7) for e in (-.05, .05)]
    for q in ([m - mw - .02, m + mw + .02] if locks else ()): o = V(q, y0 + .020, z + .17); c.box(p, o, (.010, .040, .016), "dark", rot((1, 0, 0), 20), .004); c.box(_fine(p), o + V(0, .038, .013), (.0085, .004, .010), "red", rot((1, 0, 0), 20), .001)
def race(c, x, y, z, pal, fl, w=.240, h=.56, lean=16, harness="red"):
    """A shell with high sides, the head piece of one cast with the back, belts over both shoulders."""
    p = "body"; A_, B_ = pal["seat"]; y0 = y - .10; L = math.radians(lean); pipe = pal.get("pipe"); f = F((x, y0 - .045, z + .235), (1, 0, 0), (0, .12, -1)); pad(c, p, f, w, .54, A_, B_, .070, .60, .046, pipe=pipe, rows=4)
    g = F((x, y0 + .010, z + .245), (-1, 0, 0), (0, math.cos(L), math.sin(L))); pad(c, p, g, w * .99, h, A_, B_, .078, .60, .046, pipe=pipe, rows=6, crown=.004); g2 = F(g.at(0, h - .010, .004), g.r, g.u); pad(c, p, g2, w * .62, .205, A_, B_, .030, .66, .050, pipe=pipe, rows=2, crown=.010, round_=.30)
    shell = pal.get("shell2", "carbon"); c.box(p, g.at(0, h * .50, -.030), (w * .97, h * .50, .022), shell, g.R, .014); c.box(p, g2.at(0, .095, -.018), (w * .60, .100, .018), shell, g.R, .012); [c.box(p, g.at(s * w * .34, h * .88, .0620), (.030, .014, .006), "black", g.R, .004) for s in (-1, 1)]; hb = (y0 - .10 - fl) / 2
    for s in (-1, 1): c.box(p, (x + s * w * .70, fl + .012, z - .02), (.018, .012, .27), "metal", bev=.003); hb > .01 and c.box(p, (x + s * w * .84, fl + .012 + hb, z + .0), (.008, hb + .02, .20), shell, bev=.003)
    b = V(x, y0 + .060, z + .060)
    if harness:
        for s in (-1, 1): c.strap(p, [g.at(s * w * .34, h * .88, .066), g.at(s * w * .36, h * .62, .078), g.at(s * w * .30, h * .30, .088), b + V(-s * .022, .050, .030)], .046, harness, (1, 0, 0), g.n, .003); c.strap(p, [V(x + s * w * .80, y0 + .050, z + .205), V(x + s * w * .46, y0 + .062, z + .120), b + V(s * .030, .012, .010)], .044, harness, (0, .2, 1), (0, 1, 0), .003); c.box(p, g.at(s * w * .36, h * .58, .0845), (.027, .012, .003), "metal", g.R, .002)
        c.cyl(p, b + V(0, .010, 0), b + V(0, .032, -.004), .030, "metal", 16, bev=.004); c.cyl(_fine(p), b + V(0, .032, -.004), b + V(0, .034, -.004), .014, "red", 12)
def span(key, part):
    """A door's own size: z0, z1, y0, y1 and the lower edge of its glass."""
    R = obj(key); q = R[part][..., :3].reshape(-1, 3); g = R.get(part + "@glass"); return float(q[:, 2].min()), float(q[:, 2].max()), float(q[:, 1].min()), float(q[:, 1].max()), None if g is None else float(np.sort(g[..., 1].reshape(-1))[max(0, g.shape[0] // 12)])
def stickl(c, x, y, z, top=.17, knob="black", mat="dark", lean=(0, 0), r=.008, big=False):
    """A lever out of a rubber boot."""
    b = V(x, y, z); q = b + V(lean[0], top, lean[1]); c.lathe("body", b, (0, 1, 0), [(0, .034), (.012, .030), (.030, .016), (.042, .011)], "rubber", 12); c.cyl("body", b + V(0, .01, 0), q, r, "metal" if mat == "dark" else mat, 8); c.pillow("body", q + V(0, .012, 0), (.019, .024, .019) if not big else (.024, .050, .026), knob, e=(.9, .9), n=14, m=8)
def joystick(c, x, y, z, sg=1):
    """Hydraulics in the palm of a hand."""
    b = V(x, y, z); c.lathe("body", b, (0, 1, 0), [(0, .046), (.012, .042), (.030, .026), (.052, .016)], "rubber", 14); c.cyl("body", b + V(0, .045, 0), b + V(0, .085, -.006), .010, "metal", 9); grip(c, "body", b + V(0, .130, -.010), (0, 1, -.08), (0, 0, -1), "gripr", sg)
def monitor(c, x, y, z, yaw, w=.15, h=.11, page="map", arm=None, back=8):
    """A screen on an arm."""
    f = tilted((x, y, z), back, yaw); c.box("body", f.at(0, 0, -.012), (w / 2 + .012, h / 2 + .012, .014), "dark", f.R, .006); c.mfd("body", f.sub(0, 0, .0), w, page, h, frame=False); [c.box("fine", f.at(-w * .38 + w * .19 * i, -h / 2 - .003, .0085), (.006, .003, .0015), "gripr", f.R, .001) for i in range(5)]
    if arm is not None: c.tube("body", [f.at(0, 0, -.026), f.at(0, -.01, -.060), V(*arm)], .0095, "dark", 8, 3)
def cbradio(c, x, y, z, yaw=0, back=-14, w=.150):
    """The lorry drivers' radio under the roof with its hand set on a curly wire."""
    f = tilted((x, y, z), back, yaw); c.box("body", f.at(0, 0, -.075), (w / 2, w / 6, .075), "dark", f.R, .005); c.decal("body", f.sub(0, 0, .0012), w * .98, w * .326, "cbset", 1); a = f.at(w * .36, -w * .08, .004); P_ = [a + (f.r * .012 * math.sin(k * 1.7) + f.n * (.012 + .006 * math.cos(k * 1.7))) + V(0, -.011 * k, 0) for k in range(13)]; c.tube("body", [a] + P_, .0028, "rubber", 5, 2); q = P_[-1] + V(0, -.040, 0); c.box("body", q, (.022, .036, .014), "gripr", f.R, .007); c.box("fine", q + f.n * .0145, (.012, .012, .0010), "black", f.R, .001)
def curtain(c, x, y0, y1, z0, z1, mat="clotw", sg=1, waves=7, axis="z"):
    """Cloth on a rail, gathered."""
    T = np.linspace(0, 1, waves * 4 + 1); G = []
    for v in (0, .5, 1):
        y = y1 + (y0 - y1) * v; row = []
        for t in T: d = .013 * math.sin(t * waves * 2 * math.pi) * (1 + .35 * v); a = z0 + (z1 - z0) * t; row.append((x - sg * d, y, a) if axis == "z" else (a, y, x - sg * d))
        G.append(row)
    c.grid("body", G, mat, out=(-sg, 0, 0) if axis == "z" else (0, 0, -sg)); a, b = ((x, y1 + .012, z0 - .03), (x, y1 + .012, z1 + .03)) if axis == "z" else ((z0 - .03, y1 + .012, x), (z1 + .03, y1 + .012, x)); c.cyl("body", a, b, .006, "metal", 7)
# ------------------------------------------------------------------ the wheel
def helm(c, x, y, z, r=.185, tilt=26, kind="civ", pal=None, n="swheel", col=True, key=True):
    """(x,y,z): its middle. tilt: how far its face looks up. -> a point on the rim by the angle."""
    pal = pal or {}; a = math.radians(tilt); ax = V(0, math.sin(a), math.cos(a)); o = V(x, y, z); e = V(1, 0, 0); v = np.cross(ax, e); c.part(n, o, ax); at = lambda X, Y, q=0.: o + e * X + v * Y + ax * q; mat = pal.get("rim", "leam"); th = {"old": .0115, "truck": .0165, "sport": .0175, "army": .0160, "muscle": .0165}.get(kind, .0160); m = 40
    R_ = lambda t: r * (1 - .13 * max(0, -math.sin(t) - .80) / .20) if kind == "sport" else r
    G = []
    for i in range(m):
        t = 2 * math.pi * i / m; d = e * math.cos(t) + v * math.sin(t); q = th * (1.13 if kind in ("sport", "civ") and min(abs(t - math.pi * .14), abs(t - math.pi * .86)) < .22 else 1.); G.append([o + d * (R_(t) + math.cos(b) * q) + ax * math.sin(b) * q * 1.05 for b in np.linspace(0, 2 * math.pi, 9)[:-1]])
    for i in range(m):
        A0, B0 = G[i], G[(i + 1) % m]; ca, cb = np.mean(A0, 0), np.mean(B0, 0); t = math.degrees(2 * math.pi * (i + .5) / m); mm = "red" if kind == "sport" and abs(t - 90) < 6 else pal.get("rim2", mat) if kind in ("civ", "sport") and (t % 180 < 52 or t % 180 > 128) is False else mat
        for j in range(8): k = (j + 1) % 8; c.quad(n, A0[j], A0[k], B0[k], B0[j], mm, N=[nz(A0[j] - ca), nz(A0[k] - ca), nz(B0[k] - cb), nz(B0[j] - cb)], cell=.3)
    def spoke(t, w0, w1, mat_, q0=.045, lift=-.014, th_=.006, hole=False):
        t = math.radians(t); d = V(math.cos(t), math.sin(t), 0); s = V(-d[1], d[0], 0); r1 = R_(t) - th * .6; P_ = lambda q, k: at(*(d * q + s * k)[:2])
        for a0, a1, b0, b1 in zip(np.linspace(q0, r1, 4)[:-1], np.linspace(q0, r1, 4)[1:], np.linspace(w0, w1, 4)[:-1], np.linspace(w0, w1, 4)[1:]):
            l0, l1 = lift * (1 - (a0 - q0) / (r1 - q0)) ** .5, lift * (1 - min(1, (a1 - q0) / (r1 - q0))) ** .5
            for top in (1, -1): c.quad(n, P_(a0, b0) + ax * (l0 + th_ * top), P_(a1, b1) + ax * (l1 + th_ * top), P_(a1, -b1) + ax * (l1 + th_ * top), P_(a0, -b0) + ax * (l0 + th_ * top), mat_, out=ax * top)
            for sg in (-1, 1): c.quad(n, P_(a0, sg * b0) + ax * (l0 + th_), P_(a1, sg * b1) + ax * (l1 + th_), P_(a1, sg * b1) + ax * (l1 - th_), P_(a0, sg * b0) + ax * (l0 - th_), mat_, out=e * s[0] * sg + v * s[1] * sg)
        if hole: [c.cyl(_fine("body") if 0 else n, P_(q, 0) + ax * (lift * .4 + th_ - .001), P_(q, 0) + ax * (lift * .4 + th_ + .0012), .0078, "black", 9) for q in np.linspace(q0 + .032, r1 - .022, 3)]
    hub = .058
    if kind == "old":
        for t in (18, 162, 270): [c.tube(n, [at(math.cos(math.radians(t + k)) * .03, math.sin(math.radians(t + k)) * .03, -.012), at(math.cos(math.radians(t + k * .45)) * (r - .004), math.sin(math.radians(t + k * .45)) * (r - .004), 0)], .0042, "chrome", 7, 1) for k in (-9, 9)]
        c.tube(n, [at(math.cos(t) * r * .56, math.sin(t) * r * .56, .004) for t in np.linspace(math.radians(200), math.radians(340), 11)], .0048, "chrome", 7, 1); hub = .046
    elif kind == "truck": [spoke(t, .026, .019, "leam", hole=False) for t in (24, 156, 236, 304)]; hub = .066
    elif kind == "muscle": [spoke(t, .021, .015, "chrome", hole=True) for t in (4, 176, 270)]; hub = .050
    elif kind == "sport": [spoke(t, .020, .015, "chrome", hole=True) for t in (4, 176, 270)]; hub = .050; [c.box(n, at(sg * .098, .030, -.030), (.042, .020, .0022), "carbon", np.stack([e, v, ax], 1), .002) for sg in (-1, 1)]
    elif kind == "army": [spoke(t, .019, .015, "greym") for t in (90, 210, 330)]; hub = .052
    else: [spoke(t, .034, .021, "leam") for t in (8, 172)]; spoke(262, .020, .014, "leam"); spoke(278, .020, .014, "leam"); hub = .062
    c.lathe(n, o - ax * .052, ax, [(0, .030), (.008, hub * .82), (.030, hub * .98), (.046, hub), (.056, hub * .93), (.061, hub * .74), (.062, 1e-4)], "leam" if kind != "old" else "dark", 22)
    fr = F(o + ax * .0105, e, v); disc(c, n, fr, hub * .70, "emblm")
    if kind in ("civ", "truck"):                                               # keys on the spokes
        for sg in (-1, 1):
            g = F(at(sg * .104, .016, .004), e, v); c.box(n, g.o, (.025, .0140, .0035), "dark", g.R, .002); [c.box(n, g.at(q, 0, .0042), (.0100, .0095, .0014), "gripr", g.R, .001) for q in (-.0118, .0118)]; [c.box(n, g.at(q, 0, .0058), (.0045, .0010, .0004), "white", g.R, 0.) for q in (-.0118, .0118)]; c.box(n, g.at(.0118, 0, .0058), (.0010, .0045, .0004), "white", g.R, 0.)
    if col:
        p = "body"; c.cyl(p, o - ax * .050, o - ax * .40, .034, "dark", 14, .040); c.cyl(p, o - ax * .062, o - ax * .215, .047, "dark", 16, .050, bev=.012)
        for sg in (-1, 1): c.tube(p, [o - ax * .105 + e * sg * .040, o - ax * .100 + e * sg * .100 + v * .006, o - ax * .088 + e * sg * .172 + v * .020], [.0062, .0062, .0062, .0062, .0066, .0070, .0076, .0082, .0086], "dark", 8); c.cyl(p, o - ax * .0885 + e * sg * .166 + v * .0185, o - ax * .0868 + e * sg * .188 + v * .0222, .0098, "gripr", 8)
        if key:
            q = o - ax * .150 + e * .048 - v * .016; c.cyl(p, q, q + e * .010, .014, "metal", 12); c.box(p, q + e * .024, (.015, .0115, .0028), "dark", rot((0, 0, 1), 8), .003); c.tube(p, [q + e * .036, q + e * .044 - V(0, .012, 0), q + e * .044 - V(0, .034, 0)], .0018, "chrome", 5, 3); g = F(q + e * .044 - V(0, .056, -.001), (1, 0, 0)); c.box(p, g.o, (.014, .020, .0030), pal.get("tag", "red"), bev=.003); c.decal(_fine(p), g.sub(0, .0, .0034), .022, .022, "emblm", 1)
    return lambda deg: at(math.cos(math.radians(deg)) * R_(math.radians(deg)), math.sin(math.radians(deg)) * R_(math.radians(deg)))
def disc(c, p, f, r, name, n=14):
    """A picture cut round."""
    for k in range(n // 2):
        t = [2 * math.pi * (2 * k + q) / n for q in (0, 1, 2)]; P = [(0, 0)] + [(math.cos(a), math.sin(a)) for a in t]; c.raw(p, [f.at(x * r, y * r) for x, y in P], [c._uv(name, .5 + x * .5, .5 - y * .5) for x, y in P], [f.n] * 4)
# ------------------------------------------------------------------ dashboard
def vent(c, p, f, w, h, ring=None, round_=False, n=5):
    if round_:
        c.lathe(p, f.o, f.n, [(-.004, w * 1.16), (.008, w * 1.16), (.011, w * 1.08), (.010, w * .96), (-.010, w * .92)], ring or "dark", 20); c.lathe(p, f.at(0, 0, -.010), f.n, [(0, w * .94), (.0005, 1e-4)], "black", 16); [c.box(p, f.at(0, k * w * .36, .001), (w * math.sqrt(max(.05, 1 - (k * .36) ** 2)) * .90, .0022, .008), "gripr", f.R @ rot((1, 0, 0), 24), .001) for k in (-2, -1, 0, 1, 2)]; c.box(p, f.at(0, 0, .010), (.007, .010, .003), ring or "metal", f.R, .002); return
    c.box(p, f.at(0, 0, -.006), (w, h, .010), "dark", f.R, .004); c.quad(p, f.at(-w * .90, h * .84, .0046), f.at(w * .90, h * .84, .0046), f.at(w * .90, -h * .84, .0046), f.at(-w * .90, -h * .84, .0046), "black", out=f.n); [c.box(p, f.at(0, (k - (n - 1) / 2) * h * 1.62 / n, .0068), (w * .88, .0024, .0050), "gripr", f.R @ rot((1, 0, 0), 26), .001) for k in range(n)]; [c.box(p, f.at(q * w * .45, 0, .0052), (.0016, h * .80, .0030), "gripr", f.R, 0.) for q in (-1, 0, 1)]; c.box(p, f.at(0, 0, .0125), (.0075, .0060, .0035), "metal", f.R, .0015)
    if ring:
        for s in (-1, 1): c.box(p, f.at(0, s * (h + .002), .003), (w + .004, .0028, .0050), ring, f.R, .001); c.box(p, f.at(s * (w + .002), 0, .003), (.0028, h + .004, .0050), ring, f.R, .001)
def board(c, W, y, z, xd, pal, deep=.30, low=.34, flat=False, screen=True, glove=True, gauges="kmh", vents="box", stack=True, taper=0., knee=None, hoodw=.205, radio=True, glass=None, wnose=None, key=None, fl=None):
    """From wall to wall. y: its top, z: its face, xd: where the driver sits. glass: how far forward the shelf under the windscreen goes."""
    p = "body"; top, face, strip_ = pal.get("dash", "leam"), pal.get("face", "dark"), pal.get("trim", "greym"); U = np.linspace(-1, 1, 17); K = lambda u: .05 * (1 - abs(u)) * (0 if flat else 1); X = lambda u: u * W; zg = (glass if glass is not None else z - deep - .06); w2 = wnose or W
    X2 = lambda u, t: u * (W * (1 - t) + w2 * t); zf_ = lambda u: zg; y1 = y - .030
    if key:                                                                     # as far as the glass or the wall under it
        R = obj(key); Tg = np.concatenate([tri(q[..., :3].astype(float)) for n, q in R.items() if "~" not in n and not n.startswith(("wheel", "flame"))]); H_ = []
        for u in U:
            t = [cast(Tg, (X(u) * .985, y + h, z - .06), (0, 0, -1)) for h in (.022, .045)]; t = [q for q in t if q is not None]; H_.append(z - .06 - min(t) + .004 if t and min(t) < .95 else zg)
        H_ = np.array(H_); H_[0], H_[-1] = max(H_[0], H_[1]), max(H_[-1], H_[-2]); H_ = np.maximum(H_, np.median(H_) - .16 * (1 - np.abs(U)) ** .5 - .02)           # where a ray slips past the post of a split windscreen
        zf_ = lambda u: float(np.interp(u, U, H_)); y1 = y + .012
    rows = [lambda u: (X2(u, 1), y1 - .020 * u * u * (0 if key else 1), zf_(u)), lambda u: (X2(u, .55), (y + y1) / 2 + .006 - .012 * u * u * (0 if key else 1), zf_(u) * .55 + (z - .10) * .45 - K(u)), lambda u: (X(u), y + .010, z - .10 - K(u)), lambda u: (X(u), y + .008, z - .020 - K(u)), lambda u: (X(u), y - .001, z + .008 - K(u)), lambda u: (X(u), y - .012, z + .014 - K(u)), lambda u: (X(u), y - .022, z + .007 - K(u))]
    c.grid(p, [[r(u) for u in U] for r in rows], top, out=(0, 1, .25)); yk = y - low if knee is None else knee
    face_ = [lambda u: (X(u), y - .022, z + .004 - K(u)), lambda u: (X(u), y - .100, z + .012 - K(u)), lambda u: (X(u), y - .178, z + .020 - K(u)), lambda u: (X(u), y - .190, z + .014 - K(u))]; c.grid(p, [[r(u) for u in U] for r in face_], face, out=(0, .1, 1))
    low_ = [lambda u: (X(u), y - .190, z + .010 - K(u)), lambda u: (X(u), y - low * .90, z - .045 - K(u)), lambda u: (X(u), yk, z - .17)]; c.grid(p, [[r(u) for u in U] for r in low_], pal.get("low", face), out=(0, -.3, 1)); c.quad(p, (-W, yk, z - .17), (W, yk, z - .17), (W * .98, yk + .02, zg + .05), (-W * .98, yk + .02, zg + .05), "black", out=(0, -1, 0))
    for sg in (-1, 1): c.quad(p, (sg * W, y - .02, z), (sg * W, y - .03, zg), (sg * W, yk, zg), (sg * W, yk, z - .17), face, out=(sg, 0, 0)); c.quad(p, (sg * W, y - .02, z), (sg * W, yk, z - .17), (sg * W, y - low * .9, z - .045), (sg * W, y - .19, z + .010), face, out=(sg, 0, 0))
    if fl is not None:                                                          # the walls beside the feet, and what is over them
        for sg in (-1, 1): c.quad(p, (sg * W * .998, y - .16, zg - .04), (sg * W * .998, y - .16, z + .012), (sg * W * .998, fl, z + .012), (sg * W * .998, fl, zg - .04), pal["carpet"], out=(-sg, 0, 0)); pass
    st = .0016; zs = lambda u: z - .032 - K(u); P_ = [(X(u), y + .0095, zs(u)) for u in U]; [c.tube(_fine(p), P_[i:i + 2], st, pal.get("stitch", "strap"), 4, 1) for i in range(len(P_) - 1)]
    sd = -1 if xd < 0 else 1; Kx = lambda x: K(x / W); fr = lambda x, yy, d=0., b=5.: tilted((x, yy, z + .012 + (y - .1 - yy) * .10 * (1 if yy > y - .18 else 0) - Kx(x) + d), b)
    # the clocks under their hood
    lone = abs(xd) < .05; f = tilted((xd, y - .088, z + .0175 - Kx(xd)), 7); w = hoodw; T_ = np.linspace(math.pi * .02, math.pi * .98, 15); G = [[f.at(math.cos(t) * (w + o_), -.086 + math.sin(t) ** .62 * (.158 + o_), k) for t in T_] for o_, k in ((.0, .0), (.003, .066), (.010, .074), (.016, .064), (.020, -.10))]; c.grid(p, G, top, out=f.u)
    c.quad(p, f.at(-w, .070, .003), f.at(w, .070, .003), f.at(w, -.086, .003), f.at(-w, -.086, .003), "black", out=f.n); c.box(p, f.at(0, -.088, .030), (w + .010, .005, .034), face, f.R, .003); rr = .050 if w > .19 else .046
    c.gauge(p, f.sub(-w * .47, -.018, .005), rr, gauges); c.gauge(p, f.sub(w * .47, -.018, .005), rr, "trpm"); c.gauge(p, f.sub(0, .018, .005), .024, "fuel"); c.gauge(p, f.sub(0, -.046, .005), .024, "temp")
    for s in (-1, 1): c.gauge(p, f.sub(s * w * .865, -.050, .005), .0165, "oil" if s < 0 else "volt" if "g_volt" in UV else "air")
    for k, (col, kd) in enumerate((([60, 255, 90], "on"), ([255, 60, 40], "brake"), ([80, 140, 255], "lights"), ([255, 190, 40], "fuel"))): c.lamp(p, f.sub((k - 1.5) * .017, .049, .005), .0036, col, kd)
    c.lathe(p, fr(xd + sd * (w + .030), y - .140, .004).o if abs(xd + sd * (w + .03)) < W - .03 else fr(xd - sd * (w + .03), y - .165, .004).o, (0, .08, 1), [(0, .019), (.006, .019), (.008, .014), (.020, .013), (.021, 1e-4)], "gripr", 12)
    xs = []                                                                     # places taken: middle and half width
    if stack:
        hw = .135; top_ = y - .020; h_ = .068 if screen else 0.; c.box(p, fr(0, y - .105, .004).o, (hw, .088, .012), "black", fr(0, y - .1).R, .006); g = fr(0, y - .088, .0165)
        if screen: c.box(p, g.at(0, .002, 0), (.122, .068, .007), "dark", g.R, .004); [c.box(p, g.at(0, s * .0695, .0035), (.124, .0024, .0060), strip_, g.R, .001) for s in (-1, 1)]; c.mfd(p, g.sub(0, .006, .0062), .220, "map", .114, frame=False); [c.box(_fine(p), g.at(-.090 + .030 * i, -.0605, .0078), (.0105, .0040, .0018), "gripr", g.R, .001) for i in range(7)]
        else: c.decal(p, g.sub(0, .030, .0022), .212, .060, "cradio", 1); c.box(p, g.at(0, .030, .0), (.110, .034, .002), "dark", g.R, .001); c.decal(p, g.sub(0, -.036, .0022), .212, .060, "climat", 1)
        y2 = y - .222; g2 = tilted((0, y2, z + .010 - Kx(0)), -4); c.box(p, g2.at(0, 0, -.012), (hw, .058, .020), "black", g2.R, .006)
        if screen and radio: c.decal(p, g2.sub(0, .030, .0084), .206, .050, "cradio", 1); [c.knob(p, g2.sub(s * .0766, .030, .0084), .0105) for s in (-1, 1)]; c.decal(p, g2.sub(0, -.028, .0084), .206, .050, "climat", 1); [c.knob(p, g2.sub(q, -.029, .0084), .0100) for q in (-.0665, 0, .0665)]
        xs.append((0, hw + .012))
    if vents:
        rv = vents == "round"; q = [-(W - .085), W - .085] + ([(hw + .060), -(hw + .060)] if stack else [.10, -.10])
        for x in q:
            if abs(x - xd) < w + (.045 if rv else .060): continue
            g = fr(x, y - .078, .004, 6); vent(c, p, g, .034 if rv else .050, .026, pal.get("ring", strip_ if strip_ in ("chrome", "greym", "metal") else None), rv); xs.append((x, .060))
    a, b = (hw + .125 if stack and vents else .17) * -sd, (W - .155) * -sd                         # a bright strip before the passenger
    if not lone and abs(b) - abs(a) > .12: m = (a + b) / 2; h2 = abs(b - a) / 2; g = fr(m, y - .084, .005); c.box(p, g.o, (h2, .017, .006), strip_, g.R, .004); c.decal(_fine(p), g.sub(-sd * (h2 - .030) * 1., 0, .0066), .026, .026, "emblm", 1)
    if glove and not lone:
        a, b = .175, W - .055; m = -sd * (a + b) / 2; h2 = (b - a) / 2; ya, yb = y - .196, y - low * .88; n_ = nz(V(0, -( .055 + 0.), (ya - yb)))
        if ya - yb > .06 and h2 > .08: g = F((m, (ya + yb) / 2, z - .0165 - Kx(m)), (1, 0, 0), (0, ya - yb, .055 + 0.)); c.box(p, g.at(0, 0, .004), (h2, (ya - yb) / 2 * 1.0, .010), pal.get("lid", face), g.R, .008); c.box(p, g.at(0, (ya - yb) * .24, .0155), (.036, .011, .005), strip_, g.R, .003); c.cyl(p, g.at(.056, (ya - yb) * .24, .012), g.at(.056, (ya - yb) * .24, .018), .008, "metal", 10)
    return fr
def console(c, y0, y1, z0, z1, pal, w=.10, lever="civ", hand=True, cups=True, rest=True, pick=0):
    """Between the seats: a tray, the gear lever in its boot, the hand brake, a cup, a lid one leans on."""
    p = "body"; top, strip_ = pal.get("cons", pal.get("face", "dark")), pal.get("trim", "greym"); Z = [(z0, y1 + .012, .92), (z0 + .07, y1 + .004, 1), ((z0 * .6 + z1 * .4), y1 - .004, 1), (z1 - .20, y1 + .004, 1), (z1, y1 + .004, .96)]; s = lambda h, k, z: [(-w * k, y0, z), (-w * k, h - .012, z), (-w * .90 * k, h, z), (0, h + .002, z), (w * .90 * k, h, z), (w * k, h - .012, z), (w * k, y0, z)]
    c.grid(p, [s(h, k, z) for z, h, k in Z], top, out=(0, 1, 0), smooth=False); c.quad(p, (-w * .96, y1, z1), (w * .96, y1, z1), (w * .96, y0, z1), (-w * .96, y0, z1), top, out=(0, 0, 1)); L = z1 - z0; zl = z0 + min(.20, L * .24); Y = lambda z: float(np.interp(z, [q[0] for q in Z], [q[1] for q in Z]))
    c.box(p, (0, Y(z0 + .05) - .004, z0 + .055), (w * .70, .010, .040), "black", bev=.004); c.box(p, (0, Y(zl) + .003, zl), (w * .80, .004, .072), strip_, bev=.003)
    if lever:
        c.lathe(p, (0, Y(zl) + .006, zl), (0, 1, .04), [(0, .050), (.010, .046), (.030, .030), (.056, .018), (.072, .012)], "leam", 14); R = V(0, .150, .012); b0 = V(0, Y(zl) + .06, zl); c.cyl(p, b0, b0 + R * .55, .0065, "chrome", 9)
        q = b0 + R * .78
        if lever == "ball": c.pillow(p, q, (.026, .026, .026), pal.get("knob", "black"), e=(1, 1), n=18, m=11); f = F(q + V(0, .0262, .002), (1, 0, 0), (0, 0, -1)); c.decal(_fine(p), f, .026, .026, "gearp", 1)
        elif lever == "auto": c.pillow(p, q, (.022, .030, .030), "leam", rot((1, 0, 0), 12), (.6, .6), 14, 9); c.cyl(p, q + V(-.020, .004, 0), q + V(-.026, .004, 0), .009, "chrome", 10)
        else: c.pillow(p, q, (.023, .032, .026), "leam", rot((1, 0, 0), 6), (.7, .7), 14, 9); f = F(q + V(0, .0322, .003), (1, 0, 0), (0, .1, -1)); c.decal(_fine(p), f, .028, .028, "gearp", 1); c.lathe(p, q - V(0, .034, .002), (0, 1, .08), [(0, .012), (.004, .014), (.008, .012)], "chrome", 12)
    zc = zl + .135
    if cups and zc + .05 < z1 - .12:
        for sg in (-1, 1): c.lathe(p, (sg * w * .44, Y(zc) + .002, zc), (0, 1, 0), [(.0, w * .36), (.005, w * .40), (.006, w * .33), (-.018, w * .31), (-.0185, 1e-4)], "black", 16)
        o = V(-w * .44, Y(zc) - .016, zc); c.cyl(p, o, o + V(0, .104, 0), .025, "white", 12, .033); c.cyl(p, o + V(0, .034, 0), o + V(0, .074, 0), .0288, ("tanseat", "turq", "red")[pick % 3], 12, .0318, cap=False); c.cyl(p, o + V(0, .104, 0), o + V(0, .111, 0), .035, "gripr", 12, bev=.002)
    if hand:
        zb = z1 - (.235 if rest else .08); xb = w * .52; o = V(xb, Y(zb) + .006, zb); q = V(xb, Y(zb) + .060, zb - .175); c.box(p, o + V(0, -.004, -.05), (.014, .006, .085), "black", bev=.003); c.cyl(p, o, o * .35 + q * .65, .0105, "dark", 9); c.cyl(p, o * .45 + q * .55, q, .0150, "leam", 12, bev=.005); c.cyl(p, q, q + nz(q - o) * .012, .0070, "chrome", 8)
    if rest: c.pillow(p, (0, Y(z1 - .10) + .040, z1 - .105), (w * .93, .034, .112), pal["seat"][1], e=(.35, .55), n=18, m=9); c.box(p, (0, Y(z1 - .10) + .012, z1 - .105), (w * .90, .012, .105), top, bev=.005)
def pedals3(c, x, y, z, kind="civ", n=3):
    for i, d in enumerate((-.105, -.005, .100)[3 - n:] if n < 3 else (-.105, -.005, .100)):
        h = .052 if i == n - 1 else .026; w = .022 if i == n - 1 else .034; R = rot((1, 0, 0), -34); q = V(x + d, y + (.012 if i == n - 1 else 0), z); c.box("body", q, (w, h, .005), "metal" if kind != "sport" else "chrome", R, .002); c.box("body", q + R @ V(0, 0, .0066), (w * .88, h * .88, .0022), "gripr" if kind != "sport" else "black", R, .001); c.cyl("body", q + V(0, .010, -.006), q + V(0, .17, -.115), .0078, "dark", 8)
    c.box("body", (x - .215, y + .012, z - .012), (.036, .070, .006), "gripr", rot((1, 0, 0), -38), .003)
def mat_(c, x, y, z0, z1, w=.20, m="ribb"):
    c.box("body", (x, y + .005, (z0 + z1) / 2), (w, .005, (z1 - z0) / 2), m, bev=.003)
    for sg in (-1, 1): c.box("body", (x + sg * (w - .008), y + .012, (z0 + z1) / 2), (.008, .005, (z1 - z0) / 2), "gummy", bev=.003)
    for z in (z0 + .008, z1 - .008): c.box("body", (x, y + .012, z), (w, .005, .008), "gummy", bev=.003)
def shift(c, dx):
    """The whole cabin to the side."""
    for n, qs in c.q.items(): c.q[n] = [(P + np.array((dx, 0, 0)), U, N) for P, U, N in qs]
    c.piv = {n: ((o[0] + dx, o[1], o[2]), a) for n, (o, a) in c.piv.items()}
    for L in (c.screens, c.gauges, c.lamps):
        for q in L: q["c"] = [q["c"][0] + dx, q["c"][1], q["c"][2]]
    for q in c.crew:
        q["eye"][0] += dx
        for h in ("r", "l"):
            if h in q: q[h]["at"][0] += dx
def desk(c, sg, x, y0, y1, z0, z1, pal, w=.085, levers=0, joy=False, names=(), knobs=("red", "yellow", "black", "turq")):
    """A box beside the seat with what the hand works: levers in a row or a joystick, switches behind them."""
    p = "body"; m = (z0 + z1) / 2; c.box(p, (sg * x, (y0 + y1) / 2, m), (w, (y1 - y0) / 2, (z1 - z0) / 2), pal.get("cons", "dark"), bev=.018); c.box(p, (sg * x, y1 + .003, m), (w * .88, .004, (z1 - z0) / 2 * .94), "black", bev=.003); z = z0 + .075
    if joy: joystick(c, sg * x, y1 + .006, z + .02, sg); z += .13
    for k in range(levers): stickl(c, sg * (x - w * .55 + w * 1.1 * k / max(1, levers - 1)), y1 + .005, z0 + .09 + .012 * (k % 2), .15, knobs[k % len(knobs)], lean=(0, -.02)); z = z0 + .20
    for n in names:
        _, _, pw, ph = UV[n]; h = w * 1.66 * ph / pw
        if z + h > z1 - .02: break
        c.panel(p, F((sg * x, y1 + .0085, z + h / 2), (1, 0, 0), (0, 0, -1)), w * 1.66, n, h); z += h + .012
    c.pillow(p, (sg * x, y1 + .035, z1 - .03), (w * .86, .028, .10), pal["seat"][1], e=(.4, .55), n=16, m=7)
def set_(c, x, y, z, yaw=0, back=0, names=("radio_ru",), w=.20, cord=True):
    """The army's wireless: boxes one on another with a hand set."""
    f = tilted((x, y, z), back, yaw); u = 0
    for n in names: _, _, pw, ph = UV[n]; h = w * ph / pw; c.box("body", f.at(0, u + h / 2, -.070), (w / 2 + .010, h / 2 + .006, .070), "olive", f.R, .006); c.panel("body", f.sub(0, u + h / 2, .0045), w, n, h); u += h + .016
    for s_ in (-1, 1): c.box("body", f.at(s_ * (w / 2 + .014), u / 2, -.030), (.004, u / 2, .014), "metal", f.R, .002)
    if cord: handset(c, "body", f.at(w / 2 + .065, .05, -.03), rot((0, 1, 0), yaw + 90))
def rewheel(key, x, y, z, r, tilt, kind, pal):
    """Only the wheel of an open car; the rest stays as it was. -> the part is the cabin's now"""
    return strip(key, [], ())
def blind(c, x, y, z, w=.30, h=.13, mat="leab"):
    """A roller blind half way down."""
    c.cyl("body", (x - w, y, z), (x + w, y, z), .016, "metal", 10); c.quad("body", (x - w * .97, y, z + .014), (x + w * .97, y, z + .014), (x + w * .97, y - h, z + .014), (x - w * .97, y - h, z + .014), mat, out=(0, 0, 1)); c.quad("body", (x - w * .97, y, z + .012), (x + w * .97, y, z + .012), (x + w * .97, y - h, z + .012), (x - w * .97, y - h, z + .012), mat, out=(0, 0, -1)); c.cyl("body", (x - w, y - h, z + .013), (x + w, y - h, z + .013), .006, "metal", 7)
# ------------------------------------------------------------------ doors
def card(c, key, part, n, z0, z1, y0, belt, pal, off=.046, piv=None, crank=False, rest=True, speaker=True, pocket=True, drive=False, R=None, pull=True, yr=None):
    """The inner side of a door: it follows the door's own skin and swings with it. belt(z): its upper edge."""
    T = tri(R[part][..., :3].astype(float)) if R else tri(obj(key)[part][..., :3].astype(float)); sg = 1 if T[:, :, 0].mean() > 0 else -1; belt = belt if callable(belt) else (lambda z, b=belt: b); j = json.load(open(A + "/meshes/" + key + "_parts.json")); c.part(n, piv or j.get("parts", j)[part]["pivot"], (0, 1, 0)); U = np.linspace(z0, z1, 9); V_ = np.linspace(0, 1, 9); G = []
    def skin(z, y):
        t = cast(T, (sg * 4., y, z), (-sg, 0, 0)); return None if t is None else 4. - t
    xs = {}
    def X(z, v):
        y = y0 + (belt(z) - y0) * v; t = skin(z, y); return t
    raw = np.array([[X(z, v) or np.nan for z in U] for v in V_]); med = np.nanmedian(raw); raw = np.where(np.isnan(raw) | (np.abs(raw - med) > .16), med, raw); row = np.median(raw, axis=1, keepdims=True); raw = np.where(raw > row + .035, row, raw)             # the foot of the mirror is not the door
    for k in range(2): raw[1:-1, 1:-1] = (raw[1:-1, 1:-1] * 2 + raw[:-2, 1:-1] + raw[2:, 1:-1] + raw[1:-1, :-2] + raw[1:-1, 2:]) / 6
    def at(z, v, d=0.): u = np.clip((z - z0) / (z1 - z0) * 8, 0, 7.999); w = np.clip(v * 8, 0, 7.999); i, k = int(w), int(u); a, b = w - i, u - k; x = (raw[i, k] * (1 - a) + raw[i + 1, k] * a) * (1 - b) + (raw[i, k + 1] * (1 - a) + raw[i + 1, k + 1] * a) * b; return V(sg * (x - off - d), y0 + (belt(z) - y0) * v, z)
    top, ins, strip_ = pal.get("door", "leam"), pal.get("insert", pal["seat"][0]), pal.get("trim", "greym"); out = (-sg, 0, 0); H_ = belt((z0 + z1) / 2) - y0; zm = (z0 + z1) / 2; hz = (z1 - z0) / 2
    c.grid(n, [[at(z, v, .016 * math.sin(v * math.pi) ** .5 * (1 - abs(2 * (z - zm) / (2 * hz)) ** 6)) for z in U] for v in V_], top, out=out); W_ = .016
    va, vb = .58, .86; zi0, zi1 = z0 + hz * .16, z1 - hz * .12; c.grid(n, [[at(z, v, .0215) for z in np.linspace(zi0, zi1, 7)] for v in np.linspace(va, vb, 4)], ins, out=out)                # the cloth in the middle
    for v in (va, vb): c.tube(n, [at(z, v, .022) for z in np.linspace(zi0, zi1, 5)], .0026, strip_ if v == va else "black", 5, 1)
    c.pillow(n, at(zm, .985, .018), (.020, .016, hz * .985), top, e=(.6, .25), n=12, m=9)                                                                                                  # what the elbow lies on
    vr = yr if yr is not None else .52; q = at(zm - hz * .02, vr, .050)
    if rest: c.pillow(n, q, (.038, .024, hz * .60), pal["seat"][1], rot((1, 0, 0), 5), (.55, .35), 14, 9); g = F(at(zm - hz * .36, vr, .050) + V(0, .027, 0), (-sg, 0, 0), (0, 0, -1)); g = F(g.o, (1, 0, 0), (0, 0, -1)); c.box(n, g.at(0, 0, -.004), (.024, .062 if drive else .030, .006), "dark", g.R, .002); c.decal(n, F(g.at(0, 0, .0026), g.u, -g.r if sg > 0 else g.r), .110 if drive else .052, .040, "wsw", 1) if drive else c.box(n, g.at(0, 0, .004), (.012, .016, .003), "gripr", g.R, .002)
    h = at(zm + hz * (-.30), .735, .030); c.box(n, h - V(sg * -.006, 0, 0), (.006, .024, .062), "black", bev=.005); c.box(n, h + V(-sg * .008, .0, .008), (.0045, .0085, .040), strip_ if strip_ in ("chrome", "metal") else "chrome", rot((1, 0, 0), -4), .003)
    if pull and rest: a, b = at(zm + hz * .05, .60, .040), at(zm + hz * .42, .60, .040); c.tube(n, [a - V(-sg * .018 * -1, 0, 0), a + V(-sg * .020, .004, .010), b + V(-sg * .020, .004, -.010), b], .0080, pal["seat"][1], 8, 3)
    if pocket: q = at(zm + hz * .06, .17, .034); c.box(n, q, (.030, H_ * .095, hz * .62), top, bev=.012); c.quad(n, q + V(-sg * .024, H_ * .0955, -hz * .58), q + V(-sg * .024, H_ * .0955, hz * .58), q + V(sg * .020, H_ * .0955, hz * .58), q + V(sg * .020, H_ * .0955, -hz * .58), "black", out=(0, 1, 0))
    if speaker: q = at(z0 + hz * .30, .30, .0235); g = F(q, (0, 0, -sg) if 0 else (0, 0, sg * 1.), (0, 1, 0)); g = g if g.n[0] * -sg > 0 else F(q, (0, 0, -sg * 1.), (0, 1, 0)); rs = min(.062, hz * .30, H_ * .17); c.lathe(n, g.o, g.n, [(-.014, rs * 1.10), (.004, rs * 1.10), (.007, rs * 1.03), (.005, rs * .97)], "dark", 20); c.decal(n, g.sub(0, 0, .0052), rs * 1.90, rs * 1.90, "speak", 1)
    if crank: q = at(zm + hz * .30, .36, .024); c.lathe(n, q, out, [(0, .024), (.010, .024), (.016, .014), (.022, .012)], "dark", 12); c.tube(n, [q + V(-sg * .022, 0, 0), q + V(-sg * .028, .050, .040)], .0062, "chrome", 7, 1); c.cyl(n, q + V(-sg * .026, .050, .040), q + V(-sg * .056, .050, .040), .0105, "gripr", 10, bev=.003)
    q = at(z1 - .045, 1., .010); c.cyl(n, q, q + V(0, .040, 0), .0048, "dark", 7)                                                                                                            # the pin of the lock
    return at
# ------------------------------------------------------------------ under the roof
class Roof:
    """Finds the lining over a place by rays."""
    def __init__(s, key, extra=("inside", "in_rooms", "body")):
            R = obj(key); s.T = np.concatenate([tri(R[g][..., :3].astype(float)) for g in extra if g in R]); q = s.T.reshape(-1, 3); s.R = R
    def y(s, x, y, z): t = cast(s.T, (x, y, z), (0, 1, 0), .01); return None if t is None else y + t
    def hit(s, o, d): t = cast(s.T, o, d, .01); return None if t is None else np.asarray(o, float) + nz(d) * t
def mirror(c, x, y, z, pal=None, yaw=-16, w=.128, stem=.07, hang="tag", fwd=-.05):
    """The one inside; (x,y,z) its middle, stem: how far up it hangs from."""
    p = "body"; R = rot((0, 1, 0), yaw) @ rot((1, 0, 0), 7); f = F((x, y, z)); f.r, f.u, f.n = R @ V(1, 0, 0), R @ V(0, 1, 0), R @ V(0, 0, 1); c.pillow(p, f.at(0, 0, -.010), (w, .037, .020), "dark", R, (.35, .45), 20, 9); k = .0095; q = [(-.88, .0), (-.80, .78), (.80, .78), (.88, .0), (.80, -.78), (-.80, -.78)]; c.decal(p, f.sub(0, 0, k), w * 1.74, .058, "mirr", 1)
    for s in (-1, 1): c.box(p, f.at(0, s * .0305, k - .002), (w * .89, .0022, .004), "dark", R, .001); c.box(p, f.at(s * w * .885, 0, k - .002), (.0022, .031, .004), "dark", R, .001)
    c.tube(p, [f.at(0, .010, -.024), V(x, y + stem * .55, z - .050 + fwd * .3), V(x, y + stem, z - .050 + fwd)], .0078, "dark", 8, 3); c.cyl(p, V(x, y + stem - .004, z - .050 + fwd), V(x, y + stem + .008, z - .050 + fwd), .022, "dark", 12)
    b = f.at(0, -.036, -.006)
    if hang == "tag":
        c.tube(p, [b + V(-.010, .004, 0), b + V(-.004, -.045, .004), b + V(0, -.075, .004)], .0011, "strap", 4, 2); c.tube(p, [b + V(.010, .004, 0), b + V(.004, -.045, .004), b + V(0, -.075, .004)], .0011, "strap", 4, 2); g = b + V(0, -.101, .004)
        for s in (-1, 1): P_ = [g + V(math.sin(t) * .027, math.cos(t) * .027, s * .0022) for t in np.linspace(0, 2 * math.pi, 7)[:-1]]; c.quad(p, P_[0], P_[1], P_[2], P_[3], "yellow", out=(0, 0, s), cell=1); c.quad(p, P_[3], P_[4], P_[5], P_[0], "yellow", out=(0, 0, s), cell=1); [c.tube(p, [g + V(a * .012, e_ * .012, s * .0034) for a, e_ in ((-1, -1), (-1, 1), (0, -.1), (1, 1), (1, -1))], .0016, "black", 4, 1)]
    elif hang == "dice":
        for i, (dx, dy, t) in enumerate(((-.018, -.075, 20), (.020, -.095, -32))):
            g = b + V(dx, dy, .002 + .010 * i); M = rot((0, 1, 0), t) @ rot((0, 0, 1), 12 - 24 * i); c.tube(p, [b + V(dx * .3, .004, 0), g + V(0, .020, 0)], .0011, "strap", 4, 1); c.box(p, g, (.0185, .0185, .0185), "white" if pal is None else pal.get("dice", "white"), M, .004)
            for ax_, pts in ((V(0, 0, 1), ((-1, -1), (1, 1), (0, 0))), (V(1, 0, 0), ((-1, 1), (1, -1))), (V(0, 0, -1), ((0, 0),)), (V(-1, 0, 0), ((-1, -1), (1, 1), (1, -1), (-1, 1)))):
                u_ = np.cross((0, 1, 0), ax_)
                for a, e_ in pts: o = g + M @ (ax_ * .0187 + u_ * a * .009 + V(0, 1, 0) * e_ * .009); c.cyl(_fine(p), o, o + M @ ax_ * .0008, .0032, "black", 6)
    return f
def visor(c, roof, x, z, y, pal, w=.165, d=.072, drop=.020, pocket=True, tilt=None):
    """A sun visor laid against the lining; (x,z): its middle, y: a height to look up from."""
    a, b = ([t for t in (roof.y(x + k * w * .9, y, q) for k in (-1, -.5, 0, .5, 1)) if t is not None] for q in (z - d * .8, z + d * .8))
    if not a or not b: return False
    a, b = min(a), min(b)
    t = math.degrees(math.atan2(b - a, d * 1.6)) if tilt is None else tilt; M = rot((1, 0, 0), -t); o = V(x, (a + b) / 2 - drop, z); m = pal.get("visor", "leac" if pal.get("light") else "greym"); c.pillow("body", o, (w, .0125, d), m, M, (.25, .5), 18, 7)
    c.box("body", o + M @ V(0, -.0125, .012), (w * .86, .0012, .0016), "black", M, 0.); sg = -1 if x < 0 else 1; c.cyl("body", o + M @ V(sg * w * .98, .004, -d * .86), o + M @ V(-sg * w * .98, .004, -d * .86), .0046, "dark", 7); c.cyl("body", o + M @ V(-sg * w * .94, .004, -d * .86), o + M @ V(-sg * w * .94, .022, -d * .86), .007, "dark", 8)
    if pocket: f = F(o + M @ V(sg * w * .28, -.0140, .004), M @ V(1, 0, 0), M @ V(0, 0, 1)); f.n = M @ V(0, -1, 0); c.decal(_fine("body"), f, .074, .048, "photo" if x < 0 else "licen", 1)
    return True
def dome(c, roof, x, y, z, w=.052, d=.036):
    t = [q for q in (roof.y(x + a * w, y, z + b * d) for a in (-1, 0, 1) for b in (-1, 0, 1)) if q is not None]
    if not t: return
    t = min(t); c.box("body", (x, t + .004, z), (w * .9, .012, d * .9), "greym", bev=.003); c.box("body", (x, t - .006, z), (w, .008, d), "greym", bev=.005); c.box("body", (x, t - .0155, z), (w * .80, .0030, d * .72), "amberl" if "amberl" in UV else "white", bev=.002); [c.box("body", (x + s * w * .90, t - .0145, z), (.0035, .0022, .009), "dark", bev=.001) for s in (-1, 1)]
def handle(c, roof, sg, z, ys, pal, half=.085, x0=.1, el=(.95, .8, .65, .5)):
    """Something to hold on to, over a door: where a slanting ray meets the lining."""
    for e in el:
        q = roof.hit((sg * x0, ys, z), (sg, e, 0)); a = roof.hit((sg * x0, ys, z - half), (sg, e, 0)); b = roof.hit((sg * x0, ys, z + half), (sg, e, 0))
        if q is None or a is None or b is None or abs(a[0] - b[0]) > .05 or abs(a[1] - b[1]) > .06: continue
        n = nz(V(-sg, -e * 1.2, 0)); a, b = a + n * .006, b + n * .006; c.tube("body", [a, a + n * .026 + V(0, 0, .016), b + n * .026 - V(0, 0, .016), b], .0082, pal.get("grab", "dark"), 8, 4); [c.box("body", o, (.010, .010, .016), pal.get("grab", "dark"), bev=.004) for o in (a, b)]; return True
    return False
