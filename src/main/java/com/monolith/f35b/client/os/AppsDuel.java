package com.monolith.f35b.client.os;

import net.minecraft.nbt.CompoundTag;

import java.util.List;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** What has been taken from others, and the place where it costs nothing to lose. */
public final class AppsDuel {
    // ================================================================== trophies and medals
    public static final class Hangar extends App {
        public static CompoundTag data = new CompoundTag(); private int tab, tick;
        public Hangar() { wide = 310; high = 200; Os.send("w.trophies"); }
        @Override public void tick() { if (++tick % 100 == 0) Os.send("w.trophies"); }
        @Override
        public void frame(Ui u) {
            tab = u.tabs(new String[]{L("Ангар", "Hangar"), L("Награды", "Medals")}, tab, u.x + 4, u.y + 3, u.w - 8, 15); int X = u.x + 4, Y = u.y + 22, W = u.w - 10, H = u.h - 24;
            if (tab == 0) {
                List<CompoundTag> l = Lands.list(data, "list");
                if (l.isEmpty()) { u.icon("trophies", u.x + u.w / 2 - 24, Y + 14, 48); u.wrap(L("Трофеев пока нет. Угони чужую технику и продержись 3 минуты, или подъедь к обломкам на «Кузнеце» или «Ангеле», зацепи их клавишей форсажа и восстанови «Ангелом».", "No trophies yet. Drive off in somebody's vehicle and keep it for 3 minutes, or back a Kuznets or an Angel up to a wreck, hook it with the afterburner key and let an Angel restore it."), u.x + 20, Y + 70, u.w - 40, DIM); return; }
                int o = u.roll("trophies", u.x, Y, u.w, H, l.size() * 34 + 4), y = Y + 2 - o;
                for (CompoundTag c : l) {
                    u.soft(X, y, W, 31, CARD); u.item(Os.icon(c.getStringOr("t", "")), X + 8, y + 7); u.text(Os.vehicle(c.getStringOr("t", "")), X + 32, y + 5, INK, W - 110);
                    u.text((c.getStringOr("h", "").equals("stolen") ? L("угнан у ", "taken from ") : L("поднят, был у ", "raised, was with ")) + c.getStringOr("f", "?"), X + 32, y + 17, DIM, W - 110);
                    int k = c.getIntOr("k", 0); u.end(k == 0 ? L("без побед", "no kills") : L("побед: ", "kills: ") + k, X + W - 6, y + 5, k > 0 ? AMBER : DIM); u.end(new java.text.SimpleDateFormat("dd.MM").format(new java.util.Date(c.getLongOr("at", 0))), X + W - 6, y + 17, DIM); y += 34;
                }
                u.rolled(); return;
            }
            List<CompoundTag> l = Lands.list(data, "medals"); CompoundTag f = data.getCompoundOrEmpty("feats"); int w = (W - 4) / 2, o = u.roll("medals", u.x, Y, u.w, H, (l.size() + 1) / 2 * 32 + 4), i = 0;
            for (CompoundTag c : l) {
                int n = c.getIntOr("n", 1), h = Math.min(n, f.getIntOr(c.getStringOr("f", ""), 0)), a = X + i % 2 * (w + 4), y = Y + 2 - o + i / 2 * 32; i++; boolean done = h >= n; u.soft(a, y, w, 29, done ? mix(CARD, AMBER, 0.25f) : CARD);
                u.text((done ? "★ " : "☆ ") + L(c.getStringOr("ru", ""), c.getStringOr("en", "")), a + 6, y + 4, done ? 0xFFFFE9B0 : INK, w - 12); u.box(a + 6, y + 18, w - 60, 5, 0xFF11181A); u.box(a + 6, y + 18, (w - 60) * h / n, 5, done ? AMBER : GREEN); u.end(h + " / " + n, a + w - 6, y + 17, DIM);
            }
            u.rolled();
        }
    }

    // ================================================================== the arena
    public static final class Arena extends App {
        public static CompoundTag data = new CompoundTag(); private static String tank = "t90m"; private int tick;
        public Arena() { wide = 310; high = 196; Os.send("w.arena", "do", ""); }
        @Override public void tick() { if (++tick % 20 == 0) Os.send("w.arena", "do", ""); }
        @Override
        public void frame(Ui u) {
            int X = u.x + 5, W = u.w - 10, y = u.y + 5; CompoundTag t = data; boolean in = t.getBooleanOr("in", false), fight = t.getBooleanOr("fight", false), on = t.getBooleanOr("on", false); int left = t.getIntOr("left", 0);
            u.soft(X, y, W, 32, CARD); u.text(on ? L("Идёт бой   ", "A fight is on   ") + t.getIntOr("a", 0) + " : " + t.getIntOr("b", 0) + "   " + String.format("%d:%02d", left / 60, left % 60) : left > 0 ? L("Начало через ", "Starts in ") + left + L(" с", " s") : L("Ждём игроков", "Waiting for players"), X + 7, y + 5, on ? AMBER : INK, W - 14);
            u.text(L("В очереди: ", "In line: ") + t.getIntOr("queue", 0) + L("  (нужно от ", "  (needs ") + t.getIntOr("least", 2) + L(", берут до ", ", takes up to ") + t.getIntOr("most", 10) + ")   " + L("твоих побед: ", "your victories: ") + t.getIntOr("wins", 0), X + 7, y + 18, DIM, W - 14); y += 37;
            List<CompoundTag> men = Lands.list(t, "men");
            if (on && !men.isEmpty()) {
                int w = (W - 4) / 2; int[] n = new int[2]; for (CompoundTag c : men) { int k = c.getIntOr("t", 0) & 1, a = X + k * (w + 4), b = y + n[k]++ * 15; u.soft(a, b, w, 13, mix(CARD, k == 0 ? RED : 0xFF4C9DF0, 0.25f)); u.text(c.getStringOr("n", "?"), a + 5, b + 3, INK, w - 50); u.end(c.getIntOr("k", 0) + " / " + c.getIntOr("d", 0), a + w - 5, b + 3, DIM); }
            } else {
                u.text(L("На чём воюешь", "What you fight in"), X + 2, y, DIM); y += 12; List<String> l = com.monolith.f35b.war.Arena.TANKS; int w = W / l.size();
                for (int i = 0; i < l.size(); i++) { String k = l.get(i); int a = X + i * w; boolean me = k.equals(tank); u.soft(a, y, w - 3, 44, me ? mix(CARD2, Os.accent(), 0.4f) : CARD); u.item(Os.icon(k), a + (w - 3) / 2 - 8, y + 6); u.mid(Os.vehicle(k), a + 2, y + 28, w - 7, me ? INK : DIM); u.spot("tank:" + k, a, y, w - 3, 44); if (u.tapped(a, y, w - 3, 44)) { tank = k; if (in) Os.send("w.arena", "do", "join", "tank", k); } }
                y += 49; u.wrap(L("Две команды, танк выдают. Свои вещи и техника не тратятся: вернутся после боя. Подбили: через пару секунд снова в строю.", "Two teams, the tank is provided. Your own things are not at stake: they come back after the fight. Destroyed? Back in a few seconds."), X + 2, y, W - 4, DIM);
            }
            String s = !t.getBooleanOr("ok", true) ? L("Арены нет", "No arena") : fight ? L("Покинуть бой", "Leave the fight") : in ? L("Выйти из очереди", "Leave the line") : L("В БОЙ", "FIGHT"); if (u.button(s, u.x + u.w / 2 - 60, u.y + u.h - 23, 120, 18, t.getBooleanOr("ok", true), !in && !fight)) Os.send("w.arena", "do", in || fight ? "leave" : "join", "tank", tank);
        }
    }
    private AppsDuel() { }
}
