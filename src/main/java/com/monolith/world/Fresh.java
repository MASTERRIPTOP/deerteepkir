package com.monolith.world;

import com.mojang.serialization.Codec;
import com.monolith.world.core.B;
import com.monolith.world.core.Geo;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Every three hours the world is as rich as on its first day: chests and crates are full again, ore stands in the walls of the mines and oil rock under the derricks, the fields
 * bear, garrisons are back where nobody else holds the place, and, more seldom, machines stand in the yards they were taken from. The hours are those of the clock (0, 3, 6 and so
 * on), so that everybody knows when. What a hand has put somewhere stays: a chest that somebody keeps his things in only gets what fits in beside them, and a block of ore is
 * only set where there is air.
 */
final class Fresh {
    private Fresh() { }
    /** The hour a chunk of a mine, an oil field or a farm was last brought up to; kept with the chunk. */
    private static final AttachmentType<Long> GROWN = AttachmentRegistry.createPersistent(WorldMod.id("grown"), Codec.LONG);
    /** Places whose ground gives something. */
    private static final Set<String> RICH = Set.of("mine", "oil", "rig", "farm", "village");
    private static final ArrayDeque<Long> QUEUE = new ArrayDeque<>();
    private static final List<Long> LATER = new ArrayList<>();
    static int chunks, blocks;
    private static long told;

    static void init() { ServerChunkEvents.CHUNK_LOAD.register((l, c) -> { if (period() > 0 && Conf.now.refill_ores && WorldMod.on(l) && rich(c.getPos())) QUEUE.add(c.getPos().toLong()); }); }
    static void forget() { QUEUE.clear(); LATER.clear(); told = 0; }

    /** From one hour of plenty to the next, in thousandths of a second; 0: never. */
    static long period() { return Conf.now.refill_hours <= 0 ? 0 : Math.max(60_000L, (long) (Conf.now.refill_hours * 3_600_000d)); }
    /** As people say it: 3, or 1.5. */
    static String hours() { double h = Conf.now.refill_hours; return h == Math.rint(h) ? String.valueOf((long) h) : String.valueOf(h); }
    static long next() { long p = period(); return p == 0 ? 0 : (System.currentTimeMillis() / p + 1) * p; }
    static String when() { return period() == 0 ? "Карта сама не обновляется (refill_hours: 0)." : "Ящики, руда и гарнизоны на карте обновятся через " + Events.span(next() - System.currentTimeMillis()) + ", дальше каждые " + Events.span(period()) + "."; }

    static void tick(MinecraftServer s) {
        ServerLevel l = s.overworld(); if (!WorldMod.on(l)) return; long p = period(); if (p == 0) return; int t = s.getTickCount();
        if (t % 20 == 13) {
            long now = System.currentTimeMillis(), hour = now / p * p, left = hour + p - now, warn = Math.min(p / 3, Math.max(0, Conf.now.refill_warn_minutes) * 60_000L);
            if (State.now.fresh <= 0) { State.now.fresh = hour; State.dirty = true; } else if (hour > State.now.fresh) renew(s, l, hour);
            if (warn > 0 && left <= warn && left > 5_000 && told != hour) { told = hour; Events.all(s, "Через " + Events.span(left) + " карта обновится: ящики, руда, нефть и гарнизоны.", 0x9FB4C4); }
        }
        if (Conf.now.refill_ores) grow(l, t);
    }
    /** The hour has come. */
    static void renew(MinecraftServer s, ServerLevel l, long hour) {
        State.now.fresh = hour; State.dirty = true; Events.all(s, "Карта обновилась: ящики снова полные, руда и нефть на месте, гарнизоны вернулись. Следующий раз через " + Events.span(period()) + ".", 0x4CD08C); System.out.println("[monolith_world] the map is made fresh");
        Brain.refills(l);
        if (Conf.now.refill_ores) for (Site x : Planet.get().layout.sites) if (RICH.contains(x.type)) { int r = (int) Math.hypot(x.hu, x.hv) + 16; for (int cz = x.z - r >> 4; cz <= x.z + r >> 4; cz++) for (int cx = x.x - r >> 4; cx <= x.x + r >> 4; cx++) if (l.getChunkSource().getChunkNow(cx, cz) != null) QUEUE.add(ChunkPos.asLong(cx, cz)); }
    }

    // ------------------------------------------------------------------ what grows in the ground
    private static boolean rich(ChunkPos c) { int x = c.getMiddleBlockX(), z = c.getMiddleBlockZ(); for (Site s : Planet.get().layout.near(x, z)) if (RICH.contains(s.type) && Math.abs(Geo.delta(s.x, x)) <= Math.max(s.hu, s.hv) + 10 && Math.abs(Geo.delta(s.z, z)) <= Math.max(s.hu, s.hv) + 10) return true; return false; }
    private static boolean[] grows = {};
    /** Which blocks of the plan come again: ores, oil rock and whatever is sown. */
    private static boolean[] grows() {
        int n = B.count(); if (grows.length == n) return grows; boolean[] g = new boolean[n]; for (int i = 0; i < n; i++) { String s = B.name(i).split("\\|")[0]; s = s.substring(s.indexOf(':') + 1); int k = s.indexOf('['); if (k > 0) s = s.substring(0, k); g[i] = s.endsWith("_ore") || s.startsWith("oil_rock") || Set.of("wheat", "carrots", "potatoes", "beetroots", "pumpkin", "melon", "sugar_cane").contains(s); }
        return grows = g;
    }
    /** A few chunks a tick, and none with somebody in it: he would not know what has struck him. */
    private static void grow(ServerLevel l, int t) {
        if (t % 200 == 77 && !LATER.isEmpty()) { QUEUE.addAll(LATER); LATER.clear(); } if (QUEUE.isEmpty()) return; long until = System.nanoTime() + 2_000_000L;
        while (System.nanoTime() < until) {
            Long k = QUEUE.poll(); if (k == null) return; int cx = ChunkPos.getX(k), cz = ChunkPos.getZ(k); LevelChunk c = l.getChunkSource().getChunkNow(cx, cz); if (c == null) continue; Long was = ((AttachmentTarget) c).getAttached(GROWN); if (was != null && was >= State.now.fresh || State.now.fresh <= 0) continue;
            if (!Mend.ready(l, cx, cz) || l.getNearestPlayer((cx << 4) + 8, Geo.SEA, (cz << 4) + 8, -1, e -> !e.isSpectator() && Math.abs(e.getX() - (cx << 4) - 8) < 22 && Math.abs(e.getZ() - (cz << 4) - 8) < 22) != null) { if (LATER.size() < 4096) LATER.add(k); continue; }
            try { int n = chunk(l, c); if (n > 0) { chunks++; blocks += n; } } catch (RuntimeException e) { System.err.println("[monolith_world] growing in the chunk " + c.getPos() + ": " + e); } ((AttachmentTarget) c).setAttached(GROWN, State.now.fresh); c.markUnsaved();
        }
    }
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static int chunk(ServerLevel l, LevelChunk c) {
        short[] plan = Planet.get().chunk(c.getPos().x, c.getPos().z); boolean[] g = grows(); int n = 0, x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ(); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
        for (int a = 0; a < plan.length; a++) {
            short b = plan[a]; if (b <= 0 || b >= g.length || !g[b]) continue; p.set(x0 + (a & 15), Geo.MIN_Y + (a >> 8), z0 + (a >> 4 & 15)); BlockState have = c.getBlockState(p), want = LoopGenerator.state(b); if (have == want) continue;
            if (want.getBlock() instanceof CropBlock) {
                if (!have.isAir() && have.getBlock() != want.getBlock()) continue; q.set(p.getX(), p.getY() - 1, p.getZ()); BlockState soil = c.getBlockState(q);
                if (!soil.is(Blocks.FARMLAND)) { if (!soil.is(Blocks.DIRT) && !soil.is(Blocks.GRASS_BLOCK)) continue; l.setBlock(q, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), FLAGS); }
            } else if (!have.isAir() && !have.is(Blocks.WATER) && !have.is(Blocks.LAVA)) continue;
            else if (!l.getEntities((Entity) null, new AABB(p), e -> e.blocksBuilding).isEmpty()) continue;
            l.setBlock(p, want, FLAGS); n++;
        }
        return n;
    }
}
