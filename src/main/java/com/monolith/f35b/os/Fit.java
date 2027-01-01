package com.monolith.f35b.os;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Makes a file that came from outside fit the pocket computer. A song the game can play (mp3, ogg, wav) passes as it is. Anything else is turned by
 * ffmpeg, where the machine has it: other sound into mp3, a film into the pictures-and-sound AVI the player and the television show.
 * A machine without ffmpeg, a telephone for one, says so instead.
 */
public final class Fit {
    /** Why it did not work: "tool" no ffmpeg here, "bad" not what its name says, "long" too large after all, "kind" nothing the computer shows. */
    public static final class No extends Exception { public final String why; No(String why) { super(why); this.why = why; } }
    public record Made(String name, byte[] data) { }

    private static Boolean has;
    private static String tool() { String s = System.getProperty("monolith.ffmpeg"); return s == null || s.isBlank() ? "ffmpeg" : s; }
    /** Whether this machine can turn files. A yes is kept; a no is asked again after a minute, so that the tool can be put on a running server. */
    public static synchronized boolean ffmpeg() {
        long now = System.currentTimeMillis(); boolean stale = has != null && !has && now - asked > 60_000;
        if (has == null || stale) try {
            asked = now;
            Process p = new ProcessBuilder(tool(), "-version").redirectErrorStream(true).start(); p.getOutputStream().close(); p.getInputStream().readAllBytes();
            has = p.waitFor(10, TimeUnit.SECONDS) && p.exitValue() == 0; if (!has) p.destroyForcibly();
        } catch (IOException | RuntimeException e) { has = false; } catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; }
        return has;
    }
    private static long asked; private static Boolean nice;
    /** Whether this machine knows how to let the game go first. */
    private static synchronized boolean polite() { if (nice == null) nice = Files.isExecutable(Path.of("/usr/bin/nice")) || Files.isExecutable(Path.of("/bin/nice")); return nice; }
    static synchronized void again() { has = null; }

    public static Made make(String kind, String name, byte[] raw) throws No, IOException, InterruptedException {
        String stem = name.lastIndexOf('.') > 0 ? name.substring(0, name.lastIndexOf('.')) : name;
        if (kind.equals("music") || kind.equals("voice")) {
            if (name.matches(Media.SOUND) && Media.millis(raw) >= 500) return new Made(name, raw);
            byte[] said = voice(raw); if (said != null) return new Made(stem + ".wav", said);                // a voice message: opened here, no tool asked for
            String in = sound(raw); if (in == null) throw new No("bad"); if (!ffmpeg()) throw new No("tool");
            byte[] o = run(raw, in, "mp3", 150, "-vn", "-ac", "2", "-ar", "44100", "-c:a", "libmp3lame", "-b:a", "160k", "-f", "mp3");
            if (o == null || Media.millis(o) < 500) throw new No("bad"); return new Made(stem + ".mp3", o);
        }
        if (kind.equals("video")) {
            if (film(raw)) return new Made(stem + ".avi", raw);
            String in = moving(raw); if (in == null) throw new No("bad"); if (!ffmpeg()) throw new No("tool");
            String look = "scale=w='min(480,iw)':h='min(480,ih)':force_original_aspect_ratio=decrease:force_divisible_by=2,fps=16";
            byte[] o = run(raw, in, "avi", 420, "-t", "300", "-vf", look, "-c:v", "mjpeg", "-q:v", "7", "-pix_fmt", "yuvj420p", "-c:a", "libmp3lame", "-ar", "44100", "-ac", "2", "-b:a", "112k", "-f", "avi");
            if (o == null) o = run(raw, in, "avi", 420, "-t", "300", "-vf", look, "-c:v", "mjpeg", "-q:v", "7", "-pix_fmt", "yuvj420p", "-c:a", "pcm_s16le", "-ar", "22050", "-ac", "1", "-f", "avi");       // an ffmpeg without the MP3 writer: plain sound
            if (o == null || !film(o)) throw new No("bad"); return new Made(stem + ".avi", o);
        }
        throw new No("kind");
    }

    /**
     * A film of the game, or one of another messenger, as Telegram and Discord show it where it stands: MP4, no larger than this. Two threads at most and
     * behind everything else, since the game runs on the same machine. Null when there is no ffmpeg here or it did not work.
     */
    static byte[] mp4(byte[] raw, int secs, long most) throws IOException, InterruptedException {
        String in = film(raw) ? "avi" : moving(raw); if (in == null || !ffmpeg()) return null; int len = secs > 0 ? secs : Math.max(1, Media.millis(raw) / 1000), sound = 64, kbps = (int) Math.max(90, Math.min(2200, most * 8 * 0.9 / len / 1000 - sound));
        String look = "scale=w='min(960,iw)':h='min(960,ih)':force_original_aspect_ratio=decrease:force_divisible_by=2";
        for (String[] c : new String[][]{{"-c:v", "libx264", "-preset", "veryfast", "-crf", "25", "-maxrate", kbps + "k", "-bufsize", kbps * 2 + "k"}, {"-c:v", "mpeg4", "-b:v", Math.min(1400, kbps) + "k", "-maxrate", kbps + "k", "-bufsize", kbps * 2 + "k"}}) {
            List<String> how = new ArrayList<>(List.of("-threads", "2", "-t", "600", "-vf", look)); how.addAll(List.of(c)); how.addAll(List.of("-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", sound + "k", "-ac", "2", "-movflags", "+faststart", "-f", "mp4"));
            try { byte[] o = run(raw, in, "mp4", 300, how.toArray(new String[0])); if (o != null && o.length <= most) return o; } catch (No e) { /* the other way, then */ }
        }
        return null;
    }

    /** Opus in an Ogg file, which the player of the game opens through {@link #voice}. */
    public static boolean opus(byte[] b) { return b.length > 64 && is(b, 0, "OggS") && is(b, 28, "OpusHead"); }
    /**
     * A voice message as Telegram and Discord send them: Opus in an Ogg file, which the game does not play. It is opened with the coder the mod's
     * own radio speaks through and written out as plain sound, one channel at 16000 a second: a minute is two megabytes. This needs no ffmpeg.
     * @return the WAV, or null when the file is not of that kind
     */
    public static byte[] voice(byte[] b) throws No {
        if (b.length < 64 || !is(b, 0, "OggS")) return null;
        List<byte[]> packets = new ArrayList<>(); java.io.ByteArrayOutputStream cur = new java.io.ByteArrayOutputStream(); long last = 0;
        for (int i = 0; i + 27 <= b.length && is(b, i, "OggS"); ) {
            int segs = b[i + 26] & 255, p = i + 27 + segs; if (p > b.length) break;
            long g = 0; for (int k = 7; k >= 0; k--) g = g << 8 | b[i + 6 + k] & 255L; if (g > 0) last = g;                     // -1 on a page no packet ends on
            for (int s = 0; s < segs; s++) { int n = Math.min(b[i + 27 + s] & 255, b.length - p); cur.write(b, p, n); p += n; if ((b[i + 27 + s] & 255) < 255) { packets.add(cur.toByteArray()); cur.reset(); } }
            i = p; if (packets.size() > 400_000) return null;
        }
        if (packets.size() < 3 || packets.get(0).length < 19 || !is(packets.get(0), 0, "OpusHead")) return null;
        byte[] head = packets.get(0); int ch = head[9] & 255, skip = (head[10] & 255 | (head[11] & 255) << 8) / 3; if (ch < 1 || ch > 2 || head[18] != 0) return null;      // more than two channels: not a voice, let the tool have it
        final int rate = 16000, frame = rate * 120 / 1000; long want = last > 0 ? Math.max(0, last / 3 - skip) : Long.MAX_VALUE, done = 0, seen = 0;
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(1 << 16); short[] pcm = new short[frame * ch];
        try {
            com.monolith.f35b.lib.opus.OpusDecoder dec = new com.monolith.f35b.lib.opus.OpusDecoder(rate, ch);
            for (int k = 2; k < packets.size() && done < want; k++) {
                byte[] pk = packets.get(k); if (pk.length == 0) continue; int n;
                try { n = dec.decode(pk, 0, pk.length, pcm, 0, frame, false); } catch (com.monolith.f35b.lib.opus.OpusException | RuntimeException e) { continue; }      // a packet that cannot be read is a gap, not the end
                for (int s = 0; s < n && done < want; s++, seen++) {
                    if (seen < skip) continue;
                    int v = ch == 1 ? pcm[s] : (pcm[2 * s] + pcm[2 * s + 1]) / 2; out.write(v & 255); out.write(v >> 8 & 255); done++;
                }
                if (out.size() > 19 << 20) throw new No("long");
            }
        } catch (com.monolith.f35b.lib.opus.OpusException e) { return null; }
        if (done < rate / 5) return null;
        byte[] sound = out.toByteArray(); java.nio.ByteBuffer w = java.nio.ByteBuffer.allocate(44 + sound.length).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        w.put("RIFF".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(36 + sound.length).put("WAVEfmt ".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2).putShort((short) 2).putShort((short) 16);
        w.put("data".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(sound.length).put(sound);
        return w.array();
    }

    private static boolean is(byte[] b, int i, String s) { if (i < 0 || i + s.length() > b.length) return false; for (int k = 0; k < s.length(); k++) if (b[i + k] != (byte) s.charAt(k)) return false; return true; }
    /** A film of this game already: an AVI whose pictures are JPEGs. */
    static boolean film(byte[] b) {
        if (b.length < 300 || !is(b, 0, "RIFF") || !is(b, 8, "AVI ")) return false;
        for (int i = 12, end = Math.min(b.length - 4, 8192); i < end; i++) if (is(b, i, "MJPG") || is(b, i, "mjpg")) return true;
        return false;
    }
    /**
     * What kind of sound file it is by its first bytes, or null. Only real containers go to ffmpeg, never a list of other files or addresses
     * dressed up as a song: such a list would make it read what it should not.
     */
    static String sound(byte[] b) {
        if (b.length < 64) return null;
        if (is(b, 0, "OggS")) return "ogg"; if (is(b, 0, "fLaC")) return "flac"; if (is(b, 0, "RIFF") && is(b, 8, "WAVE")) return "wav"; if (is(b, 4, "ftyp")) return "m4a"; if (is(b, 0, "FORM") && (is(b, 8, "AIFF") || is(b, 8, "AIFC"))) return "aiff";
        if (is(b, 0, "ID3")) return "mp3";
        if ((b[0] & 255) == 0xFF && (b[1] & 0xE0) == 0xE0) return (b[1] & 0x06) != 0 ? "mp3" : (b[1] & 0xF0) == 0xF0 ? "aac" : null;      // the layer bits: none of them set is the other kind of frame
        if ((b[0] & 255) == 0x30 && (b[1] & 255) == 0x26 && (b[2] & 255) == 0xB2 && (b[3] & 255) == 0x75) return "wma"; if ((b[0] & 255) == 0x1A && (b[1] & 255) == 0x45 && (b[2] & 255) == 0xDF && (b[3] & 255) == 0xA3) return "mka";
        return null;
    }
    static String moving(byte[] b) {
        if (b.length < 64) return null;
        if (is(b, 4, "ftyp") || is(b, 4, "moov") || is(b, 4, "mdat") || is(b, 4, "wide") || is(b, 4, "free")) return "mp4"; if ((b[0] & 255) == 0x1A && (b[1] & 255) == 0x45 && (b[2] & 255) == 0xDF && (b[3] & 255) == 0xA3) return "mkv";
        if (is(b, 0, "RIFF") && is(b, 8, "AVI ")) return "avi"; if (is(b, 0, "GIF8")) return "gif"; if (is(b, 0, "OggS")) return "ogv"; if (is(b, 0, "FLV")) return "flv";
        return null;
    }

    /** One run of ffmpeg from a file to a file, in a folder of its own. Null when it failed or took too long. */
    private static byte[] run(byte[] raw, String in, String out, int seconds, String... how) throws No, IOException, InterruptedException {
        Path dir = Files.createTempDirectory("monolith-fit"), a = dir.resolve("in." + in), b = dir.resolve("out." + out), log = dir.resolve("log.txt");
        try {
            Files.write(a, raw);
            List<String> c = new ArrayList<>(polite() ? List.of("nice", "-n", "15") : List.of()); c.addAll(List.of(tool(), "-hide_banner", "-nostdin", "-loglevel", "error", "-y", "-protocol_whitelist", "file", "-i", a.toString(), "-map_metadata", "-1"));
            c.addAll(List.of(how)); c.add(b.toString());
            Process p = new ProcessBuilder(c).directory(dir.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start(); p.getOutputStream().close();
            if (!p.waitFor(seconds, TimeUnit.SECONDS)) { p.destroyForcibly(); p.waitFor(5, TimeUnit.SECONDS); System.err.println("[monolith_f35b] ffmpeg took over " + seconds + " s, stopped"); return null; }
            if (p.exitValue() != 0 || !Files.isRegularFile(b) || Files.size(b) < 64) { String s = Files.isRegularFile(log) ? Files.readString(log) : ""; System.err.println("[monolith_f35b] ffmpeg: " + s.strip().lines().reduce((x, y) -> y).orElse("no file").toLowerCase(Locale.ROOT)); return null; }
            if (Files.size(b) > Media.MOST) throw new No("long");
            return Files.readAllBytes(b);
        } finally {
            for (Path f : new Path[]{a, b, log, dir}) try { Files.deleteIfExists(f); } catch (IOException ignored) { }
        }
    }
    /**
     * The moments of a sticker or a GIF, each as a PNG of its own. A WebM sticker is asked of the one reader that knows what of it one sees through; where
     * there is none the other one has to do.
     */
    static List<byte[]> moments(byte[] raw, String in, boolean still, int side, int most, int ms) throws IOException, InterruptedException {
        for (String by : in.equals("mkv") ? new String[]{"libvpx-vp9", ""} : new String[]{""}) {
            Path dir = Files.createTempDirectory("monolith-fit"), a = dir.resolve("in." + in);
            try {
                Files.write(a, raw); List<String> c = new ArrayList<>(polite() ? List.of("nice", "-n", "10") : List.of()); c.addAll(List.of(tool(), "-hide_banner", "-nostdin", "-loglevel", "error", "-y", "-threads", "2", "-protocol_whitelist", "file")); if (!by.isEmpty()) c.addAll(List.of("-c:v", by));
                c.addAll(List.of("-i", a.toString(), "-an", "-vf", (still ? "" : String.format(Locale.ROOT, "fps=%.3f,", 1000.0 / ms)) + "scale=w='min(" + side + ",iw)':h='min(" + side + ",ih)':force_original_aspect_ratio=decrease:flags=lanczos,format=rgba", "-frames:v", "" + most, dir.resolve("m%03d.png").toString()));
                Process p = new ProcessBuilder(c).directory(dir.toFile()).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start(); p.getOutputStream().close(); if (!p.waitFor(25, TimeUnit.SECONDS)) { p.destroyForcibly(); p.waitFor(5, TimeUnit.SECONDS); continue; }
                List<byte[]> l = new ArrayList<>(); for (int i = 1; i <= most; i++) { Path f = dir.resolve(String.format(Locale.ROOT, "m%03d.png", i)); if (!Files.isRegularFile(f)) break; l.add(Files.readAllBytes(f)); } if (!l.isEmpty()) return l;
            } finally { try (var s = Files.list(dir)) { for (Path f : s.toList()) Files.deleteIfExists(f); } catch (IOException e) { /* the system clears its own folder */ } Files.deleteIfExists(dir); }
        }
        return List.of();
    }
    /** From one kind of file to another for the other messenger: a WebM sticker as a GIF one sees through, a PNG as a WebP. Null when this machine cannot. */
    static byte[] turn(byte[] raw, String in, String out) throws InterruptedException {
        if (!ffmpeg()) return null;
        for (String by : in.equals("mkv") ? new String[]{"libvpx-vp9", ""} : new String[]{""}) {
            Path dir = null;
            try {
                dir = Files.createTempDirectory("monolith-fit"); Path a = dir.resolve("in." + in), b = dir.resolve("out." + out); Files.write(a, raw); List<String> c = new ArrayList<>(polite() ? List.of("nice", "-n", "10") : List.of()); c.addAll(List.of(tool(), "-hide_banner", "-nostdin", "-loglevel", "error", "-y", "-threads", "2", "-protocol_whitelist", "file")); if (!by.isEmpty()) c.addAll(List.of("-c:v", by)); c.addAll(List.of("-i", a.toString(), "-an"));
                switch (out) {
                    case "gif" -> c.addAll(List.of("-t", "12", "-vf", "fps=14,scale=w='min(320,iw)':h='min(320,ih)':force_original_aspect_ratio=decrease:flags=lanczos,split[x][y];[x]palettegen=reserve_transparent=1[p];[y][p]paletteuse=dither=bayer:bayer_scale=4", "-loop", "0"));
                    case "webp" -> c.addAll(List.of("-vf", "scale=512:512:force_original_aspect_ratio=decrease:flags=lanczos", "-frames:v", "1", "-c:v", "libwebp", "-quality", "90"));
                    case "png" -> c.addAll(List.of("-vf", "scale=w='min(320,iw)':h='min(320,ih)':force_original_aspect_ratio=decrease:flags=lanczos", "-frames:v", "1"));
                    case "mp4" -> c.addAll(List.of("-t", "12", "-vf", "scale=w='min(480,iw)':h='min(480,ih)':force_original_aspect_ratio=decrease:force_divisible_by=2", "-c:v", "libx264", "-preset", "veryfast", "-crf", "26", "-pix_fmt", "yuv420p", "-movflags", "+faststart"));
                    default -> { return null; }
                }
                c.add(b.toString()); Process p = new ProcessBuilder(c).directory(dir.toFile()).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start(); p.getOutputStream().close(); if (!p.waitFor(40, TimeUnit.SECONDS)) { p.destroyForcibly(); p.waitFor(5, TimeUnit.SECONDS); continue; }
                if (p.exitValue() == 0 && Files.isRegularFile(b) && Files.size(b) > 64) return Files.readAllBytes(b);
            } catch (IOException e) { System.err.println("[monolith_f35b] for the other messenger: " + e); }
            finally { if (dir != null) try (var s = Files.list(dir)) { for (Path f : s.toList()) Files.deleteIfExists(f); Files.deleteIfExists(dir); } catch (IOException e) { /* the system clears its own folder */ } }
        }
        return null;
    }
    private Fit() { }
}
