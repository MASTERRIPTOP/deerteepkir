package com.monolith.f35b.client.suit;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.suit.Gear;
import com.monolith.f35b.suit.Gears;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** What the wearer sees: night, heat, marked enemies, the state of the cloak. */
public final class Visor {
    public static final int OFF = 0, NIGHT = 1, HEAT = 2;
    public static int mode;
    public static ModNetwork.SuitState cloak = new ModNetwork.SuitState(false, 0);
    private static float fade;

    public static void init() {
        for (Gear g : Gear.ALL.values()) ArmorRenderer.register(new GearRenderer(g), g.item);
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.SuitState.TYPE, (p, c) -> cloak = p);
        ClientTickEvents.END_CLIENT_TICK.register(Visor::tick);
        HudElementRegistry.addFirst(MonolithF35B.id("suit_visor"), Visor::tint);
        HudElementRegistry.addLast(MonolithF35B.id("suit_hud"), Visor::hud);
    }
    private static void send(int what) { ClientPlayNetworking.send(new ModNetwork.SuitAct(what)); }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) { mode = OFF; cloak = new ModNetwork.SuitState(false, 0); return; }
        while (KeyBinds.CLOAK.consumeClick()) if (Gear.cloak(p) != 0) send(Gears.CLOAK);
        while (KeyBinds.VISION.consumeClick()) if (Gear.vision(p)) {
            mode = (mode + 1) % (Gear.heat(p) ? 3 : 2); p.playSound(MonolithF35B.SND_LOCK, .4f, mode == OFF ? .7f : mode == NIGHT ? 1.2f : 1.6f); send(mode == OFF ? Gears.NIGHT_OFF : Gears.NIGHT_ON);
        }
        if (mode != OFF && !Gear.vision(p) || mode == HEAT && !Gear.heat(p)) mode = OFF;
        fade += ((mode != OFF ? 1 : 0) - fade) * .3f;
        if (!mc.isPaused()) for (Player q : mc.level.players()) {                               // a trace of what the armour is made of
            Gear s = Gear.suit(q);
            if (s == null || q.isInvisible() || q == p && mc.options.getCameraType().isFirstPerson() || q.tickCount % 5 != 0) continue;
            double x = q.getRandomX(.7), y = q.getY() + q.getRandom().nextDouble() * 1.9, z = q.getRandomZ(.7);
            var what = s == Gear.MONOLITH ? ParticleTypes.END_ROD : s == Gear.REAPER ? ParticleTypes.ASH : s == Gear.OBELISK ? ParticleTypes.PORTAL : s == Gear.CHERENKOV ? ParticleTypes.GLOW : s == Gear.SARCOPHAGUS && q.tickCount % 15 == 0 ? ParticleTypes.SMOKE : null;
            if (what != null) mc.level.addParticle(what, x, y, z, 0, .02, 0);
        }
    }

    private static boolean warm(Entity e) { return e instanceof LivingEntity l && l.isAlive() && !(e instanceof ArmorStand) && e != Minecraft.getInstance().player; }
    /** Outlined through walls: everything warm in the heat mode, every enemy for a helmet with markers. */
    public static boolean marked(Entity e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !warm(e)) return false;
        return mode == HEAT && e.distanceToSqr(p) < 96 * 96 || e instanceof Enemy && e.distanceToSqr(p) < 48 * 48 && Gear.marks(p);
    }
    public static int color(Entity e) { return e instanceof Enemy ? 0xFF3020 : e instanceof Player ? 0xFFF0B0 : 0xFFA030; }

    private static void tint(GuiGraphics g, DeltaTracker d) {
        if (fade < .02f || mode == OFF) return;
        int w = g.guiWidth(), h = g.guiHeight(); boolean n = mode == NIGHT;
        g.fill(0, 0, w, h, (int) (fade * (n ? 34 : 84)) << 24 | (n ? 0x40FF70 : 0x1C1048));
        int edge = (int) (fade * 120) << 24;
        g.fillGradient(0, 0, w, h / 5, edge, 0); g.fillGradient(0, h - h / 5, w, h, 0, edge);
    }

    private static void hud(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || p.isPassenger()) return;
        int c = Gear.cloak(p); boolean v = Gear.vision(p);
        if (c == 0 && !v) return;
        Gear s = Gear.suit(p) != null ? Gear.suit(p) : Gear.helm(p); int col = 0xFF000000 | s.color, y = g.guiHeight() - 74, dim = 0xFF8C9094;
        Component a = null, b = null; int ca = dim, cb = dim;
        if (v) { a = Component.translatable("hud.monolith_f35b.suit_vision" + mode, KeyBinds.VISION.getTranslatedKeyMessage()); if (mode != OFF) ca = col; }
        if (c != 0) {
            int sec = Math.ceilDiv(Math.max(0, cloak.ticks()), 20); var key = KeyBinds.CLOAK.getTranslatedKeyMessage();
            b = cloak.on() ? cloak.ticks() < 0 ? Component.translatable("hud.monolith_f35b.suit_cloak_on", key) : Component.translatable("hud.monolith_f35b.suit_cloak_for", key, sec)
                    : cloak.ticks() > 0 ? Component.translatable("hud.monolith_f35b.suit_cloak_rest", sec) : Component.translatable("hud.monolith_f35b.suit_cloak", key);
            if (cloak.on()) cb = col; else if (cloak.ticks() <= 0) cb = 0xFFE4E6E8;
        }
        int wide = Math.max(a == null ? 0 : mc.font.width(a), b == null ? 0 : mc.font.width(b)), x = g.guiWidth() - wide - 14;
        g.fill(x - 6, y - 4, g.guiWidth() - 6, y + (a != null && b != null ? 22 : 11), 0x90101312); g.fill(x - 6, y - 4, x - 4, y + (a != null && b != null ? 22 : 11), col);
        if (a != null) { g.drawString(mc.font, a, x, y, ca, true); y += 12; }
        if (b != null) g.drawString(mc.font, b, x, y, cb, true);
    }
    private Visor() { }
}
