package com.monolith.world.mixin;

import com.monolith.world.Ward;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The fruit that throws one through walls does not do it in a warded place. */
@Mixin(LivingEntity.class)
public abstract class WardChorusMixin {
    @Inject(method = "randomTeleport", at = @At("HEAD"), cancellable = true)
    private void monolith_world$no(double x, double y, double z, boolean show, CallbackInfoReturnable<Boolean> r) {
        if ((Object) this instanceof ServerPlayer p && Ward.refuses(p, x, z)) r.setReturnValue(false);
    }
}
