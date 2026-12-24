package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The seated pilot is part of the aircraft mesh, so it rolls and loops with it; hide the standing one. */
@Mixin(EntityRenderDispatcher.class)
public abstract class RiderMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void monolith$pilotIsInTheMesh(Entity e, net.minecraft.client.renderer.culling.Frustum f,
                                           double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (e.getVehicle() instanceof MonolithVehicle) cir.setReturnValue(false);
    }
}
