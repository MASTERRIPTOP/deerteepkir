package com.monolith.f35b.entity;

import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.Ahead;
import com.monolith.f35b.physics.AutoFlight;
import com.monolith.f35b.physics.FlightModel;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The far end of a runway. A heavy machine needs a kilometre to get off the ground, and no player is shown that much land: his autopilot
 * sees a hundred blocks of meadow and cannot know that the sea begins behind them. The server can: it brings in the strip the machine is
 * going to run along, looks at it with the autopilot's own eye, and says how much of it is clear.
 */
public final class Runs {
    private static final class Job { ServerLevel l; ServerPlayer p; AircraftEntity jet; double x, z, dx, dz, need, half; int age, kind; final Set<ChunkPos> land = new LinkedHashSet<>(); }
    private static final List<Job> JOBS = new ArrayList<>();

    public static void init() { ServerTickEvents.END_SERVER_TICK.register(Runs::tick); }

    /** @param p who is to be told, or null when the machine flies itself and is told directly */
    public static void ask(ServerPlayer p, AircraftEntity jet, double x, double z, double dx, double dz, double need, double half) { ask(p, jet, x, z, dx, dz, need, half, 0); }
    /** @param kind 0 the run before take-off, 1 the strip a landing ends on: the answer goes to the one that asked */
    public static void ask(ServerPlayer p, AircraftEntity jet, double x, double z, double dx, double dz, double need, double half, int kind) {
        if (!(jet.level() instanceof ServerLevel l) || !Double.isFinite(x + z + dx + dz + need + half)) return;
        double len = Math.hypot(dx, dz); if (len < 0.5) return;
        JOBS.removeIf(j -> j.jet == jet);
        if (JOBS.size() > 24) return;
        Job j = new Job(); j.kind = kind; j.l = l; j.p = p; j.jet = jet; j.x = x; j.z = z; j.dx = dx / len; j.dz = dz / len; j.need = Math.max(60, Math.min(1500, need)); j.half = Math.max(2, Math.min(60, half));
        double most = j.need * 1.35 + 60;
        for (double d = 0; d <= most + 8; d += 8) for (double o = -j.half - 4; o <= j.half + 4; o += 8) j.land.add(new ChunkPos(BlockPos.containing(x + j.dx * d - j.dz * o, 0, z + j.dz * d + j.dx * o)));
        for (ChunkPos c : j.land) l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, c, 0);
        JOBS.add(j);
    }

    private static FlightModel.Ground ground(ServerLevel l) {
        return new FlightModel.Ground() {
            @Override public double surfaceY(double x, double z) { return Ahead.there(l, x, z) ? l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)) : -1e9; }
            @Override public boolean water(double x, double z) { if (!Ahead.there(l, x, z)) return false; int bx = (int) Math.floor(x), bz = (int) Math.floor(z); return !l.getFluidState(new BlockPos(bx, l.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) - 1, bz)).isEmpty(); }
        };
    }

    private static void tick(MinecraftServer s) {
        for (Iterator<Job> it = JOBS.iterator(); it.hasNext(); ) {
            Job j = it.next(); j.age++;
            boolean all = true; for (ChunkPos c : j.land) if (j.l.getChunkSource().getChunkNow(c.x, c.z) == null) { all = false; break; }
            if (!all && j.age < 500 && !j.jet.isRemoved()) { if (j.age % 100 == 0) for (ChunkPos c : j.land) j.l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, c, 0); continue; }
            it.remove();
            double clear = j.jet.isRemoved() ? 0 : AutoFlight.clear(ground(j.l), j.x, j.z, j.dx, j.dz, j.half, j.need * 1.35 + 60);
            for (ChunkPos c : j.land) j.l.getChunkSource().removeTicketWithRadius(TicketType.PORTAL, c, 0);
            if (j.jet.isRemoved()) continue;
            if (j.p == null) { if (j.kind == 1) j.jet.auto.landAnswer(clear); else j.jet.auto.answer(clear); }
            else if (!j.p.hasDisconnected() && j.jet.getControllingPassenger() == j.p) ServerPlayNetworking.send(j.p, new ModNetwork.RunSay(j.jet.getId(), (float) clear, j.kind));
        }
    }
    private Runs() { }
}
