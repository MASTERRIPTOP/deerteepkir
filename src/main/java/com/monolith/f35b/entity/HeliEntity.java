package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.HeliModel;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** A helicopter: Ka-52, Mi-24, AH-64 or RAH-66. The bridge between {@link HeliModel} and the world. */
public class HeliEntity extends Entity implements MonolithVehicle, Guide, Carrier, HeliModel.World, Holder, Seats.Host {
    public static final int QX = 0, QY = 1, QZ = 2, QW = 3, ROTOR = 4, ENGINE = 5, COLL = 6, GEAR = 7, TILT_X = 8, TILT_Z = 9,
            AIM = 10, GUNFIRE = 13, SHOTS = 14, WEAPON = 15, DOOR = 16, STRUT = 17, CRASH = 20, N30 = 21, NS8 = 22, NATGM = 23,
            DAMAGE = 24, TOUCHES = 25, TOUCH_VS = 26,
            BAY = 27, FLARES = 28, DECOY = 29, TROOPS = 30, OUT = 31, CABIN = 32, COUNT = 33;
    /** Orders that travel with the trigger: flares, and the squad out or back in. */
    public static final int FLARE = 100, ORDER = 101;

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] SYNC = new EntityDataAccessor[COUNT];
    static {
        for (int i = 0; i < COUNT; i++) SYNC[i] = SynchedEntityData.defineId(HeliEntity.class, EntityDataSerializers.FLOAT);
    }

    private static final Seats.Sync CREW = Seats.ids(HeliEntity.class, 20);
    private final Seats seats = new Seats(this, CREW);
    private int[] roles;
    /** Client: the one who watches here, when he is the weapon operator and has his eye at the sight. */
    public Entity viewer;

    public static Consumer<HeliEntity> clientFly, clientEffects;

    public final float[] vis = new float[COUNT], visOld = new float[COUNT];
    public final HeliModel.State st = new HeliModel.State();
    public final HeliModel.Input in = new HeliModel.Input();
    /** Sent for a sunken machine with nobody aboard: it goes where this says, tick by tick, and is no machine to climb into or to keep. */
    public Rescue.Flight script;
    @Override public boolean shouldBeSaved() { return script == null && super.shouldBeSaved(); }
    public Quat prevQ = Quat.ID;
    public boolean locallyControlled, exitAllowed, hatchWanted;
    /** 0 pilot's seat, 1 outside, 2 through the sight. Client only. */
    public int eye;
    public int shots, weapon;
    public double hatch, damage;
    public V3 aim = new V3(0, 0, -1);
    public final int[] ammo;
    /** Weapon bay doors, 0 shut. The pilot's client moves them. */
    public double bay;
    /** The server's: flare salvoes left, ticks the last one still burns, soldiers aboard and outside, cabin doors. */
    public int flares, decoy, troops, out;
    public double cabin;
    public boolean orderOut;
    public float spin, spinOld;
    private double crashSeen;
    private int cooldown;

    private UUID boarding;
    private int hatchHold, restTicks, grace;
    private List<SoldierEntity> squad = List.of();

    public HeliEntity(EntityType<? extends HeliEntity> type, Level level, HeliModel.Spec spec) {
        super(type, level);
        st.spec = spec;
        ammo = spec.max.clone(); flares = spec.flares; troops = spec.troops;
        blocksBuilding = true;
        noPhysics = true;
        vis[QW] = visOld[QW] = 1; vis[GEAR] = visOld[GEAR] = 1; vis[AIM + 2] = visOld[AIM + 2] = -1;
        if (!level.isClientSide()) { for (int i = 0; i < 3; i++) entityData.set(SYNC[N30 + i], (float) ammo[i]); entityData.set(SYNC[FLARES], (float) flares); entityData.set(SYNC[TROOPS], (float) troops); }
        setBoundingBox(makeBoundingBox(position()));
    }

    public HeliModel.Spec spec() { return st.spec; }

    // ===================================================================== data
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        for (int i = 0; i < COUNT; i++) b.define(SYNC[i], i == QW || i == GEAR ? 1f : i == AIM + 2 ? -1f : 0f);
        Seats.define(b, CREW);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) { solid().fuel.set(n.getDoubleOr("tank", 1)); solid().load(n); solid().moored(n.getStringOr("moored", ""));
        damage = n.getDoubleOr("damage", 0);
        for (int i = 0; i < 3; i++) ammo[i] = n.getIntOr("ammo" + i, spec().max[i]);
        flares = n.getIntOr("flares", spec().flares); troops = n.getIntOr("troops", spec().troops); orderOut = n.getBooleanOr("order_out", false);
        st.q = new Quat(n.getDoubleOr("qx", 0), n.getDoubleOr("qy", 0), n.getDoubleOr("qz", 0), n.getDoubleOr("qw", 1)).normalize();
        st.pos = new V3(getX(), getY(), getZ());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) { o.putDouble("tank", solid().fuel.left()); solid().save(o); o.putString("moored", solid().moored());
        o.putDouble("damage", damage);
        o.putInt("flares", flares); o.putInt("troops", troops); o.putBoolean("order_out", orderOut);
        for (int i = 0; i < 3; i++) o.putInt("ammo" + i, ammo[i]);
        o.putDouble("qx", st.q.x); o.putDouble("qy", st.q.y); o.putDouble("qz", st.q.z); o.putDouble("qw", st.q.w);
    }

    // ================================================================ behaviour
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean canAddPassenger(Entity p) { return getPassengers().size() < Math.min(seats.count(), seatsLeft()); }

    // ===================================================================== crew
    @Override public Seats seats() { return seats; }
    @Override public V3 place(int seat) { V3[] s = spec().seats; return seat <= 0 || s.length == 0 ? HeliModel.at(st, spec().eye) : HeliModel.at(st, s[seat == 1 ? 0 : Math.max(1, Math.min(s.length - 1, s.length + 1 - seat))]); }
    /** Pilot, the weapon operator beside or in front of him, and the cabin. */
    @Override public int[] roles() {
        if (roles == null) {
            int n = Math.min(20, 1 + spec().seats.length);
            int[] r = new int[n];
            for (int i = 0; i < n; i++) r[i] = i == 0 ? Seats.DRIVER : i == 1 ? Seats.GUNNER : Seats.RIDER;
            roles = r;
        }
        return roles;
    }
    @Override public String seatName(int seat) { return seat == 0 ? "pilot" : seat == 1 ? "operator" : "rider"; }
    @Override public boolean busy() { return !st.onGround || st.vel.len() > 1.5; }
    @Override public void stepOut(Player p) { if (seats.roleOf(p) != Seats.DRIVER && mayLeave(p)) p.stopRiding(); }
    @Override protected void addPassenger(Entity p) { super.addPassenger(p); seats.board(p); if (seats.of(p) > 1) knock = 30; }
    /** Ticks the sliding doors stay open for somebody who has just got in or out. */
    private int knock;
    private int lastSeat;
    @Override protected void removePassenger(Entity p) { lastSeat = seats.of(p); if (lastSeat > 1) knock = 30; seats.left(p); super.removePassenger(p); }
    /** Whoever works the weapons. */
    public LivingEntity gunner() { return seats.acts(Seats.GUNNER) instanceof LivingEntity le ? le : getControllingPassenger(); }
    /**
     * Where the sight has to be pointed so that this weapon lands on that spot: the computer takes out the drop and the machine's own
     * movement; a missile just rides the beam.
     */
    public V3 solve(Vec3 at, int weapon) {
        HeliModel.Spec k = spec();
        weapon = Math.max(0, Math.min(2, weapon));
        boolean dumb = weapon < 2 && k.kinds[weapon] != ShellEntity.SAM;
        V3 o = weapon == 0 ? HeliModel.at(st, k.gun) : weapon == 1 ? HeliModel.at(st, 0, k.rockets[0].y, k.rockets[0].z) : sightOrigin();
        V3 d = new V3(at.x - o.x, at.y - o.y, at.z - o.z);
        if (d.lenSq() < 1e-6) return st.q.forward();
        double fall = !dumb ? 0 : weapon == 0 ? 1 : 0.35, time = d.len() / ShellEntity.SPEED[k.kinds[weapon]];
        return (!dumb ? d : d.sub(st.vel.mul(time)).add(new V3(0, 0.5 * 9.81 * fall * time * time, 0))).norm();
    }
    @Override public boolean dismountsUnderwater() { return false; }
    /** The door rules are for the pilot; passengers step off when the machine is on the ground or nobody is flying it. */
    @Override public boolean mayLeave() { return exitAllowed; }
    @Override public boolean mayLeave(Entity who) { return who == seats.at(Seats.DRIVER) ? exitAllowed : hold() != null || st.vel.len() < 4 && getY() - spec().cg - surface(getX(), getZ()) < 3 || !(seats.at(Seats.DRIVER) instanceof Player); }
    /** Pilot, second crew member, and whatever the squad has left of the cabin. */
    int seatsLeft() { return 1 + Math.min(1, spec().seats.length) + Math.max(0, spec().seats.length - 1 - troops - out); }
    /** Only the pilot flies it. */
    @Override public LivingEntity getControllingPassenger() { return seats.at(Seats.DRIVER) instanceof LivingEntity le ? le : null; }
    public boolean isFlyingVehicle() { return true; }

    protected AABB makeBoundingBox(Vec3 at) {
        return new AABB(at.x - 3.6, at.y - (st == null ? 1.7 : st.spec.cg), at.z - 3.6, at.x + 3.6, at.y + 1.2, at.z + 3.6);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (script != null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (Shells.load(this, player, hand)) return InteractionResult.SUCCESS;
        if (held.is(Items.TNT) && Shells.free(this) && (ammo[0] < spec().max[0] || ammo[1] < spec().max[1] || ammo[2] < spec().max[2] || flares < spec().flares)) {      // resupply in the field
            if (!level().isClientSide()) {
                for (int i = 0; i < 3; i++) ammo[i] = Math.min(spec().max[i], ammo[i] + spec().crate[i]);
                flares = Math.min(spec().flares, flares + 3);
                if (!player.hasInfiniteMaterials()) held.shrink(1);
                playSound(MonolithF35B.SND_TANK_LOAD, 0.8f, 1f);
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(Items.BREAD) && troops + out < spec().troops) {                    // a replacement for a fallen soldier
            if (!level().isClientSide()) { troops++; if (!player.hasInfiniteMaterials()) held.shrink(1); }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            if (spec().troops == 0) return InteractionResult.PASS;
            if (!level().isClientSide()) order();
            return InteractionResult.SUCCESS;
        }
        if (!getPassengers().isEmpty()) {
            if (player.getVehicle() == this || getPassengers().size() >= Math.min(seats.count(), seatsLeft())) return InteractionResult.PASS;
            if (!level().isClientSide()) player.startRiding(this);
            return InteractionResult.SUCCESS;
        }
        if (!level().isClientSide()) boarding = player.getUUID();
        return InteractionResult.SUCCESS;
    }

    /** A hand on the ramp from outside. */
    void rampAsked(boolean down) { rampWanted = down; }
    private void boarding() {
        if (boarding != null) {
            Player p = level().getPlayerByUUID(boarding);
            if (p == null || p.isPassenger() || p.distanceToSqr(this) > 24 * 24) boarding = null;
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
        if (!force && (!st.onGround || st.vel.len() > 1.5)) return;
        exitAllowed = true;
        hatchHold = 40;
        p.stopRiding();
    }

    /** The stabilised ball under the nose: origin of the sight picture and of the guidance beam. */
    public V3 sightOrigin() { return HeliModel.at(st, spec().sight); }
    public V3 sightDir() { return aim.norm(); }

    public V3 eyeAt() { return eye == 2 ? sightOrigin() : eye == 1 ? st.pos.add(new V3(0, 4.6, 0)) : HeliModel.at(st, spec().eye); }

    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        if (!hasPassenger(p)) return;
        int i = seats.of(p);
        V3 w = i <= 0 ? (level().isClientSide() && viewer != null && p != viewer ? HeliModel.at(st, spec().eye) : eyeAt()) : level().isClientSide() && p == viewer && eye == 2 ? sightOrigin() : HeliModel.at(st, spec().seats[i == 1 ? 0 : Math.max(1, spec().seats.length + 1 - i)]);
        move.accept(p, w.x, w.y - p.getEyeHeight(), w.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity p) {
        Vec3 in = Doors.leave(this);
        if (in != null) return in;
        int i = lastSeat;
        V3 e = spec().exit;
        if (i > 1) e = spec().ramp > 0 ? new V3(i % 2 == 0 ? -0.7 : 0.7, 0, spec().ramp + 0.8) : new V3(i % 2 == 0 ? -2.4 : 2.4, 0, spec().side);
        V3 w = st.pos.add(st.q.right().mul(e.x)).sub(st.q.forward().mul(e.z));
        double x = w.x, z = w.z;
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
        if (cooldown > 0) cooldown--;
        spinOld = spin;
        spin += vis[ROTOR] * 1.62f;                           // five turns a second
        if (spin > 6283.1853f) { spin -= 6283.1853f; spinOld -= 6283.1853f; }

        if (level().isClientSide()) {
            if (locallyControlled && clientFly != null) {
                clientFly.accept(this);
                fromServer();
                damage = entityData.get(SYNC[DAMAGE]);
                st.tailOut = tailShot();
                fillVis();
            } else {
                float[] v = new float[COUNT];
                for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]);
                adopt(solid.follow.late(v), true);
                solid.look();
            }
            if (clientEffects != null) clientEffects.accept(this);
        } else {
            crew();
            seats.sweep();
            Player op = seats.remote(Seats.GUNNER);
            boolean live = op != null && seats.held(Seats.GUN, Seats.LIVE);
            if (live) {                                                    // the operator's sight, weapon and trigger
                weapon = Math.max(0, Math.min(2, seats.chosen(Seats.GUN)));
                aim = solve(seats.spot(Seats.GUN), weapon);
                vis[GUNFIRE] = seats.held(Seats.GUN, Seats.FIRE) && weapon == 0 ? 1 : 0;
            } else if (op != null) vis[GUNFIRE] = 0;
            if (script != null && getControllingPassenger() == null) { script.fly(this); if (isRemoved()) return; if (!live) vis[GUNFIRE] = 0; }
            else if (getControllingPassenger() == null) {
                boarding();
                in.fwd = in.side = in.up = in.yaw = 0; in.engineOn = in.manual = in.gearUp = false; in.heading = st.heading();
                if (!live) vis[GUNFIRE] = 0;
                else if (vis[GUNFIRE] > 0.5f && !Jam.on(this) && ammo[0] > 0 && tickCount % spec().gunEvery == 0) { ammo[0]--; shoot(muzzle(), spec().gunArc, spec().kinds[0], spec().gunSpread); }
                // a parked machine on solid ground costs nothing
                restTicks = !live && st.vel.len() < 0.02 && st.omega.len() < 0.01 && st.onGround && st.rotor < 0.01 ? restTicks + 1 : 0;
                if (solid().adrift()) { st.vel = V3.ZERO; st.omega = V3.ZERO; } else if (restTicks < 30 || solid().riding() || tickCount % 20 == 0) simulate();
            } else if (vis[GUNFIRE] > 0.5f && !Jam.on(this) && ammo[0] > 0 && tickCount % spec().gunEvery == 0) {
                ammo[0]--;
                shoot(muzzle(), spec().gunArc, spec().kinds[0], spec().gunSpread);
            }
            if (st.crash < crashSeen) crashSeen = st.crash;
            damage += Math.min(2, st.crash - crashSeen);
            crashSeen = st.crash;
            chop();
            st.tailOut = tailShot();
            fillVis();
            for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]);
            if (damage >= 1) explode();
        }
    }

    /** A machine with a tail rotor loses it before it falls apart. */
    public boolean tailShot() { return spec().tail != null && damage >= 0.78; }

    public void simulate() {
        if (solid.lashed()) return;                                       // somebody else's problem, see LashEntity
        st.pos = new V3(getX(), getY(), getZ());
        st.ready = level().isClientSide() ? com.monolith.f35b.physics.Ahead.ready(level(), st.pos.x, st.pos.z, st.vel.x, st.vel.z, st.ready) : 1;
        Arrays.fill(known, false);
        solid.begin(this::ground);
        if (solid.stalled()) in.engineOn = false;
        for (int i = 0; i < 4; i++) { HeliModel.step(st, in, 0.0125, this); solid.step(0.0125, i); }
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
        v[ROTOR] = (float) st.rotor; v[ENGINE] = (float) st.engine; v[COLL] = (float) st.collective; v[GEAR] = (float) st.gear;
        v[TILT_X] = (float) st.tiltX; v[TILT_Z] = (float) st.tiltZ;
        v[AIM] = (float) aim.x; v[AIM + 1] = (float) aim.y; v[AIM + 2] = (float) aim.z;
        v[SHOTS] = shots; v[WEAPON] = weapon; v[DOOR] = (float) hatch; v[CRASH] = (float) st.crash; v[DAMAGE] = (float) damage;
        v[TOUCHES] = st.touches; v[TOUCH_VS] = (float) st.touchVs;
        for (int i = 0; i < 3; i++) { v[STRUT + i] = (float) st.strut[i]; v[N30 + i] = ammo[i]; }
        v[BAY] = (float) bay; v[FLARES] = flares; v[DECOY] = decoy; v[TROOPS] = troops; v[OUT] = out; v[CABIN] = (float) cabin;
    }

    private void fromServer() {
        if (seats.remote(Seats.GUNNER) != null) {                                   // the sight is somebody else's: the server says where it looks
            aim = new V3(entityData.get(SYNC[AIM]), entityData.get(SYNC[AIM + 1]), entityData.get(SYNC[AIM + 2]));
            if (aim.lenSq() < 1e-4) aim = st.q.forward();
            weapon = Math.round(entityData.get(SYNC[WEAPON])); shots = Math.round(entityData.get(SYNC[SHOTS])); vis[GUNFIRE] = entityData.get(SYNC[GUNFIRE]);
        }
        for (int i = 0; i < 3; i++) ammo[i] = Math.round(entityData.get(SYNC[N30 + i]));
        flares = Math.round(entityData.get(SYNC[FLARES])); decoy = Math.round(entityData.get(SYNC[DECOY]));
        troops = Math.round(entityData.get(SYNC[TROOPS])); out = Math.round(entityData.get(SYNC[OUT])); cabin = entityData.get(SYNC[CABIN]);
    }

    /** @param trusted false when the block came from a player's client: ammunition and damage are then ignored. */
    public void adopt(float[] v, boolean trusted) {
        boolean mine = trusted || seats.remote(Seats.GUNNER) == null;                // an operator of his own reports to the server himself
        float fire = vis[GUNFIRE];
        System.arraycopy(v, 0, vis, 0, COUNT);
        st.q = new Quat(v[QX], v[QY], v[QZ], v[QW]).normalize();
        st.rotor = v[ROTOR]; st.engine = v[ENGINE]; st.collective = v[COLL]; st.gear = v[GEAR]; st.tiltX = v[TILT_X]; st.tiltZ = v[TILT_Z];
        if (mine) {
            aim = new V3(v[AIM], v[AIM + 1], v[AIM + 2]);
            if (aim.lenSq() < 1e-4) aim = st.q.forward();
            shots = Math.round(v[SHOTS]); weapon = Math.round(v[WEAPON]);
        } else vis[GUNFIRE] = fire;
        hatch = v[DOOR]; st.crash = v[CRASH];
        st.touches = Math.round(v[TOUCHES]); st.touchVs = v[TOUCH_VS];
        for (int i = 0; i < 3; i++) st.strut[i] = v[STRUT + i];
        st.onGround = v[STRUT] > 0 || v[STRUT + 1] > 0 || v[STRUT + 2] > 0;
        bay = v[BAY];
        if (trusted) { damage = v[DAMAGE]; flares = Math.round(v[FLARES]); decoy = Math.round(v[DECOY]); troops = Math.round(v[TROOPS]); out = Math.round(v[OUT]); cabin = v[CABIN]; for (int i = 0; i < 3; i++) ammo[i] = Math.round(v[N30 + i]); }
    }

    public float vis(int i, float pt) { return visOld[i] + (vis[i] - visOld[i]) * pt; }

    // --------------------------------------------------------------- weapons
    private void shoot(V3 from, double[] arc, int type, double spread) {
        if (!(level() instanceof ServerLevel sl)) return;
        if (spec().water) { Works.rain(this, sl); return; }
        V3 d = HeliModel.limited(st, aim, arc[0], arc[1], arc[2]);
        d = d.add(new V3(sl.random.nextGaussian(), sl.random.nextGaussian(), sl.random.nextGaussian()).mul(spread));
        ShellEntity.launch(sl, this, from, d, type, st.vel);
    }

    /** Mouth of the gun, wherever it points at the moment. */
    public V3 muzzle() {
        double[] a = spec().gunArc;
        return HeliModel.at(st, spec().gun).add(HeliModel.limited(st, aim, a[0], a[1], a[2]).mul(spec().barrel));
    }

    /** The water bomber hangs its hose into a lake: twelve seconds to fill the tank. */
    private void tank(ServerLevel sl) {
        if (ammo[0] >= spec().max[0] || tickCount % 5 != 0 || st.vel.len() > 6 || vis[GUNFIRE] > 0.5f) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 9; i++) if (sl.getFluidState(p.set(getBlockX(), (int) Math.floor(getY() - spec().cg) - i, getBlockZ())).is(net.minecraft.tags.FluidTags.WATER)) {
            ammo[0] = Math.min(spec().max[0], ammo[0] + 2);
            if (seats.at(Seats.DRIVER) instanceof Player d) Works.say(d, "water_in", ammo[0]);
            if (tickCount % 20 == 0) sl.playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.BUCKET_FILL, net.minecraft.sounds.SoundSource.NEUTRAL, 1f, 0.6f);
            return;
        }
    }
    /** Rocket or missile; the server counts rounds and time. */
    public void launch(int weapon, Entity prey, Vec3 spot) {
        HeliModel.Spec k = spec();
        if (weapon < 1 || weapon > 2 || cooldown > 0 || ammo[weapon] <= 0 || k.bays && bay < 0.85 || !(level() instanceof ServerLevel sl)) return;
        int type = k.kinds[weapon];
        if (prey != null && (!prey.isAlive() || prey == this || prey.distanceTo(this) > 520)) prey = null;
        if (type == ShellEntity.SAM && prey == null) return;
        int left = --ammo[weapon];
        if (seats.remote(Seats.GUNNER) != null) shots++;                              // the pilot's side counts its own
        cooldown = type == ShellEntity.ROCKET ? 1 : type == ShellEntity.ATGM ? 24 : 10;
        V3[] rack = weapon == 1 ? k.rockets : k.missiles;
        V3 from = HeliModel.at(st, rack[left % rack.length]);
        if (type == ShellEntity.JAVELIN) ShellEntity.hellfire(sl, this, from, HeliModel.limited(st, aim, 0.2, 0.3, 0.2), st.vel, prey, spot);
        else if (type == ShellEntity.SAM) ShellEntity.sam(sl, this, gunner(), from, HeliModel.limited(st, aim, k.podArc[0], k.podArc[1], k.podArc[2]), prey).from("jet");
        else shoot(from, k.podArc, type, type == ShellEntity.ROCKET ? 0.007 : 0);
    }

    /** Flares: a missile on its way may go for them instead. */
    public void flare() {
        if (flares <= 0 || decoy > 20) return;
        flares--;
        decoy = 60;
    }
    /** Chance that a missile falls for the flares. The big one from the S-400 looks with a radar. */
    public double lure(int kind) { return kind == ShellEntity.SAM4 ? 0.45 : 0.85; }
    /** Share of the usual range at which a radar picks it up; open doors spoil the shape. */
    public double echo() { return spec().radar * (bay > 0.1 ? 1.7 : 1); }

    // ================================================================== the squad
    public boolean friend(Entity e) { return e instanceof SoldierEntity s && (getUUID().equals(s.home) || s.side != null && s.side.equals(Sides.of(this))); }

    /** Mi-26: the ramp is down because somebody asked for it. */
    private boolean rampWanted;
    @Override public Hold hold() { return spec().ramp <= 0 ? null : spec() == HeliModel.MI26 ? Hold.MI26 : Hold.CH47; }
    @Override public boolean holdOpen() { return st.onGround && cabin >= 1; }
    public void order() {
        if (!spec().doors()) return;
        if (spec().ramp > 0 || spec().slide > 0) rampWanted = !rampWanted;
        if (spec().troops == 0) return;
        orderOut = !(orderOut && (out > 0 || grace > 0)) && troops > 0;
        grace = 0;
    }

    private boolean low() { return st.vel.len() < 1.6 && getY() - spec().cg - surface(getX(), getZ()) < 3.2; }

    @Override public double lane(int i) { return i % 2 == 0 ? -1 : 1; }
    @Override public boolean squadOut() { return orderOut || !st.onGround; }
    @Override public double open() { return cabin; }
    @Override public int walk() { return 20; }
    @Override public double stoop() { return 0.62; }
    @Override public void seat(SoldierEntity s) { troops = Math.min(spec().troops, troops + 1); s.discard(); }
    @Override public Vec3 foot(double lane) {
        V3 p = spec().ramp > 0 ? HeliModel.at(st, lane * 0.6, spec().cg, spec().ramp + 0.5) : HeliModel.at(st, lane * 2.5, spec().cg, spec().side);
        return new Vec3(p.x, surface(p.x, p.z), p.z);
    }
    @Override public Vec3 onRamp(double t, double lane) {
        if (spec().ramp > 0) {
            V3 p = HeliModel.at(st, lane * 0.6, 0.85, 2.6 + (spec().ramp + 0.5 - 2.6) * t);
            double f = Math.max(0, (t - 0.30) / 0.70);
            return new Vec3(p.x, p.y + (foot(lane).y - p.y) * f, p.z);
        }
        V3 p = HeliModel.at(st, lane * (0.35 + 2.15 * t), 0.80, spec().side);
        double f = Math.max(0, (t - 0.30) / 0.70);
        return new Vec3(p.x, p.y + (foot(lane).y - p.y) * f, p.z);
    }
    @Override public Vec3 ring(int i) {
        if (!st.onGround) return null;
        double a = (i + 0.5) * Math.PI / 4;
        V3 p = HeliModel.at(st, Math.sin(a) * (9 + spec().ramp), spec().cg, Math.cos(a) * (11 + spec().ramp * 1.5) + 1);
        return new Vec3(p.x, surface(p.x, p.z), p.z);
    }

    /** Doors, soldiers getting in and out, flares burning down. */
    private void crew() {
        if (decoy > 0) decoy--;
        ServerLevel sl = (ServerLevel) level();
        if (spec().water) tank(sl);
        if (!spec().doors()) return;
        if (tickCount % 5 == 0 && spec().troops > 0) {
            squad = sl.getEntitiesOfClass(SoldierEntity.class, getBoundingBox().inflate(110), s -> s.isAlive() && getUUID().equals(s.home));
            out = squad.size();
        }
        if (grace > 0) grace--;
        boolean moving = squad.stream().anyMatch(s -> s.isAlive() && s.onRamp());
        if (st.vel.len() > 3 && spec().slide <= 0) rampWanted = false;                            // sliding doors may stay open in the air
        if (knock > 0) knock--;
        LashEntity.work(this);
        boolean want = spec().slide > 0 && (rampWanted || knock > 0) || low() && (moving || rampWanted || (orderOut ? troops > 0 || grace > 0 : st.onGround && out > 0 && squad.stream().anyMatch(s -> s.distanceToSqr(this) < 20 * 20)));
        if (want != cabin > 0.5 && (cabin <= 0 || cabin >= 1)) playSound(MonolithF35B.SND_RAMP, 0.8f, 1.35f);
        cabin = Math.max(0, Math.min(1, cabin + (want ? 0.07 : -0.05)));
        if (orderOut && cabin >= 1 && troops > 0 && tickCount % 7 == 0) {
            SoldierEntity s = MonolithF35B.SOLDIER.create(sl, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if (s != null) {
                s.comeOut(this, spec().troops - troops);
                sl.addFreshEntity(s);
                troops--; out++;
                grace = 40;
            }
        }
        if (orderOut && troops == 0 && out == 0 && grace == 0) orderOut = false;
    }

    public Quaternionf renderQuat(float pt) {
        Quat q = Quat.slerp(prevQ, st.q, pt);
        return new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w);
    }

    /** The pilot's client owns the position, so ignore the server echo. */
    public void lerpTo(double x, double y, double z, float yr, float xr, int steps) {
        if (!locallyControlled) setPos(x, y, z);
    }

    // ------------------------------------------------------------------ world
    private final double[] heights = new double[1024];
    private final boolean[] known = new boolean[1024];

    @Override
    public double ground(double x, double z) {
        double d = solid.deck(x, z);
        if (d == d) return d;
        int k = ((int) Math.floor(x) & 31) | ((int) Math.floor(z) & 31) << 5;
        if (!known[k]) { heights[k] = surface(x, z); known[k] = true; }
        return heights[k];
    }

    @Override
    public boolean solid(double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y, z);
        BlockState s = level().getBlockState(p);
        if (s.isAir() || s.is(BlockTags.LEAVES)) return false;
        var shape = s.getCollisionShape(level(), p);
        return !shape.isEmpty() && y - p.getY() < shape.max(Direction.Axis.Y);
    }

    private double surface(double x, double z) {
        double deck = solid().deck(x, z);
        if (deck == deck) return deck;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), from = (int) Math.floor(getY() - 0.6);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = from; y >= from - 24; y--) {
            BlockState s = level().getBlockState(p.set(bx, y, bz));
            if (s.isAir() || s.is(BlockTags.LEAVES)) continue;
            var shape = s.getCollisionShape(level(), p);
            if (!shape.isEmpty()) return y + shape.max(Direction.Axis.Y);
        }
        return Math.min(from - 24, level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz));
    }

    /** The rotors trim whatever foliage they pass through. */
    private void chop() {
        if (st.rotor < 0.5 || !(level() instanceof ServerLevel sl) || !sl.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        for (int i = 0; i < 14; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 1.5 + random.nextDouble() * (spec().r - 1.6);
            V3 w = st.pos.add(st.q.rot(new V3(Math.cos(a) * r, (i % 2 == 0 ? spec().low : spec().top) - spec().cg, Math.sin(a) * r + (i % 2 == 0 ? -spec().tandem : spec().tandem))));
            BlockPos p = BlockPos.containing(w.x, w.y, w.z);
            if (sl.getBlockState(p).is(BlockTags.LEAVES)) sl.destroyBlock(p, false, this);
        }
    }

    private void explode() {
        if (level() instanceof ServerLevel sl) sl.explode(this, getX(), getY(), getZ(), 4f, Level.ExplosionInteraction.TNT);
        exitAllowed = true;
        squad.forEach(s -> { if (s.isAlive() && s.home != null && s.home.equals(getUUID())) s.home = null; });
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
        damage += amount / 260 * spec().soft;
        return true;
    }

    /** Where a segment meets the fuselage, as a fraction along it, or -1. */
    public double traceHull(Vec3 from, Vec3 to) {
        V3 a = st.q.inv(new V3(from.x - getX(), from.y - getY(), from.z - getZ())), b = st.q.inv(new V3(to.x - getX(), to.y - getY(), to.z - getZ()));
        AABB box = new AABB(-spec().box[0], spec().box[1], spec().box[3], spec().box[0], spec().box[2], spec().box[4]);
        Vec3 p = new Vec3(a.x, a.y, a.z), q = new Vec3(b.x, b.y, b.z);
        if (box.contains(p)) return 0;
        var c = box.clip(p, q);
        return c.isEmpty() ? -1 : c.get().distanceTo(p) / Math.max(1e-6, q.distanceTo(p));
    }

    public void shellHit(int type) {
        damage += spec().soft * (type > 5 && type != ShellEntity.DART && type != ShellEntity.FLAK ? 1.0 : type == ShellEntity.DART || type == ShellEntity.FLAK ? 0.08 : new double[]{0.9, 1.0, 0.015, 0.07, 0.6, 1.0}[type]);
        playSound(MonolithF35B.SND_TANK_HIT, type == ShellEntity.MG ? 0.2f : 0.8f, 1.4f);
    }

    // =============================================================== shared physics
    private final Solid solid = new Solid(this);
    @Override public Solid solid() { return solid; }
    @Override public com.monolith.f35b.physics.Rigid rigid() { return st; }
    @Override public com.monolith.f35b.physics.Body.Shape hullShape() { return com.monolith.f35b.physics.Shapes.heli(spec()); }
    @Override public boolean own() { return locallyControlled; }
    /** What the server last said of it, taken at once: for the game that sits down at the controls of a machine that has not yet lived a tick here, and would drive it off as all machines are born, nose to the north. */
    public void heard() { float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]); if (v[QX] == 0 && v[QY] == 0 && v[QZ] == 0 && v[QW] == 0) return; adopt(v, true); prevQ = st.q; }
    @Override public void harm(double share) { damage += share * 2; }
    @Override public net.minecraft.world.entity.InterpolationHandler getInterpolation() { return solid == null ? null : solid.glide; }
    @Override public boolean flies() { return true; }
    @Override public float[] frozen() { float[] v = vis.clone(); v[ROTOR] = 0; v[ENGINE] = 0; v[COLL] = 0; v[GUNFIRE] = 0; return v; }
    @Override public void thaw(float[] v, Quat before, Quat now) { if (v.length == COUNT) { adopt(v, true); System.arraycopy(vis, 0, visOld, 0, COUNT); } prevQ = before; st.q = now; }
}
