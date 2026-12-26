package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Airframe;
import com.monolith.f35b.physics.V3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** B-2A Spirit, full size. Everything it carries hides behind the bomb bay doors. */
public class B2Entity extends AircraftEntity {
    public B2Entity(EntityType<? extends B2Entity> type, Level level) { super(type, level); }

    @Override public Airframe airframe() { return Airframe.B2; }
    @Override public String assetKey() { return "b2"; }
    @Override protected V3 eyeOffset() { return new V3(-0.62, 0.88, -6.98); }
    @Override public int places() { return 2; }
    @Override public JetArms.Slot[] arms() { return JetArms.B2; }
    /** Thick in the middle, nothing but wing further out: two boxes are enough for shells. */
    @Override protected V3 core() { return new V3(9, 1.9, 8); }
}
