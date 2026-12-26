package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Airframe;
import com.monolith.f35b.physics.V3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class F35BEntity extends AircraftEntity {
    public F35BEntity(EntityType<? extends F35BEntity> type, Level level) {
        super(type, level);
    }

    @Override public Airframe airframe() { return Airframe.F35B; }
    @Override public String assetKey() { return "f35b"; }
    @Override protected V3 eyeOffset() { return new V3(0, 0.90, -4.46); }
    @Override public JetArms.Slot[] arms() { return JetArms.F35B; }
}
