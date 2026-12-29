package com.monolith.f35b.trailer;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rig;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;

import static com.monolith.f35b.trailer.Plan.*;

/**
 * What stands where and where the eye is, for every moment of the film: nothing here remembers anything, everything follows from the tick.
 * So a shot can be shown alone, the server and the player's game agree without talking, and what the camera follows is where the camera thinks it is.
 */
public final class Script {
    public static final int UNITS = Lot.UNITS.length;
    /** Of every unit: nose and tail from its middle, its middle over the road, half its width, how far it rides behind the first. */
    public static final double[] NOSE = new double[UNITS], TAIL = new double[UNITS], HIGH = new double[UNITS], HALF = new double[UNITS], OFF = new double[UNITS];
    /** The launcher each of them is; null for the tanks. */
    public static final Rig.Spec[] RIG = new Rig.Spec[UNITS];
    static {
        for (int u = 0; u < UNITS; u++) {
            String id = Lot.UNITS[u];
            if (id.equals("t90m")) { TankModel.Spec s = TankModel.T90M; NOSE[u] = -s.muzzleZ; TAIL[u] = s.hullHi.z; HIGH[u] = s.cg; HALF[u] = s.hullHi.x; continue; }
            Rig.Spec s = id.equals(Rig.TOPOL.id) ? Rig.TOPOL : null; for (Rig.Spec o : Rig.BONUS) if (o.id.equals(id)) s = o;
            RIG[u] = s; NOSE[u] = s.front; TAIL[u] = s.back; HIGH[u] = s.cg; HALF[u] = s.half;
        }
        for (int u = 1; u < UNITS; u++) OFF[u] = OFF[u - 1] + TAIL[u - 1] + Lot.GAP + NOSE[u];
    }
    public static String number(int unit) { return (unit < 9 ? "0" : "") + (unit + 1); }

    // ------------------------------------------------------------------ the parts of a shot
    /** Where a shot is cut inside, as parts of its length; every such cut goes to the nearest beat. */
    private static final double[][] PARTS = new double[SHOTS.length][];
    static {
        for (int i = 0; i < SHOTS.length; i++) PARTS[i] = new double[]{0};
        PARTS[C] = new double[]{0, 0.47};
        PARTS[D] = new double[]{0, 1 / 3.0, 2 / 3.0};
        PARTS[E] = new double[]{0, 1 / 6.0, 2 / 6.0, 3 / 6.0, 4 / 6.0, 5 / 6.0};
        PARTS[E2] = new double[]{0, 0.25, 0.5};
        PARTS[H] = new double[]{0, 1 / 13.0, 2 / 13.0, 3 / 13.0, 5 / 13.0, 10 / 13.0, 11 / 13.0};      // of thirteen beats: one, one, one, two, five for the biggest (its three engines light on three of them), one, two
    }
    /** In shot H: the rockets from afar, the rockets from near by, the old launcher, the two big ones, the biggest, the flying bombs, the air defence. */
    public static final int H_GRADS = 0, H_TUBES = 1, H_KATYUSHA = 2, H_ISKANDER = 3, H_TOPOL = 4, H_GERAN = 5, H_PATRIOT = 6;
    /**
     * The first tick of every part of a shot, counted from the shot's own beginning, and one more for its end.
     * A cut inside a shot sits on a beat of the track, and no two of them on the same beat. A shot that has fewer beats inside it than it has cuts keeps
     * its parts evenly apart instead; only the light ones (E), whose pictures are all of the same three, show a picture less for every beat they lack.
     */
    public static int[] cuts(Plan p, int shot) {
        double[] f = PARTS[shot]; int n = f.length, len = p.length(shot); int[] c = new int[n + 1]; c[n] = len;
        if (n == 1) return c;
        double beat = p.beat(), from = p.start[shot] - p.start[D];
        int lo = (int) Math.floor(from / beat) - 1; while (Math.round(p.beatTick(lo)) - p.start[shot] <= 0) lo++;                 // the first beat inside the shot
        int hi = (int) Math.ceil((from + len) / beat) + 1; while (Math.round(p.beatTick(hi)) - p.start[shot] >= len) hi--;         // and the last
        int room = Math.max(0, hi - lo + 1), shown = Math.min(n - 1, room);
        if (shown < n - 1 && shot != E) { for (int i = 1; i < n; i++) c[i] = (int) Math.max(c[i - 1], Math.min(len, Math.round(f[i] * len))); return c; }
        for (int i = 1, prev = lo - 1; i < n; i++) {
            if (i > shown) { c[i] = len; continue; }
            int b = (int) Math.round((from + f[i] * len) / beat); b = Math.max(prev + 1, Math.min(hi - (shown - i), b)); prev = b;
            c[i] = (int) Math.round(p.beatTick(b)) - p.start[shot];
        }
        return c;
    }
    public static int part(int[] cuts, double n) { int j = 0; while (j + 2 < cuts.length && n >= cuts[j + 1]) j++; return j; }
    /** The tick, counted from the first picture, at which a part of a shot begins. */
    public static int partTick(Plan p, int shot, int part) { return p.start[shot] + cuts(p, shot)[part]; }

    private static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static double ease(double t) { t = clamp(t); return t * t * (3 - 2 * t); }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    private static V3 lerp(V3 a, V3 b, double t) { return new V3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t)); }

    // ------------------------------------------------------------------ the column
    public static final class Pose {
        public V3 pos = V3.ZERO; public Quat q = Quat.ID;
        /** Metres a second along its nose; how far its launcher is up, 0..1 each: the legs, the tubes or the container, the lid. */
        public double speed, jack, el, lid;
        public boolean shown;
        public V3 at(double right, double up, double fwd) { return pos.add(q.right().mul(right)).add(q.up().mul(up)).add(q.forward().mul(fwd)); }
        /** A point given from the ground under its middle, not from its middle. */
        public V3 from(int unit, double left, double up, double fwd) { return at(-left, up - HIGH[unit], fwd); }
    }
    /** How fast the column goes past the wall, m/s: before the drop, with the big ones (an axle passes on every beat), with the light ones. */
    public static final double V_WALL = 7, V_LIGHT = 9, V_PASS = 7, AXLE = 2.2;
    public static double vHeavy(Plan p) { return AXLE * Math.max(60, Math.min(240, p.bpm)) / 60; }
    /** Where the featured unit is, east of the gate, when its part begins. */
    private static final double X_C = 57.5, X_D1 = 35.05, X_D = 22, X_E = 14, X_E2 = 62;

    private static void hide(int u, Pose o) { o.shown = false; o.speed = 0; o.pos = new V3(-104 + u * 7, -46, 104); o.q = Quat.ID; }
    /** On the road past the wall, its middle so far from the eastern end. */
    private static void road(int u, double s, double v, Pose o) {
        s -= OFF[u]; double x = 126 - s;
        if (x > 134 || x < -134) { hide(u, o); return; }
        V3 at = Lot.ROAD.at(s); o.pos = new V3(at.x, HIGH[u], at.z); o.q = Lot.ROAD.pose(s); o.speed = v;
    }
    /** The first of the column so far along the wall road that this unit is at x. */
    private static double lead(int unit, double x) { return 126 - x + OFF[unit]; }

    /** One of the thirteen at a moment of the film. */
    public static void unit(Plan p, double tick, int u, Pose o) {
        int k = p.at((int) Math.floor(tick)); if (k < 0) k = 0; if (k >= SHOTS.length) k = SHOTS.length - 1;
        double n = tick - p.start[k]; o.shown = true; o.speed = 0; o.jack = o.el = o.lid = 0;
        switch (k) {
            case A1, A2, B -> hide(u, o);
            case C -> road(u, lead(0, X_C) + V_WALL * n / 20, V_WALL, o);
            case D -> { int[] c = cuts(p, D); int j = part(c, n); double v = vHeavy(p); road(u, lead(3 + j, j == 0 ? X_D1 : X_D) + v * (n - c[j]) / 20, v, o); }
            case E -> { int[] c = cuts(p, E); int j = part(c, n); road(u, lead(6 + (j == 5 ? 0 : j % 3), X_E) + V_LIGHT * (n - c[j]) / 20, V_LIGHT, o); }
            case E2 -> { int[] c = cuts(p, E2); int j = part(c, n); road(u, lead(9 + j, X_E2) + V_LIGHT * (n - c[j]) / 20, V_LIGHT, o); }
            case E3 -> {
                double s = 322 + V_PASS * n / 20 - OFF[u];
                if (s < 2 || s > Lot.PASS.length - 2) { hide(u, o); return; }
                V3 at = Lot.PASS.at(s); o.q = Lot.PASS.pose(s); o.pos = at.add(o.q.up().mul(HIGH[u])); o.speed = V_PASS;
            }
            default -> {
                double[] st = Lot.STANDS[u]; double roll = k == F ? 3.0 * (1 - ease(n / 14)) : 0, yaw = Lot.FIRE_YAW + (Lot.rearGuard(u) ? 180 : 0);
                o.q = Quat.fromYawPitchRoll(yaw, 0, 0); o.pos = Lot.stand(st[0], st[1], HIGH[u]).sub(o.q.forward().mul(roll)); o.speed = k == F && n < 14 ? 3.0 * 6 * (n / 14) * (1 - n / 14) / 14 * 20 : 0;
                double t = tick - p.start[F], up = p.start[H] - 8 - p.start[F];              // the launchers are up eight ticks before the first rocket goes
                o.jack = ease((t - 12) / 26); o.el = ease((t - 34) / Math.max(20, up - 34));
                o.lid = RIG[u] == Rig.TOPOL ? ease((tick - (topol(p, u) - 14)) / 10) : o.el >= 1 ? 1 : 0;
            }
        }
    }
    /** The tick at which a big missile is pushed out of its container: so that its engine lights on a beat, and the last one's as the next shot begins. */
    public static int topol(Plan p, int unit) {
        int at = partTick(p, H, H_TOPOL) + 1 + (unit - 3) * (int) Math.round(p.beat());
        int lit = (int) Math.round(p.beatTick((int) Math.ceil((at + 26 - p.start[D]) / p.beat() - 0.3)));
        return Math.max(partTick(p, H, H_TOPOL) - 3, lit - 26);                                 // a tick or two before the cut to it does no harm: it is still coming out when the eye arrives
    }

    // ------------------------------------------------------------------ the men
    public static final class Man { public double x, y, z; public float yaw; public boolean walks; public int act; }
    /** How fast the general walks, m/s, and from where: westwards along the wall, so that his left sleeve looks at the road. */
    public static final double STRIDE = 1.3, WALK_X = 41;
    public static final int MEN = 9;
    /** What a man does with his hands: nothing, behind his back, on a thing in front of him, up with a thing that flies. */
    public static final int IDLE = 0, BEHIND = 1, WORKS = 2, LIFTS = 3;
    /** Where the two stand who let the small ones go, on the ground. */
    public static V3 lifter(int i) { return Lot.stand(i == 0 ? 7.5 : 9, i == 0 ? -17.5 : -24.5, 0); }
    /** The general is the first; the eight others are the crews at the ramps and the launchers. */
    public static void man(Plan p, double tick, int i, Man o) {
        int k = Math.max(0, Math.min(SHOTS.length - 1, p.at((int) Math.floor(tick)))); o.walks = false; o.y = 0; o.act = IDLE;
        if (i == 0) {
            o.act = BEHIND;
            if (k <= A2) { o.x = WALK_X - STRIDE * Math.max(0, tick) / 20; o.z = Lot.WALK_Z; o.yaw = 90; o.walks = true; }
            else if (k <= E2) { o.x = -5.5; o.z = Lot.WALK_Z + 0.6; o.yaw = 0; }
            else { V3 a = Lot.stand(30, -5.1, 0); o.x = a.x; o.z = a.z; o.yaw = (float) Lot.FIRE_YAW + 180 - 8; }
            return;
        }
        if (k < E3) { o.x = -100 + i * 2; o.y = -46; o.z = 100; return; }                        // not on yet; they take their places a shot before they are seen, so that nobody arrives in the first picture of the clearing
        if (i <= 4) {                                                                             // one at the tail of every ramp
            double[] r = Lot.RAMPS[i - 1]; V3 a = Lot.stand(r[0] - 2.4, r[1] + (i % 2 == 0 ? 0.9 : -0.9), 0); o.x = a.x; o.z = a.z; o.yaw = (float) Lot.FIRE_YAW + (i % 2 == 0 ? 35 : -35); o.act = WORKS;
        } else if (i <= 6) {                                                                      // two who let the small ones go
            V3 a = lifter(i - 5); o.x = a.x; o.z = a.z; o.yaw = (float) Lot.FIRE_YAW + (i == 5 ? 20 : -20); o.act = LIFTS;
        } else {                                                                                  // two by the big ones
            V3 a = Lot.stand(i == 7 ? 4 : -3, i == 7 ? -15.5 : -8.2, 0); o.x = a.x; o.z = a.z; o.yaw = (float) Lot.FIRE_YAW + (i == 7 ? 100 : -80); o.act = WORKS;
        }
    }

    // ------------------------------------------------------------------ the eye
    public static final class Cam {
        public V3 eye = V3.ZERO, look = new V3(0, 0, -1);
        /** Degrees across the short side of the picture; how hard it shakes, in degrees; white over everything, 0..1; nothing to be seen, 0..1. */
        public double fov = 60, shake, white, black;
        /** Not nought: the eye rides behind a shell in flight, and whoever draws the picture may put it behind the shell as he sees it. Only the second film says so. */
        public int follow;
        public float yaw() { V3 d = look.sub(eye); return (float) -Math.toDegrees(Math.atan2(d.x, d.z)); }
        public float pitch() { V3 d = look.sub(eye); return (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))); }
    }
    private static void set(Cam c, V3 eye, V3 look, double fov) { c.eye = eye; c.look = look; c.fov = fov; }
    private static void ride(Cam c, Plan p, double tick, int unit, double left, double up, double fwd, double lookLeft, double lookUp, double lookFwd, double fov) {
        Pose o = new Pose(); unit(p, tick, unit, o); set(c, o.from(unit, left, up, fwd), o.from(unit, lookLeft, lookUp, lookFwd), fov);
    }
    /** Upright pictures are narrow: what is long lies across them, so the eye steps back or opens wider. */
    private static double wide(boolean upright, double fov, double more) { return upright ? Math.min(100, fov * more) : fov; }

    /** Where the eye is and what it looks at. */
    public static void cam(Plan p, double tick, boolean upright, Cam c) {
        int k = p.at((int) Math.floor(tick)); c.white = 0; c.black = 0; c.shake = 0;
        if (k < 0) { k = 0; tick = 0; c.black = 1; } else if (k >= SHOTS.length) { k = SHOTS.length - 1; tick = p.total() - 0.001; }
        double n = tick - p.start[k], len = p.length(k), t = n / len, sec = n / 20, beat = p.pulse(tick);
        Man m = new Man();
        switch (k) {
            case A1 -> {                                                                         // the sleeve, from the road side, swaying with his steps
                man(p, tick, 0, m); double bob = 0.012 * Math.sin(sec * 2 * Math.PI * 1.9), sway = 0.02 * Math.sin(sec * 2 * Math.PI * 0.95);
                set(c, new V3(m.x + 0.22 + sway, 1.55 + bob, m.z + 1.45), new V3(m.x + 0.07, 1.25 + bob * 0.5, m.z + 0.34), upright ? 42 : 34);
            }
            case A2 -> {                                                                         // beside him along the wall, low, so that the lamps are in the picture
                man(p, tick, 0, m);
                set(c, new V3(m.x - 1.1 - 0.5 * t, 0.95, m.z + (upright ? 4.6 : 5.4)), new V3(m.x - 0.25, upright ? 2.45 : 2.0, m.z), upright ? 58 : 50);
            }
            case B -> {                                                                          // from the letter on the gate back to the whole wall
                double e = ease(t);
                set(c, new V3(0, lerp(3.4, upright ? 4.5 : 9.5, e), lerp(-91.5, upright ? -67 : -58, e)), new V3(0, lerp(4.3, upright ? 13 : 6.5, e), -100), lerp(46, 62, e));
            }
            case C -> {
                int[] cu = cuts(p, C);
                if (part(cu, n) == 0) { double e = ease(n / Math.max(1, cu[1])); set(c, new V3(lerp(41.5, 40, e), 1.35, -82.6), new V3(58, lerp(2.0, 2.3, e), -88.4), wide(upright, 54, 1.2)); }
                else ride(c, p, tick, 2, upright ? 13 : 9.5, 1.7, 3, 0, 1.45, 0.5, wide(upright, 56, 1.25));
            }
            case D -> {                                                                          // the big ones, one for every third of the shot, from the height of the wheels
                int[] cu = cuts(p, D); int j = part(cu, n); double e = (n - cu[j]) / Math.max(1, cu[j + 1] - cu[j]);
                if (j == 0) set(c, new V3(X_D1 - 7.55 - 2.3, 0.55, Lot.ROAD_Z + HALF[3] + 1.45), new V3(X_D1 - 7.55 + 1.6, upright ? 1.7 : 1.0, Lot.ROAD_Z + 1.36), upright ? 74 : 62);
                else if (j == 1) ride(c, p, tick, 4, 3.5, 0.75, 12.8 + 0.6 * e, 1.3, upright ? 2.3 : 1.35, 6.5, upright ? 76 : 60);
                else ride(c, p, tick, 5, 4.7, lerp(0.6, 0.9, e), -8.6, 0.5, upright ? 3.0 : 2.0, 5, upright ? 78 : 62);
                c.shake = 0.25 + 1.5 * beat; c.fov -= 2.5 * beat;
            }
            case E -> {                                                                          // the light ones: a new picture on every beat
                int[] cu = cuts(p, E); int j = part(cu, n);
                switch (j) {
                    case 0 -> ride(c, p, tick, 6, upright ? 11 : 8.5, 1.7, 1, 0, 1.5, 0, wide(upright, 54, 1.2));
                    case 1 -> ride(c, p, tick, 7, 3.8, 1.4, 7.5, 0, 1.7, 0.5, wide(upright, 58, 1.2));
                    case 2 -> ride(c, p, tick, 8, 3.6, 2.7, -6.5, 0, 2.3, 0, wide(upright, 58, 1.2));
                    case 3 -> ride(c, p, tick, 6, 2.7, 2.2, 3.5, -0.2, 2.1, 1.6, wide(upright, 56, 1.15));
                    case 4 -> ride(c, p, tick, 7, 6.5, 0.5, 2, 0, 1.4, 0, wide(upright, 56, 1.25));
                    default -> ride(c, p, tick, 6, 5, 2.4, 13, 0, 1.6, -9, wide(upright, 58, 1.1));
                }
                c.shake = 0.2 + 1.3 * beat; c.fov -= 2 * beat;
            }
            case E2 -> {
                int[] cu = cuts(p, E2); int j = part(cu, n);
                if (j == 0) ride(c, p, tick, 9, upright ? 9.5 : 7, 1.6, 1.5, 0, 1.5, 0, wide(upright, 54, 1.2));
                else if (j == 1) ride(c, p, tick, 10, upright ? 12 : 9, 2.0, 0.5, 0, 1.9, 0, wide(upright, 56, 1.25));
                else ride(c, p, tick, 11, upright ? 12 : 9, 1.5, 5.5, 0, 1.3, -8, wide(upright, 60, 1.3));
                c.shake = 0.2 + 1.2 * beat; c.fov -= 2 * beat;
            }
            case E3 -> {                                                                         // the whole pass from afar; upright, along its legs
                double e = ease(t);
                // from over the top of the pass, down its legs and into the evening
                set(c, new V3(lerp(119, 117, e), lerp(37, 35.5, e), lerp(31, 29, e)), new V3(58, upright ? 4 : 9, -16), upright ? 60 : 52);
            }
            case F -> {                                                                          // from the front of the clearing: everything stands up at once
                V3 eye = Lot.stand(34, -4, 2.3), look = Lot.stand(0, 3, upright ? 9 : 6);
                set(c, eye.add(new V3(0, 0.25 * ease(t), 0)), look, upright ? 76 : 64);
            }
            case G -> {                                                                          // along the row of ramps, at the height of a man
                double e = ease(t);
                set(c, Lot.stand(lerp(11.5, 10.6, e), -14.4, 1.5), Lot.stand(1.5, -24.5, upright ? 1.7 : 1.25), upright ? 68 : 56);
            }
            case H -> {
                int[] cu = cuts(p, H); int j = part(cu, n); double e = (n - cu[j]) / Math.max(1, cu[j + 1] - cu[j]);
                switch (j) {
                    case H_GRADS -> set(c, Lot.stand(33, -9.5, 1.3), Lot.stand(20, 1.5, upright ? 6.5 : 4.2), upright ? 78 : 66);
                    case H_TUBES -> ride(c, p, tick, 6, 5.6, 2.1, -1.2, 0, 3.3, 0.8, wide(upright, 58, 1.2));
                    case H_KATYUSHA -> ride(c, p, tick, 9, -4.2, 1.5, -7, 0, 3.2, 2.5, wide(upright, 62, 1.15));
                    case H_ISKANDER -> set(c, Lot.stand(14, -6, 0.9), Lot.stand(-1, -11, lerp(6, 20, ease(e))), upright ? 84 : 72);
                    case H_TOPOL -> set(c, Lot.stand(11, 4, 1.0), Lot.stand(-19, 6, lerp(9, 58, ease(Math.max(0, e - 0.45) / 0.55))), upright ? 88 : 76);
                    case H_GERAN -> set(c, Lot.stand(-5, -24.5, 2.1), Lot.stand(20, -24, lerp(5, 8, e)), upright ? 74 : 62);
                    default -> set(c, Lot.stand(2.5, 29.5, 1.7), Lot.stand(20, 21, lerp(14, 30, ease(e))), upright ? 84 : 72);
                }
                c.shake = 0.35 + 2.0 * beat; c.fov -= 2.5 * beat;
            }
            case I -> {                                                                          // over the clouds, beside the flying bombs
                V3 a = flight(p, tick, 0), d = Lot.FIRE;                                      // ahead of them, looking back: behind them the big ones come up through the clouds
                set(c, a.add(d.mul(9.5)).add(Lot.ACROSS.mul(-4.5)).add(new V3(0, 1.8, 0)), a.add(d.mul(-7)).add(Lot.ACROSS.mul(1.5)).add(new V3(0, -1.2, 0)), upright ? 72 : 60);
                c.shake = 0.3 + 0.8 * beat;
            }
            case J -> {                                                                          // on the ground of the base, among what is about to be hit
                double e = ease(t);
                set(c, new V3(lerp(89, 88, e), 1.8, lerp(85, 84, e)), new V3(upright ? 70 : 60, lerp(8.5, upright ? 15 : 10, e), 50), upright ? 82 : 70);
                c.shake = 0.3 + 2.4 * beat + 3 * clamp((n - (len - 30)) / 30); c.white = clamp((n - (len - 9)) / 7.0);
            }
            default -> { set(c, new V3(88, 1.8, 84), new V3(60, 10, 50), 70); c.black = 1; }    // the card: nothing to look at, but the eye stays where it was, and so does what is heard
        }
    }

    /**
     * Where whoever watches is kept while the eye is somewhere else, or null: with the eye. The land and the machines reach his game from where he is,
     * so before a cut to another corner of the lot he sits between the two, and what the next shot shows is with him when it begins.
     */
    public static V3 seat(Plan p, double tick) { int k = p.at((int) Math.floor(tick)); return k == E2 ? new V3(30, 20, -60) : k == E3 ? new V3(10, 25, -10) : null; }

    // ------------------------------------------------------------------ what flies
    /** How high the flying bombs go over the clouds, and how fast, m/s. */
    public static final double CEILING = 232, CRUISE = 30;
    public static final int FLIGHT = 5;
    /** Where one of the flying bombs of the shot over the clouds is: a wedge on its way from the clearing to the base. */
    public static V3 flight(Plan p, double tick, int i) {
        double n = tick - p.start[I], along = 8 + CRUISE * n / 20 - (i + 1) / 2 * 7.5, across = (i == 0 ? 0 : i % 2 == 1 ? -1 : 1) * ((i + 1) / 2) * 6.5;
        return Lot.stand(along, across, CEILING + (i % 3) * 0.8 + 0.35 * Math.sin(n * 0.11 + i * 1.7));
    }

    // ------------------------------------------------------------------ the sky
    /** The hour of every shot, in ticks of the game's day: night at the wall and at the base, dusk on the pass and in the wood. */
    public static long hour(int shot) { return shot <= E2 ? 18000 : shot == E3 ? 12650 : shot <= G ? 12950 : shot == H ? 13150 : shot == I ? 13300 : 18000; }
    public static boolean snows(int shot) { return shot <= E2; }
    /** Which unit the caption names in this part of the film, or -1. */
    public static int named(Plan p, double tick) {
        int k = p.at((int) Math.floor(tick)); if (k < C || k > E2) return -1; double n = tick - p.start[k]; int[] cu = cuts(p, k); int j = part(cu, n);
        return switch (k) { case C -> j == 0 ? 0 : 2; case D -> 3 + j; case E -> j == 5 ? 6 : 6 + j % 3; default -> 9 + j; };
    }
    /** In shot E2 the last picture shows the two tanks that close the column. */
    public static boolean pair(Plan p, double tick) { int k = p.at((int) Math.floor(tick)); return k == E2 && part(cuts(p, E2), tick - p.start[E2]) == 2; }

    private Script() { }
}
