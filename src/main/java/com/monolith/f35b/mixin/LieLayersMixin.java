package com.monolith.f35b.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.act.Lie;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same for what hangs on the body: it looks at the model before the body is drawn. */
@Mixin(LivingEntityRenderer.class)
public abstract class LieLayersMixin {
    @Shadow protected EntityModel<?> model;
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Ljava/lang/Object;)V", shift = At.Shift.AFTER))
    private void monolith$bend(LivingEntityRenderState s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, CallbackInfo ci) { Lie.bend(model, s); }
}
