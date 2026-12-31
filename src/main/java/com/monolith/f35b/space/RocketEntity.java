package com.monolith.f35b.space;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.war.War;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

/**
 * The table of a launch pad and the rocket on it. The rocket is put together by hand out of its sections, filled with kerosene and sent up after a minute's count.
 * In flight the entity itself stays on the ground: how high the rocket is follows from the clock alone, so every side sees the same.
 */
public class RocketEntity extends Entity {
    public static final int CORE = 1, SIDE = 2, TOP = 4, EYE = 8, LINK = 16, ROD = 32, LOAD = EYE | LINK | ROD;
    public static final int STAND = 0, COUNTS = 1, FLIES = 2;
    /** Cans to fill it, ticks of the count, ticks with the fire lit before it leaves, and the end of what one sees of it. */
    public static final int CANS = 16, COUNT = 1200, HOLD = 50, GONE = HOLD + 460;
    /** Ticks after it has left the table: the boosters fall away, the first stage, the nose opens. */
    public static final int T_SIDE = 215, T_CORE = 315, T_NOSE = 365;
    private static final EntityDataAccessor<Integer> PARTS = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.INT), STATE = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.INT), FUEL = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> ZERO = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.LONG);
    /** For the trials: the minute is as long as this. */
    public static int count = COUNT;
    /** Client: what is heard and seen of it besides the thing itself. */
    public static java.util.function.Consumer<RocketEntity> clientEffects;

    private UUID owner; private double hurt; private long sure;
    /** The client's: how far each new section still is over its place, ticks. */
    public final int[] comes = new int[6]; private int had = -1;

    public RocketEntity(EntityType<? extends RocketEntity> t, Level l) { super(t, l); blocksBuilding = true; noPhysics = true; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(PARTS, 0); b.define(STATE, STAND); b.define(FUEL, 0); b.define(ZERO, 0L); }
    public void place(double x, double y, double z, Player p) { setPos(x, y, z); owner = p == null ? null : p.getUUID(); }
    public int parts() { return entityData.get(PARTS); }
    public boolean has(int bit) { return (parts() & bit) != 0; }
    public int state() { return entityData.get(STATE); }
    public int fuel() { return entityData.get(FUEL); }
    /** Everything is in its place and the tanks are full. */
    public boolean ready() { return state() == STAND && has(CORE) && has(SIDE) && has(TOP) && has(LOAD) && fuel() >= CANS; }
    private void parts(int p) { entityData.set(PARTS, p); refreshDimensions(); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> a) { super.onSyncedDataUpdated(a); if (PARTS.equals(a) || STATE.equals(a)) refreshDimensions(); }
    @Override public EntityDimensions getDimensions(Pose p) { int k = state() == FLIES ? 0 : parts(); return EntityDimensions.scalable((k & SIDE) != 0 ? 5f : 3.2f, (k & LOAD) != 0 ? 30 : (k & TOP) != 0 ? 23.4f : (k & CORE) != 0 ? 15 : 1.2f); }

    // ------------------------------------------------------------------ the flight, by the clock
    /** Ticks since the engines were lit, negative while the count runs. */
    public double since(float pt) { return level().getGameTime() - entityData.get(ZERO) + pt; }
    /** Metres over the table, so many ticks after it has left it. */
    public static double height(double t) { if (t <= 0) return 0; double s = t / 20; return 1.1 * s * s + 0.024 * s * s * s; }
    public static double speed(double t) { double s = Math.max(0, t / 20); return 2.2 * s + 0.072 * s * s; }
    /** It leans to the east as it goes, radians, and is so far off. */
    public static double lean(double t) { double s = Math.max(0, t / 20 - 7); return Math.min(0.75, 0.045 * s); }
    public static double drift(double t) { double x = 0; for (double q = 140; q < t; q += 4) x += Math.sin(lean(q)) * speed(q) * 0.2; return x; }

    // ------------------------------------------------------------------ life
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            int now = parts(); if (had >= 0) for (int i = 0; i < 6; i++) if ((now & ~had & 1 << i) != 0) comes[i] = 60; had = now; for (int i = 0; i < 6; i++) if (comes[i] > 0) comes[i]--;
            if (clientEffects != null) clientEffects.accept(this); return;
        }
        ServerLevel l = (ServerLevel) level(); if (state() == STAND) return; long t = (long) since(0);
        if (state() == COUNTS) {
            long left = -t; if (left > 0 && left % 20 == 0) { long s = left / 20; if (s == 30 || s == 10 || s <= 5) near(l, "rocket_t", s); if (s % 10 == 0 || s <= 10) l.playSound(null, getX(), getY() + 2, getZ(), MonolithF35B.SND_LOCK, SoundSource.BLOCKS, 3f, s <= 10 ? 1.4f : 1f); if (s == 30) l.playSound(null, getX(), getY() + 4, getZ(), MonolithF35B.SND_SIREN, SoundSource.BLOCKS, 2f, 0.9f); }
            if (t >= 0) { entityData.set(STATE, FLIES); Cosmodrome.arms(l, blockPosition(), false); refreshDimensions(); l.playSound(null, getX(), getY() + 1, getZ(), MonolithF35B.SND_ORESHNIK, SoundSource.BLOCKS, 6f, 0.85f); }
            return;
        }
        if (t < HOLD + 60 && t % 5 == 0) for (Entity e : l.getEntities(this, new AABB(position(), position()).inflate(13, 6, 13))) { double d = Math.hypot(e.getX() - getX(), e.getZ() - getZ()); if (d < 12 && !(e instanceof RocketEntity)) { e.hurtServer(l, l.damageSources().inFire(), (float) (9 * (1 - d / 13))); e.igniteForSeconds(4); } }
        if (t == HOLD) Orbit.tellAll(l.getServer(), "§6[Космос] §f" + Orbit.whose(owner, name()) + " запускает ракету: " + Orbit.title(load()), "§6[Space] §f" + Orbit.whose(owner, name()) + " launches a rocket: " + Orbit.titleEn(load()));
        if (t >= GONE) { String k = load(); UUID by = owner; parts(0); entityData.set(FUEL, 0); entityData.set(STATE, STAND); hurt = 0; Cosmodrome.arms(l, blockPosition(), true); refreshDimensions(); Orbit.add(l.getServer(), by, name(), k); com.monolith.f35b.war.Story.launched(by); }
    }
    private String name() { Player p = owner == null ? null : level().getPlayerByUUID(owner); return p == null ? owner == null ? "?" : War.nameOfMan(owner.toString()) : p.getGameProfile().name(); }
    private String load() { return has(EYE) ? "eye" : has(LINK) ? "link" : "rod"; }
    private void near(ServerLevel l, String k, Object... a) { Component m = Component.translatable("hud.monolith_f35b." + k, a); for (var p : l.players()) if (p.distanceToSqr(this) < 260 * 260) p.displayClientMessage(m, true); }
    static void say(Player p, String k, Object... a) { p.displayClientMessage(Component.translatable("hud.monolith_f35b." + k, a), true); }

    // ------------------------------------------------------------------ hands
    private boolean ours(Player p) { return owner == null || War.friends(owner, p.getUUID()); }
    private static Item item(int bit) { return switch (bit) { case CORE -> MonolithF35B.ROCKET_CORE; case SIDE -> MonolithF35B.ROCKET_SIDE; case TOP -> MonolithF35B.ROCKET_TOP; case EYE -> MonolithF35B.SAT_EYE; case LINK -> MonolithF35B.SAT_LINK; default -> MonolithF35B.SAT_ROD; }; }
    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS; if (!(level() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        if (owner == null) owner = p.getUUID(); if (!ours(p) && !p.hasInfiniteMaterials()) { say(p, "post_alien"); return InteractionResult.SUCCESS; }
        ItemStack s = p.getItemInHand(hand); if (state() == FLIES) return InteractionResult.SUCCESS;
        if (s.getItem() instanceof Cosmodrome.Section q) {
            int k = parts(); String no = state() != STAND ? "rocket_counts" : (k & q.bit) != 0 || (q.bit & LOAD) != 0 && has(LOAD) ? "rocket_has" : q.bit != CORE && !has(CORE) ? "rocket_first" : (q.bit & LOAD) != 0 && !has(TOP) ? "rocket_second" : null;
            if (no != null) { say(p, no); return InteractionResult.SUCCESS; }
            parts(k | q.bit); if (!p.hasInfiniteMaterials()) s.shrink(1); l.playSound(null, getX(), getY() + 3, getZ(), MonolithF35B.SND_RAMP, SoundSource.BLOCKS, 1.5f, 0.7f); p.displayClientMessage(status(), true); return InteractionResult.SUCCESS;
        }
        if (s.is(com.monolith.f35b.oil.Oil.of("can_kerosene"))) {
            if (state() != STAND || !has(CORE)) { say(p, state() != STAND ? "rocket_counts" : "rocket_first"); return InteractionResult.SUCCESS; }
            int n = Math.min(CANS - fuel(), p.isSecondaryUseActive() ? s.getCount() : 1); if (n <= 0) { say(p, "rocket_full"); return InteractionResult.SUCCESS; }
            entityData.set(FUEL, fuel() + n); if (!p.hasInfiniteMaterials()) { s.shrink(n); give(l, p, new ItemStack(com.monolith.f35b.oil.Oil.of("can_empty"), n)); } l.playSound(null, getX(), getY() + 1, getZ(), net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1f, 0.8f); p.displayClientMessage(status(), true); return InteractionResult.SUCCESS;
        }
        if (!s.isEmpty()) { p.displayClientMessage(status(), true); return InteractionResult.SUCCESS; }
        if (state() == COUNTS) { entityData.set(STATE, STAND); Orbit.tellAll(l.getServer(), "§6[Космос] §fПуск отменён: " + p.getGameProfile().name(), "§6[Space] §fThe launch is called off: " + p.getGameProfile().name()); return InteractionResult.SUCCESS; }
        if (p.isSecondaryUseActive()) { apart(l, p); return InteractionResult.SUCCESS; }
        if (!ready()) { p.displayClientMessage(status(), true); return InteractionResult.SUCCESS; }
        if (l.getGameTime() > sure) { sure = l.getGameTime() + 120; say(p, "rocket_sure"); return InteractionResult.SUCCESS; }
        start(l); return InteractionResult.SUCCESS;
    }
    /** The count begins. */
    public void start(ServerLevel l) {
        entityData.set(ZERO, l.getGameTime() + count); entityData.set(STATE, COUNTS); sure = 0; int s = count / 20, x = getBlockX(), z = getBlockZ();
        Orbit.tellAll(l.getServer(), "§6[Космос] §f" + Orbit.whose(owner, name()) + " готовит пуск: " + Orbit.title(load()) + ", через " + s + " с, " + x + " / " + z, "§6[Space] §f" + Orbit.whose(owner, name()) + " prepares a launch: " + Orbit.titleEn(load()) + ", in " + s + " s, " + x + " / " + z);
    }
    private Component status() {
        MutableComponent c = Component.empty(); String[] n = {"rocket_p0", "rocket_p1", "rocket_p2", "rocket_p3"}; boolean[] on = {has(CORE), has(SIDE), has(TOP), has(LOAD)};
        for (int i = 0; i < 4; i++) c.append(Component.translatable("hud.monolith_f35b." + n[i]).append(on[i] ? " ✔  " : " ✖  ").withStyle(on[i] ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GRAY));
        return c.append(Component.translatable("hud.monolith_f35b.rocket_fuel", fuel(), CANS).withStyle(fuel() >= CANS ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GOLD));
    }
    private void give(ServerLevel l, Player p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }
    /** The last section comes off; when there is none left, the pad itself. */
    private void apart(ServerLevel l, Player p) {
        for (int b : new int[]{EYE, LINK, ROD, TOP, SIDE, CORE}) if (has(b)) { parts(parts() & ~b); if (b == CORE && fuel() > 0) { give(l, p, new ItemStack(com.monolith.f35b.oil.Oil.of("can_kerosene"), fuel())); entityData.set(FUEL, 0); } give(l, p, new ItemStack(item(b))); l.playSound(null, getX(), getY() + 3, getZ(), MonolithF35B.SND_RAMP, SoundSource.BLOCKS, 1.2f, 1f); p.displayClientMessage(status(), true); return; }
        if (l.getGameTime() > sure) { sure = l.getGameTime() + 120; say(p, "pad_sure"); return; }
        Cosmodrome.remove(l, blockPosition()); give(l, p, new ItemStack(MonolithF35B.PAD_ITEM)); discard();
    }

    @Override
    public boolean hurtServer(ServerLevel l, DamageSource s, float amount) {
        if (isRemoved() || state() == FLIES || parts() == 0 || amount < 4) return false; if (s.getEntity() instanceof Player p && ours(p) && s.getDirectEntity() == p && !p.hasInfiniteMaterials()) return false;
        hurt += amount; if (hurt < 90) { l.sendParticles(com.monolith.f35b.Fx.ELECTRIC_SPARK, getX(), getY() + 6, getZ(), 24, 1.4, 5, 1.4, 0.3); return true; }
        boolean fuelled = fuel() >= 4; hurt = 0; parts(0); entityData.set(FUEL, 0); entityData.set(STATE, STAND);
        l.explode(this, getX(), getY() + 3, getZ(), fuelled ? 9f : 4f, fuelled, Level.ExplosionInteraction.NONE); for (var p : l.players()) if (p.distanceToSqr(this) < 1200 * 1200) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new com.monolith.f35b.net.ModNetwork.Blast(getX(), getY(), getZ(), fuelled ? 1 : 0));
        Orbit.tellAll(l.getServer(), "§6[Космос] §cРакета взорвана на старте! §f" + getBlockX() + " / " + getBlockZ(), "§6[Space] §cA rocket was blown up on its pad! §f" + getBlockX() + " / " + getBlockZ()); return true;
    }
    @Override public boolean isPickable() { return !isRemoved() && state() != FLIES; }
    @Override public boolean canBeCollidedWith(Entity by) { return !isRemoved() && state() != FLIES && has(CORE); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 700 * 700; }

    @Override
    protected void readAdditionalSaveData(ValueInput n) { entityData.set(PARTS, n.getIntOr("parts", 0)); entityData.set(FUEL, n.getIntOr("fuel", 0)); hurt = n.getDoubleOr("hurt", 0); owner = n.read("owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null); int st = n.getIntOr("state", 0); if (st == FLIES) { entityData.set(STATE, FLIES); entityData.set(ZERO, n.getLongOr("zero", 0)); } refreshDimensions(); }
    @Override
    protected void addAdditionalSaveData(ValueOutput o) { o.putInt("parts", parts()); o.putInt("fuel", fuel()); o.putDouble("hurt", hurt); o.putInt("state", state()); o.putLong("zero", entityData.get(ZERO)); if (owner != null) o.store("owner", net.minecraft.core.UUIDUtil.CODEC, owner); }
}
