package com.monolith.f35b.war;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The end of a season: who was first goes onto the board, and the land is nobody's again. */
final class Seasons {
    static List<War.Nation> order() { List<War.Nation> l = new ArrayList<>(War.st.nations.values()); l.sort((a, b) -> { int d = War.held(b.id) - War.held(a.id); return d != 0 ? d : b.taken != a.taken ? b.taken - a.taken : Long.compare(b.gold, a.gold); }); return l; }
    /** The best fighters: regions taken first, then experience. */
    static List<String> men(int n) { List<Map.Entry<String, War.Man>> l = new ArrayList<>(War.st.men.entrySet()); l.removeIf(e -> e.getValue().xp <= 0); l.sort((a, b) -> a.getValue().taken != b.getValue().taken ? b.getValue().taken - a.getValue().taken : b.getValue().xp - a.getValue().xp); List<String> o = new ArrayList<>(); for (var e : l.subList(0, Math.min(n, l.size()))) o.add(e.getValue().name + "|" + e.getValue().taken + "|" + e.getValue().xp); return o; }
    /** @param all money, levels and countries go too, otherwise the land only */
    static String end(boolean all) {
        War.Hall h = new War.Hall(); h.season = War.st.season; h.time = War.now(); for (War.Nation n : order()) if (h.nations.size() < 5) h.nations.add(n.name + "|" + n.tag + "|" + War.held(n.id) + "|" + n.color); h.men = men(5); War.st.hall.add(0, h); String first = h.nations.isEmpty() ? "—" : h.nations.get(0).split("\\|")[0];
        for (War.Region r : List.copyOf(War.st.regions.values())) { War.st.regions.remove(r.cell); War.show(r, true); } for (War.Nation n : War.st.nations.values()) { n.capital = -1; n.taken = 0; n.gold = 0; n.store.clear(); }
        if (all) { for (War.Nation n : List.copyOf(War.st.nations.values())) War.end(n); War.st.men.values().forEach(m -> { m.nation = ""; m.role = 0; m.money = Conf.main.start_money; m.xp = 0; m.jobs.clear(); m.kits.clear(); }); War.st.market.clear(); } War.st.men.values().forEach(m -> m.taken = 0); War.st.pacts.clear(); War.st.season++; War.st.started = War.now();
        War.log("Сезон " + h.season + " окончен. Победитель: " + first, "Season " + h.season + " is over. The winner: " + first); for (ServerPlayer p : War.players()) War.card(p, "СЕЗОН " + h.season + " ОКОНЧЕН", "SEASON " + h.season + " IS OVER", "Победитель: " + first, "The winner: " + first, 0xF0B04A); War.changed(); War.save(); return "сезон " + h.season + " окончен, победитель: " + first;
    }
    private Seasons() { }
}
