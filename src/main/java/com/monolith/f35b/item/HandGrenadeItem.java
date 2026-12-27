package com.monolith.f35b.item;

import com.monolith.f35b.kit.Nades;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** A grenade for the hand. The use key held: the pin is out and the arm goes back. Let go: it flies. Held too long: it goes off where it is. */
public class HandGrenadeItem extends Item {
    public final int kind;
    public HandGrenadeItem(Properties p, int kind) { super(p); this.kind = kind; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p) Nades.pull(p, hand, kind);
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.SPEAR; }
}
