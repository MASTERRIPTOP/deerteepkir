package com.monolith.war;

import com.monolith.f35b.war.War;
import net.minecraft.network.chat.Component;

/** See {@link Data}: here experience makes a level, ranks are given by the commander. */
public final class Rank {
    public static int of(long xp) { return War.levelAt(xp); }
    public static Component name(int r) { return Component.literal("Уровень " + r); }
    private Rank() { }
}
