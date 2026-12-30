package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Fit;
import com.monolith.f35b.os.Media;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;

import static com.monolith.f35b.client.os.Os.L;

/** A voice, a song or a film out of a message, heard and seen where it stands in the talk. Nothing is put among his own files: for that there is Download. */
public final class Play {
    private static Os.Msg what; private static boolean waiting, opening; private static long begun; private static Cast.Voice voice; private static byte[] sound; private static int ms, stopped; static Reel.Film film;

    public static boolean is(Os.Msg m) { return what != null && what.id == m.id && what.ch.equals(m.ch); }
    public static boolean waiting() { return waiting; }
    public static boolean playing() { return voice != null; }
    public static int length() { return ms; }
    public static int at() { if (voice == null) return stopped; Cast.Feed f = voice.feed; return (int) Math.max(0, Math.min(ms, f.from + (Cast.now() - f.begun))); }
    /** From 0 to 1 while it comes. */
    static float coming() { if (!waiting || what == null) return -1; if (what.fh.isEmpty()) return 0; float k = Store.progress(what.fh); return k < 0 ? 0.99f : k; }
    /** The button in the card: begins, stops where it is, goes on. */
    public static void press(Os.Msg m) {
        if (is(m)) { if (waiting) stop(); else if (playing()) pause(); else go(at() >= ms - 150 ? 0 : at()); return; }
        stop(); what = m; waiting = true; m.wrong = ""; if (m.fh.isEmpty()) Os.send("file", "ch", m.ch, "id", m.id); else Store.get(m.fh);
    }
    /** The server has the file ready now, or has said why not. */
    static void heard(Os.Msg m) { if (is(m) && waiting && !m.wrong.isEmpty()) stop(); }
    static void go(int from) {
        if (what == null || sound == null) return; if (voice != null) voice.end(); voice = null; stopped = Math.max(0, Math.min(ms, from));
        if (Cast.on) Cast.on(false); Cast.watch(null); if (Cast.playing()) Cast.pause();
        try { voice = Cast.start(sound.length == 0 ? new Quiet(stopped, ms) : new Cast.FileFeed(sound, stopped), Cast.volume, null); begun = System.currentTimeMillis(); } catch (IOException e) { stop(); Os.note(L("Не играет", "It does not play")); }
    }
    public static void pause() { if (voice == null) return; stopped = at(); voice.end(); voice = null; }
    public static void stop() { if (voice != null) voice.end(); voice = null; what = null; waiting = opening = false; sound = null; film = null; ms = stopped = 0; }
    /** A film without sound still has a clock. */
    private static final class Quiet extends Cast.Feed { private final int all; Quiet(int from, int all) { super(true); this.from = from; this.all = all; } @Override int fill(short[] s, int at, int n) { return clock() - begun + from > all ? 0 : n; } }

    static void tick(Minecraft mc) {
        if (what == null || mc.isPaused()) return;
        if (waiting && !opening && !what.fh.isEmpty()) {
            byte[] b = Store.get(what.fh); if (b == null) return; opening = true; Os.Msg m = what; boolean moving = m.fk.equals("video");
            Store.WORK.execute(() -> {
                byte[] s = null; Reel.Film f = null; int len = 0;
                try { if (moving) { f = new Reel.Film(b); s = f.sound; len = f.ms(); } else { byte[] w = Fit.opus(b) ? Fit.voice(b) : null; s = w == null ? b : w; len = Media.millis(s); } } catch (IOException | Fit.No | RuntimeException e) { System.err.println("[monolith_f35b] play: " + e); }
                byte[] snd = s; Reel.Film fi = f; int n = len; mc.execute(() -> { if (what != m || !waiting) return; waiting = opening = false; if (snd == null || n < 100) { stop(); Os.note(L("Файл не читается", "The file does not read")); return; } sound = snd; film = fi; ms = n; go(0); });
            });
            return;
        }
        if (voice != null) { voice.loud = Cast.volume; if (!voice.alive() && System.currentTimeMillis() - begun > 1500 || at() >= ms) { voice.end(); voice = null; stopped = film != null ? ms : 0; } }
    }

    /** A film out of a message over the whole screen. */
    public static final class Cine extends Screen {
        private final Screen back; private final Os.Msg m; private Button go;
        static void open(Os.Msg m) { Minecraft mc = Minecraft.getInstance(); mc.setScreen(new Cine(mc.screen, m)); if (!is(m)) press(m); else if (!playing() && !waiting()) press(m); }
        private Cine(Screen b, Os.Msg m) { super(Component.literal("film")); back = b; this.m = m; }
        @Override protected void init() {
            int y = height - 22, x = width / 2; add(L("Назад", "Back"), x - 150, y, 56, this::onClose); add("-10", x - 90, y, 30, () -> hop(-10_000)); go = add("►", x - 56, y, 40, () -> { if (is(m)) press(m); else open(m); }); add("+10", x - 12, y, 30, () -> hop(10_000));
            add(L("Скачать", "Download"), x + 22, y, 76, () -> { if (Saved.has(m)) Os.note(L("Уже лежит в «Плеере»", "It is in the Player already")); else Saved.ask(m); });
        }
        private void hop(int by) { if (is(m) && !waiting()) go(at() + by); }
        private Button add(String s, int x, int y, int w, Runnable r) { return addRenderableWidget(Button.builder(Component.literal(s), b -> r.run()).bounds(x, y, w, 18).build()); }
        @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0xFF000000); }
        @Override public void render(GuiGraphics g, int mx, int my, float pt) {
            Ui u = new Ui(); u.g = g; int h = height - 38;
            if (is(m) && film != null) { Reel r = Reel.of("sent"); r.show(film, at()); if (r.id != null) u.fit(r.id, r.w, r.h, 0, 4, width, h - 4); }
            else { float k = coming(); g.drawCenteredString(font, k >= 0 ? k < 0.01f ? L("сервер готовит видео…", "the server makes it ready…") : L("загрузка ", "loading ") + (int) (k * 100) + "%" : m.wrong.isEmpty() ? "…" : Saved.why(m.wrong), width / 2, height / 2 - 8, 0xFFB8C8C0); }
            int all = Math.max(1, length()), w = width - 24, y = height - 32; g.fill(12, y, 12 + w, y + 3, 0xFF26302F); if (is(m)) g.fill(12, y, 12 + (int) ((long) w * at() / all), y + 3, Os.accent());
            go.setMessage(Component.literal(is(m) && playing() ? "||" : "►")); super.render(g, mx, my, pt); String t = AppsMedia.time(is(m) ? at() : 0) + " / " + AppsMedia.time(length()); g.drawString(font, t, width - 10 - font.width(t), height - 17, 0xFFB8C8C0);
        }
        @Override public void onClose() { stop(); minecraft.setScreen(back); }
        @Override public boolean isPauseScreen() { return false; }
    }
    private Play() { }
}
