package com.monolith.f35b.entity;

/** Something with a {@link Hold}: other machines drive in over its ramp and travel along. */
public interface Holder extends Heavy {
    /** Null when this one carries nothing. */
    Hold hold();
    /** Standing still with the ramp all the way down. */
    boolean holdOpen();
}
