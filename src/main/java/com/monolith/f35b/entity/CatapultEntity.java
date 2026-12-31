package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.item.DroneItem;
import com.monolith.f35b.physics.DroneModel;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A catapult of its own: a trailer with a rail on it. It stays where it was put, carries five drones and is towed behind any machine. One drone lies on the rail
 * and waits for its operator like every other; when it has gone, the next one is laid in its place.
 */
public class CatapultEntity extends Entity {
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(CatapultEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> TUG = SynchedEntityData.defineId(CatapultEntity.class, EntityDataSerializers.INT), STOCK = SynchedEntityData.defineId(CatapultEntity.class, EntityDataSerializers.INT);
    /** The rail of the model: how it rises, how high it runs over the middle and where the drone waits on it; the axle and the eye of the drawbar, metres behind the middle. */
    public static final double RISE = Math.toRadians(11.2), RAIL = 1.65, START = 0.2, AXLE = -0.2255, BAR = 2.35;
    public static final int MOST = 5;
    /** From the middle of a drone down to what it lies on. */
    private static final Map<String, Double> BELLY = Map.ofEntries(Map.entry("liutyi", 0.65), Map.entry("palianytsia", 0.32), Map.entry("filin", 0.38), Map.entry("bober", 0.25), Map.entry("geran5", 0.23), Map.entry("orlan", 0.22), Map.entry("lancet", 0.22), Map.entry("harop", 0.22),
            Map.entry("geran2", 0.21), Map.entry("lucas", 0.17), Map.entry("geran4", 0.17), Map.entry("kosa", 0.16), Map.entry("geran3", 0.15), Map.entry("lis", 0.13), Map.entry("switchblade", 0.07));

    private final InterpolationHandler glide = new InterpolationHandler(this, 2);
    /** The client's: where it points, how far its wheels have turned, its legs down (1) or folded (0). */
    public float yaw, yawOld, spin, spinOld, legs = 1, legsOld = 1; private boolean seen;
    private final List<ItemStack> stock = new ArrayList<>(); private UUID drone, owner; private int free; private float hurt; private double fall;

    public CatapultEntity(EntityType<? extends CatapultEntity> t, Level l) { super(t, l); blocksBuilding = true; }
    @Override public InterpolationHandler getInterpolation() { return glide; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(YAW, 0f); b.define(TUG, -1); b.define(STOCK, 0); }

    public static boolean takes(DroneModel.Spec k) { return BELLY.containsKey(k.id()); }
    public float yaw() { return entityData.get(YAW); }
    public boolean towed() { return entityData.get(TUG) >= 0; }
    public int stock() { return entityData.get(STOCK); }
    public void place(double x, double y, double z, float yaw, Player p) { setPos(x, y, z); entityData.set(YAW, yaw); owner = p == null ? null : p.getUUID(); }
    /** The one that lies on the rail, or null. */
    public DroneEntity lying() { return drone != null && level() instanceof ServerLevel l && l.getEntity(drone) instanceof DroneEntity d && !d.isRemoved() && d.st.phase == DroneModel.RAIL ? d : null; }

    private Quat turned() { return Quat.fromYawPitchRoll(yaw(), 0, 0); }
    private V3 at(double x, double y, double z) { return new V3(getX(), getY(), getZ()).add(turned().rot(new V3(x, y, z))); }
    private void seat(DroneEntity d) { d.onRail(at(0, RAIL + BELLY.getOrDefault(d.spec.id(), 0.25) / Math.cos(RISE), START), yaw(), RISE); }

    // ------------------------------------------------------------------ what hands do with it
    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(level() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        ItemStack s = p.getItemInHand(hand);
        if (s.getItem() instanceof DroneItem i) {
            if (!takes(i.spec())) say(p, "cat_wrong"); else if (stock.size() + (lying() == null ? 0 : 1) >= MOST) say(p, "cat_full");
            else { owner = p.getUUID(); stock.add(s.copyWithCount(1)); if (!p.hasInfiniteMaterials()) s.shrink(1); if (lying() == null) free = 99; count(); l.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_TANK_LOAD, net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.4f); p.displayClientMessage(Component.translatable("hud.monolith_f35b.cat_laid", stock.size() + (lying() == null ? 0 : 1), MOST), true); }
            return InteractionResult.SUCCESS;
        }
        if (p.isSecondaryUseActive()) { fold(l, p); return InteractionResult.SUCCESS; }
        if (towed()) { entityData.set(TUG, -1); l.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_RAMP, net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.3f); say(p, "cat_loose"); return InteractionResult.SUCCESS; }
        V3 eye = at(0, 0.6, BAR); Heavy best = null; double near = 5;
        for (Entity e : l.getEntities(this, getBoundingBox().inflate(14))) if (e instanceof Heavy h && !h.flies() && !(e instanceof ShipEntity) && !(e instanceof WreckEntity) && h.solid() != null) { double d = RopeEntity.world(h, RopeEntity.REAR).sub(eye).len(); if (d < near) { near = d; best = h; } }
        if (best == null) say(p, "cat_far"); else { entityData.set(TUG, best.self().getId()); l.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_TANK_LOAD, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.2f); say(p, "cat_hitched"); }
        return InteractionResult.SUCCESS;
    }
    private static void say(Player p, String k) { p.displayClientMessage(Component.translatable("hud.monolith_f35b." + k), true); }
    private void count() { entityData.set(STOCK, stock.size()); }
    private void give(ServerLevel l, Player p, ItemStack s) { if (p == null || !p.getInventory().add(s)) spawnAtLocation(l, s); }
    /** Drones first, then the catapult itself. */
    private void fold(ServerLevel l, Player p) {
        DroneEntity d = lying(); boolean had = d != null && !d.st.armed || !stock.isEmpty();
        if (d != null && !d.st.armed) { give(l, p, new ItemStack(MonolithF35B.droneItem(d.spec))); d.discard(); drone = null; }
        for (ItemStack s : stock) give(l, p, s); stock.clear(); count(); free = 0;
        if (!had) { give(l, p, new ItemStack(MonolithF35B.CATAPULT_ITEM)); discard(); } l.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_RAMP, net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1f);
    }

    // ------------------------------------------------------------------ life
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            Vec3 was = position(); glide.interpolate(); yawOld = yaw; spinOld = spin; legsOld = legs; if (!seen) { yaw = yawOld = yaw(); seen = true; }
            yaw += net.minecraft.util.Mth.wrapDegrees(yaw() - yaw) * 0.5f; V3 fore = Quat.fromYawPitchRoll(yaw, 0, 0).rot(new V3(0, 0, -1)); spin += (float) (((getX() - was.x) * fore.x + (getZ() - was.z) * fore.z) / 0.36); legs = net.minecraft.util.Mth.clamp(legs + (towed() ? -0.12f : 0.12f), 0, 1);
            return;
        }
        ServerLevel l = (ServerLevel) level();
        if (towed() && !follow(l)) entityData.set(TUG, -1);
        if (!towed()) settle();
        DroneEntity d = lying();
        if (d != null) { free = 0; if (!d.st.armed && (towed() || tickCount % 20 == 0)) seat(d); }
        else if (stock.isEmpty()) free = 0; else if (++free > 50) lay(l);
    }
    private void lay(ServerLevel l) {
        ItemStack s = stock.remove(0); count(); free = 0; if (!(s.getItem() instanceof DroneItem i)) return;
        Player p = owner == null ? null : l.getPlayerByUUID(owner); DroneEntity d = i.make(l); if (d == null) return;
        seat(d); if (p != null) d.ownedBy(p); drone = d.getUUID(); l.addFreshEntity(d); com.monolith.f35b.suit.Livery.place(d, p); l.playSound(null, getX(), getY() + 1.5, getZ(), MonolithF35B.SND_TANK_LOAD, net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 1.5f);
    }
    /** Behind the machine that has it: the eye of the drawbar is at its hook, the axle runs after it. */
    private boolean follow(ServerLevel l) {
        if (!(l.getEntity(entityData.get(TUG)) instanceof Heavy h) || h.self().isRemoved() || h.solid() == null) return false;
        V3 hook = RopeEntity.world(h, RopeEntity.REAR), axle = at(0, 0, AXLE); double dx = axle.x - hook.x, dz = axle.z - hook.z, d = Math.hypot(dx, dz); if (d < 1e-3) return true; if (d > 9 || Math.abs(hook.y - getY()) > 5) return false;
        double far = BAR - AXLE; dx /= d; dz /= d; float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)); double x = hook.x + dx * (far + AXLE), z = hook.z + dz * (far + AXLE);
        entityData.set(YAW, yaw); double y = floor(x, z, getY()); setPos(x, y == NONE ? getY() - 0.3 : getY() + Math.max(-0.4, Math.min(0.4, y - getY())), z); setDeltaMovement(Vec3.ZERO); return true;
    }
    private static final double NONE = -1e9;
    /** The top of what it can stand on here. */
    private double floor(double x, double z, double y) {
        for (int i = 1; i >= -3; i--) { BlockPos b = BlockPos.containing(x, y + i + 0.01, z); var s = level().getBlockState(b).getCollisionShape(level(), b); if (!s.isEmpty()) { double t = b.getY() + s.max(net.minecraft.core.Direction.Axis.Y); if (t <= y + 1.3) return t; } }
        return NONE;
    }
    private void settle() {
        double y = floor(getX(), getZ(), getY()); if (y != NONE && getY() - y < 0.02) { fall = 0; if (Math.abs(getY() - y) > 1e-4) setPos(getX(), y, getZ()); return; }
        fall = Math.min(1.5, fall + 0.04); setPos(getX(), y == NONE ? getY() - fall : Math.max(y, getY() - fall), getZ()); if (getY() < level().getMinY() - 40) discard(); DroneEntity d = lying(); if (d != null) seat(d);
    }

    @Override
    public boolean hurtServer(ServerLevel l, DamageSource s, float amount) {
        if (isRemoved()) return false;
        if (s.getDirectEntity() instanceof Player p && p.hasInfiniteMaterials()) { DroneEntity d = lying(); if (d != null) d.discard(); discard(); return true; }
        if (amount < 4) return false; hurt += amount; if (hurt < 60) return true;
        DroneEntity d = lying(); boolean loaded = d != null || !stock.isEmpty(); if (d != null) d.discard(); stock.clear(); discard();
        l.explode(this, getX(), getY() + 1, getZ(), loaded ? 4f : 1.5f, Level.ExplosionInteraction.NONE); l.sendParticles(com.monolith.f35b.Fx.LARGE_SMOKE, true, true, getX(), getY() + 1, getZ(), 40, 1, 0.6, 1, 0.05); return true;
    }
    @Override public boolean isPickable() { return !isRemoved(); }

    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        entityData.set(YAW, (float) n.getDoubleOr("yaw", 0)); drone = n.read("drone", net.minecraft.core.UUIDUtil.CODEC).orElse(null); owner = n.read("owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null); stock.clear(); for (ItemStack s : n.listOrEmpty("stock", ItemStack.CODEC)) stock.add(s); count();
    }
    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        o.putDouble("yaw", yaw()); if (drone != null) o.store("drone", net.minecraft.core.UUIDUtil.CODEC, drone); if (owner != null) o.store("owner", net.minecraft.core.UUIDUtil.CODEC, owner); var l = o.list("stock", ItemStack.CODEC); for (ItemStack s : stock) l.add(s);
    }

    /** Sets it up on the ground, its rail pointing where he looks. */
    public static class Set extends net.minecraft.world.item.Item {
        public Set(Properties p) { super(p); }
        @Override
        public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            BlockPos b = c.getClickedPos().relative(c.getClickedFace()); CatapultEntity e = new CatapultEntity(MonolithF35B.CATAPULT, l); Player p = c.getPlayer();
            e.place(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, p == null ? 180 : p.getYRot(), p); l.addFreshEntity(e); if (p == null) return InteractionResult.SUCCESS;
            if (!p.hasInfiniteMaterials()) c.getItemInHand().shrink(1); say(p, "cat_set"); return InteractionResult.SUCCESS;
        }
    }
}
