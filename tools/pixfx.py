#!/usr/bin/env python3
"""Fire, smoke and sparks in big pixels, so that they go with the machines and with the game's own blocks.

  python3 pixfx.py [folder of masters] [folder to write to]

Every picture is averaged down to a few pixels a side, its tones are laid onto a short ramp and its edge gets few steps of
transparency. The masters are kept in git as they were (particle textures before this tool), so it can be run again."""
import glob, os, sys
import numpy as np
from PIL import Image

SIDE = {"fx_ball": 24, "fx_flame": 24, "fx_smoke": 20, "fx_flash": 20, "fx_spark": 8}
RAMP = {"fx_ball": 9, "fx_flame": 8, "fx_smoke": 7, "fx_flash": 6, "fx_spark": 4}


def small(a, n):
    """Averaged with its transparency."""
    h, w = a.shape[:2]
    p = a.astype(np.float32); p[..., :3] *= p[..., 3:] / 255
    q = np.asarray(Image.fromarray(np.uint8(np.clip(p, 0, 255)), "RGBA").resize((n, n), Image.BOX)).astype(np.float32) if h % n else p.reshape(n, h // n, n, w // n, 4).mean((1, 3))
    al = q[..., 3:]
    q[..., :3] = np.where(al > 0, q[..., :3] * 255 / np.maximum(al, 1e-3), 0)
    return np.clip(q, 0, 255)


def steps(a, name):
    al = a[..., 3] / 255
    top = al.max()
    if top <= 0: return np.uint8(a)
    rgb = a[..., :3]; lum = rgb @ np.array([.3, .59, .11], np.float32)
    on = al > .12 * top
    out = np.zeros(a.shape, np.uint8)
    k = RAMP[name]
    if on.any():
        lo, hi = lum[on].min(), lum[on].max(); b = np.clip(((lum - lo) / max(1e-3, hi - lo) * k).astype(int), 0, k - 1)
        for i in range(k):                                                   # one colour for each tone of the ramp
            m = on & (b == i)
            if m.any(): out[m, :3] = np.clip(np.average(rgb[m], axis=0, weights=al[m]), 0, 255)
    lev = np.where(al > .62 * top, 1.0, np.where(al > .34 * top, .66, np.where(on, .33, 0))) * min(1, top * 1.08)
    out[..., 3] = np.uint8(np.round(lev * 255))
    out[~on] = 0
    return out


def main(src, dst):
    for f in sorted(glob.glob(src + "/fx_*.png")):
        n = os.path.basename(f)[:-4]; kind = n.rsplit("_", 1)[0] if n.rsplit("_", 1)[-1].isdigit() else n
        if kind not in SIDE: print("left alone", n); continue
        Image.fromarray(steps(small(np.asarray(Image.open(f).convert("RGBA")), SIDE[kind]), kind), "RGBA").save(os.path.join(dst, n + ".png"))


if __name__ == "__main__":
    P = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/monolith_f35b/textures/particle")
    main(sys.argv[1] if len(sys.argv) > 1 else P, sys.argv[2] if len(sys.argv) > 2 else P)
