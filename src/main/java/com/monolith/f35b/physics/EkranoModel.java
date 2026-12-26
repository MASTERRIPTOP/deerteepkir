package com.monolith.f35b.physics;

/**
 * The "Lun": a boat until about 200 km/h, then a wing that rides on the cushion of air between itself and the surface.
 * What makes it work is in one line: near the surface the same wing gives nearly twice the lift for a third of the drag,
 * and both advantages fade within a few metres of height. So it settles by itself at the height where lift equals weight,
 * and it can jump over something, but not stay up there. Pure Java. +X right, +Y up, -Z nose, angles about +Y to the LEFT.
 */
public final class EkranoModel {
    /** What is under it. */
    public interface World {
        /** Top of the water or of the land, whichever is higher. */
        double surface(double x, double z);
        boolean water(double x, double z);
        /** The bottom of the sea, or the land itself. */
        double ground(double x, double z);
    }

    public static final double G = 9.81, MASS = 286000, WING = 550, CG = 4.2;
    /** Half of the span and distance from the centre of gravity to the bow and to the stern. */
    public static final double HALF = 21.5, BOW = 34, STERN = 40;
    /** The engines push a little over twice as hard as the real ones: the real take-off run is three kilometres. */
    public static final double THRUST = 2.3e6, V_MAX = 125, JUMP = 46;
    /** Points that float: x, height above the keel, z, share of the displacement, draught at which that share is reached. */
    private static final double[][] FLOAT = {{0, 1.6, -27, .13, 1.7}, {0, 0.2, -15, .22, 2.4}, {0, 0, 0, .28, 2.5}, {0, 1.0, 14, .22, 1.9}, {0, 3.4, 27, .07, 1.0},
            {-21, 0.8, 2, .055, 1.9}, {21, 0.8, 2, .055, 1.9}};
    private static final double[][] HIT = {{0, 3.5, -33}, {-21, 2, -4}, {21, 2, -4}, {0, 1.5, -20}, {0, 0.5, 0}, {0, 2.4, 18}, {0, 6.5, 34}, {-11, 2.6, 0}, {11, 2.6, 0}};

    public static final class State extends Rigid {
        public double yaw, pitch, roll, yawRate, pitchRate, rollRate;
        /** Turbines 0..1, thrust setting 0..1, nozzles bent under the wing 0..1, flaps 0..1. */
        public double engine, throttle, blow, flaps;
        /** Keel above the surface; share of the hull in the water; how hard the water is being hit. */
        public double height, wet = 1, spray;
        /** Fraction of the way to the bottom after a fatal hit. */
        public double sink;
        /** Damage from collisions, only grows. */
        public double crash;
        public boolean landed;
        @Override public boolean finite() { return pos.finite() && vel.finite() && Double.isFinite(yaw + pitch + roll); }
        public double speed() { return vel.dot(q.forward()); }
        public boolean flying() { return wet < 0.01 && height > 0.6; }
    }

    public static final class Input {
        /** throttle -1..1 changes the setting, turn 1 = left, climb 1 = jump, -1 = down onto the water. */
        public double throttle, turn, climb;
        public boolean engineOn, brake;
    }

    public static void step(State s, Input c, double dt, World w) {
        s.engine = clamp(s.engine + (c.engineOn && s.sink == 0 ? dt / 7 : -dt / 4), 0, 1);
        if (!c.engineOn) s.throttle = Math.max(0, s.throttle - dt * 0.5);
        else s.throttle = clamp(s.throttle + c.throttle * dt * 0.42, 0, 1);

        double v = s.speed(), q = 0.61 * v * Math.abs(v);
        V3 f = s.q.forward(), r = s.q.right();
        double fx = -Math.sin(s.yaw), fz = -Math.cos(s.yaw), keel = s.pos.y - CG;

        // ------------------------------------------------------------- the surface below and ahead
        double under = Math.max(w.surface(s.pos.x, s.pos.z), Math.max(w.surface(s.pos.x + fx * 20, s.pos.z + fz * 20), w.surface(s.pos.x - fx * 22, s.pos.z - fz * 22)));
        double ahead = under;
        for (int i = 1; i <= 4; i++) { double d = 26 + Math.max(0, v) * 0.42 * i; ahead = Math.max(ahead, w.surface(s.pos.x + fx * d, s.pos.z + fz * d)); }
        s.height = keel - under;

        // ------------------------------------------------------------- lift: the wing, the cushion, the jet blown under it
        double near = Math.exp(-Math.max(0, s.height) / 4.2);
        s.blow = clamp(s.blow + (s.engine > 0.5 && v < 78 && s.throttle > 0.25 ? dt / 1.6 : -dt / 2.2), 0, 1);
        s.flaps = clamp(s.flaps + (v < 88 ? dt / 2.5 : -dt / 3), 0, 1);
        double push = THRUST * s.throttle * s.engine;
        double cushion = push * 0.72 * s.blow * Math.exp(-Math.max(0, s.height) / 2.0);
        double most = Math.max(0, q) * WING * (1.05 + 0.45 * s.flaps) * (1 + 0.85 * near) + cushion;

        double goal = 0.8 + 3.0 * clamp((v - 52) / 38, 0, 1);              // keel above the water when it is left alone
        double rise = ahead - under;
        if (rise > 0.4) goal = Math.max(goal, Math.min(JUMP, rise + 4.5));   // the radio altimeter looks ahead
        if (c.climb > 0) goal = JUMP; else if (c.climb < 0) goal = -1;
        boolean fly = s.sink == 0 && s.engine > 0.3 && v > 24;
        double vy = clamp((goal - s.height) * (rise > 1 ? 1.6 : 0.55), c.climb < 0 ? -3.5 : -7, rise > 1 ? 24 : c.climb > 0 ? 15 : 5);
        double ay = clamp((vy - s.vel.y) * 1.6, -7, rise > 1 ? 16 : 9);
        double lift = fly ? clamp(MASS * (G + ay), 0, most) : Math.min(most * 0.5, cushion + most * 0.25);
        if (s.sink > 0) lift = 0;

        // ------------------------------------------------------------- water
        double buoy = 0, wet = 0, slam = 0, mPitch = 0, mRoll = 0;
        double full = MASS * G * 1.55 * (1 - 0.93 * Math.min(1, s.sink * 1.4));
        for (double[] p : FLOAT) {
            V3 a = s.q.rot(new V3(p[0], p[1] - CG, p[2]));
            double x = s.pos.x + a.x, z = s.pos.z + a.z;
            if (!w.water(x, z)) continue;
            double deep = w.surface(x, z) - (s.pos.y + a.y);
            if (deep <= 0) continue;
            double k = Math.min(deep / p[4], 2.2), up = full * p[3] * k * (1 + 0.8 * clamp(v / 60, 0, 1));
            double vp = s.vel.y - s.pitchRate * p[2] + s.rollRate * p[0];
            up -= MASS * p[3] * vp * (3.2 + 0.04 * Math.abs(v)) * Math.min(1, k);
            up = Math.max(0, up);
            buoy += up; wet += p[3] * Math.min(1, k); slam = Math.max(slam, -vp * Math.min(1, k));
            mPitch -= up * p[2]; mRoll += up * p[0];
        }
        s.wet = wet;
        s.spray = clamp(wet * Math.abs(v) / 26 + s.blow * s.throttle * s.engine * near * 1.1, 0, 1.6);
        if (slam > 9 && s.sink == 0) s.crash += sq((slam - 8) / 26) * dt * 12;

        // ------------------------------------------------------------- along and across
        double cl = q > 100 ? Math.max(0, lift - cushion) / (q * WING) : 0;
        double drag = Math.signum(v) * (Math.abs(q) * WING * (0.030 + 0.02 * s.flaps + 1.2 * cl * cl * (1 - 0.98 * Math.exp(-Math.max(0, s.height) / 10))));
        double hump = v / 34 * Math.exp(1 - v / 34);                          // the steepest part of the climb over its own bow wave
        double water = wet * MASS * (0.020 * v + 0.75 * Math.max(0, hump) * (v > 0 ? 1 : 0));
        if (c.brake) water += wet * MASS * clamp(v, -1.5, 1.5) + Math.signum(v) * Math.abs(q) * WING * 0.11;
        double back = c.brake && v < 6 && s.engine > 0.9 ? 0.10 * THRUST : 0;       // buckets: just enough to leave a beach
        double fwd = push * (1 - 0.22 * s.blow) * clamp((V_MAX + 25 - v) / 45, 0, 1) - drag - water - back;
        double slip = s.vel.dot(r);
        V3 force = new V3(fx, 0, fz).mul(fwd).add(new V3(r.x, 0, r.z).mul(-MASS * (slip * (0.55 + 1.1 * wet) + v * s.yawRate * (1 - Math.min(1, wet)))));

        // ------------------------------------------------------------- turning: a rudder on the water, a gentle bank in the air
        double fast = clamp(Math.abs(v) / 30, 0, 1), limit = s.flying() ? Math.toRadians(5 + Math.min(12, Math.max(0, s.height - 2) * 1.6)) : 0;
        double wantRate = c.turn * (wet > 0.05 ? 0.10 + 0.12 * fast : 0.21) * (s.sink > 0 ? 0 : 1) * (Math.abs(v) < 1.5 ? 0.5 * s.engine * s.throttle + Math.abs(v) * 0.2 : 1);
        s.yawRate += (wantRate - s.yawRate) * dt * 1.1;
        double bank = c.turn * limit;
        double list = s.sink > 0 ? 0.50 * Math.min(1, s.sink * 1.6) : 0;
        double trim = s.sink > 0 ? 0.34 * Math.min(1, s.sink * 1.2) : clamp((s.vel.y * 0.9) / Math.max(30, v), -0.10, 0.16) + 0.030 * clamp(v / 40, 0, 1) + (wet > 0.1 ? 0.045 * Math.max(0, hump) : 0);
        double still = wet > 0.05 && Math.abs(v) < 25 ? 1 - Math.abs(v) / 25 : 0;
        double pitchAcc = (trim - s.pitch) * 2.2 - s.pitchRate * 2.6 + still * clamp(mPitch / (MASS * 420), -0.6, 0.6) * 0.5;
        double rollAcc = (bank + list - s.roll) * 2.4 - s.rollRate * 2.8 + still * clamp(mRoll / (MASS * 160), -0.6, 0.6) * 0.5;
        s.pitchRate += pitchAcc * dt; s.rollRate += rollAcc * dt;
        s.pitch = clamp(s.pitch + s.pitchRate * dt, -0.5, 0.6); s.roll = clamp(s.roll + s.rollRate * dt, -0.9, 0.9);
        s.yaw += s.yawRate * dt;

        // ------------------------------------------------------------- body
        force = force.add(new V3(0, lift + buoy - MASS * G - Math.signum(s.vel.y) * sq(s.vel.y) * 0.61 * WING * (s.sink > 0 ? 0.25 : 0.8), 0));
        s.vel = s.vel.add(force.mul(dt / MASS));
        if (s.sink > 0) s.vel = s.vel.mul(1 - 0.25 * dt);
        s.landed = false;
        for (double[] p : HIT) {
            V3 a = s.q.rot(new V3(p[0], p[1] - CG, p[2]));
            double x = s.pos.x + a.x, z = s.pos.z + a.z, pen = w.ground(x, z) - (s.pos.y + a.y);
            if (pen <= 0) continue;
            s.landed = true;
            if (pen > 1.6) {                                              // a shore, a cliff, a house
                V3 n = new V3(-a.x, 0, -a.z).norm();
                double into = -s.vel.dot(n);
                if (into > 0) { if (into > 4) s.crash += sq((into - 3) / 42); s.vel = s.vel.add(n.mul(into * 1.15)); }
                s.pos = s.pos.add(n.mul(0.10));
            }
            double down = -s.vel.y;
            if (down > 0) { if (down > 5) s.crash += sq((down - 4) / 22); s.vel = new V3(s.vel.x, down > 1 ? down * 0.05 : 0, s.vel.z); }
            s.pos = s.pos.add(new V3(0, Math.min(pen, 0.05), 0));
            double grip = v > 30 ? 0.28 : 0.6;                            // skids along on the ski
            s.vel = new V3(s.vel.x * (1 - grip * dt), s.vel.y, s.vel.z * (1 - grip * dt));
            if (v > 14) s.crash += 0.010 * dt;
        }
        double k = worldScale(Math.abs(v));
        s.pos = s.pos.add(new V3(s.vel.x * k, s.vel.y, s.vel.z * k).mul(dt));
        s.q = Quat.axisAngle(new V3(0, 1, 0), s.yaw).mul(Quat.axisAngle(new V3(1, 0, 0), s.pitch)).mul(Quat.axisAngle(new V3(0, 0, 1), s.roll)).normalize();
    }

    /** Like the jets: the instruments tell the real speed, the world goes by a little slower, so that the country has time to load. */
    public static double worldScale(double v) { return v < 60 ? 1 : (60 + (v - 60) * 0.45) / v; }

    /** Point in metres above the keel, from the centre of gravity, in the world. */
    public static V3 at(State s, V3 p) { return s.pos.add(s.q.rot(new V3(p.x, p.y - CG, p.z))); }
    private static double sq(double v) { return v * v; }
    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
