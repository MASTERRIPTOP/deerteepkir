package com.monolith.world.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Blocks that face a way, ready for all four ways a place can stand. */
final class Turn {
    private Turn() { }
    private static final Map<String, short[]> FACING = new ConcurrentHashMap<>(), AXIS = new ConcurrentHashMap<>();
    /** By the side of the world: north, east, south, west. */
    static short[] of(String spec) { return FACING.computeIfAbsent(spec, s -> { short[] r = new short[4]; for (int i = 0; i < 4; i++) r[i] = B.b(s.replace("%s", Canvas.DIR[i])); return r; }); }
    /** 0: along x, 1: along z. */
    static short[] axis(String spec) { return AXIS.computeIfAbsent(spec, s -> new short[]{B.b(s.replace("%s", "x")), B.b(s.replace("%s", "z"))}); }
}
