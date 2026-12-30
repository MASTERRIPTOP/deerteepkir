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
import net.minecraft.world.level.ChunkPos;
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
        if (t % 40 == 33) { Boards.tick(l); gone(l); } if (t % 100 == 71) Locks.show(l); if (t % 1200 == 555) refills(l);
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
            BlockPos at = new BlockPos(m.x, m.y, m.z); if (!l.isLoaded(at) || !l.areEntitiesLoaded(ChunkPos.asLong(at)) || !Mend.ready(l, at)) continue;
            if (!force && !comes(l, site, m)) continue;
            try { make(s, l, site, m); made++; } catch (Throwable e) { failed++; System.err.println("[monolith_world] " + site.id + " " + m + ": " + e); }
            d[i] = '1'; changed = true; budget--;
        }
        if (changed) { State.now.done.put(site.id, new String(d)); State.dirty = true; }
        return budget;
    }
    /**
     * Has anybody come so near that this is to be done? On the surface a hundred and fifty blocks do. What lies deep under a place waits until somebody is
     * down there: otherwise a walk over the Citadel would call up the thirty posts of the mazes beneath it, and the server would think for two hundred men nobody sees.
     */
    private static boolean comes(ServerLevel l, Site site, Mark m) {
        boolean deep = m.y < site.y - 12; if (!deep) return l.getNearestPlayer(m.x + 0.5, m.y, m.z + 0.5, 150, false) != null;
        for (ServerPlayer p : l.players()) if (!p.isSpectator() && Math.abs(p.getY() - m.y) < 13 && Math.hypot(p.getX() - m.x, p.getZ() - m.z) < 52) return true; return false;
    }
    private static boolean acts(String kind) { return kind.equals("garrison") || kind.equals("vehicle") || kind.equals("entity") || kind.equals("loot") || kind.equals("npc") || kind.equals("text") || kind.equals("cage"); }

    private static void make(MinecraftServer s, ServerLevel l, Site site, Mark m) throws Exception {
        String at = String.format(Locale.ROOT, "%.1f %d %.1f", m.x + 0.5, m.y, m.z + 0.5);
        switch (m.kind) {
            case "garrison" -> {
                if (!Conf.now.garrisons || !ARSENAL) return;
                // a post its own men still hold stays as it is; one that has been taken from them is taken back
                boolean held = false; for (Entity e : l.getEntities((Entity) null, new AABB(m.x - 1, m.y - 1, m.z - 1, m.x + 2, m.y + 3, m.z + 2), q -> id(q).equals("monolith_f35b:garrison"))) { if (m.num("hostile", 0) == 0 || foe(e)) held = true; else { call(e, "withdraw", l); e.discard(); } } if (held) return;
                int size = Math.max(1, Math.min(16, (int) Math.round(m.num("size", 8) * Conf.now.soldiers)));
                run(s, l, "summon monolith_f35b:garrison " + at + " {hostile:" + m.num("hostile", 0) + "b,size:" + size + ",radius:" + m.num("radius", 20) + ",crew:" + m.num("crew", 1) + "b,army:\"" + m.get("army", "") + "\",kit:\"" + m.get("kit", "") + "\",Tags:[\"mw\"]}");
                for (Entity e : l.getEntities((Entity) null, new AABB(m.x - 1, m.y - 1, m.z - 1, m.x + 2, m.y + 3, m.z + 2), q -> id(q).equals("monolith_f35b:garrison"))) { Method f = e.getClass().getDeclaredMethod("deploy", ServerLevel.class); f.setAccessible(true); f.invoke(e, l); }
            }
            case "vehicle" -> { if (Conf.now.vehicles && ARSENAL) run(s, l, "summon monolith_f35b:" + m.get("id", "t90m") + " " + at + " {Rotation:[" + m.get("yaw", "0") + "f,0f],Tags:[\"mw\"]}"); }
            case "entity" -> { String id = m.get("id", ""); if (id.startsWith("monolith_f35b:") && !ARSENAL) return; int st = m.num("stock", -1); run(s, l, "summon " + id + " " + at + " {Rotation:[" + m.get("yaw", "0") + "f,0f]" + (st >= 0 ? ",stock1:" + st + ",stock2:" + st + ",stock3:" + st : "") + ",Tags:[\"mw\"]}"); }
            case "loot" -> { if (l.getBlockEntity(new BlockPos(m.x, m.y, m.z)) instanceof net.minecraft.world.Container c && !(c instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity r && r.getLootTable() != null) && !c.isEmpty()) return; run(s, l, "data merge block " + m.x + " " + m.y + " " + m.z + " {LootTable:\"monolith_world:chests/" + m.get("table", "common") + (ARSENAL ? "" : "_plain") + "\"}"); }
            case "npc" -> { if (Conf.now.helpers) Helpers.make(s, l, site, m); }
            case "text" -> Boards.write(l, site, m);
            case "cage" -> run(s, l, "data merge block " + m.x + " " + m.y + " " + m.z + " {SpawnData:{entity:{id:\"" + m.get("id", "minecraft:husk") + "\"}},SpawnPotentials:[],RequiredPlayerRange:12s,MaxNearbyEntities:4s,SpawnCount:2s,SpawnRange:3s,MinSpawnDelay:300s,MaxSpawnDelay:900s}");
            default -> { }
        }
    }
    /** People and guards who stood where an older map had them and nobody stands now: they go when their chunk is there. */
    private static void gone(ServerLevel l) {
        if (State.now.gone.isEmpty()) return;
        for (var i = State.now.gone.iterator(); i.hasNext(); ) {
            String[] q = i.next().split(" "); BlockPos at; try { at = new BlockPos(Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(q[3])); } catch (RuntimeException e) { i.remove(); continue; }
            if (!l.isLoaded(at) || !l.areEntitiesLoaded(ChunkPos.asLong(at))) continue; i.remove(); State.dirty = true; boolean men = q[0].equals("garrison");
            for (Entity e : l.getEntities((Entity) null, new AABB(at).inflate(1.5), e -> men ? id(e).equals("monolith_f35b:garrison") : e.getTags().contains("mw_npc"))) { if (men) call(e, "withdraw", l); e.discard(); }
        }
    }
    private static boolean foe(Entity e) { try { return (Boolean) e.getClass().getMethod("hostile").invoke(e); } catch (ReflectiveOperationException | RuntimeException x) { return true; } }
    private static void call(Entity e, String name, ServerLevel l) { try { Method f = e.getClass().getDeclaredMethod(name, ServerLevel.class); f.setAccessible(true); f.invoke(e, l); } catch (ReflectiveOperationException | RuntimeException x) { System.err.println("[monolith_world] " + name + ": " + x); } }

    /** Marks of a place that are to be done once more: chests filled, men at posts nobody holds any longer. */
    static int refill(ServerLevel l, Site site, java.util.function.Predicate<Mark> which) {
        List<Mark> ms = site.marks(); String was = State.now.done.getOrDefault(site.id, ""); if (was.length() != ms.size()) return 0; char[] d = was.toCharArray(); int n = 0;
        for (int i = 0; i < d.length; i++) if (d[i] == '1' && which.test(ms.get(i))) { d[i] = '0'; n++; }
        if (n > 0) { State.now.done.put(site.id, new String(d)); State.dirty = true; } return n;
    }
    /**
     * The Citadel and the catacombs live on: after so many hours, when nobody is near, their chests are full again and their posts manned. A chest is only
     * filled anew where its chunk can be looked at: what somebody has laid into one of them stays, and nothing is put to it.
     */
    private static void refills(ServerLevel l) {
        if (Conf.now.refill_hours <= 0) return; long now = System.currentTimeMillis();
        for (Site s : Planet.get().layout.sites) {
            if (!s.type.equals("citadel") && !s.type.equals("catacombs") || !State.now.done.containsKey(s.id)) continue; Long last = State.now.filled.get(s.id); if (last == null) { State.now.filled.put(s.id, now); State.dirty = true; continue; }
            if (now - last < Conf.now.refill_hours * 3_600_000L) continue; boolean near = false; for (ServerPlayer p : l.players()) if (Geo.dist(s.x, s.z, p.getX(), p.getZ()) < Math.hypot(s.hu, s.hv) + 160) near = true; if (near) continue;
            State.now.filled.put(s.id, now); int vault = s.y - 8; boolean shut = !Locks.done() || Locks.need() == 0;
            int n = refill(l, s, m -> m.kind.equals("garrison") || m.kind.equals("loot") && !(s.type.equals("citadel") && m.get("table", "").equals("vault") && m.y < vault && shut)); System.out.println("[monolith_world] " + s.name + " is manned and stocked anew: " + n);
        }
    }
    static String id(Entity e) { return String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType())); }

    /** The name of a place on the screen of whoever walks into it. */
    private static void names(ServerLevel l) {
        for (ServerPlayer p : l.players()) {
            Site site = Planet.get().layout.at(p.getBlockX(), p.getBlockZ()); String n = site == null || site.rank < 1 ? "" : site.id, was = WHERE.put(p.getUUID(), n);
            if (site != null && !n.isEmpty() && !n.equals(was)) {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 15)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(site.peace ? "мирная зона" : Ward.on(l) && Ward.is(site) ? "приват Монолита: не ломать, не строить" : site.hostile ? "запретная зона" : "").withColor(site.peace ? 0x4CD08C : 0xE8605A)));
                p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(site.name)));
            }
        }
    }

    /** A base that is still held by its own men shuts its open gates on strangers, and opens them again when they are gone. */
    private static void watch(MinecraftServer s, ServerLevel l) {
        for (Site site : Planet.get().layout.sites) {
            if (!site.gated || !site.hostile) continue;
            boolean in = false; for (ServerPlayer p : l.players()) if (!p.isSpectator() && !p.isCreative() && site.holds(p.getBlockX(), p.getBlockZ())) { in = true; break; }
            int[] a = ALARM.computeIfAbsent(site.id, k -> new int[3]); if (a[0] == 0 && site.type.equals("citadel")) dismiss(l, site);
            if (in && held(l, site)) {
                a[1] = 0; a[0] += 2;
                if (a[0] == 2) for (ServerPlayer p : l.players()) if (site.holds(p.getBlockX(), p.getBlockZ())) { p.displayClientMessage(Component.literal("ТРЕВОГА: " + site.name + " поднята по тревоге").withColor(0xE8605A), false); l.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 30f, 0.7f); }
                if (site.type.equals("citadel")) wave(s, l, site, a[0]);
                if (a[0] >= 40 && a[2] == 0) { for (Gates.Gate g : Gates.ALL.values()) if (g.site.equals(site.id) && g.startOpen && g.open()) { Gates.set(g, 0); a[2]++; } }
            } else if (a[0] > 0) { a[1] += 2; if (a[1] >= 240) { if (a[2] > 0) for (Gates.Gate g : Gates.ALL.values()) if (g.site.equals(site.id) && g.startOpen && !g.open()) Gates.set(g, 1); a[0] = a[1] = a[2] = 0; } }
        }
    }
    /** The Citadel sends squads at whoever has broken in, as long as it is held: each comes up on foot from somewhere near, more of them with every wave. */
    private static void wave(MinecraftServer s, ServerLevel l, Site site, int seconds) {
        int every = Math.max(20, Conf.now.citadel_wave_seconds) / 2 * 2; if (Conf.now.citadel_waves <= 0 || !ARSENAL || !Conf.now.garrisons || seconds % every != 0) return; int n = seconds / every; if (n > Conf.now.citadel_waves) return;
        List<ServerPlayer> in = new java.util.ArrayList<>(); for (ServerPlayer p : l.players()) if (!p.isSpectator() && !p.isCreative() && site.holds(p.getBlockX(), p.getBlockZ())) in.add(p); if (in.isEmpty()) return;
        ServerPlayer p = in.get(l.random.nextInt(in.size()));
        for (int k = 0; k < 60; k++) {
            double a = l.random.nextDouble() * Math.PI * 2, r = 24 + l.random.nextInt(18); int x = (int) Math.floor(p.getX() + Math.cos(a) * r), z = (int) Math.floor(p.getZ() + Math.sin(a) * r); if (!site.holds(x, z)) continue;
            // on the level he is on, in the open or in a passage under it
            for (int y = p.getBlockY() + 3; y >= p.getBlockY() - 4; y--) {
                BlockPos at = new BlockPos(x, y, z); if (!l.isLoaded(at) || !l.getBlockState(at).isAir() || !l.getBlockState(at.above()).isAir() || !l.getBlockState(at.below()).isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP)) continue;
                // out of a corner nobody looks into, as long as there is one
                if (k < 40) { boolean seen = false; for (ServerPlayer o : in) if (o.distanceToSqr(x, y, z) < 90 * 90 && l.clip(new net.minecraft.world.level.ClipContext(o.getEyePosition(), new net.minecraft.world.phys.Vec3(x + .5, y + 1.6, z + .5), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, o)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) seen = true; if (seen) break; }
                run(s, l, "summon monolith_f35b:garrison " + (x + .5) + " " + y + " " + (z + .5) + " {hostile:1b,size:" + Math.min(12, 4 + n) + ",radius:30,crew:0b,army:\"mono\",kit:\"black\",Tags:[\"mw\",\"mw_wave\"]}");
                for (Entity e : l.getEntities((Entity) null, new AABB(at).inflate(1), q -> q.getTags().contains("mw_wave"))) {
                    call(e, "deploy", l);
                    // they do not hold this corner: they go where he was seen
                    for (Entity m : l.getEntities((Entity) null, new AABB(at).inflate(50), q -> id(q).equals("monolith_f35b:soldier"))) try { if (!e.getUUID().equals(m.getClass().getField("home").get(m))) continue; m.getClass().getField("post").set(m, p.blockPosition()); if (m instanceof net.minecraft.world.entity.Mob b) b.setTarget(p); } catch (ReflectiveOperationException | RuntimeException x2) { System.err.println("[monolith_world] wave: " + x2); break; }
                }
                for (ServerPlayer o : in) { o.displayClientMessage(Component.literal("Цитадель поднимает отряд: волна " + n + " из " + Conf.now.citadel_waves).withColor(0xE8605A), false); l.playSound(null, o.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.MASTER, 3f, 1.4f); } return;
            }
        }
    }
    /** The alarm is over: the squads it had called are gone. Also those that lay asleep in a chunk while it ended. */
    private static void dismiss(ServerLevel l, Site site) {
        boolean near = false; for (ServerPlayer p : l.players()) if (Geo.dist(site.x, site.z, p.getX(), p.getZ()) < Math.hypot(site.hu, site.hv) + 160) near = true; if (!near) return;
        List<Entity> old = new java.util.ArrayList<>(); for (Entity e : l.getAllEntities()) if (e.getTags().contains("mw_wave")) old.add(e); for (Entity e : old) { call(e, "withdraw", l); e.discard(); }
    }
    /** Are there garrisons of the first owners left inside? Without the MONOLITH mod there is nobody at all. */
    private static boolean held(ServerLevel l, Site site) {
        if (!ARSENAL) return false;
        for (Entity e : l.getAllEntities()) if (e.getTags().contains("mw") && !e.getTags().contains("mw_wave") && id(e).equals("monolith_f35b:garrison") && site.holds(e.getBlockX(), e.getBlockZ())) { try { if (Boolean.TRUE.equals(e.getClass().getMethod("hostile").invoke(e))) return true; } catch (Exception x) { return true; } }
        return false;
    }
}
