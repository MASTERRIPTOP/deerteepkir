package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.FireMapScreen;
import com.monolith.f35b.space.Orbit;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;

import static com.monolith.f35b.client.os.AppsNet.*;
import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The satellites: whose they are, how long they live, and what one's own can do. */
public final class AppSpace extends App {
    static final MapView V = new MapView("os_space");
    public static CompoundTag told = new CompoundTag(), shot = new CompoundTag(); private static long toldAt, shotAt;
    public static String chosen = ""; public static int[] target; private static boolean free; private static long freed;
    private static final int[] SIDE = {0xFFE8E8E8, 0xFF5AF08A, 0xFFFF5A44};
    private int tick;
    public AppSpace() { wide = 370; high = 220; Os.send("orbit.list"); }
    @Override public void tick() { if (++tick % 20 == 0) Os.send("orbit.list"); }

    static void told(CompoundTag t) { told = t; toldAt = System.currentTimeMillis(); }
    /** A photograph: the land goes onto every map of this computer, who is there is shown for a minute. */
    static void shot(CompoundTag t) {
        shot = t; shotAt = System.currentTimeMillis(); ListTag l = t.getListOrEmpty("land"); for (int i = 0; i < l.size(); i++) { CompoundTag c = l.getCompoundOrEmpty(i); int[] v = c.getIntArray("c").orElse(new int[0]); if (v.length == 256 && !FireMapScreen.blank(v)) FireMapScreen.seen().put((long) c.getIntOr("x", 0) << 32 | c.getIntOr("z", 0) & 0xFFFFFFFFL, v); }
        V.look(t.getIntOr("x", 0), t.getIntOr("z", 0)); Os.sound(net.minecraft.sounds.SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 0.7f);
    }
    private static ItemStack icon(String k) { return new ItemStack(k.equals("eye") ? MonolithF35B.SAT_EYE : k.equals("link") ? MonolithF35B.SAT_LINK : MonolithF35B.SAT_ROD); }
    private static String name(CompoundTag c) { String k = c.getStringOr("k", ""); return (k.equals("eye") ? L("«Око»", "Eye") : k.equals("link") ? L("«Связь»", "Link") : L("«Молот»", "Hammer")) + "-" + c.getIntOr("no", 0); }
    private static int wait(CompoundTag c) { return (int) Math.max(0, c.getIntOr("wait", 0) - (System.currentTimeMillis() - toldAt) / 1000); }

    @Override
    public void frame(Ui u) {
        var p = Minecraft.getInstance().player; ListTag l = told.getListOrEmpty("sats"); int side = Math.min(112, u.w * 3 / 10), X = u.x + side, foot = 50, mw = u.w - side, mh = u.h - foot; if (free && System.currentTimeMillis() - freed > 15_000) free = false;
        u.box(u.x, u.y, side, u.h, 0xFF0D1118); CompoundTag c = null; for (int i = 0; i < l.size(); i++) if (l.getCompoundOrEmpty(i).getStringOr("id", "").equals(chosen)) c = l.getCompoundOrEmpty(i); if (c == null && !l.isEmpty()) { c = l.getCompoundOrEmpty(0); chosen = c.getStringOr("id", ""); }
        int o = u.roll("sats", u.x, u.y, side, u.h, l.size() * 32), y = u.y - o;
        for (int i = 0; i < l.size(); i++, y += 32) {
            CompoundTag q = l.getCompoundOrEmpty(i); boolean on = q == c, mine = q.getBooleanOr("mine", false); String id = q.getStringOr("id", ""); if (on) { u.box(u.x, y, side, 31, 0xFF1C2638); u.box(u.x, y, 2, 31, mine ? GREEN : RED); } else if (u.in(u.x, y, side, 31)) u.box(u.x, y, side, 31, 0xFF151D2A);
            u.item(icon(q.getStringOr("k", "")), u.x + 4, y + 7); u.text(name(q), u.x + 24, y + 3, INK, side - 26); u.text(q.getStringOr("who", "?"), u.x + 24, y + 12, mine ? GREEN : RED, side - 26); int h = q.getIntOr("h", 0); u.text(q.getBooleanOr("hunted", false) ? L("ракета в пути", "hunted") : (h >= 48 ? h / 24 + L(" дн", " d") : h + L(" ч", " h")) + (q.getStringOr("k", "").equals("rod") ? L(" · стрел ", " · rods ") + q.getIntOr("rods", 0) : ""), u.x + 24, y + 21, DIM, side - 26);
            u.spot("sat:" + i, u.x, y, side, 31); if (u.tapped(u.x, y, side, 31)) { chosen = id; free = false; }
        }
        u.rolled(); if (l.isEmpty()) u.wrap(L("На орбите пусто. Поставь стартовый стол на ровной площадке 19 на 19, собери ракету из секций, залей 16 канистр керосина и дай старт", "Nothing is in orbit. Set a launch pad up on flat ground 19 by 19, put the rocket together out of its sections, fill in 16 cans of kerosene and launch it"), u.x + 6, u.y + 8, side - 12, DIM);
        V.land(u, X, u.y, mw, mh, p.getX(), p.getZ()); u.g.enableScissor(X, u.y, X + mw, u.y + mh); boolean tools = V.tools(u);
        for (CompoundTag m : Os.men) if (here(m)) { Chart.arrow(u, V.x(m), V.y(m), m.getFloatOr("r", 0), 0xFF5AD0F4); u.g.drawString(u.font, m.getStringOr("n", ""), V.x(m) + 7, V.y(m) - 4, 0xFFBFEFFF); }
        long age = System.currentTimeMillis() - shotAt; ListTag who = shot.getListOrEmpty("who");
        if (age < 60_000) {
            int r = Orbit.SHOT * 16, sx = shot.getIntOr("x", 0) >> 4 << 4, sz = shot.getIntOr("z", 0) >> 4 << 4, a = V.x(sx - r), b = V.y(sz - r), a1 = V.x(sx + r), b1 = V.y(sz + r); u.frame(a, b, a1 - a, b1 - b, 0xB0A8D8FF);
            for (int i = 0; i < who.size(); i++) { CompoundTag m = who.getCompoundOrEmpty(i); int q = V.x(m), w = V.y(m), k = SIDE[Math.floorMod(m.getIntOr("s", 0), 3)], g = m.getIntOr("g", 0), s = g == 1 || g == 0 ? 1 : 2; u.box(q - s - 1, w - s - 1, s * 2 + 3, s * 2 + 3, 0xC0101418); u.box(q - s, w - s, s * 2 + 1, s * 2 + 1, k); if (g == 3) { u.box(q - 4, w, 9, 1, k); } if (V.zoom <= 2 && g > 1) u.text(Os.vehicle(m.getStringOr("t", "")), q + 6, w - 4, k); else if (m.contains("n")) u.text(m.getStringOr("n", ""), q + 5, w - 4, k); }
        }
        if (target != null) { int a = V.x(target[0] + 0.5), b = V.y(target[1] + 0.5), k = c != null && c.getStringOr("k", "").equals("rod") ? RED : 0xFFA8D8FF; if (c != null && c.getStringOr("k", "").equals("rod")) V.ring(u, target[0] + 0.5, target[1] + 0.5, 42, k); else { int s = (int) (Orbit.SHOT * 16 / V.s); u.frame(a - s, b - s, s * 2, s * 2, fade(k, 120)); } for (int i = 3; i < 9; i++) { u.box(a - i, b, 1, 1, k); u.box(a + i, b, 1, 1, k); u.box(a, b - i, 1, 1, k); u.box(a, b + i, 1, 1, k); } }
        Chart.arrow(u, V.x(p.getX()), V.y(p.getZ()), p.getYRot(), Os.accent()); u.g.disableScissor(); V.knobs(u); u.spot("spacemap", X, u.y, mw, mh); if (!tools && u.tapped(X, u.y, mw, mh)) { target = new int[]{V.wx(u.mx), V.wz(u.my)}; free = false; }
        // the panel
        int fy = u.y + mh; u.box(X, fy, mw, foot, 0xFF111722); u.box(X, fy, mw, 1, 0xFF2A3A58); if (c == null) { u.text(L("Спутников нет", "No satellites"), X + 5, fy + 5, DIM); return; }
        String k = c.getStringOr("k", ""), id = c.getStringOr("id", ""); boolean mine = c.getBooleanOr("mine", false); int by = fy + 29, wait = wait(c), fw = 72, sx = X + mw - fw - 5; String at = target == null ? "" : target[0] + " / " + target[1];
        if (!mine) { boolean near = told.getBooleanOr("s500", false), hunted = c.getBooleanOr("hunted", false); u.text(L("Чужой спутник, страна: ", "A stranger's satellite: ") + c.getStringOr("who", "?"), X + 5, fy + 5, INK, mw - 10); u.text(hunted ? L("Ракета в пути", "The missile is on its way") : near ? L("С-500 рядом и готова", "An S-500 is near and ready") : L("Подними С-500 рядом с собой, чтобы сбить", "Raise an S-500 beside you to shoot it down"), X + 5, fy + 16, near ? GREEN : DIM, mw - 10); if (u.button(L("Сбить", "Shoot"), sx, by, fw, 17, near && !hunted, false)) Os.send("orbit.kill", "id", id); u.spot("space:kill", sx, by, fw, 17); return; }
        if (k.equals("link")) { u.text(L("Дроны и установки твоей страны не глушатся", "Drones and launchers of your country cannot be jammed"), X + 5, fy + 5, GREEN, mw - 10); u.text(L("Работает сам, пока спутник на орбите", "It works by itself while the satellite is up"), X + 5, fy + 16, DIM, mw - 10); return; }
        u.text(target == null ? k.equals("eye") ? L("Ткни по карте, что снять", "Touch the map to choose the place") : L("Ткни по карте, куда ударить", "Touch the map where to strike") : at, X + 5, fy + 5, target == null ? DIM : INK, mw - 10);
        if (k.equals("eye")) { u.text(wait > 0 ? L("Снимок через ", "A picture in ") + wait + L(" с", " s") : age < 60_000 ? L("На снимке: ", "In the picture: ") + who.size() : L("Снимок 192 на 192 блока и все, кто там есть", "192 by 192 blocks and everybody there"), X + 5, fy + 16, wait > 0 ? AMBER : DIM, mw - 10); if (u.button(L("Снимок", "Picture"), sx, by, fw, 17, target != null && wait <= 0, false)) Os.send("orbit.look", "id", id, "x", target[0], "z", target[1]); u.spot("space:look", sx, by, fw, 17); return; }
        int rods = c.getIntOr("rods", 0); boolean near = target != null && Math.hypot(p.getX() - target[0], p.getZ() - target[1]) < 55, ready = target != null && wait <= 0 && rods > 0;
        u.text(near ? L("! Ты сам в зоне удара!", "! You are in the danger zone yourself!") : rods <= 0 ? L("Стрелы кончились", "No rods left") : wait > 0 ? L("Над целью через ", "Over the target in ") + (wait / 60 + 1) + L(" мин", " min") : free ? L("Предохранитель снят", "The safety is off") : L("Стрел: ", "Rods: ") + rods, X + 5, fy + 16, near || free ? RED : wait > 0 ? AMBER : DIM, mw - 10);
        if (u.button(free ? L("Закрыть", "Lock") : L("Предохр.", "Safety"), sx - 62, by, 59, 17, ready || free, free)) { free = !free; freed = System.currentTimeMillis(); Os.sound(net.minecraft.sounds.SoundEvents.LEVER_CLICK, 0.6f); } u.spot("space:safety", sx - 62, by, 59, 17);
        boolean hot = free && ready; u.soft(sx - 1, by - 1, fw + 2, 19, hot ? 0xFFFF9A84 : 0xFF3A2826); u.soft(sx, by, fw, 17, hot ? u.in(sx, by, fw, 17) ? 0xFFFF5A44 : 0xFFD83A2A : 0xFF4A2C28); u.mid(L("УДАР", "STRIKE"), sx, by + 5, fw, hot ? 0xFFFFFFFF : 0xFF8A6A64); u.spot("space:fire", sx, by, fw, 17);
        if (hot && u.tapped(sx, by, fw, 17)) { Os.send("orbit.rod", "id", id, "x", target[0], "z", target[1]); free = false; Os.sound(MonolithF35B.SND_OS_OPEN, 0.7f); }
    }
}
