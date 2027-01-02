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
 * its chests are filled and its helpers stand where they belong: the world remembers, and does it again when the hour of plenty has struck
 * ({@link Fresh}). And it keeps watch: a base that still has its own men raises the alarm when strangers come inside and shuts the gates it had left open.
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
        if (t % 40 == 33) { Boards.tick(l); gone(l); } if (t % 100 == 71) Locks.show(l); if (t % 400 == 155) refills(l);
    }

    /** The traders that have been seen at their places since the server came up. */
    private static final java.util.Set<String> SEEN = new java.util.HashSet<>();
    /** A trader whose place was under snow when his turn came did not appear and counted as done. So once after every start, as soon as somebody is near, it is seen to that he is there. */
    private static String shops(ServerLevel l, Site site, List<Mark> ms, String was) {
        if (!Conf.now.traders || !ARSENAL || was.length() != ms.size() || !site.peace) return was; char[] d = null;
        for (int i = ms.size() - 1; i >= 0; i--) {
            Mark m = ms.get(i); if (!m.kind.equals("npc") || !m.get("role", "").startsWith("shop_") || was.charAt(i) != '1' || SEEN.contains(site.id + i)) continue;
            BlockPos at = new BlockPos(m.x, m.y, m.z); if (!l.isLoaded(at) || !l.areEntitiesLoaded(ChunkPos.asLong(at)) || !comes(l, site, m)) continue; SEEN.add(site.id + i); String tag = "ml_shop_" + m.get("role", "").substring(5);
            if (l.getEntities((Entity) null, new AABB(at).inflate(3), e -> e.getTags().contains(tag)).isEmpty()) { if (d == null) d = was.toCharArray(); d[i] = '0'; }
        }
        if (d == null) return was; State.now.done.put(site.id, new String(d)); State.dirty = true; return new String(d);
    }

    /** Does what is left to do at a place and can be done now. */
    static int wake(MinecraftServer s, ServerLevel l, Site site, int budget, boolean force) {
        List<Mark> ms = site.marks(); if (ms.isEmpty()) return budget;
        String was = State.now.done.getOrDefault(site.id, ""); try { was = shops(l, site, ms, was); } catch (RuntimeException e) { System.err.println("[monolith_world] the traders of " + site.id + ": " + e); } if (was.length() == ms.size() && was.indexOf('0') < 0 && was.indexOf('2') < 0) return budget;
        if (was.isEmpty()) { long now = System.currentTimeMillis(); State.now.filled.put(site.id, now); State.now.parked.put(site.id, now); }
        char[] d = new char[ms.size()]; for (int i = 0; i < d.length; i++) d[i] = i < was.length() ? was.charAt(i) : '0';
        boolean changed = was.length() != d.length;
        for (int i = 0; i < d.length && budget > 0; i++) {
            if (d[i] != '0' && d[i] != '2') continue; Mark m = ms.get(i);
            if (!acts(m.kind)) { d[i] = '1'; changed = true; continue; }
            BlockPos at = new BlockPos(m.x, m.y, m.z); if (!l.isLoaded(at) || !l.areEntitiesLoaded(ChunkPos.asLong(at)) || !Mend.ready(l, at)) continue;
            if (!force && !comes(l, site, m)) continue;
            try { if (!make(s, l, site, m, d[i] == '2')) continue; made++; } catch (Throwable e) { failed++; System.err.println("[monolith_world] " + site.id + " " + m + ": " + e); }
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

    /** The places the Monolith takes back whoever has driven it out. */
    private static boolean deep(Site s) { return s.type.equals("citadel") || s.type.equals("catacombs") || s.type.equals("bunker"); }
    /** Does somebody else hold this place by now: does its land belong to a country, or do men of a player stand in it? */
    private static boolean taken(ServerLevel l, Site site, Mark m) {
        try {
            Class<?> war = Class.forName("com.monolith.f35b.war.War"); Method f = war.getDeclaredMethod("owner", int.class); f.setAccessible(true);
            if (!String.valueOf(f.invoke(null, (int) war.getMethod("cell", double.class, double.class).invoke(null, m.x + 0.5, m.z + 0.5))).isEmpty()) return true;
        } catch (ReflectiveOperationException | RuntimeException e) { /* a mod built otherwise: then only the men count */ }
        double r = Math.hypot(site.hu, site.hv); for (Entity e : l.getEntities((Entity) null, new AABB(m.x - r, m.y - 60, m.z - r, m.x + r, m.y + 60, m.z + r), q -> id(q).equals("monolith_f35b:garrison"))) if (!foe(e)) return true; return false;
    }
    private static boolean close(ServerLevel l, Mark m, double r) { return l.getNearestPlayer(m.x + 0.5, m.y, m.z + 0.5, r, e -> !e.isSpectator() && !((net.minecraft.world.entity.player.Player) e).isCreative()) != null; }
    /** Something of the arsenal that is no man and lies in nobody's hand: a machine, a gun, a pump. */
    private static Entity found(ServerLevel l, Mark m, String id, double r) { List<Entity> q = l.getEntities((Entity) null, new AABB(m.x + 0.5 - r, m.y - 2, m.z + 0.5 - r, m.x + 0.5 + r, m.y + 4, m.z + 0.5 + r), e -> id.isEmpty() ? id(e).startsWith("monolith_f35b:") && e.getBbWidth() >= 1.4 && e.isPickable() && !(e instanceof net.minecraft.world.entity.LivingEntity) : id(e).equals(id)); return q.isEmpty() ? null : q.get(0); }
    /** The tanks of a refinery or of a filling station come up to what they held at first. */
    private static void pour(Entity e, int n) {
        if (n <= 0) return; try { Method get = e.getClass().getMethod("stock", int.class), set = e.getClass().getMethod("stock", int.class, int.class); for (int k = 1; k <= 3; k++) if ((Integer) get.invoke(e, k) < n) set.invoke(e, k, n); } catch (ReflectiveOperationException | RuntimeException x) { /* this one holds nothing */ }
    }
    /** Were the yards of this place filled the last time it was made fresh, or only its chests? */
    private static boolean yards(Site site) { return State.now.parked.getOrDefault(site.id, 0L) >= State.now.filled.getOrDefault(site.id, 0L); }

    /** Does what a mark says. {@code again}: it was done before and is to be done once more. False: not yet, somebody stands there. */
    private static boolean make(MinecraftServer s, ServerLevel l, Site site, Mark m, boolean again) throws Exception {
        if (again) switch (m.kind) {
            case "garrison" -> { if (!deep(site) && ARSENAL) { if (taken(l, site, m)) return true; if (found(l, m, "monolith_f35b:garrison", 1.5) == null && close(l, m, 26)) return false; } }
            case "vehicle" -> { if (found(l, m, "", 3) != null) return true; if (close(l, m, 18)) return false; }
            case "entity" -> { Entity e = found(l, m, m.get("id", ""), 3); if (e != null) { pour(e, m.num("stock", 0)); return true; } if (!yards(site)) return true; if (close(l, m, 12)) return false; }
            case "loot" -> { return fill(s, l, site, m); }
            default -> { }
        }
        if (m.kind.equals("npc") && m.get("role", "").startsWith("shop_")) return !Conf.now.traders || !ARSENAL || Helpers.shop(s, l, m);
        make(s, l, site, m); return true;
    }
    private static final int KEEPS = 5;
    /**
     * A chest that has been filled before. An empty one is as at first. One somebody has left a thing or two in gets new things beside them; one with more in it than that is still
     * full, or it has become somebody's own. One that has been broken stands there again, but not in a town, where the house may be somebody's by now.
     */
    private static boolean fill(MinecraftServer s, ServerLevel l, Site site, Mark m) {
        BlockPos at = new BlockPos(m.x, m.y, m.z); String table = "chests/" + m.get("table", "common") + (ARSENAL ? "" : "_plain");
        if (l.getBlockEntity(at) == null && l.getBlockState(at).isAir() && !site.type.equals("town") && !site.type.equals("village") && !site.type.equals("capital")) {
            short b = Planet.get().chunk(at.getX() >> 4, at.getZ() >> 4)[Planet.index(at.getX(), at.getY(), at.getZ())]; if (b > 0) l.setBlock(at, LoopGenerator.state(b), 3);
        }
        if (!(l.getBlockEntity(at) instanceof net.minecraft.world.Container c)) return true;
        if (c instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity r && r.getLootTable() != null) return true;                 // nobody has opened it yet
        if (c.isEmpty()) { run(s, l, "data merge block " + m.x + " " + m.y + " " + m.z + " {LootTable:\"monolith_world:" + table + "\"}"); return true; }
        int n = c.getContainerSize(), full = 0; for (int i = 0; i < n; i++) if (!c.getItem(i).isEmpty()) full++; if (full >= KEEPS) return true;
        var t = s.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, WorldMod.id(table)));
        var with = new net.minecraft.world.level.storage.loot.LootParams.Builder(l).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(at)).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        for (var x : t.getRandomItems(with)) for (int k = 0, i = l.random.nextInt(n); k < n; k++, i = (i + 1) % n) if (c.getItem(i).isEmpty()) { c.setItem(i, x); break; }
        c.setChanged(); return true;
    }

    private static void make(MinecraftServer s, ServerLevel l, Site site, Mark m) throws Exception {
        String at = String.format(Locale.ROOT, "%.1f %d %.1f", m.x + 0.5, m.y, m.z + 0.5);
        switch (m.kind) {
            case "garrison" -> {
                if (!Conf.now.garrisons || !ARSENAL) return;
                // a post its own men still hold stays as it is; one that has been taken from them is taken back
                boolean held = false; for (Entity e : l.getEntities((Entity) null, new AABB(m.x - 1, m.y - 1, m.z - 1, m.x + 2, m.y + 3, m.z + 2), q -> id(q).equals("monolith_f35b:garrison"))) { if (m.num("hostile", 0) == 0 || foe(e)) held = true; else { call(e, "withdraw", l); e.discard(); } } if (held) return;
                int size = Math.max(1, Math.min(16, (int) Math.round(m.num("size", 8) * Conf.now.soldiers)));
                run(s, l, "summon monolith_f35b:garrison " + at + " {hostile:" + m.num("hostile", 0) + "b,size:" + size + ",radius:" + m.num("radius", 20) + ",crew:" + m.num("crew", 1) + "b,army:\"" + m.get("army", "") + "\",kit:\"" + m.get("kit", "") + "\"" + drill(site, m) + march(site, m) + ",Tags:[\"mw\"]}");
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
    /**
     * A company marches round each of the great bases, day and night, sent out by the flag that keeps the widest watch there, and the machines of that flag drive round it. The other
     * camps of the raiders see to it themselves (raiders_company of the MONOLITH mod), with fewer men. A mod before 9.13.1 does not know these words and passes them over.
     */
    private static String march(Site s, Mark m) {
        int n = switch (s.type) { case "citadel" -> 20; case "garrison" -> 16; case "airbase", "station" -> 12; case "depot", "silo" -> 8; default -> 0; }; if (n == 0 || !Conf.now.companies || m.num("hostile", 0) == 0) return "";
        Mark best = null; for (Mark q : s.marks()) if (q.kind.equals("garrison") && q.num("hostile", 0) == 1 && Math.abs(q.y - s.y) <= 3 && (best == null || wide(q) > wide(best))) best = q;
        return best != null && best.x == m.x && best.y == m.y && best.z == m.z ? ",company:" + n + ",ride:1b" : "";
    }
    private static int wide(Mark m) { return m.num("radius", 0) * 100 + m.num("size", 0); }

    /** What a mark asks of its men besides their number: how hard they fight, and whether the Warden of the Monolith is among them. A mod from before 9.14 knows nothing of either and passes them by. */
    static String drill(Site site, Mark m) {
        boolean core = site.type.equals("citadel"), hole = site.type.equals("bunker"); String d = core && !Conf.now.citadel_level.isBlank() ? Conf.now.citadel_level.replaceAll("[^a-z_]", "") : hole && Conf.now.bunker_level != null && !Conf.now.bunker_level.isBlank() ? Conf.now.bunker_level.replaceAll("[^a-z_]", "") : m.get("drill", ""); boolean w = m.num("warden", 0) == 1 && (!core || Conf.now.citadel_warden);
        return (d.isEmpty() ? "" : ",drill:\"" + d + "\"") + (w ? ",warden:1b" : "") + (hole && !Conf.now.bunker_reinforce ? ",last:1b" : "");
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

    /** Marks of a place that are to be done once more: chests filled, men at posts nobody holds any longer, machines in their yards. */
    static int refill(ServerLevel l, Site site, java.util.function.Predicate<Mark> which) {
        List<Mark> ms = site.marks(); String was = State.now.done.getOrDefault(site.id, ""); if (was.length() != ms.size()) return 0; char[] d = was.toCharArray(); int n = 0;
        for (int i = 0; i < d.length; i++) if (d[i] == '1' && which.test(ms.get(i))) { d[i] = '2'; n++; }
        if (n > 0) { State.now.done.put(site.id, new String(d)); State.dirty = true; } return n;
    }
    /**
     * What the hour of plenty means for the places people have been to. A bunker is stocked when it opens; the Citadel and the catacombs wait until nobody is near, for they take
     * their posts back; everywhere else a chest is filled at once and the men come when nobody stands on their post.
     */
    static void refills(ServerLevel l) {
        long hour = State.now.fresh, now = System.currentTimeMillis(); if (hour <= 0 || Fresh.period() == 0) return; int places = 0, n = 0;
        for (Site s : Planet.get().layout.sites) {
            if (s.type.equals("bunker") || !State.now.done.containsKey(s.id)) continue; Long last = State.now.filled.get(s.id); if (last != null && last >= hour) continue;
            if (deep(s)) { boolean near = false; for (ServerPlayer p : l.players()) if (Geo.dist(s.x, s.z, p.getX(), p.getZ()) < Math.hypot(s.hu, s.hv) + 160) near = true; if (near) continue; }
            State.now.filled.put(s.id, now); State.dirty = true; int vault = s.y - 8; boolean shut = !Locks.done() || Locks.need() == 0, yards = Conf.now.refill_vehicle_hours > 0 && now - State.now.parked.getOrDefault(s.id, 0L) >= Conf.now.refill_vehicle_hours * 3_600_000d - 60_000; if (yards) State.now.parked.put(s.id, now);
            n += refill(l, s, m -> m.kind.equals("garrison") && Conf.now.refill_garrisons || m.kind.equals("loot") && !(s.type.equals("citadel") && m.get("table", "").equals("vault") && m.y < vault && shut) || m.kind.equals("entity") && (yards || m.num("stock", 0) > 0) || yards && m.kind.equals("vehicle")); places++;
        }
        if (places > 0) System.out.println("[monolith_world] made fresh: " + places + " places, " + n + " chests, posts and yards");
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
                run(s, l, "summon monolith_f35b:garrison " + (x + .5) + " " + y + " " + (z + .5) + " {hostile:1b,size:" + Math.min(12, 4 + n) + ",radius:30,crew:0b,army:\"mono\",kit:\"black\"" + (Conf.now.citadel_level.isBlank() ? "" : ",drill:\"" + Conf.now.citadel_level.replaceAll("[^a-z_]", "") + "\"") + ",Tags:[\"mw\",\"mw_wave\"]}");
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
