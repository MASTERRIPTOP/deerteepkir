package com.monolith.f35b.show;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.war.War;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Map;

/**
 * Coloured smoke behind a machine in the air, and its lamps. What the pilot has chosen is one word and one number on the machine that every eye is told;
 * the smoke itself is drawn by every player's own game, so a loop of it over a field costs the server nothing.
 */
public final class Smoke {
    private Smoke() { }
    /** "" or nothing: no smoke. One colour in hexadecimal: a thick thread behind the tail. Three with strokes between: the left wing, the tail, the right wing. "rainbow": three that change on the way. Behind it "~" and ticks: how long the thread stands in the sky. */
    public static final AttachmentType<String> SMOKE = AttachmentRegistry.create(MonolithF35B.id("smoke"), b -> b.syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all()));
    /** The lamps: by themselves near the ground and in a show, always, never. */
    public static final AttachmentType<Integer> LAMPS = AttachmentRegistry.create(MonolithF35B.id("lamps"), b -> b.persistent(Codec.INT).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));
    public static final int AUTO = 0, ALWAYS = 1, NEVER = 2;

    public record Paint(String id, String ru, String en, String word) { }
    public static final List<Paint> ALL = List.of(
            new Paint("white", "Белый", "White", "F4F6F8"), new Paint("red", "Красный", "Red", "F02A22"), new Paint("blue", "Синий", "Blue", "2A6BFF"), new Paint("yellow", "Жёлтый", "Yellow", "FFD21E"),
            new Paint("green", "Зелёный", "Green", "2FD24C"), new Paint("orange", "Оранжевый", "Orange", "FF7F1A"), new Paint("violet", "Лиловый", "Violet", "9A3CFF"), new Paint("pink", "Розовый", "Pink", "FF6FB4"),
            new Paint("black", "Чёрный", "Black", "1C1C20"), new Paint("mono", "МОНОЛИТ", "MONOLITH", "F02A22/1C1C20/F02A22"), new Paint("land", "Моя страна", "My country", ""), new Paint("rainbow", "Радуга", "Rainbow", "rainbow"));
    /** The colours of a flag, from the left wing to the right one. */
    private static final Map<String, String> FLAG = Map.ofEntries(Map.entry("ru", "F4F6F8/2A6BFF/F02A22"), Map.entry("ua", "2A8BFF/2A8BFF/FFD21E"), Map.entry("us", "F02A22/F4F6F8/2A6BFF"), Map.entry("de", "1C1C20/F02A22/FFC21E"), Map.entry("gb", "2A6BFF/F4F6F8/F02A22"), Map.entry("fr", "2A6BFF/F4F6F8/F02A22"),
            Map.entry("cn", "F02A22/FFD21E/F02A22"), Map.entry("il", "3A8BFF/F4F6F8/3A8BFF"), Map.entry("by", "F02A22/F02A22/2FD24C"), Map.entry("kz", "20B4E0/FFD21E/20B4E0"), Map.entry("pl", "F4F6F8/F4F6F8/F02A22"), Map.entry("it", "2FD24C/F4F6F8/F02A22"), Map.entry("jp", "F4F6F8/F02A22/F4F6F8"),
            Map.entry("tr", "F02A22/F4F6F8/F02A22"), Map.entry("in", "FF9A2E/F4F6F8/2FB24C"), Map.entry("mono", "F02A22/1C1C20/F02A22"));

    public static String of(Entity e) { return e.getAttachedOrElse(SMOKE, ""); }
    public static int lamps(Entity e) { return e.getAttachedOrElse(LAMPS, AUTO); }
    /** What may draw smoke: whatever flies with a man in it. */
    public static boolean fit(Entity e) { return e instanceof AircraftEntity || e instanceof HeliEntity; }
    /** The colours a man's country has in the air: those of its flag, or, with a flag of its own drawing, its colour with white. */
    public static String land(ServerPlayer p) { String[] f = War.colours(p); if (f == null) return "F4F6F8/2A6BFF/F02A22"; String s = FLAG.get(f[0]); return s != null ? s : f[1] + "/F4F6F8/" + f[1]; }
    /** What the pocket computer or the key asks for: the smoke in the colours of this number, none at all, or the lamps. */
    public static void ask(ServerPlayer p, String what, int n) {
        Entity e = p.getVehicle(); if (e == null || !fit(e) || e.getControllingPassenger() != p) { OsServer.note(p, "Дым и огни включает пилот, сидя в самолёте или вертолёте", "Smoke and lamps are switched by the pilot, in his seat"); return; }
        if (what.equals("lamps")) { e.setAttached(LAMPS, Math.max(0, Math.min(2, n))); return; }
        if (n < 0 || n >= ALL.size()) { e.removeAttached(SMOKE); return; } Paint q = ALL.get(n); e.setAttached(SMOKE, q.id.equals("land") ? land(p) : q.word);
    }
    static void init() { }
}
