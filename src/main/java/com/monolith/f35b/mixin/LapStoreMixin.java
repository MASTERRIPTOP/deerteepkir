package com.monolith.f35b.mixin;

import com.monolith.f35b.client.LapClient;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where the client keeps its land: a piece can be laid down without having come over the net. */
@Mixin(targets = "net.minecraft.client.multiplayer.ClientChunkCache$Storage")
public abstract class LapStoreMixin implements LapClient.Store {
    @Shadow abstract int getIndex(int x, int z);
    @Shadow abstract void replace(int i, @Nullable LevelChunk c);

    @Inject(method = "<init>", at = @At("RETURN"))
    private void monolith$here(CallbackInfo ci) { LapClient.store = this; }
    @Shadow protected abstract LevelChunk getChunk(int i);
    @Override public boolean monolith$has(LevelChunk c) { return getChunk(getIndex(c.getPos().x, c.getPos().z)) == c; }
    @Override public void monolith$lay(LevelChunk c) { replace(getIndex(c.getPos().x, c.getPos().z), c); }
}
