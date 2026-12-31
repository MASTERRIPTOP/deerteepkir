# -*- coding: utf-8 -*-
"""Everything a machine fires, as a thing one can carry: shells by calibre, belts, missiles, rockets, bombs, and which machine takes what.
The table here is the only place where any of it is written down. Out of it come rounds.txt (read by the game), the models and pictures of the
things, their names, the jobs of the shell press and the press itself, and the chests of ammunition of every army.
    python3 tools/gen_rounds.py [sheet.png]"""
import os, sys, json, zlib
import numpy as np
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/"); A = R + "assets/monolith_f35b/"; D = R + "data/monolith_f35b/"; N = "monolith_f35b:"

# ----------------------------------------------------------------------------------------------------------------------------- the table
# group: which tab of the press. id: (look, n rounds in one thing, how many lie in a slot, made at once, seconds, cost, ru, en, look arguments)
SHELL, BELT, MISSILE, BOMB, HEAVY = "shell", "belt", "missile", "bomb", "heavy"
T = {}
def add(group, id, look, n, stack, made, sec, cost, ru, en, **k): assert id not in T, id; T[id] = dict(group=group, look=look, n=n, stack=stack, made=made, sec=sec, cost=cost, ru=ru, en=en, **k)
BRASS, TAN, OLIVE, STEEL, WHITE, BLACK, RED, YELLOW, SAND, GRAY, GREEN, BLUE, ORANGE, COPPER = (196, 152, 70), (172, 140, 92), (92, 104, 62), (150, 156, 164), (226, 228, 224), (44, 46, 50), (190, 58, 46), (226, 186, 58), (196, 176, 124), (122, 128, 132), (74, 98, 60), (64, 96, 140), (222, 126, 44), (184, 106, 62)
def cal(mm):                                                                           # how thick and how long a round of so many millimetres is drawn
    return 1.0 + min(2.6, mm / 78.0), 6.5 + min(6.5, mm / 23.0)
def shells(mm, ap=None, he=None, hesh=None, made=4, old=False, sec=6):
    w = "minecraft:iron_ingot" if old else "tungsten_ingot"
    if ap: add(SHELL, "ap%d" % mm, "shell" if old else "dart", 10 if mm < 60 else 1, 16, made, sec, {"minecraft:copper_ingot": 1, "minecraft:gunpowder": 2, w: 1 if mm < 140 else 2}, ap % ("%d мм" % mm), ("AP shell, %d mm" if old else "Sabot round, %d mm") % mm, mm=mm, tip=BLACK, band=RED if old else STEEL, case=BRASS if old or mm < 110 else TAN)
    if he: add(SHELL, "he%d" % mm, "shell", 10 if mm < 60 else 1, 16, made, sec, {"minecraft:copper_ingot": 1, "minecraft:gunpowder": 2, "minecraft:iron_ingot": 1, "minecraft:tnt": 1 if mm < 140 else 2}, he % ("%d мм" % mm), "HE shell, %d mm" % mm, mm=mm, tip=OLIVE, band=YELLOW, case=BRASS if mm < 110 else TAN)
    if hesh: add(SHELL, "hesh%d" % mm, "shell", 1, 16, made, sec, {"minecraft:copper_ingot": 1, "minecraft:gunpowder": 2, "minecraft:slime_ball": 1, "minecraft:tnt": 1}, "БФС HESH %d мм" % mm, "HESH shell, %d mm" % mm, mm=mm, tip=BLACK, band=YELLOW, case=BRASS, blunt=True)
AP, HE, OLD = "БОПС %s", "ОФС %s", "Бронебойный %s"
shells(37, OLD, HE, made=2, old=True, sec=5); shells(57, AP, HE, made=2, sec=6); shells(75, OLD, HE, old=True); shells(85, OLD, HE, old=True); shells(88, OLD, HE, old=True); shells(100, AP, HE); shells(105, AP, HE, True); shells(115, AP, HE); shells(120, AP, HE, True); shells(122, OLD, HE, old=True, made=3)
shells(125, AP, HE); shells(128, OLD, HE, old=True, made=3); shells(130, AP, HE, made=3); shells(152, AP, HE, made=2, sec=8)
add(SHELL, "he155", "shell", 1, 16, 2, 8, {"minecraft:copper_ingot": 1, "minecraft:gunpowder": 2, "minecraft:iron_ingot": 2, "minecraft:tnt": 1}, "ОФС 155 мм", "HE shell, 155 mm", mm=155, tip=OLIVE, band=YELLOW, case=WHITE)
add(SHELL, "he183", "shell", 1, 8, 1, 10, {"minecraft:copper_ingot": 2, "minecraft:gunpowder": 4, "minecraft:iron_ingot": 2, "minecraft:tnt": 3}, "Фугасный 183 мм", "HESH shell, 183 mm", mm=183, tip=BLACK, band=YELLOW, case=BRASS, blunt=True)
add(SHELL, "he203", "shell", 1, 8, 1, 10, {"minecraft:copper_ingot": 2, "minecraft:gunpowder": 4, "minecraft:iron_ingot": 3, "minecraft:tnt": 3}, "ОФС 203 мм", "HE shell, 203 mm", mm=203, tip=OLIVE, band=YELLOW, case=WHITE)
for mm, ru, en in ((122, "Управляемый «Китолов» 122 мм", "Guided shell, 122 mm"), (152, "Управляемый «Краснополь» 152 мм", "Guided shell Krasnopol, 152 mm"), (155, "Управляемый «Экскалибур» 155 мм", "Guided shell Excalibur, 155 mm"), (203, "Управляемый 203 мм", "Guided shell, 203 mm")):
    add(SHELL, "gd%d" % mm, "guided", 1, 8, 2 if mm < 200 else 1, 14, {"minecraft:copper_ingot": 1, "minecraft:gunpowder": 2, "minecraft:iron_ingot": 2, "minecraft:tnt": 1 if mm < 200 else 3, "part_board": 1}, ru, en, mm=mm, tip=SAND, band=BLUE, case=WHITE)
add(SHELL, "slug_rail", "slug", 1, 16, 2, 10, {"tungsten_ingot": 2, "minecraft:copper_ingot": 2, "minecraft:redstone": 2}, "Снаряд рельсотрона", "Rail gun slug", tint=(90, 210, 240))
add(SHELL, "gm_barrel", "missile", 1, 8, 2, 14, {"part_rocket": 1, "part_board": 1, "minecraft:tnt": 1}, "ПТУР «Рефлекс» для пушки", "Gun-launched missile", len=11, r=1.1, body=OLIVE, nose=BLACK, fins="fold")
add(SHELL, "mine82", "mine", 1, 16, 6, 5, {"minecraft:iron_ingot": 2, "minecraft:gunpowder": 3}, "Мина 82 мм", "Mortar bomb, 82 mm", r=1.5, body=OLIVE, band=YELLOW)
add(SHELL, "mine120", "mine", 1, 16, 4, 7, {"minecraft:iron_ingot": 3, "minecraft:gunpowder": 3, "minecraft:tnt": 1}, "Мина 120 мм", "Mortar bomb, 120 mm", r=2.0, body=OLIVE, band=RED)
add(SHELL, "smoke_pot", "can", 1, 16, 4, 4, {"minecraft:iron_ingot": 1, "minecraft:gunpowder": 1, "minecraft:coal": 2}, "Дымовая шашка для брони", "Smoke pot for armour", body=GRAY, band=WHITE)
add(SHELL, "aps_charge", "plate", 1, 16, 2, 8, {"part_board": 1, "minecraft:gunpowder": 2, "minecraft:iron_ingot": 2}, "Заряд активной защиты", "Active protection charge", body=GREEN, band=ORANGE)

def belt(id, n, ru, en, col, made=4, sec=5, cost=None, box=OLIVE, big=1.0):
    add(BELT, id, "belt", n, 16, made, sec, cost or {"minecraft:copper_ingot": 2, "minecraft:gunpowder": 2, "minecraft:iron_ingot": 1}, ru + " (%d)" % n, en + " (%d)" % n, band=col, box=box, big=big)
W = {"minecraft:copper_ingot": 2, "minecraft:gunpowder": 2, "tungsten_ingot": 1}
belt("b762", 250, "Лента 7,62 мм", "Belt, 7.62 mm", COPPER, big=.6); belt("b127", 100, "Лента 12,7 мм", "Belt, 12.7 mm", BRASS, big=.75); belt("b145", 100, "Лента 14,5 мм", "Belt, 14.5 mm", RED, big=.8)
belt("b20", 100, "Лента 20 мм", "Belt, 20 mm", YELLOW, big=.85); belt("b23", 100, "Лента 23 мм", "Belt, 23 mm", ORANGE, big=.9)
belt("ap25", 50, "Лента 25 мм, бронебойная", "Belt, 25 mm sabot", BLACK, cost=W); belt("he25", 50, "Лента 25 мм, осколочная", "Belt, 25 mm HE", YELLOW); belt("b27", 60, "Лента 27 мм", "Belt, 27 mm", BLUE)
belt("ap30", 50, "Лента 30 мм, бронебойная", "Belt, 30 mm AP", BLACK, cost=W); belt("he30", 50, "Лента 30 мм, осколочная", "Belt, 30 mm HE", YELLOW)
belt("b30air", 150, "Лента 30 мм, авиационная", "Aircraft belt, 30 mm", RED, box=GRAY); belt("b30gau", 150, "Снаряды 30 мм ГАУ-8", "GAU-8 rounds, 30 mm", ORANGE, cost=W, box=GRAY); belt("b30aa", 200, "Лента 30 мм, зенитная", "Anti-aircraft belt, 30 mm", BLUE)
belt("ap35", 40, "Лента 35 мм, бронебойная", "Belt, 35 mm sabot", BLACK, cost=W, big=1.1); belt("he35", 40, "Лента 35 мм, осколочная", "Belt, 35 mm HE", YELLOW, big=1.1); belt("flak35", 80, "Лента 35 мм, зенитная", "Anti-aircraft belt, 35 mm", BLUE, big=1.1)
belt("ap40", 30, "Обоймы 40 мм, бронебойные", "Clips, 40 mm sabot", BLACK, cost=W, big=1.2); belt("he40", 30, "Обоймы 40 мм, осколочные", "Clips, 40 mm HE", YELLOW, big=1.2)
belt("slug57", 100, "Бруски 57 мм для рельс", "Slugs, 57 mm, for rails", (90, 210, 240), cost={"tungsten_ingot": 2, "minecraft:copper_ingot": 2, "minecraft:redstone": 2}, box=BLACK, big=1.2)
belt("n30", 500, "Лента 30 мм, корабельная", "Naval belt, 30 mm", WHITE, box=(86, 104, 124))
add(BELT, "n76", "shell", 16, 16, 2, 8, {"minecraft:copper_ingot": 2, "minecraft:gunpowder": 4, "minecraft:iron_ingot": 3}, "Выстрелы 76 мм, корабельные (16)", "Naval rounds, 76 mm (16)", mm=76, tip=(86, 104, 124), band=RED, case=BRASS)
add(BELT, "n130", "shell", 6, 16, 2, 10, {"minecraft:copper_ingot": 2, "minecraft:gunpowder": 4, "minecraft:iron_ingot": 3, "minecraft:tnt": 1}, "Выстрелы 130 мм, корабельные (6)", "Naval rounds, 130 mm (6)", mm=130, tip=(86, 104, 124), band=YELLOW, case=BRASS)

def missile(id, ru, en, group=MISSILE, n=1, stack=4, made=2, sec=14, cost=None, **k): add(group, id, "missile", n, stack, made, sec, cost or {"part_rocket": 1, "part_board": 1, "minecraft:tnt": 1}, ru, en, **k)
missile("kornet", "ПТУР «Корнет»", "ATGM Kornet", body=GREEN, nose=BLACK, r=1.2, len=12, fins="fold"); missile("tow", "ПТУР TOW", "ATGM TOW", body=OLIVE, nose=SAND, r=1.3, len=11, fins="mid"); missile("spike", "ПТУР «Спайк»", "ATGM Spike", body=SAND, nose=BLACK, r=1.2, len=12, fins="mid")
missile("vikhr", "ПТУР «Вихрь»", "ATGM Vikhr", body=OLIVE, nose=GRAY, r=1.0, len=13, fins="fold"); missile("shturm", "ПТУР «Штурм-В»", "ATGM Shturm", body=GREEN, nose=OLIVE, r=1.1, len=12, fins="fold"); missile("ataka", "ПТУР «Атака»", "ATGM Ataka", body=GREEN, nose=RED, r=1.1, len=13, fins="fold"); missile("hellfire", "Ракета «Хеллфайр»", "Hellfire missile", body=BLACK, nose=YELLOW, r=1.3, len=12, fins="both")
AAM = {"part_rocket": 1, "part_board": 1, "minecraft:gunpowder": 2}
missile("igla_v", "Ракета «Игла-В»", "Igla-V missile", cost=AAM, body=GREEN, nose=STEEL, r=.9, len=11, fins="fold", stack=8); missile("stinger", "Ракета «Стингер»", "Stinger missile", cost=AAM, body=OLIVE, nose=STEEL, r=.9, len=11, fins="fold", stack=8)
for id, ru, en, b, no, l, f in (("r73", "Ракета Р-73", "R-73 missile", WHITE, BLACK, 12, "both"), ("r77", "Ракета Р-77", "R-77 missile", WHITE, GRAY, 14, "grid"), ("r37", "Ракета Р-37М", "R-37M missile", GRAY, WHITE, 15, "both"), ("aim120", "Ракета AIM-120", "AIM-120 missile", (214, 218, 222), WHITE, 14, "both"), ("aim47", "Ракета AIM-47", "AIM-47 missile", WHITE, BLACK, 15, "tail"), ("aim54", "Ракета AIM-54 «Феникс»", "AIM-54 Phoenix missile", WHITE, GRAY, 16, "both"), ("aim9", "Ракета AIM-9", "AIM-9 missile", (214, 218, 222), BLACK, 12, "both"), ("r60", "Ракета Р-60", "R-60 missile", WHITE, BLACK, 10, "both"),
        ("pl15", "Ракета PL-15", "PL-15 missile", (206, 210, 214), GRAY, 14, "both"), ("mica", "Ракета MICA", "MICA missile", (188, 194, 200), BLACK, 12, "strake"), ("meteor", "Ракета «Метеор»", "Meteor missile", (206, 212, 216), BLACK, 14, "tail"), ("s5", None, None, None, None, 0, 0)):
    if ru: missile(id, ru, en, cost=AAM, body=b, nose=no, r=1.2 if l < 15 else 1.6, len=l, fins=f)
for id, ru, en, b, no, l, f, r in (("kh29", "Ракета Х-29", "Kh-29 missile", WHITE, STEEL, 13, "both", 1.9), ("maverick", "Ракета «Маверик»", "Maverick missile", GREEN, STEEL, 11, "delta", 1.7), ("aasm", "Бомба «Хаммер»", "Hammer guided bomb", GRAY, BLACK, 12, "both", 1.6)):
    missile(id, ru, en, body=b, nose=no, r=r, len=l, fins=f)
for id, n, ru, en, body, nose in (("s5", 16, "НАР С-5", "S-5 rockets", STEEL, GRAY), ("s8", 20, "НАР С-8", "S-8 rockets", OLIVE, BLACK), ("hydra", 19, "НАР «Гидра-70»", "Hydra 70 rockets", WHITE, OLIVE), ("s68", 13, "НАР 68 мм", "68 mm rockets", GRAY, SAND), ("rp3", 4, "Ракеты RP-3", "RP-3 rockets", OLIVE, RED), ("r4m", 12, "Ракеты R4M", "R4M rockets", STEEL, YELLOW), ("ogon140", 2, "Ракеты «Огонь» 140 мм", "Ogon rockets, 140 mm", (86, 104, 124), RED)):
    add(MISSILE, id, "bundle", n, 8, 2, 8, {"part_rocket": 1, "minecraft:gunpowder": 2, "minecraft:iron_ingot": 1}, ru + " (%d)" % n, en + " (%d)" % n, body=body, nose=nose)
for id, n, st, made, ru, en, body, nose, cost in (("r122", 4, 16, 2, "Ракеты «Град» 122 мм", "Grad rockets, 122 mm", OLIVE, BLACK, {"part_rocket": 1, "minecraft:tnt": 1}), ("r132", 4, 16, 2, "Ракеты М-13 132 мм", "M-13 rockets, 132 mm", GREEN, GRAY, {"part_rocket": 1, "minecraft:tnt": 1}), ("r220", 2, 16, 2, "Ракеты «Ураган» 220 мм", "Uragan rockets, 220 mm", OLIVE, RED, {"part_rocket": 1, "minecraft:tnt": 2}),
        ("r300", 1, 12, 1, "Ракета «Смерч» 300 мм", "Smerch rocket, 300 mm", OLIVE, WHITE, {"part_rocket": 1, "minecraft:tnt": 2}), ("thermo220", 3, 8, 1, "Термобарические 220 мм", "Thermobaric rockets, 220 mm", GREEN, ORANGE, {"part_rocket": 2, "minecraft:tnt": 1, "minecraft:blaze_powder": 2})):
    add(HEAVY, id, "bundle" if n > 1 else "missile", n, st, made, 10, cost, ru + (" (%d)" % n if n > 1 else ""), en + (" (%d)" % n if n > 1 else ""), body=body, nose=nose, r=1.9, len=15, fins="fold")
add(HEAVY, "gmlrs", "pod", 6, 4, 1, 20, {"part_rocket": 3, "part_board": 1, "minecraft:tnt": 3}, "Контейнер GMLRS (6)", "GMLRS pod (6)", body=OLIVE, holes=6); add(HEAVY, "atacms", "pod", 1, 2, 1, 40, {"part_rocket": 4, "part_board": 2, "minecraft:tnt": 6}, "Контейнер ATACMS", "ATACMS pod", body=OLIVE, holes=1)
SAM = {"part_rocket": 1, "part_board": 1, "minecraft:gunpowder": 3}; SAM2 = {"part_rocket": 2, "part_board": 1, "minecraft:gunpowder": 6}; SAM3 = {"part_rocket": 4, "part_board": 2, "part_steel": 1, "minecraft:tnt": 2}
for id, ru, en, b, no, l, r, f, st, cost, made in (("z57e6", "ЗУР 57Э6 «Панцирь»", "SAM 57E6", WHITE, GRAY, 14, 1.1, "tail", 8, SAM, 2), ("z9m311", "ЗУР 9М311 «Тунгуска»", "SAM 9M311", GREEN, WHITE, 13, 1.1, "tail", 8, SAM, 2), ("z9m331", "ЗУР 9М331 «Тор»", "SAM 9M331", WHITE, RED, 13, 1.4, "both", 8, SAM, 2), ("z9m37", "ЗУР 9М37 «Стрела-10»", "SAM 9M37", GREEN, BLACK, 12, 1.1, "both", 8, SAM, 2), ("tamir", "Ракета «Тамир»", "Tamir interceptor", WHITE, BLACK, 13, 1.1, "both", 8, SAM, 2),
        ("irist", "ЗУР IRIS-T", "SAM IRIS-T", (206, 212, 216), BLACK, 13, 1.2, "strake", 8, SAM, 2), ("pac3", "Перехватчик PAC-3", "PAC-3 interceptor", WHITE, SAND, 15, 1.3, "tail", 4, SAM2, 2), ("z9m317", "ЗУР 9М317М «Бук»", "SAM 9M317M", WHITE, RED, 15, 1.8, "strake", 4, SAM2, 1), ("z48n6", "ЗУР 48Н6 «Триумф»", "SAM 48N6", WHITE, GREEN, 16, 2.1, "tail", 2, SAM2, 1),
        ("z77n6", "ЗУР 77Н6 «Прометей»", "SAM 77N6", WHITE, RED, 16, 2.5, "tail", 1, SAM3, 1), ("z9m96", "ЗУР 9М96 «Витязь»", "SAM 9M96", WHITE, BLACK, 16, 1.3, "both", 4, SAM2, 2), ("v601", "ЗУР В-601 «Печора»", "SAM V-601", GREEN, WHITE, 15, 2.0, "delta", 4, SAM, 1), ("amraam", "ЗУР AMRAAM", "SAM AMRAAM", GRAY, SAND, 14, 1.3, "both", 8, SAM, 2), ("thaad", "Перехватчик THAAD", "THAAD interceptor", WHITE, BLACK, 16, 1.6, "none", 2, SAM3, 1)):
    missile(id, ru, en, HEAVY, stack=st, made=made, sec=14 if made == 2 else 20, cost=cost, body=b, nose=no, r=r, len=l, fins=f)
add(HEAVY, "zur1", "bundle", 4, 16, 2, 10, {"part_rocket": 1, "part_board": 1, "minecraft:gunpowder": 2}, "Малые ЗУР ТКБ-1055 (4)", "Small TKB-1055 missiles (4)", body=GREEN, nose=WHITE, r=1.4, len=10, fins="fold")
CR = {"part_rocket": 3, "part_board": 2, "minecraft:tnt": 6}
for id, ru, en, b, no, l, r, f, st in (("x101", "Крылатая ракета Х-101", "Kh-101 cruise missile", GRAY, BLACK, 16, 1.7, "wing", 2), ("kh22", "Ракета Х-22", "Kh-22 missile", WHITE, RED, 16, 2.1, "wing", 2), ("agm86", "Крылатая ракета AGM-86", "AGM-86 cruise missile", (206, 212, 216), GRAY, 15, 1.7, "wing", 2), ("cj20", "Крылатая ракета CJ-20", "CJ-20 cruise missile", WHITE, RED, 15, 1.7, "wing", 2), ("stormshadow", "Ракета «Шторм Шэдоу»", "Storm Shadow missile", GRAY, STEEL, 13, 1.9, "wing", 2), ("scalp", "Ракета SCALP", "SCALP missile", SAND, BLACK, 13, 1.9, "wing", 2),
        ("kalibr", "Ракета «Калибр»", "Kalibr missile", WHITE, RED, 16, 1.7, "wing", 2), ("moskit", "Ракета «Москит»", "Moskit missile", GRAY, WHITE, 16, 2.3, "delta", 1), ("kinzhal", "Ракета «Кинжал»", "Kinzhal missile", WHITE, BLACK, 16, 2.0, "tail", 1), ("zircon", "Ракета «Циркон»", "Zircon missile", GRAY, BLACK, 16, 1.8, "delta", 1), ("m9m723", "Ракета 9М723 «Искандер»", "9M723 missile Iskander", GREEN, WHITE, 16, 2.3, "tail", 1)):
    missile(id, ru, en, HEAVY, stack=st, made=1, sec=40, cost=CR, body=b, nose=no, r=r, len=l, fins=f)
add(HEAVY, "torpedo", "torpedo", 1, 2, 1, 40, {"part_rocket": 2, "part_board": 1, "part_steel": 2, "minecraft:tnt": 6}, "Торпеда 533 мм", "Torpedo, 533 mm")
add(HEAVY, "oreshnik", "missile", 1, 1, 1, 180, {"part_rocket": 12, "part_board": 6, "part_steel": 12, "tungsten_ingot": 12}, "Ракета «Орешник»", "Oreshnik missile", body=OLIVE, nose=BLACK, r=2.8, len=16, fins="none")
add(MISSILE, "flares", "flares", 6, 16, 4, 5, {"minecraft:iron_ingot": 1, "minecraft:gunpowder": 2, "minecraft:glowstone_dust": 2}, "Тепловые ловушки (6)", "Flares (6)")

def bomb(id, ru, en, kg, smart=False, stack=None, made=None, cost=None, body=GRAY, band=YELLOW, sec=8):
    r = min(4.6, 1.5 + kg ** .5 / 24.0); add(BOMB, id, "bomb", 1, stack or (16 if kg < 300 else 8 if kg < 700 else 4 if kg < 2000 else 2), made or (4 if kg < 300 else 2 if kg < 1200 else 1), sec if kg < 2000 else 30, cost or dict({"minecraft:iron_ingot": max(2, min(24, kg // 125)), "minecraft:tnt": max(1, min(24, kg // 250))}, **({"part_board": 1} if smart else {})), ru, en, r=r, body=body, band=band, smart=smart)
bomb("fab100", "Бомба ФАБ-100", "FAB-100 bomb", 100); bomb("fab250", "Бомба ФАБ-250", "FAB-250 bomb", 250); bomb("fab500", "Бомба ФАБ-500", "FAB-500 bomb", 500); bomb("fab3000", "Бомба ФАБ-3000", "FAB-3000 bomb", 3000, body=GREEN); bomb("fab9000", "Бомба ФАБ-9000", "FAB-9000 bomb", 9000, stack=1, body=GREEN, band=RED, cost={"minecraft:iron_ingot": 32, "minecraft:tnt": 32, "part_steel": 4}, sec=60)
bomb("foab", "«Папа всех бомб»", "Father of all bombs", 7100, stack=1, body=ORANGE, band=RED, cost={"part_steel": 6, "minecraft:tnt": 40, "minecraft:blaze_powder": 12, "part_board": 1}, sec=90); bomb("moab", "Бомба MOAB", "MOAB bomb", 9800, stack=1, smart=True, body=ORANGE, band=BLACK, cost={"part_steel": 6, "minecraft:tnt": 48, "part_board": 1}, sec=90)
bomb("mk82", "Бомба Мк-82", "Mk 82 bomb", 227, body=OLIVE); bomb("mk13", "Бомба 1000 фн", "1000 lb bomb", 450, body=OLIVE); bomb("gp500", "Бомба 500 фн", "500 lb bomb", 230, body=OLIVE, band=RED); bomb("sc250", "Бомба SC-250", "SC 250 bomb", 250, body=(116, 124, 116), band=BLUE); bomb("bl250", "Бомба BL-250", "BL 250 bomb", 250, body=(140, 146, 150), band=BLUE)
bomb("kab500", "Бомба КАБ-500", "KAB-500 guided bomb", 500, True, body=GREEN); bomb("gbu31", "Бомба GBU-31", "GBU-31 guided bomb", 900, True, body=GRAY); bomb("gbu27", "Бомба GBU-27", "GBU-27 guided bomb", 900, True, body=OLIVE, band=BLUE); bomb("gbu32", "Бомба GBU-32", "GBU-32 guided bomb", 450, True, body=GRAY, band=BLUE); bomb("gbu39", "Малая бомба SDB", "Small diameter bomb", 110, True, body=STEEL); bomb("gbu57", "Бомба GBU-57 «Бункер»", "GBU-57 bunker bomb", 13600, True, stack=1, body=STEEL, band=RED, cost={"part_steel": 10, "tungsten_ingot": 8, "minecraft:tnt": 32, "part_board": 2}, sec=90)
bomb("ls6", "Бомба LS-6", "LS-6 guided bomb", 500, True, body=(206, 210, 214)); bomb("paveway", "Бомба Paveway II", "Paveway II guided bomb", 450, True, body=OLIVE, band=ORANGE)

# ------------------------------------------------------------------------------------------------------------------ which machine takes what
# tanks: ap he gm smoke aps; launchers: shot belt; cars: gun; the mortars: mine. Helicopters, jets and ships ask by the name of the slot, below.
M = {}
def m(ids, **k):
    for i in ids.split(): M.setdefault(i, {}).update(k)
m("t90m t14 oplot type99a t72b3 t80bvm t64bv sprut goliaf", ap="ap125", he="he125", gm="gm_barrel"); m("t62m", ap="ap115", he="he115", gm="gm_barrel"); m("t55a", ap="ap100", he="he100")
m("m1a2 leopard2a7 challenger3 leclerc merkava4 type10 type90 k2 ariete", ap="ap120", he="he120", gm="gm_barrel"); m("challenger2 chieftain", ap="ap120", he="hesh120"); m("kf51", ap="ap130", he="he130"); m("leopard1 type74", ap="ap105", he="he105"); m("m60a3", ap="ap105", he="hesh105")
m("leo2a4", ap="ap120", he="he120"); m("abramsx", ap="ap120", he="he120", gm="gm_barrel"); m("obj279", ap="ap130", he="he130"); m("t35 kv1", ap="ap75", he="he75"); m("ferdinand", ap="ap88", he="he88"); m("strv103", ap="ap105", he="he105"); m("isu152", ap="ap152", he="he152"); m("kurganets", ap="ap30", he="he30", gm="kornet"); m("derivatsia", ap="ap57", he="he57"); m("m113", ap="b127", he="b127")
m("raskol centurion kv2", ap="ap152", he="he152"); m("is3", ap="ap122", he="he122"); m("t34", ap="ap85", he="he85"); m("tiger1 tiger2", ap="ap88", he="he88"); m("panther pz4 sherman", ap="ap75", he="he75"); m("maus jagdtiger", ap="ap128", he="he128"); m("ft17", ap="ap37", he="he37"); m("prigovor", ap="slug_rail"); m("fv4005", ap="he183", he="he183")
m("pzh2000 as90 plz05 type99sp paladin k9", ap="gd155", he="he155"); m("msta koalitsiya akatsiya", ap="gd152", he="he152"); m("gvozdika", ap="gd122", he="he122"); m("malka", ap="gd203", he="he203")
m("terminator btr4 bmp2 bmp3 bmd4m t15 btr82", ap="ap30", he="he30", gm="kornet"); m("puma boxer rosomak warrior", ap="ap30", he="he30", gm="spike"); m("stryker", ap="ap30", he="he30", gm="tow"); m("marder", ap="b20", he="b20", gm="spike"); m("cv90", ap="ap40", he="he40"); m("lynx", ap="ap35", he="he35", gm="spike"); m("lav25", ap="ap25", he="he25"); m("m2a3", ap="ap25", he="he25", gm="tow")
m("pantsir", shot="z57e6", belt="b30aa"); m("tunguska", shot="z9m311", belt="b30aa"); m("s400", shot="z48n6"); m("klyatva", belt="slug57"); m("tos", shot="thermo220"); m("smerch", shot="r300"); m("grad", shot="r122"); m("uragan", shot="r220"); m("katyusha", shot="r132"); m("m270", shot="gmlrs"); m("himars", shot="gmlrs", big="atacms"); m("topol", shot="oreshnik"); m("patriot", shot="pac3"); m("gepard", belt="flak35"); m("dome", shot="tamir"); m("iskander", shot="m9m723"); m("tor", shot="z9m331"); m("buk", shot="z9m317"); m("shilka", belt="b23"); m("strela10", shot="z9m37"); m("irist", shot="irist"); m("s500", shot="z77n6"); m("s350", shot="z9m96"); m("s125", shot="v601"); m("nasams", shot="amraam"); m("thaad", shot="thaad"); m("zu23", belt="b23"); m("smd", shot="zur1")
m("shakal bars mamont bobr strazh shchuka skorpion brdm2 tigr humvee maxxpro m72", gun="b127"); m("shershen", gun="s8"); m("mortar82", mine="mine82"); m("mortar120", mine="mine120"); m("lun", gun="b23", moskit="moskit")
SLOT = dict(gun30="he30", gun23="b23", gun23x2="b23", gun20="b20", smerch30="b30air", minigun="b762", s8="s8", hydra="hydra", s68="s68", vikhr="vikhr", shturm="shturm", ataka="ataka", hellfire="hellfire", spike="spike", tow="tow", igla_v="igla_v", stinger="stinger",
    gsh301="b30air", gsh302="b30air", gsh630="b30air", gsh623="b23", gau22="he25", m61="b20", gau8="b30gau", m791="b30air", bk27="b27", mk108="b30air", hispano="b20", s5="s5", rp3="rp3", r4m="r4m", r73="r73", r77="r77", r37="r37", aim120="aim120", aim47="aim47", aim54="aim54", aim9="aim9", r60="r60", gsh23="b23", gau23="b30gau", l60="he40", m102="he105", gau17="b762", pl15="pl15", mica="mica", meteor="meteor", kh29="kh29", maverick="maverick", aasm="aasm",
    x101="x101", kh22="kh22", fab250="fab250", gbu27="gbu27", agm86="agm86", cj20="cj20", stormshadow="stormshadow", scalp="scalp", kinzhal="kinzhal", fab100="fab100", gb250="fab250", fab500="fab500", fab3000="fab3000", fab9000="fab9000", foab="foab", moab="moab", mk82="mk82", mk13="mk13", gp500="gp500", sc250="sc250", bl250="bl250", kab500="kab500", gbu31="gbu31", gbu32="gbu32", gbu39="gbu39", gbu57="gbu57", ls6="ls6", paveway="paveway",
    ak176="n76", a192="n130", ak630="n30", palash="n30", pantsir_m="n30", ogon="ogon140", kalibr="kalibr", zircon="zircon", torpedo="torpedo", mg145="b145")
used = {r for v in M.values() for r in v.values()} | set(SLOT.values()) | {"smoke_pot", "aps_charge", "flares"}
assert used == set(T), (used - set(T), set(T) - used)
# every arm the menu shows has something to be loaded with
ARMS = json.load(open(A + "menu/arsenal.json")); FREE = {"smoke", "spray", "photo", "jam"}; ROLE = {"gm": "barrel_atgm reflex atgm tow", "ap": "ap ap152 ap128 dart dart30 rail arty_guided arty_guided203", "he": "he he152 squash hesh hei hei30 arty_he arty_he203", "shot": "sam sam400 thermo rockets300 rockets122 rockets220 rockets132 rockets227 oreshnik gmlrs pac3 tamir iskander samtor sambuk samtun samstr samiris sam500 sam350 sam125 samnas samthd", "belt": "belt belt57 belt35 belt23", "big": "atacms", "gun": "hmg nurs"}
for i, v in ARMS.items():
    if v["group"] == "drone": continue
    for key, n in v["arms"]:
        k = key[2:] if key.startswith("w_") else key
        if k in FREE or k in M.get(i, {}) or k in SLOT and v["group"] in ("heli", "jet", "sea"): continue
        role = [r for r, w in ROLE.items() if k in w.split()]; assert role and role[0] in M.get(i, {}), (i, key, role)

# --------------------------------------------------------------------------------------------------------------------------- models and pictures
def put(p, o, ind=None): os.makedirs(os.path.dirname(p), exist_ok=True); open(p, "w", encoding="utf-8").write(json.dumps(o, ensure_ascii=False, indent=ind, separators=(",", ":") if ind is None else None) + "\n")
class Thing:
    """Boxes with a picture of their own: one texel to a sixteenth of a block, laid out side by side on a small sheet."""
    def __init__(s, seed): s.el = []; s.rng = np.random.default_rng(zlib.crc32(seed.encode())); s.rects = []
    def box(s, x0, y0, z0, x1, y1, z1, paint, faces="nsewud", glow=False):
        """paint(face, w, h) gives the picture of a face, h x w x 3 (or 4)."""
        f = {}
        for c in faces:
            w, h = {"n": (x1 - x0, y1 - y0), "s": (x1 - x0, y1 - y0), "e": (z1 - z0, y1 - y0), "w": (z1 - z0, y1 - y0), "u": (x1 - x0, z1 - z0), "d": (x1 - x0, z1 - z0)}[c]
            pw, ph = max(1, int(round(w))), max(1, int(round(h))); f[c] = len(s.rects); s.rects.append(paint(c, pw, ph))
        s.el.append(((x0, y0, z0, x1, y1, z1), f, glow))
    def tube(s, cx, cz, y0, y1, r, paint, faces="nsewud"):
        """Something round: two boxes across each other, so that the corners are off."""
        k = max(.35, r * .42); s.box(cx - r, y0, cz - r + k, cx + r, y1, cz + r - k, paint, faces); s.box(cx - r + k, y0, cz - r, cx + r - k, y1, cz + r, paint, faces)
    def sheet(s):
        order = sorted(range(len(s.rects)), key=lambda i: -s.rects[i].shape[0])
        for side in (16, 32, 48, 64, 96):
            pos = {}; x = y = row = 0; ok = True
            for i in order:
                h, w = s.rects[i].shape[:2]
                if x + w > side: x = 0; y += row; row = 0
                if y + h > side: ok = False; break
                pos[i] = (x, y); x += w; row = max(row, h)
            if ok: break
        im = np.zeros((side, side, 4), np.uint8)
        for i, (x, y) in pos.items(): a = s.rects[i]; h, w = a.shape[:2]; im[y:y + h, x:x + w, :3] = np.clip(a[..., :3], 0, 255); im[y:y + h, x:x + w, 3] = 255 if a.shape[2] == 3 else a[..., 3]
        els = []
        for (b, f, glow) in s.el:
            e = {"from": [round(v, 3) for v in b[:3]], "to": [round(v, 3) for v in b[3:]], "faces": {}}
            if glow: e["shade"] = False; e["light_emission"] = 12
            for c, i in f.items(): x, y = pos[i]; h, w = s.rects[i].shape[:2]; k = 16 / side; e["faces"][{"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}[c]] = {"uv": [round(x * k, 4), round(y * k, 4), round((x + w) * k, 4), round((y + h) * k, 4)], "texture": "#t"}
            els.append(e)
        return im, els
def metal(rng, col, rings=(), dark=.62):
    """Round metal: light in the middle, dark at the edges; rings: (from the top, height, colour)."""
    col = np.array(col, float)
    def paint(c, w, h):
        a = np.zeros((h, w, 3)); x = np.arange(w)
        if c in "nsew": k = np.cos((x + .5 - w * .42) / max(1, w) * np.pi * .82); k = dark + (1.12 - dark) * np.clip(k, 0, 1); a[:] = col * k[None, :, None]
        else: a[:] = col * (1.06 if c == "u" else .7); a[0] *= .86; a[-1] *= .8
        for y0, n, rc in rings:
            if c in "nsew":
                for y in range(y0, min(h, y0 + n)): a[y] = np.array(rc, float) * k[:, None]
        a *= 1 + rng.normal(0, .035, (h, w, 1)); return a
    return paint
def flat(rng, col, edge=.82, noise=.04):
    col = np.array(col, float)
    def paint(c, w, h):
        a = np.zeros((h, w, 3)); a[:] = col * {"u": 1.1, "d": .66, "n": 1, "s": .94, "e": .88, "w": .88}[c]; a *= 1 + rng.normal(0, noise, (h, w, 1))
        if w > 2 and h > 2: a[0] *= 1.1; a[-1] *= edge; a[:, 0] *= .94; a[:, -1] *= edge
        return a
    return paint
def fins(t, r, y0, y1, out, col, k=4, thick=.5):
    p = flat(t.rng, col)
    t.box(8 - r - out, y0, 8 - thick / 2, 8 + r + out, y1, 8 + thick / 2, p); t.box(8 - thick / 2, y0, 8 - r - out, 8 + thick / 2, y1, 8 + r + out, p)
def draw(id, d):
    t = Thing(id); g = t.rng; look = d["look"]
    if look in ("shell", "dart", "guided"):
        r, H = cal(d["mm"]); H = min(H, 12.5); c = d["case"]; h1 = round(H * (.56 if look != "dart" else .6)); y0 = max(0, 8 - (H + 2.5) / 2); y1 = y0 + h1
        t.tube(8, 8, y0, y0 + 1, r + .3, metal(g, np.array(c) * .82)); t.tube(8, 8, y0 + 1, y1, r, metal(g, c, [(max(1, h1 - 3), 1, np.array(c) * .75)]))
        if look == "dart":
            t.tube(8, 8, y1, y1 + 2, r * .92, metal(g, STEEL, [(0, 1, d["band"])])); t.tube(8, 8, y1 + 2, y1 + 3, r * .6, metal(g, GRAY)); t.box(7.6, y1 + 3, 7.6, 8.4, y0 + H + 2.5, 8.4, metal(g, (208, 212, 220)))
        else:
            h2 = H - h1; rr = r * .92; t.tube(8, 8, y1, y1 + h2 * .62, rr, metal(g, d["tip"], [(0 if h2 < 4 else 1, 1, d["band"])]))
            if d.get("blunt"): t.tube(8, 8, y1 + h2 * .62, y1 + h2 * .92, rr * .72, metal(g, d["tip"]))
            else: t.tube(8, 8, y1 + h2 * .62, y1 + h2 * .9, rr * .66, metal(g, d["tip"])); t.box(8 - .5, y1 + h2 * .9, 8 - .5, 8 + .5, y1 + h2 + 1, 8 + .5, metal(g, STEEL if look == "shell" else BLACK))
            if look == "guided": fins(t, rr, y1 + .6, y1 + 1.8, 1.1, STEEL)
    elif look == "belt":
        b = d["box"]; k = d["big"]; lab = d["band"]
        def side(c, w, h, base=flat(g, b)):
            a = base(c, w, h)
            if c in "ns" and w >= 8: a[h // 2 - 1:h // 2 + 1, 1:-1] = np.array(lab, float); a[1:3, w // 2 - 1:w // 2 + 1] *= .6
            if c in "ew": a[h // 2, :] *= .8
            return a
        t.box(2.5, 1, 5, 13.5, 8, 11, side); t.box(2.2, 7.4, 4.7, 13.8, 8.4, 11.3, flat(g, np.array(b) * .9)); t.box(2.2, 8.4, 4.6, 13.8, 13.4, 5.2, flat(g, np.array(b) * 1.05))
        n = 6 if k < .8 else 5 if k < 1.05 else 4; step = 10.4 / n; w = step * .36
        for i in range(n):
            x = 2.8 + step * (i + .5); top = 8.4 + 2.2 * k + .8; t.box(x - w, 8.4, 7.9 - w, x + w, 8.4 + 2.2 * k, 7.9 + w, metal(g, BRASS)); t.box(x - w * .7, 8.4 + 2.2 * k, 7.9 - w * .7, x + w * .7, top + 1.4 * k, 7.9 + w * .7, metal(g, lab))
        t.box(2.8, 8.4 + .7 * k, 7.6, 13.2, 8.4 + 1.2 * k, 8.2, flat(g, STEEL))
    elif look in ("missile", "torpedo"):
        if look == "torpedo": d = dict(d, body=(58, 74, 62), nose=RED, r=2.0, len=16, fins="tail")
        r, L = d["r"], min(16, d["len"]); y0 = 8 - L / 2; b, no = d["body"], d["nose"]; f = d["fins"]; H = L - 3
        t.tube(8, 8, y0, y0 + 1, r * .8, metal(g, BLACK)); t.tube(8, 8, y0 + 1, y0 + H, r, metal(g, b, [(2, 1, YELLOW if sum(b) < 480 else (90, 96, 100)), (max(4, int(H) - 4), 1, np.array(b) * .7)]))
        t.tube(8, 8, y0 + H, y0 + H + 1.5, r * .8, metal(g, no)); t.tube(8, 8, y0 + H + 1.5, y0 + H + 2.4, r * .5, metal(g, no)); t.box(7.7, y0 + H + 2.4, 7.7, 8.3, y0 + L, 8.3, metal(g, no))
        fc = np.array(b, float) * .86
        if f in ("both", "tail", "delta", "mid", "grid", "strake", "fold"): fins(t, r, y0 + 1, y0 + (2.2 if f == "fold" else 3.5 if f != "delta" else 7), .7 if f == "fold" else 1.7 if f != "delta" else 2.2, fc if f != "grid" else GRAY)
        if f in ("both", "mid"): fins(t, r, y0 + H * .62, y0 + H * .62 + 2, 1.4, fc)
        if f in ("grid", "strake"): fins(t, r, y0 + H * .35, y0 + H * .8, .7, fc)
        if f == "wing": t.box(8 - r - 4, y0 + H * .42, 7.6, 8 + r + 4, y0 + H * .42 + 2.2, 8.4, flat(g, fc)); fins(t, r, y0 + 1, y0 + 3, 1.6, fc)
    elif look == "bundle":
        n = min(4, d["n"]) if d["n"] > 1 else 2; b, no = d["body"], d["nose"]
        for x, z in ((-1.7, -1.7), (1.7, -1.7), (-1.7, 1.7), (1.7, 1.7))[:max(3, n)] if n != 2 else ((-1.7, 0), (1.7, 0)):
            t.box(8 + x - 1.3, 1, 8 + z - 1.3, 8 + x + 1.3, 12, 8 + z + 1.3, metal(g, b, [(3, 1, YELLOW)])); t.box(8 + x - .9, 12, 8 + z - .9, 8 + x + .9, 14, 8 + z + .9, metal(g, no)); t.box(8 + x - .4, 14, 8 + z - .4, 8 + x + .4, 15, 8 + z + .4, metal(g, no))
        for y in (3, 9): t.box(4.6, y, 4.6 if n != 2 else 6.3, 11.4, y + 1, 11.4 if n != 2 else 9.7, flat(g, BLACK))
    elif look == "pod":
        b = d["body"]
        def end(c, w, h):
            a = flat(g, b)(c, w, h)
            if c == "u":
                spots = [(1, 1), (1, 4), (4, 1), (4, 4), (7, 1), (7, 4)] if d["holes"] == 6 else [(2, 2)]; z = 2 if d["holes"] == 6 else 5
                for x, y in spots: a[y:y + z, x:x + z] = (30, 32, 34); a[y, x] = (70, 74, 78)
            if c in "nsew": a[3::5] *= .72; a[1:2, 1:-1] = np.array(YELLOW, float)
            return a
        t.box(3, 0, 4.5, 13, 16, 11.5, end)
        for y in (2, 13): t.box(2.6, y, 4.1, 13.4, y + 1, 11.9, flat(g, np.array(b) * .7))
    elif look == "bomb":
        r = d["r"]; b, bd = d["body"], d["band"]; y0 = 1
        t.tube(8, 8, y0 + 3, y0 + 10, r, metal(g, b, [(1, 1, bd)])); t.tube(8, 8, y0 + 10, y0 + 12, r * .78, metal(g, b)); t.tube(8, 8, y0 + 12, y0 + 13.4, r * .46, metal(g, b if not d["smart"] else WHITE)); t.box(7.5, y0 + 13.4, 7.5, 8.5, y0 + 14.4, 8.5, metal(g, STEEL))
        t.tube(8, 8, y0 + 1, y0 + 3, r * .62, metal(g, np.array(b) * .9)); fins(t, r * .5, y0 - 1, y0 + 2.6, r * .62, np.array(b) * .8)
        if d["smart"]: t.box(8 - r - .8, y0 + 5, 7.75, 8 + r + .8, y0 + 9, 8.25, flat(g, np.array(b) * 1.15))
    elif look == "mine":
        r = d["r"]; b = d["body"]; t.tube(8, 8, 5, 9.5, r, metal(g, b, [(1, 1, d["band"])])); t.tube(8, 8, 9.5, 11.5, r * .7, metal(g, b)); t.box(7.5, 11.5, 7.5, 8.5, 13, 8.5, metal(g, STEEL)); t.tube(8, 8, 3.4, 5, r * .6, metal(g, b)); t.box(7.5, 1.5, 7.5, 8.5, 3.4, 8.5, metal(g, GRAY)); fins(t, .4, 1, 3, r * .8, STEEL)
    elif look == "can":
        t.tube(8, 8, 3, 11, 2.4, metal(g, d["body"], [(2, 2, d["band"])])); t.tube(8, 8, 11, 12, 1.9, metal(g, BLACK)); t.tube(8, 8, 2, 3, 2.6, metal(g, BLACK))
    elif look == "plate":
        def p(c, w, h):
            a = flat(g, d["body"])(c, w, h)
            if c in "ns" and w > 6: a[2:4, 1:-1] = np.array(d["band"], float); a[h - 3:h - 1, 2:4] = 40; a[h - 3:h - 1, w - 4:w - 2] = 40
            return a
        t.box(3, 3, 6.5, 13, 12, 9.5, p); t.box(5, 12, 7, 11, 13, 9, flat(g, STEEL))
    elif look == "slug":
        c = np.array(d["tint"], float); t.box(7.1, 2, 7.1, 8.9, 12, 8.9, metal(g, (206, 210, 218))); t.box(7.5, 12, 7.5, 8.5, 14.5, 8.5, metal(g, (236, 238, 244))); fins(t, .9, 2, 4.4, 1.2, STEEL)
        for y in (5, 9): t.tube(8, 8, y, y + 1.6, 2.1, metal(g, (72, 78, 88)))
        t.box(6.6, 7.2, 6.6, 9.4, 8.2, 9.4, flat(g, c), glow=True)
    elif look == "flares":
        def p(c, w, h):
            a = flat(g, (74, 82, 88))(c, w, h)
            if c == "u":
                for y in range(1, h - 1, 2):
                    for x in range(1, w - 1, 2): a[y, x] = (250, 170, 70)
            if c in "ns": a[h - 2] = np.array(RED, float)
            return a
        t.box(3.5, 4, 5, 12.5, 11, 11, p); t.box(3.1, 4.8, 4.6, 12.9, 5.6, 11.4, flat(g, BLACK))
    return t
SHOW = {"gui": {"rotation": [20, -30, -42], "scale": [.98, .98, .98]}, "ground": {"translation": [0, 3, 0], "scale": [.55, .55, .55]}, "fixed": {"rotation": [0, 180, -45], "scale": [.95, .95, .95]}, "thirdperson_righthand": {"rotation": [75, 0, 0], "translation": [0, 3, 2], "scale": [.6, .6, .6]}, "thirdperson_lefthand": {"rotation": [75, 0, 0], "translation": [0, 3, 2], "scale": [.6, .6, .6]},
        "firstperson_righthand": {"rotation": [8, 40, -18], "translation": [1, 4.5, 0], "scale": [.62, .62, .62]}, "firstperson_lefthand": {"rotation": [8, 40, -18], "translation": [1, 4.5, 0], "scale": [.62, .62, .62]}, "head": {"translation": [0, 12, 0]}}
FLAT = {"gui": {"rotation": [28, 28, 0], "translation": [0, 0, 0], "scale": [.92, .92, .92]}}
def view(els, im, show, S=64):
    """What the inventory shows of it, for looking at without the game."""
    rx, ry, rz = np.radians(show["gui"]["rotation"]); sc = show["gui"].get("scale", [1, 1, 1])[0]
    X = np.array([[1, 0, 0], [0, np.cos(rx), -np.sin(rx)], [0, np.sin(rx), np.cos(rx)]]); Y = np.array([[np.cos(ry), 0, np.sin(ry)], [0, 1, 0], [-np.sin(ry), 0, np.cos(ry)]]); Z = np.array([[np.cos(rz), -np.sin(rz), 0], [np.sin(rz), np.cos(rz), 0], [0, 0, 1]]); M3 = X @ Y @ Z
    out = np.zeros((S, S, 4)); zb = np.full((S, S), -1e9); q = 5
    for e in els:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        for c, f in e["faces"].items():
            u0, v0, u1, v1 = [t * im.shape[0] / 16 for t in f["uv"]]; w, h = int(round(u1 - u0)), int(round(v1 - v0)); n = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}[c]
            nn = M3 @ np.array(n)
            if nn[2] <= 0: continue
            lit = {"up": 1, "down": .5, "north": .8, "south": .8, "east": .62, "west": .62}[c] if e.get("shade", True) else 1.0
            nu, nv = w * q * 2, h * q * 2; a, b = np.meshgrid((np.arange(nu) + .5) / nu, (np.arange(nv) + .5) / nv)
            if c == "north": P = (x1 - a * (x1 - x0), y1 - b * (y1 - y0), np.full_like(a, z0))
            elif c == "south": P = (x0 + a * (x1 - x0), y1 - b * (y1 - y0), np.full_like(a, z1))
            elif c == "east": P = (np.full_like(a, x1), y1 - b * (y1 - y0), z1 - a * (z1 - z0))
            elif c == "west": P = (np.full_like(a, x0), y1 - b * (y1 - y0), z0 + a * (z1 - z0))
            elif c == "up": P = (x0 + a * (x1 - x0), np.full_like(a, y1), z0 + b * (z1 - z0))
            else: P = (x0 + a * (x1 - x0), np.full_like(a, y0), z1 - b * (z1 - z0))
            p = M3 @ (np.stack([k.ravel() for k in P]) - 8) * sc; col = im[(v0 + b * h).astype(int).clip(0, im.shape[0] - 1), (u0 + a * w).astype(int).clip(0, im.shape[1] - 1)].reshape(-1, 4) * np.array([lit, lit, lit, 1])
            sx = ((p[0] + 8) * S / 16).astype(int); sy = ((8 - p[1]) * S / 16).astype(int); ok = (sx >= 0) & (sx < S) & (sy >= 0) & (sy < S)
            for i in np.nonzero(ok)[0]:
                if p[2][i] > zb[sy[i], sx[i]]: zb[sy[i], sx[i]] = p[2][i]; out[sy[i], sx[i]] = col[i]
    return out
shots = {}
for old in os.listdir(A + "models/item"):
    if old.startswith("round_"): os.remove(A + "models/item/" + old)
for id, d in T.items():
    th = draw(id, d); im, els = th.sheet(); show = dict(SHOW, **FLAT) if d["look"] in ("belt", "plate", "flares") else SHOW
    if d["look"] == "pod": show = dict(SHOW, gui={"rotation": [24, -34, -20], "scale": [.8, .8, .8]})
    os.makedirs(A + "textures/item/round", exist_ok=True); Image.fromarray(im).save(A + "textures/item/round/%s.png" % id, optimize=True)
    put(A + "models/item/round_%s.json" % id, {"textures": {"t": N + "item/round/" + id, "particle": N + "item/round/" + id}, "elements": els, "display": show, "gui_light": "side"})
    put(A + "items/round_%s.json" % id, {"model": {"type": "minecraft:model", "model": N + "item/round_" + id}})
    if len(sys.argv) > 1: shots[id] = view(els, im, show)

# ------------------------------------------------------------------------------------------------- the four keys of the Monolith and the shard of its Warden
GLOWS = [(0x6F, 0xD0, 0xFF), (0x7C, 0xE0, 0x8A), (0xF0, 0xB0, 0x4A), (0xE8, 0x60, 0x5A)]; STONE, STONE2, GOLD = (30, 32, 40), (46, 50, 62), (170, 146, 92)
def crystal(rng, col):
    """Something that shines from within: bright down the middle, with a few sparks."""
    col = np.array(col, float)
    def paint(c, w, h):
        x = np.abs((np.arange(w) + .5) / w - .5) * 2; a = np.zeros((h, w, 3)); a[:] = col * (1.12 - .34 * x)[None, :, None] + 50 * (1 - x)[None, :, None]
        for _ in range(max(1, w * h // 9)): a[rng.integers(h), rng.integers(w)] = np.minimum(255, col * .4 + 160)
        return a
    return paint
def relic(k):
    t = Thing("relic%d" % k); g = t.rng
    if k <= 4:                                                                         # a slab with a cut corner and a slit of light; below it the bit, with as many teeth as its number
        c = GLOWS[k - 1]; rock = flat(g, STONE, noise=.09); t.box(5, 7, 6.5, 11, 14, 9.5, rock); t.box(6, 14, 6.5, 11, 15, 9.5, rock); t.box(8, 15, 6.5, 11, 16, 9.5, rock)
        t.box(7.4, 8.4, 6.3, 8.6, 13.4, 9.7, crystal(g, c), glow=True); t.box(4.6, 6, 6.1, 11.4, 7, 9.9, metal(g, GOLD)); t.box(7.1, -1, 7.1, 8.9, 6, 8.9, metal(g, STONE2, [(1, 1, GOLD)])); t.box(6.8, -2, 6.8, 9.2, -1, 9.2, metal(g, GOLD))
        for i in range(k): t.box(8.9, -.9 + i * 1.6, 7.4, 11.6 - (i % 2) * .9, .2 + i * 1.6, 8.6, crystal(g, c), glow=True)
        return t, dict(SHOW, gui={"rotation": [18, -32, -40], "translation": [-.3, .3, 0], "scale": [.86, .86, .86]}, ground={"translation": [0, 5, 0], "scale": [.9, .9, .9]}, **{h: {"rotation": [0, 90, 180], "translation": [0, 3.4, 1], "scale": [.62, .62, .62]} for h in ("thirdperson_righthand", "thirdperson_lefthand")}, **{h: {"rotation": [8, 40, 162], "translation": [1, 3.2, 0], "scale": [.62, .62, .62]} for h in ("firstperson_righthand", "firstperson_lefthand")})
    c = (0x8A, 0xE6, 0xFF); t.box(6.6, 1, 6.6, 9.4, 13, 9.4, crystal(g, c), glow=True); t.box(7.2, 13, 7.2, 8.8, 15, 8.8, crystal(g, c), glow=True)
    t.box(4.2, 1, 7, 6.6, 8, 9, crystal(g, (70, 170, 220)), glow=True); t.box(9.4, 1, 6.4, 11.6, 10, 8.4, crystal(g, (90, 190, 235)), glow=True); t.box(7, 1, 9.4, 9, 6, 11.2, crystal(g, (70, 170, 220)), glow=True); t.box(4.4, 0, 5.4, 11.6, 2, 11, flat(g, STONE, noise=.1))
    return t, dict(SHOW, gui={"rotation": [16, 34, -14], "scale": [.96, .96, .96]}, ground={"translation": [0, 4, 0], "scale": [.8, .8, .8]})
for k in range(1, 6):
    n = "monolith_key_%d" % k if k <= 4 else "monolith_shard"; th, show = relic(k); im, els = th.sheet(); Image.fromarray(im).save(A + "textures/item/%s.png" % n, optimize=True)
    put(A + "models/item/%s.json" % n, {"textures": {"t": N + "item/" + n, "particle": N + "item/" + n}, "elements": els, "display": show, "gui_light": "side"}); put(A + "items/%s.json" % n, {"model": {"type": "minecraft:model", "model": N + "item/" + n}})
    if len(sys.argv) > 1: shots["~" + n] = view(els, im, show)

# ---------------------------------------------------------------------------------------------------------------------- what the game reads
full = lambda i: i if ":" in i else i
with open(D + "rounds.txt", "w", encoding="utf-8") as o:
    o.write("# Written by tools/gen_rounds.py: change the table there, not here.\n# id, tab of the press, rounds in one thing, things in a slot, how many a job makes, seconds, what goes in\n")
    for id, d in T.items(): o.write("%s %s %d %d %d %d %s\n" % (id, d["group"], d["n"], d["stack"], d["made"], d["sec"], " ".join("%s=%d" % kv for kv in d["cost"].items())))
    o.write("# what each machine takes: tanks ap he gm, launchers shot belt big, cars gun, mortars mine\n")
    for i, v in M.items(): o.write("@%s %s\n" % (i, " ".join("%s=%s" % kv for kv in v.items())))
    o.write("# helicopters, aircraft and ships: by the name of the slot\n@* %s\n" % " ".join("%s=%s" % kv for kv in SLOT.items()))

# ----------------------------------------------------------------------------------------------------------------------------- the press
STEELS = [(52, 58, 54), (66, 74, 66), (78, 88, 76), (92, 104, 88), (116, 130, 108)]
def pic(p, a): os.makedirs(os.path.dirname(p), exist_ok=True); Image.fromarray(np.uint8(np.clip(a, 0, 255))).save(p)
def plate(seed):
    r = np.random.default_rng(seed); a = np.zeros((16, 16, 3))
    for y in range(16):
        for x in range(16): a[y, x] = STEELS[2 if r.random() < .66 else 1 if r.random() < .6 else 3]
    a[0] = STEELS[4]; a[15] = STEELS[0]; a[:, 0] = STEELS[3]; a[:, 15] = STEELS[0]
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)): a[y, x] = (150, 156, 150); a[y + (1 if y < 8 else -1), x] = STEELS[0]
    return a
def front(seed, on=None):
    a = plate(seed)
    a[4:13, 3:13] = (30, 32, 32); a[4, 3:13] = (18, 20, 20); a[12, 3:13] = (92, 96, 92)
    h = 0 if on is None else on                                                       # the ram goes up and down over a row of cases
    a[4:7 + h, 6:10] = (150, 156, 164); a[6 + h, 5:11] = (196, 202, 208)
    for x in (4, 7, 11): a[10:12, x:x + 1] = BRASS; a[9, x] = COPPER if on is None or x != 7 else (250, 210, 110)
    a[14, 2:14:2] = YELLOW; a[14, 3:14:2] = BLACK; a[2, 7:9] = (90, 96, 90) if on is None else (120, 250, 120); return a
def top(seed): a = plate(seed); a[5:11, 5:11] = (150, 156, 164); a[6:10, 6:10] = (196, 202, 208); a[7:9, 7:9] = (60, 64, 68); return a
pic(A + "textures/block/shell_press_side.png", plate(41)); pic(A + "textures/block/shell_press_top.png", top(42)); pic(A + "textures/block/shell_press_front.png", front(43)); pic(A + "textures/block/shell_press_front_on.png", np.concatenate([front(43, k) for k in (0, 1, 2, 1)])); put(A + "textures/block/shell_press_front_on.png.mcmeta", {"animation": {"frametime": 5}})
def cube(a, b, tex, front=None, up=None):
    f = {}
    for c in ("north", "south", "east", "west", "up", "down"):
        w = abs(b[0] - a[0]) if c in ("north", "south", "up", "down") else abs(b[2] - a[2]); h = abs(b[1] - a[1]) if c not in ("up", "down") else abs(b[2] - a[2]); f[c] = {"texture": "#" + (front if front and c == "north" else up if up and c == "up" else tex), "uv": [0, 0, min(16, max(1, w)), min(16, max(1, h))]}
    return {"from": a, "to": b, "faces": f}
for on in ("", "_on"):
    put(A + "models/block/shell_press%s.json" % on, {"parent": "minecraft:block/block", "textures": {"s": N + "block/shell_press_side", "f": N + "block/shell_press_front" + on, "t": N + "block/shell_press_top", "particle": N + "block/shell_press_side"},
        "elements": [cube([0, 0, 0], [16, 14, 16], "s", "f", "t"), cube([3, 14, 3], [13, 20, 13], "s"), cube([5, 20, 5], [11, 23, 11], "t"), cube([-1, 3, 4], [0, 10, 12], "s"), cube([16, 3, 4], [17, 10, 12], "s")]}, 1)
v = {}
for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
    for lit in (False, True):
        q = {"model": N + "block/shell_press" + ("_on" if lit else "")}
        if y: q["y"] = y
        v["facing=%s,lit=%s" % (f, str(lit).lower())] = q
put(A + "blockstates/shell_press.json", {"variants": v}, 1); put(A + "items/shell_press.json", {"model": {"type": "minecraft:model", "model": N + "block/shell_press"}}, 1)
put(D + "loot_table/blocks/shell_press.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": N + "shell_press"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, 1)
put(D + "recipe/shell_press.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["ipi", "sas", "iri"], "key": {"i": "minecraft:iron_ingot", "p": "minecraft:piston", "s": N + "part_steel", "a": "minecraft:anvil", "r": "minecraft:redstone_block"}, "result": {"id": N + "shell_press", "count": 1}}, 1)
has = lambda what: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": what}]}}
put(D + "advancement/recipes/shell_press.json", {"parent": "minecraft:recipes/root", "criteria": {"has_steel": has(N + "part_steel"), "has_anvil": has("minecraft:anvil"), "has_it": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": N + "shell_press"}}}, "requirements": [["has_steel", "has_anvil", "has_it"]], "rewards": {"recipes": [N + "shell_press"]}}, 1)

# ---------------------------------------------------------------------------------------------------------- the ammunition of every army, for chests
ARMY = {"ru": "ap125 he125 he152 gd152 ap30 he30 b127 b23 b30air b30aa kornet s8 shturm r73 r77 z57e6 z9m331 r122 fab500 kab500 mine120", "ua": "ap125 he125 he152 ap30 he30 b127 kornet s8 r73 r122 r132 mine120 z9m37", "us": "ap120 he120 he155 gd155 ap25 he25 b127 b20 b30gau tow hellfire hydra aim120 stinger gmlrs pac3 mk82 gbu31 maverick", "de": "ap120 he120 he155 gd155 ap30 he30 ap35 he35 flak35 b20 b27 b127 spike irist meteor", "gb": "ap120 hesh120 he155 ap30 he30 b127 spike meteor stormshadow mk13 b27", "fr": "ap120 he120 he155 b127 b20 b30air mica aasm s68 bl250 scalp", "cn": "ap125 he125 he155 gd155 ap30 he30 b127 b30air pl15 ls6 z9m317 kornet", "il": "ap120 he120 he155 b127 ap30 he30 spike tamir hellfire mk82 aim120", "mono": "ap152 he152 slug_rail slug57 b30aa kornet z48n6 r37 thermo220 r300 fab3000 aps_charge"}
HUGE = {"stormshadow", "scalp", "z48n6", "fab3000", "gmlrs", "pac3", "z9m317", "r300", "thermo220", "gbu31", "kab500"}
def entry(i, w): d = T[i]; lo, hi = (1, 2) if i in HUGE else (2, 5) if d["group"] in (MISSILE, BOMB, HEAVY) else (2, 6) if d["group"] == BELT else (4, 12); return {"type": "minecraft:item", "name": N + "round_" + i, "weight": w, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": min(hi, d["stack"])}}]}
extra = [{"type": "minecraft:item", "name": N + "round_smoke_pot", "weight": 4, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 4}}]}, {"type": "minecraft:item", "name": N + "round_flares", "weight": 3, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}}]}]
for a, l in ARMY.items():
    put(D + "loot_table/chests/rounds_%s.json" % a, {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 3, "max": 6}, "entries": [entry(i, 3 if i in HUGE else 10) for i in l.split()] + extra}]}, 1)
put(D + "loot_table/chests/rounds.json", {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 3, "max": 6}, "entries": [{"type": "minecraft:loot_table", "value": N + "chests/rounds_" + a, "weight": 1} for a in ("ru", "us", "de", "cn")] + extra}]}, 1)
put(R + "data/monolith_f35b/tags/item/rounds.json", {"values": [N + "round_" + i for i in T]}, 1)

# ------------------------------------------------------------------------------------------------------------------------------- names
def tongue(path, words):
    s = open(path, encoding="utf-8").read(); L = s.rstrip("\n").split("\n"); keep = [l for l in L if not any(l.strip().startswith('"%s"' % p) or l.strip().startswith('"' + p) for p in ("item.monolith_f35b.round_", "block.monolith_f35b.shell_press"))]
    a = [i for i, l in enumerate(keep) if '"hud.monolith_f35b.probe_ores2"' in l][0]; keep[a + 1:a + 1] = ["  %s: %s," % (json.dumps(k, ensure_ascii=False), json.dumps(v, ensure_ascii=False)) for k, v in words.items()]
    s = "\n".join(keep); json.loads(s); open(path, "w", encoding="utf-8").write(s + ("\n" if True else ""))
tongue(A + "lang/ru_ru.json", dict({"item.monolith_f35b.round_" + i: d["ru"] for i, d in T.items()}, **{"block.monolith_f35b.shell_press": "Снарядный пресс «Арсенал»"})); tongue(A + "lang/en_us.json", dict({"item.monolith_f35b.round_" + i: d["en"] for i, d in T.items()}, **{"block.monolith_f35b.shell_press": "Shell press"}))
if len(sys.argv) > 1:
    n = 14; S = 64; rows = (len(shots) + n - 1) // n; big = np.zeros((rows * (S + 6), n * (S + 6), 3)); big[:] = (139, 139, 139)
    for k, (i, a) in enumerate(shots.items()): y, x = k // n * (S + 6) + 3, k % n * (S + 6) + 3; al = a[..., 3:] / 255; big[y:y + S, x:x + S] = big[y:y + S, x:x + S] * (1 - al) + a[..., :3] * al
    Image.fromarray(np.uint8(np.clip(big, 0, 255))).resize((n * (S + 6) * 2, rows * (S + 6) * 2), 0).save(sys.argv[1])
print(len(T), "kinds of ammunition,", len(M), "machines,", len(SLOT), "slots")
