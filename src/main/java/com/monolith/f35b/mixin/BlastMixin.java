package com.monolith.f35b.mixin;

import com.monolith.f35b.Fx;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.ShellEntity;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Explosions of our weapons look like fire and not like grey squares. */
@Mixin(ServerLevel.class)
public abstract class BlastMixin {
    private static final String EXPLODE = "explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/util/random/WeightedList;Lnet/minecraft/core/Holder;)V";

    @ModifyVariable(method = EXPLODE, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ParticleOptions monolith$small(ParticleOptions p, Entity by) { return ours(by) ? Fx.EXPLOSION_EMITTER : p; }
    @ModifyVariable(method = EXPLODE, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private ParticleOptions monolith$large(ParticleOptions p, Entity by) { return ours(by) ? Fx.EXPLOSION_EMITTER : p; }
    /** Nor does the ground throw up a thousand grey dots. */
    @ModifyVariable(method = EXPLODE, at = @At("HEAD"), argsOnly = true)
    private WeightedList<ExplosionParticleInfo> monolith$dots(WeightedList<ExplosionParticleInfo> l, Entity by) { return ours(by) ? WeightedList.of() : l; }
    private static boolean ours(Entity e) { return e instanceof Heavy || e instanceof MonolithVehicle || e instanceof ShellEntity || e instanceof GarrisonEntity; }
}
