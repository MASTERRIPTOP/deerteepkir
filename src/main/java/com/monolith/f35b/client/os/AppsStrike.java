package com.monolith.f35b.client.os;

import com.monolith.f35b.entity.MortarEntity;
import com.monolith.f35b.entity.Remote;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.util.List;

import static com.monolith.f35b.client.os.AppsNet.*;
import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The program for launchers that are tied to this computer: choose one, touch the map, take off the safety, fire. */
public final class AppsStrike {
    static final MapView V = new MapView("os_strike");
    /** Stands beside this mortar and needs no computer; -1 otherwise. */
    static int beside = -1;
    static String chosen = "";
    static int[] target; private static boolean free; private static long freed; private static int rounds = 1, kind;

    /** From the panel of a mortar. */
    public static void mortar(MortarEntity m) { beside = m.getId(); chosen = m.getStringUUID(); target = null; V.follow = true; Os.send("guns", "near", beside); OsScreen.aim(); }

    public static final class Strike extends App {
        private int tick;
        public Strike() { wide = 350; high = 226; Os.send("guns", "near", beside); }
        @Override public void tick() { if (++tick % 10 == 0) Os.send("guns", "near", beside); }
        private static String name(CompoundTag c) { return Os.vehicle(c.getStringOr("type", "")); }
        private static int radius(String type) { return type.equals("topol") ? 40 : type.equals("iskander") ? 30 : type.startsWith("mortar") ? 12 : 16; }

        @Override
        public void frame(Ui u) {
            List<CompoundTag> l = Os.guns; var p = Minecraft.getInstance().player;
            if (l.isEmpty()) { u.icon("strike", u.x + u.w / 2 - 24, u.y + u.h / 2 - 58, 48); u.wrap(L("Возьми КПК в руку и нажми им на «Тополь» с «Орешником», «Искандер», «Смерч», HIMARS или миномёт: установка привяжется. Потом ткни здесь по карте и жми «Пуск», хоть с другого конца карты.", "Take the computer in your hand and use it on a Topol, Iskander, Smerch, HIMARS or a mortar: it is tied to you then. After that touch the map here and press Fire, from anywhere."), u.x + 20, u.y + u.h / 2 - 2, u.w - 40, DIM); return; }
            CompoundTag c = null; for (CompoundTag q : l) if (q.getStringOr("id", "").equals(chosen)) c = q; if (c == null) { c = l.get(0); chosen = c.getStringOr("id", ""); }
            int side = Math.min(96, u.w * 3 / 10), X = u.x + side, foot = 50, mw = u.w - side, mh = u.h - foot; u.box(u.x, u.y, side, u.h, 0xFF101617);
            int o = u.roll("guns", u.x, u.y, side, u.h, l.size() * 30), y = u.y - o;
            for (CompoundTag q : l) {
                boolean on = q == c; int st = q.getIntOr("st", 0); if (on) { u.box(u.x, y, side, 29, 0xFF2C2222); u.box(u.x, y, 2, 29, RED); } else if (u.in(u.x, y, side, 29)) u.box(u.x, y, side, 29, 0xFF182022);
                u.item(Os.icon(q.getStringOr("type", "")), u.x + 4, y + 6); u.text(name(q), u.x + 23, y + 5, INK, side - 26); float rel = q.getFloatOr("rel", 0);
                String s = q.getBooleanOr("call", false) ? L("вызываю…", "calling…") : !q.getBooleanOr("up", false) ? L("спит", "asleep") : q.getBooleanOr("jam", false) ? L("помехи", "jammed") : q.getBooleanOr("driver", false) ? L("водитель", "driver") : st == Remote.READY ? Math.round(q.getFloatOr("pr", 0) * 100) + "%" : st == Remote.FIRING ? L("огонь", "firing") : rel > 0 ? L("заряд ", "load ") + (int) Math.ceil(rel) + L(" с", " s") : L("готов ×", "ready ×") + q.getIntOr("n", 0);
                u.text(s, u.x + 23, y + 16, st > 0 ? AMBER : rel > 0 || q.getBooleanOr("jam", false) ? RED : GREEN, side - 26); u.spot("gun:" + q.getStringOr("type", ""), u.x, y, side, 29); if (u.tapped(u.x, y, side, 29)) { if (!on) { free = false; rounds = 1; V.follow = true; } chosen = q.getStringOr("id", ""); c = q; } y += 30;
            }
            u.rolled();
            String type = c.getStringOr("type", ""); boolean here = here(c); double gx = c.getIntOr("x", 0) + 0.5, gz = c.getIntOr("z", 0) + 0.5; int min = c.getIntOr("min", 0), max = c.getIntOr("max", 0), n = c.getIntOr("n", 1), st = c.getIntOr("st", 0);
            if (!here) { u.wrap(L("Установка в другом мире. Перейди туда, чтобы целиться.", "The launcher is in another world. Go there to aim."), X + 12, u.y + 20, mw - 24, DIM); return; }
            V.land(u, X, u.y, mw, mh, gx, gz); u.g.enableScissor(X, u.y, X + mw, u.y + mh); boolean tools = V.tools(u); if (max > 0) { V.ring(u, gx, gz, max, 0xFFE8605A); V.ring(u, gx, gz, min, 0xFFF0B04A); }
            for (CompoundTag m : Os.marks) if (here(m)) { int a = V.x(m), b = V.y(m), k = MARK[m.getIntOr("c", 0) & 7]; for (int i = 0; i < 4; i++) { u.box(a - i, b - 3 + i, i * 2 + 1, 1, k); u.box(a - 3 + i, b + 1 + i, 7 - i * 2, 1, k); } u.g.drawString(u.font, m.getStringOr("n", ""), a + 6, b - 4, k); if (u.tap && !tools && u.in(a - 7, b - 7, 14, 14)) { target = new int[]{m.getIntOr("x", 0), m.getIntOr("z", 0)}; u.tap = false; free = false; } }
            for (CompoundTag m : Os.men) if (here(m)) { Chart.arrow(u, V.x(m), V.y(m), m.getFloatOr("r", 0), 0xFF5AD0F4); u.g.drawString(u.font, m.getStringOr("n", ""), V.x(m) + 7, V.y(m) - 4, 0xFFBFEFFF); }
            Chart.arrow(u, V.x(p.getX()), V.y(p.getZ()), p.getYRot(), Os.accent()); int ax = V.x(gx), ay = V.y(gz); u.soft(ax - 7, ay - 7, 14, 14, 0xD0301C1C); u.frame(ax - 7, ay - 7, 14, 14, RED); u.g.pose().pushMatrix(); u.g.pose().translate(ax - 6, ay - 6); u.g.pose().scale(0.75f, 0.75f); u.item(Os.icon(type), 0, 0); u.g.pose().popMatrix();
            double d = target == null ? 0 : Math.hypot(target[0] + 0.5 - gx, target[1] + 0.5 - gz); boolean reach = target != null && d >= min && d <= max;
            if (target != null) { int a = V.x(target[0] + 0.5), b = V.y(target[1] + 0.5), k = reach ? RED : 0xFF8A8A8A; V.dots(u, ax, ay, a, b, fade(k, 150), 6); V.ring(u, target[0] + 0.5, target[1] + 0.5, radius(type), k); for (int i = 3; i < 9; i++) { u.box(a - i, b, 1, 1, k); u.box(a + i, b, 1, 1, k); u.box(a, b - i, 1, 1, k); u.box(a, b + i, 1, 1, k); } }
            for (Os.Shot s : Os.SHOTS) if (s.dim().equals(dim())) { int a = V.x(s.x() + 0.5), b = V.y(s.z() + 0.5); long left = s.at() - System.currentTimeMillis(); int r = 4 + (int) (System.currentTimeMillis() / 60 % 10); u.frame(a - r, b - r, r * 2 + 1, r * 2 + 1, AMBER); u.g.drawString(u.font, left > 0 ? left / 1000 + 1 + L(" с", " s") : L("удар", "impact"), a + 8, b - 4, AMBER); }
            u.g.disableScissor(); V.knobs(u);
            if (st == 0 && u.tapped(X, u.y, mw, mh)) { target = new int[]{V.wx(u.mx), V.wz(u.my)}; free = false; } u.spot("strikemap", X, u.y, mw, mh);
            // the panel
            int fy = u.y + mh; u.box(X, fy, mw, foot, 0xFF1A1616); u.box(X, fy, mw, 1, 0xFF4A2C2A); if (free && System.currentTimeMillis() - freed > 15_000) free = false;
            boolean busy = st > 0 || c.getBooleanOr("call", false), can = reach && !busy && !c.getBooleanOr("driver", false) && !c.getBooleanOr("jam", false) && (!c.getBooleanOr("up", false) || c.getFloatOr("rel", 0) <= 0 && n > 0);
            String near = null; if (target != null) { double r = radius(type) * 1.4; if (Math.hypot(p.getX() - target[0], p.getZ() - target[1]) < r) near = L("Ты сам в зоне удара!", "You are in the danger zone yourself!"); for (CompoundTag m : Os.men) if (here(m) && Math.hypot(m.getIntOr("x", 0) - target[0], m.getIntOr("z", 0) - target[1]) < r) near = L("Рядом свой: ", "A friend is there: ") + m.getStringOr("n", ""); }
            if (target == null) u.text(L("Ткни по карте, куда стрелять", "Touch the map where to fire"), X + 5, fy + 5, DIM, mw - 8);
            else { float t = c.getFloatOr("t0", 0) + (c.getFloatOr("t1", 0) - c.getFloatOr("t0", 0)) * (float) d / 1000; u.text(target[0] + " / " + target[1], X + 5, fy + 5, INK); u.end(!reach ? d < min ? L("слишком близко", "too close") : L("не достанет", "out of reach") : dist(d) + L(" · лететь ", " · flies ") + Math.round(t) + L(" с", " s"), X + mw - 5, fy + 5, reach ? DIM : RED); }
            if (near != null) u.text("! " + near, X + 5, fy + 16, RED, mw - 10); else if (busy) u.text(c.getBooleanOr("call", false) ? L("Вызываю установку…", "Calling the launcher…") : st == Remote.READY ? L("Готовится к пуску", "Getting ready") : L("Пуск!", "Away!"), X + 5, fy + 16, AMBER); else if (free) u.text(L("Предохранитель снят", "The safety is off"), X + 5, fy + 16, RED);
            if (busy) { float pr = st == Remote.FIRING ? 1 : c.getFloatOr("pr", 0); u.box(X + mw - 104, fy + 18, 98, 4, 0xFF33201E); u.box(X + mw - 104, fy + 18, (int) (98 * pr), 4, AMBER); }
            int by = fy + 29, bx = X + 4; boolean many = !type.equals("topol");
            if (many) { int most = Math.max(1, n); rounds = Math.min(rounds, most); if (u.button("−", bx, by, 15, 17)) rounds = Math.max(1, rounds - 1); u.mid("×" + rounds, bx + 15, by + 5, 22, INK); if (u.button("+", bx + 37, by, 15, 17)) rounds = Math.min(most, rounds + 1); bx += 56; }
            if (type.startsWith("mortar")) { if (u.button(kind == 0 ? L("Осколочная", "High expl.") : L("Дым", "Smoke"), bx, by, 62, 17)) kind = kind == 0 ? MortarEntity.SMOKE : 0; bx += 65; }
            if (!c.getBooleanOr("here", false) && !busy && many && mw > 300 && u.button(L("Отвязать", "Untie"), bx, by, 52, 17)) Os.send("untie", "id", chosen);
            int fw = 58, sx = X + mw - fw - 5; if (busy) { if (u.button(L("Отбой", "Cancel"), sx, by, fw, 17, st != Remote.FIRING || many, false)) Os.send("hold", "id", chosen); return; }
            if (u.button(free ? L("Закрыть", "Lock") : L("Предохр.", "Safety"), sx - 60, by, 57, 17, can || free, free)) { free = !free; freed = System.currentTimeMillis(); Os.sound(net.minecraft.sounds.SoundEvents.LEVER_CLICK, 0.6f); }
            boolean hot = free && can; u.soft(sx - 1, by - 1, fw + 2, 19, hot ? 0xFFFF9A84 : 0xFF3A2826); u.soft(sx, by, fw, 17, hot ? u.in(sx, by, fw, 17) ? 0xFFFF5A44 : 0xFFD83A2A : 0xFF4A2C28); u.mid(L("ПУСК", "FIRE"), sx, by + 5, fw, hot ? 0xFFFFFFFF : 0xFF8A6A64); u.spot("ПУСК", sx, by, fw, 17);
            if (hot && u.tapped(sx, by, fw, 17)) { Os.send("fire", "id", chosen, "x", target[0], "z", target[1], "n", many ? rounds : 1, "k", type.startsWith("mortar") ? kind : 0); free = false; Os.sound(com.monolith.f35b.MonolithF35B.SND_OS_OPEN, 0.7f); }
        }
    }
    private AppsStrike() { }
}
