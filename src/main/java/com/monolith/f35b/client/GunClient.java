package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.GunItem;
import com.monolith.f35b.entity.GrenadeEntity;
import com.monolith.f35b.item.BulldogItem;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The grenade launcher as its owner handles it: the trigger, loading one chamber after another, the kind of grenade that goes in next,
 * and a sight that shows where the grenade will come down before it is fired.
 */
public final class GunClient {
    private static final int OPEN = 6;
    /** How the launcher stands now and a tick ago: at the shoulder, kicking, opened for loading; a grenade sliding in; the cylinder, in chambers turned. */
    private static float aim, aimOld, kick, kickOld, open, openOld, slide = 1, slideOld = 1, turn, turnOld;
    private static int coming = -1, drumWas = -1, wait, tries;
    private static boolean loading, unload;
    /** The kind that goes into the cylinder next. */
    public static int want = GrenadeEntity.FRAG;
    /** Where the grenade would come down if it were fired now, and how far that is; null when the launcher is not in the hand. */
    public static Vec3 fall;
    public static double far;
    private static int shots;

    private GunClient() { }

    public static float aim() { return lerp(aimOld, aim); }
    public static float kick() { return lerp(kickOld, kick); }
    public static float open() { float t = lerp(openOld, open); return t * t * (3 - 2 * t); }
    public static float slide() { return lerp(slideOld, slide); }
    public static float turn() { return lerp(turnOld, turn); }
    public static int coming() { return coming; }
    /** Shots fired since the game started: the test counts them. */
    public static int shots() { return shots; }
    public static boolean loading() { return loading; }
    private static float lerp(float a, float b) { return a + (b - a) * Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false); }

    public static void init() {
        GunItem.register();
        EntityRendererRegistry.register(MonolithF35B.GRENADE, GrenadeRenderer::new);
        ChargeClient.init();
        FlashFx.init();
        com.monolith.f35b.client.trailer.Film.init();
        ClientTickEvents.END_CLIENT_TICK.register(GunClient::tick);
        HudElementRegistry.addLast(MonolithF35B.id("gun_hud"), GunClient::hud);
        // the attack key is the trigger: nothing is punched or dug with a grenade launcher in the hands
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
            if (!held(mc) || player.isPassenger()) return false;
            if (clicks > 0) trigger(mc);
            return true;
        });
    }

    private static boolean held(Minecraft mc) { return mc.player != null && mc.player.getMainHandItem().getItem() instanceof BulldogItem; }

    private static void trigger(Minecraft mc) {
        if (mc.screen != null || mc.player.isSpectator()) return;
        if (loading || open > 0.05f) { loading = false; return; }                    // a pull on the trigger ends the loading; it fires with the front shut
        if (mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem())) return;
        ClientPlayNetworking.send(new ModNetwork.Gun(0));
    }

    private static void tick(Minecraft mc) {
        aimOld = aim; kickOld = kick; openOld = open; slideOld = slide; turnOld = turn;
        if (mc.player == null || mc.level == null || !held(mc) || mc.player.isPassenger()) {
            aim = kick = open = 0; slide = 1; loading = false; drumWas = -1; coming = -1; fall = null;
            return;
        }
        if (mc.isPaused()) return;
        var p = mc.player;
        ItemStack held = p.getMainHandItem();
        int d = BulldogItem.drum(held);
        if (drumWas < 0) { while (KeyBinds.AFTERBURNER.consumeClick()) { } while (KeyBinds.VTOL.consumeClick()) { } turn = turnOld = BulldogItem.cur(d); }    // keys pressed before it came to hand mean nothing
        boolean using = p.isUsingItem() && mc.options.getCameraType().isFirstPerson();
        aim = Math.max(0, Math.min(1, aim + (using && !loading ? 0.2f : -0.25f)));
        kick *= 0.66f; if (kick < 0.01f) kick = 0;
        open = Math.max(0, Math.min(1, open + (loading ? 1f / OPEN : -1f / OPEN)));
        slide = Math.min(1, slide + 0.2f);
        // what the server has done to the cylinder since the last look
        if (drumWas >= 0 && d != drumWas) {
            int now = BulldogItem.loaded(d), was = BulldogItem.loaded(drumWas);
            if (now < was && was - now == 1 && !loading) {                              // a shot
                kick = 1; shots++;
                p.setXRot(p.getXRot() - (using ? 1.1f : 2.2f)); p.setYRot(p.getYRot() + (float) (p.getRandom().nextGaussian() * 0.5));
                Vec3 look = p.getLookAngle(), right = new Vec3(-look.z, 0, look.x).normalize(), at = p.getEyePosition().add(look.scale(1.25)).add(right.scale(using ? 0.03 : 0.22)).add(0, using ? -0.07 : -0.17, 0);
                for (int i = 0; i < 8; i++) mc.level.addParticle(i < 1 ? net.minecraft.core.particles.ParticleTypes.SMALL_FLAME : i < 6 ? net.minecraft.core.particles.ParticleTypes.SMOKE : net.minecraft.core.particles.ParticleTypes.POOF, at.x, at.y, at.z, look.x * 0.05 * i + p.getRandom().nextGaussian() * 0.015, look.y * 0.05 * i + 0.012, look.z * 0.05 * i + p.getRandom().nextGaussian() * 0.015);
            }
            if (now > was) { tries = 0; slide = 0; for (int i = 0; i < BulldogItem.CHAMBERS; i++) if (BulldogItem.at(d, i) != 0 && BulldogItem.at(drumWas, i) == 0) coming = i; }
        }
        drumWas = d;
        // the cylinder follows the chamber that is next: while loading that is the one being filled, so every chamber comes to the top in its turn
        int f = BulldogItem.free(d), goal = loading && f >= 0 ? f : loading && coming >= 0 ? coming : BulldogItem.cur(d);
        float gap = ((goal - turn) % 6 + 9) % 6 - 3;                                  // the short way round
        turn += Math.abs(gap) < 0.02f ? gap : gap * 0.45f;
        if (turn >= 6) { turn -= 6; turnOld -= 6; } else if (turn < 0) { turn += 6; turnOld += 6; }
        if (slide >= 1 && !loading) coming = -1;

        while (KeyBinds.VTOL.consumeClick()) {                                         // the next kind there is
            for (int k = 1; k <= GrenadeEntity.KINDS; k++) { int q = (want - 1 + k) % GrenadeEntity.KINDS + 1; if (p.hasInfiniteMaterials() || count(p, q) > 0) { want = q; break; } }
            p.displayClientMessage(Component.translatable("hud.monolith_f35b.bulldog_kind", name(want)), true);
        }
        while (KeyBinds.AFTERBURNER.consumeClick()) {
            if (mc.screen != null) continue;
            if (p.isShiftKeyDown()) { loading = false; unload = true; }
            else if (loading) loading = false;
            else if (BulldogItem.free(d) >= 0) { loading = true; wait = OPEN + 2; tries = 0; }
        }
        if (unload && !p.getCooldowns().isOnCooldown(held)) { unload = false; ClientPlayNetworking.send(new ModNetwork.Gun(-1)); }      // not while the last grenade is still going in
        if (loading) {
            if (BulldogItem.free(d) < 0 || tries > 2) loading = false;
            else if (--wait <= 0 && !p.getCooldowns().isOnCooldown(held)) {
                ClientPlayNetworking.send(new ModNetwork.Gun(p.hasInfiniteMaterials() || count(p, want) > 0 ? want : 9));
                wait = BulldogItem.LOAD; tries++;
            }
        }
        path(mc);
    }

    private static int count(net.minecraft.world.entity.player.Player p, int kind) {
        int n = 0;
        var item = BulldogItem.round(kind);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(item)) n += p.getInventory().getItem(i).getCount();
        return n;
    }
    private static Component name(int kind) { return new ItemStack(BulldogItem.round(kind)).getHoverName(); }

    /** The arc of a grenade fired now, flown until it meets the ground. */
    private static void path(Minecraft mc) {
        var p = mc.player;
        Vec3 look = p.getLookAngle(), right = new Vec3(-look.z, 0, look.x).normalize();
        boolean aimed = p.isUsingItem();
        Vec3 at = p.getEyePosition().add(look.scale(0.9)).add(right.scale(aimed ? 0.05 : 0.22)).add(0, aimed ? -0.06 : -0.16, 0), v = look.scale(BulldogItem.SPEED), from = at;
        fall = null; far = 0;
        for (int i = 0; i < 220; i++) {
            Vec3 to = at.add(v);
            var h = mc.level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (h.getType() != HitResult.Type.MISS) { fall = h.getLocation(); far = fall.distanceTo(from); return; }
            at = to; v = GrenadeEntity.step(v);
            if (at.y < mc.level.getMinY() - 8) return;
        }
    }

    private static final int GREEN = 0xFF7CFFB4, AMBER = 0xFFFFC24A, RED = 0xFFFF5A4A, DIM = 0xFF9AA7A0, BACK = 0x90101418;
    private static int tint(int kind) { float[] t = GunItem.TINT[Math.max(0, Math.min(kind, GrenadeEntity.KINDS))]; return 0xFF000000 | (int) (t[0] * 255) << 16 | (int) (t[1] * 255) << 8 | (int) (t[2] * 255); }

    private static void hud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!held(mc) || mc.options.hideGui || mc.screen != null || mc.player.isPassenger()) return;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), h = g.guiHeight();
        int d = BulldogItem.drum(mc.player.getMainHandItem()), n = BulldogItem.loaded(d);
        // where it will fall
        if (fall != null && mc.options.getCameraType().isFirstPerson()) {
            int[] s = HullClient.screen(mc, fall, pt);
            if (s != null) {
                boolean dud = far < GrenadeEntity.ARM && (n == 0 || BulldogItem.at(d, BulldogItem.next(d)) != GrenadeEntity.STICKY);     // the sticky one has no fuse to arm: it holds on at any distance
                int c = dud ? RED : n == 0 ? DIM : GREEN, x = s[0], y = s[1];
                g.fill(x - 7, y, x - 2, y + 1, c); g.fill(x + 3, y, x + 8, y + 1, c); g.fill(x, y - 7, x + 1, y - 2, c); g.fill(x, y + 3, x + 1, y + 8, c); g.fill(x, y, x + 1, y + 1, c);
                Component t = dud ? Component.translatable("hud.monolith_f35b.bulldog_close") : Component.translatable("hud.monolith_f35b.bulldog_far", (int) Math.round(far));
                g.drawString(mc.font, t, x + 11, y - 4, c, true);
            }
        }
        // the cylinder as the muzzle sees it, in the corner: the chamber that fires next at the top
        int cx = w - 34, cy = h - 34, cur = BulldogItem.cur(d);
        g.fill(cx - 26, cy - 26, cx + 27, cy + 27, BACK);
        for (int i = 0; i < BulldogItem.CHAMBERS; i++) {
            double a = Math.toRadians(-90 + 60 * ((i - cur + 6) % 6));
            int x = cx + (int) Math.round(Math.cos(a) * 16), y = cy + (int) Math.round(Math.sin(a) * 16), k = BulldogItem.at(d, i);
            g.fill(x - 5, y - 5, x + 6, y + 6, i == BulldogItem.next(d) ? 0xFFFFFFFF : 0xFF3A4440);
            g.fill(x - 4, y - 4, x + 5, y + 5, k == 0 ? 0xFF121516 : tint(k));
        }
        Component top = n == 0 ? Component.translatable("hud.monolith_f35b.bulldog_empty") : Component.translatable("hud.monolith_f35b.bulldog_next", name(BulldogItem.at(d, BulldogItem.next(d))), n);
        boolean free = mc.player.hasInfiniteMaterials();
        Component kind = Component.translatable("hud.monolith_f35b.bulldog_want", KeyBinds.VTOL.getTranslatedKeyMessage(), name(want), free ? Component.literal("\u221e") : Component.literal(Integer.toString(count(mc.player, want))));
        Component key = loading ? Component.translatable("hud.monolith_f35b.bulldog_loading") : Component.translatable("hud.monolith_f35b.bulldog_keys", KeyBinds.AFTERBURNER.getTranslatedKeyMessage());
        int right = cx - 32, wide = Math.max(mc.font.width(top), Math.max(mc.font.width(kind), mc.font.width(key)));
        g.fill(right - wide - 5, cy - 26, right + 3, cy + 16, BACK);
        g.drawString(mc.font, top, right - mc.font.width(top), cy - 22, n == 0 ? AMBER : 0xFFFFFFFF, true);
        g.drawString(mc.font, kind, right - mc.font.width(kind), cy - 9, tint(want), true);
        g.drawString(mc.font, key, right - mc.font.width(key), cy + 4, loading ? AMBER : DIM, true);
    }
}
