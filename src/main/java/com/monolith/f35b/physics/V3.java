package com.monolith.f35b.physics;

/** Minimal immutable 3-vector. No Minecraft / JOML dependency so the flight model is unit-testable. */
public final class V3 {
    public static final V3 ZERO = new V3(0, 0, 0);
    public final double x, y, z;

    public V3(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }

    public V3 add(V3 o)        { return new V3(x + o.x, y + o.y, z + o.z); }
    public V3 sub(V3 o)        { return new V3(x - o.x, y - o.y, z - o.z); }
    public V3 mul(double s)    { return new V3(x * s, y * s, z * s); }
    public V3 neg()            { return new V3(-x, -y, -z); }
    public double dot(V3 o)    { return x * o.x + y * o.y + z * o.z; }
    public V3 cross(V3 o)      { return new V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }
    public double len()        { return Math.sqrt(x * x + y * y + z * z); }
    public double lenSq()      { return x * x + y * y + z * z; }

    public V3 norm() {
        double l = len();
        return l < 1e-9 ? ZERO : new V3(x / l, y / l, z / l);
    }

    public V3 clampLen(double max) {
        double l = len();
        return l <= max ? this : mul(max / l);
    }

    public boolean finite() {
        return !(Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z)
              || Double.isInfinite(x) || Double.isInfinite(y) || Double.isInfinite(z));
    }

    @Override public String toString() { return String.format("(%.2f, %.2f, %.2f)", x, y, z); }
}
