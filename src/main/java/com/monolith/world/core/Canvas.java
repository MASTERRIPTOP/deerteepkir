package com.monolith.world.core;

import java.util.List;

/**
 * What a place draws itself on. A place thinks in its own east (u), south (v) and height over its own ground (y);
 * the canvas turns that the way the place stands in the world and keeps only what falls into the chunk being made.
 * The same drawing is run once more with no chunk at all to collect the things that come to life later: garrisons, chests, gates.
 */
public final class Canvas {
    public static final int N = 0, E = 1, S = 2, W = 3;
    public static final String[] DIR = {"north", "east", "south", "west"};
    private static final int[] DU = {0, 1, 0, -1}, DV = {-1, 0, 1, 0};

    private final short[] b;                 // the chunk, or null when only collecting
    private final int cx0, cz0;              // first block of the chunk
    public final Site s;
    public final int rot;
    private final int lu0, lu1, lv0, lv1;    // the chunk as the place sees it
    final List<Mark> marks;
    /** As which map draws the place: see {@link Planet#NOW}. Worlds begun under an older one are mended by what differs. */
    public final int ed;
    /** Draw the place as the map 1.2.0 drew it: the lamps where they stood then, no way paved to the road. */
    public final boolean old;

    Canvas(Site s, short[] b, int cx, int cz, List<Mark> marks) { this(s, b, cx, cz, marks, Planet.NOW); }
    Canvas(Site s, short[] b, int cx, int cz, List<Mark> marks, int ed) {
        this.s = s; this.b = b; this.rot = s.rot; this.marks = marks; this.ed = ed; this.old = ed == 0;
        if (b == null) { cx0 = cz0 = 0; lu0 = lv0 = 1; lu1 = lv1 = 0; return; }
        // the copy of the chunk that lies nearest to the place, round the world
        int ox = s.x + (int) Geo.delta(s.x, (cx << 4) + 8) - 8, oz = s.z + (int) Geo.delta(s.z, (cz << 4) + 8) - 8;
        cx0 = ox; cz0 = oz;
        int a = lu(ox, oz), c = lu(ox + 15, oz + 15), d = lv(ox, oz), e = lv(ox + 15, oz + 15);
        lu0 = Math.min(a, c); lu1 = Math.max(a, c); lv0 = Math.min(d, e); lv1 = Math.max(d, e);
    }
    private int lu(int wx, int wz) { int dx = wx - s.x, dz = wz - s.z; return switch (rot) { case 0 -> dx; case 1 -> dz; case 2 -> -dx; default -> -dz; }; }
    private int lv(int wx, int wz) { int dx = wx - s.x, dz = wz - s.z; return switch (rot) { case 0 -> dz; case 1 -> -dx; case 2 -> -dz; default -> dx; }; }

    /** Is any of this box in the chunk? Lets a big place skip whole buildings. */
    public boolean touches(int u0, int v0, int u1, int v1) { return b != null && Math.max(u0, u1) >= lu0 && Math.min(u0, u1) <= lu1 && Math.max(v0, v1) >= lv0 && Math.min(v0, v1) <= lv1; }
    /** The same, or true when things are being collected: for code that both draws and marks. */
    public boolean near(int u0, int v0, int u1, int v1) { return b == null || touches(u0, v0, u1, v1); }
    public boolean collecting() { return b == null; }

    private int index(int u, int y, int v) {
        if (u < lu0 || u > lu1 || v < lv0 || v > lv1) return -1;
        int wy = s.y + y; if (wy <= Geo.MIN_Y || wy >= Geo.MAX_Y) return -1;
        int wx, wz;
        switch (rot) { case 0 -> { wx = s.x + u; wz = s.z + v; } case 1 -> { wx = s.x - v; wz = s.z + u; } case 2 -> { wx = s.x - u; wz = s.z - v; } default -> { wx = s.x + v; wz = s.z - u; } }
        return (wy - Geo.MIN_Y) << 8 | (wz - cz0) << 4 | (wx - cx0);
    }
    public void set(int u, int y, int v, short block) { if (b == null) return; int k = index(u, y, v); if (k >= 0) b[k] = block; }
    /** Only where nothing is yet. */
    public void put(int u, int y, int v, short block) { if (b == null) return; int k = index(u, y, v); if (k >= 0 && b[k] == 0) b[k] = block; }
    public short get(int u, int y, int v) { if (b == null) return 0; int k = index(u, y, v); return k < 0 ? 0 : b[k]; }
    public boolean in(int u, int v) { return b != null && u >= lu0 && u <= lu1 && v >= lv0 && v <= lv1; }

    /** A solid box, both corners included. */
    public void fill(int u0, int y0, int v0, int u1, int y1, int v1, short block) {
        if (b == null) return;
        int a0 = Math.max(Math.min(u0, u1), lu0), a1 = Math.min(Math.max(u0, u1), lu1), c0 = Math.max(Math.min(v0, v1), lv0), c1 = Math.min(Math.max(v0, v1), lv1); if (a0 > a1 || c0 > c1) return;
        int b0 = Math.min(y0, y1), b1 = Math.max(y0, y1);
        for (int v = c0; v <= c1; v++) for (int u = a0; u <= a1; u++) for (int y = b0; y <= b1; y++) { int k = index(u, y, v); if (k >= 0) b[k] = block; }
    }
    public void clear(int u0, int y0, int v0, int u1, int y1, int v1) { fill(u0, y0, v0, u1, y1, v1, B.AIR); }
    /** Only the four walls of a box. */
    public void walls(int u0, int y0, int v0, int u1, int y1, int v1, short block) {
        fill(u0, y0, v0, u1, y1, v0, block); fill(u0, y0, v1, u1, y1, v1, block); fill(u0, y0, v0, u0, y1, v1, block); fill(u1, y0, v0, u1, y1, v1, block);
    }
    /** Replaces one block by another inside a box. */
    public void swap(int u0, int y0, int v0, int u1, int y1, int v1, short from, short to) {
        if (b == null) return;
        int a0 = Math.max(Math.min(u0, u1), lu0), a1 = Math.min(Math.max(u0, u1), lu1), c0 = Math.max(Math.min(v0, v1), lv0), c1 = Math.min(Math.max(v0, v1), lv1);
        for (int v = c0; v <= c1; v++) for (int u = a0; u <= a1; u++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) { int k = index(u, y, v); if (k >= 0 && b[k] == from) b[k] = to; }
    }
    /** A box of two or more blocks mixed by chance; the same place always gets the same one. */
    public void mix(int u0, int y0, int v0, int u1, int y1, int v1, short[] blocks, int seed) {
        if (b == null) return;
        int a0 = Math.max(Math.min(u0, u1), lu0), a1 = Math.min(Math.max(u0, u1), lu1), c0 = Math.max(Math.min(v0, v1), lv0), c1 = Math.min(Math.max(v0, v1), lv1);
        for (int v = c0; v <= c1; v++) for (int u = a0; u <= a1; u++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) { int k = index(u, y, v); if (k >= 0) b[k] = blocks[(Nz.hash(u, y, v, seed) >>> 8) % blocks.length]; }
    }
    /** An upright round thing: a tank, a tower, a pillar. Hollow when {@code inner} is not 0. */
    public void disc(int u, int v, int y0, int y1, double r, short block) { ring(u, v, y0, y1, r, 0, block); }
    public void ring(int u, int v, int y0, int y1, double r, double inner, short block) {
        if (b == null) return; int q = (int) Math.ceil(r); if (!touches(u - q, v - q, u + q, v + q)) return;
        for (int j = -q; j <= q; j++) for (int i = -q; i <= q; i++) { double d = Math.sqrt(i * i + j * j); if (d <= r + 0.3 && d >= inner - 0.3) for (int y = y0; y <= y1; y++) set(u + i, y, v + j, block); }
    }
    /** A ball or a dome; {@code half}: only the upper half. */
    public void ball(int u, int y, int v, double r, double inner, boolean half, short block) {
        if (b == null) return; int q = (int) Math.ceil(r); if (!touches(u - q, v - q, u + q, v + q)) return;
        for (int k = half ? 0 : -q; k <= q; k++) for (int j = -q; j <= q; j++) for (int i = -q; i <= q; i++) { double d = Math.sqrt(i * i + j * j + k * k); if (d <= r + 0.3 && d >= inner - 0.3) set(u + i, y + k, v + j, block); }
    }

    // ------------------------------------------------------------------ blocks that look some way
    /** The name of a side of the place as the world calls it. */
    public String dir(int local) { return DIR[(local + rot) & 3]; }
    public int world(int local) { return (local + rot) & 3; }
    /** A block that faces a side: {@code facing=...} is turned with the place. Written "oak_stairs[facing=%s,half=bottom]". */
    public short f(String spec, int local) { return Turn.of(spec)[(local + rot) & 3]; }
    /** A block that lies along an axis: "oak_log[axis=%s]", along u when {@code alongU}. */
    public short ax(String spec, boolean alongU) { return Turn.axis(spec)[(alongU ? 0 : 1) ^ (rot & 1)]; }
    public static int du(int d) { return DU[d & 3]; }
    public static int dv(int d) { return DV[d & 3]; }
    public static int left(int d) { return (d + 3) & 3; }
    public static int right(int d) { return (d + 1) & 3; }
    public static int back(int d) { return (d + 2) & 3; }

    // ------------------------------------------------------------------ things that come to life later
    public int wx(int u, int v) { return Geo.wrap(switch (rot) { case 0 -> s.x + u; case 1 -> s.x - v; case 2 -> s.x - u; default -> s.x + v; }); }
    public int wz(int u, int v) { return Geo.wrap(switch (rot) { case 0 -> s.z + v; case 1 -> s.z + u; case 2 -> s.z - v; default -> s.z - u; }); }
    public float yaw(int localFacing) { return new float[]{180, -90, 0, 90}[(localFacing + rot) & 3]; }
    public Mark mark(String kind, int u, int y, int v) { Mark m = new Mark(kind, wx(u, v), s.y + y, wz(u, v)); if (marks != null) marks.add(m); return m; }
    /** A box of the world from a box of the place: {x0, y0, z0, x1, y1, z1}, the smaller corner first. May run over the edge of the world: the user wraps. */
    public int[] box(int u0, int y0, int v0, int u1, int y1, int v1) {
        int ax = switch (rot) { case 0 -> s.x + u0; case 1 -> s.x - v0; case 2 -> s.x - u0; default -> s.x + v0; }, az = switch (rot) { case 0 -> s.z + v0; case 1 -> s.z + u0; case 2 -> s.z - v0; default -> s.z - u0; };
        int bx = switch (rot) { case 0 -> s.x + u1; case 1 -> s.x - v1; case 2 -> s.x - u1; default -> s.x + v1; }, bz = switch (rot) { case 0 -> s.z + v1; case 1 -> s.z + u1; case 2 -> s.z - v1; default -> s.z - u1; };
        return new int[]{Math.min(ax, bx), s.y + Math.min(y0, y1), Math.min(az, bz), Math.max(ax, bx), s.y + Math.max(y0, y1), Math.max(az, bz)};
    }
}
