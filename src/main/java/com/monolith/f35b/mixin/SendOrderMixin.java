package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Lap;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Land is sent to a player nearest first. Whoever is fast gets what lies before him first, and whoever has gone past the edge of the world what he has not seen yet. */
@Mixin(PlayerChunkSender.class)
public abstract class SendOrderMixin {
    @Shadow @Final private LongSet pendingChunks;
    @Shadow private float batchQuota;
    @Unique private ServerPlayer monolith$to;

    @Inject(method = "sendNextChunks", at = @At("HEAD"))
    private void monolith$whom(ServerPlayer p, CallbackInfo ci) { monolith$to = p; }
    @Inject(method = "collectChunksToSend", at = @At("HEAD"), cancellable = true)
    private void monolith$ahead(ChunkMap m, ChunkPos at, CallbackInfoReturnable<List<LevelChunk>> cir) {
        ServerPlayer p = monolith$to; monolith$to = null;
        if (p == null || pendingChunks.size() <= (int) batchQuota) return;
        List<Long> l = Lap.first(p, at, pendingChunks, (int) batchQuota);
        if (l == null) return;
        List<LevelChunk> o = new java.util.ArrayList<>(l.size());
        for (long k : l) { LevelChunk c = m.getChunkToSend(k); if (c != null) { o.add(c); pendingChunks.remove(k); } }
        cir.setReturnValue(o);
    }
}
