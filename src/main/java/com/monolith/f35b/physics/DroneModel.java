package com.monolith.f35b.physics;

/**
 * Drones fly themselves; the operator only says where to. A point mass with a heading that turns no faster than the
 * airframe can, banks into its turns and trades height for speed. Pure Java. +X right, +Y up, -Z forward.
 */
public final class DroneModel {
    /** Metres and seconds of the game. Real cruise speeds are kept in proportion, not in size. */
    public record Spec(String id, double vMax, double vMin, double turn, double accel, double launch, double startY, double startZ, double pitch, double rail,
                       double half, double length, double hp, int blast, int range, double cruise, double camera, boolean jet) {
        public boolean hunter() { return blast == -1; }
        public boolean chute() { return id.equals("tu141") || id.equals("orlan"); }
        /** Takes off from its wheels, fires missiles and comes back. */
        public boolean plane() { return id.equals("tb2") || id.equals("mq9"); }
        /** Small loitering munition with a seeker: follows the vehicle it was shown. */
        public boolean seeker() { return id.equals("lancet") || id.equals("switchblade") || id.equals("harop"); }
        /** Looks for the radar of an air defence vehicle by itself. */
        public boolean radarHunter() { return id.equals("harop"); }
        /** Electric motor: no smoke, a whine instead of a rattle. */
        public boolean electric() { return hunter() || id.equals("lancet") || id.equals("switchblade"); }
        public int arms() { return plane() || id.equals("liutyi") ? 4 : 0; }
        /** Station of an underwing missile, model metres; they go from 0 to 3. */
        public V3 pylon(int i) {
            int s = i % 2 == 0 ? -1 : 1;
            if (id.equals("tb2")) return new V3(s * (i < 2 ? 2.35 : 1.20), -0.09, 0);
            if (id.equals("mq9")) return new V3(s * (i < 2 ? 2.75 : 1.55), i < 2 ? -0.38 : -0.43, -0.10);
            return new V3(s * (i < 2 ? 1.55 : 2.15), -0.30, -0.30);
        }
        /** Jet pipe and booster nozzle. */
        public V3 pipe() { return id.equals("tu141") ? new V3(0, 0.36, 7.2) : id.equals("geran3") ? new V3(0, 0.22, 1.75) : id.equals("geran4") ? new V3(0, 0.2, 1.55) : id.equals("geran5") ? new V3(0, 0.55, 3.0) : id.equals("filin") ? new V3(0, 0.2, 3.2) : new V3(0, 0, length * 0.52); }
        public V3 boosterPipe() { return id.equals("tu141") ? new V3(0, -0.74, 6.0) : id.equals("geran5") ? new V3(0, -0.36, 1.7) : id.equals("filin") ? new V3(0, -0.55, 0.8) : id.startsWith("geran") ? new V3(0, -0.30, 1.05) : new V3(0, -0.36, 1.75); }
        /** Radius of a comfortable circle around a point. */
        public double circle() { return Math.max(45, vMax * 0.8 / turn * 1.5); }
        /** Carries a camera or fertiliser, never a charge. */
        public boolean civil() { return blast == NONE; }
        /** Hangs on its propellers: takes off, stops and lands anywhere. */
        public boolean copter() { return civil() && launch == 0; }
        public boolean farm() { return id.equals("agro"); }
    }
    public static final int NONE = -9;
    /** blast: kind for Strikes.blast, -1 = fragmentation charge of an interceptor. Rail numbers come from tools/gen_drones_mesh.py. */
    public static final Spec LIUTYI = new Spec("liutyi", 46, 26, Math.toRadians(42), 9, 34, 1.62, 1.6, Math.toRadians(12), 4.6, 3.3, 4.4, 34, 2, 6000, 42, 9, false),
            KOSA = new Spec("kosa", 42, 24, Math.toRadians(62), 10, 32, 1.12, 1.0, Math.toRadians(14), 3.4, 1.45, 2.4, 18, 0, 5000, 30, 6, false),
            LIS = new Spec("lis", 72, 30, Math.toRadians(150), 26, 36, 0.86, 0.55, Math.toRadians(20), 2.0, 0.9, 1.1, 10, -1, 2000, 30, 4, false),
            TU141 = new Spec("tu141", 112, 66, Math.toRadians(46), 26, 66, 2.35, 0.6, Math.toRadians(15), 3.0, 1.9, 14.3, 60, 1, 12000, 75, 21, true),
            ORLAN = new Spec("orlan", 40, 22, Math.toRadians(60), 9, 30, 1.02, 0.8, Math.toRadians(16), 2.6, 1.55, 1.8, 12, NONE, 8000, 60, 6, false),
            QUAD = new Spec("quad", 18, 0, Math.toRadians(170), 22, 0, 0.17, 0, 0, 1, 0.45, 0.6, 6, NONE, 1500, 25, 4, false),
            AGRO = new Spec("agro", 10, 0, Math.toRadians(110), 12, 0, 0.62, 0, 0, 1, 1.5, 1.7, 20, NONE, 600, 3, 6, false);

    /** Second wave. blast -2: shaped charge against armour, -3: no warhead at all. Rail numbers come from tools/gen_uav_mesh.py; planes have a take-off run instead. */
    public static final Spec PALIANYTSIA = new Spec("palianytsia", 104, 60, Math.toRadians(50), 24, 58, 1.45, 0.9, Math.toRadians(16), 3.2, 0.87, 3.5, 40, 2, 9000, 60, 11, true),
            BOBER = new Spec("bober", 44, 25, Math.toRadians(48), 9, 33, 1.45, 1.0, Math.toRadians(12), 3.6, 1.55, 2.5, 24, 0, 7000, 45, 7, false),
            LUCAS = new Spec("lucas", 48, 27, Math.toRadians(50), 10, 34, 1.30, 1.0, Math.toRadians(14), 3.4, 1.25, 3.0, 24, 0, 6500, 45, 7, false),
            GERAN2 = new Spec("geran2", 46, 27, Math.toRadians(42), 9, 34, 1.35, 1.1, Math.toRadians(14), 3.6, 1.25, 3.5, 30, 2, 8000, 60, 8, false),
            LANCET = new Spec("lancet", 62, 22, Math.toRadians(110), 16, 32, 1.10, 0.6, Math.toRadians(18), 2.6, 0.6, 1.65, 10, -2, 2000, 60, 4.5, false),
            SWITCHBLADE = new Spec("switchblade", 56, 22, Math.toRadians(105), 15, 34, 0.78, 0.25, Math.toRadians(35), 1.3, 0.74, 1.25, 10, -2, 2000, 50, 4, false),
            HAROP = new Spec("harop", 64, 26, Math.toRadians(80), 15, 34, 1.50, 0.8, Math.toRadians(14), 3.0, 1.5, 2.5, 20, 0, 5000, 80, 6.5, false),
            TB2 = new Spec("tb2", 44, 19, Math.toRadians(34), 6, 28, 1.32, 0, 0, 30, 6, 6.5, 50, -3, 8000, 120, 14, false),
            MQ9 = new Spec("mq9", 66, 28, Math.toRadians(32), 8, 38, 1.70, 0, 0, 42, 10, 11, 70, -3, 12000, 150, 20, false);
    /** The jets that came as a present: rail numbers from tools/gen_gift_mesh.py. */
    public static final Spec GERAN3 = new Spec("geran3", 84, 50, Math.toRadians(44), 20, 52, 1.40, 1.1, Math.toRadians(14), 3.6, 1.6, 3.5, 32, 2, 9000, 60, 9, true),
            GERAN4 = new Spec("geran4", 98, 56, Math.toRadians(48), 24, 56, 1.40, 1.1, Math.toRadians(14), 3.6, 1.6, 3.3, 30, 2, 9500, 55, 9, true),
            GERAN5 = new Spec("geran5", 112, 62, Math.toRadians(40), 24, 60, 1.62, 1.5, Math.toRadians(13), 5.4, 1.6, 6.5, 46, 1, 12000, 60, 13, true),
            FILIN = new Spec("filin", 92, 52, Math.toRadians(56), 22, 54, 2.04, 0.2, Math.toRadians(11.2), 2.6, 2.37, 6.7, 44, 2, 10000, 70, 13, true);
    /** Every kind there is; the terminal and the catapults know them by their place here, so new ones go to the end. */
    public static final Spec[] ALL = {LIUTYI, KOSA, LIS, TU141, PALIANYTSIA, BOBER, LUCAS, GERAN2, LANCET, SWITCHBLADE, HAROP, TB2, MQ9, ORLAN, QUAD, AGRO, GERAN3, GERAN4, GERAN5, FILIN};
    public static int index(Spec k) { for (int i = 0; i < ALL.length; i++) if (ALL[i] == k) return i; return 0; }

    /** ROLL: down on its wheels and braking. */
    public static final int RAIL = 0, FLY = 1, CHUTE = 2, ROLL = 3;

    public static final class State {
        public V3 pos = V3.ZERO, dir = new V3(0, 0, -1);
        public double speed, bank, age, prop, slide;
        public int phase = RAIL;
        /** Velocity under the parachute. */
        public V3 drift;
        /** Copters only: velocity is `drift`, dir is where the nose points on the compass, tilt is nose down. */
        public boolean hover;
        public double tilt;
        /** Engine asked to start; the catapult goes when it has run up. */
        public boolean armed;
        public V3 vel() { return (phase == CHUTE || hover) && drift != null ? drift : dir.mul(speed); }
        public boolean finite() { return pos.finite() && dir.finite() && Double.isFinite(speed + bank); }
        public Quat q() {
            if (hover) return Quat.fromYawPitchRoll(Math.toDegrees(Math.atan2(-dir.x, dir.z)), Math.toDegrees(tilt), Math.toDegrees(bank));
            return Quat.fromYawPitchRoll(Math.toDegrees(Math.atan2(-dir.x, dir.z)), -Math.toDegrees(Math.asin(clamp(dir.y, -1, 1))), Math.toDegrees(bank));
        }
    }

    /** @param want direction to fly in, null when nobody is at the controls  @param thrust 0..1 */
    public static void step(Spec k, State s, V3 want, double thrust, double dt) {
        s.prop += ((s.armed || s.phase == FLY ? 1 : 0) - s.prop) * Math.min(1, dt * (s.phase == CHUTE ? 1.5 : 2.2));
        if (s.phase == ROLL) {
            s.armed = false;
            s.dir = new V3(s.dir.x, s.dir.y * (1 - Math.min(1, dt * 5)), s.dir.z).norm();
            s.bank *= 1 - Math.min(1, dt * 6);
            s.speed = Math.max(0, s.speed - BRAKE * dt);
            s.pos = s.pos.add(new V3(s.dir.x, 0, s.dir.z).mul(s.speed * dt));
            if (s.speed <= 0) { s.phase = RAIL; s.slide = 0; s.age = 0; s.bank = 0; s.dir = new V3(s.dir.x, 0, s.dir.z).norm(); }
            return;
        }
        if (s.phase == RAIL) {
            if (!s.armed || s.prop < 0.93) return;
            double a = k.launch * k.launch / (2 * k.rail) * (k.jet ? 0.22 : 1);                  // the Strizh leaves on a booster, not on a spring
            s.speed += a * dt;
            s.slide += s.speed * dt;
            s.pos = s.pos.add(s.dir.mul(s.speed * dt));
            if (s.slide >= k.rail) { s.phase = FLY; s.age = 0; }
            return;
        }
        s.age += dt;
        if (s.phase == CHUTE) {
            if (s.drift == null) s.drift = s.dir.mul(s.speed);
            V3 v = s.drift = s.drift.add(new V3(-s.drift.x * 1.6, (-6 - s.drift.y) * 1.6, -s.drift.z * 1.6).mul(dt));
            s.pos = s.pos.add(v.mul(dt));
            s.speed = v.len();
            V3 level = new V3(s.dir.x, 0.05, s.dir.z).norm();                                 // hangs level under the canopy
            s.dir = s.dir.add(level.sub(s.dir).mul(Math.min(1, dt * 1.5))).norm();
            s.bank *= 1 - Math.min(1, dt * 2);
            return;
        }
        boolean boost = k.jet && s.age < 1.6;
        V3 to = want != null ? want.norm() : new V3(s.dir.x, Math.min(s.dir.y, 0) - 0.5, s.dir.z).norm();
        if (k.plane() && s.age < 3) to = new V3(s.dir.x, 0.24, s.dir.z).norm();                 // off the runway, no turns close to the ground
        else if (s.age < 0.7) to = s.dir;                                                            // clear of the rail first
        double flat = Math.hypot(to.x, to.z);
        if (flat < 0.12) to = new V3(s.dir.x * 0.12, to.y, s.dir.z * 0.12).norm();
        // turn in heading and pitch separately: a straight great-circle turn would fly on its back
        double h = Math.atan2(-s.dir.x, -s.dir.z), h2 = Math.atan2(-to.x, -to.z), p = Math.asin(clamp(s.dir.y, -1, 1)), p2 = Math.asin(clamp(to.y, -1, 1));
        double dh = TankModel.wrap(h2 - h), rate = clamp(dh * 3.2, -k.turn, k.turn), climb = clamp((clamp(p2, -1.45, 1.1) - p) * 3.2, -k.turn * 0.8, k.turn * 0.8);
        h += rate * dt; p += climb * dt;
        s.dir = new V3(-Math.sin(h) * Math.cos(p), Math.sin(p), -Math.cos(h) * Math.cos(p));
        double lean = clamp(Math.atan(rate * Math.max(20, s.speed) / 14), k.plane() ? -0.65 : -1.15, k.plane() ? 0.65 : 1.15);
        s.bank += (lean - s.bank) * Math.min(1, dt * 4);
        double top = want == null ? k.vMin : k.vMin + (k.vMax - k.vMin) * clamp(thrust, 0, 1);
        double a = clamp((top - s.speed) * 1.2, -k.accel * 0.5, k.accel) - 9.81 * s.dir.y * 0.45 + (boost ? 22 : 0);
        s.speed = clamp(s.speed + a * dt, k.vMin * 0.8, k.vMax * 1.35);
        s.pos = s.pos.add(s.dir.mul(s.speed * dt));
    }

    /** A copter for a moment of dt. @param want velocity to hold, m/s  @param head compass heading to face, radians, 0 = -Z, left is positive */
    public static void hover(Spec k, State s, V3 want, double head, double dt) {
        s.prop += ((s.armed || s.phase == FLY ? 1 : 0) - s.prop) * Math.min(1, dt * 2.2);
        if (s.drift == null || s.phase == RAIL) s.drift = V3.ZERO;
        if (s.phase == RAIL) {
            s.speed = 0; s.tilt *= 1 - Math.min(1, dt * 6); s.bank *= 1 - Math.min(1, dt * 6);
            if (s.armed && s.prop > 0.93) { s.phase = FLY; s.age = 0; }
            return;
        }
        s.age += dt;
        if (s.age < 1.1) want = new V3(0, 2.6, 0);                                              // off the ground first
        s.drift = s.drift.add(want.sub(s.drift).mul(4).clampLen(k.accel).mul(dt));
        s.pos = s.pos.add(s.drift.mul(dt));
        double h = Math.atan2(-s.dir.x, -s.dir.z);
        h += clamp(TankModel.wrap(head - h) * 7, -k.turn, k.turn) * dt;
        s.dir = new V3(-Math.sin(h), 0, -Math.cos(h));
        double ahead = s.drift.x * s.dir.x + s.drift.z * s.dir.z, left = s.drift.x * s.dir.z - s.drift.z * s.dir.x;
        double ahead2 = want.x * s.dir.x + want.z * s.dir.z, left2 = want.x * s.dir.z - want.z * s.dir.x;   // leans into what it is about to do
        s.tilt += (clamp((ahead + (ahead2 - ahead) * 0.7) / k.vMax * 0.38, -0.5, 0.5) - s.tilt) * Math.min(1, dt * 7);
        s.bank += (clamp((left + (left2 - left) * 0.7) / k.vMax * 0.38, -0.5, 0.5) - s.bank) * Math.min(1, dt * 7);
        s.speed = s.drift.len();
    }

    /** Velocity for a copter that has to get above a point. @param top speed allowed */
    public static V3 glide(Spec k, State s, double x, double z, double ground, double over, double cruise, double top) {
        double dx = x - s.pos.x, dz = z - s.pos.z, d = Math.hypot(dx, dz), miss = Math.max(ground, over) + cruise - s.pos.y;
        double v = Math.min(top, Math.min(d * 2, Math.sqrt(k.accel * 0.6 * d))) * (miss > 2 ? clamp(1.6 - miss * 0.3, 0, 1) : 1);
        return new V3(dx / Math.max(d, 1e-3) * v, clamp(miss * 1.4, -4, 6), dz / Math.max(d, 1e-3) * v);
    }

    /** Settles down on the spot. */
    public static V3 settle(State s, double x, double z, double ground) {
        return new V3(clamp((x - s.pos.x) * 1.2, -1.5, 1.5), -clamp((s.pos.y - ground) * 0.6, 0.9, 5), clamp((z - s.pos.z) * 1.2, -1.5, 1.5));
    }

    /** Endless circle around a point. */
    public static V3 circle(State s, double x, double z, double r, double climb) {
        double dx = s.pos.x - x, dz = s.pos.z - z, d = Math.max(1e-3, Math.hypot(dx, dz)), in = clamp((d - r) / r * 1.6, -1.2, 1.4);
        dx /= d; dz /= d;
        V3 v = new V3(dz - dx * in, 0, -dx - dz * in).norm();
        return new V3(v.x, climb, v.z);
    }

    /**
     * Autopilot of a strike drone: cruise above the ground, then dive at the target.
     * @param ground height of the ground here  @param over highest ground a little way ahead
     * @param cruise height to keep above it  @param last false for a turning point: fly over it, do not dive
     */
    public static V3 route(Spec k, State s, V3 target, double ground, double over, double cruise, boolean last) {
        double dx = target.x - s.pos.x, dz = target.z - s.pos.z, d = Math.hypot(dx, dz), high = s.pos.y - target.y;
        if (last && !k.civil() && d < high * 1.4 + s.speed / k.turn * 1.3 && s.age > 2) return dive(k, s, target);
        double hold = Math.max(ground, over) + cruise, up = clamp((hold - s.pos.y) * 0.03, -0.35, 0.65);
        return new V3(dx / Math.max(d, 1e-3), up, dz / Math.max(d, 1e-3));
    }

    /** Deceleration on the wheels. */
    public static final double BRAKE = 9;

    /** Round and round a point. @param up climb wanted */
    public static V3 orbit(State s, double cx, double cz, double radius, double up) {
        double dx = cx - s.pos.x, dz = cz - s.pos.z, d = Math.max(1, Math.hypot(dx, dz)), in = clamp((d - radius) / (radius * 0.6), -1, 1), along = Math.sqrt(1 - in * in);
        dx /= d; dz /= d;
        return new V3(dx * in + dz * along, up, dz * in - dx * along);
    }

    /** Climb that brings it to a height and keeps it there. */
    public static double climb(State s, double height) { return clamp((height - s.pos.y) * 0.03, -0.35, 0.65); }

    /**
     * The way back to the strip it left. @param home where it stood  @param ahead direction of the take-off, level
     * @param stage 0: to the far end of the approach, 1: turn in, 2: down the glide path
     */
    public static V3 landing(Spec k, State s, V3 home, V3 ahead, int stage, double floor) {
        double r = k.vMax() * 0.6 / k.turn(), far = stage == 0 ? r * 4 + 150 : r * 1.6 + 150;
        if (stage < 2) {
            V3 p = home.sub(ahead.mul(far));
            double dx = p.x - s.pos.x, dz = p.z - s.pos.z, d = Math.max(1, Math.hypot(dx, dz));
            return new V3(dx / d, climb(s, Math.max(floor, home.y + (r * 1.6 + 150) * GLIDE)), dz / d);
        }
        V3 touch = home.sub(ahead.mul(k.vMin() * k.vMin() / (2 * BRAKE) + 4));
        double left = touch.sub(s.pos).dot(ahead), reach = Math.max(25, s.speed * 1.1);
        V3 aim = touch.sub(ahead.mul(left - reach));                                   // a point ahead on the line, never behind
        double path = home.y + Math.max(-3, (left - reach) * GLIDE);
        return new V3(aim.x - s.pos.x, path - s.pos.y, aim.z - s.pos.z);
    }
    /** Slope of the approach. */
    public static final double GLIDE = 0.15;

    public static double clampClimb(double miss) { return clamp(miss * 0.03, -0.35, 0.65); }

    /** Close enough to a turning point to start for the next one. */
    public static boolean passed(Spec k, State s, double x, double z) { return Math.hypot(x - s.pos.x, z - s.pos.z) < Math.max(18, s.speed / k.turn * 0.9); }

    /** Straight at the spot, unless it lies inside the turning circle: then away first, and back with room to aim. */
    public static V3 dive(Spec k, State s, V3 target) {
        V3 r = target.sub(s.pos);
        double d = Math.hypot(r.x, r.z), f = Math.hypot(s.dir.x, s.dir.z), cos = (r.x * s.dir.x + r.z * s.dir.z) / Math.max(1e-6, d * f);
        double sin = cos < 0 ? 1 : Math.sqrt(Math.max(0, 1 - cos * cos)), circle = 2.5 * Math.max(s.speed, k.vMin()) / k.turn() * sin;
        if (sin > 0.12 && d < circle) return new V3(s.dir.x, s.pos.y - target.y < 25 ? 0.35 * f : 0.05, s.dir.z);
        return r;
    }

    /** Lead pursuit for the interceptor. */
    public static V3 chase(State s, V3 prey, V3 preyVel) {
        double t = Math.min(4, prey.sub(s.pos).len() / Math.max(20, s.speed));
        return prey.add(preyVel.mul(t)).sub(s.pos);
    }

    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    private DroneModel() { }
}
