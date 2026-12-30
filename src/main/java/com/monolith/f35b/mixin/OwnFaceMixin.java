package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.OwnSkins;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The little face in the list of players and in the pocket computer is of the player's own skin too, while he is near enough to be seen. */
@Mixin(PlayerInfo.class)
public abstract class OwnFaceMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void monolith$own(CallbackInfoReturnable<PlayerSkin> ci) { PlayerSkin game = ci.getReturnValue(), own = OwnSkins.dress(((PlayerInfo) (Object) this).getProfile().id(), game); if (own != game) ci.setReturnValue(own); }
}
