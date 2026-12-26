package com.monolith.f35b.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.suit.GearRenderer;
import com.monolith.f35b.suit.Gear;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One's own sleeve in the first person. */
@Mixin(AvatarRenderer.class)
public abstract class SuitArmMixin {
    @Inject(method = "renderRightHand", at = @At("HEAD"), cancellable = true)
    private void monolith$right(PoseStack ps, SubmitNodeCollector out, int light, Identifier skin, boolean sleeve, CallbackInfo ci) { if (monolith$sleeve(ps, out, light, true)) ci.cancel(); }
    @Inject(method = "renderLeftHand", at = @At("HEAD"), cancellable = true)
    private void monolith$left(PoseStack ps, SubmitNodeCollector out, int light, Identifier skin, boolean sleeve, CallbackInfo ci) { if (monolith$sleeve(ps, out, light, false)) ci.cancel(); }

    @Inject(method = "renderRightHand", at = @At("TAIL"))
    private void monolith$rightMore(PoseStack ps, SubmitNodeCollector out, int light, Identifier skin, boolean sleeve, CallbackInfo ci) { com.monolith.f35b.client.suit.Dress.hand(ps, out, light, ((PlayerModel) ((AvatarRenderer<?>) (Object) this).getModel()).rightArm, true); }
    @Inject(method = "renderLeftHand", at = @At("TAIL"))
    private void monolith$leftMore(PoseStack ps, SubmitNodeCollector out, int light, Identifier skin, boolean sleeve, CallbackInfo ci) { com.monolith.f35b.client.suit.Dress.hand(ps, out, light, ((PlayerModel) ((AvatarRenderer<?>) (Object) this).getModel()).leftArm, false); }

    private boolean monolith$sleeve(PoseStack ps, SubmitNodeCollector out, int light, boolean right) {
        var p = Minecraft.getInstance().player; Gear s = p == null ? null : Gear.suit(p);
        if (p != null && (s == null || s.vest())) s = Gear.uniform(p);
        if (s == null) return false;
        PlayerModel m = (PlayerModel) ((AvatarRenderer<?>) (Object) this).getModel();
        GearRenderer.hand(s, ps, out, light, right ? m.rightArm : m.leftArm, right); com.monolith.f35b.client.suit.Dress.hand(ps, out, light, right ? m.rightArm : m.leftArm, right);
        return true;
    }
}
