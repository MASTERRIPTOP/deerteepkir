package com.monolith.f35b.item;

import com.monolith.f35b.entity.ChargeEntity;
import com.monolith.f35b.entity.GrenadeEntity;
import com.monolith.f35b.entity.ShellEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A block of C-4 with a radio fuse. Within arm's reach it is pressed on exactly where he looks: a wall, the stern of a tank, its turret.
 * Farther than that it is thrown, and holds on to the first thing it meets. Then it waits for the button.
 */
public class ChargeItem extends TipItem {
    /** Arm's reach, and how hard it is thrown, in blocks a tick. */
    public static final double REACH = 4.5, THROW = 0.62;
    public static final int COOL = 8;

    public ChargeItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (DetonatorItem.asked(player, hand)) { if (player instanceof ServerPlayer p) DetonatorItem.press(p, player.getOffhandItem(), false); return InteractionResult.SUCCESS; }
        if (player.isSpectator() || player.isPassenger() || player.getCooldowns().isOnCooldown(s)) return InteractionResult.FAIL;
        if (!(level instanceof ServerLevel l) || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), far = eye.add(look.scale(REACH));
        ShellEntity.Hit h = ChargeEntity.meet(l, p, eye, far, p);
        if (h != null) ChargeEntity.stick(l, ChargeEntity.C4, p.getUUID(), p.getGameProfile().name(), p, eye, far, h);
        else {
            GrenadeEntity.launch(l, p, eye.add(look.scale(0.9)).add(0, -0.12, 0), look.scale(THROW).add(0, 0.10, 0).add(p.getKnownMovement().scale(0.6)), GrenadeEntity.C4);
            l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6f, 0.6f);
        }
        if (!p.hasInfiniteMaterials()) s.shrink(1);
        p.getCooldowns().addCooldown(s, COOL);
        return InteractionResult.SUCCESS;
    }
}
