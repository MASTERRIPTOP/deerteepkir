package com.monolith.f35b.mixin;

import com.monolith.f35b.client.Rooms;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rain and snow fall on the roof of a machine and not through it, for whoever is inside. */
@Mixin(WeatherEffectRenderer.class)
public abstract class DryMixin {
    @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true, require = 0)
    private void monolith$dry(Level l, BlockPos p, CallbackInfoReturnable<Biome.Precipitation> cir) { if (Rooms.dry(p.getX(), p.getZ())) cir.setReturnValue(Biome.Precipitation.NONE); }
}
