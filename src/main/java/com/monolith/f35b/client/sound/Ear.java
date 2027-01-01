package com.monolith.f35b.client.sound;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.HeliClient;
import com.monolith.f35b.client.RigClient;
import com.monolith.f35b.client.TankClient;
import com.monolith.f35b.client.TruckClient;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.entity.TruckEntity;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * How a shot or a blast of ours comes to the ear: as late as sound is slow, thinner with the distance, dull from afar and through a wall or a hull.
 * The game itself lets every sound die sixteen blocks away and brings it at once, a gun two streets off as well as a click.
 */
public final class Ear {
    private Ear() { }
    /** Blocks a second. */
    public static final double C = 343;
    /** ref: up to here it is as loud as it gets; far: beyond this nobody hears it; twin: what it sounds like from afar, about this far on; late: it comes no sooner than sound does; stun: how near it deafens. */
    private record Voice(double ref, double far, String twin, double from, boolean late, double stun) { }
    private static final Map<String, Voice> KNOWN = new HashMap<>();
    private static void v(String n, double ref, double far, String twin, double from) { KNOWN.put(n, new Voice(ref, far, twin, from, true, 0)); }
    static {
        v("tank_shot", 16, 1000, "tank_shot_far", 170); v("raskol_shot", 20, 1300, "tank_shot_far", 220); v("bushmaster", 11, 760, "cannon_far", 150); v("heli_cannon", 11, 760, "cannon_far", 150); v("hmg", 9, 640, "cannon_far", 140); v("tank_mg", 7, 480, "far_rifle", 110); v("rifle", 6, 520, "far_rifle", 110);
        v("mortar", 9, 620, "cannon_far", 170); v("gau8_end", 20, 700, "gau8_far", 9e9); v("bulldog_shot", 6, 260, null, 0); v("rail_shot", 16, 700, null, 0); v("plasma", 9, 260, null, 0); v("repulse", 12, 260, null, 0); v("emp", 16, 420, null, 0);
        v("rocket", 9, 460, "launch_far", 230); v("atgm", 9, 460, "launch_far", 230); v("moskit", 18, 900, "launch_far", 260); v("himars_launch", 24, 1400, "launch_far", 300); v("oreshnik_launch", 60, 3000, "launch_far", 700); v("tank_hit", 9, 360, null, 0);
        KNOWN.put("blast", new Voice(18, 1200, "blast_far", 170, true, 9)); KNOWN.put("blast_big", new Voice(60, 3200, "blast_big_far", 420, true, 34)); KNOWN.put("incoming", new Voice(18, 220, null, 0, false, 0)); v("air_siren", 45, 700, null, 0); v("siren", 30, 500, null, 0); v("police_wail", 16, 320, null, 0);
        for (String n : new String[]{"pm", "grach", "mp5", "vityaz", "glock17", "gsh18", "m17", "m1911", "m9", "mp40", "ppsh41", "tt", "uzi"}) v("arms_shot_" + n, 4.5, 360, "far_pistol", 95);
        for (String n : new String[]{"aks", "ak12", "hk416", "pecheneg", "ak105", "ak47", "ak74", "akm", "m16a1", "m16a4", "m27", "m4a1", "maxim_tokarev", "mk18", "pkm", "rpk74"}) v("arms_shot_" + n, 6, 640, "far_rifle", 120);
        for (String n : new String[]{"hk417", "kar98k", "m110", "m24", "mosin", "svdm"}) v("arms_shot_" + n, 7, 820, "far_heavy", 140); v("arms_shot_awm", 8, 1000, "far_heavy", 160); for (String n : new String[]{"m590", "rem870"}) v("arms_shot_" + n, 5.5, 440, "far_shotgun", 105);
        v("arms_shot_shotgun", 5.5, 440, "far_shotgun", 105); v("arms_shot_svd", 7, 820, "far_heavy", 140); v("arms_shot_barrett", 9, 1100, "far_heavy", 170); v("arms_shot_gauss", 8, 560, null, 0); v("arms_shot_hellstorm", 7, 560, "far_rifle", 150); v("arms_shot_widow", 9, 760, null, 0);
        for (String n : new String[]{"vss", "val", "quiet", "whisper"}) KNOWN.put("arms_shot_" + n, new Voice(2.2, 46, null, 0, false, 0));
    }
    private static Voice of(SoundEvent e, String n) {
        Voice v = KNOWN.get(n); if (v != null) return v; double r = e.fixedRange().orElse(16f);
        KNOWN.put(n, v = new Voice(Math.max(2.5, Math.min(14, r * 0.12)), r, null, 0, r > 90, 0)); return v;
    }

    private static final RandomSource R = RandomSource.create();
    /** 1 just after a blast at one's feet, 0 when the ears are well again. */
    static float deaf;
    public static float deaf() { return deaf; }
    private static int rang = -999, tick;

    public static void init() { Afar.init(); ClientTickEvents.END_CLIENT_TICK.register(mc -> { tick++; if (mc.level == null) deaf = 0; else if (!mc.isPaused()) deaf = Math.max(0, deaf - 0.011f); Hum.tick(mc); }); }

    /** What is left of it at this distance: the land takes more than the air, and at the end it goes out without a step. */
    static double reach(double d, double ref, double far) { if (d >= far) return 0; double e = d / far, g = d <= ref ? 1 : Math.pow(ref / d, 0.6); return g * Math.pow(1 - e * e, 1.5); }
    static double smooth(double d, double a, double b) { double t = Math.max(0, Math.min(1, (d - a) / (b - a))); return t * t * (3 - 2 * t); }

    /** How much of the world outside comes in to where one sits: 1 in the open, more than half with the head out of a hatch, a fifth behind a shut one. */
    public static double open(Minecraft mc) {
        Entity v = mc.player == null ? null : mc.player.getVehicle(); if (v == null) return 1;
        if (com.monolith.f35b.client.cabin.Under.inside) return 0.2;                               // the hatch is shut
        if (v instanceof TankEntity t) return t == TankClient.tank && t.outsideView || !mc.options.getCameraType().isFirstPerson() ? 1 : com.monolith.f35b.client.Sight.zoomed ? 0.34 : 0.62;
        if (!mc.options.getCameraType().isFirstPerson()) return 1;
        if (v instanceof AircraftEntity a) return 0.36 + 0.6 * a.vis[AircraftEntity.CANOPY]; if (v instanceof HeliEntity h) return h == HeliClient.heli && h.eye == 1 ? 1 : 0.55;
        if (v instanceof PickupEntity p) return p.spec.bike ? 1 : p.stowed(mc.player) ? 0.3 + 0.4 * p.vis[PickupEntity.GATE] : 0.66; if (v instanceof TruckEntity t) return t == TruckClient.truck && t.eye == 1 ? 1 : 0.6; if (v instanceof RigEntity r) return r == RigClient.rig && r.eye == 1 ? 1 : 0.6; if (v instanceof LunEntity) return 0.5; return 1;
    }
    /** Whether something solid stands between. */
    static boolean behind(Minecraft mc, Vec3 ear, double x, double y, double z) {
        Vec3 to = new Vec3(x, y, z); double d = ear.distanceTo(to); if (d < 4 || d > 110) return false;
        var h = mc.level.clip(new ClipContext(ear, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); return h.getType() == HitResult.Type.BLOCK && h.getLocation().distanceTo(to) > 2.2;
    }

    private static void play(String n, SoundSource s, double g, float pitch, double x, double y, double z, int late) {
        if (g < 0.003) return; Minecraft mc = Minecraft.getInstance();
        SoundInstance i = new SimpleSoundInstance(MonolithF35B.id(n), s, (float) Math.min(1, g), pitch, RandomSource.create(R.nextLong()), false, 0, SoundInstance.Attenuation.NONE, x, y, z, false);
        if (late > 0) mc.getSoundManager().playDelayed(i, late); else mc.getSoundManager().play(i);
    }
    /** The edge of the wedge behind a machine faster than sound has just gone over the listener: two blows out of the place they were made at. */
    public static void boom(double x, double y, double z, double loud) { Minecraft mc = Minecraft.getInstance(); double in = open(mc); play("sonic_boom", SoundSource.NEUTRAL, loud * (0.3 + 0.7 * in) * (1 - 0.8 * deaf), 0.97f + 0.06f * R.nextFloat(), x, y, z, 0); last = String.format(java.util.Locale.ROOT, "sonic_boom %.2f", loud); }
    /** Something at his very side, that only this side of the game knows of. */
    public static void beside(String n, double g, float pitch, Vec3 at) { play(n, SoundSource.NEUTRAL, g * (1 - 0.8 * deaf), pitch * (0.98f + 0.04f * R.nextFloat()), at.x, at.y, at.z, 0); beside = n; }
    /** For the trials: the last of those. */
    public static String beside = "";
    /** For the trials: what was heard last, how late in ticks, how loud near and from afar. */
    public static String last = "";

    /** One of our sounds is made at (x, y, z). True: it has been seen to here; false: it is none of ours, or a sound of a screen, and the game plays it. */
    public static boolean shot(SoundEvent e, SoundSource s, double x, double y, double z, float vol, float pitch) {
        Identifier id = e.location(); String n = id.getPath(); Minecraft mc = Minecraft.getInstance(); if (!id.getNamespace().equals("monolith_f35b") || n.startsWith("os_") || mc.player == null || mc.level == null) return false;
        Vec3 ear = mc.gameRenderer.getMainCamera().position(); double dx = x - ear.x, dy = y - ear.y, dz = z - ear.z, d = Math.sqrt(dx * dx + dy * dy + dz * dz); if (d < 120) com.monolith.f35b.client.light.Flashes.of(n, x, y, z); Voice v = of(e, n);
        double more = vol > 1 ? Math.sqrt(vol) : 0.45 + 0.55 * vol, ref = v.ref * Math.min(3, more), far = v.far * Math.min(1.6, more); if (d >= far) return true;
        Entity ride = mc.player.getVehicle(); boolean own = d < 3 || ride != null && ride.getBoundingBox().inflate(3).contains(x, y, z);
        double g = reach(d, ref, far) * Math.min(1, vol), dull = v.twin == null ? 0 : smooth(d, v.from * 0.45, v.from * 1.7);
        if (!own) {
            double in = open(mc); if (behind(mc, ear, x, y, z)) { g *= 0.66; dull = v.twin == null ? 0 : Math.max(dull, 0.6); }
            if (v.twin != null) dull = Math.max(dull, Math.min(1, (1 - in) * 1.3)); g *= 0.35 + 0.65 * in;
        }
        if (mc.player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)) { g *= 0.55; dull = v.twin == null ? 0 : 1; }
        g *= 1 - 0.8 * deaf; int late = v.late && !own ? (int) Math.round(d / C * 20) : 0; float high = pitch * (0.985f + 0.03f * R.nextFloat());
        play(n, s, g * Math.sqrt(1 - dull), high, x, y, z, late); if (dull > 0.02) play(v.twin, s, g * 1.25 * Math.sqrt(dull), Math.max(0.8f, Math.min(1.25f, high)), x, y, z, late);
        last = String.format(java.util.Locale.ROOT, "%s %.0f m late %d near %.3f far %.3f", n, d, late, g * Math.sqrt(1 - dull), dull > 0.02 ? g * 1.25 * Math.sqrt(dull) : 0);
        if (com.monolith.f35b.client.os.Os.set.earRing && v.stun > 0 && !own) { double r = v.stun * Math.min(2, Math.max(0.6, vol)), k = (1 - d / r) * open(mc); if (k > 0.25) { deaf = Math.max(deaf, (float) Math.min(1, k * 1.2)); if (tick - rang > 70) { rang = tick; mc.getSoundManager().playDelayed(new SimpleSoundInstance(MonolithF35B.id("ear_ring"), SoundSource.PLAYERS, (float) Math.min(0.34, 0.4 * k), 1, RandomSource.create(1), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true), 3); } } }
        return true;
    }
}
