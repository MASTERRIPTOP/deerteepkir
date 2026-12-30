package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** More things a base is made of, since the map 1.5.0: quarters, a mess, a staff, garages, stores for shells, trenches, dug-in tanks, what is left of machines and of houses. */
public final class Base {
    private Base() { }
    static final String BED = "%s_bed[facing=%%s,part=%s,occupied=false]";

    // ------------------------------------------------------------------ how houses look
    static Kit.Style brick() { return new Kit.Style().wall(P.BRICKS, P.CONC).win(2, 3, P.PANE).inside(P.SPRUCE, P.SEA_LANTERN, P.CONC_STAIRS).trim(P.CONC).roof(1, P.DEEP_TILES, "deepslate_tile_stairs[facing=%s]"); }
    static Kit.Style panel() { Kit.Style s = new Kit.Style().wall(P.LGRAY, P.CONC).win(2, 3, P.PANE_BLUE).inside(P.SMOOTH, P.SEA_LANTERN, P.CONC_STAIRS).trim(P.CONC); s.roof = P.PLATE; s.balcony = true; return s; }
    static Kit.Style sand() { return new Kit.Style().wall(P.SANDC, P.SANDSTONE_CUT).win(1, 3, P.PANE).inside(P.SMOOTH, P.SEA_LANTERN, P.CONC_STAIRS).trim(P.SANDC); }
    static Kit.Style log() { return new Kit.Style().wall(P.STRIPPED_SPRUCE, P.SPRUCE).win(1, 3, P.PANE).inside(P.SPRUCE, P.LANTERN_HANG, "spruce_stairs[facing=%s]").corner(P.SPRUCE_LOG).roof(1, P.SPRUCE, "spruce_stairs[facing=%s]"); }
    static Kit.Style white() { Kit.Style s = new Kit.Style().wall(P.WHITE, P.LGRAY).win(2, 3, P.PANE_BLUE).inside(P.QUARTZ, P.SEA_LANTERN, P.CONC_STAIRS).trim(P.LGRAY); s.roof = P.PLATE; s.furnished = false; return s; }
    /** What people of this land build their quarters of. */
    static Kit.Style home(int land) { return land == Geo.WASTE || land == Geo.IL ? sand() : land == Geo.RU || land == Geo.ARCTIC || land == Geo.UA ? panel() : brick(); }
    static boolean dry(int land) { return land == Geo.WASTE || land == Geo.IL; }
    /** Whose shells lie in the stores of a land. */
    static String rounds(int land) { String a = Civ.army(land); return "rounds" + (a.isEmpty() ? "" : "_" + a); }

    private static void loot(Canvas c, int u, int y, int v, String box, int facing, String table) { c.set(u, y, v, c.f(box, facing)); c.mark("loot", u, y, v).with("table", table); }
    static Mark men(Canvas c, int u, int y, int v, int size, int radius) { return c.mark("garrison", u, y, v).with("size", size).with("radius", radius).with("hostile", 1).with("army", "").with("kit", "black"); }
    static void machine(Canvas c, int u, int y, int v, String id, int facing, String group) { c.mark("vehicle", u, y, v).with("id", id).with("yaw", c.yaw(facing)).with("group", group); }
    static void bed(Canvas c, int u, int y, int v, int d, String colour) { c.set(u, y, v, c.f(BED.formatted(colour, "foot"), d)); c.set(u + du(d), y, v + dv(d), c.f(BED.formatted(colour, "head"), d)); }

    // ------------------------------------------------------------------ houses with something in them
    /** Quarters: beds along both long walls on every floor, a stove, a locker with somebody's things. */
    static int barracks(Canvas c, int u0, int v0, int u1, int v1, int floors, Kit.Style st, int seed, int door) {
        st.furnished = false; int top = Kit.house(c, u0, v0, u1, v1, 0, floors, st, seed, door); if (!c.near(u0, v0, u1, v1)) return top; boolean alongU = u1 - u0 >= v1 - v0;
        for (int k = 0; k < floors; k++) { int y = k * st.fh + 1;
            if (alongU) for (int u = u0 + 5; u <= u1 - 3; u += 2) { if (Math.abs(u - (u0 + u1) / 2) < 2) continue; bed(c, u, y, v1 - 2, S, (u & 4) == 0 ? "green" : "gray"); if (u > u0 + 8 && door != N || u > u0 + 12) bed(c, u, y, v0 + 2, N, "green"); }
            else for (int v = v0 + 11; v <= v1 - 3; v += 2) { if (Math.abs(v - (v0 + v1) / 2) < 2) continue; bed(c, u1 - 2, y, v, E, "green"); bed(c, u0 + 2, y, v, W, (v & 4) == 0 ? "green" : "gray"); } }
        loot(c, u1 - 1, 1, v0 + 1, "chest[facing=%s,type=single]", W, "common"); return top;
    }
    /** Where they eat: rows of tables, a counter, stores behind it. */
    static void mess(Canvas c, int u0, int v0, int u1, int v1, Kit.Style st, int seed, int door) {
        st.furnished = false; st.fh = 5; st.roofKind = st.roofKind == 0 ? 3 : st.roofKind; Kit.house(c, u0, v0, u1, v1, 0, 1, st, seed, door); if (!c.near(u0, v0, u1, v1)) return; int cu = u1 - 5;
        for (int v = v0 + 1; v < v1; v++) if (v != v0 + 2) c.set(cu, 1, v, P.SMOOTH); c.set(cu + 1, 1, v1 - 1, P.FURNACE); c.set(u1 - 1, 1, v1 - 1, P.CAULDRON); loot(c, u1 - 1, 1, v0 + 3, P.CRATE_FOOD, W, "food"); loot(c, u1 - 1, 1, v0 + 5, P.CRATE_FOOD, W, "food");
        for (int v = v0 + 3; v <= v1 - 3; v += 4) for (int u = u0 + 3; u <= cu - 3; u++) { if (Math.abs(u - (u0 + u1) / 2) < 2 && (door == N || door == S)) continue; c.set(u, 1, v, P.SPRUCE_FENCE); c.set(u, 2, v, B.b("spruce_pressure_plate[powered=false]")); c.set(u, 1, v - 1, c.f("spruce_stairs[facing=%s]", N)); c.set(u, 1, v + 1, c.f("spruce_stairs[facing=%s]", S)); }
    }
    /** White walls, a red cross on the roof and over the door, beds and what heals. */
    static void hospital(Canvas c, int u0, int v0, int u1, int v1, int floors, int seed, int door) {
        int top = Kit.house(c, u0, v0, u1, v1, 0, floors, white(), seed, door); if (!c.near(u0, v0, u1, v1)) return; int mu = (u0 + u1) / 2, mv = (v0 + v1) / 2; c.fill(mu - 4, top, mv - 4, mu + 4, top, mv + 4, P.WHITE); c.fill(mu - 3, top, mv - 1, mu + 3, top, mv + 1, P.RED); c.fill(mu - 1, top, mv - 3, mu + 1, top, mv + 3, P.RED);
        int f = door == N ? v0 - 1 : v1 + 1; c.fill(mu + 4, 3, f, mu + 6, 3, f, P.RED); c.fill(mu + 5, 2, f, mu + 5, 4, f, P.RED);
        for (int k = 0; k < floors; k++) for (int u = u0 + 6; u <= u1 - 3; u += 3) { if (Math.abs(u - mu) < 2) continue; bed(c, u, k * 4 + 1, v1 - 2, S, "white"); if (u > u0 + 9) bed(c, u, k * 4 + 1, v0 + 2, N, "white"); }
        loot(c, u1 - 1, 1, mv, P.CRATE_MED, W, "med"); loot(c, u1 - 1, 1, mv + 2, P.CRATE_MED, W, "med"); if (floors > 1) loot(c, u1 - 1, 5, mv, P.CRATE_MED, W, "med");
    }
    /** The staff: maps, radios, screens on the wall, aerials on the roof and a flag before the door. */
    static void staff(Canvas c, int u0, int v0, int u1, int v1, int floors, Kit.Style st, int seed, int door, short[] flag) {
        st.furnished = false; int top = Kit.house(c, u0, v0, u1, v1, 0, floors, st, seed, door); if (!c.near(u0 - 6, v0 - 6, u1 + 6, v1 + 6)) return;
        for (int k = 0; k < floors; k++) { int y = k * st.fh + 1; for (int u = u0 + 6; u <= u1 - 2; u += 2) c.set(u, y, v0 + 1, c.f(u % 4 == 0 ? P.DESK : k == 0 ? P.RADIO : P.RACK, S)); c.set((u0 + u1) / 2 + 2, y, (v0 + v1) / 2, c.f(P.MAP_TABLE, N)); c.set((u0 + u1) / 2 + 3, y, (v0 + v1) / 2, c.f(P.MAP_TABLE, N)); c.set(u1 - 1, y + 1, (v0 + v1) / 2, c.f(P.TV, W)); }
        loot(c, u1 - 1, (floors - 1) * st.fh + 1, v1 - 1, "chest[facing=%s,type=single]", W, "command"); Kit.mast(c, u1 - 3, v0 + 3, top, 12); c.ball(u0 + 4, top + 2, v1 - 3, 2, 0.9, true, P.WHITE); c.fill(u0 + 4, top + 1, v1 - 3, u0 + 4, top + 1, v1 - 3, P.IRON);
        if (flag != null) Kit.flag(c, (u0 + u1) / 2 + 5, door == N ? v0 - 5 : v1 + 5, 0, 9, flag[0], flag[1], flag[2]);
    }
    /** So many boxes side by side for machines, their mouths to one side; a door here and there is down. ids: what stands in them, "" nothing. */
    static void garages(Canvas c, int u, int v, int mouth, String... ids) {
        int n = ids.length, W0 = 9, D = 13; boolean alongU = mouth == N || mouth == S; int u1 = alongU ? u + n * W0 : u + D, v1 = alongU ? v + D : v + n * W0; if (!c.near(u - 1, v - 1, u1 + 1, v1 + 1)) return;
        c.fill(u, 0, v, u1, 0, v1, P.PLATE); c.clear(u, 1, v, u1, 6, v1); c.fill(u, 6, v, u1, 6, v1, P.PLATE); c.walls(u, 1, v, u1, 6, v1, P.CONC); c.walls(u, 7, v, u1, 7, v1, P.OLIVE); c.walls(u, 6, v, u1, 6, v1, P.OLIVE);
        for (int i = 0; i < n; i++) {
            int a = (alongU ? u : v) + i * W0; if (i > 0) { if (alongU) c.fill(a, 1, v, a, 5, v1, P.CONC); else c.fill(u, 1, a, u1, 5, a, P.CONC); } int m = a + W0 / 2; int f = mouth == N ? v : mouth == S ? v1 : mouth == Canvas.W ? u : u1; boolean shut = ids[i].equals("-");
            for (int k = a + 1; k < a + W0; k++) for (int y = 1; y <= 5; y++) { short b = shut ? y % 2 == 0 ? P.STEEL_PLATES : P.STEEL : y == 5 ? P.HAZARD : B.AIR; if (alongU) c.set(k, y, f, b); else c.set(f, y, k, b); }
            if (alongU) c.set(m, 5, (v + v1) / 2, P.SEA_LANTERN); else c.set((u + u1) / 2, 5, m, P.SEA_LANTERN); if (shut || ids[i].isEmpty()) continue; if (alongU) machine(c, m, 1, (v + v1) / 2, ids[i], mouth, "armor"); else machine(c, (u + u1) / 2, 1, m, ids[i], mouth, "armor");
        }
    }
    /** A roof on posts over two pumps, and the tanks behind it. */
    static void fuel(Canvas c, int u, int v) {
        if (!c.near(u - 9, v - 7, u + 9, v + 12)) return; c.fill(u - 8, 0, v - 6, u + 8, 0, v + 4, P.ASPHALT); for (int[] q : new int[][]{{-7, -5}, {7, -5}, {-7, 3}, {7, 3}}) c.fill(u + q[0], 1, v + q[1], u + q[0], 5, v + q[1], P.IRON); c.fill(u - 8, 6, v - 6, u + 8, 6, v + 4, P.REDWHITE); c.fill(u - 7, 6, v - 5, u + 7, 6, v + 3, P.WHITE); c.set(u - 3, 5, v, P.SEA_LANTERN); c.set(u + 3, 5, v, P.SEA_LANTERN); c.set(u - 3, 6, v, P.WHITE);
        for (int k = -3; k <= 3; k += 6) { c.fill(u + k, 1, v - 1, u + k, 2, v - 1, P.DRUM_RED); c.set(u + k, 3, v - 1, P.HOPPER); }
        for (int k = 0; k < 2; k++) for (int x = -6; x <= 6; x++) for (int y = 0; y < 3; y++) for (int z = 0; z < 3; z++) if (y != 1 || z != 1 || Math.abs(x) == 6) c.set(u + x, 1 + y, v + 6 + k * 4 - 1 + z, Math.abs(x) == 3 ? P.YELLOW_C : P.LGRAY); loot(c, u - 8, 1, v + 6, "barrel[facing=up]|barrel[facing=up]", N, "fuel");
    }
    /** A tank on legs with a stripe round it. */
    static void waterTower(Canvas c, int u, int v, int h) {
        if (!c.near(u - 6, v - 6, u + 6, v + 6)) return; for (int[] q : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) c.fill(u + q[0], 1, v + q[1], u + q[0], h, v + q[1], P.IRON); for (int y = 4; y < h; y += 5) c.walls(u - 3, y, v - 3, u + 3, y, v + 3, P.IRON_BARS); c.fill(u, 1, v, u, h, v, P.IRON_BARS); c.disc(u, v, h, h + 6, 4.6, P.LGRAY); c.ring(u, v, h + 3, h + 4, 4.6, 3.8, P.REDWHITE); c.disc(u, v, h + 7, h + 7, 3.2, P.LGRAY); c.set(u, h + 8, v, P.ALARM);
        for (int y = 1; y <= h; y++) c.set(u + 4, y, v + 3, c.f("ladder[facing=%s]", E));
    }

    // ------------------------------------------------------------------ earth
    private static short soil(Canvas c) { return dry(c.s.land) ? P.SANDC : B.b("coarse_dirt"); }
    private static short turf(Canvas c) { return dry(c.s.land) ? B.SAND : P.GRASS; }
    /** A bank of earth round a box, open on one side (or -1). */
    static void berm(Canvas c, int u0, int v0, int u1, int v1, int h, int open) {
        if (!c.near(u0 - 3, v0 - 3, u1 + 3, v1 + 3)) return; int mu = (u0 + u1) / 2, mv = (v0 + v1) / 2;
        for (int k = 0; k < h; k++) for (int side = 0; side < 4; side++) for (int w = 0; w <= 2 * (h - k); w++) {
            int o = -(h - k) + w; int a0 = side % 2 == 0 ? u0 - h + k : v0 - h + k, a1 = side % 2 == 0 ? u1 + h - k : v1 + h - k;
            for (int a = a0; a <= a1; a++) { if (side == open && Math.abs(a - (side % 2 == 0 ? mu : mv)) <= 3) continue; int u = side == N || side == S ? a : side == E ? u1 + o : u0 + o, v = side == N ? v0 + o : side == S ? v1 + o : a; c.set(u, 1 + k, v, k == h - 1 || w == 0 || w == 2 * (h - k) ? turf(c) : soil(c)); }
        }
        if (open >= 0) for (int k = 1; k <= h + 1; k++) { int ou = open == E ? u1 : open == W ? u0 : mu, ov = open == S ? v1 : open == N ? v0 : mv; if (open % 2 == 0) c.clear(ou - 2, k, ov - h, ou + 2, k, ov + h); else c.clear(ou - h, k, ov - 2, ou + h, k, ov + 2); }
    }
    /** A trench two wide and two deep along one axis, its walls held by planks, sandbags on the side of the enemy. */
    static void trench(Canvas c, int u0, int v0, int u1, int v1, int enemy) {
        if (u0 > u1) { int t = u0; u0 = u1; u1 = t; } if (v0 > v1) { int t = v0; v0 = v1; v1 = t; } boolean alongU = u1 - u0 >= v1 - v0; if (alongU) v1 = v0 + 1; else u1 = u0 + 1; if (!c.near(u0 - 2, v0 - 2, u1 + 2, v1 + 2)) return;
        for (int u = u0 - 1; u <= u1 + 1; u++) for (int v = v0 - 1; v <= v1 + 1; v++) { boolean in = u >= u0 && u <= u1 && v >= v0 && v <= v1; if (in) { c.clear(u, -1, v, u, 3, v); c.set(u, -2, v, P.TRENCH); } else if (c.get(u, -1, v) != B.AIR && c.get(u, 0, v) != B.AIR) { c.fill(u, -1, v, u, 0, v, P.TRENCH); } }
        int s = enemy == N || enemy == S ? enemy == N ? v0 - 1 : v1 + 1 : enemy == W ? u0 - 1 : u1 + 1; if (alongU && (enemy == N || enemy == S)) for (int u = u0; u <= u1; u++) c.set(u, 1, s, Math.floorMod(u, 5) == 2 ? P.SANDBAG_SLAB : P.SANDBAG); if (!alongU && (enemy == E || enemy == W)) for (int v = v0; v <= v1; v++) c.set(s, 1, v, Math.floorMod(v, 5) == 2 ? P.SANDBAG_SLAB : P.SANDBAG);
    }
    /** A way up out of a trench or a pit one deep: steps to the south or wherever. */
    static void steps(Canvas c, int u, int v, int d) { for (int i = 0; i < 2; i++) for (int w = 0; w < 2; w++) { int a = u + du(d) * i + (du(d) == 0 ? w : 0), b = v + dv(d) * i + (dv(d) == 0 ? w : 0); c.clear(a, i, b, a, 3, b); c.set(a, i - 1, b, c.f("spruce_stairs[facing=%s]", d)); } }
    /** A tank in a pit of its own up to the turret, a bank of earth before it, a net over it; it backs out behind. */
    static void dugIn(Canvas c, int u, int v, int front, String id) {
        if (!c.near(u - 9, v - 9, u + 9, v + 9)) return; boolean alongV = front == N || front == S; int a = alongV ? 3 : 5, b = alongV ? 5 : 3; c.clear(u - a, 0, v - b, u + a, 4, v + b); c.fill(u - a, -1, v - b, u + a, -1, v + b, B.b("coarse_dirt"));
        berm(c, u - a - 2, v - b - 2, u + a + 2, v + b + 2, 2, back(front)); int r = back(front); for (int i = 0; i < 2; i++) for (int w = -2; w <= 2; w++) { int x = u + du(r) * (alongV ? b : a) + (alongV ? w : 0) + du(r) * (i + 1), z = v + dv(r) * (alongV ? b : a) + (alongV ? 0 : w) + dv(r) * (i + 1); c.clear(x, 1, z, x, 4, z); if (i == 0) c.set(x, 0, z, c.f("spruce_stairs[facing=%s]", r)); }
        net(c, u - a - 1, v - b - 1, u + a + 1, v + b + 1, 5); machine(c, u, 0, v, id, front, "armor");
    }
    /** A net on four poles. */
    static void net(Canvas c, int u0, int v0, int u1, int v1, int h) {
        if (!c.near(u0, v0, u1, v1)) return; short n = c.s.land == Geo.ARCTIC ? P.NET_WINTER : dry(c.s.land) ? P.NET_DESERT : P.NET_FOREST; for (int[] q : new int[][]{{u0, v0}, {u1, v0}, {u0, v1}, {u1, v1}}) c.fill(q[0], 1, q[1], q[0], h, q[1], P.SPRUCE_FENCE);
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) if (Nz.rnd(u, v, 91) > 0.06f) c.set(u, h + ((u - u0) * (u1 - u) > 6 && (v - v0) * (v1 - v) > 6 ? 1 : 0), v, n);
    }
    /** A gun in a pit, its shells in racks behind it and a net over them. */
    static void gun(Canvas c, int u, int v, int front, String id, int land) {
        Mil.gunpit(c, u, v, 6, back(front)); machine(c, u, 1, v, id, front, "armor"); int r = back(front), x = u + du(r) * 11, z = v + dv(r) * 11; if (!c.near(x - 5, z - 5, x + 5, z + 5)) return;
        for (int i = -2; i <= 2; i++) { int a = x + (dv(r) != 0 ? i * 2 : 0), b = z + (du(r) != 0 ? i * 2 : 0); if (i == 0) continue; if (i == -1 || i == 2) loot(c, a, 1, b, P.CRATE_AMMO, front, rounds(land)); else c.set(a, 1, b, c.f(P.SHELL_RACK, front)); } net(c, x - 5, z - 3, x + 5, z + 3, 4);
    }

    // ------------------------------------------------------------------ places inside a base
    /** Lanes with targets at the far end, a line of sandbags to fire over. */
    static void range(Canvas c, int u0, int v0, int lanes, int len) {
        int u1 = u0 + lanes * 6; if (!c.near(u0 - 2, v0 - len - 4, u1 + 2, v0 + 4)) return; c.fill(u0, 0, v0 - len, u1, 0, v0, B.b("coarse_dirt")); for (int i = 0; i < lanes; i++) { int u = u0 + 3 + i * 6; c.fill(u - 1, 1, v0, u + 1, 1, v0, P.SANDBAG); c.set(u, 1, v0 - len + 1, c.f(P.TARGET, S)); c.set(u, 1, v0 - len * 2 / 3, c.f(P.TARGET, S)); if (i % 2 == 0) c.set(u, 1, v0 - len / 3, c.f(P.TARGET, S)); if (i > 0) c.fill(u - 3, 1, v0 - len, u - 3, 1, v0 - 1, P.SPRUCE_FENCE); }
        for (int k = 0; k < 4; k++) c.fill(u0 - k + 3, 1 + k, v0 - len - 4 + 0, u1 + k - 3, 1 + k, v0 - len - 1 - (k > 1 ? 1 : 0), k == 3 ? turf(c) : soil(c));
    }
    /** Walls, bars, ditches and a net to climb: where recruits sweat. */
    static void course(Canvas c, int u, int v, int len) {
        if (!c.near(u - 5, v - len, u + 5, v)) return; c.fill(u - 4, 0, v - len, u + 4, 0, v, B.SAND); for (int k = 4; k < len - 2; k += 7) switch (k / 7 % 5) { case 0 -> c.fill(u - 3, 1, v - k, u + 3, 2, v - k, P.SPRUCE); case 1 -> { c.fill(u - 3, 0, v - k - 1, u + 3, 0, v - k, P.WATER); } case 2 -> { for (int i = -3; i <= 3; i += 6) c.fill(u + i, 1, v - k, u + i, 3, v - k, P.SPRUCE_LOG); c.fill(u - 3, 4, v - k, u + 3, 4, v - k, P.IRON_BARS); } case 3 -> { for (int i = -3; i <= 3; i += 2) c.fill(u + i, 1, v - k, u + i, 1 + (i + 3) / 2 % 2, v - k, P.HAY); } default -> c.fill(u - 3, 1, v - k, u + 3, 1, v - k, c.f(P.BARBED, N)); }
    }
    /** A field with lines and two goals. */
    static void pitch(Canvas c, int u0, int v0, int u1, int v1) {
        if (!c.near(u0, v0, u1, v1)) return; c.fill(u0, 0, v0, u1, 0, v1, P.GRASS); c.walls(u0, 0, v0, u1, 0, v1, P.WHITE); int mu = (u0 + u1) / 2, mv = (v0 + v1) / 2; c.fill(mu, 0, v0, mu, 0, v1, P.WHITE); c.ring(mu, mv, 0, 0, 5, 4.2, P.WHITE); c.clear(u0, 1, v0, u1, 4, v1); for (int k = 0; k < 2; k++) { int u = k == 0 ? u0 : u1; for (int d : new int[]{-3, 3}) c.fill(u, 1, mv + d, u, 3, mv + d, P.IRON_BARS); c.fill(u, 3, mv - 3, u, 3, mv + 3, P.IRON_BARS); }
    }
    /** Slabs with white lines, a stand and a flag. */
    static void parade(Canvas c, int u0, int v0, int u1, int v1, short[] flag) {
        if (!c.near(u0 - 1, v0 - 6, u1 + 1, v1 + 1)) return; c.fill(u0, 0, v0, u1, 0, v1, P.TILES); for (int v = v0 + 4; v < v1; v += 6) c.fill(u0 + 2, 0, v, u1 - 2, 0, v, P.WHITE); int mu = (u0 + u1) / 2; c.fill(mu - 5, 1, v0 - 4, mu + 5, 1, v0 - 2, P.CONC); c.fill(mu - 5, 2, v0 - 4, mu + 5, 2, v0 - 4, P.CONC_WALL); c.fill(mu - 6, 0, v0 - 5, mu + 6, 0, v0 - 1, P.PLATE); for (int k = -1; k <= 1; k++) Kit.flag(c, mu - 2 + k * 9, v0 - 6, 0, k == 0 ? 11 : 9, flag[0], flag[1], flag[2]);
    }
    /** A box for the guard, a bar across the way, blocks that make one drive slowly. The way runs along v when d is N or S. */
    static void checkpoint(Canvas c, int u, int v, int d) {
        if (!c.near(u - 10, v - 10, u + 10, v + 10)) return; boolean way = d == N || d == S; int bu = way ? u + 6 : u, bv = way ? v : v + 6; c.fill(bu - 1, 0, bv - 1, bu + 1, 0, bv + 1, P.PLATE); c.walls(bu - 1, 1, bv - 1, bu + 1, 3, bv + 1, P.OLIVE); c.walls(bu - 1, 2, bv - 1, bu + 1, 2, bv + 1, P.PANE); c.fill(bu - 1, 4, bv - 1, bu + 1, 4, bv + 1, P.PLATE); if (way) c.clear(bu - 1, 1, bv, bu - 1, 2, bv); else c.clear(bu, 1, bv - 1, bu, 2, bv - 1); c.set(bu, 3, bv, P.SEA_LANTERN);
        for (int i = -3; i <= 4; i++) c.set(way ? u + i : u, i == 4 ? 1 : 2, way ? v : v + i, i == 4 ? P.CONC : P.REDWHITE); c.set(way ? u + 4 : u, 2, way ? v : v + 4, P.CONC); for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) { int a = u + (way ? -3 + i * 3 - (s > 0 ? 0 : 1) : s * (7 + (i % 2) * 3)), b = v + (way ? s * (7 + (i % 2) * 3) : -3 + i * 3 - (s > 0 ? 0 : 1)); c.set(a, 1, b, c.f(P.JERSEY, way ? N : E)); }
    }
    /** A mound of earth with a room in it: slits to the front, a door behind. */
    static void dugout(Canvas c, int u, int v, int front) {
        if (!c.near(u - 11, v - 11, u + 11, v + 11)) return; for (int k = 0; k <= 5; k++) { c.disc(u, v, 1 + k, 1 + k, 9.2 - k * 0.85, soil(c)); c.ring(u, v, 1 + k, 1 + k, 9.2 - k * 0.85, 8.4 - k * 0.85, turf(c)); } c.disc(u, v, 6, 6, 4.9, turf(c)); c.fill(u - 4, 0, v - 4, u + 4, 4, v + 4, P.BUNKER); c.clear(u - 3, 1, v - 3, u + 3, 3, v + 3); c.set(u, 4, v, P.SEA_LANTERN); int f = front;
        for (int i = -3; i <= 3; i += 2) { int a = u + du(f) * 4 + (du(f) == 0 ? i : 0), b = v + dv(f) * 4 + (dv(f) == 0 ? i : 0); c.set(a, 2, b, c.f(P.EMBRASURE, f)); for (int k = 5; k <= 10; k++) { int x = u + du(f) * k + (du(f) == 0 ? i : 0), z = v + dv(f) * k + (dv(f) == 0 ? i : 0); c.clear(x, 2, z, x, 7, z); } } int r = back(f); for (int k = 4; k <= 10; k++) c.clear(u + du(r) * k, 1, v + dv(r) * k, u + du(r) * k, 2, v + dv(r) * k); for (int k = 5; k <= 10; k++) c.clear(u + du(r) * k, 3, v + dv(r) * k, u + du(r) * k, 7, v + dv(r) * k);
        loot(c, u + 3 * (du(f) == 0 ? 1 : 0) - 2 * du(f), 1, v + 3 * (dv(f) == 0 ? 1 : 0) - 2 * dv(f), P.CRATE_AMMO, back(f), "ammo");
    }

    // ------------------------------------------------------------------ what is left
    /** Black earth where something has burned, a crater in the middle. */
    static void scorch(Canvas c, int u, int v, int r, int seed) { if (!c.near(u - r, v - r, u + r, v + r)) return; for (int j = -r; j <= r; j++) for (int i = -r; i <= r; i++) { double d = Math.hypot(i, j) / r + (Nz.rnd(u + i, v + j, seed) - 0.5) * 0.5; if (d > 1) continue; c.set(u + i, 0, v + j, d < 0.35 ? B.b("coal_block") : d < 0.6 ? B.b("coarse_dirt") : B.b("gravel")); } }
    /** A tank that will not drive again. */
    static void hulk(Canvas c, int u, int v, int d, int seed) {
        if (!c.near(u - 7, v - 7, u + 7, v + 7)) return; scorch(c, u, v, 6, seed); boolean alongV = d == N || d == S; int a = alongV ? 2 : 4, b = alongV ? 4 : 2; short[] rust = {P.RUST, P.RUST, P.STEEL_OLIVE, P.BLACK}; c.mix(u - a, 1, v - b, u + a, 1, v + b, rust, seed); if (alongV) { c.fill(u - 2, 1, v - 4, u - 2, 1, v + 4, P.BLACK); c.fill(u + 2, 1, v - 4, u + 2, 1, v + 4, P.BLACK); } else { c.fill(u - 4, 1, v - 2, u + 4, 1, v - 2, P.BLACK); c.fill(u - 4, 1, v + 2, u + 4, 1, v + 2, P.BLACK); }
        c.mix(u - a + 1, 2, v - b + 1, u + a - 1, 2, v + b - 1, rust, seed + 1); boolean off = (seed & 3) == 0; int tu = off ? u + 5 : u, tv = off ? v + 3 : v, ty = off ? 1 : 3; c.mix(tu - 1, ty, tv - 1, tu + 1, ty, tv + 1, rust, seed + 2); for (int k = 2; k <= 5; k++) c.set(tu + du(d) * k, ty, tv + dv(d) * k, c.ax("basalt[axis=%s]", !alongV)); if ((seed & 4) == 0) c.set(u, off ? 3 : 4, v, B.b("campfire[lit=true,signal_fire=false]"));
    }
    /** Cars and lorries left where they stopped. */
    static void car(Canvas c, int u, int v, boolean alongU, int seed) { if (!c.near(u - 4, v - 4, u + 4, v + 4)) return; short[] p = {P.TERRA_RED, P.RUST, P.LGRAY, P.TERRA_LBLUE, P.WHITE}; short b = p[(Nz.hash(u, v, seed) >>> 8) % p.length]; int a = alongU ? 2 : 1, z = alongU ? 1 : 2; c.fill(u - a, 1, v - z, u + a - (alongU ? 0 : 1), 1, v + z - (alongU ? 1 : 0), b); c.fill(u - (alongU ? 1 : 1), 2, v - (alongU ? 1 : 1), u + (alongU ? 1 : 0), 2, v + (alongU ? 0 : 1), P.PANE_BLACK); }
    /** A transport that came down here: the nose, the middle and the tail lie apart, a wing stands in the earth. */
    static void plane(Canvas c, int u, int v, int seed) {
        if (!c.near(u - 26, v - 20, u + 26, v + 20)) return; scorch(c, u - 2, v, 9, seed); short[] skin = {P.LGRAY, P.LGRAY, P.WHITE, P.STEEL_PLATES, P.BLACK};
        for (int part = 0; part < 3; part++) { int u0 = part == 0 ? -22 : part == 1 ? -8 : 9, u1 = part == 0 ? -12 : part == 1 ? 5 : 21, dv = part == 0 ? 4 : part == 1 ? 0 : -5; for (int x = u0; x <= u1; x++) { double r = part == 0 ? Math.min(3, 1 + (x - u0) * 0.5) : part == 2 ? Math.max(1.4, 3 - (x - u0) * 0.14) : 3; int lift = part == 2 ? (x - u0) / 5 : 0; for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) { double d = Math.hypot(y, z); if (d > r + 0.3 || d < r - 0.75) continue; if (Nz.rnd(x, y, z, seed) < (x == u0 || x == u1 ? 0.45f : 0.07f)) continue; c.set(u + x, 3 + y + lift, v + dv + z, y == 1 && Math.floorMod(x, 3) == 0 ? P.PANE_BLACK : skin[(Nz.hash(x, y, z, seed) >>> 8) % skin.length]); } } }
        for (int k = 0; k < 13; k++) { c.fill(u - 3 + k / 4, 1 + k, v + 5 + k / 3, u + 1 + k / 5, 1 + k, v + 5 + k / 3, k == 6 ? P.RED : P.LGRAY); c.fill(u + 2, 1, v - 5 - k, u + 5 - k / 5, 1, v - 5 - k, k == 6 ? P.RED : P.LGRAY); } c.fill(u + 17, 6, v - 5, u + 20, 11, v - 5, P.LGRAY); c.fill(u + 18, 9, v - 5, u + 20, 10, v - 5, P.RED); c.fill(u + 17, 6, v - 9, u + 19, 6, v - 1, P.LGRAY);
        c.fill(u - 6, 1, v - 1, u + 4, 1, v + 1, P.STEEL_FLOOR); loot(c, u - 4, 2, v, P.CRATE_WEAPON, E, "weapons"); loot(c, u - 1, 2, v + 1, P.CRATE_AMMO, E, "ammo"); loot(c, u + 2, 2, v, P.CRATE_AMMO, E, "rounds"); for (int[] q : new int[][]{{-10, -8}, {8, 9}, {13, 2}}) c.set(u + q[0], 1, v + q[1], P.BOX_OLIVE); loot(c, u + 8, 1, v + 7, P.CRATE_MED, N, "med"); c.set(u - 2, 1, v - 4, B.b("campfire[lit=true,signal_fire=true]"));
    }
    /** A helicopter on its side with its tail broken off. */
    static void copter(Canvas c, int u, int v, int seed) {
        if (!c.near(u - 12, v - 12, u + 14, v + 12)) return; scorch(c, u, v, 7, seed); for (int x = -5; x <= 5; x++) for (int y = 0; y <= 3; y++) for (int z = -2; z <= 2; z++) { double r = Math.abs(x) == 5 ? 1.4 : 2.4; if (Math.hypot(y - 1.5, z) > r || Math.hypot(y - 1.5, z) < r - 1 && Math.abs(x) < 5) continue; if (Nz.rnd(x, y, z, seed) < 0.1f) continue; c.set(u + x, 1 + y, v + z, x < -2 && y > 1 ? P.PANE_BLACK : Nz.rnd(z, x, y, seed) < 0.25f ? P.BLACK : P.STEEL_OLIVE); }
        for (int k = 0; k < 7; k++) c.set(u + 8 + k, 1, v + 2 + k / 2, P.STEEL_OLIVE); c.fill(u + 14, 1, v + 4, u + 14, 3, v + 6, P.STEEL_OLIVE); for (int k = -9; k <= 9; k++) c.set(u + k, k > 3 ? 1 + (k - 3) / 3 : 5, v + (k > 3 ? 5 : 0), P.GRAY); loot(c, u, 2, v, P.CRATE_WEAPON, E, "weapons"); loot(c, u - 3, 1, v + 5, P.CRATE_AMMO, N, "rounds"); c.set(u + 2, 1, v - 4, B.b("campfire[lit=true,signal_fire=true]"));
    }
    /**
     * What years and shells have made of a house: its top is bitten off in great pieces, its panes are gone, there are holes in its walls, and what fell lies round it.
     * Called after the house has been drawn, on the same box.
     */
    static void ruin(Canvas c, int u0, int v0, int u1, int v1, int top, int seed, double bad) {
        if (!c.touches(u0 - 4, v0 - 4, u1 + 4, v1 + 4)) return; short vine = B.b("cobweb");
        for (int v = v0 - 4; v <= v1 + 4; v++) for (int u = u0 - 4; u <= u1 + 4; u++) {
            if (!c.in(u, v)) continue; double n = Nz.fbm(u, v, 14, 3, seed) * 0.5 + 0.5; boolean in = u >= u0 - 1 && u <= u1 + 1 && v >= v0 - 1 && v <= v1 + 1; double lost = Nz.clamp((n - 0.62 + bad * 0.42) * 3.2, 0, 1); int cut = (int) Math.round(top + 3 - lost * (top - 2) - Nz.rnd(u, v, seed) * 1.6);
            if (in) for (int y = 1; y <= top + 4; y++) { short b = c.get(u, y, v); if (b == 0) continue; String nm = B.name(b); float r = Nz.rnd(u, y, v, seed + 5); if (y > cut || (nm.contains("pane") || nm.contains("glass")) && r < 0.82f || (nm.contains("lantern") || nm.contains("lamp")) && r < 0.85f || r < 0.035f) { c.set(u, y, v, B.AIR); continue; } if ((b == P.LGRAY || b == P.CONC || b == P.BRICKS || b == P.WHITE) && r > 0.86f) c.set(u, y, v, P.CRACKED); }
            // what has come down
            double heap = lost * 2.6 + (in ? 0 : -1.1) + (Nz.rnd(u, v, seed + 9) - 0.5) * 1.6; for (int y = 1; y <= Math.min(3, (int) Math.floor(heap)); y++) if (c.get(u, y, v) == 0) c.set(u, y, v, Nz.rnd(u, y, v, seed) < 0.35f ? P.CRACKED : Nz.rnd(v, u, y, seed) < 0.4f ? P.REBAR : B.b("gravel"));
            if (in && Nz.rnd(u, v, seed + 21) < 0.02f && c.get(u, 3, v) == 0) c.set(u, 3, v, vine);
        }
    }
}
