package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Ship;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The flat top of a ship as something that machines stand on: how high it is under a point of the world. Whatever is on it or close above it
 * is worked out in the frame of the ship, see {@link Solid}; on the carrier there are catapults and wires as well.
 */
public final class Deck {
    /** The landing path of the carrier runs across the hull: radians to the left, where the wheels should touch. */
    public static final double ANGLE = Math.atan2(18, 96);
    public static final V3 TOUCH = new V3(-1.8, 13.2, 57);
    private static final double LANE = 5, START = 12, BOW = -79.2;

    public final ShipEntity ship;
    private final V3 at;
    private final Quat q;
    private double last;
    /** How high the machine that asks is, in the frame of the ship. */
    private double storey = 99;

    private Deck(ShipEntity s) { ship = s; at = new V3(s.getX(), s.getY(), s.getZ()); q = s.st.q; last = 8; }

    /** The deck of this ship as somebody sees it who stands on top. */
    public static Deck of(ShipEntity s) { return new Deck(s); }
    /** The deck below a machine, if there is one. */
    public static Deck under(Level l, V3 p) {
        for (ShipEntity s : ShipEntity.afloat()) {
            if (!s.decked() || s.level() != l || s.isRemoved() || s.st.sink > 0) continue;
            double dx = p.x - s.getX(), dz = p.z - s.getZ(), r = s.spec().length() * 0.56;
            if (dx * dx + dz * dz > r * r) continue;
            Deck d = new Deck(s);
            d.storey = d.in(p).y; if (s.spec().carrier && d.storey < 12) d.last = d.storey;
            double y = d.y(p.x, p.z);
            if (y == y && p.y > y - 1.5 && p.y < y + 80) return d;
        }
        return null;
    }

    /**
     * Beside a machine that stands on the steel: where somebody stands who gets out of it. The machine itself knows blocks only and names its own roof there.
     * @param said where it would put him; kept if that is on the same floor and free. Null if it stands on no ship
     */
    static Vec3 beside(Heavy h, Vec3 said) {
        Entity e = h.self();
        if (h instanceof ShipEntity) return null;
        Deck d = under(e.level(), Matter.v(e.position()));
        if (d == null) return null;
        V3 c = d.in(Matter.v(e.position())); double floor = d.ship.deckAt(c.x, c.z, c.y);
        if (floor != floor || c.y - floor > 5.5) return null;                                       // it flies
        Matter.Form own = Matter.form(h), on = Matter.form(d.ship);
        V3 w = said == null || !Double.isFinite(said.x + said.y + said.z) ? null : d.in(Matter.v(said));
        if (w != null && Math.abs(w.y - floor) < 1.3 && !Matter.hits(own, Matter.v(said)) && !Matter.hits(on, Matter.v(said).add(new V3(0, 0.05, 0)))) return said;
        if (w == null) w = c;
        V3 best = null; double near = 1e9;
        for (double r = 0.9; r < 8; r += 0.35) for (int i = 0; i < 20; i++) {
            double x = c.x + r * Math.sin(i * Math.PI / 10), z = c.z + r * Math.cos(i * Math.PI / 10), y = d.ship.deckAt(x, z, c.y), far = Math.hypot(x - w.x, z - w.z) + 0.3 * r;
            if (far >= near || y != y || Math.abs(y - floor) > 1.2) continue;
            V3 p = d.out(new V3(x, y + 0.05, z));
            if (Matter.hits(own, p) || Matter.hits(on, p)) continue;
            near = far; best = p;
        }
        return best == null ? null : Matter.v(best);
    }

    /** Height of the deck at a place of the world, NaN beside it. */
    public double y(double x, double z) {
        double h = last;
        for (int i = 0; i < 3; i++) {
            V3 p = q.inv(new V3(x - at.x, h, z - at.z));
            double d = ship.deckAt(p.x, p.z, storey);
            if (d != d) return d;
            h += d - p.y;
        }
        last = h;
        return at.y + h;
    }

    /** A point of the world in the frame of the ship, and the other way round. */
    public V3 in(V3 p) { return q.inv(p.sub(at)); }
    public V3 out(V3 p) { return at.add(q.rot(p)); }
    Quat pose() { return q; }

    /** Under the deck: on a lift that is not all the way up, or in the hangar. */
    public boolean below() { return ship.spec().carrier && storey < ShipEntity.TOP; }
    /**
     * The hangar has walls, and a shaft has sides: a machine that would go through them stays in and loses the speed it had that way.
     * Worked out in the frame of the ship, for whoever moves the machine.
     */
    void walls(Heavy h) {
        V3 c = in(h.rigid().pos); int i = ShipEntity.liftAt(c.x, c.z, 0); double[] g = ShipEntity.HANGAR;
        boolean shaft = i >= 0 && ship.lift[i] > 0 && ship.lift[i] < 0.985 && c.y > ship.liftTop(i) - 1.5;
        if (!shaft && (c.y > g[3] || !ship.under(c))) return;
        double[] r = ship.room(h); double x0, x1, z0, z1, dx = 0, dy = 0, dz = 0;
        if (shaft) { double[] l = ShipEntity.LIFTS[i]; x0 = l[0] + 0.05; x1 = l[1] + 0.6; z0 = l[2] + 0.05; z1 = l[3] - 0.05; }
        else {
            x0 = g[0] + 0.15; x1 = g[1] - 0.15; z0 = g[4] + 0.15; z1 = g[5] - 0.15;
            for (int k = 0; k < 2; k++) {
                double[] l = ShipEntity.LIFTS[k];
                if (r[5] < l[2] || r[2] > l[3]) continue;
                // beside a lift: over its platform when that is down, short of the pit when it is not
                if (ship.lift[k] >= 0.985) { if (r[2] > l[2] - 0.3 && r[5] < l[3] + 0.3 || c.x < g[1] - 1) x1 = l[1] + 0.6; } else if (c.x < l[0]) x1 = l[0] - 0.05;
            }
        }
        if (r[3] - r[0] < x1 - x0) { if (r[0] < x0) dx = x0 - r[0]; else if (r[3] > x1) dx = x1 - r[3]; } else dx = ((x0 + x1) - (r[0] + r[3])) / 2;
        if (r[5] - r[2] < z1 - z0) { if (r[2] < z0) dz = z0 - r[2]; else if (r[5] > z1) dz = z1 - r[5]; } else dz = ((z0 + z1) - (r[2] + r[5])) / 2;
        if (!shaft && r[4] > g[3] && i < 0) dy = Math.max(-0.5, g[3] - r[4]);
        if (dx == 0 && dy == 0 && dz == 0) return;
        double most = 0.35; dx = Math.max(-most, Math.min(most, dx)); dz = Math.max(-most, Math.min(most, dz));
        var m = h.rigid(); m.pos = m.pos.add(q.rot(new V3(dx, dy, dz)));
        V3 v = q.inv(m.vel); m.vel = q.rot(new V3(dx * v.x < 0 ? 0 : v.x, dy * v.y < 0 ? 0 : v.y, dz * v.z < 0 ? 0 : v.z));
    }
    // ================================================================== the carrier: up and away, down and stop
    /** Slope of the ski jump at a place along the hull. */
    private double slope(double z) { V3 a = new V3(LANE, 0, z); double d = ship.spec().deck.applyAsDouble(a.x, z - 0.4) - ship.spec().deck.applyAsDouble(a.x, z + 0.4); return d == d ? Math.atan(d / 0.8) : 0; }

    /** In the box in front of the blast shields, nose to the bow. */
    public boolean loaded(AircraftEntity a) {
        if (!ship.spec().carrier || !a.st.onGround || a.airframe().span > 30 || storey < ShipEntity.TOP) return false;
        V3 p = in(a.st.pos), f = q.inv(a.st.q.forward());
        return p.z < START && p.z > -20 && Math.abs(Math.abs(p.x) - LANE) < 3.6 && -f.z > 0.96;
    }

    /**
     * For a machine that stands on the carrier and not on a catapult: the way to the nearer one. Nothing on the steel tells a newcomer where
     * the shuttle takes hold, so his instruments do.
     * @return how far the nearer rail is, where it lies from his nose (radians, to the right is more), whether his nose is to the bow already,
     * and whether a catapult can throw this machine at all; null on a ship that has none
     */
    public double[] way(AircraftEntity a) {
        if (!ship.spec().carrier || below()) return null;
        V3 p = in(a.st.pos), f = q.inv(a.st.q.forward());
        double x = (p.x < 0 ? -LANE : LANE) - p.x, z = Math.max(-16, Math.min(START - 4, p.z)) - p.z, fl = Math.max(1e-6, Math.hypot(f.x, f.z));
        return new double[]{Math.hypot(x, z), Math.atan2(f.x / fl * z - f.z / fl * x, f.x / fl * x + f.z / fl * z), -f.z > 0.96 ? 1 : 0, a.airframe().span > 30 ? 0 : 1};
    }

    /**
     * One tick on the shuttle: the machine is carried along the rail and over the jump, nothing else acts on it. The speeds are those in the
     * frame of the ship. @return false when it has let go
     */
    boolean shuttle(AircraftEntity a, double dt) {
        var s = a.st;
        V3 p = in(s.pos), f = q.inv(s.q.forward());
        if (a.cat < 0) {
            if (!loaded(a) || a.ctl.throttle < 0.95 || a.ctl.brake || s.engine < 1 || s.vel.len() > 14) return false;
            a.cat = Math.max(0, s.vel.len());
            a.catUp = p.y - ship.spec().deck.applyAsDouble(p.x, p.z);
            a.catPitch = Math.asin(Math.max(-0.4, Math.min(0.4, f.y)));
        }
        double end = a.airframe().tailWheel() ? 42 : 88;
        a.cat = Math.min(end, a.cat + end * end / (2 * 84) * dt);
        double t = slope(p.z), z = p.z - Math.cos(t) * a.cat * dt, x = p.x + (Math.signum(p.x) * LANE - p.x) * Math.min(1, 4 * dt);
        double d = ship.spec().deck.applyAsDouble(x, z);
        boolean gone = z < BOW || d != d;
        if (gone) d = ship.spec().deck.applyAsDouble(x, BOW + 0.1) + (BOW - z) * Math.tan(slope(BOW + 0.6));
        t = slope(Math.max(z, BOW + 0.6));
        s.pos = out(new V3(x, d + a.catUp, z));
        s.vel = q.rot(new V3(0, Math.sin(t), -Math.cos(t))).mul(a.cat);
        s.q = q.mul(Quat.axisAngle(new V3(1, 0, 0), t + a.catPitch)).normalize();
        s.omega = V3.ZERO;
        s.onGround = !gone;
        s.vsiPrev = s.vel.y;
        if (gone) { a.cat = -1; a.launched = 60; }
        return true;
    }

    /** The hook has caught a wire: the machine comes to a stop before the deck ends, however fast it was. */
    void wires(AircraftEntity a, double dt) {
        var s = a.st;
        V3 p = in(s.pos), v = q.inv(s.vel);
        double run = Math.hypot(v.x, v.z);
        if (a.wire == 0) {
            if (a.held > 0) { a.held--; s.vel = new V3(0, Math.min(0, s.vel.y), 0); return; }
            boolean down = s.strut[1] > 0 || s.strut[2] > 0;
            if (!ship.spec().carrier || !down || s.gear < 0.9 || run < 14 || p.z > 79 || v.z > -0.75 * run || a.airframe().span > 30 || a.launched > 0 || a.flown <= 0) return;      // only what has just come down: a run along the deck to take off is nobody's to stop
            // past the wires, still fast, and the throttle closed: this is no take-off run, he has landed long. The net across the deck stops him before the bow
            if (p.z < 10) { if (p.z < -40 || a.ctl.throttle > 0.4) return; a.wire = Math.min(140, run * run / (2 * Math.max(8, p.z + 48))); a.netted = 60; return; }       // it stands before the deck begins to rise to the bow
            a.wire = Math.min(95, run * run / (2 * Math.max(20, p.z + 8)));
        }
        double k = Math.max(0, run - a.wire * dt) / Math.max(1e-6, run);
        s.vel = q.rot(new V3(v.x * k * (1 - 1.5 * dt), Math.min(0, v.y), v.z * k));
        s.omega = s.omega.mul(1 - Math.min(1, 6 * dt));
        if (run * k < 0.6) { a.wire = 0; a.held = 25; }
    }

    // ================================================================== the way back: what the pilot is told
    /** Twice a second everybody who flies hears where the nearest carrier of his side is and how it moves. */
    static void call(ShipEntity s, ServerLevel l) {
        V3 t = Ship.at(s.st, TOUCH), f = s.st.q.forward();
        float yaw = (float) (Math.atan2(-f.x, -f.z) + ANGLE);
        for (ServerPlayer p : l.players()) {
            if (!(p.getVehicle() instanceof AircraftEntity a) || a.getControllingPassenger() != p || a.distanceToSqr(s) > 7000.0 * 7000.0) continue;
            String side = Sides.of(s);
            if (side != null && Sides.hostile(side, p)) continue;
            ServerPlayNetworking.send(p, new ModNetwork.DeckCue(s.getId(), t.x, t.y, t.z, yaw, (float) s.st.vel.x, (float) s.st.vel.z));
        }
    }

    // ================================================================== a machine set down on the deck
    /** Somebody stands on the deck with a machine in his hand. @return true if it has been put there */
    static boolean put(ServerPlayer p, ShipEntity s, Vec3 where) {
        ItemStack k = p.getMainHandItem();
        if (!sets(k)) return false;
        double a = Math.toRadians(p.getYRot()), y0;
        Deck d = new Deck(s);
        V3 at = new V3(where.x - Math.sin(a) * 3, 0, where.z + Math.cos(a) * 3);
        y0 = d.y(at.x, at.z);
        if (y0 != y0) { at = new V3(where.x, 0, where.z); y0 = d.y(at.x, at.z); }
        if (y0 != y0) return false;
        Entity e = k.getItem() instanceof com.monolith.f35b.item.AircraftItem i ? i.put(p.level(), p, at.x, y0, at.z) : k.getItem() instanceof com.monolith.f35b.item.HeliItem h ? h.put(p.level(), p, at.x, y0, at.z)
                : k.getItem() instanceof com.monolith.f35b.item.PickupItem c ? c.put(p.level(), p, at.x, y0, at.z) : null;
        if (e == null) return false;
        if (!p.hasInfiniteMaterials()) k.shrink(1);
        p.swing(InteractionHand.MAIN_HAND, true);
        return true;
    }
    static boolean sets(ItemStack k) { return k.getItem() instanceof com.monolith.f35b.item.AircraftItem || k.getItem() instanceof com.monolith.f35b.item.HeliItem || k.getItem() instanceof com.monolith.f35b.item.PickupItem; }
    static boolean sets(Player p, Heavy h) { return h instanceof ShipEntity s && s.spec().deck != null && sets(p.getMainHandItem()); }
}
