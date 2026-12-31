package com.monolith.world.mixin;

import com.monolith.world.Ward;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** A piston beside a warded place moves nothing of it and nothing into it. */
@Mixin(PistonStructureResolver.class)
public abstract class WardPistonMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private BlockPos pistonPos;
    @Shadow @Final private Direction pushDirection;
    @Shadow public abstract List<BlockPos> getToPush();
    @Shadow public abstract List<BlockPos> getToDestroy();
    @Inject(method = "resolve", at = @At("RETURN"), cancellable = true)
    private void monolith_world$stuck(CallbackInfoReturnable<Boolean> r) {
        if (!r.getReturnValue()) return; List<BlockPos> all = new ArrayList<>(getToPush()); all.addAll(getToDestroy()); all.add(pistonPos); if (Ward.stuck(level, all, pushDirection)) r.setReturnValue(false);
    }
}
