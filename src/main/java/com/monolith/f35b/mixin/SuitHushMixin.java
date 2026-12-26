package com.monolith.f35b.mixin;

import com.monolith.f35b.suit.Gears;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Camouflage hides a little. Under the cloak armour does not give its wearer away. */
@Mixin(LivingEntity.class)
public abstract class SuitHushMixin {
    @Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true)
    private void monolith$hush(Entity seer, CallbackInfoReturnable<Double> cir) {
        if (!((Object) this instanceof Player p)) return;
        if (Gears.hidden(p)) cir.setReturnValue(cir.getReturnValue() * .04); else if (com.monolith.f35b.suit.Gear.uniform(p) != null) cir.setReturnValue(cir.getReturnValue() * .75);
    }
}
