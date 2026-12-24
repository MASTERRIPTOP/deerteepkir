package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.Visor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class SuitGlowColorMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void monolith$color(CallbackInfoReturnable<Integer> cir) { Entity e = (Entity) (Object) this; if (e.level().isClientSide() && Visor.marked(e)) cir.setReturnValue(Visor.color(e)); }
}
