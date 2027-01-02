package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Hull;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * A charge that sits where it was put and waits for its owner's button: a block of C-4, or the sticky grenade of the Bulldog.
 * It holds on to a wall, to the hull of a machine, to the turret of a tank or to a man, and travels with what carries it.
 * It never goes off by itself; another blast next to it sets it off.
 */
public class ChargeEntity extends Entity {
    public static final int C4 = 0, ROUND = 1;
    /** Ticks before it listens to the button. */
    public static final int ARMING = 20;
    /** How far its middle stands off the skin it sits on, and how far below that middle the entity itself is. */
    public static final double OFF = 0.10, MID = 0.15;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.INT), HOST = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.INT),
            FLAGS = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LX = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.FLOAT), LY = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.FLOAT),
            LZ = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.FLOAT), NX = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.FLOAT),
            NY = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.FLOAT), NZ = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> OWNER = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.STRING), PART = SynchedEntityData.defineId(ChargeEntity.class, EntityDataSerializers.STRING);
    private static final int TURRET = 1, ARMED = 2, LIT = 4;

    // what only the server knows
    private UUID owner, hostId;
    private String ownerName = "";
    private Entity carrier;
    private BlockPos block;
    private int face = 1, fuse = -1, lost;
    private boolean known, blown;
    /** Where the man stood when he pressed the button. */
    Vec3 pressedFrom;

    public ChargeEntity(EntityType<? extends ChargeEntity> t, Level l) { super(t, l); noPhysics = true; setNoGravity(true); }

    // ------------------------------------------------------------------ putting it in place
    /**
     * What something on its way from a to b comes to rest on: the first thing a round would meet, or the real skin of a machine where that comes sooner.
     * A round asks a tank only for its armour; a charge sits on what the eye sees, the drums on the stern and the cage round the turret included.
     */
    public static ShellEntity.Hit meet(ServerLevel l, Entity self, Vec3 a, Vec3 b, Entity ignore) {
        ShellEntity.Hit h = ShellEntity.trace(l, self, a, b, ignore);
        Matter.Hit m = Matter.ray(l, a, b, ignore);
        if (m == null || m.h().self() == self || !m.h().self().isAlive()) return h;
        Entity e = m.h().self();
        if (h != null && h.entity() != e && h.at().distanceToSqr(a) < m.where().distanceToSqr(a)) return h;        // something else is in the way first
        return new ShellEntity.Hit(m.where(), e, h != null && h.entity() == e ? h.face() : face(e, a, b));
    }
    /** Which plate of a tank lies behind what was met: 0 the nose, 1 a side, 2 the stern, 3 the roof or the belly. */
    private static int face(Entity e, Vec3 a, Vec3 b) {
        if (!(e instanceof TankEntity t)) return 0;
        Vec3 d = b.subtract(a).normalize();
        int[] f = {1};
        if (t.traceArmour(a.subtract(d), b.add(d.scale(3)), f) >= 0) return f[0];
        V3 in = t.st.q.inv(new V3(d.x, d.y, d.z));
        double x = Math.abs(in.x), y = Math.abs(in.y), z = Math.abs(in.z);
        return y > x && y > z ? 3 : x > z ? 1 : in.z > 0 ? 0 : 2;
    }

    /**
     * Puts a charge where something thrown or carried has met a wall or a hull.
     * @param self the thing that flew, or the man who reached out  @param from,to the last step of its way  @param h what that step met
     */
    public static ChargeEntity stick(ServerLevel l, int kind, UUID owner, String ownerName, Entity self, Vec3 from, Vec3 to, ShellEntity.Hit h) {
        ChargeEntity c = new ChargeEntity(MonolithF35B.CHARGE, l);
        c.owner = owner; c.ownerName = ownerName == null ? "" : ownerName;
        Vec3 d = to.subtract(from); d = d.lengthSqr() < 1e-9 ? new Vec3(0, -1, 0) : d.normalize();
        Vec3 n = d.scale(-1), at = h.at(), far = to.add(d);
        Entity e = h.entity();
        if (e == null) {
            BlockHitResult b = l.clip(new ClipContext(from, to.add(d.scale(0.1)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
            if (b.getType() != HitResult.Type.MISS) { Direction f = b.getDirection(); n = new Vec3(f.getStepX(), f.getStepY(), f.getStepZ()); at = b.getLocation(); c.block = b.getBlockPos().immutable(); }
            c.put(null, at, n);
        } else {
            c.hostId = e.getUUID(); c.carrier = e; c.face = Math.max(0, Math.min(3, h.face()));
            Matter.Form shape = e instanceof Heavy hv ? Matter.form(hv) : null;
            Matter.Hit m = Matter.ray(shape, from, far);                               // its real skin on this line, if it has one
            if (m != null) {                                                           // held by the part that was met: it turns with that part
                int g = 0; while (g < shape.g.length - 1 && shape.g[g] != m.group()) g++;
                c.getEntityData().set(PART, shape.g[g].name);
                c.put(shape.now[g], m.where(), skin(d, off -> { Matter.Hit k = Matter.ray(shape, from.add(off), far.add(off)); return k == null ? null : k.where(); }));
            } else {
                Vec3 on = at;
                c.flag(TURRET, Mount.onTurret(e, at));
                n = skin(d, off -> { ShellEntity.Hit k = ShellEntity.trace(l, self, from.add(off), far.add(off), self); return k == null || k.entity() != e ? null : k.at(); });
                c.put(Mount.seat(e, "", c.turret()), on, n);
            }
            c.getEntityData().set(HOST, e.getId());
        }
        c.getEntityData().set(KIND, kind); c.getEntityData().set(OWNER, owner == null ? "" : owner.toString());
        l.addFreshEntity(c);
        l.playSound(null, at.x, at.y, at.z, kind == C4 ? SoundEvents.HONEY_BLOCK_PLACE : SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 0.8f, kind == C4 ? 0.8f : 1.5f);
        c.known = true; Charges.add(c);
        return c;
    }

    /**
     * Which way a skin faces where it was met: two more rays beside the first one, and the plane through the three points.
     * @param d the way it came  @param probe where a ray moved sideways by this much meets the same skin, or null
     */
    private static Vec3 skin(Vec3 d, java.util.function.Function<Vec3, Vec3> probe) {
        Vec3 u = Math.abs(d.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        u = u.subtract(d.scale(u.dot(d))).normalize();
        Vec3 w = d.cross(u);
        Vec3[] off = {Vec3.ZERO, u.scale(0.07), w.scale(0.07)}, p = new Vec3[3];
        for (int i = 0; i < 3; i++) {
            p[i] = probe.apply(off[i]);
            if (p[i] == null || i > 0 && Math.abs(p[i].subtract(p[0]).dot(d)) > 0.2) return d.scale(-1);           // an edge, a gap, another part: it simply looks back the way it came
        }
        Vec3 n = p[1].subtract(p[0]).cross(p[2].subtract(p[0]));
        if (n.lengthSqr() < 1e-10) return d.scale(-1);
        n = n.normalize();
        return n.dot(d) > 0 ? n.scale(-1) : n;
    }

    /** @param seat what its place is given in, null for a wall  @param at the point of the skin it touches  @param n which way that skin faces */
    private void put(Hull.Pose seat, Vec3 at, Vec3 n) {
        Vec3 mid = at.add(n.scale(OFF));
        V3 local = seat == null ? V3.ZERO : seat.in(new V3(mid.x, mid.y, mid.z)), nl = seat == null ? new V3(n.x, n.y, n.z) : seat.q().inv(new V3(n.x, n.y, n.z));
        var data = getEntityData();
        data.set(LX, (float) local.x); data.set(LY, (float) local.y); data.set(LZ, (float) local.z);
        data.set(NX, (float) nl.x); data.set(NY, (float) nl.y); data.set(NZ, (float) nl.z);
        setPos(mid.x, mid.y - MID, mid.z);
    }

    // ------------------------------------------------------------------ what both sides know
    public int kind() { return getEntityData().get(KIND); }
    public boolean turret() { return (getEntityData().get(FLAGS) & TURRET) != 0; }
    /** The part of the machine's real shape it holds on to; "" when it holds on to the machine as a whole, or to a wall. */
    public String part() { return getEntityData().get(PART); }
    /** It goes round with the gun. */
    public boolean onTurret() { return turret() || part().equals("turret"); }
    /** What its place and facing are given in, now. null for a wall, and when what carries it cannot say. */
    private Hull.Pose seat() { Entity h = host(); return h == null || h.isRemoved() ? null : Mount.seat(h, part(), turret()); }
    public boolean armed() { return (getEntityData().get(FLAGS) & ARMED) != 0; }
    /** The button has been pressed: a moment and it goes. */
    public boolean lit() { return (getEntityData().get(FLAGS) & LIT) != 0; }
    private void flag(int bit, boolean on) { int f = getEntityData().get(FLAGS); getEntityData().set(FLAGS, on ? f | bit : f & ~bit); }
    /** Its middle in the axes of what carries it. */
    public V3 local() { var d = getEntityData(); return new V3(d.get(LX), d.get(LY), d.get(LZ)); }
    /** Which way the skin under it faces: in the axes of what carries it, or in those of the world for a wall. */
    public V3 normal() { var d = getEntityData(); return new V3(d.get(NX), d.get(NY), d.get(NZ)); }
    /** What carries it, if that is in sight. */
    public Entity host() { if (!level().isClientSide()) return carrier; int id = getEntityData().get(HOST); return id < 0 ? null : level().getEntity(id); }
    public Vec3 center() { return position().add(0, MID, 0); }
    /** Which way it looks out of the skin, in the world. */
    public Vec3 out() {
        Entity h = host(); Hull.Pose p = seat();
        V3 n = p != null ? p.q().rot(normal()) : h == null || h.isRemoved() ? normal() : Mount.pose(h).rot(normal());
        return new Vec3(n.x, n.y, n.z);
    }
    public String ownerId() { return getEntityData().get(OWNER); }
    public UUID owner() { return owner; }
    public String ownerName() { return ownerName; }
    public BlockPos block() { return block; }
    public int face() { return face; }
    public boolean burning() { return fuse >= 0 || blown; }
    public Item item() { return kind() == C4 ? MonolithF35B.C4_ITEM : MonolithF35B.VOG[GrenadeEntity.STICKY - 1]; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, C4); b.define(HOST, -1); b.define(FLAGS, 0); b.define(OWNER, ""); b.define(PART, "");
        b.define(LX, 0f); b.define(LY, 0f); b.define(LZ, 0f); b.define(NX, 0f); b.define(NY, 1f); b.define(NZ, 0f);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        var d = getEntityData();
        o.putInt("kind", kind()); o.putInt("face", face); o.putInt("flags", d.get(FLAGS) & ~LIT);
        if (owner != null) o.putString("owner", owner.toString());
        o.putString("owner_name", ownerName);
        if (hostId != null) o.putString("host", hostId.toString());
        o.putString("part", part());
        if (block != null) { o.putBoolean("on_block", true); o.putInt("bx", block.getX()); o.putInt("by", block.getY()); o.putInt("bz", block.getZ()); }
        o.putFloat("lx", d.get(LX)); o.putFloat("ly", d.get(LY)); o.putFloat("lz", d.get(LZ)); o.putFloat("nx", d.get(NX)); o.putFloat("ny", d.get(NY)); o.putFloat("nz", d.get(NZ));
    }
    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        var d = getEntityData();
        d.set(KIND, in.getIntOr("kind", C4)); face = Math.max(0, Math.min(3, in.getIntOr("face", 1))); d.set(FLAGS, in.getIntOr("flags", 0) & ~LIT);
        owner = id(in.getStringOr("owner", "")); ownerName = in.getStringOr("owner_name", ""); hostId = id(in.getStringOr("host", ""));
        d.set(OWNER, owner == null ? "" : owner.toString()); d.set(PART, in.getStringOr("part", ""));
        block = in.getBooleanOr("on_block", false) ? new BlockPos(in.getIntOr("bx", 0), in.getIntOr("by", 0), in.getIntOr("bz", 0)) : null;
        d.set(LX, in.getFloatOr("lx", 0)); d.set(LY, in.getFloatOr("ly", 0)); d.set(LZ, in.getFloatOr("lz", 0)); d.set(NX, in.getFloatOr("nx", 0)); d.set(NY, in.getFloatOr("ny", 1)); d.set(NZ, in.getFloatOr("nz", 0));
        d.set(HOST, -1); carrier = null;
    }
    private static UUID id(String s) { try { return s.isEmpty() ? null : UUID.fromString(s); } catch (IllegalArgumentException e) { return null; } }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 96 * 96; }
    @Override public ItemStack getPickResult() { return new ItemStack(item()); }

    // ------------------------------------------------------------------ waiting
    @Override
    public void tick() { if (level().isClientSide()) { waits(); return; } com.monolith.f35b.war.Heal.open(); try { waits(); } finally { com.monolith.f35b.war.Heal.shut(); } }
    private void waits() {
        super.tick();
        Hull.Pose seat = seat();
        if (seat != null) { V3 mid = seat.out(local()); setPos(mid.x, mid.y - MID, mid.z); }
        if (level().isClientSide()) {
            if (lit()) { if (tickCount % 2 == 0) level().playLocalSound(getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.35f, 2f, false); }
            else if (armed() && tickCount % 40 == 0) level().playLocalSound(getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.10f, 2f, false);
            return;
        }
        ServerLevel l = (ServerLevel) level();
        if (!known) { known = true; Charges.add(this); if (isRemoved()) return; }
        if (fuse >= 0) {                                                            // the signal has come: whatever becomes of its hold now, it goes where it is
            if (fuse-- == 0) { blown = true; Charges.blast(l, this); discard(); }
            return;
        }
        if (hostId != null) {
            if (carrier != null && (carrier.isRemoved() || carrier instanceof LivingEntity m && m.isDeadOrDying())) {
                boolean gone = !carrier.isRemoved() || carrier.getRemovalReason() != null && carrier.getRemovalReason().shouldDestroy();
                carrier = null; getEntityData().set(HOST, -1);
                if (gone) { fall(l); return; }                                      // blown up, taken apart, dead: nothing to hold on to
            }
            if (carrier == null) {                                                  // read from the disk, or what carried it has gone out of sight
                Entity e = l.getEntity(hostId);
                if (e != null && e.isAlive()) { carrier = e; getEntityData().set(HOST, e.getId()); lost = 0; }
                else if (++lost > 200) { fall(l); return; }
            }
        } else if (block != null && tickCount % 5 == 0 && l.getBlockState(block).getCollisionShape(l, block).isEmpty()) { fall(l); return; }   // the wall is gone
        if (!armed() && tickCount >= ARMING) { flag(ARMED, true); l.playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.45f, 1.9f); }
    }

    /** Nothing under it any more: it drops, and holds on to whatever it meets next. */
    private void fall(ServerLevel l) {
        GrenadeEntity.drop(l, center(), kind() == C4 ? GrenadeEntity.C4 : GrenadeEntity.STICKY, owner, ownerName);
        blown = true; discard();
    }
    /** One charge too many for its owner: this one goes silent and lies there as the thing it was made of. */
    void letGo() {
        if (blown || !(level() instanceof ServerLevel l)) return;
        Vec3 c = center();
        ItemEntity it = new ItemEntity(l, c.x, c.y, c.z, new ItemStack(item())); it.setPickUpDelay(10); l.addFreshEntity(it);
        blown = true; discard();
    }

    /** The signal has come. @param delay ticks until it goes  @param from where the button was pressed */
    public boolean fire(int delay, Vec3 from) {
        if (blown || fuse >= 0 || isRemoved()) return false;
        fuse = Math.max(0, delay); pressedFrom = from; flag(LIT, true);
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel l, DamageSource src, float amount) {
        if (blown || isRemoved() || !src.is(DamageTypeTags.IS_EXPLOSION) || amount < 1f) return false;      // fists, bullets and fire do nothing to it
        fire(2 + random.nextInt(4), null);                                                               // a blast next to it does
        return true;
    }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(p instanceof ServerPlayer sp) || !(level() instanceof ServerLevel l) || burning()) return InteractionResult.PASS;
        boolean mine = owner != null && owner.equals(sp.getUUID());
        if (tickCount < 16 && mine) return InteractionResult.CONSUME;                                      // the long touch that has stuck it on does not take it off again
        if (mine || sp.hasInfiniteMaterials()) {                                                           // his own comes off in his hand
            ItemStack s = new ItemStack(item());
            if (!sp.hasInfiniteMaterials() && !sp.getInventory().add(s)) sp.drop(s, false);
            l.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 0.9f);
            sp.displayClientMessage(Component.translatable("hud.monolith_f35b.charge_taken"), true);
            blown = true; discard();
            return InteractionResult.SUCCESS;
        }
        if (sp.getItemInHand(hand).is(Items.SHEARS)) {                                                     // somebody else's has to be cut off
            Vec3 c = center();
            ItemEntity it = new ItemEntity(l, c.x, c.y, c.z, new ItemStack(item())); it.setPickUpDelay(10); l.addFreshEntity(it);
            l.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.8f, 1.2f);
            sp.displayClientMessage(Component.translatable("hud.monolith_f35b.charge_taken"), true);
            ServerPlayer o = owner == null ? null : l.getServer().getPlayerList().getPlayer(owner);
            if (o != null) o.displayClientMessage(Component.translatable("hud.monolith_f35b.charge_cut"), true);
            blown = true; discard();
            return InteractionResult.SUCCESS;
        }
        if (hand == InteractionHand.MAIN_HAND) sp.displayClientMessage(Component.translatable("hud.monolith_f35b.charge_foreign"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) Charges.forget(this, !blown && reason != null && !reason.shouldDestroy());
        super.remove(reason);
    }
}
