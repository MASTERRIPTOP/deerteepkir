package com.monolith.f35b.test;

import com.monolith.f35b.physics.V3;

import static com.monolith.f35b.test.FeastSet.h;
import static com.monolith.f35b.test.FeastSet.noise;

/** Where the film of the Monolith is shot: a plain of dust with hills all round it, a black stone as high as a tower in the middle of a round water, and roads that are laid out as its sign. Told block by block. */
public final class MonoSet {
    private MonoSet() { }
    /** The ground one stands on at the foot of the stone; x to the east, z to the south. */
    public static final V3 C = new V3(400000, -60, 0);
    /** The stone: how high, how wide at its foot and at its head, how much lower its head is on the western side; the water round it; the paved place; how far the corners of the sign lie from the middle; where the land ends. */
    public static final double HIGH = 82, FOOT = 11.49, HEAD = 8.0, CUT = 15, WATER = 35, PAVED = 60, SIGN = 172, END = 330;
    /** Half the width of a road, of the bridges over the water. */
    public static final double ROAD = 9.5, BRIDGE = 3.5;
    /** The sign of the house seen from above, its point to the north: the six corners, and the letter in it. */
    public static final double[][] RING = new double[6][2];
    static { for (int i = 0; i < 6; i++) { double a = Math.PI / 3 * i - Math.PI / 2; RING[i][0] = Math.cos(a) * SIGN; RING[i][1] = Math.sin(a) * SIGN; } }
    public static final double[][] LETTER = {{-66, 72}, {-66, -72}, {0, 40}, {66, -72}, {66, 72}};

    /** How far a place lies from a stroke between two points. */
    public static double off(double x, double z, double[] a, double[] b) { double dx = b[0] - a[0], dz = b[1] - a[1], t = Math.max(0, Math.min(1, ((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz))); return Math.hypot(x - a[0] - dx * t, z - a[1] - dz * t); }
    /** And how far from the whole sign. */
    public static double sign(double x, double z) { double d = 1e9; for (int i = 0; i < 6; i++) d = Math.min(d, off(x, z, RING[i], RING[(i + 1) % 6])); for (int i = 0; i < 4; i++) d = Math.min(d, off(x, z, LETTER[i], LETTER[i + 1])); return d; }
    /** Half the width of the stone so high up. */
    public static double half(double y) { return FOOT + (HEAD - FOOT) * y / HIGH; }
    /** How high it is there. */
    public static double head(double x) { return HIGH - CUT * Math.max(0, Math.min(1, (HEAD - x) / (2 * HEAD))); }
    /** The land: even as far as the sign reaches, hills behind it. */
    public static double land(double x, double z) { double r = Math.hypot(x, z), d = r - 214; if (d <= 0) return 0; double t = Math.min(1, d / 105), n = .30 + .85 * noise(x + 1000, z, 46, 3) + .25 * noise(x, z + 500, 17, 5); return t * t * (3 - 2 * t) * 46 * n; }

    public static void plain(FeastSet.Pen p) {
        int X = (int) C.x, G = -61, E = (int) END;
        for (int x = -E; x <= E; x++) for (int z = -E; z <= E; z++) {
            double r = Math.hypot(x + .5, z + .5); if (r > END) continue;
            int t = G + (int) Math.round(land(x, z)); for (int y = Math.max(G, t - 3); y < t; y++) p.set(X + x, y, z, "packed_mud");
            double n = noise(x, z, 9, 1) * .55 + noise(x, z, 3.5, 2) * .25 + h(x, z, 4) * .2, a = noise(x, z, 34, 7), s = r < 205 ? sign(x + .5, z + .5) : 99;
            if (r < WATER) continue;                                                              // the water and what stands in it come after
            String b = n > .70 ? "coarse_dirt" : n > .56 ? a > .5 ? "packed_mud" : "coarse_dirt" : n > .40 ? a > .55 ? "dirt_path" : "packed_mud" : n > .26 ? "gravel" : a > .6 ? "dead_brain_coral_block" : "tuff";
            if (r < PAVED) { double e = Math.abs(hex(x + .5, z + .5) % 9 - 4.5); b = r > PAVED - 1.4 ? "polished_blackstone" : e < .5 ? "gray_concrete" : n > .74 ? "cracked_deepslate_tiles" : n > .34 ? "deepslate_tiles" : "polished_deepslate"; }
            if (r >= PAVED && s < ROAD) b = s > ROAD - 1 ? "polished_blackstone" : n > .78 ? "cracked_deepslate_bricks" : n > .30 ? "gray_concrete" : n > .2 ? "gray_concrete_powder" : "cobbled_deepslate";
            p.set(X + x, t, z, b);
            if (r > PAVED && s > ROAD + 1 && !bare(x, z)) { double q = h(x, z, 11); if (q > .986 && n > .4) p.set(X + x, t + 1, z, "dead_bush");               // dry grass shines white under the low sun
                else if (q < .0016 && r > 186 && r < 300) rock(p, X + x, t, z, 1 + (int) (h(x, z, 12) * 2.4)); }
        }
        water(p); stone(p); masts(p);
    }
    /** Nothing grows before the eye where it stands low. */
    private static final int[][] BARE = {{60, 111, 15}, {-54, 126, 24}, {64, 90, 15}, {-64, 91, 16}, {20, 84, 15}, {-33, 97, 12}};
    private static boolean bare(double x, double z) { for (int[] q : BARE) if (Math.hypot(x - q[0], z - q[1]) < q[2]) return true; return false; }
    /** Rings of six sides about the middle. */
    private static double hex(double x, double z) { double a = Math.abs(x), b = Math.abs(x * .5 + z * .8660254), c = Math.abs(x * .5 - z * .8660254); return Math.max(a, Math.max(b, c)); }
    private static void rock(FeastSet.Pen p, int x, int y, int z, int w) { for (int i = -w; i <= w; i++) for (int j = -w; j <= w; j++) for (int k = 0; k <= w; k++) if (i * i + j * j + k * k * 1.4 <= w * w + .4 + h(x + i, z + j, k)) p.set(x + i, y + k, z + j, h(x + i, z + j, k + 20) > .4 ? "deepslate" : "tuff"); }
    /** Six ways lead over the water. */
    public static boolean bridge(double x, double z) { for (int i = 0; i < 3; i++) { double a = Math.PI / 3 * i + Math.PI / 6; if (Math.abs(x * Math.sin(a) - z * Math.cos(a)) < BRIDGE) return true; } return false; }
    private static void water(FeastSet.Pen p) {
        int X = (int) C.x, G = -61, W = (int) WATER + 1;
        for (int x = -W; x <= W; x++) for (int z = -W; z <= W; z++) {
            double r = Math.hypot(x + .5, z + .5), q = hex(x + .5, z + .5); if (r >= WATER) continue; boolean way = bridge(x + .5, z + .5);
            if (q < 20) { int s = q < 16 ? 3 : q < 18 ? 2 : 1; for (int k = 0; k < s; k++) p.set(X + x, G + k, z, k == s - 1 ? h(x, z, 8) > .86 ? "gilded_blackstone" : "polished_blackstone_bricks" : "blackstone"); continue; }
            if (way) { p.set(X + x, G, z, h(x, z, 9) > .8 ? "cracked_polished_blackstone_bricks" : "polished_blackstone_bricks"); continue; }
            if (r > WATER - 1.3) { p.set(X + x, G, z, "polished_deepslate"); continue; }
            p.set(X + x, G - 2, z, "black_concrete"); p.set(X + x, G - 1, z, "water"); p.set(X + x, G, z, "air");
        }
    }
    /** The stone itself: glass of a volcano with veins in it. */
    private static void stone(FeastSet.Pen p) {
        int X = (int) C.x, G = -58;
        for (int y = 0; y < HIGH; y++) { double w = half(y); int n = (int) Math.ceil(w); for (int x = -n; x < n; x++) for (int z = -n; z < n; z++) {
            double a = Math.abs(x + .5), b = Math.abs(z + .5); if (a > w || b > w || a + b > w * 1.62 || y > head(x + .5)) continue; if (a < w - 2.2 && b < w - 2.2 && a + b < w * 1.62 - 2.6 && y < head(x + .5) - 2.5) { p.set(X + x, G + y, z, "obsidian"); continue; }
            double v = noise(x + z * 2.0, y * .7, 6, 31), q = h(x * 3 + z, y, 33); p.set(X + x, G + y, z, v > .70 ? "blackstone" : v < .26 ? "polished_blackstone" : q > .985 ? "crying_obsidian" : "obsidian");
        } }
    }
    /** Masts with lamps where the strokes of the sign meet. */
    private static void masts(FeastSet.Pen p) {
        int X = (int) C.x, G = -61;
        for (double[] c : RING) mast(p, X + (int) Math.round(c[0] * 1.10), G, (int) Math.round(c[1] * 1.10), 26);
        for (int i = 0; i < 6; i++) { double a = Math.PI / 3 * i + .19; mast(p, X + (int) Math.round(Math.cos(a) * 57), G, (int) Math.round(Math.sin(a) * 57), 15); }
    }
    private static void mast(FeastSet.Pen p, int x, int y, int z, int tall) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) p.set(x + i, y + 1, z + j, "polished_deepslate"); for (int k = 2; k < tall; k++) p.set(x, y + k, z, k % 6 == 0 ? "chiseled_deepslate" : "deepslate_tile_wall");
        for (int i = -2; i <= 2; i++) { p.set(x + i, y + tall, z, "iron_bars"); p.set(x, y + tall, z + i, "iron_bars"); } p.set(x, y + tall, z, "polished_deepslate"); p.set(x, y + tall + 1, z, "redstone_lamp[lit=true]");
    }
}
