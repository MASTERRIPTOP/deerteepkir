package com.monolith.f35b.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The light of a headlamp. It is real light, of the game itself: where the beam ends, and at two places on its way, the air is made to shine
 * for as long as he looks there. So everybody sees it, shaders and all, it works under water, and monsters do not come where it falls.
 * The shining air cannot be touched, walked into or built on; anything may take its place.
 * It asks every three seconds whether a lamp still holds it, and goes out if none does: nothing is left burning after a crash.
 */
public final class Lamp {
    /** How far a beam goes in air and in water, blocks. */
    public static final double RANGE = 30, RANGE_WET = 14;
    private static final int ASK = 60;
    private record Spot(GlobalPos at, int level) { }
    private static final Map<UUID, List<Spot>> BEAMS = new HashMap<>();
    private static final Map<GlobalPos, Integer> HELD = new HashMap<>();

    private Lamp() { }

    /** Shining air, or shining water where the beam is under it. */
    public static class Glow extends LightBlock {
        public Glow(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
        @Override
        protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            if (HELD.containsKey(GlobalPos.of(l.dimension(), p))) l.scheduleTick(p, this, ASK);
            else l.setBlock(p, s.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 18);
        }
    }

    public static int lit(Player p) { List<Spot> b = BEAMS.get(p.getUUID()); return b == null ? 0 : b.size(); }
    /** For the tests: the brightest place of his beam, or null. */
    public static BlockPos end(Player p) { List<Spot> b = BEAMS.get(p.getUUID()); Spot best = null; if (b != null) for (Spot s : b) if (best == null || s.level > best.level) best = s; return best == null ? null : best.at.pos(); }

    /** Makes a place shine so brightly, if light can be there at all. */
    private static void shine(ServerLevel l, BlockPos p, int level) {
        BlockState now = l.getBlockState(p), want = null;
        if (now.isAir()) want = Kit.GLOW.defaultBlockState().setValue(LightBlock.LEVEL, level).setValue(LightBlock.WATERLOGGED, false);
        else if (now.is(Blocks.WATER) && now.getFluidState().isSource()) want = Kit.GLOW.defaultBlockState().setValue(LightBlock.LEVEL, level).setValue(LightBlock.WATERLOGGED, true);
        else if (now.is(Kit.GLOW)) want = now.setValue(LightBlock.LEVEL, level);
        if (want == null || want == now) return;
        l.setBlock(p, want, 18);
        if (!now.is(Kit.GLOW)) l.scheduleTick(p, Kit.GLOW, ASK);
    }
    private static Spot at(List<Spot> in, GlobalPos g) { for (Spot s : in) if (s.at.equals(g)) return s; return null; }
    private static void take(MinecraftServer server, Spot s) {
        Integer n = HELD.get(s.at);
        if (n != null && n > 1) { HELD.put(s.at, n - 1); return; }
        HELD.remove(s.at);
        ServerLevel l = server.getLevel(s.at.dimension());
        if (l == null || !l.isLoaded(s.at.pos())) return;                                       // it puts itself out when its place comes back
        BlockState now = l.getBlockState(s.at.pos());
        if (now.is(Kit.GLOW)) l.setBlock(s.at.pos(), now.getValue(LightBlock.WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 18);
    }

    static void clear(MinecraftServer server, UUID who) { List<Spot> b = BEAMS.remove(who); if (b != null) for (Spot s : b) take(server, s); }
    static void clearAll(MinecraftServer server) { for (UUID id : new ArrayList<>(BEAMS.keySet())) clear(server, id); HELD.clear(); }

    /** A place for light on the beam: the block itself if light can be there, else the one above it. */
    private static BlockPos room(ServerLevel l, Vec3 at) {
        BlockPos p = BlockPos.containing(at);
        for (int i = 0; i < 2; i++) {
            BlockState s = l.getBlockState(p);
            if (s.isAir() || s.is(Kit.GLOW) || s.is(Blocks.WATER) && s.getFluidState().isSource()) return p;
            p = p.above();
        }
        return null;
    }

    static void tick(ServerPlayer p, boolean on) {
        if (!(p.level() instanceof ServerLevel l)) return;
        if (!on) { if (BEAMS.containsKey(p.getUUID())) clear(l.getServer(), p.getUUID()); return; }
        if ((p.tickCount + p.getId()) % 3 != 0) return;
        Vec3 eye = p.getEyePosition(), dir = p.getLookAngle();
        double range = p.isEyeInFluid(FluidTags.WATER) ? RANGE_WET : RANGE;
        BlockHitResult h = l.clip(new ClipContext(eye, eye.add(dir.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double far = h.getType() == HitResult.Type.MISS ? range : Math.max(0.4, eye.distanceTo(h.getLocation()) - 0.6);
        List<Spot> want = new ArrayList<>(3);
        double[] d = far > 9 ? new double[]{far, far * 0.5, 1.6} : far > 3 ? new double[]{far, 1.6} : new double[]{far};
        for (int i = 0; i < d.length; i++) {
            BlockPos at = room(l, eye.add(dir.scale(d[i])));
            if (at == null) continue;
            int level = i == 0 ? (int) Math.max(8, Math.min(14, Math.round(15 - d[i] / 4.5))) : i == 1 && d.length == 3 ? 9 : 8;
            GlobalPos g = GlobalPos.of(l.dimension(), at.immutable());
            if (at(want, g) == null) want.add(new Spot(g, level));
        }
        List<Spot> have = BEAMS.getOrDefault(p.getUUID(), List.of());
        if (have.equals(want)) return;
        for (Spot s : want) {                                                                  // the new ones first, so that a place both lists name never goes dark
            Spot old = at(have, s.at);
            if (old == null) { HELD.merge(s.at, 1, Integer::sum); shine(l, s.at.pos(), s.level); }
            else if (old.level != s.level) shine(l, s.at.pos(), s.level);
        }
        for (Spot s : have) if (at(want, s.at) == null) take(l.getServer(), s);
        if (want.isEmpty()) BEAMS.remove(p.getUUID()); else BEAMS.put(p.getUUID(), want);
    }
}
