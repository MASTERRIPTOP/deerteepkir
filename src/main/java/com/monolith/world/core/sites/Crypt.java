package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** What is cut into the rock: passages three wide and four high under a vault, winding stairs, long stairs and halls; and what lies and lives in them. y is always the first block of air over the floor. */
final class Crypt {
    private Crypt() { }
    /** A cell of a maze is so many blocks across, and its passages meet at {@code CELL * i + MID}. */
    static final int CELL = 8, MID = 3, HIGH = 4;
    static final short SOUL = B.b("soul_lantern[hanging=true]"), WEB = B.b("cobweb"), BONES = B.b("bone_block[axis=y]"), SPAWNER = B.b("spawner"), CANDLE = B.b("candle[candles=3,lit=true]"), CHISELED = B.b("chiseled_deepslate"), GILDED = B.b("gilded_blackstone"),
            CRACKED_DEEP = B.b("cracked_deepslate_bricks"), CRACKED_TILES = B.b("cracked_deepslate_tiles"), CRACKED_STONE = B.b("cracked_stone_bricks"), MOSSY_BRICKS = B.b("mossy_stone_bricks"), SCULK = B.b("sculk"), SOUL_FIRE = B.b("soul_campfire[lit=true]");
    static final short[] SKULLS = B.all("skeleton_skull[rotation=2]", "skeleton_skull[rotation=7]", "skeleton_skull[rotation=12]", "wither_skeleton_skull[rotation=5]");

    /** What a level is made of and what one meets there. Of numbers that say "one in so many" nought means never. */
    static final class Look {
        short[] wall, floor; String arch; short light = SOUL; int lights = 3, webs = 5, bones = 6;
        /** Chests in dead ends, of a hundred so many, and what is in them. */
        int chests = 60; String loot = "crypt";
        /** Cages that let creatures out: one crossing in so many, and which. */
        int cages; String[] beasts = {"minecraft:husk"};
        /** Men at their posts: one crossing in so many, how many at each. */
        int posts, squad = 4; String kit = "black", army = "";
        /** Cells of the maze where a hall or a stair is built afterwards, from i0, j0 to i1, j1: the maze leaves nothing in them that would be lost. */
        int[][] rooms = {};
        boolean room(int i, int j) { for (int[] r : rooms) if (i >= r[0] && j >= r[1] && i <= r[2] && j <= r[3]) return true; return false; }
        Look(short[] wall, short[] floor, String arch) { this.wall = wall; this.floor = floor; this.arch = arch; }
    }
    static Look stone() { return new Look(new short[]{P.STONE_BRICKS, P.STONE_BRICKS, MOSSY_BRICKS, CRACKED_STONE, P.COBBLE}, new short[]{P.COBBLE, P.MOSSY, P.GRAVEL, P.STONE_BRICKS}, "stone_brick_stairs[facing=%s,half=top]"); }
    static Look bones() { return new Look(new short[]{P.DEEP_BRICKS, P.DEEP_BRICKS, CRACKED_DEEP, BONES, P.DEEP_TILES}, new short[]{P.DEEP_TILES, B.b("cobbled_deepslate"), P.GRAVEL, P.DEEP_TILES}, "deepslate_brick_stairs[facing=%s,half=top]"); }
    static Look black() { return new Look(new short[]{P.BLACKSTONE, P.BLACKSTONE, P.DEEP_TILES, CRACKED_TILES, P.OBSIDIAN}, new short[]{P.POLISHED_DEEP, P.POLISHED_DEEP, P.DEEP_TILES, SCULK}, "polished_blackstone_stairs[facing=%s,half=top]"); }

    // ------------------------------------------------------------------ the maze
    /** All the passages of a maze whose first cell begins at u0, v0. */
    static void maze(Canvas c, Maze m, int u0, int v0, int y, Look k, int seed) {
        for (int j = 0; j < m.h; j++) for (int i = 0; i < m.w; i++) {
            int U = u0 + i * CELL, V = v0 + j * CELL; if (!c.near(U, V, U + CELL - 1, V + CELL - 1)) continue;
            int cu = U + MID, cv = V + MID, h = Nz.hash(i, j, seed) >>> 8, ways = m.ways(i, j);
            c.mix(U, y - 2, V, U + CELL - 1, y + HIGH + 1, V + CELL - 1, k.wall, seed); c.clear(cu - 1, y, cv - 1, cu + 1, y + HIGH - 1, cv + 1);
            for (int d = 0; d < 4; d++) if (m.open(i, j, d)) {
                int far = d == E || d == S ? CELL - 1 - MID : MID;
                for (int s = 2; s <= far; s++) rib(c, cu + du(d) * s, cv + dv(d) * s, y, d, k);
            }
            c.mix(U, y - 1, V, U + CELL - 1, y - 1, V + CELL - 1, k.floor, seed + 1);
            if (k.room(i, j)) continue;
            if (k.lights > 0 && h % k.lights == 0) c.set(cu, y + HIGH - 1, cv, k.light);
            if (k.webs > 0 && (h >> 3) % k.webs == 0) { c.set(cu - 1, y + HIGH - 1, cv + 1, WEB); if ((h & 1) == 0) c.set(cu + 1, y + HIGH - 1, cv - 1, WEB); }
            if (k.bones > 0 && (h >> 5) % k.bones == 0) c.set(cu + 1, y, cv - 1, (h & 2) == 0 ? BONES : SKULLS[(h >> 7) & 3]);
            if (ways == 1) {
                int d = m.out(i, j); if ((h >> 6) % 100 < k.chests) { c.set(cu, y, cv, c.f("chest[facing=%s,type=single]", d)); c.mark("loot", cu, y, cv).with("table", k.loot); } else if (k.cages > 0) cage(c, cu, y, cv, k, h);
            } else if (ways >= 3) {
                int q = h >> 4; if (k.cages > 0 && q % k.cages == 0) cage(c, cu + 1, y, cv + 1, k, h);
                else if (k.posts > 0 && (h >> 9) % k.posts == 0) c.mark("garrison", cu, y, cv).with("size", k.squad).with("radius", 16).with("hostile", 1).with("army", k.army).with("kit", k.kit).with("crew", 0);
            }
        }
    }
    private static void cage(Canvas c, int u, int y, int v, Look k, int h) { c.set(u, y, v, SPAWNER); c.mark("cage", u, y, v).with("id", k.beasts[(h >> 10) % k.beasts.length]); }
    /** One slice of a passage that runs to side d, its middle at u, v: three wide, and under the crown of the vault only one. */
    private static void rib(Canvas c, int u, int v, int y, int d, Look k) {
        int a = du(d) == 0 ? 1 : 0, b = 1 - a; c.clear(u - a, y, v - b, u + a, y + HIGH - 2, v + b); c.set(u, y + HIGH - 1, v, B.AIR);
        c.set(u - a, y + HIGH - 1, v - b, c.f(k.arch, a == 1 ? W : N)); c.set(u + a, y + HIGH - 1, v + b, c.f(k.arch, a == 1 ? E : S));
    }
    /** A straight passage from one point to another along u or along v, both ends included, with its own walls, a light every twelve blocks. */
    static void passage(Canvas c, int u0, int v0, int u1, int v1, int y, Look k, int seed) {
        boolean along = v0 == v1; int d = along ? E : S, a = along ? 0 : 2, b = along ? 2 : 0, lu = Math.min(u0, u1), hu = Math.max(u0, u1), lv = Math.min(v0, v1), hv = Math.max(v0, v1);
        if (!c.near(lu - 2, lv - 2, hu + 2, hv + 2)) return;
        c.mix(lu - a, y - 2, lv - b, hu + a, y + HIGH + 1, hv + b, k.wall, seed); c.mix(lu - a, y - 1, lv - b, hu + a, y - 1, hv + b, k.floor, seed + 1);
        for (int t = along ? lu : lv; t <= (along ? hu : hv); t++) { int u = along ? t : lu, v = along ? lv : t; if (!c.near(u - 1, v - 1, u + 1, v + 1)) continue; rib(c, u, v, y, d, k); if (Math.floorMod(t, 12) == 0) c.set(u, y + HIGH - 1, v, k.light); }
    }

    // ------------------------------------------------------------------ halls and stairs
    /** An empty hall: walls and a vault of the look round u0, v0 .. u1, v1, which are its corners inside. */
    static void hall(Canvas c, int u0, int v0, int u1, int v1, int y, int high, Look k, int seed) {
        if (!c.near(u0 - 1, v0 - 1, u1 + 1, v1 + 1)) return;
        for (int[] q : new int[][]{{u0 - 1, y - 2, v0 - 1, u1 + 1, y - 2, v1 + 1}, {u0 - 1, y + high, v0 - 1, u1 + 1, y + high + 1, v1 + 1}}) c.mix(q[0], q[1], q[2], q[3], q[4], q[5], k.wall, seed);
        c.mix(u0, y - 1, v0, u1, y - 1, v1, k.floor, seed + 1); c.clear(u0, y, v0, u1, y + high - 1, v1);
        for (int u = u0; u <= u1; u++) { c.set(u, y + high - 1, v0, c.f(k.arch, N)); c.set(u, y + high - 1, v1, c.f(k.arch, S)); } for (int v = v0 + 1; v < v1; v++) { c.set(u0, y + high - 1, v, c.f(k.arch, W)); c.set(u1, y + high - 1, v, c.f(k.arch, E)); }
    }
    /** The walls a hall that stands where the maze went keeps over the height of the passages: what the maze has cut through them stays open. */
    static void upper(Canvas c, int u0, int v0, int u1, int v1, int y0, int y1, Look k, int seed) {
        c.mix(u0 - 1, y0, v0 - 1, u1 + 1, y1, v0 - 1, k.wall, seed); c.mix(u0 - 1, y0, v1 + 1, u1 + 1, y1, v1 + 1, k.wall, seed); c.mix(u0 - 1, y0, v0, u0 - 1, y1, v1, k.wall, seed); c.mix(u1 + 1, y0, v0, u1 + 1, y1, v1, k.wall, seed);
    }
    private static final int[][] RING = {{-1, -1, E}, {0, -1, E}, {1, -1, S}, {1, 0, S}, {1, 1, W}, {0, 1, W}, {-1, 1, N}, {-1, 0, N}};
    /** Winding stairs round a pillar, from the floor of one level (low) up to that of another (high): three by three, a wall round them where they run through the rock. */
    static void winding(Canvas c, int u, int v, int low, int high, Look k, int seed) {
        if (!c.near(u - 2, v - 2, u + 2, v + 2)) return; int roof = low + HIGH;
        c.mix(u - 2, roof, v - 2, u + 2, high - 2, v + 2, k.wall, seed); c.clear(u - 1, low, v - 1, u + 1, high + HIGH - 1, v + 1); c.fill(u, low - 1, v, u, high - 1, v, CHISELED); c.set(u, high, v, k.light == SOUL ? B.b("soul_lantern[hanging=false]") : P.SEA_LANTERN);
        String st = k.arch.replace(",half=top", "");
        for (int s = 0; s < high - low; s++) {
            int[] at = RING[s & 7], was = RING[(s + 7) & 7]; int a = at[0] - was[0], b = at[1] - was[1], d = a > 0 ? E : a < 0 ? W : b > 0 ? S : N;
            c.set(u + at[0], low + s, v + at[1], c.f(st, d)); if (s > 0) c.set(u + at[0], low + s - 1, v + at[1], k.wall[0]);
        }
    }
    /**
     * A straight flight of stairs down to side d: its highest step at u, v lies level with the ground of height top - 1, and it goes down until the
     * floor of low is reached; as wide as a passage. Returns how many blocks it runs.
     */
    static int flight(Canvas c, int u, int v, int d, int top, int low, Look k, int seed, boolean roofed) {
        int n = top - low, a = du(d) == 0 ? 1 : 0, b = 1 - a; String st = k.arch.replace(",half=top", "");
        for (int s = 0; s < n; s++) {
            int x = u + du(d) * s, z = v + dv(d) * s, y = top - 1 - s; if (!c.near(x - 2, z - 2, x + 2, z + 2)) continue;
            c.mix(x - 2 * a, y - 1, z - 2 * b, x + 2 * a, y + (roofed || s > 5 ? HIGH + 1 : 0), z + 2 * b, k.wall, seed); c.clear(x - a, y + 1, z - b, x + a, y + HIGH, z + b);
            for (int t = -1; t <= 1; t++) c.set(x + a * t, y, z + b * t, c.f(st, back(d)));
            if (s % 6 == 5) c.set(x, y + HIGH, z, k.light);
        }
        return n;
    }
}
