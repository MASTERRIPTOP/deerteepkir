package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Matter;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Standing on a wing is not flying: nobody is thrown off a server for it. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class FloatMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "noBlocksAround", at = @At("RETURN"), cancellable = true)
    private void monolith$deck(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && Matter.held(player)) cir.setReturnValue(false);
    }
}
