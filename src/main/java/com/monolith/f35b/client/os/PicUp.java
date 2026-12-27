package com.monolith.f35b.client.os;

import com.monolith.f35b.os.OsServer;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.util.Arrays;

import static com.monolith.f35b.client.os.Os.L;

/**
 * A photograph in a message as large as it is worth looking at. One message carries twenty-eight thousand bytes, and a picture squeezed
 * into them is a stamp nobody can make anything out on. So it goes up piece by piece, each piece answered, and the message then names it
 * by its sum. A server that does not know this way, or has no room, gets the small one as before.
 */
final class PicUp {
    private static final int PIECE = 28000;
    private static int count, id, at; private static byte[] big, raw; private static String ch = ""; private static long heard;

    /** @param b the picture as it is to arrive @param source the file it was made of, for a smaller one if this one cannot go */
    static void send(String channel, byte[] b, byte[] source) {
        if (b.length <= OsServer.PICTURE) { AppsNet.Chat.say(channel, "", b, ""); return; }
        if (big != null) { Os.note(L("Подожди, прошлое фото ещё уходит", "Wait, the last photo is still on its way")); return; }
        big = b; raw = source; ch = channel; id = ++count; at = 0; piece();
    }
    private static void piece() { byte[] d = Arrays.copyOfRange(big, at, Math.min(big.length, at + PIECE)); heard = System.currentTimeMillis(); Os.send("pic", "id", id, "o", (long) at, "all", big.length, "d", d); }
    static void heard(CompoundTag t) {
        if (big == null || t.getIntOr("id", 0) != id) return;
        if (t.getBooleanOr("no", false)) { small(); return; }
        String h = t.getStringOr("h", "");
        if (!h.isEmpty()) { Store.own(h, big); AppsNet.Chat.say(ch, "", null, h); big = raw = null; return; }
        long o = t.getLongOr("o", -1); if (o <= at || o > big.length) { small(); return; }
        at = (int) o; piece();
    }
    static void tick() { if (big != null && System.currentTimeMillis() - heard > 5000) small(); }
    static void leave() { big = raw = null; }
    /** From 0 to 1 while one is going up, otherwise -1. */
    static float progress() { return big == null ? -1 : at / (float) big.length; }
    /** The old way: one message, a small picture. */
    private static void small() {
        byte[] src = raw; String to = ch; big = raw = null; if (src == null) return;
        Store.WORK.execute(() -> {
            try { byte[] b = Pics.letter(src, OsServer.PICTURE); Minecraft.getInstance().execute(() -> AppsNet.Chat.say(to, "", b, "")); }
            catch (IOException | RuntimeException | LinkageError e) { Minecraft.getInstance().execute(() -> Os.note(L("Фото не отправилось", "The photo was not sent"))); }
        });
    }
    private PicUp() { }
}
