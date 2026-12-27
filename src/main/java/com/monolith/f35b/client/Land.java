package com.monolith.f35b.client;

import com.monolith.f35b.physics.Ahead;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Tells the rule about the land ahead how far land is shown to this player at all: his own setting or the server's, whichever is less. */
public final class Land {
    public static void init() { ClientTickEvents.END_CLIENT_TICK.register(mc -> Ahead.reach = mc.options.getEffectiveRenderDistance() * 16.0); }
    private Land() { }
}
