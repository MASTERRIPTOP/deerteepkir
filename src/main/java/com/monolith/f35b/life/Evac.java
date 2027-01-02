package com.monolith.f35b.life;

import com.monolith.f35b.entity.Doors;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.garage.Keys;
import com.monolith.f35b.physics.Pickup;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A wounded man goes by car. Whoever drags him lays a hand on a hull, and he is put into a free place in the back: there his time runs half as fast.
 * In an ambulance it stands still, and its crew dresses him on the way and gets him up; it does the same, slower, for the wounded around it while it stands.
 * Sneaking, with an empty hand on the hull, somebody lifts him out again.
 */
public final class Evac {
    /** The player at this screen drags somebody right now: his server has said so. */
    public static volatile boolean pulling;
    /** How many seconds somebody has been looked after without a break, and when last; when a rescue of him was last paid for; who put him aboard. */
    private static final Map<UUID, int[]> CARE = new HashMap<>();
    private static final Map<UUID, Long> PAID = new HashMap<>();
    private static final Map<UUID, UUID> CARRIER = new HashMap<>();
    /** What the state pays for a man brought back to his feet; for the same man not more often than this. */
    public static final int REWARD = 150; private static final long AGAIN = 10 * 60_000L;

    private Evac() { }
    static void init() { ServerTickEvents.END_SERVER_TICK.register(s -> { if (s.getTickCount() % 20 == 11 && Life.server != null) tick(s); }); }
    static void forget() { CARE.clear(); PAID.clear(); CARRIER.clear(); }

    // ------------------------------------------------------------------ asked on both sides
    public static boolean brings(Player p) { return p instanceof ServerPlayer q ? Life.live(q).drag != null : p != null && p.level().isClientSide() && pulling; }
    public static boolean ambulance(Entity e) { return e instanceof PickupEntity t && t.spec.role == Pickup.HEAL; }
    /** A place without a job: neither the controls nor a gun, and not the pillion of a bike. */
    private static boolean idle(Heavy h, int i) {
        if (h instanceof PickupEntity t) { int k = t.spec.seats[i].kind(); return !t.spec.bike && k != Pickup.DRIVER && k != Pickup.GUNNER && !(i == 1 && t.spec.weapon != Pickup.NONE && t.spec.gunner() < 0); }
        return h instanceof Seats.Host t && t.seats().role(i) == Seats.RIDER;
    }
    /** The place for him, in an ambulance the one farthest back; -1 if there is none. */
    public static int bed(Heavy h) {
        int n = Doors.places(h); boolean back = ambulance(h.self());
        for (int k = 1; k < n; k++) { int i = back ? n - k : k; if (idle(h, i) && Doors.empty(h, i)) return i; }
        return -1;
    }
    /** Somebody who lies wounded in there, or null. */
    public static Player casualty(Heavy h) { for (Entity e : h.self().getPassengers()) if (e instanceof Player p && Life.down(p)) return p; return null; }
    public static boolean takes(Player p, Heavy h) { return p.isSecondaryUseActive() && p.getMainHandItem().isEmpty() && !Life.down(p) && !brings(p) && casualty(h) != null; }
    /** Felled where he sits, a man without a job stays in his place; one at the controls or at a gun slides out of it. */
    public static boolean stays(ServerPlayer p) { return p.getVehicle() instanceof Heavy h && (h instanceof PickupEntity t ? t.stowed(p) || idle(h, Math.max(0, t.seatOf(p))) : h instanceof Seats.Host s && s.seats().roleOf(p) == Seats.RIDER); }

    // ------------------------------------------------------------------ hands
    public static void load(ServerPlayer p, Heavy h) {
        Life.Live v = Life.live(p); Entity e = h.self(); if (v.drag == null) return;
        ServerPlayer o = v.drag.casualty(); if (o == null) { Life.drop(p); return; }
        if (!Keys.open(p, e)) { Keys.refuse(p, e); return; }
        int i = bed(h); boolean boot = i < 0 && h instanceof PickupEntity t && t.berth(); if (i < 0 && !boot) { Life.bar(p, "life.monolith_f35b.no_bed"); return; }      // no seat left: he is laid in the boot
        v.drag.discard(); v.drag = null; o.stopRiding(); if (!boot) Seats.wish(o, e, i);
        if (!(boot ? ((PickupEntity) h).stow(o) : o.startRiding(e, true, true))) return;
        CARRIER.put(o.getUUID(), p.getUUID()); Life.touched(o); live(p); Life.sound(p, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, .8f);
        Life.bar(p, ambulance(e) ? "life.monolith_f35b.loaded_care" : "life.monolith_f35b.loaded", o.getGameProfile().name());
        Life.bar(o, ambulance(e) ? "life.monolith_f35b.aboard_care" : "life.monolith_f35b.aboard");
    }
    /** His own client must hear at once that his hands are free. */
    private static void live(ServerPlayer p) { Life.live(p).fresh = true; }
    public static void unload(ServerPlayer p, Heavy h) {
        if (!(casualty(h) instanceof ServerPlayer o)) return;
        if (!Keys.open(p, h.self())) { Keys.refuse(p, h.self()); return; }
        Life.drag(p, o); Life.live(p).sneak = true; live(p);                                  // he sneaks already: that is not yet letting go
    }

    // ------------------------------------------------------------------ once a second
    private static void tick(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!(p.getVehicle() instanceof Heavy h) || !Life.on(p) || !Life.conf.wounds) continue;
            Body b = Life.body(p); boolean care = ambulance(h.self());
            if (b.down) { float gone = switch (b.worst()) { case Body.HEAVY -> 2.4f; case Body.MEDIUM -> 1.6f; case Body.LIGHT -> 1; default -> .5f; }; b.downLeft = Math.min(Life.conf.down_seconds, b.downLeft + gone * (care ? 1 : .5f)); }
            if (care) care(p, (PickupEntity) h, true);
        }
    }
    /** A second in the hands of the crew of an ambulance. */
    public static void care(ServerPlayer p, PickupEntity car, boolean aboard) {
        if (!Life.on(p) || !Life.conf.wounds) return;
        Body b = Life.body(p); boolean open = false; for (int z = Body.ARM_L; z < Body.ZONES; z++) open |= b.broken[z] && !b.splint[z];
        if (!b.down && !b.bleeding() && !open && b.blood > 97 && b.pain < 32) { CARE.remove(p.getUUID()); return; }
        int now = Life.server.getTickCount(); int[] c = CARE.computeIfAbsent(p.getUUID(), k -> new int[]{0, now}); if (now - c[1] > 70) c[0] = 0; c[0]++; c[1] = now;
        String what = "drip";
        if (b.bleeding()) { if (c[0] % (aboard ? 2 : 3) == 0) { b.bandage(); Life.sound(p, SoundEvents.WOOL_PLACE, .7f, 1); } what = "dress"; }
        else if (open && c[0] % 2 == 0) { b.set(); Life.sound(p, SoundEvents.LADDER_STEP, .7f, 1); what = "splint"; }
        b.pain = Math.max(0, b.pain - (aboard ? 5 : 3)); b.blood = Math.min(100, b.blood + (aboard ? 2 : 1));
        if (b.down && !b.bleeding() && c[0] >= (aboard ? 8 : 14)) { Life.rise(p, aboard ? 12 : 8); what = "up"; paid(car, p); }
        Life.bar(p, "life.monolith_f35b.care_" + what); Life.touched(p);
    }
    /** For the driver of the ambulance or for whoever brought him, if that is somebody else than the wounded himself. */
    private static void paid(PickupEntity car, ServerPlayer p) {
        UUID by = CARRIER.remove(p.getUUID()); ServerPlayer d = car.getControllingPassenger() instanceof ServerPlayer q && q != p ? q : by == null ? null : Life.server.getPlayerList().getPlayer(by);
        long now = System.currentTimeMillis(); if (d == null || d == p || now - PAID.getOrDefault(p.getUUID(), 0L) < AGAIN) return;
        PAID.put(p.getUUID(), now); War.give(d, REWARD); d.sendSystemMessage(net.minecraft.network.chat.Component.translatable("life.monolith_f35b.saved", p.getGameProfile().name(), REWARD));
    }
}
