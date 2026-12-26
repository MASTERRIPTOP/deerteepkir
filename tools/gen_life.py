# -*- coding: utf-8 -*-
"""Everything the body, the gym and the field need besides code: pictures, models, states, drops, recipes, tags and names. python3 gen_life.py [sheet.png]
The pictures are drawn large and then made into sprites the way icons.py makes those of the machines."""
import json, math, os, random, re, sys
import numpy as np
from PIL import Image, ImageDraw

H = os.path.dirname(os.path.abspath(__file__)); RS = os.path.normpath(os.path.join(H, "../src/main/resources")); A = RS + "/assets/monolith_f35b/"; D = RS + "/data/monolith_f35b/"; N = "monolith_f35b:"
S = 256


def put(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); open(p, "w", encoding="utf-8").write(json.dumps(o, ensure_ascii=False, separators=(",", ":")) + "\n")


def sprite(im, n=32, tones=20):
    """A picture of n by n pixels as the game draws its own things: few tones, a dark rim, no half transparent edge."""
    s = max(im.size); q = Image.new("RGBA", (s, s)); q.paste(im, ((s - im.width) // 2, (s - im.height) // 2)); f = np.array(q).astype(np.float32); f[..., :3] *= f[..., 3:] / 255
    ch = [np.asarray(Image.fromarray(f[..., c]).resize((n, n), Image.BOX)) for c in range(4)]; al = ch[3]; rgb = np.stack(ch[:3], -1) * 255 / np.maximum(al, 1)[..., None]
    on = al > 96; thin = al > 52
    nb = np.zeros_like(on, int); P = np.pad(on, 1).astype(int)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1): nb += P[1 + dy:n + 1 + dy, 1 + dx:n + 1 + dx]
    on = on | thin & (nb <= 4)
    P = np.pad(on, 1); edge = on & ~(P[:-2, 1:-1] & P[2:, 1:-1] & P[1:-1, :-2] & P[1:-1, 2:]); low = on & ~P[2:, 1:-1]
    rgb[edge] *= .80; rgb[low] *= .82; rgb = np.clip(rgb, 0, 255).astype(np.uint8)
    flat = Image.fromarray(rgb[on][None]); pal = flat.quantize(tones, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert("RGB")
    o = np.zeros((n, n, 4), np.uint8); o[on, :3] = np.asarray(pal)[0]; o[on, 3] = 255; return Image.fromarray(o)


def rgb(h): return (h >> 16 & 255, h >> 8 & 255, h & 255, 255)
def mul(c, k): return tuple(max(0, min(255, int(round(v * k)))) for v in c[:3]) + (255,)
def mix(a, b, t): return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)
def new(): im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)


def ball(d, cx, cy, rx, ry, c, light=(-.35, -.4)):
    """A round thing lit from the upper left."""
    for i in range(10):
        t = i / 9; k = .62 + .5 * t; r = 1 - .78 * t
        d.ellipse((cx - rx * r + light[0] * rx * t * .9, cy - ry * r + light[1] * ry * t * .9, cx + rx * r + light[0] * rx * t * .9, cy + ry * r + light[1] * ry * t * .9), fill=mul(c, k))


def rod(d, x0, y0, x1, y1, w, c, cap=True):
    """A stick from here to there, lighter along its upper edge."""
    dx, dy = x1 - x0, y1 - y0; l = math.hypot(dx, dy); nx, ny = -dy / l, dx / l
    if ny > 0: nx, ny = -nx, -ny
    for off, k in ((0, .78), (-.18, 1), (-.34, 1.16)):
        ww = w * (1 - abs(off) * 1.6); ox, oy = nx * w * off * -1, ny * w * off * -1
        d.line((x0 - ox, y0 - oy, x1 - ox, y1 - oy), fill=mul(c, k), width=int(ww))
        if cap: d.ellipse((x0 - ox - ww / 2, y0 - oy - ww / 2, x0 - ox + ww / 2, y0 - oy + ww / 2), fill=mul(c, k)); d.ellipse((x1 - ox - ww / 2, y1 - oy - ww / 2, x1 - ox + ww / 2, y1 - oy + ww / 2), fill=mul(c, k))


def box(d, x, y, w, h, dep, c):
    """A box seen a little from above and from the right: front, top, side."""
    d.polygon([(x, y), (x + w, y), (x + w, y + h), (x, y + h)], fill=c)
    d.polygon([(x, y), (x + dep, y - dep * .62), (x + w + dep, y - dep * .62), (x + w, y)], fill=mul(c, 1.22))
    d.polygon([(x + w, y), (x + w + dep, y - dep * .62), (x + w + dep, y + h - dep * .62), (x + w, y + h)], fill=mul(c, .72))


def leaf(d, x0, y0, x1, y1, wid, c):
    """A leaf from its stalk to its tip."""
    dx, dy = x1 - x0, y1 - y0; l = math.hypot(dx, dy); nx, ny = -dy / l * wid, dx / l * wid; mx, my = x0 + dx * .45, y0 + dy * .45
    d.polygon([(x0, y0), (mx + nx, my + ny), (x1, y1), (mx - nx, my - ny)], fill=c)
    up = (mx + nx, my + ny) if ny < 0 else (mx - nx, my - ny)
    d.polygon([(x0, y0), up, (x1, y1), (x0 + dx * .5, y0 + dy * .5)], fill=mul(c, 1.18))
    d.line((x0, y0, x1, y1), fill=mul(c, .72), width=5)


def cross(d, cx, cy, r, c=rgb(0xD8322A)):
    d.rectangle((cx - r, cy - r / 3, cx + r, cy + r / 3), fill=c); d.rectangle((cx - r / 3, cy - r, cx + r / 3, cy + r), fill=c)


# ------------------------------------------------------------------ what a wounded man is treated with
def bandage():
    im, d = new(); c = rgb(0xEFEADC)
    d.polygon([(120, 150), (236, 196), (236, 226), (120, 190)], fill=mul(c, .86)); d.polygon([(120, 150), (236, 196), (236, 204), (120, 160)], fill=mul(c, 1.04))
    d.rounded_rectangle((60, 62, 190, 190), 34, fill=mul(c, .9)); d.ellipse((28, 62, 124, 190), fill=mul(c, .82)); d.rounded_rectangle((76, 62, 190, 118), 30, fill=mul(c, 1.06))
    for i, r in enumerate((46, 34, 22, 10)): d.ellipse((76 - r * .75, 126 - r, 76 + r * .75, 126 + r), outline=mul(c, .62), width=6)
    for x in (112, 138, 164): d.line((x, 70, x, 186), fill=mul(c, .78), width=4)
    return im


def tourniquet():
    im, d = new(); c = rgb(0x2C2E30)
    d.ellipse((34, 58, 214, 222), outline=mul(c, 1.0), width=40); d.arc((34, 58, 214, 222), 190, 330, fill=mul(c, 1.7), width=12)
    d.arc((40, 64, 208, 216), 20, 150, fill=mul(c, .6), width=14)
    rod(d, 70, 96, 196, 54, 22, rgb(0xB8BCC0)); d.rounded_rectangle((150, 60, 206, 112), 10, fill=rgb(0x3A3C40)); d.rounded_rectangle((160, 70, 196, 100), 6, fill=rgb(0xD0342C))
    return im


def splint():
    im, d = new(); w = rgb(0xC89A5C)
    for off in (0, 44):
        d.polygon([(40 + off, 214 - off * .1), (70 + off, 228 - off * .1), (200 + off * .2, 44 + off * .5), (170 + off * .2, 30 + off * .5)], fill=mul(w, 1.0 if off else .86))
        d.line((48 + off, 212 - off * .1, 176 + off * .2, 36 + off * .5), fill=mul(w, 1.2), width=6)
    for t in (.2, .5, .8):
        x, y = 62 + (185 - 62) * t, 216 + (40 - 216) * t
        d.polygon([(x - 34, y - 10), (x + 50, y + 34), (x + 62, y + 12), (x - 22, y - 32)], fill=rgb(0xF0ECE0)); d.line((x - 30, y - 16, x + 54, y + 28), fill=rgb(0xC8C2B2), width=5)
    return im


def medkit(big=False):
    im, d = new(); c = rgb(0x5E6E3A) if not big else rgb(0x4C5A34)
    if big:
        d.arc((70, 14, 186, 150), 180, 360, fill=rgb(0x2E3620), width=18)
        box(d, 26, 92, 170, 126, 40, c); d.polygon([(26, 92), (196, 92), (196, 150), (112, 170), (26, 150)], fill=mul(c, 1.12)); d.rectangle((100, 150, 124, 178), fill=rgb(0x2E3620))
        d.ellipse((60, 84, 162, 164), fill=rgb(0xF2F0E8)); cross(d, 111, 124, 31)
    else:
        box(d, 34, 84, 156, 122, 44, c); d.rectangle((34, 118, 190, 128), fill=mul(c, .7)); d.rectangle((98, 112, 126, 136), fill=rgb(0xC8CCD0))
        d.ellipse((72, 138, 152, 202), fill=rgb(0xF2F0E8)); cross(d, 112, 170, 24)
        d.arc((80, 36, 150, 100), 180, 360, fill=rgb(0x2E3620), width=14)
    return im


def syringe(liquid=None):
    im, d = new(); g = rgb(0xDDE8EE)
    rod(d, 36, 222, 84, 174, 8, rgb(0xB8C0C6))                                           # the needle
    rod(d, 84, 174, 176, 82, 44, g, cap=False)
    if liquid is not None: rod(d, 92, 166, 150, 108, 30, rgb(liquid), cap=False)
    rod(d, 84, 174, 96, 162, 50, rgb(0x9AA4AA), cap=False)
    for t in (.3, .5, .7): x, y = 84 + 92 * t, 174 - 92 * t; d.line((x - 8, y - 22, x + 8, y - 6), fill=rgb(0x6C7880), width=5)
    rod(d, 168, 90, 186, 72, 62, rgb(0x9AA4AA), cap=False)
    rod(d, 180, 78, 214, 44, 14, rgb(0x7C868C)); rod(d, 206, 52, 222, 36, 50, rgb(0x6C767C), cap=False)
    return im


def saline():
    im, d = new(); c = rgb(0xCFE6F2)
    d.rounded_rectangle((62, 30, 194, 176), 30, fill=mul(c, .92)); d.rounded_rectangle((74, 40, 130, 166), 22, fill=mul(c, 1.08)); d.rounded_rectangle((62, 96, 194, 176), 24, fill=rgb(0x9CCCE8)); d.rounded_rectangle((76, 104, 124, 166), 14, fill=rgb(0xB8DCF0))
    d.ellipse((114, 40, 142, 62), fill=(0, 0, 0, 0)); d.rounded_rectangle((92, 82, 164, 122), 6, fill=rgb(0xF4F4F0)); d.rectangle((100, 92, 156, 98), fill=rgb(0x4A8CC8)); d.rectangle((100, 106, 140, 110), fill=rgb(0x9AA4AA))
    d.rectangle((118, 176, 138, 200), fill=rgb(0x9AA4AA)); d.line((128, 200, 128, 226, 150, 240), fill=rgb(0xB8D0DC), width=9)
    return im


# ------------------------------------------------------------------ what grows
def tomato():
    im, d = new(); ball(d, 128, 146, 86, 78, rgb(0xD83A26)); d.ellipse((84, 96, 118, 120), fill=rgb(0xF4907C))
    for a in range(5):
        t = a * 1.2566 - 1.2; leaf(d, 128, 78, 128 + math.cos(t) * 50, 80 + math.sin(t) * 26, 11, rgb(0x4E8A2C))
    rod(d, 128, 78, 136, 40, 12, rgb(0x4E7A2A)); return im


def cucumber():
    im, d = new(); c = rgb(0x4C9A34)
    rod(d, 56, 200, 196, 60, 74, c)
    for t in (.12, .3, .48, .66, .84):
        x, y = 56 + 140 * t, 200 - 140 * t; d.ellipse((x - 20, y - 2, x - 8, y + 8), fill=mul(c, 1.3)); d.ellipse((x + 6, y + 12, x + 16, y + 20), fill=mul(c, .7))
    d.ellipse((188, 44, 212, 66), fill=rgb(0xE8D048)); return im


def cabbage():
    im, d = new(); c = rgb(0x9CCB6A); ball(d, 128, 138, 96, 88, c)
    for a, r in ((200, 74), (250, 80), (300, 70), (340, 84)):
        d.arc((128 - r, 138 - r, 128 + r, 138 + r), a - 50, a + 30, fill=mul(c, .68), width=7)
    d.arc((70, 84, 200, 220), 200, 320, fill=mul(c, 1.25), width=9); leaf(d, 128, 226, 44, 150, 34, mul(c, .78)); leaf(d, 128, 226, 214, 156, 34, mul(c, .7)); return im


def onion():
    im, d = new(); c = rgb(0xD9A441)
    rod(d, 128, 96, 118, 30, 16, rgb(0x6CA83C)); rod(d, 132, 96, 150, 44, 12, rgb(0x5C9834))
    ball(d, 128, 156, 76, 70, c); d.polygon([(104, 100), (152, 100), (138, 70), (118, 70)], fill=mul(c, .9))
    for dx in (-36, -12, 14, 38): d.arc((128 + dx - 60, 90, 128 + dx + 60, 226), 60, 120, fill=mul(c, .72), width=5)
    for dx in (-14, 0, 14): d.line((128 + dx * .6, 222, 128 + dx, 242), fill=rgb(0xE8DCC0), width=5)
    return im


def fibre():
    im, d = new(); c = rgb(0xD8C48C); r = random.Random(4)
    for i in range(26):
        x = 60 + i * 5.2 + r.uniform(-4, 4); d.line((x - 30 + r.uniform(-8, 8), 232, x, 128, x + 26 + r.uniform(-8, 8), 22), fill=mul(c, r.uniform(.72, 1.18)), width=9, joint="curve")
    d.rounded_rectangle((70, 112, 196, 146), 10, fill=rgb(0x8A6A3C)); d.rectangle((70, 118, 196, 124), fill=rgb(0xA88248)); return im


def tea_leaves():
    im, d = new(); c = rgb(0x3E7C34)
    rod(d, 128, 226, 128, 120, 10, rgb(0x5A6E30)); leaf(d, 126, 170, 34, 96, 34, c); leaf(d, 130, 150, 224, 86, 34, mul(c, .9)); leaf(d, 128, 126, 122, 22, 22, mul(c, 1.25)); leaf(d, 128, 200, 200, 196, 20, mul(c, .8)); return im


def grains(c=rgb(0x8A5A34), n=11, tri=True, seed=2, size=30):
    im, d = new(); r = random.Random(seed); pts = []
    for i in range(400):
        x, y = r.uniform(50, 206), r.uniform(84, 206)
        if all((x - a) ** 2 + (y - b) ** 2 > (size * 1.25) ** 2 for a, b in pts) and (x - 128) ** 2 / 90 ** 2 + (y - 150) ** 2 / 66 ** 2 < 1: pts.append((x, y))
        if len(pts) >= n: break
    for x, y in sorted(pts, key=lambda p: p[1]):
        a = r.uniform(0, 6.28); k = r.uniform(.85, 1.15)
        if tri:
            p = [(x + math.cos(a + i * 2.094) * size * k, y + math.sin(a + i * 2.094) * size * k * .8) for i in range(3)]
            d.polygon(p, fill=mul(c, .8 * k)); d.polygon([p[0], p[1], (x, y - 4)], fill=mul(c, 1.15 * k)); d.polygon([p[1], p[2], (x, y - 4)], fill=mul(c, .95 * k))
        else:
            ball(d, x, y, size * k, size * k * .62, mul(c, k))
    return im


def herb():
    im, d = new(); g = rgb(0x5A8A34)
    rod(d, 128, 236, 128, 70, 9, g); rod(d, 128, 150, 80, 92, 7, g); rod(d, 128, 128, 182, 80, 7, g)
    for x, y, t in ((96, 196, -1), (160, 180, 1), (100, 150, -1), (158, 138, 1)): leaf(d, 128, y + 8, x - 22 * (1 if t < 0 else -1), y - 8, 12, mul(g, 1.1))
    for cx, cy in ((128, 56), (76, 80), (186, 68), (106, 44), (154, 36)):
        for a in range(5): t = a * 1.2566; d.ellipse((cx + math.cos(t) * 15 - 11, cy + math.sin(t) * 15 - 11, cx + math.cos(t) * 15 + 11, cy + math.sin(t) * 15 + 11), fill=rgb(0xF2CF2E))
        d.ellipse((cx - 7, cy - 7, cx + 7, cy + 7), fill=rgb(0xD88A1E))
    return im


# ------------------------------------------------------------------ what is cooked
def bowl(top, bits=(), steam=False, mound=0):
    im, d = new(); w = rgb(0x8A5A30)
    d.pieslice((30, 60, 226, 250), 0, 180, fill=mul(w, .82)); d.pieslice((30, 60, 160, 250), 60, 180, fill=mul(w, .98)); d.rounded_rectangle((92, 222, 164, 240), 8, fill=mul(w, .66))
    d.ellipse((30, 116, 226, 196), fill=mul(w, 1.15)); d.ellipse((42, 122, 214, 188), fill=rgb(top))
    if mound: d.ellipse((60, 122 - mound, 196, 180), fill=mul(rgb(top), 1.06))
    r = random.Random(sum(top if isinstance(top, tuple) else (top,)))
    for c, n, size in bits:
        for i in range(n):
            a, q = r.uniform(0, 6.28), r.uniform(0, 1) ** .5; x, y = 128 + math.cos(a) * 70 * q, 152 - mound * .5 * (1 - q) + math.sin(a) * 24 * q
            d.ellipse((x - size, y - size * .7, x + size, y + size * .7), fill=rgb(c)); d.ellipse((x - size * .5, y - size * .6, x + size * .2, y - size * .1), fill=mul(rgb(c), 1.25))
    if steam:
        for x in (96, 132, 166): d.line((x, 100, x - 12, 76, x + 10, 52, x - 4, 28), fill=(240, 240, 240, 255), width=9, joint="curve")
    return im


def bottle(liquid, steam=False, leaves=False):
    im, d = new(); g = rgb(0xD4E4EA)
    d.rounded_rectangle((70, 96, 186, 234), 40, fill=mul(g, .9)); d.rounded_rectangle((104, 44, 152, 110), 10, fill=mul(g, .95)); d.rounded_rectangle((98, 36, 158, 56), 8, fill=rgb(0x9A7A50))
    d.rounded_rectangle((80, 124, 176, 226), 32, fill=rgb(liquid)); d.rounded_rectangle((88, 132, 118, 216), 14, fill=mul(rgb(liquid), 1.28)); d.rounded_rectangle((78, 100, 100, 150), 10, fill=mul(g, 1.12))
    if leaves:
        for x, y in ((112, 206), (140, 198), (156, 212), (126, 216)): d.ellipse((x - 12, y - 7, x + 12, y + 7), fill=rgb(0x35602A))
    if steam:
        for x in (112, 144): d.line((x, 30, x - 10, 14, x + 8, 0), fill=(240, 240, 240, 255), width=9, joint="curve")
    return im


def ration():
    im, d = new(); c = rgb(0x66713E)
    box(d, 30, 96, 164, 116, 46, c); d.rectangle((30, 140, 194, 170), fill=rgb(0xD8D0B0)); d.rectangle((44, 148, 130, 153), fill=rgb(0x3A3C30)); d.rectangle((44, 158, 100, 162), fill=rgb(0x3A3C30))
    p = [(162 + math.cos(-1.5708 + i * .6283) * (16 if i % 2 == 0 else 7), 155 + math.sin(-1.5708 + i * .6283) * (16 if i % 2 == 0 else 7)) for i in range(10)]; d.polygon(p, fill=rgb(0xC8322A)); return im


ITEMS = {
    "bandage": bandage, "tourniquet": tourniquet, "splint": splint, "medkit": medkit, "medbag": lambda: medkit(True), "syringe": syringe,
    "syringe_pain": lambda: syringe(0x4A9BE8), "syringe_adrenaline": lambda: syringe(0xF2B233), "syringe_stim": lambda: syringe(0x4CD05A), "syringe_clot": lambda: syringe(0xD0433A), "saline": saline,
    "tomato": tomato, "cucumber": cucumber, "cabbage": cabbage, "onion": onion, "flax_fibre": fibre, "tea_leaves": tea_leaves, "buckwheat": lambda: grains(), "herb": herb,
    "flax_seeds": lambda: grains(rgb(0x7A4E2A), 9, False, 5, 22), "tea_seeds": lambda: grains(rgb(0x4A3A2A), 7, False, 6, 26), "tomato_seeds": lambda: grains(rgb(0xE6D49A), 10, False, 7, 20),
    "cucumber_seeds": lambda: grains(rgb(0xEFE8D0), 8, False, 8, 24), "cabbage_seeds": lambda: grains(rgb(0x3A332C), 12, False, 9, 16), "herb_seeds": lambda: grains(rgb(0x26221E), 14, False, 10, 13),
    "kasha_raw": lambda: bowl(0x7A5230, ((0x8A5A34, 26, 10), (0x5E3E22, 14, 8))), "kasha": lambda: bowl(0x9A6A3C, ((0xB07E48, 26, 10), (0xF0D060, 3, 14)), True, 22),
    "salad": lambda: bowl(0x6CB04A, ((0xD83A26, 9, 13), (0x4C9A34, 12, 12), (0xF0ECD8, 7, 9), (0x9CCB6A, 10, 14)), False, 16), "borscht": lambda: bowl(0xA8222A, ((0xC83A44, 10, 12), (0xF4F0E8, 2, 22), (0x4C9A34, 6, 6)), True),
    "tea_brew": lambda: bottle(0xB8C890, False, True), "hot_tea": lambda: bottle(0xC8742A, True), "herbal_tea": lambda: bottle(0xD8C040, False, True), "ration": ration,
}


# ------------------------------------------------------------------ plants in the field, sixteen pixels as the game has them
def px(im, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16: im[y, x] = c


def stalks(seed, stage, stem, leafc, top=None, n=5, tall=(4, 7, 11, 14), lean=0, thick=False, bulb=None):
    """Stems side by side: grass-like plants, taller with every stage; `top` is what the last one or two stages carry."""
    r = random.Random(seed * 7 + 1); im = np.zeros((16, 16, 4), np.uint8); xs = [1 + i * (14 / (n - 1)) for i in range(n)]
    for i, x0 in enumerate(xs):
        x = int(round(x0 + r.uniform(-.6, .6))); h = max(2, tall[stage] + r.randint(-1, 1)); bend = r.choice((-1, 0, 0, 1)) if lean == 0 else lean
        for k in range(h):
            xx = x + (bend if k > h * .65 and stage > 1 else 0); c = mul(stem, .78 + .4 * k / max(1, h - 1))
            px(im, xx, 15 - k, c)
            if thick and k < h - 2: px(im, xx + 1, 15 - k, mul(c, .86))
            if k > 1 and k < h - 1 and (k + i) % 3 == 0 and stage > 0: px(im, xx + (1 if (k + i) % 2 else -1), 15 - k, mul(leafc, .9 + .25 * r.random()))
        ty = 15 - h; tx = x + (bend if stage > 1 else 0)
        if top and stage >= top[0]:
            c = top[1] if stage == top[0] else top[2]
            for dx, dy in top[3]: px(im, tx + dx, ty + 1 + dy, mul(c, .88 + .24 * r.random()))
        if bulb and stage == 3: px(im, x, 15, bulb); px(im, x + 1, 15, mul(bulb, .85)); px(im, x, 14, mul(bulb, 1.1))
    return Image.fromarray(im)


def bush(seed, stage, leafc, size=((3, 2), (5, 4), (7, 7), (7, 9)), fruit=None, pale=None, stem=None):
    """A plant that grows wide: a mound of leaves, darker below, with what it bears on it."""
    r = random.Random(seed * 13 + stage); im = np.zeros((16, 16, 4), np.uint8); rx, ry = size[stage]; cy = 15 - ry * .55
    if stem is not None:
        for k in range(int(ry * 1.1) + 1): px(im, 7, 15 - k, mul(stem, .8 + .03 * k)); px(im, 8, 15 - k, mul(stem, .7 + .03 * k))
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / (rx + .5), (y - cy) / (ry * .62 + .5); q = dx * dx + dy * dy
            if q < 1 and (q < .62 or r.random() > .38) and y <= 15:
                lit = 1.18 - .42 * (y - (cy - ry * .6)) / max(1, ry * 1.2) + r.uniform(-.1, .1); c = mul(leafc, lit)
                if pale is not None and stage == 3 and q < .5: c = mul(pale, 1.1 - .3 * dy + r.uniform(-.06, .06))
                im[y, x] = c
    if fruit and stage >= fruit[0]:
        c = fruit[1] if stage == fruit[0] else fruit[2]; got = 0
        for _ in range(60):
            x, y = r.randint(3, 12), r.randint(int(cy - ry * .4), 14)
            if im[y, x, 3] and got < fruit[3]:
                im[y, x] = mul(c, 1.0); got += 1
                if fruit[4] == 2 and stage > fruit[0]: px(im, x, y + 1, mul(c, .8)); px(im, x, y - 1, mul(c, 1.25)); px(im, x, y + 2, mul(c, .65)) if y < 13 else None
                elif fruit[4]: px(im, x + 1, y, mul(c, .8)); px(im, x, y - 1, mul(c, 1.2)) if y > 0 else None
    return Image.fromarray(im)


def crops():
    G = rgb(0x4E9A30)
    out = {}
    for s in range(4):
        out["flax", s] = stalks(1, s, rgb(0x6CA040), rgb(0x7CB048), (2, rgb(0x5A8CE8), rgb(0xC8A050), ((0, -1), (1, -1), (0, -2))), n=6, tall=(4, 8, 12, 13))
        out["buckwheat", s] = stalks(2, s, rgb(0x9A5A40), rgb(0x5E9A38), (2, rgb(0xF4F0E8), rgb(0x8A5A34), ((0, -1), (-1, -1), (1, -1), (0, -2))), n=5, tall=(3, 6, 10, 12))
        out["onion", s] = stalks(3, s, rgb(0x5CA83C), rgb(0x5CA83C), None, n=5, tall=(3, 6, 9, 10), thick=s >= 2, bulb=rgb(0xD9A441))
        out["herb", s] = stalks(4, s, rgb(0x5A8A34), rgb(0x6C9A3C), (2, rgb(0xC8D048), rgb(0xF2CF2E), ((0, -1), (1, -1), (-1, -1), (0, -2), (1, -2))), n=5, tall=(3, 6, 9, 12))
        out["tomato", s] = bush(5, s, rgb(0x3E8A30), fruit=(2, rgb(0x9AC040), rgb(0xD83A26), 5, True), stem=rgb(0x4E7A2A))
        out["cucumber", s] = bush(6, s, rgb(0x4C9A34), size=((3, 2), (5, 3), (7, 5), (7, 6)), fruit=(2, rgb(0xE8D048), rgb(0x1E5E22), 4, 2))
        out["cabbage", s] = bush(7, s, rgb(0x5E9A48), size=((2, 2), (4, 3), (6, 5), (7, 7)), pale=rgb(0xB4DC84))
        out["tea", s] = bush(8, s, rgb(0x2E6A2C), size=((3, 3), (5, 5), (6, 8), (7, 10)), fruit=(3, rgb(0x8CCB50), rgb(0x8CCB50), 9, False), stem=rgb(0x5A4A30))
    return out


# ------------------------------------------------------------------ the gym
def tiles():
    r = random.Random(11); out = {}
    st = np.zeros((16, 16, 3), np.uint8)
    for y in range(16):
        for x in range(16): k = 150 + r.randint(-9, 9) + (14 if y % 4 == 0 else 0) - (16 if y % 4 == 3 else 0); st[y, x] = (k, k + 3, k + 8)
    out["gym_steel"] = Image.fromarray(st)
    pl = np.zeros((16, 16, 3), np.uint8)
    for y in range(16):
        for x in range(16):
            q = math.hypot(x - 7.5, y - 7.5); k = 34 + r.randint(-4, 4) + (26 if 5.5 < q < 6.6 else 0) + (60 if q < 1.6 else 0) + (10 if q < 4 else 0); pl[y, x] = (k, k, k + 3)
    out["gym_plate"] = Image.fromarray(pl)
    bg = np.zeros((16, 16, 3), np.uint8)
    for y in range(16):
        for x in range(16):
            k = 1 + r.uniform(-.06, .06) - .12 * abs(x - 7.5) / 8 - (.22 if y in (3, 12) else 0) + (.1 if x in (5, 6) else 0); bg[y, x] = tuple(int(max(0, min(255, v * k))) for v in (156, 52, 40))
    out["gym_bag"] = Image.fromarray(bg)
    return out


def app_icon():
    """The program on the handheld: a figure on red, in the manner of the others."""
    n = 48; im = Image.new("RGBA", (n * 8, n * 8), (0, 0, 0, 0)); d = ImageDraw.Draw(im); top, bot = (214, 76, 70), (150, 34, 44)
    for y in range(n * 8): d.line((0, y, n * 8, y), fill=tuple(int(top[i] + (bot[i] - top[i]) * y / (n * 8)) for i in range(3)) + (255,))
    mask = Image.new("L", (n * 8, n * 8), 0); ImageDraw.Draw(mask).rounded_rectangle((8, 8, n * 8 - 8, n * 8 - 8), 80, fill=255); im.putalpha(mask); d = ImageDraw.Draw(im); w = (250, 246, 236, 255)
    d.ellipse((160, 52, 224, 116), fill=w); d.rounded_rectangle((140, 128, 244, 246), 22, fill=w); d.rounded_rectangle((98, 130, 128, 240), 14, fill=w); d.rounded_rectangle((256, 130, 286, 240), 14, fill=w)
    d.rounded_rectangle((144, 250, 186, 340), 14, fill=w); d.rounded_rectangle((198, 250, 240, 340), 14, fill=w)
    cross(d, 192, 186, 34, (214, 60, 56, 255))
    return im.resize((n, n), Image.LANCZOS)


# ------------------------------------------------------------------ files
def item_flat(n): put(A + "models/item/%s.json" % n, {"parent": "minecraft:item/generated", "textures": {"layer0": N + "item/" + n}}); put(A + "items/%s.json" % n, {"model": {"type": "minecraft:model", "model": N + "item/" + n}})


CROPS = ["flax", "tea", "buckwheat", "tomato", "cucumber", "cabbage", "onion", "herb"]; SELF = {"buckwheat": "buckwheat", "onion": "onion"}
YIELD = {"flax": "flax_fibre", "tea": "tea_leaves", "buckwheat": "buckwheat", "tomato": "tomato", "cucumber": "cucumber", "cabbage": "cabbage", "onion": "onion", "herb": "herb"}
CROSS = {"tomato", "cucumber", "cabbage", "tea"}; MANY = {"tomato": 3, "cucumber": 3, "tea": 2, "herb": 2, "flax": 2}


def write_models():
    for c in CROPS:
        for s in range(4): put(A + "models/block/%s_stage%d.json" % (c, s), {"parent": "minecraft:block/" + ("cross" if c in CROSS else "crop"), "textures": {("cross" if c in CROSS else "crop"): N + "block/%s_stage%d" % (c, s)}})
        put(A + "blockstates/%s.json" % c, {"variants": {"age=%d" % a: {"model": N + "block/%s_stage%d" % (c, (0, 0, 1, 1, 2, 2, 2, 3)[a])} for a in range(8)}})
    T = {"s": N + "block/gym_steel", "p": N + "block/gym_plate", "b": N + "block/gym_bag", "particle": N + "block/gym_steel"}
    def el(a, b, t, **k): return {"from": a, "to": b, "faces": {f: {"texture": "#" + t, "uv": [0, 0, min(16, max(1, abs(b[0 if f in "northsouthupdown" else 2] - a[0 if f in "northsouthupdown" else 2]))), min(16, max(1, abs(b[1] - a[1]) if f not in ("up", "down") else abs(b[2] - a[2])))]} for f in ("north", "south", "east", "west", "up", "down")}, **k}
    put(A + "models/block/pullup_bar.json", {"parent": "minecraft:block/block", "textures": T, "elements": [el([0, 13, 7], [16, 15, 9], "s"), el([0, 12, 6.5], [1, 16, 9.5], "p"), el([15, 12, 6.5], [16, 16, 9.5], "p")]})
    put(A + "models/block/barbell.json", {"parent": "minecraft:block/block", "textures": T, "elements": [
        el([3, 0, 6], [4.5, 12, 10], "s"), el([11.5, 0, 6], [13, 12, 10], "s"), el([2.5, 0, 5], [5, 1, 11], "p"), el([11, 0, 5], [13.5, 1, 11], "p"), el([0, 12, 7.25], [16, 13.5, 8.75], "s"),
        el([0.2, 8.5, 4], [1.6, 16, 12], "p"), el([1.6, 9.5, 5], [2.6, 15, 11], "p"), el([14.4, 8.5, 4], [15.8, 16, 12], "p"), el([13.4, 9.5, 5], [14.4, 15, 11], "p")]})
    put(A + "models/block/punching_bag.json", {"parent": "minecraft:block/block", "textures": T, "elements": [el([7.5, 13, 7.5], [8.5, 16, 8.5], "s"), el([4.5, 1, 4.5], [11.5, 13, 11.5], "b"), el([5.5, 0, 5.5], [10.5, 1, 10.5], "b"), el([5.5, 13, 5.5], [10.5, 13.6, 10.5], "p")]})
    for g in ("pullup_bar", "barbell", "punching_bag"):
        put(A + "blockstates/%s.json" % g, {"variants": {"facing=%s" % f: ({"model": N + "block/" + g, "y": y} if y else {"model": N + "block/" + g}) for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        put(A + "items/%s.json" % g, {"model": {"type": "minecraft:model", "model": N + "block/" + g}})
        put(D + "loot_table/blocks/%s.json" % g, {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": N + g}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def write_loot():
    for c in CROPS:
        seed = SELF.get(c, c + "_seeds"); y = YIELD[c]; ripe = [{"condition": "minecraft:block_state_property", "block": N + c, "properties": {"age": "7"}}]
        bonus = {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:binomial_with_bonus_count", "parameters": {"extra": 3, "probability": 0.5714286}}
        if c in SELF: pools = [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": N + y}]}, {"rolls": 1, "bonus_rolls": 0, "conditions": ripe, "entries": [{"type": "minecraft:item", "name": N + y, "functions": [bonus]}]}]
        else:
            crop = {"type": "minecraft:item", "name": N + y, "conditions": ripe}
            if c in MANY: crop["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": MANY[c]}, "add": False}]
            pools = [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [crop, {"type": "minecraft:item", "name": N + seed}]}]}, {"rolls": 1, "bonus_rolls": 0, "conditions": ripe, "entries": [{"type": "minecraft:item", "name": N + seed, "functions": [bonus]}]}]
        put(D + "loot_table/blocks/%s.json" % c, {"type": "minecraft:block", "functions": [{"function": "minecraft:explosion_decay"}], "pools": pools})
    put(RS + "/data/minecraft/tags/block/crops.json", {"replace": False, "values": [N + c for c in CROPS]})


def write_recipes():
    q = lambda s: s if ":" in s or s.startswith("#") else N + s
    def less(name, out, count, *ing, cat="misc"): put(D + "recipe/%s.json" % name, {"type": "minecraft:crafting_shapeless", "category": cat, "ingredients": [q(i) for i in ing], "result": {"id": N + out, "count": count}})
    def shaped(name, out, count, pat, /, **k): put(D + "recipe/%s.json" % name, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pat, "key": {a: q(v) for a, v in k.items()}, "result": {"id": N + out, "count": count}})
    def cook(src, out):
        for kind, t in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)): put(D + "recipe/%s_from_%s.json" % (out, kind), {"type": "minecraft:" + kind, "category": "food", "ingredient": N + src, "result": {"id": N + out}, "experience": 0.15, "cookingtime": t})
    less("bandage", "bandage", 2, "flax_fibre", "flax_fibre", "flax_fibre"); less("bandage_from_wool", "bandage", 1, "#minecraft:wool", "minecraft:string")
    less("tourniquet", "tourniquet", 1, "minecraft:leather", "minecraft:stick", "minecraft:string"); less("splint", "splint", 2, "minecraft:stick", "minecraft:stick", "minecraft:string"); less("splint_from_flax", "splint", 2, "minecraft:stick", "minecraft:stick", "flax_fibre")
    shaped("syringe", "syringe", 2, ["n", "g", "n"], n="minecraft:iron_nugget", g="minecraft:glass_pane")
    less("syringe_pain", "syringe_pain", 1, "syringe", "herb", "herb"); less("syringe_adrenaline", "syringe_adrenaline", 1, "syringe", "herb", "minecraft:redstone", "minecraft:glowstone_dust")
    less("syringe_stim", "syringe_stim", 1, "syringe", "tea_leaves", "minecraft:sugar", "minecraft:redstone"); less("syringe_clot", "syringe_clot", 1, "syringe", "herb", "minecraft:bone_meal")
    less("saline", "saline", 1, "minecraft:glass_bottle", "minecraft:sugar", "minecraft:iron_nugget", "minecraft:kelp")
    less("medkit", "medkit", 1, "bandage", "bandage", "tourniquet", "splint", "syringe_pain", "minecraft:leather"); less("medbag", "medbag", 1, "medkit", "medkit", "saline", "syringe_adrenaline", "minecraft:leather", "minecraft:leather")
    shaped("pullup_bar", "pullup_bar", 1, ["iii", "s s", "s s"], i="minecraft:iron_ingot", s="minecraft:stick"); shaped("barbell", "barbell", 1, ["bib", "s s"], b="minecraft:iron_block", i="minecraft:iron_ingot", s="minecraft:stick")
    shaped("punching_bag", "punching_bag", 1, ["s", "l", "w"], s="minecraft:string", l="minecraft:leather", w="#minecraft:wool")
    less("tea_brew", "tea_brew", 1, "tea_leaves", "tea_leaves", "minecraft:glass_bottle", cat="misc"); cook("tea_brew", "hot_tea"); less("herbal_tea", "herbal_tea", 1, "herb", "herb", "minecraft:glass_bottle")
    less("kasha_raw", "kasha_raw", 1, "buckwheat", "buckwheat", "buckwheat", "minecraft:bowl"); cook("kasha_raw", "kasha")
    less("salad", "salad", 1, "tomato", "cucumber", "onion", "minecraft:bowl"); less("borscht", "borscht", 1, "minecraft:beetroot", "cabbage", "minecraft:potato", "onion", "minecraft:bowl")
    less("ration", "ration", 2, "minecraft:bread", "minecraft:cooked_beef", "buckwheat", "onion", "minecraft:paper")
    for c in ("tomato", "cucumber", "cabbage"): less(c + "_seeds", c + "_seeds", 2, c)


LANG = """
itemGroup.monolith_f35b.life|MONOLITH: жизнь|MONOLITH: life
item.monolith_f35b.bandage|Бинт|Bandage
item.monolith_f35b.bandage.tip|Закрывает лёгкую или среднюю рану, сильную делает средней. Под жгутом закрывает любую.|Closes a light or medium wound and makes a heavy one medium. Under a strap it closes any.
item.monolith_f35b.tourniquet|Жгут|Tourniquet
item.monolith_f35b.tourniquet.tip|Сразу останавливает кровь на руке или ноге. Потом перевяжи: через 4 минуты начнёт болеть.|Stops the bleeding of an arm or a leg at once. Dress the wound afterwards: after 4 minutes it starts to hurt.
item.monolith_f35b.splint|Шина|Splint
item.monolith_f35b.splint.tip|Фиксирует перелом: можно ходить и держать оружие, кость срастётся за 4 минуты.|Sets a fracture: you can walk and hold a weapon, the bone knits in 4 minutes.
item.monolith_f35b.medkit|Аптечка|First aid kit
item.monolith_f35b.medkit.tip|Останавливает всю кровь, шинирует переломы, лечит. Поднимает раненого. Хватает на 5 раз.|Stops all bleeding, sets fractures, heals. Gets a downed man up. Five uses.
item.monolith_f35b.medbag|Сумка медика|Medic's bag
item.monolith_f35b.medbag.tip|Как аптечка, только быстрее и лечит сильнее. Хватает на 12 раз.|Like the kit, only faster, and it heals more. Twelve uses.
item.monolith_f35b.syringe|Пустой шприц|Empty syringe
item.monolith_f35b.syringe_pain|Шприц: обезболивающее|Syringe: painkiller
item.monolith_f35b.syringe_pain.tip|3 минуты боль не мешает: руки не дрожат, шаг ровный.|For 3 minutes pain does not get in the way: steady hands, an even step.
item.monolith_f35b.syringe_adrenaline|Шприц: адреналин|Syringe: adrenaline
item.monolith_f35b.syringe_adrenaline.tip|Поднимает раненого, и самого себя тоже. Здоровому даёт 45 секунд бега почти без усталости, потом минуту дыхание возвращается вдвое медленнее.|Gets a downed man up, yourself included. A sound man runs 45 seconds almost without tiring; for a minute after that breath comes back half as fast.
item.monolith_f35b.syringe_stim|Шприц: стимулятор|Syringe: stimulant
item.monolith_f35b.syringe_stim.tip|Минута без усталости и шаг быстрее. Потом очень хочется есть.|A minute without tiring and a quicker step. Then you are very hungry.
item.monolith_f35b.syringe_clot|Шприц: кровоостанавливающее|Syringe: clotting agent
item.monolith_f35b.syringe_clot.tip|Каждая рана кровит на ступень слабее, и минуту раны закрываются вчетверо быстрее. Для груди и головы, куда жгут не наложить.|Every wound bleeds a step less, and for a minute wounds close four times as fast. For the chest and the head, where no strap goes.
item.monolith_f35b.saline|Капельница: физраствор|Saline drip
item.monolith_f35b.saline.tip|Возвращает треть крови за полминуты.|Gives back a third of the blood in half a minute.
life.monolith_f35b.tip_lying|Работает и когда лежишь раненый|Works when you lie wounded, too
block.monolith_f35b.flax|Лён|Flax
block.monolith_f35b.tea|Чайный куст|Tea bush
block.monolith_f35b.buckwheat|Гречиха|Buckwheat
block.monolith_f35b.tomato|Помидоры|Tomato plant
block.monolith_f35b.cucumber|Огурцы|Cucumber plant
block.monolith_f35b.cabbage|Капуста|Cabbage
block.monolith_f35b.onion|Лук|Onion
block.monolith_f35b.herb|Зверобой|St John's wort
item.monolith_f35b.flax_seeds|Семена льна|Flax seeds
item.monolith_f35b.flax_fibre|Льняное волокно|Flax fibre
item.monolith_f35b.tea_seeds|Семена чая|Tea seeds
item.monolith_f35b.tea_leaves|Чайный лист|Tea leaves
item.monolith_f35b.buckwheat|Гречка|Buckwheat
item.monolith_f35b.tomato_seeds|Семена помидора|Tomato seeds
item.monolith_f35b.tomato|Помидор|Tomato
item.monolith_f35b.tomato.tip|Немного освежает в жару.|Cools you a little in the heat.
item.monolith_f35b.cucumber_seeds|Семена огурца|Cucumber seeds
item.monolith_f35b.cucumber|Огурец|Cucumber
item.monolith_f35b.cucumber.tip|Немного освежает в жару.|Cools you a little in the heat.
item.monolith_f35b.cabbage_seeds|Семена капусты|Cabbage seeds
item.monolith_f35b.cabbage|Капуста|Cabbage
item.monolith_f35b.cabbage.tip|Не боится холода: растёт весной и осенью. Идёт в борщ.|Not afraid of the cold: grows in spring and autumn. Goes into borscht.
item.monolith_f35b.onion|Лук|Onion
item.monolith_f35b.herb_seeds|Семена зверобоя|St John's wort seeds
item.monolith_f35b.herb|Зверобой|St John's wort
item.monolith_f35b.tea_brew|Холодный чай|Cold tea
item.monolith_f35b.kasha_raw|Гречка в миске|Bowl of buckwheat
item.monolith_f35b.hot_tea|Горячий чай|Hot tea
item.monolith_f35b.hot_tea.tip|Греет 3 минуты и сушит одежду.|Warms you for 3 minutes and dries your clothes.
item.monolith_f35b.herbal_tea|Настой зверобоя|St John's wort infusion
item.monolith_f35b.herbal_tea.tip|Снимает боль и понемногу лечит.|Eases pain and heals a little.
item.monolith_f35b.kasha|Гречневая каша|Buckwheat porridge
item.monolith_f35b.kasha.tip|10 минут тренировка даёт в полтора раза больше.|For 10 minutes training gives half as much again.
item.monolith_f35b.salad|Салат|Salad
item.monolith_f35b.salad.tip|Освежает на 2 минуты.|Cools you for 2 minutes.
item.monolith_f35b.borscht|Борщ|Borscht
item.monolith_f35b.borscht.tip|Греет 4 минуты, и 5 минут тренировка даёт в полтора раза больше.|Warms you for 4 minutes, and for 5 minutes training gives half as much again.
item.monolith_f35b.ration|Сухпаёк|Field ration
item.monolith_f35b.ration.tip|Сытно. 10 минут тренировка даёт в полтора раза больше.|Filling. For 10 minutes training gives half as much again.
block.monolith_f35b.pullup_bar|Турник|Pull-up bar
block.monolith_f35b.barbell|Штанга|Barbell
block.monolith_f35b.punching_bag|Боксёрская груша|Punching bag
life.monolith_f35b.fell|%s ранен и лежит. Его ещё можно поднять.|%s is down and can still be got up.
life.monolith_f35b.fainted|%s потерял сознание от потери крови.|%s has fainted from loss of blood.
life.monolith_f35b.rose|%s снова на ногах.|%s is back on his feet.
life.monolith_f35b.stop_blood|Сначала останови ему кровь: бинт или жгут|Stop his bleeding first: a bandage or a strap
life.monolith_f35b.helping|Поднимаешь %s: %s%%|Getting %s up: %s%%
life.monolith_f35b.treating|Лечишь %s: %s%%|Treating %s: %s%%
life.monolith_f35b.treated_by|%s помогает тебе: %s%%|%s is helping you: %s%%
life.monolith_f35b.no_need_bandage|Перевязывать нечего|Nothing to dress
life.monolith_f35b.no_need_tourniquet|Жгут накладывают на руку или ногу, которая кровит|A strap goes on an arm or a leg that bleeds
life.monolith_f35b.no_need_splint|Переломов без шины нет|No fracture without a splint
life.monolith_f35b.no_need_medkit|Лечить нечего|Nothing to treat
life.monolith_f35b.no_need_medbag|Лечить нечего|Nothing to treat
life.monolith_f35b.no_need_self|Лёжа это не достать: нужен кто-то рядом|You cannot reach that lying down: somebody has to help
life.monolith_f35b.no_need_syringe_pain|Не болит, или обезболивающее ещё действует|No pain, or the painkiller still works
life.monolith_f35b.no_need_syringe_adrenaline|Адреналин ещё действует|The adrenaline still works
life.monolith_f35b.no_need_syringe_stim|Стимулятор ещё действует|The stimulant still works
life.monolith_f35b.no_need_syringe_clot|Кровь не идёт, или средство ещё действует|Nothing bleeds, or the agent still works
life.monolith_f35b.no_need_saline|Крови хватает, или капельница уже стоит|There is blood enough, or a drip is already running
life.monolith_f35b.done_bandage|Перевязано|Dressed
life.monolith_f35b.done_tourniquet|Жгут наложен. Теперь перевяжи рану|The strap is on. Now dress the wound
life.monolith_f35b.done_splint|Шина наложена|The splint is on
life.monolith_f35b.done_medkit|Раны обработаны|The wounds are seen to
life.monolith_f35b.done_medbag|Раны обработаны|The wounds are seen to
life.monolith_f35b.done_syringe_pain|Боль уходит|The pain is going
life.monolith_f35b.done_syringe_adrenaline|Адреналин!|Adrenaline!
life.monolith_f35b.done_syringe_stim|Стимулятор действует|The stimulant is working
life.monolith_f35b.done_syringe_clot|Кровь сворачивается быстрее|The blood clots faster
life.monolith_f35b.done_saline|Капельница поставлена|The drip is running
life.monolith_f35b.dragging|Тащишь %s. Присядь ещё раз, чтобы отпустить|Dragging %s. Sneak once more to let go
life.monolith_f35b.dragged|%s тащит тебя|%s is dragging you
life.monolith_f35b.dropped|Отпустил|Let go
life.monolith_f35b.closed|Рана закрылась сама|A wound has closed by itself
life.monolith_f35b.knit|Кость срослась|The bone has knit
life.monolith_f35b.strap_hurts|Жгут давит уже 4 минуты: перевяжи рану|The strap has been on for 4 minutes: dress the wound
life.monolith_f35b.climate_cold1|Зябко|Chilly
life.monolith_f35b.climate_cold2|Холодно: руки и ноги слушаются хуже|Cold: hands and legs obey worse
life.monolith_f35b.climate_cold3|Ты замерзаешь! К огню или под крышу|You are freezing! To a fire or under a roof
life.monolith_f35b.climate_hot1|Жарко|Hot
life.monolith_f35b.climate_hot2|Перегрев: ищи тень или воду|Overheating: find shade or water
life.monolith_f35b.climate_hot3|Тепловой удар! В тень, в воду|Heat stroke! Into the shade, into water
life.monolith_f35b.gym_tired|Дыхание сбито: передохни|Out of breath: rest a moment
life.monolith_f35b.gym_hurt|С переломом не потренируешься|No training on a broken bone
life.monolith_f35b.gym_rep|Повторов: %s   Сила: уровень %s, до следующего %s%%, мышцы устали на %s%%|Reps: %s   Strength: level %s, %s%% to the next, muscles %s%% tired
life.monolith_f35b.season_spring|Пришла весна: снег сходит, пора сеять.|Spring has come: the snow is going, time to sow.
life.monolith_f35b.season_summer|Наступило лето: дни длинные, всё растёт.|Summer is here: long days, everything grows.
life.monolith_f35b.season_autumn|Осень: листья желтеют, дни короче. Убирай урожай.|Autumn: the leaves turn, the days grow short. Bring in the harvest.
life.monolith_f35b.season_winter|Зима: мороз, снег и долгие ночи. Одевайся теплее.|Winter: frost, snow and long nights. Dress warmly.
life.monolith_f35b.name_spring|весна|spring
life.monolith_f35b.name_summer|лето|summer
life.monolith_f35b.name_autumn|осень|autumn
life.monolith_f35b.name_winter|зима|winter
life.monolith_f35b.cmd_nobody|Такого игрока сейчас нет на сервере|No such player is on the server now
life.monolith_f35b.cmd_healed|%s здоров|%s is well
life.monolith_f35b.cmd_status|Кровь %s%%, боль %s, дыхание %s из %s. Воздух %s°, ощущается как %s°. Сила %s, выносливость %s, ловкость %s, закалка %s|Blood %s%%, pain %s, breath %s of %s. Air %s°, feels like %s°. Strength %s, stamina %s, agility %s, hardiness %s
life.monolith_f35b.cmd_no_seasons|Времена года выключены|The seasons are switched off
life.monolith_f35b.cmd_season|Сейчас %s, день %s из %s. Светло %s мин, темно %s мин|It is %s, day %s of %s. %s min of light, %s min of dark
life.monolith_f35b.cmd_bad_season|Времена года: spring, summer, autumn, winter|Seasons: spring, summer, autumn, winter
life.monolith_f35b.cmd_season_set|Теперь %s, день %s|Now it is %s, day %s
life.monolith_f35b.cmd_bad_stat|Что менять: strength, stamina, agility, hardy|What to set: strength, stamina, agility, hardy
life.monolith_f35b.cmd_level|%s: %s = %s|%s: %s = %s
life.monolith_f35b.cmd_reloaded|Правила тела и года прочитаны из monolith/life.json|The rules of the body and the year have been read from monolith/life.json
"""


def write_lang():
    L = [l.split("|") for l in LANG.strip().split("\n")]
    for f, col in (("ru_ru.json", 1), ("en_us.json", 2)):
        p = A + "lang/" + f; s = open(p, encoding="utf-8").read()
        for t in L:
            k, v = t[0], json.dumps(t[col], ensure_ascii=False); m = re.search(r'^(\s*)"%s":\s*"(?:[^"\\]|\\.)*"' % re.escape(k), s, re.M)
            if m: s = s[:m.start()] + '%s"%s": %s' % (m.group(1), k, v) + s[m.end():]
            else: i = s.rstrip().rindex("}"); s = s[:i].rstrip() + ',\n  "%s": %s }\n' % (k, v)
        json.loads(s); open(p, "w", encoding="utf-8").write(s)


if __name__ == "__main__":
    made = {}
    for n, f in ITEMS.items(): im = sprite(f()); im.save(A + "textures/item/%s.png" % n); item_flat(n); made["item " + n] = im
    for (c, s), im in crops().items(): im.save(A + "textures/block/%s_stage%d.png" % (c, s)); made["%s %d" % (c, s)] = im
    for n, im in tiles().items(): im.save(A + "textures/block/%s.png" % n); made[n] = im
    app_icon().save(A + "textures/os/icon/body.png"); made["app"] = app_icon()
    write_models(); write_loot(); write_recipes(); write_lang()
    if len(sys.argv) > 1:
        k = 6; cols = 11; names = list(made); sheet = Image.new("RGBA", (cols * 200, ((len(names) + cols - 1) // cols) * 200), (58, 68, 78, 255))
        for i, n in enumerate(names):
            im = made[n].convert("RGBA"); z = 192 // im.width; b = im.resize((im.width * z, im.height * z), Image.NEAREST); sheet.paste(b, (i % cols * 200 + 4, i // cols * 200 + 4), b)
        sheet.convert("RGB").save(sys.argv[1])
    print(len(made), "pictures")
