package com.monolith.f35b.physics;

/**
 * The laws every vehicle shares, on top of its own running gear, rotor or wing: blows, collisions between hulls of any
 * mass, a hull lying on its side or roof, water that lifts and then fills it, a tow rope, wind. Pure Java, no Minecraft.
 */
public final class Dynamics {
    public static final double G = 9.81, STEP = 1.35;

    // ================================================================== blows
    /** How much one newton second along n at r (from the centre, world) changes the speed of that point. */
    static double give(Body b, V3 r, V3 n) {
        Body.Shape s = b.shape();
        if (s.fixed()) return 0;
        V3 rb = b.pose3().inv(r), nb = b.pose3().inv(n), t = rb.cross(nb), a = new V3(t.x / s.inertia().x, t.y / s.inertia().y, t.z / s.inertia().z);
        return 1 / s.mass() + a.cross(rb).dot(nb);
    }
    /** A blow of j newton seconds at a point r metres from the centre of gravity, both in world axes. */
    public static void impulse(Body b, V3 j, V3 r) {
        Body.Shape s = b.shape();
        if (s.fixed() || !j.finite()) return;
        V3 t = b.pose3().inv(r).cross(b.pose3().inv(j));
        b.put(b.cog(), b.speed3().add(j.mul(1 / s.mass())), b.spin().add(new V3(t.x / s.inertia().x, t.y / s.inertia().y, t.z / s.inertia().z)).clampLen(9));
    }
    static V3 speedAt(Body b, V3 r) { return b.speed3().add(b.pose3().rot(b.spin().cross(b.pose3().inv(r)))); }

    /**
     * Pressure wave: pushes on the side that faces it, lifts a little because the ground throws it back up.
     * @param power about 1 for an anti-tank mine or a 500 lb bomb, metres of reach grow with its root
     * @return newton seconds, and where: a little off the centre, so that things tumble
     */
    public static V3[] blast(Body b, V3 at, double power) {
        V3 d = b.cog().sub(at);
        double reach = 11 * Math.sqrt(power), dist = Math.max(1.2, d.len());
        if (dist > reach + b.shape().radius()) return null;
        double fall = Math.max(0, 1 - Math.max(0, dist - 2) / (reach + 2));
        V3 dir = d.norm().add(new V3(0, 0.65, 0)).norm();
        double j = 3300 * power * Math.min(40, b.shape().area()) * fall * fall;
        j = Math.min(j, b.shape().mass() * 26);
        V3 near = b.pose3().inv(at.sub(b.cog()));                                         // the closest corner of the hull gets the most
        double[] x = b.shape().boxes()[0];
        V3 r = b.pose3().rot(new V3(clamp(near.x, x[0], x[3]) * 0.45, clamp(near.y, x[1], x[4]) * 0.3, clamp(near.z, x[2], x[5]) * 0.45));
        return new V3[]{dir.mul(j), r};
    }

    // ================================================================== hull against hull
    /** What came of a collision: change of speed of the first one, m/s, and the touching point. */
    public record Hit(double dv, double dvOther, V3 at, double closing) { }

    /**
     * Pushes two hulls apart and exchanges momentum, the lighter one takes most of it.
     * @param moveA,moveB false for the one that is simulated somewhere else and will take its own half there
     */
    public static Hit collide(Body a, Body b, boolean moveA, boolean moveB) {
        double far = a.shape().radius() + b.shape().radius();
        if (a.cog().sub(b.cog()).lenSq() > far * far) return null;
        double[] best = null; V3 bestN = null, bestP = null; double depth = 0;
        for (double[] ba : a.shape().boxes()) for (double[] bb : b.shape().boxes()) {
            Overlap o = overlap(a, ba, b, bb);
            if (o != null && o.depth > depth) { depth = o.depth; bestN = o.n; bestP = o.at; best = ba; }
        }
        if (best == null) return null;
        if (a.shape().fixed() && b.shape().fixed()) {                                             // two ships: they shoulder each other aside, nobody spins or takes off
            V3 h = new V3(bestN.x, 0, bestN.z), apart = a.cog().sub(b.cog());
            h = h.lenSq() > 0.04 ? h.norm() : new V3(apart.x, 0, apart.z).lenSq() > 0.01 ? new V3(apart.x, 0, apart.z).norm() : new V3(1, 0, 0);
            double vn = a.speed3().sub(b.speed3()).dot(h), k = b.shape().mass() / (a.shape().mass() + b.shape().mass()), dv = vn < 0 ? -vn * 1.12 : 0, out = Math.min(0.30, depth * 0.4);
            if (moveA) a.put(a.cog().add(h.mul(out * k)), a.speed3().add(h.mul(dv * k)), a.spin());
            if (moveB) b.put(b.cog().sub(h.mul(out * (1 - k))), b.speed3().sub(h.mul(dv * (1 - k))), b.spin());
            return new Hit(dv * k, dv * (1 - k), bestP, Math.max(0, -vn));
        }
        double ma = a.shape().fixed() ? 1e12 : a.shape().mass(), mb = b.shape().fixed() ? 1e12 : b.shape().mass();
        V3 n = bestN, ra = bestP.sub(a.cog()), rb = bestP.sub(b.cog()), rel = speedAt(a, ra).sub(speedAt(b, rb));
        double vn = rel.dot(n), dva = 0, dvb = 0;
        if (vn < 0) {
            double j = -(1 + (vn < -3 ? 0.18 : 0)) * vn / (give(a, ra, n) + give(b, rb, n));
            V3 t = rel.sub(n.mul(vn)); double vt = t.len();
            V3 total = n.mul(j);
            if (vt > 1e-3) { V3 tn = t.mul(1 / vt); total = total.sub(tn.mul(Math.min(0.45 * j, vt / (give(a, ra, tn) + give(b, rb, tn))))); }
            if (moveA) impulse(a, total, ra);
            if (moveB) impulse(b, total.neg(), rb);
            dva = j / ma; dvb = j / mb;
        }
        double share = mb / (ma + mb), out = Math.min(0.35, Math.max(0, depth - 0.02) * 0.6);
        if (moveA && !a.shape().fixed()) a.put(a.cog().add(n.mul(out * share)), a.speed3(), a.spin());
        if (moveB && !b.shape().fixed()) b.put(b.cog().sub(n.mul(out * (1 - share))), b.speed3(), b.spin());
        return new Hit(dva, dvb, bestP, Math.max(0, -vn));
    }

    private record Overlap(double depth, V3 n, V3 at) { }
    /** Separating axes: the six face directions. n points from b to a. */
    private static Overlap overlap(Body a, double[] ba, Body b, double[] bb) {
        V3[] ax = {a.pose3().right(), a.pose3().up(), a.pose3().forward().neg()}, bx = {b.pose3().right(), b.pose3().up(), b.pose3().forward().neg()};
        double[] ha = {(ba[3] - ba[0]) / 2, (ba[4] - ba[1]) / 2, (ba[5] - ba[2]) / 2}, hb = {(bb[3] - bb[0]) / 2, (bb[4] - bb[1]) / 2, (bb[5] - bb[2]) / 2};
        V3 ca = a.cog().add(a.pose3().rot(new V3((ba[0] + ba[3]) / 2, (ba[1] + ba[4]) / 2, (ba[2] + ba[5]) / 2)));
        V3 cb = b.cog().add(b.pose3().rot(new V3((bb[0] + bb[3]) / 2, (bb[1] + bb[4]) / 2, (bb[2] + bb[5]) / 2)));
        V3 d = ca.sub(cb), n = null; double least = 1e9;
        for (int i = 0; i < 6; i++) {
            V3 l = i < 3 ? ax[i] : bx[i - 3];
            double ea = 0, eb = 0;
            for (int k = 0; k < 3; k++) { ea += ha[k] * Math.abs(ax[k].dot(l)); eb += hb[k] * Math.abs(bx[k].dot(l)); }
            double s = d.dot(l), o = ea + eb - Math.abs(s);
            if (o <= 0) return null;
            if (o < least) { least = o; n = s < 0 ? l.neg() : l; }
        }
        V3 sum = V3.ZERO; int c = 0;
        for (int i = 0; i < 8; i++) {
            V3 p = corner(ca, ax, ha, i), q = corner(cb, bx, hb, i);
            if (inside(p.sub(cb), bx, hb)) { sum = sum.add(p); c++; }
            if (inside(q.sub(ca), ax, ha)) { sum = sum.add(q); c++; }
        }
        V3 at = c > 0 ? sum.mul(1.0 / c) : reach(ca, ax, ha, n.neg()).add(reach(cb, bx, hb, n)).mul(0.5);
        return new Overlap(least, n, at);
    }
    private static V3 corner(V3 c, V3[] x, double[] h, int i) { return c.add(x[0].mul((i & 1) == 0 ? h[0] : -h[0])).add(x[1].mul((i & 2) == 0 ? h[1] : -h[1])).add(x[2].mul((i & 4) == 0 ? h[2] : -h[2])); }
    private static boolean inside(V3 d, V3[] x, double[] h) { for (int k = 0; k < 3; k++) if (Math.abs(d.dot(x[k])) > h[k] + 0.02) return false; return true; }
    /** A point of the box towards n, clamped so that a long side does not count as its far end. */
    private static V3 reach(V3 c, V3[] x, double[] h, V3 n) { V3 p = c; for (int k = 0; k < 3; k++) p = p.add(x[k].mul(clamp(n.dot(x[k]) * h[k] * 1.4, -h[k], h[k]))); return p; }

    // ================================================================== hull against the ground
    /**
     * Corners of the hull that dig in: what a vehicle lies on once its wheels no longer do. Upright vehicles only use the upper ones.
     * @return the hardest knock, m/s
     */
    public static double lie(Body b, TankModel.Ground g, boolean all, double mu, double dt) { return lie(b, g, all ? -1 : 0, all, mu, dt); }
    /** @param box which part of the hull, -1 for all of it */
    public static double lie(Body b, TankModel.Ground g, int box, boolean all, double mu, double dt) {
        int from = Math.max(0, box), to = box < 0 ? b.shape().boxes().length : box + 1;
        double knock = 0, deep = 0;
        for (int turn = 0; turn < 2; turn++) for (int c = from; c < to; c++) for (int i = 0; i < 8; i++) {
            double[] x = b.shape().boxes()[c];
            boolean top = (i & 2) != 0;
            if (!top && !all) continue;
            V3 r = b.pose3().rot(new V3((i & 1) == 0 ? x[0] : x[3], top ? x[4] : x[1], (i & 4) == 0 ? x[2] : x[5])), p = b.cog().add(r);
            double pen = g.y(p.x, p.z) - p.y;
            if (pen <= 0) continue;
            V3 n = new V3(0, 1, 0);
            boolean flat = pen <= STEP;
            if (pen > STEP) { V3 out = new V3(-r.x, 0, -r.z); if (out.len() < 0.1 || g.y(b.cog().x, b.cog().z) - b.cog().y > STEP) continue; n = out.norm(); pen = 0.12; }
            V3 v = speedAt(b, r);
            if (flat) deep = Math.max(deep, pen);
            double vn = v.dot(n), k = give(b, r, n), want = flat ? 0 : 0.8;
            double j = (Math.max(0, want - vn) + (vn < -2.5 ? -vn * 0.16 : 0)) / k;
            if (j <= 0) continue;
            if (turn == 0) knock = Math.max(knock, -vn);
            V3 t = v.sub(n.mul(vn)); double vt = t.len();
            V3 total = n.mul(j);
            if (vt > 1e-4) { V3 tn = t.mul(1 / vt); total = total.sub(tn.mul(Math.min(mu * j, vt / give(b, r, tn)))); }
            impulse(b, total, r);
        }
        if (deep > 0.02) b.put(b.cog().add(new V3(0, Math.min(0.05, (deep - 0.02) * 0.25), 0)), b.speed3(), b.spin());
        if (deep > 0 && b.speed3().len() < 0.06 && b.spin().len() < 0.05) b.put(b.cog(), V3.ZERO, V3.ZERO);
        return knock;
    }
    /** Rolls a vehicle that lies on its side or roof back on its wheels. */
    public static void upright(Body b, double dt) {
        V3 up = b.pose3().up(), ax = up.cross(new V3(0, 1, 0));
        if (ax.len() < 0.05) ax = b.pose3().forward();
        double lean = Math.acos(clamp(up.y, -1, 1));
        V3 want = b.pose3().inv(ax.norm()).mul(Math.min(1.5, 0.4 + lean));
        V3 w = b.spin();
        b.put(b.cog(), new V3(b.speed3().x * (1 - dt), b.speed3().y + 7.5 * dt, b.speed3().z * (1 - dt)), w.add(want.sub(w).mul(Math.min(1, dt * 14))));
    }

    // ================================================================== water
    /**
     * Lift, drag and the water that gets in. @param flood 0 dry .. 1 full  @param flow current of the water, m/s
     * @return {part of the hull under water, new flood}
     */
    public static double[] swim(Body b, TankModel.Ground g, V3 flow, double flood, double dt) {
        Body.Shape s = b.shape();
        double[] x = s.boxes()[0];
        double h = x[4] - x[1], wet = 0;
        for (int i = 0; i < 6; i++) {
            double fx = (i & 1) == 0 ? 0.2 : 0.8, fz = i < 2 ? 0.14 : i < 4 ? 0.5 : 0.86;
            V3 r = b.pose3().rot(new V3(x[0] + (x[3] - x[0]) * fx, (x[1] + x[4]) / 2, x[2] + (x[5] - x[2]) * fz)), p = b.cog().add(r);
            double lvl = g.water(p.x, p.z);
            if (lvl < -1e8) continue;
            double in = clamp((lvl - (p.y - h / 2)) / h, 0, 1);
            if (in <= 0) continue;
            wet += in / 6;
            V3 v = speedAt(b, r).sub(flow);
            double lift = 1000 * G * s.air() / 6 * in * (1 - flood * 0.92);
            // the engine end fills first, so it goes down first
            if (fz < 0.3) lift *= 1 - 0.35 * flood;
            double m = s.mass() / 6 * in;
            V3 f = new V3(0, lift, 0).sub(v.mul(m * 0.55)).sub(v.mul(v.len() * m * 0.10)).sub(new V3(0, v.y * m * 0.9, 0));
            impulse(b, f.mul(dt), r);
        }
        flood = wet > 0.02 ? Math.min(1, flood + s.leak() * wet * dt) : Math.max(0, flood - 0.12 * dt);
        return new double[]{wet, flood};
    }

    // ================================================================== rope
    /** Tension of a rope between a hook on b (body axes) and a point that moves by itself. @return newtons */
    public static double rope(Body b, V3 hook, V3 other, V3 otherSpeed, double length, double lighter, double dt) { return rope(b, hook, other, otherSpeed, length, lighter * 24, lighter * 7, lighter * G * 4.5, dt); }
    /** @param k newtons per metre of stretch  @param c newtons per metre a second the ends draw apart  @param most the most it pulls, newtons */
    public static double rope(Body b, V3 hook, V3 other, V3 otherSpeed, double length, double k, double c, double most, double dt) {
        V3 r = b.pose3().rot(hook), d = other.sub(b.cog().add(r));
        double far = d.len(), over = far - length;
        if (over <= 0) return 0;
        V3 n = d.mul(1 / far);
        double apart = otherSpeed.sub(speedAt(b, r)).dot(n);
        double f = clamp(k * over + c * apart, 0, most);
        impulse(b, n.mul(f * dt), r);
        return f;
    }

    // ================================================================== wind
    /** @param storm 0 fair, 1 rain, 2 thunder  @param t seconds */
    public static V3 wind(double t, V3 p, double storm) {
        double high = clamp((p.y - 55) / 70, 0.25, 1.7), a = 0.7 + 0.5 * Math.sin(t / 310) + 0.3 * Math.sin(t / 97), x = p.x / 90, z = p.z / 90;
        double base = (1.8 + 4.4 * storm) * high, g = (0.35 + 1.5 * storm) * high;
        double g1 = noise(t * 0.9 + x * 2.1, z * 1.7), g2 = noise(z * 2.3 - t * 0.8, x * 1.9 + 40), g3 = noise(t * 1.3 + 80 + x * 3, z * 2.6 + t * 0.4);
        return new V3(Math.cos(a) * base + g1 * g * 2.2, g3 * g * 1.5, Math.sin(a) * base + g2 * g * 2.2);
    }
    /** Smooth, -1..1. */
    private static double noise(double x, double y) {
        int i = (int) Math.floor(x), j = (int) Math.floor(y);
        double fx = x - i, fy = y - j; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        return (h(i, j) * (1 - fx) + h(i + 1, j) * fx) * (1 - fy) + (h(i, j + 1) * (1 - fx) + h(i + 1, j + 1) * fx) * fy;
    }
    private static double h(int i, int j) { int n = i * 374761393 + j * 668265263; n = (n ^ n >>> 13) * 1274126177; return ((n ^ n >>> 16) & 0xFFFF) / 32767.5 - 1; }

    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    private Dynamics() { }
}
