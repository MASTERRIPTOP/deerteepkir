package com.monolith.world;

import com.monolith.world.core.Geo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.List;

/**
 * The world is a ring both ways. The land is made so that it repeats after 16384 blocks; whoever goes a little past the edge
 * is carried to the same place on the other side, with what he rides and whoever rides with him, his speed and the way he looks unchanged.
 */
public final class Wrap {
    private Wrap() { }
    public static long moved;

    static void tick(MinecraftServer s) {
        ServerLevel l = s.overworld(); if (!Conf.now.wrap || !WorldMod.on(l)) return;
        int m = Conf.now.wrap_margin; int t = s.getTickCount();
        List<Entity> go = null;
        for (ServerPlayer p : l.players()) {
            Entity e = p.getRootVehicle(); if (out(e, m)) { if (go == null) go = new ArrayList<>(); if (!go.contains(e)) go.add(e); }
            else if (t % 20 == 3) ahead(l, e);
        }
        if (t % 10 == 0) for (Entity e : l.getAllEntities()) if (!(e instanceof Player) && e.getVehicle() == null && out(e, m) && !e.hasPassenger(q -> q instanceof Player)) { if (go == null) go = new ArrayList<>(); go.add(e); }
        if (go != null) for (Entity e : go) carry(l, e);
    }
    private static boolean out(Entity e, int m) { double x = e.getX(), z = e.getZ(); return x >= Geo.HALF + m || x < -Geo.HALF - m || z >= Geo.HALF + m || z < -Geo.HALF - m; }
    static double home(double v, int m) { return v >= Geo.HALF + m ? v - Geo.SIZE : v < -Geo.HALF - m ? v + Geo.SIZE : v; }

    static void carry(ServerLevel l, Entity e) {
        int m = Conf.now.wrap_margin; double x = home(e.getX(), m), z = home(e.getZ(), m);
        if (x == e.getX() && z == e.getZ() || e.isRemoved()) return;
        l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4), 3);
        e.teleportTo(l, x, e.getY(), z, Relative.union(Relative.DELTA, Relative.ROTATION), 0f, 0f, false);
        moved++;
    }
    /** The land on the other side is woken before somebody near the edge gets there. */
    private static void ahead(ServerLevel l, Entity e) {
        double x = e.getX(), z = e.getZ(); int near = 288;
        boolean ex = Math.abs(x) > Geo.HALF - near, ez = Math.abs(z) > Geo.HALF - near; if (!ex && !ez) return;
        double mx = ex ? x - Math.signum(x) * Geo.SIZE : x, mz = ez ? z - Math.signum(z) * Geo.SIZE : z;
        if (ex) l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos((int) Math.floor(mx + Math.signum(x) * 64) >> 4, (int) Math.floor(z) >> 4), 5);
        if (ez) l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos((int) Math.floor(x) >> 4, (int) Math.floor(mz + Math.signum(z) * 64) >> 4), 5);
        if (ex && ez) l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos((int) Math.floor(mx) >> 4, (int) Math.floor(mz) >> 4), 4);
    }
}
