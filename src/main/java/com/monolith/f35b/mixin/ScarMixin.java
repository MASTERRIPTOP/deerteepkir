package com.monolith.f35b.mixin;

import com.monolith.f35b.war.Heal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What a weapon takes out of the land is remembered, so that it can be put back. */
@Mixin(LevelChunk.class)
public abstract class ScarMixin {
    @Inject(method = "setBlockState", at = @At("HEAD"))
    private void monolith$scar(BlockPos p, BlockState now, int flags, CallbackInfoReturnable<BlockState> ci) { if (Heal.asked()) { LevelChunk c = (LevelChunk) (Object) this; if (c.getLevel() instanceof ServerLevel l) Heal.before(l, c, p, now); } }
}
