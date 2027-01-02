package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.OsServer;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** Radio, television, the player for own files and the camera. */
public final class AppsMedia {
    static String time(int ms) { int s = Math.max(0, ms / 1000); return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60; }
    /** Own files of one kind out of {@code monolith/media} and the folders in it. */
    static List<Path> files(String kind, boolean newest) {
        try (var s = Files.walk(Store.media(), 3)) {
            var l = new ArrayList<>(s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().matches(kind)).limit(2000).toList());
            if (newest) l.sort(Comparator.comparingLong((Path p) -> { try { return -Files.getLastModifiedTime(p).toMillis(); } catch (IOException e) { return 0; } })); else l.sort(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(java.util.Locale.ROOT)));
            return l;
        } catch (IOException e) { return List.of(); }
    }
    static void bars(Ui u, int x, int y, int w, int h, int col) {
        float[] v = Cast.levels(); int n = Math.max(6, w / 5); double t = System.currentTimeMillis() / 90.0;
        for (int i = 0; i < n; i++) { double f = i / (double) (n - 1), lo = Math.max(0, 1 - f * 2.4), hi = Math.max(0, f * 2.2 - 1.2), mi = Math.max(0, 1 - Math.abs(f - 0.45) * 2.4), a = (v[0] * lo * 1.3 + v[1] * mi * 1.5 + v[2] * hi * 1.4) * (0.62 + 0.38 * Math.sin(t * (0.7 + (i * 7 % 5) * 0.21) + i * 1.9)); int k = Math.max(1, (int) Math.min(h, a * h * 1.6)); u.box(x + i * w / n, y + h - k, Math.max(1, w / n - 1), k, col); }
    }

    // ================================================================== radio
    public static final class Radio extends App {
        public Radio() { wide = 300; high = 196; }
        @Override
        public void frame(Ui u) {
            int X = u.x + 6, w = u.w - 12, Y = u.y + 5; Media.Station st = Cast.near(Cast.freq); boolean on = Cast.on; int acc = on ? AMBER : 0xFF6A5A3A;
            u.soft(X, Y, w, 60, 0xFF1A1410); u.frame(X, Y, w, 60, 0xFF3A2E22); String f = String.format(java.util.Locale.ROOT, "%.1f", Cast.freq); u.big(f, X + 8, Y + 8, 2.6f, acc); u.text("MHz FM", X + 12 + (int) (u.font.width(f) * 2.6f), Y + 21, acc);
            Cast.Spot p = st == null ? null : Cast.spot(st, Cast.now()); int tx = X + 8, ty = Y + 34; u.text(st == null ? on ? L("шум эфира", "nothing but hiss") : L("нет станции", "no station") : Os.name(st), tx, ty, on ? 0xFFFFE2B0 : 0xFF8A7A60, w / 2);
            if (p != null) { float g = Store.progress(p.track().hash()); u.text(!on ? "" : g >= 0 ? L("загрузка ", "loading ") + Math.round(g * 100) + "%" : Os.title(p.track()), tx, ty + 11, on ? 0xFFC8B088 : 0xFF6A5E4C, w / 2 + 20); }
            if (on) bars(u, X + w - 104, Y + 8, 96, 36, 0xFFE09030); if (p != null && on) { u.box(X + w - 104, Y + 50, 96, 2, 0xFF3A2E22); u.box(X + w - 104, Y + 50, (int) (96L * p.ms() / p.track().ms()), 2, AMBER); }
            // the dial
            int dy = Y + 65; u.soft(X, dy, w, 26, 0xFFE8DEC4); for (int i = 0; i <= 41; i++) { int x = X + 6 + (w - 12) * i / 41; boolean big = i % 4 == 1; u.box(x, dy + 2, 1, big ? 8 : 4, 0xFF5A4A34); if (big && (w > 230 || i % 8 == 1)) { u.g.pose().pushMatrix(); u.g.pose().translate(x, dy + 12); u.g.pose().scale(0.7f, 0.7f); String s = "" + (87 + (i + 1) / 2); u.text(s, -u.font.width(s) / 2, 0, 0xFF5A4A34); u.g.pose().popMatrix(); } }
            for (Media.Station s : Os.stations) if (!s.tv()) u.box(X + 6 + (int) ((w - 12) * (s.freq() - 87.5) / 20.5) - 1, dy + 20, 3, 4, 0xFF2E8A5A);
            u.box(X + 6 + (int) ((w - 12) * (Cast.freq - 87.5) / 20.5), dy, 1, 26, RED); u.spot("dial", X, dy, w, 26);
            if (u.live && (u.held || u.tap) && u.downX >= X && u.downX < X + w && u.downY >= dy && u.downY < dy + 26) { double v = 87.5 + 20.5 * (u.mx - X - 6) / (w - 12); if (u.tap) { u.tap = false; for (Media.Station s : Os.stations) if (!s.tv() && Math.abs(s.freq() - v) < 0.7) v = s.freq(); } if (Math.abs(v - Cast.freq) > 0.05) Cast.tune(v); }
            int by = dy + 31, k = (w - 92) / 4; if (u.button("|◄", X, by, k - 2, 16)) seek(-1); if (u.button("−0.1", X + k, by, k - 2, 16)) Cast.tune(Cast.freq - 0.1); if (u.button("+0.1", X + k * 2, by, k - 2, 16)) Cast.tune(Cast.freq + 0.1); if (u.button("►|", X + k * 3, by, k - 2, 16)) seek(1);
            if (u.button(on ? L("Выключить", "Off") : L("Включить", "On"), X + w - 88, by, 88, 16, true, on)) Cast.on(!on);
            int ly = by + 21, lh = u.y + u.h - ly - 3; List<Media.Station> l = Os.stations.stream().filter(s -> !s.tv()).sorted(Comparator.comparingDouble(Media.Station::freq)).toList(); int o = u.roll("st", X, ly, w, lh - 14, l.size() * 14), y = ly - o;
            for (Media.Station s : l) { boolean me = s == st; if (me) u.box(X, y, w - 4, 13, 0xFF2C2418); else if (u.in(X, y, w - 4, 13)) u.box(X, y, w - 4, 13, 0xFF1C2527); u.text(String.format(java.util.Locale.ROOT, "%.1f", s.freq()), X + 4, y + 3, AMBER); u.text(Os.name(s), X + 38, y + 3, me ? 0xFFFFE2B0 : INK, w - 100); u.end(s.tracks().size() + L(" тр.", " tr."), X + w - 8, y + 3, DIM); u.spot("st:" + s.id(), X, y, w - 4, 13); if (u.tapped(X, y, w - 4, 13)) { Cast.tune(s.freq()); if (!Cast.on) Cast.on(true); } y += 14; }
            u.rolled(); int vy = u.y + u.h - 13; u.text(L("Громкость", "Volume"), X, vy, DIM); float v = u.slide("vol", Cast.volume, X + 58, vy - 1, 90); if (v != Cast.volume) { Cast.volume = v; Os.changed(); }
            var ride = net.minecraft.client.Minecraft.getInstance().player.getVehicle();
            if (ride != null && com.monolith.f35b.os.Stereo.has(ride)) {                         // the same station for everybody in the machine
                var d = com.monolith.f35b.os.Stereo.of(ride); boolean same = d != null && st != null && d.station().equals(st.id()); u.soft(X + w - 96, vy - 3, 96, 14, BACK);
                if (u.button(L("На всю машину", "For the whole car"), X + w - 96, vy - 3, 96, 14, st != null || d != null, same)) Cast.put(same || st == null ? null : st);
            }
        }
        private static void seek(int d) { Media.Station b = null; double best = 99; for (Media.Station s : Os.stations) if (!s.tv()) { double q = (s.freq() - Cast.freq) * d; if (q < 0.05) q += 20.5; if (q < best) { best = q; b = s; } } if (b != null) Cast.tune(b.freq()); }
    }

    // ================================================================== television
    public static final class Tv extends App {
        private String ch = ""; private boolean on = true, asks; private String took = Tubes.mine; private final Field link = new Field(L("ссылка на видео или трансляцию", "a link to a film or a broadcast"), 2000);
        public Tv() { wide = 330; high = 222; }
        @Override
        public void frame(Ui u) {
            List<Media.Station> l = new ArrayList<>(Os.stations.stream().filter(Media.Station::tv).toList()); for (Tubes.One o : Tubes.ALL.values()) if (o.tv && Tubes.own(o)) l.add(o.st); if (!Tubes.mine.equals(took)) { took = Tubes.mine; ch = took; on = true; asks = false; link.set(""); u.focus = null; }
            if (l.isEmpty() && !asks) { u.wrap(L("Каналов нет. Вставь ссылку на видео или положи фильмы avi в папку monolith/tv.", "No channels. Paste a link to a film, or put avi films into monolith/tv."), u.x + 16, u.y + u.h / 2 - 20, u.w - 32, DIM); if (u.button(L("Ссылка", "Link"), u.x + u.w / 2 - 30, u.y + u.h / 2 + 8, 60, 16)) asks = true; return; }
            if (asks) { ask(u); return; }
            Media.Station s = null; for (Media.Station q : l) if (q.id().equals(ch)) s = q; if (s == null) { s = l.get(0); ch = s.id(); } int vh = u.h - 18; u.box(u.x, u.y, u.w, vh, 0xFF000000); Cast.Spot p = Cast.spot(s, Cast.now());
            if (on) { Cast.watch(s); Reel r = Cast.picture(s); Tubes.One o = Tubes.ALL.get(s.id()); if (r.id != null) u.fit(r.id, r.w, r.h, u.x, u.y, u.w, vh); if (o != null && o.card() && o.state.isEmpty()) { String at = L("Открыть: ", "Open: ") + o.site; int bw = Math.min(u.w - 20, u.font.width(at) + 24), ty = u.y + vh - 36; u.text(o.where(), u.x + 12, ty, DIM, u.w - 24); List<String> h = Tubes.lines(o.title, u.w - 24, 2); for (int k = h.size() - 1; k >= 0; k--) u.text(h.get(k), u.x + 12, ty -= 11, INK); if (u.button(at, u.x + 10, u.y + vh - 23, bw, 18, true, true)) { Tubes.open(o); return; } } else if (r.id == null) { float g = p == null ? -1 : Store.progress(p.track().hash()); if (o != null && g <= 0) u.wrap(Tubes.says(o), u.x + 20, u.y + vh / 2 - 12, u.w - 40, o.wrong.isEmpty() ? AMBER : RED); else u.mid(p != null && Reel.bad(p.track().hash()) ? L("Этот фильм не показать: нужен avi с MJPEG", "Cannot show this film: it must be avi with MJPEG") : L("Настраиваюсь…", "Tuning in…") + (g > 0 ? " " + Math.round(g * 100) + "%" : ""), u.x, u.y + vh / 2 - 4, u.w, DIM); } }
            else u.mid(L("Выключен", "Off"), u.x, u.y + vh / 2 - 4, u.w, DIM);
            int y = u.y + vh + 2, i = l.indexOf(s); if (u.button("‹", u.x + 3, y, 16, 14)) ch = l.get(Math.floorMod(i - 1, l.size())).id(); if (u.button("›", u.x + 21, y, 16, 14)) ch = l.get(Math.floorMod(i + 1, l.size())).id(); u.text((i + 1) + ". " + Os.name(s) + (p == null ? "" : " · " + Os.title(p.track())), u.x + 42, y + 3, INK, u.w - 42 - 204); if (u.button(L("Ссылка", "Link"), u.x + u.w - 158, y, 44, 14)) asks = true; float v = u.slide("tvvol", Cast.volume, u.x + u.w - 108, y + 2, 60); if (v != Cast.volume) { Cast.volume = v; Os.changed(); } if (u.button(on ? L("Выкл", "Off") : L("Вкл", "On"), u.x + u.w - 42, y, 39, 14)) { on = !on; if (!on) Cast.watch(null); }
        }
        /** A link instead of a channel: what it leads to becomes one. */
        private void ask(Ui u) {
            Cast.watch(null); int X = u.x + 14, w = u.w - 28, y = u.y + 30; u.text(L("Что показать?", "What shall be shown?"), X, y, INK); y += 14; boolean enter = u.field(link, X, y, w, 18); y += 24; boolean go = false;
            if (u.button(L("Вставить", "Paste"), X, y, 70, 18)) { String s = Minecraft.getInstance().keyboardHandler.getClipboard(); if (s != null && !s.isBlank()) { link.put(s.strip()); go = s.strip().matches("(?is)https?://\\S+"); } }
            if (u.button(L("Показать", "Show"), X + 76, y, 70, 18, !link.get().isBlank(), true) | enter) go = true; if (u.button(L("Назад", "Back"), X + w - 60, y, 60, 18)) { asks = false; return; } if (go && !link.get().isBlank()) { Tubes.no = ""; Os.send("tube", "u", link.get().strip()); } y += 26;
            String no = Tubes.refused(); u.wrap(no.isEmpty() ? L("Подойдёт файл, трансляция m3u8, пост из открытого канала Телеграма, видео из Дискорда, Яндекс Диск, Google Диск и Dropbox. Ютуб, Тикток и Инстаграм показывают ролики только у себя: здесь будет обложка и кнопка, которая откроет ролик у тебя.", "A file will do, an m3u8 broadcast, a post of an open Telegram channel, a film from Discord, Yandex Disk, Google Drive and Dropbox. YouTube, TikTok and Instagram show their films only at home: here you get the cover and a button that opens the film for you.") : no, X, y, w, no.isEmpty() ? DIM : RED);
        }
        @Override public void closed() { Cast.watch(null); }
    }

    // ================================================================== own files
    public static final class Player extends App {
        private static int tab; /** The shelf of the whole server, or his own files. */ private static boolean ours = true; private List<Path> list = List.of(); private int read = -99, tick; private static String find = ""; private final Field search = new Field(L("Поиск", "Search"), 40);
        public Player() { wide = 320; high = 210; search.set(find); }
        @Override public void tick() { if (++tick % 60 == 0) read = -99; }
        @Override
        public void frame(Ui u) {
            int X = u.x + 4, w = u.w - 8; int t = u.tabs(new String[]{L("Музыка", "Music"), L("Фото", "Photos"), L("Видео", "Video")}, tab, X, u.y + 3, Math.min(150, w - 156), 14); if (tab != 1) ours = u.tabs(new String[]{L("Общее", "Shared"), L("Моё", "Mine")}, ours ? 0 : 1, X + Math.min(150, w - 156) + 4, u.y + 3, 84, 14) == 0; if (t != tab) { tab = t; read = -99; } if (read != tab) { list = files(tab == 0 ? Media.SOUND : tab == 1 ? Media.PICTURE : Media.VIDEO, tab == 1); read = tab; }
            u.field(search, X + w - 66, u.y + 3, 66, 14); find = search.get(); List<Path> l = find.isBlank() ? list : list.stream().filter(p -> p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).contains(find.toLowerCase(java.util.Locale.ROOT))).toList(); int Y = u.y + 20;
            boolean film = tab == 2 && Cast.film != null; int foot = tab == 1 ? 0 : 36, H = u.h - 20 - foot;
            if (ours && tab != 1 && !film) shared(u, X, Y, w, H);
            else if (list.isEmpty()) { u.icon("media", u.x + u.w / 2 - 24, Y + H / 2 - 50, 48); u.wrap(L("Пусто. Положи файлы в папку игры monolith/media: музыку ogg, mp3 или wav, фото png или jpg, видео avi. На компьютере их можно просто бросить в это окно.", "Empty. Put files into monolith/media beside the game: music as ogg, mp3 or wav, photos as png or jpg, films as avi. On a computer you can just drop them here."), X + 10, Y + H / 2 + 4, w - 20, DIM); }
            else if (tab == 1) {
                int cols = Math.max(2, w / 78), cw = (w - 2) / cols, ch = cw * 9 / 16 + 3, o = u.roll("ph", X, Y, w, H, (l.size() + cols - 1) / cols * ch); for (int i = 0; i < l.size(); i++) { int x = X + i % cols * cw, y = Y + i / cols * ch - o; if (y < Y - ch || y > Y + H) continue; Pics.Pic p = Pics.file(l.get(i), 200); u.box(x, y, cw - 3, ch - 3, 0xFF0A0F10); if (p.id != null) u.cover(p.id, p.w, p.h, x, y, cw - 3, ch - 3); if (u.in(x, y, cw - 3, ch - 3)) u.frame(x, y, cw - 3, ch - 3, Os.accent()); if (u.tapped(x, y, cw - 3, ch - 3)) Look.open(l, i); } u.rolled();
            } else if (film) {
                Reel r = Reel.of("player"); r.show(Cast.film, Cast.at()); u.box(X, Y, w, H, 0xFF000000); if (r.id != null) u.fit(r.id, r.w, r.h, X, Y, w, H); if (u.button("×", X + w - 16, Y + 2, 14, 14)) Cast.stop();
            } else {
                int o = u.roll("mu" + tab, X, Y, w, H, l.size() * 15), y = Y - o;
                for (Path p : l) { if (y > Y - 15 && y < Y + H) { boolean me = p.equals(Cast.song); if (me) u.box(X, y, w - 4, 14, 0xFF2A2030); else if (u.in(X, y, w - 4, 14)) u.box(X, y, w - 4, 14, 0xFF1C2527); u.text(me && Cast.playing() ? "►" : "♪", X + 4, y + 3, me ? 0xFFEC6096 : DIM); u.text(Media.title(p), X + 16, y + 3, me ? 0xFFFFD0E4 : INK, w - 26 - (Os.boss ? 60 : 0)); if (Os.boss) { if (u.button(L("В эфир", "On air"), X + w - 58, y + 1, 50, 12)) Send.open(p, tab == 2); } u.spot("f:" + Media.title(p), X, y, 60, 14); if (u.tapped(X, y, w - 4, 14)) Cast.play(p, l); } y += 15; }
                u.rolled();
            }
            if (tab == 1) return; int fy = u.y + u.h - 34; u.box(u.x, fy - 2, u.w, 36, 0xFF101617); int at = Cast.at(), all = Math.max(1, Cast.songMs); u.text(Cast.song == null ? L("Ничего не играет", "Nothing is playing") : Cast.title(Cast.song), X, fy + 1, INK, w - 74); u.end(time(at) + " / " + time(Cast.songMs), X + w, fy + 1, DIM);
            float v = u.slide("seek", at / (float) all, X, fy + 10, w); if (v != at / (float) all && !u.held && Cast.song != null) Cast.go((int) (v * all)); else if (u.held && v != at / (float) all) { u.box(X, fy + 14, (int) (w * v), 3, 0xFFEC6096); wish = v; } else if (wish >= 0) { Cast.go((int) (wish * all)); wish = -1; }
            int bx = X, by = fy + 21; if (u.button("|◄", bx, by, 22, 12)) Cast.skip(-1); if (u.button(Cast.playing() ? "||" : "►", bx + 24, by, 28, 12, Cast.song != null, false)) { if (Cast.playing()) Cast.pause(); else Cast.go(Cast.at()); } if (u.button("►|", bx + 54, by, 22, 12)) Cast.skip(1); if (u.button(L("Вперемешку", "Shuffle"), bx + 80, by, 70, 12, true, Cast.shuffle)) { Cast.shuffle = !Cast.shuffle; Os.changed(); } float q = u.slide("mvol", Cast.volume, X + w - 74, by, 74); if (q != Cast.volume) { Cast.volume = q; Os.changed(); } if (w > 260 && Cast.playing()) bars(u, bx + 156, by, w - 240, 12, 0xFFEC6096);
        }
        private float wish = -1;
        /** What everybody has put in: a touch plays it, a button puts it among his own. */
        private void shared(Ui u, int X, int Y, int w, int H) {
            Lib.ask(); List<Lib.One> l = Lib.list(tab == 2, find); int top = Y; boolean bare = Lib.all.stream().noneMatch(o -> o.film() == (tab == 2));
            if (Os.boss && !Lib.tool && Lib.heard) { int n = u.wrap(L("На сервере нет ffmpeg: видео, гифки и m4a не придут. Команда для сервера: apt install -y ffmpeg", "The server has no ffmpeg: no films, GIFs or m4a will come. For its console: apt install -y ffmpeg"), X + 3, top + 2, w - 8, AMBER); top += n + 4; }
            if (bare && find.isBlank()) { int n = u.wrap(tab == 2 ? L("Кинь видео в наш чат в Телеграме или Дискорде, и через минуту оно появится здесь у всех.", "Send a film into our chat in Telegram or Discord, and in a minute everybody has it here.") : L("Кинь песню файлом в наш чат в Телеграме или Дискорде, и через минуту она появится здесь у всех.", "Send a song as a file into our chat in Telegram or Discord, and in a minute everybody has it here."), X + 3, top + 2, w - 8, DIM); top += n + 5; }
            int room = Y + H - top, o = u.roll("lib" + tab, X, top, w, room, l.size() * 24), y = top - o;
            for (Lib.One s : l) {
                if (y > top - 24 && y < top + room) {
                    boolean on = Lib.plays(s), comes = Lib.waits(s); int bw = w - 4, right = X + bw - 3; u.soft(X, y, bw, 22, on ? 0xFF2A2030 : u.in(X, y, bw, 22) ? 0xFF1C2527 : CARD); u.mid(on && Cast.playing() ? "||" : tab == 2 ? "►" : "♪", X + 2, y + 7, 14, on ? 0xFFEC6096 : Os.accent());
                    boolean took = false; if (s.id() > 0 && s.mine()) { u.spot("drop:" + s.name(), right - 14, y + 4, 14, 14); if (u.button("×", right - 14, y + 4, 14, 14)) { Os.send("shelf.del", "id", s.id()); Lib.ask(); took = true; } right -= 17; }
                    if (s.id() > 0 && Os.boss && !s.hash().isEmpty()) { u.spot("air:" + s.name(), right - 30, y + 4, 30, 14); if (u.button(L("Эфир", "Air"), right - 30, y + 4, 30, 14)) { Os.send("shelf.air", "id", s.id(), "s", tab == 2 ? L("Чат ТВ", "Chat TV") : L("100.5 Чат FM", "100.5 Chat FM")); took = true; } right -= 33; }
                    if (Lib.saved(s)) { u.mid("✓", right - 30, y + 7, 30, 0xFF7CE0A0); right -= 33; } else { u.spot("save:" + s.name(), right - 30, y + 4, 30, 14); if (u.button(L("Себе", "Save"), right - 30, y + 4, 30, 14)) { Lib.save(s); took = true; } right -= 33; }
                    int tx = X + 18, tw = right - tx - 2; u.text(s.name(), tx, y + 3, on ? 0xFFFFD0E4 : INK, tw); int bx = tx; if (!s.via().isEmpty()) bx += AppLink.badge(u, s.via(), tx, y + 12);
                    String under = comes ? Lib.coming() <= 0 ? L("сервер готовит…", "being made ready…") : L("загрузка ", "loading ") + (int) (Lib.coming() * 100) + "%" : !s.wrong().isEmpty() && s.hash().isEmpty() ? Saved.brief(s.wrong()) : s.by() + (s.secs() > 0 ? " · " + time(s.secs() * 1000) : "") + (s.size() > 0 ? " · " + AppsNet.Chat.size(s.size()) : ""); u.text(under, bx, y + 13, comes ? AMBER : !s.wrong().isEmpty() && s.hash().isEmpty() ? RED : DIM, right - bx - 2);
                    u.spot("lib:" + s.name(), X, y, Math.max(20, tw), 22); if (!took && u.tapped(X, y, right - X, 22)) Lib.play(s, l);
                }
                y += 24;
            }
            u.rolled();
        }
    }
    /** One picture over the whole screen. */
    public static final class Look extends Screen {
        private final Screen back; private final List<Path> l; private int i; private final Pics.Pic one;
        /** A photograph out of a message: its sum, and who sent it. Shown as large as the screen is, from the whole file. */
        private String sum, from = "";
        static void open(String hash, String by) { Minecraft mc = Minecraft.getInstance(); Look k = new Look(mc.screen, List.of(), 0, null); k.sum = hash; k.from = by; mc.setScreen(k); }
        private Os.Msg moving;
        /** A sticker or a GIF as large as the screen lets it be. */
        static void open(Os.Msg m) { Minecraft mc = Minecraft.getInstance(); Look k = new Look(mc.screen, List.of(), 0, null); k.moving = m; k.from = m.by; mc.setScreen(k); }
        private void keep() {
            byte[] b = Store.get(sum); if (b == null || b.length < 4) return;
            try { Path d = Store.media().resolve("photo"); Files.createDirectories(d); String n = "from_" + from.replaceAll("[^A-Za-z0-9_\\-]", "") + "_" + sum.substring(0, 8) + ((b[0] & 255) == 0x89 ? ".png" : ".jpg"); Files.write(d.resolve(n), b); Os.note(L("Сохранено в «Фото»: ", "Saved to Photos: ") + n); }
            catch (IOException e) { Os.note(L("Не сохранилось", "Could not be saved")); }
        }
        static void open(List<Path> l, int i) { Minecraft mc = Minecraft.getInstance(); mc.setScreen(new Look(mc.screen, l, i, null)); }
        static void open(Pics.Pic p) { Minecraft mc = Minecraft.getInstance(); mc.setScreen(new Look(mc.screen, List.of(), 0, p)); }
        private Look(Screen b, List<Path> l, int i, Pics.Pic p) { super(Component.literal("photo")); back = b; this.l = l; this.i = i; one = p; }
        @Override
        protected void init() {
            int y = height - 22, x = width / 2; add(L("Назад", "Back"), x - 158, y, 60, this::onClose); if (moving != null) return; if (sum != null) { add(L("Сохранить себе", "Save"), x - 94, y, 96, this::keep); return; } if (one != null) return; add("‹", x - 94, y, 24, () -> i = Math.floorMod(i - 1, l.size())); add("›", x - 66, y, 24, () -> i = Math.floorMod(i + 1, l.size()));
            add(L("На рабочий стол", "As wallpaper"), x - 38, y, 100, () -> { Os.set.wall = "photo"; Os.set.photo = l.get(i).toAbsolutePath().toString(); Os.changed(); Os.note(L("Обои заменены", "Wallpaper changed")); }); add(L("Удалить", "Delete"), x + 66, y, 60, () -> { if (sure != i) { sure = i; Os.note(L("Нажми ещё раз, чтобы удалить", "Press again to delete")); return; } try { Files.deleteIfExists(l.get(i)); } catch (IOException ignored) { } onClose(); });
        }
        private int sure = -1;
        private void add(String s, int x, int y, int w, Runnable r) { addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal(s), b -> r.run()).bounds(x, y, w, 18).build()); }
        @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0xF4060909); }
        @Override public void render(GuiGraphics g, int mx, int my, float pt) { Ui u = new Ui(); u.g = g; if (moving != null) { int s = Math.min(width - 12, height - 40); if (Stick.of(moving).sticker()) s = Math.min(s, 256); Stick.draw(u, moving, width / 2 - (width - 12) / 2, 6 + (height - 34 - Math.min(height - 34, s)) / 2, width - 12, Math.min(height - 34, s)); g.drawString(font, from, x0(), height - 17, 0xFF8FA09A); super.render(g, mx, my, pt); return; } Pics.Pic p = sum != null ? Pics.sent(sum, Pics.screen()) : one != null ? one : Pics.file(l.get(i), Pics.screen()); if (p != null && p.id != null) u.fit(p.id, p.w, p.h, 6, 6, width - 12, height - 34); else g.drawCenteredString(font, p != null && p.bad ? L("Не открывается", "Cannot open") : "…", width / 2, height / 2, 0xFF8FA09A); if (sum != null && !from.isEmpty()) g.drawString(font, from, x0(), height - 17, 0xFF8FA09A); super.render(g, mx, my, pt); }
        private int x0() { return width / 2 + 10; }
        @Override public void onClose() { minecraft.setScreen(back); }
        @Override public boolean isPauseScreen() { return false; }
    }

    // ================================================================== the camera
    public static final class Photo extends App {
        @Override public void frame(Ui u) { u.icon("photo", u.x + u.w / 2 - 24, u.y + u.h / 2 - 50, 48); u.wrap(L("Видоискатель откроется на весь экран. Поворачивай пальцем или мышью, жми красную кнопку. Надпись вверху справа: размер снимка. «Видео» пишет ролик и снимает дальше, когда камеру убрал. Всё лежит в «Медиа».", "The viewfinder fills the screen. Turn with the finger or the mouse and press the red button. The word at the top right is the size of the picture. Film records, and goes on when the camera is put away. Everything is in Media."), u.x + 20, u.y + u.h / 2 + 6, u.w - 40, DIM); if (u.button(L("Открыть камеру", "Open the camera"), u.x + u.w / 2 - 55, u.y + u.h - 26, 110, 18)) Finder.open(); }
    }
    /** The world as it is, a frame around it and one red button. */
    public static final class Finder extends Screen {
        private final Screen back; private boolean shoot; private long flash; private static float zoom = 1; public static boolean open; public static int taken;
        static void open() { Minecraft mc = Minecraft.getInstance(); mc.setScreen(new Finder(mc.screen)); }
        private Finder(Screen b) { super(Component.literal("camera")); back = b; }
        private boolean hid;
        @Override protected void init() { if (!open) hid = minecraft.options.hideGui; open = true; minecraft.options.hideGui = true; } @Override public void removed() { open = false; minecraft.options.hideGui = hid; if (Shots.filming()) Os.note(L("Камера снимает дальше то, что видишь ты. Остановить: открой камеру и нажми на время записи", "The camera films on what you see. To stop: open the camera and tap the time")); }
        public static float zoom() { return open ? zoom : 1; }
        public void shoot() { shoot = true; }
        @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }
        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            if (shoot) { shoot = false; flash = System.currentTimeMillis(); Os.sound(MonolithF35B.SND_OS_SHUTTER, 0.8f); Shots.photo(Finder::keep); }
            java.util.function.Consumer<NativeImage> plain = Shots.plain();
            if (plain != null) { Screenshot.takeScreenshot(minecraft.getMainRenderTarget(), plain); return; }     // the world is drawn by now, the glass over it is not
            Shots.frame(minecraft);
            int c = 0xB0FFFFFF, a = 14, r = width - 58, b = height - 14; for (int[] q : new int[][]{{a, a, 1, 1}, {r, a, -1, 1}, {a, b, 1, -1}, {r, b, -1, -1}}) { g.fill(Math.min(q[0], q[0] + q[2] * 18), q[1], Math.max(q[0], q[0] + q[2] * 18), q[1] + 1, c); g.fill(q[0], Math.min(q[1], q[1] + q[3] * 18), q[0] + 1, Math.max(q[1], q[1] + q[3] * 18), c); }
            for (int i = 1; i < 3; i++) { g.fill(a + (r - a) * i / 3, a, a + (r - a) * i / 3 + 1, b, 0x28FFFFFF); g.fill(a, a + (b - a) * i / 3, r, a + (b - a) * i / 3 + 1, 0x28FFFFFF); }
            g.fill(width - 46, 0, width, height, 0xA0080C0C); int x = width - 23, y = height / 2; g.fill(x - 15, y - 15, x + 15, y + 15, 0xFFF0F4F0); g.fill(x - 13, y - 13, x + 13, y + 13, 0xFF20282A); g.fill(x - 11, y - 11, x + 11, y + 11, 0xFFE84A3C); g.drawCenteredString(font, String.format(java.util.Locale.ROOT, "×%.1f", zoom), x, y - 38, 0xFFF0F4F0); g.drawCenteredString(font, "+", x, y - 54, 0xFFF0F4F0); g.drawCenteredString(font, "−", x, y - 24, 0xFFF0F4F0); g.drawCenteredString(font, L("Готово", "Done"), x, height - 16, 0xFFF0F4F0);
            g.drawCenteredString(font, Shots.name(Os.set.shot), x, 6, 0xFFF0F4F0);                                // how large a photograph is taken: tap to change
            boolean rec = Shots.filming(); int ry = y + 30; g.fill(x - 15, ry - 7, x + 15, ry + 7, rec ? 0xFFE84A3C : 0xFF20282A); g.fill(x - 14, ry - 6, x + 14, ry + 6, rec ? 0xFF7A1A14 : 0xFF2C3638);
            g.drawCenteredString(font, rec ? (System.currentTimeMillis() / 500 % 2 == 0 ? "● " : "  ") + time(Shots.seconds() * 1000) : L("Видео", "Film"), x, ry - 4, rec ? 0xFFFFD8D2 : 0xFFF0F4F0);
            long f = System.currentTimeMillis() - flash; if (f < 220) g.fill(0, 0, width, height, Ui.fade(0xFFFFFF, (int) (200 * (1 - f / 220f))));
        }
        static void keep(NativeImage im) {
            Store.WORK.execute(() -> {
                try (im) { Path d = Store.media().resolve("photo"); Files.createDirectories(d); String n = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss")); Path f = d.resolve(n + ".png"); for (int i = 2; Files.exists(f); i++) f = d.resolve(n + " " + i + ".png"); im.writeToFile(f); Minecraft.getInstance().execute(() -> { taken++; Os.note(L("Фото сохранено", "Photo saved")); }); } catch (IOException e) { System.err.println("[monolith_f35b] photo: " + e); }
            });
        }
        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
            if (e.x() < width - 46) return true; double y = e.y() - height / 2.0; if (e.y() < 18) { Os.set.shot = (Os.set.shot + 1) % 3; Os.changed(); Os.note(L("Фото: ", "Photo: ") + Shots.name(Os.set.shot)); } else if (y < -46 && y > -64) zoom = Math.min(8, zoom + 0.5f); else if (y < -16 && y > -30) zoom = Math.max(1, zoom - 0.5f); else if (Math.abs(y) < 18) shoot = true; else if (y > 21 && y < 39) Shots.film(!Shots.filming()); else if (e.y() > height - 26) onClose(); return true;
        }
        @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { var p = minecraft.player; double k = 2.0 / zoom; p.turn(-dx * k, -dy * k); return true; }
        @Override public boolean mouseScrolled(double x, double y, double a, double b) { zoom = Math.max(1, Math.min(8, zoom + (float) b * 0.5f)); return true; }
        @Override public boolean keyPressed(KeyEvent e) { if (e.key() == 256) { onClose(); return true; } if (e.key() == 32 || e.key() == 257) shoot = true; return true; }
        @Override public void onClose() { minecraft.setScreen(back); }
        @Override public boolean isPauseScreen() { return false; }
    }

    // ================================================================== onto the server
    private static byte[] up; private static String upName, upDir; private static boolean upTv; private static long upHeard;
    /** Which station should it go to? Asked in a small window. */
    public static final class Send extends Screen {
        private final Screen back; private final Path p; private final boolean tv; private net.minecraft.client.gui.components.EditBox name;
        static void open(Path p, boolean tv) { Minecraft mc = Minecraft.getInstance(); mc.setScreen(new Send(mc.screen, p, tv)); }
        private Send(Screen b, Path p, boolean tv) { super(Component.literal("send")); back = b; this.p = p; this.tv = tv; }
        @Override
        protected void init() {
            int x = width / 2 - 100, y = height / 2 - 10; name = addRenderableWidget(new net.minecraft.client.gui.components.EditBox(font, x, y, 200, 18, Component.empty())); name.setMaxLength(60); name.setValue(tv ? "" : "99.5 Моя волна"); name.setHint(Component.literal(L("пусто — без папки", "empty: no folder")));
            put(L("Отправить", "Send"), x, y + 26, 98, () -> { send(p, name.getValue().trim(), tv); onClose(); }); put(L("Отмена", "Cancel"), x + 102, y + 26, 98, this::onClose);
        }
        private void put(String s, int x, int y, int w, Runnable r) { addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal(s), b -> r.run()).bounds(x, y, w, 20).build()); }
        @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0xE0080C0E); g.drawCenteredString(font, Media.title(p), width / 2, height / 2 - 46, 0xFFE4ECE8); g.drawCenteredString(font, L("На какую станцию? Можно с частотой: 99.5 Моя волна", "On which station? With a frequency if you like: 99.5 My wave"), width / 2, height / 2 - 30, 0xFF8FA09A); }
        @Override public void onClose() { minecraft.setScreen(back); }
        @Override public boolean isPauseScreen() { return false; }
    }
    public static void send(Path p, String station, boolean tv) {
        if (up != null) { Os.note(L("Сначала закончу прошлый файл", "The last file first")); return; }
        try { if (Files.size(p) > Media.MOST) { Os.note(L("Файл больше 96 МБ", "The file is larger than 96 MB")); return; } up = Files.readAllBytes(p); } catch (IOException e) { Os.note(L("Файл не читается", "Cannot read the file")); return; }
        upName = p.getFileName().toString(); upDir = station; upTv = tv; piece(0); Os.note(L("Загружаю на сервер: ", "Uploading: ") + Media.title(p));
    }
    private static void piece(long at) { byte[] d = java.util.Arrays.copyOfRange(up, (int) at, (int) Math.min(up.length, at + 28000)); upHeard = System.currentTimeMillis(); Os.send("up", "tv", upTv, "s", upDir, "n", upName, "o", at, "all", (long) up.length, "d", d); }
    static void uploadNext(CompoundTag t) { if (up == null) return; long at = t.getLongOr("o", 0); if (at >= up.length) { Os.note(L("В эфире: ", "On air: ") + upName); up = null; return; } piece(at); }
    static void tick() { if (up != null && System.currentTimeMillis() - upHeard > 15_000) { up = null; Os.note(L("Сервер не ответил, файл не загружен", "The server did not answer, nothing was uploaded")); } }
    /** Files dropped on the window go into the own folder. */
    static void dropped(List<Path> l) {
        int n = 0; for (Path p : l) { String f = p.getFileName().toString(), k = f.matches(Media.SOUND) ? "music" : f.matches(Media.PICTURE) ? "photo" : f.matches(Media.VIDEO) ? "video" : null; if (k == null || !Files.isRegularFile(p)) continue; try { Path d = Store.media().resolve(k); Files.createDirectories(d); Files.copy(p, d.resolve(f), java.nio.file.StandardCopyOption.REPLACE_EXISTING); n++; } catch (IOException ignored) { } }
        Os.note(n > 0 ? L("Добавлено файлов: ", "Files added: ") + n : L("Подходят ogg, mp3, wav, png, jpg и avi", "Only ogg, mp3, wav, png, jpg and avi will do"));
    }
    static int room() { return OsServer.CHUNK; }
    private AppsMedia() { }
}
