"""Sights seen from inside: housings, eyepieces, reticles. python3 tools/gen_optics.py [name...] ; output textures/gui/optic/*.png
A housing is a height map that gets lit: every shape says how high it stands and what it is made of."""
import sys, os, json, math, numpy as np, cv2
from PIL import Image, ImageDraw, ImageFont
PIXEL = int(os.environ.get("PIXEL", "3"))                         # one pixel of the picture for so many of the drawing; 0: smooth
W, H, S = 1920, 864, 2                                            # 20:9, the sides are cut off on narrower screens; masks are drawn S times larger
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/monolith_f35b/textures/gui/optic/")
FONT = "/usr/share/fonts/truetype/google-fonts/ofl/roboto/Roboto[wdth,wght].ttf"
import glob
FONT = (glob.glob("/usr/share/fonts/**/Roboto[[]wdth,wght].ttf", recursive=True) + [FONT])[0]
def font(px, wght=700, wdth=75):
    f = ImageFont.truetype(FONT, px)
    try:
        ax = f.get_variation_axes(); f.set_variation_by_axes([wdth if a["maximum"] <= 100 and a["minimum"] < 100 and b"idth" in a["name"] or a["name"] == b"Width" else wght for a in ax])
    except Exception as e: print("font", e)
    return f
rng = np.random.default_rng(7)
def noise(sc, oct=4, seed=0, w=W, h=H):
    r = np.random.default_rng(seed); o = np.zeros((h, w), np.float32); a = 1; t = 0
    for i in range(oct):
        n = r.standard_normal((max(2, int(h / sc) + 2), max(2, int(w / sc) + 2))).astype(np.float32); o += a * cv2.resize(n, (w, h), interpolation=cv2.INTER_CUBIC); t += a; a *= .55; sc = max(1, sc / 2.1)
    return o / t
class Panel:
    def __init__(s, base, hue, seed=1):
        s.h = np.zeros((H, W), np.float32); s.c = np.empty((H, W, 3), np.float32); s.c[:] = np.array(hue, np.float32) / 255; s.spec = np.full((H, W), .25, np.float32); s.hole = np.zeros((H, W), np.float32); s.em = np.zeros((H, W, 3), np.float32); s.seed = seed; s.lamps = {}; s.ink = []
        s.h += noise(2.2, 2, seed) * .35 * base; s.c *= (1 + .05 * noise(160, 4, seed + 1) + .03 * noise(3, 2, seed + 2))[..., None]; s.fine = base
    def mask(s, draw):
        m = np.zeros((H * S, W * S), np.uint8); draw(m); return cv2.resize(m, (W, H), interpolation=cv2.INTER_AREA).astype(np.float32) / 255
    def rrect(s, x, y, w, h, r):
        def d(m):
            a, b, c, e, q = [int(v * S) for v in (x, y, x + w, y + h, r)]; q = max(1, min(q, (c - a) // 2, (e - b) // 2))
            cv2.rectangle(m, (a + q, b), (c - q, e), 255, -1); cv2.rectangle(m, (a, b + q), (c, e - q), 255, -1)
            for u, v in ((a + q, b + q), (c - q, b + q), (a + q, e - q), (c - q, e - q)): cv2.circle(m, (u, v), q, 255, -1, cv2.LINE_AA)
        return s.mask(d)
    def disc(s, x, y, r): return s.mask(lambda m: cv2.circle(m, (int(x * S), int(y * S)), int(r * S), 255, -1, cv2.LINE_AA))
    def poly(s, p): return s.mask(lambda m: cv2.fillPoly(m, [np.int32(np.array(p) * S)], 255, cv2.LINE_AA))
    def raise_(s, m, up, bevel=6, col=None, spec=None, round_=False, tex=0, seed=11):
        """Lifts everything under the mask, with a slope of `bevel` pixels along its edge."""
        d = cv2.distanceTransform((m > .5).astype(np.uint8), cv2.DIST_L2, 5); t = np.clip(d / max(1, bevel), 0, 1); t = np.sqrt(np.clip(1 - (1 - t) ** 2, 0, 1)) if round_ else t * t * (3 - 2 * t)
        s.h = s.h + up * t * m
        if tex: s.h += m * noise(2.6, 3, seed) * tex
        if col is not None: c = np.array(col, np.float32) / 255; k = (1 + .05 * noise(60, 4, seed + 3) + .04 * noise(2.5, 2, seed + 4))[..., None]; s.c = s.c * (1 - m[..., None]) + c * k * m[..., None]
        if spec is not None: s.spec = s.spec * (1 - m) + spec * m
        return d
    def cut(s, m): s.hole = np.maximum(s.hole, m)
    def screw(s, x, y, r=9, a=None):
        a = rng.uniform(0, math.pi) if a is None else a; s.raise_(s.disc(x, y, r * 1.35), -3, 2); s.raise_(s.disc(x, y, r), 5, 4, (120, 122, 120), .8, True)
        dx, dy = math.cos(a) * r * .8, math.sin(a) * r * .8
        for u, v in ((dx, dy), (-dy, dx)): s.raise_(s.mask(lambda m: cv2.line(m, (int((x - u) * S), int((y - v) * S)), (int((x + u) * S), int((y + v) * S)), 255, int(r * .32 * S), cv2.LINE_AA)), -5, 1.5)
    def text(s, x, y, t, px, col=(225, 225, 215), wght=600, anchor="mm", wear=.25): s.ink.append((x, y, t, px, col, wght, anchor, wear))
    def plate(s, x, y, w, h, lines, col=(24, 25, 26), ink=(215, 214, 205), px=15):
        if PIXEL:
            import letters5
            w = max(w, (max(letters5.word(t).shape[1] for t in lines) + 10) * PIXEL); h = max(h, (len(lines) * 6.4 + 4) * PIXEL)
        s.raise_(s.rrect(x - w / 2, y - h / 2, w, h, 4), 3, 2, col, .6)
        for k in (-1, 1): s.screw(x + k * (w / 2 - 9), y, 3.6)
        for i, t in enumerate(lines): s.text(x, y + (i - (len(lines) - 1) / 2) * max(px * 1.25, 6.4 * PIXEL), t, px, ink)
    def lamp(s, key, x, y, r, label=None, px=13, dy=None):
        s.raise_(s.disc(x, y, r * 1.45), 6, 3, (70, 72, 72), .8); s.raise_(s.disc(x, y, r), 7, r * .9, (38, 40, 40), 1.2, True); s.lamps[key] = [round(x), round(y), round(r)]
        if label: s.text(x, y + (dy or r * 1.45 + px * .85), label, px)
    def toggle(s, x, y, up=True, label=None):
        s.raise_(s.disc(x, y, 13), 6, 3, (110, 112, 112), .9); s.raise_(s.disc(x, y, 9), 4, 2, (60, 62, 62), .8); k = -1 if up else 1
        s.raise_(s.mask(lambda m: cv2.line(m, (int(x * S), int(y * S)), (int(x * S), int((y + k * 22) * S)), 255, 11 * S // 1, cv2.LINE_AA)), 16, 5, (165, 167, 165), 1.1, True)
        if label: s.text(x, y + 38, label, 12)
    def knob(s, x, y, r, a=0.6, label=None):
        s.raise_(s.disc(x, y, r * 1.25), 3, 3, (60, 62, 60), .4)
        n = 14; p = [(x + (r if i % 2 else r * .9) * math.cos(i * math.pi / n), y + (r if i % 2 else r * .9) * math.sin(i * math.pi / n)) for i in range(2 * n)]
        s.raise_(s.poly(p), 16, 6, (22, 23, 24), .5); s.raise_(s.disc(x, y, r * .62), 5, 4, (30, 31, 32), .6)
        s.raise_(s.mask(lambda m: cv2.line(m, (int((x + r * .3 * math.cos(a)) * S), int((y + r * .3 * math.sin(a)) * S)), (int((x + r * .88 * math.cos(a)) * S), int((y + r * .88 * math.sin(a)) * S)), 255, 3 * S, cv2.LINE_AA)), 1, 1, (230, 228, 215), .3)
        if label: s.text(x, y + r * 1.25 + 14, label, 12)
    def key(s, x, y, w, h, label, col=(34, 36, 38), px=13):
        s.raise_(s.rrect(x - w / 2 - 3, y - h / 2 - 3, w + 6, h + 6, 5), -4, 2, (12, 12, 13), .2); s.raise_(s.rrect(x - w / 2, y - h / 2, w, h, 4), 9, 5, col, .45); s.text(x, y, label, px)
    def light(s, key=(-.45, -.62, .64), amb=.30, screen=(.35, .55, .48), glow=.55, wear=.5, edge=(150, 150, 142)):
        """Paint wears off along edges, then light, then the shine of the picture on whatever surrounds it."""
        hs = cv2.GaussianBlur(s.h, (0, 0), .8); gx = cv2.Sobel(hs, cv2.CV_32F, 1, 0, scale=.125); gy = cv2.Sobel(hs, cv2.CV_32F, 0, 1, scale=.125)
        n = np.dstack([-gx, -gy, np.full_like(gx, 1.0)]); n /= np.linalg.norm(n, axis=2, keepdims=True)
        curv = np.clip(cv2.GaussianBlur(s.h, (0, 0), 1.2) - cv2.GaussianBlur(s.h, (0, 0), 5), 0, 9) / 3; w = np.clip(curv * (1.1 + .9 * noise(26, 4, s.seed + 9)) - .55, 0, 1) * wear * (s.spec < .85) * np.clip((s.c.max(2) - .10) * 9, 0, 1)
        c = s.c * (1 - w[..., None]) + np.array(edge, np.float32) / 255 * w[..., None]
        big = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0)); d = ImageDraw.Draw(big)
        for x, y, t, px, col, wg, an, _ in () if PIXEL else s.ink: d.text((x * S, y * S), t, font=font(int(px * S), wg), fill=tuple(col) + (255,), anchor=an)
        T = np.asarray(big.resize((W, H), Image.LANCZOS)).astype(np.float32) / 255; ta = T[..., 3] * np.clip(1.05 + .30 * noise(7, 3, s.seed + 21), .55, 1); c = c * (1 - ta[..., None]) + T[..., :3] * ta[..., None]
        l = np.array(key, np.float32); l /= np.linalg.norm(l); dif = np.clip((n * l).sum(2), 0, 1); hv = l + np.array([0, 0, 1]); hv /= np.linalg.norm(hv); sp = np.clip((n * hv).sum(2), 0, 1) ** 38 * s.spec
        ao = np.clip(1 - (cv2.GaussianBlur(s.h, (0, 0), 14) - s.h) / 26, .28, 1.12)
        dist = cv2.distanceTransform((s.hole < .5).astype(np.uint8), cv2.DIST_L2, 5); g = np.exp(-dist / 120) * glow
        yy, xx = np.mgrid[0:H, 0:W].astype(np.float32); m = cv2.moments((s.hole > .5).astype(np.uint8), True); cx, cy = (m["m10"] / m["m00"], m["m01"] / m["m00"]) if m["m00"] else (W / 2, H / 2)
        to = np.dstack([cx - xx, cy - yy, np.full_like(xx, 60)]); to /= np.linalg.norm(to, axis=2, keepdims=True); sd = np.clip((n * to).sum(2) + .15, 0, 1) * g; ss = np.clip((n * ((to + [0, 0, 1]) / np.linalg.norm(to + [0, 0, 1], axis=2, keepdims=True))).sum(2), 0, 1) ** 30 * g * s.spec
        vg = 1 - .62 * np.clip(((xx - W / 2) / (W * .62)) ** 2 + ((yy - H / 2) / (H * .72)) ** 2, 0, 1)
        o = c * ((amb + .85 * dif) * ao * vg)[..., None] + (sp * .55 * vg)[..., None] + (c * 1.2 * sd[..., None] + .5 * ss[..., None]) * np.array(screen, np.float32) + s.em
        o = np.clip(o, 0, 4); o = o * (1 + o * .12) / (1 + o * .45); return np.clip(o ** .92, 0, 1)
    def coarse(s, im):
        """In pixels as large as those of the game's own screens; the labels are set anew in letters of whole pixels."""
        import pixgui, letters5
        o = pixgui.work(im, PIXEL)
        for x, y, t, px, col, wg, an, _ in s.ink:
            b = letters5.word(t); h, w = b.shape; X, Y = int(round(x / PIXEL - w / 2)), int(round(y / PIXEL - h / 2)); lit = o[max(0, Y - 3):Y + h + 3, max(0, X - 2):X + w + 2, :3].astype(float).mean() if w else 0
            for j, i in zip(*np.nonzero(b)):
                if 0 <= Y + j < o.shape[0] and 0 <= X + i < o.shape[1] and o[Y + j, X + i, 3] == 255: o[Y + j, X + i, :3] = np.clip(np.array(col, float) * np.clip(.46 + lit / 260, .46, .9), 0, 255)
        return Image.fromarray(o, "RGBA")
    def save(s, name, rim=26, dark=.92, **k):
        o = s.light(**k); inside = cv2.distanceTransform((s.hole > .5).astype(np.uint8), cv2.DIST_L2, 5); sh = np.clip(1 - inside / rim, 0, 1) ** 1.7 * dark
        a = np.maximum(1 - s.hole, sh * s.hole); rgb = o * (1 - s.hole)[..., None] / np.maximum(a, 1e-3)[..., None]
        im = np.dstack([np.clip(rgb, 0, 1), a]); im = (im * 255 + rng.uniform(0, 1, im.shape) * .9).astype(np.uint8); os.makedirs(OUT, exist_ok=True); s.coarse(im).save(OUT + name + ".png", optimize=True) if PIXEL else Image.fromarray(im).save(OUT + name + ".png")
        ys, xs = np.where(s.hole > .5); META[name] = {"hole": [int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1], "lamps": s.lamps}; print(name, META[name]["hole"], os.path.getsize(OUT + name + ".png") // 1024, "K")
META = {}
def rubber(p, m, up=26, bev=34, seed=5): p.raise_(m, up, bev, (19, 19, 20), .22, True, .55, seed)

def sosna():
    """The gunner's monitor of a T-90M: hammered grey-green enamel, a rubber hood, labels in Russian. The picture is centred on the screen: the gun looks at the middle."""
    p = Panel(1.0, (66, 76, 66), 3); hx, hy, hw, hh = 430, 100, 1060, 664
    p.raise_(p.rrect(hx - 92, hy - 56, hw + 184, hh + 112, 46), 18, 16, (58, 67, 58), .3); rubber(p, p.rrect(hx - 56, hy - 40, hw + 112, hh + 80, 40)); p.raise_(p.rrect(hx - 14, hy - 12, hw + 28, hh + 24, 22), -30, 12, (10, 11, 11), .5); p.cut(p.rrect(hx, hy, hw, hh, 16))
    for x in (356, 1564):
        for y in (68, 432, 796): p.screw(x, y, 10)
    for i, t in enumerate(("УЗК", "ШИР", "ЭКР", "СБРОС")): p.key(264, 104 + i * 70, 108, 48, t, px=16)
    p.raise_(p.rrect(204, 380, 120, 420, 10), 6, 5, (44, 50, 45), .35)
    for i, (k, t) in enumerate((("ready", "ГОТОВ"), ("lase", "ДАЛЬНОМЕР"), ("heat", "ТПВ"), ("lock", "АСЦ"), ("warn", "АВАРИЯ"))): p.lamp(k, 264, 418 + i * 80, 13, t, 14)
    for i, (y, t) in enumerate(((120, "ЯРКОСТЬ"), (256, "КОНТРАСТ"), (392, "ФОКУС"))): p.knob(1656, y, 34, -2.2 + i * .9, t)
    for i, t in enumerate(("СТАБ", "ОБОГРЕВ")): p.toggle(1622 + i * 68, 526, i == 0, t)
    for i, t in enumerate(("ВЕНТ", "ПИТ")): p.toggle(1622 + i * 68, 626, True, t)
    p.plate(1656, 740, 138, 66, ("ПНМ «СОСНА-У»", "ИЗД. 07-411"), px=14); p.knob(1816, 230, 46, .4, "УГОЛ"); p.knob(104, 640, 46, -2, "НАКАЛ"); p.plate(100, 300, 150, 74, ("ВЫСОКОЕ", "НАПРЯЖЕНИЕ"), (118, 24, 20), (240, 232, 215), 17); p.plate(1816, 560, 150, 74, ("НЕ КУРИТЬ", "В БОЕВОМ ОТД."), px=16); p.save("sosna", screen=(.30, .55, .45))
def nato():
    """GPS of a western tank: black crackle paint, a wide brow pad, white stencils."""
    p = Panel(1.3, (40, 42, 44), 13); hx, hy, hw, hh = 400, 106, 1120, 652
    p.raise_(p.rrect(306, 40, 1308, 784, 90), 22, 22, (32, 34, 36), .3); rubber(p, p.rrect(hx - 62, hy - 50, hw + 124, hh + 100, 150), 30, 44, 8); p.raise_(p.rrect(hx - 12, hy - 12, hw + 24, hh + 24, 112), -34, 14, (9, 9, 10), .6); p.cut(p.rrect(hx, hy, hw, hh, 100))
    for x in (336, 1584):
        for y in (70, 794): p.screw(x, y, 11)
    for i, t in enumerate(("DAY", "TIS", "NARROW", "BATTLE")): p.key(249, 100 + i * 68, 96, 48, t, px=15)
    p.raise_(p.rrect(200, 374, 98, 426, 8), 6, 5, (28, 30, 32), .4)
    for i, (k, t) in enumerate((("ready", "READY"), ("lase", "LRF"), ("heat", "TIS"), ("lock", "TRACK"), ("warn", "FAULT"))): p.lamp(k, 249, 412 + i * 80, 13, t, 14)
    for i, (y, t) in enumerate(((120, "GAIN"), (256, "LEVEL"), (392, "FOCUS"))): p.knob(1671, y, 33, -1 + i * .8, t)
    p.toggle(1671, 526, True, "STAB"); p.toggle(1671, 626, True, "MASTER"); p.plate(1671, 740, 104, 70, ("GPS", "M1070", "120 MM"), px=13)
    p.plate(96, 300, 150, 80, ("CAUTION", "LASER"), (150, 118, 20), (24, 22, 18), 20); p.knob(100, 600, 46, -2, "HUMIDITY"); p.knob(1820, 260, 46, .6, "DIOPTER"); p.plate(1824, 600, 150, 74, ("GUNNER'S", "PRIMARY SIGHT"), px=17); p.save("nato", screen=(.34, .52, .40))
def tube(name, wall, ring, brass, plate, seed, r=372, cy=432, pad=True, screen=(.62, .60, .46)):
    """An optical tube with a round eyepiece in a painted turret wall."""
    p = Panel(1.5, wall, seed); cx = W / 2
    for x in (140, 1780): p.raise_(p.rrect(x - 90, -40, 180, H + 80, 30), 12, 12)
    for y in range(70, H, 130):
        for x in (118, 1802): p.raise_(p.disc(x, y, 15), 11, 12, None, None, True)
    if pad: p.raise_(p.rrect(cx - 470, -120, 940, 210, 70), 40, 60, (58, 38, 26), .32, True, .9, seed + 2)
    p.raise_(p.disc(cx, cy, r + 86), 26, 14, ring, .5); p.raise_(p.disc(cx, cy, r + 62), 8, 5, brass, .9)
    for i in range(72): a = i * math.pi / 36; p.raise_(p.mask(lambda m: cv2.line(m, (int((cx + math.cos(a) * (r + 64)) * S), int((cy + math.sin(a) * (r + 64)) * S)), (int((cx + math.cos(a) * (r + 84)) * S), int((cy + math.sin(a) * (r + 84)) * S)), 255, 5 * S, cv2.LINE_AA)), -7, 2)
    rubber(p, p.disc(cx, cy, r + 44), 20, 30, seed + 4); p.raise_(p.disc(cx, cy, r + 8), -32, 10, (8, 8, 8), .7); p.cut(p.disc(cx, cy, r))
    p.plate(1560, 730, 210, 84, plate, px=17); p.lamp("ready", 1500, 130, 14, None); p.lamp("warn", 1560, 130, 14, None); p.knob(1560, 250, 44, -1, None)
    card = p.rrect(222, 470, 250, 300, 3); p.raise_(card, 2.5, 2, (214, 204, 172), .08, tex=.1, seed=seed + 7)               # the loader's card, taped to the armour: the game writes on it
    for x, y in ((250, 474), (446, 474), (250, 768), (446, 768)): p.raise_(p.rrect(x - 26, y - 9, 52, 18, 2), 1.5, 1.5, (168, 150, 104), .3)
    for i in range(6): p.raise_(p.rrect(238, 540 + i * 38, 218, 1.6, .5), -.4, 1, (150, 128, 100), .05)
    p.save(name, rim=70, dark=.98, screen=screen, glow=.42)
def ww2(): tube("ww2", (196, 186, 158), (70, 72, 68), (128, 104, 58), ("T.Z.F. 9 d  1:0", "Nr. 41 713 · blc"), 31)
def soviet(): tube("soviet", (168, 176, 170), (54, 60, 54), (84, 88, 84), ("ПРИЦЕЛ ТШ-16", "№ 40-1187 · 1944"), 47)
def peri():
    """The search periscope of a submarine."""
    p = Panel(1.2, (44, 50, 52), 61); cx, cy, r = W / 2, 432, 364
    for x in (310, 1610): p.raise_(p.disc(x, 652, 92), 30, 30, (20, 20, 21), .4, True, .8); p.raise_(p.rrect(min(x, cx), 616, abs(x - cx), 72, 30), 26, 22, (96, 99, 98), .8, True)
    p.raise_(p.disc(cx, cy, r + 104), 30, 18, (72, 78, 80), .6); p.raise_(p.disc(cx, cy, r + 78), 10, 5, (24, 26, 27), .7); rubber(p, p.disc(cx, cy, r + 40), 20, 26, 65); p.raise_(p.disc(cx, cy, r + 8), -32, 10, (7, 8, 8), .7); p.cut(p.disc(cx, cy, r))
    for i in range(12): a = i * math.pi / 6 + .26; p.screw(cx + math.cos(a) * (r + 91), cy + math.sin(a) * (r + 91), 8)
    p.plate(1570, 120, 240, 84, ("ПЕРИСКОП ПЗКЭ-21", "АТАКА · ×1,5 / ×6"), px=17); p.lamp("ready", 270, 110, 14, "ТОРПЕДА"); p.lamp("lock", 360, 110, 14, "ЦЕЛЬ"); p.lamp("warn", 450, 110, 14, "ГЛУБИНА"); p.save("peri", rim=80, dark=.98, screen=(.38, .52, .56), glow=.45)
def mfd(name="mfd", ru=True, hue=(34, 37, 40), keys=None, plate=None, seed=81):
    """A display with keys all around: helicopters, jets, targeting pods."""
    p = Panel(.9, hue, seed); hx, hy, hw, hh = 420, 76, 1080, 712
    p.raise_(p.rrect(hx - 108, hy - 56, hw + 216, hh + 104, 26), 20, 12, (46, 49, 53), .4); p.raise_(p.rrect(hx - 16, hy - 14, hw + 32, hh + 28, 14), -18, 9, (8, 9, 10), .6); p.cut(p.rrect(hx, hy, hw, hh, 8)); K = keys
    for i in range(6): y = hy + 66 + i * 116; p.key(hx - 62, y, 62, 44, K[i], px=14); p.key(hx + hw + 62, y, 62, 44, K[6 + i], px=14)
    for x in (hx - 90, hx + hw + 90):
        for y in (hy - 34, hy + hh + 28): p.screw(x, y, 8)
    for i, (k, t) in enumerate(plate[1]): p.lamp(k, 252, 120 + i * 92, 14, t, 13)
    p.plate(1668, 680, 112, 70, plate[0], px=12); p.knob(1668, 170, 35, -1.2, plate[2][0]); p.knob(1668, 320, 35, .4, plate[2][1]); p.toggle(1668, 460, True, plate[2][2]); p.toggle(1668, 560, False, plate[2][3]); p.knob(1820, 420, 44, 2, None); p.knob(100, 420, 44, -2, None); p.toggle(252, 640, True, plate[2][2]); p.save(name, screen=(.30, .55, .50), glow=.5)
def mfd_ru(): mfd("mfd_ru", True, (52, 84, 82), ("ОБЗ", "ТВ", "ТПВ", "ЛД", "СКАН", "МТК", "ПТУР", "НАР", "НППУ", "ЛВ", "ФКР", "ВЫХ"), (("ГОЭС-451", "ОПЕРАТОР"), (("ready", "ГОТОВ"), ("lase", "ЛАЗЕР"), ("heat", "ТПВ"), ("lock", "ЗАХВАТ"), ("warn", "ОТКАЗ")), ("ЯРК", "КОНТР", "ОБОГР", "ЗАП")), 83)
def mfd_en(): mfd("mfd_en", False, (34, 36, 39), ("FOV", "TV", "FLIR", "LRF", "SCAN", "NAV", "MSL", "RKT", "GUN", "LST", "FRZ", "MENU"), (("TADS / PNVS", "AN · ASQ-170"), (("ready", "ARMED"), ("lase", "LASE"), ("heat", "FLIR"), ("lock", "LOCK"), ("warn", "FAIL")), ("BRT", "CON", "DEICE", "REC")), 91)
def console(name, ru, seed):
    """The operator's place of an air defence launcher: a square tube in a grey rack, rows of keys on both sides."""
    p = Panel(1.0, (92, 100, 98) if ru else (112, 108, 92), seed); hx, hy, hw, hh = 470, 84, 980, 696
    p.raise_(p.rrect(hx - 146, 20, hw + 292, 824, 14), 14, 8); p.raise_(p.rrect(hx - 52, hy - 34, hw + 104, hh + 68, 60), 16, 18, (40, 43, 43), .4); p.raise_(p.rrect(hx - 14, hy - 12, hw + 28, hh + 24, 50), -26, 14, (9, 10, 10), .6); p.cut(p.rrect(hx, hy, hw, hh, 42))
    A = ("РЛС", "ОЭС", "АС", "СОПР", "ЦУ", "КЗП", "РАЗВ", "ПУСК") if ru else ("RADAR", "EO", "TRACK", "IFF", "SLEW", "HOLD", "DEPLOY", "FIRE")
    for i, t in enumerate(A): p.key(hx - 98 if i < 4 else hx + hw + 98, 160 + i % 4 * 180, 80, 58, t, (128, 28, 22) if i == 7 else (36, 39, 40), 16)
    L = (("ready", "ГОТОВ"), ("lock", "ЗАХВАТ"), ("lase", "ОБЛУЧ"), ("heat", "ТПВ"), ("warn", "ПОМЕХА")) if ru else (("ready", "READY"), ("lock", "LOCK"), ("lase", "ILLUM"), ("heat", "IR"), ("warn", "JAM"))
    for i, (k, t) in enumerate(L): p.lamp(k, 256, 110 + i * 100, 15, t, 14)
    for i in range(3): p.knob(1662, 130 + i * 150, 35, -1.4 + i, ("УСИЛ", "МАСШТ", "АЗИМУТ")[i] if ru else ("GAIN", "RANGE", "AZIMUTH")[i])
    p.plate(1662, 660, 122, 70, ("ПУЛЬТ ОПЕР.", "ИЗД. 96К6") if ru else ("OPERATOR", "MSQ-104"), px=15); p.plate(256, 680, 122, 66, ("БОЕВАЯ", "РАБОТА") if ru else ("WEAPONS", "FREE"), (120, 26, 20), (240, 232, 215), 17)
    for x in (100, 1820): p.knob(x, 300, 46, .5); p.toggle(x - 30, 560, True); p.toggle(x + 30, 560, False)
    p.save(name, screen=(.28, .60, .45), glow=.5)
def pult_ru(): console("pult_ru", True, 101)
def pult_en(): console("pult_en", False, 107)
def bino():
    """Big binoculars on a pintle: ships, cars, the commander's own glasses."""
    p = Panel(.8, (14, 15, 15), 121); r = 392
    m = np.maximum(p.disc(W / 2 - 200, H / 2, r), p.disc(W / 2 + 200, H / 2, r)); g = cv2.dilate(m, np.ones((45, 45), np.uint8)); rubber(p, g, 24, 30, 123); p.cut(m); p.save("bino", rim=95, dark=1.0, screen=(.4, .5, .5), glow=.28)

# ------------------------------------------------------------------ reticles: white on nothing, tinted in the game
R = 1024
class Ret:
    def __init__(s): s.m = np.zeros((R * 2, R * 2), np.uint8); s.t = []
    def P(s, x, y): return int((R / 2 + x) * 2 * 16), int((R / 2 + y) * 2 * 16)
    def line(s, x0, y0, x1, y1, w=2.0): cv2.line(s.m, s.P(x0, y0), s.P(x1, y1), 255, max(1, int(round(w * 2))), cv2.LINE_AA, 4)
    def circle(s, x, y, r, w=2.0, a0=0, a1=360): cv2.ellipse(s.m, s.P(x, y), (int(r * 32), int(r * 32)), 0, a0, a1, 255, max(1, int(round(w * 2))), cv2.LINE_AA, 4)
    def dot(s, x, y, r): cv2.circle(s.m, s.P(x, y), int(r * 32), 255, -1, cv2.LINE_AA, 4)
    def tri(s, x, y, w, h, fill=True, lw=2):
        p = np.int32([s.P(x, y), s.P(x - w / 2, y + h), s.P(x + w / 2, y + h)])
        cv2.fillPoly(s.m, [p], 255, cv2.LINE_AA, 4) if fill else cv2.polylines(s.m, [p], True, 255, lw * 2, cv2.LINE_AA, 4)
    def text(s, x, y, t, px, an="mm"): s.t.append((x, y, t, px, an))
    def save(s, name, soft=0):
        im = Image.fromarray(s.m); d = ImageDraw.Draw(im)
        for x, y, t, px, an in s.t: d.text(((R / 2 + x) * 2, (R / 2 + y) * 2), t, font=font(int(px * 2), 600), fill=255, anchor=an)
        a = np.asarray(im.resize((R, R), Image.LANCZOS)); o = np.full((R, R, 4), 255, np.uint8); o[..., 3] = a; Image.fromarray(o).save(OUT + "r_" + name + ".png")
def reticles():
    r = Ret()                                                     # Sosna-U: cross with a gap, lead marks, corner brackets
    for k in (-1, 1):
        r.line(k * 26, 0, k * 230, 0, 2); r.line(k * 300, -170, k * 300, -120, 2.4); r.line(k * 300, 170, k * 300, 120, 2.4); r.line(k * 300, -170, k * 250, -170, 2.4); r.line(k * 300, 170, k * 250, 170, 2.4)
        for i in range(1, 6): r.line(k * (26 + i * 34), -(9 if i % 2 else 15), k * (26 + i * 34), 0, 2)
    r.line(0, 24, 0, 170, 2); r.line(0, -24, 0, -60, 2); r.dot(0, 0, 2.2)
    for i in range(1, 5): r.line(-7 - (i % 2) * 5, 24 + i * 32, 7 + (i % 2) * 5, 24 + i * 32, 2); r.text(20, 24 + i * 32, str(i * 5), 13, "lm")
    r.save("sosna")
    r = Ret(); r.circle(0, 0, 20, 2); r.dot(0, 0, 2.4)            # western GPS
    for k in (-1, 1): r.line(k * 34, 0, k * 120, 0, 2.2); r.line(k * 150, 0, k * 260, 0, 4); r.line(0, k * 34, 0, k * 84, 2.2); r.line(k * 120, -9, k * 120, 9, 2); r.line(k * 77, -6, k * 77, 6, 2)
    r.line(0, 104, 0, 190, 4); r.save("nato")
    r = Ret(); r.tri(0, 0, 30, 34, False, 3)                      # German triangles and the range ring
    for k in (-1, 1):
        for i in range(1, 4): r.tri(k * (18 + i * 44), 0, 14, 20)
    for i in range(0, 41): a = math.radians(-210 + i * 6); l = 26 if i % 5 == 0 else 13; r.line(math.cos(a) * 344, math.sin(a) * 344, math.cos(a) * (344 - l), math.sin(a) * (344 - l), 2.4); (r.text(math.cos(a) * 302, math.sin(a) * 302, str(i // 5 * 5), 20) if i % 5 == 0 else None)
    r.tri(0, -330, 18, 26); r.text(-96, -190, "Pzgr. 39", 20); r.text(96, -190, "Sprgr.", 20); r.save("ww2")
    r = Ret(); r.tri(0, 0, 26, 24, False, 3)                      # Soviet articulated sight: chevron, ladders of ranges
    for k in (-1, 1):
        for i in range(1, 7): r.line(k * i * 34, 24 - (18 if i % 2 == 0 else 10), k * i * 34, 24, 2.2); (r.text(k * i * 34, 40, str(i * 4 * 2), 14) if i % 2 == 0 else None)
        r.line(k * 16, 24, k * 214, 24, 1.8)
    r.line(0, 44, 0, 330, 2); r.line(-150, 70, -150, 330, 1.6); r.line(150, 70, 150, 330, 1.6)
    for i in range(1, 11): y = 44 + i * 6 + i * i * 2.2; r.line(-12 if i % 2 else -20, y, 0, y, 2); r.text(-32, y, str(i * 2), 15) if i % 2 == 0 else None; r.line(-162, y + 14, -150, y + 14, 1.6); r.line(150, y + 14, 162, y + 14, 1.6)
    r.text(-150, 52, "ОФ", 17); r.text(0, -34, "БР", 17); r.text(150, 52, "ПУЛ", 17); r.save("soviet")
    r = Ret()                                                     # helicopter sensor
    for k in (-1, 1):
        r.line(k * 20, 0, k * 150, 0, 2.2); r.line(0, k * 20, 0, k * 110, 2.2)
        for q in (-1, 1): r.line(k * 250, q * 190, k * 250, q * 150, 2.4); r.line(k * 250, q * 190, k * 210, q * 190, 2.4)
    for i in range(-3, 4): r.line(i * 40, 232, i * 40, 232 - (14 if i % 3 == 0 else 8), 2)
    r.line(-150, 232, 150, 232, 2); r.save("heli")
    r = Ret(); r.circle(0, 0, 60, 2); r.circle(0, 0, 150, 1.6); r.dot(0, 0, 2.6)      # anti-aircraft: lead rings
    for i in range(12): a = i * math.pi / 6; r.line(math.cos(a) * 150, math.sin(a) * 150, math.cos(a) * 166, math.sin(a) * 166, 2)
    for k in (-1, 1): r.line(k * 60, 0, k * 150, 0, 2); r.line(0, k * 60, 0, k * 150, 2); r.line(k * 14, 0, k * 34, 0, 2); r.line(0, k * 14, 0, k * 34, 2)
    r.save("flak")
    r = Ret()                                                     # naval / periscope: fine cross with thousandths
    r.line(-360, 0, 360, 0, 1.6); r.line(0, -360, 0, 360, 1.6)
    for i in range(-10, 11):
        if i: l = 12 if i % 5 == 0 else 6; r.line(i * 32, -l, i * 32, l, 1.6); r.line(-l, i * 32, l, i * 32, 1.6); (r.text(i * 32, 28, str(abs(i) * 5), 15), r.text(28, i * 32, str(abs(i) * 5), 15)) if i % 5 == 0 else None
    r.save("naval")
    r = Ret()                                                     # targeting pod
    for k in (-1, 1): r.line(k * 30, 0, k * 330, 0, 1.8); r.line(0, k * 30, 0, k * 250, 1.8); r.line(k * 330, -12, k * 330, 12, 2); r.line(-12, k * 250, 12, k * 250, 2)
    for k in (-1, 1):
        for q in (-1, 1): r.line(k * 30, q * 30, k * 30, q * 16, 2.2); r.line(k * 30, q * 30, k * 16, q * 30, 2.2)
    r.save("pod")
    # bearing ring of the periscope, turned by the game
    r = Ret()
    for i in range(180):
        a = math.radians(i * 2 - 90); l = 26 if i % 5 == 0 else 13; r.line(math.cos(a) * 490, math.sin(a) * 490, math.cos(a) * (490 - l), math.sin(a) * (490 - l), 2.2)
    im = Image.fromarray(r.m)
    for i in range(36): t = Image.new("L", (160, 60), 0); ImageDraw.Draw(t).text((80, 30), "%03d" % (i * 10), font=font(38, 600), fill=255, anchor="mm"); t = t.rotate(-i * 10, expand=True, resample=Image.BICUBIC); a = math.radians(i * 10 - 90); x, y = (R / 2 + math.cos(a) * 442) * 2, (R / 2 + math.sin(a) * 442) * 2; im.paste(255, (int(x - t.width / 2), int(y - t.height / 2)), t)
    a = np.asarray(im.resize((R, R), Image.LANCZOS)); o = np.full((R, R, 4), 255, np.uint8); o[..., 3] = a; Image.fromarray(o).save(OUT + "ring.png")
    for n, w in (("mark", 7), ("mark_thin", 3.2)):
        q = 128; yy, xx = np.mgrid[0:q, 0:q] - (q - 1) / 2; a = np.clip((w / 2 + .6 - np.abs(np.hypot(xx, yy) - 52 + w / 2)), 0, 1); o = np.full((q, q, 4), 255, np.uint8); o[..., 3] = (a * 255).astype(np.uint8); Image.fromarray(o).save(OUT + n + ".png")
    # glow of a lamp, cracked glass, dirt on the lens
    g = 128; yy, xx = np.mgrid[0:g, 0:g] - (g - 1) / 2; d = np.hypot(xx, yy) / (g / 2); a = np.clip(np.exp(-d * d * 5) * .8 + np.clip(1 - d / .34, 0, 1) ** .5 * .9, 0, 1) * np.clip((1 - d) * 4, 0, 1); o = np.full((g, g, 4), 255, np.uint8); o[..., 3] = (a * 255).astype(np.uint8); Image.fromarray(o).save(OUT + "glow.png")
    rr = np.random.default_rng(5); m = np.zeros((1728, 3840), np.uint8)
    for cx, cy, n in ((2560, 420, 15), (1150, 1250, 11)):
        pts = []
        for i in range(n):
            a = i * 2 * math.pi / n + rr.uniform(-.15, .15); x, y, L = cx, cy, rr.uniform(260, 900); q = [(x, y)]
            while L > 0: st = rr.uniform(40, 110); a += rr.normal(0, .12); x += math.cos(a) * st; y += math.sin(a) * st; q.append((x, y)); L -= st
            pts.append(q)
            for k in range(len(q) - 1): cv2.line(m, tuple(int(v) for v in q[k]), tuple(int(v) for v in q[k + 1]), int(235 * (1 - k / len(q)) + 20), 3 if k < 3 else 2, cv2.LINE_AA)
        for ring in (1, 2, 3):
            for i in range(n):
                a, b = pts[i], pts[(i + 1) % n]
                if ring < len(a) and ring < len(b) and rr.uniform() < .8: cv2.line(m, tuple(int(v) for v in a[ring]), tuple(int(v) for v in b[ring]), 150, 2, cv2.LINE_AA)
    m = cv2.resize(m, (W, H), interpolation=cv2.INTER_AREA).astype(np.float32) / 255; b = cv2.GaussianBlur(m, (0, 0), 7); o = np.zeros((H, W, 4), np.float32); o[..., :3] = 1; o[..., 3] = np.clip(m * .75 + b * .25, 0, 1); Image.fromarray((o * 255).astype(np.uint8)).save(OUT + "crack.png")
    dn = np.clip(noise(90, 5, 77) * .5 + .1, 0, 1) * .16 + np.clip(noise(5, 2, 78) - 1.9, 0, 1) * .5; o[..., :3] = (.62, .58, .48); o[..., 3] = np.clip(cv2.GaussianBlur(dn, (0, 0), 1.2), 0, 1); Image.fromarray((o * 255).astype(np.uint8)).save(OUT + "dirt.png"); print("reticles")
ALL = dict(sosna=sosna, nato=nato, ww2=ww2, soviet=soviet, peri=peri, mfd_ru=mfd_ru, mfd_en=mfd_en, pult_ru=pult_ru, pult_en=pult_en, bino=bino, reticles=reticles)
if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True); mp = OUT + "optics.json"
    if os.path.exists(mp): META = json.load(open(mp))
    for k in sys.argv[1:] or ALL: ALL[k]()
    json.dump(META, open(mp, "w"), indent=1)
