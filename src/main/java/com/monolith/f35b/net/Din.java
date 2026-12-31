package com.monolith.f35b.net;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.BradleyEntity;
import com.monolith.f35b.entity.CenturionEntity;
import com.monolith.f35b.entity.DestroyerEntity;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.JetEntity;
import com.monolith.f35b.entity.JetKind;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.RaskolEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What is heard of machines that the game of the one who listens does not know of. A game is told of things as far as it draws the land, ten chunks or so;
 * a jet is heard for a mile and a tank's gun for a kilometre. Of engines the server says every eight ticks where they are and how hard they work,
 * of a shot that it was fired. Whoever sees the machine hears it from the machine itself and is told nothing here.
 */
public final class Din {
    private Din() { }
    public static final int JET = 0, PROPS = 1, ROTOR = 2, WING = 3, PISTON = 4, SMALL = 5, TURBO = 6, EVERY = 8, MOST = 12;
    /** How far each of them is told of. */
    private static final double[] FAR = {1650, 900, 900, 1650, 780, 720, 1150};

    /** v in blocks a tick; loud and tone of 255. */
    public record One(int id, int kind, double x, double y, double z, float vx, float vy, float vz, int loud, int tone) { }
    public record Engines(List<One> all) implements CustomPacketPayload {
        public static final Type<Engines> TYPE = new Type<>(MonolithF35B.id("engines"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Engines> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.all.size()); for (One o : p.all) { b.writeVarInt(o.id); b.writeByte(o.kind); b.writeDouble(o.x); b.writeFloat((float) o.y); b.writeDouble(o.z); b.writeFloat(o.vx); b.writeFloat(o.vy); b.writeFloat(o.vz); b.writeByte(o.loud); b.writeByte(o.tone); }
        }, b -> {
            int n = Math.min(64, b.readVarInt()); List<One> l = new ArrayList<>(n); for (int i = 0; i < n; i++) l.add(new One(b.readVarInt(), b.readByte(), b.readDouble(), b.readFloat(), b.readDouble(), b.readFloat(), b.readFloat(), b.readFloat(), b.readUnsignedByte(), b.readUnsignedByte())); return new Engines(l);
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Engines.TYPE, Engines.CODEC);
        ServerTickEvents.END_WORLD_TICK.register(l -> { if (l.getGameTime() % EVERY == 3 && !l.players().isEmpty()) engines(l); });
    }

    private static final Map<ServerLevel, Map<Integer, double[]>> WAS = new WeakHashMap<>();
    /** How hard it works, 0 to 1, and its note; null: it is silent or not heard further than it is seen. */
    private static float[] voice(Entity e) {
        if (e instanceof AircraftEntity a) { float n = a.vis[AircraftEntity.N1], p = Math.max(0, Math.min(1, (n - 0.16f) / 0.6f)); boolean props = a instanceof JetEntity j && j.kind().sound >= JetKind.PISTON; return props ? n < 0.06f ? null : new float[]{((JetEntity) a).kind().sound == JetKind.TURBOPROP ? TURBO : PROPS, 0.45f + 0.55f * p, 0.52f + 0.62f * n} : p < 0.05f ? null : new float[]{JET, Math.min(1, 0.85f * p + 0.3f * a.vis[AircraftEntity.AB]), 0.82f + 0.25f * n}; }
        if (e instanceof HeliEntity h) { float r = h.vis[HeliEntity.ROTOR]; return r < 0.35f ? null : new float[]{ROTOR, Math.min(1, r * (0.45f + 0.55f * Math.min(1, h.vis[HeliEntity.COLL] * 1.3f)) * (float) h.spec().loud), (0.5f + 0.5f * r) * (float) h.spec().tone}; }
        if (e instanceof LunEntity w) { float r = (float) Math.min(1, w.st.vel.len() / 60); return r < 0.05f ? null : new float[]{WING, 0.4f + 0.6f * r, 0.8f + 0.25f * r}; }
        if (e instanceof DroneEntity d) { float p = d.vis[DroneEntity.PROP]; return p < 0.2f || d.spec.electric() || d.spec.copter() ? null : new float[]{d.spec.jet() ? SMALL : PISTON, p, d.spec.jet() ? 1.2f : 0.55f + 0.45f * p}; }
        return null;
    }
    private static void engines(ServerLevel l) {
        Map<Integer, double[]> was = WAS.computeIfAbsent(l, k -> new HashMap<>()), now = new HashMap<>(); List<One> all = new ArrayList<>(); List<Collection<ServerPlayer>> see = new ArrayList<>();
        for (Entity e : l.getAllEntities()) {
            float[] v = voice(e); if (v == null) continue; double[] a = {e.getX(), e.getY() + e.getBbHeight() * 0.4, e.getZ()}, b = was.get(e.getId()); now.put(e.getId(), a);
            float vx = 0, vy = 0, vz = 0; if (b != null && Math.abs(a[0] - b[0]) + Math.abs(a[2] - b[2]) < 60 * EVERY) { vx = (float) (a[0] - b[0]) / EVERY; vy = (float) (a[1] - b[1]) / EVERY; vz = (float) (a[2] - b[2]) / EVERY; }
            all.add(new One(e.getId(), (int) v[0], a[0], a[1], a[2], vx, vy, vz, Math.round(Math.min(1, v[1]) * 255), Math.round(Math.max(0, Math.min(2, v[2])) * 127.5f))); see.add(PlayerLookup.tracking(e));
        }
        WAS.put(l, now); if (all.isEmpty()) return;
        for (ServerPlayer p : l.players()) {
            List<One> mine = new ArrayList<>(); for (int i = 0; i < all.size(); i++) { One o = all.get(i); if (Math.sqrt(p.distanceToSqr(o.x, o.y, o.z)) < FAR[o.kind] && !see.get(i).contains(p)) mine.add(o); }
            if (mine.isEmpty() || !ServerPlayNetworking.canSend(p, Engines.TYPE)) continue;
            if (mine.size() > MOST) { mine.sort(java.util.Comparator.comparingDouble(o -> p.distanceToSqr(o.x, o.y, o.z))); mine = new ArrayList<>(mine.subList(0, MOST)); } ServerPlayNetworking.send(p, new Engines(mine));
        }
    }

    private static final Map<Entity, Long> LAST = new WeakHashMap<>();
    /** The one who fires has told everybody himself. */
    public static boolean told;
    /** A machine has fired: those who do not see it hear the gun. */
    public static void fired(ServerLevel l, Entity by, V3 at, int kind) {
        if (told || !(by instanceof MonolithVehicle) || l.players().isEmpty()) return; SoundEvent s; float vol = 1, tone = 1; int pause = 0;
        switch (kind) {
            case ShellEntity.AP, ShellEntity.HE, ShellEntity.HESH, ShellEntity.AP128 -> { boolean fleet = by instanceof com.monolith.f35b.entity.FleetTank, big = by instanceof RaskolEntity || by instanceof CenturionEntity || by instanceof DestroyerEntity && !fleet; s = big ? MonolithF35B.SND_RASKOL_SHOT : MonolithF35B.SND_TANK_SHOT; tone = fleet ? (float) (1.19 - 0.17 * ((com.monolith.f35b.entity.FleetTank) by).kind().punch) : 0.98f; }
            case ShellEntity.AP152, ShellEntity.HE152 -> { s = MonolithF35B.SND_RASKOL_SHOT; tone = 0.9f; }
            case ShellEntity.MG -> { s = MonolithF35B.SND_TANK_MG; pause = 2; } case ShellEntity.HMG -> { s = MonolithF35B.SND_HMG; pause = 2; }
            case ShellEntity.CANNON -> { if (by instanceof ShipEntity) return; s = by instanceof BradleyEntity || by instanceof TankEntity ? MonolithF35B.SND_BUSHMASTER : MonolithF35B.SND_HELI_CANNON; pause = 2; }
            case ShellEntity.FLAK -> { s = MonolithF35B.SND_HELI_CANNON; tone = 0.82f; pause = 2; } case ShellEntity.SLUG -> s = MonolithF35B.SND_RAIL; case ShellEntity.GAU -> { s = MonolithF35B.SND_GAU8_END; pause = 14; }
            case ShellEntity.ROCKET -> { if (by instanceof AircraftEntity) return; s = MonolithF35B.SND_ROCKET; pause = 2; } case ShellEntity.THERMO, ShellEntity.GMLRS, ShellEntity.ATACMS -> { s = MonolithF35B.SND_LAUNCH; tone = kind == ShellEntity.THERMO ? 1.15f : 0.95f; }
            case ShellEntity.ATGM, ShellEntity.SAM, ShellEntity.SAM4, ShellEntity.TAMIR -> { if (by instanceof AircraftEntity || by instanceof ShipEntity || by instanceof DroneEntity) return; s = MonolithF35B.SND_ATGM; }
            default -> { return; }
        }
        long now = l.getGameTime(); if (pause > 0) { Long was = LAST.get(by); if (was != null && now - was < pause && now >= was) return; LAST.put(by, now); }
        heard(l, by, at, s, vol, tone);
    }
    /** Something of this machine is loud enough to be heard further than it is seen. */
    public static void heard(ServerLevel l, Entity by, V3 at, SoundEvent s, float vol, float tone) {
        float far = s.getRange(vol); Collection<ServerPlayer> see = null; ClientboundSoundPacket word = null;
        for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(at.x, at.y, at.z) > (double) far * far) continue; if (see == null) see = PlayerLookup.tracking(by); if (see.contains(p) || p.getVehicle() == by) continue;
            if (word == null) word = new ClientboundSoundPacket(Holder.direct(s), SoundSource.NEUTRAL, at.x, at.y, at.z, vol, tone * (0.97f + 0.06f * l.random.nextFloat()), l.random.nextLong()); p.connection.send(word);
        }
    }
}
