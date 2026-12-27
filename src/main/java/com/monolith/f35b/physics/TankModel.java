package com.monolith.f35b.physics;

/**
 * A tank (T-90M) or a fighting vehicle (M2A3) on its running gear. Pure Java, no Minecraft: a rigid hull on twelve sprung road
 * wheels, driven and steered by forces at the tracks, with a stabilised turret on top.
 *
 * Axes as for the jets: +X right, +Y up, -Z forward; angles about +Y are positive to the LEFT.
 */
public final class TankModel {
    public interface Ground {
        double y(double x, double z);
        /** 1 = firm dry ground, 0.12 = blue ice. */
        default double grip(double x, double z) { return 1; }
        /** How far it gives way: part of the weight lost to rolling through it. */
        default double soft(double x, double z) { return 0; }
        /** Surface of the water in this column, below -1e8 when there is none. */
        default double water(double x, double z) { return -1e9; }
    }

    public static final double G = 9.81;
    /** Hull bottom may meet this much of a step; anything taller is a wall. */
    public static final double STEP = 1.35;

    /** Everything that makes one tracked vehicle different from another. Lengths in metres, heights above the ground, z behind the hull centre. */
    public static final class Spec {
        public double mass, ix, iy, iz, power, vMax, vRev, trackX, k, c, sag, grunt;
        /** Height of the centre of gravity above the ground when parked. */
        public double cg;
        public double[] wheelZ, gears;
        public double turretRate, gunRate, gunMin, gunMax;
        /** Turret axis, gun trunnion and muzzle. The gun lies in the turret's middle plane. */
        public double turretX, turretZ, gunY, gunZ, muzzleZ, reload;
        /** What a shot does to the hull (m/s, N m s) and to the barrel (metres, seconds back, seconds forward). */
        public double kick, rock, recoilLen, recoilBack, recoilOut;
        public V3 mg, eye, chase;
        /** Hit boxes relative to the centre of gravity; the turret one also to the turret axis. */
        public V3 hullLo, hullHi, turretLo, turretHi;
        public double top, toughness;
        /** The most one wheel can push, in weights of the vehicle: lower means it climbs a step softly instead of leaping. */
        public double push = 0.9;
        /** How far the gun may turn to either side of the bow. */
        public double yaw = Math.PI;
        /** Two barrels: how far each lies from the middle. */
        public double barrelX;
        /** On wheels: cannot turn on the spot, steers the other way when it backs up. */
        public boolean wheeled;
        /** How many times a hit is weakened: front, side, rear, roof; and the same for blast waves. */
        public double[] armour = {1, 1, 1, 1};
        public double blast = 1;
        double[][] probes;
        /** The whole hull can bow this far after the gun (hydropneumatic suspension), radians; 0 = ordinary springs. */
        public double hydro;
        /** Springs, inertia, gears and recoil worked out from weight and size, in the proportions of the T-90M. */
        Spec tracked(double front, double half, double punch) {
            k = mass * G / 12 / 0.15; c = 0.71 * 2 * Math.sqrt(mass / 12 * k); grunt = 8.6 * mass;
            ix = 0.35 * mass * front * front; iy = 0.42 * mass * front * front; iz = 0.46 * mass * half * half;
            gears = new double[]{2.0, 3.6, 5.0, 7.0, 9.7, 13.0, 17.0};
            for (int i = 0; i < gears.length; i++) gears[i] *= vMax * 3.6 / 60;
            kick = 20000 * punch / mass; rock = 70e3 * punch; recoilBack = 0.06; recoilOut = 0.75; push = 0.5;
            return done(front, half);
        }
        Spec done(double front, double half) {
            sag = mass * G / 12 / k;
            probes = new double[][]{{-half + 0.25, -front}, {0, -front}, {half - 0.25, -front}, {-half + 0.25, front + 0.05}, {0, front + 0.05}, {half - 0.25, front + 0.05},
                    {-half, -1.8}, {-half, 1.8}, {half, -1.8}, {half, 1.8}};
            return this;
        }
    }

    public static final Spec T90M = new Spec(), M2A3 = new Spec(), RASKOL = new Spec(), JAGDTIGER = new Spec(), FV4005 = new Spec(), SPRUT = new Spec(), PRIGOVOR = new Spec(), CENTURION = new Spec();
    static {
        Spec s = T90M;
        s.mass = 48000; s.ix = 200e3; s.iy = 240e3; s.iz = 78e3; s.cg = 0.95; s.trackX = 1.395; s.power = 607e3; s.vMax = 60 / 3.6; s.vRev = 12 / 3.6;
        s.wheelZ = new double[]{-2.17, -1.315, -0.46, 0.395, 1.25, 2.105}; s.k = 260e3; s.c = 46e3; s.grunt = 380e3;
        s.gears = new double[]{2.0, 3.6, 5.0, 7.0, 9.7, 13.0, 17.0};
        s.turretRate = Math.toRadians(40); s.gunRate = Math.toRadians(28); s.gunMin = Math.toRadians(-5); s.gunMax = Math.toRadians(14);
        s.turretZ = -0.20; s.gunY = 1.80; s.gunZ = -1.15; s.muzzleZ = -6.20; s.reload = 7.0;
        s.kick = 0.42; s.rock = 70e3; s.recoilLen = 0.34; s.recoilBack = 0.06; s.recoilOut = 0.75;
        s.mg = new V3(0.22, 1.82, -2.0); s.eye = new V3(-0.50, 2.44, -1.02); s.chase = new V3(0, 3.35, 0);
        s.hullLo = new V3(-1.86, -0.5, -3.45); s.hullHi = new V3(1.86, 0.45, 3.45); s.turretLo = new V3(-1.5, 0.45, -1.75); s.turretHi = new V3(1.5, 1.32, 2.4);
        s.top = 1.4; s.toughness = 900; s.done(3.45, 1.85);
        s = M2A3;
        s.mass = 30000; s.ix = 118e3; s.iy = 134e3; s.iz = 56e3; s.cg = 1.05; s.trackX = 1.34; s.power = 400e3; s.vMax = 61 / 3.6; s.vRev = 18 / 3.6;
        s.wheelZ = new double[]{-1.95, -1.17, -0.39, 0.39, 1.17, 1.95}; s.k = 165e3; s.c = 31e3; s.grunt = 230e3;
        s.gears = new double[]{3.2, 6.2, 10.5, 17.2};
        s.turretRate = Math.toRadians(60); s.gunRate = Math.toRadians(60); s.gunMin = Math.toRadians(-9); s.gunMax = Math.toRadians(57);
        s.turretX = 0.16; s.turretZ = 0.15; s.gunY = 2.47; s.gunZ = -0.95; s.muzzleZ = -3.62; s.reload = 0.19;
        s.kick = 0.012; s.rock = 2.2e3; s.recoilLen = 0.10; s.recoilBack = 0.03; s.recoilOut = 0.12;
        s.mg = new V3(0.39, 2.50, -1.8); s.eye = new V3(0.62, 3.06, -0.95); s.chase = new V3(0.16, 4.0, 0.15);
        s.hullLo = new V3(-1.74, -0.6, -3.28); s.hullHi = new V3(1.74, 1.0, 3.30); s.turretLo = new V3(-1.5, 1.0, -1.45); s.turretHi = new V3(1.25, 1.90, 1.80);
        s.top = 2.0; s.toughness = 520; s.done(3.28, 1.72);
        s = RASKOL;
        s.mass = 62000; s.ix = 300e3; s.iy = 350e3; s.iz = 112e3; s.cg = 1.0; s.trackX = 1.47; s.power = 1100e3; s.vMax = 65 / 3.6; s.vRev = 25 / 3.6;
        s.wheelZ = new double[]{-2.45, -1.47, -0.49, 0.49, 1.47, 2.45}; s.k = 336e3; s.c = 60e3; s.grunt = 560e3;
        s.gears = new double[]{2.4, 4.4, 6.6, 9.2, 12.4, 15.6, 18.4};
        s.turretRate = Math.toRadians(38); s.gunRate = Math.toRadians(30); s.gunMin = Math.toRadians(-6); s.gunMax = Math.toRadians(18);
        s.turretZ = 0.10; s.gunY = 1.96; s.gunZ = -1.30; s.muzzleZ = -7.00; s.reload = 8.5;
        s.kick = 0.50; s.rock = 125e3; s.recoilLen = 0.42; s.recoilBack = 0.06; s.recoilOut = 0.85;
        s.mg = new V3(0.50, 2.86, -0.50); s.eye = new V3(-0.55, 2.72, -1.00); s.chase = new V3(0, 3.8, 0);
        s.hullLo = new V3(-1.98, -0.55, -3.80); s.hullHi = new V3(1.98, 0.50, 3.75); s.turretLo = new V3(-1.6, 0.50, -2.1); s.turretHi = new V3(1.6, 1.52, 2.6);
        s.top = 1.6; s.toughness = 2200; s.push = 0.3; s.armour = new double[]{2.8, 2.1, 1.0, 1.3}; s.blast = 1.8; s.done(3.78, 1.95);
        s = CENTURION;
        s.mass = 95000; s.ix = 560e3; s.iy = 660e3; s.iz = 215e3; s.cg = 1.1; s.trackX = 1.62; s.power = 1300e3; s.vMax = 45 / 3.6; s.vRev = 18 / 3.6;
        s.wheelZ = new double[]{-2.88, -1.728, -0.576, 0.576, 1.728, 2.88}; s.k = 515e3; s.c = 92e3; s.grunt = 850e3;
        s.gears = new double[]{1.8, 3.2, 4.8, 6.8, 9.2, 12.6};
        s.turretRate = Math.toRadians(30); s.gunRate = Math.toRadians(24); s.gunMin = Math.toRadians(-6); s.gunMax = Math.toRadians(18);
        s.turretZ = 0.15; s.gunY = 2.44; s.gunZ = -1.45; s.muzzleZ = -7.60; s.reload = 8;
        s.kick = 0.32; s.rock = 150e3; s.recoilLen = 0.45; s.recoilBack = 0.06; s.recoilOut = 0.40;
        s.mg = new V3(0.09, 3.43, -1.05); s.eye = new V3(-0.62, 3.22, -1.10); s.chase = new V3(0, 4.4, 0);
        s.hullLo = new V3(-2.20, -0.60, -4.30); s.hullHi = new V3(2.20, 0.62, 4.25); s.turretLo = new V3(-1.86, 0.62, -2.3); s.turretHi = new V3(1.86, 1.90, 2.7);
        s.top = 2.0; s.toughness = 3200; s.push = 0.3; s.armour = new double[]{3.4, 2.6, 1.7, 1.6}; s.blast = 2.4; s.done(4.24, 2.05);
        s = JAGDTIGER;
        s.mass = 75000; s.ix = 350e3; s.iy = 420e3; s.iz = 140e3; s.cg = 1.1; s.trackX = 1.39; s.power = 760e3; s.vMax = 38 / 3.6; s.vRev = 10 / 3.6;
        s.wheelZ = new double[]{-2.10, -1.26, -0.42, 0.42, 1.26, 2.10}; s.k = 409e3; s.c = 72e3; s.grunt = 560e3;
        s.gears = new double[]{1.4, 2.4, 3.8, 5.6, 7.8, 10.8};
        s.turretRate = Math.toRadians(14); s.gunRate = Math.toRadians(14); s.gunMin = Math.toRadians(-7); s.gunMax = Math.toRadians(15); s.yaw = Math.toRadians(10);
        s.turretZ = -1.05; s.gunY = 2.22; s.gunZ = -1.05; s.muzzleZ = -6.95; s.reload = 9;
        s.kick = 0.40; s.rock = 120e3; s.recoilLen = 0.50; s.recoilBack = 0.06; s.recoilOut = 1.0;
        s.mg = new V3(0.78, 1.55, -2.85); s.eye = new V3(-0.62, 3.12, -0.45); s.chase = new V3(0, 3.9, 0.6);
        s.hullLo = new V3(-1.80, -0.65, -3.75); s.hullHi = new V3(1.80, 0.75, 3.75); s.turretLo = new V3(-1.48, 0.75, -0.10); s.turretHi = new V3(1.48, 1.78, 3.05);
        s.top = 1.85; s.toughness = 2400; s.armour = new double[]{3.6, 1.1, 0.95, 0.95}; s.blast = 1.6; s.push = 0.3; s.done(3.72, 1.82);
        s = FV4005;
        s.mass = 50000; s.ix = 235e3; s.iy = 275e3; s.iz = 98e3; s.cg = 1.0; s.trackX = 1.33; s.power = 485e3; s.vMax = 40 / 3.6; s.vRev = 12 / 3.6;
        s.wheelZ = new double[]{-2.20, -1.32, -0.44, 0.44, 1.32, 2.20}; s.k = 273e3; s.c = 49e3; s.grunt = 390e3;
        s.gears = new double[]{1.8, 3.0, 4.6, 6.6, 9.0, 11.4};
        s.turretRate = Math.toRadians(15); s.gunRate = Math.toRadians(11); s.gunMin = Math.toRadians(-5); s.gunMax = Math.toRadians(15); s.yaw = Math.toRadians(90);
        s.turretZ = 0.15; s.gunY = 2.42; s.gunZ = -1.25; s.muzzleZ = -6.45; s.reload = 22;
        s.kick = 1.10; s.rock = 200e3; s.recoilLen = 0.75; s.recoilBack = 0.08; s.recoilOut = 1.8;
        s.mg = new V3(0.62, 2.42, -1.95); s.eye = new V3(-0.80, 3.95, -0.70); s.chase = new V3(0, 5.3, 0);
        s.hullLo = new V3(-1.70, -0.55, -3.70); s.hullHi = new V3(1.70, 0.60, 3.75); s.turretLo = new V3(-1.42, 0.60, -1.85); s.turretHi = new V3(1.42, 2.65, 2.35);
        s.top = 2.8; s.toughness = 700; s.armour = new double[]{0.70, 0.60, 0.50, 0.50}; s.blast = 0.7; s.push = 0.35; s.done(3.70, 1.70);
        s = PRIGOVOR;
        s.mass = 56000; s.ix = 270e3; s.iy = 320e3; s.iz = 104e3; s.cg = 0.98; s.trackX = 1.47; s.power = 1250e3; s.vMax = 72 / 3.6; s.vRev = 45 / 3.6;
        s.wheelZ = new double[]{-2.45, -1.47, -0.49, 0.49, 1.47, 2.45}; s.k = 304e3; s.c = 55e3; s.grunt = 560e3;
        s.gears = new double[]{2.6, 4.8, 7.4, 10.6, 14.2, 18.0, 20.5};
        s.turretRate = Math.toRadians(30); s.gunRate = Math.toRadians(24); s.gunMin = Math.toRadians(-6); s.gunMax = Math.toRadians(22); s.yaw = Math.toRadians(12);
        s.turretZ = 0.20; s.gunY = 2.34; s.gunZ = 0.20; s.muzzleZ = -7.30; s.reload = 5;
        s.kick = 0.75; s.rock = 130e3; s.recoilLen = 0.45; s.recoilBack = 0.05; s.recoilOut = 0.9;
        s.mg = new V3(0.40, 2.36, -1.6); s.eye = new V3(-0.46, 2.72, -0.42); s.chase = new V3(0, 3.8, 0.3);
        s.hullLo = new V3(-1.94, -0.52, -3.85); s.hullHi = new V3(1.94, 0.95, 3.82); s.turretLo = new V3(-0.55, 0.95, -1.2); s.turretHi = new V3(0.55, 1.72, 1.6);
        s.top = 1.75; s.toughness = 1900; s.armour = new double[]{4.0, 1.7, 0.9, 1.2}; s.blast = 1.7; s.push = 0.3; s.done(3.80, 1.92);
        s = SPRUT;
        s.mass = 18000; s.ix = 64e3; s.iy = 76e3; s.iz = 27e3; s.cg = 0.95; s.trackX = 1.28; s.power = 370e3; s.vMax = 70 / 3.6; s.vRev = 20 / 3.6;
        s.wheelZ = new double[]{-1.98, -1.188, -0.396, 0.396, 1.188, 1.98}; s.k = 98e3; s.c = 18e3; s.grunt = 150e3;
        s.gears = new double[]{3.0, 5.0, 7.5, 10.5, 14.0, 17.0, 20.0};
        s.turretRate = Math.toRadians(42); s.gunRate = Math.toRadians(30); s.gunMin = Math.toRadians(-5); s.gunMax = Math.toRadians(15);
        s.turretZ = 0.10; s.gunY = 2.02; s.gunZ = -1.00; s.muzzleZ = -6.15; s.reload = 7;
        s.kick = 0.90; s.rock = 58e3; s.recoilLen = 0.62; s.recoilBack = 0.07; s.recoilOut = 0.8;
        s.mg = new V3(0.36, 2.04, -1.85); s.eye = new V3(-0.55, 2.80, -0.95); s.chase = new V3(0, 3.5, 0);
        s.hullLo = new V3(-1.56, -0.50, -3.60); s.hullHi = new V3(1.56, 0.72, 3.55); s.turretLo = new V3(-1.35, 0.72, -1.60); s.turretHi = new V3(1.35, 1.52, 2.0);
        s.top = 1.6; s.toughness = 480; s.armour = new double[]{0.55, 0.50, 0.45, 0.50}; s.blast = 0.7; s.push = 0.45; s.done(3.55, 1.55);
    }

    public static final class State extends Rigid {
        public final Spec sp;
        public State() { this(T90M); }
        public State(Spec sp) { this.sp = sp; }
        public double turret, gun, turretRate, gunRate, recoil, recoilAge = 9;
        public double engine, rpm, shift;              // 0..1 start-up, 0..1 revs, seconds left in the shift
        /** Hydropneumatic suspension: nose down in radians, whole hull down in metres. */
        public double tilt, kneel;
        public int gear;                               // 0 = first
        public final double[] wheel = new double[12];  // travel from the parked position, + is up; left six first
        public double trackL, trackR, speedL, speedR, load, bump;
        /** Tracks that are off: 1 the left one, 2 the right one. */
        public int off;
        public double forwardSpeed() { return vel.dot(q.forward()); }
    }

    public static final class Input {
        public double drive, turn;                     // -1..1, turn + is left
        public boolean brake, engineOn, crouch;
        /** On a tow rope, out of gear. */
        public boolean free;
        /** Part of the top speed that can be reached: less than one when swimming. */
        public double limit = 1;
        public V3 aim;                                 // where the gunner wants the shell to go, world; null = hold
    }

    public static void step(State s, Input c, double dt, Ground g) {
        s.engine = c.engineOn ? Math.min(1, s.engine + dt / 2.2) : Math.max(0, s.engine - dt / 0.8);
        boolean run = s.engine >= 1;
        double drive = run ? c.drive : 0, turn = run ? c.turn : 0;
        Tyres odd = s.odd();
        int live = s.sp.wheeled || s.off == 0 ? 2 : 2 - Integer.bitCount(s.off & 3);
        if (live == 1) {                                                    // one side pulls: forwards swings the nose to the dead side, backwards away from it, and no pedal changes that
            double u = clamp(drive + ((s.off & 1) != 0 ? turn : -turn), -1, 1);
            drive = u; turn = u * ((s.off & 1) != 0 ? 0.8 : -0.8);
        } else if (live == 0) drive = turn = 0;

        V3 up = s.q.up(), fwd = s.q.forward();
        V3 f = new V3(fwd.x, 0, fwd.z).norm(), side = new V3(-f.z, 0, f.x);
        V3 force = new V3(0, -s.sp.mass * G, 0), torque = V3.ZERO;           // torque in body axes
        double load = 0, mu = 0, soft = 0, stand = clamp((up.y - 0.1) / 0.3, 0, 1);      // tracks only carry what is above them

        // ---------------------------------------------------------------- suspension
        for (int i = 0; i < 12; i++) {
            double sx = i < 6 ? -s.sp.trackX : s.sp.trackX, wz = s.sp.wheelZ[i % 6];
            V3 r = new V3(sx, -s.sp.cg, wz), rw = s.q.rot(r), p = s.pos.add(rw);
            double travel = trackGround(g, p, f, side) - p.y;           // + pushes the wheel up into the hull
            if (odd != null) travel -= odd.sink(i, (i < 6 ? s.trackL : s.trackR) / 0.55, s.vel.len());
            double comp = travel + s.sp.sag - (s.sp.hydro > 0 ? s.kneel - wz * s.tilt : 0);
            s.wheel[i] = clamp(travel, -s.sp.sag - (s.sp.hydro > 0 ? 0.24 : 0), s.sp.hydro > 0 ? 0.42 : 0.26);
            if (comp <= 0) continue;
            V3 vp = s.vel.add(s.q.rot(s.omega.cross(r)));
            double fn = s.sp.k * comp + Math.max(0, comp - 0.38) * s.sp.k * 5 - s.sp.c * vp.y;
            fn = clamp(fn, 0, s.sp.push * s.sp.mass * G) * stand;
            load += fn;
            double m1 = g.grip(p.x, p.z), s1 = g.soft(p.x, p.z);
            if (odd != null) { m1 = odd.hold(i, m1, s1); s1 = odd.drag(i, s1, s.vel.len()); }
            mu += fn * m1; soft += fn * s1;
            V3 fw = up.mul(fn);
            force = force.add(fw);
            torque = torque.add(r.cross(s.q.inv(fw)));
        }
        mu = load > 1 ? mu / load : 1; soft = load > 1 ? soft / load : 0;
        double press = Math.min(load, s.sp.mass * G * 1.6), grip = press * mu;
        s.load = load / (s.sp.mass * G);

        // ---------------------------------------------------------------- tracks
        double v = s.vel.dot(f), vs = s.vel.dot(side), w = s.omega.y;
        double speed = Math.abs(v);
        double wantW = turn * Math.min(0.62, 3.4 / Math.max(speed, 1e-3));
        if (s.sp.wheeled) wantW = turn * Math.signum(v) * Math.min(speed / 6.2, 4.2 / Math.max(speed, 1e-3)) + (odd == null ? 0 : odd.pull(v) * Math.min(1.5, speed / 6));
        double fx = 0;
        if (s.shift > 0) s.shift -= dt;
        boolean opposing = drive * v < -0.05 && speed > 0.4;
        if (drive != 0 && !opposing && !c.brake) {
            double top = Math.min(odd == null ? 1e9 : odd.most(), (drive > 0 ? s.sp.vMax : s.sp.vRev) * c.limit * (odd == null ? 1 : odd.top()));
            if (live == 1) top = Math.min(top, 1.7);
            double pull = Math.min(0.72 * grip, s.sp.power / Math.max(speed, 1.3)) * (s.shift > 0 ? 0.15 : 1);
            fx += drive * pull * clamp((top - speed) / 0.8, 0, 1) * Math.min(1, press / (s.sp.mass * G * 0.3));
        }
        double pivot = Math.abs(wantW) * s.sp.trackX * 0.8;                 // slow turns hinge on the braked inner track
        boolean pivoting = !s.sp.wheeled && drive == 0 && !c.brake && turn != 0 && speed < pivot + 0.5;
        if (pivoting) fx += clamp((pivot - v) * s.sp.mass / 0.4, -0.25 * grip, 0.25 * grip);
        double hold = c.brake ? 0.75 : opposing ? 0.6 : drive == 0 && !pivoting ? (c.free ? 0 : speed < 0.6 ? 0.7 : 0.09) : 0;
        fx -= clamp(v * s.sp.mass / 0.10, -hold * grip, hold * grip);
        fx -= clamp(v * s.sp.mass / 0.5, -1, 1) * press * (0.040 + soft + 0.05 * Math.abs(w) + (2 - live) * 0.13) + v * speed * 14;      // bare road wheels dig themselves in
        if (c.limit < 1) fx -= clamp((v - clamp(v, -s.sp.vRev * c.limit, s.sp.vMax * c.limit)) * s.sp.mass * 1.6, -5 * s.sp.mass, 5 * s.sp.mass);     // water brakes hard
        double fy = -clamp(vs * s.sp.mass / 0.08, -0.85 * grip, 0.85 * grip);
        // act along the slope, at ground level, so the hull squats, dives and leans by itself
        V3 along = fwd.mul(fx).add(s.q.right().mul(fy));
        force = force.add(along);
        torque = torque.add(new V3(0, -s.sp.cg, 0).cross(new V3(fy, 0, -fx)));
        double grab = Math.min(1, press / (s.sp.mass * G * 0.4)) * Math.min(1, mu * 1.25);
        torque = torque.add(new V3(0, clamp((wantW - w) * s.sp.iy / 0.14, -s.sp.grunt, s.sp.grunt) * grab, 0));

        // ---------------------------------------------------------------- rigid body
        s.vel = s.vel.add(force.mul(dt / s.sp.mass));
        if (hold >= 0.6 && speed < 0.15 && press > s.sp.mass * G * 0.4 && Math.abs(fwd.y) < 0.55 * mu)      // parked: static friction
            s.vel = new V3(0, s.vel.y, 0);
        V3 h = new V3(s.omega.x * s.sp.ix, s.omega.y * s.sp.iy, s.omega.z * s.sp.iz);
        V3 t = torque.sub(s.omega.cross(h));
        s.omega = s.omega.add(new V3(t.x / s.sp.ix, t.y / s.sp.iy, t.z / s.sp.iz).mul(dt));
        s.omega = new V3(s.omega.x * (1 - 0.5 * dt * stand), s.omega.y * (1 - 0.4 * dt * (1 - stand)), s.omega.z * (1 - 0.8 * dt * stand)).clampLen(6);
        walls(s, g, f, side);
        s.pos = s.pos.add(s.vel.mul(dt));
        s.q = s.q.mul(Quat.fromOmega(s.omega, dt)).normalize();

        // ---------------------------------------------------------------- gearbox and tracks for eyes and ears
        v = s.vel.dot(f);
        speed = Math.abs(v);
        if (s.shift <= 0 && drive >= 0) {
            if (s.gear < s.sp.gears.length - 1 && speed > s.sp.gears[s.gear] * 0.93 && drive > 0) { s.gear++; s.shift = 0.28; }
            else if (s.gear > 0 && speed < s.sp.gears[s.gear - 1] * 0.62) s.gear--;
        }
        double wheelV = Math.max(speed, Math.abs(s.omega.y) * s.sp.trackX * 1.6);
        double rpm = s.engine < 1 ? 0.25 * s.engine : 0.30 + 0.70 * clamp(wheelV / s.sp.gears[s.gear], 0, 1);
        if (run && (drive != 0 || turn != 0)) rpm = Math.max(rpm, 0.55);
        s.rpm += (rpm - s.rpm) * Math.min(1, dt * 5);
        s.speedL = v + s.omega.y * -s.sp.trackX;                            // turning left: the left track is slower
        s.speedR = v + s.omega.y * s.sp.trackX;
        s.trackL += s.speedL * dt;
        s.trackR += s.speedR * dt;

        turret(s, c, dt);
        s.recoilAge += dt;
        s.recoil = s.recoilAge < s.sp.recoilBack ? s.recoilAge / s.sp.recoilBack : Math.max(0, 1 - smooth((s.recoilAge - s.sp.recoilBack * 1.6) / s.sp.recoilOut));
    }

    /**
     * What the track feels: the highest ground under the link, with every step turned into a ramp,
     * because a track hangs in a slope from the idler and lays itself over an edge.
     */
    private static double trackGround(Ground g, V3 p, V3 f, V3 side) {
        double best = -1e9;
        for (int k = -1; k <= 1; k += 2) for (int j = -4; j <= 4; j++) {
            double d = j * 0.3, x = p.x + f.x * d + side.x * 0.24 * k, z = p.z + f.z * d + side.z * 0.24 * k;
            double y = g.y(x, z);
            if (y - p.y > STEP) continue;                               // a wall is not something to stand on
            best = Math.max(best, y - 0.85 * Math.abs(d));
        }
        // Nothing round it is low enough to stand on: it is not before a wall, it is IN the ground, driven there by a hard landing. Without this it found
        // no ground at all from then on and fell out of the world. It stands on what is above it.
        if (best < -1e8) { double y = g.y(p.x, p.z); if (y - p.y < 5) best = y; }
        return best;
    }

    private static void walls(State s, Ground g, V3 f, V3 side) {
        s.bump = 0;
        for (int i = 0; i < s.sp.probes.length; i++) {
            double lx = s.sp.probes[i][0], lz = s.sp.probes[i][1];
            V3 r = f.mul(-lz).add(side.mul(lx)), p = s.pos.add(r);
            double foot = s.pos.y + s.q.rot(new V3(lx, -s.sp.cg, lz)).y;
            if (g.y(p.x, p.z) - foot <= STEP) continue;
            V3 n = i < 3 ? f : i < 6 ? f.neg() : lx < 0 ? side.neg() : side;
            double yaw = s.omega.y;                                     // world velocity of that corner
            V3 vp = s.vel.add(new V3(yaw * r.z, 0, -yaw * r.x));
            double into = vp.dot(n);
            if (into > 0) {
                s.bump = Math.max(s.bump, into);
                s.vel = s.vel.sub(n.mul(Math.max(0, s.vel.dot(n))));
                s.omega = new V3(s.omega.x, s.omega.y * 0.97, s.omega.z);       // scrape round, do not lock up
            }
            s.pos = s.pos.sub(n.mul(0.006 + Math.max(0, into) * 0.0125));
        }
    }

    private static void turret(State s, Input c, double dt) {
        double wantT = 0, wantG = 0;
        if (c.aim != null && c.aim.lenSq() > 1e-6) {
            V3 a = s.q.inv(c.aim.norm());
            double yaw = Math.atan2(-a.x, -a.z), el = Math.atan2(a.y, Math.hypot(a.x, a.z));
            double low = Math.abs(wrap(s.turret)) > 2.2 ? 0 : s.sp.gunMin;  // do not dig into the engine deck
            double dT = s.sp.yaw < Math.PI ? clamp(yaw, -s.sp.yaw, s.sp.yaw) - s.turret : wrap(yaw - s.turret), dG = clamp(el, low, s.sp.gunMax) - s.gun;
            // feed the hull's own turning forward: that is what a stabiliser does
            wantT = clamp(dT * 12 - s.omega.y, -s.sp.turretRate, s.sp.turretRate);
            double pitchRate = s.omega.x * Math.cos(s.turret) - s.omega.z * Math.sin(s.turret);
            wantG = clamp(dG * 14 - pitchRate, -s.sp.gunRate, s.sp.gunRate);
            if (s.sp.hydro > 0) {                                       // the hull helps where the gun ends
                double off = el - clamp(el, s.sp.gunMin + 0.005, s.sp.gunMax - 0.005), along = Math.cos(s.turret), bow = 0;
                boolean still = Math.abs(s.forwardSpeed()) < 1.5 && c.drive == 0 && s.engine > 0.9;
                if (still && Math.abs(along) > 0.3 && off != 0) bow = clamp(-off * along * 5, -0.14, 0.14);
                else if (!still || (s.tilt * along > 0 ? el > s.sp.gunMin + 0.03 : el < s.sp.gunMax - 0.03)) bow = clamp(-s.tilt * 4, -0.12, 0.12);
                s.tilt = clamp(s.tilt + bow * dt, -s.sp.hydro, s.sp.hydro);
            }
        } else if (s.sp.hydro > 0) s.tilt -= clamp(s.tilt, -0.12 * dt, 0.12 * dt);
        if (s.sp.hydro > 0) { double low = c.crouch && Math.abs(s.forwardSpeed()) < 5 ? 0.17 : 0; s.kneel += clamp(low - s.kneel, -0.16 * dt, 0.16 * dt); }
        s.turretRate += clamp(wantT - s.turretRate, -4.0 * dt, 4.0 * dt);
        s.gunRate += clamp(wantG - s.gunRate, -12 * dt, 12 * dt);
        s.turret = wrap(s.turret + s.turretRate * dt);
        if (s.sp.yaw < Math.PI) s.turret = clamp(s.turret, -s.sp.yaw, s.sp.yaw);
        s.gun = clamp(s.gun + s.gunRate * dt, s.sp.gunMin, s.sp.gunMax);
    }

    /** Unit vector along the bore, world. */
    public static V3 bore(State s) { return s.q.rot(boreLocal(s)); }

    private static V3 boreLocal(State s) {
        double cg = Math.cos(s.gun);
        return new V3(-Math.sin(s.turret) * cg, Math.sin(s.gun), -Math.cos(s.turret) * cg);
    }

    /** A point given in the turret's own frame (metres above ground, relative to the hull centre), in the world. */
    public static V3 onTurret(State s, V3 p) {
        double c = Math.cos(s.turret), n = Math.sin(s.turret), x = p.x - s.sp.turretX, z = p.z - s.sp.turretZ;
        return s.pos.add(s.q.rot(new V3(x * c + z * n + s.sp.turretX, p.y - s.sp.cg, -x * n + z * c + s.sp.turretZ)));
    }

    public static V3 muzzle(State s) {
        double l = s.sp.gunZ - s.sp.muzzleZ;
        return onTurret(s, new V3(s.sp.turretX, s.sp.gunY + Math.sin(s.gun) * l, s.sp.gunZ - Math.cos(s.gun) * l));
    }

    /** The same for the barrel that lies x to the right of the middle. */
    public static V3 muzzle(State s, double x) {
        double l = s.sp.gunZ - s.sp.muzzleZ;
        return onTurret(s, new V3(s.sp.turretX + x, s.sp.gunY + Math.sin(s.gun) * l, s.sp.gunZ - Math.cos(s.gun) * l));
    }

    /** BTR-4: eight wheels, fast on a road, a skin that stops bullets and splinters. */
    public static final Spec BTR4 = new Spec();
    static {
        Spec s = BTR4;
        s.trackX = 1.17; s.wheelZ = new double[]{-2.55, -1.56, -0.57, 0.42, 1.41, 2.40}; s.mass = 21900; s.cg = 1.25; s.power = 430000; s.vMax = 105 / 3.6; s.vRev = 28 / 3.6; s.wheeled = true;
        s.turretRate = Math.toRadians(75); s.gunRate = Math.toRadians(60); s.gunMin = Math.toRadians(-10); s.gunMax = Math.toRadians(52);
        s.turretZ = -0.15; s.gunY = 2.62; s.gunZ = -0.35; s.muzzleZ = -3.55; s.reload = 0.20; s.recoilLen = 0.12;
        s.mg = new V3(0.13, 2.60, -1.25); s.eye = new V3(0.22, 3.25, -0.60); s.chase = new V3(0, 3.75, -0.15);
        s.hullLo = new V3(-1.43, -0.5, -3.96); s.hullHi = new V3(1.43, 0.95, 3.90); s.turretLo = new V3(-0.85, 0.95, -1.0); s.turretHi = new V3(1.0, 1.60, 1.0);
        s.armour = new double[]{0.45, 0.4, 0.35, 0.4}; s.blast = 0.55; s.toughness = 480; s.top = 1.9; s.tracked(3.96, 1.43, 0.03);
    }

    /** The gun goes off: the barrel runs back and the hull rocks on its springs. */
    public static void fire(State s) {
        V3 b = boreLocal(s);
        s.recoilAge = 0;
        s.vel = s.vel.sub(s.q.rot(b).mul(s.sp.kick));
        V3 arm = new V3(0, s.sp.gunY - s.sp.cg, 0);
        V3 k = arm.cross(b.mul(-s.sp.rock));
        s.omega = s.omega.add(new V3(k.x / s.sp.ix, 0, k.z / s.sp.iz * 0.6));
    }

    static double wrap(double a) { return a - 2 * Math.PI * Math.floor((a + Math.PI) / (2 * Math.PI)); }
    private static double smooth(double t) { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); }
    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
