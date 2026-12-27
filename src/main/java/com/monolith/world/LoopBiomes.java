package com.monolith.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.monolith.world.core.Planet;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.List;
import java.util.stream.Stream;

/** Snow in the north, sand in the south, as the map has it. The list in the world preset is in the order of Geo.BIOMES. */
public class LoopBiomes extends BiomeSource {
    public static final MapCodec<LoopBiomes> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Biome.CODEC.listOf().fieldOf("biomes").forGetter(b -> b.all)).apply(i, LoopBiomes::new));
    private final List<Holder<Biome>> all;
    private static final ThreadLocal<int[]> LAST = ThreadLocal.withInitial(() -> new int[]{Integer.MIN_VALUE, 0, 0});

    public LoopBiomes(List<Holder<Biome>> all) { this.all = List.copyOf(all); }
    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return all.stream(); }
    @Override public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler s) {
        int[] l = LAST.get(); if (l[0] != x || l[1] != z) { l[2] = Planet.get().biome((x << 2) + 2, (z << 2) + 2); l[0] = x; l[1] = z; } return all.get(Math.min(l[2], all.size() - 1));
    }
}
