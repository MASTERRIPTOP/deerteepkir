package com.monolith.f35b.client.sound;

import com.monolith.f35b.client.os.Pcm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * What a film hears. The game gives its sound to the sound card and to nobody else, so it is made once more for the film: every sound the game begins is read out of its
 * file and laid down as loud as it is where the lens stands; voices of the others and the own one come from the radio as they are spoken, music from the player of
 * the pocket computer. One channel, 22050 a second: a minute and a half is four megabytes.
 */
public final class Mic implements SoundEventListener {
    public static final int RATE = 22050; private static final int LONGEST = RATE * 100; private static final long ROOM = 40L << 20;
    private static final Mic EAR = new Mic(); private static boolean listening; private static volatile boolean on; private static long began, given;
    private static final ExecutorService READ = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "monolith-film-sound"); t.setDaemon(true); return t; });

    /** A sound file, unpacked. */
    private static final class Sample { volatile short[] pcm; volatile boolean bad; }
    private static final Map<Identifier, Sample> FILES = new LinkedHashMap<>(64, 0.75f, true); private static long held;
    /** One that is heard now: how far it has come, and how loud it was at the end of the last piece. */
    private static final class Live { final SoundInstance i; final Identifier file; final float far; Sample s; double at; float loud = -1; long wait; Live(SoundInstance i, Identifier f, float far) { this.i = i; file = f; this.far = far; } boolean lasts() { return i.isLooping() || i instanceof TickableSoundInstance; } }
    private static final List<Live> LIVE = new ArrayList<>();
    /** Somebody who speaks: frames at 24000 a second, as the radio has them. */
    private static final class Talk { final ArrayDeque<short[]> in = new ArrayDeque<>(); double at; float gain; }
    private static final Map<Object, Talk> TALKS = new HashMap<>();
    /** A piece of music out of the pocket computer, and the moment it is heard. */
    private record Piece(SoundInstance by, long from, short[] pcm) { }
    private static final ArrayDeque<Piece> MUSIC = new ArrayDeque<>();

    private Mic() { }
    /** Every tick: from the first one on it is known which engines are running, so that a film that begins in the middle of a flight is not silent. */
    public static void tick(Minecraft mc) {
        if (!listening && mc.getSoundManager() != null) { listening = true; mc.getSoundManager().addListener(EAR); }
        if (!on && mc.player != null && mc.player.tickCount % 40 == 0) synchronized (LIVE) { LIVE.removeIf(l -> !l.lasts() || !mc.getSoundManager().isActive(l.i)); }
        if (mc.level == null) synchronized (LIVE) { LIVE.clear(); }
    }
    @Override public void onPlaySound(SoundInstance i, WeighedSoundEvents w, float range) {
        if (i.getSound() == null) return; Identifier f = i.getSound().getPath(); if (f.getPath().contains("os_stream")) return; Live l = new Live(i, f, range); if (!on && !l.lasts()) return;
        synchronized (LIVE) { if (LIVE.size() < 160) LIVE.add(l); } if (on) l.s = sample(f);
    }
    /** A film begins. */
    public static void begin() { synchronized (LIVE) { LIVE.removeIf(l -> !l.lasts()); for (Live l : LIVE) { l.s = sample(l.file); l.at = 0; l.loud = -1; } } synchronized (TALKS) { TALKS.clear(); } began = System.currentTimeMillis(); given = 0; on = true; }
    public static void end() { on = false; synchronized (TALKS) { TALKS.clear(); } }
    public static boolean on() { return on; }

    private static Sample sample(Identifier f) {
        synchronized (FILES) {
            Sample s = FILES.get(f); if (s != null) return s; Sample n = new Sample(); FILES.put(f, n);
            READ.execute(() -> {
                try (InputStream in = Minecraft.getInstance().getResourceManager().open(f)) {
                    byte[] b = in.readAllBytes(); short[] o = new short[RATE * 2], two = new short[8192]; int k = 0;
                    try (Pcm p = Pcm.open(b, 0)) { for (int g; k < LONGEST && (g = p.pull(two, 0, 4096)) > 1; ) { if (k + 2048 >= o.length) o = java.util.Arrays.copyOf(o, Math.min(LONGEST + 4096, o.length * 2)); for (int q = 0; q + 1 < g; q += 2) o[k++] = (short) ((two[q * 2] + two[q * 2 + 1] + two[q * 2 + 2] + two[q * 2 + 3]) >> 2); } }
                    n.pcm = java.util.Arrays.copyOf(o, k); synchronized (FILES) { held += k * 2L; for (Iterator<Map.Entry<Identifier, Sample>> i = FILES.entrySet().iterator(); held > ROOM && i.hasNext(); ) { var e = i.next(); if (e.getValue() == n || e.getValue().pcm == null) continue; held -= e.getValue().pcm.length * 2L; i.remove(); } }
                } catch (Exception | LinkageError e) { n.bad = true; }
            }); return n;
        }
    }

    // ------------------------------------------------------------------ what comes from elsewhere
    /** A fiftieth of a second of somebody's voice. From the thread of the radio. */
    public static void voice(Object who, short[] f, float gain) { if (!on || f == null) return; synchronized (TALKS) { Talk t = TALKS.computeIfAbsent(who, k -> new Talk()); t.gain = Math.max(0, Math.min(1.6f, gain)); t.in.add(f.clone()); while (t.in.size() > 40) { t.in.poll(); t.at = 0; } } }
    /** A piece of a song or of the sound of a film, 44100 a second in two channels, and when it is heard. It comes some seconds before. */
    public static void music(SoundInstance by, long from, short[] s, int frames) {
        short[] m = new short[frames / 2]; for (int i = 0; i < m.length; i++) m[i] = (short) ((s[i * 4] + s[i * 4 + 1] + s[i * 4 + 2] + s[i * 4 + 3]) >> 2);
        synchronized (MUSIC) { MUSIC.add(new Piece(by, from, m)); long old = System.currentTimeMillis() - 3000; MUSIC.removeIf(p -> p.from + p.pcm.length * 1000L / RATE < old); while (MUSIC.size() > 40) MUSIC.poll(); }
    }

    // ------------------------------------------------------------------ the film asks
    private static float loud(Minecraft mc, SoundInstance i, float far, Vec3 ear) {
        float cat = mc.options.getSoundSourceVolume(i.getSource()); if (cat < 0.01f) return 0; float v = Mth.clamp(i.getVolume(), 0, 1) * Math.max(0.4f, cat);          // how loud the player has turned his telephone is no matter of the film
        if (i.isRelative() || i.getAttenuation() == SoundInstance.Attenuation.NONE || !Float.isFinite(far)) return v; double d = ear.distanceTo(new Vec3(i.getX(), i.getY(), i.getZ())); return v * (float) Mth.clamp(1 - d / Math.max(1, far), 0, 1);
    }
    /** The sound from where the last piece ended to this moment of the film, in thousandths of a second since it began. */
    public static short[] until(Minecraft mc, long ms, Vec3 ear) {
        int n = (int) Math.min(RATE * 2L, ms * RATE / 1000 - given); if (!on || n <= 0) return new short[0]; long first = given; given += n; float[] o = new float[n];
        synchronized (LIVE) {
            for (Iterator<Live> q = LIVE.iterator(); q.hasNext(); ) {
                Live l = q.next(); boolean lasts = l.lasts(); if (lasts && !mc.getSoundManager().isActive(l.i) && l.loud >= 0) { q.remove(); continue; } if (l.s == null) l.s = sample(l.file); if (l.s.bad) { q.remove(); continue; }
                short[] p = l.s.pcm; if (p == null) { if (!lasts && (l.wait += n) > RATE * 3) q.remove(); else if (!lasts) l.at += n * (double) Mth.clamp(l.i.getPitch(), 0.5f, 2f); continue; } if (p.length < 8) { q.remove(); continue; }
                float to; double step; try { to = loud(mc, l.i, l.far, ear); step = Mth.clamp(l.i.getPitch(), 0.5f, 2f); } catch (RuntimeException e) { q.remove(); continue; } float from = l.loud < 0 ? to : l.loud; l.loud = to; boolean over = false;
                if (from <= 0 && to <= 0) { l.at += n * step; if (l.at >= p.length) { if (l.i.isLooping()) l.at %= p.length; else if (!lasts) q.remove(); } continue; }
                for (int i = 0; i < n; i++) { int k = (int) l.at; if (k >= p.length - 1) { if (!l.i.isLooping()) { over = true; break; } l.at %= p.length - 1; k = (int) l.at; } float f = (float) (l.at - k); o[i] += (p[k] * (1 - f) + p[k + 1] * f) * (from + (to - from) * i / n); l.at += step; }
                if (over) q.remove();
            }
        }
        long t0 = began + first * 1000 / RATE, t1 = began + given * 1000 / RATE;
        synchronized (MUSIC) { for (Piece m : MUSIC) { long end = m.from + m.pcm.length * 1000L / RATE; if (end <= t0 || m.from >= t1) continue; float v; try { v = loud(mc, m.by, 24, ear); } catch (RuntimeException e) { continue; } int a = (int) ((t0 - m.from) * RATE / 1000); for (int i = Math.max(0, -a); i < n && a + i < m.pcm.length; i++) o[i] += m.pcm[a + i] * v; } }
        synchronized (TALKS) {
            double step = 24000.0 / RATE;
            for (Talk t : TALKS.values()) for (int i = 0; i < n && !t.in.isEmpty(); i++) { short[] f = t.in.peek(); int k = (int) t.at; if (k >= f.length) { t.at -= f.length; t.in.poll(); if (t.in.isEmpty()) break; f = t.in.peek(); k = (int) t.at; } float r = (float) (t.at - k), b = k + 1 < f.length ? f[k + 1] : f[k]; o[i] += (f[k] * (1 - r) + b * r) * t.gain; t.at += step; }
        }
        short[] out = new short[n]; for (int i = 0; i < n; i++) { float v = o[i] * 0.85f, a = Math.abs(v); if (a > 22000) v = Math.signum(v) * (22000 + 10000 * (float) Math.tanh((a - 22000) / 10000)); out[i] = (short) v; } return out;
    }
}
