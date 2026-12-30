package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.monolith.f35b.entity.Lap;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A machine with a player in it is as much in the game as he is himself, see {@link Lap}. */
@Mixin(Entity.class)
public abstract class LapAwakeMixin {
    @ModifyReturnValue(method = "isAlwaysTicking", at = @At("RETURN"))
    private boolean monolith$awake(boolean always) {
        Entity e = (Entity) (Object) this;
        return always || !e.level().isClientSide() && Lap.awake(e);
    }
}
