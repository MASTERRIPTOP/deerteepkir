package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Unseen;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No dust from under the feet of a man whom nobody sees. */
@Mixin(Entity.class)
public abstract class UnseenDustMixin {
    @Inject(method = "canSpawnSprintParticle", at = @At("RETURN"), cancellable = true)
    private void monolith$dust(CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValue() && Unseen.of((Entity) (Object) this)) cir.setReturnValue(false); }
}
