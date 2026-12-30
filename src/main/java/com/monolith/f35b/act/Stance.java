package com.monolith.f35b.act;

import com.monolith.f35b.life.Life;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * How a man holds his body for longer than a gesture. Sitting, he is a smaller mark and shoots steadier, and a step takes him to his feet.
 * Flat on the ground he is the smallest mark there is: he crawls, gets under what stands a block above the ground, and shoots steadiest.
 * Lying as if dead, nothing gives him away but a move of his own: his name is not shown, beasts and the garrison's soldiers pass him by
 * unless they come within three steps, and a blow ends it. From the ground nobody jumps up: getting up takes a moment.
 */
public final class Stance {
    public static final int NONE = 0, SIT = 1, PRONE = 2, DEAD = 3;
    /** Where the stance sits in the bits of the table {@link Acts} sends round: above those of {@link Captive}. */
    public static final int SHIFT = 8;
    /** A man sitting on the ground with his legs before him. */
    public static final EntityDimensions SITTING = EntityDimensions.scalable(0.6f, 1.1f).withEyeHeight(0.86f);
    /** How near a beast or a soldier has to come to see that the dead man breathes. */
    public static final double NEAR = 3;
    private static final class Kept { int kind; long since; Vec3 at; float health; }
    private static final Map<UUID, Kept> NOW = new HashMap<>();
    /** Getting up: until this tick of the world his hands only push him off the ground. */
    private static final Map<UUID, Long> RISING = new HashMap<>();
    private static MinecraftServer server;

    // ------------------------------------------------------------------ what anybody may ask, on either side of the wire
    public static int of(Entity e) {
        if (!(e instanceof Player p)) return NONE;
        if (p instanceof ServerPlayer) { Kept k = NOW.get(p.getUUID()); return k == null ? NONE : k.kind; }
        long[] m = Acts.here(p.getId()); return m == null ? NONE : (int) (m[2] >> SHIFT) & 3;
    }
    public static boolean sitting(Player p) { return of(p) == SIT; }
    /** Flat on the ground, whatever for. */
    public static boolean low(Player p) { int k = of(p); return k == PRONE || k == DEAD; }
    public static boolean feigning(Entity e) { return of(e) == DEAD; }
    /** Whether this one takes that one for dead, or looks right through him. */
    public static boolean fools(Entity viewer, Entity e) { return feigning(e) && (viewer == null || viewer.distanceToSqr(e) > NEAR * NEAR) || Unseen.from(viewer, e); }
    /** Hands that cannot fire: spread out like a dead man's, or still pushing him up from the ground. */
    public static boolean still(Player p) {
        if (of(p) == DEAD) return true; if (!(p instanceof ServerPlayer)) return false;
        Long t = RISING.get(p.getUUID()); return t != null && p.level().getGameTime() < t;
    }
    /** What is left of a gun's kick, and of the width of its cone, for a man who shoots from where he is. */
    public static float recoil(Player p) { int k = of(p); return k == PRONE ? 0.5f : k == SIT ? 0.7f : 1f; }
    public static float spread(Player p, boolean aim) { int k = of(p); return k == PRONE ? aim ? 0.55f : 0.45f : k == SIT ? aim ? 0.8f : 0.6f : 1f; }

    // ------------------------------------------------------------------ the server
    static void begin(MinecraftServer s) { server = s; NOW.clear(); RISING.clear(); }
    static void forget() { server = null; NOW.clear(); RISING.clear(); }
    static void left(ServerPlayer p) { NOW.remove(p.getUUID()); RISING.remove(p.getUUID()); }
    static int bits(ServerPlayer p) { return of(p) << SHIFT; }
    static int age(ServerPlayer p) { Kept k = NOW.get(p.getUUID()); return k == null ? 0 : (int) Math.min(Integer.MAX_VALUE, p.level().getGameTime() - k.since); }
    private static void bar(ServerPlayer p, String key) { p.displayClientMessage(Component.translatable(key), true); }
    /** The key of the one who plays: lie down, or 0 for on his feet. */
    public static void hear(ServerPlayer p, int kind) { if (kind == NONE) stand(p, false); else if (kind >= SIT && kind <= DEAD) ask(p, kind, false); }

    /** Asked for by its name. The same word again, and he is on his feet. */
    public static boolean ask(ServerPlayer p, int kind, boolean quiet) {
        Kept had = NOW.get(p.getUUID());
        if (had != null && had.kind == kind) { stand(p, quiet); return true; }
        if (p.isSpectator() || !p.isAlive()) return false;
        if (Captive.bound(p) || Captive.stunned(p)) { if (!quiet) bar(p, "act.monolith_f35b.no_bound"); return false; }
        if (Life.down(p)) { if (!quiet) bar(p, "act.monolith_f35b.no_down"); return false; }
        if (p.isPassenger()) { if (!quiet) bar(p, "act.monolith_f35b.no_riding"); return false; }
        if (!p.onGround() || p.isInWater() || p.isFallFlying() || p.getAbilities().flying) { if (!quiet) bar(p, "stance.monolith_f35b.no_ground"); return false; }
        Acts.stop(p);
        Kept k = new Kept(); k.kind = kind; k.since = p.level().getGameTime(); k.at = p.position(); k.health = p.getHealth();
        NOW.put(p.getUUID(), k); RISING.remove(p.getUUID()); p.stopUsingItem(); p.setSprinting(false); p.refreshDimensions(); Acts.dirty = true;
        if (kind == DEAD) lose(p);
        if (!quiet) bar(p, "stance.monolith_f35b." + (kind == SIT ? "sit" : kind == PRONE ? "prone" : "dead"));
        return true;
    }
    public static void stand(ServerPlayer p, boolean quiet) { Kept k = NOW.remove(p.getUUID()); if (k == null) return; rise(p, k); if (!quiet && p.isAlive()) bar(p, "stance.monolith_f35b.up"); }
    private static void rise(ServerPlayer p, Kept k) {
        Acts.dirty = true; p.refreshDimensions();
        if (!p.isAlive() || k.kind == SIT) return;
        int t = k.kind == DEAD ? 30 : 12;                                    // a second and a half from a dead man's sprawl, half of one from the elbows
        RISING.put(p.getUUID(), p.level().getGameTime() + t);
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, t, k.kind == DEAD ? 5 : 3, false, false, false));
    }
    /** Whatever had him in its eye and is not within three steps of him lets him be. */
    private static void lose(ServerPlayer p) {
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48), Mob::isAlive)) {
            if (m.distanceToSqr(p) <= NEAR * NEAR) continue;
            if (m.getTarget() == p) m.setTarget(null);
            var b = m.getBrain();
            if (b.hasMemoryValue(MemoryModuleType.ATTACK_TARGET) && b.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == p) b.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    static void tick() {
        if (NOW.isEmpty() && RISING.isEmpty()) return;
        long now = server.overworld().getGameTime(); RISING.values().removeIf(t -> now > t);
        for (Iterator<Map.Entry<UUID, Kept>> i = NOW.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<UUID, Kept> e = i.next(); Kept k = e.getValue(); ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) { i.remove(); Acts.dirty = true; continue; }
            boolean over = !p.isAlive() || p.isSpectator() || p.isPassenger() || p.isSleeping() || Life.down(p) || Captive.bound(p) || Captive.stunned(p) || p.isInWater() || p.isFallFlying() || p.getAbilities().flying;
            long age = p.level().getGameTime() - k.since; double gone = p.position().subtract(k.at).horizontalDistanceSqr(), up = Math.abs(p.getY() - k.at.y);
            if (!over && k.kind == SIT) over = age > 6 && (gone > 0.2 || up > 0.6);                              // a step, and he is on his feet
            if (!over && k.kind == DEAD) {
                // a dead man does not crawl, does not lift a hand, and does not flinch when he is struck
                over = age > 6 && (gone > 0.09 || up > 0.6) || age > 10 && p.hurtTime > 0 || p.getHealth() < k.health - 0.01f || p.isUsingItem() || p.swinging;
                if (p.getHealth() > k.health) k.health = p.getHealth();
                if (!over && age % 10 == 0) lose(p);
            }
            if (over) { i.remove(); rise(p, k); }
        }
    }

    private Stance() { }
}
