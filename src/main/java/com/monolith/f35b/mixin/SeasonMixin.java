package com.monolith.f35b.mixin;

import com.monolith.f35b.life.Year;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Winter comes to the lands that have one: it is too cold for rain there, so the game itself snows and freezes. And the leaves turn. */
@Mixin(Biome.class)
public abstract class SeasonMixin {
    @Shadow public abstract float getBaseTemperature();
    @Shadow public abstract boolean hasPrecipitation();
    @Inject(method = "warmEnoughToRain", at = @At("RETURN"), cancellable = true)
    private void monolith$winter(BlockPos at, int sea, CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValue() && Year.frosty(getBaseTemperature(), hasPrecipitation())) cir.setReturnValue(false); }
    @Inject(method = "getGrassColor", at = @At("RETURN"), cancellable = true)
    private void monolith$grass(double x, double z, CallbackInfoReturnable<Integer> cir) { int c = cir.getReturnValue(), t = Year.tint(c, false, getBaseTemperature()); if (t != c) cir.setReturnValue(t); }
    @Inject(method = "getFoliageColor", at = @At("RETURN"), cancellable = true)
    private void monolith$leaves(CallbackInfoReturnable<Integer> cir) { int c = cir.getReturnValue(), t = Year.tint(c, true, getBaseTemperature()); if (t != c) cir.setReturnValue(t); }
}
