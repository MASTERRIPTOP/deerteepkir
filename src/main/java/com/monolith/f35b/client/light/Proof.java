package com.monolith.f35b.client.light;

import com.monolith.f35b.client.os.Os;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Phones draw the game through a translator of its graphics, and not every translator does all that a graphics card does. So the new picture is tried before it is
 * trusted. While its first frames are drawn a mark lies on the disk: whoever finds the mark of the time before knows that the game has fallen over it, and leaves it
 * off. And once it is looked at what the picture of a film has made of the world: if that is black, or another picture altogether, it is taken away again.
 */
public final class Proof {
    private Proof() { }
    private static final Path MARK = FabricLoader.getInstance().getConfigDir().resolve("monolith").resolve("picture.try");
    private static final int LONG = 120, W = 24, H = 14;
    private static int frames = -1, look, rest, idle; private static boolean fell, rested; private static float[] was, now;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Proof::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { if (trying()) wipe(); });                        // whoever shuts the game himself has not fallen over anything
    }
    private static boolean trying() { return frames >= 0 && frames < LONG; }
    private static void wipe() { try { Files.deleteIfExists(MARK); } catch (IOException | RuntimeException e) { /* it stays, and the next time the new picture is off */ } }
    private static void mark() { try { Files.createDirectories(MARK.getParent()); Files.writeString(MARK, "the new picture is being tried"); } catch (IOException | RuntimeException e) { /* where nothing can be written there is no mark either */ } }
    /** Machines are looked at in the menu too, where no frame of a world is counted: two seconds of them will do there, and in the world it is tried again. */
    private static void tick(Minecraft mc) { if (mc.level != null || !trying() || rested) { idle = 0; return; } if (++idle >= 40) { idle = 0; rested = true; wipe(); } }

    /** Before anything of the new picture is made: false where the game has fallen over it. */
    static boolean begin() {
        if (frames >= 0) { if (rested && Minecraft.getInstance().level != null) { rested = false; if (trying()) mark(); } return true; } frames = 0; rested = false; idle = 0;
        try {
            if (Files.exists(MARK)) { Files.delete(MARK); frames = LONG; fell = true; Os.set.gloss = false; Os.set.film = 0; Os.changed(); System.err.println("[monolith_f35b] gloss: the game has fallen while the new picture was tried, it is left off now"); return false; }
        } catch (IOException | RuntimeException e) { /* what cannot be read was not there */ }
        mark(); return true;
    }
    /** It has been switched on by hand: from the beginning. */
    public static void again() { if (frames >= LONG) { frames = -1; look = 0; rest = 0; fell = false; rested = false; } }
    /** 0 nobody has looked yet, 1 the pictures are on their way, 2 it is as it should be, 3 it was not and has been taken away. */
    public static int state() { return look; }
    public static boolean marked() { return Files.exists(MARK); }

    /** Lays the picture of a film over the world, and once looks at what it was before and what it is then. */
    public static void lay(Minecraft mc, Runnable film) {
        boolean see = look == 0 && frames >= 40 && --rest <= 0; if (see) { look = 1; was = now = null; measure(mc, f -> { was = f; judge(); }); } film.run(); if (see) measure(mc, f -> { now = f; judge(); });
    }
    /** Once a frame, when the world has been drawn. */
    public static void frame() {
        if (fell) { fell = false; Os.note(Os.L("В прошлый раз игра упала на новой картинке, поэтому блеск и кинокартинка выключены. Вернуть: «Настройки» → «Картинка»", "The game fell over the new picture last time, so gloss and film are off. Settings, Picture brings them back")); }
        if (frames >= 0 && frames < LONG && ++frames == LONG) wipe();
    }
    private static void measure(Minecraft mc, Consumer<float[]> to) {
        try {
            RenderTarget rt = mc.getMainRenderTarget(); int k = 1; for (int q : new int[]{8, 4, 2}) if (rt.width % q == 0 && rt.height % q == 0) { k = q; break; }
            Screenshot.takeScreenshot(rt, k, im -> {
                float[] f = new float[W * H]; try (im) { int w = im.getWidth(), h = im.getHeight(); for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) { int c = im.getPixel(Math.min(w - 1, (2 * i + 1) * w / (2 * W)), Math.min(h - 1, (2 * j + 1) * h / (2 * H))); f[j * W + i] = ((c >> 16 & 255) * 0.30f + (c >> 8 & 255) * 0.59f + (c & 255) * 0.11f) / 255f; } }
                to.accept(f);
            });
        } catch (RuntimeException | LinkageError e) { look = 2; System.err.println("[monolith_f35b] gloss: nobody can look at the picture here: " + e); }
    }
    private static void judge() {
        if (was == null || now == null || look != 1) return; int v = verdict(was, now); was = now = null;
        if (v == 0) { look = 0; rest = 300; return; } look = v > 0 ? 2 : 3; if (v > 0) return;
        Os.set.film = 0; Os.changed(); System.err.println("[monolith_f35b] gloss: the picture of a film does not come out on this device, it is off"); Os.note(Os.L("Кинокартинка на этом устройстве рисуется неправильно, я её выключил", "The picture of a film does not come out on this device, it is off"));
    }
    /** What has become of a picture: 1 it is the same one, only dressed; -1 it is dark, blinding or another; 0 it was too dark to tell. */
    public static int verdict(float[] a, float[] b) {
        int n = a.length; double ma = 0, mb = 0, va = 0, vb = 0, ab = 0; for (int i = 0; i < n; i++) { ma += a[i]; mb += b[i]; } ma /= n; mb /= n; for (int i = 0; i < n; i++) { double x = a[i] - ma, y = b[i] - mb; va += x * x; vb += y * y; ab += x * y; } va /= n; vb /= n; ab /= n;
        if (ma < 0.05) return 0; if (mb < ma * 0.35 || mb > ma * 2.4 + 0.15) return -1; if (va < 6e-4) return 1; return vb < 1e-9 || ab / Math.sqrt(va * vb) < 0.45 ? -1 : 1;
    }
}
