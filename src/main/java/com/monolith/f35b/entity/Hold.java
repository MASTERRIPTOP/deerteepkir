package com.monolith.f35b.entity;

import com.monolith.f35b.physics.V3;

/**
 * A cargo hold.
 *
 * @param half   half the clear width, metres
 * @param floor  height of the floor above the entity's own position
 * @param head   clear height
 * @param berth  where the middle of a load stands: x to the right, z along the hull, nose is negative
 * @param edge   where the floor ends and the ramp begins
 * @param mouth  where the ramp touches the ground; beyond the edge, towards the bow or the stern
 * @param drops  can let its load go in the air, on parachutes
 * @param stern  where it goes over the edge in the air; the Ruslan is loaded through the nose and emptied through the tail
 * @param edge2  a second ramp at the other end, if it has one: where the floor ends there; NaN if not
 * @param mouth2 and where that ramp touches the ground
 */
public record Hold(double half, double floor, double head, V3[] berth, double edge, double mouth, boolean drops, double stern, double edge2, double mouth2) {
    public Hold(double half, double floor, double head, V3[] berth, double edge, double mouth, boolean drops) { this(half, floor, head, berth, edge, mouth, drops, mouth + 7, Double.NaN, Double.NaN); }
    public Hold(double half, double floor, double head, V3[] berth, double edge, double mouth, boolean drops, double stern) { this(half, floor, head, berth, edge, mouth, drops, stern, Double.NaN, Double.NaN); }
    private static final java.util.Map<Hold, Hold> OTHER = new java.util.IdentityHashMap<>();
    /** The same hold seen from its other ramp: the same berths, the same floor, the way in and out at the other end. Null if there is only one. */
    public Hold other() { if (Double.isNaN(edge2)) return null; synchronized (OTHER) { return OTHER.computeIfAbsent(this, h -> new Hold(half, floor, head, berth, edge2, mouth2, drops, stern, Double.NaN, Double.NaN)); } }
    /** End 0 is the ramp it was built around, end 1 the other one. */
    public Hold end(int i) { Hold o = i == 0 ? null : other(); return o == null ? this : o; }
    /** -1 for a bow ramp, +1 for one at the stern. */
    public int out() { return mouth < edge ? -1 : 1; }

    /** Two tanks one behind the other. */
    public static final Hold IL76 = new Hold(1.86, -2.26, 3.4, new V3[]{new V3(0, 0, -5.4), new V3(0, 0, 4.9)}, 10.0, 14.6, true);
    /** Two tanks one behind the other and room to walk round them. */
    public static final Hold C17 = new Hold(2.70, -3.05, 4.1, new V3[]{new V3(0, 0, -8.6), new V3(0, 0, 1.7)}, 7.4, 13.2, true);
    /** Four tanks one behind the other. The nose lifts and the tail opens, as on the real one: a load drives in at one end and out at the other. */
    public static final Hold AN124 = new Hold(3.1, -2.65, 4.3, new V3[]{new V3(0, 0, 8.3), new V3(0, 0, -1.0), new V3(0, 0, -10.3), new V3(0, 0, -19.6)}, -24.65, -32.4, true, 27.5, 13.0, 19.5);
    /** Five tanks one behind the other; the tail does not open, so everything goes in and out through the nose. */
    public static final Hold AN225 = new Hold(3.1, -2.65, 4.3, new V3[]{new V3(0, 0, 6.3), new V3(0, 0, -2.0), new V3(0, 0, -10.3), new V3(0, 0, -18.6), new V3(0, 0, -26.9)}, -32.15, -39.9, false);
    /** Three lanes, three rows. */
    public static final Hold ZUBR = new Hold(6.1, 3.22, 4.7, berths(), -26.3, -31.0, false);
    /** A car or an armoured carrier; what does not fit goes on the hook. */
    public static final Hold MI26 = new Hold(1.58, -1.78, 3.05, new V3[]{new V3(0, 0, 0.2)}, 3.9, 7.4, false);
    /** A car, a gun or four quad bikes' worth of boxes. */
    public static final Hold CH47 = new Hold(1.06, -1.39, 1.94, new V3[]{new V3(0, 0, -0.9)}, 3.35, 6.8, false);
    private static V3[] berths() {
        V3[] b = new V3[9];
        for (int i = 0; i < 9; i++) b[i] = new V3((i % 3 == 0 ? 0 : i % 3 == 1 ? -4.05 : 4.05), 0, 11.5 - (i / 3) * 11.0);          // the far end fills up first
        return b;
    }
}
