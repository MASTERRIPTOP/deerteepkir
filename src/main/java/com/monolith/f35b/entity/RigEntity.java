package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rig;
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

/** Topol, Pantsir or TOS-1A, depending on its {@link Rig.Spec}: the bridge between the physics and the world, and the server side of the weapons. */
public class RigEntity extends Entity implements MonolithVehicle, Heavy, MapFire, Seats.Host, Remote {
    public static final int QX = 0, QY = 1, QZ = 2, QW = 3, ENGINE = 4, RPM = 5, STEER = 6, AZ = 7, EL = 8, ROLL_L = 9, ROLL_R = 10, SPEED = 11,
            JACK = 12, LID = 13, DOOR = 14, TRIGGER = 15, SHOTS = 16, AMMO = 17, BELT = 18, RELOAD = 19, DAMAGE = 20, WHEEL = 21, /* the launcher looks where it was told */ ALIGNED = 37, /* what waits to be loaded: rockets, belt rounds */ STOCK = 38, CANS = 39, COUNT = 40;
    /** A launcher may be told to hit the ground it stands on: whoever orders that knows what he does, and the pocket computer warns him. */
    public static final int MIN_RANGE = 0, MAX_RANGE = 12000, BELT_FULL = 1400;
    /** Orders a crew can give, see {@code ModNetwork.RigOrder}. */
    public static final int LAUNCH = 0, MISSILE = 1, RELOAD_NOW = 2, DUTY = 3;
    /** How far the S-400 sees, and the ground the Iron Dome covers. */
    public static final int FAR_RANGE = 640, COVER = 64;

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] SYNC = new EntityDataAccessor[COUNT];
    static {
        for (int i = 0; i < COUNT; i++) SYNC[i] = SynchedEntityData.defineId(RigEntity.class, EntityDataSerializers.FLOAT);
    }

    private static final Seats.Sync CREW = Seats.ids(RigEntity.class, 6);
    private final Seats seats = new Seats(this, CREW);
    private int[] roles;
    /** Client: the one who watches here. */
    public Entity viewer;

    public static Consumer<RigEntity> clientDrive, clientEffects;

    public final float[] vis = new float[COUNT], visOld = new float[COUNT];
    public final Rig.State st = new Rig.State();
    public final Rig.Input in = new Rig.Input();
    public Quat prevQ = Quat.ID;
    public boolean locallyControlled, exitAllowed, hatchWanted;
    /** On rails: somebody else says where it stands and how far its launcher is up, and the ground under it is not asked. See the trailer. */
    public boolean rails;
    /** 0 driver's seat, 1 outside, 2 through the roof sight. Client only. */
    public int eye;
    /** How far the outside camera has to climb so that looking up does not push it into the ground. Client only. */
    public double lift;
    public double hatch, damage;
    /** Owned by the server: rockets left, cannon rounds left, seconds until the next load is on. */
    public int shots, ammo, belt = BELT_FULL;
    /** Rockets and belt rounds laid in and not on the rails yet, see {@link Shells}. */
    public int stock, cans;
    /** How many rockets may wait for their turn: another load, but none for the one that carries a single big one. */
    public int reserve() { return spec.kin == Rig.TOPOL ? 0 : spec.rounds; }
    public double reload;
    public final Rig.Spec spec;
    private int gap;
    /** Jammers: whose crew it was, and on the client how far the mast is out. */
    public String mine = "";
    public float mast, mastOld;
    private DroneEntity hunted;
    /** Iron Dome: rockets that already have an interceptor on the way, and until when. */
    private final java.util.Map<Integer, Integer> taken = new java.util.HashMap<>();

    private UUID boarding;
    private int hatchHold, restTicks;

    public RigEntity(EntityType<? extends RigEntity> type, Level level, Rig.Spec spec) {
        super(type, level);
        this.spec = spec;
        ammo = spec.rounds;
        belt = full();
        blocksBuilding = true;
        noPhysics = true;
        vis[QW] = visOld[QW] = 1;
    }

    /** Rounds in a full belt. The Iron Dome has no gun and keeps something else there: intercepts times two, plus one while it is on duty. */
    public int full() { return spec.jam ? 0 : spec.guards ? spec.muzzles == null ? 1 : spec.belt * 2 + 1 : spec.belt; }
    /** Rounds left in the belts; machines that guard keep their switch in the lowest bit. */
    public int rounds() { return spec.guards ? belt / 2 : belt; }
    public boolean duty() { return spec.guards && belt % 2 == 1; }
    public int caught() { return spec.jam ? belt / 4 : belt / 2; }
    /** The jammers use the same number: radiating, sparing its own side, and four for every drone brought down. */
    public boolean emitting() { return spec.jam && (belt & 1) == 1; }
    public boolean picky() { return spec.jam && (belt & 2) == 2; }
    /** Krasukha's beam needs the truck to stand. */
    public boolean radiates() { return emitting() && (spec.cone < -1 || st.vel.len() < 1); }
    public String side() { String s = Sides.of(getControllingPassenger()); return s != null ? s : mine.isEmpty() ? null : mine; }
    public Vec3 horn() { V3 h = Rig.onMount(spec, st, new V3(0, spec.hingeY + 0.2, spec.hingeZ - (spec.cone < -1 ? 0 : 0.9))); return new Vec3(h.x, h.y + (spec.cone < -1 ? 2.4 : 0), h.z); }

    private void radiate(ServerLevel sl) {
        if (!emitting()) { hunted = null; return; }
        if (tickCount % 40 == 0) sl.getChunkSource().addTicketWithRadius(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(blockPosition()), 3);   // goes on working when everybody is away
        if (!radiates() || Jam.on(this)) return;
        if (tickCount % 5 == 0) hunted = Jammer.nearest(sl, this, spec.reach, side(), picky());
        V3 d = Rig.dir(spec, st);
        belt += 4 * Jammer.emit(sl, this, horn(), spec.reach, spec.cone < -1 ? null : new Vec3(d.x, d.y, d.z), spec.cone, spec.cone < -1 ? 1.8 : 1, side(), picky());
        if (tickCount % 20 == 0) sl.playSound(null, getX(), getY() + 1, getZ(), MonolithF35B.SND_EW, net.minecraft.sounds.SoundSource.NEUTRAL, 0.35f, spec.cone < -1 ? 0.9f : 0.7f);
    }

    // ===================================================================== data
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        for (int i = 0; i < COUNT; i++) b.define(SYNC[i], i == QW ? 1f : i == BELT ? BELT_FULL : 0f);
        Seats.define(b, CREW);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) { solid().fuel.set(n.getDoubleOr("tank", 1)); solid().load(n); solid().moored(n.getStringOr("moored", ""));
        damage = n.getDoubleOr("damage", 0);
        ammo = Math.min(spec.rounds, n.getIntOr("ammo", spec.rounds));
        belt = n.getIntOr("belt", full()); stock = n.getIntOr("stock", 0); cans = n.getIntOr("cans", 0);
        mine = n.getStringOr("mine", "");
        st.az = n.getDoubleOr("az", 0);
        st.el = spec.erects ? 0 : n.getDoubleOr("el", 0);
        st.q = new Quat(n.getDoubleOr("qx", 0), n.getDoubleOr("qy", 0), n.getDoubleOr("qz", 0), n.getDoubleOr("qw", 1)).normalize();
        st.pos = new V3(getX(), getY(), getZ());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) { o.putDouble("tank", solid().fuel.left()); solid().save(o); o.putString("moored", solid().moored());
        o.putDouble("damage", damage);
        o.putInt("belt", belt); o.putInt("stock", stock); o.putInt("cans", cans);
        o.putString("mine", mine);
        o.putDouble("az", st.az); o.putDouble("el", st.el);
        o.putInt("ammo", ammo);
        o.putDouble("qx", st.q.x); o.putDouble("qy", st.q.y); o.putDouble("qz", st.q.z); o.putDouble("qw", st.q.w);
    }

    // ================================================================ behaviour
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean shouldBeSaved() { return !rails && super.shouldBeSaved(); }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean canAddPassenger(Entity p) { return getPassengers().size() < seats.count(); }

    // ===================================================================== crew
    @Override public Seats seats() { return seats; }
    /** The driver, the operator of whatever stands on the back, and the rest of the cab. */
    @Override public int[] roles() { if (roles == null) roles = Seats.simple(Math.min(6, 1 + spec.mates.length), true); return roles; }
    @Override public V3 place(int seat) { return seat > 0 && spec.mates.length > 0 ? at(spec.mates[Math.min(seat, spec.mates.length) - 1]) : Rig.world(spec, st, spec.tracked && !spec.hatch ? Rig.tableLocal(spec, st, spec.cab) : spec.cab); }
    @Override public String seatName(int seat) { return seat == 0 ? "wheel" : seat == 1 ? "operator" : "passenger"; }
    @Override public boolean busy() { return st.vel.len() > 4; }
    @Override public void stepOut(Player p) { if (seats.roleOf(p) != Seats.DRIVER && mayLeave(p)) p.stopRiding(); }
    @Override protected void addPassenger(Entity p) { super.addPassenger(p); seats.board(p); }
    private int lastSeat;
    @Override protected void removePassenger(Entity p) { lastSeat = seats.of(p); seats.left(p); super.removePassenger(p); }
    /** Whoever works the launcher. */
    public LivingEntity gunner() { return seats.acts(Seats.GUNNER) instanceof LivingEntity le ? le : getControllingPassenger(); }
    /** The operator's hands, wherever the hull is moved from: where the launcher looks, whether it is up, the trigger. */
    public void crewInputs() {
        boolean live = seats.held(Seats.GUN, Seats.LIVE) && !Jam.on(this);
        in.aim = live ? seats.dir(Seats.GUN) : null;
        in.raise = live && seats.held(Seats.GUN, Seats.THIRD);
        vis[TRIGGER] = live && seats.held(Seats.GUN, Seats.FIRE) ? 1 : 0;
    }
    @Override public boolean dismountsUnderwater() { return false; }
    @Override public boolean mayLeave() { return exitAllowed; }
    @Override public boolean mayLeave(Entity who) { return who == seats.at(Seats.DRIVER) ? exitAllowed : st.vel.len() < 4; }
    /** Only the driver moves it. */
    @Override public LivingEntity getControllingPassenger() { return seats.at(Seats.DRIVER) instanceof LivingEntity le ? le : null; }
    public boolean isFlyingVehicle() { return true; }

    /** Boxes cannot turn, and this one is asked for before the constructor has run. The far ends are handled by {@link #traceHull}. */
    protected AABB makeBoundingBox(Vec3 at) {
        double r = spec == null ? 2.5 : Math.min(4, spec.front * 0.62), cg = spec == null ? 1 : spec.cg, h = spec == null ? 2 : spec.top - spec.cg;
        return new AABB(at.x - r, at.y - cg, at.z - r, at.x + r, at.y + h, at.z + r);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!spec.jam && Shells.load(this, player, hand)) return InteractionResult.SUCCESS;
        if (player.isSecondaryUseActive() || player.getVehicle() == this || seats.full()) return InteractionResult.PASS;
        if (!getPassengers().isEmpty() || Seats.peek(this, player) > 0) { if (!level().isClientSide()) player.startRiding(this); return InteractionResult.SUCCESS; }
        if (!level().isClientSide()) boarding = player.getUUID();
        return InteractionResult.SUCCESS;
    }

    private void boarding() {
        if (boarding != null) {
            Player p = level().getPlayerByUUID(boarding);
            if (p == null || p.isPassenger() || p.distanceToSqr(this) > 20 * 20) boarding = null;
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

    public V3 eyeAt() {
        if (eye == 1) return st.pos.add(new V3(0, spec.over.y - spec.cg + lift, 0)).add(st.q.rot(new V3(spec.over.x, 0, spec.over.z)));
        V3 p = eye == 2 ? spec.sight : spec.cab;
        return Rig.world(spec, st, (eye == 2 ? spec.sightTurns || spec.tracked : spec.tracked && !spec.hatch) ? Rig.tableLocal(spec, st, p) : p);
    }

    /** Point in metres above the ground / behind the centre, on the hull, in the world. */
    public V3 at(V3 p) { return Rig.world(spec, st, p); }

    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        if (!hasPassenger(p)) return;
        int i = seats.of(p);
        boolean me = level().isClientSide() && p == viewer;
        V3 w = i > 0 ? (me && eye != 0 ? eyeAt() : at(spec.mates[Math.min(i, spec.mates.length) - 1]))
                : level().isClientSide() && viewer != null && !me ? Rig.world(spec, st, spec.tracked && !spec.hatch ? Rig.tableLocal(spec, st, spec.cab) : spec.cab) : eyeAt();
        move.accept(p, w.x, w.y - p.getEyeHeight(), w.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity p) {
        V3 side = st.q.right().mul(lastSeat > 0 && !spec.tracked ? spec.half + 1.2 : -spec.half - 1.2), nose = st.q.forward().mul(spec.tracked ? 0 : -spec.cab.z);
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
            mastOld = mast; mast = Math.max(0, Math.min(1, mast + (emitting() ? 0.025f : -0.025f)));
            if (clientEffects != null) clientEffects.accept(this);
        } else {
            seats.sweep();
            Player op = seats.remote(Seats.GUNNER);
            if (getControllingPassenger() == null) {
                boarding();
                in.drive = in.turn = 0; in.brake = true; in.engineOn = op != null && st.engine > 0.5; in.aim = null; in.raise = false; vis[TRIGGER] = 0;
                if (op != null) { mission = null; crewInputs(); }               // nobody at the wheel: the launcher is the operator's, the hull stands; a man at the desk outranks the tablet
                else if (mission != null) remoteWork((ServerLevel) level());
                if (duty()) { V3 f = Rig.dir(spec, st); in.aim = new V3(f.x, 0, f.z).norm().mul(0.42).add(new V3(0, 0.9, 0)); }      // tubes up, waiting
                if (hunted != null && !hunted.isRemoved()) { Vec3 h = horn(); in.aim = new V3(hunted.getX() - h.x, hunted.getY() - h.y, hunted.getZ() - h.z).norm(); }   // follows the nearest drone by itself
                // a parked vehicle on solid ground costs nothing
                restTicks = st.vel.len() < 0.02 && st.omega.len() < 0.01 && (!spec.erects || st.jack == 0) && (!duty() || st.aligned) && hunted == null && op == null && mission == null ? restTicks + 1 : 0;
                if (rails) restTicks = 0; else
                if (solid().adrift()) { st.vel = V3.ZERO; st.omega = V3.ZERO; } else if (restTicks < 30 || solid().riding() || tickCount % 20 == 0) simulate();
            }
            else mission = null;                                             // somebody has taken the wheel
            fireControl();
            if (spec.jam) radiate((ServerLevel) level());
            if (spec.far || spec.jam) picture((ServerLevel) level());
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
        if (spec.dirt > 0 && tickCount % 5 == 0) {
            BlockState b = level().getBlockState(BlockPos.containing(getX(), getY() - spec.cg - 0.4, getZ()));
            if (!b.isAir()) st.rough = b.is(BlockTags.DIRT) || b.is(BlockTags.SAND) || b.is(BlockTags.SNOW) || b.is(net.minecraft.world.level.block.Blocks.FARMLAND) || b.is(net.minecraft.world.level.block.Blocks.CLAY);
        }
        in.free = solid.roped() && !isVehicle();                             // on a rope, out of gear
        if (in.free) in.brake = false;
        for (int i = 0; i < 4; i++) { Rig.step(spec, st, in, 0.0125, g); solid.step(0.0125, i); }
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
        v[ROLL_L] = (float) st.rollL; v[ROLL_R] = (float) st.rollR; v[SPEED] = (float) st.forwardSpeed(); v[JACK] = (float) st.jack; v[LID] = (float) st.lid; v[DOOR] = (float) hatch;
        for (int i = 0; i < 16; i++) v[WHEEL + i] = (float) st.wheel[i];
        v[ALIGNED] = st.aligned ? 1 : 0;
        v[SHOTS] = shots; v[AMMO] = ammo; v[STOCK] = stock; v[CANS] = cans; v[BELT] = belt; v[RELOAD] = (float) reload; v[DAMAGE] = (float) damage;
    }

    private void fromServer() {
        shots = Math.round(entityData.get(SYNC[SHOTS])); ammo = Math.round(entityData.get(SYNC[AMMO])); belt = Math.round(entityData.get(SYNC[BELT])); stock = Math.round(entityData.get(SYNC[STOCK])); cans = Math.round(entityData.get(SYNC[CANS]));
        reload = entityData.get(SYNC[RELOAD]); damage = entityData.get(SYNC[DAMAGE]);
    }

    /** @param trusted false when the block came from a player's client: ammunition and damage are then ignored. */
    public void adopt(float[] v, boolean trusted) {
        System.arraycopy(v, 0, vis, 0, COUNT);
        st.q = new Quat(v[QX], v[QY], v[QZ], v[QW]).normalize();
        st.engine = v[ENGINE]; st.rpm = v[RPM]; st.steer = v[STEER]; st.az = v[AZ]; st.el = v[EL]; st.rollL = v[ROLL_L]; st.rollR = v[ROLL_R];
        st.jack = v[JACK]; st.lid = v[LID]; st.aligned = v[ALIGNED] > 0.5f;            // only the side that moves it works this out
        for (int i = 0; i < 16; i++) st.wheel[i] = v[WHEEL + i];
        hatch = v[DOOR];
        if (trusted) { shots = Math.round(v[SHOTS]); ammo = Math.round(v[AMMO]); belt = Math.round(v[BELT]); stock = Math.round(v[STOCK]); cans = Math.round(v[CANS]); reload = v[RELOAD]; damage = v[DAMAGE]; }
    }

    public float vis(int i, float pt) {
        float d = vis[i] - visOld[i];
        if (i == AZ) { if (d > Math.PI) d -= (float) (2 * Math.PI); else if (d < -Math.PI) d += (float) (2 * Math.PI); }
        return visOld[i] + d * pt;
    }

    // ------------------------------------------------------------ fire control
    /** Seconds from launch to the first impact of an Oreshnik: the climb, then mach ten. */
    public static double flightTime(double range) { return 11 + range / 420; }

    /** Where the next rocket sits; tubes empty in order. */
    public int nextTube() { return spec.tube(ammo); }

    public void order(Player by, int what, int a, int b) {
        ServerLevel sl = (ServerLevel) level();
        if (Jam.on(this)) return;
        if (what == DUTY && spec.guards) { belt ^= 1; return; }
        if (spec.jam) { mine = Sides.player(by); if (what == DUTY) belt ^= 1; else if (what == RELOAD_NOW) belt ^= 2; return; }
        if (what == RELOAD_NOW) {
            if (reload <= 0 && spec.kin != Rig.TOPOL && (Shells.free(this) ? ammo < spec.rounds || spec.muzzles != null && belt < full() - 1 : ammo < spec.rounds && stock > 0 || spec.muzzles != null && rounds() < spec.belt && cans > 0)) { reload = spec.reload; }
            return;
        }
        if (reload > 0 || ammo <= 0 || gap > 0) return;
        if (what == LAUNCH && spec.kin == Rig.TOPOL) {
            double x = a + 0.5, z = b + 0.5, d = Math.hypot(x - getX(), z - getZ());
            if (st.el < spec.elMax - 0.01 || st.lid < 0.9 || d < MIN_RANGE || d > MAX_RANGE) return;
            ammo = 0; shots++; reload = Shells.free(this) ? spec.reload : 0;
            MissileEntity.launch(sl, Rig.onMount(spec, st, spec.tubes[0]), d < 1 ? Rig.dir(spec, st) : new V3(x - getX(), 0, z - getZ()).norm());
            Strikes.oreshnik(sl, this, x, z, flightTime(d)); com.monolith.f35b.net.Din.heard(sl, this, new V3(getX(), getY() + 4, getZ()), MonolithF35B.SND_ORESHNIK, 1, 1);
        } else if (what == MISSILE && spec.far) {
            Entity t = sl.getEntity(a);
            if (st.el < spec.elMax - 0.01 || st.lid < 0.9 || t == null || !airTarget(sl, t)) return;
            ShellEntity.sam(sl, this, by, Rig.onMount(spec, st, spec.tubes[nextTube()]), Rig.dir(spec, st), t, spec.elMax < Math.toRadians(60) ? ShellEntity.SAM : ShellEntity.SAM4).from(spec.id);          // out of a slanting tube it is on its way at once
            ammo--; shots++; gap = 20;
        } else if (what == MISSILE && spec.kin == Rig.DOME) {
            Entity t = a < 0 ? null : sl.getEntity(a);
            if (t != null) tamir(sl, by, t);
        } else if (what == MISSILE && spec.kin == Rig.PANTSIR) {
            Entity t = a < 0 ? null : sl.getEntity(a);
            ShellEntity.sam(sl, this, by, Rig.onMount(spec, st, spec.tubes[nextTube()]), Rig.dir(spec, st), t).from(spec.id);
            ammo--; shots++; gap = 8;
        }
    }

    /** The new load is on: out of what has been laid in, or out of nowhere for whoever has that right. */
    private void fresh() {
        boolean free = Shells.free(this); int n = free ? spec.rounds - ammo : Math.min(spec.rounds - ammo, stock); ammo += n; stock = Math.max(0, stock - n);
        if (spec.muzzles == null) { if (free && !spec.guards && !spec.jam) belt = full(); return; }
        int have = rounds(), m = free ? spec.belt - have : Math.min(spec.belt - have, cans); cans = Math.max(0, cans - m); have += m; belt = spec.guards ? have * 2 + belt % 2 : have;
    }
    private void fireControl() {
        ServerLevel sl = (ServerLevel) level();
        if (gap > 0) gap--;
        if (reload > 0) {
            if (st.vel.len() < 0.5 && (!spec.erects || st.el < 0.01)) {     // a fresh load goes on while the vehicle stands still
                reload = Math.max(0, reload - 0.05);
                if (reload == 0) { fresh(); playSound(MonolithF35B.SND_TANK_LOAD, 1f, 0.8f); }
            }
            return;
        }
        if (ammo == 0 && spec.rounds > 0 && (stock > 0 || Shells.free(this))) { reload = spec.reload; return; }
        if (spec.muzzles != null && rounds() <= 0 && (cans > 0 || Shells.free(this))) { reload = spec.reload; return; }
        if (ammo == 0 && spec.muzzles == null && spec.rounds > 0) return;                              // nothing on the rails and nothing to put there
        if (spec.salvo) { salvo(sl); return; }
        if (duty() && gap == 0 && !Jam.on(this) && (!spec.erects || raised())) guard(sl);
        if (gunner() == null || vis[TRIGGER] < 0.5f || Jam.on(this)) return;
        V3 d = Rig.dir(spec, st);
        if (spec.kin == Rig.TOS && ammo > 0 && gap == 0) {
            V3 aim = d.add(new V3(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian()).mul(0.014)).norm();
            ShellEntity.launch(sl, this, Rig.onMount(spec, st, spec.tubes[nextTube()]), aim, ShellEntity.THERMO, V3.ZERO);
            ammo--; shots++; gap = 5;
        } else if (spec.kin == Rig.PANTSIR && belt > 0 && spec.muzzles != null) {
            int side = belt % 2 == 0 ? -1 : 1;
            V3 aim = d.add(new V3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).mul(0.004)).norm();
            ShellEntity.launch(sl, this, Rig.onMount(spec, st, spec.muzzles[side < 0 ? 0 : spec.muzzles.length / 2 + (belt / 2) % (spec.muzzles.length / 2)]), aim, ShellEntity.CANNON, st.vel);
            --belt;
        } else if (spec.kin == Rig.KLYATVA && rounds() > 0) {                    // two rails at a time, round the bundles
            for (int i = 0; i < 2; i++) {
                V3 aim = d.add(new V3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).mul(0.0022)).norm();
                ShellEntity.launch(sl, this, Rig.onMount(spec, st, spec.muzzles[rail++ % 8]), aim, ShellEntity.SLUG, st.vel);
            }
            belt = Math.max(belt % 2, belt - 4);
        } else if (spec.kin == Rig.GEPARD && belt > 0) {
            for (V3 m : spec.muzzles) {
                V3 aim = d.add(new V3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).mul(0.0035)).norm();
                ShellEntity.launch(sl, this, Rig.onMount(spec, st, m), aim, ShellEntity.FLAK, st.vel);
            }
            belt = Math.max(0, belt - spec.muzzles.length);
        }
    }

    // ------------------------------------------------------------- Iron Dome
    private void tamir(ServerLevel sl, Entity by, Entity t) {
        ShellEntity.sam(sl, this, by, Rig.onMount(spec, st, spec.tubes[nextTube()]), Rig.dir(spec, st), t, ShellEntity.TAMIR).from(spec.id);
        ammo--; shots++; gap = 3;
    }

    /** A radar of its own people stands near by. */
    private boolean heard;
    /** Looks for the next rocket, shell or drone that is going to come down on the covered ground. */
    private void guard(ServerLevel sl) {
        taken.values().removeIf(t -> t < tickCount); if (tickCount % 40 == 0) heard = AirPostEntity.told(sl, position(), e -> e.ours(side()));
        Entity best = null; double near = 1e9, watch = spec.watch * (heard ? 1.5 : 1);
        for (Entity e : sl.getEntities(this, new AABB(position(), position()).inflate(watch, watch + 60, watch), e -> e instanceof ShellEntity || e instanceof DroneEntity)) {
            if (taken.containsKey(e.getId()) || !threat(e)) continue;
            double d = e.distanceToSqr(this);
            if (d < near) { near = d; best = e; }
        }
        if (best == null) return;
        if (spec.muzzles != null) { zap(sl, best); return; }
        taken.put(best.getId(), tickCount + 24);
        belt += 2;
        tamir(sl, gunner(), best);
    }

    /** A burst from the rails where the thing will be when the slugs arrive. */
    private void zap(ServerLevel sl, Entity e) {
        if (rounds() < 2) return;
        Vec3 v = e instanceof ShellEntity s ? s.flight() : e.position().subtract(e.xo, e.yo, e.zo);
        V3 from = Rig.onMount(spec, st, spec.muzzles[rail % 8]);
        Vec3 at = e.position();
        for (int i = 0; i < 3; i++) at = e.position().add(v.scale(at.distanceTo(new Vec3(from.x, from.y, from.z)) / (ShellEntity.SPEED[ShellEntity.SLUG] / 20)));
        V3 to = new V3(at.x, at.y, at.z);
        if (getControllingPassenger() == null) in.aim = to.sub(from).norm();
        taken.put(e.getId(), tickCount + 2 + (int) (at.distanceTo(position()) / (ShellEntity.SPEED[ShellEntity.SLUG] / 20)));      // the next pair goes to somebody else until these arrive
        for (int i = 0; i < 2; i++) { V3 m = Rig.onMount(spec, st, spec.muzzles[rail++ % 8]); ShellEntity.slug(sl, this, gunner(), m, to.sub(m).norm(), e); }
        belt -= 4; gap = 1;
        playSound(MonolithF35B.SND_RAIL, 0.5f, 1.7f);
    }
    private int rail;

    // ------------------------------------------------------------------ from a pocket computer
    private Mission mission;
    @Override public boolean remote() { return spec.kin == Rig.TOPOL || spec.salvo; }
    @Override public Mission mission() { return mission; }
    @Override public void mission(Mission m) { mission = m; if (m == null) orders.clear(); }
    @Override public int remoteMin() { return spec.kin == Rig.TOPOL ? MIN_RANGE : mapMin(); }
    @Override public int remoteMax() { return spec.kin == Rig.TOPOL ? MAX_RANGE : mapMax(); }
    @Override public int remoteRounds() { return ammo; }
    @Override public int remoteVolley() { return spec.kin == Rig.TOPOL ? 1 : Math.max(1, spec.volley); }
    @Override public double remoteReload() { return reload; }
    @Override public float remoteProgress() { return (float) Math.min(1, st.jack * 0.15 + st.el / spec.elMax * 0.75 + st.lid * 0.1); }
    @Override public double remoteFlight(double d) { return spec.kin == Rig.TOPOL ? flightTime(d) : 3 + d / 420; }
    private void remoteWork(ServerLevel sl) {
        Remote.awake(this); in.raise = true; in.engineOn = true; mission.ticks++;
        if (mission.fired) { if (orders.isEmpty() && mission.ticks > (spec.kin == Rig.TOPOL ? 110 : 60)) mission = null; return; }          // the empty container stays up until the exhaust is gone
        if (Jam.on(this)) { com.monolith.f35b.os.Guns.failed(sl, this, mission, "Помехи: установка не слышит планшет", "Jamming: the launcher does not hear the tablet"); mission = null; return; }
        if (mission.ticks > 1800) { com.monolith.f35b.os.Guns.failed(sl, this, mission, "Установка не встала: под ней неровно", "The launcher could not stand up: the ground is uneven"); mission = null; return; }
        if (!raised() || reload > 0 || ammo <= 0 || gap > 0) return;
        int was = shots;
        if (spec.kin == Rig.TOPOL) order(null, LAUNCH, mission.x, mission.z); else { orders.clear(); ordered = null; for (int i = 0; i < Math.min(ammo, mission.rounds * spec.volley); i++) orders.add(new int[]{mission.x, mission.z}); }
        if (spec.kin == Rig.TOPOL && shots == was) { mission = null; return; }
        mission.fired = true; mission.ticks = 0; com.monolith.f35b.os.Guns.away(sl, this, mission);
    }

    // ------------------------------------------------------------------ rockets by the map
    private final java.util.ArrayDeque<int[]> orders = new java.util.ArrayDeque<>();
    private Player ordered;
    /** The launcher is up. With a driver aboard the server knows the angles only, not the sums made from them. */
    /** Stands up with a missile in the tube: it can reach for a satellite. */
    public boolean skyReady() { return raised() && ammo > 0 && reload <= 0 && gap <= 0; }
    /** Straight up, out of sight. */
    public boolean atSky() {
        if (!skyReady() || !(level() instanceof ServerLevel sl)) return false; ShellEntity up = ShellEntity.fall(sl, this, null, Rig.onMount(spec, st, spec.tubes[nextTube()]), new V3(0, 1, 0), ShellEntity.GMLRS); up.from(spec.id); up.climbing = true; up.sight = 48;          /* it does not come down again */ ammo--; shots++; gap = 30;
        com.monolith.f35b.net.Din.heard(sl, this, new V3(getX(), getY() + 4, getZ()), MonolithF35B.SND_ORESHNIK, 1, 1); return true;
    }
    private boolean raised() { return st.el >= spec.elMax - 0.002 && st.lid > 0.99; }
    private void salvo(ServerLevel sl) {
        if (orders.isEmpty() || gap > 0) return;
        if (ammo <= 0 || !raised() || Jam.on(this)) { orders.clear(); return; }
        int[] a = orders.poll();
        double x = a[0] + 0.5 + random.nextGaussian() * (spec.heavy ? 1.5 : spec.spread), z = a[1] + 0.5 + random.nextGaussian() * (spec.heavy ? 1.5 : spec.spread), d = Math.hypot(x - getX(), z - getZ());
        ShellEntity.climb(sl, this, ordered, Rig.onMount(spec, st, spec.tubes[nextTube()]), Rig.dir(spec, st), spec.heavy ? ShellEntity.ATACMS : ShellEntity.GMLRS); com.monolith.f35b.net.Din.fired(sl, this, new V3(getX(), getY() + 4, getZ()), spec.heavy ? ShellEntity.ATACMS : ShellEntity.GMLRS);
        Strikes.schedule(sl, this, x, z, spec.heavy ? 1 : spec.strike, Math.max(3.0 + d / 420, 5.0 - d / 75));          // a rocket sent to a place near by goes up and comes down, and that takes its time too
        ammo--; shots++; gap = spec.heavy ? 60 : spec.gap;
        if (ammo == 0) orders.clear();
    }
    @Override public int mapMin() { return MIN_RANGE; }
    @Override public int mapMax() { return spec.heavy ? 10000 : spec.salvo ? spec.reachMap : 0; }
    @Override public int mapRounds() { return (ammo + spec.volley - 1) / spec.volley; }
    @Override public boolean mapReady() { return spec.salvo && raised() && reload <= 0; }
    @Override public double mapReload() { return reload; }
    @Override public V3 mapNose() { return Rig.dir(spec, st); }
    @Override public String mapAmmo() { return spec.heavy ? "w_iskander" : spec.shots != null ? "w_" + spec.id : "w_smerch"; }
    @Override public void mapFire(Player by, int[] xz) {
        if (!mapReady() || by != seats.acts(Seats.GUNNER)) return;
        orders.clear(); ordered = by;
        for (int i = 0; i + 1 < xz.length && orders.size() < ammo; i += 2) {
            double d = Math.hypot(xz[i] - getX(), xz[i + 1] - getZ());
            if (d >= mapMin() && d < mapMax() * 1.02) for (int n = 0; n < spec.volley && orders.size() < ammo; n++) orders.add(new int[]{xz[i], xz[i + 1]});
        }
    }

    /** Flies the thing on in thought: does it hit the ground near by, or pass close over the launcher? */
    private boolean threat(Entity e) {
        Vec3 v; double g = 0;
        if (e instanceof ShellEntity s) {
            int k = s.kind();
            if (s.vehicle() == this || s.friendOf(this)) return false;
            if (ShellEntity.skims(k)) return s.distanceTo(this) < 100 || s.goal() != null && s.goal().distanceTo(position()) < 170;
            if (!(ShellEntity.strike(k) || k == ShellEntity.ROCKET || k == ShellEntity.THERMO || k == ShellEntity.HE || k == ShellEntity.HE152)) return false;
            v = s.flight(); g = 9.81 / 400 * ShellEntity.DROP[k];
        } else v = e.position().subtract(e.xo, e.yo, e.zo);
        double x = e.getX() - getX(), y = e.getY() - getY(), z = e.getZ() - getZ(), start = Math.sqrt(x * x + y * y + z * z), vy = v.y;
        if (v.lengthSqr() < 0.01) return false;
        for (int i = 0; i < 160; i++) {
            x += v.x; y += vy; z += v.z; vy -= g;
            if (start > 30 && x * x + y * y + z * z < 18 * 18) return true;
            if (y <= 0) return x * x + z * z < COVER * COVER && x * x + z * z < start * start;
        }
        return false;
    }

    // ----------------------------------------------------------------- S-400
    /** Anything of ours that flies: aircraft, helicopters, drones, a man well above the ground. The game's own creatures are not for the radar. */
    private boolean airTarget(ServerLevel sl, Entity e) {
        if (e == this || !e.isAlive() || e.isSpectator() || e.getVehicle() != null || !(e instanceof AircraftEntity || e instanceof HeliEntity || e instanceof DroneEntity || e instanceof LivingEntity && !Sides.mob(e) && !e.onGround())) return false;
        if (e.distanceToSqr(this) > (double) FAR_RANGE * FAR_RANGE) return false;
        if (e instanceof HeliEntity h && e.distanceTo(this) > FAR_RANGE * h.echo()) return false;
        return e.getY() - sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, e.getBlockX(), e.getBlockZ()) > 3.5;
    }

    /** The server's own radar picture, because the client only knows what is close by. */
    private void picture(ServerLevel sl) {
        if (tickCount % 4 != 0 || !(gunner() instanceof net.minecraft.server.level.ServerPlayer p)) return;
        java.util.List<Entity> l = new java.util.ArrayList<>();
        for (Entity e : sl.getAllEntities()) if (l.size() < 48 && (spec.jam ? e instanceof DroneEntity d && d.flying() && e.distanceTo(this) < spec.reach * 1.5 : airTarget(sl, e))) l.add(e);
        int[] id = new int[l.size()]; float[] at = new float[l.size() * 3];
        for (int i = 0; i < id.length; i++) {
            Entity e = l.get(i);
            id[i] = e.getId(); at[i * 3] = (float) (e.getX() - getX()); at[i * 3 + 1] = (float) (e.getY() - getY()); at[i * 3 + 2] = (float) (e.getZ() - getZ());
        }
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new com.monolith.f35b.net.ModNetwork.RadarPicture(id, at));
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
        if (grief) for (double a = -spec.half; a <= spec.half + 0.01; a += spec.half / 3) for (double d = spec.front - 1; d <= spec.front + 0.3; d += 0.6) for (int y = 0; y < 3; y++) {
            BlockPos p = BlockPos.containing(getX() + f.x * d * dir + r.x * a, getY() - 0.6 + y, getZ() + f.z * d * dir + r.z * a);
            BlockState s = sl.getBlockState(p);
            if (s.is(BlockTags.LOGS) && crushable(p, s) && Timber.fell(sl, p, f.mul(dir), v, getControllingPassenger() instanceof Player q ? q : null, null)) continue;          // a living tree goes over as a whole
            if (!s.isAir() && crushable(p, s)) sl.destroyBlock(p, false, this);
        }
        if (v > 2) for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(spec.front), e -> e.getVehicle() != this && Matter.struck(this, e))) {
            V3 d = st.q.inv(new V3(e.getX() - getX(), 0, e.getZ() - getZ()));
            if (Math.abs(d.x) < spec.half + 0.9 && Math.abs(d.z) < spec.front + 1.2 && Math.abs(e.getY() - getY()) < spec.cg + 0.6)
                e.hurtServer(sl, Strikes.wheels(sl, this, getControllingPassenger()), (float) (v * 4));
        }
    }

    private void explode() {
        if (level() instanceof ServerLevel sl) sl.explode(this, getX(), getY(), getZ(), spec.kin == Rig.TOPOL ? 9f : 6f, Level.ExplosionInteraction.TNT);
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
        damage += amount / (350 * spec.hide);
        return true;
    }

    /** Where a segment meets the truck, as a fraction along it, or -1. */
    public double traceHull(Vec3 from, Vec3 to) {
        V3 a = st.q.inv(new V3(from.x - getX(), from.y - getY(), from.z - getZ())), b = st.q.inv(new V3(to.x - getX(), to.y - getY(), to.z - getZ()));
        AABB box = new AABB(-spec.half, 0.4 - spec.cg, -spec.front, spec.half, spec.top - spec.cg, spec.back);
        Vec3 p = new Vec3(a.x, a.y, a.z), q = new Vec3(b.x, b.y, b.z);
        if (box.contains(p)) return 0;
        var c = box.clip(p, q);
        return c.isEmpty() ? -1 : c.get().distanceTo(p) / Math.max(1e-6, q.distanceTo(p));
    }

    public void shellHit(int type) {
        double k = spec.kin == Rig.TOS ? 0.5 : spec.kin == Rig.GEPARD ? 0.7 : 1 / spec.hide;
        damage += type == ShellEntity.DART || type == ShellEntity.FLAK ? 0.06 * k : type >= 6 ? 2 : k * new double[]{0.8, 1.0, 0.008, 0.05, 0.5, 1.0}[type];
        playSound(MonolithF35B.SND_TANK_HIT, type == ShellEntity.MG ? 0.2f : 0.8f, 1.2f);
    }

    // =============================================================== shared physics
    private final Solid solid = new Solid(this);
    @Override public Solid solid() { return solid; }
    @Override public com.monolith.f35b.physics.Rigid rigid() { return st; }
    @Override public com.monolith.f35b.physics.Body.Shape hullShape() { return com.monolith.f35b.physics.Shapes.rig(spec); }
    @Override public boolean own() { return locallyControlled; }
    /** What the server last said of it, taken at once: for the game that sits down at the controls of a machine that has not yet lived a tick here, and would drive it off as all machines are born, nose to the north. */
    public void heard() { float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]); if (v[QX] == 0 && v[QY] == 0 && v[QZ] == 0 && v[QW] == 0) return; adopt(v, true); prevQ = st.q; }
    @Override public void harm(double share) { damage += share * (spec.tracked ? 0.8 : 1); }
    @Override public net.minecraft.world.entity.InterpolationHandler getInterpolation() { return solid == null ? null : solid.glide; }
    @Override public float[] frozen() { float[] v = vis.clone(); v[ENGINE] = 0; return v; }
    @Override public void thaw(float[] v, Quat before, Quat now) { if (v.length == COUNT) { adopt(v, true); System.arraycopy(vis, 0, visOld, 0, COUNT); } prevQ = before; st.q = now; }
}
