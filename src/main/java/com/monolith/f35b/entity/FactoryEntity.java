package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import com.monolith.f35b.Fx;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** The assembly shop: two welding robots build whatever was ordered on the turntable, from what lies in the pockets of the customer and in the chests around. */
public class FactoryEntity extends Entity {
    public static final int POLL = 0, BUILD = 1, CANCEL = 2, QUEUE = 6;
    public static final double REACH = 5;
    public static Consumer<FactoryEntity> clientOpen;

    static final EntityDataAccessor<String> WORK = SynchedEntityData.defineId(FactoryEntity.class, EntityDataSerializers.STRING);
    static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(FactoryEntity.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> TOTAL = SynchedEntityData.defineId(FactoryEntity.class, EntityDataSerializers.INT);
    /** The server's word on whether this shop still builds the machines that drive; they belong to the assembly line. */
    static final EntityDataAccessor<Boolean> DRIVES = SynchedEntityData.defineId(FactoryEntity.class, EntityDataSerializers.BOOLEAN);

    /** An order: what, how many, for whom, and what was paid for it. */
    static final class Job { String id = ""; int times = 1, left, total; UUID owner; final Map<Item, Integer> paid = new LinkedHashMap<>();
        /** What the assembly line still waits for before it can weld on. */
        final Map<Item, Integer> owed = new LinkedHashMap<>();
        /** Somebody else's order is his own business. */
        boolean may(Player p) { return owner == null || owner.equals(p.getUUID()) || p.hasInfiniteMaterials(); } }
    final List<Job> jobs = new ArrayList<>();
    private float wear;

    // what the client shows
    public float done, prevDone, busy, prevBusy, clock, prevClock;
    public String shown = "";
    private int since;

    public FactoryEntity(EntityType<? extends FactoryEntity> type, Level level) { super(type, level); blocksBuilding = true; }

    @Override protected AABB makeBoundingBox(Vec3 p) { return box(p, getYRot()); }
    public static AABB box(Vec3 p, float yaw) {
        boolean side = Math.floorMod(Math.round(yaw / 90f), 2) == 1;
        double w = side ? 1.7 : 2.3, d = side ? 2.3 : 1.7;
        return new AABB(p.x - w, p.y, p.z - d, p.x + w, p.y + 2.85, p.z + d);
    }
    @Override public void setYRot(float y) { super.setYRot(y); setBoundingBox(makeBoundingBox(position())); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity by) { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }

    /** From the frame of the model (the operator stands at +z) into the world. */
    public Vec3 out(double x, double y, double z) { double a = -Math.toRadians(getYRot()), c = Math.cos(a), s = Math.sin(a); return new Vec3(getX() + x * c + z * s, getY() + y, getZ() - x * s + z * c); }

    /** What is built here. The machines that drive are the assembly line's, unless the server says that the shop may go on building them. */
    public boolean makes(Workshop.Recipe r) { return !LineEntity.GROUND.contains(r.tab()) || (level().isClientSide() ? entityData.get(DRIVES) : LineEntity.shopGround); }
    /** Whether an order is taken before the material is there. */
    public boolean credit() { return false; }
    /** How long one of them takes, in ticks. */
    public int ticks(Workshop.Recipe r, boolean free) { return free ? 60 : Math.max(20, r.seconds() * 20); }
    /** Whether the arms are at it right now. */
    boolean toils() { return true; }
    /** What goes back into the pocket when it is taken down. */
    Item kit() { return MonolithF35B.FACTORY_ITEM; }

    // -------------------------------------------------------------- the customer
    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (p.isSecondaryUseActive()) { if (hand == InteractionHand.MAIN_HAND && level() instanceof ServerLevel sl) pack(sl, p); return InteractionResult.SUCCESS; }
        if (level().isClientSide() && clientOpen != null) clientOpen.accept(this);
        return InteractionResult.SUCCESS;
    }

    /** Taken down: the shop and everything that was paid for go back to the player. */
    void pack(ServerLevel sl, Player p) {
        for (Job j : jobs) if (!j.may(p)) { p.displayClientMessage(Component.translatable("gui.monolith_f35b.factory.taken"), true); return; }
        for (Job j : jobs) refund(sl, p, j.paid);
        jobs.clear();
        discard();
        if (!p.hasInfiniteMaterials()) hand(sl, p, new ItemStack(kit()));
        sl.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5f, 0.8f);
    }

    void refund(ServerLevel sl, Player p, Map<Item, Integer> what) {
        what.forEach((item, n) -> { for (int k = n; k > 0; ) { int m = Math.min(k, new ItemStack(item).getMaxStackSize()); hand(sl, p, new ItemStack(item, m)); k -= m; } });
    }

    /** Into the pockets, or on the conveyor if there is nobody near or no room. What lies there does not vanish. */
    void hand(ServerLevel sl, Player p, ItemStack s) {
        if (p != null && p.isAlive() && p.level() == sl && p.distanceToSqr(this) < 24 * 24 && p.getInventory().add(s) && s.isEmpty()) return;
        if (s.isEmpty()) return;
        Vec3 v = out(-1.35, 0.6, 2.1);
        ItemEntity e = new ItemEntity(sl, v.x, v.y, v.z, s);
        e.setDeltaMovement(Vec3.ZERO);
        e.setUnlimitedLifetime();
        sl.addFreshEntity(e);
    }

    /** The pockets first, then the chests, barrels and hoppers within reach. A chest that nobody has opened yet keeps its secret. */
    List<Container> stores(ServerPlayer p) {
        List<Container> l = new ArrayList<>();
        if (p != null) l.add(p.getInventory());
        AABB b = getBoundingBox().inflate(REACH);
        for (int x = (int) Math.floor(b.minX) >> 4; x <= (int) Math.floor(b.maxX) >> 4; x++) for (int z = (int) Math.floor(b.minZ) >> 4; z <= (int) Math.floor(b.maxZ) >> 4; z++) {
            if (!level().hasChunk(x, z)) continue;
            for (var e : level().getChunk(x, z).getBlockEntities().entrySet()) {
                BlockPos at = e.getKey();
                if (e.getValue() instanceof RandomizableContainerBlockEntity c && c.getLootTable() == null && !c.isLocked() && b.contains(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5)) l.add(c);
            }
        }
        return l;
    }

    /** An order from the screen. */
    public static void ask(ServerPlayer p, int entity, int what, String id, int n) {
        if (!(p.level() instanceof ServerLevel sl) || !(sl.getEntity(entity) instanceof FactoryEntity f) || f.isRemoved() || !f.getBoundingBox().inflate(9).contains(p.position())) return;
        List<Container> from = f.stores(p);
        if (what == BUILD) f.order(p, id, Math.max(1, Math.min(16, n)), from);
        if (what == CANCEL && n >= 0 && n < f.jobs.size() && f.jobs.get(n).id.equals(id) && f.jobs.get(n).may(p)) { f.refund(sl, p, f.jobs.remove(n).paid); f.show(); }
        f.picture(p, from);
    }

    void order(ServerPlayer p, String id, int times, List<Container> from) {
        Workshop.Recipe r = Workshop.ALL.get(id);
        if (r == null || !makes(r) || jobs.size() >= QUEUE) return;
        Job j = new Job();
        boolean free = p.hasInfiniteMaterials();
        if (!free) {
            Workshop.Plan plan = Workshop.plan(Workshop.count(from), r, times);
            if (!plan.ok()) return;
            Workshop.take(from, plan.take());
            refund((ServerLevel) level(), p, plan.change());
            j.paid.putAll(plan.paid());
        }
        j.id = id; j.times = times; j.owner = p.getUUID();
        j.total = j.left = ticks(r, free) * (free ? 1 : times);
        jobs.add(j);
        show();
        level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6f, 0.7f);
    }

    void picture(ServerPlayer p, List<Container> from) {
        Map<Item, Integer> have = Workshop.count(from);
        int[] ids = new int[have.size()], n = new int[ids.length];
        int i = 0;
        for (var e : have.entrySet()) { ids[i] = BuiltInRegistries.ITEM.getId(e.getKey()); n[i++] = e.getValue(); }
        List<ModNetwork.FactoryJob> l = new ArrayList<>();
        for (Job j : jobs) l.add(new ModNetwork.FactoryJob(j.id, j.times, j.left, j.total));
        ServerPlayNetworking.send(p, new ModNetwork.FactoryPicture(getId(), ids, n, l));
    }

    // --------------------------------------------------------------------- work
    void show() {
        Job j = jobs.isEmpty() ? null : jobs.get(0);
        entityData.set(WORK, j == null ? "" : j.id);
        entityData.set(TOTAL, j == null ? 0 : j.total);
        entityData.set(LEFT, j == null ? 0 : j.left);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel sl) work(sl); else look();
    }

    void work(ServerLevel sl) {
        if (tickCount % 100 == 1) entityData.set(DRIVES, LineEntity.shopGround);
        if (jobs.isEmpty()) return;
        Job j = jobs.get(0);
        if (--j.left > 0) { if (j.left % Math.max(1, Math.min(10, j.total / 60)) == 0) entityData.set(LEFT, j.left); return; }
        jobs.remove(0);
        Workshop.Recipe r = Workshop.ALL.get(j.id);
        ServerPlayer p = j.owner == null ? null : sl.getServer().getPlayerList().getPlayer(j.owner);
        if (r != null) {
            for (int k = r.count() * j.times; k > 0; ) { int m = Math.min(k, new ItemStack(r.item()).getMaxStackSize()); hand(sl, p, new ItemStack(r.item(), m)); k -= m; }
            if (p != null) p.displayClientMessage(Component.translatable("gui.monolith_f35b.factory.done", new ItemStack(r.item()).getHoverName()), true);
        }
        sl.playSound(null, getX(), getY() + 1, getZ(), MonolithF35B.SND_FACTORY_DONE, SoundSource.BLOCKS, 1f, 1f);
        show();
    }

    /** Client: how far the work has gone, where the arms are, the sparks and the noise. */
    void look() {
        prevDone = done; prevBusy = busy; prevClock = clock;
        String now = entityData.get(WORK);
        int total = entityData.get(TOTAL), left = entityData.get(LEFT);
        boolean on = !now.isEmpty() && total > 0;
        if (on && !now.equals(shown)) { shown = now; done = prevDone = 0; }
        if (on) {
            float real = 1 - left / (float) total;
            if (real < done - 0.3f) done = prevDone = 0;                                       // the next one of the same kind
            done = Math.min(1, Math.max(done + 1f / total * (real > done + 0.02f ? 3 : real < done - 0.02f ? 0 : 1), done));
            if (real > done + 0.25f) done = prevDone = real;                                   // came into sight in the middle of the work
        } else if (busy < 0.02f) { shown = ""; done = prevDone = 0; }
        busy += ((on && toils() ? 1 : 0) - busy) * 0.12f;
        clock += 0.05f * (0.15f + 0.85f * busy);
        if (!on || busy < 0.5f) { since = 0; return; }
        if (since++ % 38 == 0) level().playLocalSound(getX(), getY() + 1, getZ(), MonolithF35B.SND_FACTORY, SoundSource.BLOCKS, 0.7f, 0.94f + random.nextFloat() * 0.12f, false);
        sparks();
    }
    /** Where the torches burn. */
    void sparks() {
        for (int d = 0; d < 2; d++) {
            if ((int) (clock * 1.3f + d * 1.7f) % 3 == 0) continue;                             // moves over, the torch is off
            float[] t = tip(d, clock, top());
            Vec3 v = out(t[0], t[1], t[2]);
            for (int i = 0; i < 2; i++) level().addParticle(Fx.ELECTRIC_SPARK, v.x, v.y, v.z, random.nextGaussian() * 0.12, 0.05 + random.nextFloat() * 0.12, random.nextGaussian() * 0.12);
            if (random.nextInt(24) == 0) level().addParticle(Fx.WHITE_SMOKE, v.x, v.y, v.z, 0, 0.02, 0);
        }
    }
    /** The renderer knows how tall the thing on the table stands; the torches follow the edge of what is ready. */
    public float height = 1;
    private float top() { return 0.32f + height * done; }

    /** Where a torch points while it works, in the frame of the model. */
    public static float[] tip(int d, float clock, float top) {
        float s = d == 0 ? -1 : 1;
        return new float[]{s * (0.52f + 0.20f * (float) Math.sin(clock * 1.9f + d * 2)), Math.max(0.36f, Math.min(1.75f, top)), 0.42f * (float) Math.sin(clock * 1.13f + d * 1.3f) - 0.05f};
    }

    // -------------------------------------------------------------------- damage
    @Override
    public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (source.getDirectEntity() instanceof Player p) {
            if (p.hasInfiniteMaterials()) discard(); else p.displayClientMessage(Component.translatable("gui.monolith_f35b.factory.hint"), true);
            return false;
        }
        if (amount < 6 || (wear += amount) < 120) return false;
        for (Job j : jobs) refund(sl, null, j.paid);
        jobs.clear();
        discard();
        sl.sendParticles(Fx.LARGE_SMOKE, getX(), getY() + 1.4, getZ(), 60, 1.6, 0.9, 1.2, 0.03);
        sl.sendParticles(Fx.ELECTRIC_SPARK, getX(), getY() + 1.4, getZ(), 80, 1.6, 0.9, 1.2, 0.4);
        return true;
    }

    // ---------------------------------------------------------------------- save
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(WORK, ""); b.define(LEFT, 0); b.define(TOTAL, 0); b.define(DRIVES, false); }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        o.putFloat("wear", wear);
        o.putInt("jobs", jobs.size());
        for (int i = 0; i < jobs.size(); i++) {
            Job j = jobs.get(i);
            StringBuilder b = new StringBuilder(j.id + " " + j.times + " " + j.left + " " + j.total + " " + (j.owner == null ? "-" : j.owner));
            j.paid.forEach((item, n) -> b.append(' ').append(BuiltInRegistries.ITEM.getKey(item)).append('=').append(n));
            o.putString("job" + i, b.toString());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        wear = n.getFloatOr("wear", 0);
        jobs.clear();
        for (int i = 0, k = Math.min(QUEUE, n.getIntOr("jobs", 0)); i < k; i++) try {
            String[] w = n.getStringOr("job" + i, "").split(" ");
            if (w.length < 5) continue;
            Job j = new Job();
            j.id = w[0]; j.times = Integer.parseInt(w[1]); j.left = Integer.parseInt(w[2]); j.total = Math.max(1, Integer.parseInt(w[3])); j.owner = w[4].equals("-") ? null : UUID.fromString(w[4]);
            for (int q = 5; q < w.length; q++) { int e = w[q].indexOf('='); int c = Integer.parseInt(w[q].substring(e + 1)); BuiltInRegistries.ITEM.getOptional(Identifier.parse(w[q].substring(0, e))).ifPresent(item -> j.paid.put(item, c)); }
            jobs.add(j);
        } catch (RuntimeException ignored) { }
        show();
        setYRot(getYRot());
    }
}
