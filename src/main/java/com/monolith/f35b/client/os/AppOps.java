package com.monolith.f35b.client.os;

import com.monolith.f35b.client.OpsClient;
import com.monolith.f35b.war.Ops;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The operations: what is on the board, squads that can still be joined, and for whoever is in one the plan on the map with the ways in and out and the men on it. */
public final class AppOps extends App {
    private static final MapView V = new MapView("os_ops"); static { V.zoom = 4; } private static int pick, seen; private long asked;
    public AppOps() { wide = 372; high = 232; }
    static String kind(int k) { return switch (k) { case Ops.RAID -> L("Налёт", "Raid"); case Ops.HEIST -> L("Угон", "Heist"); case Ops.HUNT -> L("Ликвидация", "Hunt"); default -> L("Оборона", "Defence"); }; }
    private static int hue(int k) { return switch (k) { case Ops.RAID -> 0xFFF0904A; case Ops.HEIST -> 0xFF4CD08C; case Ops.HUNT -> 0xFFE8605A; default -> 0xFF5AB4F0; }; }
    private static String grade(int g) { return "★".repeat(Math.max(1, Math.min(3, g))); }
    private static String sum(long n) { return String.format(java.util.Locale.ROOT, "%,d", n).replace(',', ' ') + L(" кр", " cr"); }
    private static String text(CompoundTag o) {
        int g = o.getIntOr("guard", 0); return switch (o.getIntOr("kind", 0)) {
            case Ops.RAID -> L("В лагере склад снарядов. Заложи заряд и уйди, пока он не рванул. Охрана: " + g + " человек.", "A store of shells in a camp. Set the charge and be gone before it goes up. Guards: " + g + ".");
            case Ops.HEIST -> L("Под сетью стоит " + Os.vehicle(o.getStringOr("prize", "")) + ". Угони и доведи до точки сдачи. Охрана: " + g + ". Одну машину в сутки оставляешь себе.", "Under the net stands " + Os.vehicle(o.getStringOr("prize", "")) + ". Drive it off and bring it to the mark. Guards: " + g + ". One machine a day is yours to keep.");
            case Ops.HUNT -> L("Командир сидит в палатке. Сними его и уходи. Охрана: " + g + " человек.", "Their commander sits in the tent. Take him out and get away. Guards: " + g + ".");
            default -> L("Займи высоту и выдержи " + g + " волн. На высоте есть мешки, снаряды и аптечки.", "Take the hill and hold it against " + g + " waves. There are sandbags, rounds and first aid on it."); };
    }

    @Override
    public void frame(Ui u) {
        long now = System.currentTimeMillis(); if (now - asked > 3000) { asked = now; Os.send("ops", "op", "list"); } CompoundTag all = OpsClient.all, mine = all.getCompoundOrEmpty("mine"); if (!mine.isEmpty()) { plan(u, mine, now); return; } seen = 0;
        int X = u.x + 5, y = u.y + 5, W = u.w - 10, lw = W * 46 / 100; List<CompoundTag> l = new ArrayList<>(Lands.list(all, "offers")); int offers = l.size(); l.addAll(Lands.list(all, "going")); if (l.isEmpty()) { u.mid(L("Связь со штабом…", "Calling headquarters…"), u.x, u.y + u.h / 2, u.w, DIM); return; }
        CompoundTag t = l.get(0); for (CompoundTag c : l) if (c.getIntOr("id", 0) == pick) t = c; pick = t.getIntOr("id", 0); int H = u.y + u.h - y - 4, tall = l.size() * 34 + (l.size() > offers ? 14 : 0), off = u.roll("ops", X, y, lw, H, tall), b = y - off;
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.get(i); if (i == offers) { u.text(L("Уже идут, можно вступить", "Under way, you can join"), X + 2, b + 3, DIM, lw - 8); b += 14; } boolean on = c == t; int k = c.getIntOr("kind", 0); u.soft(X, b, lw - 6, 32, on ? CARD2 : CARD); u.box(X, b + 4, 2, 24, hue(k)); u.text("«" + c.getStringOr("n", "") + "»", X + 8, b + 5, INK, lw - 60); u.end(grade(c.getIntOr("grade", 1)), X + lw - 12, b + 5, AMBER);
            u.text(kind(k) + (i >= offers ? ", " + c.getStringOr("lead", "?") + " (" + c.getIntOr("men", 1) + ")" : ""), X + 8, b + 18, hue(k), lw - 76); u.end(sum(c.getIntOr("money", 0)), X + lw - 12, b + 18, DIM); if (u.tapped(X, b, lw - 6, 32)) pick = c.getIntOr("id", 0); b += 34;
        }
        u.rolled(); int x = X + lw + 3, w = W - lw - 3, k = t.getIntOr("kind", 0); boolean open = Lands.list(all, "offers").contains(t); u.big("«" + t.getStringOr("n", "") + "»", x, y, 1.25f, INK); y += 16; u.text(kind(k) + "  " + grade(t.getIntOr("grade", 1)), x, y, hue(k), w); y += 14; if (k == Ops.HEIST) { u.soft(x, y, w, 46, 0xFF10181C); u.g.pose().pushMatrix(); u.g.pose().translate(x + w / 2f - 20, y + 3); u.g.pose().scale(2.5f, 2.5f); u.item(Os.icon(t.getStringOr("prize", "")), 0, 0); u.g.pose().popMatrix(); y += 50; }
        y += u.wrap(text(t), x, y, w, 0xFFC8D6D0) + 5; y += u.wrap(L("Каждому: ", "For everybody: ") + sum(t.getIntOr("money", 0)) + L(" и ", " and ") + t.getIntOr("xp", 0) + L(" опыта", " xp"), x, y, w, AMBER) + 3; int today = all.getIntOr("today", 0); if (today >= 5) { u.text(L("Сегодня уже ", "Today already ") + today + L(": платят половину", ": half the pay"), x, y, DIM, w); y += 12; } if (k == Ops.HEIST && !all.getBooleanOr("keeps", true)) y += u.wrap(L("Сегодня машину заберёт штаб, зато заплатит больше.", "Today headquarters takes the machine and pays more."), x, y, w, DIM) + 2;
        int by = u.y + u.h - 25; if (u.button(open ? L("Собрать отряд", "Gather a squad") : L("Вступить", "Join"), x, by, w, 20, true, true)) { Os.send("ops", "op", open ? "take" : "join", "id", pick); asked = 0; }
    }

    // ------------------------------------------------------------------ the plan
    private void plan(Ui u, CompoundTag o, long now) {
        int side = 148, X = u.x, mw = u.w - side, id = o.getIntOr("id", 0), k = o.getIntOr("kind", 0), st = o.getIntOr("stage", 0), x = o.getIntOr("x", 0), z = o.getIntOr("z", 0), ox = o.getIntOr("ox", 0), oz = o.getIntOr("oz", 0), fx = o.getIntOr("fx", 0), fz = o.getIntOr("fz", 0); var p = Minecraft.getInstance().player; if (p == null) return;
        if (seen != id) { seen = id; V.look((x + fx) / 2.0, (z + fz) / 2.0); double far = Math.max(Math.abs(x - fx), Math.abs(z - fz)) + 160; V.zoom = 0; while (V.zoom < MapView.ZOOM.length - 1 && far / MapView.ZOOM[V.zoom] > Math.min(mw, u.h) * 0.92) V.zoom++; }
        V.land(u, X, u.y, mw, u.h, (x + fx) / 2.0, (z + fz) / 2.0); u.g.enableScissor(X, u.y, X + mw, u.y + u.h); way(u, o.getIntArray("side").orElse(new int[0]), 0xFFF0B04A); way(u, o.getIntArray("main").orElse(new int[0]), 0xFF5AB4F0);
        int cx = V.x(x + 0.5), cy = V.y(z + 0.5), beat = (int) (now / 90 % 14); for (int r : new int[]{16, 17}) V.ring(u, x + 0.5, z + 0.5, r, hue(k)); if (k != Ops.HOLD) V.ring(u, x + 0.5, z + 0.5, 110, 0x80E8605A); else V.ring(u, x + 0.5, z + 0.5, 32, 0xA05AB4F0); if (st < Ops.OUT) u.frame(cx - beat, cy - beat, beat * 2 + 1, beat * 2 + 1, 0x90000000 | hue(k) & 0xFFFFFF); cross(u, cx, cy, hue(k)); tag(u, k == Ops.HOLD ? L("ВЫСОТА", "THE HILL") : L("ЛАГЕРЬ", "THE CAMP"), cx, cy - 16, hue(k));
        if (k != Ops.HOLD) { int ax = V.x(ox + 0.5), ay = V.y(oz + 0.5); u.box(ax - 4, ay - 4, 9, 9, 0xFF0C1414); u.box(ax - 3, ay - 3, 7, 7, 0xFF4CD08C); tag(u, k == Ops.HEIST ? L("СДАТЬ", "HAND OVER") : L("ОТХОД", "WAY OUT"), ax, ay - 14, 0xFF4CD08C); V.dots(u, cx, cy, ax, ay, 0x904CD08C, 7); }
        int sx = V.x(fx + 0.5), sy = V.y(fz + 0.5); u.box(sx - 3, sy - 3, 7, 7, 0xFF0C1414); u.box(sx - 2, sy - 2, 5, 5, INK); tag(u, L("СБОР", "START"), sx, sy + 7, INK); int from = o.getIntOr("from", -1); if (k == Ops.HOLD && st == Ops.FIGHT && from >= 0) { double a = from * Math.PI / 4; for (int i = 0; i < 5; i++) { int d = 26 + i * 6 - (int) (now / 120 % 6); cross(u, cx + (int) (Math.cos(a) * d), cy + (int) (Math.sin(a) * d), 0xFFE8605A); } }
        for (CompoundTag m : Lands.list(o, "squad")) if (m.getBooleanOr("on", false) && !m.getStringOr("n", "").equals(p.getGameProfile().name())) { int a = V.x(m.getIntOr("x", 0) + 0.5), b = V.y(m.getIntOr("z", 0) + 0.5); AppsNet.Chart.arrow(u, a, b, m.getFloatOr("r", 0), m.getBooleanOr("up", true) ? 0xFF5AD0F4 : 0xFF6A7476); u.g.drawString(u.font, m.getStringOr("n", ""), a + 7, b - 4, 0xFFBFEFFF); } AppsNet.Chart.arrow(u, V.x(p.getX()), V.y(p.getZ()), p.getYRot(), Os.accent()); u.g.disableScissor(); V.knobs(u);

        int bx = X + mw + 5, y = u.y + 5, w = side - 10; u.box(X + mw, u.y, side, u.h, 0xFF101617); u.text("«" + o.getStringOr("n", "") + "»", bx, y, INK, w - 26); u.end(grade(o.getIntOr("grade", 1)), bx + w, y, AMBER); y += 11; u.text(kind(k), bx, y, hue(k), w); long left = o.getLongOr("left", 0) - (now - OpsClient.at); if (st > Ops.GATHER) u.end(clock(left), bx + w, y, left < 120_000 ? RED : INK); y += 13;
        List<String> s = steps(o, k); int here = st == Ops.GATHER ? 0 : st == Ops.ROAD ? 1 : st == Ops.FIGHT ? 2 : 3; for (int i = 0; i < s.size(); i++) { boolean done = i < here; int c = done ? 0xFF5E7A70 : i == here ? INK : 0xFF7E8C88; u.soft(bx, y + 1, 7, 7, done ? 0xFF2E8A5E : i == here ? hue(k) : 0xFF263032); if (done) { u.box(bx + 2, y + 4, 1, 2, INK); u.box(bx + 3, y + 5, 1, 1, INK); u.box(bx + 4, y + 3, 1, 2, INK); } y += u.wrap(s.get(i), bx + 11, y, w - 11, c) + 3; }
        y += 2; u.box(bx, y, w, 1, 0xFF263032); y += 4; List<CompoundTag> men = Lands.list(o, "squad"); int foot = u.y + u.h - 24; u.text(L("Отряд ", "Squad ") + men.size() + "/8" + (st > Ops.GATHER ? L(", потери ", ", lost ") + o.getIntOr("deaths", 0) + "/" + o.getIntOr("lives", 5) : ""), bx, y, DIM, w); y += 11;
        for (CompoundTag m : men) { if (y > foot - 10) break; boolean on = m.getBooleanOr("on", false), up = m.getBooleanOr("up", false); u.box(bx + 1, y + 3, 4, 4, !on ? 0xFF4A5658 : up ? GREEN : RED); u.text(m.getStringOr("n", "?") + (m.getBooleanOr("lead", false) ? " ★" : ""), bx + 9, y, on ? INK : DIM, w - 50); if (on) u.end(up ? (int) Math.hypot(m.getIntOr("x", 0) - x, m.getIntOr("z", 0) - z) + L(" м", " m") : L("ранен", "down"), bx + w, y, DIM); y += 11; }
        boolean boss = o.getBooleanOr("boss", false); if (st == Ops.GATHER && boss) { if (u.button(L("Выступаем", "Move out"), bx, foot, w - 44, 19, true, true)) { Os.send("ops", "op", "go"); asked = 0; } if (u.button(L("Отмена", "Call off"), bx + w - 41, foot, 41, 19, true, false)) { Os.send("ops", "op", "stop"); asked = 0; } }
        else { int gx = st == Ops.OUT ? ox : x, gz = st == Ops.OUT ? oz : z; if (u.button(L("Вести", "Lead me"), bx, foot, w / 2 - 2, 19, true, st > Ops.GATHER)) Os.lead(gx, o.getIntOr("y", 64), gz, "«" + o.getStringOr("n", "") + "»"); boolean q = AppsWar.sure("opsleave"); if (u.button(q ? L("Точно?", "Sure?") : L("Выйти", "Leave"), bx + w / 2 + 2, foot, w / 2 - 2, 19, true, false)) { if (q) { Os.send("ops", "op", "leave"); asked = 0; } else AppsWar.ask("opsleave"); } if (st == Ops.GATHER) u.text(L("Ждём командира", "The leader starts it"), bx, foot - 11, AMBER, w); }
    }
    private static List<String> steps(CompoundTag o, int k) {
        List<String> s = new ArrayList<>(); int guard = o.getIntOr("guard", 0), have = o.getIntOr("have", 0), need = o.getIntOr("need", 0); s.add(L("Собрать отряд", "Gather the squad")); s.add(L("Дойти. Синяя дорога прямая, жёлтая в обход", "Get there. The blue way is straight, the yellow one goes round"));
        String g = need > 0 && k != Ops.HOLD ? L(" Охраны ", " Guards ") + have + "/" + need : ""; switch (k) { case Ops.RAID -> { s.add(o.getIntOr("fuse", -1) >= 0 ? L("Заряд стоит, назад!", "The charge is set, get back!") : L("Заложить заряд: нажми на ящики.", "Set the charge: click the crates.") + g); s.add(L("Уйти дальше 110 метров", "Get 110 metres away")); } case Ops.HEIST -> { s.add(L("Сесть за управление: ", "Take the controls: ") + Os.vehicle(o.getStringOr("prize", "")) + "." + g); s.add(L("Довести до точки сдачи", "Bring it to the mark")); } case Ops.HUNT -> { s.add(L("Снять командира.", "Take out the commander.") + g); s.add(L("Уйти дальше 110 метров", "Get 110 metres away")); } default -> s.add(L("Держать высоту, волна ", "Hold the hill, wave ") + o.getIntOr("wave", 0) + "/" + guard + (have > 0 ? L(", врагов ", ", foes ") + have : "")); } return s;
    }
    static String clock(long ms) { long s = Math.max(0, ms / 1000); return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60; }
    private static void way(Ui u, int[] w, int c) { for (int i = 0; i + 3 < w.length; i += 2) V.dots(u, V.x(w[i] + 0.5), V.y(w[i + 1] + 0.5), V.x(w[i + 2] + 0.5), V.y(w[i + 3] + 0.5), c, 6); if (w.length < 4) return; int n = w.length, ax = V.x(w[n - 2] + 0.5), ay = V.y(w[n - 1] + 0.5); double a = Math.atan2(ay - V.y(w[n - 3] + 0.5), ax - V.x(w[n - 4] + 0.5)); for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 7; i++) u.box((int) (ax - Math.cos(a + s * 0.6) * i), (int) (ay - Math.sin(a + s * 0.6) * i), 2, 2, c); }
    private static void cross(Ui u, int x, int y, int c) { for (int i = -3; i <= 3; i++) { u.box(x + i, y + i, 1, 1, c); u.box(x + i, y - i, 1, 1, c); u.box(x + i + 1, y + i, 1, 1, c); u.box(x + i + 1, y - i, 1, 1, c); } }
    private static void tag(Ui u, String s, int x, int y, int c) { int w = u.font.width(s); u.box(x - w / 2 - 2, y - 1, w + 4, 10, 0xB00C1414); u.g.drawString(u.font, s, x - w / 2, y, c); }
}
