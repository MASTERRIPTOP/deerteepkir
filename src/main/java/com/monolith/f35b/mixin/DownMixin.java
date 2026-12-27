package com.monolith.f35b.mixin;

import com.monolith.f35b.life.Life;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A wounded man lies; and nobody runs without breath or on a broken leg. */
@Mixin(Player.class)
public abstract class DownMixin {
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void monolith$lies(CallbackInfo ci) { Player p = (Player) (Object) this; if (Life.down(p) && !(p.getVehicle() instanceof com.monolith.f35b.entity.MonolithVehicle) || com.monolith.f35b.kit.Kit.freefall(p) || com.monolith.f35b.act.Stance.low(p)) { p.setPose(Pose.SWIMMING); ci.cancel(); } }
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void monolith$carried(CallbackInfoReturnable<Boolean> cir) { Player p = (Player) (Object) this; if (p.getVehicle() instanceof com.monolith.f35b.life.DragEntity || p.getVehicle() instanceof com.monolith.f35b.entity.MonolithVehicle && Life.down(p)) cir.setReturnValue(false); }
    @Inject(method = "hasEnoughFoodToDoExhaustiveManoeuvres", at = @At("RETURN"), cancellable = true)
    private void monolith$breath(CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValue() && Life.noRun((Player) (Object) this)) cir.setReturnValue(false); }
}
