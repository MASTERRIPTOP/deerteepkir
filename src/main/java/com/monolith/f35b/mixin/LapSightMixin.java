package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Lap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/**
 * The game shows a player only what stands on land he has been sent. Over land that is late, or put to the other side of the world, he would lose the machine he sits
 * in or walks about in for a moment, fall out of it, or get a new one that has no speed: so whatever is in one machine with him stays in his sight.
 */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class LapSightMixin {
    @Shadow @Final private Set<ServerPlayerConnection> seenBy;
    @Shadow @Final Entity entity;

    @Inject(method = "updatePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap$TrackedEntity;removePlayer(Lnet/minecraft/server/level/ServerPlayer;)V"), cancellable = true)
    private void monolith$keeps(ServerPlayer p, CallbackInfo ci) { if (seenBy.contains(p.connection) && Lap.keeps(p, entity)) ci.cancel(); }
}
