package com.monolith.f35b.physics;

/**
 * Very large transports. The pilot asks for a climb and a turn, the aircraft gives what its wings, engines and load allow: with a tank in the
 * hold it needs a longer runway, climbs slower and stalls earlier. Pure Java. +X right, +Y up, -Z nose, yaw about +Y to the LEFT.
 */
public final class GiantModel {
    public interface World { double ground(double x, double z); }

    public static final double G = 9.81;

    public static final class Spec {
        public String id;
        /** Empty with fuel and the heaviest take-off mass, kg; wing area, m2; thrust of all engines, N (twice the real one: a real runway is three kilometres). */
        public double mass, most, wing, thrust;
        public int engines;
        /** Height of the centre above the ground on its wheels; stations of nose gear, main gear front and rear, track, half span, nose and tail. */
        public double cg, noseZ, mainF, mainR, track, half, bow, stern, tailY;
        /** The nose goes down this much for loading, radians. */
        public double kneel;
        /** Hold: half width, height, floor above the ground, front and rear end, all from the centre. */
        public double holdW, holdH, floor, holdF, holdR;
        /** Largest load, kg. */
        public double load() { return most - mass; }
    }
    public static final Spec AN124 = new Spec();
    static {
        Spec s = AN124;
        s.id = "an124"; s.mass = 215e3; s.most = 392e3; s.wing = 628; s.thrust = 2.0e6; s.engines = 4;
        s.cg = 4.6; s.noseZ = -22; s.mainF = -3; s.mainR = 8; s.track = 3.55; s.half = 36.6; s.bow = 33; s.stern = 34; s.tailY = 7.5;
        s.kneel = Math.toRadians(3.2); s.holdW = 3.2; s.holdH = 4.4; s.floor = 2.05; s.holdF = -24.4; s.holdR = 13;
    }

    public static final class State extends Rigid {
        public Spec sp;
        public double yaw, pitch, roll, yawRate, pitchRate, rollRate;
        /** Engines 0..1, thrust lever 0..1, gear 1 = down, flaps, spoilers, reversers, nose and tail doors 0..1. */
        public double engine, throttle, gear = 1, flaps = 1, spoiler, reverse, nose, tail, kneel;
        /** Weight in the hold. */
        public double cargo;
        public double crash, height, stall;
        public boolean landed = true;
        public State(Spec s) { sp = s; }
        public double mass() { return sp.mass + cargo; }
        public double speed() { return vel.dot(q.forward()); }
        @Override public boolean finite() { return pos.finite() && vel.finite() && Double.isFinite(yaw + pitch + roll); }
    }
    public static final class Input {
        /** throttle -1..1 moves the lever, turn 1 = left, climb 1 = up. */
        public double throttle, turn, climb;
        public boolean engineOn, brake, gearDown = true, noseOpen, tailOpen;
    }

    public static double lowest(State s) { return Math.sqrt(2 * s.mass() * G / (1.225 * s.sp.wing * clMax(s))); }
    private static double clMax(State s) { return 1.5 + 1.0 * s.flaps; }

    public static void step(State s, Input c, double dt, World w) {
        Spec p = s.sp;
        double m = s.mass(), v = s.speed(), q = 0.6125 * v * Math.abs(v) * Math.exp(-Math.max(0, s.height) / 9000);
        s.height = s.pos.y - p.cg - w.ground(s.pos.x, s.pos.z);
        boolean rest = s.landed && Math.abs(v) < 1.5;
        s.engine = go(s.engine, c.engineOn ? 1 : 0, dt / (c.engineOn ? 7 : 4));
        s.throttle = c.engineOn ? clamp(s.throttle + c.throttle * dt * 0.42, 0, 1) : go(s.throttle, 0, dt * 0.5);
        s.gear = go(s.gear, c.gearDown || s.landed ? 1 : 0, dt / 6);
        s.flaps = go(s.flaps, v < 98 && (c.gearDown || v < 90) ? 1 : 0, dt / 5);
        s.spoiler = go(s.spoiler, c.brake && v > (s.landed ? 3 : 95) ? 1 : 0, dt * 2.5);
        s.reverse = go(s.reverse, c.brake && s.landed && v > 12 && s.engine > 0.9 ? 1 : 0, dt * 1.6);
        s.nose = go(s.nose, c.noseOpen && rest ? 1 : 0, dt / 6);                       // only on the ground, standing still
        s.tail = go(s.tail, c.tailOpen && (rest || v < 125) ? 1 : 0, dt / 4);           // the tail also in flight, for drops
        s.kneel = go(s.kneel, c.noseOpen && rest ? 1 : 0, dt / 5);

        V3 f = s.q.forward(), r = s.q.right(), up = s.q.up();
        // ------------------------------------------------------------- lift: what the pilot asks for, as far as the wing goes
        double vs = lowest(s), cl = clMax(s) * (1 - 0.55 * s.spoiler);
        double limit = Math.max(0, q) * p.wing * cl * (1 + 0.10 * Math.exp(-Math.max(0, s.height) / 14));
        double cruise = clamp((v - vs) / 25, 0, 1);
        double push = p.thrust * s.engine * (0.04 + 0.96 * s.throttle) * (1 - 0.35 * clamp(v / 260, 0, 1)) * Math.exp(-Math.max(0, s.height) / 7000);
        double spare = push / (m * G) - 0.055;
        double best = clamp(spare, -0.05, 0.24);                                      // steepest climb it can hold
        double wantPath = c.climb > 0 ? (best > 0 ? best * cruise + 0.02 : best) * c.climb : c.climb < 0 ? 0.16 * c.climb : 0;
        if (s.gear > 0.5 && !s.landed) wantPath = Math.max(wantPath, v > vs * 1.7 ? -0.035 : -0.055);      // glide path: does not gather speed
        if (!s.landed && v < vs * 1.08) wantPath = Math.min(wantPath, -0.05 - 0.25 * clamp((vs * 1.08 - v) / vs, 0, 1));
        if (!s.landed && c.climb < 0 && s.height < 45 && s.gear > 0.5) wantPath = Math.max(wantPath, -0.012 - 0.05 * clamp(s.height / 45, 0, 1));      // flare
        double wantVy = Math.max(1, v) * wantPath, bankG = 1 / Math.max(0.5, Math.cos(s.roll));
        boolean flying = !s.landed || c.climb > 0 && v > vs * 1.04;
        double lift = flying ? clamp(m * (G + clamp((wantVy - s.vel.y) * 0.75, -3.5, 4.5)) * bankG, 0, limit) : Math.min(limit, m * G * 0.55 * clamp(q * p.wing * cl / (m * G), 0, 1));
        s.stall = clamp((lift / Math.max(1, limit) - 0.86) / 0.14, 0, 1) * (s.landed ? 0 : 1);
        double cL = lift / Math.max(1e4, Math.max(0, q) * p.wing);
        double drag = Math.signum(v) * Math.abs(q) * p.wing * (0.019 + 0.020 * s.gear + 0.030 * s.flaps + 0.075 * s.spoiler + 0.035 * s.tail + 0.042 * Math.min(cL, 3) * Math.min(cL, 3)
                + 0.25 * sq(clamp((v - 235) / 60, 0, 1)));
        V3 force = f.mul(push * (1 - 1.55 * s.reverse * s.throttle) - drag);
        if (s.reverse > 0.5) force = force.add(f.mul(-p.thrust * 0.32 * s.engine));
        force = force.add(new V3(up.x * lift, Math.max(0, up.y) * lift, up.z * lift));
        double slip = s.vel.dot(r);
        force = force.add(r.mul(-m * slip * (s.landed ? 0 : 0.9)));
        force = force.add(new V3(0, -m * G, 0));

        // ------------------------------------------------------------- attitude: follows the path, with the weight of three hundred tons
        double heavy = p.mass / m, bank = s.landed ? 0 : c.turn * Math.toRadians(32) * clamp((v - vs * 0.95) / 25, 0.15, 1);
        double rollAcc = (bank - s.roll) * 0.9 - s.rollRate * 1.9;
        double path = Math.atan2(s.vel.y, Math.max(20, Math.hypot(s.vel.x, s.vel.z))), alpha = clamp((cL - 0.35) * 0.105, -0.02, 0.24);
        double pitchTo = s.landed ? (c.climb > 0 && v > vs * 0.94 ? 0.13 : -s.kneel * p.kneel) : clamp(path + alpha * (1 - 0.35 * s.flaps), -0.35, 0.35);
        double pitchAcc = (pitchTo - s.pitch) * 1.5 - s.pitchRate * 2.4;
        s.rollRate += rollAcc * heavy * dt; s.pitchRate += pitchAcc * dt;
        double turnRate = s.landed ? c.turn * clamp(v / 9, -1, 1) * 0.30 / (1 + sq(v / 22)) : G * Math.tan(s.roll) / Math.max(40, v);
        s.yawRate += (turnRate - s.yawRate) * Math.min(1, dt * (s.landed ? 2.5 : 1.6));
        s.pitch = clamp(s.pitch + s.pitchRate * dt, -0.6, 0.6); s.roll = clamp(s.roll + s.rollRate * dt, -0.9, 0.9); s.yaw += s.yawRate * dt;

        // ------------------------------------------------------------- wheels, belly, tips
        boolean touch = false;
        double[][] legs = {{0, p.noseZ, 0.22}, {-p.track, p.mainF, 0.195}, {p.track, p.mainF, 0.195}, {-p.track, p.mainR, 0.195}, {p.track, p.mainR, 0.195}};
        double load = 0;
        if (s.gear > 0.7) for (double[] l : legs) {
            V3 a = s.q.rot(new V3(l[0], -p.cg, l[1]));
            double lower = l[1] == p.noseZ ? s.kneel * p.kneel * Math.abs(p.noseZ) : 0;
            double pen = w.ground(s.pos.x + a.x, s.pos.z + a.z) - (s.pos.y + a.y + lower) + 0.24;      // 0.24 m of travel under its own weight
            if (pen <= 0) continue;
            touch = true;
            double vy = s.vel.y + s.pitchRate * -l[1] + s.rollRate * l[0];
            double n = m * l[2] * Math.max(0, pen * 41 - vy * 6.5);
            if (vy < -4.2) s.crash += sq((-vy - 4) / 9) * dt * 6;
            load += n;
            force = force.add(new V3(0, Math.min(n, m * 9), 0));
        }
        if (touch) {
            double grip = Math.min(m * G, load), brake = c.brake ? 0.34 : c.engineOn && s.throttle > 0.02 ? 0.012 : 0.05;
            force = force.sub(f.mul(grip * brake * clamp(v / 0.8, -1, 1))).sub(r.mul(grip * 0.8 * clamp(slip / 0.8, -1, 1)));
            s.rollRate -= s.roll * 14 * dt + s.rollRate * 4 * dt;
        }
        s.vel = s.vel.add(force.mul(dt / m));
        double[][] hull = {{0, -p.cg + 1.0, -p.bow + 6}, {0, -p.cg + 1.0, 0}, {0, p.tailY - p.cg, p.stern}, {-p.half, 2.4, 11}, {p.half, 2.4, 11}, {0, 0, -p.bow}};
        for (double[] h : hull) {
            V3 a = s.q.rot(new V3(h[0], h[1], h[2]));
            double pen = w.ground(s.pos.x + a.x, s.pos.z + a.z) - (s.pos.y + a.y);
            if (pen <= 0) continue;
            touch = true;
            if (pen > 1.8) {                                                             // a hillside, a house
                V3 n = new V3(-a.x, 0, -a.z).norm(); double into = Math.max(-s.vel.dot(n), 0);
                if (into > 5) s.crash += sq((into - 4) / 26);
                s.vel = s.vel.add(n.mul(into * 1.1)); s.pos = s.pos.add(n.mul(0.1));
            }
            double down = -s.vel.y;
            if (down > 0) { if (down > 4) s.crash += sq((down - 3) / 14); s.vel = new V3(s.vel.x, 0, s.vel.z); }
            s.pos = s.pos.add(new V3(0, Math.min(pen, 0.06), 0));
            s.vel = s.vel.mul(1 - 0.35 * dt);
            if (v > 10) s.crash += 0.02 * dt;
        }
        s.landed = touch;
        if (touch && !c.engineOn && s.vel.len() < 0.05) s.vel = V3.ZERO;
        double k = worldScale(Math.abs(v));
        s.pos = s.pos.add(new V3(s.vel.x * k, s.vel.y * (s.landed ? 1 : Math.max(k, 0.6)), s.vel.z * k).mul(dt));
        s.q = Quat.axisAngle(new V3(0, 1, 0), s.yaw).mul(Quat.axisAngle(new V3(1, 0, 0), s.pitch)).mul(Quat.axisAngle(new V3(0, 0, 1), s.roll)).normalize();
    }

    /** The instruments show the real speed, the world goes by slower, so that the country has time to load. */
    public static double worldScale(double v) { return v < 60 ? 1 : (60 + (v - 60) * 0.40) / v; }
    /** Metres from the centre line on the ground, in the world. */
    public static V3 at(State s, V3 p) { return s.pos.add(s.q.rot(new V3(p.x, p.y - s.sp.cg, p.z))); }

    private static double go(double v, double to, double by) { return v < to ? Math.min(to, v + by) : Math.max(to, v - by); }
    private static double sq(double v) { return v * v; }
    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    private GiantModel() { }
}
