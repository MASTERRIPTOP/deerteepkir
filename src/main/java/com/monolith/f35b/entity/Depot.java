package com.monolith.f35b.entity;

import net.minecraft.world.entity.Entity;

/** What a workshop does to a machine that stands next to it. */
public final class Depot {
    /** Beats out dents worth k and sees to the tyres; true if there was anything to do. */
    public static boolean mend(Entity e, float k) { return Wheels.mend(e) | Tracks.mend(e) | dents(e, k); }
    /** The hull alone. */
    public static boolean dents(Entity e, float k) {
        if (e instanceof PickupEntity p) { if (p.vis[PickupEntity.DAMAGE] <= 0) return false; p.vis[PickupEntity.DAMAGE] = Math.max(0, p.vis[PickupEntity.DAMAGE] - k * 1.5f); }
        else if (e instanceof TankEntity t) { if (t.damage <= 0) return false; t.damage = Math.max(0, t.damage - k); }
        else if (e instanceof TruckEntity t) { if (t.damage <= 0) return false; t.damage = Math.max(0, t.damage - k * 1.5); }
        else if (e instanceof RigEntity t) { if (t.damage <= 0) return false; t.damage = Math.max(0, t.damage - k); }
        else if (e instanceof HeliEntity t) { if (t.damage <= 0 || !t.st.onGround) return false; t.damage = Math.max(0, t.damage - k); }
        else if (e instanceof AircraftEntity t) { if (t.st.damage <= 0 || !t.st.onGround) return false; t.st.damage = Math.max(0, t.st.damage - k); }
        else if (e instanceof ShipEntity t) { if (t.damage <= 0) return false; t.damage = Math.max(0, t.damage - k * (t.spec().lever ? 0.2 : 0.8)); }
        else if (e instanceof LunEntity t) { if (t.damage <= 0) return false; t.damage = Math.max(0, t.damage - k * 0.4); }
        else return false;
        return true;
    }

    /** Hands up a load of ammunition and fuel; true if any was taken. */
    static boolean supply(Entity e) {
        if (e instanceof Heavy h && !(e instanceof AircraftEntity) && h.solid().fuel.left() < 0.98 && com.monolith.f35b.oil.Fuel.kind(e) != 0) h.solid().fuel.set(h.solid().fuel.left() + 0.05);
        if (e instanceof PickupEntity p) {
            if (p.vis[PickupEntity.SPARE] >= p.spec.spare) return false;
            p.vis[PickupEntity.SPARE] = (int) Math.min(p.spec.spare, p.vis[PickupEntity.SPARE] + Math.max(1, p.spec.spare / 20f));
        } else if (e instanceof TankEntity t) { if (!t.wantsAmmo()) return false; t.resupply(); }
        else if (e instanceof RigEntity t) { if (t.reload > 0) { t.reload = Math.max(0.05, t.reload - 1); return true; } return false; }
        else if (e instanceof TruckEntity t) { if (t.reload > 0) { t.reload = Math.max(0.05, t.reload - 1); return true; } return false; }
        else if (e instanceof HeliEntity t) {
            boolean any = false;
            for (int i = 0; i < 3; i++) if (t.ammo[i] < t.spec().max[i]) { t.ammo[i] = Math.min(t.spec().max[i], t.ammo[i] + Math.max(1, t.spec().crate[i] / 2)); any = true; }
            if (t.flares < t.spec().flares) { t.flares++; any = true; }
            return any && t.st.onGround;
        } else if (e instanceof AircraftEntity t) {
            if (!t.st.onGround) return false;
            boolean any = false;
            for (int i = 0; i < 3; i++) if (t.ammo[i] < t.arms()[i].max()) { t.ammo[i] = Math.min(t.arms()[i].max(), t.ammo[i] + Math.max(1, t.arms()[i].max() / 12)); any = true; }
            if (t.getControllingPassenger() == null && t.st.fuel < t.airframe().fuelMax) { t.st.fuel = Math.min(t.airframe().fuelMax, t.st.fuel + t.airframe().fuelMax * 0.04); any = true; }
            return any;
        } else return false;
        return true;
    }

    private Depot() { }
}
