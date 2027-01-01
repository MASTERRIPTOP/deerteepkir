package com.monolith.f35b.client.os;

import com.monolith.f35b.client.mesh.FactoryRenderer;
import com.monolith.f35b.entity.Workshop;
import com.monolith.f35b.os.Media;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** Catalogue, notes, calculator, terminal, settings. */
public final class AppsTools {

    // ================================================================== everything the factory makes, to turn about and read
    public static final class Catalog extends App {
        private static final String[] TABS = {"tanks", "guns", "jets", "helis", "navy", "cars", "drones", "space", "arms", "armor", "parts"};
        private static String chosen = "t90m"; private static int tab = -1; private final Field find = new Field(L("Поиск", "Search"), 30); private double turn = 35;
        public Catalog() { wide = 340; high = 220; }
        private static String name(Workshop.Recipe r) { return new ItemStack(r.item()).getHoverName().getString(); }
        @Override
        public void frame(Ui u) {
            int side = Math.min(132, u.w * 2 / 5), X = u.x, Y = u.y, H = u.h; u.box(X, Y, side, H, 0xFF101617); u.field(find, X + 3, Y + 3, side - 6, 14);
            if (u.button(tab < 0 ? L("Всё", "All") : net.minecraft.network.chat.Component.translatable("gui.monolith_f35b.factory.tab." + TABS[tab]).getString(), X + 3, Y + 19, side - 6, 13)) tab = tab >= TABS.length - 1 ? -1 : tab + 1;
            String f = find.get().toLowerCase(Locale.ROOT); List<Workshop.Recipe> l = new ArrayList<>(); for (var r : Workshop.ALL.values()) if ((tab < 0 || r.tab().equals(TABS[tab])) && (f.isBlank() || name(r).toLowerCase(Locale.ROOT).contains(f))) l.add(r);
            int o = u.roll("cat" + tab, X, Y + 34, side, H - 34, l.size() * 18), y = Y + 34 - o;
            for (var r : l) { if (y > Y + 14 && y < Y + H) { if (r.id().equals(chosen)) { u.box(X, y, side, 18, 0xFF22312F); u.box(X, y, 2, 18, Os.accent()); } else if (u.in(X, y, side, 18)) u.box(X, y, side, 18, 0xFF182022); u.item(new ItemStack(r.item()), X + 4, y + 1); u.text(name(r), X + 23, y + 5, INK, side - 28); if (u.tapped(X, y, side, 18)) chosen = r.id(); } y += 18; }
            u.rolled(); Workshop.Recipe r = Workshop.ALL.get(chosen); if (r == null) { if (!l.isEmpty()) chosen = l.get(0).id(); return; }
            int px = X + side, pw = u.w - side, rows = (r.cost().size() + 2) / 3, vh = H - 32 - rows * 19; u.g.fillGradient(px, Y, px + pw, Y + vh, 0xFF22302F, 0xFF10181A); for (int i = 1; i < 8; i++) u.box(px + pw * i / 8, Y, 1, vh, 0x10A0FFE0); for (int i = 1; i < 5; i++) u.box(px, Y + vh * i / 5, pw, 1, 0x10A0FFE0);
            if (u.live && u.held && u.downX >= px && u.downY < Y + vh) turn += u.dx * 1.2; else turn += 0.35;
            FactoryRenderer.State it = FactoryRenderer.picture(r.id());
            if (it != null && u.y >= 0) { var b = it.box; float wide = b.across(), tall = b.tall() + wide * 0.30f, scale = Math.min((pw - 14) / wide, (vh - 12) / tall); Quaternionf q = new Quaternionf().rotateZ((float) Math.PI).rotateX((float) Math.toRadians(-20)).rotateY((float) Math.toRadians(turn)); Vector3f c = b.middle().rotate(q).negate(); u.g.submitEntityRenderState(it, scale, c, q, null, px + 1, Y + 1, px + pw - 1, Y + vh - 1); }
            u.text(name(r), px + 6, Y + vh + 4, Os.accent(), pw - 50); int s = r.seconds(); u.end((s < 60 ? s + L(" с", " s") : s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60), px + pw - 6, Y + vh + 4, AMBER); u.text(L("Что нужно для сборки:", "It takes:"), px + 6, Y + vh + 16, DIM);
            int i = 0; for (var e : r.cost().entrySet()) { int cx = px + 6 + i % 3 * ((pw - 8) / 3), cy = Y + vh + 27 + i / 3 * 19; ItemStack st = new ItemStack(e.getKey()); u.item(st, cx, cy); u.text("×" + e.getValue(), cx + 18, cy + 5, INK); if (u.in(cx, cy, 40, 17)) u.g.setTooltipForNextFrame(st.getHoverName(), u.mx, u.my); i++; }
        }
    }

    // ================================================================== notes
    public static final class Notes extends App {
        private static String open; private final List<Field> lines = new ArrayList<>(); private final Field title = new Field(L("Название", "Title"), 40); private String was;
        public Notes() { wide = 290; high = 180; }
        private void load() { lines.clear(); title.set(open); was = open; for (String s : Os.set.notes.getOrDefault(open, "").split("\n", -1)) line(lines.size(), s); }
        private Field line(int at, String s) { Field f = new Field("", 200); f.set(s); lines.add(at, f); return f; }
        private void keep() { if (open == null || lines.isEmpty()) return; StringBuilder b = new StringBuilder(); for (Field f : lines) b.append(b.isEmpty() && f == lines.get(0) ? "" : "\n").append(f.get()); String t = title.get().isBlank() ? open : title.get().trim(); if (!t.equals(open)) { Os.set.notes.remove(open); open = t; was = t; } if (!b.toString().equals(Os.set.notes.put(open, b.toString()))) Os.changed(); }
        @Override public void tick() { keep(); } @Override public void closed() { keep(); }
        @Override
        public void frame(Ui u) {
            int side = Math.min(92, u.w / 3), X = u.x, Y = u.y, H = u.h; u.box(X, Y, side, H, 0xFF101617); if (u.button(L("+ Новая", "+ New"), X + 3, Y + 3, side - 6, 14)) { keep(); int n = 1; while (Os.set.notes.containsKey(L("Заметка ", "Note ") + n)) n++; open = L("Заметка ", "Note ") + n; Os.set.notes.put(open, ""); load(); u.focus = lines.get(0); }
            int o = u.roll("notes", X, Y + 20, side, H - 20, Os.set.notes.size() * 15), y = Y + 20 - o; for (String k : List.copyOf(Os.set.notes.keySet())) { if (k.equals(open)) u.box(X, y, side, 15, 0xFF22312F); u.text(k, X + 5, y + 4, INK, side - 8); if (u.tapped(X, y, side, 15)) { keep(); open = k; load(); } y += 15; } u.rolled();
            if (open == null || !Os.set.notes.containsKey(open)) { u.mid(L("Выбери заметку или создай новую", "Pick a note or make a new one"), X + side, Y + H / 2 - 4, u.w - side, DIM); return; } if (!open.equals(was) || lines.isEmpty()) load();
            int nx = X + side, nw = u.w - side; u.box(nx, Y, nw, H, 0xFFF2E6B4); u.field(title, nx + 3, Y + 3, nw - 64, 14); if (u.button(L("Удалить", "Delete"), nx + nw - 58, Y + 3, 55, 14)) { Os.set.notes.remove(open); open = null; lines.clear(); Os.changed(); return; }
            o = u.roll("note", nx, Y + 20, nw, H - 20, lines.size() * 13 + 6); y = Y + 22 - o; int i = 0;
            for (Field f : List.copyOf(lines)) {
                u.box(nx + 4, y + 11, nw - 8, 1, 0x30806020); f.e.setTextColor(0xFF3A3020); f.e.setX(nx + 6); f.e.setY(y + 2); f.e.setWidth(nw - 12); f.e.setFocused(u.focus == f); f.e.render(u.g, u.mx, u.my, u.pt); if (u.tapped(nx + 2, y, nw - 4, 13)) u.focus = f;
                if (f.enter) { f.enter = false; String s = f.get(); int c = Math.min(s.length(), f.e.getCursorPosition()); f.set(s.substring(0, c)); if (lines.size() < 60) { Field n = line(i + 1, s.substring(c)); n.e.moveCursorToStart(false); u.focus = n; } } i++; y += 13;
            }
            u.rolled(); if (y < Y + H && u.tapped(nx, y, nw, Y + H - y)) u.focus = lines.get(lines.size() - 1);
        }
    }

    // ================================================================== calculator, and how far a shell flies
    public static final class Calc extends App {
        private String s = "", res = "";
        public Calc() { wide = 180; high = 190; }
        private static final String[] K = {"C", "(", ")", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "0", ".", "⌫", "="};
        private void put(String k) { switch (k) { case "C" -> { s = ""; res = ""; } case "⌫" -> { if (!s.isEmpty()) s = s.substring(0, s.length() - 1); } case "=" -> { if (!res.isEmpty() && !res.equals("?")) { s = res; } } default -> { if (s.length() < 40) s += k; } } res = s.isEmpty() ? "" : count(s); }
        @Override public boolean key(KeyEvent e) { int k = e.key(); boolean sh = (e.modifiers() & 1) != 0; String p = k >= 320 && k <= 329 ? "" + (k - 320) : k == 48 && sh ? ")" : k == 57 && sh ? "(" : k == 56 && sh ? "×" : k == 61 && sh ? "+" : k >= 48 && k <= 57 ? "" + (k - 48) : k == 46 || k == 330 ? "." : k == 47 || k == 331 ? "÷" : k == 332 ? "×" : k == 45 || k == 333 ? "−" : k == 334 ? "+" : k == 259 ? "⌫" : k == 257 || k == 335 || k == 61 ? "=" : null; if (p == null) return false; put(p); return true; }
        @Override
        public void frame(Ui u) {
            int X = u.x + 5, w = u.w - 10, top = 44; u.soft(X, u.y + 4, w, top - 8, 0xFF9DB89A); String q = s; while (u.font.width(q) > w - 10) q = q.substring(1); u.end(q, X + w - 5, u.y + 8, 0xFF24302A); float k = u.font.width(res) * 1.6f > w - 10 ? 1 : 1.6f; u.big(res, X + w - 5 - (int) (u.font.width(res) * k), u.y + 21, k, 0xFF141C18);
            int cw = w / 4, ch = (u.h - top - 3) / 5; for (int i = 0; i < 20; i++) if (u.button(K[i], X + i % 4 * cw, u.y + top + i / 4 * ch, cw - 2, ch - 2, true, K[i].equals("="))) put(K[i]);
        }
        static String count(String s) { try { P p = new P(s.replace('×', '*').replace('÷', '/').replace('−', '-')); double v = p.sum(); if (p.i < p.s.length() || Double.isNaN(v) || Double.isInfinite(v)) return "?"; if (Math.abs(v) < 1e12 && v == Math.rint(v)) return "" + (long) v; String r = String.format(Locale.ROOT, "%.6f", v); return r.replaceAll("0+$", "").replaceAll("\\.$", ""); } catch (RuntimeException e) { return "?"; } }
        private static final class P { final String s; int i; P(String s) { this.s = s; } boolean is(char c) { if (i < s.length() && s.charAt(i) == c) { i++; return true; } return false; }
            double sum() { double v = mul(); while (true) if (is('+')) v += mul(); else if (is('-')) v -= mul(); else return v; } double mul() { double v = one(); while (true) if (is('*')) v *= one(); else if (is('/')) v /= one(); else if (i < s.length() && s.charAt(i) == '(') v *= one(); else return v; }
            double one() { if (is('-')) return -one(); if (is('(')) { double v = sum(); is(')'); return v; } int a = i; while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++; return Double.parseDouble(s.substring(a, i)); } }
    }

    // ================================================================== terminal
    public static final class Term extends App {
        private static final List<String> OUT = new ArrayList<>(); private final Field in = new Field("", 100); private final List<String> past = new ArrayList<>(); private int back; private long rain;
        public Term() { wide = 310; high = 190; if (OUT.isEmpty()) { say("MONOLITH OS 1.0"); say(L("Набери help — покажу команды", "Type help for the commands")); } }
        private static void say(String s) { OUT.add(s); while (OUT.size() > 200) OUT.remove(0); }
        @Override
        public void frame(Ui u) {
            u.box(u.x, u.y, u.w, u.h, 0xFF070B0A); int G = 0xFF6CF0A4; long left = rain - System.currentTimeMillis();
            if (left > 0) { java.util.Random r = new java.util.Random(7); int n = u.w / 8; for (int i = 0; i < n; i++) { int len = 6 + r.nextInt(14), sp = 30 + r.nextInt(60), at = (int) ((System.currentTimeMillis() / sp + r.nextInt(60)) % (u.h / 9 + len)); for (int k = 0; k < len; k++) { int y = (at - k) * 9; if (y < 0 || y > u.h) continue; char c = (char) (0x410 + Math.floorMod(i * 31 + (at - k) * 17 + (k == 0 ? (int) (System.currentTimeMillis() / 90) : 0), 32)); u.text("" + c, u.x + i * 8 + 2, u.y + y, k == 0 ? 0xFFE8FFF0 : fade(0x4CD88C, Math.max(20, 230 - k * 220 / len))); } } return; }
            int all = 4; for (String s : OUT) all += u.lines(s, u.w - 12) * 10; int o = u.roll("term!", u.x, u.y, u.w, u.h - 17, all), y = u.y + 3 - o; for (String s : OUT) { int h = u.lines(s, u.w - 12) * 10; if (y + h > u.y && y < u.y + u.h) u.wrap(s, u.x + 5, y, u.w - 12, s.startsWith("> ") ? 0xFFE8FFF0 : G); y += h; } u.rolled();
            u.text(">", u.x + 5, u.y + u.h - 12, G); boolean go = u.field(in, u.x + 13, u.y + u.h - 16, u.w - 74, 14); if (u.button("↑", u.x + u.w - 59, u.y + u.h - 16, 15, 14, !past.isEmpty(), false)) { before(1); u.focus = in; } if (u.focus == null && u.tapped(u.x, u.y, u.w, u.h - 18)) u.focus = in; if (u.button("Enter", u.x + u.w - 42, u.y + u.h - 16, 39, 14) || go) { String s = in.get().trim(); in.set(""); u.focus = in; if (!s.isEmpty()) { say("> " + s); past.remove(s); past.add(s); back = 0; try { run(s); } catch (RuntimeException e) { say(L("Не вышло: ", "It failed: ") + s); } } }
        }
        /** What was typed before, one step further back or on. */
        private void before(int by) { back = Math.max(0, Math.min(past.size(), back + by)); in.set(back == 0 ? "" : past.get(past.size() - back)); }
        @Override public boolean key(KeyEvent e) { if (past.isEmpty() || e.key() != 265 && e.key() != 264) return false; before(e.key() == 265 ? 1 : -1); return true; }
        private void run(String line) {
            Minecraft mc = Minecraft.getInstance(); var p = mc.player; String[] w = line.split("\\s+", 2); String a = w.length > 1 ? w[1] : "";
            switch (w[0].toLowerCase(Locale.ROOT)) {
                case "help", "помощь", "команды", "?" -> { for (String l : L("help, помощь: этот список|who, кто: кто на сервере|pos, где: где я|scan, скан: кто рядом, 64 м|money, деньги: сколько крон|go 100 200, маршрут 100 200: вести к X и Z|stop, хватит: убрать маршрут|time, время: который час|ping, связь: задержка|calc 2+2*2, счёт: посчитать|open map, открыть карта: открыть программу|say, скажи: написать в чат|freq 145.5, частота: волна отряда|radio 101.7, радио: включить, без числа выключить|clear, очистить: стереть экран|matrix, матрица: секрет", "help: this list|who: who is online|pos: where I am|scan: who is near, 64 m|money: how many crowns|go 100 200: lead me to X and Z|stop: no route|time: the time|ping: the link|calc 2+2*2: count|open map: start a program|say text: into the chat|freq 145.5: the wave of the squad|radio 101.7: radio, without a number off|clear: wipe|matrix: a secret").split("\\|")) say("  " + l); }
                case "money", "деньги", "баланс" -> say(String.format(Locale.ROOT, "%,d", Lands.money()).replace(',', ' ') + L(" кр", " cr"));
                case "go", "маршрут", "вести" -> { var n = java.util.regex.Pattern.compile("-?\\d+").matcher(a).results().map(r -> Integer.parseInt(r.group())).toList(); if (n.size() < 2) say(L("Напиши два числа: go 100 200", "Two numbers, please: go 100 200")); else { int x = n.get(0), z = n.get(n.size() - 1); Os.lead(x, n.size() > 2 ? n.get(1) : p.getBlockY(), z, x + " " + z); say(L("Веду: ", "The way: ") + x + " " + z + L(", отсюда ", ", from here ") + (int) Math.hypot(x - p.getX(), z - p.getZ()) + L(" м", " m")); } }
                case "stop", "хватит" -> { Os.route = null; say(L("Маршрута нет", "No route")); }
                case "who", "кто" -> { var l = mc.getConnection().getOnlinePlayers(); say(L("На сервере: ", "Online: ") + l.size()); for (var i : l) say("  " + i.getProfile().name() + "  " + i.getLatency() + " ms"); }
                case "pos", "где" -> say(p.getBlockX() + " / " + p.getBlockY() + " / " + p.getBlockZ() + "  " + p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("?"));
                case "scan", "скан" -> { var n = new java.util.TreeMap<String, int[]>(); for (var e : p.level().getEntities(p, p.getBoundingBox().inflate(64), e -> !e.isInvisible() && !(e instanceof net.minecraft.world.entity.player.Player q && (q.isSpectator() || q.isCrouching())))) if (e instanceof net.minecraft.world.entity.LivingEntity || e instanceof com.monolith.f35b.entity.Heavy) { int[] c = n.computeIfAbsent(e.getName().getString(), k -> new int[]{0, 999}); c[0]++; c[1] = Math.min(c[1], (int) e.distanceTo(p)); } if (n.isEmpty()) say(L("Вокруг никого", "Nobody around")); n.forEach((k, v) -> say("  " + k + " ×" + v[0] + L(", ближайший ", ", nearest ") + v[1] + L(" м", " m"))); }
                case "ping", "связь" -> { var i = mc.getConnection().getPlayerInfo(p.getUUID()); say((i == null ? 0 : i.getLatency()) + " ms, " + (Os.hello ? L("сеть МОНОЛИТ на связи", "MONOLITH network is up") : L("сети нет", "no network"))); }
                case "time", "время" -> { long t = p.level().getDayTime() % 24000; say(String.format("%02d:%02d, ", (t / 1000 + 6) % 24, t % 1000 * 60 / 1000) + L("день ", "day ") + (p.level().getDayTime() / 24000 + 1)); }
                case "calc", "счёт", "счет" -> say("= " + Calc.count(a.replace(" ", "").replace(',', '.')));
                case "open", "открыть" -> { String id = null; for (String k : Apps.ALL.keySet()) if (k.equals(a) || Apps.name(k).equalsIgnoreCase(a)) id = k; if (id == null) say(L("Есть: ", "There are: ") + String.join(", ", Apps.seen(false).stream().map(x -> L(x.ru().toLowerCase(Locale.ROOT), x.id())).toList())); else OsScreen.run(id); }
                case "say", "скажи" -> { if (!a.isBlank()) { AppsNet.Chat.open = "all"; AppsNet.Chat.send(a, null); say(L("отправлено", "sent")); } else say(L("Напиши слова: say привет", "Some words, please: say hello")); }
                case "freq", "частота" -> { Os.send("freq", "f", a); say(a.isBlank() ? L("ушёл с частоты", "left the frequency") : "~ " + a); }
                case "radio", "радио" -> { try { if (a.isBlank()) Cast.on(!Cast.on); else { Cast.tune(Double.parseDouble(a.replace(',', '.'))); Cast.on(true); } say(Cast.on ? "♪ " + Cast.freq : L("радио выключено", "the radio is off")); } catch (NumberFormatException e) { say(L("Напиши волну: radio 101.7", "A wave, please: radio 101.7")); } }
                case "clear", "очистить" -> OUT.clear(); case "matrix", "матрица" -> rain = System.currentTimeMillis() + 9000;
                case "sudo" -> say(L("Ты не командир… а может, и командир.", "You are not the commander… or are you.")); case "exit", "выход" -> mc.screen.onClose();
                default -> say(L("Не знаю такой команды: ", "No such command: ") + w[0]);
            }
        }
    }

    // ================================================================== settings
    public static final class Settings extends App {
        private static int tab; private final Field freq = new Field("145.5", 7); private long cache = -1;
        public Settings() { wide = 310; high = 200; freq.set(Os.freq); }
        @Override
        public void frame(Ui u) {
            int X = u.x + 6, w = u.w - 12, y = u.y + 24; tab = u.tabs(new String[]{L("Вид", "Look"), L("Звук", "Sound"), L("Связь", "Network"), L("Память", "Storage")}, tab, X, u.y + 4, w, 15); var s = Os.set;
            if (tab == 0) {
                u.text(L("Цвет", "Colour"), X, y + 3, DIM); for (int i = 0; i < Os.ACCENTS.length; i++) { u.soft(X + 50 + i * 20, y, 16, 14, Os.ACCENTS[i]); if (i == s.accent) u.frame(X + 49 + i * 20, y - 1, 18, 16, INK); u.spot("accent" + i, X + 50 + i * 20, y, 16, 14); boolean shut = i >= Os.FREE && !Lands.accents; if (shut) { u.box(X + 50 + i * 20, y, 16, 14, 0xA0141B1D); u.mid("×", X + 50 + i * 20, y + 3, 16, 0xFFE4ECE8); } if (u.tapped(X + 50 + i * 20, y, 16, 14)) { if (shut) Os.note(L("Этот цвет для поддержавших сервер", "This colour is for supporters")); else { s.accent = i; Os.changed(); } } } y += 22; u.text(L("Обои", "Wallpaper"), X, y, DIM); y += 11;
                String[] n = {"lines", "night", "depot", "ship"}; int cw = Math.min(70, (w - 6) / 4), ch = cw * 9 / 16; for (int i = 0; i < 4; i++) { int x = X + i * (cw + 2); u.image(com.monolith.f35b.MonolithF35B.id("textures/os/wall/" + n[i] + ".png"), x, y, cw, ch); if (s.wall.equals(n[i])) u.frame(x - 1, y - 1, cw + 2, ch + 2, Os.accent()); u.spot("wall:" + n[i], x, y, cw, ch); if (u.tapped(x, y, cw, ch)) { s.wall = n[i]; Os.changed(); } } y += ch + 6; u.wrap(L("Своё фото: «Медиа» → фото → «На рабочий стол»", "Your own photo: Media, a photo, As wallpaper"), X, y, w, DIM);
                y += 24; boolean m = u.check(L("Мини-карта в углу", "The small map in the corner"), s.mini, X, y); if (m != s.mini) { s.mini = m; Os.changed(); } int k = MiniMap.STEPS[Math.floorMod(s.miniStep, MiniMap.STEPS.length)]; if (s.mini && u.button(L("Масштаб 1:", "Scale 1:") + k, X + w - 82, y - 3, 82, 15)) { s.miniStep = (s.miniStep + 1) % MiniMap.STEPS.length; Os.changed(); }
            } else if (tab == 1) {
                u.text(L("Громкость", "Volume"), X, y + 2, DIM); float v = u.slide("svol", Cast.volume, X + 70, y, 120); if (v != Cast.volume) { Cast.volume = v; Os.changed(); } y += 20; boolean b = u.check(L("Звуки системы", "System sounds"), s.sounds, X, y); if (b != s.sounds) { s.sounds = b; Os.changed(); } y += 17; b = u.check(L("Сообщения на экране игры", "Messages on the screen of the game"), s.hudNotes, X, y); if (b != s.hudNotes) { s.hudNotes = b; Os.changed(); } y += 17; b = u.check(L("Стрелка маршрута", "Arrow of the route"), s.hudRoute, X, y); if (b != s.hudRoute) { s.hudRoute = b; Os.changed(); } y += 17; b = u.check(L("Название страны при входе на её землю", "The name of a country on entering its land"), s.hudLand, X, y); if (b != s.hudLand) { s.hudLand = b; Os.changed(); } y += 19; u.wrap(L("Музыка идёт через ползунок «Музыкальные блоки» в настройках звука игры.", "The music follows the Jukebox slider of the game."), X, y, w, DIM);
            } else if (tab == 2) {
                u.text(L("Моя частота", "My frequency"), X, y + 4, DIM); boolean go = u.field(freq, X + 78, y, 56, 15); if (u.button("OK", X + 138, y, 28, 15) || go) Os.send("freq", "f", freq.get()); y += 21; boolean b = u.check(L("Показывать меня своим на карте", "Show me to my mates on the map"), !Os.hidden, X, y); if (b == Os.hidden) { Os.hidden = !b; Os.send("share", "on", b); } y += 17; b = u.check(L("Переводить чат на мой язык", "Translate the chat into my language"), !Os.own, X, y); if (b == Os.own) { Os.own = !b; Os.send("tongue", "on", b); } y += 20;
                u.wrap(Os.freq.isEmpty() ? L("Сейчас ты на общей волне. Возьми с друзьями одну частоту: будет свой чат, общие метки и видно друг друга.", "You are on the open wave. Take one frequency with your friends: a chat of your own, shared marks, and you see each other.") : L("Свои на частоте: ", "Mates on the frequency: ") + (Os.men.isEmpty() ? L("пока только ты", "only you so far") : String.join(", ", Os.men.stream().map(m -> m.getStringOr("n", "?")).toList())), X, y, w, DIM); y += 44; u.text(L("Ты командир сервера: можно писать новости и пускать файлы в эфир.", ""), X, Os.boss ? y : -99, AMBER, w);
            } else {
                if (cache < 0) cache = Store.prune(Long.MAX_VALUE); u.text(L("Скачано с сервера: ", "Taken from the server: ") + (cache >> 20) + L(" МБ", " MB"), X, y + 3, INK); if (u.button(L("Очистить", "Clear"), X + w - 62, y, 62, 15)) { Store.prune(0); cache = -1; } y += 22; u.text(L("Папка для своих файлов:", "The folder for your files:"), X, y, DIM); y += 11; y += u.wrap(Media.root().toAbsolutePath().normalize().toString(), X, y, w, INK) + 5; if (u.button(L("Открыть папку", "Open the folder"), X, y, 100, 15)) try { net.minecraft.util.Util.getPlatform().openPath(Media.root()); } catch (RuntimeException | LinkageError ignored) { } y += 21;
                u.wrap(L("media — музыка, фото, видео для себя. radio и tv — станции для всех, на сервере лежат в его папке monolith.", "media: music, photos and films for yourself. radio and tv: stations for everybody; on a server they lie in its own monolith folder."), X, y, w, DIM);
            }
            u.text("MONOLITH OS 1.0", X, u.y + u.h - 11, 0xFF4A5A5C); if (u.button(L("Все настройки игры", "All settings"), X + w - 124, u.y + u.h - 17, 124, 15)) { Minecraft q = Minecraft.getInstance(); q.setScreen(com.monolith.f35b.client.menu.SetupScreen.at(q.screen, new int[]{2, 4, 5, 0}[tab])); }
        }
    }
    private AppsTools() { }
}
