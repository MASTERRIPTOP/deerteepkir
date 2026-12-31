package com.monolith.f35b.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.act.ActClient;
import com.monolith.f35b.client.act.HandsClient;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the right hand works in a case, the left one holds it. */
@Mixin(ItemInHandLayer.class)
public abstract class WorkHeldMixin {
    @Shadow protected abstract void submitArmWithItem(ArmedEntityRenderState s, ItemStackRenderState i, ItemStack t, HumanoidArm arm, PoseStack ps, SubmitNodeCollector out, int light);
    @Unique private static boolean monolith$other;
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void monolith$otherHand(ArmedEntityRenderState s, ItemStackRenderState i, ItemStack t, HumanoidArm arm, PoseStack ps, SubmitNodeCollector out, int light, CallbackInfo ci) {
        if (monolith$other || i.isEmpty() || !(s instanceof ActClient.Has h)) return; ActClient.Mien q = h.monolith$mien(); if (!HandsClient.other(q) || (arm == HumanoidArm.LEFT) != q.lefty) return;
        ci.cancel(); monolith$other = true; try { submitArmWithItem(s, i, t, arm.getOpposite(), ps, out, light); } finally { monolith$other = false; }
    }
}
