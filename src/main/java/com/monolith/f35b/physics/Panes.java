package com.monolith.f35b.physics;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** The windows of a machine, taken from its mesh by tools/gen_glass.py, in the frame of the mesh. No game classes, so it can be tried out on its own. */
public final class Panes {
    public static final Map<String, Panes> ALL = new HashMap<>();
    /** What it takes: 0 any bullet, 1 a rifle is held until the glass is worn, 2 as thick as a hand. */
    public int armour;
    public Pane[] panes;

    public static final class Pane {
        /** Which part of the mesh it sits in, without the "@glass". */
        public String part;
        public V3 look, mid;
        public float area;
        /** The glass of a headlight: it breaks, but there is an engine behind it and nobody sits there. */
        public boolean lamp;
        /** Four corners a quad, twelve numbers. */
        public float[] q;
        float x0 = 1e9f, y0 = 1e9f, z0 = 1e9f, x1 = -1e9f, y1 = -1e9f, z1 = -1e9f;

        /** Where a segment goes through it, as a share of its length, or -1. */
        double ray(V3 a, V3 d, double[] n) {
            if (lamp && look.dot(d) > 0) return -1;                                       // from behind there is the whole car in between
            double t0 = 0, t1 = 1; double[] o = {a.x, a.y, a.z}, v = {d.x, d.y, d.z}, l = {x0 - 0.01, y0 - 0.01, z0 - 0.01}, h = {x1 + 0.01, y1 + 0.01, z1 + 0.01};
            for (int i = 0; i < 3; i++) {
                if (Math.abs(v[i]) < 1e-12) { if (o[i] < l[i] || o[i] > h[i]) return -1; continue; }
                double p = (l[i] - o[i]) / v[i], r = (h[i] - o[i]) / v[i];
                t0 = Math.max(t0, Math.min(p, r)); t1 = Math.min(t1, Math.max(p, r));
            }
            if (t0 > t1) return -1;
            double best = 9;
            for (int i = 0; i < q.length; i += 12) for (int k = 0; k < 2; k++) {
                int b = i + 3 + 3 * k, c = b + 3;
                double e1x = q[b] - q[i], e1y = q[b + 1] - q[i + 1], e1z = q[b + 2] - q[i + 2], e2x = q[c] - q[i], e2y = q[c + 1] - q[i + 1], e2z = q[c + 2] - q[i + 2];
                double px = d.y * e2z - d.z * e2y, py = d.z * e2x - d.x * e2z, pz = d.x * e2y - d.y * e2x, det = e1x * px + e1y * py + e1z * pz;
                if (Math.abs(det) < 1e-12) continue;
                double sx = a.x - q[i], sy = a.y - q[i + 1], sz = a.z - q[i + 2], u = (sx * px + sy * py + sz * pz) / det;
                if (u < -1e-6 || u > 1 + 1e-6) continue;
                double rx = sy * e1z - sz * e1y, ry = sz * e1x - sx * e1z, rz = sx * e1y - sy * e1x, w = (d.x * rx + d.y * ry + d.z * rz) / det;
                if (w < -1e-6 || u + w > 1 + 1e-6) continue;
                double t = (e2x * rx + e2y * ry + e2z * rz) / det;
                if (t < 0 || t > 1 || t >= best) continue;
                best = t; n[0] = e1y * e2z - e1z * e2y; n[1] = e1z * e2x - e1x * e2z; n[2] = e1x * e2y - e1y * e2x;
            }
            return best > 1 ? -1 : best;
        }
    }

    /** @param at in the frame of the mesh @param n the way this spot of the glass looks, towards where the line comes from */
    public record Hit(int pane, double t, V3 at, V3 n) { }

    /** The first window on a segment at or after `least`. */
    public Hit ray(V3 a, V3 b, double least) {
        V3 d = b.sub(a), s = a.add(d.mul(least)), r = b.sub(s);
        double best = 9; int k = -1; double[] n = new double[3], m = null;
        for (int i = 0; i < panes.length; i++) { double t = panes[i].ray(s, r, n); if (t >= 0 && t < best) { best = t; k = i; m = n.clone(); } }
        if (k < 0) return null;
        V3 u = new V3(m[0], m[1], m[2]).norm();
        return new Hit(k, least + best * (1 - least), s.add(r.mul(best)), u.dot(d) > 0 ? u.neg() : u);
    }

    private static String name(DataInputStream in) throws IOException { byte[] b = new byte[in.readUnsignedByte()]; in.readFully(b); return new String(b, java.nio.charset.StandardCharsets.UTF_8); }
    public static void load() {
        ALL.clear();
        try (InputStream raw = Panes.class.getResourceAsStream("/data/monolith_f35b/glass.bin"); DataInputStream in = new DataInputStream(new GZIPInputStream(raw, 1 << 16))) {
            for (int n = in.readUnsignedShort(); n > 0; n--) {
                String id = name(in); Panes p = new Panes(); p.armour = in.readUnsignedByte(); p.panes = new Pane[in.readUnsignedByte()];
                for (int i = 0; i < p.panes.length; i++) {
                    Pane g = p.panes[i] = new Pane(); g.part = name(in); g.look = new V3(in.readFloat(), in.readFloat(), in.readFloat()); g.area = in.readFloat(); g.q = new float[in.readUnsignedShort() * 12];
                    double x = 0, y = 0, z = 0;
                    for (int k = 0; k < g.q.length; k += 3) {
                        float a = g.q[k] = in.readFloat(), b = g.q[k + 1] = in.readFloat(), c = g.q[k + 2] = in.readFloat(); x += a; y += b; z += c;
                        g.x0 = Math.min(g.x0, a); g.x1 = Math.max(g.x1, a); g.y0 = Math.min(g.y0, b); g.y1 = Math.max(g.y1, b); g.z0 = Math.min(g.z0, c); g.z1 = Math.max(g.z1, c);
                    }
                    double w = 3.0 / g.q.length; g.mid = new V3(x * w, y * w, z * w);
                }
                for (Pane g : p.panes) g.lamp = g.part.equals("headlight") || g.part.equals("taillight");
                ALL.put(id, p);
            }
        } catch (IOException | RuntimeException e) { throw new IllegalStateException("glass.bin", e); }
    }
}
