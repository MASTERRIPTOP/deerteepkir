package com.monolith.f35b.physics;

import java.util.IdentityHashMap;
import java.util.Map;

/** Sizes and weights of everything, from the numbers the vehicles already have. */
public final class Shapes {
    private static final Map<Object, Body.Shape> KNOWN = new IdentityHashMap<>();

    public static synchronized Body.Shape tank(TankModel.Spec s) {
        return KNOWN.computeIfAbsent(s, k -> {
            double low = Math.min(s.hullLo.y, 0.42 - s.cg), v = (s.hullHi.x - s.hullLo.x) * (s.hullHi.y - low) * (s.hullHi.z - s.hullLo.z);
            return Body.Shape.of(s.mass, new V3(s.ix, s.iy, s.iz), v * 0.86, 0.10,
                    s.hullLo.x, low, s.hullLo.z, s.hullHi.x, s.hullHi.y, s.hullHi.z,
                    s.turretLo.x + s.turretX, s.turretLo.y, s.turretLo.z + s.turretZ, s.turretHi.x + s.turretX, s.turretHi.y, s.turretHi.z + s.turretZ);
        });
    }
    public static synchronized Body.Shape truck() {
        return KNOWN.computeIfAbsent(TruckModel.class, k -> Body.Shape.of(TruckModel.MASS, new V3(74e3, 78e3, 17e3), 19, 0.05, -1.22, 0.45 - TruckModel.CG, -3.6, 1.22, 1.45, 3.5));
    }
    public static synchronized Body.Shape rig(Rig.Spec s) {
        return KNOWN.computeIfAbsent(s, k -> {
            double v = 2 * s.half * (s.top * 0.72 - 0.5) * (s.front + s.back);
            return Body.Shape.of(s.mass, new V3(s.ix, s.iy, s.iz), v * (s.tracked ? 0.8 : 0.42), s.tracked ? 0.09 : 0.05, -s.half, 0.5 - s.cg, -s.front, s.half, s.top * 0.8 - s.cg, s.back);
        });
    }
    public static synchronized Body.Shape pickup(Pickup.Spec s) {
        return KNOWN.computeIfAbsent(s, k -> {
            double l = s.tail - s.nose;
            if (s.ix != 2.0) {                                                                // the convoy: from a quad bike to an eight-wheeler
                double top = s.roof - s.cg, mid = s.boxy ? top * 0.45 : Math.min(top, s.roof * 0.6 - s.cg), low = Math.min(0.34, s.R) + s.R * 0.25 - s.cg, wide = s.half * 0.92;
                return Body.Shape.of(s.mass, new V3(s.ix, s.iy, s.iz).mul(s.mass), 5.6 * Math.pow(s.mass / 2200, 0.85), 0.05,
                        -s.half, low, s.nose, s.half, mid, s.tail, -wide, mid, s.boxy ? s.nose * 0.85 : s.nose * 0.36, wide, top, s.boxy ? s.tail : s.tail * 0.8);
            }
            return Body.Shape.of(s.mass, new V3(s.mass * (l * l + 1.7) / 12, s.mass * (l * l + 4) / 12, s.mass * 0.62), 5.6, 0.05,
                    -s.half, 0.34 - s.cg, s.nose, s.half, 1.12 - s.cg, s.tail, -s.half * 0.8, 1.12 - s.cg, -0.9, s.half * 0.8, s.roof - s.cg, 1.1);
        });
    }
    public static synchronized Body.Shape heli(HeliModel.Spec s) {
        return KNOWN.computeIfAbsent(s, k -> Body.Shape.of(s.mass, new V3(s.ix, s.iy, s.iz), 17 * s.mass / 9800, 0.09,
                -s.box[0], s.box[1], s.box[3], s.box[0], s.box[2], 1.6, -0.45, 0.1, 1.6, 0.45, s.box[2] * 0.75, s.box[4]));
    }
    public static synchronized Body.Shape jet(Airframe a, V3 core) {
        return KNOWN.computeIfAbsent(a, k -> {
            double w = Math.min(core.x, 1.6 + a.span * 0.06), low = -a.bellyClearance * 0.8;
            return Body.Shape.of(a.massEmpty + a.fuelMax * 0.5, new V3(a.iyy, a.izz, a.ixx), (a.massEmpty + a.fuelMax * 0.5) / 820, 0.05,
                    -w, low, -core.z * 1.15, w, core.y * 0.6, core.z * 1.15,
                    -a.span / 2, -0.35, -a.mac * 0.25, a.span / 2, 0.35, a.mac * 0.4);
        });
    }
    /** A transport with a ramp: behind the edge of the hold the tail hangs high, and whoever wants in stands under it. */
    public static synchronized Body.Shape freighter(Airframe a, V3 core, double edge, double tail) {
        return KNOWN.computeIfAbsent(a, k -> {
            double w = core.x, low = -a.bellyClearance * 0.8, m = a.massEmpty + a.fuelMax * 0.5;
            if (edge < 0) return Body.Shape.of(m, new V3(a.iyy, a.izz, a.ixx), m / 820, 0.05,              // loaded through the nose: that end hangs high when it is open
                    -w, low, edge, w, core.y * 0.6, tail - 10,
                    -a.span / 2, 2.4, -a.mac * 0.3, a.span / 2, 4.2, a.mac * 0.9,
                    -w * 0.8, 1.9, edge - 6, w * 0.8, core.y, edge,
                    -w * 0.7, 0.9, tail - 10, w * 0.7, core.y, tail);
            return Body.Shape.of(m, new V3(a.iyy, a.izz, a.ixx), m / 820, 0.05,
                    -w, low, -core.z * 1.15, w, core.y * 0.6, edge,
                    -a.span / 2, 1.2, -a.mac * 0.25, a.span / 2, 2.2, a.mac * 0.4,
                    -w * 0.8, 0.9, edge, w * 0.8, core.y, tail);
        });
    }
    private Shapes() { }
}
