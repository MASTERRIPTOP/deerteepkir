package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.RaskolEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Pulses, repulsor waves and dead electronics, as seen from anywhere. */
public final class JamClient {
    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Jammed.TYPE, (p, ctx) -> {
            var l = Minecraft.getInstance().level;
            if (l != null) Jam.hitClient(p.id(), l.getGameTime() + p.ticks());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(Jam::clearClient));
        ClientTickEvents.END_CLIENT_TICK.register(JamClient::sparks);
        HudElementRegistry.addLast(MonolithF35B.id("jam_hud"), JamClient::hud);
    }

    private static void sparks(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        var r = mc.level.getRandom();
        for (Entity e : mc.level.getEntities((Entity) null, mc.player.getBoundingBox().inflate(120), e -> e instanceof MonolithVehicle && Jam.on(e)))
            for (int i = 0; i < 4; i++)
                mc.level.addParticle(i == 3 ? ParticleTypes.SMOKE : ParticleTypes.ELECTRIC_SPARK, e.getX() + r.nextGaussian() * 1.6, e.getY() + r.nextDouble() * 2, e.getZ() + r.nextGaussian() * 1.6,
                        r.nextGaussian() * 0.3, r.nextDouble() * 0.3, r.nextGaussian() * 0.3);
    }

    private static void hud(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !(mc.player.getVehicle() instanceof MonolithVehicle)) return;
        int left = Jam.left(mc.player.getVehicle());
        if (left <= 0) return;
        int w = g.guiWidth(), h = g.guiHeight();
        var r = mc.level.getRandom();
        for (int i = 0; i < 24; i++) {                                    // torn lines across the screen
            int y = r.nextInt(h), x = r.nextInt(w), n = 20 + r.nextInt(w / 3);
            g.fill(x, y, Math.min(w, x + n), y + 1 + r.nextInt(2), (0x30 + r.nextInt(0x50)) << 24 | 0xB8D8FF);
        }
        var t = TankHud.t("jammed", (left + 19) / 20);
        int tw = mc.font.width(t);
        g.fill(w / 2 - tw / 2 - 6, h / 3 - 5, w / 2 + tw / 2 + 6, h / 3 + 13, 0xB0100406);
        TankHud.text(g, w / 2 - tw / 2, h / 3, t, TankHud.RED);
    }

    private static void sound(RaskolEntity t, SoundEvent e, float pitch) { t.level().playLocalSound(t.getX(), t.getY() + 1, t.getZ(), e, SoundSource.NEUTRAL, 1f, pitch, false); }

    /** Called every tick for a Raskol: starts the rings when a counter moves. */
    static void raskol(RaskolEntity t, float[] v, float[] w) {
        if (t.tickCount < 10) return;
        var mc = Minecraft.getInstance();
        var l = t.level();
        if (v[RaskolEntity.WAVES] > w[RaskolEntity.WAVES]) {
            sound(t, MonolithF35B.SND_REPULSE, 0.85f);
            if (t == TankClient.tank) BlastClient.shake = Math.max(BlastClient.shake, 0.9f);
            for (int i = 0; i < 160; i++) {                               // a wall of air and dust running outwards
                double a = i * Math.PI / 80, c = Math.cos(a), s = Math.sin(a), k = 0.9 + (i % 4) * 0.12;
                l.addAlwaysVisibleParticle(i % 4 == 0 ? ParticleTypes.ELECTRIC_SPARK : i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.POOF, true, t.getX() + c * 3, t.getY() - 0.6 + (i % 4) * 0.5, t.getZ() + s * 3, c * k, 0.04, s * k);
            }
        }
        if (v[RaskolEntity.PULSES] > w[RaskolEntity.PULSES]) {
            sound(t, MonolithF35B.SND_EMP, 1f);
            if (mc.player != null) {
                double d = Math.sqrt(mc.player.distanceToSqr(t));
                if (d < 90) BlastClient.flash = Math.max(BlastClient.flash, (float) (0.45 * (1 - d / 90)));
                if (d < 90) BlastClient.shake = Math.max(BlastClient.shake, (float) (1.6 * (1 - d / 90)));
            }
        }
        double gone = RaskolEntity.EMP_TIME - v[RaskolEntity.EMP_CD];          // how long ago the pulse left
        if (v[RaskolEntity.EMP_CD] > 0 && gone < 0.8) {
            double rad = 2 + gone / 0.8 * RaskolEntity.EMP_REACH;
            V3 m = t.mast();
            var dust = new DustParticleOptions(0xFF3A2C, 3f);
            for (int i = 0, n = (int) Math.min(220, 40 + rad * 5); i < n; i++) {
                double a = i * Math.PI * 2 / n, x = m.x + Math.cos(a) * rad, z = m.z + Math.sin(a) * rad, y = m.y - 1.5 + (i % 5) * 0.8;
                l.addAlwaysVisibleParticle(i % 3 == 0 ? dust : ParticleTypes.ELECTRIC_SPARK, true, x, y, z, Math.cos(a) * 0.5, 0.02, Math.sin(a) * 0.5);
            }
        }
    }

    private JamClient() { }
}
