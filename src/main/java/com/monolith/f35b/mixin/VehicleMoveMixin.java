package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Jets report their position through {@link com.monolith.f35b.net.ModNetwork}, which does its own checks.
 * The vanilla packet is meant for boats: it calls a fast jet "moved wrongly" and drags it back.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class VehicleMoveMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleMoveVehicle", at = @At("HEAD"), cancellable = true)
    private void monolith$jetsMoveThemselves(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
        if (player.getVehicle() instanceof MonolithVehicle) ci.cancel();
    }
}
