package com.monolith.f35b.relic;

import com.monolith.f35b.Fx;
import com.monolith.f35b.os.OsServer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Two short pictures: all the keys are in one hand, and the vault opens. Whoever is to see the first one sees it when nobody has touched him for a while and he stands on
 * his feet, so nobody dies of it, and nobody hides in it: only for its few seconds nothing can hurt him, and a key or a tap ends it at once.
 */
public final class Scenes {
    private record Wait(CompoundTag t, long since) { }
    private static final int LONG = 170, CALM = 160;
    private static final Map<UUID, Wait> WAITS = new HashMap<>();
    /** Who sits in the picture, until which tick of the server; and when somebody was last hit. */
    private static final Map<UUID, Integer> IN = new HashMap<>(), HIT = new HashMap<>();
    private Scenes() { }

    static void init() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, s, a) -> !(e instanceof ServerPlayer p) || !inside(p) || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, s, a, b, blocked) -> { if (e instanceof ServerPlayer p) HIT.put(p.getUUID(), p.level().getServer().getTickCount()); if (s.getEntity() instanceof ServerPlayer p) HIT.put(p.getUUID(), p.level().getServer().getTickCount()); });
        ServerTickEvents.END_SERVER_TICK.register(Scenes::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { IN.remove(h.player.getUUID()); HIT.remove(h.player.getUUID()); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { WAITS.clear(); IN.clear(); HIT.clear(); });
    }
    public static boolean inside(ServerPlayer p) { Integer t = IN.get(p.getUUID()); return t != null && p.level().getServer().getTickCount() < t; }
    /** He has had enough of it, or it is over. */
    public static void done(ServerPlayer p) { IN.remove(p.getUUID()); }

    /** @param have the keys he brings together, as bits  @param need how many the vault asks for  @param at where they go in */
    public static void keys(ServerPlayer p, int have, int need, int x, int y, int z) {
        CompoundTag t = new CompoundTag(); t.putString("k", "keys"); t.putInt("have", have & 15); t.putInt("need", need); t.putInt("x", x); t.putInt("y", y); t.putInt("z", z); WAITS.put(p.getUUID(), new Wait(t, System.currentTimeMillis()));
    }
    /** The vault opens: for everybody who is near enough to have the land there. */
    public static int vault(ServerLevel l, Vec3 door, double reach, CompoundTag t) {
        t.putString("k", "vault"); int n = 0; for (ServerPlayer p : l.players()) if (!p.isSpectator() && p.isAlive() && p.position().distanceTo(door) < reach) { start(p, t); n++; } return n;
    }
    /** Somebody makes his entrance: whoever is near and sees him sees it as a film does, and nobody is hurt while it runs. @return for how many it plays */
    public static int entrance(ServerLevel l, Entity who, String name, float yaw, double reach, int ticks) {
        CompoundTag t = new CompoundTag(); t.putInt("k", 1); t.putString("who", name); t.putInt("id", who.getId()); t.putDouble("x", who.getX()); t.putDouble("y", who.getY()); t.putDouble("z", who.getZ()); t.putFloat("yaw", yaw); int n = 0;
        for (ServerPlayer p : l.players()) if (p.isAlive() && !p.isSpectator() && !p.isPassenger() && p.distanceTo(who) < reach && p.hasLineOfSight(who)) { IN.put(p.getUUID(), l.getServer().getTickCount() + ticks); OsServer.tell(p, "scene", t); n++; } return n;
    }
    /** Nobody has touched him for a while. */
    public static boolean calm(ServerPlayer p) { Integer hit = HIT.get(p.getUUID()); return hit == null || p.level().getServer().getTickCount() - hit > CALM; }
    /** He sits in another picture for so many ticks, and nothing hurts him there. */
    public static void watch(ServerPlayer p, int ticks) { IN.put(p.getUUID(), p.level().getServer().getTickCount() + ticks); }
    private static void start(ServerPlayer p, CompoundTag t) { IN.put(p.getUUID(), p.level().getServer().getTickCount() + LONG); OsServer.tell(p, "relic.scene", t); }

    private static void tick(MinecraftServer s) {
        int now = s.getTickCount(); if (now % 5 == 2) IN.values().removeIf(t -> t <= now); if (WAITS.isEmpty() || now % 10 != 4) return;
        for (Iterator<Map.Entry<UUID, Wait>> i = WAITS.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next(); if (System.currentTimeMillis() - e.getValue().since > 1_800_000L) { i.remove(); continue; } ServerPlayer p = s.getPlayerList().getPlayer(e.getKey()); if (p == null || !p.isAlive() || p.isSpectator() || p.isPassenger() || !p.onGround() || p.isInWater()) continue;
            Integer hit = HIT.get(p.getUUID()); if (hit != null && now - hit < CALM || p.containerMenu != p.inventoryMenu) continue; ServerLevel l = p.level(); boolean foe = false;
            for (Entity o : l.getEntities(p, p.getBoundingBox().inflate(14, 6, 14), o -> o.isAlive() && (o instanceof Monster || o instanceof com.monolith.f35b.entity.SoldierEntity m && m.raider()))) { foe = true; break; } if (foe) continue;
            i.remove(); start(p, e.getValue().t);
            // the others see that something has happened there
            l.sendParticles(Fx.SOUL, p.getX(), p.getY() + 1, p.getZ(), 80, 0.9, 1.1, 0.9, 0.06); l.playSound(p, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2f, 0.8f);
        }
    }
}
