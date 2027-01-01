package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.monolith.f35b.client.Optics;
import com.monolith.f35b.client.Sight;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Magnification without the game's limit of ten times, and the channel of the sight over the finished picture of the world. */
@Mixin(GameRenderer.class)
public abstract class SightPictureMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private CrossFrameResourcePool resourcePool;

    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float monolith$magnify(float fov, Camera camera, float pt, boolean world) {
        float f = world && (Sight.fov < 0.999f || Sight.fovOld < 0.999f) ? fov * Sight.at(pt) : fov;
        if (world) com.monolith.f35b.client.mesh.Gaze.fov = f;
        return f;
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V", shift = At.Shift.AFTER))
    private void monolith$channel(DeltaTracker delta, boolean world, CallbackInfo ci) {
        var id = Optics.effect();
        if (id == null && world && minecraft.level != null) id = com.monolith.f35b.client.light.Gloss.film();
        if (id == null) return;
        var chain = minecraft.getShaderManager().getPostChain(id, LevelTargetBundle.MAIN_TARGETS);
        if (chain != null) chain.process(minecraft.getMainRenderTarget(), resourcePool);
    }
}
