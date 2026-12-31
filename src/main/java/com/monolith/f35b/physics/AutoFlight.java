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
    public static final int IDLE = 0, ROLLING = 1, CLIMBING = 2, EN_ROUTE = 3, CIRCLING = 4, APPROACH = 5, GLIDE = 6, FLARE = 7, BRAKING = 8, DONE = 9, /* turns on the ground to where there is room to run */ LINING = 10, /* has given up: nowhere to run from here */ NO_ROOM = 11, /* waits for the server's word about the far end of its run */ LOOKING = 12;
    public static final double SLOPE = 0.065, LOITER = 420;

    public int mode, leg, phase;
    /** Blocks above the ground, the course as a unit vector. */
    public double height = 120, cx, cz = -1;
    public final List<double[]> points = new ArrayList<>();
    private double ground = Double.NaN, climb, run, sideX, sideZ, trim, pushed, rolled;
    private int stage;
    /** The run it needs to get off the ground and the clear run it has found, blocks: for the display and for the refusal. */
    public double need, room;
    private int looked;                                                     // 0 not yet, 1 turning to the run it chose, 2 on it, 3 waiting for the server's word

    /**
     * The strip at the end of the way. A machine that is told to land comes down where the last point is, along the last leg: nobody has looked whether
     * that is a field, a wood or the sea. It is far beyond what its side is shown, so the server is asked, as for the run before take-off:
     * 0 nothing to ask, 1 to be asked, 2 asked, 3 there is a strip, 4 there is none on any course and it does not land.
     */
    public int strip;
    /** What a landing takes, blocks, and what is asked: from where, which way. */
    public double landNeed, askX, askZ, askDx, askDz;
    private int stripTry; private double baseX, baseZ, stripWait;
    private static final int[] OTHER = {40, -40, 80, -80, 120, -120, 160};
    private void wantStrip() { double[] end = points.get(points.size() - 1); askDx = sideX; askDz = sideZ; askX = end[0] - sideX * 60; askZ = end[1] - sideZ * 60; strip = 1; }
    /** What the server found along the course it was asked about. No: the next course round the point is asked, and the approach begins anew on that one. */
    public void landAnswer(double clear) {
        if (strip != 2 || mode != LAND || points.isEmpty()) return;
        if (Math.abs(clear) >= landNeed * 0.85 + 50) { strip = 3; return; }
        if (stripTry >= OTHER.length) { strip = 4; mode = ROUTE; stage = 0; flaring = false; return; }                 // it stays in the air, over the point
        double t = Math.toRadians(OTHER[stripTry++]); sideX = baseX * Math.cos(t) - baseZ * Math.sin(t); sideZ = baseX * Math.sin(t) + baseZ * Math.cos(t);
        if (stage < 4 || !flaring) { stage = 1; hand = 0; flaring = false; }
        wantStrip();
    }
    public boolean on() { return mode != OFF; }
    /** A gunship goes round the last point at this distance, blocks; 0: as wide as it likes. */
    public double tight;
    public void off() { tight = 0; mode = OFF; phase = IDLE; stage = 0; ground = Double.NaN; }

    public void start(int mode, FlightState s) {
        this.mode = mode; leg = 0; stage = 0; phase = IDLE; ground = Double.NaN; climb = s.vel.y; run = 0; trim = 0; pushed = rolled = 0; hand = 0; flaring = false; path = Double.NaN; curl = 0; power = 0; looked = 0; need = room = 0; giveUp = false; ask = 0; no.clear(); waited = 0; strip = 0; stripTry = 0;
        V3 f = s.q.forward(); double l = Math.hypot(f.x, f.z);
        cx = l < 1e-6 ? 0 : f.x / l; cz = l < 1e-6 ? -1 : f.z / l;
    }

    /** Goes on where the other side left off. */
    public void resume(int mode, int leg, int stage, FlightState s) {
        start(mode, s); this.leg = leg; carried = stage;
    }
    public int stage() { return stage; }
    private int carried;

    /** Blocks of level ground it takes to get into the air from standing, with something over. */
    public static double runway(Airframe a, double fuel) {
        double m = a.massEmpty + fuel, v = stall(a, fuel) * 1.15, acc = Math.max(1.2, 0.8 * a.thrustMil / m - 0.4);
        return clamp(v * v / (2 * acc) * 1.2 + 40, 90, 1400);
    }
    /**
     * How far a machine can run from a place along a course before the ground stops being a runway: before it steps up or down, climbs or
     * falls away, turns to water, or something stands where a wing would pass.
     * @param half half the wing and a little, blocks  @param most as far as it is looked at
     * @return blocks of clear run; with a minus when the run did not end but the land this side knows did: clear as far as anybody here can tell
     */
    public static double clear(FlightModel.Ground g, double x, double z, double dx, double dz, double half, double most) {
        double y0 = g.surfaceY(x, z), prev = y0;
        if (y0 < -1000) return 0;
        for (double d = 2; d <= most; d += 2) {
            double px = x + dx * d, pz = z + dz * d, h = g.surfaceY(px, pz);
            if (h < -1000) return -(d - 2);
            if (g.water(px, pz) || Math.abs(h - prev) > 1.05 || Math.abs(h - y0) > 2.5 + d * 0.03) return d - 2;
            for (int sg = -1; sg <= 1; sg += 2) for (double out = half; out > 1; out -= 4) {
                double wh = g.surfaceY(px - dz * out * sg, pz + dx * out * sg);
                if (wh > -1000 && wh > h + 1.6) return d - 2;                          // a tree, a wall, a bank under the wing
            }
            prev = h;
        }
        return most;
    }
    /**
     * Looks round for a run from where it stands: along the nose first, then the nearest course to either side. A course that is clear and long
     * enough is taken. One that is clear as far as this side can see, and that is at least a hundred blocks, is taken too, and the server is
     * asked about the rest of it: it can look farther than any player is shown. Courses the server has said no to are not asked again.
     * @return false if there is no course at all
     */
    private boolean choose(Airframe a, FlightState s, FlightModel.Ground g) {
        need = runway(a, s.fuel);
        double half = a.span * 0.5 + 1.5, most = need * 1.35 + 60, hx = cx, hz = cz, ux = 0, uz = 0, un = 0, far = 0;
        for (int i = 0; i <= 18; i++) for (int sg = -1; sg <= 1; sg += 2) {
            if ((i == 0 || i == 18) && sg > 0) break;
            double t = Math.toRadians(10 * i * sg), nx = hx * Math.cos(t) - hz * Math.sin(t), nz = hx * Math.sin(t) + hz * Math.cos(t);
            boolean said = false; for (double[] n : no) if (n[0] * nx + n[1] * nz > n[2]) said = true;
            if (said) continue;
            double c = clear(g, s.pos.x, s.pos.z, nx, nz, half, most);
            if (c >= need * 0.85) { cx = nx; cz = nz; room = c; ask = 0; return true; }
            if (c < 0 && -c >= Math.min(need * 0.85, 100) && un == 0) { ux = nx; uz = nz; un = -c; }
            far = Math.max(far, Math.abs(c));
        }
        if (un > 0) { cx = ux; cz = uz; room = un; ask = 1; return true; }
        room = far; return false;
    }
    /** What the server found along the course it was asked about: blocks of clear run, with a minus if even it could not see to the end. */
    public void answer(double clear) {
        if (ask != 2) return;
        ask = 0;
        if (Math.abs(clear) >= need * 0.85) { room = Math.abs(clear); return; }                   // yes: the one who waits sees that nothing is asked any more
        no.add(new double[]{cx, cz, 0.9}); room = Math.abs(clear); looked = 0;                   // not this way, nor a little to either side of it: what stops a run a kilometre out is wide. Look round again
        if (no.size() > 8) giveUp = true;
    }
    /** 1: the far part of the chosen run is to be asked of the server, 2: asked, the answer is awaited. The side that flies does the asking. */
    public int ask;
    private final List<double[]> no = new ArrayList<>();
    private double waited;
    private boolean giveUp;
    /** Speed at which the wing just carries the weight, flaps out, m/s. */
    public static double stall(Airframe a, double fuel) { return Math.sqrt(2 * (a.massEmpty + fuel) * 9.81 / (1.225 * a.wingArea * 1.55)); }
    public static double cruise(Airframe a, double fuel) { return a.slow < 70 ? stall(a, fuel) * (a.prop > 0 ? 2.1 : 2.6) : Math.max(105, Math.min(a.massEmpty > 40000 ? 150 : 210, stall(a, fuel) * 2.5)); }

    public void step(Airframe a, FlightState s, Controls c, FlightModel.Ground g, double dt) {
        if (mode == OFF) return;
        if (strip == 2) { stripWait += dt; if (stripWait > 45) { strip = 1; stripWait = 0; } } else stripWait = 0;         // an answer that never came is asked for again
        c.pitch = c.roll = c.yaw = c.climb = 0; c.stovlLever = 0; c.afterburner = false; c.brake = false; c.highAlpha = false; c.engineOn = true; c.gearUp = true;
        V3 f = s.q.forward(), v = s.vel;
        double fl = Math.max(1e-6, Math.hypot(f.x, f.z)), fx = f.x / fl, fz = f.z / fl, V = Math.max(1, v.len()), vs = stall(a, s.fuel), scale = FlightModel.worldScale(V);
        double feet = s.pos.y - (a.gearLeft.z + a.wheelR), here = g.surfaceY(s.pos.x, s.pos.z), agl = feet - here;
        // ------------------------------------------------------------------ on the runway
        if (s.onGround && stage == 0 && !flaring && phase != BRAKING) {
            c.gearUp = false; run += dt;
            double half = a.span * 0.5 + 1.5, off = Math.abs(Math.atan2(fx * cz - fz * cx, fx * cx + fz * cz));
            // it does not run where the nose happens to point: first it looks whether there is a run at all, and where
            if (giveUp) { c.throttle = 0; c.brake = true; if (v.len() < 0.6) { mode = OFF; stage = 0; phase = NO_ROOM; } return; }
            if (looked == 0) { if (!choose(a, s, g)) { giveUp = true; return; } waited = 0; looked = ask != 0 ? 3 : Math.abs(Math.atan2(fx * cz - fz * cx, fx * cx + fz * cz)) > Math.toRadians(4) ? 1 : 2; off = Math.abs(Math.atan2(fx * cz - fz * cx, fx * cx + fz * cz)); }
            if (looked == 3) {                                                             // it stands and waits for the server's word on the part of the run nobody here can see
                phase = LOOKING; c.throttle = 0; c.brake = true; waited += dt;
                if (ask == 0) looked = off > Math.toRadians(4) ? 1 : 2;                    // yes: answer() has cleared it
                else if (waited > 40) { giveUp = true; ask = 0; }                          // nobody answers: it does not go on a guess
                return;
            }
            if (looked == 1) {                                                             // round on the spot, slowly, until the nose is on the run
                phase = LINING; c.throttle = s.engine >= 1 ? (V < 3.5 ? 0.42 : 0.12) : 0; c.brake = s.engine < 1 || V > 6;
                steer(c, fx, fz, cx, cz, V);
                if (off < Math.toRadians(3)) { double r = clear(g, s.pos.x, s.pos.z, cx, cz, half, need * 1.35 + 60); if (r >= 0 && r < need * 0.85 || r < 0 && -r < Math.min(need * 0.85, 60)) { no.add(new double[]{cx, cz, 0.996}); looked = 0; if (no.size() > 8) giveUp = true; return; } looked = 2; }
                return;
            }
            phase = ROLLING;
            c.throttle = s.engine >= 1 ? 1 : 0; c.brake = s.engine < 1;
            steer(c, fx, fz, cx, cz, V);
            if (V > vs * 1.12) c.pitch = clamp((Math.toRadians(9) - Math.asin(clamp(f.y, -1, 1))) * 5, 0, 1);
            // and while it runs it keeps looking: what was clear may not be (a truck drove on, the land came late). It stops while it still can
            if (V > 8 && V < vs * 0.95 && (int) (run * 20) % 4 == 0) {
                double seen = clear(g, s.pos.x, s.pos.z, fx, fz, half, 220), ahead = Math.abs(seen), stop = V * V / (2 * 4.5) + 12, more = Math.max(0, (vs * 1.15) * (vs * 1.15) - V * V) / (2 * Math.max(1.2, 0.8 * a.thrustMil / (a.massEmpty + s.fuel) - 0.4));
                if (seen >= 0 && ahead < 218 && ahead < more && ahead > stop) { giveUp = true; room = ahead; }     // something real in the way, not merely the end of what is known
            }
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
                double ring = tight > 0 ? tight : Math.max(LOITER, radius(vs * 1.9, slant * 0.72));
                phase = d > ring * 1.6 ? EN_ROUTE : CIRCLING; loiter = ring;
                if (d < ring * 3) speed = Math.min(speed, vs * (tight > 0 ? 1.5 : 1.9));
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
                    baseX = sideX; baseZ = sideZ; stripTry = 0; landNeed = clamp(runway(a, s.fuel) * 0.9, 200, 1300);
                    if (stage == 4) strip = 3; else wantStrip();                               // one that is handed over on the glide has been looked at already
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
                    if (stage == 3 && line < feet + 6 && strip == 3 || stage == 4) { stage = 4; glide = true; phase = GLIDE; speed = vs * (big ? 1.28 : 1.44); gearDown = true; }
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
