package com.monolith.f35b.net;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Follow;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Solid;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Where everything that is driven goes, told to everybody who sees it. A driver's own game moves his machine and says so twenty times a second; every one of
 * these words is passed on the moment it comes and with its number, instead of what happened to be the last one when the server's own tick was over. The others
 * lay them out in time again, see {@link Follow}. What the server moves itself goes the same way with the server's own clock.
 */
public final class Tracks {
    /** One place on the way. @param far counted by a driver's game, not by the server */
    public record Track(int id, boolean far, int stamp, double x, double y, double z, Quat q) implements CustomPacketPayload {
        public static final Type<Track> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MonolithF35B.MODID, "track"));
        public static final StreamCodec<FriendlyByteBuf, Track> CODEC = StreamCodec.of((b, t) -> {
            b.writeVarInt(t.id); b.writeBoolean(t.far); b.writeVarInt(t.stamp); b.writeDouble(t.x); b.writeDouble(t.y); b.writeDouble(t.z);
            b.writeShort((short) Math.round(t.q.x * 32767)); b.writeShort((short) Math.round(t.q.y * 32767)); b.writeShort((short) Math.round(t.q.z * 32767)); b.writeShort((short) Math.round(t.q.w * 32767));
        }, b -> new Track(b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), new Quat(b.readShort() / 32767.0, b.readShort() / 32767.0, b.readShort() / 32767.0, b.readShort() / 32767.0).normalize()));
        @Override public Type<Track> type() { return TYPE; }
        public boolean sane() { return Double.isFinite(x + y + z) && q.finite(); }
    }
    /** The driver's game and the server have lost each other: here it stands. */
    public record Put(int id, double x, double y, double z) implements CustomPacketPayload {
        public static final Type<Put> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MonolithF35B.MODID, "put"));
        public static final StreamCodec<FriendlyByteBuf, Put> CODEC = StreamCodec.of((b, t) -> { b.writeVarInt(t.id); b.writeDouble(t.x); b.writeDouble(t.y); b.writeDouble(t.z); }, b -> new Put(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble()));
        @Override public Type<Put> type() { return TYPE; }
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Track.TYPE, Track.CODEC);
        PayloadTypeRegistry.playS2C().register(Put.TYPE, Put.CODEC);
        ServerTickEvents.END_WORLD_TICK.register(l -> { for (Heavy h : Solid.all(l)) { Entity e = h.self(); if (!e.isRemoved() && e.level() == l) step(e, h.solid().follow, h.lies(), h.here() && !h.solid().lashed()); } });
    }

    private static Follow of(Entity e) { return e instanceof Follow.Seen s ? s.follow() : null; }

    /** A driver's word is too far from where the server knows his machine. A few such words are on the way after it has been put somewhere else; if it goes on, the driver is put back. */
    public static boolean far(ServerPlayer by, Entity e, double x, double y, double z, double most) {
        Follow f = of(e);
        x = com.monolith.f35b.entity.Lap.near(x, e.getX()); z = com.monolith.f35b.entity.Lap.near(z, e.getZ());                  // said before it went past the edge of the world
        if (e.distanceToSqr(x, y, z) <= most * most) { if (f != null) f.refused = 0; return false; }
        if (f != null && ++f.refused % 24 == 0 && ServerPlayNetworking.canSend(by, Put.TYPE)) ServerPlayNetworking.send(by, new Put(e.getId(), e.getX(), e.getY(), e.getZ()));
        return true;
    }

    /** A driver's word has been taken: he sits where his machine is, his land goes along, and the others are told. */
    public static void told(ServerPlayer by, Entity e) {
        if (e.hasPassenger(by)) e.positionRider(by);
        by.level().getChunkSource().move(by);
        Follow f = of(e);
        if (f == null) return;
        f.stamp++;
        send(e, f, ((Follow.Seen) e).lies(), true, f.stamp, by);
    }

    /** End of a tick: what the server has moved itself. */
    public static void step(Entity e, Follow f, Quat q, boolean here) { if (here && e.level() instanceof ServerLevel l) send(e, f, q, false, (int) (l.getGameTime() & 0x3fffffff), null); }

    private static void send(Entity e, Follow f, Quat q, boolean far, int stamp, ServerPlayer by) {
        V3 at = new V3(e.getX(), e.getY(), e.getZ());
        boolean same = f.told != null && f.told.sub(at).lenSq() < 1e-7 && Math.abs(f.toldQ.x - q.x) + Math.abs(f.toldQ.y - q.y) + Math.abs(f.toldQ.z - q.z) + Math.abs(f.toldQ.w - q.w) < 1e-4;
        f.still = same ? f.still + 1 : 0;
        if (f.told == null && !far) { f.told = at; f.toldQ = q; f.still = 99; return; }                    // has only just been met: it stands
        if (f.still > 4 && (!far || f.still % 10 != 0)) return;                                          // stands still: a word now and then is enough
        f.told = at; f.toldQ = q;
        Track t = null;
        for (ServerPlayer p : PlayerLookup.tracking(e)) if (p != by && ServerPlayNetworking.canSend(p, Track.TYPE)) { if (t == null) t = new Track(e.getId(), far, stamp, at.x, at.y, at.z, q); ServerPlayNetworking.send(p, t); }
    }
    private Tracks() { }
}
