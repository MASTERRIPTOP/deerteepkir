package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Captive;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With tied hands nobody throws his things away, changes them from hand to hand or puts anything on or off. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class TiedMixin {
    @Shadow public ServerPlayer player;
    private boolean monolith$tied() {
        if (!player.level().getServer().isSameThread() || !Captive.bound(player)) return false;          // the first call comes on the thread of the wire, the second on the server's own
        player.inventoryMenu.sendAllDataToRemote(); player.displayClientMessage(Component.translatable("captive.monolith_f35b.no_hands"), true); return true;
    }
    @Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
    private void monolith$drops(ServerboundPlayerActionPacket m, CallbackInfo ci) {
        var a = m.getAction(); if (a != ServerboundPlayerActionPacket.Action.DROP_ITEM && a != ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS && a != ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND) return;
        if (monolith$tied()) ci.cancel();
    }
    @Inject(method = "handleContainerClick", at = @At("HEAD"), cancellable = true)
    private void monolith$moves(ServerboundContainerClickPacket m, CallbackInfo ci) { if (monolith$tied()) ci.cancel(); }
    @Inject(method = "handleContainerButtonClick", at = @At("HEAD"), cancellable = true)
    private void monolith$presses(ServerboundContainerButtonClickPacket m, CallbackInfo ci) { if (monolith$tied()) ci.cancel(); }
    @Inject(method = "handlePlaceRecipe", at = @At("HEAD"), cancellable = true)
    private void monolith$makes(ServerboundPlaceRecipePacket m, CallbackInfo ci) { if (monolith$tied()) ci.cancel(); }
}
