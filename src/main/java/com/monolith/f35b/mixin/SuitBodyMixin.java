package com.monolith.f35b.mixin;

import com.monolith.f35b.suit.Gear;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hair would stick out through a helmet, and a suit has a body of its own whose knees bend. The game sets these flags anew for every body, except when it does not: see the first line. */
@Mixin(PlayerModel.class)
public abstract class SuitBodyMixin extends HumanoidModel<AvatarRenderState> {
    protected SuitBodyMixin(ModelPart p) { super(p); }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void monolith$aside(AvatarRenderState s, CallbackInfo ci) {
        if (!s.isSpectator) body.visible = leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = true;
        if (Gear.of(s.headEquipment) != null) hat.visible = false;
        Gear a = Gear.of(s.chestEquipment);
        if (a != null && !a.vest() || Gear.of(s.legsEquipment) != null) body.visible = leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = false;
        com.monolith.f35b.client.act.Poses.apply(this, s);                                        // drill, gestures and tied hands have the last word on how he stands
    }
}
