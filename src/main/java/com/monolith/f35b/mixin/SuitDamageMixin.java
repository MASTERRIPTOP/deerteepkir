package com.monolith.f35b.mixin;

import com.monolith.f35b.suit.Gear;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The plate first, then the points a suit has above the vanilla limit. */
@Mixin(Player.class)
public abstract class SuitDamageMixin {
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float monolith$plates(float d, ServerLevel l, DamageSource s) {
        Player p = (Player) (Object) this;
        if (p.isPassenger()) { float k = com.monolith.f35b.entity.Glass.left(p, s, d); if (k <= 0) return 0; d *= k; }                // nothing left: the game takes that for no blow at all
        if (s.is(com.monolith.f35b.entity.Blow.SHELL)) return com.monolith.f35b.entity.Blow.through(com.monolith.f35b.suit.Gears.plate(p, s, d), Gear.through(p, true));      // a shell of a tank is not a bullet
        return s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? d : com.monolith.f35b.suit.Gears.plate(p, s, d) * Gear.through(p, s.is(DamageTypeTags.IS_EXPLOSION));
    }
}
