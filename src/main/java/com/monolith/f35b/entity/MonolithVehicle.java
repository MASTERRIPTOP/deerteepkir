package com.monolith.f35b.entity;

/** Anything the player sits inside: hides the rider, blocks the sneak-key exit, skips boat movement checks. */
public interface MonolithVehicle {
    /** True once the hatch or canopy sequence has finished and the crew may get out. */
    boolean mayLeave();
    default boolean mayLeave(net.minecraft.world.entity.Entity who) { return mayLeave(); }
}
