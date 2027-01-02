package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** With the other mod of ours that gives a body knees: on stairs it let the hips down by almost half a block to reach the lower step, and the man stood that much below the place where he can be hit. Now it is a hand's breadth at most. */
@Pseudo
@Mixin(targets = "com.monolith.physics.client.People", remap = false)
public abstract class StairMixin {
    @ModifyReturnValue(method = "foot", at = @At("RETURN"), remap = false, require = 0)
    private static double monolith$level(double down) { return Math.max(down, -1.5); }
}
