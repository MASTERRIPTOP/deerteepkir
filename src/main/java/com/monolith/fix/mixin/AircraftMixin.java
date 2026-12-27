package com.monolith.fix.mixin;

import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.physics.FlightState;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An aircraft goes up once. It used to be taken out of the world only after its blast, so the blast of a neighbour it had set off came back to it while it was still going up,
 * and the two blew each other up in a circle until the server had no stack left.
 */
@Mixin(AircraftEntity.class)
public abstract class AircraftMixin {
    @Shadow @Final public FlightState st;
    @Unique private boolean monolith$gone;

    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void monolith$once(CallbackInfo ci) {
        if (monolith$gone && !Boolean.getBoolean("monolith.fix.circle")) ci.cancel();          // the property is for the trial of TickMixin only
        monolith$gone = true;
    }

    /** The server fell while it was going up, and the world was saved like that. It has not gone up after all: badly hurt, but it stands. */
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void monolith$stands(ValueInput in, CallbackInfo ci) {
        if (st.damage >= 1) { st.damage = 0.7; System.out.println("[monolith_fix] an aircraft was saved in the middle of its explosion: it stays, damage 70%"); }
    }
}
