package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Unseen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nothing of an unseen man is drawn for others: no armour, no suit, nothing in his hands, no name. A heat sight still shows his outline, and he himself sees his own ghost. */
@Mixin(LivingEntityRenderer.class)
public abstract class UnseenDrawMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void monolith$nothing(LivingEntityRenderState s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, CallbackInfo ci) {
        if (!(s instanceof AvatarRenderState a) || !a.isInvisible || !Unseen.on()) return; var me = Minecraft.getInstance().player;
        if (me != null && a.id == me.getId()) { a.isInvisibleToPlayer = false; return; }
        if (!a.isInvisibleToPlayer) return;                                                    // a spectator, or a team made by hand whose men are told to see each other
        a.nameTag = null; a.scoreText = null; if (!a.appearsGlowing()) { Unseen.undrawn++; ci.cancel(); }
    }
}
