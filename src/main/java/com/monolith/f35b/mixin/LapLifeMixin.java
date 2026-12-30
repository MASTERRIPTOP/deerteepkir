package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.monolith.f35b.client.LapClient;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.LashEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** On a player's screen everything stops that stands on land he has not been sent, and what he flies in would stop with it: a passenger's land comes later than the pilot's. */
@Mixin(Entity.class)
public abstract class LapLifeMixin {
    @ModifyReturnValue(method = "isAlwaysTicking", at = @At("RETURN"))
    private boolean monolith$mine(boolean always) {
        Entity e = (Entity) (Object) this;
        return always || (e instanceof Heavy || e instanceof LashEntity) && e.level().isClientSide() && LapClient.mine(e);
    }
}
