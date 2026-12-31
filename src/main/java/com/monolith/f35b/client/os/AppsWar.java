package com.monolith.f35b.client.os;

import com.monolith.f35b.client.suit.LookScreen;
import com.monolith.f35b.client.suit.Paint;
import com.monolith.f35b.suit.Camo;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.war.War;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The programs of the war between countries: the front, one's own country, the market, contracts, kits and the officer on duty. */
public final class AppsWar {
    private static String cr(long v) { return Lands.num(v) + L(" кр", " cr"); }
    private static long number(Field f) { try { return Long.parseLong(f.get().replaceAll("\\D", "")); } catch (NumberFormatException e) { return 0; } }
    private static boolean off(Ui u) { if (Lands.front.getBooleanOr("on", true)) return false; u.wrap(L("Война стран выключена в настройках сервера.", "The war of countries is switched off on this server."), u.x + 20, u.y + u.h / 2 - 10, u.w - 40, DIM); return true; }
    private static int role(int r) { return r == War.LEADER ? AMBER : r == War.OFFICER ? 0xFF5AA8F4 : DIM; }
    private static String rank(int r) { return r == War.LEADER ? L("лидер", "leader") : r == War.OFFICER ? L("офицер", "officer") : L("гражданин", "citizen"); }
    private static CompoundTag pact(String id) { for (CompoundTag c : Lands.list(Lands.home(), "pacts")) if (c.getStringOr("id", "").equals(id)) return c; return new CompoundTag(); }

    /** One country in a list with what one can do about it; how high it is. */
    private static int row(Ui u, Lands.Nation n, int x, int y, int w) {
        boolean mine = n.id().equals(Lands.me); int s = 0; u.soft(x, y, w, 28, mine ? mix(CARD, n.rgb(), 0.25f) : CARD); u.box(x, y + 1, 2, 26, n.rgb()); Lands.flag(u.g, n.id(), x + 7, y + 5, 23, 14); int bw = 0;
        if (Lands.me.isEmpty()) { String b = n.join() == War.SHUT ? L("Закрыта", "Closed") : n.full() ? L("Полна", "Full") : n.join() == War.OPEN ? L("Вступить", "Join") : L("Заявка", "Ask"); bw = 56; u.spot("join:" + n.tag(), x + w - bw - 3, y + 6, bw, 16); if (u.button(b, x + w - bw - 3, y + 6, bw, 16, n.join() != War.SHUT && !n.full(), false)) Os.send("w.join", "id", n.id()); }
        else if (!mine) {
            CompoundTag p = pact(n.id()); s = p.getIntOr("s", 0); int offer = p.getIntOr("o", -1); boolean our = p.getBooleanOr("our", false), boss = Lands.role() == War.LEADER; long in = p.getLongOr("in", 0); int bx = x + w - 3;
            if (boss && offer >= 0 && !our) { bx -= 46; if (u.button(L("Отказ", "Refuse"), bx, y + 6, 44, 16)) Os.send("w.refuse", "id", n.id()); bx -= 54; if (u.button(offer == War.ALLY ? L("В союз", "Ally") : L("Мир", "Peace"), bx, y + 6, 52, 16, true, true)) Os.send("w.accept", "id", n.id()); }
            else if (boss) { boolean sure = sure("war" + n.id()); if (s != War.ENEMY) { bx -= 50; u.spot("war:" + n.tag(), bx, y + 6, 48, 16); if (u.button(sure ? L("Точно?", "Sure?") : L("Война", "War"), bx, y + 6, 48, 16, true, sure)) { if (sure) { Os.send("w.war", "id", n.id()); SURE = ""; } else ask("war" + n.id()); } } String a = s == War.ENEMY ? L("Мир", "Peace") : s == War.ALLY ? L("Выйти", "Leave") : L("Союз", "Ally"); bx -= 48; if (u.button(our && offer >= 0 ? L("ждём…", "waiting…") : a, bx, y + 6, 46, 16, offer < 0, false)) Os.send(s == War.NEUTRAL ? "w.ally" : "w.peace", "id", n.id()); }
            bw = x + w - bx; if (s != War.NEUTRAL) { String t = s == War.ALLY ? L("СОЮЗ", "ALLY") : in > 0 ? L("война через ", "war in ") + Lands.time((int) (in / 1000)) : L("ВОЙНА", "WAR"); int tw = u.font.width(t) + 8; u.soft(bx - tw - 2, y + 9, tw, 11, s == War.ALLY ? 0xFF1F5A40 : 0xFF6A2622); u.text(t, bx - tw + 2, y + 11, 0xFFF4F4F0); bw += tw + 4; }
        }
        if (!mine && !Lands.me.isEmpty()) { u.spot("with:" + n.tag(), x + 40, y + 2, 60, 22); if (u.tapped(x, y, w - bw - 4, 28)) Country.with = n.id(); if (pact(n.id()).contains("bid") || !Lands.list(pact(n.id()), "deals").isEmpty()) { u.box(x + w - bw - 9, y + 12, 4, 4, pact(n.id()).contains("bid") ? AMBER : GREEN); bw += 10; } }
        u.text(n.name() + "  [" + n.tag() + "]", x + 36, y + 5, n.rgb(), w - 42 - bw); u.text(n.lead() + L(" · в сети ", " · online ") + n.on() + "/" + n.men() + L(" · областей ", " · regions ") + n.held(), x + 36, y + 16, DIM, w - 42 - bw); return 31;
    }
    private static String SURE = ""; private static long SURED; static boolean sure(String k) { return SURE.equals(k) && System.currentTimeMillis() - SURED < 4000; } static void ask(String k) { SURE = k; SURED = System.currentTimeMillis(); }
    private static void countries(Ui u, int x, int y, int w, int h) { countries(u, x, y, w, h, false); }
    /** For a newcomer those that take him in come first, and of these the ones that are short of people. */
    static void countries(Ui u, int x, int y, int w, int h, boolean fresh) {
        List<Lands.Nation> l = new ArrayList<>(Lands.ALL.values()); if (fresh) l.sort(java.util.Comparator.comparing((Lands.Nation a) -> a.join() == War.SHUT || a.full()).thenComparingInt(a -> a.join() == War.OPEN ? 0 : 1).thenComparingInt(Lands.Nation::men)); else l.sort((a, b) -> b.held() != a.held() ? b.held() - a.held() : b.men() - a.men()); if (l.isEmpty()) { u.wrap(L("Стран пока нет. Стань первым: «Страна» → «Основать».", "No countries yet. Be the first: Country, Found."), x + 16, y + h / 2 - 10, w - 32, DIM); return; }
        int o = u.roll("nations", x, y, w, h, l.size() * 31), at = y - o; for (Lands.Nation n : l) at += row(u, n, x, at, w - 4); u.rolled();
    }

    // ================================================================== the front
    public static final class Front extends App {
        static final MapView V = new MapView("os_front"); static { V.zoom = 6; } private static int tab; static int chosen = -1; private int tick;
        public Front() { wide = 370; high = 236; Lands.ask("front"); }
        static void show(int cell) { chosen = cell; tab = 0; if (Lands.n > 0 && cell >= 0) V.look(Lands.west(cell) + Lands.size / 2.0, Lands.north(cell) + Lands.size / 2.0); OsScreen.run("front"); }
        @Override public void tick() { if (++tick % 40 == 0) Lands.ask("front"); }
        private static String gives(int k) { return switch (k) { case War.STEEL -> L("сталь и 25 кр", "steel and 25 cr"); case War.OIL -> L("солярка, бензин и 25 кр", "diesel, petrol and 25 cr"); case War.CITY -> L("120 кр", "120 cr"); case War.PLANT -> L("платы, двигатели и 30 кр", "boards, engines and 30 cr"); default -> L("хлеб и 40 кр", "bread and 40 cr"); }; }
        @Override
        public void frame(Ui u) {
            if (Lands.n == 0) { u.mid(L("Связь со штабом…", "Calling headquarters…"), u.x, u.y + u.h / 2, u.w, DIM); return; } if (off(u)) return;
            tab = u.tabs(new String[]{L("Карта", "Map"), L("Страны", "Countries"), L("Хроника", "Events"), L("Слава", "Glory")}, tab, u.x + 3, u.y + 2, u.w - 6, 14); int y = u.y + 18, h = u.h - 18;
            if (tab == 1) { countries(u, u.x + 3, y, u.w - 6, h - 2); return; } if (tab == 2) { events(u, y, h); return; } if (tab == 3) { glory(u, y, h); return; }
            var p = Minecraft.getInstance().player; int foot = chosen >= 0 ? 32 : 14; V.land(u, u.x, y, u.w, h - foot, p.getX(), p.getZ()); u.g.enableScissor(V.X, V.Y, V.X + V.w, V.Y + V.h); Lands.draw(u, V, true, chosen); AppsNet.Chart.arrow(u, V.x(p.getX()), V.y(p.getZ()), p.getYRot(), Os.accent()); u.g.disableScissor(); V.knobs(u);
            boolean open = Lands.front.getBooleanOr("open", false), always = Lands.front.getBooleanOr("always", false); long turn = Lands.front.getLongOr("turn", 0), left = turn == 0 ? 0 : turn - Lands.front.getLongOr("now", 0) - (System.currentTimeMillis() - Lands.frontAt); String s = open ? always || left <= 0 ? L("Война открыта", "War is open") : L("Окно войны: ещё ", "Hours of war: ") + Lands.span(left) : left <= 0 ? L("Война закрыта", "War is closed") : L("Окно войны через ", "Hours of war in ") + Lands.span(left); int w = u.font.width(s) + 12; u.soft(u.x + 4, y + 3, w, 13, 0xD0101618); u.box(u.x + 7, y + 7, 4, 4, open ? RED : GREEN); u.text(s, u.x + 14, y + 6, open ? 0xFFF4B0AA : 0xFFB8E8CC);
            if (!V.tools(u) && u.tapped(V.X, V.Y, V.w, V.h)) { int c = Lands.cell(V.wx(u.mx), V.wz(u.my)); chosen = c == chosen ? -1 : c; } u.spot("frontmap", V.X, V.Y, V.w, V.h);
            int fy = u.y + u.h - foot; u.box(u.x, fy, u.w, foot, BACK); if (chosen < 0) { int c = Lands.cell(p.getX(), p.getZ()); u.text(c < 0 ? L("Ты за краем карты стран", "You are beyond the map of the countries") : L("Ты в области ", "You are in ") + War.code(c, Lands.n) + " · " + Lands.kindName(Lands.kind(c)), u.x + 4, fy + 3, DIM); u.end(L("нажми на область", "tap a region"), u.x + u.w - 4, fy + 3, 0xFF5C6A66); return; }
            Lands.Cell c = Lands.CELLS.get(chosen); Lands.Nation n = c == null ? null : Lands.ALL.get(c.own()); int k = Lands.kind(chosen), tx = u.x + 4; if (n != null) { Lands.flag(u.g, n.id(), tx, fy + 4, 15, 9); tx += 19; }
            u.text(War.code(chosen, Lands.n) + " · " + (n == null ? c != null ? L("поднимают флаг", "a flag goes up") : L("ничья", "nobody's") : n.name()) + (c != null && c.shield() > 0 ? L(" · щит ", " · shield ") + Lands.time(c.shield()) : ""), tx, fy + 5, n == null ? INK : n.rgb(), u.w - 130 - (tx - u.x)); u.text(Lands.kindName(k) + ": " + gives(k), u.x + 4, fy + 18, DIM, u.w - 130);
            int bx = u.x + u.w - 62; if (u.button(L("Вести", "Lead me"), bx, fy + 8, 58, 16)) { boolean at = c != null && c.at() != 0; BlockPos q = at ? BlockPos.of(c.at()) : null; Os.lead(at ? q.getX() : (int) (Lands.west(chosen) + Lands.size / 2.0), at ? q.getY() : 64, at ? q.getZ() : (int) (Lands.north(chosen) + Lands.size / 2.0), War.code(chosen, Lands.n)); }
            if (n != null && n.id().equals(Lands.me) && Lands.role() == War.LEADER && n.capital() != chosen && u.button(L("Столица", "Capital"), bx - 62, fy + 8, 60, 16)) Os.send("w.capital", "cell", chosen);
        }
        private static void events(Ui u, int y, int h) {
            List<CompoundTag> l = Lands.list(Lands.front, "log"); if (l.isEmpty()) { u.mid(L("Пока тишина", "All quiet so far"), u.x, y + h / 2, u.w, DIM); return; } int all = 0, w = u.w - 76; for (CompoundTag c : l) all += u.lines(L(c.getStringOr("ru", ""), c.getStringOr("en", "")), w) * 10 + 5; int o = u.roll("events", u.x, y, u.w, h, all), at = y + 3 - o;
            for (CompoundTag c : l) { u.text(AppsNet.ago(c.getLongOr("time", 0)), u.x + 5, at, 0xFF6F807A, 62); at += u.wrap(L(c.getStringOr("ru", ""), c.getStringOr("en", "")), u.x + 70, at, w, INK) + 2; u.box(u.x + 70, at, w, 1, 0xFF222C2F); at += 3; } u.rolled();
        }
        private static void glory(Ui u, int y, int h) {
            List<String> men = Lands.words(Lands.front, "best"); List<CompoundTag> hall = Lands.list(Lands.front, "hall"); int all = 20 + men.size() * 13 + 14; for (CompoundTag c : hall) all += 18 + Lands.words(c, "n").size() * 12; int o = u.roll("glory", u.x, y, u.w, h, all), at = y + 4 - o;
            u.text(L("Сезон ", "Season ") + Lands.front.getIntOr("season", 1) + L(": лучшие бойцы", ": the best fighters"), u.x + 6, at, Os.accent()); at += 14; if (men.isEmpty()) { u.text(L("Пока никого. Захвати область первым.", "Nobody yet. Take the first region."), u.x + 6, at, DIM); at += 13; } int i = 1; for (String s : men) { String[] q = s.split("\\|"); if (q.length < 3) continue; u.text(i + ".", u.x + 8, at, i == 1 ? AMBER : DIM); u.text(q[0], u.x + 24, at, INK, u.w - 160); u.end(L("областей ", "regions ") + q[1] + L(", опыт ", ", xp ") + q[2], u.x + u.w - 8, at, DIM); at += 13; i++; } at += 8;
            for (CompoundTag c : hall) { u.text(L("Сезон ", "Season ") + c.getIntOr("s", 0), u.x + 6, at, AMBER); at += 12; int k = 1; for (String s : Lands.words(c, "n")) { String[] q = s.split("\\|"); if (q.length < 4) continue; int col = 0xFF000000 | War.COLOURS[Math.floorMod(Integer.parseInt(q[3]), War.COLOURS.length)]; u.text(k++ + ".  " + q[0] + "  [" + q[1] + "]", u.x + 10, at, col, u.w - 110); u.end(L("областей ", "regions ") + q[2], u.x + u.w - 8, at, DIM); at += 12; } at += 6; } u.rolled();
        }
    }

    // ================================================================== the country
    public static final class Country extends App {
        private static int tab; private final Founding form = new Founding(); private final Field sum = new Field("1000", 9), motto = new Field(L("Девиз страны", "Motto"), 80); private int tick, join = -1; private float tax = -1; private String of = "";
        public Country() { wide = 340; high = 220; Lands.ask("nation"); }
        @Override public void tick() { if (++tick % 30 == 0) Lands.ask("nation"); }
        @Override
        public void frame(Ui u) {
            if (Lands.mineAt == 0) { u.mid(L("Связь со штабом…", "Calling headquarters…"), u.x, u.y + u.h / 2, u.w, DIM); return; } if (off(u)) return; int X = u.x + 4, W = u.w - 8, y = u.y + 20, H = u.h - 22; Lands.Nation n = Lands.ALL.get(Lands.me);
            if (n == null) { tab = Math.min(1, tab); tab = u.tabs(new String[]{L("Вступить", "Join"), L("Основать", "Found")}, tab, X, u.y + 2, W, 15); if (tab == 0) countries(u, X, y, W, H); else found(u, X, y, W); return; }
            boolean boss = Lands.role() == War.LEADER; int asks = Lands.list(Lands.home(), "asks").size(); List<String> t = new ArrayList<>(List.of(L("Обзор", "Overview"), L("Люди", "People") + (asks > 0 ? " +" + asks : ""), L("Склад", "Stores"), L("Выборы", "Election") + (Lands.home().getCompoundOrEmpty("poll").contains("left") ? " •" : ""), L("Договоры", "Treaties"))); if (boss) t.add(L("Власть", "Rule")); tab = Math.min(tab, t.size() - 1); tab = u.tabs(t.toArray(new String[0]), tab, X, u.y + 2, W, 15);
            switch (tab) { case 0 -> home(u, n, X, y, W, H); case 1 -> people(u, X, y, W, H, boss); case 2 -> stores(u, X, y, W, H); case 3 -> election(u, n, X, y, W, H); case 4 -> { if (with.isEmpty() || !Lands.ALL.containsKey(with) || with.equals(Lands.me)) countries(u, X, y, W, H); else treaty(u, Lands.ALL.get(with), X, y, W, boss); } default -> rule(u, n, X, y, W); }
        }
        /** The country whose treaties are open. */
        static String with = ""; private static int kind; private static float days = 0.2f; private static boolean we = true; private final Field daily = new Field("500", 9), promise = new Field(L("Что обещаешь стране", "What you promise"), 90);
        public static void show(String nation) { with = nation; tab = 4; OsScreen.run("nation"); }
        public static void showElection() { tab = 3; OsScreen.run("nation"); }
        private static String left(long ms) { long h = Math.max(1, (ms + 3_599_999) / 3_600_000); return h >= 48 ? (h + 12) / 24 + L(" дн", " days") : h > 1 ? h + L(" ч", " h") : Math.max(1, ms / 60_000) + L(" мин", " min"); }
        private void election(Ui u, Lands.Nation n, int X, int y, int W, int H) {
            CompoundTag c = Lands.home().getCompoundOrEmpty("poll"); String me = Minecraft.getInstance().player.getStringUUID(); int end = y + H;
            if (!c.contains("left")) {
                u.text(L("Сейчас ведёт: ", "Leads now: ") + n.lead(), X, y + 4, INK, W); y += 18; y += u.wrap(L("Выборы объявляет любой гражданин. Голосуют ", "Any citizen may call an election. They vote for ") + c.getIntOr("hours", 24) + L(" ч, у каждого один голос, его можно поменять до конца. Кто набрал больше, тот и лидер.", " h, one vote each, and it may be changed until the end. Whoever has the most leads."), X, y, W, DIM) + 8;
                String no = L(c.getStringOr("noru", ""), c.getStringOr("noen", "")); boolean s = sure("poll"); if (u.button(s ? L("Точно объявить?", "Really call it?") : L("Объявить выборы", "Call an election"), X, y, 124, 18, no.isEmpty(), true)) { if (s) { Os.send("w.poll.call"); SURE = ""; } else ask("poll"); } if (!no.isEmpty()) u.wrap(no, X + 132, y + 5, W - 134, AMBER); return;
            }
            long left = c.getLongOr("left", 0) - (System.currentTimeMillis() - Lands.mineAt); List<CompoundTag> runs = Lands.list(c, "runs"); boolean open = c.getBooleanOr("open", false), am = false; for (CompoundTag q : runs) am |= q.getStringOr("id", "").equals(me); String mine = c.getStringOr("mine", "");
            u.text(L("Идут выборы, осталось ", "The election is on, left ") + left(Math.max(0, left)), X, y + 4, AMBER, W - 90); u.end(L("голосов ", "votes ") + c.getIntOr("given", 0) + L(" из ", " of ") + c.getIntOr("people", 0), X + W, y + 4, DIM); y += 17;
            if (open || am) { u.field(promise, X, y, W - 92, 16); if (u.button(am ? L("Изменить", "Change") : L("Выдвинуться", "Stand"), X + W - 88, y, 88, 16, true, !am)) Os.send("w.poll.run", "say", promise.get()); y += 21; }
            if (runs.isEmpty()) { u.mid(L("Пока никто не выдвинулся", "Nobody stands yet"), X, y + 24, W, DIM); return; } int o = u.roll("runs", X, y, W, end - y, runs.size() * 31), at = y - o;
            for (CompoundTag q : runs) {
                String id = q.getStringOr("id", ""), say = q.getStringOr("say", ""); boolean m = id.equals(mine), my = id.equals(me); u.soft(X, at, W - 4, 28, m ? mix(CARD, GREEN, 0.18f) : CARD); if (m) u.box(X, at + 1, 2, 26, GREEN); u.text(q.getStringOr("n", "?") + L("  ур. ", "  lv ") + q.getIntOr("l", 1) + (q.getBooleanOr("lead", false) ? L("  · лидер", "  · leads") : ""), X + 8, at + 5, my ? Os.accent() : INK, W - 130); u.text(say.isEmpty() ? L("ничего не обещает", "promises nothing") : "«" + say + "»", X + 8, at + 16, DIM, W - 130);
                int bx = X + W - 8; if (my) { bx -= 54; if (u.button(L("Сняться", "Step back"), bx, at + 6, 54, 16)) Os.send("w.poll.quit"); bx -= 3; } bx -= 54; u.spot("vote:" + q.getStringOr("n", "?"), bx, at + 6, 54, 16); if (u.button(m ? L("Мой голос", "My vote") : L("Голос", "Vote"), bx, at + 6, 54, 16, true, m) && !m) Os.send("w.poll.vote", "id", id); at += 31;
            } u.rolled();
        }
        private static String words(CompoundTag d) {
            String k = d.getStringOr("kind", ""); return k.equals("tribute") ? (d.getBooleanOr("we", false) ? L("Дань: платим мы ", "Tribute: we pay ") : L("Дань: платят нам ", "Tribute: they pay ")) + cr(d.getLongOr("sum", 0)) + L(" в день", " a day") : k.equals("swap") ? L("Обмен: обе страны отпускают пленных игроков", "Exchange: both countries let the captured players go") : k.equals("trade") ? L("Торговля: биржа платит обеим странам на 5% больше", "Trade: the market pays both countries 5% more") : L("Перемирие: войну объявить нельзя", "A truce: no war can be declared");
        }
        private void treaty(Ui u, Lands.Nation n, int X, int y, int W, boolean boss) {
            CompoundTag p = pact(n.id()), bid = p.getCompoundOrEmpty("bid"); int s = p.getIntOr("s", 0); if (u.button("‹", X, y, 18, 16)) { with = ""; return; } Lands.flag(u.g, n.id(), X + 24, y + 1, 23, 14); u.text(n.name() + "  [" + n.tag() + "]", X + 52, y + 4, n.rgb(), W - 130); u.end(s == War.ALLY ? L("союз", "allies") : s == War.ENEMY ? L("война", "at war") : L("мир", "peace"), X + W, y + 4, s == War.ALLY ? GREEN : s == War.ENEMY ? RED : DIM); y += 21;
            List<CompoundTag> l = Lands.list(p, "deals"); if (l.isEmpty() && bid.isEmpty()) { u.text(L("Договоров пока нет", "No treaties yet"), X, y + 3, DIM, W); y += 15; }
            for (CompoundTag d : l) { String k = d.getStringOr("kind", ""); u.soft(X, y, W, 17, CARD); u.box(X, y + 1, 2, 15, GREEN); boolean may = boss && !k.equals("truce"); u.text(words(d), X + 7, y + 5, INK, W - (may ? 150 : 74)); u.end(L("ещё ", "") + left(d.getLongOr("left", 0)), X + W - (may ? 74 : 6), y + 5, DIM); if (may) { boolean q = sure("end" + k + n.id()); if (u.button(q ? L("Точно?", "Sure?") : L("Разорвать", "Break"), X + W - 68, y + 1, 66, 15, true, q)) { if (q) { Os.send("w.deal.end", "id", n.id(), "kind", k); SURE = ""; } else ask("end" + k + n.id()); } } y += 19; }
            if (!bid.isEmpty()) { boolean our = bid.getBooleanOr("our", false); u.soft(X, y, W, 30, 0xFF2C2A1C); u.text((our ? L("Мы предложили, на ", "We have offered, for ") : L("Предлагают, на ", "They offer, for ")) + bid.getIntOr("days", 1) + L(" дн", " days"), X + 6, y + 4, AMBER, W - 130); u.text(words(bid), X + 6, y + 16, INK, W - 130); if (boss && !our && u.button(L("Подписать", "Sign"), X + W - 122, y + 7, 66, 16, true, true)) Os.send("w.deal.yes", "id", n.id()); if (boss && u.button(our ? L("Отозвать", "Withdraw") : L("Отказ", "Refuse"), X + W - 54, y + 7, 52, 16)) Os.send("w.deal.no", "id", n.id()); y += 34; }
            if (!boss) { u.wrap(L("Договоры подписывает лидер.", "The leader signs treaties."), X, y + 4, W, 0xFF6F807A); return; } y += 3; kind = u.tabs(new String[]{L("Перемирие", "Truce"), L("Дань", "Tribute"), L("Торговля", "Trade"), L("Обмен", "Exchange")}, kind, X, y, W, 15); y += 19; int d = 1 + Math.round(days * 29);
            if (kind == 3) { if (u.button(L("Предложить", "Offer"), X + W - 90, y, 90, 17, true, true)) Os.send("w.deal.bid", "id", n.id(), "kind", "swap"); u.wrap(L("Обе страны сразу отпускают пленных игроков, и те просыпаются дома. Предложить можно и во время войны.", "Both countries let the captured players go at once, and they wake up at home. It can be offered during a war, too."), X, y + 2, W - 96, 0xFF6F807A); return; }
            u.text(L("Срок: ", "For ") + d + L(" дн", " days"), X, y + 1, INK); days = u.slide("days", days, X + 70, y, W - 70); y += 17; long v = number(daily); if (kind == 1) { we = u.tabs(new String[]{L("Платим мы", "We pay"), L("Платят нам", "They pay")}, we ? 0 : 1, X, y, 150, 16) == 0; u.field(daily, X + 156, y, 70, 16); u.text(L("кр в день", "cr a day"), X + 231, y + 4, DIM); y += 20; }
            if (u.button(L("Предложить", "Offer"), X + W - 90, y, 90, 17, kind != 1 || v >= 10, true)) Os.send("w.deal.bid", "id", n.id(), "kind", kind == 0 ? "truce" : kind == 1 ? "tribute" : "trade", "days", d, "n", v, "we", we);
            u.wrap(kind == 0 ? L("До конца срока войну не объявит никто из вас.", "Neither of you can declare war before its end.") : kind == 1 ? L("Раз в сутки из казны в казну. Не хватило денег: договор сорван, об этом узнают все.", "Once a day from treasury to treasury. If there is not enough, the treaty is broken and everybody hears of it.") : L("Обе страны продают на бирже на 5% дороже. С несколькими странами до 20%.", "Both sell 5% dearer on the market. With several countries up to 20%."), X, y + 2, W - 96, 0xFF6F807A);
        }
        private void found(Ui u, int X, int y, int W) {
            if (Lands.frontAt == 0 && tick % 20 == 1) Lands.ask("front"); if (!Lands.front.getBooleanOr("may", true)) { u.wrap(L("Страны здесь создаёт командир сервера. Вступи в готовую.", "The commander of the server makes the countries here. Join one that is there."), X, y + 10, W, AMBER); return; }
            if (form.frame(u, X, y + 1, W, Lands.mine.getIntOr("found", 0), Lands.money())) Os.send("w.found", form.form()); y += Founding.HIGH + 8;
            u.wrap(L("Потом поставь блок «Штандарт области» под открытым небом, и область станет твоей. Рядом с ней занимай следующие. Штандарт к первой стране дают сразу.", "Then put a region standard under the open sky and the region is yours. Take the next ones beside it. A first country comes with a standard."), X, y, W, DIM);
        }
        private void home(Ui u, Lands.Nation n, int X, int y, int W, int H) {
            CompoundTag c = Lands.home(); Lands.flag(u.g, n.id(), X, y, 60, 36); u.big(u.cut(n.name(), (int) ((W - 70) / 1.35f)), X + 68, y + 1, 1.35f, n.rgb()); u.text("[" + n.tag() + "]  " + L("лидер ", "led by ") + n.lead(), X + 68, y + 15, DIM, W - 70); u.text(n.motto().isEmpty() ? L("девиза пока нет", "no motto yet") : "«" + n.motto() + "»", X + 68, y + 26, n.motto().isEmpty() ? 0xFF56645F : INK, W - 70); y += 42; int k = (W - 6) / 3;
            stat(u, X, y, k, L("Казна", "Treasury"), cr(c.getLongOr("gold", 0)), AMBER); stat(u, X + k + 3, y, k, L("Доход за ", "Income, ") + c.getIntOr("every", 10) + L(" мин", " min"), "+" + cr(c.getIntOr("in", 0)), GREEN); stat(u, X + (k + 3) * 2, y, k, L("Областей", "Regions"), n.held() + (n.capital() >= 0 ? " · " + War.code(n.capital(), Math.max(1, Lands.n)) : ""), INK); y += 29;
            u.text(L("Ты: ", "You: ") + rank(Lands.role()) + L(", у тебя ", ", you have ") + cr(Lands.mine.getLongOr("money", 0)), X, y + 4, DIM, W); y += 17; u.field(sum, X, y, 72, 16); long v = number(sum); if (u.button(L("В казну", "Pay in"), X + 76, y, 62, 16, v > 0 && v <= Lands.mine.getLongOr("money", 0), false)) Os.send("w.put", "n", v); if (u.button(L("Из казны", "Take out"), X + 141, y, 66, 16, Lands.role() >= War.OFFICER && v > 0 && v <= c.getLongOr("gold", 0), false)) Os.send("w.get", "n", v); y += 21;
            if (u.button(L("Канал страны", "Country channel"), X, y, 100, 16)) { AppsNet.Chat.open = "c:" + Lands.me; OsScreen.run("chat"); } if (u.button(L("На карту", "On the map"), X + 103, y, 70, 16, n.capital() >= 0, false)) Front.show(n.capital()); boolean s = sure("leave"); if (u.button(s ? L("Точно уйти?", "Really leave?") : L("Покинуть", "Leave"), X + W - 82, y, 82, 16, true, s)) { if (s) { Os.send("w.leave"); SURE = ""; } else ask("leave"); }
        }
        private static void stat(Ui u, int x, int y, int w, String a, String b, int c) { u.soft(x, y, w, 26, CARD); u.text(a, x + 5, y + 4, DIM, w - 8); u.text(b, x + 5, y + 14, c, w - 8); }
        private static boolean jail; private final Field price = new Field("1000", 7);
        private static final String[][] TRADE = {{"стрелок", "rifleman"}, {"пулемётчик", "machine gunner"}, {"снайпер", "sniper"}, {"охотник за танками", "tank hunter"}, {"зенитчик", "air defence"}, {"РЭБ", "jammer"}, {"резерв", "reserve"}, {"медик", "medic"}, {"тяжёлый", "heavy"}, {"офицер", "officer"}};
        public static void showCells() { tab = 1; jail = true; OsScreen.run("nation"); }
        /** Whom we hold and whom they hold of ours; and the raiders in our cells. */
        private void cells(Ui u, int X, int y, int W, int H) {
            List<CompoundTag> held = Lands.list(Lands.home(), "held"), l = Lands.list(Lands.home(), "cells"); boolean officer = Lands.role() >= War.OFFICER, ours = false; for (CompoundTag q : held) ours |= q.getBooleanOr("ours", false) && (officer || q.getBooleanOr("mine", false)); int end = y + H;
            if (held.isEmpty() && l.isEmpty()) { u.wrap(L("Пленных нет. Рейдер, который ранен и остался один, может поднять руки. Можно и подойти к нему сзади со стволом. Свяжи его стяжкой или наручниками и приведи к своему штандарту, к своему флагу или на спавн.", "No prisoners. A raider who is hurt and left alone may put his hands up. Or come up to him from behind with a gun. Tie him with a zip tie or cuffs and bring him to your standard, your flag or the spawn."), X, y + 6, W, DIM); return; }
            if (ours) { u.text(L("Цена выкупа", "Ransom"), X, y + 4, DIM); u.field(price, X + 72, y, 70, 16); u.text(L("кр. Назови её у того, кого держите", "cr. Name it beside whom you hold"), X + 147, y + 4, 0xFF6F807A, W - 148); y += 20; }
            int o = u.roll("cells", X, y, W, end - y, held.size() * 30 + l.size() * 27 + 4), at = y - o;
            for (CompoundTag q : held) {
                boolean own = q.getBooleanOr("ours", false); String id = q.getStringOr("id", ""); long p = q.getLongOr("price", 0); u.soft(X, at, W - 4, 27, own ? 0xFF1C2C28 : 0xFF34221F); u.box(X, at + 1, 2, 25, own ? GREEN : RED); u.text(q.getStringOr("n", "?") + "  [" + q.getStringOr("land", "?") + "]", X + 7, at + 4, INK, W - 160);
                u.text((own ? L("держит ", "held by ") : L("в плену у ", "taken by ")) + q.getStringOr("by", "?") + L(", ещё ", ", ") + q.getIntOr("left", 0) + L(" мин", " min left") + (p > 0 ? L(", цена ", ", price ") + cr(p) : ""), X + 7, at + 15, DIM, W - 150); int bx = X + W - 8;
                if (own) { if (officer || q.getBooleanOr("mine", false)) { long v = number(price); bx -= 82; if (u.button(p > 0 ? L("Новая цена", "New price") : L("Назвать цену", "Name a price"), bx, at + 5, 82, 16, v > 0, p <= 0)) Os.send("w.cell.price", "id", id, "n", v); } }
                else if (p > 0) { bx -= 66; if (u.button(L("Заплатить", "Pay"), bx, at + 5, 66, 16, Lands.money() >= p, true)) Os.send("w.cell.pay", "id", id); if (officer) { bx -= 69; if (u.button(L("Из казны", "Treasury"), bx, at + 5, 66, 16, Lands.home().getLongOr("gold", 0) >= p, false)) Os.send("w.cell.pay", "id", id, "gold", true); } } else u.end(L("цену не назвали", "no price yet"), bx, at + 9, DIM); at += 30;
            }
            for (CompoundTag q : l) {
                String id = q.getStringOr("id", ""); int r = Math.max(0, Math.min(TRADE.length - 1, q.getIntOr("r", 0))); u.soft(X, at, W - 4, 24, CARD); u.text(q.getStringOr("n", "?"), X + 7, at + 3, r == 9 ? AMBER : INK, W - 210); u.text(L(TRADE[r][0], TRADE[r][1]) + L(", взял ", ", taken by ") + q.getStringOr("by", "?"), X + 7, at + 13, DIM, W - 210); int bx = X + W - 8; if (officer) {
                    bx -= 20; if (u.button("×", bx, at + 4, 20, 16)) Os.send("w.cell.free", "id", id); bx -= 83; if (u.button(L("Выкуп ", "Ransom ") + Lands.num(q.getIntOr("v", 0)), bx, at + 4, 80, 16)) Os.send("w.cell.sell", "id", id); bx -= 71; boolean no = q.getBooleanOr("asked", false); u.spot("ask:" + q.getStringOr("n", "?"), bx, at + 4, 68, 16); if (u.button(no ? L("Допрошен", "Questioned") : L("Допросить", "Question"), bx, at + 4, 68, 16, !no, !no)) Os.send("w.cell.ask", "id", id); } at += 27;
            } u.rolled();
        }
        private void people(Ui u, int X, int y, int W, int H, boolean boss) {
            int in = Lands.list(Lands.home(), "cells").size() + Lands.list(Lands.home(), "held").size(); jail = u.tabs(new String[]{L("Граждане", "Citizens"), L("Пленные", "Prisoners") + (in > 0 ? " " + in : "")}, jail ? 1 : 0, X, y, W, 14) == 1; y += 18; H -= 18; if (jail) { cells(u, X, y, W, H); return; }
            List<CompoundTag> asks = Lands.list(Lands.home(), "asks"), men = Lands.list(Lands.home(), "men"); int o = u.roll("people", X, y, W, H, (asks.size() + men.size()) * 18 + 4), at = y - o;
            for (CompoundTag c : asks) { u.soft(X, at, W - 4, 17, 0xFF2C2A1C); u.text(c.getStringOr("n", "?"), X + 6, at + 5, AMBER, W - 150); u.text(L("просится, ур. ", "asks, level ") + c.getIntOr("l", 1), X + W - 150, at + 5, DIM, 78); String id = c.getStringOr("id", ""); if (u.button("+", X + W - 48, at + 1, 20, 15, true, true)) Os.send("w.yes", "id", id); if (u.button("×", X + W - 26, at + 1, 20, 15)) Os.send("w.no", "id", id); at += 18; }
            String me = Minecraft.getInstance().player.getStringUUID(); int my = Lands.role();
            for (CompoundTag c : men) {
                String id = c.getStringOr("id", ""), nm = c.getStringOr("n", "?"); int r = c.getIntOr("r", 0); u.soft(X, at, W - 4, 17, CARD); u.box(X + 5, at + 7, 4, 4, c.getBooleanOr("on", false) ? GREEN : 0xFF4A5658); u.text(nm, X + 14, at + 5, id.equals(me) ? Os.accent() : INK, W - 200); u.text(rank(r), X + W - 182, at + 5, role(r)); u.text(L("ур. ", "lv ") + c.getIntOr("l", 1), X + W - 118, at + 5, DIM); int bx = X + W - 6;
                if (!id.equals(me) && my > r) { boolean s = sure("kick" + id); bx -= 22; if (u.button(s ? "?" : "×", bx, at + 1, 20, 15, true, s)) { if (s) Os.send("w.kick", "id", id); else ask("kick" + id); } if (boss) { boolean q = sure("lead" + id); bx -= 22; if (u.button(q ? "?" : "▲", bx, at + 1, 20, 15, true, q)) { if (r == War.CITIZEN) Os.send("w.role", "id", id, "r", War.OFFICER); else if (q) Os.send("w.role", "id", id, "r", War.LEADER); else ask("lead" + id); } if (r == War.OFFICER) { bx -= 22; if (u.button("▼", bx, at + 1, 20, 15)) Os.send("w.role", "id", id, "r", War.CITIZEN); } } } at += 18;
            } u.rolled();
        }
        private void stores(Ui u, int X, int y, int W, int H) {
            List<CompoundTag> l = Lands.list(Lands.home(), "store"); int f = u.wrap(L("Области каждые ", "Every ") + Lands.home().getIntOr("every", 10) + L(" мин кладут сюда товар. Офицер забирает его, стоя у любого своего штандарта.", " min the regions put goods here. An officer takes them at any of your standards."), X, y, W, DIM) + 4; if (l.isEmpty()) { u.mid(L("Склад пуст", "The stores are empty"), X, y + H / 2, W, DIM); return; }
            int cols = Math.max(2, W / 100), cw = W / cols, o = u.roll("store", X, y + f, W, H - f, (l.size() + cols - 1) / cols * 40), i = 0; for (CompoundTag c : l) { int x = X + i % cols * cw, q = y + f + i / cols * 40 - o; i++; String id = c.getStringOr("i", ""); u.soft(x, q, cw - 4, 37, CARD); u.item(Lands.stack(id), x + 4, q + 4); u.text(Lands.name(id), x + 24, q + 4, INK, cw - 30); u.text("×" + c.getIntOr("n", 0), x + 24, q + 14, AMBER); if (u.button(L("Взять 16", "Take 16"), x + 24, q + 23, cw - 32, 12, Lands.role() >= War.OFFICER, false)) Os.send("w.take", "item", id, "n", 16); } u.rolled();
        }
        private void rule(Ui u, Lands.Nation n, int X, int y, int W) {
            if (!of.equals(n.id())) { of = n.id(); motto.set(n.motto()); join = n.join(); tax = Lands.home().getIntOr("tax", 5) / 30f; } u.text(L("Девиз", "Motto"), X, y + 4, DIM); u.field(motto, X + 48, y, W - 48, 16); y += 22; u.text(L("Кого принимать", "Who may join"), X, y + 4, DIM); join = u.tabs(new String[]{L("Всех", "Anybody"), L("По заявке", "On request"), L("Никого", "Nobody")}, join, X + 86, y, W - 86, 15); y += 22;
            u.text(L("Налог с продаж граждан: ", "Tax on what citizens sell: ") + Math.round(tax * 30) + "%", X, y, DIM); y += 11; tax = u.slide("tax", tax, X, y, W); y += 18; if (u.button(L("Взять флаг моего бойца", "Take my soldier's flag"), X, y, 150, 16)) Os.send("w.flag"); if (u.button(L("Сохранить", "Save"), X + W - 90, y, 90, 16, true, true)) { Os.send("w.set", "motto", motto.get(), "tax", Math.round(tax * 30), "join", join); Os.note(L("Сохранено", "Saved")); } y += 22;
            u.wrap(L("Передать страну: «Люди» → ▲ у офицера. Война и союзы: «Договоры». Война начинается не сразу, чтобы враг успел собраться.", "To hand the country over: People, ▲ at an officer. War and alliances: Treaties. A war does not begin at once, so that the enemy can gather."), X, y, W, 0xFF6F807A);
        }
    }

    // ================================================================== the market
    public static final class Trade extends App {
        private static String on = ""; private static int many = 16; private final Field to = new Field(L("Игрок", "Player"), 16), sum = new Field("100", 9); private boolean paying; private int tick;
        public Trade() { wide = 360; high = 226; Lands.ask("market"); }
        @Override public void tick() { if (++tick % 40 == 0) Lands.ask("market"); }
        @Override public boolean key(net.minecraft.client.input.KeyEvent e) { return false; }
        private static int have(String id) { var p = Minecraft.getInstance().player; var s = Lands.stack(id); int n = 0; for (int i = 0; i < 36; i++) { var q = p.getInventory().getItem(i); if (q.is(s.getItem()) && q.getComponentsPatch().isEmpty()) n += q.getCount(); } return n; }
        private static double price(CompoundTag c, double stock) { return c.getFloatOr("base", 1) * Math.max(0.3, Math.min(3.5, Math.pow(c.getIntOr("us", 1) / Math.max(1, stock), 0.6))); }
        private static long sum(CompoundTag c, int n, boolean buy) { double s = c.getFloatOr("s", 1), m = 0; for (int i = 0; i < n; i++) m += price(c, buy ? s - i : s + i + 1) * (buy ? 1.12 : 0.88); return Math.max(1, buy ? (long) Math.ceil(m) : (long) Math.floor(m)); }
        @Override
        public void frame(Ui u) {
            List<CompoundTag> l = Lands.list(Lands.market, "list"); if (Lands.marketAt == 0) { u.mid(L("Связь с биржей…", "Calling the market…"), u.x, u.y + u.h / 2, u.w, DIM); return; } if (!Lands.market.getBooleanOr("on", true) || l.isEmpty()) { u.mid(L("Биржа закрыта", "The market is closed"), u.x, u.y + u.h / 2, u.w, DIM); return; }
            CompoundTag c = null; for (CompoundTag q : l) if (q.getStringOr("i", "").equals(on)) c = q; if (c == null) { c = l.get(0); on = c.getStringOr("i", ""); } int side = Math.min(150, u.w * 2 / 5), X = u.x + side + 6, W = u.w - side - 10, y = u.y + 4; long money = Lands.mine.getLongOr("money", 0); String shock = Lands.market.getStringOr("shock", "");
            u.box(u.x, u.y, side, u.h, 0xFF101617); int o = u.roll("goods", u.x, u.y, side, u.h, l.size() * 20), at = u.y - o;
            for (CompoundTag q : l) { String id = q.getStringOr("i", ""); boolean me = q == c; if (me) { u.box(u.x, at, side, 20, 0xFF22312F); u.box(u.x, at, 2, 20, Os.accent()); } else if (u.in(u.x, at, side, 20)) u.box(u.x, at, side, 20, 0xFF182022); u.item(Lands.stack(id), u.x + 4, at + 2); float k = q.getFloatOr("p", 1) / q.getFloatOr("base", 1) - 1; int pc = Math.round(k * 100); u.text(Lands.name(id), u.x + 23, at + 2, INK, side - 26); u.text(Lands.num(Math.round(q.getFloatOr("p", 0))), u.x + 23, at + 11, DIM); u.end((pc > 0 ? "▲" : pc < 0 ? "▼" : "") + Math.abs(pc) + "%", u.x + side - 5, at + 11, pc > 2 ? GREEN : pc < -2 ? RED : DIM); u.spot("good:" + id, u.x, at, side, 20); if (u.tapped(u.x, at, side, 20)) { on = id; } at += 20; } u.rolled();
            u.item(Lands.stack(on), X, y); u.text(Lands.name(on), X + 20, y + 1, INK, W - 100); u.text(L("у тебя ", "you have ") + have(on) + L(", на бирже ", ", on the market ") + (int) c.getFloatOr("s", 0), X + 20, y + 11, DIM, W - 22); u.end(cr(money), u.x + u.w - 5, y + 1, AMBER); y += 24;
            // the price over the last hours
            int gh = Math.max(30, u.h - 128); int[] h = c.getIntArray("h").orElse(new int[0]); float base = c.getFloatOr("base", 1), nowp = c.getFloatOr("p", 1), lo = Math.min(base, nowp), hi = Math.max(base, nowp); for (int v : h) { lo = Math.min(lo, v / 10f); hi = Math.max(hi, v / 10f); } float pad = Math.max(base * 0.08f, (hi - lo) * 0.12f); lo -= pad; hi += pad; u.soft(X, y, W, gh, 0xFF0E1415); int by = y + gh - 1 - (int) ((base - lo) / (hi - lo) * (gh - 2)); for (int i = 0; i < W; i += 6) u.box(X + i, by, 3, 1, 0xFF3C4C4E);
            int m = h.length + 1, last = -1; for (int i = 0; i < W - 2; i++) { int k = Math.min(m - 1, (int) ((long) i * m / Math.max(1, W - 2))); float v = k >= h.length ? nowp : h[k] / 10f; int py = y + gh - 2 - (int) ((v - lo) / (hi - lo) * (gh - 4)), t = last < 0 ? py : Math.min(last, py), b = last < 0 ? py : Math.max(last, py); int col = v >= base ? GREEN : RED; u.box(X + 1 + i, py, 1, y + gh - 1 - py, fade(col, 0x28)); u.box(X + 1 + i, t, 1, b - t + 1, col); last = py; }
            u.text(Lands.num(Math.round(nowp)) + L(" кр", " cr"), X + 4, y + 3, nowp >= base ? GREEN : RED); u.end(L("обычно ", "usually ") + Lands.num(Math.round(base)), X + W - 4, y + 3, 0xFF6F807A); if (on.equals(shock)) u.text(Lands.market.getFloatOr("sf", 1) < 1 ? L("дефицит!", "short!") : L("завоз!", "plenty!"), X + 4, y + 13, AMBER); y += gh + 4;
            if (paying) { u.text(L("Перевести деньги игроку", "Send money to a player"), X, y, DIM); y += 11; u.field(to, X, y, W - 74, 16); u.field(sum, X + W - 70, y, 70, 16); y += 20; long v = number(sum); if (u.button(L("Отправить ", "Send ") + cr(v), X, y, W - 56, 16, v > 0 && v <= money && !to.get().isBlank(), true)) { Os.send("w.pay", "to", to.get(), "n", v); paying = false; } if (u.button(L("Назад", "Back"), X + W - 52, y, 52, 16)) paying = false; return; }
            int[] q = {1, 16, 64, 256}; String[] t = {"1", "16", "64", "256"}; int k = 0; for (int i = 0; i < 4; i++) if (q[i] == many) k = i; k = u.tabs(t, k, X, y, W, 14); many = q[k]; y += 18; int got = Math.min(many, have(on)); long in = Math.round(sum(c, Math.max(1, got), false) * (1 + Lands.market.getFloatOr("bonus", 0))), out = sum(c, many, true); CompoundTag a = Lands.home(); int tax = Lands.me.isEmpty() ? 0 : a.getIntOr("tax", 0);
            if (u.button(L("Продать ", "Sell ") + (got > 0 ? got + ": +" + Lands.num(in - in * tax / 100) : ""), X, y, W / 2 - 2, 18, got > 0, true)) Os.send("w.sell", "i", on, "n", many); if (u.button(L("Купить ", "Buy ") + many + ": −" + Lands.num(out), X + W / 2 + 2, y, W / 2 - 2, 18, money >= sum(c, 1, true) && c.getFloatOr("s", 0) > 2, false)) Os.send("w.buy", "i", on, "n", many); y += 22;
            u.text(tax > 0 ? L("Налог твоей страны: ", "Tax of your country: ") + tax + "%" : "", X, y + 4, 0xFF6F807A, W - 90); if (u.button(L("Перевести", "Send money"), X + W - 82, y, 82, 15)) paying = true;
        }
    }

    // ================================================================== contracts
    public static final class Tasks extends App {
        private int tick; public Tasks() { wide = 320; high = 206; Lands.ask("jobs"); }
        @Override public void tick() { if (++tick % 30 == 0) Lands.ask("jobs"); }
        private static String title(CompoundTag c) { int n = c.getIntOr("n", 1); return switch (c.getStringOr("k", "")) { case "sell" -> L("Сдать на биржу: ", "Deliver to the market: ") + Lands.name(c.getStringOr("i", "")) + " ×" + n; case "drive" -> L("Проехать за рулём ", "Drive ") + n + L(" км", " km"); case "ore" -> L("Добыть руды боксита, титана или вольфрама: ", "Mine bauxite, titanium or tungsten ore: ") + n; case "raid" -> L("Уничтожить наёмников: ", "Destroy raiders: ") + n; case "fuel" -> L("Заправить технику канистрой: ", "Refuel vehicles from canisters: ") + n; case "fish" -> L("Поймать тралом с траулера: ", "Catch with a trawler's net: ") + n; case "photo" -> L("Отправить фото в общий чат", "Send a photo to the open chat"); default -> L("Занять или захватить область", "Claim or capture a region"); }; }
        private static String icon(String k) { return switch (k) { case "drive" -> "fleet"; case "raid" -> "strike"; case "photo" -> "photo"; case "take" -> "front"; default -> "market"; }; }
        private static String sign(CompoundTag c) { return switch (c.getStringOr("k", "")) { case "sell" -> c.getStringOr("i", ""); case "ore" -> "titanium_ore"; case "fuel" -> "can_diesel"; case "fish" -> "minecraft:cod"; default -> ""; }; }
        @Override
        public void frame(Ui u) {
            if (Lands.mineAt == 0) { u.mid(L("Связь со штабом…", "Calling headquarters…"), u.x, u.y + u.h / 2, u.w, DIM); return; } int X = u.x + 5, W = u.w - 10, y = u.y + 5; CompoundTag m = Lands.mine; int lv = m.getIntOr("level", 1), xp = m.getIntOr("xp", 0), a = m.getIntOr("from", 0), b = m.getIntOr("to", 0);
            u.soft(X, y, 26, 26, mix(CARD2, AMBER, 0.35f)); u.big("" + lv, X + 13 - (int) (u.font.width("" + lv) * 0.8f), y + 7, 1.6f, 0xFFFFE9B0); u.text(L("Уровень ", "Level ") + lv + L("  ·  областей взято ", "  ·  regions taken ") + m.getIntOr("taken", 0), X + 32, y + 1, INK, W - 110); u.end(cr(m.getLongOr("money", 0)), X + W, y + 1, AMBER); u.box(X + 32, y + 13, W - 32, 5, 0xFF2A3638); u.box(X + 32, y + 13, b <= a ? W - 32 : (int) ((W - 32L) * (xp - a) / (b - a)), 5, AMBER); u.text(b == 0 ? L("высший уровень", "the highest level") : Lands.num(xp) + " / " + Lands.num(b), X + 32, y + 20, DIM); if (m.getBooleanOr("bonus", false)) u.end(L("награды ×1,5", "rewards ×1.5"), X + W, y + 20, GREEN); y += 34;
            List<CompoundTag> l = Lands.list(m, "jobs"); if (l.isEmpty()) { u.mid(L("Контракты выключены", "Contracts are switched off"), X, y + 30, W, DIM); return; } int hh = Math.min(48, (u.y + u.h - y - 12) / 3), i = 0;
            for (CompoundTag c : l) {
                int n = c.getIntOr("n", 1), h = c.getIntOr("h", 0), k = i++; boolean done = h >= n; u.soft(X, y, W, hh - 4, done ? 0xFF1C3A2C : CARD); String s = sign(c); if (s.isEmpty()) u.icon(icon(c.getStringOr("k", "")), X + 6, y + (hh - 4) / 2 - 9, 18); else u.item(Lands.stack(s), X + 7, y + (hh - 4) / 2 - 8); u.text(title(c), X + 30, y + 5, INK, W - 104); u.text(cr(c.getIntOr("m", 0)) + "  +" + c.getIntOr("x", 0) + L(" опыта", " xp"), X + 30, y + 16, AMBER, W - 104); if (hh > 38) { u.box(X + 30, y + hh - 13, W - 108, 4, 0xFF2A3638); u.box(X + 30, y + hh - 13, (W - 108) * h / n, 4, done ? GREEN : Os.accent()); } u.end(h + " / " + n, X + W - 5, y + 5, done ? GREEN : DIM);
                if (done) { if (u.button(L("Забрать", "Take"), X + W - 64, y + hh - 23, 60, 15, true, true)) Os.send("w.job", "i", k); } else if (u.button(L("Сменить", "Change"), X + W - 64, y + hh - 23, 60, 15)) Os.send("w.job", "i", k, "skip", true); y += hh;
            }
            if (u.y + u.h - y > 10) u.text(L("Опыт открывает наборы в «Китах»", "Experience opens what is in Kits"), X, y, 0xFF6F807A, W);
        }
    }

    // ================================================================== kits, thanks and camouflage
    public static final class Kits extends App {
        private static int tab; private String open = ""; private int tick; private final Field code = new Field(L("Промокод", "Promo code"), 24); private static String camo = "carbon"; private static final Map<String, Identifier> SWATCH = new HashMap<>();
        public Kits() { wide = 350; high = 220; Lands.ask("kits"); }
        @Override public void tick() { if (++tick % 40 == 0) Lands.ask("kits"); }
        private static Identifier swatch(String c) { return SWATCH.computeIfAbsent(c, k -> { Identifier i = com.monolith.f35b.MonolithF35B.id("os_swatch_" + k); int w = 64, h = 36; int[] p = Paint.swatch(k, w, h); NativeImage im = new NativeImage(w, h, false); for (int q = 0; q < p.length; q++) im.setPixel(q % w, q / w, 0xFF000000 | p[q]); Minecraft.getInstance().getTextureManager().register(i, new DynamicTexture(() -> "monolith swatch", im)); return i; }); }
        private static CompoundTag tier(String id) { for (CompoundTag c : Lands.list(Lands.mine, "tiers")) if (c.getStringOr("id", "").equals(id)) return c; return null; }
        @Override
        public void frame(Ui u) {
            if (Lands.mineAt == 0) { u.mid(L("Связь со складом…", "Calling the stores…"), u.x, u.y + u.h / 2, u.w, DIM); return; } int X = u.x + 4, W = u.w - 8, y = u.y + 20, H = u.h - 22; tab = u.tabs(new String[]{L("Наборы", "Kits"), L("Статус", "Status"), L("Камуфляж", "Camouflage")}, tab, X, u.y + 2, W, 15); if (tab == 0) kits(u, X, y, W, H); else if (tab == 1) status(u, X, y, W, H); else paints(u, X, y, W, H);
        }
        private void kits(Ui u, int X, int y, int W, int H) {
            List<CompoundTag> l = Lands.list(Lands.mine, "kits"); int cols = W > 330 ? 2 : W > 230 ? 2 : 1, cw = W / cols, all = 0; for (int i = 0; i < l.size(); i += cols) { boolean o = false; for (int j = i; j < Math.min(l.size(), i + cols); j++) o |= l.get(j).getStringOr("id", "").equals(open); all += o ? 78 : 42; } int o = u.roll("kits", X, y, W, H, all), at = y - o, rowh = 42;
            for (int i = 0; i < l.size(); i++) {
                CompoundTag c = l.get(i); if (i % cols == 0) { if (i > 0) at += rowh; rowh = 42; for (int j = i; j < Math.min(l.size(), i + cols); j++) if (l.get(j).getStringOr("id", "").equals(open)) rowh = 78; } int x = X + i % cols * cw, w = cw - 4; String id = c.getStringOr("id", ""), t = c.getStringOr("tier", ""); boolean may = c.getBooleanOr("may", false), me = id.equals(open); long in = c.getLongOr("in", 0) < 0 ? -1 : Math.max(0, c.getLongOr("in", 0) - (System.currentTimeMillis() - Lands.mineAt)); CompoundTag q = t.isEmpty() ? null : tier(t);
                u.soft(x, at, w, me ? 75 : 39, may ? CARD : 0xFF171E20); u.item(Lands.stack(c.getStringOr("icon", "")), x + 5, at + 6); u.text(L(c.getStringOr("ru", ""), c.getStringOr("en", "")), x + 26, at + 5, may ? q == null ? INK : q.getIntOr("c", INK) : DIM, w - 30); String s = !may ? q == null ? L("нужен уровень ", "needs level ") + c.getIntOr("l", 1) : L("статус ", "status ") + L(q.getStringOr("ru", ""), q.getStringOr("en", "")) : in < 0 ? L("уже получен", "taken already") : in > 0 ? L("через ", "in ") + Lands.span(in) : L("готов", "ready"); u.text(s, x + 26, at + 15, may && in == 0 ? GREEN : 0xFF7C8C86, w - 30);
                if (u.button(L("Взять", "Take"), x + w - 52, at + 24, 48, 13, may && in == 0, true)) Os.send("w.kit", "id", id); if (u.button(me ? L("Скрыть", "Hide") : L("Что внутри", "Inside"), x + 5, at + 24, 66, 13)) open = me ? "" : id; if (me) { int ix = x + 5; for (CompoundTag k : Lands.list(c, "items")) { if (ix + 18 > x + w) break; u.item(Lands.stack(k.getStringOr("i", "")), ix, at + 42); u.g.renderItemDecorations(u.font, Lands.stack(k.getStringOr("i", "")), ix, at + 42, "" + k.getIntOr("n", 1)); if (u.in(ix, at + 42, 18, 18)) u.text(Lands.name(k.getStringOr("i", "")), x + 5, at + 63, DIM, w - 10); ix += 20; } }
            } u.rolled();
        }
        private void status(Ui u, int X, int y, int W, int H) {
            CompoundTag m = Lands.mine, mine = tier(m.getStringOr("tier", "")); String site = m.getStringOr("site", ""); List<CompoundTag> l = Lands.list(m, "tiers"); boolean goal = m.contains("goal"); int cw = W - 4, all = 24 + (goal ? 30 : 0) + 22 + 24; for (CompoundTag c : l) all += 20 + u.lines(L(c.getStringOr("aru", ""), c.getStringOr("aen", "")), cw - 14) * 10; int o = u.roll("status", X, y, W, H, all), at = y - o; long until = m.getLongOr("until", 0);
            if (mine != null) { u.soft(X, at, cw, 20, mix(CARD, mine.getIntOr("c", INK), 0.25f)); u.text(mine.getStringOr("star", "") + "  " + L(mine.getStringOr("ru", ""), mine.getStringOr("en", "")), X + 6, at + 6, mine.getIntOr("c", INK)); u.end(until == 0 ? L("навсегда", "for ever") : L("ещё ", "") + Lands.span(until - m.getLongOr("nowms", 0)) + L("", " left"), X + cw - 6, at + 6, DIM); } else { u.soft(X, at, cw, 20, CARD); u.text(L("Статуса нет. В бою все равны, статус даёт вид и удобства.", "No status. It gives looks and comfort; in a fight all are equal."), X + 6, at + 6, DIM, cw - 12); } at += 24;
            if (goal) { double need = m.getDoubleOr("need", 1), have = m.getDoubleOr("have", 0); u.text(m.getStringOr("goal", ""), X + 2, at, AMBER, cw - 110); u.end(Lands.num((long) have) + " / " + Lands.num((long) need) + " " + m.getStringOr("unit", ""), X + cw - 2, at, INK); u.box(X, at + 11, cw, 6, 0xFF2A3638); u.box(X, at + 11, (int) (cw * Math.min(1, have / need)), 6, AMBER); u.text(L("Соберём, и у всех награды ×1,5 на ", "When it is reached: rewards ×1.5 for everybody, ") + m.getIntOr("gh", 3) + L(" ч", " h"), X + 2, at + 19, 0xFF6F807A, cw); at += 30; }
            u.field(code, X, at, cw - 76, 16); if (u.button(L("Ввести", "Enter"), X + cw - 72, at, 72, 16, !code.get().isBlank(), true)) { Os.send("w.promo", "code", code.get()); code.set(""); } at += 22;
            for (CompoundTag c : l) { String a = L(c.getStringOr("aru", ""), c.getStringOr("aen", "")), p = c.getStringOr("price", ""); int h = 17 + u.lines(a, cw - 14) * 10; u.soft(X, at, cw, h, CARD); u.box(X, at + 1, 2, h - 2, c.getIntOr("c", INK)); u.text(c.getStringOr("star", "") + "  " + L(c.getStringOr("ru", ""), c.getStringOr("en", "")), X + 7, at + 4, c.getIntOr("c", INK)); u.end(p.isEmpty() ? L("цена на сайте", "price on the site") : p, X + cw - 5, at + 4, DIM); u.wrap(a, X + 7, at + 15, cw - 14, INK); at += h + 3; }
            if (u.button(L("Открыть сайт", "Open the site"), X, at + 2, 100, 16, site.startsWith("https://") || site.startsWith("http://"), false)) ConfirmLinkScreen.confirmLinkNow(Minecraft.getInstance().screen, site, true); if (Lands.perk("salute") && u.button(L("Салют", "Salute"), X + 104, at + 2, 60, 16)) Os.send("w.salute"); if (mine != null) { boolean plain = m.getBooleanOr("plain", false), s = u.check(L("Показывать статус", "Show my status"), !plain, X + 172, at + 5); if (s == plain) { m.putBoolean("plain", !s); Os.send("w.plain", "on", !s); } } u.rolled();
        }
        private void paints(Ui u, int X, int y, int W, int H) {
            List<String> may = Lands.words(Lands.mine, "camos"); int cols = Camo.EXTRA.size() > 6 ? 4 : 3, rows = (Camo.EXTRA.size() + cols - 1) / cols, cw = W / cols, ch = Math.min(52, (H - 34) / rows); int i = 0; for (String c : Camo.EXTRA) { int x = X + i % cols * cw, q = y + i / cols * ch; i++; boolean ok = may.contains(c); u.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, swatch(c), x, q, 0f, 0f, cw - 4, ch - 14, 64, 36, 64, 36); if (!ok) u.box(x, q, cw - 4, ch - 14, 0x90101416); if (c.equals(camo)) u.frame(x - 1, q - 1, cw - 2, ch - 12, Os.accent()); u.text(Component.translatable("look.monolith_f35b.camo_" + c).getString() + (ok ? "" : L(" · закрыт", " · locked")), x + 1, q + ch - 12, ok ? INK : DIM, cw - 6); u.spot("camo:" + c, x, q, cw - 4, ch - 14); if (u.tapped(x, q, cw - 4, ch - 2)) camo = c; } y += ch * rows + 2; boolean ok = may.contains(camo);
            if (u.button(L("На машину рядом", "On the vehicle here"), X, y, W / 2 - 2, 16, ok, true)) Os.send("w.paint", "camo", camo, "all", false); if (u.button(L("На всю мою технику", "On all I have"), X + W / 2 + 2, y, W / 2 - 2, 16, ok, false)) Os.send("w.paint", "camo", camo, "all", true); u.text(L("Садись за руль или встань рядом со своей техникой", "Take the wheel or stand beside your own vehicle"), X, y + 20, 0xFF6F807A, W);
        }
    }

    // ================================================================== the officer on duty
    public static final class Officer extends App {
        private final Field ask = new Field(L("Спроси дежурного…", "Ask the duty officer…"), 120); private long sent;
        public Officer() { wide = 320; high = 206; if (Lands.TALK.isEmpty()) Lands.TALK.add(new String[]{"", L("Дежурный слушает. Знаю фронт, цены, рецепты цеха и как всё устроено.", "Duty officer. I know the front, the prices, the recipes and how things work.")}); }
        private void send(String s) { if (s.isBlank() || System.currentTimeMillis() - sent < 400) return; sent = System.currentTimeMillis(); Lands.TALK.add(new String[]{"me", s.strip()}); Lands.talkAt = null; Os.send("w.duty", "q", s); }
        @Override
        public void frame(Ui u) {
            int X = u.x + 5, W = u.w - 10, H = u.h - 40, all = 6; for (String[] t : Lands.TALK) all += u.lines(t[1], W * 4 / 5 - 10) * 10 + 9; int o = u.roll("duty!", u.x, u.y, u.w, H, all), y = u.y + 4 - o + Math.max(0, H - all);
            for (String[] t : Lands.TALK) { boolean me = t[0].equals("me"); int room = W * 4 / 5 - 10, n = u.lines(t[1], room), w = n > 1 ? room + 10 : u.font.width(t[1]) + 10, x = me ? X + W - w : X; if (y + n * 10 + 9 > u.y && y < u.y + H) { u.soft(x, y, w, n * 10 + 6, me ? mix(0xFF1C2A28, Os.accent(), 0.22f) : CARD); u.wrap(t[1], x + 5, y + 4, room, INK); } y += n * 10 + 9; } u.rolled();
            int by = u.y + H + 2; if (Lands.talkAt != null) { int[] a = Lands.talkAt; if (u.button(L("Вести туда", "Lead me there"), X, by, 90, 15, true, true)) { Os.lead(a[0], 64, a[1], L("Дежурный", "Duty officer")); Lands.talkAt = null; } if (u.button(L("На карту", "On the map"), X + 93, by, 70, 15)) { AppsNet.Chart.show(a[0], a[1]); return; } }
            else { String[] q = {L("Кто побеждает?", "Who is winning?"), L("Что продать?", "What to sell?"), L("Где нефть?", "Where is oil?"), L("Когда война?", "When is war?")}; int k = W / 4; for (int i = 0; i < 4; i++) if (u.button(q[i], X + i * k, by, k - 2, 15)) send(q[i]); }
            int fy = u.y + u.h - 19; boolean go = u.field(ask, X, fy, W - 34, 16); if (u.button("►", X + W - 30, fy, 30, 16) || go) { send(ask.get()); ask.set(""); if (go) u.focus = ask; }
        }
    }
    private AppsWar() { }
}
