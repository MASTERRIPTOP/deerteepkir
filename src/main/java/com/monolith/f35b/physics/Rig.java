package com.monolith.f35b.physics;

/**
 * The big launchers: Topol with the Oreshnik (16x16), Pantsir-S1 (8x8) and TOS-1A (tracks). One rigid hull on as many
 * sprung wheels as the machine has. Pure Java. Axes: +X right, +Y up, -Z forward; angles about +Y are to the LEFT.
 */
public final class Rig {
    public static final double G = 9.81, STEP = 1.35;
    /** How far a wheel is pressed in by what it carries standing still, m; and its damper as a share of its spring. */
    static final double SAG = 0.12, DAMP = 0.115;

    /** Everything that differs from one machine to the next. Metres above ground / right / behind the hull centre. */
    public static final class Spec {
        public final String id;
        /** Whose habits it has: how its launcher works, what the displays show. A machine of its own kind is its own kin. */
        public Spec kin = this;
        /** Rockets by the map: which kind of impact (see Strikes), how far apart they fall, ticks between two of them, how many go to one mark, how far they reach. */
        public int strike, gap = 11, volley = 1, reachMap = 5000;
        public double spread = 5;
        /** What the displays call its missiles and its belt; null: as its kin. */
        public String shots, rounds_;
        /** Running gear of a tracked one: rear and front wheel (z, y, radius), rollers, their height, links; null: a T-72. */
        public double[] rear, frontWheel, rollers;
        public double rollerY;
        public int links;
        public final double mass, ix, iy, iz, cg, wheelX, wheelR, vMax, vRev, power, front, back, half, top, lock, base;
        public final double[] axle, turn, share;
        /** The place that only follows, behind the centre. */
        public final double follow;
        public final boolean tracked;
        /** Turntable axis (z), trunnion (y, z). */
        public final double tableZ, hingeY, hingeZ, azRate, elRate, elMin, elMax;
        /** Lies down on the road and stands up to fire (Topol, S-400); has a tracking radar; guns; homing missiles. */
        public boolean erects, radar, sam;
        /** The driver looks out of a hatch in the front of the hull: his place does not turn with the table. */
        public boolean hatch;
        /** Picks a target off the radar picture and lofts a big missile at it; shoots down shells and drones by itself; empties its tubes over points of the map. */
        public boolean far, guards, salvo;
        /** Rounds in the belts, tough hide (1 = a truck), how far it guards. */
        public int belt = 1400;
        public double hide = 1, watch = 170;
        /** Kilometres on a full tank; speed off the road, m/s, 0 when it does not care; big missiles instead of rockets. */
        public int range = 600;
        public double dirt;
        public boolean heavy;
        /** Gun muzzles with the guns level, null when there are none; length of a launch tube. */
        public V3[] muzzles;
        public double tube = 3.2;
        /** Jammers: how far, and half the width of the beam as a cosine; -2 means all round. */
        public boolean jam;
        public double reach, cone = -2;
        /** Hydraulic legs, erector ram (foot on the table, head on the cradle), exhaust pipe. */
        public double[] jackZ = {}, ramX = {};
        public double jackX, ramLen;
        public int ramN;
        public V3 ramFoot, ramHead, exhaust = new V3(-1.9, 1.3, 1.55);
        public final V3 cab, over, sight;
        /** Eyes of those who ride along in the cab. */
        public V3[] mates = {};
        public final boolean sightTurns;
        public final V3[] tubes;
        /** Rockets on board and how many of them share a tube (four PAC-3 in every Patriot canister). */
        public int rounds, pack = 1;
        /** Tube the last rocket came from when this many are left. */
        public int tube(int left) { return Math.max(0, Math.min(tubes.length - 1, (rounds - left) / pack)); }
        public final double reload;

        Spec(String id, double mass, double length, double cg, double wheelX, double wheelR, double[] axle, double[] turn, boolean tracked,
             double kmh, double power, double front, double back, double half, double top, double lock, double base,
             double[] mount, V3 cab, V3 over, V3 sight, boolean sightTurns, V3[] tubes, double reload) {
            this.id = id; this.mass = mass; this.cg = cg; this.wheelX = wheelX; this.wheelR = wheelR; this.axle = axle; this.turn = turn;
            this.tracked = tracked; vMax = kmh / 3.6; vRev = (tracked ? 12 : 15) / 3.6; this.power = power;
            this.front = front; this.back = back; this.half = half; this.top = top; this.lock = Math.toRadians(lock); this.base = base;
            ix = mass * (length * length + 9) / 12; iy = mass * (length * length + 4 * half * half) / 12; iz = mass * (4 * half * half + 9) / 12 * 1.3;
            tableZ = mount[0]; hingeY = mount[1]; hingeZ = mount[2]; azRate = Math.toRadians(mount[3]); elRate = Math.toRadians(mount[4]);
            elMin = Math.toRadians(mount[5]); elMax = Math.toRadians(mount[6]);
            this.cab = cab; this.over = over; this.sight = sight; this.sightTurns = sightTurns; this.tubes = tubes; rounds = tubes.length; this.reload = reload;
            // share out the weight so that the parked hull stands level
            int n = axle.length; double mean = 0, sq = 0;
            for (double z : axle) mean += z / n;
            for (double z : axle) sq += (z - mean) * (z - mean);
            share = new double[n];
            for (int i = 0; i < n; i++) share[i] = 1.0 / n - mean / sq * (axle[i] - mean);
            // where a wheel would not have to steer at all: the axles, as they are turned, all roll about it
            double st = 0, m = 0; for (double q : turn) m += q / n; for (int i = 0; i < n; i++) st += (axle[i] - mean) * (turn[i] - m); follow = Math.abs(st) < 1e-6 ? mean : Math.max(axle[0], Math.min(axle[n - 1], mean - m * sq / st));
        }
        public int wheels() { return axle.length * 2; }
        /** Corners of the hull and the points under it from which the way out to them is felt: right of, behind the centre. */
        private double[][] corners;
        double[][] corners() {
            if (corners != null) return corners;
            double in = Math.min(half - 0.2, wheelX), a = Math.min(-front * 0.4, axle[0]), b = Math.max(back * 0.4, axle[axle.length - 1]), w = half * 0.92;
            int along = (int) Math.max(2, Math.floor((front + back) / 2.2)), n = 0;
            double[][] c = new double[6 + along * 2][];
            for (int i = -1; i <= 1; i++) { c[n++] = new double[]{i * w, -front, i * in, a}; c[n++] = new double[]{i * w, back, i * in, b}; }
            for (int i = 0; i < along; i++) { double z = -front + (front + back) * (i + 0.5) / along; c[n++] = new double[]{-half, z, -in, z}; c[n++] = new double[]{half, z, in, z}; }
            return corners = c;
        }
    }

    private static V3[] pantsirTubes() {
        V3[] t = new V3[12];
        for (int i = 0; i < 12; i++) t[i] = new V3((i % 2 == 0 ? -1 : 1) * (1.26 + 0.235 * (i / 2 % 2)), 3.98 - 0.235 * (i / 4), 0.78);
        return t;
    }
    private static V3[] tosTubes() {
        V3[] t = new V3[24];
        for (int i = 0; i < 24; i++) t[i] = new V3((i % 8 - 3.5) * 0.372, 2.78 - 0.372 * (i / 8), -2.40);
        return t;
    }

    public static final Spec TOPOL = new Spec("topol", 100000, 19, 1.9, 1.36, 0.80,
            new double[]{-7.55, -5.35, -3.15, -0.95, 1.25, 3.45, 5.65, 7.85}, new double[]{1, 0.72, 0.42, 0, 0, -0.25, -0.5, -0.75}, false,
            50, 1100e3, 9.75, 9.75, 1.72, 4.0, 27, 12, new double[]{0, 2.02, 9.05, 0, 9, 0, 90},
            new V3(-1.36, 2.62, -8.42), new V3(0, 7.0, 0), new V3(-1.36, 3.35, -8.9), false, new V3[]{new V3(0, 3.02, 6.4)}, 40);
    public static final Spec PANTSIR = new Spec("pantsir", 30000, 10, 1.5, 1.03, 0.62,
            new double[]{-3.95, -2.05, 1.95, 3.40}, new double[]{1, 0.72, 0, 0}, false,
            90, 330e3, 5.25, 5.1, 1.27, 4.1, 34, 6, new double[]{2.35, 3.62, 2.35, 110, 75, -5, 82},
            new V3(-0.72, 2.42, -3.92), new V3(0, 7.6, 2.35), new V3(-0.40, 4.35, 1.0), true, pantsirTubes(), 25);
    public static final Spec TOS = new Spec("tos", 46000, 7, 1.05, 1.395, 0.375,
            new double[]{-2.17, -1.315, -0.46, 0.395, 1.25, 2.105}, new double[6], true,
            60, 620e3, 3.45, 3.5, 1.86, 3.0, 0, 5, new double[]{-0.10, 1.95, 1.75, 34, 16, 0, 60},
            new V3(0, 3.45, -1.6), new V3(0, 6.4, 0), new V3(0, 3.45, -1.6), true, tosTubes(), 20);

    private static V3[] grid(int nx, int ny, double x0, double dx, double y0, double dy, double z) {
        V3[] t = new V3[nx * ny];
        for (int i = 0; i < t.length; i++) t[i] = new V3(x0 + dx * (i % nx), y0 - dy * (i / nx), z);
        return t;
    }

    /** S-400 on an eight-wheeled truck, Gepard on Leopard tracks, Iron Dome on a sand-coloured truck. */
    public static final Spec S400 = new Spec("s400", 44000, 12, 1.6, 1.16, 0.66,
            new double[]{-4.60, -2.65, 2.30, 4.25}, new double[]{1, 0.70, 0, 0}, false,
            70, 400e3, 6.2, 6.25, 1.52, 3.7, 32, 6.6, new double[]{0, 1.62, 5.60, 0, 24, 0, 90},
            new V3(-0.80, 2.62, -5.20), new V3(0, 7.0, 0), new V3(-0.80, 3.60, -5.30), false, grid(2, 2, -0.54, 1.08, 3.22, 1.06, -2.80), 30);
    public static final Spec GEPARD = new Spec("gepard", 47500, 7.7, 1.1, 1.36, 0.33,
            new double[]{-2.10, -1.40, -0.70, 0, 0.70, 1.40, 2.10}, new double[7], true,
            65, 610e3, 3.75, 3.65, 1.64, 3.1, 0, 5, new double[]{0.15, 2.44, 0.25, 105, 65, -7, 85},
            new V3(-0.35, 3.40, -0.70), new V3(0, 6.4, 0), new V3(-0.35, 3.40, -0.70), true, new V3[0], 14);
    public static final Spec DOME = new Spec("dome", 27000, 10, 1.5, 1.03, 0.62,
            new double[]{-3.95, -2.05, 1.95, 3.40}, new double[]{1, 0.72, 0, 0}, false,
            85, 330e3, 5.25, 5.1, 1.27, 3.5, 34, 6, new double[]{2.35, 1.95, 3.45, 70, 40, 0, 82},
            new V3(-0.72, 2.42, -3.92), new V3(0, 7.0, 1.6), new V3(-0.40, 3.45, -3.6), false, grid(5, 4, -0.56, 0.28, 3.06, 0.28, 0.72), 25);
    /** Jammers. Krasukha-4: a narrow beam, far, standing still. Fuchs EloKa: a dome of noise that drives along with the column. */
    public static final Spec KRASUKHA = new Spec("krasukha", 32000, 10, 1.5, 1.03, 0.62,
            new double[]{-3.95, -2.05, 1.95, 3.40}, new double[]{1, 0.72, 0, 0}, false,
            85, 330e3, 5.25, 5.1, 1.27, 4.1, 34, 6, new double[]{2.35, 3.20, 2.35, 45, 30, -3, 80},
            new V3(-0.72, 2.42, -3.92), new V3(0, 7.6, 1.6), new V3(0, 3.30, 0.9), true, new V3[0], 10);
    public static final Spec FUCHS = new Spec("fuchs", 19000, 7.3, 1.25, 1.285, 0.63,
            new double[]{-2.32, -0.57, 1.48}, new double[]{1, 0.60, 0}, false,
            96, 235e3, 3.66, 3.75, 1.49, 2.7, 36, 5.5, new double[]{1.05, 2.40, 1.05, 60, 40, -5, 60},
            new V3(-0.62, 1.98, -1.62), new V3(0, 5.8, 0), new V3(0, 3.55, -0.2), true, new V3[0], 10);
    /** The bonus pack. Smerch: twelve heavy rockets by the map. Patriot: sees far and guards by itself. The Bloody Oath: eight rail guns against everything that flies. */
    public static final Spec SMERCH = new Spec("smerch", 43000, 12, 1.6, 1.16, 0.66,
            new double[]{-4.60, -2.65, 2.30, 4.25}, new double[]{1, 0.70, 0, 0}, false,
            60, 400e3, 6.2, 6.1, 1.52, 3.4, 32, 6.6, new double[]{3.6, 1.90, 4.35, 0, 9, 0, 50},
            new V3(-0.80, 2.62, -5.20), new V3(0, 7.0, 0), new V3(-0.80, 3.60, -5.30), false, grid(4, 3, -0.60, 0.40, 2.86, 0.40, -3.05), 45);
    public static final Spec PATRIOT = new Spec("patriot", 38000, 10.4, 1.5, 1.03, 0.66,
            new double[]{-3.95, -2.40, 2.20, 3.75}, new double[]{1, 0.72, 0, 0}, false,
            80, 340e3, 5.3, 5.2, 1.30, 4.0, 34, 6, new double[]{2.35, 1.95, 3.55, 0, 13, 0, 38},
            new V3(-0.70, 2.52, -4.15), new V3(0, 7.4, 0), new V3(-0.62, 3.75, -4.7), false, grid(2, 2, -0.53, 1.06, 3.62, 1.02, -1.75), 28);
    public static final Spec KLYATVA = new Spec("klyatva", 56000, 7, 1.10, 1.395, 0.375,
            new double[]{-2.17, -1.315, -0.46, 0.395, 1.25, 2.105}, new double[6], true,
            72, 1100e3, 3.45, 3.5, 1.86, 3.6, 0, 5, new double[]{0.25, 2.72, 0.10, 170, 130, -6, 88},
            new V3(-0.32, 3.10, -0.35), new V3(0, 6.8, 0), new V3(-0.32, 3.10, -0.35), true, new V3[0], 9);
    /** 9P78-1, the Iskander: two missiles under roof doors, 42 tonnes, 70 km/h on a road and 40 off it, a thousand kilometres on one filling, a crew of three. */
    public static final Spec ISKANDER = new Spec("iskander", 42000, 13, 1.55, 1.16, 0.66,
            new double[]{-4.60, -2.40, 1.50, 3.70}, new double[]{1, 0.70, 0, 0}, false,
            70, 640e3, 6.45, 6.45, 1.52, 3.2, 32, 7.0, new double[]{0, 1.90, 5.75, 0, 10, 0, 90},
            new V3(-0.80, 2.62, -5.20), new V3(0, 7.6, 0), new V3(-0.80, 3.60, -5.30), false, new V3[]{new V3(-0.53, 2.30, -2.10), new V3(0.53, 2.30, -2.10)}, 40);
    public static final Spec[] BONUS;
    static {
        ISKANDER.erects = ISKANDER.salvo = ISKANDER.heavy = true; ISKANDER.tube = 7.28; ISKANDER.range = 1000; ISKANDER.dirt = 40 / 3.6; ISKANDER.jackZ = new double[]{-3.40, 5.05}; ISKANDER.jackX = 1.12; ISKANDER.exhaust = new V3(1.18, 3.4, -3.45);
        ISKANDER.mates = new V3[]{new V3(0, 2.62, -5.20), new V3(0.80, 2.62, -5.20)};
        ISKANDER.ramX = new double[]{-0.53, 0.53}; ISKANDER.ramFoot = new V3(0, 1.50, 1.6); ISKANDER.ramHead = new V3(0, 1.72, 3.6); ISKANDER.ramLen = 1.9; ISKANDER.ramN = 3;
        S400.far = DOME.guards = true; GEPARD.belt = 640; GEPARD.hide = TOS.hide = 2;
        SMERCH.erects = SMERCH.salvo = true; SMERCH.tube = 7.5; SMERCH.jackZ = new double[]{5.62}; SMERCH.jackX = 0.98; SMERCH.exhaust = new V3(1.28, 3.1, -3.75); SMERCH.mates = new V3[]{new V3(0.80, 2.62, -5.20)};
        SMERCH.ramX = new double[]{-0.42, 0.42}; SMERCH.ramFoot = new V3(0, 1.45, 2.75); SMERCH.ramHead = new V3(0, 1.84, 1.25); SMERCH.ramLen = 1.55; SMERCH.ramN = 3;
        PATRIOT.erects = PATRIOT.sam = PATRIOT.far = PATRIOT.guards = true; PATRIOT.pack = 4; PATRIOT.rounds = 16; PATRIOT.watch = 330; PATRIOT.tube = 5.4; PATRIOT.jackZ = new double[]{1.42, 4.62}; PATRIOT.jackX = 1.12; PATRIOT.exhaust = new V3(1.15, 3.0, -2.9);
        PATRIOT.ramX = new double[]{0}; PATRIOT.ramFoot = new V3(0, 1.55, 2.55); PATRIOT.ramHead = new V3(0, 1.88, 1.0); PATRIOT.ramLen = 1.5; PATRIOT.ramN = 2; PATRIOT.mates = new V3[]{new V3(0.70, 2.52, -4.15)};
        KLYATVA.radar = KLYATVA.guards = true; KLYATVA.belt = 1600; KLYATVA.hide = 3; KLYATVA.watch = 190; KLYATVA.exhaust = new V3(1.3, 1.45, 3.4); KLYATVA.mates = new V3[]{new V3(0.32, 3.10, -0.35)};
        KLYATVA.muzzles = new V3[8];
        for (int i = 0; i < 8; i++) KLYATVA.muzzles[i] = new V3((i % 2 == 0 ? -1.40 : 1.40) + (i / 2 % 2 == 0 ? -0.17 : 0.17), 2.72 + (i / 4 == 0 ? 0.16 : -0.16), -4.62);
    }
    static {
        TOPOL.mates = new V3[]{new V3(1.36, 2.62, -8.42)}; S400.mates = new V3[]{new V3(0.80, 2.62, -5.20)}; FUCHS.mates = new V3[]{new V3(0.62, 1.98, -1.62)};
        PANTSIR.mates = DOME.mates = KRASUKHA.mates = new V3[]{new V3(0.72, 2.42, -3.92)};
        for (Spec k : new Spec[]{GEPARD, TOS}) if (k.mates.length == 0) k.mates = new V3[]{new V3(Math.abs(k.cab.x) > 0.2 ? -k.cab.x : 0.55, k.cab.y, k.cab.z + (Math.abs(k.cab.x) > 0.2 ? 0 : 0.35))};      // a second man under the armour
        KRASUKHA.jam = true; KRASUKHA.reach = 400; KRASUKHA.cone = Math.cos(Math.toRadians(22)); KRASUKHA.exhaust = new V3(1.08, 3.2, -2.7);
        FUCHS.jam = true; FUCHS.reach = 110; FUCHS.exhaust = new V3(1.34, 2.3, -1.0);
        TOPOL.erects = true; TOPOL.jackZ = new double[]{-6.45, -2.06, 2.36, 6.76}; TOPOL.jackX = 0.86; TOPOL.exhaust = new V3(-1.44, 3.55, -4.1);
        TOPOL.ramX = new double[]{0}; TOPOL.ramFoot = new V3(0, 1.62, 2.0); TOPOL.ramHead = new V3(0, 1.95, 5.3); TOPOL.ramLen = 3.3; TOPOL.ramN = 3;
        TOS.ramX = new double[]{-0.45, 0.45}; TOS.ramFoot = new V3(0, 1.62, -0.35); TOS.ramHead = new V3(0, 1.80, 1.0); TOS.ramLen = 1.25; TOS.ramN = 2; TOS.tube = 4.9;
        PANTSIR.radar = PANTSIR.sam = true; PANTSIR.muzzles = new V3[]{new V3(-0.96, 3.20, -1.6), new V3(0.96, 3.20, -1.6)}; PANTSIR.exhaust = new V3(1.08, 3.2, -2.7);
        S400.erects = S400.sam = true; S400.tube = 8.2; S400.jackZ = new double[]{-3.62, 5.45}; S400.jackX = 1.02; S400.exhaust = new V3(1.28, 3.1, -3.75);
        S400.ramX = new double[]{0}; S400.ramFoot = new V3(0, 1.45, 0.9); S400.ramHead = new V3(0, 1.90, 3.3); S400.ramLen = 2.5; S400.ramN = 3;
        GEPARD.radar = true; GEPARD.muzzles = new V3[]{new V3(-1.27, 2.44, -3.62), new V3(1.27, 2.44, -3.62)}; GEPARD.exhaust = new V3(1.3, 1.45, 3.6);
        DOME.radar = DOME.sam = true; DOME.exhaust = new V3(1.08, 3.2, -2.7); DOME.tube = 3.2;
        Spec[] own = {SMERCH, PATRIOT, KLYATVA, ISKANDER}, more = RigMore.all();          // the rest stands in a table, see tools/h_rigs.py
        BONUS = java.util.Arrays.copyOf(own, own.length + more.length);
        System.arraycopy(more, 0, BONUS, own.length, more.length);
    }

    public static final class State extends Rigid {
        public double engine, rpm, steer, az, el, shift, rollL, rollR, load, elV;
        /** Hydraulic legs down, container cap open: 0..1. */
        public double jack, lid;
        public int gear;
        /** Off the road. */
        public boolean rough;
        public final double[] wheel = new double[16];     // left/right of each axle, + is up
        public boolean aligned;
        public double forwardSpeed() { return vel.dot(q.forward()); }
    }

    public static final class Input {
        public double drive, turn;                        // -1..1, turn + is left
        public boolean brake, engineOn, raise, free;
        public V3 aim;                                    // where the tubes should point, world; null = hold
    }

    private static final double[] GEAR_TOP = {2.2, 4, 7, 11, 17, 26};

    public static void step(Spec k, State s, Input c, double dt, TankModel.Ground g) {
        s.engine = c.engineOn ? Math.min(1, s.engine + dt / 1.8) : Math.max(0, s.engine - dt / 0.7);
        boolean run = s.engine >= 1 && s.jack < 0.02;                           // no driving on the legs
        double drive = run ? c.drive : 0, turn = run || !k.tracked ? c.turn : 0;
        Tyres odd = s.odd();
        V3 up = s.q.up(), fwd = s.q.forward();
        V3 f = new V3(fwd.x, 0, fwd.z).norm(), side = new V3(-f.z, 0, f.x);
        double v = s.vel.dot(f), speed = Math.abs(v), w = s.omega.y;
        double lock = Math.min(k.lock, Math.atan(Math.max(0.9, Math.min(4.2, 5 * s.firm)) * k.base / Math.max(4, v * v)));
        s.steer += clamp(turn * lock - s.steer, -1.1 * dt, 1.1 * dt);

        double pull = 0, hold;
        if (s.shift > 0) s.shift -= dt;
        boolean opposing = drive * v < -0.05 && speed > 0.4;
        if (drive != 0 && !opposing && !c.brake) {
            double top = Math.min(odd == null ? 1e9 : odd.most(), (drive > 0 ? s.rough && k.dirt > 0 ? k.dirt : k.vMax : k.vRev) * (odd == null ? 1 : odd.top()));
            pull = drive * Math.min(0.6 * k.mass * G, k.power / Math.max(speed, 1.5)) * (s.shift > 0 ? 0.2 : 1) * clamp((top - speed) / 1.0, 0, 1);
        }
        boolean pivoting = k.tracked && drive == 0 && !c.brake && turn != 0;
        hold = c.brake || s.jack > 0.02 ? 0.75 : opposing ? 0.6 : drive > 0 && s.rough && k.dirt > 0 && speed > k.dirt + 0.3 ? 0.05 : drive == 0 && !pivoting ? (c.free ? 0.01 : speed < 0.7 ? 0.7 : 0.035) : 0;

        V3 force = new V3(0, -k.mass * G, 0).add(f.mul(-k.mass / 15000 * (v * speed * 5.5 + v * 60))), torque = V3.ZERO;
        double load = 0, mus = 0, softs = 0, near = 9, stand = clamp((up.y - 0.1) / 0.3, 0, 1), pace = Math.hypot(s.vel.x, s.vel.z);
        Road road = s.road;
        road.begin(g, pace, 3.8);
        for (int i = 0; i < k.wheels(); i++) {
            int ax = i / 2;
            double sx = i % 2 == 0 ? -k.wheelX : k.wheelX, n0 = k.mass * G * k.share[ax] / 2, spring = n0 / SAG;
            V3 r = new V3(sx, -k.cg, k.axle[ax]), rw = s.q.rot(r), p = s.pos.add(rw);
            double land = road.under(i, p, f, side, 0.16, STEP, pace, dt), low = odd == null ? 0 : odd.sink(i, (i % 2 == 0 ? s.rollL : s.rollR) / k.wheelR, speed), travel = land - p.y - low, comp = travel + SAG;
            road.take(rw, f, side, land);
            s.wheel[i] = clamp(travel, -SAG, 0.26);
            near = Math.min(near, -comp);
            if (comp <= 0) { road.off(i); continue; }
            V3 vp = s.vel.add(s.q.rot(s.omega.cross(r)));
            double vn = vp.dot(road.up), fn = clamp(spring * comp + Math.max(0, comp - 0.34) * spring * (vn > 0 ? 1.5 : 6) - DAMP * spring * vn, 0, 3.4 * n0) * stand;
            load += fn;
            double mu = g.grip(p.x, p.z), soft = g.soft(p.x, p.z);
            if (odd != null) { mu = odd.hold(i, mu, soft); soft = odd.drag(i, soft, speed); }
            mus += fn * mu; softs += fn * soft;
            V3 all = up.mul(fn);
            if (!k.tracked) {
                double press = Math.min(fn, 2.2 * n0), grip = press * mu, a = s.steer * k.turn[ax] + (odd == null || k.turn[ax] <= 0 ? 0 : odd.pull(v) * k.turn[ax]), cs = Math.cos(a), sn = Math.sin(a);
                V3 wf = f.mul(cs).add(side.mul(-sn)), ws = side.mul(cs).add(f.mul(sn));
                double vf = vp.dot(wf), vs = vp.dot(ws), m = k.mass * k.share[ax] / 2;
                double fx = pull * k.share[ax] / 2 * Math.min(1, press / n0) - clamp(vf * m / 0.08, -hold * grip, hold * grip) - clamp(vf * m / 0.3, -soft * press, soft * press);
                double fy = -clamp(vs * m / 0.07, -0.64 * grip, 0.64 * grip), sum = Math.hypot(fx, fy), most = 0.86 * grip;
                if (sum > most) { double left = Math.sqrt(most * most - fy * fy); fx = clamp(fx, -left, left); }                     // what holds it sideways comes first
                all = all.add(Road.along(wf, up).mul(fx)).add(Road.along(ws, up).mul(fy));
            }
            force = force.add(all);
            torque = torque.add(r.cross(s.q.inv(all)));
        }
        s.load = load / (k.mass * G);
        s.feel(load > 1 ? mus / load : s.firm, dt); if (!k.tracked && s.load > 0.25 && speed > 2.5) torque = torque.add(new V3(0, s.line(side, v, k.follow, 0.10) * k.iy * Math.min(1, s.load), 0));
        road.end(f, side, dt);
        if (k.tracked) {
            double mu = load > 1 ? mus / load : 1, soft = load > 1 ? softs / load : 0, press = Math.min(load, k.mass * G * 1.6), grip = press * mu, wantW = turn * Math.min(0.6, 3.2 / Math.max(speed, 1e-3)), fx = clamp(pull, -0.72 * grip, 0.72 * grip) * Math.min(1, s.load / 0.3) * (road.pressed > 0 && turn != 0 && speed < 2 ? 0.12 : 1);
            fx -= clamp(v * k.mass / 0.10, -hold * grip, hold * grip) + clamp(v * k.mass / 0.5, -1, 1) * press * (0.035 + soft + 0.05 * Math.abs(w));
            double fy = -clamp(s.vel.dot(side) * k.mass / 0.08, -0.85 * grip, 0.85 * grip);
            force = force.add(fwd.mul(fx)).add(s.q.right().mul(fy));
            torque = torque.add(new V3(0, -k.cg, 0).cross(new V3(fy, 0, -fx)))
                    .add(new V3(0, clamp((wantW - w) * k.iy / 0.14, -370e3, 370e3) * Math.min(1, s.load / 0.4) * Math.min(1, mu * 1.25), 0));
        }
        double mean = load > 1 ? mus / load : 1;
        s.vel = s.vel.add(force.mul(dt / k.mass)).add(road.ease(f, side, opposing || c.brake ? 0 : drive, hold >= 0.6, s.load, mean, k.power / k.mass, v, 0.66).mul(dt));
        if (!c.free) s.vel = s.vel.add(f.mul(Road.over(v, v > 0 ? k.vMax : k.vRev, mean) * Math.min(1, s.load) * dt));
        if (hold >= 0.6 && speed < 0.15 && s.load > 0.4 && road.holds(mean)) s.vel = new V3(0, s.vel.y, 0);
        V3 h = new V3(s.omega.x * k.ix, s.omega.y * k.iy, s.omega.z * k.iz), t = torque.sub(s.omega.cross(h));
        s.omega = s.omega.add(new V3(t.x / k.ix, t.y / k.iy, t.z / k.iz).mul(dt));
        s.omega = new V3(s.omega.x * (1 - 0.5 * dt), s.omega.y * (k.tracked || turn != 0 ? 1 : 1 - Math.min(0.5, 4 * dt)), s.omega.z * (1 - 1.5 * dt * stand)).clampLen(6);      // hands on the wheel, straight on: a slope does not turn it
        road.keep(s, s.load, near, dt);
        road.walls(s, g, f, side, k.cg, k.corners(), k.mass, k.iy, STEP, turn, dt);
        s.pos = s.pos.add(s.vel.mul(dt * s.ready));
        s.q = s.q.mul(Quat.fromOmega(s.omega, dt)).normalize();

        v = s.vel.dot(f);
        double diff = k.tracked ? s.omega.y * k.wheelX : 0;
        s.rollL += (v - diff) * dt; s.rollR += (v + diff) * dt;
        speed = Math.max(Math.abs(v), Math.abs(diff) * 1.6);
        if (s.shift <= 0 && drive >= 0) {
            if (s.gear < 5 && speed > GEAR_TOP[s.gear] * 0.92 && drive > 0) { s.gear++; s.shift = 0.25; }
            else if (s.gear > 0 && speed < GEAR_TOP[s.gear - 1] * 0.6) s.gear--;
        }
        double rpm = s.engine < 1 ? 0.3 * s.engine : 0.28 + 0.72 * clamp(speed / GEAR_TOP[s.gear], 0, 1);
        if (drive != 0 || pivoting || k.erects && c.raise && s.engine >= 1) rpm = Math.max(rpm, 0.55);
        s.rpm += (rpm - s.rpm) * Math.min(1, dt * 5);
        if (k.erects) erect(k, s, c, dt); else lay(k, s, c, dt);
    }

    /** Legs, container, cap; the same backwards. */
    private static void erect(Spec k, State s, Input c, double dt) {
        boolean go = c.raise && s.vel.len() < 0.6 && s.load > 0.4;
        if (go) {
            if (s.jack < 1) s.jack = Math.min(1, s.jack + dt / 2.5);
            else if (s.el < k.elMax) { }
            else s.lid = Math.min(1, s.lid + dt / 1.2);
        } else if (s.lid > 0) s.lid = Math.max(0, s.lid - dt / 1.2);
        else if (s.el <= 0) s.jack = Math.max(0, s.jack - dt / 2.0);
        boolean moving = go ? s.jack >= 1 && s.el < k.elMax : s.lid <= 0 && s.el > 0;
        double left = go ? k.elMax - s.el : s.el, want = moving ? Math.min(k.elRate, 0.02 + left * 0.55) * (go ? 1 : -1) : 0;
        s.elV = moving ? s.elV + clamp(want - s.elV, -0.09 * dt, 0.09 * dt) : 0;
        if (moving && s.elV * want < 0) s.elV = 0;
        s.el = clamp(s.el + s.elV * dt, 0, k.elMax);
        s.aligned = s.el >= k.elMax && s.lid >= 1;
    }

    private static void lay(Spec k, State s, Input c, double dt) {
        s.aligned = false;
        if (c.aim == null || c.aim.lenSq() < 1e-6) return;
        V3 a = s.q.inv(c.aim.norm());
        double dA = TankModel.wrap(Math.atan2(-a.x, -a.z) - s.az), dE = clamp(Math.atan2(a.y, Math.hypot(a.x, a.z)), k.elMin, k.elMax) - s.el;
        s.az = TankModel.wrap(s.az + clamp(dA * 0.35, -k.azRate * dt, k.azRate * dt));
        s.el = clamp(s.el + clamp(dE * 0.35, -k.elRate * dt, k.elRate * dt), k.elMin, k.elMax);
        s.aligned = Math.abs(dA) < 0.03 && Math.abs(dE) < 0.03;
    }

    /** A point that turns with the table only (metres above ground, launcher stowed), in the hull's own metres. */
    public static V3 tableLocal(Spec k, State s, V3 p) {
        double c = Math.cos(s.az), n = Math.sin(s.az), z = p.z - k.tableZ;
        return new V3(p.x * c + z * n, p.y, -p.x * n + z * c + k.tableZ);
    }
    /** The same for a point that also rises with the tubes. */
    public static V3 mountLocal(Spec k, State s, V3 p) {
        double ce = Math.cos(s.el), se = Math.sin(s.el), dy = p.y - k.hingeY, dz = p.z - k.hingeZ;
        return tableLocal(k, s, new V3(p.x, k.hingeY + dy * ce - dz * se, k.hingeZ + dy * se + dz * ce));
    }
    public static V3 world(Spec k, State s, V3 local) { return s.pos.add(s.q.rot(new V3(local.x, local.y - k.cg, local.z))); }
    public static V3 onMount(Spec k, State s, V3 p) { return world(k, s, mountLocal(k, s, p)); }
    public static V3 dir(Spec k, State s) { return onMount(k, s, new V3(0, k.hingeY, k.hingeZ - 1)).sub(onMount(k, s, new V3(0, k.hingeY, k.hingeZ))).norm(); }

    /** Recoil of a rocket or a salvo of cannon shells, newton-seconds. */
    public static void kick(Spec k, State s, double j) {
        V3 b = s.q.inv(dir(k, s)), a = new V3(0, k.hingeY - k.cg, k.hingeZ).cross(b.mul(-j));
        s.omega = s.omega.add(new V3(a.x / k.ix, 0, a.z / k.iz * 0.6));
    }

    /** Low arc from {@code from} to {@code to} for a round of speed v (m/s) falling with g; null when it is out of reach. */
    public static V3 arc(V3 from, V3 to, double v, double g) {
        double dx = to.x - from.x, dz = to.z - from.z, d = Math.hypot(dx, dz), dy = to.y - from.y;
        if (d < 1) return to.sub(from).norm();
        double q = v * v * v * v - g * (g * d * d + 2 * dy * v * v);
        if (q < 0) return null;
        double tan = (v * v - Math.sqrt(q)) / (g * d), c = 1 / Math.sqrt(1 + tan * tan);
        return new V3(dx / d * c, tan * c, dz / d * c);
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    private Rig() { }
}
