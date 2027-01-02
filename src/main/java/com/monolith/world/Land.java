package com.monolith.world;

import com.monolith.world.core.Geo;
import com.monolith.world.core.Planet;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Puts the land and the places of this map back where they have been blown up or dug away, round about whoever asks. The plan knows every block it has made. Out in the country
 * only a hole that lies open to the sky is closed, so caves and mines stay as they are; where the map has built something, whatever is missing of it comes back. A block somebody
 * has set there stays, and so do the gates, which move, and the places the Monolith guards.
 */
public final class Land {
    private Land() { }
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final class Job { final ArrayDeque<Long> chunks = new ArrayDeque<>(); final List<int[]> gates = new ArrayList<>(); int x, z, r, n, all; boolean look; CommandSourceStack who; }
    private static final ArrayDeque<Job> JOBS = new ArrayDeque<>();

    /** How many chunks there are to go through. What came of it is told when it is done. With {@code look} nothing is changed, only counted. */
    static int begin(CommandSourceStack who, ServerLevel l, int x, int z, int r, boolean look) {
        Job j = new Job(); j.who = who; j.x = x; j.z = z; j.r = r; j.look = look;
        for (Gates.Gate g : Gates.ALL.values()) for (Gates.Leaf f : g.leaves) { int dx = f.dx * f.steps, dz = f.dz * f.steps; j.gates.add(new int[]{Math.min(Math.min(f.x0, f.x1), Math.min(f.x0, f.x1) + dx), Math.min(f.y0, f.y1), Math.min(Math.min(f.z0, f.z1), Math.min(f.z0, f.z1) + dz), Math.max(Math.max(f.x0, f.x1), Math.max(f.x0, f.x1) + dx), Math.max(f.y0, f.y1), Math.max(Math.max(f.z0, f.z1), Math.max(f.z0, f.z1) + dz)}); }
        for (int cz = z - r >> 4; cz <= z + r >> 4; cz++) for (int cx = x - r >> 4; cx <= x + r >> 4; cx++) if (l.getChunkSource().getChunkNow(cx, cz) != null) j.chunks.add(ChunkPos.asLong(cx, cz));
        j.all = j.chunks.size(); JOBS.add(j); return j.all;
    }

    /** As many chunks in a tick as five thousandths of a second allow, and one at the least. */
    static void tick(MinecraftServer s) {
        Job j = JOBS.peek(); if (j == null) return; ServerLevel l = s.overworld(); long until = System.nanoTime() + 5_000_000L;
        do {
            Long k = j.chunks.poll();
            if (k == null) {
                JOBS.poll(); System.out.println("MWLAND " + (j.look ? "missing=" : "put=") + j.n + " chunks=" + j.all + " at " + j.x + " " + j.z + " r=" + j.r);
                String t = j.n == 0 ? "В " + j.r + " блоках земля карты цела" : j.look ? "В " + j.r + " блоках не хватает блоков карты: " + j.n + ". Вернуть: /mw land " + j.r : "Земля карты на месте, вернул блоков: " + j.n + ". Деревья и чужие постройки не трогал";
                j.who.sendSuccess(() -> Component.literal(t).withColor(0x4CD08C), false); return;
            }
            LevelChunk c = l.getChunkSource().getChunkNow(ChunkPos.getX(k), ChunkPos.getZ(k));
            if (c != null) try { j.n += chunk(l, c, j); } catch (RuntimeException e) { System.err.println("[monolith_world] the land of the chunk " + c.getPos() + ": " + e); }
        } while (System.nanoTime() < until);
    }

    private static int chunk(ServerLevel l, LevelChunk c, Job j) {
        Planet w = Planet.get(); ChunkPos at = c.getPos(); short[] now = w.chunk(at.x, at.z); boolean built = w.layout.built(at.x, at.z); int n = 0, x0 = at.getMinBlockX(), z0 = at.getMinBlockZ(); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int k = 0; k < 256; k++) {
            int x = x0 + (k & 15), z = z0 + (k >> 4); long dx = x - j.x, dz = z - j.z; if (dx * dx + dz * dz > (long) j.r * j.r || Ward.on(l) && Ward.at(x, z)) continue;
            int top = Geo.HEIGHT - 1; while (top >= 0 && now[top << 8 | k] == 0) top--; if (top < 0) continue;
            int low = 0; if (!built) { low = top + 1; while (low > 0 && now[low - 1 << 8 | k] != 0 && gone(c.getBlockState(p.set(x, Geo.MIN_Y + low - 1, z)), now[low - 1 << 8 | k])) low--; }
            for (int y = low; y <= top; y++) {
                short b = now[y << 8 | k]; if (b == 0 || built && !gone(c.getBlockState(p.set(x, Geo.MIN_Y + y, z)), b) || moves(j, x, Geo.MIN_Y + y, z)) continue;
                n++; if (!j.look) l.setBlock(p.set(x, Geo.MIN_Y + y, z), LoopGenerator.state(b), FLAGS);
            }
        }
        return n;
    }
    /** Nothing is left there of what the plan has: air, fire, glowing rock, water that has run in, snow that has fallen into the hole, weeds. */
    private static boolean gone(BlockState have, short plan) {
        BlockState want = LoopGenerator.state(plan); if (want.isAir() || have.getBlock() == want.getBlock()) return false;
        return have.isAir() || have.getBlock() instanceof BaseFireBlock || have.is(Blocks.MAGMA_BLOCK) || have.canBeReplaced() && !want.canBeReplaced() && want.getFluidState().isEmpty();
    }
    private static boolean moves(Job j, int x, int y, int z) { for (int[] g : j.gates) if (x >= g[0] && x <= g[3] && y >= g[1] && y <= g[4] && z >= g[2] && z <= g[5]) return true; return false; }
}
