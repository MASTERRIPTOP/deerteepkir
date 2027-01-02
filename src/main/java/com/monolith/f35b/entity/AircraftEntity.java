package com.monolith.f35b.entity;

import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.Airframe;
import com.monolith.f35b.physics.Controls;
import com.monolith.f35b.physics.FlightModel;
import com.monolith.f35b.physics.FlightState;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Base class for every aircraft in the pack. The airframe data sheet comes from the subclass,
 * the flight model is shared.
 *
 * The flight model itself lives in {@link FlightModel} and knows nothing about Minecraft.
 * This class is the bridge: it feeds the model the terrain, runs it on the pilot's client,
 * pushes the resulting state to everyone else, and renders nothing itself.
 *
 * The attitude is a quaternion, not Minecraft's yaw/pitch pair, which is what makes loops,
 * rolls and sustained inverted flight possible at all.
 */
public abstract class AircraftEntity extends Entity implements MonolithVehicle, Heavy, Seats.Host {
    /** Where the crop duster has sprayed last. */
    net.minecraft.world.phys.Vec3 sprayed; int sprayedAt;

    // ---- everything another player has to see, in one block of floats ----
    public static final int QX = 0, QY = 1, QZ = 2, QW = 3, NOZZLE = 4, GEAR = 5, CANOPY = 6, FAN = 7,
            N1 = 8, ELEV = 9, AIL = 10, RUD = 11, LEF = 12, FLAPS = 13, DOORS = 14, STRUT_N = 15,
            STRUT_L = 16, STRUT_R = 17, ENGINE = 18, AB = 19, HOVER = 20, TOUCHES = 21, TOUCH_VS = 22,
            FUEL = 23, DAMAGE = 24, DUMP = 25, BAY = 26, GUNFIRE = 27, WEAPON = 28, AMMO = 29, HEAD_Y = 32, HEAD_X = 33, COUNT = 34;

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] SYNC = new EntityDataAccessor[COUNT];
    static {
        for (int i = 0; i < COUNT; i++)
            SYNC[i] = SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    }

    /** What the renderer and the sounds look at: this tick and the previous one. */
    public final float[] vis = new float[COUNT], visOld = new float[COUNT];

    /** Hooks set by the client; null on a dedicated server. */
    public static Consumer<AircraftEntity> clientFly, clientTouchdown;

    public final FlightState st = new FlightState();
    public final Controls ctl = new Controls();
    /** On rails: a script says where it is and how it lies in the air. Nothing flies it then, and nothing hurts it. See the trailer. */
    public boolean rails;
    /** For a film, on the side that draws: how it lay a tick ago and how it lies now, as the script has it. */
    public void led(Quat was, Quat now) {
        visOld[QX] = (float) was.x; visOld[QY] = (float) was.y; visOld[QZ] = (float) was.z; visOld[QW] = (float) was.w;
        vis[QX] = (float) now.x; vis[QY] = (float) now.y; vis[QZ] = (float) now.z; vis[QW] = (float) now.w; prevQ = was; st.q = now;
    }

    /** Previous-tick attitude, for render interpolation. */
    public Quat prevQ = Quat.ID;
    public Vec3 prevPos = Vec3.ZERO;
    public float fanSpin, fanSpinPrev;
    /** Wheel angle in degrees, from the distance actually rolled. */
    public float wheelRoll, wheelRollOld;
    private final FlightModel.Ground ground = new FlightModel.Ground() {
        @Override public double surfaceY(double x, double z) { return terrainHeight(x, z); }
        @Override public double grip(double x, double z) { return solid.grip(x, z); }
    };
    /** What the autopilot sees: far ahead there may be no country yet. */
    private final FlightModel.Ground chart = new FlightModel.Ground() {
        @Override public double surfaceY(double x, double z) { return com.monolith.f35b.physics.Ahead.there(level(), x, z) ? level().getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)) : -1e9; }
        @Override public boolean water(double x, double z) {
            if (!com.monolith.f35b.physics.Ahead.there(level(), x, z)) return false;
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            return !level().getFluidState(new BlockPos(bx, level().getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) - 1, bz)).isEmpty();
        }
    };
    /** Runs on the side that flies the aircraft; the other one keeps the plan, see {@link #plan}. */
    public final com.monolith.f35b.physics.AutoFlight auto = new com.monolith.f35b.physics.AutoFlight();
    /** Whatever lifts itself on a fan has enough to do. */
    public boolean canAuto() { return !airframe().hasLiftSystem(); }
    public void autoStep() {
        st.pos = new V3(getX(), getY(), getZ()); auto.step(airframe(), st, ctl, chart, 0.05);
        if (auto.ask == 1 && !level().isClientSide()) { auto.ask = 2; Runs.ask(null, this, getX(), getZ(), auto.cx, auto.cz, auto.need, airframe().span * 0.5 + 1.5); }      // flying itself: it asks for itself
        if (auto.strip == 1 && !level().isClientSide() && !(getControllingPassenger() instanceof net.minecraft.world.entity.player.Player)) { auto.strip = 2; Runs.ask(null, this, auto.askX, auto.askZ, auto.askDx, auto.askDz, auto.landNeed, airframe().span * 0.5 + 1.5, 1); }
    }
    public ModNetwork.AutoPlan plan() {
        int[] p = new int[auto.points.size() * 2];
        for (int i = 0; i < p.length; i++) p[i] = (int) Math.floor(auto.points.get(i / 2)[i % 2]);
        return new ModNetwork.AutoPlan(getId(), auto.mode, auto.leg, auto.stage(), (int) auto.height, (float) auto.cx, (float) auto.cz, (float) st.vel.x, (float) st.vel.y, (float) st.vel.z, p);
    }
    public void plan(ModNetwork.AutoPlan p) {
        auto.points.clear();
        for (int i = 0; i + 1 < p.points().length && i < 128; i += 2) auto.points.add(new double[]{p.points()[i] + 0.5, p.points()[i + 1] + 0.5});
        auto.height = Math.max(30, Math.min(600, p.height()));
        if (p.mode() <= 0 || p.mode() > 3 || !canAuto()) { auto.off(); return; }
        auto.resume(p.mode(), Math.max(0, Math.min(p.leg(), Math.max(0, auto.points.size() - 1))), p.stage(), st);
        double l = Math.hypot(p.cx(), p.cz());
        if (l > 0.5 && Double.isFinite(l)) { auto.cx = p.cx() / l; auto.cz = p.cz() / l; }
    }
    private Player flownBy;

    /** Close enough to the ground for a wing to touch it. */
    boolean low;

    /** The data sheet this aircraft flies on. */
    public abstract Airframe airframe();

    public abstract String assetKey();

    /** The pilot's eyes, relative to the centre of gravity, in blocks. */
    protected abstract V3 eyeOffset();
    /** Seats side by side: the second one is on the other side of the middle. */
    public int places() { return 1; }
    /** Eyes of passenger i; the second pilot sits beside the first. */
    public V3 seat(int i) { V3 e = eyeOffset(); return i > 0 ? new V3(-e.x, e.y, e.z) : e; }
    /** Where the pilot has turned his head, degrees to the right and down from the nose. His client sets it. */
    public float headY, headX;

    /** The three weapons, see {@link JetArms}. */
    public abstract JetArms.Slot[] arms();
    public final int[] ammo = new int[3];
    /** Half size of the part that can be hit, model axes. */
    protected V3 core() { return new V3(2.2, 1.8, 6); }
    final long[] ready = new long[3];
    private int flareLeft, rested, jamLeft;
    private long flareReady;

    protected AircraftEntity(EntityType<? extends AircraftEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.noPhysics = true;      // the landing gear does the colliding, not the hitbox
        vis[QW] = visOld[QW] = 1;
        vis[GEAR] = visOld[GEAR] = 1;
        this.st.fuel = airframe().fuelMax;
        for (int i = 0; i < 3; i++) { ammo[i] = arms()[i].max(); vis[AMMO + i] = visOld[AMMO + i] = ammo[i]; }
    }

    // ===================================================================== data
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        for (int i = 0; i < COUNT; i++) b.define(SYNC[i], i == QW || i == GEAR ? 1f : i >= AMMO && i < AMMO + 3 ? arms()[i - AMMO].max() : 0f);
        Seats.define(b, CREW);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        st.fuel = in.getDoubleOr("fuel", airframe().fuelMax); solid().load(in);
        st.damage = in.getDoubleOr("damage", 0);
        st.gear = in.getDoubleOr("gear", 1);
        for (int i = 0; i < 3; i++) ammo[i] = in.getIntOr("ammo" + i, arms()[i].max());
        st.q = new Quat(in.getDoubleOr("qx", 0), in.getDoubleOr("qy", 0),
                        in.getDoubleOr("qz", 0), in.getDoubleOr("qw", 1)).normalize();
        st.pos = new V3(getX(), getY(), getZ());
        solid().moored(in.getStringOr("moored", ""));
        try {
            String[] w = in.getStringOr("auto", "").split(" ");
            if (w.length >= 5) {
                int[] p = new int[(w.length - 5) / 2 * 2];
                for (int i = 0; i < p.length; i++) p[i] = Integer.parseInt(w[5 + i]);
                st.vel = new V3(in.getDoubleOr("vx", 0), in.getDoubleOr("vy", 0), in.getDoubleOr("vz", 0)); st.engine = in.getDoubleOr("engine", 0); st.n1 = st.engine * 0.6;
                plan(new ModNetwork.AutoPlan(0, Integer.parseInt(w[0]), Integer.parseInt(w[1]), 0, Integer.parseInt(w[2]), Float.parseFloat(w[3]), Float.parseFloat(w[4]), 0, 0, 0, p));
            }
        } catch (NumberFormatException ignored) { }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        out.putDouble("fuel", st.fuel); solid().save(out);
        out.putDouble("damage", st.damage);
        out.putDouble("gear", st.gear);
        out.putString("moored", solid().moored());
        if (auto.on()) {
            StringBuilder b = new StringBuilder(auto.mode + " " + auto.leg + " " + (int) auto.height + " " + auto.cx + " " + auto.cz);
            for (double[] p : auto.points) b.append(' ').append((int) Math.floor(p[0])).append(' ').append((int) Math.floor(p[1]));
            out.putString("auto", b.toString());
            out.putDouble("vx", st.vel.x); out.putDouble("vy", st.vel.y); out.putDouble("vz", st.vel.z); out.putDouble("engine", st.engine);
        }
        for (int i = 0; i < 3; i++) out.putInt("ammo" + i, ammo[i]);
        out.putDouble("qx", st.q.x); out.putDouble("qy", st.q.y);
        out.putDouble("qz", st.q.z); out.putDouble("qw", st.q.w);
    }

    // ================================================================ behaviour
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    public boolean canBeCollidedWith(Entity by) { return false; }
    @Override protected boolean canAddPassenger(Entity p) { return getPassengers().size() < seats.count(); }

    // ===================================================================== crew
    private static final Seats.Sync CREW = Seats.ids(AircraftEntity.class, 16);
    private final Seats seats = new Seats(this, CREW);
    private int[] roles;
    @Override public Seats seats() { return seats; }
    /** The pilot, the weapons officer beside or behind him, and whoever else is carried. */
    @Override public int[] roles() { if (roles == null) roles = Seats.simple(Math.min(16, places()), true); return roles; }
    @Override public float doorPitch() { return 0.8f; }
    @Override public V3 place(int seat) { return new V3(getX(), getY(), getZ()).add(st.q.rot(seat(Math.max(0, seat)))); }
    @Override public String seatName(int seat) { return seat == 0 ? "pilot" : seat == 1 ? "bombardier" : "passenger"; }
    @Override public boolean busy() { return !st.onGround || st.vel.len() > 1.5; }
    @Override public void stepOut(Player p) { if (seats.roleOf(p) != Seats.DRIVER && mayLeave(p)) p.stopRiding(); }
    @Override protected void addPassenger(Entity p) { super.addPassenger(p); seats.board(p); }
    @Override protected void removePassenger(Entity p) { seats.left(p); super.removePassenger(p); }
    /** Whoever works the weapons. */
    public LivingEntity gunner() { return seats.acts(Seats.GUNNER) instanceof LivingEntity le ? le : getControllingPassenger(); }
    @Override public boolean dismountsUnderwater() { return true; }

    @Override
    public LivingEntity getControllingPassenger() {
        return seats.at(Seats.DRIVER) instanceof LivingEntity le ? le : null;                 // only the pilot flies it
    }

    /**
     * Axis-aligned box centred on the CG: the jet rotates, so one generous box is simplest.
     * No @Override on purpose - if this signature ever changes, the mod still compiles and
     * simply falls back to the hitbox from the entity dimensions.
     */
    protected AABB makeBoundingBox(Vec3 at) {
        return new AABB(at.x - 6.5, at.y - 2.4, at.z - 6.5, at.x + 6.5, at.y + 2.6, at.z + 6.5);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (Shells.load(this, player, hand)) return InteractionResult.SUCCESS;
        if (held.is(net.minecraft.world.item.Items.BONE_MEAL) && arms()[0].type() == JetArms.SPRAY && ammo[0] < arms()[0].max()) {      // what a crop duster scatters
            if (!level().isClientSide()) { int n = Math.min(held.getCount(), (arms()[0].max() - ammo[0] + 24) / 25); if (n > 0) { ammo[0] = Math.min(arms()[0].max(), ammo[0] + n * 25); if (!player.hasInfiniteMaterials()) held.shrink(n); playSound(com.monolith.f35b.MonolithF35B.SND_TANK_LOAD, 0.6f, 1.4f); } }
            return InteractionResult.SUCCESS;
        }
        boolean shells = held.is(net.minecraft.world.item.Items.TNT) && Shells.free(this) && (ammo[0] < arms()[0].max() || ammo[1] < arms()[1].max() || ammo[2] < arms()[2].max());
        boolean fuel = held.is(net.minecraft.world.item.Items.COAL_BLOCK) && st.fuel < airframe().fuelMax * 0.98 && getPassengers().isEmpty();
        if (shells || fuel) {                                                    // resupply in the field
            if (!level().isClientSide()) {
                if (fuel) st.fuel = Math.min(airframe().fuelMax, st.fuel + airframe().fuelMax * 0.25);
                else for (int i = 0; i < 3; i++) ammo[i] = Math.min(arms()[i].max(), ammo[i] + Math.max(1, arms()[i].max() / 4));
                if (!player.hasInfiniteMaterials()) held.shrink(1);
                playSound(com.monolith.f35b.MonolithF35B.SND_TANK_LOAD, 0.8f, 1f);
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() || player.getVehicle() == this || seats.full()) return InteractionResult.PASS;
        if (!getPassengers().isEmpty()) { if (!level().isClientSide()) player.startRiding(this); return InteractionResult.SUCCESS; }
        // The canopy opens first; the pilot gets in when it is up (see tickBoarding).
        if (!level().isClientSide()) boarding = player.getUUID();
        return InteractionResult.SUCCESS;
    }

    /** Somebody outside has worked the ramp; null as long as it may stay as the pilot left it. */
    Boolean rampAsked;
    private UUID boarding;
    private int canopyHold;
    /** Set by the exit request so that the sneak key cannot throw the pilot out in flight. */
    public boolean exitAllowed;

    @Override public boolean mayLeave() { return exitAllowed; }
    @Override public boolean mayLeave(Entity who) { return who == seats.at(Seats.DRIVER) ? exitAllowed : st.onGround && st.vel.len() < 1.5 || this instanceof Holder c && c.hold() != null || this instanceof JetEntity j && j.kind().jumps; }

    private void tickBoarding() {
        if (boarding != null) {
            Player p = level().getPlayerByUUID(boarding);
            if (p == null || p.isPassenger() || p.distanceToSqr(this) > 50 * 50) boarding = null;
            else if (st.canopy > 0.92) {
                boarding = null;
                exitAllowed = false;
                canopyHold = 0;
                rampAsked = null;
                p.startRiding(this);
            }
        }
        if (canopyHold > 0) canopyHold--;
        ctl.canopyOpen = boarding != null || canopyHold > 0;
    }

    /** Asked for by the pilot's client once the jet has stopped and the canopy is up. */
    public void letPilotOut(Player p, boolean eject) {
        if (!hasPassenger(p)) return;
        if (seats.at(Seats.DRIVER) != p) { if (eject || mayLeave(p)) p.stopRiding(); return; }
        // the long press always works, so nobody can be trapped in a wreck or under water
        boolean walks = auto.on() && !st.onGround && this instanceof Holder c && c.hold() != null;      // the machine flies itself: stretch your legs
        if (!eject && !walks && (!st.onGround || getDeltaMovement().length() > 0.15)) return;
        exitAllowed = true;
        canopyHold = 50;
        p.stopRiding();
    }

    /** Keeps the pilot's eyes at the headrest in any attitude, inverted included. */
    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        V3 w = st.q.rot(seat(Math.max(0, seats.of(passenger))));
        move.accept(passenger, getX() + w.x, getY() + w.y - passenger.getEyeHeight(), getZ() + w.z);
    }

    protected double beside() { return 3.4; }
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 in = Doors.leave(this);
        if (in != null) return in;
        V3 side = st.q.right().mul(-beside());
        double gy = terrainHeight(getX() + side.x, getZ() + side.z);
        V3 n = st.q.forward().mul(-eyeOffset().z);
        return new Vec3(getX() + side.x + n.x, gy, getZ() + side.z + n.z);
    }

    // ===================================================================== tick
    @Override
    public void tick() {
        prevPos = position();
        wheelRollOld = wheelRoll;
        prevQ = st.q;
        fanSpinPrev = fanSpin;
        super.tick();
        solid.tick();

        System.arraycopy(vis, 0, visOld, 0, COUNT);

        if (level().isClientSide()) {
            // The pilot's client flies here, inside the entity tick, so that the pilot, the camera
            // and the jet all move in the same tick and never drift apart at speed.
            if (locallyControlled && clientFly != null) {
                for (int i = 0; i < 3; i++) ammo[i] = Math.round(entityData.get(SYNC[AMMO + i]));      // stores and damage belong to the server
                st.damage = Math.max(st.damage, entityData.get(SYNC[DAMAGE]));
                clientFly.accept(this);
                fillVis();
            }
            else readSynced();
        } else {
            seats.sweep();
            Player hand = getControllingPassenger() instanceof Player q ? q : null;
            if (hand != flownBy) {                                                // the new man in the seat finds the autopilot as it is
                flownBy = hand;
                if (hand instanceof net.minecraft.server.level.ServerPlayer sp && auto.on()) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(sp, plan());
            }
            if (rails) { vis[GUNFIRE] = 0; st.damage = 0; }                        // led by a script: where it is and how it looks has been set, and goes out as it is
            else if (getControllingPassenger() == null && auto.on()) {            // nobody at the controls, and nobody needed
                tickBoarding();
                vis[GUNFIRE] = 0;
                ctl.baysOpen = rampAsked != null && rampAsked && this instanceof Holder c && c.hold() != null;
                autoStep();
                simulate(0.05);
            } else if (getControllingPassenger() == null) {
                tickBoarding();
                ctl.throttle = 0; ctl.afterburner = false; ctl.brake = true; ctl.engineOn = false;
                ctl.pitch = ctl.roll = ctl.yaw = ctl.climb = 0; ctl.gearUp = false; ctl.stovlLever = 0;
                vis[GUNFIRE] = 0;
                if (!st.onGround) rampAsked = null;
                ctl.baysOpen = st.onGround && this instanceof Holder c && c.hold() != null && (rampAsked == null ? st.bays > 0.5 : rampAsked);     // the ramp stays down while the pilot fetches the load
                simulate(0.05);
            }
            serve();
            writeSynced();
        }

        if (level().isClientSide() && vis[TOUCHES] != visOld[TOUCHES] && tickCount > 20 && clientTouchdown != null)
            clientTouchdown.accept(this);
        double rolled = position().subtract(prevPos).dot(new Vec3(st.q.forward().x, 0, st.q.forward().z));
        if (vis[STRUT_L] > 0) wheelRoll += (float) Math.toDegrees(rolled / airframe().wheelR);
        fanSpin += vis[FAN] * 72f;
        if (fanSpin > 360000f) { fanSpin -= 360000f; fanSpinPrev -= 360000f; }

        if (st.damage >= 1.0 && !level().isClientSide()) explode();
    }

    // ================================================================== weapons
    /** Where slot i lets go of round number n, in the world. */
    public V3 mount(int i, int n) {
        V3[] f = arms()[i].from();
        return new V3(getX(), getY(), getZ()).add(st.q.rot(f[Math.floorMod(n, f.length)]));
    }
    /** Real movement through the world in blocks per second; at speed it is less than the airspeed. */
    public V3 drift() { return st.vel.mul(FlightModel.worldScale(st.vel.len()) * st.ready * st.calm); }

    /** Server, every tick: gun, flares, rearming. */
    private void serve() {
        ServerLevel sl = (ServerLevel) level();
        Player pilot = getControllingPassenger() instanceof Player p ? p : null;
        JetArms.Slot g = arms()[0];
        if (jamLeft > 0) {                                                            // whatever comes loses sight of it
            if (jamLeft-- % 4 == 0) for (ShellEntity e : sl.getEntitiesOfClass(ShellEntity.class, getBoundingBox().inflate(260))) if (e.hunts(this)) e.blind();
        }
        if (vis[GUNFIRE] > 0.5f && g.type() == JetArms.SPRAY && pilot != null && ammo[0] > 0) { Works.spray(this, sl); ammo[0]--; }
        else if (vis[GUNFIRE] > 0.5f && g.gun() && pilot != null && ammo[0] > 0 && !Jam.on(this)) {
            int n = g.type() == JetArms.GATLING ? 2 : 1;
            for (int i = 0; i < n; i++) {
                V3 d = st.q.forward().add(new V3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).mul(g.type() == JetArms.GATLING ? 0.0045 : 0.003)).norm();
                ShellEntity.launch(sl, this, mount(0, 0).add(d.mul(i * 3.0)), d, g.shell(), drift());
            }
            if (tickCount % 20 == 0 || visOld[GUNFIRE] < 0.5f) { V3 f = st.q.forward(); Strikes.ticket(sl, getX() + f.x * 130, getZ() + f.z * 130); }     // shells freeze in chunks that are not running
            ammo[0] = Math.max(0, ammo[0] - (g.type() == JetArms.GATLING ? 3 : 1));
        }
        if (flareLeft > 0) {
            if (flareLeft-- % 3 == 0) for (int s = -1; s <= 1; s += 2) {
                V3 at = new V3(getX(), getY(), getZ()).add(st.q.rot(new V3(s * 1.4, -0.8, 4))), u = drift().mul(0.05 * 0.62).add(st.q.rot(new V3(s * (0.30 + 0.16 * random.nextDouble()), 0.04 + 0.14 * random.nextDouble(), 0.25)));
                sl.sendParticles(com.monolith.f35b.Fx.FLARE, true, true, at.x, at.y, at.z, 0, u.x, u.y, u.z, 1);
            }
            for (ShellEntity e : sl.getEntitiesOfClass(ShellEntity.class, getBoundingBox().inflate(130)))
                if (e.hunts(this) && random.nextInt(5) == 0) e.blind();
        }
        // a camera and a jammer are looked after on the ground, whoever has brought no shells
        if (tickCount % 100 == 7 && st.onGround && st.vel.len() < 0.6) for (int i = 0; i < 3; i++) if (arms()[i].box()) ammo[i] = arms()[i].max();
        // parked in creative mode the ground crew does everything by itself
        rested = pilot != null && pilot.hasInfiniteMaterials() && st.onGround && st.vel.len() < 0.6 ? rested + 1 : 0;
        if (rested == 60) {
            boolean need = false;
            for (int i = 0; i < 3; i++) { need |= ammo[i] < arms()[i].max(); ammo[i] = arms()[i].max(); }
            if (need) { playSound(com.monolith.f35b.MonolithF35B.SND_TANK_LOAD, 1f, 1f); pilot.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.monolith_f35b.rearmed"), true); }
        }
    }

    public static final int FLARES = 9;

    /** The pilot pulled the trigger of a missile or a bomb. The server checks everything again. */
    public void release(Player pilot, int slot, int target) {
        if (!(level() instanceof ServerLevel sl) || Jam.on(this)) return;
        long now = sl.getGameTime();
        if (slot == FLARES) {
            if (now < flareReady || st.onGround) return;
            flareReady = now + 160; flareLeft = 30;
            sl.playSound(null, getX(), getY(), getZ(), com.monolith.f35b.MonolithF35B.SND_ROCKET, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.6f);
            return;
        }
        if (slot < 0 || slot > 2) return;
        JetArms.Slot s = arms()[slot];
        if (s.gun() || ammo[slot] <= 0 || now < ready[slot] || st.onGround || s.bay() && vis[BAY] < 0.7f) return;
        if (s.box()) {
            if (s.type() == JetArms.JAM) { jamLeft = 160; pilot.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.monolith_f35b.jam_on"), true); } else Works.photo(this, sl, pilot);
            ammo[slot]--; ready[slot] = now + s.pause() - 1;
            sl.playSound(null, getX(), getY(), getZ(), com.monolith.f35b.MonolithF35B.SND_SERVO, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1.8f);
            return;
        }
        if (s.side()) { Gunship.fire(this, sl, pilot, slot, now); return; }
        V3 from = mount(slot, s.max() - ammo[slot]), nose = st.q.forward();
        Entity prey = target < 0 ? null : sl.getEntity(target);
        if (prey == this || prey != null && prey.distanceToSqr(this) > 420 * 420) prey = null;
        if (s.type() == JetArms.AAM) {
            if (prey == null || !Sides.air(prey)) return;
            Strikes.ticket(sl, prey.getX(), prey.getZ());
            ShellEntity.sam(sl, this, pilot, from, nose, prey).from("jet");
        } else if (s.type() == JetArms.AGM) {
            if (prey != null && !Sides.armour(prey)) prey = null;
            ShellEntity.Hit h = prey != null ? null : ShellEntity.trace(sl, this, position(), position().add(nose.x * 300, nose.y * 300, nose.z * 300), this);
            if (prey == null && h == null) return;
            Strikes.ticket(sl, prey != null ? prey.getX() : h.at().x, prey != null ? prey.getZ() : h.at().z);
            ShellEntity.agm(sl, this, pilot, from, nose, prey, h == null ? null : h.at());
        } else if (s.type() == JetArms.MAP) return;                               // goes by the map only, see JetEntity
        else if (s.type() == JetArms.ROCKETS) {
            V3 d = nose.add(new V3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).mul(0.011)).norm();
            if (ammo[slot] % 6 == 0) Strikes.ticket(sl, getX() + nose.x * 150, getZ() + nose.z * 150);
            ShellEntity.launch(sl, this, from, d, ShellEntity.ROCKET, drift());
        } else {
            Vec3 at = ammo[slot] % 8 == 0 || s.max() < 20 ? ShellEntity.impact(sl, this, from, drift(), s.shell()) : null;
            if (at != null) Strikes.ticket(sl, at.x, at.z);
            ShellEntity.bomb(sl, this, pilot, from, drift(), s.shell());
        }
        ammo[slot]--;
        ready[slot] = now + s.pause() - 1;                                        // the packet may arrive a tick early
        sl.playSound(null, getX(), getY(), getZ(), s.bomb() ? com.monolith.f35b.MonolithF35B.SND_SERVO : com.monolith.f35b.MonolithF35B.SND_ATGM, net.minecraft.sounds.SoundSource.PLAYERS, s.bomb() ? 1f : 1.6f, s.bomb() ? 0.7f : 1.1f);
    }

    /** Where a shell from a to b meets the airframe, 0..1, or -1. */
    double traceHull(Vec3 a, Vec3 b) {
        V3 p = st.q.inv(new V3(a.x - getX(), a.y - getY(), a.z - getZ())), q = st.q.inv(new V3(b.x - getX(), b.y - getY(), b.z - getZ())), c = core();
        AABB box = new AABB(-c.x, -c.y, -c.z, c.x, c.y, c.z);
        Vec3 f = new Vec3(p.x, p.y, p.z), t = new Vec3(q.x, q.y, q.z);
        if (box.contains(f)) return 0;
        var h = box.clip(f, t);
        return h.isEmpty() ? -1 : h.get().distanceTo(f) / Math.max(1e-6, f.distanceTo(t));
    }

    /** True when this client is flying the jet and therefore owns the physics. */
    public boolean isLocallyControlled() {
        return locallyControlled;
    }

    public boolean locallyControlled = false;

    /** On the catapult: speed along the rail, or -1; how high it stood and how its nose. In the wires: how hard they pull, m/s2. */
    public double cat = -1, wire;
    double catUp, catPitch;
    public int launched, held;
    /** Ticks since the net of a carrier caught this machine, counting down: for the display. */
    public int netted;
    /** Three seconds after the wheels came down out of the air. Wires and net take only a machine that lands, never one that rolls to take off. */
    public int flown;

    /** Advance the flight model. Called on the pilot's client, or on the server when empty. */
    public void simulate(double dt) {
        if (solid.adrift()) { st.vel = V3.ZERO; st.omega = V3.ZERO; return; }
        int sub = 4;
        double h = dt / sub;
        st.pos = new V3(getX(), getY(), getZ());
        Gunship.calm(this, st); double ws = FlightModel.worldScale(st.vel.len()) * st.calm;
        st.ready = level().isClientSide() ? com.monolith.f35b.physics.Ahead.ready(level(), st.pos.x, st.pos.z, st.vel.x * ws, st.vel.z * ws, st.ready) : 1;       // the land ahead may not have come yet
        solid.begin(this::terrainHeight);
        if (solid.stalled()) { ctl.engineOn = false; ctl.throttle = 0; }
        low = st.pos.y - terrainHeight(st.pos.x, st.pos.z) < airframe().span * 0.5 + 4;
        Deck deck = solid.deck();
        if (launched > 0) launched--;
        if (netted > 0) netted--;
        if (!st.onGround) flown = 60; else if (flown > 0) flown--;
        if (deck != null && deck.shuttle(this, dt)) solid.ashore();
        else {
            cat = -1;
            if (deck != null) deck.wires(this, dt); else wire = held = 0;
            for (int i = 0; i < sub; i++) { FlightModel.step(airframe(), st, ctl, h, ground); solid.step(h, i); }
        }
        if (!st.finite()) {
            st.vel = V3.ZERO; st.omega = V3.ZERO; st.q = Quat.ID;
        }
        applyToEntity();
    }

    public void applyToEntity() {
        setPos(st.pos.x, st.pos.y, st.pos.z);
        double k = FlightModel.worldScale(st.vel.len()) * st.ready * st.calm / 20.0;
        setDeltaMovement(st.vel.x * k, st.vel.y * k, st.vel.z * k);
        // vanilla yaw/pitch are kept at the quaternion's heading purely so that chunk tracking,
        // sounds and other mods see something sane. The renderer ignores them.
        setYRot(st.q.mcYaw());
        setXRot(st.q.mcPitch());
    }

    // --------------------------------------------------------------- data sync
    /** Whoever is shown it for the first time gets it as it is, not as machines are born: he may sit at its controls already and would fly on with an empty tank. */
    @Override public void tell() { fillVis(); for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]); }
    public void fillVis() {
        float[] v = vis;
        v[QX] = (float) st.q.x; v[QY] = (float) st.q.y; v[QZ] = (float) st.q.z; v[QW] = (float) st.q.w;
        v[NOZZLE] = (float) st.nozzle; v[GEAR] = (float) st.gear; v[CANOPY] = (float) st.canopy;
        v[FAN] = (float) st.fanRpm; v[N1] = (float) st.n1;
        v[ELEV] = (float) st.elevator; v[AIL] = (float) st.aileron; v[RUD] = (float) st.rudder;
        v[LEF] = (float) st.lef; v[FLAPS] = (float) st.flaps; v[DOORS] = (float) st.doors;
        v[STRUT_N] = (float) st.strut[0]; v[STRUT_L] = (float) st.strut[1]; v[STRUT_R] = (float) st.strut[2];
        v[ENGINE] = (float) st.engine; v[AB] = ctl.afterburner && st.engine >= 1 && st.fuel > 0 ? 1 : 0;
        v[HOVER] = st.hoverMode ? 1 : 0; v[TOUCHES] = st.touches; v[TOUCH_VS] = (float) st.touchVs;
        v[FUEL] = (float) st.fuel; v[DAMAGE] = (float) st.damage; v[DUMP] = (float) st.dump;
        v[BAY] = (float) st.bays;
        v[HEAD_Y] = headY; v[HEAD_X] = headX;
        for (int i = 0; i < 3; i++) v[AMMO + i] = ammo[i];
    }

    /** Take a state block that came over the network and make it this side's flight state. */
    public void adopt(float[] v) {
        System.arraycopy(v, 0, vis, 0, COUNT);
        if (level().isClientSide()) for (int i = 0; i < 3; i++) ammo[i] = Math.round(v[AMMO + i]);
        else { for (int i = 0; i < 3; i++) vis[AMMO + i] = ammo[i]; vis[DAMAGE] = (float) Math.max(st.damage, v[DAMAGE]); }     // the pilot cannot repair or reload by asking
        st.bays = v[BAY];
        headY = v[HEAD_Y]; headX = v[HEAD_X];
        st.q = new Quat(v[QX], v[QY], v[QZ], v[QW]).normalize();
        st.nozzle = v[NOZZLE]; st.gear = v[GEAR]; st.canopy = v[CANOPY]; st.fanRpm = v[FAN]; st.n1 = v[N1];
        st.elevator = v[ELEV]; st.aileron = v[AIL]; st.rudder = v[RUD]; st.lef = v[LEF]; st.flaps = v[FLAPS];
        st.doors = v[DOORS]; st.engine = v[ENGINE]; st.hoverMode = v[HOVER] > 0.5f;
        st.touches = (int) v[TOUCHES]; st.touchVs = v[TOUCH_VS]; st.fuel = v[FUEL]; st.damage = vis[DAMAGE];
        st.strut[0] = v[STRUT_N]; st.strut[1] = v[STRUT_L]; st.strut[2] = v[STRUT_R];
        st.onGround = v[STRUT_N] > 0 || v[STRUT_L] > 0 || v[STRUT_R] > 0;
        ctl.afterburner = v[AB] > 0.5f;
    }

    public void writeSynced() {
        fillVis();
        for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]);
    }

    private void readSynced() {
        float[] v = new float[COUNT];
        for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]);
        adopt(solid.follow.late(v));
        solid.look();
    }

    /** Interpolated value for the renderer. */
    public float vis(int i, float partialTick) { return visOld[i] + (vis[i] - visOld[i]) * partialTick; }

    /** Tells the server this vehicle is meant to fly, so nobody is kicked for hovering. */
    public boolean isFlyingVehicle() { return true; }

    /** The pilot's client owns the position, so ignore the server echo. */
    public void lerpTo(double x, double y, double z, float yr, float xr, int steps) {
        if (isLocallyControlled()) return;
        setPos(x, y, z);
    }

    // ------------------------------------------------------------------ world
    private double terrainHeight(double x, double z) {
        double d = solid.deck(x, z);
        if (d == d) return d;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int from = (int) Math.floor(st.pos.y) + 1, min = level().getMinY();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = from; y >= Math.max(min, from - 24); y--) {
            p.set(bx, y, bz);
            var shape = level().getBlockState(p).getCollisionShape(level(), p);
            if (!shape.isEmpty()) return y + shape.max(Direction.Axis.Y);   // slabs and carpets count
        }
        return Math.min(from - 24, level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz));
    }

    private void explode() {
        if (level() instanceof ServerLevel sl) {
            sl.explode(this, getX(), getY(), getZ(), 6.0f, Level.ExplosionInteraction.TNT);
        }
        exitAllowed = true;
        ejectPassengers();
        Breakup.of(this);
        discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved() || source.is(net.minecraft.world.damagesource.DamageTypes.IN_FIRE)) return false;
        if (source.getDirectEntity() instanceof Player p && p.hasInfiniteMaterials() && p.isShiftKeyDown()) { ejectPassengers(); discard(); return true; }
        if (Glass.took(this, source, amount)) return true;                                     // a window had it
        st.damage = Math.min(1.0, st.damage + amount / 220.0);
        if (st.damage >= 1.0) explode();
        return true;
    }

    // ------------------------------------------------------------------ helper
    public Quaternionf renderQuat(float partialTick) {
        Quat q = Quat.slerp(prevQ, st.q, partialTick);
        return new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w);
    }

    // =============================================================== shared physics
    private final Solid solid = new Solid(this);
    @Override public Solid solid() { return solid; }
    @Override public com.monolith.f35b.physics.Rigid rigid() { return st; }
    @Override public com.monolith.f35b.physics.Body.Shape hullShape() { return com.monolith.f35b.physics.Shapes.jet(airframe(), core()); }
    @Override public boolean own() { return locallyControlled; }
    /** What the server last said of it, taken at once: for the game that sits down at the controls of a machine that has not yet lived a tick here, and would drive it off as all machines are born, nose to the north. */
    public void heard() { float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]); if (v[QX] == 0 && v[QY] == 0 && v[QZ] == 0 && v[QW] == 0) return; adopt(v); prevQ = st.q; }
    @Override public void harm(double share) { st.damage = Math.min(1, st.damage + share * 2); }
    @Override public net.minecraft.world.entity.InterpolationHandler getInterpolation() { return solid == null ? null : solid.glide; }
    @Override public boolean flies() { return true; }
    @Override public float[] frozen() { float[] v = vis.clone(); v[AB] = 0; v[N1] = 0; v[ENGINE] = 0; v[GUNFIRE] = 0; return v; }
    @Override public void thaw(float[] v, Quat before, Quat now) { if (v.length == COUNT) { adopt(v); System.arraycopy(vis, 0, visOld, 0, COUNT); } prevQ = before; st.q = now; }
}
