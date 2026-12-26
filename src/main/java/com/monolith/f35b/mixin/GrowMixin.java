package com.monolith.f35b.mixin;

import com.monolith.f35b.life.Year;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Everything that is sown or planted waits for its season, unless it stands under a roof or in a land without winter. */
@Mixin({CropBlock.class, StemBlock.class, SaplingBlock.class, SweetBerryBushBlock.class, CocoaBlock.class, SugarCaneBlock.class, CactusBlock.class})
public abstract class GrowMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void monolith$season(BlockState s, ServerLevel l, BlockPos at, RandomSource r, CallbackInfo ci) { if (!Year.grows(l, at, s, r)) ci.cancel(); }
}
