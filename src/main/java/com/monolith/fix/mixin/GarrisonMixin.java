package com.monolith.fix.mixin;

import com.monolith.f35b.entity.GarrisonEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same circle, between two flags that stand side by side. */
@Mixin(GarrisonEntity.class)
public abstract class GarrisonMixin {
    @Unique private boolean monolith$gone;

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void monolith$once(ServerLevel l, DamageSource source, float amount, CallbackInfoReturnable<Boolean> r) { if (monolith$gone) r.setReturnValue(false); }

    @Inject(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)V"))
    private void monolith$up(ServerLevel l, DamageSource source, float amount, CallbackInfoReturnable<Boolean> r) { monolith$gone = true; }
}
