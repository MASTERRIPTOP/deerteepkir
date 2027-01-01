package com.monolith.f35b.block;

import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A finger rests on a screen longer than on a mouse, and then the game presses again five times a second. What a press switches over, it switches over once. */
public final class Touch {
    private Touch() { }
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
    /** Asked on the server: is this press only the one before, which has not been let go yet? */
    public static boolean held(Player p) { if (p == null) return false; long now = System.currentTimeMillis(); Long was = LAST.put(p.getUUID(), now); return was != null && now - was < 320; }
}
