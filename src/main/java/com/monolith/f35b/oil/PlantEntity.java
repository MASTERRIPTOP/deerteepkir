package com.monolith.f35b.oil;

import com.monolith.f35b.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** The pump that nods over the well, or the refinery that makes three fuels of the oil; which one, its type says. */
public class PlantEntity extends Entity {
    /** How far to the sides the well drinks, how much fits, how far the pipe from a pump to a refinery reaches. */
    public static final int REACH = 12, ROOM = 64, PIPE = 48;
    /** What the screen can ask for: fill a canister (1..3), pour the oil in, fill up the vehicles around. */
    public static final int POUR = 4, ROUND = 5;
    public static Consumer<PlantEntity> clientOpen;

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer>[] STOCK = new EntityDataAccessor[]{SynchedEntityData.defineId(PlantEntity.class, EntityDataSerializers.INT), SynchedEntityData.defineId(PlantEntity.class, EntityDataSerializers.INT),
            SynchedEntityData.defineId(PlantEntity.class, EntityDataSerializers.INT), SynchedEntityData.defineId(PlantEntity.class, EntityDataSerializers.INT)};
    /** Oil blocks under the pump; whether anything is moving. */
    private static final EntityDataAccessor<Integer> RICH = SynchedEntityData.defineId(PlantEntity.class, EntityDataSerializers.INT), WORK = SynchedEntityData.defineId(PlantEntity.class, EntityDataSerializers.INT);

    private double flow;
    private float wear;
    private int looked = -9999;
    // the client's own clock
    public float clock, clockOld, busy;

    public PlantEntity(EntityType<? extends PlantEntity> type, Level level) { super(type, level); blocksBuilding = true; }
    public boolean refinery() { return getType() == Oil.REFINERY; }

    @Override protected AABB makeBoundingBox(Vec3 p) { return box(refinery(), p, getYRot()); }
    public static AABB box(boolean refinery, Vec3 p, float yaw) {
        boolean side = Math.floorMod(Math.round(yaw / 90f), 2) == 1;
        double w = refinery ? 2.7 : 0.95, d = refinery ? 1.75 : 2.6, h = refinery ? 4.6 : 3.6;
        return side ? new AABB(p.x - d, p.y, p.z - w, p.x + d, p.y + h, p.z + w) : new AABB(p.x - w, p.y, p.z - d, p.x + w, p.y + h, p.z + d);
    }
    @Override public void setYRot(float y) { super.setYRot(y); setBoundingBox(makeBoundingBox(position())); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity by) { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    public Vec3 out(double x, double y, double z) { double a = -Math.toRadians(getYRot()), c = Math.cos(a), s = Math.sin(a); return new Vec3(getX() + x * c + z * s, getY() + y, getZ() - x * s + z * c); }

    /** 0 is the crude oil, the rest are the kinds of {@link Fuel}. */
    public int stock(int i) { return entityData.get(STOCK[i]); }
    public void stock(int i, int n) { entityData.set(STOCK[i], Math.max(0, Math.min(ROOM, n))); }
    public int rich() { return entityData.get(RICH); }
    public boolean working() { return entityData.get(WORK) > 0; }
    /** Seconds for one canister of oil. */
    public int pace() { int n = rich(); return n == 0 ? 300 : Math.max(20, 80 - n / 2); }

    public Component state() {
        if (rich() == 0) return Component.translatable("hud.monolith_f35b.pump_dry", stock(0), ROOM, pace());
        return Component.translatable("hud.monolith_f35b.pump_state", stock(0), ROOM, rich(), pace());
    }

    // -------------------------------------------------------------- the customer
    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        boolean empty = s.is(Oil.can(Fuel.NONE)), oil = s.is(Oil.of("can_oil"));
        if (p.isSecondaryUseActive()) { if (hand == InteractionHand.MAIN_HAND && level() instanceof ServerLevel sl) pack(sl, p); return InteractionResult.SUCCESS; }
        if (refinery()) {
            if (oil) {
                if (level() instanceof ServerLevel sl) { if (stock(0) < ROOM) { stock(0, stock(0) + 1); swap(p, s, new ItemStack(Oil.can(Fuel.NONE))); splash(sl, false); } else p.displayClientMessage(Component.translatable("hud.monolith_f35b.refinery_full"), true); }
                return InteractionResult.SUCCESS;
            }
            if (level().isClientSide() && clientOpen != null) clientOpen.accept(this);
            return InteractionResult.SUCCESS;
        }
        if (level() instanceof ServerLevel sl) {
            if (empty && stock(0) > 0) { stock(0, stock(0) - 1); if (p instanceof net.minecraft.server.level.ServerPlayer q) com.monolith.f35b.war.Side.oil(q); swap(p, s, new ItemStack(Oil.of("can_oil"))); splash(sl, true); }
            p.displayClientMessage(state(), true);
        }
        return InteractionResult.SUCCESS;
    }
    private static void swap(Player p, ItemStack hand, ItemStack get) { if (p.hasInfiniteMaterials()) return; hand.shrink(1); Oil.give(p, get); }
    private void splash(ServerLevel sl, boolean up) { sl.playSound(null, getX(), getY() + 1, getZ(), up ? SoundEvents.BUCKET_FILL : SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1f, 0.7f); }

    /** From the screen of the refinery. */
    public void ask(Player p, int what) {
        if (!(level() instanceof ServerLevel sl) || !refinery() || isRemoved() || !getBoundingBox().inflate(8).contains(p.position())) return;
        if (what >= 1 && what <= 3) {
            if (stock(what) <= 0) return;
            if (!p.hasInfiniteMaterials()) {
                int at = p.getInventory().findSlotMatchingItem(new ItemStack(Oil.can(Fuel.NONE)));
                if (at < 0) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.refinery_cans"), true); return; }
                p.getInventory().getItem(at).shrink(1);
            }
            stock(what, stock(what) - 1);
            Oil.give(p, new ItemStack(Oil.can(what)));
            splash(sl, true);
        } else if (what == POUR) {
            int n = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                while (s.is(Oil.of("can_oil")) && !s.isEmpty() && stock(0) < ROOM) { s.shrink(1); stock(0, stock(0) + 1); n++; }
            }
            if (n > 0) { while (n > 0) { int k = Math.min(16, n); Oil.give(p, new ItemStack(Oil.can(Fuel.NONE), k)); n -= k; } splash(sl, false); }
        } else if (what == ROUND) {
            int all = 0;
            for (int k = 1; k <= 3; k++) { int n = Fuel.round(sl, this, 26, k, stock(k)); stock(k, stock(k) - n); all += n; }
            p.displayClientMessage(Component.translatable("hud.monolith_f35b.refinery_round", all), true);
            if (all > 0) splash(sl, false);
        }
    }

    private void pack(ServerLevel sl, Player p) {
        discard();
        if (!p.hasInfiniteMaterials()) Oil.give(p, new ItemStack(Oil.of(refinery() ? "refinery" : "pumpjack")));
        sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5f, 0.8f);
    }

    // --------------------------------------------------------------------- work
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) { look(); return; }
        if (refinery()) {
            boolean run = stock(0) >= 3 && (stock(1) < ROOM || stock(2) < ROOM || stock(3) < ROOM);
            entityData.set(WORK, run ? 1 : 0);
            if (run && (flow += 1 / 100.0) >= 1) { flow = 0; stock(0, stock(0) - 3); for (int k = 1; k <= 3; k++) stock(k, stock(k) + 1); }       // three cans of oil are one of each
            return;
        }
        if (tickCount - looked > 1200) { looked = tickCount; entityData.set(RICH, Oil.seek(sl, blockPosition(), Oil.ROCK, 1, REACH).below()); }
        entityData.set(WORK, stock(0) < ROOM ? 1 : 0);
        if (stock(0) < ROOM && (flow += 1 / (20.0 * pace())) >= 1) { flow = 0; stock(0, stock(0) + 1); }
        if (tickCount % 40 == 0 && stock(0) > 0) for (PlantEntity r : sl.getEntitiesOfClass(PlantEntity.class, getBoundingBox().inflate(PIPE), q -> q.refinery() && q.stock(0) < ROOM)) {
            int n = Math.min(stock(0), ROOM - r.stock(0));                    // the pipe
            stock(0, stock(0) - n); r.stock(0, r.stock(0) + n);
            break;
        }
    }

    private void look() {
        clockOld = clock;
        busy += ((working() ? 1 : 0) - busy) * 0.05f;
        float was = clock;
        clock += refinery() ? 0.05f * busy : 0.085f * busy;
        if (busy < 0.3f) return;
        if (refinery()) {
            if (tickCount % 5 == 0) { Vec3 v = out(0.05, 3.45, -1.05); level().addAlwaysVisibleParticle(Fx.CAMPFIRE_COSY_SMOKE, true, v.x, v.y, v.z, 0.01, 0.07, 0.01); }
            if (tickCount % 26 == 0) level().playLocalSound(getX(), getY() + 1, getZ(), SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1f, 0.7f, false);
        } else if ((int) (was / Math.PI) != (int) (clock / Math.PI)) level().playLocalSound(getX(), getY() + 2, getZ(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.22f, 0.5f, false);
    }

    @Override
    public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (source.getDirectEntity() instanceof Player p) {
            if (p.hasInfiniteMaterials()) discard(); else p.displayClientMessage(Component.translatable("hud.monolith_f35b.plant_hint"), true);
            return false;
        }
        if (amount < 6 || (wear += amount) < 90) return false;
        boolean full = stock(0) + stock(1) + stock(2) + stock(3) > 12;
        discard();
        sl.sendParticles(Fx.LARGE_SMOKE, getX(), getY() + 1.4, getZ(), 80, 1.6, 1.2, 1.4, 0.04);
        if (full) sl.explode(this, getX(), getY() + 1, getZ(), 5f, Level.ExplosionInteraction.TNT);          // it burns well
        return true;
    }

    // ---------------------------------------------------------------------- save
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { for (var s : STOCK) b.define(s, 0); b.define(RICH, 0); b.define(WORK, 0); }
    @Override protected void addAdditionalSaveData(ValueOutput o) { o.putFloat("wear", wear); o.putDouble("flow", flow); for (int i = 0; i < 4; i++) o.putInt("stock" + i, stock(i)); }
    @Override protected void readAdditionalSaveData(ValueInput n) { wear = n.getFloatOr("wear", 0); flow = n.getDoubleOr("flow", 0); for (int i = 0; i < 4; i++) stock(i, n.getIntOr("stock" + i, 0)); setYRot(getYRot()); }
}
