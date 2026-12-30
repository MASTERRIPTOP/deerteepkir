package com.monolith.oldwar;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Only in the trials: the war mod's way of rewarding a player who is here, which is also its way of promoting him. */
public final class Core {
    public static int rewards;
    public static void reward(ServerPlayer p, long money, long xp, Component why) { Data.Soldier s = Data.of(p.getUUID()); s.money += money; s.xp += xp; rewards++; }
    private Core() { }
}
