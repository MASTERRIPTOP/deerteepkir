package com.monolith.f35b.client.os;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The programs that talk to the others: map, chat, vehicles, cameras, news, weather. */
public final class AppsNet {
    static final int[] MARK = {0xFFF0B04A, 0xFFE8605A, 0xFF4CD08C, 0xFF5AA8F4, 0xFFB07CF0, 0xFFF0F0F0, 0xFFE8CF4C, 0xFF50D8D8};
    static String dist(double m) { return m < 1000 ? (int) m + L(" м", " m") : (int) (m / 100) / 10.0 + L(" км", " km"); }
    static String dim() { return Minecraft.getInstance().level.dimension().identifier().toString(); }
    static boolean here(CompoundTag t) { return t.getStringOr("d", "").equals(dim()); }
    static double far(CompoundTag t) { var p = Minecraft.getInstance().player; return Math.hypot(t.getIntOr("x", 0) + 0.5 - p.getX(), t.getIntOr("z", 0) + 0.5 - p.getZ()); }
    static String ago(long time) { long s = Math.max(0, (Cast.now() - time) / 1000); return s < 60 ? L("только что", "just now") : s < 3600 ? s / 60 + L(" мин", " min") : s < 86400 ? s / 3600 + L(" ч", " h") : s / 86400 + L(" дн", " d"); }

    // ================================================================== map
    public static final class Chart extends App {
        static final MapView V = new MapView("os_map");
        private int[] pick; private CompoundTag mark; private final Field name = new Field(L("Название метки", "Name of the mark"), 32); private int colour;
        private int tick;
        public Chart() { wide = 330; high = 220; Lands.ask("front"); }
        @Override public void tick() { if (++tick % 100 == 0 && Os.set.mapLand) Lands.ask("front"); }
        public static void show(double x, double z) { V.look(x, z); OsScreen.run("map"); }

        @Override
        public void frame(Ui u) {
            var p = Minecraft.getInstance().player; int foot = pick != null || mark != null ? 34 : 14; V.land(u, u.x, u.y, u.w, u.h - foot, p.getX(), p.getZ()); int X = V.X, Y = V.Y, w = V.w, h = V.h; double s = V.s, cx = V.cx, cz = V.cz; boolean tools = V.tools(u);
            u.g.enableScissor(X, Y, X + w, Y + h); final double S = s; CompoundTag hit = null; if (Os.set.mapLand && Lands.front.getBooleanOr("on", false)) Lands.draw(u, V, S >= 4, -1);
            for (CompoundTag c : Os.cams) if (here(c)) { int x = sx(X, w, S, c), y = sy(Y, h, S, c); u.soft(x - 4, y - 3, 8, 6, 0xFF2A3638); u.box(x - 2, y - 1, 3, 3, 0xFFFF6A5A); }
            for (CompoundTag c : Os.fleet) if (here(c) && !c.getBooleanOr("dead", false)) { int x = sx(X, w, S, c), y = sy(Y, h, S, c); boolean lost = c.contains("thief") && !c.getBooleanOr("lent", false); u.soft(x - 6, y - 6, 12, 12, lost ? RED : 0xC0202A2C); u.g.pose().pushMatrix(); u.g.pose().translate(x - 5, y - 5); u.g.pose().scale(0.65f, 0.65f); u.item(Os.icon(c.getStringOr("type", "")), 0, 0); u.g.pose().popMatrix(); if (S <= 2) u.g.drawString(u.font, Os.vehicle(c.getStringOr("type", "")), x + 8, y - 4, 0xFFF0F4F0); }
            for (CompoundTag m : Os.marks) if (here(m)) { int x = sx(X, w, S, m), y = sy(Y, h, S, m), c = MARK[m.getIntOr("c", 0) & 7]; for (int i = 0; i < 5; i++) { u.box(x - i, y - 9 + i, i * 2 + 1, 1, c); u.box(x - 4 + i, y - 4 + i, 9 - i * 2, 1, c); } u.box(x - 1, y - 6, 3, 3, 0xFF10181A); if (S <= 8 || m == mark) u.g.drawString(u.font, m.getStringOr("n", ""), x + 7, y - 9, c); if (u.tap && Math.abs(u.mx - x) < 7 && u.my > y - 13 && u.my < y + 5 && !tools) hit = m; }
            for (CompoundTag m : Os.men) if (here(m)) { int x = sx(X, w, S, m), y = sy(Y, h, S, m); arrow(u, x, y, m.getFloatOr("r", 0), 0xFF5AD0F4); u.g.drawString(u.font, m.getStringOr("n", ""), x + 7, y - 4, 0xFFBFEFFF); }
            arrow(u, X + (int) (w / 2.0 + (p.getX() - cx) / S), Y + (int) (h / 2.0 + (p.getZ() - cz) / S), p.getYRot(), Os.accent());
            if (Os.route != null) { int x = X + (int) (w / 2.0 + (Os.route[0] + 0.5 - cx) / S), y = Y + (int) (h / 2.0 + (Os.route[2] + 0.5 - cz) / S), x0 = X + (int) (w / 2.0 + (p.getX() - cx) / S), y0 = Y + (int) (h / 2.0 + (p.getZ() - cz) / S); int n = (int) Math.min(200, Math.hypot(x - x0, y - y0) / 5); for (int i = 0; i <= n; i++) u.box(x0 + (x - x0) * i / Math.max(1, n), y0 + (y - y0) * i / Math.max(1, n), 2, 2, Os.accent()); }
            if (pick != null) { int x = X + (int) (w / 2.0 + (pick[0] + 0.5 - cx) / S), y = Y + (int) (h / 2.0 + (pick[2] + 0.5 - cz) / S); u.box(x - 5, y, 4, 1, AMBER); u.box(x + 2, y, 4, 1, AMBER); u.box(x, y - 5, 1, 4, AMBER); u.box(x, y + 2, 1, 4, AMBER); }
            u.g.disableScissor();
            V.knobs(u); if (Lands.front.getBooleanOr("on", false)) { int bx = X + w - 20, by = Y + 60; if (u.button("", bx, by, 17, 17, true, Os.set.mapLand)) { Os.set.mapLand = !Os.set.mapLand; Os.changed(); } int fc = Os.set.mapLand ? 0xFF0C1412 : INK; u.box(bx + 5, by + 3, 1, 11, fc); u.box(bx + 6, by + 3, 7, 5, fc); }
            if (hit != null) { mark = hit; pick = null; u.tap = false; }
            else if (u.tapped(X, Y, w, h)) { int x = (int) Math.floor(cx + (u.mx - X - w / 2.0) * S), z = (int) Math.floor(cz + (u.my - Y - h / 2.0) * S), y = Minecraft.getInstance().level.hasChunk(x >> 4, z >> 4) ? Minecraft.getInstance().level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) : 64; pick = new int[]{x, y, z}; mark = null; }
            int fy = u.y + u.h - foot; u.box(X, fy, u.w, foot, BACK);
            if (mark != null && Os.marks.stream().noneMatch(m -> m.getLongOr("id", 0) == mark.getLongOr("id", 0))) mark = null;
            if (mark != null) {
                String n = mark.getStringOr("n", ""); u.text(n + (mark.getBooleanOr("all", false) ? " · " + mark.getStringOr("by", "") : ""), X + 4, fy + 4, MARK[mark.getIntOr("c", 0) & 7], u.w - 130); u.end(mark.getIntOr("x", 0) + " / " + mark.getIntOr("z", 0) + "   " + dist(far(mark)), X + u.w - 4, fy + 4, DIM);
                if (u.button(L("Вести", "Lead me"), X + 3, fy + 16, 60, 15)) Os.lead(mark.getIntOr("x", 0), mark.getIntOr("y", 0), mark.getIntOr("z", 0), n.isEmpty() ? L("метка", "mark") : n);
                if (u.button(L("Удалить", "Delete"), X + 66, fy + 16, 60, 15)) { Os.send("unmark", "id", mark.getLongOr("id", 0)); mark = null; } if (u.button("×", X + u.w - 19, fy + 16, 16, 15)) mark = null;
            } else if (pick != null) {
                String at = pick[0] + " / " + pick[2]; u.text(at, X + 4, fy + 4, INK); u.end(dist(Math.hypot(pick[0] + 0.5 - p.getX(), pick[2] + 0.5 - p.getZ())), X + u.w - 4, fy + 4, DIM); int cx0 = X + 10 + u.font.width(at); for (int i = 0; i < 8 && cx0 + i * 11 < X + u.w - 50; i++) { u.soft(cx0 + i * 11, fy + 3, 9, 9, MARK[i]); if (colour == i) u.frame(cx0 + i * 11 - 1, fy + 2, 11, 11, INK); if (u.tapped(cx0 + i * 11, fy + 2, 11, 12)) colour = i; }
                int bw = Math.min(62, (u.w - 100) / 3); u.field(name, X + 3, fy + 16, u.w - bw * 3 - 28, 15); int bx = X + u.w - bw * 3 - 22; String n = name.get().isBlank() ? L("Метка", "Mark") : name.get();
                if (u.button(L("Метка", "Mark"), bx, fy + 16, bw - 2, 15)) put(false, n); if (u.button(L("Своим", "To mates"), bx + bw, fy + 16, bw - 2, 15, !Os.freq.isEmpty(), false)) put(true, n); if (u.button(L("Вести", "Lead me"), bx + bw * 2, fy + 16, bw - 2, 15)) { Os.lead(pick[0], pick[1], pick[2], name.get().isBlank() ? at : n); pick = null; } if (u.button("×", X + u.w - 19, fy + 16, 16, 15)) pick = null;
            } else {
                String c = p.getBlockX() + " / " + p.getBlockY() + " / " + p.getBlockZ(); u.text(c, X + 4, fy + 3, DIM);
                if (Os.route != null) { String r = "→ " + Os.routeName + "  ×"; int rw = u.font.width(r); u.text(r, X + u.w - rw - 5, fy + 3, Os.accent()); if (u.tapped(X + u.w - rw - 8, fy, rw + 8, 14)) Os.route = null; } else u.end(L("нажми на карту", "tap the map"), X + u.w - 4, fy + 3, 0xFF5C6A66);
            }
        }
        private void put(boolean all, String n) { Os.send("mark", "x", pick[0], "y", pick[1], "z", pick[2], "c", colour, "n", n, "all", all); pick = null; name.set(""); }
        private static int sx(int X, int w, double s, CompoundTag t) { return V.x(t); }
        private static int sy(int Y, int h, double s, CompoundTag t) { return V.y(t); }
        static void arrow(Ui u, int x, int y, float yaw, int c) { u.g.pose().pushMatrix(); u.g.pose().translate(x + 0.5f, y + 0.5f); u.g.pose().rotate((float) Math.toRadians(yaw + 180)); for (int i = 0; i < 9; i++) { int k = i / 2 + 1; u.box(-k - 1, -6 + i, k * 2 + 2, 1, 0xFF0C1212); } for (int i = 0; i < 8; i++) { int k = i / 2; u.box(-k, -5 + i, k * 2 + 1, 1, c); } u.g.pose().popMatrix(); }
    }

    // ================================================================== chat
    public static final class Chat extends App {
        public static String open = "all"; static String with = "", withName = "";
        private final Field text = new Field(L("Сообщение…", "Message…"), 240), freq = new Field("145.5", 7); private boolean picking, tuning, saying; private long sos; private List<Path> photos = List.of();
        /** What is being picked: photographs, songs, films; and the songs or films with their names and sizes, read once when the shelf is opened. */
        private int shelf; private record Thing(Path file, String title, String size) { } private List<Thing> things = List.of();
        private void shelve(int n) {
            shelf = Os.clip > 0 ? n : 0; if (shelf == 0) { photos = AppsMedia.files(com.monolith.f35b.os.Media.PICTURE, true); return; }
            List<Thing> l = new ArrayList<>(); for (Path p : AppsMedia.files(shelf == 1 ? com.monolith.f35b.os.Media.SOUND : com.monolith.f35b.os.Media.VIDEO, true)) { long z; try { z = Files.size(p); } catch (java.io.IOException e) { continue; } l.add(new Thing(p, com.monolith.f35b.os.Media.title(p), size(z))); if (l.size() >= 300) break; } things = l;
        }
        static String size(long z) { return z >= 1 << 20 ? String.format(java.util.Locale.ROOT, "%.1f ", z / 1048576f) + L("МБ", "MB") : Math.max(1, z >> 10) + L(" КБ", " KB"); }
        @Override public void closed() { if (VoiceNote.on()) { VoiceNote.cancel(); Os.note(L("Голосовое не отправлено", "The voice message was not sent")); } }
        public Chat() { wide = 330; high = 210; }
        static void write(String uuid, String name) { with = uuid; withName = name; String me = Minecraft.getInstance().player.getStringUUID(); open = UUID.fromString(me).compareTo(UUID.fromString(uuid)) < 0 ? "d:" + me + ":" + uuid : "d:" + uuid + ":" + me; }
        @Override
        public void frame(Ui u) {
            String me = Minecraft.getInstance().player.getStringUUID(); int side = Math.min(104, u.w / 3), X = u.x, Y = u.y, H = u.h; u.box(X, Y, side, H, 0xFF101617); if (OsScreen.watching("chat")) { if (open.equals("!in")) Os.seen(); else Os.read(open); }
            // channels, letters, people
            List<Object[]> rows = new ArrayList<>(); rows.add(new Object[]{"!in", L("Входящие", "Inbox"), null}); rows.add(new Object[]{"all", L("Общий", "Everybody"), null}); if (!Lands.me.isEmpty() && Lands.ALL.containsKey(Lands.me)) rows.add(new Object[]{"c:" + Lands.me, Lands.ALL.get(Lands.me).name(), null}); int fr = rows.size(); rows.add(new Object[]{"f:" + Os.freq, Os.freq.isEmpty() ? L("Частота…", "Frequency…") : L("Частота ", "Freq ") + Os.freq, null}); var known = new java.util.HashSet<String>();
            List<String> keys = new ArrayList<>(Os.CHAT.keySet()); java.util.Collections.reverse(keys); for (String k : keys) if (k.startsWith("d:")) { var l = Os.CHAT.get(k); if (l.isEmpty()) continue; Os.Msg m = l.get(l.size() - 1); String id = m.who.equals(me) ? m.to : m.who, n = m.who.equals(me) ? m.toname : m.by; known.add(id); rows.add(new Object[]{k, id.equals(me) ? L("Мои файлы", "My files") : n, id}); }      // a talk with myself: what I sent to the bot from my telephone
            for (var i : Minecraft.getInstance().getConnection().getOnlinePlayers()) { String id = i.getProfile().id().toString(); if (!id.equals(me) && !known.contains(id)) rows.add(new Object[]{"+" + id, i.getProfile().name(), id}); }
            int o = u.roll("side", X, Y, side, H - 18, rows.size() * 16);
            for (int i = 0; i < rows.size(); i++) {
                Object[] r = rows.get(i); int y = Y + i * 16 - o; String k = (String) r[0], id = (String) r[2]; boolean on = k.equals(open) || id != null && !id.equals(me) && open.contains(id); if (on) u.box(X, y, side, 16, 0xFF22312F); else if (u.in(X, y, side, 16)) u.box(X, y, side, 16, 0xFF182022); if (on) u.box(X, y, 2, 16, Os.accent());
                var info = id == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(UUID.fromString(id)); if (info != null) PlayerFaceRenderer.draw(u.g, info.getSkin(), X + 5, y + 4, 8); else if (id == null && k.startsWith("c:")) Lands.flag(u.g, Lands.me, X + 4, y + 5, 10, 6); else if (id == null) u.text(k.equals("!in") ? "!" : k.equals("all") ? "#" : "~", X + 6, y + 4, k.equals("!in") && Os.news() > 0 ? RED : Os.accent()); else u.text("·", X + 7, y + 4, DIM);
                int f = k.equals("!in") ? Os.news() : Os.FRESH.getOrDefault(k, 0), bw = id != null ? 0 : AppLink.badges(u, k.equals("all") ? AppLink.state.getStringOr("all", "") : k.startsWith("c:") ? AppLink.state.getStringOr("land", "") : "", X + side - 3 - (f > 0 ? 12 : 0), y + 4); u.text((String) r[1], X + 16, y + 4, id != null && info == null ? DIM : INK, side - 20 - bw - (f > 0 ? 12 : 0)); if (f > 0) { u.soft(X + side - 14, y + 3, 10, 10, RED); u.mid("" + f, X + side - 14, y + 4, 10, 0xFFFFFFFF); } u.spot("ch:" + r[1], X, y, side, 16);
                if (u.tapped(X, y, side, 16)) { if (i == fr && Os.freq.isEmpty()) tuning = true; else if (id != null) write(id, (String) r[1]); else { if (k.equals("!in") && !open.equals(k)) inFrom = Os.seenLog; open = k; } u.focus = null; }
            }
            u.rolled(); if (u.button(L("Сменить частоту", "Tune"), X + 3, Y + H - 16, side - 6, 14)) { tuning = !tuning; if (tuning) freq.set(Os.freq); }
            int mx = X + side + 4, mw = u.w - side - 8;
            if (tuning) {
                u.wrap(L("Закрытая частота. Кто знает её номер, тот читает канал, видит твои метки и тебя на карте.", "A closed frequency. Whoever knows the number reads the channel, sees your marks and you on the map."), mx + 4, Y + 10, mw - 8, INK); u.text(L("Частота:", "Frequency:"), mx + 4, Y + 58, DIM);
                boolean go = u.field(freq, mx + 60, Y + 53, 60, 16); if (u.button(L("Настроить", "Tune in"), mx + 124, Y + 53, 62, 16) || go) { Os.send("freq", "f", freq.get()); tuning = false; open = freq.get().isBlank() ? "all" : "f:" + freq.get().replace(',', '.').trim(); }
                boolean s = u.check(L("Показывать меня своим", "Show me to my mates"), !Os.hidden, mx + 4, Y + 78); if (s == Os.hidden) { Os.hidden = !s; Os.send("share", "on", s); } if (!Os.freq.isEmpty() && u.button(L("Уйти с частоты", "Leave it"), mx + 4, Y + 98, 90, 15)) { Os.send("freq", "f", ""); open = "all"; tuning = false; } return;
            }
            if (open.equals("!in")) { inbox(u, mx, mw, Y, H); return; }
            if (open.startsWith("c:") && !open.equals("c:" + Lands.me)) open = "all";
            if (open.startsWith("f:")) { if (Os.freq.isEmpty()) open = "all"; else open = "f:" + Os.freq; }
            List<Os.Msg> l = Os.CHAT.getOrDefault(open, List.of()); int all = 4; for (Os.Msg m : l) all += high(u, m, mw); int area = H - 22; o = u.roll(open + "!", X + side, Y, u.w - side, area, all); int y = Y + 3 - o + Math.max(0, area - all);
            long now = System.currentTimeMillis(); if (l.isEmpty()) u.mid(L("Здесь пока тихо", "Quiet here so far"), mx, Y + area / 2, mw, DIM);
            boolean live = u.live; u.live &= !saying && !picking;                                              // what lies under an open panel does not take its taps
            for (Os.Msg m : l) {
                int hh = high(u, m, mw); if (y + hh > Y && y < Y + area) {
                    boolean mine = m.who.equals(me), bare = m.moves() && m.text.isEmpty() && Stick.of(m).sticker() && !m.sos; int[] mv = Stick.box(m, mw); int room = mw * 4 / 5, tw = Math.min(room, Math.max(Math.max(u.font.width(m.by) + u.font.width(ago(m.time)) + 16 + (m.via.isEmpty() ? 0 : 16) + (m.far.isEmpty() ? 0 : m.far.split(",").length * 15 + 12), m.foreign() ? 118 : 0), Math.max(Math.max(m.moves() ? mv[0] + 8 : m.pic.isEmpty() ? 0 : picW(mw) + 8, m.fk.isEmpty() ? 0 : Math.min(room, 182)), u.lines(m.shown(), room - 8) > 1 ? room : u.font.width(m.shown()) + 8))), x = mine ? mx + mw - tw : mx;
                    u.soft(x, y, tw, bare ? 13 : hh - 3, m.sos ? 0xFF6A2622 : mine ? mix(0xFF1C2A28, Os.accent(), 0.22f) : CARD); int bw = m.via.isEmpty() ? 0 : AppLink.badge(u, m.via, x + 4, y + 2); u.text(m.by, x + 4 + bw, y + 3, mine ? Os.accent() : MARK[Math.floorMod(m.by.hashCode(), 8)], tw - 40 - bw); String t = ago(m.time); u.end(t, x + tw - 4, y + 3, 0xFF73837D); if (!m.far.isEmpty()) { int e = x + tw - 8 - u.font.width(t); e -= AppLink.badges(u, m.far, e, y + 2); u.end("→", e - 2, y + 3, 0xFF73837D); } int ty = y + 13;
                    if (m.moves()) { int px = bare && mine ? x + tw - mv[0] - 2 : x + 4; Stick.draw(u, m, px, ty + 1, mv[0], mv[1]); u.spot("move:" + m.id, px, ty + 1, mv[0], mv[1]); if (u.tapped(px, ty + 1, mv[0], mv[1])) AppsMedia.Look.open(m); ty += mv[1] + 3; }
                    else if (!m.pic.isEmpty()) {                                                                // as wide as the line lets it be: a stamp of a picture shows nobody what was sent. A touch opens it over the whole screen
                        int pw = picW(mw), ph = pw * 9 / 16; Pics.Pic p = Pics.sent(m.pic); u.box(x + 4, ty, pw, ph, 0xFF0A0F10);
                        if (p != null && p.id != null) { if (p.w * 10 > p.h * 13 && p.w * 10 < p.h * 22) u.cover(p.id, p.w, p.h, x + 4, ty, pw, ph); else u.fit(p.id, p.w, p.h, x + 4, ty, pw, ph); u.box(x + 4 + pw - 13, ty + ph - 13, 12, 12, 0xC8101617); u.text("+", x + 4 + pw - 10, ty + ph - 11, INK); }
                        else { float k = Store.progress(m.pic); u.mid(k >= 0 ? L("загрузка ", "loading ") + (int) (k * 100) + "%" : L("загрузка…", "loading…"), x + 4, ty + ph / 2 - 4, pw, DIM); }
                        u.spot("pic:" + m.pic, x + 4, ty, pw, ph); if (p != null && p.id != null && u.tapped(x + 4, ty, pw, ph)) AppsMedia.Look.open(m.pic, m.by); ty += ph + 2;
                    }
                    if (!m.fk.isEmpty()) ty += file(u, m, x + 4, ty, tw - 8);
                    if (!m.text.isEmpty()) ty += u.wrap(m.shown(), x + 4, ty, tw - 8, INK); if (m.foreign()) { String q = !m.tr.isEmpty() ? m.raw ? L("показать перевод", "show the translation") : m.lang.equals("ru") ? L("перевод с русского", "translated from Russian") : L("перевод с английского", "translated from English") : now - m.came < 8000 ? L("перевожу…", "translating…") : ""; u.text(q, x + 4, ty, 0xFF6F9C8C, tw - 8); u.spot("tr:" + m.by, x, y, tw, hh - 3); if (!m.tr.isEmpty() && !u.right && u.tapped(x, y, tw, hh - 3)) m.raw = !m.raw; } if (Os.boss && u.right && u.tapped(x, y, tw, hh - 3)) Os.send("wipe", "id", m.id);
                }
                y += hh;
            }
            u.live = live; u.rolled(); int fy = Y + H - 18;
            if (VoiceNote.on()) speaking(u, mx, fy, mw);
            else {
                boolean go = u.field(text, mx, fy, mw - 124, 16); u.spot("smile", mx + mw - 122, fy, 20, 16); if (u.button("☺", mx + mw - 122, fy, 20, 16, true, saying)) { saying = !saying; picking = false; } boolean sure = System.currentTimeMillis() - sos < 3000;
                String sends = PicUp.progress() >= 0 ? (int) (PicUp.progress() * 100) + "%" : ClipUp.busy() ? ClipUp.percent() + "%" : Os.clip > 0 ? L("Файл", "File") : L("Фото", "Photo");
                if (u.button(sends, mx + mw - 100, fy, 34, 16, true, picking)) { picking = !picking; saying = false; if (picking) shelve(shelf); }
                if (u.button(sure ? L("Да?", "Sure?") : "SOS", mx + mw - 64, fy, 32, 16, true, sure)) { if (sure) { Os.send("sos"); sos = 0; } else sos = System.currentTimeMillis(); }
                // one button for both, as on a telephone: with something written it sends, with nothing written it listens
                if (text.get().isBlank() && Os.clip > 0 && !go) { u.spot("mic", mx + mw - 30, fy, 30, 16); if (u.button("", mx + mw - 30, fy, 30, 16)) { picking = saying = false; VoiceNote.begin(open); } VoiceNote.icon(u, mx + mw - 19, fy + 2, INK); }
                else if (u.button("►", mx + mw - 30, fy, 30, 16) || go) { if (!text.get().isBlank()) { send(text.get(), null); text.set(""); } if (go) u.focus = text; }
            }
            if (saying) {
                u.soft(mx, Y + 4, mw, area - 8, 0xFF101617); u.frame(mx, Y + 4, mw, area - 8, 0xFF33464A); Stick.tab = u.tabs(new String[]{L("Стикеры", "Stickers"), L("Гифки", "GIFs"), L("Фразы", "Phrases")}, Stick.tab, mx + 4, Y + 7, mw - 8, 14); int top = Y + 24, deep = area - 30;
                if (Stick.tab < 2) { if (Stick.shelf(u, Stick.tab == 1, open, mx + 4, top, mw - 8, deep)) saying = false; }
                else {
                    u.text(L("Каждый прочтёт на своём языке", "Everybody reads it in his own language"), mx + 5, top, DIM, mw - 10); int cols = mw > 250 ? 3 : 2, cw = (mw - 8) / cols; o = u.roll("phrases", mx + 2, top + 12, mw - 4, deep - 12, (Phrases.ALL.length + cols - 1) / cols * 17);
                    for (int i = 0; i < Phrases.ALL.length; i++) if (u.button(Phrases.of(i), mx + 4 + i % cols * cw, top + 12 + i / cols * 17 - o, cw - 3, 15)) { send(Phrases.code(i), null); saying = false; } u.rolled();
                }
            }
            if (picking) {
                u.soft(mx, Y + 4, mw, area - 8, 0xFF101617); u.frame(mx, Y + 4, mw, area - 8, 0xFF33464A); int top = Y + 20;
                if (Os.clip > 0) { int n = u.tabs(new String[]{L("Фото", "Photos"), L("Музыка", "Music"), L("Видео", "Films")}, shelf, mx + 4, Y + 7, mw - 8, 14); if (n != shelf) shelve(n); top = Y + 25; }
                else u.text(photos.isEmpty() ? L("Фото нет. Сними что-нибудь камерой.", "No photos. Take some with the camera.") : L("Какое фото отправить?", "Which photo to send?"), mx + 5, Y + 8, INK, mw - 10);
                if (shelf == 0) {
                    if (photos.isEmpty() && Os.clip > 0) u.wrap(L("Фото нет. Сними что-нибудь камерой.", "No photos. Take some with the camera."), mx + 8, top + 6, mw - 16, DIM);
                    int cols = Math.max(1, (mw - 6) / 62); o = u.roll("pics", mx + 2, top, mw - 4, Y + area - 6 - top, (photos.size() + cols - 1) / cols * 38);
                    for (int i = 0; i < photos.size(); i++) { int px = mx + 4 + i % cols * 62, py = top + i / cols * 38 - o; if (py < Y - 20 || py > Y + area) continue; Pics.Pic p = Pics.file(photos.get(i), 160); u.box(px, py, 60, 36, 0xFF0A0F10); if (p.id != null) u.cover(p.id, p.w, p.h, px, py, 60, 36); if (u.tapped(px, py, 60, 36)) { Path f = photos.get(i); picking = false; String to = open, id = with; Store.WORK.execute(() -> { try { byte[] raw = Files.readAllBytes(f), b = Pics.letter(raw, com.monolith.f35b.os.OsServer.BIG, 1600, 86); Minecraft.getInstance().execute(() -> PicUp.send(to, b, raw)); } catch (java.io.IOException | RuntimeException | LinkageError e) { Minecraft.getInstance().execute(() -> Os.note(L("Фото не отправилось", "The photo was not sent"))); } }); } }
                    u.rolled();
                } else {
                    if (things.isEmpty()) u.wrap(shelf == 1 ? L("Песен нет. Скачай их из чата или положи mp3, ogg, wav в папку monolith/media.", "No songs. Download some from a talk, or put mp3, ogg, wav into monolith/media.") : L("Видео нет. Сними ролик камерой КПК.", "No films. Shoot one with the camera."), mx + 8, top + 6, mw - 16, DIM);
                    o = u.roll("things" + shelf, mx + 2, top, mw - 4, Y + area - 6 - top, things.size() * 18);
                    for (int i = 0; i < things.size(); i++) {
                        Thing q = things.get(i); int y0 = top + i * 18 - o; if (y0 < Y - 20 || y0 > Y + area) continue; int zw = u.font.width(q.size); u.soft(mx + 4, y0, mw - 10, 16, u.in(mx + 4, y0, mw - 10, 16) ? 0xFF22312F : CARD); u.text(shelf == 1 ? "♪" : "►", mx + 9, y0 + 4, Os.accent()); u.text(q.title, mx + 21, y0 + 4, INK, mw - 42 - zw); u.end(q.size, mx + mw - 12, y0 + 4, DIM); u.spot("thing:" + q.title, mx + 4, y0, mw - 10, 16);
                        if (u.tapped(mx + 4, y0, mw - 10, 16)) { picking = false; ClipUp.file(open, q.file); }
                    }
                    u.rolled();
                }
            }
        }
        /** The row at the bottom while he speaks: for how long, how loud, let it be, send it. */
        private void speaking(Ui u, int mx, int fy, int mw) {
            int ms = VoiceNote.ms(), w = mw - 98; u.soft(mx, fy, w, 16, 0xFF2A1A1A); if (System.currentTimeMillis() / 500 % 2 == 0 || VoiceNote.full()) u.soft(mx + 5, fy + 5, 6, 6, 0xFFE84A3C); String t = AppsMedia.time(ms) + " / 2:00";
            if (ms == 0 && !com.monolith.f35b.client.voice.Talker.trouble.isEmpty()) u.text(L("Нет микрофона: разреши его лаунчеру", "No microphone: allow it for the launcher"), mx + 15, fy + 4, RED, w - 18);
            else { u.text(t, mx + 15, fy + 4, INK); int bx = mx + 21 + u.font.width(t), bw = Math.max(0, w - (bx - mx) - 6); u.box(bx, fy + 6, bw, 4, 0xFF3A2A2A); u.box(bx, fy + 6, (int) (bw * Math.min(1, com.monolith.f35b.client.voice.Talker.level)), 4, GREEN); }
            if (u.button(L("Отмена", "Cancel"), mx + mw - 96, fy, 52, 16)) VoiceNote.cancel(); else if (u.button("►", mx + mw - 42, fy, 42, 16, true, true)) VoiceNote.send();
        }
        public static void send(String s, byte[] pic) { say(open, s, pic, ""); }
        /** @param ch the talk it goes into, by its key here @param pich a photograph the server has already, by its sum */
        static void say(String ch, String s, byte[] pic, String pich) { say(ch, s, pic, pich, ""); }
        /** A voice, a song or a film the server has already, by its sum. */
        static void clip(String ch, String sum) { say(ch, "", null, "", sum); }
        /** A sticker of the mod ("st" and its name), or one that has been said before, or a GIF ("re" and the sum of its sheet). */
        static void stick(String ch, String key, String what) { say(ch, "", null, "", key + ":" + what); }
        private static void say(String ch, String s, byte[] pic, String pich, String clip) {
            if (ch.equals("!in") || Minecraft.getInstance().player == null) return;
            CompoundTag t = new CompoundTag(); if (clip.startsWith("st:") || clip.startsWith("re:")) t.putString(clip.substring(0, 2), clip.substring(3)); else if (!clip.isEmpty()) t.putString("clip", clip); t.putString("ch", ch.equals("all") ? "all" : ch.startsWith("f:") ? "f" : ch.startsWith("c:") ? "c" : "d"); if (ch.startsWith("d:")) { String me = Minecraft.getInstance().player.getStringUUID(); String[] w = ch.split(":"); t.putString("to", w[1].equals(me) ? w[2] : w[1]); } t.putString("text", s); if (pic != null) t.putByteArray("pic", pic); if (!pich.isEmpty()) t.putString("pich", pich); Os.send("say", t);
        }
        /** How wide a photograph stands in a line of the talk. */
        private static int picW(int mw) { return Math.max(104, Math.min(mw * 4 / 5 - 8, 200)); }
        private long inFrom;
        /** Everything that was said to me, the newest on top: messages, payments, alarms, news. A card is gone in seconds; this is where it can be read afterwards. */
        private void inbox(Ui u, int mx, int mw, int Y, int H) {
            List<Os.Note> l = Os.LOG; int all = 4, pw = Math.min(mw - 12, 120), ph = pw * 9 / 16; int[] hs = new int[l.size()];
            for (int i = 0; i < hs.length; i++) { Os.Note n = l.get(i); hs[i] = 17 + u.lines(n.text(), mw - 12) * 10 + (n.pic().isEmpty() ? 0 : ph + 3); all += hs[i]; }
            int o = u.roll("!in", mx - 4, Y, mw + 8, H, all), y = Y + 3 - o;
            if (l.isEmpty()) { u.mid(L("Пока ничего не приходило", "Nothing has come yet"), mx, Y + H / 2 - 10, mw, DIM); u.mid(L("Сюда ложится всё, что тебе прислали", "Everything sent to you is kept here"), mx, Y + H / 2 + 2, mw, 0xFF5C6A66); }
            for (int i = l.size() - 1; i >= 0; i--) {
                Os.Note n = l.get(i); int hh = hs[i];
                if (y + hh > Y && y < Y + H) {
                    boolean talk = !n.ch().isEmpty(), fresh = talk ? Os.FRESH.containsKey(n.ch()) : n.n() > inFrom; u.soft(mx, y, mw, hh - 3, fresh ? 0xFF22312F : CARD); u.box(mx, y + 1, 2, hh - 5, n.colour());
                    String t = ago(n.time()); u.text(n.title(), mx + 6, y + 3, n.colour(), mw - 14 - u.font.width(t)); u.end(t, mx + mw - 4, y + 3, 0xFF73837D); int ty = y + 13; ty += u.wrap(n.text(), mx + 6, ty, mw - 12, INK);
                    if (!n.pic().isEmpty()) { Pics.Pic p = Pics.sent(n.pic()); u.box(mx + 6, ty + 1, pw, ph, 0xFF0A0F10); if (p != null && p.id != null) u.fit(p.id, p.w, p.h, mx + 6, ty + 1, pw, ph); }
                    u.spot("in:" + i, mx, y, mw, hh - 3); if (talk && u.tapped(mx, y, mw, hh - 3)) open = n.ch();
                }
                y += hh;
            }
            u.rolled();
        }
        private static int high(Ui u, Os.Msg m, int mw) { return 17 + (m.foreign() ? 10 : 0) + (m.text.isEmpty() ? 0 : u.lines(m.shown(), Math.min(mw * 4 / 5, 9999) - 8) * 10) + (m.moves() ? Stick.box(m, mw)[1] + 3 : m.pic.isEmpty() ? 0 : picW(mw) * 9 / 16 + 2) + (m.fk.isEmpty() ? 0 : 24); }
        /** A voice, a song or a film in a message: a button that plays it here, its name, how long and how large it is, and the button that brings it into the Player. */
        private static int file(Ui u, Os.Msg m, int x, int y, int w) {
            boolean film = m.fk.equals("video"), spoken = m.fk.equals("voice"), here = Play.is(m), on = here && !Play.waiting(); int bw = 50, ix = x + 23; float k = Saved.progress(m); u.box(x, y, w, 22, 0xFF0D1314); u.spot("play:" + m.id, x + 2, y + 2, 18, 18);
            if (u.button(here && Play.waiting() ? "…" : here && Play.playing() ? "||" : "►", x + 2, y + 2, 18, 18, true, here)) { if (film) Play.Cine.open(m); else Play.press(m); }
            boolean never = Saved.never(m.wrong), side = !m.kept && !never; int room = w - 26 - (side || k >= 0 ? bw + 4 : 0); u.text(spoken ? L("Голосовое", "Voice message") : film ? "▶ " + m.fn : "♪ " + m.fn, ix, y + 3, INK, room);
            String size = m.fs <= 0 ? "" : size(m.fs), len = m.ft <= 0 ? "" : m.ft / 60 + ":" + (m.ft % 60 < 10 ? "0" : "") + m.ft % 60;
            String under = !m.wrong.isEmpty() ? Saved.brief(m.wrong) : on ? AppsMedia.time(Play.at()) + " / " + AppsMedia.time(Play.length()) : here ? Play.coming() < 0.01f ? L("сервер готовит", "being made ready") : L("загрузка ", "loading ") + (int) (Play.coming() * 100) + "%" : k >= 0 ? k < 0.01f ? L("сервер готовит", "being made ready") : L("загрузка ", "loading ") + (int) (k * 100) + "%" : m.kept ? L("лежит в «Плеере»", "it is in the Player") : len + (len.isEmpty() || size.isEmpty() || spoken ? "" : " · ") + (spoken && !len.isEmpty() ? "" : size);
            u.text(under, ix, y + 12, !m.wrong.isEmpty() ? RED : on || m.kept ? Os.accent() : DIM, room); u.spot("file:" + m.fn, x, y, w, 22);
            if (on && Play.length() > 0) u.box(ix, y + 21, (int) ((long) room * Play.at() / Play.length()), 1, Os.accent());
            if (k >= 0) { u.box(x + w - bw - 2, y + 9, bw, 4, 0xFF1C2628); u.box(x + w - bw - 2, y + 9, Math.max(1, (int) (bw * k)), 4, Os.accent()); }
            else if (side && u.button(m.wrong.isEmpty() ? L("Скачать", "Download") : L("Ещё раз", "Again"), x + w - bw - 2, y + 4, bw, 14)) Saved.ask(m);
            return 24;
        }
    }

    // ================================================================== vehicles
    public static final class Fleet extends App {
        public Fleet() { wide = 300; high = 214; }
        private int tab, tick; private String selling = ""; private final Field price = new Field(L("Цена, кр", "Price"), 10);
        @Override public void tick() { if (tab == 1 && tick++ % 40 == 0) Os.send("sale.list"); }
        @Override
        public void frame(Ui u) {
            int was = tab; tab = u.tabs(new String[]{L("Моя техника", "My machines"), L("Авторынок", "For sale")}, tab, u.x + 4, u.y + 3, Math.min(200, u.w - 8), 14); if (tab != was) { tick = 0; selling = ""; } u.end(Lands.num(Lands.money()) + L(" кр", " cr"), u.x + u.w - 6, u.y + 6, AMBER);
            int y0 = u.y, h0 = u.h; u.y += 19; u.h -= 19; try { if (tab == 0) mine(u); else market(u); } finally { u.y = y0; u.h = h0; }
        }
        /** What others sell; one buys standing beside it. */
        private void market(Ui u) {
            List<CompoundTag> l = Os.sales; String me = Minecraft.getInstance().player.getStringUUID();
            if (l.isEmpty()) { u.icon("fleet", u.x + u.w / 2 - 24, u.y + u.h / 2 - 48, 48); u.wrap(L("Никто ничего не продаёт. Выставить своё: «Моя техника» → «Продать».", "Nobody sells anything. To offer your own: My machines, Sell."), u.x + 20, u.y + u.h / 2 + 6, u.w - 40, DIM); return; }
            int o = u.roll("sales", u.x, u.y, u.w, u.h, l.size() * 57 + 4), y = u.y + 3 - o;
            for (CompoundTag c : l) {
                String id = c.getStringOr("id", ""); int X = u.x + 4, w = u.w - 10, by = y + 38, bw = (w - 6 - 6) / 3; long n = c.getLongOr("sale", 0); boolean own = c.getStringOr("who", "").equals(me), near = here(c) && far(c) < 24 && c.getIntOr("v", 0) < 3;
                u.soft(X, y, w, 54, CARD); u.soft(X + 3, y + 3, 31, 31, 0xFF11181A); u.g.pose().pushMatrix(); u.g.pose().translate(X + 6.5f, y + 6.5f); u.g.pose().scale(1.5f, 1.5f); u.item(Os.icon(c.getStringOr("type", "")), 0, 0); u.g.pose().popMatrix();
                String cost = Lands.num(n) + L(" кр", " cr"); u.end(cost, X + w - 4, y + 4, Lands.money() >= n || own ? GREEN : RED); u.text(Os.vehicle(c.getStringOr("type", "")), X + 39, y + 4, INK, w - 52 - u.font.width(cost));
                bar(u, X + 39, y + 15, 56, c.getFloatOr("hp", 1), L("броня", "hull")); float f = c.getFloatOr("fuel", -1); if (f >= 0) bar(u, X + 39, y + 25, 56, f, L("бак", "fuel"));
                u.end(u.cut(c.getStringOr("n", "?"), 90) + (here(c) ? ", " + dist(far(c)) : L(", другой мир", ", another world")), X + w - 4, y + 15, DIM); String bad = broken(c); if (!bad.isEmpty()) u.end(bad, X + w - 4, y + 25, AMBER);
                if (u.button(L("Карта", "Map"), X + 3, by, bw, 14, here(c), false)) Chart.show(c.getIntOr("x", 0), c.getIntOr("z", 0)); if (u.button(L("Вести", "Lead"), X + 6 + bw, by, bw, 14, here(c), false)) Os.lead(c.getIntOr("x", 0), c.getIntOr("y", 0), c.getIntOr("z", 0), Os.vehicle(c.getStringOr("type", "")));
                if (u.button(own ? L("Твоя", "Yours") : near ? L("Купить", "Buy") : L("Подойди к ней", "Go up to it"), X + 9 + bw * 2, by, bw, 14, !own && near && Lands.money() >= n, !own && near)) Os.send("sale.buy", "id", id, "n", n);
                y += 57;
            }
            u.rolled();
        }
        private static String broken(CompoundTag c) { int bad = c.getIntOr("bad", 0), win = c.getIntOr("win", 0); String s = (bad > 0 ? L("колёса: ", "wheels: ") + bad : "") + (bad > 0 && win > 0 ? ", " : "") + (win > 0 ? L("окна: ", "windows: ") + win : ""); return s.isEmpty() ? s : L("чинить ", "mend ") + s; }
        private void mine(Ui u) {
            List<CompoundTag> l = new ArrayList<>(Os.fleet); java.util.Collections.reverse(l);
            if (!selling.isEmpty()) {                                                            // the price is being written
                int fy = u.y + u.h - 18; boolean go = u.field(price, u.x + 4, fy, u.w - 150, 15); long n = 0; try { n = Long.parseLong(price.get().replaceAll("[^0-9]", "")); } catch (NumberFormatException e) { }
                if ((u.button(L("Выставить", "Offer"), u.x + u.w - 142, fy, 70, 15, n > 0, true) || go) && n > 0) { Os.send("sale.put", "id", selling, "n", n); selling = ""; price.set(""); } else if (u.button(L("Отмена", "Cancel"), u.x + u.w - 70, fy, 66, 15)) selling = "";
                u.h -= 20;
            }
            if (l.isEmpty()) { u.icon("fleet", u.x + u.w / 2 - 24, u.y + u.h / 2 - 44, 48); int k = u.lines(L("Сядь за руль любой техники МОНОЛИТ, и она появится здесь: где стоит, сколько топлива, цела ли. Если её угонят, придёт сигнал.", ""), u.w - 40); u.wrap(L("Сядь за руль любой техники МОНОЛИТ, и она появится здесь: где стоит, сколько топлива, цела ли. Если её угонят, придёт сигнал.", "Drive any MONOLITH vehicle and it appears here: where it is, how much fuel it has, whether it is whole. If somebody steals it, you will hear."), u.x + 20, u.y + u.h / 2 + 12, u.w - 40, DIM); return; }
            int o = u.roll("fleet", u.x, u.y, u.w, u.h, l.size() * 57 + 4), y = u.y + 3 - o;
            for (CompoundTag c : l) {
                boolean dead = c.getBooleanOr("dead", false), gone = c.contains("thief") && !c.getBooleanOr("lent", false), lost = c.getBooleanOr("lost", false); String id = c.getStringOr("id", ""); int X = u.x + 4, w = u.w - 10, lk = c.getIntOr("lk", 0);
                u.soft(X, y, w, 54, CARD); u.soft(X + 3, y + 3, 31, 31, 0xFF11181A); u.g.pose().pushMatrix(); u.g.pose().translate(X + 6.5f, y + 6.5f); u.g.pose().scale(1.5f, 1.5f); u.item(Os.icon(c.getStringOr("type", "")), 0, 0); u.g.pose().popMatrix();
                u.text(Os.vehicle(c.getStringOr("type", "")), X + 39, y + 4, dead ? DIM : INK, w - 130); int v = c.getIntOr("v", 0); String st = dead ? L("уничтожен", "destroyed") : lost ? L("маяк снят", "beacon lost") : gone ? L("УГНАН: ", "STOLEN: ") + c.getStringOr("thiefn", "?") : c.contains("thief") ? L("у друга: ", "with ") + c.getStringOr("thiefn", "?") : v > 2 ? L("едет, ", "moving, ") + v + L(" км/ч", " km/h") : L("стоит", "parked"); u.end(u.cut(st, 90), X + w - 4, y + 4, dead ? RED : gone || lost ? RED : v > 2 ? AMBER : DIM);
                bar(u, X + 39, y + 15, 56, dead ? 0 : c.getFloatOr("hp", 1), L("броня", "hull")); float f = c.getFloatOr("fuel", -1); if (f >= 0) bar(u, X + 39, y + 25, 56, dead ? 0 : f, L("бак", "fuel"));
                if (!dead) { u.end(here(c) ? dist(far(c)) : L("другой мир", "another world"), X + w - 4, y + 15, DIM); String need = broken(c); if (!need.isEmpty()) u.end(need, X + w - 4, y + 25, AMBER); }
                int by = y + 38, bw = (w - 6 - 12) / 5;
                if (dead) { if (u.button(L("Убрать", "Remove"), X + w - 61, by, 58, 14)) Os.send("forget", "id", id); }
                else {
                    boolean mine = !gone && !lost; if (u.button(L("Карта", "Map"), X + 3, by, bw, 14, here(c), false)) Chart.show(c.getIntOr("x", 0), c.getIntOr("z", 0)); if (u.button(L("Вести", "Lead"), X + 6 + bw, by, bw, 14, here(c), false)) Os.lead(c.getIntOr("x", 0), c.getIntOr("y", 0), c.getIntOr("z", 0), Os.vehicle(c.getStringOr("type", "")));
                    if (u.button(L("Сигнал", "Honk"), X + 9 + bw * 2, by, bw, 14, mine, false)) Os.send("honk", "id", id);
                    if (u.button(lk == 0 ? L("Открыта", "Open") : lk == 1 ? L("Закрыта", "Locked") : L("Своим", "Country"), X + 12 + bw * 3, by, bw, 14, mine, lk > 0)) Os.send("lock", "id", id, "m", (lk + 1) % (Lands.me.isEmpty() ? 2 : 3));
                    long sale = c.getLongOr("sale", 0); if (u.button(sale > 0 ? Lands.num(sale) : L("Продать", "Sell"), X + 15 + bw * 4, by, bw, 14, mine, sale > 0 || selling.equals(id))) { if (sale > 0) Os.send("sale.put", "id", id, "n", 0L); else { selling = selling.equals(id) ? "" : id; price.set(""); } }
                    if (c.getBooleanOr("al", false)) u.box(X + 30, y + 30, 4, 4, lk > 0 ? RED : GREEN);
                }
                y += 57;
            }
            u.rolled();
        }
        private static void bar(Ui u, int x, int y, int w, float v, String s) { u.box(x, y, w, 7, 0xFF11181A); u.box(x, y, (int) (w * v), 7, v < 0.25f ? RED : v < 0.55f ? AMBER : GREEN); u.g.pose().pushMatrix(); u.g.pose().translate(x + w + 3, y + 1); u.g.pose().scale(0.7f, 0.7f); u.text(s + " " + Math.round(v * 100) + "%", 0, 0, DIM); u.g.pose().popMatrix(); }
    }

    // ================================================================== cameras
    public static final class Cams extends App {
        private long naming; private final Field name = new Field("", 24);
        /** Vehicles and launchers of one's own that are in sight have eyes as well. */
        static List<CompoundTag> eyes() {
            List<CompoundTag> l = new ArrayList<>(Os.cams); var seen = new java.util.HashSet<String>(); var lvl = Minecraft.getInstance().level;
            for (List<CompoundTag> k : List.of(Os.fleet, Os.guns)) for (CompoundTag c : k) { if (c.getBooleanOr("dead", false) || c.getBooleanOr("lost", false) || !seen.add(c.getStringOr("id", "")) || !here(c)) continue; var e = entity(c.getStringOr("id", "")); if (e == null) continue; CompoundTag o = new CompoundTag(); o.putString("ent", c.getStringOr("id", "")); o.putString("type", c.getStringOr("type", "")); o.putString("n", Os.vehicle(c.getStringOr("type", ""))); o.putInt("x", e.getBlockX()); o.putInt("y", e.getBlockY()); o.putInt("z", e.getBlockZ()); o.putFloat("r", e.getYRot()); o.putString("d", dim()); o.putLong("id", -1 - e.getId()); l.add(o); }
            return l;
        }
        static net.minecraft.world.entity.Entity entity(String uuid) { if (uuid.isEmpty()) return null; UUID q = UUID.fromString(uuid); for (var e : Minecraft.getInstance().level.entitiesForRendering()) if (e.getUUID().equals(q)) return e; return null; }
        @Override public void tick() { if (Minecraft.getInstance().level.getGameTime() % 20 == 0) Os.send("guns"); }
        @Override
        public void frame(Ui u) {
            List<CompoundTag> all = eyes();
            if (all.isEmpty()) { u.icon("cams", u.x + u.w / 2 - 24, u.y + u.h / 2 - 44, 48); u.wrap(L("Повесь блок «Камера наблюдения», и отсюда можно будет смотреть её глазами. Свои на твоей частоте тоже увидят. Есть камеры и на твоей технике.", "Put up a Security camera block and look through it from here. Mates on your frequency can too. Your vehicles have cameras as well."), u.x + 20, u.y + u.h / 2 + 12, u.w - 40, DIM); return; }
            int o = u.roll("cams", u.x, u.y, u.w, u.h, all.size() * 26 + 4), y = u.y + 3 - o; String me = Minecraft.getInstance().player.getStringUUID();
            for (CompoundTag c : all) {
                long id = c.getLongOr("id", 0); boolean near = near(c), wall = !c.contains("ent"), mine = wall && c.getStringOr("who", "").equals(me); int X = u.x + 4, w = u.w - 10, r = mine ? 170 : 76; u.soft(X, y, w, 23, CARD); if (wall) u.box(X + 6, y + 9, 5, 5, near && System.currentTimeMillis() / 600 % 2 == 0 ? RED : 0xFF4A5A5C); else u.item(Os.icon(c.getStringOr("type", "")), X + 1, y + 3);
                if (wall && naming == id) { if (u.field(name, X + 20, y + 4, w - 140, 15) || u.button("OK", X + w - 116, y + 4, 24, 15)) { Os.send("cam", "id", id, "n", name.get()); naming = 0; } }
                else {
                    u.text(c.getStringOr("n", ""), X + 20, y + 3, INK, w - r - 16); u.text(here(c) ? dist(far(c)) + (near ? wall ? "" : L(" · техника", " · vehicle") : L(" · нет сигнала", " · no signal")) : L("другой мир", "another world"), X + 20, y + 13, DIM, w - r - 16);
                    if (mine && u.button(L("Имя", "Name"), X + w - 164, y + 4, 34, 15)) { naming = id; name.set(c.getStringOr("n", "")); u.focus = name; } boolean al = c.getBooleanOr("al", false); if (mine && u.button(L("Охрана", "Guard"), X + w - 128, y + 4, 58, 15, true, al)) { c.putBoolean("al", !al); Os.send("alarm", "id", id, "on", !al); if (!al) Os.note(L("Сообщу, если перед камерой появится чужой", "I shall tell you when a stranger comes into view")); }
                }
                if (u.button(L("Смотреть", "Watch"), X + w - 66, y + 4, 62, 15, near, false)) CamScreen.open(c); y += 26;
            }
            u.rolled();
        }
        static boolean near(CompoundTag c) { return here(c) && (c.contains("ent") ? entity(c.getStringOr("ent", "")) != null : Minecraft.getInstance().level.hasChunk(c.getIntOr("x", 0) >> 4, c.getIntOr("z", 0) >> 4)); }
    }

    // ================================================================== doors
    public static final class Doors extends App {
        @Override
        public void frame(Ui u) {
            if (Os.doors.isEmpty()) { u.icon("doors", u.x + u.w / 2 - 24, u.y + u.h / 2 - 44, 48); u.wrap(L("Поставь блоки «Сдвижная дверь» стеной любого размера до 12×8. Они откроются вместе, а отсюда их можно открыть издалека. Картинка, замок и код: присядь и нажми на дверь.", "Set up Sliding door blocks as a wall of any size up to 12×8. They open together, and from here from afar. Picture, lock and code: sneak and use the door."), u.x + 20, u.y + u.h / 2 + 12, u.w - 40, DIM); return; }
            int o = u.roll("doors", u.x, u.y, u.w, u.h, Os.doors.size() * 26 + 4), y = u.y + 3 - o, i = 0; String me = Minecraft.getInstance().player.getStringUUID();
            for (CompoundTag c : Os.doors) {
                i++; boolean open = c.getBooleanOr("open", false); int X = u.x + 4, w = u.w - 10; u.soft(X, y, w, 23, CARD); u.box(X + 4, y + 5, 13, 13, 0xFF11181A); int k = open ? 2 : 6; u.box(X + 5, y + 6, k, 11, open ? GREEN : AMBER); u.box(X + 16 - k, y + 6, k, 11, open ? GREEN : AMBER);
                String n = c.getStringOr("n", ""); u.text(n.isEmpty() ? L("Дверь ", "Door ") + i : n, X + 22, y + 3, INK, w - 130); u.text(c.getStringOr("size", "") + " · " + (here(c) ? dist(far(c)) : L("другой мир", "another world")) + (c.getStringOr("who", "").equals(me) ? "" : " · " + c.getStringOr("by", "")), X + 22, y + 13, DIM, w - 130);
                if (u.button(L("Карта", "Map"), X + w - 104, y + 4, 38, 15, here(c), false)) Chart.show(c.getIntOr("x", 0), c.getIntOr("z", 0)); if (u.button(open ? L("Закрыть", "Shut") : L("Открыть", "Open"), X + w - 63, y + 4, 59, 15, true, open)) { Os.send("door", "pos", c.getLongOr("pos", 0), "d", c.getStringOr("d", ""), "open", !open); c.putBoolean("open", !open); } y += 26;
            }
            u.rolled();
        }
    }

    // ================================================================== news
    public static final class News extends App {
        private static int tab; private boolean writing; private final Field title = new Field(L("Заголовок", "Title"), 60), text = new Field(L("Текст", "Text"), 240), ad = new Field(L("Твоё объявление: куплю, продам, ищу…", "Your ad: buy, sell, looking for…"), 160);
        @Override
        public void frame(Ui u) {
            int X = u.x + 4, w = u.w - 8; tab = u.tabs(new String[]{L("Новости", "News"), L("Объявления", "Ads"), L("Обновления", "Updates")}, tab, X, u.y + 3, Math.min(216, w - (Os.boss ? 64 : 0)), 14); int Y = u.y + 20, H = u.h - 20, bottom = 0;
            if (tab == 2) { Updates.frame(u, X, Y, w, H); return; }
            if (tab == 1) { bottom = 20; int fy = u.y + u.h - 18; if (u.field(ad, X, fy, w - 66, 15) || u.button(L("Повесить", "Post"), X + w - 64, fy, 64, 15)) { Os.send("ad", "text", ad.get()); ad.set(""); } }
            else if (Os.boss && u.button(writing ? L("Отмена", "Cancel") : L("Написать", "Write"), X + w - 60, u.y + 3, 60, 14)) writing = !writing;
            if (writing && tab == 0) { u.field(title, X, Y + 4, w, 16); u.field(text, X, Y + 24, w, 16); if (u.button(L("Опубликовать", "Publish"), X, Y + 44, 100, 16) && !title.get().isBlank()) { Os.send("news", "title", title.get(), "text", text.get()); writing = false; title.set(""); text.set(""); } return; }
            List<CompoundTag> l = tab == 0 ? Os.news : Os.ads; if (l.isEmpty()) { u.mid(tab == 0 ? L("Новостей пока нет. Их пишет командир сервера.", "No news yet. The commander of the server writes them.") : L("Доска пуста", "The board is empty"), X, Y + H / 2 - 14, w, DIM); return; }
            int all = 0; for (CompoundTag n : l) all += high(u, n, w); int o = u.roll("news" + tab, X - 2, Y, w + 4, H - bottom, all), y = Y - o; String me = Minecraft.getInstance().player.getStringUUID();
            for (CompoundTag n : l) { int h = high(u, n, w); u.soft(X, y, w - 4, h - 4, CARD); String t = Os.T(n, "title"), by = n.getStringOr("by", "") + " · " + ago(n.getLongOr("time", 0)); int ty = y + 4; if (!t.isEmpty()) { u.box(X, y + 1, 2, h - 6, RED); u.text(t, X + 7, ty, Os.accent(), w - 20); ty += 12; } if (!n.getStringOr("text", "").isEmpty()) ty += u.wrap(Os.T(n, "text"), X + 7, ty, w - 20, INK); u.text(by, X + 7, ty + 2, 0xFF73837D); if ((Os.boss || n.getStringOr("who", "").equals(me)) && u.button("×", X + w - 19, y + 3, 12, 12)) { if (Os.boss) Os.send("wipe", "id", n.getLongOr("id", 0)); else Os.send("ad", "text", ""); } y += h; }
            u.rolled();
        }
        private static int high(Ui u, CompoundTag n, int w) { return 22 + (n.getStringOr("title", "").isEmpty() ? 0 : 12) + (n.getStringOr("text", "").isEmpty() ? 0 : u.lines(Os.T(n, "text"), w - 20) * 10); }
    }

    // ================================================================== weather
    public static final class Weather extends App {
        public Weather() { wide = 250; high = 170; }
        private static String in(int ticks) { int m = Math.max(1, ticks / 1200); return m < 60 ? m + L(" мин", " min") : m / 60 + L(" ч ", " h ") + m % 60 + L(" мин", " min"); }
        @Override
        public void frame(Ui u) {
            var l = Minecraft.getInstance().level; long t = l.getDayTime() % 24000; CompoundTag s = Os.live; boolean rain = s.getBooleanOr("rain", false), storm = s.getBooleanOr("storm", false), night = t > 13000 && t < 23000; int X = u.x, Y = u.y, w = u.w;
            u.g.fillGradient(X, Y, X + w, Y + u.h, rain ? 0xFF3A4854 : night ? 0xFF0E1630 : 0xFF3E86D0, rain ? 0xFF222C34 : night ? 0xFF1E2A50 : 0xFF8CC0EC); u.icon("weather", X + 12, Y + 10, 40);
            float temp = 24 + (l.getBiome(Minecraft.getInstance().player.blockPosition()).value().getBaseTemperature() - 0.8f) * 24 - (night ? 8 : 0) - (rain ? 5 : 0); u.big(Math.round(temp) + "°", X + 62, Y + 12, 3, 0xFFFFFFFF); u.text(storm ? L("Гроза", "Thunderstorm") : rain ? L("Дождь", "Rain") : night ? L("Ясная ночь", "Clear night") : L("Ясно", "Clear"), X + 62, Y + 40, 0xFFF0F6FA);
            int y = Y + 58; String[] k = {rain ? L("Дождь кончится через", "Rain ends in") : L("Дождь ожидается через", "Rain expected in"), night ? L("Рассвет через", "Sunrise in") : L("Закат через", "Sunset in"), L("Луна", "Moon"), L("Сервер", "Server")}; int rt = s.getIntOr("raint", 0), ct = s.getIntOr("cleart", 0); float ms = s.getFloatOr("ms", 0);
            String[] v = {in(!rain && ct > 0 ? ct : rt), in((int) (night ? Math.floorMod(23000 - t, 24000L) : Math.floorMod(13000 - t, 24000L))), new String[]{L("полная", "full"), L("убывает", "waning"), L("половина", "half"), L("серп", "crescent"), L("новая", "new"), L("серп", "crescent"), L("половина", "half"), L("растёт", "waxing")}[(int) (l.getDayTime() / 24000 % 8)], ms <= 0 ? "—" : String.format("%.1f TPS", Math.min(20, 1000 / Math.max(50, ms)))};
            for (int i = 0; i < 4; i++) { u.soft(X + 8, y, w - 16, 18, 0x38000000); u.text(k[i], X + 14, y + 5, 0xFFDDE8F0); u.end(v[i], X + w - 14, y + 5, 0xFFFFFFFF); y += 21; }
        }
    }
    private AppsNet() { }
}
