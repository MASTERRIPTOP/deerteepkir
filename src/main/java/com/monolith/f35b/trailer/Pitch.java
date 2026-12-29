package com.monolith.f35b.trailer;

import com.monolith.f35b.physics.V3;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The field of the second film: the obelisk in the middle of a square with a basin and a ring of columns, the ruins of a town around it, a river around the town
 * with a bridge for every country, open land with hills and three woods, the line on which the columns halt, and a ring of caponiers, each with a searchlight
 * and its country's flag on a mast. It is as big as the lot of the first film and stands {@link #OX} blocks east of it, in the same world.
 * Here are its numbers, the ground under whatever drives on it, and the drawing it is built from.
 */
public final class Pitch {
    public static final int OX = 512;
    /** The axis of the obelisk, in the world. */
    public static final double CX = OX + 0.5, CZ = 0.5;
    public static final int N = 11;
    /** How far from the obelisk things lie: the edge of the square, of the town, the middle of the river and half its width, the line, the mouths of the caponiers. */
    public static final double SQUARE = 14, TOWN = 45, RIVER = 60, WET = 4, LINE = 90, CAPONIER = 96, DEEP = 15;
    public static final int TALL = 30, STREET = 4, RING = 30, MAST = 16, LAMP = 10;
    /** A caponier is a bay as wide as the four machines that stand abreast in the middle of a country's row: so far from the road to the crest of either of its banks. */
    public static final double BAY = 13.7;
    /** Where the man stands on his pedestal, at the south face of the obelisk, looking south. */
    public static final V3 STAND = new V3(CX, 2, CZ + 4);
    /** The countries in the order of their names in Russian; what is written of them, and their flags, nine by six, the hoist on the left. */
    public static final String[] RU = {"Великобритания", "Германия", "Израиль", "Италия", "Китай", "Россия", "США", "Украина", "Франция", "Южная Корея", "Япония"};
    public static final String[] EN = {"United Kingdom", "Germany", "Israel", "Italy", "China", "Russia", "USA", "Ukraine", "France", "South Korea", "Japan"};
    public static final String[][] FLAGS = {
            {"WBBWRWBBW", "BWBWRWBWB", "RRRRRRRRR", "RRRRRRRRR", "BWBWRWBWB", "WBBWRWBBW"},
            {"KKKKKKKKK", "KKKKKKKKK", "RRRRRRRRR", "RRRRRRRRR", "YYYYYYYYY", "YYYYYYYYY"},
            {"WWWWWWWWW", "BBBBBBBBB", "WWWWBWWWW", "WWWBBBWWW", "BBBBBBBBB", "WWWWWWWWW"},
            {"GGGWWWRRR", "GGGWWWRRR", "GGGWWWRRR", "GGGWWWRRR", "GGGWWWRRR", "GGGWWWRRR"},
            {"RRRRRRRRR", "RYYRYRRRR", "RYYRRYRRR", "RRRRYRRRR", "RRRRRRRRR", "RRRRRRRRR"},
            {"WWWWWWWWW", "WWWWWWWWW", "BBBBBBBBB", "BBBBBBBBB", "RRRRRRRRR", "RRRRRRRRR"},
            {"BBBBRRRRR", "BBBBWWWWW", "BBBBRRRRR", "WWWWWWWWW", "RRRRRRRRR", "WWWWWWWWW"},
            {"LLLLLLLLL", "LLLLLLLLL", "LLLLLLLLL", "YYYYYYYYY", "YYYYYYYYY", "YYYYYYYYY"},
            {"BBBWWWRRR", "BBBWWWRRR", "BBBWWWRRR", "BBBWWWRRR", "BBBWWWRRR", "BBBWWWRRR"},
            {"WWWWWWWWW", "WKWWWWWKW", "WWWRRRWWW", "WWWBBBWWW", "WKWWWWWKW", "WWWWWWWWW"},
            {"WWWWWWWWW", "WWWWRWWWW", "WWWRRRWWW", "WWWRRRWWW", "WWWWRWWWW", "WWWWWWWWW"}};
    /** The colour of a letter of a flag, for whoever paints it on the screen. */
    public static int rgb(char c) { return switch (c) { case 'W' -> 0xF4F4F2; case 'B' -> 0x21409A; case 'R' -> 0xC8102E; case 'K' -> 0x151515; case 'Y' -> 0xFFCE00; case 'G' -> 0x009246; default -> 0x3A8FDE; }; }
    private static BlockState cloth(char c) {
        return (switch (c) { case 'W' -> Blocks.WHITE_WOOL; case 'B' -> Blocks.BLUE_WOOL; case 'R' -> Blocks.RED_WOOL; case 'K' -> Blocks.BLACK_WOOL; case 'Y' -> Blocks.YELLOW_WOOL; case 'G' -> Blocks.GREEN_WOOL; default -> Blocks.LIGHT_BLUE_WOOL; }).defaultBlockState();
    }

    /** The bearing on which a country has its caponier, its road and its bridge: degrees from north over east. Russia, which brings most, stands due south, before the man on the pedestal. */
    public static double bearing(int k) { return 180 + (k - 5) * 360.0 / N; }
    /** The country on whose bearing a direction lies, more or less. */
    public static int country(double deg) { return Math.floorMod((int) Math.round((deg - 180) * N / 360.0) + 5, N); }
    /** A place given by how far from the obelisk it is, on which bearing, and how far to the right of that bearing as seen from the obelisk: in the world. */
    public static V3 at(double r, double deg, double right, double y) { double a = Math.toRadians(deg), s = Math.sin(a), c = Math.cos(a); return new V3(CX + r * s + right * c, y, CZ - r * c + right * s); }
    public static V3 at(double r, double deg, double y) { return at(r, deg, 0, y); }
    /** The unit vector of a bearing, on the ground. */
    public static V3 dir(double deg) { double a = Math.toRadians(deg); return new V3(Math.sin(a), 0, -Math.cos(a)); }

    // ------------------------------------------------------------------ the ground
    private static double rnd(int x, int z, int salt) { long h = x * 73428767L ^ z * 912931L ^ salt * 19349663L; h ^= h >>> 13; h *= 1274126177L; h ^= h >>> 16; return (h & 0xFFFFFF) / (double) 0x1000000; }
    private static double noise(double x, double z, int salt) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z); double fx = x - xi, fz = z - zi; fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        double a = rnd(xi, zi, salt), b = rnd(xi + 1, zi, salt), c = rnd(xi, zi + 1, salt), d = rnd(xi + 1, zi + 1, salt); return a + (b - a) * fx + (c + (d - c) * fx - a - (b - a) * fx) * fz;
    }
    private static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    /** How far a place lies to the right of the nearest country's bearing, and how far along it; x and z counted from the obelisk. */
    private static double[] road(double dx, double dz) {
        double r = Math.hypot(dx, dz), deg = Math.toDegrees(Math.atan2(dx, -dz)); int k = country(deg); double d = Math.toRadians(deg - bearing(k));
        return new double[]{r * Math.sin(d), r * Math.cos(d), k};
    }
    /** How high a bridge carries its road over the river, by how far from the obelisk. */
    private static double deck(double r) { return 2 * smooth((7 - Math.abs(r - RIVER)) / 5); }
    private static double hill(double dx, double dz, double r, double off) {
        if (r <= 66 || r >= 82) return 0;                                                          // they end well before the line: who is called forward out of it stands on the flat
        double n = noise(dx / 13.0, dz / 13.0, 7); n = Math.min(1, n * n * 1.9);
        return 6 * n * smooth((r - 66) / 5) * smooth((82 - r) / 5) * smooth((Math.abs(off) - 5) / 7);
    }
    /** How high the ground stands under a place of the world: nought on the flat, up to two blocks on a bridge, up to six on the hills between the roads. */
    public static double ground(double wx, double wz) {
        double dx = wx - CX, dz = wz - CZ, r = Math.hypot(dx, dz); if (r < RIVER - 7) return 0;
        double[] o = road(dx, dz);
        if (Math.abs(r - RIVER) < 7) return Math.abs(o[0]) < 4.2 ? deck(r) : 0;
        return hill(dx, dz, r, o[0]);
    }

    // ------------------------------------------------------------------ what the film itself breaks
    /** Boxes of the field, x z y of two corners, counted from the obelisk: the barricade across the north street that the rail goes through, the house the cutter fells, the corner a tank takes off a house. */
    public static final int[] RAIL_WALL = {-4, -22, 0, 4, -21, 4}, CUT_HOUSE = {16, 5, 0, 25, 14, 17}, CORNER = {-26, 8, 0, -22, 14, 13};
    /** The wall in the field, between Germany's road and Israel's: its middle, the bearing it stands across, half its length, its height. */
    public static final double WALL_R = 99, WALL_BEARING = bearing(1) + 180.0 / N, WALL_HALF = 8; public static final int WALL_HIGH = 5;
    /** The columns around the basin: so many, so far out, the bearing of the first. */
    public static final int COLUMNS = 12; public static final double COLUMN_R = 13.5, COLUMN_0 = 15;
    public static int[] column(int i) { double a = Math.toRadians(COLUMN_0 + i * 360.0 / COLUMNS); return new int[]{(int) Math.round(COLUMN_R * Math.sin(a)), (int) Math.round(-COLUMN_R * Math.cos(a))}; }
    /** The lamp of a country's searchlight and the foot of its mast, x y z counted from the obelisk. */
    public static int[] lamp(int k) { V3 p = at(CAPONIER, bearing(k), BAY, 0); return new int[]{(int) Math.floor(p.x) - OX, LAMP, (int) Math.floor(p.z)}; }
    public static int[] mast(int k) { V3 p = at(CAPONIER, bearing(k), -BAY, 0); return new int[]{(int) Math.floor(p.x) - OX, MAST, (int) Math.floor(p.z)}; }

    // ------------------------------------------------------------------ the drawing
    private static final String[] M5 = {"X...X", "XX.XX", "X.X.X", "X...X", "X...X"};
    private static boolean street(int x, int z) { int ax = Math.abs(x), az = Math.abs(z); return ax <= STREET || az <= STREET || Math.abs(ax - RING) <= STREET || Math.abs(az - RING) <= STREET; }

    static void draw(Studio.Board b) {
        int black = Studio.p(Blocks.BLACK_CONCRETE.defaultBlockState()), gold = Studio.p(Blocks.GOLD_BLOCK.defaultBlockState()), fire = Studio.p(Blocks.OCHRE_FROGLIGHT.defaultBlockState()),
                tile = Studio.p(Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()), tile2 = Studio.p(Blocks.DEEPSLATE_TILES.defaultBlockState()), tile3 = Studio.p(Blocks.POLISHED_DEEPSLATE.defaultBlockState()),
                gilt = Studio.p(Blocks.GILDED_BLACKSTONE.defaultBlockState()), stone = Studio.p(Blocks.POLISHED_BLACKSTONE.defaultBlockState()), step = Studio.p(Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState()),
                water = Studio.p(Blocks.WATER.defaultBlockState()), bed = Studio.p(Blocks.DARK_PRISMARINE.defaultBlockState()), gravel = Studio.p(Blocks.GRAVEL.defaultBlockState()),
                cobble = Studio.p(Blocks.COBBLESTONE.defaultBlockState()), rock = Studio.p(Blocks.STONE.defaultBlockState()), andesite = Studio.p(Blocks.ANDESITE.defaultBlockState()),
                coarse = Studio.p(Blocks.COARSE_DIRT.defaultBlockState()), dirt = Studio.p(Blocks.DIRT.defaultBlockState()), grass = Studio.p(Blocks.GRASS_BLOCK.defaultBlockState()),
                white = Studio.p(Blocks.WHITE_CONCRETE.defaultBlockState()), pillar = Studio.p(Blocks.QUARTZ_PILLAR.defaultBlockState()), capital = Studio.p(Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState()),
                bricks = Studio.p(Blocks.STONE_BRICKS.defaultBlockState()), cracked = Studio.p(Blocks.CRACKED_STONE_BRICKS.defaultBlockState()), half = Studio.p(Blocks.STONE_BRICK_SLAB.defaultBlockState()),
                red = Studio.p(Blocks.BRICKS.defaultBlockState()), mossy = Studio.p(Blocks.MOSSY_STONE_BRICKS.defaultBlockState()), slate = Studio.p(Blocks.DEEPSLATE_BRICKS.defaultBlockState()),
                grey = Studio.p(Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState()), clay = Studio.p(Blocks.TERRACOTTA.defaultBlockState()), floor = Studio.p(Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)),
                post = Studio.p(Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState()), bars = Studio.p(Blocks.IRON_BARS.defaultBlockState()), lamp = Studio.p(Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, false)),
                log = Studio.p(Blocks.SPRUCE_LOG.defaultBlockState()), leaves = Studio.p(Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)),
                dim = Studio.p(Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13)), dimmer = Studio.p(Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 10));
        int[] walls = {bricks, red, slate, grey, clay, bricks}, street = {cobble, rock, andesite, gravel, cobble, rock};
        // the ground: square, streets, river, roads, the line, hills
        for (int x = -Lot.HALF; x <= Lot.HALF; x++) for (int z = -Lot.HALF; z <= Lot.HALF; z++) {
            double r = Math.hypot(x, z); double[] o = road(x, z); double off = Math.abs(o[0]); int pick = (int) (rnd(x, z, 1) * 6);
            if (r <= SQUARE + 0.5) b.set(x, -1, z, Math.abs(r - 7.5) < 0.5 || Math.abs(r - 13.5) < 0.5 ? gilt : pick < 3 ? tile : pick < 5 ? tile2 : tile3);
            else if (r <= TOWN + 1.5) b.set(x, -1, z, street[pick]);
            else if (Math.abs(r - RIVER) <= WET) {
                b.set(x, -1, z, water); b.set(x, -2, z, water); b.set(x, -3, z, gravel);
            } else if (Math.abs(r - LINE) < 0.5) b.set(x, -1, z, white);
            else if (off <= 2.6 && r < CAPONIER + DEEP + 1) b.set(x, -1, z, pick < 2 ? gravel : coarse);
            else { int h = (int) Math.round(hill(x, z, r, o[0])); for (int y = 0; y < h; y++) b.set(x, y, z, y == h - 1 ? grass : dirt); }
            // a bridge: a hump of stone over the water, open underneath, with a kerb on either side
            if (Math.abs(r - RIVER) < 7 && off <= 4.6) {
                double h = deck(r); int full = (int) Math.floor(h + 0.25); boolean lip = h - full >= 0.25, over = Math.abs(r - RIVER) <= WET, kerb = off > 3.6;
                if (over) { if (!kerb) b.set(x, full - 1, z, full == 0 ? bricks : pick == 0 ? cracked : bricks); }
                else for (int y = 0; y < full; y++) b.set(x, y, z, pick == 0 ? mossy : bricks);
                if (lip && !kerb) b.set(x, full, z, half);
                if (kerb) { for (int y = over ? full - 1 : 0; y <= full; y++) b.set(x, y, z, bricks); if (over && full == 0) b.set(x, -1, z, bricks); }
            }
        }
        // the town: ruins of two to five floors between the streets
        int[][] rows = {{5, 14}, {16, 25}, {35, 44}};
        for (int qx = -3; qx <= 2; qx++) for (int qz = -3; qz <= 2; qz++) {
            int[] ix = rows[qx < 0 ? -1 - qx : qx], iz = rows[qz < 0 ? -1 - qz : qz];
            int x0 = qx < 0 ? -ix[1] : ix[0], x1 = qx < 0 ? -ix[0] : ix[1], z0 = qz < 0 ? -iz[1] : iz[0], z1 = qz < 0 ? -iz[0] : iz[1], seed = qx * 31 + qz * 7 + 100;
            if (Math.hypot((x0 + x1) / 2.0, (z0 + z1) / 2.0) > TOWN + 1) continue;
            if (qz >= 1 && qx >= -2 && qx <= 1 || qz == 0 && (qx == -1 || qx == 0)) continue;       // south of the square nothing stands: the ground on which all meet at the end
            boolean whole = x0 == CUT_HOUSE[0] && z0 == CUT_HOUSE[1];                                // the one that is to be felled stands whole until then
            int floors = whole ? 4 : 2 + (int) (rnd(qx, qz, 3) * 4), high = floors * 4, wall = whole ? grey : walls[(int) (rnd(qx, qz, 4) * 6)];
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                double r = Math.hypot(x, z); if (r < SQUARE + 2 || r > TOWN + 0.5) continue;
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1; int along = x == x0 || x == x1 ? z - z0 : x - x0;
                double left = whole ? 1 : 0.35 + 0.75 * noise(x / 3.5 + seed, z / 3.5, 5); int top = (int) Math.min(high, Math.round(high * left));
                for (int y = 0; y < top; y++) {
                    if (edge) { boolean hole = along % 3 == 1 && y % 4 >= 1 && y % 4 <= 2 && !(x == x0 || x == x1) == (z == z0 || z == z1); if (!hole) b.set(x, y, z, !whole && rnd(x * 7 + y, z, 6) < 0.12 ? cracked : wall); }
                    else if (y % 4 == 3 && (whole || rnd(x, z * 5 + y, 8) < 0.62)) b.set(x, y, z, floor);
                }
                if (!whole && !edge && rnd(x, z, 9) < 0.10) b.set(x, 0, z, pick(x, z) ? cobble : gravel);                // what fell in
            }
        }
        // rubble along the walls, never where something has to drive
        for (int x = -47; x <= 47; x++) for (int z = -47; z <= 47; z++) {
            double r = Math.hypot(x, z); if (r < SQUARE + 2 || r > TOWN || !street(x, z) || b.get(x, 0, z) != 0) continue;
            int ax = Math.abs(x), az = Math.abs(z); boolean side = ax == STREET || az == STREET || Math.abs(ax - RING) == STREET || Math.abs(az - RING) == STREET;
            if (ax < STREET || az < STREET || Math.abs(ax - RING) < STREET || Math.abs(az - RING) < STREET) continue;                 // the edge of one street where it crosses another is no edge
            if (z >= 15 && ax <= 26) continue;                                                     // and none on the open ground
            if (side && rnd(x, z, 10) < 0.22) b.set(x, 0, z, rnd(x, z, 11) < 0.5 ? half : pick(x, z) ? cobble : gravel);
        }
        // the obelisk: black, a cap of gold, and on each face the shield with the letter burning in it
        b.box(-2, 0, -2, 2, TALL - 1, 2, black); b.box(-1, TALL, -1, 1, TALL, 1, gold); b.set(0, TALL + 1, 0, gold);
        for (int i = -2; i <= 2; i++) for (int j = 0; j < 9; j++) {
            int y = 24 - j; boolean frame = j == 0 || j == 7 && Math.abs(i) <= 1 || j == 8 && i == 0, letter = j >= 2 && j <= 6 && M5[j - 2].charAt(i + 2) == 'X';
            int what = letter ? fire : frame ? gold : 0; if (what == 0) continue;
            b.set(i, y, 2, what); b.set(i, y, -2, what); b.set(2, y, i, what); b.set(-2, y, i, what);
        }
        // the basin around its foot, the pedestal at its south face with two steps down to the square, the ring of columns
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            double r = Math.hypot(x, z); if (Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;
            if (r <= 5.5) { b.set(x, -1, z, bed); b.set(x, 0, z, water); } else if (r <= 6.6) b.set(x, 0, z, stone);
        }
        b.box(-1, 0, 3, 1, 1, 5, stone); b.box(-1, 1, 3, 1, 1, 5, tile); b.box(-1, 0, 6, 1, 0, 6, stone); b.box(-1, 0, 7, 1, 0, 7, step);
        for (int i = 0; i < COLUMNS; i++) { int[] c = column(i); int h = i == 3 ? 3 : i == 8 ? 4 : 6; b.box(c[0], 0, c[1], c[0], h - 1, c[1], pillar); if (h == 6) b.set(c[0], 6, c[1], capital); }
        // light that has no lamp: what the burning letter would throw on the man before it, on the square and down the street he comes by
        b.set(-2, 4, 8, dim); b.set(2, 4, 8, dim); b.set(0, 5, 7, dim); b.set(0, 3, 14, dimmer); b.set(0, 3, 20, dimmer); b.set(0, 3, 26, dimmer); b.set(0, 3, 32, dimmer); b.set(9, 4, 0, dimmer); b.set(-9, 4, 0, dimmer); b.set(0, 4, -9, dimmer);
        // the barricade across the north street, and the old wall in the field
        b.box(RAIL_WALL[0], 0, RAIL_WALL[1], RAIL_WALL[3], RAIL_WALL[5], RAIL_WALL[4], grey);
        for (int x = -Lot.HALF; x <= Lot.HALF; x++) for (int z = -Lot.HALF; z <= Lot.HALF; z++) {
            double a = Math.toRadians(WALL_BEARING), along = x * Math.sin(a) - z * Math.cos(a), off = x * Math.cos(a) + z * Math.sin(a);
            if (Math.abs(along - WALL_R) <= 0.8 && Math.abs(off) <= WALL_HALF) for (int y = 0; y < WALL_HIGH - (rnd(x, z, 12) < 0.25 ? 1 : 0); y++) b.set(x, y, z, rnd(x + y * 3, z, 13) < 0.2 ? mossy : red);
        }
        // the caponiers: two banks of earth on either side of a bay, a searchlight on the right-hand one and the flag on the left. Nobody who stands on the line stands in a bank
        for (int x = -Lot.HALF; x <= Lot.HALF; x++) for (int z = -Lot.HALF; z <= Lot.HALF; z++) {
            double[] o = road(x, z); double off = Math.abs(o[0]);
            if (o[1] < CAPONIER || o[1] > CAPONIER + DEEP || off > BAY + 1) continue;
            if (off < BAY - 1) { b.set(x, -1, z, rnd(x, z, 14) < 0.4 ? gravel : coarse); continue; }
            int h = Math.abs(off - BAY) < 0.5 ? 3 : 2; if (o[1] < CAPONIER + 1.5 || o[1] > CAPONIER + DEEP - 1.5) h--;
            for (int y = 0; y < h; y++) b.set(x, y, z, y == h - 1 ? grass : dirt);
        }
        for (int k = 0; k < N; k++) {
            int[] l = lamp(k), m = mast(k); double a = Math.toRadians(bearing(k));
            for (int y = 0; y < LAMP; y++) if (b.get(l[0], y, l[2]) == 0) b.set(l[0], y, l[2], post);
            b.set(l[0], LAMP, l[2], lamp);
            for (int y = 0; y <= MAST; y++) if (b.get(m[0], y, m[2]) == 0) b.set(m[0], y, m[2], bars);
            for (int i = 0; i < 9; i++) for (int j = 0; j < 6; j++) {                              // the cloth hangs across the road, towards the searchlight: so it reads rightly from the obelisk
                int x = (int) Math.floor(m[0] + 0.5 + (i + 1) * Math.cos(a)), z = (int) Math.floor(m[2] + 0.5 + (i + 1) * Math.sin(a));
                b.set(x, MAST - j, z, Studio.p(cloth(FLAGS[k][j].charAt(i))));
            }
        }
        // three woods on the hills, between the roads
        for (int w : new int[]{2, 6, 9}) { double mid = bearing(w) + 180.0 / N;
            for (int i = 0; i < 60; i++) {
                double r = 68 + rnd(i, w, 15) * 16, deg = mid + (rnd(i, w, 16) - 0.5) * 17; V3 p = at(r, deg, 0); int x = (int) Math.floor(p.x) - OX, z = (int) Math.floor(p.z);
                int g = (int) Math.round(hill(x, z, Math.hypot(x, z), road(x, z)[0])), h = 5 + (int) (rnd(i, w, 17) * 4);
                if (b.get(x, g, z) != 0) continue;
                for (int y = 0; y < h; y++) b.set(x, g + y, z, log);
                for (int y = 2; y <= h + 1; y++) { int wide = y > h ? 0 : (h - y) % 2 == 0 ? 1 : 2; if (y == h) wide = 1;
                    for (int dx = -wide; dx <= wide; dx++) for (int dz = -wide; dz <= wide; dz++) if ((dx != 0 || dz != 0 || y >= h) && Math.abs(dx) + Math.abs(dz) <= wide + (wide > 1 ? 1 : 0) && b.get(x + dx, g + y, z + dz) == 0) b.set(x + dx, g + y, z + dz, leaves); }
            }
        }
    }
    private static boolean pick(int x, int z) { return rnd(x, z, 2) < 0.5; }
    private Pitch() { }
}
