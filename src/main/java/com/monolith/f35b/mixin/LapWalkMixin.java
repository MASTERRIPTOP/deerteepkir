package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Lap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Somebody who walks about in the nose of a big aircraft passes the edge of the world before the aircraft does: he is not taken out of it, he goes when it goes. */
@Mixin(ServerPlayer.class)
public abstract class LapWalkMixin {
    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("HEAD"), cancellable = true)
    private void monolith$waits(TeleportTransition t, CallbackInfoReturnable<ServerPlayer> cir) {
        ServerPlayer p = (ServerPlayer) (Object) this;
        if (t.newLevel() != p.level() || Lap.of(p, t.position()) == null) return;
        if (!t.asPassenger() && Lap.waits(p, t.position())) cir.setReturnValue(null);
        else Lap.knows(p, t.position());
    }
}
