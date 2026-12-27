package com.monolith.f35b.entity;

import com.monolith.f35b.physics.V3;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The hook under a helicopter. One key lowers it onto whatever stands, lies or has sunk below: nobody has to dive with a cable in his hand.
 * A load too heavy for one helicopter takes a second hook from a second one, and the two carry it between them.
 */
public final class Sling {
    private Sling() { }
    /** The longest cable, how far to the side the hook may be swung, and the least height above the load. */
    public static final double REACH = 45, SIDE = 26, CLEAR = 3;
    /** Of its own weight a helicopter lifts this much more and still climbs. */
    public static final double SPARE = 0.7;

    public static double tons(Heavy h) { return h.hullShape().mass() / 1000; }
    public static double lifts(Heavy heli) { return tons(heli) * SPARE; }

    /** What the hook would take, or null. Both sides ask: the pilot is shown it before he presses the key. */
    public static Entity under(Entity heli, Level l) {
        if (!(heli instanceof Heavy me)) return null;
        V3 from = RopeEntity.world(me, RopeEntity.BELLY); Entity best = null; double near = 1e9;
        for (Entity e : l.getEntities(heli, new AABB(from.x - 60, from.y - REACH - 12, from.z - 60, from.x + 60, from.y, from.z + 60), e -> e instanceof Heavy && !(e instanceof HeliEntity o && o.getControllingPassenger() != null) && !e.isRemoved())) {
            Heavy h = (Heavy) e;
            if (h.solid().lashed() || !free(h)) continue;
            V3 to = RopeEntity.world(h, RopeEntity.ROOF); double side = Math.hypot(to.x - from.x, to.z - from.z), down = from.y - to.y;
            if (down < CLEAR || side > SIDE || Math.hypot(side, down) > REACH) continue;
            if (h.rigid().vel.sub(me.rigid().vel).len() > 9) continue;                        // it is going somewhere by itself
            if (side < near) { near = side; best = e; }
        }
        return best;
    }
    /** Nothing on it yet, or one cable that ends at another helicopter. */
    private static boolean free(Heavy h) {
        int n = h.solid().ropes();
        if (n == 0) return true;
        if (n > 1) return false;
        RopeEntity r = h.solid().rope(); Heavy o = r.end(0) == h ? r.end(1) : r.end(0);
        return o instanceof HeliEntity && r.code(r.end(0) == h ? 1 : 0) == RopeEntity.BELLY;
    }

    /** The pilot's key. True when it was his to answer: it took something, let something go, or found nothing. */
    public static boolean key(HeliEntity heli, Player p) {
        if (!(heli.level() instanceof ServerLevel l) || heli.getControllingPassenger() != p) return false;
        RopeEntity old = heli.solid().rope();
        if (old != null) { old.let(!old.winch); say(p, Component.translatable("hud.monolith_f35b.sling_off")); return true; }
        // on the ground the key belongs to the hold. The server is not told whether the wheels touch: it measures
        double clear = heli.getY() - heli.spec().cg - l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(heli.getX()), (int) Math.floor(heli.getZ()));
        if (clear < 2 && heli.rigid().vel.len() < 2) return false;
        Entity e = under(heli, l);
        RopeEntity r = e == null ? null : RopeEntity.link(l, heli, (Heavy) e, REACH + 2, true);
        if (r == null) { say(p, Component.translatable("hud.monolith_f35b.sling_none", (int) REACH)); return true; }
        r.winch = true;                                                                  // it goes back on its drum, it is not an item
        if (e instanceof WreckEntity w) w.hauler = p.getUUID();
        Heavy h = (Heavy) e; double load = tons(h), can = lifts(heli); boolean two = h.solid().ropes() > 1;
        Component name = e.getType().getDescription();
        if (two) say(p, Component.translatable("hud.monolith_f35b.sling_two", name, Math.round(load)));
        else if (load > can) say(p, Component.translatable("hud.monolith_f35b.sling_heavy", name, Math.round(load), Math.round(can)));
        else say(p, Component.translatable("hud.monolith_f35b.sling_on", name, Math.round(load)));
        return true;
    }
    private static void say(Player p, Component c) { p.displayClientMessage(c, true); }
}
