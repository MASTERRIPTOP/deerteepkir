package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Unseen;
import com.monolith.f35b.suit.Gear;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What a man wears and holds goes with him: an outline in a heat sight is bare, and so is one's own ghost. A suit keeps the shimmer of its cloak, which now only its wearer sees. */
@Mixin(AvatarRenderer.class)
public abstract class UnseenLayerMixin {
    @Inject(method = "shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Z", at = @At("RETURN"), cancellable = true)
    private void monolith$bare(AvatarRenderState s, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && s.isInvisible && Unseen.on() && (s.isInvisibleToPlayer || Gear.of(s.chestEquipment) == null)) cir.setReturnValue(false);
    }
}
