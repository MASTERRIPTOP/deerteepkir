package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.LineEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** Stands the console of the assembly line where the player points, facing him. The belt goes behind it, the arms beside the belt; the console shows where. */
public class LineItem extends Item {
    public LineItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer();
        if (p == null) return InteractionResult.PASS;
        if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        var at = c.getClickedPos().relative(c.getClickedFace());
        LineEntity f = new LineEntity(MonolithF35B.LINE, l);
        f.setPos(new Vec3(at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
        f.setYRot(p.getDirection().getOpposite().toYRot());
        if (f.getBoundingBox().intersects(p.getBoundingBox()) || !l.noCollision(f.getBoundingBox().deflate(0.02))) {
            p.displayClientMessage(Component.translatable("gui.monolith_f35b.line.room"), true);
            return InteractionResult.FAIL;
        }
        l.addFreshEntity(f);
        l.playSound(null, at, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8f, 0.8f);
        p.displayClientMessage(Component.translatable("gui.monolith_f35b.line.placed"), false);
        if (!p.hasInfiniteMaterials()) c.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
