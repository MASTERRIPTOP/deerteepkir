package com.monolith.f35b.war;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.suit.Look;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The front for the site: monolith/web/front.json once a minute, and beside it a page that shows it. No places of players, only what everybody may know. */
final class Web {
    static final class N { String name, tag, color, flag, motto, leader; int regions, people, online, taken, capital; }
    static final class C { int cell; Integer own, by; int progress; }
    static final class L { long time; String ru, en; }
    static final class Page { long time; int season, side, region_size, center_x, center_z, online; boolean war_open; Long war_turn; String kinds; List<N> countries = new ArrayList<>(); List<C> cells = new ArrayList<>(); List<L> log = new ArrayList<>(); List<String> best; List<War.Hall> hall; }
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create(); private static volatile boolean busy;

    static void write() {
        if (busy) return; Page p = new Page(); p.time = War.now(); p.season = War.st.season; p.side = War.side(); p.region_size = Conf.main.region_size; p.center_x = Conf.main.center_x; p.center_z = Conf.main.center_z; p.online = War.players().size(); p.war_open = War.open(p.time); long t = War.turn(); p.war_turn = t == 0 ? null : t; StringBuilder k = new StringBuilder(); for (byte b : War.kinds()) k.append((char) ('0' + b)); p.kinds = k.toString();
        Map<String, Integer> at = new HashMap<>(), men = new HashMap<>(), on = new HashMap<>(); for (War.Man m : War.st.men.values()) men.merge(m.nation, 1, Integer::sum); for (var q : War.players()) on.merge(War.man(q).nation, 1, Integer::sum);
        for (War.Nation n : Seasons.order()) { at.put(n.id, p.countries.size()); N o = new N(); o.name = n.name; o.tag = n.tag; o.color = String.format("#%06x", War.COLOURS[n.color]); o.flag = n.flag.equals(Look.CUSTOM) ? "" : n.flag; o.motto = n.motto; War.Man l = War.st.men.get(n.leader); o.leader = l == null ? "" : l.name; o.regions = War.held(n.id); o.people = men.getOrDefault(n.id, 0); o.online = on.getOrDefault(n.id, 0); o.taken = n.taken; o.capital = n.capital; p.countries.add(o); }
        for (War.Region r : War.st.regions.values()) { C c = new C(); c.cell = r.cell; c.own = at.get(r.own); c.by = at.get(r.by); c.progress = Math.round(r.prog * 100); p.cells.add(c); } for (War.Event e : War.st.log.subList(0, Math.min(40, War.st.log.size()))) { L l = new L(); l.time = e.time; l.ru = e.ru; l.en = e.en; p.log.add(l); } p.best = Seasons.men(10); p.hall = List.copyOf(War.st.hall);
        busy = true; Path d = Conf.dir().resolve("web"); Thread w = new Thread(() -> { try { Files.createDirectories(d); Path f = d.resolve("front.html"); if (!Files.exists(f)) try (var in = Web.class.getResourceAsStream("/data/monolith_f35b/front.html")) { if (in != null) Files.copy(in, f); } Path x = d.resolve("front.tmp"); Files.write(x, GSON.toJson(p).getBytes(StandardCharsets.UTF_8)); Files.move(x, d.resolve("front.json"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { System.err.println("[monolith_f35b] web: " + e); } finally { busy = false; } }, "monolith-web"); w.setDaemon(true); w.start();
    }
    private Web() { }
}
