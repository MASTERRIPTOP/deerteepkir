package com.monolith.f35b.physics;

/** Pilot inputs for one physics step. All stick axes are -1..1. */
public final class Controls {
    public double pitch;        // + = pull (nose up)
    public double roll;         // + = right
    public double yaw;          // + = right rudder
    public double throttle;     // 0..1 (military power)
    public boolean afterburner;
    public double stovlLever;   // 0 = up-and-away, 1 = full STOVL (nozzle 95 deg)
    public double climb;        // hover only: -1..1, asked climb rate
    public boolean engineOn;
    public boolean gearUp;
    public boolean brake;       // wheel brakes on the ground
    public boolean baysOpen;
    public boolean canopyOpen;
    public boolean fcsOn = true;      // fly-by-wire. Off = direct link to the surfaces, very twitchy
    public boolean highAlpha;         // lifts the 20 deg AoA limiter to 50 deg
    public boolean autoTrim = true;

    public void copyFrom(Controls o) {
        pitch = o.pitch; roll = o.roll; yaw = o.yaw; throttle = o.throttle;
        afterburner = o.afterburner; stovlLever = o.stovlLever; gearUp = o.gearUp; climb = o.climb; engineOn = o.engineOn;
        brake = o.brake; baysOpen = o.baysOpen; canopyOpen = o.canopyOpen;
        fcsOn = o.fcsOn; highAlpha = o.highAlpha; autoTrim = o.autoTrim;
    }
}
