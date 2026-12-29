package com.monolith.f35b.mixin;

import com.monolith.f35b.war.Gate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.net.SocketAddress;

/** Whoever is turned away at the door because he is not on the white list: the owner's bot hears his name. */
@Mixin(PlayerList.class)
public abstract class KnockMixin {
    @Inject(method = "canPlayerLogin", at = @At("RETURN"))
    private void monolith$knock(SocketAddress from, NameAndId who, CallbackInfoReturnable<Component> ci) { Gate.knocked(who, ci.getReturnValue()); }
}
