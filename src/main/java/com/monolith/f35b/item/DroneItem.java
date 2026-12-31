package com.monolith.f35b.item;

import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.RampEntity;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

import java.util.function.Supplier;

/** Unfolds the catapult with the drone on it, pointing where the player looks. */
public class DroneItem extends Item {
    private final Supplier<EntityType<DroneEntity>> type;

    public DroneItem(Properties p, Supplier<EntityType<DroneEntity>> type) { super(p); this.type = type; }

    public DroneEntity make(ServerLevel l) { return type.get().create(l, EntitySpawnReason.SPAWN_ITEM_USE); }
    public com.monolith.f35b.physics.DroneModel.Spec spec() { String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this).getPath(); for (var k : com.monolith.f35b.physics.DroneModel.ALL) if (k.id().equals(id)) return k; return com.monolith.f35b.physics.DroneModel.QUAD; }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (!(c.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos pos = c.getClickedPos().above();
        DroneEntity d = type.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (d == null) return InteractionResult.FAIL;
        float yaw = c.getPlayer() == null ? 180 : c.getPlayer().getYRot();
        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
        d.onRail(new V3(x, y, z), yaw);
        if (c.getPlayer() != null) d.ownedBy(c.getPlayer());
        level.addFreshEntity(d); com.monolith.f35b.suit.Livery.place(d, c.getPlayer());
        if (!d.spec.plane() && !d.spec.copter()) RampEntity.place(level, d, x, y, z, yaw);
        if (c.getPlayer() == null || !c.getPlayer().hasInfiniteMaterials()) c.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
