package com.monolith.world.mixin;

import com.monolith.world.Ward;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A pearl that comes down in a warded place takes nobody there. */
@Mixin(ThrownEnderpearl.class)
public abstract class WardPearlMixin {
    @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void monolith_world$no(HitResult h, CallbackInfo c) {
        ThrownEnderpearl e = (ThrownEnderpearl) (Object) this;
        if (e.getOwner() instanceof ServerPlayer p && Ward.refuses(p, e.getX(), e.getZ())) { e.discard(); c.cancel(); }
    }
}
