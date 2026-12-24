package com.monolith.f35b.mixin;

import com.monolith.f35b.client.Optics;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In a sight the wheel turns the magnification, not the hotbar. */
@Mixin(MouseHandler.class)
public abstract class WheelMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void monolith$zoom(long window, double x, double y, CallbackInfo ci) { if (Optics.wheel(y == 0 ? -x : y)) ci.cancel(); }
}
