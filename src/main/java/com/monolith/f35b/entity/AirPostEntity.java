package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.war.War;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What guards a place without a crew: the tower «Pantsir-SMD» with its forty-eight small missiles, and the radar «Rosa» on three legs,
 * which tells its people what is coming and lets the towers and domes round it see farther. Both came with the mod «Rockets».
 */
public class AirPostEntity extends Entity {
    public static final int OFF = 0, DRONES = 1, ALL = 2, FULL = 48;
    /** How far the tower reaches, how far the radar hears, and how near to it a tower has to stand to be told by it. */
    /** For the trials: how many missiles all of them have sent up. */
    public static int sent;
    /** What is falling is seen from half as far again. */
    private static final double FAST = 1.6;
    public static final double WATCH = 140, HEARS = 320, HELP = 160;
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(AirPostEntity.class, EntityDataSerializers.INT), ROUNDS = SynchedEntityData.defineId(AirPostEntity.class, EntityDataSerializers.INT), SEEN = SynchedEntityData.defineId(AirPostEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BASE = SynchedEntityData.defineId(AirPostEntity.class, EntityDataSerializers.FLOAT), YAW = SynchedEntityData.defineId(AirPostEntity.class, EntityDataSerializers.FLOAT), PITCH = SynchedEntityData.defineId(AirPostEntity.class, EntityDataSerializers.FLOAT);
    /** The axle of the racks and the mouths of the twelve tubes with the racks level, metres right, up and behind; four missiles sit in every tube. */
    public static final V3 AXLE = new V3(0, 2.15, -0.10);
    public static final V3[] TUBES = new V3[12];
    static { for (int i = 0; i < 12; i++) TUBES[i] = new V3(i % 2 == 0 ? i / 2 % 2 == 0 ? 1.42 : 0.99 : i / 2 % 2 == 0 ? -1.46 : -1.03, 2.58 - 0.43 * (i / 4), -2.5); }

    /** The client's: how it stands, degrees. */
    public float yaw, yawOld, pitch, pitchOld, spin, spinOld; private boolean met;
    private UUID owner; private double hurt; private int gap, wait, alarm; private Entity prey; private boolean told;
    private final Map<Integer, Integer> taken = new HashMap<>();
    /** What it has brought down or met in the air. */
    public int shots;

    public AirPostEntity(EntityType<? extends AirPostEntity> t, Level l) { super(t, l); blocksBuilding = true; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(MODE, OFF); b.define(ROUNDS, 0); b.define(SEEN, 0); b.define(BASE, 0f); b.define(YAW, 0f); b.define(PITCH, 0f); }

    public boolean radar() { return getType() == MonolithF35B.ROSA; }
    public int mode() { return entityData.get(MODE); }
    public void mode(int m) { entityData.set(MODE, m); }
    public int rounds() { return entityData.get(ROUNDS); }
    public void rounds(int n) { entityData.set(ROUNDS, Math.max(0, Math.min(FULL, n))); }
    /** How many strangers the radar has before it. */
    public int seen() { return entityData.get(SEEN); }
    public float base() { return entityData.get(BASE); }
    public UUID owner() { return owner; }
    public String side() { return owner == null ? null : "p:" + owner; }
    public void place(double x, double y, double z, float yaw, Player p) { setPos(x, y, z); entityData.set(BASE, yaw); entityData.set(YAW, yaw); owner = p == null ? null : p.getUUID(); mode(radar() ? DRONES : OFF); }

    // ------------------------------------------------------------------ friend and foe
    /** Whether these are the owner's people. */
    public boolean ours(String side) {
        if (side == null || owner == null) return false; if (side.equals(side())) return true; if (!side.startsWith("p:")) return false;
        try { return War.friends(owner, UUID.fromString(side.substring(2))); } catch (IllegalArgumentException x) { return false; }
    }
    private boolean foe(Entity e, boolean planes) {
        if (e == this || e.isRemoved() || !e.isAlive()) return false;
        if (e instanceof ShellEntity s) { int k = s.kind(); return (ShellEntity.skims(k) || ShellEntity.strike(k) || k == ShellEntity.ROCKET || k == ShellEntity.THERMO || k == ShellEntity.HE152) && s.vehicle() != this && !ours(Sides.of(s.vehicle())) && coming(s.position(), s.flight()); }
        if (e instanceof DroneEntity d) return d.flying() && !ours(d.side());
        return planes && (e instanceof AircraftEntity || e instanceof HeliEntity) && Sides.air(e) && !Sides.hidden(e) && Sides.of(e) != null && !ours(Sides.of(e));
    }
    /** Whether a thing on this way passes close by. */
    private boolean coming(Vec3 at, Vec3 v) {
        double q = v.lengthSqr(); if (q < 0.01) return false; Vec3 to = position().subtract(at); double t = to.dot(v) / q;
        return t > 0 && at.add(v.scale(t)).distanceTo(position()) < 64;
    }
    /** A working radar of the same people near this place. */
    public static boolean told(ServerLevel l, Vec3 at, java.util.function.Predicate<AirPostEntity> whose) {
        for (AirPostEntity e : l.getEntitiesOfClass(AirPostEntity.class, new AABB(at, at).inflate(HELP), e -> e.radar() && e.mode() != OFF && !Jam.on(e))) if (whose.test(e)) return true; return false;
    }

    // ------------------------------------------------------------------ life
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            yawOld = yaw; pitchOld = pitch; spinOld = spin; if (!met) { yaw = yawOld = entityData.get(YAW); pitch = pitchOld = entityData.get(PITCH); met = true; }
            yaw += net.minecraft.util.Mth.wrapDegrees(entityData.get(YAW) - yaw) * 0.6f; pitch += (entityData.get(PITCH) - pitch) * 0.6f; if (mode() != OFF) spin += radar() ? 4.5f : 7f; return;
        }
        ServerLevel l = (ServerLevel) level();
        if (!onGround()) { setDeltaMovement(getDeltaMovement().add(0, -0.05, 0)); move(MoverType.SELF, getDeltaMovement()); if (getY() < l.getMinY() - 40) { discard(); return; } } else setDeltaMovement(Vec3.ZERO);
        if (gap > 0) gap--; if (alarm > 0) alarm--;
        if (mode() == OFF || Jam.on(this)) { prey = null; if (seen() != 0) entityData.set(SEEN, 0); return; }
        if (radar()) { if (tickCount % 10 == 0) listen(l); } else guard(l);
    }

    private void guard(ServerLevel l) {
        if (tickCount % 100 == 7 && FULL - rounds() >= 4) Shells.fetch(this, Shells.stores(l, this, 5));             // out of a crate beside it
        if (rounds() <= 0) { prey = null; if (Shells.free(this) && ++wait > 300) { wait = 0; rounds(FULL); } return; }
        if (tickCount % 40 == 3) told = told(l, position(), e -> ours(e.side()) || owner == null); taken.values().removeIf(t -> t < tickCount);
        double r = WATCH * (told ? 1.5 : 1); boolean planes = mode() == ALL;
        if (prey != null && (prey.distanceTo(this) > r * (prey instanceof ShellEntity ? FAST : 1) * 1.2 || !foe(prey, planes))) prey = null;
        if (prey == null && tickCount % 2 == 0) prey = next(l, r, planes);
        if (prey == null) { entityData.set(PITCH, Math.max(0, entityData.get(PITCH) - 1.5f)); return; }
        V3 axle = new V3(getX(), getY() + AXLE.y, getZ()); Vec3 c = prey.position().add(0, prey.getBbHeight() * 0.4, 0); double dx = c.x - axle.x, dy = c.y - axle.y, dz = c.z - axle.z, flat = Math.hypot(dx, dz);
        float wantYaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), wantPitch = (float) Math.max(0, Math.min(80, Math.toDegrees(Math.atan2(dy, flat)))), yaw = entityData.get(YAW), pitch = entityData.get(PITCH);
        float a = net.minecraft.util.Mth.wrapDegrees(wantYaw - yaw), b = wantPitch - pitch; yaw = net.minecraft.util.Mth.wrapDegrees(yaw + Math.max(-15, Math.min(15, a))); pitch += Math.max(-10, Math.min(10, b)); entityData.set(YAW, yaw); entityData.set(PITCH, pitch);
        if (gap > 0 || Math.abs(a) > 16 || Math.abs(b) > 16) return;
        fire(l, prey); taken.put(prey.getId(), tickCount + 34); prey = null;
    }
    /** Where a point of the racks is now. */
    private V3 onRacks(V3 p) {
        double q = Math.toRadians(entityData.get(PITCH)), y = p.y - AXLE.y, z = p.z - AXLE.z;
        return new V3(getX(), getY(), getZ()).add(Quat.fromYawPitchRoll(entityData.get(YAW), 0, 0).rot(new V3(p.x, AXLE.y + y * Math.cos(q) - z * Math.sin(q), AXLE.z + y * Math.sin(q) + z * Math.cos(q))));
    }
    private void fire(ServerLevel l, Entity t) {
        double q = Math.toRadians(entityData.get(PITCH)); V3 dir = Quat.fromYawPitchRoll(entityData.get(YAW), 0, 0).rot(new V3(0, Math.sin(q), -Math.cos(q)));
        V3 from = onRacks(TUBES[(FULL - rounds()) / 4 % 12]); Player p = owner == null ? null : l.getPlayerByUUID(owner);
        ShellEntity.sam(l, this, p, from, dir, t, ShellEntity.TAMIR).from("smd"); rounds(rounds() - 1); shots++; sent++; gap = 4;
        l.sendParticles(com.monolith.f35b.Fx.CLOUD, true, true, from.x - dir.x * 3.4, from.y - dir.y * 3.4, from.z - dir.z * 3.4, 10, 0.2, 0.2, 0.2, 0.05);
    }
    private Entity next(ServerLevel l, double r, boolean planes) {
        Entity best = null; double near = 1e18; Vec3 eye = position().add(0, 3.6, 0);
        for (Entity e : l.getEntities(this, new AABB(position(), position()).inflate(r * FAST), e -> e instanceof ShellEntity || e instanceof DroneEntity || planes && (e instanceof AircraftEntity || e instanceof HeliEntity))) {
            if (taken.containsKey(e.getId()) || !foe(e, planes)) continue;
            double d = e.distanceToSqr(this); if (d > r * r * (e instanceof ShellEntity ? FAST * FAST : 1)) continue; if (e instanceof ShellEntity) d *= 0.1;                    // what is falling already goes first
            if (d < near && l.clip(new ClipContext(eye, e.position().add(0, e.getBbHeight() * 0.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) { near = d; best = e; }
        }
        return best;
    }

    /** The radar: how many strangers there are, and a word to its people about each new one. */
    private void listen(ServerLevel l) {
        taken.values().removeIf(t -> t < tickCount); int n = 0; Entity fresh = null; double near = 1e18;
        for (Entity e : l.getAllEntities()) {
            if (!(e instanceof DroneEntity || e instanceof ShellEntity || e instanceof AircraftEntity || e instanceof HeliEntity) || e.distanceToSqr(this) > HEARS * HEARS || !foe(e, true)) continue;
            n++; boolean known = taken.containsKey(e.getId()); taken.put(e.getId(), tickCount + 200); double d = e.distanceToSqr(this); if (!known && d < near) { near = d; fresh = e; }
        }
        entityData.set(SEEN, n); if (fresh == null || alarm > 0) return; alarm = 30;
        l.playSound(null, getX(), getY() + 1.5, getZ(), MonolithF35B.SND_LOCK, SoundSource.BLOCKS, 0.9f, 1.15f);
        Component m = Component.translatable("hud.monolith_f35b.rosa_alarm", fresh.getName(), (int) Math.sqrt(near), Component.translatable("hud.monolith_f35b.side_" + Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(fresh.getX() - getX(), getZ() - fresh.getZ())) / 45), 8)));
        for (var p : l.players()) if (p.distanceToSqr(this) < 96 * 96 && (owner == null || ours(Sides.player(p)))) p.displayClientMessage(m, true);
    }

    // ------------------------------------------------------------------ hands
    private static void say(Player p, String k, Object... a) { p.displayClientMessage(Component.translatable("hud.monolith_f35b." + k, a), true); }
    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!radar() && Shells.load(this, p, hand)) return InteractionResult.SUCCESS;
        if (!(level() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        if (owner == null) owner = p.getUUID();
        if (!ours(Sides.player(p)) && !p.hasInfiniteMaterials()) { say(p, "post_alien"); return InteractionResult.SUCCESS; }
        if (p.isSecondaryUseActive()) { fold(l, p); return InteractionResult.SUCCESS; }
        if (com.monolith.f35b.block.Touch.held(p)) return InteractionResult.SUCCESS;
        mode((mode() + 1) % (radar() ? 2 : 3)); playSound(MonolithF35B.SND_SERVO, 0.7f, mode() == OFF ? 0.8f : 1.5f);
        if (radar()) say(p, "rosa_" + mode(), seen()); else say(p, "smd_" + mode(), rounds(), FULL); return InteractionResult.SUCCESS;
    }
    private void give(ServerLevel l, Player p, ItemStack s) { if (!p.getInventory().add(s)) spawnAtLocation(l, s); }
    private void fold(ServerLevel l, Player p) {
        var r = radar() ? null : com.monolith.f35b.ammo.Rounds.of("smd", "shot");
        if (r != null && !Shells.free(this)) for (int n = rounds() / r.n(); n > 0; n -= r.stack()) give(l, p, r.one().copyWithCount(Math.min(n, r.stack())));
        give(l, p, new ItemStack(radar() ? MonolithF35B.ROSA_ITEM : MonolithF35B.SMD_ITEM)); l.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_RAMP, SoundSource.PLAYERS, 0.7f, 1f); discard();
    }

    @Override
    public boolean hurtServer(ServerLevel l, DamageSource s, float amount) {
        if (isRemoved()) return false;
        if (s.getDirectEntity() instanceof Player p && p.hasInfiniteMaterials()) { discard(); return true; }
        if (amount < (radar() ? 1 : 5)) return false; hurt += amount; if (hurt < (radar() ? 30 : 160)) { l.sendParticles(com.monolith.f35b.Fx.ELECTRIC_SPARK, getX(), getY() + (radar() ? 1.6 : 2), getZ(), 12, 0.5, 0.5, 0.5, 0.2); return true; }
        boolean loaded = rounds() > 0; discard(); l.explode(this, getX(), getY() + 1.4, getZ(), radar() ? 1f : loaded ? 5f : 2.5f, Level.ExplosionInteraction.NONE);
        l.sendParticles(com.monolith.f35b.Fx.LARGE_SMOKE, true, true, getX(), getY() + 1.5, getZ(), radar() ? 14 : 60, 1, 0.9, 1, 0.05); l.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_TANK_HIT, SoundSource.BLOCKS, 1f, 1.2f); return true;
    }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity by) { return !isRemoved() && !radar(); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 220 * 220; }

    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        entityData.set(BASE, (float) n.getDoubleOr("base", 0)); entityData.set(YAW, (float) n.getDoubleOr("yaw", 0)); mode(Math.floorMod(n.getIntOr("mode", 0), 3)); rounds(n.getIntOr("rounds", 0)); hurt = n.getDoubleOr("hurt", 0); shots = n.getIntOr("shots", 0); owner = n.read("owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
    }
    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        o.putDouble("base", base()); o.putDouble("yaw", entityData.get(YAW)); o.putInt("mode", mode()); o.putInt("rounds", rounds()); o.putDouble("hurt", hurt); o.putInt("shots", shots); if (owner != null) o.store("owner", net.minecraft.core.UUIDUtil.CODEC, owner);
    }

    /** Sets one of them up on the ground. */
    public static class Set extends Item {
        private final boolean radar;
        public Set(Properties p, boolean radar) { super(p); this.radar = radar; }
        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            BlockPos b = c.getClickedPos().relative(c.getClickedFace()); Player p = c.getPlayer(); AirPostEntity e = new AirPostEntity(radar ? MonolithF35B.ROSA : MonolithF35B.SMD, l);
            com.monolith.f35b.block.Touch.held(p); float yaw = p == null ? 180 : radar ? p.getYRot() : Math.round(p.getYRot() / 90) * 90f; e.place(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, yaw, p);
            if (!l.noCollision(e, e.getBoundingBox().deflate(0.1))) { if (p != null) say(p, "post_tight"); return InteractionResult.FAIL; }
            if (p != null && p.hasInfiniteMaterials() || !com.monolith.f35b.war.Conf.main.finite_shells) e.rounds(FULL);
            l.addFreshEntity(e); l.playSound(null, e.getX(), e.getY(), e.getZ(), MonolithF35B.SND_RAMP, SoundSource.PLAYERS, 0.8f, 1.1f); if (p == null) return InteractionResult.SUCCESS;
            if (!p.hasInfiniteMaterials()) c.getItemInHand().shrink(1); say(p, radar ? "rosa_set" : "smd_set"); return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, java.util.function.Consumer<Component> out, net.minecraft.world.item.TooltipFlag f) { out.accept(Component.translatable("item.monolith_f35b." + (radar ? "rosa" : "smd") + ".tip").withStyle(net.minecraft.ChatFormatting.GRAY)); }
    }
}
