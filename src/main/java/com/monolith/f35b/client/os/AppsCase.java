package com.monolith.f35b.client.os;

import com.monolith.f35b.ammo.Rounds;
import com.monolith.f35b.os.Plans;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.client.os.AppsNet.*;
import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The program of the command case: choose a missile, touch the map, touch it again for the next one; keep the plan, take off the safety, fire. */
public final class AppsCase {
    static final MapView V = new MapView("os_case");
    /** The plan on the table: x, z, kind. */
    public static final List<int[]> POINTS = new ArrayList<>();
    public static int kind; public static boolean wave;
    private static int chosen = -1; private static boolean free; private static long freed, toldAt;
    public static CompoundTag told = new CompoundTag();
    private static final int[] COL = {0xFFF0B04A, 0xFF5AD0F4, 0xFFE8605A, 0xFFC48CF0}, WIDE = {16, 16, 18, 30};
    private static final String[][] NAME = {{"Х-101", "Kh-101"}, {"«Калибр»", "Kalibr"}, {"«Циркон»", "Zircon"}, {"«Кинжал»", "Kinzhal"}};

    public static void init() { Plans.clientOpen = AppsCase::open; }
    public static void open() { free = false; OsScreen.alone("case", null); Os.send("case.look"); }
    static void told(CompoundTag t) { told = t; toldAt = System.currentTimeMillis(); }
    private static String name(int k) { return L(NAME[k][0], NAME[k][1]); }
    private static int have(int k) { int[] h = told.getIntArray("have").orElse(new int[0]); return k < h.length ? h[k] : 0; }
    private static boolean rich() { return told.getBooleanOr("free", false); }
    private static int used(int k) { int n = 0; for (int[] p : POINTS) if (p[2] == k) n++; return n; }
    /** Seconds to the launch, or -1. */
    private static int left() { int l = told.getIntOr("left", -1); return l < 0 ? -1 : (int) Math.max(0, Math.ceil(l / 20.0 - (System.currentTimeMillis() - toldAt) / 1000.0)); }
    private static CompoundTag plan() { int[] q = new int[POINTS.size() * 3]; for (int i = 0; i < POINTS.size(); i++) System.arraycopy(POINTS.get(i), 0, q, i * 3, 3); CompoundTag t = new CompoundTag(); t.putIntArray("p", q); t.putBoolean("w", wave); return t; }
    /** Puts the next point down. */
    public static void add(int x, int z) { if (POINTS.size() >= Plans.MOST) { Os.note(L("В плане уже " + Plans.MOST + " точек", Plans.MOST + " points are in the plan already")); return; } POINTS.add(new int[]{x, z, kind}); chosen = -1; free = false; }

    public static final class Case extends App {
        private int tick;
        public Case() { wide = 380; high = 226; }
        @Override public void tick() { if (++tick % 10 == 0) Os.send("case.look"); }

        @Override
        public void frame(Ui u) {
            var p = Minecraft.getInstance().player; int side = Math.min(108, u.w * 3 / 10), X = u.x + side, foot = 50, mw = u.w - side, mh = u.h - foot, left = left(); boolean busy = left >= 0; if (free && System.currentTimeMillis() - freed > 15_000) free = false;
            // what there is to send
            u.box(u.x, u.y, side, u.h, 0xFF10161A); int rh = Math.min(26, (u.h - 74) / 4), y = u.y;
            for (int k = 0; k < NAME.length; k++, y += rh) {
                boolean on = kind == k; if (on) { u.box(u.x, y, side, rh - 1, 0xFF22303A); u.box(u.x, y, 2, rh - 1, COL[k]); } else if (u.in(u.x, y, side, rh - 1)) u.box(u.x, y, side, rh - 1, 0xFF18212A);
                Rounds.Round r = Rounds.get(Plans.Kind.values()[k].round); if (r != null) u.item(r.one(), u.x + 4, y + (rh - 17) / 2); int n = have(k), w = used(k); u.text(name(k), u.x + 23, y + rh / 2 - 8, INK, side - 24);
                u.text(rich() ? L("без счёта", "no limit") : w > 0 ? w + L(" из ", " of ") + n : L("есть ", "have ") + n, u.x + 23, y + rh / 2 + 2, !rich() && w > n ? RED : DIM, side - 24); u.spot("case:" + Plans.Kind.values()[k].round, u.x, y, side, rh - 1);
                if (u.tapped(u.x, y, side, rh - 1)) { kind = k; if (chosen >= 0 && chosen < POINTS.size() && !busy) POINTS.get(chosen)[2] = k; }
            }
            // the plans that lie in the case
            ListTag l = told.getListOrEmpty("plans"); u.box(u.x, y, side, 1, 0xFF2A3A44); u.text(L("Планы", "Plans") + " " + l.size() + "/" + Plans.KEEP, u.x + 5, y + 4, DIM); boolean can = !POINTS.isEmpty() && l.size() < Plans.KEEP; if (u.button(L("Сохр.", "Keep"), u.x + side - 40, y + 1, 38, 14, can, false)) { CompoundTag t = plan(); t.putString("n", L("План ", "Plan ") + free(l)); Os.send("case.keep", t); } u.spot("case:keep", u.x + side - 40, y + 1, 38, 14); y += 16;
            int room = u.y + u.h - y, o = u.roll("plans", u.x, y, side, room, l.size() * 17), py = y - o;
            for (int i = 0; i < l.size(); i++, py += 17) {
                CompoundTag c = l.getCompoundOrEmpty(i); if (u.in(u.x, py, side, 16)) u.box(u.x, py, side, 16, 0xFF18212A); u.text(c.getStringOr("n", "?"), u.x + 5, py + 4, INK, side - 50); u.end("" + c.getIntArray("p").orElse(new int[0]).length / 3, u.x + side - 22, py + 4, DIM); u.spot("plan:" + i, u.x, py, side - 20, 16);
                if (u.button("×", u.x + side - 18, py + 1, 15, 14)) Os.send("case.drop", "i", i); else if (!busy && u.tapped(u.x, py, side - 20, 16)) { int[] q = c.getIntArray("p").orElse(new int[0]); POINTS.clear(); for (int j = 0; j + 2 < q.length; j += 3) POINTS.add(new int[]{q[j], q[j + 1], q[j + 2]}); wave = c.getBooleanOr("w", false); chosen = -1; free = false; if (q.length > 2) V.look(q[0], q[1]); }
            }
            u.rolled(); if (l.isEmpty()) u.wrap(L("Сохрани план, и он останется в кейсе", "Keep a plan and it stays in the case"), u.x + 5, y + 3, side - 8, DIM);
            // the map
            V.land(u, X, u.y, mw, mh, p.getX(), p.getZ()); u.g.enableScissor(X, u.y, X + mw, u.y + mh); boolean tools = V.tools(u);
            for (CompoundTag m : Os.marks) if (here(m)) { int a = V.x(m), b = V.y(m), k = MARK[m.getIntOr("c", 0) & 7]; for (int i = 0; i < 4; i++) { u.box(a - i, b - 3 + i, i * 2 + 1, 1, k); u.box(a - 3 + i, b + 1 + i, 7 - i * 2, 1, k); } u.g.drawString(u.font, m.getStringOr("n", ""), a + 6, b - 4, k); }
            for (CompoundTag m : Os.men) if (here(m)) { Chart.arrow(u, V.x(m), V.y(m), m.getFloatOr("r", 0), 0xFF5AD0F4); u.g.drawString(u.font, m.getStringOr("n", ""), V.x(m) + 7, V.y(m) - 4, 0xFFBFEFFF); }
            int ax = V.x(p.getX()), ay = V.y(p.getZ()); boolean hit = false;
            for (int i = 0; i < POINTS.size(); i++) {
                int[] q = POINTS.get(i); int a = V.x(q[0] + 0.5), b = V.y(q[1] + 0.5), c = COL[q[2]]; V.dots(u, ax, ay, a, b, fade(c, 80), 8); V.ring(u, q[0] + 0.5, q[1] + 0.5, WIDE[q[2]], c);
                u.soft(a - 6, b - 6, 13, 13, i == chosen ? 0xFFFFFFFF : 0xE0101619); u.soft(a - 5, b - 5, 11, 11, c); String s = "" + (i + 1); u.text(s, a - u.font.width(s) / 2 + (s.length() > 1 ? 0 : 1), b - 4, 0xFF101619);
                if (u.tap && !tools && !busy && u.in(a - 8, b - 8, 17, 17)) { chosen = chosen == i ? -1 : i; u.tap = false; hit = true; if (chosen >= 0) kind = q[2]; }
            }
            Chart.arrow(u, ax, ay, p.getYRot(), Os.accent()); u.g.disableScissor(); V.knobs(u); u.spot("casemap", X, u.y, mw, mh);
            if (!busy && !hit && !tools && u.tapped(X, u.y, mw, mh)) add(V.wx(u.mx), V.wz(u.my));
            if (busy) { String s = left > 0 ? L("Пуск через ", "Launch in ") + left : L("Ракеты в воздухе", "Missiles are away"); int w = u.font.width(s) * 2 + 20, bx = X + (mw - w) / 2; u.soft(bx, u.y + 8, w, 26, 0xD0301414); u.big(s, bx + 10, u.y + 13, 2, 0xFFFFD0C0); }
            // the panel
            int fy = u.y + mh; u.box(X, fy, mw, foot, 0xFF141A1E); u.box(X, fy, mw, 1, 0xFF2A3A44); String no = null;
            if (!rich()) for (int k = 0; k < NAME.length; k++) if (used(k) > have(k)) no = L("Не хватает ракет: ", "Not enough missiles: ") + name(k); if (no == null) for (int[] q : POINTS) if (Math.hypot(p.getX() - q[0], p.getZ() - q[1]) < WIDE[q[2]] * 1.5) no = L("Ты сам в зоне удара!", "You are in the danger zone yourself!"); int rest = told.getIntOr("rest", 0);
            u.text(chosen >= 0 && chosen < POINTS.size() ? (chosen + 1) + ": " + name(POINTS.get(chosen)[2]) + "  " + POINTS.get(chosen)[0] + " / " + POINTS.get(chosen)[1] : POINTS.isEmpty() ? L("Ткни по карте, куда бить", "Touch the map where to strike") : L("Точек: ", "Points: ") + POINTS.size() + L(" из ", " of ") + Plans.MOST, X + 5, fy + 5, POINTS.isEmpty() ? DIM : INK, mw - 10);
            if (no != null) u.text("! " + no, X + 5, fy + 16, RED, mw - 10); else if (free) u.text(L("Предохранитель снят", "The safety is off"), X + 5, fy + 16, RED); else if (!busy && rest > 0) u.text(L("Кейс остывает: ", "Cooling down: ") + rest / 20 + L(" с", " s"), X + 5, fy + 16, AMBER);
            int by = fy + 29, bx = X + 4, fw = 62, sx = X + mw - fw - 5; boolean one = chosen >= 0 && chosen < POINTS.size();
            if (u.button(one ? L("Убрать", "Remove") : L("Очистить", "Clear"), bx, by, 56, 17, !POINTS.isEmpty() && !busy, false)) { if (one) POINTS.remove(chosen); else POINTS.clear(); chosen = -1; free = false; } u.spot("case:remove", bx, by, 56, 17); bx += 59;
            if (u.button(wave ? L("Волной", "In turn") : L("Разом", "At once"), bx, by, 52, 17, !busy, false)) { wave = !wave; free = false; } u.spot("case:wave", bx, by, 52, 17);
            if (busy) { if (u.button(L("Отбой", "Cancel"), sx, by, fw, 17, left > 0, false)) Os.send("case.stop"); u.spot("case:stop", sx, by, fw, 17); return; }
            boolean ready = !POINTS.isEmpty() && rest <= 0 && (rich() || no == null || !no.startsWith(L("Не", "Not")));
            if (u.button(free ? L("Закрыть", "Lock") : L("Предохр.", "Safety"), sx - 60, by, 57, 17, ready || free, free)) { free = !free; freed = System.currentTimeMillis(); Os.sound(net.minecraft.sounds.SoundEvents.LEVER_CLICK, 0.6f); } u.spot("case:safety", sx - 60, by, 57, 17);
            boolean hot = free && ready; u.soft(sx - 1, by - 1, fw + 2, 19, hot ? 0xFFFF9A84 : 0xFF3A2826); u.soft(sx, by, fw, 17, hot ? u.in(sx, by, fw, 17) ? 0xFFFF5A44 : 0xFFD83A2A : 0xFF4A2C28); u.mid(L("ПУСК", "FIRE") + (POINTS.isEmpty() ? "" : " ×" + POINTS.size()), sx, by + 5, fw, hot ? 0xFFFFFFFF : 0xFF8A6A64); u.spot("case:fire", sx, by, fw, 17);
            if (hot && u.tapped(sx, by, fw, 17)) { Os.send("case.fire", plan()); free = false; Os.sound(com.monolith.f35b.MonolithF35B.SND_OS_OPEN, 0.7f); }
        }
        /** The first number no plan has yet. */
        private static int free(ListTag l) { for (int n = 1; ; n++) { boolean had = false; for (int i = 0; i < l.size(); i++) if (l.getCompoundOrEmpty(i).getStringOr("n", "").endsWith(" " + n)) had = true; if (!had) return n; } }
    }
    private AppsCase() { }
}
