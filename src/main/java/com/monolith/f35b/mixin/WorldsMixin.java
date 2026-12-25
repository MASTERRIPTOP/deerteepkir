package com.monolith.f35b.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import java.util.concurrent.Executor;

/** The server's own list of worlds and what it takes to add one to it: the arena is put up by hand where a server has not made it from the data of the mod. */
@Mixin(MinecraftServer.class)
public interface WorldsMixin {
    @Accessor("levels") Map<ResourceKey<Level>, ServerLevel> monolith$levels();
    @Accessor("executor") Executor monolith$executor();
    @Accessor("storageSource") LevelStorageSource.LevelStorageAccess monolith$storage();
}
