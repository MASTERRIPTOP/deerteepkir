package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Matter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** After the blocks have had their say about a step, the machines have theirs. */
@Mixin(Entity.class)
public abstract class CollideMixin {
    @Inject(method = "collide", at = @At("RETURN"), cancellable = true)
    private void monolith$hulls(Vec3 want, CallbackInfoReturnable<Vec3> cir) {
        Vec3 m = cir.getReturnValue(), k = Matter.collide((Entity) (Object) this, want, m);
        if (k != m) cir.setReturnValue(k);
    }
    /** Out at one door and in at the other: the game makes everybody wait three seconds before he may sit down again, our machines do not. */
    @Inject(method = "canRide", at = @At("HEAD"), cancellable = true)
    private void monolith$again(Entity vehicle, CallbackInfoReturnable<Boolean> cir) {
        if (vehicle instanceof com.monolith.f35b.entity.MonolithVehicle && (Object) this instanceof net.minecraft.world.entity.player.Player) cir.setReturnValue(true);
    }
}
