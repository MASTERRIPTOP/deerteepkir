package com.monolith.f35b.war;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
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
import net.minecraft.server.level.ServerPlayer;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** What everybody carried a while ago: written down every few minutes, when he comes, goes and dies, and given back by the staff. What he has at that moment is written down first, so that this too can be undone. */
public final class Rollback {
    private Rollback() { }
    private static final int MOST = 40;
    /** The newest first. */
    private static final Map<UUID, List<CompoundTag>> BOOK = new HashMap<>();

    static void init() {
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> snap(h.getPlayer(), "вход"));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { snap(h.getPlayer(), "выход"); BOOK.remove(h.getPlayer().getUUID()); });
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, n) -> { if (e instanceof ServerPlayer p) snap(p, "смерть"); return true; });
        ServerTickEvents.END_SERVER_TICK.register(s -> { int m = Conf.main.keep_inventory_minutes; if (m > 0 && s.getTickCount() % (m * 1200) == 600) for (ServerPlayer p : s.getPlayerList().getPlayers()) snap(p, "по часам"); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> BOOK.clear());
    }
    private static Path file(MinecraftServer s, UUID id) { return s.getWorldPath(LevelResource.ROOT).resolve("monolith").resolve("inventories").resolve(id + ".dat"); }
    private static List<CompoundTag> book(ServerPlayer p) {
        return BOOK.computeIfAbsent(p.getUUID(), id -> {
            List<CompoundTag> l = new ArrayList<>(); Path f = file(p.level().getServer(), id); if (Files.isRegularFile(f)) try { for (var x : NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap()).getListOrEmpty("snaps")) if (x instanceof CompoundTag c) l.add(c); } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] inventories: " + f + ": " + e); } return l;
        });
    }
    /** Writes down what he has now, unless it is what was written down last. */
    public static void snap(ServerPlayer p, String why) {
        if (Conf.main.keep_inventory_minutes <= 0 || p.level().getServer() == null || Arena.here(p.level())) return; var ops = p.level().getServer().registryAccess().createSerializationContext(NbtOps.INSTANCE); ListTag l = new ListTag(); var v = p.getInventory();
        try { for (int i = 0; i < v.getContainerSize(); i++) { ItemStack a = v.getItem(i); if (a.isEmpty()) continue; CompoundTag c = new CompoundTag(); c.putInt("s", i); c.put("i", ItemStack.CODEC.encodeStart(ops, a).getOrThrow()); l.add(c); } } catch (RuntimeException e) { System.err.println("[monolith_f35b] inventories: " + p.getGameProfile().name() + ": " + e); return; }
        List<CompoundTag> b = book(p); if (b.isEmpty() ? l.isEmpty() : b.get(0).getListOrEmpty("items").equals(l)) return;
        CompoundTag t = new CompoundTag(); t.put("items", l); t.putLong("at", System.currentTimeMillis()); t.putString("why", why); t.putInt("x", p.getBlockX()); t.putInt("y", p.getBlockY()); t.putInt("z", p.getBlockZ()); t.putString("d", p.level().dimension().identifier().getPath()); b.add(0, t); while (b.size() > MOST) b.remove(b.size() - 1);
        CompoundTag o = new CompoundTag(); ListTag all = new ListTag(); all.addAll(b); o.put("snaps", all.copy()); o.putString("name", p.getGameProfile().name()); Path f = file(p.level().getServer(), p.getUUID());
        CompletableFuture.runAsync(() -> { synchronized (Rollback.class) { try { Files.createDirectories(f.getParent()); Path n = f.resolveSibling(f.getFileName() + ".new"); NbtIo.writeCompressed(o, n); Files.move(n, f, StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { System.err.println("[monolith_f35b] inventories: " + e); } } });
    }
    private static List<ItemStack> things(ServerPlayer p, CompoundTag t, List<Integer> at) { var ops = p.level().getServer().registryAccess().createSerializationContext(NbtOps.INSTANCE); List<ItemStack> l = new ArrayList<>(); for (var x : t.getListOrEmpty("items")) if (x instanceof CompoundTag c) ItemStack.CODEC.parse(ops, c.get("i")).result().ifPresent(i -> { l.add(i); if (at != null) at.add(c.getIntOr("s", 0)); }); return l; }

    /** What there is of him, a line for each time; a press on a line puts the command into the chat. */
    static int list(CommandSourceStack who, ServerPlayer p) {
        snap(p, "сейчас"); List<CompoundTag> b = book(p); String name = p.getGameProfile().name(); if (b.isEmpty()) { who.sendSuccess(() -> Component.literal("снимков вещей ещё нет: " + name), false); return 1; }
        var t = Component.literal("Вещи игрока " + name + ". Нажми на строку и отправь: вернётся то, что было тогда.").withColor(0xF0B04A); DateTimeFormatter f = DateTimeFormatter.ofPattern("dd.MM HH:mm"); int n = 0;
        for (CompoundTag c : b) {
            n++; if (n > 15) break; List<ItemStack> l = things(p, c, null); Map<String, Integer> sum = new LinkedHashMap<>(); for (ItemStack i : l) sum.merge(i.getHoverName().getString(), i.getCount(), Integer::sum); StringBuilder s = new StringBuilder(); int k = 0; for (var e : sum.entrySet()) { if (k++ >= 5) { s.append(" и ещё ").append(sum.size() - 5); break; } if (k > 1) s.append(", "); s.append(e.getKey()); if (e.getValue() > 1) s.append(" ×").append(e.getValue()); }
            String cmd = "/monolith inv " + name + " " + n; t.append("\n").append(Component.literal(n + ". " + f.format(Instant.ofEpochMilli(c.getLongOr("at", 0)).atZone(War.zone())) + " " + c.getStringOr("why", "")).withStyle(y -> y.withColor(0x4CD08C).withClickEvent(new ClickEvent.SuggestCommand(cmd)))).append(Component.literal("  " + (l.isEmpty() ? "пусто" : s.toString())).withColor(0xC8D0D8));
        }
        who.sendSuccess(() -> t, false); return n;
    }
    /** He has again what he had then. */
    static String back(ServerPlayer p, int n) {
        List<CompoundTag> b = book(p); if (n < 1 || n > b.size()) return "такого снимка нет, всего их " + b.size(); CompoundTag t = b.get(n - 1); List<Integer> at = new ArrayList<>(); List<ItemStack> l = things(p, t, at); snap(p, "до отката"); p.closeContainer(); var v = p.getInventory(); v.clearContent();
        for (int i = 0; i < l.size(); i++) { int s = at.get(i); if (s >= 0 && s < v.getContainerSize()) v.setItem(s, l.get(i)); else if (!v.add(l.get(i))) p.drop(l.get(i), false); } p.inventoryMenu.broadcastChanges(); p.containerMenu.broadcastFullState();
        War.note(p, "Тебе вернули вещи: " + l.size(), "Your things are back: " + l.size()); return "вернул игроку " + p.getGameProfile().name() + " вещей: " + l.size() + ". То, что было при нём, лежит в снимке «до отката»";
    }
    public static int count(ServerPlayer p) { return book(p).size(); }
}
