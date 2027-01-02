package com.monolith.f35b.mixin;

import com.monolith.f35b.client.HullLines;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** F3+B: a machine is shown as it is hit. */
@Mixin(net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer.class)
public abstract class BoxesMixin {
    @Redirect(method = "emitGizmos", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isInvisible()Z"), require = 0)
    private boolean monolith$square(Entity e) { return e.isInvisible() || HullLines.has(e); }

    @Inject(method = "emitGizmos", at = @At("TAIL"), require = 0)
    private void monolith$shape(double x, double y, double z, DebugValueAccess a, Frustum f, float part, CallbackInfo ci) { HullLines.draw(part); }
}
