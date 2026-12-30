package com.monolith.oldwar;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Only in the trials. The purse of the war mod, which is a mod of its own and is not in this game: the same names in a place of its own, for the released jar has a signpost where they were, so that what is
 * paid through them is paid here too and can be counted. It is not in the file that players get.
 */
public class Data {
    public static class Soldier { public long money, xp; }
    private static final Map<UUID, Soldier> ALL = new HashMap<>();
    public static int changes;
    public static Soldier of(UUID id) { return ALL.computeIfAbsent(id, k -> new Soldier()); }
    public static void changed() { changes++; }
}
