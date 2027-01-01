package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Ship;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import com.monolith.f35b.Fx;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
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

import java.util.ArrayDeque;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** The navy: numbers come from {@link Ship.Spec}, looked up by the name of the entity type. */
public class ShipEntity extends Entity implements MonolithVehicle, Holder, MapFire, Ship.World, Seats.Host {
    private static final Seats.Sync CREW = Seats.ids(ShipEntity.class, 14);
    private final Seats seats = new Seats(this, CREW);
    private int[] roles;
    /** Client: the one who watches here. */
    public Entity viewer;
    public static final int QX = 0, QY = 1, QZ = 2, QW = 3, ENGINE = 4, THROTTLE = 5, TURN = 6, SPEED = 7, DEPTH = 8, AIR = 9, SINK = 10, DAMAGE = 11, AIM = 12, GUNFIRE = 15, ARM = 16, AMMO = 17, SHOTS = 20,
            RAMP = 21, GAZ = 22, GEL = 23, GUARD = 24, SILO = 25, AFLOAT = 26, YAWRATE = 27, LIFT = 28, COUNT = 30;
    /** Orders from the bridge. */
    public static final int LAUNCH = 0, BOARD = 1, RAMP_KEY = 2, GUARD_KEY = 3;

    /** Far longer than the grid in which the game looks for entities, so whoever shoots has to ask here. */
    private static final Set<ShipEntity> ALL = new Both<>();
    static java.util.Collection<ShipEntity> afloat() { return ALL; }
    private static final java.util.Map<Level, java.util.List<ShipEntity>> CARRIERS = new java.util.WeakHashMap<>(); private static long counted = -1;
    /** Client: the carriers of this world, looked up once a tick. */
    public static java.util.List<ShipEntity> near(Level l) {
        if (counted != l.getGameTime()) { counted = l.getGameTime(); CARRIERS.clear(); }
        return CARRIERS.computeIfAbsent(l, k -> ALL.stream().filter(s -> s.level() == k && !s.isRemoved() && s.spec().carrier).toList());
    }

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] SYNC = new EntityDataAccessor[COUNT];
    static { for (int i = 0; i < COUNT; i++) SYNC[i] = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.FLOAT); }

    public static Consumer<ShipEntity> clientSail, clientEffects;

    private Ship.Spec spec;
    public final float[] vis = new float[COUNT], visOld = new float[COUNT];
    public final Ship.State st = new Ship.State();
    public final Ship.Input in = new Ship.Input();
    public Quat prevQ = Quat.ID;
    public boolean locallyControlled, exitAllowed;
    /** 0 in the seat, 1 on the bridge wing looking out over everything. Client only. */
    public int eye;
    public V3 aim = new V3(0, 0, -1);
    public double damage, ramp;
    public boolean rampOpen, guard = true;
    public final int[] ammo = new int[3];
    public int shots, silo = -1;
    private final int[] wait = new int[3];
    private final ArrayDeque<int[]> orders = new ArrayDeque<>();
    /** Turned by the engines, hatches falling shut again: every client keeps its own. */
    public float spin, spinOld;
    public final float[] lids = new float[8];
    // ------------------------------------------------------------------ the carrier under her deck. The same numbers as tools/carrier.py
    /** The platforms of the lifts: x0 x1 z0 z1. */
    public static final double[][] LIFTS = {{6.4, 17.6, -32, -12}, {6.0, 18.4, 28, 48}};
    /** The hangar: x0 x1 y0 y1 z0 z1, and how far a platform goes down. */
    public static final double[] HANGAR = {-10.4, 10.4, 5.0, 11.75, -33, 56};
    public static final double DROP = 8.2, PIT = 4.13, TOP = 13.2;
    /** Where one works them from, on the deck and below: which lift, x y z. */
    public static final double[][] POSTS = {{0, 9.7, 6.1, -11.0}, {1, 9.7, 6.1, 27.0}, {0, 10.7, 14.3, -9.7}, {1, 10.7, 14.3, 26.3}};
    /** 0 level with the deck, 1 down in the hangar; and where each of them is wanted. */
    public final double[] lift = new double[2];
    public final boolean[] low = new boolean[2];
    /** The blast shields behind the catapults, 0 lying, 1 up; every game raises its own. */
    public final float[] shield = new float[2], shieldOld = new float[2];
    public static double eased(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    /** How high a platform stands now, in the frame of the ship. */
    public double liftTop(int i) { return TOP - DROP * eased(lift[i]); }
    /** Over which platform a place lies, -1: over none. */
    public static int liftAt(double x, double z, double more) { for (int i = 0; i < 2; i++) if (x > LIFTS[i][0] - more && x < LIFTS[i][1] + more && z > LIFTS[i][2] - more && z < LIFTS[i][3] + more) return i; return -1; }
    /** A place under the deck: in the hangar, or in the shaft of a lift. */
    public boolean under(V3 p) { return spec().carrier && p.y > PIT - 1 && (p.y < HANGAR[3] + 0.6 && p.x > HANGAR[0] - 0.6 && p.x < HANGAR[1] + 0.6 && p.z > HANGAR[4] - 0.6 && p.z < HANGAR[5] + 0.6 || liftAt(p.x, p.z, 0.4) >= 0 && p.y < TOP + 6 && lift[liftAt(p.x, p.z, 0.4)] > 0); }
    /** What a machine takes up in the frame of the ship: x0 y0 z0 x1 y1 z1. */
    public double[] room(Heavy h) {
        double[] r = {1e9, 1e9, 1e9, -1e9, -1e9, -1e9}; com.monolith.f35b.physics.Rigid m = h.rigid(); V3 c = new V3(getX(), getY(), getZ());
        for (double[] b : m.shape.boxes()) for (int k = 0; k < 8; k++) {
            V3 p = st.q.inv(m.pos.add(m.q.rot(new V3(b[(k & 1) * 3], b[1 + (k >> 1 & 1) * 3], b[2 + (k >> 2) * 3]))).sub(c));
            r[0] = Math.min(r[0], p.x); r[1] = Math.min(r[1], p.y); r[2] = Math.min(r[2], p.z); r[3] = Math.max(r[3], p.x); r[4] = Math.max(r[4], p.y); r[5] = Math.max(r[5], p.z);
        }
        return r;
    }
    /** Somebody wants a lift to go. Null if it does, or the end of the key of what is in the way. */
    public String callLift(int i) {
        if (!spec().carrier || i < 0 || i > 1 || st.sink > 0) return "broken";
        if (lift[i] > 0.001 && lift[i] < 0.999) return "busy";
        double[] l = LIFTS[i]; double top = liftTop(i);
        for (Heavy h : Solid.all(level())) {
            Entity e = h.self();
            if (e == this || e.isRemoved() || e instanceof ShipEntity || h.solid().lashed()) continue;
            V3 c = inside(e.position());
            if (c.x < l[0] - 20 || c.x > l[1] + 20 || c.z < l[2] - 20 || c.z > l[3] + 20 || c.y < 2 || c.y > 22) continue;
            double[] r = room(h);
            if (r[3] < l[0] || r[0] > l[1] || r[5] < l[2] || r[2] > l[3]) continue;
            if (r[1] > top + 2.5) continue;                                                       // in the air over it
            if (r[4] < top - 0.5) { if (!low[i]) return "under"; continue; }                      // somebody has parked where it comes down
            if (r[0] < l[0] - 0.5 || r[3] > l[1] + 0.9 || r[2] < l[2] - 0.4 || r[5] > l[3] + 0.4) return r[3] - r[0] > l[1] - l[0] + 1.2 || r[5] - r[2] > l[3] - l[2] + 0.7 ? "big" : "edge";
        }
        low[i] = !low[i];
        V3 p = Ship.at(st, new V3(12, top, (l[2] + l[3]) / 2));
        level().playSound(null, p.x, p.y, p.z, MonolithF35B.SND_RAMP, SoundSource.BLOCKS, 2.2f, 0.62f);
        return null;
    }
    private void lifts() {
        for (int i = 0; i < 2; i++) {
            double to = low[i] ? 1 : 0, was = lift[i];
            if (was == to) continue;
            lift[i] = to > was ? Math.min(1, was + 1 / 170.0) : Math.max(0, was - 1 / 170.0);
            if (tickCount % 30 == 0 || lift[i] == to) { V3 p = Ship.at(st, new V3(12, liftTop(i), (LIFTS[i][2] + LIFTS[i][3]) / 2)); level().playSound(null, p.x, p.y, p.z, lift[i] == to ? MonolithF35B.SND_TOUCH_HARD : MonolithF35B.SND_SERVO, SoundSource.BLOCKS, 1.6f, 0.5f); }
        }
    }
    /** Every game for itself: who stands on a catapult has the shield up behind him. */
    private void shields() {
        boolean[] up = new boolean[2];
        Deck d = Deck.of(this);
        for (Heavy h : Solid.all(level())) if (h instanceof AircraftEntity a && !a.isRemoved() && a.distanceToSqr(this) < 120 * 120 && (a.cat >= 0 || d.loaded(a) && a.st.engine > 0.5)) { V3 p = d.in(a.st.pos); if (a.cat < 0 || p.z > -12) up[p.x < 0 ? 0 : 1] = true; }
        for (int i = 0; i < 2; i++) { shieldOld[i] = shield[i]; shield[i] = Math.max(0, Math.min(1, shield[i] + (up[i] ? 0.06f : -0.05f))); }
    }
    private Entity threat;
    private int turn, dying, restTicks, rearm, stowed;
    private double crashSeen;

    public ShipEntity(EntityType<? extends ShipEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        st.sp = spec();
        st.shape = hullShape();
        for (int i = 0; i < spec().arms.length; i++) { ammo[i] = spec().arms[i].max(); vis[AMMO + i] = visOld[AMMO + i] = ammo[i]; }
        vis[QW] = visOld[QW] = 1; vis[AIM + 2] = visOld[AIM + 2] = -1; vis[GUARD] = visOld[GUARD] = 1;
        setBoundingBox(makeBoundingBox(position()));
    }

    public Ship.Spec spec() { if (spec == null) spec = Ship.of(EntityType.getKey(getType()).getPath()); return spec; }

    // ===================================================================== data
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        for (int i = 0; i < COUNT; i++) b.define(SYNC[i], i == QW || i == GUARD ? 1f : i == AIM + 2 || i == SILO ? -1f : i >= AMMO && i < AMMO + 3 && i - AMMO < spec().arms.length ? (float) spec().arms[i - AMMO].max() : 0f);
        Seats.define(b, CREW);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) { solid().fuel.set(n.getDoubleOr("tank", 1)); solid().load(n);
        damage = n.getDoubleOr("damage", 0);
        for (int i = 0; i < spec().arms.length; i++) ammo[i] = n.getIntOr("ammo" + i, spec().arms[i].max());
        st.yaw = n.getDoubleOr("yaw", 0); st.depth = n.getDoubleOr("depth", 0); guard = n.getBooleanOr("guard", true); kept = n.getLongOr("kept", Long.MIN_VALUE); for (int i = 0; i < 2; i++) { low[i] = n.getBooleanOr("low" + i, false); lift[i] = low[i] ? 1 : 0; }
        st.q = Quat.axisAngle(new V3(0, 1, 0), st.yaw);
        st.pos = new V3(getX(), getY(), getZ());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) { o.putDouble("tank", solid().fuel.left()); solid().save(o);
        o.putDouble("damage", damage); o.putDouble("yaw", st.yaw); o.putDouble("depth", st.depth); o.putBoolean("guard", guard); if (kept != Long.MIN_VALUE) o.putLong("kept", kept); if (spec().carrier) for (int i = 0; i < 2; i++) o.putBoolean("low" + i, low[i]);
        for (int i = 0; i < spec().arms.length; i++) o.putInt("ammo" + i, ammo[i]);
    }

    public void face(double yaw) { st.yaw = yaw; st.q = Quat.axisAngle(new V3(0, 1, 0), yaw); }

    // ================================================================ behaviour
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean canAddPassenger(Entity p) { return getPassengers().size() < seats.count() && st.sink == 0; }

    // ===================================================================== crew
    @Override public Seats seats() { return seats; }
    /** The captain at the helm, the gunner with everything that shoots, and whoever else is aboard. */
    @Override public int[] roles() { if (roles == null) roles = Seats.simple(Math.min(14, spec().seats.length), spec().arms.length > 0); return roles; }
    @Override public float doorPitch() { return 0.7f; }
    @Override public V3 place(int seat) { return Ship.at(st, spec().seats[Math.max(0, Math.min(seat, spec().seats.length - 1))]); }
    @Override public String seatName(int seat) { return seat == 0 ? "captain" : seat == 1 && spec().arms.length > 0 ? "gunner" : "passenger"; }
    @Override public boolean busy() { return st.vel.len() > 6; }
    @Override public void stepOut(Player p) { if (seats.roleOf(p) != Seats.DRIVER && mayLeave(p)) p.stopRiding(); }
    @Override protected void addPassenger(Entity p) { super.addPassenger(p); seats.board(p); }
    @Override protected void removePassenger(Entity p) { seats.left(p); super.removePassenger(p); }
    /** Whoever works the weapons. */
    public LivingEntity gunner() { return seats.acts(Seats.GUNNER) instanceof LivingEntity le ? le : getControllingPassenger(); }
    /** The gunner's hands, wherever the ship is steered from: his weapon, where it points, the trigger. */
    public void crewInputs() {
        V3 d = Jam.on(this) ? null : seats.dir(Seats.GUN);
        if (seats.held(Seats.GUN, Seats.LIVE)) vis[ARM] = Math.max(0, Math.min(spec().arms.length - 1, seats.chosen(Seats.GUN)));
        if (d != null) aim = d;
        vis[GUNFIRE] = d != null && seats.held(Seats.GUN, Seats.FIRE) ? 1 : 0;
    }
    @Override public boolean dismountsUnderwater() { return false; }
    @Override public boolean mayLeave() { return exitAllowed; }
    @Override public boolean mayLeave(Entity who) { return who == seats.at(Seats.DRIVER) ? exitAllowed : st.depth < 1; }
    /** Only the captain steers it. */
    @Override public LivingEntity getControllingPassenger() { return seats.at(Seats.DRIVER) instanceof LivingEntity le ? le : null; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 700 * 700; }
    public boolean isFlyingVehicle() { return true; }
    protected AABB makeBoundingBox(Vec3 at) {
        double r = Math.min(4.5, Math.max(0.7, spec().half)), up = Math.min(5, spec().freeboard + 0.4);
        return new AABB(at.x - r, at.y - Math.min(1.5, spec().keel), at.z - r, at.x + r, at.y + up, at.z + r);
    }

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
        if (held.is(Items.TNT) && wantsAmmo() && Shells.free(this)) {
            supply(4);
            if (!p.hasInfiniteMaterials()) held.shrink(1);
            playSound(MonolithF35B.SND_TANK_LOAD, 1f, 0.7f);
            return;
        }
        if (getPassengers().size() >= spec().seats.length || st.depth > 1.5) return;
        if (getPassengers().isEmpty()) exitAllowed = false;
        p.startRiding(this);
    }
    boolean wantsAmmo() { for (int i = 0; i < spec().arms.length; i++) if (ammo[i] < spec().arms[i].max()) return true; return false; }
    /** One part in n of everything it carries. */
    void supply(int n) { supply(n, true); }
    private void supply(int n, boolean big) { for (int i = 0; i < spec().arms.length; i++) if (big || spec().arms[i].what() != Ship.MAP && spec().arms[i].what() != Ship.TORPEDO) ammo[i] = Math.min(spec().arms[i].max(), ammo[i] + Math.max(1, spec().arms[i].max() / n)); }

    public void letOut(Player p, boolean force) {
        if (!hasPassenger(p)) return;
        if (seats.at(Seats.DRIVER) != p) { if (force || mayLeave(p)) p.stopRiding(); return; }
        if (!force && st.vel.len() > 4) return;
        exitAllowed = true;
        p.stopRiding();
    }

    /** The first place: where it is drawn, or inside the boat once she is under. */
    public V3 helm() { Ship.Spec k = spec(); return k.below != null && st.depth > 1.5 ? k.below : k.seats[0]; }
    public V3 eyeAt() { return Ship.at(st, eye == 1 ? spec().watch : helm()); }

    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        int i = seats.of(p);
        if (i < 0) { if (!hasPassenger(p)) return; i = spec().seats.length - 1; }
        boolean me = level().isClientSide() && p == viewer;
        V3 w = i == 0 ? (level().isClientSide() && viewer != null && !me ? Ship.at(st, helm()) : eyeAt()) : me && eye == 1 ? eyeAt() : Ship.at(st, spec().seats[Math.min(i, spec().seats.length - 1)]);
        move.accept(p, w.x, w.y - p.getEyeHeight(), w.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity p) {
        Vec3 on = st.sink > 0 || st.depth > 1 ? null : Doors.leave(this);
        if (on != null) return on;
        V3 w = Ship.at(st, spec().exit);
        double top = surface(w.x, w.z);
        return new Vec3(w.x, water(w.x, w.z) ? Math.max(ground(w.x, w.z), top - 0.6) : top, w.z);
    }

    // ===================================================================== tick
    @Override
    public void tick() {
        prevQ = st.q;
        super.tick();
        solid.tick();
        ALL.add(this);
        System.arraycopy(vis, 0, visOld, 0, COUNT);
        for (Entity e : getPassengers()) e.setAirSupply(e.getMaxAirSupply());                 // the hull keeps the sea out
        if (level().isClientSide()) {
            if (spec().carrier) shields();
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
            if (spec().type == Ship.SUB && st.depth > 0 && st.sink == 0) st.depth = Math.max(0, st.depth - 0.05);      // nobody at the helm: it blows its tanks
            restTicks = st.vel.len() < 0.05 && st.engine == 0 && st.sink == 0 && st.depth == 0 ? restTicks + 1 : 0;
            if (restTicks < 60 || tickCount % 4 == 0) simulate();
        }
        if (st.crash < crashSeen) crashSeen = st.crash;
        damage += Math.min(2, st.crash - crashSeen);
        crashSeen = st.crash;
        if (spec().type == Ship.CUSHION || ramp > 0 || rampOpen) ramp = Math.max(0, Math.min(1, ramp + (rampOpen && (spec().net != null || st.vel.len() < 3) ? 0.022 : -0.022)));
        if (st.vel.len() > 6 || st.sink > 0) { if (rampOpen && spec().net != null) Works.say(getControllingPassenger(), "net_fast"); rampOpen = false; }
        if (spec().net != null) Works.trawl(this, sl);
        if (spec().pool != null && tickCount % 40 == 0) Works.soak(this, sl);
        if (spec().carrier) { lifts(); if (tickCount % 20 == 1) anchor(sl); if (tickCount % 10 == 0 && st.sink == 0) Deck.call(this, sl); }
        weapons(sl);
        LashEntity.work(this);
        if (damage >= 1 || st.sink > 0) sink(sl);
        fillVis();
        for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]);
    }

    public void simulate() {
        if (solid().fuel.empty()) { in.engineOn = false; in.throttle = 0; }
        st.pos = new V3(getX(), getY(), getZ());
        int n = spec().lever ? 4 : 8;
        st.towed = solid.roped();
        for (int i = 0; i < n; i++) {
            Ship.step(st, in, 0.05 / n, this);
            if (!st.towed) continue;
            st.shape = loose(); st.omega = V3.ZERO;                            // nothing that bumps into a ship moves it, but a rope does: it pulls and turns
            solid.pull(this, i * 0.05 / n, 0.05 / n);
            st.yawRate = Math.max(-0.5, Math.min(0.5, st.yawRate + st.omega.y));
            st.shape = hullShape(); st.omega = V3.ZERO;
        }
        if (!st.finite()) { st.vel = V3.ZERO; st.pitch = st.roll = st.yawRate = 0; st.pos = new V3(getX(), getY(), getZ()); if (!Double.isFinite(st.yaw)) st.yaw = 0; }
        if (st.hit > 2.5 && level().isClientSide()) level().playLocalSound(getX(), getY(), getZ(), MonolithF35B.SND_TANK_HIT, SoundSource.NEUTRAL, (float) Math.min(1, st.hit / 8), spec().lever ? 0.5f : 1.1f, false);
        st.hit = 0;
        applyToEntity();
    }

    public void applyToEntity() {
        setPos(st.pos.x, st.pos.y, st.pos.z);
        setDeltaMovement(st.vel.x / 20, st.vel.y / 20, st.vel.z / 20);
        setYRot(st.q.mcYaw());
        setXRot(st.q.mcPitch());
    }

    @Override public void remove(RemovalReason why) {
        ALL.remove(this);
        if (why.shouldDestroy() && kept != Long.MIN_VALUE && level() instanceof ServerLevel l) { l.setChunkForced(net.minecraft.world.level.ChunkPos.getX(kept), net.minecraft.world.level.ChunkPos.getZ(kept), false); kept = Long.MIN_VALUE; }
        super.remove(why);
    }

    /** A carrier stays in the world when nobody is near: the pilots have to find their way back to it. */
    private long kept = Long.MIN_VALUE;
    private void anchor(ServerLevel l) {
        long k = chunkPosition().toLong();
        if (k == kept) return;
        l.setChunkForced(chunkPosition().x, chunkPosition().z, true);
        if (kept != Long.MIN_VALUE) l.setChunkForced(net.minecraft.world.level.ChunkPos.getX(kept), net.minecraft.world.level.ChunkPos.getZ(kept), false);
        kept = k;
    }
    /** What the trawl has brought up since it went down. */
    final java.util.Map<net.minecraft.world.item.Item, Integer> fish = new java.util.LinkedHashMap<>();

    /** Fire along the hull, a list to starboard, the bow goes up; then the sea closes over it. */
    private void sink(ServerLevel sl) {
        if (dying++ == 0) {
            st.sink = 0.001;
            exitAllowed = true;
            ejectPassengers();
            Strikes.pop(sl, position().add(0, spec().freeboard * 0.6, 0));
            if (!spec().lever) { sl.explode(this, getX(), getY() + 0.5, getZ(), spec().half > 1 ? 4f : 2.2f, Level.ExplosionInteraction.NONE); }
        }
        st.sink = Math.min(1, st.sink + (spec().lever ? 1 / 280.0 : 1 / 70.0));
        double l = spec().length();
        if (dying % (spec().lever ? 9 : 16) == 0) {
            V3 p = Ship.at(st, new V3((random.nextDouble() - 0.5) * spec().half, spec().freeboard, spec().nose + random.nextDouble() * l));
            sl.explode(this, p.x, p.y, p.z, spec().lever ? 2.5f : 1.2f, Level.ExplosionInteraction.NONE);
            sl.sendParticles(Fx.FLAME, true, true, p.x, p.y, p.z, 40, 1.5, 0.6, 1.5, 0.08);
        }
        if (dying % 2 == 0) for (int i = 0; i < (spec().lever ? 4 : 1); i++) {
            V3 p = Ship.at(st, new V3(0, spec().freeboard, spec().nose * 0.6 + i * l * 0.22));
            sl.sendParticles(i % 2 == 0 ? Fx.CAMPFIRE_SIGNAL_SMOKE : Fx.LARGE_SMOKE, true, true, p.x, p.y, p.z, 3, 1.2, 0.4, 1.8, 0.03);
        }
        if (dying < (spec().lever ? 300 : 75)) return;
        if (spec().lever) Strikes.blast(sl, position(), 1, this, null);
        discard();
    }

    // --------------------------------------------------------------- data sync
    /** Whoever is shown it for the first time gets it as it is, not as machines are born: he may sit at its controls already and would fly on with an empty tank. */
    @Override public void tell() { fillVis(); for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]); }
    public void fillVis() {
        float[] v = vis;
        v[QX] = (float) st.q.x; v[QY] = (float) st.q.y; v[QZ] = (float) st.q.z; v[QW] = (float) st.q.w;
        v[ENGINE] = (float) st.engine; v[THROTTLE] = (float) st.throttle; v[SPEED] = (float) st.speed(); v[DEPTH] = (float) st.depth; v[AIR] = (float) st.air; v[SINK] = (float) st.sink; v[DAMAGE] = (float) damage;
        v[AIM] = (float) aim.x; v[AIM + 1] = (float) aim.y; v[AIM + 2] = (float) aim.z; v[SHOTS] = shots; v[RAMP] = (float) ramp; v[GUARD] = guard ? 1 : 0; v[SILO] = silo; v[AFLOAT] = (float) st.afloat; v[YAWRATE] = (float) st.yawRate;
        for (int i = 0; i < 3; i++) v[AMMO + i] = ammo[i];
        v[LIFT] = (float) lift[0]; v[LIFT + 1] = (float) lift[1];
        if (locallyControlled || getControllingPassenger() == null) v[TURN] = (float) in.turn;
    }

    private void fromServer() {
        damage = entityData.get(SYNC[DAMAGE]); ramp = entityData.get(SYNC[RAMP]); shots = Math.round(entityData.get(SYNC[SHOTS])); st.sink = entityData.get(SYNC[SINK]); guard = entityData.get(SYNC[GUARD]) > 0.5f; silo = Math.round(entityData.get(SYNC[SILO]));
        for (int i = 0; i < 3; i++) ammo[i] = Math.round(entityData.get(SYNC[AMMO + i]));
        vis[GAZ] = entityData.get(SYNC[GAZ]); vis[GEL] = entityData.get(SYNC[GEL]); lift[0] = entityData.get(SYNC[LIFT]); lift[1] = entityData.get(SYNC[LIFT + 1]);
    }

    /** @param trusted false when the block came from a player's client: ammunition and damage are then ignored. */
    public void adopt(float[] v, boolean trusted) {
        float az = vis[GAZ], el = vis[GEL];
        System.arraycopy(v, 0, vis, 0, COUNT);
        if (!trusted) { vis[GAZ] = az; vis[GEL] = el; vis[LIFT] = (float) lift[0]; vis[LIFT + 1] = (float) lift[1]; }
        st.q = new Quat(v[QX], v[QY], v[QZ], v[QW]).normalize();
        V3 f = st.q.forward(), r = st.q.right();
        st.yaw = Math.atan2(-f.x, -f.z); st.pitch = Math.asin(Math.max(-1, Math.min(1, f.y))); st.roll = Math.asin(Math.max(-1, Math.min(1, r.y / Math.max(0.3, Math.cos(st.pitch)))));
        st.engine = v[ENGINE]; st.throttle = v[THROTTLE]; st.air = v[AIR]; st.depth = v[DEPTH]; st.afloat = v[AFLOAT]; st.yawRate = v[YAWRATE];
        aim = new V3(v[AIM], v[AIM + 1], v[AIM + 2]);
        if (aim.lenSq() < 1e-4) aim = f;
        if (!trusted) return;
        lift[0] = v[LIFT]; lift[1] = v[LIFT + 1];
        shots = Math.round(v[SHOTS]); st.sink = v[SINK]; damage = v[DAMAGE]; ramp = v[RAMP]; guard = v[GUARD] > 0.5f; silo = Math.round(v[SILO]);
        for (int i = 0; i < 3; i++) ammo[i] = Math.round(v[AMMO + i]);
    }

    public float vis(int i, float pt) { return visOld[i] + (vis[i] - visOld[i]) * pt; }

    public Quaternionf renderQuat(float pt) {
        Quat q = Quat.slerp(prevQ, st.q, pt);
        return new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w);
    }

    /** The captain's client owns the position, so ignore the server echo. */
    public void lerpTo(double x, double y, double z, float yr, float xr, int steps) { if (!locallyControlled) setPos(x, y, z); }

    // --------------------------------------------------------------- weapons
    public int arm() { return Math.max(0, Math.min(spec().arms.length - 1, Math.round(vis[ARM]))); }
    public Ship.Arm armed() { return spec().arms.length == 0 ? null : spec().arms[arm()]; }

    /** Azimuth from the turret's own axis (+ to the left) and elevation it can really take for that direction. */
    public double[] angles(int n, V3 dir) {
        Ship.Turret t = spec().turrets[n];
        V3 a = st.q.inv(dir.norm());
        double s = t.back() ? -1 : 1;
        return new double[]{Math.max(-t.arc(), Math.min(t.arc(), Math.atan2(-a.x * s, -a.z * s))), Math.max(-t.down(), Math.min(t.up(), Math.atan2(a.y, Math.hypot(a.x, a.z))))};
    }
    public V3 laid(int n, V3 dir) {
        double[] a = angles(n, dir); double s = spec().turrets[n].back() ? -1 : 1;
        return st.q.rot(new V3(-Math.sin(a[0]) * Math.cos(a[1]) * s, Math.sin(a[1]), -Math.cos(a[0]) * Math.cos(a[1]) * s));
    }
    public boolean bears(int n, V3 dir) { return laid(n, dir).dot(dir.norm()) > 0.995; }
    public V3 muzzle(int n, V3 dir) { return Ship.at(st, spec().turrets[n].at()).add(laid(n, dir).mul(spec().turrets[n].len())); }

    public void order(Player by, int what, int target, Vec3 at) {
        if (what == BOARD) { board(by); return; }
        if (st.sink > 0 || by != (what == LAUNCH ? seats.acts(Seats.GUNNER) : seats.acts(Seats.GUNNER) == by && getControllingPassenger() == null ? by : getControllingPassenger())) return;
        if (what == RAMP_KEY && spec().net != null) { if (!rampOpen && Works.depth(this) < 5) { Works.say(by, "net_shallow"); return; } rampOpen = !rampOpen; playSound(MonolithF35B.SND_SERVO, 1f, 0.6f); Works.say(by, rampOpen ? "net_down" : "net_up"); return; }
        if (what == RAMP_KEY) { if (spec().type == Ship.CUSHION && st.vel.len() < 3) { rampOpen = !rampOpen; playSound(MonolithF35B.SND_RAMP, 1.2f, 0.7f); } return; }
        if (what == GUARD_KEY) { guard = !guard; return; }
        Ship.Arm a = armed();
        int i = arm();
        if (what != LAUNCH || a == null || a.what() != Ship.TORPEDO || wait[i] > 0 || ammo[i] <= 0 || Jam.on(this) || !(level() instanceof ServerLevel sl)) return;
        Entity prey = target < 0 ? null : sl.getEntity(target);
        V3 f = st.q.forward(), from = Ship.at(st, spec().tubes[ammo[i] % spec().tubes.length]);
        ShellEntity.torpedo(sl, this, by, from, f, prey, at);
        ammo[i]--; wait[i] = a.pause(); shots++; silo = -1;
        sl.playSound(null, from.x, from.y, from.z, MonolithF35B.SND_ATGM, SoundSource.NEUTRAL, 1.2f, 0.5f);
    }

    private void weapons(ServerLevel sl) {
        for (int i = 0; i < 3; i++) if (wait[i] > 0) wait[i]--;
        boolean jam = Jam.on(this);
        missiles(sl, jam);
        // alongside a pier or at anchor the magazines fill up slowly
        if (st.vel.len() < 1 && wantsAmmo() && !isUnderFire() && Shells.free(this)) { if (++rearm % 200 == 0) supply(12, rearm % 1200 == 0); } else rearm = 0;
        Ship.Arm a = armed();
        int i = arm();
        if (seats.remote(Seats.GUNNER) != null) crewInputs();
        Player by = gunner() instanceof Player p ? p : null;
        if (a != null && by != null && vis[GUNFIRE] > 0.5f && !jam && ammo[i] > 0 && wait[i] == 0 && st.depth < 2 && (a.what() == Ship.GUN || a.what() == Ship.SALVO)) {
            boolean shot = false;
            for (int k = 0; k < a.turrets().length; k++) {
                int n = a.turrets()[(turn + k) % a.turrets().length];
                if (!bears(n, aim) || shot && a.what() == Ship.SALVO) continue;
                V3 d = laid(n, aim).add(new V3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).mul(a.spread())).norm();
                ShellEntity.launch(sl, this, muzzle(n, aim), d, a.kind(), a.kind() == ShellEntity.THERMO ? V3.ZERO : st.vel);
                shot = true;
                if (a.what() == Ship.SALVO) turn++;
            }
            if (shot) {
                ammo[i] = Math.max(0, ammo[i] - 1); wait[i] = a.pause();
                if (a.pause() > 2) shots++;
                if (tickCount % 20 == 0) Strikes.ticket(sl, getX() + aim.x * 170, getZ() + aim.z * 170);
            }
        }
        if (a != null && a.what() == Ship.WATER && by != null && vis[GUNFIRE] > 0.5f && !jam && tickCount % 2 == 0)
            for (int n : a.turrets()) if (bears(n, aim)) Works.stream(this, sl, muzzle(n, aim), laid(n, aim), Works.JET * 1.2, by);
        if (guard && !jam && (by != null || st.engine > 0.2 || tickCount % 2 == 0) && st.depth < 1) guard(sl, by);
    }

    /** Interceptors ready to go, and who already has one on the way. */
    private int quick = 16;
    private final java.util.Map<Integer, Integer> taken = new java.util.HashMap<>();
    private boolean isUnderFire() { return hurtAt > 0 && tickCount - hurtAt < 400; }
    private int hurtAt;

    /** The automatic guns and their missiles: anything that comes in low and fast, drones, aircraft of the other side. */
    private void guard(ServerLevel sl, Player by) {
        int gun = -1;
        for (int n = 0; n < spec().turrets.length; n++) if (spec().turrets[n].guard()) gun = n;
        if (gun < 0) return;
        String side = Sides.of(this);
        boolean rockets = spec().sam;
        if (rockets && quick < 16 && tickCount % 40 == 0) quick++;
        if (tickCount % 5 == 0 || threat != null && !threat.isAlive() || rockets && tickCount % 3 == 0) {
            threat = null;
            Entity next = null;
            double near = 1e9, first = 1e9;
            taken.values().removeIf(t -> t < tickCount);
            for (Entity e : sl.getEntities(this, getBoundingBox().inflate(rockets ? 260 : 190, 130, rockets ? 260 : 190), e -> e instanceof ShellEntity || e instanceof DroneEntity || e instanceof AircraftEntity || e instanceof HeliEntity)) {
                double d = e.distanceTo(this);
                if (e instanceof ShellEntity s) {
                    int k = s.kind();
                    if (s.vehicle() == this || s.friendOf(this) || !(ShellEntity.stoppable(k) || ShellEntity.strike(k)) || k == ShellEntity.HE) continue;
                    Vec3 v = s.flight(), to = position().subtract(s.position());
                    if (v.dot(to) < 0 || to.cross(v.normalize()).length() > spec().length() * 0.6 + 25) continue;               // not coming here
                    d *= 0.3;
                } else if (!e.isAlive() || side == null || !Sides.hostile(side, e) || e instanceof AircraftEntity j && j.st.onGround || e instanceof HeliEntity h && h.st.onGround) continue;
                if (d < near) { near = d; threat = e; }
                if (rockets && d < first && !taken.containsKey(e.getId()) && e.distanceTo(this) > 30) { first = d; next = e; }
            }
            if (next != null && quick > 0) {                                                               // the missiles of the Pantsir-M, one for everybody
                quick--;
                taken.put(next.getId(), tickCount + (next instanceof ShellEntity ? 22 : 60));
                V3 o = Ship.at(st, spec() == Ship.KARAKURT ? spec().turrets[1].at().add(new V3(0, 0.8, 0)) : spec().silos[Math.floorMod(quick, spec().silos.length)]);
                Vec3 to = next.position();
                ShellEntity.sam(sl, this, gunner(), o, new V3(to.x - o.x, to.y - o.y + 6, to.z - o.z).norm(), next, ShellEntity.TAMIR).from("ship");
                sl.playSound(null, o.x, o.y, o.z, MonolithF35B.SND_ATGM, SoundSource.NEUTRAL, 1.2f, 1f);
            }
        }
        if (threat == null) { vis[GAZ] *= 0.92f; vis[GEL] *= 0.92f; return; }
        Vec3 v = threat instanceof ShellEntity s ? s.flight() : threat.position().subtract(threat.xo, threat.yo, threat.zo);
        for (int n = 0; n < spec().turrets.length; n++) {
            if (!spec().turrets[n].guard()) continue;
            V3 o = Ship.at(st, spec().turrets[n].at());
            Vec3 at = threat instanceof ShellEntity ? threat.position() : threat.getBoundingBox().getCenter();
            double t = at.distanceTo(new Vec3(o.x, o.y, o.z)) / (ShellEntity.SPEED[ShellEntity.CANNON] / 20);
            at = at.add(v.scale(t));
            V3 d = new V3(at.x - o.x, at.y - o.y + 0.5 * 9.81 / 400 * t * t, at.z - o.z);
            if (!bears(n, d)) continue;
            double[] a = angles(n, d);
            vis[GAZ] = (float) a[0]; vis[GEL] = (float) a[1];
            double far = threat.distanceTo(this);
            if (far < 170) ShellEntity.launch(sl, this, muzzle(n, d), laid(n, d).add(new V3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).mul(0.006)).norm(), ShellEntity.CANNON, st.vel);
            if (tickCount % 3 == 0) sl.playSound(null, o.x, o.y, o.z, MonolithF35B.SND_HELI_CANNON, SoundSource.NEUTRAL, 1.1f, 1.25f);
            if (threat instanceof ShellEntity && far < 110 && random.nextDouble() < 0.075) { Strikes.pop(sl, threat.position()); threat.discard(); threat = null; return; }
        }
    }

    // --------------------------------------------------------------- cruise missiles by the map
    private void missiles(ServerLevel sl, boolean jam) {
        int i = mapArm();
        if (i < 0 || orders.isEmpty() || wait[i] > 0) return;
        if (jam || ammo[i] <= 0 || st.sink > 0) { orders.clear(); return; }
        int[] t = orders.poll();
        int gx = t[0], gz = t[1], n = Math.floorMod(ammo[i] - 1, spec().silos.length);
        sl.getChunk(gx >> 4, gz >> 4);
        double y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
        V3 from = Ship.at(st, spec().silos[n]), dir = spec().type == Ship.SUB ? st.q.forward().mul(0.25).add(new V3(0, 1, 0)) : new V3(0, 1, 0);
        if (st.depth > 1) from = new V3(from.x, surface(from.x, from.z) + 0.6, from.z);                                      // it breaks the surface over the tube
        if (spec().arms[i].key().equals("zircon")) ShellEntity.cruise(sl, this, ordered, from, dir, V3.ZERO, new Vec3(gx + 0.5, y, gz + 0.5), ShellEntity.MOSKIT).from("zircon"); else ShellEntity.cruise(sl, this, ordered, from, dir, V3.ZERO, new Vec3(gx + 0.5, y, gz + 0.5));
        ammo[i]--; wait[i] = spec().arms[i].pause(); shots++; silo = n;
        sl.playSound(null, from.x, from.y, from.z, MonolithF35B.SND_LAUNCH, SoundSource.NEUTRAL, 1f, 1.1f);
        for (int k = 0; k < 6; k++) sl.sendParticles(k % 2 == 0 ? Fx.CAMPFIRE_SIGNAL_SMOKE : Fx.CLOUD, true, true, from.x, from.y + 0.5, from.z, 14, 0.8, 0.5, 0.8, 0.12);
    }
    private Player ordered;
    private int mapArm() { for (int i = 0; i < spec().arms.length; i++) if (spec().arms[i].what() == Ship.MAP) return i; return -1; }
    public boolean hasMap() { return mapArm() >= 0; }
    @Override public int mapMin() { return 160; }
    @Override public int mapMax() { return mapArm() < 0 ? 0 : 6000; }
    @Override public int mapRounds() { return mapArm() < 0 ? 0 : ammo[mapArm()]; }
    @Override public boolean mapReady() { return mapArm() >= 0 && st.sink == 0 && st.depth < 40 && !Jam.on(this); }
    @Override public double mapReload() { return 0; }
    @Override public V3 mapNose() { return st.q.forward(); }
    @Override public String mapAmmo() { return mapArm() < 0 ? "w_kalibr" : "w_" + spec().arms[mapArm()].key(); }
    @Override public void mapFire(Player by, int[] xz) {
        if (!mapReady() || by != seats.acts(Seats.GUNNER)) return;
        orders.clear(); ordered = by;
        for (int i = 0; i + 1 < xz.length && orders.size() < mapRounds(); i += 2) {
            double d = Math.hypot(xz[i] - getX(), xz[i + 1] - getZ());
            if (d > mapMin() * 0.9 && d < mapMax() * 1.02) orders.add(new int[]{xz[i], xz[i + 1]});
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
        boolean known = l.hasChunk(bx >> 4, bz >> 4);
        int y = known ? l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) : (int) Math.round(getY() + st.depth);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(bx, y - 1, bz);
        boolean wet = l.getFluidState(p).is(FluidTags.WATER) || !known;
        double bottom = y;
        if (wet) { int d = 0, most = spec().dive > 0 ? 84 : 14; while (d < most && known && l.getBlockState(p).getCollisionShape(l, p).isEmpty()) { p.move(0, -1, 0); d++; } bottom = known ? p.getY() + 1 : y - most; }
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
        if (amount < (spec().lever ? 6 : 2) || source.getEntity() == this) return false;
        damage += amount / spec().toughness;
        hurtAt = tickCount;
        return true;
    }

    /** A point of the world in the frame of the hull, zero at the waterline. */
    public V3 inside(Vec3 p) { return st.q.inv(new V3(p.x - getX(), p.y - getY(), p.z - getZ())); }

    /** Where a segment meets the hull, as a fraction along it, or -1. */
    public double traceHull(Vec3 from, Vec3 to) {
        V3 a = inside(from), b = inside(to);
        Vec3 p = new Vec3(a.x, a.y, a.z), q = new Vec3(b.x, b.y, b.z);
        double best = -1, len = Math.max(1e-6, q.distanceTo(p));
        for (double[] k : spec().box) {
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
        for (double[] k : spec().box) {
            double x = Math.max(0, Math.max(k[0] - a.x, a.x - k[3])), y = Math.max(0, Math.max(k[1] - a.y, a.y - k[4])), z = Math.max(0, Math.max(k[2] - a.z, a.z - k[5]));
            best = Math.min(best, Math.sqrt(x * x + y * y + z * z));
        }
        return best;
    }

    public void shellHit(int k) {
        double d = switch (k) {
            case ShellEntity.MG -> 0.0003; case ShellEntity.HMG -> 0.0012; case ShellEntity.CANNON, ShellEntity.FLAK, ShellEntity.DART -> 0.004; case ShellEntity.ROCKET, ShellEntity.THERMO -> 0.035; case ShellEntity.MOSKIT, ShellEntity.CRUISE -> 0.32;
            case ShellEntity.TORPEDO -> 0.72; case ShellEntity.GMLRS, ShellEntity.ATACMS -> 0.16;
            default -> 0.085;
        };
        damage += d * 5200 / spec().toughness * (spec().lever ? 1 : 0.6);
        hurtAt = tickCount;
        playSound(MonolithF35B.SND_TANK_HIT, k == ShellEntity.MG ? 0.2f : 0.9f, spec().lever ? 0.7f : 1.1f);
    }

    /** The first one a segment runs into. */
    static ShellEntity.Hit trace(Level l, Vec3 from, Vec3 to, Entity ignore, ShellEntity.Hit before) {
        double len = Math.max(1e-6, from.distanceTo(to)), best = before == null ? 2 : before.at().distanceTo(from) / len;
        for (ShipEntity e : ALL) {
            if (e == ignore || e.level() != l || e.isRemoved() || e.position().distanceToSqr(from) > (len + 10 + e.spec().length() * 0.6) * (len + 10 + e.spec().length() * 0.6)) continue;
            double t = e.traceHull(from, to);
            if (t >= 0 && t < best) { best = t; before = new ShellEntity.Hit(from.lerp(to, t), e, 0); }
        }
        return before;
    }

    /** A blast near by, wherever along the hull that is. */
    static void blast(Level l, Vec3 at, double reach, double k) {
        for (ShipEntity e : ALL) if (e.level() == l && !e.isRemoved()) { double d = e.away(at); if (d < reach) { e.damage += k * (1 - d / reach) * Math.min(3, 5200 / e.spec().toughness); e.hurtAt = e.tickCount; } }
    }
    /** Ships of a level, for torpedoes and radars. */
    static List<ShipEntity> near(Level l, Vec3 at, double r) { return ALL.stream().filter(e -> e.level() == l && !e.isRemoved() && e.position().distanceToSqr(at) < r * r).toList(); }

    @Override public Hold hold() { return spec() == Ship.ZUBR ? Hold.ZUBR : null; }
    /**
     * What wheels and tracks stand on, in the frame of the ship; NaN where there is no deck. A ship with a hold has its floor for a deck, and its ramp
     * while that is down: without this a tank that drives in by itself rests on its belly, half a block inside the plates.
     */
    public double deckAt(double x, double z) { return deckAt(x, z, 99); }
    /** @param y how high the machine itself is: one may stand on the flight deck, on a platform or in the hangar under both */
    public double deckAt(double x, double z, double y) {
        if (spec().carrier) {
            int i = liftAt(x, z, 0);
            if (i >= 0) { double top = liftTop(i); return y < top - 1.5 ? PIT : top; }
            if (y < HANGAR[3] && x > HANGAR[0] - 0.4 && x < HANGAR[1] + 0.4 && z > HANGAR[4] - 0.4 && z < HANGAR[5] + 0.4) return HANGAR[2];
        }
        Hold h = hold();
        if (h != null && Math.abs(x) < h.half() - 0.1) {
            double in = (z - h.edge()) * -h.out(), foot = Math.abs(h.mouth() - h.edge());             // how far inside the sill, and how long the ramp is
            if (in >= 0 && in < DECK_DEEP) return h.floor();
            if (in < 0 && in > -foot && ramp > 0.9) return h.floor() * (1 + in / foot);                   // the ramp comes down to the level the ship stands on
        }
        return spec().deck == null ? Double.NaN : spec().deck.applyAsDouble(x, z);
    }
    private static final double DECK_DEEP = 44.4;
    public boolean decked() { return spec().deck != null || hold() != null; }
    @Override public boolean holdOpen() { return ramp > 0.97; }

    // =============================================================== shared physics
    private final Solid solid = new Solid(this);
    private com.monolith.f35b.physics.Body.Shape shape;
    @Override public Solid solid() { return solid; }
    @Override public com.monolith.f35b.physics.Rigid rigid() { return st; }
    @Override public com.monolith.f35b.physics.Body.Shape hullShape() {
        if (shape == null) { double m = spec().mass > 0 ? spec().mass : spec().lever ? 5e5 : spec() == Ship.JETSKI ? 420 : 22000, i = spec().mass > 0 ? m * spec().length() * spec().length() / 12 : m * 60; shape = new com.monolith.f35b.physics.Body.Shape(m, new V3(i, i, i), spec().box, 0, 0, true); }
        return shape;
    }
    private com.monolith.f35b.physics.Body.Shape loose;
    private com.monolith.f35b.physics.Body.Shape loose() { if (loose == null) { var h = hullShape(); loose = new com.monolith.f35b.physics.Body.Shape(h.mass(), h.inertia(), h.boxes(), h.air(), h.leak(), false); } return loose; }
    @Override public boolean own() { return locallyControlled; }
    /** What the server last said of it, taken at once: for the game that sits down at the controls of a machine that has not yet lived a tick here, and would drive it off as all machines are born, nose to the north. */
    public void heard() { float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]); if (v[QX] == 0 && v[QY] == 0 && v[QZ] == 0 && v[QW] == 0) return; adopt(v, true); prevQ = st.q; }
    @Override public void harm(double share) { damage += share * (spec().lever ? 0.15 : 0.6); }
    @Override public net.minecraft.world.entity.InterpolationHandler getInterpolation() { return solid == null ? null : solid.glide; }
    @Override public boolean flies() { return true; }
}
