package com.monolith.f35b.oil;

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

/** Sets up a pump or a refinery in front of the player. */
public class PlantItem extends Item {
    private final boolean refinery;
    public PlantItem(Properties p, boolean refinery) { super(p); this.refinery = refinery; }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer();
        if (p == null) return InteractionResult.PASS;
        if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        var look = p.getDirection();
        var at = c.getClickedPos().relative(c.getClickedFace());
        float yaw = look.getOpposite().toYRot();
        for (int k = 1; k <= 4; k++) {
            Vec3 v = new Vec3(at.getX() + 0.5 + look.getStepX() * k, at.getY(), at.getZ() + 0.5 + look.getStepZ() * k);
            AABB b = PlantEntity.box(refinery, v, yaw);
            if (b.intersects(p.getBoundingBox()) || !l.noCollision(b.deflate(0.02))) continue;
            PlantEntity f = new PlantEntity(refinery ? Oil.REFINERY : Oil.PUMP, l);
            f.setPos(v); f.setYRot(yaw);
            l.addFreshEntity(f);
            l.playSound(null, at, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8f, 0.6f);
            if (!refinery) p.displayClientMessage(f.state(), true);
            if (!p.hasInfiniteMaterials()) c.getItemInHand().shrink(1);
            return InteractionResult.SUCCESS;
        }
        p.displayClientMessage(Component.translatable(refinery ? "hud.monolith_f35b.refinery_room" : "hud.monolith_f35b.pump_room"), true);
        return InteractionResult.FAIL;
    }
}
