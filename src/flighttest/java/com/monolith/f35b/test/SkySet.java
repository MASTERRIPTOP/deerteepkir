package com.monolith.f35b.test;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.EnumSet;
import java.util.Random;

/** The places the film about aircraft is shot in, laid by hand into a flat world: a base with its hangars, a sea, the enemy's camp. */
final class SkySet {
    private SkySet() { }
    /** What the ground is made of at a point of a column that ends at the height top. */
    interface Ground { BlockState at(int x, int y, int z, int top); }
    interface Top { int at(int x, int z); }
    private static BlockState s(Block b) { return b.defaultBlockState(); }
    private static double noise(int x, int z, double scale, int seed) {
        double u = x / scale, w = z / scale; int i = (int) Math.floor(u), j = (int) Math.floor(w); double a = u - i, b = w - j; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b);
        return (h(i, j, seed) * (1 - a) + h(i + 1, j, seed) * a) * (1 - b) + (h(i, j + 1, seed) * (1 - a) + h(i + 1, j + 1, seed) * a) * b;
    }
    private static double h(int i, int j, int seed) { long n = i * 374761393L + j * 668265263L + seed * 1442695040888963407L; n = (n ^ n >>> 13) * 1274126177L; n ^= n >>> 16; return (n & 0xFFFFFF) / (double) 0xFFFFFF; }
    /** Written straight into the land before anybody has seen it: from the turf up to the top of every column, and what stood there before is gone. */
    static void lay(ServerLevel l, int x0, int z0, int x1, int z1, int from, Top top, Ground g) {
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
            var c = l.getChunk(cx, cz);
            for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) { int x = (cx << 4) + i, z = (cz << 4) + j; if (x < x0 || x > x1 || z < z0 || z > z1) continue; int t = top.at(x, z); for (int y = from; y <= t; y++) { BlockState b = g.at(x, y, z, t); if (b != null) c.getSection(c.getSectionIndex(y)).setBlockState(i, y & 15, j, b, false); } }
            Heightmap.primeHeightmaps(c, EnumSet.of(Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.WORLD_SURFACE, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES)); c.markUnsaved();
        }
    }
    private static void box(ServerLevel l, int x0, int y0, int z0, int x1, int y1, int z1, BlockState b) { var p = new BlockPos.MutableBlockPos(); for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) l.setBlock(p.set(x, y, z), b, 18); }
    private static BlockState glow(int level) { return s(Blocks.LIGHT).setValue(net.minecraft.world.level.block.LightBlock.LEVEL, level); }

    // ------------------------------------------------------------------ hills and woods round the flat middle
    private static int hill(int x, int z, int cx, int cz, double calm, double high) { double d = Math.hypot((x - cx) / 1.25, z - cz) - calm; if (d <= 0) return -61; double r = Math.min(1, d / 90); return -61 + (int) (r * r * (3 - 2 * r) * high * (0.25 + 0.95 * noise(x, z, 46, 3)) * (0.8 + 0.4 * noise(x, z, 15, 5))); }
    private static BlockState wild(int x, int y, int z, int top) { if (y < top) return s(y < top - 3 ? Blocks.STONE : Blocks.DIRT); double n = noise(x, z, 9, 8); return s(top > -44 && n > 0.55 ? Blocks.STONE : n < 0.16 ? Blocks.COARSE_DIRT : n > 0.8 ? Blocks.PODZOL : Blocks.GRASS_BLOCK); }
    /** Spruces, close together: their tops make the line of the sky. */
    private static void wood(ServerLevel l, int x0, int z0, int x1, int z1, int cx, int cz, double calm, Top land, int seed) {
        Random r = new Random(seed); BlockState leaf = s(Blocks.SPRUCE_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), log = s(Blocks.DARK_OAK_LOG);
        for (int x = x0; x < x1; x += 5) for (int z = z0; z < z1; z += 5) {
            int a = x + r.nextInt(4), b = z + r.nextInt(4), tall = 9 + r.nextInt(9); double d = Math.hypot((a - cx) / 1.25, b - cz) - calm; boolean yes = r.nextDouble() < Math.min(0.85, (d + 6) / 40) * (0.35 + noise(a, b, 38, seed)); if (d < 0 || !yes) continue; int y = land.at(a, b) + 1;
            for (int k = 0; k <= tall; k++) { int w = k == tall ? 0 : Math.max(1, (int) ((tall - k) * 0.27 + (k % 2 == 0 ? 1.1 : 0.2))); for (int i = -w; i <= w; i++) for (int j = -w; j <= w; j++) if (i * i + j * j <= w * w + 1) put(l, a + i, y + k, b + j, leaf); }
            for (int k = 0; k < tall - 1; k++) put(l, a, y + k, b, log);
        }
    }
    private static void put(ServerLevel l, int x, int y, int z, BlockState b) { var c = l.getChunk(x >> 4, z >> 4); c.getSection(c.getSectionIndex(y)).setBlockState(x & 15, y & 15, z & 15, b, false); }

    // ------------------------------------------------------------------ the base
    static void base(ServerLevel l, int X, int Z) {
        int G = -61; BlockState tar = s(Blocks.BLACK_CONCRETE), tar2 = s(Blocks.GRAY_CONCRETE), slab = s(Blocks.LIGHT_GRAY_CONCRETE), slab2 = s(Blocks.STONE), white = s(Blocks.WHITE_CONCRETE), yellow = s(Blocks.YELLOW_CONCRETE), grass = s(Blocks.GRASS_BLOCK), joint = s(Blocks.GRAY_CONCRETE);
        Top land = (x, z) -> hill(x, z, X + 90, Z + 30, 150, 34);
        lay(l, X - 190, Z - 230, X + 390, Z + 290, G, land, (x, y, z, t) -> {
            int a = x - X, b = z - Z; if (t > G) return wild(x, y, z, t);
            boolean strip = a >= -60 && a <= 250 && Math.abs(b) <= 19, way = a >= -20 && a <= 230 && b > 19 && b <= 44 && (a / 42) % 3 == 0 && a % 126 < 16, apron = a >= -30 && a <= 236 && b > 44 && b <= 134;
            if (strip) {
                if (Math.abs(b) == 18) return white; if (b == 0 && a >= 0 && Math.floorMod(a - 2, 11) < 6) return white;
                if (a >= -44 && a <= -30 && Math.abs(b) > 2 && Math.abs(b) < 16 && Math.floorMod(b, 4) < 2) return white;
                double w = Math.exp(-Math.pow((Math.abs(b) - 5) / 3.0, 2)) * noise(x, z, 24, 2); return noise(x, z, 5, 1) + 0.3 * h(x, z, 4) - w * 0.7 > 0.62 ? tar2 : tar;                 // rubber where the wheels run
            }
            if (way || apron) { if (apron && b == 62 && a > -20) return yellow; if (apron && Math.floorMod(a - 10, 35) == 0 && b > 62 && b < 92) return yellow; if (Math.floorMod(a, 9) == 0 || Math.floorMod(b, 9) == 0) return joint; return noise(x, z, 6, 6) + 0.35 * h(x, z, 9) > 0.86 ? slab2 : slab; }
            return h(x, z, 12) > 0.93 ? s(Blocks.COARSE_DIRT) : grass;
        });
        wood(l, X - 190, Z - 230, X + 390, Z + 290, X + 90, Z + 30, 146, land, 17);
        for (int i = 0; i < 4; i++) hangar(l, X + 14 + i * 52, G + 1, Z + 98);
        tower(l, X + 214, G + 1, Z + 66); dome(l, X + 226, G + 1, Z - 52);
        for (int i = 0; i < 5; i++) mast(l, X - 14 + i * 52, G + 1, Z + 90);
        // the fence round the field and a few things that stand about
        for (int x = X - 60; x <= X + 250; x++) if (x % 3 != 0) l.setBlock(new BlockPos(x, G + 1, Z - 40), s(Blocks.IRON_BARS), 18); else box(l, x, G + 1, Z - 40, x, G + 2, Z - 40, s(Blocks.ANDESITE_WALL));
        Random r = new Random(4); for (int i = 0; i < 26; i++) { int a = X - 6 + r.nextInt(210), b = Z + 88 + r.nextInt(6); BlockState k = s(new Block[]{Blocks.BARREL, Blocks.GREEN_CONCRETE, Blocks.SPRUCE_PLANKS, Blocks.RED_CONCRETE, Blocks.GRAY_WOOL}[r.nextInt(5)]); if (Math.floorMod(a - X - 14, 52) < 36) continue; box(l, a, G + 1, b, a + r.nextInt(3), G + 1 + r.nextInt(2), b + r.nextInt(2), k); }
    }
    /** A round roof thirty seven wide, open to the north, lit inside. */
    private static void hangar(ServerLevel l, int x, int y, int z) {
        BlockState skin = s(Blocks.LIGHT_GRAY_TERRACOTTA), rib = s(Blocks.POLISHED_DEEPSLATE), back = s(Blocks.CYAN_TERRACOTTA), lamp = s(Blocks.SEA_LANTERN), frame = s(Blocks.ORANGE_TERRACOTTA);
        for (int i = -18; i <= 18; i++) { int top = (int) Math.round(15.5 * Math.sqrt(Math.max(0, 1 - i * i / 342.0))), next = (int) Math.round(15.5 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(i) + 1, 2) / 342.0)));
            for (int d = 0; d <= 34; d++) box(l, x + 18 + i, y + Math.max(0, Math.min(top, next + (Math.abs(i) < 18 ? 1 : 0))), z + d, x + 18 + i, y + top, z + d, d == 0 ? frame : d % 7 == 0 ? rib : skin);
            box(l, x + 18 + i, y, z + 34, x + 18 + i, y + top, z + 34, back); if (Math.abs(i) % 9 == 0 && top > 4) for (int d = 4; d < 32; d += 6) box(l, x + 18 + i, y + top - 1, z + d, x + 18 + i, y + top - 1, z + d + 2, lamp); }
        for (int d = 2; d < 34; d += 7) for (int i = -12; i <= 12; i += 8) l.setBlock(new BlockPos(x + 18 + i, y + 1, z + d), glow(13), 18);
        for (int k = -1; k <= 1; k += 2) l.setBlock(new BlockPos(x + 18 + k * 17, y + 6, z - 1), s(Blocks.OCHRE_FROGLIGHT), 18);
    }
    private static void tower(ServerLevel l, int x, int y, int z) {
        BlockState wall = s(Blocks.WHITE_TERRACOTTA), band = s(Blocks.RED_TERRACOTTA), pane = s(Blocks.TINTED_GLASS), dark = s(Blocks.POLISHED_DEEPSLATE);
        for (int k = 0; k < 27; k++) box(l, x - 3, y + k, z - 3, x + 3, y + k, z + 3, k % 9 > 6 ? band : wall);
        box(l, x - 6, y + 27, z - 6, x + 6, y + 27, z + 6, dark); box(l, x - 6, y + 28, z - 6, x + 6, y + 31, z + 6, pane); box(l, x - 5, y + 28, z - 5, x + 5, y + 31, z + 5, s(Blocks.AIR)); box(l, x - 7, y + 32, z - 7, x + 7, y + 32, z + 7, dark); for (int i = -4; i <= 4; i += 4) for (int j = -4; j <= 4; j += 4) l.setBlock(new BlockPos(x + i, y + 31, z + j), s(Blocks.OCHRE_FROGLIGHT), 18);
        box(l, x, y + 33, z, x, y + 41, z, s(Blocks.IRON_BARS)); l.setBlock(new BlockPos(x, y + 42, z), s(Blocks.REDSTONE_BLOCK), 18); l.setBlock(new BlockPos(x + 1, y + 42, z), glow(9), 18); box(l, x + 4, y, z - 9, x + 22, y + 6, z + 9, wall); for (int i = 6; i < 22; i += 4) for (int k = -1; k <= 1; k += 2) box(l, x + i, y + 3, z + k * 9, x + i + 1, y + 4, z + k * 9, s(Blocks.OCHRE_FROGLIGHT));
    }
    private static void dome(ServerLevel l, int x, int y, int z) { box(l, x - 5, y, z - 5, x + 5, y + 7, z + 5, s(Blocks.GRAY_TERRACOTTA)); for (int i = -8; i <= 8; i++) for (int j = 0; j <= 16; j++) for (int k = -8; k <= 8; k++) { double d = Math.sqrt(i * i + (j - 8) * (j - 8) + k * k); if (d <= 8.3 && d > 7.2) l.setBlock(new BlockPos(x + i, y + 7 + j, z + k), s((i + j + k) % 5 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE), 18); } }
    private static void mast(ServerLevel l, int x, int y, int z) { box(l, x, y, z, x, y + 15, z, s(Blocks.IRON_BARS)); box(l, x - 2, y + 16, z - 1, x + 2, y + 17, z - 1, s(Blocks.SEA_LANTERN)); box(l, x - 2, y + 16, z, x + 2, y + 17, z, s(Blocks.GRAY_CONCRETE)); for (int k = 4; k < 16; k += 5) l.setBlock(new BlockPos(x, y + k, z - 5), glow(12), 18); }

    // ------------------------------------------------------------------ the sea
    static void sea(ServerLevel l, int X, int Z, int r) {
        BlockState water = s(Blocks.WATER), dark = s(Blocks.BLACK_CONCRETE);
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) { var c = l.getChunk((X >> 4) + i, (Z >> 4) + j); var sec = c.getSection(c.getSectionIndex(-64)); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { sec.setBlockState(x, 0, z, dark, false); for (int y = 1; y < 4; y++) sec.setBlockState(x, y, z, water, false); } Heightmap.primeHeightmaps(c, EnumSet.of(Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.WORLD_SURFACE, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES)); c.markUnsaved(); }
    }

    /** Nothing at all under the clouds. */
    static void none(ServerLevel l, int X, int Z, int r) { BlockState air = s(Blocks.AIR); for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) { var c = l.getChunk((X >> 4) + i, (Z >> 4) + j); var sec = c.getSection(c.getSectionIndex(-64)); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 4; y++) sec.setBlockState(x, y, z, air, false); Heightmap.primeHeightmaps(c, EnumSet.of(Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.WORLD_SURFACE, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES)); c.markUnsaved(); } }

    // ------------------------------------------------------------------ the camp
    static void field(ServerLevel l, int X, int Z) {
        int G = -61; Top land = (x, z) -> hill(x, z, X, Z, 96, 40); BlockState[] soil = {s(Blocks.PODZOL), s(Blocks.DIRT), s(Blocks.MUD), s(Blocks.DIRT), s(Blocks.ROOTED_DIRT), s(Blocks.GRASS_BLOCK), s(Blocks.GRASS_BLOCK)};
        lay(l, X - 330, Z - 250, X + 330, Z + 250, G, land, (x, y, z, t) -> {
            int b = z - Z; if (t > G) return wild(x, y, z, t); double road = Math.abs(b + 1.5 * Math.sin(x / 40.0)); if (road < 5) return s(Math.abs(road - 2) < 0.9 ? h(x, z, 8) > 0.3 ? Blocks.MUD : Blocks.PACKED_MUD : h(x, z, 3) > 0.86 ? Blocks.ANDESITE : Blocks.GRAVEL);
            double n = noise(x, z, 13, 1) * 0.6 + noise(x, z, 5, 2) * 0.3 + h(x, z, 5) * 0.2; return soil[Math.min(soil.length - 1, (int) (n * 6.4))];
        });
        wood(l, X - 330, Z - 250, X + 330, Z + 250, X, Z, 100, land, 23);
        Random r = new Random(5); BlockState[] wall = {s(Blocks.STONE_BRICKS), s(Blocks.DEEPSLATE_TILES), s(Blocks.MUD_BRICKS), s(Blocks.BRICKS), s(Blocks.POLISHED_DEEPSLATE)};
        for (int i = 0; i < 24; i++) {
            int side = i % 2 == 0 ? 1 : -1, w = 8 + r.nextInt(8), d = 7 + r.nextInt(6), h = 4 + r.nextInt(5), a = X - 180 + i * 15 + r.nextInt(5), b = side > 0 ? Z + 17 + r.nextInt(22) : Z - 17 - r.nextInt(22) - d; BlockState k = wall[r.nextInt(wall.length)], roof = s(i % 3 == 0 ? Blocks.DARK_OAK_PLANKS : i % 3 == 1 ? Blocks.DEEPSLATE_TILES : Blocks.GREEN_TERRACOTTA);
            box(l, a, G + 1, b, a + w, G + h, b + d, k); box(l, a + 1, G + 1, b + 1, a + w - 1, G + h, b + d - 1, s(Blocks.AIR)); int face = side > 0 ? b : b + d; box(l, a + w / 2, G + 1, face, a + w / 2 + 1, G + 3, face, s(Blocks.AIR)); for (int q = 2; q < w - 1; q += 3) l.setBlock(new BlockPos(a + q, G + 3, face), s(r.nextInt(3) == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.GLASS), 18);
            for (int q = 0; q <= d / 2 + 1; q++) box(l, a - 1, G + h + 1 + q, b - 1 + q, a + w + 1, G + h + 1 + q, b + d + 1 - q, roof);
        }
        // nets, sandbags, masts, barrels
        for (int i = 0; i < 40; i++) { int a = X - 176 + r.nextInt(350), side = r.nextBoolean() ? 1 : -1, b = Z + side * (9 + r.nextInt(6)); switch (r.nextInt(4)) { case 0 -> box(l, a, G + 1, b, a + 3 + r.nextInt(3), G + 1, b, s(Blocks.PACKED_MUD)); case 1 -> { box(l, a, G + 1, b, a, G + 5, b, s(Blocks.STRIPPED_SPRUCE_LOG)); l.setBlock(new BlockPos(a, G + 6, b), s(Blocks.LANTERN), 18); } case 2 -> box(l, a, G + 1, b, a + 1, G + 2, b + 1, s(Blocks.BARREL)); default -> box(l, a, G + 1, b, a + 2, G + 2, b + 1, s(Blocks.GREEN_WOOL)); } }
    }
}
