package com.monolith.f35b.mixin;

import com.monolith.f35b.war.Blame;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game puts away what a player rides in together with him when he leaves. That is right for his own machine at rest, and wrong for one under fire or somebody else's. */
@Mixin(PlayerList.class)
public abstract class LeaveMixin {
    @Inject(method = "remove", at = @At("HEAD"))
    private void monolith$leaves(ServerPlayer p, CallbackInfo ci) { Blame.leaves(p); }
}
