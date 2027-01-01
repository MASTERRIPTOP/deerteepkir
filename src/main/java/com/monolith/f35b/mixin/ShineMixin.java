package com.monolith.f35b.mixin;

import com.monolith.f35b.client.light.Shine;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Whoever stands in the beam of a lamp or beside a blast is lit by it, as the ground is. */
@Mixin(EntityRenderer.class)
public abstract class ShineMixin {
    @Inject(method = "getBlockLightLevel", at = @At("RETURN"), cancellable = true)
    private void monolith$lit(Entity e, BlockPos p, CallbackInfoReturnable<Integer> cir) {
        int was = cir.getReturnValueI(); if (was >= 15) return; int b = Math.max(com.monolith.f35b.client.Rooms.lamps(e), Shine.bright(e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ())); if (b > was) cir.setReturnValue(b);
    }
}
