package com.monolith.f35b.suit;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Armour of monolith-arsenal.com with its numbers, and the exclusive line. A suit covers everything from the neck to the boots, a helmet comes separately. "N" on the site is night vision, "T" is heat. */
public final class Gear {
    public static final Map<String, Gear> ALL = new LinkedHashMap<>();

    public final String key;
    public final EquipmentSlot slot;
    public final boolean helmet;
    /** Armour points as the site counts them. */
    public final int points;
    public boolean night, heat, flight, markers, strong, sealed, chute;
    /** Seconds of invisibility, 0 none, -1 for as long as you like. */
    public int cloak;
    /** Hearts come back: 0 no, 1, 2. */
    public int regen;
    /** Shares: faster on foot, less from blasts. Metres round the wearer in which hostile drones lose their electronics. */
    public float speed, blast, jam;
    /** Rounds of the active protection that knocks missiles, grenades and arrows out of the air. */
    public int shield;
    /** An electromagnetic pulse for machines, a shock wave for people. */
    public boolean pulse, wave;
    /** Seconds until the automatic medic is ready again after it has saved its wearer; 0 = there is none. */
    public int medic;
    /** 0 made by hand, 1 army, 2 elite, 3 secret, 4 exclusive. */
    public final int rank;
    public final int color;
    /** A vest or helmet of an army of the world: worn over one's own skin. */
    public String nation;
    public Item item;

    private Gear(String key, EquipmentSlot slot, int points, int rank, int color) { this.key = key; this.slot = slot; this.helmet = slot == EquipmentSlot.HEAD; this.points = points; this.rank = rank; this.color = color; ALL.put(id(), this); }
    public String id() { return "suit_" + (helmet ? "h_" : slot == EquipmentSlot.LEGS ? "l_" : slot == EquipmentSlot.FEET ? "b_" : "") + key; }

    private static Gear suit(String k, int p, int rank, int color) { return new Gear(k, EquipmentSlot.CHEST, p, rank, color); }
    private static Gear helm(String k, int p, int rank, int color) { return new Gear(k, EquipmentSlot.HEAD, p, rank, color); }
    private Gear of(String n) { nation = n; return this; }
    public boolean vest() { return nation != null && slot == EquipmentSlot.CHEST; }
    private Gear n() { night = true; return this; }
    private Gear nt() { night = heat = true; return this; }
    private Gear cloak(int s) { cloak = s; return this; }
    private Gear regen(int r) { regen = r; return this; }
    private Gear speed(double v) { speed = (float) v; return this; }
    private Gear blast(double v) { blast = (float) v; return this; }
    private Gear jam(double v) { jam = (float) v; return this; }
    private Gear fly() { flight = true; return this; }
    private Gear marks() { markers = true; return this; }
    private Gear strong() { strong = true; return this; }
    private Gear sealed() { sealed = true; return this; }
    private Gear chute() { chute = true; return this; }
    private Gear shield(int n) { shield = n; return this; }
    private Gear pulse() { pulse = true; return this; }
    private Gear wave() { wave = true; return this; }
    private Gear medic(int s) { medic = s; return this; }

    public static final Gear
            CLOTH = suit("cloth", 8, 0, 0xC9B27C), LEATHER = suit("leather", 12, 0, 0xC98A4E), IRON = suit("iron", 18, 0, 0xC8CCD0), STEEL = suit("steel", 24, 0, 0x9AA8B0).speed(.05),
            TANKER = suit("tanker", 32, 1, 0xB8A070).blast(.15), ASSAULT = suit("assault", 32, 1, 0x8AA86A).speed(.15), REB = suit("reb", 30, 1, 0x5CA89A).nt().jam(26).pulse(),
            RU = suit("ru", 32, 1, 0x8AA86A).of("ru").blast(.20), US = suit("us", 34, 1, 0xC8B070).of("us").blast(.15), UA = suit("ua", 30, 1, 0xB4AC8A).of("ua").speed(.05), DE = suit("de", 30, 1, 0x7E8A5C).of("de").blast(.15), GB = suit("gb", 32, 1, 0xB0A678).of("gb").blast(.20), FR = suit("fr", 30, 1, 0xB09A70).of("fr").speed(.05), CN = suit("cn", 28, 1, 0x98946A).of("cn").speed(.10), IL = suit("il", 31, 1, 0x8C8E60).of("il").blast(.10),
            DELTA1 = suit("delta1", 25, 1, 0xC8B070).n().speed(.05), DELTA2 = suit("delta2", 35, 1, 0xC8B070).blast(.10), OPS1 = suit("ops1", 30, 1, 0x7E98A6).n(),
            OPS3 = suit("ops3", 42, 2, 0x7FB46A).nt().cloak(15).shield(3), REAPER = suit("reaper", 40, 2, 0xC0503C).nt().regen(1).medic(240), GOST_GOLD = suit("gost_gold", 45, 2, 0xC9A05A).nt().cloak(10).blast(.25).shield(4),
            MONOLITH = suit("monolith", 50, 3, 0x6FB4D0).nt().cloak(-1).regen(2).fly().strong().blast(.30).shield(8).pulse().medic(120), GOST_BLACK = suit("gost_black", 50, 3, 0xB4BAC0).nt().cloak(30).fly().blast(.30).shield(6).medic(150),
            REDFOREST = suit("redforest", 40, 4, 0xB4875A).n().regen(1).speed(.10).marks().medic(180), POLYN = suit("polyn", 38, 4, 0x93A878).nt().cloak(45).speed(.20).medic(180), CHERENKOV = suit("cherenkov", 44, 4, 0x8FB4C4).nt().regen(1).sealed().blast(.20).pulse().medic(120),
            SARCOPHAGUS = suit("sarcophagus", 55, 4, 0xD09A3C).nt().blast(.60).strong().shield(10).wave().medic(120), OBELISK = suit("obelisk", 60, 4, 0xA58CD8).nt().cloak(-1).regen(2).fly().strong().sealed().blast(.45).marks().shield(14).pulse().wave().medic(60),
            ZONEARMOR = suit("zonearmor", 38, 2, 0xA3A6A1).nt().sealed().speed(.05).blast(.20), ZONEEXO = suit("zoneexo", 54, 4, 0xCFD1CB).nt().strong().sealed().speed(.10).blast(.40).shield(8).medic(120);
    public static final Gear
            H_KASKA = helm("kaska", 2, 0, 0x9AA878), H_STEEL = helm("steel", 4, 0, 0x9AA8B0), H_PILOT = helm("pilot", 3, 1, 0x90B0A8).chute(), H_TANKER = helm("tanker", 5, 1, 0xB8A070).n(), H_ASSAULT = helm("assault", 6, 1, 0x8AA86A).nt(),
            H_RU = helm("ru", 5, 1, 0x8AA86A).of("ru"), H_US = helm("us", 5, 1, 0xC8B070).of("us").n(), H_UA = helm("ua", 5, 1, 0xB4AC8A).of("ua"), H_DE = helm("de", 5, 1, 0x7E8A5C).of("de"), H_GB = helm("gb", 5, 1, 0xB0A678).of("gb"), H_FR = helm("fr", 5, 1, 0xB09A70).of("fr"), H_CN = helm("cn", 5, 1, 0x98946A).of("cn").n(), H_IL = helm("il", 5, 1, 0x8C8E60).of("il"),
            H_REB = helm("reb", 5, 1, 0x5CA89A).nt().jam(14), H_OPS3 = helm("ops3", 6, 2, 0x7FB46A).nt(), H_REAPER = helm("reaper", 8, 2, 0xC0503C).nt().marks(), H_GOST_GOLD = helm("gost_gold", 8, 2, 0xC9A05A).nt(),
            H_MONOLITH = helm("monolith", 10, 3, 0x6FB4D0).nt().cloak(-1).fly(), H_GOST_BLACK = helm("gost_black", 10, 3, 0xB4BAC0).cloak(30), H_REAPER_RIP = helm("reaper_rip", 12, 3, 0xC04030).nt().cloak(-1).fly().marks().regen(1),
            H_REDFOREST = helm("redforest", 8, 4, 0xB4875A).n().marks(), H_POLYN = helm("polyn", 7, 4, 0x93A878).nt(), H_CHERENKOV = helm("cherenkov", 9, 4, 0x8FB4C4).nt().sealed(), H_SARCOPHAGUS = helm("sarcophagus", 12, 4, 0xD09A3C).nt(),
            H_OBELISK = helm("obelisk", 14, 4, 0xA58CD8).nt().cloak(-1).fly().marks(),
            H_ZONEARMOR = helm("zonearmor", 7, 2, 0xA3A6A1).nt().sealed(), H_ZONEEXO = helm("zoneexo", 12, 4, 0xCFD1CB).nt().marks().sealed();

    /** Jacket, trousers, gloves and knee pads of the armies in the place of the leggings, and their boots. */
    public static final String[] NATIONS = {"ru", "us", "ua", "de", "gb", "fr", "cn", "il"};
    static {
        for (String n : NATIONS) {
            int c = ALL.get("suit_" + n).color;
            new Gear(n, EquipmentSlot.LEGS, 5, 1, c).of(n); new Gear(n, EquipmentSlot.FEET, 3, 1, c).of(n).speed(.04);
        }
    }

    public static Gear of(ItemStack s) { return s.getItem() instanceof GearItem i ? i.gear : null; }
    public static Gear suit(LivingEntity p) { return of(p.getItemBySlot(EquipmentSlot.CHEST)); }
    public static Gear helm(LivingEntity p) { return of(p.getItemBySlot(EquipmentSlot.HEAD)); }

    public static Gear uniform(LivingEntity p) { return of(p.getItemBySlot(EquipmentSlot.LEGS)); }
    public static Gear boots(LivingEntity p) { return of(p.getItemBySlot(EquipmentSlot.FEET)); }
    /** Helmet, vest, uniform and boots of one and the same army. */
    public static boolean full(LivingEntity p) { Gear a = suit(p), h = helm(p), u = uniform(p), b = boots(p); return a != null && h != null && u != null && b != null && a.nation != null && a.nation.equals(h.nation) && a.nation.equals(u.nation) && a.nation.equals(b.nation); }

    private interface Has { boolean has(Gear g); }
    private static boolean any(LivingEntity p, Has h) { Gear a = suit(p), b = helm(p); return a != null && h.has(a) || b != null && h.has(b); }
    public static int points(LivingEntity p) { int n = 0; for (Gear g : new Gear[]{suit(p), helm(p), uniform(p), boots(p)}) if (g != null) n += g.points; return n; }
    /** The game stops counting armour at thirty points; everything above that is a plain cut of the damage. Fifty points take away half, all of the Obelisk three quarters. */
    public static float through(LivingEntity p, boolean blast) {
        Gear a = suit(p); int n = points(p);
        return (n <= 10 ? 1 : Math.max(.24f, 1 - (n - 10) * .0125f)) * (blast && a != null ? 1 - a.blast : 1) * (full(p) ? .9f : 1);
    }
    public static boolean vision(LivingEntity p) { return any(p, g -> g.night); }
    public static boolean heat(LivingEntity p) { return any(p, g -> g.heat); }
    public static boolean flies(LivingEntity p) { return any(p, g -> g.flight); }
    public static boolean marks(LivingEntity p) { return any(p, g -> g.markers); }
    public static boolean sealed(LivingEntity p) { return any(p, g -> g.sealed); }
    public static boolean chute(LivingEntity p) { return any(p, g -> g.chute); }
    public static float jam(LivingEntity p) { Gear a = suit(p), h = helm(p); return (a == null ? 0 : a.jam) + (h == null ? 0 : h.jam); }
    /** Seconds of invisibility this one can switch on. */
    public static int cloak(LivingEntity p) { Gear a = suit(p), h = helm(p); int x = a == null ? 0 : a.cloak, y = h == null ? 0 : h.cloak; return x < 0 || y < 0 ? -1 : Math.max(x, y); }
}
