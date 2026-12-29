package com.monolith.f35b.mixin;

import com.monolith.f35b.war.Gate;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserWhiteList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** On a server that knows its players by name only, the white list is read by name: see Gate. */
@Mixin(UserWhiteList.class)
public abstract class GateMixin {
    @Inject(method = "isWhiteListed", at = @At("RETURN"), cancellable = true)
    private void monolith$byName(NameAndId who, CallbackInfoReturnable<Boolean> ci) { if (!ci.getReturnValueZ() && Gate.named((UserWhiteList) (Object) this, who)) ci.setReturnValue(true); }

    @Inject(method = "remove(Lnet/minecraft/server/players/NameAndId;)Z", at = @At("HEAD"))
    private void monolith$everySpelling(NameAndId who, CallbackInfoReturnable<Boolean> ci) { Gate.drop((UserWhiteList) (Object) this, who); }
}
