package com.monolith.f35b.entity;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.suit.Exo;
import com.monolith.f35b.suit.Gear;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.suit.Style;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The warlord: a man half as tall again as any other, in black plate on a frame. He comes out of the smoke the way villains do, and everybody near sees it as a film sees it.
 * Then he fights, in three parts: with his gun and his boots; behind a shield as long as his guard lives, with mortars on call; and at last out of his mind, leaping.
 * Every blow of his can be seen coming and stepped out of. Whoever has had a share in it is paid by his share.
 */
public class WarlordEntity extends SoldierEntity {
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(WarlordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHIELD = SynchedEntityData.defineId(WarlordEntity.class, EntityDataSerializers.BOOLEAN), EYES = SynchedEntityData.defineId(WarlordEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int WAIT = 0, SCENE = 1, FIRST = 2, SECOND = 3, THIRD = 4, FALL = 5;
    /** What his body does, see the renderer. */
    public static final int STRIDE = 20, STAND = 21, AIM = 22, THROW = 23, LIFT = 24, SLAM = 25, CALL = 26, CROUCH = 27, KNEEL = 28;
    /** How long the film of his coming lasts, and that of his end. */
    public static final int OPENING = 150, ENDING = 76;
    private static final double NEAR = 72;
    private static final Map<UUID, Long> WATCHING = new HashMap<>();

    private int time, move, clock, rest = 30, alone, shells, since; private double facing; private Vec3 spot; private Player prey; private boolean called;
    private final Map<UUID, Float> shares = new HashMap<>(); private final Map<ServerPlayer, ServerBossEvent> bars = new HashMap<>(); private final List<double[]> marks = new ArrayList<>(); private final List<SoldierEntity> guard = new ArrayList<>();

    public WarlordEntity(EntityType<? extends SoldierEntity> t, Level l) { super(t, l); xpReward = 200; }
    public static AttributeSupplier.Builder attributes() { return SoldierEntity.attributes().add(Attributes.MAX_HEALTH, 750).add(Attributes.ARMOR, 14).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.STEP_HEIGHT, 1.5).add(Attributes.SCALE, 1.5); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(STAGE, WAIT); b.define(SHIELD, false); b.define(EYES, false); }
    public int stage() { return entityData.get(STAGE); }
    public boolean shielded() { return entityData.get(SHIELD); }
    public boolean burns() { return entityData.get(EYES); }
    public List<SoldierEntity> guard() { return guard; }
    public int move() { return move; }

    /** Whoever watches the film cannot be hurt while it runs. */
    public static void init() { ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, n) -> { if (WATCHING.isEmpty() || !(e instanceof ServerPlayer p)) return true; Long till = WATCHING.get(p.getUUID()); if (till == null) return true; if (p.level().getGameTime() > till) { WATCHING.remove(p.getUUID()); return true; } return false; }); }

    /** Calls him up at a place, or says why he cannot come. */
    public static WarlordEntity call(ServerLevel l, Vec3 at) { WarlordEntity w = MonolithF35B.WARLORD.create(l, EntitySpawnReason.EVENT); if (w == null) return null; w.setPos(at.x, at.y, at.z); l.addFreshEntity(w); return w; }

    @Override protected void addAdditionalSaveData(ValueOutput o) { super.addAdditionalSaveData(o); o.putInt("stage", stage()); o.putBoolean("called", called); }
    @Override protected void readAdditionalSaveData(ValueInput n) { super.readAdditionalSaveData(n); int s = n.getIntOr("stage", WAIT); called = n.getBooleanOr("called", false); if (s != WAIT) { entityData.set(STAGE, s == SCENE || s == FALL ? FIRST : s); entityData.set(EYES, true); } }
    @Override public boolean fireImmune() { return true; }
    /** As tall for a bullet as he is for the eye: the game measures a man again only when his size changes, and his has never been another. */
    @Override public void tick() { if (getBbHeight() < 2.6f) refreshDimensions(); super.tick(); }
    @Override public boolean causeFallDamage(double d, float k, DamageSource s) { return false; }
    @Override public void remove(RemovalReason r) { for (ServerBossEvent b : bars.values()) b.removeAllPlayers(); bars.clear(); if (r.shouldDestroy() && level() instanceof ServerLevel && getTags().contains(com.monolith.f35b.war.Boss.TAG)) com.monolith.f35b.war.Boss.over(); super.remove(r); }
    /** Within so many blocks of a place: ground he can come out on, under the open sky and level about him; null, there is none. */
    public static Vec3 ground(ServerLevel l, int x, int z, int far) {
        for (int r = 0; r <= far; r += 2) for (int i = 0, n = Math.max(1, r * 3); i < n; i++) {
            int a = x + (int) Math.round(Math.cos(Math.PI * 2 * i / n) * r), b = z + (int) Math.round(Math.sin(Math.PI * 2 * i / n) * r), y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, a, b); int good = 0;
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 1; dy >= -1; dy--) if (Posts.stand(l, new BlockPos(a + dx, y + dy, b + dz))) { good++; break; }
            if (good >= 42) return new Vec3(a + 0.5, y, b + 0.5);
        }
        return null;
    }

    // ------------------------------------------------------------------ what he is
    private boolean dressed;
    private void outfit() {
        dressed = true; side = Sides.ENEMY; raider(true); equipped(); setCustomName(Component.translatable("entity.monolith_f35b.warlord"));
        setAttached(Look.TYPE, Look.RAIDERS); setAttached(Look.RANK, 7); setAttached(Style.TYPE, "knight.3");
        put(EquipmentSlot.HEAD, "suit_h_reaper"); put(EquipmentSlot.CHEST, "suit_reaper"); getItemBySlot(EquipmentSlot.CHEST).set(Exo.TYPE, new Exo("heavy", Exo.FULL, "", "", Exo.USUAL));
        ItemStack gun = com.monolith.f35b.item.CarbineItem.gun("pecheneg", 100); setItemSlot(EquipmentSlot.MAINHAND, gun.isEmpty() ? new ItemStack(MonolithF35B.BULLDOG_ITEM) : gun); setDropChance(EquipmentSlot.MAINHAND, 0);
    }
    private void put(EquipmentSlot at, String id) { Gear g = Gear.ALL.get(id); if (g == null || g.item == null) return; ItemStack i = new ItemStack(g.item); i.set(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY); setItemSlot(at, i); setDropChance(at, 0); }

    // ------------------------------------------------------------------ his head
    @Override
    protected boolean brain(ServerLevel l) {
        if (!dressed) outfit(); time++;
        switch (stage()) {
            case WAIT -> { if (time % 5 == 0) { Player p = l.getNearestPlayer(getX(), getY(), getZ(), 60, e -> e instanceof Player q && !q.isSpectator() && q.isAlive()); if (p != null) begin(l, p); } }
            case SCENE -> scene(l);
            case FALL -> fall(l);
            default -> fight(l);
        }
        bars(l); return true;
    }
    private List<ServerPlayer> near(ServerLevel l, double r) { List<ServerPlayer> q = new ArrayList<>(); for (ServerPlayer p : l.players()) if (!p.isSpectator() && p.distanceToSqr(this) < r * r) q.add(p); return q; }
    private void face(double yaw) { setYRot((float) yaw); setYBodyRot((float) yaw); setYHeadRot((float) yaw); }
    private Vec3 ahead() { double a = Math.toRadians(facing); return new Vec3(-Math.sin(a), 0, Math.cos(a)); }
    private void sound(ServerLevel l, net.minecraft.sounds.SoundEvent s, float v, float p) { l.playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, v, p); }
    private void shake(ServerLevel l, float k, double r) { for (ServerPlayer p : near(l, r)) { CompoundTag t = new CompoundTag(); t.putFloat("k", (float) (k * Math.max(0.1, 1 - p.distanceTo(this) / r))); OsServer.tell(p, "shake", t); } }
    /** A film for everybody near. */
    private void film(ServerLevel l, int kind, int ticks) {
        CompoundTag t = new CompoundTag(); t.putInt("id", getId()); t.putInt("k", kind); t.putDouble("x", spot.x); t.putDouble("y", spot.y); t.putDouble("z", spot.z); t.putFloat("yaw", (float) facing);
        for (ServerPlayer p : near(l, NEAR)) { OsServer.tell(p, "scene", t); WATCHING.put(p.getUUID(), l.getGameTime() + ticks + 20); }
    }

    // ------------------------------------------------------------------ he comes
    private void begin(ServerLevel l, Player p) {
        spot = position(); facing = Math.toDegrees(Math.atan2(getX() - p.getX(), p.getZ() - getZ())); time = 0; entityData.set(STAGE, SCENE);
        // out of the smoke some paces behind the place where he is to stand, if the ground there allows it
        Vec3 d = ahead(); int back = 0; for (int i = 1; i <= 7; i++) { BlockPos q = BlockPos.containing(spot.subtract(d.scale(i))); boolean ok = false; for (int dy = 1; dy >= -1; dy--) if (Posts.stand(l, q.above(dy)) && Posts.top(l, q.above(dy + 2)) <= 0.2) { ok = true; break; } if (!ok) break; back = i; }
        Vec3 from = spot.subtract(d.scale(back)); int y = (int) Math.floor(spot.y); for (int dy = 1; dy >= -1; dy--) if (Posts.stand(l, BlockPos.containing(from.x, y + dy, from.z))) { y += dy; break; } setPos(from.x, back == 0 ? spot.y : y, from.z); face(facing); setInvisible(true); act(STAND);
        int n = Math.max(1, near(l, NEAR).size()); var h = getAttribute(Attributes.MAX_HEALTH); if (h != null) h.setBaseValue(500 + 250 * Math.min(8, n)); setHealth(getMaxHealth());
        film(l, 1, OPENING); sound(l, MonolithF35B.SND_SIREN, 1.2f, 0.72f); sound(l, SoundEvents.LIGHTNING_BOLT_THUNDER, 2.5f, 0.6f);
    }
    private void smoke(ServerLevel l, Vec3 at, int n, double w) { l.sendParticles(Fx.CAMPFIRE_COSY_SMOKE, true, true, at.x, at.y + 0.4, at.z, n, w, 0.5, w, 0.012); l.sendParticles(Fx.LARGE_SMOKE, true, true, at.x, at.y + 0.8, at.z, n, w, 0.9, w, 0.02); }
    private void scene(ServerLevel l) {
        face(facing); Vec3 d = ahead();
        if (time < 70 && time % 3 == 0) smoke(l, position().subtract(d.scale(1.2)), 9, 1.5); if (time == 12) setInvisible(false);
        double left = new Vec3(spot.x - getX(), 0, spot.z - getZ()).dot(d);
        if (time >= 14 && time < 64 && left > 0.1) { double v = Math.min(0.15, left); setDeltaMovement(d.x * v, getDeltaMovement().y, d.z * v); act(STRIDE); if (time % 11 == 0) step(l); } else if (time < 84) { setDeltaMovement(0, getDeltaMovement().y, 0); act(STAND); }
        if (time == 70) { entityData.set(EYES, true); sound(l, MonolithF35B.SND_RAIL_CHARGE, 1.5f, 0.55f); }
        if (time == 86) { act(CALL); sound(l, SoundEvents.RAVAGER_ROAR, 3f, 0.55f); shake(l, 1.4f, 60); }
        if (time == 94) called(l, 5, 6.5, true); if (time == 124) act(STAND);
        if (time >= OPENING) { entityData.set(STAGE, FIRST); time = 0; rest = 24; l.getServer().getPlayerList().broadcastSystemMessage(Component.literal("☠ Военачальник вышел: " + getBlockX() + " " + getBlockY() + " " + getBlockZ()).withColor(0xE8483C), false); com.monolith.f35b.os.Bridge.news("☠ Военачальник вышел: " + getBlockX() + " " + getBlockZ(), "☠ The warlord is out: " + getBlockX() + " " + getBlockZ()); }
    }
    private void step(ServerLevel l) { sound(l, SoundEvents.IRON_GOLEM_STEP, 1.8f, 0.5f); sound(l, MonolithF35B.SND_SERVO, 0.6f, 0.7f); shake(l, 0.35f, 26); l.sendParticles(new BlockParticleOption(Fx.BLOCK, l.getBlockState(blockPosition().below())), true, true, getX(), getY() + 0.1, getZ(), 14, 0.5, 0.05, 0.5, 0.1); }
    /** His men rise out of the smoke: behind him, or about the whole place. */
    private void called(ServerLevel l, int n, double r, boolean behind) {
        for (int i = 0; i < n; i++) {
            double a = behind ? Math.toRadians(facing + 180 - 62 + 124.0 * i / Math.max(1, n - 1)) : Math.PI * 2 * i / n + 0.4, x = getX() - Math.sin(a) * r, z = getZ() + Math.cos(a) * r; int y = -1; for (int dy = 3; dy >= -4; dy--) if (Posts.stand(l, BlockPos.containing(x, getY() + dy, z))) { y = (int) Math.floor(getY()) + dy; break; } if (y == -1) continue;
            SoldierEntity s = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.EVENT); if (s == null) return; s.side = Sides.ENEMY; s.role = i % 4 == 1 ? MG : i % 5 == 3 ? SNIPER : RIFLE; s.watch = (float) facing; s.setPos(x, y, z); s.setYRot((float) facing); s.setYBodyRot((float) facing); s.setYHeadRot((float) facing); l.addFreshEntity(s); guard.add(s); smoke(l, s.position(), 10, 0.5);
        }
    }

    // ------------------------------------------------------------------ he fights
    private boolean fair(Player p) { return p != null && p.isAlive() && !p.isCreative() && !p.isSpectator() && p.level() == level() && p.distanceToSqr(this) < 64 * 64; }
    private void choose(ServerLevel l) {
        Player best = null; double bs = -1e9; for (ServerPlayer p : l.players()) { if (!fair(p)) continue; double s = -p.distanceTo(this) + Math.min(30, shares.getOrDefault(p.getUUID(), 0f) * 0.12) + (p == prey ? 6 : 0) + (sees(l, p) ? 10 : 0); if (s > bs) { bs = s; best = p; } } prey = best;
    }
    private boolean sees(ServerLevel l, Entity e) { return Posts.sees(l, this, getEyePosition(), e.position().add(0, e.getBbHeight() * 0.7, 0)); }
    /** Towards somebody, no faster than so many degrees a tick. @return how far off he still looks */
    private double turn(Vec3 to, double most) { double yaw = Math.toDegrees(Math.atan2(getX() - to.x, to.z - getZ())), d = net.minecraft.util.Mth.wrapDegrees(yaw - getYRot()), k = Math.max(-most, Math.min(most, d)); face(getYRot() + k); setXRot((float) -Math.toDegrees(Math.atan2(to.y - getEyeY(), Math.hypot(to.x - getX(), to.z - getZ())))); return Math.abs(d - k); }

    private void fight(ServerLevel l) {
        since++; guard.removeIf(s -> !s.isAlive() || s.isRemoved()); if (time % 10 == 0 || !fair(prey)) choose(l); marks(l);
        if (prey == null) { act(STAND); getNavigation().stop(); move = 0; if (++alone > 200 && time % 20 == 0) heal(getMaxHealth() * 0.01f); if (alone > 20 * 180) leave(l); return; } alone = 0;
        float left = getHealth() / getMaxHealth();
        if (stage() == FIRST && left < 0.66f) next(l, SECOND); else if (stage() == SECOND && left < 0.33f) next(l, THIRD);
        if (shielded() && (guard.isEmpty() || since > 20 * 75)) { entityData.set(SHIELD, false); sound(l, MonolithF35B.SND_RAIL, 0.7f, 1.6f); l.sendParticles(Fx.ELECTRIC_SPARK, true, true, getX(), getY() + 1.4, getZ(), 60, 0.9, 1.2, 0.9, 0.35); }
        if (left < 0.33f && time % 4 == 0) l.sendParticles(Fx.ELECTRIC_SPARK, true, true, getX(), getY() + 1.7, getZ(), 3, 0.4, 0.6, 0.4, 0.2);
        if (move == 0) walk(l); else { clock++; act(l); }
    }
    private void walk(ServerLevel l) {
        double d = distanceTo(prey); boolean see = sees(l, prey), mad = stage() == THIRD; turn(prey.getEyePosition(), 9);
        if (time % 8 == 0) { if (d > (see ? 13 : 5)) getNavigation().moveTo(prey, mad ? 1.45 : 1.05); else if (d < 6 && !mad) { Vec3 b = position().subtract(prey.position()).normalize().scale(5); getNavigation().moveTo(getX() + b.x, getY(), getZ() + b.z, 0.9); } else getNavigation().stop(); }
        boolean goes = getDeltaMovement().horizontalDistanceSqr() > 0.0009; act(goes ? STRIDE : STAND); if (goes && time % (mad ? 8 : 11) == 0) step(l);
        if (--rest > 0) return;
        double r = random.nextDouble();
        if (d < 5.5 && r < 0.75) start(LIFT); else if (mad && d > 8 && d < 26 && r < 0.45) start(CROUCH); else if (stage() >= SECOND && shells <= 0 && (r < 0.35 || !see && r < 0.7)) start(CALL); else if (!see || r < 0.3) { if (d > 6) start(THROW); else rest = 10; } else start(AIM);
    }
    private void start(int m) { move = m; clock = 0; getNavigation().stop(); }
    private void done(int pause) { move = 0; clock = 0; rest = (int) (pause * (stage() == THIRD ? 0.55 : 1)); }
    private void act(ServerLevel l) {
        boolean mad = stage() == THIRD; act(move); if (shells > 0) shells--; Vec3 eye = prey.getEyePosition().add(0, -0.35, 0);
        switch (move) {
            case AIM -> {                                                                         // he winds up with a red line on his man, then the line follows slower than a man can run
                double off = turn(eye, clock < 24 ? 7 : mad ? 3.0 : 2.2); Vec3 a = muzzle(), v = sight(); if (clock == 1) sound(l, MonolithF35B.SND_SERVO, 1.6f, 0.6f); if (clock == 12) sound(l, MonolithF35B.SND_RAIL_CHARGE, 0.8f, 1.5f);
                if (clock < 26 && clock % 2 == 0) for (int i = 2; i < 26; i++) l.sendParticles(Fx.dust(0xFF2A1A, 0.6f), true, true, a.x + v.x * i * 1.3, a.y + v.y * i * 1.3, a.z + v.z * i * 1.3, 1, 0, 0, 0, 0);
                if (clock >= 26) { double e = 0.02 + Math.min(0.02, off * 0.002); ShellEntity.launch(l, this, new V3(a.x, a.y, a.z), new V3(v.x + random.nextGaussian() * e, v.y + random.nextGaussian() * e, v.z + random.nextGaussian() * e), ShellEntity.MG, V3.ZERO); if (clock % 2 == 0) l.playSound(null, a.x, a.y, a.z, MonolithF35B.SND_RIFLE, SoundSource.HOSTILE, 1.2f, 0.72f + random.nextFloat() * 0.08f); }
                if (clock > (mad ? 104 : 76)) done(42);
            }
            case THROW -> { turn(eye, 12); if (clock >= 14 && clock <= 30 && clock % 8 == 6) lob(l, prey.position().add(prey.getDeltaMovement().scale(16)).add(random.nextGaussian() * 1.6, 0, random.nextGaussian() * 1.6)); if (clock > 42) done(34); }
            case LIFT -> { if (clock == 1) sound(l, MonolithF35B.SND_SERVO, 1.8f, 0.5f); if (clock == 15) { act(SLAM); slam(l, 6.8, 11); } if (clock >= 15) act(SLAM); if (clock > 32) done(30); }
            case CROUCH -> {                                                                      // a leap: he gathers himself, flies, and the ground jumps where he comes down
                if (clock < 14) { turn(eye, 14); if (clock == 1) sound(l, SoundEvents.RAVAGER_ROAR, 2f, 0.7f); }
                else if (clock == 14) { Vec3 to = prey.position().add(prey.getDeltaMovement().scale(10)); double n = 20, g = 0.08; setDeltaMovement((to.x - getX()) / n * 1.18, Math.min(1.35, (to.y - getY()) / n + g * n / 2 * 1.1), (to.z - getZ()) / n * 1.18); sound(l, MonolithF35B.SND_ROCKET, 1f, 0.7f); smoke(l, position(), 14, 0.6); }
                else if (clock > 18 && onGround() || clock > 60) { act(SLAM); slam(l, 7.6, 13); move = SLAM; clock = 0; }
            }
            case SLAM -> { if (clock > 16) done(26); }
            case CALL -> { if (clock == 4) { sound(l, SoundEvents.RAVAGER_ROAR, 2f, 0.62f); shells = 230; rain(l, mad ? 8 : 5); } if (clock > 30) done(28); }
            default -> done(20);
        }
    }
    private Vec3 muzzle() { double a = Math.toRadians(getYRot()); return new Vec3(getX() - Math.sin(a) * 1.5 - Math.cos(a) * 0.34, getY() + 1.95, getZ() + Math.cos(a) * 1.5 - Math.sin(a) * 0.34); }
    private Vec3 sight() { return Vec3.directionFromRotation(getXRot(), getYRot()); }
    /** A grenade over whatever he hides behind. */
    private void lob(ServerLevel l, Vec3 to) { Vec3 a = position().add(0, 3, 0); double n = Math.max(16, 9 + a.distanceTo(to) * 1.05), g = GrenadeEntity.GRAVITY; GrenadeEntity.toss(l, this, a, new Vec3((to.x - a.x) / n * 1.05, (to.y - a.y) / n + g * n / 2 * 1.04, (to.z - a.z) / n * 1.05), GrenadeEntity.HAND_FRAG, (int) n + 26); sound(l, SoundEvents.SNOWBALL_THROW, 1.4f, 0.5f); }
    private void slam(ServerLevel l, double r, float hurt) {
        sound(l, MonolithF35B.SND_TANK_HIT, 1.8f, 0.6f); sound(l, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 0.55f); shake(l, 3.2f, 34); var dirt = new BlockParticleOption(Fx.BLOCK, l.getBlockState(blockPosition().below()));
        for (int i = 0; i < 40; i++) { double a = Math.PI * 2 * i / 40; for (double q = 1.5; q < r; q += 1.8) l.sendParticles(dirt, true, true, getX() + Math.cos(a) * q, getY() + 0.15, getZ() + Math.sin(a) * q, 2, 0.1, 0.1, 0.1, 0.25); l.sendParticles(Fx.CLOUD, true, true, getX() + Math.cos(a) * r * 0.8, getY() + 0.2, getZ() + Math.sin(a) * r * 0.8, 1, 0.1, 0.05, 0.1, 0.02); }
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 2.5, r), e -> e != this && e.isAlive() && !friend(e))) {
            double d = Math.hypot(e.getX() - getX(), e.getZ() - getZ()); if (d > r || !e.onGround() && e.getY() > getY() + 1.1) continue; float k = (float) (1 - d / (r + 3)); e.hurtServer(l, damageSources().mobAttack(this), hurt * k); double n = Math.max(0.3, d); e.push((e.getX() - getX()) / n * 0.75 * k, 0.62 * k + 0.12, (e.getZ() - getZ()) / n * 0.75 * k); e.hurtMarked = true;
        }
    }
    /** Mortars: a red ring on the ground, two seconds to be out of it. */
    private void rain(ServerLevel l, int n) {
        List<ServerPlayer> p = near(l, 60); p.removeIf(q -> !fair(q)); if (p.isEmpty()) return;
        for (int i = 0; i < n; i++) { ServerPlayer q = p.get(i % p.size()); double w = i < p.size() ? 0.4 : 6; double x = q.getX() + q.getDeltaMovement().x * 14 + random.nextGaussian() * w, z = q.getZ() + q.getDeltaMovement().z * 14 + random.nextGaussian() * w; int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)); marks.add(new double[]{x, y, z, time + 44 + i * 7}); }
    }
    private void marks(ServerLevel l) {
        for (java.util.Iterator<double[]> it = marks.iterator(); it.hasNext(); ) {
            double[] m = it.next(); int in = (int) (m[3] - time);
            if (in == 26) l.playSound(null, m[0], m[1], m[2], MonolithF35B.SND_INCOMING, SoundSource.HOSTILE, 0.5f, 1.5f);
            if (in > 0) { if (time % 2 == 0) for (int i = 0; i < 18; i++) { double a = Math.PI * 2 * i / 18 + time * 0.05; l.sendParticles(Fx.dust(0xFF2A1A, 1.2f), true, true, m[0] + Math.cos(a) * 3.2, m[1] + 0.12, m[2] + Math.sin(a) * 3.2, 1, 0, 0, 0, 0); } continue; }
            l.explode(this, m[0], m[1] + 0.4, m[2], 2.7f, Level.ExplosionInteraction.NONE); it.remove();
        }
    }
    private void next(ServerLevel l, int stage) {
        entityData.set(STAGE, stage); since = 0; move = 0; clock = 0; rest = 30; int n = Math.min(10, 4 + 2 * near(l, NEAR).size()); called(l, stage == SECOND ? n : n / 2, 9, false); entityData.set(SHIELD, stage == SECOND && !guard.isEmpty());
        sound(l, SoundEvents.RAVAGER_ROAR, 3f, 0.5f); shake(l, 2.4f, 60); if (stage == THIRD) { put(EquipmentSlot.HEAD, "suit_h_reaper"); setAttached(Style.TYPE, ""); l.sendParticles(Fx.EXPLOSION, true, true, getX(), getY() + 1.8, getZ(), 3, 0.5, 0.6, 0.5, 0); var s = getAttribute(Attributes.MOVEMENT_SPEED); if (s != null) s.setBaseValue(0.33); }
    }
    private void leave(ServerLevel l) { smoke(l, position(), 50, 1.4); l.getServer().getPlayerList().broadcastSystemMessage(Component.literal("Военачальник ушёл: драться не с кем").withColor(0xB0B4B8), false); discard(); }

    @Override
    public boolean hurtServer(ServerLevel l, DamageSource src, float n) {
        if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(l, src, n); int s = stage(); if (s == WAIT || s == SCENE || s == FALL) return false; Entity by = src.getEntity(); if (friend(by)) return false;
        if (shielded()) { if (time % 3 == 0) { sound(l, SoundEvents.SHIELD_BLOCK.value(), 0.9f, 0.6f); l.sendParticles(Fx.ELECTRIC_SPARK, true, true, getX(), getY() + 1.6, getZ(), 6, 0.8, 1, 0.8, 0.1); } if (by instanceof ServerPlayer p && time % 20 < 2) p.displayClientMessage(Component.literal("Щит: сначала его охрана, осталось " + guard.size()).withColor(0xF0B04A), true); return false; }
        n = Math.min(n, 40); if (by instanceof ServerPlayer p) shares.merge(p.getUUID(), n, Float::sum);
        float had = getHealth(); invulnerableTime = 0; if (had - n <= 1) { down(l); return true; } return super.hurtServer(l, src, n);
    }

    // ------------------------------------------------------------------ his end
    private void down(ServerLevel l) {
        setHealth(1); entityData.set(STAGE, FALL); entityData.set(SHIELD, false); time = 0; move = 0; marks.clear(); getNavigation().stop(); setDeltaMovement(0, 0, 0); spot = position(); facing = getYRot(); act(KNEEL); film(l, 2, ENDING);
        for (SoldierEntity s : guard) if (s.isAlive()) { smoke(l, s.position(), 10, 0.4); s.discard(); } guard.clear(); sound(l, SoundEvents.RAVAGER_DEATH, 3f, 0.55f);
    }
    private void fall(ServerLevel l) {
        act(KNEEL); setDeltaMovement(0, getDeltaMovement().y, 0); if (time % 5 == 0) { l.sendParticles(Fx.ELECTRIC_SPARK, true, true, getX(), getY() + 1.5, getZ(), 14, 0.6, 0.7, 0.6, 0.3); smoke(l, position(), 4, 0.5); } if (time % 14 == 0) sound(l, MonolithF35B.SND_SERVO, 1.2f, 0.4f + time * 0.004f);
        if (time < ENDING - 14) return;
        l.sendParticles(Fx.EXPLOSION_EMITTER, true, true, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0); l.sendParticles(Fx.FLAME, true, true, getX(), getY() + 1.2, getZ(), 90, 0.6, 0.8, 0.6, 0.24); sound(l, MonolithF35B.SND_BLAST, 1.4f, 1f); shake(l, 4f, 60); pay(l); discard();
    }
    /** By what each of them has done. */
    private void pay(ServerLevel l) {
        float all = 0; for (float f : shares.values()) all += f; if (all <= 0) return; StringBuilder b = new StringBuilder(); var order = new ArrayList<>(shares.entrySet()); order.sort((p, q) -> Float.compare(q.getValue(), p.getValue())); int n = 0;
        for (var e : order) {
            ServerPlayer p = l.getServer().getPlayerList().getPlayer(e.getKey()); double k = e.getValue() / all; if (p == null) continue; if (n++ < 5) b.append(b.isEmpty() ? "" : ", ").append(p.getGameProfile().name()).append(' ').append(String.format(Locale.ROOT, "%.0f%%", k * 100)); if (k < 0.03) continue;
            War.reward(p, Math.round(4000 + 12000 * k), Math.round(300 + 900 * k), "Военачальник"); run(l, "loot give " + p.getGameProfile().name() + " loot monolith_f35b:warlord");
        }
        String s = "☠ Военачальник убит. Урон: " + b; l.getServer().getPlayerList().broadcastSystemMessage(Component.literal(s).withColor(0xF0C94A), false); com.monolith.f35b.os.Bridge.news(s, "☠ The warlord is dead. Damage: " + b);
    }
    private static void run(ServerLevel l, String cmd) { l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withLevel(l).withSuppressedOutput(), cmd); }

    /** His life over the heads of those who are near him, with how far he is: nobody is shown a bar and left to wonder where its owner may be. */
    private void bars(ServerLevel l) {
        if (time % 5 != 0) return; int s = stage(); List<ServerPlayer> here = s >= FIRST && s <= THIRD || s == FALL ? near(l, NEAR) : List.of();
        bars.entrySet().removeIf(e -> { if (here.contains(e.getKey())) return false; e.getValue().removeAllPlayers(); return true; });
        for (ServerPlayer p : here) {
            ServerBossEvent b = bars.computeIfAbsent(p, q -> { ServerBossEvent n = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6); n.setDarkenScreen(true); n.addPlayer(q); return n; });
            b.setName(Component.translatable("entity.monolith_f35b.warlord").append("  ·  " + Math.round(p.distanceTo(this)) + " м" + (shielded() ? "  ·  ЩИТ: охраны " + guard.size() : ""))); b.setProgress(Math.max(0, Math.min(1, s == FALL ? 0 : getHealth() / getMaxHealth()))); b.setColor(shielded() ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.RED);
        }
    }
}
