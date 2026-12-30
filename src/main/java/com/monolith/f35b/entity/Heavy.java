package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Body;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rigid;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Has weight: can be rammed, thrown by a blast, turned over, sunk and towed. */
public interface Heavy extends Follow.Seen {
    Solid solid();
    @Override default Follow follow() { return solid().follow; }
    @Override default Quat lies() { return rigid().q; }
    Rigid rigid();
    Body.Shape hullShape();
    /** Moves the entity to where its rigid body is. */
    void applyToEntity();
    /** This client is at the controls. */
    boolean own();
    /** Damage as a share of its full health. Server only. */
    void harm(double share);
    /** What the renderer needs, with every lamp and flame out; and the way back into a copy that nobody else sees. */
    default float[] frozen() { return new float[0]; }
    default void thaw(float[] v, Quat before, Quat now) { }
    /** Held up by air, so the wind matters and the ground is somebody else's business. */
    default boolean flies() { return false; }
    /** Floats by its own means. */
    default boolean swimming() { return false; }
    /** Counts its knocks against walls itself. */
    default boolean dented() { return false; }

    default Entity self() { return (Entity) this; }
    /** The side that is asking is the one that moves it. */
    default boolean here() { Entity e = self(); return e.level().isClientSide() ? own() : !(e.getControllingPassenger() instanceof Player); }
}
