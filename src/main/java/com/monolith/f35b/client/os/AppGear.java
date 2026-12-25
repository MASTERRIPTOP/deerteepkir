package com.monolith.f35b.client.os;

import com.monolith.f35b.suit.Exo;
import com.monolith.f35b.suit.ExoItem;
import com.monolith.f35b.suit.Exos;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The bench of the armourer: the frame, its battery, modules, the magazine of the automatic injector. Everything lies in the own pockets. */
public final class AppGear extends App {
    private float turn = -30; private int drag = -1; private static int tab;
    public AppGear() { wide = 372; high = 220; }
    private static String name(ItemStack s) { return s.getHoverName().getString(); }
    private static int count(net.minecraft.world.item.Item i) { int n = 0; var v = Minecraft.getInstance().player.getInventory(); for (int k = 0; k < v.getContainerSize(); k++) if (v.getItem(k).is(i)) n += v.getItem(k).getCount(); return n; }
    private static int find(net.minecraft.world.item.Item i) { var v = Minecraft.getInstance().player.getInventory(); for (int k = 0; k < 36; k++) if (v.getItem(k).is(i)) return k; return -1; }

    @Override
    public void frame(Ui u) {
        var me = Minecraft.getInstance().player; ItemStack c = Exo.chest(me); Exo x = Exo.of(c); Exo.Frame f = x.body(); int X = u.x + 4, Y = u.y + 3, W = u.w - 8, H = u.h - 6, side = Math.min(112, W / 3);
        u.soft(X, Y, side, H, 0xFF161F22); if (u.press && u.in(X, Y, side, H)) drag = u.mx; if (!u.held) drag = -1; if (drag >= 0) { turn += (u.mx - drag) * 2.2f; drag = u.mx; } AppStyle.doll(u.g, X + 2, Y + 2, X + side - 2, Y + H - 28, (H - 32) * 0.40f, turn, me);
        if (f != null) { float k = x.charge() / (float) Exo.FULL; u.text(L("Заряд ", "Charge ") + x.charge() / 100 + "%", X + 5, Y + H - 24, k < .2f ? RED : INK); u.soft(X + 5, Y + H - 13, side - 10, 7, 0xFF0B1011); u.box(X + 6, Y + H - 12, (int) ((side - 12) * k), 5, k < .2f ? RED : k < .45f ? AMBER : GREEN); } else u.mid(c.isEmpty() ? L("брони нет", "no armour") : u.cut(name(c), side - 8), X, Y + H - 16, side, DIM);
        int a = X + side + 6, w = W - side - 6; tab = u.tabs(new String[]{L("Экзоскелет", "Exoskeleton"), L("Модули", "Modules"), L("Инъекторы", "Injectors")}, tab, a, Y, w + 1, 15); int y = Y + 20, h = H - 20; if (tab == 0) frames(u, x, f, a, y, w, h); else if (tab == 1) mods(u, c, x, a, y, w, h); else shots(u, x, a, y, w, h);
    }
    private void frames(Ui u, Exo x, Exo.Frame f, int X, int y, int W, int H) {
        if (f != null) { ItemStack s = new ItemStack(f.item); u.soft(X, y, W, 60, mix(CARD, 0xFF000000 | f.colour, 0.12f)); u.item(s, X + 6, y + 8); u.text(name(s), X + 28, y + 6, INK, W - 34); u.wrap(what(f), X + 28, y + 18, W - 34, DIM);
            boolean cell = count(Exos.CELL) > 0; if (u.button(L("Зарядить", "Recharge") + (cell ? " ×" + count(Exos.CELL) : ""), X + 6, y + 41, W / 2 - 9, 15, cell && x.charge() < Exo.FULL - 500, true)) Os.send("x.put", "i", find(Exos.CELL)); if (u.button(L("Снять", "Take it off"), X + W / 2 + 3, y + 41, W / 2 - 9, 15)) Os.send("x.off"); y += 65; u.wrap(L("Снятый экзоскелет складывается и встаёт перед тобой. В технике он заряжается сам.", "Taken off, it folds up and stands before you. In a vehicle it recharges by itself."), X + 2, y, W - 4, DIM); return; }
        u.text(L("Надень поверх любой брони или без неё:", "Goes over any armour, or without any:"), X + 2, y, DIM, W - 4); y += 12; int o = u.roll("frames", X, y, W, H - 12, Exo.Frame.values().length * 37), at = y - o;
        for (Exo.Frame k : Exo.Frame.values()) { ItemStack s = new ItemStack(k.item); int have = find(k.item); u.soft(X, at, W - 4, 34, CARD); u.item(s, X + 6, at + 9); u.text(name(s), X + 28, at + 5, have >= 0 ? INK : DIM, W - 100); u.g.enableScissor(X + 28, at + 15, X + W - 72, at + 33); u.wrap(what(k), X + 28, at + 15, W - 102, 0xFF7C8B86); u.g.disableScissor(); if (u.button(have >= 0 ? L("Надеть", "Put on") : L("нет", "none"), X + W - 68, at + 9, 60, 16, have >= 0, true)) Os.send("x.put", "i", have); at += 37; } u.rolled();
    }
    private static String what(Exo.Frame f) { return switch (f) { case SCOUT -> L("быстрый: скорость +22%, прыжок на два блока", "fast: speed +22%, jumps two blocks"); case ASSAULT -> L("удар +4, броня +4, 3 модуля", "blow +4, armour +4, 3 modules"); case HEAVY -> L("броня +8, удар +8, не сбить с ног, 4 модуля", "armour +8, blow +8, cannot be thrown, 4 modules"); default -> L("копает быстрее на 50%, дальше достаёт, 4 модуля", "digs 50% faster, reaches further, 4 modules"); }; }
    private void mods(Ui u, ItemStack c, Exo x, int X, int y, int W, int H) {
        if (!Exo.takes(c)) { u.wrap(L("Надень нагрудник или экзоскелет. В любую броню входит один модуль, в экзоскелет два, три или четыре.", "Put on a chest piece or an exoskeleton. Any armour takes one module, a frame two, three or four."), X + 4, y + 20, W - 8, DIM); return; } var l = x.fitted();
        u.text(L("Мест занято: ", "Places taken: ") + l.size() + L(" из ", " of ") + x.places(), X + 2, y, l.size() >= x.places() ? AMBER : DIM); y += 12; int o = u.roll("mods", X, y, W, H - 12, Exo.Mod.values().length * 31), at = y - o;
        for (Exo.Mod m : Exo.Mod.values()) { boolean on = x.has(m); int have = find(m.item); boolean can = have >= 0 && l.size() < x.places() && (!m.power || x.body() != null); ItemStack s = new ItemStack(m.item); u.soft(X, at, W - 4, 28, on ? mix(CARD, GREEN, 0.18f) : CARD); u.item(s, X + 5, at + 6); u.text(name(s), X + 26, at + 4, on ? GREEN : have >= 0 ? INK : DIM, W - 98); u.text(what(m), X + 26, at + 15, 0xFF7C8B86, W - 98); if (u.button(on ? L("Снять", "Take out") : have < 0 ? L("нет", "none") : m.power && x.body() == null ? L("нужен экзо", "needs a frame") : L("Вставить", "Fit"), X + W - 68, at + 6, 60, 16, on || can, !on && can)) { if (on) Os.send("x.take", "m", m.key); else Os.send("x.put", "i", have); } at += 31; } u.rolled();
    }
    private static String what(Exo.Mod m) { return switch (m) { case AUTO -> L("колет сам, 6 зарядов", "injects by itself, 6 charges"); case FILTER -> L("яд, слепота, вода не страшны", "no poison, blindness or drowning"); case THERMAL -> L("не видно в тепловизор", "invisible to heat sights"); case SHIELD -> L("держит 16 урона и заряжается", "holds 16 damage and recharges"); case JUMP -> L("второй прыжок в воздухе", "a second jump in the air"); case MAGNET -> L("тянет вещи с 7 метров", "pulls things from 7 metres"); case MEDIC -> L("лечит своих рядом", "heals friends nearby"); case REPAIR -> L("чинит технику рядом", "mends vehicles nearby"); default -> L("заряда хватает вдвое дольше", "the charge lasts twice as long"); }; }
    private void shots(Ui u, Exo x, int X, int y, int W, int H) {
        boolean auto = x.has(Exo.Mod.AUTO); var z = x.magazine(); int k = Math.min(30, (W - 4) / Exo.ROOM);
        if (auto) { for (int i = 0; i < Exo.ROOM; i++) { Exo.Shot s = i < z.size() ? Exo.shot(z.get(i)) : null; int a = X + i * k; u.soft(a, y, k - 3, 26, s == null ? 0xFF12191B : mix(CARD2, 0xFF000000 | s.colour, 0.30f)); if (s != null) { u.item(new ItemStack(s.item), a + (k - 19) / 2, y + 5); u.spot("shot" + i, a, y, k - 3, 26); if (u.tapped(a, y, k - 3, 26)) Os.send("x.draw", "i", i); } } y += 29; H -= 29; int half = W / 2; int v = x.set(), was = v; String[] t = {L("мало здоровья", "low health"), L("яд", "poison"), L("огонь", "fire"), L("вода", "water")}; for (int i = 0; i < 4; i++) { boolean on = u.check(t[i], (v & 1 << i) != 0, X + i % 2 * half, y + i / 2 * 13); v = on ? v | 1 << i : v & ~(1 << i); } if (v != was) Os.send("x.set", "v", v); y += 28; H -= 28; }
        else { u.wrap(L("Инъектор бери в руку и держи нажатие, или нажми на товарища. С модулем «Автоинъектор» броня колет сама, когда нужно.", "Hold an injector in the hand and keep pressing, or use it on a comrade. With the automatic injector the armour does it by itself."), X + 2, y, W - 4, DIM); y += 34; H -= 34; }
        List<Exo.Shot> l = new ArrayList<>(List.of(Exo.Shot.values())); int o = u.roll("shots", X, y, W, H, l.size() * 24), at = y - o;
        for (Exo.Shot s : l) { int n = count(s.item), have = find(s.item); ItemStack q = new ItemStack(s.item); u.soft(X, at, W - 4, 21, CARD); u.item(q, X + 4, at + 2); u.text(name(q) + (n > 0 ? " ×" + n : ""), X + 24, at + 2, n > 0 ? INK : DIM, W - 96); u.text(what(s), X + 24, at + 11, 0xFF7C8B86, W - 96); if (auto && u.button(L("Зарядить", "Load"), X + W - 68, at + 3, 60, 15, have >= 0 && z.size() < Exo.ROOM, true)) Os.send("x.put", "i", have); at += 24; } u.rolled();
    }
    private static String what(Exo.Shot s) { return switch (s) { case HEAL -> L("лечит сразу и ещё 8 с", "heals at once and for 8 s"); case ADREN -> L("скорость и сила 20 с", "speed and strength, 20 s"); case GUARD -> L("6 запасных сердец", "6 spare hearts"); case CURE -> L("снимает всё плохое, 40 с", "takes all ills away, 40 s"); case FIRE -> L("огонь не страшен 90 с", "no fire hurts, 90 s"); case NIGHT -> L("видно ночью 4 мин", "night sight, 4 min"); case LUNGS -> L("дышишь под водой 3 мин", "breathing under water, 3 min"); default -> L("прыжок и мягкое падение", "high jumps, soft landings"); }; }
}
