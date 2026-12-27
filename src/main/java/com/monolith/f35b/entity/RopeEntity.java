package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Body;
import com.monolith.f35b.physics.Dynamics;
import com.monolith.f35b.physics.Rigid;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A steel cable between two hulls. It only pulls. Each side works out its own end. */
public class RopeEntity extends Entity {
    private static final EntityDataAccessor<Integer> A = SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.INT), B = SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.INT),
            HOOKS = SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.FLOAT);
    public static final int FRONT = 0, REAR = 1, BELLY = 2, ROOF = 3;
    /** Who has clicked on what with the rope in his hand. */
    private static final Map<UUID, Integer> FIRST = new HashMap<>();
    private int lost, over;
    /** The cable of a recovery truck: it goes back onto its drum and is not an item. */
    public boolean winch;

    public RopeEntity(EntityType<? extends RopeEntity> type, Level level) { super(type, level); noPhysics = true; }

    public static void init() {
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            if (!p.getItemInHand(hand).is(MonolithF35B.ROPE_ITEM) || !(e instanceof Heavy h) || p.isSpectator()) return InteractionResult.PASS;
            if (l instanceof ServerLevel sl) use(sl, p, p.getItemInHand(hand), h);
            return InteractionResult.SUCCESS;
        });
    }

    private static void use(ServerLevel l, Player p, ItemStack s, Heavy h) {
        RopeEntity old = h.solid().rope();
        if (old != null) { old.let(true); FIRST.remove(p.getUUID()); say(p, "rope_off"); return; }
        Integer id = FIRST.get(p.getUUID());
        Entity e = h.self(), f = id == null ? null : l.getEntity(id);
        if (!(f instanceof Heavy o) || f == e || f.isRemoved() || f.distanceTo(e) > 40 + size(f) + size(e) || o.solid().rope() != null) {
            FIRST.put(p.getUUID(), e.getId());
            l.playSound(null, e.getX(), e.getY(), e.getZ(), MonolithF35B.SND_SERVO, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.5f);
            say(p, "rope_first");
            return;
        }
        RopeEntity r = link(l, o, h);
        if (r == null) { say(p, "rope_far"); return; }
        FIRST.remove(p.getUUID());
        if (h instanceof WreckEntity w) w.hauler = p.getUUID(); if (o instanceof WreckEntity w) w.hauler = p.getUUID();
        if (!p.hasInfiniteMaterials()) s.shrink(1);
        say(p, "rope_on");
    }
    private static double size(Entity e) { return e instanceof ShipEntity s ? s.spec().length() / 2 : 0; }
    private static void say(Player p, String k) { p.displayClientMessage(Component.translatable("hud.monolith_f35b." + k), true); }

    /** Null when they are too far apart. */
    public static RopeEntity link(ServerLevel l, Heavy a, Heavy b) { return link(l, a, b, 18); }
    /** @param far the longest cable there is */
    public static RopeEntity link(ServerLevel l, Heavy a, Heavy b, double far) { return link(l, a, b, far, false); }
    /** @param sling from the belly of the first to the top of the second, whatever the two are */
    public static RopeEntity link(ServerLevel l, Heavy a, Heavy b, double far, boolean sling) {
        boolean ha = a instanceof HeliEntity, hb = b instanceof HeliEntity;
        int ka = FRONT, kb = FRONT; double d = 1e9;
        for (int i = ha ? BELLY : 0; i < (ha ? 3 : hb ? 0 : 2); i++) for (int j = hb ? BELLY : 0; j < (hb ? 3 : ha ? 0 : 2); j++) {
            double q = world(a, i).sub(world(b, j)).len();
            if (q < d) { d = q; ka = i; kb = j; }
        }
        if (ha != hb) { ka = ha ? BELLY : ROOF; kb = hb ? BELLY : ROOF; d = world(a, ka).sub(world(b, kb)).len(); }
        if (sling) { ka = BELLY; kb = ROOF; d = world(a, ka).sub(world(b, kb)).len(); }
        if (d > far) return null;
        RopeEntity r = new RopeEntity(MonolithF35B.ROPE, l);
        r.entityData.set(A, a.self().getId()); r.entityData.set(B, b.self().getId()); r.entityData.set(HOOKS, ka | kb << 4);
        r.entityData.set(LENGTH, (float) Math.max(ha != hb || sling ? 7 : 3.2, d + 0.4));
        r.setPos(a.self().position().add(b.self().position()).scale(0.5));
        l.addFreshEntity(r);
        l.playSound(null, r.getX(), r.getY(), r.getZ(), MonolithF35B.SND_TANK_LOAD, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.3f);
        a.solid().tie(r); b.solid().tie(r);
        return r;
    }

    /** Where a hook sits, from the centre of gravity. */
    private static V3 hook(Heavy h, int k) {
        double[] x = h.hullShape().boxes()[0]; double top = x[4];
        for (double[] b : h.hullShape().boxes()) top = Math.max(top, b[4]);
        if (h.flies() && !(h instanceof HeliEntity)) top = x[4];                                 // an aeroplane is slung by its back, not by the tip of its fin: pulled there it goes over
        return switch (k) { case FRONT -> new V3(0, x[1] * 0.5, x[2]); case REAR -> new V3(0, x[1] * 0.5, x[5]); case BELLY -> new V3(0, x[1], 0); default -> new V3(0, top, 0); };
    }
    static V3 world(Heavy h, int k) { Entity e = h.self(); return new V3(e.getX(), e.getY(), e.getZ()).add(h.rigid().q.rot(hook(h, k))); }

    public Heavy end(int i) { Entity e = level().getEntity(entityData.get(i == 0 ? A : B)); return e instanceof Heavy h && !e.isRemoved() ? h : null; }
    public int code(int i) { return entityData.get(HOOKS) >> i * 4 & 15; }
    public V3 hookOf(int i) { Heavy h = end(i); return h == null ? null : hook(h, code(i)); }
    public float length() { return entityData.get(LENGTH); }

    /** Called by the end that is being simulated, once per step. */
    void pull(Heavy me, double ahead, double dt) {
        int i = end(0) == me ? 0 : 1;
        Heavy o = end(1 - i);
        if (o == null) return;
        Rigid r = o.rigid();
        Body.Shape a = me.hullShape(), b = o.hullShape();
        if (code(0) == BELLY || code(1) == BELLY) {
            // The cable under a helicopter. Its two ends are worked out on two machines, each from what it knows of the other, and each pulls with what its own
            // sum gives: the sums must be the same sum, or one end is hauled up by a cable the other hardly feels and one helicopter lifts anything.
            // So it is the same soft cable at both ends, two and a half metres of give under the load's own weight. Held to a stiff one, a helicopter was jerked
            // about by every tick the load is seen late; where the load is going is taken from where it has been seen, not from what it was last said to do.
            boolean far = level().isClientSide() && !o.here();
            V3 at = world(o, code(1 - i)), go;
            if (far) { go = seen(1 - i, at); at = at.add(go.mul(ahead + 0.15)); }
            else { go = o.here() || !level().isClientSide() ? r.speed3() : r.vel; at = at.add(go.mul(ahead + (o.here() ? 0 : 0.05))); }
            double light = Math.min(a.mass(), b.mass()), most = (far && me.flies() ? Math.min(light * 4.5, b.mass() * 1.6) : light * 4.5) * 9.81;
            tension = Dynamics.rope(me.rigid(), hook(me, code(i)), at, go, length(), light * 4.0, light * 3.0, most, dt);
            return;
        }
        V3 v = o.here() || !level().isClientSide() ? r.speed3() : r.vel, p = world(o, code(1 - i)).add(v.mul(ahead + (o.here() ? 0 : level().isClientSide() ? 0.15 : 0.05)));          // what comes over the network is already old
        tension = Dynamics.rope(me.rigid(), hook(me, code(i)), p, v, length(), Math.min(a.mass(), b.mass()), dt);
    }
    /** Newtons, as the end that is worked out here last felt them. */
    public double tension;
    private final V3[] wasAt = new V3[2], goes = {V3.ZERO, V3.ZERO}; private final int[] wasTick = new int[2];
    /** How fast an end moves, from where it was seen a tick ago. */
    private V3 seen(int i, V3 at) {
        if (wasAt[i] == null || tickCount - wasTick[i] > 10) { wasAt[i] = at; wasTick[i] = tickCount; goes[i] = V3.ZERO; }
        else if (tickCount != wasTick[i]) { V3 d = at.sub(wasAt[i]).mul(20.0 / (tickCount - wasTick[i])); goes[i] = d.len() > 80 ? V3.ZERO : goes[i].mul(0.5).add(d.mul(0.5)); wasAt[i] = at; wasTick[i] = tickCount; }
        return goes[i];
    }

    @Override
    public void tick() {
        super.tick();
        Heavy a = end(0), b = end(1);
        if (a != null && b != null) {
            a.solid().tie(this); b.solid().tie(this);
            V3 p = world(a, code(0)), q = world(b, code(1));
            setPos((p.x + q.x) / 2, (p.y + q.y) / 2, (p.z + q.z) / 2);
            lost = 0;
            over = p.sub(q).len() > length() * 1.5 + 3 ? over + 1 : 0;
        } else lost++;
        if (level().isClientSide()) return;
        if (over > 6) {
            level().playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_TANK_HIT, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1.9f);
            let(false);
        } else if (lost > 20) let(true);
    }

    public void let(boolean whole) {
        if (whole && !winch && level() instanceof ServerLevel l) spawnAtLocation(l, new ItemStack(MonolithF35B.ROPE_ITEM));
        discard();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(A, -1); b.define(B, -1); b.define(HOOKS, 0); b.define(LENGTH, 6f); }
    @Override protected void readAdditionalSaveData(ValueInput n) { }
    @Override protected void addAdditionalSaveData(ValueOutput o) { }
    @Override public boolean isPickable() { return false; }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 200 * 200; }
}
