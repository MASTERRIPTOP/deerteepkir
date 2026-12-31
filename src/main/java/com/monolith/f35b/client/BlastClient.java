package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import com.monolith.f35b.Fx;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** What a rocket strike looks, sounds and feels like. */
public final class BlastClient {
    /** Camera shake in degrees, and how white the screen is, 0..1. */
    public static float shake, flash;

    private static final class Blow { double x, y, z, dist; int kind, age, wave; boolean rod; net.minecraft.world.level.block.state.BlockState dirt; }
    private static final List<Blow> LIST = new ArrayList<>();

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Blast.TYPE, (p, ctx) -> start(p));
        ClientTickEvents.END_CLIENT_TICK.register(BlastClient::tick);
    }

    /**
     * MONOLITH: Physics throws the fallen and what lies about when something goes off. The game's own explosions it hears by itself;
     * a grenade of ours makes none, so it is told. Without that mod nothing happens here.
     */
    private static java.lang.reflect.Method physics; private static boolean asked;
    /** How many blasts it has been told of. */
    public static int told;
    private static void bodies(double x, double y, double z, double power) {
        if (!asked) { asked = true; if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("monolith_physics")) try { physics = Class.forName("com.monolith.physics.client.Things").getMethod("blast", net.minecraft.world.phys.Vec3.class, double.class, boolean.class); } catch (ReflectiveOperationException | LinkageError e) { System.err.println("[monolith_f35b] MONOLITH: Physics does not take blasts from outside: " + e); } }
        if (physics != null) try { physics.invoke(null, new net.minecraft.world.phys.Vec3(x, y, z), power, true); told++; } catch (ReflectiveOperationException | RuntimeException e) { physics = null; }
    }

    private static void start(ModNetwork.Blast p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Blow f = new Blow();
        f.x = p.x(); f.y = p.y(); f.z = p.z(); f.kind = p.kind();
        f.dist = Math.sqrt(mc.player.distanceToSqr(f.x, f.y, f.z));
        f.wave = (int) (f.dist / 17);                                    // sound covers seventeen blocks a tick
        f.dirt = mc.level.getBlockState(BlockPos.containing(f.x, f.y - 1.2, f.z));
        if (f.dirt.isAir()) f.dirt = Blocks.DIRT.defaultBlockState();
        LIST.add(f); com.monolith.f35b.client.light.Flashes.blast(f.kind, f.x, f.y, f.z);
        if (f.kind == 8) return;                                         // only the mark, nothing has happened yet
        if (f.kind == 19 || f.kind == 20) {                               // a missile's warhead, high up
            boolean big = f.kind == 19; if (big) flash = Math.max(flash, (float) Math.min(0.35, 46 / Math.max(90, f.dist))); com.monolith.f35b.client.sound.Ear.shot(big ? MonolithF35B.SND_BLAST_BIG : MonolithF35B.SND_BLAST, SoundSource.BLOCKS, f.x, f.y, f.z, big ? 1.1f : 0.9f, big ? 1.35f : 1.3f); return;
        }
        if (f.kind >= 10) {                                               // a forty millimetre grenade: a crack, not a roar
            if (f.kind == 13) mc.level.playLocalSound(f.x, f.y, f.z, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.2f, 0.7f, false);
            else { com.monolith.f35b.client.sound.Ear.shot(MonolithF35B.SND_BLAST, SoundSource.BLOCKS, f.x, f.y, f.z, 0.55f, f.kind == 12 ? 1.25f : 1.55f); if (f.kind != 18) bodies(f.x, f.y, f.z, f.kind == 12 ? 4.5 : 3); }
            return;
        }
        if (f.kind == 9) { f.rod = true; f.kind = 1; flash = Math.max(flash, (float) Math.min(1, 220 / Math.max(120, f.dist))); }
        if (f.kind == 2) flash = Math.max(flash, (float) Math.min(0.4, 40 / Math.max(60, f.dist)));
        if (f.kind == 1) flash = Math.max(flash, (float) Math.min(0.85, 90 / Math.max(60, f.dist)));
        com.monolith.f35b.client.sound.Ear.shot(f.kind == 1 || f.kind == 2 && RandomSource.create().nextInt(4) == 0 ? MonolithF35B.SND_BLAST_BIG : MonolithF35B.SND_BLAST, SoundSource.BLOCKS, f.x, f.y, f.z, f.kind == 1 ? 1.4f : 1f, f.kind == 3 ? 0.78f : f.kind == 2 ? 1.08f : 1f);          // it comes when sound does, see Ear
    }

    private static void tick(Minecraft mc) {
        shake *= 0.90f;
        flash = Math.max(0, flash - 0.045f);
        if (mc.level == null) { LIST.clear(); return; }
        if (mc.isPaused()) return;
        for (int i = LIST.size() - 1; i >= 0; i--) {
            Blow f = LIST.get(i);
            if (f.kind == 8) { mark(mc.level, f); if (++f.age > 122) LIST.remove(i); continue; }
            if (f.kind == 19 || f.kind == 20) { if (f.age == f.wave) shake = Math.max(shake, (float) ((f.kind == 19 ? 2.4 : 1.0) * Math.exp(-f.dist / 60))); burst(mc.level, f); if (++f.age > 100 && f.age > f.wave) LIST.remove(i); continue; }
            if (f.kind >= 10) { if (f.age == f.wave && f.kind != 13) shake = Math.max(shake, (float) (1.1 * Math.exp(-f.dist / 14))); grenade(mc.level, f); if (++f.age > (f.kind == 13 ? 560 : 40)) LIST.remove(i); continue; }
            if (f.age == f.wave) shake = Math.max(shake, (float) ((f.rod ? 9.0 : f.kind == 1 ? 5.0 : f.kind == 2 ? 3.4 : 1.7) * Math.exp(-f.dist / (f.kind == 1 ? 130 : f.kind == 2 ? 100 : 55))));
            draw(mc.level, f);
            if (++f.age > (f.kind == 1 || f.kind == 3 ? 190 : 60) && f.age > f.wave) LIST.remove(i);
        }
    }

    private static void add(ClientLevel l, ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) {
        String few = Minecraft.getInstance().options.particles().get().name();   // the player's own particle setting, for phones
        if (few.equals("DECREASED") && l.getRandom().nextInt(2) != 0 || few.equals("MINIMAL") && l.getRandom().nextInt(5) != 0) return;
        l.addAlwaysVisibleParticle(p, true, x, y, z, vx, vy, vz);
    }

    private static final int[] FIRE = {0xFFF2B0, 0xFFC84A, 0xFF8A1E, 0xE8500E}, SOOT = {0x3A322C, 0x4A443E, 0x5E5851, 0x2A2522};

    /** Now drawing one of the really big ones. */
    private static boolean great;
    /** A big square of colour: vanilla flames are far too small to be seen from a hundred blocks. */
    private static void puff(ClientLevel l, int[] colours, double x, double y, double z, double vx, double vy, double vz) {
        boolean fire = colours == FIRE, soot = colours == SOOT;
        if ((fire || soot) && l.getRandom().nextInt(great ? 9 : 4) != 0) return;                      // one soft ball of fire covers what took four squares
        add(l, fire ? great ? Fx.GREAT_BALL : Fx.BALL : soot ? great ? Fx.GREAT_SOOT : Fx.SOOT : new DustParticleOptions(colours[l.getRandom().nextInt(colours.length)], 4f), x, y, z, fire || soot ? vx * 0.35 : vx, fire || soot ? vy * 0.16 : vy, fire || soot ? vz * 0.35 : vz);
    }

    private static final int[] WHITE = {0xFFFFFF, 0xE8F0FF, 0xCFE0FF, 0xFFF4D8}, LASER = {0xFF2418, 0xFF5038};

    /** The laser from orbit and a ring that closes on the point as the time runs out. */
    private static void mark(ClientLevel l, Blow f) {
        RandomSource r = l.getRandom();
        int a = f.age, left = 120 - a;
        if (left <= 0) return;
        var thin = new DustParticleOptions(0xFF2A1C, 1.6f);
        for (int i = 0; i < 46; i++) { double h = i < 26 ? r.nextDouble() * 60 : r.nextDouble() * 220; if (i % 3 == 0) puff(l, LASER, f.x, f.y + h, f.z, 0, 0, 0); else add(l, thin, f.x, f.y + h, f.z, 0, 0, 0); }
        double rad = 1.5 + 16.0 * left / 120;
        for (int i = 0; i < 30; i++) {
            double an = i * Math.PI / 15 + a * 0.07, x = f.x + Math.cos(an) * rad, z = f.z + Math.sin(an) * rad;
            double y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            add(l, thin, x, (Math.abs(y - f.y) > 14 ? f.y : y) + 0.25, z, 0, 0, 0);
        }
        if (left < 24) for (int i = 0; i < 12; i++) add(l, Fx.ELECTRIC_SPARK, f.x + r.nextGaussian() * 3, f.y + r.nextDouble() * 3, f.z + r.nextGaussian() * 3, 0, 0.6, 0);
    }

    /** 10 fragmentation, 11 the jumping one, 12 thermobaric, 13 smoke. */
    private static void grenade(ClientLevel l, Blow f) {
        RandomSource r = l.getRandom();
        int a = f.age;
        great = false;
        if (f.kind == 13) {                                               // a white cloud that grows for a few seconds and stands for half a minute
            double w = Math.min(6.5, 1.2 + a * 0.06);
            // it stands up in five seconds and is fed for as long as it hides: a cloud one can see through hides nobody from a player
            if (a < 520) for (int i = 0, n = a < 100 ? 8 : 2; i < n; i++) add(l, i < (a < 100 ? 6 : 2) ? Fx.CAMPFIRE_COSY_SMOKE : Fx.CLOUD, f.x + r.nextGaussian() * w * 0.45, f.y + 0.3 + r.nextDouble() * Math.min(3.6, 0.8 + a * 0.05), f.z + r.nextGaussian() * w * 0.45, r.nextGaussian() * 0.01, 0.012, r.nextGaussian() * 0.01);
            return;
        }
        if (f.kind == 18) {                                               // a stun grenade: a white star and a wisp of smoke, no earth and no splinters
            if (a == 0) {
                add(l, Fx.EXPLOSION, f.x, f.y + 0.4, f.z, 0, 0, 0);
                for (int i = 0; i < 46; i++) { double an = r.nextDouble() * Math.PI * 2, up = r.nextGaussian() * 0.5, s = 0.5 + r.nextDouble() * 0.9; add(l, i % 3 == 0 ? Fx.END_ROD : Fx.FIREWORK, f.x, f.y + 0.4, f.z, Math.cos(an) * s, up * s + 0.15, Math.sin(an) * s); }
            }
            if (a < 14 && a % 2 == 0) add(l, Fx.WHITE_SMOKE, f.x + r.nextGaussian() * 0.3, f.y + 0.3 + a * 0.05, f.z + r.nextGaussian() * 0.3, 0, 0.03, 0);
            return;
        }
        boolean thermo = f.kind == 12;
        if (a == 0) {
            add(l, Fx.EXPLOSION, f.x, f.y + 0.4, f.z, 0, 0, 0);
            for (int i = 0; i < (thermo ? 10 : 22); i++) { double an = r.nextDouble() * Math.PI * 2, s = 0.25 + r.nextDouble() * 0.7; add(l, new BlockParticleOption(Fx.BLOCK, f.dirt), f.x, f.y + 0.3, f.z, Math.cos(an) * s * 2.4, 2.5 + r.nextDouble() * 4, Math.sin(an) * s * 2.4); }
            for (int i = 0; i < (thermo ? 8 : 34); i++) { double an = r.nextDouble() * Math.PI * 2, up = r.nextDouble() * 0.9 + (f.kind == 11 ? -0.35 : 0.05); add(l, Fx.CRIT, f.x, f.y + 0.5, f.z, Math.cos(an) * 1.6, up * 1.3, Math.sin(an) * 1.6); }   // splinters
        }
        if (thermo) { if (a < 7) for (int i = 0; i < 26; i++) puff(l, FIRE, f.x + r.nextGaussian() * (0.6 + a * 0.35), f.y + 0.3 + r.nextDouble() * (1.2 + a * 0.4), f.z + r.nextGaussian() * (0.6 + a * 0.35), 0, 0.5, 0); }
        else if (a < 2) for (int i = 0; i < 10; i++) puff(l, FIRE, f.x + r.nextGaussian() * 0.5, f.y + 0.3 + r.nextDouble() * 0.9, f.z + r.nextGaussian() * 0.5, 0, 0.3, 0);
        if (a < 30 && a % 2 == 0) for (int i = 0; i < 2; i++) puff(l, SOOT, f.x + r.nextGaussian() * 0.8, f.y + 0.5 + r.nextDouble() * (1 + a * 0.08), f.z + r.nextGaussian() * 0.8, 0, 0.4, 0);
    }

    /** The burst of an air-defence missile: a white heart, a ball of fire, splinters to every side, a ring that runs outwards, and a black cloud that hangs there while the pieces come down. */
    private static void burst(ClientLevel l, Blow f) {
        RandomSource r = l.getRandom(); int a = f.age; boolean big = f.kind == 19; great = big; double k = big ? 1 : 0.5;
        if (a == 0) {
            for (int i = 0; i < (big ? 5 : 1); i++) add(l, Fx.EXPLOSION_EMITTER, f.x + r.nextGaussian() * 2.5 * k, f.y + r.nextGaussian() * 2.5 * k, f.z + r.nextGaussian() * 2.5 * k, 1, 0, 0);
            for (int i = 0, n = big ? 130 : 46; i < n; i++) {             // evenly over the whole sphere
                double u = 1 - 2 * (i + 0.5) / n, an = i * 2.39996, w = Math.sqrt(1 - u * u), v = (0.9 + r.nextDouble() * 1.1) * (big ? 1.5 : 1); add(l, i % 3 == 0 ? Fx.FLAME : Fx.FIREWORK, f.x, f.y, f.z, Math.cos(an) * w * v, u * v, Math.sin(an) * w * v);
            }
            for (int i = 0; i < (big ? 26 : 8); i++) add(l, Fx.LAVA, f.x + r.nextGaussian() * 2 * k, f.y + r.nextGaussian() * 2 * k, f.z + r.nextGaussian() * 2 * k, 0, 0, 0);
        }
        if (a < 2) for (int i = 0; i < (big ? 22 : 8); i++) puff(l, WHITE, f.x + r.nextGaussian() * k, f.y + r.nextGaussian() * k, f.z + r.nextGaussian() * k, 0, 0, 0);
        if (a < (big ? 7 : 4)) for (int i = 0; i < (big ? 60 : 20); i++) { double w = (1.2 + a * 0.7) * k; puff(l, FIRE, f.x + r.nextGaussian() * w, f.y + r.nextGaussian() * w, f.z + r.nextGaussian() * w, r.nextGaussian() * 0.3, 0.2, r.nextGaussian() * 0.3); }
        if (a > 0 && a < 8) for (int i = 0, n = big ? 40 : 16; i < n; i++) { double an = i * Math.PI * 2 / n + a * 0.3, w = a * (big ? 4.2 : 2); add(l, Fx.CLOUD, f.x + Math.cos(an) * w, f.y, f.z + Math.sin(an) * w, Math.cos(an) * 0.35, 0, Math.sin(an) * 0.35); }
        if (a < (big ? 46 : 26) && a % 2 == 0) for (int i = 0; i < (big ? 9 : 3); i++) { double w = (2 + a * 0.05) * k; puff(l, SOOT, f.x + r.nextGaussian() * w, f.y + 0.5 + r.nextGaussian() * w, f.z + r.nextGaussian() * w, 0, 0.25, 0); add(l, Fx.CAMPFIRE_COSY_SMOKE, f.x + r.nextGaussian() * w, f.y + r.nextGaussian() * w, f.z + r.nextGaussian() * w, 0, 0.02, 0); }
        if (big && a > 4 && a < 60 && a % 3 == 0) for (int i = 0; i < 3; i++) { double an = i * 2.1 + f.x, t = a / 20.0; add(l, i % 2 == 0 ? Fx.FLAME : Fx.LARGE_SMOKE, f.x + Math.cos(an) * 9 * t, f.y + 4 * t - 6 * t * t, f.z + Math.sin(an) * 9 * t, 0, 0, 0); }      // burning pieces on their way down
    }

    private static void draw(ClientLevel l, Blow f) {
        RandomSource r = l.getRandom();
        boolean big = great = f.kind == 1;
        double k = big ? 1 : 0.45;
        int a = f.age;
        if (f.kind == 3) { thermo(l, f, r); return; }
        if (f.rod && a < 9) {                                             // the rod itself: a pillar of light up to the clouds
            for (int i = 0; i < 330; i++) { double h = Math.pow(r.nextDouble(), 1.6) * 230, w = 0.7 + a * 0.16; puff(l, WHITE, f.x + r.nextGaussian() * w, f.y + h, f.z + r.nextGaussian() * w, 0, 0.4, 0); }
            for (int i = 0; i < 40; i++) add(l, Fx.END_ROD, f.x + r.nextGaussian() * 0.6, f.y + r.nextDouble() * 200, f.z + r.nextGaussian() * 0.6, 0, -0.6, 0);
        }
        if (f.kind == 4) {
            if (a == 0) {
                add(l, Fx.EXPLOSION_EMITTER, f.x, f.y + 1.5, f.z, 1, 0, 0);
                for (int i = 0; i < 30; i++) { double an = r.nextDouble() * Math.PI * 2, s = 0.3 + r.nextDouble(); add(l, new BlockParticleOption(Fx.BLOCK, f.dirt), f.x, f.y + 1, f.z, Math.cos(an) * s * 3, 6 + r.nextDouble() * 7, Math.sin(an) * s * 3); }
            }
            if (a < 5) for (int i = 0; i < 16; i++) puff(l, FIRE, f.x + r.nextGaussian() * (1 + a * 0.4), f.y + r.nextDouble() * (3 + a), f.z + r.nextGaussian() * (1 + a * 0.4), 0, 0.8, 0);
            if (a < 45 && a % 2 == 0) { puff(l, SOOT, f.x + r.nextGaussian() * 1.6, f.y + 1 + r.nextDouble() * (3 + a * 0.2), f.z + r.nextGaussian() * 1.6, 0, 0.6, 0); add(l, Fx.CAMPFIRE_COSY_SMOKE, f.x + r.nextGaussian(), f.y + 1, f.z + r.nextGaussian(), 0, 0.12, 0); }
            return;
        }
        if (f.kind == 2 && a < 4) for (int i = 0; i < 26; i++) puff(l, FIRE, f.x + r.nextGaussian() * 0.8, f.y + r.nextDouble() * 22, f.z + r.nextGaussian() * 0.8, 0, 1, 0);   // the channel burnt through the air
        if (a == 0) {
            for (int i = 0; i < (big ? 6 : 1); i++) add(l, Fx.EXPLOSION_EMITTER, f.x + r.nextGaussian() * 6 * k, f.y + 2 + r.nextDouble() * 6 * k, f.z + r.nextGaussian() * 6 * k, 1, 0, 0);
            for (int i = 0; i < (big ? 260 : 90); i++) {                  // earth thrown up in a crown
                double an = r.nextDouble() * Math.PI * 2, s = (0.2 + r.nextDouble()) * (big ? 1.5 : 0.8);
                add(l, new BlockParticleOption(Fx.BLOCK, f.dirt), f.x + Math.cos(an) * 2, f.y + 1, f.z + Math.sin(an) * 2, Math.cos(an) * s * 4, 6 + r.nextDouble() * 10 * k, Math.sin(an) * s * 4);
            }
        }
        if (a < (big ? 16 : 6)) for (int i = 0; i < (big ? 170 : 45); i++) {   // fireball rolling upwards
            double an = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * (2 + a * 0.5) * (big ? 1.7 : 0.7), h = r.nextDouble() * (3 + a * (big ? 0.9 : 0.5));
            if (i % 3 != 0) puff(l, FIRE, f.x + Math.cos(an) * d, f.y + h, f.z + Math.sin(an) * d, Math.cos(an) * 0.4, 0.8, Math.sin(an) * 0.4);
            else add(l, i % 2 == 0 ? Fx.LAVA : Fx.FLAME, f.x + Math.cos(an) * d, f.y + h, f.z + Math.sin(an) * d, Math.cos(an) * 0.10, 0.12 + r.nextDouble() * 0.25, Math.sin(an) * 0.10);
        }
        if (big && a < 14 && a % 3 == 0) for (int i = 0; i < 1; i++) add(l, Fx.EXPLOSION_EMITTER, f.x + r.nextGaussian() * 5, f.y + 2 + a * 1.3, f.z + r.nextGaussian() * 5, 1, 0, 0);
        if (a < (big ? 22 : 7)) {                                         // the shock wave racing along the ground
            double rad = 2 + a * (big ? 2.4 : 2.0);
            int n = (int) Math.min(90, rad * 4);
            for (int i = 0; i < n; i++) {
                double an = (i + r.nextDouble()) * Math.PI * 2 / n, x = f.x + Math.cos(an) * rad, z = f.z + Math.sin(an) * rad;
                double y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
                if (Math.abs(y - f.y) > 14) continue;
                add(l, i % 2 == 0 ? Fx.CLOUD : Fx.POOF, x, y + 0.4, z, Math.cos(an) * 0.5, 0.05, Math.sin(an) * 0.5);
            }
        }
        if (!big) {
            for (int i = 0; i < 6; i++) puff(l, SOOT, f.x + r.nextGaussian() * 2, f.y + 1 + r.nextDouble() * (3 + a * 0.15), f.z + r.nextGaussian() * 2, 0, 0.6, 0);
            for (int i = 0; i < 4; i++) add(l, i % 2 == 0 ? Fx.CAMPFIRE_SIGNAL_SMOKE : Fx.LARGE_SMOKE, f.x + r.nextGaussian() * 1.6, f.y + 1 + r.nextDouble() * 3, f.z + r.nextGaussian() * 1.6, r.nextGaussian() * 0.02, 0.10 + r.nextDouble() * 0.12, r.nextGaussian() * 0.02);
            return;
        }
        double top = Math.min(56, 8 + a * 1.15);
        if (a < 120) for (int i = 0; i < 44; i++) {                        // stem
            double h = r.nextDouble() * top, w = 4.0 - 1.6 * h / 56;
            if (i > 9) puff(l, a < 26 || a < 50 && i % 3 == 0 ? FIRE : SOOT, f.x + r.nextGaussian() * w, f.y + h, f.z + r.nextGaussian() * w, 0, 1.4, 0);
            else add(l, i % 2 == 0 ? Fx.CAMPFIRE_SIGNAL_SMOKE : Fx.LARGE_SMOKE,
                    f.x + r.nextGaussian() * w, f.y + h, f.z + r.nextGaussian() * w, 0, 0.16, 0);
        }
        if (a > 12 && a < 130) for (int i = 0; i < 96; i++) {              // cap: a ring of smoke that rolls over itself
            double an = r.nextDouble() * Math.PI * 2, b = r.nextDouble() * Math.PI * 2, R = 7 + Math.min(15, a * 0.19), q = 6.0 * Math.sqrt(r.nextDouble());
            double d = R + Math.cos(b) * q;
            if (i > 18) puff(l, a < 34 || a < 62 && i % 3 == 0 ? FIRE : SOOT, f.x + Math.cos(an) * d, f.y + top + Math.sin(b) * q, f.z + Math.sin(an) * d, Math.cos(an) * 0.5, 0.3, Math.sin(an) * 0.5);
            else add(l, i % 3 == 0 ? Fx.LARGE_SMOKE : Fx.CAMPFIRE_SIGNAL_SMOKE,
                    f.x + Math.cos(an) * d, f.y + top + Math.sin(b) * q, f.z + Math.sin(an) * d, Math.cos(an) * 0.04 * Math.sin(b), 0.03 - 0.04 * Math.cos(b), Math.sin(an) * 0.04 * Math.sin(b));
        }
    }

    /** Fuel and air: a low dome of fire that swallows everything, then a dirty cloud. */
    private static void thermo(ClientLevel l, Blow f, RandomSource r) {
        int a = f.age;
        great = false;
        if (a > 14) for (int i = 0; i < (a < 110 ? 2 : 1); i++) {                         // what is left of the mixture burns on the ground
            double an = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * 5.5, x = f.x + Math.cos(an) * d, z = f.z + Math.sin(an) * d, y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            if (Math.abs(y - f.y) > 7 || r.nextInt(180) < a - 20) continue;
            add(l, Fx.FLAME, x, y + 0.25, z, 0, 0.03, 0);
            if (r.nextInt(4) == 0) add(l, Fx.LARGE_SMOKE, x, y + 0.9, z, 0, 0.05, 0);
        }
        if (a == 0) add(l, Fx.EXPLOSION_EMITTER, f.x, f.y + 1, f.z, 1, 0, 0);
        if (a < 9) for (int i = 0; i < 38; i++) {
            double an = r.nextDouble() * Math.PI * 2, el = Math.asin(r.nextDouble()), R = (1.5 + a * 0.85) * (0.7 + 0.3 * r.nextDouble()), h = Math.cos(el) * R;
            double x = f.x + Math.cos(an) * h, y = f.y + 0.3 + Math.sin(el) * R * 0.75, z = f.z + Math.sin(an) * h;
            if (i % 5 == 0) add(l, Fx.FLAME, x, y, z, Math.cos(an) * 0.12, 0.05, Math.sin(an) * 0.12); else puff(l, FIRE, x, y, z, Math.cos(an) * 0.5, 0.3, Math.sin(an) * 0.5);
        }
        if (a > 5 && a < 40) for (int i = 0; i < 5; i++) {
            double x = f.x + r.nextGaussian() * 3.2, z = f.z + r.nextGaussian() * 3.2, y = f.y + 1 + r.nextDouble() * (2 + a * 0.2);
            if (i < 3) puff(l, SOOT, x, y, z, 0, 0.6, 0); else add(l, Fx.CAMPFIRE_COSY_SMOKE, x, y, z, r.nextGaussian() * 0.02, 0.08, r.nextGaussian() * 0.02);
        }
    }

    private BlastClient() { }
}
