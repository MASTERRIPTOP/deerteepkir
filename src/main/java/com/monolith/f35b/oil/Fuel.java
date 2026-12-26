package com.monolith.f35b.oil;

import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.entity.Solid;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * The tank of a vehicle. Everything that drives, sails or flies on a rotor keeps a share from 0 to 1 here; aircraft have had kilograms
 * of their own from the beginning and are only read. The server counts, the crew is told once a second.
 */
public final class Fuel {
    public static final int NONE = 0, GASOLINE = 1, DIESEL = 2, KEROSENE = 3, /* a battery: nothing is poured into it, it fills up while the machine stands */ CHARGE = 4;
    public static final String[] NAMES = {"", "gasoline", "diesel", "kerosene", "charge"};
    /** Blocks that count as one kilometre of the range in the data sheet. */
    public static final double KM = 20;
    public static final int OK = 0, FULL = 1, WRONG = 2, BUSY = 3;

    private final Entity e;
    private double left = 1, x, z;
    private boolean moved;

    public Fuel(Entity e) { this.e = e; }

    public static int kind(Entity e) {
        if (e instanceof AircraftEntity || e instanceof HeliEntity || e instanceof LunEntity) return KEROSENE;
        if (e instanceof PickupEntity p) return p.spec.id.equals("motylek") ? CHARGE : p.spec.mass > 6000 ? DIESEL : GASOLINE;
        if (e instanceof ShipEntity s) return s.spec().lever ? DIESEL : GASOLINE;
        return e instanceof TankEntity || e instanceof RigEntity || e instanceof TruckEntity ? DIESEL : NONE;
    }
    /** Kilometres on a full tank; 0 for aircraft, which burn by the throttle. */
    public static int range(Entity e) {
        if (e instanceof RigEntity r) return r.spec.range;
        if (e instanceof TankEntity) return 500;
        if (e instanceof TruckEntity) return 480;
        if (e instanceof PickupEntity p) return p.spec.mass > 6000 ? 800 : p.spec.mass > 120 ? 600 : p.spec.mass < 50 ? 90 : kind(e) == CHARGE ? 120 : 240;
        if (e instanceof HeliEntity) return 600;
        if (e instanceof LunEntity) return 2000;
        if (e instanceof ShipEntity s) return s.spec().lever ? 3000 : 200;
        return 0;
    }
    /** Canisters from empty to full. */
    public static int cans(Entity e) {
        if (e instanceof AircraftEntity a) return (int) Math.max(3, Math.min(20, Math.round(a.airframe().fuelMax / 2600)));
        if (e instanceof PickupEntity p) return p.spec.mass > 6000 ? 4 : p.spec.mass > 120 ? 2 : 1;
        if (e instanceof ShipEntity s) return s.spec().lever ? 12 : 1;
        return e instanceof LunEntity ? 14 : e instanceof RigEntity ? 6 : 5;
    }

    public double left() { return e instanceof AircraftEntity a ? a.st.fuel / a.airframe().fuelMax : left; }
    public void set(double v) {
        v = Math.max(0, Math.min(1, v));
        if (e instanceof AircraftEntity a) a.st.fuel = v * a.airframe().fuelMax; else left = v;
    }
    public boolean empty() { return left <= 0 && !(e instanceof AircraftEntity) && kind(e) != NONE; }

    /** Server, every tick. */
    public void tick() {
        if (e instanceof AircraftEntity || kind(e) == NONE) return;
        double d = moved ? Math.min(12, Math.hypot(e.getX() - x, e.getZ() - z)) : 0;
        x = e.getX(); z = e.getZ(); moved = true;
        if (kind(e) == CHARGE && d < 0.005) left = Math.min(1, left + 1.0 / 3600);               // three minutes at the kerb and it is full
        if (!(e.getControllingPassenger() instanceof Player p)) return;
        if (!p.hasInfiniteMaterials()) left = Math.max(0, left - d / (range(e) * KM) - (e instanceof HeliEntity ? 1.0 / 48000 : 1.0 / 96000));
        else if (left < 1 && d < 0.01) left = Math.min(1, left + 0.01);              // the ground crew of a creative player
        if (e.tickCount % 20 == 0) tell();
    }

    public void tell() { for (Entity p : e.getPassengers()) if (p instanceof ServerPlayer s) ServerPlayNetworking.send(s, new ModNetwork.FuelState(e.getId(), (float) left())); }

    /** One canister into the tank. */
    public static int pour(Entity e, int kind) {
        if (!(e instanceof Heavy h) || kind(e) == NONE) return WRONG;
        if (kind(e) != kind) return WRONG;
        if (e instanceof AircraftEntity a && !a.st.onGround) return BUSY;
        Fuel f = h.solid().fuel;
        if (f.left() > 0.985) return FULL;
        f.set(f.left() + 1.0 / cans(e));
        if (e instanceof AircraftEntity a) a.vis[AircraftEntity.FUEL] = (float) a.st.fuel;
        f.tell();
        return OK;
    }

    /** One canister out of the tank. */
    public static void draw(Entity e) { if (!(e instanceof Heavy h)) return; Fuel f = h.solid().fuel; f.set(f.left() - 1.0 / cans(e)); if (e instanceof AircraftEntity a) a.vis[AircraftEntity.FUEL] = (float) a.st.fuel; f.tell(); }

    /** Everything that stands near a filling station, for as long as the stock lasts. Returns how many canisters went. */
    public static int round(ServerLevel l, Entity from, double far, int kind, int stock) {
        int used = 0;
        for (Entity e : l.getEntities(from, from.getBoundingBox().inflate(far), q -> q instanceof Heavy && kind(q) == kind))
            while (used < stock && ((Heavy) e).solid().fuel.left() < 1 - 0.35 / cans(e) && pour(e, kind) == OK) used++;
        return used;
    }
}
