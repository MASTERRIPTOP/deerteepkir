package com.monolith.f35b.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What stands on the land goes one lap on with it, see {@link com.monolith.f35b.client.LapClient}. */
@Mixin(BlockEntity.class)
public interface ThingAt { @Mutable @Accessor("worldPosition") void monolith$at(BlockPos p); }
