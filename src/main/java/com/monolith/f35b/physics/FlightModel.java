package com.monolith.f35b.physics;

/**
 * Six-degree-of-freedom flight model for the F-35B Lightning II.
 *
 * Works in SI units and in two frames:
 *   MODEL axes  +X right, +Y up, -Z nose      (what the renderer and the quaternion use)
 *   AERO axes   +X nose,  +Y right, +Z down   (what every aerodynamic coefficient is defined in)
 *
 * Nothing here touches Minecraft, so it can be run and tuned standalone.
 */
public final class FlightModel {

    // ---------------------------------------------------------------- airframe
    /** Legacy defaults, kept so FlightState has something to initialise with. */
    public static final double MASS_EMPTY  = 14651;    // kg
    public static final double FUEL_MAX    = 6125;     // kg internal
    public static final double S_WING      = 42.7;     // m^2
    public static final double SPAN        = 10.7;     // m
    public static final double MAC         = 4.27;     // m
    public static final double IXX = 22000, IYY = 165000, IZZ = 180000;   // kg m^2

    public static final double T_MIL      = 125000;    // N, F135-PW-600 military power
    public static final double T_AB       = 191000;    // N, max afterburner
    public static final double T_LIFTFAN  = 89000;     // N, Rolls-Royce LiftSystem fan
    public static final double T_ROLLPOST = 17000;     // N per side
    public static final double NOZZLE_MAX_DEG = 95.0;  // three-bearing swivel module

    public static final double NZ_MAX = 7.0, NZ_MIN = -2.0;
    /** Seconds the computer takes at most to put the jet back on its path after a figure flown beyond the stall. */
    public static final double FIGURE = 9.0;
    // The law beyond the stall, for the jets that vector their thrust. The nose goes up at POST_RATE rad/s: fast enough that the wing
    // has thrown the jet upwards for a third of a second only, which is what keeps a Cobra on its line. It comes back at BACK_RATE.
    static final double POST_RATE = 2.0, POST_GAIN = 3.2, BACK_GAIN = 2.4, BACK_RATE = 1.45;
    // Afterwards: how hard the path is pulled back to where it was, the least load that is used for it, how fast the nose follows
    static final double PATH_GAIN = 1.1, PATH_DOWN = -0.4, PATH_NOSE = 2.5;
    // The wings are held as they lay; the figure is ended for the pilot when the path has sunk SINK rad or the nose is past OVER rad
    static final double LEAN_GAIN = 3.0, LEAN_BACK = 2.5, SINK = 0.10, OVER = 2.18;
    // With the wing made to let go, the flow is gone within SHED_WIDE rad past the stall instead of 0.30, and what is left lifts like a plate of SHED_PLATE; it takes a quarter of a second
    static final double SHED_WIDE = 0.14, SHED_PLATE = 0.90, SHED_RATE = 4.0;
    public static final double ALPHA_LIM = Math.toRadians(20.0);
    public static final double ALPHA_LIM_HI = Math.toRadians(50.0);
    public static final double G = 9.80665;
    /** Metres of real atmosphere per Minecraft block of height. */
    public static double ALT_SCALE = 25.0;
    public static double SEA_LEVEL = 63.0;
    /**
     * At speed the world goes by slower than the airspeed says, so that a loop fits under the sky
     * and chunks have time to load. Exactly 1:1 below 50 m/s: hover, taxi and touchdown are true.
     */
    public static double FAST_SCALE = 0.45;
    public static double worldScale(double v) { return 1 - (1 - FAST_SCALE) * smooth((v - 50.0) / 110.0); }
    /** The lift doors stay shut above this speed, m/s. */
    /** From the hover into flight: how hard it is pushed, m/s2. */
    static final double AWAY = 19.0;
    /** And from flight into the hover: how hard it brakes, m/s2. */
    static final double BACK = 11.0;
    public static final double STOVL_MAX_V = 125.0;

    // aerodynamic coefficients
    static final double CL0 = 0.04, CLA = 4.1, A_STALL = Math.toRadians(21.5);
    static final double CD0 = 0.0205, OSWALD_K = 0.158;
    static final double CD_GEAR = 0.0235, CD_BAY = 0.0140, CD_CANOPY = 0.060;
    // elevator/rudder are signed as PILOT COMMANDS: +elevator = nose up, +rudder = nose right
    static final double CM0 = 0.015, CMA = -0.055, CM_DE = 0.90, CM_Q = -9.5;
    static final double CL_DA = 0.055, CL_P = -0.42, CL_BETA = -0.085;
    static final double CN_DR = 0.100, CN_R = -0.33, CN_BETA = 0.145, CN_DA = -0.010;
    static final double CY_BETA = -1.10;

    // gear geometry, AERO axes, metres from the CG
    static final V3 GEAR_NOSE = new V3(4.63, 0.00, 1.13);
    static final V3 GEAR_LEFT = new V3(-1.75, -1.88, 1.13);
    static final V3 GEAR_RIGHT = new V3(-1.75, 1.88, 1.13);
    static final double IDLE_N1 = 0.14;
    /** Fan force that balances one newton of downward nozzle thrust about the CG. */
    static final double SPLIT = 4.00 / 3.60;
    static final double WHEEL_R = 0.38;
    static final double BELLY_CLEARANCE = 0.95;   // CG height when the belly is on the deck
    static final double GEAR_K = 420000, GEAR_C = 95000, GEAR_MAX = 900000;

    // STOVL lift points. Arms are set so that full fan thrust and full nozzle thrust balance
    // about the CG exactly, as they do on the real jet; the FCS trims pitch by shifting the split.
    static final V3 NOZZLE_POS = new V3(-4.00, 0, 0.10);
    static final V3 FAN_POS = new V3(3.60, 0, 0);
    static final V3 RP_LEFT = new V3(-0.4, -4.0, 0.6), RP_RIGHT = new V3(-0.4, 4.0, 0.6);

    /** The world the aircraft can hit. Implemented by the Minecraft entity; flat for tests. */
    public interface Ground {
        /** Height of the first solid surface under (x, z), in metres. Very negative if none. */
        double surfaceY(double x, double z);
        /** True if that world point is inside something solid. */
        default boolean solid(double x, double y, double z) { return y <= surfaceY(x, z); }
        /** 1 = dry concrete, 0.12 = blue ice. */
        default double grip(double x, double z) { return 1; }
        /** True if what lies on top there is water or another liquid: nothing to roll on. */
        default boolean water(double x, double z) { return false; }
    }

    // ------------------------------------------------------------ frame helpers
    public static V3 toAero(V3 m)  { return new V3(-m.z, m.x, -m.y); }
    public static V3 toModel(V3 a) { return new V3(a.y, -a.z, -a.x); }

    static double smooth(double t) { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    static double clamp(double v, double lo, double hi) { return v < lo ? lo : (v > hi ? hi : v); }

    static double approach(double cur, double target, double rate, double dt) {
        double d = target - cur, m = rate * dt;
        if (Math.abs(d) <= m) return target;
        return cur + Math.signum(d) * m;
    }

    // ===========================================================================
    public static void step(Airframe af, FlightState s, Controls c, double dt, Ground ground) {
        if (dt <= 0) return;
        if (!s.finite()) { s.vel = V3.ZERO; s.omega = V3.ZERO; s.q = Quat.ID; }

        final double mass = af.massEmpty + Math.max(0, s.fuel);

        // ---------------------------------------------------------- actuators
        s.gear   = approach(s.gear, c.gearUp && !s.onGround && !af.fixedGear ? 0 : 1, 1.0 / 5.0, dt);
        s.bays   = approach(s.bays, c.baysOpen ? 1 : 0, 1.0 / 1.6, dt);
        s.canopy = approach(s.canopy, c.canopyOpen ? 1 : 0, 1.0 / 2.6, dt);
        double thrCmd = clamp(c.throttle, 0, 1);
        // engine start: the spool has to come up to idle before the throttle does anything
        s.engine = approach(s.engine, c.engineOn && s.fuel > 0 ? 1 : 0, 1.0 / 7.0, dt);
        double nCmd = s.engine < 1 ? IDLE_N1 * s.engine : IDLE_N1 + (1 - IDLE_N1) * thrCmd;

        // ---------------------------------------------------------- atmosphere
        // Minecraft tops out around y=320, so one block of altitude is treated as ALT_SCALE
        // metres of real atmosphere. Climbing then actually buys you thin air and speed.
        double alt = Math.max(0, s.pos.y - SEA_LEVEL) * ALT_SCALE;
        double rho = 1.225 * Math.exp(-alt / 8500.0);
        double sos = 340.3 - 0.0038 * Math.min(alt, 11000);

        // ------------------------------------------------------- flow geometry
        V3 airV = s.vel.sub(s.wind);                    // the wing only knows the air, not the ground
        V3 vBodyModel = s.q.inv(airV);
        V3 vb = toAero(vBodyModel);                     // u fwd, v right, w down
        double V = airV.len();
        double u = vb.x, vLat = vb.y, w = vb.z;
        double alpha = (V > 0.6) ? Math.atan2(w, Math.abs(u) < 0.5 ? 0.5 * Math.signum(u == 0 ? 1 : u) : u) : 0;
        double beta = (V > 0.6) ? Math.asin(clamp(vLat / Math.max(V, 1e-3), -1, 1)) : 0;
        if (u < 0) alpha = Math.atan2(w, u);            // flying backwards: let it go past 90 deg
        double qbar = 0.5 * rho * V * V;
        double mach = V / sos;

        double p = s.omega.x, qr = s.omega.y, r = s.omega.z;

        // ------------------------------------------------------------- the FCS
        V3 gAero = toAero(s.q.inv(new V3(0, -G, 0)));
        double nzHold = gAero.z / G;                    // nz that keeps the current flight path
        double alphaLim = c.highAlpha ? af.alphaLimHi : af.alphaLim;
        double elevCmd, ailCmd, rudCmd;
        // how much of the control task the STOVL lift system has taken over
        double conv = smooth(s.fanRpm);
        boolean leavingHover = conv > 0 && c.stovlLever <= 0.5;
        double hoverAuth = conv * clamp(((leavingHover ? 125.0 : 85.0) - V) / 30.0, 0, 1);

        // With the limiter held off, a vectoring jet hands pitch straight to the pilot. The Cobra is
        // flown by hand: pull, let go, and the computer brings the nose back down and the path back
        // to where it was. Only inside the corridor, though: faster than that the wing would load the
        // airframe beyond its limit on the way up, and holding the limiter off just moves the limit.
        double gamma = V > 15 ? Math.asin(clamp(airV.y / V, -1, 1)) : 0;
        boolean corridor = corridor(af, qbar, mass);
        boolean pull = c.fcsOn && c.highAlpha && af.hasTvc() && Math.abs(c.pitch) > 0.1 && s.nozzle < 0.02 && !s.onGround;
        if (Math.abs(c.pitch) <= 0.1) s.spent = false;                          // the stick is back in the middle: the next pull is a new figure
        // out of speed with the nose still up, falling through its path or the nose too far over: the computer ends the figure itself, whatever the pilot holds
        if (pull && s.figure > 0 && alpha > af.alphaLim && (V < af.slow * 0.9 || gamma < s.pathKept - SINK || alpha > OVER)) s.spent = true;
        boolean post = pull && !s.spent && (corridor || s.figure > 0);
        double lean = s.q.right().y;
        if (post) { if (s.figure <= 0) { s.pathKept = gamma; s.pathFrom = s.pos; s.leanKept = Math.abs(lean) < 0.35 ? lean : 0; } s.figure = FIGURE; }
        else if (s.figure > 0) {
            // the pilot has let go: it is the computer's now, until he takes the stick again or it is back on its path
            // a key let go is a stick that takes a fifth of a second to come back to the middle; one that is still held after that is a pilot flying
            // Until the nose is back down it stays the computer's whatever the stick says: a pilot who flies by pointing has his stick pushed over all the while
            boolean taken = Math.abs(c.pitch) > 0.1 && !s.spent && s.figure < FIGURE - 0.4 && Math.abs(alpha) < af.alphaLim;
            boolean away = Math.abs(alpha) < af.alphaLim && (Math.abs(lean - s.leanKept) > 0.5 || Math.abs(c.roll) > 0.3);      // banked or rolling: he is flying something else
            s.figure = taken || away || s.onGround || hoverAuth > 0 ? 0 : Math.max(0, s.figure - dt);
        }
        boolean direct = !c.fcsOn || post;
        // For the figure the wing is made to let go: a wing that hangs on to the flow on the way up throws the jet off its line.
        // It stays so until the nose is back down, and in ordinary flight nothing of it is there.
        s.shed = approach(s.shed, post && c.pitch > 0 || s.figure > 0 && alpha > af.alphaLim ? 1 : 0, SHED_RATE, dt);
        // back from a figure and too slow to fly: the engines go to full dry power by themselves and stay there until it flies again
        if (s.figure > 0 && !post && s.engine >= 1) nCmd = Math.max(nCmd, IDLE_N1 + (1 - IDLE_N1) * clamp((af.slow * 1.25 - V) / (af.slow * 0.15), 0, 1));
        if (!direct) {
            // --- pitch: load-factor command, flight-path hold with the stick centred
            double stick = s.spent && s.figure > 0 ? 0 : clamp(c.pitch, -1, 1);
            double nzCmd = nzHold + (stick >= 0 ? stick * (af.nzMax - nzHold) : stick * (nzHold - af.nzMin));
            // running out of speed: let the nose come down by itself instead of hanging on to a stall
            if (hoverAuth < 0.05 && !s.onGround && s.q.up().y > 0 && s.q.forward().y > -0.1)
                nzCmd -= 0.7 * clamp((af.slow - V) / (af.slow * 0.2857), 0, 1) * (1 - 0.5 * Math.max(0, stick));
            // angle-of-attack limiter
            double over = Math.abs(alpha) - alphaLim;
            if (over > 0) nzCmd -= Math.signum(alpha) * over * 26.0;
            nzCmd = clamp(nzCmd, af.nzMin, af.nzMax);
            double Vq = Math.max(V, af.slow * 0.643);
            double qCmd = (nzCmd * G - gAero.z) / Vq;
            qCmd = clamp(qCmd, -1.2, 1.2);
            if (s.figure > 0) {
                // back from beyond the stall: first the nose to the path, as fast as it went up, then the path to where it was
                double rest = af.alphaLim * 0.55;
                if (alpha > af.alphaLim) qCmd = Math.min(qCmd, -clamp(BACK_GAIN * (alpha - rest), 0, BACK_RATE));
                else {
                    // the load that bends the path back, the angle of attack that gives this load at this speed, and the nose put there
                    // above its old line it comes down to it, never the other way: height is bought with speed, and it has none to spare.
                    // Too slow to fly level at all, it lets the path sink and takes the speed that gives
                    double line = s.pathFrom.y + Math.tan(s.pathKept) * Math.hypot(s.pos.x - s.pathFrom.x, s.pos.z - s.pathFrom.z);
                    double poor = clamp((af.slow * 0.95 - V) / (af.slow * 0.25), 0, 1);
                    double want = s.pathKept + clamp((line - s.pos.y) / (Vq * 2.5), -0.14, 0) * clamp((s.figure - 1.0) / 1.5, 0, 1) - 0.30 * poor;
                    double nzD = clamp(Math.cos(gamma) + PATH_GAIN * (want - gamma) * Vq / G, PATH_DOWN, 2.4);
                    double aD = clamp((nzD * mass * G / Math.max(qbar * af.wingArea, 1) - af.cl0 - 0.30 * s.lef) / af.clAlpha, -0.06, af.alphaLim * (0.9 - 0.45 * poor));
                    qCmd = clamp((nzD - Math.cos(gamma)) * G / Vq + PATH_NOSE * (aD - alpha), -1.2, 1.2);
                }
            }
            double err = qCmd - qr;
            if (s.figure > 0 && alpha > af.alphaLim) s.pitchIntegral = 0;       // the nose is being thrown back: nothing to trim yet
            else s.pitchIntegral = clamp(s.pitchIntegral + err * dt * 1.4, -0.9, 0.9);
            elevCmd = clamp(2.6 * err + s.pitchIntegral, -1, 1);

            // --- roll: rate command
            double pMax = Math.toRadians(af.rollRateMaxDeg) * clamp(qbar / af.pMaxQbar, 0.18, 1.0);
            double pCmd = clamp(c.roll, -1, 1) * pMax;
            // stick centred and nearly level: hold the wings level instead of drifting off
            double bank = Math.toRadians(s.q.bankDeg());
            if (Math.abs(c.roll) < 0.05 && Math.abs(bank) < 0.21) pCmd = -bank * 1.2;
            if (s.figure > 0 && Math.abs(c.roll) < 0.05 && (alpha > af.alphaLim || Math.abs(bank) >= 0.21)) pCmd = clamp(LEAN_BACK * (lean - s.leanKept), -pMax, pMax);
            ailCmd = clamp(4.5 * (pCmd - p) / Math.max(pMax, 0.4), -1, 1);

            // --- yaw: turn coordination plus a yaw damper, pedals bias the sideslip target
            // sideslip to the right of the nose is cured by yawing right, hence the plus sign
            rudCmd = V > 25 ? clamp(5.0 * (beta + clamp(c.yaw, -1, 1) * Math.toRadians(12.0)) - 1.6 * r, -1, 1)
                            : clamp(c.yaw, -1, 1);
            if (s.onGround) { s.pitchIntegral = 0; elevCmd = clamp(c.pitch, -1, 1); ailCmd = clamp(c.roll, -1, 1); }
        } else if (c.highAlpha && af.hasTvc()) {
            // post-stall law: the stick asks for a pitch rate, fading out near 115 degrees of AoA
            double room = c.pitch > 0 ? clamp((Math.toRadians(115) - alpha) / 0.7, 0, 1) : 1;
            elevCmd = clamp(POST_GAIN * (clamp(c.pitch, -1, 1) * POST_RATE * room - qr), -1, 1);
            ailCmd = clamp(clamp(c.roll, -1, 1) - 1.2 * p + (Math.abs(c.roll) < 0.05 ? LEAN_GAIN * (lean - s.leanKept) : 0), -1, 1);
            rudCmd = clamp(clamp(c.yaw, -1, 1) - 1.6 * r + 1.5 * beta, -1, 1);
            s.pitchIntegral = 0;
        } else {
            // direct link. A relaxed-stability jet without the computers is a handful: that is the point.
            elevCmd = clamp(c.pitch, -1, 1) * 0.42;
            ailCmd = clamp(c.roll, -1, 1) * 0.75;
            rudCmd = clamp(c.yaw, -1, 1) * 0.80;
            s.pitchIntegral = 0;
        }

        // in the hover the lift system flies the jet; hand the surfaces over gradually
        double aeroAuth = 1.0 - hoverAuth;
        elevCmd *= aeroAuth; ailCmd *= aeroAuth; rudCmd *= aeroAuth;
        if (hoverAuth > 0.3) s.pitchIntegral *= Math.max(0, 1 - 3 * dt);

        // surface actuators (rate limited, like real hydraulics)
        s.elevator = approach(s.elevator, elevCmd, 4.5, dt);
        s.aileron = approach(s.aileron, ailCmd, 5.0, dt);
        s.rudder = approach(s.rudder, rudCmd, 4.0, dt);
        // leading-edge flaps and flaperons are scheduled with AoA, as on the real jet
        double lefCmd = clamp(Math.abs(alpha) / Math.toRadians(25.0), 0, 1) * Math.signum(alpha == 0 ? 1 : alpha);
        s.lef = approach(s.lef, clamp(lefCmd, 0, 1), 1.6, dt);
        s.flaps = approach(s.flaps, (s.gear > 0.5 && V < af.slow * 1.571) ? 1 : 0, 0.5, dt);

        // ------------------------------------------------------------ lift/drag
        double aa = Math.abs(alpha);
        double sep = Math.exp(-Math.pow(Math.max(0, aa - af.aStall) / (0.30 - (0.30 - SHED_WIDE) * s.shed), 2));   // 1 = attached
        double clLin = af.cl0 + af.clAlpha * alpha + 0.30 * s.lef + 0.45 * s.flaps;
        double clPlate = (af.clMaxPlate - Math.max(0, af.clMaxPlate - SHED_PLATE) * s.shed) * Math.sin(2 * alpha);
        double cl = sep * clLin + (1 - sep) * clPlate;

        double cd = af.cd0 + af.oswaldK * cl * cl
                  + af.cdGear * s.gear + af.cdBay * s.bays + af.cdCanopy * s.canopy
                  + 1.25 * Math.sin(alpha) * Math.sin(alpha) * (1 - sep)
                  + 0.012 * Math.abs(s.flaps);
        // transonic drag rise: a bump around M1.08 that falls away again once supersonic
        double peak = Math.exp(-Math.pow((mach - 1.08) / 0.30, 2));
        cd += (0.044 * peak + 0.015 * clamp(mach - 1.0, 0, 1.4)) * af.wave;
        cd += 0.35 * Math.abs(Math.sin(beta));
        if (c.brake && !s.onGround) cd += 0.07;             // speed brake: the surfaces work against each other
        if (c.stovlLever > 0.5) cd += 0.09 * conv;       // doors and fan intake standing in the airflow

        // ground effect
        double agl = s.pos.y - ground.surfaceY(s.pos.x, s.pos.z);
        if (agl < af.span && agl > -5) cl *= 1.0 + 0.22 * (1.0 - Math.max(0, agl) / af.span);

        // rollout: with the throttle closed the flaperons dump lift, weight goes on the wheels
        s.dump = approach(s.dump, s.onGround && thrCmd < 0.3 && c.pitch < 0.3 ? 1 : 0, 2.5, dt);
        cl *= 1 - 0.75 * s.dump;
        cd += 0.10 * s.dump * (c.brake ? 1 : 0.3);

        double L = qbar * af.wingArea * cl;
        double D = qbar * af.wingArea * cd;
        double Yf = qbar * af.wingArea * af.cyBeta * beta;

        double ca = Math.cos(alpha), sa = Math.sin(alpha);
        double Fx = -D * ca + L * sa;
        double Fy = Yf;
        double Fz = -D * sa - L * ca;

        // ---------------------------------------------------------- powerplant
        double rhoRatio = rho / 1.225;
        boolean ab = c.afterburner && s.fuel > 0 && s.engine >= 1 && s.fanRpm < 0.05;
        double tMax = (ab ? af.thrustAb : af.thrustMil) * (0.35 + 0.65 * rhoRatio);
        double ramRecovery = 1.0 + 0.30 * clamp(mach, 0, 2.0);   // inlet ram rise with speed
        if (af.prop > 0) tMax = Math.min(af.thrustMil, af.prop * (0.35 + 0.65 * rhoRatio) / Math.max(V, 1)) / ramRecovery;     // the faster the air already runs, the less a propeller adds
        double power = Math.pow(clamp((s.n1 - 0.10) / 0.90, 0, 1), 1.3);
        double thrust = tMax * power * ramRecovery * (s.fuel > 0 ? 1 : 0) * (1 - 0.55 * s.damage);

        // ------------------------------------------------- STOVL conversion law
        // One switch. The sequence is doors -> fan -> nozzle, and back. The computer keeps the
        // climb rate the pilot asks for through the whole conversion, so there is no sag or jump.
        V3 vH = new V3(s.vel.x, 0, s.vel.z);
        V3 nose = s.q.forward(); nose = new V3(nose.x, 0, nose.z).norm();
        double uH = vH.dot(nose), vR = vH.dot(new V3(-nose.z, 0, nose.x));
        double phiT = 0, thetaT = 0, tLift = 0;
        double climb = clamp(c.climb, -1, 1);
        if (af.hasLiftSystem()) {
            boolean run = s.engine >= 1 && s.fuel > 0;
            boolean rest = af.tilt && s.onGround;                       // propellers as long as a house: standing on its wheels it holds them up
            if (rest) s.doors = 1;
            boolean want = run && (c.stovlLever > 0.5 && (V < STOVL_MAX_V || s.doors > 0) || rest);
            boolean leaving = !want && s.fanRpm > 0;
            boolean needLift = leaving && !s.onGround && s.nozzle > 0.02;
            s.doors = approach(s.doors, want || s.fanRpm > 0.03 ? 1 : 0, want ? 1.0 / 1.5 : 1.0 / 1.2, dt);
            s.fanRpm = approach(s.fanRpm, (want && s.doors > 0.85) || needLift ? 1 : 0, want ? 1.0 / 1.8 : 1.0 / 0.9, dt);
            s.hoverMode = want || needLift;

            double tCap = af.stovlThrust * (1 - 0.5 * s.damage) * (run ? 1 : 0);
            double gain = 1.0 + SPLIT;
            double height = s.pos.y - ground.surfaceY(s.pos.x, s.pos.z) - (af.gearLeft.z + af.wheelR);
            double vsT = climb > 0 ? climb * 5.0 : climb * 3.5;
            if (climb < 0) vsT = Math.max(vsT, -0.7 - 0.30 * Math.max(0, height));   // soft last metres
            if (needLift) { vsT = 2.0 + 3.0 * climb; tCap *= 1.2; }
            double aeroUp = s.q.rot(toModel(new V3(Fx, Fy, Fz))).y;
            double tilt = Math.max(0.6, s.q.up().y);
            double fv = (mass * (G + clamp(1.4 * (vsT - s.vel.y), -3.5, 4.0)) - aeroUp) / tilt;
            // weight goes onto the wheels after touchdown and comes off them again on demand
            s.settle = approach(s.settle, s.onGround && climb <= 0 && !needLift ? 1 : 0, climb > 0 ? 1.2 : 0.9, dt);
            fv *= 1 - 0.92 * s.settle;
            fv = Math.max(0, fv);

            double uT = c.pitch < 0 ? -c.pitch * 14.0 : -c.pitch * 6.0;
            double nozT;
            if (want) {
                nozT = s.fanRpm > 0.5 ? 0.947 + clamp(0.03 * (uH - uT), -0.16, 0.10) : rest ? 0.947 : 0;
                if (s.settle > 0.5) nozT = s.fanRpm > 0.5 || rest ? 0.947 : 0;
                if (!s.onGround) Fx -= mass * BACK * smooth(s.nozzle / 0.75) * clamp((uH - uT) / 14.0, 0, 1);      // and out of flight into the hover: the brakes of the whole airframe
                thetaT = clamp(0.03 * (uH - uT), Math.toRadians(-3), Math.toRadians(V > 12 ? 11 : 3))
                       * clamp((55.0 - V) / 15.0, 0, 1);
            } else if (!leaving) {
                nozT = rest ? 0.947 : 0;
            } else {
                nozT = Math.toDegrees(Math.asin(clamp(fv / (gain * tCap + 1), 0, 1))) / af.nozzleMaxDeg;
                if (s.onGround) nozT = rest ? 0.947 : 0;
                nozT *= 1 - smooth((V - 62.0) / 26.0);
                double path = V > 15 ? Math.toDegrees(Math.asin(clamp(s.vel.y / V, -0.5, 0.5))) : 0;
                thetaT = Math.toRadians(clamp(4.0 + (V - 30.0) * 0.14, 4.0, 11.0) + path + 8.0 * clamp(c.pitch, -1, 1));
                // away with it: as far as the nozzle has let go of the weight, a push from behind such as a catapult gives, until the wing carries and the engine alone goes on
                if (!s.onGround) Fx += mass * AWAY * smooth(1.25 - s.nozzle) * (1 - smooth((V - 78.0) / 40.0));
            }
            s.nozzle = approach(s.nozzle, nozT, want ? 1.0 / 3.0 : 1.0 / 1.8, dt);
            double sd = Math.sin(Math.toRadians(af.nozzleMaxDeg) * s.nozzle);
            double tT = clamp(fv / (gain * Math.max(sd, 0.12)), 0.04 * tCap, tCap);
            if (needLift && sd < 0.12) tT = tCap;
            s.liftThrust += (tT - s.liftThrust) * Math.min(1, dt * 5.0);
            tLift = Math.min(s.liftThrust, tCap);
            double nLift = Math.min(1.08, 0.30 + 0.70 * tLift / af.stovlThrust); nCmd = nCmd * (1 - conv) + (want ? nLift : Math.max(nCmd, nLift)) * conv;     // on the way out the engine does not take breath between the fan and the nozzle

            double lat = clamp(0.055 * (clamp(c.roll, -1, 1) * 8.0 - vR), -0.2, 0.2);
            double fast = clamp((V - 22.0) / 15.0, 0, 1);
            phiT = lat * (1 - fast) + clamp(c.roll, -1, 1) * Math.toRadians(25) * fast;
            if (s.settle > 0.3) { phiT = 0; thetaT = 0; }
        } else {
            s.nozzle = 0; s.fanRpm = 0; s.doors = 0; s.hoverMode = false;
        }
        s.n1 = approach(s.n1, nCmd, nCmd > s.n1 ? 0.42 : 0.30, dt);

        double nozRad = Math.toRadians(af.nozzleMaxDeg) * s.nozzle;
        double tMain = thrust * (1 - conv) + tLift * conv;
        V3 tVec;
        if (af.hasTvc() && s.nozzle < 0.02) {                                    // bent down for the hover they do nothing else
            // All-aspect vectoring: the nozzles follow the same commands as the surfaces, so there
            // is still control authority long after the wing has stopped flying.
            s.tvcPitch = approach(s.tvcPitch, clamp(s.elevator, -1, 1), 3.0, dt);
            s.tvcYaw = approach(s.tvcYaw, clamp(s.rudder, -1, 1), 2.6, dt);
            double tp = s.tvcPitch * Math.toRadians(af.tvcPitchDeg) * (s.onGround ? clamp((V - 25) / 30, 0, 1) : 1);
            double ty = s.tvcYaw * Math.toRadians(af.tvcYawDeg) * (s.onGround ? clamp((V - 25) / 30, 0, 1) : 1);
            tVec = new V3(tMain * Math.cos(tp) * Math.cos(ty), -tMain * Math.sin(ty),
                          tMain * Math.sin(tp));
        } else {
            tVec = new V3(tMain * Math.cos(nozRad), 0, -tMain * Math.sin(nozRad));
        }
        Fx += tVec.x; Fy += tVec.y; Fz += tVec.z;
        double fanLift = af.hasLiftSystem() ? SPLIT * tMain * Math.sin(nozRad) * s.fanRpm : 0;
        Fz += -fanLift;
        s.thrustN = tMain;

        // ------------------------------------------------------------- moments
        double Vm = Math.max(V, 12.0);
        double Mx = qbar * af.wingArea * af.span * (af.clDa * s.aileron + af.clP * p * af.span / (2 * Vm) + af.clBeta * beta);
        double My = qbar * af.wingArea * af.mac * (af.cm0 + af.cmAlpha * alpha + af.cmDe * s.elevator + af.cmQ * qr * af.mac / (2 * Vm));
        double Mz = qbar * af.wingArea * af.span * (af.cnDr * s.rudder + af.cnR * r * af.span / (2 * Vm)
                  + af.cnBeta * beta + af.cnDa * s.aileron);
        if (1 - sep > 0.01) {            // departure: the jet wants to swap ends when stalled
            Mz += (1 - sep) * qbar * af.wingArea * af.span * 0.05 * Math.sin(3.0 * beta);
            Mx += (1 - sep) * qbar * af.wingArea * af.span * 0.02 * Math.sin(5.0 * beta);
        }

        // thrust-vector and lift-system moments
        V3 mNozzle = af.nozzlePos.cross(tVec);
        V3 mFan = af.fanPos.cross(new V3(0, 0, -fanLift));
        Mx += mNozzle.x + mFan.x; My += mNozzle.y + mFan.y; Mz += mNozzle.z + mFan.z;

        // Attitude hold on the lift system: fan/nozzle split in pitch, roll posts, nozzle yaw.
        if (hoverAuth > 0.001) {
            V3 upB = toAero(s.q.inv(new V3(0, 1, 0)));
            double phi = -Math.atan2(upB.y, -upB.z), theta = Math.atan2(upB.x, -upB.z);
            double h = hoverAuth * (1 - 0.7 * s.settle);
            My -= hoverAuth * (mNozzle.y + mFan.y);              // the split is trimmed to zero
            Mx += h * af.ixx * (4.0 * (phiT - phi) - 3.6 * p);
            My += h * af.iyy * (3.0 * (thetaT - theta) - 3.2 * qr);
            Mz += h * af.izz * 2.2 * (clamp(c.yaw, -1, 1) * Math.toRadians(32) - r);
        }

        // ------------------------------------------------- integrate rotations
        V3 Iw = new V3(af.ixx * p, af.iyy * qr, af.izz * r);
        V3 gyro = s.omega.cross(Iw);
        V3 Mtot = new V3(Mx, My, Mz);

        // --------------------------------------------------------- ground gear
        V3 gForceWorld = V3.ZERO;
        double wow = 0;
        boolean touching = false;
        V3[] wheels = {af.gearNose, af.gearLeft, af.gearRight};
        double steer = Math.toRadians(clamp(c.yaw, -1, 1) * 30.0) * clamp(1.0 - V / 25.0, 0, 1) * (af.tailWheel() ? -1 : 1);
        for (int i = 0; i < 3; i++) {
            V3 rA = wheels[i];
            V3 rW = s.q.rot(toModel(rA));
            V3 pw = s.pos.add(rW);
            double gy = ground.surfaceY(pw.x, pw.z);
            double extend = s.gear;
            double pen = (gy + af.wheelR * extend) - pw.y;
            s.strut[i] = 0;
            if (extend < 0.35 || pen <= 0 || pen > 4.0) continue;
            touching = true;
            V3 vWheel = s.vel.add(s.q.rot(toModel(s.omega.cross(rA))));
            s.strut[i] = pen;
            double fn = clamp(GEAR_K * pen - GEAR_C * vWheel.y, 0, GEAR_MAX) * af.gearK;
            wow += fn;
            // tyre friction
            V3 fwd = s.q.forward();
            V3 fwdH = new V3(fwd.x, 0, fwd.z).norm();
            if (i == 0 && steer != 0) {
                double cs = Math.cos(steer), ss = Math.sin(steer);
                fwdH = new V3(fwdH.x * cs - fwdH.z * ss, 0, fwdH.x * ss + fwdH.z * cs).norm();
            }
            V3 sideH = new V3(-fwdH.z, 0, fwdH.x);
            double vF = vWheel.dot(fwdH), vS = vWheel.dot(sideH);
            double mu = ground.grip(pw.x, pw.z), muRoll = c.brake ? af.brakes * mu : 0.022;
            double fF = -clamp(vF * (c.brake ? 150000 : 9000) * af.gearK,   // locked wheels hold against idle thrust
                     -fn * muRoll, fn * muRoll);
            double fS = -clamp(vS * 9000 * af.gearK, -fn * 0.85 * mu, fn * 0.85 * mu);
            V3 fW = new V3(0, fn, 0).add(fwdH.mul(fF)).add(sideH.mul(fS));
            gForceWorld = gForceWorld.add(fW);
            V3 fA = toAero(s.q.inv(fW));
            V3 m = rA.cross(fA);
            Mtot = Mtot.add(m);
        }
        if (af.tailWheel() && touching) Mtot = Mtot.add(new V3(0, 0, -af.izz * r * 2.2));            // it would swap ends on the runway without a pilot's feet
        s.wow = clamp(wow / (mass * G), 0, 2);
        if (touching && !s.onGround) { s.touchVs = Math.max(0, -s.vel.y); s.touches++; }
        s.onGround = touching;

        V3 domega = new V3((Mtot.x - gyro.x) / af.ixx, (Mtot.y - gyro.y) / af.iyy, (Mtot.z - gyro.z) / af.izz);
        s.omega = s.omega.add(domega.mul(dt)).clampLen(Math.toRadians(900));

        // ----------------------------------------------- integrate translation
        V3 fBodyAero = new V3(Fx, Fy, Fz);
        V3 accWorld = s.q.rot(toModel(fBodyAero)).mul(1.0 / mass)
                       .add(new V3(0, -G, 0))
                       .add(gForceWorld.mul(1.0 / mass));
        s.vel = s.vel.add(accWorld.mul(dt));

        // integrate the attitude with the body-frame rate
        s.q = s.q.mul(Quat.fromOmega(toModel(s.omega), dt)).normalize();
        s.pos = s.pos.add(s.vel.mul(dt * worldScale(s.vel.len()) * s.ready * s.calm));

        // ------------------------------------------------- hard terrain contact
        // Wheels are handled above. Anything else touching the ground is a crash.
        double gyCg = ground.surfaceY(s.pos.x, s.pos.z);
        double belly = gyCg + af.bellyClearance;
        if (s.pos.y < belly) {
            double impact = Math.max(0, -s.vel.y) + 0.35 * Math.hypot(s.vel.x, s.vel.z);
            s.damage = clamp(s.damage + impact * 0.012, 0, 1);
            s.pos = new V3(s.pos.x, belly, s.pos.z);
            s.vel = new V3(s.vel.x * 0.55, Math.max(0, s.vel.y), s.vel.z * 0.55);
            s.omega = s.omega.mul(0.35);
            s.onGround = true;
        }
        // touching down too hard on the gear breaks it
        if (touching && -s.vsiPrev > 7.0 && s.touches > 0) s.damage = clamp(s.damage + (-s.vsiPrev - 7.0) * 0.05, 0, 1);
        s.vsiPrev = s.vel.y;

        // ------------------------------------------------------------ fuel burn
        double sfc = ab ? af.sfcAb : af.sfcMil;
        s.fuel = Math.max(0, s.fuel - tMain * sfc * dt);

        // ---------------------------------------------------------- telemetry
        s.tas = V;
        s.ias = V * Math.sqrt(rho / 1.225);
        s.mach = mach;
        s.alphaDeg = Math.toDegrees(alpha);
        s.betaDeg = Math.toDegrees(beta);
        s.nz = -(Fz) / (mass * G);
        s.liftN = L;
        s.qbar = qbar;
        s.aglM = agl;
        s.vsi = s.vel.y;
        s.stalled = sep < 0.75 && V > 25 && !s.onGround;
        s.gearOverspeed = s.gear > 0.2 && s.ias > 140;    // ~270 kt gear limit
    }

    /** Slow enough for a figure beyond the stall: the wing could not load the airframe past its limit on the way up. */
    public static boolean corridor(Airframe af, double qbar, double mass) { return qbar * af.wingArea * af.liftTop() < mass * G * af.nzMax; }
    /** The same for the pilot's display: is this a jet that can, and is it flying where it may. */
    public static boolean corridor(Airframe af, FlightState s) {
        return af.hasTvc() && !s.onGround && s.nozzle < 0.02 && s.tas > af.slow * 1.2 && corridor(af, s.qbar, af.massEmpty + Math.max(0, s.fuel));
    }

    /** Flat ground helper, used by the standalone tests. */
    public static Ground flat(final double y) {
        return (x, z) -> y;
    }
}
