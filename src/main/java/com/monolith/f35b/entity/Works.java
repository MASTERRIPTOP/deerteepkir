package com.monolith.f35b.entity;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.oil.Fuel;
import com.monolith.f35b.oil.Oil;
import com.monolith.f35b.oil.PlantEntity;
import com.monolith.f35b.physics.Pickup;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rigid;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.entity.PickupEntity.*;

/** The machines that dig, level, lift, plough, reap, bridge and put out fires: what their tools do to the world. */
public final class Works {
    /** Speed of the water at the nozzle, m/s. */
    public static final double JET = 31;
    private static final Both<PickupEntity> CRANES = new Both<>();
    private static final Map<Block, Item> SEED = Map.of(Blocks.WHEAT, Items.WHEAT_SEEDS, Blocks.CARROTS, Items.CARROT, Blocks.POTATOES, Items.POTATO, Blocks.BEETROOTS, Items.BEETROOT_SEEDS);

    /** No faster than this, m/s: the tool is in the ground, the body is up, the load swings. */
    static double cap(PickupEntity t) {
        float d = t.vis[TOOL];
        return switch (t.spec.role) {
            case Pickup.DOZE, Pickup.SCOOP -> d > 0.4f ? 2.6 : 1e9;
            case Pickup.PLOUGH, Pickup.REAP -> d > 0.4f ? 3.4 : 1e9;
            case Pickup.TRENCH -> d > 0.4f ? 1.5 : 1e9;
            case Pickup.TIP -> d > 0.1f ? 1.2 : 1e9;
            case Pickup.BRIDGE -> d > 0.02f && d < 0.98f ? 0.05 : 1e9;
            case Pickup.LIFT -> t.patient() != null ? 1.6 : 1e9;
            default -> 1e9;
        };
    }

    /** The driver has pressed the key of the tool. */
    static void order(PickupEntity t, Player p) {
        ServerLevel l = (ServerLevel) t.level();
        switch (t.spec.role) {
            case Pickup.DOZE, Pickup.SCOOP, Pickup.PLOUGH, Pickup.REAP, Pickup.TRENCH -> { t.down = !t.down; t.playSound(MonolithF35B.SND_SERVO, 0.8f, 0.7f); say(p, t.down ? "tool_down" : "tool_up"); }
            case Pickup.TIP -> { if (t.trunk.isEmpty()) say(p, "tip_empty"); else { t.down = true; t.playSound(MonolithF35B.SND_SERVO, 0.9f, 0.6f); } }
            case Pickup.BRIDGE -> bridge(t, l, p);
            case Pickup.HOME -> {
                if (!(p instanceof ServerPlayer s)) return;
                s.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(l.dimension(), BlockPos.containing(t.getX(), t.getY() - t.spec.cg + 0.3, t.getZ()).relative(net.minecraft.core.Direction.fromYRot(t.getYRot() + 90), 3), t.getYRot(), 0), true), false);
                say(p, "home_set"); t.playSound(SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 0.5f, 1.4f);
            }
            default -> { }
        }
    }

    static void say(Entity p, String k, Object... a) { if (p instanceof Player q) q.displayClientMessage(Component.translatable("hud.monolith_f35b." + k, a), true); }
    private static void tell(PickupEntity t, String k, Object... a) { Entity d = t.in(0); if (d != null) say(d, k, a); }

    static void tick(PickupEntity t, ServerLevel l) {
        Pickup.Spec k = t.spec;
        float was = t.vis[TOOL];
        if (k.slow > 0) t.vis[TOOL] = Math.max(0, Math.min(1, was + (float) ((t.down ? 1 : -1) * 0.05 / k.slow)));
        t.vis[BUSY] = 0;
        boolean manned = t.in(0) instanceof LivingEntity;
        double v = t.st.forwardSpeed();
        switch (k.role) {
            case Pickup.DIG -> { if (manned) dig(t, l); }
            case Pickup.DOZE -> { if (manned && t.vis[TOOL] > 0.9f && v > 0.05) doze(t, l, 4, true); }
            case Pickup.SCOOP -> { if (manned && t.vis[TOOL] > 0.9f && v > 0.05) doze(t, l, 2, false); 
                if (t.tickCount % 4 == 0) t.vis[BUCKET] = t.vis[TOOL] < 0.2f && t.st.vel.len() <= 1 && !t.trunk.isEmpty() && lorry(t, l, t.at(0, 1.5, k.edge - 1.2), 2.6) != null ? 1 : 0;      // it is carried low, so that the road is seen over it, and goes up over a lorry
                t.vis[ARM] += Math.max(-0.05f, Math.min(0.05f, t.vis[BUCKET] - t.vis[ARM])); if (t.vis[ARM] > 0.95f && t.tickCount % 4 == 0) pour(t, l);
            }
            case Pickup.PLOUGH -> { if (manned && t.vis[TOOL] > 0.9f && v > 0.15) plough(t, l); }
            case Pickup.REAP -> { if (manned && t.vis[TOOL] > 0.9f) { t.vis[BUSY] = 1; if (v > 0.1) reap(t, l); } }
            case Pickup.TRENCH -> { if (manned && t.vis[TOOL] > 0.9f) { t.vis[BUSY] = 1; if (v > 0.1) trench(t, l); } }
            case Pickup.BRIDGE -> { if (was < 1 && t.vis[TOOL] >= 1) lay(t, l); }
            case Pickup.TIP -> tip(t, l);
            case Pickup.LIFT -> lift(t, l, manned);
            case Pickup.FUEL -> tanker(t, l);
            case Pickup.HOSE -> { if (t.tickCount % 10 == 0 && t.vis[LOAD] < 1 && wetNear(t, l)) t.vis[LOAD] = Math.min(1, t.vis[LOAD] + 0.03f); }
            case Pickup.TAXI -> meter(t);
            default -> { }
        }
        if (k.role == Pickup.DIG || k.role == Pickup.DOZE || k.role == Pickup.SCOOP || k.role == Pickup.TIP || k.role == Pickup.TRENCH) if (t.tickCount % 10 == 0) t.vis[LOAD] = full(t);
    }

    // ------------------------------------------------------------------ the load
    private static float full(PickupEntity t) { double n = 0; for (ItemStack s : t.trunk.getItems()) if (!s.isEmpty()) n += s.getCount() / (double) s.getMaxStackSize(); return (float) (n / Math.max(1, t.trunk.getContainerSize())); }
    /** Puts what fits into the body; true if all of it went in. */
    private static boolean load(PickupEntity t, ItemStack s) { ItemStack rest = t.trunk.addItem(s); s.setCount(rest.getCount()); return rest.isEmpty(); }
    private static int find(PickupEntity t, Item i) { for (int k = 0; k < t.trunk.getContainerSize(); k++) if (t.trunk.getItem(k).is(i)) return k; return -1; }
    /** A lorry that waits within reach with room to spare: earth goes straight into it. */
    private static PickupEntity lorry(PickupEntity t, ServerLevel l, V3 at, double far) {
        PickupEntity best = null; double d = 1e9;
        for (PickupEntity o : l.getEntitiesOfClass(PickupEntity.class, new AABB(at.x - far, at.y - far, at.z - far, at.x + far, at.y + far, at.z + far), o -> o != t && !o.isRemoved() && (o.spec.role == Pickup.TIP || t.spec.role == Pickup.SCOOP && o.spec.trunk >= 27)))
            if (full(o) < 0.98f) { double q = o.distanceToSqr(at.x, at.y, at.z) * (o.spec.role == Pickup.TIP ? 0.1 : 1); if (q < d) { d = q; best = o; } }
        return best;
    }

    /** Takes one block out of the world. 0: nothing there, 1: done, -1: too hard, a chest or somebody else's land, 2: no room for it. */
    private static int cut(PickupEntity t, ServerLevel l, BlockPos p, PickupEntity into, boolean loud) {
        BlockState s = l.getBlockState(p);
        if (s.isAir() || !s.getFluidState().isEmpty() && s.liquid()) return 0;
        float h = s.getDestroySpeed(l, p);
        if (h < 0 || h > 6 || s.hasBlockEntity()) return -1;
        Player who = t.in(0) instanceof Player q ? q : null;
        if (who == null || !l.mayInteract(who, p) || !PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(l, who, p, s, null)) return -1;
        boolean spill = full(t) > 0.985f && into == null; if (spill && t.spec.role != Pickup.DOZE) return 2;
        List<ItemStack> got = Block.getDrops(s, l, p, null, who, new ItemStack(Items.DIAMOND_PICKAXE));
        if (loud) l.levelEvent(2001, p, Block.getId(s));
        l.removeBlock(p, false);
        if (spill) { if (!heap(s) || h > 2.5f) for (ItemStack i : got) Block.popResource(l, p, i); return 1; }
        for (ItemStack i : got) { if (into != null && load(into, i)) continue; if (!load(t, i)) Block.popResource(l, p, i); }
        return 1;
    }
    private static boolean put(PickupEntity t, ServerLevel l, BlockPos p, BlockState s) {
        if (!l.getBlockState(p).canBeReplaced() || t.in(0) instanceof ServerPlayer q && !War.mayPut(q, l, p)) return false;
        return l.setBlock(p, s, 3);
    }
    /** Something to fill a hole with. */
    private static int soil(PickupEntity t) {
        for (int k = 0; k < t.trunk.getContainerSize(); k++) if (t.trunk.getItem(k).getItem() instanceof BlockItem b && heap(b.getBlock().defaultBlockState())) return k;
        return -1;
    }
    private static boolean heap(BlockState s) { return !s.hasBlockEntity() && s.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }

    private static V3 flat(V3 v) { double n = Math.max(1e-6, Math.hypot(v.x, v.z)); return new V3(v.x / n, 0, v.z / n); }
    /** Ground under the wheels: the level of the first block that stands on it. */
    private static int level(PickupEntity t) { return (int) Math.floor(t.getY() - t.spec.cg + 0.35); }
    private static BlockPos spot(PickupEntity t, V3 f, double right, double back, int y) { return new BlockPos((int) Math.floor(t.getX() - f.x * back - f.z * right), y, (int) Math.floor(t.getZ() - f.z * back + f.x * right)); }

    // ------------------------------------------------------------------ digging
    /** Angles of boom, stick and bucket that bring the teeth to a point {@code ahead} of the shoulder and {@code up} above it. */
    static double[] reach(double[] a, double ahead, double up) {
        double L1 = a[2], L2 = a[3], w = up + a[4] * 0.85, d = Math.max(Math.abs(L1 - L2) + 0.35, Math.min(L1 + L2 - 0.05, Math.hypot(ahead, w))), base = Math.atan2(w, ahead);
        double boom = Math.max(-0.6, Math.min(1.30, base + Math.acos(Math.max(-1, Math.min(1, (L1 * L1 + d * d - L2 * L2) / (2 * L1 * d))))));
        double ez = L1 * Math.cos(boom), ey = L1 * Math.sin(boom), stick = Math.atan2(d * Math.sin(base) - ey, d * Math.cos(base) - ez) - boom;
        stick = Math.max(-2.65, Math.min(-0.15, Math.IEEEremainder(stick, 2 * Math.PI)));
        return new double[]{boom, stick, -1.75 - boom - stick};
    }
    private static float turn(float from, double to, double rate) { return (float) (from + Math.max(-rate, Math.min(rate, to - from))); }

    private static void dig(PickupEntity t, ServerLevel l) {
        Pickup.Spec k = t.spec; float[] v = t.vis;
        if (t.aimed == null) return;
        V3 p = t.at(0, k.arm[0], k.pivotZ), d = t.st.q.inv(new V3(t.aimed.x, t.aimed.y, t.aimed.z).sub(p));
        double az = Math.atan2(-d.x, -d.z), out = Math.max(1.6, Math.hypot(d.x, d.z) - k.arm[1]), top = k.arm[2] + k.arm[3];
        boolean near = Math.hypot(out, d.y) < top + 0.6;
        double curl = t.trigger && near ? 0.35 * Math.sin(t.tickCount * 0.45) : 0;
        double[] a = reach(k.arm, Math.min(out, top - 0.3), near ? d.y + (t.trigger ? 0 : 1.2) : 1.0);
        double da = Math.IEEEremainder(az - v[AZ], 2 * Math.PI);
        v[AZ] = (float) Math.IEEEremainder(v[AZ] + Math.max(-0.052, Math.min(0.052, da)), 2 * Math.PI);
        v[EL] = turn(v[EL], a[0] + curl * 0.15, 0.050); v[ARM] = turn(v[ARM], a[1] + curl * 0.3, 0.070); v[BUCKET] = turn(v[BUCKET], a[2] + curl, 0.11);
        if (!t.trigger) return;
        if (!near) { if (t.tickCount % 20 == 0) tell(t, "dig_far"); return; }
        if (Math.abs(da) > 0.10 || Math.abs(a[0] - v[EL]) > 0.16 || Math.abs(a[1] - v[ARM]) > 0.25) return;
        v[BUSY] = 1;
        if (t.tickCount % 3 != 0) return;
        V3 e = t.place(0), q = new V3(t.aimed.x, t.aimed.y, t.aimed.z), in = q.add(q.sub(e).norm().mul(0.3));
        BlockPos c = BlockPos.containing(in.x, in.y, in.z), best = null; double far = 1e9;
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) {
            BlockState s = l.getBlockState(b); if (s.isAir() || s.liquid()) continue;
            double w = b.distToCenterSqr(in.x, in.y, in.z) - (b.getY() > c.getY() ? 0.4 : 0);
            if (w < far && w < 2.4) { far = w; best = b.immutable(); }
        }
        if (best == null) return;
        PickupEntity into = lorry(t, l, new V3(t.getX(), t.getY(), t.getZ()), 10);
        int r = cut(t, l, best, into, true);
        if (r == 2 && t.tickCount % 12 == 0) tell(t, "body_full"); else if (r == -1 && t.tickCount % 12 == 0) tell(t, "too_hard");
    }

    /** Everything above the ground in front of the blade goes into the body; the bulldozer also fills what is below it. */
    private static void doze(PickupEntity t, ServerLevel l, int high, boolean fill) {
        V3 f = flat(t.st.q.forward()); int y0 = level(t), n = 0; boolean stuck = false, full = false;
        for (double d = 0; d <= 1.8; d += 0.6) for (double a = -t.spec.wide; a <= t.spec.wide + 1e-6; a += 0.5) for (int y = y0 + high - 1; y >= y0; y--) {
            if (n >= 14) break;
            BlockPos at = spot(t, f, a, t.spec.edge - d, y);
            if (l.getBlockState(at).is(BlockTags.LOGS) && Timber.fell(l, at, f, 1.5 + t.st.vel.len(), t.in(0) instanceof Player q ? q : null, i -> load(t, i))) { n += 4; continue; }          // a tree goes over as a whole, its wood into the body
            int r = cut(t, l, at, null, n == 0 && t.tickCount % 3 == 0);
            if (r == 1) n++; else if (r == -1) stuck = true; else if (r == 2) full = true;
        }
        if (n > 0) t.vis[BUSY] = 1;
        if (fill) for (double d = -0.4; d <= 0.9; d += 0.6) for (double a = -t.spec.wide; a <= t.spec.wide + 1e-6; a += 0.5) for (int y = y0 - 1; y >= y0 - 2; y--) {
            BlockPos p = spot(t, f, a, t.spec.edge - d, y);
            if (!l.getBlockState(p).canBeReplaced() || y == y0 - 1 && l.getBlockState(p.below()).canBeReplaced() && soil(t) < 0) continue;
            int s = soil(t); if (s < 0) { if (t.tickCount % 40 == 0) tell(t, "no_soil"); break; }
            if (put(t, l, p, ((BlockItem) t.trunk.getItem(s).getItem()).getBlock().defaultBlockState())) { t.trunk.removeItem(s, 1); t.vis[BUSY] = 1; }
        }
        if (!fill) for (ItemEntity i : l.getEntitiesOfClass(ItemEntity.class, t.getBoundingBox().inflate(1.5))) { V3 q = t.st.q.inv(new V3(i.getX() - t.getX(), 0, i.getZ() - t.getZ())); if (q.z < t.spec.edge + 1.2 && Math.abs(q.x) < t.spec.wide + 0.6) { ItemStack s = i.getItem().copy(); if (load(t, s)) i.discard(); else i.setItem(s); } }
        if (full && t.tickCount % 30 == 0) tell(t, "body_full"); else if (stuck && t.tickCount % 30 == 0) tell(t, "too_hard");
    }

    /** The loader empties its bucket into whatever stands in front of it. */
    private static void pour(PickupEntity t, ServerLevel l) {
        if (t.trunk.isEmpty() || t.st.vel.len() > 1) return;
        V3 at = t.at(0, 1.5, t.spec.edge - 1.2); PickupEntity o = lorry(t, l, at, 2.6);
        if (o == null) return;
        for (int k = 0; k < t.trunk.getContainerSize(); k++) { ItemStack s = t.trunk.getItem(k); if (s.isEmpty()) continue; if (load(o, s)) t.trunk.setItem(k, ItemStack.EMPTY); t.trunk.setChanged(); t.vis[BUSY] = 1; l.playSound(null, at.x, at.y, at.z, SoundEvents.GRAVEL_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 0.8f); return; }
    }

    private static void trench(PickupEntity t, ServerLevel l) {
        V3 f = flat(t.st.q.forward()); int y0 = level(t), n = 0; boolean stuck = false;
        for (double a = -0.5; a <= 0.5; a += 1) for (int y = y0; y >= y0 - 2; y--) { int r = cut(t, l, spot(t, f, a, t.spec.edge, y), null, n == 0 && t.tickCount % 3 == 0); if (r == 1) n++; else if (r == -1) stuck = true; }
        for (double a = -1.5; a <= 1.5; a += 3) {                                                                // what came out goes up on both sides
            BlockPos p = spot(t, f, a, t.spec.edge, y0); int s = soil(t);
            if (s >= 0 && l.getBlockState(p).canBeReplaced() && !l.getBlockState(p.below()).canBeReplaced() && put(t, l, p, ((BlockItem) t.trunk.getItem(s).getItem()).getBlock().defaultBlockState())) t.trunk.removeItem(s, 1);
        }
        if (stuck && t.tickCount % 30 == 0) tell(t, "too_hard");
    }

    // ------------------------------------------------------------------ the field
    private static void plough(PickupEntity t, ServerLevel l) {
        V3 f = flat(t.st.q.forward()); int y0 = level(t), n = 0; boolean none = false;
        for (double a = -t.spec.wide; a <= t.spec.wide + 1e-6; a += 0.5) for (int y = y0; y >= y0 - 1; y--) {
            BlockPos p = spot(t, f, a, t.spec.edge, y), up = p.above(); BlockState s = l.getBlockState(p), over = l.getBlockState(up);
            boolean earth = s.is(BlockTags.DIRT) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.FARMLAND);
            if (!earth) continue;
            if (over.getBlock() instanceof CropBlock c) {                                                        // over a sown field: bone meal from the body
                int b = c.isMaxAge(over) ? -1 : find(t, Items.BONE_MEAL);
                if (b >= 0 && l.random.nextInt(6) == 0 && BoneMealItem.growCrop(t.trunk.getItem(b), l, up)) { l.levelEvent(1505, up, 5); n++; }
                break;
            }
            if (!over.canBeReplaced() || !over.getFluidState().isEmpty()) break;
            Player who = t.in(0) instanceof Player q ? q : null;
            if (who == null || !l.mayInteract(who, p) || who instanceof ServerPlayer q && !War.mayPut(q, l, p)) break;
            if (!s.is(Blocks.FARMLAND)) { if (!over.isAir()) l.removeBlock(up, false); l.setBlock(p, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7), 3); n++; }
            for (Map.Entry<Block, Item> e : SEED.entrySet()) { int b = find(t, e.getValue()); if (b < 0) continue; l.setBlock(up, e.getKey().defaultBlockState(), 3); t.trunk.removeItem(b, 1); n++; none = false; break; }
            break;
        }
        if (n > 0) { t.vis[BUSY] = 1; if (t.tickCount % 5 == 0) l.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.HOE_TILL, net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 0.9f); }
    }

    private static void reap(PickupEntity t, ServerLevel l) {
        V3 f = flat(t.st.q.forward()); int y0 = level(t), n = 0;
        Player who = t.in(0) instanceof Player q ? q : null; if (who == null) return;
        for (double d = 0; d <= 1.2; d += 0.6) for (double a = -t.spec.wide; a <= t.spec.wide + 1e-6; a += 0.5) for (int y = y0 + 1; y >= y0 - 1; y--) {
            BlockPos p = spot(t, f, a, t.spec.edge - d, y); BlockState s = l.getBlockState(p); if (s.isAir()) continue;
            boolean ripe = s.getBlock() instanceof CropBlock c && c.isMaxAge(s), big = s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON), grass = s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN) || s.is(Blocks.LARGE_FERN) || s.is(BlockTags.SMALL_FLOWERS);
            if (!ripe && !big && !grass || !l.mayInteract(who, p) || !PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(l, who, p, s, null)) continue;
            List<ItemStack> got = Block.getDrops(s, l, p, null, who, ItemStack.EMPTY); Item seed = ripe ? SEED.get(s.getBlock()) : null;
            if (seed != null) for (ItemStack i : got) if (i.is(seed)) { i.shrink(1); break; }                    // one goes back into the ground
            if (n % 4 == 0) l.levelEvent(2001, p, Block.getId(s));
            if (seed != null) l.setBlock(p, s.getBlock().defaultBlockState(), 3); else l.removeBlock(p, false);
            for (ItemStack i : got) if (!i.isEmpty() && !load(t, i)) Block.popResource(l, t.blockPosition(), i);
            n++;
        }
        if (full(t) > 0.98f && t.tickCount % 40 == 0) tell(t, "body_full");
    }

    // ------------------------------------------------------------------ the bridge
    private static final int SPAN = 14;
    private static void bridge(PickupEntity t, ServerLevel l, Player p) {
        if (t.st.vel.len() > 0.3) { say(p, "bridge_stop"); return; }
        if (t.vis[TOOL] > 0 && t.vis[TOOL] < 1) return;
        if (t.laid.isEmpty()) { t.down = true; t.playSound(MonolithF35B.SND_SERVO, 1f, 0.55f); say(p, "bridge_out"); return; }
        double d = 1e9; for (BlockPos b : t.laid) d = Math.min(d, b.distToCenterSqr(t.getX(), t.getY() - t.spec.cg, t.getZ()));
        if (d > 12 * 12) { say(p, "bridge_far"); return; }
        for (Entity e : l.getEntities(t, new AABB(Vec3.atLowerCornerOf(t.laid.get(0)), Vec3.atLowerCornerOf(t.laid.get(t.laid.size() - 1))).inflate(1.5, 3, 1.5), e -> e instanceof LivingEntity || e instanceof Heavy)) if (t.laid.contains(BlockPos.containing(e.getX(), e.getBoundingBox().minY - 0.4, e.getZ()))) { say(p, "bridge_busy"); return; }
        for (BlockPos b : t.laid) if (l.getBlockState(b).is(deck())) l.removeBlock(b, false);
        t.laid.clear(); t.down = false; t.playSound(MonolithF35B.SND_SERVO, 1f, 0.55f); say(p, "bridge_in");
    }
    private static Block deck() { return com.monolith.f35b.block.Army.BLOCKS.getOrDefault("armor_steel", Blocks.IRON_BLOCK); }
    private static void lay(PickupEntity t, ServerLevel l) {
        V3 f = flat(t.st.q.forward()); int y = level(t) - 1;
        for (double d = 0.4; d < SPAN; d += 0.5) for (double a = -1.75; a <= 1.75; a += 0.5) { BlockPos p = spot(t, f, a, t.spec.edge - d, y); if (!t.laid.contains(p) && put(t, l, p, deck().defaultBlockState())) t.laid.add(p); }
        t.playSound(MonolithF35B.SND_TANK_HIT, 0.8f, 0.6f);
        if (t.laid.isEmpty()) { t.down = false; tell(t, "bridge_none"); }
    }

    // ------------------------------------------------------------------ the tipper
    private static void tip(PickupEntity t, ServerLevel l) {
        if (!t.down || t.vis[TOOL] < 0.75f) return;
        if (t.trunk.isEmpty()) { t.down = false; return; }
        t.vis[BUSY] = 1;
        V3 f = flat(t.st.q.forward()); int y0 = level(t);
        for (int go = 0; go < 2; go++) {
            int k = -1; for (int i = 0; i < t.trunk.getContainerSize(); i++) if (!t.trunk.getItem(i).isEmpty()) { k = i; break; }
            if (k < 0) return;
            ItemStack s = t.trunk.getItem(k); V3 at = t.at(0, 1.2, t.spec.tail + 1.0);
            if (!(s.getItem() instanceof BlockItem b) || !heap(b.getBlock().defaultBlockState())) { drop(l, at, s.copy()); t.trunk.setItem(k, ItemStack.EMPTY); continue; }
            BlockPos best = null; double low = 1e9;                                                              // a heap grows from the middle
            for (double d = 0.8; d <= 4.6; d += 0.9) for (double a = -2; a <= 2; a += 1) for (int y = y0 - 3; y <= y0 + 3; y++) {
                BlockPos p = spot(t, f, a, t.spec.tail + d, y); if (!l.getBlockState(p).canBeReplaced()) continue;
                double w = y + Math.hypot(a, d - 2.4) * 0.55; if (w < low) { low = w; best = p; } break;
            }
            if (best == null || !put(t, l, best, b.getBlock().defaultBlockState())) { drop(l, at, s.copy()); t.trunk.setItem(k, ItemStack.EMPTY); continue; }
            if (t.tickCount % 3 == 0) l.playSound(null, best, SoundEvents.GRAVEL_FALL, net.minecraft.sounds.SoundSource.BLOCKS, 0.9f, 0.7f);
            t.trunk.removeItem(k, 1);
        }
    }
    private static void drop(ServerLevel l, V3 at, ItemStack s) { ItemEntity i = new ItemEntity(l, at.x, at.y, at.z, s); i.setDefaultPickUpDelay(); l.addFreshEntity(i); }

    // ------------------------------------------------------------------ the crane
    /** Tip of the boom, in the vehicle's frame, metres above the ground. */
    public static V3 tipOf(Pickup.Spec k, double az, double el, double len) { double r = k.arm[1] + len * Math.cos(el); return new V3(-Math.sin(az) * r, k.arm[0] + len * Math.sin(el), k.pivotZ - Math.cos(az) * r); }

    private static void lift(PickupEntity t, ServerLevel l, boolean manned) {
        Pickup.Spec k = t.spec; float[] v = t.vis; Entity load = t.patient();
        if (load != null && (load.isRemoved() || load.distanceTo(t) > 40 || t.isRemoved())) { t.patient(null); load = null; t.step = 0; }
        if (v[ARM] < k.arm[2]) v[ARM] = (float) k.arm[2];
        if (!manned || t.aimed == null) return;
        boolean click = t.trigger && !t.down; t.down = t.trigger;                                                 // on this machine: the button as it was a tick ago
        Entity best = null;                                                                                       // whoever is pointed at: the boom goes to his middle, not to the spot on his side
        if (load == null && t.trigger) {
            Vec3 eye = t.operator() == null ? t.aimed : t.operator().getEyePosition(), to = eye.distanceTo(t.aimed) > 45 ? eye.add(t.aimed.subtract(eye).normalize().scale(45)) : t.aimed; double near = 1e9;
            for (Entity e : l.getEntities(t, new AABB(eye, to).inflate(6), e -> e instanceof Heavy h && !h.solid().lashed() && !(e instanceof ShipEntity) && !(e.getControllingPassenger() instanceof Player))) {
                var on = e.getBoundingBox().inflate(0.5).clip(eye, to);
                double q = on.isPresent() ? on.get().distanceToSqr(eye) : e.distanceToSqr(to) < 4.5 * 4.5 ? 1e6 + e.distanceToSqr(to) : 1e9;      // the ray first, then what stands beside the spot
                if (q < near) { near = q; best = e; }
            }
        }
        Vec3 goal = best == null ? t.aimed : new Vec3(best.getX(), best.getY() + top((Heavy) best), best.getZ());
        V3 p = t.at(0, k.arm[0], k.pivotZ), d = t.st.q.inv(new V3(goal.x, goal.y, goal.z).sub(p));
        double tall = load instanceof Heavy h ? size(h) : 0, r = Math.min(k.arm[3] * 0.97, Math.hypot(d.x, d.z) - k.arm[1]), up = Math.max(1.5, d.y + tall + 4), need = Math.hypot(Math.max(0.5, r), up);
        double el = Math.max(0.12, Math.min(1.36, need > k.arm[3] ? Math.acos(Math.min(1, Math.max(0.5, r) / k.arm[3])) : Math.atan2(up, Math.max(0.5, r)))), len = Math.max(k.arm[2], Math.min(k.arm[3], Math.max(0.5, r) / Math.cos(el)));
        double da = Math.IEEEremainder(Math.atan2(-d.x, -d.z) - v[AZ], 2 * Math.PI);
        boolean busy = t.trigger || load != null;
        if (busy) { v[AZ] = (float) Math.IEEEremainder(v[AZ] + Math.max(-0.022, Math.min(0.022, da)), 2 * Math.PI); v[EL] = turn(v[EL], el, 0.016); v[ARM] = turn(v[ARM], len, 0.13); v[BUSY] = 1; }
        V3 tip = tipOf(k, v[AZ], v[EL], v[ARM]), w = t.at(tip.x, tip.y, tip.z);
        if (load == null) {
            v[BUCKET] = turn(v[BUCKET], busy ? Math.max(1.2, w.y - goal.y - 0.6) : 1.2, 0.12);
            if (best == null) { if (click) tell(t, "lift_none"); return; }
            if (Math.hypot(best.getX() - p.x, best.getZ() - p.z) > k.arm[3] + k.arm[1]) { if (click) tell(t, "lift_far"); return; }
            if (((Heavy) best).hullShape().mass() > k.mass * 1.6) { if (click) tell(t, "lift_heavy"); return; }
            if (Math.hypot(w.x - best.getX(), w.z - best.getZ()) > 1.3) return;                                   // the boom is still on its way
            t.patient(best); t.step = 1; v[BUCKET] = (float) Math.max(0.6, w.y - best.getY() - top((Heavy) best)); t.playSound(MonolithF35B.SND_TANK_LOAD, 0.8f, 1.2f); tell(t, "lift_on"); return;
        }
        if (click && t.step == 1 && Math.hypot(w.x - t.aimed.x, w.z - t.aimed.z) < 2.5) t.step = 2; else if (click) t.step = 1;
        double floor = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(w.x), (int) Math.floor(w.z)); if (floor > load.getY() + 1) floor = Math.min(floor, t.aimed.y);
        double want = w.y - floor - 2 * size((Heavy) load) - (t.step == 2 ? -0.05 : 1.6);
        v[BUCKET] = turn(v[BUCKET], Math.max(0.6, want), 0.07);
        if (t.step == 2 && Math.abs(want - v[BUCKET]) < 0.12) { t.patient(null); t.step = 0; t.playSound(MonolithF35B.SND_TANK_LOAD, 0.8f, 0.9f); tell(t, "lift_off"); }
    }
    /** Top of a hull over its centre of gravity; half its height. */
    private static double top(Heavy h) { double top = -9; for (double[] q : h.hullShape().boxes()) top = Math.max(top, q[4]); return top; }
    private static double size(Heavy h) { return Math.max(0.5, (top(h) - h.hullShape().boxes()[0][1]) / 2); }

    /** Both sides, once everything has moved: the load is where the hook is. */
    public static void carry(Level l) {
        for (PickupEntity t : CRANES) {
            if (t.isRemoved()) { CRANES.remove(t); continue; }
            if (t.level() != l || !(t.patient() instanceof Heavy h) || h.self().isRemoved()) { if (t.level() == l) t.was = null; continue; }
            V3 tip = tipOf(t.spec, t.vis[AZ], t.vis[EL], t.vis[ARM]), w = t.at(tip.x, tip.y - t.vis[BUCKET], tip.z);
            V3 at = new V3(w.x, w.y - top(h), w.z); Entity e = h.self(); Rigid r = h.rigid(); Quat q = Quat.fromYawPitchRoll(r.q.mcYaw(), 0, 0);
            h.solid().hang(t); r.pos = at; r.vel = V3.ZERO; r.omega = V3.ZERO; r.q = q;
            e.setPos(at.x, at.y, at.z); e.setDeltaMovement(Vec3.ZERO);
            if (l.isClientSide()) { V3 o = t.was == null || t.was.sub(at).len() > 20 ? at : t.was; e.xo = e.xOld = o.x; e.yo = e.yOld = o.y; e.zo = e.zOld = o.z; h.thaw(new float[0], q, q); }
            t.was = at;
            for (Entity p : e.getPassengers()) e.positionRider(p);
        }
    }
    static void crane(PickupEntity t) { CRANES.add(t); }

    // ------------------------------------------------------------------ water, fuel, money
    private static boolean wetNear(PickupEntity t, ServerLevel l) {
        BlockPos c = BlockPos.containing(t.getX(), t.getY() - t.spec.cg, t.getZ());
        for (int i = 0; i < 40; i++) if (l.getFluidState(c.offset(l.random.nextInt(13) - 6, l.random.nextInt(4) - 3, l.random.nextInt(13) - 6)).is(net.minecraft.tags.FluidTags.WATER)) return true;
        return false;
    }

    /** One tick of the monitor: follows the water and cools whatever it falls on. */
    static void hose(PickupEntity t, ServerLevel l, boolean on, LivingEntity who) {
        if (!on) { t.vis[BUSY] = 0; return; }
        if (t.vis[LOAD] <= 0) { t.vis[BUSY] = 0; if (t.tickCount % 30 == 0 && who != null) say(who, "hose_dry"); return; }
        t.vis[BUSY] = 1; t.vis[LOAD] = Math.max(0, t.vis[LOAD] - 1f / 1600);
        if (t.tickCount % 2 != 0) return;
        V3 b = Pickup.bore(t.st, t.vis[AZ], t.vis[EL]);
        stream(t, l, Pickup.onGun(t.spec, t.st, t.vis[AZ], t.vis[EL], 0, t.spec.muzzleY, t.spec.muzzleZ), b, JET, t.in(0));
    }
    /** Water from a nozzle at p along b: what it goes through gets wet, where it comes down the fire goes out. */
    static void stream(Entity t, ServerLevel l, V3 p, V3 b, double speed, Entity who) {
        V3 v = b.mul(speed);
        for (int i = 0; i < 70; i++) {
            V3 n = p.add(v.mul(0.05)); v = new V3(v.x * 0.995, v.y - 9.81 * 0.05, v.z * 0.995);
            var h = l.clip(new net.minecraft.world.level.ClipContext(new Vec3(p.x, p.y, p.z), new Vec3(n.x, n.y, n.z), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, t));
            boolean hit = h.getType() != net.minecraft.world.phys.HitResult.Type.MISS;
            if (i % 4 == 0 || hit) wet(t, b, l, hit ? h.getLocation() : new Vec3(n.x, n.y, n.z), hit, who);
            if (hit) return;
            p = n;
        }
    }
    /** Where water that is let go now comes down; on the way there it is spread by the wind. */
    public static Vec3 falls(HeliEntity t) {
        V3 p = com.monolith.f35b.physics.HeliModel.at(t.st, t.spec().gun), v = t.st.vel;
        for (int i = 0; i < 120; i++) {
            V3 n = p.add(v.mul(0.05)); v = new V3(v.x * 0.965, v.y * 0.985 - 9.81 * 0.05, v.z * 0.965);
            var h = t.level().clip(new net.minecraft.world.level.ClipContext(new Vec3(p.x, p.y, p.z), new Vec3(n.x, n.y, n.z), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.ANY, t));
            if (h.getType() != net.minecraft.world.phys.HitResult.Type.MISS) return h.getLocation();
            p = n;
        }
        return new Vec3(p.x, p.y, p.z);
    }
    /** One tick of three tonnes of water: a patch of nine blocks goes out. */
    static void rain(HeliEntity t, ServerLevel l) {
        Vec3 at = falls(t); int r = 4;
        for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(at.x - r, at.y - 2, at.z - r), BlockPos.containing(at.x + r, at.y + 5, at.z + r))) quench(l, q, t);
        for (Entity e : l.getEntities(t, new AABB(at, at).inflate(r + 0.5, 4, r + 0.5))) { if (e.isOnFire()) e.clearFire(); if (e instanceof WreckEntity w) w.douse(); }
        if (t.tickCount % 2 == 0) l.sendParticles(Fx.SPLASH, at.x, at.y + 0.1, at.z, 40, 2.2, 0.2, 2.2, 0.2);
    }
    /** A plane over a field: one pass, thirteen metres wide, and the crops shoot up. */
    static void spray(AircraftEntity j, ServerLevel l) {
        V3 r = j.st.q.right(), v = j.drift(); Vec3 now = j.position(), was = j.sprayed; j.sprayed = now;
        if (was == null || j.tickCount - j.sprayedAt > 6 || was.distanceToSqr(now) > 60 * 60) was = now.subtract(v.x * 0.05, 0, v.z * 0.05);
        j.sprayedAt = j.tickCount; double way = Math.hypot(now.x - was.x, now.z - was.z);                    // by the metre and not by the tick: a server out of breath leaves no gaps
        for (int i = 0, n = (int) Math.max(18, Math.min(260, way * 7.2)); i < n; i++) {
            double s = (l.random.nextDouble() * 2 - 1) * 6.5, t = l.random.nextDouble();
            int x = (int) Math.floor(now.x + r.x * s + (was.x - now.x) * t), z = (int) Math.floor(now.z + r.z * s + (was.z - now.z) * t), y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (j.getY() - y > 45 || j.getY() < y) continue;
            BlockPos p = new BlockPos(x, y, z), q = p.below(); BlockState b = l.getBlockState(p), f = l.getBlockState(q);
            if (b.getBlock() instanceof CropBlock c && !c.isMaxAge(b) && BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), l, p)) l.levelEvent(1505, p, 4);
            if (f.is(Blocks.FARMLAND) && f.getValue(BlockStateProperties.MOISTURE) < 7) l.setBlock(q, f.setValue(BlockStateProperties.MOISTURE, 7), 2);
        }
    }
    /** A photograph from the air: what stands below goes to everybody on the same side, with its place on the map. */
    static void photo(AircraftEntity j, ServerLevel l, Player by) {
        AABB box = new AABB(j.getX() - 170, l.getMinY(), j.getZ() - 170, j.getX() + 170, j.getY(), j.getZ() + 170);
        List<Entity> got = new ArrayList<>(l.getEntities(j, box, e -> e instanceof Heavy && !(e instanceof WreckEntity) && e.isAlive() && !e.isPassenger()));
        got.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(j)));
        int men = l.getEntities(j, box, e -> e instanceof LivingEntity && e.isAlive() && !e.isPassenger() && (e instanceof SoldierEntity || e instanceof Player p && !p.isSpectator())).size();
        String side = Sides.of(by);
        for (ServerPlayer p : l.getServer().getPlayerList().getPlayers()) {
            if (p != by && (side == null || !side.equals(Sides.of(p)))) continue;
            p.displayClientMessage(Component.translatable("hud.monolith_f35b.photo_got", got.size(), men), false);
            for (int i = 0; i < Math.min(8, got.size()); i++) { Entity e = got.get(i); p.displayClientMessage(Component.literal("  ").append(e.getName()).append(": " + e.getBlockX() + " " + e.getBlockZ()), false); }
        }
        if (by instanceof ServerPlayer p) com.monolith.f35b.war.Jobs.did(p, "photo", "", 1);
    }
    /** Fire out, field wet. */
    private static boolean quench(ServerLevel l, BlockPos q, Entity who) {
        BlockState s = l.getBlockState(q);
        if (s.isAir()) return false;
        if (s.getBlock() instanceof BaseFireBlock) { l.removeBlock(q, false); l.levelEvent(1009, q, 0); l.sendParticles(Fx.CLOUD, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.02); return true; }
        if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) { CampfireBlock.dowse(who, l, q, s); l.setBlock(q, s.setValue(CampfireBlock.LIT, false), 3); return true; }
        if (s.is(Blocks.FARMLAND) && s.getValue(BlockStateProperties.MOISTURE) < 7) l.setBlock(q, s.setValue(BlockStateProperties.MOISTURE, 7), 2);
        return false;
    }
    private static void wet(Entity t, V3 b, ServerLevel l, Vec3 at, boolean ground, Entity who) {
        int r = ground ? 2 : 1;
        for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(at.x - r, at.y - 1, at.z - r), BlockPos.containing(at.x + r, at.y + r, at.z + r))) quench(l, q, who);
        for (Entity e : l.getEntities(t, new AABB(at, at).inflate(ground ? 2.6 : 1.3))) {
            if (e.isOnFire()) e.clearFire();
            if (e instanceof WreckEntity w) w.douse(); else if (e instanceof Heavy h) Burn.douse(h);
            if (e instanceof LivingEntity && !(e.getVehicle() instanceof MonolithVehicle)) { e.push(b.x * 0.12, 0.02, b.z * 0.12); e.hurtMarked = true; }
        }
        if (ground) l.sendParticles(Fx.SPLASH, at.x, at.y + 0.1, at.z, 14, 0.9, 0.1, 0.9, 0.1);
    }

    // ------------------------------------------------------------------ at sea
    /** Metres of water where the trawl hangs. */
    static double depth(ShipEntity t) { V3 p = com.monolith.f35b.physics.Ship.at(t.st, t.spec().net); return t.water(p.x, p.z) ? t.surface(p.x, p.z) - t.ground(p.x, p.z) : 0; }
    /** The trawl is out: between five and fifteen kilometres an hour over deep water something swims into it; hauled in, it is the captain's. */
    static void trawl(ShipEntity t, ServerLevel l) {
        LivingEntity c = t.getControllingPassenger();
        if (!t.rampOpen && t.ramp <= 0 && !t.fish.isEmpty()) {
            int all = 0; StringBuilder s = new StringBuilder();
            net.minecraft.network.chat.MutableComponent text = Component.empty();
            for (var f : t.fish.entrySet()) {
                int n = f.getValue(); all += n;
                if (!text.getSiblings().isEmpty()) text.append(", ");
                text.append(new ItemStack(f.getKey()).getHoverName()).append(" ×" + n);
                while (n > 0) {
                    ItemStack k = new ItemStack(f.getKey(), Math.min(n, f.getKey().getDefaultMaxStackSize())); n -= k.getCount();
                    if (c instanceof Player p) p.getInventory().placeItemBackInInventory(k);
                    else { V3 d = com.monolith.f35b.physics.Ship.at(t.st, new V3(0, t.spec().stand, t.spec().tail * 0.5)); l.addFreshEntity(new ItemEntity(l, d.x, d.y, d.z, k)); }
                }
            }
            t.fish.clear();
            say(c, "net_catch", text);
            if (c instanceof ServerPlayer p) com.monolith.f35b.war.Jobs.did(p, "fish", "", all);
            return;
        }
        if (t.ramp < 1 || t.tickCount % 20 != 0) return;
        double v = t.st.speed(), deep = depth(t);
        String wrong = deep < 5 ? "net_shallow" : v < 1.2 ? "net_slow" : v > 4.6 ? "net_fast" : null;
        if (wrong != null) { if (t.tickCount % 80 == 0) say(c, wrong); return; }
        if (l.random.nextFloat() > 0.5f + 0.02f * Math.min(12, deep)) return;
        float r = l.random.nextFloat();
        Item i = r < 0.52f ? Items.COD : r < 0.80f ? Items.SALMON : r < 0.87f ? Items.PUFFERFISH : r < 0.92f ? Items.TROPICAL_FISH : r < 0.955f ? Items.KELP : r < 0.98f ? Items.INK_SAC : r < 0.994f ? Items.NAUTILUS_SHELL : Items.PRISMARINE_CRYSTALS;
        t.fish.merge(i, r < 0.8f ? 1 + l.random.nextInt(3) : 1, Integer::sum);
        int n = 0; for (int k : t.fish.values()) n += k;
        if (t.tickCount % 60 == 0 && c instanceof Player p) p.displayClientMessage(Component.translatable("hud.monolith_f35b.net_full", n), true);
        V3 p = com.monolith.f35b.physics.Ship.at(t.st, t.spec().net);
        l.sendParticles(Fx.SPLASH, p.x, t.surface(p.x, p.z) + 0.1, p.z, 12, 1.5, 0.1, 1.5, 0.1);
    }
    /** Warm water and nothing to do. */
    static void soak(ShipEntity t, ServerLevel l) {
        V3 p = com.monolith.f35b.physics.Ship.at(t.st, t.spec().pool);
        for (Player q : l.getEntitiesOfClass(Player.class, new AABB(p.x - 1.2, p.y - 1.4, p.z - 1.2, p.x + 1.2, p.y + 1.6, p.z + 1.2))) q.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 90, 0, true, false));
        l.sendParticles(Fx.CLOUD, p.x, p.y + 0.15, p.z, 3, 0.4, 0.05, 0.4, 0.005);
    }

    /** The tank holds sixty canisters of anything and fills up beside a refinery, or from the canisters in the body. */
    private static final int CANS = 60;
    private static void tanker(PickupEntity t, ServerLevel l) {
        if (t.tickCount % 20 != 0 || t.st.vel.len() > 0.5) return;
        int stock = (int) Math.floor(t.vis[LOAD] * CANS + 1e-3);
        if (stock > 0) for (int kind = Fuel.GASOLINE; kind <= Fuel.KEROSENE && stock > 0; kind++) {
            int n = Fuel.round(l, t, 9, kind, Math.min(stock, 2)); if (n == 0) continue;
            stock -= n; t.vis[LOAD] = Math.max(0, t.vis[LOAD] - n / (float) CANS); t.vis[BUSY] = 1; t.playSound(SoundEvents.BUCKET_EMPTY, 0.6f, 0.8f); tell(t, "tank_left", stock);
        }
        if (t.vis[LOAD] >= 1) return;
        if (!l.getEntitiesOfClass(PlantEntity.class, t.getBoundingBox().inflate(12)).isEmpty()) { t.vis[LOAD] = Math.min(1, t.vis[LOAD] + 0.04f); tell(t, "tank_fill", Math.round(t.vis[LOAD] * 100)); return; }
        for (int kind = Fuel.GASOLINE; kind <= Fuel.KEROSENE; kind++) { int i = find(t, Oil.can(kind)); if (i >= 0 && t.vis[LOAD] < 1 - 1f / CANS) { t.trunk.removeItem(i, 1); load(t, new ItemStack(Oil.can(Fuel.NONE))); t.vis[LOAD] = Math.min(1, t.vis[LOAD] + 1f / CANS); return; } }
    }

    /** Credits per hundred blocks. */
    private static final double RATE = 6;
    private static void meter(PickupEntity t) {
        if (t.tickCount % 20 != 0 || !(t.in(0) instanceof ServerPlayer d)) return;
        double v = t.st.vel.len();
        for (Entity e : t.getPassengers()) if (e instanceof ServerPlayer p && p != d) { double f = t.fares.merge(p.getUUID(), v > 0.5 ? v * RATE / 100 : 0.0, Double::sum); say(p, "fare", (int) Math.ceil(f)); if (t.tickCount % 60 == 0) say(d, "fare", (int) Math.ceil(f)); }
    }
    /** Somebody gets out: he pays the driver what the meter shows. */
    static void fare(PickupEntity t, Entity e) {
        Double f = t.fares.remove(e.getUUID()); if (f == null || f < 0.5 || !(e instanceof ServerPlayer p) || !(t.in(0) instanceof ServerPlayer d) || d == p) return;
        long n = (long) Math.ceil(f); if (War.pay(p, n)) { War.give(d, n); say(p, "fare_paid", n); say(d, "fare_got", n); } else say(d, "fare_poor", p.getName());
    }
    private Works() { }
}
