package com.monolith.f35b.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Who belongs to whom. A side is a word: "enemy" for the hostile garrisons, "p:uuid" for a player and everybody who serves him. */
public final class Sides {
    public static final String ENEMY = "enemy";

    public static String player(Entity p) { return "p:" + p.getUUID(); }

    /** Null for things nobody owns: an empty tank, a pig. */
    public static String of(Entity e) {
        if (e == null) return null;
        if (e instanceof SoldierEntity s) return s.yield > 0 ? null : s.side;
        if (e instanceof GarrisonEntity g) return g.side();
        if (e instanceof DroneEntity d) return d.side();
        if (e instanceof AirPostEntity a) return a.side();
        if (e instanceof Player) return player(e);
        if (e instanceof PickupEntity p) return p.getControllingPassenger() != null ? of(p.getControllingPassenger()) : of(p.getFirstPassenger());
        if (e instanceof MonolithVehicle) return of(e.getControllingPassenger());
        return null;
    }

    /** Under a working cloak. */
    public static boolean hidden(Entity e) { return e instanceof PrigovorEntity p && p.hidden(); }

    public static boolean hostile(String me, Entity e) {
        if (hidden(e)) return false;
        if (e instanceof Enemy) return true;
        String t = of(e);
        return me != null && t != null && !t.equals(me) && (t.equals(ENEMY) || me.equals(ENEMY));
    }

    /** One of the game's own creatures: a zombie, a cow, a bat, an armour stand. Seekers, radars and fuses pass them by: those are for machines, players and soldiers. */
    public static boolean mob(Entity e) { return e instanceof LivingEntity && !(e instanceof Player) && !(e instanceof SoldierEntity); }

    /** Something an anti-aircraft missile can follow. */
    public static boolean air(Entity e) {
        return e instanceof DroneEntity d ? d.flying() : e instanceof AircraftEntity a ? !a.st.onGround : e instanceof HeliEntity && !grounded(e);
    }
    /** Something an anti-tank missile is made for. Slow helicopters count too. */
    public static boolean armour(Entity e) {
        return !hidden(e) && (e instanceof LunEntity || e instanceof ShipEntity || e instanceof TankEntity || e instanceof TruckEntity || e instanceof RigEntity || e instanceof PickupEntity || e instanceof HeliEntity || e instanceof AircraftEntity a && a.st.onGround);
    }
    private static boolean grounded(Entity e) {
        for (int i = 1; i <= 4; i++) if (!e.level().getBlockState(e.blockPosition().below(i)).isAir()) return true;
        return false;
    }

    private Sides() { }
}
