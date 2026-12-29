# -*- coding: utf-8 -*-
"""The second lot of what lies under the ground: nickel, chromium, lead, lithium, uranium and sulphur. Pictures of our own, 16 by 16,
and every json that goes with them; the tags and the two tongues are added to, never written over.   python3 gen_ores2.py [sheet.png]"""
import os, sys, json
import numpy as np
from PIL import Image
from scipy import ndimage as nd
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/"); A = R + "assets/monolith_f35b/"; D = R + "data/monolith_f35b/"; N = "monolith_f35b:"
def put(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), indent=2, ensure_ascii=False); open(p, "a").write("\n")
def pic(p, a): os.makedirs(os.path.dirname(p), exist_ok=True); Image.fromarray(np.uint8(np.clip(a, 0, 255))).save(p)
def noise(r, s, n=16): a = r.normal(size=(n, n)); a = nd.gaussian_filter(a, s, mode="wrap"); a -= a.min(); return a / a.max()
def steps(a, cols): i = np.clip((a * len(cols)).astype(int), 0, len(cols) - 1); return np.array(cols, float)[i]
def stone(seed): r = np.random.default_rng(seed); return steps(noise(r, (.7, 1.5)) * .75 + r.random((16, 16)) * .25, [(104, 104, 104), (116, 116, 116), (125, 125, 125), (127, 127, 127), (136, 136, 136), (143, 143, 143)])
def slate(seed): r = np.random.default_rng(seed); return steps(noise(r, (.6, 2.6)) * .8 + r.random((16, 16)) * .2, [(52, 52, 56), (66, 66, 70), (77, 77, 82), (84, 84, 90), (97, 97, 103), (112, 112, 118)])
def ore(base, cols, seed, n=7, size=(3, 6)):
    """Nuggets with a light and a dark side, as the game's own ores have them."""
    r = np.random.default_rng(seed); o = base.copy(); used = np.zeros((16, 16), bool)
    for _ in range(200):
        if n == 0: break
        y, x = r.integers(1, 15, 2); b = [(y, x)]
        for _ in range(r.integers(*size)):
            q = b[r.integers(len(b))]; d = [(0, 1), (1, 0), (0, -1), (-1, 0)][r.integers(4)]; b.append((min(14, max(1, q[0] + d[0])), min(14, max(1, q[1] + d[1]))))
        b = list(dict.fromkeys(b))
        if any(used[max(0, p[0] - 1):p[0] + 2, max(0, p[1] - 1):p[1] + 2].any() for p in b): continue
        n -= 1; ys = [p[0] for p in b]; xs = [p[1] for p in b]
        for p in b: used[p] = True
        for p in b:
            k = (p[0] - min(ys) + p[1] - min(xs)) / max(1, max(ys) - min(ys) + max(xs) - min(xs)); o[p] = cols[min(len(cols) - 1, int(k * len(cols)))]
            for d in ((1, 0), (0, 1)):
                q = (min(15, p[0] + d[0]), min(15, p[1] + d[1]))
                if q not in b: o[q] = o[q] * .72
    return o
def rgba(a, m): return np.dstack([a, m * 255.])
def raw(c, seed):
    r = np.random.default_rng(seed); y, x = np.mgrid[:16, :16]; m = np.zeros((16, 16), bool)
    for cy, cx, q in ((9, 8, 5.2), (6, 6, 3.4), (6, 11, 3.0), (11, 11, 3.2)): m |= np.hypot((y - cy) * 1.05, x - cx) + r.normal(0, .35, (16, 16)) < q
    m = nd.binary_opening(m); s = np.clip(((x + y) - 8) / 16 + r.normal(0, .13, (16, 16)), 0, .999); a = steps(s, c); e = m & ~nd.binary_erosion(m); a[e] = a[e] * .55; return rgba(a, m)
def ingot(c):
    a = np.zeros((16, 16, 3)); m = np.zeros((16, 16), bool); hi, mid, lo, dk = [np.array(q, float) for q in c]
    for y in range(4, 13):                                  # a bar seen from above at an angle
        for x in range(16):
            u = y + x * .42
            if 1 <= x <= 14 and 8.4 <= u <= 16.2: m[y, x] = True; a[y, x] = hi if u < 9.6 else mid if u < 12.6 else lo if u < 14.6 else dk
    e = m & ~nd.binary_erosion(m); a[e] = a[e] * .62; k = m & (np.roll(m, 1, 0) == False); a[k] = np.minimum(255, hi * 1.05); return rgba(a, m)

# the nuggets in the rock, light to dark; the bar; nuggets in a block; tool (1 stone, 2 iron, 3 diamond); in the ground: size of a vein, veins in a chunk, from, to, shape
M = {"nickel":   dict(ore=[(214, 226, 196), (160, 180, 142), (110, 130, 100), (68, 84, 62)],  bar=[(228, 236, 214), (176, 190, 160), (124, 138, 112), (80, 92, 72)],   n=7, tool=2, gen=(8, 8, -32, 72, "trapezoid"),  ru=("Никелевая руда", "Никелевая руда в сланце", "Никелевая руда (сырая)", "Никелевый слиток"), en=("Nickel Ore", "Deepslate Nickel Ore", "Raw Nickel", "Nickel Ingot")),
     "chromium": dict(ore=[(222, 210, 238), (166, 150, 194), (112, 98, 142), (68, 58, 92)],   bar=[(240, 244, 252), (190, 198, 216), (136, 144, 168), (88, 94, 118)], n=6, tool=2, gen=(6, 6, -56, 24, "trapezoid"),  ru=("Хромовая руда", "Хромовая руда в сланце", "Хромит", "Хромовый слиток"), en=("Chromium Ore", "Deepslate Chromium Ore", "Raw Chromium", "Chromium Ingot")),
     "lead":     dict(ore=[(176, 186, 204), (120, 130, 152), (80, 88, 108), (46, 52, 68)],    bar=[(170, 178, 194), (118, 126, 144), (82, 88, 104), (50, 54, 68)],    n=7, tool=1, gen=(9, 9, -16, 96, "uniform"),    ru=("Свинцовая руда", "Свинцовая руда в сланце", "Свинцовый блеск", "Свинцовый слиток"), en=("Lead Ore", "Deepslate Lead Ore", "Raw Lead", "Lead Ingot")),
     "lithium":  dict(ore=[(252, 212, 236), (230, 156, 200), (184, 108, 154), (124, 68, 106)], bar=[(250, 236, 244), (226, 196, 214), (180, 148, 168), (126, 100, 118)], n=6, tool=2, gen=(5, 4, 16, 112, "uniform"),    ru=("Литиевая руда", "Литиевая руда в сланце", "Литиевая слюда", "Литиевый слиток"), en=("Lithium Ore", "Deepslate Lithium Ore", "Raw Lithium", "Lithium Ingot")),
     "uranium":  dict(ore=[(220, 250, 124), (156, 212, 72), (96, 154, 46), (54, 98, 30)],     bar=[(196, 232, 140), (140, 184, 96), (92, 132, 64), (56, 84, 42)],     n=5, tool=3, gen=(4, 2, -64, -16, "trapezoid"), ru=("Урановая руда", "Урановая руда в сланце", "Урановая смолка", "Урановый слиток"), en=("Uranium Ore", "Deepslate Uranium Ore", "Raw Uranium", "Uranium Ingot")),
     "sulfur":   dict(ore=[(254, 240, 120), (236, 204, 64), (200, 160, 38), (144, 108, 24)],  bar=None,                                                              n=8, tool=1, gen=(10, 5, -48, 40, "uniform"),   ru=("Серная руда", "Серная руда в сланце", "Сера", None), en=("Sulphur Ore", "Deepslate Sulphur Ore", "Sulphur", None))}
silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
ru, en, blocks, flat = {}, {}, [], []
for i, (m, q) in enumerate(M.items()):
    pic(A + "textures/block/%s_ore.png" % m, ore(stone(5), q["ore"], 140 + i, q["n"])); pic(A + "textures/block/deepslate_%s_ore.png" % m, ore(slate(9), q["ore"], 140 + i, q["n"])); pic(A + "textures/item/raw_%s.png" % m, raw(q["ore"], 170 + i)); flat.append("raw_" + m)
    if q["bar"]: pic(A + "textures/item/%s_ingot.png" % m, ingot(q["bar"])); flat.append(m + "_ingot")
    for k, b in enumerate((m + "_ore", "deepslate_" + m + "_ore")):
        blocks.append(b); ru["block." + N[:-1] + "." + b] = q["ru"][k]; en["block." + N[:-1] + "." + b] = q["en"][k]
        put(A + "blockstates/%s.json" % b, {"variants": {"": {"model": N + "block/" + b}}}); put(A + "models/block/%s.json" % b, {"parent": "minecraft:block/cube_all", "textures": {"all": N + "block/" + b}}); put(A + "items/%s.json" % b, {"model": {"type": "minecraft:model", "model": N + "block/" + b}})
        drop = {"type": "minecraft:item", "name": N + "raw_" + m, "functions": ([{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2, "max": 4}, "add": False}] if m == "sulfur" else []) + [{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]}
        put(D + "loot_table/blocks/%s.json" % b, {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [{"type": "minecraft:item", "name": N + b, "conditions": [silk]}, drop]}]}], "random_sequence": N + "blocks/" + b})
    ru["item." + N[:-1] + ".raw_" + m] = q["ru"][2]; en["item." + N[:-1] + ".raw_" + m] = q["en"][2]
    if q["bar"]:
        g = m + "_ingot"; ru["item." + N[:-1] + "." + g] = q["ru"][3]; en["item." + N[:-1] + "." + g] = q["en"][3]
        for src in ("raw_" + m, m + "_ore", "deepslate_" + m + "_ore"):
            for kind, t in (("smelting", 200), ("blasting", 100)): put(D + "recipe/%s_from_%s_%s.json" % (g, kind, src), {"type": "minecraft:" + kind, "category": "misc", "group": g, "ingredient": N + src, "result": {"id": N + g}, "experience": 1.0, "cookingtime": t})
    size, cnt, lo, hi, sh = q["gen"]; st = lambda n: {"Name": N + n}
    put(D + "worldgen/configured_feature/%s_ore.json" % m, {"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0.0, "targets": [{"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:" + t}, "state": st(n)} for t, n in (("stone_ore_replaceables", m + "_ore"), ("deepslate_ore_replaceables", "deepslate_" + m + "_ore"))]}})
    put(D + "worldgen/placed_feature/%s_ore.json" % m, {"feature": N + m + "_ore", "placement": [{"type": "minecraft:count", "count": cnt}, {"type": "minecraft:in_square"}, {"type": "minecraft:height_range", "height": {"type": "minecraft:" + sh, "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}}, {"type": "minecraft:biome"}]})
for i in flat: put(A + "items/%s.json" % i, {"model": {"type": "minecraft:model", "model": N + "item/" + i}}); put(A + "models/item/%s.json" % i, {"parent": "minecraft:item/generated", "textures": {"layer0": N + "item/" + i}})
def more(path, names):                                      # a list somebody else began: ours go at its end, once
    o = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}; o["values"] += [n for n in names if n not in o["values"]]; put(path, o)
T = R + "data/minecraft/tags/block/"; more(T + "mineable/pickaxe.json", [N + b for b in blocks])
for tier, name in ((1, "needs_stone_tool"), (2, "needs_iron_tool"), (3, "needs_diamond_tool")): more(T + name + ".json", [N + b for b in blocks if M[b.replace("deepslate_", "").replace("_ore", "")]["tool"] == tier])
def tongue(path, words):                                     # the words go in after the line of the probe, where both the open and the closed tree have the same neighbours
    s = open(path, encoding="utf-8").read(); o = json.loads(s); new = {k: v for k, v in words.items() if k not in o}
    if not new: return
    L = s.split("\n"); a = [i for i, l in enumerate(L) if '"hud.monolith_f35b.probe_ores2"' in l][0]
    L[a + 1:a + 1] = ["  %s: %s," % (json.dumps(k, ensure_ascii=False), json.dumps(v, ensure_ascii=False)) for k, v in new.items()]; s = "\n".join(L); json.loads(s); open(path, "w", encoding="utf-8").write(s)
tongue(A + "lang/ru_ru.json", ru); tongue(A + "lang/en_us.json", en)
print(len(blocks), "blocks,", len(flat), "things")
if len(sys.argv) > 1:
    S = 8; L = ["textures/block/" + b for b in blocks] + ["textures/item/" + i for i in flat]; im = Image.new("RGB", (len(L) * 17 * S // 2 + S, 34 * S), (60, 70, 64))
    for i, p in enumerate(L): q = Image.open(A + p + ".png").convert("RGBA").resize((16 * S, 16 * S), 0); im.paste(q, ((i % ((len(L) + 1) // 2)) * 17 * S + S // 2, (i // ((len(L) + 1) // 2)) * 17 * S + S // 2), q)
    im.save(sys.argv[1])
