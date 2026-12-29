package com.monolith.f35b.client.os;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * The camera of the pocket computer. A photograph is not a copy of the screen: the world is drawn once more for it alone, 1080 lines high whatever the
 * screen has, so a phone that draws the game small still takes a full picture. And a film: what the lens sees, sixteen pictures a second, written as
 * the kind of file the player and the television of this game show.
 */
public final class Shots {
    /** {@link Os.Settings#shot}: as the screen is; 1080 lines; 1080 lines drawn at twice the size and brought down, which smooths every edge. */
    public static final int SCREEN = 0, HD = 1, FINE = 2;
    public static String name(int q) { return q <= SCREEN ? Os.L("экран", "screen") : q == HD ? "HD" : "HD+"; }

    private static Consumer<NativeImage> wanted, plain;
    /** The large picture did not work on this machine once: it is not tried again until the game is started anew. */
    private static boolean broken;

    /** Asked by the viewfinder. Taken at the next tick, between two pictures of the game, not in the middle of one. */
    public static void photo(Consumer<NativeImage> keep) { wanted = keep; }
    /** The viewfinder takes the screen as it is when this is not null: asked for so, or the large picture has failed. Handed over once. */
    static Consumer<NativeImage> plain() { Consumer<NativeImage> p = plain; plain = null; return p; }
    private static int even(double v) { return Math.max(2, (int) Math.round(v / 2) * 2); }
    /** Width and height the world is drawn at for a photograph of this quality on a screen of this size, and by how much it is brought down afterwards. */
    public static int[] size(int w0, int h0, int q) {
        if (q <= SCREEN) return new int[]{w0, h0, 1};
        int k = q >= FINE ? 2 : 1, h = Math.max(h0, 1080), w = even(h * (double) w0 / h0);
        double most = Math.max(w, h) * k / 4096.0; if (most > 1) { w = even(w / most); h = even(h / most); }                   // no graphics card is asked for more than it surely has
        return new int[]{w * k, h * k, k};
    }

    static void tick(Minecraft mc) {
        Consumer<NativeImage> keep = wanted; wanted = null;
        if (keep != null) take(mc, keep);
        Film f = film; if (f == null) return;
        if (System.currentTimeMillis() - f.began > Film.MOST || f.full || mc.level == null) { film(false); return; }
        if (keep == null && !AppsMedia.Finder.open && CamScreen.now == null && !mc.isPaused()) { if (f.from != null) f.apart(mc); else f.grab(mc); }          // the viewfinder is put away: the camera films on, what the player sees and as he sees it; or what the camera on its tripod sees
    }
    private static void take(Minecraft mc, Consumer<NativeImage> keep) {
        RenderTarget rt = mc.getMainRenderTarget(); Window win = mc.getWindow(); int w0 = win.getWidth(), h0 = win.getHeight();
        int[] s = size(w0, h0, Os.set.shot);
        if (broken || mc.level == null || mc.player == null || w0 < 2 || h0 < 2 || s[0] == w0 && s[1] == h0 && s[2] == 1) { plain = keep; return; }
        boolean done = false;
        try {
            mc.gameRenderer.setRenderBlockOutline(false);
            win.setWidth(s[0]); win.setHeight(s[1]); rt.resize(s[0], s[1]);
            mc.gameRenderer.updateCamera(DeltaTracker.ONE);
            mc.gameRenderer.renderLevel(DeltaTracker.ONE);
            Screenshot.takeScreenshot(rt, s[2], keep); done = true;
        } catch (RuntimeException | LinkageError e) {
            broken = true; System.err.println("[monolith_f35b] photo: the large picture does not work here, the screen is taken as it is: " + e);
        } finally {
            win.setWidth(w0); win.setHeight(h0); rt.resize(w0, h0); mc.gameRenderer.setRenderBlockOutline(true);
        }
        if (!done) plain = keep;
    }

    // ------------------------------------------------------------------ a film
    /** Set while one picture is drawn out of a camera that stands apart from the player. Read by CameraMixin. */
    public static volatile boolean lens; public static net.minecraft.world.phys.Vec3 lensEye = net.minecraft.world.phys.Vec3.ZERO; public static float lensYaw, lensPitch;
    /** A tripod with a hand on it: asked before every picture is drawn, with how far the game is between two ticks, to turn the lens after what it films. Null: the lens stands as it was set. */
    public static volatile java.util.function.Consumer<Float> follow;
    private static volatile Film film;
    /** The camera the film is taken out of, or 0: the player's own eyes. */
    public static long from() { Film f = film; return f == null || f.from == null ? 0 : f.cam; }
    public static boolean filming() { return film != null; }
    public static int seconds() { Film f = film; return f == null ? 0 : (int) ((System.currentTimeMillis() - f.began) / 1000); }
    /** Begins, or ends and keeps what there is. */
    public static void film(boolean on) { film(on, null); }
    /**
     * @param out a camera that stands apart, or null. Its picture is filmed while the player looks through it, and after he has put it away too:
     * then the world is drawn once more from there for every picture of the film, and he can walk into his own shot.
     */
    public static void film(boolean on, CamScreen out) {
        if (on && film == null) { try { Film f = new Film(); aim(f, out); film = f; Os.send("film", "on", true, "cam", f.from == null ? 0L : f.cam); } catch (IOException e) { Os.note(Os.L("Не удалось начать запись", "Could not start filming")); } }
        else if (!on && film != null) { Film f = film; film = null; Os.send("film", "on", false); Store.WORK.execute(f::finish); }
    }
    private static void aim(Film f, CamScreen c) { if (c == null || c.rides()) { f.from = null; return; } f.cam = c.id(); f.from = new double[]{c.eye.x, c.eye.y, c.eye.z, c.yaw, c.pitch}; }
    /** The picture of a camera is put away or turned: a film that runs out of it goes on from where it looks now. */
    static void aimed(CamScreen c) { Film f = film; if (f != null && f.from != null && f.cam == c.id()) aim(f, c); }
    /** Called by the viewfinder for every picture of the game: the world is on the screen by now, the glass over it is not. */
    static void frame(Minecraft mc) { Film f = film; if (f != null) f.grab(mc); }
    /**
     * By how much the game itself brings a picture of this size down: only by a whole number that both of its sides divide by, anything else stops
     * the game ("Image size is not divisible by downscale factor"). A telephone 2236 points wide, wanted at a third, was such a screen.
     * The largest such number that is not above the one wanted; one always is.
     */
    static int whole(int w, int h, int most) { for (int k = most; k > 1; k--) if (w % k == 0 && h % k == 0) return k; return 1; }

    /** AVI with JPEG pictures, written as it comes: a head of fixed length that is filled in at the end, the pictures, the list of where they lie. */
    private static final class Film {
        static final int MOST = 90_000, HEAD = 224, MOVI = 220; static final double GAP = 62.5; static final long FULL = 88L << 20;        // the player of this game reads no file larger than 96 MB
        volatile boolean full; private double due;
        final long began = System.currentTimeMillis(); private long last, lastAt; private final Path part, out; private final RandomAccessFile f; private final List<int[]> index = new ArrayList<>();
        private int w, h, largest; private boolean closed; private final AtomicInteger waiting = new AtomicInteger();
        /** Out of which camera, and where it stands and looks: x, y, z, to the side, up and down. Null: the player's own eyes. */
        volatile double[] from; volatile long cam;
        /** One picture out of the camera that stands apart: the world is drawn once more from there, between two pictures of the game. */
        void apart(Minecraft mc) {
            double[] q = from; long at = System.currentTimeMillis() - began; if (q == null || at < due - 12 || waiting.get() > 2) return;
            if (mc.player == null || mc.level == null || mc.player.distanceToSqr(q[0], q[1], q[2]) > 96 * 96 || !mc.level.hasChunkAt(net.minecraft.core.BlockPos.containing(q[0], q[1], q[2]))) { Os.note(Os.L("Штатив слишком далеко: запись остановлена и сохранена", "The tripod is too far: the film is stopped and kept")); Shots.film(false); return; }
            boolean hid = mc.options.hideGui;
            try {
                mc.options.hideGui = true; lensEye = new net.minecraft.world.phys.Vec3(q[0], q[1], q[2]); lensYaw = (float) q[3]; lensPitch = (float) q[4]; lens = true; mc.gameRenderer.setRenderBlockOutline(false);
                mc.gameRenderer.updateCamera(DeltaTracker.ONE); mc.gameRenderer.renderLevel(DeltaTracker.ONE); grab(mc);
            } catch (RuntimeException | LinkageError e) {
                System.err.println("[monolith_f35b] film: the picture out of the tripod does not work here: " + e); from = null; Os.note(Os.L("С этого устройства со штатива снять не выходит: снимаю то, что видишь ты", "Filming out of the tripod does not work on this device: filming what you see"));
            } finally { lens = false; mc.options.hideGui = hid; mc.gameRenderer.setRenderBlockOutline(true); }
        }
        Film() throws IOException {
            Path d = Store.media().resolve("video"); Files.createDirectories(d); String n = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss"));
            Path o = d.resolve(n + ".avi"); for (int i = 2; Files.exists(o); i++) o = d.resolve(n + " " + i + ".avi");
            out = o; part = d.resolve(o.getFileName() + ".part"); f = new RandomAccessFile(part.toFile(), "rw"); f.write(new byte[HEAD]);
        }
        void grab(Minecraft mc) {
            long now = System.currentTimeMillis(), at = now - began;
            if (full || at < due - 12 || waiting.get() > 2) return;                               // a machine that cannot keep up takes fewer pictures; it does not pile them up
            due = Math.max(due + GAP, at - GAP); last = now; RenderTarget rt = mc.getMainRenderTarget();
            // the game brings the picture down as far as this screen divides; the rest of the way to the size wanted is gone beside the game, so every screen gives a film of that size
            int most = Math.max(1, (int) Math.ceil(rt.width / 1024.0)), k = whole(rt.width, rt.height, most), fw = even(rt.width / (double) most), fh = even(rt.height / (double) most);
            waiting.incrementAndGet();
            try {
                Screenshot.takeScreenshot(rt, k, im -> Store.WORK.execute(() -> { try (im; NativeImage fit = k == most ? null : Pics.smaller(im, fw, fh)) { NativeImage p = fit == null ? im : fit; add(Pics.jpeg(p, 84), p.getWidth(), p.getHeight(), at); } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] film: " + e); } finally { waiting.decrementAndGet(); } }));
            } catch (RuntimeException | LinkageError e) {                                         // a film is not worth the game: it ends here and keeps what it has
                waiting.decrementAndGet(); full = true; System.err.println("[monolith_f35b] film: this screen cannot be filmed: " + e);
                Os.note(Os.L("Запись видео на этом устройстве не выходит: остановлена", "Filming does not work on this device: stopped"));
            }
        }
        private synchronized void add(byte[] jpg, int iw, int ih, long at) throws IOException {
            if (closed) return; if (w == 0) { w = iw; h = ih; } if (iw != w || ih != h || at < lastAt) return;             // the window changed its size in the middle: such a picture is left out
            long pos = f.getFilePointer(); ByteBuffer b = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN); b.put("00dc".getBytes(StandardCharsets.US_ASCII)).putInt(jpg.length);
            f.write(b.array()); f.write(jpg); if ((jpg.length & 1) != 0) f.write(0);
            index.add(new int[]{(int) (pos - MOVI), jpg.length}); largest = Math.max(largest, jpg.length); lastAt = at; if (f.getFilePointer() > FULL) full = true;
        }
        synchronized void finish() {
            if (closed) return; closed = true; int n = index.size();
            try {
                if (n < 4 || lastAt < 400) { f.close(); Files.deleteIfExists(part); Minecraft.getInstance().execute(() -> Os.note(Os.L("Слишком коротко: запись не сохранена", "Too short: nothing kept"))); return; }
                long end = f.getFilePointer(); ByteBuffer x = ByteBuffer.allocate(8 + n * 16).order(ByteOrder.LITTLE_ENDIAN); x.put("idx1".getBytes(StandardCharsets.US_ASCII)).putInt(n * 16);
                for (int[] e : index) x.put("00dc".getBytes(StandardCharsets.US_ASCII)).putInt(0x10).putInt(e[0]).putInt(e[1]);
                f.write(x.array()); long all = f.getFilePointer(); int each = (int) Math.max(5000, lastAt * 1000L / (n - 1));
                ByteBuffer b = ByteBuffer.allocate(HEAD).order(ByteOrder.LITTLE_ENDIAN); java.util.function.Consumer<String> four = s -> b.put(s.getBytes(StandardCharsets.US_ASCII));
                four.accept("RIFF"); b.putInt((int) (all - 8)); four.accept("AVI ");
                four.accept("LIST"); b.putInt(192); four.accept("hdrl");
                four.accept("avih"); b.putInt(56).putInt(each).putInt((int) Math.min(Integer.MAX_VALUE, (end - HEAD) * 1000L / Math.max(1, lastAt))).putInt(0).putInt(0x10).putInt(n).putInt(0).putInt(1).putInt(largest).putInt(w).putInt(h).putInt(0).putInt(0).putInt(0).putInt(0);
                four.accept("LIST"); b.putInt(116); four.accept("strl");
                four.accept("strh"); b.putInt(56); four.accept("vids"); four.accept("MJPG"); b.putInt(0).putShort((short) 0).putShort((short) 0).putInt(0).putInt(each).putInt(1_000_000).putInt(0).putInt(n).putInt(largest).putInt(-1).putInt(0).putShort((short) 0).putShort((short) 0).putShort((short) w).putShort((short) h);
                four.accept("strf"); b.putInt(40).putInt(40).putInt(w).putInt(h).putShort((short) 1).putShort((short) 24); four.accept("MJPG"); b.putInt(w * h * 3).putInt(0).putInt(0).putInt(0).putInt(0);
                four.accept("LIST"); b.putInt((int) (end - MOVI)); four.accept("movi");
                f.seek(0); f.write(b.array()); f.close();
                Files.move(part, out, StandardCopyOption.REPLACE_EXISTING);
                int secs = (int) Math.round(lastAt / 1000.0), fps = (int) Math.round(1_000_000.0 / each);
                Minecraft.getInstance().execute(() -> Os.note(Os.L("Видео сохранено: " + secs + " с, " + w + "×" + h + ", " + fps + " к/с. Смотри в «Медиа», вкладка «Видео»", "Film kept: " + secs + " s, " + w + "×" + h + ", " + fps + " fps. See Media, the Video tab")));
            } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] film: " + e); try { f.close(); } catch (IOException ignored) { } }
        }
    }
    private Shots() { }
}
