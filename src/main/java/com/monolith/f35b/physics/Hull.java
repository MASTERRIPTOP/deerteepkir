package com.monolith.f35b.physics;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Solid matter of a machine, taken from its mesh by tools/gen_hulls.py: square columns, each with the stretches of height where there is something.
 * One group for everything that moves as a whole. No game classes, so it can be tried out on its own.
 */
public final class Hull {
    public static final Map<String, Hull> ALL = new HashMap<>();
    public final Map<String, Group> groups = new LinkedHashMap<>();
    /** Farthest corner from the origin of the mesh. */
    public double reach;

    public static final class Group {
        public String name;
        public V3 pivot, axis;
        public double c, x0, z0, lo = 1e9, hi = -1e9;
        public int nx, nz;
        int[] start;
        float[] y;                              // from, to, from, to
        public double x1() { return x0 + nx * c; }
        public double z1() { return z0 + nz * c; }
        public int spans() { return y.length / 2; }

        private int ix(double x) { return (int) Math.floor((x - x0) / c); }
        private int iz(double z) { return (int) Math.floor((z - z0) / c); }
        private boolean off(double ax, double ay, double az, double bx, double by, double bz) { return bx <= x0 || ax >= x1() || bz <= z0 || az >= z1() || by <= lo || ay >= hi; }

        private static final double E = 1e-6;
        /** How far a box may go along an axis (0 x, 1 y, 2 z) before it touches something; what it is already in does not hold it. */
        public double sweep(int axis, double[] b, double d) {
            if (Math.abs(d) < 1e-9) return 0;
            double ax = b[0], ay = b[1], az = b[2], bx = b[3], by = b[4], bz = b[5];
            if (axis == 0) { if (d > 0) bx += d; else ax += d; } else if (axis == 1) { if (d > 0) by += d; else ay += d; } else { if (d > 0) bz += d; else az += d; }
            if (off(ax, ay, az, bx, by, bz)) return d;
            for (int i = Math.max(0, ix(ax + E)), i1 = Math.min(nx - 1, ix(bx - E)); i <= i1; i++) for (int k = Math.max(0, iz(az + E)), k1 = Math.min(nz - 1, iz(bz - E)); k <= k1; k++) {
                int n = i * nz + k;
                for (int s = start[n]; s < start[n + 1]; s++) {
                    double p = y[2 * s], q = y[2 * s + 1];
                    if (axis == 1) {
                        if (d < 0) { if (q <= b[1] + E && q > b[1] + d) d = Math.min(0, q - b[1]); }
                        else if (p >= b[4] - E && p < b[4] + d) d = Math.max(0, p - b[4]);
                    } else if (q > b[1] + E && p < b[4] - E) {
                        double lo = axis == 0 ? x0 + i * c : z0 + k * c, hi = lo + c, from = b[axis], to = b[axis + 3];
                        if (d > 0) { if (lo >= to - E && lo < to + d) d = Math.max(0, lo - to); }
                        else if (hi <= from + E && hi > from + d) d = Math.min(0, hi - from);
                    }
                }
            }
            return d;
        }

        public boolean overlaps(double[] b) {
            if (off(b[0], b[1], b[2], b[3], b[4], b[5])) return false;
            for (int i = Math.max(0, ix(b[0] + E)), i1 = Math.min(nx - 1, ix(b[3] - E)); i <= i1; i++) for (int k = Math.max(0, iz(b[2] + E)), k1 = Math.min(nz - 1, iz(b[5] - E)); k <= k1; k++) {
                int n = i * nz + k;
                for (int s = start[n]; s < start[n + 1]; s++) if (y[2 * s + 1] > b[1] + 1e-4 && y[2 * s] < b[4] - 1e-4) return true;
            }
            return false;
        }

        /** From where to where there is anything in a column, or null. */
        public double[] span(int i, int k) { int n = i * nz + k, a = start[n], b = start[n + 1]; return a == b ? null : new double[]{y[2 * a], y[2 * b - 1]}; }
        /** The thickest piece of a column, or null: a biplane has two wings in one. */
        public double[] solid(int i, int k) { double[] r = null; int n = i * nz + k; for (int s = start[n]; s < start[n + 1]; s++) if (r == null || y[2 * s + 1] - y[2 * s] > r[1] - r[0]) r = new double[]{y[2 * s], y[2 * s + 1]}; return r; }
        /** Highest surface at or below a height in this column, or NaN. */
        public double top(double x, double z, double below) {
            int i = ix(x), k = iz(z);
            if (i < 0 || k < 0 || i >= nx || k >= nz) return Double.NaN;
            double r = Double.NaN;
            for (int s = start[i * nz + k]; s < start[i * nz + k + 1]; s++) if (y[2 * s + 1] <= below) r = y[2 * s + 1];
            return r;
        }

        /** Where a segment first meets matter, as a share of its length, or -1. Goes from column to column. */
        public double ray(V3 a, V3 b) {
            V3 d = b.sub(a);
            double t0 = 0, t1 = 1;
            double[] o = {a.x, a.y, a.z}, v = {d.x, d.y, d.z}, l = {x0, lo, z0}, h = {x1(), hi, z1()};
            for (int i = 0; i < 3; i++) {
                if (Math.abs(v[i]) < 1e-12) { if (o[i] < l[i] || o[i] > h[i]) return -1; continue; }
                double p = (l[i] - o[i]) / v[i], q = (h[i] - o[i]) / v[i];
                t0 = Math.max(t0, Math.min(p, q)); t1 = Math.min(t1, Math.max(p, q));
            }
            if (t0 > t1) return -1;
            double t = t0;
            int i = clamp(ix(a.x + d.x * (t + 1e-9)), nx), k = clamp(iz(a.z + d.z * (t + 1e-9)), nz), si = d.x > 0 ? 1 : -1, sk = d.z > 0 ? 1 : -1;
            for (int guard = nx + nz + 4; guard > 0; guard--) {
                double tx = Math.abs(d.x) < 1e-12 ? 9 : (x0 + (i + (si > 0 ? 1 : 0)) * c - a.x) / d.x, tz = Math.abs(d.z) < 1e-12 ? 9 : (z0 + (k + (sk > 0 ? 1 : 0)) * c - a.z) / d.z, e = Math.min(t1, Math.min(tx, tz));
                double ya = a.y + d.y * t, yb = a.y + d.y * e, best = 9;
                for (int s = start[i * nz + k]; s < start[i * nz + k + 1]; s++) {
                    double p = y[2 * s], q = y[2 * s + 1];
                    if (Math.max(ya, yb) < p || Math.min(ya, yb) > q) continue;
                    if (ya >= p && ya <= q) best = Math.min(best, t);
                    else best = Math.min(best, ((ya > q ? q : p) - a.y) / d.y);
                }
                if (best <= 1) return Math.max(0, best);
                if (e >= t1 - 1e-12) return -1;
                t = e;
                if (tx < tz) i += si; else k += sk;
                if (i < 0 || k < 0 || i >= nx || k >= nz) return -1;
            }
            return -1;
        }
        private static int clamp(int i, int n) { return Math.max(0, Math.min(n - 1, i)); }
    }

    /** Where the frame of a group stands in the world. */
    public record Pose(V3 at, Quat q) {
        public V3 out(V3 p) { return at.add(q.rot(p)); }
        public V3 in(V3 w) { return q.inv(w.sub(at)); }
        /** The same thing after it has been turned about a point of its own. */
        public Pose turned(V3 pivot, V3 axis, double rad) {
            if (Math.abs(rad) < 1e-5) return this;
            Quat r = Quat.axisAngle(axis, rad);
            return new Pose(out(pivot.sub(r.rot(pivot))), q.mul(r));
        }
        public Pose moved(V3 d) { return new Pose(out(d), q); }
    }

    /** What became of a step: the way that is left, whether the feet found something, whether a side was in the way. */
    public static final class Way { public V3 m; public boolean floor, wall, roof; }

    private static double[] box(V3 p, double w, double h) { return new double[]{p.x - w, p.y, p.z - w, p.x + w, p.y + h, p.z + w}; }
    private static void shift(double[] b, double x, double y, double z) { b[0] += x; b[3] += x; b[1] += y; b[4] += y; b[2] += z; b[5] += z; }

    /**
     * A body that stands upright walks against one group. The body is taken as if it stood square to the machine; that is less than a hand's breadth off.
     * @param at feet  @param w half the width  @param grounded may climb a step  @param snap how far it is pulled down to keep to a slope
     */
    public static Way walk(Group g, Pose f, V3 at, double w, double h, V3 m, boolean grounded, double step, double snap) {
        Way r = new Way();
        r.m = m;
        double up = f.q.up().y;
        if (up < 0.45) return r;                                                          // on its side: nothing to stand on
        double[] b = box(f.in(at), w, h);
        double len = m.len() + step + snap + 0.1;
        if (g.off(b[0] - len, b[1] - len, b[2] - len, b[3] + len, b[4] + len, b[5] + len)) return r;
        double my = m.y, back = 0;                                                          // a step is measured from where the feet stood, not from where they have sunk to
        if (m.y != 0) {
            V3 u = f.q.inv(new V3(0, m.y, 0));
            double y = g.sweep(1, b, u.y);
            if (grounded && y < 0) back = -y;
            if (y != u.y) { my = m.y * (y / u.y); if (m.y < 0) r.floor = true; else r.roof = true; }
            shift(b, 0, y, 0);
        }
        V3 u = f.q.inv(new V3(m.x, 0, m.z));
        boolean blocked = false;
        V3 go = u;
        if (Math.abs(m.x) + Math.abs(m.z) > 1e-9) {
            double[] s = flat(g, b, u);
            blocked = off(s[0], u.x) || off(s[2], u.z);
            // a whole step first; under a low lintel there is no room for it, but for a sill there still is
            if (blocked && step > 0 && (grounded || r.floor)) for (double rise = step; rise > 0.01 && blocked; rise *= 0.4) {
                double[] q = b.clone();
                shift(q, 0, back, 0);
                double high = g.sweep(1, q, rise);
                shift(q, 0, high, 0);
                high += back;
                double[] k = flat(g, q, new V3(u.x, 0, u.z));
                if (k[0] * k[0] + k[2] * k[2] > s[0] * s[0] + s[2] * s[2] + 1e-7) {
                    shift(q, k[0], 0, k[2]);
                    double low = g.sweep(1, q, -high);
                    s = new double[]{k[0], high + low, k[2]};
                    blocked = off(k[0], u.x) || off(k[2], u.z);
                    r.floor = true;
                }
            }
            go = new V3(s[0], s[1], s[2]);
            shift(b, s[0], s[1], s[2]);
        }
        if (snap > 0 && m.y <= 0 && !r.floor) {
            double d = g.sweep(1, b, -snap);
            if (d != -snap) { r.floor = true; go = go.add(new V3(0, d, 0)); }
        }
        V3 out = f.q.rot(go);
        double x = blocked ? out.x : m.x, z = blocked ? out.z : m.z;
        // along a slope the height follows from the way over the ground
        double y = blocked ? out.y : level(f.q, m.x, m.z, go.y);
        r.wall = blocked;
        r.m = new V3(x, my + y, z);
        return r;
    }
    private static boolean off(double a, double b) { return Math.abs(a - b) > 1e-7; }
    /** Height gained by going x, z over the ground while rising by dy from the deck. */
    private static double level(Quat q, double x, double z, double dy) {
        V3 n = q.up();
        V3 u = q.inv(new V3(x, 0, z));
        return (dy - u.y) / Math.max(0.3, n.y);
    }
    private static double[] flat(Group g, double[] box, V3 u) {
        double[] b = box.clone(), s = {u.x, u.y, u.z};
        s[1] = g.sweep(1, b, u.y); shift(b, 0, s[1], 0);
        if (Math.abs(u.x) >= Math.abs(u.z)) { s[0] = g.sweep(0, b, u.x); shift(b, s[0], 0, 0); s[2] = g.sweep(2, b, u.z); }
        else { s[2] = g.sweep(2, b, u.z); shift(b, 0, 0, s[2]); s[0] = g.sweep(0, b, u.x); }
        return s;
    }

    public static boolean inside(Group g, Pose f, V3 at, double w, double h) { return g.overlaps(box(f.in(at), w, h)); }
    /** Is there a floor of this group at most that far below the feet. */
    public static boolean under(Group g, Pose f, V3 at, double w, double far) { if (f.q.up().y < 0.45) return false; double[] b = box(f.in(at), w, 0.5); return g.sweep(1, b, -far) != -far; }

    /** The shortest way out for somebody the machine has run into: a little up, or to a side. Null if he is not in it or there is none. */
    public static V3 push(Group g, Pose f, V3 at, double w, double h, double most) {
        V3 p = f.in(at);
        if (!g.overlaps(box(p, w, h))) return null;
        for (double d = 0.05; d <= most; d += 0.05) {
            if (d <= 0.65 && !g.overlaps(box(p.add(new V3(0, d, 0)), w, h))) return f.q.rot(new V3(0, d, 0));
            V3 best = null;
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                V3 s = new V3(Math.cos(a) * d, 0, Math.sin(a) * d);
                if (!g.overlaps(box(p.add(s), w, h)) && (best == null || i % 2 == 0)) { best = s; if (i % 2 == 0) break; }
            }
            if (best != null) return f.q.rot(best);
        }
        return null;
    }

    public static void load() {
        ALL.clear();
        try (InputStream raw = Hull.class.getResourceAsStream("/data/monolith_f35b/hulls.bin"); DataInputStream in = new DataInputStream(new GZIPInputStream(raw, 1 << 16))) {
            for (int n = in.readUnsignedShort(); n > 0; n--) {
                String id = name(in);
                Hull h = new Hull();
                for (int k = in.readUnsignedByte(); k > 0; k--) {
                    Group g = new Group();
                    g.name = name(in);
                    g.pivot = new V3(in.readFloat(), in.readFloat(), in.readFloat());
                    g.axis = new V3(in.readFloat(), in.readFloat(), in.readFloat());
                    g.c = in.readFloat(); g.c = Math.round(g.c * 1000) / 1000.0; g.x0 = in.readFloat(); g.z0 = in.readFloat();
                    g.nx = in.readUnsignedShort(); g.nz = in.readUnsignedShort();
                    g.start = new int[g.nx * g.nz + 1];
                    for (int i = 0; i < g.nx * g.nz; i++) g.start[i + 1] = g.start[i] + in.readUnsignedByte();
                    g.y = new float[2 * g.start[g.nx * g.nz]];
                    for (int i = 0; i < g.y.length; i++) { g.y[i] = in.readShort() / 64f; g.lo = Math.min(g.lo, g.y[i]); g.hi = Math.max(g.hi, g.y[i]); }
                    double x = Math.max(Math.abs(g.x0), Math.abs(g.x1())), z = Math.max(Math.abs(g.z0), Math.abs(g.z1())), y = Math.max(Math.abs(g.lo), Math.abs(g.hi));
                    h.reach = Math.max(h.reach, Math.sqrt(x * x + y * y + z * z));
                    h.groups.put(g.name, g);
                }
                ALL.put(id, h);
            }
        } catch (IOException | RuntimeException e) { throw new IllegalStateException("hulls.bin", e); }
    }
    private static String name(DataInputStream in) throws IOException { return new String(in.readNBytes(in.readUnsignedByte()), java.nio.charset.StandardCharsets.UTF_8); }
}
