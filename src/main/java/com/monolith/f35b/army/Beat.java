package com.monolith.f35b.army;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The beat of a marching company: a closed way round a place, over ground of whatever shape, and where on it each man of the column stands.
 * Knows nothing about the game, so tools can run it and draw it without one.
 */
public final class Beat {
    /** What the ground is like in a column of blocks. */
    public interface Ground {
        int NONE = Integer.MIN_VALUE;
        /** The height a man's boots are at there, or NONE where he cannot stand. {@code near}: about this height, where there is more than one floor. */
        int at(int x, int z, int near);
        /** 1 for plain ground, less for a road, more for brush. */
        float cost(int x, int y, int z);
    }
    /** A way in points a step apart: where, how far from the beginning, and how much room there is to the left and to the right of it. */
    public static final class Way {
        public final double[] x, y, z, s; public final float[] left, right; public final double length;
        /** There and back again rather than round: each way keeps to its right side. */
        public final boolean shuttle;
        Way(double[] x, double[] y, double[] z, float[] left, float[] right, boolean shuttle) {
            this.x = x; this.y = y; this.z = z; this.left = left; this.right = right; this.shuttle = shuttle; int n = x.length; s = new double[n];
            for (int i = 1; i < n; i++) s[i] = s[i - 1] + Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
            length = s[n - 1] + Math.hypot(x[0] - x[n - 1], z[0] - z[n - 1]);
        }
        public int size() { return x.length; }
        /** The point at this distance along it: x, y, z, then which way it goes there (dx, dz of length one), then the room left and right. */
        public void at(double d, double[] out) {
            int n = x.length; d = ((d % length) + length) % length; int i = Arrays.binarySearch(s, d); if (i < 0) i = -i - 2; if (i < 0) i = 0; int j = (i + 1) % n;
            double seg = (j == 0 ? length : s[j]) - s[i], f = seg < 1e-9 ? 0 : (d - s[i]) / seg;
            out[0] = x[i] + (x[j] - x[i]) * f; out[1] = y[i] + (y[j] - y[i]) * f; out[2] = z[i] + (z[j] - z[i]) * f;
            // the way it goes is taken over some steps, or a column would twitch at every corner of a block
            int a = (i + n - 2) % n, b = (i + 3) % n; double dx = x[b] - x[a], dz = z[b] - z[a], l = Math.hypot(dx, dz); if (l < 1e-6) { dx = 0; dz = 1; l = 1; }
            out[3] = dx / l; out[4] = dz / l; out[5] = left[i] + (left[j] - left[i]) * f; out[6] = right[i] + (right[j] - right[i]) * f;
        }
        /** How far along it the point nearest to this place is. */
        public double nearest(double px, double pz) { int k = 0; double best = 1e18; for (int i = 0; i < x.length; i++) { double d = (x[i] - px) * (x[i] - px) + (z[i] - pz) * (z[i] - pz); if (d < best) { best = d; k = i; } } return s[k]; }
    }

    // ------------------------------------------------------------------ the way
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static long key(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }
    private record Node(int x, int y, int z, double g, double f, Node from) { }

    /** How open it is about a place where one can stand: 0 in a passage one man wide .. 8 in the open. */
    private static int open(Ground g, int x, int y, int z) { int n = 0; for (int[] q : STEPS) { int h = g.at(x + q[0], z + q[1], y); if (h != Ground.NONE && Math.abs(h - y) <= 1) n++; } return n; }

    /** The cheapest walk between two places, or null. No step of it is higher than a block, no corner is cut. {@code most}: how many places it may look at. */
    static List<int[]> walk(Ground g, int[] a, int[] b, int pad, int most) {
        int x0 = Math.min(a[0], b[0]) - pad, x1 = Math.max(a[0], b[0]) + pad, z0 = Math.min(a[2], b[2]) - pad, z1 = Math.max(a[2], b[2]) + pad;
        PriorityQueue<Node> open = new PriorityQueue<>((p, q) -> Double.compare(p.f, q.f)); java.util.HashMap<Long, Double> best = new java.util.HashMap<>();
        open.add(new Node(a[0], a[1], a[2], 0, 0, null)); best.put(key(a[0], a[2]), 0.0); int seen = 0;
        while (!open.isEmpty() && seen++ < most) {
            Node n = open.poll(); if (n.g > best.getOrDefault(key(n.x, n.z), 1e18) + 1e-9) continue;
            if (n.x == b[0] && n.z == b[2] && Math.abs(n.y - b[1]) <= 2) { List<int[]> r = new ArrayList<>(); for (Node q = n; q != null; q = q.from) r.add(0, new int[]{q.x, q.y, q.z}); return r; }
            for (int[] q : STEPS) {
                int x = n.x + q[0], z = n.z + q[1]; if (x < x0 || x > x1 || z < z0 || z > z1) continue; int y = g.at(x, z, n.y); if (y == Ground.NONE || Math.abs(y - n.y) > 1) continue;
                boolean slant = q[0] != 0 && q[1] != 0; if (slant) { int h1 = g.at(n.x + q[0], n.z, n.y), h2 = g.at(n.x, n.z + q[1], n.y); if (h1 == Ground.NONE || h2 == Ground.NONE || Math.abs(h1 - n.y) > 1 || Math.abs(h2 - n.y) > 1) continue; }
                double c = n.g + (slant ? 1.4142 : 1) * g.cost(x, y, z) * (1 + 0.16 * (8 - open(g, x, y, z))) + (y != n.y ? 0.6 : 0); long k = key(x, z); if (c >= best.getOrDefault(k, 1e18)) continue;
                best.put(k, c); double dx = Math.abs(x - b[0]), dz = Math.abs(z - b[2]); open.add(new Node(x, y, z, c, c + 0.45 * (Math.max(dx, dz) + 0.41 * Math.min(dx, dz)), n));
            }
        }
        return null;
    }

    /**
     * A way round a middle, at about this distance from it. Where it cannot be closed, the longest piece of it is walked there and back.
     * @param near the height of the middle @return null where there is nowhere to march
     */
    public static Way round(Ground g, int cx, int near, int cz, int radius) {
        int n = Math.max(10, Math.min(40, (int) Math.round(2 * Math.PI * radius / 11))); List<int[]> gates = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n; int[] best = null; double bs = -1e9;
            for (int k = 0; k <= 9; k++) {
                int r = radius + (k % 2 == 0 ? k / 2 : -(k + 1) / 2) * 2; int x = cx + (int) Math.round(Math.cos(a) * r), z = cz + (int) Math.round(Math.sin(a) * r), y = g.at(x, z, near); if (y == Ground.NONE) continue;
                double w = open(g, x, y, z) - 0.55 * k - 1.5 * Math.max(0, Math.abs(y - near) - 6) * 0.2 - 3 * (g.cost(x, y, z) - 1); if (w > bs) { bs = w; best = new int[]{x, y, z}; }
            }
            if (best != null && bs > 1) gates.add(best);
        }
        if (gates.size() < 2) return null;
        // from gate to gate; one that cannot be reached is left out
        int m = gates.size(); List<List<int[]>> runs = new ArrayList<>(); List<int[]> run = new ArrayList<>(); int at = 0; boolean closed = false; int first = 0;
        run.add(gates.get(0));
        for (int i = 1; i <= m; i++) {
            int[] to = gates.get(i % m); List<int[]> w = walk(g, gates.get(at), to, 9, 5200);
            if (w == null && i < m && i - at < 3) continue;                                     // perhaps the one after it
            if (w == null) { if (run.size() > 8) runs.add(run); run = new ArrayList<>(); at = i % m; run.add(gates.get(at)); first = at; if (i == m) break; continue; }
            run.addAll(w.subList(1, w.size())); at = i % m; if (i == m && first == 0) closed = true;
        }
        if (closed) { run.remove(run.size() - 1); return make(g, unspur(g, run), false); }
        if (run.size() > 8) runs.add(run); if (runs.isEmpty()) return null;
        // the last piece may run on into the first one
        if (runs.size() > 1) { List<int[]> z = runs.get(runs.size() - 1), a = runs.get(0); int[] e = z.get(z.size() - 1), b = a.get(0); if (e[0] == b[0] && e[2] == b[2]) { z.addAll(a.subList(1, a.size())); runs.remove(0); } }
        List<int[]> best = runs.get(0); for (List<int[]> r : runs) if (r.size() > best.size()) best = r; if (best.size() < 16) return null;
        return there(g, best);
    }
    /** A gate against a wall or a shore makes the way run up to it and back again beside itself: such a spur is cut off where its two sides are a step apart. */
    private static List<int[]> unspur(Ground g, List<int[]> c) {
        boolean cut = true; for (int pass = 0; cut && pass < 12; pass++) {
            cut = false; int n = c.size();
            for (int i = 0; i < n && !cut; i++) for (int len = Math.min(70, n / 3); len >= 5; len--) {
                int j = (i + len) % n; int[] a = c.get(i), b = c.get(j); int d = Math.max(Math.abs(a[0] - b[0]), Math.abs(a[2] - b[2])); if (d > 2 || Math.abs(a[1] - b[1]) > 1 || len < 3 * d + 4) continue;
                List<int[]> w = walk(g, a, b, 3, 200); if (w == null || w.size() > d + 2) continue;
                List<int[]> r = new ArrayList<>(); for (int k = j; k != i; k = (k + 1) % n) r.add(c.get(k)); r.add(a); for (int k = 1; k < w.size() - 1; k++) r.add(w.get(k)); c = r; cut = true; break;
            }
        }
        return c;
    }
    /** Along these places in turn: round if the last leads to the first, else there and back. */
    public static Way through(Ground g, List<int[]> places) {
        List<int[]> run = new ArrayList<>(); if (places.size() < 2) return null; run.add(places.get(0));
        for (int i = 1; i < places.size(); i++) { List<int[]> w = walk(g, run.get(run.size() - 1), places.get(i), 16, 20000); if (w != null) run.addAll(w.subList(1, w.size())); }
        if (run.size() < 16) return null; int[] a = run.get(0), b = run.get(run.size() - 1);
        if (Math.hypot(a[0] - b[0], a[2] - b[2]) < 40) { List<int[]> w = walk(g, b, a, 16, 20000); if (w != null) { run.addAll(w.subList(1, w.size() - 1)); return make(g, unspur(g, run), false); } }
        return there(g, run);
    }
    private static Way there(Ground g, List<int[]> one) { List<int[]> r = new ArrayList<>(one); for (int i = one.size() - 2; i > 0; i--) r.add(one.get(i)); return make(g, r, true); }

    /** From cells to a smooth line: every point is the mean of its neighbours, as long as one can stand there. */
    private static Way make(Ground g, List<int[]> c, boolean shuttle) {
        int n = c.size(); double[] x = new double[n], y = new double[n], z = new double[n]; for (int i = 0; i < n; i++) { x[i] = c.get(i)[0] + 0.5; y[i] = c.get(i)[1]; z[i] = c.get(i)[2] + 0.5; }
        for (int pass = 0; pass < 5; pass++) {
            double[] nx = x.clone(), nz = z.clone();
            for (int i = 0; i < n; i++) {
                double sx = 0, sz = 0; int w = 0; for (int k = -2; k <= 2; k++) { int j = ((i + k) % n + n) % n, u = 3 - Math.abs(k); sx += x[j] * u; sz += z[j] * u; w += u; } sx /= w; sz /= w;
                int h = g.at((int) Math.floor(sx), (int) Math.floor(sz), (int) Math.round(y[i])); if (h != Ground.NONE && Math.abs(h - y[i]) <= 1) { nx[i] = sx; nz[i] = sz; }
            }
            x = nx; z = nz;
        }
        for (int i = 0; i < n; i++) { int h = g.at((int) Math.floor(x[i]), (int) Math.floor(z[i]), (int) Math.round(y[i])); if (h != Ground.NONE) y[i] = h; }
        float[] l = new float[n], r = new float[n]; double[] ox = new double[n], oz = new double[n];
        for (int i = 0; i < n; i++) {
            int a = (i + n - 2) % n, b = (i + 2) % n; double dx = x[b] - x[a], dz = z[b] - z[a], q = Math.hypot(dx, dz); if (q < 1e-6) { dx = 0; dz = 1; q = 1; } dx /= q; dz /= q;
            l[i] = room(g, x[i], y[i], z[i], dz, -dx); r[i] = room(g, x[i], y[i], z[i], -dz, dx);
            if (shuttle) { double off = Math.min(1.7, Math.max(0, r[i] - 0.4)); ox[i] = -dz * off; oz[i] = dx * off; l[i] += (float) off; r[i] -= (float) off; }      // whoever comes back passes on the other side
        }
        if (shuttle) for (int i = 0; i < n; i++) { x[i] += ox[i]; z[i] += oz[i]; }
        // the narrowest place within a few steps counts: a file draws together before the gate, not in it
        float[] ll = new float[n], rr = new float[n]; for (int i = 0; i < n; i++) { ll[i] = rr[i] = 9; for (int k = -2; k <= 2; k++) { int j = ((i + k) % n + n) % n; ll[i] = Math.min(ll[i], l[j]); rr[i] = Math.min(rr[i], r[j]); } }
        return new Way(x, y, z, ll, rr, shuttle);
    }
    private static float room(Ground g, double x, double y, double z, double dx, double dz) {
        int h = (int) Math.round(y); float w = 0.3f;
        for (float d = 0.5f; d <= 3.5f; d += 0.5f) { int q = g.at((int) Math.floor(x + dx * d), (int) Math.floor(z + dz * d), h); if (q == Ground.NONE || Math.abs(q - h) > 1) break; h = q; w = d; } return w;
    }

    // ------------------------------------------------------------------ the column
    /** Men abreast, and paces between the rows and between the files. */
    public static final double DEEP = 1.45, WIDE = 1.12;
    public static int files(int men) { return men <= 6 ? 2 : men <= 14 ? 2 : men <= 24 ? 3 : 4; }
    /** How long the whole column is, from the one who leads it to the last row. */
    public static double deep(int men, int files) { return 2.2 + DEEP * Math.ceil((men - 1) / (double) files); }
    /**
     * Where a man of the column stands: number 0 leads it alone, the others follow in rows. Where the way is narrow, the files draw together and the men of a row fall
     * behind one another.
     * @param head how far along the way its leader has got @param out x, y, z and the way he looks (dx, dz)
     */
    public static void place(Way w, double head, int i, int files, double[] out) {
        double[] p = TMP.get(); if (i == 0) { w.at(head, p); System.arraycopy(p, 0, out, 0, 5); return; }
        int row = (i - 1) / files, col = (i - 1) % files; double d = head - 2.2 - DEEP * row; w.at(d, p);
        double half = (files - 1) / 2.0 * WIDE, l = Math.max(0, p[5] - 0.3), r = Math.max(0, p[6] - 0.3), have = Math.min(half, l) + Math.min(half, r), k = half < 1e-6 ? 1 : Math.min(1, have / (2 * half));
        double off = half < 1e-6 ? 0 : -Math.min(half, l) + (files == 1 ? 0 : col / (double) (files - 1)) * have;                                                  // minus: to the left of the way
        if (k < 0.75) w.at(d - (0.75 - k) * 1.9 * col * DEEP / files, p);
        out[0] = p[0] - p[4] * off; out[1] = p[1]; out[2] = p[2] + p[3] * off; out[3] = p[3]; out[4] = p[4];
    }
    private static final ThreadLocal<double[]> TMP = ThreadLocal.withInitial(() -> new double[7]);
    private Beat() { }
}
