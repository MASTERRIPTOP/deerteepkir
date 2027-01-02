package com.monolith.f35b.war;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** What everybody carried a while ago: written down every few minutes, when he comes, goes and dies, and given back by the staff. What he has at that moment is written down first, so that this too can be undone. */
public final class Rollback {
    private Rollback() { }
    private static final int MOST = 60;
    /** One player's: the newest first; and what waits for him till he comes. */
    static final class Book { String name = ""; final List<CompoundTag> snaps = new ArrayList<>(); CompoundTag due; }
    /** Those who are in the game. */
    private static final Map<UUID, Book> BOOK = new HashMap<>();
    /** What is on its way to the disk. */
    private static final Map<UUID, CompoundTag> LATE = new ConcurrentHashMap<>();

    static void init() {
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> come(h.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { snap(h.getPlayer(), "выход"); BOOK.remove(h.getPlayer().getUUID()); });
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, n) -> { if (e instanceof ServerPlayer p) { snap(p, "смерть"); falls(p); } return true; });
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e instanceof ItemEntity i) lies(i); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { int m = Conf.main.keep_inventory_minutes; if (m > 0 && s.getTickCount() % (m * 1200) == 600) for (ServerPlayer p : s.getPlayerList().getPlayers()) snap(p, "по часам"); if (!SWEEP.isEmpty()) { SWEEP.forEach(Entity::discard); SWEEP.clear(); } });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { for (UUID id : List.copyOf(LATE.keySet())) put(s, id, LATE.get(id)); BOOK.clear(); TEST.clear(); SWEEP.clear(); gone = null; dead = null; });
    }
    /** He comes: what the staff has given back to him in his absence is his now. */
    private static void come(ServerPlayer p) {
        Book b = book(p); CompoundTag due = b.due; snap(p, "вход"); if (due == null) return; b.due = null; snap(p, "до отката"); int k = give(p, due); write(p.level().getServer(), p.getUUID(), b); War.note(p, "Тебе вернули вещи: " + k, "Your things are back: " + k);
    }

    // ------------------------------------------------------------------ the book
    private static Path file(MinecraftServer s, UUID id) { return s.getWorldPath(LevelResource.ROOT).resolve("monolith").resolve("inventories").resolve(id + ".dat"); }
    static Book book(ServerPlayer p) { Book b = BOOK.computeIfAbsent(p.getUUID(), id -> load(p.level().getServer(), id)); b.name = p.getGameProfile().name(); return b; }
    /** Of somebody who may not be here. */
    static Book book(MinecraftServer s, UUID id) { Book b = BOOK.get(id); return b != null ? b : load(s, id); }
    private static Book load(MinecraftServer s, UUID id) {
        Book b = new Book(); CompoundTag o = LATE.get(id); Path f = file(s, id); if (o == null && Files.isRegularFile(f)) try { o = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap()); } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] inventories: " + f + ": " + e); }
        if (o != null) { b.name = o.getStringOr("name", ""); for (var x : o.getListOrEmpty("snaps")) if (x instanceof CompoundTag c) b.snaps.add(c); if (o.get("due") instanceof CompoundTag c) b.due = c; } return b;
    }
    private static void write(MinecraftServer s, UUID id, Book b) {
        CompoundTag o = new CompoundTag(); ListTag all = new ListTag(); all.addAll(b.snaps); o.put("snaps", all.copy()); o.putString("name", b.name); if (b.due != null) o.put("due", b.due.copy()); LATE.put(id, o); CompletableFuture.runAsync(() -> put(s, id, o));
    }
    private static synchronized void put(MinecraftServer s, UUID id, CompoundTag o) {
        if (o == null || LATE.get(id) != o) return; Path f = file(s, id); try { Files.createDirectories(f.getParent()); Path n = f.resolveSibling(f.getFileName() + ".new"); NbtIo.writeCompressed(o, n); Files.move(n, f, StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { System.err.println("[monolith_f35b] inventories: " + e); } LATE.remove(id, o);
    }
    /** Writes down what he has now, unless it is what was written down last; a death is written down always. */
    public static void snap(ServerPlayer p, String why) {
        if (Conf.main.keep_inventory_minutes <= 0 || p.level().getServer() == null || Arena.here(p.level())) return; var ops = p.level().getServer().registryAccess().createSerializationContext(NbtOps.INSTANCE); ListTag l = new ListTag(); var v = p.getInventory();
        try { for (int i = 0; i < v.getContainerSize(); i++) { ItemStack a = v.getItem(i); if (a.isEmpty()) continue; CompoundTag c = new CompoundTag(); c.putInt("s", i); c.put("i", ItemStack.CODEC.encodeStart(ops, a).getOrThrow()); l.add(c); } } catch (RuntimeException e) { System.err.println("[monolith_f35b] inventories: " + p.getGameProfile().name() + ": " + e); return; }
        Book b = book(p); if (why.equals("смерть") ? l.isEmpty() : b.snaps.isEmpty() ? l.isEmpty() : b.snaps.get(0).getListOrEmpty("items").equals(l)) return;
        CompoundTag t = new CompoundTag(); t.put("items", l); t.putLong("at", System.currentTimeMillis()); t.putString("why", why); t.putInt("x", p.getBlockX()); t.putInt("y", p.getBlockY()); t.putInt("z", p.getBlockZ()); t.putString("d", p.level().dimension().identifier().getPath()); b.snaps.add(0, t); while (b.snaps.size() > MOST) b.snaps.remove(b.snaps.size() - 1);
        write(p.level().getServer(), p.getUUID(), b);
    }
    static List<ItemStack> things(MinecraftServer s, CompoundTag t, List<Integer> at) { var ops = s.registryAccess().createSerializationContext(NbtOps.INSTANCE); List<ItemStack> l = new ArrayList<>(); for (var x : t.getListOrEmpty("items")) if (x instanceof CompoundTag c) ItemStack.CODEC.parse(ops, c.get("i")).result().ifPresent(i -> { l.add(i); if (at != null) at.add(c.getIntOr("s", 0)); }); return l; }

    // ------------------------------------------------------------------ the heap of the dead
    private static final String HEAP = "monolith_heap_";
    /** Who is dying in this very tick, and the moment his picture bears. */
    private static ServerPlayer dead; private static long deadAt; private static int deadTick;
    /** The deaths that have been undone: what lies on the ground of them must go, or there would be two of everything. */
    private static Set<Long> gone;
    private static final List<Entity> SWEEP = new ArrayList<>();
    private static void falls(ServerPlayer p) { List<CompoundTag> b = book(p).snaps; if (b.isEmpty() || !b.get(0).getStringOr("why", "").equals("смерть")) return; dead = p; deadAt = b.get(0).getLongOr("at", 0); deadTick = p.level().getServer().getTickCount(); }
    /** An item comes to lie in the world: what falls out of the dead is marked with his death, and what bears the mark of a death undone goes. */
    private static void lies(ItemEntity i) {
        MinecraftServer s = i.level().getServer(); if (s == null) return;
        if (dead != null && deadTick == s.getTickCount() && dead.level() == i.level() && i.distanceToSqr(dead) < 16) { i.addTag(HEAP + deadAt); return; }
        for (String t : i.getTags()) if (t.startsWith(HEAP)) try { if (gone(s).contains(Long.parseLong(t.substring(HEAP.length())))) { i.setNeverPickUp(); SWEEP.add(i); } return; } catch (NumberFormatException e) { return; }
    }
    private static Path heaps(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("monolith").resolve("inventories").resolve("heaps.dat"); }
    private static Set<Long> gone(MinecraftServer s) {
        if (gone != null) return gone; gone = new LinkedHashSet<>(); Path f = heaps(s); if (Files.isRegularFile(f)) try { for (long x : NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap()).getLongArray("gone").orElse(new long[0])) gone.add(x); } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] inventories: " + f + ": " + e); } return gone;
    }
    /** His things come back to him: the same things are taken off the ground where he fell, now or when somebody comes there again. What it has come to, in words. */
    private static String clear(MinecraftServer s, CompoundTag t) {
        if (!t.getStringOr("why", "").equals("смерть")) return ""; long at = t.getLongOr("at", 0); Set<Long> g = gone(s); g.add(at); while (g.size() > 2000) g.remove(g.iterator().next());
        CompoundTag o = new CompoundTag(); o.putLongArray("gone", g.stream().mapToLong(Long::longValue).toArray()); try { Files.createDirectories(heaps(s).getParent()); NbtIo.writeCompressed(o, heaps(s)); } catch (IOException e) { System.err.println("[monolith_f35b] inventories: " + e); }
        int n = 0; for (ServerLevel l : s.getAllLevels()) { List<Entity> heap = new ArrayList<>(); for (Entity e : l.getAllEntities()) if (e instanceof ItemEntity && e.getTags().contains(HEAP + at)) heap.add(e); n += heap.size(); heap.forEach(Entity::discard); }
        if (n > 0) return ". Выпавшее при смерти убрал с земли: " + n; for (ServerLevel l : s.getAllLevels()) if (l.dimension().identifier().getPath().equals(t.getStringOr("d", "")) && l.hasChunk(t.getIntOr("x", 0) >> 4, t.getIntOr("z", 0) >> 4)) return ". Выпавшего при смерти на земле уже нет"; return ". Выпавшее при смерти пропадёт с земли само";
    }

    // ------------------------------------------------------------------ the words of the staff
    /** What there is of him, a line for each time; a press on a line puts the command into the chat. */
    static int list(CommandSourceStack who, ServerPlayer p) { snap(p, "сейчас"); return list(who, book(p)); }
    static int list(CommandSourceStack who, Book b) {
        if (b.snaps.isEmpty()) { who.sendSuccess(() -> Component.literal("снимков вещей ещё нет: " + b.name), false); return 1; }
        var t = Component.literal("Вещи игрока " + b.name + ". Нажми на строку и отправь: вернётся то, что было тогда.").withColor(0xF0B04A); DateTimeFormatter f = DateTimeFormatter.ofPattern("dd.MM HH:mm"); int n = 0;
        for (CompoundTag c : b.snaps) {
            n++; if (n > 15) break; Map<String, ItemStack> kind = new LinkedHashMap<>(); Map<String, Integer> sum = new HashMap<>(); for (ItemStack i : things(who.getServer(), c, null)) { String k = i.getItem() + "|" + i.getHoverName().getString(); kind.putIfAbsent(k, i); sum.merge(k, i.getCount(), Integer::sum); }
            String cmd = "/monolith inv " + b.name + " " + n; t.append("\n").append(Component.literal(n + ". " + f.format(Instant.ofEpochMilli(c.getLongOr("at", 0)).atZone(War.zone())) + " " + c.getStringOr("why", "") + "  ").withStyle(y -> y.withColor(0x4CD08C).withClickEvent(new ClickEvent.SuggestCommand(cmd))));
            int k = 0; for (var e : kind.entrySet()) { if (k >= 5) { t.append(Component.literal(" и ещё " + (kind.size() - 5)).withColor(0x98A4B0)); break; } int q = sum.get(e.getKey()); t.append(Component.literal(k++ > 0 ? ", " : "").append(e.getValue().getHoverName()).append(q > 1 ? " ×" + q : "").withColor(0xC8D0D8)); } if (kind.isEmpty()) t.append(Component.literal("пусто").withColor(0x98A4B0));
        }
        who.sendSuccess(() -> t, false); return n;
    }
    /** Which of them is meant: by its number in the list, or by the second it was made, for the numbers move on while somebody reads the list. */
    static int which(Book b, int n) { if (n <= 99) return n; for (int i = 0; i < b.snaps.size(); i++) if (b.snaps.get(i).getLongOr("at", 0) / 1000 == n) return i + 1; return 0; }
    /** He has again what he had then; if he is not here, he has it as soon as he comes. */
    static String back(MinecraftServer s, UUID id, int n) {
        ServerPlayer p = s.getPlayerList().getPlayer(id); Book b = p != null ? book(p) : book(s, id); n = which(b, n); if (n < 1 || n > b.snaps.size()) return "такого снимка нет, всего их " + b.snaps.size(); CompoundTag t = b.snaps.get(n - 1);
        String heap = clear(s, t); if (p == null) { b.due = t; write(s, id, b); return "игрока нет в игре: вещи вернутся, как только он зайдёт: " + b.name + heap; }
        snap(p, "до отката"); int k = give(p, t); War.note(p, "Тебе вернули вещи: " + k, "Your things are back: " + k); return "вернул игроку " + b.name + " вещей: " + k + ". То, что было при нём, лежит в снимке «до отката»" + heap;
    }
    /** Everything out of his pockets, and into them what the picture has; an empty picture leaves them empty. */
    private static int give(ServerPlayer p, CompoundTag t) {
        List<Integer> at = new ArrayList<>(); List<ItemStack> l = t == null ? List.of() : things(p.level().getServer(), t, at); p.closeContainer(); var v = p.getInventory(); v.clearContent();
        for (int i = 0; i < l.size(); i++) { int s = at.get(i); if (s >= 0 && s < v.getContainerSize()) v.setItem(s, l.get(i)); else if (!v.add(l.get(i))) p.drop(l.get(i), false); } p.inventoryMenu.broadcastChanges(); p.containerMenu.broadcastFullState(); return l.size();
    }

    /** Who is trying things out: what he had when he began, where, and since when. */
    private static final Map<UUID, Object[]> TEST = new HashMap<>();
    /** The first word begins a trial, the second ends it: he has again what he had, and the land that has been torn up meanwhile is put back. */
    static String test(ServerPlayer p) {
        Object[] t = TEST.remove(p.getUUID()); ServerLevel l = p.level();
        if (t == null) { boolean bare = p.getInventory().isEmpty(); snap(p, "испытания"); List<CompoundTag> b = book(p).snaps; TEST.put(p.getUUID(), new Object[]{bare || b.isEmpty() ? null : b.get(0), l, l.getGameTime(), System.currentTimeMillis()}); return "испытания начались, вещи запомнил. Набери /monolith test ещё раз: вещи вернутся, ямы закроются"; }
        snap(p, "до отката"); for (CompoundTag c : List.copyOf(book(p).snaps)) if (c.getLongOr("at", 0) >= (Long) t[3]) clear(l.getServer(), c); int k = give(p, (CompoundTag) t[0]); return "испытания окончены, вещей вернул: " + k + ". " + Heal.since((ServerLevel) t[1], (Long) t[2]);
    }
    public static int count(ServerPlayer p) { return book(p).snaps.size(); }
}
