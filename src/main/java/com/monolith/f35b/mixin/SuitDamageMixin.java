package com.monolith.f35b.mixin;

import com.monolith.f35b.suit.Gear;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The points a suit has above the vanilla limit. */
@Mixin(Player.class)
public abstract class SuitDamageMixin {
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float monolith$plates(float d, ServerLevel l, DamageSource s) { return s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? d : d * Gear.through((Player) (Object) this, s.is(DamageTypeTags.IS_EXPLOSION)); }
}
