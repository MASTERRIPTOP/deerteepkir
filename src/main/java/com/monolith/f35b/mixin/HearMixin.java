package com.monolith.f35b.mixin;

import com.monolith.f35b.client.sound.Ear;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whatever sound of ours is made in the world goes to the ear by our own way, see {@link Ear}. */
@Mixin(ClientLevel.class)
public abstract class HearMixin {
    @Inject(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V", at = @At("HEAD"), cancellable = true)
    private void monolith$hear(double x, double y, double z, SoundEvent e, SoundSource s, float v, float p, boolean late, long seed, CallbackInfo ci) { if (Ear.shot(e, s, x, y, z, v, p)) ci.cancel(); }

    @Inject(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V", at = @At("HEAD"), cancellable = true)
    private void monolith$hearOf(Entity who, Entity at, Holder<SoundEvent> e, SoundSource s, float v, float p, long seed, CallbackInfo ci) { if (who == Minecraft.getInstance().player && Ear.shot(e.value(), s, at.getX(), at.getEyeY(), at.getZ(), v, p)) ci.cancel(); }
}
