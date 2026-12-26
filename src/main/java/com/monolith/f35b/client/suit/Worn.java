package com.monolith.f35b.client.suit;

import com.monolith.f35b.suit.Gears;
import com.monolith.f35b.suit.Look;
import net.minecraft.world.entity.Entity;

/** What belongs to the wearer and not to his things: the pack he carries, his choice of looks, his rank and his own chevron (null: none), his own flag, his accessories; how loud he speaks. */
public record Worn(String pack, Look look, int rank, byte[] chevron, byte[] banner, String style, float voice, int kit) {
    public static Worn of(Entity e) { return new Worn(e.getAttached(Gears.PACK), e.getAttached(Look.TYPE), Look.rank(e), e.getAttached(Look.CHEVRON), e instanceof com.monolith.f35b.entity.SoldierEntity s ? s.banner() : e.getAttached(Look.BANNER), Dress.worn(e), com.monolith.f35b.client.voice.Talker.heard(e), com.monolith.f35b.kit.Kit.state(e)); }
    /** Sits on every render state of something that has arms and legs. */
    public interface Has { Worn monolith$worn(); void monolith$worn(Worn w); }
}
