package com.monolith.f35b.mixin;

import com.monolith.f35b.life.Year;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The column the game has picked for snow and ice is the one where they melt when winter is over. */
@Mixin(ServerLevel.class)
public abstract class MeltMixin {
    @Inject(method = "tickPrecipitation", at = @At("HEAD"))
    private void monolith$thaw(BlockPos column, CallbackInfo ci) { Year.melt((ServerLevel) (Object) this, column); }
}
