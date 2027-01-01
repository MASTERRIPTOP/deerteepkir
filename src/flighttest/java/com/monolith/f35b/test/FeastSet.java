package com.monolith.f35b.test;

import com.monolith.f35b.physics.V3;

import java.util.Random;

/** Where the New Year's film is shot: a yard in the snow with the tree, the tower with its clock and the houses round it; a hill for sledging. Told block by block, to whoever lays them. */
public final class FeastSet {
    private FeastSet() { }
    public interface Pen { void set(int x, int y, int z, String block); }
    /** The middle of the yard: the ground one stands on. The table stands along x in it, the tree north of it. */
    public static final V3 YARD = new V3(300000, -60, 0), TREE = new V3(300000, -60, -27), CLOCK = new V3(300023, -60, -58), HILL = new V3(304000, 0, 0);
    public static final int TALL = 34, FACE = 31;
    /** The hill falls one block in three, eastwards. */
    public static double slope(double x) { return 96 - (x - HILL.x) / 3.0; }
    public static final double STEEP = Math.toDegrees(Math.atan(1 / 3.0));

    static double h(int i, int j, int seed) { long n = i * 374761393L + j * 668265263L + seed * 1442695040888963407L; n = (n ^ n >>> 13) * 1274126177L; n ^= n >>> 16; return (n & 0xFFFFFF) / (double) 0xFFFFFF; }
    static double noise(double x, double z, double scale, int seed) {
        double u = x / scale, w = z / scale; int i = (int) Math.floor(u), j = (int) Math.floor(w); double a = u - i, b = w - j; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b);
        return (h(i, j, seed) * (1 - a) + h(i + 1, j, seed) * a) * (1 - b) + (h(i, j + 1, seed) * (1 - a) + h(i + 1, j + 1, seed) * a) * b;
    }
    private static void box(Pen p, int x0, int y0, int z0, int x1, int y1, int z1, String b) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) p.set(x, y, z, b); }
    private static final String LEAF = "spruce_leaves[persistent=true]", LOG = "spruce_log", SNOW = "snow_block", AIR = "air", WARM = "ochre_froglight", LAMP = "lantern[hanging=true]";

    /** A spruce with snow on its shoulders. */
    private static void spruce(Pen p, int x, int y, int z, int tall, Random r) {
        for (int k = 0; k <= tall; k++) { int w = k == tall ? 0 : Math.max(1, (int) ((tall - k) * .27 + (k % 2 == 0 ? 1.1 : .2))); for (int i = -w; i <= w; i++) for (int j = -w; j <= w; j++) if (i * i + j * j <= w * w + 1) { p.set(x + i, y + k, z + j, LEAF); if (k % 2 == 0 && i * i + j * j > (w - 1.2) * (w - 1.2)) p.set(x + i, y + k + 1, z + j, "snow[layers=" + (1 + r.nextInt(2)) + "]"); } }
        p.set(x, y + tall + 1, z, "snow[layers=2]"); for (int k = 0; k < tall - 1; k++) p.set(x, y + k, z, LOG);
    }
    static int hill(double x, double z) { double d = Math.hypot((x - YARD.x) / 1.15, z - YARD.z + 18) - 66; if (d <= 0) return -61; double r = Math.min(1, d / 80); return -61 + (int) (r * r * (3 - 2 * r) * 34 * (.3 + .9 * noise(x, z, 40, 3))); }

    public static void yard(Pen p) {
        int X = (int) YARD.x, Z = 0, G = -61; Random r = new Random(7);
        for (int x = X - 150; x <= X + 150; x++) for (int z = -170; z <= 120; z++) {
            int t = hill(x, z); for (int y = G - 1; y < t; y++) p.set(x, y, z, "stone"); double d = Math.hypot(x - TREE.x, z - TREE.z), n = noise(x, z, 7, 1) * .6 + noise(x, z, 3, 2) * .25 + h(x, z, 4) * .2; boolean road = t == G && (Math.abs(d - 17.5) < 4.4 + n || Math.abs(x - X + 30) < 3 + n && z > -10 || Math.abs(z + 27) < 3 + n && x > X + 17);
            p.set(x, t, z, road ? n > .62 ? "packed_ice" : n > .42 ? "light_gray_concrete_powder" : "snow_block" : SNOW); if (t == G && !road && n > .58 && Math.abs(z) > 6 && d > 13) p.set(x, t + 1, z, "snow[layers=" + (1 + (int) ((n - .58) * 9)) + "]");
        }
        for (int x = X - 146; x < X + 146; x += 6) for (int z = -166; z < 116; z += 6) { int a = x + r.nextInt(5), b = z + r.nextInt(5); double d = Math.hypot((a - X) / 1.15, b + 18) - 62; if (d < 0 || r.nextDouble() > Math.min(.8, (d + 8) / 40)) continue; spruce(p, a, hill(a, b) + 1, b, 9 + r.nextInt(9), r); }
        tree(p); tower(p); cabin(p, X - 48, -34, 1); cabin(p, X - 50, -8, 1); cabin(p, X + 36, -12, -1); cabin(p, X + 38, 10, -1);
        // the poles the lights hang from, and lanterns on them
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) { int a = X + i * 12, b = j < 0 ? -4 : 9; box(p, a, G + 1, b, a, G + 7, b, LOG); p.set(a, G + 8, b, "snow[layers=2]"); p.set(a - i, G + 6, b, "spruce_fence"); p.set(a - i, G + 5, b, LAMP); }
        // what the garlands and the windows would give: light without a lamp, over the table, about the tree and along the way round it
        for (int i = -9; i <= 9; i += 3) { p.set(X + i, G + 4, 0, "light[level=15]"); p.set(X + i, G + 3, 4, "light[level=15]"); p.set(X + i, G + 4, -4, "light[level=14]"); } for (int i = -9; i <= 9; i += 6) { p.set(X + i, G + 4, 9, "light[level=14]"); p.set(X + i, G + 4, 15, "light[level=14]"); } p.set(X + 2, G + 4, 19, "light[level=13]");
        for (int i = 0; i < 28; i++) { double t = i * Math.PI / 14; for (int k = 0; k < 3; k++) { double w = k == 0 ? 14 : k == 1 ? 21.5 : 31; int a = (int) Math.round(TREE.x + Math.cos(t) * w), b = (int) Math.round(TREE.z + Math.sin(t) * w); if (Math.max(Math.abs(a - CLOCK.x), Math.abs(b - CLOCK.z)) > 8 && Math.abs(a - X) < 34) p.set(a, G + 4 + k, b, "light[level=" + (k == 2 ? 13 : 15) + "]"); } }
        // where the fighter hangs and where the bus flies by: a machine is as light as the place its middle is at
        for (int i = 0; i < 4; i++) p.set(X + 20 - 4 * i, G + 4 + i, 1, "light[level=15]"); for (int k = 0; k < 5; k++) p.set(X + 9, G + 8 + 5 * k, 1, "light[level=" + (15 - k) + "]");
        for (int i = 0; i < 18; i++) { int a = X - 32 + i * 3; double t = (a - X + 30) / 15.0; int b = (int) Math.round(14 - 1.5 * t); p.set(a, -35, b, "light[level=15]"); p.set(a, -24, b, "light[level=13]"); }
        for (int i = -4; i <= 4; i += 4) for (int k = -3; k <= 3; k += 3) p.set((int) CLOCK.x + i, FACE - 60 + k, (int) CLOCK.z + 10, "light[level=15]");
        // a fence to the south, a snowman on either side of the gate, a pile of wood
        for (int a = X - 34; a <= X + 34; a++) if (Math.abs(a - X) > 5) { p.set(a, G + 1, 22, "spruce_fence"); if (a % 6 == 0) { box(p, a, G + 1, 22, a, G + 2, 22, LOG); p.set(a, G + 3, 22, a % 12 == 0 ? "lantern" : "snow[layers=2]"); } }
        for (int s = -1; s <= 1; s += 2) { int a = X + s * 9, b = s < 0 ? -6 : 7; p.set(a, G + 1, b, SNOW); p.set(a, G + 2, b, SNOW); p.set(a, G + 3, b, "carved_pumpkin[facing=" + (s < 0 ? "south" : "west") + "]"); }
        for (int k = 0; k < 3; k++) box(p, X - 15, G + 1 + k, 12 + k / 2, X - 11, G + 1 + k, 14 - k / 2, "spruce_log[axis=x]");
    }
    /** How wide the tree is at a height, without its branches. */
    public static double wide(double y) { double k = 1 - y / TALL; return .6 + 10.6 * k + 1.5 * k * (1 - (y % 4) / 4) - .4; }
    private static void tree(Pen p) {
        int X = (int) TREE.x, Z = (int) TREE.z, G = -61; Random r = new Random(3);
        for (int y = 2; y <= TALL; y++) { double w = wide(y); int n = (int) Math.ceil(w) + 1; for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) { double d = Math.hypot(i, j), e = w - .55 * h(X + i, Z + j, y); if (d > e) continue; p.set(X + i, G + y, Z + j, LEAF); if (d > e - 1.1 && y % 4 == 3 && h(i, j, y + 9) > .35) p.set(X + i, G + y + 1, Z + j, "snow[layers=" + (1 + r.nextInt(3)) + "]"); } }
        box(p, X - 1, G + 1, Z - 1, X + 1, G + 3, Z + 1, "spruce_wood"); box(p, X, G + 4, Z, X, G + TALL - 2, Z, LOG);
        // lamps in a thread that winds up round it
        String[] c = {"ochre_froglight", "redstone_lamp[lit=true]", "verdant_froglight", "pearlescent_froglight", "sea_lantern"}; int n = 0;
        for (double a = 0, y = 3; y < TALL - 1; ) { double w = wide(y) - .35; int x = (int) Math.round(X + Math.cos(a) * w), z = (int) Math.round(Z + Math.sin(a) * w); p.set(x, G + (int) y, z, c[n++ % c.length]); double da = 2.6 / Math.max(1, w); a += da; y += da / (2 * Math.PI) * 3.2; }
    }
    private static void tower(Pen p) {
        int X = (int) CLOCK.x, Z = (int) CLOCK.z, G = -61; String brick = "red_terracotta", band = "white_terracotta", dark = "deepslate_tiles";
        for (int y = 1; y <= 40; y++) for (int i = -6; i <= 6; i++) for (int j = -6; j <= 6; j++) { if (Math.abs(i) < 6 && Math.abs(j) < 6) continue; boolean edge = Math.abs(i) >= 5 && Math.abs(j) >= 5; p.set(X + i, G + y, Z + j, edge || y % 12 == 0 || y == 23 || y == 40 ? band : h(i * 3 + y, j, 5) > .8 ? "bricks" : brick); }
        for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) { double d = Math.hypot(i, j); if (d <= 5.6) p.set(X + i, FACE - 60 + j, Z + 7, d > 4.7 ? "gold_block" : "white_concrete"); }
        for (int k = 0; k <= 9; k++) { int w = 7 - (int) (k * .72); box(p, X - w, G + 41 + k, Z - w, X + w, G + 41 + k, Z + w, k == 0 ? band : k % 3 == 2 ? SNOW : "dark_prismarine"); } box(p, X, G + 51, Z, X, G + 56, Z, "gold_block"); p.set(X, G + 57, Z, "redstone_lamp[lit=true]");
        for (int y = 5; y < 20; y += 6) for (int i = -2; i <= 2; i += 2) box(p, X + i, G + y, Z + 6, X + i, G + y + 2, Z + 6, WARM); for (int i = -6; i <= 6; i += 12) p.set(X + i, G + 41, Z + 8, "lantern"); box(p, X - 1, G + 1, Z + 6, X + 1, G + 3, Z + 6, "dark_oak_planks");
    }
    /** A house of logs, its windows towards the yard. */
    private static void cabin(Pen p, int x, int z, int face) {
        int G = -61, w = 12, d = 18, e = face > 0 ? x + w : x; for (int y = 1; y <= 6; y++) for (int i = 0; i <= w; i++) for (int j = 0; j <= d; j++) if (i == 0 || j == 0 || i == w || j == d) p.set(x + i, G + y, z + j, (i == 0 || i == w) && (j == 0 || j == d) ? "stripped_dark_oak_log" : y % 2 == 0 ? "spruce_log[axis=z]" : "spruce_planks");
        for (int j = 3; j < d - 2; j += 4) { box(p, e, G + 3, z + j, e, G + 4, z + j + 1, WARM); p.set(e + face, G + 2, z + j, "spruce_trapdoor[half=top,facing=" + (face > 0 ? "east" : "west") + ",open=false]"); p.set(e + face, G + 2, z + j + 1, "spruce_trapdoor[half=top,facing=" + (face > 0 ? "east" : "west") + ",open=false]"); }
        for (int k = 0; k <= 8; k++) for (int j = -1; j <= d + 1; j++) { p.set(x - 1 + k, G + 6 + k, z + j, "dark_oak_planks"); p.set(x + w + 1 - k, G + 6 + k, z + j, "dark_oak_planks"); p.set(x - 1 + k, G + 7 + k, z + j, SNOW); p.set(x + w + 1 - k, G + 7 + k, z + j, SNOW); } for (int k = 0; k < 7; k++) for (int j = 0; j <= d; j += d) box(p, x + k, G + 7 + k, z + j, x + w - k, G + 7 + k, z + j, "spruce_planks");
        box(p, x + w / 2 - 3, G + 9, z + 4, x + w / 2 - 2, G + 17, z + 5, "bricks"); for (int j = 0; j <= d; j += 3) p.set(e + face * 2, G + 5, z + j, LAMP); for (int j = 0; j <= d; j += 3) p.set(e + face * 2, G + 6, z + j, "dark_oak_planks");
    }

    /** A long white slope with a wood on either side. */
    public static void hill(Pen p) {
        int X = (int) HILL.x; Random r = new Random(11);
        for (int x = X - 60; x <= X + 470; x++) for (int z = -120; z <= 120; z++) { int t = (int) Math.floor(slope(x) + Math.max(0, Math.abs(z) - 52) * .16 + 2.2 * noise(x, z, 30, 2) * Math.min(1, Math.max(0, Math.abs(z) - 44) / 20.0)); for (int k = 0; k < 4; k++) p.set(x, t - k, z, k == 0 ? noise(x, z, 9, 6) > .8 ? "powder_snow" : SNOW : "stone"); double f = slope(x) - Math.floor(slope(x)); if (Math.abs(z) < 50) p.set(x, t + 1, z, "snow[layers=" + Math.max(1, Math.min(8, (int) Math.round(f * 8))) + "]"); }
        for (int x = X - 56; x < X + 466; x += 6) for (int z = -116; z < 116; z += 6) { int a = x + r.nextInt(5), b = z + r.nextInt(5); double d = Math.abs(b) - 54; if (d < 0 || r.nextDouble() > Math.min(.85, .25 + d / 30)) continue; spruce(p, a, (int) Math.floor(slope(a) + (Math.abs(b) - 52) * .16) + 1, b, 9 + r.nextInt(10), r); }
    }
}
