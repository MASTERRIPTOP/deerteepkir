package com.monolith.world.mixin;

import com.monolith.world.LoopGenerator;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No pools of lava in the looped world: one in the middle of a road or beside a wooden village does nobody any good. */
@Mixin(LakeFeature.class)
public abstract class LakeMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void monolith_world$none(FeaturePlaceContext<LakeFeature.Configuration> c, CallbackInfoReturnable<Boolean> r) {
        if (c.chunkGenerator() instanceof LoopGenerator) r.setReturnValue(false);
    }
}
