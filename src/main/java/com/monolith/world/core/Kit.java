package com.monolith.world.core;

import static com.monolith.world.core.Canvas.*;

/** The builder's hands: houses, halls, towers, tanks, walls and roads, drawn on a canvas. Everything here is used by more than one kind of place. */
public final class Kit {
    private Kit() { }

    /** How a house looks. */
    public static final class Style {
        public short wall = P.CONC, band = P.CONC, floor = P.SMOOTH, roof = P.PLATE, trim = P.CONC, pane = P.PANE, light = P.SEA_LANTERN, corner = 0, base = 0;
        public String stairs = P.CONC_STAIRS, eaves = "stone_brick_stairs[facing=%s]", door = "";
        /** Not null: the windows are firing slits of this block, turned outwards. */
        public String slit;
        /** 0 flat with a parapet, 1 gabled, 2 a pyramid, 3 flat without a way up. */
        public int roofKind;
        public int fh = 4, win = 1, step = 3;
        public boolean balcony, shutters, furnished = true;
        public Style wall(short w, short band) { wall = w; this.band = band; return this; }
        public Style roof(int kind, short block, String eaves) { roofKind = kind; roof = block; if (eaves != null) this.eaves = eaves; return this; }
        public Style win(int h, int step, short pane) { win = h; this.step = step; this.pane = pane; return this; }
        public Style door(String d) { door = d; return this; }
        public Style inside(short floor, short light, String stairs) { this.floor = floor; this.light = light; if (stairs != null) this.stairs = stairs; return this; }
        public Style trim(short t) { trim = t; return this; }
        public Style corner(short c) { corner = c; return this; }
        public Style base(short b) { base = b; return this; }
    }

    private static final String OAK_DOOR = "oak_door[facing=%s,half=lower,hinge=left,open=false]|", OAK_DOOR_UP = "oak_door[facing=%s,half=upper,hinge=left,open=false]|";

    /**
     * A house of several floors on a rectangle: floor slabs, walls with windows, a doorway, stairs a soldier can climb from the
     * ground to the roof, lamps in the ceilings. y0 is the level of the ground floor's slab. doorSide: N, E, S or W, or -1 for none.
     * Returns the height of the roof slab.
     */
    public static int house(Canvas c, int u0, int v0, int u1, int v1, int y0, int floors, Style st, int seed, int doorSide) {
        if (u0 > u1) { int t = u0; u0 = u1; u1 = t; } if (v0 > v1) { int t = v0; v0 = v1; v1 = t; }
        int top = y0 + floors * st.fh;
        if (!c.touches(u0 - 2, v0 - 2, u1 + 2, v1 + 2)) return top;
        int w = u1 - u0, d = v1 - v0; boolean stairs = st.roofKind != 3 && w >= 5 && d >= 8 && (floors > 1 || st.roofKind == 0);
        for (int k = 0; k < floors; k++) {
            int y = y0 + k * st.fh;
            c.fill(u0, y, v0, u1, y, v1, st.floor); c.walls(u0, y, v0, u1, y, v1, st.band);
            c.clear(u0 + 1, y + 1, v0 + 1, u1 - 1, y + st.fh - 1, v1 - 1);
            c.walls(u0, y + 1, v0, u1, y + st.fh - 1, v1, k == 0 && st.base != 0 ? st.base : st.wall);
            if (k == 0 && st.base != 0 && st.fh > 2) c.walls(u0, y + 2, v0, u1, y + st.fh - 1, v1, st.wall);
            // windows
            int wy0 = y + 2, wy1 = Math.min(y + st.fh - 1, y + 1 + st.win);
            for (int i = u0 + 2; i <= u1 - 2; i++) if (st.step == 1 || (i - u0) % st.step == st.step - 1) { c.fill(i, wy0, v0, i, wy1, v0, st.slit != null ? c.f(st.slit, N) : st.pane); c.fill(i, wy0, v1, i, wy1, v1, st.slit != null ? c.f(st.slit, S) : st.pane); }
            for (int j = v0 + 2; j <= v1 - 2; j++) if (st.step == 1 || (j - v0) % st.step == st.step - 1) { c.fill(u0, wy0, j, u0, wy1, j, st.slit != null ? c.f(st.slit, W) : st.pane); c.fill(u1, wy0, j, u1, wy1, j, st.slit != null ? c.f(st.slit, E) : st.pane); }
            if (st.balcony && k > 0 && d >= 7) for (int j = v0 + 2; j <= v1 - 3; j += 6) if (Nz.rnd(j, k, seed) < 0.7f) { c.fill(u1 + 1, y, j, u1 + 1, y, j + 2, st.floor); c.fill(u1 + 1, y + 1, j, u1 + 1, y + 1, j + 2, P.IRON_BARS); c.clear(u1, y + 1, j + 1, u1, y + 2, j + 1); }
            // lamps in the ceiling
            for (int j = v0 + 2; j <= v1 - 2; j += 5) for (int i = u0 + 2; i <= u1 - 2; i += 5) c.set(i, y + st.fh, j, st.light);
        }
        if (st.corner != 0) for (int[] q : new int[][]{{u0, v0}, {u1, v0}, {u0, v1}, {u1, v1}}) c.fill(q[0], y0 + 1, q[1], q[0], top, q[1], st.corner);
        // the roof
        switch (st.roofKind) {
            case 1 -> {
                c.fill(u0, top, v0, u1, top, v1, st.floor); c.walls(u0, top, v0, u1, top, v1, st.band);
                boolean alongU = w >= d; int half = (alongU ? d : w) / 2 + 1;
                for (int j = 0; j <= half + 1; j++) {
                    int a = -1 + j, y = top + j;                                        // a block of eaves beyond the wall
                    if (alongU) { int va = v0 + a, vb = v1 - a; if (va > vb) break; if (va == vb) { c.fill(u0 - 1, y, va, u1 + 1, y, va, st.roof); break; }
                        c.fill(u0 - 1, y, va, u1 + 1, y, va, c.f(st.eaves, S)); c.fill(u0 - 1, y, vb, u1 + 1, y, vb, c.f(st.eaves, N)); if (j > 0 && vb - va > 1) { c.fill(u0, y, va + 1, u0, y, vb - 1, st.wall); c.fill(u1, y, va + 1, u1, y, vb - 1, st.wall); }
                    } else { int ua = u0 + a, ub = u1 - a; if (ua > ub) break; if (ua == ub) { c.fill(ua, y, v0 - 1, ua, y, v1 + 1, st.roof); break; }
                        c.fill(ua, y, v0 - 1, ua, y, v1 + 1, c.f(st.eaves, E)); c.fill(ub, y, v0 - 1, ub, y, v1 + 1, c.f(st.eaves, W)); if (j > 0 && ub - ua > 1) { c.fill(ua + 1, y, v0, ub - 1, y, v0, st.wall); c.fill(ua + 1, y, v1, ub - 1, y, v1, st.wall); } }
                }
            }
            case 2 -> { c.fill(u0, top, v0, u1, top, v1, st.floor); for (int j = 0; ; j++) { int ua = u0 - 1 + j, ub = u1 + 1 - j, va = v0 - 1 + j, vb = v1 + 1 - j; if (ua > ub || va > vb) break; c.fill(ua, top + j, va, ub, top + j, vb, st.roof); if (j > 0 && ub - ua > 1 && vb - va > 1) c.clear(ua + 1, top + j, va + 1, ub - 1, top + j, vb - 1); if (ub - ua <= 1 || vb - va <= 1) break; } }
            default -> { c.fill(u0, top, v0, u1, top, v1, st.roof); c.walls(u0, top + 1, v0, u1, top + 1, v1, st.trim); }
        }
        // the stairs: two lanes side by side in the north-west corner, one flight a floor, there and back
        if (stairs) {
            int last = st.roofKind == 0 ? floors : floors - 1;
            for (int k = 0; k < last; k++) {
                int y = y0 + k * st.fh, lane = k & 1, u = u0 + 1 + lane;
                for (int i = 0; i < st.fh; i++) { int v = lane == 0 ? v0 + 2 + i : v0 + 1 + st.fh - i; c.set(u, y + 1 + i, v, c.f(st.stairs, lane == 0 ? S : N)); c.clear(u, y + 2 + i, v, u, y + st.fh + 2, v); }
            }
        }
        // the way in
        if (doorSide >= 0) {
            int du = du(doorSide), dv = dv(doorSide), u = du == 0 ? (u0 + u1) / 2 : du > 0 ? u1 : u0, v = dv == 0 ? (v0 + v1) / 2 : dv > 0 ? v1 : v0;
            if (du == 0 && u <= u0 + 3 && stairs) u = Math.min(u1 - 2, u0 + 5);
            c.clear(u, y0 + 1, v, u, y0 + 2, v);
            if (!st.door.isEmpty()) { c.set(u, y0 + 1, v, c.f(st.door.replace("half=upper", "half=lower"), doorSide)); c.set(u, y0 + 2, v, c.f(st.door.replace("half=lower", "half=upper"), doorSide)); }
            c.set(u + du, y0, v + dv, st.floor);
        }
        if (st.furnished) for (int k = 0; k < floors; k++) furnish(c, u0 + 1, v0 + 1, u1 - 1, v1 - 1, y0 + k * st.fh + 1, seed + k * 17, stairs);
        return top;
    }
    public static final String DOOR = "oak_door[facing=%s,half=lower,hinge=left,open=false]", SPRUCE_DOOR = "spruce_door[facing=%s,half=lower,hinge=left,open=false]", DARK_DOOR = "dark_oak_door[facing=%s,half=lower,hinge=left,open=false]", IRON_DOOR = "iron_door[facing=%s,half=lower,hinge=left,open=false]";

    private static final short[] STUFF = B.all("crafting_table", "bookshelf", "barrel[facing=up]", "smithing_table", "cartography_table", "loom[facing=north]", "composter", "white_wool", "note_block", "fletching_table");
    /** A few things along the walls, so that a room is not a bare box. */
    static void furnish(Canvas c, int u0, int v0, int u1, int v1, int y, int seed, boolean stairs) {
        if (u1 - u0 < 3 || v1 - v0 < 3) return;
        for (int i = u0; i <= u1; i++) for (int j = v0; j <= v1; j++) {
            boolean edge = i == u0 || i == u1 || j == v0 || j == v1; if (!edge) continue;
            if (stairs && i <= u0 + 2 && j <= v0 + 7) continue;
            float r = Nz.rnd(i, j, seed);
            if (r < 0.10f && c.get(i, y, j) == 0) c.set(i, y, j, STUFF[(Nz.hash(i, j, seed + 1) >>> 8) % STUFF.length]);
        }
    }

    // ------------------------------------------------------------------ halls
    /**
     * A hall with a round roof and one end open: a hangar for aircraft, a shed for tanks. Along u when alongU; the open end is the mouth side.
     */
    public static void hangar(Canvas c, int u0, int v0, int u1, int v1, int y0, int rise, short shell, short floor, int mouth, boolean lamps) {
        if (u0 > u1) { int t = u0; u0 = u1; u1 = t; } if (v0 > v1) { int t = v0; v0 = v1; v1 = t; }
        if (!c.touches(u0 - 1, v0 - 1, u1 + 1, v1 + 1)) return;
        boolean alongU = mouth == E || mouth == W; int span = alongU ? v1 - v0 : u1 - u0; double half = span / 2.0;
        int[] hh = new int[span + 1]; for (int a = 0; a <= span; a++) { double t = (a - half) / half; hh[a] = Math.max(1, (int) Math.round(rise * Math.sqrt(Math.max(0, 1 - t * t * t * t)))); }
        c.fill(u0, y0, v0, u1, y0, v1, floor);
        int back = alongU ? (mouth == E ? u0 : u1) : (mouth == S ? v0 : v1);
        for (int a = 0; a <= span; a++) {
            int h = hh[a], o = a < half ? a - 1 : a + 1, hn = o < 0 || o > span ? 0 : hh[o], from = Math.min(h, hn + 1);
            if (alongU) { int v = v0 + a; if (from > 1) c.clear(u0, y0 + 1, v, u1, y0 + from - 1, v); c.fill(u0, y0 + from, v, u1, y0 + h, v, shell); c.fill(back, y0 + 1, v, back, y0 + h, v, shell); }
            else { int u = u0 + a; if (from > 1) c.clear(u, y0 + 1, v0, u, y0 + from - 1, v1); c.fill(u, y0 + from, v0, u, y0 + h, v1, shell); c.fill(u, y0 + 1, back, u, y0 + h, back, shell); }
        }
        if (lamps) { if (alongU) for (int u = u0 + 3; u <= u1 - 3; u += 6) c.set(u, y0 + rise, (v0 + v1) / 2, P.SEA_LANTERN); else for (int v = v0 + 3; v <= v1 - 3; v += 6) c.set((u0 + u1) / 2, y0 + rise, v, P.SEA_LANTERN); }
    }
    /** A big shed with straight walls and a low double-pitched roof; doors: bit N=1, E=2, S=4, W=8 opens a gate in that wall. */
    public static void shed(Canvas c, int u0, int v0, int u1, int v1, int y0, int h, short wall, short roof, short floor, int doors, int doorW, int doorH) {
        if (u0 > u1) { int t = u0; u0 = u1; u1 = t; } if (v0 > v1) { int t = v0; v0 = v1; v1 = t; }
        if (!c.touches(u0 - 1, v0 - 1, u1 + 1, v1 + 1)) return;
        c.fill(u0, y0, v0, u1, y0, v1, floor); c.clear(u0 + 1, y0 + 1, v0 + 1, u1 - 1, y0 + h + 8, v1 - 1); c.walls(u0, y0 + 1, v0, u1, y0 + h, v1, wall);
        boolean alongU = u1 - u0 >= v1 - v0; int span = alongU ? v1 - v0 : u1 - u0;
        for (int a = 0; a <= span; a++) { int r = h + 1 + Math.min(a, span - a) / 4; if (alongU) { c.fill(u0, y0 + r, v0 + a, u1, y0 + r, v0 + a, roof); c.fill(u0, y0 + h + 1, v0 + a, u0, y0 + r, v0 + a, wall); c.fill(u1, y0 + h + 1, v0 + a, u1, y0 + r, v0 + a, wall); } else { c.fill(u0 + a, y0 + r, v0, u0 + a, y0 + r, v1, roof); c.fill(u0 + a, y0 + h + 1, v0, u0 + a, y0 + r, v0, wall); c.fill(u0 + a, y0 + h + 1, v1, u0 + a, y0 + r, v1, wall); } }
        // a band of windows under the eaves and lamps under the roof
        for (int u = u0 + 3; u <= u1 - 3; u += 4) { c.fill(u, y0 + h - 1, v0, u + 1, y0 + h - 1, v0, P.PANE); c.fill(u, y0 + h - 1, v1, u + 1, y0 + h - 1, v1, P.PANE); }
        for (int v = v0 + 3; v <= v1 - 3; v += 4) { c.fill(u0, y0 + h - 1, v, u0, y0 + h - 1, v + 1, P.PANE); c.fill(u1, y0 + h - 1, v, u1, y0 + h - 1, v + 1, P.PANE); }
        for (int v = v0 + 4; v <= v1 - 4; v += 7) for (int u = u0 + 4; u <= u1 - 4; u += 7) c.set(u, y0 + h + (alongU ? Math.min(v - v0, v1 - v) : Math.min(u - u0, u1 - u)) / 4, v, P.SEA_LANTERN);
        int mu = (u0 + u1) / 2, mv = (v0 + v1) / 2, hw = doorW / 2;
        if ((doors & 1) != 0) c.clear(mu - hw, y0 + 1, v0, mu + hw, y0 + doorH, v0); if ((doors & 4) != 0) c.clear(mu - hw, y0 + 1, v1, mu + hw, y0 + doorH, v1);
        if ((doors & 2) != 0) c.clear(u1, y0 + 1, mv - hw, u1, y0 + doorH, mv + hw); if ((doors & 8) != 0) c.clear(u0, y0 + 1, mv - hw, u0, y0 + doorH, mv + hw);
    }

    // ------------------------------------------------------------------ towers and tanks
    /** A round tank for fuel with a rail round the top; band: a stripe of another colour. */
    public static void tank(Canvas c, int u, int v, int y0, double r, int h, short shell, short band) {
        int q = (int) Math.ceil(r) + 1; if (!c.touches(u - q, v - q, u + q, v + q)) return;
        c.disc(u, v, y0, y0 + h, r, shell); c.ring(u, v, y0 + h - 2, y0 + h - 2, r, r - 0.8, band); c.ring(u, v, y0 + h + 1, y0 + h + 1, r, r - 0.8, P.IRON_BARS);
        c.set(u, y0 + h + 1, v, P.LIGHTNING_ROD);
        for (int y = y0 + 1; y <= y0 + h; y++) c.set(u + (int) Math.ceil(r) + 1, y, v, c.f("ladder[facing=%s]", E));
    }
    /** A ball on legs: gas. */
    public static void sphere(Canvas c, int u, int v, int y0, int r, short shell) {
        if (!c.touches(u - r - 1, v - r - 1, u + r + 1, v + r + 1)) return;
        c.ball(u, y0 + r + 2, v, r, 0, false, shell);
        for (int[] q : new int[][]{{-r + 1, -r + 1}, {r - 1, -r + 1}, {-r + 1, r - 1}, {r - 1, r - 1}}) c.fill(u + q[0], y0 + 1, v + q[1], u + q[0], y0 + r + 1, v + q[1], P.IRON);
        c.ring(u, v, y0 + r + 2, y0 + r + 2, r + 0.6, r - 0.2, P.REDWHITE);
    }
    /** A factory chimney, banded red and white at the top. */
    public static void chimney(Canvas c, int u, int v, int y0, int h, double r) {
        int q = (int) Math.ceil(r) + 1; if (!c.touches(u - q, v - q, u + q, v + q)) return;
        for (int y = 0; y <= h; y++) { double rr = r * (1 - 0.45 * y / h); short s = y > h - 12 ? ((h - y) / 3 % 2 == 0 ? P.REDWHITE : P.WHITE) : P.CONC; c.ring(u, v, y0 + y, y0 + y, rr, Math.max(0, rr - 1.1), s); }
        c.set(u, y0 + h + 1, v, P.ALARM);
    }
    /** The waisted tower of a power station. */
    public static void cooling(Canvas c, int u, int v, int y0, int h, double r) {
        int q = (int) Math.ceil(r) + 1; if (!c.touches(u - q, v - q, u + q, v + q)) return;
        for (int y = 0; y <= h; y++) { double t = (double) y / h, rr = r * (0.62 + 0.38 * (t - 0.72) * (t - 0.72) / 0.5184); c.ring(u, v, y0 + y, y0 + y, rr, rr - 1.1, y % 9 == 8 ? P.PLATE : P.CONC); }
    }
    /** A mast of steel bars with red lamps: radio. */
    public static void mast(Canvas c, int u, int v, int y0, int h) {
        if (!c.touches(u - 3, v - 3, u + 3, v + 3)) return;
        for (int y = 1; y <= h; y++) { int s = y < h * 0.55 ? 1 : 0; short b = y / 4 % 2 == 0 ? P.REDWHITE : P.WHITE;
            if (s == 1) { c.set(u - 1, y0 + y, v - 1, P.IRON_BARS); c.set(u + 1, y0 + y, v - 1, P.IRON_BARS); c.set(u - 1, y0 + y, v + 1, P.IRON_BARS); c.set(u + 1, y0 + y, v + 1, P.IRON_BARS); if (y % 6 == 0) c.fill(u - 1, y0 + y, v - 1, u + 1, y0 + y, v + 1, b); }
            c.set(u, y0 + y, v, s == 1 && y % 6 != 0 ? P.IRON_BARS : y % 6 == 0 ? b : P.IRON_BARS); }
        c.set(u, y0 + h + 1, v, P.ALARM); c.set(u, y0 + h + 2, v, P.LIGHTNING_ROD);
    }
    /** A watchtower on four legs with a roofed platform behind sandbags and a ladder. Returns the level of the platform. */
    public static int watchtower(Canvas c, int u, int v, int y0, int h, short leg, short deck, short roof) {
        if (!c.touches(u - 4, v - 4, u + 4, v + 4)) return y0 + h;
        for (int[] q : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) c.fill(u + q[0], y0 + 1, v + q[1], u + q[0], y0 + h + 3, v + q[1], leg);
        c.fill(u - 3, y0 + h, v - 3, u + 3, y0 + h, v + 3, deck); c.walls(u - 3, y0 + h + 1, v - 3, u + 3, y0 + h + 1, v + 3, P.SANDBAG);
        c.fill(u - 3, y0 + h + 4, v - 3, u + 3, y0 + h + 4, v + 3, roof); c.set(u, y0 + h + 3, v, P.LANTERN_HANG);
        for (int y = y0 + 1; y <= y0 + h; y++) c.set(u - 1, y, v - 2, c.f("ladder[facing=%s]", E));
        for (int y = y0 + 2; y < y0 + h; y += 3) { c.fill(u - 1, y, v + 2, u + 1, y, v + 2, P.IRON_BARS); c.fill(u + 2, y, v - 1, u + 2, y, v + 1, P.IRON_BARS); }
        return y0 + h;
    }
    /** The tower of an airfield or a port: a shaft with a glass cab on top. */
    public static void control(Canvas c, int u, int v, int y0, int h, short shaft, short cab) {
        if (!c.touches(u - 5, v - 5, u + 5, v + 5)) return;
        c.fill(u - 2, y0, v - 2, u + 2, y0 + h, v + 2, shaft); c.clear(u - 1, y0 + 1, v - 1, u + 1, y0 + h - 1, v + 1); c.clear(u, y0 + 1, v + 2, u, y0 + 2, v + 2);
        for (int y = y0 + 1; y < y0 + h + 1; y++) c.set(u - 1, y, v - 1, c.f("ladder[facing=%s]", S)); c.set(u - 1, y0 + h, v - 1, B.AIR); c.set(u - 1, y0 + h, v - 1, c.f("ladder[facing=%s]", S));
        for (int y = y0 + 6; y < y0 + h - 2; y += 6) { c.set(u + 2, y, v, P.PANE); c.set(u - 2, y, v, P.PANE); c.set(u, y, v - 2, P.PANE); }
        c.fill(u - 4, y0 + h, v - 4, u + 4, y0 + h, v + 4, shaft); c.set(u - 1, y0 + h, v - 1, c.f("ladder[facing=%s]", S));
        c.walls(u - 4, y0 + h + 1, v - 4, u + 4, y0 + h + 1, v + 4, shaft); c.walls(u - 4, y0 + h + 2, v - 4, u + 4, y0 + h + 3, v + 4, cab); c.fill(u - 5, y0 + h + 4, v - 5, u + 5, y0 + h + 4, v + 5, shaft);
        c.set(u, y0 + h + 4, v, P.SEA_LANTERN); c.set(u, y0 + h + 5, v, P.ALARM); c.set(u + 3, y0 + h + 5, v + 3, P.LIGHTNING_ROD); c.set(u, y0 + h + 1, v, c.f(P.DESK, N)); c.set(u + 2, y0 + h + 1, v - 3, c.f(P.RADIO, S));
    }
    /** A radar: a white ball on a concrete drum. */
    public static void radome(Canvas c, int u, int v, int y0, int r, int foot) {
        if (!c.touches(u - r - 1, v - r - 1, u + r + 1, v + r + 1)) return;
        c.disc(u, v, y0, y0 + foot, r * 0.7, P.CONC); c.ball(u, y0 + foot + r - 1, v, r, r - 1.2, false, P.WHITE); c.ring(u, v, y0 + foot + 1, y0 + foot + 1, r * 0.7 + 1, r * 0.7 - 0.5, P.IRON_BARS);
    }

    // ------------------------------------------------------------------ walls and fences
    /** A fence along a straight line with a post every few blocks; lamp: a light on every fourth post. */
    public static void fence(Canvas c, int u0, int v0, int u1, int v1, int y0, int h, short mesh, short post) {
        if (!c.touches(u0, v0, u1, v1)) return;
        int n = Math.max(Math.abs(u1 - u0), Math.abs(v1 - v0)), su = Integer.signum(u1 - u0), sv = Integer.signum(v1 - v0);
        for (int i = 0; i <= n; i++) { int u = u0 + su * i, v = v0 + sv * i; boolean p = i % 5 == 0 || i == n; c.fill(u, y0 + 1, v, u, y0 + h, v, p ? post : mesh); }
    }
    public static void fenceBox(Canvas c, int u0, int v0, int u1, int v1, int y0, int h, short mesh, short post) { fence(c, u0, v0, u1, v0, y0, h, mesh, post); fence(c, u0, v1, u1, v1, y0, h, mesh, post); fence(c, u0, v0, u0, v1, y0, h, mesh, post); fence(c, u1, v0, u1, v1, y0, h, mesh, post); }
    /** A lamp on a pole. */
    public static void lamp(Canvas c, int u, int v, int y0, int h) {
        if (!c.in(u, v)) return; c.fill(u, y0 + 1, v, u, y0 + h, v, P.CONC_WALL); c.set(u, y0 + h + 1, v, P.SEA_LANTERN);
    }
    /** A flag on a pole: three colours top to bottom, or one. */
    public static void flag(Canvas c, int u, int v, int y0, int h, short a, short b, short d) {
        if (!c.touches(u, v, u + 5, v)) return; c.fill(u, y0 + 1, v, u, y0 + h, v, P.IRON_BARS); c.fill(u + 1, y0 + h, v, u + 4, y0 + h, v, a); c.fill(u + 1, y0 + h - 1, v, u + 4, y0 + h - 1, v, b); c.fill(u + 1, y0 + h - 2, v, u + 4, y0 + h - 2, v, d);
    }

    // ------------------------------------------------------------------ on the ground
    /** A strip of asphalt along u or v with a broken white line down the middle. */
    public static void street(Canvas c, int u0, int v0, int u1, int v1, int y, boolean lines) {
        if (u0 > u1) { int t = u0; u0 = u1; u1 = t; } if (v0 > v1) { int t = v0; v0 = v1; v1 = t; }
        if (!c.touches(u0, v0, u1, v1)) return;
        c.fill(u0, y, v0, u1, y, v1, P.ASPHALT);
        if (!lines) return;
        if (u1 - u0 >= v1 - v0) { int m = (v0 + v1) / 2; for (int u = u0; u <= u1; u++) if (Math.floorMod(u, 8) < 4) c.set(u, y, m, P.WHITE_LINE); }
        else { int m = (u0 + u1) / 2; for (int v = v0; v <= v1; v++) if (Math.floorMod(v, 8) < 4) c.set(m, y, v, P.WHITE_LINE); }
    }
    /** A runway along u: threshold bars, a centre line, numbers left to the eye, lights along the edges. */
    public static void runway(Canvas c, int u0, int u1, int v0, int v1, int y) {
        if (!c.touches(u0 - 2, v0 - 2, u1 + 2, v1 + 2)) return;
        c.fill(u0, y, v0, u1, y, v1, P.ASPHALT); int m = (v0 + v1) / 2;
        for (int u = u0 + 30; u <= u1 - 30; u++) if (Math.floorMod(u - u0, 24) < 12) c.fill(u, y, m, u, y, m, P.WHITE_LINE);
        for (int v = v0 + 2; v <= v1 - 2; v += 3) { c.fill(u0 + 6, y, v, u0 + 18, y, v + 1, P.WHITE_LINE); c.fill(u1 - 18, y, v, u1 - 6, y, v + 1, P.WHITE_LINE); }
        c.fill(u0, y, v0 + 1, u1, y, v0 + 1, P.WHITE_LINE); c.fill(u0, y, v1 - 1, u1, y, v1 - 1, P.WHITE_LINE);
        for (int u = u0; u <= u1; u += 12) { c.set(u, y + 1, v0 - 1, P.LIGHT_WHITE); c.set(u, y + 1, v1 + 1, P.LIGHT_WHITE); }
        for (int v = v0; v <= v1; v += 4) { c.set(u0 - 1, y + 1, v, P.LIGHT_GREEN); c.set(u1 + 1, y + 1, v, P.LIGHT_RED); }
    }
    /** The 5 x 5 landing pad of the MONOLITH mod, or a painted H without it. */
    public static void helipad(Canvas c, int u, int v, int y) {
        if (!c.touches(u - 4, v - 4, u + 4, v + 4)) return;
        c.fill(u - 4, y, v - 4, u + 4, y, v + 4, P.CONC); c.walls(u - 4, y, v - 4, u + 4, y, v + 4, P.HAZARD);
        for (int j = -2; j <= 2; j++) for (int i = -2; i <= 2; i++) {
            int wx = switch (c.rot) { case 0 -> i; case 1 -> -j; case 2 -> -i; default -> j; }, wz = switch (c.rot) { case 0 -> j; case 1 -> i; case 2 -> -j; default -> -i; };
            boolean h = Math.abs(i) == 1 && Math.abs(j) <= 2 || j == 0 && Math.abs(i) <= 1;
            c.set(u + i, y + 1, v + j, B.b("monolith_f35b:helipad[part=" + ((wz + 2) * 5 + wx + 2) + "]|" + (h ? "white_carpet" : "yellow_carpet")));
        }
        for (int[] q : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) c.set(u + q[0], y + 1, v + q[1], P.LIGHT_GREEN);
    }
    /** Sea containers stacked in a yard. */
    public static void containers(Canvas c, int u0, int v0, int u1, int v1, int y0, int seed) {
        if (!c.touches(u0, v0, u1, v1)) return; short[] col = {P.BOX_OLIVE, P.BOX_BLUE, P.BOX_RED, P.RUST, P.BOX_BLUE, P.BOX_OLIVE};
        for (int v = v0; v + 2 <= v1; v += 4) for (int u = u0; u + 5 <= u1; u += 7) { int n = (Nz.hash(u, v, seed) >>> 8) % 4; for (int k = 0; k < n; k++) c.fill(u, y0 + 1 + k * 3, v, u + 5, y0 + 3 + k * 3, v + 2, col[(Nz.hash(u, v + k, seed + 5) >>> 8) % col.length]); }
    }
    /** A gantry crane over a quay: two legs, a beam, a cab. Along v, standing on u0..u1. */
    public static void crane(Canvas c, int u0, int u1, int v, int y0, int h, int reach) {
        if (!c.touches(u0 - reach, v - 3, u1 + reach, v + 3)) return;
        for (int u : new int[]{u0, u1}) { c.fill(u, y0 + 1, v - 2, u, y0 + h, v - 2, P.HAZARD); c.fill(u, y0 + 1, v + 2, u, y0 + h, v + 2, P.HAZARD); c.fill(u, y0 + h, v - 2, u, y0 + h, v + 2, P.HAZARD); }
        c.fill(u0 - reach, y0 + h + 1, v, u1 + reach / 2, y0 + h + 1, v, P.YELLOW_C); c.fill(u0 - reach, y0 + h + 2, v - 1, u1 + reach / 2, y0 + h + 2, v + 1, P.YELLOW_C);
        c.fill(u0 + 1, y0 + h + 3, v - 1, u0 + 3, y0 + h + 5, v + 1, P.WHITE); c.set(u0 + 2, y0 + h + 4, v - 1, P.PANE); c.fill(u0 - reach + 2, y0 + h - 6, v, u0 - reach + 2, y0 + h, v, P.IRON_CHAIN); c.fill(u0 - reach + 1, y0 + h - 7, v - 1, u0 - reach + 3, y0 + h - 7, v + 1, P.IRON);
    }
    /** A pillbox: thick walls, slits on every side, a way in at the back. */
    public static void pillbox(Canvas c, int u, int v, int y0, int r, int back) {
        if (!c.touches(u - r - 1, v - r - 1, u + r + 1, v + r + 1)) return;
        c.fill(u - r, y0, v - r, u + r, y0 + 4, v + r, P.BUNKER); c.clear(u - r + 1, y0 + 1, v - r + 1, u + r - 1, y0 + 3, v + r - 1);
        for (int i = -r + 2; i <= r - 2; i += 2) for (int d = 0; d < 4; d++) { if (d == back) continue; int a = du(d) != 0 ? u + du(d) * r : u + i, b = dv(d) != 0 ? v + dv(d) * r : v + i; c.set(a, y0 + 2, b, c.f(P.EMBRASURE, d)); }
        c.clear(u + du(back) * r, y0 + 1, v + dv(back) * r, u + du(back) * r, y0 + 2, v + dv(back) * r); c.set(u, y0 + 4, v, P.SEA_LANTERN);
    }
    /** A ring of sandbags, waist high, open on one side. */
    public static void nest(Canvas c, int u, int v, int y0, int r, int open) {
        if (!c.touches(u - r, v - r, u + r, v + r)) return;
        for (int j = -r; j <= r; j++) for (int i = -r; i <= r; i++) { boolean e = Math.max(Math.abs(i), Math.abs(j)) == r && Math.abs(i) + Math.abs(j) < 2 * r; if (!e) continue; if (i * du(open) + j * dv(open) == r && Math.abs(du(open) != 0 ? j : i) <= 0) continue; c.set(u + i, y0 + 1, v + j, P.SANDBAG); }
    }
    /** An army tent. */
    public static void tent(Canvas c, int u0, int v0, int u1, int v1, int y0, short cloth) {
        if (!c.touches(u0, v0, u1, v1)) return; boolean alongU = u1 - u0 >= v1 - v0; int span = alongU ? v1 - v0 : u1 - u0;
        for (int a = 0; a <= span; a++) { int h = 1 + Math.min(a, span - a); if (alongU) { c.clear(u0, y0 + 1, v0 + a, u1, y0 + h - 1, v0 + a); c.fill(u0, y0 + h, v0 + a, u1, y0 + h, v0 + a, cloth); c.fill(u0, y0 + 1, v0 + a, u0, y0 + h, v0 + a, cloth); } else { c.clear(u0 + a, y0 + 1, v0, u0 + a, y0 + h - 1, v1); c.fill(u0 + a, y0 + h, v0, u0 + a, y0 + h, v1, cloth); c.fill(u0 + a, y0 + 1, v0, u0 + a, y0 + h, v0, cloth); } }
    }
    /** A tree of the builder's own, for squares and parks: 0 oak, 1 birch, 2 spruce, 3 palm-like jungle, 4 cherry. */
    public static void tree(Canvas c, int u, int v, int y0, int kind, int seed) {
        if (!c.touches(u - 3, v - 3, u + 3, v + 3)) return; int h = 4 + (Nz.hash(u, v, seed) >>> 8) % 3;
        short log = kind == 1 ? P.BIRCH_LOG : kind == 2 ? P.SPRUCE_LOG : kind == 3 ? P.JUNGLE_LOG : kind == 4 ? P.CHERRY_LOG : P.OAK_LOG, leaf = kind == 1 ? P.BIRCH_LEAVES : kind == 2 ? P.SPRUCE_LEAVES : kind == 3 ? P.JUNGLE_LEAVES : kind == 4 ? P.CHERRY_LEAVES : P.OAK_LEAVES;
        if (kind == 2) { h += 2; for (int y = 2; y <= h + 1; y++) { int r = y > h ? 0 : (h + 1 - y) % 2 == 0 ? Math.min(2, (h + 2 - y) / 2) : Math.min(1, (h + 2 - y) / 2); for (int j = -r; j <= r; j++) for (int i = -r; i <= r; i++) if (Math.abs(i) + Math.abs(j) <= r + (r > 1 ? 1 : 0)) c.put(u + i, y0 + y, v + j, leaf); } }
        else if (kind == 3) { h += 3; for (int i = -3; i <= 3; i++) { c.put(u + i, y0 + h + (Math.abs(i) > 1 ? 0 : 1), v, leaf); c.put(u, y0 + h + (Math.abs(i) > 1 ? 0 : 1), v + i, leaf); } }
        else for (int y = h - 2; y <= h + 1; y++) { int r = y >= h ? 1 : 2; for (int j = -r; j <= r; j++) for (int i = -r; i <= r; i++) if (!(Math.abs(i) == r && Math.abs(j) == r && (y == h + 1 || Nz.rnd(u + i, y, v + j, seed) < 0.5f))) c.put(u + i, y0 + y, v + j, leaf); }
        c.fill(u, y0 + 1, v, u, y0 + h, v, log);
    }
}
