package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.monolith.f35b.client.menu.Menu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game loads on black, with an amber bar like the ones in our sights. Nothing here needs a texture: there are none yet. */
@Mixin(LoadingOverlay.class)
public abstract class LoadingMixin {
    @Shadow private float currentProgress;

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
    private int monolith$dark(int c) { return Menu.on ? 0xFF060708 : c; }

    @Inject(method = "drawProgressBar", at = @At("HEAD"), cancellable = true)
    private void monolith$bar(GuiGraphics g, int x0, int y0, int x1, int y1, float a, CallbackInfo ci) {
        if (!Menu.on) return;
        ci.cancel();
        int n = 48, w = x1 - x0, y = (y0 + y1) / 2, al = Math.round(a * 255) << 24, lit = Math.round(currentProgress * n);
        for (int i = 0; i < n; i++) { int p = x0 + w * i / n, q = x0 + w * (i + 1) / n - 1; g.fill(p, y - 2, Math.max(p + 1, q), y + 2, i < lit ? 0xFFB03A | al : (al >>> 24) / 4 << 24 | 0xFFFFFF); }
    }
}
