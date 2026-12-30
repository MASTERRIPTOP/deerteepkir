package com.monolith.f35b.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads a building the way a soldier would: where the windows are, what the roof sees, which rooms are connected. */
public final class Posts {
    /** @param yaw the way to look from here  @param high on the roof or an upper floor */
    public record Post(BlockPos at, float yaw, double score, boolean high) { }

    static boolean glass(BlockState s) { return s.is(BlockTags.IMPERMEABLE) || s.is(Blocks.GLASS_PANE) || s.getBlock() instanceof StainedGlassPaneBlock; }

    /** Line of sight that is not stopped by window glass. */
    public static boolean sees(Level l, Entity who, Vec3 from, Vec3 to) {
        if (Smoke.hides(l, from, to)) return false;
        Vec3 a = from, d = to.subtract(from).normalize();
        for (int i = 0; i < 6; i++) {
            BlockHitResult h = l.clip(new ClipContext(a, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
            if (h.getType() == HitResult.Type.MISS) return true;
            if (!glass(l.getBlockState(h.getBlockPos()))) return h.getLocation().distanceToSqr(to) < 0.6;
            a = h.getLocation().add(d.scale(0.35));
            if (a.distanceToSqr(from) >= to.distanceToSqr(from)) return true;
        }
        return false;
    }

    /** The first window pane in the way is knocked out before anybody shoots through it. */
    public static void smash(ServerLevel l, Entity who, Vec3 from, Vec3 to) {
        BlockHitResult h = l.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
        if (h.getType() != HitResult.Type.MISS && h.getLocation().distanceToSqr(from) < 36 && glass(l.getBlockState(h.getBlockPos())) && l.getGameRules().get(GameRules.MOB_GRIEFING))
            l.destroyBlock(h.getBlockPos(), false, who);
    }

    private static double top(Level l, BlockPos p) { var s = l.getBlockState(p).getCollisionShape(l, p); return s.isEmpty() ? 0 : s.max(Direction.Axis.Y); }
    private static boolean open(Level l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        return s.getFluidState().isEmpty() && (top(l, p) <= 0.2 || DoorBlock.isWoodenDoor(s) || s.getBlock() instanceof DoorBlock && s.getValue(DoorBlock.OPEN));
    }
    private static boolean stand(Level l, BlockPos p) { double t = top(l, p.below()); return t > 0.4 && t <= 1 && open(l, p) && open(l, p.above()); }
    private static int sky(Level l, BlockPos p) { return l.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()); }

    /**
     * Is what lies over this room a roof, or the face of the earth over a cellar? Between storeys there is a floor of a block or two; where six blocks lie on one
     * another without a gap it is rock, and whoever is to hold the cellar has nothing to do on the grass above it.
     */
    private static boolean roof(Level l, int x, int z, int from, int to) {
        int run = 0; BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int y = from; y < to; y++) { if (top(l, q.set(x, y, z)) <= 0.4) run = 0; else if (++run > 5) return false; }
        return true;
    }

    public static List<Post> find(ServerLevel l, BlockPos flag, int radius, int want) {
        // rooms, stairs and doorways reachable from the flag
        BlockPos start = flag;
        for (int i = 0; i < 4 && !stand(l, start); i++) start = start.above();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        if (stand(l, start)) { seen.add(start); queue.add(start); }
        for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos p = start.relative(d); if (stand(l, p) && seen.add(p)) queue.add(p); }
        while (!queue.isEmpty() && seen.size() < 7000) {
            BlockPos p = queue.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = 1; dy >= -2; dy--) {
                BlockPos q = p.relative(d).above(dy);
                if (Math.abs(q.getX() - flag.getX()) > radius || Math.abs(q.getZ() - flag.getZ()) > radius || Math.abs(q.getY() - flag.getY()) > 40) continue;
                if (dy == 1 && !open(l, p.above(2)) || !stand(l, q)) continue;
                if (seen.add(q)) queue.add(q);
                break;
            }
        }
        List<BlockPos> inside = new ArrayList<>(), all = new ArrayList<>();
        java.util.Map<Long, Integer> columns = new java.util.HashMap<>();       // every column of the plan and its highest floor
        for (BlockPos p : seen) if (sky(l, p) > p.getY() + 2) { inside.add(p); columns.merge(BlockPos.asLong(p.getX(), 0, p.getZ()), p.getY(), Math::max); }
        boolean building = inside.size() >= 8;
        if (building) {
            all.addAll(inside);
            for (var c : columns.entrySet()) {                             // the roof over the rooms, even if no stairs lead there
                int x = BlockPos.getX(c.getKey()), z = BlockPos.getZ(c.getKey());
                BlockPos r = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
                if (r.getY() - flag.getY() < 45 && stand(l, r) && roof(l, x, z, c.getValue() + 2, r.getY())) all.add(r);
            }
        } else all.addAll(seen);                                           // an open position
        java.util.Collections.shuffle(all, new java.util.Random(flag.asLong()));
        if (all.size() > 1500) all = all.subList(0, 1500);

        List<Post> found = new ArrayList<>();
        for (BlockPos p : all) {
            if (l.getBlockState(p).getBlock() instanceof DoorBlock || p.distSqr(flag) < 3) continue;
            boolean roof = building && sky(l, p) <= p.getY();
            double best = -1; float yaw = 0;
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4, dx = -Math.sin(a), dz = Math.cos(a);
                int view = 0;
                for (; view < 32; view++) {
                    BlockPos q = BlockPos.containing(p.getX() + 0.5 + dx * (view + 1), p.getY() + 1.5, p.getZ() + 0.5 + dz * (view + 1));
                    BlockState s = l.getBlockState(q);
                    if (!glass(s) && top(l, q) > 0.2) break;
                }
                if (view < 7) continue;
                double s = view * 0.3 - (k % 2) * 1.5;
                if (k % 2 == 0) {
                    BlockPos q = p.offset((int) Math.round(dx), 0, (int) Math.round(dz));
                    if (top(l, q) > 0.4 && top(l, q) <= 1 && (glass(l.getBlockState(q.above())) || top(l, q.above()) <= 0.2)) s += 9;      // a sill or a parapet to hide behind
                    else if (roof) s -= 3;
                }
                if (s > best) { best = s; yaw = (float) Math.toDegrees(a); }
            }
            if (best < 0) continue;
            found.add(new Post(p, yaw, best + (roof ? 1.5 : building ? 2 : 0) + (p.getY() - flag.getY()) * 0.15, roof || p.getY() - flag.getY() >= 3));
        }
        List<Post> pick = new ArrayList<>();
        int[] facing = new int[8];
        while (pick.size() < want && !found.isEmpty()) {
            Post top = found.stream().max(Comparator.comparingDouble(q -> {
                double v = q.score - 2.6 * facing[Math.round(q.yaw / 45) & 7];
                for (Post o : pick) { double d = Math.sqrt(o.at.distSqr(q.at)); if (d < 2.5) v -= 20; else if (d < 6) v -= 5; }
                return v;
            })).get();
            found.remove(top);
            pick.add(top);
            facing[Math.round(top.yaw / 45) & 7]++;
        }
        for (int i = 0; pick.size() < want && i < 64; i++) {                 // nothing left to look out of: stand around the flag
            double a = i * 2.4, r = 2 + i * 0.12;
            BlockPos p = BlockPos.containing(flag.getX() + 0.5 + Math.sin(a) * r, flag.getY(), flag.getZ() + 0.5 + Math.cos(a) * r);
            if (stand(l, p) && pick.stream().noneMatch(o -> o.at.equals(p))) pick.add(new Post(p, (float) Math.toDegrees(-a), 0, false));
        }
        return pick;
    }

    private Posts() { }
}
