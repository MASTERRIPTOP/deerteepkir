package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.physics.Ship;
import com.monolith.f35b.physics.V3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Launches a ship in front of the player: there has to be enough water, except for the hovercraft, which only wants room. */
public class ShipItem extends Item {
    private final Ship.Spec k;
    public ShipItem(Properties p, Ship.Spec k) { super(p); this.k = k; }

    @Override
    public InteractionResult use(Level level, Player p, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        double a = Math.toRadians(p.getYRot()), fx = -Math.sin(a), fz = Math.cos(a), far = Math.max(2.6, k.tail + (k.lever ? 4 : 1.2)), x = p.getX() + fx * far, z = p.getZ() + fz * far;
        ShipEntity t = new ShipEntity(MonolithF35B.SHIPS.get(k.id), level);
        t.setPos(x, p.getY(), z);
        double top = t.surface(x, z), deep = k.type == Ship.SUB ? k.keel + 0.5 : k.keel * 0.8;
        int good = 0, n = 0;
        boolean air = k.type == Ship.CUSHION;
        for (int i = -4; i <= 4; i++) for (int j = -1; j <= 1; j++) {
            n++;
            double along = i / 4.0 * k.length() / 2, px = x + fx * along - fz * j * k.half * 0.8, pz = z + fz * along + fx * j * k.half * 0.8;
            if (Math.abs(t.surface(px, pz) - top) < (air ? 1.6 : 1) && (air || t.water(px, pz) && t.surface(px, pz) - t.ground(px, pz) > deep)) good++;
        }
        if (good < n * 0.85) { p.displayClientMessage(Component.translatable(air ? "hud.monolith_f35b.ship_room" : "hud.monolith_f35b.ship_water", (int) Math.ceil(k.length()), (int) Math.ceil(deep)), true); return InteractionResult.FAIL; }
        t.face(Math.PI - a);
        t.setPos(x, top, z);
        t.st.pos = new V3(x, top, z);
        level.addFreshEntity(t); com.monolith.f35b.suit.Livery.place(t, p);
        if (!p.hasInfiniteMaterials()) p.getItemInHand(hand).shrink(1);
        return InteractionResult.SUCCESS;
    }
}
