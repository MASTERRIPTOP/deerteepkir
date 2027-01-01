package com.monolith.f35b.client.os;

import com.monolith.f35b.relic.Relics;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.AMBER;
import static com.monolith.f35b.client.os.Ui.CARD;
import static com.monolith.f35b.client.os.Ui.DIM;
import static com.monolith.f35b.client.os.Ui.GREEN;
import static com.monolith.f35b.client.os.Ui.INK;
import static com.monolith.f35b.client.os.Ui.RED;

/** The season of the Citadel: which keys there are and who has them, when the next bunker opens, when the map is made new, and the way to all of it. */
public final class AppSeason extends App {
    static CompoundTag data; static long at;
    private int tick;
    public AppSeason() { wide = 320; high = 206; Os.send("season"); }
    @Override public void tick() { if (++tick % 100 == 0) Os.send("season"); }
    private static String span(long min) { if (min < 0) return "?"; long d = min / 1440, h = min / 60; return d >= 2 ? d + L(" дн", " d") : h >= 2 ? h + L(" ч ", " h ") + min % 60 + L(" мин", " min") : min + L(" мин", " min"); }

    @Override
    public void frame(Ui u) {
        int X = u.x + 6, W = u.w - 12, y = u.y + 6; if (data == null) { u.text(L("Жду ответа сервера…", "Waiting for the server…"), X, y, DIM); return; }
        if (!data.getBooleanOr("there", false)) { u.wrap(L("На этом сервере нет карты с Цитаделью.", "This server has no map with the Citadel."), X, y, W, DIM); return; }
        int need = data.getIntOr("need", 4), in = data.getIntOr("in", 0), week = data.getIntOr("week", 1), mine = 0; var p = Minecraft.getInstance().player; if (p != null) for (int i = 0; i < p.getInventory().getContainerSize(); i++) { int k = Relics.of(p.getInventory().getItem(i)); if (k > 0) mine |= 1 << k - 1; }
        u.text(L("Сезон, день ", "Season, day ") + data.getIntOr("day", 1), X, y, INK); u.end(L("вставлено ", "in the locks ") + Integer.bitCount(in) + L(" из ", " of ") + need, X + W, y, Integer.bitCount(in) >= need ? GREEN : AMBER); y += 13; int c = (W - 9) / 4;
        for (int i = 0; i < 4; i++) {
            int x = X + i * (c + 3); boolean put = (in >> i & 1) != 0, has = (mine >> i & 1) != 0; u.soft(x, y, c, 50, has || put ? Ui.mix(CARD, 0xFF000000 | Relics.TINT[i], 0.22f) : CARD); u.g.pose().pushMatrix(); u.g.pose().translate(x + c / 2f - 12, y + 3); u.g.pose().scale(1.5f, 1.5f); u.item(new ItemStack(Relics.KEYS[i]), 0, 0); u.g.pose().popMatrix();
            String who = data.getStringOr("k" + (i + 1), ""); u.mid(Relics.ROMAN[i], x, y + 29, c, 0xFF000000 | Relics.TINT[i]); u.mid(put ? data.getStringOr("l" + (i + 1), "✔") : has ? L("у тебя", "yours") : !who.isEmpty() ? who : i < week ? L("ничей", "nobody's") : L("позже", "later"), x + 2, y + 39, c - 4, put ? GREEN : has ? AMBER : DIM);
        }
        y += 54; long age = (System.currentTimeMillis() - at) / 60_000L;
        y = line(u, L("Бункер", "Bunker"), !data.contains("bmin") ? L("выключен", "off") : (data.getBooleanOr("bopen", false) ? L("ОТКРЫТ ещё ", "OPEN for ") : L("откроется через ", "opens in ")) + (data.getIntOr("bmin", -1) < 0 ? L("пару минут", "a few minutes") : span(Math.max(0, data.getIntOr("bmin", 0) - age))) + L(", ключ ", ", key ") + Relics.ROMAN[Math.max(0, Math.min(3, week - 1))], data.getBooleanOr("bopen", false) ? RED : INK, "b", X, y, W);
        if (data.contains("dx")) y = line(u, L("Груз", "Load"), L("лежит ещё ", "lies for ") + span(Math.max(0, data.getIntOr("dmin", 0) - age)), AMBER, "d", X, y, W);
        y = line(u, L("Цитадель", "Citadel"), Integer.bitCount(in) >= need ? L("хранилище открыто", "the vault is open") : L("замки в подвале чёрной башни", "the locks are in the cellar of the black tower"), INK, "c", X, y, W);
        if (data.contains("rmin")) y = line(u, L("Ресурсы", "Resources"), L("вся карта обновится через ", "the whole map is made new in ") + span(Math.max(0, data.getIntOr("rmin", 0) - age)), GREEN, "", X, y, W);
        if (data.getBooleanOr("pass", false)) { String q = L("В Цитадель пускает с ключом, и тех, кто в одной стране или в союзе с его хозяином. Остальных выносит за ограду.", "The Citadel lets in whoever has a key, his countrymen and their allies. Anybody else is set down outside."); u.wrap(q, X, y + 3, W, AMBER); y += u.lines(q, W) * 10 + 3; }
        u.wrap(L("Ключ лежит в бункере, когда тот открыт. Принеси его к замку и нажми: за каждый ключ платят, когда хранилище вскроют.", "A key lies in the bunker while that is open. Bring it to a lock and press: every key is paid for when the vault is opened."), X, y + 3, W, DIM);
    }
    private static int line(Ui u, String name, String s, int col, String to, int X, int y, int W) {
        u.soft(X, y, W, 16, CARD); u.text(name, X + 5, y + 4, DIM); u.text(s, X + 62, y + 4, col, W - 62 - (to.isEmpty() ? 6 : 52));
        if (!to.isEmpty() && data.contains(to + "x") && u.button(L("Вести", "Lead"), X + W - 46, y + 2, 42, 12)) Os.lead(data.getIntOr(to + "x", 0), data.getIntOr(to + "y", 64), data.getIntOr(to + "z", 0), name); return y + 18;
    }
}
