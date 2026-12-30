package com.monolith.war;

import com.monolith.f35b.war.War;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** See {@link Data}: a reward asked of the war mod that is gone is paid by ours. */
public final class Core {
    public static void reward(ServerPlayer p, long money, long xp, Component why) { War.reward(p, money, xp, why == null ? "" : why.getString()); }
    private Core() { }
}
