package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.FactoryEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Sets the assembly shop up in front of the player, with the console towards him. */
public class FactoryItem extends Item {
    public FactoryItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer();
        if (p == null) return InteractionResult.PASS;
        if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        var look = p.getDirection();
        var at = c.getClickedPos().relative(c.getClickedFace());
        float yaw = look.getOpposite().toYRot();
        // as near as it goes without standing on the player's feet
        for (int k = 1; k <= 3; k++) {
            Vec3 v = new Vec3(at.getX() + 0.5 + look.getStepX() * k, at.getY(), at.getZ() + 0.5 + look.getStepZ() * k);
            AABB b = FactoryEntity.box(v, yaw);
            if (b.intersects(p.getBoundingBox()) || !l.noCollision(b.deflate(0.02))) continue;
            FactoryEntity f = new FactoryEntity(MonolithF35B.FACTORY, l);
            f.setPos(v);
            f.setYRot(yaw);
            l.addFreshEntity(f);
            l.playSound(null, at, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8f, 0.7f);
            if (!p.hasInfiniteMaterials()) c.getItemInHand().shrink(1);
            return InteractionResult.SUCCESS;
        }
        p.displayClientMessage(Component.translatable("gui.monolith_f35b.factory.room"), true);
        return InteractionResult.FAIL;
    }
}
