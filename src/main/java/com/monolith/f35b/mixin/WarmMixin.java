package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.monolith.f35b.client.Optics;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Bodies are warm; see the heat channel of {@link Optics}. */
@Mixin(LivingEntityRenderer.class)
public abstract class WarmMixin {
    @ModifyExpressionValue(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getModelTint(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)I"))
    private int monolith$warm(int tint) { return Optics.heat() ? 0xFFFF00FF : tint; }
}
