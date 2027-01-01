package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.Moving;
import com.monolith.f35b.os.Pack;
import net.minecraft.client.renderer.RenderPipelines;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** Stickers and GIFs in the talks: those of the mod, and those that have been said here before, whoever brought them. */
final class Stick {
    /** Which shelf is open: stickers, GIFs, phrases. */
    static int tab;
    /** The widest one in a talk, and the place of one on the shelf. */
    static final int LARGE = 84, CELL = 44;

    /** How much room it takes in a line of this width; nothing for a message that carries none. */
    static int[] box(Os.Msg m, int mw) {
        Moving v = of(m); if (v == null) return NONE; double most = v.sticker() ? Math.min(LARGE, mw / 2) : Math.min(150, mw * 4 / 5 - 8), k = Math.min(most / v.w(), (v.sticker() ? most : 104.0) / v.h()); return new int[]{Math.max(8, (int) Math.round(v.w() * k)), Math.max(8, (int) Math.round(v.h() * k))};
    }
    private static final int[] NONE = {0, 0};
    static Moving of(Os.Msg m) { if (m.mv != null) return m.mv; if (m.st.isEmpty()) return null; Pack.One o = Pack.all().get(m.st); return o == null ? null : o.m(); }
    private static String key(Os.Msg m) { return m.st.isEmpty() ? m.pic : "res:stick/" + m.st + ".png"; }
    /** What it says in a word, for a card and for whoever cannot see it. */
    static String word(Os.Msg m) { Pack.One o = m.st.isEmpty() ? null : Pack.all().get(m.st); return o != null ? o.sign() + " " + L("Стикер: ", "Sticker: ") + L(o.ru(), o.en()) : (m.sign.isEmpty() ? "" : m.sign + " ") + (m.mv != null && m.mv.sticker() ? L("Стикер", "Sticker") : "GIF"); }
    static void draw(Ui u, Os.Msg m, int x, int y, int w, int h) { draw(u, key(m), of(m), x, y, w, h); }
    /** The moment of now in this box, as large as it goes in. */
    static boolean draw(Ui u, String key, Moving v, int x, int y, int w, int h) {
        Pics.Pic p = Pics.sent(key, 2048); if (p == null || p.id == null) { float k = Store.progress(key); u.mid(p != null && p.bad ? "?" : k > 0 ? (int) (k * 100) + "%" : "…", x, y + h / 2 - 4, w, DIM); return false; }
        long now = System.currentTimeMillis(); int i = v.at(now), fw = p.w / v.cols(), rows = (v.n() + v.cols() - 1) / v.cols(), fh = p.h / rows; double k = Math.min(w / (double) v.w(), h / (double) v.h()); int a = Math.max(1, (int) Math.round(v.w() * k)), b = Math.max(1, (int) Math.round(v.h() * k)), dx = x + (w - a) / 2, dy = y + (h - b) / 2;
        if (v.soft()) { double s = Math.sin(now / 260.0); int q = (int) Math.round(b * .03 * s); b -= q; dy += q; a += q; dx -= q / 2; }                    // it moves where it was made; here it breathes at least
        u.g.blit(RenderPipelines.GUI_TEXTURED, p.id, dx, dy, i % v.cols() * fw + .5f, i / v.cols() * fh + .5f, a, b, fw - 1, fh - 1, p.w, p.h); return true;
    }

    /** What has been said in the talks, each once, the newest first. */
    private static List<Os.Msg> said(boolean sticker, int most) {
        Map<String, Os.Msg> l = new LinkedHashMap<>(); List<Os.Msg> all = new ArrayList<>(); for (List<Os.Msg> t : Os.CHAT.values()) for (Os.Msg m : t) if (m.mv != null && m.mv.sticker() == sticker && !m.pic.isEmpty()) all.add(m); all.sort((a, b) -> Long.compare(b.time, a.time)); for (Os.Msg m : all) { if (l.size() >= most) break; l.putIfAbsent(m.pic, m); } return new ArrayList<>(l.values());
    }
    private static List<Path> films = List.of(); private static long looked;
    /** The shelf of stickers or that of GIFs. @return that something was taken from it */
    static boolean shelf(Ui u, boolean gifs, String ch, int x, int y, int w, int h) { return gifs ? gifs(u, ch, x, y, w, h) : stickers(u, ch, x, y, w, h); }
    private static boolean stickers(Ui u, String ch, int x, int y, int w, int h) {
        boolean took = false; int cols = Math.max(2, w / CELL), cw = w / cols; List<Os.Msg> old = said(true, cols * 2); List<Pack.One> own = new ArrayList<>(Pack.all().values()); int a = (old.size() + cols - 1) / cols, b = (own.size() + cols - 1) / cols, all = (old.isEmpty() ? 0 : 12 + a * CELL) + 12 + b * CELL, o = u.roll("stick", x, y, w, h, all), at = y - o;
        u.text(L("Наши", "Ours"), x + 2, at + 2, DIM); at += 12;
        for (int i = 0; i < own.size(); i++) { Pack.One s = own.get(i); int px = x + i % cols * cw, py = at + i / cols * CELL; if (py < y - CELL || py > y + h) continue; if (u.in(px, py, cw - 2, CELL - 2)) u.soft(px, py, cw - 2, CELL - 2, 0xFF22312F); draw(u, "res:stick/" + s.id() + ".png", s.m(), px + 2, py + 1, cw - 6, CELL - 4); u.spot("st:" + s.id(), px, py, cw - 2, CELL - 2); if (u.tapped(px, py, cw - 2, CELL - 2)) { AppsNet.Chat.stick(ch, "st", s.id()); took = true; } }
        at += b * CELL; if (!old.isEmpty()) { u.text(L("Были в чате", "From the talks"), x + 2, at + 2, DIM); at += 12; took |= again(u, ch, old, x, at, cw, CELL, cols, y, h); }
        u.rolled(); return took;
    }
    private static boolean again(Ui u, String ch, List<Os.Msg> l, int x, int at, int cw, int rh, int cols, int y, int h) {
        boolean took = false; for (int i = 0; i < l.size(); i++) { Os.Msg m = l.get(i); int px = x + i % cols * cw, py = at + i / cols * rh; if (py < y - rh || py > y + h) continue; u.soft(px, py, cw - 2, rh - 2, u.in(px, py, cw - 2, rh - 2) ? 0xFF22312F : m.mv.sticker() ? 0xFF101617 : 0xFF0A0F10); draw(u, m, px + 1, py + 1, cw - 4, rh - 4); u.spot("re:" + m.pic, px, py, cw - 2, rh - 2); if (u.tapped(px, py, cw - 2, rh - 2)) { AppsNet.Chat.stick(ch, "re", m.pic); took = true; } } return took;
    }
    private static boolean gifs(Ui u, String ch, int x, int y, int w, int h) {
        boolean took = false; if (System.currentTimeMillis() - looked > 4000) { looked = System.currentTimeMillis(); films = Os.clip > 0 ? AppsMedia.files(Media.VIDEO, true) : List.of(); } int cols = Math.max(2, w / 70), cw = w / cols, rh = 52; List<Os.Msg> old = said(false, 30); int rows = (old.size() + cols - 1) / cols, hint = old.isEmpty() ? 24 : 0, all = 12 + hint + rows * rh + (films.isEmpty() ? 0 : 14 + Math.min(40, films.size()) * 18), o = u.roll("gifs", x, y, w, h, all), at = y - o;
        u.text(L("Были в чате", "From the talks"), x + 2, at + 2, DIM); at += 12; if (old.isEmpty()) { u.wrap(L("Пока пусто. Кинь гифку в наш чат в Телеграме или Дискорде, и она ляжет сюда.", "Empty so far. Send a GIF into our chat in Telegram or Discord, and it will lie here."), x + 4, at + 2, w - 8, 0xFF8FA09A); at += hint; }
        took |= again(u, ch, old, x, at, cw, rh, cols, y, h); at += rows * rh;
        if (!films.isEmpty()) {
            u.text(L("Гифка из своего видео, первые 7 секунд", "A GIF of a film of mine, its first 7 seconds"), x + 2, at + 3, DIM, w - 4); at += 14;
            for (int i = 0; i < Math.min(40, films.size()); i++) { Path p = films.get(i); int py = at + i * 18; if (py < y - 18 || py > y + h) continue; u.soft(x, py, w - 4, 16, u.in(x, py, w - 4, 16) ? 0xFF22312F : CARD); u.text("GIF", x + 5, py + 4, Os.accent()); u.text(Media.title(p), x + 27, py + 4, INK, w - 38); u.spot("gif:" + Media.title(p), x, py, w - 4, 16); if (u.tapped(x, py, w - 4, 16)) { if (Files.isRegularFile(p)) ClipUp.gif(ch, p); took = true; } }
        }
        u.rolled(); return took;
    }
    private Stick() { }
}
