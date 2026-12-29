package com.monolith.f35b.client.trailer;

import com.monolith.f35b.trailer.Emblem;
import com.monolith.f35b.trailer.Pitch;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.trailer.Plan;
import com.monolith.f35b.trailer.Script;
import com.monolith.f35b.trailer.UltraScript;
import com.monolith.f35b.trailer.UltraWays;
import com.monolith.f35b.entity.TankEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

/**
 * What the game of whoever films does for the second film, beside what {@link Film} does for both: it puts the cast where the script has it between the server's
 * ticks, sets the hour and the air of the shot, and writes the titles: the man's name, the countries with their flags, the count before the shot, the word that
 * comes with MONOLITH, and the card at the end.
 */
public final class UltraFilm {
    private static final UltraScript.Man NOW = new UltraScript.Man(), WAS = new UltraScript.Man();
    private static final UltraScript.Air AIR = new UltraScript.Air();
    private static final UltraWays.Car CAR = new UltraWays.Car(), CAR_WAS = new UltraWays.Car();
    private static final com.monolith.f35b.trailer.Script.Pose JET = new com.monolith.f35b.trailer.Script.Pose(), JET_WAS = new com.monolith.f35b.trailer.Script.Pose();
    private static final int GOLD = 0xE8B73B, PALE = 0xF4F4F2;

    /** Once a tick: everybody stands where the script has him, and came from where it had him a tick ago, both reckoned inside the picture that is being drawn. */
    /**
     * The eye rides behind a shell: the script says where the shell ought to be, but what is drawn is the shell as this game has it, a tick or two of the wire behind that.
     * So the eye is moved along the line of fire by as much as the shell that is seen lies behind the one that is reckoned. No shell to be seen: the script's word stands.
     */
    static void follow(ClientLevel l, float pt, Script.Cam c) {
        if (l == null) return; V3 d = c.look.sub(c.eye).norm(); double best = 1e9, lag = 0;
        for (Entity e : l.entitiesForRendering()) {
            if (!(e instanceof com.monolith.f35b.entity.ShellEntity)) continue; net.minecraft.world.phys.Vec3 at = e.getPosition(pt);
            V3 rel = new V3(at.x - c.eye.x, at.y - c.eye.y, at.z - c.eye.z); double along = rel.dot(d), off = rel.sub(d.mul(along)).len();
            if (off < 1.6 && along > -14 && along < 14 && off < best) { best = off; lag = along - 2.6; }       // the one on this line of fire; the script holds the eye 2.6 behind its shell
        }
        if (best < 1e8) { V3 by = d.mul(lag); c.eye = c.eye.add(by); c.look = c.look.add(by); }
    }

    /**
     * Everybody between two places of the script: where the film was a tick of the game ago, and where it is now, less a hair, so that a cut falling on this tick is not seen
     * before it is there. A tick of the game may be worth four of the film (a slow shot) or a twentieth of one (the game stands still, and this side ticks on).
     */
    static void place(ClientLevel l, Plan plan, double at, double worth, int[] units, int man, int jet) {
        double n = at, hair = 0.001 * Math.min(1, worth);
        if (jet >= 0 && l.getEntity(jet) instanceof com.monolith.f35b.entity.AircraftEntity a) {      // the one in the air: between its two places of the script, like everybody
            UltraScript.jet(plan, n - worth, JET_WAS); UltraScript.jet(plan, n - hair, JET);
            if (JET.shown && JET_WAS.shown) { a.led(JET_WAS.q, JET.q); a.setPos(JET.pos.x, JET.pos.y, JET.pos.z); a.xo = a.xOld = JET_WAS.pos.x; a.yo = a.yOld = JET_WAS.pos.y; a.zo = a.zOld = JET_WAS.pos.z; }
        }
        Entity e = man < 0 ? null : l.getEntity(man);
        if (e != null) {
            UltraScript.man(plan, n - worth, WAS); UltraScript.man(plan, n - hair, NOW);
            if (NOW.shown) { UltraScript.Man w = WAS.shown ? WAS : NOW; e.setPos(NOW.x, NOW.y, NOW.z); e.xo = e.xOld = w.x; e.yo = e.yOld = w.y; e.zo = e.zOld = w.z; }
        }
        for (int u = 0; u < units.length && u < UltraScript.UNITS; u++) {
            if (units[u] < 0 || !(l.getEntity(units[u]) instanceof TankEntity k)) continue;
            UltraWays.unit(plan, n - worth, u, CAR_WAS); UltraWays.unit(plan, n - hair, u, CAR); if (!CAR.pose.shown || !CAR_WAS.pose.shown) continue;
            k.prevQ = CAR_WAS.pose.q; k.st.pos = CAR.pose.pos; k.st.q = CAR.pose.q;
            k.setPos(CAR.pose.pos.x, CAR.pose.pos.y, CAR.pose.pos.z); k.xo = k.xOld = CAR_WAS.pose.pos.x; k.yo = k.yOld = CAR_WAS.pose.pos.y; k.zo = k.zOld = CAR_WAS.pose.pos.z;
        }
    }

    static void sky(ClientLevel l, Plan plan, double tick) {
        UltraScript.air(plan, tick, AIR); l.getLevelData().setDayTime(AIR.hour); l.setRainLevel(AIR.rain); l.setThunderLevel(AIR.thunder);
        Film.fog = AIR.to > 0; Film.fogFrom = AIR.from; Film.fogTo = AIR.to; Film.fogRgb = AIR.rgb; Film.fogOwn = AIR.own;
    }

    // ------------------------------------------------------------------ what is written over the picture
    private static void flag(GuiGraphics g, int k, float x, float y, float cell, float a) {
        for (int j = 0; j < 6; j++) for (int i = 0; i < 9; i++)
            g.fill(Math.round(x + i * cell), Math.round(y + j * cell), Math.round(x + (i + 1) * cell), Math.round(y + (j + 1) * cell), Film.shade(a, Pitch.rgb(Pitch.FLAGS[k][j].charAt(i))));
    }
    private static void centred(GuiGraphics g, Font f, String s, float mid, float y, float size, float a, int rgb) {
        float x = mid - f.width(s) * size / 2; Film.text(g, f, s, x + 0.12f * size, y + 0.12f * size, size, Film.shade(a * 0.75f, 0)); Film.text(g, f, s, x, y, size, Film.shade(a, rgb));
    }
    private static float in(double n, double ticks) { return (float) Math.max(0, Math.min(1, n / ticks)); }

    /**
     * @param cw the width and height of the picture as it will be looked at, u a hundred-and-eightieth of its short side
     * @param upright such a picture keeps its lower fifth and the right-hand strip free: whatever shows it puts its own buttons there
     */
    static void titles(GuiGraphics g, Font f, Plan p, double time, float cw, float ch, float u, boolean upright, boolean ru) {
        int k = p.at((int) Math.floor(time)); if (k < 0 || k >= p.names.length) return;
        double n = time - p.start[k], len = p.length(k), b = p.beatAt(time); float wide = upright ? cw * 0.85f : cw, low = upright ? ch * 0.80f : ch, mid = wide / 2;
        if (k == UltraScript.H1) {                                                              // who he is
            String s = ru ? "РИП" : "RIP"; float a = in(n, 5) * in(len - n, 4), size = 5.2f * u * (1.14f - 0.14f * in(n, 5)), y = upright ? ch * 0.66f - 8 * size : ch * 0.5f - 4 * size, x = upright ? mid : wide * 0.72f;
            centred(g, f, s, x, y, size, a, PALE);                                                // beside him in the wide picture, under him in the upright one
            g.fill(Math.round(x - 34 * u * in(n, 8)), Math.round(y + 8.7f * size), Math.round(x + 34 * u * in(n, 8)), Math.round(y + 8.7f * size + 1.3f * u), Film.shade(a, GOLD));
        } else if (k >= UltraScript.S1 && k <= UltraScript.S11) {                               // a country: its flag, its name, its tank
            int land = k - UltraScript.S1, tank = UltraScript.FLAGSHIP[land]; String name = (ru ? Pitch.RU : Pitch.EN)[land], what = (ru ? UltraScript.NAMES_RU : UltraScript.NAMES_EN)[tank];
            float a = in(n, 3) * in(len - n, 2), cell = 3.6f * u, x = 13 * u, k1 = Math.min(1.75f * u, (wide - x - 9 * cell - 14 * u) / f.width(name)), k2 = Math.min(1.0f * u, (wide - x - 9 * cell - 14 * u) / f.width(what)), y = upright ? ch * 0.74f - 6 * cell : ch - 42 * u;
            g.fill(Math.round(x - 3 * u), Math.round(y - 3 * u), Math.round(x + 9 * cell + 6 * u + Math.max(f.width(name) * k1, f.width(what) * k2) + 5 * u), Math.round(y + 6 * cell + 3 * u), Film.shade(a * 0.55f, 0));
            flag(g, land, x, y, cell, a);                                                       // the flag as high as the two lines beside it: the country above, its tank below
            float tx = x + 9 * cell + 6 * u; Film.text(g, f, name, tx + 0.4f * u, y + 0.4f * u, k1, Film.shade(a * 0.7f, 0)); Film.text(g, f, name, tx, y, k1, Film.shade(a, PALE));
            Film.text(g, f, what, tx, y + 6 * cell - 8 * k2, k2, Film.shade(a, Emblem.RED));
        } else if (k == UltraScript.L2) {                                                       // the oldest of them all, and its year
            String s = ru ? "Рено FT-17, 1917" : "Renault FT-17, 1917"; float a = in(n - len * 0.35, 4) * in(len - n, 3), size = Math.min(2.4f * u, wide * 0.92f / Math.max(1, f.width(s)));      // never wider than the picture: the upright one is narrow
            if (a > 0.01f) centred(g, f, s, mid, low - (upright ? 26 : 34) * u - 8 * size, size, a, PALE);
        } else if (k >= UltraScript.C1 && k <= UltraScript.C1 + 2) {                            // three, two, one: as high as the picture
            String s = String.valueOf(3 - (k - UltraScript.C1)); float a = 0.85f * in(n, 2) * (0.45f + 0.55f * in(len - n, len * 0.8)), size = 9.5f * u * (1.2f - 0.2f * in(n, 4));
            centred(g, f, s, upright ? mid : wide * 0.13f, (upright ? ch * 0.16f : ch * 0.5f) - 4 * size, size, a, PALE);       // beside what is shown, not on it: at the left in the wide picture, at the top in the upright one
        } else if (k == UltraScript.M1) {                                                       // a syllable a beat, and on the third the word stands
            int had = (int) Math.min(2, Math.floor(b - p.from[UltraScript.M1])); String[] parts = ru ? new String[]{"МО", "НО", "ЛИТ"} : new String[]{"MO", "NO", "LITH"};
            String s = had >= 2 ? parts[0] + parts[1] + parts[2] : had == 1 ? parts[0] + parts[1] : parts[0], whole = parts[0] + parts[1] + parts[2];
            double since = (b - p.from[UltraScript.M1] - had) * p.beat(); float size = Math.min(4.4f * u, wide * 0.8f / f.width(whole)) * (1.1f - 0.1f * in(since, 3)), x = mid - f.width(whole) * size / 2, y = (upright ? ch * 0.64f : ch * 0.80f) - 4 * size;
            Film.text(g, f, s, x + 0.12f * size, y + 0.12f * size, size, Film.shade(0.75f, 0)); Film.text(g, f, s, x, y, size, Film.shade(1, Emblem.RED));
        } else if (k == UltraScript.F1) {
            String s = ru ? "Чья возьмёт?" : "Who takes it?"; float size = Math.min(4.2f * u, wide * 0.84f / f.width(s));
            centred(g, f, s, mid, (upright ? ch * 0.40f : ch * 0.5f) - 4 * size, size, in(n - 1, 3), PALE);
        } else if (k == UltraScript.F2) {                                                       // choose your country: the flags come on one after another
            String s = ru ? "Выбери страну" : "Choose your country"; float size = Math.min(3.6f * u, wide * 0.84f / f.width(s)), top = upright ? ch * 0.30f : ch * 0.30f;
            centred(g, f, s, mid, top, size, in(n - 1, 3), PALE);
            int row = upright ? 6 : Pitch.N; float cell = upright ? 2.1f * u : 2.4f * u, gap = upright ? 4 * u : 5 * u, fy = top + 8 * size + 14 * u;
            for (int i = 0; i < Pitch.N; i++) {
                int r = i / row, c = i % row, inRow = Math.min(row, Pitch.N - r * row); float w = inRow * 9 * cell + (inRow - 1) * gap, a = in(n - len * 0.12 - i * len * 0.07, 2);
                if (a > 0.01f) flag(g, i, mid - w / 2 + c * (9 * cell + gap), fy + r * (6 * cell + gap), cell, a);
            }
        } else if (k == UltraScript.F3) {                                                       // the letter, the name, where to find it
            float t = (float) (n / 20.0), a1 = Math.min(1, t / 0.35f), size = 54 * u, x = mid - size / 2, y = (upright ? ch * 0.40f : ch * 0.5f) - size * 0.9f;
            Film.letter(g, x, y, size, Film.shade(a1, Emblem.RED));
            String a = "MONOLITH: ARSENAL", s1 = "monolith-arsenal.com", s2 = "discord.gg/monolitharsenal"; float ka = Math.min(2.6f * u, wide * 0.86f / f.width(a)), kb = Math.min(1.25f * u, wide * 0.8f / f.width(s2)), a2 = Math.max(0, Math.min(1, (t - 0.35f) / 0.4f));
            if (a2 > 0.02f) {
                float ty = y + size + 12 * u; Film.text(g, f, a, mid - f.width(a) * ka / 2, ty, ka, Film.shade(a2, 0xF2F2F0));
                g.fill(Math.round(mid - 22 * u), Math.round(ty + 9.5f * ka + 4 * u), Math.round(mid + 22 * u), Math.round(ty + 9.5f * ka + 5 * u), Film.shade(a2, Emblem.RED));
                Film.text(g, f, s1, mid - f.width(s1) * kb / 2, ty + 9.5f * ka + 10 * u, kb, Film.shade(a2, 0xC9C9C6)); Film.text(g, f, s2, mid - f.width(s2) * kb / 2, ty + 9.5f * ka + 10 * u + 11 * kb, kb, Film.shade(a2, 0xC9C9C6));
            }
        }
    }
    private UltraFilm() { }
}
