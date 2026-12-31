package com.monolith.f35b;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** Fire, smoke and sparks of this mod under the names that the game uses for its square ones; what needs no picture of its own is the game's. See client/FxClient. */
public final class Fx {
    public static final SimpleParticleType FLAME = own("flame"), BALL = own("ball"), EXPLOSION = BALL, GREAT_BALL = own("great"), GREAT_SOOT = own("cloud"), /** White clouds as large as a house, out of the trench of a launch pad. */ STEAM = own("steam"), EXPLOSION_EMITTER = own("burst"), SMOKE = own("thin"), LARGE_SMOKE = own("smoke"), SOOT = own("soot"),
            CAMPFIRE_COSY_SMOKE = own("haze"), CAMPFIRE_SIGNAL_SMOKE = own("column"), CLOUD = own("dust"), POOF = CLOUD, WHITE_SMOKE = CLOUD, DROP = own("drop"), LAVA = own("ember"), ELECTRIC_SPARK = own("spark"), CRIT = ELECTRIC_SPARK, FLARE = own("flare");
    public static final SimpleParticleType END_ROD = ParticleTypes.END_ROD, FIREWORK = ParticleTypes.FIREWORK, SPLASH = ParticleTypes.SPLASH, BUBBLE_POP = ParticleTypes.BUBBLE_POP, FALLING_WATER = ParticleTypes.FALLING_WATER,
            HEART = ParticleTypes.HEART, HAPPY_VILLAGER = ParticleTypes.HAPPY_VILLAGER, SOUL = ParticleTypes.SOUL_FIRE_FLAME, ASH = ParticleTypes.ASH, GLOW = ParticleTypes.GLOW, PORTAL = ParticleTypes.PORTAL;
    public static final ParticleType<BlockParticleOption> BLOCK = ParticleTypes.BLOCK;

    private static SimpleParticleType own(String n) { return Registry.register(BuiltInRegistries.PARTICLE_TYPE, MonolithF35B.id("fx_" + n), FabricParticleTypes.simple(true)); }
    /** A coloured mote: a line of light, a ring on the ground. */
    public static net.minecraft.core.particles.DustParticleOptions dust(int rgb, float size) { return new net.minecraft.core.particles.DustParticleOptions(rgb, size); }
    public static void init() { }
    private Fx() { }
}
