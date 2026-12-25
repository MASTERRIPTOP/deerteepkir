package com.monolith.f35b.os;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Pictures of the players for walls and doors. They come in pieces, are looked at once and stay with the world under the name of their contents. */
public final class Art {
    public static final int MOST = 400_000, EACH = 250;
    private static final class Coming { String hash; byte[] data; int got; }
    private static final Map<UUID, Coming> COMING = new HashMap<>();
    static final Map<UUID, Integer> SENT = new HashMap<>();

    /** Of the picture list of a block: up to eight, each from the jar or from here. */
    static boolean sane(String pics) { if (pics.isEmpty()) return true; String[] w = pics.split(","); if (w.length > 8) return false; for (String h : w) if (!h.matches("res:art/[a-z0-9_]{1,30}\\.png|[0-9a-f]{40}")) return false; return true; }

    static void hear(ServerPlayer p, CompoundTag t, Path dir) throws IOException {
        String h = t.getStringOr("h", ""); int all = t.getIntOr("all", 0), at = t.getIntOr("o", 0); byte[] d = t.getByteArray("d").orElse(new byte[0]);
        if (!h.matches("[0-9a-f]{40}") || all < 60 || all > MOST) return;
        if (Files.exists(dir.resolve(h))) { answer(p, h, all, true); return; }
        if (SENT.getOrDefault(p.getUUID(), 0) >= EACH && !com.monolith.f35b.suit.Staff.commander(p)) { OsServer.note(p, "Ты загрузил уже " + EACH + " картинок, больше нельзя", "You have sent " + EACH + " pictures, that is all"); return; }
        Coming c = COMING.get(p.getUUID()); if (c == null || !c.hash.equals(h) || at == 0) { c = new Coming(); c.hash = h; c.data = new byte[all]; COMING.put(p.getUUID(), c); }
        if (at != c.got || c.data.length != all || at + d.length > all) return;
        System.arraycopy(d, 0, c.data, at, d.length); c.got += d.length;
        if (c.got < all) { answer(p, h, c.got, false); return; }
        COMING.remove(p.getUUID()); byte[] b = c.data; boolean jpg = b[0] == -1 && (b[1] & 255) == 0xD8, png = (b[0] & 255) == 0x89 && b[1] == 'P';
        if (!Media.hash(b).equals(h) || !jpg && !png) { OsServer.note(p, "Картинка не подошла", "The picture will not do"); return; }
        Files.createDirectories(dir); Files.write(dir.resolve(h), b); SENT.merge(p.getUUID(), 1, Integer::sum); OsServer.touch(); answer(p, h, all, true);
    }
    private static void answer(ServerPlayer p, String h, int got, boolean done) { CompoundTag t = new CompoundTag(); t.putString("h", h); t.putInt("o", got); t.putBoolean("ok", done); OsServer.tell(p, "art", t); }
    static void clear() { COMING.clear(); SENT.clear(); }
    private Art() { }
}
