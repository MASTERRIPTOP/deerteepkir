package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.EkranoModel;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import com.monolith.f35b.Fx;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.Set;
import java.util.function.Consumer;

/** The ekranoplan "Lun" in full size. The bridge between {@link EkranoModel} and the world. */
public class LunEntity extends Entity implements MonolithVehicle, EkranoModel.World, Heavy, Seats.Host {
    private static final Seats.Sync CREW = Seats.ids(LunEntity.class, 8);
    private final Seats seats = new Seats(this, CREW);
    private static final int[] ROLES = Seats.simple(8, true);
    /** Client: the one who watches here. */
    public Entity viewer;
    public static final int QX = 0, QY = 1, QZ = 2, QW = 3, ENGINE = 4, THROTTLE = 5, BLOW = 6, FLAPS = 7, SPRAY = 8, WET = 9, HEIGHT = 10, AIM = 11, GUNFIRE = 14,
            SHOTS = 15, LID = 16, SINK = 17, DAMAGE = 18, MISSILES = 19, SHELLS = 20, TURN = 21, SPEED = 22, CLIMB = 23, COUNT = 24;
    /** What the crew can ask for. */
    public static final int LAUNCH = 0, BOARD = 1;
    public static final int MAX_MISSILES = 6, MAX_SHELLS = 1600, SEATS = 8, MIN_RANGE = 70, MAX_RANGE = 3000;
    /** Turrets: front and rear, above the keel, and how far they turn from their own axis and up and down. */
    public static final V3[] TURRET = {new V3(0, 8.62, -18.6), new V3(0, 7.72, 37.4)};
    public static final double GUN_YAW = 2.2, GUN_DOWN = 0.45, GUN_UP = 1.35;
    private static final V3[] SEAT = {new V3(-0.72, 8.62, -26.1), new V3(0.72, 8.62, -26.1), new V3(-1.5, 9.7, -15), new V3(1.5, 9.7, -15), new V3(-1.5, 9.7, -4), new V3(1.5, 9.7, -4), new V3(-1.5, 9.7, 8), new V3(1.5, 9.7, 8)};
    /** The hull as boxes: x0 y0 z0 x1 y1 z1, y above the keel. */
    private static final double[][] BOX = {{-2.7, 0.4, -33, 2.7, 8.2, 36}, {-21.6, 1.2, -8, 21.6, 4.6, 10}, {-0.7, 8, 25, 0.7, 18.6, 38}, {-10.4, 8.2, -24.6, 10.4, 10.9, -16}, {-2.2, 8.2, -15.5, 2.2, 13, 20.5}, {-13.2, 17.2, 30, 13.2, 19.3, 40}};

    /** It is far longer than the grid in which the game looks for entities, so whoever shoots has to ask here. */
    private static final Set<LunEntity> ALL = new Both<>();

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] SYNC = new EntityDataAccessor[COUNT];
    static { for (int i = 0; i < COUNT; i++) SYNC[i] = SynchedEntityData.defineId(LunEntity.class, EntityDataSerializers.FLOAT); }

    public static Consumer<LunEntity> clientSail, clientEffects;

    public final float[] vis = new float[COUNT], visOld = new float[COUNT];
    public final EkranoModel.State st = new EkranoModel.State();
    public final EkranoModel.Input in = new EkranoModel.Input();
    public Quat prevQ = Quat.ID;
    public boolean locallyControlled, exitAllowed;
    /** 0 on the bridge, 1 outside. Client only. */
    public int eye;
    public V3 aim = new V3(0, 0, -1);
    public double damage, lid;
    public int missiles = MAX_MISSILES, shells = MAX_SHELLS, shots;
    private double crashSeen;
    private int cooldown, rearm, restTicks, dying;
    /** The order waiting for the lid to open. */
    private Entity prey; private Vec3 spot; private boolean armed;

    public LunEntity(EntityType<? extends LunEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        vis[QW] = visOld[QW] = 1; vis[AIM + 2] = visOld[AIM + 2] = -1;
        setBoundingBox(makeBoundingBox(position()));
    }

    // ===================================================================== data
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        for (int i = 0; i < COUNT; i++) b.define(SYNC[i], i == QW ? 1f : i == AIM + 2 ? -1f : i == MISSILES ? (float) MAX_MISSILES : i == SHELLS ? (float) MAX_SHELLS : 0f);
        Seats.define(b, CREW);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) { solid().fuel.set(n.getDoubleOr("tank", 1)); solid().load(n);
        damage = n.getDoubleOr("damage", 0); missiles = n.getIntOr("missiles", MAX_MISSILES); shells = n.getIntOr("shells", MAX_SHELLS);
        face(n.getDoubleOr("yaw", 0));
        st.pos = new V3(getX(), getY(), getZ());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) { o.putDouble("tank", solid().fuel.left()); solid().save(o); o.putDouble("damage", damage); o.putInt("missiles", missiles); o.putInt("shells", shells); o.putDouble("yaw", st.yaw); }

    /** Points the bow; yaw in radians, 0 to the north, counted to the left. */
    public void face(double yaw) { st.yaw = yaw; st.q = Quat.axisAngle(new V3(0, 1, 0), yaw); }

    // ================================================================ behaviour
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean canAddPassenger(Entity p) { return getPassengers().size() < seats.count() && st.sink == 0; }

    // ===================================================================== crew
    @Override public Seats seats() { return seats; }
    /** The pilot, the weapons officer with the guns and the missiles, and the rest of the crew. */
    @Override public int[] roles() { return ROLES; }
    @Override public V3 place(int seat) { return EkranoModel.at(st, SEAT[Math.max(0, Math.min(seat, SEATS - 1))]); }
    @Override public String seatName(int seat) { return seat == 0 ? "pilot" : seat == 1 ? "bombardier" : "passenger"; }
    @Override public boolean busy() { return st.vel.len() > 5; }
    @Override public void stepOut(Player p) { if (seats.roleOf(p) != Seats.DRIVER && mayLeave(p)) p.stopRiding(); }
    @Override protected void addPassenger(Entity p) { super.addPassenger(p); seats.board(p); }
    @Override protected void removePassenger(Entity p) { seats.left(p); super.removePassenger(p); }
    public LivingEntity gunner() { return seats.acts(Seats.GUNNER) instanceof LivingEntity le ? le : getControllingPassenger(); }
    /** The officer's hands, wherever it is flown from: where the turrets look, the trigger. */
    public void crewInputs() {
        V3 d = Jam.on(this) ? null : seats.dir(Seats.GUN);
        if (d != null) aim = d;
        vis[GUNFIRE] = d != null && seats.held(Seats.GUN, Seats.FIRE) ? 1 : 0;
    }
    @Override public boolean dismountsUnderwater() { return false; }
    @Override public boolean mayLeave() { return exitAllowed; }
    @Override public boolean mayLeave(Entity who) { return who == seats.at(Seats.DRIVER) ? exitAllowed : true; }
    /** Only the pilot flies it. */
    @Override public LivingEntity getControllingPassenger() { return seats.at(Seats.DRIVER) instanceof LivingEntity le ? le : null; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 700 * 700; }
    public boolean isFlyingVehicle() { return true; }
    protected AABB makeBoundingBox(Vec3 at) { return new AABB(at.x - 3, at.y - EkranoModel.CG, at.z - 3, at.x + 3, at.y + 4.2, at.z + 3); }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide()) board(p);
        return InteractionResult.SUCCESS;
    }

    /** A hand on the hull anywhere: ammunition, or up the ladder. */
    public void board(Player p) {
        if (p.isPassenger() || p.isSecondaryUseActive() || away(p.getEyePosition()) > 8 || st.sink > 0) return;
        ItemStack held = p.getMainHandItem();
        if (Shells.load(this, p, InteractionHand.MAIN_HAND)) return;
        if (held.is(Items.TNT) && Shells.free(this) && (missiles < MAX_MISSILES || shells < MAX_SHELLS)) {
            missiles = Math.min(MAX_MISSILES, missiles + 1); shells = Math.min(MAX_SHELLS, shells + 400);
            if (!p.hasInfiniteMaterials()) held.shrink(1);
            playSound(MonolithF35B.SND_TANK_LOAD, 1f, 0.7f);
            return;
        }
        if (getPassengers().size() >= SEATS) return;
        if (getPassengers().isEmpty()) exitAllowed = false;
        p.startRiding(this);
    }

    public void letOut(Player p, boolean force) {
        if (!hasPassenger(p)) return;
        if (seats.at(Seats.DRIVER) != p) { if (force || mayLeave(p)) p.stopRiding(); return; }
        if (!force && st.vel.len() > 3) return;
        exitAllowed = true;
        p.stopRiding();
    }

    public static V3 seat(int i) { return SEAT[Math.min(i, SEATS - 1)]; }
    public V3 eyeAt() { return eye == 1 ? st.pos.add(new V3(0, 13, 0)) : EkranoModel.at(st, SEAT[0]); }

    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        int i = seats.of(p);
        if (i < 0) { if (!hasPassenger(p)) return; i = SEATS - 1; }
        boolean me = level().isClientSide() && p == viewer;
        V3 w = i == 0 ? (level().isClientSide() && viewer != null && !me ? EkranoModel.at(st, SEAT[0]) : eyeAt()) : me && eye == 1 ? eyeAt() : EkranoModel.at(st, SEAT[Math.min(i, SEATS - 1)]);
        move.accept(p, w.x, w.y - p.getEyeHeight(), w.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity p) {
        Vec3 on = st.sink > 0 ? null : Doors.leave(this);
        if (on != null) return on;
        V3 w = EkranoModel.at(st, new V3(-4.6, 3, -24));
        return new Vec3(w.x, Math.max(ground(w.x, w.z), surface(w.x, w.z) - 0.6), w.z);
    }

    // ===================================================================== tick
    @Override
    public void tick() {
        prevQ = st.q;
        super.tick();
        solid.tick();
        ALL.add(this);
        System.arraycopy(vis, 0, visOld, 0, COUNT);
        if (cooldown > 0) cooldown--;
        if (level().isClientSide()) {
            if (locallyControlled && clientSail != null) { fromServer(); clientSail.accept(this); fillVis(); }
            else {
                float[] v = new float[COUNT];
                for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]);
                adopt(solid.follow.late(v), true);
                solid.look();
            }
            if (clientEffects != null) clientEffects.accept(this);
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        seats.sweep();
        Player gun = seats.remote(Seats.GUNNER);
        if (getControllingPassenger() == null) {
            in.throttle = in.turn = in.climb = 0; in.engineOn = false; in.brake = st.sink == 0; vis[GUNFIRE] = 0;
            if (gun != null) restTicks = 0;
            restTicks = gun != null ? 0 : st.vel.len() < 0.03 && st.engine == 0 && st.sink == 0 ? restTicks + 1 : 0;
            if (restTicks < 60 || tickCount % 10 == 0) simulate();
        }
        if (st.crash < crashSeen) crashSeen = st.crash;
        damage += Math.min(2, st.crash - crashSeen);
        crashSeen = st.crash;
        weapons(sl);
        if (damage >= 1 || st.sink > 0) sink(sl);
        fillVis();
        for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]);
    }

    public void simulate() {
        if (solid().fuel.empty()) { in.engineOn = false; in.throttle = 0; }
        st.pos = new V3(getX(), getY(), getZ());
        for (int i = 0; i < 4; i++) EkranoModel.step(st, in, 0.0125, this);
        if (!st.finite()) { st.vel = V3.ZERO; st.pitch = st.roll = st.pitchRate = st.rollRate = st.yawRate = 0; st.pos = new V3(getX(), getY(), getZ()); }
        applyToEntity();
    }

    public void applyToEntity() {
        setPos(st.pos.x, st.pos.y, st.pos.z);
        double k = EkranoModel.worldScale(st.vel.len()) / 20;
        setDeltaMovement(st.vel.x * k, st.vel.y / 20, st.vel.z * k);
        setYRot(st.q.mcYaw());
        setXRot(st.q.mcPitch());
    }

    @Override public void remove(RemovalReason why) { ALL.remove(this); super.remove(why); }

    /** Fire along the hull, a list to starboard, the stern goes first; then the sea closes over it. */
    private void sink(ServerLevel sl) {
        if (dying++ == 0) {
            st.sink = 0.001;
            exitAllowed = true;
            ejectPassengers();
            Strikes.pop(sl, position().add(0, 6, 0));
        }
        st.sink = Math.min(1, st.sink + 1 / 260.0);
        if (dying % 9 == 0) {
            V3 p = EkranoModel.at(st, new V3((random.nextDouble() - 0.5) * 4, 8.5, -28 + random.nextDouble() * 62));
            sl.explode(this, p.x, p.y, p.z, 2.5f, Level.ExplosionInteraction.NONE);
            sl.sendParticles(Fx.FLAME, true, true, p.x, p.y, p.z, 40, 1.5, 0.6, 1.5, 0.08);
        }
        if (dying % 2 == 0) for (int i = 0; i < 4; i++) {
            V3 p = EkranoModel.at(st, new V3(0, 8.6, -20 + i * 14));
            sl.sendParticles(i % 2 == 0 ? Fx.CAMPFIRE_SIGNAL_SMOKE : Fx.LARGE_SMOKE, true, true, p.x, p.y, p.z, 3, 1.2, 0.4, 1.8, 0.03);
        }
        if (dying < 300 && (dying < 70 || !st.landed)) return;
        Strikes.blast(sl, position(), 1, this, null);
        discard();
    }

    // --------------------------------------------------------------- data sync
    /** Whoever is shown it for the first time gets it as it is, not as machines are born: he may sit at its controls already and would fly on with an empty tank. */
    @Override public void tell() { fillVis(); for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]); }
    public void fillVis() {
        float[] v = vis;
        v[QX] = (float) st.q.x; v[QY] = (float) st.q.y; v[QZ] = (float) st.q.z; v[QW] = (float) st.q.w;
        v[ENGINE] = (float) st.engine; v[THROTTLE] = (float) st.throttle; v[BLOW] = (float) st.blow; v[FLAPS] = (float) st.flaps; v[SPRAY] = (float) st.spray; v[WET] = (float) st.wet; v[HEIGHT] = (float) st.height;
        v[AIM] = (float) aim.x; v[AIM + 1] = (float) aim.y; v[AIM + 2] = (float) aim.z; v[SHOTS] = shots; v[LID] = (float) lid; v[SINK] = (float) st.sink; v[DAMAGE] = (float) damage;
        v[MISSILES] = missiles; v[SHELLS] = shells; v[SPEED] = (float) st.speed();
        if (locallyControlled || getControllingPassenger() == null) { v[TURN] = (float) in.turn; v[CLIMB] = (float) in.climb; }
    }

    private void fromServer() {
        damage = entityData.get(SYNC[DAMAGE]); lid = entityData.get(SYNC[LID]); shots = Math.round(entityData.get(SYNC[SHOTS]));
        missiles = Math.round(entityData.get(SYNC[MISSILES])); shells = Math.round(entityData.get(SYNC[SHELLS])); st.sink = entityData.get(SYNC[SINK]);
    }

    /** @param trusted false when the block came from a player's client: ammunition and damage are then ignored. */
    public void adopt(float[] v, boolean trusted) {
        System.arraycopy(v, 0, vis, 0, COUNT);
        st.q = new Quat(v[QX], v[QY], v[QZ], v[QW]).normalize();
        V3 f = st.q.forward(), r = st.q.right();
        st.yaw = Math.atan2(-f.x, -f.z); st.pitch = Math.asin(Math.max(-1, Math.min(1, f.y))); st.roll = Math.asin(Math.max(-1, Math.min(1, r.y / Math.max(0.3, Math.cos(st.pitch)))));
        st.engine = v[ENGINE]; st.throttle = v[THROTTLE]; st.blow = v[BLOW]; st.flaps = v[FLAPS]; st.spray = v[SPRAY]; st.wet = v[WET]; st.height = v[HEIGHT];
        aim = new V3(v[AIM], v[AIM + 1], v[AIM + 2]);
        if (aim.lenSq() < 1e-4) aim = f;
        if (trusted) { shots = Math.round(v[SHOTS]); lid = v[LID]; st.sink = v[SINK]; damage = v[DAMAGE]; missiles = Math.round(v[MISSILES]); shells = Math.round(v[SHELLS]); }
    }

    public float vis(int i, float pt) { return visOld[i] + (vis[i] - visOld[i]) * pt; }

    public Quaternionf renderQuat(float pt) {
        Quat q = Quat.slerp(prevQ, st.q, pt);
        return new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w);
    }

    /** The captain's client owns the position, so ignore the server echo. */
    public void lerpTo(double x, double y, double z, float yr, float xr, int steps) { if (!locallyControlled) setPos(x, y, z); }

    // --------------------------------------------------------------- weapons
    /** Which turret bears on a direction: the front one looks ahead, the rear one astern. */
    public int turret(V3 dir) { return st.q.inv(dir).z < 0 ? 0 : 1; }

    /** Direction the turret can really take. */
    public V3 laid(int n, V3 dir) {
        V3 a = st.q.inv(dir.norm());
        double s = n == 0 ? 1 : -1, y = Math.max(-GUN_YAW, Math.min(GUN_YAW, Math.atan2(-a.x * s, -a.z * s))), e = Math.max(-GUN_DOWN, Math.min(GUN_UP, Math.atan2(a.y, Math.hypot(a.x, a.z))));
        return st.q.rot(new V3(-Math.sin(y) * Math.cos(e) * s, Math.sin(e), -Math.cos(y) * Math.cos(e) * s));
    }
    public V3 muzzle(int n) { return EkranoModel.at(st, TURRET[n]).add(laid(n, aim).mul(2.3)); }

    /** Mouth of a container; they empty from the last to the first, port side first. */
    public V3 container(int i) {
        double a = Math.toRadians(17), z = new double[]{-10, 2.5, 15}[Math.max(0, Math.min(2, i / 2))];
        return EkranoModel.at(st, new V3(i % 2 == 0 ? 1.12 : -1.12, 10.55 + Math.sin(a) * 5.4, z - Math.cos(a) * 5.4));
    }

    public void launch(Entity target, Vec3 at) {
        if (armed || missiles <= 0 || cooldown > 0 || Jam.on(this) || st.sink > 0) return;
        if (target != null && (!target.isAlive() || target == this)) target = null;
        Vec3 p = target != null ? target.position() : at;
        double d = Math.hypot(p.x - getX(), p.z - getZ());
        if (d < MIN_RANGE || d > MAX_RANGE) return;
        prey = target; spot = p; armed = true;
    }

    private void weapons(ServerLevel sl) {
        lid = Math.max(0, Math.min(1, lid + (armed ? 0.075 : -0.2)));
        if (armed && lid >= 1) {
            armed = false;
            missiles--; shots++; lid = 0; cooldown = 14;
            double a = Math.toRadians(17);
            ShellEntity.moskit(sl, this, container(missiles), st.q.rot(new V3(0, Math.sin(a), -Math.cos(a))), st.vel.mul(EkranoModel.worldScale(st.vel.len())), prey, spot);
            prey = null; com.monolith.f35b.net.Din.heard(sl, this, new V3(getX(), getY() + 8, getZ()), MonolithF35B.SND_MOSKIT, 1, 1);
        }
        if (missiles < MAX_MISSILES && st.vel.len() < 1.5 && !armed && Shells.free(this)) { if (++rearm >= 900) { rearm = 0; missiles++; playSound(MonolithF35B.SND_TANK_LOAD, 1f, 0.7f); } } else rearm = 0;
        if (seats.remote(Seats.GUNNER) != null) crewInputs();
        if (gunner() != null && vis[GUNFIRE] > 0.5f && shells > 0 && !Jam.on(this)) {
            int n = turret(aim);
            V3 d = laid(n, aim), side = st.q.right().mul(tickCount % 2 == 0 ? 0.13 : -0.13);
            shells--;
            d = d.add(new V3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).mul(0.005));
            ShellEntity.launch(sl, this, muzzle(n).add(side), d, ShellEntity.CANNON, st.vel.mul(EkranoModel.worldScale(st.vel.len())));
        }
    }

    // ------------------------------------------------------------------ world
    private final double[][] tops = new double[128 * 128][];
    private int stamp = -1;

    /** Surface, 1 for water, and the bottom of a column, remembered for one tick. */
    private double[] column(double x, double z) {
        if (stamp != tickCount) { stamp = tickCount; java.util.Arrays.fill(tops, null); }
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), k = (bx & 127) | (bz & 127) << 7;
        double[] c = tops[k];
        if (c != null && c[3] == bx && c[4] == bz) return c;
        Level l = level();
        int y = l.hasChunk(bx >> 4, bz >> 4) ? l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) : (int) Math.round(getY() - EkranoModel.CG - Math.max(0, st.height));
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(bx, y - 1, bz);
        boolean wet = l.getFluidState(p).is(FluidTags.WATER) || !l.hasChunk(bx >> 4, bz >> 4) && st.wet >= 0;
        double bottom = y;
        if (wet) { int d = 0; while (d < 14 && l.getBlockState(p).getCollisionShape(l, p).isEmpty()) { p.move(0, -1, 0); d++; } bottom = p.getY() + 1; }
        c = new double[]{wet ? y - 0.11 : y, wet ? 1 : 0, bottom, bx, bz};
        return tops[k] = c;
    }
    @Override public double surface(double x, double z) { return column(x, z)[0]; }
    @Override public boolean water(double x, double z) { return column(x, z)[1] > 0; }
    @Override public double ground(double x, double z) { return column(x, z)[2]; }

    // ------------------------------------------------------------------ damage
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (source.getDirectEntity() instanceof Player p && p.hasInfiniteMaterials() && p.isShiftKeyDown()) { discard(); return true; }
        if (Glass.took(this, source, amount)) return true;                                     // a window had it
        if (amount < 6 || source.getEntity() == this) return false;
        damage += amount / 2600;
        return true;
    }

    private V3 inside(Vec3 p) { V3 a = st.q.inv(new V3(p.x - getX(), p.y - getY(), p.z - getZ())); return new V3(a.x, a.y + EkranoModel.CG, a.z); }

    /** Where a segment meets the hull, as a fraction along it, or -1. */
    public double traceHull(Vec3 from, Vec3 to) {
        V3 a = inside(from), b = inside(to);
        Vec3 p = new Vec3(a.x, a.y, a.z), q = new Vec3(b.x, b.y, b.z);
        double best = -1, len = Math.max(1e-6, q.distanceTo(p));
        for (double[] k : BOX) {
            AABB box = new AABB(k[0], k[1], k[2], k[3], k[4], k[5]);
            if (box.contains(p)) return 0;
            var c = box.clip(p, q);
            if (c.isPresent()) { double t = c.get().distanceTo(p) / len; if (best < 0 || t < best) best = t; }
        }
        return best;
    }

    /** Blocks from a point to the nearest piece of the hull. */
    public double away(Vec3 at) {
        V3 a = inside(at);
        double best = 1e9;
        for (double[] k : BOX) {
            double x = Math.max(0, Math.max(k[0] - a.x, a.x - k[3])), y = Math.max(0, Math.max(k[1] - a.y, a.y - k[4])), z = Math.max(0, Math.max(k[2] - a.z, a.z - k[5]));
            best = Math.min(best, Math.sqrt(x * x + y * y + z * z));
        }
        return best;
    }

    public void shellHit(int k) {
        damage += switch (k) {
            case ShellEntity.MG -> 0.0002; case ShellEntity.CANNON, ShellEntity.FLAK, ShellEntity.DART -> 0.003; case ShellEntity.ROCKET -> 0.035; case ShellEntity.MOSKIT -> 0.35; case ShellEntity.GMLRS, ShellEntity.ATACMS, ShellEntity.WARHEAD, ShellEntity.THERMO -> 0.02;
            default -> 0.10;
        };
        playSound(MonolithF35B.SND_TANK_HIT, k == ShellEntity.MG ? 0.2f : 0.9f, 0.7f);
    }

    /** The first one a segment runs into. */
    static ShellEntity.Hit trace(Level l, Vec3 from, Vec3 to, Entity ignore, ShellEntity.Hit before) {
        double len = Math.max(1e-6, from.distanceTo(to)), best = before == null ? 2 : before.at().distanceTo(from) / len;
        for (LunEntity e : ALL) {
            if (e == ignore || e.level() != l || e.isRemoved() || e.position().distanceToSqr(from) > (len + 60) * (len + 60)) continue;
            double t = e.traceHull(from, to);
            if (t >= 0 && t < best) { best = t; before = new ShellEntity.Hit(from.lerp(to, t), e, 0); }
        }
        return before;
    }

    /** A blast near by, wherever along the hull that is. */
    static void blast(Level l, Vec3 at, double reach, double k) {
        for (LunEntity e : ALL) if (e.level() == l && !e.isRemoved()) { double d = e.away(at); if (d < reach) e.damage += k * (1 - d / reach); }
    }

    // =============================================================== shared physics
    private final Solid solid = new Solid(this);
    @Override public Solid solid() { return solid; }
    @Override public com.monolith.f35b.physics.Rigid rigid() { return st; }
    @Override public com.monolith.f35b.physics.Body.Shape hullShape() { return SHAPE; }
    @Override public boolean own() { return locallyControlled; }
    /** What the server last said of it, taken at once: for the game that sits down at the controls of a machine that has not yet lived a tick here, and would drive it off as all machines are born, nose to the north. */
    public void heard() { float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]); if (v[QX] == 0 && v[QY] == 0 && v[QZ] == 0 && v[QW] == 0) return; adopt(v, true); prevQ = st.q; }
    @Override public void harm(double share) { damage += share * 0.2; }
    @Override public net.minecraft.world.entity.InterpolationHandler getInterpolation() { return solid == null ? null : solid.glide; }
    /** Three hundred and eighty tons: nobody pushes it. */
    private static final com.monolith.f35b.physics.Body.Shape SHAPE;
    static {
        double[][] b = new double[BOX.length][];
        for (int i = 0; i < b.length; i++) { b[i] = BOX[i].clone(); b[i][1] -= EkranoModel.CG; b[i][4] -= EkranoModel.CG; }
        SHAPE = new com.monolith.f35b.physics.Body.Shape(380e3, new V3(1e8, 1e8, 1e8), b, 0, 0, true);
    }
    @Override public boolean flies() { return true; }
}
