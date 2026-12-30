package com.monolith.f35b.army;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;

/** What the land is like about a base: read a little in every tick, thought about beside the game. Shared by those who march and those who drive. */
final class Survey implements Beat.Ground {
    final int x0, z0, w, d; final int[] top; final float[] cost; int done;
    Survey(int x0, int z0, int x1, int z1) { this.x0 = x0; this.z0 = z0; w = x1 - x0 + 1; d = z1 - z0 + 1; top = new int[w * d]; cost = new float[w * d]; }
    boolean read(ServerLevel l, int many) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int e = Math.min(top.length, done + many); done < e; done++) {
            int x = x0 + done % w, z = z0 + done / w; if (!l.hasChunk(x >> 4, z >> 4)) return false; int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); top[done] = NONE; cost[done] = 1;
            for (int k = 0; k < 2; k++, y--) if (stands(l, p.set(x, y, z))) { top[done] = y; BlockState under = l.getBlockState(p.set(x, y - 1, z)), in = l.getBlockState(p.set(x, y, z)); cost[done] = under.getBlock() instanceof FarmBlock || in.getBlock() instanceof CropBlock ? 6 : road(under) ? 0.6f : in.getBlock() instanceof BushBlock ? 1.3f : 1; break; }
        }
        return done >= top.length;
    }
    private static boolean stands(ServerLevel l, BlockPos p) { double t = high(l, p.below()); return t > 0.4 && t <= 1 && free(l, p) && free(l, p.above()); }
    static double high(ServerLevel l, BlockPos p) { var s = l.getBlockState(p).getCollisionShape(l, p); return s.isEmpty() ? 0 : s.max(Direction.Axis.Y); }
    private static boolean free(ServerLevel l, BlockPos p) { return l.getBlockState(p).getFluidState().isEmpty() && high(l, p) <= 0.2; }
    private static boolean road(BlockState s) { String n = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); return n.contains("concrete") || n.contains("path") || n.contains("gravel") || n.contains("asphalt") || n.contains("cobble") || n.endsWith("bricks") || n.contains("polished") || n.contains("smooth_stone"); }
    /** What cannot be reached from the greater part of the land, roofs above all, is nobody's way. */
    void clean() {
        int[] of = new int[top.length]; int best = 0, most = 0, n = 0; ArrayDeque<Integer> q = new ArrayDeque<>();
        for (int i = 0; i < top.length; i++) { if (top[i] == NONE || of[i] != 0) continue; int c = ++n, many = 0; of[i] = c; q.add(i); while (!q.isEmpty()) { int k = q.poll(), x = k % w, z = k / w; many++; for (int s = 0; s < 4; s++) { int a = x + (s == 0 ? 1 : s == 1 ? -1 : 0), b = z + (s == 2 ? 1 : s == 3 ? -1 : 0); if (a < 0 || b < 0 || a >= w || b >= d) continue; int j = b * w + a; if (of[j] == 0 && top[j] != NONE && Math.abs(top[j] - top[k]) <= 1) { of[j] = c; q.add(j); } } } if (many > most) { most = many; best = c; } }
        for (int i = 0; i < top.length; i++) if (of[i] != best) top[i] = NONE;
    }
    /**
     * The same land for something as wide as a tank: a place counts only if there is ground two blocks round it too, without a step in it that is higher than a block.
     * Where there are not three, it costs more, and so does whatever is uneven: a machine keeps away from walls as long as it can.
     */
    Survey wide() {
        Survey s = new Survey(x0, z0, x0 + w - 1, z0 + d - 1); s.done = top.length; java.util.Arrays.fill(s.top, NONE);
        for (int z = 3; z < d - 3; z++) for (int x = 3; x < w - 3; x++) { int i = z * w + x; if (top[i] == NONE || !even(i, 2)) continue; int rough = 0; for (int q = -2; q <= 2; q++) for (int p = -2; p <= 2; p++) rough += Math.abs(top[i + q * w + p] - top[i]); s.top[i] = top[i]; s.cost[i] = Math.min(9, cost[i] * (even(i, 3) ? 1 : 2.6f) * (1 + 0.05f * rough)); }
        return s;
    }
    private boolean even(int i, int r) {
        for (int z = -r; z <= r; z++) for (int x = -r; x <= r; x++) { int j = i + z * w + x, h = top[j]; if (h == NONE || x < r && top[j + 1] != NONE && Math.abs(top[j + 1] - h) > 1 || z < r && top[j + w] != NONE && Math.abs(top[j + w] - h) > 1) return false; } return true;
    }
    @Override public int at(int x, int z, int near) { x -= x0; z -= z0; return x < 0 || z < 0 || x >= w || z >= d ? NONE : top[z * w + x]; }
    @Override public float cost(int x, int y, int z) { x -= x0; z -= z0; return x < 0 || z < 0 || x >= w || z >= d ? 9 : cost[z * w + x]; }
}
