package com.monolith.f35b.client.os;

import com.monolith.f35b.client.RaceClient;
import net.minecraft.nbt.CompoundTag;

import java.util.List;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The races: the tracks with their best times, a flight alone against the clock, and a start together with a stake. */
public final class AppRace extends App {
    private static String pick = ""; private static int stake; private long asked; private static final long[] STAKES = {0, 500, 2000, 10000}; private boolean sure;
    public AppRace() { wide = 340; high = 222; }

    @Override
    public void frame(Ui u) {
        long now = System.currentTimeMillis(); if (now - asked > 4000) { asked = now; Os.send("race", "op", "all"); } List<CompoundTag> l = RaceClient.list("tracks"), m = RaceClient.list("meets"); int X = u.x + 5, W = u.w - 10, y = u.y + 4, H = u.h - 8;
        if (l.isEmpty()) { u.wrap(L("Сервер прокладывает трассы. Если долго пусто, на нём старая версия мода.", "The server is laying the tracks. If nothing comes, its mod is an older one."), X, y + 4, W, DIM); return; }
        CompoundTag t = l.get(0); for (CompoundTag c : l) if (c.getStringOr("id", "").equals(pick)) t = c; pick = t.getStringOr("id", ""); int lw = 104;
        // the tracks
        int all = l.size() * 27 + (m.isEmpty() ? 0 : 14 + m.size() * 40), off = u.roll("races", X, y, lw, H, all), b = y - off;
        for (CompoundTag c : m) { boolean in = c.getBooleanOr("in", false), by = c.getBooleanOr("by", false), run = c.getBooleanOr("on", false); u.soft(X, b, lw - 6, 38, 0xFF3A2E16); u.text(L("Заезд: ", "Race: ") + title(l, c.getStringOr("t", "")), X + 5, b + 4, AMBER, lw - 16); long s = c.getLongOr("s", 0); u.text(c.getStringOr("n", "?") + ", " + c.getIntOr("men", 0) + (s > 0 ? ", " + s + L(" кр", " cr") : ""), X + 5, b + 14, DIM, lw - 16);
            if (run) u.text(L("в воздухе", "in the air"), X + 5, b + 26, GREEN); else if (by) { if (u.button(L("Старт", "Start"), X + 4, b + 24, 46, 12)) { Os.send("race", "op", "go", "id", c.getIntOr("id", 0)); asked = 0; } if (u.button(L("Отмена", "Cancel"), X + 52, b + 24, 42, 12)) { Os.send("race", "op", "leave", "id", c.getIntOr("id", 0)); asked = 0; } } else if (u.button(in ? L("Выйти", "Leave") : L("Участвую", "Join"), X + 4, b + 24, lw - 14, 12, true, in)) { Os.send("race", "op", in ? "leave" : "join", "id", c.getIntOr("id", 0)); asked = 0; } b += 40; }
        if (!m.isEmpty()) b += 4;
        for (CompoundTag c : l) { boolean on = c == t; u.soft(X, b, lw - 6, 25, on ? CARD2 : CARD); if (on) u.box(X, b + 3, 2, 19, Os.accent()); u.text(c.getStringOr("n", "?"), X + 6, b + 4, on ? INK : DIM, lw - 16); u.text(c.getIntOr("len", 0) + L(" м, колец ", " m, rings ") + c.getIntArray("r").map(q -> q.length / 3).orElse(0), X + 6, b + 14, DIM, lw - 16); if (u.tapped(X, b, lw - 6, 25)) { pick = c.getStringOr("id", ""); sure = false; } b += 27; }
        u.rolled();

        // one of them
        int x = X + lw + 2, w = W - lw - 2, mh = 74; u.soft(x, y, w, mh, 0xFF10181C); int[] r = t.getIntArray("r").orElse(new int[0]); int n = r.length / 3; double lo = 1e9, hi = -1e9, to = 1e9, bo = -1e9; for (int i = 0; i < n; i++) { lo = Math.min(lo, r[i * 3]); hi = Math.max(hi, r[i * 3]); to = Math.min(to, r[i * 3 + 2]); bo = Math.max(bo, r[i * 3 + 2]); } double k = Math.min((w - 20) / Math.max(1, hi - lo), (mh - 16) / Math.max(1, bo - to)); int cx = x + w / 2, cy = y + mh / 2; int[] px = new int[n], py = new int[n];
        for (int i = 0; i < n; i++) { px[i] = (int) (cx + (r[i * 3] - (lo + hi) / 2) * k); py[i] = (int) (cy + (r[i * 3 + 2] - (to + bo) / 2) * k); }
        for (int i = 0; i + 1 < n; i++) { int s = Math.max(1, Math.max(Math.abs(px[i + 1] - px[i]), Math.abs(py[i + 1] - py[i])) / 3); for (int q = 0; q < s; q++) u.box(px[i] + (px[i + 1] - px[i]) * q / s, py[i] + (py[i + 1] - py[i]) * q / s, 1, 1, 0xFF3E6A80); } for (int i = n - 1; i >= 0; i--) u.box(px[i] - 1, py[i] - 1, 3, 3, i == 0 ? GREEN : 0xFFF0B04A);
        var p = net.minecraft.client.Minecraft.getInstance().player; if (p != null) { int ax = (int) (cx + (p.getX() - (lo + hi) / 2) * k), ay = (int) (cy + (p.getZ() - (to + bo) / 2) * k); if (ax > x + 3 && ax < x + w - 3 && ay > y + 3 && ay < y + mh - 3) u.box(ax - 1, ay - 1, 3, 3, RED); } u.text(L("старт ", "start ") + (n > 0 ? r[0] + " " + r[1] + " " + r[2] : ""), x + 5, y + mh - 11, DIM); y += mh + 4;
        // the best
        List<CompoundTag> best = Lands.list(t, "best"); if (best.isEmpty()) { u.text(L("Рекорда ещё нет. Первый финиш: 2000 кр", "No time yet. The first finish: 2000 cr"), x + 2, y + 2, AMBER, w); y += 14; }
        for (int i = 0; i < best.size() && i < 4; i++) { CompoundTag q = best.get(i); u.text(i + 1 + ".", x + 2, y, i == 0 ? AMBER : DIM); u.text(q.getStringOr("n", "?"), x + 14, y, i == 0 ? INK : DIM, w - 120); u.text(q.getStringOr("c", ""), x + w - 100, y, DIM, 40); u.end(RaceClient.time(q.getLongOr("ms", 0)), x + w - 2, y, i == 0 ? AMBER : INK); y += 11; }
        long my = t.getLongOr("my", 0); if (my > 0) { u.text(L("Мой результат: ", "My time: ") + RaceClient.time(my) + L(", место ", ", place ") + t.getIntOr("rank", 0), x + 2, y, GREEN, w); y += 12; } y += 2;
        // what to do
        boolean flying = all0().equals(pick); int hw = w / 2 - 2; if (u.button(flying ? L("Прервать", "Break off") : L("Лететь на время", "Fly against the clock"), x, y, hw, 18, true, flying)) { Os.send("race", "op", flying ? "stop" : "fly", "t", pick); asked = 0; } u.spot("racefly", x, y, hw, 18); if (u.button(L("Путь к старту", "Way to the start"), x + hw + 4, y, hw, 18)) Os.send("race", "op", "way", "t", pick); y += 22;
        String[] names = new String[STAKES.length]; for (int i = 0; i < names.length; i++) names[i] = STAKES[i] == 0 ? L("Без взноса", "No stake") : String.valueOf(STAKES[i]); stake = u.tabs(names, stake, x, y, w, 15); y += 18; if (u.button(L("Собрать заезд", "Call others to a race"), x, y, w, 17)) { Os.send("race", "op", "call", "t", pick, "s", STAKES[stake]); asked = 0; } y += 20;
        if (y + 12 < u.y + u.h) u.wrap(L("Взносы делят первые трое: 70, 20 и 10 процентов. Вдвоём всё забирает первый.", "The first three share the stakes: 70, 20 and 10 of a hundred. Of two the first takes all."), x + 2, y, w - 4, DIM);
        if (Os.boss && u.y + u.h - y > 34) { int q = u.y + u.h - 16; if (u.button(sure ? L("Точно стереть рекорды?", "Really wipe the times?") : L("Стереть рекорды", "Wipe the times"), x, q, w, 13)) { if (sure) { Os.send("race", "op", "wipe", "t", pick, "times", true); asked = 0; } sure = !sure; } }
    }
    private static String all0() { return RaceClient.all.getStringOr("run", ""); }
    private static String title(List<CompoundTag> l, String id) { for (CompoundTag c : l) if (c.getStringOr("id", "").equals(id)) return c.getStringOr("n", "?"); return "?"; }
}
