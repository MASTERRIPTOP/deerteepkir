"""The man of the ultra trailer and his pistol: from his own skin, the same with shut eyes and his eyes alone; a holster; the golden pistol as an item model with its
texture and six more with a glint at six places along it.   usage: gen_rip.py <skin.png> <assets/monolith_f35b>"""
import sys, json, os
from PIL import Image

skin_path, out = sys.argv[1], sys.argv[2]
npc = os.path.join(out, 'textures/entity/npc'); item_tex = os.path.join(out, 'textures/item'); models = os.path.join(out, 'models/item'); items = os.path.join(out, 'items')
for d in (npc, item_tex, models, items): os.makedirs(d, exist_ok=True)

# ---------------------------------------------------------------- the skin
skin = Image.open(skin_path).convert('RGBA'); assert skin.size == (64, 64), skin.size
skin.save(os.path.join(npc, 'rip.png'))
EYES = [(10, 11), (10, 12), (13, 11), (13, 12)]; WHITES = [(9, 12), (14, 12)]
shut = skin.copy(); p = shut.load()
lid = (226, 181, 155, 255); lash = (96, 62, 52, 255)
for x, y in EYES + WHITES: p[x, y] = lid if y == 11 else lash
shut.save(os.path.join(npc, 'rip_shut.png'))
eyes = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); p = eyes.load()
for x, y in EYES: p[x, y] = (255, 34, 60, 255) if y == 12 else (214, 20, 44, 255)
eyes.save(os.path.join(npc, 'rip_eyes.png'))

# ---------------------------------------------------------------- the holster: black leather, a paler edge, one gold stud
h = Image.new('RGBA', (32, 16), (21, 21, 27, 255)); p = h.load()
for x in range(32):
    for y in range(16):
        n = (x * 7 + y * 13) % 5
        p[x, y] = (21 + n, 21 + n, 27 + n, 255)
for x in range(32): p[x, 0] = (38, 38, 46, 255); p[x, 9] = (34, 34, 42, 255)
p[6, 5] = (232, 183, 59, 255)
h.save(os.path.join(npc, 'rip_holster.png'))

# ---------------------------------------------------------------- the pistol
# model units; z from the muzzle (0) to the back of the slide (16), y up, x across with 8 in the middle. In a hand one unit is half a pixel of the arm.
GOLD = [(74, 50, 6), (122, 84, 10), (176, 125, 18), (217, 165, 32), (246, 201, 69), (255, 232, 138)]
PARTS = [  # name, from, to, rotation about x (degrees, origin) or None, base tone
    ('barrel', (6.75, 7.0, 0.0), (9.25, 10.0, 8.0), None, 3),
    ('rib', (7.5, 10.0, 0.4), (8.5, 10.45, 8.0), None, 4),
    ('slide', (6.5, 7.5, 8.0), (9.5, 10.25, 16.0), None, 3),
    ('frame', (6.75, 5.5, 3.0), (9.25, 7.5, 16.0), None, 2),
    ('foresight', (7.75, 10.45, 0.5), (8.25, 10.95, 1.2), None, 1),
    ('backsight', (7.0, 10.25, 15.0), (9.0, 10.85, 15.6), None, 1),
    ('guard_low', (7.25, 3.5, 6.5), (8.75, 4.0, 10.6), None, 2),
    ('guard_front', (7.25, 4.0, 6.5), (8.75, 5.5, 7.0), None, 2),
    ('trigger', (7.6, 4.2, 9.0), (8.4, 5.5, 9.5), None, 1),
    ('grip', (6.6, 0.0, 10.5), (9.4, 5.75, 14.5), (-22.5, (8, 5.5, 12.5)), 2),
    ('magazine', (6.9, -0.35, 10.3), (9.1, 0.1, 14.7), (-22.5, (8, 5.5, 12.5)), 1),
    ('hammer', (7.5, 9.0, 16.0), (8.5, 10.2, 16.55), None, 1),
]
T = 64; DENS = 2.0                                                      # texels on a side, texels a unit
FACES = ('north', 'south', 'west', 'east', 'up', 'down')

def face_size(f, a, b):
    dx, dy, dz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
    return {'north': (dx, dy), 'south': (dx, dy), 'west': (dz, dy), 'east': (dz, dy), 'up': (dx, dz), 'down': (dx, dz)}[f]

def point(f, a, b, s, t):
    """The place of the model that the texel at s, t of a face shows; s to the right, t downwards, 0..1."""
    x0, y0, z0 = a; x1, y1, z1 = b
    if f == 'north': return (x1 - s * (x1 - x0), y1 - t * (y1 - y0), z0)
    if f == 'south': return (x0 + s * (x1 - x0), y1 - t * (y1 - y0), z1)
    if f == 'west': return (x0, y1 - t * (y1 - y0), z0 + s * (z1 - z0))
    if f == 'east': return (x1, y1 - t * (y1 - y0), z1 - s * (z1 - z0))
    if f == 'up': return (x0 + s * (x1 - x0), y1, z0 + t * (z1 - z0))
    return (x0 + s * (x1 - x0), y0, z1 - t * (z1 - z0))

M = ["X...X", "XX.XX", "X.X.X", "X...X", "X...X"]
def tone(name, f, base, x, y, z):
    k = base + {'up': 1, 'down': -1, 'north': 0, 'south': -1, 'west': 0, 'east': 0}[f]
    side = f in ('west', 'east')
    if name == 'barrel':
        if f == 'north' and abs(x - 8) < 0.62 and abs(y - 8.6) < 0.62: return (20, 16, 8)                 # the mouth
        if side and y > 9.4: k += 1
        if side and y < 7.6: k -= 1
    if name == 'slide':
        if side and z > 12.2 and z < 15.6 and int(z * 2) % 2 == 0: k -= 2                                  # the grooves to pull it back by
        if f == 'east' and 8.6 < z < 11.2 and y > 8.8: return (28, 22, 10)                                 # where the case leaves
        if side and y > 9.6: k += 1
        if side and y < 7.9: k -= 1
    if name == 'frame':
        if side and y < 6.0: k -= 1
        if side and abs(z - 11.4) < 0.3 and abs(y - 6.9) < 0.3: k -= 2                                     # a pin
        if side and abs(z - 4.2) < 0.3 and abs(y - 6.6) < 0.3: k -= 2
    if name == 'grip' and side:
        gy, gz = int((5.6 - y) * 2), int((z - 10.5) * 2)                                                   # the owner's letter, cut into the grip
        if 2 <= gy < 7 and 1 <= gz < 6:
            row = M[gy - 2]; col = gz - 1 if f == 'west' else 4 - (gz - 1)
            if row[col] == 'X': return GOLD[5]
            k -= 1
        elif (int(y * 2) + int(z * 2)) % 2 == 0: k -= 1
    k = max(0, min(5, k)); r, g, b = GOLD[k]
    n = (int(x * 4) * 7 + int(y * 4) * 13 + int(z * 4) * 5) % 3 - 1
    return (max(0, min(255, r + n * 4)), max(0, min(255, g + n * 4)), max(0, min(255, b + n * 2)))

def build(glint):
    img = Image.new('RGBA', (T, T), (0, 0, 0, 0)); px = img.load(); rects = []
    for pi, (name, a, b, rot, base) in enumerate(PARTS):
        for f in FACES:
            w, hgt = face_size(f, a, b); rects.append((max(1, round(hgt * DENS)), max(1, round(w * DENS)), pi, f))
    rects.sort(key=lambda r: (-r[0], -r[1], r[2], r[3])); place = {}; cx = cy = rowh = 0     # tallest first, shelf by shelf
    for th, tw, pi, f in rects:
        if cx + tw > T: cx = 0; cy += rowh; rowh = 0
        assert cy + th <= T, 'the sheet is full'
        place[(pi, f)] = (cx, cy, tw, th); cx += tw; rowh = max(rowh, th)
    elements = []
    for pi, (name, a, b, rot, base) in enumerate(PARTS):
        faces = {}
        for f in FACES:
            cx, cy, tw, th = place[(pi, f)]
            for i in range(tw):
                for j in range(th):
                    x, y, z = point(f, a, b, (i + 0.5) / tw, (j + 0.5) / th); c = tone(name, f, base, x, y, z)
                    if glint is not None and name in ('barrel', 'slide', 'rib') and f in ('west', 'east', 'up') and abs(z - (y - 8.6) * 0.7 - glint) < 0.75: c = (255, 251, 224)
                    px[cx + i, cy + j] = c + (255,)
            faces[f] = {'uv': [cx * 16.0 / T, cy * 16.0 / T, (cx + tw) * 16.0 / T, (cy + th) * 16.0 / T], 'texture': '#0'}
        e = {'name': name, 'from': list(a), 'to': list(b), 'faces': faces}
        if rot: e['rotation'] = {'angle': rot[0], 'axis': 'x', 'origin': list(rot[1])}
        elements.append(e)
    return img, elements

img, elements = build(None); img.save(os.path.join(item_tex, 'golden_deagle.png'))
display = {
    'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 1.0125, -0.525], 'scale': [0.45, 0.45, 0.45]},
    'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 1.0125, -0.525], 'scale': [0.45, 0.45, 0.45]},
    'firstperson_righthand': {'rotation': [0, 0, 0], 'translation': [1.5, 3.2, -2.5], 'scale': [0.62, 0.62, 0.62]},
    'firstperson_lefthand': {'rotation': [0, 0, 0], 'translation': [1.5, 3.2, -2.5], 'scale': [0.62, 0.62, 0.62]},
    'gui': {'rotation': [0, 90, 0], 'translation': [0, 2.6, 0], 'scale': [0.92, 0.92, 0.92]},
    'ground': {'rotation': [0, 0, 90], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 90, 0], 'translation': [0, 2.6, 0], 'scale': [1, 1, 1]},
}
json.dump({'credit': 'MONOLITH: ARSENAL', 'texture_size': [T, T], 'textures': {'0': 'monolith_f35b:item/golden_deagle', 'particle': 'monolith_f35b:item/golden_deagle'}, 'elements': elements, 'display': display},
          open(os.path.join(models, 'golden_deagle.json'), 'w'), separators=(',', ':'))
entries = []
for g in range(6):
    gi, _ = build(1.2 + g * 2.7); gi.save(os.path.join(item_tex, 'golden_deagle_g%d.png' % g))
    json.dump({'parent': 'monolith_f35b:item/golden_deagle', 'textures': {'0': 'monolith_f35b:item/golden_deagle_g%d' % g, 'particle': 'monolith_f35b:item/golden_deagle'}}, open(os.path.join(models, 'golden_deagle_g%d.json' % g), 'w'), separators=(',', ':'))
    entries.append({'threshold': g + 1, 'model': {'type': 'minecraft:model', 'model': 'monolith_f35b:item/golden_deagle_g%d' % g}})
json.dump({'model': {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': 0, 'fallback': {'type': 'minecraft:model', 'model': 'monolith_f35b:item/golden_deagle'}, 'entries': entries}},
          open(os.path.join(items, 'golden_deagle.json'), 'w'), indent=2)
print('written')
