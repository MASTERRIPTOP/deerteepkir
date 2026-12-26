package com.monolith.f35b.life;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The hand that drags a wounded man. Nobody sees it: the wounded rides it, lying, and every tick it is put a step behind the one who pulls,
 * on the ground he stands on. Let go, or left without either of the two, it is gone and the wounded lies where he was.
 */
public class DragEntity extends Entity {
    public static final EntityType<DragEntity> TYPE;
    static {
        ResourceKey<EntityType<?>> k = ResourceKey.create(Registries.ENTITY_TYPE, MonolithF35B.id("drag"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, k, EntityType.Builder.<DragEntity>of(DragEntity::new, MobCategory.MISC).sized(.4f, .05f).clientTrackingRange(8).updateInterval(1).noSummon().fireImmune().build(k));
    }
    static void init() { }

    private ServerPlayer puller;
    public DragEntity(EntityType<? extends DragEntity> t, Level l) { super(t, l); noPhysics = true; setNoGravity(true); }
    void puller(ServerPlayer p) { puller = p; }
    public ServerPlayer casualty() { return getFirstPassenger() instanceof ServerPlayer p ? p : null; }
    /** Whoever drags this man lets go of him. */
    static void free(ServerPlayer casualty) { if (casualty.getVehicle() instanceof DragEntity d) { casualty.stopRiding(); d.discard(); } }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { }
    @Override protected void readAdditionalSaveData(ValueInput in) { }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) { return new Vec3(0, .02, 0); }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) { return position(); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        ServerPlayer c = casualty();
        if (puller == null || puller.isRemoved() || !puller.isAlive() || puller.level() != level() || c == null || !Life.down(c) || Life.down(puller) || puller.isPassenger() || puller.distanceToSqr(this) > 64) { discard(); return; }
        // a step behind the back of the one who pulls; down a slope it follows the ground, across a gap it stays level with him
        double yaw = Math.toRadians(puller.yBodyRot), x = puller.getX() + Math.sin(yaw) * 1.15, z = puller.getZ() - Math.cos(yaw) * 1.15, y = puller.getY();
        var at = net.minecraft.core.BlockPos.containing(x, y + .5, z);
        for (int i = 0; i < 3 && level().getBlockState(at).getCollisionShape(level(), at).isEmpty() && level().getBlockState(at.below()).getCollisionShape(level(), at.below()).isEmpty(); i++) at = at.below();
        var floor = level().getBlockState(at.below()).getCollisionShape(level(), at.below()); double ground = floor.isEmpty() ? y : at.getY() - 1 + floor.max(net.minecraft.core.Direction.Axis.Y);
        if (!level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) ground = y;                                     // a wall behind him: the wounded stays at his feet
        Vec3 to = new Vec3(x, Math.abs(ground - y) > 1.6 ? y : ground, z), d = to.subtract(position());
        setPos(d.lengthSqr() > 9 ? to : position().add(d.scale(.5)));
    }
}
