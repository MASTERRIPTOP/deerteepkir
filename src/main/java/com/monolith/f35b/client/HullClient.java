package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Doors;
import com.monolith.f35b.entity.Matter;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.monolith.f35b.client.TankHud.*;

/** A player on foot next to a machine: what his hand would do there, and how he climbs up its side. */
public final class HullClient {
    /** What the crosshair rests on within reach, or null. */
    public static Matter.Hit aim;
    public static Doors.Act act;
    private static int wait, left;
    private static net.minecraft.world.entity.Entity seat;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(HullClient::tick);
        HudElementRegistry.addLast(MonolithF35B.id("hull_hud"), (g, dt) -> {
            var mc = Minecraft.getInstance();
            if (act == null || mc.player == null || mc.screen != null || mc.options.hideGui) return;
            Component c = switch (act.what()) {
                case Doors.SEAT -> t("seat", mc.options.keyUse.getTranslatedKeyMessage());
                case Doors.FULL -> t("full");
                case Doors.FAR -> t("far", act.n());
                case Doors.RAMP -> t(act.n() == 0 ? "ramp_open" : "ramp_close", mc.options.keyUse.getTranslatedKeyMessage());
                case Doors.LADDER -> t("ladder", mc.options.keyUse.getTranslatedKeyMessage());
                default -> null;
            };
            if (c == null) return;
            int x = g.guiWidth() / 2, y = g.guiHeight() / 2 + 12;
            text(g, x - mc.font.width(c) / 2, y, c, act.what() == Doors.FAR || act.what() == Doors.FULL ? AMBER : 0xFFFFFFFF);
            Component n = aim == null ? null : aim.h().self().getName();
            if (n != null) text(g, x - mc.font.width(n) / 2, y + 11, n, DIM);
        });
    }
    private static Component t(String k, Object... a) { return Component.translatable("hud.monolith_f35b.hull_" + k, a); }

    private static void tick(Minecraft mc) {
        if (wait > 0) wait--;
        aim = null; act = null;
        Matter.climbing = false;
        var p = mc.player;
        if (p != null) {
            if (p.getVehicle() != null) { seat = p.getVehicle(); left = 4; }
            else if (seat != null && !seat.isRemoved() && seat.level() == p.level() && seat instanceof com.monolith.f35b.entity.Heavy h && left > 0) {      // out of the seat: into the hold, on the deck, or beside it, but never into the armour
                left--;
                Vec3 at = Doors.leave(h);
                if (at != null ? p.position().distanceTo(at) > 1.5 && left > 0 : Matter.stuck(p)) {
                    Vec3 to = at != null ? at : seat.getDismountLocationForPassenger(p);
                    p.setPos(to.x, to.y, to.z);
                    p.setOldPosAndRot();
                    p.setDeltaMovement(Vec3.ZERO);
                }
            } else seat = null;
        }
        if (p == null || mc.level == null || p.isPassenger() || p.isSpectator()) return;
        Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(Doors.REACH));
        Matter.Hit h = Matter.ray(mc.level, eye, to, null);
        if (h != null) {
            double d = h.where().distanceTo(eye);
            boolean behind = mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS && !(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult r && r.getEntity() == h.h().self()) && mc.hitResult.getLocation().distanceTo(eye) < d - 0.05;
            if (!behind) { Doors.Act a = Doors.ask(h, p); if (a.what() != Doors.NONE) { aim = h; act = a; } }
        }
        // up the side: forward against the hull with the jump key held
        boolean up = mc.options.keyJump.isDown(), on = mc.options.keyUp.isDown();
        if (up && on && mc.screen == null && Matter.sinceWall <= 2 && !p.getAbilities().flying && !p.onGround()) {
            Matter.climbing = true;
            Vec3 m = p.getDeltaMovement();
            boolean roof = m.y <= 0.01 && last > 0.1;                                     // the side bulges out over him: lean back a little
            Vec3 l = p.getLookAngle();
            p.setDeltaMovement(roof ? m.x - l.x * 0.35 : m.x, 0.21, roof ? m.z - l.z * 0.35 : m.z);
            p.resetFallDistance();
        }
        last = p.getDeltaMovement().y;
    }
    private static double last;

    /** The use key. True if it was about a machine, and the game need not look any further. */
    public static boolean use() {
        var mc = Minecraft.getInstance();
        if (aim == null || act == null || mc.player == null || mc.player.isPassenger() || aim.h().self().isRemoved()) return false;
        if (wait > 0) return true;
        wait = 6;
        if (act.what() == Doors.FAR || act.what() == Doors.FULL) return false;
        Vec3 l = mc.player.getLookAngle();
        ClientPlayNetworking.send(new ModNetwork.HullUse(aim.h().self().getId(), (float) l.x, (float) l.y, (float) l.z));
        mc.player.swing(InteractionHand.MAIN_HAND);
        return true;
    }
}
