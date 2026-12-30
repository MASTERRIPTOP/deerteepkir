package com.monolith.war;

import com.monolith.f35b.war.War;

import java.util.AbstractMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A signpost. The server's own mod pays its rewards and shows purse, rank and the best soldiers through the war mod that came before this one, which it
 * knows by these names. Where that mod is gone, the names lead here, and from here into our own books. Where it is still there, it is the one that is loaded.
 */
public class Data {
    /** By this ours knows that it is looking at itself. */
    public static final boolean BRIDGE = true;
    public static Data D = new Data();

    public static class Soldier { public String name = "?", country; public long money, xp; public int kills, deaths; }

    /** Everybody who has ever been here, as he is at the moment he is asked about. */
    public Map<String, Soldier> soldiers = new AbstractMap<>() {
        @Override public Set<Entry<String, Soldier>> entrySet() { Map<String, Soldier> m = new HashMap<>(); for (String id : War.men()) m.put(id, read(id)); return m.entrySet(); }
    };

    private static Soldier read(String id) {
        Soldier s = new Soldier(); s.name = War.nameOfMan(id); String n = War.landOf(id); s.country = n.isEmpty() ? null : War.tagOf(n);
        s.money = War.moneyOf(id); s.xp = War.xpOf(id); s.kills = War.frags(id); s.deaths = War.deaths(id); return s;
    }
    public static Soldier of(UUID id) { return read(id.toString()); }
    public static void changed() { }
}
