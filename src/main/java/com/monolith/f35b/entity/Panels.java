package com.monolith.f35b.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Glass blocks and panes in houses: a bullet cracks them and goes on. A window that has been shot out is there again some minutes later, so nobody loses his house. */
public final class Panels {
    /** @param at game time when it fell out */
    private record Gone(BlockPos pos, BlockState state, long at) {
        static final Codec<Gone> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("pos").forGetter(Gone::pos), BlockState.CODEC.fieldOf("state").forGetter(Gone::state), Codec.LONG.fieldOf("at").forGetter(Gone::at)).apply(i, Gone::new));
    }
    private static final AttachmentType<List<Gone>> GONE = AttachmentRegistry.create(MonolithF35B.id("glass_gone"), b -> b.persistent(Gone.CODEC.listOf()));
    private static final int BACK = 5 * 60 * 20;
    private static final Map<Long, long[]> HITS = new HashMap<>();
    /** The glass on the line that was asked about last, until it is known to have been a shot. Server thread only. */
    private static final List<BlockPos> ON = new ArrayList<>();
    private static ClipContext asked;
    private static Entity whose;
    private static long when;

    private Panels() { }
    public static void init() { ServerTickEvents.END_WORLD_TICK.register(Panels::tick); }

    /** Ordinary glass; tinted glass and our armoured glass hold. */
    public static boolean thin(BlockState s) {
        Block b = s.getBlock();
        if (b == Blocks.GLASS_PANE || b instanceof StainedGlassPaneBlock) return true;
        return b instanceof TransparentBlock && b != Blocks.TINTED_GLASS && !BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals("monolith_f35b");
    }
    private static boolean pane(BlockState s) { return !(s.getBlock() instanceof TransparentBlock); }
    /** Has a gun of the Zone in his hands, or is one of its gunmen. They look for their target themselves. */
    static boolean armed(Entity by) { return by instanceof LivingEntity e && armed(e); }
    private static boolean armed(LivingEntity e) { return e.getMainHandItem().getItem().getClass().getSimpleName().equals("GunItem") || e.getClass().getSimpleName().equals("GunnerEntity"); }

    /** Asked for every block on a line of whoever holds a gun. @return true when the bullet goes on behind it */
    public static boolean clear(ClipContext c, ClipContext.Block kind, CollisionContext who, BlockState s, BlockPos p, VoxelShape shape) {
        if (kind != ClipContext.Block.COLLIDER || !thin(s) || !(who instanceof EntityCollisionContext k) || !(k.getEntity() instanceof LivingEntity e) || !(e.level() instanceof ServerLevel l) || !armed(e)) return false;
        if (asked != c) { asked = c; whose = e; ON.clear(); when = l.getGameTime(); }
        if (shape.clip(c.getFrom(), c.getTo(), p) != null) ON.add(p.immutable());
        return true;
    }
    static void flush(ServerLevel l, Entity by, Vec3 from, Vec3 to) {
        if (ON.isEmpty()) return;
        List<BlockPos> all = List.copyOf(ON);
        boolean his = whose == by && when == l.getGameTime();                                // a gunman who only looks through a window does not break it
        ON.clear(); asked = null; whose = null;
        if (!his) return;
        double far = from.distanceTo(to) + 0.7;
        for (BlockPos p : all) if (Vec3.atCenterOf(p).distanceTo(from) <= far) shot(l, p, from, to, 1);
    }

    /** A bullet through this one. @param weight how many rifle bullets it is worth */
    public static void shot(ServerLevel l, BlockPos p, Vec3 from, Vec3 to, int weight) {
        BlockState s = l.getBlockState(p);
        if (!thin(s)) return;
        var hit = s.getShape(l, p).clip(from, to, p);
        Vec3 c = hit == null ? Vec3.atCenterOf(p) : hit.getLocation();
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), true, true, c.x, c.y, c.z, 8, 0.05, 0.05, 0.05, 0.06);
        l.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.6f, 1.5f + l.random.nextFloat() * 0.3f);
        if (War.safe(l, p) || !l.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        long key = p.asLong() ^ (long) l.dimension().identifier().hashCode() << 40, now = l.getGameTime();
        long[] n = HITS.get(key);
        if (n == null || now - n[1] > 1200) HITS.put(key, n = new long[2]);
        n[0] += weight; n[1] = now;
        int most = pane(s) ? 2 : 4, id = -7000000 - (int) (key ^ key >>> 21) % 1000000;
        if (n[0] < most) { l.destroyBlockProgress(id, p, (int) Math.min(9, 2 + 8 * n[0] / most)); return; }
        HITS.remove(key);
        l.destroyBlockProgress(id, p, -1);
        l.destroyBlock(p, false);
        gone(l, List.of(new Gone(p.immutable(), s, now)));
    }
    private static void gone(ServerLevel l, List<Gone> more) { List<Gone> all = new ArrayList<>(l.getAttachedOrElse(GONE, List.of())); all.addAll(more); l.setAttached(GONE, List.copyOf(all)); }

    /** The wave of an explosion blows windows in some way beyond what it tears down. */
    static void shock(ServerLevel l, Vec3 at, double radius) {
        if (radius < 1.6 || !l.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        double far = Math.min(13, radius * 2.0);
        BlockPos c = BlockPos.containing(at); int r = (int) Math.ceil(far);
        if (!l.hasChunksAt(c.offset(-r, 0, -r), c.offset(r, 0, r))) return;
        List<Gone> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (out.size() >= 90) break;
            BlockState s = l.getBlockState(p);
            if (s.isAir() || !thin(s)) continue;
            double d = Vec3.atCenterOf(p).distanceTo(at);
            if (d > far || d > far * 0.6 && l.random.nextDouble() > (far - d) / (far * 0.4) || War.safe(l, p)) continue;
            out.add(new Gone(p.immutable(), s, l.getGameTime()));
        }
        if (out.isEmpty()) return;
        for (int i = 0; i < out.size(); i++) {
            Gone g = out.get(i); Vec3 v = Vec3.atCenterOf(g.pos);
            l.setBlock(g.pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (i < 24) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, g.state), true, true, v.x, v.y, v.z, 12, 0.3, 0.3, 0.3, 0.08);
            if (i < 3) l.playSound(null, v.x, v.y, v.z, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.6f, 0.75f + i * 0.12f);
        }
        gone(l, out);
    }
    /** Something it can sit in is still there. */
    private static boolean held(ServerLevel l, BlockPos p) { for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) if (!l.getBlockState(p.relative(d)).canBeReplaced()) return true; return false; }

    private static void tick(ServerLevel l) {
        long now = l.getGameTime();
        if (now % 100 != 7) return;
        if (HITS.size() > 400) HITS.values().removeIf(v -> now - v[1] > 1200);
        List<Gone> all = l.getAttached(GONE);
        if (all == null || all.isEmpty()) return;
        List<Gone> keep = new ArrayList<>();
        for (Gone g : all) {
            if (now - g.at < BACK || !l.isLoaded(g.pos) || !l.getEntitiesOfClass(LivingEntity.class, new AABB(g.pos)).isEmpty()) { keep.add(g); continue; }
            if (!l.getBlockState(g.pos).canBeReplaced() || !held(l, g.pos) && all.stream().noneMatch(q -> q != g && q.pos.distManhattan(g.pos) == 1 && held(l, q.pos))) continue;      // somebody has put something else there, or the wall is gone
            l.setBlock(g.pos, Block.updateFromNeighbourShapes(g.state, l, g.pos), Block.UPDATE_ALL);
            l.playSound(null, g.pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.7f, 1f);
        }
        if (keep.size() != all.size()) l.setAttached(GONE, List.copyOf(keep));
    }
}
