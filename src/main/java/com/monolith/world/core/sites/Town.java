package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/**
 * A town of one of the lands: a square with a hall and a flag in the middle, streets, big houses round the square and small ones
 * with gardens further out. A capital is the same thing bigger, with a hospital, a garage, a fuel station, a port if it lies by the sea
 * and an airstrip, and it is peaceful: nobody fights in it, and its people help a newcomer.
 */
public class Town extends Site {
    public static final int VILLAGE = 0, TOWN = 1, CAPITAL = 2;
    final int size, R, grid;
    static final int YARD = 32;
    /** hospital, flats, garage, stores, barracks, flats, fuel, school, flats, worship, stores, flats */
    private static final int[] SPECIAL = {0, 7, 1, 5, 3, 7, 2, 4, 7, 6, 5, 7};
    /** The sea is to the south of the town (as the town stands): it has a harbour. */
    public final boolean port;
    final int seed;

    public Town(String id, String name, int x, int z, int rot, int land, int size, boolean port, int groundY) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.rot = rot; this.land = land; this.size = size; this.port = port; this.y = groundY; seed = id.hashCode();
        type = size == CAPITAL ? "capital" : size == TOWN ? "town" : "village"; rank = size == CAPITAL ? 2 : size == TOWN ? 1 : 0; war = size == VILLAGE ? FIELD : CITY; peace = size == CAPITAL;
        R = size == CAPITAL ? 198 : size == TOWN ? 110 : 62; grid = size == VILLAGE ? 62 : 56;
        int out = size == VILLAGE ? YARD : 0;                                      // a village has its houses outside the ring street
        hu = R + out + (size == CAPITAL ? 14 : 6); hv = hu;
        pad(-R - 4 - out, -R - 4 - out, R + 4 + out, R + 4 + out, 0, size == VILLAGE ? 18 : 44, P.GRASS, P.DIRT);
        if (size == CAPITAL) { pad(-R - 60, -R - 62, R + 60, -R - 14, 0, 22, P.GRASS, P.DIRT); hv = R + 66; }
        if (size == VILLAGE) doors = new int[][]{{R + out + 5, 0}, {-R - out - 5, 0}, {0, -R - out - 5}, {0, R + out + 5}}; else
        doors = size == CAPITAL ? (port ? new int[][]{{R + 5, 0}, {-R - 5, 0}} : new int[][]{{R + 5, 0}, {-R - 5, 0}, {0, R + 5}}) : port ? new int[][]{{R + 5, 0}, {-R - 5, 0}, {0, -R - 5}} : new int[][]{{R + 5, 0}, {-R - 5, 0}, {0, -R - 5}, {0, R + 5}};
        if (port) {
            int q = quay(); pad(-150, R + 4, 150, q + 26, 0, 14, P.SMOOTH, B.STONE); basin(-120, q + 27, 120, q + 96, 11); channel(0, q + 96, 0, q + 520, 34, 11, 26);
            pad(-150, q + 27, -121, q + 100, 0, 6, P.SMOOTH, B.STONE); pad(121, q + 27, 150, q + 100, 0, 6, P.SMOOTH, B.STONE); hv = Math.max(hv, q + 104);
        }
    }
    int quay() { return R + 6; }

    @Override protected void build(Canvas c) {
        streets(c); square(c);
        int n = (R + 6) / grid + 1;
        for (int j = -n; j < n; j++) for (int i = -n; i < n; i++) {
            int u0 = i * grid + 7, u1 = (i + 1) * grid - 7, v0 = j * grid + 7, v1 = (j + 1) * grid - 7;
            if (u0 < -R || v0 < -R || u1 > R || v1 > R) continue;
            if (!c.near(u0 - 3, v0 - 3, u1 + 3, v1 + 3)) continue;
            int ring = Math.max(i < 0 ? -i - 1 : i, j < 0 ? -j - 1 : j);
            if (ring == 0) continue;                                                // the square
            lot(c, u0, v0, u1, v1, i, j, ring);
        }
        if (size == CAPITAL) { airstrip(c); edge(c); }
        if (size == VILLAGE) hamlet(c);
        if (port) harbour(c);
        if (peace && c.ed >= 3) { traders(c); parked(c); }
    }
    /**
     * The traders of a peaceful town. They come last in the list of its marks, so that a world which has counted the others goes on with its count; and the plan draws nothing for them,
     * for the squares of older worlds stand already: their stands are put up in the world itself (Helpers).
     */
    private void traders(Canvas c) {
        boolean first = id.equals("hub"); String[][] who = {{"arms", "ОРУЖИЕ"}, {"gear", "СНАРЯЖЕНИЕ"}, {"tech", "ТЕХНИКА"}, {"dealer", "БАРЫГА"}};
        int[][] at = first ? new int[][]{{-17, -14, E}, {17, -14, W}, {-17, -21, E}, {17, -21, W}} : new int[][]{{-9, -14, S}, {-16, -14, S}, {-38, -14, S}, {-45, -14, S}};          // behind the name of the Monolith, two on each side of the way; or in the market, on both sides of the fountain
        for (int i = 0; i < 4; i++) c.mark("npc", at[i][0], 1, at[i][1]).with("role", "shop_" + who[i][0]).with("name", who[i][1]).with("yaw", c.yaw(at[i][2])).with("land", land);
    }

    /** A village: the houses of the land stand along the outer side of the ring street, each with a yard behind it; the streets run on out to the roads. */
    private void hamlet(Canvas c) {
        int o = R + 5, far = R + YARD;
        short fence = land == Geo.GB || land == Geo.FR ? B.b("cobblestone_wall") : land == Geo.IL || land == Geo.WASTE ? B.b("sandstone_wall") : P.OAK_FENCE;
        for (int side = 0; side < 4; side++) {
            for (int k = 0; k < 4; k++) {
                int t = k < 2 ? -47 + k * 29 : 18 + (k - 2) * 29, s = Nz.hash(side * 7 + k, 3, seed) >>> 8; if (s % 9 == 0) continue;
                int w = 5 + s % 2, d = 8 + (s >> 3) % 3, floors = (s >> 6) % 5 == 0 ? 2 : 1; Kit.Style st = Civ.house(land, s);
                int[] h = box(side, t - w, o, t + w, o + d), y = box(side, t - w - 2, o + d + 1, t + w + 2, far - 1);
                if (!c.near(Math.min(h[0], y[0]) - 2, Math.min(h[1], y[1]) - 2, Math.max(h[2], y[2]) + 2, Math.max(h[3], y[3]) + 2)) continue;
                Kit.house(c, h[0], h[1], h[2], h[3], 0, floors, st, s, (side + 2) & 3);
                if ((s >> 9) % 3 == 0) Civ.field(c, y[0] + 1, y[1] + 1, y[2] - 1, y[3] - 1, land == Geo.UA ? 5 : (s >> 11) % 5); else Civ.garden(c, y[0] + 1, y[1] + 1, y[2] - 1, y[3] - 1, land, s);
                Kit.fenceBox(c, y[0], y[1], y[2], y[3], 0, 1, fence, fence);
                if ((s >> 14) % 4 == 0) { int[] q = box(side, t - w + 1, o + 1, t - w + 1, o + 1); c.set(q[0], 1, q[1], P.CHEST); c.mark("loot", q[0], 1, q[1]).with("table", (s >> 16) % 3 == 0 ? "food" : "common"); }
            }
            // the street out to the road, with a lamp where it leaves
            int[] q = box(side, -2, R + 3, 2, far + 4); Civ.street(c, q[0], q[1], q[2], q[3], false); int[] lm = box(side, 5, far, 5, far); Kit.lamp(c, lm[0], lm[1], 0, 5);
        }
        // a well at one corner, stacks of hay at another
        if (c.near(R + 8, R + 8, R + 22, R + 22)) { c.ring(R + 14, R + 14, 1, 1, 2.4, 1.2, P.STONE_BRICKS); c.set(R + 14, 0, R + 14, B.WATER); for (int[] q : new int[][]{{R + 12, R + 12}, {R + 16, R + 12}, {R + 12, R + 16}, {R + 16, R + 16}}) c.fill(q[0], 1, q[1], q[0], 3, q[1], P.OAK_FENCE); c.fill(R + 12, 4, R + 12, R + 16, 4, R + 16, P.SPRUCE); }
        if (c.near(-R - 24, -R - 24, -R - 6, -R - 6)) for (int i = 0; i < 5; i++) c.fill(-R - 10 - i * 3, 1, -R - 12 - (i % 2) * 5, -R - 9 - i * 3, 1 + i % 3, -R - 10 - (i % 2) * 5, P.HAY);
    }
    /** A box given along one side of the village (t along the side, r out from the middle) as the town counts: {u0, v0, u1, v1}. side: N, E, S, W. */
    private static int[] box(int side, int t0, int r0, int t1, int r1) {
        return switch (side) { case 0 -> new int[]{t0, -r1, t1, -r0}; case 1 -> new int[]{r0, t0, r1, t1}; case 2 -> new int[]{-t1, r0, -t0, r1}; default -> new int[]{-r1, -t1, -r0, -t0}; };
    }

    private void streets(Canvas c) {
        boolean lamps = size != VILLAGE; int w = size == VILLAGE ? 2 : 3;
        int n = (R + 6) / grid;
        for (int k = -n; k <= n; k++) { int p = k * grid; if (Math.abs(p) > R) continue; int ww = k == 0 ? w + 1 : w; Civ.street(c, -R, p - ww, R, p + ww, lamps && c.old); Civ.street(c, p - ww, -R, p + ww, R, lamps && c.old); }
        if (c.old) return;
        // Where two streets cross, the kerb of the one drawn later ran right across the carriageway of the other, and its dashes through the
        // middle. A crossing is plain asphalt now, with stone only at its four corners.
        for (int k = -n; k <= n; k++) for (int j = -n; j <= n; j++) {
            int p = k * grid, q = j * grid; if (Math.abs(p) > R || Math.abs(q) > R) continue; int wp = k == 0 ? w + 1 : w, wq = j == 0 ? w + 1 : w;
            if (!c.touches(p - wp - 1, q - wq - 1, p + wp + 1, q + wq + 1)) continue;
            c.fill(p - wp, 0, q - wq - 1, p + wp, 0, q + wq + 1, P.ASPHALT); c.fill(p - wp - 1, 0, q - wq, p + wp + 1, 0, q + wq, P.ASPHALT);
        }
        if (!lamps) return;
        // The lamps stand where they stood, one every twenty-six blocks on one kerb and thirteen further on on the other, but never in the mouth of
        // a street that crosses: the map 1.2.0 put such a lamp on that street's carriageway. Here it steps aside to the corner of the two kerbs.
        for (int k = -n; k <= n; k++) {
            int p = k * grid; if (Math.abs(p) > R) continue; int ww = k == 0 ? w + 1 : w;
            for (int t = -R + 10; t < R - 4; t += 26) {
                int a = aside(t, n, w), b = aside(t + 13, n, w);
                Kit.lamp(c, a, p - ww - 1, 0, 5); Kit.lamp(c, b, p + ww + 1, 0, 5); Kit.lamp(c, p - ww - 1, a, 0, 5); Kit.lamp(c, p + ww + 1, b, 0, 5);
            }
        }
        // The way out: the plot ends four blocks beyond the streets and the road begins only there. Those four blocks are paved, a little wider
        // than the street, for the road comes half a block to one side of it; people cross here.
        for (int[] d : doors) {
            double[] road = layout.roads.by(c.wx(d[0], d[1]), c.wz(d[0], d[1])); if (road == null || road[0] > road[2] + 1) continue;        // no road has come to this side
            boolean alongU = Math.abs(d[0]) > Math.abs(d[1]); int sg = (alongU ? d[0] : d[1]) > 0 ? 1 : -1, a = sg * (R + 1), b = sg * (R + 4);
            if (alongU) { c.fill(a, 0, -5, b, 0, 5, P.ASPHALT); for (int v = -4; v <= 4; v += 2) c.fill(sg * (R + 2), 0, v, sg * (R + 3), 0, v, P.WHITE_LINE); }
            else { c.fill(-5, 0, a, 5, 0, b, P.ASPHALT); for (int u = -4; u <= 4; u += 2) c.fill(u, 0, sg * (R + 2), u, 0, sg * (R + 3), P.WHITE_LINE); }
        }
    }
    /** Where a lamp at t along a street may stand: t itself, or the corner beside the street that crosses there. */
    private int aside(int t, int n, int w) {
        int k = Math.round(t / (float) grid); if (Math.abs(k) > n || Math.abs(k * grid) > R) return t;
        int q = k * grid, wq = k == 0 ? w + 1 : w; if (t < q - wq || t > q + wq) return t;
        return t < q || t == q && (k & 1) == 0 ? q - wq - 1 : q + wq + 1;
    }

    private void square(Canvas c) {
        if (id.equals("hub") && c.ed >= 2) { Arrival.draw(c, this); return; }                       // the town where everybody begins has a square of its own
        int q = grid - 7; if (!c.near(-q - 2, -q - 2, q + 2, q + 2)) return;
        short[] f = Civ.flag(land); int g = size == VILLAGE ? 3 : 4;
        // four quarters round the crossing: the hall, the market, a park, the inn
        c.fill(g + 2, 0, g + 2, q, 0, q, P.STONE_BRICKS); c.fill(-q, 0, g + 2, -g - 2, 0, q, P.STONE_BRICKS); c.fill(g + 2, 0, -q, q, 0, -g - 2, P.STONE_BRICKS); c.fill(-q, 0, -q, -g - 2, 0, -g - 2, P.STONE_BRICKS);
        // the hall, north-east
        Kit.Style hs = Civ.block(land, seed); hs.win(2, 2, P.PANE); int floors = size == CAPITAL ? 4 : size == TOWN ? 3 : 2;
        int top = Kit.house(c, g + 10, -q + 4, q - 4, -g - 14, 0, floors, hs, seed, S);
        int mu = (g + 10 + q - 4) / 2; c.fill(mu - 2, top + 1, -q + 10, mu + 2, top + 7, -q + 14, hs.wall); c.fill(mu - 1, top + 8, -q + 11, mu + 1, top + 9, -q + 13, hs.band); c.set(mu, top + 5, -q + 15, P.SEA_LANTERN); c.fill(mu, top + 10, -q + 12, mu, top + 13, -q + 12, P.IRON_BARS);
        Kit.flag(c, g + 6, -g - 8, 0, 12, f[0], f[1], f[2]);
        c.mark("plaza", g + 10, 1, -g - 5).with("name", name);                       // where one arrives: on the paving before the hall, clear of the flag
        // the market, north-west
        for (int j = 0; j < 2; j++) for (int i = 0; i < (q - g) / 9; i++) Civ.stall(c, -q + 6 + i * 9, -q + 8 + j * 14, seed + i + j * 5);
        Civ.fountain(c, -(g + q) / 2 - 2, -g - 12, 4);
        // a park, south-west
        c.fill(-q + 1, 0, g + 3, -g - 3, 0, q - 1, P.GRASS); Civ.garden(c, -q + 2, g + 4, -g - 4, q - 2, land, seed + 9); c.fill(-q + 1, 0, (g + q) / 2, -g - 3, 0, (g + q) / 2, P.PATH); c.fill(-(g + q) / 2, 0, g + 3, -(g + q) / 2, 0, q - 1, P.PATH);
        // the inn or the shop, south-east
        Kit.Style is = Civ.block(land, seed + 3); Kit.house(c, g + 8, g + 10, q - 6, q - 14, 0, size == VILLAGE ? 1 : 3, is, seed + 3, N);
        for (int i = g + 10; i < q - 6; i += 8) Kit.lamp(c, i, g + 5, 0, 5);
        if (peace) helpers(c, g, q);
    }

    /** The people of a peaceful town, each at his post about the square. */
    private void helpers(Canvas c, int g, int q) {
        String[][] who = {{"guide", "Комендант", "steve", "0"}, {"kit", "Интендант", "alex", "0"}, {"travel", "Диспетчер", "kai", "0"}, {"medic", "Медик", "sunny", "180"}, {"mechanic", "Механик", "efe", "180"}, {"oilman", "Нефтяник", "makena", "180"}};
        for (int i = 0; i < who.length; i++) {
            int u = i < 3 ? g + 14 + i * 5 : g + 12 + (i - 3) * 6, v = i < 3 ? -g - 12 : g + 8;
            c.fill(u - 1, 0, v - 1, u + 1, 0, v + 1, P.QUARTZ); c.set(u, 0, v, P.SEA_LANTERN);
            c.mark("npc", u, 1, v).with("role", who[i][0]).with("name", who[i][1]).with("skin", who[i][2]).with("yaw", c.yaw(i < 3 ? S : N)).with("land", land);
        }
        // men of the land on guard, who shoot at nobody
        c.mark("garrison", g + 12, 1, -g - 16).with("size", 6).with("radius", 20).with("hostile", 0).with("army", Civ.army(land)).with("kit", "").with("crew", 0);
        c.mark("spawn", -(g + q) / 2, 1, g + 6);
    }

    private void lot(Canvas c, int u0, int v0, int u1, int v1, int i, int j, int ring) {
        int s = Nz.hash(i, j, seed) >>> 8; int w = u1 - u0, d = v1 - v0;
        // a capital has one of everything round its square: the twelve lots of the first ring are dealt out by a fixed hand, begun at a different lot in every capital
        int special = -1; if (size == CAPITAL && ring == 1) { int idx = (j + 2) * 4 + (i + 2), k = 0; for (int q = 0; q < idx; q++) { int qi = q % 4 - 2, qj = q / 4 - 2; if (Math.max(qi < 0 ? -qi - 1 : qi, qj < 0 ? -qj - 1 : qj) == 1) k++; } special = SPECIAL[Math.floorMod(k + (seed >>> 3), 12)]; }
        if (size == CAPITAL && ring <= 1 && special < 0 || size == CAPITAL && ring == 2 && (s & 3) == 0 || size == TOWN && ring == 1 && (s & 1) == 0) {
            // big houses: two to a lot, with a yard between
            Kit.Style a = Civ.block(land, s), b = Civ.block(land, s + 1); int fa = 3 + s % 3, fb = 3 + (s >> 3) % 3; if (size == TOWN) { fa = 2 + s % 2; fb = 2 + (s >> 3) % 2; }
            if ((s & 16) == 0) { Kit.house(c, u0, v0, u1, v0 + 13, 0, fa, a, s, S); Kit.house(c, u0, v1 - 13, u1, v1, 0, fb, b, s + 1, N); Civ.garden(c, u0 + 1, v0 + 16, u1 - 1, v1 - 16, land, s); }
            else { Kit.house(c, u0, v0, u0 + 13, v1, 0, fa, a, s, E); Kit.house(c, u1 - 13, v0, u1, v1, 0, fb, b, s + 1, W); Civ.garden(c, u0 + 16, v0 + 1, u1 - 16, v1 - 1, land, s); }
            return;
        }
        if (special >= 0) { special(c, u0, v0, u1, v1, special, s); return; }
        // small houses with gardens: one in each corner of the lot
        c.fill(u0, 0, v0, u1, 0, v1, P.GRASS);
        int hw = Math.min(13, w / 2 - 3), hd = Math.min(11, d / 2 - 3);
        for (int k = 0; k < 4; k++) {
            if (size == VILLAGE && (Nz.hash(k, s, 1) & 3) == 0) continue;
            int a = (k & 1) == 0 ? u0 + 1 : u1 - 1 - hw, b = (k & 2) == 0 ? v0 + 1 : v1 - 1 - hd, hs = s + k * 31;
            int ww = hw - (Nz.hash(hs, 1, 2) >>> 8) % 3, dd = hd - (Nz.hash(hs, 2, 2) >>> 8) % 3;
            Kit.house(c, a, b, a + ww, b + dd, 0, 1 + ((Nz.hash(hs, 3, 2) >>> 8) % 3 == 0 ? 1 : 0), Civ.house(land, hs), hs, (k & 2) == 0 ? N : S);
            if ((Nz.hash(hs, 4, 2) & 7) == 0) { c.set(a + 2, 1, b + 2, P.CHEST); c.mark("loot", a + 2, 1, b + 2).with("table", "common"); }
        }
        Civ.garden(c, u0 + hw + 3, v0 + 1, u1 - hw - 3, v1 - 1, land, s + 7);
        if (land == Geo.UA || land == Geo.RU || land == Geo.FR) Civ.field(c, u0 + hw + 4, v0 + hd + 4, u1 - hw - 4, v1 - hd - 4, land == Geo.UA ? 5 : s % 4);
        Kit.fenceBox(c, u0, v0, u1, v1, 0, 1, land == Geo.GB || land == Geo.FR ? B.b("cobblestone_wall") : land == Geo.IL ? B.b("sandstone_wall") : P.OAK_FENCE, land == Geo.IL ? B.b("sandstone_wall") : P.OAK_FENCE);
        for (int k = 0; k < 4; k++) c.clear(k < 2 ? (u0 + u1) / 2 : (k == 2 ? u0 : u1), 1, k < 2 ? (k == 0 ? v0 : v1) : (v0 + v1) / 2, k < 2 ? (u0 + u1) / 2 + 1 : (k == 2 ? u0 : u1), 1, k < 2 ? (k == 0 ? v0 : v1) : (v0 + v1) / 2 + 1);
    }

    /** What a capital has besides houses. */
    private void special(Canvas c, int u0, int v0, int u1, int v1, int what, int s) {
        int mu = (u0 + u1) / 2, mv = (v0 + v1) / 2; short[] f = Civ.flag(land);
        switch (what) {
            case 0 -> {   // the hospital
                Kit.Style w = new Kit.Style().wall(P.WHITE, P.RED).win(2, 3, P.PANE).inside(P.SMOOTH, P.SEA_LANTERN, "stone_brick_stairs[facing=%s]").door(Kit.DOOR); w.roof = P.SMOOTH; w.trim = P.WHITE;
                int top = Kit.house(c, u0, v0, u1, v0 + 16, 0, 3, w, s, S); c.fill(mu - 2, top - 5, v0 + 17, mu + 2, top - 5, v0 + 17, P.RED); c.fill(mu, top - 7, v0 + 17, mu, top - 3, v0 + 17, P.RED);
                c.fill(u0, 0, v0 + 20, u1, 0, v1, P.SMOOTH); Kit.helipad(c, mu, v1 - 8, 0); c.mark("loot", u0 + 2, 1, v0 + 2).with("table", "med"); c.set(u0 + 2, 1, v0 + 2, P.CHEST);
            }
            case 1 -> {   // the garage: a workshop with a lift and tools, a yard to park in
                c.fill(u0, 0, v0, u1, 0, v1, P.ASPHALT); Kit.shed(c, u0, v0, u1, v0 + 20, 0, 8, P.BRICKS, P.STEEL_FLOOR, P.SMOOTH, 4, 9, 6);
                for (int u = u0 + 5; u < u1 - 4; u += 8) c.fill(u, 0, v0 + 24, u, 0, v1 - 2, P.WHITE_LINE);
                c.set(u0 + 2, 1, v0 + 2, P.ANVIL); c.set(u0 + 3, 1, v0 + 2, P.SMITHING); c.set(u0 + 4, 1, v0 + 2, P.CRAFTING); c.set(u0 + 5, 1, v0 + 2, P.CHEST); c.mark("loot", u0 + 5, 1, v0 + 2).with("table", "parts");
            }
            case 2 -> {   // fuel: a canopy over the pumps, tanks behind, a little shop
                c.fill(u0, 0, v0, u1, 0, v1, P.ASPHALT); c.fill(u0 + 4, 6, v0 + 14, u1 - 4, 6, v0 + 30, P.WHITE); c.walls(u0 + 4, 6, v0 + 14, u1 - 4, 6, v0 + 30, P.RED);
                for (int[] q : new int[][]{{u0 + 6, v0 + 16}, {u1 - 6, v0 + 16}, {u0 + 6, v0 + 28}, {u1 - 6, v0 + 28}}) c.fill(q[0], 1, q[1], q[0], 5, q[1], P.IRON);
                for (int u = u0 + 12; u <= u1 - 12; u += 8) { c.fill(u, 1, v0 + 22, u, 2, v0 + 22, P.RED); c.set(u, 5, v0 + 22, P.SEA_LANTERN); }
                Kit.house(c, u0 + 2, v0, u0 + 16, v0 + 9, 0, 1, Civ.block(land, s).win(2, 2, P.PANE), s, S); Kit.tank(c, u1 - 8, v0 + 6, 0, 4, 6, P.WHITE, P.RED);
                c.mark("entity", mu, 1, v0 + 24).with("id", "monolith_f35b:refinery").with("yaw", c.yaw(S)).with("stock", 24);
            }
            case 3 -> {   // the barracks of the land's own men, with a yard
                Kit.Style b = Mil.barrack(); Kit.house(c, u0, v0, u1, v0 + 14, 0, 2, b, s, S); c.fill(u0, 0, v0 + 18, u1, 0, v1, P.SMOOTH); Kit.flag(c, mu, mv + 4, 0, 11, f[0], f[1], f[2]);
                Kit.fenceBox(c, u0, v0 + 17, u1, v1, 0, 2, P.CHAIN_FENCE, P.CONC_WALL); c.clear(mu - 1, 1, v1, mu + 1, 3, v1);
                c.mark("garrison", mu, 1, v0 + 7).with("size", 8).with("radius", 24).with("hostile", 0).with("army", Civ.army(land)).with("kit", "").with("crew", 0);
            }
            case 4 -> {   // a school or an office with a clock
                Kit.Style a = Civ.block(land, s + 5); int top = Kit.house(c, u0 + 4, v0 + 6, u1 - 4, v1 - 6, 0, 3, a, s, S); c.fill(mu - 1, top + 1, mv - 1, mu + 1, top + 5, mv + 1, a.wall); c.set(mu, top + 4, mv + 2, P.SEA_LANTERN); Civ.garden(c, u0, v0, u1, v0 + 4, land, s);
            }
            case 5 -> {   // stores
                c.fill(u0, 0, v0, u1, 0, v1, P.SMOOTH); Kit.shed(c, u0, v0, mu - 2, v1, 0, 7, P.BRICKS, P.STEEL_FLOOR, P.SMOOTH, 2, 7, 5); Kit.containers(c, mu + 4, v0 + 2, u1 - 1, v1 - 2, 0, s);
                c.set(u0 + 2, 1, v0 + 2, P.CHEST); c.mark("loot", u0 + 2, 1, v0 + 2).with("table", "food");
            }
            case 6 -> {   // a place of worship or of memory, as the land has it
                c.fill(u0, 0, v0, u1, 0, v1, P.GRASS); Civ.garden(c, u0 + 1, v0 + 1, u1 - 1, v1 - 1, land, s);
                Kit.Style a = Civ.house(land, s); a.roofKind = 2; a.win(3, 3, P.PANE_BLUE); int top = Kit.house(c, mu - 7, mv - 9, mu + 7, mv + 9, 0, 2, a, s, S);
                c.fill(mu - 2, top, mv - 2, mu + 2, top + 8, mv + 2, a.wall); c.clear(mu - 1, top + 1, mv - 1, mu + 1, top + 7, mv + 1);
                if (land == Geo.RU || land == Geo.UA) { c.ball(mu, top + 11, mv, 3, 0, false, P.GOLD); c.fill(mu, top + 14, mv, mu, top + 16, mv, P.GOLD); } else if (land == Geo.CN) { for (int k = 0; k < 3; k++) { c.fill(mu - 5 + k, top + 9 + k * 3, mv - 5 + k, mu + 5 - k, top + 9 + k * 3, mv + 5 - k, P.DARK_PRISMARINE); c.fill(mu - 3 + k, top + 10 + k * 3, mv - 3 + k, mu + 3 - k, top + 11 + k * 3, mv + 3 - k, P.TERRA_RED); } }
                else { for (int k = 0; k < 6; k++) c.fill(mu - 2 + k / 2, top + 9 + k, mv - 2 + k / 2, mu + 2 - k / 2, top + 9 + k, mv + 2 - k / 2, land == Geo.IL ? P.SANDSTONE_CUT : P.DEEP_TILES); }
            }
            default -> {  // a block of flats with a playground
                Kit.Style a = Civ.block(land, s); Kit.house(c, u0, v0, u1, v0 + 13, 0, 5, a, s, S); Civ.garden(c, u0 + 1, v0 + 17, u1 - 1, v1 - 1, land, s);
            }
        }
    }

    /**
     * What stands on the airfield of a peaceful town: a transport and an old fighter beside the strip, their noses to it, a helicopter on the pad by the tower
     * and one of the rescuers on the pad of the hospital. They come after the traders, last of all, and the plan draws nothing for them either.
     */
    private void parked(Canvas c) {
        int v = -R - 26 + 9; boolean west = land == Geo.IL || land == Geo.US || land == Geo.GB || land == Geo.DE || land == Geo.FR;
        c.mark("vehicle", -30, 1, v + 1).with("id", "an2").with("yaw", c.yaw(N)).with("group", "air");
        c.mark("vehicle", -4, 1, v).with("id", west ? "f16" : "mig21").with("yaw", c.yaw(N)).with("group", "air");
        c.mark("vehicle", 20, 2, v).with("id", west ? "uh60" : "mi8").with("yaw", c.yaw(N)).with("group", "air");
        int[] h = hospital(); if (h != null) c.mark("vehicle", h[0], 2, h[1]).with("id", "ka32").with("yaw", c.yaw(S)).with("group", "air");
    }
    /** Where the pad of the hospital is: its lot is dealt out among the twelve round the square, see {@link #lot}. */
    private int[] hospital() {
        int k = 0;
        for (int idx = 0; idx < 16; idx++) { int i = idx % 4 - 2, j = idx / 4 - 2; if (Math.max(i < 0 ? -i - 1 : i, j < 0 ? -j - 1 : j) != 1) continue; if (SPECIAL[Math.floorMod(k++ + (seed >>> 3), 12)] == 0) return new int[]{(i * grid + 7 + (i + 1) * grid - 7) / 2, (j + 1) * grid - 7 - 8}; }
        return null;
    }

    /** A strip to land on beside the capital, a shed and a tower. */
    private void airstrip(Canvas c) {
        int v0 = -R - 52, v1 = -R - 26; if (!c.near(-R - 62, v0 - 10, R + 62, -R - 8)) return;
        Kit.runway(c, -R - 50, R + 50, v0, v1, 0);
        c.fill(-40, 0, v1 + 1, -20, 0, -R - 1, P.ASPHALT); c.fill(-90, 0, v1 + 4, 60, 0, v1 + 14, P.SMOOTH);
        Kit.hangar(c, -86, v1 + 16 - 2, -56, v1 + 16 + 14, 0, 9, P.CONC, P.SMOOTH, E, true); Kit.control(c, 50, v1 + 9, 0, 16, P.CONC, P.GLASS_CYAN);
        Kit.helipad(c, 20, v1 + 9, 0);
    }
    /** Posts along the border of the peace, so that everybody sees where it ends. */
    private void edge(Canvas c) {
        for (int u = -hu; u <= hu; u += 16) for (int v : new int[]{-hv, hv}) post(c, u, v);
        for (int v = -hv; v <= hv; v += 16) for (int u : new int[]{-hu, hu}) post(c, u, v);
    }
    private void post(Canvas c, int u, int v) {
        if (!c.in(u, v)) return;
        if (!c.old) { double[] r = layout.roads.by(c.wx(u, v), c.wz(u, v)); if (r != null && r[0] <= r[2] + Roads.VERGE + 1) return; }       // the map 1.2.0 stood a post on the road where the road crosses the border
        int g = Mil.groundAbove(c, u, v); if (g < Mil.sea(c) - 2) return; g = Math.max(g, Mil.sea(c) + 1);
        if (!c.old) { short on = c.get(u, g - 1, v); if (on == P.ASPHALT || on == P.ASPHALT_WORN || on == P.WHITE_LINE) return; }               // nor on the runway, which is longer than the peace is wide
        c.fill(u, g, v, u, g + 2, v, B.b("lime_concrete")); c.set(u, g + 3, v, P.SEA_LANTERN);
    }

    /** Quays round a basin, two piers, sheds, a crane and a light at the mouth. */
    private void harbour(Canvas c) {
        int q = quay(); if (!c.near(-156, R, 156, q + 110)) return;
        int sea = Mil.sea(c);
        c.fill(-120, 0, q + 26, 120, 0, q + 26, P.YELLOW_C); for (int u = -112; u <= 112; u += 14) c.set(u, 1, q + 25, P.IRON);
        Kit.shed(c, -140, q + 2, -80, q + 20, 0, 7, P.BRICKS, P.STEEL_FLOOR, P.SMOOTH, 4, 7, 5); Kit.shed(c, 80, q + 2, 140, q + 20, 0, 7, P.TERRA_CYAN, P.STEEL_FLOOR, P.SMOOTH, 4, 7, 5);
        Kit.containers(c, -60, q + 4, -10, q + 18, 0, seed); Kit.crane(c, 20, 34, q + 22, 0, 18, 12); for (int u = -130; u <= 130; u += 26) Kit.lamp(c, u, q + 22, 0, 7);
        for (int u0 : new int[]{-50, 40}) { c.fill(u0, sea - 10, q + 27, u0 + 9, 0, q + 80, P.STONE_BRICKS); c.fill(u0, 0, q + 27, u0 + 9, 0, q + 80, P.SMOOTH); for (int v = q + 34; v <= q + 78; v += 11) { c.set(u0, 1, v, P.IRON); c.set(u0 + 9, 1, v, P.IRON); } Kit.lamp(c, u0 + 4, q + 78, 0, 6); }
        // the light at the mouth
        for (int u : new int[]{-135, 135}) { c.disc(u, q + 92, 1, 16, 3.2, P.WHITE); c.ring(u, q + 92, 6, 7, 3.2, 0, P.RED); c.ring(u, q + 92, 12, 13, 3.2, 0, P.RED); c.disc(u, q + 92, 17, 17, 4.2, P.SMOOTH); c.disc(u, q + 92, 18, 19, 1.6, P.SEA_LANTERN); c.disc(u, q + 92, 20, 20, 2.6, P.RED); }
        c.mark("dock", 0, 1, q + 20).with("name", name);
    }
}
