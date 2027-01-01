package com.monolith.f35b.entity;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Nobody is left inside the ground. A machine is flown and driven by its crew's own game, and where the land had not come from the server yet
 * that game saw nothing to hit: the machine went through the hillside, and whoever got out of it there, or fell out of the sky there, stood
 * buried and could not move. For a few seconds after leaving a machine or a long fall a player who is buried is put on the nearest free
 * ground. Somebody buried under sand that fell on him did not fall and did not ride, so this is no way out of a cave-in.
 */
public final class Free {
    private static final Map<UUID, Integer> WATCH = new HashMap<>();
    private static final int LONG = 20;                                  // looks of five ticks: five seconds
    /** How many players have been put back on the ground: for the trials. */
    public static int saved;

    public static void init() { ServerTickEvents.END_SERVER_TICK.register(Free::tick); }

    private static void tick(MinecraftServer s) {
        if (s.getTickCount() % 5 != 0) return;
        if (WATCH.size() > 400) WATCH.clear();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            UUID id = p.getUUID();
            if (p.isSpectator() || !p.isAlive() || p.isSleeping()) { WATCH.remove(id); continue; }
            if (p.getVehicle() instanceof MonolithVehicle || p.fallDistance > 6 || !p.onGround() && p.getDeltaMovement().y < -0.9) { WATCH.put(id, LONG); continue; }
            Integer left = WATCH.get(id);
            if (left == null) continue;
            if (left <= 0) { WATCH.remove(id); continue; }
            WATCH.put(id, left - 1);
            if (p.isPassenger() || !buried(p)) continue;
            Vec3 to = out(p);
            if (to == null) continue;
            p.connection.teleport(to.x, to.y, to.z, p.getYRot(), p.getXRot());
            p.setDeltaMovement(Vec3.ZERO); p.fallDistance = 0;
            WATCH.remove(id); saved++;
        }
    }

    /** Head and feet both in something solid: not a man who has only brushed a wall. */
    public static boolean buried(ServerPlayer p) {
        ServerLevel l = (ServerLevel) p.level();
        AABB b = p.getBoundingBox().deflate(0.12, 0.02, 0.12);
        return p.isInWall() && !l.noCollision(p, b) && !l.noCollision(p, new AABB(b.minX, b.minY, b.minZ, b.maxX, b.minY + 0.5, b.maxZ));
    }

    /** The nearest place where he can stand: above him first, then beside him, at last the open ground over his head. */
    public static Vec3 out(ServerPlayer p) {
        ServerLevel l = (ServerLevel) p.level();
        AABB b = p.getBoundingBox();
        double x = p.getX(), y = p.getY(), z = p.getZ();
        Vec3 best = null; double near = 1e9;
        for (int r = 0; r <= 2; r++) for (int ox = -r; ox <= r; ox++) for (int oz = -r; oz <= r; oz++) {
            if (Math.max(Math.abs(ox), Math.abs(oz)) != r) continue;
            for (int oy = 0; oy <= 72; oy++) {
                double ny = Math.floor(y) + oy + 0.01, d = oy + 3 * Math.hypot(ox, oz);
                if (d >= near) break;
                if (ny + b.getYsize() > l.getMaxY()) break;
                AABB at = b.move(Math.floor(x) + 0.5 + ox - x, ny - y, Math.floor(z) + 0.5 + oz - z);
                if (!l.noCollision(p, at)) continue;
                boolean floor = !l.noCollision(p, at.move(0, -0.6, 0)), water = !l.getFluidState(BlockPos.containing(at.minX + 0.3, at.minY - 0.3, at.minZ + 0.3)).isEmpty();
                if (!floor && !water) continue;                                                          // nothing to stand on there and nothing to swim in
                best = new Vec3(Math.floor(x) + 0.5 + ox, ny, Math.floor(z) + 0.5 + oz); near = d;
                break;
            }
        }
        if (best != null) return best;
        int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        return top > y ? new Vec3(Math.floor(x) + 0.5, top + 0.01, Math.floor(z) + 0.5) : null;
    }
    /**
     * Where somebody who leaves a machine is really put. The machine names a place, most often the ground beside it; but where the land has
     * not come yet there is no ground to find, and the place it names is the bottom of the world. So a place in land that is not there, in
     * something solid, or under the world is not taken: he is left beside the machine at its own height, or on top of it.
     * @return the place, and it is always one a man can be in
     */
    public static Vec3 place(net.minecraft.world.entity.LivingEntity who, net.minecraft.world.entity.Entity v, Vec3 to) {
        if (v instanceof Heavy heavy) { Vec3 steel = Deck.beside(heavy, to); if (steel != null) return steel; }
        net.minecraft.world.level.Level l = v.level();
        double w = who.getBbWidth() / 2, h = who.getBbHeight();
        java.util.function.Function<Vec3, AABB> box = q -> new AABB(q.x - w, q.y, q.z - w, q.x + w, q.y + h, q.z + w).deflate(1e-3);
        java.util.function.Predicate<Vec3> known = q -> com.monolith.f35b.physics.Ahead.there(l, q.x, q.z);
        if (to != null && Double.isFinite(to.x + to.y + to.z) && known.test(to) && to.y > l.getMinY() + 1) {
            if (l.noBlockCollision(who, box.apply(to))) return to;                               // blocks only: a deck or a hold is no wall
            for (double up = 0.5; up <= 4; up += 0.5) if (l.noBlockCollision(who, box.apply(to.add(0, up, 0)))) return to.add(0, up, 0);
        }
        double x = to == null || !Double.isFinite(to.x + to.z) ? v.getX() : to.x, z = to == null || !Double.isFinite(to.x + to.z) ? v.getZ() : to.z;
        Vec3 by = new Vec3(x, Math.max(v.getY() + 0.3, l.getMinY() + 2), z);
        if (!known.test(by) || l.noBlockCollision(who, box.apply(by))) return by;
        return new Vec3(v.getX(), Math.max(v.getBoundingBox().maxY + 0.2, l.getMinY() + 2), v.getZ());
    }
    private Free() { }
}
