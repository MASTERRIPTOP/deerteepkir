package com.monolith.f35b.mixin;

import com.monolith.f35b.life.Year;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every land has its year but the desert: in winter it is too cold for rain, so the game itself snows and freezes, and the leaves turn. Where the game has no rain at all there is some while the year goes round. */
@Mixin(Biome.class)
public abstract class SeasonMixin implements Year.Land {
    @Unique private boolean monolith$sand;
    @Override public void monolith$desert(boolean on) { monolith$sand = on; }
    @Override public boolean monolith$desert() { return monolith$sand; }
    @Shadow public abstract float getBaseTemperature();
    @Inject(method = "hasPrecipitation", at = @At("RETURN"), cancellable = true)
    private void monolith$rains(CallbackInfoReturnable<Boolean> cir) { if (!cir.getReturnValue() && !monolith$sand && Year.wet()) cir.setReturnValue(true); }
    @Inject(method = "warmEnoughToRain", at = @At("RETURN"), cancellable = true)
    private void monolith$winter(BlockPos at, int sea, CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValue() && Year.frosty(getBaseTemperature(), monolith$sand)) cir.setReturnValue(false); }
    @Inject(method = "getGrassColor", at = @At("RETURN"), cancellable = true)
    private void monolith$grass(double x, double z, CallbackInfoReturnable<Integer> cir) { int c = cir.getReturnValue(), t = Year.tint(c, false, monolith$sand); if (t != c) cir.setReturnValue(t); }
    @Inject(method = "getFoliageColor", at = @At("RETURN"), cancellable = true)
    private void monolith$leaves(CallbackInfoReturnable<Integer> cir) { int c = cir.getReturnValue(), t = Year.tint(c, true, monolith$sand); if (t != c) cir.setReturnValue(t); }
}
