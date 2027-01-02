package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.TruckModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.UUID;
import java.util.function.Consumer;

/** M142 HIMARS. The bridge between {@link TruckModel} and the world, and the server side of its fire control. */
public class TruckEntity extends Entity implements MonolithVehicle, Heavy, Seats.Host, Remote {
    private static final Seats.Sync CREW = Seats.ids(TruckEntity.class, 3);
    private final Seats seats = new Seats(this, CREW);
    private static final int[] ROLES = Seats.simple(3, true);
    /** Client: the one who watches here. */
    public Entity viewer;
    public static final int QX = 0, QY = 1, QZ = 2, QW = 3, ENGINE = 4, RPM = 5, STEER = 6, AZ = 7, EL = 8, ROLL = 9, SPEED = 10,
            WHEEL = 11, DOOR = 17, SHOTS = 18, AMMO = 19, KIND = 20, RELOAD = 21, DAMAGE = 22, /* the launcher points at its target */ ALIGNED = 23, /* what lies beside the launcher: rockets, and the big missile */ STOCK = 24, STOCK_BIG = 25, COUNT = 26;
    /** Rockets in a pod: six guided 227 mm, or one ATACMS. */
    public static final int[] POD = {6, 1};
    public static final int GMLRS = 0, ATACMS = 1, MIN_RANGE = 0;
    public static final int[] MAX_RANGE = {2500, 5000};

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] SYNC = new EntityDataAccessor[COUNT];
    static {
        for (int i = 0; i < COUNT; i++) SYNC[i] = SynchedEntityData.defineId(TruckEntity.class, EntityDataSerializers.FLOAT);
    }

    public static Consumer<TruckEntity> clientDrive, clientEffects;

    public final float[] vis = new float[COUNT], visOld = new float[COUNT];
    public final TruckModel.State st = new TruckModel.State();
    public final TruckModel.Input in = new TruckModel.Input();
    public Quat prevQ = Quat.ID;
    public boolean locallyControlled, exitAllowed, hatchWanted;
    /** 0 driver's seat, 1 outside, 2 through the roof sight. Client only. */
    public int eye;
    public double hatch, damage;
    /** Owned by the server: rockets left, pod type, seconds until the next pod is on. */
    public int shots, ammo = 6, kind;
    /** Rockets and big missiles laid in and not in the launcher, see {@link Shells}. */
    public final int[] stock = new int[2];
    public double reload;
    private final java.util.ArrayDeque<int[]> ripple = new java.util.ArrayDeque<>();
    private int gap;

    private UUID boarding;
    private int hatchHold, restTicks;

    public TruckEntity(EntityType<? extends TruckEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
        noPhysics = true;
        vis[QW] = visOld[QW] = 1;
    }

    // ===================================================================== data
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        for (int i = 0; i < COUNT; i++) b.define(SYNC[i], i == QW ? 1f : i == AMMO ? 6f : 0f);
        Seats.define(b, CREW);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) { solid().fuel.set(n.getDoubleOr("tank", 1)); solid().load(n); solid().moored(n.getStringOr("moored", ""));
        damage = n.getDoubleOr("damage", 0);
        kind = n.getIntOr("kind", 0) == 1 ? 1 : 0;
        ammo = n.getIntOr("ammo", POD[kind]); stock[0] = n.getIntOr("stock0", 0); stock[1] = n.getIntOr("stock1", 0);
        st.q = new Quat(n.getDoubleOr("qx", 0), n.getDoubleOr("qy", 0), n.getDoubleOr("qz", 0), n.getDoubleOr("qw", 1)).normalize();
        st.pos = new V3(getX(), getY(), getZ());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) { o.putDouble("tank", solid().fuel.left()); solid().save(o); o.putString("moored", solid().moored());
        o.putDouble("damage", damage);
        o.putInt("kind", kind);
        o.putInt("ammo", ammo); o.putInt("stock0", stock[0]); o.putInt("stock1", stock[1]);
        o.putDouble("qx", st.q.x); o.putDouble("qy", st.q.y); o.putDouble("qz", st.q.z); o.putDouble("qw", st.q.w);
    }

    // ================================================================ behaviour
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean canAddPassenger(Entity p) { return getPassengers().size() < seats.count(); }

    // ===================================================================== crew
    @Override public Seats seats() { return seats; }
    /** Driver, the launcher's operator, and the section chief between them. */
    @Override public int[] roles() { return ROLES; }
    @Override public V3 place(int seat) { return seat > 0 ? at(MATES[Math.min(seat, MATES.length) - 1]) : at(new V3(-0.72, 2.34, -2.16)); }
    @Override public String seatName(int seat) { return seat == 0 ? "wheel" : seat == 1 ? "operator" : "passenger"; }
    @Override public boolean busy() { return st.vel.len() > 4; }
    @Override public void stepOut(Player p) { if (seats.roleOf(p) != Seats.DRIVER && mayLeave(p)) p.stopRiding(); }
    @Override protected void addPassenger(Entity p) { super.addPassenger(p); seats.board(p); }
    private int lastSeat;
    @Override protected void removePassenger(Entity p) { lastSeat = seats.of(p); seats.left(p); super.removePassenger(p); }
    /** The operator's target, wherever the hull is moved from: the launcher turns to it and comes up. */
    public void crewInputs() {
        V3 s = seats.aim(Seats.GUN);
        in.target = seats.held(Seats.GUN, Seats.LIVE) && seats.held(Seats.GUN, Seats.SECOND) && !Jam.on(this) ? new V3(s.x - getX(), 0, s.z - getZ()) : null;
    }
    @Override public boolean dismountsUnderwater() { return false; }
    @Override public boolean mayLeave() { return exitAllowed; }
    @Override public boolean mayLeave(Entity who) { return who == seats.at(Seats.DRIVER) ? exitAllowed : st.vel.len() < 4; }
    /** Only the driver moves it. */
    @Override public LivingEntity getControllingPassenger() { return seats.at(Seats.DRIVER) instanceof LivingEntity le ? le : null; }
    public boolean isFlyingVehicle() { return true; }

    protected AABB makeBoundingBox(Vec3 at) {
        return new AABB(at.x - 2.7, at.y - TruckModel.CG, at.z - 2.7, at.x + 2.7, at.y + 1.7, at.z + 2.7);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (Shells.load(this, player, hand)) return InteractionResult.SUCCESS;
        if (player.isSecondaryUseActive() || player.getVehicle() == this || seats.full()) return InteractionResult.PASS;
        if (!getPassengers().isEmpty() || Seats.peek(this, player) > 0) { if (!level().isClientSide()) player.startRiding(this); return InteractionResult.SUCCESS; }
        if (!level().isClientSide()) boarding = player.getUUID();
        return InteractionResult.SUCCESS;
    }

    private void boarding() {
        if (boarding != null) {
            Player p = level().getPlayerByUUID(boarding);
            if (p == null || p.isPassenger() || p.distanceToSqr(this) > 100) boarding = null;
            else if (hatch > 0.92) {
                boarding = null;
                exitAllowed = false;
                hatchHold = 0;
                p.startRiding(this);
            }
        }
        if (hatchHold > 0) hatchHold--;
        hatchWanted = boarding != null || hatchHold > 0;
    }

    public void letOut(Player p, boolean force) {
        if (!hasPassenger(p)) return;
        if (seats.at(Seats.DRIVER) != p) { if (force || mayLeave(p)) p.stopRiding(); return; }
        if (!force && st.vel.len() > 1.5) return;
        exitAllowed = true;
        hatchHold = 40;
        p.stopRiding();
    }

    /** Eyes of the two who ride along. */
    public static final V3[] MATES = {new V3(0.72, 2.34, -2.16), new V3(0, 2.34, -2.10)};

    public V3 eyeAt() {
        return eye == 1 ? st.pos.add(new V3(0, 3.4, 0)) : at(eye == 2 ? new V3(0.42, 3.25, -2.3) : new V3(-0.72, 2.34, -2.16));
    }

    /** Point in metres above the ground / behind the centre, on the hull, in the world. */
    public V3 at(V3 p) { return st.pos.add(st.q.rot(new V3(p.x, p.y - TruckModel.CG, p.z))); }

    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        if (!hasPassenger(p)) return;
        int i = seats.of(p);
        boolean me = level().isClientSide() && p == viewer;
        V3 w = i > 0 ? (me && eye != 0 ? eyeAt() : at(MATES[Math.min(i, MATES.length) - 1])) : level().isClientSide() && viewer != null && !me ? at(new V3(-0.72, 2.34, -2.16)) : eyeAt();
        move.accept(p, w.x, w.y - p.getEyeHeight(), w.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity p) {
        V3 side = st.q.right().mul(lastSeat > 0 ? 2.2 : -2.2), nose = st.q.forward().mul(2.4);                    // everybody out of his own door
        double x = getX() + side.x + nose.x, z = getZ() + side.z + nose.z;
        return new Vec3(x, surface(x, z), z);
    }

    // ===================================================================== tick
    @Override
    public void tick() {
        prevQ = st.q;
        super.tick();
        solid.tick();
        System.arraycopy(vis, 0, visOld, 0, COUNT);
        hatch = Math.max(0, Math.min(1, hatch + (hatchWanted ? 0.07 : -0.07)));

        if (level().isClientSide()) {
            if (locallyControlled && clientDrive != null) {
                clientDrive.accept(this);
                fromServer();
                fillVis();
            } else {
                float[] v = new float[COUNT];
                for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]);
                adopt(solid.follow.late(v), true);
                solid.look();
            }
            if (clientEffects != null) clientEffects.accept(this);
        } else {
            seats.sweep();
            Player op = seats.remote(Seats.GUNNER);
            if (getControllingPassenger() == null) {
                boarding();
                in.drive = in.turn = 0; in.brake = true; in.engineOn = op != null && st.engine > 0.5; in.target = null;
                if (op != null) { mission = null; crewInputs(); }               // nobody at the wheel: the launcher is the operator's, the truck stands; a man at the desk outranks the tablet
                else if (mission != null) remoteWork((ServerLevel) level());
                // a parked tank on solid ground costs nothing
                restTicks = op == null && mission == null && st.vel.len() < 0.02 && st.omega.len() < 0.01 && st.el < 0.001 ? restTicks + 1 : 0;
                if (solid().adrift()) { st.vel = V3.ZERO; st.omega = V3.ZERO; } else if (restTicks < 30 || solid().riding() || tickCount % 20 == 0) simulate();
            }
            else mission = null;                                             // somebody has taken the wheel
            fireControl();
            crush();
            fillVis();
            for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]);
            if (damage >= 1) explode();
        }
    }

    public void simulate() {
        if (solid.lashed()) return;                                       // somebody else's problem, see LashEntity
        st.pos = new V3(getX(), getY(), getZ());
        st.ready = com.monolith.f35b.physics.Ahead.road(level(), getX(), getZ(), st.vel.x, st.vel.z, st.ready);
        columns.begin(st, getY() + 1.1);
        Solid g = solid.begin(this::groundAt);
        if (solid.stalled()) { in.engineOn = false; in.drive = in.turn = 0; }                    // water in the engine
        in.free = solid.roped() && !isVehicle();                             // on a rope, out of gear
        if (in.free) in.brake = false;
        for (int i = 0; i < 4; i++) { TruckModel.step(st, in, 0.0125, g); solid.step(0.0125, i); }
        if (!st.finite()) { st.vel = V3.ZERO; st.omega = V3.ZERO; st.q = Quat.ID; st.pos = new V3(getX(), getY(), getZ()); }
        applyToEntity();
    }

    public void applyToEntity() {
        setPos(st.pos.x, st.pos.y, st.pos.z);
        setDeltaMovement(st.vel.x / 20, st.vel.y / 20, st.vel.z / 20);
        setYRot(st.q.mcYaw());
        setXRot(st.q.mcPitch());
    }

    // --------------------------------------------------------------- data sync
    /** Whoever is shown it for the first time gets it as it is, not as machines are born: he may sit at its controls already and would fly on with an empty tank. */
    @Override public void tell() { fillVis(); for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]); }
    public void fillVis() {
        float[] v = vis;
        v[QX] = (float) st.q.x; v[QY] = (float) st.q.y; v[QZ] = (float) st.q.z; v[QW] = (float) st.q.w;
        v[ENGINE] = (float) st.engine; v[RPM] = (float) st.rpm; v[STEER] = (float) st.steer; v[AZ] = (float) st.az; v[EL] = (float) st.el;
        v[ROLL] = (float) st.roll; v[SPEED] = (float) st.forwardSpeed(); v[DOOR] = (float) hatch;
        for (int i = 0; i < 6; i++) v[WHEEL + i] = (float) st.wheel[i];
        v[ALIGNED] = st.aligned ? 1 : 0;
        v[SHOTS] = shots; v[AMMO] = ammo; v[STOCK] = stock[0]; v[STOCK_BIG] = stock[1]; v[KIND] = kind; v[RELOAD] = (float) reload; v[DAMAGE] = (float) damage;
    }

    private void fromServer() {
        shots = Math.round(entityData.get(SYNC[SHOTS])); ammo = Math.round(entityData.get(SYNC[AMMO])); kind = Math.round(entityData.get(SYNC[KIND])); stock[0] = Math.round(entityData.get(SYNC[STOCK])); stock[1] = Math.round(entityData.get(SYNC[STOCK_BIG]));
        reload = entityData.get(SYNC[RELOAD]); damage = entityData.get(SYNC[DAMAGE]);
    }

    /** @param trusted false when the block came from a player's client: ammunition and damage are then ignored. */
    public void adopt(float[] v, boolean trusted) {
        System.arraycopy(v, 0, vis, 0, COUNT);
        st.q = new Quat(v[QX], v[QY], v[QZ], v[QW]).normalize();
        st.engine = v[ENGINE]; st.rpm = v[RPM]; st.steer = v[STEER]; st.az = v[AZ]; st.el = v[EL]; st.roll = v[ROLL];
        for (int i = 0; i < 6; i++) st.wheel[i] = v[WHEEL + i];
        hatch = v[DOOR]; st.aligned = v[ALIGNED] > 0.5f;                  // only the side that moves it works this out
        if (trusted) { shots = Math.round(v[SHOTS]); ammo = Math.round(v[AMMO]); kind = Math.round(v[KIND]); stock[0] = Math.round(v[STOCK]); stock[1] = Math.round(v[STOCK_BIG]); reload = v[RELOAD]; damage = v[DAMAGE]; }
    }

    public float vis(int i, float pt) {
        float d = vis[i] - visOld[i];
        if (i == AZ) { if (d > Math.PI) d -= (float) (2 * Math.PI); else if (d < -Math.PI) d += (float) (2 * Math.PI); }
        return visOld[i] + d * pt;
    }

    // ------------------------------------------------------------ fire control
    /** Seconds from launch to impact: up, over and down again. */
    public static double flightTime(double range, int kind) { return (kind == ATACMS ? 4.5 : 3.0) + range / (kind == ATACMS ? 210 : 170); }

    /** Orders from the operator. Every loaded rocket gets the next target in the list, round and round, up to {@code rounds}. */
    public void order(int[] xz, int rounds) {
        if (Jam.on(this) || !ripple.isEmpty() || xz.length < 2 || st.el < 0.8 || st.vel.len() > 0.5) return;
        for (int i = 0; i < Math.min(rounds, ammo); i++) {
            int k = i % (xz.length / 2);
            double d = Math.hypot(xz[k * 2] + 0.5 - getX(), xz[k * 2 + 1] + 0.5 - getZ());
            if (d >= MIN_RANGE && d <= MAX_RANGE[kind]) ripple.add(new int[]{xz[k * 2], xz[k * 2 + 1], i / (xz.length / 2)});
        }
        gap = 0;
    }

    // ------------------------------------------------------------ from a pocket computer
    private Remote.Mission mission;
    @Override public boolean remote() { return true; }
    @Override public Remote.Mission mission() { return mission; }
    @Override public void mission(Remote.Mission m) { mission = m; if (m == null) ripple.clear(); }
    @Override public int remoteMin() { return MIN_RANGE; }
    @Override public int remoteMax() { return MAX_RANGE[kind]; }
    @Override public int remoteRounds() { return ammo; }
    @Override public double remoteReload() { return reload; }
    @Override public float remoteProgress() { return (float) Math.min(1, st.el / 0.8); }
    @Override public double remoteFlight(double d) { return flightTime(d, kind); }
    private void remoteWork(ServerLevel sl) {
        Remote.awake(this); in.engineOn = true; mission.ticks++;
        double mx = mission.x + 0.5 - getX(), mz = mission.z + 0.5 - getZ();
        if (Math.hypot(mx, mz) < 2) { V3 pd = TruckModel.podDir(st); mx = pd.x; mz = pd.z; if (Math.hypot(mx, mz) < 0.05) { pd = st.q.rot(new V3(0, 0, -1)); mx = pd.x; mz = pd.z; } }       // its own place: there is no bearing, the pod goes up where it points
        in.target = new V3(mx, 0, mz).norm();
        if (mission.fired) { if (ripple.isEmpty() && mission.ticks > 60) mission = null; return; }
        if (Jam.on(this)) { com.monolith.f35b.os.Guns.failed(sl, this, mission, "Помехи: установка не слышит планшет", "Jamming: the launcher does not hear the tablet"); mission = null; return; }
        if (mission.ticks > 1200) { com.monolith.f35b.os.Guns.failed(sl, this, mission, "Установка не смогла навестись", "The launcher could not take aim"); mission = null; return; }
        if (!st.aligned || reload > 0 || ammo <= 0) return;
        order(new int[]{mission.x, mission.z}, mission.rounds); if (ripple.isEmpty()) { mission = null; return; }
        mission.fired = true; mission.ticks = 0; com.monolith.f35b.os.Guns.away(sl, this, mission);
    }

    public void swapPod(int to) {
        if (to < 0 || to > 1 || to == kind || !ripple.isEmpty()) return;
        boolean free = Shells.free(this);
        if (!free && stock[to] < 1) { for (Entity p : getPassengers()) if (p instanceof Player q) q.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.monolith_f35b.round_none", com.monolith.f35b.ammo.Rounds.of("himars", to == GMLRS ? "shot" : "big").name()), true); return; }
        if (!free) stock[kind] += ammo;                                 // the pod that comes off goes on lying there
        kind = to;
        ammo = 0;
        reload = 8;
    }

    private void fireControl() {
        ServerLevel sl = (ServerLevel) level();
        if (ammo == 0 && ripple.isEmpty() && reload <= 0 && (stock[kind] > 0 || Shells.free(this))) reload = 15;
        if (reload > 0 && st.vel.len() < 0.5) {                  // a fresh pod goes on while the truck stands still
            reload = Math.max(0, reload - 0.05);
            if (reload == 0) { if (Shells.free(this)) ammo = POD[kind]; else { ammo = Math.min(POD[kind], stock[kind]); stock[kind] -= ammo; } playSound(MonolithF35B.SND_TANK_LOAD, 1f, 0.8f); }
        }
        if (Jam.on(this)) return;
        if (ripple.isEmpty() || --gap > 0) return;
        if (st.el < 0.8) { ripple.clear(); return; }
        int[] t = ripple.poll();
        int tube = POD[kind] - ammo;
        ammo--;
        shots++;
        gap = 13;
        double x = t[0] + 0.5, z = t[1] + 0.5;
        if (t[2] > 0) { x += random.nextGaussian() * 3.2; z += random.nextGaussian() * 3.2; }
        V3 m = tubeMouth(tube);
        ShellEntity.launch(sl, this, m, TruckModel.podDir(st), kind == ATACMS ? ShellEntity.ATACMS : ShellEntity.GMLRS, V3.ZERO);
        Strikes.schedule(sl, this, x, z, kind, flightTime(Math.hypot(x - getX(), z - getZ()), kind));
    }

    public V3 tubeMouth(int tube) {
        return kind == ATACMS ? TruckModel.onPod(st, 0, TruckModel.POD_Y, -1.1)
                : TruckModel.onPod(st, (tube % 3 - 1) * 0.385, TruckModel.POD_Y + (0.5 - tube / 3) * 0.385, -1.1);
    }

    public Quaternionf renderQuat(float pt) {
        Quat q = Quat.slerp(prevQ, st.q, pt);
        return new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w);
    }

    /** The driver's client owns the position, so ignore the server echo. */
    public void lerpTo(double x, double y, double z, float yr, float xr, int steps) {
        if (!locallyControlled) setPos(x, y, z);
    }

    // ------------------------------------------------------------------ world
    private final Columns columns = new Columns();

    /** Ground height with a per-tick memory: the suspension asks for the same few columns hundreds of times. */
    private double groundAt(double x, double z) { return columns.at(level(), x, z, this::stand); }
    private double stand(BlockPos.MutableBlockPos p, BlockState s) { return s.isAir() || crushable(p, s) ? Double.NaN : Columns.shape(level(), p, s); }

    private double surface(double x, double z) {
        double deck = solid().deck(x, z);
        if (deck == deck) return deck;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), from = (int) Math.floor(getY() + 1.1);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = from; y >= from - 12; y--) { double t = stand(p.set(bx, y, bz), level().getBlockState(p)); if (t == t) return t; }
        return from - 13;
    }

    /** Fences, leaves and living trees give way; built walls do not. */
    private boolean crushable(BlockPos p, BlockState s) {
        if (s.is(com.monolith.f35b.block.Army.CRUSH) || s.is(BlockTags.LEAVES) || s.is(BlockTags.FENCES) || s.is(BlockTags.FENCE_GATES)) return true;
        if (!s.is(BlockTags.LOGS)) return false;
        BlockPos.MutableBlockPos u = new BlockPos.MutableBlockPos();
        for (int i = 1; i < 12; i++) {
            BlockState a = level().getBlockState(u.set(p.getX(), p.getY() + i, p.getZ()));
            if (a.is(BlockTags.LEAVES)) return true;
            if (!a.is(BlockTags.LOGS)) return false;
        }
        return false;
    }

    private void crush() {
        double v = st.vel.len();
        if (v < 0.8 || !(level() instanceof ServerLevel sl)) return;
        V3 f = st.q.forward(), r = st.q.right();
        boolean grief = sl.getGameRules().get(GameRules.MOB_GRIEFING);
        double dir = st.vel.dot(f) >= 0 ? 1 : -1;
        if (grief) for (double a = -1.2; a <= 1.21; a += 0.6) for (double d = 2.4; d <= 3.7; d += 0.6) for (int y = 0; y < 3; y++) {
            BlockPos p = BlockPos.containing(getX() + f.x * d * dir + r.x * a, getY() - 0.6 + y, getZ() + f.z * d * dir + r.z * a);
            BlockState s = sl.getBlockState(p);
            if (s.is(BlockTags.LOGS) && crushable(p, s) && Timber.fell(sl, p, f.mul(dir), v, getControllingPassenger() instanceof Player q ? q : null, null)) continue;          // a living tree goes over as a whole
            if (!s.isAir() && crushable(p, s)) sl.destroyBlock(p, false, this);
        }
        if (v > 2) for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.5, 0.3, 1.5), e -> e.getVehicle() != this && Matter.struck(this, e))) {
            V3 d = st.q.inv(new V3(e.getX() - getX(), 0, e.getZ() - getZ()));
            if (Math.abs(d.x) < 2.1 && Math.abs(d.z) < 4.8)
                e.hurtServer(sl, Strikes.wheels(sl, this, getControllingPassenger()), (float) (v * 4));
        }
    }

    private void explode() {
        if (level() instanceof ServerLevel sl) sl.explode(this, getX(), getY(), getZ(), 5f, Level.ExplosionInteraction.TNT);
        exitAllowed = true;
        ejectPassengers();
        Breakup.of(this);
        discard();
    }

    // ------------------------------------------------------------------ damage
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (source.getDirectEntity() instanceof Player p && p.hasInfiniteMaterials() && p.isShiftKeyDown()) { discard(); return true; }
        if (Glass.took(this, source, amount)) return true;                                     // a window had it
        if (amount < 4) return false;
        damage += amount / 300;
        return true;
    }

    /** Where a segment meets the truck, as a fraction along it, or -1. */
    public double traceHull(Vec3 from, Vec3 to) {
        V3 a = st.q.inv(new V3(from.x - getX(), from.y - getY(), from.z - getZ())), b = st.q.inv(new V3(to.x - getX(), to.y - getY(), to.z - getZ()));
        AABB box = new AABB(-1.22, -0.9, -3.6, 1.22, 1.45, 3.5);
        Vec3 p = new Vec3(a.x, a.y, a.z), q = new Vec3(b.x, b.y, b.z);
        if (box.contains(p)) return 0;
        var c = box.clip(p, q);
        return c.isEmpty() ? -1 : c.get().distanceTo(p) / Math.max(1e-6, q.distanceTo(p));
    }

    public void shellHit(int type) {
        damage += type == ShellEntity.DART || type == ShellEntity.FLAK ? 0.08 : type > 5 ? 2 : new double[]{0.8, 1.0, 0.012, 0.08, 0.6, 1.0}[type];
        playSound(MonolithF35B.SND_TANK_HIT, type == ShellEntity.MG ? 0.2f : 0.8f, 1.2f);
    }

    // =============================================================== shared physics
    private final Solid solid = new Solid(this);
    @Override public Solid solid() { return solid; }
    @Override public com.monolith.f35b.physics.Rigid rigid() { return st; }
    @Override public com.monolith.f35b.physics.Body.Shape hullShape() { return com.monolith.f35b.physics.Shapes.truck(); }
    @Override public boolean own() { return locallyControlled; }
    /** What the server last said of it, taken at once: for the game that sits down at the controls of a machine that has not yet lived a tick here, and would drive it off as all machines are born, nose to the north. */
    public void heard() { float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]); if (v[QX] == 0 && v[QY] == 0 && v[QZ] == 0 && v[QW] == 0) return; adopt(v, true); prevQ = st.q; }
    @Override public void harm(double share) { damage += share; }
    @Override public net.minecraft.world.entity.InterpolationHandler getInterpolation() { return solid == null ? null : solid.glide; }
    @Override public float[] frozen() { float[] v = vis.clone(); v[ENGINE] = 0; return v; }
    @Override public void thaw(float[] v, Quat before, Quat now) { if (v.length == COUNT) { adopt(v, true); System.arraycopy(vis, 0, visOld, 0, COUNT); } prevQ = before; st.q = now; }
}
