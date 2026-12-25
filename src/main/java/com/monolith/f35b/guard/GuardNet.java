package com.monolith.f35b.guard;

import com.monolith.f35b.MonolithF35B;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * How the key travels from a server down to the players on it.
 *
 * <p>At start the server opens its own permit and keeps the key in memory. When a player joins and asks
 * (a {@code Hello} carrying a throw-away public half), the server wraps the key to that one player and
 * sends it back (a {@code Grant}). A server with no permit simply never answers, and those players stay
 * locked — which is the point: only the owner's own server lets people in.</p>
 */
public final class GuardNet {
    private GuardNet() { }

    private static byte[] serverK;          // the key, opened out of this server's permit at start
    private static byte[] serverPermit;      // this server's permit, passed on so a client sees it is approved
    private static java.security.PublicKey ownerPk;

    /** Test only: point the lock at a throw-away owner key, or null to go back to the baked one. */
    public static void testOwnerPub(java.security.PublicKey pk) { ownerPk = pk; }

    /** The owner's public half, baked into the jar, against which every permit is checked. It lives here and not in {@link Guard}: a server has no client classes. */
    public static java.security.PublicKey ownerPub() {
        if (ownerPk == null) {
            try (java.io.InputStream in = GuardNet.class.getResourceAsStream("/assets/monolith_f35b/guard/owner.pub")) {
                ownerPk = GuardCrypto.readSigningPub(in.readAllBytes());
            } catch (Exception e) {
                throw new IllegalStateException("owner.pub missing from the jar", e);
            }
        }
        return ownerPk;
    }

    public record Hello(byte[] eph) implements CustomPacketPayload {
        public static final Type<Hello> TYPE = new Type<>(MonolithF35B.id("guard_hello"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Hello> CODEC =
                StreamCodec.of((b, p) -> b.writeByteArray(p.eph), b -> new Hello(b.readByteArray()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Grant(byte[] blob) implements CustomPacketPayload {
        public static final Type<Grant> TYPE = new Type<>(MonolithF35B.id("guard_grant"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Grant> CODEC =
                StreamCodec.of((b, p) -> b.writeByteArray(p.blob), b -> new Grant(b.readByteArray()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** The folder beside the game where the owner drops the permit files. */
    public static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("monolith"); }

    private static byte[] fileOrNull(Path p) {
        try { return Files.exists(p) ? Files.readAllBytes(p) : null; } catch (Exception e) { return null; }
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(Hello.TYPE, Hello.CODEC);
        PayloadTypeRegistry.playS2C().register(Grant.TYPE, Grant.CODEC);

        ServerLifecycleEvents.SERVER_STARTED.register(s -> loadServerPermit());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { serverK = null; serverPermit = null; });

        // an empty grant: this server has a permit, the key comes as soon as it lets the player in (he may still have to type his password)
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, out, s) -> { if (serverK != null) out.sendPacket(new Grant(new byte[0])); });

        ServerPlayNetworking.registerGlobalReceiver(Hello.TYPE, (hello, ctx) -> {
            if (serverK == null || serverPermit == null) return;                 // this server lets no one in
            try {
                byte[] grant = GuardCrypto.grant(serverK, serverPermit, hello.eph());
                ServerPlayNetworking.send(ctx.player(), new Grant(grant));
            } catch (Exception e) {
                System.out.println("[monolith_f35b] [guard] could not make a grant: " + e);
            }
        });
    }

    private static void loadServerPermit() {
        serverK = null; serverPermit = null;
        byte[] permit = fileOrNull(dir().resolve("server_permit.dat"));
        byte[] priv = fileOrNull(dir().resolve("server_key.dat"));
        if (permit == null || priv == null) {
            System.out.println("[monolith_f35b] [guard] no server permit in config/monolith — content stays locked for players");
            return;
        }
        byte[] k = GuardCrypto.serverKey(permit, priv, ownerPub());
        if (k == null) {
            System.out.println("[monolith_f35b] [guard] server permit present but could not be opened (wrong key file, or not the owner's signature)");
            return;
        }
        serverK = k; serverPermit = permit;
        System.out.println("[monolith_f35b] [guard] server permit loaded — approved players unlock on join");
    }

    /** Used by the in-game test to stand a server up without files on disk. */
    public static void testArm(byte[] k, byte[] permit) { serverK = k; serverPermit = permit; }
    public static boolean armed() { return serverK != null; }
    /** Test only: re-read the permit files from config/monolith, as SERVER_STARTED would. */
    public static void reloadForTest() { loadServerPermit(); }
}
