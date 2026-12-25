package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.BukovelEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Sets the station up, already working. */
public class BukovelItem extends Item {
    public BukovelItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (!(c.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos pos = c.getClickedPos().above();
        BukovelEntity t = new BukovelEntity(MonolithF35B.BUKOVEL, level);
        t.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        t.setYRot(c.getPlayer() == null ? 0 : c.getPlayer().getYRot());
        t.own(c.getPlayer());
        t.mode(BukovelEntity.ALL);
        level.addFreshEntity(t); com.monolith.f35b.suit.Livery.place(t, c.getPlayer());
        if (c.getPlayer() != null) c.getPlayer().displayClientMessage(Component.translatable("hud.monolith_f35b.buk_1", 0), true);
        if (c.getPlayer() == null || !c.getPlayer().hasInfiniteMaterials()) c.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
