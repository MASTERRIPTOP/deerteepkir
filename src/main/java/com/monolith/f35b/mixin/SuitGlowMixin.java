package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.Visor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class SuitGlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void monolith$heat(Entity e, CallbackInfoReturnable<Boolean> cir) { if (Visor.marked(e)) cir.setReturnValue(true); }
}
