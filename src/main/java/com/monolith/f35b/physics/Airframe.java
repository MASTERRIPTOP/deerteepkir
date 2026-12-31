package com.monolith.f35b.physics;

/**
 * Everything that differs between aircraft. {@link FlightModel} is shared; this is the data
 * sheet it runs on, so adding another jet means adding another constant here.
 *
 * All figures SI. Gear positions are in AERO axes (x forward, y right, z down) from the CG.
 */
public final class Airframe {

    public final String name;
    public final double massEmpty, fuelMax;
    public final double wingArea, span, mac;
    public final double ixx, iyy, izz;

    public final double thrustMil, thrustAb;      // total, all engines
    public final double liftFan, rollPost;        // STOVL; zero on a conventional jet
    /** Rear nozzle thrust in the hover. 1.4x the real jet, so it can hover with full tanks. */
    public final double stovlThrust;
    public final double nozzleMaxDeg;             // STOVL vectoring range, 0 = no lift system
    public final double tvcPitchDeg, tvcYawDeg;   // all-aspect thrust vectoring
    public final double sfcMil, sfcAb;            // kg per newton-second

    public final double nzMax, nzMin, alphaLim, alphaLimHi;
    public final double cd0, oswaldK, clAlpha, cl0, aStall, clMaxPlate;
    public final double cm0, cmAlpha, cmDe, cmQ;
    public final double clDa, clP, clBeta;
    public final double cnDr, cnR, cnBeta, cnDa;
    public final double cyBeta;
    public final double cdGear, cdBay, cdCanopy;

    public final V3 gearNose, gearLeft, gearRight;
    public final double wheelR, bellyClearance;
    /** Stiffness of the landing gear against the F-35B; heavy aircraft need proportionally more. */
    public final double gearK;
    public final V3 nozzlePos, fanPos, rpLeft, rpRight;

    public final double rollRateMaxDeg, pMaxQbar;
    /** Watts at the propeller, 0 for a jet: its pull fades with speed. */
    public final double prop;
    /** Below this speed, m/s, the nose comes down by itself; 70 for whatever is fast. */
    public final double slow;
    /** Share of the usual resistance at the speed of sound. */
    public final double wave;
    /** The wheels never go up. */
    public final boolean fixedGear, tilt;
    /** How hard the brakes may bite: a machine with its small wheel behind would stand on its nose. */
    public final double brakes;
    public boolean tailWheel() { return gearNose.x < 0; }

    private Airframe(Builder b) {
        name = b.name; massEmpty = b.massEmpty; fuelMax = b.fuelMax;
        wingArea = b.wingArea; span = b.span; mac = b.mac;
        ixx = b.ixx; iyy = b.iyy; izz = b.izz;
        thrustMil = b.thrustMil; thrustAb = b.thrustAb;
        liftFan = b.liftFan; rollPost = b.rollPost; nozzleMaxDeg = b.nozzleMaxDeg; stovlThrust = b.stovlThrust;
        tvcPitchDeg = b.tvcPitchDeg; tvcYawDeg = b.tvcYawDeg;
        sfcMil = b.sfcMil; sfcAb = b.sfcAb;
        nzMax = b.nzMax; nzMin = b.nzMin; alphaLim = b.alphaLim; alphaLimHi = b.alphaLimHi;
        cd0 = b.cd0; oswaldK = b.oswaldK; clAlpha = b.clAlpha; cl0 = b.cl0;
        aStall = b.aStall; clMaxPlate = b.clMaxPlate;
        cm0 = b.cm0; cmAlpha = b.cmAlpha; cmDe = b.cmDe; cmQ = b.cmQ;
        clDa = b.clDa; clP = b.clP; clBeta = b.clBeta;
        cnDr = b.cnDr; cnR = b.cnR; cnBeta = b.cnBeta; cnDa = b.cnDa;
        cyBeta = b.cyBeta; cdGear = b.cdGear; cdBay = b.cdBay; cdCanopy = b.cdCanopy;
        gearNose = b.gearNose; gearLeft = b.gearLeft; gearRight = b.gearRight;
        wheelR = b.wheelR; bellyClearance = b.bellyClearance; gearK = b.gearK;
        nozzlePos = b.nozzlePos; fanPos = b.fanPos; rpLeft = b.rpLeft; rpRight = b.rpRight;
        rollRateMaxDeg = b.rollRateMaxDeg; pMaxQbar = b.pMaxQbar; prop = b.prop; slow = b.slow; wave = b.wave; fixedGear = b.fixedGear; tilt = b.tilt;
        brakes = gearNose.x < 0 ? Math.min(0.75, 0.75 * gearLeft.x / Math.max(0.5, gearLeft.z + wheelR)) : 0.75;
    }

    public boolean hasLiftSystem() { return liftFan > 0; }
    public boolean hasBurner() { return thrustAb > thrustMil; }
    public boolean hasTvc() { return tvcPitchDeg > 0; }
    /** The most the wing gives on its way through the stall, as a coefficient: what a sudden pull loads the airframe with. */
    public double liftTop() { return cl0 + clAlpha * (aStall + 0.12) + 0.2; }

    // ------------------------------------------------------------------ data
    public static final Airframe F35B = new Builder("F-35B Lightning II")
            .mass(14651, 6125).wing(42.7, 10.7, 4.27).inertia(22000, 165000, 180000)
            .engine(125000, 191000, 2.51e-5, 5.38e-5)
            .liftSystem(89000, 17000, 95.0)
            .limits(7.0, -2.0, 20.0, 50.0)
            .drag(0.0205, 0.158, 0.0235, 0.0140, 0.060)
            .lift(0.04, 4.1, 21.5, 1.15)
            .pitch(0.015, -0.055, 0.90, -9.5)
            .roll(0.055, -0.42, -0.085, 300.0)
            .yaw(0.100, -0.33, 0.145, -0.010, -1.10)
            .gear(new V3(4.63, 0, 1.55), new V3(-1.75, -1.88, 1.55), new V3(-1.75, 1.88, 1.55),
                  0.40, 1.02)
            .mounts(new V3(-4.00, 0, 0.10), new V3(3.60, 0, 0),
                    new V3(-0.4, -4.0, 0.6), new V3(-0.4, 4.0, 0.6))
            .build();

    /**
     * Su-57 Felon. Twice the fuel, twice the engines and all-aspect thrust vectoring, which is
     * what lets it keep flying well past the angle of attack where the wing has given up.
     */
    public static final Airframe SU57 = new Builder("Su-57 Felon")
            .mass(18500, 10300).wing(78.8, 14.1, 7.00).inertia(40000, 320000, 355000)
            .engine(186000, 294000, 2.30e-5, 5.60e-5)
            .tvc(16.0, 16.0)
            .limits(9.0, -3.0, 28.0, 70.0)
            .drag(0.0212, 0.158, 0.0240, 0.0150, 0.060)
            .lift(0.05, 4.3, 26.0, 1.30)
            .pitch(0.010, -0.030, 0.95, -10.5)
            .roll(0.062, -0.46, -0.095, 270.0)
            .yaw(0.105, -0.36, 0.120, -0.012, -1.15)
            .gear(new V3(4.80, 0, 1.72), new V3(-1.90, -2.62, 1.72), new V3(-1.90, 2.62, 1.72),
                  0.48, 1.25)
            .mounts(new V3(-7.90, 0, 0.18), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();

    /** Su-47 Berkut. The wing swept forward stalls at the root first, so it keeps rolling and pulling where others fall. */
    public static final Airframe SU47 = new Builder("Su-47 Berkut")
            .mass(17800, 8000).wing(61.9, 15.2, 4.90).inertia(38000, 300000, 330000)
            .engine(196000, 304000, 2.35e-5, 5.60e-5)
            .tvc(15.0, 10.0)
            .limits(9.0, -3.5, 32.0, 75.0)
            .drag(0.0225, 0.150, 0.0240, 0.0150, 0.060)
            .lift(0.05, 4.6, 30.0, 1.40)
            .pitch(0.008, 0.020, 1.05, -9.5)
            .roll(0.075, -0.44, -0.070, 330.0)
            .yaw(0.110, -0.36, 0.125, -0.012, -1.15)
            .gear(new V3(5.60, 0, 1.80), new V3(-1.45, -2.38, 1.63), new V3(-1.45, 2.38, 1.63), 0.52, 1.20)
            .mounts(new V3(-7.40, 0, 0.0), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();

    /** A-10C. Slow, thick straight wing, turns inside everybody else and takes off from a football pitch. A quarter more thrust than the real one. */
    public static final Airframe A10 = new Builder("A-10C Thunderbolt II")
            .mass(11321, 4990).wing(47.0, 17.5, 2.80).inertia(52000, 105000, 150000)
            .engine(112000, 112000, 1.2e-5, 1.2e-5)
            .limits(7.3, -2.5, 17.0, 26.0)
            .drag(0.092, 0.060, 0.0200, 0.0, 0.050)
            .lift(0.18, 5.0, 18.5, 1.10)
            .pitch(0.010, -0.060, 0.95, -12.0)
            .roll(0.060, -0.52, -0.055, 170.0)
            .yaw(0.090, -0.30, 0.110, -0.006, -0.95)
            .gear(new V3(5.25, 0.32, 1.80), new V3(-0.45, -2.62, 1.65), new V3(-0.45, 2.62, 1.65), 0.46, 1.10)
            .mounts(new V3(-3.0, 0, 0), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();

    /**
     * B-2A Spirit. Only half of the real tanks and nearly twice the thrust, so that it leaves the ground within a Minecraft
     * runway; what remains is the feel: huge, silent, rolls slowly and floats for ever because it is all wing.
     */
    public static final Airframe B2 = new Builder("B-2A Spirit")
            .mass(71700, 34000).wing(478.0, 52.4, 12.1).inertia(3.6e6, 2.4e6, 5.6e6)
            .engine(600000, 600000, 1.0e-5, 1.0e-5)
            .limits(3.6, -1.0, 14.0, 20.0)
            .drag(0.0170, 0.045, 0.0120, 0.0060, 0.0)
            .lift(0.04, 4.4, 17.0, 1.00)
            .pitch(0.004, -0.020, 0.170, -2.6)
            .roll(0.030, -0.48, -0.020, 62.0)
            .yaw(0.018, -0.060, 0.030, -0.001, -0.16)
            .gear(new V3(6.85, 0, 2.78), new V3(-2.10, -6.15, 2.68), new V3(-2.10, 6.15, 2.68), 0.52, 1.75)
            .gearK(4.4)
            .mounts(new V3(-4.0, 0, 0), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();

    // ================================================================= the bonus pack; gear stands at (height of the CG + 0.18 - wheel radius)
    /** F-22A. Flat nozzles that swing up and down, a wing that never quite lets go. */
    public static final Airframe F22 = new Builder("F-22A Raptor")
            .mass(19700, 8200).wing(78.0, 13.56, 7.10).inertia(42000, 330000, 365000)
            .engine(232000, 312000, 2.30e-5, 5.50e-5)
            .tvc(20.0, 4.0)
            .limits(9.0, -3.0, 32.0, 72.0)
            .drag(0.0195, 0.150, 0.0240, 0.0140, 0.060)
            .lift(0.05, 4.4, 28.0, 1.34)
            .pitch(0.010, -0.030, 1.00, -10.5)
            .roll(0.064, -0.46, -0.090, 290.0)
            .yaw(0.108, -0.36, 0.125, -0.012, -1.15)
            .gear(new V3(5.40, 0, 1.76), new V3(-0.90, -1.62, 1.76), new V3(-0.90, 1.62, 1.76), 0.47, 1.05).gearK(1.72)
            .mounts(new V3(-7.60, 0, 0.06), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();
    /** J-20. Long, fast and full of fuel; canards make up for the size. */
    public static final Airframe J20 = new Builder("J-20 Mighty Dragon")
            .mass(17000, 11300).wing(73.0, 13.01, 7.40).inertia(42000, 350000, 385000)
            .engine(196000, 300000, 2.35e-5, 5.60e-5)
            .limits(9.0, -3.0, 28.0, 60.0)
            .drag(0.0198, 0.155, 0.0240, 0.0145, 0.060)
            .lift(0.05, 4.2, 27.0, 1.30)
            .pitch(0.010, -0.015, 1.02, -10.0)
            .roll(0.060, -0.46, -0.090, 270.0)
            .yaw(0.100, -0.36, 0.118, -0.012, -1.15)
            .gear(new V3(5.75, 0, 1.84), new V3(-0.90, -1.78, 1.84), new V3(-0.90, 1.78, 1.84), 0.49, 1.08).gearK(1.75)
            .mounts(new V3(-8.20, 0, 0.06), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();
    /** Rafale C. Half the weight of the big ones and the same nine g: out-turns everything without vectored thrust. */
    public static final Airframe RAFALE = new Builder("Dassault Rafale C")
            .mass(9850, 4700).wing(45.7, 10.90, 5.10).inertia(15500, 98000, 108000)
            .engine(100000, 150000, 2.30e-5, 5.10e-5)
            .limits(9.0, -3.2, 29.0, 55.0)
            .drag(0.0205, 0.158, 0.0245, 0.0, 0.060)
            .lift(0.05, 4.0, 28.0, 1.30)
            .pitch(0.008, 0.005, 0.98, -9.2)
            .roll(0.072, -0.45, -0.085, 320.0)
            .yaw(0.100, -0.34, 0.130, -0.010, -1.10)
            .gear(new V3(4.80, 0, 1.90), new V3(-0.65, -1.38, 1.90), new V3(-0.65, 1.38, 1.90), 0.40, 1.15)
            .mounts(new V3(-4.90, 0, 0.03), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();
    /** Typhoon. Nothing climbs like it: more thrust than weight without the burners' help on half tanks. */
    public static final Airframe TYPHOON = new Builder("Eurofighter Typhoon")
            .mass(11000, 5000).wing(51.2, 10.95, 5.60).inertia(17500, 112000, 124000)
            .engine(134000, 200000, 2.25e-5, 4.90e-5)
            .limits(9.0, -3.0, 27.0, 50.0)
            .drag(0.0200, 0.160, 0.0245, 0.0, 0.060)
            .lift(0.05, 4.1, 26.0, 1.28)
            .pitch(0.008, 0.005, 0.98, -9.4)
            .roll(0.070, -0.45, -0.085, 310.0)
            .yaw(0.100, -0.34, 0.128, -0.010, -1.10)
            .gear(new V3(4.45, 0, 1.92), new V3(-0.80, -1.80, 1.92), new V3(-0.80, 1.80, 1.92), 0.42, 1.20)
            .mounts(new V3(-5.30, 0, 0.02), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();
    /** Su-25. Faster than the A-10 and as hard to bring down; takes off from grass. */
    public static final Airframe SU25 = new Builder("Su-25SM")
            .mass(9800, 3600).wing(33.7, 14.36, 2.55).inertia(30000, 66000, 92000)
            .engine(108000, 108000, 1.9e-5, 1.9e-5)
            .limits(6.5, -2.5, 17.0, 26.0)
            .drag(0.052, 0.068, 0.0220, 0.0, 0.050)
            .lift(0.16, 4.9, 18.5, 1.10)
            .pitch(0.010, -0.060, 0.95, -12.0)
            .roll(0.062, -0.52, -0.055, 180.0)
            .yaw(0.090, -0.30, 0.110, -0.006, -0.95)
            .gear(new V3(3.90, 0, 2.11), new V3(-0.75, -1.24, 2.11), new V3(-0.75, 1.24, 2.11), 0.42, 1.05).gearK(0.85)
            .mounts(new V3(-4.4, 0, 0.4), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();
    /** Tu-160M. A third of the real tanks and twice the thrust so that it leaves the ground in sight; the wings sweep themselves back with speed. */
    public static final Airframe TU160 = new Builder("Tu-160M White Swan")
            .mass(110000, 52000).wing(340.0, 48.0, 9.80).inertia(6.4e6, 1.05e7, 1.55e7)
            .engine(1180000, 1750000, 1.05e-5, 1.9e-5)
            .limits(3.8, -1.2, 15.0, 22.0)
            .drag(0.0185, 0.060, 0.0130, 0.0060, 0.0)
            .lift(0.14, 4.7, 18.0, 1.10)
            .pitch(0.004, -0.030, 0.42, -6.5)
            .roll(0.036, -0.46, -0.030, 70.0)
            .yaw(0.040, -0.16, 0.060, -0.003, -0.45)
            .gear(new V3(15.90, 0, 4.25), new V3(-1.95, -2.72, 4.25), new V3(-1.95, 2.72, 4.25), 0.63, 2.10).gearK(10.0)
            .mounts(new V3(-9.5, 0, 0.8), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();
    /** Il-76MD. Lands on dirt, carries two tanks; CG far below the wing, so it rights itself like a pendulum. */
    public static final Airframe IL76 = new Builder("Il-76MD")
            .mass(92000, 40000).wing(300.0, 50.50, 6.40).inertia(5.2e6, 6.6e6, 1.12e7)
            .engine(900000, 900000, 1.0e-5, 1.0e-5)
            .limits(2.8, -1.0, 15.0, 20.0)
            .drag(0.0300, 0.048, 0.0140, 0.0080, 0.0)
            .lift(0.30, 5.2, 18.0, 1.20)
            .pitch(0.004, -0.045, 0.48, -8.0)
            .roll(0.032, -0.50, -0.045, 45.0)
            .yaw(0.040, -0.17, 0.070, -0.002, -0.50)
            .gear(new V3(15.00, 0, 3.93), new V3(-1.05, -2.30, 3.93), new V3(-1.05, 2.30, 3.93), 0.65, 3.30).gearK(8.2)
            .mounts(new V3(0, 0, 0), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();
    /** C-17. Twice the thrust like the other big ones; blown flaps, so it lands slowly and stops quickly. */
    public static final Airframe C17 = new Builder("C-17A")
            .mass(128000, 55000).wing(353.0, 51.75, 7.70).inertia(8.0e6, 1.05e7, 1.75e7)
            .engine(1500000, 1500000, 1.0e-5, 1.0e-5)
            .limits(2.6, -1.0, 15.0, 20.0)
            .drag(0.0300, 0.046, 0.0140, 0.0080, 0.0)
            .lift(0.36, 5.3, 18.0, 1.45)
            .pitch(0.004, -0.045, 0.48, -8.2)
            .roll(0.032, -0.50, -0.045, 40.0)
            .yaw(0.040, -0.17, 0.070, -0.002, -0.50)
            .gear(new V3(18.00, 0, 4.44), new V3(-1.65, -3.62, 4.44), new V3(-1.65, 3.62, 4.44), 0.64, 3.40).gearK(11.6)
            .mounts(new V3(0, 0, 0), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();
    /** An-124. Half the real fuel, twice the thrust: a runway of 700 m is enough. Slow and heavy on the controls, but it never argues. */
    public static final Airframe AN124 = new Builder("An-124 Ruslan")
            .mass(205000, 90000).wing(628.0, 73.30, 9.50).inertia(1.9e7, 2.3e7, 4.0e7)
            .engine(2100000, 2100000, 1.0e-5, 1.0e-5)
            .limits(2.5, -0.8, 15.0, 20.0)
            .drag(0.0290, 0.046, 0.0140, 0.0080, 0.0)
            .lift(0.32, 5.3, 18.0, 1.25)
            .pitch(0.004, -0.045, 0.48, -8.5)
            .roll(0.032, -0.50, -0.045, 32.0)
            .yaw(0.040, -0.17, 0.070, -0.002, -0.50)
            .gear(new V3(22.00, 0, 4.24), new V3(-1.70, -3.55, 4.24), new V3(-1.70, 3.55, 4.24), 0.64, 3.40).gearK(19.0)
            .mounts(new V3(0, 0, 0), V3.ZERO, V3.ZERO, V3.ZERO)
            .build();
    /** SR-35 of the MONOLITH arsenal. Lifts off like the F-35B, then leaves every missile behind. */
    public static final Airframe FANTOM = new Builder("SR-35 Phantom")
            .mass(16500, 7600).wing(62.0, 11.80, 6.80).inertia(30000, 225000, 245000)
            .engine(178000, 380000, 2.1e-5, 3.6e-5)
            .liftSystem(126700, 24200, 95.0)
            .tvc(18.0, 6.0)
            .limits(10.0, -3.5, 30.0, 70.0)
            .drag(0.0165, 0.150, 0.0220, 0.0130, 0.050)
            .lift(0.04, 4.2, 27.0, 1.32)
            .pitch(0.012, -0.040, 0.98, -10.0)
            .roll(0.062, -0.45, -0.088, 300.0)
            .yaw(0.104, -0.35, 0.135, -0.010, -1.12)
            .gear(new V3(6.20, 0, 1.77), new V3(-1.05, -2.00, 1.77), new V3(-1.05, 2.00, 1.77), 0.46, 0.95).gearK(1.5)
            .mounts(new V3(-4.00, 0, 0.10), new V3(3.60, 0, 0), new V3(-0.4, -4.0, 0.6), new V3(-0.4, 4.0, 0.6))
            .build();

    // --------------------------------------------------------------- builder
    public static final class Builder {
        final String name;
        double massEmpty, fuelMax, wingArea, span, mac, ixx, iyy, izz;
        double thrustMil, thrustAb, liftFan, rollPost, nozzleMaxDeg, stovlThrust, tvcPitchDeg, tvcYawDeg;
        double sfcMil = 2.5e-5, sfcAb = 5.4e-5;
        double nzMax = 8, nzMin = -3, alphaLim = Math.toRadians(22), alphaLimHi = Math.toRadians(55);
        double cd0 = 0.021, oswaldK = 0.16, clAlpha = 4.1, cl0 = 0.04;
        double aStall = Math.toRadians(22), clMaxPlate = 1.2;
        double cm0, cmAlpha, cmDe, cmQ, clDa, clP, clBeta, cnDr, cnR, cnBeta, cnDa, cyBeta;
        double cdGear, cdBay, cdCanopy;
        V3 gearNose = V3.ZERO, gearLeft = V3.ZERO, gearRight = V3.ZERO;
        double wheelR = 0.4, bellyClearance = 1.0, gearK = 1;
        V3 nozzlePos = V3.ZERO, fanPos = V3.ZERO, rpLeft = V3.ZERO, rpRight = V3.ZERO;
        double rollRateMaxDeg = 300, pMaxQbar = 9000, prop, slow = 70, wave = 1; boolean fixedGear, tilt;

        Builder(String n) { name = n; }

        public Builder mass(double e, double f) { massEmpty = e; fuelMax = f; return this; }
        public Builder wing(double s, double b, double c) { wingArea = s; span = b; mac = c; return this; }
        public Builder inertia(double a, double b, double c) { ixx = a; iyy = b; izz = c; return this; }
        public Builder engine(double mil, double ab, double sm, double sa) {
            thrustMil = mil; thrustAb = ab; sfcMil = sm; sfcAb = sa; return this; }
        public Builder liftSystem(double fan, double rp, double noz) {
            liftFan = fan; rollPost = rp; nozzleMaxDeg = noz; stovlThrust = 0.64 * thrustMil * 1.40; return this; }
        public Builder tvc(double p, double y) { tvcPitchDeg = p; tvcYawDeg = y; return this; }
        public Builder limits(double nmax, double nmin, double aDeg, double aHiDeg) {
            nzMax = nmax; nzMin = nmin;
            alphaLim = Math.toRadians(aDeg); alphaLimHi = Math.toRadians(aHiDeg); return this; }
        public Builder drag(double d0, double k, double g, double bay, double can) {
            cd0 = d0; oswaldK = k; cdGear = g; cdBay = bay; cdCanopy = can; return this; }
        public Builder lift(double c0, double ca, double stallDeg, double plate) {
            cl0 = c0; clAlpha = ca; aStall = Math.toRadians(stallDeg); clMaxPlate = plate; return this; }
        public Builder pitch(double m0, double ma, double de, double q) {
            cm0 = m0; cmAlpha = ma; cmDe = de; cmQ = q; return this; }
        public Builder roll(double da, double p, double beta, double rateDeg) {
            clDa = da; clP = p; clBeta = beta; rollRateMaxDeg = rateDeg; return this; }
        public Builder yaw(double dr, double r, double beta, double da, double cy) {
            cnDr = dr; cnR = r; cnBeta = beta; cnDa = da; cyBeta = cy; return this; }
        public Builder gear(V3 n, V3 l, V3 r, double wr, double belly) {
            gearNose = n; gearLeft = l; gearRight = r; wheelR = wr; bellyClearance = belly; return this; }
        public Builder gearK(double k) { gearK = k; return this; }
        public Builder prop(double watts) { prop = watts; return this; }
        public Builder slow(double v) { slow = v; pMaxQbar = 9000 * v * v / 4900; return this; }
        public Builder wave(double k) { wave = k; return this; }
        public Builder fixed() { fixedGear = true; return this; }
        /** Propellers that stand up for the hover: on the ground they have no room to lie forward. */
        public Builder tilt() { tilt = true; return this; }
        public Builder mounts(V3 noz, V3 fan, V3 rpl, V3 rpr) {
            nozzlePos = noz; fanPos = fan; rpLeft = rpl; rpRight = rpr; return this; }
        public Airframe build() { return new Airframe(this); }
    }
}
