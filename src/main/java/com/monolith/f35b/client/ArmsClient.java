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
    /** The Javelin goes straight at it and not from above; how many targets there are to choose from; how strongly this one shows and what spoils it, see {@link com.monolith.f35b.item.Seeker}. */
    public static boolean flat; static int many, why; static float signal;
    /** Whose it is: 1 one of ours, 0 a stranger, -1 the server has not said yet; and what its coat leaves of it. */
    static int friend = -1; private static float hide = 1; private static int asked = -1, told;
    /** Blocks a tick, smoothed. */
    static double pace; private static Vec3 stood;
    private static boolean trigger;
    static double range;
    private static int slip;
    /** For the trials. */
    public static float shows() { return signal; } public static int spoiled() { return why; }
    /** From the server: whose the thing is that I am looking at. */
    public static void who(net.minecraft.nbt.CompoundTag t) { if (target != null && target.getId() == t.getIntOr("id", -1)) { friend = t.getBooleanOr("f", false) ? 1 : 0; hide = t.getFloatOr("h", 1); } }

    public static void init() {
        MeshItem.register(); com.monolith.f35b.client.suit.PackModel.register();
        LauncherItem.ownEyes = () -> Minecraft.getInstance().isSameThread() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        EntityRendererRegistry.register(MonolithF35B.GARRISON, GarrisonRenderer::new);
        GarrisonEntity.clientMenu = g -> Minecraft.getInstance().setScreen(new GarrisonScreen(g));
        ClientTickEvents.START_CLIENT_TICK.register(ArmsClient::tick);
        HudElementRegistry.addLast(MonolithF35B.id("arms_hud"), ArmsClient::hud);
    }

    private static boolean cooling;
    /** What the trigger was pulled on: the missile is on its way to it as soon as the server lets it go. */
    private static Entity shotAt; private static Vec3 shotTo;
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
    /** It had full hold of it a moment ago: a finger that comes half a second late, while the hand shakes, still counts. */
    private static final int FIRM = 10; private static int firm;
    private static void drop() { target = null; lock = 0; firm = 0; many = 0; asked = -1; friend = -1; hide = 1; stood = null; pace = 0; }
    /** How long a hand may shake or a pole may stand in between before what it holds is gone. */
    private static final int HOLDS = 14;

    private static void tick(Minecraft mc) {
        var p = mc.player;
        boolean was = scoped;
        SeekerHud.watch(mc);
        if (p == null || mc.level == null || p.isPassenger()) { scoped = false; drop(); return; }
        ItemStack held = p.getMainHandItem();
        boolean using = p.isUsingItem() && ItemStack.isSameItem(p.getUseItem(), held);
        LauncherItem k = held.getItem() instanceof LauncherItem l ? l : null;
        boolean cool = k != null && p.getCooldowns().isOnCooldown(held);
        if (cool && !cooling && k != null) { launched(mc, k.air); if (shotAt != null || shotTo != null) SeekerHud.sent(shotAt, shotTo); shotAt = null; shotTo = null; }                    // the missile has left the tube: the blast goes out behind, the tube jumps
        cooling = cool;
        scoped = k != null && !k.air && using && p.getTicksUsingItem() > 4 && mc.options.getCameraType().isFirstPerson();
        if (scoped || was || Sight.fov < 0.99f) Sight.tick(scoped);
        inBeam = 0;
        if (held.getItem() instanceof EwItem && using)
            for (Entity e : mc.level.entitiesForRendering()) if (e instanceof DroneEntity d && d.flying() && EwItem.inBeam(mc.level, p, p.getEyePosition(), p.getLookAngle(), e)) inBeam++;
        boolean down = mc.options.keyAttack.isDown() && mc.screen == null, pressed = down && !trigger;
        trigger = down;
        if (k == null || !using || p.getCooldowns().isOnCooldown(held)) { drop(); return; }
        while (mc.options.keySwapOffhand.consumeClick()) if (!k.air) { flat = !flat; p.playSound(MonolithF35B.SND_SERVO, 0.5f, flat ? 0.9f : 1.25f); }
        boolean next = false; while (KeyBinds.VTOL.consumeClick()) next = true;

        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        // everything that could be meant, the nearest to the middle first; what it has hold of it keeps as long as it is anywhere near
        double wide = Math.toRadians(k.air ? 10 : Math.max(2.2, 5 * Sight.fov)), keep = Math.toRadians(k.air ? 24 : 12); java.util.List<Entity> all = new java.util.ArrayList<>(); java.util.Map<Entity, Double> off = new java.util.HashMap<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!k.suits(e)) continue; Vec3 d = com.monolith.f35b.item.Seeker.middle(e).subtract(eye); double far = d.length(), a = Math.max(0, Math.acos(Math.min(1, d.normalize().dot(look))) - Math.atan2(Math.max(e.getBbWidth(), e.getBbHeight()) * 0.5, far));      // off its edge, not off its middle: near by it fills the glass
            if (far > k.range * 1.1 || far < 4 || a > (e == target ? keep : wide) || !Posts.sees(mc.level, p, eye, middle(e))) continue; all.add(e); off.put(e, a);
        }
        all.sort(java.util.Comparator.comparingDouble(off::get)); many = (int) all.stream().filter(e -> off.get(e) < wide).count();
        Entity best = target != null && all.contains(target) && !target.isRemoved() ? target : all.isEmpty() ? null : all.get(0);
        if (next && all.size() > 1) { all.sort(java.util.Comparator.comparingInt(Entity::getId)); best = all.get((all.indexOf(best) + 1) % all.size()); }
        // a lock that has only begun goes over to whatever is nearer to the middle; one that is there does not
        else if (best == target && best != null && lock < 0.35f && all.get(0) != best && off.get(all.get(0)) < off.get(best) - Math.toRadians(k.air ? 2 : 0.7)) best = all.get(0);
        if (best == null && target != null && k.suits(target) && !target.isRemoved() && ++slip < HOLDS && com.monolith.f35b.item.Seeker.middle(target).subtract(eye).normalize().dot(look) > Math.cos(keep)) best = target; else if (best != null) slip = 0;
        if (best != target) { drop(); if (best != null && next) p.playSound(MonolithF35B.SND_SERVO, 0.4f, 1.6f); }
        target = best;
        if (best != null) {
            many = Math.max(1, many); Vec3 at = best.position(); if (stood != null) pace += (Math.min(12, at.distanceTo(stood)) - pace) * 0.2; stood = at;
            if (asked != best.getId() || p.tickCount - told > 40) { asked = best.getId(); told = p.tickCount; ClientPlayNetworking.send(new ModNetwork.ArmsAim(best.getId(), 0)); }
            com.monolith.f35b.item.Seeker.Look q = com.monolith.f35b.item.Seeker.at(mc.level, eye, best, k.air, k.range, flat, hide); signal += (q.signal() - signal) * 0.35f; why = q.why(); float before = lock, step = com.monolith.f35b.item.Seeker.pace(q.signal(), k.air);
            if (friend == 1 && !p.isShiftKeyDown()) lock = 0; else if (slip > 0) lock = Math.max(0, lock - 0.02f); else if (step <= 0) lock = Math.max(0, lock - 0.05f); else lock = Math.min(1, lock + step);
            if (lock >= 1) firm = FIRM; else if (firm > 0) firm--;
            if (lock > 0 && p.tickCount % 6 == 0 || before < 1 && lock >= 1) ClientPlayNetworking.send(new ModNetwork.ArmsAim(best.getId(), lock >= 1 ? 2 : 1));
            // the tone: slow and low while it is looking, quicker the better it shows, one long shrill when it has it
            int every = lock >= 1 ? 2 : Math.max(3, Math.round(12 - 9 * signal)); if (lock > 0 && p.tickCount % every == 0) mc.level.playLocalSound(p.getX(), p.getEyeY(), p.getZ(), MonolithF35B.SND_LOCK, SoundSource.PLAYERS, lock >= 1 ? 0.42f : 0.3f, lock >= 1 ? 1.5f : 0.72f + 0.5f * signal, false);
        }
        ShellEntity.Hit h = ShellEntity.trace(mc.level, p, eye.add(look), eye.add(look.scale(k.range)), p);
        range = best != null ? middle(best).distanceTo(eye) : h == null ? -1 : h.at().distanceTo(eye);
        if (!pressed || p.getTicksUsingItem() < 5) return;
        if (best != null && friend == 1 && !p.isShiftKeyDown()) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.arm_friend_shut").withStyle(net.minecraft.ChatFormatting.GREEN), true); return; }
        if (best != null && (lock >= 1 || firm > 0)) { shotAt = best; shotTo = null; ClientPlayNetworking.send(new ModNetwork.ArmsFire(best.getId(), 0, 0, 0, flat)); }
        else if (!k.air && best == null && h != null && range > (flat ? 9 : 14)) { shotAt = null; shotTo = h.at(); ClientPlayNetworking.send(new ModNetwork.ArmsFire(-1, h.at().x, h.at().y, h.at().z, flat)); }
        else { p.playSound(net.minecraft.sounds.SoundEvents.DISPENSER_FAIL, 0.35f, 1.5f); return; }                    // a dry click: it has no hold of anything yet
        lock = 0; firm = 0;
    }

    private static void hud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return; if (mc.level != null) { SeekerHud.way(g, mc, delta.getGameTimeDeltaPartialTick(false)); SeekerHud.warnings(g, mc, delta.getGameTimeDeltaPartialTick(false)); }
        if (mc.player.isPassenger() || mc.screen != null) return;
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
        int left = LauncherItem.count(mc.player, k.missile.get());
        Component msg; int c = TankHud.AMBER;
        if (cold) msg = TankHud.t("arm_reload");
        else if (left == 0 && !mc.player.hasInfiniteMaterials()) { msg = TankHud.t("arm_empty", new ItemStack(k.missile.get()).getHoverName()); c = TankHud.RED; }
        else if (!using) msg = TankHud.t("arm_hold");
        else if (target == null) msg = TankHud.t(k.air ? "arm_seek_air" : range > (flat ? 9 : 14) ? "arm_point" : "arm_seek");
        else if (friend == 1 && !mc.player.isShiftKeyDown()) { msg = TankHud.t("arm_friend"); c = TankHud.GREEN; }
        else if (lock >= 1 || firm > 0) { msg = TankHud.t("arm_locked"); c = TankHud.RED; }
        else msg = why != 0 && (signal < 0.45f || why >= com.monolith.f35b.item.Seeker.FAR) ? TankHud.t("arm_why_" + why) : TankHud.t("arm_locking", (int) (lock * 100));
        if (scoped) Optics.say(msg, c); if (using) SeekerHud.aiming(g, mc, pt, k.air, scoped, cold ? null : msg, c); else say(g, mc, cx, h - 62, msg, c);
    }

    private static void say(GuiGraphics g, Minecraft mc, int cx, int y, Component c, int col) { g.drawString(mc.font, c, cx - mc.font.width(c) / 2, y, col, true); }

    private ArmsClient() { }
}
