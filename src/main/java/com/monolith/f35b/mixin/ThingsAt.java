package com.monolith.f35b.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What the server keeps of everything that stands somewhere: how much of the land is there, and the two steps by which something leaves the game. */
@Mixin(PersistentEntitySectionManager.class)
public interface ThingsAt {
    @Accessor("chunkVisibility") Long2ObjectMap<Visibility> monolith$land();
    @Invoker("stopTicking") void monolith$rest(EntityAccess e);
    @Invoker("stopTracking") void monolith$hide(EntityAccess e);
}
