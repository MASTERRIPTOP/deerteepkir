package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Solid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every blast in the world pushes what has weight: creepers and TNT as well as our own shells. */
@Mixin(ServerExplosion.class)
public abstract class ExplosionMixin {
    /** Outside the hours of war the land of a country stays whole. */
    @ModifyVariable(method = "explode", at = @At("STORE"), ordinal = 0)
    private java.util.List<BlockPos> monolith$keep(java.util.List<BlockPos> l) {
        ServerExplosion e = (ServerExplosion) (Object) this; if (!l.isEmpty() && !com.monolith.f35b.war.Conf.main.creepers_break && e.getDirectSourceEntity() != null && e.getDirectSourceEntity().getType() == net.minecraft.world.entity.EntityType.CREEPER) return new java.util.ArrayList<>();      // a creeper hurts whoever stands by, the land stays as it is
        if (l.isEmpty() || !com.monolith.f35b.war.War.guards(e.level()) && !com.monolith.f35b.war.Arena.here(e.level())) return l;
        java.util.List<BlockPos> o = new java.util.ArrayList<>(l); o.removeIf(p -> com.monolith.f35b.war.War.safe(e.level(), p)); return o;
    }
    @Inject(method = "explode", at = @At("HEAD"))
    private void monolith$wave(CallbackInfoReturnable<Integer> ci) {
        com.monolith.f35b.war.Heal.open(); ServerExplosion e = (ServerExplosion) (Object) this;
        Solid.blast(e.level(), e.center(), e.radius());
    }
    @Inject(method = "explode", at = @At("RETURN"))
    private void monolith$calm(CallbackInfoReturnable<Integer> ci) { com.monolith.f35b.war.Heal.shut(); }
}
