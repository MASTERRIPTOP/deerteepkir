#!/usr/bin/env python3
"""The frames of the sights in the pixels of the game's own screens.   python3 pixgui.py <folder of smooth ones> <folder to write to> [times smaller]
Averaged down, tones in steps, a hard edge towards the hole one looks through; what is only a veil (dirt on the glass, a shadow) keeps a few steps of its strength."""
import glob, os, sys
import numpy as np
from PIL import Image


def small(a, k):
    h, w = a.shape[0] // k, a.shape[1] // k
    p = a[:h * k, :w * k].astype(np.float32); p[..., :3] *= p[..., 3:] / 255
    q = p.reshape(h, k, w, k, 4).mean((1, 3)); al = q[..., 3:]
    q[..., :3] = np.where(al > 0, q[..., :3] * 255 / np.maximum(al, 1e-3), 0)
    return q


def work(a, k=4, steps=9, veil=5):
    q = small(a, k); al = q[..., 3]; c = q[..., :3]
    hard = (small(np.dstack([a[..., :3], np.where(a[..., 3] > 200, 255, 0)]), k)[..., 3] > 128)     # metal is metal
    g = c.mean(-1, keepdims=True); c = np.clip(g + (c - g) * 1.12, 0, 255)
    l = c.mean(-1, keepdims=True); st = steps * np.clip(l / 90, .35, 1); c = c * (np.floor(l / st) + .5) * st / np.maximum(l, 1)
    s = 255. / veil; soft = np.clip(np.round(al / s) * s, 0, 255)
    out = np.zeros(q.shape, np.uint8); out[..., :3] = np.clip(c, 0, 255); out[..., 3] = np.where(hard, 255, soft)
    out[out[..., 3] == 0] = 0
    return out


if __name__ == "__main__":
    src, dst = sys.argv[1:3]; k = int(sys.argv[3]) if len(sys.argv) > 3 else 4
    for f in sorted(glob.glob(src + "/*.png")):
        im = Image.open(f)
        if im.size != (1920, 864): continue
        o = Image.fromarray(work(np.array(im.convert("RGBA")), k), "RGBA"); o.save(os.path.join(dst, os.path.basename(f)), optimize=True)
