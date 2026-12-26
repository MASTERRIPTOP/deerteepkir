package com.monolith.f35b.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.suit.Gear;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The cloak hides the gun as well. */
@Mixin(ItemInHandLayer.class)
public abstract class SuitHeldMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    private void monolith$hide(PoseStack ps, SubmitNodeCollector out, int light, ArmedEntityRenderState s, float a, float b, CallbackInfo ci) {
        if (s.isInvisible && s instanceof HumanoidRenderState h && (Gear.of(h.chestEquipment) != null || Gear.of(h.headEquipment) != null)) ci.cancel();
    }
}
