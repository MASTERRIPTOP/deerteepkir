package com.monolith.world;

import com.monolith.world.core.Geo;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.levelgen.Heightmap;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who is let into the Citadel: whoever has a key of the Monolith, whoever has put one into its locks this season, their countrymen and the countries allied with
 * theirs, and whoever sits in one machine with such a man. Anybody else is told so, has a few seconds to turn round, and is set down outside, with what he rides.
 */
public final class Pass {
    private Pass() { }
    /** How far from its middle the Citadel begins: the beaches with their guns and teeth, a little way out from the walls. And how high over its ground its sky ends. */
    static final int HU = 566, HV = 626, SKY = 96;
    /** Half seconds somebody has to go by himself, the first time and when he comes back at once. */
    private static final int GRACE = 18, AGAIN = 8;
    private static final Map<UUID, int[]> IN = new HashMap<>();         // {half seconds inside, the tick he was last put out at}
    private static Method friends, idOf; private static boolean looked;

    static boolean on() { return Conf.now.citadel_by_key && Locks.need() > 0; }
    static void forget() { IN.clear(); }
    private static Site citadel() { for (Site s : Planet.get().layout.sites) if (s.type.equals("citadel")) return s; return null; }
    /** Is this place inside the Citadel? */
    static boolean in(Site s, double x, double y, double z) { double dx = Geo.delta(s.x, x), dz = Geo.delta(s.z, z); return Math.abs(s.lu(dx, dz)) <= HU && Math.abs(s.lv(dx, dz)) <= HV && y < s.y + SKY; }

    /** The question to the MONOLITH mod: are these two of one country, or of two that are allied? Without it only the man himself counts. */
    private static boolean friends(String a, UUID b) {
        if (!looked) { looked = true; try { Class<?> w = Class.forName("com.monolith.f35b.war.War"); friends = w.getMethod("friends", UUID.class, UUID.class); idOf = w.getMethod("uuidOf", String.class); } catch (ReflectiveOperationException | LinkageError e) { friends = null; } }
        if (friends == null) return false; try { return (Boolean) friends.invoke(null, UUID.fromString(a), b); } catch (ReflectiveOperationException | RuntimeException e) { return false; }
    }
    private static String id(String name) { friends("00000000-0000-0000-0000-000000000000", new UUID(0, 1)); if (idOf == null || name.isEmpty()) return null; try { return (String) idOf.invoke(null, name); } catch (ReflectiveOperationException | RuntimeException e) { return null; } }

    /** Whether he may go in by himself: a key in his bag, or one of his in the locks. */
    private static boolean holds(ServerPlayer p) { if (Events.bits(p) != 0 || State.now.brought.containsKey(p.getStringUUID())) return true; for (String n : State.now.lockBy) if (!n.isEmpty() && n.equals(p.getGameProfile().name())) return true; return false; }
    static boolean may(ServerPlayer p) {
        if (!on() || p.isSpectator() || Peace.staff(p) || holds(p)) return true;
        for (Entity e : p.getRootVehicle().getIndirectPassengers()) if (e instanceof ServerPlayer o && o != p && holds(o)) return true;
        Set<String> who = new HashSet<>(State.now.holders.keySet()); who.addAll(State.now.brought.keySet()); for (String n : State.now.lockBy) { String q = id(n); if (q != null) who.add(q); }
        for (String a : who) if (friends(a, p.getUUID())) return true; return false;
    }

    /** Every half second. */
    static void tick(MinecraftServer s, ServerLevel l) {
        if (s.getTickCount() % 10 != 4) return;
        // who has a key: a man who has gone away with one in his bag still has it
        if (s.getTickCount() % 20 == 4) for (ServerPlayer p : s.getPlayerList().getPlayers()) { String id = p.getStringUUID(); if (Events.bits(p) != 0) { if (!p.getGameProfile().name().equals(State.now.holders.put(id, p.getGameProfile().name()))) State.dirty = true; } else if (State.now.holders.remove(id) != null) State.dirty = true; }
        Site c = on() ? citadel() : null; if (c == null) { IN.clear(); return; } int now = s.getTickCount();
        for (ServerPlayer p : l.players()) {
            if (!p.isAlive() || !in(c, p.getX(), p.getY(), p.getZ())) { int[] q = IN.get(p.getUUID()); if (q != null) { q[0] = 0; if (now - q[1] > 1200) IN.remove(p.getUUID()); } continue; }
            if (may(p)) { IN.remove(p.getUUID()); continue; }
            int[] q = IN.computeIfAbsent(p.getUUID(), k -> new int[]{0, -100000}); int most = now - q[1] < 600 ? AGAIN : GRACE; q[0]++;
            if (q[0] == 1) warn(l, p, most / 2); else if (q[0] < most) p.displayClientMessage(Component.literal("Цитадель закрыта: уходи, осталось " + Math.max(1, (most - q[0] + 1) / 2) + " с").withColor(0xE8605A), true);
            else { q[0] = 0; q[1] = now; out(l, c, p); }
        }
    }
    private static void warn(ServerLevel l, ServerPlayer p, int seconds) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 60, 15)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("вход с ключом Монолита и союзникам того, у кого он есть").withColor(0xF4F4F0))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("ЦИТАДЕЛЬ ЗАКРЫТА").withColor(0xE8605A)));
        p.sendSystemMessage(Component.literal("Цитадель пускает тех, у кого есть ключ Монолита, и их союзников. Ключ лежит в бункере, когда тот открыт: /mw season. Через " + seconds + " с тебя вынесет за ограду.").withColor(0xF0B04A));
        l.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3f, 0.8f);
    }
    /** Over the nearest edge, or over the one he is making for when he is fast: with what he rides, on the ground or the water there, and as high as he was when he flies. */
    private static void out(ServerLevel l, Site c, ServerPlayer p) {
        Entity e = p.getRootVehicle(); double dx = Geo.delta(c.x, e.getX()), dz = Geo.delta(c.z, e.getZ()); int u = c.lu(dx, dz), v = c.lv(dx, dz), side = 0; int[] far = {HU - u, HU + u, HV - v, HV + v}; for (int i = 1; i < 4; i++) if (far[i] < far[side]) side = i;
        int room = 14 + (int) Math.ceil(e.getBbWidth()); if (side == 0) u = HU + room; else if (side == 1) u = -HU - room; else if (side == 2) v = HV + room; else v = -HV - room;
        int x = c.wx(u, v), z = c.wz(u, v); l.getChunk(x >> 4, z >> 4); double top = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), under = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, e.getBlockX(), e.getBlockZ()), y = e != p && e.getY() > under + 4 ? Math.max(e.getY(), top + 12) : top + (e == p ? 0 : 0.6);
        if (e != p) e.teleportTo(l, x + 0.5, y, z + 0.5, Relative.union(Relative.DELTA, Relative.ROTATION), 0f, 0f, false); else { p.teleportTo(l, x + 0.5, y, z + 0.5, Set.of(), p.getYRot(), p.getXRot(), true); p.fallDistance = 0; }
        for (Entity q : e.getIndirectPassengers()) if (q instanceof ServerPlayer o) { Ward.known(o); told(o); } if (e == p) { Ward.known(p); told(p); }
    }
    private static void told(ServerPlayer p) { p.displayClientMessage(Component.literal("Ты за оградой Цитадели. Войти можно с ключом Монолита или вместе с союзником, у которого он есть.").withColor(0xF0B04A), false); }
    /** For the staff: who is let in, and by what right. */
    static String state() {
        if (!on()) return "Цитадель открыта для всех" + (Conf.now.citadel_by_key ? ": ключи не нужны (vault_keys 0)" : " (citadel_by_key выключен)");
        StringBuilder b = new StringBuilder("В Цитадель пускает с ключом.\nКлючи у: ").append(State.now.holders.isEmpty() ? "никого" : String.join(", ", State.now.holders.values())); Set<String> put = new java.util.TreeSet<>(State.now.brought.values()); for (String n : State.now.lockBy) if (!n.isEmpty()) put.add(n);
        return b.append("\nВставили: ").append(put.isEmpty() ? "никто" : String.join(", ", put)).append("\nИх страны и союзники проходят тоже").toString();
    }
}
