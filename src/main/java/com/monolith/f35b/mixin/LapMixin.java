package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Lap;
import com.monolith.f35b.physics.V3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The map puts a machine past the edge of the world to the other side: what belongs to it goes along in the same moment, see {@link Lap}. */
@Mixin(Entity.class)
public abstract class LapMixin {
    @Unique private V3 monolith$lap;

    @Inject(method = "teleportSameDimension", at = @At("HEAD"))
    private void monolith$leaves(ServerLevel l, TeleportTransition t, CallbackInfoReturnable<Entity> cir) {
        monolith$lap = this instanceof Heavy h && !t.asPassenger() ? Lap.leave(h, t.position()) : null;
    }
    @Inject(method = "teleportSameDimension", at = @At("RETURN"))
    private void monolith$arrives(ServerLevel l, TeleportTransition t, CallbackInfoReturnable<Entity> cir) {
        V3 d = monolith$lap; monolith$lap = null;
        if (d != null && this instanceof Heavy h) Lap.arrive(h, d);
    }
}
