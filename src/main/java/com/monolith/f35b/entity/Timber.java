package com.monolith.f35b.entity;

import com.monolith.f35b.physics.V3;
import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A tree that is knocked over falls, the whole of it and away from whoever has hit it: slowly at first, then faster, and it lies where its top meets the ground.
 * For that second and a half its blocks are pictures that turn about its foot; what it was made of lies along it afterwards, or goes into the body of the bulldozer.
 */
public final class Timber {
    private static final int LOGS = 240, LEAVES = 700, SHOWN = 180, AT_ONCE = 6;
    private static final String TAG = "ml_timber";
    private static final Random RND = new Random();

    private record Bit(Display.BlockDisplay e, Vector3f at) { }
    private static final class Falling {
        ServerLevel l; double x, y, z; V3 dir; Vector3f axis; double tall, a = 0.05, w; int t, lies = -1; BlockState wood, leaf; final List<Bit> bits = new ArrayList<>(); final List<ItemStack> got = new ArrayList<>();
        /** A point of the trunk, so high above the foot when it stood. */
        V3 at(double up) { return new V3(x + dir.x * Math.sin(a) * up, y + Math.cos(a) * up, z + dir.z * Math.sin(a) * up); }
    }
    private static final List<Falling> ALL = new ArrayList<>();
    /** For the trials: how many trees have been felled. */
    public static int felled;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(s -> { for (int i = ALL.size() - 1; i >= 0; i--) if (!tick(ALL.get(i))) ALL.remove(i); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { for (Falling f : ALL) for (Bit b : f.bits) b.e.discard(); ALL.clear(); });
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e instanceof Display.BlockDisplay && e.getTags().contains(TAG) && e.tickCount == 0 && !fresh) e.discard(); });      // left over from a server that was cut off in the middle
    }
    private static boolean fresh;

    /**
     * @param way  where he who hits it is going
     * @param into takes what the tree gives, as much as he has room for, and leaves the rest in the stack; null: it lies on the ground
     * @return false if this is no tree, or nobody may fell it here
     */
    public static boolean fell(ServerLevel l, BlockPos hit, V3 way, double push, Player who, Consumer<ItemStack> into) {
        BlockState s0 = l.getBlockState(hit); if (!s0.is(BlockTags.LOGS)) return false;
        BlockPos foot = hit; while (l.getBlockState(foot.below()).is(BlockTags.LOGS) && hit.getY() - foot.getY() < 40) foot = foot.below();
        // the wood that hangs together, from the foot up
        Set<BlockPos> logs = new HashSet<>(); ArrayDeque<BlockPos> q = new ArrayDeque<>(); logs.add(foot); q.add(foot); int low = 0, top = foot.getY();
        while (!q.isEmpty()) {
            BlockPos p = q.poll(); top = Math.max(top, p.getY()); if (p.getY() <= foot.getY() + 1) low++;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -1; k <= 1; k++) {
                BlockPos n = p.offset(i, j, k); if (n.getY() < foot.getY() || Math.abs(n.getX() - foot.getX()) > 9 || Math.abs(n.getZ() - foot.getZ()) > 9 || logs.contains(n) || !l.getBlockState(n).is(BlockTags.LOGS)) continue;
                if (logs.size() >= LOGS) return false; logs.add(n); q.add(n);
            }
        }
        if (low > 9 || top - foot.getY() < 2) return false;                                                       // the wall of a cabin, a pile of wood
        // and the leaves about it, but not those of its neighbour
        Map<BlockPos, Integer> leaves = new HashMap<>(); for (BlockPos p : logs) q.add(p);
        while (!q.isEmpty() && leaves.size() < LEAVES) {
            BlockPos p = q.poll(); int far = leaves.getOrDefault(p, 0); if (far >= 5) continue;
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d); if (leaves.containsKey(n) || logs.contains(n) || n.getY() < foot.getY() || !l.getBlockState(n).is(BlockTags.LEAVES)) continue;
                if (far >= 1 && others(l, n, logs)) continue; leaves.put(n, far + 1); q.add(n);
            }
        }
        if (leaves.size() < 5) return false;
        if (who != null) for (BlockPos p : logs) if (!l.mayInteract(who, p) || !PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(l, who, p, l.getBlockState(p), null)) return false;

        Falling f = new Falling(); double n = Math.max(1e-6, Math.hypot(way.x, way.z)); f.l = l; f.dir = new V3(way.x / n, 0, way.z / n); f.axis = new Vector3f((float) f.dir.z, 0, (float) -f.dir.x);
        f.x = foot.getX() + 0.5 + f.dir.x * 0.5; f.y = foot.getY(); f.z = foot.getZ() + 0.5 + f.dir.z * 0.5; f.tall = Math.max(3, top + 1 - foot.getY()); f.w = Math.max(0.3, Math.min(1.6, push / (0.45 * f.tall))); f.wood = l.getBlockState(foot);
        List<BlockPos> show = new ArrayList<>(); List<BlockPos> crown = new ArrayList<>();
        for (BlockPos p : leaves.keySet()) { boolean out = false; for (Direction d : Direction.values()) { BlockPos o = p.relative(d); if (!leaves.containsKey(o) && !logs.contains(o)) out = true; } if (out) crown.add(p); if (f.leaf == null) f.leaf = l.getBlockState(p); }
        Collections.shuffle(crown, RND); for (BlockPos p : logs) if (show.size() < SHOWN / 2) show.add(p); for (BlockPos p : crown) if (show.size() < SHOWN) show.add(p);
        Map<BlockPos, BlockState> was = new HashMap<>(); for (BlockPos p : show) was.put(p, l.getBlockState(p));
        // what it gives: the wood, and of the leaves a handful
        int some = 0; for (BlockPos p : logs) gather(f.got, Block.getDrops(l.getBlockState(p), l, p, null, who, new ItemStack(Items.IRON_AXE))); for (BlockPos p : leaves.keySet()) { if (some++ >= 24) break; gather(f.got, Block.getDrops(l.getBlockState(p), l, p, null, who, ItemStack.EMPTY)); }
        for (BlockPos p : leaves.keySet()) l.removeBlock(p, false); for (BlockPos p : logs) l.removeBlock(p, false);
        if (into != null) { for (ItemStack s : f.got) into.accept(s); f.got.removeIf(ItemStack::isEmpty); }
        felled++; l.playSound(null, f.x, f.y + 1, f.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 2f, 0.5f); l.playSound(null, f.x, f.y + 1, f.z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 0.5f, 0.7f);
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, f.wood), f.x, f.y + 0.6, f.z, 24, 0.3, 0.4, 0.3, 0.1);
        if (ALL.size() >= AT_ONCE) { f.a = Math.PI / 2; down(f); return true; }                                   // a whole wood at once: the rest simply lie
        fresh = true;
        try {
            for (Map.Entry<BlockPos, BlockState> e : was.entrySet()) {
                Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(l, EntitySpawnReason.COMMAND); if (d == null) continue; BlockPos p = e.getKey();
                Bit b = new Bit(d, new Vector3f((float) (p.getX() - f.x), (float) (p.getY() - f.y), (float) (p.getZ() - f.z))); d.setBlockState(e.getValue()); d.setViewRange(1.6f); d.addTag(TAG); d.setPos(f.x, f.y, f.z); turn(f, b); l.addFreshEntity(d); f.bits.add(b);
            }
        } finally { fresh = false; }
        ALL.add(f); return true;
    }
    /** Wood that is not of this tree within two blocks. */
    private static boolean others(ServerLevel l, BlockPos p, Set<BlockPos> own) { for (BlockPos o : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, 1, 2))) if (l.getBlockState(o).is(BlockTags.LOGS) && !own.contains(o)) return true; return false; }
    private static void gather(List<ItemStack> all, List<ItemStack> more) { next: for (ItemStack s : more) { for (ItemStack o : all) if (ItemStack.isSameItemSameComponents(o, s) && o.getCount() + s.getCount() <= o.getMaxStackSize()) { o.grow(s.getCount()); continue next; } if (!s.isEmpty()) all.add(s.copy()); } }

    private static void turn(Falling f, Bit b) {
        Quaternionf q = new Quaternionf().rotationAxis((float) f.a, f.axis); b.e.setTransformation(new Transformation(q.transform(new Vector3f(b.at)), q, new Vector3f(1, 1, 1), new Quaternionf()));
    }
    private static boolean solid(ServerLevel l, V3 p) { BlockPos b = BlockPos.containing(p.x, p.y, p.z); BlockState s = l.getBlockState(b); return !s.isAir() && !s.is(BlockTags.LEAVES) && !s.getCollisionShape(l, b).isEmpty(); }
    private static boolean tick(Falling f) {
        f.t++;
        if (f.lies >= 0) { if (f.t < f.lies) return true; for (Bit b : f.bits) b.e.discard(); return false; }
        for (int k = 0; k < 2; k++) { f.w += 1.5 * 9.81 / f.tall * Math.sin(f.a) * 0.025 * 1.25; f.a += f.w * 0.025; }
        boolean down = f.a >= Math.PI / 2; if (f.a > 0.35) for (double k : new double[]{0.45, 0.7, 0.95}) if (solid(f.l, f.at(f.tall * k))) down = true; f.a = Math.min(f.a, Math.PI / 2);
        if (down || f.t % 2 == 0) for (Bit b : f.bits) { b.e.setTransformationInterpolationDelay(0); b.e.setTransformationInterpolationDuration(2); turn(f, b); }
        if (f.t % 6 == 3) { V3 p = f.at(f.tall * 0.8); f.l.playSound(null, p.x, p.y, p.z, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 1.2f, 0.6f); if (f.leaf != null) f.l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, f.leaf), p.x, p.y, p.z, 8, 1.2, 0.8, 1.2, 0.05); }
        if (!down) return f.t < 200; down(f); f.lies = f.t + 3; return true;
    }
    /** It lies: the thud, leaves flying, the wood along the line of the trunk. */
    private static void down(Falling f) {
        V3 mid = f.at(f.tall * 0.6); f.l.playSound(null, mid.x, mid.y, mid.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 2.5f, 0.45f); f.l.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GENERIC_BIG_FALL, SoundSource.BLOCKS, 1.5f, 0.5f); f.l.playSound(null, mid.x, mid.y, mid.z, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 2f, 0.5f);
        for (double k = 0.1; k <= 1; k += 0.15) { V3 p = f.at(f.tall * k); f.l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, f.wood), p.x, p.y + 0.3, p.z, 6, 0.3, 0.2, 0.3, 0.1); if (k > 0.4 && f.leaf != null) f.l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, f.leaf), p.x, p.y + 0.5, p.z, 22, 1.4, 0.6, 1.4, 0.15); }
        int i = 0; for (ItemStack s : f.got) { V3 p = f.at(f.tall * (0.2 + 0.75 * ((i++ * 0.37) % 1))); Block.popResource(f.l, BlockPos.containing(p.x, p.y + 0.6, p.z), s); }
        f.got.clear();
    }
    private Timber() { }
}
