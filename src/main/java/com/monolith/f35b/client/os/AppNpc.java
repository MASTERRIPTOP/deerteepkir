package com.monolith.f35b.client.os;

import net.minecraft.nbt.CompoundTag;

import java.util.Locale;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.AMBER;
import static com.monolith.f35b.client.os.Ui.CARD;
import static com.monolith.f35b.client.os.Ui.DIM;
import static com.monolith.f35b.client.os.Ui.GREEN;
import static com.monolith.f35b.client.os.Ui.INK;
import static com.monolith.f35b.client.os.Ui.RED;

/** How hard the soldiers of the server fight, for whoever commands it: what is pressed holds at once for everybody already on the map. */
public final class AppNpc extends App {
    static CompoundTag data;
    private int tick, tab;
    private static final String[] LEVEL = {"easy", "normal", "hard", "hardcore"};
    public AppNpc() { wide = 330; high = 214; Os.send("npc.get"); }
    @Override public void tick() { if (++tick % 60 == 0) Os.send("npc.get"); }
    private static void set(String k, String v) { Os.send("npc.set", "k", k, "v", v); data.putString(k, v); }
    private static String level(int i) { return new String[]{L("Лёгкий", "Easy"), L("Обычный", "Normal"), L("Сложный", "Hard"), L("Хардкор", "Hardcore")}[i]; }

    private int who(Ui u, String name, String k, int x, int y, int w) {
        u.soft(x, y, w, 31, CARD); u.text(name, x + 6, y + 4, INK, w - 12); String now = data.getStringOr(k, "normal"); int c = (w - 12) / 4;
        for (int i = 0; i < 4; i++) if (u.button(level(i), x + 6 + i * c, y + 15, c - 3, 13, true, now.equals(LEVEL[i]))) set(k, LEVEL[i]); return y + 34;
    }
    private int knob(Ui u, String name, String k, double by, double lo, double hi, String unit, int x, int y, int w) {
        double v; try { v = Double.parseDouble(data.getStringOr(k, "1")); } catch (NumberFormatException e) { v = 1; }
        u.soft(x, y, w, 17, CARD); u.text(name, x + 6, y + 5, INK, w - 96); String s = by >= 1 ? (int) v + unit : "×" + (v == Math.rint(v) ? "" + (int) v : String.format(Locale.ROOT, "%.2f", v)); u.mid(s, x + w - 72, y + 5, 42, v == 1 && by < 1 ? DIM : AMBER);
        if (u.button("−", x + w - 88, y + 2, 15, 13, v > lo + 1e-6, false)) set(k, num(Math.max(lo, v - by))); if (u.button("+", x + w - 28, y + 2, 15, 13, v < hi - 1e-6, false)) set(k, num(Math.min(hi, v + by))); return y + 19;
    }
    private static String num(double v) { v = Math.round(v * 100) / 100.0; return v == Math.rint(v) ? "" + (long) v : "" + v; }
    private void check(Ui u, String name, String k, int x, int y, int w) { boolean on = data.getStringOr(k, "true").equals("true"); if (u.check(u.cut(name, w - 30), on, x, y)) set(k, "" + !on); }

    @Override
    public void frame(Ui u) {
        if (!Os.boss) { u.wrap(L("Это окно для командира сервера.", "This window is for whoever commands the server."), u.x + 8, u.y + 8, u.w - 16, DIM); return; } if (data == null) { u.text(L("Жду ответа сервера…", "Waiting for the server…"), u.x + 8, u.y + 8, DIM); return; }
        tab = u.tabs(new String[]{L("Уровень", "Level"), L("Настройка", "Tuning"), L("Умения", "Skills")}, tab, u.x + 4, u.y + 3, u.w - 8, 15); int X = u.x + 6, W = u.w - 12, y = u.y + 23;
        if (tab == 0) {
            y = who(u, L("Наёмники и чужие гарнизоны", "Raiders and foreign garrisons"), "raiders", X, y, W); y = who(u, L("Армия Монолита: Цитадель, катакомбы", "The Monolith: Citadel, catacombs"), "monolith", X, y, W); y = who(u, L("Бойцы, которые служат игрокам", "Men who serve the players"), "own", X, y, W);
            u.wrap(L("Чем выше уровень, тем крепче броня, точнее огонь и умнее бойцы: прячутся, лечатся, кидают гранаты, обходят с фланга и зовут подмогу. Меняется сразу у всех.", "The higher the level, the harder the armour, the better the aim and the cleverer the men: they take cover, dress wounds, throw grenades, go round you and call for help. It changes for all of them at once."), X + 2, y + 2, W - 4, DIM);
        } else if (tab == 1) {
            y = knob(u, L("Бойцов на базе", "Men at a base"), "numbers", 0.25, 0.25, 3, "", X, y, W); y = knob(u, L("Здоровье", "Health"), "health", 0.25, 0.25, 5, "", X, y, W); y = knob(u, L("Меткость", "Aim"), "aim", 0.25, 0.25, 4, "", X, y, W); y = knob(u, L("Как далеко видят", "How far they see"), "sight", 0.1, 0.4, 2, "", X, y, W);
            y = knob(u, L("Здоровье Хранителя", "Health of the Warden"), "warden_health", 0.25, 0.25, 5, "", X, y, W); y = knob(u, L("Замена павшему через", "A fallen man is replaced after"), "reinforce_seconds", 15, 5, 3600, L(" с", " s"), X, y, W);
            boolean fin = data.getBooleanOr("shells", true); u.soft(X, y + 3, W, 17, CARD); if (u.check(L("Снаряды у техники конечные, их надо привозить", "Machines run out of shells, they have to be brought"), fin, X + 6, y + 6)) { data.putBoolean("shells", !fin); Os.send("npc.shells", "v", !fin); }
        } else {
            String[][] k = {{"grenades", L("Кидают гранаты", "Throw grenades")}, {"medics", L("Медики и перевязка", "Medics, wounds dressed")}, {"patrols", L("Ходят в обход", "Walk their rounds")}, {"officers", L("Офицеры", "Officers")}, {"heavies", L("Тяжёлые в экзоскелетах", "Heavies in frames")}, {"loot", L("С убитых падает добыча", "The fallen leave loot")}, {"warden", L("Хранитель Монолита", "The Warden of the Monolith")}};
            for (String[] s : k) { u.soft(X, y, W, 17, CARD); check(u, s[1], s[0], X + 6, y + 3, W - 12); y += 19; }
            u.wrap(L("Поставить базу там, где стоишь: /monolith npc base 8 hardcore warden", "To set up a base where you stand: /monolith npc base 8 hardcore warden"), X + 2, y + 3, W - 4, DIM);
        }
    }
}
