"""Fonts of the menu and of the sights: narrow cuts of Roboto (SIL Open Font License), Latin and Cyrillic only. python3 tools/gen_fonts.py"""
import glob, os
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
from fontTools import subset
SRC = glob.glob("/usr/share/fonts/**/Roboto[[]wdth,wght].ttf", recursive=True)[0]; OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/monolith_f35b/font/")
os.makedirs(OUT, exist_ok=True)
for name, w in (("ui", 600), ("head", 900)):
    f = instancer.instantiateVariableFont(TTFont(SRC), {"wdth": 75, "wght": w})
    o = subset.Options(); o.layout_features = ["kern"]; o.hinting = False; o.name_IDs = ["*"]; s = subset.Subsetter(o)
    s.populate(unicodes=[*range(32, 127), *range(0xA0, 0x100), *range(0x400, 0x460), 0x490, 0x491, 0x2013, 0x2014, 0x2018, 0x2019, 0x201C, 0x201D, 0x201E, 0x2022, 0x2026, 0x2116, 0x2212, 0x2190, 0x2191, 0x2192, 0x2193, 0x25CF, 0x25B2, 0x25BC, 0x25B6, 0x25C0]); s.subset(f)
    f.save(OUT + name + ".ttf"); print(name, os.path.getsize(OUT + name + ".ttf"))
    open(OUT + name + ".json", "w").write('{"providers": [{"type": "ttf", "file": "monolith_f35b:%s.ttf", "shift": [0, 0], "size": 16, "oversample": 4}, {"type": "reference", "id": "minecraft:default"}]}\n' % name)
