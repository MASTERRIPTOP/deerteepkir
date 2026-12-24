package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.EkranoModel;
import com.monolith.f35b.physics.HeliModel;
import com.monolith.f35b.physics.Hull;
import com.monolith.f35b.physics.Ship;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** What a hand on a hull means, by the place it is laid on. The screen shows the same answer that the server acts on. */
public final class Doors {
    public static final int SEAT = 0, FULL = 1, FAR = 2, RAMP = 3, LADDER = 4, THING = 5, NONE = 6;
    public static final double REACH = 5;
    /** @param n metres to the nearest seat, or 1 for a ramp that is down */
    public record Act(int what, int n) { }

    private Doors() { }

    /** Where people sit, in the world, first the one who drives. */
    private static List<V3> seats(Heavy h) {
        List<V3> l = new ArrayList<>();
        if (h instanceof AircraftEntity a) { V3 p = Matter.v(a.position()); for (int i = 0; i < a.seats(); i++) l.add(p.add(a.st.q.rot(a.seat(i)))); }
        else if (h instanceof HeliEntity t) { l.add(HeliModel.at(t.st, t.spec().eye)); for (V3 s : t.spec().seats) l.add(HeliModel.at(t.st, s)); }
        else if (h instanceof ShipEntity t) for (V3 s : t.spec().seats) l.add(Ship.at(t.st, s));
        else if (h instanceof LunEntity t) for (int i = 0; i < 2; i++) l.add(EkranoModel.at(t.st, LunEntity.seat(i)));
        return l;
    }
    private static boolean ship(Heavy h) { return h instanceof ShipEntity || h instanceof LunEntity; }
    /** How far along the hull a seat can be reached from. */
    private static double zone(Matter.Form f) { double r = f.hull.reach; return r < 6 ? 99 : ship(f.h) ? r < 14 ? 6 : 10 : r < 16 ? 5.5 : 7.5; }

    /** Things that are meant for the machine itself. */
    private static boolean thing(Heavy h, Player p) {
        ItemStack s = p.getMainHandItem();
        return p.isSecondaryUseActive() || s.is(MonolithF35B.ROPE_ITEM) || s.is(Items.TNT) || s.is(Items.COAL_BLOCK) && h instanceof AircraftEntity || s.is(Items.BREAD) && h instanceof HeliEntity || s.is(Items.IRON_INGOT) && h instanceof PickupEntity;
    }

    public static Act ask(Matter.Hit hit, Player p) {
        Heavy h = hit.h();
        Entity e = h.self();
        if (e instanceof WreckEntity || !e.isAlive()) return new Act(NONE, 0);
        if (thing(h, p)) return new Act(THING, 0);
        Hold hold = h instanceof Holder c ? c.hold() : null;
        V3 at = hit.at();
        double low = hit.form().hull.groups.get("body").lo;
        boolean in = false;
        if (hold != null) {
            V3 me = h.rigid().q.inv(Matter.v(p.position()).sub(Matter.v(e.position())));
            in = Math.abs(me.x) < hold.half() + 0.4 && me.y > hold.floor() - 0.6 && me.y < hold.floor() + hold.head() && (me.z - hold.edge()) * hold.out() < 0.5;
            boolean lip = !hit.group().name.equals("body") || Math.abs(at.x) < hold.half() + 1.6 && Math.abs(at.z - hold.edge()) < 3.2 && at.y < low + 7;
            if (lip && ramp(h)) return new Act(RAMP, down(h) ? 1 : 0);
        }
        List<V3> s = seats(h);
        double near = 1e9;
        V3 w = Matter.v(hit.where());
        for (V3 q : s) near = Math.min(near, Math.hypot(q.x - w.x, q.z - w.z));
        if (s.isEmpty()) near = 0;
        if (in) { double deep = hold.berth()[0].z; for (V3 b : hold.berth()) deep = hold.out() > 0 ? Math.min(deep, b.z) : Math.max(deep, b.z); if (hold.out() > 0 && at.z < deep + 1.5 || hold.out() < 0 && at.z < hold.edge() + 9) near = 0; }      // the door to the flight deck
        if (ship(h) && hit.form().hull.reach > 14 && !Matter.aboard(p, h)) return new Act(LADDER, 0);            // up on deck first, the bridge is there
        if (near <= zone(hit.form())) return new Act(free(h) ? SEAT : FULL, (int) near);
        return new Act(FAR, (int) Math.ceil(near));
    }
    private static boolean free(Heavy h) {
        int n = h.self().getPassengers().size();
        if (h.self().getFirstPassenger() instanceof SoldierEntity) n--;
        if (h instanceof AircraftEntity a) return n < a.seats();
        if (h instanceof HeliEntity t) return n < t.seatsLeft();
        if (h instanceof ShipEntity t) return n < t.spec().seats.length;
        if (h instanceof RigEntity t) return n <= t.spec.mates.length;
        if (h instanceof PickupEntity t) return h.self().getPassengers().size() < t.spec.seats.length;
        if (h instanceof TruckEntity) return n <= 2;
        return h instanceof TankEntity ? n < 1 : n < 4;
    }

    /** Can be worked from outside: it stands, and nobody sits at the levers. */
    private static boolean ramp(Heavy h) {
        if (h.self().getControllingPassenger() instanceof Player) return false;
        if (h instanceof AircraftEntity a) return a.vis[AircraftEntity.STRUT_L] > 0 || a.vis[AircraftEntity.STRUT_R] > 0;
        if (h instanceof HeliEntity t) return t.vis[HeliEntity.STRUT] > 0 || t.vis[HeliEntity.STRUT + 1] > 0 || t.vis[HeliEntity.STRUT + 2] > 0;
        return h instanceof ShipEntity t && t.vis[ShipEntity.SINK] == 0 && t.spec().type == Ship.CUSHION;
    }
    private static boolean down(Heavy h) {
        return h instanceof AircraftEntity a ? a.vis[AircraftEntity.BAY] > 0.5f : h instanceof HeliEntity t ? t.vis[HeliEntity.CABIN] > 0.5f : h instanceof ShipEntity s && s.vis[ShipEntity.RAMP] > 0.5f;
    }

    /** Where somebody ends up who leaves his seat while there is no ground beside it: in the hold of an aircraft, on the deck of a ship. Null if he simply steps out. */
    public static Vec3 leave(Heavy h) {
        Matter.Form f = Matter.form(h);
        Entity e = h.self();
        if (f == null || f.now == null) return null;
        Hull.Pose b = new Hull.Pose(f.body().at().add(Matter.v(e.position()).sub(h.rigid().q.rot(new V3(0, Matter.up(h), 0))).sub(f.body().at())), h.rigid().q);
        Hull.Group g = f.hull.groups.get("body");
        if (ship(h) && !(h instanceof Holder c && c.hold() != null)) {
            double top = switch (f.id) { case "karakurt" -> 5.5; case "varshavyanka" -> 3.6; case "raptor" -> 2.4; case "jetski" -> 1; default -> 14; };
            List<V3> s = seats(h);
            V3 from = b.in(s.get(0)), best = null;
            double near = 1e9;
            for (double r = 0.5; r < 26 && r < near + 1; r += 0.5) for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12, x = from.x + r * Math.cos(a), z = from.z + r * Math.sin(a), y = g.top(x, z, Math.min(top, from.y + 0.6));
                if (Double.isNaN(y) || y < 0.4) continue;
                double d = r + Math.max(0, top - 2.5 - y) * (top < 14 ? 1 : 0);
                if (d < near && !g.overlaps(new double[]{x - 0.35, y + 0.05, z - 0.35, x + 0.35, y + 1.9, z + 0.35})) { near = d; best = new V3(x, y + 0.05, z); }
            }
            return best == null ? null : Matter.v(b.out(best));
        }
        Hold o = h instanceof Holder c ? c.hold() : null;
        if (o == null || !ship(h) && standing(h)) return null;
        if (ship(h)) return Matter.v(b.out(new V3(0, o.floor() + 0.06, -14)));
        double deep = o.berth()[0].z;
        for (V3 q : o.berth()) deep = o.out() > 0 ? Math.min(deep, q.z) : Math.max(deep, q.z);
        for (double in = 5.5; in > -6; in -= 0.5) {
            V3 p = new V3(0, o.floor() + Matter.up(h) + 0.05, deep - o.out() * in);
            if (!g.overlaps(new double[]{-0.35, p.y, p.z - 0.35, 0.35, p.y + 1.85, p.z + 0.35}) && !Double.isNaN(g.top(0, p.z, p.y + 0.2)) && g.top(0, p.z, p.y + 0.2) > p.y - 0.3) return Matter.v(b.out(p));
        }
        return null;
    }
    private static boolean standing(Heavy h) {
        if (h instanceof AircraftEntity a) return a.vis[AircraftEntity.STRUT_L] > 0 || a.vis[AircraftEntity.STRUT_R] > 0;
        return !(h instanceof HeliEntity t) || t.vis[HeliEntity.STRUT] > 0 || t.vis[HeliEntity.STRUT + 1] > 0 || t.vis[HeliEntity.STRUT + 2] > 0;
    }

    /** The server's side of it. */
    public static void use(ServerPlayer p, int id, Vec3 look) {
        if (p.isPassenger() || p.isSpectator() || !(p.level() instanceof ServerLevel l) || !(l.getEntity(id) instanceof Heavy h) || look.lengthSqr() < 0.5) return;
        Entity e = h.self();
        Vec3 eye = p.getEyePosition();
        Matter.Form f = Matter.form(h);
        // on this side the machine may be a step ahead or behind: look a little farther than the player did
        Matter.Hit hit = Matter.ray(f, eye, eye.add(look.normalize().scale(REACH + 2)));
        if (hit == null) return;
        Act a = ask(hit, p);
        switch (a.what) {
            case THING, SEAT -> {
                InteractionResult r = UseEntityCallback.EVENT.invoker().interact(p, l, InteractionHand.MAIN_HAND, e, null);
                if (r == InteractionResult.PASS) p.interactOn(e, InteractionHand.MAIN_HAND);
            }
            case RAMP -> {
                if (h instanceof AircraftEntity t) t.rampAsked = a.n == 0;
                else if (h instanceof HeliEntity t) t.rampAsked(a.n == 0);
                else if (h instanceof ShipEntity t) t.rampOpen = a.n == 0;
                l.playSound(null, hit.where().x, hit.where().y, hit.where().z, MonolithF35B.SND_RAMP, SoundSource.BLOCKS, 1f, 1f);
            }
            case LADDER -> {
                Vec3 d = deck(hit, p);
                if (d == null) return;
                p.teleportTo(d.x, d.y, d.z);
                p.resetFallDistance();
                l.playSound(null, d.x, d.y, d.z, SoundEvents.LADDER_STEP, SoundSource.PLAYERS, 1f, 0.8f);
            }
            default -> { }
        }
    }
    /** The nearest place on the deck where a man can stand, going inboard from the hand on the hull. */
    private static Vec3 deck(Matter.Hit hit, Player p) {
        Hull.Group g = hit.form().hull.groups.get("body");
        Hull.Pose b = hit.form().body();
        double side = -Math.signum(hit.at().x), ship = hit.form().hull.reach > 20 ? 12 : 3.5;
        for (double in = 0.5; in < 7; in += 0.25) {
            double x = hit.at().x + side * in, z = hit.at().z * (1 - in * 0.02), last = -99;
            for (double up = 0; up <= ship; up += 0.3) {
                double y = g.top(x, z, hit.at().y + up);
                if (Double.isNaN(y) || y < hit.at().y - 0.4 || y == last) continue;
                last = y;
                V3 w = b.out(new V3(x, y + 0.05, z));
                if (!Hull.inside(g, b, w, 0.3, 1.8)) return new Vec3(w.x, w.y, w.z);
            }
        }
        return null;
    }
}
