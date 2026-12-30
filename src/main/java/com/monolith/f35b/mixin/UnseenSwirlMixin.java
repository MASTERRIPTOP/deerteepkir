package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Unseen;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** The swirls of his potions would show where he is: the server tells nobody of them while he is unseen, so that an older game does not draw them either. And as he fades, those who were after him lose him. */
@Mixin(LivingEntity.class)
public abstract class UnseenSwirlMixin {
    @Shadow @Final private static EntityDataAccessor<List<ParticleOptions>> DATA_EFFECT_PARTICLES;
    @Unique private boolean monolith$unseen;
    @Inject(method = "updateInvisibilityStatus", at = @At("TAIL"))
    private void monolith$swirl(CallbackInfo ci) {
        LivingEntity e = (LivingEntity) (Object) this; boolean now = Unseen.of(e); if (now) e.getEntityData().set(DATA_EFFECT_PARTICLES, List.of());
        if (now && !monolith$unseen) Unseen.faded(e); monolith$unseen = now;
    }
}
