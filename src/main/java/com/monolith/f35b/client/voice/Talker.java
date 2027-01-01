package com.monolith.f35b.client.voice;

import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.lib.opus.OpusApplication;
import com.monolith.f35b.lib.opus.OpusDecoder;
import com.monolith.f35b.lib.opus.OpusEncoder;
import com.monolith.f35b.lib.opus.OpusException;
import com.monolith.f35b.lib.opus.OpusSignal;
import com.monolith.f35b.os.Voice;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALC11;
import org.lwjgl.openal.ALUtil;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Microphone and ears of the voice chat. Both live in a thread of their own, which sleeps while nobody speaks; the microphone is opened only after the player has switched it on. */
public final class Talker {
    static final int RATE = 24000, FRAME = RATE / 50;
    /** What the main thread knows and the other one needs: am I in a world, which key is held, where everybody stands. */
    private static volatile boolean world, near, radio; private static volatile float master = 1; private static volatile Vec3 head = Vec3.ZERO; private static int wide;
    private record Where(Vec3 at, boolean wall) { }
    private static final Map<UUID, Where> PLACES = new ConcurrentHashMap<>();
    private static Thread thread;
    /** A voice message being spoken. While it runs the microphone serves it alone: nobody near hears it and no radio carries it. */
    public static final class Tape {
        public static final int MOST = 120_000; private final com.monolith.f35b.os.Ogg.Writer w; public volatile int ms; public volatile boolean full;
        private Tape() throws OpusException { w = new com.monolith.f35b.os.Ogg.Writer(); }
        public static Tape make() { try { return new Tape(); } catch (OpusException | RuntimeException | LinkageError e) { return null; } }
        private void add(short[] f) throws OpusException { if (full) return; w.add(f); ms = w.ms(); full = ms >= MOST; }
        /** The file, an Opus voice as the messengers send them. */
        public byte[] end() { return w.end(); }
    }
    public static volatile Tape tape;
    /** The button of the walkie-talkie on the screen of the pocket computer: the same as holding its key. */
    public static volatile boolean ptt;
    /** For the tests: speaks instead of the microphone. */
    public static volatile Supplier<short[]> instead;

    // ------------------------------------------------------------------ what the screens show
    public static volatile float level; public static volatile boolean talking; public static volatile int mode; public static volatile String trouble = "";
    public static volatile long gotten, played, frames, /* milliseconds from the first packet to the first sound */ lag;

    public static void tick(Minecraft mc) {
        var p = mc.player; world = mc.level != null && p != null && ClientPlayNetworking.canSend(Voice.Up.TYPE); if (!world) { PLACES.clear(); return; }
        if (ptt && !com.monolith.f35b.client.os.OsScreen.watching("handset")) ptt = false;                    // put away while it was speaking: nobody goes on listening to a pocket
        near = KeyBinds.VOICE.isDown(); radio = KeyBinds.RADIO.isDown() || ptt; master = mc.options.getSoundSourceVolume(SoundSource.VOICE) * mc.options.getSoundSourceVolume(SoundSource.MASTER);
        if ((near || radio) && !Os.set.mic && mc.screen == null && !asked) { asked = true; Os.note(radio ? Os.L("Микрофон выключен. Включить: КПК → «Рация»", "The microphone is off. Switch it on: pocket computer, Walkie-talkie") : Os.L("Голосовой чат выключен. Включить: КПК → «Голос»", "The voice chat is off. Switch it on: pocket computer, Voice")); }
        if (!Os.set.mic && !Os.set.voiceHint && p.tickCount % 100 == 60 && p.tickCount > 400 && mc.screen == null && Os.carried() && mc.level.players().size() > 1) { Os.set.voiceHint = true; Os.changed(); Os.note(Os.L("Здесь есть голосовой чат: КПК → «Голос»", "There is a voice chat: pocket computer, Voice")); }
        Vec3 ear = p.getEyePosition(); head = ear; for (Player o : mc.level.players()) { if (o == p || !VOICES.containsKey(o.getUUID())) continue; Vec3 at = o.getEyePosition(); boolean wall = (p.tickCount + o.getId()) % 5 == 0 ? mc.level.clip(new ClipContext(ear, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS : PLACES.containsKey(o.getUUID()) && PLACES.get(o.getUUID()).wall; PLACES.put(o.getUUID(), new Where(at, wall)); }
        if (thread == null || !thread.isAlive()) { thread = new Thread(Talker::run, "monolith-voice"); thread.setDaemon(true); thread.start(); }
    }
    private static boolean asked;
    public static void leave() { world = false; asked = false; ptt = false; }

    // ------------------------------------------------------------------ the thread
    private static void run() {
        while (true) {
            try { if (!world) { close(); hush(); Thread.sleep(200); continue; } boolean busy = mic(); busy |= ears(); Thread.sleep(busy ? 5 : Os.set.mic || instead != null || tape != null ? 10 : 40); }
            catch (InterruptedException e) { return; }
            catch (Throwable e) { trouble = String.valueOf(e.getMessage()); System.err.println("[monolith_f35b] voice: " + e); try { close(); hush(); Thread.sleep(3000); } catch (InterruptedException x) { return; } catch (Throwable x) { return; } }
        }
    }

    // ------------------------------------------------------------------ the microphone
    private static long device; private static int rate; private static String opened = ""; private static long failed; private static ShortBuffer raw; private static float[] rest = new float[0]; private static double at;
    private static OpusEncoder enc; private static final ArrayDeque<short[]> HEARD = new ArrayDeque<>(); private static final List<byte[]> OUT = new ArrayList<>(); private static int count, hang; private static float hp0, hp1, floor = 0.02f, auto = 1; private static boolean was; private static int wasMode; private static final ArrayDeque<short[]> BEFORE = new ArrayDeque<>();
    public static List<String> devices() { try { List<String> l = ALUtil.getStringList(0L, ALC11.ALC_CAPTURE_DEVICE_SPECIFIER); return l == null ? List.of() : List.copyOf(l); } catch (RuntimeException | LinkageError e) { return List.of(); } }
    private static void close() { if (device != 0) { ALC11.alcCaptureStop(device); ALC11.alcCaptureCloseDevice(device); device = 0; } HEARD.clear(); rest = new float[0]; talking = false; level = 0; }
    private static boolean open() {
        String want = Os.set.micName == null ? "" : Os.set.micName; if (device != 0 && want.equals(opened)) return true; if (device != 0) close(); if (System.currentTimeMillis() - failed < 4000) return false;
        for (int r : new int[]{48000, 44100, RATE, 16000}) { long d = want.isEmpty() ? ALC11.alcCaptureOpenDevice((ByteBuffer) null, r, AL10.AL_FORMAT_MONO16, r / 5) : ALC11.alcCaptureOpenDevice(want, r, AL10.AL_FORMAT_MONO16, r / 5); if (d != 0 && ALC10.alcGetError(d) == ALC10.ALC_NO_ERROR) { device = d; rate = r; opened = want; raw = ByteBuffer.allocateDirect(r / 5 * 2).order(ByteOrder.nativeOrder()).asShortBuffer(); at = 0; ALC11.alcCaptureStart(d); trouble = ""; return true; } if (d != 0) ALC11.alcCaptureCloseDevice(d); }
        failed = System.currentTimeMillis(); trouble = Os.L("Микрофон не отвечает. На телефоне разреши его лаунчеру", "No microphone. On a phone, allow it for the launcher"); return false;
    }
    /** Takes what the microphone has heard and makes frames of it at our own rate. */
    private static void listen() {
        if (instead != null) { short[] s = instead.get(); if (s != null) HEARD.add(s); return; } if (!open()) return; int n = Math.min(raw.capacity(), ALC10.alcGetInteger(device, ALC11.ALC_CAPTURE_SAMPLES)); if (n < rate / 100) return; raw.clear(); ALC11.alcCaptureSamples(device, raw, n);
        float[] all = new float[rest.length + n]; System.arraycopy(rest, 0, all, 0, rest.length); double step = rate / (double) RATE; float smooth = rate > RATE ? 0.55f : 1; for (int i = 0; i < n; i++) { float v = raw.get(i); low1 += (v - low1) * smooth; low2 += (low1 - low2) * smooth; all[rest.length + i] = rate > RATE ? low2 : v; }
        while (at + FRAME * step + 1 < all.length) { short[] f = new short[FRAME]; for (int i = 0; i < FRAME; i++) { double x = at + i * step; int k = (int) x; float t = (float) (x - k); f[i] = (short) Math.max(-32768, Math.min(32767, all[k] * (1 - t) + all[k + 1] * t)); } at += FRAME * step; HEARD.add(f); }
        int gone = Math.min(all.length, (int) at); rest = java.util.Arrays.copyOfRange(all, gone, all.length); at -= gone; while (HEARD.size() > 12) HEARD.poll();
    }
    private static float low1, low2;
    private static boolean mic() throws OpusException {
        Tape w = tape; boolean on = Os.set.mic || instead != null || w != null; if (!on) { if (device != 0) close(); level = 0; talking = false; if (was) finish(); return false; } listen(); boolean any = false;
        for (short[] f; (f = HEARD.poll()) != null; any = true) { frames++;
            double sum = 0; float gain = Os.set.micGain * 2.2f; for (int i = 0; i < FRAME; i++) { float v = f[i]; hp1 = 0.985f * (hp1 + v - hp0); hp0 = v; float o = hp1 * gain; o = o > 24000 ? 24000 + (o - 24000) * 0.25f : o < -24000 ? -24000 + (o + 24000) * 0.25f : o; f[i] = (short) Math.max(-32768, Math.min(32767, o)); sum += o * (double) o; }
            float l = (float) Math.min(1, Math.sqrt(sum / FRAME) / 7000); level = level * 0.7f + l * 0.3f; floor += (l - floor) * (l < floor ? 0.08f : 0.0015f); boolean key = near || radio, voice = l > Math.max(Os.set.vadAt * Os.set.vadAt, Math.max(Math.min(0.25f, floor * 2.4f), echo())); if (Os.set.vad && voice) hang = 20; else if (hang > 0) hang--; boolean speak = Os.set.selfTest || key || Os.set.vad && hang > 0;
            if (w != null) { if (was) finish(); if (voice) hang = 0; even(f, l, voice); w.add(f); talking = false; BEFORE.clear(); continue; }                 // spoken into a message, not into the air
            int how = Os.set.selfTest ? Voice.SELF : radio ? Os.set.radioLand || Os.set.voiceTo == 2 ? Voice.COUNTRY : Voice.RADIO : near || Os.set.voiceTo == 0 ? new int[]{Voice.WHISPER, Voice.NEAR, Voice.SHOUT}[Math.max(0, Math.min(2, Os.set.voiceLoud))] : Os.set.voiceTo == 2 ? Voice.COUNTRY : Voice.RADIO;
            if (was && (!speak || how != wasMode)) finish(); if (speak) { if (enc == null) { enc = new OpusEncoder(RATE, 1, OpusApplication.OPUS_APPLICATION_VOIP); enc.setBitrate(26000); enc.setComplexity(4); enc.setSignalType(OpusSignal.OPUS_SIGNAL_VOICE); } if (!was) { was = true; wasMode = how; if (!key) for (short[] b : BEFORE) pack(b); } mode = how; if (Os.set.micAuto) even(f, l, voice); pack(f); } talking = speak; if (com.monolith.f35b.client.sound.Mic.on() && (voice || speak)) com.monolith.f35b.client.sound.Mic.voice("me", f, 0.9f); if (!speak) { BEFORE.add(f); while (BEFORE.size() > 3) BEFORE.poll(); } else BEFORE.clear();     // the moments before, so that the first sound is not cut off
        } return any;
    }
    /** Brings a quiet voice up and a loud one down, slowly, so that all of them are about as loud. */
    private static void even(short[] f, float l, boolean voice) {
        if (voice) { float want = 0.32f / Math.max(0.01f, l * auto); auto = Math.max(0.6f, Math.min(5, auto * (want < 1 ? Math.max(0.96f, want) : Math.min(1.012f, want)))); }
        for (int i = 0; i < FRAME; i++) { float o = f[i] * auto; f[i] = (short) (o > 24000 ? 24000 + Math.min(8000, (o - 24000) * 0.25f) : o < -24000 ? -24000 + Math.max(-8000, (o + 24000) * 0.25f) : o); }
    }
    /** Without headphones: while somebody else is heard one has to speak louder than his echo. */
    private static float echo() { if (!Os.set.aloud) return 0; float e = 0; long now = System.currentTimeMillis(); for (Speaker s : VOICES.values()) if (now - s.last < 600) e = Math.max(e, s.loud); return e * 0.7f; }
    private static void pack(short[] f) throws OpusException { byte[] b = new byte[400]; int n = enc.encode(f, 0, FRAME, b, 0, b.length); if (n <= 0) return; OUT.add(java.util.Arrays.copyOf(b, n)); if (OUT.size() >= 2) flush(); }
    private static void flush() { if (OUT.isEmpty()) return; int n = 0; for (byte[] b : OUT) n += b.length + 2; byte[] a = new byte[n]; int o = 0; for (byte[] b : OUT) { a[o++] = (byte) (b.length >> 8); a[o++] = (byte) b.length; System.arraycopy(b, 0, a, o, b.length); o += b.length; } OUT.clear(); send(a); }
    private static void finish() { flush(); send(new byte[0]); was = false; talking = false; enc = null; }
    private static void send(byte[] a) { if (world && ClientPlayNetworking.canSend(Voice.Up.TYPE)) ClientPlayNetworking.send(new Voice.Up(wasMode, count++, a)); }

    // ------------------------------------------------------------------ the ears
    /** Somebody who speaks or has spoken a moment ago. */
    public static final class Speaker {
        public final UUID who; public final String name; public volatile int mode; public volatile boolean noise, handset; public volatile float loud; public volatile long last; /** How loud a film hears him. */ volatile float film = 1;
        private final ArrayDeque<byte[]> in = new ArrayDeque<>(); private OpusDecoder dec; private int src; private final ArrayDeque<Integer> free = new ArrayDeque<>(); private boolean open, playing; private float a1, a2, b1, b2, muffle; private int crackle, need = 4, skip; private volatile long first;
        Speaker(UUID w, String n) { who = w; name = n; }
    }
    private static final Map<UUID, Speaker> VOICES = new ConcurrentHashMap<>();
    /** Who can be heard this very moment. */
    public static List<Speaker> speakers() { List<Speaker> l = new ArrayList<>(); long now = System.currentTimeMillis(); for (Speaker s : VOICES.values()) if (now - s.last < 350) l.add(s); return l; }
    /** How loud somebody speaks beside me now, 0 when he is silent: for the sign over his head. */
    public static float heard(net.minecraft.world.entity.Entity e) { if (e == Minecraft.getInstance().player) return talking && mode <= Voice.SHOUT ? 0.15f + level : 0; Speaker s = VOICES.get(e.getUUID()); return s != null && s.mode <= Voice.SHOUT && System.currentTimeMillis() - s.last < 350 ? 0.15f + s.loud : 0; }
    /** He speaks into a radio this very moment. */
    public static boolean onAir(net.minecraft.world.entity.Entity e) { if (e == Minecraft.getInstance().player) return talking && (mode == Voice.RADIO || mode == Voice.COUNTRY); Speaker s = VOICES.get(e.getUUID()); return s != null && s.handset && System.currentTimeMillis() - s.last < 350; }
    public static List<Speaker> recent() { return new ArrayList<>(VOICES.values()); }
    /** From the network thread. */
    public static void hear(Voice.Down d) {
        gotten++; if (Os.set.deaf || Os.set.voices.getOrDefault(d.name(), 1f) <= 0.01f) return; Speaker s = VOICES.computeIfAbsent(d.who(), k -> new Speaker(k, d.name()));
        synchronized (s.in) { int m = d.mode() & 15; if (d.a().length == 0) { s.in.add(new byte[0]); return; } s.mode = m; if (System.currentTimeMillis() - s.last > 300) s.first = System.currentTimeMillis(); s.noise = (d.mode() & Voice.NOISE) != 0; s.handset = (d.mode() & Voice.HANDSET) != 0 || m == Voice.RADIO || m == Voice.COUNTRY; s.last = System.currentTimeMillis(); for (int o = 0; o + 2 <= d.a().length; ) { int n = (d.a()[o] & 255) << 8 | d.a()[o + 1] & 255; o += 2; if (n <= 0 || o + n > d.a().length) break; s.in.add(java.util.Arrays.copyOfRange(d.a(), o, o + n)); o += n; } while (s.in.size() > 30) s.in.poll(); }
    }
    private static final java.util.Random R = new java.util.Random();
    private static boolean ears() throws OpusException {
        boolean any = false; long now = System.currentTimeMillis();
        for (Speaker s : VOICES.values()) {
            if (now - s.last > 20_000) { drop(s); VOICES.remove(s.who); continue; }
            if (s.src != 0 && !AL10.alIsSource(s.src)) { s.src = 0; s.free.clear(); s.playing = false; }                                         // the sound of the game has been started anew
            if (s.src == 0) { synchronized (s.in) { if (s.in.isEmpty()) continue; } AL10.alGetError(); s.src = AL10.alGenSources(); if (AL10.alGetError() != AL10.AL_NO_ERROR || s.src == 0) { s.src = 0; synchronized (s.in) { s.in.clear(); } continue; } for (int i = 0; i < 14; i++) s.free.add(AL10.alGenBuffers()); }
            for (int n = AL10.alGetSourcei(s.src, AL10.AL_BUFFERS_PROCESSED); n > 0; n--) { s.free.add(AL10.alSourceUnqueueBuffers(s.src)); played++; }
            place(s); int wait; synchronized (s.in) { wait = s.in.size(); } boolean ended = false;
            if (!s.playing && wait < s.need && now - s.last < 160) continue;                                                                          // a little in store against stutter
            while (!s.free.isEmpty()) {
                byte[] b; synchronized (s.in) { b = s.in.poll(); } if (b == null) break; any = true; short[] f;
                if (b.length == 0) { s.dec = null; ended = true; s.need = Math.max(4, s.need - 1); if (!Voice.wired(s.mode)) continue; f = s.mode != Voice.CREW && Os.set.radioBeep ? tone() : Os.set.radioHiss || s.mode == Voice.CREW ? click() : new short[FRAME]; }
                else { if (s.dec == null) s.dec = new OpusDecoder(RATE, 1); f = new short[FRAME]; if (s.dec.decode(b, 0, b.length, f, 0, FRAME, false) != FRAME) continue; if (wait-- + 14 - s.free.size() > s.need + 8 && (s.skip++ % 4 == 0 || quiet(f))) continue; if (Voice.wired(s.mode)) wire(s, f); else wall(s, f); }
                com.monolith.f35b.client.sound.Mic.voice(s.who, f, s.film); double e = 0; for (short v : f) e += v * (double) v; s.loud = s.loud * 0.6f + 0.4f * (float) Math.min(1, Math.sqrt(e / f.length) / 7000); int id = s.free.poll(); ByteBuffer d = ByteBuffer.allocateDirect(f.length * 2).order(ByteOrder.nativeOrder()); d.asShortBuffer().put(f); AL10.alBufferData(id, AL10.AL_FORMAT_MONO16, d, RATE); AL10.alSourceQueueBuffers(s.src, id);
            }
            int st = AL10.alGetSourcei(s.src, AL10.AL_SOURCE_STATE), q = AL10.alGetSourcei(s.src, AL10.AL_BUFFERS_QUEUED); if (st != AL10.AL_PLAYING && s.playing && q > 0 && !ended) { s.playing = false; s.need = Math.min(10, s.need + 1); } if (st != AL10.AL_PLAYING && q > 0 && (q >= s.need || ended || now - s.last > 160)) { AL10.alSourcePlay(s.src); s.playing = true; if (s.first != 0) { lag = System.currentTimeMillis() - s.first; s.first = 0; } } else if (st != AL10.AL_PLAYING && q == 0) s.playing = false; if (s.playing) any = true;
        } return any;
    }
    private static boolean quiet(short[] f) { double e = 0; for (short v : f) e += v * (double) v; return e / f.length < 160_000; }
    private static void place(Speaker s) {
        { Where q = PLACES.get(s.who); boolean by = s.mode <= Voice.SHOUT; double far = by ? q == null ? 9 : q.at.distanceTo(head) : 0, most = by ? Voice.REACH[s.mode] : 1000; s.film = Math.min(1.2f, Os.set.voiceVolume * 1.6f * Os.set.voices.getOrDefault(s.name, 1f)) * (float) Math.max(0, Math.min(1, 1 - (far - 2) / Math.max(1, most - 2))); }
        float ear = AL10.alGetListenerf(AL10.AL_GAIN), v = (ear > 0.01f ? master / ear : 0) * Os.set.voiceVolume * 1.6f * Os.set.voices.getOrDefault(s.name, 1f); Where w = PLACES.get(s.who); boolean here = s.mode <= Voice.SHOUT && w != null; if (s.mode <= Voice.SHOUT && w == null) v *= 0.3f; AL10.alSourcef(s.src, AL10.AL_GAIN, Math.max(0, Math.min(3, v * (s.mode == Voice.WHISPER ? 0.7f : s.mode == Voice.SHOUT ? 1.3f : s.mode == Voice.CREW ? 0.8f : Voice.wired(s.mode) ? 1.6f * Os.set.radioVolume : 1))));
        AL10.alSourcei(s.src, AL10.AL_SOURCE_RELATIVE, here ? AL10.AL_FALSE : AL10.AL_TRUE); if (here) AL10.alSource3f(s.src, AL10.AL_POSITION, (float) w.at.x, (float) w.at.y, (float) w.at.z); else AL10.alSource3f(s.src, AL10.AL_POSITION, 0, 0, 0);
        if (wide == 0) wide = AL10.alIsExtensionPresent("AL_EXT_SOURCE_RADIUS") ? 1 : 2; if (wide == 1) AL10.alSourcef(s.src, 0x1031, here ? (float) (w.at.distanceTo(head) * 0.96) : 0);               // a wide source: whoever stands beside one is heard by both ears, by one of them more
        AL10.alSourcei(s.src, 0xD000, AL11.AL_LINEAR_DISTANCE); AL10.alSourcef(s.src, AL10.AL_MAX_DISTANCE, s.mode <= Voice.SHOUT ? Voice.REACH[s.mode] : 1000); AL10.alSourcef(s.src, AL10.AL_REFERENCE_DISTANCE, here ? 2 : 0); AL10.alSourcef(s.src, AL10.AL_ROLLOFF_FACTOR, here ? 1 : 0);
    }
    /** Through a wall only the low tones come. */
    private static void wall(Speaker s, short[] f) { Where w = PLACES.get(s.who); float to = w != null && w.wall ? 1 : 0; for (int i = 0; i < f.length; i++) { s.muffle += (to - s.muffle) * 0.002f; if (s.muffle < 0.01f) { s.a1 = s.a2 = f[i]; continue; } float k = 1 - 0.86f * s.muffle; s.a1 += (f[i] - s.a1) * k; s.a2 += (s.a1 - s.a2) * k; f[i] = (short) s.a2; } }
    /** A field radio: narrow, a little hoarse, with a breath of noise; under a jammer hardly anything is left. */
    private static void wire(Speaker s, short[] f) {
        for (int i = 0; i < f.length; i++) { float v = f[i]; s.a1 += (v - s.a1) * 0.52f; s.a2 += (s.a1 - s.a2) * 0.52f; s.b1 += (s.a2 - s.b1) * 0.09f; s.b2 += (s.b1 - s.b2) * 0.09f; float o = (s.a2 - s.b2) * 1.9f; o = 15000 * (float) Math.tanh(o / 12000); float n = (R.nextFloat() - 0.5f); if (s.noise) { if (s.crackle-- <= 0) s.crackle = 300 + R.nextInt(2600); o = s.crackle % 1900 < 1200 ? o * 0.12f + n * 13000 : o * 0.6f + n * 6000; } else o += n * (s.mode == Voice.CREW ? 160 : Os.set.radioHiss ? 420 : 0); f[i] = (short) Math.max(-32000, Math.min(32000, o)); }
    }
    /** What a radio says when its man lets go of the key: two short notes, and the squelch shuts. */
    private static short[] tone() {
        short[] c = Os.set.radioHiss ? click() : new short[0], f = new short[FRAME * 6 + c.length]; double a = 0;
        for (int i = 0; i < FRAME * 6; i++) { int half = FRAME * 3, k = i % half; a += 2 * Math.PI * (i < half ? 1180 : 1560) / RATE; float e = Math.min(1, Math.min(k, half - k) / 90f); f[i] = (short) (Math.sin(a) * 4200 * e); }
        System.arraycopy(c, 0, f, FRAME * 6, c.length); return f;
    }
    private static short[] click() { short[] f = new short[FRAME * 3]; float l = 0; for (int i = 0; i < f.length; i++) { float k = i < 60 ? i / 60f : 1 - (i - 60f) / (f.length - 60); l += ((R.nextFloat() - 0.5f) * 15000 - l) * 0.6f; f[i] = (short) (l * k); } return f; }
    private static void drop(Speaker s) { if (s.src != 0 && AL10.alIsSource(s.src)) { AL10.alSourceStop(s.src); for (int n = AL10.alGetSourcei(s.src, AL10.AL_BUFFERS_QUEUED); n > 0; n--) s.free.add(AL10.alSourceUnqueueBuffers(s.src)); AL10.alDeleteSources(s.src); for (int b : s.free) AL10.alDeleteBuffers(b); } s.src = 0; s.free.clear(); }
    private static void hush() { for (Speaker s : VOICES.values()) drop(s); VOICES.clear(); }
    private Talker() { }
}
