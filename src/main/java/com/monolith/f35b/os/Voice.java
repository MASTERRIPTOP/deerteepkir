package com.monolith.f35b.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.war.War;
import com.monolith.f35b.entity.MonolithVehicle;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Voices, carried by the connection of the game itself, so that no port has to be opened anywhere. Near ones are heard from where the speaker stands; the radio goes to everybody on the frequency, or to the whole country, who has a pocket computer.
 * The server only passes them on: nothing is kept.
 */
public final class Voice {
    public static final int NEAR = 0, WHISPER = 1, SHOUT = 2, RADIO = 3, COUNTRY = 4, SELF = 5, /* the intercom of a vehicle */ CREW = 6, /* a flag: jammed */ NOISE = 16, /* a flag for those who stand beside him: he speaks into a radio */ HANDSET = 32;
    /** Goes over a wire or the air and not from where the speaker stands. */
    public static boolean wired(int mode) { return mode == RADIO || mode == COUNTRY || mode == CREW; }
    /** Metres: spoken, whispered, shouted. */
    public static final int[] REACH = {36, 9, 80};
    /** @param mode how it is meant @param n number of the packet @param a pieces of twenty milliseconds, each with its length in two bytes before it; empty when he has finished */
    public record Up(int mode, int n, byte[] a) implements CustomPacketPayload {
        public static final Type<Up> TYPE = new Type<>(MonolithF35B.id("voice_up"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Up> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Up::mode, ByteBufCodecs.VAR_INT, Up::n, ByteBufCodecs.byteArray(1400), Up::a, Up::new);
        @Override public Type<Up> type() { return TYPE; }
    }
    public record Down(UUID who, String name, int mode, int n, byte[] a) implements CustomPacketPayload {
        public static final Type<Down> TYPE = new Type<>(MonolithF35B.id("voice_down"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Down> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Down::who, ByteBufCodecs.stringUtf8(32), Down::name, ByteBufCodecs.VAR_INT, Down::mode, ByteBufCodecs.VAR_INT, Down::n, ByteBufCodecs.byteArray(1400), Down::a, Down::new);
        @Override public Type<Down> type() { return TYPE; }
    }

    /** Those who want to hear nothing; how much everybody has sent lately; who may not speak, and until when. */
    private static final Set<UUID> DEAF = new HashSet<>();
    private static final Map<ServerPlayer, double[]> RATE = new WeakHashMap<>();
    public static final Map<String, Long> MUTED = new HashMap<>();
    static void init() {
        PayloadTypeRegistry.playC2S().register(Up.TYPE, Up.CODEC); PayloadTypeRegistry.playS2C().register(Down.TYPE, Down.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Up.TYPE, (u, ctx) -> pass(ctx.player(), u));
    }
    /** Under a jammer the radio only crackles. */
    private static final Map<UUID, Long> JAMMED = new HashMap<>();
    public static void jam(ServerPlayer p) { JAMMED.put(p.getUUID(), System.currentTimeMillis() + 1500); }
    private static boolean noisy(ServerPlayer p) { return JAMMED.getOrDefault(p.getUUID(), 0L) > System.currentTimeMillis(); }
    /** A jammer covers him right now: nothing he sends by radio gets through. */
    public static boolean jammed(ServerPlayer p) { return noisy(p); }
    /** The country of the crew does not suffer from its own jammer. */
    public static boolean friend(ServerPlayer p, net.minecraft.world.entity.Entity by) { String s = War.side(p); if (s.isEmpty()) return false; for (var q : by.getPassengers()) if (q instanceof ServerPlayer o && War.side(o).equals(s)) return true; return false; }
    static void deaf(ServerPlayer p, boolean on) { if (on) DEAF.add(p.getUUID()); else DEAF.remove(p.getUUID()); }
    private static void send(ServerPlayer to, ServerPlayer from, int mode, Up u) { if (!DEAF.contains(to.getUUID()) && ServerPlayNetworking.canSend(to, Down.TYPE)) ServerPlayNetworking.send(to, new Down(from.getUUID(), from.getGameProfile().name(), mode, u.n, u.a)); }
    private static void pass(ServerPlayer p, Up u) {
        if (!com.monolith.f35b.war.Conf.main.voice || (p.isSpectator() || !p.isAlive()) && u.mode != SELF) return; long now = System.currentTimeMillis(); double[] r = RATE.computeIfAbsent(p, k -> new double[]{40, now}); r[0] = Math.min(40, r[0] + (now - r[1]) * 0.034); r[1] = now; if (r[0] < 1) return; r[0]--;                       // thirty-four packets a second and a little in store
        Long m = MUTED.get(p.getGameProfile().name().toLowerCase(java.util.Locale.ROOT)); if (m != null) { if (m == 0 || m > now) { if (u.n % 50 == 1) OsServer.note(p, "Тебе запретили говорить", "You have been muted"); return; } MUTED.remove(p.getGameProfile().name().toLowerCase(java.util.Locale.ROOT)); }
        if (u.mode == SELF) { send(p, p, SELF, u); return; }
        if ((u.mode == RADIO || u.mode == COUNTRY) && !com.monolith.f35b.act.Captive.bound(p)) {                          // tied hands hold no radio: only those beside him hear him
            if (!OsServer.linked(p)) return; boolean noise = noisy(p); var to = u.mode == COUNTRY ? War.citizens(War.side(p)) : OsServer.mates(OsServer.freq(p));
            var by = near(p, u, NEAR, HANDSET); for (ServerPlayer o : to) if (o != p && !by.contains(o.getUUID()) && OsServer.linked(o)) send(o, p, u.mode | (noise || noisy(o) ? NOISE : 0), u);                      // whoever stands beside him hears him all the same, and only once
        } else near(p, u, u.mode == WHISPER || u.mode == SHOUT ? u.mode : NEAR, 0);
    }
    /** Out of a closed machine little is heard; those inside it have the intercom. Returns who has got it. */
    private static Set<UUID> near(ServerPlayer p, Up u, int mode, int flag) {
        Set<UUID> got = new HashSet<>(); var car = p.getRootVehicle() instanceof MonolithVehicle v ? v : null; double r = (double) REACH[mode] * REACH[mode] * (car == null ? 1 : 0.16);
        for (ServerPlayer o : p.level().players()) { if (o == p) continue; boolean crew = car != null && o.getRootVehicle() == car; if (!crew && o.distanceToSqr(p) >= r) continue; send(o, p, (crew ? CREW : mode) | flag, u); got.add(o.getUUID()); }
        return got;
    }
    private Voice() { }
}
