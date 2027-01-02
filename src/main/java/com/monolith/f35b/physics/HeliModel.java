package com.monolith.f35b.physics;

/**
 * A helicopter, for example the Ka-52: a rigid ten-tonne body hanging from two counter-rotating rotors. Because the rotors cancel each
 * other's torque it can point its nose anywhere while moving in any other direction, which is what
 * the pilot aid below exploits. A machine with a tail rotor does the same more slowly, and starts to spin when it loses it. Pure Java. Axes: +X right, +Y up, -Z nose; angles about +Y are to the LEFT.
 */
public final class HeliModel {
    public interface World {
        double ground(double x, double z);
        boolean solid(double x, double y, double z);
    }

    public static final double G = 9.81;
    private static final double LIFT = 1.8, CGD = 24e3;

    /** Everything that makes one helicopter different from another. Points: metres above the ground, from the mast, on the wheels. */
    public static final class Spec {
        public final String id;
        /** Kilograms, and kilogram metres squared about the three axes. */
        public double mass = 9800, ix = 48e3, iy = 46e3, iz = 13e3;
        /** Centre of gravity above the ground when parked, rotor radius, heights of the lower and the upper rotor (the same one if there is only one). */
        public double cg = 1.95, r = 7.25, low = 3.86, top = 4.72;
        public int blades = 3;
        /** Two rotors one above the other; a single one that turns clockwise seen from above. */
        public boolean coax, clockwise, retracts = true;
        public double vFwd = 80, vBack = 16, vSide = 24, climb = 11, sink = 8, accel = 4.0, agile = 1, yawRate = 1.35, drag = 1;
        /** A propeller behind that pushes: metres per second squared, 0 without one. It flies level where others have to lean. */
        public double push;
        /** Single wheel, left, right. */
        V3[] wheels, hull;
        final double[] load = new double[3];
        /** Hub of the tail rotor, or null, and how much faster than the main one it turns. */
        public V3 tail; public double tailGear = 5;

        // what it fights with; kinds are those of ShellEntity
        public String[] names; public int[] kinds, max, crate;
        public int gunEvery = 2; public double gunSpread = 0.0035, barrel;
        /** Reach of the gun and of the pylons, radians: sideways, down, up. */
        public double[] gunArc = {0.17, 0.64, 0.17}, podArc = {0.06, 0.38, 0.09};
        public V3 gun, eye, sight, exit = new V3(-2.1, 0, -2.2);
        /** Launch points, used from the last to the first: odd ones on the left. */
        public V3[] rockets, missiles;
        /** Seats behind the pilot's: the first belongs to the second crew member. */
        public V3[] seats = {};
        public int troops;
        /** Where the ramp at the back touches the ground, 0 for machines with doors in the side; how far it turns, radians. */
        public double ramp, turn = 0.72;
        /** Doors in the side that slide back by so many metres, and where the men get out, from the mast. open: there are no doors to shut. */
        public double slide, side = -1.33; public boolean open;
        /** Two rotors one behind the other: metres from the middle to each hub. */
        public double tandem;
        /** Carries water for fires instead of weapons: the first magazine is the tank, in per cent. */
        public boolean water;
        /** Something to open for those in the cabin. */
        public boolean doors() { return troops > 0 || slide > 0 || ramp > 0; }
        /** Hull for hits: half width, then bottom, top, nose, tail from the centre of gravity. */
        public double[] box;
        /** Share of the usual damage that gets through, share of the usual range at which radars see it, flare salvoes. */
        public double soft = 1, radar = 1; public int flares = 8;
        public boolean longbow, bays;
        public double camera = 17, loud = 1, tone = 1;

        Spec(String id) { this.id = id; }

        Spec wheels(V3 one, double x, double z) {
            wheels = new V3[]{new V3(one.x, -cg, one.z), new V3(-x, -cg, z), new V3(x, -cg, z)};
            load[0] = Math.abs(z) / Math.abs(one.z - z); load[1] = load[2] = (1 - load[0]) / 2;
            return this;
        }
        Spec hull(double... p) {
            hull = new V3[p.length / 3];
            for (int i = 0; i < hull.length; i++) hull[i] = new V3(p[i * 3], p[i * 3 + 1] - cg, p[i * 3 + 2]);
            return this;
        }
    }

    public static final Spec KA52 = new Spec("ka52"), MI24 = new Spec("mi24"), AH64 = new Spec("ah64"), RAH66 = new Spec("rah66"), EC665 = new Spec("ec665"), GROM = new Spec("grom"), MI26 = new Spec("mi26");
    /** The bonus three and the second hundred's; registered by name. */
    public static final Spec[] BONUS;
    public static java.util.List<Spec> all() { var l = new java.util.ArrayList<>(java.util.List.of(KA52, MI24, AH64, RAH66)); l.addAll(java.util.Arrays.asList(BONUS)); return l; }
    static { Spec[] more = HeliMore.all(); BONUS = new Spec[3 + more.length]; BONUS[0] = EC665; BONUS[1] = GROM; BONUS[2] = MI26; System.arraycopy(more, 0, BONUS, 3, more.length); }
    static {
        Spec k = KA52;
        k.coax = true;
        k.wheels(new V3(0, 0, -3.45), 1.27, 0.5).hull(0, 1.45, -5.2, 0, 0.8, -3, 0, 0.8, 0.8, 0, 2.05, 7.6, 0, 3.95, 7.6, -3.3, 1.95, 0.6, 3.3, 1.95, 0.6, 0, 3.15, -2);
        k.names = new String[]{"gun30", "s8", "vikhr"}; k.kinds = new int[]{3, 4, 5}; k.max = new int[]{460, 40, 12}; k.crate = new int[]{120, 10, 3};
        k.gun = new V3(1.12, 1.22, -3.65); k.eye = new V3(-0.42, 2.72, -2.12); k.sight = new V3(0, 0.74, -4.42);
        k.rockets = pair(new V3(1.62, 1.40, -0.9)); k.missiles = pair(new V3(2.62, 1.40, -0.9));
        k.box = new double[]{1.25, -1.15, 1.3, -5.3, 7.6};
        k.seats = new V3[]{new V3(0.42, 2.72, -2.12)};

        k = MI24;                                          // heavy, fast in a straight line, slow to turn, armoured, eight men in the back
        k.mass = 11200; k.ix = 92e3; k.iy = 88e3; k.iz = 17e3; k.cg = 1.75; k.r = 8.65; k.low = k.top = 4.08; k.blades = 5; k.clockwise = true;
        k.vFwd = 93; k.vSide = 18; k.vBack = 13; k.climb = 12.5; k.accel = 3.7; k.agile = 0.82; k.yawRate = 1.05;
        k.wheels(new V3(0, 0, -3.65), 1.5, 1.5).hull(0, 1.2, -6.3, 0, 0.66, -4.2, 0, 0.62, 0.5, 0, 1.4, 9.5, 0, 4.3, 10.4, -3.1, 1.2, 0.5, 3.1, 1.2, 0.5, 0, 2.9, -3.3);
        k.tail = new V3(-0.46, 4.10, 9.9); k.tailGear = 4.6;
        k.names = new String[]{"gun23", "s8", "shturm"}; k.kinds = new int[]{3, 4, 5}; k.max = new int[]{470, 80, 8}; k.crate = new int[]{150, 20, 2};
        k.gunEvery = 1; k.gunSpread = 0.0065; k.barrel = 1.3; k.gunArc = new double[]{1.05, 0.72, 0.26}; k.podArc = new double[]{0.05, 0.40, 0.09};
        k.gun = new V3(0, 0.62, -5.5); k.eye = new V3(0, 2.63, -3.48); k.sight = new V3(0.40, 0.72, -5.0);
        k.rockets = pair(new V3(1.50, 1.20, -0.5), new V3(2.22, 1.00, -0.5)); k.missiles = pair(new V3(3.13, 1.0, -0.4));
        k.seats = new V3[]{new V3(0, 2.12, -4.80), new V3(-0.42, 1.98, 0), new V3(0.42, 1.98, 0), new V3(-0.42, 1.98, -0.68), new V3(0.42, 1.98, -0.68),
                new V3(-0.42, 1.98, -1.36), new V3(0.42, 1.98, -1.36), new V3(-0.42, 1.98, -2.0), new V3(0.42, 1.98, -2.0)};
        k.troops = 8; k.box = new double[]{1.15, -1.15, 1.75, -6.4, 9.6}; k.soft = 0.62; k.flares = 10; k.camera = 20; k.tone = 0.86; k.exit = new V3(-2.3, 0, -3.4);

        k = AH64;                                          // sees everything, looks with the gun, forgets the missile once it has left
        k.mass = 8000; k.ix = 46e3; k.iy = 44e3; k.iz = 11e3; k.cg = 1.65; k.r = 7.32; k.low = k.top = 3.92; k.blades = 4; k.retracts = false;
        k.vFwd = 81; k.vSide = 25; k.climb = 12.7; k.accel = 4.1; k.agile = 1.1; k.yawRate = 1.6;
        k.wheels(new V3(0, 0, 8.95), 1.02, -1.2).hull(0, 1.3, -4.9, 0, 0.88, -3.4, 0, 0.82, 0.8, 0, 1.55, 9, 0, 3.7, 9.2, -2.6, 1.5, 0.1, 2.6, 1.5, 0.1, 0, 3, -1.7);
        k.tail = new V3(-0.5, 3.24, 8.83); k.tailGear = 4.9;
        k.names = new String[]{"gun30", "hydra", "hellfire"}; k.kinds = new int[]{3, 4, 19}; k.max = new int[]{600, 38, 8}; k.crate = new int[]{150, 10, 2};
        k.gunSpread = 0.0030; k.barrel = 1.3; k.gunArc = new double[]{1.50, 1.05, 0.19}; k.podArc = new double[]{0.05, 0.40, 0.09};
        k.gun = new V3(0, 0.58, -3.05); k.eye = new V3(0, 2.78, -1.86); k.sight = new V3(0, 1.32, -5.15);
        k.rockets = pair(new V3(1.42, 1.16, -0.8)); k.missiles = pair(new V3(2.07, 1.22, -0.8), new V3(2.41, 1.22, -0.8), new V3(2.07, 0.94, -0.8), new V3(2.41, 0.94, -0.8));
        k.seats = new V3[]{new V3(0, 2.28, -2.98)}; k.box = new double[]{1.05, -1.0, 1.5, -5.0, 9.4}; k.soft = 0.80; k.flares = 9; k.longbow = true; k.exit = new V3(-1.9, 0, -2.2);

        k = RAH66;                                         // hard to see, nimble, everything behind doors, thin skin
        k.mass = 4700; k.ix = 21e3; k.iy = 20e3; k.iz = 5.4e3; k.cg = 1.55; k.r = 5.95; k.low = k.top = 3.52; k.blades = 5;
        k.vFwd = 90; k.vSide = 33; k.vBack = 24; k.climb = 14; k.accel = 5.2; k.agile = 1.5; k.yawRate = 2.5; k.drag = 0.5;
        k.wheels(new V3(0, 0, 6.15), 1.12, -0.95).hull(0, 1.2, -4.9, 0, 0.8, -3, 0, 0.76, 0.6, 0, 1.4, 7.3, 0, 3.6, 8.1, -1.1, 1.5, 0.3, 1.1, 1.5, 0.3, 0, 2.9, -1.4);
        k.tail = new V3(0, 2.36, 7.15); k.tailGear = 9;
        k.names = new String[]{"gun20", "stinger", "hellfire"}; k.kinds = new int[]{3, 10, 19}; k.max = new int[]{500, 4, 4}; k.crate = new int[]{150, 2, 2};
        k.gunEvery = 1; k.gunSpread = 0.0045; k.barrel = 1.5; k.gunArc = new double[]{2.09, 0.79, 0.26}; k.podArc = new double[]{0.30, 0.45, 0.35};
        k.gun = new V3(0, 0.80, -3.9); k.eye = new V3(0, 2.18, -2.68); k.sight = new V3(0, 1.67, -4.60);
        k.rockets = pair(new V3(1.78, 1.43, -0.7), new V3(1.78, 1.32, -0.7)); k.missiles = pair(new V3(1.29, 1.33, -0.75), new V3(1.57, 1.33, -0.75));
        k.seats = new V3[]{new V3(0, 2.64, -1.44)}; k.box = new double[]{1.0, -0.8, 1.5, -5.0, 8.2}; k.soft = 1.15; k.flares = 8; k.radar = 0.35; k.bays = true;
        k.camera = 14; k.loud = 0.55; k.tone = 1.2; k.exit = new V3(-1.9, 0, -2.6);

        k = EC665;                                         // Tiger HAD: rigid rotor, turns and loops like a gnat, the gun looks almost behind
        k.mass = 6100; k.ix = 33e3; k.iy = 31e3; k.iz = 7.2e3; k.cg = 1.60; k.r = 6.5; k.low = k.top = 3.86; k.blades = 4; k.clockwise = true; k.retracts = false;
        k.vFwd = 82; k.vSide = 30; k.vBack = 20; k.climb = 13.5; k.accel = 4.9; k.agile = 1.45; k.yawRate = 2.1; k.drag = 0.85;
        k.wheels(new V3(0, 0, 8.31), 1.10, -1.20).hull(0, 1.25, -5.4, 0, 0.82, -3.4, 0, 0.80, 0.8, 0, 1.5, 7.4, 0, 3.8, 8.9, -2.4, 1.5, 0.1, 2.4, 1.5, 0.1, 0, 3, -1.6);
        k.tail = new V3(0.44, 3.02, 8.30); k.tailGear = 8;
        k.names = new String[]{"gun30", "s68", "spike"}; k.kinds = new int[]{3, 4, 19}; k.max = new int[]{450, 52, 8}; k.crate = new int[]{150, 13, 2};
        k.gunSpread = 0.0026; k.barrel = 1.3; k.gunArc = new double[]{1.57, 0.60, 0.45}; k.podArc = new double[]{0.05, 0.40, 0.09};
        k.gun = new V3(0, 0.62, -3.4); k.eye = new V3(0, 2.33, -2.72); k.sight = new V3(0, 3.36, -1.42);
        k.rockets = pair(new V3(1.20, 1.10, -0.8)); k.missiles = pair(new V3(1.82, 1.10, -0.8), new V3(2.14, 1.10, -0.8), new V3(1.82, 0.82, -0.8), new V3(2.14, 0.82, -0.8));
        k.seats = new V3[]{new V3(0, 2.80, -1.55)}; k.box = new double[]{1.05, -0.9, 1.5, -5.3, 9.0}; k.soft = 0.85; k.flares = 10; k.longbow = true; k.camera = 15; k.tone = 1.1; k.exit = new V3(-1.9, 0, -2.6);

        k = GROM;                                          // "Grom-50" of the arsenal: two rotors, a propeller behind them, armour from a tank
        k.mass = 9400; k.ix = 60e3; k.iy = 58e3; k.iz = 12e3; k.cg = 1.75; k.r = 6.7; k.low = 3.62; k.top = 4.66; k.blades = 4; k.coax = true;
        k.push = 7.0; k.vFwd = 128; k.vBack = 22; k.vSide = 30; k.climb = 19; k.accel = 6.4; k.agile = 1.4; k.yawRate = 1.9; k.drag = 0.45;
        k.wheels(new V3(0, 0, -3.35), 1.05, 1.25).hull(0, 1.2, -5.0, 0, 0.66, -3, 0, 0.64, 0.8, 0, 1.4, 8.4, 0, 3.9, 8.2, -2.8, 1.2, 0.4, 2.8, 1.2, 0.4, 0, 2.95, -1.8);
        k.names = new String[]{"smerch30", "igla_v", "vikhr"}; k.kinds = new int[]{26, 10, 19}; k.max = new int[]{1500, 8, 8}; k.crate = new int[]{300, 2, 2};
        k.gunEvery = 1; k.gunSpread = 0.0042; k.barrel = 1.5; k.gunArc = new double[]{1.75, 0.95, 0.35}; k.podArc = new double[]{0.30, 0.45, 0.35};
        k.gun = new V3(0, 0.66, -3.85); k.eye = new V3(0, 2.68, -1.52); k.sight = new V3(0, 1.12, -5.0);
        k.rockets = pair(new V3(1.50, 1.0, -0.6), new V3(1.50, 0.8, -0.6)); k.missiles = pair(new V3(2.15, 1.0, -0.9), new V3(2.45, 1.0, -0.9), new V3(2.15, 0.74, -0.9), new V3(2.45, 0.74, -0.9));
        k.seats = new V3[]{new V3(0, 2.32, -2.70)}; k.box = new double[]{1.15, -1.1, 1.6, -5.1, 9.2}; k.soft = 0.42; k.flares = 16; k.radar = 0.45; k.longbow = true; k.camera = 17; k.tone = 1.05; k.exit = new V3(-2.1, 0, -2.6);

        k = MI26;                                          // lifts a tank on the hook, a car or thirty men inside; turns like a house
        k.mass = 40000; k.ix = 1.45e6; k.iy = 1.40e6; k.iz = 2.3e5; k.cg = 2.60; k.r = 16; k.low = k.top = 7.62; k.blades = 8; k.clockwise = true; k.retracts = false;
        k.vFwd = 80; k.vSide = 15; k.vBack = 11; k.climb = 9.5; k.sink = 6.5; k.accel = 2.6; k.agile = 0.50; k.yawRate = 0.72;
        k.wheels(new V3(0, 0, -6.55), 3.42, 2.0).hull(0, 1.6, -10.5, 0, 0.55, -8, 0, 0.5, 4, 0, 3.0, 17, 0, 5.0, 23.5, -3.6, 1.2, 0, 3.6, 1.2, 0, 0, 6.6, -2, 0, 8.6, 23.2);
        k.tail = new V3(0.80, 7.55, 23.0); k.tailGear = 4.2;
        k.names = new String[]{"gun23", "s8", "igla_v"}; k.kinds = new int[]{3, 4, 10}; k.max = new int[]{900, 80, 4}; k.crate = new int[]{200, 20, 1};
        k.gunEvery = 1; k.gunSpread = 0.0060; k.barrel = 1.1; k.gunArc = new double[]{2.60, 1.05, 0.10}; k.podArc = new double[]{0.30, 0.45, 0.35};
        k.gun = new V3(0, 0.42, -4.5); k.eye = new V3(-0.66, 3.80, -8.72); k.sight = new V3(0, 0.78, -9.75);
        k.rockets = pair(new V3(2.25, 1.08, -2.7), new V3(3.05, 1.08, -2.7)); k.missiles = pair(new V3(3.28, 1.42, -2.9), new V3(3.56, 1.42, -2.9));
        k.seats = new V3[17]; k.seats[0] = new V3(0.66, 3.80, -8.72);
        for (int i = 0; i < 16; i++) k.seats[1 + i] = new V3(i % 2 == 0 ? -1.62 : 1.62, 2.02, 2.6 - (i / 2) * 0.95);
        k.troops = 8; k.ramp = 7.3; k.box = new double[]{1.9, -2.1, 4.6, -10.5, 24.0}; k.soft = 0.40; k.flares = 14; k.camera = 36; k.loud = 1.6; k.tone = 0.66; k.exit = new V3(-3.0, 0, -6.6);
    }
    /** Mirror every point: even index right, odd index left. */
    static V3[] pair(V3... p) {
        V3[] o = new V3[p.length * 2];
        for (int i = 0; i < p.length; i++) { o[i * 2] = p[i]; o[i * 2 + 1] = new V3(-p[i].x, p[i].y, p[i].z); }
        return o;
    }

    public static final class State extends Rigid {
        public Spec spec = KA52;
        /** The tail rotor is gone. */
        public boolean tailOut;
        public double engine, rotor, thrust, gear = 1, collective;
        public double hover, holdX, holdZ;             // altitude and place the autopilot keeps
        public boolean holdingY, holdingXZ, onGround = true, settled = true;
        public double tiltX, tiltZ;                    // rotor disc, for the eyes
        /** Damage taken in collisions so far; only grows. */
        public double crash;
        public double touchVs; public int touches;
        public final double[] strut = new double[3];
        public double heading() { V3 f = q.forward(); return Math.atan2(-f.x, -f.z); }
    }

    public static final class Input {
        public double fwd, side, up, yaw;              // -1..1: ahead, right, climb, left
        public boolean engineOn, manual, gearUp;
        public double heading;                         // where the nose should point in the assisted mode
    }

    public static void step(State s, Input c, double dt, World w) {
        Spec k = s.spec;
        final double MASS = k.mass, IX = k.ix, IY = k.iy, IZ = k.iz, CG = k.cg;
        s.engine = c.engineOn ? Math.min(1, s.engine + dt / 6) : Math.max(0, s.engine - dt / 2);
        V3 up = s.q.up();
        double ground = w.ground(s.pos.x, s.pos.z), agl = s.pos.y - CG - ground;

        // ------------------------------------------------------------- rotor speed, autorotation included
        double sink = -s.vel.sub(s.wind).dot(up);
        double drive = s.engine >= 1 ? 1 : 0.6 * s.engine * s.engine;
        double wind = s.engine < 1 && !s.onGround ? clamp((sink - 2) / 9, 0, 0.93) : 0;
        double want = Math.max(drive, wind);
        s.rotor += (want - s.rotor) * dt * (want > s.rotor ? (wind > drive ? 0.9 : 0.55) : 0.16 + 0.12 * Math.max(0, s.collective - 0.5));
        double power = s.rotor * s.rotor;

        // ------------------------------------------------------------- what the pilot wants
        double psi = s.heading(), cs = Math.cos(psi), sn = Math.sin(psi);
        V3 f = new V3(-sn, 0, -cs), r = new V3(cs, 0, -sn);
        double vf = s.vel.dot(f), vr = s.vel.dot(r);
        boolean lifting = c.up > 0 && s.rotor > 0.9;
        if (s.onGround && !lifting && s.engine < 1) s.settled = true;
        if (lifting) s.settled = false;
        else if (s.onGround && c.up <= 0 && s.vel.len() < 1.5) s.settled = true;

        double lift, shove = 0;                        // newtons along the mast; metres per second squared from the propeller behind
        V3 rate;                                       // wanted body rates
        if (c.manual) {
            s.holdingY = s.holdingXZ = false;
            s.collective = clamp(s.collective + c.up * dt * 0.55, 0, 1);
            lift = s.collective * LIFT * MASS * G;
            rate = new V3(-c.fwd * 1.5 * k.agile, c.yaw * 0.75 * k.yawRate, -c.side * 2.4 * k.agile);
            if (k.push > 0) shove = k.push * clamp((s.collective - 0.25) * 1.6, 0, 1) * clamp((k.vFwd * 1.15 - vf) / 25, 0, 1);
        } else {
            boolean hands = c.fwd != 0 || c.side != 0;
            double wantF = c.fwd > 0 ? k.vFwd * c.fwd : k.vBack * c.fwd, wantR = c.side * k.vSide;
            double dx = 0, dz = 0;
            if (hands || Math.hypot(s.vel.x, s.vel.z) > 2.5) s.holdingXZ = false;
            else if (!s.holdingXZ) { s.holdingXZ = true; s.holdX = s.pos.x + s.vel.x * 0.8; s.holdZ = s.pos.z + s.vel.z * 0.8; }
            if (s.holdingXZ) { dx = s.holdX - s.pos.x; dz = s.holdZ - s.pos.z; }
            double g = hands ? 0.45 : 0.75;
            double af = clamp((wantF - vf) * g, -6.0, k.accel) + (dx * f.x + dz * f.z) * 0.35 + k.drag * dragF(vf) / MASS;
            double ar = clamp((wantR - vr) * g, -7.5, 7.5) + (dx * r.x + dz * r.z) * 0.35 + k.drag * dragS(vr) / MASS;
            if (k.push > 0) { shove = clamp(af, -0.4 * k.push, k.push); af -= shove; }
            // in a fast turn the centripetal force has to come from somewhere: bank into it
            ar += clamp(-s.omega.y * vf, -7, 7) * 0.8;

            double wantV = c.up > 0 ? k.climb : c.up < 0 ? -Math.min(k.sink, Math.max(0.9, 0.55 * agl)) : 0;
            if (c.up != 0 || s.settled) s.holdingY = false;
            else if (!s.holdingY && Math.abs(s.vel.y) < 1.5) { s.holdingY = true; s.hover = s.pos.y + s.vel.y * 0.4; }
            if (s.engine < 0.2 && !s.onGround && c.up <= 0) {               // no engine: let the air drive the rotor, spend what it has stored just above the ground
                s.holdingY = false;
                wantV = agl > 13 ? -11.5 : -Math.max(1.0, 0.72 * agl + 0.4);
            }
            if (s.holdingY) wantV = clamp((s.hover - s.pos.y) * 1.1, -4, 4);
            double ay = clamp((wantV - s.vel.y) * 1.8, -6, 7);
            lift = s.settled ? 0.12 * MASS * G : MASS * (G + ay) / Math.max(0.5, up.y);

            double pitch = clamp(-Math.atan2(af, G + ay * 0.5), -0.44, 0.45), roll = clamp(-Math.atan2(ar, G + ay * 0.5), -0.75, 0.75);
            if (s.settled) pitch = roll = 0;
            double turn = clamp(wrap(c.heading - psi), -0.7, 0.7);
            if (c.yaw != 0) turn = c.yaw * 0.5;
            if (s.settled) turn = 0;
            Quat level = Quat.axisAngle(new V3(0, 1, 0), psi);
            Quat goal = level.mul(Quat.axisAngle(new V3(1, 0, 0), pitch)).mul(Quat.axisAngle(new V3(0, 0, 1), roll));
            V3 e = rotation(s.q.conj().mul(goal));
            double yr = clamp(turn * 3.2, -k.yawRate, k.yawRate);
            V3 yawBody = s.q.inv(new V3(0, yr, 0));
            rate = new V3(clamp(e.x * 2.6, -1.1, 1.1) + yawBody.x, yawBody.y, clamp(e.z * 3.0, -1.8, 1.8) + yawBody.z);
        }
        lift = clamp(lift, 0, LIFT * MASS * G) * power;
        s.thrust += (lift - s.thrust) * Math.min(1, dt * 7);
        if (!c.manual) s.collective = clamp(s.thrust / (LIFT * MASS * G), 0, 1);

        // ------------------------------------------------------------- forces
        V3 vb = s.q.inv(s.vel.sub(s.wind));
        V3 drag = new V3(-dragS(vb.x), -Math.signum(vb.y) * vb.y * vb.y * 0.61 * 14, dragF(-vb.z)).mul(k.drag);
        V3 force = new V3(0, -MASS * G, 0).add(up.mul(s.thrust)).add(s.q.rot(drag)).add(s.q.rot(new V3(0, 0, -shove * MASS * power)));
        double cyc = Math.min(1, power * 1.2) * (s.settled ? 0.35 : 1);
        V3 acc = new V3(clamp((rate.x - s.omega.x) * 5, -3.2, 3.2), clamp((rate.y - s.omega.y) * 5, -2.8, 2.8), clamp((rate.z - s.omega.z) * 6, -6, 6)).mul(cyc);
        if (k.tail != null && w.solid(s.pos.x + s.q.rot(at0(k, k.tail)).x, s.pos.y + s.q.rot(at0(k, k.tail)).y, s.pos.z + s.q.rot(at0(k, k.tail)).z)) s.crash += 1.5 * dt * s.rotor;
        if (s.tailOut) {                              // nothing holds the hull against the torque of the main rotor; speed helps the fin, a dead engine ends it
            double spin = (k.clockwise ? 3.4 : -3.4) * clamp(s.thrust / (MASS * G), 0, 1.6) * (s.engine > 0.2 ? 1 : 0.05) * (1 - clamp(Math.abs(vb.z) / 55, 0, 0.93));
            acc = new V3(acc.x, clamp((spin - s.omega.y) * 1.4, -3, 3) * Math.min(1, power * 1.2) * (s.onGround ? 0.3 : 1), acc.z);
        }
        double q = Math.abs(vb.z) / 60;                // the tail keeps it pointing where it flies
        if (c.manual) acc = acc.add(new V3(0, clamp(-vb.x * 0.012 * q, -0.5, 0.5), 0));
        if (cyc < 0.5) acc = acc.add(new V3(-s.omega.x * 0.6, -s.omega.y * 0.4 + (1 - s.rotor) * 0.0, -s.omega.z * 0.8));
        V3 torque = new V3(acc.x * IX, acc.y * IY, acc.z * IZ);
        s.tiltX += (clamp(rate.x - s.omega.x, -1, 1) * 0.10 - s.tiltX) * dt * 6;
        s.tiltZ += (clamp(rate.z - s.omega.z, -1, 1) * 0.10 - s.tiltZ) * dt * 6;

        // ------------------------------------------------------------- undercarriage
        s.gear = clamp(s.gear + (k.retracts && c.gearUp && !s.onGround && agl > 1.5 ? -dt / 3 : dt / 3), 0, 1);
        boolean touch = false;
        for (int i = 0; i < 3; i++) {
            s.strut[i] = 0;
            if (s.gear < 0.7) continue;
            V3 a = k.wheels[i], rw = s.q.rot(a), p = s.pos.add(rw);
            double load = k.load[i], hard = load * MASS * G / 0.10, soft = MASS / 9800, pen = w.ground(p.x, p.z) - p.y + 0.10;
            if (pen <= 0 || pen > 2.5) continue;
            touch = true;
            s.strut[i] = pen;
            V3 v = s.vel.add(s.q.rot(s.omega.cross(a)));
            double fn = clamp(hard * pen * (1 + pen * 2) - CGD * soft * (i == 0 ? 0.4 : 1) * v.y, 0, 260e3), mu = 0.75 * fn;
            V3 fr = new V3(clamp(-v.x * 26e3 * soft, -mu, mu), fn, clamp(-v.z * (c.engineOn && !s.settled ? 1500 : 26e3 * soft), -mu, mu));
            force = force.add(fr);
            torque = torque.add(a.cross(s.q.inv(fr)));
        }
        if (touch && !s.onGround) {
            s.touchVs = Math.max(0, -s.vel.y);
            s.touches++;
            if (s.touchVs > 6) s.crash += sq((s.touchVs - 5) / 9);
        }
        s.onGround = touch;

        // ------------------------------------------------------------- body
        s.vel = s.vel.add(force.mul(dt / MASS));
        V3 h = new V3(s.omega.x * IX, s.omega.y * IY, s.omega.z * IZ), t = torque.sub(s.omega.cross(h));
        s.omega = s.omega.add(new V3(t.x / IX, t.y / IY, t.z / IZ).mul(dt)).clampLen(5);

        for (V3 a : k.hull) {
            V3 rw = s.q.rot(a), p = s.pos.add(rw);
            double pen = w.ground(p.x, p.z) - p.y;
            boolean low = pen > 0 && pen < 1.2;
            if (!low && !w.solid(p.x, p.y, p.z)) continue;
            V3 v = s.vel.add(s.q.rot(s.omega.cross(a)));
            V3 n = low ? new V3(0, 1, 0) : rw.neg().add(v.norm().mul(-3)).norm();     // push away from whatever was hit
            double into = -v.dot(n);
            if (into > 0) {
                if (into > 3) s.crash += sq((into - 2) / 13);
                s.vel = s.vel.add(n.mul(into * 1.05));
                s.omega = s.omega.mul(0.8).add(s.q.inv(rw.cross(n)).mul(Math.min(0.10, into * 0.012)));
            }
            s.pos = s.pos.add(n.mul(low ? Math.min(pen, 0.10) : 0.03));
            if (low) s.vel = new V3(s.vel.x * (1 - 3 * dt), s.vel.y, s.vel.z * (1 - 3 * dt));
        }
        if (s.rotor > 0.25) for (int i = 0; i < 8; i++) {
            double an = i * Math.PI / 4;
            V3 rw = s.q.rot(new V3(Math.cos(an) * k.r * 0.94, (i % 2 == 0 ? k.low : k.top) - CG, Math.sin(an) * k.r * 0.94)), p = s.pos.add(rw);
            if (!w.solid(p.x, p.y, p.z)) continue;
            s.crash += 2.6 * dt * s.rotor;             // blades and walls do not mix
            s.rotor *= 1 - 1.2 * dt;
            s.vel = s.vel.sub(new V3(rw.x, 0, rw.z).norm().mul(14 * dt));
        }
        s.pos = s.pos.add(s.vel.mul(dt * s.ready));
        s.q = s.q.mul(Quat.fromOmega(s.omega, dt)).normalize();
    }

    private static double dragF(double v) { return 0.61 * 5.0 * v * Math.abs(v) + 60 * v; }
    private static double dragS(double v) { return 0.61 * 11.0 * v * Math.abs(v) + 60 * v; }

    /** Rotation vector of a unit quaternion. */
    private static V3 rotation(Quat q) {
        double s = q.w < 0 ? -1 : 1, l = Math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z);
        if (l < 1e-9) return V3.ZERO;
        double a = 2 * Math.atan2(l, q.w * s) * s / l;
        return new V3(q.x * a, q.y * a, q.z * a);
    }

    /** Aim direction (world) limited to what a mount on the airframe can reach; angles in radians. */
    public static V3 limited(State s, V3 aim, double az, double down, double upLim) {
        V3 a = s.q.inv(aim.norm());
        double y = clamp(Math.atan2(-a.x, -a.z), -az, az), e = clamp(Math.atan2(a.y, Math.hypot(a.x, a.z)), -down, upLim);
        return s.q.rot(new V3(-Math.sin(y) * Math.cos(e), Math.sin(e), -Math.cos(y) * Math.cos(e)));
    }

    /** Point in metres above the ground / from the mast, on the airframe, in the world. */
    public static V3 at(State s, double x, double y, double z) { return s.pos.add(s.q.rot(new V3(x, y - s.spec.cg, z))); }
    public static V3 at(State s, V3 p) { return at(s, p.x, p.y, p.z); }
    private static V3 at0(Spec k, V3 p) { return new V3(p.x, p.y - k.cg, p.z); }

    static double wrap(double a) { return a - 2 * Math.PI * Math.floor((a + Math.PI) / (2 * Math.PI)); }
    private static double sq(double v) { return v * v; }
    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
