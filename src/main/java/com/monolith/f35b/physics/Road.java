package com.monolith.f35b.physics;

import java.util.Arrays;

/**
 * The land as wheels and tracks feel it. The world is made of blocks, so every hill is a staircase: 1:2 is 27 degrees, 1:1 is 45. A wheel here rolls over the
 * edges of the steps the way a big ball would, a track lies on them, and what holds a machine on a slope is the road under all of it and not the one step a
 * wheel happens to stand before. Every edge is met exactly where it is (the land is walked column by column, not looked at every so often), so the way up is
 * a line and not a rattle. A single rise of more than a step is a wall however the land goes on behind it; a long staircase of single steps is a road.
 * One of these belongs to every hull; it keeps what the wheels felt a moment ago. Pure Java.
 */
public final class Road {
    /** The highest edge that is climbed in one go: a block and a slab's leftover. */
    public static final double STEP = 1.35;
    /** How far a wheel is pressed into its hull, or behind the land at the foot of a hill, at most: what is that much higher than the wheel is not a wall yet. */
    private static final double GIVE = 0.55;
    private static final int WHEELS = 24;

    /** The tops of the columns round the machine, for one tick. */
    private final double[] tops = new double[1024];
    private final int[] atCol = new int[1024], atRow = new int[1024];
    private final boolean[] seen = new boolean[1024];
    private TankModel.Ground land;
    /** The world may have changed: a new tick. */
    public void fresh() { Arrays.fill(seen, false); }
    private double top(int x, int z) {
        int k = x & 31 | (z & 31) << 5;
        if (!seen[k] || atCol[k] != x || atRow[k] != z) { tops[k] = land.y(x + 0.5, z + 0.5); atCol[k] = x; atRow[k] = z; seen[k] = true; }
        return tops[k];
    }

    /** One line through a wheel, looked at every {@link #gap} metres: the land there, and its running height for the slope. */
    private static final int HALF = 18, LINE = HALF * 2 + 1;
    private final double[] h = new double[LINE], r = new double[LINE], bow = new double[LINE], blend = new double[13];
    private int first, last, wings;
    private double gap;
    /** What every wheel stood on last time, where it was, and whether that is worth anything. */
    private final double[] felt = new double[WHEELS], atX = new double[WHEELS], atZ = new double[WHEELS];
    private final boolean[] had = new boolean[WHEELS];

    /** Metres up per metre forward and per metre to the right, of the land under the whole machine; the same a little slower, for what must not twitch. */
    public double rise, bank;
    private double slopeX, slopeZ;
    /** Metres up per metre to the east and to the south. */
    public double slopeX() { return slopeX; }
    public double slopeZ() { return slopeZ; }
    /** Up, for whoever stands here. */
    public V3 up = new V3(0, 1, 0);
    private double sw, sa, sb, se, saa, sbb, sae, sbe, sab;

    /** Height of the wheels of a hull that swims: what lies deeper under it is no hole it could go down into, and the bank is climbed from here. Far below for all that drive. */
    public double keel = -1e9;

    /** For trials. */
    public double[] felt() { return felt; }
    /** Forget everything: it has been put somewhere else. */
    public void lost() { pressed = 0; Arrays.fill(had, false); rise = bank = slopeX = slopeZ = 0; up = new V3(0, 1, 0); }

    // ------------------------------------------------------------------ the shape a wheel rolls on
    /**
     * Before the wheels of a step are asked for.
     * @param speed metres a second along the way. The faster, the longer the ramp a step is taken by: at a walk a track climbs it, at speed it is a hump in the road
     * @param lift  how fast a wheel is lifted by a ramp at most, m/s
     */
    public void begin(TankModel.Ground g, double speed, double lift) {
        land = g;
        look = !look;
        sw = sa = sb = se = saa = sbb = sae = sbe = sab = 0;
        if (!look) return;
        double steep = clamp(lift / Math.max(speed, 0.1), 0.15, 1.15), round = steep * (1.15 + 0.09 * Math.min(speed, 20)), q = 1.5 / steep + round;
        double far = Math.min(6.2, Math.sqrt(q * q - round * round)), soft = 0.8 + Math.min(0.7, speed * 0.05), wide = clamp(0.28 * speed - 0.2, 0, 2.6);
        gap = Math.max(0.3, Math.max(SPAN, far + soft + wide) / HALF);
        for (int j = 0; j < LINE; j++) {
            double t = Math.abs(j - HALF) * gap, over = t - far;
            bow[j] = steep * (Math.sqrt(t * t + round * round) - round) + (over > 0 ? 3.5 * over * over / (soft * soft) : 0);
        }
        this.steep = steep;
        wings = Math.min(6, (int) Math.floor(wide / gap)); double all = 0;
        for (int k = -wings; k <= wings; k++) { double c = Math.cos(Math.PI / 2 * k * gap / (wide + gap)); blend[k + 6] = c * c; all += c * c; }
        for (int k = -wings; k <= wings; k++) blend[k + 6] /= all;
    }
    private double steep;
    private boolean look;

    /**
     * Height of the road under a wheel.
     * @param i    number of the wheel, for its memory
     * @param p    its lowest point as the hull holds it
     * @param f    level unit vector the machine points along, @param s the same to the right
     * @param half half the width of the tread
     * @param step highest edge taken in one go
     */
    public double under(int i, V3 p, V3 f, V3 s, double half, double step, double speed, double dt) {
        double dx = p.x - atX[i], dz = p.z - atZ[i], go = felt[i] + (dx * f.x + dz * f.z) * rise + (dx * s.x + dz * s.z) * bank;
        if (had[i] && !look) { felt[i] = go; atX[i] = p.x; atZ[i] = p.z; return go; }                 // every other time the wheel only goes on along the slope it is on
        double e = Math.max(line(p.x + s.x * half, p.y, p.z + s.z * half, f.x, f.z, step), line(p.x - s.x * half, p.y, p.z - s.z * half, f.x, f.z, step));
        // Nothing round it is low enough to stand on: it is not before a wall, it is IN the ground, driven there by a hard landing. Without this it found
        // no ground at all from then on and fell out of the world. It stands on what is above it.
        if (e < -1e8) { double y = land.y(p.x, p.z); if (y - p.y < 5) e = y; }
        if (had[i] && Math.abs(felt[i] - e) < 2.2) {                        // a wheel that comes over an edge sideways is not shot up in one instant
            double most = (4.5 + Math.min(6, speed * 0.5)) * dt * 2;
            e = go + clamp(e - go, -most * 1.6, most);
        }
        felt[i] = e; had[i] = true; atX[i] = p.x; atZ[i] = p.z;
        return e;
    }
    /** The wheel hangs in the air: what it felt is over. */
    public void off(int i) { had[i] = false; }

    /** What a wheel found goes into the slope of the whole. @param at from the centre to the wheel, world */
    public void take(V3 at, V3 f, V3 s, double e) {
        if (e < -1e8) return;
        double x = at.x * f.x + at.z * f.z, y = at.x * s.x + at.z * s.z;
        sw++; sa += x; sb += y; se += e; saa += x * x; sbb += y * y; sae += x * e; sbe += y * e; sab += x * y;
    }
    /** After the last wheel. */
    public void end(V3 f, V3 s, double dt) {
        double ri = 0, ba = 0;
        if (sw > 1) {
            double A = saa - sa * sa / sw, B = sbb - sb * sb / sw, C = sab - sa * sb / sw, D = sae - sa * se / sw, E = sbe - sb * se / sw, det = A * B - C * C;
            if (det > 1e-3) { ri = (D * B - E * C) / det; ba = (E * A - D * C) / det; } else if (A > 0.05) ri = D / A;
        }
        double q = Math.min(1, dt * 12);
        rise += (clamp(ri, -1.6, 1.6) - rise) * q; bank += (clamp(ba, -1.6, 1.6) - bank) * q;
        slopeX = rise * f.x + bank * s.x; slopeZ = rise * f.z + bank * s.z;
        up = new V3(-slopeX, 1, -slopeZ).norm();
    }

    /** How far to either side the slope of the hill is looked for: two steps of a gentle one, so that it does not come and go with every step. */
    private static final double SPAN = 4.2;

    /** The highest the ball comes over the edges in one line; the line the edges lie on is its level, so on a staircase it goes straight up. */
    private double line(double x, double y, double z, double fx, double fz, double step) {
        double own = top(floor(x), floor(z));
        boolean in = own - y <= step + GIVE;                                // else the wheel's own column is the wall it stands against
        first = last = HALF;
        h[HALF] = in ? smooth(x, z, own, step) : -1e9; r[HALF] = in ? h[HALF] : y;
        double from = in ? Math.max(own, y) : y;                            // a wheel over a ditch reaches the far edge from where it is, not from the bottom
        go(x, z, fx * gap, fz * gap, step, from, 1);
        go(x, z, -fx * gap, -fz * gap, step, from, -1);
        if (!in && first == last) return -1e9;
        double up = 0, all = 0, cap = -1e9;
        for (int j = 0; j < LINE; j++) {
            double t = (j - HALF) * gap, w = 1 - t * t / (SPAN * SPAN);
            if (j >= first && j <= last && h[j] > cap) cap = h[j];
            if (w <= 0) continue;
            w *= t; up += w * r[j < first ? first : j > last ? last : j]; all += w * t;
        }
        double m = clamp(up / all, -1.3, 1.3) * gap, sum = 0, got = 0;
        for (int k = -wings; k <= wings; k++) {
            int at = HALF + k; if (at < first || at > last) continue;
            double best = -1e9;
            for (int j = Math.max(first, k); j <= Math.min(last, LINE - 1 + k); j++) { double q = h[j] - m * (j - at) - bow[j - k]; if (q > best) best = q; }
            if (best > -1e8) { sum += Math.min(best, cap) * blend[k + 6]; got += blend[k + 6]; }
        }
        return got > 0 ? sum / got : -1e9;
    }
    /** Outwards from the wheel until a wall. */
    private void go(double x, double z, double dx, double dz, double step, double run, int way) {
        double low = r[HALF];
        for (int j = 1; j <= HALF; j++) {
            double px = x + dx * j, pz = z + dz * j, v = top(floor(px), floor(pz));
            if (v - run > step) return;                                     // whatever is behind it is not to be stood on from here
            run = Math.max(Math.max(v, keel), run - gap);                   // a narrow ditch is bridged, a wide one is gone down into
            int i = HALF + way * j;
            h[i] = smooth(px, pz, v, step); r[i] = low = Math.max(h[i], low - gap);
            if (way > 0) last = i; else first = i;
        }
    }
    /** Between the middles of the columns the land goes straight from one top to the next, so nothing jumps when a wheel crosses an edge sideways; a wall next to it does not lift it, a cliff does not pull it down. */
    private double smooth(double x, double z, double own, double step) {
        double gx = x - 0.5, gz = z - 0.5; int cx = floor(gx), cz = floor(gz); double u = gx - cx, v = gz - cz, lo = own - 1, hi = own + step;
        double a = near(cx, cz, own, lo, hi), b = near(cx + 1, cz, own, lo, hi), c = near(cx, cz + 1, own, lo, hi), d = near(cx + 1, cz + 1, own, lo, hi);
        return (a + (b - a) * u) * (1 - v) + (c + (d - c) * u) * v;
    }
    /** The land under a place that is at height y, as it is felt. */
    public double at(double x, double y, double z) { double own = top(floor(x), floor(z)); return smooth(x, z, own, STEP); }
    private double near(int x, int z, double own, double lo, double hi) { double t = top(x, z); return t > hi ? own : Math.max(t, lo); }
    private static int floor(double v) { int i = (int) v; return v < i ? i - 1 : i; }

    // ------------------------------------------------------------------ slopes
    /** A level direction laid down on a slope whose way up is n. */
    static V3 along(V3 d, V3 n) { return d.sub(n.mul(d.dot(n))).norm(); }

    /**
     * What helps a machine on a hill, m/s2, world. Ground pressure, a low gear and a driver who knows how to take a slope: a staircase of blocks is far steeper
     * than what real tracks hold on to, and nobody wants to stand before a hill in a tank. Ice gives nothing of it.
     * @param drive what the driver wants, -1..1; @param stay it is to stand still; @param load share of the weight on the wheels; @param mu grip of the ground; @param pace watts for every kilogram
     * @param v speed along f; @param coast how much of the hill the engine holds back when it only rolls down, 0..1
     */
    public V3 ease(V3 f, V3 s, double drive, boolean stay, double load, double mu, double pace, double v, double coast) {
        double l = Math.sqrt(1 + rise * rise + bank * bank), sin = rise / l, cross = bank / l, on = clamp(load / 0.5, 0, 1) * clamp((mu - 0.08) / 0.42, 0, 1);
        double angle = Math.hypot(sin, cross), still = clamp((0.84 - angle) / 0.08, 0, 1);      // from 50 degrees on it lets go, at 57 it is a cliff
        if (on * still <= 0) return V3.ZERO;
        double along = 0;
        if (stay) along = 0.85;
        else if (drive == 0) along = v * sin < 0 ? coast : 0;
        else if (drive * sin > 0) along = (0.50 + 0.16 * clamp((sin - 0.3) / 0.35, 0, 1) + 0.22 * clamp((13 - pace) / 9, 0, 1)) * Math.min(1, Math.abs(drive));
        double g = 9.81 * on * still, cos = 1 / Math.sqrt(1 + rise * rise), side = 1 / Math.sqrt(1 + bank * bank);
        return new V3(f.x * cos, rise * cos, f.z * cos).mul(g * sin * along).add(new V3(s.x * side, bank * side, s.z * side).mul(g * cross * 0.80));
    }
    /** Down a hill the engine does not let it run away: what is over the top speed is taken off. m/s2 against the way it goes. */
    static double over(double v, double top, double mu) { double s = Math.abs(v) - top * 1.12; return s <= 0 ? 0 : -Math.signum(v) * Math.min(s * 2.5, 7.5 * mu); }
    /** Whether a machine that stands on its brakes stays where it is. */
    public boolean holds(double mu) { return Math.hypot(rise, bank) < Math.min(1.25, 0.5 * mu + clamp((mu - 0.08) / 0.42, 0, 1)); }

    /**
     * Something heavy that has come off the ground for a moment: over a crest or the top of a step it is held down to the road and keeps lying along it, it does
     * not rear up and fall on its back. What has really flown off, off a cliff or from a blast, is left alone.
     * @param near clearance under the wheel that is nearest to the ground
     */
    public void keep(Rigid o, double load, double near, double dt) {
        V3 u = o.q.up(), w = o.omega;
        if (near > 1.1 || u.dot(up) < 0.45 || w.len() > 2.6) return;        // thrown by a blast it tumbles
        V3 lie = o.q.inv(up);                                               // the way up of the road as the hull sees it: ahead of its own roof means the nose is too high
        double nose = Math.atan2(-lie.z, lie.y), wing = Math.atan2(lie.x, lie.y), tip = wing - clamp(wing, -0.07, 0.07);
        if (tip != 0 && near < 0.4) o.omega = w = new V3(w.x, w.y, w.z + clamp(-tip * 40 - (w.z * wing > 0 ? w.z * 6 : 0), -14, 14) * dt);      // two wheels in the air on one side: the crew leans out, it does not roll down the hill
        if (load > 0.6) return;
        double loose = 1 - load / 0.6, vn = o.vel.dot(up);
        if (vn > 0 && vn < 7) o.vel = o.vel.sub(up.mul(Math.min(vn, 8.8 * loose * dt)));
        o.omega = new V3(w.x + clamp(-nose * 9 - w.x * 4, -7, 7) * loose * dt, w.y, w.z + clamp(-wing * 7 - w.z * 3, -5, 5) * loose * dt);
    }

    // ------------------------------------------------------------------ walls
    /** Seconds since its nose or its tail was last against a wall, counted down from 0.3: whoever steers away from it does not lean on it with all his engine. */
    public double pressed;
    /** What the last {@link #wall} met: the way out of it, and how deep in it the point is. */
    public double outX, outZ, deep;
    /**
     * From a point under the hull to a corner of it: is there a wall between them? A wall has a face, so the hull can go along it.
     * @param y height of the wheels' plane at the starting point
     */
    public boolean wall(TankModel.Ground g, double x, double y, double z, double dx, double dz, double len, double step) {
        int cx = (int) Math.floor(x), cz = (int) Math.floor(z), ix = dx > 0 ? 1 : -1, iz = dz > 0 ? 1 : -1;
        double own = g.y(cx + 0.5, cz + 0.5), run = own - y <= step + GIVE ? Math.max(own, y) : y;
        double tx = Math.abs(dx) < 1e-9 ? 1e9 : ((dx > 0 ? cx + 1 : cx) - x) / dx, tz = Math.abs(dz) < 1e-9 ? 1e9 : ((dz > 0 ? cz + 1 : cz) - z) / dz, ax = Math.abs(dx) < 1e-9 ? 1e9 : 1 / Math.abs(dx), az = Math.abs(dz) < 1e-9 ? 1e9 : 1 / Math.abs(dz);
        while (true) {
            boolean ox = tx < tz; double t = ox ? tx : tz;
            if (t >= len) return false;
            if (ox) { cx += ix; tx += ax; } else { cz += iz; tz += az; }
            double v = g.y(cx + 0.5, cz + 0.5), to = Math.min(len, Math.min(tx, tz));
            if (v - run > step) {
                if (ox) { outX = -ix; outZ = 0; deep = (len - t) * Math.abs(dx); } else { outX = 0; outZ = -iz; deep = (len - t) * Math.abs(dz); }
                return true;
            }
            run = Math.max(Math.max(v, keel), run - (to - t));
        }
    }

    /**
     * The hull against the walls round it: the corner that has run into one loses the speed into it, is let out, and the hull swings along the wall
     * instead of standing still with its nose in it.
     * @param corner level metres to the right and behind the centre; from the inner point of the pair the way out is walked
     * @param turn where the driver wants to go, + is left: a wall does not turn the hull against him
     * @return hardest knock, m/s
     */
    public double walls(Rigid o, TankModel.Ground g, V3 f, V3 s, double cg, double[][] corner, double mass, double iy, double step, double turn, double dt) {
        double knock = 0;
        pressed = Math.max(0, pressed - dt);
        if (o.q.up().y < 0.3) return 0;                                      // on its side it lies on the land like a stone, see Dynamics.lie
        for (double[] c : corner) {
            V3 in = o.q.rot(new V3(c[2], -cg, c[3])), out = o.q.rot(new V3(c[0], -cg, c[1]));
            double x0 = o.pos.x + in.x, y0 = o.pos.y + in.y, z0 = o.pos.z + in.z, x1 = o.pos.x + out.x, z1 = o.pos.z + out.z, dx = x1 - x0, dz = z1 - z0, len = Math.hypot(dx, dz);
            if (len < 1e-6 || !wall(g, x0, y0, z0, dx / len, dz / len, len, step)) continue;
            if (DEBUG) System.out.printf("wall: corner %.2f %.2f way out %.0f %.0f deep %.2f, from %.2f %.2f %.2f own %.2f to %.2f %.2f top %.2f%n", c[0], c[1], outX, outZ, deep, x0, y0, z0, g.y(x0, z0), x1, z1, g.y(x1, z1));
            double rx = x1 - o.pos.x, rz = z1 - o.pos.z, vx = o.vel.x + o.omega.y * rz, vz = o.vel.z - o.omega.y * rx, into = -(vx * outX + vz * outZ);
            if (into > 0) {
                knock = Math.max(knock, into);
                double arm = rz * outX - rx * outZ, j = into * 1.02 / (1 / mass + arm * arm / iy);
                o.vel = new V3(o.vel.x + outX * j / mass, o.vel.y, o.vel.z + outZ * j / mass);
                double w = arm * j / iy;
                o.omega = new V3(o.omega.x, o.omega.y + (w * turn < 0 ? w * 0.15 : w), o.omega.z);
            }
            if (Math.abs(outX * f.x + outZ * f.z) > 0.5) pressed = 0.3;
            double back = Math.min(deep, 0.02 + deep * 0.12);
            o.pos = new V3(o.pos.x + outX * back, o.pos.y, o.pos.z + outZ * back);
        }
        return knock;
    }

    static boolean DEBUG = Boolean.getBoolean("road");
    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
