package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Stance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game's creatures look for somebody to go for through here: a man who lies as if dead is nobody, unless they stand over him. */
@Mixin(TargetingConditions.class)
public abstract class TargetMixin {
    @Inject(method = "test", at = @At("HEAD"), cancellable = true)
    private void monolith$dead(ServerLevel level, LivingEntity viewer, LivingEntity target, CallbackInfoReturnable<Boolean> cir) { if (Stance.fools(viewer, target)) cir.setReturnValue(false); }
}
