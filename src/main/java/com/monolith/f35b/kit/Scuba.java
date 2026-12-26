package com.monolith.f35b.kit;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.OsServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The aqualung. With it in the pockets a man breathes under water for as long as the tank has air, and swims faster on his fins.
 * The air goes as it does for a real diver: at the surface a tank lasts twenty-five minutes, and every ten blocks of depth take as much again,
 * so at forty blocks it is gone in five. A compressor fills it. Every few seconds his breath goes up as bubbles, for whoever is watching the water.
 */
public final class Scuba {
    /** A full tank, in tenths of a second of breathing at the surface. */
    public static final int FULL = 15000;
    private static final net.minecraft.resources.Identifier FINS = MonolithF35B.id("kit_fins");

    private Scuba() { }

    /** Blocks of water over the eyes, eighty at most. */
    public static int depth(Player p) {
        Level l = p.level(); BlockPos.MutableBlockPos at = BlockPos.containing(p.getX(), p.getEyeY(), p.getZ()).mutable();
        int n = 0;
        while (n < 80 && l.getFluidState(at).is(FluidTags.WATER)) { n++; at.move(0, 1, 0); }
        return n;
    }
    /** Tenths taken by one second at this depth. */
    public static int rate(int depth) { return 10 + depth; }

    private static void fins(ServerPlayer p, boolean on) {
        var a = p.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY);
        if (a == null || (a.getModifier(FINS) != null) == on) return;
        a.removeModifier(FINS);
        if (on) a.addTransientModifier(new AttributeModifier(FINS, 0.6, AttributeModifier.Operation.ADD_VALUE));
    }
    static void off(ServerPlayer p) { fins(p, false); }

    /** @return the bits of {@link Kit#STATE} that are the aqualung's */
    static int tick(ServerPlayer p, ItemStack tank) {
        if (tank.isEmpty() || !(p.level() instanceof ServerLevel l)) { fins(p, false); return 0; }
        int air = tank.getOrDefault(Kit.DATA, FULL);
        boolean under = p.isEyeInFluid(FluidTags.WATER), breathes = under && air > 0;
        fins(p, breathes || p.isInWater() && air > 0);
        if (!breathes) return Kit.SCUBA;
        if (p.tickCount % 10 == 0) p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, true, false, false));
        if (p.tickCount % 20 == 0 && !p.hasInfiniteMaterials()) {
            int left = Math.max(0, air - rate(depth(p)));
            tank.set(Kit.DATA, left);
            for (int mark : new int[]{FULL / 10, FULL / 20}) if (air > mark && left <= mark) {
                OsServer.note(p, "Акваланг: воздуха осталось " + left * 100 / FULL + "%", "Aqualung: " + left * 100 / FULL + "% of the air is left");
                l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.6f, 1.8f);
            }
            if (left == 0) { OsServer.note(p, "Акваланг пуст: всплывай!", "The aqualung is empty: go up!"); p.removeEffect(MobEffects.WATER_BREATHING); }
        }
        if (p.tickCount % 60 == 0) {
            l.sendParticles(ParticleTypes.BUBBLE, p.getX(), p.getEyeY() + 0.1, p.getZ(), 7, 0.12, 0.08, 0.12, 0.02);
            l.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, p.getX(), p.getEyeY() + 0.3, p.getZ(), 3, 0.1, 0.2, 0.1, 0.01);
            l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.PLAYERS, 0.25f, 1.3f);
        }
        return Kit.SCUBA | Kit.BREATH;
    }
}
