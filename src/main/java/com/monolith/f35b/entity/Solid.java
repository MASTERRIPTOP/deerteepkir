package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.Dynamics;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rigid;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import com.monolith.f35b.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.DoubleBinaryOperator;

/**
 * The part of the physics that every vehicle shares. The side that simulates a vehicle also works out what the ground, the water,
 * the rope and other hulls do to it; blows that only the server knows about are sent to the driver.
 */
public final class Solid implements TankModel.Ground {
    /** Everything heavy, by world; client and server worlds are different objects, each is only touched by its own thread. */
    private static final Map<Level, Map<Integer, Heavy>> WORLD = Collections.synchronizedMap(new WeakHashMap<>());
    private static final int N = 256;

    public final Heavy h;
    private final Entity e;
    /** What is moved elsewhere is shown here as it went, see {@link Follow}. */
    public final Follow follow = new Follow();
    /** And glides between the positions the server sends when nothing has been told about its way. */
    public final InterpolationHandler glide;
    private DoubleBinaryOperator height = (x, z) -> -1e9;
    private final float[] grip = new float[N], soft = new float[N];
    private final double[] water = new double[N];
    private final byte[] known = new byte[N];

    /** Two cables at most: a load too heavy for one helicopter hangs under two. */
    private final RopeEntity[] ropes = new RopeEntity[2];
    private final int[] ropeAge = {99, 99};
    private int calm = 20, bumped, idle = 99;
    /** Seconds spent on the side or the roof; the driver is holding the key that rocks it back. */
    public double tipped;
    public boolean press;
    private boolean righting, wetNear;
    private V3 last = V3.ZERO, seen;
    private V3 flow = V3.ZERO;
    /** Hardest scrape of the hull in the last tick, m/s. */
    public double knock;

    /** What is left in the tank. */
    public final com.monolith.f35b.oil.Fuel fuel;
    /** The belongings of the crew; the box is there from the first time somebody opens it. */
    private Trunks.Box locker;
    public Trunks.Box locker() { if (locker == null) locker = new Trunks.Box(h, Trunks.size(h)); return locker; }
    void save(net.minecraft.world.level.storage.ValueOutput o) { if (locker != null && !locker.isEmpty()) net.minecraft.world.ContainerHelper.saveAllItems(o.child("locker"), locker.items); }
    void load(net.minecraft.world.level.storage.ValueInput n) { n.child("locker").ifPresent(c -> net.minecraft.world.ContainerHelper.loadAllItems(c, locker().items)); }
    /** The machine is a wreck: what was in the box lies about. */
    void spill() { if (locker != null) net.minecraft.world.Containers.dropContents(e.level(), e, locker); }
    public Solid(Heavy h) { this.h = h; e = h.self(); fuel = new com.monolith.f35b.oil.Fuel(e); glide = new InterpolationHandler(e, 2); }

    /** Everything heavy in this world. */
    public static java.util.List<Heavy> all(Level l) { Map<Integer, Heavy> m = WORLD.get(l); return m == null ? java.util.List.of() : new java.util.ArrayList<>(m.values()); }
    private static V3 at(Entity e) { return new V3(e.getX(), e.getY(), e.getZ()); }

    // ================================================================== every tick, both sides
    /** Called right after the vanilla part of the tick. */
    public void tick() {
        Level l = e.level();
        Rigid r = h.rigid();
        boolean client = l.isClientSide(), mine = h.here();
        r.shape = h.hullShape();
        idle++; ropeAge[0]++; ropeAge[1]++; lashAge++; hungAge++;
        Wheels.tick(h, client); Tracks.tick(e);
        if (!client) { fuel.tick(); Glass.tick(h); Burn.tick(h); com.monolith.f35b.garage.Keys.tick(h); if ((e.tickCount & 1) == 0 && !lashed() && r.vel.lenSq() > 0.1) com.monolith.f35b.block.Army.press((ServerLevel) l, h); }
        if (calm > 0) calm--;
        if (bumped > 0) bumped--;
        if (client) {
            if (mine) { glide.cancel(); follow.mine(e, r); }
            else if (lashed()) { follow.carried(); glide.interpolate(); }
            else if (follow.show(e, r.q)) glide.cancel();
            else glide.interpolate();
        }
        if (!mine) {
            r.pos = at(e);
            if (client) { r.vel = seen == null || r.pos.sub(seen).len() > 12 ? V3.ZERO : r.pos.sub(seen).mul(20); r.omega = V3.ZERO; }
        }
        seen = at(e);
        Map<Integer, Heavy> all = WORLD.computeIfAbsent(l, k -> new LinkedHashMap<>());
        all.put(e.getId(), h);
        if (!client) {
            double dv = r.vel.sub(last).len();
            if (calm == 0 && dv > 9 && !h.flies() && !h.dented() && !(e instanceof WreckEntity)) { h.harm((dv - 9) / 30); riders(dv); }
        }
        if ((!client || mine) && !lashed()) meet(all, r, client, mine);
        last = r.vel;
    }

    /** The whole world has gone one lap on under it, see {@link Lap}: every place it remembers goes along. */
    void lap(V3 d, boolean way) {
        if (seen != null) seen = seen.add(d);
        if (rode != null) rodeAt = rodeAt.add(d);
        h.rigid().pos = at(e);
        if (h.rigid() instanceof com.monolith.f35b.physics.HeliModel.State s) Lap.hold(s, d);
        if (way) follow.lap(d);
        glide.cancel();
    }
    /** It stands on that ship. */
    boolean on(Entity ship) { return rode == ship && ship != null && e.tickCount - rodeTick < 8; }
    /** They hang on one rope. */
    boolean tied(Heavy o) { for (int i = 0; i < 2; i++) if (live(i) && (ropes[i].end(0) == o || ropes[i].end(1) == o)) return true; return false; }

    /** After the server's last word has been taken over: the way it lies is that of the picture. */
    public void look() { Quat q = follow.q(); if (q != null) h.rigid().q = q; }

    private static boolean still(Rigid r) { return r.vel.lenSq() < 4e-4 && r.omega.lenSq() < 4e-4; }

    /** Hull against hull. The server also judges the damage, for those it does not move as well. */
    private void meet(Map<Integer, Heavy> all, Rigid r, boolean client, boolean mine) {
        boolean moved = false;
        for (Iterator<Heavy> it = all.values().iterator(); it.hasNext(); ) {
            Heavy o = it.next();
            Entity oe = o.self();
            if (oe.isRemoved() || oe.level() != e.level()) { it.remove(); continue; }
            if (o == h || !client && e.getId() > oe.getId() || o.solid().lashed()) continue;
            Rigid p = o.rigid();
            double far = r.shape.radius() + p.shape.radius();
            if (r.pos.sub(p.pos).lenSq() > far * far || still(r) && still(p) && (e.tickCount & 15) != 0) continue;
            if (h instanceof Holder c && LashEntity.lane(c, oe) || o instanceof Holder d && LashEntity.lane(d, e)) continue;       // on its way up the ramp
            if (o instanceof ShipEntity s && s.under(s.inside(e.position())) || h instanceof ShipEntity s2 && s2.under(s2.inside(oe.position()))) continue;      // in the hangar or on a lift: walls of their own, see Deck
            if (h instanceof WreckEntity a && o instanceof WreckEntity b && (a.tickCount < 30 || b.tickCount < 30)) continue;      // pieces of the same thing, still flying apart
            boolean theirs = !client && o.here();
            Dynamics.Hit hit = Dynamics.collide(r, p, mine, theirs);
            if (hit == null) continue;
            moved |= mine;
            calm = o.solid().calm = 4;
            if (theirs) o.applyToEntity();
            if (!client && hit.closing() > 2.5) bang(o, hit);
        }
        if (moved) h.applyToEntity();
    }

    private void bang(Heavy o, Dynamics.Hit hit) {
        Solid s = o.solid();
        if (bumped > 0 && s.bumped > 0 || !(e.level() instanceof ServerLevel sl)) return;
        double a = hit.dv(), b = hit.dvOther();
        if (bumped == 0) { h.harm(Math.max(0, a - 3) / 16); riders(a); }
        if (s.bumped == 0) { o.harm(Math.max(0, b - 3) / 16); s.riders(b); }
        bumped = s.bumped = 8;
        float loud = (float) Math.min(1.6, 0.25 + hit.closing() * 0.07);
        sl.playSound(null, hit.at().x, hit.at().y, hit.at().z, MonolithF35B.SND_TANK_HIT, net.minecraft.sounds.SoundSource.PLAYERS, loud, (float) (0.62 + 0.25 * Math.random()));
        int n = (int) Math.min(40, hit.closing() * 3);
        sl.sendParticles(Fx.ELECTRIC_SPARK, true, true, hit.at().x, hit.at().y, hit.at().z, n, 0.6, 0.4, 0.6, 0.5);
        sl.sendParticles(Fx.SMOKE, true, true, hit.at().x, hit.at().y, hit.at().z, n / 2, 0.6, 0.4, 0.6, 0.05);
    }

    /** The people inside feel a sudden stop too, belts or not. */
    private void riders(double dv) {
        if (dv < 11 || !(e.level() instanceof ServerLevel sl)) return;
        for (Entity p : e.getPassengers()) if (p instanceof LivingEntity le) le.hurtServer(sl, sl.damageSources().flyIntoWall(), (float) Math.min(16, (dv - 11) * 0.8));
    }

    // ================================================================== blows
    /** Newton seconds at r metres from the centre, world axes. Goes to whoever moves the thing. */
    public static void shove(Heavy h, V3 j, V3 r) {
        if (!j.finite() || !r.finite()) return;
        Solid s = h.solid();
        s.calm = 8;
        if (h.here()) { Dynamics.impulse(h.rigid(), j, r); h.applyToEntity(); }
        else if (h.self().getControllingPassenger() instanceof ServerPlayer p)
            ServerPlayNetworking.send(p, new ModNetwork.Shove(h.self().getId(), (float) j.x, (float) j.y, (float) j.z, (float) r.x, (float) r.y, (float) r.z));
    }

    /** Every explosion in the world goes through here, the game's own ones too. */
    public static void blast(ServerLevel l, Vec3 at, double radius) {
        Map<Integer, Heavy> all = WORLD.get(l);
        Panels.shock(l, at, radius);
        if (all == null || radius < 1) return;
        double power = radius / 5.5 * radius / 5.5;
        V3 c = new V3(at.x, at.y, at.z);
        for (Heavy h : new java.util.ArrayList<>(all.values())) {
            Entity e = h.self();
            if (e.isRemoved() || e.level() != l) continue;
            V3[] f = Dynamics.blast(h.rigid(), c, power);
            double far = at.distanceTo(e.position());
            if (far > 3 && (far > radius * 2 || !(e instanceof TankEntity) && Matter.reach(h) > 7)) {     // the game hurts by the distance to the middle: what blew up at the nose of a long one did little or nothing to it
                double d = Matter.gap(h, at, radius * 2), k = 1 - d / (radius * 2), m = Math.max(0, 1 - far / (radius * 2)), more = (k * k + k - m * m - m) / 2 * 14 * radius;
                if (k > 0 && more > 0) { e.hurtServer(l, l.damageSources().explosion(null, null), (float) more + 1); if (e.isRemoved()) continue; }
            }
            if (f == null && far > radius * 2.6 + 6) continue;
            Vec3 to = e.position().add(0, 0.6, 0);
            boolean behind = far > 3 && l.clip(new ClipContext(at.add(0, 0.5, 0), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() != HitResult.Type.MISS;
            if (f != null) shove(h, f[0].mul(behind ? 0.3 : 1), f[1]);
            Glass.shock(l, h, at, radius, behind);
            Wheels.shock(l, h, at, radius, behind); Tracks.shock(l, e, at, radius, behind);
        }
    }

    /** A shell that stops in the armour leaves its momentum there. */
    public static void punch(Entity e, Vec3 at, Vec3 dir, double ns) {
        if (!(e instanceof Heavy h) || e.level().isClientSide() || dir.lengthSqr() < 1e-6) return;
        Vec3 d = dir.normalize();
        shove(h, new V3(d.x * ns, d.y * ns, d.z * ns), new V3(at.x - e.getX(), at.y - e.getY(), at.z - e.getZ()).clampLen(4));
    }

    // ================================================================== inside the simulation
    /** Before the first step of a tick. @param y ground height, the way this vehicle looks for it */
    public Solid begin(DoubleBinaryOperator y) {
        Rigid r = h.rigid();
        r.road.fresh();
        height = y;
        Arrays.fill(known, (byte) 0);
        r.wind = h.flies() ? wind() : V3.ZERO;
        aboard(r);
        knock = 0;
        wetNear = false;
        if (!h.swimming()) {
            double top = r.pos.y + r.shape.boxes()[0][4];
            double w = level(e.getX(), e.getZ()), q = w > -1e8 ? w : Math.max(level(r.pos.add(r.q.forward().mul(2.5))), level(r.pos.add(r.q.forward().mul(-2.5))));
            wetNear = q > r.pos.y - 3;
            if (w > -1e8) { Vec3 f = e.level().getFluidState(BlockPos.containing(e.getX(), Math.min(w - 0.2, e.getY()), e.getZ())).getFlow(e.level(), e.blockPosition()); flow = new V3(f.x * 1.6, 0, f.z * 1.6); } else flow = V3.ZERO;
            if (idle > 5 && w > top + 1) r.flood = 1;                                     // it has been lying down there for a while
        }
        idle = 0;
        return this;
    }

    // ------------------------------------------------------------------ on the deck of a ship
    private Deck deck;
    private ShipEntity rode;
    private V3 rodeAt = V3.ZERO, frame = V3.ZERO;
    /** Speed over the deck when the last tick ended, and what the world was told: a ship whose steps arrive unevenly does not shake what stands on it. */
    private V3 over, told = V3.ZERO;
    private Quat rodeQ = Quat.ID;
    private int rodeTick;
    /** The ship it was left on, so that it waits for it when the world is read again. */
    private java.util.UUID moored;
    /** Height of a ship's deck at this place, NaN if there is none. */
    public double deck(double x, double z) { return deck == null ? Double.NaN : deck.y(x, z); }
    public Deck deck() { return deck; }
    /** Stands on a ship or is just above it: no rest for it, the ship moves. */
    public boolean riding() { return rode != null && e.tickCount - rodeTick < 8 || e.tickCount - stirred < 40; }
    private int stirred = -99;
    /** Something about it has changed: a parked machine has to find its place again. */
    public void stir() { stirred = e.tickCount; }
    public String moored() { return moored == null ? "" : moored.toString(); }
    public void moored(String s) { try { moored = s.isEmpty() ? null : java.util.UUID.fromString(s); } catch (IllegalArgumentException x) { moored = null; } }
    /** Left on a ship that has not been loaded yet: it hangs where it is until the ship is there. */
    public boolean adrift() { return moored != null && deck == null && !e.level().isClientSide() && e.getControllingPassenger() == null && Deck.under(e.level(), at(e)) == null && ((ServerLevel) e.level()).getEntity(moored) == null; }

    /** From here to the end of the tick speeds are those over the deck, and it has gone along with the ship already. */
    private void aboard(Rigid r) {
        ashore();                                                                          // the last tick was cut short
        V3 pace = frame;
        frame = V3.ZERO;
        deck = e instanceof ShipEntity || e instanceof LunEntity ? null : Deck.under(e.level(), r.pos);
        double high = deck == null ? 99 : r.pos.y - deck.y(r.pos.x, r.pos.z);
        if (high > 8) { rode = null; over = null; if (deck == null) moored = null; return; }
        ShipEntity s = deck.ship;
        V3 at = at(s);
        Quat q = s.st.q;
        int n = Math.max(1, e.tickCount - rodeTick);
        boolean stay = rode == s && n < 8 && over != null;
        r.vel = stay ? over.add(r.vel.sub(told)) : r.vel.sub(s.st.vel);
        frame = stay ? pace : s.st.vel;
        if (rode == s && n < 8) {
            V3 p = at.add(q.rot(rodeQ.inv(r.pos.sub(rodeAt)))), d = p.sub(r.pos);
            if (d.len() < 3 * n) {
                frame = frame.mul(0.8).add(d.mul(4.0 / n));
                r.pos = p;
                V3 a = rodeQ.forward(), b = q.forward();
                double turn = Math.IEEEremainder(Math.atan2(-b.x, -b.z) - Math.atan2(-a.x, -a.z), 2 * Math.PI);
                if (Math.abs(turn) > 1e-7) { r.turn(turn); r.vel = Quat.axisAngle(new V3(0, 1, 0), turn).rot(r.vel); }
                if (r instanceof com.monolith.f35b.physics.HeliModel.State c) { c.holdX += d.x; c.holdZ += d.z; c.hover += d.y; }
            }
        }
        rode = s; rodeAt = at; rodeQ = q; rodeTick = e.tickCount;
        moored = high < 5 ? s.getUUID() : null;
        r.wind = r.wind.sub(frame);
        away = false;
        if (s.spec().carrier && !lashed()) deck.walls(h);
    }
    private boolean away = true;
    /** Back to the speeds of the world. */
    void ashore() { Rigid r = h.rigid(); if (away) return; away = true; over = r.vel; r.vel = told = r.vel.add(frame); r.wind = r.wind.add(frame); }

    /** After every step of the vehicle's own model. @param i number of the step within the tick */
    public void step(double dt, int i) {
        move(dt, i);
        if (i == 3) ashore();
    }
    private void move(double dt, int i) {
        Rigid r = h.rigid();
        double up = r.q.up().y;
        if (e instanceof WreckEntity) knock = Math.max(knock, Dynamics.lie(r, this, true, roped() && rope().winch ? 0.14 : 0.75, dt));        // on the cable of a recovery truck it is hauled on skids, or no truck would move a tank
        else if (!h.flies()) {
            if (up < 0.85) {
                double k = Dynamics.lie(r, this, up < 0.6, 0.55, dt);
                knock = Math.max(knock, k);
            }
            if (up < 0.45) {
                tipped += dt;
                boolean crew = !e.level().isClientSide() && e.getControllingPassenger() != null;
                if (press || crew && tipped > 5) righting = true;
            }
            if (righting) { if (up > 0.86 || !press && !(e.getControllingPassenger() != null && !e.level().isClientSide())) { righting = false; tipped = 0; } else Dynamics.upright(r, dt); }
            else if (up > 0.6) tipped = 0;
        }
        if (e instanceof AircraftEntity a && a.low) {                                                   // a wing on the ground, or the whole thing on its back
            double k = Dynamics.lie(r, this, 1, true, 0.45, dt);
            if (up < 0.5) k = Math.max(k, Dynamics.lie(r, this, 0, up < 0, 0.5, dt));
            knock = Math.max(knock, k);
            boolean tip = Math.abs(r.q.right().y) > 0.17 || up < 0.3;                                         // rotating hard on take-off is not a crash
            if (k > (tip ? 3 : 9)) a.st.damage = Math.min(1, a.st.damage + (k - 3) * 0.02);
        }
        if (wetNear) { double[] w = Dynamics.swim(r, this, flow, r.flood, dt); r.wet = w[0]; r.flood = w[1]; }
        else if (r.flood > 0 || r.wet > 0) { r.wet = 0; r.flood = Math.max(0, r.flood - 0.08 * dt); }
        pull(h, i * dt, dt);
    }

    /** Water in the engine. */
    public boolean stalled() { return h.rigid().flood > 0.5 || fuel.empty(); }

    // ------------------------------------------------------------------ travelling in somebody's hold
    private LashEntity lash;
    private int lashAge = 99, resting, hungAge = 99;
    private Entity hung;
    /** Chained down for another moment, or let go with null. */
    void lash(LashEntity a) { lash = a; lashAge = a == null ? 99 : 0; calm = 10; }
    /** On the hook of a crane: it is where the hook is. */
    void hang(Entity by) { hung = by; hungAge = 0; calm = 10; }
    private boolean chained() { return lash != null && lashAge < 4 && !lash.isRemoved(); }
    public boolean lashed() { return chained() || hung != null && hungAge < 4 && !hung.isRemoved(); }
    /** Up on a car lift: hands get at it from below. */
    public boolean lifted() { return hung instanceof LiftEntity && hungAge < 4 && !hung.isRemoved(); }
    public LashEntity lash() { return chained() ? lash : null; }
    /** Has just come out: nobody picks it up again for that many ticks. */
    void rest(int ticks) { resting = e.tickCount + ticks; }
    /** Set down at the foot of a ramp: not taken in again until it has been driven somewhere. */
    void unloaded() { left = at(e); }
    boolean restless() {
        if (left != null && at(e).sub(left).len() > 5) left = null;
        return left != null || e.tickCount < resting;
    }
    private V3 left;
    void calm() { calm = 10; }

    // ------------------------------------------------------------------ rope
    public void tie(RopeEntity r) {
        for (int i = 0; i < 2; i++) if (ropes[i] == r) { ropeAge[i] = 0; return; }
        for (int i = 0; i < 2; i++) if (!live(i)) { ropes[i] = r; ropeAge[i] = 0; return; }
    }
    private boolean live(int i) { return ropes[i] != null && ropeAge[i] < 4 && !ropes[i].isRemoved(); }
    public boolean roped() { return live(0) || live(1); }
    /** The first of them. */
    public RopeEntity rope() { return live(0) ? ropes[0] : live(1) ? ropes[1] : null; }
    public RopeEntity rope(int i) { return live(i) ? ropes[i] : null; }
    public int ropes() { return (live(0) ? 1 : 0) + (live(1) ? 1 : 0); }
    /** Every cable pulls on its hook. */
    public void pull(Heavy h, double ahead, double dt) { for (int i = 0; i < 2; i++) if (live(i)) ropes[i].pull(h, ahead, dt); }

    // ------------------------------------------------------------------ what it stands on
    private static int key(double x, double z) { return ((int) Math.floor(x) & 15) | ((int) Math.floor(z) & 15) << 4; }

    @Override public double y(double x, double z) { double d = deck(x, z); return d == d ? d : height.applyAsDouble(x, z); }
    @Override public double grip(double x, double z) { int k = key(x, z); if ((known[k] & 1) == 0) soil(k, x, z); return grip[k]; }
    @Override public double soft(double x, double z) { int k = key(x, z); if ((known[k] & 1) == 0) soil(k, x, z); return soft[k]; }
    @Override public double water(double x, double z) {
        if (!wetNear) return -1e9;
        int k = key(x, z);
        if ((known[k] & 2) == 0) { known[k] |= 2; water[k] = level(x, z); }
        return water[k];
    }

    private void soil(int k, double x, double z) {
        known[k] |= 1;
        Level l = e.level();
        double y = y(x, z);
        BlockPos p = BlockPos.containing(x, y - 0.06, z), up = BlockPos.containing(x, y + 0.06, z);
        BlockState s = l.getBlockState(p), o = l.getBlockState(up);
        boolean rain = l.isRainingAt(up.above());
        double g = 1, d = 0;
        if (s.is(Blocks.BLUE_ICE)) g = 0.10; else if (s.is(Blocks.PACKED_ICE)) g = 0.14; else if (s.is(BlockTags.ICE)) g = 0.18;
        else if (o.is(Blocks.SNOW) || s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)) { g = 0.46; d = 0.045; }
        else if (s.is(Blocks.MUD) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.SOUL_SOIL) || s.is(Blocks.MUDDY_MANGROVE_ROOTS)) { g = 0.50; d = 0.13; }
        else if (s.is(BlockTags.SAND)) { g = rain ? 0.78 : 0.68; d = rain ? 0.035 : 0.055; }
        else if (s.is(Blocks.GRAVEL)) { g = 0.76; d = 0.025; }
        else if (s.is(Blocks.CLAY)) { g = rain ? 0.42 : 0.7; d = 0.04; }
        else if (s.is(Blocks.FARMLAND)) { g = rain ? 0.55 : 0.72; d = rain ? 0.09 : 0.06; }
        else if (s.is(Blocks.SLIME_BLOCK)) g = 0.35; else if (s.is(Blocks.HONEY_BLOCK)) { g = 1.3; d = 0.35; }
        else if (s.is(BlockTags.DIRT)) { g = rain ? 0.66 : 0.92; d = rain ? 0.035 : 0.010; }
        else if (rain) g = 0.82;
        if (wetNear && level(x, z) > y + 0.3) g *= 0.8;
        grip[k] = (float) g; soft[k] = (float) d;
    }

    private double level(V3 p) { return level(p.x, p.z); }
    /** Surface of the water in this column near the hull. */
    private double level(double x, double z) {
        Level l = e.level();
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), from = (int) Math.floor(e.getY()) + 3;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = from; y > from - 8; y--) {
            FluidState f = l.getFluidState(p.set(bx, y, bz));
            if (!f.is(FluidTags.WATER)) continue;
            if (y == from) for (int i = 0; i < 48; i++) { FluidState g = l.getFluidState(p.set(bx, y + 1, bz)); if (!g.is(FluidTags.WATER)) break; f = g; y++; }
            return y + f.getHeight(l, p.set(bx, y, bz));
        }
        return -1e9;
    }

    private V3 wind() {
        Level l = e.level();
        if (!l.dimensionType().hasSkyLight() || !l.canSeeSky(e.blockPosition().above(2))) return V3.ZERO;
        V3 p = h.rigid().pos;                                                             // it grows with the height above the ground, wherever sea level is
        double up = p.y - l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(p.x), (int) Math.floor(p.z));
        return Dynamics.wind(l.getGameTime() / 20.0, new V3(p.x, 60 + Math.max(0, up), p.z), l.getRainLevel(1) + l.getThunderLevel(1));
    }
}
