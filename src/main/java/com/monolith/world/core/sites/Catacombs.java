package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/**
 * Catacombs: a ruined chapel among graves, a stair behind its altar, and under it three mazes one below the other. In the first smugglers have made
 * themselves at home; the second is left to the dead; and in the middle of the third, the black one, lies a hall with a shard of the Monolith in it,
 * held by men who do not leave. Every level has one way down, far from where one comes in.
 */
public class Catacombs extends Site {
    final int seed; private final Maze first, second, third;
    /** The mazes: thirteen cells each way, their first cell here; the floors of the three levels. */
    private static final int N13 = 13, U0 = -52, V0 = -56, L1 = -18, L2 = -28, L3 = -38, ANTE = -10;
    /** The cells of the stairs: into the first level, from it into the second, from there into the third. */
    private static final int[] S1 = {6, 5}, S2 = {1, 11}, S3 = {11, 1};

    public Catacombs(String id, String name, int x, int z, int land, int y) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.land = land; this.y = y; type = "catacombs"; war = FIELD; rank = 1; hostile = true; hu = hv = 60; seed = id.hashCode(); doors = new int[0][]; since = 2;
        pad(-17, -16, 17, 18, 0, 14, P.COARSE, P.DIRT);
        first = new Maze(N13, N13, seed, 12); second = new Maze(N13, N13, seed + 1, 8); third = new Maze(N13, N13, seed + 2, 5);
    }
    private static int cu(int i) { return U0 + i * Crypt.CELL + Crypt.MID; }
    private static int cv(int j) { return V0 + j * Crypt.CELL + Crypt.MID; }
    /** A room a whole cell wide about a winding stair. */
    private void landing(Canvas c, int[] s, int y, Crypt.Look k) { int u = U0 + s[0] * Crypt.CELL, v = V0 + s[1] * Crypt.CELL; c.clear(u, y, v, u + 6, y + Crypt.HIGH - 1, v + 6); }

    @Override protected void build(Canvas c) {
        chapel(c); graves(c);
        Crypt.Look a = Crypt.stone(), b = Crypt.bones(), d = Crypt.black();
        a.lights = 2; a.posts = 4; a.squad = 4; a.kit = ""; a.army = ""; a.chests = 55; a.loot = "crypt"; a.bones = 9; a.cages = 0;
        b.lights = 4; b.cages = 3; b.beasts = new String[]{"minecraft:husk", "minecraft:skeleton", "minecraft:stray", "minecraft:zombie"}; b.chests = 60; b.loot = "crypt"; b.webs = 3; b.bones = 3;
        d.lights = 5; d.cages = 4; d.beasts = new String[]{"minecraft:wither_skeleton", "minecraft:husk", "minecraft:cave_spider"}; d.posts = 5; d.squad = 5; d.chests = 75; d.loot = "crypt_deep"; d.webs = 4; d.bones = 4;
        a.rooms = new int[][]{cell(S1), cell(S2), {2, 2, 3, 3}, {9, 8, 10, 9}}; b.rooms = new int[][]{cell(S2), cell(S3), {5, 5, 7, 7}}; d.rooms = new int[][]{cell(S3), {4, 4, 8, 8}};
        // down from the chapel: a flight of stairs, the room of the guard, and the winding stair to the first level
        if (c.near(-7, -19, 5, 4)) {
            Crypt.hall(c, -5, -17, 3, -9, ANTE, 4, a, seed); c.mix(-6, ANTE - 1, -18, 4, ANTE + 4, -18, a.wall, seed); c.mix(-6, ANTE - 1, -8, 4, ANTE + 4, -8, a.wall, seed); c.mix(-6, ANTE - 1, -17, -6, ANTE + 4, -9, a.wall, seed); c.mix(4, ANTE - 1, -17, 4, ANTE + 4, -9, a.wall, seed);
            Crypt.flight(c, -1, 2, N, 1, ANTE, a, seed, false);
            c.set(-5, ANTE, -9, P.BARREL); c.set(-5, ANTE + 1, -9, P.BARREL); c.set(3, ANTE, -9, Crypt.CANDLE); c.set(-5, ANTE, -17, Crypt.CANDLE); c.set(3, ANTE, -17, Crypt.BONES);
        }
        // the hall of the shard is as high as the rock between two levels allows: it is made before the level above, whose floor closes it
        Crypt.maze(c, first, U0, V0, L1, a, seed); Crypt.maze(c, third, U0, V0, L3, d, seed + 2); shard(c, d); Crypt.maze(c, second, U0, V0, L2, b, seed + 1);
        landing(c, S1, L1, a); Crypt.winding(c, cu(S1[0]), cv(S1[1]), L1, ANTE, a, seed);
        landing(c, S2, L1, a); landing(c, S2, L2, b); Crypt.winding(c, cu(S2[0]), cv(S2[1]), L2, L1, b, seed);
        landing(c, S3, L2, b); landing(c, S3, L3, d); Crypt.winding(c, cu(S3[0]), cv(S3[1]), L3, L2, d, seed);
        stores(c, 2, 2, a); stores(c, 9, 8, a); ossuary(c, b);
    }

    private static int[] cell(int[] s) { return new int[]{s[0], s[1], s[0], s[1]}; }
    /** The corners inside of a room made of cells i0, j0 .. i1, j1. */
    private static int[] room(int i0, int j0, int i1, int j1) { return new int[]{U0 + i0 * Crypt.CELL + 1, V0 + j0 * Crypt.CELL + 1, U0 + (i1 + 1) * Crypt.CELL - 2, V0 + (j1 + 1) * Crypt.CELL - 2}; }
    /** Where the smugglers keep their goods: two cells by two. */
    private void stores(Canvas c, int i, int j, Crypt.Look k) {
        int[] q = room(i, j, i + 1, j + 1); if (!c.near(q[0] - 1, q[1] - 1, q[2] + 1, q[3] + 1)) return; Crypt.hall(c, q[0], q[1], q[2], q[3], L1, 4, k, seed);
        for (int u = q[0] + 1; u <= q[2] - 1; u += 4) { c.set(u, L1, q[1], P.BARREL); if ((u & 4) == 0) c.set(u, L1 + 1, q[1], P.BARREL); c.set(u, L1, q[3], P.DRUM_RUST); }
        int m = (q[0] + q[2]) / 2, w = (q[1] + q[3]) / 2; c.set(m - 1, L1, w, c.f(P.CRATE_WEAPON, S)); c.mark("loot", m - 1, L1, w).with("table", "weapons"); c.set(m + 1, L1, w, c.f(P.CRATE_AMMO, S)); c.mark("loot", m + 1, L1, w).with("table", "ammo"); c.set(m, L1, w - 1, c.f(P.CRATE_MED, S)); c.mark("loot", m, L1, w - 1).with("table", "med");
        c.set(m, L1 + 3, w, Crypt.SOUL); c.mark("garrison", m, L1, w + 2).with("size", 6).with("radius", 18).with("hostile", 1).with("army", "").with("kit", "").with("crew", 0);
    }
    /** The bone house in the middle of the second level: walls of bones, cages, a chest under a skull. */
    private void ossuary(Canvas c, Crypt.Look k) {
        int[] q = room(5, 5, 7, 7); if (!c.near(q[0] - 1, q[1] - 1, q[2] + 1, q[3] + 1)) return; Crypt.hall(c, q[0], q[1], q[2], q[3], L2, 6, k, seed); Crypt.upper(c, q[0], q[1], q[2], q[3], L2 + 4, L2 + 5, k, seed);
        for (int u = q[0] + 4; u <= q[2] - 4; u += 6) for (int v = q[1] + 4; v <= q[3] - 4; v += 6) { c.fill(u, L2, v, u, L2 + 5, v, Crypt.BONES); c.set(u + 1, L2, v, Crypt.SKULLS[(u + v) & 3]); }
        int m = (q[0] + q[2]) / 2, w = (q[1] + q[3]) / 2; c.fill(m - 1, L2, w - 1, m + 1, L2, w + 1, Crypt.CHISELED); for (int s = -1; s <= 1; s += 2) { c.set(m + s, L2 + 1, w, c.f("chest[facing=%s,type=single]", s < 0 ? W : E)); c.mark("loot", m + s, L2 + 1, w).with("table", "crypt"); }
        c.set(m, L2 + 1, w, Crypt.SOUL_FIRE); for (int[] e : new int[][]{{q[0] + 1, q[1] + 1}, {q[2] - 1, q[1] + 1}, {q[0] + 1, q[3] - 1}, {q[2] - 1, q[3] - 1}}) { c.set(e[0], L2, e[1], Crypt.SPAWNER); c.mark("cage", e[0], L2, e[1]).with("id", (e[0] + e[1] & 1) == 0 ? "minecraft:skeleton" : "minecraft:husk"); }
    }
    /** The hall of the shard: the middle of the third level, eight high, with pillars, tombs, and the shard itself. */
    private void shard(Canvas c, Crypt.Look k) {
        int[] q = room(4, 4, 8, 8); if (!c.near(q[0] - 1, q[1] - 1, q[2] + 1, q[3] + 1)) return; int y = L3, high = 8; Crypt.hall(c, q[0], q[1], q[2], q[3], y, high, k, seed); Crypt.upper(c, q[0], q[1], q[2], q[3], y + 4, y + high - 1, k, seed);
        int m = (q[0] + q[2]) / 2, w = (q[1] + q[3]) / 2;
        for (int u = q[0] + 5; u <= q[2] - 5; u += 9) for (int v = q[1] + 5; v <= q[3] - 5; v += 9) { if (Math.abs(u - m) < 6 && Math.abs(v - w) < 6) continue; c.fill(u, y, v, u + 1, y + high - 1, v + 1, P.BLACKSTONE); c.set(u, y + 4, v - 1, c.f("soul_wall_torch[facing=%s]", N)); c.set(u + 1, y + 4, v + 2, c.f("soul_wall_torch[facing=%s]", S)); }
        // the shard on its steps: a leaning slab that still glows
        c.fill(m - 4, y, w - 4, m + 4, y, w + 4, P.POLISHED_DEEP); c.fill(m - 3, y + 1, w - 3, m + 3, y + 1, w + 3, P.BLACKSTONE); c.fill(m - 1, y + 2, w, m + 1, y + 6, w, P.OBSIDIAN); c.fill(m, y + 3, w, m, y + 5, w, P.CRYING); c.set(m + 1, y + 6, w, B.AIR); c.set(m, y + 2, w - 1, Crypt.SOUL_FIRE); c.set(m, y + 2, w + 1, Crypt.SOUL_FIRE);
        for (int s = 0; s < 4; s++) { int u = m + du(s) * 3, v = w + dv(s) * 3; c.set(u, y + 2, v, c.f("chest[facing=%s,type=single]", s)); c.mark("loot", u, y + 2, v).with("table", "crypt_deep"); }
        // tombs along the walls
        for (int u = q[0] + 4; u <= q[2] - 6; u += 7) for (int v : new int[]{q[1] + 2, q[3] - 3}) { c.fill(u, y, v, u + 2, y, v + 1, P.DEEP_BRICKS); c.fill(u, y + 1, v, u + 2, y + 1, v + 1, B.b("polished_deepslate_slab[type=bottom]")); }
        c.mark("garrison", m, y, w + 7).with("size", 12).with("radius", 24).with("hostile", 1).with("army", "mono").with("kit", "black").with("crew", 0);
    }

    /** What is left of a chapel: broken walls, half a roof beam, an altar, and the stair that goes down before it. */
    private void chapel(Canvas c) {
        if (!c.near(-9, -14, 8, 7)) return; short[] st = {P.STONE_BRICKS, Crypt.MOSSY_BRICKS, Crypt.CRACKED_STONE, P.COBBLE, P.MOSSY};
        c.mix(-8, 0, -13, 6, 0, 5, st, seed + 3); c.mix(-8, -1, -13, 6, -1, 5, new short[]{P.COBBLE}, seed);
        for (int u = -8; u <= 6; u++) for (int v = -13; v <= 5; v++) {
            boolean wall = u == -8 || u == 6 || v == -13 || v == 5; if (!wall) continue; if (v == 5 && u >= -3 && u <= 1) continue;                                                    // the door
            boolean pillar = (u == -8 || u == 6) && (v + 13) % 6 == 0 || (v == -13 || v == 5) && (u == -8 || u == 6 || u == -4 || u == 2); int h = pillar ? 7 + (Nz.hash(u, v, seed) >>> 8) % 3 : 2 + (Nz.hash(u, v, seed) >>> 8) % 5; if (v == -13) h += 3;
            boolean window = !pillar && ((u == -8 || u == 6) && Math.floorMod(v + 13, 6) == 3 || v == -13 && u == -1);
            for (int y = 1; y <= h; y++) if (!window || y < 2 || y > 4) c.set(u, y, v, st[(Nz.hash(u, y, v, seed) >>> 8) % st.length]);
        }
        c.fill(-7, 8, -7, 5, 8, -7, P.DARK_LOG); c.set(-1, 7, -7, B.b("iron_chain[axis=y]")); c.set(-1, 6, -7, Crypt.SOUL);
        c.fill(-3, 1, -11, 1, 1, -11, P.POLISHED_DEEP); c.set(-3, 2, -11, Crypt.CANDLE); c.set(1, 2, -11, Crypt.CANDLE); c.set(-1, 2, -11, Crypt.SKULLS[1]);
        for (int v = -4; v <= 2; v += 3) { c.fill(-6, 1, v, -4, 1, v, c.f("dark_oak_stairs[facing=%s]", S)); if (v != -1) c.fill(2, 1, v, 4, 1, v, c.f("dark_oak_stairs[facing=%s]", S)); }
        c.fill(-3, 1, 3, -3, 1, -8, B.b("stone_brick_wall")); c.fill(1, 1, 3, 1, 1, -8, B.b("stone_brick_wall")); c.clear(-2, 1, 3, 0, 3, 3);
    }
    private void graves(Canvas c) {
        if (!c.near(-17, -16, 17, 18)) return; Kit.fenceBox(c, -16, -15, 16, 17, 0, 2, P.IRON_BARS, P.DEEP_BRICKS); c.clear(-3, 1, 17, 1, 4, 17); c.fill(-3, 1, 17, -3, 4, 17, P.DEEP_BRICKS); c.fill(1, 1, 17, 1, 4, 17, P.DEEP_BRICKS); c.fill(-3, 5, 17, 1, 5, 17, P.DEEP_TILES); c.set(-1, 4, 17, Crypt.SOUL);
        c.fill(-2, 0, 6, 0, 0, 18, P.GRAVEL);
        for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 10; k++) {
            int u = side < 0 ? -11 - k % 2 * 3 : 9 + k % 2 * 4, v = -12 + k / 2 * 6, h = Nz.hash(u, v, seed) >>> 8; if (h % 6 == 0) continue;
            c.fill(u, 0, v + 1, u, 0, v + 2, P.PATH); c.set(u, 1, v, h % 3 == 0 ? B.b("mossy_stone_brick_wall") : B.b("stone_brick_wall")); if (h % 3 != 1) c.set(u, 2, v, B.b("stone_brick_slab[type=bottom]")); if (h % 4 == 0) c.set(u, 1, v + 2, P.DEAD_BUSH);
        }
        Kit.lamp(c, -14, 15, 0, 4); Kit.lamp(c, 14, 15, 0, 4); c.mark("garrison", 6, 1, 11).with("size", 5).with("radius", 26).with("hostile", 1).with("army", "").with("kit", "").with("crew", 0);
    }
}
