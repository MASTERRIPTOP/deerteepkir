# -*- coding: utf-8 -*-
"""The little signs of the main menu: white on nothing, 64 by 64 each, eight in a row. python3 gen_menu_icons.py [sheet.png]
0 play  1 man  2 globe  3 tank  4 cog  5 sun  6 puzzle  7 layers  /  8 door  9 link  10 speech  11 paper plane  12 arrow  13 star  14 picture  15 people
16 bolt  17 screen  18 keyboard  19 speaker  20 microphone  21 wheel  22 dots  23 telephone  /  24 lifebelt  25 cup  26 bars  27 book  28 hand  29 glass  30 back  31 computer"""
import math, os, sys
from PIL import Image, ImageDraw

H = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.normpath(os.path.join(H, "../src/main/resources/assets/monolith_f35b/textures/gui/menu/icons.png"))
S = 256; W = (255, 255, 255, 255); O = (0, 0, 0, 0)


def new(): im = Image.new("RGBA", (S, S), O); return im, ImageDraw.Draw(im)
def play():
    im, d = new(); d.polygon([(78, 48), (206, 128), (78, 208)], fill=W); return im
def man():
    im, d = new(); d.ellipse((92, 34, 164, 106), fill=W); d.pieslice((44, 118, 212, 300), 180, 360, fill=W); return im
def globe():
    im, d = new(); d.ellipse((36, 36, 220, 220), outline=W, width=16)
    d.ellipse((86, 36, 170, 220), outline=W, width=12); d.line((40, 128, 216, 128), fill=W, width=12); d.arc((52, 10, 204, 110), 30, 150, fill=W, width=11); d.arc((52, 146, 204, 246), 210, 330, fill=W, width=11); return im
def tank():
    im, d = new(); d.rounded_rectangle((30, 150, 226, 204), 27, fill=W)
    for x in (58, 100, 142, 184): d.ellipse((x - 13, 164, x + 13, 190), fill=O)
    d.polygon([(54, 150), (70, 116), (190, 116), (206, 150)], fill=W); d.rounded_rectangle((84, 76, 162, 120), 10, fill=W); d.rectangle((158, 88, 242, 102), fill=W); return im
def cog():
    im, d = new()
    for i in range(8):
        a = i * math.pi / 4; c, s = math.cos(a), math.sin(a); p = [(128 + c * 58 - s * 20, 128 + s * 58 + c * 20), (128 + c * 104 - s * 15, 128 + s * 104 + c * 15), (128 + c * 104 + s * 15, 128 + s * 104 - c * 15), (128 + c * 58 + s * 20, 128 + s * 58 - c * 20)]; d.polygon(p, fill=W)
    d.ellipse((52, 52, 204, 204), fill=W); d.ellipse((92, 92, 164, 164), fill=O); return im
def sun():
    im, d = new(); d.ellipse((80, 80, 176, 176), fill=W)
    for i in range(8): a = i * math.pi / 4; d.line((128 + math.cos(a) * 70, 128 + math.sin(a) * 70, 128 + math.cos(a) * 104, 128 + math.sin(a) * 104), fill=W, width=16)
    return im
def puzzle():
    im, d = new(); d.rounded_rectangle((44, 84, 180, 220), 12, fill=W); d.ellipse((88, 40, 136, 100), fill=W); d.ellipse((168, 128, 226, 176), fill=W); d.ellipse((24, 128, 74, 176), fill=O); return im
def layers():
    im, d = new()
    for i, y in enumerate((72, 122, 172)):
        p = [(128, y - 44), (226, y), (128, y + 44), (30, y)]
        if i == 0: d.polygon(p, fill=W)
        else: d.line(p[1:] , fill=W, width=15); d.line((p[3], (128, y + 44)), fill=W, width=15)
    return im
def door():
    im, d = new(); d.line((148, 44, 62, 44), fill=W, width=16); d.line((62, 44, 62, 212), fill=W, width=16); d.line((62, 212, 148, 212), fill=W, width=16)
    d.line((112, 128, 214, 128), fill=W, width=18); d.polygon([(178, 82), (232, 128), (178, 174)], fill=W); return im
def link():
    im, d = new(); d.rounded_rectangle((34, 96, 142, 160), 32, outline=W, width=18); d.rounded_rectangle((114, 96, 222, 160), 32, outline=W, width=18); d.rectangle((100, 118, 156, 138), fill=W); return im
def speech():
    im, d = new(); d.rounded_rectangle((32, 48, 224, 176), 34, fill=W); d.polygon([(74, 170), (64, 226), (128, 174)], fill=W)
    for x in (88, 128, 168): d.ellipse((x - 13, 99, x + 13, 125), fill=O)
    return im
def plane():
    im, d = new(); d.polygon([(26, 122), (232, 40), (190, 214), (126, 158)], fill=W); d.polygon([(126, 158), (232, 40), (112, 140)], fill=O); d.polygon([(110, 142), (106, 204), (140, 166)], fill=W); return im
def arrow():
    im, d = new(); d.line((84, 52, 164, 128), fill=W, width=26); d.line((164, 128, 84, 204), fill=W, width=26); return im
def star():
    im, d = new(); p = []
    for i in range(10): a = -math.pi / 2 + i * math.pi / 5; r = 104 if i % 2 == 0 else 44; p.append((128 + math.cos(a) * r, 132 + math.sin(a) * r))
    d.polygon(p, fill=W); return im
def picture():
    """A framed photograph, for a page of pictures. A sign of our own, nobody's mark."""
    im, d = new(); d.rounded_rectangle((34, 54, 222, 202), 22, outline=W, width=16)
    d.polygon([(60, 186), (108, 120), (138, 158), (162, 134), (198, 186)], fill=W); d.ellipse((152, 80, 184, 112), fill=W); return im
def people():
    """Two heads, for a page where people talk. A sign of our own, nobody's mark."""
    im, d = new(); d.ellipse((142, 48, 200, 106), fill=W); d.pieslice((108, 116, 234, 262), 180, 360, fill=W)
    d.ellipse((50, 58, 136, 144), fill=O); d.pieslice((10, 138, 178, 330), 180, 360, fill=O)
    d.ellipse((60, 68, 126, 134), fill=W); d.pieslice((22, 150, 166, 318), 180, 360, fill=W); d.rectangle((0, 222, 256, 256), fill=O); return im


def bolt():
    im, d = new(); d.polygon([(146, 26), (62, 146), (122, 146), (104, 230), (194, 104), (132, 104)], fill=W); return im
def screen():
    im, d = new(); d.rounded_rectangle((28, 48, 228, 176), 16, outline=W, width=16); d.rectangle((116, 176, 140, 204), fill=W); d.rounded_rectangle((78, 200, 178, 216), 8, fill=W); return im
def keyboard():
    im, d = new(); d.rounded_rectangle((24, 70, 232, 190), 18, outline=W, width=14)
    for y in (98, 124):
        for x in range(54, 210, 28): d.rounded_rectangle((x, y, x + 16, y + 14), 3, fill=W)
    d.rounded_rectangle((82, 152, 174, 166), 4, fill=W); return im
def speaker():
    im, d = new(); d.polygon([(34, 98), (78, 98), (128, 52), (128, 204), (78, 158), (34, 158)], fill=W); d.arc((112, 88, 178, 168), -52, 52, fill=W, width=15); d.arc((96, 52, 222, 204), -50, 50, fill=W, width=15); return im
def microphone():
    im, d = new(); d.rounded_rectangle((96, 30, 160, 146), 32, fill=W); d.arc((68, 74, 188, 184), 0, 180, fill=W, width=15); d.rectangle((120, 180, 136, 214), fill=W); d.rounded_rectangle((84, 208, 172, 224), 8, fill=W); return im
def wheel():
    im, d = new(); d.ellipse((36, 36, 220, 220), outline=W, width=20); d.ellipse((102, 102, 154, 154), fill=W); d.line((128, 128, 128, 210), fill=W, width=18); d.line((128, 128, 50, 104), fill=W, width=18); d.line((128, 128, 206, 104), fill=W, width=18); return im
def dots():
    im, d = new(); [d.ellipse((x - 22, 106, x + 22, 150), fill=W) for x in (58, 128, 198)]; return im
def telephone():
    im, d = new(); d.rounded_rectangle((72, 26, 184, 230), 20, fill=W); d.rectangle((86, 52, 170, 192), fill=O); d.ellipse((118, 200, 138, 220), fill=O); return im
def lifebelt():
    im, d = new(); d.ellipse((36, 36, 220, 220), outline=W, width=46); [d.line((128 + math.cos(a) * 46, 128 + math.sin(a) * 46, 128 + math.cos(a) * 92, 128 + math.sin(a) * 92), fill=O, width=16) for a in (math.pi / 4 + i * math.pi / 2 for i in range(4))]; return im
def cup():
    im, d = new(); d.rectangle((82, 40, 174, 96), fill=W); d.pieslice((82, 50, 174, 142), 0, 180, fill=W); d.arc((46, 46, 106, 116), 60, 270, fill=W, width=13); d.arc((150, 46, 210, 116), -90, 120, fill=W, width=13); d.rectangle((120, 138, 136, 186), fill=W); d.rounded_rectangle((84, 184, 172, 210), 8, fill=W); return im
def bars():
    im, d = new(); [d.rounded_rectangle((x, y, x + 36, 212), 6, fill=W) for x, y in ((44, 140), (92, 96), (140, 122), (188, 48))]; return im
def book():
    im, d = new(); d.polygon([(28, 58), (118, 78), (118, 214), (28, 190)], fill=W); d.polygon([(228, 58), (138, 78), (138, 214), (228, 190)], fill=W); return im
def hand():
    im, d = new(); [d.rounded_rectangle((x, y, x + 26, 150), 13, fill=W) for x, y in ((70, 62), (102, 40), (134, 46), (166, 72))]; d.rounded_rectangle((70, 118, 192, 218), 34, fill=W); d.line((78, 176, 40, 132), fill=W, width=26); d.ellipse((27, 119, 53, 145), fill=W); return im
def glass():
    im, d = new(); d.ellipse((40, 40, 168, 168), outline=W, width=20); d.line((158, 158, 214, 214), fill=W, width=26); return im
def back():
    im, d = new(); d.arc((56, 62, 206, 212), -110, 150, fill=W, width=20); d.polygon([(36, 82), (112, 30), (116, 122)], fill=W); return im
def computer():
    im, d = new(); d.rounded_rectangle((60, 30, 196, 226), 18, fill=W); d.rectangle((78, 50, 178, 142), fill=O); [d.rounded_rectangle((80 + i * 34, 158 + j * 28, 106 + i * 34, 178 + j * 28), 4, fill=O) for i in range(3) for j in range(2)]
    d.polygon([(96, 128), (120, 84), (138, 108), (150, 94), (166, 128)], fill=W); return im


LANG = """
menu.monolith_f35b.continue|Продолжить|Continue
menu.monolith_f35b.status.online|онлайн %s из %s  ·  %s мс|%s of %s online  ·  %s ms
menu.monolith_f35b.status.up|на связи  ·  %s мс|up  ·  %s ms
menu.monolith_f35b.status.off|сервер не отвечает|the server does not answer
menu.monolith_f35b.status.wait|проверяю сервер…|asking the server…
menu.monolith_f35b.site|Сайт|Site
menu.monolith_f35b.models|Модели|Models
menu.monolith_f35b.to_arsenal|В арсенал|To the arsenal
menu.monolith_f35b.new_title|Новое в %s|New in %s
menu.monolith_f35b.new_1|Операции: налёт, угон, ликвидация, оборона|Operations: raid, heist, hunt, defence
menu.monolith_f35b.new_2|Авиашоу с цветным дымом и гонки через кольца|An air show with coloured smoke, races through rings
menu.monolith_f35b.new_3|Самолёты и корабли собирают под краном|Aircraft and ships are built under a crane
menu.monolith_f35b.new_4|Аукцион, новые настройки, машины держат дорогу|An auction, new settings, cars that hold the road
"""

if __name__ == "__main__":
    import gen_life as G
    G.LANG = LANG; G.write_lang()
    icons = [play(), man(), globe(), tank(), cog(), sun(), puzzle(), layers(), door(), link(), speech(), plane(), arrow(), star(), picture(), people(),
             bolt(), screen(), keyboard(), speaker(), microphone(), wheel(), dots(), telephone(), lifebelt(), cup(), bars(), book(), hand(), glass(), back(), computer()]
    sheet = Image.new("RGBA", (512, 256), O)
    for i, im in enumerate(icons): sheet.paste(im.resize((64, 64), Image.LANCZOS), (i % 8 * 64, i // 8 * 64))
    sheet.save(OUT)
    if len(sys.argv) > 1: b = Image.new("RGBA", sheet.size, (40, 48, 56, 255)); b.alpha_composite(sheet); b.convert("RGB").save(sys.argv[1])
    print(len(icons), "icons")
