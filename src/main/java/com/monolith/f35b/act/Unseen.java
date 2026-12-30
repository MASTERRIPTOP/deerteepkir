package com.monolith.f35b.act;

import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * A man whom nobody sees, by a potion or under the cloak of a suit. The game leaves a good deal of him: his armour and what he holds are drawn as
 * ever, the swirls of the potion and the dust of his running go with him, and those of his team see a ghost with a name over it; on a server where a
 * country is a team that is everybody who fights for the same country. Here nothing is left. Only a heat sight still finds him, and a soldier who
 * stands close by or has just been shot at.
 */
public final class Unseen {
    /** How near a soldier or a beast has to stand to notice him by his breath. */
    public static final double NEAR = 4;
    /** For so many ticks after a shot they know where it came from. */
    private static final int LOUD = 60;
    private static final Map<Entity, Long> SHOTS = new WeakHashMap<>();
    /** For the trials: the game as it was, to compare with; and how many times somebody was not drawn. */
    public static volatile boolean off;
    public static volatile int undrawn;

    public static boolean on() { return !off; }
    public static boolean of(Entity e) { return e instanceof Avatar && e.isInvisible() && !(e instanceof Player p && p.isSpectator()) && on(); }
    /** He has fired. Server only. */
    public static void shot(Entity e) { if (e instanceof Avatar && !e.level().isClientSide()) SHOTS.put(e, e.level().getGameTime()); }
    /** He has just faded: whoever was after him has lost him, unless they stand at his side. Server only. */
    public static void faded(LivingEntity e) {
        for (Mob m : e.level().getEntitiesOfClass(Mob.class, e.getBoundingBox().inflate(48), m -> m.getTarget() == e && from(m, e))) { m.setTarget(null); m.setLastHurtByMob(null); m.getNavigation().stop(); }
    }
    /** Whether this one looks right through that one. */
    public static boolean from(Entity viewer, Entity e) {
        if (!of(e) || viewer != null && viewer.distanceToSqr(e) <= NEAR * NEAR) return false;
        Long t = SHOTS.get(e); return t == null || Math.abs(e.level().getGameTime() - t) > LOUD;
    }
    private Unseen() { }
}
