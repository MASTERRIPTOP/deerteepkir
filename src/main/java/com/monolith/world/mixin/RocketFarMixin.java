package com.monolith.world.mixin;

import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A rocket is told of to whoever is within ten chunks of it; the game tells only those within four, and a salute over a city is to be seen from its edge. */
@Mixin(EntityType.class)
public abstract class RocketFarMixin {
    @Inject(method = "clientTrackingRange", at = @At("RETURN"), cancellable = true)
    private void monolith_world$far(CallbackInfoReturnable<Integer> r) { if ((Object) this == EntityType.FIREWORK_ROCKET) r.setReturnValue(10); }
}
