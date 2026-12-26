package com.monolith.f35b.entity;

import com.mojang.serialization.Codec;
import com.monolith.f35b.MonolithF35B;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Fires. A car or a truck that is badly hurt catches fire, and what burns gets worse until it blows up: some twenty seconds to get out, to reach for the extinguisher or the
 * repair kit, or to drive into the river. Armour has its own extinguishers and only smoulders, see client/FxClient.
 */
public final class Burn {
    /** How badly it was hurt when it was put out; it catches fire again when it gets worse than that. */
    public static final AttachmentType<Float> DOUSED = AttachmentRegistry.create(MonolithF35B.id("doused"), b -> b.persistent(Codec.FLOAT).syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.all()));
    /** From here on it burns; what the fire adds in a second. */
    public static final float CATCHES = 0.72f, SECOND = 0.0125f;

    private Burn() { }
    public static void init() { }
    /** Can it burn down at all? */
    public static boolean soft(Heavy h) { return h instanceof PickupEntity || h instanceof TruckEntity || h instanceof RigEntity; }
    public static boolean on(Heavy h) {
        float d = Matter.damage(h);
        if (!soft(h) || d < CATCHES || h.self().isInWater()) return false;
        Float was = h.self().getAttached(DOUSED);
        return was == null || d > was + 0.04f;
    }
    /** What is left of the engine's strength. */
    public static double strength(double damage) { return damage < 0.5 ? 1 : Math.max(0.4, 1 - (damage - 0.5) * 1.1); }
    /** Foam or water has reached it. */
    public static void douse(Heavy h) {
        if (!on(h)) return;
        Entity e = h.self();
        e.setAttached(DOUSED, Matter.damage(h));
        e.level().playSound(null, e.getX(), e.getY() + 0.5, e.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1f, 0.8f);
    }
    /** Every tick on the server. */
    static void tick(Heavy h) {
        Entity e = h.self();
        if (e.tickCount % 10 != 0 || !soft(h) || !(e.level() instanceof ServerLevel l)) return;
        float d = Matter.damage(h); Float was = e.getAttached(DOUSED);
        if (was != null && d < was - 0.05f) e.removeAttached(DOUSED);                                  // somebody has mended it since
        if (!on(h)) return;
        float more = SECOND / 2 * (l.isRainingAt(e.blockPosition().above(2)) ? 0.5f : 1);
        if (h instanceof PickupEntity p) p.vis[PickupEntity.DAMAGE] += more; else if (h instanceof TruckEntity t) t.damage += more; else if (h instanceof RigEntity t) t.damage += more;
        if (e.tickCount % 20 == 0) l.playSound(null, e.getX(), e.getY() + 0.5, e.getZ(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.4f, 0.9f + l.random.nextFloat() * 0.2f);
        for (Entity p : e.getPassengers()) {
            if (p instanceof Player q && e.tickCount % 40 == 0) q.displayClientMessage(Component.translatable("hud.monolith_f35b.burning"), true);
            if (p instanceof LivingEntity v && d > 0.86f && e.tickCount % 20 == 0) v.hurtServer(l, l.damageSources().inFire(), 1.5f);
        }
    }
}
