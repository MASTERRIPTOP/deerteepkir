package com.monolith.f35b.entity;

import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a working jammer does to the air around it, whichever machine carries it. */
public final class Jammer {
    /** How long a drone keeps up against {@link DroneEntity#jam}: at point-blank range about a second and a half, at the edge a dozen. */
    public static double dose(double far, boolean seen) { return (0.018 + 0.036 * (1 - far)) * (seen ? 1 : 0.4); }

    /**
     * One tick of radiation.
     * @param dir   middle of the beam, null for all round   @param cos  half width of the beam as a cosine
     * @param power 1 for the long beam; the short-range stations have to be quicker, or the drone is through before it falls
     * @param mine  side of the crew, spared by {@code foreign}
     * @return drones brought down in this tick
     */
    public static int emit(ServerLevel sl, Entity by, Vec3 from, double reach, Vec3 dir, double cos, double power, String mine, boolean foreign) {
        int down = 0; if (by.tickCount % 10 == 0) for (ServerPlayer p : sl.players()) { Vec3 to = p.position().subtract(from); double d = to.length(); if (d < reach && (dir == null || d < 6 || to.dot(dir) > cos * d) && p.getRootVehicle() != by && !com.monolith.f35b.os.Voice.friend(p, by)) com.monolith.f35b.os.Voice.jam(p); }
        for (Entity e : sl.getEntities(by, new AABB(from, from).inflate(reach), e -> e instanceof DroneEntity || e instanceof ShellEntity || e instanceof RigEntity)) {
            Vec3 to = e.position().subtract(from);
            double d = to.length();
            if (d > reach || dir != null && d > 6 && to.dot(dir) < cos * d) continue;
            if (e instanceof DroneEntity t) {
                if (!t.flying() || t.dud || foreign && mine != null && mine.equals(t.side()) || com.monolith.f35b.space.Orbit.linked(t.side())) continue;
                double dose = power * dose(d / reach, Posts.sees(sl, by, from, e.position()));
                t.jam(by, dose);
                if (t.dud) down++;
                else if (t.getControllingPassenger() instanceof ServerPlayer p && t.tickCount % 4 == 0) noise(p, t.strain());
            } else {
                String side = e instanceof ShellEntity s ? Sides.of(s.vehicle()) : Sides.of(e);
                if (side == null || side.equals(mine)) continue;                          // friendly missiles and radars know its codes
                if (e instanceof ShellEntity s) { if (s.byRadio() && by.tickCount % 10 == 0 && s.getRandom().nextDouble() < 0.35) s.blind(); }
                else if (((RigEntity) e).spec.sam && e.getFirstPassenger() instanceof ServerPlayer p && by.tickCount % 4 == 0) noise(p, 1 - 0.6 * d / reach);
            }
        }
        return down;
    }

    private static void noise(ServerPlayer p, double level) { ServerPlayNetworking.send(p, new ModNetwork.Noise((float) Math.max(0, Math.min(1, level)))); }

    /** The drone closest to the emitter, or null. */
    public static DroneEntity nearest(ServerLevel sl, Entity by, double reach, String mine, boolean foreign) {
        DroneEntity best = null; double near = reach * reach;
        for (DroneEntity t : sl.getEntitiesOfClass(DroneEntity.class, new AABB(by.position(), by.position()).inflate(reach), t -> t.flying() && !t.dud && !(foreign && mine != null && mine.equals(t.side())))) {
            double d = t.distanceToSqr(by);
            if (d < near) { near = d; best = t; }
        }
        return best;
    }

    private Jammer() { }
}
