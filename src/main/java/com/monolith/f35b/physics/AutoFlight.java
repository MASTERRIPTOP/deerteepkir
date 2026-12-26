package com.monolith.f35b.physics;

import java.util.ArrayList;
import java.util.List;

/**
 * The autopilot of an aircraft: takes off, holds a course, flies a chain of points, circles over the last one or lands on it.
 * It only moves the stick, the pedals and the throttle, exactly like a pilot. Pure Java; runs on whichever side flies the aircraft.
 */
public final class AutoFlight {
    public static final int OFF = 0, HOLD = 1, ROUTE = 2, LAND = 3;
    /** What it is doing at this moment, for the display. */
    public static final int IDLE = 0, ROLLING = 1, CLIMBING = 2, EN_ROUTE = 3, CIRCLING = 4, APPROACH = 5, GLIDE = 6, FLARE = 7, BRAKING = 8, DONE = 9;
    public static final double SLOPE = 0.065, LOITER = 420;

    public int mode, leg, phase;
    /** Blocks above the ground, the course as a unit vector. */
    public double height = 120, cx, cz = -1;
    public final List<double[]> points = new ArrayList<>();
    private double ground = Double.NaN, climb, run, sideX, sideZ, trim, pushed, rolled;
    private int stage;

    public boolean on() { return mode != OFF; }
    public void off() { mode = OFF; phase = IDLE; stage = 0; ground = Double.NaN; }

    public void start(int mode, FlightState s) {
        this.mode = mode; leg = 0; stage = 0; phase = IDLE; ground = Double.NaN; climb = s.vel.y; run = 0; trim = 0; pushed = rolled = 0; hand = 0; flaring = false; path = Double.NaN; curl = 0; power = 0;
        V3 f = s.q.forward(); double l = Math.hypot(f.x, f.z);
        cx = l < 1e-6 ? 0 : f.x / l; cz = l < 1e-6 ? -1 : f.z / l;
    }

    /** Goes on where the other side left off. */
    public void resume(int mode, int leg, int stage, FlightState s) {
        start(mode, s); this.leg = leg; carried = stage;
    }
    public int stage() { return stage; }
    private int carried;

    /** Speed at which the wing just carries the weight, flaps out, m/s. */
    public static double stall(Airframe a, double fuel) { return Math.sqrt(2 * (a.massEmpty + fuel) * 9.81 / (1.225 * a.wingArea * 1.55)); }
    public static double cruise(Airframe a, double fuel) { return a.slow < 70 ? stall(a, fuel) * (a.prop > 0 ? 2.1 : 2.6) : Math.max(105, Math.min(a.massEmpty > 40000 ? 150 : 210, stall(a, fuel) * 2.5)); }

    public void step(Airframe a, FlightState s, Controls c, FlightModel.Ground g, double dt) {
        if (mode == OFF) return;
        c.pitch = c.roll = c.yaw = c.climb = 0; c.stovlLever = 0; c.afterburner = false; c.brake = false; c.highAlpha = false; c.engineOn = true; c.gearUp = true;
        V3 f = s.q.forward(), v = s.vel;
        double fl = Math.max(1e-6, Math.hypot(f.x, f.z)), fx = f.x / fl, fz = f.z / fl, V = Math.max(1, v.len()), vs = stall(a, s.fuel), scale = FlightModel.worldScale(V);
        double feet = s.pos.y - (a.gearLeft.z + a.wheelR), here = g.surfaceY(s.pos.x, s.pos.z), agl = feet - here;
        // ------------------------------------------------------------------ on the runway
        if (s.onGround && stage == 0 && !flaring && phase != BRAKING) {
            phase = ROLLING; c.gearUp = false; run += dt;
            c.throttle = s.engine >= 1 ? 1 : 0; c.brake = s.engine < 1;
            steer(c, fx, fz, cx, cz, V);
            if (V > vs * 1.12) c.pitch = clamp((Math.toRadians(9) - Math.asin(clamp(f.y, -1, 1))) * 5, 0, 1);
            return;
        }
        if (phase == BRAKING || flaring && s.onGround) {
            phase = BRAKING; c.gearUp = false; c.throttle = 0; steer(c, fx, fz, sideX, sideZ, V);
            c.pitch = V > vs * 0.8 ? -0.05 : 0; c.brake = f.y < 0.06 && V < vs * 1.5;
            if (v.len() < 0.6) { phase = DONE; mode = OFF; stage = 0; }
            return;
        }
        // ------------------------------------------------------------------ where to
        double tx = cx, tz = cz, speed = cruise(a, s.fuel), aim = height, floor = 45, slant = Math.toRadians(a.massEmpty > 40000 ? 30 : 48);
        boolean gearDown = false, glide = false, big = a.massEmpty > 40000;
        if (mode != HOLD && !points.isEmpty()) {
            leg = Math.min(leg, points.size() - 1);
            double[] p = points.get(leg), end = points.get(points.size() - 1);
            double dx = p[0] - s.pos.x, dz = p[1] - s.pos.z, d = Math.max(1, Math.hypot(dx, dz));
            boolean last = leg == points.size() - 1;
            double ahead = (dx * v.x + dz * v.z) / d / V, wheel = radius(V, slant * 0.9);
            if (!last) {
                tx = dx / d; tz = dz / d; phase = EN_ROUTE;
                double[] n = points.get(leg + 1);
                double nx = n[0] - p[0], nz = n[1] - p[1], nl = Math.max(1, Math.hypot(nx, nz)), bend = Math.acos(clamp((nx * dx + nz * dz) / nl / d, -1, 1));
                if (d < clamp(wheel * Math.tan(Math.min(bend, 2.2) / 2), 60, Math.min(1.3 * wheel, nl * 0.7))            // begins the turn a little early
                        || ahead < 0.7 && d < 2 * wheel * Math.sqrt(Math.max(0, 1 - ahead * ahead))) leg++;               // inside its own turn it would only go round and round
            } else if (mode == ROUTE) {
                double ring = Math.max(LOITER, radius(vs * 1.9, slant * 0.72));
                phase = d > ring * 1.6 ? EN_ROUTE : CIRCLING; loiter = ring;
                if (d < ring * 3) speed = Math.min(speed, vs * 1.9);
                double off = Math.toRadians(90) - clamp((d - ring) / (ring * 0.6), -1, 1) * Math.toRadians(80);
                double cs = Math.cos(off), sn = Math.sin(off);                             // the point stays on the left, where the captain sits
                tx = (dx * cs - dz * sn) / d; tz = (dz * cs + dx * sn) / d;
            } else {
                // a straight line down to the point; its direction is that of the last leg
                if (stage == 0) {
                    double[] q = points.size() > 1 ? points.get(leg - 1) : null;
                    double ex = q == null ? dx : end[0] - q[0], ez = q == null ? dz : end[1] - q[1], l = Math.hypot(ex, ez);
                    if (l < 30) { ex = cx; ez = cz; l = 1; }
                    sideX = ex / l; sideZ = ez / l; stage = Math.max(1, Math.min(4, carried)); carried = 0; hand = 0;
                }
                speed = Math.min(speed, vs * 1.8);
                double wide = radius(vs * 1.85, slant * 0.8), length = height / SLOPE + 500;                 // far enough to settle on the line
                double along = -(dx * sideX + dz * sideZ), across = dx * sideZ - dz * sideX, same = (v.x * sideX + v.z * sideZ) / V;       // along < 0 before the point; across > 0 to the right of the line
                phase = APPROACH;
                if (stage == 1) {
                    if (along < -length - wide * 0.7 || along < -length * 0.8 && Math.abs(across) < 300 && same > 0.9) stage = 2;
                    else {                                                                 // out beside the line first, so that one half turn brings it on
                        if (hand == 0) hand = across >= 0 ? 1 : -1;
                        double k = clamp((hand * wide * 2 - across) / (wide * 0.7), -1, 1) * 0.9;
                        tx = -sideX * Math.sqrt(1 - k * k) - sideZ * k; tz = -sideZ * Math.sqrt(1 - k * k) + sideX * k;
                    }
                }
                if (stage >= 2) {
                    double k = clamp(-across / (stage == 2 ? wide * 0.55 : 200), -1, 1) * (stage == 2 ? 0.94 : 0.5);
                    tx = sideX * Math.sqrt(1 - k * k) - sideZ * k; tz = sideZ * Math.sqrt(1 - k * k) + sideX * k;
                    if (stage == 2 && Math.abs(across) < 60 && same > 0.95) stage = 3;
                    double zone = g.surfaceY(end[0], end[1]); if (zone < -1000) zone = here;
                    double line = zone + Math.max(0, -along - (big ? 240 : 120)) * SLOPE;
                    gearDown = -along < height / SLOPE + 300 && same > 0.7;
                    if (stage == 3 && line < feet + 6 || stage == 4) { stage = 4; glide = true; phase = GLIDE; speed = vs * (big ? 1.28 : 1.44); gearDown = true; }
                    if (stage >= 2 && stage < 4 && along > -length * 0.55) { stage = 1; hand = 0; }
                    if (glide) {
                        climb = clamp((line - feet) * 0.35, -4, 4) - SLOPE * V * scale;
                        if (agl < (big ? 24 : 13) && -along < 700 || flaring) { flaring = true; phase = FLARE; climb = -Math.max(big ? 1.9 : 0.8, Math.min(SLOPE * V, agl * 0.3)); speed = vs; floats += dt; climb -= Math.min(2.2, Math.max(0, floats - 4) * 0.3); } else floats = 0;
                        if (along > (flaring ? 1100 : 420) && agl > 3 || Math.abs(across) > 70 && agl < 40 && agl > 8) { stage = 1; hand = 0; glide = flaring = gearDown = false; phase = APPROACH; }       // missed: once more round
                    }
                }
            }
        }
        // ------------------------------------------------------------------ how high
        double far = here;
        for (int i = 1; i <= 8; i++) far = Math.max(far, g.surfaceY(s.pos.x + v.x / V * i * 40, s.pos.z + v.z / V * i * 40));
        if (far < here - 400 || far < -1000) far = here;
        ground = Double.isNaN(ground) ? far : far > ground ? Math.min(far, ground + 30 * dt) : Math.max(far, ground - 6 * dt);
        if (!glide) {
            double err = ground + Math.max(floor, aim) - feet, most = V > vs * 1.25 ? Math.min(a.massEmpty > 40000 ? 14 : 30, V * 0.16) : 3;
            double want = clamp(err * 0.16, -Math.min(12, V * 0.08), most);
            climb += clamp(want - climb, -8 * dt, 8 * dt);
            if (err > 40 && phase == EN_ROUTE) phase = CLIMBING;
            if (V < vs * 1.3 && !s.onGround) climb = Math.min(climb, Math.max(1.5, (V - vs) * 0.4));
        }
        if (agl < 18 && !glide && v.y >= -0.5) gearDown = true;
        c.gearUp = !gearDown;
        // ------------------------------------------------------------------ hands on the stick
        double hx = v.x, hz = v.z, hl = Math.hypot(hx, hz);
        if (hl < 5) { hx = fx; hz = fz; hl = 1; }
        double turn = Math.atan2(hx / hl * tz - hz / hl * tx, hx / hl * tx + hz / hl * tz);          // + is to the right
        double most = Math.toRadians(phase == FLARE ? 4 : glide ? 18 : agl < 40 ? 12 : Math.toDegrees(slant)), bank = Math.toRadians(s.q.bankDeg());
        double lean = clamp(turn * (glide ? 1.1 : 1.5), -most, most);
        double r = clamp((lean - bank) * 2.2 - s.omega.x * 0.9, -1, 1);
        double gamma = Math.asin(clamp(v.y / V, -1, 1)), e = Math.asin(clamp(climb / V, -0.35, 0.35)) - gamma;
        double bends = Double.isNaN(path) ? 0 : (gamma - path) / dt; path = gamma;              // a big one answers late: lean against the change itself
        curl += (bends - curl) * 0.35;
        trim = clamp(trim + e * dt * (big ? 0.45 : 1.4), -0.35, 0.35);
        double p = clamp(e * (big ? 6 : 5) + trim - (big ? curl * 7 : 0) + (1 / Math.max(0.6, Math.cos(bank)) - 1) * 0.9 - s.omega.y * 0.8, -0.6, 0.8);
        if (phase == FLARE && agl < 5) p = Math.max(p, clamp((Math.toRadians(4) - Math.asin(clamp(f.y, -1, 1))) * 4, -0.1, 0.5));
        pushed += clamp(p - pushed, -4 * dt, 4 * dt); rolled += clamp(r - rolled, -5 * dt, 5 * dt);
        c.pitch = pushed; c.roll = rolled;
        double lack = speed - V;
        c.throttle = phase == FLARE && agl < 8 ? 0 : clamp(0.42 + lack * 0.05 + climb * 0.02 + power, 0, 1);
        c.brake = lack < (glide ? -2 : -9) && phase != CLIMBING;                                          // air brakes
        power = clamp(power + clamp(lack, -8, 8) * dt * 0.01, -0.42, 0.55);
    }
    private double floats, power, hand, path = Double.NaN, curl;
    private boolean flaring;
    /** The circle it flies now, blocks. */
    public double loiter = LOITER;
    /** How wide it turns, in blocks of the world. */
    static double radius(double v, double bank) { return v * v * FlightModel.worldScale(v) / (9.81 * Math.tan(bank)); }

    private static void steer(Controls c, double fx, double fz, double tx, double tz, double V) {
        double e = Math.atan2(fx * tz - fz * tx, fx * tx + fz * tz);
        c.yaw = clamp(e * (V > 25 ? 3 : 2.5), -1, 1);
    }
    /** Blocks to the next point. */
    public double left(V3 at) { return points.isEmpty() || mode == HOLD ? 0 : Math.hypot(points.get(Math.min(leg, points.size() - 1))[0] - at.x, points.get(Math.min(leg, points.size() - 1))[1] - at.z); }
    private static double clamp(double v, double a, double b) { return Math.max(a, Math.min(b, v)); }
}
