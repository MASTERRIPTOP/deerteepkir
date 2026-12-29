package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.monolith.f35b.client.trailer.Film;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the trailer runs the air is the script's too: a shot may stand in mist, which begins and ends where the script says and has the colour it says. */
@Mixin(value = AtmosphericFogEnvironment.class, priority = 1500)
public abstract class FilmFogMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private void monolith$film(FogData fog, Camera camera, ClientLevel level, float far, DeltaTracker delta, CallbackInfo ci) {
        if (!Film.on || !Film.fog) return;
        fog.environmentalStart = Film.fogFrom; fog.environmentalEnd = Film.fogTo;
        fog.skyEnd = Math.min(fog.skyEnd, Film.fogTo * (1 + 3 * (1 - Film.fogOwn))); fog.cloudEnd = Math.min(fog.cloudEnd, Film.fogTo * 1.5f);     // a thick mist hides the sky as well; a thin one leaves it
    }
    @ModifyReturnValue(method = "getBaseColor", at = @At("RETURN"))
    private int monolith$mist(int rgb, ClientLevel level, Camera camera, int far, float pt) {
        if (!Film.on || !Film.fog || Film.fogOwn <= 0) return rgb;
        float k = Film.fogOwn; int r = Math.round((rgb >> 16 & 255) * (1 - k) + (Film.fogRgb >> 16 & 255) * k), g = Math.round((rgb >> 8 & 255) * (1 - k) + (Film.fogRgb >> 8 & 255) * k), b = Math.round((rgb & 255) * (1 - k) + (Film.fogRgb & 255) * k);
        return rgb & 0xFF000000 | r << 16 | g << 8 | b;
    }
}
