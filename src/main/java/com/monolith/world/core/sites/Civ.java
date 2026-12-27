package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** How the peoples of the world build: every land has its own houses, its own roofs and its own flag. */
public final class Civ {
    private Civ() { }

    /** A small house of the land. */
    public static Kit.Style house(int land, int seed) {
        int k = Nz.hash(seed, land, 5) >>> 8;
        Kit.Style s = new Kit.Style().win(2, 3, P.PANE).door(Kit.DOOR);
        switch (land) {
            case Geo.RU -> s.wall(k % 3 == 0 ? P.BIRCH : P.SPRUCE, P.STRIPPED_SPRUCE).corner(P.SPRUCE_LOG).roof(1, P.DARK_OAK, k % 2 == 0 ? "dark_oak_stairs[facing=%s]" : "spruce_stairs[facing=%s]").door(Kit.SPRUCE_DOOR);
            case Geo.UA -> s.wall(k % 2 == 0 ? P.WHITE : P.CALCITE, P.TERRA_LBLUE).roof(1, P.HAY, k % 3 == 0 ? "red_nether_brick_stairs[facing=%s]" : "sandstone_stairs[facing=%s]").base(P.TERRA_LBLUE);
            case Geo.DE -> s.wall(P.TERRA_WHITE, P.DARK_OAK).corner(P.DARK_LOG).roof(1, P.RED_NETHER, k % 2 == 0 ? "red_nether_brick_stairs[facing=%s]" : "brick_stairs[facing=%s]").door(Kit.DARK_DOOR);
            case Geo.GB -> s.wall(k % 2 == 0 ? P.BRICKS : P.STONE_BRICKS, P.STONE_BRICKS).roof(1, P.DEEP_TILES, "deepslate_tile_stairs[facing=%s]").door(Kit.DARK_DOOR);
            case Geo.FR -> s.wall(k % 2 == 0 ? P.SANDSTONE_S : P.CALCITE, P.SMOOTH).roof(1, P.DARK_PRISMARINE, k % 2 == 0 ? "dark_prismarine_stairs[facing=%s]" : "deepslate_tile_stairs[facing=%s]");
            case Geo.US -> s.wall(k % 3 == 0 ? P.BIRCH : k % 3 == 1 ? P.WHITE : P.TERRA_LBLUE, P.QUARTZ).roof(1, P.GRAY, "polished_deepslate_stairs[facing=%s]");
            case Geo.CN -> s.wall(k % 2 == 0 ? P.TERRA_RED : P.TERRA_WHITE, P.DARK_OAK).corner(P.DARK_LOG).roof(1, P.DARK_PRISMARINE, "dark_prismarine_stairs[facing=%s]").door(Kit.DARK_DOOR);
            case Geo.IL, Geo.WASTE -> s.wall(k % 2 == 0 ? P.SANDSTONE_S : P.TERRA_WHITE, P.SANDSTONE_CUT).roof(3, P.SANDSTONE_CUT, null).trim(P.SANDSTONE_CUT);
            case Geo.TROPIC -> s.wall(P.BIRCH, P.OAK).roof(1, P.HAY, "jungle_stairs[facing=%s]");
            case Geo.ARCTIC -> s.wall(P.SPRUCE, P.DARK_OAK).roof(1, P.DARK_OAK, "spruce_stairs[facing=%s]").door(Kit.SPRUCE_DOOR);
            default -> s.wall(k % 2 == 0 ? P.BRICKS : P.WHITE, P.SMOOTH).roof(1, P.DEEP_TILES, "deepslate_tile_stairs[facing=%s]");
        }
        return s;
    }
    /** A big house of several floors. */
    public static Kit.Style block(int land, int seed) {
        int k = Nz.hash(seed, land, 6) >>> 8;
        Kit.Style s = new Kit.Style().win(2, 3, P.PANE).door(Kit.DOOR).inside(P.SMOOTH, P.SEA_LANTERN, "stone_brick_stairs[facing=%s]"); s.roof = P.SMOOTH; s.trim = P.SMOOTH;
        switch (land) {
            case Geo.RU -> { s.wall(k % 3 == 0 ? P.WHITE : P.LGRAY, k % 2 == 0 ? P.WHITE : P.TERRA_CYAN); s.balcony = true; }
            case Geo.UA -> { s.wall(k % 2 == 0 ? P.WHITE : P.TERRA_YELLOW, P.TERRA_LBLUE); s.balcony = true; }
            case Geo.DE -> s.wall(k % 2 == 0 ? P.BRICKS : P.TERRA_WHITE, P.SMOOTH);
            case Geo.GB -> s.wall(k % 2 == 0 ? P.BRICKS : P.STONE_BRICKS, P.QUARTZ);
            case Geo.FR -> s.wall(k % 2 == 0 ? P.CALCITE : P.SANDSTONE_S, P.SMOOTH).win(2, 2, P.PANE);
            case Geo.US -> s.wall(k % 2 == 0 ? P.LGRAY : P.BRICKS, P.QUARTZ).win(3, k % 2 == 0 ? 1 : 2, k % 2 == 0 ? P.GLASS_CYAN : P.PANE);
            case Geo.CN -> s.wall(k % 2 == 0 ? P.TERRA_WHITE : P.TERRA_RED, P.TERRA_RED);
            case Geo.IL, Geo.WASTE -> s.wall(k % 2 == 0 ? P.SANDSTONE_S : P.WHITE, P.SANDSTONE_CUT);
            default -> s.wall(k % 2 == 0 ? P.LGRAY : P.WHITE, P.SMOOTH).win(3, 2, P.GLASS_CYAN);
        }
        return s;
    }
    /** The colours of the flag from the top down. */
    public static short[] flag(int land) {
        return switch (land) {
            case Geo.RU -> new short[]{P.WHITE, P.BLUE, P.RED}; case Geo.UA -> new short[]{P.BLUE, P.BLUE, P.YELLOW_C}; case Geo.DE -> new short[]{P.BLACK, P.RED, P.YELLOW_C}; case Geo.GB -> new short[]{P.BLUE, P.RED, P.WHITE};
            case Geo.FR -> new short[]{P.BLUE, P.WHITE, P.RED}; case Geo.US -> new short[]{P.RED, P.WHITE, P.BLUE}; case Geo.CN -> new short[]{P.RED, P.YELLOW_C, P.RED}; case Geo.IL -> new short[]{P.WHITE, P.BLUE, P.WHITE};
            default -> new short[]{P.WHITE, P.GREEN, P.WHITE};
        };
    }
    public static int treeOf(int land) { return land == Geo.RU ? 1 : land == Geo.ARCTIC ? 2 : land == Geo.CN ? 4 : land == Geo.IL || land == Geo.WASTE || land == Geo.TROPIC ? 3 : 0; }
    public static String army(int land) { return land >= Geo.RU && land <= Geo.IL ? Geo.LAND[land] : ""; }

    /** A paved street with kerbs along u or v, lamps on both sides. */
    public static void street(Canvas c, int u0, int v0, int u1, int v1, boolean lamps) {
        if (u0 > u1) { int t = u0; u0 = u1; u1 = t; } if (v0 > v1) { int t = v0; v0 = v1; v1 = t; }
        if (!c.touches(u0 - 2, v0 - 2, u1 + 2, v1 + 2)) return;
        boolean alongU = u1 - u0 >= v1 - v0;
        if (alongU) { c.fill(u0, 0, v0 - 1, u1, 0, v1 + 1, P.SMOOTH); Kit.street(c, u0, v0, u1, v1, 0, v1 - v0 >= 6); if (lamps) for (int u = u0 + 10; u < u1 - 4; u += 26) { Kit.lamp(c, u, v0 - 1, 0, 5); Kit.lamp(c, u + 13, v1 + 1, 0, 5); } }
        else { c.fill(u0 - 1, 0, v0, u1 + 1, 0, v1, P.SMOOTH); Kit.street(c, u0, v0, u1, v1, 0, u1 - u0 >= 6); if (lamps) for (int v = v0 + 10; v < v1 - 4; v += 26) { Kit.lamp(c, u0 - 1, v, 0, 5); Kit.lamp(c, u1 + 1, v + 13, 0, 5); } }
    }
    /** A round basin with a jet of water in the middle of a square. */
    public static void fountain(Canvas c, int u, int v, int r) {
        if (!c.touches(u - r - 1, v - r - 1, u + r + 1, v + r + 1)) return;
        c.disc(u, v, 0, 0, r + 1, P.STONE_BRICKS); c.ring(u, v, 1, 1, r + 1, r, P.STONE_BRICKS); c.disc(u, v, 1, 1, r - 0.6, P.WATER); c.fill(u, 1, v, u, 3, v, P.QUARTZ); c.set(u, 4, v, P.WATER); c.set(u, 0, v, P.SEA_LANTERN);
    }
    /** A stall under a striped awning. */
    public static void stall(Canvas c, int u, int v, int seed) {
        if (!c.touches(u - 2, v - 2, u + 2, v + 2)) return; short a = (seed & 1) == 0 ? P.WOOL_RED : P.WOOL_BLUE;
        for (int[] q : new int[][]{{-2, -1}, {2, -1}, {-2, 1}, {2, 1}}) c.fill(u + q[0], 1, v + q[1], u + q[0], 3, v + q[1], P.OAK_FENCE);
        for (int i = -2; i <= 2; i++) for (int j = -1; j <= 1; j++) c.set(u + i, 4, v + j, (i & 1) == 0 ? a : P.WOOL_WHITE);
        c.fill(u - 1, 1, v, u + 1, 1, v, P.BARREL); c.set(u, 2, v, (seed & 2) == 0 ? P.HAY : P.COMPOSTER);
    }
    /** A garden: grass, a tree or two, flowers, a low fence. */
    public static void garden(Canvas c, int u0, int v0, int u1, int v1, int land, int seed) {
        if (!c.touches(u0, v0, u1, v1)) return;
        for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) { float r = Nz.rnd(u, v, seed); if (r < 0.05f) c.put(u, 1, v, r < 0.02f ? P.POPPY : r < 0.035f ? P.DANDELION : P.CORNFLOWER); else if (r < 0.16f) c.put(u, 1, v, P.SHORT_GRASS); }
        int n = Math.max(1, (u1 - u0) * (v1 - v0) / 90); for (int i = 0; i < n; i++) { int u = u0 + 2 + (Nz.hash(i, seed, 3) >>> 8) % Math.max(1, u1 - u0 - 3), v = v0 + 2 + (Nz.hash(i, seed, 4) >>> 8) % Math.max(1, v1 - v0 - 3); Kit.tree(c, u, v, 0, treeOf(land), seed + i); }
    }
    /** A field of one crop with furrows of water. */
    public static void field(Canvas c, int u0, int v0, int u1, int v1, int crop) {
        if (u0 > u1) { int t = u0; u0 = u1; u1 = t; } if (v0 > v1) { int t = v0; v0 = v1; v1 = t; }
        if (!c.touches(u0, v0, u1, v1)) return;
        short top = crop == 0 ? P.WHEAT : crop == 1 ? P.CARROTS : crop == 2 ? P.POTATOES : crop == 3 ? P.BEETS : crop == 4 ? P.WHEAT_YOUNG : 0;
        for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
            if (Math.floorMod(u - u0, 9) == 4) { c.set(u, 0, v, P.WATER); continue; }
            if (crop == 5) { c.set(u, 0, v, P.GRASS); if (Math.floorMod(u + v * 3, 2) == 0) { c.set(u, 1, v, P.SUN_LO); c.set(u, 2, v, P.SUN_UP); } }
            else if (crop == 6) { c.set(u, 0, v, P.GRASS); if (Math.floorMod(u, 6) == 1 && Math.floorMod(v, 6) == 1) c.set(u, 1, v, P.HAY); }
            else { c.set(u, 0, v, P.FARMLAND); c.set(u, 1, v, top); }
        }
    }
}
