package com.monolith.f35b.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Lays the yard and the hill of the New Year's film into the land: straight into it, before anybody has seen it. What gives light is put there last, and properly, so that the light spreads. */
final class FeastLay {
    private FeastLay() { }
    /** Where something gives light: it is asked once more when the land is there to stay. */
    static final List<BlockPos> LAMPS = new ArrayList<>();
    /** The pieces of land that were written into. */
    static final java.util.Set<Long> LAND = new java.util.LinkedHashSet<>();
    private static <T extends Comparable<T>> BlockState with(BlockState s, Property<T> p, String v) { return s.setValue(p, p.getValue(v).orElseThrow(() -> new IllegalArgumentException(p + " is never " + v))); }
    /** "spruce_log[axis=x]" as the game has it. */
    static BlockState block(String name) {
        int i = name.indexOf('['); String id = i < 0 ? name : name.substring(0, i); var b = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id)); BlockState s = b.defaultBlockState(); if (s.isAir() && !id.equals("air")) throw new IllegalArgumentException("no block " + name);
        if (i > 0) for (String kv : name.substring(i + 1, name.length() - 1).split(",")) { String[] q = kv.split("="); Property<?> p = b.getStateDefinition().getProperty(q[0]); if (p == null) throw new IllegalArgumentException(name + " has no " + q[0]); s = with(s, p, q[1]); }
        return s;
    }
    static void lay(ServerLevel l, Consumer<FeastSet.Pen> what) {
        Map<String, BlockState> known = new HashMap<>(); Map<Long, ChunkAccess> land = new HashMap<>(); record Lamp(BlockPos at, BlockState s) { } List<Lamp> lamps = new ArrayList<>(); int[] n = {0};
        what.accept((x, y, z, b) -> {
            BlockState s = known.computeIfAbsent(b, FeastLay::block); var c = land.computeIfAbsent((long) (x >> 4) << 32 | (z >> 4) & 0xFFFFFFFFL, k -> l.getChunk(x >> 4, z >> 4)); n[0]++;
            if (s.getLightEmission() > 0) { lamps.add(new Lamp(new BlockPos(x, y, z), s)); return; } c.getSection(c.getSectionIndex(y)).setBlockState(x & 15, y & 15, z & 15, s, false);
        });
        for (var c : land.values()) { LAND.add(c.getPos().toLong()); Heightmap.primeHeightmaps(c, EnumSet.of(Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.WORLD_SURFACE, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES)); c.markUnsaved(); }
        for (Lamp a : lamps) { l.setBlock(a.at, a.s, 18); LAMPS.add(a.at); } Sky.say("laid " + n[0] + " blocks, " + lamps.size() + " of them give light, " + land.size() + " chunks");
    }
}
