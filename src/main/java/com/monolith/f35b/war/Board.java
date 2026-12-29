package com.monolith.f35b.war;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.ToLongFunction;

/**
 * Lists for the owner's Telegram bot, which asks the console and reads the answer a line at a time: who is richest, who has shot down
 * most, which country holds most land, and what is known of one man. Plain words and numbers; a name that may hold a space comes last.
 * Operators are left out of the lists unless asked for: they can give themselves anything.
 */
final class Board {
    private Board() { }
    static final List<String> KINDS = List.of("money", "level", "kills", "ground", "air", "sea", "far", "trophy", "arena", "lands", "tiers");

    private static int feat(War.Man m, String f) { return m.feats.getOrDefault(f, 0); }
    private static ToLongFunction<War.Man> by(String what) {
        return switch (what) {
            case "money" -> m -> m.money; case "level" -> m -> m.xp; case "kills" -> m -> feat(m, "ground") + feat(m, "air") + feat(m, "sea");
            case "ground", "air", "sea", "far", "trophy", "arena" -> m -> feat(m, what); default -> null;
        };
    }
    private static boolean staff(String id, War.Man m) {
        try { var who = new net.minecraft.server.players.NameAndId(UUID.fromString(id), m.name); return War.server != null && (War.server.getPlayerList().isOp(who) || War.server.isSingleplayerOwner(who)); }
        catch (IllegalArgumentException e) { return false; }
    }
    /** The men of this list, best first. */
    private static List<War.Man> order(ToLongFunction<War.Man> f, boolean all) {
        List<War.Man> l = new ArrayList<>(); for (var e : War.st.men.entrySet()) { War.Man m = e.getValue(); if (!m.name.isEmpty() && f.applyAsLong(m) > 0 && (all || !staff(e.getKey(), m))) l.add(m); }
        l.sort((a, b) -> { int c = Long.compare(f.applyAsLong(b), f.applyAsLong(a)); return c != 0 ? c : a.name.compareToIgnoreCase(b.name); }); return l;
    }
    private static String word(String s) { return s == null || s.isBlank() ? "-" : s.strip().replaceAll("[\\s=]+", "_"); }

    /** The statuses of those who support the server, as donate.json has them: "board tiers 1 veteran ★★ 199₽ Ветеран|what it gives"; then the goal of the collection and the address of the shop, if there are any. */
    private static List<String> tiers() {
        List<String> out = new ArrayList<>(); int i = 0;
        for (Conf.Tier t : Conf.donate.tiers) out.add("board tiers " + ++i + " " + word(t.id) + " " + word(t.star) + " " + word(t.price) + " " + t.ru.strip().replace('|', ' ') + "|" + t.about_ru.strip().replace('|', ' '));
        Donors.Goal g = Donors.book.goal; if (g != null && g.need > 0) out.add("board goal " + Math.round(g.have) + " " + Math.round(g.need) + " " + word(g.unit) + " " + g.name.strip());
        String site = Conf.donate.site == null ? "" : Conf.donate.site.strip(); if (site.startsWith("https://") || site.startsWith("http://")) out.add("board site " + site.replaceAll("\\s", ""));
        out.add("board end tiers " + i + " " + i); return out;
    }
    /** "board money 1 12500 Name 4": place, the number, the name, his level. "board lands 1 7 TAG 3400 5 Name of it": place, regions, tag, treasury, men, name. Then "board end money 10 57": so many shown of so many. */
    static List<String> board(String what, int n, boolean all) {
        if (what.equals("tiers")) return tiers();
        List<String> out = new ArrayList<>();
        if (what.equals("lands")) {
            List<War.Nation> l = new ArrayList<>(War.st.nations.values()); l.sort((a, b) -> { int c = Integer.compare(War.held(b.id), War.held(a.id)); return c != 0 ? c : Long.compare(b.gold, a.gold); });
            for (int i = 0; i < Math.min(n, l.size()); i++) { War.Nation q = l.get(i); int men = 0; for (War.Man m : War.st.men.values()) if (m.nation.equals(q.id)) men++; out.add("board lands " + (i + 1) + " " + War.held(q.id) + " " + word(q.tag) + " " + q.gold + " " + men + " " + q.name.strip()); }
            out.add("board end lands " + Math.min(n, l.size()) + " " + l.size()); return out;
        }
        ToLongFunction<War.Man> f = by(what); if (f == null) { out.add("board none " + word(what)); return out; }
        List<War.Man> l = order(f, all);
        for (int i = 0; i < Math.min(n, l.size()); i++) { War.Man m = l.get(i); out.add("board " + what + " " + (i + 1) + " " + (what.equals("level") ? Jobs.level(m.xp) + " " + m.name + " " + m.xp : f.applyAsLong(m) + " " + m.name + " " + Jobs.level(m.xp))); }
        out.add("board end " + what + " " + Math.min(n, l.size()) + " " + l.size()); return out;
    }

    /** One line of what is known of a man; the name of his country, which may hold spaces, is the last thing in it. */
    static List<String> card(String who, boolean all) {
        String id = War.idOf(who); if (id == null) return List.of("card none " + word(who));
        War.Man m = War.st.men.get(id); War.Nation n = m.nation.isEmpty() ? null : War.st.nations.get(m.nation); Donors.Donor d = Donors.donor(m.name); boolean runs = Donors.runs(d) && Donors.tierOf(d.tier) != null;
        int medals = 0; for (String f : new String[]{"ground", "air", "sea", "far", "trophy", "arena"}) medals += Trophies.medals(f, feat(m, f));
        StringBuilder b = new StringBuilder("card ").append(m.name).append(" money=").append(m.money).append(" level=").append(Jobs.level(m.xp)).append(" xp=").append(m.xp);
        for (String f : new String[]{"ground", "air", "sea", "far", "trophy", "arena"}) b.append(' ').append(f).append('=').append(feat(m, f));
        for (String k : new String[]{"money", "level", "kills"}) { int at = order(by(k), all).indexOf(m); b.append(" place_").append(k).append('=').append(at + 1); }
        b.append(" medals=").append(medals).append(" lands=").append(m.taken).append(" role=").append(m.role).append(" online=").append(War.online(id) != null).append(" seen=").append(m.seen).append(" joined=").append(m.joined);
        b.append(" tier=").append(runs ? word(d.tier) : "-").append(" until=").append(runs ? d.until : 0).append(" staff=").append(staff(id, m)).append(" call=").append(word(m.call)).append(" tag=").append(n == null ? "-" : word(n.tag)).append(" nation=").append(n == null ? "-" : n.name.strip());
        return List.of(b.toString());
    }
}
