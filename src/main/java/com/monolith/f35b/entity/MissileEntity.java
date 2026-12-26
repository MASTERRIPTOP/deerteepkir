package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.V3;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Consumer;

/**
 * The Oreshnik on its way up: thrown out of the container by steam, hanging for a moment, then the engine lights.
 * Both sides fly the same formula. What comes down at the other end is the business of {@link Strikes}.
 */
public class MissileEntity extends Entity {
    /** Tick on which the first stage lights. */
    public static final int IGNITION = 26;
    private static final int LIFE = 210;
    private static final EntityDataAccessor<Float> DX = SynchedEntityData.defineId(MissileEntity.class, EntityDataSerializers.FLOAT),
            DZ = SynchedEntityData.defineId(MissileEntity.class, EntityDataSerializers.FLOAT);
    public static Consumer<MissileEntity> clientEffects;

    private double speed = 1.55;
    /** Tilt away from the vertical, radians, now and a tick ago. */
    public double tilt, tiltOld;

    public MissileEntity(EntityType<? extends MissileEntity> type, Level level) { super(type, level); noPhysics = true; }

    public static void launch(ServerLevel sl, V3 tail, V3 towards) {
        MissileEntity m = new MissileEntity(MonolithF35B.MISSILE, sl);
        m.setPos(tail.x, tail.y, tail.z);
        m.entityData.set(DX, (float) towards.x);
        m.entityData.set(DZ, (float) towards.z);
        sl.addFreshEntity(m);
    }

    /** Where the nose points. */
    public V3 heading(double a) { return new V3(Math.sin(a) * entityData.get(DX), Math.cos(a), Math.sin(a) * entityData.get(DZ)); }
    public boolean burning() { return tickCount >= IGNITION; }

    @Override
    public void tick() {
        super.tick();
        tiltOld = tilt;
        if (tickCount < IGNITION) speed -= 9.81 / 400;                       // coasting on the push of the steam
        else speed = Math.min(9, speed + 0.012 + 0.0009 * (tickCount - IGNITION));
        if (tickCount > 55) tilt = Math.min(0.75, tilt + 0.0065);
        V3 v = heading(tilt).mul(speed);
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        if (level().isClientSide()) { if (clientEffects != null) clientEffects.accept(this); }
        else if (tickCount > LIFE) discard();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(DX, 0f); b.define(DZ, 0f); }
    @Override protected void readAdditionalSaveData(ValueInput in) { discard(); }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 900 * 900; }
    public void lerpTo(double x, double y, double z, float yr, float xr, int steps) { }
}
