package com.monolith.world.mixin;

import com.monolith.world.Ward;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Beasts and machines that break blocks on their way do not break those of a warded place. */
@Mixin(Level.class)
public abstract class WardBreakMixin {
    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
    private void monolith_world$keep(BlockPos p, boolean drop, Entity by, int n, CallbackInfoReturnable<Boolean> r) {
        if (by != null && !(by instanceof ServerPlayer) && Ward.keeps((Level) (Object) this, p)) r.setReturnValue(false);
    }
}
