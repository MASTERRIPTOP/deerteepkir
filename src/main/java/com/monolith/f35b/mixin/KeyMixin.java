package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.garage.Keys;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nobody gets into a machine that is shut, whichever door he tries. */
@Mixin(ServerPlayer.class)
public abstract class KeyMixin {
    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At("HEAD"), cancellable = true)
    private void monolith$key(Entity e, boolean force, boolean tell, CallbackInfoReturnable<Boolean> cir) {
        if (force || !(e instanceof Heavy) || !e.hasAttached(Keys.TYPE)) return;
        ServerPlayer p = (ServerPlayer) (Object) this;
        if (!Keys.open(p, e)) { Keys.refuse(p, e); cir.setReturnValue(false); }
    }
}
