package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Stance;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A man who sits on the ground is as high as he sits, for a bullet and for a low roof alike. */
@Mixin(Avatar.class)
public abstract class StanceMixin {
    @Inject(method = "getDefaultDimensions", at = @At("RETURN"), cancellable = true)
    private void monolith$sits(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if ((pose == Pose.STANDING || pose == Pose.CROUCHING) && (Object) this instanceof Player p && Stance.sitting(p)) cir.setReturnValue(Stance.SITTING);
    }
}
