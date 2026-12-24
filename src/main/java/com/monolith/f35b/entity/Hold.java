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
 */
public record Hold(double half, double floor, double head, V3[] berth, double edge, double mouth, boolean drops) {
    /** -1 for a bow ramp, +1 for one at the stern. */
    public int out() { return mouth < edge ? -1 : 1; }

    /** Two tanks one behind the other. */
    public static final Hold IL76 = new Hold(1.86, -2.26, 3.4, new V3[]{new V3(0, 0, -5.4), new V3(0, 0, 4.9)}, 10.0, 14.6, true);
    /** Three lanes, three rows. */
    public static final Hold ZUBR = new Hold(6.1, 3.22, 4.7, berths(), -26.3, -33.4, false);
    /** A car or an armoured carrier; what does not fit goes on the hook. */
    public static final Hold MI26 = new Hold(1.58, -1.78, 3.05, new V3[]{new V3(0, 0, 0.2)}, 3.9, 7.4, false);
    private static V3[] berths() {
        V3[] b = new V3[9];
        for (int i = 0; i < 9; i++) b[i] = new V3((i % 3 == 0 ? 0 : i % 3 == 1 ? -4.05 : 4.05), 0, 11.5 - (i / 3) * 11.0);          // the far end fills up first
        return b;
    }
}
