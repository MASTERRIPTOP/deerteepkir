package com.monolith.f35b.war;

import com.monolith.f35b.block.Army;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Hands of the tests inside the war: a rival country, faster clocks, a look into the books. */
public final class Rig {
    /** A small map round a place, quick to win. */
    public static void map(int x, int z) { var c = Conf.main; c.center_x = x; c.center_z = z; c.map_radius = 1024; c.region_size = 128; c.claim_minutes = 1; c.capture_minutes = 1; c.shield_minutes = 0; c.war_delay_minutes = 0; War.st.regions.clear(); War.changed(); }
    public static String owner(int cell) { War.Nation n = War.st.nations.get(War.owner(cell)); return n == null ? "" : n.tag; }
    public static float prog(int cell) { War.Region r = War.region(cell); return r == null ? -1 : r.prog; }
    public static void hurry(int cell, float p) { War.Region r = War.region(cell); if (r != null) r.prog = Math.max(r.prog, p); }
    public static int midX(int c) { return War.midX(c); } public static int midZ(int c) { return War.midZ(c); }
    public static String rival(ServerLevel l, int cell, int more, String name, String tag, int colour, String flag) {
        War.Nation n = new War.Nation(); n.id = "r" + War.st.nextId++; n.name = name; n.tag = tag; n.color = colour; n.flag = flag; n.leader = "00000000-0000-0000-0000-00000000000" + War.st.nations.size(); n.gold = 5000; n.born = War.now(); n.join = War.OPEN; War.st.nations.put(n.id, n); War.Man m = War.man(n.leader, "Командир " + tag); m.nation = n.id; m.role = War.LEADER; m.xp = 900;
        for (int i = 0; i < more; i++) { War.Region r = new War.Region(); r.cell = cell + i % 3 + i / 3 * War.side(); if (War.st.regions.containsKey(r.cell)) continue; r.own = n.id; r.since = 0; War.st.regions.put(r.cell, r); if (i == 0) { n.capital = r.cell; BlockPos at = new BlockPos(War.midX(r.cell), -60, War.midZ(r.cell)); l.getChunk(at); l.setBlock(at, Army.BLOCKS.get("standard").defaultBlockState().setValue(Army.FACING, Direction.SOUTH), 3); r.at = at.asLong(); War.show(r, false); } } War.changed(); return n.id;
    }
    public static void tell(String ru, String en) { War.log(ru, en); }
    /** Puts him into a country with this rank. */
    public static void enlist(String man, String nation, int role) { War.Man m = War.man(man, null); m.nation = nation; m.role = role; if (role == War.LEADER) War.st.nations.get(nation).leader = man; War.changed(); }
    /** The leader a made-up country came with goes back into the ranks. */
    public static void demote(String nation) { for (var e : War.st.men.entrySet()) if (e.getKey().startsWith("00000000-0000-0000") && e.getValue().nation.equals(nation)) e.getValue().role = War.CITIZEN; War.changed(); }
    public static void vote(String nation) { War.st.nations.get(nation).poll.till = War.now() - 1; Politics.minute(); }
    /** Who leads and who was his officer. */
    public static String rule(String nation) { StringBuilder b = new StringBuilder(); for (int r = War.LEADER; r >= War.OFFICER; r--) for (War.Man m : War.st.men.values()) if (m.nation.equals(nation) && m.role == r) b.append(b.isEmpty() ? "" : ", ").append(m.name).append(' ').append(r); return b.toString(); }
    public static void seen(String man, int days) { War.st.men.get(man).seen = War.now() - days * 86_400_000L; }
    public static int relation(String a, String b) { return War.relation(a, b); }
    public static String bonus(ServerPlayer p) { return String.valueOf(Politics.bonus(p)); }
    public static long gold(String nation) { return War.st.nations.get(nation).gold; } public static void gold(String nation, long n) { War.st.nations.get(nation).gold = n; War.changed(); }
    public static void payday(String a, String b) { for (Politics.Deal d : War.pact(a, b).deals) if (d.kind.equals("tribute")) d.next = War.now() - 1; Politics.minute(); }
    public static void expire(String a, String b) { for (Politics.Deal d : War.pact(a, b).deals) d.till = War.now() - 1; Politics.minute(); }
    public static String deals(String a, String b) { StringBuilder s = new StringBuilder(); for (Politics.Deal d : War.pact(a, b).deals) s.append(s.isEmpty() ? "" : " ").append(d.kind); return s.toString(); }
    public static void sure(boolean on) { Prison.sure = on; }
    public static String cells(String nation) { StringBuilder b = new StringBuilder(); var l = War.st.nations.get(nation).cells; for (var h : l) b.append(' ').append(h.name).append(':').append(h.role); return l.size() + " " + b; }
    public static String caches() { StringBuilder b = new StringBuilder().append(War.st.caches.size()).append(' '); for (var c : War.st.caches) b.append(c.x).append(' ').append(c.z).append(c.laid ? " laid" : " told"); return b.toString(); }
    public static int[] cache() { var c = War.st.caches.get(0); return new int[]{c.x, c.z}; }
    public static int capital(String nation) { return War.st.nations.get(nation).capital; }
    public static void quit(String man) { War.leave(man, false); }
    public static long purse(ServerPlayer p) { return War.man(p).money; }
    public static void purse(ServerPlayer p, long n) { War.man(p).money = n; War.dirty = true; War.mine(p); }
    /** A country of five beside others, and whether it takes one more as the server fills: "its of all" with the word. */
    public static String crowd() {
        var was = new java.util.HashMap<>(War.st.men); War.st.men.clear(); War.Nation n = new War.Nation(), o = new War.Nation(); n.id = "big"; o.id = "small"; StringBuilder b = new StringBuilder();
        for (int[] q : new int[][]{{4, 9}, {5, 10}, {5, 11}, {6, 12}}) {
            War.st.men.clear(); for (int i = 0; i < q[1]; i++) { War.Man m = new War.Man(); m.seen = War.now(); m.nation = i < q[0] ? "big" : "small"; War.st.men.put("t" + i, m); }
            War.Man away = new War.Man(); away.nation = "big"; away.seen = War.now() - 30 * 86_400_000L; War.st.men.put("away", away);                                   // gone for a month: does not count
            b.append(b.isEmpty() ? "" : ", ").append(q[0]).append(" of ").append(q[1]).append(War.crowded(n) ? " full" : " open");
        }
        War.st.men.clear(); War.st.men.putAll(was); return b.toString();
    }
    /** With a stand-in for the war mod that came before, or without it. */
    public static void oldWar(boolean there) { OldWar.lookIn(there ? "com.monolith.oldwar" : "com.monolith.war"); for (ServerPlayer p : War.players()) War.mine(p); }
    /** The war mod that came before is gone from the server and has left its file and a team in the world: what becomes of them. */
    public static String heir(ServerPlayer p) {
        try {
            var f = War.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("monolith_war.json"); var b = War.server.getScoreboard(); var t = b.addPlayerTeam("war_RU"); b.addPlayerToTeam(p.getScoreboardName(), t);
            java.nio.file.Files.writeString(f, "{\"soldiers\":{\"" + p.getStringUUID() + "\":{\"name\":\"" + p.getScoreboardName() + "\",\"country\":\"RU\",\"lang\":\"auto\",\"money\":12345,\"xp\":5300,\"kills\":7,\"deaths\":3},\"nonsense\":{\"money\":5}},\"countries\":{},\"points\":[],\"land\":{\"0,0\":\"RU\"},\"ready\":true}");
            War.st.heir = false; long had = War.man(p).money; OldWar.inherit(); War.Man m = War.man(p); StringBuilder r = new StringBuilder(b.getPlayerTeam("war_RU") == null && b.getPlayersTeam(p.getScoreboardName()) == null ? "team gone" : "team there");
            r.append(", waiting ").append(m.heirMoney).append(" and rank ").append(m.heirRank); OldWar.joined(p, m); r.append(", purse +").append(m.money - had).append(", rank ").append(com.monolith.f35b.suit.Look.rank(p));
            long now = m.money; OldWar.inherit(); OldWar.joined(p, m); r.append(m.money == now && m.heirMoney == 0 ? ", second time nothing" : ", second time again"); java.nio.file.Files.deleteIfExists(f); return r.toString();
        } catch (java.io.IOException e) { return "no: " + e; }
    }
    public static void attack(int cell, String by) { War.Region r = War.region(cell); r.by = by; if (r.at == 0) r.at = new BlockPos(War.midX(cell), -60, War.midZ(cell)).asLong(); try { var m = War.class.getDeclaredMethod("alarm", War.Region.class); m.setAccessible(true); m.invoke(null, r); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } r.by = ""; }
    public static void harvest() { for (int i = 0; i < 6; i++) War.harvest(); }
    public static void minutes(int n) { for (int i = 0; i < n; i++) { Market.minute(); if (i % 9 == 0) { Conf.Good g = Conf.goods.get(i % Conf.goods.size()); Market.shelf(g).stock *= i % 2 == 0 ? 0.5 : 1.6; } } }
    public static double price(String item) { return Market.price(Market.good(item)); }
    public static long money(ServerPlayer p) { return War.man(p).money; }
    public static int level(ServerPlayer p) { return Jobs.level(War.man(p).xp); }
    /** The first contract becomes this one. */
    public static void job(ServerPlayer p, String kind, String item, int need, int have) { Jobs.write(War.man(p), new CompoundTag()); Jobs.Job j = War.man(p).jobs.get(0); j.kind = kind; j.item = item; j.need = need; j.have = have; j.money = 640; j.xp = 90; War.man(p).jobs.get(1).have = War.man(p).jobs.get(1).need / 2; }
    public static int have(ServerPlayer p) { return War.man(p).jobs.get(0).have; }
    public static String tier(ServerPlayer p) { Conf.Tier t = Donors.tier(p); return t == null ? "" : t.id; }
    public static String give(String who, String tier, int days, String order) { return Donors.give(who, tier, days, order); }
    public static long until(String who) { Donors.Donor d = Donors.donor(who); return d == null ? -1 : d.until; }
    public static boolean slot(String name) { return Donors.slot("nobody", name); }
    /** What the statuses may wear, as the server holds it now. */
    public static String camos() { StringBuilder b = new StringBuilder(); for (Conf.Tier t : Conf.donate.tiers) b.append(t.id).append('=').append(String.join(",", t.camos)).append(' '); return b.toString().trim(); }
    /** A server that has run an older version: its donate.json has heard of the first six camouflages only and says the old words. What the statuses may wear once the mod has read it and whether the veteran's words are the new ones; the same after the owner has struck one out and written words of his own; whether the file says what it has been offered. The file is put back as it was. */
    public static String grown() {
        java.nio.file.Path f = Conf.dir().resolve("donate.json"); Conf.Main main = Conf.main; var goods = Conf.goods; var kits = Conf.kits;               // reading the files anew would undo what a trial has set by hand: the map of the war is put back
        try {
            String was = java.nio.file.Files.readString(f); com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(was).getAsJsonObject(); o.remove("known_camos"); strike(o, null, "То же и салют над базой, кибервизор, реактор на груди, камуфляжи «Карбон» и «Схема»");
            java.nio.file.Files.writeString(f, o.toString()); Conf.load(); String first = camos() + " " + said();
            o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject(); boolean known = o.has("known_camos"); strike(o, "legend", null); strike(o, "veteran", "свои слова"); java.nio.file.Files.writeString(f, o.toString()); Conf.load(); String second = camos() + " " + said();
            java.nio.file.Files.writeString(f, was); Conf.load(); return first + " | " + second + " | " + known + " | " + camos();
        } catch (java.io.IOException e) { return "no: " + e; }
        finally { Conf.main = main; Conf.goods = goods; Conf.kits = kits; }
    }
    private static String said() { for (Conf.Tier t : Conf.donate.tiers) if (t.id.equals("veteran")) return t.about_ru.contains("Токсик") ? "new" : t.about_ru.equals("свои слова") ? "own" : "old"; return "none"; }
    /** Takes Toxic and Aurora out of every status, or Toxic out of this one; with words, the veteran says them. */
    private static void strike(com.google.gson.JsonObject o, String tier, String words) {
        for (var t : o.getAsJsonArray("tiers")) {
            var q = t.getAsJsonObject(); String id = q.get("id").getAsString(); if (words != null && id.equals("veteran")) q.addProperty("about_ru", words); if (tier != null && !tier.equals(id)) continue;
            var left = new com.google.gson.JsonArray(); for (var e : q.getAsJsonArray("camos")) { String c = e.getAsString(); if (!c.equals("toxic") && (tier != null || !c.equals("aurora"))) left.add(e); } q.add("camos", left);
        }
    }
    public static void again() { War.save(); try { var m = War.class.getDeclaredMethod("load"); m.setAccessible(true); m.invoke(null); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    public static void web() { Web.write(); }
    public static boolean open(long ms) { return War.open(ms); } public static long turn() { return War.turn(); }
    public static String window() { return War.st.window; }
    public static int log() { return War.st.log.size(); }
    public static int hall() { return War.st.hall.size(); }
    public static int nations() { return War.st.nations.size(); }
    public static int at(String nation) { return War.held(nation); }
    public static boolean building(ServerPlayer p, ServerLevel l, BlockPos at) { return War.mayBuild(p, l, at, false); }
}
