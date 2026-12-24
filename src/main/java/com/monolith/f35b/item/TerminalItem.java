package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.TerminalEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Opens in the hand; with sneak it unfolds on the ground. */
public class TerminalItem extends Item {
    public TerminalItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (c.getPlayer() == null || !c.getPlayer().isSecondaryUseActive()) return InteractionResult.PASS;
        if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        TerminalEntity t = new TerminalEntity(MonolithF35B.TERMINAL, l);
        var at = c.getClickedPos().relative(c.getClickedFace());
        t.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        t.setYRot(c.getPlayer().getYRot());
        l.addFreshEntity(t);
        if (!c.getPlayer().hasInfiniteMaterials()) c.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level l, Player p, InteractionHand hand) {
        if (p.isPassenger()) return InteractionResult.PASS;
        if (l.isClientSide() && TerminalEntity.clientOpen != null) TerminalEntity.clientOpen.run();
        return InteractionResult.SUCCESS;
    }
}
