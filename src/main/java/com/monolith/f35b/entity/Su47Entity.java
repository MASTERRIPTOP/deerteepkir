package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Airframe;
import com.monolith.f35b.physics.V3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Su-47 Berkut. Forward-swept wing, canards, thrust vectoring; missiles and bombs hang outside. */
public class Su47Entity extends AircraftEntity {
    public Su47Entity(EntityType<? extends Su47Entity> type, Level level) { super(type, level); }

    @Override public Airframe airframe() { return Airframe.SU47; }
    @Override public String assetKey() { return "su47"; }
    @Override protected V3 eyeOffset() { return new V3(0, 1.14, -6.62); }
    @Override public JetArms.Slot[] arms() { return JetArms.SU47; }
}
