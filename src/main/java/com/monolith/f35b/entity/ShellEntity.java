package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.Fx;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A round in flight. Speeds are a fifth of the real ones, so the tracer can be seen and led like in a
 * tank game at Minecraft distances. The server decides what is hit; clients just fly the same arc.
 */
public class ShellEntity extends Entity {
    public static final int AP = 0, HE = 1, MG = 2, CANNON = 3, ROCKET = 4, ATGM = 5, GMLRS = 6, ATACMS = 7, WARHEAD = 8, THERMO = 9, SAM = 10, DART = 11, AP152 = 12, HE152 = 13, AP128 = 14, HESH = 15, FLAK = 16, SAM4 = 17, TAMIR = 18, JAVELIN = 19,
            MOSKIT = 20, HMG = 21, AGM = 22, MK82 = 23, GBU = 24, MOP = 25, GAU = 26,
            /* free fall: three tonnes; seven tonnes of thermobaric */ FAB = 27, FOAB = 28, /* cruise missile */ CRUISE = 29, /* 57 mm slug of the rail guns */ SLUG = 30, TORPEDO = 31;
    /** Free-falling things. Speed and weight are chosen so that they land within sight of the aircraft. */
    public static boolean bomb(int k) { return k == MK82 || k == GBU || k == MOP || k == FAB || k == FOAB; }
    /** Long-range rockets: a white column behind them, a crater in front. */
    public static boolean strike(int k) { return k == GMLRS || k == ATACMS; }
    /** Bursts by its own rules rather than as a shell. */
    private static boolean special(int k) { return k == WARHEAD || k == THERMO || k == TORPEDO || skims(k) || homing(k); }
    /** Flies by itself to a point beyond the horizon, low. */
    public static boolean skims(int k) { return k == MOSKIT || k == CRUISE; }
    public static boolean homing(int k) { return k == SAM || k == SAM4 || k == TAMIR; }
    /** What an active shield can catch: rockets, missiles and slow high-explosive shells. */
    public static boolean stoppable(int k) { return k == HE || k == HE152 || k == HESH || k == ROCKET || k == ATGM || k == THERMO || k == JAVELIN || k == AGM || skims(k) || homing(k); }
    public Entity vehicle() { return vehicle; }
    public Entity prey() { return prey; }
    /** Blocks per second. */
    public static final double[] SPEED = {340, 170, 190, 200, 120, 125, 170, 170, 400, 80, 250, 270, 380, 190, 330, 160, 240, 340, 300, 105, 230, 300, 190, 60, 60, 60, 260, 60, 60, 190, 420, 22};
    public static final double[] DROP = {1, 1, 1, 1, 0.35, 0, 0, 0, 0, 1, 0, 1, 1, 1, 1, 1, 0.8, 0, 0, 0, 0, 1, 0, 3, 3, 3, 1, 3, 3, 0, 0.5, 0};
    private static final double[] LIFE = {80, 80, 60, 60, 90, 160, 46, 46, 40, 300, 160, 60, 80, 80, 80, 90, 44, 260, 70, 220, 900, 46, 160, 600, 600, 600, 50, 600, 600, 1400, 34, 900};

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float>[] D = new EntityDataAccessor[4];
    static { for (int i = 0; i < 4; i++) D[i] = SynchedEntityData.defineId(ShellEntity.class, EntityDataSerializers.FLOAT); }
    /** Which missile it is, for whoever sees it: its body in the shape "sams", and what it does when it bursts. */
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(ShellEntity.class, EntityDataSerializers.INT);
    /** @param k how hard it hits, against the lightest missile of the air defence  @param far how far its splinters bring down what flies  @param half half its length */
    public record Body(String part, double k, double far, float half) { }
    public static final Body[] BODIES = {new Body("", 1, 0, 0), new Body("m48n6", 9, 26, 3.6f), new Body("m77n6", 14, 34, 4.8f), new Body("m9m96", 6, 18, 2.8f), new Body("v600", 7, 22, 2.95f), new Body("m9m317", 7, 20, 2.75f), new Body("m9m338", 3, 10, 1.5f), new Body("m57e6", 2.5, 9, 1.6f), new Body("m9m333", 1.6, 7, 1.1f),
            new Body("pac3", 8, 20, 2.6f), new Body("tamir", 2, 9, 1.5f), new Body("irist", 4, 12, 1.75f), new Body("amraam", 4, 12, 1.8f), new Body("thaad", 12, 26, 3.1f), new Body("sm2", 5, 16, 2.35f), new Body("aam", 1, 0, 1.55f), new Body("zur1", 5, 14, 1.5f), new Body("kinzhal", 1, 0, 4f), new Body("zircon", 1, 0, 4.6f), new Body("kh101", 1, 0, 3.7f)};
    /** What a launcher, a ship or an aircraft fires, by its name. */
    private static final java.util.Map<String, String> OF = java.util.Map.ofEntries(java.util.Map.entry("s400", "m48n6"), java.util.Map.entry("s500", "m77n6"), java.util.Map.entry("s350", "m9m96"), java.util.Map.entry("s125", "v600"), java.util.Map.entry("buk", "m9m317"), java.util.Map.entry("tor", "m9m338"), java.util.Map.entry("pantsir", "m57e6"), java.util.Map.entry("tunguska", "m57e6"),
            java.util.Map.entry("strela10", "m9m333"), java.util.Map.entry("patriot", "pac3"), java.util.Map.entry("dome", "tamir"), java.util.Map.entry("irist", "irist"), java.util.Map.entry("nasams", "amraam"), java.util.Map.entry("thaad", "thaad"), java.util.Map.entry("smd", "zur1"), java.util.Map.entry("ship", "sm2"), java.util.Map.entry("jet", "aam"));
    public Body body() { return BODIES[Math.max(0, Math.min(BODIES.length - 1, entityData.get(LOOK)))]; }
    /** It is the missile of this launcher. */
    public ShellEntity from(String who) { String n = OF.getOrDefault(who, who); for (int i = 1; i < BODIES.length; i++) if (BODIES[i].part.equals(n)) entityData.set(LOOK, i); return this; }

    private Entity vehicle, gunner, prey;
    /** Top speed in blocks per tick and ticks before it starts to steer, for the missile that comes down from above. */
    private double fast = SPEED[19] / 20;
    private int delay = 8;
    private boolean immune;
    private Vec3 spot;
    private boolean blinded, diving;

    /** Steers itself or is steered, so that jamming makes a difference. */
    public boolean guided() { return !blinded && (kind() == ATGM || kind() == SAM || kind() == AGM); }
    /** Follows a radar or a command link, not heat or an image. */
    public boolean byRadio() { int k = kind(); return !blinded && (k == ATGM || k == SAM || k == SAM4 || k == TAMIR); }
    public boolean hunts(Entity e) { return !blinded && prey == e; }
    /** Only seen going up; the shell itself comes down through {@link Strikes}. */
    public boolean climbing;
    /** After how many ticks of its climb it is out of sight. */
    public int sight = 13;
    /** Jammed: flies on wherever it happens to point. */
    public void blind() { over("flares", null); blinded = true; prey = null; gunner = null; spot = null; }

    /** A laser in the eye of the seeker: blind, and thrown off its line. */
    public void dazzle() {
        blind();
        V3 v = new V3(entityData.get(D[1]), entityData.get(D[2]), entityData.get(D[3]));
        double a = Math.toRadians((random.nextBoolean() ? 1 : -1) * (9 + random.nextDouble() * 5)), c = Math.cos(a), n = Math.sin(a);
        put(new V3(v.x * c - v.z * n, v.y + v.len() * 0.07, v.x * n + v.z * c));
    }

    public ShellEntity(EntityType<? extends ShellEntity> type, Level level) { super(type, level); noPhysics = true; }

    public static void fire(TankEntity t, int type) { fire(t, type, type == MG || type == HMG ? 0 : t.barrel()); }
    /** @param x how far the barrel lies to the right of the middle one */
    public static void fire(TankEntity t, int type, double x) {
        if (!(t.level() instanceof ServerLevel sl)) return;
        V3 b = TankModel.bore(t.st), from = type == MG || type == HMG
                ? TankModel.onTurret(t.st, t.spec().mg) : TankModel.muzzle(t.st);
        if (x != 0) from = from.add(t.st.q.rot(Quat.axisAngle(new V3(0, 1, 0), t.st.turret).rot(new V3(x, 0, 0))));
        // nose against a wall: the shell leaves from inside the mantlet, not from the far side of the wall
        V3 root = TankModel.onTurret(t.st, new V3(t.spec().turretX + x, t.spec().gunY, t.spec().gunZ - 0.35));
        if (trace(sl, t, new Vec3(root.x, root.y, root.z), new Vec3(from.x, from.y, from.z), t) != null) from = root;
        if (type == MG || type == HMG) b = b.add(new V3(sl.random.nextGaussian(), sl.random.nextGaussian(), sl.random.nextGaussian()).mul(0.0025)).norm();
        launch(sl, t, from, b, type, t.st.vel);
    }

    /** @param carrier velocity of the vehicle, m/s */
    /** A shell of a film, with so many ticks to live: it flies straight, goes through whatever is in its way and harms nothing. What happens where it arrives is the script's. */
    public int ghost;
    /** @param perTick how far it flies in a tick  @param ticks how long it flies */
    public static ShellEntity ghost(ServerLevel sl, Entity vehicle, V3 from, V3 perTick, int type, int ticks) {
        ShellEntity s = new ShellEntity(MonolithF35B.SHELL, sl);
        s.setPos(from.x, from.y, from.z); s.vehicle = vehicle; s.ghost = Math.max(1, ticks);
        s.entityData.set(D[0], (float) type);
        s.entityData.set(D[1], (float) perTick.x); s.entityData.set(D[2], (float) perTick.y); s.entityData.set(D[3], (float) perTick.z);
        sl.addFreshEntity(s);
        return s;
    }
    public static ShellEntity launch(ServerLevel sl, Entity vehicle, V3 from, V3 dir, int type, V3 carrier) {
        ShellEntity s = new ShellEntity(MonolithF35B.SHELL, sl);
        V3 v = dir.norm().mul(SPEED[type]).add(carrier).mul(0.05);
        s.setPos(from.x, from.y, from.z);
        s.vehicle = vehicle;
        s.gunner = vehicle == null ? null : vehicle instanceof SoldierEntity ? vehicle : vehicle instanceof PickupEntity p ? p.operator() : vehicle instanceof TankEntity t ? t.gunner() : vehicle instanceof HeliEntity h ? h.gunner() : vehicle.getControllingPassenger();
        s.entityData.set(D[0], (float) type);
        s.entityData.set(D[1], (float) v.x); s.entityData.set(D[2], (float) v.y); s.entityData.set(D[3], (float) v.z);
        sl.addFreshEntity(s); com.monolith.f35b.net.Din.fired(sl, vehicle, from, type);
        return s;
    }

    /** A guided missile: homes on {@code prey}, or follows the gunner's sight when there is none. */
    public static ShellEntity sam(ServerLevel sl, Entity vehicle, Entity gunner, V3 from, V3 dir, Entity prey) { return sam(sl, vehicle, gunner, from, dir, prey, SAM); }
    public static ShellEntity sam(ServerLevel sl, Entity vehicle, Entity gunner, V3 from, V3 dir, Entity prey, int kind) {
        ShellEntity s = new ShellEntity(MonolithF35B.SHELL, sl);
        V3 v = dir.norm().mul(SPEED[kind] / 20);
        s.setPos(from.x, from.y, from.z);
        s.vehicle = vehicle; s.gunner = gunner; s.prey = prey;
        s.entityData.set(D[0], (float) kind);
        s.entityData.set(D[1], (float) v.x); s.entityData.set(D[2], (float) v.y); s.entityData.set(D[3], (float) v.z);
        sl.addFreshEntity(s); com.monolith.f35b.net.Din.fired(sl, vehicle, from, kind);
        return s;
    }

    /** Air to ground: straight at the vehicle, or at the spot when there is none. */
    public static void agm(ServerLevel sl, Entity vehicle, Entity gunner, V3 from, V3 dir, Entity prey, Vec3 spot) {
        ShellEntity s = made(sl, vehicle, gunner, from, dir.norm().mul(SPEED[AGM] / 20), AGM);
        s.prey = prey; s.spot = spot;
        sl.addFreshEntity(s);
    }

    /** A drag chute takes off half of the speed: the bomb lands where it can still be seen and the aircraft is gone by then. */
    private static final double CARRY = 0.5;

    /** Let go with the speed of the aircraft. A guided one corrects itself onto a vehicle that stands close to where it would fall. */
    public static void bomb(ServerLevel sl, Entity vehicle, Entity gunner, V3 from, V3 carrier, int type) {
        ShellEntity s = made(sl, vehicle, gunner, from, carrier.mul(0.05 * CARRY), type);
        if (type != MK82) {
            Vec3 at = impact(sl, vehicle, from, carrier, type);
            if (at != null) {
                double best = 18;
                for (Entity e : sl.getEntities(vehicle, new AABB(at, at).inflate(18))) if (Sides.armour(e) && e.position().distanceTo(at) < best) { best = e.position().distanceTo(at); s.prey = e; }
                s.spot = at;
            }
        }
        sl.addFreshEntity(s);
    }

    /** Where a bomb let go now would land; null when it leaves the loaded world. */
    public static Vec3 impact(Level l, Entity self, V3 from, V3 carrier, int type) {
        Vec3 p = new Vec3(from.x, from.y, from.z);
        carrier = carrier.mul(CARRY);
        double ground = l.getMinY() - 100;
        for (int t = 1; t < 300; t++) {
            Vec3 q = p.add(carrier.x * 0.05, carrier.y * 0.05 - 9.81 / 400 * DROP[type] * t, carrier.z * 0.05);
            BlockHitResult b = l.clip(new ClipContext(p, q, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
            if (b.getType() != HitResult.Type.MISS) return b.getLocation();
            var bp = net.minecraft.core.BlockPos.containing(q);
            if (l.hasChunkAt(bp)) ground = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
            else if (q.y < ground) return new Vec3(q.x, ground, q.z);            // beyond the loaded world: assume the land goes on like this
            if (q.y < l.getMinY() - 8) return null;
            p = q;
        }
        return null;
    }

    private static ShellEntity made(ServerLevel sl, Entity vehicle, Entity gunner, V3 from, V3 v, int type) {
        ShellEntity s = new ShellEntity(MonolithF35B.SHELL, sl);
        s.setPos(from.x, from.y, from.z);
        s.vehicle = vehicle; s.gunner = gunner;
        s.entityData.set(D[0], (float) type);
        s.entityData.set(D[1], (float) v.x); s.entityData.set(D[2], (float) v.y); s.entityData.set(D[3], (float) v.z);
        return s;
    }

    /** Fire and forget: climbs, then comes down on the roof of {@code prey}, or on the spot when there is none. */
    public static void javelin(ServerLevel sl, Entity shooter, V3 from, V3 dir, Entity prey, Vec3 spot) { javelin(sl, shooter, from, dir, prey, spot, false); }
    /** @param flat straight at it, for what stands under a roof or too near for the climb */
    public static ShellEntity javelin(ServerLevel sl, Entity shooter, V3 from, V3 dir, Entity prey, Vec3 spot, boolean flat) {
        ShellEntity s = new ShellEntity(MonolithF35B.SHELL, sl); s.flat = flat; if (flat) s.delay = 4;
        V3 v = dir.norm().add(new V3(0, flat ? 0.07 : 0.28, 0)).norm().mul(0.9);                  // pushed out of the tube, the engine lights in the air
        s.setPos(from.x, from.y, from.z);
        s.vehicle = shooter; s.gunner = shooter; s.prey = prey; s.spot = spot;
        s.entityData.set(D[0], (float) JAVELIN);
        s.entityData.set(D[1], (float) v.x); s.entityData.set(D[2], (float) v.y); s.entityData.set(D[3], (float) v.z);
        sl.addFreshEntity(s); return s;
    }

    // ------------------------------------------------------------------ whoever let it go from the shoulder hears how it ended
    private boolean flat; private java.util.UUID waits;
    public void tell(net.minecraft.server.level.ServerPlayer p) { waits = p.getUUID(); }
    /** @param how hit, flares, smoke, stopped or miss */
    void over(String how, Entity what) {
        if (waits == null || !(level() instanceof ServerLevel l)) return; var p = l.getServer().getPlayerList().getPlayer(waits); waits = null; if (p == null) return;
        var t = new net.minecraft.nbt.CompoundTag(); t.putString("r", how); if (what != null) { t.putString("n", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(what.getType()).toString()); t.putInt("m", (int) what.distanceTo(p)); }
        com.monolith.f35b.os.OsServer.tell(p, "arm.over", t);
    }
    /** Taken out of the air by somebody else, for whatever goes its own way says so itself before. */
    @Override public void remove(RemovalReason why) { if (why == RemovalReason.DISCARDED && !level().isClientSide()) over("stopped", null); super.remove(why); }

    /** The same trick from a helicopter: faster, and it starts with the speed of the machine. */
    public static void hellfire(ServerLevel sl, Entity heli, V3 from, V3 dir, V3 carrier, Entity prey, Vec3 spot) {
        ShellEntity s = new ShellEntity(MonolithF35B.SHELL, sl);
        V3 v = dir.norm().mul(1.6).add(carrier.mul(0.05));
        s.setPos(from.x, from.y, from.z);
        s.vehicle = heli; s.gunner = heli instanceof HeliEntity h ? h.gunner() : heli.getControllingPassenger(); s.prey = prey; s.spot = spot; s.fast = 8; s.delay = 3;
        s.entityData.set(D[0], (float) JAVELIN);
        s.entityData.set(D[1], (float) v.x); s.entityData.set(D[2], (float) v.y); s.entityData.set(D[3], (float) v.z);
        sl.addFreshEntity(s);
    }

    /** A shaped charge that arrived on its own wings: the armour is hit exactly as by an anti-tank missile. */
    static void charge(ServerLevel sl, Entity carrier, Entity gunner, Vec3 at, V3 dir) {
        ShellEntity s = new ShellEntity(MonolithF35B.SHELL, sl);
        V3 v = dir.norm().mul(SPEED[ATGM] / 20);
        Vec3 d = new Vec3(dir.x, dir.y, dir.z).normalize(), from = at.subtract(d.scale(1.2));
        s.setPos(from);
        s.vehicle = carrier; s.gunner = gunner;
        s.entityData.set(D[0], (float) ATGM);
        s.entityData.set(D[1], (float) v.x); s.entityData.set(D[2], (float) v.y); s.entityData.set(D[3], (float) v.z);
        Hit h = trace(sl, s, from, from.add(d.scale(5)), carrier);
        s.impact(sl, h != null ? h : new Hit(at, null, 0));
        s.discard();
    }

    /** Where the flares hang: well to the side of the machine and below it, seen from the missile. */
    private Vec3 burning(Vec3 v) {
        Vec3 side = new Vec3(-v.z, 0, v.x);
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
        return prey.position().add(side.scale((random.nextBoolean() ? 1 : -1) * (24 + random.nextDouble() * 10))).add(0, -8 - random.nextDouble() * 6, 0);
    }

    /** The Moskit: thrown out of its container, drops to the wave tops, weaves on the last stretch. */
    public static void moskit(ServerLevel sl, Entity ship, V3 from, V3 dir, V3 carrier, Entity prey, Vec3 spot) {
        ShellEntity s = new ShellEntity(MonolithF35B.SHELL, sl);
        V3 v = dir.norm().mul(2.2).add(carrier.mul(0.05));
        s.setPos(from.x, from.y, from.z);
        s.vehicle = ship; s.gunner = ship.getControllingPassenger(); s.prey = prey; s.spot = spot;
        s.entityData.set(D[0], (float) MOSKIT);
        s.entityData.set(D[1], (float) v.x); s.entityData.set(D[2], (float) v.y); s.entityData.set(D[3], (float) v.z);
        sl.addFreshEntity(s);
    }

    /** The first second of a rocket that comes down somewhere else, see {@link Strikes#schedule}. */
    public static void climb(ServerLevel sl, Entity carrier, Entity gunner, V3 from, V3 dir, int kind) {
        ShellEntity s = made(sl, carrier, gunner, from, dir.norm().mul(SPEED[kind] / 20), kind);
        s.climbing = true;
        sl.addFreshEntity(s);
    }
    /** From the rails; a slug sent after one certain thing kills it when it passes close enough. */
    public static void slug(ServerLevel sl, Entity carrier, Entity gunner, V3 from, V3 dir, Entity prey) {
        ShellEntity s = made(sl, carrier, gunner, from, dir.norm().mul(SPEED[SLUG] / 20), SLUG);
        s.prey = prey;
        sl.addFreshEntity(s);
    }
    /** Where a guided one is going, or null. */
    public Vec3 goal() { return spot; }
    boolean friendOf(Entity e) { String a = vehicle == null ? null : Sides.of(vehicle), b = Sides.of(e); return a != null && a.equals(b); }

    /** Out of the tube, then along the surface after whatever makes the most noise. */
    public static void torpedo(ServerLevel sl, Entity carrier, Entity gunner, V3 from, V3 dir, Entity prey, Vec3 spot) {
        ShellEntity s = made(sl, carrier, gunner, from, new V3(dir.x, 0, dir.z).norm().mul(0.7), TORPEDO);
        s.prey = prey; s.spot = spot;
        sl.addFreshEntity(s);
    }

    private Vec3 swim(ServerLevel sl, Vec3 at, Vec3 v) {
        int bx = (int) Math.floor(at.x), bz = (int) Math.floor(at.z);
        double top = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        boolean wet = sl.getFluidState(net.minecraft.core.BlockPos.containing(at.x, at.y, at.z)).is(net.minecraft.tags.FluidTags.WATER);
        if (tickCount > 25 && tickCount % 10 == 0 && (prey == null || !prey.isAlive())) {                       // lost it: the nearest hull ahead will do
            double best = 160;
            for (ShipEntity e : ShipEntity.near(sl, at, 160)) {
                if (e == vehicle || e.st.sink > 0) continue;
                Vec3 to = e.position().subtract(at);
                if (to.normalize().dot(v.normalize()) > 0.6 && to.length() < best) { best = to.length(); prey = e; }
            }
        }
        Vec3 goal = prey != null && prey.isAlive() ? prey.position().add(pace(prey).scale(Math.min(60, prey.distanceTo(this) / 1.1))) : spot;
        if (prey != null && prey.isAlive()) spot = prey.position();
        double speed = Math.min(SPEED[TORPEDO] / 20, Math.hypot(v.x, v.z) + 0.03);
        V3 now = new V3(v.x, 0, v.z).norm(), to = goal == null ? now : new V3(goal.x - at.x, 0, goal.z - at.z);
        if (goal != null && prey == null && to.len() < 6) { spot = null; to = now; }
        V3 d = now.add(to.norm().sub(now).clampLen(tickCount < 12 ? 0 : 0.055)).norm().mul(speed);
        double depth = prey instanceof ShipEntity e ? e.st.depth + 1.6 : 1.6, vy = wet ? Math.max(-0.14, Math.min(0.14, (top - depth - at.y) * 0.08)) : v.y - 0.04;
        V3 n = new V3(d.x, vy, d.z);
        put(n);
        return new Vec3(n.x, n.y, n.z);
    }

    /** A cruise missile dropped by an aircraft or thrown up by a ship; it finds its own way to the point. */
    public static ShellEntity cruise(ServerLevel sl, Entity carrier, Entity gunner, V3 from, V3 dir, V3 drift, Vec3 spot) { return cruise(sl, carrier, gunner, from, dir, drift, spot, CRUISE); }
    public static ShellEntity cruise(ServerLevel sl, Entity carrier, Entity gunner, V3 from, V3 dir, V3 drift, Vec3 spot, int kind) {
        ShellEntity s = made(sl, carrier, gunner, from, dir.norm().mul(2.0).add(drift.mul(0.05)), kind);
        s.spot = spot;
        sl.addFreshEntity(s); return s;
    }

    private Vec3 skim(ServerLevel sl, Vec3 at, Vec3 v) {
        if (prey != null && prey.isAlive()) spot = prey.position().add(0, prey.getBbHeight() * 0.4, 0).add(pace(prey).scale(Math.min(25, prey.distanceTo(this) / 11)));
        V3 now = new V3(v.x, v.y, v.z).norm();
        double x = spot.x - at.x, z = spot.z - at.z, far = Math.hypot(x, z), speed = Math.min(SPEED[kind()] / 20, v.length() + 0.42);
        if (tickCount < 9) { V3 d = now.mul(speed); put(d); return new Vec3(d.x, d.y, d.z); }
        V3 to;
        if (far < 75) to = new V3(x, spot.y - at.y, z).norm();
        else {
            double ground = -1e9;                                            // looks ahead for masts, trees and hills
            for (int i = 0; i <= 5; i++) {
                double d = i * 17; int bx = (int) Math.floor(at.x + x / far * d), bz = (int) Math.floor(at.z + z / far * d);
                if (sl.hasChunk(bx >> 4, bz >> 4)) ground = Math.max(ground, sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, bx, bz));
            }
            if (ground < -1e8) ground = at.y - 7;
            double weave = far < 260 ? Math.sin(tickCount * 0.42) * 0.30 : 0, up = Math.max(-0.28, Math.min(0.9, (ground + 7 - at.y) * 0.045));
            to = new V3(x / far - z / far * weave, up, z / far + x / far * weave).norm();
        }
        V3 d = now.add(to.sub(now).clampLen(far < 75 ? 0.40 : tickCount < 30 ? 0.10 : 0.22)).norm().mul(speed);
        put(d);
        return new Vec3(d.x, d.y, d.z);
    }
    private void put(V3 d) { entityData.set(D[1], (float) d.x); entityData.set(D[2], (float) d.y); entityData.set(D[3], (float) d.z); }

    /** Flares: decided once for every salvo and every missile. */
    private boolean fooled() {
        if (!(prey instanceof HeliEntity h) || distanceTo(h) < 10) return false;
        if (h.decoy <= 0) { immune = false; return false; }
        if (immune) return false;
        immune = random.nextDouble() > h.lure(kind());
        return !immune;
    }

    /** A rocket coming down; whoever fired it may be long gone. */
    public static ShellEntity fall(ServerLevel sl, Entity vehicle, Entity gunner, V3 from, V3 dir, int type) {
        ShellEntity s = new ShellEntity(MonolithF35B.SHELL, sl);
        V3 v = dir.norm().mul(SPEED[type] / 20);
        s.setPos(from.x, from.y, from.z);
        s.vehicle = vehicle;
        s.gunner = gunner;
        s.entityData.set(D[0], (float) type);
        s.entityData.set(D[1], (float) v.x); s.entityData.set(D[2], (float) v.y); s.entityData.set(D[3], (float) v.z);
        sl.addFreshEntity(s); return s;
    }

    public int kind() { return Math.round(entityData.get(D[0])); }
    /** Velocity in blocks per tick. */
    public Vec3 flight() { return new Vec3(entityData.get(D[1]), entityData.get(D[2]) - 9.81 / 400 * DROP[kind()] * tickCount, entityData.get(D[3])); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(LOOK, 0); for (var d : D) b.define(d, 0f); }
    @Override protected void readAdditionalSaveData(ValueInput in) { discard(); }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 500 * 500; }
    public void lerpTo(double x, double y, double z, float yr, float xr, int steps) { }

    /** On the player's side: draws the smoke of a missile as one thread and says whether it did; otherwise it is made of puffs. */
    public static java.util.function.Predicate<ShellEntity> smoke;
    /** Is its motor still burning? */
    public boolean burns() { int k = kind(); return k == SAM || k == AGM ? tickCount < 50 : k == SAM4 ? tickCount > 3 && tickCount < 130 : k == JAVELIN ? tickCount > 7 : k == TAMIR || tickCount < 16; }

    @Override
    public void tick() { if (level().isClientSide()) { flies(); return; } com.monolith.f35b.war.Heal.open(); try { flies(); } finally { com.monolith.f35b.war.Heal.shut(); } }
    private void flies() {
        super.tick();
        if (tickCount == 1 && vehicle != null && !level().isClientSide()) com.monolith.f35b.suit.Hide.flash(vehicle);
        Vec3 from = position(), v = flight(), to = from.add(v);
        if (level().isClientSide()) {
            if (kind() == WARHEAD) {                                // no smoke at mach ten, only a glowing scratch in the sky
                for (int i = 0; i < 5; i++) level().addAlwaysVisibleParticle(Fx.END_ROD, true, from.x + v.x * i / 5, from.y + v.y * i / 5, from.z + v.z * i / 5, 0, 0, 0);
            } else if (kind() == TORPEDO) {
                for (int i = 0; i < 5; i++) level().addAlwaysVisibleParticle(i % 2 == 0 ? Fx.BUBBLE_POP : Fx.CLOUD, true, from.x + v.x * i / 5 + random.nextGaussian() * 0.2, from.y + 0.2, from.z + v.z * i / 5 + random.nextGaussian() * 0.2, 0, 0.12, 0);
            } else if (skims(kind())) {
                for (int i = 0; i < 12; i++) level().addAlwaysVisibleParticle(i % 3 == 0 ? Fx.FLAME : i % 3 == 1 ? Fx.CAMPFIRE_COSY_SMOKE : Fx.CLOUD, true,
                        from.x + v.x * i / 12 + random.nextGaussian() * 0.15, from.y + v.y * i / 12 + random.nextGaussian() * 0.15, from.z + v.z * i / 12 + random.nextGaussian() * 0.15, 0, 0.006, 0);
            } else if (kind() == THERMO || kind() == JAVELIN || kind() == AGM || homing(kind())) {
                boolean burn = burns(), thread = (kind() == AGM || homing(kind())) && smoke != null && smoke.test(this);
                int n = kind() == SAM4 ? 9 : kind() == SAM ? 6 : 5;
                for (int i = 0; i < n; i++) if (!thread && (burn || i == 0))
                    level().addAlwaysVisibleParticle(burn && i % 3 == 0 ? Fx.FLAME : i % 2 == 0 ? Fx.CAMPFIRE_COSY_SMOKE : Fx.CLOUD, true,
                            from.x + v.x * i / n, from.y + v.y * i / n, from.z + v.z * i / n, 0, 0.004, 0);
            } else if (strike(kind())) {                                  // a thick white column that hangs in the air
                int n = kind() == ATACMS ? 26 : 17;
                for (int i = 0; i < n; i++) {
                    double f = i / (double) n, w = kind() == ATACMS ? 0.35 : 0.2;
                    level().addAlwaysVisibleParticle(i % 3 == 0 ? Fx.CAMPFIRE_COSY_SMOKE : i % 3 == 1 ? Fx.CLOUD : Fx.FLAME, true,
                            from.x - v.x * f + random.nextGaussian() * w, from.y - v.y * f + random.nextGaussian() * w, from.z - v.z * f + random.nextGaussian() * w, 0, 0.005, 0);
                }
            } else if (kind() == ATGM || kind() == ROCKET) {
                for (int i = 0; i < 3; i++) level().addAlwaysVisibleParticle(i == 0 ? Fx.CAMPFIRE_COSY_SMOKE : Fx.SMOKE, from.x + v.x * i / 3, from.y + v.y * i / 3, from.z + v.z * i / 3, 0, 0.004, 0);
            } else if (kind() == AP152) {
                for (int i = 0; i < 4; i++) level().addAlwaysVisibleParticle(Fx.ELECTRIC_SPARK, true, from.x + v.x * i / 4, from.y + v.y * i / 4, from.z + v.z * i / 4, 0, 0, 0);
            } else if (kind() == HE152 || kind() == HESH) {
                for (int i = 0; i < 3; i++) level().addAlwaysVisibleParticle(Fx.SMOKE, true, from.x + v.x * i / 3, from.y + v.y * i / 3, from.z + v.z * i / 3, 0, 0, 0);
            } else if (kind() == HE) level().addParticle(Fx.SMOKE, from.x, from.y, from.z, 0, 0, 0);
            setPos(to);
            return;
        }
        if (ghost > 0) { if (tickCount > ghost) discard(); else setPos(to); return; }
        com.monolith.f35b.war.Blame.fly(this);
        if (climbing && tickCount > sight) { discard(); return; }
        if (tickCount > LIFE[kind()] || !(level() instanceof ServerLevel sl)) { over("miss", null); discard(); return; }
        if (!skims(kind()) && kind() != SAM4 && !climbing && !onward(sl, from, v)) { over("miss", null); discard(); return; }
        if (kind() == ATGM && !blinded && vehicle instanceof Guide heli && vehicle.isAlive() && heli.guiding() && tickCount > 4) {
            v = steer(from, v, heli);
            to = from.add(v);
        }
        if (kind() == TORPEDO) { v = swim(sl, from, v); to = from.add(v); }
        if (skims(kind())) {
            if (spot == null) spot = from.add(v.lengthSqr() < 1e-6 ? new Vec3(0, 0, 600) : v.normalize().scale(600));                 // jammed: it goes on the way it was going
            // Outruns the loaded country: waits at its edge until the target area is there, then skips the part where nothing ticks.
            if (tickCount % 40 == 2) Strikes.ticket(sl, spot.x, spot.z);
            if (tickCount > 4 && !sl.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(from.add(v.scale(2))))) {
                if (!sl.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(spot))) return;
                Vec3 way = new Vec3(spot.x - from.x, 0, spot.z - from.z).normalize().scale(12);
                for (int i = 0; i < 300 && Math.hypot(spot.x - from.x, spot.z - from.z) > 50 && !(sl.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(from)) && sl.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(from.add(way.scale(2)))) && i > 0); i++) from = from.add(way);
                int bx = (int) Math.floor(from.x), bz = (int) Math.floor(from.z);
                sl.getChunk(bx >> 4, bz >> 4);
                from = new Vec3(from.x, sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, bx, bz) + 9, from.z);
            }
            v = skim(sl, from, v);
            to = from.add(v);
        }
        if ((kind() == JAVELIN || kind() == AGM) && prey != null && tickCount % 4 == 0 && Smoke.covers(sl, prey.position())) {       // lost in the smoke
            over("smoke", prey); spot = prey.position().add((random.nextBoolean() ? 1 : -1) * (9 + random.nextDouble() * 6), 0, (random.nextBoolean() ? 1 : -1) * (9 + random.nextDouble() * 6));
            prey = null;
        }
        if (kind() == JAVELIN) {
            if (fooled()) { over("flares", prey); spot = burning(v); prey = null; }
            v = flat ? straight(from, v) : top(from, v);
            to = from.add(v);
        }
        if (kind() == AGM) {
            Vec3 t = prey != null && prey.isAlive() ? prey.position().add(0, prey.getBbHeight() * 0.45, 0) : spot;
            if (t != null) {
                if (prey != null && prey.isAlive()) { spot = t; t = t.add(prey.getDeltaMovement().scale(Math.min(20, t.distanceTo(from) / v.length()))); }
                V3 now = new V3(v.x, v.y, v.z).norm(), d = now.add(new V3(t.x - from.x, t.y - from.y, t.z - from.z).norm().sub(now).clampLen(tickCount < 5 ? 0.03 : 0.20)).norm().mul(SPEED[AGM] / 20);
                entityData.set(D[1], (float) d.x); entityData.set(D[2], (float) d.y); entityData.set(D[3], (float) d.z);
                v = new Vec3(d.x, d.y, d.z); to = from.add(v);
            }
        }
        if (prey != null && prey.isAlive() && bomb(kind()) && tickCount > 6) {        // tail kit: the time left decides how fast it has to move sideways
            double g = 9.81 / 400 * DROP[kind()], drop = Math.max(0.5, from.y - prey.getY()), t = Math.max(1, (v.y + Math.sqrt(v.y * v.y + 2 * g * drop)) / g);
            Vec3 c = prey.position().add(prey.getDeltaMovement().scale(t)).subtract(from);
            V3 f = new V3(c.x / t - v.x, 0, c.z / t - v.z).clampLen(0.22);
            entityData.set(D[1], (float) (v.x + f.x)); entityData.set(D[3], (float) (v.z + f.z));
            v = flight(); to = from.add(v);
        }
        if (homing(kind())) {
            // the long-range missile outruns the loaded country: it skips the part where nothing ticks
            if (kind() == SAM4 && tickCount > 24 && prey != null && prey.isAlive()) {
                boolean skipped = false;
                for (int i = 0; i < 80 && prey.distanceToSqr(from) > 24 * 24 && !(ticking(sl, from.add(v)) && ticking(sl, from.add(v.scale(2)))); i++) {
                    Vec3 d = prey.position().subtract(from).normalize();
                    from = from.add(d.scale(16));
                    v = d.scale(SPEED[SAM4] / 20);
                    skipped = true;
                }
                if (skipped) setPos(from);
            }
            if (fooled()) { over("flares", prey); spot = burning(v); prey = null; gunner = null; }
            if (prey instanceof DroneEntity d) {
                if (d.getControllingPassenger() == null && d.distanceTo(this) < 70) d.flare();                  // the automatics look after an unattended drone
                if (d.decoy > 0 && d.distanceTo(this) > 12) { over("flares", d); prey = null; }
                if (prey == null) gunner = null;
            }
            v = home(from, v);
            to = from.add(v);
            if (prey != null && prey.isAlive() && tickCount > 1) {            // proximity fuse, in the target's own frame
                Vec3 c = prey.position().add(0, prey instanceof ShellEntity ? 0 : prey.getBbHeight() * 0.4, 0), m = pace(prey), rel = c.subtract(from), rv = v.subtract(m);
                double f = Math.max(0, Math.min(1, rel.dot(rv) / Math.max(1e-6, rv.lengthSqr()))), miss = rel.subtract(rv.scale(f)).length();
                if (miss < (kind() == SAM ? 4.5 : 7)) {
                    Vec3 at = from.add(v.scale(f));
                    blame(at, prey);
                    if (prey instanceof ShellEntity p) { p.discard(); Strikes.pop(sl, c.add(m.scale(f))); }
                    else Strikes.burst(sl, at, prey, vehicle, gunner, body(), kind() == SAM4 ? 4 : 1);
                    discard();
                    return;
                }
            }
        }
        if (kind() == SLUG) {
            if (prey != null && prey.isAlive()) {
                Vec3 c = prey instanceof ShellEntity m ? prey.position().add(m.flight().scale(0.5)) : prey.getBoundingBox().getCenter();
                double f = Math.max(0, Math.min(1, c.subtract(from).dot(v) / v.lengthSqr()));
                if (from.add(v.scale(f)).distanceTo(c) < 5 + (prey instanceof ShellEntity m ? m.flight().length() * 0.6 : 0)) {
                    Strikes.pop(sl, c); blame(c, prey);
                    if (prey instanceof ShellEntity) prey.discard(); else { prey.invulnerableTime = 0; prey.hurtServer(sl, sl.damageSources().explosion(vehicle, gunner), 60); }
                    discard();
                    return;
                }
            }
            for (Entity e : sl.getEntities(this, new AABB(from, to).inflate(3), e -> e instanceof AircraftEntity || e instanceof HeliEntity || e instanceof DroneEntity)) {
                if (e == vehicle || !e.isAlive() || e.onGround() || friendOf(e)) continue;
                Vec3 c = e.getBoundingBox().getCenter();
                double f = Math.max(0, Math.min(1, c.subtract(from).dot(v) / v.lengthSqr()));
                if (from.add(v.scale(f)).distanceTo(c) > 3 + e.getBbWidth() * 0.5) continue;
                blame(from.add(v.scale(f)), e); Strikes.flak(sl, from.add(v.scale(f)), e, vehicle, gunner, 0.4);
                discard();
                return;
            }
        }
        if (kind() == FLAK && tickCount > 1) for (Entity e : sl.getEntities(this, new AABB(from, to).inflate(3.5))) {   // time fuse set by the radar
            if (e == vehicle || !e.isAlive() || e.onGround() || e.getVehicle() != null || !(e instanceof net.minecraft.world.entity.LivingEntity && !Sides.mob(e) || e instanceof AircraftEntity || e instanceof HeliEntity || e instanceof DroneEntity)) continue;
            Vec3 c = e.getBoundingBox().getCenter();
            double f = Math.max(0, Math.min(1, c.subtract(from).dot(v) / v.lengthSqr()));
            Vec3 at = from.add(v.scale(f));
            if (at.distanceTo(c) > 2.6 + e.getBbWidth() * 0.5) continue;
            blame(at, e);
            sl.sendParticles(Fx.EXPLOSION, true, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            sl.sendParticles(Fx.LARGE_SMOKE, true, true, at.x, at.y, at.z, 4, 0.4, 0.4, 0.4, 0.02);
            if (e instanceof HeliEntity t) t.damage += 0.07 * t.spec().soft; else { e.invulnerableTime = 0; e.hurtServer(sl, sl.damageSources().explosion(vehicle, gunner), 14); }
            discard();
            return;
        }
        Hit h = trace(sl, this, from, to, vehicle);
        if (h != null) blame(h.at, h.entity);
        if (bomb(kind())) {
            if (h == null) { setPos(to); return; }
            Strikes.blast(sl, h.at, kind() == MK82 ? 4 : kind() == GBU ? 0 : kind() == FAB ? 1 : kind() == FOAB ? 6 : 5, vehicle, gunner);
            discard();
            return;
        }
        if (special(kind())) {
            if (h == null) { setPos(to); return; }
            if (h.entity instanceof RigEntity t && !homing(kind())) t.shellHit(kind());
            if (h.entity instanceof LunEntity t) t.shellHit(kind());
            if (h.entity instanceof ShipEntity t) t.shellHit(kind());
            if (homing(kind())) Strikes.burst(sl, h.at, h.entity, vehicle, gunner, body(), kind() == SAM4 ? 4 : 1); else Strikes.blast(sl, h.at, skims(kind()) || kind() == TORPEDO ? 1 : kind() == WARHEAD ? 2 : 3, vehicle, gunner);
            if (h.entity instanceof PickupEntity t) t.shellHit(kind());
            discard();
            return;
        }
        if (strike(kind())) {
            if (h == null) { setPos(to); return; }
            if (h.entity instanceof TruckEntity t) t.shellHit(kind());
            if (h.entity instanceof PickupEntity t) t.shellHit(kind());
            if (h.entity instanceof RigEntity t) t.shellHit(kind());
            if (h.entity instanceof LunEntity t) t.shellHit(kind());
            if (h.entity instanceof ShipEntity t) t.shellHit(kind());
            Strikes.blast(sl, h.at, kind() == ATACMS ? 1 : 0, vehicle, gunner);
            discard();
            return;
        }
        if (h == null) { setPos(to); return; }
        if (h.entity == null && (kind() == MG || kind() == HMG || kind() == DART || kind() == CANNON || kind() == GAU)) {        // through the window of a house and on
            Vec3 d = v.normalize(); var bp = net.minecraft.core.BlockPos.containing(h.at.add(d.scale(0.02))); var s = sl.getBlockState(bp);
            if (Panels.thin(s)) { Panels.shot(sl, bp, from, to, kind() == MG ? 1 : 4); setPos(h.at.add(d.scale(s.getBlock() instanceof net.minecraft.world.level.block.TransparentBlock ? 1.1 : 0.3))); return; }
        }
        impact(sl, h);
        discard();
    }

    private void blame(Vec3 at, Entity e) { if (waits != null) over(e != null && !(e instanceof net.minecraft.world.entity.decoration.HangingEntity) ? "hit" : "miss", e); int k = kind(); com.monolith.f35b.war.Blame.land(this, vehicle, gunner, at, e, k, k == MG || k == HMG || k == DART || k == GAU || k == CANNON || k == FLAK); }

    /** Beam riding: the missile keeps itself on the line from the launcher's sight to where it looks. */
    private Vec3 steer(Vec3 at, Vec3 v, Guide heli) {
        V3 o = heli.sightOrigin(), d = heli.sightDir(), p = new V3(at.x, at.y, at.z);
        V3 off = p.sub(o.add(d.mul(Math.max(0, p.sub(o).dot(d)))));             // how far off the beam it is
        V3 to = d.sub(off.mul(0.07).clampLen(0.5)).norm(), now = new V3(v.x, v.y, v.z).norm();
        V3 dir = now.add(to.sub(now).clampLen(0.26)).norm().mul(SPEED[ATGM] / 20);
        entityData.set(D[1], (float) dir.x); entityData.set(D[2], (float) dir.y); entityData.set(D[3], (float) dir.z);
        return new Vec3(dir.x, dir.y, dir.z);
    }

    /** Blocks per tick, also for things that never tell the game how fast they are. */
    private static Vec3 pace(Entity e) {
        if (e instanceof ShellEntity s) return s.flight();
        Vec3 m = e.getDeltaMovement(), d = e.position().subtract(e.xo, e.yo, e.zo);
        return d.lengthSqr() > m.lengthSqr() ? d : m;
    }

    /** Straight at it, for what stands under a bridge or too near for the climb. */
    private Vec3 straight(Vec3 at, Vec3 v) {
        if (tickCount < delay) return v; Vec3 t = prey != null && prey.isAlive() ? com.monolith.f35b.item.Seeker.middle(prey).add(pace(prey).scale(Math.min(10, at.distanceTo(prey.position()) / 5.2))) : spot; if (t == null) return v; if (prey != null) spot = t;
        V3 now = new V3(v.x, v.y, v.z).norm(), want = new V3(t.x - at.x, t.y - at.y, t.z - at.z); if (prey == null && want.dot(now) <= 0) return v; V3 d = now.add(want.norm().sub(now).clampLen(0.24)).norm().mul(Math.min(fast, v.length() + 0.45)); put(d); return new Vec3(d.x, d.y, d.z);
    }

    /** Up at a steep angle, along at height, and down almost vertically. */
    private Vec3 top(Vec3 at, Vec3 v) {
        if (tickCount < delay) return v;
        Vec3 t = prey != null && prey.isAlive() ? prey.position().add(0, prey.getBbHeight() * 0.35, 0).add(prey.getDeltaMovement().scale(Math.min(12, at.distanceTo(prey.position()) / 5.2))) : spot;
        if (prey != null) spot = t;
        double h = Math.hypot(t.x - at.x, t.z - at.z), up = at.y - t.y, far = vehicle == null ? h : Math.max(h, Math.hypot(t.x - vehicle.getX(), t.z - vehicle.getZ()));
        double peak = Math.max(9, Math.min(46, far * 0.42));
        if (h < Math.max(5, up * 0.62) || tickCount > 150) diving = true;
        V3 want = diving ? new V3(t.x - at.x, t.y - at.y, t.z - at.z) : new V3((t.x - at.x) / Math.max(h, 1e-3), Math.max(-0.4, Math.min(1.7, (peak - up) * 0.16)), (t.z - at.z) / Math.max(h, 1e-3));
        V3 now = new V3(v.x, v.y, v.z).norm();
        double speed = Math.min(fast, v.length() + 0.45);
        V3 dir = now.add(want.norm().sub(now).clampLen(diving ? 0.55 : 0.30)).norm().mul(speed);
        entityData.set(D[1], (float) dir.x); entityData.set(D[2], (float) dir.y); entityData.set(D[3], (float) dir.z);
        return new Vec3(dir.x, dir.y, dir.z);
    }

    private static boolean ticking(ServerLevel l, Vec3 at) { return l.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(at)); }
    /** Where it was let go. */
    private Vec3 born;
    /** Rockets, missiles, bombs and the shells of howitzers go where nobody is; whatever else a barrel sends goes as far as somebody can see. */
    private static boolean goes(int k) { return k == ROCKET || k == ATGM || k == THERMO || k == HE152 || k == JAVELIN || k == AGM || k == TORPEDO || homing(k) || strike(k) || bomb(k) || k == WARHEAD; }
    /**
     * Nothing moves where no player is near, and a shell is out of his land in six ticks. So it wakes the land it comes to, a good way ahead; and what has flown farther than its kind goes
     * is over, instead of hanging in the air until somebody comes by and it goes on at him.
     */
    private boolean onward(ServerLevel l, Vec3 at, Vec3 v) {
        if (born == null) born = at; double s = v.length(), far = Math.min(130, Math.max(24, s * 7)); boolean goes = goes(kind()); if (s < 1e-3) return true;
        for (double q = s; ; q = Math.min(far, q + 16)) { Vec3 p = at.add(v.scale(q / s)); if (!ticking(l, p) && (goes && born.distanceToSqr(p) > 1000 * 1000 || !Lap.wake(l, p, goes))) return q > s; if (q >= far) return true; }
    }

    /** Lead pursuit: flies at where the target will be, turning no harder than a missile can. */
    private Vec3 home(Vec3 at, Vec3 v) {
        if (kind() == SAM4 && tickCount < 16) return v;                      // out of the tube and straight up
        V3 now = new V3(v.x, v.y, v.z).norm(), to = null;
        if (prey != null && prey.isAlive()) {
            Vec3 c = prey.position().add(0, prey.getBbHeight() * 0.4, 0), m = pace(prey);
            double t = Math.min(30, c.distanceTo(at) / v.length());
            to = new V3(c.x + m.x * t - at.x, c.y + m.y * t - at.y, c.z + m.z * t - at.z).norm();
        } else if (gunner != null && gunner.isAlive() && gunner.getVehicle() == vehicle) {
            Vec3 o = gunner.getEyePosition(), l = gunner.getLookAngle(), off = at.subtract(o.add(l.scale(Math.max(0, at.subtract(o).dot(l)))));
            to = new V3(l.x, l.y, l.z).sub(new V3(off.x, off.y, off.z).mul(0.05).clampLen(0.5)).norm();
        }
        else if (spot != null) {                                             // gone for the flares, and then on into the blue
            if (at.distanceTo(spot) < 14) { spot = null; return v; }
            to = new V3(spot.x - at.x, spot.y - at.y, spot.z - at.z).norm();
        }
        if (to == null) return v;
        V3 dir = now.add(to.sub(now).clampLen(kind() == TAMIR ? tickCount < 2 ? 0.3 : 2 : kind() == SAM4 ? 0.34 : tickCount < 4 ? 0.06 : 0.22)).norm().mul(SPEED[kind()] / 20);
        entityData.set(D[1], (float) dir.x); entityData.set(D[2], (float) dir.y); entityData.set(D[3], (float) dir.z);
        return new Vec3(dir.x, dir.y, dir.z);
    }

    public record Hit(Vec3 at, Entity entity, int face) { }

    /** First thing on a segment: block, armour or a creature. Also used by the gunner's rangefinder. */
    public static Hit trace(Level level, Entity self, Vec3 from, Vec3 to, Entity ignore) {
        BlockHitResult b = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
        double len = from.distanceTo(to), best = b.getType() == HitResult.Type.MISS ? 2 : b.getLocation().distanceTo(from) / Math.max(len, 1e-6);
        Hit hit = best > 1 ? null : new Hit(b.getLocation(), null, 0);
        for (Entity e : level.getEntities(self, new AABB(from, to).inflate(8))) {
            if (e == ignore || e instanceof LunEntity || e instanceof ChargeEntity || !e.isAlive() || !e.isPickable() || e.getVehicle() instanceof MonolithVehicle && !Glass.open(e) || friendly(ignore, e) || skinned(e)) continue;
            int[] face = {0};
            double t = meet(e, from, to, face);
            if (t >= 0 && t < best) { best = t; hit = new Hit(from.lerp(to, t), e, face[0]); }
        }
        Matter.Hit m = Matter.ray(level, from, to, self, ignore, best);
        if (m != null) hit = new Hit(m.where(), m.h().self(), 0);
        double far = hit == null ? 1 : hit.at.distanceTo(from) / Math.max(len, 1e-6);
        Glass.Way w = Glass.first(level, from, to, e -> e != self && e != ignore && skinned(e) && e.isAlive() && !friendly(ignore, e), far, hit == null ? null : hit.entity);
        if (w != null && w.g().t() < far) { far = w.g().t(); hit = new Hit(from.lerp(to, far), w.f().h.self(), 0); }
        Wheels.Strike t = Wheels.first(level, from, to, e -> e != self && e != ignore && e.isAlive() && !friendly(ignore, e), far, null);
        if (t != null && t.t() < far) hit = new Hit(from.lerp(to, t.t()), t.f().h.self(), 1);
        return ShipEntity.trace(level, from, to, ignore, LunEntity.trace(level, from, to, ignore, hit));
    }

    /** Its real shape stops the round. Tanks have plates of their own for that, ships and the Lun are asked later. */
    static boolean skinned(Entity e) { return e instanceof Heavy h && !(e instanceof TankEntity || e instanceof ShipEntity || e instanceof LunEntity || e instanceof WreckEntity) && Matter.form(h) != null; }

    /** Where a segment meets an entity: fraction along it, or -1. The face matters for tanks only. */
    static double meet(Entity e, Vec3 from, Vec3 to, int[] face) {
        double t, len = from.distanceTo(to);
            if (e instanceof TankEntity k) {
                t = k.traceArmour(from, to, face); double u = Tracks.meet(k, from, to); if (u >= 0 && (t < 0 || u < t)) { t = u; face[0] = 1; }
                if (t < 0) { Matter.Hit m = Matter.ray(Matter.form(k), from, to); if (m != null) { t = m.t(); face[0] = k.side(from, to); } }        // past its plates, but not past what is seen of it: a high turret, a bridge on its back
            }
            else if (e instanceof HeliEntity k) t = k.traceHull(from, to);
            else if (e instanceof TruckEntity k) t = k.traceHull(from, to);
            else if (e instanceof RigEntity k) t = k.traceHull(from, to);
            else if (e instanceof AircraftEntity k) t = k.traceHull(from, to);
            else if (e instanceof PickupEntity k) t = k.traceHull(from, to);
            else if (e instanceof WreckEntity k) t = k.traceHull(from, to);
            else {
                AABB box = e.getBoundingBox().inflate(0.15);
                var c = box.clip(from, to);
                t = box.contains(from) ? 0 : c.isEmpty() ? -1 : c.get().distanceTo(from) / len;
            }
        return t;
    }

    /** A squad does not shoot itself or its own vehicle, nor the vehicle its squad. */
    static boolean friendly(Entity by, Entity e) {
        return by instanceof SoldierEntity s ? s.friend(e) : by instanceof TankEntity t ? t.friend(e) : by instanceof HeliEntity h && h.friend(e);
    }

    /** One of our vehicles takes the hit by its own rules. */
    private boolean hull(Hit h, int k) {
        if (h.entity instanceof TankEntity t) {
            double was = t.damage;
            t.shellHit(h.face, k);
            if (vehicle instanceof FleetTank f) t.damage = was + (t.damage - was) * f.punch(k);
        }
        else if (h.entity instanceof HeliEntity t) t.shellHit(k);
        else if (h.entity instanceof TruckEntity t) t.shellHit(k);
        else if (h.entity instanceof RigEntity t) t.shellHit(k);
        else if (h.entity instanceof PickupEntity t) t.shellHit(k);
        else if (h.entity instanceof LunEntity t) t.shellHit(k);
        else if (h.entity instanceof ShipEntity t) t.shellHit(k);
        else return false;
        return true;
    }

    /** Momentum a round leaves in what stops it, N s, by kind. */
    private static final double[] PUNCH = {12000, 9000, 9, 420, 1500, 5000, 0, 0, 0, 0, 1500, 900, 20000, 22000, 17000, 24000, 300, 2500, 900, 3000, 60000, 45, 9000, 0, 0, 0, 420, 0, 0, 40000, 9000, 60000};

    private void impact(ServerLevel sl, Hit h) {
        boolean gau = kind() == GAU;
        int k = kind() == JAVELIN || kind() == AGM ? ATGM : gau ? DART : kind() == SLUG ? AP152 : kind();
        Vec3 p = h.at.subtract(flight().normalize().scale(0.15));
        DamageSource src = sl.damageSources().explosion(vehicle, gunner);
        if (h.entity instanceof Heavy) Solid.punch(h.entity, h.at, flight(), gau ? 420 : PUNCH[k]);
        if (h.entity instanceof Heavy v && (k == MG || k == HMG || k == DART || k == CANNON)) {                      // a window: whoever sits behind it, or a crack in it
            boolean window = Glass.round(sl, v, this, gunner, h.at, flight(), src, k == MG ? 8 : k == HMG ? 42 : 300, k == MG ? 7 : k == HMG ? 15 : 28);
            if (window && (k == MG || k == HMG)) return;
        }
        if (h.entity instanceof TankEntity t) Tracks.round(sl, t, h.at, kind() == SLUG ? AP : gau ? GAU : k);
        if (kind() == SLUG) {                                 // 57 millimetres at Mach eight: goes through, the hole glows
            if (h.entity instanceof MonolithVehicle && !(h.entity instanceof AircraftEntity)) for (int i = 0; i < 4; i++) hull(h, DART);
            else if (h.entity instanceof net.minecraft.world.entity.LivingEntity) Blow.body(sl, h.entity, vehicle, gunner, AP152); else if (h.entity != null) { h.entity.invulnerableTime = 0; h.entity.hurtServer(sl, src, 90); }
            sl.sendParticles(Fx.EXPLOSION, true, true, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            sl.sendParticles(Fx.ELECTRIC_SPARK, true, true, p.x, p.y, p.z, 14, 0.2, 0.2, 0.2, 0.5);
            Blow.burst(sl, vehicle, gunner, p.x, p.y, p.z, 1.6f, random.nextInt(3) == 0 ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
            return;
        }
        if (k == HMG) {                                       // half an inch of steel: three rifle bullets on armour, a lot on a body, splinters off a wall
            if (h.entity instanceof MonolithVehicle && !(h.entity instanceof AircraftEntity)) for (int i = 0; i < 3; i++) hull(h, MG);
            else if (h.entity instanceof net.minecraft.world.entity.LivingEntity) Blow.body(sl, h.entity, vehicle, gunner, HMG); else if (h.entity != null) { h.entity.invulnerableTime = 0; h.entity.hurtServer(sl, src, 15); }
            sl.sendParticles(Fx.CRIT, p.x, p.y, p.z, 6, 0.06, 0.06, 0.06, 0.25);
            sl.sendParticles(Fx.SMOKE, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.02);
            return;
        }
        if (h.entity instanceof net.minecraft.world.entity.LivingEntity) Blow.body(sl, h.entity, vehicle, gunner, gau ? GAU : k); else if (!hull(h, k) && h.entity != null) h.entity.hurtServer(sl, src, new float[]{160, 110, 7, 16, 60, 200, 0, 0, 0, 0, 0, 24, 260, 200, 210, 400, 14, 0, 0, 0, 0, 15, 0, 0, 0, 0, 24, 0, 0, 0, 0, 0}[k]);
        if (k == MG) {
            sl.sendParticles(Fx.CRIT, p.x, p.y, p.z, 4, 0.05, 0.05, 0.05, 0.15);
            return;
        }
        if ((k == DART || k == CANNON) && (vehicle instanceof BradleyEntity || gau) && h.entity == null && random.nextInt(k == DART ? 5 : 3) == 0
                && sl.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING)) {     // a burst chews through masonry block by block
            var bp = net.minecraft.core.BlockPos.containing(h.at.add(flight().normalize().scale(0.1)));
            var s = sl.getBlockState(bp);
            if (!s.isAir() && s.getBlock().getExplosionResistance() < 7 && s.getDestroySpeed(sl, bp) >= 0 && !com.monolith.f35b.war.War.safe(sl, bp)) sl.destroyBlock(bp, false, vehicle);
        }
        if (gau) {                                            // thirty millimetres of depleted uranium and high explosive, seventy times a second
            sl.sendParticles(Fx.CRIT, true, true, p.x, p.y, p.z, 5, 0.1, 0.1, 0.1, 0.4);
            sl.sendParticles(Fx.LARGE_SMOKE, true, true, p.x, p.y, p.z, 2, 0.3, 0.2, 0.3, 0.03);
            if (random.nextInt(3) == 0) sl.sendParticles(Fx.EXPLOSION, true, true, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            for (Entity e : sl.getEntities(this, new AABB(p, p).inflate(2.2)))
                if (e instanceof net.minecraft.world.entity.LivingEntity && e != h.entity && !friendly(vehicle, e) && !(e.getVehicle() instanceof MonolithVehicle)) e.hurtServer(sl, Blow.shell(sl, vehicle, gunner), 14);
            return;
        }
        if (k == DART) {                                      // tungsten: sparks and a hole
            sl.sendParticles(Fx.CRIT, p.x, p.y, p.z, 8, 0.05, 0.05, 0.05, 0.3);
            sl.sendParticles(Fx.SMOKE, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.02);
            return;
        }
        if (k == CANNON || k == FLAK) {                                    // thirty millimetres: a flash and splinters, walls stay up
            sl.sendParticles(Fx.EXPLOSION, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            sl.sendParticles(Fx.SMOKE, p.x, p.y, p.z, 5, 0.2, 0.2, 0.2, 0.03);
            for (Entity e : sl.getEntities(this, new AABB(p, p).inflate(1.6)))
                if (e instanceof net.minecraft.world.entity.LivingEntity && e != h.entity && !friendly(vehicle, e) && !(e.getVehicle() instanceof MonolithVehicle)) e.hurtServer(sl, Blow.shell(sl, vehicle, gunner), 11);
            return;
        }
        if (k == HE152) {                                     // a six-inch shell: a blast of its own, a crater and a dent in every vehicle near by
            Strikes.shell152(sl, p, h.entity, vehicle, gunner, vehicle instanceof FleetTank f ? f.kind().caliber : 1);
            return;
        }
        if (k == HESH) { Strikes.shell152(sl, p, h.entity, vehicle, gunner, vehicle instanceof FleetTank ? 0.7 : 1.6); return; }
        sl.sendParticles(Fx.LARGE_SMOKE, p.x, p.y, p.z, k == AP || k == AP152 || k == AP128 ? 12 : 40, 0.6, 0.6, 0.6, 0.04);
        sl.sendParticles(Fx.FLAME, p.x, p.y, p.z, k == AP || k == AP152 || k == AP128 ? 16 : 30, 0.2, 0.2, 0.2, 0.18);
        Blow.burst(sl, vehicle, gunner, p.x, p.y, p.z, k == HE ? 4.2f : k == ATGM ? 3.4f : k == ROCKET ? 3f : k == AP152 || k == AP128 ? 2.4f : 1.6f, Level.ExplosionInteraction.TNT);
    }
}
