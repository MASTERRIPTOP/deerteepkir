package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Free;
import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Whoever leaves one of our machines is put where a man can be. A machine names the ground beside it, and over land the server has not
 * made yet it finds none and names the bottom of the world: that is how a pilot who got out after a fast run stood inside the rock.
 */
@Mixin(LivingEntity.class)
public abstract class DismountMixin {
    @Inject(method = "dismountVehicle", at = @At("HEAD"), cancellable = true)
    private void monolith$out(Entity vehicle, CallbackInfo ci) {
        LivingEntity me = (LivingEntity) (Object) this;
        if (!(vehicle instanceof MonolithVehicle) || me.isRemoved() || vehicle.isRemoved()) return;
        Vec3 said = vehicle.getDismountLocationForPassenger(me), to = Free.place(me, vehicle, said);
        // left in the air because nothing is known of the ground below: he comes down slowly, the land will be there by then
        if (!me.level().isClientSide() && (said == null || to.y > said.y + 3)) { me.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false)); me.resetFallDistance(); }
        me.dismountTo(to.x, to.y, to.z);
        ci.cancel();
    }
}
