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
    /** Ticked in the list: one press and all of them fire. */
    public static final java.util.LinkedHashSet<String> PICKED = new java.util.LinkedHashSet<>();
    public static final int MOST = com.monolith.f35b.os.Guns.MOST;
    /** What each of a group sends: 0 the whole pack, or so many. */
    private static final int[] EACH = {0, 1, 2, 4, 8, 16};
    private static int each; private static boolean spread;

    /** From the panel of a mortar. */
    public static void mortar(MortarEntity m) { beside = m.getId(); chosen = m.getStringUUID(); target = null; V.follow = true; Os.send("guns", "near", beside); OsScreen.aim(); }

    public static final class Strike extends App {
        private int tick;
        public Strike() { wide = 350; high = 226; Os.send("guns", "near", beside); }
        @Override public void tick() { if (++tick % 10 == 0) Os.send("guns", "near", beside); }
        private static String name(CompoundTag c) { return Os.vehicle(c.getStringOr("type", "")); }
        /** What tells it from the others when there is no room for the whole name. */
        private static String brief(Ui u, String s, int w) { if (u.font.width(s) <= w) return s; int a = s.indexOf('«'), b = s.indexOf('»'); return a >= 0 && b > a ? s.substring(a + 1, b) : s.substring(s.lastIndexOf(' ') + 1); }
        static int radius(String type) { return type.equals("topol") ? 40 : type.equals("iskander") ? 30 : type.startsWith("mortar") ? 12 : 16; }

        @Override
        public void frame(Ui u) {
            List<CompoundTag> l = Os.guns; var p = Minecraft.getInstance().player;
            if (l.isEmpty()) { u.icon("strike", u.x + u.w / 2 - 24, u.y + u.h / 2 - 58, 48); u.wrap(L("Возьми КПК в руку и нажми им на «Тополь» с «Орешником», «Искандер», «Смерч», «Град», HIMARS, САУ или миномёт: установка привяжется. Присядь, и привяжется вся батарея вокруг. Потом ткни здесь по карте и жми «Пуск», хоть с другого конца карты.", "Take the computer in your hand and use it on a Topol, Iskander, Smerch, Grad, HIMARS, a howitzer or a mortar: it is tied to you then. Sneak, and the whole battery around it is. After that touch the map here and press Fire, from anywhere."), u.x + 20, u.y + u.h / 2 - 2, u.w - 40, DIM); return; }
            CompoundTag c = null; for (CompoundTag q : l) if (q.getStringOr("id", "").equals(chosen)) c = q; if (c == null) { c = l.get(0); chosen = c.getStringOr("id", ""); }
            int side = Math.min(96, u.w * 3 / 10), X = u.x + side, foot = 50, mw = u.w - side, mh = u.h - foot; u.box(u.x, u.y, side, u.h, 0xFF101617);
            PICKED.removeIf(id -> l.stream().noneMatch(q -> q.getStringOr("id", "").equals(id))); boolean some = l.size() > 1; int hd = some ? 19 : 0;
            if (some) {
                u.box(u.x, u.y, side, hd, 0xFF161F21); u.text(PICKED.size() + "/" + MOST, u.x + 5, u.y + 6, PICKED.isEmpty() ? DIM : INK); u.spot("picked", u.x, u.y, 30, hd);
                if (u.button(PICKED.isEmpty() ? L("Все", "All") : L("Снять", "Clear"), u.x + side - 44, u.y + 2, 41, 15)) { if (!PICKED.isEmpty()) PICKED.clear(); else for (int way = 0; way < 2 && PICKED.isEmpty(); way++) for (CompoundTag q : l) if (PICKED.size() < MOST && here(q) && able(q) && (target == null || way == 1 || fits(q))) PICKED.add(q.getStringOr("id", "")); free = false; }
            }
            int o = u.roll("guns", u.x, u.y + hd, side, u.h - hd, l.size() * 30), y = u.y + hd - o;
            for (CompoundTag q : l) {
                String own = q.getStringOr("id", ""); boolean tick = PICKED.contains(own);
                if (some && u.tapped(u.x + side - 19, y, 17, 29)) { free = false; if (tick) PICKED.remove(own); else if (PICKED.size() < MOST) PICKED.add(own); else Os.note(L("Больше " + MOST + " за раз нельзя", "No more than " + MOST + " at once")); }
                boolean on = q == c; int st = q.getIntOr("st", 0); if (on) { u.box(u.x, y, side, 29, 0xFF2C2222); u.box(u.x, y, 2, 29, RED); } else if (u.in(u.x, y, side, 29)) u.box(u.x, y, side, 29, 0xFF182022);
                u.item(Os.icon(q.getStringOr("type", "")), u.x + 4, y + 6); u.text(brief(u, name(q), side - (some ? 42 : 26)), u.x + 23, y + 5, INK, side - (some ? 42 : 26)); float rel = q.getFloatOr("rel", 0);
                String s = q.getBooleanOr("call", false) ? L("вызываю…", "calling…") : !q.getBooleanOr("up", false) ? L("спит", "asleep") : q.getBooleanOr("jam", false) ? L("помехи", "jammed") : q.getBooleanOr("driver", false) ? L("водитель", "driver") : st == Remote.READY ? Math.round(q.getFloatOr("pr", 0) * 100) + "%" : st == Remote.FIRING ? L("огонь", "firing") : rel > 0 ? L("заряд ", "load ") + (int) Math.ceil(rel) + L(" с", " s") : L("готов ×", "ready ×") + q.getIntOr("n", 0);
                u.text(s, u.x + 23, y + 16, st > 0 ? AMBER : rel > 0 || q.getBooleanOr("jam", false) ? RED : GREEN, side - (some ? 42 : 26)); if (some) { int bx = u.x + side - 17, by = y + 9; u.soft(bx, by, 12, 12, tick ? RED : 0xFF39474A); u.soft(bx + 1, by + 1, 10, 10, tick ? 0xFFE8605A : 0xFF10181A); if (tick) { u.box(bx + 3, by + 6, 2, 3, 0xFFFFFFFF); u.box(bx + 5, by + 7, 1, 2, 0xFFFFFFFF); u.box(bx + 6, by + 5, 1, 3, 0xFFFFFFFF); u.box(bx + 7, by + 3, 2, 3, 0xFFFFFFFF); } u.spot("pick:" + own, bx, by, 12, 12); } u.spot("gun:" + q.getStringOr("type", ""), u.x, y, side, 29); if (u.tapped(u.x, y, side, 29)) { if (!on) { free = false; rounds = 1; V.follow = true; } chosen = q.getStringOr("id", ""); c = q; } y += 30;
            }
            u.rolled();
            String type = c.getStringOr("type", ""); boolean here = here(c); double gx = c.getIntOr("x", 0) + 0.5, gz = c.getIntOr("z", 0) + 0.5; int min = c.getIntOr("min", 0), max = c.getIntOr("max", 0), n = c.getIntOr("n", 1), st = c.getIntOr("st", 0);
            if (!here) { u.wrap(L("Установка в другом мире. Перейди туда, чтобы целиться.", "The launcher is in another world. Go there to aim."), X + 12, u.y + 20, mw - 24, DIM); return; }
            V.land(u, X, u.y, mw, mh, gx, gz); u.g.enableScissor(X, u.y, X + mw, u.y + mh); boolean tools = V.tools(u); if (max > 0) { V.ring(u, gx, gz, max, 0xFFE8605A); V.ring(u, gx, gz, min, 0xFFF0B04A); }
            for (CompoundTag m : Os.marks) if (here(m)) { int a = V.x(m), b = V.y(m), k = MARK[m.getIntOr("c", 0) & 7]; for (int i = 0; i < 4; i++) { u.box(a - i, b - 3 + i, i * 2 + 1, 1, k); u.box(a - 3 + i, b + 1 + i, 7 - i * 2, 1, k); } u.g.drawString(u.font, m.getStringOr("n", ""), a + 6, b - 4, k); if (u.tap && !tools && u.in(a - 7, b - 7, 14, 14)) { target = new int[]{m.getIntOr("x", 0), m.getIntOr("z", 0)}; u.tap = false; free = false; } }
            for (CompoundTag m : Os.men) if (here(m)) { Chart.arrow(u, V.x(m), V.y(m), m.getFloatOr("r", 0), 0xFF5AD0F4); u.g.drawString(u.font, m.getStringOr("n", ""), V.x(m) + 7, V.y(m) - 4, 0xFFBFEFFF); }
            Chart.arrow(u, V.x(p.getX()), V.y(p.getZ()), p.getYRot(), Os.accent()); int ax = V.x(gx), ay = V.y(gz); u.soft(ax - 7, ay - 7, 14, 14, 0xD0301C1C); u.frame(ax - 7, ay - 7, 14, 14, RED); u.g.pose().pushMatrix(); u.g.pose().translate(ax - 6, ay - 6); u.g.pose().scale(0.75f, 0.75f); u.item(Os.icon(type), 0, 0); u.g.pose().popMatrix();
            boolean group = PICKED.size() > 1; if (group) for (CompoundTag q : l) if (q != c && here(q) && PICKED.contains(q.getStringOr("id", ""))) { int a = V.x(q.getIntOr("x", 0) + 0.5), b = V.y(q.getIntOr("z", 0) + 0.5); if (target != null) V.dots(u, a, b, V.x(target[0] + 0.5), V.y(target[1] + 0.5), fade(fits(q) ? RED : 0xFF8A8A8A, 90), 6); u.box(a - 2, b - 2, 5, 5, 0xFF301C1C); u.box(a - 1, b - 1, 3, 3, fits(q) || target == null ? RED : 0xFF8A8A8A); }
            double d = target == null ? 0 : Math.hypot(target[0] + 0.5 - gx, target[1] + 0.5 - gz); boolean reach = target != null && d >= min && d <= max;
            if (target != null) { int a = V.x(target[0] + 0.5), b = V.y(target[1] + 0.5), k = reach ? RED : 0xFF8A8A8A; V.dots(u, ax, ay, a, b, fade(k, 150), 6); V.ring(u, target[0] + 0.5, target[1] + 0.5, radius(type), k); for (int i = 3; i < 9; i++) { u.box(a - i, b, 1, 1, k); u.box(a + i, b, 1, 1, k); u.box(a, b - i, 1, 1, k); u.box(a, b + i, 1, 1, k); } }
            for (Os.Shot s : Os.SHOTS) if (s.dim().equals(dim())) { int a = V.x(s.x() + 0.5), b = V.y(s.z() + 0.5); long left = s.at() - System.currentTimeMillis(); int r = 4 + (int) (System.currentTimeMillis() / 60 % 10); u.frame(a - r, b - r, r * 2 + 1, r * 2 + 1, AMBER); u.g.drawString(u.font, left > 0 ? left / 1000 + 1 + L(" с", " s") : L("удар", "impact"), a + 8, b - 4, AMBER); }
            u.g.disableScissor(); V.knobs(u);
            if (st == 0 && u.tapped(X, u.y, mw, mh)) { target = new int[]{V.wx(u.mx), V.wz(u.my)}; free = false; } u.spot("strikemap", X, u.y, mw, mh);
            // the panel
            int fy = u.y + mh; u.box(X, fy, mw, foot, 0xFF1A1616); u.box(X, fy, mw, 1, 0xFF4A2C2A); if (free && System.currentTimeMillis() - freed > 15_000) free = false;
            if (group) { salvo(u, l, X, fy, mw, p); return; }
            boolean busy = st > 0 || c.getBooleanOr("call", false), can = reach && !busy && !c.getBooleanOr("driver", false) && !c.getBooleanOr("jam", false) && (!c.getBooleanOr("up", false) || c.getFloatOr("rel", 0) <= 0 && n > 0);
            String near = null; if (target != null) { double r = radius(type) * 1.4; if (Math.hypot(p.getX() - target[0], p.getZ() - target[1]) < r) near = L("Ты сам в зоне удара!", "You are in the danger zone yourself!"); for (CompoundTag m : Os.men) if (here(m) && Math.hypot(m.getIntOr("x", 0) - target[0], m.getIntOr("z", 0) - target[1]) < r) near = L("Рядом свой: ", "A friend is there: ") + m.getStringOr("n", ""); }
            if (target == null) u.text(L("Ткни по карте, куда стрелять", "Touch the map where to fire"), X + 5, fy + 5, DIM, mw - 8);
            else { float t = c.getFloatOr("t0", 0) + (c.getFloatOr("t1", 0) - c.getFloatOr("t0", 0)) * (float) d / 1000; u.text(target[0] + " / " + target[1], X + 5, fy + 5, INK); u.end(!reach ? d < min ? L("слишком близко", "too close") : L("не достанет", "out of reach") : dist(d) + L(" · лететь ", " · flies ") + Math.round(t) + L(" с", " s"), X + mw - 5, fy + 5, reach ? DIM : RED); }
            if (near != null) u.text("! " + near, X + 5, fy + 16, RED, mw - 10); else if (busy) u.text(c.getBooleanOr("call", false) ? L("Вызываю установку…", "Calling the launcher…") : st == Remote.READY ? L("Готовится к пуску", "Getting ready") : L("Пуск!", "Away!"), X + 5, fy + 16, AMBER); else if (free) u.text(L("Предохранитель снят", "The safety is off"), X + 5, fy + 16, RED);
            if (busy) { float pr = st == Remote.FIRING ? 1 : c.getFloatOr("pr", 0); u.box(X + mw - 104, fy + 18, 98, 4, 0xFF33201E); u.box(X + mw - 104, fy + 18, (int) (98 * pr), 4, AMBER); }
            int by = fy + 29, bx = X + 4; boolean many = !type.equals("topol");
            if (many) { int by1 = Math.max(1, c.getIntOr("v", 1)), most = Math.max(1, (n + by1 - 1) / by1); rounds = Math.min(rounds, most); if (u.button("−", bx, by, 15, 17)) rounds = Math.max(1, rounds - 1); u.mid("×" + rounds, bx + 15, by + 5, 22, INK); if (u.button("+", bx + 37, by, 15, 17)) rounds = Math.min(most, rounds + 1); bx += 56; }
            if (type.startsWith("mortar")) { if (u.button(kind == 0 ? L("Осколки", "High expl.") : L("Дым", "Smoke"), bx, by, 62, 17)) kind = kind == 0 ? MortarEntity.SMOKE : 0; bx += 65; }
            if (!c.getBooleanOr("here", false) && !busy && many && mw > 300 && u.button(L("Отвязать", "Untie"), bx, by, 52, 17)) Os.send("untie", "id", chosen);
            int fw = 58, sx = X + mw - fw - 5; if (busy) { if (u.button(L("Отбой", "Cancel"), sx, by, fw, 17, st != Remote.FIRING || many, false)) Os.send("hold", "id", chosen); return; }
            if (u.button(free ? L("Закрыть", "Lock") : L("Предохр.", "Safety"), sx - 60, by, 57, 17, can || free, free)) { free = !free; freed = System.currentTimeMillis(); Os.sound(net.minecraft.sounds.SoundEvents.LEVER_CLICK, 0.6f); }
            boolean hot = free && can; u.soft(sx - 1, by - 1, fw + 2, 19, hot ? 0xFFFF9A84 : 0xFF3A2826); u.soft(sx, by, fw, 17, hot ? u.in(sx, by, fw, 17) ? 0xFFFF5A44 : 0xFFD83A2A : 0xFF4A2C28); u.mid(L("ПУСК", "FIRE"), sx, by + 5, fw, hot ? 0xFFFFFFFF : 0xFF8A6A64); u.spot("ПУСК", sx, by, fw, 17);
            if (hot && u.tapped(sx, by, fw, 17)) { Os.send("fire", "id", chosen, "x", target[0], "z", target[1], "n", many ? rounds : 1, "k", type.startsWith("mortar") ? kind : 0); free = false; Os.sound(com.monolith.f35b.MonolithF35B.SND_OS_OPEN, 0.7f); }
        }
    }
    /** Nothing keeps it from an order just now, whatever the target. */
    private static boolean able(CompoundTag q) { return q.getIntOr("st", 0) == 0 && !q.getBooleanOr("call", false) && !q.getBooleanOr("driver", false) && !q.getBooleanOr("jam", false) && (!q.getBooleanOr("up", false) || q.getFloatOr("rel", 0) <= 0 && q.getIntOr("n", 1) > 0); }
    /** And it reaches the place on the map. */
    private static boolean fits(CompoundTag q) { if (target == null || !here(q) || !able(q)) return false; double d = Math.hypot(target[0] + 0.5 - q.getIntOr("x", 0) - 0.5, target[1] + 0.5 - q.getIntOr("z", 0) - 0.5); return d >= q.getIntOr("min", 0) && d <= q.getIntOr("max", 0); }

    /** The panel below the map when several are ticked: one button for all. */
    private static void salvo(Ui u, List<CompoundTag> l, int X, int fy, int mw, net.minecraft.world.entity.player.Player p) {
        int ready = 0, busy = 0, sum = 0, much = EACH[each]; float pr = 0; double wide = 16;
        for (CompoundTag q : l) {
            if (!PICKED.contains(q.getStringOr("id", ""))) continue;
            int st = q.getIntOr("st", 0), n = Math.max(1, q.getIntOr("n", 1)); if (st > 0 || q.getBooleanOr("call", false)) { busy++; pr += st == Remote.FIRING ? 1 : q.getFloatOr("pr", 0); }
            if (fits(q)) { ready++; sum += much == 0 ? Math.max(1, q.getIntOr("p", n)) : Math.min(n, much * Math.max(1, q.getIntOr("v", 1))); wide = Math.max(wide, Strike.radius(q.getStringOr("type", ""))); }
        }
        if (spread) wide += com.monolith.f35b.os.Guns.STEP * Math.sqrt(Math.max(0, ready - 1));
        if (target == null) u.text(L("Отмечено " + PICKED.size() + ". Ткни по карте, куда стрелять", PICKED.size() + " ticked. Touch the map where to fire"), X + 5, fy + 5, DIM, mw - 8);
        else { u.text(target[0] + " / " + target[1], X + 5, fy + 5, INK); u.end(L("достанут " + ready + " из " + PICKED.size() + " · ракет " + sum, ready + " of " + PICKED.size() + " reach · " + sum + " rounds"), X + mw - 5, fy + 5, ready > 0 ? DIM : RED); }
        String near = null; if (target != null) { double r = wide * 1.4; if (Math.hypot(p.getX() - target[0], p.getZ() - target[1]) < r) near = L("Ты сам в зоне удара!", "You are in the danger zone yourself!"); for (CompoundTag m : Os.men) if (here(m) && Math.hypot(m.getIntOr("x", 0) - target[0], m.getIntOr("z", 0) - target[1]) < r) near = L("Рядом свой: ", "A friend is there: ") + m.getStringOr("n", ""); }
        if (near != null) u.text("! " + near, X + 5, fy + 16, RED, mw - 10); else if (busy > 0) { u.text(L("Работают: " + busy, busy + " at work"), X + 5, fy + 16, AMBER); u.box(X + mw - 104, fy + 18, 98, 4, 0xFF33201E); u.box(X + mw - 104, fy + 18, (int) (98 * Math.min(1, pr / busy)), 4, AMBER); } else if (free) u.text(L("Предохранитель снят", "The safety is off"), X + 5, fy + 16, RED);
        int by = fy + 29, bx = X + 4, fw = 58, sx = X + mw - fw - 5;
        if (u.button(much == 0 ? L("Пакет", "Pack") : L("По ", "Each ") + much, bx, by, 60, 17)) { each = (each + 1) % EACH.length; free = false; } u.spot("each", bx, by, 60, 17); bx += 63;
        if (u.button(spread ? L("Площадь", "Spread") : L("В точку", "One spot"), bx, by, 60, 17)) { spread = !spread; free = false; } u.spot("spread", bx, by, 60, 17);
        if (busy > 0 && ready == 0) { if (u.button(L("Отбой", "Cancel"), sx, by, fw, 17, true, false)) Os.send("holdall", ids()); return; }
        boolean can = ready > 0;
        if (u.button(free ? L("Закрыть", "Lock") : L("Предохр.", "Safety"), sx - 60, by, 57, 17, can || free, free)) { free = !free; freed = System.currentTimeMillis(); Os.sound(net.minecraft.sounds.SoundEvents.LEVER_CLICK, 0.6f); }
        boolean hot = free && can; u.soft(sx - 1, by - 1, fw + 2, 19, hot ? 0xFFFF9A84 : 0xFF3A2826); u.soft(sx, by, fw, 17, hot ? u.in(sx, by, fw, 17) ? 0xFFFF5A44 : 0xFFD83A2A : 0xFF4A2C28); u.mid(L("ПУСК", "FIRE") + (ready > 0 ? " ×" + ready : ""), sx, by + 5, fw, hot ? 0xFFFFFFFF : 0xFF8A6A64); u.spot("ПУСК", sx, by, fw, 17);
        if (hot && u.tapped(sx, by, fw, 17)) { CompoundTag t = ids(); t.putInt("x", target[0]); t.putInt("z", target[1]); t.putInt("n", much == 0 ? Remote.PACK : much); t.putBoolean("area", spread); Os.send("volley", t); free = false; Os.sound(com.monolith.f35b.MonolithF35B.SND_OS_OPEN, 0.7f); }
    }
    private static CompoundTag ids() { CompoundTag t = new CompoundTag(); net.minecraft.nbt.ListTag g = new net.minecraft.nbt.ListTag(); for (String s : PICKED) g.add(net.minecraft.nbt.StringTag.valueOf(s)); t.put("ids", g); return t; }
    private AppsStrike() { }
}
