package com.monolith.f35b.entity;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.item.BulldogItem;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A 40 mm grenade of the VOG-25 family in flight: 76 m/s at the muzzle, a high arc, a fuse that arms only some way out.
 * Both sides fly the same arc; the server decides what it meets.
 * Two things fly the same way without bursting: the sticky grenade and a thrown block of C-4. What they meet they hold on to,
 * and from then on they are a {@link ChargeEntity} that waits for the button.
 */
public class GrenadeEntity extends Entity {
    /** Fragmentation; the one that jumps and bursts in the air; thermobaric; smoke; the sticky one that waits for the button. */
    public static final int FRAG = 1, JUMP = 2, THERMO = 3, SMOKE = 4, STICKY = 5, KINDS = 5;
    /** Not a round of the launcher: a block of C-4 thrown by hand. */
    public static final int C4 = 6;
    public static final double GRAVITY = 9.81 / 400, DRAG = 0.9945, ARM = 11;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(GrenadeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> VX = SynchedEntityData.defineId(GrenadeEntity.class, EntityDataSerializers.FLOAT),
            VY = SynchedEntityData.defineId(GrenadeEntity.class, EntityDataSerializers.FLOAT), VZ = SynchedEntityData.defineId(GrenadeEntity.class, EntityDataSerializers.FLOAT);
    private Entity gunner;
    /** Whose it is when nobody threw it: a charge that has lost its hold and falls. */
    private java.util.UUID owner;
    private String ownerName = "";
    private Vec3 vel;
    private double flown;
    private int hop = -1;
    /** For the renderer: where it was a tick ago and how it tumbles. */
    public Vec3 before = Vec3.ZERO;

    public GrenadeEntity(EntityType<? extends GrenadeEntity> t, Level l) { super(t, l); noPhysics = true; }

    public static GrenadeEntity launch(ServerLevel l, Entity gunner, Vec3 from, Vec3 v, int kind) {
        GrenadeEntity g = new GrenadeEntity(MonolithF35B.GRENADE, l);
        g.gunner = gunner; g.vel = v;
        g.setPos(from.x, from.y, from.z);
        g.getEntityData().set(KIND, kind); g.getEntityData().set(VX, (float) v.x); g.getEntityData().set(VY, (float) v.y); g.getEntityData().set(VZ, (float) v.z);
        l.addFreshEntity(g);
        return g;
    }

    /** A charge that has let go of what it was stuck to: it falls until it finds a new hold, and is still its owner's. */
    public static GrenadeEntity drop(ServerLevel l, Vec3 from, int kind, java.util.UUID owner, String ownerName) {
        GrenadeEntity g = launch(l, null, from, new Vec3(0, -0.02, 0), kind);
        g.owner = owner; g.ownerName = ownerName == null ? "" : ownerName;
        return g;
    }

    public int kind() { return getEntityData().get(KIND); }
    public Vec3 velocity() { if (vel == null) vel = new Vec3(getEntityData().get(VX), getEntityData().get(VY), getEntityData().get(VZ)); return vel; }
    /** One tick of free flight. The sight of the launcher draws its arc with the same step. */
    public static Vec3 step(Vec3 v) { return new Vec3(v.x * DRAG, v.y * DRAG - GRAVITY, v.z * DRAG); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(KIND, FRAG); b.define(VX, 0f); b.define(VY, 0f); b.define(VZ, 0f); }
    @Override protected void readAdditionalSaveData(ValueInput in) { discard(); }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 200 * 200; }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position(), v = velocity(), to = from.add(v);
        before = from;
        if (level().isClientSide()) {
            if (tickCount > 1 && tickCount % 2 == 0 && kind() != C4) level().addParticle(kind() == SMOKE ? Fx.CLOUD : Fx.SMOKE, from.x, from.y, from.z, 0, 0, 0);
            setPos(to); vel = step(v);
            return;
        }
        ServerLevel l = (ServerLevel) level();
        if (hop >= 0) {                                                    // the jumping one is on its way up
            setPos(to); vel = step(v);
            if (hop-- == 0) burst(position());
            return;
        }
        // it outflies the country where things happen around its owner: the ground ahead is woken up in time
        Vec3 ahead = from.add(v.scale(7));
        if (!l.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(ahead)) && l.isInWorldBounds(net.minecraft.core.BlockPos.containing(ahead.x, getY(), ahead.z))) Strikes.ticket(l, ahead.x, ahead.z, 3);
        ShellEntity.Hit h = kind() >= STICKY ? ChargeEntity.meet(l, this, from, to, tickCount < 4 ? gunner : null) : ShellEntity.trace(l, this, from, to, tickCount < 4 ? gunner : null);
        if (h == null) {
            setPos(to); flown += v.length(); vel = step(v);
            if (tickCount > 600 || getY() < l.getMinY() - 16) discard();
            return;
        }
        if (kind() >= STICKY) {                                           // these do not burst: they hold on and wait for the button
            java.util.UUID who = owner != null ? owner : gunner != null ? gunner.getUUID() : null;
            String name = owner != null ? ownerName : gunner instanceof net.minecraft.world.entity.player.Player p ? p.getGameProfile().name() : "";
            ChargeEntity.stick(l, kind() == C4 ? ChargeEntity.C4 : ChargeEntity.ROUND, who, name, this, from, to, h);
            discard();
            return;
        }
        double way = flown + h.at().distanceTo(from);
        if (way < ARM) {                                                   // too close: the fuse has not armed, it only knocks and falls
            l.playSound(null, h.at().x, h.at().y, h.at().z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35f, 1.9f);
            var item = BulldogItem.round(kind());
            if (item != null) { Vec3 d = v.normalize(); ItemEntity it = new ItemEntity(l, h.at().x - d.x * 0.3, h.at().y - d.y * 0.3 + 0.1, h.at().z - d.z * 0.3, new ItemStack(item)); it.setDeltaMovement(-d.x * 0.08, 0.12, -d.z * 0.08); it.setPickUpDelay(20); l.addFreshEntity(it); }
            discard();
            return;
        }
        if (kind() == JUMP && h.entity() == null) {                        // knocked back up by its own charge, bursts at the height of a man's chest
            Vec3 d = v.normalize();
            setPos(h.at().x - d.x * 0.15, h.at().y + 0.12, h.at().z - d.z * 0.15);
            vel = new Vec3(d.x * 0.05, 0.36, d.z * 0.05);
            getEntityData().set(VX, (float) vel.x); getEntityData().set(VY, (float) vel.y); getEntityData().set(VZ, (float) vel.z);
            l.playSound(null, getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.5f, 1.6f);
            hop = 4;
            return;
        }
        Vec3 d = v.normalize();
        burst(new Vec3(h.at().x - d.x * 0.2, h.at().y - d.y * 0.2, h.at().z - d.z * 0.2));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide() && (VX.equals(key) || VY.equals(key) || VZ.equals(key))) vel = null;       // it has bounced: take the new course
    }

    private void burst(Vec3 at) {
        Strikes.grenade((ServerLevel) level(), at, kind(), gunner);
        discard();
    }
}
