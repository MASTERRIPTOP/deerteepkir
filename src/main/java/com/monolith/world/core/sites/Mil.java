package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** What every base is made of: fortress walls, towers, sliding gates, shelters, barracks, gun pits. */
public final class Mil {
    private Mil() { }

    public static Kit.Style bunker() { Kit.Style s = new Kit.Style().wall(P.BUNKER, P.BUNKER_OLIVE).inside(P.PLATE, P.SEA_LANTERN, P.BUNKER_STAIRS).trim(P.BUNKER); s.slit = P.EMBRASURE; s.roof = P.BUNKER; s.furnished = false; return s; }
    public static Kit.Style barrack() { Kit.Style s = new Kit.Style().wall(P.CONC, P.OLIVE).win(1, 3, P.PANE).inside(P.PLATE, P.SEA_LANTERN, P.CONC_STAIRS).trim(P.CONC); s.roof = P.PLATE; return s; }
    public static Kit.Style office() { Kit.Style s = new Kit.Style().wall(P.CONC, P.PLATE).win(2, 2, P.PANE_BLACK).inside(P.TILES, P.SEA_LANTERN, P.CONC_STAIRS).trim(P.PLATE); s.roof = P.PLATE; return s; }

    /** The level of the sea as a place of this height sees it. */
    public static int sea(Canvas c) { return Geo.SEA - 1 - c.s.y; }
    /** Empties a box: air above the sea, water below it. */
    public static void hollow(Canvas c, int u0, int y0, int v0, int u1, int y1, int v1) {
        int s = sea(c); if (Math.min(y0, y1) <= s) c.fill(u0, Math.min(y0, y1), v0, u1, Math.min(s, Math.max(y0, y1)), v1, P.WATER); if (Math.max(y0, y1) > s) c.clear(u0, Math.max(s + 1, Math.min(y0, y1)), v0, u1, Math.max(y0, y1), v1);
    }

    /** A thick wall between two corners, h high, with a walk on top between two toothed parapets and a lamp now and then. */
    public static void wall(Canvas c, int u0, int v0, int u1, int v1, int h) {
        if (u0 > u1) { int t = u0; u0 = u1; u1 = t; } if (v0 > v1) { int t = v0; v0 = v1; v1 = t; }
        if (!c.touches(u0, v0, u1, v1)) return;
        boolean alongU = u1 - u0 >= v1 - v0;
        c.fill(u0, -6, v0, u1, h, v1, P.BUNKER); c.fill(u0, h, v0, u1, h, v1, P.PLATE); c.fill(u0, 1, v0, u1, 2, v1, P.REBAR); c.clear(u0, h + 1, v0, u1, h + 4, v1);
        if (alongU) { c.fill(u0, h - 3, v0, u1, h - 3, v0, P.BUNKER_OLIVE); c.fill(u0, h - 3, v1, u1, h - 3, v1, P.BUNKER_OLIVE);
            for (int u = u0; u <= u1; u++) { c.set(u, h + 1, v0, P.BUNKER); c.set(u, h + 1, v1, P.BUNKER); if (Math.floorMod(u, 4) < 2) { c.set(u, h + 2, v0, P.BUNKER); c.set(u, h + 2, v1, P.BUNKER); } if (Math.floorMod(u, 12) == 6) { c.set(u, h + 3, v0, P.SEA_LANTERN); c.set(u, h + 3, v1, P.SEA_LANTERN); c.set(u, h + 2, v0, P.BUNKER); c.set(u, h + 2, v1, P.BUNKER); } } }
        else { c.fill(u0, h - 3, v0, u0, h - 3, v1, P.BUNKER_OLIVE); c.fill(u1, h - 3, v0, u1, h - 3, v1, P.BUNKER_OLIVE);
            for (int v = v0; v <= v1; v++) { c.set(u0, h + 1, v, P.BUNKER); c.set(u1, h + 1, v, P.BUNKER); if (Math.floorMod(v, 4) < 2) { c.set(u0, h + 2, v, P.BUNKER); c.set(u1, h + 2, v, P.BUNKER); } if (Math.floorMod(v, 12) == 6) { c.set(u0, h + 3, v, P.SEA_LANTERN); c.set(u1, h + 3, v, P.SEA_LANTERN); c.set(u0, h + 2, v, P.BUNKER); c.set(u1, h + 2, v, P.BUNKER); } } }
    }

    /** A square tower of several floors with slits, stairs inside up to a flat roof, a searchlight and room for a gun on top. Returns the roof. */
    public static int tower(Canvas c, int u, int v, int r, int floors, int seed, int door, int wallH) {
        if (!c.near(u - r - 2, v - r - 2, u + r + 2, v + r + 2)) return floors * 4;
        Kit.Style st = bunker(); c.fill(u - r, -6, v - r, u + r, 0, v + r, P.BUNKER);
        int top = Kit.house(c, u - r, v - r, u + r, v + r, 0, floors, st, seed, door);
        // ways out onto the wall walk
        if (wallH > 0) { int k = wallH / 4 * 4; for (int d = 0; d < 4; d++) { int a = u + du(d) * r, b = v + dv(d) * r; if (d == door) continue; c.clear(a, k + 1, b, a, k + 2, b); } }
        for (int[] q : new int[][]{{-r, -r}, {r, -r}, {-r, r}, {r, r}}) { c.set(u + q[0], top + 2, v + q[1], P.BUNKER); c.set(u + q[0], top + 3, v + q[1], P.SEA_LANTERN); }
        for (int i = -r + 2; i <= r - 2; i += 3) { c.set(u + i, top + 2, v - r, P.BUNKER); c.set(u + i, top + 2, v + r, P.BUNKER); c.set(u - r, top + 2, v + i, P.BUNKER); c.set(u + r, top + 2, v + i, P.BUNKER); }
        c.set(u, top + 1, v, c.f(P.SEARCHLIGHT, door < 0 ? N : back(door)));
        return top;
    }

    /**
     * A gate of two steel leaves that slide apart into the wall. The opening runs along u (alongU) or along v from a0 to a1,
     * the leaves are t0..t1 thick across it and stand from y0 to y1. Drawn shut; the game moves it. lever: where the handle is, {u, y, v, facing}.
     */
    public static void slideGate(Canvas c, String id, String name, boolean alongU, int a0, int a1, int t0, int t1, int y0, int y1, short leaf, String leafSpec, int[] lever, boolean startOpen) { slideGate(c, id, name, alongU, a0, a1, t0, t1, y0, y1, leaf, leafSpec, lever, startOpen, Geo.SEA - 1); }
    /** The same with the level said up to which the sea comes into the room a leaf leaves: a gate under the ground that has no sea behind it says a level below the world. */
    public static void slideGate(Canvas c, String id, String name, boolean alongU, int a0, int a1, int t0, int t1, int y0, int y1, short leaf, String leafSpec, int[] lever, boolean startOpen, int sea) {
        int n = a1 - a0 + 1, l1 = (n + 1) / 2, l2 = n - l1, m = a0 + l1;      // first leaf a0..m-1, second m..a1
        boolean hit = alongU ? c.near(a0 - l1 - 1, t0 - 1, a1 + l2 + 1, t1 + 1) : c.near(t0 - 1, a0 - l1 - 1, t1 + 1, a1 + l2 + 1); if (!hit) return;
        // the slots in the wall and the opening itself
        if (alongU) { hollow(c, a0 - l1, y0, t0, a1 + l2, y1, t1); } else { hollow(c, t0, y0, a0 - l1, t1, y1, a1 + l2); }
        int o1 = startOpen ? -l1 : 0, o2 = startOpen ? l2 : 0;
        if (alongU) { c.fill(a0 + o1, y0, t0, m - 1 + o1, y1, t1, leaf); c.fill(m + o2, y0, t0, a1 + o2, y1, t1, leaf); c.fill(a0 + o1, y1, t0, m - 1 + o1, y1, t1, P.HAZARD); c.fill(m + o2, y1, t0, a1 + o2, y1, t1, P.HAZARD); }
        else { c.fill(t0, y0, a0 + o1, t1, y1, m - 1 + o1, leaf); c.fill(t0, y0, m + o2, t1, y1, a1 + o2, leaf); c.fill(t0, y1, a0 + o1, t1, y1, m - 1 + o1, P.HAZARD); c.fill(t0, y1, m + o2, t1, y1, a1 + o2, P.HAZARD); }
        if (!c.collecting()) return;
        int d1 = alongU ? W : N, d2 = alongU ? E : S;
        int[] b1 = alongU ? c.box(a0, y0, t0, m - 1, y1, t1) : c.box(t0, y0, a0, t1, y1, m - 1), b2 = alongU ? c.box(m, y0, t0, a1, y1, t1) : c.box(t0, y0, m, t1, y1, a1);
        int w1 = c.world(d1), w2 = c.world(d2);
        c.mark("gate", alongU ? a0 : t0, y0, alongU ? t0 : a0).with("id", id).with("name", name).with("box", join(b1)).with("dx", du(w1)).with("dz", dv(w1)).with("steps", l1).with("block", leafSpec).with("open", startOpen ? 1 : 0).with("sea", sea);
        c.mark("gate", alongU ? m : t0, y0, alongU ? t0 : m).with("id", id).with("name", name).with("box", join(b2)).with("dx", du(w2)).with("dz", dv(w2)).with("steps", l2).with("block", leafSpec).with("open", startOpen ? 1 : 0).with("sea", sea);
        if (lever != null) c.mark("lever", lever[0], lever[1], lever[2]).with("gate", id).with("name", name);
    }
    static String join(int[] a) { StringBuilder s = new StringBuilder(); for (int v : a) { if (s.length() > 0) s.append(','); s.append(v); } return s.toString(); }
    /** Puts the handle of a gate on a wall; facing: the way it looks out of the wall. */
    public static void lever(Canvas c, int u, int y, int v, int facing) { c.set(u, y, v, c.f("lever[face=wall,facing=%s,powered=false]", facing)); c.set(u - du(facing), y + 1, v - dv(facing), P.ALARM); }

    /** A hardened shelter for one aircraft: a thick concrete vault, open at the mouth. */
    public static void shelter(Canvas c, int u0, int v0, int u1, int v1, int rise, int mouth) {
        if (!c.touches(u0 - 2, v0 - 2, u1 + 2, v1 + 2)) return;
        Kit.hangar(c, u0 - 1, v0 - 1, u1 + 1, v1 + 1, 0, rise + 1, P.BUNKER_OLIVE, P.PLATE, mouth, false); Kit.hangar(c, u0, v0, u1, v1, 0, rise, P.BUNKER, P.PLATE, mouth, true);
        boolean alongU = mouth == E || mouth == W; if (alongU) c.fill(mouth == E ? u1 + 1 : u0 - 1, 0, v0, mouth == E ? u1 + 1 : u0 - 1, 0, v1, P.HAZARD); else c.fill(u0, 0, mouth == S ? v1 + 1 : v0 - 1, u1, 0, mouth == S ? v1 + 1 : v0 - 1, P.HAZARD);
    }
    /** A round pit behind concrete for a gun or a launcher, with a way in. */
    public static void gunpit(Canvas c, int u, int v, int r, int open) {
        if (!c.touches(u - r - 2, v - r - 2, u + r + 2, v + r + 2)) return;
        c.disc(u, v, 0, 0, r + 1.5, P.PLATE); c.ring(u, v, 1, 2, r + 1.5, r, P.BUNKER); c.ring(u, v, 3, 3, r + 1.5, r, P.SANDBAG);
        for (int i = -1; i <= 1; i++) c.clear(u + du(open) * (r + 1) + (du(open) == 0 ? i : 0), 1, v + dv(open) * (r + 1) + (dv(open) == 0 ? i : 0), u + du(open) * (r + 2) + (du(open) == 0 ? i : 0), 3, v + dv(open) * (r + 2) + (dv(open) == 0 ? i : 0));
        c.walls(u - 2, 0, v - 2, u + 2, 0, v + 2, P.HAZARD);
    }
    /** An earth-covered store for ammunition: a low vault under turf, a steel door in the end. */
    public static void igloo(Canvas c, int u0, int v0, int u1, int v1, int mouth, int seed) {
        if (!c.near(u0 - 2, v0 - 2, u1 + 2, v1 + 2)) return;
        Kit.hangar(c, u0 - 1, v0 - 1, u1 + 1, v1 + 1, 0, 6, P.GRASS, P.PLATE, mouth, false); Kit.hangar(c, u0, v0, u1, v1, 0, 5, P.BUNKER, P.PLATE, mouth, true);
        boolean alongU = mouth == E || mouth == W; int mu = (u0 + u1) / 2, mv = (v0 + v1) / 2;
        if (alongU) { int u = mouth == E ? u1 : u0; c.fill(u, 1, v0, u, 5, v1, P.BUNKER); c.clear(u, 1, mv - 1, u, 3, mv + 1); c.fill(u, 4, mv - 1, u, 4, mv + 1, P.HAZARD); }
        else { int v = mouth == S ? v1 : v0; c.fill(u0, 1, v, u1, 5, v, P.BUNKER); c.clear(mu - 1, 1, v, mu + 1, 3, v); c.fill(mu - 1, 4, v, mu + 1, 4, v, P.HAZARD); }
        for (int i = 0; i < 6; i++) { int a = u0 + 2 + (N_hash(i, seed) % Math.max(1, u1 - u0 - 3)), b = v0 + 2 + (N_hash(i + 9, seed) % Math.max(1, v1 - v0 - 3)); if (alongU ? Math.abs(b - mv) < 2 : Math.abs(a - mu) < 2) continue; c.set(a, 1, b, c.f(i % 2 == 0 ? P.CRATE_AMMO : P.SHELL_RACK, back(mouth))); if (i % 2 == 0) c.mark("loot", a, 1, b).with("table", "ammo"); }
    }
    static int N_hash(int i, int seed) { return (Nz.hash(i, seed, 77) >>> 8) & 0xffff; }

    /** Three rows of concrete teeth and steel hedgehogs across the way of a tank, along a line. */
    public static void teeth(Canvas c, int u0, int v0, int u1, int v1, int seed) {
        if (!c.touches(Math.min(u0, u1) - 3, Math.min(v0, v1) - 3, Math.max(u0, u1) + 3, Math.max(v0, v1) + 3)) return;
        boolean alongU = Math.abs(u1 - u0) >= Math.abs(v1 - v0); int n = alongU ? Math.abs(u1 - u0) : Math.abs(v1 - v0), s = alongU ? Integer.signum(u1 - u0) : Integer.signum(v1 - v0);
        for (int i = 0; i <= n; i++) for (int row = -1; row <= 1; row++) { if (Math.floorMod(i + row, 2) != 0) continue; int u = alongU ? u0 + s * i : u0 + row * 2, v = alongU ? v0 + row * 2 : v0 + s * i; if (!c.in(u, v)) continue; c.put(u, groundAbove(c, u, v), v, Nz.rnd(u, v, seed) < 0.22f ? P.HEDGEHOG : P.DRAGON); }
    }
    /** For things that stand on the natural ground outside the plot: the first free block over it, as the place counts heights. */
    public static int groundAbove(Canvas c, int u, int v) { return c.s.layout.col(c.wx(u, v), c.wz(u, v), new Layout.Col(), c.old).top + 1 - c.s.y; }
}
