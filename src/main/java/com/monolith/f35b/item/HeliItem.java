package com.monolith.f35b.item;

import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class HeliItem extends Item {
    private final java.util.function.Supplier<net.minecraft.world.entity.EntityType<HeliEntity>> type;
    public HeliItem(Properties p, java.util.function.Supplier<net.minecraft.world.entity.EntityType<HeliEntity>> type) { super(p); this.type = type; }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        var level = c.getLevel();
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockPos pos = c.getClickedPos().above();
        if (put(level, c.getPlayer(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) == null) return InteractionResult.FAIL;
        if (c.getPlayer() == null || !c.getPlayer().hasInfiniteMaterials()) c.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }

    /** On its wheels at a height, nose where the player looks. */
    public HeliEntity put(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player p, double x, double y, double z) {
        HeliEntity t = type.get().create(level, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
        if (t == null) return null;
        t.setPos(x, y + t.spec().cg, z);
        t.st.pos = new V3(t.getX(), t.getY(), t.getZ());
        t.st.q = Quat.fromYawPitchRoll(p == null ? 0 : p.getYRot(), 0, 0);
        level.addFreshEntity(t); com.monolith.f35b.suit.Livery.place(t, p);
        return t;
    }
}
