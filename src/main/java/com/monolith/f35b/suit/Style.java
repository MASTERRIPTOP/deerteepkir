package com.monolith.f35b.suit;

import com.mojang.serialization.Codec;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.war.Conf;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;

import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The cherry on everybody's cake: hats, glasses, guitars, a companion over the shoulder, a trail behind. Looks and nothing else; chosen in the pocket computer, seen by all. */
public final class Style {
    public static final List<String> SLOTS = List.of("hat", "face", "neck", "chest", "cloak", "back", "arm", "belt", "pal", "trail");
    /** Sixteen colours for whatever can be dyed. */
    public static final int[] DYE = {0xE8E8E4, 0x9AA0A2, 0x3A3E42, 0x1C1E21, 0xC8342C, 0xE88A2E, 0xF0C94A, 0x9AC83E, 0x3E8E46, 0x6B7048, 0x3FB5C4, 0x4C9DF0, 0x2F55B0, 0x8A4FC8, 0xE87FB0, 0x96683E};
    /**
     * @param price in credits; 0 with no level and no status: everybody's  @param level opens by itself at this level  @param tier status of a supporter from which it is open; money does not buy it
     * @param dye   the colour it has at first, -1: cannot be dyed
     */
    public record Piece(String id, String slot, String ru, String en, int price, int level, String tier, int dye) { public boolean free() { return price == 0 && level == 0 && tier.isEmpty(); } }
    public static final Map<String, Piece> ALL = new LinkedHashMap<>();
    private static void add(String slot, String id, String ru, String en, int price, int dye) { ALL.put(id, new Piece(id, slot, ru, en, price, 0, "", dye)); }
    private static void rank(String slot, String id, String ru, String en, int level, int dye) { ALL.put(id, new Piece(id, slot, ru, en, 0, level, "", dye)); }
    private static void gift(String slot, String id, String ru, String en, String tier, int dye) { ALL.put(id, new Piece(id, slot, ru, en, 0, 0, tier, dye)); }
    static {
        add("hat", "cap", "Кепка", "Cap", 0, 4); add("hat", "peaked", "Фуражка", "Peaked cap", 0, 3); add("hat", "beret", "Берет", "Beret", 0, 12); add("hat", "ushanka", "Ушанка", "Ushanka", 0, 15); add("hat", "boonie", "Панама", "Boonie hat", 0, 9); add("hat", "bandana", "Бандана", "Bandana", 0, 4); add("hat", "santa", "Новогодний колпак", "Santa hat", 600, 4);
        add("hat", "headset", "Гарнитура", "Headset", 400, 9); add("hat", "phones", "Большие наушники", "Headphones", 900, 10); add("hat", "hardhat", "Каска строителя", "Hard hat", 300, 6); add("hat", "cowboy", "Ковбойская шляпа", "Cowboy hat", 1200, 15); add("hat", "tophat", "Цилиндр", "Top hat", 1500, 4); add("hat", "propeller", "Кепка с винтом", "Propeller cap", 1800, 6); add("hat", "ears", "Кошачьи уши", "Cat ears", 1500, 3); add("hat", "horns", "Рога", "Horns", 2500, 4); add("hat", "mohawk", "Ирокез", "Mohawk", 900, 8); gift("hat", "halo", "Нимб", "Halo", "guard", 6); gift("hat", "crown", "Корона", "Crown", "legend", -1);
        add("face", "aviator", "Авиаторы", "Aviators", 0, -1); add("face", "balaclava", "Балаклава", "Balaclava", 0, 3); add("face", "shemagh", "Шемаг", "Shemagh", 0, 15); add("face", "ski", "Горная маска", "Goggles", 500, 5); add("face", "patch", "Повязка на глаз", "Eye patch", 300, -1); add("face", "beard", "Борода", "Beard", 400, 15); add("face", "moustache", "Усы", "Moustache", 300, 2); add("face", "cigar", "Сигара", "Cigar", 700, -1); add("face", "clown", "Нос клоуна", "Clown nose", 600, -1); add("face", "gp5", "Противогаз", "Gas mask", 1200, 9); rank("face", "skull", "Маска-череп", "Skull mask", 6, 0); gift("face", "visor", "Кибервизор", "Cyber visor", "veteran", 4);
        add("neck", "tags", "Жетоны", "Dog tags", 0, -1); add("neck", "scarf", "Шарф", "Scarf", 0, 4); add("neck", "tie", "Галстук", "Tie", 400, 4); add("neck", "bowtie", "Бабочка", "Bow tie", 500, 13); add("neck", "chain", "Золотая цепь", "Gold chain", 3000, -1);
        add("chest", "handset", "Рация", "Radio set", 0, -1); add("chest", "gopro", "Камера", "Action camera", 600, -1); rank("chest", "medals", "Медали", "Medals", 4, -1); rank("chest", "star", "Золотая звезда", "Gold star", 8, -1); gift("chest", "reactor", "Реактор", "Reactor", "veteran", 10);
        add("back", "shovel", "Лопата", "Shovel", 0, -1); add("back", "flagpole", "Свой флаг", "Own flag", 500, -1); add("back", "guitar", "Гитара", "Guitar", 1500, 5); add("back", "teddy", "Мишка", "Teddy bear", 1800, 15); add("back", "antenna", "Радиостанция", "Field radio", 900, -1); add("back", "turtle", "Панцирь", "Turtle shell", 1600, 8); add("back", "katana", "Катана", "Katana", 3500, 4); add("back", "windup", "Заводной ключ", "Wind-up key", 2500, -1); rank("back", "jetpack", "Ранец-ракета", "Rocket pack", 7, 0); gift("back", "wings", "Стальные крылья", "Steel wings", "legend", 10);
        add("cloak", "poncho", "Плащ-палатка", "Shelter cape", 0, 9); add("cloak", "cape", "Дорожный плащ", "Travelling cloak", 0, 15); add("cloak", "ragged", "Рваный плащ", "Ragged cloak", 900, 1); add("cloak", "winter", "Зимний плащ", "Winter cloak", 1500, 0); add("cloak", "officer", "Офицерская накидка", "Officer's cape", 1800, 12);
        add("cloak", "leshy", "Маскировка «Леший»", "Bush cloak", 2000, 9); add("cloak", "banner", "Плащ с флагом", "Flag cloak", 2200, 0); add("cloak", "knight", "Рыцарский плащ", "Knight's cloak", 2600, 12); add("cloak", "night", "Ночной плащ", "Night cloak", 3000, 3); add("cloak", "royal", "Королевская мантия", "Royal mantle", 12000, 4); rank("cloak", "monocloak", "Плащ МОНОЛИТА", "MONOLITH cloak", 10, 3);
        add("arm", "watch", "Часы", "Watch", 0, 7); add("arm", "gloves", "Перчатки", "Gloves", 0, 3); add("arm", "wristpda", "КПК на руке", "Wrist computer", 1000, -1); add("arm", "bracelet", "Браслет", "Bracelet", 2000, 10);
        add("belt", "flask", "Фляга", "Flask", 0, -1); add("belt", "holster", "Кобура", "Holster", 300, -1); add("belt", "cassette", "Плеер", "Cassette player", 700, 6); add("belt", "lantern", "Фонарь", "Lantern", 800, -1);
        add("pal", "minidrone", "Дрон-малыш", "Little drone", 4000, 5); add("pal", "crow", "Ворон", "Crow", 3500, -1); add("pal", "kitten", "Котёнок", "Kitten", 5000, 5); rank("pal", "orb", "Робот-шар", "Robot ball", 9, 4); gift("pal", "ufo", "Летающая тарелка", "Flying saucer", "guard", 7);
        add("trail", "snow", "Снежинки", "Snowflakes", 0, -1); add("trail", "leaves", "Листья", "Leaves", 800, -1); add("trail", "notes", "Ноты", "Notes", 1200, -1); add("trail", "sparks", "Искры", "Sparks", 2000, -1); add("trail", "ember", "Угли", "Embers", 2500, -1); gift("trail", "hearts", "Сердечки", "Hearts", "volunteer", -1);
    }
    /** What everybody wears: slot by slot "id.colour", with commas. */
    public static final AttachmentType<String> TYPE = AttachmentRegistry.create(MonolithF35B.id("style"), b -> b.persistent(Codec.STRING).copyOnDeath().syncWith(ByteBufCodecs.stringUtf8(256), AttachmentSyncPredicate.all()));
    /** What he has bought, with commas; his own business. */
    public static final AttachmentType<String> OWNED = AttachmentRegistry.create(MonolithF35B.id("style_owned"), b -> b.persistent(Codec.STRING).copyOnDeath().syncWith(ByteBufCodecs.stringUtf8(1024), AttachmentSyncPredicate.targetOnly()));
    static void init() { }

    public record Worn(Piece piece, int colour) { }
    private static final Map<String, Map<String, Worn>> READ = new ConcurrentHashMap<>();
    /** By slot. */
    public static Map<String, Worn> read(String s) {
        if (s == null || s.isEmpty()) return Map.of(); if (READ.size() > 500) READ.clear();
        return READ.computeIfAbsent(s, k -> { Map<String, Worn> m = new LinkedHashMap<>(); for (String q : k.split(",")) { int i = q.lastIndexOf('.'); Piece p = ALL.get(i < 0 ? q : q.substring(0, i)); if (p == null) continue; int c; try { c = i < 0 ? 0 : Integer.parseInt(q.substring(i + 1)); } catch (NumberFormatException e) { c = 0; } m.put(p.slot, new Worn(p, Math.floorMod(c, DYE.length))); } return m; });
    }
    public static String write(Map<String, Worn> m) { StringBuilder b = new StringBuilder(); for (String s : SLOTS) { Worn w = m.get(s); if (w != null) b.append(b.isEmpty() ? "" : ",").append(w.piece.id).append('.').append(w.colour); } return b.toString(); }

    /** The hat of the season costs nothing from the middle of December to the middle of January. */
    public static boolean season(Piece p) { LocalDate d = LocalDate.now(); return p.id.equals("santa") && (d.getMonth() == Month.DECEMBER && d.getDayOfMonth() >= 15 || d.getMonth() == Month.JANUARY && d.getDayOfMonth() <= 15); }
    private static final List<String> TIERS = List.of("volunteer", "veteran", "guard", "legend");
    /** @param level of experience @param tier status, "" none @param all creative mode, the administrator */
    public static boolean open(Piece p, String owned, int level, String tier, boolean all) { return all || p.free() || season(p) || p.level > 0 && level >= p.level || !p.tier.isEmpty() && TIERS.indexOf(tier) >= TIERS.indexOf(p.tier) || p.price > 0 && owned != null && ("," + owned + ",").contains("," + p.id + ","); }
    private static boolean open(ServerPlayer p, Piece q) { return open(q, p.getAttached(OWNED), War.level(p), War.tier(p), p.hasInfiniteMaterials() || Staff.commander(p)); }

    /** Requests of the pocket computer. */
    public static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("s.")) return false;
        switch (op) {
            case "s.wear" -> { Map<String, Worn> m = new LinkedHashMap<>(); String want = t.getStringOr("s", ""); if (want.length() > 256) return true; read(want).forEach((k, w) -> { if (open(p, w.piece)) m.put(k, w); }); String s = write(m); if (s.isEmpty()) p.removeAttached(TYPE); else p.setAttached(TYPE, s); }
            case "s.buy" -> {
                Piece q = ALL.get(t.getStringOr("id", "")); if (q == null || q.price <= 0 || open(p, q)) return true;
                if (!War.pay(p, q.price)) { OsServer.note(p, "Не хватает денег: нужно " + q.price + " кр", "Not enough money: " + q.price + " cr"); return true; }
                String o = p.getAttachedOrElse(OWNED, ""); p.setAttached(OWNED, o.isEmpty() ? q.id : o + "," + q.id); OsServer.note(p, "Куплено: " + q.ru, "Bought: " + q.en);
            }
            case "s.name" -> War.callsign(p, t.getStringOr("n", ""));
            default -> { return true; }
        }
        return true;
    }
    private Style() { }
}
