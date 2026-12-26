package com.monolith.f35b.entity;

import com.monolith.f35b.physics.V3;

/** Keeps a missile on the line of its sight. */
public interface Guide {
    V3 sightOrigin();
    V3 sightDir();
    /** False when nobody is looking: the missile then flies straight on. */
    default boolean guiding() { return true; }
}
