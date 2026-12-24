package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Airframe;
import com.monolith.f35b.physics.V3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Su-57 Felon. No lift fan, but all-aspect thrust vectoring and a far higher AoA limit. */
public class Su57Entity extends AircraftEntity {
    public Su57Entity(EntityType<? extends Su57Entity> type, Level level) {
        super(type, level);
    }

    @Override public Airframe airframe() { return Airframe.SU57; }
    @Override public String assetKey() { return "su57"; }
    @Override protected V3 eyeOffset() { return new V3(0, 0.99, -5.62); }
    @Override public JetArms.Slot[] arms() { return JetArms.SU57; }
}
