package com.monolith.f35b.client.os;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.client.os.Os.L;

/**
 * Songs and films that came with messages from Telegram or Discord. The player presses Download: the server fetches the file and makes it fit, it comes
 * here piece by piece like any song of the radio, and is put among the player's own files, where the Player shows it.
 */
public final class Saved {
    private static final List<Os.Msg> COMING = new ArrayList<>();

    private static Path dir(Os.Msg m) { return Store.media().resolve(m.fk.equals("video") ? "video" : m.fk.equals("voice") ? "voice" : "music"); }
    private static String name(Os.Msg m) { String n = (m.fo.isEmpty() ? m.fn : m.fo).replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").strip(); while (n.startsWith(".")) n = n.substring(1); return n.isEmpty() ? m.fh : n; }
    /** The same name with a piece of the sum in it: for a file whose plain name is taken by another one. */
    private static String other(Os.Msg m) { String n = name(m); int dot = n.lastIndexOf('.'); return (dot > 0 ? n.substring(0, dot) : n) + " " + m.fh.substring(0, Math.min(6, m.fh.length())) + (dot > 0 ? n.substring(dot) : ""); }
    /** It lies among my files already. */
    static boolean has(Os.Msg m) {
        if (m.fz <= 0 || m.fh.isEmpty()) return false;
        try { for (String n : new String[]{name(m), other(m)}) { Path f = dir(m).resolve(n); if (Files.isRegularFile(f) && Files.size(f) == m.fz) return true; } } catch (IOException | RuntimeException e) { /* not there, then */ }
        return false;
    }
    /** The player pressed Download. */
    public static void ask(Os.Msg m) {
        if (m.kept || m.asked > 0 && System.currentTimeMillis() - m.asked < 600_000) return;
        m.wrong = ""; m.asked = System.currentTimeMillis(); CompoundTag t = new CompoundTag(); t.putString("ch", m.ch); t.putLong("id", m.id); Os.send("file", t);
    }
    /** The server has it ready under the sum that stands in the message now. */
    static void want(Os.Msg m) {
        if (m.fh.isEmpty()) return; if (has(m)) { m.kept = true; m.asked = 0; return; } if (m.asked == 0) return;
        synchronized (COMING) { if (!COMING.contains(m)) COMING.add(m); } Store.get(m.fh);
    }
    /** From 0 to 1 while it is on its way; -1 when nothing is. Below a hundredth the server is still fetching it. */
    public static float progress(Os.Msg m) {
        if (m.kept || m.asked == 0 || !m.wrong.isEmpty()) return -1; if (m.fh.isEmpty()) return 0;
        float k = Store.progress(m.fh); return k < 0 ? 0.99f : Math.max(0.01f, k);
    }
    static void tick() {
        List<Os.Msg> l; synchronized (COMING) { if (COMING.isEmpty()) return; l = new ArrayList<>(COMING); }
        for (Os.Msg m : l) {
            byte[] b = Store.get(m.fh);
            if (b == null) { if (System.currentTimeMillis() - m.asked > 900_000) { m.wrong = "net"; m.asked = 0; synchronized (COMING) { COMING.remove(m); } } continue; }
            synchronized (COMING) { COMING.remove(m); }
            Store.WORK.execute(() -> {
                try {
                    Path d = dir(m); Files.createDirectories(d); Path f = d.resolve(name(m)); if (Files.isRegularFile(f) && Files.size(f) != b.length) f = d.resolve(other(m));
                    Path tmp = f.resolveSibling(f.getFileName() + ".part"); Files.write(tmp, b); Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
                    m.kept = true; m.asked = 0; String shown = f.getFileName().toString(); boolean film = m.fk.equals("video");
                    Minecraft.getInstance().execute(() -> Os.note(L("В «Плеере», вкладка «", "In the Player, tab ") + (film ? L("Видео", "Video") : L("Музыка", "Music")) + L("»: ", ": ") + shown));
                } catch (IOException | RuntimeException e) { m.wrong = "disk"; m.asked = 0; System.err.println("[monolith_f35b] file: " + e); }
            });
        }
    }
    static void leave() { synchronized (COMING) { COMING.clear(); } }

    /** Pressing again would change nothing. */
    public static boolean never(String code) { return code.equals("big") || code.equals("gone") || code.equals("bad") || code.equals("long"); }      // "tool" is not here: ffmpeg can be put on a running server
    /** The same in two or three words, for the card of the file. */
    public static String brief(String code) {
        return switch (code) {
            case "big" -> L("больше 20 МБ: бот не достанет", "over 20 MB: out of a bot's reach");
            case "gone" -> L("файла уже нет", "the file is gone");
            case "tool" -> L("на сервере нет ffmpeg", "the server has no ffmpeg");
            case "bad" -> L("файл не читается", "the file does not read");
            case "long" -> L("слишком большой", "too large");
            case "busy" -> L("сервер занят", "the server is busy");
            default -> L("не вышло", "it failed");
        };
    }
    /** Why it did not come, in words. */
    public static String why(String code) {
        return switch (code) {
            case "big" -> L("Больше 20 МБ: такие файлы Telegram ботам не отдаёт", "Over 20 MB: Telegram does not hand such files to bots");
            case "gone" -> L("Этот файл уже не достать", "This file cannot be had any more");
            case "off" -> L("Связь с мессенджером сейчас выключена", "The link to the messenger is off now");
            case "tool" -> L("Этот формат надо переводить, а на сервере нет ffmpeg", "This kind has to be converted, and the server has no ffmpeg");
            case "bad" -> L("Файл не читается как песня или видео", "The file does not read as a song or a film");
            case "long" -> L("После перевода вышло больше 96 МБ", "It came out over 96 MB");
            case "busy" -> L("Сервер занят другими файлами, нажми через минуту", "The server is busy with other files, press again in a minute");
            case "disk" -> L("Не вышло записать файл на этом устройстве", "The file could not be written on this device");
            default -> L("Не вышло забрать файл, нажми ещё раз", "The file could not be fetched, press again");
        };
    }
    private Saved() { }
}
