package com.monolith.f35b.client.light;

import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Map;

/** What a shot, a launch or a blast lights up: how far, in what colour, how long. */
public final class Flashes {
    private Flashes() { }
    private record Kind(float range, float r, float g, float b, float strong, int ticks) { }
    private static final Map<String, Kind> OF = new HashMap<>();
    static {
        Kind small = new Kind(6.5f, 1, 0.80f, 0.50f, 0.9f, 2), gun = new Kind(9, 1, 0.80f, 0.50f, 1.1f, 2), rocket = new Kind(13, 1, 0.72f, 0.42f, 1.25f, 8);
        for (String n : new String[]{"rifle", "tank_mg", "arms_shot_pm", "arms_shot_grach", "arms_shot_mp5", "arms_shot_vityaz", "arms_shot_aks", "arms_shot_ak12", "arms_shot_hk416", "arms_shot_pecheneg", "arms_shot_hellstorm", "arms_shot_shotgun"}) OF.put(n, small);
        for (String n : ("glock17 gsh18 m17 m1911 m9 mp40 ppsh41 tt uzi ak105 ak47 ak74 akm m16a1 m16a4 m27 m4a1 maxim_tokarev mk18 pkm rpk74").split(" ")) OF.put("arms_shot_" + n, small); for (String n : ("awm hk417 kar98k m110 m24 mosin svdm m590 rem870").split(" ")) OF.put("arms_shot_" + n, gun);
        for (String n : new String[]{"hmg", "heli_cannon", "arms_shot_svd", "arms_shot_barrett", "arms_shot_widow", "mortar"}) OF.put(n, gun);
        OF.put("rocket", rocket); OF.put("atgm", rocket); OF.put("himars_launch", new Kind(26, 1, 0.74f, 0.44f, 1.45f, 18)); OF.put("moskit", new Kind(26, 1, 0.74f, 0.44f, 1.45f, 22)); OF.put("oreshnik_launch", new Kind(28, 1, 0.80f, 0.52f, 1.55f, 60));
        OF.put("rail_shot", new Kind(14, 0.55f, 0.78f, 1, 1.4f, 5)); OF.put("arms_shot_gauss", new Kind(7, 0.55f, 0.78f, 1, 1.1f, 3)); OF.put("plasma", new Kind(9, 0.80f, 0.50f, 1, 1.1f, 5)); OF.put("emp", new Kind(26, 0.60f, 0.72f, 1, 1.3f, 9));
    }
    private static Object place(double x, double y, double z) { return BlockPos.asLong((int) Math.floor(x / 4), (int) Math.floor(y / 4), (int) Math.floor(z / 4)); }
    /** A sound that has a light with it has just been made there. */
    public static void of(String sound, double x, double y, double z) { Kind k = OF.get(sound); if (k != null) Shine.flash(place(x, y, z), x, y, z, k.range, k.r, k.g, k.b, k.strong, k.ticks); }
    /** A gun that knows where its muzzle is. */
    public static void muzzle(Object gun, double x, double y, double z, boolean big) { Shine.flash(gun, x, y, z, big ? 17 : 8, 1, 0.80f, 0.50f, big ? 1.5f : 1.1f, big ? 4 : 2); }
    /** Of BlastClient's kinds. */
    public static void blast(int kind, double x, double y, double z) {
        if (kind == 8 || kind == 13) return; if (kind == 19 || kind == 20) { Shine.flash(new Object(), x, y, z, kind == 19 ? 34 : 22, 1, 0.82f, 0.56f, kind == 19 ? 1.7f : 1.3f, kind == 19 ? 12 : 7); return; } boolean great = kind == 1 || kind == 9, gas = kind == 3;
        Shine.flash(new Object(), x, y + (great ? 3 : 1.6), z, kind >= 10 ? 11 : great ? 28 : kind == 2 || gas ? 26 : 19, 1, gas ? 0.62f : 0.76f, gas ? 0.30f : 0.46f, great ? 1.6f : 1.4f, kind >= 10 ? 6 : great ? 20 : gas ? 24 : kind == 2 ? 12 : 8);
    }
}
