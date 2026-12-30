package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.GarrisonRenderer;
import com.monolith.f35b.client.mesh.MeshItem;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.Posts;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.item.EwItem;
import com.monolith.f35b.item.LauncherItem;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Shoulder-launched missiles and the anti-drone gun, as the one who holds them sees them. */
public final class ArmsClient {
    /** Looking through the thermal sight of the Javelin. */
    public static boolean scoped;
    /** Locked or being locked, and how far that has got, 0..1. */
    public static Entity target;
    public static float lock;
    public static int inBeam;
    private static boolean trigger;
    private static double range;
    private static int slip;

    public static void init() {
        MeshItem.register(); com.monolith.f35b.client.suit.PackModel.register();
        LauncherItem.ownEyes = () -> Minecraft.getInstance().isSameThread() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        EntityRendererRegistry.register(MonolithF35B.GARRISON, GarrisonRenderer::new);
        GarrisonEntity.clientMenu = g -> Minecraft.getInstance().setScreen(new GarrisonScreen(g));
        ClientTickEvents.START_CLIENT_TICK.register(ArmsClient::tick);
        HudElementRegistry.addLast(MonolithF35B.id("arms_hud"), ArmsClient::hud);
    }

    private static boolean cooling;
    private static void launched(Minecraft mc, boolean air) {
        var p = mc.player;
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        var r = p.getRandom();
        for (int i = 0; i < 30; i++) {
            double d = 0.8 + i * 0.17;
            mc.level.addParticle(i % 4 == 0 ? com.monolith.f35b.Fx.FLAME : i % 2 == 0 ? com.monolith.f35b.Fx.CAMPFIRE_COSY_SMOKE : com.monolith.f35b.Fx.CLOUD, eye.x - look.x * d + r.nextGaussian() * 0.22, eye.y - 0.1 - look.y * d + r.nextGaussian() * 0.18, eye.z - look.z * d + r.nextGaussian() * 0.22, -look.x * 0.22, 0.02, -look.z * 0.22);
        }
        p.setXRot(p.getXRot() - (air ? 2.2f : 3.6f));
        BlastClient.shake = Math.max(BlastClient.shake, air ? 0.9f : 1.3f);
    }
    private static Vec3 middle(Entity e) { return e.position().add(0, e.getBbHeight() * 0.45, 0); }

    private static void tick(Minecraft mc) {
        var p = mc.player;
        boolean was = scoped;
        if (p == null || mc.level == null || p.isPassenger()) { scoped = false; target = null; lock = 0; return; }
        ItemStack held = p.getMainHandItem();
        boolean using = p.isUsingItem() && ItemStack.isSameItem(p.getUseItem(), held);
        LauncherItem k = held.getItem() instanceof LauncherItem l ? l : null;
        boolean cool = k != null && p.getCooldowns().isOnCooldown(held);
        if (cool && !cooling && k != null) launched(mc, k.air);                    // the missile has left the tube: the blast goes out behind, the tube jumps
        cooling = cool;
        scoped = k != null && !k.air && using && p.getTicksUsingItem() > 4 && mc.options.getCameraType().isFirstPerson();
        if (scoped || was || Sight.fov < 0.99f) Sight.tick(scoped);
        inBeam = 0;
        if (held.getItem() instanceof EwItem && using)
            for (Entity e : mc.level.entitiesForRendering()) if (e instanceof DroneEntity d && d.flying() && EwItem.inBeam(mc.level, p, p.getEyePosition(), p.getLookAngle(), e)) inBeam++;
        boolean down = mc.options.keyAttack.isDown() && mc.screen == null, pressed = down && !trigger;
        trigger = down;
        if (k == null || !using || p.getCooldowns().isOnCooldown(held)) { target = null; lock = 0; return; }

        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Entity best = null;
        double wide = Math.cos(Math.toRadians(k.air ? 9 : 4)), bc = wide;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!k.suits(e)) continue;
            Vec3 d = middle(e).subtract(eye);
            double c = d.normalize().dot(look) + (e == target ? 0.002 : 0);
            if (d.length() < k.range && d.length() > (k.air ? 6 : 10) && c > bc && Posts.sees(mc.level, p, eye, middle(e))) { bc = c; best = e; }
        }
        // the seeker does not forget the target because the hand twitched
        if (best == null && target != null && k.suits(target) && ++slip < 10 && middle(target).subtract(eye).normalize().dot(look) > 0.93) best = target;
        else if (best != null) slip = 0;
        if (best != target) lock = 0;
        target = best;
        if (best != null) {
            float before = lock;
            lock = Math.min(1, lock + (k.air ? 0.045f : 0.05f));
            if (lock >= 1 ? p.tickCount % 3 == 0 : (int) (before * 5) != (int) (lock * 5)) mc.level.playLocalSound(p.getX(), p.getEyeY(), p.getZ(), MonolithF35B.SND_LOCK, SoundSource.PLAYERS, 0.35f, lock >= 1 ? 1.35f : 0.9f, false);
        }
        ShellEntity.Hit h = ShellEntity.trace(mc.level, p, eye.add(look), eye.add(look.scale(k.range)), p);
        range = best != null ? middle(best).distanceTo(eye) : h == null ? -1 : h.at().distanceTo(eye);
        if (!pressed || p.getTicksUsingItem() < 5) return;
        if (best != null && lock >= 1) ClientPlayNetworking.send(new ModNetwork.ArmsFire(best.getId(), 0, 0, 0));
        else if (!k.air && best == null && h != null && range > 14) ClientPlayNetworking.send(new ModNetwork.ArmsFire(-1, h.at().x, h.at().y, h.at().z));
        else return;
        lock = 0;
    }

    private static void hud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isPassenger() || mc.screen != null) return;
        ItemStack held = mc.player.getMainHandItem();
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        if (held.getItem() instanceof EwItem) {
            boolean on = mc.player.isUsingItem();
            if (on) {
                int c = inBeam > 0 ? TankHud.GREEN : TankHud.AMBER, r = h / 7;
                TankHud.ring(g, cx, cy, r, c); TankHud.ring(g, cx, cy, r - 3 - (int) (mc.player.tickCount * 2 % (r - 6)), c);
            }
            say(g, mc, cx, h - 62, on ? TankHud.t("ew_on", inBeam) : TankHud.t("ew_hold"), on && inBeam > 0 ? TankHud.GREEN : TankHud.AMBER);
            return;
        }
        if (!(held.getItem() instanceof LauncherItem k)) return;
        boolean using = mc.player.isUsingItem(), cold = mc.player.getCooldowns().isOnCooldown(held);
        if (scoped) { Optics.range((int) range); Optics.state(cold ? 0.4 : 1, target != null ? lock : -1, 0); }
        else if (using) TankHud.ring(g, cx, cy, h / 9, target != null ? TankHud.GREEN : TankHud.AMBER);
        if (using && target != null) {
            int r = (int) (26 - 16 * lock), c = lock >= 1 ? TankHud.RED : TankHud.AMBER;
            TankHud.mark(g, mc, pt, middle(target), 4, r, c);
            if (lock >= 1) TankHud.mark(g, mc, pt, middle(target), 4, r - 4, c);
        }
        if (using && range > 0 && !scoped) g.drawString(mc.font, TankHud.t("range", (int) range), cx + 16, cy + 8, TankHud.GREEN, true);
        int left = LauncherItem.count(mc.player, k.missile.get());
        Component msg; int c = TankHud.AMBER;
        if (cold) msg = TankHud.t("arm_reload");
        else if (left == 0 && !mc.player.hasInfiniteMaterials()) { msg = TankHud.t("arm_empty", new ItemStack(k.missile.get()).getHoverName()); c = TankHud.RED; }
        else if (!using) msg = TankHud.t("arm_hold");
        else if (target == null) msg = TankHud.t(k.air ? "arm_seek_air" : range > 14 ? "arm_point" : "arm_seek");
        else if (lock < 1) msg = TankHud.t("arm_locking");
        else { msg = TankHud.t("arm_locked"); c = TankHud.GREEN; }
        if (scoped) Optics.say(msg, c); else say(g, mc, cx, h - 62, msg, c);
    }

    private static void say(GuiGraphics g, Minecraft mc, int cx, int y, Component c, int col) { g.drawString(mc.font, c, cx - mc.font.width(c) / 2, y, col, true); }

    private ArmsClient() { }
}
