package com.monolith.world.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** Something of a place that is not a block: a garrison, the contents of a chest, a gate that moves, somebody to talk to. The game makes it when players first come near. */
public final class Mark {
    public final String kind;
    public final int x, y, z;
    public final Map<String, String> p = new LinkedHashMap<>();
    public Mark(String kind, int x, int y, int z) { this.kind = kind; this.x = x; this.y = y; this.z = z; }
    public Mark with(String k, Object v) { p.put(k, String.valueOf(v)); return this; }
    public String get(String k, String or) { return p.getOrDefault(k, or); }
    public int num(String k, int or) { try { return Integer.parseInt(p.get(k)); } catch (RuntimeException e) { return or; } }
    @Override public String toString() { return kind + " " + x + " " + y + " " + z + " " + p; }
}
