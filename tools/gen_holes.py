"""Holes in windows: textures/entity/glass_holes.png, four pictures of 16x16 in a row (entity/Glass: HOLE, WEB, DENT, THICK)."""
import math, os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/monolith_f35b/textures/entity/glass_holes.png")
WHITE, PALE, GREY, DARK, BLACK = (246, 250, 252), (214, 226, 232), (164, 180, 190), (70, 80, 88), (18, 20, 23)


def cell(kind, seed):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); px = im.load(); r = random.Random(seed)
    def dot(x, y, c):
        x, y = int(math.floor(x)), int(math.floor(y))
        if 0 <= x < 16 and 0 <= y < 16: px[x, y] = c + (255,)
    hole, ring, rays, far, web = {0: (1.0, 1.9, 7, (3.6, 6.6), 0), 1: (2.3, 3.4, 11, (5.5, 7.9), 2), 2: (0, 2.7, 7, (3.8, 6.2), 0), 3: (1.35, 4.0, 10, (5.2, 7.7), 1)}[kind]
    a0 = r.random()
    ends = [((i + a0 + r.uniform(-.22, .22)) / rays * math.tau, r.uniform(*far)) for i in range(rays)]
    # cracks run outwards and get thinner; rings of the web join them
    for k, (a, l) in enumerate(ends):
        for s in range(int(l * 4)):
            d = s / 4
            dot(8 + math.cos(a) * d, 8 + math.sin(a) * d, PALE if d < l * .62 else GREY)
    for w in range(web):
        d = far[0] * (.78 + .42 * w) if web > 1 else far[0] * .95
        for k in range(rays):
            a, b = ends[k][0], ends[(k + 1) % rays][0] + (math.tau if k == rays - 1 else 0)
            if r.random() < .28: continue
            for s in range(13):
                t = s / 12; x0, y0, x1, y1 = math.cos(a) * d, math.sin(a) * d, math.cos(b) * d, math.sin(b) * d
                dot(8 + x0 + (x1 - x0) * t, 8 + y0 + (y1 - y0) * t, GREY)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + .5 - 8, y + .5 - 8) + r.uniform(-.28, .28)
            if d <= hole: px[x, y] = (BLACK if d < hole - .5 or kind == 0 else DARK) + (255,)
            elif d <= ring: px[x, y] = (WHITE if r.random() < .68 else PALE) + (255,)
    if kind == 2:
        for x, y in ((7, 7), (8, 7), (7, 8)): px[x, y] = GREY + (255,)
        px[8, 8] = DARK + (255,)
    return im


if __name__ == "__main__":
    sheet = Image.new("RGBA", (64, 16), (0, 0, 0, 0))
    for k, s in enumerate((5, 11, 3, 8)): sheet.paste(cell(k, s), (k * 16, 0))
    sheet.save(OUT)
