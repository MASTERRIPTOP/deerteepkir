package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.monolith.f35b.entity.Panels;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A bullet does not stop at a window pane. */
@Mixin(ClipContext.class)
public abstract class ClipMixin {
    @Shadow @Final private ClipContext.Block block;
    @Shadow @Final private CollisionContext collisionContext;

    @ModifyReturnValue(method = "getBlockShape", at = @At("RETURN"))
    private VoxelShape monolith$glass(VoxelShape r, BlockState s, BlockGetter g, BlockPos p) {
        return !r.isEmpty() && Panels.clear((ClipContext) (Object) this, block, collisionContext, s, p, r) ? Shapes.empty() : r;
    }
}
