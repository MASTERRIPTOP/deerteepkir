package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.DroneModel;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The catapult a drone starts from. Scenery: it folds itself up half a minute after the launch. Only the Orlan's stays as long as
 * the Orlan is in the air: a click on it calls the drone back.
 */
public class RampEntity extends Entity {
    public static final DroneModel.Spec[] KINDS = DroneModel.ALL;
    private static final EntityDataAccessor<Float> KIND = SynchedEntityData.defineId(RampEntity.class, EntityDataSerializers.FLOAT), YAW = SynchedEntityData.defineId(RampEntity.class, EntityDataSerializers.FLOAT);
    private int alone;
    private java.util.UUID drone;

    public RampEntity(EntityType<? extends RampEntity> type, Level level) { super(type, level); noPhysics = true; }

    public static void place(ServerLevel sl, DroneEntity d, double x, double y, double z, float yaw) {
        DroneModel.Spec k = d.spec;
        RampEntity r = new RampEntity(MonolithF35B.RAMP, sl);
        r.drone = d.getUUID();
        r.setPos(x, y, z);
        for (int i = 0; i < KINDS.length; i++) if (KINDS[i] == k) r.entityData.set(KIND, (float) i);
        r.entityData.set(YAW, yaw);
        sl.addFreshEntity(r);
    }

    public DroneModel.Spec kind() { return KINDS[Math.max(0, Math.min(KINDS.length - 1, Math.round(entityData.get(KIND))))]; }
    public float yaw() { return entityData.get(YAW); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || tickCount % 20 != 0) return;
        boolean used = !level().getEntitiesOfClass(DroneEntity.class, getBoundingBox().inflate(8), d -> d.st.phase == DroneModel.RAIL).isEmpty() || kind().civil() && flier() != null;
        alone = used ? 0 : alone + 1;
        if (alone > 30) discard();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(KIND, 0f); b.define(YAW, 0f); }
    @Override protected void readAdditionalSaveData(ValueInput n) { entityData.set(KIND, (float) n.getIntOr("kind", 0)); entityData.set(YAW, (float) n.getDoubleOr("yaw", 0)); }
    @Override protected void addAdditionalSaveData(ValueOutput o) { o.putInt("kind", Math.round(entityData.get(KIND))); o.putDouble("yaw", yaw()); }
    private DroneEntity flier() { return drone != null && level() instanceof ServerLevel sl && sl.getEntity(drone) instanceof DroneEntity d && !d.isRemoved() ? d : null; }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (!kind().civil()) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        DroneEntity d = flier();
        if (d == null) return InteractionResult.PASS;
        if (d.st.phase == DroneModel.RAIL) return d.interact(p, hand);
        if (d.getPassengers().isEmpty()) { d.program = new int[0]; d.auto = DroneEntity.HOME; p.displayClientMessage(Component.translatable("hud.monolith_f35b.called_back", (int) d.distanceTo(p)), true); }
        return InteractionResult.SUCCESS;
    }
    @Override public boolean isPickable() { return kind().civil(); }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) { if (!(s.getDirectEntity() instanceof Player p) || !p.hasInfiniteMaterials() || !p.isShiftKeyDown()) return false; DroneEntity d = flier(); if (d != null && d.st.phase == DroneModel.RAIL) d.discard(); discard(); return true; }
}
