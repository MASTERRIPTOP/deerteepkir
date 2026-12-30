package com.monolith.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.monolith.world.core.B;
import com.monolith.world.core.Geo;
import com.monolith.world.core.Planet;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/** Hands the chunks made by the core over to the game. */
public class LoopGenerator extends ChunkGenerator {
    public static final MapCodec<LoopGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, LoopGenerator::new));
    public LoopGenerator(BiomeSource b) { super(b); }
    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    private static volatile BlockState[] states = new BlockState[0];
    /** 1: joins its neighbours (fences, panes, walls); 2: keeps something inside (chests): the game is told of it later. */
    private static volatile byte[] kinds = new byte[0];
    /** Blocks of the MONOLITH mod that were asked for and are not there. */
    public static final java.util.Set<String> MISSING = ConcurrentHashMap.newKeySet();

    private static BlockState parse(String q) throws Exception { return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, q.indexOf(':') >= 0 && q.indexOf(':') < (q.indexOf('[') < 0 ? q.length() : q.indexOf('[')) ? q : "minecraft:" + q, false).blockState(); }
    /** The core may name new blocks while it works, so the table grows. */
    private static synchronized void learn() {
        List<String> n = B.names(); if (n.size() == states.length) return; BlockState[] s = new BlockState[n.size()]; byte[] k = new byte[s.length];
        System.arraycopy(states, 0, s, 0, states.length); System.arraycopy(kinds, 0, k, 0, kinds.length);
        for (int i = states.length; i < s.length; i++) {
            String q = n.get(i); int bar = q.indexOf('|');
            // a name the game does not know must never stop a chunk from being made: stone stands in for it and the name is reported
            if (bar < 0) { try { s[i] = parse(q); } catch (Exception e) { BAD.add(q); System.err.println("[monolith_world] unknown block " + q + ": " + e.getMessage()); s[i] = Blocks.STONE.defaultBlockState(); } }
            else { try { s[i] = parse(q.substring(0, bar)); } catch (Exception e) { MISSING.add(q.substring(0, bar)); try { s[i] = parse(q.substring(bar + 1)); } catch (Exception f) { BAD.add(q); System.err.println("[monolith_world] unknown block " + q + ": " + f.getMessage()); s[i] = Blocks.STONE.defaultBlockState(); } } }
            k[i] = (byte) (s[i].hasBlockEntity() ? 2 : s[i].getBlock() instanceof CrossCollisionBlock || s[i].getBlock() instanceof WallBlock ? 1 : 0);
        }
        kinds = k; states = s;
    }
    public static BlockState state(short id) { if (id >= states.length) learn(); return states[id]; }
    /** Names nobody knows, neither the game nor the MONOLITH mod: a mistake in the plan. */
    public static final java.util.Set<String> BAD = ConcurrentHashMap.newKeySet();
    /** Asks the game about every block the world may ever use, before any chunk needs it. */
    public static String check() {
        for (com.monolith.world.core.Site x : Planet.get().layout.sites) x.marks();
        learn();
        return B.names().size() + " blocks, " + MISSING.size() + " of the MONOLITH mod not there, " + BAD.size() + " unknown" + (BAD.isEmpty() ? "" : " " + BAD);
    }

    /** Chests and the like of a chunk that is made but not yet decorated: place and block, packed. */
    private static final Map<Long, int[]> INSIDE = new ConcurrentHashMap<>();

    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Blender bl, RandomState r, StructureManager m, ChunkAccess c) { return CompletableFuture.supplyAsync(() -> { fill(c); return c; }, Util.backgroundExecutor()); }
    private void fill(ChunkAccess c) {
        short[] b = Planet.get().chunk(c.getPos().x, c.getPos().z); BlockState[] s = states; byte[] kd = kinds; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); List<Integer> inside = null;
        for (int q = 0; q < Geo.HEIGHT >> 4; q++) {
            int y0 = Geo.MIN_Y + (q << 4); if (y0 < c.getMinY() || y0 > c.getMaxY()) continue; int a = q << 12; boolean any = false; for (int k = 0; k < 4096 && !any; k++) any = b[a + k] != 0; if (!any) continue;
            LevelChunkSection sec = c.getSection(c.getSectionIndex(y0)); sec.acquire();
            try {
                for (int k = 0; k < 4096; k++) {
                    int v = b[a + k]; if (v == 0) continue; if (v >= s.length) { learn(); s = states; kd = kinds; } int x = k & 15, z = k >> 4 & 15, y = k >> 8;
                    if (kd[v] == 2) { if (inside == null) inside = new ArrayList<>(); inside.add(a + k); inside.add(v); continue; }
                    sec.setBlockState(x, y, z, s[v], false);
                    if (kd[v] == 1) c.markPosForPostprocessing(p.set(c.getPos().getMinBlockX() + x, y0 + y, c.getPos().getMinBlockZ() + z).immutable());
                }
            } finally { sec.release(); }
        }
        if (inside != null) INSIDE.put(c.getPos().toLong(), inside.stream().mapToInt(Integer::intValue).toArray());
        Heightmap.primeHeightmaps(c, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
    }

    @Override public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> l, RandomState r, long seed) { return ChunkGeneratorStructureState.createForFlat(r, seed, biomeSource, Stream.empty()); }
    @Override public void applyBiomeDecoration(WorldGenLevel l, ChunkAccess c, StructureManager m) {
        ChunkPos at = c.getPos(); Planet w = Planet.get();
        if (w.layout.wild(at.x, at.z)) { super.applyBiomeDecoration(l, c, m); if (!Conf.now.wild_oil) dry(l, at, w); if (Conf.now.tidy_roads) sweep(l, at, w); }
        int[] in = INSIDE.remove(at.toLong());
        if (in == null && w.layout.built(at.x, at.z)) {                     // made before a restart: look again
            short[] b = w.chunk(at.x, at.z); List<Integer> f = new ArrayList<>(); byte[] kd = kinds;
            for (int k = 0; k < b.length; k++) { int v = b[k]; if (v != 0) { if (v >= kd.length) { learn(); kd = kinds; } if (kd[v] == 2) { f.add(k); f.add(v); } } }
            in = f.stream().mapToInt(Integer::intValue).toArray();
        }
        if (in != null) { BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); for (int i = 0; i + 1 < in.length; i += 2) { int k = in[i]; l.setBlock(p.set(at.getMinBlockX() + (k & 15), Geo.MIN_Y + (k >> 8), at.getMinBlockZ() + (k >> 4 & 15)), state((short) in[i + 1]), 2); } }
    }
    /**
     * The game has just planted its forest in this chunk, and it plants on roads too: bamboo in the gravel of a verge, a bush on a track, the
     * crown of a tree over the asphalt, a pool across the lot. The roads of this chunk and of those about it, into which the trees of this
     * one reach, are put back as the plan has them, from a little under the carriageway to well over a lorry's roof.
     */
    private static void sweep(WorldGenLevel l, ChunkPos at, Planet w) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            int cx = at.x + dx, cz = at.z + dz; if (!w.layout.roads.any(cx, cz)) continue;
            short[] plan = null; ChunkAccess c = null; int x0 = cx << 4, z0 = cz << 4;
            for (int k = 0; k < 256; k++) {
                int x = x0 + (k & 15), z = z0 + (k >> 4); double[] r = w.layout.roads.by(x, z); if (r == null || r[0] > r[2] + com.monolith.world.core.Roads.VERGE) continue;
                if (plan == null) { plan = planOf(w, cx, cz); c = l.getChunk(cx, cz); }
                int y = (int) Math.floor(r[1]);
                for (int q = Math.min(Geo.MAX_Y - 1, y + Mend.HEADROOM); q >= Math.max(Geo.MIN_Y + 1, y - 3); q--) {
                    int want = plan[(q - Geo.MIN_Y) << 8 | k]; BlockState should = state((short) want), have = c.getBlockState(p.set(x, q, z));
                    if (have.getBlock() == should.getBlock() || kinds[want] == 2) continue;      // a chest is set down by its own chunk
                    l.setBlock(p, should, 2);
                }
            }
        }
    }
    /** The last plans asked for: every chunk beside a road is asked for up to nine times, once by each neighbour. */
    private static final java.util.LinkedHashMap<Long, short[]> PLANS = new java.util.LinkedHashMap<>(64, 0.75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<Long, short[]> e) { return size() > 48; } };
    private static short[] planOf(Planet w, int cx, int cz) {
        long key = ChunkPos.asLong(cx, cz); short[] b; synchronized (PLANS) { b = PLANS.get(key); } if (b != null) return b;
        b = w.chunk(cx, cz); synchronized (PLANS) { PLANS.put(key, b); } return b;
    }
    /** Oil is where the living fields and platforms are. What the game has strewn into the wild land of this chunk and of those about it is turned back to stone, so that a pump is rich only there. */
    private static volatile net.minecraft.world.level.block.Block oilRock; private static volatile boolean asked;
    private static void dry(WorldGenLevel l, ChunkPos at, Planet w) {
        if (!asked) { oilRock = BuiltInRegistries.BLOCK.getOptional(net.minecraft.resources.Identifier.parse("monolith_f35b:oil_rock")).orElse(null); asked = true; }
        net.minecraft.world.level.block.Block oil = oilRock; if (oil == null) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            ChunkAccess c = l.getChunk(at.x + dx, at.z + dz); LevelChunkSection[] ss = c.getSections();
            for (int i = 0; i < ss.length; i++) {
                LevelChunkSection sec = ss[i]; if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(st -> st.is(oil))) continue;
                int y0 = c.getSectionYFromSectionIndex(i) << 4, x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ();
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    if (!sec.getBlockState(x, y, z).is(oil)) continue;
                    if (Helpers.wet(w.layout.at(x0 + x, z0 + z))) continue;          // the oil of a field or of a platform that lives is its own
                    l.setBlock(p.set(x0 + x, y0 + y, z0 + z), (y0 + y < 0 ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState(), 2);
                }
            }
        }
    }
    @Override public void applyCarvers(WorldGenRegion l, long seed, RandomState r, BiomeManager b, StructureManager m, ChunkAccess c) { }
    @Override public void buildSurface(WorldGenRegion l, StructureManager m, RandomState r, ChunkAccess c) { }
    @Override public void spawnOriginalMobs(WorldGenRegion l) {
        ChunkPos at = l.getCenter(); if (!Planet.get().layout.wild(at.x, at.z)) return;
        Holder<Biome> b = l.getBiome(at.getWorldPosition().atY(l.getMaxY() - 1));
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(RandomSupport.generateUniqueSeed())); r.setDecorationSeed(l.getSeed(), at.getMinBlockX(), at.getMinBlockZ());
        NaturalSpawner.spawnMobsForChunkGeneration(l, b, at, r);
    }
    @Override public int getGenDepth() { return Geo.HEIGHT; }
    @Override public int getMinY() { return Geo.MIN_Y; }
    @Override public int getSeaLevel() { return Geo.SEA; }
    @Override public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor l, RandomState r) {
        int g = Planet.get().ground(x, z) + 1; return t == Heightmap.Types.OCEAN_FLOOR_WG || t == Heightmap.Types.OCEAN_FLOOR ? g : Math.max(g, Geo.SEA);
    }
    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor l, RandomState r) {
        int g = Planet.get().ground(x, z), top = Math.max(g, Geo.SEA - 1); BlockState[] s = new BlockState[Math.max(1, top - l.getMinY() + 1)];
        for (int i = 0; i < s.length; i++) s[i] = i + l.getMinY() <= g ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState(); return new NoiseColumn(l.getMinY(), s);
    }
    @Override public void addDebugScreenInfo(List<String> l, RandomState r, BlockPos p) { l.add("MONOLITH: " + Planet.get().layout.where(p.getX(), p.getZ())); }
}
