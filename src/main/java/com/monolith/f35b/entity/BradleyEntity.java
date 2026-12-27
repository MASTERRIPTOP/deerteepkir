package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** M2A3 Bradley: the tank's running gear under a 25 mm automatic cannon, two TOW missiles and a squad of six. */
public class BradleyEntity extends TankEntity implements Guide, Carrier {
    public static final int MAX_DART = 70, MAX_HEI = 230, MAX_SPARE = 5, SQUAD = 6, SEATS = 7;
    /** Not a weapon: the squad gets out, or comes back. */
    public static final int ORDER = 100;
    public static final double TOW_RELOAD = 8;

    /** What its relatives have more or less of. Asked for while the parent is still being built. */
    protected int darts() { return MAX_DART; }
    protected int heis() { return MAX_HEI; }
    protected int spares() { return MAX_SPARE; }
    /** Missiles ready on the launcher. */
    public int rack() { return 2; }
    public int squadSize() { return SQUAD; }
    protected int seatCount() { return SEATS; }
    /** Everybody who is not the one man of the old days rides in the back. */
    @Override protected int riders() { return Math.max(0, seatCount() - 1); }
    /** It can launch while it moves no faster than this, metres per second. */
    public double steady() { return 1.5; }
    /** The launcher has to be raised first. */
    public boolean folds() { return true; }

    public int tow = rack(), spare = spares(), troops = squadSize(), out;
    /** 0 folded against the turret, 1 ready to launch. The gunner's client moves it. */
    public double towUp, towTimer, ramp;
    /** True once the squad has been told to get out. */
    public boolean orderOut, flying;
    private ShellEntity missile;
    private int grace;
    private List<SoldierEntity> squad = List.of();

    public BradleyEntity(EntityType<? extends BradleyEntity> type, Level level) {
        super(type, level);
        shell = ShellEntity.DART;
    }

    @Override public TankModel.Spec spec() { return TankModel.M2A3; }
    @Override public int maxAp() { return darts(); }
    @Override public int maxHe() { return heis(); }
    @Override public boolean friend(Entity e) { return e instanceof SoldierEntity s && getUUID().equals(s.home); }

    // ===================================================================== data
    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        super.readAdditionalSaveData(n);
        tow = n.getIntOr("tow", rack()); spare = n.getIntOr("spare", spares()); troops = n.getIntOr("troops", squadSize());
        orderOut = n.getBooleanOr("order_out", false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        super.addAdditionalSaveData(o);
        o.putInt("tow", tow); o.putInt("spare", spare); o.putInt("troops", troops);
        o.putBoolean("order_out", orderOut);
    }

    @Override
    public void fillVis() {
        super.fillVis();
        vis[TOW_UP] = (float) towUp; vis[TOW] = tow; vis[SPARE] = spare; vis[RAMP] = (float) ramp; vis[TROOPS] = troops;
        vis[MISSILE] = flying ? 1 : 0; vis[OUT] = out; vis[TOW_TIMER] = (float) towTimer;
    }

    @Override
    public void adopt(float[] v, boolean trusted) {
        super.adopt(v, trusted);
        if (trusted || seats().remote(Seats.GUNNER) == null) towUp = v[TOW_UP];
        if (trusted) read(v[TOW], v[SPARE], v[RAMP], v[TROOPS], v[MISSILE], v[OUT], v[TOW_TIMER]);
    }

    @Override
    protected void fromServer() {
        super.fromServer();
        if (seats().remote(Seats.GUNNER) != null) towUp = synced(TOW_UP);
        read(synced(TOW), synced(SPARE), synced(RAMP), synced(TROOPS), synced(MISSILE), synced(OUT), synced(TOW_TIMER));
    }

    private void read(float a, float b, float c, float d, float e, float f, float g) {
        tow = Math.round(a); spare = Math.round(b); ramp = c; troops = Math.round(d); flying = e > 0.5f; out = Math.round(f); towTimer = g;
    }

    // ===================================================================== crew
    /** The hatch rules are for the gunner; whoever rides in the back just steps off. */
    @Override public boolean mayLeave(Entity who) { return seats().roleOf(who) == Seats.RIDER || mayLeave(); }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand);
        if (held.is(Items.BREAD) && troops + out < squadSize()) {                   // a replacement for a fallen soldier
            if (!level().isClientSide()) { troops++; if (!p.hasInfiniteMaterials()) held.shrink(1); }
            return InteractionResult.SUCCESS;
        }
        if (p.isSecondaryUseActive()) {
            if (!level().isClientSide()) order();
            return InteractionResult.SUCCESS;
        }
        relieve(p);
        return super.interact(p, hand);
    }

    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        int i = seats().of(p) - crew() + 1;
        if (seats().roleOf(p) != Seats.RIDER) { super.positionRider(p, move); return; }
        // on the roof behind the turret
        V3 at = standing(i), w = st.pos.add(st.q.rot(new V3(at.x, at.y - spec().cg, at.z)));
        move.accept(p, w.x, w.y - p.getEyeHeight(), w.z);
    }

    /** Eyes of the i-th man in the back, in the mesh's own frame. */
    public V3 standing(int i) { return onRoof(spec(), i, Math.max(1, seats().count() - crew())); }
    /**
     * Where the i-th of n men sits on the roof behind the turret, eyes, in the mesh's own frame. Two files, three where the deck is too short
     * for that; the rows are spread from the turret to the stern, so that nobody hangs over the edge and nobody stands inside the armour.
     */
    public static V3 onRoof(TankModel.Spec k, int i, int n) {
        double top = k.hullHi.y + k.cg, from = Math.max(k.turretHi.z + 0.5, k.hullHi.z * 0.3), to = Math.max(from + 0.1, k.hullHi.z - 0.35);
        int files = n <= 2 || (to - from) / Math.max(1, (n + 1) / 2 - 1) >= 0.52 ? 2 : 3, rows = (n + files - 1) / files, row = Math.min(rows - 1, Math.max(0, i - 1) / files), col = Math.max(0, i - 1) % files;
        double side = Math.max(0.3, Math.min(files == 3 ? 0.85 : 0.62, k.hullHi.x - 0.5));
        return new V3(files == 2 ? (col == 0 ? -side : side) : (col - 1) * side, top + 0.90, rows > 1 ? from + (to - from) * row / (rows - 1) : (from + to) / 2);
    }
    @Override public V3 place(int seat) { if (seats().role(seat) != Seats.RIDER) return super.place(seat); V3 at = standing(seat - crew() + 1); return st.pos.add(st.q.rot(new V3(at.x, at.y - spec().cg, at.z))); }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity p) {
        return seats().roleOf(p) != Seats.RIDER && lastRole != Seats.RIDER ? super.getDismountLocationForPassenger(p) : foot();
    }

    // =================================================================== weapons
    @Override protected boolean wantsAmmo() { return super.wantsAmmo() || spare < spares(); }
    @Override protected void resupply() { ap = Math.min(darts(), ap + darts() / 2); he = Math.min(heis(), he + heis() * 2 / 5); spare = Math.min(spares(), spare + 2); }

    @Override protected int shellFor(boolean armour) { return armour ? ShellEntity.DART : ShellEntity.CANNON; }
    @Override protected boolean automatic() { return true; }

    @Override
    public void trigger(int type) {
        if (type == ORDER) { order(); return; }
        if (type == ShellEntity.ATGM) {
            if (tow <= 0 || flying || towUp < 0.95 || st.vel.len() > steady() || !(level() instanceof ServerLevel sl)) return;
            V3 from = tube(tow), to = sightDir();
            missile = ShellEntity.launch(sl, this, from, to.add(new V3(0, 0.03, 0)), type, V3.ZERO);
            flying = true;
            tow--;
            return;
        }
        if (type != ShellEntity.DART && type != ShellEntity.CANNON) return;
        boolean hei = type == ShellEntity.CANNON;
        if (reload > 0.12 || (hei ? he : ap) <= 0) return;                    // ticks of the two sides do not line up exactly
        if (hei) he--; else ap--;
        reload = Math.max(0, reload) + spec().reload;
        ShellEntity.fire(this, type);
    }

    /** Mouth of launcher tube one or two, launcher raised. */
    public V3 tube(int n) { return TankModel.onTurret(st, new V3(-1.27 + (n == 2 ? -0.165 : 0.165), 3.0, -1.0)); }

    @Override public V3 sightOrigin() { return eyeAt(); }
    @Override public V3 sightDir() {
        LivingEntity g = gunner();
        if (g == null) return TankModel.bore(st);
        Vec3 v = g.getViewVector(1f);
        return new V3(v.x, v.y, v.z).norm();
    }
    @Override public boolean guiding() { return gunner() != null; }

    // ===================================================================== squad
    private void order() {
        if (orderOut && (out > 0 || grace > 0)) orderOut = false;
        else orderOut = troops > 0;
        grace = 0;
    }

    @Override public Vec3 foot(double lane) { return foot(); }
    @Override public boolean squadOut() { return orderOut; }
    @Override public double open() { return ramp; }
    @Override public Vec3 ring(int slot) {
        double a = (slot + 0.5) * Math.PI / 3;
        V3 p = st.pos.add(st.q.rot(new V3(Math.sin(a) * 6.5, 0, Math.cos(a) * 7.5)));
        return new Vec3(p.x, foot().y, p.z);
    }

    /** Where the open ramp touches the ground. */
    public Vec3 foot() {
        V3 p = st.pos.add(st.q.rot(new V3(0, 0, 4.9)));
        return new Vec3(p.x, surface(p.x, p.z), p.z);
    }

    @Override
    /** A point on the way from the bench over the ramp to the ground, t = 0..1. */
    public Vec3 onRamp(double t, double x) {
        double z = 1.5 + 3.3 * t, y = z < 3.2 ? 0.62 : 0.62 - 0.62 * (z - 3.2) / 1.2;
        V3 p = st.pos.add(st.q.rot(new V3(x, Math.max(0, y) - spec().cg, z)));
        return new Vec3(p.x, p.y, p.z);
    }

    private void squad() {
        ServerLevel sl = (ServerLevel) level();
        boolean still = st.vel.len() < 1;
        if (tickCount % 5 == 0) {
            squad = sl.getEntitiesOfClass(SoldierEntity.class, getBoundingBox().inflate(110), s -> s.isAlive() && getUUID().equals(s.home));
            out = squad.size();
        }
        if (grace > 0) grace--;
        boolean moving = squad.stream().anyMatch(s -> s.isAlive() && s.onRamp());
        boolean want = still && (moving || (orderOut ? troops > 0 || grace > 0 : out > 0 && squad.stream().anyMatch(s -> s.distanceToSqr(this) < 20 * 20)));
        if (want != ramp > 0.5 && (ramp <= 0 || ramp >= 1)) playSound(MonolithF35B.SND_RAMP, 1f, 1f);
        ramp = Math.max(0, Math.min(1, ramp + (want ? 0.035 : -0.035)));
        if (orderOut && ramp >= 1 && troops > 0 && tickCount % 11 == 0) {
            SoldierEntity s = MonolithF35B.SOLDIER.create(sl, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if (s != null) {
                int slot = squadSize() - troops;
                s.comeOut(this, slot);
                sl.addFreshEntity(s);
                troops--; out++;
                grace = 50;
            }
        }
        if (missile != null && !missile.isAlive()) { missile = null; }
        flying = missile != null;
        if (gunner() == null) towUp = Math.max(0, towUp - 0.025);
        else if (seats().remote(Seats.GUNNER) != null)                                        // the launcher belongs to the man at the sight, not to the driver
            towUp = Math.max(0, Math.min(1, towUp + (seats().chosen(Seats.GUN) == ShellEntity.ATGM && st.vel.len() < steady() * 0.8 && (tow > 0 || flying) ? 1 : -1) * (folds() ? 0.025 : 0.10)));
        if (tow < rack() && spare > 0 && (!folds() || towUp < 0.03) && !flying) {               // loaded from inside, launcher folded
            towTimer += 0.05;
            if (towTimer >= TOW_RELOAD) { towTimer = 0; int n = Math.min(folds() ? rack() - tow : 1, spare); tow += n; spare -= n; playSound(MonolithF35B.SND_TANK_LOAD, 0.7f, 1.1f); }
        } else towTimer = 0;
    }

    /** Back on the bench. */
    @Override public void seat(SoldierEntity s) { troops = Math.min(squadSize(), troops + 1); s.discard(); }

    @Override
    public void tick() {
        if (!level().isClientSide()) squad();
        super.tick();
    }

    // ==================================================================== armour
    @Override
    public void shellHit(int face, int type) {
        damage += switch (type) {
            case ShellEntity.MG -> 0;
            case ShellEntity.CANNON, ShellEntity.FLAK -> new double[]{0.008, 0.03, 0.045, 0.04}[face];
            case ShellEntity.DART -> new double[]{0.012, 0.05, 0.08, 0.06}[face];
            case ShellEntity.ROCKET -> new double[]{0.15, 0.28, 0.40, 0.35}[face];
            case ShellEntity.HE, ShellEntity.HE152 -> new double[]{0.35, 0.55, 0.75, 0.75}[face];
            case ShellEntity.AP -> new double[]{0.60, 0.85, 1, 0.9}[face];
            default -> 1;
        };
        clang(type);
    }
}
