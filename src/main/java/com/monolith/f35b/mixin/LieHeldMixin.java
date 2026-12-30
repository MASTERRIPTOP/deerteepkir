package com.monolith.f35b.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.act.Lie;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a man who lies has in his hands. */
@Mixin(ItemInHandLayer.class)
public abstract class LieHeldMixin {
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void monolith$aim(ArmedEntityRenderState s, ItemStackRenderState item, ItemStack stack, HumanoidArm arm, PoseStack ps, SubmitNodeCollector out, int light, CallbackInfo ci) { Lie l = Lie.of(s); if (l != null) l.held(ps, arm); }
}
