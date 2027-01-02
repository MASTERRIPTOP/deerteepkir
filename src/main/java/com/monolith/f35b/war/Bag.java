package com.monolith.f35b.war;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What a player carries, for the owner's bot and for the staff: every slot, what lies in his packs and in his ender chest, and what he carried before; and the hand that takes, mends and gives back.
 * The bot reads the answers as they stand in the log: no more than 25 lines of 300 letters, so a line holds many things. One thing: slot=name*count~per cent left!+how many lie in it; "m:" is this mod.
 */
final class Bag {
    private Bag() { }
    private static final int WIDE = 225;
    private static String id(ItemStack i) { String s = BuiltInRegistries.ITEM.getKey(i.getItem()).toString(); return s.startsWith("minecraft:") ? s.substring(10) : s.startsWith("monolith_f35b:") ? "m:" + s.substring(14) : s; }
    private static String one(ItemStack i) { int in = inside(i).size(); return id(i) + "*" + i.getCount() + (i.isDamageableItem() && i.getDamageValue() > 0 ? "~" + Math.max(1, 100 - 100 * i.getDamageValue() / i.getMaxDamage()) : "") + (i.isEnchanted() ? "!" : "") + (in > 0 ? "+" + in : ""); }
    /** What lies in a thing that holds things: a pack, a shulker box, a bundle. */
    private static List<ItemStack> inside(ItemStack i) { List<ItemStack> l = new ArrayList<>(); var c = i.get(DataComponents.CONTAINER); if (c != null) for (ItemStack q : c.nonEmptyItemsCopy()) l.add(q); var b = i.get(DataComponents.BUNDLE_CONTENTS); if (b != null) for (ItemStack q : b.itemsCopy()) l.add(q); return l; }

    private static List<String> lines(String what, String name, String more, List<Integer> at, List<ItemStack> things) {
        List<String> o = new ArrayList<>(); o.add("bag begin " + what + " " + name + " n=" + things.size() + more); StringBuilder s = new StringBuilder();
        for (int i = 0; i < things.size(); i++) { String q = at.get(i) + "=" + one(things.get(i)); if (s.length() > 0 && s.length() + q.length() > WIDE) { o.add("bag items " + s); s.setLength(0); if (o.size() >= 23) break; } s.append(s.length() > 0 ? ";" : "").append(q); }
        if (s.length() > 0 && o.size() < 24) o.add("bag items " + s); o.add("bag end " + name); return o;
    }
    private static String state(ServerPlayer p) { return " online=true hp=" + Math.round(p.getHealth()) + " food=" + p.getFoodData().getFoodLevel() + " at=" + p.getBlockX() + "," + p.getBlockY() + "," + p.getBlockZ() + " world=" + p.level().dimension().identifier().getPath() + " mode=" + p.gameMode.getGameModeForPlayer().getName() + " when=0"; }
    private static List<String> of(String what, ServerPlayer p, Container c) { List<Integer> at = new ArrayList<>(); List<ItemStack> l = new ArrayList<>(); for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) { at.add(i); l.add(c.getItem(i)); } return lines(what, p.getGameProfile().name(), state(p), at, l); }
    private static List<String> picture(MinecraftServer s, String what, Rollback.Book b, int n) {
        if (n < 1 || n > b.snaps.size()) return List.of("bag none " + b.name); CompoundTag t = b.snaps.get(n - 1); List<Integer> at = new ArrayList<>(); List<ItemStack> l = Rollback.things(s, t, at);
        return lines(what, b.name, " online=false at=" + t.getIntOr("x", 0) + "," + t.getIntOr("y", 0) + "," + t.getIntOr("z", 0) + " world=" + t.getStringOr("d", "") + " when=" + t.getLongOr("at", 0) / 1000 + " why=" + t.getStringOr("why", "").replace(' ', '_') + (b.due == t ? " due=true" : ""), at, l);
    }

    /** What he has now; of one who is away, what he had last. */
    static List<String> see(MinecraftServer s, UUID id) { ServerPlayer p = s.getPlayerList().getPlayer(id); return p != null ? of("now", p, p.getInventory()) : picture(s, "last", Rollback.book(s, id), 1); }
    static List<String> ender(MinecraftServer s, UUID id) { ServerPlayer p = s.getPlayerList().getPlayer(id); return p == null ? List.of("bag away") : of("ender", p, p.getEnderChestInventory()); }
    static List<String> in(MinecraftServer s, UUID id, int slot) { ServerPlayer p = s.getPlayerList().getPlayer(id); if (p == null) return List.of("bag away"); if (slot < 0 || slot >= p.getInventory().getContainerSize()) return List.of("bag none " + slot); List<ItemStack> l = inside(p.getInventory().getItem(slot)); List<Integer> at = new ArrayList<>(); for (int i = 0; i < l.size(); i++) at.add(i); return lines("in" + slot, p.getGameProfile().name(), state(p), at, l); }
    static List<String> snap(MinecraftServer s, UUID id, int n) { ServerPlayer p = s.getPlayerList().getPlayer(id); Rollback.Book b = p != null ? Rollback.book(p) : Rollback.book(s, id); return picture(s, "snap", b, Rollback.which(b, n)); }
    /** Twenty times to a page. */
    static List<String> snaps(MinecraftServer s, UUID id, int page) {
        ServerPlayer p = s.getPlayerList().getPlayer(id); if (p != null) Rollback.snap(p, "сейчас"); Rollback.Book b = p != null ? Rollback.book(p) : Rollback.book(s, id); List<String> o = new ArrayList<>(); o.add("bag begin snaps " + b.name + " n=" + b.snaps.size() + " online=" + (p != null) + " page=" + page);
        for (int i = (page - 1) * 20; i < Math.min(b.snaps.size(), page * 20); i++) { CompoundTag t = b.snaps.get(i); StringBuilder q = new StringBuilder(); int k = 0; for (ItemStack x : Rollback.things(s, t, null)) { if (k++ >= 3) break; q.append(k > 1 ? ";" : "").append(id(x)).append("*").append(x.getCount()); } o.add("bag snap " + (i + 1) + " " + t.getLongOr("at", 0) / 1000 + " " + t.getListOrEmpty("items").size() + " " + t.getStringOr("why", "").replace(' ', '_') + " " + (q.isEmpty() ? "-" : q) + (b.due == t ? " due" : "")); }
        o.add("bag end " + b.name); return o;
    }
    /** One thing in full. */
    static List<String> item(MinecraftServer s, UUID id, boolean ender, int slot) {
        ServerPlayer p = s.getPlayerList().getPlayer(id); if (p == null) return List.of("bag away"); Container c = ender ? p.getEnderChestInventory() : p.getInventory(); if (slot < 0 || slot >= c.getContainerSize() || c.getItem(slot).isEmpty()) return List.of("bag none " + slot); ItemStack i = c.getItem(slot);
        StringBuilder e = new StringBuilder(); for (var x : i.getEnchantments().entrySet()) e.append(e.length() > 0 ? "," : "").append(x.getKey().unwrapKey().map(k -> k.identifier().getPath()).orElse("?")).append(":").append(x.getIntValue()); Component own = i.get(DataComponents.CUSTOM_NAME);
        return List.of("bag item " + slot + " " + one(i) + (e.length() > 0 ? " ench=" + e : "") + (own != null ? " name=" + own.getString().replace('\n', ' ') : ""));
    }

    // ------------------------------------------------------------------ and the hand
    static List<String> take(MinecraftServer s, UUID id, boolean ender, int slot, int count) {
        ServerPlayer p = s.getPlayerList().getPlayer(id); if (p == null) return List.of("bag away"); Container c = ender ? p.getEnderChestInventory() : p.getInventory(); if (slot < 0 || slot >= c.getContainerSize() || c.getItem(slot).isEmpty()) return List.of("bag none " + slot);
        if (!ender) Rollback.snap(p, "до изъятия"); ItemStack was = c.getItem(slot).copy(); int n = count <= 0 ? was.getCount() : Math.min(count, was.getCount()); c.removeItem(slot, n); c.setChanged(); told(p); return List.of("bag done " + id(was) + "*" + n);
    }
    static List<String> clear(MinecraftServer s, UUID id, boolean ender) {
        ServerPlayer p = s.getPlayerList().getPlayer(id); if (p == null) return List.of("bag away"); Container c = ender ? p.getEnderChestInventory() : p.getInventory(); int n = 0; for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) n++; if (!ender) Rollback.snap(p, "до изъятия"); p.closeContainer(); c.clearContent(); told(p); return List.of("bag done all*" + n);
    }
    /** Everything that wears out is as new. */
    static List<String> mend(MinecraftServer s, UUID id) { ServerPlayer p = s.getPlayerList().getPlayer(id); if (p == null) return List.of("bag away"); int n = 0; var v = p.getInventory(); for (int i = 0; i < v.getContainerSize(); i++) { ItemStack q = v.getItem(i); if (q.isDamageableItem() && q.getDamageValue() > 0) { q.setDamageValue(0); n++; } } told(p); return List.of("bag done mended*" + n); }
    private static void told(ServerPlayer p) { p.inventoryMenu.broadcastChanges(); p.containerMenu.broadcastChanges(); }

    /** His pockets or his ender chest before the eyes of the staff, as a chest: what is taken out or put in is so at once. */
    static String open(ServerPlayer boss, ServerPlayer p, boolean ender) {
        Container of = ender ? p.getEnderChestInventory() : p.getInventory(); int n = Math.min(54, of.getContainerSize()); if (!ender) Rollback.snap(p, "до изъятия");
        Container c = new Container() {
            @Override public int getContainerSize() { return 54; }
            @Override public boolean isEmpty() { return of.isEmpty(); }
            @Override public ItemStack getItem(int i) { return i < n ? of.getItem(i) : ItemStack.EMPTY; }
            @Override public ItemStack removeItem(int i, int k) { ItemStack r = i < n ? of.removeItem(i, k) : ItemStack.EMPTY; of.setChanged(); return r; }
            @Override public ItemStack removeItemNoUpdate(int i) { return i < n ? of.removeItemNoUpdate(i) : ItemStack.EMPTY; }
            @Override public void setItem(int i, ItemStack s) { if (i < n) { of.setItem(i, s); of.setChanged(); } else if (!s.isEmpty()) { ItemStack back = s.copy(); s.setCount(0); boss.getInventory().placeItemBackInInventory(back); } }
            @Override public void setChanged() { of.setChanged(); }
            @Override public boolean stillValid(Player q) { return !p.hasDisconnected() && !p.isRemoved(); }
            @Override public void clearContent() { }
        };
        boss.openMenu(new SimpleMenuProvider((no, inv, q) -> new ChestMenu(MenuType.GENERIC_9x6, no, inv, c, 6), Component.literal(p.getGameProfile().name() + (ender ? ": сундук Края" : ": карманы"))));
        return ender ? "сундук Края игрока " + p.getGameProfile().name() : "карманы игрока " + p.getGameProfile().name() + ": сверху пояс, ниже сумка, в пятом ряду ботинки, штаны, броня, шлем и вторая рука";
    }
}
