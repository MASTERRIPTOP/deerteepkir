package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The auction: machines and things of other players, one's own lots, and a page to hand something in. */
public final class AppAuction extends App {
    static CompoundTag data = new CompoundTag(); static long at;
    private static int page; private static long pick; private static int hours = 1; private static boolean item; private long asked;
    private final Ui.Field start = new Ui.Field("5000", 10), buy = new Ui.Field(L("не обязательно", "optional"), 10), offer = new Ui.Field("", 10);
    public AppAuction() { wide = 350; high = 224; }
    static void hear(CompoundTag t) { data = t; at = System.currentTimeMillis(); }

    private static String sum(long n) { return String.format(Locale.ROOT, "%,d", n).replace(',', ' '); }
    private static long number(Ui.Field f) { try { return Math.max(0, Long.parseLong(f.get().replaceAll("[^0-9]", ""))); } catch (NumberFormatException e) { return 0; } }
    private static String left(long ms) { if (ms <= 0) return L("конец", "over"); long s = ms / 1000; return s >= 86400 ? s / 86400 + L(" д ", " d ") + s / 3600 % 24 + L(" ч", " h") : s >= 3600 ? s / 3600 + L(" ч ", " h ") + s / 60 % 60 + L(" м", " m") : s / 60 + ":" + String.format(Locale.ROOT, "%02d", s % 60); }
    private static ItemStack picture(CompoundTag c) { String t = c.getStringOr("type", ""); Identifier k = Identifier.tryParse(t.indexOf(':') < 0 ? MonolithF35B.id(t).toString() : t); return k == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(k).map(ItemStack::new).orElse(ItemStack.EMPTY); }
    private static void draw(Ui u, CompoundTag c, int x, int y, float k) { ItemStack s = picture(c); if (s.isEmpty()) return; u.g.pose().pushMatrix(); u.g.pose().translate(x, y); u.g.pose().scale(k, k); u.item(s, 0, 0); u.g.pose().popMatrix(); }
    private static String name(CompoundTag c) { return Os.named(L(c.getStringOr("n", "?"), c.getStringOr("en", "?"))); }

    @Override
    public void frame(Ui u) {
        long now = System.currentTimeMillis(); if (now - asked > 5000) { asked = now; Os.send("auction", "op", "list"); } int X = u.x + 5, W = u.w - 10, y = u.y + 4; List<CompoundTag> all = Lands.list(data, "l"), l = new ArrayList<>(); int mine = 0; for (CompoundTag c : all) { boolean own = c.getBooleanOr("mine", false) || c.getBooleanOr("lead", false) || c.getBooleanOr("done", false); if (own) mine++; if (page == 0 ? !c.getBooleanOr("done", false) : own) l.add(c); }
        int was = page; page = u.tabs(new String[]{L("Лоты ", "Lots ") + all.stream().filter(c -> !c.getBooleanOr("done", false)).count(), L("Мои ", "Mine ") + mine, L("Выставить", "Sell")}, page, X, y, W - 86, 16); if (was != page) pick = 0; u.end(sum(data.getLongOr("money", 0)) + L(" кр", " cr"), X + W, y + 4, AMBER); y += 20;
        if (page == 2) { sell(u, X, y, W); return; } if (l.isEmpty()) { u.wrap(page == 0 ? L("Лотов нет. Выставь первым: угнанную, починенную или лишнюю технику, оружие, вещи.", "No lots. Be the first: a stolen, a mended or a spare machine, arms, things.") : L("Здесь твои лоты, твои ставки и то, что можно забрать.", "Your lots, your bids and what is to be fetched."), X + 2, y + 6, W - 4, DIM); return; }
        CompoundTag t = l.get(0); for (CompoundTag c : l) if (c.getLongOr("id", 0) == pick) t = c; if (t.getLongOr("id", 0) != pick) { pick = t.getLongOr("id", 0); offer.set(""); } int lw = W * 54 / 100, H = u.y + u.h - y - 4, off = u.roll("lots", X, y, lw, H, l.size() * 27), b = y - off;
        for (CompoundTag c : l) {
            boolean on = c == t, done = c.getBooleanOr("done", false), lead = c.getBooleanOr("lead", false); u.soft(X, b, lw - 6, 25, on ? CARD2 : CARD); if (on) u.box(X, b + 3, 2, 19, Os.accent()); draw(u, c, X + 5, b + 4, 1f); u.text(name(c), X + 25, b + 4, INK, lw - 36); String s = done ? c.getBooleanOr("mine", false) && !c.getBooleanOr("sold", false) ? L("не продан, забери", "unsold, fetch it") : L("твой, забери", "yours, fetch it") : sum(c.getLongOr("now", 0)) + L(" кр", " cr"); u.text(s, X + 25, b + 14, done ? GREEN : lead ? GREEN : AMBER, lw - 80);
            if (!done) u.end(left(c.getLongOr("left", 0) - (now - at)), X + lw - 10, b + 14, DIM); if (u.tapped(X, b, lw - 6, 25)) { pick = c.getLongOr("id", 0); offer.set(""); } b += 27;
        }
        u.rolled(); one(u, t, X + lw + 2, y, W - lw - 2, now);
    }
    private void one(Ui u, CompoundTag t, int x, int y, int w, long now) {
        boolean done = t.getBooleanOr("done", false), own = t.getBooleanOr("mine", false), lead = t.getBooleanOr("lead", false); long id = t.getLongOr("id", 0), price = t.getLongOr("now", 0), least = t.getIntOr("bids", 0) == 0 ? price : price + Math.max(1, price / 20), all = t.getLongOr("buy", 0), left = t.getLongOr("left", 0) - (now - at);
        u.soft(x, y, w, 62, 0xFF10181C); draw(u, t, x + w / 2 - 24, y + 5, 3f); y += 65; y += u.wrap(name(t), x + 1, y, w - 2, INK) + 2; float st = t.getFloatOr("st", -1); u.text((own ? L("твой лот", "your lot") : L("продаёт ", "sold by ") + t.getStringOr("by", "?")) + (st >= 0 ? L(", целость ", ", whole ") + Math.round(st * 100) + "%" : ""), x + 1, y, DIM, w - 2); y += 12;
        if (done) { if (u.button(L("Забрать", "Fetch it"), x, y, w, 20, true, true)) { Os.send("auction", "op", "take", "id", id); asked = 0; } u.wrap(t.getBooleanOr("item", false) ? L("Вещь ляжет в рюкзак.", "It goes into your pockets.") : L("Встань на ровном открытом месте, для корабля у глубокой воды.", "Stand on level open ground, for a ship by deep water."), x + 1, y + 25, w - 2, DIM); return; }
        u.text(sum(price) + L(" кр", " cr"), x + 1, y, AMBER, w - 2); u.end(left(left), x + w - 2, y, left < 60_000 ? RED : DIM); y += 11; int n = t.getIntOr("bids", 0); u.text(n == 0 ? L("ставок ещё нет", "no bids yet") : lead ? L("твоя ставка первая", "your bid leads") : L("ставка: ", "bid by ") + t.getStringOr("top", "?") + " (" + n + ")", x + 1, y, lead ? GREEN : DIM, w - 2); y += 13;
        if (own) { if (u.button(L("Снять лот", "Withdraw"), x, y, w, 17, n == 0, false)) { Os.send("auction", "op", "back", "id", id); asked = 0; } if (n > 0) u.wrap(L("Со ставками лот не снять.", "With bids on it a lot stays."), x + 1, y + 20, w - 2, DIM); return; }
        int c = (w - 6) / 3; long[] step = {least, price + price / 10 + 1, price + price / 4 + 1}; if (n == 0) step = new long[]{price, price * 11 / 10, price * 5 / 4}; for (int i = 0; i < 3; i++) if (u.button(brief(step[i]), x + i * (c + 3), y, c, 16)) { Os.send("auction", "op", "bid", "id", id, "n", step[i]); asked = 0; } y += 19;
        if (u.field(offer, x, y, w - 52, 16) | u.button(L("Ставка", "Bid"), x + w - 49, y, 49, 16, number(offer) >= least, false)) { long v = number(offer); if (v >= least) { Os.send("auction", "op", "bid", "id", id, "n", v); offer.set(""); asked = 0; } } y += 19; if (all > 0 && u.button(L("Купить сразу: ", "Buy it now: ") + sum(all), x, y, w, 17, true, false)) { Os.send("auction", "op", "buy", "id", id); asked = 0; }
    }
    private static String brief(long n) { return n >= 10_000_000 ? n / 1_000_000 + L(" млн", "M") : n >= 100_000 ? n / 1000 + L(" т", "k") : sum(n); }

    private void sell(Ui u, int X, int y, int W) {
        var p = Minecraft.getInstance().player; if (p == null) return; int kind = u.tabs(new String[]{L("Технику", "A machine"), L("Вещь в руке", "The thing in hand")}, item ? 1 : 0, X, y, W, 16); item = kind == 1; y += 20; String ride = data.getStringOr("ride", ""), no = data.getStringOr("no", ""); ItemStack hand = p.getMainHandItem(); boolean can = item ? !hand.isEmpty() : !ride.isEmpty() && no.isEmpty();
        u.soft(X, y, W, 44, CARD); CompoundTag c = new CompoundTag(); c.putString("type", ride); if (item) { if (!hand.isEmpty()) { u.g.pose().pushMatrix(); u.g.pose().translate(X + 6, y + 6); u.g.pose().scale(2f, 2f); u.item(hand, 0, 0); u.g.pose().popMatrix(); } } else if (!ride.isEmpty()) draw(u, c, X + 6, y + 6, 2f);
        String line = item ? hand.isEmpty() ? L("Возьми в руку то, что продаёшь.", "Take what you sell in your hand.") : hand.getHoverName().getString() + (hand.getCount() > 1 ? " ×" + hand.getCount() : "") : ride.isEmpty() ? L("Сядь за управление машины, которую продаёшь, и открой КПК прямо в ней.", "Take the controls of the machine you sell and open this right there.") : net.minecraft.network.chat.Component.translatable("entity.monolith_f35b." + ride).getString() + (no.isEmpty() ? "" : ". " + L("Не принята: ", "Not accepted: ") + no); u.wrap(line, X + 46, y + 8, W - 54, can ? INK : AMBER); y += 48;
        int half = W / 2 - 3; u.text(L("Начальная цена", "Price to begin with"), X + 1, y, DIM); u.text(L("Купить сразу", "Buy it now for"), X + half + 7, y, DIM); y += 10; u.field(start, X, y, half, 17); u.field(buy, X + half + 6, y, half, 17); y += 21; hours = u.tabs(new String[]{L("1 час", "1 hour"), L("6 часов", "6 hours"), L("Сутки", "A day"), L("Трое суток", "3 days")}, hours, X, y, W, 15); y += 19; long v = number(start);
        if (u.button(L("Выставить на аукцион", "Hand it in"), X, y, W, 19, can && v > 0, can && v > 0)) { Os.send("auction", "op", "put", "item", item, "n", v, "buy", number(buy), "h", hours); page = 1; pick = 0; asked = 0; } y += 23; u.wrap(L("Дом берёт 5 процентов с продажи. Ставку перебили: деньги сразу возвращаются. Не продалось: заберёшь обратно в «Мои».", "The house keeps 5 of a hundred. When you are outbid the money is back at once. What nobody takes you fetch back under Mine."), X + 1, y, W - 2, DIM);
    }
}
