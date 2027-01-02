package com.monolith.f35b.war;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.os.Media;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** What the owner of the server sets, in the folder monolith beside the game: server.json, market.json, kits.json and donate.json. A missing one is written with the usual values; a broken one is left alone and the usual values are used. */
public final class Conf {
    public static final class Main {
        public boolean enabled = true, protect_land = true, name_tags = true, players_may_found = true, adjacent_only = true, war_always = false, auto_ranks = false, friendly_fire = true, market = true, market_needs_desk = false, contracts = true, web_export = true, translate = true, translate_game_chat = true, voice = true, callsigns = true, whitelist_by_name = true, skins = true, welcome = true, first_country_free = true, pda_to_newcomers = true,
                /** Guns and rails fire only what somebody has brought: false gives everybody rounds without end, as it was before 9.14. */
                finite_shells = true;
        public int center_x = 0, center_z = 0, map_radius = 8192, region_size = 512;
        public int claim_minutes = 3, capture_minutes = 15, capture_radius = 24, shield_minutes = 30, war_delay_minutes = 10;
        public int found_price = 3000, max_countries = 64, start_money = 1000, pay_minutes = 10;
        /** A country does not take in more than this share of all who fight for any, once there are so many of them; 0: no limit. */
        public int crowd_percent = 50, crowd_from = 10;
        /** Citizens elect their leader: how long they vote, how many days must pass before the next time, how many citizens it takes. */
        public boolean elections = true; public double election_hours = 24; public int election_days = 7, election_from = 3;
        /** Raiders who are badly hurt and alone give themselves up: whether, and how many of a hundred. */
        public boolean prisoners = true; public int surrender_percent = 60;
        /** The story in ten chapters; the cosmodrome with its satellites; the command case with its missiles: false, and there is none on this server. */
        public boolean story = true, space = true, command_case = true;
        /** How many times the window of a newcomer opens by itself for one who keeps putting it off, and how many standards come with a first country. */
        public int welcome_times = 3, first_standards = 1;
        /** Companies that march round the bases: how many men a player may send out from one base, and how many of all of them the server keeps on their feet at a time. */
        public int company_men = 16, companies_men = 160;
        /** Large camps of the raiders that nobody has set up by hand: how many men march round each, 0 and none do; and do their tanks go on patrol. */
        public int raiders_company = 10; public boolean raiders_ride = true;
        /** The warlord comes by himself: how many hours after the last time, 0 and only a command calls him; how many minutes before everybody is told; how long he waits for somebody. */
        public double warlord_hours = 3; public int warlord_warning_minutes = 5, warlord_stays_minutes = 40;
        /** The largest song or film a player may send in a message of the pocket computer, in megabytes; 0 and nobody sends any. */
        public int chat_file_mb = 18;
        /** Errands beside the story, which are open to everybody and never run out. */
        public boolean errands = true;
        /** Creepers tear holes into the land: false, and their blast hurts only the living. */
        public boolean creepers_break = false;
        /** Whoever comes back from the dead has his pocket computer with him, and the place where he fell is marked on its map. */
        public boolean keep_pda = true, death_mark = true;
        /** Songs and films of the common chat stay on the shelf of the server: how many gigabytes of them before the oldest go. */
        public int media_shelf_gb = 4;
        /** Screens and radios show what a link leads to: "all" may put one on, "staff" only, or "off". The largest file that is fetched for it in megabytes, the longest film in minutes, and how many gigabytes of them stay before the oldest go. */
        public String tv_links = "all"; public int tv_link_mb = 700, tv_link_minutes = 60, tv_links_gb = 3;
        /** The land closes by itself where weapons have torn it, so many minutes after the last shot; 0 and only the staff puts it back. What people have built comes back by itself only with heal_buildings. */
        public int heal_minutes = 10; public boolean heal_buildings = false;
        /** What everybody carries is written down every so many minutes, and when he comes, goes and dies, so that the staff can give it back; 0 and it is not. */
        public int keep_inventory_minutes = 5;
        /** Which version of the mod has last gone over this file. */
        public int edition;
        public double income = 1;
        public String war_from = "19:00", war_to = "23:00", time_zone = "Europe/Moscow";
        public List<Integer> war_days = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7));
    }
    public static final class Good { public String item = ""; public double price = 1; public int stock = 100; public Good() { } Good(String i, double p, int s) { item = i; price = p; stock = s; } }
    public static final class Kit {
        public String id = "", ru = "", en = "", icon = "", tier = ""; public int level = 1; public double hours = 24; public boolean once; public List<String> items = new ArrayList<>(); public Kit() { }
        Kit(String id, String ru, String en, String icon, int level, double hours, String... it) { this.id = id; this.ru = ru; this.en = en; this.icon = icon; this.level = level; this.hours = hours; items = new ArrayList<>(List.of(it)); }
    }
    public static final class Tier {
        public String id = "", ru = "", en = "", color = "#FFFFFF", star = "★", price = "", about_ru = "", about_en = ""; public List<String> perks = new ArrayList<>(), camos = new ArrayList<>(); public Tier() { }
        Tier(String id, String ru, String en, String color, String star, String about, String abouten, List<String> perks, List<String> camos) { this.id = id; this.ru = ru; this.en = en; this.color = color; this.star = star; about_ru = about; about_en = abouten; this.perks = new ArrayList<>(perks); this.camos = new ArrayList<>(camos); }
        public int rgb() { try { return 0xFF000000 | Integer.parseInt(color.replace("#", ""), 16); } catch (NumberFormatException e) { return 0xFFFFFFFF; } }
    }
    /** known_camos: what of the supporters' camouflages this file has been offered already; what the owner has struck out of a tier does not come back, what is new in the mod is added to the tiers that have it by default. */
    public static final class Donate { public String site = ""; public int goal_reward_hours = 3; public List<Tier> tiers = new ArrayList<>(); public List<String> known_camos; }
    private static final List<String> FIRST_CAMOS = List.of("carbon", "circuit", "neon", "royal", "inferno", "galaxy");
    /** What two statuses said of themselves before 9.10. A server that has kept these words gets the new ones along with the new camouflage; words the owner has written himself stay his. */
    private static final java.util.Map<String, String[]> SAID = java.util.Map.of(
            "veteran", new String[]{"То же и салют над базой, кибервизор, реактор на груди, камуфляжи «Карбон» и «Схема»", "The same, a salute over the base, a cyber visor, a reactor on the chest, Carbon and Circuit camouflage"},
            "guard", new String[]{"То же, вход с объявлением, нимб, летающая тарелка, камуфляжи «Неон» и «Королевский»", "The same, an announced arrival, a halo, a flying saucer, Neon and Royal camouflage"});

    /** Everything a tier can give. None of it helps in a fight. */
    public static final List<String> PERKS = List.of("tag", "color", "join", "salute", "accents", "slot");

    public static Main main = new Main();
    /** Ammunition that is traded: what most machines ask for. The rest one makes oneself or finds. */
    private static final List<String> SOLD = List.of("ap125", "he125", "ap120", "he120", "ap105", "he105", "he122", "he152", "he155", "ap30", "he30", "ap25", "he25", "b762", "b127", "b23", "b20", "b30air", "mine82", "mine120", "smoke_pot", "flares", "kornet", "tow", "s8", "hydra", "r122");
    public static List<Good> goods = goods();
    public static List<Kit> kits = kits();
    public static Donate donate = donate();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    /** Known: what of the usual list this file has been offered already; what the owner has struck out does not come back, what is new in the mod is added. */
    static final class Goods { List<Good> goods; List<String> known; int edition; } static final class Kits { List<Kit> kits; List<String> known; }
    private static final List<String> FIRST_KITS = List.of("recruit", "sapper", "driver", "builder", "oilman", "gunner", "tanker", "medic", "lynx", "officer", "gift"), NEW_GOODS = List.of("rubber", "tyre_road", "tyre_army", "repair_kit", "bandage", "splint", "medkit", "saline", "monolith_shard");

    static Path dir() { return Media.root(); }
    /** Reads all four again; the names of those that could not be read. */
    static List<String> load() {
        List<String> bad = new ArrayList<>();
        main = read("server.json", Main.class, () -> { Main n = new Main(); n.edition = EDITION; return n; }, bad); renew(main, bad); Goods g = read("market.json", Goods.class, () -> { Goods n = new Goods(); n.goods = goods(); return n; }, bad); goods = g.goods == null ? goods() : g.goods;
        Kits k = read("kits.json", Kits.class, () -> { Kits n = new Kits(); n.kits = kits(); return n; }, bad); kits = k.kits == null ? kits() : k.kits; grow(g, k, bad); donate = read("donate.json", Donate.class, Conf::donate, bad); if (donate.tiers == null) donate.tiers = new ArrayList<>(); grow(donate, bad);
        Main m = main; m.region_size = Math.max(64, m.region_size); m.map_radius = Math.max(m.region_size, m.map_radius); m.claim_minutes = Math.max(1, m.claim_minutes); m.capture_minutes = Math.max(1, m.capture_minutes); m.capture_radius = Math.max(6, Math.min(m.region_size / 2, m.capture_radius)); m.pay_minutes = Math.max(1, m.pay_minutes); if (m.war_days == null) m.war_days = new ArrayList<>(); if (donate.tiers == null) donate.tiers = new ArrayList<>();
        goods.removeIf(x -> x == null || x.item == null || x.price <= 0 || x.stock < 1); kits.removeIf(x -> x == null || x.id == null || x.id.isEmpty() || x.items == null); donate.tiers.removeIf(x -> x == null || x.id == null || x.id.isEmpty()); for (Tier t : donate.tiers) { if (t.perks == null) t.perks = new ArrayList<>(); if (t.camos == null) t.camos = new ArrayList<>(); }
        Npc.load(bad);
        Media.guide("/data/monolith_f35b/server_help.txt", "НАСТРОЙКА СЕРВЕРА.txt", "SERVER GUIDE.txt");
        return bad;
    }
    /** What has been turned in the game is written down. */
    static void keep() { write("server.json", main); }
    private static final int EDITION = 5;
    /** A file from before 9.12 has twenty-four countries at the most, too few now that everybody may found one: the usual number is raised, one the owner has set himself stays. What is new is written into the file, so that he can see it, and the file as it was lies beside it. */
    private static void renew(Main m, List<String> bad) {
        if (m.edition >= EDITION || bad.contains("server.json")) return;
        try { Files.copy(dir().resolve("server.json"), dir().resolve("server-before-9.18.json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { System.err.println("[monolith_f35b] server.json is not renewed, no copy of it could be made: " + e); return; }
        if (m.edition < 2 && m.max_countries == 24) m.max_countries = 64; if (m.edition < 5 && m.chat_file_mb == 24) m.chat_file_mb = 18;          // the bots of the messengers carry nothing above twenty megabytes
        m.edition = EDITION; write("server.json", m);
    }
    /** Goods and kits that came with a newer version than the files of this server. */
    private static void grow(Goods g, Kits k, List<String> bad) {
        List<String> had = g.known != null ? g.known : goods().stream().map(x -> x.item).filter(x -> !NEW_GOODS.contains(x) && !x.startsWith("round_")).toList(), now = goods().stream().map(x -> x.item).toList();
        for (Good d : goods()) if (!had.contains(d.item) && goods.stream().noneMatch(x -> x != null && d.item.equals(x.item))) goods.add(d);
        // oil came out of the ground by itself and was paid like steel: whoever has left the old prices alone gets the new ones, what the owner has set himself stays
        boolean old = g.edition < 2; if (old) { g.edition = 2; for (Good x : goods) if (x != null) { double was = switch (x.item) { case "can_oil" -> 60; case "can_diesel", "can_gasoline" -> 110; case "can_kerosene" -> 150; default -> 0; }; if (was > 0 && x.price == was) for (Good d : goods()) if (d.item.equals(x.item)) x.price = d.price; } }
        if ((old || !now.equals(g.known)) && !bad.contains("market.json")) { g.goods = goods; g.known = now; write("market.json", g); }
        had = k.known != null ? k.known : FIRST_KITS; now = kits().stream().map(x -> x.id).toList();
        List<String> all = had; for (Kit d : kits()) if (!all.contains(d.id) && kits.stream().noneMatch(x -> x != null && d.id.equals(x.id))) kits.add(d);
        if (!now.equals(k.known) && !bad.contains("kits.json")) { k.kits = kits; k.known = now; write("kits.json", k); }
    }
    /** Camouflages for supporters that came with a newer version than the file of this server: each goes to the tiers that have it in the mod, once. */
    private static void grow(Donate d, List<String> bad) {
        List<String> had = d.known_camos != null ? d.known_camos : FIRST_CAMOS, now = new ArrayList<>(); Donate usual = donate();
        for (Tier u : usual.tiers) for (String c : u.camos) {
            if (!now.contains(c)) now.add(c); if (had.contains(c)) continue;
            for (Tier t : d.tiers) if (t != null && u.id.equals(t.id)) { if (t.camos == null) t.camos = new ArrayList<>(); if (!t.camos.contains(c)) t.camos.add(c); String[] s = SAID.get(u.id); if (s != null && s[0].equals(t.about_ru)) t.about_ru = u.about_ru; if (s != null && s[1].equals(t.about_en)) t.about_en = u.about_en; }
        }
        if (!now.equals(d.known_camos) && !bad.contains("donate.json")) { d.known_camos = now; write("donate.json", d); }
    }
    private static void write(String name, Object t) { try { Files.createDirectories(dir()); Files.write(dir().resolve(name), GSON.toJson(t).getBytes(StandardCharsets.UTF_8)); } catch (IOException e) { System.err.println("[monolith_f35b] " + name + ": " + e); } }
    private static <T> T read(String name, Class<T> as, Supplier<T> usual, List<String> bad) {
        Path f = dir().resolve(name);
        try {
            if (Files.isRegularFile(f)) { T t = GSON.fromJson(Files.readString(f), as); if (t != null) return t; }
            T t = usual.get(); Files.createDirectories(dir()); Files.write(f, GSON.toJson(t).getBytes(StandardCharsets.UTF_8)); return t;
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] " + name + ": " + e); bad.add(name); return usual.get(); }
    }

    // ------------------------------------------------------------------ the usual values
    /** What goes into it and half as much again; what the market does not know has a price of its own here. */
    private static double worth(List<Good> l, com.monolith.f35b.ammo.Rounds.Round r) {
        double all = 0; for (var e : r.cost().entrySet()) { double p = switch (e.getKey()) { case "minecraft:gunpowder" -> 9; case "minecraft:tnt" -> 55; case "minecraft:slime_ball" -> 12; default -> 14; }; for (Good g : l) if (g.item.equals(e.getKey())) p = g.price; all += p * e.getValue(); } return Math.max(3, Math.round(all / r.made() * 1.5));
    }
    private static List<Good> goods() {
        List<Good> l = stuff(); for (String id : SOLD) { var r = com.monolith.f35b.ammo.Rounds.get(id); if (r != null) l.add(new Good("round_" + id, worth(l, r), 240)); } l.add(new Good("monolith_shard", 2500, 6)); return l;
    }
    private static List<Good> stuff() {
        return new ArrayList<>(List.of(new Good("minecraft:iron_ingot", 12, 2000), new Good("minecraft:coal", 4, 3000), new Good("minecraft:copper_ingot", 5, 2000), new Good("minecraft:gold_ingot", 40, 600), new Good("minecraft:redstone", 5, 2000), new Good("minecraft:diamond", 260, 120), new Good("minecraft:gunpowder", 14, 800), new Good("minecraft:bread", 6, 1500),
                new Good("aluminium_ingot", 22, 1200), new Good("titanium_ingot", 48, 700), new Good("tungsten_ingot", 60, 600), new Good("can_oil", 16, 400), new Good("can_diesel", 42, 400), new Good("can_gasoline", 42, 400), new Good("can_kerosene", 56, 300),
                new Good("part_steel", 48, 700), new Good("part_alloy", 115, 400), new Good("part_board", 84, 500), new Good("part_engine", 200, 160), new Good("part_gun", 230, 200), new Good("part_rocket", 125, 300),
                new Good("inj_heal", 90, 200), new Good("inj_adren", 90, 200), new Good("inj_guard", 220, 100), new Good("exo_cell", 95, 200),
                new Good("rubber", 9, 1500), new Good("tyre_road", 42, 400), new Good("tyre_army", 88, 200), new Good("repair_kit", 170, 150),
                new Good("bandage", 8, 1500), new Good("splint", 14, 600), new Good("medkit", 95, 250), new Good("saline", 40, 300)));
    }
    private static List<Kit> kits() {
        List<Kit> l = new ArrayList<>(List.of(
                new Kit("recruit", "Новобранец", "Recruit", "pda", 1, 24, "pda 1", "minecraft:bread 16", "minecraft:iron_pickaxe 1", "minecraft:iron_shovel 1", "minecraft:torch 32"),
                new Kit("sapper", "Сапёр", "Sapper", "sandbags", 2, 24, "sandbags 64", "wire_fence 16", "barbed_coil 16", "duckboard 32", "minecraft:iron_shovel 1"),
                new Kit("driver", "Водитель", "Driver", "can_diesel", 3, 24, "can_diesel 2", "can_gasoline 2", "part_steel 4"),
                new Kit("mechanic", "Автомеханик", "Mechanic", "wheel_wrench", 3, 48, "repair_kit 1", "tyre_kit 1", "wheel_wrench 1", "tyre_road 4", "car_glass 4", "extinguisher 1"),
                new Kit("builder", "Строитель", "Builder", "mil_concrete", 4, 24, "mil_concrete 64", "bunker_door 1", "bunker_lamp 4", "steel_floor 32"),
                new Kit("oilman", "Нефтяник", "Oilman", "oil_probe", 5, 72, "oil_probe 1", "can_empty 8", "part_steel 8", "part_engine 1"),
                new Kit("gunner", "Миномётчик", "Gunner", "mortar82", 6, 72, "mortar82 1", "sandbags 32"),
                new Kit("tanker", "Танкист", "Tanker", "t34", 8, 168, "t34 1", "can_diesel 4"),
                new Kit("doctor", "Санинструктор", "Field medic", "medkit", 2, 24, "bandage 8", "tourniquet 2", "splint 2", "medkit 1", "syringe_pain 2", "saline 1"),
                new Kit("loader", "Заряжающий", "Loader", "shell_press", 5, 72, "shell_press 1", "minecraft:copper_ingot 32", "minecraft:gunpowder 48", "tungsten_ingot 8", "round_smoke_pot 4"),
                new Kit("medic", "Медик", "Medic", "inj_heal", 4, 48, "inj_heal 4", "inj_cure 2", "inj_guard 2", "mod_auto 1"),
                new Kit("lynx", "Экзоскелет «Рысь»", "Lynx exoskeleton", "exo_scout", 9, 168, "exo_scout 1", "exo_cell 2", "mod_magnet 1"),
                new Kit("officer", "Офицер", "Officer", "command_desk", 10, 168, "command_desk 1", "laptop 1", "camera 4", "part_board 16", "part_engine 2")));
        Kit d = new Kit("gift", "Подарок за поддержку", "Thank-you parcel", "poster", 1, 168, "poster 12", "radio 1", "tv_panel 6", "minecraft:firework_rocket 16", "minecraft:cake 1"); d.tier = "volunteer"; l.add(d);
        return l;
    }
    private static Donate donate() {
        Donate d = new Donate();
        d.tiers.add(new Tier("volunteer", "Доброволец", "Volunteer", "#7FD7A0", "★", "Звезда и цвет имени, свои цвета КПК, след из сердечек, подарочный набор раз в неделю", "A star and a coloured name, more colours for the pocket computer, a trail of hearts, a parcel every week", List.of("tag", "color", "accents"), List.of("carbon")));
        d.tiers.add(new Tier("veteran", "Ветеран", "Veteran", "#5AA8F4", "★★", "То же и салют над базой, кибервизор, реактор на груди, камуфляжи «Карбон», «Схема» и «Токсик»", "The same, a salute over the base, a cyber visor, a reactor on the chest, Carbon, Circuit and Toxic camouflage", List.of("tag", "color", "accents", "salute"), List.of("carbon", "circuit", "toxic")));
        d.tiers.add(new Tier("guard", "Гвардеец", "Guard", "#B07CF0", "★★★", "То же, вход с объявлением, нимб, летающая тарелка, камуфляжи «Неон», «Королевский» и «Сияние»", "The same, an announced arrival, a halo, a flying saucer, Neon, Royal and Aurora camouflage", List.of("tag", "color", "accents", "salute", "join"), List.of("carbon", "circuit", "toxic", "neon", "royal", "aurora")));
        d.tiers.add(new Tier("legend", "Легенда", "Legend", "#F0B04A", "✦", "Всё, что есть: место на полном сервере, корона, стальные крылья, камуфляжи «Пламя» и «Галактика»", "Everything: a place on a full server, a crown, steel wings, Inferno and Galaxy camouflage", List.of("tag", "color", "accents", "salute", "join", "slot"), List.of("carbon", "circuit", "toxic", "neon", "royal", "aurora", "inferno", "galaxy")));
        return d;
    }
    private Conf() { }
}
