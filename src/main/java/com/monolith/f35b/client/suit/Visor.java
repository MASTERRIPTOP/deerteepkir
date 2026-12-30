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
    public static ModNetwork.SuitState cloak = ModNetwork.SuitState.NONE;
    private static float fade;
    private static int here;
    private static boolean asked, call;
    /** The server lets us in: nothing of ours comes up by itself before that, or it would stand in front of the chat where the password is typed. */
    private static boolean heard;

    public static void init() {
        for (Gear g : Gear.ALL.values()) ArmorRenderer.register(new GearRenderer(g), g.item);
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.SuitState.TYPE, (p, c) -> cloak = p);
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Heard.TYPE, (p, c) -> heard = true);
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((d, c) -> d.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("soldier").executes(x -> { call = true; return 1; })));
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Roster.TYPE, (r, c) -> { var mc = c.client(); if (mc.screen instanceof RosterScreen s) s.update(r.men()); else if (mc.screen instanceof LookScreen s) mc.setScreen(new RosterScreen(s, r.men())); });
        Dress.init();
        ClientTickEvents.END_CLIENT_TICK.register(Visor::tick);
        HudElementRegistry.addFirst(MonolithF35B.id("suit_visor"), Visor::tint);
        HudElementRegistry.addLast(MonolithF35B.id("suit_hud"), Visor::hud);
    }
    /** As if he had just come into the world. */
    public static void askAgain() { asked = false; }
    /** A server that meets him with a window of its own asks for the flag there. */
    public static void askedAlready() { asked = true; }
    private static void send(int what) { ClientPlayNetworking.send(new ModNetwork.SuitAct(what)); }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) { mode = OFF; cloak = ModNetwork.SuitState.NONE; here = 0; asked = heard = false; return; }
        PaintScreen.after(p);
        boolean open = call; call = false; while (KeyBinds.LOOK.consumeClick()) open = true;
        if (++here == 20 && ClientPlayNetworking.canSend(ModNetwork.SuitAct.TYPE)) send(Gears.HERE);
        if (here > 60 && heard && !asked && mc.screen == null) { asked = true; open |= LookScreen.ask && ClientPlayNetworking.canSend(ModNetwork.LookPick.TYPE) && !p.hasAttached(com.monolith.f35b.suit.Look.TYPE); }
        if (open && mc.screen == null && !p.isSpectator()) {
            Entity v = p.getVehicle();
            if (v == null || !com.monolith.f35b.suit.Livery.takes(v)) mc.setScreen(new LookScreen()); else if (v.getControllingPassenger() == p) mc.setScreen(new PaintScreen(v)); else p.displayClientMessage(Component.translatable("look.monolith_f35b.driver_only"), true);
        }
        while (KeyBinds.CLOAK.consumeClick()) if (Gear.cloak(p) != 0) send(Gears.CLOAK);
        while (KeyBinds.PULSE.consumeClick()) { Gear g = Gear.suit(p); if (g != null && (g.pulse || g.wave)) send(Gears.PULSE); }
        if (!com.monolith.f35b.client.CrewClient.seated() || !KeyBinds.PACK.same(KeyBinds.SEAT)) while (KeyBinds.PACK.consumeClick()) if (!com.monolith.f35b.suit.PackItem.carried(p).isEmpty()) send(Gears.PACK_OPEN);
        while (KeyBinds.VISION.consumeClick()) if (Gear.vision(p)) {
            mode = (mode + 1) % (Gear.heat(p) ? 3 : 2); p.playSound(MonolithF35B.SND_LOCK, .4f, mode == OFF ? .7f : mode == NIGHT ? 1.2f : 1.6f); send(mode == OFF ? Gears.NIGHT_OFF : Gears.NIGHT_ON);
        }
        if (mode != OFF && !Gear.vision(p) || mode == HEAT && !Gear.heat(p)) mode = OFF;
        fade += ((mode != OFF ? 1 : 0) - fade) * .3f;
    }

    private static boolean warm(Entity e) { return e instanceof LivingEntity l && l.isAlive() && !(e instanceof ArmorStand) && e != Minecraft.getInstance().player; }
    /** Outlined through walls: everything warm in the heat mode, every enemy for a helmet with markers. */
    public static boolean marked(Entity e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !warm(e)) return false;
        return mode == HEAT && e.distanceToSqr(p) < 96 * 96 && !com.monolith.f35b.suit.Exos.cold(e) || e instanceof Enemy && e.distanceToSqr(p) < 48 * 48 && Gear.marks(p);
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
        int c = Gear.cloak(p); boolean v = Gear.vision(p); Gear a = Gear.suit(p), s = a != null ? a : Gear.helm(p);
        com.monolith.f35b.suit.Exo exo = com.monolith.f35b.suit.Exo.of(p); if (s == null && exo.empty()) return;
        int col = 0xFF000000 | (exo.body() != null ? exo.body().colour : s != null ? s.color : 0x58D888), dim = 0xFF8C9094, pale = 0xFFDADCDC;
        java.util.List<Component> l = new java.util.ArrayList<>(); java.util.List<Integer> k = new java.util.ArrayList<>();
        if (a != null && com.monolith.f35b.suit.Plate.limit(a) > 0) {
            var set = com.monolith.f35b.suit.Plate.in(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST));
            for (boolean f : new boolean[]{true, false}) {
                var q = set.plate(f); int left = set.left(f);
                l.add(q == null ? t(f ? "plate_no_chest" : "plate_no_back") : t(f ? "plate_chest" : "plate_back", q.title(), left)); k.add(q == null ? dim : left < 25 ? 0xFFC04030 : left < 60 ? 0xFFD0A040 : pale);
            }
        }
        if (exo.body() != null) { int left = exo.charge() / 100; l.add(t("exo_charge", left)); k.add(left < 15 ? 0xFFC04030 : left < 40 ? 0xFFD0A040 : pale); }
        if (exo.has(com.monolith.f35b.suit.Exo.Mod.SHIELD)) { l.add(t("exo_shield", cloak.energy(), com.monolith.f35b.suit.Exos.SHIELD)); k.add(!exo.live() ? dim : cloak.energy() < 4 ? 0xFFC04030 : cloak.energy() < com.monolith.f35b.suit.Exos.SHIELD ? col : pale); }
        if (exo.has(com.monolith.f35b.suit.Exo.Mod.AUTO)) { var z = exo.magazine(); var q = Component.empty(); for (int i = 0; i < com.monolith.f35b.suit.Exo.ROOM; i++) { var w = i < z.size() ? com.monolith.f35b.suit.Exo.shot(z.get(i)) : null; q.append(Component.literal("■").withColor(w == null ? 0x454C4A : w.colour)); } l.add(t("exo_shots", q, KeyBinds.INJECT.getTranslatedKeyMessage())); k.add(z.isEmpty() ? dim : pale); }
        if (a != null && a.shield > 0) { l.add(t("suit_shield", cloak.shield(), a.shield)); k.add(cloak.shield() == 0 ? 0xFFC04030 : cloak.shield() < a.shield ? col : pale); }
        if (a != null && a.medic > 0) { l.add(cloak.medic() > 0 ? t("suit_medic_rest", sec(cloak.medic())) : t("suit_medic")); k.add(cloak.medic() > 0 ? dim : pale); }
        if (a != null && (a.pulse || a.wave)) { l.add(cloak.pulse() > 0 ? t("suit_pulse_rest", sec(cloak.pulse())) : t("suit_pulse", KeyBinds.PULSE.getTranslatedKeyMessage())); k.add(cloak.pulse() > 0 ? dim : pale); }
        if (v) { l.add(t("suit_vision" + mode, KeyBinds.VISION.getTranslatedKeyMessage())); k.add(mode != OFF ? col : dim); }
        if (c != 0) {
            var key = KeyBinds.CLOAK.getTranslatedKeyMessage(); int q = sec(Math.max(0, cloak.ticks()));
            l.add(cloak.on() ? cloak.ticks() < 0 ? t("suit_cloak_on", key) : t("suit_cloak_for", key, q) : cloak.ticks() > 0 ? t("suit_cloak_rest", q) : t("suit_cloak", key));
            k.add(cloak.on() ? col : cloak.ticks() > 0 ? dim : pale);
        }
        if (l.isEmpty()) return;
        int wide = 0; for (Component q : l) wide = Math.max(wide, mc.font.width(q));
        float k75 = .75f; int gw = (int) (g.guiWidth() / k75), x = gw - wide - 12, h = l.size() * 11, y = (int) ((g.guiHeight() - 44) / k75) - h;
        g.pose().pushMatrix(); g.pose().scale(k75, k75);
        g.fill(x - 6, y - 4, gw - 6, y + h, 0x80101312); g.fill(x - 6, y - 4, x - 4, y + h, col);
        for (int i = 0; i < l.size(); i++) g.drawString(mc.font, l.get(i), x, y + i * 11, k.get(i), true);
        g.pose().popMatrix();
    }
    private static Component t(String n, Object... a) { return Component.translatable("hud.monolith_f35b." + n, a); }
    private static int sec(int ticks) { return Math.ceilDiv(ticks, 20); }
    private Visor() { }
}
