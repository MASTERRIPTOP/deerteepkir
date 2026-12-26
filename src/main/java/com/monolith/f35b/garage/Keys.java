package com.monolith.f35b.garage;

import com.mojang.serialization.Codec;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Glass;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Remote;
import com.monolith.f35b.entity.WreckEntity;
import com.monolith.f35b.os.OsBlocks;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.suit.Livery;
import com.monolith.f35b.suit.Staff;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Locks and alarms. The owner shuts his machine from the pocket computer or by touching it with one; strangers then stay outside until they reach through a broken window
 * or work long enough with a crowbar. An alarm shouts as soon as somebody lays hands on a machine that is shut, and its owner hears of it wherever he is.
 */
public final class Keys {
    /** Whose key fits, who may in with him, and an a when an alarm is fitted; nothing on a machine that stands open to everybody. */
    public static final AttachmentType<String> TYPE = AttachmentRegistry.create(MonolithF35B.id("lock"), b -> b.persistent(Codec.STRING).syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all()));
    /** For everybody, for its owner alone, for him and his country. */
    public static final int OPEN = 0, MINE = 1, LAND = 2;
    /** Ticks an alarm shouts; before its owner is told again. */
    private static final int SHOUT = 500, AGAIN = 900;
    private static final Map<UUID, Long> RINGS = new HashMap<>(), TOLD = new HashMap<>();
    private static final Map<ServerPlayer, Integer> TOUCHED = new WeakHashMap<>();

    public record Lock(String who, int mode, boolean alarm) {
        String text() { return who + "|" + mode + "|" + (alarm ? "a" : "-"); }
    }
    private static final Lock NONE = new Lock("", OPEN, false);

    private Keys() { }
    public static void init() {
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {                                      // launchers are tied to the computer by the same touch, see Guns: theirs are shut from the list
            if (!p.getItemInHand(hand).is(OsBlocks.PDA) || !(e instanceof Heavy) || e instanceof WreckEntity || e instanceof Remote r && r.remote() || p.isSpectator() || p.isPassenger()) return InteractionResult.PASS;
            if (p instanceof ServerPlayer sp && TOUCHED.getOrDefault(sp, -99) + 8 < sp.tickCount) { TOUCHED.put(sp, sp.tickCount); int m = of(e).mode; set(sp, e, m == OPEN ? MINE : m == MINE && !War.side(sp).isEmpty() ? LAND : OPEN); }
            return InteractionResult.SUCCESS;
        });
    }

    // ================================================================== state
    public static Lock of(Entity e) {
        String s = e.getAttached(TYPE);
        if (s == null) return NONE;
        String[] w = s.split("\\|");
        return w.length < 3 || w[1].length() != 1 ? NONE : new Lock(w[0], Math.max(0, Math.min(2, w[1].charAt(0) - '0')), w[2].equals("a"));
    }
    private static void write(Entity e, Lock k) { if (k.mode == OPEN && !k.alarm) e.removeAttached(TYPE); else e.setAttached(TYPE, k.text()); }
    /** Whether he may get in; the other side of the wire does not know who is of which country and says no for him. */
    public static boolean open(Player p, Entity e) {
        Lock k = of(e);
        if (k.mode == OPEN || k.who.equals(p.getStringUUID())) return true;
        if (!(p instanceof ServerPlayer s)) return false;
        String land = k.mode == LAND ? War.side(s) : "";
        return !land.isEmpty() && land.equals(War.landOf(k.who)) || s.isCreative() && Staff.commander(s);
    }
    /** Whose it is: who holds the key, who put it down, who has driven it last. */
    private static boolean his(ServerPlayer p, Entity e) {
        Lock k = of(e);
        if (!k.who.isEmpty()) return k.who.equals(p.getStringUUID());
        UUID o = e.getAttached(Livery.OWNER);
        return o != null ? o.equals(p.getUUID()) : e.getControllingPassenger() == p || OsServer.keeps(p, e);
    }
    private static void say(Player p, String k, Object... a) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.lock_" + k, a), true); }

    // ================================================================== the owner
    public static boolean set(ServerPlayer p, Entity e, int mode) {
        if (!his(p, e)) { say(p, "foreign"); return false; }
        if (mode == LAND && War.side(p).isEmpty()) mode = MINE;
        write(e, new Lock(p.getStringUUID(), mode, of(e).alarm)); RINGS.remove(e.getUUID());
        e.level().playSound(null, e.blockPosition(), mode == OPEN ? MonolithF35B.SND_CAR_UNLOCK : MonolithF35B.SND_CAR_LOCK, SoundSource.PLAYERS, 0.9f, 1f); wink(e, mode == OPEN ? 1 : 2);
        say(p, mode == OPEN ? "opened" : mode == MINE ? "mine" : "land", e.getName());
        return true;
    }
    /** So that he finds it in the yard. */
    public static void honk(Entity e) { e.level().playSound(null, e.blockPosition(), MonolithF35B.SND_HORN, SoundSource.PLAYERS, 1.6f, 1.05f); wink(e, 3); }
    /** An alarm goes in; false: it is not his. */
    static boolean fit(ServerPlayer p, Entity e) { if (!his(p, e)) return false; Lock k = of(e); write(e, new Lock(p.getStringUUID(), k.mode, true)); return true; }
    /** After some minutes a thief has made it his own. */
    public static void taken(Entity e, UUID thief) { e.removeAttached(TYPE); e.removeAttached(com.monolith.f35b.os.Bazaar.TYPE); e.setAttached(Livery.OWNER, thief); RINGS.remove(e.getUUID()); }

    /** Sold: the keys and the alarm go along with it, and what was shut stays shut, for its new owner alone. */
    public static void sold(Entity e, UUID to) { Lock k = of(e); write(e, new Lock(to.toString(), k.mode == OPEN ? OPEN : MINE, k.alarm)); e.setAttached(Livery.OWNER, to); RINGS.remove(e.getUUID()); wink(e, 1); }

    // ================================================================== everybody else
    /** Somebody wants in and may not: through a broken window he reaches the knob, otherwise the handle rattles. */
    public static void refuse(ServerPlayer p, Entity e) {
        if (Glass.out((Heavy) e) > 0 && !War.safe(e.level(), e.blockPosition())) { stir(e, p); force(e); say(p, "window"); return; }
        e.level().playSound(null, e.blockPosition(), SoundEvents.CHEST_LOCKED, SoundSource.PLAYERS, 0.8f, 1.2f);
        say(p, Glass.thin((Heavy) e) ? "shut_glass" : "shut");
    }
    /** The lock gives way; the alarm goes on shouting. */
    static void force(Entity e) { Lock k = of(e); write(e, new Lock(k.who, OPEN, k.alarm)); }
    /** Somebody lays hands on it: breaks a window, cuts a tyre, puts a crowbar to the door. */
    public static void stir(Entity e, Entity by) {
        Lock k = of(e);
        if (!k.alarm || k.mode == OPEN || !(e.level() instanceof ServerLevel l) || by instanceof Player q && open(q, e)) return;
        long now = l.getGameTime(); UUID id = e.getUUID();
        RINGS.put(id, now + SHOUT);
        if (now - TOLD.getOrDefault(id, -99999L) < AGAIN && now >= TOLD.get(id)) return;
        TOLD.put(id, now); OsServer.burglar(k.who, e, by);
    }
    /** Every tick on the server. */
    public static void tick(Heavy h) {
        Entity e = h.self();
        if (WINKS.isEmpty() && RINGS.isEmpty()) return;
        Integer w = WINKS.get(e.getUUID()); Long till = RINGS.get(e.getUUID());
        if (w == null && till == null) return;
        long now = e.level().getGameTime();
        if (till != null) {
            if (now >= till || till - now > SHOUT) { RINGS.remove(e.getUUID()); light(e, false); }
            else { if (now % 20 == 0) e.level().playSound(null, e.getX(), e.getY() + 1, e.getZ(), MonolithF35B.SND_CAR_ALARM, SoundSource.PLAYERS, 2.4f, 1f); light(e, now / 6 % 2 == 0); }
        } else if (now % 5 == 0) { light(e, w % 2 == 0); if (w <= 1) { WINKS.remove(e.getUUID()); light(e, false); } else WINKS.put(e.getUUID(), w - 1); }
    }
    private static final Map<UUID, Integer> WINKS = new HashMap<>();
    /** The lights wink, once for open and twice for shut. */
    private static void wink(Entity e, int n) { if (e instanceof PickupEntity c && c.vis[PickupEntity.LIGHTS] < 0.5f && !c.isVehicle()) WINKS.put(e.getUUID(), n * 2 + 1); }
    private static void light(Entity e, boolean on) { if (e instanceof PickupEntity c) c.vis[PickupEntity.LIGHTS] = on ? 1 : 0; }
}
