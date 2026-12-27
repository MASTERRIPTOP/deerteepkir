package com.monolith.world.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Block names the map is built of. The core knows nothing of the game, so it can be run and looked at without it.
 * A name may offer a second choice after a bar: "monolith_f35b:mil_concrete|light_gray_concrete" is the block of the
 * MONOLITH mod where that mod is installed and plain concrete where it is not.
 */
public final class B {
    private B() { }
    private static final List<String> NAMES = new ArrayList<>();
    private static final Map<String, Short> IDS = new HashMap<>();
    public static final short AIR = b("air");

    public static synchronized short b(String spec) {
        Short s = IDS.get(spec);
        if (s != null) return s;
        if (NAMES.size() >= Short.MAX_VALUE) throw new IllegalStateException("too many blocks");
        NAMES.add(spec); short id = (short) (NAMES.size() - 1); IDS.put(spec, id); return id;
    }
    /** A block of the MONOLITH mod, or the plain one when the mod is away. */
    public static short m(String mod, String plain) { return b("monolith_f35b:" + mod + "|" + plain); }
    public static short[] all(String... n) { short[] r = new short[n.length]; for (int i = 0; i < r.length; i++) r[i] = b(n[i]); return r; }
    public static synchronized List<String> names() { return List.copyOf(NAMES); }
    public static synchronized int count() { return NAMES.size(); }
    public static synchronized String name(int id) { return NAMES.get(id); }

    // ---- the ground
    public static final short BEDROCK = b("bedrock"), STONE = b("stone"), DEEP = b("deepslate"), DIRT = b("dirt"), GRASS = b("grass_block"), COARSE = b("coarse_dirt"), PODZOL = b("podzol"),
            GRAVEL = b("gravel"), SAND = b("sand"), RED_SAND = b("red_sand"), SANDSTONE = b("sandstone"), RED_SANDSTONE = b("red_sandstone"), CLAY = b("clay"), MUD = b("mud"), WATER = b("water"), ICE = b("ice"), PACKED_ICE = b("packed_ice"),
            SNOW = b("snow_block"), SNOW_LAYER = b("snow"), ANDESITE = b("andesite"), DIORITE = b("diorite"), GRANITE = b("granite"), CALCITE = b("calcite"), TUFF = b("tuff"), TERRACOTTA = b("terracotta"),
            ORANGE_TERRACOTTA = b("orange_terracotta"), YELLOW_TERRACOTTA = b("yellow_terracotta"), BROWN_TERRACOTTA = b("brown_terracotta"), WHITE_TERRACOTTA = b("white_terracotta"), MOSS = b("moss_block"), COBBLE = b("cobblestone"), MOSSY_COBBLE = b("mossy_cobblestone");
}
