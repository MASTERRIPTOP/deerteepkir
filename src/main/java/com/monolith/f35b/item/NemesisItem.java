package com.monolith.f35b.item;

import com.monolith.f35b.entity.Strikes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Designator of the "Ark of Nemesis": point at the ground, and six seconds later a tungsten rod arrives from orbit. */
public class NemesisItem extends Item {
    public static final int REACH = 320, COOLDOWN = 20 * 45;
    public NemesisItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player p, InteractionHand hand) {
        if (p.isPassenger()) return InteractionResult.PASS;
        ItemStack held = p.getItemInHand(hand);
        if (!(level instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        if (p.getCooldowns().isOnCooldown(held)) return InteractionResult.FAIL;
        Vec3 eye = p.getEyePosition();
        var h = l.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
        if (h.getType() == HitResult.Type.MISS) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.nemesis_miss"), true); return InteractionResult.FAIL; }
        Vec3 at = h.getLocation();
        int far = (int) at.distanceTo(eye);
        p.displayClientMessage(Component.translatable(far < 55 ? "hud.monolith_f35b.nemesis_near" : "hud.monolith_f35b.nemesis_set", far), true);
        Strikes.nemesis(l, p, at);
        p.getCooldowns().addCooldown(held, COOLDOWN);
        return InteractionResult.SUCCESS;
    }
}
