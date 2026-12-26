package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.physics.EkranoModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Launches the Lun: needs a stretch of water its own size in front of the player. */
public class LunItem extends Item {
    public LunItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player p, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        double a = Math.toRadians(p.getYRot()), fx = -Math.sin(a), fz = Math.cos(a), x = p.getX() + fx * 44, z = p.getZ() + fz * 44;
        int wet = 0, n = 0;
        double top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        LunEntity t = new LunEntity(MonolithF35B.LUN, level);
        for (int i = -4; i <= 4; i++) for (int j = -2; j <= 2; j++) {
            n++;
            double px = x + fx * i * 9 - fz * j * 5, pz = z + fz * i * 9 + fx * j * 5;
            if (t.water(px, pz) && t.surface(px, pz) - t.ground(px, pz) > 2.2 && Math.abs(t.surface(px, pz) - top) < 1) wet++;
        }
        if (wet < n * 0.9) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.lun_water"), true); return InteractionResult.FAIL; }
        t.face(Math.PI - a);
        t.setPos(x, top - 0.11 - 2.2 + EkranoModel.CG, z);
        t.st.pos = new V3(t.getX(), t.getY(), t.getZ());
        level.addFreshEntity(t); com.monolith.f35b.suit.Livery.place(t, p);
        if (!p.hasInfiniteMaterials()) p.getItemInHand(hand).shrink(1);
        return InteractionResult.SUCCESS;
    }
}
