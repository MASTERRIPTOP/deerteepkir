package com.monolith.f35b.mixin;

import com.monolith.f35b.war.Donors;
import net.minecraft.server.dedicated.DedicatedPlayerList;
import net.minecraft.server.players.NameAndId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A supporter with that perk gets in when the server is full. */
@Mixin(DedicatedPlayerList.class)
public abstract class SlotMixin {
    @Inject(method = "canBypassPlayerLimit", at = @At("HEAD"), cancellable = true)
    private void monolith$slot(NameAndId who, CallbackInfoReturnable<Boolean> ci) { if (Donors.slot(String.valueOf(who.id()), who.name())) ci.setReturnValue(true); }
}
