package com.monolith.world;

import com.mojang.serialization.Codec;
import com.monolith.world.core.B;
import com.monolith.world.core.Geo;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Roads;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Keeps the roads open and brings a world begun under an older map up to the plan of this one.
 * <p>The game plants its forests after the land is made, and it plants them on the roads too: bamboo takes root in the gravel of a verge
 * or of a track, a tree beside the road hangs its leaves over the asphalt. A chunk made by this map has its roads put back as the plan
 * has them right after the planting ({@code LoopGenerator.sweep}). A chunk made before that is mended here, once, when it is first loaded:
 * what has grown on a road is taken away, and what this plan builds otherwise than the old one (the street lamps that stood on a
 * carriageway, the grass between a road and its street) is changed where it still stands as the old plan left it. A block somebody has
 * put or taken is never touched: a column is changed only if every block of it that the plan has changed is still the old one.
 * <p>A place that this map has and the older one had not (a bunker, the catacombs) is built where wild land was made before it came: there the caves the
 * game has cut count as land too, for a bunker with a cave through its hall would be none.
 */
public final class Mend {
    private Mend() { }
    /** The edition of the plan a chunk has been brought up to; kept with the chunk. */
    private static final AttachmentType<Integer> DONE = AttachmentRegistry.createPersistent(WorldMod.id("mended"), Codec.INT);
    private static final Integer NOW = Planet.NOW;
    private static final Queue<Long> QUEUE = new ConcurrentLinkedQueue<>(), AGAIN = new ConcurrentLinkedQueue<>();
    /** Since the server started: chunks looked at, chunks in which anything was changed, columns of a town changed, things taken off the roads. */
    public static volatile int looked, changed, columns, grown;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;      // told to the players, and no neighbour is asked anything: a neighbour may lie in a chunk that is not loaded
    /** How high over a road nothing may hang. */
    public static final int HEADROOM = 14;

    static void init() {
        ServerChunkEvents.CHUNK_LOAD.register((l, c) -> { if (Conf.now.tidy_roads && WorldMod.on(l) && !NOW.equals(((AttachmentTarget) c).getAttached(DONE))) QUEUE.add(c.getPos().toLong()); });
    }
    /** Is this chunk there, and as this map has it? Until it is, nothing is set up in it: a chest that is yet to be built takes no goods, and a gate that is yet to be built does not move. */
    public static boolean ready(ServerLevel l, int cx, int cz) { LevelChunk c = l.getChunkSource().getChunkNow(cx, cz); return c != null && (!Conf.now.tidy_roads || NOW.equals(((AttachmentTarget) c).getAttached(DONE))); }
    static boolean ready(ServerLevel l, BlockPos at) { return ready(l, at.getX() >> 4, at.getZ() >> 4); }
    public static int waiting() { return QUEUE.size() + AGAIN.size(); }
    /** Mends the loaded chunks about a point once more, whatever they say of themselves; how many were asked. */
    public static int again(ServerLevel l, int x, int z, int chunks) {
        int n = 0; for (int dz = -chunks; dz <= chunks; dz++) for (int dx = -chunks; dx <= chunks; dx++) if (l.getChunkSource().getChunkNow((x >> 4) + dx, (z >> 4) + dz) != null) { AGAIN.add(ChunkPos.asLong((x >> 4) + dx, (z >> 4) + dz)); n++; }
        return n;
    }

    /** A few chunks every tick, never more than three thousandths of a second of it. */
    static void tick(MinecraftServer s) {
        if (QUEUE.isEmpty() && AGAIN.isEmpty()) return;
        ServerLevel l = s.overworld(); long until = System.nanoTime() + 3_000_000L;
        while (System.nanoTime() < until) {
            Long k = AGAIN.poll(); boolean asked = k != null; if (k == null) k = QUEUE.poll(); if (k == null) return;
            LevelChunk c = l.getChunkSource().getChunkNow(ChunkPos.getX(k), ChunkPos.getZ(k)); if (c == null) continue;               // gone again: it will ask when it comes back
            if (!asked && (!Conf.now.tidy_roads || NOW.equals(((AttachmentTarget) c).getAttached(DONE)))) continue;
            try { if (mend(l, c)) changed++; } catch (RuntimeException e) { System.err.println("[monolith_world] mending the chunk " + c.getPos() + ": " + e); }
            looked++; ((AttachmentTarget) c).setAttached(DONE, NOW); c.markUnsaved();
        }
    }

    private static boolean same(BlockState have, short was) { return was == 0 ? have.isAir() : have.getBlock() == LoopGenerator.state(was).getBlock(); }
    /** The plain ground of the plan, into which the game sets its ores and its gravel. */
    private static final java.util.Set<Short> EARTH = java.util.Set.of(B.STONE, B.DEEP, B.DIRT, B.GRASS, B.COARSE, B.PODZOL, B.GRAVEL, B.SAND, B.RED_SAND, B.SANDSTONE, B.RED_SANDSTONE, B.CLAY, B.MUD, B.SNOW, B.ANDESITE, B.DIORITE, B.GRANITE, B.CALCITE, B.TUFF,
            B.TERRACOTTA, B.ORANGE_TERRACOTTA, B.YELLOW_TERRACOTTA, B.BROWN_TERRACOTTA, B.WHITE_TERRACOTTA);
    /** Ground as the game leaves it: rock, soil, sand, and the ores of the game and of the MONOLITH mod in them. */
    private static boolean earth(BlockState s) {
        if (!s.getFluidState().isEmpty() || s.hasBlockEntity()) return false;
        if (s.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || s.is(BlockTags.COAL_ORES) || s.is(BlockTags.IRON_ORES) || s.is(BlockTags.COPPER_ORES) || s.is(BlockTags.GOLD_ORES) || s.is(BlockTags.REDSTONE_ORES) || s.is(BlockTags.LAPIS_ORES) || s.is(BlockTags.DIAMOND_ORES) || s.is(BlockTags.EMERALD_ORES) || s.is(Blocks.CLAY) || s.is(Blocks.MUD)) return true;
        String n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); return n.endsWith("_ore") || n.equals("oil_rock");
    }
    /** Is this block of the world still what the old plan left there? Where the plan had air: air, snow that has fallen, or something that has grown. Where it had plain ground: ground of any kind. Otherwise: the very block. */
    private static boolean left(ChunkAccess c, BlockState have, short was, BlockPos at) {
        if (was == 0) return have.isAir() || have.is(Blocks.SNOW) || grown(c, have, at);
        return same(have, was) || EARTH.contains(was) && earth(have);
    }

    /** Nothing a hand has made: land of any kind, a cave in it, water, what has grown. */
    private static boolean nature(ChunkAccess c, BlockState s, BlockPos at) { return s.isAir() || s.is(Blocks.WATER) || s.is(Blocks.LAVA) || s.is(Blocks.SNOW) || s.is(Blocks.SEAGRASS) || s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT) || s.is(Blocks.TALL_SEAGRASS) || s.is(Blocks.ICE) || s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.DRIPSTONE_BLOCK) || s.is(Blocks.GLOW_LICHEN) || earth(s) || grown(c, s, at); }

    /** The generator lays beds, barrels and benches without telling the book the game keeps of them, and the game would complain of each one that goes. */
    private static void known(ServerLevel l, BlockPos p) {
        BlockState s = l.getBlockState(p); if (!PoiTypes.hasPoi(s)) return; var book = l.getPoiManager(); if (book.getType(p).isEmpty()) PoiTypes.forState(s).ifPresent(t -> book.add(p.immutable(), t));
    }

    /** One chunk; true if anything was changed. */
    static boolean mend(ServerLevel l, LevelChunk c) {
        Planet w = Planet.get(); ChunkPos at = c.getPos(); int x0 = at.getMinBlockX(), z0 = at.getMinBlockZ(), did = 0; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); BlockState air = Blocks.AIR.defaultBlockState();
        // What this plan has otherwise than the map 1.2.0 had it: lamps, posts and paving in the towns, and the level of a road's last stretch.
        // A column is changed only if every block of it that the plan has changed is still as the old plan left it, with nothing set on top.
        Integer mark = ((AttachmentTarget) c).getAttached(DONE); int from = mark == null ? 0 : Math.min(mark, Planet.NOW); boolean added = w.layout.added(at.x, at.z, from);
        if (added || w.layout.built(at.x, at.z) || from == 0 && w.layout.roads.regraded(at.x, at.z)) {
            short[][] both = w.both(at.x, at.z, from); short[] now = both[0], then = both[1];
            for (int k = 0; k < 256; k++) {
                int x = x0 + (k & 15), z = z0 + (k >> 4), lo = -1, hi = -1; boolean untouched = true;
                for (int y = 0; y < Geo.HEIGHT && untouched; y++) { int a = y << 8 | k; if (now[a] == then[a]) continue; if (lo < 0) lo = y; hi = y; BlockState have = c.getBlockState(p.set(x, Geo.MIN_Y + y, z)); untouched = left(c, have, then[a], p) || added && nature(c, have, p); }
                if (lo < 0 || !untouched) continue;
                if (hi + 1 < Geo.HEIGHT && !left(c, c.getBlockState(p.set(x, Geo.MIN_Y + hi + 1, z)), then[(hi + 1) << 8 | k], p) && !(added && nature(c, c.getBlockState(p), p))) continue;          // somebody has built on it
                for (int y = lo; y <= hi; y++) { int a = y << 8 | k; if (now[a] != then[a]) { known(l, p.set(x, Geo.MIN_Y + y, z)); l.setBlock(p, LoopGenerator.state(now[a]), FLAGS); } }
                // what grew on the old ground hangs in the air now, or stands on paving: grass goes at once, and a tree is felled so that its leaves fall by themselves
                for (int y = hi + 1; y < Math.min(Geo.HEIGHT, hi + 40); y++) {
                    if (now[y << 8 | k] != 0) break; BlockState s = c.getBlockState(p.set(x, Geo.MIN_Y + y, z)); if (s.isAir()) continue;
                    if (s.is(Blocks.SNOW) || grown(c, s, p)) l.setBlock(p, air, s.is(BlockTags.LOGS) ? Block.UPDATE_ALL : FLAGS); else break;
                }
                columns++; did++;
            }
        }
        // what has grown on the roads
        if (w.layout.roads.any(at.x, at.z)) for (int k = 0; k < 256; k++) {
            int x = x0 + (k & 15), z = z0 + (k >> 4); double[] r = w.layout.roads.by(x, z); if (r == null || r[0] > r[2] + Roads.VERGE) continue;
            int y = (int) Math.floor(r[1]);
            for (int q = Math.min(Geo.MAX_Y - 1, y + HEADROOM); q > Math.max(Geo.MIN_Y, y - 8); q--) {
                BlockState s = c.getBlockState(p.set(x, q, z)); if (s.isAir()) continue;
                if (grown(c, s, p)) { l.setBlock(p, air, FLAGS); grown++; did++; }
                else if (q <= y) break;                                             // the ground of the road or of its verge: nothing grows under it
            }
        }
        return did > 0;
    }

    /**
     * Has this block grown here by itself? Bamboo, leaves no hand has placed, creepers, grass, flowers, mushrooms and the like; and the wood of
     * a tree, but only where it touches nothing a builder would use: a branch over the road or a fallen trunk across it, never a wall of logs
     * with a door in it.
     */
    static boolean grown(ChunkAccess c, BlockState s, BlockPos at) {
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        Block b = s.getBlock();
        if (b instanceof LeavesBlock) return !s.getValue(LeavesBlock.PERSISTENT);
        if (s.is(BlockTags.LOGS)) return wild(c, at);
        return soft(s);
    }
    private static boolean soft(BlockState s) {
        Block b = s.getBlock();
        return b == Blocks.BAMBOO || b == Blocks.BAMBOO_SAPLING || b == Blocks.VINE || b == Blocks.SWEET_BERRY_BUSH || b == Blocks.COCOA || b == Blocks.BROWN_MUSHROOM || b == Blocks.RED_MUSHROOM
                || b == Blocks.MOSS_CARPET || b == Blocks.PALE_MOSS_CARPET || b == Blocks.SUGAR_CANE || b == Blocks.CACTUS || b == Blocks.PUMPKIN || b == Blocks.MELON || b == Blocks.BEE_NEST
                || b == Blocks.BROWN_MUSHROOM_BLOCK || b == Blocks.RED_MUSHROOM_BLOCK || b == Blocks.MUSHROOM_STEM || b == Blocks.HANGING_ROOTS || b == Blocks.MANGROVE_ROOTS || b == Blocks.MANGROVE_PROPAGULE
                || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.REPLACEABLE_BY_TREES) && s.getFluidState().isEmpty();
    }
    /** A log with nothing about it but air, other wood, leaves and the like; what is under it does not count, and neither does what lies in the next chunk. */
    private static boolean wild(ChunkAccess c, BlockPos at) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}}) {
            p.set(at.getX() + d[0], at.getY() + d[1], at.getZ() + d[2]); if (p.getX() >> 4 != cx || p.getZ() >> 4 != cz) continue;
            BlockState n = c.getBlockState(p); if (n.isAir() || n.is(BlockTags.LOGS) || n.getBlock() instanceof LeavesBlock || soft(n)) continue;
            return false;
        }
        return true;
    }

    /** Does a thing that has grown stand in the way? Bamboo, leaves and wood do; a creeper hanging down, grass and flowers do not: one walks and drives through them. */
    private static boolean bars(ChunkAccess c, BlockState s, BlockPos at) { return s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.CACTUS) || !s.getCollisionShape(c, at).isEmpty(); }
    /** What the last survey found on the roads, by name. */
    public static volatile String found = "";
    /**
     * How overgrown the roads of the loaded chunks about a point are: {chunks with a road, columns of road, things grown on them that stand in the
     * way, things grown within six blocks beside them, things grown on them that do not stand in the way}. Changes nothing.
     */
    public static int[] survey(ServerLevel l, int x, int z, int chunks) {
        Planet w = Planet.get(); int[] n = new int[5]; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); java.util.Map<String, Integer> names = new java.util.TreeMap<>();
        for (int dz = -chunks; dz <= chunks; dz++) for (int dx = -chunks; dx <= chunks; dx++) {
            int cx = (x >> 4) + dx, cz = (z >> 4) + dz; LevelChunk c = l.getChunkSource().getChunkNow(cx, cz); if (c == null || !w.layout.roads.any(cx, cz)) continue; boolean any = false;
            for (int k = 0; k < 256; k++) {
                int bx = (cx << 4) + (k & 15), bz = (cz << 4) + (k >> 4); double[] r = w.layout.roads.by(bx, bz); if (r == null || r[0] > r[2] + Roads.VERGE + 6) continue;
                boolean road = r[0] <= r[2] + Roads.VERGE; if (road) { n[1]++; any = true; } int y = (int) Math.floor(r[1]);
                for (int q = Math.min(Geo.MAX_Y - 1, y + HEADROOM); q > Math.max(Geo.MIN_Y, y - 8); q--) {
                    BlockState s = c.getBlockState(p.set(bx, q, bz)); if (s.isAir()) continue;
                    if (grown(c, s, p)) { if (!road) n[3]++; else { n[bars(c, s, p) ? 2 : 4]++; names.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath() + "@" + (q - y), 1, Integer::sum); } }
                    else if (q <= y) break;
                }
            }
            if (any) n[0]++;
        }
        StringBuilder sb = new StringBuilder(); int shown = 0; for (var e : names.entrySet()) { if (shown++ >= 12) break; sb.append(sb.length() > 0 ? "," : "").append(e.getKey()).append("x").append(e.getValue()); } found = sb.toString();
        return n;
    }
}
