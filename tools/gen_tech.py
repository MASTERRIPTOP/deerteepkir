# -*- coding: utf-8 -*-
"""Everything the electronics need besides code: pictures of the machines, the system unit, the radar station, the chips and the parts,
the models and states of the blocks, their drops and recipes, the icons of the four programs and all the names. python3 gen_tech.py [sheet.png]"""
import json, math, os, random, sys
from PIL import Image, ImageDraw
import gen_life as G

A, D, N = G.A, G.D, G.N
rgb, mul, mix = G.rgb, G.mul, G.mix
STEEL, DARK, OLIVE = rgb(0x8E979C), rgb(0x2B3034), rgb(0x66704A)
GRADE = [None, rgb(0xC0803E), rgb(0xC8D2DA), rgb(0xF2C232)]            # bronze, silver, gold


# ------------------------------------------------------------------ blocks, 32 by 32, drawn dot by dot
def plate(c, seed, rivets=True, vents=None):
    r = random.Random(seed); im = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(im)
    for y in range(32):
        for x in range(32): im.putpixel((x, y), mul(c, 1 + (r.random() - .5) * .07 - (y / 32 - .5) * .10))
    d.rectangle((0, 0, 31, 0), fill=mul(c, 1.22)); d.rectangle((0, 0, 0, 31), fill=mul(c, 1.12)); d.rectangle((0, 31, 31, 31), fill=mul(c, .62)); d.rectangle((31, 0, 31, 31), fill=mul(c, .72))
    if rivets:
        for p in ((2, 2), (29, 2), (2, 29), (29, 29)): im.putpixel(p, mul(c, .55)); im.putpixel((p[0], p[1] - 1 if p[1] > 15 else p[1] + 1), mul(c, 1.25))
    if vents:
        x0, y0, x1, y1 = vents
        for y in range(y0, y1, 2): d.line((x0, y, x1, y), fill=mul(c, .45)); d.line((x0, y + 1, x1, y + 1), fill=mul(c, 1.12))
    return im


def window(im, box, glass, frame=DARK):
    d = ImageDraw.Draw(im); x0, y0, x1, y1 = box
    d.rectangle((x0 - 1, y0 - 1, x1 + 1, y1 + 1), fill=frame); d.rectangle(box, fill=glass)
    d.line((x0, y0, x1, y0), fill=mul(glass, 1.35)); d.line((x0, y0, x0, y1), fill=mul(glass, 1.2))


def panel(im, x, y, lamps):
    d = ImageDraw.Draw(im); d.rectangle((x, y, x + len(lamps) * 3, y + 3), fill=DARK)
    for i, c in enumerate(lamps): d.rectangle((x + 1 + i * 3, y + 1, x + 2 + i * 3, y + 2), fill=rgb(c))


def strip(frames):
    im = Image.new("RGBA", (32, 32 * len(frames)))
    for i, f in enumerate(frames): im.paste(f, (0, 32 * i))
    return im


def furnace(on, t=0):
    im = plate(rgb(0x7A8084), 3, vents=(4, 24, 27, 30)); d = ImageDraw.Draw(im)
    d.rectangle((3, 3, 28, 6), fill=mul(DARK, 1.3)); panel(im, 4, 3, (0x40E070 if on else 0x254030, 0xF0B040 if on else 0x403420, 0x303438))
    glow = rgb(0xFF9A2A) if on else rgb(0x2A1E18); window(im, (9, 9, 22, 21), mul(glow, .9 + .18 * math.sin(t * 1.57)) if on else glow)
    if on:
        for i in range(5): d.ellipse((12 + (i * 5 + t * 2) % 8, 19 - i * 2 - t % 2, 13 + (i * 5 + t * 2) % 8, 20 - i * 2 - t % 2), fill=rgb(0xFFE89A))   # a crystal being pulled out of the melt
        d.rectangle((15, 9, 16, 15 + t % 3), fill=rgb(0xFFF4C8))
    else: d.rectangle((15, 9, 16, 13), fill=rgb(0x6A7078))
    return im


def litho(on, t=0):
    im = plate(rgb(0xD9DEE0), 5); d = ImageDraw.Draw(im)
    d.rectangle((2, 2, 29, 5), fill=rgb(0x3A6EA8)); panel(im, 20, 2, (0x40E070 if on else 0x254030, 0x60B0FF if on else 0x203040))
    window(im, (5, 9, 26, 22), rgb(0xE8C83A) if on else rgb(0x4A4424))                                   # the yellow light of a clean room
    d.rectangle((11, 18, 20, 20), fill=rgb(0x8AA0B0)); d.ellipse((12, 16, 19, 19), fill=rgb(0x9AB8D8))     # the wafer on its table
    if on: x = 12 + (t * 2) % 8; d.line((x, 10, x, 17), fill=rgb(0xC060FF)); d.line((x - 1, 17, x + 1, 17), fill=rgb(0xF0C0FF))
    d.rectangle((4, 25, 27, 28), fill=mul(rgb(0xD9DEE0), .8)); d.line((6, 26, 25, 26), fill=rgb(0x3A6EA8))
    return im


def bench(on, t=0):
    im = plate(rgb(0x5E666C), 8, vents=(3, 26, 12, 30)); d = ImageDraw.Draw(im)
    window(im, (4, 7, 27, 21), rgb(0x1C2A22))
    d.rectangle((8, 15, 23, 20), fill=rgb(0x2E7A46)); d.line((8, 15, 23, 15), fill=rgb(0x4AA866))            # the board
    for i in range(4): d.rectangle((10 + i * 3, 17, 11 + i * 3, 18), fill=rgb(0x15181A))
    hx = 9 + ((t * 4) % 13 if on else 6); d.rectangle((5, 8, 26, 9), fill=rgb(0xB8C0C6)); d.rectangle((hx, 9, hx + 2, 13), fill=rgb(0xE0E6EA)); d.rectangle((hx, 13, hx + 2, 14), fill=rgb(0xF0B040) if on else rgb(0x6A7078))   # the head on its rail
    panel(im, 16, 25, (0x40E070 if on else 0x254030, 0xF04A3A if on and t % 2 else 0x402020, 0x303438, 0x60B0FF if on else 0x203040))
    return im


def unit_front():
    im = plate(rgb(0x24282C), 12, rivets=False); d = ImageDraw.Draw(im)
    for y in (4, 8): d.rectangle((6, y, 25, y + 2), fill=rgb(0x3A4046)); d.line((6, y, 25, y), fill=rgb(0x555C64))
    d.rectangle((6, 13, 25, 14), fill=rgb(0x15181A)); d.rectangle((22, 17, 24, 19), fill=rgb(0x40E070)); d.rectangle((17, 17, 19, 19), fill=rgb(0x3A8AE0)); d.ellipse((7, 16, 11, 20), fill=rgb(0x8E979C))
    for y in range(23, 30, 2): d.line((6, y, 25, y), fill=rgb(0x0E1012))
    return im


def radar_dish():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 7, 7), fill=rgb(0x7E8A6A))                                                        # a panel of the mirror: a mesh in a frame
    for i in range(1, 7, 2): d.line((i, 1, i, 6), fill=rgb(0x5A6650)); d.line((1, i, 6, i), fill=rgb(0x5A6650))
    d.rectangle((0, 0, 7, 0), fill=rgb(0xA8B490)); d.rectangle((0, 7, 7, 7), fill=rgb(0x4A543E))
    d.rectangle((0, 8, 7, 15), fill=rgb(0x555C52)); d.line((0, 8, 7, 8), fill=rgb(0x7E8A78)); d.rectangle((2, 11, 5, 12), fill=rgb(0xD8A030))   # the head
    d.rectangle((8, 8, 9, 15), fill=rgb(0x6A7268)); d.rectangle((10, 8, 15, 13), fill=rgb(0x3A403A)); d.rectangle((11, 9, 14, 12), fill=rgb(0x15181A))
    return im


def radar_base():
    im = plate(OLIVE, 21, vents=(6, 20, 25, 26)); d = ImageDraw.Draw(im)
    for x in range(0, 32, 6): d.polygon([(x, 3), (x + 3, 3), (x + 1, 6), (x - 2, 6)], fill=rgb(0xE0B020))
    d.rectangle((0, 2, 31, 2), fill=DARK); d.rectangle((0, 7, 31, 7), fill=DARK); panel(im, 12, 12, (0x40E070, 0x303438, 0xF0B040))
    return im


# ------------------------------------------------------------------ things in the hand
def pips(d, x, y, g, c=None):
    for i in range(g): d.ellipse((x + i * 22, y, x + i * 22 + 15, y + 15), fill=c or GRADE[g])


def wafer():
    im, d = G.new()
    for i in range(9): t = i / 8; d.ellipse((40 + 8 * t, 56 + 8 * t, 216 - 8 * t, 200 - 8 * t), fill=mix(rgb(0x6E7CA8), rgb(0xC8B8F0), t))
    d.ellipse((52, 66, 204, 190), fill=rgb(0x8A96C0))
    for x in range(64, 200, 18): d.line((x, 70, x, 186), fill=rgb(0x5C689A), width=3)
    for y in range(76, 186, 18): d.line((58, y, 198, y), fill=rgb(0x5C689A), width=3)
    d.chord((40, 56, 216, 200), 60, 120, fill=(0, 0, 0, 0)); d.pieslice((40, 40, 216, 200), 200, 250, fill=(255, 255, 255, 70))
    return im


def chip(g):
    im, d = G.new()
    for i in range(6):
        d.rectangle((62 + i * 24, 44, 74 + i * 24, 70), fill=rgb(0xC8CCD0)); d.rectangle((62 + i * 24, 186, 74 + i * 24, 212), fill=rgb(0x9AA0A6))
    G.box(d, 48, 78, 150, 100, 22, rgb(0x1B1E22)); d.ellipse((60, 90, 78, 108), fill=rgb(0x3A4046))
    d.rectangle((92, 112, 182, 150), fill=mul(GRADE[g], .9)); pips(d, 100, 124, g, rgb(0x1B1E22))
    return im


def cpu(g):
    im, d = G.new()
    d.rectangle((40, 60, 216, 208), fill=rgb(0x2E7A46)); d.rectangle((40, 60, 216, 66), fill=rgb(0x4AA866))
    for i in range(10): d.rectangle((48 + i * 17, 196, 56 + i * 17, 208), fill=rgb(0xE8C040)); d.rectangle((48 + i * 17, 60, 56 + i * 17, 70), fill=rgb(0xE8C040))
    G.box(d, 70, 86, 112, 86, 12, mul(GRADE[g], .95)); pips(d, 82, 116, g, rgb(0x2A2E32))
    return im


def ram(g):
    im, d = G.new()
    d.polygon([(24, 96), (232, 96), (232, 168), (24, 168)], fill=rgb(0x2E7A46)); d.rectangle((24, 96, 232, 102), fill=rgb(0x4AA866))
    for i in range(18): d.rectangle((30 + i * 11, 158, 37 + i * 11, 176), fill=rgb(0xE8C040))
    d.rectangle((122, 160, 132, 178), fill=(0, 0, 0, 0))
    for i in range(4): d.rectangle((38 + i * 48, 110, 74 + i * 48, 148), fill=rgb(0x1B1E22))
    d.rectangle((24, 86, 232, 98), fill=GRADE[g])
    return im


def ssd(g):
    im, d = G.new()
    G.box(d, 44, 70, 150, 118, 26, rgb(0x23272B))
    d.rectangle((60, 90, 178, 150), fill=rgb(0xE6EAEE)); d.rectangle((60, 90, 178, 104), fill=GRADE[g]); pips(d, 70, 118, g, rgb(0x23272B))
    for i in range(7): d.rectangle((58 + i * 12, 176, 64 + i * 12, 188), fill=rgb(0xE8C040))
    return im


def netcard(g):
    im, d = G.new()
    d.rectangle((60, 70, 226, 180), fill=rgb(0x2E7A46)); d.rectangle((60, 70, 226, 76), fill=rgb(0x4AA866))
    d.rectangle((28, 50, 52, 206), fill=rgb(0xC8CCD0)); d.rectangle((28, 50, 36, 206), fill=rgb(0xE6EAEE))
    d.rectangle((52, 88, 104, 138), fill=rgb(0x9AA0A6)); d.rectangle((60, 96, 96, 132), fill=rgb(0x15181A))
    for i in range(8): d.rectangle((126 + i * 12, 180, 133 + i * 12, 198), fill=rgb(0xE8C040))
    d.rectangle((126, 92, 176, 128), fill=rgb(0x1B1E22)); d.rectangle((186, 92, 212, 104), fill=GRADE[g]); G.ball(d, 198, 148, 10, 10, rgb(0x40E070))
    return im


def cable():
    im, d = G.new(); blue = rgb(0x2A7AD8)
    for i in range(5): d.arc((50 + i * 6, 70 + i * 6, 206 - i * 6, 206 - i * 6), 20, 320, fill=mul(blue, .8 + .1 * i), width=14)
    G.rod(d, 186, 96, 222, 56, 18, blue, cap=False); G.box(d, 198, 30, 36, 28, 10, rgb(0xE6EAEE)); d.rectangle((206, 22, 226, 30), fill=rgb(0xE8C040))
    return im


def icon(top, bot, draw):
    n = 48; im = Image.new("RGBA", (n * 8, n * 8), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    for y in range(n * 8): d.line((0, y, n * 8, y), fill=tuple(int(top[i] + (bot[i] - top[i]) * y / (n * 8)) for i in range(3)) + (255,))
    mask = Image.new("L", (n * 8, n * 8), 0); ImageDraw.Draw(mask).rounded_rectangle((8, 8, n * 8 - 8, n * 8 - 8), 80, fill=255); im.putalpha(mask)
    draw(ImageDraw.Draw(im), (250, 246, 236, 255)); return im.resize((n, n), Image.LANCZOS)


def icons():
    def call(d, w):
        d.rounded_rectangle((150, 70, 234, 314), 22, fill=w); d.rectangle((166, 104, 218, 250), fill=(206, 60, 56, 255)); d.ellipse((180, 268, 204, 292), fill=(206, 60, 56, 255))
        for r in (60, 96): d.arc((250 - r, 110 - r, 250 + r, 110 + r), 300, 30, fill=w, width=16)
    def dispatch(d, w):
        d.arc((92, 80, 292, 300), 180, 360, fill=w, width=26); d.rounded_rectangle((80, 180, 124, 268), 16, fill=w); d.rounded_rectangle((260, 180, 304, 268), 16, fill=w)
        d.arc((150, 200, 290, 320), 20, 110, fill=w, width=14); d.ellipse((176, 290, 216, 322), fill=w)
    def radar(d, w):
        for r in (130, 86, 42): d.ellipse((192 - r, 192 - r, 192 + r, 192 + r), outline=w, width=12)
        d.pieslice((62, 62, 322, 322), 280, 330, fill=(250, 246, 236, 150)); d.line((192, 192, 290, 106), fill=w, width=14); d.ellipse((236, 220, 264, 248), fill=(240, 90, 70, 255))
    def devices(d, w):
        d.rounded_rectangle((120, 120, 264, 264), 18, fill=w); d.rectangle((156, 156, 228, 228), fill=(60, 70, 80, 255))
        for i in range(4):
            for a, b in (((138 + i * 34, 76), (152 + i * 34, 120)), ((138 + i * 34, 264), (152 + i * 34, 308)), ((76, 138 + i * 34), (120, 152 + i * 34)), ((264, 138 + i * 34), (308, 152 + i * 34))): d.rectangle((a[0], a[1], b[0], b[1]), fill=w)
    return {"call": icon((224, 84, 74), (150, 36, 44), call), "dispatch": icon((70, 132, 204), (34, 70, 132), dispatch), "radar": icon((48, 150, 110), (18, 78, 60), radar), "devices": icon((120, 128, 140), (58, 64, 74), devices)}


# ------------------------------------------------------------------ files
def write_models():
    def states(b, on=True):
        v = {}
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            for lit in ((False, True) if on else (None,)):
                m = {"model": N + "block/" + b + ("_on" if lit else "")}
                if y: m["y"] = y
                v["facing=%s" % f + ("" if lit is None else ",lit=%s" % str(lit).lower())] = m
        G.put(A + "blockstates/%s.json" % b, {"variants": v})
        G.put(A + "items/%s.json" % b, {"model": {"type": "minecraft:model", "model": N + "block/" + b}})
        G.put(D + "loot_table/blocks/%s.json" % b, {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": N + b}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for b, side in (("crystal_furnace", "tech_side_dark"), ("lithograph", "tech_side_white"), ("chip_bench", "tech_side")):
        for on in ("", "_on"):
            G.put(A + "models/block/%s%s.json" % (b, on), {"parent": "minecraft:block/orientable_with_bottom", "textures": {"top": N + "block/tech_top", "bottom": N + "block/tech_side", "side": N + "block/" + side, "front": N + "block/%s_front%s" % (b, on)}})
        states(b)
    def el(a, b, t, front=None):
        f = {}
        for face in ("north", "south", "east", "west", "up", "down"):
            w = abs(b[0 if face in ("north", "south", "up", "down") else 2] - a[0 if face in ("north", "south", "up", "down") else 2]); h = abs(b[1] - a[1]) if face not in ("up", "down") else abs(b[2] - a[2])
            f[face] = {"texture": "#" + (front if front and face == "north" else t), "uv": [0, 0, 16, 16] if front and face == "north" else [0, 0, min(16, max(1, w)), min(16, max(1, h))]}
        return {"from": a, "to": b, "faces": f}
    G.put(A + "models/block/pc_unit.json", {"parent": "minecraft:block/block", "textures": {"s": N + "block/unit_side", "f": N + "block/unit_front", "particle": N + "block/unit_side"}, "elements": [el([4, 0, 1], [12, 15, 15], "s", "f"), el([4.5, 0, 1.5], [5.5, 0.6, 3], "s"), el([10.5, 0, 13], [11.5, 0.6, 14.5], "s")]})
    states("pc_unit", on=False)
    G.put(A + "models/block/radar_station.json", {"parent": "minecraft:block/block", "textures": {"b": N + "block/radar_base", "s": N + "block/tech_side", "particle": N + "block/radar_base"}, "elements": [el([1, 0, 1], [15, 6, 15], "b"), el([6, 6, 6], [10, 16, 10], "s"), el([4.5, 5.5, 4.5], [11.5, 7, 11.5], "s")]})
    states("radar_station", on=False)


def write_recipes():
    q = lambda s: s if ":" in s or s.startswith("#") else N + s
    def shaped(name, out, count, pat, /, **k): G.put(D + "recipe/%s.json" % name, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pat, "key": {a: q(v) for a, v in k.items()}, "result": {"id": N + out, "count": count}})
    shaped("crystal_furnace", "crystal_furnace", 1, ["iii", "ibi", "ccc"], i="minecraft:iron_ingot", b="minecraft:blast_furnace", c="minecraft:copper_ingot")
    shaped("lithograph", "lithograph", 1, ["igi", "rdr", "iii"], i="minecraft:iron_ingot", g="minecraft:glass", r="minecraft:redstone", d="minecraft:diamond")
    shaped("chip_bench", "chip_bench", 1, ["ipi", "rtr", "iii"], i="minecraft:iron_ingot", p="minecraft:piston", r="minecraft:redstone", t="minecraft:crafting_table")
    shaped("pc_unit", "pc_unit", 1, ["iii", "igr", "iii"], i="minecraft:iron_ingot", g="minecraft:glass_pane", r="minecraft:redstone")
    shaped("radar_station", "radar_station", 1, ["rir", " i ", "ibi"], i="minecraft:iron_ingot", r="minecraft:redstone", b="part_board")
    shaped("net_cable", "net_cable", 1, ["c c", " s ", "c c"], c="minecraft:copper_ingot", s="minecraft:string")
    names = ["crystal_furnace", "lithograph", "chip_bench", "pc_unit", "radar_station", "net_cable"]                 # the recipe book shows them to whoever has held quartz, redstone or a board
    has = lambda what: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": what}]}}
    crit = {"has_quartz": has("minecraft:quartz"), "has_redstone": has("minecraft:redstone"), "has_board": has(N + "part_board")}
    for n in names: crit["has_" + n] = {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": N + n}}
    G.put(D + "advancement/recipes/tech.json", {"parent": "minecraft:recipes/root", "criteria": crit, "requirements": [list(crit)], "rewards": {"recipes": [N + n for n in names]}})


TECH = """# What the machines of the chip line make: machine, name of the recipe, what comes out, how many, seconds, what goes in.
# Names without a colon are things of this mod.
crystal_furnace wafer_quartz wafer 2 20 minecraft:quartz=2 minecraft:coal=1
crystal_furnace wafer_sand wafer 1 30 minecraft:sand=8 minecraft:coal=2
lithograph chip_1 chip_1 2 15 wafer=1 minecraft:redstone=4 minecraft:copper_ingot=1
lithograph chip_2 chip_2 1 30 wafer=1 minecraft:redstone=4 minecraft:gold_ingot=1 minecraft:glowstone_dust=2
lithograph chip_3 chip_3 1 60 wafer=2 minecraft:redstone=6 minecraft:gold_ingot=2 minecraft:diamond=1 minecraft:amethyst_shard=2
chip_bench cpu_1 cpu_1 1 20 part_board=1 chip_1=2
chip_bench ram_1 ram_1 1 20 part_board=1 chip_1=2 minecraft:copper_ingot=1
chip_bench ssd_1 ssd_1 1 20 part_board=1 chip_1=3
chip_bench netcard_1 netcard_1 1 20 part_board=1 chip_1=1 minecraft:copper_ingot=2
chip_bench cpu_2 cpu_2 1 40 part_board=1 chip_2=2 chip_1=2
chip_bench ram_2 ram_2 1 40 part_board=1 chip_2=2 minecraft:copper_ingot=2
chip_bench ssd_2 ssd_2 1 40 part_board=1 chip_2=3
chip_bench netcard_2 netcard_2 1 40 part_board=1 chip_2=1 chip_1=1 minecraft:copper_ingot=3
chip_bench cpu_3 cpu_3 1 80 part_board=2 chip_3=2 chip_2=2
chip_bench ram_3 ram_3 1 80 part_board=2 chip_3=2 minecraft:gold_ingot=1
chip_bench ssd_3 ssd_3 1 80 part_board=2 chip_3=3
chip_bench netcard_3 netcard_3 1 80 part_board=2 chip_3=1 chip_2=2 minecraft:gold_ingot=1
"""

RU = {"cpu": "Процессор", "ram": "Память", "ssd": "Накопитель SSD", "netcard": "Сетевая плата"}
EN = {"cpu": "Processor", "ram": "Memory", "ssd": "SSD drive", "netcard": "Network card"}
GIVES_RU = {"cpu": ["радар перерисовывается раз в 2 с", "радар перерисовывается раз в секунду", "радар перерисовывается четыре раза в секунду"], "ram": ["радар держит 8 целей", "радар держит 24 цели", "радар держит 64 цели"],
            "ssd": ["след цели 4 отметки, 20 вызовов в журнале", "след цели 12 отметок, 100 вызовов в журнале", "след цели 30 отметок, 500 вызовов в журнале"], "netcard": ["4 устройства до 48 м", "12 устройств до 160 м", "32 устройства до 512 м"]}
GIVES_EN = {"cpu": ["the radar is drawn anew every 2 s", "the radar is drawn anew every second", "the radar is drawn anew four times a second"], "ram": ["the radar holds 8 targets", "the radar holds 24 targets", "the radar holds 64 targets"],
            "ssd": ["a trail of 4 marks, 20 calls kept", "a trail of 12 marks, 100 calls kept", "a trail of 30 marks, 500 calls kept"], "netcard": ["4 devices up to 48 m", "12 devices up to 160 m", "32 devices up to 512 m"]}
LANG = """
itemGroup.monolith_f35b.tech|MONOLITH: электроника|MONOLITH: electronics
block.monolith_f35b.crystal_furnace|Кристаллизатор|Crystal furnace
block.monolith_f35b.lithograph|Литограф|Lithograph
block.monolith_f35b.chip_bench|Монтажный станок|Assembly bench
block.monolith_f35b.pc_unit|Системный блок|System unit
block.monolith_f35b.radar_station|Радиолокационная станция|Radar station
item.monolith_f35b.wafer|Кремниевая пластина|Silicon wafer
item.monolith_f35b.wafer.tip|Растёт в кристаллизаторе из кварца. На литографе из неё печатают микрочипы.|Grown in the crystal furnace from quartz. The lithograph prints microchips on it.
item.monolith_f35b.chip_1|Микрочип I|Microchip I
item.monolith_f35b.chip_1.tip|Печатается на литографе. На монтажном станке из чипов и платы собирают части компьютера.|Printed on the lithograph. The assembly bench makes computer parts of chips and a board.
item.monolith_f35b.chip_2|Микрочип II|Microchip II
item.monolith_f35b.chip_2.tip|Быстрее и дороже первого: для частей второго класса.|Faster and dearer than the first: for parts of the second grade.
item.monolith_f35b.chip_3|Микрочип III|Microchip III
item.monolith_f35b.chip_3.tip|Лучшее, что печатает литограф: для частей третьего класса.|The best the lithograph prints: for parts of the third grade.
item.monolith_f35b.net_cable|Сетевой кабель|Network cable
item.monolith_f35b.net_cable.tip|Сначала коснись системного блока, потом радара, пусковой ПВО, сирены, радио или экрана. Повторное касание отключает. Не расходуется.|Touch the system unit first, then a radar, an air-defence launcher, a siren, a radio or a screen. A second touch lets go. It is not used up.
hud.monolith_f35b.cable_unit|Кабель запомнил этот блок. Теперь коснись устройства|The cable remembers this unit. Now touch a device
hud.monolith_f35b.cable_first|Сначала коснись кабелем системного блока|Touch a system unit with the cable first
hud.monolith_f35b.cable_on|Подключено: %s из %s|Joined: %s of %s
hud.monolith_f35b.cable_off|Отключено|Let go
hud.monolith_f35b.cable_no_card|В блоке нет сетевой платы|The unit has no network card
hud.monolith_f35b.cable_full|Плата держит только %s устройств: нужна лучше|The card holds only %s devices: a better one is needed
hud.monolith_f35b.cable_far|Слишком далеко: плата достаёт на %s м|Too far: the card reaches %s m
hud.monolith_f35b.radar_needs|Станция работает через системный блок: подключи её сетевым кабелем|The station works through a system unit: join it with the network cable
"""


def lang():
    s = LANG
    for p in ("cpu", "ram", "ssd", "netcard"):
        for g in (1, 2, 3):
            s += "item.monolith_f35b.%s_%d|%s %s|%s %s\n" % (p, g, RU[p], "I" * g, EN[p], "I" * g)
            s += "item.monolith_f35b.%s_%d.tip|Ставится в системный блок: %s.|Goes into a system unit: %s.\n" % (p, g, GIVES_RU[p][g - 1], GIVES_EN[p][g - 1])
    return s


if __name__ == "__main__":
    made = {}
    def save(n, im): im.save(A + "textures/block/%s.png" % n); made[n] = im
    save("tech_side", plate(rgb(0x5E666C), 30, vents=(6, 8, 25, 14))); save("tech_side_dark", plate(rgb(0x7A8084), 31, vents=(6, 20, 25, 28))); save("tech_side_white", plate(rgb(0xD9DEE0), 32)); save("tech_top", plate(rgb(0x4A5258), 33, vents=(8, 8, 23, 23)))
    for n, f in (("crystal_furnace", furnace), ("lithograph", litho), ("chip_bench", bench)):
        save(n + "_front", f(False)); s = strip([f(True, t) for t in range(4)]); s.save(A + "textures/block/%s_front_on.png" % n); made[n + "_on"] = s.crop((0, 0, 32, 32))
        open(A + "textures/block/%s_front_on.png.mcmeta" % n, "w").write(json.dumps({"animation": {"frametime": 5}}) + "\n")
    save("unit_front", unit_front()); save("unit_side", plate(rgb(0x30353A), 34, rivets=False, vents=(8, 6, 23, 16))); save("radar_base", radar_base())
    radar_dish().save(A + "textures/entity/radar_dish.png"); made["dish"] = radar_dish().resize((32, 32), Image.NEAREST)
    items = {"wafer": wafer(), "net_cable": cable()}
    for g in (1, 2, 3): items.update({"chip_%d" % g: chip(g), "cpu_%d" % g: cpu(g), "ram_%d" % g: ram(g), "ssd_%d" % g: ssd(g), "netcard_%d" % g: netcard(g)})
    for n, big in items.items(): im = G.sprite(big); im.save(A + "textures/item/%s.png" % n); G.item_flat(n); made[n] = im
    for n, im in icons().items(): im.save(A + "textures/os/icon/%s.png" % n); made["icon " + n] = im
    write_models(); write_recipes(); open(D + "tech.txt", "w", encoding="utf-8").write(TECH)
    G.LANG = lang(); G.write_lang()
    if len(sys.argv) > 1:
        cols = 10; names = list(made); sheet = Image.new("RGBA", (cols * 200, ((len(names) + cols - 1) // cols) * 200), (58, 68, 78, 255))
        for i, n in enumerate(names):
            im = made[n].convert("RGBA"); z = max(1, 192 // im.width); b = im.resize((im.width * z, im.height * z), Image.NEAREST); sheet.paste(b, (i % cols * 200 + 4, i // cols * 200 + 4), b)
        sheet.convert("RGB").save(sys.argv[1])
    print(len(made), "pictures")
