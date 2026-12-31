package com.monolith.f35b.os;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Breakup;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.LineEntity;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.entity.WreckEntity;
import com.monolith.f35b.garage.Keys;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.suit.Staff;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The auction. Whoever has a machine or a thing to spare gives it into keeping and names a price to begin with; the others bid from wherever they are, the bid is taken at once
 * and given back as soon as somebody bids more. When the hour is over the one who bid last fetches it: the machine stands before him as it was handed in, with its paint, its
 * shells and its dents. What nobody wanted goes back the same way.
 */
public final class Auction {
    private Auction() { }
    public static final class Lot { public long id, start, buy, now, end, made; public String seller = "", name = "", type = "", data = "", top = "", topName = "", to = ""; public int count = 1, bids; public boolean item, done, sold; public float state; }
    private static final class Book { int form = 1; long next = 1; List<Lot> lots = new ArrayList<>(); }
    private static Book book = new Book(); private static boolean dirty; private static MinecraftServer server; private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    /** Of a hundred the house keeps so many; a bid has to be so much higher; so many lots a man may have, and all of them together. */
    private static final int HOUSE = 5, OWN = 6, ALL = 120; private static final long MOST = 1_000_000_000L; private static final int[] HOURS = {1, 6, 24, 72};
    /** For the trials: how many milliseconds an hour has. */
    public static volatile long hour = 3_600_000L;

    private static Path file() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_auction.json"); }
    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; book = new Book(); dirty = false; try { if (Files.isRegularFile(file())) { Book b = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Book.class); if (b != null && b.lots != null) { b.lots.removeIf(l -> l == null || l.data == null || l.data.isEmpty()); book = b; } } } catch (Exception e) { System.err.println("[monolith_f35b] monolith_auction.json: " + e); } });
        ServerLifecycleEvents.BEFORE_SAVE.register((s, f, g) -> save()); ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); server = null; });
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (server != null && s.getTickCount() % 20 == 11) close(); });
    }
    private static void save() { if (!dirty || server == null) return; try { Path f = file(), t = f.resolveSibling(f.getFileName() + ".new"); Files.writeString(t, GSON.toJson(book), StandardCharsets.UTF_8); Files.move(t, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING); dirty = false; } catch (Exception e) { System.err.println("[monolith_f35b] monolith_auction.json: " + e); } }
    /** What is handed in or handed out is written down at once and not with the next saving of the world. */
    private static void now() { dirty = true; save(); }

    // ------------------------------------------------------------------ words
    static String sum(long n) { return String.format(Locale.ROOT, "%,d", n).replace(',', ' '); }
    private static String title(Lot l, boolean ru) { if (!l.item) return Words.name("entity.monolith_f35b." + l.type, ru); int c = l.type.indexOf(':'); String k = l.type.substring(c + 1), n = Words.name("item.monolith_f35b." + k, ru); if (n.startsWith("item.")) n = Words.name("block.monolith_f35b." + k, ru); return (n.startsWith("block.") ? "{" + l.type + "}" : n) + (l.count > 1 ? " ×" + l.count : ""); }
    /** The names of what is not ours are not known here: they go out as {minecraft:diamond}, and whoever reads puts his own word there. For a telephone the English one has to do. */
    private static String plain(String s) { int a = s.indexOf('{'), b = s.indexOf('}'); if (a < 0 || b < a) return s; var k = net.minecraft.resources.Identifier.tryParse(s.substring(a + 1, b)); return s.substring(0, a) + (k == null ? "?" : new ItemStack(BuiltInRegistries.ITEM.getValue(k)).getHoverName().getString()) + plain(s.substring(b + 1)); }
    private static Component spoken(String s) { int a = s.indexOf('{'), b = s.indexOf('}'); if (a < 0 || b < a) return Component.literal(s); var k = net.minecraft.resources.Identifier.tryParse(s.substring(a + 1, b)); return Component.literal(s.substring(0, a)).append(k == null ? Component.literal("?") : new ItemStack(BuiltInRegistries.ITEM.getValue(k)).getHoverName()).append(Component.literal(s.substring(b + 1))); }
    private static void tell(String id, String ru, String en) { if (OsServer.uuid(id) == null) return; ServerPlayer p = server.getPlayerList().getPlayer(OsServer.uuid(id)); if (p != null) { OsServer.note(p, ru, en); list(p); } else Bridge.alarm(id, plain(ru), plain(en)); }
    private static void chat(String s) { for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(spoken(s).copy().withColor(0xF0B04A)); System.out.println("[monolith_f35b] auction: " + plain(s)); }
    private static void everyone() { for (ServerPlayer p : server.getPlayerList().getPlayers()) list(p); }

    private static void list(ServerPlayer p) {
        String me = p.getStringUUID(); ListTag a = new ListTag(); for (Lot l : book.lots) { if (l.done && !l.to.equals(me)) continue; CompoundTag c = new CompoundTag(); c.putLong("id", l.id); c.putString("n", title(l, true)); c.putString("en", title(l, false)); c.putString("type", l.type); c.putBoolean("item", l.item); c.putInt("count", l.count); c.putString("by", l.name); c.putBoolean("mine", l.seller.equals(me)); c.putLong("now", l.bids == 0 ? l.start : l.now); c.putInt("bids", l.bids); c.putLong("buy", l.buy); c.putString("top", l.topName); c.putBoolean("lead", l.top.equals(me)); c.putLong("left", l.end - System.currentTimeMillis()); c.putBoolean("done", l.done); c.putBoolean("sold", l.sold); c.putFloat("st", l.state); a.add(c); }
        CompoundTag t = new CompoundTag(); t.put("l", a); t.putLong("money", War.moneyOf(me)); Entity e = ride(p); t.putString("ride", e == null ? "" : BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()); String no = e == null ? "" : why(p, e); t.putString("no", no == null ? "" : no); OsServer.tell(p, "auction", t);
    }
    private static Lot lot(long id) { for (Lot l : book.lots) if (l.id == id) return l; return null; }
    /** The least that beats what is offered. */
    static long least(Lot l) { return l.bids == 0 ? l.start : l.now + Math.max(1, l.now / 20); }

    // ------------------------------------------------------------------ what is asked
    public static void hear(ServerPlayer p, CompoundTag t) {
        if (server == null) return; long id = t.getLongOr("id", 0), n = Math.max(0, Math.min(MOST, t.getLongOr("n", 0))); Lot l = lot(id);
        switch (t.getStringOr("op", "")) {
            case "list" -> list(p);
            case "put" -> put(p, t.getBooleanOr("item", false), Math.max(1, n), Math.max(0, Math.min(MOST, t.getLongOr("buy", 0))), HOURS[Math.max(0, Math.min(HOURS.length - 1, t.getIntOr("h", 1)))]);
            case "bid" -> bid(p, l, n);
            case "buy" -> { if (l != null && !l.done && l.buy > 0) bid(p, l, l.buy); }
            case "take" -> { if (l != null && l.done && l.to.equals(p.getStringUUID())) take(p, l); }
            case "back" -> { if (l == null || l.done || l.bids > 0 && !Staff.commander(p) || !l.seller.equals(p.getStringUUID()) && !Staff.commander(p)) return; if (l.bids > 0) { War.earn(l.top, l.now); tell(l.top, "Лот снят, " + sum(l.now) + " кр вернулись: " + title(l, true), "The lot is withdrawn, " + sum(l.now) + " cr are back: " + title(l, false)); } l.done = true; l.sold = false; l.to = l.seller; now(); everyone(); }
            default -> { }
        }
    }
    /** The machine he sits at the controls of. */
    private static Entity ride(ServerPlayer p) { Entity e = p.getRootVehicle(); return e != p && e instanceof Heavy && e.getControllingPassenger() == p ? e : null; }
    /** Why it can not be taken into keeping just now; null: it can. */
    private static String why(ServerPlayer p, Entity e) {
        if (e instanceof WreckEntity) return "это обломки"; if (com.monolith.f35b.war.Arena.here(p.level())) return "на арене нельзя"; if (((Heavy) e).rigid().vel.len() > 1.2) return "останови машину"; if (e instanceof AircraftEntity a && !a.st.onGround || e instanceof HeliEntity h && !h.st.onGround) return "сначала сядь на землю"; if (p.isUnderWater()) return "сначала всплыви";
        for (Entity q : e.getIndirectPassengers()) if (q instanceof Player && q != p) return "внутри другие люди"; for (ServerPlayer q : com.monolith.f35b.entity.Matter.aboard((Heavy) e)) if (q != p) return "на борту другие люди"; double far = wide(p.level(), e) + 4; for (Entity q : p.level().getEntities(e, e.getBoundingBox().inflate(far, 30, far), q -> q instanceof Heavy h && h.solid().moored().equals(e.getStringUUID()))) return "сначала выгрузи груз";
        var f = OsServer.FLEET.get(p.getUUID()); CompoundTag c = f == null ? null : f.get(e.getUUID()); if (c == null || c.contains("thief")) return "она ещё не твоя: поезди на ней"; for (var o : OsServer.FLEET.entrySet()) if (!o.getKey().equals(p.getUUID()) && o.getValue().get(e.getUUID()) instanceof CompoundTag q && !q.getBooleanOr("lost", false) && !q.getBooleanOr("dead", false)) return q.getBooleanOr("lent", false) ? "её тебе дал товарищ" : "угнанная станет твоей через три минуты"; return null;
    }
    private static boolean wet(Entity e) { return e instanceof ShipEntity || e instanceof LunEntity; }
    /** From the middle to the farthest end of it. */
    private static double wide(Level l, Entity e) { float[] h = LineEntity.hull(l, BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()); return Math.max(h[2], Math.max(h[0], h[1])); }
    private static void put(ServerPlayer p, boolean item, long start, long buy, int hours) {
        String me = p.getStringUUID(); if (book.lots.stream().filter(q -> q.seller.equals(me) && !q.done).count() >= OWN) { OsServer.note(p, "Больше " + OWN + " своих лотов сразу нельзя", "No more than " + OWN + " lots of your own at once"); return; } if (book.lots.size() >= ALL) { OsServer.note(p, "Аукцион полон, зайди позже", "The house is full, come later"); return; } if (buy > 0 && buy < start) buy = start;
        Lot l = new Lot(); l.seller = me; l.name = p.getGameProfile().name(); l.start = start; l.buy = buy; l.made = System.currentTimeMillis(); l.end = l.made + hours * hour;
        try {
            if (item) { ItemStack s = p.getMainHandItem(); if (s.isEmpty()) { OsServer.note(p, "Возьми вещь в руку", "Take the thing in your hand"); return; } l.item = true; l.state = -1; l.type = BuiltInRegistries.ITEM.getKey(s.getItem()).toString(); l.count = s.getCount(); CompoundTag c = new CompoundTag(); c.put("s", ItemStack.CODEC.encodeStart(p.registryAccess().createSerializationContext(NbtOps.INSTANCE), s).getOrThrow()); l.data = pack(c); if (l.data.length() > 60_000) { OsServer.note(p, "Слишком большая поклажа: вынь вещи из неё", "Too much is packed in it: empty it first"); return; } p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); }
            else {
                Entity e = ride(p); if (e == null) { OsServer.note(p, "Сядь за управление машины, которую продаёшь", "Take the controls of the machine you sell"); return; } String no = why(p, e); if (no != null) { OsServer.note(p, "Не принята: " + no, "Not accepted: " + no); return; }
                l.type = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); l.state = (float) Math.max(0, Math.min(1, 1 - OsServer.damage((Heavy) e))); e.ejectPassengers(); p.stopRiding(); TagValueOutput o = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, p.registryAccess()); if (!e.save(o)) { OsServer.note(p, "Эту технику аукцион не берёт", "The house does not take this machine"); return; } CompoundTag c = o.buildResult(); for (String k : new String[]{"moored", "auto"}) c.remove(k); l.data = pack(c);
                OsServer.FLEET.get(p.getUUID()).remove(e.getUUID()); OsServer.SEEN.remove(e.getUUID()); e.discard(); OsServer.dirty(); OsServer.live(p);
            }
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] auction: " + e); OsServer.note(p, "Не вышло принять лот", "The lot could not be taken"); return; }
        l.id = book.next++; book.lots.add(l); now(); chat("Аукцион: " + title(l, true) + ", начальная цена " + sum(l.start) + " кр" + (l.buy > 0 ? ", сразу " + sum(l.buy) + " кр" : "") + ". Продаёт " + l.name + ". КПК, «Аукцион»"); p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, 0.8f); everyone();
    }
    private static String pack(CompoundTag t) throws IOException { ByteArrayOutputStream o = new ByteArrayOutputStream(); NbtIo.writeCompressed(t, o); return Base64.getEncoder().encodeToString(o.toByteArray()); }
    private static CompoundTag unpack(String s) throws IOException { return NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(s)), NbtAccounter.create(32L << 20)); }

    private static void bid(ServerPlayer p, Lot l, long n) {
        String me = p.getStringUUID(); if (l == null || l.done || System.currentTimeMillis() >= l.end) { OsServer.note(p, "Торг уже закончен", "The bidding is over"); list(p); return; } if (l.seller.equals(me)) { OsServer.note(p, "Это твой лот", "It is your own lot"); return; } boolean all = l.buy > 0 && n >= l.buy; if (all) n = l.buy; if (n < least(l) && !all) { OsServer.note(p, "Нужно не меньше " + sum(least(l)) + " кр", "At least " + sum(least(l)) + " cr"); list(p); return; }
        long again = l.top.equals(me) ? l.now : 0; if (!War.pay(p, n - again)) { OsServer.note(p, "Не хватает денег", "Not enough money"); return; } String was = l.top; long old = l.now; int b = l.bids; l.top = me; l.topName = p.getGameProfile().name(); l.now = n; l.bids++; if (l.end - System.currentTimeMillis() < 60_000 && hour >= 3_600_000L) l.end = System.currentTimeMillis() + 60_000;
        if (b > 0 && again == 0) { War.earn(was, old); tell(was, "Твою ставку перебили: " + title(l, true) + ", теперь " + sum(n) + " кр. Деньги вернулись", "You are outbid: " + title(l, false) + ", now " + sum(n) + " cr. The money is back"); }
        if (all) { l.end = 0; now(); close(); return; } tell(l.seller, "Ставка " + sum(n) + " кр от " + l.topName + ": " + title(l, true), "A bid of " + sum(n) + " cr by " + l.topName + ": " + title(l, false)); now(); everyone();
    }
    /** The lots whose hour is over. */
    private static void close() {
        long t = System.currentTimeMillis(); boolean any = false; for (Lot l : book.lots) {
            if (l.done || t < l.end) continue; l.done = true; any = true; l.sold = l.bids > 0; if (l.sold) { l.to = l.top; long get = l.now - l.now * HOUSE / 100; War.earn(l.seller, get); chat("Продано: " + title(l, true) + ", " + sum(l.now) + " кр, забирает " + l.topName); tell(l.seller, "Продано: " + title(l, true) + ", +" + sum(get) + " кр", "Sold: " + title(l, false) + ", +" + sum(get) + " cr"); tell(l.to, "Лот твой: " + title(l, true) + ". Забери в КПК, «Аукцион»", "The lot is yours: " + title(l, false) + ". Fetch it in the PDA, Auction"); }
            else { l.to = l.seller; tell(l.seller, "Никто не взял: " + title(l, true) + ". Забери обратно в КПК, «Аукцион»", "Nobody took it: " + title(l, false) + ". Fetch it back in the PDA, Auction"); }
        }
        if (any) { now(); everyone(); }
    }
    private static void take(ServerPlayer p, Lot l) {
        try {
            CompoundTag c = unpack(l.data); if (l.item) { ItemStack s = ItemStack.CODEC.parse(p.registryAccess().createSerializationContext(NbtOps.INSTANCE), c.get("s")).getOrThrow(); if (!p.getInventory().add(s)) p.drop(s, false); }
            else {
                if (p.level().dimension() != Level.OVERWORLD) { OsServer.note(p, "Технику выдают только в обычном мире", "Machines are handed out in the overworld only"); return; } if (p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 400) { OsServer.note(p, "Сначала выйди из боя", "Get out of the fight first"); return; }
                ServerLevel w = (ServerLevel) p.level(); Entity e = EntityType.loadEntityRecursive(c, w, EntitySpawnReason.LOAD, q -> q); if (!(e instanceof Heavy h)) { OsServer.note(p, "Лот испорчен, напиши админу", "The lot is damaged, tell the staff"); return; } if (w.getEntity(e.getUUID()) != null) e.setUUID(UUID.randomUUID());
                if (!stand(w, p, e, l.type)) { OsServer.note(p, wet(e) ? "Подойди к большой глубокой воде: корабль спустят на неё" : "Здесь тесно. Выйди на ровное открытое место", wet(e) ? "Go to wide deep water: the ship is put on it" : "It is too narrow here. Go to level open ground"); return; }
                w.addFreshEntity(e); var f = OsServer.FLEET.computeIfAbsent(p.getUUID(), k -> new LinkedHashMap<>()); CompoundTag b = new CompoundTag(); b.putString("id", e.getUUID().toString()); b.putString("type", l.type); f.put(e.getUUID(), b); while (f.size() > 16) f.remove(f.keySet().iterator().next()); OsServer.SEEN.put(e.getUUID(), e); Keys.sold(e, p.getUUID()); OsServer.dirty(); OsServer.live(p);
            }
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] auction: " + e); OsServer.note(p, "Не вышло выдать лот, он остаётся здесь", "The lot could not be handed out, it stays here"); return; }
        book.lots.remove(l); now(); OsServer.note(p, "Забирай: " + title(l, true), "Here it is: " + title(l, false)); p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f); list(p);
    }
    /** Sets it down on level ground, or on deep water, near him: first straight ahead, then in a widening ring. A ship lies across his view, everything else has its nose away from him. */
    private static boolean stand(ServerLevel w, ServerPlayer p, Entity e, String id) {
        boolean wet = wet(e); float[] h = LineEntity.hull(w, id); double half = (h[0] + h[1]) / 2 + 0.8, side = h[2] + 0.8, mid = (h[0] - h[1]) / 2, yaw = p.getYRot() + (wet ? 90 : 0), nx = -Math.sin(Math.toRadians(yaw)), nz = Math.cos(Math.toRadians(yaw)), near = (wet ? side : half) + 3, step = Math.max(4, near * 0.4);
        if (!wet && w.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()) > p.getY() + 1.5) return false;
        for (int ring = 0; ring < 10; ring++) for (int k = 0; k < (ring == 0 ? 1 : 12); k++) {
            double a = Math.toRadians(p.getYRot()) + (k + 1) / 2 * (k % 2 == 0 ? 1 : -1) * Math.PI / 6, far = Math.abs(Math.cos(a - Math.toRadians(yaw))) * half + Math.abs(Math.sin(a - Math.toRadians(yaw))) * side + 3 + ring * step, cx = p.getX() - Math.sin(a) * far, cz = p.getZ() + Math.cos(a) * far, x = cx - nx * mid, z = cz - nz * mid, y; if (!w.hasChunk((int) Math.floor(cx) >> 4, (int) Math.floor(cz) >> 4)) continue;
            if (wet) { Double top = LineEntity.afloat(w, e, w.getHeight(Heightmap.Types.WORLD_SURFACE, (int) Math.floor(cx), (int) Math.floor(cz)), new Vec3(x, 0, z), new Vec3(nx, 0, nz), new int[2]); if (top == null || top.isNaN() || Math.abs(top - p.getY()) > 40) continue; y = top; }
            else {
                double lo = 1e9, hi = -1e9; boolean ok = true; int n = Math.max(1, (int) Math.ceil(half / 1.4)), m = Math.max(1, (int) Math.ceil(side / 1.4));
                for (int i = -n; i <= n && ok; i++) for (int j = -m; j <= m && ok; j++) { int bx = (int) Math.floor(cx + nx * i * half / n - nz * j * side / m), bz = (int) Math.floor(cz + nz * i * half / n + nx * j * side / m); if (!w.hasChunk(bx >> 4, bz >> 4)) { ok = false; break; } int g = w.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz); if (!w.getFluidState(new BlockPos(bx, g - 1, bz)).isEmpty()) ok = false; lo = Math.min(lo, g); hi = Math.max(hi, g); }
                if (!ok || hi - lo > 1 || Math.abs(hi - p.getY()) > 5) continue; y = hi + 0.1 + (e instanceof AircraftEntity j ? j.airframe().gearLeft.z + j.airframe().wheelR : Breakup.height(e));
            }
            double r = Math.max(half, side), low = y - 6; if (!w.getEntities(e, new net.minecraft.world.phys.AABB(cx - r, low, cz - r, cx + r, y + 8, cz + r), q -> q instanceof Heavy || q instanceof Player && Math.hypot(q.getX() - cx, q.getZ() - cz) < r - 1.5 && !wet).isEmpty()) continue;
            e.setPos(x, y, z); e.setYRot((float) yaw); var b = ((Heavy) e).rigid(); b.pos = new V3(x, y, z); b.vel = V3.ZERO; b.omega = V3.ZERO; if (e instanceof ShipEntity s) s.face(Math.PI - Math.toRadians(yaw)); else if (e instanceof LunEntity u) u.face(Math.PI - Math.toRadians(yaw)); else b.q = Quat.fromYawPitchRoll((float) yaw, 0, 0); if (e instanceof AircraftEntity j) { j.st.gear = 1; j.writeSynced(); } return true;
        }
        return false;
    }
    /** For the trials. */
    public static List<Lot> lots() { return book.lots; }
}
