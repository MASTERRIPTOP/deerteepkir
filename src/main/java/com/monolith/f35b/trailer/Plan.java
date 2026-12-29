package com.monolith.f35b.trailer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The script of the trailer in numbers: the shots in their order, how long each one lasts, and where the beat of the music lies.
 * The server stages by it and the client films by it, so both count the same ticks. The numbers lie in config/monolith_trailer.json
 * and are read anew for every showing: nothing has to be built again to move a cut.
 */
public final class Plan {
    public static final String[] SHOTS = {"A1", "A2", "B", "C", "D", "E", "E2", "E3", "F", "G", "H", "I", "J", "K"};
    /**
     * What every shot is asked to last, in seconds. The script was written for 2.0 3.0 2.5 4.5 | 4.5 3.0 2.0 2.5 3.5 3.0 8.0 2.0 | 4.0 3.5; these are the same shots
     * laid on the track it is filmed to, which goes at 98 beats a minute: sixteen beats before its bass comes in (the second eight of them louder), sixteen beats
     * of bass alone, thirty-two with the drums (which pause for the two beats before the middle and before the end), then sixteen quiet ones.
     * In beats: 3 5 | 3 5 || 8 5 3 || 4 6 6 | 13 3 || 7 and the card. So the gate opens the louder half of the beginning, the big ones come with the bass, the whole
     * column with the drums, the salvo when the drums come back, and the strike falls into the quiet.
     */
    private static final double[] NOMINAL = {1.84, 3.06, 1.84, 3.06, 4.90, 3.06, 1.84, 2.45, 3.67, 3.67, 7.96, 1.84, 4.29, 3.5};
    public static final int A1 = 0, A2 = 1, B = 2, C = 3, D = 4, E = 5, E2 = 6, E3 = 7, F = 8, G = 9, H = 10, I = 11, J = 12, K = 13;
    /** Ticks between the order and the first picture: the land arrives at the player's, the music is read from his disk. */
    public static final int LEAD = 100;
    public static final String FILE = "monolith_trailer.json";

    // ------------------------------------------------------------------ the second film
    /** The films by the name they are ordered by; the first one has none. */
    public static final String ULTRA = "ultra", ULTRA_FILE = "monolith_trailer_ultra.json";
    public static final String[] ULTRA_SHOTS = {"P1", "P2", "P3", "P4", "P5", "H1", "H2", "H3", "H4", "H5", "S0", "S1", "S2", "S3", "S4", "S5", "S6", "S7", "S8", "S9", "S10", "S11", "S12", "S13",
            "L1", "L2", "C1", "C2", "C3", "C4", "C5", "D1", "D2", "D3", "D4", "D5", "D6", "D7", "D8", "M0", "M1", "M2", "M3", "M4", "M5", "M6", "M7", "M8", "A1", "A2", "A3", "A4", "F1", "F2", "F3"};
    /**
     * What every shot of the second film lasts, in beats of its track: 44 bars, 176 beats at 113 a minute. Eight acts of 16 16 32 16 32 32 16 16 beats.
     * The track hits its bass 0.7 of a beat before bars 5, 9 and 21: the shots that stand under those hits (P5, H5, C5) last 0.7 of a beat, and the ones before them give it up.
     */
    private static final double[] ULTRA_BEATS = {4, 4, 4, 3.3, 0.7,   4, 4, 4, 3.3, 0.7,   4, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 4,   4, 4, 2, 2, 2, 1.3, 0.7,   4, 4, 4, 6, 4, 4, 4, 2,   1, 3, 4, 4, 4, 6, 4, 4, 2,   4, 4, 4, 4,   4, 4, 8};
    /** The two shots of the second film that begin on the anchors of its track: D1 on the drop, M0 where the bass leaves for one beat. */
    public static final int U_DROP = 31, U_DROP2 = 39;

    /** Beats a minute; the second of the track at which its bass comes in; the second of the track that sounds with the first picture. */
    public double bpm = 98, drop = 9.8, offset = 0;
    /** The file with the music, beside the game of whoever films: in its folder config. The mod carries no music of its own. */
    public String music = "monolith_trailer.mp3";
    /** So many thousandths of a second further into the track the music begins: for a recording on which the sound comes late (more) or early (less than nought). */
    public int shift;
    /** Which film this is, "" for the first, and the names of its shots. */
    public final String film; public final String[] names;
    /** The second film: the second of the track at which its bass leaves for a beat, and how much slower the game runs in its slow shots. */
    public double drop2, slow = 0.25;
    /** What the script asks for, shot by shot: in seconds for the first film, in beats for the second. */
    public final double[] asked;
    /** The first tick of every shot, counted from the first picture; one more entry for the end. */
    public final int[] start;
    /** The second film: its two anchors in ticks of the film and in beats of the film; and the beat on which every shot begins, one more entry for the end. */
    private double t1, t2, d1, d2 = 1;
    public final double[] from;

    public Plan() { this(""); }
    public Plan(String film) {
        this.film = ULTRA.equalsIgnoreCase(film) ? ULTRA : ""; boolean u = ultra();
        names = u ? ULTRA_SHOTS : SHOTS; asked = (u ? ULTRA_BEATS : NOMINAL).clone(); start = new int[names.length + 1]; from = new double[names.length + 1];
        if (u) { bpm = 113; drop = 42.60; drop2 = 59.60; offset = 0.12; music = "monolith_ultra.mp3"; }
    }
    public boolean ultra() { return !film.isEmpty(); }
    public String file() { return ultra() ? ULTRA_FILE : FILE; }
    /** The number of a shot of this film by its name, -1 if it has none of that name. */
    public int shot(String name) { for (int i = 0; i < names.length; i++) if (names[i].equalsIgnoreCase(name)) return i; return -1; }
    /** Every cut falls on a beat, counted from the drop both ways: a shot then lasts up to half a beat more or less than it was asked to. */
    public boolean snap = true;
    /** Set when the shot before the drop had to give way: what it was asked to last and what it lasts. */
    public String note = "";

    public static int index(String shot) { for (int i = 0; i < SHOTS.length; i++) if (SHOTS[i].equalsIgnoreCase(shot)) return i; return -1; }

    /**
     * The shot before the drop ends exactly when the bass comes in: its length follows from the track, whatever the file asks for it.
     * Everything else lasts as long as it is told to, or, with {@link #snap}, to the nearest beat. The film lasts the sum of its shots either way.
     */
    public Plan settle() {
        if (ultra()) return settleBeats();
        double before = 0; for (int i = 0; i < C; i++) before += asked[i];
        double c = drop - offset - before; note = "";
        if (c >= 1.0 && c <= 30 && Math.abs(c - asked[C]) > 1e-6) { note = String.format(java.util.Locale.ROOT, "C: %.2f -> %.2f", asked[C], c); asked[C] = c; }
        else if (c < 1.0 || c > 30) note = "C keeps its length: the drop does not fall after shot B with this offset";
        double t = 0; for (int i = 0; i < SHOTS.length; i++) { start[i] = (int) Math.round(t * 20); t += asked[i]; }
        start[SHOTS.length] = (int) Math.round(t * 20);
        if (snap) {
            int beats = 0;
            for (int i = D - 1; i >= 1; i--) {                                                   // back from the drop: the beginning of the track has no drum, but it has the same beat
                beats = Math.min(beats - 1, (int) Math.round((start[i] - start[D]) / beat())); int at = (int) Math.round(beatTick(beats));
                if (at <= i) break;                                                              // no room left before the drop: what is left keeps the lengths it was given
                start[i] = at;
            }
            beats = 0;
            for (int i = D + 1; i < SHOTS.length; i++) { beats = Math.max(beats + 1, (int) Math.round((start[i] - start[D]) / beat())); start[i] = (int) Math.round(beatTick(beats)); }
            start[SHOTS.length] = start[K] + (int) Math.round(asked[K] * 20);
        }
        return this;
    }
    /**
     * The second film is cut in beats. Its track keeps its tempo, so every cut follows from one anchor, the drop, and the tempo; the second anchor checks them:
     * if it lies on that grid (to a fifth of a second), the beats between the two are laid exactly between them, and if not, it is left out and said so.
     */
    private Plan settleBeats() {
        double b = beat(), at = 0;
        for (int i = 0; i < names.length; i++) { from[i] = at; at += asked[i]; }
        from[names.length] = at; d1 = from[U_DROP]; d2 = from[U_DROP2]; note = "";
        t1 = (drop - offset) * 20; double grid = t1 + (d2 - d1) * b; t2 = drop2 > drop ? (drop2 - offset) * 20 : grid;
        if (Math.abs(t2 - grid) > 4) { note = String.format(java.util.Locale.ROOT, "t_drop2 %.2f lies %.2f s off the beat that t_drop and bpm give: left out", drop2, (t2 - grid) / 20); t2 = grid; }
        for (int i = 0; i <= names.length; i++) start[i] = i == 0 ? 0 : Math.max(start[i - 1] + 1, (int) Math.round(tickOf(from[i])));
        return this;
    }
    /** The second film: the tick at which a beat of it sounds, beats counted from its first picture; and the beat that sounds at a tick. */
    public double tickOf(double beat) { return beat <= d1 ? t1 + (beat - d1) * beat() : beat <= d2 ? t1 + (beat - d1) * (t2 - t1) / (d2 - d1) : t2 + (beat - d2) * beat(); }
    public double song(double tick) { return tick <= t1 ? d1 + (tick - t1) / beat() : tick <= t2 ? d1 + (tick - t1) * (d2 - d1) / (t2 - t1) : d2 + (tick - t2) / beat(); }
    /**
     * The second film: the beat of the film at a tick, reckoned inside the shot that tick belongs to. A cut is rounded to a whole tick, so the beat the track is at
     * may be a twentieth off the beat the script is at; what the script does on a beat it must do on the cut, to the tick.
     */
    public double beatAt(double tick) { int k = at((int) Math.floor(tick)); return k < 0 ? tick / beat() : k >= names.length ? from[names.length] : from[k] + (tick - start[k]) * asked[k] / Math.max(1, length(k)); }
    /** The second film: 1 on every beat of its track, falling to 0 before the next. */
    public double kick(double tick) { double f = song(tick); f -= Math.floor(f); return Math.exp(-f * 4.5); }
    public int total() { return start[names.length]; }
    public int length(int shot) { return start[shot + 1] - start[shot]; }
    /** The shot that is on at this tick; -1 before the first picture, the number of shots after the last. */
    public int at(int tick) { if (tick < 0) return -1; for (int i = 0; i < names.length; i++) if (tick < start[i + 1]) return i; return names.length; }
    /** What a shot really lasts, in seconds. */
    public double seconds(int shot) { return length(shot) / 20.0; }
    /** The beat that sounds as this shot begins, counted from the drop: a whole number for every shot after the drop when the cuts are snapped. */
    public int beatOf(int shot) { return (int) Math.round((start[shot] - start[D]) / beat()); }
    /** Ticks of one beat. */
    public double beat() { return 1200.0 / Math.max(30, Math.min(400, bpm)); }
    /** The tick of the n-th beat counted from the drop. */
    public double beatTick(int n) { return start[D] + n * beat(); }
    /** How many whole beats have gone by since the drop at this tick; negative before it. */
    public int beats(double tick) { return (int) Math.floor((tick - start[D]) / beat() + 1e-6); }
    /** 1 on a beat, falling to 0 before the next: for everything that should jump with the bass. Nothing before the drop. */
    public double pulse(double tick) { if (tick < start[D]) return 0; double f = (tick - start[D]) / beat(); f -= Math.floor(f); return Math.exp(-f * 4.5); }

    // ------------------------------------------------------------------ the file
    public static Plan read(Path dir) { return read(dir, ""); }
    public static Plan read(Path dir, String film) {
        Plan p = new Plan(film); Path f = dir.resolve(p.file()); boolean u = p.ultra();
        try {
            if (Files.exists(f)) {
                JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
                if (o.has("bpm")) p.bpm = o.get("bpm").getAsDouble();
                if (o.has("t_drop")) p.drop = o.get("t_drop").getAsDouble();
                if (o.has("music_offset")) p.offset = o.get("music_offset").getAsDouble();
                if (o.has("music_file")) p.music = o.get("music_file").getAsString().trim();
                if (o.has("snap_to_beat")) p.snap = o.get("snap_to_beat").getAsBoolean();
                if (o.has("music_shift_ms")) p.shift = Math.max(-2000, Math.min(2000, o.get("music_shift_ms").getAsInt()));
                if (u && o.has("t_drop2")) p.drop2 = o.get("t_drop2").getAsDouble();
                if (u && o.has("slow_rate")) p.slow = Math.max(0.1, Math.min(1, o.get("slow_rate").getAsDouble()));
                if (o.has("shots") && o.get("shots").isJsonObject()) { JsonObject s = o.getAsJsonObject("shots"); for (int i = 0; i < p.names.length; i++) if (s.has(p.names[i])) p.asked[i] = Math.max(u ? 0.25 : 0.5, Math.min(u ? 64 : 60, s.get(p.names[i]).getAsDouble())); }
            } else write(dir, p);
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] trailer: " + f + " cannot be read, the script keeps its own numbers: " + e); return new Plan(film).settle(); }
        return p.settle();
    }
    private static void write(Path dir, Plan p) throws IOException {
        if (p.ultra()) {
            StringBuilder b = new StringBuilder("{\n  \"_\": \"Ultra trailer of MONOLITH: ARSENAL, cut in beats of its track. t_drop: the second of the track where the drop begins (shot D1). t_drop2: the second where the bass leaves for one beat (shot M0), 32 beats later. music_offset: the second of the track that sounds with the first picture, its first beat. music_file lies in the folder config of the game that films. music_shift_ms: start the music so much further into the track, when the sound comes late on the recording. slow_rate: how much slower the game runs in the slow shots. shots: beats.\",\n");
            b.append("  \"bpm\": ").append(p.bpm).append(",\n  \"t_drop\": ").append(p.drop).append(",\n  \"t_drop2\": ").append(p.drop2).append(",\n  \"music_offset\": ").append(p.offset).append(",\n  \"music_shift_ms\": ").append(p.shift).append(",\n  \"music_file\": \"").append(p.music).append("\",\n  \"slow_rate\": ").append(p.slow).append(",\n  \"shots\": {");
            for (int i = 0; i < p.names.length; i++) b.append(i == 0 ? "" : ", ").append('"').append(p.names[i]).append("\": ").append(ULTRA_BEATS[i]);
            b.append("}\n}\n"); Files.createDirectories(dir); Files.writeString(dir.resolve(ULTRA_FILE), b.toString(), StandardCharsets.UTF_8); return;
        }
        StringBuilder b = new StringBuilder("{\n  \"_\": \"Trailer of MONOLITH: ARSENAL. t_drop: the second of the track where its bass comes in. music_offset: the second of the track that sounds with the first picture. music_file lies in the folder config of the game that films. snap_to_beat: every cut falls on a beat. music_shift_ms: start the music so much further into the track, when the sound of a recording comes late.\",\n");
        b.append("  \"bpm\": ").append(p.bpm).append(",\n  \"t_drop\": ").append(p.drop).append(",\n  \"music_offset\": ").append(p.offset).append(",\n  \"music_shift_ms\": ").append(p.shift).append(",\n  \"music_file\": \"").append(p.music).append("\",\n  \"snap_to_beat\": ").append(p.snap).append(",\n  \"shots\": {");
        for (int i = 0; i < SHOTS.length; i++) b.append(i == 0 ? "" : ", ").append('"').append(SHOTS[i]).append("\": ").append(NOMINAL[i]);
        b.append("}\n}\n"); Files.createDirectories(dir); Files.writeString(dir.resolve(FILE), b.toString(), StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ over the wire
    public CompoundTag tag() {
        CompoundTag t = new CompoundTag(); t.putString("film", film); t.putDouble("drop2", drop2); t.putDouble("slow", slow); t.putDouble("bpm", bpm); t.putDouble("drop", drop); t.putDouble("offset", offset); t.putString("music", music); t.putBoolean("snap", snap); t.putInt("shift", shift);
        long[] a = new long[names.length]; for (int i = 0; i < a.length; i++) a[i] = Double.doubleToLongBits(asked[i]); t.putLongArray("asked", a); return t;
    }
    public static Plan of(CompoundTag t) {
        Plan p = new Plan(t.getStringOr("film", "")); p.drop2 = t.getDoubleOr("drop2", p.drop2); p.slow = t.getDoubleOr("slow", p.slow); p.bpm = t.getDoubleOr("bpm", p.bpm); p.drop = t.getDoubleOr("drop", p.drop); p.offset = t.getDoubleOr("offset", p.offset); p.music = t.getStringOr("music", p.music); p.snap = t.getBooleanOr("snap", true); p.shift = t.getIntOr("shift", 0);
        long[] a = t.getLongArray("asked").orElse(new long[0]); for (int i = 0; i < Math.min(a.length, p.names.length); i++) p.asked[i] = Double.longBitsToDouble(a[i]);
        return p.settle();
    }
}
