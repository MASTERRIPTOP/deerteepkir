package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.AutoFlight;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/** The autopilot as the pilot meets it: a key, a map with points, and a line on the display. */
public final class AutoClient {
    private static final List<int[]> TARGETS = new ArrayList<>();
    private static AircraftEntity last;
    private static int leg, grip, height = 120, tell;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.RunSay.TYPE, (p, ctx) -> { var l = ctx.client().level; if (l != null && l.getEntity(p.id()) instanceof AircraftEntity jet) { if (p.kind() == 1) jet.auto.landAnswer(p.clear()); else jet.auto.answer(p.clear()); } });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.AutoPlan.TYPE, (p, ctx) -> {
            var l = ctx.client().level;
            if (l != null && l.getEntity(p.id()) instanceof AircraftEntity jet) {
                jet.plan(p); leg = jet.auto.leg; height = (int) jet.auto.height;
                push = new V3(p.vx(), p.vy(), p.vz()); pushed = jet.getId();
                if (jet == F35BClient.localJet) adopt(jet);           // what can be seen from outside is slower than what the wing feels
            }
        });
    }

    private static V3 push;
    private static int pushed;
    /** The man who sits down goes on with the speed that the server knows. */
    static void adopt(AircraftEntity jet) {
        if (push != null && pushed == jet.getId() && push.len() > 20) { jet.st.vel = push; jet.st.onGround = false; }
        push = null;
    }

    /** V: off when it is on, the map when it is off. */
    public static void key(Minecraft mc, AircraftEntity jet) {
        if (jet.auto.on()) { release(jet); return; }
        if (last != jet) { last = jet; TARGETS.clear(); }
        mc.setScreen(new FireMapScreen(BOARD));
    }

    static void release(AircraftEntity jet) {
        jet.auto.off(); send(jet);
        jet.level().playLocalSound(jet.getX(), jet.getY(), jet.getZ(), MonolithF35B.SND_SERVO, net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 0.7f, false);
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.translatable("hud.monolith_f35b.auto_off"), true);
    }

    static void send(AircraftEntity jet) { leg = jet.auto.leg; tell = 0; ClientPlayNetworking.send(jet.plan()); }

    public static void engage(AircraftEntity jet, int mode, List<int[]> way, int h) {
        jet.auto.points.clear();
        for (int[] a : way) jet.auto.points.add(new double[]{a[0] + 0.5, a[1] + 0.5});
        jet.auto.height = h;
        jet.auto.start(mode, jet.st);
        send(jet);
        jet.level().playLocalSound(jet.getX(), jet.getY(), jet.getZ(), MonolithF35B.SND_SERVO, net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 1.5f, false);
    }

    /** Before the aircraft moves. True while the autopilot has the stick. */
    static boolean tick(Minecraft mc, AircraftEntity jet, int seated) {
        if (!jet.auto.on()) { grip = 0; return false; }
        if (jet.auto.ask == 1) { jet.auto.ask = 2; ClientPlayNetworking.send(new ModNetwork.RunAsk(jet.getId(), jet.getX(), jet.getZ(), (float) jet.auto.cx, (float) jet.auto.cz, (float) jet.auto.need, (float) (jet.airframe().span * 0.5 + 1.5), 0)); }      // the far end of the run is the server's to see
        if (jet.auto.strip == 1) { jet.auto.strip = 2; ClientPlayNetworking.send(new ModNetwork.RunAsk(jet.getId(), jet.auto.askX, jet.auto.askZ, (float) jet.auto.askDx, (float) jet.auto.askDz, (float) jet.auto.landNeed, (float) (jet.airframe().span * 0.5 + 1.5), 1)); }      // and the strip it is to come down on
        if (jet.auto.strip == 4 && !told4) { told4 = true; var p = mc.player; if (p != null) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.auto_no_strip", (int) jet.auto.landNeed), true); p.displayClientMessage(Component.translatable("hud.monolith_f35b.auto_no_strip_long", (int) jet.auto.landNeed), false); } } else if (jet.auto.strip != 4) told4 = false;
        var o = mc.options;
        boolean hands = mc.screen == null && seated > 20 && (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown());
        grip = hands ? grip + 1 : 0;
        if (grip > 5) { release(jet); return false; }                               // somebody wants to fly himself
        double lift = mc.screen == null ? (KeyBinds.UP.isDown() ? 1 : 0) - (KeyBinds.DOWN.isDown() ? 1 : 0) : 0;
        if (lift != 0) { jet.auto.height = Math.max(40, Math.min(600, jet.auto.height + lift)); height = (int) jet.auto.height; tell = 1; }
        else if (tell > 0 && ++tell > 8) send(jet);
        return true;
    }

    private static boolean told4;
    /** After it has moved. */
    static void after(AircraftEntity jet, boolean was) {
        if (was && !jet.auto.on()) { ClientPlayNetworking.send(jet.plan()); var p = Minecraft.getInstance().player; boolean none = jet.auto.phase == AutoFlight.NO_ROOM;
            if (p != null) { p.displayClientMessage(none ? Component.translatable("hud.monolith_f35b.auto_no_room", (int) jet.auto.need, (int) jet.auto.room) : Component.translatable("hud.monolith_f35b.auto_landed"), true); if (none) p.displayClientMessage(Component.translatable("hud.monolith_f35b.auto_no_room_long", (int) jet.auto.need, (int) jet.auto.room), false); } }
        else if (jet.auto.on() && leg != jet.auto.leg) send(jet);
    }

    /** What it is doing, in words; null when it is off. */
    static Component words(AircraftEntity jet) {
        AutoFlight a = jet.auto;
        if (!a.on()) return null;
        String k = switch (a.phase) { case AutoFlight.LINING -> "line"; case AutoFlight.LOOKING -> "look"; case AutoFlight.ROLLING -> "roll"; case AutoFlight.CLIMBING -> "climb"; case AutoFlight.EN_ROUTE -> "leg"; case AutoFlight.CIRCLING -> a.strip == 4 ? "no_strip_hud" : "circle"; case AutoFlight.APPROACH -> "approach";
            case AutoFlight.GLIDE -> "glide"; case AutoFlight.FLARE -> "flare"; case AutoFlight.BRAKING -> "brake"; default -> "hold"; };
        return Component.translatable("hud.monolith_f35b.auto_" + k, a.leg + 1, (int) a.left(new V3(jet.getX(), jet.getY(), jet.getZ())), (int) a.height);
    }

    public static final FireMapScreen.Board BOARD = new FireMapScreen.Board() {
        private AircraftEntity jet() { return F35BClient.localJet; }
        public Entity vehicle() { return jet(); }
        public V3 nose() { return jet().st.q.forward(); }
        public List<int[]> targets() { return TARGETS; }
        public int min() { return 0; }
        public int max() { return 60000; }
        public boolean add(int x, int z) { return TARGETS.size() < 60 && TARGETS.add(new int[]{x, z, height}); }
        public void fire(boolean all) { if (jet() != null && !TARGETS.isEmpty()) engage(jet(), all ? AutoFlight.ROUTE : AutoFlight.LAND, TARGETS, height); }
        public boolean ready() { return !TARGETS.isEmpty(); }
        public boolean launching() { return false; }
        public double reload() { return 0; }
        public Component ammo() { return Component.translatable("hud.monolith_f35b.auto_title"); }
        public int rounds() { return 1; }
        public void swap() { if (jet() != null) engage(jet(), AutoFlight.HOLD, List.of(), height); Minecraft.getInstance().setScreen(null); }
        public boolean single() { return true; }
        public boolean chain() { return true; }
        public boolean plane() { return true; }
        public int height() { return height; }
        public void height(int h) { height = Math.max(40, Math.min(600, h)); }
        public Component swapText() { return Component.translatable("hud.monolith_f35b.auto_keep"); }
        public String fireKey() { return "auto_go"; }
        public String oneKey() { return "auto_land"; }
    };
    private AutoClient() { }
}
