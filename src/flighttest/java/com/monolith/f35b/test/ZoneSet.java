package com.monolith.f35b.test;

import com.monolith.f35b.physics.V3;

import static com.monolith.f35b.test.FeastSet.h;
import static com.monolith.f35b.test.FeastSet.noise;

/** The Zone: a dead power station under its sarcophagus, the road that leads to it, a machine on a plinth by the wayside, a town nobody lives in, a wood; and the hall of the reactor with the stone in it. Told block by block. */
public final class ZoneSet {
    private ZoneSet() { }
    /** The road before the station: x to the east, z to the south, the station in the north. The hall lies by itself far off, its door in the south. */
    public static final V3 C = new V3(430000, -60, 0), HALL = new V3(434000, -60, 0);
    private static final int X = (int) C.x, G = -61; public static final int END = 300;
    /** The plinth by the road, the mouth of the stack, the hole in the roof of the block, the stone in the hall: how high it is and how wide. */
    public static final V3 PLINTH = C.add(new V3(46, 2, 92)), STACK = C.add(new V3(46, 112, -128)), HOLE = C.add(new V3(6, 44, -124));
    public static final double STONE = 27, FOOT = 3.9, HEAD = 2.7;

    private static void box(FeastSet.Pen p, int x0, int y0, int z0, int x1, int y1, int z1, String b) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) p.set(X + x, G + y, z, b); }
    private interface Skin { String at(int x, int y, int z); }
    private static void wall(FeastSet.Pen p, int x0, int y0, int z0, int x1, int y1, int z1, Skin s) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) { String b = s.at(x, y, z); if (b != null) p.set(X + x, G + y, z, b); } }
    /** Four walls and a lid, nothing within. */
    private static void shell(FeastSet.Pen p, int x0, int z0, int x1, int z1, int y0, int y1, Skin s, Skin lid) { wall(p, x0, y0, z0, x1, y1, z0, s); wall(p, x0, y0, z1, x1, y1, z1, s); wall(p, x0, y0, z0, x0, y1, z1, s); wall(p, x1, y0, z0, x1, y1, z1, s); if (lid != null) wall(p, x0, y1, z0, x1, y1, z1, lid); }

    /** Old concrete: water has run down it for forty years. */
    private static String con(int x, int y, int z) {
        double n = noise(x + z * 1.3, y * 1.6, 8, 41) * .62 + h(x * 31 + z * 7, y, 42) * .38, st = h(x * 7 + z * 13, 1, 43);
        if (y < 3 && h(x + z * 5, y, 44) > .45 + .16 * y) return h(x, y * 3 + z, 45) > .5 ? "mossy_cobblestone" : "mossy_stone_bricks";
        if (st > .80 && noise(x * 2 + z * 3, y, 11, 46) > .40) return h(x + y, z, 47) > .42 ? "light_gray_terracotta" : "brown_terracotta";
        if (st < .12 && n > .4) return "gray_concrete"; return n > .70 ? "andesite" : n > .58 ? "stone" : n < .24 ? "smooth_stone" : "light_gray_concrete";
    }
    private static String slab(int x, int y, int z) { return (y % 6 == 0 || Math.floorMod(x + z, 6) == 0) && h(x + y * 3, z, 48) > .18 ? "gray_concrete" : con(x, y, z); }
    /** Sheets of iron that have rusted through. */
    private static String rust(int x, int y, int z) { double n = noise(x * 1.2 + y, z * 1.2 + y * .7, 6, 51) * .6 + h(x * 17 + y * 5, z, 52) * .4; return n > .72 ? "exposed_cut_copper" : n > .56 ? "light_gray_terracotta" : n > .36 ? "brown_terracotta" : n > .22 ? "gray_terracotta" : "packed_mud"; }

    // ------------------------------------------------------------------ the land
    private static double out(double x, double z, double x0, double z0, double x1, double z1) { return Math.hypot(Math.max(0, Math.max(x0 - x, x - x1)), Math.max(0, Math.max(z0 - z, z - z1))); }
    /** How high the ground is above that one stands on. */
    public static double land(double x, double z) {
        double d = Math.min(Math.min(out(x, z, -74, -178, 244, 40), out(x, z, -15, -100, 15, END)), Math.min(out(x, z, -252, -56, -98, 156), out(x, z, 28, 70, 70, 118))), k = Math.min(1, d / 30), r = Math.hypot(x, z); k = k * k * (3 - 2 * k);
        double a = k * (4.2 * noise(x, z, 36, 3) + 1.8 * noise(x, z, 12, 4) - 1.6), t = Math.max(0, Math.min(1, (r - 205) / 90)); return a + t * t * (3 - 2 * t) * 17 * (.4 + .9 * noise(x, z, 52, 5));
    }
    private static boolean yard(int x, int z) { return x >= -72 && x <= 242 && z >= -176 && z <= 33; }
    private static boolean town(int x, int z) { return x >= -246 && x <= -102 && z >= -52 && z <= 150; }
    public static void ground(FeastSet.Pen p) {
        for (int x = -END; x <= END; x++) for (int z = -END; z <= END; z++) {
            if (x * x + z * z > END * END) continue; double e = land(x + .5, z + .5); int t = G + (int) Math.round(e); for (int y = Math.max(G, t - 3); y < t; y++) p.set(X + x, y, z, "dirt"); for (int y = t; y < G; y++) p.set(X + x, y + 1, z, "air");
            double n = noise(x, z, 9, 1) * .55 + noise(x, z, 3.5, 2) * .25 + h(x, z, 6) * .2, a = noise(x, z, 30, 7), q = h(x, z, 8); boolean road = Math.abs(x) <= 5 && z > -92, side = !road && Math.abs(x) <= 7 && z > -92; String b; boolean green = false;
            if (road) b = n > .735 && Math.abs(z - 58) > 5 ? "water" : n > .66 ? "gravel" : n < .22 ? "coarse_dirt" : Math.abs(x) <= 0 && Math.floorMod(z, 9) < 4 && n > .34 ? "light_gray_concrete" : n > .44 ? "gray_concrete" : n > .34 ? "gray_concrete_powder" : "cyan_terracotta";
            else if (side) b = Math.abs(x) == 6 ? n > .3 ? "smooth_stone" : "gravel" : n > .5 ? "coarse_dirt" : "gravel";
            else if (yard(x, z)) { boolean seam = Math.floorMod(x, 7) == 0 || Math.floorMod(z, 7) == 0; green = n > .60 || seam && q > .55; b = n > .80 ? "water" : green ? q > .5 ? "moss_block" : "coarse_dirt" : n > .46 ? "gravel" : n > .36 ? "stone" : n > .25 ? "light_gray_concrete_powder" : "andesite"; }
            else if (town(x, z)) { boolean way = Math.abs(z - 40) < 6 || Math.abs(x + 176) < 6; green = !way && n > .34; b = way ? n > .74 ? "water" : n > .6 ? "gravel" : n < .26 ? "coarse_dirt" : "gray_concrete" : green ? q > .45 ? "grass_block" : "podzol" : n > .24 ? "gravel" : "stone"; }
            else { green = true; b = n > .72 ? "moss_block" : n > .58 ? "podzol" : n < .24 ? "mud" : n < .34 || a > .74 ? "coarse_dirt" : "grass_block"; }
            p.set(X + x, t, z, b); if (b.equals("water")) p.set(X + x, t - 1, z, "mud");
            if (green && !bare(x, z)) { double w = h(x, z, 9); if (w > .90) p.set(X + x, t + 1, z, "tall_dry_grass"); else if (w > .70) p.set(X + x, t + 1, z, "short_dry_grass"); else if (w < .035) p.set(X + x, t + 1, z, "dead_bush"); else if (w < .12) p.set(X + x, t + 1, z, "leaf_litter[segment_amount=" + (2 + (int) (q * 3)) + "]"); }
            else if (!road && !b.equals("water") && q > .988 && !(town(x, z) && (Math.abs(z - 40) < 9 || Math.abs(x + 176) < 7)) && !(Math.abs(x) < 13 && z > -84)) p.set(X + x, t + 1, z, q > .994 ? "cobblestone" : "andesite");
        }
    }
    /** Nothing grows before the eye where it stands low: where, how wide. */
    private static final int[][] BARE = {{3, 118, 9}, {-3, 86, 8}, {30, 116, 9}, {40, 112, 8}, {-6, 30, 7}, {0, -36, 9}, {-20, -56, 8}, {18, -40, 8}};
    private static boolean bare(double x, double z) { for (int[] q : BARE) if (Math.hypot(x - q[0], z - q[1]) < q[2]) return true; return false; }
    private static int up(int x, int z) { return G + (int) Math.round(land(x + .5, z + .5)); }

    // ------------------------------------------------------------------ the wood
    private static void trees(FeastSet.Pen p) {
        for (int x = -END + 4; x < END - 4; x += 6) for (int z = -END + 4; z < END - 4; z += 6) {
            int a = x + (int) (h(x, z, 61) * 5), b = z + (int) (h(x, z, 62) * 5); double r = Math.hypot(a, b), d = Math.min(out(a, b, -76, -180, 246, 44), out(a, b, -20, -100, 20, END)), q = h(x, z, 63), thick = noise(a, b, 44, 64); if (r > END - 8 || out(a, b, 26, 84, 68, 118) < 3 || Math.hypot(a - 27, b - 62) < 15) continue; boolean in = town(a, b);
            if (in) { if (q > .16 || Math.abs(b - 40) < 10 || Math.abs(a + 176) < 10 || house(a, b)) continue; } else if (d < 4 || q > Math.min(.86, .14 + d / 60 + (thick - .5) * .6)) continue;
            tree(p, a, up(a, b), b, h(x, z, 65), 9 + (int) (h(x, z, 66) * 8), in);
        }
        int[][] by = {{34, 84, 15}, {39, 79, 12}, {56, 80, 17}, {62, 86, 13}, {66, 98, 14}, {28, 78, 11}, {51, 74, 14}, {-19, 112, 12}, {-22, 74, 14}, {24, 136, 15}, {-25, 48, 11}}; for (int i = 0; i < by.length; i++) tree(p, by[i][0], up(by[i][0], by[i][1]), by[i][1], i % 3 == 0 ? .2 : .9, by[i][2], false);
    }
    private static boolean house(int x, int z) { for (int[] q : HOUSES) if (x > q[0] - 4 && x < q[0] + q[2] + 4 && z > q[1] - 4 && z < q[1] + q[3] + 4) return true; return Math.hypot(x + 122, z - 96) < 20; }
    /** kind: birches first, then pines with what is left on them, then such as died standing. */
    private static void tree(FeastSet.Pen p, int x, int y, int z, double kind, int tall, boolean low) {
        int seed = x * 31 + z * 17; if (kind < .34) {
            for (int k = 1; k <= tall; k++) p.set(X + x, y + k, z, "birch_log"); for (int i = 0; i < 9; i++) { int s = (int) (h(seed, i, 71) * 4), k = 4 + (int) (h(seed, i, 72) * (tall - 4)), l = 1 + (int) (h(seed, i, 73) * 2.6); for (int j = 1; j <= l; j++) p.set(X + x + (s == 0 ? j : s == 1 ? -j : 0), y + k + (j > 1 ? 1 : 0), z + (s == 2 ? j : s == 3 ? -j : 0), j == 1 ? "birch_fence" : "dead_horn_coral_block".equals("") ? "air" : "birch_fence"); }
        } else if (kind < .66 && !low) {
            tall += 5; for (int k = 1; k <= tall; k++) p.set(X + x, y + k, z, "spruce_log"); for (int k = (int) (tall * .55); k <= tall + 1; k++) { int w = k > tall ? 0 : k % 3 == 0 ? 1 : 2 + (tall - k > 5 ? 1 : 0); for (int i = -w; i <= w; i++) for (int j = -w; j <= w; j++) if ((i != 0 || j != 0 || k > tall) && i * i + j * j <= w * w + 1 && h(x * 3 + i + k * 7, z * 5 + j, 74) > .36) p.set(X + x + i, y + k, z + j, "spruce_leaves[persistent=true]"); }
        } else {
            for (int k = 1; k <= tall; k++) p.set(X + x, y + k, z, k > tall - 3 ? "dark_oak_fence" : "stripped_dark_oak_log"); for (int i = 0; i < 8; i++) { int s = (int) (h(seed, i, 75) * 4), k = 3 + (int) (h(seed, i, 76) * (tall - 4)), l = 1 + (int) (h(seed, i, 77) * 3.4); for (int j = 1; j <= l; j++) p.set(X + x + (s == 0 ? j : s == 1 ? -j : 0), y + k, z + (s == 2 ? j : s == 3 ? -j : 0), "dark_oak_fence"); }
        }
    }

    // ------------------------------------------------------------------ the station
    private static void station(FeastSet.Pen p) {
        // the block under its sarcophagus: a tall box, steps of concrete before it, ribs on its western side, a roof of sheets
        shell(p, -32, -150, 32, -104, 1, 40, ZoneSet::slab, null); wall(p, -32, 41, -150, 32, 46, -104, (x, y, z) -> Math.abs(x) < 32 && z > -150 && z < -104 ? null : rust(x, y, z));
        int[][] step = {{1, 8, -84}, {9, 17, -89}, {18, 26, -94}, {27, 34, -99}}; for (int[] s : step) { wall(p, -32, s[0], -103, 30 - (s[0] > 18 ? 8 : 0), s[1], s[2], (x, y, z) -> z < s[2] && y < s[1] && x > -32 && x < 29 ? null : y == s[1] ? h(x, z, 81) > .3 ? "smooth_stone" : "gravel" : Math.floorMod(x, 6) == 0 ? "gray_concrete" : con(x, y, z)); wall(p, -32, s[1] + 1, s[2], 30 - (s[0] > 18 ? 8 : 0), s[1] + 1, s[2], (x, y, z) -> Math.floorMod(x, 3) == 0 ? "stone_brick_wall" : null); }
        for (int x = -30; x <= 30; x += 6) wall(p, x, 34, -103, x + 1, 46, -102, (a, y, z) -> con(a, y, z)); for (int z = -148; z <= -106; z += 6) { wall(p, -35, 1, z, -33, 30, z + 1, (a, y, b) -> con(a, y, b)); wall(p, -34, 31, z, -33, 43, z + 1, (a, y, b) -> con(a, y, b)); }
        for (int x = -33; x <= 33; x++) for (int z = -151; z <= -103; z++) { double k = z > -122 ? 46 + (-103 - z) * .32 : 52.1 - (-122 - z) * .42; int y = (int) Math.round(k); if (x > 1 && x < 12 && z > -130 && z < -118 || h(x / 3, z / 3, 82) > .965) continue; p.set(X + x, G + y, z, Math.floorMod(x, 5) == 0 ? "gray_terracotta" : rust(x, y, z)); if (Math.floorMod(x, 5) == 0) p.set(X + x, G + y + 1, z, h(x, z, 83) > .2 ? "gray_terracotta" : "iron_bars"); for (int q = y - 1; q >= (Math.abs(x) >= 32 || z <= -150 || z >= -104 ? 40 : y - 1); q--) p.set(X + x, G + q, z, rust(x, q, z)); }
        for (int i = 0; i < 46; i++) { int x = 1 + (int) (h(i, 1, 84) * 13), z = -131 + (int) (h(i, 2, 84) * 14); p.set(X + x, G + 47 + (int) (h(i, 3, 84) * 3), z, h(i, 4, 84) > .5 ? "iron_bars" : "gray_terracotta"); }          // torn edges about the hole
        // what the stack stands on, and the stack: bands of red and white that have faded, a cage of iron about it, lamps for those who fly
        shell(p, 33, -148, 60, -107, 1, 36, ZoneSet::slab, (x, y, z) -> h(x, z, 85) > .2 ? "gray_concrete" : "gravel"); int sx = 46, sz = -128;
        for (int y = 36; y <= 112; y++) for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) { double d = Math.hypot(i, j); if (d > 4.45 || d < 3.3) continue; boolean red = (y - 36) / 11 % 2 == 0; double w = h(i * 7 + j, y, 86), f = noise(i * 5 + j * 3, y, 9, 87); p.set(X + sx + i, G + y, sz + j, y > 110 ? "black_concrete" : red ? f > .66 ? "brown_terracotta" : w > .24 ? "red_terracotta" : "red_concrete" : f > .68 ? "light_gray_terracotta" : w > .5 ? "white_terracotta" : w > .2 ? "light_gray_concrete" : "white_concrete"); }
        for (int y = 36; y <= 96; y++) { double w = 10 - (y - 36) * .055; int a = (int) Math.round(w); for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) p.set(X + sx + i * a, G + y, sz + j * a, "gray_concrete");
            if ((y - 36) % 15 == 0) { for (int i = -a; i <= a; i++) { p.set(X + sx + i, G + y, sz - a, "gray_concrete"); p.set(X + sx + i, G + y, sz + a, "gray_concrete"); p.set(X + sx - a, G + y, sz + i, "gray_concrete"); p.set(X + sx + a, G + y, sz + i, "gray_concrete"); p.set(X + sx + i, G + y + 1, sz + a, "iron_bars"); p.set(X + sx - a, G + y + 1, sz + i, "iron_bars"); } for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) p.set(X + sx + i * a, G + y + 1, sz + j * a, "redstone_lamp[lit=true]"); }
            else { int c = (y - 36) % 15; int o = (int) Math.round(-a + 2.0 * a * c / 15); p.set(X + sx + o, G + y, sz + a, "iron_bars"); p.set(X + sx - o, G + y, sz + a, "iron_bars"); p.set(X + sx - a, G + y, sz + o, "iron_bars"); p.set(X + sx - a, G + y, sz - o, "iron_bars"); } }
        // its neighbour that did not burn, and the long house of the turbines
        Skin glass = (x, y, z) -> { int a = Math.floorMod(x + z, 7), f = y % 8; return a > 1 && a < 6 && f > 2 && f < 7 ? h(x + z, y / 2, 88) > .72 ? "black_concrete" : h((x + z) / 7, y / 8, 89) > .5 ? "gray_stained_glass" : "cyan_terracotta" : slab(x, y, z); };
        shell(p, 62, -150, 112, -106, 1, 38, glass, (x, y, z) -> "gray_concrete"); shell(p, 74, -142, 100, -116, 39, 52, ZoneSet::slab, (x, y, z) -> "gray_concrete");
        shell(p, 62, -103, 232, -77, 1, 21, (x, y, z) -> { int a = Math.floorMod(x + z, 8); return a > 1 && y > 5 && y < 17 ? y == 11 || a == 4 ? "gray_concrete" : h(x + z, y, 90) > .80 ? "black_concrete" : "gray_stained_glass" : con(x, y, z); }, (x, y, z) -> h(x, z, 91) > .3 ? "gray_concrete" : "gravel"); for (int x = 66; x < 230; x++) { box(p, x, 22, -93, x, 24, -93, "gray_stained_glass"); box(p, x, 22, -87, x, 24, -87, "gray_stained_glass"); box(p, x, 25, -93, x, 25, -87, x % 8 == 0 ? "gray_concrete" : "brown_terracotta"); }
        // pipes on legs along the road, over it in an arch, and up to the wall
        pipe(p, -15, 132, -90); pipe(p, -18, 132, -90); for (int q = 0; q < 2; q++) { int z = 56 + 3 * q; for (int y = 4; y <= 11; y++) { lag(p, -15 - 0, y, z); lag(p, 15, y, z); } for (int x = -15; x <= 15; x++) lag(p, x, 11, z); lag(p, 15, 4, z); for (int x = 15; x <= 70; x++) { lag(p, x, 4, z); if (x % 9 == 0) box(p, x, 1, z, x, 3, z, "gray_concrete"); } } box(p, -16, 1, 55, -14, 10, 55, "gray_concrete"); box(p, 14, 1, 55, 16, 10, 55, "gray_concrete");
    }
    private static void lag(FeastSet.Pen p, int x, int y, int z) { for (int i = 0; i <= 1; i++) for (int j = 0; j <= 1; j++) { double n = h(x * 3 + i, y * 7 + z * 5 + j, 92); if (G + y + i < up(x, z) + 1) continue; p.set(X + x, G + y + i, z + j, n > .90 ? "brown_terracotta" : n > .8 ? "gray_terracotta" : n > .3 ? "light_gray_concrete" : "white_terracotta"); } }
    private static void pipe(FeastSet.Pen p, int x, int from, int to) { for (int z = to; z <= from; z++) { int g = up(x, z) - G; for (int i = 0; i <= 1; i++) for (int j = 0; j <= 1; j++) { double n = h(z * 3 + i, x + j, 93); p.set(X + x + i, G + g + 3 + j, z, n > .88 || noise(z, x, 8, 94) > .74 ? "brown_terracotta" : n > .35 ? "light_gray_concrete" : "white_terracotta"); } if (Math.floorMod(z, 9) == 0) for (int y = 1; y < 3; y++) { p.set(X + x, G + g + y, z, "gray_concrete"); p.set(X + x + 1, G + g + y, z, "gray_concrete"); } } }

    /** The fence with its gate, lamps along the road, the hut of those who kept watch, lines on iron legs, a wall of aerials far behind it all. */
    private static void wayside(FeastSet.Pen p) {
        for (int x = -74; x <= 244; x++) { if (Math.abs(x) <= 8 || x > 60 && x < 74) continue; int z = 36, g = up(x, z) - G, a = Math.floorMod(x, 6); for (int y = 1; y <= 4; y++) p.set(X + x, G + g + y, z, a == 0 ? "gray_concrete" : (a + y) % 2 == 0 ? "light_gray_concrete" : h(x, y, 95) > .5 ? "stone" : "smooth_stone"); if (a == 0) p.set(X + x, G + g + 5, z, "stone_brick_wall"); p.set(X + x, G + g + 5, z, a == 0 ? "stone_brick_wall" : "iron_bars"); }
        for (int s = -1; s <= 1; s += 2) { box(p, s * 9, 1, 35, s * 10, 7, 37, "gray_concrete"); box(p, s * 9, 8, 35, s * 10, 8, 37, "polished_andesite"); }
shell(p, 11, 38, 16, 43, 1, 4, (x, y, z) -> x == 11 && (z == 40 || z == 41) && (y == 2 || y == 3) || z == 43 && x == 14 && y < 3 ? "air" : z == 38 && x > 12 && x < 15 && (y == 2 || y == 3) ? h(x, y, 96) > .5 ? "gray_stained_glass" : "iron_bars" : y == 1 ? "gray_concrete" : con(x, y, z), (x, y, z) -> "gray_concrete"); box(p, 10, 5, 37, 17, 5, 44, "gray_concrete"); box(p, 12, 0, 39, 15, 0, 42, "polished_andesite"); box(p, 12, 1, 39, 15, 2, 42, "air"); box(p, 12, 1, 42, 12, 1, 42, "barrel"); box(p, 12, 1, 39, 12, 2, 39, "chiseled_bookshelf"); box(p, 15, 1, 39, 15, 1, 39, "crafting_table"); box(p, 10, 1, 44, 10, 2, 45, "red_terracotta");
        for (int z = 140; z >= -80; z -= 22) for (int s = -1; s <= 1; s += 2) { int a = (z + 22 * s) / 22; if (Math.abs(z - 58) < 6 || h(a, s, 97) > .86 || s > 0 && z == 96) continue; int x = s * 9, g = up(x, z) - G, tall = h(a, s + 3, 97) > .84 ? 4 : 9; box(p, x, 1 + g, z, x, tall + g, z, "light_gray_terracotta".equals("") ? "stone" : "polished_andesite"); if (tall == 9) { box(p, x, 10 + g, z, x - s * 2, 10 + g, z, "polished_andesite"); p.set(X + x - s * 3, G + 10 + g, z, "gray_stained_glass"); } }
        for (int z : new int[]{-46, 44, 134}) { int x = -58, g = up(x, z) - G; for (int y = 1; y <= 38; y++) { int w = y < 26 ? (int) Math.round(4 - y * .11) : 1; for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) p.set(X + x + i * w, G + g + y, z + j * w, y % 5 == 0 ? "polished_andesite" : "iron_bars"); if (y % 5 == 0) { box(p, x - w, g + y, z - w, x + w, g + y, z - w, "iron_bars"); box(p, x - w, g + y, z + w, x + w, g + y, z + w, "iron_bars"); } } for (int k = 0; k < 3; k++) { int w = 9 - 2 * k; box(p, x - w, g + 27 + 5 * k, z, x + w, g + 27 + 5 * k, z, "polished_andesite"); } }
        for (int x = -250; x <= -40; x += 14) { int g = up(x, -238) - G, tall = x > -96 ? 40 : 62; box(p, x, g, -238, x + 1, tall, -237, "gray_concrete"); for (int y = 12; y <= tall; y += 8) { for (int i = 1; i < 14; i++) if (x + i <= -39) p.set(X + x + i, G + y, -238, y % 24 == 12 ? "gray_concrete" : "iron_bars"); for (int i = 3; i < 14; i += 3) for (int k = -2; k <= 2; k++) if (x + i <= -39) p.set(X + x + i, G + y + 4 + k, -235, "iron_bars"); } }
        // the plinth, and the arm of iron that holds the machine up
        for (int y = 1; y <= 2; y++) for (int i = -6; i <= 6; i++) for (int j = -6; j <= 6; j++) if (Math.abs(i) + Math.abs(j) < 11 - 2 * y) p.set(X + 46 + i, G + y, 92 + j, h(i, j, 98) > .8 ? "andesite" : h(i, j, 99) < .12 ? "mossy_cobblestone" : "polished_andesite");
        for (int y = 3; y <= 14; y++) { int o = (int) Math.round((y - 3) * .28); for (int i = 0; i <= 1; i++) for (int j = 0; j <= 1; j++) p.set(X + 45 + i + o, G + y, 91 + j, y > 12 ? "gray_concrete" : h(y, i + j, 100) > .7 ? "stone" : "light_gray_concrete"); } box(p, 42, 3, 97, 46, 4, 97, "polished_andesite");
    }

    // ------------------------------------------------------------------ the town
    /** Where a house begins, how long and how deep it is, how many floors, whether its long side looks to the south. */
    private static final int[][] HOUSES = {{-166, -36, 56, 13, 9, 1}, {-240, -36, 56, 13, 9, 1}, {-240, 54, 13, 60, 9, 0}, {-166, 52, 13, 44, 9, 0}, {-196, 118, 13, 30, 9, 0}, {-166, 120, 48, 13, 5, 1}};
    private static void town(FeastSet.Pen p) {
        for (int n = 0; n < HOUSES.length; n++) { int[] q = HOUSES[n]; int x0 = q[0], z0 = q[1], w = q[2], d = q[3], top = q[4] * 3 + 2; final int id = n;
            shell(p, x0, z0, x0 + w, z0 + d, 1, top, (x, y, z) -> { boolean end = q[5] == 1 ? x == x0 || x == x0 + w : z == z0 || z == z0 + d; int a = Math.floorMod((q[5] == 1 ? x - x0 : z - z0), 5), f = (y - 1) % 3; if (!end && a > 1 && a < 4 && f > 0 && y < top - 1) { double k = h((q[5] == 1 ? x - x0 : z - z0) / 5 + id * 50, y / 3, 101); return k > .84 ? "spruce_planks" : k > .55 ? "gray_stained_glass" : "black_concrete"; } return f == 0 && h(x + z, y, 102) > .2 ? "gray_concrete" : end && a == 2 ? "cyan_terracotta" : h((x + z) * 3, 1, 103) > .86 && noise(x + z, y, 7, 109) > .45 ? "brown_terracotta" : h(x * 5 + z * 3, y, 103) > .84 ? "stone" : noise(x + z, y, 9, 104) > .6 ? "andesite" : noise(x + z, y, 5, 110) < .3 ? "smooth_stone" : "light_gray_concrete"; }, (x, y, z) -> "gray_concrete");
            for (int k = 0; k < (q[5] == 1 ? w : d) / 10; k++) for (int f = 1; f < q[4]; f++) { if (h(k + id * 9, f, 105) > .88) continue; int a = 7 + 10 * k, y = 3 * f + 1; if (q[5] == 1) { box(p, x0 + a, y, z0 + d + 1, x0 + a + 3, y, z0 + d + 2, "smooth_stone"); box(p, x0 + a, y + 1, z0 + d + 2, x0 + a + 3, y + 1, z0 + d + 2, h(k, f + id, 106) > .7 ? "iron_bars" : f % 2 == 0 ? "light_gray_concrete" : "cyan_terracotta"); } else { box(p, x0 + w + 1, y, z0 + a, x0 + w + 2, y, z0 + a + 3, "smooth_stone"); box(p, x0 + w + 2, y + 1, z0 + a, x0 + w + 2, y + 1, z0 + a + 3, h(k, f + id, 106) > .7 ? "iron_bars" : f % 2 == 0 ? "light_gray_concrete" : "cyan_terracotta"); } }
            for (int k = 0; k < 5; k++) { int x = x0 + 2 + (int) (h(id, k, 107) * (w - 4)), z = z0 + 2 + (int) (h(id, k, 108) * (d - 4)); box(p, x, top + 1, z, x, top + 2 + k % 3, z, k % 2 == 0 ? "iron_bars" : "gray_concrete"); }
        }
        // letters on a roof, one of them has fallen
        String[] word = {" ## |#  #|#  #|####|#  #", "####| ## | ## | ## | ## ", " ## |#  #|#  #|#  #| ## ", "#   #|## ##|# # #|#   #|#   #"}; int at = -160; for (int n = 0; n < word.length; n++) { String[] r = word[n].split("\\|"); for (int y = 0; y < 5; y++) for (int i = 0; i < r[y].length(); i++) if (r[y].charAt(i) == '#') for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) p.set(X + at + i * 2 + a, G + 42 - y * 2 + b + (n == 2 ? -2 : 0), -24, h(i, y + n, 109) > .8 ? "cyan_terracotta" : "weathered_cut_copper"); for (int i = 0; i < 8; i += 3) box(p, at + i, 30, -25, at + i, 42, -25, "iron_bars"); at += r[0].length() * 2 + 3; }
        // the wheel of the fair
        int wx = -122, wz = 96, wy = 20; for (int i = -17; i <= 17; i++) for (int j = -17; j <= 17; j++) { double d = Math.hypot(i, j), a = Math.toDegrees(Math.atan2(j, i)), k = Math.abs(((a % 36) + 36 + 18) % 36 - 18); if (Math.abs(d - 15.4) < .62 || Math.abs(d - 12.6) < .5 || d < 15 && d > 1.5 && k * d * Math.PI / 180 < .55) { p.set(X + wx + i, G + wy + j, wz, d > 12 ? "gray_concrete" : "iron_bars"); p.set(X + wx + i, G + wy + j, wz + 3, d > 12 ? "gray_concrete" : "iron_bars"); } }
        box(p, wx - 1, wy - 1, wz - 1, wx + 1, wy + 1, wz + 4, "polished_andesite"); for (int s = -1; s <= 1; s += 2) for (int y = 1; y <= wy; y++) { int o = (int) Math.round((wy - y) * .42); box(p, wx + s * o, y, wz - 2, wx + s * o, y, wz - 2, "polished_andesite"); box(p, wx + s * o, y, wz + 5, wx + s * o, y, wz + 5, "polished_andesite"); }
        for (int k = 0; k < 10; k++) { double a = Math.toRadians(36 * k + 8); int x = wx + (int) Math.round(Math.cos(a) * 15.4), y = wy + (int) Math.round(Math.sin(a) * 15.4); box(p, x - 1, y - 3, wz, x + 1, y - 2, wz + 3, "yellow_concrete"); box(p, x - 1, y - 2, wz + 1, x + 1, y - 2, wz + 2, "air"); box(p, x - 1, y, wz, x + 1, y, wz + 3, h(k, 1, 110) > .4 ? "yellow_terracotta" : "orange_terracotta"); p.set(X + x, G + y - 1, wz + 1, "iron_bars"); }
    }
    public static void zone(FeastSet.Pen p) { ground(p); trees(p); station(p); wayside(p); town(p); }

    // ------------------------------------------------------------------ the hall
    /** Half the width of the stone so high up. */
    public static double half(double y) { return FOOT + (HEAD - FOOT) * y / STONE; }
    public static void hall(FeastSet.Pen q) {
        int hx = (int) HALL.x - X; FeastSet.Pen p = (x, y, z, b) -> q.set(x + hx, y, z, b); int W = 36, H = 46;
        for (int x = -W; x <= W; x++) for (int z = -W; z <= W; z++) {
            double n = noise(x, z, 6, 121) * .6 + h(x, z, 122) * .4, r = Math.hypot(x + .5, z + .5); int a = Math.floorMod(x, 6), b = Math.floorMod(z, 6);
            p.set(X + x, G, z, a == 0 || b == 0 ? n > .3 ? "polished_deepslate" : "gravel" : n > .80 ? "gravel" : n > .62 ? "smooth_basalt" : n > .34 ? "gray_concrete" : n > .2 ? "deepslate_tiles" : "cracked_deepslate_tiles");
            if (r < 15) p.set(X + x, G + 1, z, r > 13.4 ? "polished_blackstone" : cell(x, z)); else if (r > 17 && n > .86 && Math.abs(x) > 5) p.set(X + x, G + 1, z, h(x, z, 123) > .5 ? "cobbled_deepslate" : "gravel");
            // above: beams and plates, and a great hole that the sky looks through
            double hole = Math.hypot((x - 5) / 15.0, (z + 5) / 12.0) + (noise(x, z, 4, 124) - .5) * .5; if (hole > 1) p.set(X + x, G + H, z, "gray_concrete"); if (hole > 1 && (Math.floorMod(x, 9) == 0 || Math.floorMod(z, 12) == 0)) for (int y = 1; y <= 3; y++) p.set(X + x, G + H - y, z, y == 3 ? "polished_deepslate" : con(x, y, z)); if (hole > .86 && hole <= 1.12 && h(x, z, 125) > .55) for (int y = 1; y < 2 + h(x, z, 126) * 7; y++) p.set(X + x, G + H - y, z, h(x, z, 127) > .5 ? "iron_bars" : "iron_chain");
        }
        for (int s = 0; s < 4; s++) for (int k = -W; k <= W; k++) for (int y = 1; y <= H; y++) {
            int x = s == 0 ? k : s == 1 ? W : s == 2 ? k : -W, z = s == 0 ? -W : s == 1 ? k : s == 2 ? W : k, ix = s == 1 ? -1 : s == 3 ? 1 : 0, iz = s == 0 ? 1 : s == 2 ? -1 : 0; boolean door = s == 2 && Math.abs(k) <= 3 && y <= 11, pane = y > 29 && y < 40 && Math.floorMod(k + 4, 9) > 1 && Math.floorMod(k + 4, 9) < 7, gone = pane && (h(k / 3, s + y / 4, 128) > .35); if (door || gone) continue;
            p.set(X + x, G + y, z, pane ? "light_gray_stained_glass" : y % 12 == 0 ? "gray_concrete" : con(k + s * 100, y, s)); if (Math.floorMod(k + 4, 9) == 0 && !(s == 2 && Math.abs(k) < 5)) { p.set(X + x + ix, G + y, z + iz, con(k, y + 3, s)); if (y < 20) p.set(X + x + 2 * ix, G + y, z + 2 * iz, con(k + 3, y, s)); }
            if ((y == 14 || y == 15) && Math.abs(k) < W - 1) { p.set(X + x + ix, G + y, z + iz, "gray_concrete".equals("") ? "stone" : y == 14 ? "polished_deepslate" : "air"); p.set(X + x + 2 * ix, G + y, z + 2 * iz, y == 14 ? "polished_deepslate" : "air"); p.set(X + x + 3 * ix, G + y, z + 3 * iz, y == 14 ? "smooth_stone" : "iron_bars"); }
            if ((y == 24 || y == 26) && h(k / 9, s, 129) > .25) p.set(X + x + ix, G + y, z + iz, y == 24 ? "brown_terracotta" : "red_terracotta");
        }
        // the machine that fed the fire, asleep by the western wall; a beam that has come down; the stone
        for (int y = 1; y <= 31; y++) for (int i = -30; i <= -23; i++) for (int j = -13; j <= -6; j++) { boolean e = i == -30 || i == -23 || j == -13 || j == -6; if (!e) continue; p.set(X + i, G + y, j, y % 8 == 0 ? "gray_concrete" : y > 20 && (i + j) % 3 == 0 ? "iron_bars" : h(i, y + j, 130) > .8 ? "brown_terracotta" : h(i, y + j, 131) > .4 ? "yellow_terracotta" : "orange_terracotta"); } box2(p, -31, 32, -14, -22, 33, -5, "gray_concrete"); box2(p, -28, 34, -11, -25, 45, -8, "iron_bars");
        for (int k = 0; k < 24; k++) { int x = 16 + (int) Math.round(k * .62), y = 1 + (int) Math.round(k * .95), z = -24 + k / 5; box2(p, x, y, z, x + 1, y + 1, z + 1, "polished_deepslate"); }
        for (int y = 0; y < (int) STONE; y++) { double w = half(y); int n = (int) Math.ceil(w); for (int x = -n; x < n; x++) for (int z = -n; z < n; z++) { double a = Math.abs(x + .5), b = Math.abs(z + .5); if (a > w || b > w || a + b > w * 1.66 || y > STONE - 5 * Math.max(0, Math.min(1, (HEAD - x - .5) / (2 * HEAD)))) continue; double v = noise(x + z * 2.0, y * .7, 5, 31), c = h(x * 3 + z, y, 33); p.set(X + x, G + 2 + y, z, v > .72 ? "blackstone" : v < .24 ? "polished_blackstone" : c > .985 ? "obsidian" : "obsidian"); } }
        // candles by the hundred: about the stone, on the steps, along the way in
        for (int k = 0; k < 190; k++) { double a = h(k, 1, 141) * 2 * Math.PI, r = k < 70 ? 5.6 + 2.2 * h(k, 2, 141) : k < 150 ? 15.2 + 1.6 * h(k, 2, 141) : 0; int x = k < 150 ? (int) Math.floor(Math.cos(a) * r) : (h(k, 3, 141) > .5 ? 3 : -4) + (int) (h(k, 4, 141) * 2) * (h(k, 3, 141) > .5 ? 1 : -1), z = k < 150 ? (int) Math.floor(Math.sin(a) * r) : 17 + (int) (h(k, 5, 141) * 17); double d = Math.hypot(x + .5, z + .5); if (Math.abs(x + .5) < 2.2 && z > 0) continue; p.set(X + x, G + (d < 15 ? 2 : 1), z, (h(k, 6, 141) > .55 ? "red_candle" : "candle") + "[candles=" + (1 + (int) (h(k, 7, 141) * 4)) + ",lit=true]"); }
    }
    private static String cell(int x, int z) { int a = Math.floorDiv(x, 2), b = Math.floorDiv(z, 2); double n = h(a, b, 132), w = h(x, z, 133); return w > .93 ? "gravel" : n > .88 ? "red_terracotta" : n > .80 ? "yellow_terracotta" : n > .74 ? "cyan_terracotta" : n > .68 ? "green_terracotta" : (a + b) % 2 == 0 ? "light_gray_concrete" : n > .3 ? "gray_concrete" : "stone"; }
    private static void box2(FeastSet.Pen p, int x0, int y0, int z0, int x1, int y1, int z1, String b) { for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) p.set(X + x, G + y, z, b); }
}
