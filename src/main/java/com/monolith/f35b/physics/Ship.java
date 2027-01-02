package com.monolith.f35b.physics;

/**
 * Everything that floats: a missile corvette, a submarine, a hovercraft that does not care where the beach ends, a landing boat, a jet ski.
 * Pure Java. The hull's zero is the waterline amidships; +X right, +Y up, -Z bow, angles about +Y to the LEFT.
 */
public final class Ship {
    public static final double G = 9.81;
    public static final int HULL = 0, PLANING = 1, SUB = 2, CUSHION = 3;
    /** What a weapon is: a gun that follows the eye, missiles to points of the map, torpedoes, a rack of rockets. */
    public static final int GUN = 0, MAP = 1, TORPEDO = 2, SALVO = 3, WATER = 4;

    /** @param kind of the shell, see ShellEntity  @param pause ticks between two shots  @param turrets which turrets fire it */
    public record Arm(String key, int what, int kind, int max, int pause, double spread, int... turrets) { }
    /** @param at trunnion of the barrels @param len how far out the muzzle is @param back faces the stern @param arc how far it turns from there @param guard shoots down missiles by itself */
    public record Turret(V3 at, double len, boolean back, double arc, double down, double up, boolean guard) { }

    public static final class Spec {
        public final String id;
        public int type;
        public double nose, tail, half, keel, freeboard;
        /** Speeds in m/s, acceleration, turning rate, how fast the bow answers, how little it slips sideways. */
        public double vMax, vRev, accel, turn, answer, grip, heel, sway, heave;
        public double plane, dive;
        /** The throttle stays where it was put. */
        public boolean lever = true;
        /** There is a bridge to stand in, with glass to look out of: the first seat is at its wheel, and from there the captain looks with his own eyes. */
        public boolean bridge;
        /** A boat that dives: where her captain stands once she is under, inside her. */
        public V3 below;
        /** Hull for hits: x0 y0 z0 x1 y1 z1 from the waterline. */
        public double[][] box;
        public V3[] seats;
        public V3 exit, watch;
        public Arm[] arms = {};
        public Turret[] turrets = {};
        /** Mouths of the vertical tubes, of the torpedo tubes. */
        public V3[] silos = {}, tubes = {};
        public double toughness, camera, tone = 1;
        public boolean quiet;
        /** Kilograms, 0 for the old ones that go by their class; how high above the water people walk about. */
        public double mass, stand = 14;
        /** Has interceptor missiles beside its automatic guns; catapults and wires. */
        public boolean sam, carrier;
        /** Where the trawl hangs, where the warm water is. */
        public V3 net, pool, smoke;
        /** Height above the waterline of a flat top that machines land on, NaN beside it. */
        public java.util.function.DoubleBinaryOperator deck;
        Spec(String id, int type) { this.id = id; this.type = type; }
        public double length() { return tail - nose; }
    }
    private static V3 v(double x, double y, double z) { return new V3(x, y, z); }

    public static final Spec KARAKURT = new Spec("karakurt", HULL), VARSHAVYANKA = new Spec("varshavyanka", SUB), ZUBR = new Spec("zubr", CUSHION), RAPTOR = new Spec("raptor", PLANING), JETSKI = new Spec("jetski", PLANING);
    public static final Spec[] ALL = java.util.stream.Stream.concat(java.util.stream.Stream.of(KARAKURT, VARSHAVYANKA, ZUBR, RAPTOR, JETSKI), java.util.Arrays.stream(ShipMore.all())).toArray(Spec[]::new);
    public static Spec of(String id) { for (Spec k : ALL) if (k.id.equals(id)) return k; return null; }
    static {
        Spec k = KARAKURT;                                 // project 22800: small, sharp, eight Kalibrs under the deck
        k.nose = -34; k.tail = 34; k.half = 5.5; k.keel = 3.3; k.freeboard = 6; k.vMax = 21; k.vRev = 6; k.accel = 0.95; k.turn = 0.20; k.answer = 0.7; k.grip = 1.1; k.heel = 0.10; k.sway = 0.016; k.heave = 1.6;
        k.box = new double[][]{{-4.6, -3.2, -20, 4.6, 5.2, 33.5}, {-2.6, -2.6, -33, 2.6, 6.2, -20}, {-4.6, 5.2, -14, 4.6, 12.5, 14}, {-2.0, 12.5, -10, 2.0, 21, -3}};
        k.bridge = true; k.seats = new V3[]{v(0, 7.95, -10.02), v(0.95, 7.95, -9.92), v(-1.9, 7.95, -8.2), v(1.9, 7.95, -8.2), v(-3.6, 7.2, 18), v(3.6, 7.2, 18), v(-3.6, 7.2, 24), v(3.6, 7.2, 24), v(0, 7.2, 29), v(-2, 7.2, 29)};
        k.sam = true; k.stand = 5.5; k.exit = v(-6.6, 1, 22); k.watch = v(0, 17, -8); k.camera = 52; k.toughness = 5200;
        k.turrets = new Turret[]{new Turret(v(0, 5.87, -21.8), 4.6, false, 2.7, 0.17, 1.30, false), new Turret(v(0, 5.27, 21), 2.6, true, 2.8, 0.15, 1.45, true)};
        k.arms = new Arm[]{new Arm("ak176", GUN, 1, 304, 9, 0.0016, 0), new Arm("kalibr", MAP, 29, 8, 16, 0), new Arm("pantsir_m", GUN, 3, 4000, 1, 0.005, 1)};
        k.silos = new V3[8]; for (int i = 0; i < 8; i++) k.silos[i] = v(i % 2 == 0 ? -0.95 : 0.95, 9.0, 0.95 + 1.5 * (i / 2));

        k = VARSHAVYANKA;                                  // project 636.3: nobody hears it coming
        k.nose = -36; k.tail = 37; k.half = 4.95; k.keel = 7.4; k.freeboard = 2.5; k.vMax = 13; k.vRev = 4; k.accel = 0.55; k.turn = 0.14; k.answer = 0.5; k.grip = 1.3; k.heel = 0.05; k.sway = 0.010; k.heave = 1.2; k.dive = 70;
        k.box = new double[][]{{-4.6, -7.2, -30, 4.6, 2.3, 24}, {-2.6, -5.2, -35.5, 2.6, 0.8, -30}, {-2.4, -5, 24, 2.4, 0.4, 37}, {-1.4, 2.3, -13, 1.4, 7.4, -2}};
        k.bridge = true; k.below = v(0, -2.45, -8.1);          // up: on top of the sail, behind its rail; under: at the periscope in the central post
        k.seats = new V3[]{v(0, 8.75, -12.4), v(-0.62, -2.45, -11.5), v(0.62, -2.45, -11.5), v(-1.2, -2.45, -9.4), v(1.2, -2.45, -7.0), v(-1.2, -2.45, -6.0), v(1.3, -2.45, -5.6), v(0.3, -2.45, -5.2)};
        k.stand = 3.6; k.exit = v(-3.2, 2.6, -8); k.watch = v(0, 12.0, -9.0); k.camera = 46; k.toughness = 3600; k.quiet = true;
        k.arms = new Arm[]{new Arm("torpedo", TORPEDO, 31, 18, 50, 0), new Arm("kalibr", MAP, 29, 8, 30, 0)};
        k.tubes = new V3[6]; for (int i = 0; i < 6; i++) k.tubes[i] = v((i % 2 == 0 ? -1 : 1) * (i < 2 ? 0.75 : 1.5), i < 2 ? -1.2 : i < 4 ? -2.4 : -3.6, -37);
        k.silos = new V3[]{v(-0.75, -1.2, -36.5), v(0.75, -1.2, -36.5)};

        k = ZUBR;                                          // project 12322: five hundred tons at sixty knots, then up the beach
        k.nose = -28.5; k.tail = 26.5; k.half = 12.4; k.keel = 0.4; k.freeboard = 6; k.vMax = 34; k.vRev = 9; k.accel = 2.6; k.turn = 0.30; k.answer = 0.8; k.grip = 0.40; k.heel = 0.05; k.sway = 0.010; k.heave = 2.4;
        k.box = new double[][]{{-12.2, 0, -25, -6.6, 8.6, 25}, {6.6, 0, -25, 12.2, 8.6, 25}, {-6.6, 0, -26, 6.6, 3.0, 25}, {-6.6, 8.2, -23, 6.6, 9.4, 18}, {-5.2, 9.4, -17, 5.2, 15.5, 4}, {-10.4, 7.6, 18, 10.4, 13.2, 23.6}};
        k.bridge = true; k.seats = new V3[]{v(0, 12.55, -11.36), v(0.95, 12.55, -11.26), v(-1.9, 12.55, -9.6), v(1.9, 12.55, -9.6), v(-5.2, 5.0, -8), v(5.2, 5.0, -8), v(-5.2, 5.0, -4), v(5.2, 5.0, -4), v(-5.2, 5.0, 0), v(5.2, 5.0, 0), v(-5.2, 5.0, 4), v(5.2, 5.0, 4)};
        k.exit = v(0, 0.5, -34); k.watch = v(0, 18.5, -13); k.camera = 48; k.toughness = 6000; k.tone = 0.8;
        k.turrets = new Turret[]{new Turret(v(-4.7, 9.65, -19.5), 2.4, false, 2.6, 0.2, 1.4, true), new Turret(v(4.7, 9.65, -19.5), 2.4, false, 2.6, 0.2, 1.4, true),
                new Turret(v(-8.6, 7.7, -14), 1.3, false, 2.4, 0.05, 0.95, false), new Turret(v(8.6, 7.7, -14), 1.3, false, 2.4, 0.05, 0.95, false)};
        k.arms = new Arm[]{new Arm("ak630", GUN, 3, 6000, 1, 0.006, 0, 1), new Arm("ogon", SALVO, 9, 44, 4, 0.016, 2, 3)};

        k = RAPTOR;                                        // project 03160: marines to the beach at fifty knots
        k.nose = -8.8; k.tail = 9.2; k.half = 2.05; k.keel = 0.95; k.freeboard = 2; k.vMax = 31; k.vRev = 6; k.accel = 3.6; k.turn = 0.62; k.answer = 1.8; k.grip = 2.6; k.heel = 0.30; k.sway = 0.030; k.heave = 5; k.plane = 9; k.lever = false;
        k.box = new double[][]{{-2.0, -0.9, -6.5, 2.0, 1.6, 9}, {-1.2, -0.4, -8.8, 1.2, 1.9, -6.5}, {-1.7, 1.6, -3.4, 1.7, 3.7, 4.6}};
        k.bridge = true; k.seats = new V3[14]; k.seats[0] = v(-0.62, 3.0, -1.85); k.seats[1] = v(0.62, 3.0, -1.85);
        for (int i = 0; i < 12; i++) k.seats[2 + i] = v(i % 2 == 0 ? -1.05 : 1.05, 2.75, -0.6 + (i / 2) * 0.85);
        k.stand = 2.4; k.exit = v(-3.0, 0.6, 6); k.watch = v(0, 5.0, -1.2); k.camera = 19; k.toughness = 760; k.tone = 1.25;
        k.turrets = new Turret[]{new Turret(v(0, 4.1, -1.2), 1.9, false, Math.PI, 0.25, 1.1, false)};
        k.arms = new Arm[]{new Arm("mg145", GUN, 21, 1200, 2, 0.003, 0)};

        k = JETSKI;                                        // a hundred and ten kilometres an hour, and it jumps
        k.nose = -1.8; k.tail = 1.85; k.half = 0.55; k.keel = 0.28; k.freeboard = 0.5; k.vMax = 32; k.vRev = 4; k.accel = 8.5; k.turn = 1.45; k.answer = 5.5; k.grip = 3.4; k.heel = 0.62; k.sway = 0.045; k.heave = 9; k.plane = 5; k.lever = false;
        k.box = new double[][]{{-0.55, -0.25, -1.8, 0.55, 0.75, 1.85}};
        k.seats = new V3[]{v(0, 1.68, 0.30), v(0, 1.74, 0.98)}; k.stand = 1; k.exit = v(-1.4, 0.4, 0.4); k.watch = v(0, 1.68, 0.30); k.camera = 7.5; k.toughness = 70; k.tone = 1.7;
    }

    /** What it floats on and what it can run into. */
    public interface World {
        /** Top of the water or of the land, whichever is higher. */
        double surface(double x, double z);
        boolean water(double x, double z);
        /** The bottom of the sea, or the land itself. */
        double ground(double x, double z);
    }

    public static final class State extends Rigid {
        public Spec sp = KARAKURT;
        public double yaw, pitch, roll, yawRate;
        /** Engine running 0..1, lever -1..1, lift fans 0..1, metres under the surface, share of the hull over water. */
        public double engine, throttle, air, depth, afloat = 1, clock;
        /** Fraction of the way to the bottom after a fatal hit; damage from collisions, only grows; the hardest knock since somebody asked. */
        public double sink, crash, hit;
        public boolean aground, landed, towed;
        @Override public boolean finite() { return pos.finite() && vel.finite() && Double.isFinite(yaw + pitch + roll + yawRate); }
        public double speed() { return -vel.x * Math.sin(yaw) - vel.z * Math.cos(yaw); }
    }

    public static final class Input {
        public double throttle, turn, climb;               // -1..1, turn + is left, climb + is up
        public boolean engineOn, brake;
    }

    private static double clamp(double v, double a, double b) { return v < a ? a : Math.min(v, b); }

    /** A point of the hull in the world. */
    public static V3 at(State s, V3 p) { return s.pos.add(s.q.rot(p)); }

    public static void step(State s, Input c, double dt, World w) {
        Spec k = s.sp;
        s.clock += dt;
        s.engine = clamp(s.engine + (c.engineOn && s.sink == 0 ? dt / (k.lever ? 3.5 : 0.8) : -dt / 2.5), 0, 1);
        if (k.lever) s.throttle = clamp(s.throttle + c.throttle * dt * 0.45, -1, 1); else s.throttle = c.throttle;
        if (c.brake || s.sink > 0) s.throttle += clamp(-s.throttle, -dt * 0.8, dt * 0.8);
        boolean cushion = k.type == CUSHION, sub = k.type == SUB;
        s.air = clamp(s.air + (cushion && s.engine > 0.5 ? dt / 3 : -dt / 4), 0, 1);

        V3 f = new V3(-Math.sin(s.yaw), 0, -Math.cos(s.yaw)), r = new V3(Math.cos(s.yaw), 0, -Math.sin(s.yaw));
        // ---------------------------------------------------------------- what is under the hull
        double water = 0, floor = 0, high = -1e9, wet = 0, bow = 0, stern = 0; int n = 0;
        for (int i = 0; i < 5; i++) for (int j = -1; j <= 1; j++) {
            double z = k.nose * 0.86 + (k.tail - k.nose) * 0.86 * i / 4, x = j * k.half * (i == 0 ? 0.25 : 0.7);
            double px = s.pos.x - f.x * z + r.x * x, pz = s.pos.z - f.z * z + r.z * x, t = w.surface(px, pz), g = w.ground(px, pz);
            n++; high = Math.max(high, g); floor += t;
            if (i < 2) bow += t / 6; else if (i > 2) stern += t / 6;
            if (w.water(px, pz)) { wet++; water += t; }
        }
        double slope = cushion ? clamp((bow - stern) / ((k.tail - k.nose) * 0.86 * 0.75), -0.26, 0.26) : 0;      // it lies along the beach
        floor /= n; water = wet > 0 ? water / wet : floor;
        s.afloat = wet / n;

        // ---------------------------------------------------------------- engines and rudder
        double v = s.vel.dot(f), vs = s.vel.dot(r), run = s.engine;
        s.aground = !cushion && (high > s.pos.y - k.keel * 0.55 || wet < n * 0.45);
        double want = s.throttle > 0 ? s.throttle * k.vMax : s.throttle * k.vRev;
        if (sub && s.depth > 2) want *= 1.12;
        want *= 1 - 0.22 * Math.min(1, Math.abs(s.yawRate) / Math.max(0.01, k.turn));
        if (s.aground) want = clamp(want, -1.4, 1.4);
        if (cushion && s.air < 0.6) want = 0;
        double push = clamp((want - v) * 0.9, c.brake ? -1.8 * k.accel : -0.55 * k.accel, k.accel) * run, idle = v * (s.aground ? 1.2 : cushion && s.air > 0.6 ? 0.05 : s.towed ? 0.012 : 0.07) * (1 - run);
        if (s.sink > 0) { push = 0; idle = v * 0.4; }
        v += (push - idle) * dt;
        if (s.aground && Math.abs(v) > 1.6) v -= v * Math.min(1, 1.6 * dt);
        vs -= vs * Math.min(1, (s.aground ? 4 : k.grip) * dt);
        double way = clamp(Math.abs(v) / (k.type == PLANING ? 5 : k.vMax * 0.35), cushion ? 0.55 * s.air : k.type == PLANING ? 0.30 : 0, 1);
        double rate = c.turn * k.turn * way * (v < -0.5 ? -1 : 1) * (s.aground ? 0.2 : 1) * run;
        s.yawRate += (rate - s.yawRate) * Math.min(1, k.answer * dt);
        s.yaw += s.yawRate * dt;

        // ---------------------------------------------------------------- up and down
        double y, rise = 0, trim = 0, vy = s.vel.y;
        if (s.sink > 0) y = water - s.sink * 22;
        else if (cushion) y = floor - 0.6 * (1 - s.air);
        else if (sub) {
            double most = clamp(water - high - k.keel - 0.8, 0, k.dive);
            s.depth = clamp(s.depth - c.climb * 1.7 * dt * run, 0, most);
            y = wet == 0 ? high + k.keel * 0.75 : water - s.depth;                                          // on dry land it lies on its keel like any other ship, and does not sink into the ground to its waterline
        } else {
            if (k.plane > 0) { double p = clamp((v - k.plane) / k.plane, 0, 1); rise = p * k.keel * 0.55; trim = 0.115 * clamp(v / k.plane, 0, 1) - 0.065 * p; }
            y = Math.max(water + rise, wet == 0 ? high + k.keel * 0.7 : high + k.keel * 0.35);
        }
        double swell = s.afloat * (sub ? clamp(1 - s.depth / 8, 0, 1) : 1), sway = k.sway * swell;
        y += sway * (k.tail - k.nose) * 0.10 * Math.sin(s.clock * 0.9);
        double fall = s.pos.y - y;
        vy += fall > 1.2 && !sub ? -G * dt : (clamp(-fall * k.heave * k.heave, -14, 14) - vy * 2 * k.heave * 0.9) * Math.min(1, dt);
        if (cushion || k.type == PLANING) vy = clamp(vy, -30, 12);

        double chop = k.type == PLANING ? 0.022 * clamp(v / k.vMax, 0, 1) * swell : 0;
        double pitch = trim + sway * Math.sin(s.clock * 0.83 + 1) + chop * Math.sin(s.clock * 7.3) + (sub ? clamp(vy * 0.09, -0.16, 0.16) : clamp(vy * 0.02, -0.25, 0.25)) - (cushion ? push * 0.006 : 0) + Math.atan(slope);
        double lean = k.type == PLANING ? k.heel : -k.heel, turn = clamp(s.yawRate / k.turn, -1, 1) * clamp(Math.abs(v) / (k.vMax * 0.5), 0, 1);
        double roll = lean * turn + sway * 1.7 * Math.sin(s.clock * 0.61);
        if (s.sink > 0) { pitch = s.sink * 0.5; roll = s.sink * 0.35; }
        double ease = Math.min(1, dt * (k.lever ? 1.3 : 5));
        s.pitch += (pitch - s.pitch) * ease; s.roll += (roll - s.roll) * ease;

        // ---------------------------------------------------------------- shore, piers, other people's bridges
        V3 vel = new V3(f.x * v + r.x * vs, vy, f.z * v + r.z * vs), shove = V3.ZERO;
        double limit = cushion ? s.pos.y + 2.9 : sub ? s.pos.y - k.keel * 0.72 : s.pos.y - k.keel * 0.25;
        for (int i = 0; i < 16; i++) {
            double x, z; V3 out;
            if (i < 3) { x = (i - 1) * k.half * 0.45; z = k.nose; out = f.mul(-1); }
            else if (i < 6) { x = (i - 4) * k.half * 0.8; z = k.tail; out = f; }
            else { int side = i % 2 == 0 ? -1 : 1; double u = ((i - 6) / 2 + 0.5) / 5; x = side * k.half * (u < 0.25 ? 0.75 : 1); z = k.nose * 0.92 + (k.tail - k.nose) * 0.9 * u; out = r.mul(-side); }
            double px = s.pos.x - f.x * z + r.x * x, pz = s.pos.z - f.z * z + r.z * x;
            double over = w.ground(px, pz) - limit - (cushion ? -z * Math.tan(s.pitch) : 0);
            if (over <= 0) continue;
            if (cushion && over < 2.2) { if (i < 6) { vel = vel.mul(1 - 1.2 * dt); s.pos = s.pos.add(new V3(0, 2.0 * dt, 0)); } continue; }      // the skirt gives way and drags
            double vn = (vel.x - s.yawRate * (pz - s.pos.z) * -1) * out.x + (vel.z - s.yawRate * (px - s.pos.x)) * out.z;
            shove = shove.add(out);
            if (vn >= 0) continue;
            s.hit = Math.max(s.hit, -vn);
            s.crash += Math.max(0, -vn - 5) / (k.type == PLANING ? 62 : 90);
            vel = vel.add(out.mul(-vn * 1.08));
            s.yawRate *= 0.86;
        }
        if (shove.len() > 1e-3) vel = vel.add(shove.norm().mul(0.9 * dt * 4));
        s.vel = vel;
        s.pos = s.pos.add(vel.mul(dt));
        s.landed = s.sink > 0 && s.pos.y - k.keel < high + 1;
        s.q = Quat.axisAngle(new V3(0, 1, 0), s.yaw).mul(Quat.axisAngle(new V3(1, 0, 0), s.pitch)).mul(Quat.axisAngle(new V3(0, 0, 1), s.roll)).normalize();
        s.omega = new V3(0, s.yawRate, 0);
        s.wet = s.afloat;
    }

    private Ship() { }
}
