package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A station on a tripod that needs nobody: warns of drones and jams everything that comes near. */
public class BukovelEntity extends Entity {
    public static final double REACH = 80, HEARS = 180;
    public static final int OFF = 0, ALL = 1, FOREIGN = 2;
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(BukovelEntity.class, EntityDataSerializers.INT), CONTACT = SynchedEntityData.defineId(BukovelEntity.class, EntityDataSerializers.INT);
    private String owner = "";
    private float hp = 30;
    private int alarm;
    public int caught;

    public BukovelEntity(EntityType<? extends BukovelEntity> type, Level level) { super(type, level); blocksBuilding = true; }

    public void own(Entity p) { if (p != null) owner = Sides.player(p); }
    public int mode() { return entityData.get(MODE); }
    public void mode(int m) { entityData.set(MODE, m); }
    /** Something is being jammed right now. */
    public boolean busy() { return entityData.get(CONTACT) == 2; }

    @Override
    public void tick() {
        super.tick();
        if (!onGround()) { setDeltaMovement(getDeltaMovement().add(0, -0.05, 0)); move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement()); } else setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel sl)) return;
        if (alarm > 0) alarm--;
        if (mode() == OFF) { entityData.set(CONTACT, 0); return; }
        boolean foreign = mode() == FOREIGN;
        String mine = owner.isEmpty() ? null : owner;
        caught += Jammer.emit(sl, this, new Vec3(getX(), getY() + 2.1, getZ()), REACH, null, 0, 2.2, mine, foreign);
        if (tickCount % 10 != 0) return;
        DroneEntity t = Jammer.nearest(sl, this, HEARS, mine, foreign);
        double d = t == null ? 0 : t.distanceTo(this);
        entityData.set(CONTACT, t == null ? 0 : d < REACH ? 2 : 1);
        if (t == null) return;
        if (tickCount % 20 == 0 && d < REACH) sl.playSound(null, getX(), getY() + 1, getZ(), MonolithF35B.SND_EW, SoundSource.BLOCKS, 0.5f, 1f);
        if (alarm > 0) return;
        alarm = 40;
        sl.playSound(null, getX(), getY() + 1, getZ(), MonolithF35B.SND_LOCK, SoundSource.BLOCKS, 0.8f, d < REACH ? 1.3f : 0.9f);
        Component m = Component.translatable("hud.monolith_f35b.buk_alarm", t.getName(), (int) d, Component.translatable("hud.monolith_f35b.side_" + (Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(t.getX() - getX(), getZ() - t.getZ())) / 45), 8))));
        for (var p : sl.players()) if (!p.isPassenger() && p.distanceToSqr(this) < 48 * 48) p.displayClientMessage(m, true);
    }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (p.isSecondaryUseActive()) { pack(p); return InteractionResult.SUCCESS; }
        mode((mode() + 1) % 3);
        if (owner.isEmpty()) own(p);
        playSound(MonolithF35B.SND_SERVO, 0.6f, mode() == OFF ? 0.8f : 1.6f);
        p.displayClientMessage(Component.translatable("hud.monolith_f35b.buk_" + mode(), caught), true);
        return InteractionResult.SUCCESS;
    }

    private void pack(Player to) {
        ItemStack s = new ItemStack(MonolithF35B.BUKOVEL_ITEM);
        if (!to.getInventory().add(s)) to.drop(s, false);
        discard();
    }

    @Override
    public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (source.getDirectEntity() instanceof Player p) { if (p.hasInfiniteMaterials()) discard(); else pack(p); return true; }
        hp -= amount;
        if (hp > 0) return true;
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.3, getZ(), 20, 0.3, 0.4, 0.3, 0.03);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.3, getZ(), 40, 0.3, 0.4, 0.3, 0.4);
        sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_TANK_HIT, SoundSource.BLOCKS, 1f, 1.4f);
        discard();
        return true;
    }

    protected AABB makeBoundingBox(Vec3 at) { return new AABB(at.x - 0.35, at.y, at.z - 0.35, at.x + 0.35, at.y + 2.3, at.z + 0.35); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 160 * 160; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(MODE, OFF); b.define(CONTACT, 0); }
    @Override protected void readAdditionalSaveData(ValueInput n) { mode(Math.floorMod(n.getIntOr("mode", 0), 3)); owner = n.getStringOr("owner", ""); caught = n.getIntOr("caught", 0); hp = (float) n.getDoubleOr("hp", 30); }
    @Override protected void addAdditionalSaveData(ValueOutput o) { o.putInt("mode", mode()); o.putString("owner", owner); o.putInt("caught", caught); o.putDouble("hp", hp); }
}
