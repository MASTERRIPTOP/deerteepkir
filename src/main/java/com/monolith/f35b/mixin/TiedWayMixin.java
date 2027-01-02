package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Captive;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nor does a journey he has asked for before. */
@Mixin(ServerPlayer.class)
public abstract class TiedWayMixin {
    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("HEAD"), cancellable = true)
    private void monolith$stays(TeleportTransition t, CallbackInfoReturnable<ServerPlayer> cir) { ServerPlayer p = (ServerPlayer) (Object) this; if (Captive.stays(p, t.newLevel(), t.position(), t.relatives())) cir.setReturnValue(p); }
}
