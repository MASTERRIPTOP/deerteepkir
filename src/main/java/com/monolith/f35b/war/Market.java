package com.monolith.f35b.war;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.suit.Staff;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** One market for everybody: what is brought gets cheaper, what is carried away gets dearer, and slowly everything returns to the usual price. */
final class Market {
    static final class Shelf { double stock; List<Integer> past = new ArrayList<>(); }
    static final class Shock { String item = ""; double factor = 1; long until; }
    private static final double BUY = 1.12, SELL = 0.88;
    private static final Random R = new Random();
    private static int minutes, calm = 20;

    static Item item(String id) { Identifier i = id.indexOf(':') < 0 ? MonolithF35B.id(id) : Identifier.tryParse(id); if (i == null) return null; Item it = BuiltInRegistries.ITEM.getOptional(i).orElse(null); return it == Items.AIR ? null : it; }
    static Conf.Good good(String id) { for (Conf.Good g : Conf.goods) if (g.item.equals(id) && item(id) != null) return g; return null; }
    private static double usual(Conf.Good g) { Shock s = War.st.shock; return g.stock * (s != null && s.item.equals(g.item) && War.now() < s.until ? s.factor : 1); }
    static Shelf shelf(Conf.Good g) { return War.st.market.computeIfAbsent(g.item, k -> { Shelf s = new Shelf(); s.stock = g.stock; return s; }); }
    /** The more of it there is in the world, the less it is worth, whoever holds it: in full chests everywhere a thing costs a third of its price. */
    static double plenty(Conf.Good g) { double n = Math.max(48, g.stock * 1.5); return Math.max(0.35, Math.sqrt(n / (n + Census.of(g.item)))); }
    static double price(Conf.Good g, double stock) { return g.price * plenty(g) * Math.max(0.2, Math.min(3.5, Math.pow(g.stock / Math.max(1, stock), 0.6))); }
    /** One man cannot live on pouring the same thing out on the market: up to his share of a day it pays in full, beyond that less and less. */
    private static double share(Conf.Good g) { return Math.max(2500, g.price * 5); }
    static double tired(double sold, double share) { return sold <= share ? 1 : Math.max(0.05, Math.pow(share / sold, 1.5)); }
    private static double sold(War.Man m, Conf.Good g) { long day = (War.now() + 3 * 3_600_000L) / 86_400_000L; if (m.soldDay != day) { m.soldDay = day; m.sold.clear(); } return m.sold.getOrDefault(g.item, 0.0); }
    static double price(Conf.Good g) { return price(g, shelf(g).stock); }

    /** What so many bring or cost, one after the other. */
    private static long sum(Conf.Good g, int n, boolean buy, double sold) { double s = shelf(g).stock, m = 0, k = share(g); for (int i = 0; i < n; i++) { m += price(g, buy ? s - i : s + i + 1) * (buy ? BUY : SELL * tired(sold + i * g.price, k)); } return Math.max(1, buy ? (long) Math.ceil(m) : (long) Math.floor(m)); }
    static int count(ServerPlayer p, Item i) { int n = 0; for (int k = 0; k < 36; k++) { ItemStack s = p.getInventory().getItem(k); if (s.is(i) && plain(s)) n += s.getCount(); } return n; }
    /** Nothing with a name or a damage on it. */
    private static boolean plain(ItemStack s) { return !s.isDamaged() && s.getComponentsPatch().isEmpty(); }

    static void hear(ServerPlayer p, String op, CompoundTag t) {
        War.Man m = War.man(p); if (op.equals("pay")) { pay(p, m, t); return; } if (!Conf.main.market) return; if (Conf.main.market_needs_desk && !OsServer.desk(p)) { War.note(p, "Торговля идёт только с компьютера", "Trade goes through a computer only"); return; }
        if (p.isCreative() && !Staff.commander(p)) { War.note(p, "В творческом режиме биржа не работает", "No trade in creative mode"); return; } Conf.Good g = good(t.getStringOr("i", "")); int n = Math.max(0, Math.min(2304, t.getIntOr("n", 0))); if (g == null || n == 0) return; Item it = item(g.item); Shelf s = shelf(g);
        if (op.equals("sell")) {
            n = Math.min(n, count(p, it)); if (n == 0) { War.note(p, "Такого у тебя нет", "You have none of it"); return; } long v = Math.round(sum(g, n, false, sold(m, g)) * (1 + Politics.bonus(p))); int left = n; for (int k = 0; k < 36 && left > 0; k++) { ItemStack q = p.getInventory().getItem(k); if (!q.is(it) || !plain(q)) continue; int c = Math.min(left, q.getCount()); q.shrink(c); left -= c; } p.getInventory().setChanged();
            s.stock += n; m.sold.merge(g.item, n * g.price, Double::sum); War.Nation a = War.nation(p); long tax = a == null ? 0 : v * a.tax / 100; if (a != null) a.gold += tax; m.money += v - tax; Jobs.did(p, "sell", g.item, n); Jobs.xp(p, (int) Math.min(60, v / 100)); done(p, "Продано", "Sold", it, n, v - tax);
        } else {
            n = (int) Math.min(n, Math.max(0, Math.floor(s.stock) - 1)); int room = 0, most = new ItemStack(it).getMaxStackSize(); for (int k = 0; k < 36; k++) { ItemStack q = p.getInventory().getItem(k); room += q.isEmpty() ? most : q.is(it) && plain(q) ? Math.max(0, most - q.getCount()) : 0; }
            if (n == 0) { War.note(p, "На бирже этого не осталось", "The market has none left"); return; } if (room == 0) { War.note(p, "Нет места в инвентаре", "No room in the bag"); return; } n = Math.min(n, room); long v = sum(g, n, true, 0); while (n > 0 && v > m.money) { n = Math.min(n - 1, (int) (n * (double) m.money / v)); v = n <= 0 ? 0 : sum(g, n, true, 0); } if (n <= 0) { War.note(p, "Не хватает денег", "Not enough money"); return; }
            m.money -= v; s.stock -= n; for (int left = n; left > 0; ) { ItemStack q = new ItemStack(it, Math.min(left, most)); left -= q.getCount(); if (!p.getInventory().add(q)) p.drop(q, false); } done(p, "Куплено", "Bought", it, n, v);
        }
        War.dirty = true; write(p);
    }
    private static void done(ServerPlayer p, String ru, String en, Item it, int n, long v) { CompoundTag t = new CompoundTag(); t.putString("ru", ru); t.putString("en", en); t.putString("i", BuiltInRegistries.ITEM.getKey(it).toString()); t.putInt("n", n); t.putLong("v", v); OsServer.tell(p, "deal", t); }
    private static void pay(ServerPlayer p, War.Man m, CompoundTag t) {
        long v = t.getLongOr("n", 0); String to = War.idOf(t.getStringOr("to", "").strip()); if (v <= 0) return; if (to == null) { War.note(p, "Такого игрока здесь не было", "Nobody of that name has been here"); return; } if (to.equals(p.getStringUUID())) { War.note(p, "Себе перевести нельзя", "You cannot pay yourself"); return; } if (v > m.money) { War.note(p, "Не хватает денег", "Not enough money"); return; }
        War.Man o = War.st.men.get(to); m.money -= v; o.money += v; War.dirty = true; War.note(p, "Отправлено " + War.num(v) + " кр: " + o.name, "Sent " + War.num(v) + " cr to " + o.name); ServerPlayer q = War.online(to); OsServer.later(OsServer.id(to), "Перевод", "A payment", m.name + ": +" + War.num(v) + " кр", m.name + ": +" + War.num(v) + " cr", 0x4CD08C); if (q != null) War.mine(q);          // he who is not here reads of it when he comes
    }

    static void write(ServerPlayer p) {
        CompoundTag t = new CompoundTag(); ListTag l = new ListTag();
        for (Conf.Good g : Conf.goods) { if (item(g.item) == null) continue; Shelf s = shelf(g); CompoundTag c = new CompoundTag(); c.putString("i", g.item); c.putFloat("p", (float) price(g)); c.putFloat("base", (float) g.price); c.putFloat("s", (float) s.stock); c.putInt("us", g.stock); c.putFloat("pl", (float) plenty(g)); c.putInt("all", Census.of(g.item)); c.putFloat("sd", (float) sold(War.man(p), g)); c.putFloat("sh", (float) share(g)); int[] h = new int[s.past.size()]; for (int i = 0; i < h.length; i++) h[i] = s.past.get(i); c.putIntArray("h", h); l.add(c); }
        t.put("list", l); t.putFloat("bonus", (float) Politics.bonus(p)); t.putBoolean("on", Conf.main.market); Shock k = War.st.shock; if (k != null && War.now() < k.until) { t.putString("shock", k.item); t.putFloat("sf", (float) k.factor); t.putLong("till", k.until - War.now()); } OsServer.tell(p, "market", t);
    }

    /** Once a minute the world eats and makes its share. */
    static void minute() {
        if (!Conf.main.market) return; minutes++;
        for (Conf.Good g : Conf.goods) { Shelf s = shelf(g); s.stock += (usual(g) - s.stock) * 0.006; if (minutes % 5 == 0) { s.past.add((int) Math.round(price(g) * 10)); while (s.past.size() > 96) s.past.remove(0); } }
        if (--calm <= 0 && !Conf.goods.isEmpty() && !War.players().isEmpty()) {
            calm = 45 + R.nextInt(45); Conf.Good g = Conf.goods.get(R.nextInt(Conf.goods.size())); if (item(g.item) == null) return; Shock k = new Shock(); k.item = g.item; k.factor = R.nextBoolean() ? 0.3 : 2.4; k.until = War.now() + 30 * 60_000L; War.st.shock = k; Shelf s = shelf(g); s.stock = s.stock * (k.factor < 1 ? 0.55 : 1.5);
            for (ServerPlayer p : War.players()) { CompoundTag t = new CompoundTag(); t.putString("i", g.item); t.putBoolean("up", k.factor < 1); OsServer.tell(p, "shock", t); }
        }
        War.dirty = true;
    }
    private Market() { }
}
