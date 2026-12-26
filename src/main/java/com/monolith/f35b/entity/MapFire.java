package com.monolith.f35b.entity;

import com.monolith.f35b.physics.V3;
import net.minecraft.world.entity.player.Player;

/** Anything that sends its rounds to points chosen on the map. */
public interface MapFire {
    int mapMin();
    int mapMax();
    int mapRounds();
    boolean mapReady();
    double mapReload();
    /** Which way the launcher looks. */
    V3 mapNose();
    /** Translation key of the round. */
    String mapAmmo();
    /** One launch for every point, in order. The server checks everything again. */
    void mapFire(Player by, int[] xz);
}
