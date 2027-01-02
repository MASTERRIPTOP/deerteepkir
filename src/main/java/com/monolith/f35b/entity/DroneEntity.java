package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.DroneModel;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.function.Consumer;

/**
 * Lyuty, Kosa, Lis-2, Strizh, or a peaceful one: Orlan-10, camera quadcopter, farm hexacopter. While someone flies it he "rides" it, which keeps the chunks loading around the camera;
 * his body stays behind, see {@link Operators}. Without anybody it goes on by itself: to a map target, after an aircraft, or down.
 */
public class DroneEntity extends Entity implements MonolithVehicle, Follow.Seen {
    /** What others fly is shown here as it went, see {@link Follow}. */
    private final Follow follow = new Follow();
    private final net.minecraft.world.entity.InterpolationHandler glide = new net.minecraft.world.entity.InterpolationHandler(this, 2);
    @Override public Follow follow() { return follow; }
    @Override public Quat lies() { return q; }
    @Override public net.minecraft.world.entity.InterpolationHandler getInterpolation() { return glide; }

    public static final int QX = 0, QY = 1, QZ = 2, QW = 3, PHASE = 4, PROP = 5, SPEED = 6, BANK = 7, ARMED = 8, AUTO = 9, AX = 10, AZ = 11, AGE = 12, HP = 13, LEG = 14, ARMS = 15, FLARES = 16, DECOY = 17, HX = 18, HY = 19, HZ = 20, HD = 21, COUNT = 22;
    /** Who steers: the operator, the map route, straight at a marked spot, or the seeker of the interceptor (AX is then an entity id). */
    public static final int HAND = 0, ROUTE = 1, SPOT = 2, CHASE = 3, HOME = 4, LOITER = 5;

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] SYNC = new EntityDataAccessor[COUNT];
    static { for (int i = 0; i < COUNT; i++) SYNC[i] = SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.FLOAT); }

    public static Consumer<DroneEntity> clientFly, clientEffects;

    public final DroneModel.Spec spec;
    public final DroneModel.State st = new DroneModel.State();
    public final float[] vis = new float[COUNT];
    public Quat q = Quat.ID, prevQ = Quat.ID;
    public boolean locallyControlled;
    /** 0 nose camera, 1 outside. Client only. */
    public int eye;
    public float spin, spinOld;
    public int auto;
    public double ax, az, hp;
    /** Flight program: x, z and height above ground of every point in turn, the last one is the target. */
    public int[] program = {};
    public int leg;
    public double cruise;
    /** Missiles under the wings, flares left, ticks for which the last flares still burn. The server's. */
    public int arms, flares = 2, decoy;
    /** Where and which way it started, for the landing. Throttle the automatics want. */
    public V3 home, ahead = new V3(0, 0, -1);
    public double gas = 1;
    private int stage, search, pause, silent;
    /** Ticks until a drone of a swarm goes. */
    private int wait;
    /** Height of the spot marked by eye; NaN: ask the ground. */
    public double ay = Double.NaN;
    private double lastGround = Double.NaN;
    private Vec3 checked;
    private Entity owner;
    /** Control and navigation lost for good: falls, and does not go off. */
    public boolean dud;
    private double jammed;
    private String side;

    /** How much of its link is gone, 0..1. */
    public double strain() { return Math.min(1, jammed); }
    public boolean flying() { return st.phase == DroneModel.FLY; }
    public Entity owner() { return owner; }
    /** May this player give it orders? A drone on the ground that nobody claimed is anybody's. */
    public boolean obeys(Player p) { return side == null && !dud && (owner == null ? st.phase == DroneModel.RAIL : owner.getUUID().equals(p.getUUID())); }
    public String side() { return side != null ? side : Sides.of(owner); }
    public void enlist(String side) { this.side = side; }

    /** Somebody points an anti-drone gun at it. */
    public void jam(Entity by, double dose) {
        jammed += dose;
        if (getFirstPassenger() instanceof ServerPlayer sp && tickCount % 5 == 0) sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.monolith_f35b.ew_warn"), true);
        if (jammed < 1 || dud) return;
        dud = true;
        if (getFirstPassenger() instanceof ServerPlayer sp) Operators.recall(sp);
        auto = HAND; program = new int[0];
        if (by instanceof Player p) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.monolith_f35b.ew_down"), true);
        playSound(MonolithF35B.SND_SERVO, 1f, 0.5f);
        if (level() instanceof ServerLevel sl) sl.sendParticles(com.monolith.f35b.Fx.ELECTRIC_SPARK, true, true, getX(), getY(), getZ(), 40, 0.6, 0.3, 0.6, 0.4);
    }

    public DroneEntity(EntityType<? extends DroneEntity> type, Level level, DroneModel.Spec spec) {
        super(type, level);
        this.spec = spec;
        hp = spec.hp();
        cruise = spec.cruise();
        arms = spec.arms();
        if (spec.plane()) flares = 4;
        blocksBuilding = false;
        noPhysics = !spec.copter();
        st.hover = spec.copter();
        vis[QW] = 1; vis[HP] = (float) hp;
    }

    /** On a stage: it flies where it is put and never comes down on anybody. It is not written to the disk. See the trailer. */
    public boolean staged;
    public void stage(V3 at, V3 dir, double speed, double bank) {
        staged = true; st.pos = at; st.dir = dir.norm(); st.speed = speed; st.bank = bank; st.phase = DroneModel.FLY; st.armed = true; st.prop = 1; st.age = Math.max(st.age, 9);
        apply();
    }
    /** Sets the drone on its rail. */
    public void onRail(V3 base, float yaw) {
        Quat turn = Quat.fromYawPitchRoll(yaw, 0, 0);
        st.pos = base.add(turn.rot(new V3(0, spec.startY(), spec.startZ())));
        st.dir = turn.rot(new V3(0, Math.sin(spec.pitch()), -Math.cos(spec.pitch())));
        apply();
        prevQ = q;
    }

    /** On a rail that is not its own: here, rising like this. */
    public void onRail(V3 at, float yaw, double pitch) {
        st.pos = at; st.dir = Quat.fromYawPitchRoll(yaw, 0, 0).rot(new V3(0, Math.sin(pitch), -Math.cos(pitch))); apply(); prevQ = q;
    }

    private void apply() {
        q = st.q();
        setPos(st.pos.x, st.pos.y, st.pos.z);
        V3 v = st.phase == DroneModel.RAIL ? V3.ZERO : st.vel();
        setDeltaMovement(v.x / 20, v.y / 20, v.z / 20);
        setYRot(q.mcYaw());
        setXRot(q.mcPitch());
    }

    // ===================================================================== data
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { for (int i = 0; i < COUNT; i++) b.define(SYNC[i], i == QW || i == HP ? 1f : 0f); }

    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        hp = n.getDoubleOr("hp", spec.hp());
        st.pos = new V3(getX(), getY(), getZ());
        st.dir = new V3(n.getDoubleOr("dx", 0), n.getDoubleOr("dy", 0), n.getDoubleOr("dz", -1)).norm();
        if (spec.civil()) {
            home = new V3(n.getDoubleOr("hx", getX()), n.getDoubleOr("hy", getY()), n.getDoubleOr("hz", getZ()));
            if (n.getIntOr("fly", 0) == 1) { st.phase = DroneModel.FLY; st.armed = true; st.prop = 1; st.age = 9; st.speed = spec.vMin(); auto = HOME; }
        }
        q = prevQ = st.q();
    }
    @Override
    protected void addAdditionalSaveData(ValueOutput o) { o.putDouble("hp", hp); o.putDouble("dx", st.dir.x); o.putDouble("dy", st.dir.y); o.putDouble("dz", st.dir.z);
        if (home != null) { o.putDouble("hx", home.x); o.putDouble("hy", home.y); o.putDouble("hz", home.z); }
        o.putInt("fly", st.phase == DroneModel.RAIL ? 0 : 1);
    }
    /** A drone with a charge survives a restart only on its rail; a peaceful one finds its way home. */
    @Override public boolean shouldBeSaved() { return !staged && (st.phase == DroneModel.RAIL || spec.civil()) && super.shouldBeSaved(); }

    // ================================================================ behaviour
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean canAddPassenger(Entity p) { return getPassengers().isEmpty(); }
    @Override public boolean dismountsUnderwater() { return false; }
    @Override public boolean mayLeave() { return false; }
    @Override public LivingEntity getControllingPassenger() { return getFirstPassenger() instanceof LivingEntity le ? le : null; }
    public boolean isFlyingVehicle() { return true; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 700 * 700; }

    @Override protected Entity.MovementEmission getMovementEmission() { return Entity.MovementEmission.NONE; }

    protected AABB makeBoundingBox(Vec3 at) {
        if (spec != null && spec.copter()) { double w = spec.farm() ? 0.9 : 0.34, t = spec.startY(); return new AABB(at.x - w, at.y - t, at.z - w, at.x + w, at.y + t, at.z + w); }
        double r = spec == null ? 0.6 : Math.max(0.6, Math.min(spec.plane() ? 2.4 : 1.7, spec.half() * 0.6)), h = spec == null ? 0.4 : spec.jet() || spec.plane() ? 0.9 : 0.45;
        return new AABB(at.x - r, at.y - h, at.z - r, at.x + r, at.y + h, at.z + r);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (st.phase != DroneModel.RAIL || !getPassengers().isEmpty()) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (player.isSecondaryUseActive()) { packUp(player); return InteractionResult.SUCCESS; }
        if (player instanceof ServerPlayer sp) { owner = sp; home = new V3(getX(), getY(), getZ()); Operators.take(sp, this); }
        return InteractionResult.SUCCESS;
    }

    private void packUp(Player to) {
        ItemStack s = new ItemStack(MonolithF35B.droneItem(spec));
        if (!to.getInventory().add(s)) to.drop(s, false);
        if (!spec.copter()) folded((ServerLevel) level());
        discard();
    }
    /** Its catapult goes with it, and only its own. */
    private void folded(ServerLevel sl) { if (!spec.plane()) for (RampEntity r : sl.getEntitiesOfClass(RampEntity.class, getBoundingBox().inflate(6))) if (r.kind() == spec && r.distanceTo(this) < spec.startY() + spec.startZ() + 1.5) r.discard(); }

    public void letOut(Player p, boolean force) { if (getFirstPassenger() == p && p instanceof ServerPlayer sp) Operators.recall(sp); }

    public V3 eyeAt() { return st.pos.add(eye == 0 ? q.rot(new V3(0, -0.02, -spec.length() / 2 - 0.25)) : new V3(0, 0.7, 0)); }

    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        if (!hasPassenger(p)) return;
        V3 w = eyeAt();
        move.accept(p, w.x, w.y - p.getEyeHeight(), w.z);
    }

    // ===================================================================== flight
    /** Ground under a point if it is loaded, otherwise the last height known. */
    private double ground(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (level().hasChunk(bx >> 4, bz >> 4)) return level().getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
        return Double.isNaN(lastGround) ? getY() - spec.cruise() : lastGround;
    }

    /** Where the automatics want to go; null when nothing is set. */
    public V3 guidance() {
        lastGround = ground(getX(), getZ());
        if (auto == CHASE) {
            Entity e = level().getEntity((int) ax);
            gas = 1;
            if (e == null || !e.isAlive() || e instanceof DroneEntity d && d.vis[DECOY] > 0 && distanceTo(e) > 14) {   // the seeker went for the flares
                if (spec.hunter()) { auto = HAND; return null; }
                hold(getX() + st.dir.x * 40, getZ() + st.dir.z * 40);                                         // somebody else was faster: look for another one
                return guidance();
            }
            Vec3 v = e.position().subtract(e.xo, e.yo, e.zo).scale(20);
            if (v.length() > 200) v = Vec3.ZERO;
            if (!spec.hunter()) {
                double lead = Math.min(4, distanceTo(e) / Math.max(20, st.speed));
                return DroneModel.dive(spec, st, new V3(e.getX() + v.x * lead, e.getY() + 0.9, e.getZ() + v.z * lead));
            }
            return DroneModel.chase(st, new V3(e.getX(), e.getY() + e.getBbHeight() * 0.3, e.getZ()), new V3(v.x, v.y, v.z));
        }
        if (spec.civil()) {
            double over = over(), up = DroneModel.clampClimb(Math.max(lastGround, over) + cruise - st.pos.y);
            int n = program.length / 3;
            if (auto == HOME && home != null) {
                double dx = home.x - st.pos.x, dz = home.z - st.pos.z, d = Math.hypot(dx, dz);
                if (d < 60) { st.phase = DroneModel.CHUTE; auto = HAND; return null; }
                return new V3(dx / d, up, dz / d);
            }
            if (auto != ROUTE || n == 0) return null;
            leg = Math.floorMod(leg, n); cruise = program[leg * 3 + 2];
            if (n > 1 && st.phase == DroneModel.FLY && DroneModel.passed(spec, st, program[leg * 3] + 0.5, program[leg * 3 + 1] + 0.5)) leg = (leg + 1) % n;   // round and round
            ax = program[leg * 3] + 0.5; az = program[leg * 3 + 1] + 0.5;
            if (n == 1) return DroneModel.circle(st, ax, az, 80, up);
            double d = Math.max(1e-3, Math.hypot(ax - st.pos.x, az - st.pos.z));
            return new V3((ax - st.pos.x) / d, up, (az - st.pos.z) / d);
        }
        gas = 1;
        if (auto == HOME) return back();
        if (auto == LOITER) { seek(); if (auto == CHASE) return guidance(); return circle(); }
        if (auto != ROUTE && auto != SPOT) return null;
        boolean last = true;
        if (auto == ROUTE && program.length >= 3) {
            int n = program.length / 3;
            leg = Math.max(0, Math.min(leg, n - 1));
            while (leg < n - 1 && st.phase == DroneModel.FLY && DroneModel.passed(spec, st, program[leg * 3] + 0.5, program[leg * 3 + 1] + 0.5)) leg++;
            ax = program[leg * 3] + 0.5; az = program[leg * 3 + 1] + 0.5; cruise = program[leg * 3 + 2];
            last = leg == n - 1;
        }
        V3 t = new V3(ax, !Double.isNaN(ay) ? ay : ground(ax, az), az);
        if (auto == SPOT) return DroneModel.dive(spec, st, t);
        if (last && spec.plane()) {
            if (arms <= 0 && st.phase == DroneModel.FLY) { auto = HOME; stage = 0; return back(); }
            if (Math.hypot(ax - st.pos.x, az - st.pos.z) < spec.circle() * 2) return circle();
        }
        if (last && spec.radarHunter() && Math.hypot(ax - st.pos.x, az - st.pos.z) < 160 && search < 20 * 45) {      // looks around first, dives at the point if nobody is home
            search++;
            seek();
            return auto == CHASE ? guidance() : circle();
        }
        return DroneModel.route(spec, st, t, lastGround, over(), cruise, last && !spec.plane() && !(spec.radarHunter() && search < 20 * 45));
    }

    /** Highest ground on the next few seconds of the way. */
    private double over() {
        double over = lastGround;
        for (int i = 1; i <= 4; i++) over = Math.max(over, ground(st.pos.x + st.dir.x * i * st.speed * 0.7, st.pos.z + st.dir.z * i * st.speed * 0.7));
        return over;
    }

    // ------------------------------------------------------------------- copters
    /** One tick by itself: along the points, home, or just hanging there. */
    public void autopilot() {
        lastGround = ground(getX(), getZ());
        double over = lastGround;
        V3 v = st.vel();
        for (int i = 1; i <= 6; i++) over = Math.max(over, ground(st.pos.x + v.x * i * 0.3, st.pos.z + v.z * i * 0.3));
        V3 want = V3.ZERO;
        int n = program.length / 3;
        if (auto == ROUTE && n == 0) auto = HAND;
        if (auto == ROUTE) {
            leg = Math.max(0, Math.min(leg, n - 1)); cruise = program[leg * 3 + 2];
            if (st.phase == DroneModel.FLY && Math.hypot(program[leg * 3] + 0.5 - st.pos.x, program[leg * 3 + 1] + 0.5 - st.pos.z) < (spec.farm() ? 0.8 : 1.6)) {
                if (leg < n - 1) leg++; else auto = spec.farm() ? HOME : HAND;
            }
            ax = program[leg * 3] + 0.5; az = program[leg * 3 + 1] + 0.5;
            over = Math.max(over, ground(st.pos.x + Math.signum(ax - st.pos.x) * Math.min(3, Math.abs(ax - st.pos.x)), st.pos.z + Math.signum(az - st.pos.z) * Math.min(3, Math.abs(az - st.pos.z))));
            want = DroneModel.glide(spec, st, ax, az, lastGround, over, cruise, spec.farm() && cruise < 8 ? 5 : spec.vMax() * 0.9);
        }
        if (auto == HOME && home != null) {
            double d = Math.hypot(home.x - st.pos.x, home.z - st.pos.z);
            want = d < 1.2 ? DroneModel.settle(st, home.x, home.z, home.y) : DroneModel.glide(spec, st, home.x, home.z, lastGround, over, d < 14 ? Math.max(5, d * 0.6) : 10, spec.vMax() * 0.9);
        }
        double flat = Math.hypot(want.x, want.z);
        hover(want, flat > 1.5 ? Math.atan2(-want.x, -want.z) : Math.atan2(-st.dir.x, -st.dir.z));
    }

    /** Moves a copter for one tick; blocks stop it, and touching the ground on the way down is a landing. */
    public void hover(V3 want, double head) {
        st.pos = new V3(getX(), getY(), getZ());
        V3 was = st.pos;
        for (int i = 0; i < 4; i++) DroneModel.hover(spec, st, want, head, 0.0125);
        if (!st.finite()) { discard(); return; }
        V3 d = st.pos.sub(was);
        if (st.phase == DroneModel.FLY) {
            move(net.minecraft.world.entity.MoverType.SELF, new Vec3(d.x, d.y, d.z));
            resetFallDistance();
            V3 went = new V3(getX() - was.x, getY() - was.y, getZ() - was.z), v = st.drift;
            st.drift = new V3(Math.abs(went.x - d.x) > 1e-4 ? 0 : v.x, Math.abs(went.y - d.y) > 1e-4 ? 0 : v.y, Math.abs(went.z - d.z) > 1e-4 ? 0 : v.z);
            st.pos = new V3(getX(), getY(), getZ());
            if (went.y - d.y > 1e-4 && want.y < -0.3 && st.age > 1.5) {
                st.phase = DroneModel.RAIL; st.armed = false; st.drift = V3.ZERO; auto = HAND;
                playSound(MonolithF35B.SND_TOUCH, 0.25f, 1.7f);
            }
        }
        apply();
    }

    /** Low over a bed on its rounds: that is when the farm drone's nozzles are open. */
    public boolean spraying() { return spec.farm() && st.phase == DroneModel.FLY && auto == ROUTE && getY() - level().getHeight(Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ()) < 7; }

    private void spray(ServerLevel sl) {
        for (int i = 0; i < 7; i++) {
            int x = getBlockX() + random.nextInt(7) - 3, z = getBlockZ() + random.nextInt(7) - 3;
            BlockPos at = new BlockPos(x, sl.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z), soil = at.below();
            var plant = sl.getBlockState(at);
            var earth = sl.getBlockState(soil);
            var wet = net.minecraft.world.level.block.state.properties.BlockStateProperties.MOISTURE;
            if (earth.hasProperty(wet) && earth.getValue(wet) < 7) sl.setBlock(soil, earth.setValue(wet, 7), 2);
            if (plant.is(net.minecraft.tags.BlockTags.CROPS) && plant.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock b && b.isValidBonemealTarget(sl, at, plant)) {
                b.performBonemeal(sl, random, at, plant);
                sl.levelEvent(1505, at, 6);
            }
        }
    }

    /** The world is being closed while it flies: straight back into the owner's pockets. */
    void giveBack(ServerPlayer p) {
        if (isRemoved() || owner == null || !owner.getUUID().equals(p.getUUID())) return;
        ItemStack s = new ItemStack(MonolithF35B.droneItem(spec));
        if (!p.getInventory().add(s)) p.drop(s, false);
        discard();
    }
    static void giveBackAll(ServerPlayer p, Entity flown) {
        if (flown instanceof DroneEntity f && f.spec.civil() && f.st.phase != DroneModel.RAIL) f.giveBack(p);
        for (DroneEntity d : new java.util.ArrayList<>(ALONE)) if (d.spec.civil() && d.st.phase != DroneModel.RAIL) d.giveBack(p);
    }

    /** Stay around a point until told otherwise. */
    public void hold(double x, double z) { auto = LOITER; ax = x; az = z; search = 0; }

    private V3 circle() { gas = spec.plane() ? 0.7 : 0.8; return DroneModel.orbit(st, ax, az, spec.circle(), DroneModel.climb(st, over() + cruise)); }

    /** The Harop hears a radar and goes for it. */
    private void seek() {
        if (!spec.radarHunter() || st.phase != DroneModel.FLY || st.age < 3 || tickCount % 10 != 0) return;
        RigEntity best = null; double near = 230;
        for (RigEntity r : level().getEntitiesOfClass(RigEntity.class, new AABB(ax, getY(), az, ax, getY(), az).inflate(230, 400, 230))) {
            if (!r.isAlive() || !(r.spec.radar || r.spec.sam) || side() != null && side().equals(Sides.of(r))) continue;
            double d = Math.hypot(r.getX() - ax, r.getZ() - az);
            if (d < near) { near = d; best = r; }
        }
        if (best != null) { auto = CHASE; ax = best.getId(); }
    }

    /** Home: a landing for the planes, a parachute for the Strizh. */
    private V3 back() {
        if (home == null) { hold(getX(), getZ()); return circle(); }
        double floor = over() + Math.min(cruise, 60);
        if (!spec.plane()) {
            double dx = home.x - st.pos.x, dz = home.z - st.pos.z, d = Math.max(1, Math.hypot(dx, dz));
            if (spec.chute() && d < 130) { st.phase = DroneModel.CHUTE; auto = HAND; return null; }
            return new V3(dx / d, DroneModel.climb(st, floor), dz / d);
        }
        double r = spec.vMax() * 0.6 / spec.turn();
        if (stage < 2) {
            V3 p = home.sub(ahead.mul(stage == 0 ? r * 4 + 150 : r * 1.6 + 150));
            if (DroneModel.passed(spec, st, p.x, p.z)) stage++;
        } else if (home.sub(st.pos).dot(ahead) < -60) stage = 0;                                                     // missed the strip: once more
        gas = stage == 2 ? 0 : 0.6;
        return DroneModel.landing(spec, st, home, ahead, stage, stage == 2 ? 0 : floor);
    }
    public void comeBack() { if (home != null && st.phase == DroneModel.FLY) { auto = HOME; stage = 0; program = new int[0]; } }
    public void restart() { leg = 0; search = 0; stage = 0; ay = Double.NaN; }

    public void simulate(V3 want, double thrust) {
        st.pos = new V3(getX(), getY(), getZ());
        int was = st.phase;
        for (int i = 0; i < 4; i++) DroneModel.step(spec, st, want, thrust, 0.0125);
        if (!st.finite()) { discard(); return; }
        if (st.phase == DroneModel.FLY && auto != HOME && st.pos.y - ground(st.pos.x, st.pos.z) > 15 && level().canSeeSky(blockPosition())) {     // the wind carries it off, the autopilot corrects
            V3 w = com.monolith.f35b.physics.Dynamics.wind(level().getGameTime() / 20.0, st.pos, level().getRainLevel(1) + level().getThunderLevel(1));
            st.pos = st.pos.add(w.mul(0.05 * 0.25));
        }
        if (spec.plane()) wheels(was);
        apply();
    }

    /** Set when the take-off run or the landing ran into something. */
    private boolean bumped;

    /** On the ground the wheels follow it; coming home, the ground is where the flight ends. */
    private void wheels(int was) {
        double floor = ground(st.pos.x, st.pos.z) + spec.startY(), y = st.pos.y;
        if (st.phase == DroneModel.FLY) {
            if (was == DroneModel.FLY && auto == HOME && stage == 2 && y <= floor + 0.05 && y > floor - 1.6) { st.phase = DroneModel.ROLL; auto = HAND; st.pos = new V3(st.pos.x, floor, st.pos.z); }
            return;
        }
        if (st.phase == DroneModel.RAIL && was == DroneModel.RAIL && st.slide == 0) return;
        if (floor - y > 1.3) { if (st.phase == DroneModel.RAIL && st.speed > 9) bumped = true; else st.speed = 0; return; }
        st.pos = new V3(st.pos.x, y + Math.max(-0.5, Math.min(0.5, floor - y)), st.pos.z);
        if (was == DroneModel.ROLL && st.phase == DroneModel.RAIL) auto = HAND;
    }

    @Override
    public void tick() {
        prevQ = q;
        spinOld = spin;
        super.tick();
        if (level().isClientSide()) {
            if (locallyControlled && clientFly != null) { glide.cancel(); follow.carried(); clientFly.accept(this); fromServer(); fillVis(); }
            else {
                if (follow.show(this, q)) glide.cancel(); else glide.interpolate();
                float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]);
                adopt(follow.late(v)); fromServer(); System.arraycopy(v, 0, vis, 0, COUNT);
                if (follow.q() != null) { q = follow.q(); if (!st.hover) st.dir = q.forward(); }
            }
            spin += vis[PROP] * 1.9f;
            if (clientEffects != null) clientEffects.accept(this);
            return;
        }
        if (staged) { fillVis(); for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]); return; }
        ServerLevel sl = (ServerLevel) level();
        com.monolith.f35b.net.Tracks.step(this, follow, q, getControllingPassenger() == null || silent > 12);
        com.monolith.f35b.war.Blame.fly(this);                                   // the way it came, for the replay
        if (decoy > 0) decoy--;
        if (wait > 0 && --wait == 0) st.armed = true;
        jammed = Math.max(0, jammed - 0.012);
        if (dud && st.phase == DroneModel.RAIL && spec.copter()) { dud = false; jammed = 0; }                 // down, picked up, as good as new
        if (!spec.civil()) Fleet.see(this);
        if (st.phase == DroneModel.RAIL && st.speed < 0.05 && !(st.armed && st.prop > 0.9)) { home = new V3(getX(), getY(), getZ()); ahead = new V3(st.dir.x, 0, st.dir.z).norm(); }
        boolean alone = getControllingPassenger() == null || st.phase != DroneModel.RAIL && ++silent > 12;           // the operator's picture is not there yet: do not hang in the air
        if (alone && (st.phase != DroneModel.RAIL || st.armed)) {
            if (spec.plane() && auto == HAND && !dud && st.phase == DroneModel.FLY && getControllingPassenger() == null) { auto = HOME; stage = 0; }
            if (spec.civil() && !dud) {
                if (auto != ROUTE && auto != HOME && st.phase != DroneModel.CHUTE) auto = !spec.copter() && program.length >= 3 ? ROUTE : HOME;
                if (home == null) home = new V3(getX(), getY(), getZ());
            }
            if (dud && spec.copter()) hover(new V3(0, -3.5, 0), Math.atan2(-st.dir.x, -st.dir.z));      // lost: comes down where it is
            else if (spec.copter()) autopilot();
            else {
            if (dud && spec.civil()) st.phase = DroneModel.CHUTE;
            V3 want = dud || st.phase == DroneModel.RAIL && auto == HAND ? null : guidance();
            if (want == null && !dud && auto == HAND && st.phase == DroneModel.FLY && getControllingPassenger() != null) want = st.dir;      // the operator's picture hangs for a moment: it flies on as he left it
            simulate(want, dud ? 0 : spec.civil() ? 0.6 : gas);
            }
            lastTick = sl.getServer().getTickCount();
            if (st.phase != DroneModel.RAIL) {
                ALONE.add(this);
                if (tickCount % 8 == 0) { ticket(sl, 0); ticket(sl, 1.5); ticket(sl, 3); }
            }
        }
        if (spec.plane()) service(sl);
        Vec3 now = position();
        if (bumped) { detonate(sl, now, null); return; }
        if (spraying() && tickCount % 2 == 0) spray(sl);
        if (!spec.copter() && st.phase != DroneModel.RAIL && st.phase != DroneModel.ROLL && checked != null && !isRemoved()) collide(sl, checked, now);
        checked = now;
        if (isRemoved()) return;
        if (tickCount > 20 * 60 * 20 && !spec.civil() && st.phase != DroneModel.RAIL || getY() < sl.getMinY() - 10) { discard(); return; }
        fillVis();
        for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]);
    }

    private boolean rolled;

    /** Planes: missiles from the circle over the last point; fuel, missiles and patches on the ground. */
    private void service(ServerLevel sl) {
        if (st.phase == DroneModel.ROLL) rolled = true;
        if (rolled && st.phase == DroneModel.RAIL) { rolled = false; arms = spec.arms(); flares = 4; hp = spec.hp(); tickCount = 21; playSound(MonolithF35B.SND_TANK_LOAD, 1f, 1f); }
        if (pause > 0) pause--;
        if (auto != ROUTE || program.length < 3 || leg != program.length / 3 - 1 || st.phase != DroneModel.FLY || arms <= 0 || pause > 0) return;
        double x = program[leg * 3] + 0.5, z = program[leg * 3 + 1] + 0.5, d = Math.hypot(x - getX(), z - getZ());
        if (d < 340 && tickCount % 40 == 0) for (double k : new double[]{1, 0.5})                                   // the missile has to find a living world on its way
            sl.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(BlockPos.containing(getX() + (x - getX()) * k, 0, getZ() + (z - getZ()) * k)), 5);
        if (d > 230 || !sl.hasChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) return;
        shoot(new Vec3(x, sl.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)), z), 45);
        pause = 34;
    }

    /** Drones on their own. One that has outrun the loading of the world waits here for its chunk instead of being forgotten. */
    private static final java.util.Set<DroneEntity> ALONE = new java.util.HashSet<>();
    private int lastTick;

    private void ticket(ServerLevel sl, double ahead) {
        V3 v = st.vel();
        sl.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(BlockPos.containing(getX() + v.x * ahead, 0, getZ() + v.z * ahead)), 4);
    }
    static void watch(net.minecraft.server.MinecraftServer s) {
        if (ALONE.isEmpty()) return;
        ALONE.removeIf(d -> d.isRemoved() || d.st.phase == DroneModel.RAIL || !d.getPassengers().isEmpty());
        for (DroneEntity d : ALONE) if (s.getTickCount() - d.lastTick > 2 && (s.getTickCount() - d.lastTick) % 10 == 3 && d.level() instanceof ServerLevel sl) { d.ticket(sl, 0); d.ticket(sl, 1); }
    }
    static void forget() { ALONE.clear(); }

    private void collide(ServerLevel sl, Vec3 from, Vec3 to) {
        Vec3 nose = to.add(st.dir.x * spec.length() * 0.4, st.dir.y * spec.length() * 0.4, st.dir.z * spec.length() * 0.4);
        if (spec.hunter() && auto == CHASE && sl.getEntity((int) ax) instanceof Entity e && e.isAlive()) {     // proximity fuse
            Vec3 c = e.position().add(0, e.getBbHeight() * 0.3, 0), d = to.subtract(from);
            double f = Math.max(0, Math.min(1, c.subtract(from).dot(d) / Math.max(1e-6, d.lengthSqr())));
            if (from.add(d.scale(f)).distanceTo(c) < 2.6 + e.getBbWidth() * 0.5) { detonate(sl, from.add(d.scale(f)), e); return; }
        }
        ShellEntity.Hit h = ShellEntity.trace(sl, this, from, st.phase == DroneModel.CHUTE ? to.add(0, -0.8, 0) : nose, this);
        if (h == null || h.entity() instanceof RampEntity || h.entity() != null && st.age < 0.6) return;
        if (st.phase == DroneModel.CHUTE && h.entity() == null) {                                    // down in one piece
            spawnAtLocation(sl, new ItemStack(MonolithF35B.droneItem(spec)));
            playSound(MonolithF35B.SND_TOUCH, 0.7f, 0.8f);
            discard();
            return;
        }
        detonate(sl, h.at(), h.entity());
    }

    private void detonate(ServerLevel sl, Vec3 at, Entity hit) {
        if (getFirstPassenger() instanceof ServerPlayer sp) Operators.recall(sp);
        discard();
        if (dud) {                                                          // the airframe is a trophy
            sl.sendParticles(com.monolith.f35b.Fx.LARGE_SMOKE, at.x, at.y, at.z, 25, 0.8, 0.3, 0.8, 0.03);
            sl.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TOUCH_HARD, net.minecraft.sounds.SoundSource.NEUTRAL, 1f, 1f);
            spawnAtLocation(sl, new ItemStack(MonolithF35B.droneItem(spec)));
            return;
        }
        com.monolith.f35b.war.Blame.land(this, null, owner, at, hit, -1, false);
        if (spec.blast() == -2) { ShellEntity.charge(sl, this, owner, at, st.dir); return; }
        if (spec.plane()) { wreck(sl); return; }
        if (spec.civil()) { pop(sl); spawnAtLocation(sl, new ItemStack(MonolithF35B.droneItem(spec))); return; }        // broken, but it can be mended
        if (spec.hunter()) Strikes.flak(sl, at, hit, this, owner); else Strikes.blast(sl, at, spec.blast(), this, owner);
    }

    private void pop(ServerLevel sl) {
        sl.sendParticles(com.monolith.f35b.Fx.EXPLOSION, true, true, getX(), getY(), getZ(), 2, 0.2, 0.2, 0.2, 0);
        sl.sendParticles(com.monolith.f35b.Fx.LARGE_SMOKE, true, true, getX(), getY(), getZ(), 24, 0.4, 0.4, 0.4, 0.05);
        sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_TANK_HIT, net.minecraft.sounds.SoundSource.NEUTRAL, 1.2f, 1.5f);
    }

    @Override
    public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (st.phase != DroneModel.RAIL && source.getDirectEntity() instanceof Player p && p.hasInfiniteMaterials() && p.isShiftKeyDown()) { if (getFirstPassenger() instanceof ServerPlayer sp) Operators.recall(sp); discard(); return true; }
        if (st.phase == DroneModel.RAIL && source.getDirectEntity() instanceof Player p) { if (p.hasInfiniteMaterials()) { if (!spec.copter()) folded(sl); discard(); } else packUp(p); return true; }
        hp -= amount;
        if (hp > 0) return true;
        if (spec.civil()) { if (getFirstPassenger() instanceof ServerPlayer sp) Operators.recall(sp); discard(); pop(sl); return true; }
        breakUp(sl);
        return true;
    }

    /** In pieces in the air: the charge does not reach the ground. Also the self-destruct button. */
    public void breakUp(ServerLevel sl) {
        if (getFirstPassenger() instanceof ServerPlayer sp) Operators.recall(sp);
        discard();
        wreck(sl);
    }
    private void wreck(ServerLevel sl) {
        sl.explode(this, getX(), getY(), getZ(), spec.jet() || spec.plane() ? 4f : 2.5f, Level.ExplosionInteraction.NONE);
        sl.sendParticles(com.monolith.f35b.Fx.LARGE_SMOKE, true, true, getX(), getY(), getZ(), 40, 1, 1, 1, 0.08);
        sl.sendParticles(com.monolith.f35b.Fx.FLAME, true, true, getX(), getY(), getZ(), 40, 0.6, 0.6, 0.6, 0.15);
    }

    // ------------------------------------------------------------- the extras
    private void fromServer() { hp = entityData.get(SYNC[HP]); arms = Math.round(entityData.get(SYNC[ARMS])); flares = Math.round(entityData.get(SYNC[FLARES])); decoy = Math.round(entityData.get(SYNC[DECOY]));
        if (entityData.get(SYNC[HD]) > 0) { double a = entityData.get(SYNC[HD]) - 10; home = new V3(entityData.get(SYNC[HX]), entityData.get(SYNC[HY]), entityData.get(SYNC[HZ])); ahead = new V3(Math.sin(a), 0, -Math.cos(a)); } }
    public void ownedBy(Entity e) { owner = e; }

    /** One small missile at the marked spot. */
    public void shoot(Vec3 at) { shoot(at, 7); }
    /** @param around how far from the spot a vehicle or a soldier may stand to be taken instead of it */
    private void shoot(Vec3 at, double around) {
        if (!(level() instanceof ServerLevel sl) || arms <= 0 || st.phase != DroneModel.FLY || at.distanceTo(position()) > 450) return;
        V3 from = st.pos.add(q.rot(spec.pylon(4 - arms).add(new V3(0, -0.2, -0.8)))), d = new V3(at.x, at.y, at.z).sub(from);
        if (spec.plane()) {                                                            // laser-guided: finds the vehicle next to the mark
            Entity prey = prey(sl, at, around);
            arms--;
            ShellEntity.hellfire(sl, this, from, st.dir, st.vel(), prey, prey != null ? prey.position() : at);
            playSound(MonolithF35B.SND_ATGM, 1f, 1f);
            return;
        }
        if (d.norm().dot(st.dir) < 0.35) return;                                       // not over the shoulder
        arms--;
        ShellEntity.launch(sl, this, from, d, ShellEntity.ATGM, V3.ZERO);
        playSound(MonolithF35B.SND_ATGM, 1f, 1.2f);
    }

    /** What the camera of a plane takes for a target: enemy vehicles first, then monsters; never the owner's own. */
    private Entity prey(ServerLevel sl, Vec3 at, double around) {
        Entity best = null; double near = 1e9;
        String me = side();
        for (Entity e : sl.getEntities(this, new AABB(at, at).inflate(around, 14, around))) {
            boolean car = e instanceof MonolithVehicle && !(e instanceof DroneEntity k && k.flying());
            if (!car && !(e instanceof SoldierEntity) || !e.isAlive() || e.getVehicle() != null || Sides.hidden(e)) continue;
            if (me != null && me.equals(Sides.of(e)) || e instanceof DroneEntity k && k.owner != null && k.owner == owner) continue;
            double d = Math.hypot(e.getX() - at.x, e.getZ() - at.z);
            if (d > around) continue;
            d += (car ? 0 : 60) + marked(sl, e) * 100;
            if (d < near) { near = d; best = e; }
        }
        return best;
    }
    /** Missiles already on their way to it. */
    private int marked(ServerLevel sl, Entity e) { return sl.getEntitiesOfClass(ShellEntity.class, e.getBoundingBox().inflate(200), m -> m.kind() == ShellEntity.JAVELIN && m.prey() == e).size(); }

    /** Flares: a missile on its way loses the drone, an interceptor looks elsewhere. */
    public boolean flare() {
        if (!(level() instanceof ServerLevel sl) || flares <= 0 || decoy > 0 || st.phase != DroneModel.FLY) return false;
        flares--;
        decoy = 45;
        for (int i = 0; i < 14; i++) {
            V3 v = q.rot(new V3((i % 2 == 0 ? -1 : 1) * (0.5 + random.nextDouble() * 0.6), -0.2 - random.nextDouble() * 0.3, 0.4 + random.nextDouble() * 0.5));
            sl.sendParticles(com.monolith.f35b.Fx.FIREWORK, true, true, getX(), getY() - 0.3, getZ(), 0, v.x, v.y, v.z, 0.9);
            sl.sendParticles(com.monolith.f35b.Fx.FLAME, true, true, getX() + v.x * 2, getY() + v.y * 2, getZ() + v.z * 2, 3, 0.3, 0.3, 0.3, 0.05);
        }
        playSound(net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.4f, 0.8f);
        return true;
    }

    /** Sends every other drone of the same owner that waits on a rail nearby after this one, a little apart from each other. */
    public int swarm(Player by, int[] way) {
        int i = 0;
        for (DroneEntity d : level().getEntitiesOfClass(DroneEntity.class, getBoundingBox().inflate(48))) {
            if (d == this || d.spec.hunter() || d.st.phase != DroneModel.RAIL || d.st.armed || d.wait > 0 || !d.getPassengers().isEmpty() || d.owner != null && d.owner != by) continue;
            d.send(by, way, i + 1);
            if (++i >= 24) break;
        }
        return i;
    }

    /** Off along this route, from the rail or from wherever it is. @param n place in the group, 0 flies exactly over the points */
    public void send(Player by, int[] way, int n) {
        int side = n == 0 ? 0 : (n % 2 == 1 ? 1 : -1) * ((n - 1) / 2 + 1), i = Math.max(0, n - 1);
        int[] p = way.clone();
        for (int k = 0; k < p.length / 3; k++) { boolean last = k == p.length / 3 - 1; p[k * 3] += side * (last ? 3 : 8); if (n > 0) { p[k * 3 + 1] += last ? i % 3 * 3 - 3 : side * 4; p[k * 3 + 2] += i % 3 * 5; } }
        program = p; auto = ROUTE; owner = by;
        restart();
        go(n);
    }
    public void go(int n) { if (st.phase == DroneModel.RAIL && !st.armed && wait == 0) wait = 2 + n * (spec.plane() ? 60 : 14); }
    public boolean waiting() { return wait > 0; }

    // --------------------------------------------------------------- data sync
    /** Whoever is shown it for the first time gets it as it is, not as machines are born: he may sit at its controls already and would fly on with an empty tank. */
    @Override public void tell() { fillVis(); for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]); }
    public void fillVis() {
        float[] v = vis;
        v[QX] = (float) q.x; v[QY] = (float) q.y; v[QZ] = (float) q.z; v[QW] = (float) q.w;
        v[PHASE] = st.phase; v[PROP] = (float) st.prop; v[SPEED] = (float) st.speed; v[BANK] = (float) st.bank; v[ARMED] = st.armed ? 1 : 0;
        v[AUTO] = auto; v[AX] = (float) ax; v[AZ] = (float) az; v[AGE] = (float) st.age; v[LEG] = leg; v[ARMS] = arms; v[FLARES] = flares; v[DECOY] = decoy; v[HP] = (float) hp;
        if (home != null) { v[HX] = (float) home.x; v[HY] = (float) home.y; v[HZ] = (float) home.z; v[HD] = (float) (10 + Math.atan2(ahead.x, -ahead.z)); }      // ten more, so that nought means "not known"
    }

    /** From the operator's client or, on the other clients, from the server. */
    public void adopt(float[] v) {
        float[] base = {vis[HX], vis[HY], vis[HZ], vis[HD]}, own = {vis[HP], vis[ARMS], vis[FLARES], vis[DECOY]};
        System.arraycopy(v, 0, vis, 0, COUNT);
        for (int i = 0; i < 4; i++) vis[HX + i] = base[i];
        vis[HP] = own[0]; vis[ARMS] = own[1]; vis[FLARES] = own[2]; vis[DECOY] = own[3];
        q = new Quat(v[QX], v[QY], v[QZ], v[QW]).normalize();
        int phase = Math.round(v[PHASE]);
        if (phase == DroneModel.CHUTE && !spec.chute() || phase == DroneModel.ROLL && !spec.plane()) phase = DroneModel.FLY;
        st.phase = phase; st.prop = v[PROP]; st.speed = v[SPEED]; st.bank = v[BANK]; st.armed = v[ARMED] > 0.5f; st.age = v[AGE];
        st.dir = q.forward();
        if (st.hover) { V3 f = new V3(st.dir.x, 0, st.dir.z).norm(); st.dir = f.len() < 0.5 ? new V3(0, 0, -1) : f; }
        auto = Math.round(v[AUTO]);
        if (spec.civil() && (auto == SPOT || auto == CHASE)) auto = HAND; ax = v[AX]; az = v[AZ]; leg = Math.round(v[LEG]);
    }
    /** Takes over what the server last said about it, for a client that has only just met it. */
    public void meet() { float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]); if (v[QX] != 0 || v[QY] != 0 || v[QZ] != 0 || v[QW] != 0) { adopt(v); fromServer(); System.arraycopy(v, 0, vis, 0, COUNT); prevQ = q; } }
    public void follow(double x, double y, double z) { silent = 0; if (st.hover) { V3 v = new V3(x - getX(), y - getY(), z - getZ()).mul(20).clampLen(spec.vMax() * 1.3); st.drift = st.drift == null ? v : st.drift.add(v.sub(st.drift).mul(0.4)); } st.pos = new V3(x, y, z); setPos(x, y, z); V3 v = st.vel(); setDeltaMovement(v.x / 20, v.y / 20, v.z / 20); setYRot(q.mcYaw()); setXRot(q.mcPitch()); }

    public Quaternionf renderQuat(float pt) { Quat r = Quat.slerp(prevQ, q, pt); return new Quaternionf((float) r.x, (float) r.y, (float) r.z, (float) r.w); }
    public void lerpTo(double x, double y, double z, float yr, float xr, int steps) { if (!locallyControlled) setPos(x, y, z); }
}
