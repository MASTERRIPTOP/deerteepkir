package com.monolith.f35b.item;

import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.entity.TruckEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What the eye of a launcher makes of the thing in front of it, the same on both sides of the game. The figures are made up so that the chase is a game: a jet with its burner lit is
 * taken from afar and at once, a small drone only from near; whoever comes out of the sun is hard to take, rain dims, a net or a green coat hides a tank, flares spoil it all.
 */
public final class Seeker {
    private Seeker() { }
    /** Why it goes badly: nothing, the sun behind it, rain, a net over it, a cold engine, flares, too far, too near. */
    public static final int CLEAR = 0, SUN = 1, RAIN = 2, NET = 3, COLD = 4, FLARES = 5, FAR = 6, NEAR = 7;
    /** @param signal 0 to 1, how well it stands out  @param why what spoils it */
    public record Look(float signal, int why) { }
    /** Below this it does not take hold at all. */
    public static final float LEAST = 0.12f;
    /** How near is too near: a missile that climbs first needs room for it. */
    public static final double CLIMB = 20, STRAIGHT = 9, AIR = 6;

    /** Our machines stand where their middle is, everything else on its feet. */
    public static Vec3 middle(Entity e) { return e.position().add(0, e.getBbHeight() * (e instanceof com.monolith.f35b.entity.MonolithVehicle ? 0.16 : 0.45), 0); }

    /** @param hide what its coat leaves of it, 1: everything; only the server knows, and tells whoever aims at it */
    public static Look at(Level l, Vec3 eye, Entity e, boolean air, double range, boolean flat, double hide) {
        Vec3 d = middle(e).subtract(eye); double far = d.length(); float s; int why = CLEAR;
        if (far < (air ? AIR : flat ? STRAIGHT : CLIMB)) return new Look(0, NEAR);
        if (!air) {
            s = e instanceof LunEntity || e instanceof ShipEntity ? 1f : e instanceof PickupEntity ? 0.72f : e instanceof TruckEntity ? 0.86f : 0.94f;
            float seen = (float) Mth.clamp(hide * (netted(l, e) ? 0.4 : 1), 0.25, 1); if (seen < 0.95f) { s *= seen; why = NET; } if (l.isRaining()) { s *= 0.92f; if (why == CLEAR) why = RAIN; }
            if (far > range) return new Look(0, FAR); return new Look((float) Mth.clamp(s * (1.1 - 0.4 * far / range), 0, 1), why);
        }
        s = warm(e, d); if (s < 0.3f) why = COLD;
        if (flaring(e)) { s *= 0.55f; why = FLARES; }
        if (sun(l, d.scale(1 / far))) { s *= 0.35f; why = SUN; } else if (l.isRaining()) { s *= 0.86f; if (why == CLEAR) why = RAIN; }
        double reach = range * Mth.clamp(0.45 + 0.8 * s, 0.45, 1.1); if (far > reach) return new Look(0, FAR);
        return new Look((float) Mth.clamp(s * (1.12 - 0.45 * far / reach), 0, 1), why);
    }
    /** How much of the lock a tick brings: a jet with its burner lit is taken in under a second, a tank in the open in a little more than one, whatever hides in two or three. */
    public static float pace(float signal, boolean air) { return signal < LEAST ? 0 : 1f / ((air ? 13 : 22) + 38 * (1 - signal)); }

    /** @param d from the eye to it */
    private static float warm(Entity e, Vec3 d) {
        if (e instanceof AircraftEntity a) {
            float s = 0.22f + 0.46f * Mth.clamp(a.vis[AircraftEntity.ENGINE], 0, 1) + 0.34f * Mth.clamp(a.vis[AircraftEntity.AB], 0, 1); Vec3 v = going(e);
            return v.lengthSqr() < 0.04 ? s : s + 0.13f * (float) v.normalize().dot(d.normalize());                 // from behind one looks into the pipe
        }
        if (e instanceof HeliEntity h) return 0.16f + 0.56f * Mth.clamp(h.vis[HeliEntity.ROTOR], 0, 1);
        if (e instanceof DroneEntity) return e.getBbWidth() > 2.4 ? 0.5f : 0.32f;
        return 0.5f;
    }
    /** Blocks a tick, also for things that never tell the game how fast they are. */
    public static Vec3 going(Entity e) { Vec3 m = e.getDeltaMovement(), d = e.position().subtract(e.xo, e.yo, e.zo); return d.lengthSqr() > m.lengthSqr() ? d : m; }
    private static boolean flaring(Entity e) { return e instanceof HeliEntity h ? h.vis[HeliEntity.DECOY] > 0 : e instanceof DroneEntity d && d.vis[DroneEntity.DECOY] > 0; }
    private static java.util.Set<net.minecraft.world.level.block.Block> nets;
    /** Is a camouflage net stretched over it? */
    private static boolean netted(Level l, Entity e) {
        if (nets == null) { var s = new java.util.HashSet<net.minecraft.world.level.block.Block>(); for (var k : net.minecraft.core.registries.BuiltInRegistries.BLOCK.entrySet()) if (k.getKey().identifier().getPath().startsWith("camo_net")) s.add(k.getValue()); nets = s; }
        var p = net.minecraft.core.BlockPos.containing(e.getX(), e.getY() + e.getBbHeight(), e.getZ()).mutable(); for (int i = 0; i < 8; i++) { if (nets.contains(l.getBlockState(p).getBlock())) return true; p.move(0, 1, 0); } return false;
    }
    /** Does it stand before the sun? */
    static boolean sun(Level l, Vec3 d) {
        if (l.dimension() != Level.OVERWORLD || l.isRaining()) return false; long t = Math.floorMod(l.getDayTime(), 24000L); if (t > 12800 && t < 23200) return false;
        double f = Mth.frac(t / 24000.0 - 0.25), a = (f * 2 + 0.5 - Math.cos(f * Math.PI) / 2) / 3 * Math.PI * 2; return -Math.sin(a) * d.x + Math.cos(a) * d.y > 0.9925;
    }
}
