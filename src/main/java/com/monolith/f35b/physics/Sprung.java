package com.monolith.f35b.physics;

/**
 * The sprung part of a vehicle that somebody else leads along a line: where it goes is given, what its hull does on the way is its own.
 *
 * The hull sits on the same springs and dampers that carry it when a player drives (see {@link Rig} and {@link TankModel}): it squats
 * when it pulls away and dives when it brakes, leans out of a bend, nods over every bump as its axles meet it one after the other, and
 * rocks when something leaves its launcher. The wheels stay on the road; how far each has come up into the hull is in {@link #travel}.
 *
 * MODEL axes as everywhere: +X right, +Y up, -Z nose. Nothing here touches Minecraft.
 */
public final class Sprung {
    /** Where every wheel stands under the middle of the hull: to the right, to the rear. */
    private final double[] x, z;
    /** Spring and damper of every wheel, N/m and N s/m, and what it carries standing still, N. */
    private final double[] k, c, n0;
    private final double mass, ix, iz, lever, down, most;
    /** The hull from where it stands still: up (m), nose up and right side up (rad), and how fast each of them goes. */
    public double heave, pitch, roll, vHeave, vPitch, vRoll;
    /** How far every wheel has come up into the hull from where it stands still, m. */
    public final double[] travel;
    /** How far it has come along its line, m: the road is not smooth, and it is the same road for every axle. */
    public double way;

    /**
     * @param lever how high the middle of its weight lies over the road, m
     * @param down  how far a wheel hangs out when nothing presses on it, and
     * @param most  how far it can come up, m
     */
    public Sprung(double mass, double ix, double iz, double lever, double[] x, double[] z, double[] k, double[] c, double[] n0, double down, double most) {
        this.mass = mass; this.ix = ix; this.iz = iz; this.lever = lever; this.x = x; this.z = z; this.k = k; this.c = c; this.n0 = n0; this.down = down; this.most = most;
        travel = new double[x.length];
    }

    /** A wheeled launcher or lorry: two wheels an axle, each carrying its share on the spring the driving model gives it. */
    public static Sprung of(Rig.Spec s) {
        int n = s.axle.length * 2; double[] x = new double[n], z = new double[n], k = new double[n], c = new double[n], n0 = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = i % 2 == 0 ? -s.wheelX : s.wheelX; z[i] = s.axle[i / 2]; n0[i] = s.mass * Dynamics.G * s.share[i / 2] / 2;
            k[i] = n0[i] / Rig.SAG; c[i] = Rig.DAMP * k[i];
        }
        return new Sprung(s.mass, s.ix, s.iz, s.cg, x, z, k, c, n0, Rig.SAG, 0.26);
    }
    /** A tank: six road wheels a side on the springs of its kind. */
    public static Sprung of(TankModel.Spec s) {
        double[] x = new double[12], z = new double[12], k = new double[12], c = new double[12], n0 = new double[12];
        for (int i = 0; i < 12; i++) { x[i] = i < 6 ? -s.trackX : s.trackX; z[i] = s.wheelZ[i % 6]; k[i] = s.k; c[i] = s.c; n0[i] = s.mass * Dynamics.G / 12; }
        return new Sprung(s.mass, s.ix, s.iz, s.cg, x, z, k, c, n0, s.sag, 0.26);
    }

    /** Standing still on level ground, as if it had stood there for an hour. */
    public void rest() { heave = pitch = roll = vHeave = vPitch = vRoll = 0; java.util.Arrays.fill(travel, 0); }

    /** Something has left it or hit it: a push on the hull, N s, straight down through a point so far to the rear of its middle. */
    public void kick(double push, double behind) {
        vHeave -= push / mass; vPitch += behind * push / ix;             // a push down behind the middle lifts the nose
    }

    /**
     * @param forward how hard it is made to gain speed, m/s2 (less than nothing: it brakes)
     * @param left    how hard it is pulled to the left by the bend it takes, m/s2
     * @param speed   how fast it goes along its line, m/s
     * @param rough   how rough the road is: 1 a road, more for a track through a wood, nothing for a floor
     * @param stiff   0..1: how much of its weight stands on its legs instead of its wheels: then it does not move at all
     */
    public void step(double dt, double forward, double left, double speed, double rough, double stiff) {
        int sub = Math.max(1, (int) Math.ceil(dt / 0.0125)); double h = dt / sub;
        for (int n = 0; n < sub; n++) {
            way += speed * h;
            double f = 0, tx = mass * lever * forward, tz = -mass * lever * left;
            for (int i = 0; i < x.length; i++) {
                double at = way - z[i], road = rough * bump(at, x[i] < 0), roadV = rough * (bump(at + 0.05, x[i] < 0) - bump(at - 0.05, x[i] < 0)) / 0.1 * speed;
                double body = heave - z[i] * pitch + x[i] * roll, bodyV = vHeave - z[i] * vPitch + x[i] * vRoll;
                double squeeze = road - body, force = Math.max(-n0[i], k[i] * squeeze + c[i] * (roadV - bodyV));       // a wheel can let go of the road, it cannot pull the hull down
                if (squeeze > most) force += (squeeze - most) * k[i] * 6;                                              // on the stop
                f += force; tx += -z[i] * force; tz += x[i] * force;
                travel[i] = Math.max(-down, Math.min(most, squeeze));
            }
            vHeave += f / mass * h; vPitch += tx / ix * h; vRoll += tz / iz * h;
            if (stiff > 0) { double hold = 1 - Math.min(1, stiff * 30 * h); vHeave *= hold; vPitch *= hold; vRoll *= hold; heave *= hold; pitch *= hold; roll *= hold; }
            heave += vHeave * h; pitch += vPitch * h; roll += vRoll * h;
        }
    }

    /** The road under a wheel so far along the line, m: a few long and short waves that never repeat, not the same under the left wheels as under the right. */
    public static double bump(double at, boolean leftSide) {
        double p = leftSide ? 0 : 1.7;
        return 0.011 * Math.sin(at * 0.37 + p) + 0.008 * Math.sin(at * 0.86 + 2.1 * p + 1.3) + 0.005 * Math.sin(at * 2.03 + 0.4 - p) + 0.003 * Math.sin(at * 4.7 + 2.2 + 3 * p);
    }
}
