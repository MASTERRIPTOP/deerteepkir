package com.monolith.f35b.mixin;

import com.monolith.f35b.war.Pregen;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An empty server goes to sleep after a minute, and that is just when it has time to make the land. */
@Mixin(DedicatedServer.class)
public abstract class AwakeMixin {
    @Inject(method = "pauseWhenEmptySeconds", at = @At("HEAD"), cancellable = true)
    private void monolith$awake(CallbackInfoReturnable<Integer> cir) { if (Pregen.running()) cir.setReturnValue(0); }
}
