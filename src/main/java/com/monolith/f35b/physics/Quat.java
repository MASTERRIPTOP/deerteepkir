package com.monolith.f35b.physics;

/**
 * Unit quaternion, body -> world. This is what lets the jet loop, roll inverted and hold any
 * attitude at all: Minecraft's yaw/pitch pair gimbal-locks straight up and cannot express roll.
 */
public final class Quat {
    public static final Quat ID = new Quat(0, 0, 0, 1);
    public final double x, y, z, w;

    public Quat(double x, double y, double z, double w) { this.x = x; this.y = y; this.z = z; this.w = w; }

    public static Quat axisAngle(V3 axis, double rad) {
        V3 a = axis.norm();
        double h = rad * 0.5, s = Math.sin(h);
        return new Quat(a.x * s, a.y * s, a.z * s, Math.cos(h));
    }

    /** Body-frame angular velocity (rad/s) integrated over dt into a rotation increment. */
    public static Quat fromOmega(V3 omega, double dt) {
        double ang = omega.len() * dt;
        if (ang < 1e-9) return ID;
        return axisAngle(omega, ang);
    }

    /** this * o  (apply o first, then this). */
    public Quat mul(Quat o) {
        return new Quat(
            w * o.x + x * o.w + y * o.z - z * o.y,
            w * o.y - x * o.z + y * o.w + z * o.x,
            w * o.z + x * o.y - y * o.x + z * o.w,
            w * o.w - x * o.x - y * o.y - z * o.z);
    }

    public Quat conj() { return new Quat(-x, -y, -z, w); }

    public Quat normalize() {
        double l = Math.sqrt(x * x + y * y + z * z + w * w);
        if (l < 1e-12) return ID;
        return new Quat(x / l, y / l, z / l, w / l);
    }

    /** Rotate a vector from body space into world space. */
    public V3 rot(V3 v) {
        double tx = 2 * (y * v.z - z * v.y);
        double ty = 2 * (z * v.x - x * v.z);
        double tz = 2 * (x * v.y - y * v.x);
        return new V3(
            v.x + w * tx + (y * tz - z * ty),
            v.y + w * ty + (z * tx - x * tz),
            v.z + w * tz + (x * ty - y * tx));
    }

    /** Rotate a vector from world space into body space. */
    public V3 inv(V3 v) { return conj().rot(v); }

    public V3 right()   { return rot(new V3(1, 0, 0)); }
    public V3 up()      { return rot(new V3(0, 1, 0)); }
    /** Model nose points along -Z. */
    public V3 forward() { return rot(new V3(0, 0, -1)); }

    public static Quat slerp(Quat a, Quat b, double t) {
        double d = a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w;
        if (d < 0) { b = new Quat(-b.x, -b.y, -b.z, -b.w); d = -d; }
        if (d > 0.9995) {
            return new Quat(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t,
                            a.z + (b.z - a.z) * t, a.w + (b.w - a.w) * t).normalize();
        }
        double th0 = Math.acos(d), th = th0 * t;
        double s0 = Math.sin(th0), s1 = Math.sin(th0 - th) / s0, s2 = Math.sin(th) / s0;
        return new Quat(a.x * s1 + b.x * s2, a.y * s1 + b.y * s2,
                        a.z * s1 + b.z * s2, a.w * s1 + b.w * s2).normalize();
    }

    /** Yaw in degrees for Minecraft (0 = facing +Z / south), from the nose direction. */
    public float mcYaw() {
        V3 f = forward();
        return (float) (-Math.toDegrees(Math.atan2(f.x, f.z)));
    }

    public float mcPitch() {
        V3 f = forward();
        return (float) (-Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, f.y)))));
    }

    /** Bank angle in degrees, positive = right wing down. */
    public double bankDeg() {
        V3 r = right(), f = forward();
        V3 horizRight = new V3(-f.z, 0, f.x).norm();   // level right = forward x up
        if (horizRight.lenSq() < 1e-6) return 0;
        double c = Math.max(-1, Math.min(1, r.dot(horizRight)));
        double s = r.y;
        return Math.toDegrees(Math.atan2(-s, c));
    }

    public static Quat fromYawPitchRoll(double yawDeg, double pitchDeg, double rollDeg) {
        Quat qy = axisAngle(new V3(0, 1, 0), Math.toRadians(180.0 - yawDeg));
        Quat qp = axisAngle(new V3(1, 0, 0), Math.toRadians(-pitchDeg));
        Quat qr = axisAngle(new V3(0, 0, 1), Math.toRadians(rollDeg));
        return qy.mul(qp).mul(qr).normalize();
    }

    public float[] toFloats() { return new float[]{(float) x, (float) y, (float) z, (float) w}; }

    public boolean finite() {
        return !(Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z) || Double.isNaN(w));
    }

    @Override public String toString() { return String.format("q(%.3f %.3f %.3f %.3f)", x, y, z, w); }
}
