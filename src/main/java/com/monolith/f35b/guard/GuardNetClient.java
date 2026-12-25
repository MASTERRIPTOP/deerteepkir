package com.monolith.f35b.guard;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The player's side of the lock.
 *
 * <p>At start it looks for the owner's own permit beside the game and, if it is there, unlocks for good —
 * that is how the owner (and anyone he hands the file to) plays, in single player or anywhere. Otherwise,
 * on joining a server it asks for the key; an approved server sends it and the vehicles appear, an
 * unapproved one does not and a short line says so.</p>
 */
public final class GuardNetClient {
    private GuardNetClient() { }

    private static byte[] myEph;             // our throw-away private half, while a handshake is in flight
    private static long askedAt;             // when we asked, to time out the "locked" note
    private static boolean pending, toldOwner;

    public static void registerClient() {
        loadOwnerPermit();

        ClientPlayNetworking.registerGlobalReceiver(GuardNet.Grant.TYPE, (grant, ctx) -> {
            byte[] k = GuardCrypto.takeGrant(grant.blob(), myEph, Guard.ownerPub());
            Minecraft mc = ctx.client();
            mc.execute(() -> {
                pending = false;
                if (k != null) {
                    Guard.giveSessionKey(k);
                    say(mc, "§aMONOLITH: техника разблокирована на этом сервере");
                } else {
                    say(mc, "§cMONOLITH: этот сервер не авторизован — техника закрыта");
                }
            });
        });

        ClientPlayConnectionEvents.JOIN.register((h, sender, mc) -> {
            if (Guard.ownerHeld()) return;                      // the owner carries his own key everywhere
            try {
                byte[][] hello = GuardCrypto.hello();
                myEph = hello[1];
                pending = true;
                askedAt = System.currentTimeMillis();
                ClientPlayNetworking.send(new GuardNet.Hello(hello[0]));
            } catch (Exception ignored) { }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { Guard.dropSessionKey(); pending = false; });

        // if an unapproved server simply never answers, say so once after a few seconds
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (pending && !Guard.open() && System.currentTimeMillis() - askedAt > 4000) {
                pending = false;
                say(mc, "§cMONOLITH: техника закрыта — зайдите на сервер владельца");
            }
        });
    }

    private static void loadOwnerPermit() {
        try {
            Path p = GuardNet.dir().resolve("owner_permit.dat");
            if (!Files.exists(p)) return;
            GuardCrypto.Permit permit = GuardCrypto.openPermit(Files.readAllBytes(p), Guard.ownerPub());
            if (permit != null && permit.owner()) {
                Guard.giveOwnerKey(permit.ownerKey());
                System.out.println("[monolith_f35b] [guard] owner permit accepted — content unlocked");
            } else {
                System.out.println("[monolith_f35b] [guard] owner permit present but not valid");
            }
        } catch (Exception e) {
            System.out.println("[monolith_f35b] [guard] owner permit could not be read: " + e);
        }
    }

    private static void say(Minecraft mc, String msg) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(msg), false);
    }
}
