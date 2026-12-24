package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Airframe;
import com.monolith.f35b.physics.V3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A-10C Thunderbolt II. The aircraft built around a seven-barrel gun. */
public class A10Entity extends AircraftEntity {
    public A10Entity(EntityType<? extends A10Entity> type, Level level) { super(type, level); }

    @Override public Airframe airframe() { return Airframe.A10; }
    @Override public String assetKey() { return "a10"; }
    @Override protected V3 eyeOffset() { return new V3(0, 1.00, -3.95); }
    @Override public JetArms.Slot[] arms() { return JetArms.A10; }
}
