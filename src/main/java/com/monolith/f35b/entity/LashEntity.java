package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Body;
import com.monolith.f35b.physics.Dynamics;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rigid;
import com.monolith.f35b.physics.V3;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Chains between a machine and the hold it stands in. While they hold, the load does not simulate itself: at the end of every tick
 * both sides put it exactly where the hull is, so nothing trembles. Dropped from an aircraft the same entity is the parachute.
 */
public class LashEntity extends Entity {
    private static final EntityDataAccessor<Integer> CARRIER = id(), LOAD = id(), BERTH = id(), PHASE = id();
    private static final EntityDataAccessor<Float> WAY = SynchedEntityData.defineId(LashEntity.class, EntityDataSerializers.FLOAT),
            /* where one that drove in by itself stood when it was made fast, from its berth: across, along, and turned by so much. It is drawn to the berth in two seconds */
            OFFX = SynchedEntityData.defineId(LashEntity.class, EntityDataSerializers.FLOAT), OFFZ = SynchedEntityData.defineId(LashEntity.class, EntityDataSerializers.FLOAT), OFFA = SynchedEntityData.defineId(LashEntity.class, EntityDataSerializers.FLOAT);
    private static EntityDataAccessor<Integer> id() { return SynchedEntityData.defineId(LashEntity.class, EntityDataSerializers.INT); }
    /** Rolling in, chained down, rolling out, hanging under the canopies. */
    public static final int IN = 0, HELD = 1, OUT = 2, CHUTE = 3;
    private static final Set<LashEntity> ALL = new Both<>();

    private int lost, wait;
    private V3 was;
    private Quat wasQ;
    /** Canopies filling with air, 0..1, on the client. */
    public float open, openOld;

    public LashEntity(EntityType<? extends LashEntity> type, Level level) { super(type, level); noPhysics = true; }

    /** Client and server call this once everything has moved. */
    public static void carry(Level l) { for (LashEntity e : ALL) if (e.isRemoved()) ALL.remove(e); else if (e.level() == l) e.hold(); Works.carry(l); LiftEntity.carry(l); Matter.settle(l); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(CARRIER, 0); b.define(LOAD, 0); b.define(BERTH, 0); b.define(PHASE, IN); b.define(WAY, 0f); b.define(OFFX, 0f); b.define(OFFZ, 0f); b.define(OFFA, 0f); }
    @Override protected void readAdditionalSaveData(ValueInput in) { }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 400 * 400; }

    public Heavy load() { return level().getEntity(entityData.get(LOAD)) instanceof Heavy h ? h : null; }
    public Holder carrier() { return level().getEntity(entityData.get(CARRIER)) instanceof Holder h ? h : null; }
    public int phase() { return entityData.get(PHASE); }
    private void phase(int p) { entityData.set(PHASE, p); }

    // ================================================================== finding a place
    /** Half the width and the height of a hull. */
    private static double[] size(Heavy h) {
        double[] b = h.hullShape().boxes()[0];
        return new double[]{Math.max(-b[0], b[3]), b[4]};
    }
    private static boolean loadable(Entity e) { return (e instanceof TankEntity || e instanceof TruckEntity || e instanceof RigEntity || e instanceof PickupEntity) && !e.isRemoved(); }
    private static LashEntity at(Holder c, int berth) {
        for (LashEntity e : ALL) if (!e.isRemoved() && e.level() == c.self().level() && e.entityData.get(CARRIER) == c.self().getId() && e.phase() != CHUTE && e.berth() == berth) return e;
        return null;
    }
    /** What is chained down in there, and who sits in it. */
    static void freight(Entity carrier, Set<Integer> things, Set<net.minecraft.server.level.ServerPlayer> who) {
        for (LashEntity e : ALL) if (!e.isRemoved() && e.level() == carrier.level() && e.entityData.get(CARRIER) == carrier.getId()) {
            things.add(e.getId()); Heavy h = e.load(); if (h == null) continue;
            things.add(h.self().getId()); Lap.men(h.self(), who);
        }
    }
    static List<Entity> freight(Entity carrier) {
        List<Entity> l = new ArrayList<>(0);
        for (LashEntity e : ALL) if (!e.isRemoved() && e.level() == carrier.level() && e.entityData.get(CARRIER) == carrier.getId() && e.phase() != CHUTE) { l.add(e); Heavy h = e.load(); if (h != null) l.add(h.self()); }
        return l;
    }
    /** The hold has gone one lap on: what is chained down in it is there already. */
    static void lap(Entity carrier, V3 d) {
        for (LashEntity e : ALL) if (!e.isRemoved() && e.level() == carrier.level() && e.entityData.get(CARRIER) == carrier.getId() && e.phase() != CHUTE) {
            Heavy h = e.load(); if (Lap.of(e, carrier.position()) != null) Lap.shift(e, d); if (h != null && Lap.of(h.self(), carrier.position()) != null) Lap.shift(h.self(), d);
        }
    }
    /** How much is chained down in there. */
    public static int count(Holder c) { int n = 0; for (LashEntity e : ALL) if (!e.isRemoved() && e.level() == c.self().level() && e.phase() != CHUTE && e.entityData.get(CARRIER) == c.self().getId()) n++; return n; }
    private int berth() { return entityData.get(BERTH) % 100; }
    private boolean backwards() { return (entityData.get(BERTH) / 100 % 10 & 1) == 1; }
    /** 0: it came in over the ramp the hold was built around, 1: over the one at the other end. It leaves the way the captain sends it. */
    private int end() { return entityData.get(BERTH) / 100 % 10 >> 1 & 1; }
    /** Sent out by the other ramp it keeps standing as it stands: what was nose first towards one end is tail first towards the other. */
    private void end(int e) { int v = entityData.get(BERTH), d = v / 100 % 10, back = d & 1; if (e != (d >> 1 & 1)) back ^= 1; entityData.set(BERTH, v - d * 100 + (back | e << 1) * 100); }
    /** The hold as this load sees it: with the ramp it uses. */
    private Hold mine(Holder c) { Hold h = c.hold(); return h == null ? null : h.end(end()); }
    /** Where it is put down when everything goes out at once: rows of three behind each other on a beach, one behind the other from a narrow ramp. */
    private int spot() { return entityData.get(BERTH) / 1000; }
    private int row(Hold h) { return h.half() > 4 ? spot() / 3 : spot(); }
    private double aside(Hold h) { int k = h.half() > 4 ? spot() % 3 : 0; return k == 0 ? 0 : k == 1 ? -6.5 : 6.5; }

    /** The carrier, every tick on the server: takes in whoever waits at the foot of the ramp. */
    static void work(Holder c) {
        Entity e = c.self();
        Hold h = c.hold();
        if (h == null || e.tickCount % 10 != 3) return;
        boolean open = c.holdOpen() && c.rigid().vel.len() < 1.2, fresh = e.tickCount < 60;
        if (c.rigid().vel.len() > 15) return;                                                    // in flight nobody drives aboard
        Hold first = h;
        for (Entity o : e.level().getEntities(e, e.getBoundingBox().inflate(44, 12, 44), LashEntity::loadable)) {
            Heavy l = (Heavy) o;
            if (l.solid().lashed() || l.solid().roped() || l.solid().restless()) continue;
            V3 p = c.rigid().q.inv(new V3(o.getX() - e.getX(), o.getY() - e.getY(), o.getZ() - e.getZ()));
            int end = first.other() != null && Math.abs(p.z - first.other().mouth()) < Math.abs(p.z - first.mouth()) ? 1 : 0;      // the ramp it stands nearer to
            h = first.end(end);
            double k = p.z * h.out();
            boolean inside = Math.abs(p.x) < h.half() && Math.abs(p.y - h.floor() - 1.2) < 2 && k < h.edge() * h.out() && k > h.edge() * h.out() - 46;
            boolean waiting = open && Math.abs(p.x) < h.half() + 2.5 && Math.abs(p.y - h.floor()) < 6 && k > h.edge() * h.out() && k < h.mouth() * h.out() + 9 && l.rigid().vel.len() < 8;
            // one that has driven up the ramp by itself and stopped on the floor is made fast where it stands, and drawn to the nearest berth
            boolean parked = inside && !fresh && l.rigid().vel.sub(c.rigid().vel).len() < 0.45 && Math.abs(p.y - Breakup.cg(o, EntityType.getKey(o.getType()).getPath()) - h.floor()) < 1.0 && near(first, p);      // its wheels are on this floor, not on the ground under it
            if (!inside && !waiting && !fresh) hint(c, h, l, o, p, k);
            if (!(inside && fresh) && !waiting && !parked) continue;
            if (inside) { h = first; end = 0; }                                                      // it is where it is: the berths are counted from the first ramp
            double[] s = size(l);
            if (s[0] > h.half() + 0.15 || s[1] + Breakup.cg(o, EntityType.getKey(o.getType()).getPath()) > h.head() + 0.5) { if (waiting && o.getControllingPassenger() instanceof Player w) say(w, "hold_big"); continue; }
            int free = -1; double near = 1e9;
            if (first.other() != null && !inside) {                                                 // a hold open at both ends: as deep in as the way is clear from the end it comes by
                Integer[] by = new Integer[h.berth().length]; for (int i = 0; i < by.length; i++) by[i] = i;
                final Hold hh = h; java.util.Arrays.sort(by, (x, y) -> Double.compare(Math.abs(hh.berth()[x].z - hh.edge()), Math.abs(hh.berth()[y].z - hh.edge())));
                for (int i : by) { if (at(c, i) != null) break; free = i; }
            } else for (int i = 0; i < h.berth().length; i++) {
                if (at(c, i) != null) continue;
                double d = inside ? h.berth()[i].sub(p).len() : i;
                if (d < near) { near = d; free = i; }
            }
            if (free < 0) { if (waiting && o.getControllingPassenger() instanceof Player w) say(w, "hold_full"); continue; }
            LashEntity a = new LashEntity(MonolithF35B.LASH, e.level());
            boolean back = l.rigid().q.forward().dot(c.rigid().q.forward()) * h.out() < 0;
            if (parked) {
                V3 b = h.berth()[free], f = c.rigid().q.inv(l.rigid().q.forward()); boolean turned = back == h.out() > 0;        // as hold() will stand it
                a.entityData.set(OFFX, (float) (p.x - b.x)); a.entityData.set(OFFZ, (float) (p.z - b.z)); a.entityData.set(OFFA, (float) (turned ? Math.atan2(f.x, f.z) : Math.atan2(-f.x, -f.z)));
            }
            a.entityData.set(CARRIER, e.getId()); a.entityData.set(LOAD, o.getId()); a.entityData.set(BERTH, free + (back ? 100 : 0) + (inside ? 0 : end * 200));
            // it is taken from where it stands: one that has rolled on to the ramp already is not put back to the foot of it
            float from = inside ? 1f : (float) Math.max(0, Math.min(0.85, (a.reach(h) - p.z) * h.out() / a.length(h)));
            a.entityData.set(WAY, from); a.phase(inside ? HELD : IN);
            a.setPos(o.getX(), o.getY(), o.getZ());
            e.level().addFreshEntity(a);
            ALL.add(a);
            if (!inside) { e.playSound(MonolithF35B.SND_TANK_LOAD, 1f, 0.6f); if (o.getControllingPassenger() instanceof Player w) say(w, "hold_in"); }
            else if (parked) { e.playSound(MonolithF35B.SND_TANK_LOAD, 1f, 0.6f); if (o.getControllingPassenger() instanceof Player w) say(w, "hold_fast"); }
            return;                                                                                  // one at a time
        }
    }
    /**
     * A driver who has come up to a carrier and is not being taken aboard is told why. The ramp takes a load by itself, but only one that
     * stands before it, slowly, while it is down and the carrier is at rest: nothing of that can be guessed from the seat of a tank.
     */
    /** Within twelve metres of a berth along the hold, and in its lane. */
    private static boolean near(Hold h, V3 p) { for (V3 b : h.berth()) if (Math.abs(p.z - b.z) < 12 && Math.abs(p.x - b.x) < 3.5) return true; return false; }
    private static void hint(Holder c, Hold h, Heavy l, Entity o, V3 p, double k) {
        if (!(o.getControllingPassenger() instanceof Player w)) return;
        k = p.z * h.out();
        double foot = h.mouth() * h.out(), ahead = k - foot, side = Math.abs(p.x) - h.half() - 2.5;
        if (k < h.edge() * h.out() - 3 || ahead > 34 || Math.abs(p.x) > h.half() + 18 || Math.abs(p.y - h.floor()) > 9) return;          // not at this end of it at all
        if (!c.holdOpen()) w.displayClientMessage(Component.translatable("hud.monolith_f35b.hold_closed"), true);
        else if (c.rigid().vel.len() >= 1.2) say(w, "hold_moving");
        else if (side > 0) w.displayClientMessage(Component.translatable("hud.monolith_f35b.hold_aim", (int) Math.ceil(side)), true);
        else if (ahead > 9) w.displayClientMessage(Component.translatable("hud.monolith_f35b.hold_near", (int) Math.ceil(ahead - 9)), true);
        else if (l.rigid().vel.len() >= 8) say(w, "hold_slow");
    }
    /** Between the edge of the hold and a few steps behind the ramp: nobody bumps into the carrier there. */
    static boolean lane(Holder c, Entity o) {
        Hold h = c.hold();
        if (h == null || !c.holdOpen()) return false;
        V3 p = c.rigid().q.inv(new V3(o.getX() - c.self().getX(), o.getY() - c.self().getY(), o.getZ() - c.self().getZ()));
        for (int i = 0; i < 2; i++) {
            Hold g = i == 0 ? h : h.other(); if (g == null) break;
            double k = (p.z - g.edge()) * g.out();
            if (Math.abs(p.x) < g.half() + 1.5 && k > -1 && k < Math.abs(g.mouth() - g.edge()) + 10 && Math.abs(p.y - g.floor()) < 7) return true;
        }
        return false;
    }
    static void say(Player p, String k) { p.displayClientMessage(Component.translatable("hud.monolith_f35b." + k), true); }

    /** The key that lets go: the driver of a load wants out, or the captain wants everything out. */
    public static boolean release(Player p) {
        Entity v = p.getVehicle();
        if (v instanceof Heavy h && h.solid().lashed()) {
            LashEntity a = h.solid().lash();
            if (a.carrier() == null || !a.carrier().holdOpen()) { say(p, "hold_shut"); return true; }
            a.phase(OUT);
            return true;
        }
        if (!(v instanceof Holder c) || c.hold() == null || c.solid().roped()) return false;
        boolean air = c.hold().drops() && v instanceof JetEntity j && !j.st.onGround;
        if (!air && !c.holdOpen()) { say(p, "hold_shut"); return true; }
        if (air) { ((JetEntity) v).dropping = 400; return true; }
        int n = 0, all = count(c);
        if (c.hold().other() != null) {                                                                  // open at both ends: each load leaves by the end it stands nearer to, the outermost first
            Hold h0 = c.hold(); double mid = (h0.edge() + h0.edge2()) / 2;
            for (int e2 = 0; e2 < 2; e2++) {
                Hold g = h0.end(e2); java.util.List<LashEntity> q = new java.util.ArrayList<>();
                for (int i = 0; i < h0.berth().length; i++) { LashEntity a = at(c, i); if (a != null && a.phase() == HELD && (Math.abs(h0.berth()[i].z - g.edge()) < Math.abs(h0.berth()[i].z - h0.end(1 - e2).edge()) || h0.berth()[i].z == mid && e2 == 0)) q.add(a); }
                q.sort((x, y) -> Double.compare(Math.abs(h0.berth()[x.berth()].z - g.edge()), Math.abs(h0.berth()[y.berth()].z - g.edge())));
                for (int i = 0; i < q.size(); i++) { LashEntity a = q.get(i); a.end(e2); a.entityData.set(BERTH, a.entityData.get(BERTH) % 1000 + 1000 * (q.size() - 1 - i)); a.entityData.set(WAY, 1f); a.phase(OUT); a.wait = 70 * i; n++; }
            }
            return n > 0;
        }
        for (int i = c.hold().berth().length - 1; i >= 0; i--) {                                         // the last one in is the first one out and drives on the farthest
            LashEntity a = at(c, i);
            if (a == null || a.phase() != HELD) continue;
            a.entityData.set(BERTH, a.entityData.get(BERTH) % 1000 + 1000 * (all - 1 - n));
            a.phase(OUT); a.wait = 70 * n++;
        }
        return n > 0;
    }

    /** The next load goes over the edge; false when the hold is empty. */
    static boolean drop(Holder c) {
        int all = c.hold().berth().length;
        for (int k = 0; k < all; k++) {
            LashEntity a = at(c, c.hold().out() < 0 ? k : all - 1 - k);                                   // whoever stands nearest to the tail
            if (a == null) continue;
            Heavy h = a.load();
            if (h == null) { a.discard(); continue; }
            Rigid r = c.rigid(), l = h.rigid();
            V3 p = r.q.rot(new V3(0, c.hold().floor() - 1.0, c.hold().stern())).add(new V3(c.self().getX(), c.self().getY(), c.self().getZ()));
            V3 d = c instanceof AircraftEntity j ? j.drift() : r.vel;
            h.solid().lash(null);
            l.pos = p; l.vel = d.mul(0.55).add(new V3(0, -2, 0)); l.omega = V3.ZERO; l.q = Quat.fromYawPitchRoll(r.q.mcYaw(), 0, 0);
            h.self().setPos(p.x, p.y, p.z);
            h.applyToEntity();
            a.phase(CHUTE);
            a.tickCount = 1;
            c.self().playSound(MonolithF35B.SND_RAMP, 1f, 1.4f);
            return true;
        }
        return false;
    }

    // ================================================================== every tick
    @Override
    public void tick() {
        super.tick();
        ALL.add(this);
        if (level().isClientSide()) { openOld = open; open = phase() == CHUTE ? Math.min(1, open + 0.035f) : 0; return; }
        Heavy l = load(); Holder c = carrier();
        if (l == null || l.self().isRemoved()) { if (++lost > 10) discard(); return; }
        setPos(l.self().getX(), l.self().getY(), l.self().getZ());
        if (phase() == CHUTE) {
            double g = level().getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(getX()), (int) Math.floor(getZ()));
            if (tickCount > 20 && getY() - g < 2.6 || tickCount > 2400) { l.solid().rest(100); discard(); }
            return;
        }
        if (c == null || c.self().isRemoved()) { if (++lost > 10) { l.solid().rest(100); discard(); } return; }
        lost = 0;
        if (wait > 0) { wait--; return; }
        float t = entityData.get(WAY), step = (float) (0.14 / length(mine(c)));
        if (phase() == IN) { if (c.holdOpen()) t += step; if (t >= 1) { t = 1; phase(HELD); playSound(MonolithF35B.SND_SERVO, 1f, 0.6f); } entityData.set(WAY, t); }
        else if (phase() == OUT) {
            if (c.holdOpen()) t -= step;
            entityData.set(WAY, Math.max(0, t));
            if (t <= 0) { l.solid().lash(null); l.solid().rest(40); l.solid().unloaded(); discard(); }
        }
    }

    private double reach(Hold h) { return h.mouth() + h.out() * (5.0 + 10.5 * row(h)); }
    private double length(Hold h) { return Math.abs(reach(h) - h.mouth()) + Math.abs(h.mouth() - h.edge()) + Math.abs(h.edge() - h.berth()[Math.min(berth(), h.berth().length - 1)].z); }
    /** Height of the ground under it, without the steps between two blocks. */
    private double soft = Double.NaN;

    /** Puts the load where it belongs. */
    private void hold() {
        Heavy l = load(); Holder c = carrier();
        if (l == null || l.self().isRemoved()) return;
        if (phase() == CHUTE) { sink(l); return; }
        if (c == null || c.hold() == null) return;
        l.solid().lash(this);
        Hold h = mine(c);
        V3 b = h.berth()[Math.min(berth(), h.berth().length - 1)];
        double cg = Breakup.cg(l.self(), EntityType.getKey(l.self().getType()).getPath()), t = entityData.get(WAY), s = t * length(h);
        // along the ground, up the ramp, to the berth
        double a = Math.abs(reach(h) - h.mouth()), r = Math.abs(h.mouth() - h.edge()), z, y, x, low = ground(c, h);
        if (s < a) { z = reach(h) - h.out() * s; y = low; if (row(h) > 0 || aside(h) != 0) { double g = ground(c, h, aside(h) * Math.min(1, (a - s) / 7), z); soft = Double.isNaN(soft) ? low : soft + Math.max(-0.10, Math.min(0.10, g - soft)); y = soft; } }
        else if (s < a + r) { double k = (s - a) / r; z = h.mouth() - h.out() * (s - a); y = low + (h.floor() - low) * k; }
        else { z = h.edge() - h.out() * (s - a - r); y = h.floor(); }
        x = s < a ? aside(h) * Math.min(1, (a - s) / 7) : b.x * Math.max(0, Math.min(1, (s - a - r) / Math.max(1, Math.abs(h.edge() - b.z) * 0.8)));
        double steep = (h.floor() - low) / r, half = 3.0, up = Math.max(0, Math.min(1, (s - a + half) / (2 * half))) * (1 - Math.max(0, Math.min(1, (s - a - r + half) / (2 * half))));
        boolean back = backwards() == h.out() > 0;
        Rigid m = c.rigid(), p = l.rigid();
        double u = Math.min(1, tickCount / 45.0), w = phase() != HELD ? 0 : 1 - u * u * (3 - 2 * u);                  // made fast where it stood: drawn to its berth
        x += entityData.get(OFFX) * w; z += entityData.get(OFFZ) * w;
        Quat q = m.q.mul(Quat.axisAngle(new V3(0, 1, 0), (back ? Math.PI : 0) + entityData.get(OFFA) * w)).mul(Quat.axisAngle(new V3(1, 0, 0), Math.atan(steep) * up * h.out() * (back ? -1 : 1)));
        Entity ce = c.self(), e = l.self();
        V3 at = new V3(ce.getX(), ce.getY(), ce.getZ()).add(m.q.rot(new V3(x, y + cg, z)));
        p.pos = at; p.q = q; p.vel = m.vel; p.omega = V3.ZERO;
        e.setPos(at.x, at.y, at.z);
        e.setDeltaMovement(ce.getDeltaMovement());
        if (level().isClientSide()) {
            V3 o = was == null || was.sub(at).len() > 20 ? at : was;
            e.xo = e.xOld = o.x; e.yo = e.yOld = o.y; e.zo = e.zOld = o.z;
            l.thaw(new float[0], wasQ == null ? q : wasQ, q);
        }
        was = at; wasQ = q;
        for (Entity r2 : e.getPassengers()) e.positionRider(r2);
    }

    /** Height of the ground at the foot of the ramp, in the carrier's own frame. */
    private double ground(Holder c, Hold h) { return ground(c, h, 0, h.mouth() + h.out() * 2); }
    private double ground(Holder c, Hold h, double x, double z) {
        Entity e = c.self();
        V3 p = c.rigid().q.rot(new V3(x, 0, z)).add(new V3(e.getX(), e.getY(), e.getZ()));
        double g = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(p.x), (int) Math.floor(p.z)) - e.getY();
        return Math.max(h.floor() - 6.5, Math.min(h.floor() + 0.5, g));
    }

    private void sink(Heavy l) {
        l.solid().calm();
        if (!l.here()) return;
        Rigid r = l.rigid();
        double k = Math.min(1, tickCount / 30.0), slow = -6.2 - 30 * (1 - k);
        V3 v = r.vel;
        r.vel = new V3(v.x * (1 - 0.045 * k), v.y < slow ? v.y + (slow - v.y) * 0.30 : v.y, v.z * (1 - 0.045 * k));
        r.omega = r.omega.mul(0.80);
        if (r.q.up().y < 0.98) Dynamics.upright(r, 0.05);
        l.self().setDeltaMovement(r.vel.x / 20, r.vel.y / 20, r.vel.z / 20);
    }
}
