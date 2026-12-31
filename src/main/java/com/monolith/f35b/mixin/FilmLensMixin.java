package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.monolith.f35b.client.trailer.Film;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** While the trailer runs the lens is the script's: how wide it looks is set shot by shot, whatever the player has chosen for himself. */
@Mixin(value = GameRenderer.class, priority = 1500)
public abstract class FilmLensMixin {
    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float monolith$film(float fov, Camera camera, float pt, boolean world) {
        float f = Film.on && world ? Film.fov : fov;
        if (world) com.monolith.f35b.client.mesh.Gaze.fov = f;
        return f;
    }
}
