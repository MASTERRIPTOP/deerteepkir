package com.monolith.f35b.item;

import com.monolith.f35b.entity.Charges;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The button for everything its owner has stuck somewhere: blocks of C-4 and the sticky grenades of the Bulldog.
 * Use: all of them within reach, the nearest first. Use while sneaking: only the one he is looking at.
 * In the other hand it is pressed by sneaking and using whatever the main hand holds, the launcher or the next block of C-4.
 */
public class DetonatorItem extends TipItem {
    public static final int COOL = 8;

    public DetonatorItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(s)) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer p) press(p, s, player.isShiftKeyDown());
        return InteractionResult.SUCCESS;
    }

    /** @param only just the charge he is looking at */
    public static void press(ServerPlayer p, ItemStack button, boolean only) {
        if (p.getCooldowns().isOnCooldown(button)) return;
        p.getCooldowns().addCooldown(button, COOL);
        Charges.press(p, only);
    }

    /** The button is in the other hand and he asks for it: sneaking, with the use key. */
    public static boolean asked(Player player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown() && player.getOffhandItem().getItem() instanceof DetonatorItem;
    }
}
