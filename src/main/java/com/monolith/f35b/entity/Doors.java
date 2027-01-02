package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.life.Evac;
import com.monolith.f35b.physics.Boots;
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
    public static final int SEAT = 0, FULL = 1, FAR = 2, RAMP = 3, LADDER = 4, THING = 5, NONE = 6, LOAD = 7, UNLOAD = 8, TRUNK = 9, LIFT = 10, PULL = 11;
    public static final double REACH = 5;
    /** @param n metres to the nearest seat, or 1 for a ramp that is down */
    public record Act(int what, int n, int seat) {
        public Act(int what, int n) { this(what, n, -1); }
    }
    /** A place is meant if the eye passes this close to the head of whoever would sit there. */
    public static final double NEAR = 0.75;

    private Doors() { }

    /** Where people sit, in the world, first the one who drives. */
    private static List<V3> seats(Heavy h) {
        List<V3> l = new ArrayList<>();
        if (h instanceof AircraftEntity a) { V3 p = Matter.v(a.position()); for (int i = 0; i < a.places(); i++) l.add(p.add(a.st.q.rot(a.seat(i)))); }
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
        return p.isSecondaryUseActive() || Deck.sets(p, h) || com.monolith.f35b.garage.Garage.tool(s) || s.is(MonolithF35B.ROPE_ITEM) || s.is(Items.TNT) || com.monolith.f35b.ammo.Rounds.of(s) != null || s.is(Items.BONE_MEAL) && h instanceof AircraftEntity || s.is(Items.COAL_BLOCK) && h instanceof AircraftEntity || s.is(Items.BREAD) && h instanceof HeliEntity || s.is(Items.IRON_INGOT) && h instanceof PickupEntity;
    }

    // ------------------------------------------------------------------ which place the hand means
    public static int places(Heavy h) { return h instanceof Seats.Host t ? t.seats().count() : h instanceof PickupEntity t ? t.spec.seats.length : 0; }
    /** A player can have it: it is empty, or a soldier sits there who can move over. */
    public static boolean vacant(Heavy h, int i) {
        if (h instanceof PickupEntity t) return t.in(i) == null;
        if (!(h instanceof Seats.Host t)) return false;
        Entity o = t.seats().in(i);
        return o == null || !(o instanceof Player) && !t.seats().full();
    }
    public static boolean empty(Heavy h, int i) { return h instanceof PickupEntity c ? c.in(i) == null : h instanceof Seats.Host t && t.seats().in(i) == null; }
    public static V3 place(Heavy h, int i) { return h instanceof Seats.Host t ? t.place(i) : h instanceof PickupEntity t ? t.place(i) : null; }
    /** End of the translation key of a place. */
    public static String placeName(Heavy h, int i) {
        if (h instanceof Seats.Host t) return t.seatName(i);
        if (h instanceof PickupEntity t) { int k = t.spec.seats[i].kind(); return k == com.monolith.f35b.physics.Pickup.DRIVER ? "wheel" : k == com.monolith.f35b.physics.Pickup.GUNNER ? "gunner" : k == com.monolith.f35b.physics.Pickup.BED ? "rider" : "passenger"; }
        return "rider";
    }
    /**
     * The place somebody on foot means: the free one whose head his eye passes closest to, the nearer one of two in a line;
     * looking at none in particular he gets the first that is free, as before. -1 if there is none.
     */
    public static int pick(Heavy h, Vec3 eye, Vec3 look) {
        int n = places(h), first = -1, any = -1, best = -1;
        double score = 1e9;
        Vec3 l = look.normalize();
        for (int i = 0; i < n; i++) {
            if (!vacant(h, i)) continue;
            if (any < 0) any = i;
            if (first < 0 && empty(h, i)) first = i;
            V3 s = place(h, i);
            if (s == null) continue;
            Vec3 d = new Vec3(s.x - eye.x, s.y - eye.y, s.z - eye.z);
            double t = d.dot(l);
            if (t < 0.15 || t > REACH + 4) continue;
            double off = d.subtract(l.scale(t)).length();
            if (off > NEAR) continue;
            double sc = off + 0.3 * t;
            if (sc < score) { score = sc; best = i; }
        }
        return best >= 0 ? best : first >= 0 ? first : any;
    }

    /** A machine and a place in it that the eye rests on although the hand finds no hull there: through a window, over the edge of a hatch. */
    public record Soft(Heavy h, int seat) { }
    /** How close the eye passes to the head of a place that is free, and how far off that is; null if it is not meant. */
    private static double[] meant(Heavy h, int i, Vec3 eye, Vec3 l, double near) {
        V3 s = place(h, i);
        if (s == null || !vacant(h, i)) return null;
        Vec3 d = new Vec3(s.x - eye.x, s.y - eye.y, s.z - eye.z);
        double t = d.dot(l);
        if (t < 0.15 || t > REACH) return null;
        double off = d.subtract(l.scale(t)).length();
        return off > near ? null : new double[]{off, t};
    }
    public static Soft soft(net.minecraft.world.level.Level level, Player p, Vec3 eye, Vec3 look) {
        if (p.isPassenger() || p.isSpectator() || p.isSecondaryUseActive() || Evac.brings(p)) return null;
        Vec3 l = look.normalize();
        Soft best = null;
        double score = 1e9;
        for (Entity e : level.getEntities(p, new net.minecraft.world.phys.AABB(eye, eye).inflate(REACH + 14), x -> x instanceof Heavy && (x instanceof Seats.Host || x instanceof PickupEntity) && x.isAlive() && !(x instanceof WreckEntity))) {
            Heavy h = (Heavy) e;
            if (ship(h) && !Matter.aboard(p, h) || thing(h, p) || !free(h)) continue;
            for (int i = 0, n = places(h); i < n; i++) {
                double[] m = meant(h, i, eye, l, NEAR * 0.8);
                if (m != null && m[0] + 0.3 * m[1] < score) { score = m[0] + 0.3 * m[1]; best = new Soft(h, i); }
            }
        }
        return best;
    }
    /** Server: somebody takes a place he has looked at without touching the hull. */
    public static void take(ServerPlayer p, int id, int seat, V3 eyeIn) {
        if (p.isPassenger() || p.isSpectator() || com.monolith.f35b.life.Life.down(p) || !(p.level() instanceof ServerLevel l) || !(l.getEntity(id) instanceof Heavy h)) return;
        Entity e = h.self();
        if (!e.isAlive() || e instanceof WreckEntity || seat < 0 || seat >= places(h) || !free(h) || ship(h) && !Matter.aboard(p, h)) return;
        Vec3[] seen = seen(p, h, new V3(0, 0, 1), eyeIn);
        if (seen == null) return;
        Vec3 eye = seen[0];
        V3 s = place(h, seat);
        if (s == null || !vacant(h, seat) || eye.distanceTo(new Vec3(s.x, s.y, s.z)) > REACH + 3) return;      // the machine may be a step ahead on this side; the eye is not asked again
        var wall = l.clip(new net.minecraft.world.level.ClipContext(eye, new Vec3(s.x, s.y, s.z), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS) return;
        Seats.wish(p, e, seat);
        InteractionResult r = UseEntityCallback.EVENT.invoker().interact(p, l, InteractionHand.MAIN_HAND, e, null);
        if (r == InteractionResult.PASS) p.interactOn(e, InteractionHand.MAIN_HAND);
    }

    public static Act ask(Matter.Hit hit, Player p) { return ask(hit, p, p.getEyePosition(), p.getLookAngle()); }
    /** eye: where his eyes are for the side that asks; the server takes the word of his own screen for it, the machine may have flown on meanwhile. */
    public static Act ask(Matter.Hit hit, Player p, Vec3 eye, Vec3 look) {
        Heavy h = hit.h();
        Entity e = h.self();
        if (e instanceof WreckEntity || !e.isAlive()) return new Act(NONE, 0);
        if (Evac.brings(p)) return new Act(LOAD, Evac.bed(h) >= 0 || h instanceof PickupEntity t && t.berth() ? 1 : 0);                 // with a wounded man on his hands
        if (Evac.takes(p, h)) return new Act(UNLOAD, 0);
        int tied = com.monolith.f35b.act.Captive.meant(h, p, hit.where(), eye, look); if (tied >= 0) return new Act(PULL, 0, tied);          // the door a tied man sits behind: he is taken out
        if (thing(h, p)) return new Act(THING, 0);
        if (h instanceof PickupEntity t && Boots.of(t.spec.id) instanceof Boots.Boot b && b.reached(hit.form().body().in(Matter.v(eye)), hit.at()) && com.monolith.f35b.garage.Keys.open(p, e)) return new Act(TRUNK, t.berth() ? 1 : 0);      // the lid; a locked car is a locked car on every side
        Hold hold = h instanceof Holder c ? c.hold() : null;
        V3 at = hit.at();
        if (h instanceof ShipEntity t && t.spec().carrier && Matter.aboard(p, h)) {                                          // a hand on the post of a lift, or on the platform one stands on
            int n = hit.group().name.startsWith("lift") ? hit.group().name.charAt(4) - '0' : -1;
            for (double[] o : ShipEntity.POSTS) if (at.sub(new V3(o[1], o[2], o[3])).lenSq() < 1.1) n = (int) o[0];
            if (n >= 0) return new Act(LIFT, t.lift[n] > 0.001 && t.lift[n] < 0.999 ? 2 : t.lift[n] > 0.5 ? 1 : 0, n);
        }
        double low = hit.form().hull.groups.get("body").lo;
        boolean in = false;
        if (hold != null) {
            V3 me = h.rigid().q.inv(Matter.v(eye.add(0, -p.getEyeHeight(), 0)).sub(Matter.v(e.position())));
            in = Math.abs(me.x) < hold.half() + 0.4 && me.y > hold.floor() - 0.6 && me.y < hold.floor() + hold.head() && (me.z - hold.edge()) * hold.out() < 0.5;
            boolean lip = !hit.group().name.equals("body") || Math.abs(at.x) < hold.half() + 1.6 && Math.abs(at.z - hold.edge()) < 3.2 && at.y < low + 7;
            if (lip && ramp(h)) return new Act(RAMP, down(h) ? 1 : 0);
        }
        List<V3> s = seats(h);
        double near = 1e9;
        V3 w = Matter.v(hit.where());
        boolean on = ship(h) && Matter.aboard(p, h), roof = on && h instanceof ShipEntity t && t.spec().carrier && roofed(h, hit.form(), p);
        for (V3 q : s) if (!roof || Math.abs(q.y - p.getY() - 1) < 2.6) near = Math.min(near, Math.hypot(q.x - w.x, q.z - w.z));
        if (s.isEmpty()) near = 0;
        if (in) { double deep = hold.berth()[0].z; for (V3 b : hold.berth()) deep = hold.out() > 0 ? Math.min(deep, b.z) : Math.max(deep, b.z); if (hold.out() > 0 && at.z < deep + 1.5 || hold.out() < 0 && at.z < hold.edge() + 9) near = 0; }      // the door to the flight deck
        if (ship(h) && hit.form().hull.reach > 14 && !Matter.aboard(p, h)) return new Act(LADDER, 0);            // up on deck first, the bridge is there
        if (near <= zone(hit.form())) { boolean free = free(h); return new Act(free ? SEAT : FULL, (int) near, free ? pick(h, eye, look) : -1); }
        return new Act(on ? NONE : FAR, (int) Math.ceil(near));
    }
    /** He stands in a room of the ship, with one of her floors over his head. */
    private static boolean roofed(Heavy h, Matter.Form f, Player p) { V3 me = f.body().in(Matter.v(p.position())); double t = f.hull.groups.get("body").top(me.x, me.z, 1e9); return !Double.isNaN(t) && t > me.y + 1.9; }
    private static boolean free(Heavy h) {
        if (h instanceof Seats.Host t) return !t.seats().full();
        int n = h.self().getPassengers().size();
        if (h.self().getFirstPassenger() instanceof SoldierEntity) n--;
        if (h instanceof PickupEntity t) return !t.full();
        return n < 4;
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
            double top = h instanceof ShipEntity t ? t.spec().stand : 14;
            List<V3> s = seats(h);
            V3 from = b.in(s.get(0)), best = null;
            if (h instanceof ShipEntity t && t.spec().carrier) for (double r = 0.5; r < 3; r += 0.25) for (int i = 0; i < 16; i++) {
                double x = from.x + r * Math.sin(i * Math.PI / 8), z = from.z + r * Math.cos(i * Math.PI / 8), y = g.top(x, z, from.y - 0.9);
                if (Double.isNaN(y) || y < from.y - 1.9 || g.overlaps(new double[]{x - 0.32, y + 0.05, z - 0.32, x + 0.32, y + 1.85, z + 0.32})) continue;
                return Matter.v(b.out(new V3(x, y + 0.05, z)));
            }
            // out on the open deck first: a man who leaves the bridge is not put into a room of the island or of the hull that has no door. Only a ship that has no open deck at all lets him stand under a roof.
            for (int pass = 0; pass < 2 && best == null; pass++) {
                double near = 1e9;
                for (double r = 0.5; r < (pass == 0 ? 40 : 26) && r < near + 1; r += 0.5) for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12, x = from.x + r * Math.cos(a), z = from.z + r * Math.sin(a), y = g.top(x, z, Math.min(top, from.y + 0.6));
                    if (Double.isNaN(y) || y < 0.4) continue;
                    if (pass == 0 && !open(g, x, y, z)) continue;
                    double d = r + Math.max(0, top - 2.5 - y) * (top < 14 ? 1 : 0);
                    if (d < near && !g.overlaps(new double[]{x - 0.35, y + 0.05, z - 0.35, x + 0.35, y + 1.9, z + 0.35})) { near = d; best = new V3(x, y + 0.05, z); }
                }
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
    /** Nothing of the hull over a man who stands there, nor over the ground a step around him: the open deck. */
    private static boolean open(Hull.Group g, double x, double y, double z) {
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) { double t = g.top(x + i * 0.45, z + k * 0.45, 1e9); if (!Double.isNaN(t) && t > y + 0.6) return false; }
        return true;
    }
    private static boolean standing(Heavy h) {
        if (h instanceof AircraftEntity a) return a.vis[AircraftEntity.STRUT_L] > 0 || a.vis[AircraftEntity.STRUT_R] > 0;
        return !(h instanceof HeliEntity t) || t.vis[HeliEntity.STRUT] > 0 || t.vis[HeliEntity.STRUT + 1] > 0 || t.vis[HeliEntity.STRUT + 2] > 0;
    }

    /** A lift of the carrier is called: it goes, or whoever called hears what is in the way. */
    public static void lift(ServerPlayer p, ShipEntity t, int n) {
        String why = t.callLift(n);
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.monolith_f35b.lift_" + (why != null ? why : t.low[n] ? "goes_down" : "goes_up")), true);
    }
    /** Over the platform of which lift a machine stands, and on which ship: for the one who sits in it. Null if on none. */
    public record Lifted(ShipEntity ship, int n) { }
    public static Lifted lifted(Heavy h) {
        if (h == null || h instanceof ShipEntity || h.rigid().vel.sub(h.solid().deck() == null ? V3.ZERO : h.solid().deck().ship.st.vel).len() > 2.5) return null;
        Deck d = Deck.under(h.self().level(), Matter.v(h.self().position()));
        if (d == null || !d.ship.spec().carrier) return null;
        V3 c = d.in(Matter.v(h.self().position())); int n = ShipEntity.liftAt(c.x, c.z, -1);
        return n < 0 || c.y > d.ship.liftTop(n) + 7 || c.y < d.ship.liftTop(n) ? null : new Lifted(d.ship, n);
    }
    /** The server's side of it. */
    /** Eyes and look as the machine sees them, put back into the world where the machine is on this side. Null if that is nowhere near the man. */
    private static Vec3[] seen(ServerPlayer p, Heavy h, V3 lookIn, V3 eyeIn) {
        if (!Double.isFinite(lookIn.x + lookIn.y + lookIn.z + eyeIn.x + eyeIn.y + eyeIn.z) || lookIn.lenSq() < 0.25) return null;
        V3 l = h.rigid().q.rot(lookIn), o = h.rigid().q.rot(eyeIn);
        Vec3 eye = h.self().position().add(o.x, o.y, o.z);
        return eye.distanceTo(p.getEyePosition()) > 30 ? null : new Vec3[]{eye, new Vec3(l.x, l.y, l.z).normalize()};
    }
    /** A blow with the hand on the hull, wherever it lands. The game itself looks for a machine only about its middle: the nose and the tail of a long one could neither be struck nor put away. */
    public static void strike(ServerPlayer p, int id, V3 lookIn, V3 eyeIn) {
        if (p.isPassenger() || p.isSpectator() || com.monolith.f35b.life.Life.down(p) || !(p.level() instanceof ServerLevel l) || !(l.getEntity(id) instanceof Heavy h)) return;
        Vec3[] s = seen(p, h, lookIn, eyeIn);
        if (s == null || Matter.ray(Matter.form(h), s[0], s[0].add(s[1].scale(p.entityInteractionRange() + 2))) == null) return;
        if (p.hasInfiniteMaterials() && !p.isShiftKeyDown() && !(h instanceof WreckEntity)) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.monolith_f35b.hull_remove"), true);
        p.resetLastActionTime(); p.attack(h.self());
    }
    /** Nobody in it, neither in a seat nor in its boot. */
    private static boolean empty(Entity e) { return e.getPassengers().isEmpty(); }
    private static void away(Entity e) { if (e instanceof PickupEntity t) t.discardWithCargo(); else e.discard(); }
    /** The staff puts away the machine it looks at. What is told to whoever asked. */
    public static String remove(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(); Matter.Hit h = Matter.ray(p.level(), eye, eye.add(p.getLookAngle().scale(120)), p.getVehicle());
        if (h == null) return null; Entity e = h.h().self(); String n = e.getName().getString(); if (!empty(e)) return "в машине люди, не тронул: " + n; away(e); return "убрано: " + n;
    }
    /** Every empty machine and every wreck within so many blocks. */
    public static int clear(ServerLevel l, Vec3 at, double far) {
        int n = 0; for (Heavy h : Solid.all(l)) { Entity e = h.self(); if (e.isRemoved() || e.position().distanceTo(at) > far || !empty(e)) continue; away(e); n++; } return n;
    }
    public static void use(ServerPlayer p, int id, V3 lookIn, V3 eyeIn) {
        if (p.isPassenger() || p.isSpectator() || com.monolith.f35b.life.Life.down(p) || !(p.level() instanceof ServerLevel l) || !(l.getEntity(id) instanceof Heavy h)) return;
        Entity e = h.self();
        Vec3[] s = seen(p, h, lookIn, eyeIn);
        if (s == null) return;
        Vec3 eye = s[0], look = s[1];
        Matter.Form f = Matter.form(h);
        // on this side the machine may be a step ahead or behind: look a little farther than the player did
        Matter.Hit hit = Matter.ray(f, eye, eye.add(look.normalize().scale(REACH + 2)));
        if (hit == null) return;
        // the pocket computer held against the hull, wherever: a launcher is tied to it, anything else is locked or opened. Nobody boards with it in his hand.
        if (p.getMainHandItem().is(com.monolith.f35b.os.OsBlocks.PDA)) { if (!(h instanceof WreckEntity)) UseEntityCallback.EVENT.invoker().interact(p, l, InteractionHand.MAIN_HAND, e, null); return; }
        Act a = ask(hit, p, eye, look.normalize());
        switch (a.what) {
            case THING, SEAT -> {
                if (a.what == THING && Deck.sets(p, h)) { Deck.put(p, (ShipEntity) h, hit.where()); return; }
                Seats.wish(p, e, a.what == SEAT ? a.seat : -1);
                InteractionResult r = UseEntityCallback.EVENT.invoker().interact(p, l, InteractionHand.MAIN_HAND, e, null);
                if (r == InteractionResult.PASS) r = p.interactOn(e, InteractionHand.MAIN_HAND);
                if (r == InteractionResult.PASS && a.what == THING && p.isSecondaryUseActive() && !(h instanceof PickupEntity) && Trunks.has(h) && !Trunks.orders(h)) Trunks.open(p, h);
            }
            case TRUNK -> Trunks.hand(p, (PickupEntity) h);
            case LIFT -> lift(p, (ShipEntity) h, a.seat);
            case LOAD -> Evac.load(p, h);
            case UNLOAD -> Evac.unload(p, h);
            case PULL -> { if (com.monolith.f35b.act.Captive.who(h, a.seat) instanceof ServerPlayer o) com.monolith.f35b.act.Captive.pull(p, o); }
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
