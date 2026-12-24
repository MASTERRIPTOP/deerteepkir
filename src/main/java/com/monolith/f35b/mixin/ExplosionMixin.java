package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Solid;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every blast in the world pushes what has weight: creepers and TNT as well as our own shells. */
@Mixin(ServerExplosion.class)
public abstract class ExplosionMixin {
    @Inject(method = "explode", at = @At("HEAD"))
    private void monolith$wave(CallbackInfoReturnable<Integer> ci) {
        ServerExplosion e = (ServerExplosion) (Object) this;
        Solid.blast(e.level(), e.center(), e.radius());
    }
}
