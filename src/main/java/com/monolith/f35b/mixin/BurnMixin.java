package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A burning tank is not a burning pig: no pillar of square flames round it, and none in the eyes of the crew. Real damage shows as fire and smoke from where it is. */
@Mixin(Entity.class)
public abstract class BurnMixin {
    @Inject(method = {"displayFireAnimation", "isOnFire"}, at = @At("HEAD"), cancellable = true)
    private void monolith$steel(CallbackInfoReturnable<Boolean> cir) {
        Entity e = (Entity) (Object) this;
        if (e instanceof Heavy || e instanceof MonolithVehicle || e.getVehicle() instanceof Heavy || e.getVehicle() instanceof MonolithVehicle) cir.setReturnValue(false);
    }
}
