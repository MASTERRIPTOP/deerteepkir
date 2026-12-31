package com.monolith.f35b.client;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.light.Shine;
import com.monolith.f35b.client.mesh.RocketRenderer;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.space.RocketEntity;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import java.util.Map;
import java.util.WeakHashMap;

/** Smoke, light and thunder of a launch. */
public final class SpaceClient {
    private static final Map<RocketEntity, JetAir.Trail> TRAIL = new WeakHashMap<>();
    public static void init() { EntityRendererRegistry.register(MonolithF35B.ROCKET, RocketRenderer::new); RocketEntity.clientEffects = SpaceClient::tick; }

    private static void add(ClientLevel l, ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) { String few = Minecraft.getInstance().options.particles().get().name(); if (few.equals("DECREASED") && l.getRandom().nextInt(2) != 0 || few.equals("MINIMAL") && l.getRandom().nextInt(5) != 0) return; l.addAlwaysVisibleParticle(p, true, x, y, z, vx, vy, vz); }

    private static void tick(RocketEntity e) {
        var mc = Minecraft.getInstance(); if (!(e.level() instanceof ClientLevel l) || mc.player == null) return; RandomSource r = l.getRandom(); double t0 = e.since(0), x = e.getX(), y = e.getY(), z = e.getZ();
        if (e.state() == RocketEntity.COUNTS || e.state() == RocketEntity.STAND && e.fuel() > 4) { if (e.tickCount % 4 == 0) add(l, Fx.CLOUD, x + 1.5, y + 11 + r.nextDouble() * 3, z + r.nextGaussian() * 0.4, 0.05, -0.05, 0.02); return; }       // the cold of the oxygen
        if (e.state() != RocketEntity.FLIES) return; double t = t0 - RocketEntity.HOLD, high = RocketEntity.height(t), off = RocketEntity.drift(t), d = Math.sqrt(mc.player.distanceToSqr(x + off, y + high, z));
        if (t0 < 0) return; double near = Math.exp(-d / 130); BlastClient.shake = Math.max(BlastClient.shake, (float) (1.9 * near));
        if ((int) t0 % 40 == 0) { com.monolith.f35b.client.sound.Ear.shot(MonolithF35B.SND_LAUNCH, SoundSource.BLOCKS, x + off, y + high, z, 2.6f, 0.62f); if ((int) t0 == 0) com.monolith.f35b.client.sound.Ear.shot(MonolithF35B.SND_BLAST_BIG, SoundSource.BLOCKS, x, y, z, 1.6f, 0.7f); }
        if (t < 130) {                                                    // out of the trench and over the ground, in every direction
            int n = t < 40 ? 16 : 7; for (int i = 0; i < n; i++) { double a = r.nextDouble() * Math.PI * 2, s = 0.35 + r.nextDouble() * 0.9; add(l, i % 3 == 0 ? Fx.CAMPFIRE_COSY_SMOKE : Fx.CLOUD, x + Math.cos(a) * 2, y + 0.4 + r.nextDouble(), z + Math.sin(a) * 2, Math.cos(a) * s, 0.03 + r.nextDouble() * 0.10, Math.sin(a) * s); }
            int m = t < 0 ? 2 : t < 70 ? 4 : 2; for (int i = 0; i < m; i++) { boolean out = i % 2 == 0; double a = out ? Math.PI / 2 + r.nextGaussian() * 0.35 : r.nextDouble() * Math.PI * 2, s = out ? 0.9 + r.nextDouble() * 0.9 : 0.4 + r.nextDouble() * 0.7, b = out ? 9 : 3; add(l, Fx.STEAM, x + Math.cos(a) * b, y + 0.8 + r.nextDouble() * 1.6, z + Math.sin(a) * b, Math.cos(a) * s, 0.05 + r.nextDouble() * 0.12, Math.sin(a) * s); }          // most of it comes out where the trench ends
            for (int i = 0; i < n / 2; i++) add(l, Fx.CLOUD, x + r.nextGaussian(), y - 0.4, z + 8, r.nextGaussian() * 0.2, 0.25 + r.nextDouble() * 0.3, 0.7 + r.nextDouble() * 0.6);
        }
        double lean = RocketEntity.lean(t), bx = x + off - Math.sin(lean) * 3, by = y + high - 3; if (t < RocketEntity.T_CORE + 40) for (int i = 0; i < 6; i++) add(l, i % 2 == 0 ? Fx.CAMPFIRE_COSY_SMOKE : Fx.CLOUD, bx + r.nextGaussian() * 1.4, by - r.nextDouble() * RocketEntity.speed(t) / 20, z + r.nextGaussian() * 1.4, r.nextGaussian() * 0.03, -0.12, r.nextGaussian() * 0.03);
        var it = new java.lang.ref.WeakReference<>(e); JetAir.Trail s = TRAIL.computeIfAbsent(e, k -> JetAir.trail(150, 2.2f, 9f, 0.95f, 0.88f, pt -> { RocketEntity q = it.get(); if (q == null || q.isRemoved() || q.state() != RocketEntity.FLIES) return null; double u = q.since(pt) - RocketEntity.HOLD, a = RocketEntity.lean(u); return new V3(q.getX() + RocketEntity.drift(u) - Math.sin(a) * 4, q.getY() + RocketEntity.height(u) - 4 + (u > RocketEntity.T_CORE ? 15 : 0), q.getZ()); }));
        if (t > 6) s.put(bx, by - 1 + (t > RocketEntity.T_CORE ? 15 : 0), z, t > RocketEntity.T_CORE ? 0.35f : 1);
        if ((int) t0 % 2 == 0) Shine.flash(e, x + off, y + high + 1, z, 46, 1, 0.80f, 0.52f, 2.2f, 4);
    }
    private SpaceClient() { }
}
