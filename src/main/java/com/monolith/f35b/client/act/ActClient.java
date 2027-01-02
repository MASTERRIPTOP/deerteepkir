package com.monolith.f35b.client.act;

import com.monolith.f35b.act.Acts;
import com.monolith.f35b.act.Captive;
import com.monolith.f35b.act.Stance;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** This side's knowledge of who does what with his body, and the little that the player's own game has to do about it. */
public final class ActClient {
    /** What the model of one body is told for one picture. */
    public static final class Mien { public int act, bits; public float age, walk, pace; /** How far his radio is at his mouth, 0 to 1. */ public float air; /** Nothing in the hand he works with. */ public boolean bare; /** What both hands do with a thing, how much of it, and whether he does it with the left one. */ public Handwork.Hands hands; public float handsK; public boolean lefty; }
    public interface Has { Mien monolith$mien(); void monolith$mien(Mien m); }

    /** Steps of somebody who is led: he rides a hand, and the game gives a rider no steps. Entity id -> {distance gone, speed}. */
    private static final Map<Integer, float[]> STEPS = new HashMap<>();
    /** Whoever speaks into a radio, or has just stopped: entity id -> {how far it is up, a tick ago}. */
    private static final Map<Integer, float[]> AIR = new HashMap<>();
    private static long turned = Long.MIN_VALUE; private static float turnLeft, turnStep; private static boolean jumped;

    public static void init() { ClientTickEvents.END_CLIENT_TICK.register(ActClient::tick); Climb.init(); HandsClient.init(); }

    /** The server's table, whole: whoever is not in it does nothing. */
    public static void told(CompoundTag t) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null) { Acts.HERE.clear(); return; }
        int[] id = t.getIntArray("id").orElse(new int[0]), act = t.getIntArray("act").orElse(new int[0]), age = t.getIntArray("age").orElse(new int[0]), bits = t.getIntArray("bits").orElse(new int[0]);
        long now = mc.level.getGameTime(); Set<Integer> seen = new HashSet<>(), resized = new HashSet<>();
        for (int i = 0; i < id.length && i < act.length && i < age.length && i < bits.length; i++) {
            seen.add(id[i]); long[] was = Acts.HERE.get(id[i]); long since = now - age[i];
            if (((was == null ? 0 : was[2]) ^ bits[i]) >> Stance.SHIFT != 0) resized.add(id[i]);              // he sat down or got up: his body is another size now
            if (was != null && was[0] == act[i] && Math.abs(was[1] - since) < 12) since = was[1];              // the same thing, told again: its clock is not set anew
            Acts.HERE.put(id[i], new long[]{act[i], since, bits[i]});
        }
        for (Map.Entry<Integer, long[]> e : Acts.HERE.entrySet()) if (!seen.contains(e.getKey()) && e.getValue()[2] >> Stance.SHIFT != 0) resized.add(e.getKey());
        Acts.HERE.keySet().removeIf(k -> !seen.contains(k)); STEPS.keySet().removeIf(k -> !seen.contains(k));
        for (int k : resized) { Entity e = mc.level.getEntity(k); if (e != null) e.refreshDimensions(); }
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { if (!Acts.HERE.isEmpty()) Acts.HERE.clear(); STEPS.clear(); AIR.clear(); return; }
        for (var p : mc.level.players()) { boolean on = com.monolith.f35b.client.voice.Talker.onAir(p); float[] a = AIR.get(p.getId()); if (a == null) { if (!on) continue; AIR.put(p.getId(), a = new float[2]); } a[1] = a[0]; a[0] = Math.max(0, Math.min(1, a[0] + (on ? 0.22f : -0.16f))); if (a[0] == 0 && a[1] == 0) AIR.remove(p.getId()); }
        for (Map.Entry<Integer, long[]> e : Acts.HERE.entrySet()) {
            if ((e.getValue()[2] & Captive.LED) == 0) continue;
            Entity who = mc.level.getEntity(e.getKey()); if (who == null) continue;
            double dx = who.getX() - who.xo, dz = who.getZ() - who.zo; float d = (float) Math.sqrt(dx * dx + dz * dz); float[] s = STEPS.computeIfAbsent(e.getKey(), k -> new float[2]);
            s[0] += Math.min(d, 0.6f) * 4; s[1] += (Math.min(1, d * 5) - s[1]) * 0.4f;
        }
        // the key that lays him flat, and the jump that gets him up from wherever he sits or lies
        while (com.monolith.f35b.client.KeyBinds.PRONE.consumeClick()) if (mc.screen == null && mc.player.getVehicle() == null) com.monolith.f35b.client.os.Os.send("stance", "kind", Stance.PRONE);
        boolean jump = mc.options.keyJump.isDown();
        if (jump && !jumped && mc.screen == null && Stance.of(mc.player) != Stance.NONE) com.monolith.f35b.client.os.Os.send("stance", "kind", Stance.NONE);
        jumped = jump;
        // a turn on the spot is made by the one who turns: his own game swings him round, the others see it as they see any turn
        long[] me = Acts.HERE.get(mc.player.getId()); Acts.Act a = me == null ? null : Acts.of((int) me[0]);
        if (a != null && a.kind() == Acts.TURN && me[1] != turned && mc.level.getGameTime() - me[1] < 10) { turned = me[1]; turnLeft = a.turn(); turnStep = a.turn() / 10f; }
        if (turnLeft != 0) {
            float step = Math.abs(turnLeft) < Math.abs(turnStep) ? turnLeft : turnStep; turnLeft -= step;
            mc.player.setYRot(mc.player.getYRot() + step); mc.player.setYHeadRot(mc.player.getYHeadRot() + step); mc.player.yRotO += step; mc.player.yHeadRotO += step;
        }
        // tied or stunned, the keys of his hands do nothing: whatever was held down is let go
        if (Captive.bound(mc.player) && mc.screen != null && (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen || mc.screen instanceof com.monolith.f35b.client.os.OsScreen)) { mc.player.closeContainer(); mc.setScreen(null); mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable("captive.monolith_f35b.no_hands"), true); }
        if (Captive.held(mc.player)) { mc.options.keyAttack.setDown(false); mc.options.keyUse.setDown(false); mc.options.keySprint.setDown(false); }
    }

    /** For the picture of one body. */
    public static Mien of(Entity e, float pt) {
        long[] m = Acts.HERE.get(e.getId()); float[] air = AIR.get(e.getId()); if (m == null && air == null && !HandsClient.busy(e)) return null;
        Mien q = new Mien(); HandsClient.fill(e, q, pt); if (air != null) q.air = air[1] + (air[0] - air[1]) * pt; if (m != null) { q.act = (int) m[0]; q.bits = (int) m[2]; q.age = Math.max(0, e.level().getGameTime() - m[1] + pt); }
        float[] s = STEPS.get(e.getId()); if (s != null) { q.walk = s[0]; q.pace = s[1]; }
        q.bare = !(e instanceof net.minecraft.world.entity.LivingEntity l) || l.getMainHandItem().isEmpty();
        return q;
    }
    private ActClient() { }
}
