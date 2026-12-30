package com.monolith.f35b.mixin;

import com.monolith.f35b.client.LapClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The clouds do not repeat themselves with the land: for whoever has gone past the edge of the world they stay the ones that were over him. */
@Mixin(LevelRenderer.class)
public abstract class LapSkyMixin {
    @ModifyVariable(method = "addCloudsPass", at = @At("HEAD"), argsOnly = true)
    private Vec3 monolith$same(Vec3 eye) { return LapClient.sky == Vec3.ZERO ? eye : eye.add(LapClient.sky); }
}
