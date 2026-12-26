package com.monolith.f35b.entity;

import com.monolith.f35b.physics.V3;
import net.minecraft.world.phys.Vec3;

/** A vehicle with a squad in the back. */
public interface Carrier {
    /** A point on the way from the bench to the ground, t = 0..1; lane tells the two files apart. */
    Vec3 onRamp(double t, double lane);
    /** Where that way ends. */
    Vec3 foot(double lane);
    default double lane(int slot) { return slot % 2 == 0 ? -0.35 : 0.35; }
    /** True while the squad belongs outside. */
    boolean squadOut();
    /** 1 when the way in and out is free. */
    double open();
    void seat(SoldierEntity s);
    /** Place around the vehicle, or null to stay put: it has flown away. */
    Vec3 ring(int slot);
    /** Ticks spent on the way, and how far along it one still has to stoop. */
    default int walk() { return 26; }
    default double stoop() { return 0.74; }
}
