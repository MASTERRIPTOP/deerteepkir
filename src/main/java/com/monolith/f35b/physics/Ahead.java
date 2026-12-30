package com.monolith.f35b.physics;

import com.monolith.f35b.entity.Lap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * The country in front of something fast. A server needs time to make and send the land, and a jet crosses all that a player is shown in a
 * second or two: flown at full speed it leaves the land behind, flies over nothing, and whoever gets out there falls through the ground that
 * has not come yet. So the side that flies looks along its course: while the land ahead is there, nothing changes; as the edge of it comes
 * near, the machine makes less and less of its way through the world, and at the edge it waits. Only the way is cut, the air about the wings
 * stays as fast as it was, so nothing stalls or falls. The server, for its part, wakes the land ahead before the machine gets there.
 */
public final class Ahead {
    /** Metres of loaded land ahead at which the way is cut to nothing, and from which it is whole again. */
    public static final double NEAR = 16, FAR = 104;
    /** How far land is ever shown to this player, in blocks: the client writes its own setting and the server's here. Nobody is slowed for land he would never be sent. */
    public static volatile double reach = 192;

    /**
     * @param vx,vz speed through the world, blocks a second
     * @param was   what this returned a tick ago
     * @return the part of its way the machine may make this tick, 0..1
     */
    public static double ready(Level l, double x, double z, double vx, double vz, double was) {
        double sp = Math.hypot(vx, vz);
        if (sp < 8 && there(l, x, z)) return Math.min(1, was + 0.05);
        double dx = sp < 1e-6 ? 0 : vx / sp, dz = sp < 1e-6 ? 0 : vz / sp, far = Math.max(NEAR + 8, Math.min(FAR, reach - 24)), free = far;      // the outermost ring is the last to come and the first to go
        for (double d = 0; d < far; d += 8) if (!there(l, x + dx * d, z + dz * d)) { free = d; break; }
        if (free > NEAR && Lap.fresh()) free = far;                // has just gone past the edge of the world: the rest of the land is on its way
        double goal = Mth.clamp((free - NEAR) / (far - NEAR), 0, 1);
        if (free <= NEAR) return 0;                                                         // at the edge it stops there and then: this is the way through the world only, nobody is thrown forward
        return goal < was ? Math.max(goal, was - 0.12) : Math.min(goal, was + 0.02);
    }

    /**
     * The same for what rolls: it is slower, so it goes on until the land really ends a little way ahead, and there it waits instead of driving off the edge
     * and falling under the world.
     */
    public static double road(Level l, double x, double z, double vx, double vz, double was) {
        if (!l.isClientSide()) return 1;
        double sp = Math.hypot(vx, vz), dx = sp < 1e-6 ? 0 : vx / sp, dz = sp < 1e-6 ? 0 : vz / sp, far = 14 + Math.min(34, sp * 0.9), free = far;
        if (!there(l, x, z)) return 0;
        for (double d = 4; d < far; d += 6) if (!there(l, x + dx * d, z + dz * d)) { free = d; break; }
        if (free > 9 && Lap.fresh()) free = far;
        double goal = Mth.clamp((free - 9) / (far - 9), 0, 1);
        return goal < was ? Math.max(goal, was - 0.2) : Math.min(goal, was + 0.05);
    }

    /** Whether this side has the land at that place. A client's world says yes to everything when asked itself, so the store of its chunks is asked. */
    public static boolean there(Level l, double x, double z) { return l.getChunkSource().hasChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4); }

    /** The server makes the land in front of a fast machine before it is there: three patches along its course, renewed twice a second. */
    public static void wake(Entity e, double vx, double vz) {
        if (!(e.level() instanceof ServerLevel l) || e.tickCount % 10 != 0) return;
        double sp = Math.hypot(vx, vz);
        if (sp < 25) return;
        for (int i = 1; i <= 3; i++) {
            double d = Math.min(sp * 1.6 * i, 150.0 * i);
            l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(BlockPos.containing(Lap.home(l, e.getX() + vx / sp * d), 0, Lap.home(l, e.getZ() + vz / sp * d))), 3);
        }
    }
    private Ahead() { }
}
