package com.monolith.world.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A place somebody built: a town, a base, an oil field. It levels the land under itself, draws itself block by block
 * and says what comes to life there. It thinks in its own coordinates: u to its east, v to its south, y over its own ground,
 * and may stand turned by quarter turns.
 */
public abstract class Site {
    /** What a region gives on the map of the war. */
    public static final int FIELD = 0, STEEL = 1, OIL = 2, CITY = 3, PLANT = 4;

    public String id = "", name = "", type = "";
    public int x, z, rot, y = Geo.SEA + 4;
    /** Half the size of the plot along u and along v. */
    public int hu = 32, hv = 32;
    /** Whose homeland: one of Geo's lands, or -1. */
    public int land = -1;
    /** Nobody fights, blows up or digs here. */
    public boolean peace;
    public int war = FIELD;
    /** How big a dot it is on the map: 3 the Citadel, 2 capitals, 1 towns and bases, 0 small things. */
    public int rank;
    /** No trees or ores of the game inside the plot. */
    public boolean tidy = true;
    /** Has gates that move: the game asks for its marks when it starts. */
    public boolean gated;
    /** Held by men who shoot at everybody. */
    public boolean hostile;
    /** The edition of the map the place came with: in a world begun under an older one it is built when its chunks are first loaded again. */
    public int since;
    /** Where roads may come in, as the place counts: {u, v}. Null: the middle of each side. Empty: no road comes here. */
    public int[][] doors;
    /** The plan this place is part of: set when it is put on the map. */
    public Layout layout;

    // ------------------------------------------------------------------ levelling the land
    static final int PAD = 0, BASIN = 1, CHANNEL = 2, ROUND = 3, DIG = 4;
    static final class Op { int kind, margin; double u0, v0, u1, v1, level, r; short cover, under; boolean own = true; }
    final List<Op> ops = new ArrayList<>();
    private int reach = -1;

    /** A level plot dy over the ground of the place, paved with cover; the land around comes up or down to it over margin blocks. */
    protected Op pad(int u0, int v0, int u1, int v1, int dy, int margin, short cover, short under) {
        Op o = new Op(); o.kind = PAD; o.u0 = Math.min(u0, u1); o.u1 = Math.max(u0, u1); o.v0 = Math.min(v0, v1); o.v1 = Math.max(v0, v1); o.level = dy; o.margin = margin; o.cover = cover; o.under = under; ops.add(o); return o;
    }
    protected Op round(int u, int v, double r, int dy, int margin, short cover, short under) {
        Op o = new Op(); o.kind = ROUND; o.u0 = u; o.v0 = v; o.r = r; o.level = dy; o.margin = margin; o.cover = cover; o.under = under; ops.add(o); return o;
    }
    /** Water of this depth with sheer sides. */
    protected Op basin(int u0, int v0, int u1, int v1, int depth) {
        Op o = new Op(); o.kind = BASIN; o.u0 = Math.min(u0, u1); o.u1 = Math.max(u0, u1); o.v0 = Math.min(v0, v1); o.v1 = Math.max(v0, v1); o.level = depth; ops.add(o); return o;
    }
    /** A way for ships dug from one point to another: never raises the bottom. */
    protected Op channel(double u0, double v0, double u1, double v1, double half, int depth, int margin) {
        Op o = new Op(); o.kind = CHANNEL; o.u0 = u0; o.v0 = v0; o.u1 = u1; o.v1 = v1; o.r = half; o.level = depth; o.margin = margin; o.own = false; ops.add(o); return o;
    }
    /** A pit or a cellar: the ground inside the box is taken down to dy, sheer. */
    protected Op dig(int u0, int v0, int u1, int v1, int dy, short cover) {
        Op o = new Op(); o.kind = DIG; o.u0 = Math.min(u0, u1); o.u1 = Math.max(u0, u1); o.v0 = Math.min(v0, v1); o.v1 = Math.max(v0, v1); o.level = dy; o.cover = cover; ops.add(o); return o;
    }

    /** How far from the middle the place changes the land at all. */
    public int reach() {
        if (reach < 0) { double r = Math.hypot(hu, hv) + 8; for (Op o : ops) { double m = o.margin + (o.kind == ROUND ? o.r : o.kind == CHANNEL ? o.r : 0); r = Math.max(r, Math.max(Math.hypot(o.u0, o.v0), Math.hypot(o.kind == ROUND ? o.u0 : o.u1, o.kind == ROUND ? o.v0 : o.v1)) + m + 2); } reach = (int) Math.ceil(r); }
        return reach;
    }
    public int lu(double dx, double dz) { return (int) Math.floor(switch (rot) { case 0 -> dx; case 1 -> dz; case 2 -> -dx; default -> -dz; }); }
    public int lv(double dx, double dz) { return (int) Math.floor(switch (rot) { case 0 -> dz; case 1 -> -dx; case 2 -> -dz; default -> dx; }); }
    public int wx(int u, int v) { return Geo.wrap(switch (rot) { case 0 -> x + u; case 1 -> x - v; case 2 -> x - u; default -> x + v; }); }
    public int wz(int u, int v) { return Geo.wrap(switch (rot) { case 0 -> z + v; case 1 -> z + u; case 2 -> z - v; default -> z - u; }); }
    /** Is this column of the world inside the plot? */
    public boolean holds(int wx, int wz) { int dx = (int) Geo.delta(x, wx), dz = (int) Geo.delta(z, wz), u = lu(dx, dz), v = lv(dx, dz); return u >= -hu && u <= hu && v >= -hv && v <= hv; }

    /** Changes one column of land; u, v: where it is for the place. */
    void shape(int u, int v, Layout.Col c) {
        for (Op o : ops) {
            switch (o.kind) {
                case PAD -> {
                    double d = Math.max(Math.max(o.u0 - u, u - o.u1), Math.max(o.v0 - v, v - o.v1));
                    if (d <= 0) { c.h = y + o.level + 0.5; c.cover = o.cover; c.under = o.under; c.site = this; c.river = 1; }
                    else if (d < o.margin) { double dx = Math.max(0, Math.max(o.u0 - u, u - o.u1)), dz = Math.max(0, Math.max(o.v0 - v, v - o.v1)); d = Math.sqrt(dx * dx + dz * dz); if (d < o.margin) { double w = 1 - Nz.smooth(0, o.margin, d); c.h = c.h + (y + o.level + 0.5 - c.h) * w; if (w > 0.5) c.river = 1; } }
                }
                case ROUND -> {
                    double d = Math.sqrt((u - o.u0) * (u - o.u0) + (v - o.v0) * (v - o.v0)) - o.r;
                    if (d <= 0) { c.h = y + o.level + 0.5; c.cover = o.cover; c.under = o.under; c.site = this; c.river = 1; }
                    else if (d < o.margin) { double w = 1 - Nz.smooth(0, o.margin, d); c.h = c.h + (y + o.level + 0.5 - c.h) * w; if (w > 0.5) c.river = 1; }
                }
                case BASIN -> { if (u >= o.u0 && u <= o.u1 && v >= o.v0 && v <= o.v1) { c.h = Geo.SEA - 1 - o.level + 0.5; c.cover = 0; c.under = 0; c.site = this; c.wet = true; } }
                case DIG -> { if (u >= o.u0 && u <= o.u1 && v >= o.v0 && v <= o.v1) { c.h = y + o.level + 0.5; c.cover = o.cover; c.under = 0; c.site = this; c.dry = true; c.wet = false; } }
                case CHANNEL -> {
                    double bx = o.u1 - o.u0, bz = o.v1 - o.v0, t = Nz.clamp(((u - o.u0) * bx + (v - o.v0) * bz) / Math.max(1e-9, bx * bx + bz * bz), 0, 1), dx = u - o.u0 - bx * t, dz = v - o.v0 - bz * t, d = Math.sqrt(dx * dx + dz * dz) - o.r, floor = Geo.SEA - 1 - o.level + 0.5;
                    if (d <= 0) { if (c.h > floor) { c.h = floor; c.cover = 0; c.under = 0; c.wet = true; if (c.site == this) c.site = null; } }
                    else if (d < o.margin) { double t2 = floor + (c.h - floor) * Nz.smooth(0, o.margin, d); if (t2 < c.h) { c.h = t2; if (c.h < Geo.SEA - 1) { c.cover = 0; c.under = 0; c.wet = true; } } }
                }
            }
        }
    }

    /** The way in that is nearest to a point of the world: {x, z}, not wrapped. */
    public int[] door(int tx, int tz) { int[] g = gate(tx, tz); return new int[]{g[0], g[1]}; }
    /** The way in that is nearest to a point of the world and the point outside the plot a road leaves it for, straight out: {door x, door z, out x, out z}, not wrapped. */
    public int[] gate(int tx, int tz) {
        int[][] d = doors != null ? doors : new int[][]{{0, -hv - 2}, {hu + 2, 0}, {0, hv + 2}, {-hu - 2, 0}}; int[] best = {x, z, x, z}; double bd = 1e18;
        for (int[] q : d) {
            // which side of the plot the door looks out of
            int e = hu - q[0], w = q[0] + hu, so = hv - q[1], no = q[1] + hv, m = Math.min(Math.min(e, w), Math.min(so, no)), ou = q[0], ov = q[1], far = 46;
            if (m == so) ov = hv + far; else if (m == no) ov = -hv - far; else if (m == e) ou = hu + far; else ou = -hu - far;
            int wx = wxr(q[0], q[1]), wz = wzr(q[0], q[1]), ox = wxr(ou, ov), oz = wzr(ou, ov); double dd = Geo.dist(ox, oz, tx, tz);
            if (dd < bd) { bd = dd; best = new int[]{wx, wz, ox, oz}; }
        }
        return best;
    }
    private int wxr(int u, int v) { return switch (rot) { case 0 -> x + u; case 1 -> x - v; case 2 -> x - u; default -> x + v; }; }
    private int wzr(int u, int v) { return switch (rot) { case 0 -> z + v; case 1 -> z + u; case 2 -> z - v; default -> z - u; }; }
    /** What this corner of the place is on the map of the war; big places may be several things. */
    public int warAt(int wx, int wz) { return war; }

    /** Draws the place. Called once for every chunk it touches, and once more with a canvas that only collects marks. */
    protected abstract void build(Canvas c);

    /** What came to life here under an older map, in its order: the world's own book counts by it. */
    public List<Mark> marks(int ed) { if (ed >= Planet.NOW) return marks(); List<Mark> l = new ArrayList<>(); if (since <= ed) build(new Canvas(this, null, 0, 0, l, ed)); return l; }
    private volatile List<Mark> marks;
    /** What comes to life here. */
    public List<Mark> marks() {
        List<Mark> m = marks;
        if (m == null) synchronized (this) { m = marks; if (m == null) { List<Mark> l = new ArrayList<>(); build(new Canvas(this, null, 0, 0, l)); marks = m = List.copyOf(l); } }
        return m;
    }
    @Override public String toString() { return type + " " + id + " «" + name + "» " + x + " " + z; }
}
