package com.monolith.f35b.mixin;

import com.monolith.f35b.client.cabin.Crew;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hands on the stick, the wheel, the lever: the last word after the game has posed the body. */
@Mixin(HumanoidModel.class)
public abstract class CrewPoseMixin {
    @Shadow @Final public ModelPart head, hat, rightArm, leftArm, rightLeg, leftLeg;
    @Unique private boolean monolith$headless;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void monolith$atTheControls(HumanoidRenderState s, CallbackInfo ci) {
        com.monolith.f35b.client.act.Lie flat = com.monolith.f35b.client.act.Lie.of(s); if (flat != null) flat.pose((HumanoidModel<?>) (Object) this);
        Crew.Pose p = ((Crew.Posed) s).monolith$pose();
        com.monolith.f35b.client.suit.Worn worn = p != null ? null : ((com.monolith.f35b.client.suit.Worn.Has) s).monolith$worn();
        if (worn != null && !s.isPassenger) {                                                  // under a canopy, or on the air before it opens
            int kit = worn.kit();
            if ((kit & com.monolith.f35b.kit.Kit.CANOPY) != 0) com.monolith.f35b.client.kit.KitDraw.hang((HumanoidModel<?>) (Object) this, kit, s.ageInTicks);
            else if ((kit & com.monolith.f35b.kit.Kit.FALL) != 0) com.monolith.f35b.client.kit.KitDraw.arch((HumanoidModel<?>) (Object) this, s.ageInTicks);
        }
        if (monolith$headless) { monolith$headless = false; head.visible = true; hat.visible = true; }
        if (p == null) return;
        if (p.headless()) { monolith$headless = true; head.visible = false; hat.visible = false; }
        Crew.reach(rightArm, p.right()); Crew.reach(leftArm, p.left());
        if (p.headless()) { rightArm.xScale = rightArm.zScale = leftArm.xScale = leftArm.zScale = 0.62f; rightLeg.xScale = leftLeg.xScale = 0.8f; }        // so close to the eyes they would hide the panel
        if (p.sits()) { rightLeg.yRot *= 0.4f; leftLeg.yRot *= 0.4f; rightLeg.xRot = leftLeg.xRot = -1.47f; }
    }
}
