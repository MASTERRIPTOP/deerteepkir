package com.monolith.world.mixin;

import com.monolith.world.Peace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Nothing is blown to pieces in a peaceful town, nor past the edge of the world, where the land is a picture of the other side. */
@Mixin(ServerExplosion.class)
public abstract class ExplosionMixin {
    @ModifyVariable(method = "explode", at = @At("STORE"), ordinal = 0)
    private java.util.List<BlockPos> monolith_world$keep(java.util.List<BlockPos> l) {
        ServerExplosion e = (ServerExplosion) (Object) this; if (l.isEmpty() || !Peace.guards(e.level())) return l;
        java.util.List<BlockPos> o = new java.util.ArrayList<>(l); o.removeIf(p -> Peace.at(p.getX(), p.getZ()) || Peace.beyond(p.getX(), p.getZ())); return o;
    }
}
