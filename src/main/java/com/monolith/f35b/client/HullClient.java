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
    /** A place the eye rests on where the hand finds no hull: through a window, over the edge of a hatch. */
    public static Doors.Soft soft;
    /** The hull under the crosshair within reach, whatever the hand could do there: a pocket computer is held against any part of it. */
    public static Matter.Hit touch;
    /** The machine the hint on the screen is about. */
    private static com.monolith.f35b.entity.Heavy about() { return aim != null ? aim.h() : soft != null ? soft.h() : null; }
    /** The places of the machine under the crosshair: where their heads are, and whether a player can have them. */
    private static Vec3[] spots;
    private static boolean[] open;
    private static int wait, left, blow;
    private static net.minecraft.world.entity.Entity seat;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(HullClient::tick);
        HudElementRegistry.addLast(MonolithF35B.id("hull_hud"), (g, dt) -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null || mc.options.hideGui || ChargeClient.busy(mc.player)) return;
            if (pda(mc)) {                                                              // with the pocket computer in the hand a machine is tied to it or locked, never boarded
                var e = touch.h().self(); boolean gun = touch.h() instanceof com.monolith.f35b.entity.Remote r && r.remote();
                Component c = !gun ? Component.translatable("hud.monolith_f35b.lock_hint_pda", mc.options.keyUse.getTranslatedKeyMessage()) : tied(e) ? t("tied") : t("tie", mc.options.keyUse.getTranslatedKeyMessage(), mc.options.keyShift.getTranslatedKeyMessage());
                int x = g.guiWidth() / 2, y = g.guiHeight() / 2 + 12; text(g, x - mc.font.width(c) / 2, y, c, gun && !tied(e) ? 0xFF7CFFB4 : 0xFFFFFFFF);
                Component n = e.getName(); text(g, x - mc.font.width(n) / 2, y + 11, n, DIM);
                return;
            }
            if (act == null) return;
            Component c = switch (act.what()) {
                case Doors.SEAT -> act.seat() >= 0 && spots != null ? t("seat_as", mc.options.keyUse.getTranslatedKeyMessage(), Component.translatable("hud.monolith_f35b.seat." + Doors.placeName(about(), act.seat()))) : t("seat", mc.options.keyUse.getTranslatedKeyMessage());
                case Doors.FULL -> t("full");
                case Doors.FAR -> t("far", act.n());
                case Doors.RAMP -> t(act.n() == 0 ? "ramp_open" : "ramp_close", mc.options.keyUse.getTranslatedKeyMessage());
                case Doors.LIFT -> t(act.n() == 0 ? "lift_down" : act.n() == 1 ? "lift_up" : "lift_goes", mc.options.keyUse.getTranslatedKeyMessage());
                case Doors.LADDER -> t("ladder", mc.options.keyUse.getTranslatedKeyMessage());
                case Doors.LOAD -> act.n() == 1 ? t(com.monolith.f35b.life.Evac.ambulance(about().self()) ? "load_care" : "load", mc.options.keyUse.getTranslatedKeyMessage()) : t("load_none");
                case Doors.UNLOAD -> t("unload", mc.options.keyUse.getTranslatedKeyMessage());
                case Doors.PULL -> { var o = about() == null ? null : com.monolith.f35b.act.Captive.who(about(), act.seat()); yield o == null ? null : t("pull", mc.options.keyUse.getTranslatedKeyMessage(), o.getName()); }
                case Doors.TRUNK -> t(act.n() == 1 && mc.hitResult != null && led(mc.hitResult, mc.player) ? "trunk_lay" : "trunk", mc.options.keyUse.getTranslatedKeyMessage());
                case Doors.THING -> about() != null && mc.player.isSecondaryUseActive() && mc.player.getMainHandItem().isEmpty() && com.monolith.f35b.entity.Trunks.has(about()) && !com.monolith.f35b.entity.Trunks.orders(about()) ? t(about() instanceof com.monolith.f35b.entity.PickupEntity ? "trunk" : "locker", mc.options.keyUse.getTranslatedKeyMessage()) : null;
                default -> null;
            };
            if (c == null) return;
            if (act.what() == Doors.SEAT && about() != null && mc.player.getMainHandItem().is(com.monolith.f35b.os.OsBlocks.PDA) && !(about() instanceof com.monolith.f35b.entity.Remote r && r.remote())) c = Component.translatable("hud.monolith_f35b.lock_hint_pda", mc.options.keyUse.getTranslatedKeyMessage());
            boolean shut = act.what() == Doors.SEAT && about() != null && !com.monolith.f35b.garage.Keys.open(mc.player, about().self());
            if (shut) c = Component.translatable("hud.monolith_f35b.lock_hint" + (com.monolith.f35b.entity.Glass.out(about()) > 0 ? "_window" : com.monolith.f35b.garage.Keys.of(about().self()).mode() == com.monolith.f35b.garage.Keys.LAND ? "_land" : ""), mc.options.keyUse.getTranslatedKeyMessage());
            if (act.what() == Doors.SEAT && spots != null) marks(g, mc, dt.getGameTimeDeltaPartialTick(false));
            int x = g.guiWidth() / 2, y = g.guiHeight() / 2 + 12;
            text(g, x - mc.font.width(c) / 2, y, c, shut || act.what() == Doors.FAR || act.what() == Doors.FULL ? AMBER : 0xFFFFFFFF);
            Component n = about() == null ? null : about().self().getName();
            if (n != null) text(g, x - mc.font.width(n) / 2, y + 11, n, DIM);
            var sale = about() == null ? null : com.monolith.f35b.os.Bazaar.of(about().self());
            if (sale != null) { Component w = t("sale", com.monolith.f35b.client.os.Lands.num(sale.price()), sale.name()); text(g, x - mc.font.width(w) / 2, y + 33, w, 0xFF7CE0A0); }
            if (act.what() != Doors.UNLOAD && act.what() != Doors.LOAD && about() != null && com.monolith.f35b.life.Evac.casualty(about()) != null) { Component w = t("wounded", mc.options.keyShift.getTranslatedKeyMessage(), mc.options.keyUse.getTranslatedKeyMessage()); text(g, x - mc.font.width(w) / 2, y + 22, w, AMBER); }
        });
    }
    private static Component t(String k, Object... a) { return Component.translatable("hud.monolith_f35b.hull_" + k, a); }
    /** The pocket computer is held against a machine. */
    private static boolean pda(Minecraft mc) { return touch != null && mc.player != null && !mc.player.isPassenger() && mc.player.getMainHandItem().is(com.monolith.f35b.os.OsBlocks.PDA) && !touch.h().self().isRemoved() && !(touch.h() instanceof com.monolith.f35b.entity.WreckEntity); }
    /** Tied to this player's computer already, as far as this side has been told. */
    private static boolean tied(net.minecraft.world.entity.Entity e) { String id = e.getStringUUID(); for (var c : com.monolith.f35b.client.os.Os.guns) if (id.equals(c.getStringOr("id", "")) && !c.getBooleanOr("here", false)) return true; return false; }
    /** Where a point of the world is on the screen, or null if it is behind the eye or off the glass. */
    static int[] screen(Minecraft mc, Vec3 at, float pt) {
        var cam = mc.gameRenderer.getMainCamera();
        Vec3 d = at.subtract(cam.position());
        var v = new org.joml.Vector3f((float) d.x, (float) d.y, (float) d.z).rotate(new org.joml.Quaternionf(cam.rotation()).conjugate());
        if (v.z > -0.12f) return null;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        double k = h / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get() * Sight.at(pt)) / 2) / -v.z;
        int x = (int) Math.round(w / 2.0 + v.x * k), y = (int) Math.round(h / 2.0 - v.y * k);
        return x < 4 || y < 4 || x > w - 4 || y > h - 4 ? null : new int[]{x, y};
    }
    /** A mark on every place of the machine: the one the hand would take is lit, a taken one is crossed out. */
    private static void marks(net.minecraft.client.gui.GuiGraphics g, Minecraft mc, float pt) {
        var cam = mc.gameRenderer.getMainCamera();
        var back = new org.joml.Quaternionf(cam.rotation()).conjugate();
        int w = g.guiWidth(), h = g.guiHeight();
        double k = h / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get() * Sight.at(pt)) / 2);
        for (int i = 0; i < spots.length; i++) {
            if (spots[i] == null) continue;
            Vec3 d = spots[i].subtract(cam.position());
            var v = new org.joml.Vector3f((float) d.x, (float) d.y, (float) d.z).rotate(back);
            if (v.z > -0.12f) continue;
            int x = (int) Math.round(w / 2.0 + v.x * k / -v.z), y = (int) Math.round(h / 2.0 - v.y * k / -v.z);
            if (x < 6 || y < 6 || x > w - 6 || y > h - 6) continue;
            boolean mine = i == act.seat();
            int c = mine ? 0xFF7CFFB4 : open[i] ? 0xD0FFFFFF : 0xB0FF6A5A, r = mine ? 4 : 3;
            g.fill(x - r - 1, y - r - 1, x + r + 1, y + r + 1, 0x90101418);
            g.fill(x - r, y - r, x + r, y - r + 1, c); g.fill(x - r, y + r - 1, x + r, y + r, c); g.fill(x - r, y - r, x - r + 1, y + r, c); g.fill(x + r - 1, y - r, x + r, y + r, c);
            if (mine) g.fill(x - 2, y - 2, x + 2, y + 2, c);
            else if (!open[i]) g.fill(x - 1, y - 1, x + 1, y + 1, c);
            String n = Integer.toString(i + 1);
            g.drawString(mc.font, n, x - mc.font.width(n) / 2, y - r - 10, c, true);
        }
    }

    private static void tick(Minecraft mc) {
        if (wait > 0) wait--; if (blow > 0) blow--;
        aim = null; act = null; spots = null; soft = null; touch = null;
        Matter.climbing = false;
        var p = mc.player;
        if (p != null) {
            if (p.getVehicle() != null) { seat = p.getVehicle(); left = 4; }
            else if (seat != null && !seat.isRemoved() && seat.level() == p.level() && seat instanceof com.monolith.f35b.entity.Heavy h && left > 0) {      // out of the seat: into the hold, on the deck, or beside it, but never into the armour
                left--;
                Vec3 at = Doors.leave(h);
                if (at != null ? p.position().distanceTo(at) > 1.5 && left > 0 : Matter.stuck(p)) {
                    Vec3 to = at != null ? at : com.monolith.f35b.entity.Free.place(p, seat, seat.getDismountLocationForPassenger(p));
                    p.setPos(to.x, to.y, to.z);
                    p.setOldPosAndRot();
                    p.setDeltaMovement(Vec3.ZERO);
                }
                if (at != null) Matter.take(p, h);
            } else seat = null;
        }
        if (p == null || mc.level == null || p.isPassenger() || p.isSpectator() || com.monolith.f35b.life.Life.down(p)) return;
        Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(Doors.REACH));
        Matter.Hit h = Matter.ray(mc.level, eye, to, null);
        if (h != null) {
            double d = h.where().distanceTo(eye);
            boolean behind = mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS && !led(mc.hitResult, p) && !(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult r && (r.getEntity() == h.h().self() || com.monolith.f35b.entity.Trunks.hidden(r.getEntity()))) && mc.hitResult.getLocation().distanceTo(eye) < d - 0.05;
            if (!behind) { touch = h; Doors.Act a = Doors.ask(h, p); if (a.what() != Doors.NONE) { aim = h; act = a; } }
            if (act != null && act.what() == Doors.SEAT) places(h.h(), eye);
        }
        if (aim == null) {
            Doors.Soft s = Doors.soft(mc.level, p, eye, p.getLookAngle());
            var q = s == null ? null : Doors.place(s.h(), s.seat());
            if (q != null) {
                double far = new Vec3(q.x, q.y, q.z).distanceTo(eye);
                boolean wall = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK && mc.hitResult.getLocation().distanceTo(eye) < far - 0.3;
                if (!wall) { soft = s; act = new Doors.Act(Doors.SEAT, 0, s.seat()); places(s.h(), eye); }
            }
        }
        // up the side: forward against the hull with the jump key held
        boolean up = mc.options.keyJump.isDown(), on = mc.options.keyUp.isDown();
        if (up && on && mc.screen == null && Matter.sinceWall <= 4 && !p.getAbilities().flying && !p.onGround()) {
            Matter.climbing = true;
            Vec3 m = p.getDeltaMovement();
            boolean roof = m.y <= 0.01 && last > 0.1;                                     // the side bulges out over him: lean back a little
            Vec3 l = p.getLookAngle();
            p.setDeltaMovement(roof ? m.x - l.x * 0.13 : m.x, 0.21, roof ? m.z - l.z * 0.13 : m.z);
            p.resetFallDistance();
        }
        last = p.getDeltaMovement().y;
    }
    private static void places(com.monolith.f35b.entity.Heavy hv, Vec3 eye) {
        int n = Doors.places(hv);
        if (n < 2) return;
        spots = new Vec3[n]; open = new boolean[n];
        for (int i = 0; i < n; i++) { var q = Doors.place(hv, i); spots[i] = q == null || q.sub(new com.monolith.f35b.physics.V3(eye.x, eye.y, eye.z)).len() > 12 ? null : new Vec3(q.x, q.y, q.z); open[i] = Doors.vacant(hv, i); }
    }
    /** The bound man he walks before him stands right in his view: the hand goes past him to the machine behind. Crouching it is meant for the man himself. */
    private static boolean led(HitResult hit, net.minecraft.world.entity.player.Player p) { return !p.isShiftKeyDown() && hit instanceof net.minecraft.world.phys.EntityHitResult r && r.getEntity().getVehicle() instanceof com.monolith.f35b.life.DragEntity d && d.escorting() && d.distanceToSqr(p) < 4; }
    /** A direction or an offset of the world as the machine sees it. */
    private static com.monolith.f35b.physics.V3 inside(com.monolith.f35b.entity.Heavy h, Vec3 v) { return h.rigid().q.inv(new com.monolith.f35b.physics.V3(v.x, v.y, v.z)); }
    private static double last;

    /** The use key. True if it was about a machine, and the game need not look any further. */
    public static boolean use() {
        var mc = Minecraft.getInstance();
        if (mc.player != null && ChargeClient.busy(mc.player)) return false;                 // a charge goes on the hull, the button is pressed: no climbing in
        if (pda(mc)) {                                                                        // anywhere on the hull, not only where a seat is within reach: the long ones are touched at their ends too
            if (wait > 0) return true;
            wait = 6;
            var l = inside(touch.h(), mc.player.getLookAngle()); var in = inside(touch.h(), mc.player.getEyePosition().subtract(touch.h().self().position()));
            ClientPlayNetworking.send(new ModNetwork.HullUse(touch.h().self().getId(), (float) l.x, (float) l.y, (float) l.z, (float) in.x, (float) in.y, (float) in.z));
            mc.player.swing(InteractionHand.MAIN_HAND);
            return true;
        }
        if (aim == null && soft != null && act != null && mc.player != null && !mc.player.isPassenger() && !soft.h().self().isRemoved()) {
            if (wait > 0) return true;
            wait = 6;
            var in = inside(soft.h(), mc.player.getEyePosition().subtract(soft.h().self().position()));
            ClientPlayNetworking.send(new ModNetwork.SeatUse(soft.h().self().getId(), soft.seat(), (float) in.x, (float) in.y, (float) in.z));
            mc.player.swing(InteractionHand.MAIN_HAND);
            return true;
        }
        if (aim == null || act == null || mc.player == null || mc.player.isPassenger() || aim.h().self().isRemoved()) return false;
        if (wait > 0) return true;
        wait = 6;
        if (act.what() == Doors.FAR || act.what() == Doors.FULL) return false;
        var l = inside(aim.h(), mc.player.getLookAngle()); var in = inside(aim.h(), mc.player.getEyePosition().subtract(aim.h().self().position()));
        ClientPlayNetworking.send(new ModNetwork.HullUse(aim.h().self().getId(), (float) l.x, (float) l.y, (float) l.z, (float) in.x, (float) in.y, (float) in.z));
        mc.player.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    /** The attack key on foot, asked for as long as it is held. True if a hull is what is in the way: it is struck, and nothing behind it is dug up. */
    public static boolean strike(net.minecraft.client.player.LocalPlayer p, int clicks) {
        if (touch == null || p == null || p.isPassenger() || p.isSpectator() || p.isUsingItem() || ChargeClient.busy(p) || com.monolith.f35b.act.Captive.held(p) || touch.h().self().isRemoved() || touch.where().distanceTo(p.getEyePosition()) > p.entityInteractionRange()) return false;
        if (clicks > 0 && blow <= 0) {
            blow = 4; var l = inside(touch.h(), p.getLookAngle()); var in = inside(touch.h(), p.getEyePosition().subtract(touch.h().self().position()));
            ClientPlayNetworking.send(new ModNetwork.HullHit(touch.h().self().getId(), (float) l.x, (float) l.y, (float) l.z, (float) in.x, (float) in.y, (float) in.z)); p.swing(InteractionHand.MAIN_HAND);
        }
        return true;
    }
}
