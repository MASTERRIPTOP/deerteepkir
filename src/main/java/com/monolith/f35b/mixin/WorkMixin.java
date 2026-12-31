package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.act.HandsClient;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Both hands at work in place of the one the game draws. Earlier than the others, so that a shader pack, which draws the hands twice, may still leave out the time it does not want. */
@Mixin(value = ItemInHandRenderer.class, priority = 900)
public abstract class WorkMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void monolith$atWork(CallbackInfo ci, @Local(argsOnly = true) InteractionHand hand, @Local(argsOnly = true) PoseStack ps, @Local(argsOnly = true) SubmitNodeCollector out, @Local(argsOnly = true) int light) { if (HandsClient.draw(hand, ps, out, light)) ci.cancel(); }
}
