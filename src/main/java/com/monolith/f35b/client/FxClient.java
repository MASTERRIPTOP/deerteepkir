package com.monolith.f35b.client;

import com.monolith.f35b.Fx;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** Soft pictures that grow, turn, cool down and fade. */
public final class FxClient {
    private static final int FIRE = 0, PUFF = 1, SPARK = 2, FLASH = 3;
    private static SpriteSet balls;

    /** @param size metres at birth, @param grow times that at the end, @param rise blocks a tick it gains, @param drag what is left of the speed, @param from,to life in ticks */
    private record Kind(int what, float size, float grow, float rise, float drag, int from, int to, float shade, float alpha) { }

    private static final class Soft extends SingleQuadParticle {
        private final Kind k;
        private final SpriteSet set;
        private final float born, spin;
        Soft(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, SpriteSet set, Kind k, RandomSource r, float scale) {
            super(l, x, y, z, k.what == PUFF ? set.get(r) : set.first());
            this.k = k; this.set = set;
            xd = vx; yd = vy; zd = vz;
            lifetime = k.from + r.nextInt(Math.max(1, k.to - k.from));
            born = quadSize = k.size * scale * (0.75f + r.nextFloat() * 0.5f) * 0.5f;
            friction = k.drag; gravity = 0;
            hasPhysics = k.what == SPARK;
            boolean upright = k.what == FIRE && set != balls;
            roll = oRoll = upright ? (r.nextFloat() - 0.5f) * 0.3f : r.nextFloat() * 6.28f;
            spin = upright || k.what == SPARK ? 0 : (r.nextFloat() - 0.5f) * (k.what == FIRE ? 0.10f : 0.035f);
            float s = k.shade * (0.85f + r.nextFloat() * 0.3f);
            if (k.what == PUFF) setColor(Math.min(1, s * 1.03f), Math.min(1, s), Math.min(1, s * 0.96f));
            show(0);
        }
        private void show(float t) {
            alpha = switch (k.what) { case PUFF -> k.alpha * Math.min(1, t * 9 + 0.25f) * (1 - t) * (1.35f - 0.35f * t); case SPARK -> 1 - t * t; case FLASH -> (1 - t) * (1 - t); default -> Math.min(1, (1 - t) * 4); };
            alpha = Math.max(0, Math.min(1, alpha));
            quadSize = born * (k.what == SPARK ? 1 - 0.7f * t : 1 + (k.grow - 1) * (1 - (1 - t) * (1 - t)));
        }
        @Override public void tick() {
            xo = x; yo = y; zo = z; oRoll = roll;
            if (age++ >= lifetime) { remove(); return; }
            yd += k.rise;
            move(xd, yd, zd);
            xd *= friction; yd *= friction; zd *= friction;
            roll += spin;
            float t = age / (float) lifetime;
            if (k.what == FIRE) setSpriteFromAge(set);
            show(t);
        }
        @Override protected Layer getLayer() { return Layer.TRANSLUCENT; }
        @Override protected int getLightColor(float pt) { return k.what == PUFF ? super.getLightColor(pt) : 0xF000F0; }
    }

    private static final Kind TONGUE = new Kind(FIRE, 0.95f, 1.15f, 0.002f, 0.90f, 12, 24, 1, 1), JET = new Kind(FIRE, 0.42f, 1.9f, 0.002f, 0.90f, 5, 12, 1, 1),
            BALL = new Kind(FIRE, 2.3f, 1.7f, 0.004f, 0.88f, 13, 24, 1, 1), HUGE = new Kind(FIRE, 4.2f, 1.7f, 0.006f, 0.88f, 16, 30, 1, 1), LIGHT = new Kind(FLASH, 9f, 1.5f, 0, 0.9f, 4, 6, 1, 1),
            THIN = new Kind(PUFF, 0.30f, 2.6f, 0.0015f, 0.93f, 14, 28, 0.52f, 0.45f), SMOKE = new Kind(PUFF, 0.85f, 2.6f, 0.0025f, 0.93f, 28, 55, 0.20f, 0.72f), SOOT = new Kind(PUFF, 2.4f, 2.0f, 0.004f, 0.92f, 34, 70, 0.17f, 0.80f),
            HAZE = new Kind(PUFF, 0.95f, 3.4f, 0.0015f, 0.94f, 50, 95, 0.58f, 0.42f), COLUMN = new Kind(PUFF, 1.7f, 3.4f, 0.0022f, 0.965f, 100, 170, 0.22f, 0.62f), DUST = new Kind(PUFF, 0.60f, 3.0f, 0.0008f, 0.90f, 18, 36, 0.86f, 0.50f),
            EMBER = new Kind(SPARK, 0.24f, 1, -0.018f, 0.985f, 18, 46, 1, 1), SPARKLE = new Kind(SPARK, 0.17f, 1, -0.022f, 0.94f, 6, 15, 1, 1);

    private static void put(SimpleParticleType t, Kind k) {
        ParticleFactoryRegistry.getInstance().register(t, set -> (o, l, x, y, z, vx, vy, vz, r) -> new Soft(l, x, y, z, vx, vy, vz, set, k, r, 1));
    }
    /** The player's own setting for particles, for phones: soft ones are large, so fewer do. */
    static boolean spare(RandomSource r) {
        String few = Minecraft.getInstance().options.particles().get().name();
        return few.equals("DECREASED") && r.nextInt(2) != 0 || few.equals("MINIMAL") && r.nextInt(4) != 0;
    }

    public static void init() {
        ParticleFactoryRegistry.getInstance().register(Fx.BALL, set -> { balls = set; return (o, l, x, y, z, vx, vy, vz, r) -> new Soft(l, x, y, z, vx * 0.6, vy * 0.6, vz * 0.6, set, BALL, r, 1); });
        // a flame that stands still burns upwards, one that is thrown out of a barrel is a burst of hot gas
        ParticleFactoryRegistry.getInstance().register(Fx.FLAME, set -> (o, l, x, y, z, vx, vy, vz, r) -> {
            boolean jet = vx * vx + vz * vz > 0.006 || Math.abs(vy) > 0.13;
            return jet && balls != null ? new Soft(l, x, y, z, vx, vy, vz, balls, JET, r, 1) : new Soft(l, x, y + 0.2, z, vx * 0.4, vy * 0.6, vz * 0.4, set, TONGUE, r, 1);
        });
        put(Fx.SMOKE, THIN); put(Fx.LARGE_SMOKE, SMOKE); put(Fx.SOOT, SOOT); put(Fx.CAMPFIRE_COSY_SMOKE, HAZE); put(Fx.CAMPFIRE_SIGNAL_SMOKE, COLUMN); put(Fx.CLOUD, DUST); put(Fx.LAVA, EMBER); put(Fx.ELECTRIC_SPARK, SPARKLE);
        ParticleFactoryRegistry.getInstance().register(Fx.EXPLOSION_EMITTER, set -> (o, l, x, y, z, vx, vy, vz, r) -> {
            var e = Minecraft.getInstance().particleEngine;
            boolean few = spare(r);
            if (balls != null) for (int i = 0; i < (few ? 4 : 9); i++) { double a = r.nextDouble() * 6.28, d = r.nextDouble() * 0.30, u = r.nextDouble(); e.add(new Soft(l, x + Math.cos(a) * d * 4, y + u * 1.6, z + Math.sin(a) * d * 4, Math.cos(a) * d, 0.05 + u * 0.22, Math.sin(a) * d, balls, HUGE, r, 0.8f + 0.4f * r.nextFloat())); }
            for (int i = 0; i < (few ? 3 : 7); i++) e.createParticle(Fx.SOOT, x + r.nextGaussian() * 1.4, y + 0.5 + r.nextDouble() * 2, z + r.nextGaussian() * 1.4, r.nextGaussian() * 0.08, 0.10 + r.nextDouble() * 0.12, r.nextGaussian() * 0.08);
            for (int i = 0; i < (few ? 5 : 16); i++) e.createParticle(Fx.LAVA, x, y + 0.5, z, r.nextGaussian() * 0.35, 0.25 + r.nextDouble() * 0.45, r.nextGaussian() * 0.35);
            return new Soft(l, x, y + 0.8, z, 0, 0, 0, set, LIGHT, r, 1);
        });
    }
    private FxClient() { }
}
