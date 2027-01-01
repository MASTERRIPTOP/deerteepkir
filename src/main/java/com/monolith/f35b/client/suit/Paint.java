package com.monolith.f35b.client.suit;

import com.monolith.f35b.suit.Camo;

import java.util.Set;

/**
 * Repaints the sheet of a vehicle in a camouflage. Every texel knows from the mesh where on the hull it lies, so the pattern runs on over seams; only what has the
 * colours of the old paint is changed, and its light and shade stay: rubber, steel, glass, lamps and markings are left alone. Nothing of the game in here, it works on a thread of its own.
 */
public final class Paint {
    /** Parts that are never painted, whatever their colour. */
    private static final Set<String> BARE = Set.of("link", "track", "rotor", "prop", "disc", "pusher", "trotor", "hub", "missile", "chute", "nozzle", "stores", "beam", "bolt", "charge", "cells", "glow", "lamps", "hlamps", "glamps", "slamps", "headlight", "taillight", "rocket", "cap", "swheel", "whip", "canopy", "booster", "inside", "hold", "ramp", "cargo", "windows", "flame", "jack", "screen", "gland", "noz");
    public static boolean bare(String part) { return part.contains("@") || part.startsWith("in_") || part.startsWith("lit_") || part.endsWith("glow") || BARE.contains(part.replaceAll("(_[a-z0-9]+)?\\d*$", "")) || BARE.contains(part.replaceAll("\\d+$", "")) || part.startsWith("wheel_") || part.matches("wheel[A-Z].*") || part.startsWith("nozzle") || part.startsWith("stores"); }

    /** Up to where a wheel is painted, metres from the axle; the rubber outside stays black. 0: everywhere, -1: nowhere, -2: nowhere, and not on the edge of it either (a track on a small sheet is a few texels). */
    public static float rim(String part, float[] pos) {
        if (bare(part)) return part.startsWith("link") || part.startsWith("track") ? -2 : -1; float k = part.equals("wheel") ? .60f : part.equals("road") ? .80f : 0; if (k == 0) return 0;
        float m = 0; for (int i = 0; i < pos.length; i += 3) m = Math.max(m, pos[i + 1] * pos[i + 1] + pos[i + 2] * pos[i + 2]); return k * (float) Math.sqrt(m);
    }
    /** quads: four corners after each other, x y z; uv the same way, 0 to 1. argb: the old sheet; the new one comes back. */
    public static int[] coat(int[] argb, int w, int h, float[][] pos, float[][] uv, float[] rim, String camo) {
        Camo k = Camo.of(camo); if (k == null) return argb;
        float[] at = new float[w * h * 3]; byte[] on = new byte[w * h];                                    // 0: nothing; otherwise which way the surface looks, plus one; and 4 more on the rim, where nothing but the seam is
        float lx = 1e9f, hx = -1e9f, lz = 1e9f, hz = -1e9f;
        for (int go = 0; go < 2; go++) for (int p = 0; p < pos.length; p++) if (rim[p] < 0 == (go == 1)) for (int q = 0; q < pos[p].length / 12; q++) { tri(pos[p], uv[p], q * 4, 0, 1, 2, w, h, at, on, rim[p]); tri(pos[p], uv[p], q * 4, 0, 2, 3, w, h, at, on, rim[p]); }
        for (int p = 0; p < pos.length; p++) if (rim[p] == 0) for (int i = 0; i < pos[p].length; i += 3) { lx = Math.min(lx, pos[p][i]); hx = Math.max(hx, pos[p][i]); lz = Math.min(lz, pos[p][i + 2]); hz = Math.max(hz, pos[p][i + 2]); }
        // the old paint: four middling colours of what is on the hull
        int[] pick = new int[24000]; int n = 0; long seed = 12345; for (int i = 0; i < pick.length * 40 && n < pick.length; i++) { seed = seed * 6364136223846793005L + 1442695040888963407L; int j = (int) ((seed >>> 33) % (w * h)); if (on[j] > 0 && on[j] < 4 && plain(argb[j])) pick[n++] = argb[j]; }
        if (n < 200) return argb;
        float[] lum = new float[n]; for (int i = 0; i < n; i++) lum[i] = l(pick[i]); java.util.Arrays.sort(lum); float med = lum[n / 2], low = Math.min(34, med * .45f), dark = low * .72f;
        float[][] c = new float[5][]; for (int i = 0; i < 5; i++) { float want = lum[(int) (n * (.12 + .19 * i))]; int b = 0; for (int j = 0; j < n; j++) if (Math.abs(l(pick[j]) - want) < Math.abs(l(pick[b]) - want)) b = j; c[i] = new float[]{r(pick[b]), g(pick[b]), b(pick[b])}; }
        for (int it = 0; it < 7; it++) { float[][] s = new float[5][4]; for (int j = 0; j < n; j++) { if (l(pick[j]) < low) continue; int b = near(c, pick[j]); s[b][0] += r(pick[j]); s[b][1] += g(pick[j]); s[b][2] += b(pick[j]); s[b][3]++; } for (int i = 0; i < 5; i++) if (s[i][3] > 0) for (int d = 0; d < 3; d++) c[i][d] = s[i][d] / s[i][3]; }
        float[] cl = new float[5]; int[] many = new int[5]; for (int i = 0; i < 5; i++) cl[i] = .30f * c[i][0] + .59f * c[i][1] + .11f * c[i][2]; for (int j = 0; j < n; j++) many[near(c, pick[j])]++;
        float top = 0; for (int i = 0; i < 5; i++) if (many[i] > n * .06f) top = Math.max(top, cl[i]);
        float blue = 0; for (int i = 0; i < 5; i++) if (many[i] > n * .06f) blue = Math.max(blue, c[i][2] - c[i][0]);
        float big = Math.max(hx - lx, hz - lz), size = k.size() * Math.max(.35f, Math.min(4.5f, (float) Math.pow(big / 7, .8)));
        int[] out = argb.clone(); float[] mix = new float[3];
        for (int i = 0; i < w * h; i++) {
            if (on[i] == 0) continue; int o = argb[i]; float L = l(o); if (L < dark) continue;
            float keep = 1 - Math.min(1, (L - dark) / Math.max(1, low - dark)); keep = Math.max(keep, Math.min(1, Math.max(0, (L - top * 1.32f) / (top * .25f + 6))));           // deep shadow and rubber; markings brighter than any paint
            int b = near(c, o); float far = Math.abs(r(o) - c[b][0]) + Math.abs(g(o) - c[b][1]) + Math.abs(b(o) - c[b][2]), sat = Math.max(r(o), Math.max(g(o), b(o))) - Math.min(r(o), Math.min(g(o), b(o))), cs = Math.max(c[b][0], Math.max(c[b][1], c[b][2])) - Math.min(c[b][0], Math.min(c[b][1], c[b][2]));
            keep = Math.max(keep, Math.min(1, Math.max(0, (sat - cs * 1.5f - 34) / 26)));                                                                                    // lamps, stars, warning stripes
            keep = Math.max(keep, Math.min(1, Math.max(0, (b(o) - r(o) - blue - 9) / 9)));                                                              // window glass is bluer than the paint
            if (keep >= 1) continue;
            k.at(at[i * 3] / size, at[i * 3 + 1] / size, at[i * 3 + 2] / size, (on[i] & 3) - 1, mix);
            float shade = (float) (Math.pow(L / Math.max(8, cl[b]), .72) * Math.pow(L / Math.max(8, med), .28)); shade = Math.max(.30f, Math.min(1.7f, shade));
            out[i] = o & 0xFF000000 | mixed(r(o), mix[0] * shade, keep) << 16 | mixed(g(o), mix[1] * shade, keep) << 8 | mixed(b(o), mix[2] * shade, keep);
        }
        return out;
    }
    private static int mixed(float old, float now, float keep) { return Math.max(0, Math.min(255, Math.round(now + (old - now) * keep))); }
    private static int r(int c) { return c >> 16 & 255; } private static int g(int c) { return c >> 8 & 255; } private static int b(int c) { return c & 255; }
    private static float l(int c) { return .30f * r(c) + .59f * g(c) + .11f * b(c); }
    /** Not a lamp and not a star: those must not make the choice of the old colours. */
    private static boolean plain(int c) { int hi = Math.max(r(c), Math.max(g(c), b(c))), lo = Math.min(r(c), Math.min(g(c), b(c))); return hi - lo < 95; }
    private static int near(float[][] c, int o) { int b = 0; float bd = 1e9f; for (int i = 0; i < c.length; i++) { float x = r(o) - c[i][0], y = g(o) - c[i][1], z = b(o) - c[i][2], d = x * x + y * y + z * z; if (d < bd) { bd = d; b = i; } } return b; }

    /** Where every texel of a triangle lies, half a texel more all round so that no seam stays unpainted. */
    private static void tri(float[] p, float[] t, int o, int a, int b, int c, int w, int h, float[] at, byte[] on, float rim) {
        a += o; b += o; c += o; float ax = t[a * 2] * w, ay = t[a * 2 + 1] * h, bx = t[b * 2] * w, by = t[b * 2 + 1] * h, cx = t[c * 2] * w, cy = t[c * 2 + 1] * h, d = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax); if (Math.abs(d) < 1e-5f) return;
        int x0 = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)) - 1)), x1 = Math.min(w - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx)) + 1)), y0 = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy)) - 1)), y1 = Math.min(h - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy)) + 1));
        float[] e1 = {p[b * 3] - p[a * 3], p[b * 3 + 1] - p[a * 3 + 1], p[b * 3 + 2] - p[a * 3 + 2]}, e2 = {p[c * 3] - p[a * 3], p[c * 3 + 1] - p[a * 3 + 1], p[c * 3 + 2] - p[a * 3 + 2]};
        float nx = Math.abs(e1[1] * e2[2] - e1[2] * e2[1]), ny = Math.abs(e1[2] * e2[0] - e1[0] * e2[2]), nz = Math.abs(e1[0] * e2[1] - e1[1] * e2[0]); byte way = (byte) (ny > nx * 1.05f && ny > nz ? 2 : nx >= nz ? 1 : 3);
        float ex = 1.1f * (Math.abs(by - cy) + Math.abs(bx - cx)) / Math.abs(d), ey = 1.1f * (Math.abs(cy - ay) + Math.abs(cx - ax)) / Math.abs(d), ez = 1.1f * (Math.abs(ay - by) + Math.abs(ax - bx)) / Math.abs(d);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            float X = x + .5f, Y = y + .5f, u = ((bx - X) * (cy - Y) - (by - Y) * (cx - X)) / d, v = ((cx - X) * (ay - Y) - (cy - Y) * (ax - X)) / d, s = 1 - u - v; boolean in = u >= 0 && v >= 0 && s >= 0; int i = y * w + x;
            if (rim < 0) { if (rim == -2 ? u >= -ex * .7f && v >= -ey * .7f && s >= -ez * .7f : in && on[i] > 4) on[i] = 0; continue; }                                 // the seam of something painted must not run over the tracks and glass beside it
            if (!in && (on[i] > 0 || u < -ex || v < -ey || s < -ez)) continue;
            if (rim > 0) { float Y1 = u * p[a * 3 + 1] + v * p[b * 3 + 1] + s * p[c * 3 + 1], Z1 = u * p[a * 3 + 2] + v * p[b * 3 + 2] + s * p[c * 3 + 2]; if (Y1 * Y1 + Z1 * Z1 > rim * rim) continue; }
            on[i] = in ? way : (byte) (way + 4); for (int e = 0; e < 3; e++) at[i * 3 + e] = u * p[a * 3 + e] + v * p[b * 3 + e] + s * p[c * 3 + e];
        }
    }
    /** A little picture of a camouflage for the menu: a side view, some three patches wide. */
    public static int[] swatch(String camo, int w, int h) { Camo k = Camo.of(camo); int[] o = new int[w * h]; if (k == null) return o; float[] m = new float[3]; for (int i = 0; i < w * h; i++) { k.at(1.3f, (h - 1 - i / w) * 3.1f / w, (i % w) * 3.1f / w + 4, 0, m); o[i] = 0xFF000000 | Math.round(m[0]) << 16 | Math.round(m[1]) << 8 | Math.round(m[2]); } return o; }
    private Paint() { }
}
