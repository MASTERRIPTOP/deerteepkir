# -*- coding: utf-8 -*-
"""What one holds in one's hands, as solid things: bandage, syringe, wrench, canister, charge... In the bag they stay the pictures they were.   python3 gen_hands.py
Sixteenths of a block, twice as fine as the body: a hand is 8 wide here. The grip is where the fist is; up is up, forward (away from the eyes) is a smaller z, and what has to be read lies on the far side of z."""
import json, os, random
import numpy as np
from PIL import Image

H = os.path.dirname(os.path.abspath(__file__)); A = os.path.normpath(os.path.join(H, "../src/main/resources/assets/monolith_f35b")) + "/"; N = "monolith_f35b:"
MAT = dict(cloth=0xE9E4D6, clothD=0xC9C2B0, card=0xA98A5C, black=0x1E2023, rubber=0x26272A, rubberL=0x383A3E, dark=0x33373C, steel=0x9AA2AA, steelL=0xC4CAD0, steelD=0x5E666E, red=0xC0302A, redL=0xDA4A3C, redD=0x7E1E1E, white=0xF1F1EC,
           olive=0x56673A, oliveD=0x3D4A2A, oliveL=0x6D8048, khaki=0x8E8A5E, tan=0xA3885A, wood=0x9A6436, woodD=0x6E4524, ice=0xBFE0F0, iceL=0xE2F4FC, cyan=0x46E0E8, blue=0x2E5DB8, blueL=0x4C9BEA, amber=0xF0A030, green=0x3CB454, greenL=0x6CDC7C, yellow=0xE8B820,
           yellowD=0xB88A14, gold=0xD8B048, bronze=0xA87838, navy=0x22304A, screen=0x123A3A, led=0xFF4436, ledG=0x4CF08A, pink=0xD84848, soup=0xB42434, cream=0xF6EBD8, porridge=0xC49A58, porridgeD=0x7A5230, leaf=0x7CB84C, tomato=0xD8402C, tea=0xD8741C, herbs=0xD8C038, brew=0xB8D88C,
           canG=0x868C8E, canB=0x2A2C2F, canR=0xC23426, canN=0x3A8E46, canK=0x2A5CB4, grey=0x7D8786, orange=0xE07A28, glassB=0x86B4C2)
KEYS = list(MAT); assert len(KEYS) <= 64


def atlas():
    rnd = np.random.default_rng(7); a = np.zeros((64, 64, 4), np.uint8); a[..., 3] = 255
    for i, k in enumerate(KEYS):
        c = np.array([MAT[k] >> 16 & 255, MAT[k] >> 8 & 255, MAT[k] & 255], float); x, y = i % 8 * 8, i // 8 * 8; glow = k in ("cyan", "led", "ledG", "iceL")
        n = rnd.normal(0, 0.0 if glow else 0.035, (8, 8)); n = np.round(n / 0.03) * 0.03; f = 1 + n; f[0] *= 1.10; f[:, 0] *= 1.05; f[7] *= 0.86; f[:, 7] *= 0.92
        a[y:y + 8, x:x + 8, :3] = np.clip(c[None, None] * f[..., None], 0, 255)
    Image.fromarray(a).save(A + "textures/item/hand.png")


class Thing:
    def __init__(self, grip=(8, 8, 8), size=.5, out=1.5): self.e = []; self.grip = grip; self.size = size; self.out = out      # out: 1.5 a handle through the fist, less than nothing: held in the fingers before it
    def box(self, x0, y0, z0, x1, y1, z1, m, rot=None):
        a = [min(x0, x1), min(y0, y1), min(z0, z1)]; b = [max(x0, x1), max(y0, y1), max(z0, z1)]
        for v in a + b: assert -16 <= v <= 32, (a, b)
        i = KEYS.index(m); u, v = i % 8 * 2, i // 8 * 2; f = {}; s = [b[k] - a[k] for k in range(3)]
        for n, w, h in (("north", s[0], s[1]), ("south", s[0], s[1]), ("east", s[2], s[1]), ("west", s[2], s[1]), ("up", s[0], s[2]), ("down", s[0], s[2])):
            if w < .02 or h < .02: continue
            pw, ph = max(1, min(8, round(w))), max(1, min(8, round(h))); ox, oy = 0 if pw >= 7 else (len(self.e) * 3) % (9 - pw), 0
            f[n] = {"uv": [u + ox / 4, v + oy / 4, u + (ox + pw) / 4, v + ph / 4], "texture": "#0"}
        q = {"from": [round(t, 3) for t in a], "to": [round(t, 3) for t in b], "faces": f}
        if rot: q["rotation"] = {"origin": [round(t, 3) for t in rot[2]], "axis": rot[0], "angle": rot[1]}
        self.e.append(q); return self
    def cyl(self, axis, c0, c1, r, lo, hi, m, turn=0):
        """Round enough: a square one and the same turned by an eighth."""
        k = r * .924; w = r * .383
        def put(p, q, ang):
            if axis == "x": self.box(lo, c0 - p, c1 - q, hi, c0 + p, c1 + q, m, ("x", ang, (8, c0, c1)) if ang else None)
            elif axis == "y": self.box(c0 - p, lo, c1 - q, c0 + p, hi, c1 + q, m, ("y", ang, (c0, 8, c1)) if ang else None)
            else: self.box(c0 - p, c1 - q, lo, c0 + p, c1 + q, hi, m, ("z", ang, (c0, c1, 8)) if ang else None)
        if r < 1.1: put(r * .8, r * .8, 0); return self
        put(k, w, 0); put(w, k, 0); put(k, w, 45); put(w, k, 45); return self
    def ring(self, axis, c0, c1, r, t, lo, hi, m):
        w = r * .414
        for ang in (0, 45):
            for p, q in (((-w, r - t), (w, r)), ((-w, -r), (w, -r + t)), ((r - t, -w), (r, w)), ((-r, -w), (-r + t, w))):
                a0, b0, a1, b1 = c0 + p[0], c1 + p[1], c0 + q[0], c1 + q[1]
                if axis == "x": self.box(lo, a0, b0, hi, a1, b1, m, ("x", ang, (8, c0, c1)) if ang else None)
                elif axis == "y": self.box(a0, lo, b0, a1, hi, b1, m, ("y", ang, (c0, 8, c1)) if ang else None)
                else: self.box(a0, b0, lo, a1, b1, hi, m, ("z", ang, (c0, c1, 8)) if ang else None)
        return self
    def cross(self, x, y, z, s):
        """The sign of the medicine on both sides, z being half the depth."""
        for f in (-1, 1):
            q = 8 + f * z; self.box(x - s, y - s, q, x + s, y + s, q + f * .15, "white"); self.box(x - s * .3, y - s * .75, q, x + s * .3, y + s * .75, q + f * .28, "red"); self.box(x - s * .75, y - s * .3, q, x + s * .75, y + s * .3, q + f * .28, "red")
        return self
    def write(self, name, first=None):
        s = self.size; g = self.grip; t = [round(v, 3) for v in (0 - s * (g[0] - 8), -2 - s * (g[1] - 8), self.out - s * (g[2] - 8))]; f = first or getattr(self, "first", None) or {}; fs = f.get("scale", .5); ft = f.get("move", (0, 2.4, 0)); fr = f.get("turn", (4, -24, 4)); ft = (ft[0], ft[1] + max(0, 5 - ft[1] - fs * (max(e["to"][1] for e in self.e) - g[1])), ft[2])          # what hangs from its handle is lifted, or one would see the handle alone
        third = {"rotation": [0, 0, 0], "translation": t, "scale": [s] * 3}; one = {"rotation": list(fr), "translation": [round(v, 3) for v in (ft[0] - fs * (g[0] - 8), ft[1] - fs * (g[1] - 8), ft[2] - fs * (g[2] - 8))], "scale": [fs] * 3}
        d = {"textures": {"0": N + "item/hand", "particle": N + "item/hand"}, "elements": self.e, "display": {"thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": one, "firstperson_lefthand": one}}
        os.makedirs(A + "models/item/hand", exist_ok=True); json.dump(d, open(A + "models/item/hand/" + name + ".json", "w"), separators=(",", ":")); DONE[name] = len(self.e)


DONE = {}


def things():
    T = {}
    # ---- the medicine
    t = T["bandage"] = Thing(size=.62, out=-2.2); t.cyl("x", 8, 8, 4, 5.4, 10.6, "cloth").cyl("x", 8, 8, 1.5, 5.2, 10.8, "card").box(5.7, 1.5, 4.0, 10.3, 8, 4.5, "clothD")
    t = T["tourniquet"] = Thing((8, 3.2, 8), out=-1); t.ring("x", 8, 8, 5.4, 1, 6.4, 9.6, "black").box(6, 12.9, 3.6, 10, 14.2, 12.4, "dark").box(6.2, 14.2, 6.4, 9.8, 15, 9.6, "red").box(5.9, 2, 6.4, 10.1, 3.6, 9.6, "dark")
    t = T["splint"] = Thing((8, 7, 8), out=-1.6); t.box(4.6, -1, 6.6, 7, 18, 9.4, "wood").box(9, -1, 6.6, 11.4, 18, 9.4, "wood")
    for y in (1.5, 7.2, 13): t.box(4.1, y, 6.1, 11.9, y + 2.2, 9.9, "cloth")
    t = T["medkit"] = Thing((8, 13.4, 8)); t.box(1, 1, 4.5, 15, 8, 11.5, "olive").box(1, 8.4, 4.5, 15, 11, 11.5, "oliveL").box(1.3, 8, 4.8, 14.7, 8.4, 11.2, "oliveD").box(4.6, 11, 7.4, 5.8, 13, 8.6, "black").box(10.2, 11, 7.4, 11.4, 13, 8.6, "black").box(4.6, 12.8, 7.3, 11.4, 14, 8.7, "black").cross(8, 4.6, 3.5, 2.7)
    for x in (3, 11.6): t.box(x, 7.2, 4.2, x + 1.4, 9.4, 4.5, "steel").box(x, 7.2, 11.5, x + 1.4, 9.4, 11.8, "steel")
    t = T["medbag"] = Thing((8, 14.4, 8)); t.box(-1, 0, 3.6, 17, 9, 12.4, "olive").box(-.5, 9, 4.2, 16.5, 11.6, 11.8, "oliveL").box(-1.4, 1, 5, -.6, 7, 11, "oliveD").box(16.6, 1, 5, 17.4, 7, 11, "oliveD").box(4, 11.6, 7.2, 5.4, 14, 8.8, "black").box(10.6, 11.6, 7.2, 12, 14, 8.8, "black").box(4, 13.8, 7.2, 12, 15.2, 8.8, "black").cross(8, 4.8, 4.4, 3.4)
    for n, m in (("syringe", "iceL"), ("syringe_pain", "blueL"), ("syringe_adrenaline", "amber"), ("syringe_stim", "green"), ("syringe_clot", "pink")):
        t = T[n] = Thing((8, 5.5, 8), size=.6, out=-1.2); t.cyl("y", 8, 8, 1.9, 5, 10.5, m).cyl("y", 8, 8, 1.95, 10.5, 13, "iceL").box(7.3, 13, 7.3, 8.7, 14.4, 8.7, "steel").box(7.8, 14.4, 7.8, 8.2, 20.5, 8.2, "steelL").box(4.8, 4.3, 7.1, 11.2, 5, 8.9, "white").box(7.4, .2, 7.4, 8.6, 4.3, 8.6, "white").box(6.2, -.8, 6.4, 9.8, .2, 9.6, "white")
        for y in (6.4, 7.8, 9.2): t.box(7, y, 6.0, 9, y + .3, 6.2, "white")
    t = T["saline"] = Thing((8, 16.6, 8), size=.6, out=-.6); t.box(3, 1.5, 6.9, 13, 14, 9.1, "ice").box(3.8, 2.3, 6.6, 12.2, 9.4, 9.4, "iceL").box(5, 5.4, 6.45, 11, 8.2, 6.6, "blueL").box(5, 5.4, 9.4, 11, 8.2, 9.55, "blueL").box(5.5, 14, 7.3, 10.5, 15.4, 8.7, "white").box(7.2, 15.4, 7.6, 8.8, 17.6, 8.4, "steel").box(7.3, -.8, 7.3, 8.7, 1.5, 8.7, "white").box(7.7, -7, 7.7, 8.3, -.8, 8.3, "ice")
    # ---- the armour
    for n, m, l in (("plate_br1", "khaki", "oliveD"), ("plate_br2", "steelL", "steel"), ("plate_br3", "steel", "steelD"), ("plate_br4", "tan", "woodD"), ("plate_br5", "olive", "oliveD"), ("plate_br6", "dark", "black"), ("plate_special", "navy", "cyan")):
        t = T[n] = Thing((8, 4, 8), out=-1); t.box(1.5, -1, 7, 14.5, 12, 9, m).box(3, 12, 7, 13, 14, 9, m).box(4.6, 14, 7, 11.4, 15.6, 9, m).box(5.2, 12.6, 6.7, 10.8, 14, 9.3, "white" if n != "plate_special" else "cyan")
        for x in (4.6, 8, 11.4): t.box(x - .25, .4, 6.75, x + .25, 11, 9.25, l)
        for y in (3.6, 7.6): t.box(2.2, y - .25, 6.8, 13.8, y + .25, 9.2, l)
    t = T["plate_kit"] = Thing((8, 13.4, 8)); t.box(1, 1, 4.8, 15, 10.6, 11.2, "olive").box(.8, 7, 4.6, 15.2, 7.6, 11.4, "oliveD").box(5, 10.6, 7.4, 6.2, 13, 8.6, "oliveD").box(9.8, 10.6, 7.4, 11, 13, 8.6, "oliveD").box(5, 12.8, 7.3, 11, 14, 8.7, "black").box(7, 6.2, 4.4, 9, 8.6, 4.8, "steel")
    for f in (4.4, 11.2): t.box(3, 2, f, 3.9, 6, f + .4, "steelL").box(2.2, 5.2, f, 4.7, 6.2, f + .4, "steelL").box(11.6, 2, f, 12.6, 6.2, f + .4, "orange")
    t = T["exo_cell"] = Thing((8, 5, 8), size=.56, out=-1.8); t.cyl("y", 8, 8, 4.4, 0, 12, "dark").cyl("y", 8, 8, 4.8, 1.6, 3, "steelD").cyl("y", 8, 8, 4.8, 9.2, 10.6, "steelD").box(5.9, 4, 3.4, 10.1, 8.4, 12.6, "cyan").box(5.4, 12, 5.8, 10.6, 13.6, 10.2, "gold").box(6.6, 13.6, 6.8, 9.4, 14.6, 9.2, "gold")
    # ---- the garage
    t = T["wheel_wrench"] = Thing((8, 8, 8))
    for a in (45, -45): t.box(7.35, -4.5, 7.35, 8.65, 20.5, 8.65, "steel", ("z", a, (8, 8, 8))).box(6.7, -6.5, 6.7, 9.3, -3, 9.3, "steelD", ("z", a, (8, 8, 8))).box(6.7, 19, 6.7, 9.3, 22.5, 9.3, "steelD", ("z", a, (8, 8, 8)))
    t.cyl("z", 8, 8, 1.8, 6.6, 9.4, "red")
    t = T["impact_wrench"] = Thing((8, 4.6, 9)); t.box(5.8, 8, 1.5, 10.2, 13, 13, "yellow").box(6.2, 8.4, 13, 9.8, 12.6, 14.2, "black").box(6.4, 8.6, -.4, 9.6, 12.4, 1.5, "black").cyl("z", 8, 10.5, 1.3, -4.5, -.4, "steel").box(6.5, .8, 7, 9.5, 8, 11, "black").box(5.4, -2.6, 5.4, 10.6, .8, 13, "yellow").box(5.6, -3.2, 5.6, 10.4, -2.6, 12.8, "black").box(7.3, 5.4, 6.2, 8.7, 7.6, 7, "red").box(5.6, 9.6, 4, 5.8, 11.6, 11, "black").box(10.2, 9.6, 4, 10.4, 11.6, 11, "black")
    t = T["tyre_kit"] = Thing((8, 16, 8)); t.cyl("y", 8, 8, 2.1, -9, 5.5, "blue").cyl("y", 8, 8, 2.4, 4.6, 6.2, "steel").box(7.5, 6.2, 7.5, 8.5, 15.2, 8.5, "steelL").box(2.4, 15, 7, 13.6, 17, 9, "black").box(3.6, -10.4, 5.4, 12.4, -9, 10.6, "dark").box(10, -6, 7.4, 12.4, -3.6, 8.6, "white").box(10.4, -9, 7.6, 11.2, 2, 8.4, "black")
    t = T["repair_kit"] = Thing((8, 14.2, 8)); t.box(-.5, 0, 4, 16.5, 8, 12, "red").box(-.5, 8.3, 4, 16.5, 10, 12, "redL").box(1, 10, 5, 15, 11.6, 11, "redL").box(-.2, 8, 4.3, 16.2, 8.3, 11.7, "redD").box(3.6, 11.6, 7.3, 5, 14, 8.7, "black").box(11, 11.6, 7.3, 12.4, 14, 8.7, "black").box(3.6, 13.6, 7.2, 12.4, 15, 8.8, "black")
    for f in (3.75, 12): t.box(5, 3.4, f, 11, 4.8, f + .25, "white").box(3.8, 2.6, f, 5.4, 5.6, f + .25, "white").box(10.6, 2.6, f, 12.2, 5.6, f + .25, "white").box(2, 7, f - .1, 3.6, 9.2, f + .35, "steel").box(12.4, 7, f - .1, 14, 9.2, f + .35, "steel")
    t = T["crowbar"] = Thing((8, 0, 8)); t.box(7.1, -12, 7.1, 8.9, 17, 8.9, "redD").box(7, -15, 7.5, 9, -12, 8.5, "steelD").box(7, 17, 5, 9, 18.9, 9, "steelD").box(6.8, 15.2, 2.2, 9.2, 17, 6, "steelD", ("x", -22.5, (8, 17, 5))).box(7, -4, 7, 9, 3, 9, "black")
    t = T["extinguisher"] = Thing((8, 12.6, 7)); t.cyl("y", 8, 8, 4, -9, 7.5, "red").cyl("y", 8, 8, 2.8, 7.5, 9.2, "redL").cyl("y", 8, 8, 4.15, -9.6, -8.4, "black").box(7, 9.2, 7, 9, 11.4, 9, "steel").box(7.1, 11.2, 2.6, 8.9, 12.4, 10.2, "black").box(7.1, 13, 2, 8.9, 14.2, 9.4, "black").box(12.4, -1, 7.3, 13.8, 11, 8.7, "black").box(9, 10, 7.4, 13.8, 11.4, 8.6, "black").box(11.8, -6, 6.7, 14.4, -1, 9.3, "black").box(5, -4, 3.8, 11, 3.4, 4.2, "white").box(6, -2.4, 3.6, 10, 1.4, 3.8, "red")
    for n, tr, rim, ex in (("tyre_road", "rubber", "steelL", None), ("tyre_mud", "rubber", "gold", None), ("tyre_winter", "rubber", "steelL", "blueL"), ("tyre_army", "rubber", "tan", "yellow")):
        t = T[n] = Thing((8, 8, 8)); deep = 1.4 if n in ("tyre_mud", "tyre_army") else .6; t.ring("z", 8, 8, 11, 4.2, 4.4, 11.6, tr); t.ring("z", 8, 8, 11 + deep, deep + .1, 4.4, 6.4, "rubberL").ring("z", 8, 8, 11 + deep, deep + .1, 9.6, 11.6, "rubberL").ring("z", 8, 8, 7.1, 1.1, 5, 11, rim)
        for a in (0, 45): t.box(1.6, 7, 6.6, 14.4, 9, 7.8, rim, ("z", a, (8, 8, 8)) if a else None).box(7, 1.6, 6.6, 9, 14.4, 7.8, rim, ("z", a, (8, 8, 8)) if a else None)
        t.cyl("z", 8, 8, 2.4, 6, 9, "steelD")
        if ex: t.ring("z", 8, 8, 9.6, .7, 4.2, 11.8, ex)
    t = T["car_glass"] = Thing((8, 1, 8)); t.box(-3, 2, 7.7, 19, 14, 8.3, "glassB").box(-4, 1, 7.4, 20, 2.2, 8.6, "black").box(-3.4, 13.8, 7.4, 19.4, 15, 8.6, "black").box(-4, 2, 7.4, -2.8, 14, 8.6, "black").box(18.8, 2, 7.4, 20, 14, 8.6, "black").box(4, 3.4, 7.5, 5.4, 12.6, 8.5, "iceL", ("z", -22.5, (5, 8, 8))).box(7, 3.4, 7.5, 7.7, 12.6, 8.5, "iceL", ("z", -22.5, (8, 8, 8)))
    t = T["fuel_hose"] = Thing((8, 14, 8)); t.ring("x", 8, 8, 6.6, 1.5, 6.2, 7.8, "rubber").ring("x", 8, 8, 6.6, 1.5, 8.2, 9.8, "rubberL").box(6.8, 13, 0, 9.2, 15.4, 6, "red").cyl("z", 8, 14.2, 1, -4, 0, "steelL").box(6.4, 5.5, 13, 9.6, 10.5, 15, "steel")
    t = T["car_alarm"] = Thing((8, 4, 8), out=-1); t.box(5, 1, 6.8, 11, 13, 9.2, "black").box(5.6, 1.6, 9.2, 10.4, 12.4, 9.5, "dark").box(6.2, 9, 9.5, 7.8, 11, 9.8, "led").box(8.4, 9, 9.5, 10, 11, 9.8, "ledG").box(6.4, 5.8, 9.5, 9.6, 7.4, 9.7, "grey").box(6.4, 3, 9.5, 9.6, 4.6, 9.7, "grey").ring("z", 8, 14.6, 1.9, .5, 7.7, 8.3, "steelL")
    # ---- what goes off
    t = T["c4"] = Thing((8, 4, 8), out=-1.8)
    for x in (.6, 5.8, 11): t.box(x, 4, 3.6, x + 4.6, 8.6, 12.4, "khaki").box(x + .4, 8.6, 4, x + 4.2, 8.9, 12, "olive")
    t.box(.3, 3.7, 5, 15.9, 9.1, 6.4, "black").box(.3, 3.7, 9.6, 15.9, 9.1, 11, "black").box(4.8, 9, 5.6, 11.2, 11.4, 10.4, "dark").box(5.6, 11.4, 6.6, 8.6, 11.7, 9.4, "led").box(9.4, 11.4, 7, 10.4, 12.2, 8, "ledG").box(10, 11.4, 9, 10.6, 18, 9.6, "black").box(3, 8.8, 7, 5, 9.6, 7.6, "red").box(11, 8.8, 8, 13.4, 9.6, 8.6, "blueL")
    t = T["detonator"] = Thing((8, 3, 8), out=-.4); t.box(4.6, -1, 6.2, 11.4, 12.6, 9.8, "dark").box(5, 12.6, 6.6, 11, 13.4, 9.4, "black").box(5.4, 13.4, 7.4, 6.4, 21, 8.4, "black").box(5.2, 21, 7.2, 6.6, 22, 8.6, "red").box(6, 7, 9.8, 10, 11, 10.3, "yellow").box(6.7, 7.7, 10.3, 9.3, 10.3, 11.4, "led").box(8.6, 11.4, 9.8, 9.8, 12.2, 10.1, "ledG")
    for y in (.4, 1.8, 3.2, 4.6): t.box(5.8, y, 9.8, 10.2, y + .6, 10, "black")
    for n, b, m in (("grenade_frag", "olive", 0), ("grenade_smoke", "grey", 1), ("grenade_flash", "dark", 2)):
        t = T[n] = Thing((8, 5.4, 8), size=.56, out=-1.6)
        if m == 0:
            t.cyl("y", 8, 8, 3.8, 1.8, 9.2, b).cyl("y", 8, 8, 2.7, .8, 10.2, b)
            for y in (3, 5.2, 7.4): t.cyl("y", 8, 8, 4.1, y, y + 1.4, "oliveD")
        else:
            t.cyl("y", 8, 8, 3.2, 0, 10.4, b).cyl("y", 8, 8, 3.5, 0, 1.2, "black").cyl("y", 8, 8, 3.5, 9.4, 10.6, "black").cyl("y", 8, 8, 3.35, 5.4, 7.4, "white" if m == 1 else "blueL")
        t.box(6.8, 10.2, 6.8, 9.2, 13, 9.2, "steel").box(6.4, 13, 6.4, 10.8, 14.2, 9.6, "steelL").box(10.6, 4, 7.2, 11.4, 14.2, 8.8, "steelL").ring("z", 4.8, 12, 2, .5, 7.7, 8.3, "steelL")
    for n, b, c in (("vog25", "khaki", "khaki"), ("vog25p", "khaki", "red"), ("vg40tb", "khaki", "orange"), ("gdm40", "grey", "white"), ("vog_sticky", "green", "greenL")):
        t = T[n] = Thing((8, 4, 8), out=-1.4); t.cyl("y", 8, 8, 2.8, 0, 8, b).cyl("y", 8, 8, 3, 0, 1.2, "bronze").cyl("y", 8, 8, 2.9, 5.6, 6.6, c).cyl("y", 8, 8, 2.2, 8, 10.4, c).cyl("y", 8, 8, 1.2, 10.4, 11.8, "steelD")
    # ---- cuffs and the like
    t = T["handcuffs"] = Thing((8, 8, 8), out=-1.4); t.ring("z", 2.6, 5.4, 4, .9, 7.3, 8.7, "steelL").ring("z", 13.4, 10.6, 4, .9, 7.3, 8.7, "steelL").box(5.2, 6.4, 7, 7.2, 8.4, 9, "steel").box(8.8, 7.6, 7, 10.8, 9.6, 9, "steel").box(6.9, 7.4, 7.6, 9.1, 8.6, 8.4, "steelD")
    t = T["cuff_key"] = Thing((8, 11, 8), size=.56, out=-1.4); t.ring("z", 8, 13, 2.6, .7, 7.6, 8.4, "steelL").box(7.6, 2, 7.6, 8.4, 10.6, 8.4, "steel").box(8.4, 2, 7.6, 10.4, 3, 8.4, "steel").box(8.4, 4, 7.6, 9.8, 4.8, 8.4, "steel")
    t = T["zip_tie"] = Thing((8, 4, 8), out=-1); t.ring("z", 8, 8, 4.8, .7, 7.2, 8.8, "black").box(10.6, 11, 6.9, 13, 13.4, 9.1, "dark").box(12, 12.4, 7.3, 13, 19, 8.7, "black", ("z", -22.5, (12.5, 13, 8)))
    t = T["taser"] = Thing((8, 4, 9)); t.box(6.2, 8, 0, 9.8, 12.6, 13, "yellow").box(5.9, 9, -.6, 10.1, 12, 2.6, "black").box(6.8, 9.6, -1.4, 7.4, 10.2, -.6, "cyan").box(8.6, 9.6, -1.4, 9.2, 10.2, -.6, "cyan").box(6.6, 0, 7.6, 9.4, 8, 12, "black").box(7.4, 5.6, 6, 8.6, 7.6, 7, "black").box(6.4, 12.6, 9, 9.6, 13.2, 12, "black").box(7.4, 12.6, 4, 8.6, 13, 6, "ledG")
    # ---- oil, cans
    t = T["oil_probe"] = Thing((8, 9, 8)); t.box(3, 5, 4.6, 13, 10, 11.4, "yellow").box(2.6, 4.4, 4.2, 13.4, 5, 11.8, "black").box(4.2, 10, 5.6, 11.8, 10.4, 10.4, "screen").box(5, 10.4, 6.4, 9, 10.6, 7.4, "cyan").box(6, 10.4, 8.2, 11, 10.6, 9, "ledG").box(7.4, -14, 7.4, 8.6, 4.4, 8.6, "steelL").box(6.9, -16, 6.9, 9.1, -13.6, 9.1, "steelD").box(11, 10, 5, 11.8, 17, 5.8, "black").box(1.8, 6.6, 7.2, 3, 8.4, 8.8, "black").box(13, 6.6, 7.2, 14.2, 8.4, 8.8, "black")
    for n, m in (("can_empty", "canG"), ("can_oil", "canB"), ("can_gasoline", "canR"), ("can_diesel", "canN"), ("can_kerosene", "canK")):
        t = T[n] = Thing((8, 10.6, 8)); t.box(2, -8, 4.6, 14, 7, 11.4, m).box(3, 7, 5.4, 13, 8, 10.6, m).box(6, 8, 7, 7.2, 10, 9, m).box(11.4, 8, 7, 12.6, 10, 9, m).box(6, 9.8, 7, 12.6, 11.2, 9, m).box(3, 8, 7, 5, 10.4, 9, "black").box(2.7, 10.2, 6.7, 5.3, 11, 9.3, "steelD")
        for f in (4.3, 11.4): t.box(3.4, -6.6, f, 12.6, -5.8, f + .3, "white").box(3.4, 4.6, f, 12.6, 5.4, f + .3, "white").box(7.2, -4, f, 8.8, 2.8, f + .3, "white") if n != "can_empty" else t.box(7.4, -8, f, 8.6, 7, f + .3, "steelD", ("z", 45, (8, -.5, f))).box(7.4, -8, f, 8.6, 7, f + .3, "steelD", ("z", -45, (8, -.5, f)))
    # ---- machines to look at
    t = T["pda"] = Thing((8, .5, 8), size=.56, out=-.6); t.box(2.6, -2, 6.8, 13.4, 15, 9.2, "olive").box(3.8, 4.8, 9.2, 12.2, 13.8, 9.5, "screen").box(3, .2, 9.2, 6, 2.6, 9.6, "oliveD").box(10, .2, 9.2, 13, 2.6, 9.6, "oliveD").box(6.8, .4, 9.2, 9.2, 2.4, 9.8, "led").box(11, 15, 7.4, 12.4, 19, 8.8, "dark")
    for i, m in enumerate(("amber", "ledG", "blueL", "led", "pink", "cream")): t.box(4.6 + i % 3 * 2.5, 10.6 - i // 3 * 2.7, 9.5, 6.4 + i % 3 * 2.5, 12.4 - i // 3 * 2.7, 9.65, m)
    for x, y in ((2.1, -2.5), (12.1, -2.5), (2.1, 13.7), (12.1, 13.7)): t.box(x, y, 6.5, x + 1.8, y + 1.8, 9.5, "black")
    t = T["terminal"] = Thing((8, .5, 8), size=.56, out=-.6); t.box(-2, -1, 6.8, 18, 13, 9.2, "dark").box(-.6, .8, 9.2, 13, 11.8, 9.5, "screen").box(14, 2, 9.2, 17, 5, 9.8, "led").box(14, 7, 9.2, 17, 8.4, 9.6, "ledG").box(14, 9.4, 9.2, 17, 10.8, 9.6, "amber").box(1, 3, 9.5, 11, 3.5, 9.6, "ledG").box(1, 6, 9.5, 8, 6.5, 9.6, "ledG").box(5, 8, 9.5, 9, 10.6, 9.6, "cyan").box(15.4, 13, 7.4, 16.6, 22, 8.6, "black")
    # ---- the commander's case, open, its lid leaning back
    t = T["command_case"] = Thing((8, 1, 15), size=.5, out=-2.4); lid = ("x", -22.5, (8, 2.4, 5)); t.first = dict(scale=.56, turn=(30, -14, 2), move=(-1.6, 3.6, -1))
    t.box(-2, 0, 5, 18, 2.4, 16, "dark").box(-2.2, 1.9, 4.8, 18.2, 2.6, 16.2, "steelD").box(-1.2, 2.6, 5.8, 17.2, 2.75, 15.4, "black").box(-.4, 2.75, 6.6, 9.8, 2.95, 9.2, "screen").box(.2, 2.95, 7.2, 5, 3.05, 7.6, "ledG").box(.2, 2.95, 8.2, 7.4, 3.05, 8.6, "ledG")
    for i in range(18): t.box(-.4 + i % 6 * 1.75, 2.75, 10 + i // 6 * 1.7, 1 + i % 6 * 1.75, 3.05, 11.3 + i // 6 * 1.7, "rubberL")
    t.box(11.4, 2.75, 10, 16.6, 3.1, 14.9, "redD").cyl("y", 14, 12.4, 1.5, 3.1, 3.8, "led").box(11.4, 2.75, 6.8, 12.8, 3.4, 8.8, "amber").box(13.4, 2.75, 6.8, 14.8, 3.4, 8.8, "ledG").box(15.4, 2.75, 6.8, 16.6, 3.4, 8.8, "steelL")
    t.box(-2, 2.4, 3.2, 18, 14.6, 5, "dark", lid).box(-1, 3.4, 5, 17, 13.6, 5.2, "screen", lid)
    for x0, y0, x1, y1 in ((-.2, 5, 7, 5.25), (6.8, 5, 7.05, 9), (6.8, 9, 13, 9.25), (12.8, 9, 13.05, 12.4), (2, 7.4, 2.25, 12.4), (2, 7.4, 6.8, 7.65)): t.box(x0, y0, 5.2, x1, y1, 5.3, "ledG", lid)
    for x, y in ((3.6, 10.2), (9.4, 6.2), (15, 11), (10, 11.4), (14.4, 5)): t.box(x, y, 5.2, x + 1, y + 1, 5.42, "led", lid)
    for x in (1, 13.4): t.box(x, .8, 16, x + 1.6, 2.4, 16.4, "gold")
    for x in (4.6, 10.4): t.box(x, .7, 16, x + 1, 1.7, 18, "black")
    t.box(4.6, .7, 17.4, 11.4, 1.7, 18.4, "rubberL")
    # ---- what goes into space
    for n in ("eye", "link", "rod"):
        t = T["sat_" + n] = Thing((8, 5.5, 8), size=.5, out=-1.8); t.box(5, 4, 5, 11, 12, 11, {"eye": "gold", "link": "steelL", "rod": "dark"}[n]).box(4.8, 3.4, 4.8, 11.2, 4, 11.2, "steelD").box(4.8, 12, 4.8, 11.2, 12.6, 11.2, "steelD")
        for sg in (-1, 1): t.box(8 + sg * 3, 7.6, 7.6, 8 + sg * 4.4, 8.4, 8.4, "steel").box(8 + sg * 4.4, 5, 7.7, 8 + sg * 15, 11, 8.3, "navy").box(8 + sg * 9.6, 5, 7.6, 8 + sg * 9.9, 11, 8.4, "steelL").box(8 + sg * 4.4, 7.9, 7.6, 8 + sg * 15, 8.1, 8.4, "steelL")
        if n == "eye": t.cyl("z", 8, 8, 2.4, 11, 13.4, "black").cyl("z", 8, 8, 1.8, 13.4, 13.7, "cyan")
        elif n == "link": t.cyl("y", 8, 8, 3.6, 13.6, 14.2, "white").cyl("y", 8, 8, 2.6, 13, 13.6, "steelL").box(7.7, 14.2, 7.7, 8.3, 16.4, 8.3, "steelD").box(7.4, 16.4, 7.4, 8.6, 17.2, 8.6, "led")
        else:
            for i in range(6): t.box(5.4 + i % 3 * 2, -4, 6 + i // 3 * 2.6, 6.6 + i % 3 * 2, 3.4, 7.2 + i // 3 * 2.6, "steelL").box(5.6 + i % 3 * 2, -5.4, 6.2 + i // 3 * 2.6, 6.4 + i % 3 * 2, -4, 7 + i // 3 * 2.6, "red")
    # ---- the rocket in parts, its pad, and what guards the sky
    t = T["rocket_core"] = Thing((8, 6, 8), size=.56, out=-1.4); t.cyl("y", 8, 8, 2.7, -4, 17, "white").cyl("y", 8, 8, 2.8, 1, 2.6, "black").cyl("y", 8, 8, 2.8, 11.6, 12.4, "orange").cyl("y", 8, 8, 2.8, 15.6, 17.4, "black").cyl("y", 8, 8, 1.8, -5.6, -4, "steelD").cyl("y", 8, 8, 2.3, -7, -5.6, "dark").box(5.1, 4, 7.6, 5.5, 10, 8.4, "steelL")
    t = T["rocket_side"] = Thing((8, 5, 8), size=.56, out=-1.4); t.cyl("y", 8, 8, 1.9, -4, 11, "white").cyl("y", 8, 8, 2, 0, 1.2, "black").cyl("y", 8, 8, 1.4, 11, 13.4, "white").cyl("y", 8, 8, .9, 13.4, 15.4, "orange").cyl("y", 8, 8, 1.3, -5.2, -4, "steelD").cyl("y", 8, 8, 1.7, -6.4, -5.2, "dark").box(7.2, -1, 9.8, 8.8, 8, 10.4, "steel")
    t = T["rocket_top"] = Thing((8, 6, 8), size=.56, out=-1.4); t.cyl("y", 8, 8, 2.2, 0, 7, "white").cyl("y", 8, 8, 2.3, 2.6, 3.6, "black").cyl("y", 8, 8, 2.9, 7, 13, "white").cyl("y", 8, 8, 3, 7.6, 8.2, "orange").cyl("y", 8, 8, 2.3, 13, 15, "white").cyl("y", 8, 8, 1.5, 15, 16.6, "white").cyl("y", 8, 8, .8, 16.6, 17.6, "orange").cyl("y", 8, 8, 1.2, -1.2, 0, "steelD").cyl("y", 8, 8, 1.7, -2.4, -1.2, "dark")
    t = T["launch_pad"] = Thing((8, .6, 8), size=.5, out=-1.6); t.first = dict(scale=.42, move=(-1.6, 2.6, -1)); t.box(0, 0, 0, 16, 1.2, 16, "grey").ring("y", 7, 8, 3, .9, 1.2, 2, "steelD").box(5.8, 1.2, 6.8, 8.2, 1.3, 9.2, "black")
    for i in range(8):
        m = "yellow" if i % 2 else "black"; t.box(i * 2, 1.2, 0, i * 2 + 2, 1.4, 1.2, m).box(i * 2, 1.2, 14.8, i * 2 + 2, 1.4, 16, m)
    for i in range(5): t.box(11.8, 1.2 + i * 3, 6.9, 14, 4.2 + i * 3, 9.1, "white" if i % 2 else "red")
    t.box(9.4, 8, 7.6, 11.8, 8.6, 8.4, "steel").box(9.4, 13, 7.6, 11.8, 13.6, 8.4, "steel").box(1.4, 1.2, 11.4, 4.6, 3.6, 14, "blueL").box(1.4, 1.2, 2.4, 3.6, 3, 5, "white")
    t = T["smd"] = Thing((8, 1, 8), size=.5, out=-1.8); t.first = dict(scale=.42, move=(-1.6, 2.6, -1)); t.box(1.6, 0, 1.6, 14.4, 1, 14.4, "khaki").box(4.6, 1, 4.4, 11.4, 6.6, 11.8, "tan").box(5, 6.6, 5, 11, 7.6, 11, "khaki").box(7.2, 7.6, 10, 8.8, 12, 11.4, "tan").box(4.4, 11, 10.4, 11.6, 15.4, 11.4, "khaki").box(5, 11.6, 11.4, 11, 14.8, 11.55, "oliveD").box(5.4, 2.4, 11.8, 10.6, 4, 12, "black")
    for x, z in ((.8, .8), (12.8, .8), (.8, 12.8), (12.8, 12.8)): t.box(x, -.6, z, x + 2.4, .8, z + 2.4, "dark")
    for sg in (-1, 1):
        for i in range(3): t.cyl("z", 8 + sg * 4.9, 3.4 + i * 2.3, 1.05, 1.4, 14, "khaki").cyl("z", 8 + sg * 4.9, 3.4 + i * 2.3, .8, 1, 1.5, "black").cyl("z", 8 + sg * 4.9, 3.4 + i * 2.3, .8, 13.9, 14.2, "black")
    t = T["rosa"] = Thing((8, 4, 8), size=.52, out=-1.6); t.first = dict(scale=.42, move=(-1.6, 2.6, -1)); t.box(3.4, 8.4, 7, 12.6, 15.6, 8.4, "khaki").box(6.8, 6.6, 6.8, 9.2, 8.4, 9.2, "tan").box(7.5, 1, 7.5, 8.5, 6.8, 8.5, "tan")
    for i in range(4): t.box(4, 9 + i * 1.6, 8.4, 12, 10.2 + i * 1.6, 8.6, "olive")
    for ax, g in (("z", 22.5), ("z", -22.5), ("x", 22.5), ("x", -22.5)): t.box(7.6, -1.4, 7.6, 8.4, 6.6, 8.4, "steelD", (ax, g, (8, 6.6, 8)))
    t.box(1, -1.2, 9, 4.4, 1.6, 12, "khaki").box(11.6, -1.2, 9, 15, 1.6, 12, "khaki")
    t = T["catapult"] = Thing((8, 3, 8), size=.5, out=-1.8); t.first = dict(scale=.42, move=(-1.6, 2.6, -1)); up = ("x", 22.5, (8, 4, 12)); t.box(5.6, 2.2, 1, 10.4, 3, 15, "oliveL").box(3, 1.6, 9.4, 13, 2.2, 10.4, "steelD").box(7.3, 3.6, -8, 8.7, 4.6, 20, "olive", up).box(7, 4.6, -7, 7.4, 4.9, 19, "steelL", up).box(8.6, 4.6, -7, 9, 4.9, 19, "steelL", up)
    for x in (2.2, 12.4): t.cyl("x", 1.6, 9.9, 2.4, x, x + 1.4, "rubber").cyl("x", 1.6, 9.9, 1, x - .1, x + 1.5, "steelL")
    t.box(7.1, 5, 4, 8.9, 6.4, 13, "grey", up).box(1.6, 5.5, 8, 14.4, 5.9, 10.6, "grey", up).box(5.4, 5.6, 13, 10.6, 5.9, 14.4, "grey", up).box(7.4, 5.2, 2.8, 8.6, 6.2, 4, "dark", up).box(7.6, 0, 1, 8.4, 2.4, 1.8, "steelD")
    # ---- the kitchen
    for n, m, bits in (("kasha", "porridge", "cream"), ("kasha_raw", "porridgeD", "woodD"), ("salad", "leaf", "tomato"), ("borscht", "soup", "cream")):
        t = T[n] = Thing((8, .6, 8), size=.6, out=-1.6); t.cyl("y", 8, 8, 3.6, 0, 1.6, "woodD").cyl("y", 8, 8, 5.2, 1.6, 4, "wood").ring("y", 8, 8, 6.4, 1.2, 4, 6.8, "wood").cyl("y", 8, 8, 5.4, 4, 6, m).box(5.4, 6, 6.4, 7.6, 6.7, 8.6, bits).box(8.4, 6, 8.4, 10.8, 6.6, 10.4, bits).box(8.6, 6, 5, 10, 6.5, 6.4, bits if n != "salad" else "greenL")
    for n, m in (("hot_tea", "tea"), ("herbal_tea", "herbs"), ("tea_brew", "brew")):
        t = T[n] = Thing((8, 4, 8), size=.58, out=-1.8); t.cyl("y", 8, 8, 4, 1.4, 6.8, m).cyl("y", 8, 8, 4.1, .6, 1.6, "ice").cyl("y", 8, 8, 3.4, 6.8, 8.6, "iceL").cyl("y", 8, 8, 1.7, 8.6, 12.2, "iceL").cyl("y", 8, 8, 2.1, 12.2, 13, "ice")
        if n != "hot_tea": t.cyl("y", 8, 8, 1.5, 13, 14.6, "wood")
    t = T["ration"] = Thing((8, 2, 8), size=.42, out=-2); t.box(1, 1, 4, 15, 9, 12, "oliveL").box(.8, 8.4, 3.8, 15.2, 9.2, 12.2, "olive").box(3, 3, 3.8, 13, 6.4, 4, "tan").box(3, 3, 12, 13, 6.4, 12.2, "tan").box(4, 4.2, 12.2, 9, 4.9, 12.3, "black").box(10.6, 3.8, 12.2, 12.2, 5.6, 12.3, "red").box(6.8, .8, 3.7, 9.2, 9.3, 12.3, "oliveD")
    t = T["tow_rope"] = Thing((8, 8, 13))
    for y, r in ((4, 6.6), (6, 6.9), (8, 6.6), (10, 6.8)): t.ring("y", 8, 8, r, 1.4, y, y + 1.5, "steel" if y % 4 else "steelL")
    t.box(12.6, 11, 6.6, 15.2, 14, 9.4, "bronze").ring("z", 14, 16, 2.6, .9, 7.3, 8.7, "gold")
    return T


HANDS = ["none", "thirdperson_lefthand", "thirdperson_righthand", "firstperson_lefthand", "firstperson_righthand"]
if __name__ == "__main__":
    atlas(); T = things()
    for n, t in T.items():
        t.write(n); p = A + "items/" + n + ".json"; d = json.load(open(p)); m = d["model"]
        if m.get("type", "").endswith("select") and m.get("property") == "minecraft:display_context": m = m["fallback"]
        d["model"] = {"type": "minecraft:select", "property": "minecraft:display_context", "cases": [{"when": HANDS, "model": {"type": "minecraft:model", "model": N + "item/hand/" + n}}], "fallback": m}; json.dump(d, open(p, "w"), separators=(",", ":")); open(p, "a").write("\n")
    print(len(DONE), "things,", sum(DONE.values()), "boxes, most", max(DONE.items(), key=lambda k: k[1]))
