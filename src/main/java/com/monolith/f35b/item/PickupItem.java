package com.monolith.f35b.item;

import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

import java.util.function.Supplier;

public class PickupItem extends Item {
    private final Supplier<EntityType<PickupEntity>> type;
    public PickupItem(Properties p, Supplier<EntityType<PickupEntity>> type) { super(p); this.type = type; }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        var level = c.getLevel();
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockPos pos = c.getClickedPos().above();
        PickupEntity t = type.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (t == null) return InteractionResult.FAIL;
        t.setPos(pos.getX() + 0.5, pos.getY() + t.spec.cg, pos.getZ() + 0.5);
        t.st.pos = new V3(t.getX(), t.getY(), t.getZ());
        t.st.q = Quat.fromYawPitchRoll(c.getPlayer() == null ? 0 : c.getPlayer().getYRot(), 0, 0);
        level.addFreshEntity(t); com.monolith.f35b.suit.Livery.place(t, c.getPlayer());
        if (c.getPlayer() == null || !c.getPlayer().hasInfiniteMaterials()) c.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
