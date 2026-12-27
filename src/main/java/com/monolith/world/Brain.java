package com.monolith.world;

import com.monolith.world.core.Geo;
import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.phys.AABB;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Brings the places to life. When somebody first comes near a place, its garrisons take their posts, its machines are parked,
 * its chests are filled and its helpers stand where they belong: once, the world remembers. And it keeps watch: a base that
 * still has its own men raises the alarm when strangers come inside and shuts the gates it had left open.
 */
public final class Brain {
    private Brain() { }
    static final boolean ARSENAL = FabricLoader.getInstance().isModLoaded("monolith_f35b");
    public static int made, failed;
    private static final Map<String, int[]> ALARM = new HashMap<>();           // a place: {seconds of alarm, seconds of calm, gates shut by it}
    private static final Map<UUID, String> WHERE = new HashMap<>();

    static void run(MinecraftServer s, ServerLevel l, String cmd) { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withLevel(l).withSuppressedOutput(), cmd); }

    static void tick(MinecraftServer s) {
        int t = s.getTickCount(); ServerLevel l = s.overworld(); if (!WorldMod.on(l)) return;
        if (t % 40 == 11 && Conf.now.populate) { int budget = 10; for (ServerPlayer p : l.players()) for (Site site : Planet.get().layout.near(p.getBlockX(), p.getBlockZ())) { if (Geo.dist(site.x, site.z, p.getX(), p.getZ()) > Math.hypot(site.hu, site.hv) + 110) continue; budget = wake(s, l, site, budget, false); if (budget <= 0) return; } }
        if (t % 40 == 27) { names(l); if (Conf.now.alarm) watch(s, l); }
        if (t % 10 == 3 && Conf.now.helpers) Helpers.tick(l);
    }

    /** Does what is left to do at a place and can be done now. */
    static int wake(MinecraftServer s, ServerLevel l, Site site, int budget, boolean force) {
        List<Mark> ms = site.marks(); if (ms.isEmpty()) return budget;
        String was = State.now.done.getOrDefault(site.id, ""); if (was.length() == ms.size() && was.indexOf('0') < 0) return budget;
        char[] d = new char[ms.size()]; for (int i = 0; i < d.length; i++) d[i] = i < was.length() ? was.charAt(i) : '0';
        boolean changed = was.length() != d.length;
        for (int i = 0; i < d.length && budget > 0; i++) {
            if (d[i] != '0') continue; Mark m = ms.get(i);
            if (!acts(m.kind)) { d[i] = '1'; changed = true; continue; }
            BlockPos at = new BlockPos(m.x, m.y, m.z); if (!l.isLoaded(at)) continue;
            if (!force && l.getNearestPlayer(m.x + 0.5, m.y, m.z + 0.5, 150, false) == null) continue;
            try { make(s, l, site, m); made++; } catch (Throwable e) { failed++; System.err.println("[monolith_world] " + site.id + " " + m + ": " + e); }
            d[i] = '1'; changed = true; budget--;
        }
        if (changed) { State.now.done.put(site.id, new String(d)); State.dirty = true; }
        return budget;
    }
    private static boolean acts(String kind) { return kind.equals("garrison") || kind.equals("vehicle") || kind.equals("entity") || kind.equals("loot") || kind.equals("npc"); }

    private static void make(MinecraftServer s, ServerLevel l, Site site, Mark m) throws Exception {
        String at = String.format(Locale.ROOT, "%.1f %d %.1f", m.x + 0.5, m.y, m.z + 0.5);
        switch (m.kind) {
            case "garrison" -> {
                if (!Conf.now.garrisons || !ARSENAL) return;
                int size = Math.max(1, Math.min(16, (int) Math.round(m.num("size", 8) * Conf.now.soldiers)));
                run(s, l, "summon monolith_f35b:garrison " + at + " {hostile:" + m.num("hostile", 0) + "b,size:" + size + ",radius:" + m.num("radius", 20) + ",crew:" + m.num("crew", 1) + "b,army:\"" + m.get("army", "") + "\",kit:\"" + m.get("kit", "") + "\",Tags:[\"mw\"]}");
                for (Entity e : l.getEntities((Entity) null, new AABB(m.x - 1, m.y - 1, m.z - 1, m.x + 2, m.y + 3, m.z + 2), q -> id(q).equals("monolith_f35b:garrison"))) { Method f = e.getClass().getDeclaredMethod("deploy", ServerLevel.class); f.setAccessible(true); f.invoke(e, l); }
            }
            case "vehicle" -> { if (Conf.now.vehicles && ARSENAL) run(s, l, "summon monolith_f35b:" + m.get("id", "t90m") + " " + at + " {Rotation:[" + m.get("yaw", "0") + "f,0f],Tags:[\"mw\"]}"); }
            case "entity" -> { String id = m.get("id", ""); if (id.startsWith("monolith_f35b:") && !ARSENAL) return; int st = m.num("stock", -1); run(s, l, "summon " + id + " " + at + " {Rotation:[" + m.get("yaw", "0") + "f,0f]" + (st >= 0 ? ",stock1:" + st + ",stock2:" + st + ",stock3:" + st : "") + ",Tags:[\"mw\"]}"); }
            case "loot" -> run(s, l, "data merge block " + m.x + " " + m.y + " " + m.z + " {LootTable:\"monolith_world:chests/" + m.get("table", "common") + (ARSENAL ? "" : "_plain") + "\"}");
            case "npc" -> { if (Conf.now.helpers) Helpers.make(s, l, site, m); }
            default -> { }
        }
    }
    static String id(Entity e) { return String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType())); }

    /** The name of a place on the screen of whoever walks into it. */
    private static void names(ServerLevel l) {
        for (ServerPlayer p : l.players()) {
            Site site = Planet.get().layout.at(p.getBlockX(), p.getBlockZ()); String n = site == null || site.rank < 1 ? "" : site.id, was = WHERE.put(p.getUUID(), n);
            if (site != null && !n.isEmpty() && !n.equals(was)) {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 15)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(site.peace ? "мирная зона" : site.hostile ? "запретная зона" : "").withColor(site.peace ? 0x4CD08C : 0xE8605A)));
                p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(site.name)));
            }
        }
    }

    /** A base that is still held by its own men shuts its open gates on strangers, and opens them again when they are gone. */
    private static void watch(MinecraftServer s, ServerLevel l) {
        for (Site site : Planet.get().layout.sites) {
            if (!site.gated || !site.hostile) continue;
            boolean in = false; for (ServerPlayer p : l.players()) if (!p.isSpectator() && !p.isCreative() && site.holds(p.getBlockX(), p.getBlockZ())) { in = true; break; }
            int[] a = ALARM.computeIfAbsent(site.id, k -> new int[3]);
            if (in && held(l, site)) {
                a[1] = 0; a[0] += 2;
                if (a[0] == 2) for (ServerPlayer p : l.players()) if (site.holds(p.getBlockX(), p.getBlockZ())) { p.displayClientMessage(Component.literal("ТРЕВОГА: " + site.name + " поднята по тревоге").withColor(0xE8605A), false); l.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 30f, 0.7f); }
                if (a[0] >= 40 && a[2] == 0) { for (Gates.Gate g : Gates.ALL.values()) if (g.site.equals(site.id) && g.startOpen && g.open()) { Gates.set(g, 0); a[2]++; } }
            } else if (a[0] > 0) { a[1] += 2; if (a[1] >= 240) { if (a[2] > 0) for (Gates.Gate g : Gates.ALL.values()) if (g.site.equals(site.id) && g.startOpen && !g.open()) Gates.set(g, 1); a[0] = a[1] = a[2] = 0; } }
        }
    }
    /** Are there garrisons of the first owners left inside? Without the MONOLITH mod there is nobody at all. */
    private static boolean held(ServerLevel l, Site site) {
        if (!ARSENAL) return false;
        for (Entity e : l.getAllEntities()) if (e.getTags().contains("mw") && id(e).equals("monolith_f35b:garrison") && site.holds(e.getBlockX(), e.getBlockZ())) { try { if (Boolean.TRUE.equals(e.getClass().getMethod("hostile").invoke(e))) return true; } catch (Exception x) { return true; } }
        return false;
    }
}
