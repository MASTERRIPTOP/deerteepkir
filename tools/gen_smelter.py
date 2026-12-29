# -*- coding: utf-8 -*-
"""The smelter: a fourth machine beside the three of the chip line. Riveted plate, a fire door that glows while it works, a stack on its roof.
Pictures of our own, the model, its states, its recipe and its jobs (added to tech.txt once).   python3 gen_smelter.py [sheet.png]"""
import os, sys, json
import numpy as np
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/"); A = R + "assets/monolith_f35b/"; D = R + "data/monolith_f35b/"; N = "monolith_f35b:"
def put(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), indent=2, ensure_ascii=False); open(p, "a").write("\n")
def pic(p, a): os.makedirs(os.path.dirname(p), exist_ok=True); Image.fromarray(np.uint8(np.clip(a, 0, 255))).save(p)
STEEL = [(52, 55, 61), (64, 68, 75), (74, 78, 86), (86, 91, 99), (104, 109, 118)]
def plate(seed, bands=(0, 5, 11, 16)):
    """Dark plate in courses, a light line on top of each and a dark one under it, rivets in the corners, a run of rust here and there."""
    r = np.random.default_rng(seed); a = np.zeros((16, 16, 3))
    for y in range(16):
        for x in range(16): a[y, x] = STEEL[2 if r.random() < .62 else 1 if r.random() < .6 else 3]
    for b0, b1 in zip(bands, bands[1:]):
        a[b0, :] = STEEL[4]; a[b1 - 1, :] = STEEL[0]
        for x in (1, 14): a[b0 + 1, x] = (132, 137, 146); a[b0 + 2, x] = STEEL[0]
        for x in (7,):
            if b1 - b0 > 4: a[b0 + 1, x] = (132, 137, 146); a[b0 + 2, x] = STEEL[0]
    for _ in range(3):
        x = r.integers(2, 14); y0 = r.integers(1, 9)
        for y in range(y0, min(15, y0 + r.integers(2, 6))): a[y, x] = a[y, x] * .55 + np.array((120, 70, 40)) * .45
    return a
def front(seed, glow=None):
    a = plate(seed, (0, 3, 13, 16)); r = np.random.default_rng(seed + 7)
    for y in range(4, 13):                                   # the fire door: an arch with bars
        for x in range(3, 13):
            if y == 4 and x in (3, 12): continue
            edge = y in (4, 12) or x in (3, 12) or (y == 5 and x in (4, 11))
            if edge: a[y, x] = (38, 40, 45) if y != 4 else (118, 122, 130)
            elif x in (5, 8, 10) and glow is None: a[y, x] = (30, 31, 35)
            elif glow is None: a[y, x] = (18, 16, 17) if (x + y) % 3 else (34, 30, 30)
            else:
                heat = glow[(x * 7 + y * 3 + int(r.integers(0, 2))) % len(glow)]; k = (y - 5) / 7.
                a[y, x] = np.array(heat) * (.78 + .22 * k) if x not in (5, 8, 10) else np.array(heat) * .34
    a[1, 13] = (200, 60, 50) if glow is None else (120, 250, 120); a[1, 11] = (210, 214, 220); a[1, 10] = (150, 154, 160)       # a lamp and a gauge over the door
    for x in (4, 6, 9, 11): a[14, x] = (40, 42, 47)          # the ash slot
    return a
def top(seed):
    a = plate(seed, (0, 16)); y, x = np.mgrid[:16, :16]; d = np.hypot(y - 7.5, x - 7.5)
    a[d < 5.2] = (42, 44, 50); a[(d >= 5.2) & (d < 6.2)] = (118, 122, 130); a[d < 3.2] = (16, 15, 16); return a
def stack(seed, hot=False):
    r = np.random.default_rng(seed); a = np.zeros((16, 16, 3))
    for y in range(16):
        for x in range(16): a[y, x] = np.array(STEEL[1 + (x in (0, 1)) + (x == 5) * 2]) * (0.9 + 0.1 * r.random())
    for y in (5, 10, 15): a[y, :] = STEEL[4]; a[min(15, y + 1), :] = STEEL[0] if y < 15 else STEEL[4]
    for y in range(0, 4): a[y, :] = a[y, :] * (.45 + .12 * y) + np.array((20, 18, 18)) * (.55 - .12 * y)           # soot at the mouth
    if hot: a[0, :] = a[0, :] * .35 + np.array((255, 150, 50)) * .65; a[1, :] = a[1, :] * .7 + np.array((230, 100, 36)) * .3
    return a
FIRE = [[(255, 214, 96), (255, 170, 54), (244, 120, 32), (255, 236, 150), (226, 92, 28)], [(255, 186, 70), (255, 228, 120), (236, 104, 30), (255, 150, 44), (255, 204, 90)],
        [(246, 128, 36), (255, 196, 80), (255, 240, 160), (232, 98, 28), (255, 166, 52)], [(255, 232, 132), (240, 112, 32), (255, 180, 64), (255, 208, 100), (228, 96, 30)]]
pic(A + "textures/block/smelter_side.png", plate(11)); pic(A + "textures/block/smelter_top.png", top(12)); pic(A + "textures/block/smelter_front.png", front(13)); pic(A + "textures/block/smelter_stack.png", stack(14))
pic(A + "textures/block/smelter_front_on.png", np.concatenate([front(13, g) for g in FIRE])); json.dump({"animation": {"frametime": 4}}, open(A + "textures/block/smelter_front_on.png.mcmeta", "w"))
pic(A + "textures/block/smelter_stack_on.png", stack(14, True))
def el(a, b, tex, north=None, up=None):
    f = {}
    for face in ("north", "south", "east", "west", "up", "down"):
        w = abs(b[0] - a[0]) if face in ("north", "south", "up", "down") else abs(b[2] - a[2]); h = abs(b[1] - a[1]) if face not in ("up", "down") else abs(b[2] - a[2])
        t = north if north and face == "north" else up if up and face == "up" else tex; whole = (north and face == "north") or (up and face == "up")
        f[face] = {"texture": "#" + t, "uv": [0, 0, 16, 16] if whole and w >= 15.9 else [0, 0, min(16, max(1, w)), min(16, max(1, h))] if face not in ("up", "down") else [0, 0, min(16, max(1, w)), min(16, max(1, h))]}
    return {"from": a, "to": b, "faces": f}
for on in ("", "_on"):
    put(A + "models/block/smelter%s.json" % on, {"parent": "minecraft:block/block", "textures": {"s": N + "block/smelter_side", "f": N + "block/smelter_front" + on, "t": N + "block/smelter_top", "k": N + "block/smelter_stack" + on, "particle": N + "block/smelter_side"},
        "elements": [el([0, 0, 0], [16, 16, 16], "s", "f", "t"), el([4, 16, 4], [12, 18, 12], "s"), el([5, 18, 5], [11, 30, 11], "k"), el([4.5, 28, 4.5], [11.5, 30, 11.5], "s"), el([-0.5, 2, 5], [0, 9, 11], "s"), el([16, 2, 5], [16.5, 9, 11], "s")]})
v = {}
for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
    for lit in (False, True):
        m = {"model": N + "block/smelter" + ("_on" if lit else "")}
        if y: m["y"] = y
        v["facing=%s,lit=%s" % (f, str(lit).lower())] = m
put(A + "blockstates/smelter.json", {"variants": v}); put(A + "items/smelter.json", {"model": {"type": "minecraft:model", "model": N + "block/smelter"}})
put(D + "loot_table/blocks/smelter.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": N + "smelter"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
put(D + "recipe/smelter.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["ibi", "sfs", "sss"], "key": {"i": "minecraft:iron_ingot", "b": "minecraft:iron_bars", "f": "minecraft:blast_furnace", "s": N + "part_steel"}, "result": {"id": N + "smelter", "count": 1}})
has = lambda what: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": what}]}}
put(D + "advancement/recipes/smelter.json", {"parent": "minecraft:recipes/root", "criteria": {"has_steel": has(N + "part_steel"), "has_furnace": has("minecraft:blast_furnace"), "has_it": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": N + "smelter"}}}, "requirements": [["has_steel", "has_furnace", "has_it"]], "rewards": {"recipes": [N + "smelter"]}})
JOBS = """# The smelter: twice the metal out of raw ore, and alloys straight into the parts of the assembly shop.
smelter iron_x2 minecraft:iron_ingot 8 12 minecraft:raw_iron=4 minecraft:coal=1
smelter copper_x2 minecraft:copper_ingot 8 12 minecraft:raw_copper=4 minecraft:coal=1
smelter gold_x2 minecraft:gold_ingot 8 12 minecraft:raw_gold=4 minecraft:coal=1
smelter aluminium_x2 aluminium_ingot 8 12 raw_bauxite=4 minecraft:coal=1
smelter titanium_x2 titanium_ingot 8 16 raw_titanium=4 minecraft:coal=2
smelter tungsten_x2 tungsten_ingot 8 20 raw_tungsten=4 minecraft:coal=2
smelter nickel_x2 nickel_ingot 8 12 raw_nickel=4 minecraft:coal=1
smelter chromium_x2 chromium_ingot 8 16 raw_chromium=4 minecraft:coal=2
smelter lead_x2 lead_ingot 8 10 raw_lead=4 minecraft:coal=1
smelter lithium_x2 lithium_ingot 8 12 raw_lithium=4 minecraft:coal=1
smelter uranium_bar uranium_ingot 4 30 raw_uranium=4 minecraft:coal=4
smelter steel_alloyed part_steel 4 12 minecraft:iron_ingot=6 nickel_ingot=1 chromium_ingot=1 minecraft:coal=2
smelter alloy_lithium part_alloy 3 12 aluminium_ingot=3 titanium_ingot=1 lithium_ingot=1
smelter gun_chromed part_gun 2 16 minecraft:iron_ingot=6 tungsten_ingot=2 chromium_ingot=1
smelter gun_uranium part_gun 3 20 minecraft:iron_ingot=6 uranium_ingot=1 lead_ingot=1
smelter board_lithium part_board 2 10 minecraft:redstone=4 minecraft:copper_ingot=2 lithium_ingot=1
smelter rocket_sulfur part_rocket 2 10 aluminium_ingot=2 raw_sulfur=3 minecraft:coal=1
smelter powder minecraft:gunpowder 6 8 raw_sulfur=2 minecraft:coal=2
"""
p = D + "tech.txt"; s = open(p, encoding="utf-8").read()
if "smelter " not in s: open(p, "w", encoding="utf-8").write(s.rstrip("\n") + "\n" + JOBS)
def tongue(path, words):                                     # the words go in after the line of the probe, where both the open and the closed tree have the same neighbours
    s = open(path, encoding="utf-8").read(); o = json.loads(s); new = {k: v for k, v in words.items() if k not in o}
    if not new: return
    L = s.split("\n"); a = [i for i, l in enumerate(L) if '"hud.monolith_f35b.probe_ores2"' in l][0]
    L[a + 1:a + 1] = ["  %s: %s," % (json.dumps(k, ensure_ascii=False), json.dumps(v, ensure_ascii=False)) for k, v in new.items()]; s = "\n".join(L); json.loads(s); open(path, "w", encoding="utf-8").write(s)
tongue(A + "lang/ru_ru.json", {"block.monolith_f35b.smelter": "Плавильная печь «Домна»"}); tongue(A + "lang/en_us.json", {"block.monolith_f35b.smelter": "Smelter"})
if len(sys.argv) > 1:
    S = 12; L = ["smelter_front", "smelter_side", "smelter_top", "smelter_stack", "smelter_stack_on"]; on = Image.open(A + "textures/block/smelter_front_on.png"); im = Image.new("RGB", ((len(L) + 4) * 17 * S, 17 * S), (60, 70, 64))
    for i, n in enumerate(L): im.paste(Image.open(A + "textures/block/%s.png" % n).convert("RGB").resize((16 * S, 16 * S), 0), (i * 17 * S, 0))
    for k in range(4): im.paste(on.crop((0, k * 16, 16, k * 16 + 16)).convert("RGB").resize((16 * S, 16 * S), 0), ((len(L) + k) * 17 * S, 0))
    im.save(sys.argv[1])
print("smelter: pictures, model, states, recipe,", JOBS.count("smelter "), "jobs")
