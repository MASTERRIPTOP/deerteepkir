package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.PackLayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hangs {@link PackLayer} on the player and tells it what is carried. */
@Mixin(AvatarRenderer.class)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class PackLayerMixin extends LivingEntityRenderer {
    private PackLayerMixin() { super(null, null, 0); }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void monolith$layer(EntityRendererProvider.Context c, boolean slim, CallbackInfo ci) { addLayer(new PackLayer((AvatarRenderer) (Object) this)); }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void monolith$pack(Avatar who, AvatarRenderState s, float part, CallbackInfo ci) { ((com.monolith.f35b.client.suit.Worn.Has) s).monolith$worn(com.monolith.f35b.client.suit.Worn.of(who)); com.monolith.f35b.client.suit.Wounds.extract(who, s); }
}
