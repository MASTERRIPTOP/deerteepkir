package com.monolith.f35b.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.monolith.f35b.entity.Glass;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** What a window has kept back does not hurt whoever sits behind it. Players are looked after in SuitDamageMixin, before the plates. */
@Mixin(LivingEntity.class)
public abstract class GlassMixin {
    @WrapMethod(method = "hurtServer")
    private boolean monolith$behindGlass(ServerLevel l, DamageSource s, float d, Operation<Boolean> go) {
        LivingEntity e = (LivingEntity) (Object) this;
        float k = e instanceof Player || !e.isPassenger() ? 1 : Glass.left(e, s, d);
        return k > 0 && go.call(l, s, d * k);
    }
}
