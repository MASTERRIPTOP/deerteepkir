package com.monolith.f35b.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

/** A launcher that can be tied to a pocket computer: it gets a point on the map and does the rest by itself. */
public interface Remote {
    /** What it has been told to do. */
    final class Mission {
        public final UUID by; public final int x, z, rounds, kind; public int ticks; public boolean fired;
        public Mission(UUID by, int x, int z, int rounds, int kind) { this.by = by; this.x = x; this.z = z; this.rounds = rounds; this.kind = kind; }
    }
    int REST = 0, READY = 1, FIRING = 2;
    /** Not every vehicle of a kind can do it. */
    boolean remote();
    Mission mission();
    void mission(Mission m);
    int remoteMin();
    int remoteMax();
    int remoteRounds();
    /** So many rockets go for one round of the order: a Grad fires them by eights. */
    default int remoteVolley() { return 1; }
    /** The whole pack of a salvo: for a launcher all it has aboard, for a howitzer one burst. An order for {@link #PACK} rounds means just that. */
    default int remotePack() { return remoteRounds(); }
    int PACK = 40;
    double remoteReload();
    /** From 0 to 1, how far it is with standing up or turning. */
    float remoteProgress();
    /** Seconds from the launch to the first hit. */
    double remoteFlight(double range);
    default int remoteStage() { Mission m = mission(); return m == null ? REST : m.fired ? FIRING : READY; }

    /** Nobody has to stand beside it. */
    static void awake(Entity e) { if (e.level() instanceof ServerLevel sl && e.tickCount % 40 == 0) awake(sl, e.getX(), e.getZ()); }
    static void awake(ServerLevel sl, double x, double z) { sl.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(net.minecraft.core.BlockPos.containing(x, 0, z)), 3); }
}
