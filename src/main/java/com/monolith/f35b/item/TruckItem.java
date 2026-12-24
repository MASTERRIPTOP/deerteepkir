package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.TruckModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class TruckItem extends Item {
    public TruckItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        var level = c.getLevel();
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockPos pos = c.getClickedPos().above();
        TruckEntity t = new TruckEntity(MonolithF35B.HIMARS, level);
        t.setPos(pos.getX() + 0.5, pos.getY() + TruckModel.CG, pos.getZ() + 0.5);
        t.st.pos = new V3(t.getX(), t.getY(), t.getZ());
        t.st.q = Quat.fromYawPitchRoll(c.getPlayer() == null ? 0 : c.getPlayer().getYRot(), 0, 0);
        level.addFreshEntity(t); com.monolith.f35b.suit.Livery.place(t, c.getPlayer());
        if (c.getPlayer() == null || !c.getPlayer().hasInfiniteMaterials()) c.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
