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
 * The game shows a player only what stands on land he has been sent. Put to the other side of the world he loses the machine he sits in for a moment and gets a new one
 * that has no speed and falls: so what he has seen until now and goes with stays in his sight.
 */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class LapSightMixin {
    @Shadow @Final private Set<ServerPlayerConnection> seenBy;
    @Shadow @Final Entity entity;

    @Inject(method = "updatePlayer", at = @At("HEAD"), cancellable = true)
    private void monolith$keeps(ServerPlayer p, CallbackInfo ci) { if (p != entity && seenBy.contains(p.connection) && Lap.keeps(p, entity)) ci.cancel(); }
}
