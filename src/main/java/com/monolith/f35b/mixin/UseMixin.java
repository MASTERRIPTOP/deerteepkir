package com.monolith.f35b.mixin;

import com.monolith.f35b.client.HullClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The use key on a machine asks what is there: a seat, a ramp, a ladder. */
@Mixin(Minecraft.class)
public abstract class UseMixin {
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void monolith$hull(CallbackInfo ci) { if (HullClient.use()) ci.cancel(); }
}
