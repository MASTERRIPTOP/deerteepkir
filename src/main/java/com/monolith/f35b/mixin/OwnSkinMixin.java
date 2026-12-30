package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.OwnSkins;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player who has brought a skin of his own is shown in it: his body, his arms in the first person, his figure in every window. */
@Mixin(AbstractClientPlayer.class)
public abstract class OwnSkinMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void monolith$own(CallbackInfoReturnable<PlayerSkin> ci) { PlayerSkin game = ci.getReturnValue(), own = OwnSkins.dress((AbstractClientPlayer) (Object) this, game); if (own != game) ci.setReturnValue(own); }
}
