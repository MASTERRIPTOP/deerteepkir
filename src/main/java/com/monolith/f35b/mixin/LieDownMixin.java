package com.monolith.f35b.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.act.Lie;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A man who lies on dry land goes down like a man, see {@link Lie}. */
@Mixin(AvatarRenderer.class)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class LieDownMixin extends LivingEntityRenderer {
    private LieDownMixin() { super(null, null, 0); }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void monolith$how(Avatar who, AvatarRenderState s, float part, CallbackInfo ci) { Lie.extract(who, s); }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("HEAD"), cancellable = true)
    private void monolith$down(AvatarRenderState s, PoseStack ps, float yaw, float scale, CallbackInfo ci) {
        Lie l = Lie.of(s); if (l == null) return;
        super.setupRotations(s, ps, yaw, scale); l.root(ps); ci.cancel();
    }
}
