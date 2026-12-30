package com.monolith.f35b.suit;

import com.mojang.serialization.Codec;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.war.Conf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;

import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * A skin of one's own. A server that does not ask Mojang who its players are shows everybody in the two skins the game was born with, for the
 * game takes a skin from the licence. Here a player brings his own picture: sixty-four points by sixty-four, the same sheet the game uses.
 * It is kept with the player, through death and over a restart, and everybody who sees him gets it with him.
 * Packed: one byte of marks (1: the thin arms), then the points, four bytes each, alpha first, squeezed.
 */
public final class OwnSkin {
    public static final int W = 64, POINTS = W * W, RAW = POINTS * 4, MOST = 20000;
    public static final AttachmentType<byte[]> TYPE = AttachmentRegistry.create(MonolithF35B.id("skin"), b -> b.persistent(Look.PICTURE).copyOnDeath().syncWith(ByteBufCodecs.byteArray(MOST), AttachmentSyncPredicate.all()));
    /** Told to the player himself: the staff has taken his own skin from him. */
    public static final AttachmentType<Boolean> BARRED = AttachmentRegistry.create(MonolithF35B.id("skin_barred"), b -> b.persistent(Codec.BOOL).copyOnDeath().syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));
    static void init() { }

    // ------------------------------------------------------------------ the sheet
    public static byte[] pack(int[] argb, boolean slim) {
        if (argb == null || argb.length != POINTS) throw new IllegalArgumentException("not a skin");
        byte[] raw = new byte[RAW];
        for (int i = 0; i < POINTS; i++) { int c = argb[i]; raw[i * 4] = (byte) (c >>> 24); raw[i * 4 + 1] = (byte) (c >> 16); raw[i * 4 + 2] = (byte) (c >> 8); raw[i * 4 + 3] = (byte) c; }
        Deflater d = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            d.setInput(raw); d.finish(); ByteArrayOutputStream o = new ByteArrayOutputStream(4096); o.write(slim ? 1 : 0); byte[] buf = new byte[4096];
            while (!d.finished()) { int n = d.deflate(buf); if (n == 0 && d.needsInput()) break; o.write(buf, 0, n); }
            return o.toByteArray();
        } finally { d.end(); }
    }
    /** The points, alpha first; nothing if this is not a packed skin. Never more than one sheet comes out, whatever is put in. */
    public static int[] unpack(byte[] p) {
        if (p == null || p.length < 8 || p.length > MOST || (p[0] & ~1) != 0) return null;
        Inflater f = new Inflater();
        try {
            f.setInput(p, 1, p.length - 1); byte[] raw = new byte[RAW + 1]; int n = 0;
            while (n < raw.length && !f.finished()) { int k = f.inflate(raw, n, raw.length - n); if (k == 0 && (f.needsInput() || f.needsDictionary())) break; n += k; }
            if (n != RAW || !f.finished()) return null;
            int[] a = new int[POINTS]; for (int i = 0; i < POINTS; i++) a[i] = (raw[i * 4] & 255) << 24 | (raw[i * 4 + 1] & 255) << 16 | (raw[i * 4 + 2] & 255) << 8 | raw[i * 4 + 3] & 255;
            return a;
        } catch (DataFormatException | RuntimeException e) { return null; } finally { f.end(); }
    }
    public static boolean slim(byte[] p) { return p != null && p.length > 0 && (p[0] & 1) != 0; }
    /** As the game does with every skin it takes: the first layer cannot be seen through, or a player could walk about unseen. The second layer keeps its holes. */
    public static void solid(int[] a) { block(a, 0, 0, 32, 16); block(a, 0, 16, 64, 32); block(a, 16, 48, 48, 64); }
    private static void block(int[] a, int x0, int y0, int x1, int y1) { for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) a[y * W + x] |= 0xFF000000; }
    /** A sheet with nothing on the body is no skin: the head, the trunk, an arm and a leg of the first layer must have something drawn on them. */
    public static boolean drawn(int[] a) { return seen(a, 8, 8, 16, 16) && seen(a, 20, 20, 28, 32) && seen(a, 44, 20, 47, 32) && seen(a, 4, 20, 8, 32); }
    private static boolean seen(int[] a, int x0, int y0, int x1, int y1) { for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) if (a[y * W + x] >>> 24 != 0) return true; return false; }

    // ------------------------------------------------------------------ the server
    private static final Map<ServerPlayer, Long> LAST = new WeakHashMap<>();
    /** Requests of the pocket computer. */
    public static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("k.")) return false;
        switch (op) {
            case "k.set" -> {
                if (!Conf.main.skins) { no(p, "Свои скины на этом сервере выключены", "Own skins are switched off on this server"); return true; }
                if (Boolean.TRUE.equals(p.getAttached(BARRED))) { no(p, "Свой скин тебе запретили", "You have been barred from a skin of your own"); return true; }
                long now = System.currentTimeMillis(); Long was = LAST.get(p); if (was != null && now - was < 3000) { no(p, "Подожди пару секунд и нажми ещё раз", "Wait a couple of seconds and press again"); return true; }
                LAST.put(p, now);
                byte[] d = t.getByteArray("d").orElse(null); int[] a = unpack(d);
                if (a == null || !drawn(a)) { no(p, "Это не скин: нужен лист 64 на 64", "This is no skin: a sheet of 64 by 64 is needed"); return true; }
                solid(a); p.setAttached(TYPE, pack(a, slim(d)));
            }
            case "k.off" -> { if (p.getAttached(TYPE) != null) { p.removeAttached(TYPE); OsServer.note(p, "Скин снят", "The skin is off"); } }
            default -> { }
        }
        return true;
    }
    /** Said to the window that asked, which shows it and stops waiting. */
    private static void no(ServerPlayer p, String ru, String en) { CompoundTag t = new CompoundTag(); t.putString("ru", ru); t.putString("en", en); OsServer.tell(p, "k.no", t); }

    /** The staff: takes a player's skin off, and with {@code bar} he cannot put another on until he is let again. */
    public static String staff(ServerPlayer p, String what) {
        switch (what) {
            case "clear" -> { boolean had = p.getAttached(TYPE) != null; p.removeAttached(TYPE); return had ? "скин снят: " + p.getScoreboardName() : "своего скина нет: " + p.getScoreboardName(); }
            case "bar" -> { p.removeAttached(TYPE); p.setAttached(BARRED, true); OsServer.note(p, "Свой скин тебе запретили", "You have been barred from a skin of your own"); return "скин снят и запрещён: " + p.getScoreboardName(); }
            case "free" -> { p.removeAttached(BARRED); OsServer.note(p, "Свой скин тебе снова разрешён", "You may have a skin of your own again"); return "свой скин снова разрешён: " + p.getScoreboardName(); }
            default -> { return "clear, bar или free"; }
        }
    }
    /** At the door: a server that has switched own skins off shows none. */
    public static void joined(ServerPlayer p) { if (!Conf.main.skins && p.getAttached(TYPE) != null) p.removeAttached(TYPE); }

    private OwnSkin() { }
}
