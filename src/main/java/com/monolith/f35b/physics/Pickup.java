package com.monolith.f35b.physics;

/**
 * Pickups and army transport: four, six or eight sprung wheels, an engine with a gearbox, tyres that hold. The wheel alone never breaks them loose: no more lock is given than the
 * ground can hold, sideways grip comes before engine and brake, and whatever still slides is brought back in line. The handbrake lets the tail out a little, ice a little more.
 * Pure Java. Axes: +X right, +Y up, -Z forward; angles about +Y are to the LEFT.
 */
public final class Pickup {
    public static final double G = 9.81, STEP = 1.35;
    /** What a seat is for. */
    public static final int DRIVER = 0, CAB = 1, GUNNER = 2, BED = 3;
    public static final int NONE = 0, HMG = 1, ROCKETS = 2, /* the monitor of a fire engine */ WATER = 3;

    /** Hips of the one who sits there (feet of the standing gunner), metres above ground / behind the centre; yaw + is left; which door. */
    public record Seat(int kind, double x, double y, double z, double yaw, int door) { }

    /** What it does for those around it while it stands still. */
    public static final int HEAL = 1, REPAIR = 2, /* repairs and rearms far around, and puts wrecks back on their feet */ ANGEL = 3;
    /** What it does to the world, see entity/Works: digs, levels, scoops, lifts, ploughs and sows, reaps, digs trenches, lays a bridge, puts out fires, refuels, is a home, tips its load, counts the fare, keeps order. */
    public static final int DIG = 4, DOZE = 5, SCOOP = 6, LIFT = 7, PLOUGH = 8, REAP = 9, TRENCH = 10, BRIDGE = 11, HOSE = 12, FUEL = 13, HOME = 14, TIP = 15, TAXI = 16, COPS = 17;

    public static final class Spec {
        public final String id;
        public double mass, power, vMax, cg, tx, R, nose, tail, half, roof, ix, iy, iz;
        /** Axles behind the centre; the first {@link #steered} of them steer. Their mean is zero. */
        public double[] axles;
        public int steered = 1, trunk, weapon, belt, spare, role;
        public double reload, pivotZ, hingeY, hingeZ, muzzleY, muzzleZ, low, soft;
        /** Draught in metres of what can swim, 0 for what cannot. {@link #boxy}: as high at the back as in the middle. */
        public double draught;
        public boolean boxy;
        public Seat[] seats;
        /** On tracks: {z, y, radius} of both ends, the return rollers, the links. */
        public boolean tracked;
        public double[] rear, front, roads = {}, rollers = {};
        public double rollerY;
        public int links;
        /** Where wheels are drawn when not in pairs: {x, z, axle}. A bike leans into its turns. */
        public double[][] hubs;
        public boolean bike, siren, snow;
        /** The working edge behind the centre and half its width; the angle of the raised tool in radians, lowered is 0; seconds from one to the other. */
        public double edge, wide, raised, slow = 1;
        /** By how much the eyes in the cab sit lower than a head does, so that the land ahead is seen under the top of the windscreen. */
        public double stoop;
        /** Digging arm: height of the shoulder, how far in front of the pivot, boom, stick, bucket. Crane: the same shoulder, boom folded, boom at full length, 0. */
        public double[] arm;

        /** The pickups. */
        Spec(String id, double mass, double kw, double kmh, double cg, double axle, double tx, double R, double nose, double tail, double half, double roof, int trunk, double soft,
             int weapon, int belt, int spare, double reload, double pivotZ, double hingeY, double muzzleY, double muzzleZ, Seat... seats) {
            this(id);
            body(mass, kw, kmh, cg).wheels(1, tx, R, -axle, axle).size(nose, tail, half, roof, false).cargo(trunk, soft).seats(seats);
            ix = 2.0; iy = 2.1; iz = 0.52;
            this.weapon = weapon; this.belt = belt; this.spare = spare; this.reload = reload; this.pivotZ = this.hingeZ = pivotZ; this.hingeY = hingeY; this.muzzleY = muzzleY; this.muzzleZ = muzzleZ;
        }
        Spec(String id) { this.id = id; }
        Spec body(double mass, double kw, double kmh, double cg) { this.mass = mass; power = kw * 1000; vMax = kmh / 3.6; this.cg = cg; return this; }
        Spec wheels(int steered, double tx, double R, double... axles) { this.steered = steered; this.tx = tx; this.R = R; this.axles = axles; return this; }
        Spec size(double nose, double tail, double half, double roof, boolean boxy) {
            this.nose = nose; this.tail = tail; this.half = half; this.roof = roof; this.boxy = boxy;
            double l = tail - nose;
            ix = (l * l + roof * roof) / 17; iy = (l * l + 4 * half * half) / 17; iz = (4 * half * half + roof * roof) / 13;
            return this;
        }
        Spec cargo(int slots, double soft) { trunk = slots; this.soft = soft; return this; }
        Spec gun(int belt, int spare, double reload, double pivotZ, double hingeY, double hingeZ, double muzzleY, double muzzleZ, double low) {
            weapon = HMG; this.belt = belt; this.spare = spare; this.reload = reload; this.pivotZ = pivotZ; this.hingeY = hingeY; this.hingeZ = hingeZ; this.muzzleY = muzzleY; this.muzzleZ = muzzleZ; this.low = low; return this;
        }
        Spec floats(double draught) { this.draught = draught; return this; }
        Spec role(int r) { role = r; return this; }
        Spec tracks(int links, double rollerY, double[] rear, double[] front, double[] roads, double... rollers) { tracked = true; steered = 0; this.links = links; this.rollerY = rollerY; this.rear = rear; this.front = front; this.roads = roads; this.rollers = rollers; return this; }
        Spec hubs(boolean bike, double[]... at) { hubs = at; this.bike = bike; return this; }
        Spec siren() { siren = true; return this; }
        Spec stoop(double d) { stoop = d; return this; }
        Spec snow() { snow = true; return this; }
        Spec tool(double edge, double wide, double raised, double slow) { this.edge = edge; this.wide = wide; this.raised = raised; this.slow = slow; return this; }
        Spec arm(double pivotZ, double... a) { this.pivotZ = pivotZ; arm = a; return this; }
        Spec hose(double pivotZ, double hingeY, double hingeZ, double muzzleY, double muzzleZ) { weapon = WATER; this.pivotZ = pivotZ; this.hingeY = hingeY; this.hingeZ = hingeZ; this.muzzleY = muzzleY; this.muzzleZ = muzzleZ; low = -14; return this; }
        Spec seats(Seat... s) { seats = s; return this; }
        public int gunner() { for (int i = 0; i < seats.length; i++) if (seats[i].kind == GUNNER) return i; return -1; }
        /** Corners of the hull and the points under it from which the way out to them is felt: right of, behind the centre. */
        private double[][] corners;
        double[][] corners() {
            if (corners != null) return corners;
            double w = half - 0.08, in = Math.min(w - 0.02, tx) * 0.9, a = Math.min(nose * 0.4, axles[0]), b = Math.max(tail * 0.4, axles[axles.length - 1]);
            if (bike) return corners = new double[][]{{0, nose, 0, a}, {0, tail, 0, b}, {-w, 0, 0, 0}, {w, 0, 0, 0}};
            double[][] c = new double[12][]; int n = 0;
            for (int i = -1; i <= 1; i++) { c[n++] = new double[]{i * w, nose, i * in, a}; c[n++] = new double[]{i * w, tail, i * in, b}; }
            for (int i = -1; i <= 1; i++) { double z = i < 0 ? nose * 0.5 : i > 0 ? tail * 0.5 : 0; c[n++] = new double[]{-w, z, -in, z}; c[n++] = new double[]{w, z, in, z}; }
            return corners = c;
        }
        /** From the first axle to the middle of those that do not steer. */
        double base() { double b = 0; for (int i = steered; i < axles.length; i++) b += axles[i]; return b / (axles.length - steered) - axles[0]; }
    }

    public static final Spec V9 = new Spec("v9", 2350, 210, 175, 0.76, 1.68, 0.83, 0.41, -2.65, 2.98, 1.0, 1.95, 54, 1.0, NONE, 0, 0, 0, 0, 0, 0, 0,
            new Seat(DRIVER, -0.42, 0.82, 0.02, 0, 0), new Seat(CAB, 0.42, 0.82, 0.02, 0, 1), new Seat(CAB, -0.42, 0.80, 0.74, 0, 2), new Seat(CAB, 0.42, 0.80, 0.74, 0, 3), new Seat(CAB, 0, 0.80, 0.74, 0, 3),
            new Seat(BED, -0.38, 0.95, 1.75, Math.PI, -1), new Seat(BED, 0.38, 0.95, 1.75, Math.PI, -1));
    public static final Spec SHAKAL = new Spec("shakal", 2050, 150, 160, 0.80, 1.545, 0.79, 0.43, -2.60, 2.80, 0.94, 1.95, 27, 1.1, HMG, 50, 400, 4.5, 1.80, 2.02, 2.045, 0.20,
            new Seat(DRIVER, -0.42, 0.79, 0.06, 0, 0), new Seat(GUNNER, 0, 0.845, 2.53, 0, -1), new Seat(CAB, 0.42, 0.79, 0.06, 0, 1), new Seat(CAB, -0.42, 0.78, 0.63, 0, 2), new Seat(CAB, 0.42, 0.78, 0.63, 0, 3));
    public static final Spec SHERSHEN = new Spec("shershen", 2250, 130, 140, 0.82, 1.50, 0.76, 0.41, -2.50, 2.72, 0.95, 1.95, 27, 0.8, ROCKETS, 20, 60, 14, 1.98, 2.34, 2.34, 1.10,
            new Seat(DRIVER, -0.42, 0.85, 0.02, 0, 0), new Seat(CAB, 0.42, 0.85, 0.02, 0, 1), new Seat(CAB, -0.42, 0.84, 0.62, 0, 2), new Seat(CAB, 0.42, 0.84, 0.62, 0, 3));
    /** The workshop of the MONOLITH arsenal: crane, two welding arms, two drones. */
    public static final Spec ANGEL_M = new Spec("angel").body(24000, 400, 85, 1.5).wheels(2, 1.16, 0.66, -4.425, -2.475, 2.475, 4.425).size(-6.05, 6.37, 1.40, 3.05, true).cargo(54, 0.30).role(ANGEL)
            .seats(new Seat(DRIVER, -0.80, 1.83, -5.02, 0, 0), new Seat(CAB, 0.80, 1.83, -5.02, 0, 1), new Seat(CAB, 0.00, 1.83, -4.90, 0, 1));
    /** Tubes of the pod: offsets from its axis. */
    public static final double[][] TUBES = new double[20][];
    static {
        for (int i = 0; i < 20; i++) {
            double a = i == 0 ? 0 : i < 8 ? (i - 1) * 2 * Math.PI / 7 : (i - 8) * 2 * Math.PI / 12, r = i == 0 ? 0 : i < 8 ? 0.110 : 0.212;
            TUBES[i] = new double[]{r * Math.sin(a), r * Math.cos(a)};
        }
    }

    public static final class State extends Rigid {
        public double engine, rpm, steer, shift, roll, load, skid;
        /** Hardest knock against a wall since somebody last asked, m/s. */
        public double hit;
        public int gear;
        public final double[] wheel = new double[8];
        public boolean afloat;
        /** A bike: seconds in the air, how far it has turned over and round since it took off, metres on the back wheel, seconds on its side. */
        public double air, over, round, rode, lying, landed, leapX, leapZ;
        /** What has just been done, until somebody has read it: somersaults (backwards +), turns of 360 degrees, metres on the back wheel, metres of a jump. */
        public int flips, spins;
        public double wheelie, leap;
        /** Highest edge the wheels take: from the water a bank of one block counts from the keel, so more. */
        public double climb = STEP;
        /** Seconds since it last swam, counted down: the bank is climbed to the end, though the nose is out of the water long before the stern. */
        double bank;
        public double forwardSpeed() { return vel.dot(q.forward()); }
    }

    public static final class Input {
        public double drive, turn, grip = 1, strength = 1, cap = 1e9;              // turn + is left; cap: no faster than this, a tool is in the ground
        public boolean brake, engineOn, wet, free, /* the rider pulls at the bars: on the ground up on one wheel, in the air over and round */ trick;
        /** Height of the water surface here, for what can swim. */
        public double water = -1e9;
    }

    private static final double[] GEAR = {0.09, 0.17, 0.28, 0.42, 0.60, 1.05};
    private static final double SAG = 0.10, LOCK = Math.toRadians(36);

    private static double pitched(State s) { V3 f = s.q.forward(); return Math.asin(clamp(f.y, -1, 1)); }

    public static void step(Spec k, State s, Input c, double dt, TankModel.Ground g) {
        double M = k.mass, IX = M * k.ix, IY = M * k.iy, IZ = M * k.iz;
        int n = k.axles.length * 2;
        s.engine = c.engineOn ? Math.min(1, s.engine + dt / 0.7) : Math.max(0, s.engine - dt / 0.4);
        double drive = s.engine >= 1 ? c.drive : 0;
        Tyres odd = s.odd();
        V3 up = s.q.up(), fwd = s.q.forward(), f = new V3(fwd.x, 0, fwd.z).norm(), side = new V3(-f.z, 0, f.x);
        double v = s.vel.dot(f), speed = Math.abs(v), vRev = 32 / 3.6;
        double lock = Math.min(LOCK, Math.atan(Math.max(1.1, Math.min(c.brake ? 7.4 : 6.6, (c.brake ? 7.8 : 6.9) * s.firm)) * k.base() / Math.max(6, v * v)));
        s.steer += clamp(c.turn * lock - s.steer, -2.4 * dt, 2.4 * dt);

        if (s.shift > 0) s.shift -= dt;
        boolean opposing = drive * v < -0.05 && speed > 0.5;
        double pull = 0, foot = 0, best = 0.88 * c.grip;
        if (drive != 0 && !opposing) {
            double top = Math.min(c.cap, odd == null ? drive > 0 ? k.vMax : vRev : Math.min(odd.most(), (drive > 0 ? k.vMax : vRev) * odd.top()));
            pull = drive * Math.min(0.60 * M * G, k.power * c.strength * 0.85 / Math.max(speed, 1.5)) * (s.shift > 0 ? 0.25 : 1) * clamp((top - speed) / 1.5, 0, 1);
        }
        if (opposing || speed > c.cap + 1) foot = 0.85; else if (drive == 0 && !c.brake) foot = c.free ? 0.005 : speed < 1.6 ? 0.7 : 0.022;

        double drag = 0.5 * 1.2 * 1.15 * speed + 14 + (c.wet && k.draught == 0 ? M * 0.9 : 0);
        V3 force = new V3(0, -M * G, 0).add(f.mul(-v * drag)), torque = V3.ZERO;
        double load = 0, slip = 0, near = 9, mus = 0, stand = clamp((up.y - 0.1) / 0.3, 0, 1);
        // at speed the wheels feel a smoothed road: a kerb is a ramp, not a launch pad
        Road road = s.road;
        double pace = Math.hypot(s.vel.x, s.vel.z), hill = Math.atan(road.rise);
        road.keel = s.climb > STEP ? s.pos.y - k.cg : -1e9;
        road.begin(g, pace, k.bike ? 3.0 : 3.4);
        double lean = Math.atan2(fwd.y, up.y), tilt = lean - hill;                              // all the way round, nose up is +; the same against the road it is on
        V3 nrm = k.bike && up.y > 0.3 && (c.trick || Math.abs(tilt) > 0.5) ? road.up : up;      // on one wheel the road still pushes straight away from itself
        double land = -1e9;
        for (int i = 0; i < n; i++) {
            int ax = i / 2;
            boolean rear = ax >= k.steered;
            double sx = i % 2 == 0 ? -k.tx : k.tx, n0 = M * G / n, ks = n0 / SAG;
            V3 r = new V3(sx, -k.cg, k.axles[ax]), rw = s.q.rot(r), p = s.pos.add(rw);
            // two wheels in one line: what lies to the left and right of it does not tip a bike, its rider keeps it upright
            if (!k.bike || i % 2 == 0) land = road.under(i, k.bike ? s.pos.add(s.q.rot(new V3(0, -k.cg, k.axles[ax]))) : p, f, side, k.bike ? 0.06 : 0.11, s.climb, pace, dt);
            double low = odd == null ? 0 : odd.sink(i, s.roll, speed), travel = land - p.y - low, comp = travel + SAG;
            road.take(rw, f, side, land);
            s.wheel[i] = k.bike ? clamp(travel, -0.045, 0.07) : clamp(travel, -SAG - 0.05, 0.16);
            near = Math.min(near, -comp);
            if (comp <= 0) { road.off(i); continue; }
            V3 vp = s.vel.add(s.q.rot(s.omega.cross(r)));
            double vn = vp.dot(road.up), fn = clamp(ks * comp + Math.max(0, comp - 0.26) * ks * (vn > 0 ? 1.2 : 6) - (comp > 0.26 && vn < 0 ? 0.16 : 0.10) * ks * vn, 0, (comp > 0.26 && vn < 0 ? 11 : 3.6) * n0) * stand;
            load += fn;
            double mu = best * (k.snow ? Math.max(0.75, g.grip(p.x, p.z)) : g.grip(p.x, p.z)), soft = g.soft(p.x, p.z) * (k.snow ? 0 : k.tracked ? 0.35 : 1);
            if (odd != null) { mu = best * odd.hold(i, mu / best, soft); soft = odd.drag(i, soft, speed); }
            mus += fn * mu / best;
            double grip = Math.min(fn, 2.0 * n0), a = rear ? 0 : ax == 0 ? s.steer + (odd == null ? 0 : odd.pull(v)) : s.steer * (k.axles[ax] - k.axles[0] - k.base()) / -k.base(), cs = Math.cos(a), sn = Math.sin(a);
            V3 wf = f.mul(cs).add(side.mul(-sn)), ws = side.mul(cs).add(f.mul(sn));
            double vf = vp.dot(wf), vs = (k.tracked ? s.vel : vp).dot(ws), m = M / n;
            double hold = rear && c.brake ? 0.62 : foot, lat = rear && c.brake && speed > 2 ? 0.80 : 1;
            if (c.brake && speed < 1.5) hold = 0.8;
            double fx = pull * (n > 4 ? 1.0 / n : rear ? 0.30 : 0.20) * Math.min(1, grip / n0) - clamp(vf * m / 0.06, -hold * mu * grip, hold * mu * grip) - clamp(vf * m / 0.3, -soft * grip, soft * grip);
            double fy = -clamp(vs * m / 0.06, -mu * lat * grip, mu * lat * grip);
            double sum = Math.hypot(fx, fy), most = mu * grip * 1.08;
            if (sum > most) { double keep = Math.min(Math.abs(fy), most * 0.96), left = Math.sqrt(most * most - keep * keep); fy = Math.signum(fy) * keep; fx = clamp(fx, -left, left); }      // what holds it sideways comes first
            if (speed > 3) slip = Math.max(slip, Math.max(rear && c.brake ? 0.45 : 0, clamp((Math.abs(vs) - 1.1) / 2.5, 0, 1)));
            if (opposing && speed > 6) slip = Math.max(slip, 0.6);
            V3 all = nrm.mul(fn).add(Road.along(wf, nrm).mul(fx)).add(Road.along(ws, nrm).mul(fy));
            force = force.add(all);
            torque = torque.add(new V3(r.x, r.y * 0.62, r.z).cross(s.q.inv(all)));      // anti-roll bars take the rest
        }
        if (k.tracked && load > 0) torque = torque.add(new V3(0, (c.turn * (s.engine >= 1 ? 1 : 0) * 0.95 / (1 + speed * 0.10) - s.omega.y) * IY * 7 * Math.min(1, load / (M * G)), 0));      // one track faster than the other
        // a hull in the water: every corner is pushed up by what it has under the surface, a screw at the back does the rest
        double under = c.water - (s.pos.y - k.cg);
        s.afloat = k.draught > 0 && under > 0.35;
        s.bank = s.afloat ? 3.5 : Math.max(0, s.bank - dt); s.climb = s.bank > 0 ? 2.65 : STEP;                                  // out of a lake: over a bank a block higher than the water
        if (s.afloat) {
            for (int i = 0; i < 4; i++) {
                V3 r = new V3(i % 2 == 0 ? -k.half : k.half, -k.cg, i < 2 ? k.nose * 0.8 : k.tail * 0.8);
                double d = c.water - s.pos.add(s.q.rot(r)).y;
                if (d <= 0) continue;
                double vy = s.vel.add(s.q.rot(s.omega.cross(r))).y, lift = M * G / 4 * Math.min(2.2, d / k.draught) - M / 4 * 2.4 * vy;
                V3 u = new V3(0, Math.max(0, lift), 0);
                force = force.add(u);
                torque = torque.add(new V3(r.x, r.y * 0.2, r.z).cross(s.q.inv(u)));
            }
            V3 lie = s.q.inv(new V3(0, 1, 0)); double deep = Math.min(1, under / k.draught), nose = Math.atan2(-lie.z, lie.y), wing = Math.atan2(lie.x, lie.y), swim = Math.max(0, 1 - Math.abs(v) / 2.9);
            force = force.add(f.mul(drive * M * 1.5 * swim * deep)).add(new V3(-s.vel.x, 0, -s.vel.z).mul(M * 0.42 * deep));
            // whatever way it has fallen in, it comes to lie on its keel
            torque = torque.add(new V3(clamp(-nose * 4, -5, 5) * IX * deep - s.omega.x * IX * 1.6, (c.turn * 0.5 * (drive != 0 || speed > 0.5 ? 1 : 0.35) - s.omega.y) * IY * 1.8 * deep, clamp(-wing * 7, -8, 8) * IZ * deep - s.omega.z * IZ * 1.8));
        }
        s.load = load / (M * G);
        s.feel(load > 1 ? mus / load / 0.88 : s.firm, dt);
        if (!k.tracked && !s.afloat && s.load > 0.25 && speed > 2.5 && !(k.bike && c.trick)) torque = torque.add(new V3(0, s.line(side, v, k.axles[0] + k.base(), c.brake ? 0.20 : 0.045) * IY * Math.min(1, s.load), 0));
        // half out of the water, its wheels on the bank: the wave at its stern and the screw help it over the edge, and it does not stand up on its tail
        if (s.bank > 0 && s.load > 0.08 && drive != 0 && speed < 3 && pitched(s) * drive > 0.05) {
            double a = Math.abs(pitched(s)); if (s.vel.y < 1.3) force = force.add(new V3(0, M * G * 0.42, 0)).add(f.mul(drive * M * 2.2));
            torque = torque.add(new V3(-Math.signum(drive) * clamp((a - 0.5) * 16, 0, 9) * IX - s.omega.x * IX * 1.2, 0, 0));
        }
        road.end(f, side, dt);
        double goal = 0, mean = load > 1 ? mus / load : 1;
        boolean park = foot >= 0.6 || c.brake;
        if (k.bike && c.trick && s.load > 0.05 && up.y > 0.3) goal = drive > 0 && v > 1.2 ? 0.66 : (drive < 0 || c.brake) && v > 4.5 ? -0.46 : 0;
        if (goal != 0) torque = new V3(0, torque.y, torque.z);                                 // the rider holds the balance
        s.skid += (slip - s.skid) * Math.min(1, dt * 10);
        s.vel = s.vel.add(force.mul(dt / M));
        if (!s.afloat) s.vel = s.vel.add(road.ease(f, side, opposing || c.brake ? 0 : drive, park && speed < 4, s.load, mean, k.power / M, v, k.bike ? 0.25 : 0.45).mul(dt));
        if (!s.afloat && !c.free && odd == null) s.vel = s.vel.add(f.mul(Road.over(v, v > 0 ? k.vMax : vRev, mean) * Math.min(1, s.load) * dt));
        if (park && speed < 0.15 && s.load > 0.4 && road.holds(mean)) s.vel = new V3(0, s.vel.y, 0);
        V3 h = new V3(s.omega.x * IX, s.omega.y * IY, s.omega.z * IZ), t = torque.sub(s.omega.cross(h));
        s.omega = s.omega.add(new V3(t.x / IX, t.y / IY, t.z / IZ).mul(dt));
        if (goal != 0) s.omega = new V3(s.omega.x + (clamp((goal - tilt) * 6, -3.2, 3.6) - s.omega.x) * Math.min(1, dt * 14), s.omega.y + (goal > 0 ? (c.turn * 0.9 - s.omega.y) * Math.min(1, dt * 4) : 0), s.omega.z);
        if (stand > 0.9 && goal == 0 && !s.afloat && !(k.bike && c.trick)) road.keep(s, s.load, near + (k.bike ? 0.5 : 0.35), dt);      // dampers hold on to the road over a crest
        if (k.bike) stunts(k, s, c, dt, drive, lean, tilt, speed, near, up);
        boolean air = !k.bike && s.load < 0.05 && !s.afloat && up.y > 0.55 && s.omega.len() < 1.9;                   // thrown by a blast it tumbles like everything else
        if (air) {                                                    // in a jump the nose follows the flight path instead of tumbling
            double want = clamp(Math.atan2(s.vel.y, Math.max(4, speed)), -0.5, 0.4), pitch = Math.asin(clamp(fwd.y, -1, 1)), bank = Math.toRadians(s.q.bankDeg());
            s.omega = new V3(s.omega.x + clamp((want - pitch) * 5 - s.omega.x * 3, -6, 6) * dt, s.omega.y * (1 - 0.6 * dt), s.omega.z * (1 - 3 * dt));
        }
        s.omega = new V3(s.omega.x * (1 - 0.8 * dt), s.omega.y * (1 - (c.turn == 0 && !c.brake && s.load > 0.4 ? 2.5 : 0.15) * dt), s.omega.z * (1 - 1.6 * dt * stand)).clampLen(7);
        double struck = road.walls(s, g, f, side, k.cg, k.corners(), M, IY, s.climb, c.turn, dt);
        if (struck > 0) s.hit = Math.max(s.hit, struck);
        s.pos = s.pos.add(s.vel.mul(dt * s.ready));
        double floor = Math.min(g.y(s.pos.x, s.pos.z), road.at(s.pos.x, s.pos.y, s.pos.z)) + Math.min(0.34, k.cg * 0.6);                 // the belly: nothing falls through the world
        if (s.pos.y < floor && floor - s.pos.y < 2.4 && s.vel.y < 0) {
            if (s.vel.y < -9) s.hit = Math.max(s.hit, -s.vel.y * 0.9);
            s.pos = new V3(s.pos.x, floor, s.pos.z); s.vel = new V3(s.vel.x * 0.98, 0, s.vel.z * 0.98);
        }
        s.q = s.q.mul(Quat.fromOmega(s.omega, dt)).normalize();

        v = s.vel.dot(f); speed = Math.abs(v);
        if (!(c.brake && speed > 2)) s.roll += v * dt / k.R;
        if (s.shift <= 0 && drive >= 0) {
            if (s.gear < 5 && speed > GEAR[s.gear] * k.vMax * 0.95 && drive > 0) { s.gear++; s.shift = 0.16; }
            else if (s.gear > 0 && speed < GEAR[s.gear - 1] * k.vMax * 0.66) s.gear--;
        }
        double rpm = s.engine < 1 ? 0.25 * s.engine : 0.22 + 0.78 * clamp(speed / (GEAR[s.gear] * k.vMax), 0, 1);
        if (drive != 0) rpm = Math.max(rpm, 0.42);
        s.rpm += (rpm - s.rpm) * Math.min(1, dt * 7);
    }

    /** In the air a bike does what its rider wants, comes round by itself when he lets go, and what came of it is counted when it lands. */
    private static void stunts(Spec k, State s, Input c, double dt, double drive, double lean, double tilt, double speed, double near, V3 up) {
        if (s.load < 0.05) {
            if (s.air == 0) { s.over = s.round = 0; s.leapX = s.pos.x; s.leapZ = s.pos.z; }
            s.air += dt;
            if (c.trick && near > 0.12) {
                double wx = drive * -6.2, wy = drive == 0 ? c.turn * 6.0 : c.turn * 2.5, q = Math.min(1, dt * 9);
                s.omega = new V3(s.omega.x + (wx - s.omega.x) * q, s.omega.y + (wy - s.omega.y) * q, s.omega.z * (1 - 4 * dt));
            } else {
                double want = clamp(Math.atan2(s.vel.y, Math.max(4, speed)), -0.16, 0.4), off = Math.IEEEremainder(want - lean, 2 * Math.PI);
                if (Math.abs(s.omega.x) > 2.5 && Math.abs(off) > 1.6 && off * s.omega.x < 0) off += Math.signum(s.omega.x) * 2 * Math.PI;      // more than half way over: on, not back
                s.omega = new V3(s.omega.x + clamp(clamp(off * 6, -6.2, 6.2) - s.omega.x, -26 * dt, 26 * dt), s.omega.y * (1 - 2.5 * dt), s.omega.z * (1 - 4 * dt));
            }
            s.over += s.omega.x * dt; s.round += s.omega.y * dt;
        } else if (s.load > 0.25) {
            if (s.air > 0.3 && up.y > 0.5) {
                s.flips = (int) Math.round(s.over / (2 * Math.PI)); s.spins = (int) Math.round(Math.abs(s.round) / (2 * Math.PI)); s.leap = Math.hypot(s.pos.x - s.leapX, s.pos.z - s.leapZ);
            }
            if (s.air > 0.25) s.landed = 0.7;
            s.air = 0;
            if (tilt > 0.34 && speed > 1.5) s.rode += speed * dt;
            else if (tilt < 0.22 && s.rode > 0) { s.wheelie = s.rode; s.rode = 0; }
        }
        // back on its wheels the rider catches the blow with his legs
        s.landed = Math.max(0, s.landed - dt);
        if (s.load >= 0.05 && !c.trick) {
            double far = Math.abs(tilt) - (s.landed > 0 ? 0.55 : 0.95);
            s.omega = new V3(s.omega.x * (s.landed > 0 ? 1 - Math.min(0.5, 8 * dt) : 1) - (far > 0 && up.y > 0 ? Math.signum(tilt) * far * 45 * dt : 0), s.omega.y, s.omega.z);
        }
        // on its side: a moment to be ashamed, then it stands again
        s.lying = up.y < 0.35 && s.vel.len() < 3.5 ? s.lying + dt : 0;
        if (s.lying > 1.1) { V3 f = s.q.forward(); s.q = Quat.fromYawPitchRoll(Math.hypot(f.x, f.z) < 0.2 ? 0 : (float) Math.toDegrees(Math.atan2(-f.x, f.z)), 0, 0); s.omega = V3.ZERO; s.vel = V3.ZERO; s.pos = s.pos.add(new V3(0, 0.35, 0)); s.lying = 0; s.air = 0; }
    }

    /** A point of the weapon (metres above ground, behind the centre, pointing forward) with the mount as it is now, world. */
    public static V3 onGun(Spec k, State s, double az, double el, double x, double y, double z) {
        double ce = Math.cos(el), se = Math.sin(el), dy = y - k.hingeY, dz = z - k.hingeZ, y1 = k.hingeY + dy * ce - dz * se, z1 = dy * se + dz * ce + k.hingeZ - k.pivotZ, ca = Math.cos(az), sa = Math.sin(az);
        return s.pos.add(s.q.rot(new V3(x * ca + z1 * sa, y1 - k.cg, -x * sa + z1 * ca + k.pivotZ)));
    }
    public static V3 bore(State s, double az, double el) {
        double ce = Math.cos(el);
        return s.q.rot(new V3(-Math.sin(az) * ce, Math.sin(el), -Math.cos(az) * ce));
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    private Pickup() { }
}
