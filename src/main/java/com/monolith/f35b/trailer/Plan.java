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

    /** Beats a minute; the second of the track at which its bass comes in; the second of the track that sounds with the first picture. */
    public double bpm = 98, drop = 9.8, offset = 0;
    /** The file with the music, beside the game of whoever films: in its folder config. The mod carries no music of its own. */
    public String music = "monolith_trailer.mp3";
    /** So many thousandths of a second further into the track the music begins: for a recording on which the sound comes late (more) or early (less than nought). */
    public int shift;
    /** What the script asks for, shot by shot, in seconds. */
    public final double[] asked = NOMINAL.clone();
    /** The first tick of every shot, counted from the first picture; one more entry for the end. */
    public final int[] start = new int[SHOTS.length + 1];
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
    public int total() { return start[SHOTS.length]; }
    public int length(int shot) { return start[shot + 1] - start[shot]; }
    /** The shot that is on at this tick; -1 before the first picture, the number of shots after the last. */
    public int at(int tick) { if (tick < 0) return -1; for (int i = 0; i < SHOTS.length; i++) if (tick < start[i + 1]) return i; return SHOTS.length; }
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
    public static Plan read(Path dir) {
        Plan p = new Plan(); Path f = dir.resolve(FILE);
        try {
            if (Files.exists(f)) {
                JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
                if (o.has("bpm")) p.bpm = o.get("bpm").getAsDouble();
                if (o.has("t_drop")) p.drop = o.get("t_drop").getAsDouble();
                if (o.has("music_offset")) p.offset = o.get("music_offset").getAsDouble();
                if (o.has("music_file")) p.music = o.get("music_file").getAsString().trim();
                if (o.has("snap_to_beat")) p.snap = o.get("snap_to_beat").getAsBoolean();
                if (o.has("music_shift_ms")) p.shift = Math.max(-2000, Math.min(2000, o.get("music_shift_ms").getAsInt()));
                if (o.has("shots") && o.get("shots").isJsonObject()) { JsonObject s = o.getAsJsonObject("shots"); for (int i = 0; i < SHOTS.length; i++) if (s.has(SHOTS[i])) p.asked[i] = Math.max(0.5, Math.min(60, s.get(SHOTS[i]).getAsDouble())); }
            } else write(dir, p);
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] trailer: " + f + " cannot be read, the script keeps its own numbers: " + e); return new Plan().settle(); }
        return p.settle();
    }
    private static void write(Path dir, Plan p) throws IOException {
        StringBuilder b = new StringBuilder("{\n  \"_\": \"Trailer of MONOLITH: ARSENAL. t_drop: the second of the track where its bass comes in. music_offset: the second of the track that sounds with the first picture. music_file lies in the folder config of the game that films. snap_to_beat: every cut falls on a beat. music_shift_ms: start the music so much further into the track, when the sound of a recording comes late.\",\n");
        b.append("  \"bpm\": ").append(p.bpm).append(",\n  \"t_drop\": ").append(p.drop).append(",\n  \"music_offset\": ").append(p.offset).append(",\n  \"music_shift_ms\": ").append(p.shift).append(",\n  \"music_file\": \"").append(p.music).append("\",\n  \"snap_to_beat\": ").append(p.snap).append(",\n  \"shots\": {");
        for (int i = 0; i < SHOTS.length; i++) b.append(i == 0 ? "" : ", ").append('"').append(SHOTS[i]).append("\": ").append(NOMINAL[i]);
        b.append("}\n}\n"); Files.createDirectories(dir); Files.writeString(dir.resolve(FILE), b.toString(), StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ over the wire
    public CompoundTag tag() {
        CompoundTag t = new CompoundTag(); t.putDouble("bpm", bpm); t.putDouble("drop", drop); t.putDouble("offset", offset); t.putString("music", music); t.putBoolean("snap", snap); t.putInt("shift", shift);
        long[] a = new long[SHOTS.length]; for (int i = 0; i < a.length; i++) a[i] = Double.doubleToLongBits(asked[i]); t.putLongArray("asked", a); return t;
    }
    public static Plan of(CompoundTag t) {
        Plan p = new Plan(); p.bpm = t.getDoubleOr("bpm", p.bpm); p.drop = t.getDoubleOr("drop", p.drop); p.offset = t.getDoubleOr("offset", p.offset); p.music = t.getStringOr("music", p.music); p.snap = t.getBooleanOr("snap", true); p.shift = t.getIntOr("shift", 0);
        long[] a = t.getLongArray("asked").orElse(new long[0]); for (int i = 0; i < Math.min(a.length, SHOTS.length); i++) p.asked[i] = Double.longBitsToDouble(a[i]);
        return p.settle();
    }
}
