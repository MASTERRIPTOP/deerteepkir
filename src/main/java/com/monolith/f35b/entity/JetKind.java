package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Airframe;
import com.monolith.f35b.physics.V3;

import java.util.LinkedHashMap;
import java.util.Map;

/** The bonus squadron: one row per aircraft. Everything else is shared, see {@link JetEntity}. */
public final class JetKind {
    /** Engine note: a fighter's scream, the A-10's whine or the low rumble of the big ones. */
    public static final int FIGHTER = 0, ATTACK = 1, HEAVY = 2, LIFT = 3, PISTON = 4, TURBOPROP = 5;

    public final String id;
    public final Airframe airframe;
    /** Eyes of the crew, model axes, from the centre of gravity; the first one flies. */
    public final V3[] seats;
    /** Half sizes of the box that shells hit. */
    public final V3 core;
    public final JetArms.Slot[] arms;
    /** Height of the centre of gravity above the ground, as the mesh stands. */
    public final float cg, width, height;
    public final int sound;
    /** Carries vehicles and drops them; see {@link Hold}. */
    public final Hold hold;

    /** The passengers may go out by the door in the air. */
    public boolean jumps;
    JetKind jump() { jumps = true; return this; }
    JetKind(String id, Airframe a, double cg, double w, double h, V3 core, int sound, Hold hold, JetArms.Slot[] arms, V3... seats) {
        this.id = id; airframe = a; this.cg = (float) cg; width = (float) w; height = (float) h; this.core = core; this.sound = sound; this.hold = hold; this.arms = arms; this.seats = seats;
        ALL.put(id, this);
    }
    private static V3 v(double x, double y, double z) { return new V3(x, y, z); }

    public static final Map<String, JetKind> ALL = new LinkedHashMap<>();
    public static JetKind of(String id) { return ALL.get(id); }

    private static V3[] il76() {
        V3[] s = new V3[14];
        s[0] = v(-0.62, 1.40, -17.75); s[1] = v(0.62, 1.40, -17.75);
        for (int i = 0; i < 12; i++) s[2 + i] = v(i % 2 == 0 ? -1.52 : 1.52, -1.05, -10.6 + (i / 2) * 0.80);      // along the walls, backs to the hull
        return s;
    }

    private static V3[] c17() {
        V3[] s = new V3[26];
        s[0] = v(-0.75, 1.55, -19.30); s[1] = v(0.75, 1.55, -19.30);
        for (int i = 0; i < 24; i++) s[2 + i] = v(i % 2 == 0 ? -2.30 : 2.30, -1.83, -12.6 + (i / 2) * 0.85);
        return s;
    }

    private static V3[] an124() {
        V3[] s = new V3[24];
        s[0] = v(-0.72, 3.42, -25.85); s[1] = v(0.72, 3.42, -25.85);
        for (int i = 0; i < 22; i++) s[2 + i] = v(i % 2 == 0 ? -2.92 : 2.92, -1.42, -16.0 + (i / 2) * 1.9);
        return s;
    }

    static {
        new JetKind("f22", Airframe.F22, 2.05, 15, 4.8, v(2.3, 1.7, 6.5), FIGHTER, null, JetArms.F22, v(0, 1.06, -5.15));
        new JetKind("j20", Airframe.J20, 2.15, 15, 4.8, v(2.3, 1.7, 7), FIGHTER, null, JetArms.J20, v(0, 1.06, -6.05));
        new JetKind("rafale", Airframe.RAFALE, 2.12, 11, 5, v(1.8, 1.7, 5.2), FIGHTER, null, JetArms.RAFALE, v(0, 0.97, -5.20));
        new JetKind("typhoon", Airframe.TYPHOON, 2.16, 11, 5, v(1.8, 1.7, 5.4), FIGHTER, null, JetArms.TYPHOON, v(0, 1.10, -4.95));
        new JetKind("su25", Airframe.SU25, 2.35, 14, 4.6, v(1.9, 1.6, 5), ATTACK, null, JetArms.SU25, v(0, 0.98, -4.05));
        new JetKind("tu160", Airframe.TU160, 4.70, 24, 9, v(4.2, 2.2, 22), HEAVY, null, JetArms.TU160, v(-0.55, 1.03, -22.45), v(0.55, 1.03, -22.45), v(-0.55, 1.03, -21.05), v(0.55, 1.03, -21.05));
        new JetKind("il76", Airframe.IL76, 4.40, 22, 8, v(2.6, 2.7, 18), HEAVY, Hold.IL76, JetArms.IL76, il76());
        new JetKind("c17", Airframe.C17, 4.90, 23, 9, v(3.4, 3.4, 20), HEAVY, Hold.C17, JetArms.C17, c17());
        new JetKind("an124", Airframe.AN124, 4.70, 24, 10, v(3.8, 4.4, 26), HEAVY, Hold.AN124, JetArms.AN124, an124());
        new JetKind("fantom", Airframe.FANTOM, 2.05, 13, 4.4, v(2.1, 1.6, 6), LIFT, null, JetArms.FANTOM, v(0, 0.84, -5.50));
        JetMore.add();
    }
}
