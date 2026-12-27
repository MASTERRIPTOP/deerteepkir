package com.monolith.world.core;

/** The list of everything that stands in the world, and where. */
final class Plan {
    private Plan() { }
    static void sites(Layout l) {
        l.add(new com.monolith.world.core.sites.Citadel());

    }
}
