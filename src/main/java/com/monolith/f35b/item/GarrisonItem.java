package com.monolith.f35b.item;

import com.monolith.f35b.entity.GarrisonEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Raises the flag of a garrison; the building around it is manned at once. */
public class GarrisonItem extends Item {
    public GarrisonItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        if (c.getPlayer() == null) return InteractionResult.FAIL;
        GarrisonEntity g = GarrisonEntity.place(l, c.getClickedPos().relative(c.getClickedFace()), c.getPlayer(), c.getPlayer().getYRot(), false, 8, 20);
        if (g == null) return InteractionResult.FAIL;
        c.getPlayer().displayClientMessage(Component.translatable("hud.monolith_f35b.g_deployed", g.alive()), true);
        if (!c.getPlayer().hasInfiniteMaterials()) c.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
