package com.monolith.world;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** What the owner of the server sets: config/monolith_world.json. A missing file is written with the usual values. */
public final class Conf {
    /** Going over the edge of the world brings one back on the other side. */
    public boolean wrap = true;
    /** Blocks past the edge before one is carried over; land past the edge looks the same as on the other side. */
    public int wrap_margin = 24;
    /** In the peaceful towns nobody is hurt, nothing is blown up, only the staff builds. */
    public boolean peace = true;
    /** Garrisons, machines, chests and helpers appear when somebody first comes near a place. */
    public boolean populate = true, garrisons = true, vehicles = true, helpers = true;
    /** 0.5: half as many soldiers in every garrison. */
    public double soldiers = 1.0;
    /** The base raises the alarm and shuts its land gates when strangers are inside. */
    public boolean alarm = true;
    /** What those who open the vault of the Citadel get, shared by the keys each has put in, and how often it pays, in hours. */
    public long vault_reward = 100000; public double vault_hours = 24;
    /** The Citadel does not give in: while strangers are inside and its men are alive, so many times a fresh squad comes at them, one every so many seconds. 0: never. */
    public int citadel_waves = 6, citadel_wave_seconds = 100;
    /** Every so many hours the map is as rich as at first, by the clock: 0, 3, 6 and so on. Chests and crates are full, garrisons stand where nobody else holds the place. 0: never. */
    public double refill_hours = 3;
    /** Minutes before it that everybody is told (0: nobody); and ore in the mines, oil rock under the derricks and what is sown come again too. */
    public int refill_warn_minutes = 5; public boolean refill_ores = true, refill_garrisons = true;
    /** Machines that have been driven away from their bases stand there again after so many hours. 0: never. */
    public double refill_vehicle_hours = 24;
    /** The men of the Citadel: easy, normal, hard or hardcore. Empty: as the window «НПС» of the pocket computer has it for the whole Monolith. And whether the Warden waits in the black tower. */
    public String citadel_level = ""; public boolean citadel_warden = true;
    /** A company with a flag marches round each of the great bases. */
    public boolean companies = true;
    /** Minutes between two free journeys from one peaceful town to another. */
    public int travel_minutes = 20;
    /** Minutes between two hand-outs of bandages by the medic of a peaceful town; he heals every time. */
    public int medic_minutes = 30;
    /** Things a newcomer may take once in a peaceful town: "item count". */
    private static final List<String> KIT_BEFORE = List.of("minecraft:bread 16", "minecraft:iron_pickaxe 1", "minecraft:iron_axe 1", "minecraft:iron_shovel 1", "minecraft:torch 32", "minecraft:white_bed 1", "monolith_f35b:pda 1", "monolith_f35b:bandage 4");
    /** What a newcomer is given: the thing and how many, and for a gun a third number, the rounds in it. */
    public List<String> kit = kit();
    private static List<String> kit() { List<String> l = new ArrayList<>(KIT_BEFORE); l.add("monolith_f35b:pm 1 12"); l.add("monolith_f35b:ammo_9x18 36"); return l; }
    /** Tell the war map of the MONOLITH mod what every region really is: oil where the oil fields are, cities where the cities are. */
    public boolean map_kinds = true;
    /** New players appear in the neutral town, not at 0 0. */
    public boolean set_spawn = true;
    /** Which capitals are peaceful, by their short names (hub ru us ua de gb fr cn il). An empty list: all nine. Set before the world is first made: the green posts of a peaceful town are built with it. */
    public List<String> peace_towns = new ArrayList<>(List.of("hub", "il"));
    /** Which oil fields have oil under them, by their names for commands (oil1 ... oil11). The rest stand dry: towers and rust. An empty list: all of them. Set before the world is first made. */
    public List<String> oil_fields = new ArrayList<>(com.monolith.world.core.sites.OilField.FOUR);
    /** Oil rock strewn about the wild land by the MONOLITH mod stays (true) or is turned to stone (false), so that pumps are rich only on the fields. */
    public boolean wild_oil = false;
    /** The bunker: minutes from one opening to the next (0: never), how long it stays open, how long before it everybody is told, and how soon after the server first starts. */
    public int bunker_minutes = 180, bunker_open_minutes = 30, bunker_warn_minutes = 10, bunker_first_minutes = 20;
    /** While the bunker is open nobody takes the place of its fallen (false). And how hard its men fight: easy, normal, hard, hardcore; empty: as the raiders do, by the window «НПС» of the pocket computer. */
    public boolean bunker_reinforce = false; public String bunker_level = "";
    /** Only those who have a key of the Monolith, those who have put one into the locks, and their countrymen and allies are let into the Citadel; the staff always. */
    public boolean citadel_by_key = true;
    /** Traders with their stands in the peaceful towns: arms, outfit, machines, and a man who asks nothing. They come with the MONOLITH mod from its 9.18. */
    public boolean traders = true;
    /** A load from the sky: minutes between two (0: never) and how long one lies before it is taken away. */
    public int drop_minutes = 40, drop_live_minutes = 20;
    /** The load falls anywhere in the world (true) or a few hundred blocks from somebody (false). Far from everybody it lies longer, so that one can get to it. */
    public boolean drop_anywhere = true;
    /** The season: days until the bunker gives the next of the four keys, and how many keys the vault of the Citadel asks for (0: it opens to anybody, as before). */
    public double key_days = 7; public int vault_keys = 4;
    /** Everybody is told when a key comes into somebody's hands (true), or nobody knows who holds the keys (false). */
    public boolean key_news = true;
    /** The roads are kept clear of what the game plants on them, and a world begun under an older map is brought up to the plan of this one, chunk by chunk as it is loaded. */
    public boolean tidy_roads = true;

    /**
     * The places whose walls are part of the game: nothing is dug, built or blown up there but by the staff, whatever does it, and nobody is teleported in. By kind (citadel, bunker, catacombs,
     * airbase, garrison, outpost, silo and so on) or by name (the ids of /mw places all). ward_no_escape: nobody leaves the Citadel, a bunker or the catacombs by a command either.
     */
    public boolean ward = true, ward_no_escape = true;
    private static final List<String> WARD_BEFORE = List.of("citadel", "bunker", "catacombs"), WARD = List.of("citadel", "bunker", "catacombs", "airbase", "garrison", "silo", "radar", "battery", "sam", "depot", "outpost");
    public List<String> ward_places = new ArrayList<>(WARD);
    /**
     * The turn of the year, from the 20th of December to the 14th of January: the first square is dressed, everybody gets a present once, and at midnight by the clock of new_year_zone there are
     * fireworks (so many minutes) and an aircraft with chests (so many for every player on the square, 0: none). The present: money of the MONOLITH mod and things, "item count".
     */
    public boolean new_year = true; public String new_year_zone = "Europe/Moscow"; public int new_year_minutes = 8, new_year_crates = 3; public long new_year_money = 2027;
    public List<String> new_year_gifts = new ArrayList<>(List.of("minecraft:firework_rocket 24", "minecraft:cake 1", "minecraft:cookie 12", "minecraft:golden_apple 2", "monolith_f35b:hot_tea 2", "monolith_f35b:ration 3", "monolith_f35b:chip_1 2", "monolith_f35b:grenade_smoke 3"));
    /** Which version of the map has last gone over this file. */
    public int edition;
    private static final int EDITION = 6;

    private static final String BEFORE = "monolith_world.before-1.6.0.json";
    public static Conf now = new Conf();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("monolith_world.json"); }
    /**
     * A file of an older map gets the new settings written into it, so that the owner can see them. Since 1.4.0 the reward for the vault is higher and a pistol goes into the kit of a
     * newcomer, since 1.5.0 the map is made fresh every three hours and not once a day; but whatever he has set himself stays. The file as it was lies beside it.
     */
    private static boolean renew(Path f, Conf c) throws java.io.IOException {
        if (c.edition >= EDITION) return false; Files.copy(f, f.resolveSibling(BEFORE), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        if (c.edition < 2) { if (c.vault_reward == 15000) c.vault_reward = 100000; if (c.kit.equals(KIT_BEFORE)) c.kit = kit(); } if (c.edition < 3 && c.refill_hours == 24) c.refill_hours = 3; if (c.edition < 4 && WARD_BEFORE.equals(c.ward_places)) c.ward_places = new ArrayList<>(WARD); c.edition = EDITION; Files.writeString(f, GSON.toJson(c), StandardCharsets.UTF_8); return true;
    }
    /** Writes the settings as they are now: a command has changed one. */
    static void write() { try { Files.writeString(file(), GSON.toJson(now), StandardCharsets.UTF_8); } catch (Exception e) { System.err.println("[monolith_world] " + file() + ": " + e); } }
    public static String load() {
        try {
            Path f = file();
            if (Files.isRegularFile(f)) { Conf c = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), Conf.class); if (c != null) { if (c.kit == null) c.kit = new ArrayList<>(); if (c.peace_towns == null) c.peace_towns = new ArrayList<>(); if (c.oil_fields == null) c.oil_fields = new ArrayList<>(); if (c.ward_places == null) c.ward_places = new ArrayList<>(); if (c.new_year_gifts == null) c.new_year_gifts = new ArrayList<>(); if (c.new_year_zone == null) c.new_year_zone = "Europe/Moscow"; if (c.citadel_level == null) c.citadel_level = ""; c.wrap_margin = Math.max(4, Math.min(200, c.wrap_margin)); now = c; return renew(f, c) ? "настройки прочитаны и дополнены новыми, прежние лежат рядом: " + BEFORE : "настройки прочитаны"; } }
            now = new Conf(); now.edition = EDITION; Files.createDirectories(f.getParent()); Files.writeString(f, GSON.toJson(now), StandardCharsets.UTF_8); return "настройки записаны: " + f;
        } catch (Exception e) { now = new Conf(); return "ошибка в monolith_world.json, взяты обычные значения: " + e; }
    }
}
