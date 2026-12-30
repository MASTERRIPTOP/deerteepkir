package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Unseen;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Countrymen do not see each other's ghosts: a country is a team of the game, ours ("mf_") and that of the war mod that came before ("war_"). Teams made by hand are left alone. */
@Mixin(PlayerTeam.class)
public abstract class UnseenTeamMixin {
    @Inject(method = "canSeeFriendlyInvisibles", at = @At("RETURN"), cancellable = true)
    private void monolith$ghost(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || !Unseen.on()) return; String n = ((PlayerTeam) (Object) this).getName();
        if (n.startsWith("mf_") || n.startsWith("war_")) cir.setReturnValue(false);
    }
}
