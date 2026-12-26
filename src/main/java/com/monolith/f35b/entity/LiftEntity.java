package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.garage.Lift;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rigid;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.UUID;

/**
 * What moves on a car lift: two carriages with arms, and the car on them. Hands work twice as fast on a car that hangs there, and nobody needs the jack.
 * While it is up the car does not simulate itself; both sides put it where the arms are, like the crane does with its load, see {@link Works#carry}.
 */
public class LiftEntity extends Entity {
    private static final EntityDataAccessor<Integer> LOAD = SynchedEntityData.defineId(LiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> UP = SynchedEntityData.defineId(LiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> MOVES = SynchedEntityData.defineId(LiftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final Set<LiftEntity> ALL = new Both<>();
    /** Metres from the floor to the top; what it carries, kg; the first tenth of the way the arms swing in. */
    public static final double RISE = 1.75, MOST = 8200, GRAB = 0.1;
    private static final float STEP = 1f / 92;

    /** How far it is up, 0..1. */
    public float up, upOld;
    /** Taken down by somebody who needs nothing back. */
    public boolean free;
    private boolean goal, gone;
    private UUID who;
    private int lost, beep;
    private PickupEntity held;
    private V3 from, was;
    private Quat fromQ;

    public LiftEntity(EntityType<? extends LiftEntity> type, Level level) { super(type, level); noPhysics = true; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(LOAD, 0); b.define(UP, 0f); b.define(MOVES, false); }
    @Override public boolean isPickable() { return false; }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 96 * 96; }
    @Override protected AABB makeBoundingBox(Vec3 p) { return new AABB(p.x - 2.3, p.y, p.z - 2.3, p.x + 2.3, p.y + 3, p.z + 2.3); }

    /** Along the car. */
    public Direction along() { return Direction.fromYRot(getYRot()); }
    /** From the frame of the lift, x to the right of it and z behind, into the world. */
    public V3 out(double x, double y, double z) { Direction d = along(), r = d.getClockWise(); return new V3(getX() + r.getStepX() * x - d.getStepX() * z, getY() + y, getZ() + r.getStepZ() * x - d.getStepZ() * z); }
    public PickupEntity load() { int i = entityData.get(LOAD); return i != 0 && level().getEntity(i) instanceof PickupEntity p && !p.isRemoved() ? p : null; }
    public boolean moves() { return entityData.get(MOVES); }
    /** How high the car is over where it stood. */
    public static double rise(double up) { double t = Math.max(0, Math.min(1, (up - GRAB) / (1 - GRAB))); return RISE * t * t * (3 - 2 * t); }
    /** The lift that a post belongs to. */
    public static LiftEntity at(ServerLevel l, BlockPos p) {
        for (LiftEntity e : l.getEntitiesOfClass(LiftEntity.class, new AABB(p).inflate(4))) if (!e.isRemoved() && !e.gone) for (BlockPos q : Lift.posts(e.blockPosition(), e.along())) if (q.equals(p)) return e;
        return null;
    }

    // ================================================================== the button
    private static void say(Player p, String k) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.carlift_" + k), true); }
    /** Somebody presses the button on a post. */
    public void press(ServerPlayer p) {
        if (goal || up > 0.02f) {
            goal = !goal; say(p, goal ? "up" : "down");
            level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6f, goal ? 1.2f : 0.9f);
            return;
        }
        PickupEntity best = null; String no = "empty"; double near = 9;
        for (PickupEntity c : level().getEntitiesOfClass(PickupEntity.class, getBoundingBox().inflate(1))) {
            Direction d = along(); double x = c.getX() - getX(), z = c.getZ() - getZ(), a = x * d.getClockWise().getStepX() + z * d.getClockWise().getStepZ(), b = x * d.getStepX() + z * d.getStepZ(); V3 f = c.rigid().q.forward();
            double k = Math.abs(f.x * d.getStepX() + f.z * d.getStepZ()), far = Math.hypot(a, b);
            if (Math.abs(c.getY() - c.spec.cg - getY()) > 0.8 || far > 2.6) continue;
            if (c.spec.bike || c.spec.tracked || c.spec.half > 1.5 || c.spec.mass > MOST) { no = "heavy"; continue; }
            if (Math.abs(a) > 0.85 || Math.abs(b) > 1.7 || k < 0.88) { no = "aside"; continue; }
            if (c.rigid().vel.len() > 0.7 || c.solid().lashed() || c.solid().roped()) { no = "stop"; continue; }
            if (far < near) { near = far; best = c; }
        }
        if (best == null) { say(p, no); return; }
        entityData.set(LOAD, best.getId()); who = best.getUUID(); goal = true; lost = 0; say(p, "up");
        level().playSound(null, blockPosition(), MonolithF35B.SND_TANK_LOAD, SoundSource.BLOCKS, 0.7f, 1.3f);
    }
    /** Is anybody in the way of the car on its way down? */
    private Player under(PickupEntity c) {
        double low = getY() + rise(up) + 0.18; Vec3 m = position();
        for (Player p : level().players()) if (!p.isSpectator() && !p.isPassenger() && Math.abs(p.getX() - m.x) < 3.2 && Math.abs(p.getZ() - m.z) < 3.2 && p.getY() < low && p.getY() + p.getBbHeight() > low - 0.06 && p.getBoundingBox().intersects(c.getBoundingBox().inflate(-0.25, 3, -0.25))) return p;
        return null;
    }

    // ================================================================== at work
    @Override
    public void tick() {
        super.tick();
        ALL.add(this);
        upOld = up;
        if (!(level() instanceof ServerLevel l)) {
            float to = entityData.get(UP), d = to - up;
            up = tickCount < 3 || Math.abs(d) > 0.3f ? to : up + Math.max(-STEP * 1.6f, Math.min(STEP * 1.6f, d));
            return;
        }
        if (tickCount % 40 == 7) for (BlockPos p : Lift.posts(blockPosition(), along())) if (l.isLoaded(p) && !l.getBlockState(p).is(Lift.POST)) { fold(l); return; }
        if (entityData.get(LOAD) == 0 && who != null) {                                                  // the world has just been loaded: where is the car?
            if (l.getEntity(who) instanceof PickupEntity c) { entityData.set(LOAD, c.getId()); lost = 0; } else if (++lost > 100) { who = null; goal = false; }
        }
        PickupEntity c = load();
        if (entityData.get(LOAD) != 0 && c == null && ++lost > 30) { let(); goal = false; }
        float before = up;
        if (goal) up = Math.min(1, up + STEP);
        else if (up > 0) {
            Player p = c == null ? null : under(c);
            if (p == null) up = Math.max(0, up - STEP);
            else if (beep++ % 16 == 0) { l.playSound(null, blockPosition(), MonolithF35B.SND_LOCK, SoundSource.BLOCKS, 0.6f, 0.8f); say(p, "under"); }
            if (up == 0) { let(); l.playSound(null, blockPosition(), MonolithF35B.SND_TANK_LOAD, SoundSource.BLOCKS, 0.6f, 1f); }
        }
        boolean m = up != before;
        if (m) { entityData.set(UP, up); if (tickCount % 20 == 0 || !moves()) l.playSound(null, blockPosition().above(), MonolithF35B.SND_CAR_LIFT, SoundSource.BLOCKS, 0.7f, goal ? 1f : 0.86f); if (up == 1) l.playSound(null, blockPosition(), MonolithF35B.SND_TANK_LOAD, SoundSource.BLOCKS, 0.5f, 1.4f); }
        if (m != moves()) entityData.set(MOVES, m);
    }
    private void let() { entityData.set(LOAD, 0); who = null; lost = 0; held = null; was = null; }
    /** Down with it: the posts go, the car is let go where it is, the kit falls out. */
    public void fold(ServerLevel l) {
        if (gone) return;
        gone = true; let();
        for (BlockPos p : Lift.posts(blockPosition(), along())) if (l.getBlockState(p).is(Lift.POST)) l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        if (!free) spawnAtLocation(l, new ItemStack(Lift.KIT));
        discard();
    }

    /** Both sides, once everything has moved: the car is where the arms are. */
    static void carry(Level l) { for (LiftEntity t : ALL) if (t.isRemoved()) ALL.remove(t); else if (t.level() == l) t.hold(); }
    private void hold() {
        PickupEntity c = load();
        if (c == null || up <= 0) { held = null; was = null; return; }
        Rigid r = c.rigid();
        if (held != c) { held = c; from = r.pos; fromQ = r.q; was = null; }
        double in = Math.min(1, up / (GRAB * 0.9)); in = in * in * (3 - 2 * in);
        Direction d = along(); boolean back = r.q.forward().dot(new V3(d.getStepX(), 0, d.getStepZ())) < 0; double yaw = Math.toRadians(d.toYRot() + (back ? 180 : 0)), of = Math.toRadians(fromQ.mcYaw()), turn = Math.IEEEremainder(yaw - of, 2 * Math.PI), level = getY() + c.spec.cg;
        V3 at = up > GRAB ? new V3(getX(), level + rise(up), getZ()) : new V3(from.x + (getX() - from.x) * in, from.y + (level - from.y) * in, from.z + (getZ() - from.z) * in);
        Quat q = up > GRAB ? Quat.fromYawPitchRoll(Math.toDegrees(yaw), 0, 0) : Quat.fromYawPitchRoll(Math.toDegrees(of + turn * in), fromQ.mcPitch() * (1 - in), 0);
        c.solid().hang(this); r.pos = at; r.vel = V3.ZERO; r.omega = V3.ZERO; r.q = q;
        c.setPos(at.x, at.y, at.z); c.setDeltaMovement(Vec3.ZERO); c.setYRot(q.mcYaw()); c.setXRot(q.mcPitch());
        float hang = (float) (-0.13 * Math.max(0, Math.min(1, (up - GRAB) / 0.2)));                       // the wheels sag on their springs
        for (int i = 0; i < 8; i++) { c.st.wheel[i] = hang; c.vis[PickupEntity.WHEEL + i] = hang; }
        if (level().isClientSide()) { V3 o = was == null || was.sub(at).len() > 5 ? at : was; c.xo = c.xOld = o.x; c.yo = c.yOld = o.y; c.zo = c.zOld = o.z; c.thaw(new float[0], q, q); }
        was = at;
        for (Entity p : c.getPassengers()) c.positionRider(p);
    }

    @Override protected void addAdditionalSaveData(ValueOutput o) { o.putFloat("up", up); o.putBoolean("goal", goal); o.putString("who", who == null ? "" : who.toString()); }
    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        up = upOld = n.getFloatOr("up", 0); goal = n.getBooleanOr("goal", false); entityData.set(UP, up);
        try { String s = n.getStringOr("who", ""); who = s.isEmpty() ? null : UUID.fromString(s); } catch (IllegalArgumentException e) { who = null; }
    }
}
