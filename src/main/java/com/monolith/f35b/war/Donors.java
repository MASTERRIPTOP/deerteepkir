package com.monolith.f35b.war;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.suit.Camo;
import com.monolith.f35b.suit.Livery;
import com.monolith.f35b.suit.Staff;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Kits for those who serve, thanks for those who support the server, and the codes one can give away. What has been paid for lies beside the game and not in the world, so a new world does not lose it, and it is written at once. */
public final class Donors {
    static final class Donor { String name = "", id = "", tier = ""; long until, since; List<String> orders = new ArrayList<>(); }
    static final class Promo { String code = "", tier = "", kit = ""; int days, left = 1; long money, until; Set<String> used = new HashSet<>(); }
    static final class Goal { String name = "", unit = "₽"; double need, have; int reached; }
    static final class Book { Map<String, Donor> donors = new LinkedHashMap<>(); Map<String, Promo> promos = new LinkedHashMap<>(); Goal goal; Set<String> orders = new HashSet<>(); }
    static Book book = new Book();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static Path file() { return Conf.dir().resolve("donors.json"); }

    // ------------------------------------------------------------------ the book
    static void load() { book = new Book(); try { if (Files.isRegularFile(file())) { Book b = GSON.fromJson(Files.readString(file()), new TypeToken<Book>() { }.getType()); if (b != null) book = b; } } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] donors.json: " + e); try { Files.copy(file(), file().resolveSibling("donors.broken-" + System.currentTimeMillis() + ".json")); } catch (IOException ignored) { } } }
    static boolean save() { try { Files.createDirectories(Conf.dir()); Path t = file().resolveSibling("donors.tmp"); Files.write(t, GSON.toJson(book).getBytes(StandardCharsets.UTF_8)); Files.move(t, file(), StandardCopyOption.REPLACE_EXISTING); return true; } catch (IOException e) { System.err.println("[monolith_f35b] donors.json: " + e); return false; } }
    static void write(String line) { try { Files.createDirectories(Conf.dir()); Files.writeString(Conf.dir().resolve("donate-log.txt"), Instant.now().truncatedTo(ChronoUnit.SECONDS) + "  " + line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND); } catch (IOException e) { System.err.println("[monolith_f35b] donate-log: " + e); } }
    static Conf.Tier tierOf(String id) { for (Conf.Tier t : Conf.donate.tiers) if (t.id.equals(id)) return t; return null; }
    private static int height(String id) { for (int i = 0; i < Conf.donate.tiers.size(); i++) if (Conf.donate.tiers.get(i).id.equals(id)) return i; return -1; }
    static Donor donor(String name) { return book.donors.get(name.toLowerCase(Locale.ROOT)); }
    private static Donor donor(ServerPlayer p) { Donor d = donor(p.getGameProfile().name()); if (d != null && (d.id.isEmpty() || d.id.equals(p.getStringUUID()))) return d; for (Donor o : book.donors.values()) if (o.id.equals(p.getStringUUID())) return o; return null; }
    static boolean runs(Donor d) { return d != null && !d.tier.isEmpty() && (d.until == 0 || d.until > War.now()); }
    /** What he supports the server with, or null. */
    static Conf.Tier tier(ServerPlayer p) { Donor d = donor(p); return runs(d) ? tierOf(d.tier) : null; }
    static boolean may(ServerPlayer p, String perk) { Conf.Tier t = tier(p); return t != null && t.perks.contains(perk) || Staff.commander(p); }
    /** Somebody at the door of a full server. */
    public static boolean slot(String id, String name) { if (War.server == null) return false; Donor d = donor(name); if (d == null || !d.id.isEmpty() && !d.id.equals(id)) { d = null; for (Donor o : book.donors.values()) if (o.id.equals(id)) d = o; } Conf.Tier t = runs(d) ? tierOf(d.tier) : null; return t != null && t.perks.contains("slot"); }

    /** From the shop: days 0 for ever; the same order never twice. The answer for the console. */
    static String give(String name, String tier, int days, String order) {
        Conf.Tier t = tierOf(tier); if (t == null) return "нет такого статуса: " + tier; if (!order.isEmpty() && !book.orders.add(order)) return "заказ " + order + " уже выдан"; Donor d = book.donors.computeIfAbsent(name.toLowerCase(Locale.ROOT), k -> new Donor()); long now = War.now(); d.name = name; if (d.id.isEmpty()) { String id = War.idOf(name); if (id != null) d.id = id; }
        boolean same = runs(d) && d.tier.equals(tier), higher = runs(d) && height(d.tier) > height(tier); if (higher) { if (!order.isEmpty()) book.orders.remove(order); return name + " уже имеет статус выше: " + d.tier; }
        if (!same) { d.tier = tier; d.since = now; d.until = days <= 0 ? 0 : now + days * 86_400_000L; } else if (days <= 0) d.until = 0; else if (d.until != 0) d.until += days * 86_400_000L; if (!order.isEmpty()) { d.orders.add(order); }
        boolean ok = save(); write("+ " + name + " " + tier + " " + (days <= 0 ? "навсегда" : days + " д") + (order.isEmpty() ? "" : " заказ " + order)); ServerPlayer p = War.server.getPlayerList().getPlayerByName(name); if (p != null) { War.card(p, "Спасибо за поддержку!", "Thank you for your support!", "Статус: " + t.ru, "Status: " + t.en, t.rgb() & 0xFFFFFF); War.tag(p); War.mine(p); }
        com.monolith.f35b.os.Link.tell("ml:donate", name, t.ru + "|" + (d.until == 0 ? 0 : Math.max(1, days)) + "|" + t.star);
        return (ok ? "" : "НЕ ЗАПИСАНО НА ДИСК! ") + name + ": " + tier + (d.until == 0 ? " навсегда" : " до " + Instant.ofEpochMilli(d.until).truncatedTo(ChronoUnit.MINUTES));
    }
    static String take(String name) { Donor d = donor(name); if (d == null) return "нет такого: " + name; d.tier = ""; d.until = 0; save(); write("- " + name); ServerPlayer p = War.server.getPlayerList().getPlayerByName(name); if (p != null) { War.tag(p); War.mine(p); } return name + ": статус снят"; }
    static String info(String name) { Donor d = donor(name); return !runs(d) ? name + ": статуса нет" : d.name + ": " + d.tier + (d.until == 0 ? " навсегда" : " до " + Instant.ofEpochMilli(d.until).truncatedTo(ChronoUnit.MINUTES)) + ", заказов " + d.orders.size(); }

    static void joined(ServerPlayer p) {
        Donor d = donor(p); if (d == null) return; String n = p.getGameProfile().name(); if (!d.id.equals(p.getStringUUID()) || !d.name.equals(n)) { d.id = p.getStringUUID(); if (!d.name.equals(n)) { book.donors.values().remove(d); d.name = n; book.donors.put(n.toLowerCase(Locale.ROOT), d); } save(); }
        Conf.Tier t = tier(p); if (t != null && t.perks.contains("join") && War.now() - SAID.getOrDefault(n, 0L) > 15 * 60_000L) { SAID.put(n, War.now()); for (ServerPlayer o : War.players()) if (o != p) War.card(o, t.star + " " + n, t.star + " " + n, t.ru + " на сервере", t.en + " is here", t.rgb() & 0xFFFFFF); }
    }
    private static final Map<String, Long> SAID = new HashMap<>();
    private static final Set<String> ENDED = new HashSet<>();
    static void minute() { for (ServerPlayer p : War.players()) { Donor d = donor(p); if (d != null && !d.tier.isEmpty() && !runs(d) && ENDED.add(d.name + d.until)) { Conf.Tier t = tierOf(d.tier); War.note(p, "Статус закончился: " + (t == null ? d.tier : t.ru), "Your status has run out: " + (t == null ? d.tier : t.en)); War.tag(p); } } }

    // ------------------------------------------------------------------ the common goal: when it is reached everybody gets something
    static String goal(double n) {
        Goal g = book.goal; if (g == null || g.need <= 0) return "цель не задана: /monolith goal set"; boolean was = g.have >= g.need; g.have = Math.max(0, g.have + n); save(); write("цель " + (n >= 0 ? "+" : "") + n); for (ServerPlayer p : War.players()) War.mine(p);
        if (!was && g.have >= g.need) { g.reached++; save(); int h = Math.max(1, Conf.donate.goal_reward_hours); War.st.bonus = Math.max(War.st.bonus, War.now()) + h * 3_600_000L; War.log("Цель собрана: " + g.name + "! Награды ×1,5 для всех на " + h + " ч", "The goal is reached: " + g.name + "! Rewards ×1.5 for everybody, " + h + " h"); for (ServerPlayer p : War.players()) { War.card(p, "ЦЕЛЬ СОБРАНА!", "THE GOAL IS REACHED!", "Награды ×1,5 для всех на " + h + " ч", "Rewards ×1.5 for everybody, " + h + " h", 0xF0B04A); salute(p, 0xF0B04A); War.mine(p); } }
        return g.name + ": " + (long) g.have + " из " + (long) g.need;
    }

    // ------------------------------------------------------------------ fireworks
    static void rocket(ServerLevel l, double x, double y, double z, int a, int b) { ItemStack s = new ItemStack(Items.FIREWORK_ROCKET); var shapes = FireworkExplosion.Shape.values(); s.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(shapes[l.random.nextInt(2)], IntList.of(a, b), IntList.of(a), true, true)))); l.addFreshEntity(new FireworkRocketEntity(l, x, y, z, s)); }
    private static void salute(ServerPlayer p, int c) { for (int i = 0; i < 7; i++) { double a = i * Math.PI * 2 / 7; rocket(p.level(), p.getX() + Math.cos(a) * 6, p.getY() + 1, p.getZ() + Math.sin(a) * 6, c, 0xFFFFFF); } }

    // ------------------------------------------------------------------ what is asked for
    private static final Map<ServerPlayer, long[]> TRIES = new WeakHashMap<>();
    static void hear(ServerPlayer p, String op, CompoundTag t) {
        War.Man m = War.man(p); long now = War.now();
        switch (op) {
            case "kit" -> kit(p, m, t.getStringOr("id", ""));
            case "promo" -> promo(p, t.getStringOr("code", ""));
            case "plain" -> { m.plain = t.getBooleanOr("on", false); War.dirty = true; War.tag(p); }
            case "salute" -> { if (!may(p, "salute")) return; if (now - m.saluted < 10 * 60_000L) { War.note(p, "Салют раз в 10 минут", "A salute once in 10 minutes"); return; } if (!p.level().canSeeSky(p.blockPosition())) { War.note(p, "Нужно открытое небо", "It needs the open sky"); return; } m.saluted = now; War.Nation n = War.nation(p); Conf.Tier k = tier(p); salute(p, n != null ? War.COLOURS[n.color] : k != null ? k.rgb() & 0xFFFFFF : 0xF0B04A); }
            case "paint" -> { String c = t.getStringOr("camo", ""); if (!Camo.EXTRA.contains(c)) return; if (!mayWear(p, c)) { War.note(p, "Этот камуфляж не открыт", "This camouflage is not open to you"); return; } int n = Livery.dress(p, c, t.getBooleanOr("all", false)); War.note(p, n == 0 ? "Сядь за руль или поставь технику рядом" : "Покрашено машин: " + n, n == 0 ? "Take the wheel or put a vehicle near you" : "Vehicles painted: " + n); }
            default -> { }
        }
    }
    /** The camouflage of the supporters is for them; every other one is for everybody. */
    public static boolean mayWear(ServerPlayer p, String camo) { if (!Camo.EXTRA.contains(camo)) return true; Conf.Tier t = tier(p); return t != null && t.camos.contains(camo) || Staff.commander(p); }

    record Lot(Item item, int n) { }
    static List<Lot> lots(Conf.Kit k) { List<Lot> l = new ArrayList<>(); for (String s : k.items) { String[] w = s.trim().split("\\s+"); Item i = Market.item(w[0]); int n = 1; try { if (w.length > 1) n = Integer.parseInt(w[1]); } catch (NumberFormatException ignored) { } if (i != null && n > 0) l.add(new Lot(i, Math.min(n, 640))); } return l; }
    private static Conf.Kit kitOf(String id) { for (Conf.Kit k : Conf.kits) if (k.id.equals(id)) return k; return null; }
    private static boolean opened(ServerPlayer p, War.Man m, Conf.Kit k) { if (Jobs.level(m.xp) < k.level) return false; if (k.tier.isEmpty()) return true; Conf.Tier t = tier(p); return t != null && height(t.id) >= height(k.tier) && height(k.tier) >= 0 || Staff.commander(p); }
    /** Until when it is shut; Long.MAX_VALUE for one that is given once. */
    private static long shut(War.Man m, Conf.Kit k) { Long last = m.kits.get(k.id); return last == null ? 0 : k.once ? Long.MAX_VALUE : last + (long) (k.hours * 3_600_000L); }
    private static void kit(ServerPlayer p, War.Man m, String id) {
        Conf.Kit k = kitOf(id); if (k == null) return; if (!opened(p, m, k)) { War.note(p, k.tier.isEmpty() ? "Нужен уровень " + k.level : "Набор для поддержавших сервер", k.tier.isEmpty() ? "It needs level " + k.level : "A kit for supporters"); return; } if (War.now() < shut(m, k)) { War.note(p, "Набор ещё не готов", "The kit is not ready yet"); return; }
        if (!hand(p, k)) return; m.kits.put(k.id, War.now()); War.dirty = true; War.note(p, "Набор получен: " + k.ru, "You have the kit: " + k.en);
    }
    /** All of it or nothing. */
    private static boolean hand(ServerPlayer p, Conf.Kit k) {
        int need = 0, free = 0; List<Lot> l = lots(k); if (l.isEmpty()) return false; for (Lot q : l) { int most = new ItemStack(q.item).getMaxStackSize(); need += (q.n + most - 1) / most; } for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) free++; if (free < need) { War.note(p, "Освободи места в инвентаре: " + need, "Free so many slots: " + need); return false; }
        for (Lot q : l) for (int left = q.n; left > 0; ) { ItemStack s = new ItemStack(q.item); s.setCount(Math.min(left, s.getMaxStackSize())); left -= s.getCount(); if (!p.getInventory().add(s)) p.drop(s, false); } return true;
    }
    private static void promo(ServerPlayer p, String code) {
        long now = War.now(); long[] q = TRIES.computeIfAbsent(p, k -> new long[2]); if (now - q[1] > 10 * 60_000L) { q[0] = 0; q[1] = now; } if (++q[0] > 6) { War.note(p, "Слишком много попыток. Подожди 10 минут", "Too many tries. Wait 10 minutes"); return; }
        Promo c = book.promos.get(code.strip().toUpperCase(Locale.ROOT)); String me = p.getStringUUID(); if (c == null || c.left <= 0 || c.until != 0 && now > c.until) { War.note(p, "Такого промокода нет", "There is no such code"); return; } if (c.used.contains(me)) { War.note(p, "Ты уже ввёл этот код", "You have used this code"); return; }
        Conf.Kit k = c.kit.isEmpty() ? null : kitOf(c.kit); if (k != null && !hand(p, k)) return; q[0] = 0; c.used.add(me); c.left--; War.Man m = War.man(p); if (c.money > 0) { m.money += c.money; War.dirty = true; } save(); write("код " + c.code + ": " + p.getGameProfile().name()); String s = c.tier.isEmpty() ? "" : give(p.getGameProfile().name(), c.tier, c.days, "");
        War.card(p, "Промокод принят", "The code is good", (c.money > 0 ? "+" + War.num(c.money) + " кр " : "") + (k != null ? k.ru + " " : "") + (tierOf(c.tier) == null ? "" : tierOf(c.tier).ru), (c.money > 0 ? "+" + War.num(c.money) + " cr " : "") + (k != null ? k.en + " " : "") + (tierOf(c.tier) == null ? "" : tierOf(c.tier).en), 0xF0B04A);
    }

    static void write(ServerPlayer p, War.Man m, CompoundTag t) {
        long now = War.now(); ListTag kits = new ListTag(), tiers = new ListTag(); Donor d = donor(p); Conf.Tier mine = tier(p); boolean boss = Staff.commander(p);
        for (Conf.Kit k : Conf.kits) { List<Lot> l = lots(k); if (l.isEmpty()) continue; CompoundTag c = new CompoundTag(); c.putString("id", k.id); c.putString("ru", k.ru); c.putString("en", k.en); c.putString("icon", k.icon); c.putInt("l", k.level); c.putString("tier", k.tier); c.putBoolean("may", opened(p, m, k)); long s = shut(m, k); c.putLong("in", s == Long.MAX_VALUE ? -1 : Math.max(0, s - now)); c.putInt("h", (int) Math.round(k.hours)); c.putBoolean("once", k.once); ListTag i = new ListTag(); for (Lot q : l) { CompoundTag x = new CompoundTag(); x.putString("i", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(q.item).toString()); x.putInt("n", q.n); i.add(x); } c.put("items", i); kits.add(c); }
        for (Conf.Tier k : Conf.donate.tiers) { CompoundTag c = new CompoundTag(); c.putString("id", k.id); c.putString("ru", k.ru); c.putString("en", k.en); c.putInt("c", k.rgb()); c.putString("star", k.star); c.putString("price", k.price); c.putString("aru", k.about_ru); c.putString("aen", k.about_en); tiers.add(c); }
        t.put("kits", kits); t.put("tiers", tiers); t.putString("tier", mine == null ? "" : mine.id); t.putLong("until", mine == null || d.until == 0 ? 0 : d.until); t.putString("site", Conf.donate.site); t.putBoolean("plain", m.plain); t.putLong("nowms", now); ListTag camos = new ListTag(), perks = new ListTag(); for (String c : Camo.EXTRA) if (mayWear(p, c)) camos.add(net.minecraft.nbt.StringTag.valueOf(c)); for (String k : Conf.PERKS) if (boss || mine != null && mine.perks.contains(k)) perks.add(net.minecraft.nbt.StringTag.valueOf(k)); t.put("camos", camos); t.put("perks", perks);
        Goal g = book.goal; if (g != null && g.need > 0) { t.putString("goal", g.name); t.putString("unit", g.unit); t.putDouble("need", g.need); t.putDouble("have", g.have); t.putInt("gh", Conf.donate.goal_reward_hours); }
    }
    private Donors() { }
}
