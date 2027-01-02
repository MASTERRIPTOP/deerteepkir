package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sneak no longer drops the pilot out of a closed cockpit; the canopy sequence does it. */
@Mixin(Player.class)
public abstract class ExitMixin {
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void monolith$stayStrappedIn(CallbackInfoReturnable<Boolean> cir) {
        if (com.monolith.f35b.act.Captive.bound((Player) (Object) this)) { cir.setReturnValue(false); return; }          // a tied man is taken out by others
        if (((Player) (Object) this).getVehicle() instanceof MonolithVehicle v && !v.mayLeave((Player) (Object) this))
            cir.setReturnValue(false);
    }
}
