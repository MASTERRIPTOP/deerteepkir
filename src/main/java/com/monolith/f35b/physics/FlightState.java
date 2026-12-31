package com.monolith.f35b.physics;

/**
 * Everything the flight model integrates. Positions and velocities are in SI metres,
 * orientation is a body->world quaternion in MODEL axes (+X right, +Y up, -Z nose),
 * angular rate is in AERO axes (p roll-right, q pitch-up, r yaw-right).
 */
public final class FlightState extends Rigid {
    // pos, vel and q come from Rigid; omega here is in aero body axes (p, q, r)
    /** Moving through the world is slower than through the air (see worldScale), and that is what a collision feels. */
    /** How much slower than that the world goes by: a gunship on its small circle, see Gunship. 1 with every other. */
    public double calm = 1;
    @Override public V3 speed3() { return vel.mul(FlightModel.worldScale(vel.len()) * ready * calm); }
    @Override public V3 spin() { return FlightModel.toModel(omega); }
    @Override public void put(V3 at, V3 speed, V3 spin) { pos = at; vel = vel.add(speed.sub(speed3())); omega = FlightModel.toAero(spin); }

    public double fuel = FlightModel.FUEL_MAX;
    public double nozzle = 0.0;     // 0..1  (0 = aft, 1 = 95 deg down)
    public double gear = 1.0;       // 0 = up, 1 = down
    public double bays = 0.0;
    public double canopy = 0.0;
    public double fanRpm = 0.0;     // 0..1 lift fan spool
    public double n1 = 0.0;         // 0..1 engine spool
    public double elevator, aileron, rudder, lef, flaps;   // actual surface positions, -1..1
    public double tvcPitch, tvcYaw;  // thrust vector deflection, -1..1 of the nozzle range

    // --- read-only outputs, refreshed every step (for the HUD and the renderer) ---
    public double ias, tas, mach, alphaDeg, betaDeg, nz, aglM, vsi, thrustN, liftN, qbar;
    public boolean onGround, stalled, gearOverspeed;
    public double wow;              // weight on wheels 0..1
    public double damage;           // 0..1
    public double pitchIntegral;    // FCS state
    /** Seconds the computer still has to bring it back from a figure flown beyond the stall; 0: nothing to bring back. */
    public double figure;
    /** The climb angle of its path when that figure began, radians: where the path is put back to afterwards. */
    public double pathKept;
    /** Where it was when that figure began: together with the angle, the line it is put back on. */
    public V3 pathFrom = V3.ZERO;
    /** How its wings lay when the figure began: the height of the right wing tip over the left, as a share of the span. */
    public double leanKept;
    /** The figure ran out of speed and the computer has ended it, though the pilot still holds the stick; until he lets go. */
    public boolean spent;
    /** 0..1: for a figure beyond the stall the computer turns the leading edges down and the flaperons up, and the wing lets go of the flow at once instead of slowly. */
    public double shed;
    public double vsiPrev;
    public double engine = 0;       // 0 = cold, 1 = at idle or above
    public double doors = 0;        // lift fan / intake doors, 0..1
    public double liftThrust, settle, dump;
    public boolean hoverMode;
    public final double[] strut = new double[3];   // compression: nose, left, right (m)
    public double touchVs;          // sink rate of the last touchdown, m/s
    public int touches;

    public void copyFrom(FlightState s) {
        pos = s.pos; vel = s.vel; q = s.q; omega = s.omega;
        fuel = s.fuel; nozzle = s.nozzle; gear = s.gear; bays = s.bays; canopy = s.canopy;
        fanRpm = s.fanRpm; n1 = s.n1;
        elevator = s.elevator; aileron = s.aileron; rudder = s.rudder; lef = s.lef; flaps = s.flaps;
        tvcPitch = s.tvcPitch; tvcYaw = s.tvcYaw;
        damage = s.damage; pitchIntegral = s.pitchIntegral; figure = s.figure; pathKept = s.pathKept; pathFrom = s.pathFrom; leanKept = s.leanKept; spent = s.spent; shed = s.shed;
    }

}
