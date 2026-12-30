package com.monolith.f35b.entity;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.Guns;
import com.monolith.f35b.os.OsBlocks;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** A mortar on its plate, 82 or 120 mm. It is laid by the map: from the panel beside it or from a pocket computer far away. */
public class MortarEntity extends Entity implements Remote {
    public static final int HE = 0, SMOKE = 2;
    /** Client: opens the panel; what is seen and heard of a shot. */
    public static Consumer<MortarEntity> clientOpen, clientEffects;
    private static final EntityDataAccessor<Float> AZ = SynchedEntityData.defineId(MortarEntity.class, EntityDataSerializers.FLOAT), EL = SynchedEntityData.defineId(MortarEntity.class, EntityDataSerializers.FLOAT), RELOAD = SynchedEntityData.defineId(MortarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> AMMO = SynchedEntityData.defineId(MortarEntity.class, EntityDataSerializers.INT), SHOTS = SynchedEntityData.defineId(MortarEntity.class, EntityDataSerializers.INT), STOCK = SynchedEntityData.defineId(MortarEntity.class, EntityDataSerializers.INT);
    private static final double PIVOT = 0.12;

    public float az, azOld, el, elOld, kick, kickOld; public int shotsSeen = -1;
    private Mission mission; private int left, gap; private double hurt; private int[] spot; private double spread = 1;

    public MortarEntity(EntityType<? extends MortarEntity> type, Level level) { super(type, level); blocksBuilding = true; el = elOld = 1.2f; }
    public boolean heavy() { return getType() == MonolithF35B.MORTAR120; }
    public int full() { return heavy() ? 6 : 10; }
    /** Bombs in the tubes of the crew and beside it, see {@link Shells}: three loads at the most. */
    public int mines() { return entityData.get(AMMO) + entityData.get(STOCK); }
    public int most() { return full() * 3; }
    void mines(int n) { entityData.set(STOCK, Math.max(0, n - entityData.get(AMMO))); }
    /** Length of the tube. */
    public double tube() { return heavy() ? 1.72 : 1.22; }
    /** How high the tube must look for this distance, radians. */
    public static double elevation(double share) { return Math.toRadians(82 - 34 * Math.max(0, Math.min(1, share))); }

    // ------------------------------------------------------------------ orders
    @Override public boolean remote() { return true; }
    @Override public Mission mission() { return mission; }
    @Override public void mission(Mission m) { mission = m; left = m == null ? 0 : m.rounds; if (m != null) { if (spot == null || Math.hypot(spot[0] - m.x, spot[1] - m.z) > 12) spread = 1; spot = new int[]{m.x, m.z}; } }
    @Override public int remoteMin() { return 0; }
    @Override public int remoteMax() { return heavy() ? 2500 : 1500; }
    @Override public int remoteRounds() { return entityData.get(AMMO); }
    @Override public double remoteReload() { return entityData.get(RELOAD); }
    @Override public float remoteProgress() { return mission == null ? 0 : (float) Math.max(0, 1 - off() / 1.5); }
    @Override public double remoteFlight(double d) { return 4 + d / 190; }
    private double off() { double a = Math.atan2(mission.x + 0.5 - getX(), mission.z + 0.5 - getZ()); return Math.abs(turn(a - az)) + Math.abs(elevation(range() / remoteMax()) - el); }
    private double range() { return Math.hypot(mission.x + 0.5 - getX(), mission.z + 0.5 - getZ()); }
    private static double turn(double a) { while (a > Math.PI) a -= 2 * Math.PI; while (a < -Math.PI) a += 2 * Math.PI; return a; }
    public V3 bore() { return new V3(Math.sin(az) * Math.cos(el), Math.sin(el), Math.cos(az) * Math.cos(el)); }

    @Override
    public void tick() {
        super.tick(); azOld = az; elOld = el; kickOld = kick; kick *= 0.72f;
        if (!(level() instanceof ServerLevel sl)) {
            az += (float) turn(entityData.get(AZ) - az) * 0.35f; el += (entityData.get(EL) - el) * 0.35f; azOld = az - (float) turn(az - azOld);
            int s = entityData.get(SHOTS); if (shotsSeen < 0) shotsSeen = s; if (s != shotsSeen) { shotsSeen = s; kick = 1; if (clientEffects != null) clientEffects.accept(this); } return;
        }
        if (tickCount % 20 == 0 && sl.getBlockState(blockPosition().below()).getCollisionShape(sl, blockPosition().below()).isEmpty()) { pack(sl, null); return; }
        if (hurt > 0) hurt = Math.max(0, hurt - 0.01); if (gap > 0) gap--;
        float r = entityData.get(RELOAD); if (r > 0) { r = Math.max(0, r - 0.05f); entityData.set(RELOAD, r); if (r == 0) { int n = full() - entityData.get(AMMO); if (!Shells.free(this)) { n = Math.min(n, entityData.get(STOCK)); entityData.set(STOCK, entityData.get(STOCK) - n); } entityData.set(AMMO, entityData.get(AMMO) + n); playSound(MonolithF35B.SND_TANK_LOAD, 0.6f, 1.5f); } }
        else if (entityData.get(AMMO) == 0 && (entityData.get(STOCK) > 0 || Shells.free(this))) entityData.set(RELOAD, heavy() ? 26f : 18f);
        if (mission != null) work(sl);
        entityData.set(AZ, az); entityData.set(EL, el);
    }
    private void work(ServerLevel sl) {
        Remote.awake(this); mission.ticks++;
        if (left <= 0) { if (mission.ticks > 30) mission = null; return; }
        if (Jam.on(this)) { Guns.failed(sl, this, mission, "Помехи: миномёт не слышит планшет", "Jamming: the mortar does not hear the tablet"); mission = null; return; }
        double a = Math.atan2(mission.x + 0.5 - getX(), mission.z + 0.5 - getZ()), e = elevation(range() / remoteMax()), rate = heavy() ? 0.045 : 0.07;
        az = (float) turn(az + Math.max(-rate, Math.min(rate, turn(a - az)))); el = (float) (el + Math.max(-0.02, Math.min(0.02, e - el)));
        if (Math.abs(turn(a - az)) > 0.01 || Math.abs(e - el) > 0.01 || gap > 0) return;
        if (entityData.get(AMMO) <= 0) { if (mission.fired) mission = null; return; }
        BlockPos up = BlockPos.containing(getX(), getY() + 2.4, getZ()); if (!sl.canSeeSky(up)) { Guns.failed(sl, this, mission, "Над миномётом крыша, стрелять нельзя", "There is a roof over the mortar"); mission = null; return; }
        // each bomb is laid a little better than the last one at the same place
        double d = range(), miss = (1.5 + d / (heavy() ? 170 : 140)) * spread; spread = Math.max(0.35, spread * 0.8);
        V3 b = bore(), m = new V3(getX(), getY() + PIVOT, getZ()).add(b.mul(tube()));
        ShellEntity.climb(sl, this, sl.getPlayerByUUID(mission.by), m, b, ShellEntity.HE);
        Strikes.mortar(sl, this, mission.x + 0.5 + random.nextGaussian() * miss * 0.6, mission.z + 0.5 + random.nextGaussian() * miss * 0.6, mission.kind == SMOKE ? 2 : heavy() ? 1 : 0, remoteFlight(d));
        entityData.set(AMMO, entityData.get(AMMO) - 1); entityData.set(SHOTS, entityData.get(SHOTS) + 1); gap = heavy() ? 70 : 44; left--;
        if (!mission.fired) { mission.fired = true; Guns.away(sl, this, mission); } mission.ticks = 0;
    }

    // ------------------------------------------------------------------ hands
    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (p.getItemInHand(hand).is(OsBlocks.PDA)) return InteractionResult.PASS;
        if (Shells.load(this, p, hand)) return InteractionResult.SUCCESS;
        if (p.isSecondaryUseActive()) { if (level() instanceof ServerLevel sl) pack(sl, p); return InteractionResult.SUCCESS; }
        if (level().isClientSide() && clientOpen != null) clientOpen.accept(this);
        return InteractionResult.SUCCESS;
    }
    private void pack(ServerLevel sl, Player p) {
        for (int n = Shells.free(this) ? 0 : mines(); n > 0; n -= 16) { ItemStack b = new ItemStack(com.monolith.f35b.ammo.Rounds.of(Shells.id(this), "mine").item(), Math.min(16, n)); if (p == null || !p.getInventory().add(b)) spawnAtLocation(sl, b); }
        discard(); Guns.gone(this); ItemStack s = new ItemStack(heavy() ? MonolithF35B.MORTAR120_ITEM : MonolithF35B.MORTAR82_ITEM);
        if (p == null || !p.hasInfiniteMaterials() && !p.getInventory().add(s)) spawnAtLocation(sl, s);
        sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4f, 1.4f);
    }
    @Override
    public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (source.getDirectEntity() instanceof Player p) { if (p.hasInfiniteMaterials()) { discard(); Guns.gone(this); return true; } amount = Math.min(amount, 2); }
        if ((hurt += amount / (heavy() ? 34.0 : 22.0)) < 1) { sl.sendParticles(Fx.ELECTRIC_SPARK, getX(), getY() + 0.6, getZ(), 6, 0.3, 0.3, 0.3, 0.2); return true; }
        discard(); Guns.gone(this); sl.sendParticles(Fx.LARGE_SMOKE, getX(), getY() + 0.6, getZ(), 24, 0.4, 0.4, 0.4, 0.03); sl.playSound(null, blockPosition(), SoundEvents.ANVIL_DESTROY, SoundSource.BLOCKS, 0.8f, 0.8f);
        return true;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(AZ, 0f); b.define(EL, 1.2f); b.define(RELOAD, 0f); b.define(AMMO, 6); b.define(SHOTS, 0); b.define(STOCK, 0); }
    @Override protected void readAdditionalSaveData(ValueInput n) { az = azOld = n.getFloatOr("az", 0); el = elOld = n.getFloatOr("el", 1.2f); entityData.set(AZ, az); entityData.set(EL, el); entityData.set(AMMO, n.getIntOr("ammo", full())); entityData.set(STOCK, n.getIntOr("stock", 0)); }
    @Override protected void addAdditionalSaveData(ValueOutput o) { o.putFloat("az", az); o.putFloat("el", el); o.putInt("ammo", entityData.get(AMMO)); o.putInt("stock", entityData.get(STOCK)); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity by) { return !isRemoved(); }
    public void lay(float yaw) { az = azOld = (float) Math.toRadians(-yaw); entityData.set(AZ, az); entityData.set(AMMO, full()); }
    /** Set up by somebody who has to bring his own bombs. */
    public void bare() { entityData.set(AMMO, 0); }

    public static final class Set extends Item {
        private final boolean heavy;
        public Set(Properties p, boolean heavy) { super(p); this.heavy = heavy; }
        @Override
        public InteractionResult useOn(UseOnContext c) {
            Player p = c.getPlayer(); if (p == null) return InteractionResult.PASS; if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            BlockPos at = c.getClickedPos().relative(c.getClickedFace()); MortarEntity m = new MortarEntity(heavy ? MonolithF35B.MORTAR120 : MonolithF35B.MORTAR82, l); Vec3 v = Vec3.atBottomCenterOf(at); m.setPos(v);
            if (!l.noCollision(m, new AABB(v, v).inflate(0.4, 0, 0.4).expandTowards(0, 1, 0).move(0, 0.02, 0)) || l.getBlockState(at.below()).getCollisionShape(l, at.below()).isEmpty()) return InteractionResult.FAIL;
            m.lay(p.getYRot()); if (com.monolith.f35b.war.Conf.main.finite_shells && !p.hasInfiniteMaterials()) m.bare(); l.addFreshEntity(m); l.playSound(null, at, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.5f, 1.3f); if (!p.hasInfiniteMaterials()) c.getItemInHand().shrink(1);
            return InteractionResult.SUCCESS;
        }
    }
}
