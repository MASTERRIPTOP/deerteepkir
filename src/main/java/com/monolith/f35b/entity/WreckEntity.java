package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Body;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rigid;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.monolith.f35b.Fx;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Base64;

/**
 * What is left of a vehicle: the burnt hull, or a piece that flew off it. A rigid body like everything else, so a turret comes down on its
 * roof, a wing flutters away and the hull can be rammed out of the road or dragged off on a rope.
 */
public class WreckEntity extends Entity implements Heavy {
    private static final EntityDataAccessor<String> KIND = data(), PART = data(), VIS = data(), GONE = data(), BOX = data();
    private static final EntityDataAccessor<Float> QX = number(), QY = number(), QZ = number(), QW = number(), HEAT = number();
    private static EntityDataAccessor<String> data() { return SynchedEntityData.defineId(WreckEntity.class, EntityDataSerializers.STRING); }
    private static EntityDataAccessor<Float> number() { return SynchedEntityData.defineId(WreckEntity.class, EntityDataSerializers.FLOAT); }

    public final Rigid body = new Rigid();
    private final Solid solid = new Solid(this);
    public Quat prevQ = Quat.ID;
    /** The hull is drawn by the renderer of the living vehicle, which wants to see one. Client only. */
    public Entity ghost;
    private Body.Shape shape = Body.Shape.of(500, new V3(300, 300, 300), 0, 1, -0.5, -0.3, -0.5, 0.5, 0.3, 0.5);
    private String boxed = "";
    private int life = 2400, burn = 700, asleep, hits, pops;
    private boolean falling, boomed;
    /** Whose it was, uuid and name, and who had it on a cable last. */
    public String[] left; public java.util.UUID hauler;

    public WreckEntity(EntityType<? extends WreckEntity> type, Level level) { super(type, level); noPhysics = true; }

    /** @param part empty for the hull  @param gone names of the parts that are no longer on the hull, separated by commas */
    /** What is falling to pieces just now. */
    static net.minecraft.world.entity.Entity source;
    static WreckEntity make(ServerLevel l, String kind, String part, float[] vis, String gone, Body.Shape s, V3 at, Quat q, V3 v, V3 w, float heat) {
        WreckEntity e = new WreckEntity(MonolithF35B.WRECK, l);
        if (source != null) { com.monolith.f35b.suit.Livery.copy(source, e); if (part.isEmpty()) e.left = com.monolith.f35b.war.Blame.keeper(source); }
        e.entityData.set(KIND, kind); e.entityData.set(PART, part); e.entityData.set(GONE, gone);
        ByteBuffer b = ByteBuffer.allocate(vis.length * 4);
        for (float f : vis) b.putFloat(f);
        e.entityData.set(VIS, Base64.getEncoder().encodeToString(b.array()));
        StringBuilder t = new StringBuilder(); t.append((float) s.mass());
        for (double[] x : s.boxes()) for (double d : x) t.append(' ').append((float) d);
        e.entityData.set(BOX, t.toString());
        e.entityData.set(HEAT, heat);
        e.shape = s;
        e.body.shape = s; e.body.q = q; e.body.vel = v; e.body.omega = w; e.body.pos = at;
        e.turn();
        e.setPos(at.x, at.y, at.z);
        if (!part.isEmpty()) { e.life = 500 + l.random.nextInt(200); e.burn = heat > 0 ? 160 : 0; }
        e.falling = part.isEmpty() && v.len() > 20;
        l.addFreshEntity(e);
        return e;
    }

    public String kind() { return entityData.get(KIND); }
    public String part() { return entityData.get(PART); }
    public String gone() { return entityData.get(GONE); }
    public float heat() { return entityData.get(HEAT); }
    public boolean hull() { return part().isEmpty(); }
    public float[] vis() {
        byte[] b = Base64.getDecoder().decode(entityData.get(VIS));
        float[] f = new float[b.length / 4];
        ByteBuffer.wrap(b).asFloatBuffer().get(f);
        return f;
    }

    // ------------------------------------------------------------------ Heavy
    @Override public Solid solid() { return solid; }
    @Override public Rigid rigid() { return body; }
    @Override public boolean own() { return false; }
    @Override public void harm(double share) { }
    @Override public void applyToEntity() {
        setPos(body.pos.x, body.pos.y, body.pos.z);
        setDeltaMovement(body.vel.x / 20, body.vel.y / 20, body.vel.z / 20);
    }
    @Override public Body.Shape hullShape() {
        String t = entityData.get(BOX);
        if (level().isClientSide() && !t.equals(boxed) && !t.isEmpty()) {
            boxed = t;
            String[] p = t.split(" ");
            double[] b = new double[p.length - 1];
            for (int i = 0; i < b.length; i++) b[i] = Float.parseFloat(p[i + 1]);
            double m = Float.parseFloat(p[0]);
            shape = Body.Shape.of(m, new V3(m, m, m), 0, 1, b);
            setBoundingBox(makeBoundingBox(position()));
        }
        return shape;
    }

    @Override protected AABB makeBoundingBox(Vec3 at) {
        if (shape == null) return super.makeBoundingBox(at);                            // still inside the constructor of Entity
        double[] b = shape.boxes()[0];
        double w = Math.max(0.3, Math.min(3, Math.max(b[3] - b[0], b[5] - b[2]) / 2 * 0.7)), h = Math.max(0.25, Math.min(1.6, (b[4] - b[1]) / 2));
        return new AABB(at.x - w, at.y - h, at.z - w, at.x + w, at.y + h, at.z + w);
    }
    @Override public InterpolationHandler getInterpolation() { return solid == null ? null : solid.glide; }

    // ================================================================== tick
    @Override
    public void tick() {
        prevQ = body.q;
        super.tick();
        if (level().isClientSide()) {
            solid.tick();
            body.q = new Quat(entityData.get(QX), entityData.get(QY), entityData.get(QZ), entityData.get(QW)).normalize();
            solid.look();
            if (tickCount == 1) prevQ = body.q;
            smoke();
            return;
        }
        ServerLevel l = (ServerLevel) level();
        solid.tick();
        boolean quiet = body.vel.lenSq() < 1e-3 && body.omega.lenSq() < 1e-3;
        asleep = quiet ? asleep + 1 : 0;
        if (asleep < 20 || tickCount % 20 == 0 || solid.roped()) simulate();
        turn();
        if (burn > 0) burn--;
        if (body.wet > 0.6) burn = Math.min(burn, 10);
        entityData.set(HEAT, burn <= 0 ? 0f : Math.min(entityData.get(HEAT), burn > 100 ? 1f : burn / 100f));
        if (hull()) cook(l);
        if (solid.roped()) life = Math.max(life, 6000);                    // once it has been worth a cable it waits for the workshop
        if (--life <= 0) {
            l.sendParticles(Fx.POOF, getX(), getY(), getZ(), hull() ? 40 : 8, shape.boxes()[0][3], 0.4, Math.min(4, shape.boxes()[0][5]), 0.03);
            discard();
        }
    }

    // ------------------------------------------------------------------ back on its feet
    private int mended;
    /** A second of work by the repair complex. When it is finished the machine stands there again, battered but running, and belongs to whoever climbs in. */
    boolean mend(ServerLevel l, Entity by) {
        if (!hull() || heat() > 0.05f && burn > 40) { burn = Math.max(0, burn - 40); return heat() > 0.05f; }                   // the fire goes out first
        life = Math.max(life, 1200);
        int need = (int) Math.max(14, Math.min(60, shape.mass() / 1000));
        if (++mended % 5 == 0) for (var p : l.players()) if (p.distanceToSqr(this) < 900) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.monolith_f35b.restoring", Math.min(99, mended * 100 / need)), true);
        if (mended < need) return true;
        EntityType<?> type = EntityType.byString(MonolithF35B.MODID + ":" + kind()).orElse(null);
        Entity e = type == null ? null : type.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if (!(e instanceof Heavy h)) return false;
        double rise = Breakup.cg(e, kind()), y = groundAt(getX(), getZ());
        Rigid r = h.rigid();
        r.pos = new V3(getX(), Math.max(y, getY() - 1.5) + rise + 0.15, getZ());
        r.q = Quat.fromYawPitchRoll(body.q.mcYaw(), 0, 0); r.vel = V3.ZERO; r.omega = V3.ZERO;
        e.setPos(r.pos.x, r.pos.y, r.pos.z);
        h.applyToEntity();
        h.harm(0.4);
        discard();
        l.addFreshEntity(e);
        com.monolith.f35b.war.Trophies.raised(l, e, left, hauler);
        for (WreckEntity w : l.getEntitiesOfClass(WreckEntity.class, getBoundingBox().inflate(30), w -> !w.hull() && w.kind().equals(kind()))) w.discard();     // its pieces are back in place
        l.playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 1f, 0.8f);
        l.sendParticles(Fx.END_ROD, getX(), getY() + 1.5, getZ(), 40, 2, 1, 2, 0.1);
        return true;
    }

    private void turn() { Quat q = body.q; entityData.set(QX, (float) q.x); entityData.set(QY, (float) q.y); entityData.set(QZ, (float) q.z); entityData.set(QW, (float) q.w); }

    private final double[] heights = new double[1024];
    private final boolean[] seen = new boolean[1024];
    private double groundAt(double x, double z) {
        int k = ((int) Math.floor(x) & 31) | ((int) Math.floor(z) & 31) << 5;
        if (!seen[k]) { heights[k] = surface(x, z); seen[k] = true; }
        return heights[k];
    }
    private double surface(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), from = (int) Math.floor(getY() + 0.9);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = from; y >= from - 14; y--) {
            BlockState s = level().getBlockState(p.set(bx, y, bz));
            if (s.isAir() || s.is(net.minecraft.tags.BlockTags.LEAVES)) continue;
            var c = s.getCollisionShape(level(), p);
            if (!c.isEmpty()) return y + c.max(Direction.Axis.Y);
        }
        return from - 15;
    }

    private void simulate() {
        ServerLevel l = (ServerLevel) level();
        body.pos = new V3(getX(), getY(), getZ());
        Arrays.fill(seen, false);
        solid.begin(this::groundAt);
        double v = body.vel.len();
        for (int i = 0; i < 4; i++) { body.fall(0.0125); solid.step(0.0125, i); }
        if (!body.finite() || getY() < l.getMinY() - 40) { discard(); return; }
        // ploughs up the ground instead of skating over it
        if (body.vel.len() > 3 && getY() + shape.boxes()[0][1] * 1.4 < groundAt(getX(), getZ()) + 0.4) body.put(body.pos, new V3(body.vel.x * 0.93, body.vel.y, body.vel.z * 0.93), body.omega.mul(0.96));
        applyToEntity();
        double k = solid.knock;
        if (k > 2.5) {
            float big = (float) Math.min(1.4, 0.25 + shape.mass() / 9000);
            l.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_TANK_HIT, SoundSource.NEUTRAL, (float) Math.min(1, k / 9) * big, 1.35f - 0.5f * Math.min(1, big));
            BlockState s = l.getBlockState(BlockPos.containing(getX(), groundAt(getX(), getZ()) - 0.1, getZ()));
            if (!s.isAir()) l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(Fx.BLOCK, s), getX(), getY() - 0.3, getZ(), (int) Math.min(80, 6 + shape.mass() / 150), 0.9, 0.2, 0.9, 0.15);
        }
        if (falling && k > 9 && !boomed) { boomed = true; l.explode(this, getX(), getY(), getZ(), 3.5f, Level.ExplosionInteraction.TNT); }
        // ten tons coming down on somebody's head
        if (v > 5 && shape.mass() > 60) for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.2), e -> !(e.getVehicle() instanceof Heavy)))
            e.hurtServer(l, l.damageSources().fallingBlock(this), (float) Math.min(60, v * Math.min(4, shape.mass() / 120)));
    }

    /** Water from a fire engine. */
    void douse() { burn = Math.min(burn, 10); }

    /** Rounds going off in the fire. */
    private void cook(ServerLevel l) {
        if (tickCount % 10 == 0 && heat() > 0.2f) for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.5), e -> !(e.getVehicle() instanceof Heavy))) e.igniteForSeconds(3);
        if (tickCount < 25 || tickCount > 260 || heat() < 0.3f || random.nextInt(9) != 0) return;
        double x = getX() + random.nextGaussian(), y = getY() + 0.6, z = getZ() + random.nextGaussian();
        l.sendParticles(Fx.FLAME, true, true, x, y, z, 10, 0.15, 0.3, 0.15, 0.16);
        l.sendParticles(Fx.FIREWORK, true, true, x, y + 0.5, z, 5, 0.1, 0.2, 0.1, 0.22);
        l.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, 1.6f, 0.6f + random.nextFloat() * 0.7f);
        if (++pops == 6 && shape.mass() > 9000) l.explode(this, getX(), getY() + 0.5, getZ(), 2.4f, Level.ExplosionInteraction.NONE);
    }

    private void smoke() {
        float heat = heat();
        if (heat <= 0) return;
        double[] b = hullShape().boxes()[0];
        V3 p = body.pos;
        boolean fast = body.vel.len() > 6;
        int n = hull() ? 3 : 1;
        for (int i = 0; i < n; i++) {
            if (random.nextFloat() > heat) continue;
            V3 w = p.add(body.q.rot(new V3(b[0] + (b[3] - b[0]) * random.nextDouble(), b[1] + (b[4] - b[1]) * (0.5 + 0.5 * random.nextDouble()), b[2] + (b[5] - b[2]) * random.nextDouble())));
            level().addParticle(Fx.FLAME, true, true, w.x, w.y, w.z, 0, 0.03 + 0.04 * random.nextDouble(), 0);
            if (hull() || fast) level().addParticle(Fx.LARGE_SMOKE, true, true, w.x, w.y + 0.3, w.z, 0, 0.05, 0);
        }
        if (hull() && tickCount % (fast ? 1 : 3) == 0 || fast && tickCount % 2 == 0)
            level().addParticle(hull() ? Fx.CAMPFIRE_SIGNAL_SMOKE : Fx.CAMPFIRE_COSY_SMOKE, true, true, p.x + random.nextGaussian() * 0.4, p.y + 0.8, p.z + random.nextGaussian() * 0.4, 0, fast ? 0.01 : 0.09, 0);
        if (hull() && tickCount % 28 == 0) level().playLocalSound(p.x, p.y, p.z, SoundEvents.FIRE_AMBIENT, SoundSource.NEUTRAL, 1.6f, 0.7f + random.nextFloat() * 0.3f, false);
    }

    /** Where a shell from a to b meets it, 0..1, or -1: a dead tank is cover. */
    public double traceHull(Vec3 a, Vec3 b) {
        V3 p = body.q.inv(new V3(a.x - getX(), a.y - getY(), a.z - getZ())), q = body.q.inv(new V3(b.x - getX(), b.y - getY(), b.z - getZ()));
        double best = -1;
        for (double[] x : shape.boxes()) {
            AABB box = new AABB(x[0], x[1], x[2], x[3], x[4], x[5]);
            Vec3 f = new Vec3(p.x, p.y, p.z), t = new Vec3(q.x, q.y, q.z);
            double d;
            if (box.contains(f)) d = 0; else { var h = box.clip(f, t); if (h.isEmpty()) continue; d = h.get().distanceTo(f) / Math.max(1e-6, f.distanceTo(t)); }
            if (best < 0 || d < best) best = d;
        }
        return best;
    }

    // ------------------------------------------------------------------ the rest
    @Override public boolean isPickable() { return !isRemoved() && (hull() || shape.mass() > 1500); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { double r = hull() ? 320 : 200; return d < r * r; }

    /** Bare hands take it apart for scrap. */
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) {
        if (!(s.getDirectEntity() instanceof Player p)) return false;
        hits += p.hasInfiniteMaterials() ? 9 : 1;
        l.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_TANK_HIT, SoundSource.NEUTRAL, 0.35f, 1.5f);
        if (hits > (hull() ? 7 : 3)) { spawnAtLocation(l, new ItemStack(Items.IRON_INGOT, hull() ? 5 : 2)); discard(); }
        return true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, ""); b.define(PART, ""); b.define(VIS, ""); b.define(GONE, ""); b.define(BOX, "");
        b.define(QX, 0f); b.define(QY, 0f); b.define(QZ, 0f); b.define(QW, 1f); b.define(HEAT, 0f);
    }
    @Override protected void readAdditionalSaveData(ValueInput n) { }
    @Override protected void addAdditionalSaveData(ValueOutput o) { }
}
