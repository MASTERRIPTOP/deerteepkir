package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Matter;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sneaking on a wing: the game sees no block there and would not let the player move at all. */
@Mixin(Player.class)
public abstract class EdgeMixin {
    @Inject(method = "maybeBackOffFromEdge", at = @At("HEAD"), cancellable = true)
    private void monolith$wing(Vec3 m, MoverType type, CallbackInfoReturnable<Vec3> cir) {
        Vec3 k = type == MoverType.SELF || type == MoverType.PLAYER ? Matter.edge((Player) (Object) this, m) : null;
        if (k != null) cir.setReturnValue(k);
    }
}
