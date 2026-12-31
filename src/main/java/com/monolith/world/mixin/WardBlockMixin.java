package com.monolith.world.mixin;

import com.monolith.world.Ward;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every change of a block, whoever makes it, asks the ward first. */
@Mixin(Level.class)
public abstract class WardBlockMixin {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true)
    private void monolith_world$door(BlockPos p, BlockState to, int flags, int deep, CallbackInfoReturnable<Boolean> r) { if (Ward.refuses((Level) (Object) this, p, to)) r.setReturnValue(false); }
}
