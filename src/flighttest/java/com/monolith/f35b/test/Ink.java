package com.monolith.f35b.test;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/** Things that are in no shop: people who dance, glasses, garlands. Faces reckoned in plain numbers, so that they can be looked at without the game as well. */
public final class Ink {
    /** Faces with one picture, lit as the place they stand at is. For every corner: where, what of the picture, which way it looks, its colour. */
    public static final class Sheet {
        public final String tex; public final V3 at; public final boolean glow; public double[] q = new double[9 * 4 * 24]; public int n, light;
        Sheet(String tex, V3 at, boolean glow) { this.tex = tex; this.at = at; this.glow = glow; }
        void add(V3 p, double u, double v, V3 o, int rgb) { if (n + 9 > q.length) q = Arrays.copyOf(q, q.length * 2); q[n++] = p.x; q[n++] = p.y; q[n++] = p.z; q[n++] = u; q[n++] = v; q[n++] = o.x; q[n++] = o.y; q[n++] = o.z; q[n++] = rgb; }
        public int faces() { return n / 36; }
    }
    public final List<Sheet> sheets = new ArrayList<>();
    /** One colour and nothing on it. */
    public static final String PLAIN = "white";
    private Sheet now; private V3 o = V3.ZERO; private Quat r = Quat.ID; private double k = 1; private final Deque<Object[]> was = new ArrayDeque<>();

    public Ink on(String tex, V3 at, boolean glow) { now = new Sheet(tex, at, glow); sheets.add(now); return this; }
    /** The sheet that is being written on, and back to one that has been laid aside. */
    public Sheet sheet() { return now; }
    public Ink use(Sheet s) { now = s; return this; }
    public Ink push() { was.push(new Object[]{o, r, k}); return this; }
    public Ink pop() { Object[] w = was.pop(); o = (V3) w[0]; r = (Quat) w[1]; k = (Double) w[2]; return this; }
    public Ink home() { o = V3.ZERO; r = Quat.ID; k = 1; return this; }
    public Ink move(double x, double y, double z) { o = out(new V3(x, y, z)); return this; }
    public Ink move(V3 v) { o = out(v); return this; }
    public Ink turn(Quat q) { r = r.mul(q).normalize(); return this; }
    public Ink turn(double x, double y, double z, double deg) { return turn(Quat.axisAngle(new V3(x, y, z), Math.toRadians(deg))); }
    public Ink size(double s) { k *= s; return this; }
    public V3 out(V3 v) { return o.add(r.rot(v.mul(k))); }
    public V3 way(V3 v) { return r.rot(v); }
    public Quat lies() { return r; }

    /** Four corners in turn, with what of the picture lies on them; the side it looks to is reckoned towards `face`. */
    public void quad(V3 a, V3 b, V3 c, V3 d, double[] uv, V3 face, int rgb) {
        V3 n = way(face).norm(); now.add(out(a), uv[0], uv[1], n, rgb); now.add(out(b), uv[2], uv[3], n, rgb); now.add(out(c), uv[4], uv[5], n, rgb); now.add(out(d), uv[6], uv[7], n, rgb);
    }
    private static final double[] MID = {0, 0, 1, 0, 1, 1, 0, 1};
    public void quad(V3 a, V3 b, V3 c, V3 d, V3 face, int rgb) { quad(a, b, c, d, MID, face, rgb); }
    /** A piece of a picture on a face: u0 v0 at the first corner, u1 v1 at the third. */
    public void quad(V3 a, V3 b, V3 c, V3 d, double u0, double v0, double u1, double v1, V3 face, int rgb) { quad(a, b, c, d, new double[]{u0, v0, u1, v0, u1, v1, u0, v1}, face, rgb); }
    /** A box of one colour. */
    public void box(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) { box(x0, y0, z0, x1, y1, z1, rgb, null); }
    /** uv: u0 v0 u1 v1 for the right, left, top, bottom, front and back side, or null. */
    public void box(double x0, double y0, double z0, double x1, double y1, double z1, int rgb, double[][] uv) {
        V3 a = new V3(x0, y0, z0), b = new V3(x1, y0, z0), c = new V3(x1, y1, z0), d = new V3(x0, y1, z0), e = new V3(x0, y0, z1), f = new V3(x1, y0, z1), g = new V3(x1, y1, z1), h = new V3(x0, y1, z1);
        side(g, c, b, f, uv, 0, new V3(1, 0, 0), rgb); side(d, h, e, a, uv, 1, new V3(-1, 0, 0), rgb); side(h, g, c, d, uv, 2, new V3(0, 1, 0), rgb); side(a, b, f, e, uv, 3, new V3(0, -1, 0), rgb); side(c, d, a, b, uv, 4, new V3(0, 0, -1), rgb); side(h, g, f, e, uv, 5, new V3(0, 0, 1), rgb);
    }
    private void side(V3 a, V3 b, V3 c, V3 d, double[][] uv, int i, V3 n, int rgb) { if (uv == null) quad(a, b, c, d, MID, n, rgb); else if (uv[i] != null) quad(a, b, c, d, uv[i][0], uv[i][1], uv[i][2], uv[i][3], n, rgb); }
    /** A body of turning: radii at heights, so many sides. */
    public void lathe(double[] y, double[] rad, int sides, int[] rgb) {
        for (int i = 0; i + 1 < y.length; i++) for (int j = 0; j < sides; j++) {
            double a = j * 2 * Math.PI / sides, b = (j + 1) * 2 * Math.PI / sides, m = (a + b) / 2, slope = (rad[i] - rad[i + 1]) / Math.max(1e-6, Math.abs(y[i + 1] - y[i]));
            quad(new V3(Math.cos(a) * rad[i], y[i], Math.sin(a) * rad[i]), new V3(Math.cos(b) * rad[i], y[i], Math.sin(b) * rad[i]), new V3(Math.cos(b) * rad[i + 1], y[i + 1], Math.sin(b) * rad[i + 1]), new V3(Math.cos(a) * rad[i + 1], y[i + 1], Math.sin(a) * rad[i + 1]), new V3(Math.cos(m), y[i + 1] >= y[i] ? slope : -slope, Math.sin(m)).norm(), rgb[Math.min(i, rgb.length - 1)]);
        }
    }
    /** A string from here to there in the world, as thick as said. */
    public void string(V3 a, V3 b, double thick, int rgb) {
        V3 d = b.sub(a); double l = d.len(); if (l < 1e-6) return; V3 f = d.mul(1 / l), s = f.cross(Math.abs(f.y) > .9 ? new V3(1, 0, 0) : new V3(0, 1, 0)).norm().mul(thick / 2), u = s.cross(f).norm().mul(thick / 2); push(); home();
        V3[] p = {s.add(u), u.sub(s), s.neg().sub(u), s.sub(u)}; for (int i = 0; i < 4; i++) { V3 x = p[i], y = p[(i + 1) % 4]; quad(a.add(x), a.add(y), b.add(y), b.add(x), MID, x.add(y).norm(), rgb); } pop();
    }
    /** How a cord hangs between two nails. */
    public static V3 hang(V3 a, V3 b, double t, double sag) { return a.add(b.sub(a).mul(t)).add(new V3(0, -4 * sag * t * (1 - t), 0)); }
}
