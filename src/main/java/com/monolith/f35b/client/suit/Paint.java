package com.monolith.f35b.client.suit;

import java.util.Map;
import java.util.Set;

/**
 * Repaints the sheet of a vehicle in a camouflage. Every texel knows from the mesh where on the hull it lies, so the pattern runs on over seams; only what has the
 * colours of the old paint is changed, and its light and shade stay: rubber, steel, glass, lamps and markings are left alone. Nothing of the game in here, it works on a thread of its own.
 */
public final class Paint {
    /** Base, two patches, light patch; the last two numbers: size of a patch in metres and of a square of a digital pattern, 0 for soft edges. */
    private static final Map<String, float[]> KIND = Map.ofEntries(
            e("emr", 0x5c6040, 0x3b4430, 0x25291f, 0x7a7250, .75f, .11f), e("multi", 0x80775a, 0x5f6446, 0x4a3f2f, 0xa3987a, 1.0f, 0), e("mm14", 0x857f62, 0x67674b, 0x46422f, 0xa19a7e, .8f, .13f), e("fleck", 0x565c3e, 0x36432c, 0x5c4232, 0x20241a, .42f, 0),
            e("mtp", 0x7d7552, 0x4f5c38, 0x4b3b28, 0xa99e76, 1.15f, 0), e("cce", 0x8a7a59, 0x5c5d3d, 0x56402e, 0xa69673, 1.3f, 0), e("xing", 0x6c6b4a, 0x4c4e36, 0x3b3428, 0x8d8762, .7f, .10f), e("autumn", 0x5e4e38, 0x40352a, 0x2a2820, 0x75654a, .9f, 0),
            e("gray", 0x4b4f53, 0x3a3e42, 0x292c2f, 0x5d6266, 1.1f, .16f), e("night", 0x2b323a, 0x20262d, 0x171b20, 0x38414b, 1.1f, 0), e("black", 0x26282b, 0x1d1f22, 0x17181a, 0x2f3236, 1.2f, 0), e("olive", 0x5a5c3c, 0x52543a, 0x484a30, 0x646644, 1.6f, 0),
            e("tan", 0xa08a62, 0x8a7550, 0x6e5c3e, 0xb8a278, 1.3f, 0), e("snow", 0xc9ccc8, 0xa9adab, 0x6d7270, 0xe2e4e0, 1.1f, 0));
    private static Map.Entry<String, float[]> e(String n, int a, int b, int c, int d, float size, float cell) { float[] f = new float[14]; int[] q = {a, b, c, d}; for (int i = 0; i < 4; i++) { f[i * 3] = q[i] >> 16 & 255; f[i * 3 + 1] = q[i] >> 8 & 255; f[i * 3 + 2] = q[i] & 255; } f[12] = size; f[13] = cell; return Map.entry(n, f); }
    /** Parts that are never painted, whatever their colour. */
    private static final Set<String> BARE = Set.of("wheel", "road", "sprocket", "idler", "roller", "link", "track", "rotor", "prop", "disc", "pusher", "trotor", "hub", "missile", "chute", "nozzle", "stores", "beam", "bolt", "charge", "cells", "glow", "lamps", "hlamps", "glamps", "slamps", "headlight", "taillight", "rocket", "cap", "swheel", "whip", "canopy", "booster", "inside", "hold", "ramp", "cargo", "windows", "flame", "jack", "screen", "gland", "noz");
    public static boolean bare(String part) { return part.contains("@") || part.endsWith("glow") || BARE.contains(part.replaceAll("(_[a-z0-9]+)?\\d*$", "")) || BARE.contains(part.replaceAll("\\d+$", "")) || part.startsWith("wheel") || part.startsWith("nozzle") || part.startsWith("stores"); }

    /** quads: four corners after each other, x y z; uv the same way, 0 to 1. argb: the old sheet; the new one comes back. */
    public static int[] coat(int[] argb, int w, int h, float[][] pos, float[][] uv, String camo) {
        float[] k = KIND.get(camo); if (k == null) return argb;
        float[] at = new float[w * h * 3]; boolean[] on = new boolean[w * h]; float lx = 1e9f, hx = -1e9f, lz = 1e9f, hz = -1e9f;
        for (int p = 0; p < pos.length; p++) for (int q = 0; q < pos[p].length / 12; q++) { tri(pos[p], uv[p], q * 4, 0, 1, 2, w, h, at, on); tri(pos[p], uv[p], q * 4, 0, 2, 3, w, h, at, on); }
        for (float[] a : pos) for (int i = 0; i < a.length; i += 3) { lx = Math.min(lx, a[i]); hx = Math.max(hx, a[i]); lz = Math.min(lz, a[i + 2]); hz = Math.max(hz, a[i + 2]); }
        // the old paint: four middling colours of what is on the hull
        int[] pick = new int[24000]; int n = 0; long seed = 12345; for (int i = 0; i < pick.length * 40 && n < pick.length; i++) { seed = seed * 6364136223846793005L + 1442695040888963407L; int j = (int) ((seed >>> 33) % (w * h)); if (on[j] && plain(argb[j])) pick[n++] = argb[j]; }
        if (n < 200) return argb;
        float[] lum = new float[n]; for (int i = 0; i < n; i++) lum[i] = l(pick[i]); java.util.Arrays.sort(lum); float med = lum[n / 2], low = Math.min(34, med * .45f), dark = low * .72f;
        float[][] c = new float[5][]; for (int i = 0; i < 5; i++) { float want = lum[(int) (n * (.12 + .19 * i))]; int b = 0; for (int j = 0; j < n; j++) if (Math.abs(l(pick[j]) - want) < Math.abs(l(pick[b]) - want)) b = j; c[i] = new float[]{r(pick[b]), g(pick[b]), b(pick[b])}; }
        for (int it = 0; it < 7; it++) { float[][] s = new float[5][4]; for (int j = 0; j < n; j++) { if (l(pick[j]) < low) continue; int b = near(c, pick[j]); s[b][0] += r(pick[j]); s[b][1] += g(pick[j]); s[b][2] += b(pick[j]); s[b][3]++; } for (int i = 0; i < 5; i++) if (s[i][3] > 0) for (int d = 0; d < 3; d++) c[i][d] = s[i][d] / s[i][3]; }
        float[] cl = new float[5]; int[] many = new int[5]; for (int i = 0; i < 5; i++) cl[i] = .30f * c[i][0] + .59f * c[i][1] + .11f * c[i][2]; for (int j = 0; j < n; j++) many[near(c, pick[j])]++;
        float top = 0; for (int i = 0; i < 5; i++) if (many[i] > n * .06f) top = Math.max(top, cl[i]);
        float big = Math.max(hx - lx, hz - lz), size = k[12] * Math.max(.35f, Math.min(4.5f, (float) Math.pow(big / 7, .8))), cell = k[13] * Math.max(.4f, Math.min(3f, (float) Math.pow(big / 7, .7)));
        int[] out = argb.clone(); float[] mix = new float[3];
        for (int i = 0; i < w * h; i++) {
            if (!on[i]) continue; int o = argb[i]; float L = l(o); if (L < dark) continue;
            float keep = 1 - Math.min(1, (L - dark) / Math.max(1, low - dark)); keep = Math.max(keep, Math.min(1, Math.max(0, (L - top * 1.32f) / (top * .25f + 6))));           // deep shadow and rubber; markings brighter than any paint
            int b = near(c, o); float far = Math.abs(r(o) - c[b][0]) + Math.abs(g(o) - c[b][1]) + Math.abs(b(o) - c[b][2]), sat = Math.max(r(o), Math.max(g(o), b(o))) - Math.min(r(o), Math.min(g(o), b(o))), cs = Math.max(c[b][0], Math.max(c[b][1], c[b][2])) - Math.min(c[b][0], Math.min(c[b][1], c[b][2]));
            keep = Math.max(keep, Math.min(1, Math.max(0, (sat - cs * 1.5f - 34) / 26)));                                                                                    // lamps, stars, warning stripes
            if (keep >= 1) continue;
            float x = at[i * 3], y = at[i * 3 + 1], z = at[i * 3 + 2]; if (cell > 0) { x = (float) Math.floor(x / cell) * cell; y = (float) Math.floor(y / cell) * cell; z = (float) Math.floor(z / cell) * cell; }
            float sx = x / size, sy = y / size * 1.5f, sz = z / size;
            float u = noise(sx, sy, sz, 1) + .45f * noise(sx * 2.7f, sy * 2.7f, sz * 2.7f, 2), v = noise(sx + 31, sy + 7, sz + 11, 3) + .45f * noise(sx * 2.7f + 5, sy * 2.7f, sz * 2.7f, 4);
            float soft = cell > 0 ? .001f : .03f; for (int d = 0; d < 3; d++) mix[d] = k[d]; lay(mix, k, 3, step(u, .08f, soft)); lay(mix, k, 6, step(v, .46f, soft)); lay(mix, k, 9, step(-v, .62f, soft));
            float shade = (float) (Math.pow(L / Math.max(8, cl[b]), .72) * Math.pow(L / Math.max(8, med), .28)); shade = Math.max(.30f, Math.min(1.7f, shade));
            out[i] = o & 0xFF000000 | mixed(r(o), mix[0] * shade, keep) << 16 | mixed(g(o), mix[1] * shade, keep) << 8 | mixed(b(o), mix[2] * shade, keep);
        }
        return out;
    }
    private static int mixed(float old, float now, float keep) { return Math.max(0, Math.min(255, Math.round(now + (old - now) * keep))); }
    private static void lay(float[] m, float[] k, int at, float a) { for (int d = 0; d < 3; d++) m[d] += (k[at + d] - m[d]) * a; }
    private static float step(float x, float at, float soft) { return Math.max(0, Math.min(1, (x - at) / soft + .5f)); }
    private static int r(int c) { return c >> 16 & 255; } private static int g(int c) { return c >> 8 & 255; } private static int b(int c) { return c & 255; }
    private static float l(int c) { return .30f * r(c) + .59f * g(c) + .11f * b(c); }
    /** Not a lamp and not a star: those must not make the choice of the old colours. */
    private static boolean plain(int c) { int hi = Math.max(r(c), Math.max(g(c), b(c))), lo = Math.min(r(c), Math.min(g(c), b(c))); return hi - lo < 95; }
    private static int near(float[][] c, int o) { int b = 0; float bd = 1e9f; for (int i = 0; i < c.length; i++) { float x = r(o) - c[i][0], y = g(o) - c[i][1], z = b(o) - c[i][2], d = x * x + y * y + z * z; if (d < bd) { bd = d; b = i; } } return b; }

    /** Where every texel of a triangle lies, half a texel more all round so that no seam stays unpainted. */
    private static void tri(float[] p, float[] t, int o, int a, int b, int c, int w, int h, float[] at, boolean[] on) {
        a += o; b += o; c += o; float ax = t[a * 2] * w, ay = t[a * 2 + 1] * h, bx = t[b * 2] * w, by = t[b * 2 + 1] * h, cx = t[c * 2] * w, cy = t[c * 2 + 1] * h, d = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax); if (Math.abs(d) < 1e-5f) return;
        int x0 = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)) - 1)), x1 = Math.min(w - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx)) + 1)), y0 = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy)) - 1)), y1 = Math.min(h - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy)) + 1));
        float ex = 1.1f * (Math.abs(by - cy) + Math.abs(bx - cx)) / Math.abs(d), ey = 1.1f * (Math.abs(cy - ay) + Math.abs(cx - ax)) / Math.abs(d), ez = 1.1f * (Math.abs(ay - by) + Math.abs(ax - bx)) / Math.abs(d);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            float X = x + .5f, Y = y + .5f, u = ((bx - X) * (cy - Y) - (by - Y) * (cx - X)) / d, v = ((cx - X) * (ay - Y) - (cy - Y) * (ax - X)) / d, s = 1 - u - v; boolean in = u >= 0 && v >= 0 && s >= 0; int i = y * w + x;
            if (!in && (on[i] || u < -ex || v < -ey || s < -ez)) continue;
            on[i] = true; for (int e = 0; e < 3; e++) at[i * 3 + e] = u * p[a * 3 + e] + v * p[b * 3 + e] + s * p[c * 3 + e];
        }
    }
    private static float hash(int x, int y, int z, int s) { int h = x * 374761393 + y * 668265263 + z * 2147483647 + s * 974634777; h = (h ^ h >>> 13) * 1274126177; h ^= h >>> 16; return (h & 0xFFFF) / 32767.5f - 1; }
    private static float noise(float x, float y, float z, int s) {
        int i = (int) Math.floor(x), j = (int) Math.floor(y), k = (int) Math.floor(z); float a = x - i, b = y - j, c = z - k; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b); c = c * c * (3 - 2 * c);
        float p = hash(i, j, k, s) * (1 - a) + hash(i + 1, j, k, s) * a, q = hash(i, j + 1, k, s) * (1 - a) + hash(i + 1, j + 1, k, s) * a, r = hash(i, j, k + 1, s) * (1 - a) + hash(i + 1, j, k + 1, s) * a, t = hash(i, j + 1, k + 1, s) * (1 - a) + hash(i + 1, j + 1, k + 1, s) * a;
        return ((p * (1 - b) + q * b) * (1 - c) + (r * (1 - b) + t * b) * c) * 1.7f;
    }
    private Paint() { }
}
