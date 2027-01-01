package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.OsServer;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static com.monolith.f35b.client.os.Os.L;

/**
 * A voice, a song or a film on its way to the others. It goes up to the server piece by piece, a few of them ahead of the answers; when the server has it whole
 * and has found nothing wrong with it, the message that names it is said in the talk it was meant for. One at a time.
 */
public final class ClipUp {
    private static final int AHEAD = 5; private static byte[] data; private static String ch = "", kind = "", name = ""; private static int count, id, sent, got; private static long heard; private static volatile int making = -1;

    /** Whether this server takes files at all. */
    static boolean can() { return Os.clip > 0; }
    public static boolean busy() { return data != null || making >= 0; }
    /** For the button: how far it is, made smaller first and then carried up. */
    static int percent() { return making >= 0 ? making : data != null ? (int) (100L * got / Math.max(1, data.length)) : 0; }
    private static boolean one() { if (!busy()) return true; Os.note(L("Подожди, прошлый файл ещё уходит", "Wait, the last file is still on its way")); return false; }
    /** A song or a film of his own. */
    public static void file(String channel, Path p) {
        if (!one()) return; boolean film = p.getFileName().toString().matches(Media.VIDEO); making = 0; int most = Math.min(OsServer.CLIP_FILM, Math.max(1 << 20, Os.clip));
        Store.WORK.execute(() -> {
            byte[] b = null; String wrong = "", note = "", n = p.getFileName().toString();
            try {
                long size = Files.size(p);
                if (film) { if (size > Media.MOST * 2) wrong = L("Видео слишком большое", "The film is too large"); else { Slim.Made m = Slim.film(Files.readAllBytes(p), most, k -> making = Math.min(99, k)); if (m == null) wrong = L("Видео со звуком больше ", "A film with sound over ") + (most >> 20) + L(" МБ не отправить", " MB cannot be sent"); else { b = m.data(); if (m.cut()) note = L("Видео длинное: уходят первые ", "A long film: the first ") + m.secs() + L(" с", " s go"); } } }
                else if (size > OsServer.CLIP_SONG) wrong = L("Песня больше ", "The song is over ") + (OsServer.CLIP_SONG >> 20) + L(" МБ", " MB"); else b = Files.readAllBytes(p);
            } catch (IOException | RuntimeException | LinkageError e) { wrong = L("Файл не открывается", "The file does not open"); System.err.println("[monolith_f35b] clip: " + e); }
            byte[] d = b; String w = wrong, s = note; Minecraft.getInstance().execute(() -> { making = -1; if (!s.isEmpty()) Os.note(s); if (d == null) { Os.note(w); return; } send(channel, film ? "video" : "music", n, d); });
        });
    }
    /** A GIF of a film of his own: its beginning, without the sound. The server cuts it out. */
    public static void gif(String channel, Path p) {
        if (!one()) return; making = 0; int most = Math.min(8 << 20, Math.max(1 << 20, Os.clip));
        Store.WORK.execute(() -> {
            byte[] b = null; try { if (Files.size(p) <= Media.MOST * 2) { Slim.Made m = Slim.film(Files.readAllBytes(p), most, false, k -> making = Math.min(99, k)); if (m != null) b = m.data(); } } catch (IOException | RuntimeException | LinkageError e) { System.err.println("[monolith_f35b] gif: " + e); }
            byte[] d = b; Minecraft.getInstance().execute(() -> { making = -1; if (d == null) { Os.note(L("Из этого видео гифка не вышла", "No GIF came of this film")); return; } send(channel, "gif", p.getFileName().toString(), d); });
        });
    }
    static void send(String channel, String what, String called, byte[] b) { if (!one()) return; data = b; ch = channel; kind = what; name = called; id = ++count; sent = got = 0; heard = System.currentTimeMillis(); more(); }
    /** The first piece goes alone: the answer to it says whether the file is wanted at all. */
    private static void more() {
        while (data != null && sent < data.length && (sent == 0 || got > 0) && sent - got < AHEAD * OsServer.CLIP) {
            byte[] d = Arrays.copyOfRange(data, sent, Math.min(data.length, sent + OsServer.CLIP)); CompoundTag t = new CompoundTag(); t.putInt("id", id); t.putInt("o", sent); if (sent == 0) { t.putString("k", kind); t.putString("n", name); } t.putInt("all", data.length); t.putByteArray("d", d); sent += d.length; Os.send("clip", t);
        }
    }
    static void heard(CompoundTag t) {
        if (data == null || t.getIntOr("id", 0) != id) return; heard = System.currentTimeMillis(); String no = t.getStringOr("no", ""), h = t.getStringOr("h", "");
        if (!no.isEmpty()) { data = null; Os.note(why(no)); return; }
        if (!h.isEmpty()) { Store.own(h, data); data = null; AppsNet.Chat.clip(ch, h); return; }
        got = Math.max(got, t.getIntOr("o", 0)); more();
    }
    static void tick() { if (data != null && System.currentTimeMillis() - heard > 15_000) { data = null; Os.note(L("Сервер не отвечает: файл не отправлен", "The server does not answer: nothing was sent")); } }
    static void leave() { data = null; }
    private static String why(String no) {
        return switch (no) {
            case "off" -> L("На этом сервере файлы в чат не отправляют", "Files cannot be sent in the chat of this server");
            case "large" -> L("Файл больше, чем разрешает сервер", "The file is larger than this server allows");
            case "much" -> L("Слишком много файлов за час, попробуй позже", "Too many files in an hour, try later");
            case "busy" -> L("Сервер принимает другие файлы, повтори через минуту", "The server is taking other files, try again in a minute");
            case "long" -> L("Голосовое длиннее двух минут", "The voice message is over two minutes long");
            case "tool" -> L("Гифку делает сервер, а на нём нет ffmpeg", "The server makes the GIF, and it has no ffmpeg");
            case "kind", "bad" -> L("Такой файл отправить нельзя: нужны mp3, ogg, wav или видео avi из игры", "This file cannot be sent: mp3, ogg, wav or a film of the game");
            default -> L("Файл не дошёл, отправь ещё раз", "The file did not arrive, send it again");
        };
    }
    private ClipUp() { }
}
