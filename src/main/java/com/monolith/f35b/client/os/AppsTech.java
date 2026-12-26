package com.monolith.f35b.client.os;

import com.monolith.f35b.client.tech.TechClient;
import com.monolith.f35b.tech.Radar;
import com.monolith.f35b.tech.Tech;
import com.monolith.f35b.tech.Unit;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.AMBER;
import static com.monolith.f35b.client.os.Ui.CARD;
import static com.monolith.f35b.client.os.Ui.CARD2;
import static com.monolith.f35b.client.os.Ui.DIM;
import static com.monolith.f35b.client.os.Ui.GREEN;
import static com.monolith.f35b.client.os.Ui.INK;
import static com.monolith.f35b.client.os.Ui.RED;

/** The programs of a command post: what is joined to the desk, the air picture, the calls for help and the call itself. */
public final class AppsTech {
    private AppsTech() { }

    /** The unit of the open desk as the server last described it; null while nothing is known or there is none. */
    private static CompoundTag unit() { CompoundTag t = TechClient.unit; return t == null || t.getBooleanOr("none", false) ? null : t; }
    private static boolean whole(CompoundTag t) { if (t == null) return false; int[] p = t.getIntArray("parts").orElse(new int[4]); if (p.length < 4) return false; for (int g : p) if (g < 1) return false; return true; }
    /** Says what is missing and returns true when the program cannot work here. */
    private static boolean lacks(Ui u, boolean needWhole) {
        String s = null;
        if (TechClient.desk() == null) s = L("Эта программа работает на столе, рядом с которым стоит системный блок. С карманного компьютера её не запустить.", "This program runs at a desk with a system unit beside it, not on the pocket computer.");
        else if (TechClient.unit == null) s = L("Ищу системный блок…", "Looking for the system unit…");
        else if (unit() == null) s = L("Рядом со столом нет системного блока. Поставь его не дальше двух блоков от стола и вставь в него процессор, память, накопитель и сетевую плату: их делают на станках из микрочипов.", "There is no system unit beside this desk. Put one within two blocks and fit it with a processor, memory, a drive and a network card: they are made on the machines from microchips.");
        else if (needWhole && !whole(unit())) s = L("В системном блоке не хватает частей. Нужны все четыре: процессор, память, накопитель и сетевая плата. Открой блок или программу «Устройства».", "The system unit lacks parts. All four are needed: processor, memory, drive and network card. Open the unit or the Devices program.");
        if (s == null) return false;
        u.wrap(s, u.x + 10, u.y + 12, u.w - 20, DIM);
        return true;
    }
    private static void pollUnit() { if (TechClient.desk() != null) Os.send("unit.poll", "pos", TechClient.desk().asLong()); }
    private static BlockPos unitPos() { CompoundTag t = unit(); return t == null ? null : BlockPos.of(t.getLongOr("pos", 0)); }

    // ------------------------------------------------------------------ what is joined
    public static final class Devices extends App {
        private int tab, tick; private float ring = -1;
        public Devices() { wide = 330; high = 214; pollUnit(); }
        @Override public void tick() { if (++tick % 20 == 0) pollUnit(); }
        @Override
        public void frame(Ui u) {
            if (lacks(u, false)) return;
            CompoundTag t = unit(); BlockPos at = unitPos();
            tab = u.tabs(new String[]{L("Железо", "Hardware"), L("Устройства", "Devices"), L("Тревога", "Alarm")}, tab, u.x + 4, u.y + 3, u.w - 8, 15);
            int X = u.x + 6, Y = u.y + 23, W = u.w - 12, H = u.h - 27;
            boolean mine = t.getBooleanOr("mine", true);
            if (tab == 0) {
                TechClient.hardware(u, t, X, Y, W, at, mine);
                u.wrap(L("Части делают на трёх станках: кристаллизатор растит пластины из кварца, литограф печатает на них микрочипы, монтажный станок ставит чипы на плату.", "The parts come from three machines: the crystal furnace grows wafers from quartz, the lithograph prints microchips on them, the bench puts the chips on a board."), X + 2, Y + 82, W - 4, DIM);
            } else if (tab == 1) TechClient.links(u, t, X, Y, W, H, at);
            else {
                int sirens = 0, sets = 0; ListTag l = t.getListOrEmpty("links"); for (int i = 0; i < l.size(); i++) { String k = l.getCompoundOrEmpty(i).getStringOr("kind", ""); if (k.equals(Unit.SIREN)) sirens++; if (k.equals(Unit.SET)) sets++; }
                boolean auto = t.getBooleanOr("auto", true), hand = t.getBooleanOr("hand", false), wailing = t.getBooleanOr("wailing", false);
                if (ring < 0) ring = (t.getIntOr("ring", 400) - 100) / 540f;
                u.soft(X, Y, W, 60, CARD);
                u.text(L("Сирен подключено: ", "Sirens joined: ") + sirens, X + 6, Y + 5, sirens > 0 ? INK : AMBER); if (wailing) u.end(L("ВОЮТ", "WAILING"), X + W - 6, Y + 5, RED);
                boolean now = u.check(L("Сами, когда радар видит чужого ближе, чем", "By themselves when the radar sees a stranger nearer than"), auto, X + 6, Y + 20);
                float r = u.slide("ring", ring, X + 6, Y + 38, W - 70); int blocks = 100 + Math.round(r * 54) * 10; u.end(blocks + L(" м", " m"), X + W - 6, Y + 40, INK);
                if (!mine) { ring = (t.getIntOr("ring", 400) - 100) / 540f; u.text(L("Чужой блок: только смотреть.", "Not yours: look only."), X + 6, Y + 142, AMBER); }
                else if (now != auto || r != ring && !u.held) { ring = r; Os.send("unit.alarm", "pos", at.asLong(), "auto", now, "ring", blocks); } else ring = r;
                if (u.button(hand ? L("Выключить сирены", "Sirens off") : L("Включить сирены вручную", "Sirens on by hand"), X, Y + 66, W, 18, sirens > 0 && mine, hand)) Os.send("unit.ring", "pos", at.asLong(), "on", !hand);
                u.soft(X, Y + 92, W, 46, CARD);
                u.text(L("Радио и экранов подключено: ", "Radios and screens joined: ") + sets, X + 6, Y + 97, sets > 0 ? INK : AMBER);
                if (u.button(L("Включить все", "All on"), X + 6, Y + 112, (W - 18) / 2, 18, sets > 0 && mine, false)) Os.send("unit.sets", "pos", at.asLong(), "on", true, "s", "");
                if (u.button(L("Выключить все", "All off"), X + 12 + (W - 18) / 2, Y + 112, (W - 18) / 2, 18, sets > 0 && mine, false)) Os.send("unit.sets", "pos", at.asLong(), "on", false, "s", "");
            }
        }
    }

    // ------------------------------------------------------------------ the air picture
    public static final class Scope extends App {
        private static final int[] RANGES = {160, 320, 640};
        private int tick, zoom = 2, seen = -1; private final Map<Integer, ArrayDeque<int[]>> trails = new HashMap<>(); private final Map<Integer, Integer> missed = new HashMap<>();
        public Scope() { wide = 344; high = 226; pollUnit(); TechClient.radar = null; }
        private int refresh() { CompoundTag r = TechClient.radar; return r == null ? 20 : Math.max(5, r.getIntOr("refresh", 20)); }
        @Override public void tick() { if (TechClient.desk() == null) return; if (tick % 40 == 0) pollUnit(); if (tick++ % refresh() == 0) Os.send("radar.poll", "pos", TechClient.desk().asLong()); }
        private void remember(CompoundTag r) {
            int[] id = r.getIntArray("id").orElse(new int[0]), at = r.getIntArray("at").orElse(new int[0]); int keep = Math.max(2, r.getIntOr("trail", 4));
            for (int i = 0; i < id.length && i * 3 + 2 < at.length; i++) { ArrayDeque<int[]> q = trails.computeIfAbsent(id[i], k -> new ArrayDeque<>()); q.addLast(new int[]{at[i * 3], at[i * 3 + 2]}); while (q.size() > keep) q.removeFirst(); missed.put(id[i], 0); }
            for (Integer k : new ArrayList<>(trails.keySet())) { boolean here = false; for (int v : id) if (v == k) { here = true; break; } if (!here && missed.merge(k, 1, Integer::sum) > 3) { trails.remove(k); missed.remove(k); } }
        }
        private static void dot(Ui u, double x, double y, int col) { u.box((int) Math.round(x), (int) Math.round(y), 1, 1, col); }
        private static void ring(Ui u, int cx, int cy, double r, int col) { int n = (int) Math.max(24, r * 3.2); for (int i = 0; i < n; i++) { double a = i * Math.PI * 2 / n; dot(u, cx + Math.cos(a) * r, cy + Math.sin(a) * r, col); } }
        private static String letter(int kind) { return new String[]{L("С", "J"), L("В", "H"), L("Д", "D"), L("Р", "M"), L("Ч", "P")}[Math.max(0, Math.min(4, kind))]; }
        @Override
        public void frame(Ui u) {
            if (lacks(u, true)) return;
            CompoundTag r = TechClient.radar;
            if (r == null || r.getBooleanOr("none", false)) { u.text(L("Жду картинку…", "Waiting for the picture…"), u.x + 10, u.y + 12, DIM); return; }
            if (seen != TechClient.radarNo) { seen = TechClient.radarNo; remember(r); }
            int[] id = r.getIntArray("id").orElse(new int[0]), kind = r.getIntArray("kind").orElse(new int[0]), at = r.getIntArray("at").orElse(new int[0]);
            int side = Math.min(u.h - 24, u.w - 128), R = side / 2 - 2, cx = u.x + 6 + side / 2, cy = u.y + 20 + side / 2, range = RANGES[zoom], eyes = r.getIntOr("eyes", 0);
            u.soft(u.x + 4, u.y + 18, side + 4, side + 4, 0xFF081210);
            for (int k = 1; k <= 4; k++) ring(u, cx, cy, R * k / 4.0, k == 4 ? 0xFF2E6A54 : 0xFF1B4034);
            for (int i = -R; i <= R; i += 3) { dot(u, cx + i, cy, 0xFF17362C); dot(u, cx, cy + i, 0xFF17362C); }
            u.text(L("С", "N"), cx - 2, cy - R - 1, 0xFF3E8A70);
            int ringR = (int) Math.round(Math.min(1.0, r.getIntOr("ring", 400) / (double) range) * R); if (r.getIntOr("sirens", 0) > 0 && r.getBooleanOr("auto", true) && ringR < R) ring(u, cx, cy, ringR, 0xFF7A3A30);
            double sweep = (System.currentTimeMillis() % 4000) / 4000.0 * Math.PI * 2;                       // goes round with the aerial
            if (eyes > 0) for (int i = 0; i < R; i += 2) dot(u, cx + Math.sin(sweep) * i, cy - Math.cos(sweep) * i, 0xFF2FBF8A);
            u.g.enableScissor(u.x + 4, u.y + 18, u.x + 8 + side, u.y + 22 + side);
            List<int[]> rows = new ArrayList<>();
            for (int i = 0; i < id.length && i * 3 + 2 < at.length && i < kind.length; i++) {
                double x = at[i * 3] / 4.0, z = at[i * 3 + 2] / 4.0, far = Math.sqrt(x * x + z * z); int iff = kind[i] >> 4 & 3, col = iff == Radar.FRIEND ? GREEN : iff == Radar.FOE ? RED : AMBER;
                rows.add(new int[]{i, (int) Math.round(far), col});
                if (far > range) continue;
                double sx = cx + x / range * R, sy = cy + z / range * R;
                ArrayDeque<int[]> q = trails.get(id[i]);
                if (q != null) for (int[] p : q) dot(u, cx + p[0] / 4.0 / range * R, cy + p[1] / 4.0 / range * R, Ui.fade(col, 0x70));
                u.box((int) Math.round(sx) - 1, (int) Math.round(sy) - 1, 3, 3, col);
                u.text(letter(kind[i] & 15) + at[i * 3 + 1], (int) Math.round(sx) + 4, (int) Math.round(sy) - 4, col);
            }
            u.g.disableScissor();
            // the edge of the window: how far it looks, what it sees, the sirens
            for (int i = 0; i < RANGES.length; i++) if (u.button(RANGES[i] + L(" м", " m"), u.x + 4 + i * 46, u.y + 3, 44, 13, true, zoom == i)) zoom = i;
            int px = u.x + side + 14, pw = u.w - side - 20, py = u.y + 4;
            boolean wailing = r.getBooleanOr("wailing", false), hand = r.getBooleanOr("hand", false);
            u.text(eyes > 0 ? L("Радаров в сети: ", "Radars on line: ") + eyes : L("Нет радара на связи", "No radar on line"), px, py, eyes > 0 ? INK : RED, pw); py += 11;
            u.text(L("Целей: ", "Targets: ") + id.length + (r.getIntOr("more", 0) > 0 ? " (+" + r.getIntOr("more", 0) + L(" не влезло)", " over)") : ""), px, py, r.getIntOr("more", 0) > 0 ? AMBER : DIM, pw); py += 12;
            if (wailing) { u.soft(px, py, pw, 13, RED); u.mid(L("ВОЗДУШНАЯ ТРЕВОГА", "AIR RAID"), px, py + 3, pw, 0xFF140606); py += 16; }
            rows.sort((a, b) -> Integer.compare(a[1], b[1]));
            int roomY = u.y + u.h - 22 - py, roll = u.roll("blips", px, py, pw, roomY, rows.size() * 20);
            for (int k = 0; k < rows.size(); k++) {
                int i = rows.get(k)[0], y = py + k * 20 - roll; double x = at[i * 3] / 4.0, z = at[i * 3 + 2] / 4.0;
                int bearing = (int) Math.round((Math.toDegrees(Math.atan2(x, -z)) + 360) % 360); String speed = "";
                ArrayDeque<int[]> q = trails.get(id[i]);
                if (q != null && q.size() >= 2) { int[] a = null, b = null; for (int[] p : q) { a = b; b = p; } double d = Math.hypot(b[0] - a[0], b[1] - a[1]) / 4.0; speed = " " + Math.round(d * 20 / refresh() * 3.6) + L(" км/ч", " km/h"); }
                u.soft(px, y, pw - 4, 18, CARD); u.box(px + 3, y + 3, 3, 12, rows.get(k)[2]);
                u.text(new String[]{L("самолёт", "jet"), L("вертолёт", "helicopter"), L("дрон", "drone"), L("ракета", "missile"), L("человек", "man")}[Math.max(0, Math.min(4, kind[i] & 15))], px + 9, y + 1, INK, pw - 60); u.end(rows.get(k)[1] + L(" м", " m"), px + pw - 8, y + 1, INK);
                u.text(bearing + "° ↑" + at[i * 3 + 1] + speed, px + 9, y + 10, DIM, pw - 16);
            }
            u.rolled();
            if (u.button(hand ? L("Сирены: выкл", "Sirens off") : L("Сирены: вкл", "Sirens on"), px, u.y + u.h - 19, pw, 16, r.getIntOr("sirens", 0) > 0, hand) && unitPos() != null) Os.send("unit.ring", "pos", unitPos().asLong(), "on", !hand);
        }
    }

    // ------------------------------------------------------------------ calls
    static final String[] KIND_RU = {"МЕДИК", "ЭВАКУАЦИЯ", "ОГОНЬ", "СНАБЖЕНИЕ", "ТЯГАЧ"}, KIND_EN = {"MEDIC", "PICK-UP", "FIRE", "SUPPLY", "TOW"};
    static final int[] KIND_COL = {0xFFE8605A, 0xFF5AB0E8, 0xFFF0B04A, 0xFF4CD08C, 0xFFB0A0E8};
    private static String age(int s) { return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60; }
    private static int far(CompoundTag c) { var p = Minecraft.getInstance().player; return p == null || !c.getBooleanOr("here", true) ? -1 : (int) Math.round(Math.sqrt(p.distanceToSqr(c.getIntOr("x", 0) + 0.5, c.getIntOr("y", 0), c.getIntOr("z", 0) + 0.5))); }
    private static List<CompoundTag> calls() { List<CompoundTag> o = new ArrayList<>(); CompoundTag t = TechClient.calls; if (t != null) { ListTag l = t.getListOrEmpty("calls"); for (int i = 0; i < l.size(); i++) o.add(l.getCompoundOrEmpty(i)); } return o; }

    /** The desk of whoever runs the calls of his country. */
    public static final class Dispatcher extends App {
        private int tick, chosen = -1;
        public Dispatcher() { wide = 344; high = 226; pollUnit(); Os.send("call.poll"); }
        @Override public void tick() { if (++tick % 20 == 0) { Os.send("call.poll"); if (tick % 60 == 0) pollUnit(); } }
        @Override
        public void frame(Ui u) {
            if (lacks(u, true)) return;
            int keeps = Unit.KEEPS[Math.max(0, Math.min(Tech.TOP, unit().getIntArray("parts").orElse(new int[4])[Tech.SSD]))];
            List<CompoundTag> all = calls(); if (all.size() > keeps) all = all.subList(0, keeps);
            int open = 0, taken = 0; for (CompoundTag c : all) { if (c.getIntOr("state", 0) == 0) open++; if (c.getIntOr("state", 0) == 1) taken++; }
            u.text(L("Новых: ", "New: ") + open + L("   В работе: ", "   Under way: ") + taken + L("   В журнале до ", "   The log keeps ") + keeps, u.x + 6, u.y + 5, open > 0 ? AMBER : DIM);
            int lw = u.w * 54 / 100, X = u.x + 4, Y = u.y + 18, H = u.h - 22;
            int roll = u.roll("calls", X, Y, lw, H, all.size() * 26); CompoundTag pick = null;
            for (int i = 0; i < all.size(); i++) {
                CompoundTag c = all.get(i); int y = Y + i * 26 - roll, k = Math.max(0, Math.min(4, c.getIntOr("kind", 0))), st = c.getIntOr("state", 0); boolean on = c.getIntOr("id", 0) == chosen; if (on) pick = c;
                u.soft(X, y, lw - 4, 24, on ? CARD2 : CARD); u.box(X + 3, y + 3, 3, 18, st == 2 ? 0xFF4A5654 : KIND_COL[k]);
                u.text(L(KIND_RU[k], KIND_EN[k]) + "  " + c.getStringOr("name", ""), X + 10, y + 3, st == 2 ? DIM : INK, lw - 60); u.end(age(c.getIntOr("age", 0)), X + lw - 8, y + 3, DIM);
                u.text(st == 0 ? L("ждёт", "waiting") : st == 1 ? L("идёт ", "coming: ") + c.getStringOr("taker", "") : L("закрыт", "closed"), X + 10, y + 13, st == 0 ? AMBER : st == 1 ? GREEN : DIM, lw - 18);
                u.spot("call:" + c.getIntOr("id", 0), X, y, lw - 4, 24);
                if (u.tapped(X, y, lw - 4, 24)) chosen = c.getIntOr("id", 0);
            }
            u.rolled();
            if (all.isEmpty()) u.wrap(L("Вызовов нет. Игроки зовут из программы «Вызов» на своём КПК; раненый зовёт медика сам.", "No calls. Players call from the Call program of their pocket computer; a man who is down calls a medic by himself."), X + 4, Y + 6, lw - 12, DIM);
            int px = u.x + lw + 6, pw = u.w - lw - 10, py = Y;
            if (pick == null) { u.wrap(L("Выбери вызов слева.", "Choose a call on the left."), px, py + 6, pw, DIM); return; }
            int k = Math.max(0, Math.min(4, pick.getIntOr("kind", 0))), st = pick.getIntOr("state", 0), id = pick.getIntOr("id", 0), cx = pick.getIntOr("x", 0), cz = pick.getIntOr("z", 0);
            u.text(L(KIND_RU[k], KIND_EN[k]), px, py, KIND_COL[k]); u.text(pick.getStringOr("name", ""), px, py + 10, INK, pw);
            u.text(cx + " " + pick.getIntOr("y", 0) + " " + cz + (far(pick) >= 0 ? "  ·  " + far(pick) + L(" м", " m") : ""), px, py + 20, DIM, pw); py += 32;
            if (!pick.getStringOr("text", "").isEmpty()) py += u.wrap("«" + pick.getStringOr("text", "") + "»", px, py, pw, INK) + 4;
            if (st == 2) { u.text(L("Закрыт.", "Closed."), px, py, DIM); return; }
            long desk = TechClient.desk().asLong();
            if (u.button(L("Иду сам", "I go myself"), px, py, pw / 2 - 2, 16, !pick.getBooleanOr("mine", false), false)) Os.send("call.take", "id", id);
            if (u.button(L("Закрыть", "Close"), px + pw / 2 + 2, py, pw / 2 - 2, 16)) Os.send("call.done", "id", id, "pos", desk);
            py += 22; u.text(L("Послать:", "Send:"), px, py, DIM); py += 11;
            ListTag men = TechClient.calls == null ? new ListTag() : TechClient.calls.getListOrEmpty("men"); List<CompoundTag> near = new ArrayList<>();
            for (int i = 0; i < men.size(); i++) { CompoundTag m = men.getCompoundOrEmpty(i); if (!m.getStringOr("name", "").equals(pick.getStringOr("name", ""))) near.add(m); }
            near.sort((a, b) -> Double.compare(Math.hypot(a.getIntOr("x", 0) - cx, a.getIntOr("z", 0) - cz), Math.hypot(b.getIntOr("x", 0) - cx, b.getIntOr("z", 0) - cz)));
            int r2 = u.roll("men", px, py, pw, u.y + u.h - 4 - py, near.size() * 16);
            for (int i = 0; i < near.size(); i++) { CompoundTag m = near.get(i); int y = py + i * 16 - r2; String n = m.getStringOr("name", ""); if (u.button(n + "  " + (int) Math.round(Math.hypot(m.getIntOr("x", 0) - cx, m.getIntOr("z", 0) - cz)) + L(" м", " m"), px, y, pw - 4, 14, true, n.equals(pick.getStringOr("taker", "")))) Os.send("call.send", "id", id, "man", n, "pos", desk); u.spot("send:" + n, px, y, pw - 4, 14); }
            u.rolled();
        }
    }

    /** Anybody's way of asking for help, from the pocket or from a desk. */
    public static final class Call extends App {
        private int tick, kind; private final Ui.Field text = new Ui.Field(L("что случилось (не обязательно)", "what has happened (if you like)"), 80);
        public Call() { wide = 310; high = 210; Os.send("call.poll"); }
        @Override public void tick() { if (++tick % 20 == 0) Os.send("call.poll"); }
        @Override public boolean key(net.minecraft.client.input.KeyEvent e) { return false; }
        @Override
        public void frame(Ui u) {
            int X = u.x + 6, Y = u.y + 5, W = u.w - 12, cols = (W - 16) / 5 >= 60 ? 5 : 3, bw = (W - (cols - 1) * 4) / cols, fy = Y + (4 / cols + 1) * 22 + 3;   // on a narrow screen the five kinds stand in two rows
            for (int i = 0; i < 5; i++) if (u.button(L(KIND_RU[i], KIND_EN[i]), X + i % cols * (bw + 4), Y + i / cols * 22, bw, 20, true, kind == i)) kind = i;
            u.field(text, X, fy, W - 76, 16);
            if (u.button(L("ВЫЗВАТЬ", "CALL"), X + W - 72, fy - 1, 72, 18)) { Os.send("call.new", "kind", kind, "text", text.get()); text.set(""); }
            List<CompoundTag> all = calls(); int y0 = fy + 23, room = u.y + u.h - 4 - y0, n = 0; for (CompoundTag c : all) if (c.getIntOr("state", 0) != 2) n++;
            if (n == 0) { u.wrap(L("Твой вызов услышат все бойцы твоей страны и диспетчер, если он есть. Раненый зовёт медика сам.", "Everybody of your country hears your call, and the dispatcher if there is one. A man who is down calls a medic by himself."), X + 2, y0 + 4, W - 4, DIM); return; }
            int roll = u.roll("mycalls", X, y0, W, room, n * 26), i = 0;
            for (CompoundTag c : all) {
                int st = c.getIntOr("state", 0); if (st == 2) continue;
                int y = y0 + i++ * 26 - roll, k = Math.max(0, Math.min(4, c.getIntOr("kind", 0))), id = c.getIntOr("id", 0); boolean mine = c.getBooleanOr("mine", false);
                u.soft(X, y, W - 4, 24, CARD); u.box(X + 3, y + 3, 3, 18, KIND_COL[k]);
                u.text(L(KIND_RU[k], KIND_EN[k]) + "  " + (mine ? L("мой вызов", "my call") : c.getStringOr("name", "")) + (far(c) >= 0 && !mine ? "  ·  " + far(c) + L(" м", " m") : ""), X + 10, y + 3, INK, W - 100);
                u.text(st == 0 ? L("ждёт ", "waiting ") + age(c.getIntOr("age", 0)) : L("идёт ", "coming: ") + c.getStringOr("taker", ""), X + 10, y + 13, st == 0 ? AMBER : GREEN, W - 100);
                if (mine) { if (u.button(L("Отменить", "Cancel"), X + W - 80, y + 4, 70, 16)) Os.send("call.done", "id", id); }
                else if (u.button(L("Иду", "I go"), X + W - 80, y + 4, 70, 16, st == 0, false)) Os.send("call.take", "id", id);
            }
            u.rolled();
        }
    }
}
