package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Follow;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a player is shown of a machine for the first time was written down before it had lived a tick: nothing at all. Somebody who comes back into the game in his cockpit took that for the truth. */
@Mixin(ChunkMap.class)
public abstract class FirstSightMixin {
    @Inject(method = "addEntity", at = @At("HEAD"))
    private void monolith$asItIs(Entity e, CallbackInfo ci) { if (e instanceof Follow.Seen s) s.tell(); }
}
