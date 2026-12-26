# -*- coding: utf-8 -*-
"""Everything the parachute, the aqualung and the headlamp need besides code: the cloth of the canopies, the sheet of the worn pieces,
the three things in the hand, the compressor, the shining air, the recipes and all the names. python3 gen_kit.py [sheet.png]"""
import json, math, random, sys
from PIL import Image, ImageDraw
import gen_life as G
import gen_tech as T

A, D, N = G.A, G.D, G.N
rgb, mul, mix = G.rgb, G.mul, G.mix


def noise(im, box, seed, k=.06):
    r = random.Random(seed); x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1): im.putpixel((x, y), mul(im.getpixel((x, y)), 1 + (r.random() - .5) * k))


# ------------------------------------------------------------------ the cloth, 64 by 64
def canopy():
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    slate, green, white = rgb(0x2A3138), rgb(0x35C487), rgb(0xE8EEEA)
    cells = [slate, white, slate, green, green, green, slate, white, slate]
    for i, c in enumerate(cells):                                                             # the upper skin: nine cells, the nose at the top
        x0, x1 = round(i * 64 / 9), round((i + 1) * 64 / 9) - 1
        for y in range(28): d.line((x0, y, x1, y), fill=mul(c, 1.10 - .22 * y / 27))
        d.line((x0, 0, x0, 27), fill=mul(c, .62)); d.line((x1, 0, x1, 27), fill=mul(c, .80))
        for y in (9, 18): d.line((x0 + 1, y, x1 - 1, y), fill=mul(c, .90))
    d.line((0, 27, 63, 27), fill=mul(slate, .6)); d.line((0, 0, 63, 0), fill=mul(white, .75))
    for i, c in enumerate(cells):                                                             # the lower skin: paler, the colours only as edges
        x0, x1 = round(i * 64 / 9), round((i + 1) * 64 / 9) - 1; base = mix(rgb(0xC9D2CE), c, .22)
        for y in range(28, 44): d.line((x0, y, x1, y), fill=mul(base, 1.02 - .12 * (y - 28) / 15))
        d.line((x0, 28, x0, 43), fill=mul(base, .7))
        for y in (33, 38): d.point((x0 + 2, y), fill=mul(base, .6)); d.point((x1 - 2, y), fill=mul(base, .6))                       # where the lines are sewn on
    d.rectangle((0, 44, 15, 47), fill=rgb(0x14181B)); d.rectangle((16, 44, 19, 47), fill=rgb(0xD6DCD8)); d.rectangle((20, 44, 23, 47), fill=rgb(0x5F6A45))
    for x0, c in ((0, rgb(0xEDEFE8)), (32, rgb(0xF07A1E))):                                   # the gores of the round one, the top of the dome at the top
        for y in range(48, 64): d.line((x0, y, x0 + 31, y), fill=mul(c, 1.06 - .16 * (y - 48) / 15))
        for y in (51, 54, 57, 60): d.line((x0, y, x0 + 31, y), fill=mul(c, .86))
        d.line((x0, 48, x0, 63), fill=mul(c, .66)); d.line((x0 + 31, 48, x0 + 31, 63), fill=mul(c, .66)); d.line((x0, 63, x0 + 31, 63), fill=mul(c, .6))
    noise(im, (0, 0, 64, 44), 4, .05); noise(im, (0, 48, 64, 64), 5, .05)
    return im


def gear():
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    def tile(x, y, c, w=16, h=16): d.rectangle((x, y, x + w - 1, y + h - 1), fill=c); d.line((x, y, x + w - 1, y), fill=mul(c, 1.25)); d.line((x, y + h - 1, x + w - 1, y + h - 1), fill=mul(c, .62)); d.line((x, y, x, y + h - 1), fill=mul(c, 1.1)); d.line((x + w - 1, y, x + w - 1, y + h - 1), fill=mul(c, .72))
    tile(0, 0, rgb(0x22262A));                                                               # the cloth of the container, stitched
    for i in range(2, 14, 2): d.point((i, 3), fill=rgb(0x4A5258)); d.point((i, 12), fill=rgb(0x4A5258))
    d.rectangle((5, 6, 10, 9), fill=rgb(0x2E3439)); noise(im, (0, 0, 16, 16), 1, .10)
    tile(16, 0, rgb(0x5F6A45));                                                              # webbing
    for y in range(1, 15, 2): d.line((17, y, 30, y), fill=rgb(0x525C3B))
    d.rectangle((22, 6, 25, 9), fill=rgb(0xB9C0C4))
    for x in range(32, 48):                                                                  # the paint of the tank: round, yellow, a black band
        k = 1.15 - 1.0 * abs((x - 32) / 15 - .38) ** 1.4
        for y in range(16): im.putpixel((x, y), mul(rgb(0xF2C21E), max(.55, k)))
    for x in range(32, 48): im.putpixel((x, 3), mul(rgb(0x1B1E22), 1)); im.putpixel((x, 4), mul(rgb(0x1B1E22), 1)); im.putpixel((x, 13), mul(rgb(0x9A7C12), 1))
    tile(48, 0, rgb(0xB9C0C4)); d.line((50, 5, 61, 5), fill=rgb(0xE8ECEE)); d.line((50, 10, 61, 10), fill=rgb(0x7E878C)); noise(im, (48, 0, 64, 16), 2, .08)
    tile(0, 16, rgb(0x191B1E)); noise(im, (0, 16, 16, 32), 3, .12)                            # rubber
    for y in range(16, 32):                                                                  # the glass of the mask
        for x in range(16, 32): im.putpixel((x, y), mix(rgb(0x2E6E9A), rgb(0x8ED0F0), max(0, 1 - ((x - 20) ** 2 + (y - 19) ** 2) ** .5 / 13)))
    d.line((18, 18, 24, 17), fill=rgb(0xE4F6FF)); d.rectangle((23, 16, 24, 31), fill=rgb(0x191B1E)); d.rectangle((16, 16, 31, 16), fill=rgb(0x191B1E)); d.rectangle((16, 31, 31, 31), fill=rgb(0x191B1E))
    tile(32, 16, rgb(0x1E63B4))                                                              # the blade of a fin, ribbed
    for x in (35, 39, 43): d.line((x, 17, x, 30), fill=rgb(0x15191C))
    d.line((33, 29, 46, 29), fill=rgb(0x3A8AE0))
    tile(48, 16, rgb(0x2B3034), 8, 8); d.point((50, 18), fill=rgb(0x555C64))                 # the housing of the lamp
    d.rectangle((56, 16, 63, 23), fill=rgb(0x1B1E22)); d.ellipse((57, 17, 62, 22), fill=rgb(0x6A7680)); d.point((58, 18), fill=rgb(0xA8B4BC))                      # its lens, dark
    d.rectangle((48, 24, 55, 31), fill=rgb(0x54503A)); d.ellipse((48, 24, 55, 31), fill=rgb(0xFFE9A0)); d.ellipse((49, 25, 54, 30), fill=rgb(0xFFF7D8)); d.ellipse((50, 26, 53, 29), fill=rgb(0xFFFFFF))   # and lit
    tile(56, 24, rgb(0xD8322A), 8, 8)                                                        # the red handle
    return im


# ------------------------------------------------------------------ in the hand
def parachute():
    im, d = G.new()
    for i in range(7):                                                                       # a little canopy over the rig
        c = [rgb(0x2A3138), rgb(0xE8EEEA), rgb(0x35C487), rgb(0x35C487), rgb(0x35C487), rgb(0xE8EEEA), rgb(0x2A3138)][i]
        a0, a1 = 200 + i * 20, 220 + i * 20; d.pieslice((28, 18, 228, 150), a0, a1, fill=c)
    d.pieslice((40, 52, 216, 170), 180, 360, fill=(0, 0, 0, 0)); d.rectangle((20, 84, 236, 150), fill=(0, 0, 0, 0))
    for x in (44, 84, 128, 172, 212): d.line((x, 82 - abs(x - 128) * .08, 128, 150), fill=rgb(0xC8D0CC), width=3)
    G.box(d, 78, 146, 96, 88, 18, rgb(0x24282C)); d.rectangle((86, 196, 166, 226), fill=rgb(0x5F6A45)); d.rectangle((92, 152, 160, 176), fill=rgb(0x30363B))
    d.rectangle((150, 180, 170, 192), fill=rgb(0xD8322A)); d.rectangle((82, 180, 100, 192), fill=rgb(0xB9C0C4))
    return im


def aqualung():
    im, d = G.new()
    for i in range(10): t = i / 9; d.rounded_rectangle((70 + 22 * t, 60, 150 - 14 * t, 226), 30, fill=mul(rgb(0xF2C21E), .68 + .5 * t))
    d.rectangle((70, 96, 150, 110), fill=rgb(0x1B1E22)); d.rounded_rectangle((92, 30, 128, 66), 8, fill=rgb(0xB9C0C4)); d.rectangle((84, 42, 136, 54), fill=rgb(0x8A9298))
    d.arc((104, 10, 214, 130), 180, 20, fill=rgb(0x15181A), width=11); d.arc((150, 60, 214, 150), 340, 110, fill=rgb(0x15181A), width=11)
    d.rounded_rectangle((150, 136, 232, 190), 14, fill=rgb(0x15181A)); d.rounded_rectangle((158, 144, 224, 182), 9, fill=rgb(0x4A9AC8)); d.line((166, 152, 190, 148), fill=rgb(0xD8F2FF), width=5); d.rectangle((188, 144, 194, 182), fill=rgb(0x15181A))
    d.polygon([(160, 200), (230, 206), (236, 232), (156, 228)], fill=rgb(0x1E63B4)); d.line((176, 204, 174, 228), fill=rgb(0x15191C), width=4); d.line((204, 206, 204, 230), fill=rgb(0x15191C), width=4)
    return im


def headlamp():
    im, d = G.new()
    d.polygon([(150, 96), (246, 40), (246, 200), (150, 150)], fill=(255, 236, 150, 90))                                                                # what it throws
    d.ellipse((26, 70, 200, 196), outline=rgb(0x5F6A45), width=24); d.arc((26, 70, 200, 196), 200, 340, fill=rgb(0x74805A), width=8)
    d.line((112, 72, 112, 44), fill=rgb(0x5F6A45), width=20)
    G.box(d, 104, 92, 66, 62, 16, rgb(0x2B3034)); d.ellipse((116, 100, 164, 148), fill=rgb(0xFFE9A0)); d.ellipse((126, 108, 156, 138), fill=rgb(0xFFFBE8)); d.rectangle((120, 82, 150, 92), fill=rgb(0x3A4046))
    return im


def compressor(on=False):
    im = T.plate(rgb(0xB04A32), 41, vents=(4, 24, 14, 30)); d = ImageDraw.Draw(im)
    d.ellipse((5, 5, 19, 19), fill=rgb(0x1B1E22)); d.ellipse((6, 6, 18, 18), fill=rgb(0xE8ECEE)); d.line((12, 12, 16, 8), fill=rgb(0xD8322A)); d.point((12, 12), fill=rgb(0x1B1E22))     # the gauge
    for a in range(200, 341, 35): d.point((12 + round(5 * math.cos(math.radians(a))), 12 + round(5 * math.sin(math.radians(a)))), fill=rgb(0x1B1E22))
    d.rectangle((22, 6, 28, 20), fill=rgb(0xF2C21E)); d.rectangle((22, 9, 28, 10), fill=rgb(0x1B1E22)); d.rectangle((24, 3, 26, 6), fill=rgb(0xB9C0C4))                               # a tank being filled
    d.line((25, 20, 25, 24), fill=rgb(0x15181A)); d.line((18, 24, 25, 24), fill=rgb(0x15181A)); d.rectangle((17, 23, 19, 29), fill=rgb(0xB9C0C4))
    T.panel(im, 21, 26, (0x40E070, 0x303438))
    return im


LANG = """
itemGroup.monolith_f35b.kit|MONOLITH: снаряжение|MONOLITH: kit
key.monolith_f35b.headlamp|Налобный фонарь|Headlamp
item.monolith_f35b.parachute|Парашют|Parachute
item.monolith_f35b.parachute.tip|Носится в карманах. В падении прыжок раскрывает купол; лети туда, куда смотришь. Вперёд: быстрее, назад: тормоз, прыжок перед землёй: подушка. Присесть и прыжок: отцепка, запасной выйдет сам. После прыжка уложи: зажми «использовать» на земле.|Carried in the pockets. Falling, jump opens the canopy; it flies where you look. Forward: faster, back: brake, jump before the ground: flare. Sneak and jump: cut away, the reserve follows. Pack it after a jump: hold use on the ground.
item.monolith_f35b.aqualung|Акваланг|Aqualung
item.monolith_f35b.aqualung.tip|Баллон, маска и ласты. Носится в карманах: под водой дышишь, пока есть воздух, и плывёшь быстрее. Чем глубже, тем быстрее уходит воздух. Заправляется у компрессора.|A tank, a mask and fins. Carried in the pockets: you breathe under water while the air lasts and swim faster. The deeper, the faster the air goes. A compressor fills it.
item.monolith_f35b.headlamp|Налобный фонарь|Headlamp
item.monolith_f35b.headlamp.tip|Носится в карманах. Светит туда, куда смотришь, и под водой тоже. Включается клавишей %s или «использовать» с фонарём в руке.|Carried in the pockets. It lights what you look at, under water too. Switched with %s, or by using it in the hand.
block.monolith_f35b.compressor|Компрессор|Compressor
block.monolith_f35b.glow|Свет фонаря|Lamp light
info.monolith_f35b.rig_packed|Уложен: основной и запасной|Packed: main and reserve
info.monolith_f35b.rig_main|Основной раскрыт: надо уложить|The main is out: pack it
info.monolith_f35b.rig_both|Раскрыты оба купола: надо уложить|Both canopies are out: pack it
info.monolith_f35b.air|Воздух: %s%% (у поверхности %s мин)|Air: %s%% (%s min at the surface)
info.monolith_f35b.lamp_on|Включён|On
info.monolith_f35b.lamp_off|Выключен|Off
hud.monolith_f35b.rig_ready|Парашют уложен. В падении нажми прыжок|The parachute is packed. Falling, press jump
hud.monolith_f35b.rig_ground|Укладывать можно только стоя на земле|It can only be packed standing on the ground
hud.monolith_f35b.rig_packed|Парашют уложен|The parachute is packed
hud.monolith_f35b.rig_empty|Оба купола уже раскрыты: парашют надо уложить|Both canopies are out: the parachute has to be packed
hud.monolith_f35b.air_full|Баллон полон|The tank is full
hud.monolith_f35b.air_filled|Баллон: %s%%|Tank: %s%%
"""

FACTORY = """parachute arms 8 minecraft:white_wool=8 minecraft:string=12 part_steel=1
aqualung arms 8 part_steel=3 part_board=1 minecraft:glass_pane=1 minecraft:leather=2
headlamp arms 3 part_board=1 minecraft:glowstone_dust=2 minecraft:leather=1
"""


if __name__ == "__main__":
    made = {}
    c = canopy(); c.save(A + "textures/entity/canopy.png"); made["canopy"] = c
    k = gear(); k.save(A + "textures/entity/kit.png"); made["kit"] = k
    for n, big in (("parachute", parachute()), ("aqualung", aqualung()), ("headlamp", headlamp())):
        im = G.sprite(big); im.save(A + "textures/item/%s.png" % n); G.item_flat(n); made[n] = im
    f = compressor(); f.save(A + "textures/block/compressor_front.png"); made["compressor"] = f
    G.put(A + "models/block/compressor.json", {"parent": "minecraft:block/orientable_with_bottom", "textures": {"top": N + "block/tech_top", "bottom": N + "block/tech_side", "side": N + "block/tech_side", "front": N + "block/compressor_front"}})
    v = {}
    for face, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)): v["facing=" + face] = {"model": N + "block/compressor", **({"y": y} if y else {})}
    G.put(A + "blockstates/compressor.json", {"variants": v})
    G.put(A + "items/compressor.json", {"model": {"type": "minecraft:model", "model": N + "block/compressor"}})
    G.put(D + "loot_table/blocks/compressor.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": N + "compressor"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    G.put(D + "recipe/compressor.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["iii", "ipi", "ibi"], "key": {"i": "minecraft:iron_ingot", "p": "minecraft:piston", "b": "minecraft:bucket"}, "result": {"id": N + "compressor", "count": 1}})
    G.put(A + "blockstates/glow.json", {"variants": {"": {"model": "minecraft:block/air"}}})
    G.LANG = LANG; G.write_lang()
    p = D + "factory.txt"; s = open(p, encoding="utf-8").read()
    if "\nparachute " not in s:
        i = s.index("\n", s.index("\ndetonator ") + 1) + 1; s = s[:i] + FACTORY + s[i:]; open(p, "w", encoding="utf-8").write(s)
    if len(sys.argv) > 1:
        names = list(made); sheet = Image.new("RGBA", (len(names) * 264, 264), (58, 68, 78, 255))
        for i, n in enumerate(names):
            im = made[n].convert("RGBA"); z = max(1, 256 // im.width); b = im.resize((im.width * z, im.height * z), Image.NEAREST); sheet.paste(b, (i * 264 + 4, 4), b)
        sheet.convert("RGB").save(sys.argv[1])
    print(len(made), "pictures")
