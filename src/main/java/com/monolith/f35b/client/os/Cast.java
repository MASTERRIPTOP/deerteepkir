package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.OsBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Everything that is heard from the computers: the own receiver, the player, and the sets that stand in the world. */
public final class Cast {
    /** The clock of the server; the programme follows it. */
    static volatile long offset;
    public static long now() { return System.currentTimeMillis() + offset; }
    public record Spot(Media.Track track, int index, int ms) { }
    /** What a station plays at a moment. */
    public static Spot spot(Media.Station s, long now) {
        long all = s.length(); if (all <= 0) return null; long p = s.start() > 0 ? now - s.start() : Math.floorMod(now, all); if (p < 0) return null;
        if (p >= all) { if (s.open()) return null; p %= all; }                                        // put on by a link: from its beginning, and round again once it is all there
        for (int i = 0; i < s.tracks().size(); i++) { Media.Track t = s.tracks().get(i); if (p < t.ms()) return new Spot(t, i, (int) p); p -= t.ms(); }
        return null;
    }

    // ------------------------------------------------------------------ the stream
    /** Samples made to measure; the game asks for a second at a time and plays them a few seconds later. */
    abstract static class Feed implements AudioStream {
        /** Who carries it to the ear: a film asks him how loud it is. */
        volatile SoundInstance by;
        private final boolean mono; private final AudioFormat format; int from; final long begun = now(); long frames; volatile boolean closed, ended;
        /** How loud it was in every twentieth of a second, low, middle and high; for the dancing bars. */
        final float[][] level = new float[512][4]; private float lp, lp2;
        Feed(boolean mono) { this.mono = mono; format = new AudioFormat(Pcm.RATE, 16, mono ? 1 : 2, true, false); }
        @Override public AudioFormat getFormat() { return format; }
        /** The moment that the next sample belongs to. */
        long clock() { return begun + frames * 1000 / Pcm.RATE; }
        abstract int fill(short[] s, int from, int n);
        @Override
        public synchronized ByteBuffer read(int bytes) {
            int per = mono ? 2 : 4, n = Math.max(1, Math.min(bytes / per, Pcm.RATE)); short[] s = new short[n * 2]; int k = 0;
            while (k < n && !closed && !ended) { int got = fill(s, k, n - k); if (got <= 0) break; k += got; }
            if (k > 1 && by != null) com.monolith.f35b.client.sound.Mic.music(by, clock() - offset, s, k); meter(s, k); frames += k;
            ByteBuffer b = ByteBuffer.allocateDirect(k * per).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < k; i++) if (mono) b.putShort((short) (s[i * 2] + s[i * 2 + 1] >> 1)); else b.putShort(s[i * 2]).putShort(s[i * 2 + 1]);
            return b.flip();
        }
        private void meter(short[] s, int n) {
            int w = Pcm.RATE / 20;
            for (int a = 0; a < n; a += w) {
                double lo = 0, mi = 0, hi = 0; int m = Math.min(w, n - a);
                for (int i = 0; i < m; i++) { float v = (s[(a + i) * 2] + s[(a + i) * 2 + 1]) / 65536f; lp += (v - lp) * 0.02f; lp2 += (v - lp2) * 0.25f; lo += lp * lp; mi += (lp2 - lp) * (lp2 - lp); hi += (v - lp2) * (v - lp2); }
                float[] q = level[(int) ((frames + a) / w % 512)]; q[0] = (float) Math.sqrt(lo / m) * 3.2f; q[1] = (float) Math.sqrt(mi / m) * 3.2f; q[2] = (float) Math.sqrt(hi / m) * 5f;
            }
        }
        float[] heard() { long f = Math.max(0, (now() - begun) * Pcm.RATE / 1000); return level[(int) (f / (Pcm.RATE / 20) % 512)]; }
        @Override public synchronized void close() { closed = true; done(); }
        void done() { }
    }
    private static final java.util.Random HISS = new java.util.Random();
    private static float hiss1, hiss2;
    /** Between the stations. */
    private static int hiss(short[] s, int from, int n, float loud) { for (int i = 0; i < n; i++) { float v = (HISS.nextFloat() - 0.5f) * 2; hiss1 += (v - hiss1) * 0.45f; hiss2 += (hiss1 - hiss2) * 0.03f; short q = (short) ((hiss1 - hiss2) * 9000 * loud); s[(from + i) * 2] = q; s[(from + i) * 2 + 1] = q; } return n; }

    /** A station, or the hiss beside it: {@code tuned} says how well it is caught, 0 to 1. */
    static final class StationFeed extends Feed {
        /** A programme that grows while it plays is told anew each time. */
        volatile Media.Station st; volatile float tuned = 1; private Pcm deck; private Media.Track on;
        StationFeed(Media.Station s, boolean mono) { super(mono); st = s; }
        @Override
        int fill(short[] s, int from, int n) {
            n = Math.min(n, Pcm.RATE / 4);
            Media.Station st = this.st; if (st == null) return hiss(s, from, n, 1);
            Spot p = spot(st, clock()); int got = 0;
            if (p != null) {
                Tubes.ahead(st, p);
                if (on != p.track) { drop(); on = p.track; }
                if (deck == null) { byte[] b = sound(st, p.track); if (b != null && b.length > 0) try { deck = Pcm.open(b, p.ms); } catch (java.io.IOException e) { deck = null; } }
                n = (int) Math.max(1, Math.min(n, (p.track.ms() - p.ms) * (long) Pcm.RATE / 1000 + 1));
                if (deck != null) got = deck.pull(s, from, n);
            }
            if (got <= 0) return hiss(s, from, n, deck == null && !st.tv() && st.start() <= 0 ? 0.35f : 0f);
            float t = tuned; if (t < 0.98f) for (int i = from; i < from + got; i++) for (int c = 0; c < 2; c++) s[i * 2 + c] = (short) (s[i * 2 + c] * t + (HISS.nextFloat() - 0.5f) * 11000 * (1 - t));
            return got;
        }
        private void drop() { if (deck != null) deck.close(); deck = null; }
        @Override void done() { drop(); }
    }
    static byte[] sound(Media.Station s, Media.Track t) { if (!s.tv()) return Store.get(t.hash()); Reel.Film f = Reel.film(t.hash()); return f == null ? null : f.sound; }
    /** One file from a given second. */
    static final class FileFeed extends Feed {
        private final Pcm deck;
        FileFeed(byte[] b, int ms) throws java.io.IOException { super(false); deck = Pcm.open(b, ms); from = ms; }
        @Override int fill(short[] s, int at, int n) { int k = deck.pull(s, at, n); if (k < n) ended = true; return k; }
        @Override void done() { deck.close(); }
    }

    /** Carries a stream through the sound engine of the game, so that its volume, pause and distance work. */
    static final class Voice extends AbstractTickableSoundInstance {
        final Feed feed; volatile float loud; private final BlockPos at; private net.minecraft.world.entity.Entity car;
        /** One that drives along: heard from inside it is all around, from outside it comes from the machine. */
        Voice(Feed f, float loud, net.minecraft.world.entity.Entity car) { this(f, loud, car.blockPosition()); this.car = car; follow(); }
        private void follow() { var p = Minecraft.getInstance().player; var v = p != null && p.getVehicle() == car ? p.getEyePosition() : car.position().add(0, 1, 0); x = v.x; y = v.y; z = v.z; }
        Voice(Feed f, float loud, BlockPos at) {
            super(MonolithF35B.SND_OS_STREAM, SoundSource.RECORDS, SoundInstance.createUnseededRandom()); feed = f; this.loud = loud; this.at = at; looping = false; delay = 0; volume = Math.max(0.001f, loud);
            if (at == null) { relative = true; attenuation = Attenuation.NONE; } else { attenuation = Attenuation.LINEAR; x = at.getX() + 0.5; y = at.getY() + 0.5; z = at.getZ() + 0.5; }
        }
        @Override public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary l, Identifier id, boolean again) { return CompletableFuture.completedFuture(feed); }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() { volume = Math.max(0.001f, loud); if (car != null) follow(); if (feed.closed) stop(); }
        void end() { feed.closed = true; stop(); Minecraft.getInstance().getSoundManager().stop(this); }
        boolean alive() { return !isStopped() && Minecraft.getInstance().getSoundManager().isActive(this); }
    }
    private static long told;
    static Voice start(Feed f, float loud, BlockPos at) {
        var o = Minecraft.getInstance().options; if (at == null && loud > .01f && System.currentTimeMillis() - told > 90_000 && Math.min(o.getSoundSourceVolume(SoundSource.RECORDS), o.getSoundSourceVolume(SoundSource.MASTER)) < .02f) { told = System.currentTimeMillis(); Os.note(Os.L("Ничего не слышно: в настройках звука игры «Проигрыватели и нотные блоки» на нуле", "Nothing will be heard: Jukebox/Note Blocks is at nought in the sound settings of the game")); }
        Voice v = new Voice(f, loud, at); f.by = v; Minecraft.getInstance().getSoundManager().play(v); return v; }

    // ------------------------------------------------------------------ the own receiver
    public static double freq = 101.7; public static boolean on; public static float volume = 0.6f;
    private static Voice radio; private static Media.Station heard; private static long begun;
    public static Media.Station near(double f) { Media.Station b = null; for (Media.Station s : Os.stations) if (!s.tv() && Math.abs(s.freq() - f) < 0.35 && (b == null || Math.abs(s.freq() - f) < Math.abs(b.freq() - f))) b = s; return b; }
    public static void tune(double f) { freq = Math.round(Math.max(87.5, Math.min(108, f)) * 10) / 10.0; if (on) on(true); Os.changed(); }
    public static void on(boolean y) { on = y; if (y) Play.pause(); if (!y) { if (radio != null) radio.end(); radio = null; heard = null; return; } if (tv != null) watch(null); if (playing()) pause(); receive(); }
    private static void receive() {
        Media.Station s = near(freq);
        boolean same = radio != null && s == heard && System.currentTimeMillis() - begun < 1500 || radio != null && s == heard && radio.alive();
        if (!same) { if (radio != null) radio.end(); heard = s; begun = System.currentTimeMillis(); radio = start(new StationFeed(s, false), volume, null); }
        ((StationFeed) radio.feed).tuned = s == null ? 1 : (float) Math.max(0.15, 1 - Math.max(0, Math.abs(s.freq() - freq) - 0.05) * 3); radio.loud = volume * 0.9f;
    }

    // ------------------------------------------------------------------ television in the hand
    private static Media.Station tv; private static Voice tvVoice; private static long tvBegun, tvSeen;
    /** The set in the hand keeps quiet a second after nobody looks at it any more. */
    public static void watch(Media.Station s) {
        tvSeen = System.currentTimeMillis(); if (s != null) Tubes.seen(s); if (s != null && tv != null && s != tv && s.id().equals(tv.id()) && tvVoice != null) { tv = s; ((StationFeed) tvVoice.feed).st = s; }
        if (s == tv && (s == null || tvVoice != null && (tvVoice.alive() || tvSeen - tvBegun < 1500))) { if (tvVoice != null) tvVoice.loud = volume; return; }
        if (tvVoice != null) tvVoice.end(); tvVoice = null; tv = s; if (s == null) return;
        if (on) on(false); if (playing()) pause(); tvBegun = tvSeen; tvVoice = start(new StationFeed(s, false), volume, null);
    }
    /** The picture of a channel at this moment. */
    public static Reel picture(Media.Station s) { Reel r = Reel.of(s.id()); Spot p = spot(s, now()); if (p != null) { Tubes.ahead(s, p); Reel.Film f = Reel.film(p.track.hash()); if (f != null) r.show(f, p.ms); } return r; }

    // ------------------------------------------------------------------ the player
    public static java.nio.file.Path song; public static int songMs; private static int stoppedAt; private static Voice player; private static byte[] songBytes; private static long songBegun; public static boolean shuffle; static List<java.nio.file.Path> list = List.of(); static Reel.Film film;
    /** What a file is called whose name on the disk says nothing. */
    private static final Map<java.nio.file.Path, String> NAMES = new java.util.concurrent.ConcurrentHashMap<>();
    static void called(java.nio.file.Path p, String n) { NAMES.put(p, n); }
    public static String title(java.nio.file.Path p) { String n = NAMES.get(p); return n != null ? n : Media.title(p); }
    private static boolean film(byte[] b) { return b.length > 300 && b[0] == 'R' && b[1] == 'I' && b[8] == 'A' && b[9] == 'V' && b[10] == 'I'; }
    public static boolean playing() { return player != null; }
    public static int at() { if (player == null) return stoppedAt; Feed f = player.feed; return (int) Math.max(0, Math.min(songMs, f.from + (now() - f.begun))); }
    public static void play(java.nio.file.Path p, List<java.nio.file.Path> among) {
        stop(); song = p; list = among; stoppedAt = 0; songMs = 0; songBytes = null; film = null; if (on) on(false); watch(null);
        Store.WORK.execute(() -> {
            byte[] b; Reel.Film fi = null; int ms;
            try { if (java.nio.file.Files.size(p) > Media.MOST * 2) throw new java.io.IOException("too large"); b = java.nio.file.Files.readAllBytes(p); ms = Media.millis(b); if (p.toString().matches(Media.VIDEO) || film(b)) { fi = new Reel.Film(b); b = fi.sound; ms = fi.ms(); } else if (com.monolith.f35b.os.Fit.opus(b)) try { byte[] w = com.monolith.f35b.os.Fit.voice(b); if (w != null) { b = w; ms = Media.millis(w); } } catch (com.monolith.f35b.os.Fit.No e) { throw new java.io.IOException("too long"); } } catch (java.io.IOException | RuntimeException e) { Minecraft.getInstance().execute(() -> { song = null; Os.note(Os.L("Не открывается: ", "Cannot open: ") + title(p)); }); return; }
            byte[] got = b; Reel.Film g = fi; int m = ms;
            Minecraft.getInstance().execute(() -> { if (song != p) return; songBytes = got; songMs = m; film = g; go(0); });
        });
    }
    /** From this moment on. */
    public static void go(int ms) {
        if (songBytes == null) return; Play.pause(); if (player != null) player.end(); player = null; stoppedAt = Math.max(0, Math.min(songMs, ms));
        if (on) on(false); watch(null);
        try { player = start(songBytes.length == 0 ? new Mute(stoppedAt) : new FileFeed(songBytes, stoppedAt), volume, null); songBegun = System.currentTimeMillis(); } catch (java.io.IOException e) { Os.note(Os.L("Не играет: ", "Cannot play: ") + title(song)); }
    }
    /** A film without sound still has a clock. */
    static final class Mute extends Feed { Mute(int ms) { super(true); from = ms; } @Override int fill(short[] s, int at, int n) { return clock() - begun + from > songMs ? 0 : n; } }
    public static void pause() { if (player == null) return; stoppedAt = at(); player.end(); player = null; }
    public static void stop() { pause(); song = null; stoppedAt = 0; film = null; songBytes = null; }
    public static void skip(int d) { if (Lib.skip(d)) return; if (list.isEmpty() || song == null) return; int i = list.indexOf(song), n = list.size(); play(list.get(shuffle && n > 1 ? Math.floorMod(i + 1 + HISS.nextInt(n - 1), n) : Math.floorMod(i + d, n)), list); }
    /** Bars for the eye; quiet when nothing plays. */
    public static float[] levels() { Voice v = radio != null ? radio : player != null ? player : tvVoice; return v == null ? new float[4] : v.feed.heard(); }

    // ------------------------------------------------------------------ the score of a film
    private static Voice score;
    /** Plays sounds that have been read before, from this moment of theirs and at once: for a film that cannot wait for the disk. All around, like the player. */
    public static boolean score(byte[] sounds, int ms, float loud) {
        unscore();
        try { score = start(new FileFeed(sounds, Math.max(0, ms)), loud, null); return true; } catch (java.io.IOException | RuntimeException e) { return false; }
    }
    public static void unscore() { if (score != null) score.end(); score = null; }
    /** How loud the score is from now on, 0..1: a film lets its music die away with its last picture. */
    public static void scoreLoud(float loud) { if (score != null) score.loud = Math.max(0, Math.min(1, loud)); }
    /** The moment of the score that is being heard, in thousandths of a second; -1 when there is none. */
    public static int scoreAt() { return score == null ? -1 : (int) (score.feed.from + (now() - score.feed.begun)); }

    // ------------------------------------------------------------------ sets in the world
    private static final class Standing { Voice v; long seen, begun; String station; }
    private static final Map<BlockPos, Standing> SETS = new HashMap<>();
    /** Every tick from every set that is loaded near. */
    static void set(OsBlocks.Caster c) {
        long t = c.getLevel().getGameTime(); boolean tv = c.tv();
        if (tv && (t + c.getBlockPos().asLong()) % 10 == 0) c.measure();
        var p = Minecraft.getInstance().player; if (p == null) return;
        BlockPos at = c.getBlockPos(); Standing s = SETS.get(at); Media.Station st = c.on && (!tv || c.corner) ? Os.station(c.station) : null;
        double d = p.distanceToSqr(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5);
        if (st != null && d < 64 * 64) Tubes.seen(st);
        if (st == null || d > 44 * 44 || c.volume <= 0) { if (s != null) { s.v.end(); SETS.remove(at); } return; }
        long now = System.currentTimeMillis();
        if (s != null && (!s.station.equals(st.id()) || !s.v.alive() && now - s.begun > 1500)) { s.v.end(); SETS.remove(at); s = null; }
        if (s == null) {
            if (SETS.size() >= 4) { BlockPos far = null; for (BlockPos q : SETS.keySet()) if (far == null || q.distToCenterSqr(p.position()) > far.distToCenterSqr(p.position())) far = q; if (far.distToCenterSqr(p.position()) <= d + 9) return; SETS.remove(far).v.end(); }
            s = new Standing(); s.station = st.id(); s.begun = now; BlockPos m = tv ? at.relative(c.getBlockState().getValue(com.monolith.f35b.block.Army.FACING).getCounterClockWise(), c.wide / 2).above(c.high / 2) : at; s.v = start(new StationFeed(st, true), c.volume, m); SETS.put(at.immutable(), s);
        }
        s.v.loud = c.volume; s.seen = now; ((StationFeed) s.v.feed).st = st;
    }
    public static int sets() { return SETS.size(); }

    // ------------------------------------------------------------------ the radios of the machines around
    private static final Map<Integer, Standing> CARS = new HashMap<>();
    /** What the machine I ride in played a tick ago, to tell of a change. */
    private static String heardIn = "";
    public static int cars() { return CARS.size(); }
    /** The knob: the next station up the dial, after the last one silence. */
    private static void turn(net.minecraft.world.entity.Entity e) {
        List<Media.Station> l = Os.stations.stream().filter(s -> !s.tv()).sorted(java.util.Comparator.comparingDouble(Media.Station::freq)).toList(); var d = com.monolith.f35b.os.Stereo.of(e);
        int i = -1; for (int k = 0; d != null && k < l.size(); k++) if (l.get(k).id().equals(d.station())) i = k;
        put(d != null && (i < 0 || i + 1 >= l.size()) || l.isEmpty() ? null : l.get(i + 1));
    }
    /** This station on the radio of the machine I ride in; null is silence. */
    public static void put(Media.Station s) { Os.send("stereo", "s", s == null ? "" : s.id(), "v", volume); }
    private static void cars(Minecraft mc) {
        var p = mc.player; long now = System.currentTimeMillis(); var ride = p.getVehicle(); boolean mine = ride != null && com.monolith.f35b.os.Stereo.has(ride);
        while (com.monolith.f35b.client.KeyBinds.STEREO.consumeClick()) if (mine && mc.screen == null) turn(ride);
        String plays = mine && ride.getAttached(com.monolith.f35b.os.Stereo.TYPE) != null ? ride.getAttached(com.monolith.f35b.os.Stereo.TYPE) : "";
        if (!plays.equals(heardIn)) {
            Media.Station s = plays.isEmpty() ? null : Os.station(com.monolith.f35b.os.Stereo.of(ride).station());
            if (mine) p.displayClientMessage(net.minecraft.network.chat.Component.literal(s == null ? Os.L("Магнитола выключена", "The radio is off") : "♪ " + String.format(java.util.Locale.ROOT, "%.1f ", s.freq()) + Os.name(s)).withColor(s == null ? 0x8FA09A : 0xFFC860), true);
            heardIn = plays;
        }
        if (!plays.isEmpty() && on) on(false);                                                   // two at once is one too many
        if (mc.level.getGameTime() % 5 == 0) for (var e : mc.level.entitiesForRendering()) {
            if (CARS.containsKey(e.getId()) || !e.hasAttached(com.monolith.f35b.os.Stereo.TYPE) || !com.monolith.f35b.os.Stereo.awake(e) || e.distanceToSqr(p) > 40 * 40) continue;
            var d = com.monolith.f35b.os.Stereo.of(e); Media.Station st = d == null ? null : Os.station(d.station()); if (st == null) continue;
            if (CARS.size() >= 3) { if (e != ride) continue; var far = CARS.keySet().iterator().next(); CARS.remove(far).v.end(); }
            Standing s = new Standing(); s.station = st.id(); s.begun = now; s.v = new Voice(new StationFeed(st, true), .01f, e); mc.getSoundManager().play(s.v); CARS.put(e.getId(), s);
        }
        for (Iterator<Map.Entry<Integer, Standing>> i = CARS.entrySet().iterator(); i.hasNext(); ) {
            var c = i.next(); Standing s = c.getValue(); var e = mc.level.getEntity(c.getKey()); var d = e == null || !e.isAlive() ? null : com.monolith.f35b.os.Stereo.of(e);
            if (d == null || !d.station().equals(s.station) || !com.monolith.f35b.os.Stereo.awake(e) || e.distanceToSqr(p) > 44 * 44 || !s.v.alive() && now - s.begun > 1500) { s.v.end(); i.remove(); continue; }
            s.v.loud = d.loud() * (e == ride ? 1 : e instanceof com.monolith.f35b.entity.PickupEntity ? .7f : .4f);      // through the bodywork, through armour
        }
    }

    private static long paused;
    static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (mc.isPaused()) { if (paused == 0) paused = now; return; }
        if (paused != 0) {                                                                       // the world stood still, the clock of the station did not
            int away = (int) (now - paused); paused = 0; if (radio != null) { radio.end(); radio = null; } for (Standing s : SETS.values()) s.v.end(); SETS.clear(); for (Standing s : CARS.values()) s.v.end(); CARS.clear(); if (player != null) go(at() - away);
        }
        for (Iterator<Standing> i = SETS.values().iterator(); i.hasNext(); ) { Standing s = i.next(); if (now - s.seen > 600 && !mc.isPaused()) { s.v.end(); i.remove(); } }
        cars(mc);
        if (on && (mc.level.getGameTime() & 3) == 0) receive();
        if (tv != null && now - tvSeen > 700) watch(null);
        if (player != null) { player.loud = volume; if (!player.alive() && now - songBegun > 1500 || songMs > 0 && at() >= songMs) { boolean over = at() >= songMs - 1500; player.end(); player = null; if (over && film == null && Lib.skip(1)) { stoppedAt = 0; } else if (over && list.size() > 1 && film == null) skip(1); else { stoppedAt = 0; } } }
        if ((radio != null || player != null || tvVoice != null || !SETS.isEmpty() || !CARS.isEmpty()) && mc.level.getGameTime() % 20 == 0) mc.getMusicManager().stopPlaying();
    }
    static void leave() { on(false); watch(null); stop(); for (Standing s : SETS.values()) s.v.end(); SETS.clear(); for (Standing s : CARS.values()) s.v.end(); CARS.clear(); heardIn = ""; }
    private Cast() { }
}
