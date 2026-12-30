package com.monolith.world.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The roads between the places. They are found once, when the world is laid out: over level ground where there is any,
 * round the hills, across a river by a bridge. A road cuts and fills the land a little so that wheels can use it.
 */
public final class Roads {
    /** One road: points eight blocks apart with the level of the carriageway at each, and whether that point hangs over water. */
    public static final class Road { public double[] x, z, y, s; public boolean[] bridge; public int kind; public String a, b;
        /** The levels as the map 1.2.0 had them, where they are others now: that map let a road come to its second place blocks over it or under it. Null: the same. */
        public double[] was; }
    /** The chunks about the stretches of road that have another level now than under the map 1.2.0. */
    private final java.util.Set<Long> regraded = new java.util.HashSet<>();
    public boolean regraded(int cx, int cz) { return regraded.contains((long) Math.floorMod(cx, Geo.SIZE >> 4) << 32 | Math.floorMod(cz, Geo.SIZE >> 4)); }
    public final List<Road> all = new ArrayList<>();
    private static final int G = 32, N = Geo.SIZE / G;                 // the coarse grid the ways are found on
    private static final int CELL = 64, CELLS = Geo.SIZE / CELL;
    private int[][] index = new int[CELLS * CELLS][];                 // for every cell: road << 12 | segment
    private final Layout l;
    public static final int HIGHWAY = 0, ROAD = 1, TRACK = 2;
    private static final double[] HALF = {4.5, 3.5, 2.5};
    private static final short PACKED = B.b("packed_mud");

    // ---- the coarse picture of the land
    private float[] gh; private byte[] gwet; private boolean[] gblock; private byte[] gshore; private byte[] gused;

    Roads(Layout l) { this.l = l; }
    public int count() { return all.size(); }
    public boolean touches(Site s) { for (Road o : all) if (o.a.equals(s.id) || o.b.equals(s.id)) return true; return false; }
    public boolean joined(Site p, Site q) { for (Road o : all) if (o.a.equals(p.id) && o.b.equals(q.id) || o.a.equals(q.id) && o.b.equals(p.id)) return true; return false; }

    private static int gi(int a) { return Math.floorMod(a, N); }
    private int cell(double x, double z) { return gi((int) Math.floor((z + Geo.HALF) / G)) * N + gi((int) Math.floor((x + Geo.HALF) / G)); }

    void survey() {
        gh = new float[N * N]; gwet = new byte[N * N]; gblock = new boolean[N * N]; gshore = new byte[N * N]; gused = new byte[N * N];
        java.util.stream.IntStream.range(0, N).parallel().forEach(j -> { Layout.Col c = new Layout.Col(); for (int i = 0; i < N; i++) { l.wild(-Geo.HALF + i * G + G / 2, -Geo.HALF + j * G + G / 2, c); gh[j * N + i] = (float) c.h; gwet[j * N + i] = (byte) (c.h < Geo.SEA - 1 ? 1 : 0); } });
        for (Site s : l.sites) { int r = (int) Math.hypot(s.hu, s.hv) + 20; for (int dz = -r; dz <= r; dz += G / 2) for (int dx = -r; dx <= r; dx += G / 2) { int x = Geo.wrap(s.x + dx), z = Geo.wrap(s.z + dz); int u = s.lu(dx, dz), v = s.lv(dx, dz); if (Math.abs(u) <= s.hu + 12 && Math.abs(v) <= s.hv + 12) gblock[cell(x, z)] = true; } }
        // how far from the shore a wet cell is
        Arrays.fill(gshore, (byte) 127); int[] q = new int[N * N]; int head = 0, tail = 0;
        for (int k = 0; k < N * N; k++) if (gwet[k] == 0) { gshore[k] = 0; q[tail++] = k; }
        while (head < tail) { int k = q[head++], i = k % N, j = k / N; if (gshore[k] >= 40) continue; for (int d = 0; d < 4; d++) { int n = gi(j + (d == 0 ? -1 : d == 2 ? 1 : 0)) * N + gi(i + (d == 1 ? 1 : d == 3 ? -1 : 0)); if (gshore[n] > gshore[k] + 1) { gshore[n] = (byte) (gshore[k] + 1); q[tail++] = n; } } }
    }

    /** Finds a way from one point to another and makes a road of it; false if there is none by land. span: how many cells of water a bridge may cross from either bank. */
    boolean connect(Site a, Site b, int kind, int span) {
        int[] ga = a.gate(b.x, b.z), gb = b.gate(a.x, a.z), da = {ga[2], ga[3]}, db = {gb[2], gb[3]};
        int start = cell(da[0], da[1]), goal = cell(db[0], db[1]); if (start == goal) return false;
        double direct = Geo.dist(da[0], da[1], db[0], db[1]) / G; int gx = goal % N, gz = goal / N, sx = start % N, sz = start / N;
        float[] cost = new float[N * N]; Arrays.fill(cost, Float.MAX_VALUE); int[] from = new int[N * N]; Arrays.fill(from, -1);
        PriorityQueue<long[]> open = new PriorityQueue<>((p, q2) -> Long.compare(p[0], q2[0])); cost[start] = 0; open.add(new long[]{0, start});
        int seen = 0; boolean found = false;
        while (!open.isEmpty()) {
            long[] top = open.poll(); int k = (int) top[1]; if (k == goal) { found = true; break; } int i = k % N, j = k / N; float ck = cost[k];
            if (top[0] > (long) ((ck + heur(i, j, gx, gz)) * 1000) + 2) continue; if (++seen > 60000) break;
            for (int d = 0; d < 8; d++) {
                int di = d < 4 ? (d == 1 ? 1 : d == 3 ? -1 : 0) : (d == 4 || d == 7 ? 1 : -1), dj = d < 4 ? (d == 0 ? -1 : d == 2 ? 1 : 0) : (d < 6 ? -1 : 1);
                int ni = gi(i + di), nj = gi(j + dj), n = nj * N + ni;
                if (n != goal && gblock[n]) continue; if (gwet[n] != 0 && gshore[n] > span) continue;
                // not round the whole world for a neighbour
                if (tor(ni, sx) + tor(ni, gx) > direct * 1.7 + 14 || tor(nj, sz) + tor(nj, gz) > direct * 1.7 + 14) continue;
                double step = d < 4 ? 1 : 1.414, dh = Math.abs(gh[n] - gh[k]) / (G * step);
                double c = step * (1 + dh * dh * 220 + (gwet[n] != 0 ? 7 : 0) + (gh[n] > 110 ? (gh[n] - 110) * 0.05 : 0)); if (dh > 0.42 && gwet[n] == 0 && gwet[k] == 0) c += 40;
                if (gused[n] != 0 && gused[k] != 0) c *= 0.4;
                float nc = (float) (ck + c); if (nc < cost[n]) { cost[n] = nc; from[n] = k; open.add(new long[]{(long) ((nc + heur(ni, nj, gx, gz)) * 1000), n}); }
            }
        }
        if (!found) return false;
        // from the gate of one place straight out, over the land, and straight in at the gate of the other
        List<double[]> pts = new ArrayList<>(); pts.add(new double[]{gb[0], gb[1]}); pts.add(new double[]{db[0], db[1]});
        for (int k = from[goal]; k != start && k >= 0; k = from[k]) { double[] last = pts.get(pts.size() - 1); double cx = -Geo.HALF + (k % N) * G + G / 2.0, cz = -Geo.HALF + (k / N) * G + G / 2.0; pts.add(new double[]{last[0] + Geo.delta(last[0], cx), last[1] + Geo.delta(last[1], cz)}); gused[k] = 1; }
        double[] last = pts.get(pts.size() - 1); pts.add(new double[]{last[0] + Geo.delta(last[0], da[0]), last[1] + Geo.delta(last[1], da[1])});
        last = pts.get(pts.size() - 1); pts.add(new double[]{last[0] + Geo.delta(last[0], ga[0]), last[1] + Geo.delta(last[1], ga[1])});
        gused[start] = 1; gused[goal] = 1;
        add(pts, kind, b, a);
        return true;
    }
    private static int tor(int a, int b) { int d = Math.abs(a - b); return Math.min(d, N - d); }
    private static double heur(int i, int j, int gx, int gz) { int dx = tor(i, gx), dz = tor(j, gz); return 0.4 * (Math.max(dx, dz) + 0.414 * Math.min(dx, dz)); }

    /** Rounds the corners of a way, steps along it eight blocks at a time and gives it a level. The points run on without wrapping; they are wrapped when looked up. */
    private void add(List<double[]> p, int kind, Site from, Site to) {
        // the first and last legs leave the gates straight; the corners between are cut twice
        for (int it = 0; it < 2; it++) { List<double[]> q = new ArrayList<>(); q.add(p.get(0)); for (int i = 0; i + 1 < p.size(); i++) { double[] a = p.get(i), b = p.get(i + 1); if (i > 0) q.add(new double[]{a[0] * 0.75 + b[0] * 0.25, a[1] * 0.75 + b[1] * 0.25}); if (i + 2 < p.size()) q.add(new double[]{a[0] * 0.25 + b[0] * 0.75, a[1] * 0.25 + b[1] * 0.75}); } q.add(p.get(p.size() - 1)); p = q; }
        List<double[]> r = new ArrayList<>(); double carry = 0; r.add(p.get(0));
        for (int i = 0; i + 1 < p.size(); i++) { double[] a = p.get(i), b = p.get(i + 1); double len = Math.hypot(b[0] - a[0], b[1] - a[1]); if (len < 1e-6) continue; double t = 8 - carry; while (t <= len) { r.add(new double[]{a[0] + (b[0] - a[0]) * t / len, a[1] + (b[1] - a[1]) * t / len}); t += 8; } carry = len - (t - 8); }
        double[] end = p.get(p.size() - 1); if (Math.hypot(end[0] - r.get(r.size() - 1)[0], end[1] - r.get(r.size() - 1)[1]) > 2) r.add(end);
        int n = r.size(); if (n < 3) return; Road o = new Road(); o.kind = kind; o.a = from.id; o.b = to.id; o.x = new double[n]; o.z = new double[n]; o.y = new double[n]; o.s = new double[n]; o.bridge = new boolean[n];
        Layout.Col c = new Layout.Col(); double[] nat = new double[n];
        for (int i = 0; i < n; i++) { o.x[i] = r.get(i)[0]; o.z[i] = r.get(i)[1]; if (i > 0) o.s[i] = o.s[i - 1] + Math.hypot(o.x[i] - o.x[i - 1], o.z[i] - o.z[i - 1]); l.wild((int) Math.floor(o.x[i]), (int) Math.floor(o.z[i]), c); nat[i] = c.h; o.bridge[i] = c.h < Geo.SEA - 0.5; }
        // a bridge begins and ends a little inland
        boolean[] br = o.bridge.clone(); for (int i = 0; i < n; i++) if (br[i]) { for (int k = -2; k <= 2; k++) if (i + k > 0 && i + k < n - 1) o.bridge[i + k] = true; }
        for (int i = 0; i < n; i++) o.y[i] = Math.max(nat[i], Geo.SEA + 2.5);
        // long bridges rise in the middle so that ships pass under
        for (int i = 0; i < n; ) { if (!o.bridge[i]) { i++; continue; } int j = i; while (j < n && o.bridge[j]) j++; double len = o.s[Math.min(n - 1, j)] - o.s[i]; for (int k = i; k < j; k++) { double d = Math.min(o.s[k] - o.s[i], o.s[Math.min(n - 1, j)] - o.s[k]); o.y[k] = Geo.SEA + 5.5 + (len > 180 ? Math.min(20, Math.max(0, d - 16) / 4.5) : 0); } i = j; }
        // smooth, then hold the ends to the gates and the slope to one in five
        for (int it = 0; it < 3; it++) { double[] t = o.y.clone(); for (int i = 1; i < n - 1; i++) if (!o.bridge[i]) { double sum = 0; int cnt = 0; for (int k = -4; k <= 4; k++) if (i + k >= 0 && i + k < n) { sum += t[i + k]; cnt++; } o.y[i] = sum / cnt; } }
        o.y[0] = from.y + 0.5; o.y[n - 1] = to.y + 0.5; if (n > 4) { o.y[1] = o.y[0]; o.y[n - 2] = o.y[n - 1]; }
        for (int it = 0; it < 2; it++) { for (int i = 1; i < n; i++) { double m = 1.6; if (o.y[i] > o.y[i - 1] + m) o.y[i] = o.y[i - 1] + m; if (o.y[i] < o.y[i - 1] - m) o.y[i] = o.y[i - 1] - m; } for (int i = n - 2; i >= 0; i--) { double m = 1.6; if (o.y[i] > o.y[i + 1] + m) o.y[i] = o.y[i + 1] + m; if (o.y[i] < o.y[i + 1] - m) o.y[i] = o.y[i + 1] - m; } }
        // a low road over water is a bridge too
        for (int i = 0; i < n; i++) if (nat[i] < Geo.SEA - 0.5 && o.y[i] < Geo.SEA + 3) o.y[i] = Geo.SEA + 3;
        // The far end is held to its gate as the near one is. The slope was set right from the near end on, and where the land before the far
        // gate lay higher or lower than the place, that pushed the end of the road off the level of the gate: a step of up to eight blocks
        // between the road and the street. Now the last stretch climbs or falls to the gate, one in five, and nothing else of the road moves.
        double[] y = o.y.clone(); y[n - 1] = to.y + 0.5; if (n > 4) y[n - 2] = y[n - 1];
        for (int i = (n > 4 ? n - 3 : n - 2); i >= 2 && !o.bridge[i]; i--) { double v = Math.max(y[i + 1] - 1.6, Math.min(y[i + 1] + 1.6, y[i])); if (v == y[i]) break; y[i] = v; }
        boolean moved = false; for (int i = 0; i < n; i++) if (Math.abs(y[i] - o.y[i]) > 1e-9) { moved = true; for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) regraded.add((long) Math.floorMod(((int) Math.floor(o.x[i]) >> 4) + dx, Geo.SIZE >> 4) << 32 | Math.floorMod(((int) Math.floor(o.z[i]) >> 4) + dz, Geo.SIZE >> 4)); }
        if (moved) { o.was = o.y; o.y = y; }
        int id = all.size(); all.add(o);
        List<List<Integer>> tmp = null;
        for (int i = 0; i + 1 < n; i++) {
            double r2 = HALF[kind] + 12; int a0 = (int) Math.floor((Math.min(o.x[i], o.x[i + 1]) - r2 + Geo.HALF) / CELL), a1 = (int) Math.floor((Math.max(o.x[i], o.x[i + 1]) + r2 + Geo.HALF) / CELL), b0 = (int) Math.floor((Math.min(o.z[i], o.z[i + 1]) - r2 + Geo.HALF) / CELL), b1 = (int) Math.floor((Math.max(o.z[i], o.z[i + 1]) + r2 + Geo.HALF) / CELL);
            for (int b = b0; b <= b1; b++) for (int a = a0; a <= a1; a++) { int k = Math.floorMod(b, CELLS) * CELLS + Math.floorMod(a, CELLS); int[] old = index[k]; if (old == null) index[k] = new int[]{id << 12 | i}; else { index[k] = Arrays.copyOf(old, old.length + 1); index[k][old.length] = id << 12 | i; } }
        }
    }

    /** What a column has to do with the roads: {distance from the middle, level, kind, distance along, bridge 0/1}, or null. */
    private double[] nearest(int x, int z) { return nearest(x, z, false); }
    private double[] nearest(int x, int z, boolean old) {
        int[] segs = index[((z + Geo.HALF) / CELL) * CELLS + (x + Geo.HALF) / CELL]; if (segs == null) return null;
        double best = 1e9, by = 0, bs = 0; int bk = 0; boolean bb = false; double px = x + 0.5, pz = z + 0.5;
        for (int sg : segs) {
            Road o = all.get(sg >>> 12); int i = sg & 4095; double ax = o.x[i], az = o.z[i], bx = o.x[i + 1] - ax, bz = o.z[i + 1] - az, qx = Geo.delta(ax, px), qz = Geo.delta(az, pz);
            double t = Nz.clamp((qx * bx + qz * bz) / (bx * bx + bz * bz), 0, 1), dx = qx - bx * t, dz = qz - bz * t, d = Math.sqrt(dx * dx + dz * dz) - (HALF[o.kind] - HALF[2]);
            double[] oy = old && o.was != null ? o.was : o.y;
            if (d < best) { best = d; by = oy[i] + (oy[i + 1] - oy[i]) * t; bk = o.kind; bs = o.s[i] + (o.s[i + 1] - o.s[i]) * t; bb = o.bridge[i] && o.bridge[i + 1] || (t < 0.5 ? o.bridge[i] : o.bridge[i + 1]); }
        }
        if (best > 14) return null;
        return new double[]{best + (HALF[bk] - HALF[2]), by, bk, bs, bb ? 1 : 0};
    }

    /** Does any road pass through this chunk or close by it? */
    public boolean any(int cx, int cz) { return index[((Geo.wrap(cz << 4) + Geo.HALF) / CELL) * CELLS + (Geo.wrap(cx << 4) + Geo.HALF) / CELL] != null; }
    /** How a column stands to the nearest road: {blocks from the middle of it, the level of the carriageway, half its width, 1 on a bridge}; null where none is near. */
    public double[] by(int x, int z) { double[] r = nearest(Geo.wrap(x), Geo.wrap(z)); return r == null ? null : new double[]{r[0], r[1], HALF[(int) r[2]], r[4]}; }
    /** The verge beside the carriageway, in blocks: what {@link #shape} paves with gravel. */
    public static final double VERGE = 1.5;

    void shape(int x, int z, Layout.Col c) { shape(x, z, c, false); }
    void shape(int x, int z, Layout.Col c, boolean old) {
        if (c.site != null && c.cover != 0 || c.wet && c.site != null) return;
        double[] r = nearest(x, z, old); if (r == null) return;
        double half = HALF[(int) r[2]], d = r[0]; boolean bridge = r[4] > 0;
        if (bridge && c.h < r[1] - 1.0) { if (d <= half + 1) c.road = 3; return; }   // the deck is built, the land under it stays; where a bank stands as high as the deck the road is cut into it like anywhere else
        if (c.site != null) return;
        if (d <= half) {
            c.h = r[1]; c.road = 1; c.river = 1; int kind = (int) r[2];
            if (kind == TRACK) { c.cover = Nz.rnd(x, z, 91) < 0.7f ? P.GRAVEL : PACKED; c.under = B.STONE; }           // nothing a tree would take root in
            else { c.cover = d < 0.6 && Math.floorMod((int) r[3], 10) < 5 ? P.WHITE_LINE : d > half - 1.0 ? P.ASPHALT_WORN : P.ASPHALT; c.under = B.STONE; }
        } else if (d <= half + 9) { double w = 1 - Nz.smooth(half, half + 9, d); c.h = c.h + (r[1] - 0.4 - c.h) * w; if (d <= half + 1.5) { c.road = 2; c.river = Math.max(c.river, 0.8f); if (c.h >= Geo.SEA - 1) { c.cover = P.GRAVEL; c.under = B.STONE; } } }
    }

    /** Bridges: a deck, railings, piers down to the bottom. */
    void build(short[] b, int cx, int cz) { build(b, cx, cz, false); }
    void build(short[] b, int cx, int cz, boolean old) {
        int x0 = Geo.wrap(cx << 4), z0 = Geo.wrap(cz << 4);
        int[] segs = index[((z0 + Geo.HALF) / CELL) * CELLS + (x0 + Geo.HALF) / CELL]; if (segs == null) return;
        boolean any = false; for (int sg : segs) { Road o = all.get(sg >>> 12); int i = sg & 4095; if (o.bridge[i] || o.bridge[i + 1]) { any = true; break; } } if (!any) return;
        for (int j = 0; j < 16; j++) for (int i = 0; i < 16; i++) {
            double[] r = nearest(x0 + i, z0 + j, old); if (r == null || r[4] == 0) continue; double half = HALF[(int) r[2]], d = r[0]; if (d > half + 1) continue;
            int y = (int) Math.floor(r[1]), k = j << 4 | i; if (y <= Geo.MIN_Y + 8 || y >= Geo.MAX_Y - 8) continue;
            int ground = Geo.MAX_Y - 1; while (ground > Geo.MIN_Y && (b[(ground - Geo.MIN_Y) << 8 | k] == 0 || b[(ground - Geo.MIN_Y) << 8 | k] == B.WATER)) ground--;
            if (ground >= y) continue;                                             // the land has come up to the road
            boolean edge = d > half;
            b[(y - Geo.MIN_Y) << 8 | k] = edge ? P.CONC : d < 0.6 && Math.floorMod((int) r[3], 10) < 5 ? P.WHITE_LINE : P.ASPHALT; b[(y - 1 - Geo.MIN_Y) << 8 | k] = P.CONC;
            if (edge) { b[(y + 1 - Geo.MIN_Y) << 8 | k] = P.CONC_WALL; if (Math.floorMod((int) r[3], 24) == 0) { b[(y + 2 - Geo.MIN_Y) << 8 | k] = P.CONC_WALL; b[(y + 3 - Geo.MIN_Y) << 8 | k] = P.SEA_LANTERN; } }
            else for (int q = 1; q <= 5; q++) b[(y + q - Geo.MIN_Y) << 8 | k] = 0;
            // a pier every forty blocks, two blocks across
            if (Math.floorMod((int) r[3], 40) < 3 && d <= half - 1) for (int q = y - 2; q > ground; q--) b[(q - Geo.MIN_Y) << 8 | k] = P.CONC;
        }
    }
}
