package com.monolith.f35b.mixin;

import com.monolith.f35b.client.act.Lie;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Elbows and knees of a man who lies: after everybody else has posed the body and before it is drawn. */
@Mixin(ModelFeatureRenderer.class)
public abstract class LieBendMixin {
    @Inject(method = "renderModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V", shift = At.Shift.AFTER))
    private <S> void monolith$bend(SubmitNodeStorage.ModelSubmit<S> q, RenderType rt, VertexConsumer v, OutlineBufferSource o, MultiBufferSource.BufferSource b, CallbackInfo ci) { Lie.bend(q.model(), q.state()); }
}
