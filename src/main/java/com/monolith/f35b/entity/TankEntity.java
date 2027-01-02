package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.TankModel;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.UUID;
import java.util.function.Consumer;

/** T-90M, and the base of everything else on tracks with a turret. The bridge between {@link TankModel} and the world; the driver's client moves it, the rest of the crew send in what they do. */
public class TankEntity extends Entity implements MonolithVehicle, Heavy, Seats.Host {
    public static final int QX = 0, QY = 1, QZ = 2, QW = 3, TURRET = 4, GUN = 5, ENGINE = 6, RPM = 7, TRACK_L = 8, TRACK_R = 9,
            SPEED_L = 10, SPEED_R = 11, WHEEL = 12, HATCH = 24, SHOTS = 25, SHELL = 26, AMMO_AP = 27, AMMO_HE = 28,
            DAMAGE = 29, RECOIL = 30, MG = 31,
            /* the Bradley only */ TOW_UP = 32, TOW = 33, SPARE = 34, RAMP = 35, TROOPS = 36, MISSILE = 37, OUT = 38, TOW_TIMER = 39,
            /* the commander's own gun: where it points against the turret, and whether it fires */ CMD_AZ = 40, CMD_EL = 41, CMD_FIRE = 42, COUNT = 43;
    public static final int MAX_AP = 22, MAX_HE = 21;

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] SYNC = new EntityDataAccessor[COUNT];
    static {
        for (int i = 0; i < COUNT; i++) SYNC[i] = SynchedEntityData.defineId(TankEntity.class, EntityDataSerializers.FLOAT);
    }
    private static final Seats.Sync CREW = Seats.ids(TankEntity.class, 12);

    /** Set by the client. */
    public static Consumer<TankEntity> clientDrive, clientEffects;

    public final float[] vis = new float[COUNT], visOld = new float[COUNT];
    public final TankModel.State st = new TankModel.State(spec());
    public final TankModel.Input in = new TankModel.Input();
    public Quat prevQ = Quat.ID;
    public boolean locallyControlled, exitAllowed, hatchWanted, outsideView;
    /** On rails: somebody else says where it stands, and the ground under it is not asked. See the trailer. */
    public boolean rails;
    public int shots, shell;
    public double hatch, damage;
    public int ap = maxAp(), he = maxHe();
    /** Seconds until the autoloader is done. Kept on both sides; the server's one decides. */
    public double reload;

    private UUID boarding;
    private int hatchHold, restTicks;

    private final Seats seats = new Seats(this, CREW);
    private int[] roles;
    /** The roof gun, turned against the turret; the server lays it. */
    public double cmdAz, cmdEl;
    public boolean cmdFire;
    /** Client: who looks, and from which place. 0 the gunner's sight, 1 the driver's hatch, 2 the cupola, 3 the loader's hatch. */
    public Entity viewer;
    public int view;

    public TankEntity(EntityType<? extends TankEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
        noPhysics = true;                                      // the tracks do the colliding
        vis[QW] = visOld[QW] = 1;
    }

    /** Called while the object is still being built, so these may only return constants. */
    public TankModel.Spec spec() { return TankModel.T90M; }
    /** Which of two barrels fires next: how far it lies to the right of the middle, 0 with a single one. */
    public double barrel() { return spec().barrelX == 0 ? 0 : shots % 2 == 0 ? -spec().barrelX : spec().barrelX; }
    public int maxAp() { return MAX_AP; }
    public int maxHe() { return MAX_HE; }
    /** Ready to fire, seen from the seat. */
    public boolean loadedUp() { return reload <= 0; }
    /** A shot has left: seconds until the next one can. */
    public double fired() { return spec().reload; }
    /** Cannot drive now. */
    public boolean anchored() { return false; }
    /** How many times a hit is weakened by what the vehicle has put up around itself. */
    public double cover() { return 1; }
    public boolean floats() { return false; }
    /** Afloat right now: the hull sits in water. */
    public boolean swims() { return floats() && level().getFluidState(BlockPos.containing(getX(), getY() - 0.45, getZ())).is(net.minecraft.tags.FluidTags.WATER); }
    /** Not to be run over or shot by this vehicle. */
    public boolean friend(Entity e) { return false; }

    // ===================================================================== data
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        for (int i = 0; i < COUNT; i++) b.define(SYNC[i], i == QW ? 1f : i == AMMO_AP ? maxAp() : i == AMMO_HE ? maxHe() : 0f);
        Seats.define(b, CREW);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) { solid().fuel.set(n.getDoubleOr("tank", 1)); solid().load(n); solid().moored(n.getStringOr("moored", ""));
        damage = n.getDoubleOr("damage", 0);
        ap = n.getIntOr("ap", maxAp());
        he = n.getIntOr("he", maxHe());
        st.turret = n.getDoubleOr("turret", 0);
        st.q = new Quat(n.getDoubleOr("qx", 0), n.getDoubleOr("qy", 0), n.getDoubleOr("qz", 0), n.getDoubleOr("qw", 1)).normalize();
        st.pos = new V3(getX(), getY(), getZ());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) { o.putDouble("tank", solid().fuel.left()); solid().save(o); o.putString("moored", solid().moored());
        o.putDouble("damage", damage);
        o.putInt("ap", ap);
        o.putInt("he", he);
        o.putDouble("turret", st.turret);
        o.putDouble("qx", st.q.x); o.putDouble("qy", st.q.y); o.putDouble("qz", st.q.z); o.putDouble("qw", st.q.w);
    }

    // ================================================================ behaviour
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean shouldBeSaved() { return !rails && super.shouldBeSaved(); }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean canAddPassenger(Entity p) { return getPassengers().size() < seats.count(); }
    @Override public boolean dismountsUnderwater() { return false; }
    @Override public boolean mayLeave() { return exitAllowed; }
    @Override public boolean mayLeave(Entity who) { return exitAllowed || seats.roleOf(who) == Seats.RIDER; }
    /** Only the driver moves it; a gunner alone in the turret leaves the hull to the server. */
    @Override public LivingEntity getControllingPassenger() { return seats.at(Seats.DRIVER) instanceof LivingEntity le ? le : null; }

    // ===================================================================== crew
    /** Men who fight the vehicle: driver, gunner, commander, and a loader where the gun is fed by hand. */
    public int crew() { return 3; }
    /** Places for those who only ride. */
    protected int riders() { return 0; }
    @Override public Seats seats() { return seats; }
    @Override public float doorPitch() { return 0.62f; }
    @Override public V3 place(int seat) { int r = seats.role(seat); return eyeFor(r == Seats.DRIVER ? 1 : r == Seats.GUNNER ? 0 : r == Seats.COMMANDER ? 2 : 3, false); }
    @Override public int[] roles() {
        if (roles == null) {
            int c = Math.max(1, Math.min(4, crew())), n = Math.min(12, c + riders());
            int[] r = new int[n];
            for (int i = 0; i < n; i++) r[i] = i < c ? i : Seats.RIDER;            // driver, gunner, commander, loader count 0 to 3
            roles = r;
        }
        return roles;
    }
    @Override public boolean busy() { return st.vel.len() > 4; }
    @Override public void stepOut(Player p) { if (seats.roleOf(p) != Seats.DRIVER) letOut(p, false); }
    @Override protected void addPassenger(Entity p) { super.addPassenger(p); seats.board(p); }
    /** What the one who has just got out was. */
    protected int lastRole = -1;
    @Override protected void removePassenger(Entity p) { lastRole = seats.roleOf(p); seats.left(p); super.removePassenger(p); }
    /** Whoever lays the gun now, man or soldier. */
    public LivingEntity gunner() { return seats.acts(Seats.GUNNER) instanceof LivingEntity le ? le : getControllingPassenger(); }
    /** A loader's hands make the gun ready sooner. */
    public double quick() { return seats.at(Seats.LOADER) instanceof Player ? 0.8 : 1; }
    /** Name of the model, for whatever has to be looked up about it. */
    public String model() { return EntityType.getKey(getType()).getPath(); }
    /** Where the roof gun turns, in the model's frame; null if the vehicle has none. */
    public V3 roofGun() { return Mounts.pivot(model(), "rws"); }
    /** The commander has a gun of his own and somebody else lays the main one. */
    public boolean cupola() { return roofGun() != null && seats.at(Seats.COMMANDER) instanceof Player c && seats.acts(Seats.GUNNER) != c; }
    public V3 roofDir() {
        Quat t = st.q.mul(Quat.axisAngle(new V3(0, 1, 0), st.turret + cmdAz));
        return t.rot(new V3(0, Math.sin(cmdEl), -Math.cos(cmdEl)));
    }
    public V3 roofMuzzle() { V3 m = roofGun(); return m == null ? null : TankModel.onTurret(st, m.add(new V3(0, 0.12, 0))).add(roofDir().mul(1.1)); }
    public boolean isFlyingVehicle() { return true; }

    protected AABB makeBoundingBox(Vec3 at) {
        return new AABB(at.x - 2.6, at.y - spec().cg, at.z - 2.6, at.x + 2.6, at.y + spec().top, at.z + 2.6);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (Shells.load(this, player, hand)) return InteractionResult.SUCCESS;
        if (held.is(Items.TNT) && wantsAmmo() && Shells.free(this)) {      // resupply in the field
            if (!level().isClientSide()) {
                resupply();
                if (!player.hasInfiniteMaterials()) held.shrink(1);
                playSound(MonolithF35B.SND_TANK_LOAD, 0.8f, 1f);
            }
            return InteractionResult.SUCCESS;
        }
        relieve(player);
        if (player.isSecondaryUseActive() || player.getVehicle() == this || seats.full()) return InteractionResult.PASS;
        if (!level().isClientSide()) {
            if (getPassengers().isEmpty()) boarding = player.getUUID();          // the first one waits for the hatch
            else { exitAllowed = false; player.startRiding(this); }             // the rest follow him in
        }
        return InteractionResult.SUCCESS;
    }

    /** The soldier at the gun gives up his seat to the player he serves. */
    protected void relieve(Player p) {
        if (level().isClientSide() || !(seats.in(0) instanceof SoldierEntity s) || !s.friend(p)) return;
        vis[MG] = 0;
        s.stopRiding();
    }

    protected boolean wantsAmmo() { return ap < maxAp() || he < maxHe(); }
    protected void resupply() { ap = Math.min(maxAp(), ap + 4); he = Math.min(maxHe(), he + 4); }

    /** The gunner pulled a trigger; the server decides whether anything happens. */
    public void trigger(int type) {
        boolean explosive = type == ShellEntity.HE;
        if (reload > 0.3 || (explosive ? he : ap) <= 0) return;
        if (explosive) he--; else ap--;
        reload = spec().reload * quick();
        ShellEntity.fire(this, explosive ? ShellEntity.HE : ShellEntity.AP);
    }

    /** Whoever tells the soldier at the levers where to go: the patrol of a base. */
    public interface Helm {
        /** Sets drive, turn and brake; prey: what the gun is being laid on, or null. @return whether the hatches may stand open */
        boolean steer(TankEntity t, Entity prey);
        /** Where the gun looks while there is nothing to shoot at, a direction; null: where it is. */
        V3 view(TankEntity t);
    }
    public Helm helm;

    // ------------------------------------------------------- a soldier at the gun
    private Entity prey;
    /** Shell for armour and for everything else. */
    protected int shellFor(boolean armour) { return armour ? ShellEntity.AP : ShellEntity.HE; }
    protected boolean automatic() { return false; }
    /** What the machine gun next to the big one fires. */
    protected int mgKind() { return ShellEntity.MG; }

    private void serve(ServerLevel sl, SoldierEntity s) {
        in.drive = in.turn = 0; in.brake = true; in.engineOn = true;
        vis[MG] = 0;
        if (Jam.on(this)) { in.aim = null; return; }
        V3 o = TankModel.onTurret(st, new V3(spec().turretX, spec().gunY, spec().gunZ));
        Vec3 eye = new Vec3(o.x, o.y + 0.7, o.z);
        if (tickCount % 10 == 0) prey = s.prey(sl, this, eye, prey);
        if (tickCount % 600 == 0) resupply();
        if (helm != null) hatchWanted = helm.steer(this, prey != null && prey.isAlive() ? prey : null);
        if (prey == null || !prey.isAlive()) { in.aim = helm == null ? null : helm.view(this); return; }
        boolean armour = prey instanceof MonolithVehicle && !(prey instanceof DroneEntity);
        shell = shellFor(armour);
        Vec3 c = prey.position().add(0, prey.getBbHeight() * (prey instanceof MonolithVehicle ? 0.35 : 0.55), 0), v = prey.getDeltaMovement();
        double t = c.distanceTo(eye) / (ShellEntity.SPEED[shell] / 20);
        c = c.add(v.scale(t));
        in.aim = new V3(c.x - o.x, c.y - o.y + 0.5 * 9.81 / 400 * ShellEntity.DROP[shell] * t * t, c.z - o.z);
        if (TankModel.bore(st).dot(in.aim.norm()) < 0.99985) return;
        if (tickCount % 4 == 0) {                                          // nobody of ours between the gun and the target
            ShellEntity.Hit h = ShellEntity.trace(sl, this, new Vec3(o.x, o.y, o.z), c, this);
            clear = h == null || h.entity() == prey || h.at().distanceTo(c) < 3 || h.entity() != null && !s.friend(h.entity());
        }
        if (!clear) return;
        if (!armour && tickCount % 60 < 34) { vis[MG] = 1; if (tickCount % 2 == 0) ShellEntity.fire(this, mgKind()); }
        if (reload > 0 || !armour && !automatic() && c.distanceTo(eye) < 22) return;
        int had = ap + he;
        trigger(shell);
        if (ap + he < had) { TankModel.fire(st); shots++; }
    }
    private boolean clear;

    private void boarding() {
        if (boarding != null) {
            Player p = level().getPlayerByUUID(boarding);
            if (p == null || p.isPassenger() || p.distanceToSqr(this) > 144) boarding = null;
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
        if (!hasPassenger(p) || !force && st.vel.len() > 1.5) return;
        exitAllowed = true;
        hatchHold = 40;
        p.stopRiding();
        exitAllowed = getPassengers().isEmpty();
    }

    /** Where the one who watches on this client has his eyes. */
    public V3 eyeAt() { return eyeFor(view, outsideView); }

    /** @param place 0 the gunner's sight, 1 the driver's hatch, 2 the cupola, 3 the loader's hatch */
    public V3 eyeFor(int place, boolean outside) {
        TankModel.Spec k = spec();
        V3 local = outside ? k.chase : place == 1 ? driverEye() : place == 2 ? cupolaEye() : place == 3 ? new V3(-k.eye.x, k.eye.y, k.eye.z + 0.45) : k.eye;
        V3 p = place == 1 ? st.pos.add(st.q.rot(new V3(outside ? 0 : local.x, local.y - k.cg, outside ? 0 : local.z))) : TankModel.onTurret(st, local);
        double up = Math.max(0, Math.min(1, (st.q.up().y - 0.25) / 0.45));                 // overturned: look from above the wreck, not from under the turf
        return up >= 1 ? p : p.mul(up).add(st.pos.add(new V3(0, local.y - k.cg + 0.5, 0)).mul(1 - up));
    }
    /** Head out of the hatch in front of the turret. */
    protected V3 driverEye() {
        V3 h = Mounts.pivot(model(), "hullhatch");
        TankModel.Spec k = spec();
        return h != null ? new V3(h.x, h.y + 0.5, h.z) : new V3(0, k.hullHi.y + k.cg + 0.45, k.hullLo.z * 0.55);
    }
    /** Behind the roof gun, or in the turret hatch where there is none. */
    protected V3 cupolaEye() {
        V3 g = roofGun(), h = Mounts.pivot(model(), "hatch");
        TankModel.Spec k = spec();
        return g != null ? new V3(g.x, g.y + 0.34, g.z + 0.62) : h != null ? new V3(h.x, h.y + 0.5, h.z) : new V3(-k.eye.x, k.eye.y + 0.1, k.eye.z + 0.2);
    }
    /** Which of the eyes a passenger has. */
    public int placeOf(Entity p) {
        if (seats.acts(Seats.GUNNER) == p) return 0;
        int r = seats.roleOf(p);
        return r == Seats.DRIVER ? 1 : r == Seats.COMMANDER ? 2 : 3;
    }

    /** The gunner looks through the roof sight, the driver and the commander out of their hatches; from outside the camera circles the vehicle. */
    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        if (!hasPassenger(p)) return;
        V3 w = level().isClientSide() && p == viewer ? eyeAt() : eyeFor(placeOf(p), false);
        move.accept(p, w.x, w.y - p.getEyeHeight(), w.z);
    }

    /** What the gun has to be given so that this shell lands on that spot. */
    public V3 lay(Vec3 at, int shell) {
        V3 trunnion = TankModel.onTurret(st, new V3(spec().turretX, spec().gunY, spec().gunZ));
        V3 d = new V3(at.x - trunnion.x, at.y - trunnion.y, at.z - trunnion.z);
        if (d.len() < 12) d = d.norm().mul(12);                                           // too close to converge on
        shell = Math.max(0, Math.min(ShellEntity.SPEED.length - 1, shell));
        double time = straight() ? 0 : d.len() / ShellEntity.SPEED[shell];
        return d.sub(st.vel.mul(time)).add(new V3(0, 0.5 * 9.81 * ShellEntity.DROP[shell] * time * time, 0));
    }
    /** Its shot does not drop. */
    protected boolean straight() { return false; }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity p) {
        V3 side = st.q.right().mul(-2.9);
        double x = getX() + side.x, z = getZ() + side.z;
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
        reload = Math.max(0, reload - 0.05);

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
            Player gunner = seats.remote(Seats.GUNNER);
            if (getControllingPassenger() == null) {
                boarding();
                in.drive = in.turn = 0; in.brake = true; in.aim = null;
                boolean tablet = gunner == null && tablet((ServerLevel) level());
                if (gunner == null) { if (!tablet) in.engineOn = false; vis[MG] = 0; }
                else {                                                                    // somebody sits at the gun and nobody drives: the turret is his, the hull stands
                    in.engineOn = st.engine > 0.5 || in.engineOn;
                    shell = seats.chosen(Seats.GUN);
                    boolean live = seats.held(Seats.GUN, Seats.LIVE) && !Jam.on(this);
                    in.aim = live ? lay(seats.spot(Seats.GUN), shell) : null;
                    vis[MG] = live && seats.held(Seats.GUN, Seats.SECOND) ? 1 : 0;
                    if (vis[MG] > 0.5f && tickCount % 2 == 0) ShellEntity.fire(this, mgKind());
                }
                // a parked tank on solid ground costs nothing
                restTicks = gunner == null && !tablet && st.vel.len() < 0.02 && st.omega.len() < 0.01 && st.recoil == 0 ? restTicks + 1 : 0;
                if (rails) restTicks = 0; else
                if (solid().adrift()) { st.vel = V3.ZERO; st.omega = V3.ZERO; } else if (restTicks < 30 || solid().riding() || tickCount % 20 == 0) simulate();
            } else if (getControllingPassenger() instanceof SoldierEntity s) {
                serve((ServerLevel) level(), s);
                simulate();
            } else {
                if (gunner != null) { shell = seats.chosen(Seats.GUN); vis[MG] = seats.held(Seats.GUN, Seats.SECOND) && !Jam.on(this) ? 1 : 0; }
                if (vis[MG] > 0.5f && tickCount % 2 == 0 && !Jam.on(this)) ShellEntity.fire(this, mgKind());
            }
            roof((ServerLevel) level());
            crush();
            fillVis();
            for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]);
            if (rails) damage = 0;                                                                // a machine that is led by a script is not hurt: what becomes of it is the script's as well
            else if (damage >= 1) explode();
        }
    }

    /** Nobody is aboard, but there may be an order from a pocket computer. @return true while it is being carried out */
    protected boolean tablet(ServerLevel sl) { return false; }

    /** The commander's gun follows his eyes; without him it looks where the big one looks. */
    private void roof(ServerLevel sl) {
        V3 mount = roofGun();
        if (mount == null) return;
        boolean own = cupola() && seats.held(Seats.CUPOLA, Seats.LIVE) && !Jam.on(this);
        double az = 0, el = Math.max(0, st.gun);
        if (own) {
            V3 o = TankModel.onTurret(st, mount.add(new V3(0, 0.12, 0))), at = seats.aim(Seats.CUPOLA);
            V3 d = new V3(at.x - o.x, at.y - o.y, at.z - o.z);
            double t = d.len() / ShellEntity.SPEED[ShellEntity.HMG];
            d = st.q.mul(Quat.axisAngle(new V3(0, 1, 0), st.turret)).inv(d.add(new V3(0, 0.5 * 9.81 * ShellEntity.DROP[ShellEntity.HMG] * t * t, 0)).norm());
            az = Math.atan2(-d.x, -d.z); el = Math.max(Math.toRadians(-12), Math.min(Math.toRadians(62), Math.asin(Math.max(-1, Math.min(1, d.y)))));
        }
        double da = Math.atan2(Math.sin(az - cmdAz), Math.cos(az - cmdAz)), step = Math.toRadians(5);
        cmdAz += Math.max(-step, Math.min(step, da)); cmdEl += Math.max(-step * 0.7, Math.min(step * 0.7, el - cmdEl));
        if (cmdAz > Math.PI) cmdAz -= 2 * Math.PI; else if (cmdAz < -Math.PI) cmdAz += 2 * Math.PI;
        cmdFire = own && seats.held(Seats.CUPOLA, Seats.FIRE) && Math.abs(da) < 0.12;
        if (cmdFire && tickCount % 2 == 0) {
            V3 d = roofDir().add(new V3(sl.random.nextGaussian(), sl.random.nextGaussian(), sl.random.nextGaussian()).mul(0.003)).norm();
            ShellEntity.launch(sl, this, roofMuzzle(), d, ShellEntity.HMG, st.vel);
        }
    }

    /** Server: the trigger of whoever lays the gun. With a driver at his own controls the hull is his, and he hears of the shot through the ammunition count. */
    public void pull(Player by, int code) {
        if (!mayPull(by, code)) return;
        double was = reload; int had = ap + he;
        trigger(code);
        if (code < 100 && (reload > was + 1e-6 || ap + he < had)) shotBy(by);
    }
    /** Server: a shot that did not come from the driver's own hand. Everybody sees the flash from here; the driver's side adds the recoil to the hull it moves. */
    protected void shotBy(Player by) {
        if (getControllingPassenger() == by) return;
        shots++;
        if (!(getControllingPassenger() instanceof Player)) TankModel.fire(st);
    }
    /** Shells belong to the gunner, everything else the vehicle can do to the commander; an empty chair is covered by the man below. */
    protected boolean mayPull(Player by, int code) { return seats.acts(code < 100 ? Seats.GUNNER : Seats.COMMANDER) == by; }

    protected float synced(int i) { return entityData.get(SYNC[i]); }
    /** What the server decides, even for the client that drives. */
    protected void fromServer() {
        ap = Math.round(synced(AMMO_AP));
        he = Math.round(synced(AMMO_HE));
        damage = synced(DAMAGE);
        cmdAz = synced(CMD_AZ); cmdEl = synced(CMD_EL); cmdFire = synced(CMD_FIRE) > 0.5f;
        if (seats.remote(Seats.GUNNER) != null) {                                         // another man's shot: the hull that I move has to feel it
            vis[MG] = synced(MG); shell = Math.round(synced(SHELL));
            int n = Math.round(synced(SHOTS));
            if (n > shots && tickCount > 20) { TankModel.fire(st); reload = fired() * quick(); }
            shots = n;
        }
    }

    public void simulate() {
        if (solid.lashed()) return;                                       // somebody else's problem, see LashEntity
        st.pos = new V3(getX(), getY(), getZ());
        st.ready = com.monolith.f35b.physics.Ahead.road(level(), getX(), getZ(), st.vel.x, st.vel.z, st.ready);
        columns.begin(st, getY() + 1.1);
        in.limit = swims() ? 0.21 : 1;
        if (anchored()) { in.drive = in.turn = 0; in.brake = true; }
        Solid g = solid.begin(this::groundAt);
        if (solid.stalled()) { in.engineOn = false; in.drive = in.turn = 0; }                    // water in the engine
        in.free = solid.roped() && !isVehicle();                             // on a rope, out of gear
        if (in.free) in.brake = false;
        for (int i = 0; i < 4; i++) { TankModel.step(st, in, 0.0125, g); solid.step(0.0125, i); }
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
        v[TURRET] = (float) st.turret; v[GUN] = (float) st.gun; v[ENGINE] = (float) st.engine; v[RPM] = (float) st.rpm;
        v[TRACK_L] = (float) st.trackL; v[TRACK_R] = (float) st.trackR; v[SPEED_L] = (float) st.speedL; v[SPEED_R] = (float) st.speedR;
        for (int i = 0; i < 12; i++) v[WHEEL + i] = (float) st.wheel[i];
        v[HATCH] = (float) hatch; v[SHOTS] = shots; v[SHELL] = shell; v[RECOIL] = (float) st.recoil;
        v[AMMO_AP] = ap; v[AMMO_HE] = he; v[DAMAGE] = (float) damage;
        v[CMD_AZ] = (float) cmdAz; v[CMD_EL] = (float) cmdEl; v[CMD_FIRE] = cmdFire ? 1 : 0;
    }

    /** @param trusted false when the block came from a player's client: ammunition and damage are then ignored. */
    public void adopt(float[] v, boolean trusted) {
        System.arraycopy(v, 0, vis, 0, COUNT);
        st.q = new Quat(v[QX], v[QY], v[QZ], v[QW]).normalize();
        st.turret = v[TURRET]; st.gun = v[GUN]; st.engine = v[ENGINE]; st.rpm = v[RPM];
        st.trackL = v[TRACK_L]; st.trackR = v[TRACK_R]; st.speedL = v[SPEED_L]; st.speedR = v[SPEED_R];
        for (int i = 0; i < 12; i++) st.wheel[i] = v[WHEEL + i];
        st.recoil = v[RECOIL];
        hatch = v[HATCH];
        if (trusted || seats.remote(Seats.GUNNER) == null) { shots = Math.round(v[SHOTS]); shell = Math.round(v[SHELL]); }      // a gunner of his own reports to the server himself
        if (trusted) { ap = Math.round(v[AMMO_AP]); he = Math.round(v[AMMO_HE]); damage = v[DAMAGE]; cmdAz = v[CMD_AZ]; cmdEl = v[CMD_EL]; cmdFire = v[CMD_FIRE] > 0.5f; }
    }

    public float vis(int i, float pt) {
        float d = vis[i] - visOld[i];
        if (i == TURRET || i == CMD_AZ) { if (d > Math.PI) d -= (float) (2 * Math.PI); else if (d < -Math.PI) d += (float) (2 * Math.PI); }
        return visOld[i] + d * pt;
    }

    public Quaternionf renderQuat(float pt) {
        Quat q = Quat.slerp(prevQ, st.q, pt);
        return new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w);
    }

    /** The gunner's client owns the position, so ignore the server echo. */
    public void lerpTo(double x, double y, double z, float yr, float xr, int steps) {
        if (!locallyControlled) setPos(x, y, z);
    }

    // ------------------------------------------------------------------ world
    private final Columns columns = new Columns();

    /** Ground height with a per-tick memory: the suspension asks for the same few columns hundreds of times. */
    private double groundAt(double x, double z) { return columns.at(level(), x, z, this::stand); }
    private double stand(BlockPos.MutableBlockPos p, BlockState s) {
        if (s.isAir() || crushable(p, s)) return Double.NaN;
        if (floats() && s.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) return p.getY() + s.getFluidState().getHeight(level(), p) - 1.12;   // the hull carries itself
        return Columns.shape(level(), p, s);
    }

    public double surface(double x, double z) {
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
        if (grief) for (double a = -1.8; a <= 1.81; a += 0.6) for (double d = 2.4; d <= 3.7; d += 0.6) for (int y = 0; y < 3; y++) {
            BlockPos p = BlockPos.containing(getX() + f.x * d * dir + r.x * a, getY() - 0.6 + y, getZ() + f.z * d * dir + r.z * a);
            BlockState s = sl.getBlockState(p);
            if (s.is(BlockTags.LOGS) && crushable(p, s) && Timber.fell(sl, p, f.mul(dir), v, getControllingPassenger() instanceof Player q ? q : null, null)) continue;          // a living tree goes over as a whole
            if (!s.isAir() && crushable(p, s)) sl.destroyBlock(p, false, this);
        }
        if (v > 2) for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.5, 0.3, 1.5), e -> e.getVehicle() != this && !friend(e) && Matter.struck(this, e))) {
            V3 d = st.q.inv(new V3(e.getX() - getX(), 0, e.getZ() - getZ()));
            if (Math.abs(d.x) < 2.6 && Math.abs(d.z) < 5)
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
        if (amount < 8) return false;                          // fists, arrows and rifles do nothing
        damage += amount / spec().toughness / cover();
        return true;
    }

    /**
     * Where a segment meets the hull or turret: fraction along it, or -1. The face is written to {@code face}:
     * 0 front, 1 side, 2 rear, 3 roof or belly.
     */
    public double traceArmour(Vec3 from, Vec3 to, int[] face) {
        double best = -1;
        for (int k = 0; k < 2; k++) {
            V3 a = st.q.inv(new V3(from.x - getX(), from.y - getY(), from.z - getZ())), b = st.q.inv(new V3(to.x - getX(), to.y - getY(), to.z - getZ()));
            V3 lo = spec().hullLo, hi = spec().hullHi;
            if (k == 1) {
                Quat t = Quat.axisAngle(new V3(0, 1, 0), -st.turret);
                V3 o = new V3(spec().turretX, 0, spec().turretZ);
                a = t.rot(a.sub(o)); b = t.rot(b.sub(o));
                lo = spec().turretLo; hi = spec().turretHi;
            }
            double t0 = 0, t1 = 1; int fc = 3;
            double[] p = {a.x, a.y, a.z}, d = {b.x - a.x, b.y - a.y, b.z - a.z}, l = {lo.x, lo.y, lo.z}, h = {hi.x, hi.y, hi.z};
            boolean miss = false;
            for (int i = 0; i < 3 && !miss; i++) {
                if (Math.abs(d[i]) < 1e-9) { miss = p[i] < l[i] || p[i] > h[i]; continue; }
                double u = (l[i] - p[i]) / d[i], v = (h[i] - p[i]) / d[i];
                if (Math.min(u, v) > t0) { t0 = Math.min(u, v); fc = i == 0 ? 1 : i == 1 ? 3 : d[2] > 0 ? 0 : 2; }
                t1 = Math.min(t1, Math.max(u, v));
                miss = t0 > t1;
            }
            if (!miss && (best < 0 || t0 < best)) { best = t0; face[0] = fc; }
        }
        return best;
    }

    /** From which side a round comes: 0 the front, 1 a side, 2 the rear, 3 from above. */
    int side(Vec3 from, Vec3 to) { V3 d = st.q.inv(new V3(to.x - from.x, to.y - from.y, to.z - from.z)); double x = Math.abs(d.x), y = Math.abs(d.y), z = Math.abs(d.z); return y > x && y > z ? 3 : x > z ? 1 : d.z > 0 ? 0 : 2; }

    public void shellHit(int face, int type) {
        double k = 1 / spec().armour[face] / cover();
        if (type == ShellEntity.AP152) { damage += k * new double[]{0.55, 1.0, 1.2, 1}[face]; clang(type); return; }
        if (type == ShellEntity.HE152) { damage += k * new double[]{0.24, 0.45, 0.65, 0.7}[face]; clang(type); return; }
        if (type == ShellEntity.AP128) { damage += k * new double[]{0.45, 0.85, 1.1, 0.9}[face]; clang(type); return; }
        if (type == ShellEntity.HESH) { damage += k * new double[]{1.05, 1.4, 1.6, 1.6}[face]; clang(type); return; }
        if (type == ShellEntity.FLAK) { damage += k * new double[]{0.004, 0.02, 0.035, 0.03}[face]; clang(type); return; }
        double[] apD = {0.28, 0.52, 0.85, 0.7}, heD = {0.12, 0.25, 0.35, 0.4};
        double[] other = type == ShellEntity.CANNON ? new double[]{0.004, 0.02, 0.035, 0.03} : type == ShellEntity.DART ? new double[]{0.006, 0.03, 0.06, 0.04}
                : type == ShellEntity.ROCKET ? new double[]{0.07, 0.15, 0.22, 0.20} : new double[]{0.55, 0.85, 1, 1};
        damage += k * (type == ShellEntity.AP ? apD[face] : type == ShellEntity.HE ? heD[face] : type == ShellEntity.MG ? 0 : other[face]);
        clang(type);
    }

    /** The slug of a rail gun: twice the armour helps only by half as much again. */
    public void railed(int face) { damage += new double[]{1.25, 1.9, 2.2, 2.0}[face] / Math.pow(spec().armour[face], 0.6) / cover(); clang(ShellEntity.AP); }

    protected void clang(int type) {
        if (type != ShellEntity.MG && type != ShellEntity.CANNON && type != ShellEntity.DART && type != ShellEntity.FLAK) playSound(MonolithF35B.SND_TANK_HIT, 1f, 0.95f + random.nextFloat() * 0.1f);
        else if (random.nextInt(3) == 0) playSound(MonolithF35B.SND_TANK_HIT, 0.15f, 1.8f);
    }

    // =============================================================== shared physics
    private final Solid solid = new Solid(this);
    /** What it runs on, see {@link Tracks}. */
    public final Tracks.Pair tracks = new Tracks.Pair();
    @Override public Solid solid() { return solid; }
    @Override public com.monolith.f35b.physics.Rigid rigid() { return st; }
    @Override public com.monolith.f35b.physics.Body.Shape hullShape() { return com.monolith.f35b.physics.Shapes.tank(spec()); }
    @Override public boolean own() { return locallyControlled; }
    /** What the server last said of it, taken at once: for the game that sits down at the controls of a machine that has not yet lived a tick here, and would drive it off as all machines are born, nose to the north. */
    public void heard() { float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]); if (v[QX] == 0 && v[QY] == 0 && v[QZ] == 0 && v[QW] == 0) return; adopt(v, true); prevQ = st.q; }
    @Override public void harm(double share) { damage += share * Math.min(1, 700 / spec().toughness); }
    @Override public net.minecraft.world.entity.InterpolationHandler getInterpolation() { return solid == null ? null : solid.glide; }
    @Override public boolean swimming() { return floats(); }
    @Override public float[] frozen() { float[] v = vis.clone(); v[ENGINE] = 0; for (int i = 32; i < COUNT; i++) v[i] = 0; return v; }
    @Override public void thaw(float[] v, Quat before, Quat now) { if (v.length == COUNT) { adopt(v, true); System.arraycopy(vis, 0, visOld, 0, COUNT); } prevQ = before; st.q = now; }
}
