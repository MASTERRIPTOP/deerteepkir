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
    private static long asked;
    static synchronized void again() { has = null; }

    public static Made make(String kind, String name, byte[] raw) throws No, IOException, InterruptedException {
        String stem = name.lastIndexOf('.') > 0 ? name.substring(0, name.lastIndexOf('.')) : name;
        if (kind.equals("music")) {
            if (name.matches(Media.SOUND) && Media.millis(raw) >= 500) return new Made(name, raw);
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
            List<String> c = new ArrayList<>(List.of(tool(), "-hide_banner", "-nostdin", "-loglevel", "error", "-y", "-protocol_whitelist", "file", "-i", a.toString(), "-map_metadata", "-1"));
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
    private Fit() { }
}
