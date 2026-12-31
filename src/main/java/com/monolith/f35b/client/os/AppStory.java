package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.war.Story;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** «Тень Монолита»: the chapters one after another, what is to be done now and what one gets for it. */
public final class AppStory extends App {
    public static CompoundTag told = new CompoundTag(); private static int pick = -1; private int tick;
    public AppStory() { wide = 372; high = 226; Os.send("story.list"); pick = -1; }
    @Override public void tick() { if (++tick % 20 == 0) Os.send("story.list"); }
    static void told(CompoundTag t) { int was = told.getIntOr("c", -1); told = t; if (was >= 0 && was != t.getIntOr("c", 0)) pick = -1; }
    private static String sum(long n) { return String.format(java.util.Locale.ROOT, "%,d", n).replace(',', ' ') + L(" кр", " cr"); }

    @Override
    public void frame(Ui u) {
        if (told.isEmpty()) { u.mid(L("Связь со штабом…", "Calling headquarters…"), u.x, u.y + u.h / 2, u.w, DIM); return; }
        if (told.getBooleanOr("off", false)) { u.mid(L("Сюжет на этом сервере выключен", "The story is switched off on this server"), u.x, u.y + u.h / 2, u.w, DIM); return; }
        int c = told.getIntOr("c", 0), side = Math.min(134, u.w * 36 / 100), n = Story.ALL.length; boolean on = told.getBooleanOr("on", false); int sel = pick < 0 ? Math.min(c, n - 1) : pick;
        u.box(u.x, u.y, side, u.h, 0xFF120C10); int off = u.roll("story", u.x, u.y, side, u.h, n * 21 + 4), y = u.y + 2 - off;
        for (int i = 0; i < n; i++, y += 21) {
            boolean done = i < c, here = i == c, shut = i > c; if (i == sel) { u.box(u.x, y, side, 20, 0xFF33181C); u.box(u.x, y, 2, 20, 0xFFFF5A44); } else if (u.in(u.x, y, side, 20)) u.box(u.x, y, side, 20, 0xFF22141A);
            u.soft(u.x + 6, y + 4, 13, 12, done ? 0xFF2E8A5E : here ? 0xFFB8402E : 0xFF2A2226); if (done) { int a = u.x + 9, b = y + 10; for (int k = 0; k < 3; k++) u.box(a + k, b + k - 1, 1, 2, INK); for (int k = 0; k < 5; k++) u.box(a + 2 + k, b + 1 - k, 1, 2, INK); } else u.mid("" + (i + 1), u.x + 6, y + 6, 14, shut ? 0xFF6A5A60 : INK);
            u.text(shut ? "? ? ?" : L(Story.ALL[i].ru(), Story.ALL[i].en()), u.x + 24, y + 6, shut ? 0xFF6A5A60 : i == sel ? INK : 0xFFD0C4C6, side - 28); u.spot("chapter:" + i, u.x, y, side, 20); if (!shut && u.tapped(u.x, y, side, 20)) pick = sel = i;
        }
        u.rolled(); int x = u.x + side + 8, w = u.w - side - 16; Story.Chapter q = Story.ALL[sel]; String name = L(q.ru(), q.en()); int ph = Math.min((u.w - side) / 3, u.h * 34 / 100); u.cover(MonolithF35B.id("textures/os/story/chapter_" + (sel + 1) + ".png"), 240, 80, u.x + side, u.y, u.w - side, ph); u.g.fillGradient(u.x + side, u.y + ph - 34, u.x + u.w, u.y + ph, 0x00000000, 0xE0100C10);
        float k = Math.min(1.6f, w / (float) u.font.width(name)); u.big(name, x, u.y + ph - (int) (9 * k) - 2, k, INK); u.text(c >= n ? L("Сюжет пройден", "The story is told") : L("Глава ", "Chapter ") + (sel + 1) + L(" из ", " of ") + n, x, u.y + ph - (int) (9 * k) - 13, 0xFFFF9A80, w); y = u.y + ph + 6;
        boolean here = sel == c; y += u.wrap(L(q.doRu(), q.doEn()), x, y, w, 0xFFD8D0D0) + 6; u.text(L("Награда: ", "Reward: ") + sum(q.money()) + L(" и ", " and ") + q.xp() + L(" опыта", " xp"), x, y, AMBER, w); y += 13;
        if (q.gifts().length + q.prizes().length > 0) { boolean prize = q.prizes().length > 0; u.text(prize ? L("И ещё:", "And also:") : L("Дадут для дела:", "You are given:"), x, y + 4, DIM, w); int a = x + u.font.width(prize ? L("И ещё:", "And also:") : L("Дадут для дела:", "You are given:")) + 6; for (String[] l : new String[][]{q.gifts(), q.prizes()}) for (String s : l) { int m = s.indexOf('*'); var it = BuiltInRegistries.ITEM.getOptional(MonolithF35B.id(m < 0 ? s : s.substring(0, m))); if (it.isEmpty()) continue; u.item(new ItemStack(it.get()), a, y); if (m > 0) u.text("×" + s.substring(m + 1), a + 17, y + 5, DIM); a += m > 0 ? 34 : 19; } y += 20; }
        if (here && on) { y += 2; String s = now(q); u.soft(x, y, w, 20, 0xFF241A1E); u.box(x, y + 3, 2, 14, 0xFFFF5A44); u.text(s, x + 7, y + 6, INK, w - 12); }
        int by = u.y + u.h - 26; if (here && !on) { if (u.button(L("Начать главу", "Begin the chapter"), x, by, w, 20, true, true)) { Os.send("story.begin"); shut(); } }
        else if (here) { boolean sure = AppsWar.sure("story"); int half = w / 2 - 2; boolean way = q.task() == Story.Task.REACH || q.task() == Story.Task.DRONE || q.task() == Story.Task.STRIKE; if (u.button(way ? L("Вести", "Lead me") : L("Операции", "Operations"), x, by, half, 20, way || q.task() == Story.Task.OP, true)) { if (way) Os.lead(told.getIntOr("x", 0), 64, told.getIntOr("z", 0), name); else { Os.send("ops", "op", "list"); OsScreen.run("ops"); } }
            if (u.button(sure ? L("Точно?", "Sure?") : L("Отложить", "Put it off"), x + half + 4, by, half, 20, true, false)) { if (sure) Os.send("story.stop"); else AppsWar.ask("story"); } }
        else if (sel < c) { int half = w / 2 - 2; if (u.button(L("Вступление", "The opening"), x, by, half, 20)) { Os.send("story.again", "c", sel, "after", false); shut(); } if (u.button(L("Развязка", "The ending"), x + half + 4, by, half, 20)) { Os.send("story.again", "c", sel, "after", true); shut(); } }
    }
    private static void shut() { var mc = net.minecraft.client.Minecraft.getInstance(); if (mc.screen != null) mc.screen.onClose(); }
    private static String now(Story.Chapter q) {
        int st = told.getIntOr("st", 0), got = told.getIntOr("got", 0); return switch (q.task()) {
            case DEFEND -> st == 0 ? L("Вышка стоит, заряжена и включена?", "Is the tower up, loaded and on?") : st == 1 ? L("Дроны на подходе", "The drones are coming") : L("Сбито ", "Shot down ") + got + "/" + q.a();
            case STRIKE -> st == 0 ? L("Разведка ищет батарею", "Scouts look for the battery") : L("Уничтожено ", "Destroyed ") + got + "/" + q.a();
            case OP -> L("Идёт операция. План на карте", "The operation is on. The plan is on the map"); case LAUNCH -> L("Ждём пуска", "Waiting for the launch"); case WARDEN -> L("Собери ключи и открой сокровищницу", "Gather the keys and open the vault"); default -> L("Отметка у тебя перед глазами", "The mark is before your eyes"); };
    }
}
