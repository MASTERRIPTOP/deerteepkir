package com.monolith.f35b.physics;

/** What every simulated hull has in common; the state classes of all vehicles grow from it. */
public class Rigid implements Body {
    public V3 pos = V3.ZERO, vel = V3.ZERO, omega = V3.ZERO;
    public Quat q = Quat.ID;
    /** Size and weight, set by whoever owns the hull. */
    public Shape shape = Shape.of(1000, new V3(1000, 1000, 1000), 0, 1, -1, -1, -1, 1, 1, 1);
    /** The part of its way through the world it may make: less than 1 while the land ahead has not come yet, see {@link Ahead}. */
    public double ready = 1;
    /** Movement of the air around it, m/s. */
    public V3 wind = V3.ZERO;
    /** Part of it that is under water, and how full it has run: 0..1. */
    public double wet, flood;
    /** The land under its wheels or tracks. */
    public final Road road = new Road();
    /** What it rolls on, null for tracks, wings and keels. */
    public Tyres tyres;
    /** The tyres, if anything about them is not as usual. */
    public final Tyres odd() { return tyres != null && tyres.changed ? tyres : null; }

    public V3 cog() { return pos; }
    public V3 speed3() { return vel; }
    public V3 spin() { return omega; }
    public Quat pose3() { return q; }
    public Shape shape() { return shape; }
    public void put(V3 at, V3 speed, V3 spin) { pos = at; vel = speed; omega = spin; }
    /** Turned about the upright axis together with what it stands on. */
    public void turn(double a) { q = Quat.axisAngle(new V3(0, 1, 0), a).mul(q).normalize(); }
    public boolean finite() { return pos.finite() && vel.finite() && omega.finite() && q.finite(); }

    /** One free step for something that has no engine and no wheels left. */
    public void fall(double dt) {
        vel = vel.add(new V3(0, -Dynamics.G * dt, 0)).sub(vel.sub(wind).mul(Math.min(0.5, vel.sub(wind).len() * 0.0022 * dt * Math.min(12, 9000 / shape.mass()))));
        pos = pos.add(vel.mul(dt));
        V3 i = shape.inertia(), h = new V3(omega.x * i.x, omega.y * i.y, omega.z * i.z), t = omega.cross(h).neg();
        omega = omega.add(new V3(t.x / i.x, t.y / i.y, t.z / i.z).mul(dt)).mul(1 - 0.12 * dt).clampLen(9);
        q = q.mul(Quat.fromOmega(omega, dt)).normalize();
    }
}
