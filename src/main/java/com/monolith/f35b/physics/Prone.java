package com.monolith.f35b.physics;

/**
 * How a man goes down, lies, crawls, shoots from the ground and gets up again. The game knows only the breast stroke for all of this. Hands, elbows, knees and
 * feet are put on the ground where they belong, and the limbs follow. Sixteenths of the model; the model has x to his left, y from the neck to the feet, z to his
 * back; the ground plan has X to his right, Y up, Z behind him. Pure Java.
 */
public final class Prone {
    /** What the game wants to know of a part: where its joint is and how it is turned; how far elbow or knee is bent, radians, elbows with minus. */
    public static final class Part { public double x, y, z, ax, ay, az, bend; Quat q = Quat.ID; }
    public final Part head = new Part(), body = new Part(), armR = new Part(), armL = new Part(), legR = new Part(), legL = new Part();
    /** The whole of him: laid over by so much about his hips, and where the hips are, over the ground and behind his middle. */
    public double tilt, hipY, hipZ;
    /** The turn that a thing in his right hand and one in his left still need so that it looks where he looks, or null. */
    public Quat holdR, holdL;

    public static final class In {
        /** 0 stands, 1 lies. */
        public double down;
        /** Walk of the game (four to the metre) and how fast, 0..1. */
        public double way, pace;
        /** Where he looks against his body: to the right, down. */
        public double yaw, pitch;
        public double time;
        /** 0 empty hands, 1 something in one hand, 2 a weapon for both. */
        public int hands;
        /** Left-handed. */
        public boolean lefty;
        /** Wounded: he does not lift his head. */
        public boolean hurt;
        /** His limbs can bend. */
        public boolean joints;
        /** Height of the shoulders in the model: 2, thin arms 2.5. */
        public double shoulder = 2;
        /** How his arms are held while he still stands. */
        public Quat armR0 = Quat.ID, armL0 = Quat.ID;
    }

    private static final double UPPER = 4, FORE = 5.2, THIGH = 6, SHIN = 6, HIP = 12;
    private double sin, cos;

    private static double c01(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static double soft(double v) { v = c01(v); return v * v * (3 - 2 * v); }
    private static double mix(double a, double b, double k) { return a + (b - a) * k; }
    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    /** A place on the ground plan, in the model; and a direction. */
    private V3 in(double X, double Y, double Z) { double a = Y - hipY, b = Z - hipZ; return new V3(-X, HIP - (a * cos + b * sin), -a * sin + b * cos); }
    private V3 way(V3 d) { return new V3(-d.x, -(d.y * cos + d.z * sin), -d.y * sin + d.z * cos); }

    /** One side of the crawl: 1 reached out, -1 pushed back; the reach takes two fifths of the time. */
    private static double gait(double c) { c -= Math.floor(c); return c < 0.4 ? -1 + 2 * soft(c / 0.4) : 1 - 2 * (c - 0.4) / 0.6; }
    private static double lift(double c) { c -= Math.floor(c); return c < 0.4 ? Math.sin(Math.PI * c / 0.4) : 0; }

    public void update(In in) {
        double k = c01(in.down), a = soft(k / 0.55), b = soft((k - 0.45) / 0.55), pace = c01(in.pace) * b, rest = b * (1 - pace);
        tilt = -Math.toRadians(68 * a + 22 * b); sin = Math.sin(tilt); cos = Math.cos(tilt);
        hipY = mix(mix(HIP, 6.6, a), in.hurt ? 2.2 : 2.5, b); hipZ = 2.6 * a + 2.4 * b;
        double cyc = in.way / (0.8 * 4), sway = Math.sin(2 * Math.PI * (cyc - 0.05)) * pace, breath = Math.sin(in.time * 1.9) * rest;

        // the trunk: chest off the ground on his elbows, flat when he crawls or is hurt
        double arch = b * (in.hurt ? 0.02 : mix(0.20, 0.13, pace)) + 0.008 * breath;
        body.x = 0.25 * sway; body.y = HIP - HIP * Math.cos(arch); body.z = HIP * Math.sin(arch);
        set(body, zyx(-arch, 0.10 * sway, 0.07 * sway));

        // legs: straight back and a little apart; crawling, one knee after the other comes up along the ground
        for (int s = -1; s <= 1; s += 2) {                                                                       // -1 the right one, which goes with the left arm
            Part leg = s < 0 ? legR : legL; double c = cyc + (s < 0 ? 0.5 : 0), g = (gait(c) + 1) / 2 * pace + rest * (s < 0 ? 0.03 : in.hurt ? 0.35 : 0.14), side = -s;
            leg.x = 1.9 * s + 0.2 * sway; leg.y = HIP; leg.z = 0;
            double X = side * mix(mix(1.9, 2.3, a), 3.7 + 2.0 * g, b), Y = mix(mix(0, 1.9, a), 1.9 + 0.5 * lift(c) * pace, b), Z = hipZ + mix(mix(0, 6.4, a), 11.8 - 6.4 * g, b);
            V3 hint = way(new V3(side * mix(0.1, 1, b), mix(-0.6, -0.06, b), mix(-1, -0.25, b)));
            limb(leg, new V3(leg.x, leg.y, leg.z), in(X, Y, Z), hint, THIGH, SHIN, 1, in.joints);
        }

        // where he looks: the box of the head goes over the end of the trunk, chin forward
        V3 up = way(new V3(0, 1, 0)), neck = place(body, new V3(0, -0.9 * b, -1.1 * b)); double yaw = clamp(in.yaw, -1.1, 1.1);
        double aim = in.hands == 2 && !in.hurt ? soft((k - 0.5) / 0.4) * (in.lefty ? -1 : 1) : 0;                            // his cheek goes down to the weapon
        head.x = neck.x + 0.5 * aim; head.y = neck.y; head.z = neck.z;
        double nod = in.hurt ? mix(in.pitch, tilt * 0.42 + 0.06 * breath, b) : mix(in.pitch, clamp(tilt * 0.80 + in.pitch * 0.75, -1.62, 0.1), a);
        set(head, Quat.axisAngle(up, -yaw - (in.hurt ? 0.30 * rest : 0)).mul(Quat.axisAngle(new V3(1, 0, 0), nod)).mul(Quat.axisAngle(new V3(0, 0, 1), -0.10 * aim)));

        // arms: first the hands go to the ground, then the elbows
        double take = soft((k - 0.08) / 0.34), gun = in.hands == 2 && !in.hurt ? soft((k - 0.5) / 0.4) : 0, look = clamp(in.pitch, -0.6, 0.45), turn = clamp(in.yaw, -0.6, 0.6);
        holdR = holdL = null;
        for (int s = -1; s <= 1; s += 2) {
            Part arm = s < 0 ? armR : armL; double side = -s, c = cyc + (s < 0 ? 0 : 0.5); boolean main = s < 0 != in.lefty; V3 joint = place(body, new V3(5 * s, in.shoulder, 0)); arm.x = joint.x; arm.y = joint.y; arm.z = joint.z;
            double g = gait(c) * pace, X, Y, Z;
            if (in.hurt) { X = side * mix(s < 0 ? 4.6 : 2.0, 4.2, pace); Y = 1.2 + 1.1 * lift(c) * pace; Z = hipZ - mix(s < 0 ? 18.5 : 9.5, 14.6 + 2.8 * g, pace); }
            else { X = side * mix(2.9, 3.6, pace); Y = 1.3 + 1.2 * lift(c) * pace; Z = hipZ - (15.2 + 0.2 * breath + 2.8 * g); }
            X = mix(side * 4.6, X, b); Y = mix(1.4, Y, b); Z = mix(hipZ - 10.6, Z, b);                               // on all fours in between
            V3 hint = new V3(side * mix(1, 0.45, b), mix(-0.2, -1, b), 0.35);
            if (gun > 0) {                                                                                       // the weapon at his cheek, both elbows on the ground; the other arm lets go of it to crawl
                V3 cheek = new V3((in.lefty ? -1 : 1) * 4.0, 6.6 - 1.1 * pace, hipZ - 13.4), off = main ? new V3(0, -2.0, -0.9) : new V3((in.lefty ? 1 : -1) * 3.4, -4.6, -3.2);
                double cp = Math.cos(look), sp = Math.sin(look), cy = Math.cos(turn), sy = Math.sin(turn), oy = off.y * cp + off.z * sp, oz = -off.y * sp + off.z * cp;
                V3 at = cheek.add(new V3(off.x * cy - oz * sy, oy, off.x * sy + oz * cy)); double w = gun * (main ? 1 : 1 - 0.9 * pace);
                X = mix(X, at.x, w); Y = mix(Y, Math.max(1.4, at.y), w); Z = mix(Z, at.z + (main ? 0.9 * g : 0), w);
            }
            limb(arm, joint, in(X, Y, Z), way(hint), UPPER, FORE, -1, in.joints);
            if (take < 1) { arm.q = Quat.slerp(s < 0 ? in.armR0 : in.armL0, arm.q, take); set(arm, arm.q); arm.bend *= take; }
            if (gun > 0 && main) {
                Quat barrel = axes(way(right(turn)), way(over(turn, look))), hand = arm.q.mul(Quat.axisAngle(new V3(1, 0, 0), arm.bend)).mul(Quat.axisAngle(new V3(1, 0, 0), -Math.PI / 2)).mul(Quat.axisAngle(new V3(0, 1, 0), Math.PI));
                Quat h = Quat.slerp(Quat.ID, hand.conj().mul(barrel).normalize(), gun); if (s < 0) holdR = h; else holdL = h;
            }
        }
    }
    /** To the right of where he looks, and up from it. */
    private static V3 right(double turn) { return new V3(Math.cos(turn), 0, Math.sin(turn)); }
    private static V3 over(double turn, double look) { double s = Math.sin(look), c = Math.cos(look); return new V3(s * Math.sin(turn), c, -s * Math.cos(turn)); }
    /** The turn that brings x and y there. */
    private static Quat axes(V3 x, V3 y) { return matrix(x, y, x.cross(y)); }

    private static V3 place(Part p, V3 at) { return p.q.rot(at).add(new V3(p.x, p.y, p.z)); }
    private static Quat zyx(double x, double y, double z) { return Quat.axisAngle(new V3(0, 0, 1), z).mul(Quat.axisAngle(new V3(0, 1, 0), y)).mul(Quat.axisAngle(new V3(1, 0, 0), x)); }
    /** The three angles of the game: about x, then y, then z. */
    private static void set(Part p, Quat q) {
        p.q = q; V3 x = q.rot(new V3(1, 0, 0)), y = q.rot(new V3(0, 1, 0)), z = q.rot(new V3(0, 0, 1));
        p.ay = Math.asin(clamp(-x.z, -1, 1));
        if (Math.abs(x.z) > 0.9999) { p.az = 0; p.ax = Math.atan2(-z.y, y.y); return; }
        p.ax = Math.atan2(y.z, z.z); p.az = Math.atan2(x.y, x.x);
    }
    private static Quat matrix(V3 x, V3 y, V3 z) {
        double t = x.x + y.y + z.z, s;
        if (t > 0) { s = Math.sqrt(t + 1) * 2; return new Quat((y.z - z.y) / s, (z.x - x.z) / s, (x.y - y.x) / s, s / 4).normalize(); }
        if (x.x > y.y && x.x > z.z) { s = Math.sqrt(1 + x.x - y.y - z.z) * 2; return new Quat(s / 4, (y.x + x.y) / s, (z.x + x.z) / s, (y.z - z.y) / s).normalize(); }
        if (y.y > z.z) { s = Math.sqrt(1 + y.y - x.x - z.z) * 2; return new Quat((y.x + x.y) / s, s / 4, (z.y + y.z) / s, (z.x - x.z) / s).normalize(); }
        s = Math.sqrt(1 + z.z - x.x - y.y) * 2; return new Quat((z.x + x.z) / s, (z.y + y.z) / s, s / 4, (x.y - y.x) / s).normalize();
    }
    /** From this joint to that place, the elbow or the knee towards the hint. */
    private static void limb(Part p, V3 from, V3 to, V3 hint, double upper, double lower, int fold, boolean joints) {
        V3 d = to.sub(from); double far = d.len(); V3 w = far < 1e-6 ? new V3(0, 1, 0) : d.mul(1 / far), side = hint.sub(w.mul(hint.dot(w))); if (side.lenSq() < 1e-6) side = Math.abs(w.x) < 0.9 ? new V3(1, 0, 0).sub(w.mul(w.x)) : new V3(0, 0, 1); side = side.norm();
        double bend = 0; V3 u = w;
        if (joints) {
            far = clamp(far, Math.abs(upper - lower) + 0.4, upper + lower - 0.02);
            double c = clamp((upper * upper + far * far - lower * lower) / (2 * upper * far), -1, 1), s = Math.sqrt(1 - c * c); u = w.mul(c).add(side.mul(s)).norm();
            V3 low = w.mul(far).sub(u.mul(upper)).norm(); bend = Math.acos(clamp(low.dot(u), -1, 1));
        }
        V3 back = side.sub(u.mul(side.dot(u))).norm();                                                           // the outside of the elbow: the lower half folds away from it
        V3 z = fold < 0 ? back : back.neg(), x = u.cross(z);
        set(p, matrix(x, u, z)); p.bend = fold * bend;
    }
}
