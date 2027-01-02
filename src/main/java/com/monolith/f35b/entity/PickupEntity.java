package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Boots;
import com.monolith.f35b.physics.Pickup;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.monolith.f35b.Fx;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.function.Consumer;

/**
 * A pickup truck, or any vehicle of the convoy: jeeps, trucks, carriers. The driver's client moves it; seats, doors, lights, cargo and the weapon belong to the server.
 * In {@link #vis} everything below DRIVEN comes from the driver, everything above from the server.
 */
public class PickupEntity extends Entity implements MonolithVehicle, Heavy {
    public static final int QX = 0, QY = 1, QZ = 2, QW = 3, ENGINE = 4, RPM = 5, STEER = 6, ROLL = 7, SPEED = 8, WHEEL = 9, BRAKE = 17, SKID = 18, GEAR = 19, HIT = 20, AFLOAT = 21, DRIVEN = 22,
            AZ = 22, EL = 23, DOOR = 24, GATE = 28, LIGHTS = 29, HORN = 30, SHOTS = 31, AMMO = 32, SPARE = 33, RELOAD = 34, DAMAGE = 35, NPC = 36,
            /** The tool: 0 up .. 1 down (or folded .. out), the second and the third joint of the arm, what is in the tank or the bucket 0..1, whether it is at work this moment. */ TOOL = 37, ARM = 38, BUCKET = 39, LOAD = 40, BUSY = 41, SEAT = 42, SEATS = 26, /** Who lies in the boot, his number or -1. */ BOOT = SEAT + SEATS, COUNT = BOOT + 1;
    /** Orders from the people inside. */
    public static final int O_SEAT = 0, O_LIGHTS = 1, O_HORN = 2, O_TRUNK = 3, O_RELOAD = 4, O_NPC = 5;

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] SYNC = new EntityDataAccessor[COUNT];
    static { for (int i = 0; i < COUNT; i++) SYNC[i] = SynchedEntityData.defineId(PickupEntity.class, EntityDataSerializers.FLOAT); }
    /** What lies in the boot for all to see, see {@link Trunks}. */
    private static final java.util.List<EntityDataAccessor<ItemStack>> GOODS = java.util.stream.IntStream.range(0, Trunks.SHOWN).mapToObj(i -> SynchedEntityData.defineId(PickupEntity.class, EntityDataSerializers.ITEM_STACK)).toList();

    public static Consumer<PickupEntity> clientDrive, clientEffects;

    public final Pickup.Spec spec;
    public final float[] vis = new float[COUNT], visOld = new float[COUNT];
    public final Pickup.State st = new Pickup.State();
    public final Pickup.Input in = new Pickup.Input();
    public Quat prevQ = Quat.ID;
    /** Client only. Degrees the vehicle has turned and the local passenger has not followed yet; eye 1: looking through the weapon's sight. */
    public boolean locallyControlled;
    public float turnLeft;
    public int eye;

    // server
    final Trunk trunk;
    public net.minecraft.world.Container body() { return trunk; }
    /** The driver wants the tool down; positions of the bridge that has been laid; other things that Works keeps here. */
    boolean down;
    int step;
    java.util.List<BlockPos> laid = new java.util.ArrayList<>();
    final java.util.Map<java.util.UUID, Double> fares = new java.util.HashMap<>();
    /** Where the load of the crane was a tick ago. */
    V3 was;
    private final int[] doorHold = new int[4];
    private int gateHold, restTicks, cool, burst, pause;
    boolean trigger;
    Vec3 aimed;
    private Player viewer;
    private AbstractContainerMenu menu;
    private Entity prey;
    private int lastSeat = -1;

    final class Trunk extends Trunks.Box {
        Trunk(int n) { super(PickupEntity.this, n); }
        @Override public void setChanged() { super.setChanged(); stirred = true; }
    }
    /** Something has been put in or taken out since it was last shown. */
    private boolean stirred = true;
    private Entity entering;

    public PickupEntity(EntityType<? extends PickupEntity> type, Level level, Pickup.Spec spec) {
        super(type, level);
        this.spec = spec;
        trunk = new Trunk(spec.trunk);
        blocksBuilding = true;
        noPhysics = true;
        vis[QW] = visOld[QW] = 1;
        vis[AMMO] = spec.belt; vis[SPARE] = spec.spare; vis[LOAD] = spec.role == Pickup.TIP ? 0 : 1;
        for (int i = 0; i < SEATS; i++) vis[SEAT + i] = -1;
        vis[BOOT] = -1;
        if (spec.role == Pickup.DIG) { vis[EL] = 0.95f; vis[ARM] = -2.2f; vis[BUCKET] = -0.5f; }
        if (spec.role == Pickup.LIFT) {                                                     // at rest the hook hangs before the bumper: over the cab it would hang among the crew
            double len = Math.max(spec.arm[2], (spec.pivotZ - spec.nose + 0.32 - spec.arm[1]) / Math.cos(0.12)); vis[EL] = 0.12f; vis[ARM] = (float) len; vis[BUCKET] = (float) (spec.arm[0] + len * Math.sin(0.12) - 1.25); Works.crane(this);
        }
        System.arraycopy(vis, 0, visOld, 0, COUNT);
    }

    // ===================================================================== data
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) { for (int i = 0; i < COUNT; i++) b.define(SYNC[i], i == QW ? 1f : i >= SEAT ? -1f : 0f); b.define(WORK, 0); for (EntityDataAccessor<ItemStack> g : GOODS) b.define(g, ItemStack.EMPTY); }

    @Override
    protected void readAdditionalSaveData(ValueInput n) { solid().fuel.set(n.getDoubleOr("tank", 1)); solid().moored(n.getStringOr("moored", ""));
        vis[DAMAGE] = (float) n.getDoubleOr("damage", 0);
        vis[AMMO] = n.getIntOr("ammo", spec.belt);
        vis[SPARE] = n.getIntOr("spare", spec.spare);
        vis[LIGHTS] = n.getBooleanOr("lights", false) ? 1 : 0;
        vis[LOAD] = (float) n.getDoubleOr("load", 1); down = n.getBooleanOr("down", false); vis[TOOL] = down ? 1 : 0;
        int[] l = n.getIntArray("laid").orElse(new int[0]); laid.clear(); for (int i = 0; i + 2 < l.length; i += 3) laid.add(new BlockPos(l[i], l[i + 1], l[i + 2]));
        st.q = new Quat(n.getDoubleOr("qx", 0), n.getDoubleOr("qy", 0), n.getDoubleOr("qz", 0), n.getDoubleOr("qw", 1)).normalize();
        st.pos = new V3(getX(), getY(), getZ());
        ContainerHelper.loadAllItems(n, trunk.items);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) { o.putDouble("tank", solid().fuel.left()); o.putString("moored", solid().moored());
        o.putDouble("damage", vis[DAMAGE]);
        o.putInt("ammo", (int) vis[AMMO]);
        o.putInt("spare", (int) vis[SPARE]);
        o.putBoolean("lights", vis[LIGHTS] > 0.5f);
        o.putDouble("load", vis[LOAD]); o.putBoolean("down", down);
        if (!laid.isEmpty()) { int[] l = new int[laid.size() * 3]; for (int i = 0; i < laid.size(); i++) { BlockPos b = laid.get(i); l[i * 3] = b.getX(); l[i * 3 + 1] = b.getY(); l[i * 3 + 2] = b.getZ(); } o.putIntArray("laid", l); }
        o.putDouble("qx", st.q.x); o.putDouble("qy", st.q.y); o.putDouble("qz", st.q.z); o.putDouble("qw", st.q.w);
        ContainerHelper.saveAllItems(o, trunk.items);
    }

    // ===================================================================== crew
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean canAddPassenger(Entity p) { return p == entering || !full(); }
    /** Every seat is taken; whoever lies in the boot has none. */
    public boolean full() { return getPassengers().size() - (stowed() != null ? 1 : 0) >= spec.seats.length; }
    @Override public boolean dismountsUnderwater() { return false; }
    /** No hatches to wait for, but nobody steps out at speed. */
    @Override public boolean mayLeave() { return st.vel.len() < 7; }
    public boolean isFlyingVehicle() { return true; }

    // --------------------------------------------------------------------- the boot
    /** The man in the boot, or null. */
    public Entity stowed() { int id = Math.round(vis[BOOT]); if (id >= 0) for (Entity p : getPassengers()) if (p.getId() == id) return p; return null; }
    public boolean stowed(Entity p) { return p != null && p.getVehicle() == this && Math.round(vis[BOOT]) == p.getId(); }
    /** Somebody could lie down in it now. */
    public boolean berth() { Boots.Boot b = Boots.of(spec.id); return b != null && b.man() != null && stowed() == null; }
    /** Into the boot with him; the lid goes up and falls shut over him. */
    public boolean stow(Entity p) {
        if (level().isClientSide() || !berth()) return false;
        entering = p; boolean ok = p.startRiding(this, true, true); entering = null;
        return ok;
    }
    /** What is to be seen lying in it, as far as the server has told: nothing while the lid is shut. */
    public ItemStack goods(int i) { return entityData.get(GOODS.get(i)); }
    private void show() {
        Boots.Boot b = Boots.of(spec.id); if (b == null || tickCount % 5 != 0) return;
        boolean seen = b.open() || gateHold > 0 || vis[GATE] > 0;
        if (seen ? !stirred && shows : !shows) return;
        ItemStack[] l = seen ? Trunks.shown(trunk) : null; stirred = false; shows = seen;
        for (int i = 0; i < GOODS.size(); i++) { ItemStack s = l == null ? ItemStack.EMPTY : l[i]; if (!ItemStack.matches(entityData.get(GOODS.get(i)), s)) entityData.set(GOODS.get(i), s); }
    }
    private boolean shows;

    /** Seat of this passenger, or -1. */
    public int seatOf(Entity p) {
        if (p != null) for (int i = 0; i < spec.seats.length; i++) if (Math.round(vis[SEAT + i]) == p.getId()) return i;
        return -1;
    }
    public Entity in(int seat) {
        if (seat < 0) return null;
        int id = Math.round(vis[SEAT + seat]);
        if (id >= 0) for (Entity p : getPassengers()) if (p.getId() == id) return p;
        return null;
    }
    @Override public LivingEntity getControllingPassenger() { return in(0) instanceof LivingEntity le ? le : null; }

    /** Who works the weapon: the man at the gun; for the rocket pod and the turrets the one beside the driver, or the driver when he is alone. */
    public LivingEntity operator() {
        if (spec.weapon == Pickup.NONE) return (spec.role == Pickup.DIG || spec.role == Pickup.LIFT) && in(0) instanceof LivingEntity le ? le : null;
        Entity e = spec.gunner() >= 0 ? in(spec.gunner()) : in(1) != null ? in(1) : in(0);
        return e instanceof LivingEntity le ? le : null;
    }

    private void take(Entity p, int seat) {
        int was = seatOf(p);
        boolean inside = was >= 0 && spec.seats[was].door() >= 0 && spec.seats[seat].door() >= 0;      // over the seats inside the cab: no door moves
        if (was >= 0) { vis[SEAT + was] = -1; if (!inside) opened(was); }
        vis[SEAT + seat] = p.getId();
        if (!inside) opened(seat);
    }
    private void opened(int seat) {
        int d = spec.seats[seat].door();
        if (d >= 0) { if (doorHold[d] == 0) playSound(MonolithF35B.SND_CAR_DOOR, 0.5f, 1.25f); doorHold[d] = 22; }
        else if (d == -1) gateHold = Math.max(gateHold, 24);
    }
    /** For a prisoner: a place at no controls and at no gun. */
    private int back() { for (int i = spec.seats.length - 1; i >= 1; i--) if (i != spec.gunner() && in(i) == null) return i; return -1; }
    private int free(int from) {
        int n = spec.seats.length;
        for (int k = 0; k < n; k++) { int i = (from + k) % n; if (in(i) == null) return i; }
        return -1;
    }

    @Override
    protected void addPassenger(Entity p) {
        super.addPassenger(p);
        if (p == entering) { vis[BOOT] = p.getId(); gateHold = Math.max(gateHold, 18); playSound(MonolithF35B.SND_CAR_DOOR, 0.6f, 0.9f); return; }
        if (!level().isClientSide() && seatOf(p) < 0) {
            int w = p instanceof Player ? Seats.wished(this, p) : -1;
            int f = w >= 0 && w < spec.seats.length && in(w) == null ? w : p instanceof SoldierEntity s && s.yield > 0 ? back() : p instanceof SoldierEntity && spec.gunner() >= 0 && in(spec.gunner()) == null ? spec.gunner() : free(p instanceof Player ? 0 : 1);
            if (f >= 0) take(p, f);
        }
    }

    @Override
    protected void removePassenger(Entity p) {
        int s = seatOf(p);
        boolean boot = vis[BOOT] >= 0 && Math.round(vis[BOOT]) == p.getId();                  // he has let go of the car by now, so his number is all there is to go by
        if (spec.role == Pickup.TAXI && !level().isClientSide() && !boot) Works.fare(this, p);
        lastSeat = boot ? -2 : s;
        super.removePassenger(p);
        if (boot && !level().isClientSide()) { vis[BOOT] = -1; gateHold = Math.max(gateHold, 24); playSound(MonolithF35B.SND_CAR_DOOR, 0.6f, 1.05f); return; }
        if (!level().isClientSide() && s >= 0) { vis[SEAT + s] = -1; opened(s); }
    }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (p.getVehicle() == this) return InteractionResult.PASS;
        ItemStack held = p.getItemInHand(hand);
        boolean server = !level().isClientSide();
        if (com.monolith.f35b.ammo.Rounds.of(held) != null && spec.weapon != Pickup.NONE && Shells.load(this, p, hand)) return InteractionResult.SUCCESS;
        if (held.is(Items.TNT) && Shells.free(this) && spec.weapon != Pickup.NONE && vis[SPARE] < spec.spare) {
            if (server) { vis[SPARE] = spec.spare; if (!p.hasInfiniteMaterials()) held.shrink(1); playSound(MonolithF35B.SND_TANK_LOAD, 1f, 1f); }
            return InteractionResult.SUCCESS;
        }
        if (held.is(Items.IRON_INGOT) && vis[DAMAGE] > 0.01f) {
            if (server) { vis[DAMAGE] = Math.max(0, vis[DAMAGE] - 0.2f); if (!p.hasInfiniteMaterials()) held.shrink(1); playSound(SoundEvents.ANVIL_USE, 0.4f, 1.5f); }
            return InteractionResult.SUCCESS;
        }
        if (st.q.up().y < 0.45) {                                            // on its side or roof: put it back on its wheels
            if (server) { V3 f = st.q.forward(); st.q = Quat.fromYawPitchRoll((float) Math.toDegrees(Math.atan2(-f.x, f.z)), 0, 0); st.omega = V3.ZERO; setPos(getX(), getY() + 0.6, getZ()); st.pos = new V3(getX(), getY(), getZ()); restTicks = 0; }
            return InteractionResult.SUCCESS;
        }
        if (p.isSecondaryUseActive()) { if (p instanceof net.minecraft.server.level.ServerPlayer sp) { Trunks.open(sp, this); } return InteractionResult.SUCCESS; }
        if (full()) return InteractionResult.PASS;
        if (server) p.startRiding(this);
        return InteractionResult.SUCCESS;
    }

    void openTrunk(Player p) {
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> spec.trunk > 27 ? ChestMenu.sixRows(id, inv, trunk) : ChestMenu.threeRows(id, inv, trunk), Component.translatable("hud.monolith_f35b.trunk", getName())));
        viewer = p; menu = p.containerMenu;
        gateHold = 30;
    }

    /** An order from somebody inside. */
    public void order(Player p, int what, int arg) {
        int s = seatOf(p);
        if (s < 0) return;
        switch (what) {
            case O_SEAT -> {
                if (st.vel.len() > 4 && s == 0) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.seat_moving"), true); return; }
                int f = arg > 0 ? (arg - 1 < spec.seats.length && arg - 1 != s && in(arg - 1) == null ? arg - 1 : -1) : free(s + 1);
                if (f >= 0 && f != s) { trigger = false; take(p, f); }
                else if (arg > 0 && arg - 1 != s) p.displayClientMessage(Component.translatable("hud.monolith_f35b.seat_taken"), true);
            }
            case O_LIGHTS -> { vis[LIGHTS] = spec.siren ? (vis[LIGHTS] + 1) % 3 : vis[LIGHTS] > 0.5f ? 0 : 1; playSound(SoundEvents.LEVER_CLICK, 0.4f, 1.6f); }
            case O_HORN -> vis[HORN] = arg;
            case O_TRUNK -> { if (p instanceof net.minecraft.server.level.ServerPlayer sp) Trunks.open(sp, this); }
            case O_RELOAD -> { if ((spec.role == Pickup.REPAIR || spec.role == Pickup.ANGEL) && s == 0) com.monolith.f35b.war.Trophies.hook(this, p); else if (spec.role > Pickup.ANGEL && spec.weapon == Pickup.NONE) { if (s == 0 || spec.role == Pickup.HOME) Works.order(this, p); } else if (operator() == p) reload(); }
            case O_NPC -> hire(p);
            default -> { }
        }
    }

    /** Where the operator's crosshair rests, every tick, and whether he holds the trigger. */
    public void aim(Player p, Vec3 at, boolean fire) { if (operator() == p && at.distanceToSqr(position()) < 700 * 700) { aimed = at; trigger = fire; } }

    /** The driver's client has moved the car. */
    public void moved(double x, double y, double z, V3 vel, float[] v) {
        adopt(v);
        st.vel = vel;
        st.pos = new V3(x, y, z);
        applyToEntity();
        if (vis[HIT] > 0) knock(Math.min(60, vis[HIT]));
        vis[HIT] = 0;
    }

    /** A gunner of the player's side climbs into the bed; asked again, he goes. */
    private void hire(Player p) {
        int g = spec.gunner();
        if (g < 0 || !(level() instanceof ServerLevel sl)) return;
        if (in(g) instanceof SoldierEntity s) { s.stopRiding(); s.discard(); return; }
        if (in(g) != null) return;
        SoldierEntity s = new SoldierEntity(MonolithF35B.SOLDIER, sl);
        s.side = Sides.player(p);
        s.setPos(getX(), getY() + 1, getZ());
        sl.addFreshEntity(s);
        s.startRiding(this);
    }

    // ==================================================================== places
    /** Point in metres above the ground / behind the centre, in the world. */
    public V3 at(double x, double y, double z) { return st.pos.add(st.q.rot(new V3(x, y - spec.cg, z))); }

    /** Where the hips (standing: the feet) of a seat are, on the vehicle. The gunner walks around his gun. */
    public V3 seatSpot(int i, double az) {
        Pickup.Seat s = spec.seats[i];
        if (spec.role == Pickup.DIG) { double c = Math.cos(az), n = Math.sin(az), z = s.z() - spec.pivotZ; return new V3(s.x() * c + z * n, s.y(), -s.x() * n + z * c + spec.pivotZ); }      // the cab turns with the house
        if (s.kind() != Pickup.GUNNER) return new V3(s.x(), s.y(), s.z());
        double r = s.z() - spec.pivotZ;
        return new V3(r * Math.sin(az), s.y(), spec.pivotZ + r * Math.cos(az));
    }
    /** Head of whoever sits in this place, in the world, whatever the camera is doing. */
    public V3 place(int i) { V3 s = seatSpot(i, vis[AZ]); return at(s.x, s.y + (spec.seats[i].kind() == Pickup.GUNNER ? 1.50 : 0.79), s.z); }
    public V3 eyeOf(int i) {
        if (eye == 1 && spec.weapon == Pickup.ROCKETS) return at(0, 2.92, spec.pivotZ - 0.2);
        if (eye == 1 && spec.weapon == Pickup.HMG && spec.gunner() < 0) return Pickup.onGun(spec, st, vis[AZ], vis[EL], 0, spec.hingeY + 0.34, spec.hingeZ - 0.1);
        V3 s = seatSpot(i, vis[AZ]);
        boolean stands = spec.seats[i].kind() == Pickup.GUNNER;
        if (eye == 1 && stands) return Pickup.onGun(spec, st, vis[AZ], vis[EL], 0, spec.hingeY + 0.235, spec.hingeZ + 0.55);
        double fwd = stands ? 0 : -0.06 * Math.cos(spec.seats[i].yaw());
        return at(s.x, s.y + (stands ? 1.50 : spec.seats[i].kind() == Pickup.BED ? 0.79 : 0.79 - spec.stoop), s.z + fwd);
    }

    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        if (!hasPassenger(p)) return;
        int i = Math.max(0, seatOf(p));
        Boots.Boot boot = stowed(p) ? Boots.of(spec.id) : null;
        V3 w = boot != null && boot.eye() != null ? at(0, boot.eye()[0], boot.eye()[1]) : eyeOf(i);
        move.accept(p, w.x, w.y - p.getEyeHeight(), w.z);
        if (level().isClientSide() && p instanceof Player pl && pl.isLocalPlayer() && turnLeft != 0) {   // whoever sits inside turns with the car
            if (pl != operator() || i == 0 || spec.weapon != Pickup.HMG) p.setYRot(p.getYRot() + turnLeft);
            turnLeft = 0;
        }
        if (p instanceof SoldierEntity s && s.yield == 0 && !level().isClientSide()) {
            V3 b = Pickup.bore(st, vis[AZ], vis[EL]);
            float yaw = (float) Math.toDegrees(Math.atan2(-b.x, b.z));
            s.setYRot(yaw); s.setYBodyRot(yaw); s.setYHeadRot(yaw); s.setXRot((float) -Math.toDegrees(Math.asin(b.y)));
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity p) {
        int s = lastSeat;
        if (st.afloat) return new Vec3(getX(), getY() + spec.roof - spec.cg + 0.1, getZ());          // on the deck, not under the keel
        double side = spec.half + 0.55, z = 0, first = -1;
        boolean nose = s == -2 && Boots.of(spec.id) != null && Boots.of(spec.id).front();
        if (s >= 0) { first = spec.seats[s].x() > 0.1 ? 1 : -1; z = spec.seats[s].z() - 0.3; }
        boolean back = s == -2 || s >= 0 && spec.seats[s].door() == -1;
        double[][] spots = {nose ? new double[]{0, spec.nose - 0.7} : back ? new double[]{0, spec.tail + 0.7} : new double[]{first * side, z}, {first * side, z}, {-first * side, z}, {0, spec.tail + 0.7}, {0, spec.nose - 0.7}};
        for (double[] o : spots) {
            V3 w = at(o[0], 0, o[1]);
            double y = surface(w.x, w.z);
            if (Math.abs(y - (getY() - spec.cg)) > 2.2) continue;
            if (level().noCollision(p, p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(w.x, y + 0.01, w.z))) return new Vec3(w.x, y, w.z);
        }
        return new Vec3(getX(), getY() + spec.roof - spec.cg + 0.2, getZ());
    }

    protected AABB makeBoundingBox(Vec3 at) {
        double cg = spec == null ? 0.8 : spec.cg, r = spec == null ? 1.9 : radius(spec), h = spec == null ? 1.9 : spec.roof;
        return new AABB(at.x - r, at.y - cg, at.z - r, at.x + r, at.y - cg + h, at.z + r);
    }

    /** Half the side of the square box that stands for a turning vehicle. */
    public static double radius(Pickup.Spec k) { return Math.max(Math.min(1.9, k.tail), (k.tail - k.nose) * 0.36); }

    // ===================================================================== tick
    @Override
    public void tick() {
        if (level().isClientSide() && spec != null && spec.role == Pickup.ANGEL) {
            Entity p = patient();
            if (p != null) bedside = p.position().add(0, p.getBbHeight() * 0.5, 0);
            workOld = work;
            work = Math.max(0, Math.min(1, work + (p != null ? 0.03f : -0.03f)));
        }
        prevQ = st.q;
        super.tick();
        solid.tick();
        System.arraycopy(vis, 0, visOld, 0, COUNT);
        if (level().isClientSide()) {
            float yaw = st.q.mcYaw();
            if (locallyControlled && clientDrive != null) {
                for (int i = DRIVEN; i < COUNT; i++) vis[i] = entityData.get(SYNC[i]);
                clientDrive.accept(this);
                fillVis();
            } else {
                float[] v = new float[COUNT];
                for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]);
                adopt(solid.follow.late(v, DRIVEN));
                solid.look();
                System.arraycopy(v, DRIVEN, vis, DRIVEN, COUNT - DRIVEN);
                st.vel = new V3(getX() - xo, getY() - yo, getZ() - zo).mul(20);
            }
            float d = net.minecraft.util.Mth.wrapDegrees(st.q.mcYaw() - yaw);
            if (Math.abs(d) < 40) turnLeft = net.minecraft.util.Mth.clamp(turnLeft + d, -40, 40);
            if (clientEffects != null) clientEffects.accept(this);
            return;
        }
        for (Entity p : java.util.List.copyOf(getPassengers())) if (p instanceof LivingEntity l && l.isDeadOrDying()) p.stopRiding();      // the fallen do not hold a seat
        if (getControllingPassenger() == null) {
            in.drive = in.turn = 0; in.brake = true; in.engineOn = false;
            vis[HORN] = 0;
            restTicks = st.vel.len() < 0.02 && st.omega.len() < 0.01 ? restTicks + 1 : 0;       // a parked car on solid ground costs nothing
            if (solid().adrift()) { st.vel = V3.ZERO; st.omega = V3.ZERO; } else if (restTicks < 30 || solid().riding() || tickCount % 20 == 0) simulate();
            fillVis();
            if (vis[HIT] > 0) knock(vis[HIT]);
            vis[HIT] = 0;
        } else restTicks = 0;
        crew();
        weapon();
        crush();
        if (spec.role > Pickup.ANGEL) Works.tick(this, (ServerLevel) level()); else serve();
        for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]);
        if (vis[DAMAGE] >= 1) explode();
    }

    private void crew() {
        for (int i = 0; i < spec.seats.length; i++) if (vis[SEAT + i] >= 0 && in(i) == null) vis[SEAT + i] = -1;
        if (vis[BOOT] >= 0 && stowed() == null) vis[BOOT] = -1;
        for (Entity p : getPassengers()) if (seatOf(p) < 0 && !stowed(p)) { int f = free(0); if (f >= 0) take(p, f); }
        for (int d = 0; d < 4; d++) {
            float was = vis[DOOR + d];
            if (doorHold[d] > 0) doorHold[d]--;
            vis[DOOR + d] = Math.max(0, Math.min(1, was + (doorHold[d] > 0 ? 0.16f : -0.14f)));
            if (was > 0 && vis[DOOR + d] == 0) playSound(MonolithF35B.SND_CAR_DOOR, 0.7f, 0.95f);
        }
        if (viewer != null) { if (viewer.containerMenu == menu && !viewer.isRemoved()) gateHold = Math.max(gateHold, 4); else { viewer = null; menu = null; } }
        if (gateHold > 0) gateHold--;
        float was = vis[GATE];
        vis[GATE] = Math.max(0, Math.min(1, was + (gateHold > 0 ? 0.12f : -0.10f)));
        if (was > 0 && vis[GATE] == 0) playSound(MonolithF35B.SND_CAR_DOOR, 0.8f, 0.75f);
        show();
        vis[NPC] = spec.gunner() >= 0 && in(spec.gunner()) instanceof SoldierEntity ? 1 : 0;
    }

    public void simulate() {
        in.cap = Works.cap(this); in.strength = Burn.strength(vis[DAMAGE]);
        if (solid.lashed()) return;                                       // somebody else's problem, see LashEntity
        st.pos = new V3(getX(), getY(), getZ());
        st.ready = com.monolith.f35b.physics.Ahead.road(level(), getX(), getZ(), st.vel.x, st.vel.z, st.ready);
        columns.begin(st, look());
        ground();
        Solid g = solid.begin(this::groundAt);
        if (solid.stalled()) { in.engineOn = false; in.drive = in.turn = 0; }                    // water in the engine
        in.free = solid.roped() && getControllingPassenger() == null;                             // on a rope, out of gear
        if (in.free) in.brake = false;
        for (int i = 0; i < 4; i++) { Pickup.step(spec, st, in, 0.0125, g); solid.step(0.0125, i); }
        if (!st.finite()) { st.vel = V3.ZERO; st.omega = V3.ZERO; st.q = Quat.ID; st.pos = new V3(getX(), getY(), getZ()); }
        applyToEntity();
    }

    /** Whether the engine is under water; what the tyres stand on is told by Solid. */
    private void ground() {
        if (spec.snow) { BlockPos b = BlockPos.containing(getX(), getY() - spec.cg + 0.1, getZ()); if (!white(b) && !white(b.below())) in.cap = Math.min(in.cap, 12.5); }
        in.wet = level().getFluidState(BlockPos.containing(getX(), getY(), getZ())).is(FluidTags.WATER);
        if (spec.draught > 0) { in.water = waterline(); return; }
        V3 e = at(0, Math.max(1.25, spec.cg + 0.5), spec.axles[0]);
        if (level().getFluidState(BlockPos.containing(e.x, e.y, e.z)).is(FluidTags.WATER)) in.engineOn = false;
    }

    private boolean white(BlockPos p) { BlockState s = level().getBlockState(p); return s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW) || s.is(BlockTags.ICE); }

    /** Top of the water around the hull, or far below. */
    private double waterline() {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int from = (int) Math.floor(getY() - spec.cg + 2.4);
        for (int y = from; y >= from - 5; y--) {
            var f = level().getFluidState(p.set((int) Math.floor(getX()), y, (int) Math.floor(getZ())));
            if (f.is(FluidTags.WATER)) return y + f.getHeight(level(), p);
        }
        return -1e9;
    }

    /** The ambulance and the workshop do their job for everybody near them, standing still. */
    void serve() {
        if (spec.role == 0 || tickCount % 20 != 0 || st.vel.len() > 0.5 || !(level() instanceof ServerLevel sl)) return;
        if (spec.role == Pickup.HEAL) {
            for (net.minecraft.server.level.ServerPlayer p : sl.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, getBoundingBox().inflate(5), p -> p.getVehicle() != this)) com.monolith.f35b.life.Evac.care(p, this, false);      // whoever sits inside is seen to by Evac, moving or not
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), e -> e.isAlive() && e.getHealth() < e.getMaxHealth() && (e instanceof Player || e instanceof SoldierEntity || e instanceof net.minecraft.world.entity.animal.Animal))) {
                e.heal(e.getVehicle() == this ? 3 : 1.5f);
                sl.sendParticles(Fx.HEART, e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ(), 1, 0.2, 0.1, 0.2, 0);
            }
            return;
        }
        boolean angel = spec.role == Pickup.ANGEL;
        Entity patient = null;
        double near = 1e9;
        for (Entity e : sl.getEntities(this, getBoundingBox().inflate(angel ? 24 : 9, angel ? 10 : 9, angel ? 24 : 9), e -> (e instanceof MonolithVehicle || angel && e instanceof WreckEntity w && w.hull()) && e.getDeltaMovement().lengthSqr() < 0.01)) {
            boolean done;
            if (e instanceof WreckEntity w) done = w.mend(sl, this);
            else { done = Depot.mend(e, angel ? 0.05f : 0.02f); if (angel || e instanceof PickupEntity) done |= Shells.free(e) ? Depot.supply(e) : Shells.supply(this, e); }
            if (!done) continue;
            if (e.distanceToSqr(this) < near) { near = e.distanceToSqr(this); patient = e; }
            sl.sendParticles(Fx.ELECTRIC_SPARK, e.getX(), e.getY() + 0.6, e.getZ(), 10, 1.2, 0.5, 1.2, 0.1);
            if (tickCount % 60 == 0) e.playSound(SoundEvents.ANVIL_USE, 0.35f, 1.5f);
        }
        if (angel) entityData.set(WORK, patient == null ? 0 : patient.getId());
    }

    /** Id of the machine the workshop is busy with, 0 when idle; how far its arms and drones are out. */
    static final EntityDataAccessor<Integer> WORK = SynchedEntityData.defineId(PickupEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    public float work, workOld;
    void patient(Entity e) { entityData.set(WORK, e == null ? 0 : e.getId()); }
    public Entity patient() { int i = entityData.get(WORK); return i == 0 ? null : level().getEntity(i); }
    /** Where the drones hover, kept for a moment after the job is done. */
    public Vec3 bedside;

    public void applyToEntity() {
        setPos(st.pos.x, st.pos.y, st.pos.z);
        setDeltaMovement(st.vel.x / 20, st.vel.y / 20, st.vel.z / 20);
        setYRot(st.q.mcYaw());
        setXRot(st.q.mcPitch());
    }

    /** Whoever is shown it for the first time gets it as it is, not as machines are born: he may sit at its controls already and would fly on with an empty tank. */
    @Override public void tell() { fillVis(); for (int i = 0; i < COUNT; i++) entityData.set(SYNC[i], vis[i]); }
    public void fillVis() {
        float[] v = vis;
        v[QX] = (float) st.q.x; v[QY] = (float) st.q.y; v[QZ] = (float) st.q.z; v[QW] = (float) st.q.w;
        v[ENGINE] = (float) st.engine; v[RPM] = (float) st.rpm; v[STEER] = (float) st.steer; v[ROLL] = (float) st.roll; v[SPEED] = (float) st.forwardSpeed();
        for (int i = 0; i < 8; i++) v[WHEEL + i] = (float) st.wheel[i];
        v[AFLOAT] = st.afloat ? 1 : 0;
        v[BRAKE] = st.engine > 0.5 && (in.brake || in.drive * st.forwardSpeed() < -0.1) ? 1 : 0; v[SKID] = (float) st.skid; v[GEAR] = st.forwardSpeed() < -0.3 ? -1 : st.gear + 1;
        v[HIT] = (float) st.hit; st.hit = 0;
    }

    /** The driver's half of the picture. */
    public void adopt(float[] v) {
        System.arraycopy(v, 0, vis, 0, DRIVEN);
        st.q = new Quat(v[QX], v[QY], v[QZ], v[QW]).normalize();
        st.engine = v[ENGINE]; st.rpm = v[RPM]; st.steer = v[STEER]; st.roll = v[ROLL]; st.skid = v[SKID];
        for (int i = 0; i < 8; i++) st.wheel[i] = v[WHEEL + i];
        st.afloat = v[AFLOAT] > 0.5f;
    }

    public float vis(int i, float pt) {
        float d = vis[i] - visOld[i];
        if (i == AZ) { if (d > Math.PI) d -= (float) (2 * Math.PI); else if (d < -Math.PI) d += (float) (2 * Math.PI); }
        return visOld[i] + d * pt;
    }

    public Quaternionf renderQuat(float pt) {
        Quat q = Quat.slerp(prevQ, st.q, pt);
        return new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w);
    }

    // =================================================================== weapon
    private void reload() { if (vis[RELOAD] <= 0 && vis[AMMO] < spec.belt && vis[SPARE] > 0) { vis[RELOAD] = (float) spec.reload; playSound(MonolithF35B.SND_TANK_LOAD, 0.7f, 1.3f); } }

    private void weapon() {
        if (spec.weapon == Pickup.NONE || spec.weapon == Pickup.WATER && in(1) == null && in(0) == null) return;
        ServerLevel sl = (ServerLevel) level();
        if (vis[RELOAD] > 0) {
            vis[RELOAD] = Math.max(0, vis[RELOAD] - 0.05f);
            if (vis[RELOAD] == 0) { float n = Math.min(spec.belt - vis[AMMO], vis[SPARE]); vis[AMMO] += n; vis[SPARE] -= n; playSound(MonolithF35B.SND_TANK_LOAD, 1f, 1.1f); }
        }
        if (cool > 0) cool--;
        LivingEntity who = operator();
        boolean fire = trigger && who instanceof Player;
        if (who == null) { trigger = false; aimed = null; }
        V3 pivot = Pickup.onGun(spec, st, vis[AZ], 0, 0, spec.hingeY, spec.hingeZ), want = null;
        boolean water = spec.weapon == Pickup.WATER;
        double speed = water ? Works.JET : ShellEntity.SPEED[kind()], drop = water ? 1 : ShellEntity.DROP[kind()];
        if (who instanceof Player) { if (aimed != null) want = new V3(aimed.x, aimed.y, aimed.z); } else if (who instanceof SoldierEntity s) {
            if (tickCount % 6 == 0) prey = s.prey(sl, this, new Vec3(pivot.x, pivot.y + 0.4, pivot.z), prey);
            if (prey != null && (!prey.isAlive() || prey.isRemoved())) prey = null;
            if (prey != null) {
                Vec3 v = prey.getDeltaMovement(), c = prey.position().add(0, prey.getBbHeight() * 0.55, 0);
                double t = c.distanceTo(new Vec3(pivot.x, pivot.y, pivot.z)) / speed * 20;
                want = new V3(c.x + v.x * t, c.y + (prey instanceof MonolithVehicle ? v.y * t : 0), c.z + v.z * t);
            }
        }
        double az = 0, el = 0;
        if (want != null) {
            V3 d = want.sub(pivot);
            double t = d.len() / speed;
            V3 l = st.q.inv(d.add(new V3(0, 0.5 * 9.81 * drop * t * t, 0)));
            az = Math.atan2(-l.x, -l.z); el = Math.atan2(l.y, Math.hypot(l.x, l.z));
        }
        double rate = (spec.weapon == Pickup.HMG ? 150 : 80) * Math.PI / 180 / 20, da = Math.IEEEremainder(az - vis[AZ], 2 * Math.PI);
        vis[AZ] = (float) Math.IEEEremainder(vis[AZ] + Math.max(-rate, Math.min(rate, da)), 2 * Math.PI);
        double low = Math.toRadians(spec.low != 0 ? spec.low : Math.abs(vis[AZ]) < 0.75 ? spec.weapon == Pickup.HMG ? -6 : -4 : spec.weapon == Pickup.HMG ? -14 : -6), top = Math.toRadians(spec.weapon == Pickup.HMG ? 72 : 50), de = Math.max(low, Math.min(top, el)) - vis[EL];
        vis[EL] += (float) Math.max(-rate, Math.min(rate, de));
        if (who instanceof SoldierEntity s) {
            boolean laid = want != null && Math.abs(da) < 0.05 && Math.abs(el - vis[EL]) < 0.05;
            if (pause > 0) pause--;
            else if (laid && burst == 0 && Posts.sees(sl, this, new Vec3(pivot.x, pivot.y + 0.3, pivot.z), prey.getBoundingBox().getCenter())) burst = 6 + random.nextInt(8);
            if (burst > 0 && !laid) burst = 0;
            fire = burst > 0;
        }
        if (water) { Works.hose(this, sl, fire, who); return; }
        if (vis[AMMO] <= 0) { reload(); return; }
        if (!fire || cool > 0 || vis[RELOAD] > 0 || Jam.on(this)) return;
        V3 b = Pickup.bore(st, vis[AZ], vis[EL]), m;
        double e = spec.weapon == Pickup.HMG ? 0.0035 : 0.009;
        b = b.add(new V3(random.nextGaussian() * e, random.nextGaussian() * e, random.nextGaussian() * e)).norm();
        if (spec.weapon == Pickup.HMG) m = Pickup.onGun(spec, st, vis[AZ], vis[EL], 0, spec.muzzleY, spec.muzzleZ);
        else { double[] t = Pickup.TUBES[Math.max(0, Math.min(19, 20 - (int) vis[AMMO]))]; m = Pickup.onGun(spec, st, vis[AZ], vis[EL], t[0], spec.hingeY + t[1], spec.muzzleZ); }
        ShellEntity.launch(sl, this, m, b, kind(), st.vel);
        vis[AMMO]--; vis[SHOTS]++;
        cool = 2;
        if (burst > 0 && --burst == 0) pause = 8 + random.nextInt(14);
    }
    private int kind() { return spec.weapon == Pickup.HMG ? ShellEntity.HMG : ShellEntity.ROCKET; }

    // ------------------------------------------------------------------ world
    private final Columns columns = new Columns();

    /** Ground height with a per-tick memory: the suspension asks for the same few columns hundreds of times. */
    private double groundAt(double x, double z) { return columns.at(level(), x, z, this::stand); }
    private double stand(BlockPos.MutableBlockPos p, BlockState s) { return s.isAir() || crushable(s) ? Double.NaN : Columns.shape(level(), p, s); }
    /** From how high the ground is looked for: a tall one looks over a low wall. */
    private double look() { return getY() - spec.cg + (spec.roof > 2.3 ? 2.85 : 2.35); }

    private double surface(double x, double z) {
        double deck = solid().deck(x, z);
        if (deck == deck) return deck;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), from = (int) Math.floor(look());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = from; y >= from - 14; y--) { double t = stand(p.set(bx, y, bz), level().getBlockState(p)); if (t == t) return t; }
        return from - 15;
    }

    private boolean crushable(BlockState s) { return s.is(BlockTags.LEAVES) || s.is(BlockTags.WOODEN_FENCES) || s.is(BlockTags.FENCE_GATES); }

    private void crush() {
        double v = st.vel.len();
        if (v < 2.5 || !(level() instanceof ServerLevel sl)) return;
        V3 f = st.q.forward(), r = st.q.right();
        double dir = st.vel.dot(f) >= 0 ? 1 : -1, front = dir > 0 ? -spec.nose : spec.tail;
        if (sl.getGameRules().get(GameRules.MOB_GRIEFING)) for (double a = 0.1 - spec.half; a <= spec.half; a += 0.6) for (double d = front - 0.8; d <= front + 0.4 + v * 0.05; d += 0.6) for (int y = 0; y < Math.ceil(spec.roof); y++) {
            BlockPos p = BlockPos.containing(getX() + f.x * d * dir + r.x * a, getY() - spec.cg + 0.4 + y, getZ() + f.z * d * dir + r.z * a);
            BlockState s = sl.getBlockState(p);
            if (!s.isAir() && crushable(s)) sl.destroyBlock(p, false, this);
        }
        if (v < 4) return;
        LivingEntity driver = getControllingPassenger();
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(spec.tail * 0.6, 0, spec.tail * 0.6), e -> e.getVehicle() != this && Matter.struck(this, e))) {
            V3 d = st.q.inv(new V3(e.getX() - getX(), 0, e.getZ() - getZ()));
            if (Math.abs(d.x) > spec.half + 0.7 || d.z < spec.nose - 0.9 || d.z > spec.tail + 0.8 || e.invulnerableTime > 0) continue;
            if (e.hurtServer(sl, Strikes.wheels(sl, this, driver), (float) ((v - 3) * 1.8))) {
                e.setDeltaMovement(st.vel.x * 0.055, 0.25 + v * 0.012, st.vel.z * 0.055);
                e.hurtMarked = true;
                playSound(MonolithF35B.SND_TANK_HIT, 0.4f, 0.8f);
                if (e.getMaxHealth() > 15) vis[DAMAGE] += (float) (v * 0.0006 * spec.soft);
            }
        }
    }

    /** A crash at {@code v} metres a second. */
    public void knock(double v) {
        if (v < 6) return;
        vis[DAMAGE] += (float) ((v - 6) * 0.017 * spec.soft);
        playSound(MonolithF35B.SND_TANK_HIT, (float) Math.min(1, v * 0.05), 0.75f);
        if (v > 14 && level() instanceof ServerLevel sl) for (Entity p : getPassengers()) if (p instanceof LivingEntity le) le.hurtServer(sl, sl.damageSources().flyIntoWall(), (float) ((v - 14) * 0.45));
    }

    private void explode() {
        if (!(level() instanceof ServerLevel sl)) return;
        for (Entity p : java.util.List.copyOf(getPassengers())) { p.stopRiding(); if (p instanceof LivingEntity le) le.hurtServer(sl, sl.damageSources().explosion(this, null), 14); }
        discardWithCargo();
        sl.explode(this, getX(), getY(), getZ(), spec.weapon == Pickup.ROCKETS && vis[AMMO] > 5 ? 5.5f : 3.6f, Level.ExplosionInteraction.TNT);
        Breakup.of(this);
    }
    void discardWithCargo() { Containers.dropContents(level(), this, trunk); discard(); }

    // ------------------------------------------------------------------ damage
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (source.getDirectEntity() instanceof Player p && p.hasInfiniteMaterials() && p.isShiftKeyDown()) { ejectPassengers(); discardWithCargo(); return true; }
        if (Glass.took(this, source, amount)) return true;                                     // a window had it
        if (amount < 3) return false;
        vis[DAMAGE] += (float) (amount / 110 * spec.soft);
        return true;
    }

    /** Where a segment meets the body, as a fraction along it, or -1. */
    public double traceHull(Vec3 from, Vec3 to) {
        V3 a = st.q.inv(new V3(from.x - getX(), from.y - getY(), from.z - getZ())), b = st.q.inv(new V3(to.x - getX(), to.y - getY(), to.z - getZ()));
        Vec3 p = new Vec3(a.x, a.y, a.z), q = new Vec3(b.x, b.y, b.z);
        double best = -1, g = -spec.cg;
        for (AABB box : new AABB[]{new AABB(-spec.half, g + 0.35, spec.nose, spec.half, g + (spec.boxy ? spec.roof - 0.2 : Math.max(0.9, spec.roof * 0.62)), spec.tail), new AABB(-spec.half + 0.15, g + 0.8, spec.nose * 0.45, spec.half - 0.15, g + spec.roof, spec.tail * 0.4)}) {
            if (box.contains(p)) return 0;
            var c = box.clip(p, q);
            if (c.isEmpty()) continue;
            double t = c.get().distanceTo(p) / Math.max(1e-6, q.distanceTo(p));
            if (best < 0 || t < best) best = t;
        }
        return best;
    }

    /** Thin sheet metal: anything with a warhead is the end of it. What wears armour takes two hits of a tank's gun and one of an anti-tank missile, a bridge layer on a tank's hull one more; plates help against bullets. */
    public void shellHit(int type) {
        boolean hard = spec.soft < 0.08;
        double d = switch (type) {
            case ShellEntity.MG -> 0.022 * spec.soft;
            case ShellEntity.CANNON, ShellEntity.DART, ShellEntity.FLAK -> Math.max(0.16 * spec.soft, 0.035);
            case ShellEntity.ROCKET -> Math.max(0.8 * spec.soft, 0.35);
            case ShellEntity.AP, ShellEntity.HE, ShellEntity.AP128 -> spec.soft >= 0.5 ? 1.2 : Math.max(1.2 * spec.soft, hard ? 0.36 : 0.52);
            case ShellEntity.AP152, ShellEntity.HE152, ShellEntity.HESH -> Math.max(1.2 * spec.soft, hard ? 0.52 : 0.7);
            default -> Math.max(1.2 * spec.soft, hard ? 0.7 : 1.05);
        };
        vis[DAMAGE] += (float) d;
        playSound(MonolithF35B.SND_TANK_HIT, type == ShellEntity.MG ? 0.2f : 0.7f, 1.4f);
    }
    /** What blows up on it or beside it: armour does not help much against half a ton of explosive. */
    public void blast(double k) { vis[DAMAGE] += (float) (k * 1.5 * Math.max(spec.soft, 0.3)); }

    // =============================================================== shared physics
    private final Solid solid = new Solid(this);
    @Override public Solid solid() { return solid; }
    @Override public com.monolith.f35b.physics.Rigid rigid() { return st; }
    @Override public com.monolith.f35b.physics.Body.Shape hullShape() { return com.monolith.f35b.physics.Shapes.pickup(spec); }
    @Override public boolean own() { return locallyControlled; }
    /** What the server last said of it, taken at once: for the game that sits down at the controls of a machine that has not yet lived a tick here, and would drive it off as all machines are born, nose to the north. */
    public void heard() { float[] v = new float[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = entityData.get(SYNC[i]); if (v[QX] == 0 && v[QY] == 0 && v[QZ] == 0 && v[QW] == 0) return; adopt(v); System.arraycopy(v, DRIVEN, vis, DRIVEN, COUNT - DRIVEN); prevQ = st.q; }
    @Override public void harm(double share) { vis[DAMAGE] += (float) share; }
    @Override public net.minecraft.world.entity.InterpolationHandler getInterpolation() { return solid == null ? null : solid.glide; }
    @Override public boolean dented() { return true; }
    @Override public boolean swimming() { return spec.draught > 0; }
    @Override public float[] frozen() { float[] v = vis.clone(); v[ENGINE] = 0; v[LIGHTS] = 0; v[BRAKE] = 0; return v; }
    @Override public void thaw(float[] v, Quat before, Quat now) { if (v.length == COUNT) { adopt(v); System.arraycopy(v, 0, vis, 0, COUNT); System.arraycopy(vis, 0, visOld, 0, COUNT); } prevQ = before; st.q = now; }
}
