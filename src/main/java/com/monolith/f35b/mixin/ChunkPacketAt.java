package com.monolith.f35b.mixin;

import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The same land, somewhere else: see {@link com.monolith.f35b.client.LapClient}. */
@Mixin(ClientboundLevelChunkWithLightPacket.class)
public interface ChunkPacketAt {
    @Mutable @Accessor("x") void monolith$x(int x);
    @Mutable @Accessor("z") void monolith$z(int z);
}
