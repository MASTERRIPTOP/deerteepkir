package com.monolith.f35b.physics;

/**
 * M142 HIMARS: a fifteen-tonne 6x6 on six sprung wheels. It steers because the front tyres push sideways,
 * not because someone turns the body. Pure Java. Axes: +X right, +Y up, -Z forward; angles about +Y are to the LEFT.
 */
public final class TruckModel {
    public static final double G = 9.81, MASS = 15000, IX = 66e3, IY = 70e3, IZ = 17e3, CG = 1.35, STEP = 1.35;
    public static final double WHEEL_X = 1.01, WHEEL_R = 0.60, V_MAX = 94 / 3.6, V_REV = 18 / 3.6, POWER = 210e3;
    public static final double[] AXLE = {-2.35, 1.15, 2.55};
    private static final double[] SHARE = {0.440, 0.280, 0.280};
    private static final double SAG = 0.12, STEER = Math.toRadians(34), WHEELBASE = 4.2;
    /** Turntable axis, trunnion and pod axis: metres above ground / behind the centre. */
    public static final double TABLE_Z = 2.05, HINGE_Y = 1.66, HINGE_Z = 2.82, POD_Y = 1.98, POD_FRONT = -0.95, POD_BACK = 3.05;
    public static final double FIRE_EL = Math.toRadians(52), AZ_RATE = Math.toRadians(42), EL_RATE = Math.toRadians(19);

    public static final class State extends Rigid {
        public double engine, rpm, steer, az, el, shift;
        public int gear;
        public final double[] wheel = new double[6];      // left/right of each axle, + is up
        public double roll, load;
        public boolean aligned;
        public double forwardSpeed() { return vel.dot(q.forward()); }
    }

    public static final class Input {
        public double drive, turn;                        // -1..1, turn + is left
        public boolean brake, engineOn, free;
        public V3 target;                                 // horizontal direction to fire in, world; null = stow
    }

    private static final double[] GEAR_TOP = {2.6, 5, 8.5, 13, 19, 27};

    public static void step(State s, Input c, double dt, TankModel.Ground g) {
        s.engine = c.engineOn ? Math.min(1, s.engine + dt / 1.6) : Math.max(0, s.engine - dt / 0.6);
        double drive = s.engine >= 1 && s.el < 0.05 ? c.drive : 0;             // no driving with the launcher up
        Tyres odd = s.odd();
        V3 up = s.q.up(), fwd = s.q.forward();
        V3 f = new V3(fwd.x, 0, fwd.z).norm(), side = new V3(-f.z, 0, f.x);
        double v = s.vel.dot(f), speed = Math.abs(v);
        double lock = Math.min(STEER, Math.atan(4.6 * WHEELBASE / Math.max(4, v * v)));   // no more lock than the tyres can hold
        s.steer += clamp(c.turn * lock - s.steer, -1.3 * dt, 1.3 * dt);

        double pull = 0, hold;
        if (s.shift > 0) s.shift -= dt;
        boolean opposing = drive * v < -0.05 && speed > 0.4;
        if (drive != 0 && !opposing && !c.brake) {
            double top = Math.min(odd == null ? 1e9 : odd.most(), (drive > 0 ? V_MAX : V_REV) * (odd == null ? 1 : odd.top()));
            pull = drive * Math.min(0.62 * MASS * G, POWER / Math.max(speed, 1.6)) * (s.shift > 0 ? 0.2 : 1) * clamp((top - speed) / 1.0, 0, 1);
        }
        hold = c.brake ? 0.75 : opposing ? 0.6 : drive == 0 ? (c.free ? 0.01 : speed < 0.7 ? 0.7 : 0.035) : 0;

        V3 force = new V3(0, -MASS * G, 0).add(f.mul(-(v * speed * 5.5 + v * 60))), torque = V3.ZERO;
        double load = 0, mus = 0, stand = clamp((up.y - 0.1) / 0.3, 0, 1);
        for (int i = 0; i < 6; i++) {
            int ax = i / 2;
            double sx = i % 2 == 0 ? -WHEEL_X : WHEEL_X, n0 = MASS * G * SHARE[ax] / 2, k = n0 / SAG;
            V3 r = new V3(sx, -CG, AXLE[ax]), p = s.pos.add(s.q.rot(r));
            double low = odd == null ? 0 : odd.sink(i, s.roll, speed), travel = tyre(g, p, f, side) - p.y - low, comp = travel + SAG;
            s.wheel[i] = clamp(travel, -SAG, 0.24);
            if (comp <= 0) continue;
            V3 vp = s.vel.add(s.q.rot(s.omega.cross(r)));
            double fn = clamp(k * comp + Math.max(0, comp - 0.34) * k * 6 - 0.115 * k * vp.y, 0, 3.4 * n0) * stand;
            load += fn;
            double mu = g.grip(p.x, p.z), soft = g.soft(p.x, p.z);
            if (odd != null) { mu = odd.hold(i, mu, soft); soft = odd.drag(i, soft, speed); }
            mus += fn * mu;
            double press = Math.min(fn, 2.2 * n0), grip = press * mu, a = ax == 0 ? s.steer + (odd == null ? 0 : odd.pull(v)) : 0, cs = Math.cos(a), sn = Math.sin(a);
            V3 wf = f.mul(cs).add(side.mul(-sn)), ws = side.mul(cs).add(f.mul(sn));
            double vf = vp.dot(wf), vs = vp.dot(ws), m = MASS * SHARE[ax] / 2;
            double fx = pull * SHARE[ax] / 2 * Math.min(1, press / n0) - clamp(vf * m / 0.08, -hold * grip, hold * grip) - clamp(vf * m / 0.3, -soft * press, soft * press);
            double fy = -clamp(vs * m / 0.07, -0.64 * grip, 0.64 * grip), sum = Math.hypot(fx, fy), most = 0.86 * grip;
            if (sum > most) { fx *= most / sum; fy *= most / sum; }                  // a tyre has only so much to give: brake hard and it stops steering
            // tyres work along the slope the hull stands on
            V3 t = wf.mul(fx).add(ws.mul(fy)), all = up.mul(fn).add(t.sub(up.mul(t.dot(up))));
            force = force.add(all);
            torque = torque.add(r.cross(s.q.inv(all)));
        }
        s.load = load / (MASS * G);
        s.vel = s.vel.add(force.mul(dt / MASS));
        if (hold >= 0.6 && speed < 0.15 && s.load > 0.4 && Math.abs(fwd.y) < 0.5 * mus / Math.max(1, load)) s.vel = new V3(0, s.vel.y, 0);
        V3 h = new V3(s.omega.x * IX, s.omega.y * IY, s.omega.z * IZ), t = torque.sub(s.omega.cross(h));
        s.omega = s.omega.add(new V3(t.x / IX, t.y / IY, t.z / IZ).mul(dt));
        s.omega = new V3(s.omega.x * (1 - 0.4 * dt), s.omega.y, s.omega.z * (1 - 1.5 * dt * stand)).clampLen(6);
        walls(s, g, f, side);
        s.pos = s.pos.add(s.vel.mul(dt));
        s.q = s.q.mul(Quat.fromOmega(s.omega, dt)).normalize();

        v = s.vel.dot(f);
        s.roll += v * dt / WHEEL_R;
        speed = Math.abs(v);
        if (s.shift <= 0 && drive >= 0) {
            if (s.gear < 5 && speed > GEAR_TOP[s.gear] * 0.92 && drive > 0) { s.gear++; s.shift = 0.25; }
            else if (s.gear > 0 && speed < GEAR_TOP[s.gear - 1] * 0.6) s.gear--;
        }
        double rpm = s.engine < 1 ? 0.3 * s.engine : 0.28 + 0.72 * clamp(speed / GEAR_TOP[s.gear], 0, 1);
        if (drive != 0) rpm = Math.max(rpm, 0.5);
        s.rpm += (rpm - s.rpm) * Math.min(1, dt * 5);
        launcher(s, c, dt);
    }

    /** Raise clear of the cab, swing, raise to firing elevation; the same backwards to stow. */
    private static void launcher(State s, Input c, double dt) {
        double clear = Math.toRadians(20), wantAz = 0, wantEl;
        boolean fire = c.target != null;
        if (fire) {
            V3 a = s.q.inv(c.target.norm());
            wantAz = Math.atan2(-a.x, -a.z);
        }
        double d = TankModel.wrap(wantAz - s.az);
        boolean close = Math.abs(d) < 0.02;
        wantEl = fire ? (close ? FIRE_EL : Math.max(clear, Math.min(s.el, FIRE_EL))) : close ? 0 : clear;
        if (s.el >= clear - 0.01 || close) s.az = TankModel.wrap(s.az + clamp(d, -AZ_RATE * dt, AZ_RATE * dt));
        s.el += clamp(wantEl - s.el, -EL_RATE * dt, EL_RATE * dt);
        s.aligned = fire && Math.abs(d) < 0.02 && s.el > FIRE_EL - 0.02;
    }

    private static double tyre(TankModel.Ground g, V3 p, V3 f, V3 side) {
        double best = -1e9;
        for (int k = -1; k <= 1; k += 2) for (int j = -6; j <= 6; j++) {
            double d = j * 0.28, y = g.y(p.x + f.x * d + side.x * 0.15 * k, p.z + f.z * d + side.z * 0.15 * k);
            if (y - p.y <= STEP) best = Math.max(best, y - 0.62 * Math.abs(d));
        }
        // Nothing round it is low enough to stand on: it is not before a wall, it is IN the ground, driven there by a hard landing. Without this it found
        // no ground at all from then on and fell out of the world. It stands on what is above it.
        if (best < -1e8) { double y = g.y(p.x, p.z); if (y - p.y < 5) best = y; }
        return best;
    }

    private static final double[][] PROBES = {{-1.05, -3.55}, {0, -3.55}, {1.05, -3.55}, {-1.05, 3.5}, {0, 3.5}, {1.05, 3.5},
            {-1.2, -1.8}, {-1.2, 1.8}, {1.2, -1.8}, {1.2, 1.8}};

    private static void walls(State s, TankModel.Ground g, V3 f, V3 side) {
        for (int i = 0; i < PROBES.length; i++) {
            double lx = PROBES[i][0], lz = PROBES[i][1];
            V3 r = f.mul(-lz).add(side.mul(lx)), p = s.pos.add(r);
            if (g.y(p.x, p.z) - (s.pos.y + s.q.rot(new V3(lx, -CG, lz)).y) <= STEP) continue;
            V3 n = i < 3 ? f : i < 6 ? f.neg() : lx < 0 ? side.neg() : side;
            double w = s.omega.y, into = s.vel.add(new V3(w * r.z, 0, -w * r.x)).dot(n);
            if (into > 0) {
                s.vel = s.vel.sub(n.mul(Math.max(0, s.vel.dot(n))));
                s.omega = new V3(s.omega.x, s.omega.y * 0.95, s.omega.z);
            }
            s.pos = s.pos.sub(n.mul(0.006 + Math.max(0, into) * 0.0125));
        }
    }

    /** A point of the pod (metres above ground, behind the centre, launcher stowed) with the launcher as it is now, world. */
    public static V3 onPod(State s, double x, double y, double z) {
        double ce = Math.cos(s.el), se = Math.sin(s.el), dy = y - HINGE_Y, dz = z - HINGE_Z;
        double y1 = HINGE_Y + dy * ce - dz * se, z1 = HINGE_Z + dy * se + dz * ce - TABLE_Z;
        double ca = Math.cos(s.az), sa = Math.sin(s.az);
        return s.pos.add(s.q.rot(new V3(x * ca + z1 * sa, y1 - CG, -x * sa + z1 * ca + TABLE_Z)));
    }

    public static V3 podDir(State s) { return onPod(s, 0, POD_Y, POD_FRONT).sub(onPod(s, 0, POD_Y, POD_BACK)).norm(); }

    /** A rocket leaving shoves the truck back on its springs. */
    public static void kick(State s, double k) {
        V3 b = s.q.inv(podDir(s)), a = new V3(0, 2.6 - CG, 2.6).cross(b.mul(-k));
        s.omega = s.omega.add(new V3(a.x / IX, 0, a.z / IZ * 0.6));
        s.vel = s.vel.add(new V3(0, -k / MASS * 0.5, 0));
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
