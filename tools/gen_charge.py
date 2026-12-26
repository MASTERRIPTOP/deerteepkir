# -*- coding: utf-8 -*-
"""Pictures, item models and names for the charges that wait for a button: a block of C-4, the detonator, the sticky grenade of the Bulldog.
python3 gen_charge.py [sheet.png]"""
import os, random, sys
import numpy as np
from PIL import Image, ImageDraw
import gen_life as G

A = G.A
rgb, mul, mix = G.rgb, G.mul, G.mix
OLIVE, TAPE, CASE, LAMP = rgb(0x6E7448), rgb(0x1B1C1E), rgb(0x2C3034), rgb(0xFF3A28)


def skin():
    """What the charge wears in the world, 64 by 32: top, bottom, the two kinds of side, the receiver, its lamps and the aerial."""
    im = Image.new("RGBA", (64, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(im); r = random.Random(4)
    def grain(x0, y0, x1, y1, c, amount=.07):
        for y in range(y0, y1):
            for x in range(x0, x1): im.putpixel((x, y), mul(c, 1 + (r.random() - .5) * 2 * amount))
    # top: the wrapper, a pale label with three lines of print, two straps of tape
    grain(0, 0, 40, 22, OLIVE); d.rectangle((0, 0, 39, 0), fill=mul(OLIVE, 1.18)); d.rectangle((0, 21, 39, 21), fill=mul(OLIVE, .74)); d.rectangle((0, 0, 0, 21), fill=mul(OLIVE, 1.1)); d.rectangle((39, 0, 39, 21), fill=mul(OLIVE, .78))
    d.rectangle((14, 5, 25, 16), fill=rgb(0xC9C39A)); d.rectangle((14, 16, 25, 16), fill=rgb(0xA8A27C))
    for y, x1 in ((7, 23), (10, 21), (13, 23)): d.line((16, y, x1, y), fill=rgb(0x3A3B2C))
    d.rectangle((17, 9, 18, 11), fill=rgb(0x8A2A1E))                                                   # the red mark of an explosive
    for x in (6, 30): d.rectangle((x, 0, x + 3, 21), fill=TAPE); d.line((x, 0, x, 21), fill=mul(TAPE, 1.9)); d.line((x + 3, 0, x + 3, 21), fill=mul(TAPE, .6))
    # bottom: darker, with the pad it sticks by
    grain(40, 10, 64, 22, mul(OLIVE, .72)); d.rectangle((44, 12, 59, 19), fill=rgb(0x4A4F3E)); d.rectangle((45, 13, 58, 18), fill=rgb(0x5A6049))
    # the long side and the short one
    grain(0, 22, 40, 32, mul(OLIVE, .92)); d.rectangle((0, 22, 39, 22), fill=mul(OLIVE, 1.12)); d.rectangle((0, 30, 39, 31), fill=mul(OLIVE, .66)); d.line((0, 27, 39, 27), fill=mul(OLIVE, .80))
    for x in (6, 30): d.rectangle((x, 22, x + 3, 31), fill=TAPE); d.line((x, 22, x, 31), fill=mul(TAPE, 1.9))
    grain(40, 0, 62, 10, mul(OLIVE, .84)); d.rectangle((40, 0, 61, 0), fill=mul(OLIVE, 1.08)); d.rectangle((40, 8, 61, 9), fill=mul(OLIVE, .62)); d.line((51, 1, 51, 8), fill=mul(OLIVE, .70)); d.line((40, 5, 61, 5), fill=mul(OLIVE, .76))
    # the receiver: a dark case with a lighter rim and two screws
    grain(40, 22, 52, 32, CASE, .05); d.rectangle((40, 22, 51, 22), fill=mul(CASE, 1.7)); d.rectangle((40, 31, 51, 31), fill=mul(CASE, .55)); d.line((40, 22, 40, 31), fill=mul(CASE, 1.4)); d.line((51, 22, 51, 31), fill=mul(CASE, .6))
    for p in ((42, 24), (49, 29)): im.putpixel(p, rgb(0x8C9298))
    d.rectangle((44, 26, 47, 28), fill=rgb(0x14181A))
    # lamps: listening (dull red), lit (bright), not yet armed (amber); the aerial
    d.rectangle((54, 24, 55, 25), fill=rgb(0x8A1A14)); d.rectangle((58, 24, 59, 25), fill=LAMP); im.putpixel((58, 24), rgb(0xFFD0C0)); d.rectangle((54, 28, 55, 29), fill=rgb(0xB8862A))
    d.rectangle((62, 22, 63, 31), fill=rgb(0x18191B)); d.line((62, 22, 62, 31), fill=rgb(0x3A3D40))
    return im


def c4():
    """The block as it lies in the hand: wrapped, taped twice, the receiver on top with its aerial and lamp."""
    im, d = G.new()
    G.box(d, 34, 118, 150, 62, 58, OLIVE)
    for x in (62, 140):                                                                               # tape over the front, the top and round the edge
        d.polygon([(x, 118), (x + 20, 118), (x + 20, 180), (x, 180)], fill=TAPE)
        d.polygon([(x, 118), (x + 58, 118 - 36), (x + 78, 118 - 36), (x + 20, 118)], fill=mul(TAPE, 1.7))
    d.polygon([(92, 132), (132, 132), (132, 166), (92, 166)], fill=rgb(0xC9C39A))                      # the label
    for y in (140, 149, 158): d.line((98, y, 126, y), fill=rgb(0x3A3B2C), width=3)
    G.box(d, 96, 72, 62, 26, 26, CASE)                                                                # the receiver on top
    G.rod(d, 166, 62, 176, 18, 7, rgb(0x15171A))
    d.ellipse((99, 74, 125, 96), fill=rgb(0x15171A)); G.ball(d, 112, 85, 10, 9, LAMP)                # the lamp in its dark socket
    return im


def detonator():
    """A clacker for the hand: a dark grip, a guard that flips up, the red button under it, a short aerial, a green lamp."""
    im, d = G.new()
    body = rgb(0x363B40)
    G.box(d, 84, 92, 74, 132, 30, body)
    for y in range(150, 215, 13): d.line((90, y, 152, y), fill=mul(body, .68), width=5)                 # the ribs of the grip
    d.polygon([(84, 92), (158, 92), (158, 136), (84, 136)], fill=mul(body, 1.22))
    G.ball(d, 121, 112, 19, 15, LAMP)                                                                  # the button
    d.arc((92, 84, 150, 142), 200, 340, fill=rgb(0xD8B23A), width=7)                                   # the guard, flipped back
    G.rod(d, 172, 86, 186, 30, 8, rgb(0x15171A)); G.ball(d, 187, 27, 7, 7, rgb(0x2A2D30))
    G.ball(d, 96, 104, 6, 6, rgb(0x3EE07A))
    return im


def sticky():
    """The sticky grenade: the same forty millimetre body in its own colour, with a dark pad of glue on the nose and a lamp by the driving band."""
    src = np.array(Image.open(A + "textures/item/vog25.png").convert("RGBA")).astype(np.float32)
    t = np.array([.62, .68, .50], np.float32); new = np.array([.42, .95, .36], np.float32)
    o = src.copy(); o[..., :3] = np.clip(src[..., :3] / t * new, 0, 255)
    on = src[..., 3] > 0; r = random.Random(9)
    for y in range(32):
        for x in range(32):
            if not on[y, x]: continue
            if x + y < 21:                                                                             # the pad: dark, wet, with a few beads of glue
                o[y, x, :3] = o[y, x, :3] * .22 + np.array([26, 34, 30]) * .78
                if r.random() < .09: o[y, x, :3] = np.array([120, 230, 120])
            elif x + y in (21, 22): o[y, x, :3] *= .62
    for p, c in (((19, 21), (255, 70, 50)), ((20, 21), (255, 190, 170)), ((19, 22), (150, 30, 24)), ((20, 22), (255, 70, 50))):
        if on[p[1], p[0]]: o[p[1], p[0], :3] = c
    return Image.fromarray(o.astype(np.uint8))


LANG = """
item.monolith_f35b.c4|Заряд С-4|C-4 charge
item.monolith_f35b.c4.tip|Вблизи лепится туда, куда смотришь, издали летит броском. Держится на стене, на борту, на башне. Ждёт пульта.|Up close it goes on exactly where you look, from afar it is thrown. Holds on to walls, hulls and turrets. Waits for the detonator.
item.monolith_f35b.detonator|Пульт-детонатор|Detonator
item.monolith_f35b.detonator.tip|Подрывает все твои заряды и липучки в 250 м. Присев: только тот, на который смотришь. Лежит в левой руке: присев, жми «использовать» с «Бульдогом» или С-4.|Sets off all your charges and sticky grenades within 250 m. Sneaking: only the one you look at. In the off hand: sneak and press use with the Bulldog or C-4.
item.monolith_f35b.vog_sticky|ВОГ-Л «Липучка»|VOG-L sticky grenade
item.monolith_f35b.vog_sticky.tip|Для «Бульдога». Сама не взрывается: липнет к технике и стенам и ждёт пульта.|For the Bulldog. It does not burst by itself: it sticks to vehicles and walls and waits for the detonator.
entity.monolith_f35b.charge|Заряд|Charge
hud.monolith_f35b.det_count|ЗАРЯДЫ %s · готовы %s|CHARGES %s · ready %s
hud.monolith_f35b.det_keys|[%1$s] подрыв · присев: только тот, что в прицеле|[%1$s] fire · sneaking: only the one in your sight
hud.monolith_f35b.c4_keys|[%s] прилепить вблизи, бросить издали|[%s] stick it on up close, throw it from afar
hud.monolith_f35b.det_fired|ПОДРЫВ: %s|FIRED: %s
hud.monolith_f35b.det_none|Зарядов нет|No charges out
hud.monolith_f35b.det_far|Заряды дальше %s м: сигнал не достаёт|Charges farther than %s m: no signal
hud.monolith_f35b.det_asleep|Заряды слишком далеко: до них сейчас не достать|Your charges are too far away to reach right now
hud.monolith_f35b.det_cold|Заряд ещё взводится|The charge is still arming
hud.monolith_f35b.det_sight|В прицеле нет заряда|No charge in sight
hud.monolith_f35b.det_jammed|ЭФИР ГЛУШАТ: сигнал не проходит|JAMMED: the signal does not get through
hud.monolith_f35b.charge_foreign|Чужой заряд: снимается ножницами|Not yours: shears cut it off
hud.monolith_f35b.charge_taken|Заряд снят|Charge removed
hud.monolith_f35b.charge_cut|Твой заряд сняли|One of your charges has been cut off
hud.monolith_f35b.charge_old|Больше %s зарядов не удержать: самый старый отвалился|More than %s is too many: the oldest one has let go
"""

if __name__ == "__main__":
    skin().save(A + "textures/entity/charge.png")
    made = {"skin": skin().resize((128, 64), Image.NEAREST)}
    # the lamps are too small to live through the reduction to a few tones: they are set by hand afterwards
    DOTS = {"c4": (((13, 10), 0xFF3A28), ((14, 10), 0xFFB0A0), ((13, 11), 0xA81E16), ((14, 11), 0xFF3A28)), "detonator": (((12, 13), 0x3EE07A), ((12, 14), 0x1E8A48))}
    for n, f in (("c4", c4), ("detonator", detonator)):
        im = G.sprite(f())
        for p, c in DOTS[n]: im.putpixel(p, rgb(c))
        im.save(A + "textures/item/%s.png" % n); G.item_flat(n); made[n] = im
    im = sticky(); im.save(A + "textures/item/vog_sticky.png"); G.item_flat("vog_sticky"); made["vog_sticky"] = im
    G.LANG = LANG; G.write_lang()
    if len(sys.argv) > 1:
        names = list(made); sheet = Image.new("RGBA", (len(names) * 200, 200), (58, 68, 78, 255))
        for i, n in enumerate(names):
            im = made[n].convert("RGBA"); z = max(1, 192 // im.width); b = im.resize((im.width * z, im.height * z), Image.NEAREST); sheet.paste(b, (i * 200 + 4, 4), b)
        sheet.convert("RGB").save(sys.argv[1])
    print(len(made), "pictures")
