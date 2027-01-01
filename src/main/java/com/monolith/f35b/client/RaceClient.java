package com.monolith.f35b.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.JetFire;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A race as the one who flies it sees it: rings of light, the clock, the place among the others, an arrow when the next ring is not before his eyes, and the best one as a light that flies ahead of him. */
public final class RaceClient {
    private static final class Ring { V3 c, d, u, v; double r; }
    public static boolean on, meet; public static String id = "", name = ""; static Ring[] rings = new Ring[0]; public static int next, place, men; static long startAt, doneMs = -1, myMs, bestMs; static String bestName = ""; static long[] split = new long[0]; static int[] way = new int[0];
    private static long deltaAt, delta, doneAt, missAt, countAt, hitAt; private static int count = -1, hit = -1; private static boolean record; private static int rank; private static long was;
    /** Everything the window of the races shows, as the server has told it last. */
    public static CompoundTag all = new CompoundTag();

    public static void init() { HudElementRegistry.addLast(MonolithF35B.id("race_hud"), (g, dt) -> hud(g, dt.getGameTimeDeltaPartialTick(false))); }
    public static void leave() { on = false; rings = new Ring[0]; all = new CompoundTag(); count = -1; doneMs = -1; id = ""; }
    private static void sound(SoundEvent e, float pitch, float loud) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, pitch, loud)); }

    public static void hear(String op, CompoundTag t) {
        long now = System.currentTimeMillis();
        switch (op) {
            case "race.all" -> all = t;
            case "race.go" -> {
                int[] a = t.getIntArray("r").orElse(new int[0]); rings = new Ring[a.length / 7]; for (int i = 0; i < rings.length; i++) { Ring o = new Ring(); o.c = new V3(a[i * 7] / 16.0, a[i * 7 + 1] / 16.0, a[i * 7 + 2] / 16.0); o.d = new V3(a[i * 7 + 3], a[i * 7 + 4], a[i * 7 + 5]).norm(); o.r = a[i * 7 + 6] / 16.0; V3 up = Math.abs(o.d.y) > 0.95 ? new V3(1, 0, 0) : new V3(0, 1, 0); o.u = o.d.cross(up).norm(); o.v = o.u.cross(o.d).norm(); rings[i] = o; }
                on = rings.length > 1; id = t.getStringOr("id", ""); name = t.getStringOr("n", ""); next = t.getIntOr("next", 0); meet = t.getBooleanOr("meet", false); bestName = t.getStringOr("bn", ""); bestMs = t.getLongOr("bms", 0); myMs = t.getLongOr("my", 0); split = t.getLongArray("bs").orElse(new long[0]); way = t.getIntArray("bw").orElse(new int[0]); startAt = 0; doneMs = -1; place = men = 0; deltaAt = doneAt = missAt = hitAt = 0; count = -1;
            }
            case "race.beat" -> {
                if (t.getBooleanOr("end", false)) { on = false; return; }
                if (t.contains("count")) { count = t.getIntOr("count", 0); countAt = now; sound(count == 0 ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_PLING.value(), count == 0 ? 1.4f : 0.8f, 1f); return; }
                if (t.getBooleanOr("miss", false)) { missAt = now; sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f, 1f); return; }
                int k = t.getIntOr("next", 0); long ms = t.getLongOr("ms", 0); place = t.getIntOr("place", place); men = t.getIntOr("men", men); startAt = now - ms - (long) (t.getDoubleOr("late", 0) * 50); if (k > 0) { hit = k - 1; hitAt = now; if (k - 1 > 0 && k - 1 < split.length) { delta = ms - split[k - 1]; deltaAt = now; } }
                next = k; if (t.getBooleanOr("done", false)) { doneMs = ms; doneAt = now; record = t.getBooleanOr("record", false); rank = t.getIntOr("rank", 0); was = t.getLongOr("was", 0); on = false; sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f); if (record) bestMs = ms; } else if (k > 0) sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.9f + 0.6f * k / Math.max(1, rings.length), 1f);
            }
            default -> { }
        }
    }

    // ------------------------------------------------------------------ the rings
    private static Vector3f point(Ring o, double a, double r, double along) { return JetAir.from(o.c.add(o.u.mul(Math.cos(a) * r)).add(o.v.mul(Math.sin(a) * r)).add(o.d.mul(along))); }
    static void draw(WorldRenderContext c) {
        Minecraft mc = Minecraft.getInstance(); long now = System.currentTimeMillis(); boolean fading = hit >= 0 && now - hitAt < 900 && hit < rings.length; if (!on && !fading || mc.level == null || c.consumers() == null) return;
        JetAir.eye = mc.gameRenderer.getMainCamera().position(); JetAir.pose = c.matrices() == null ? new PoseStack().last() : c.matrices().last(); JetAir.buf = c.consumers().getBuffer(JetFire.shine()); double t = now % 100000 / 1000.0; float day = JetFire.day();
        if (fading) { float k = (now - hitAt) / 900f; ring(rings[hit], 1 + 0.35 * k, 0.35f, 1f, 0.55f, (1 - k) * (1 - k), t, day, false); }
        if (!on) return; for (int i = Math.min(rings.length - 1, next + 2); i >= next; i--) { boolean last = i == rings.length - 1; float a = i == next ? 1 : i == next + 1 ? 0.55f : 0.28f; if (i == next) ring(rings[i], 1, 1f, last ? 0.95f : 0.66f, last ? 0.9f : 0.16f, a, t, day, true); else ring(rings[i], 1, 0.25f, 0.66f, 1f, a, t, day, false); }
        // from the next one to the one behind it: the way goes on there
        if (next + 1 < rings.length) { V3 a = rings[next].c, b = rings[next + 1].c, d = b.sub(a); int n = (int) Math.min(40, d.len() / 22); for (int i = 1; i < n; i++) { double f = (i + t * 0.8 % 1) / n; V3 p = a.add(d.mul(f)); p = p.add(new V3(0, Math.sin(Math.PI * f) * d.len() * 0.03, 0)); JetAir.spark(near(JetAir.from(p)), 0.5f, 0.35f, 0.75f, 1f, 0.5f); } }
        ghost(t);
    }
    /** What lies further than the picture reaches is drawn nearer and smaller: it looks the same. */
    private static Vector3f near(Vector3f p) { float l = p.length(); return l > 440 ? p.mul(440 / l) : p; }
    private static void ring(Ring o, double wide, float r, float g, float b, float a, double t, float day, boolean here) {
        double far = JetAir.from(o.c).length(); int n = far > 300 ? 30 : 46; float bead = (float) (Math.max(0.9, 2 * Math.PI * o.r * wide / n * 0.72) * Math.min(1, 440 / Math.max(1, far))), pulse = here ? 0.82f + 0.18f * (float) Math.sin(t * 6) : 1; a *= pulse;
        for (int i = 0; i < n; i++) { Vector3f p = near(point(o, i * 2 * Math.PI / n + t * (here ? 0.35 : 0.1), o.r * wide, 0)); JetAir.spark(p, bead, r, g, b, (0.55f + 0.2f * day) * a); JetAir.spark(p, bead * 0.34f, 0.6f + 0.4f * r, 0.6f + 0.4f * g, 0.6f + 0.4f * b, a); }
        if (here) for (int k = 0; k < 3; k++) for (int i = 0; i < 4; i++) { double s = ((t * 1.1 + k / 3.0) % 1) * 2 - 1; JetAir.spark(near(point(o, i * Math.PI / 2 + Math.PI / 4, o.r * 0.72, s * 9)), 0.7f * (float) Math.min(1, 440 / Math.max(1, far)), r, g, b, (float) (1 - Math.abs(s)) * 0.8f); }
    }
    /** Where the best one was at this moment of his flight. */
    private static V3 best(long ms) { double k = ms / 200.0; int i = (int) k; if (i < 0 || (i + 2) * 3 > way.length) return null; double f = k - i; return new V3((way[i * 3] + (way[i * 3 + 3] - way[i * 3]) * f) / 4, (way[i * 3 + 1] + (way[i * 3 + 4] - way[i * 3 + 1]) * f) / 4, (way[i * 3 + 2] + (way[i * 3 + 5] - way[i * 3 + 2]) * f) / 4); }
    private static void ghost(double t) { if (startAt == 0 || way.length < 6) return; long ms = System.currentTimeMillis() - startAt; for (int i = 0; i < 12; i++) { V3 p = best(ms - i * 90L); if (p == null) continue; float k = 1 - i / 12f; JetAir.spark(near(JetAir.from(p)), i == 0 ? 3.2f : 1.6f * k, 1f, 0.82f, 0.35f, 0.55f * k); if (i == 0) JetAir.spark(near(JetAir.from(p)), 1f, 1f, 1f, 0.9f, 1f); } }

    // ------------------------------------------------------------------ over the picture
    public static String time(long ms) { ms = Math.max(0, ms); return ms / 60000 + ":" + String.format(Locale.ROOT, "%02d.%03d", ms / 1000 % 60, ms % 1000); }
    private static String diff(long ms) { return (ms < 0 ? "-" : "+") + String.format(Locale.ROOT, "%d.%03d", Math.abs(ms) / 1000, Math.abs(ms) % 1000); }
    private static void big(GuiGraphics g, Font f, String s, int x, int y, float k, int c) { g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(k, k); g.drawString(f, s, -f.width(s) / 2, 0, c, true); g.pose().popMatrix(); }
    private static void hud(GuiGraphics g, float pt) {
        Minecraft mc = Minecraft.getInstance(); long now = System.currentTimeMillis(); if (mc.player == null || mc.options.hideGui) return; int w = g.guiWidth(), h = g.guiHeight(); Font f = mc.font;
        if (doneMs >= 0 && now - doneAt < 9000) {
            int y = h / 5; big(g, f, record ? Os.L("НОВЫЙ РЕКОРД", "NEW RECORD") : Os.L("ФИНИШ", "FINISH"), w / 2, y, 2f, record ? 0xFFF0B04A : 0xFFF4F6F8); big(g, f, time(doneMs), w / 2, y + 24, 3f, 0xFFFFFFFF); StringBuilder s = new StringBuilder(name); if (men > 0) s.append(Os.L(", место ", ", place ")).append(place).append(Os.L(" из ", " of ")).append(men); if (rank > 0) s.append(Os.L(", в таблице ", ", in the table ")).append(rank); if (was > 0) s.append(", ").append(diff(doneMs - was)); big(g, f, s.toString(), w / 2, y + 54, 1f, was > 0 && doneMs < was ? 0xFF4CD08C : 0xFFB0B8BC);
        }
        if (count >= 0 && now - countAt < 1000) big(g, f, count == 0 ? Os.L("СТАРТ!", "GO!") : String.valueOf(count), w / 2, h / 3, 5f - (now - countAt) / 600f, count == 0 ? 0xFF4CD08C : 0xFFF0B04A);
        if (!on || rings.length == 0) return; boolean runs = startAt > 0;
        int y = 6; g.fill(w / 2 - 62, y - 2, w / 2 + 62, y + (bestMs > 0 ? 40 : 30), 0x70101618); big(g, f, runs ? time(now - startAt) : meet ? Os.L("жди старта", "wait") : Os.L("к первому кольцу", "to the first ring"), w / 2, y + 2, runs ? 1.8f : 1f, 0xFFFFFFFF); String line = Os.L("кольцо ", "ring ") + Math.min(next + 1, rings.length) + "/" + rings.length + (men > 1 ? "   " + place + Os.L("-й из ", " of ") + men : ""); big(g, f, line, w / 2, y + 19, 1f, 0xFFF0B04A); if (bestMs > 0) big(g, f, Os.L("рекорд ", "best ") + time(bestMs) + " " + bestName, w / 2, y + 29, 0.8f, 0xFFB0B8BC);
        if (now - deltaAt < 2600) big(g, f, diff(delta), w / 2, y + 46, 1.6f, delta <= 0 ? 0xFF4CD08C : 0xFFE8605A); if (now - missAt < 2200) big(g, f, Os.L("Мимо кольца, вернись", "Missed the ring, go back"), w / 2, h / 4 + 14, 1.4f, 0xFFE8605A);
        // the arrow
        Ring o = rings[Math.min(next, rings.length - 1)]; var cam = mc.gameRenderer.getMainCamera(); var e = cam.position(); double dx = o.c.x - e.x, dy = o.c.y - e.y, dz = o.c.z - e.z; Vector3f v = new Vector3f((float) dx, (float) dy, (float) dz).rotate(new Quaternionf(cam.rotation()).conjugate()); double k = h / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2), sx = v.x / Math.max(0.01, -v.z) * k, sy = -v.y / Math.max(0.01, -v.z) * k; String far = Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz)) + Os.L(" м", " m");
        if (v.z < -1 && Math.abs(sx) < w / 2.0 - 24 && Math.abs(sy) < h / 2.0 - 30) { int x = (int) (w / 2.0 + sx), q = (int) (h / 2.0 + sy); g.drawString(f, far, x - f.width(far) / 2, q + 9, 0xFFF0B04A, true); g.fill(x - 1, q - 5, x + 1, q + 5, 0xC0F0B04A); g.fill(x - 5, q - 1, x + 5, q + 1, 0xC0F0B04A); return; }
        double a = Math.atan2(-v.y, v.x); int x = (int) (w / 2.0 + Math.cos(a) * (w / 2.0 - 46)), q = (int) (h / 2.0 + Math.sin(a) * (h / 2.0 - 52)); g.pose().pushMatrix(); g.pose().translate(x, q); g.pose().rotate((float) a); for (int i = 0; i < 9; i++) g.fill(9 - i * 2, -i, 11 - i * 2, i + 1, 0xE0F0B04A); g.pose().popMatrix(); g.drawString(f, far, x - f.width(far) / 2, q + 13, 0xFFF0B04A, true);
    }
    public static List<CompoundTag> list(String k) { List<CompoundTag> o = new ArrayList<>(); var l = all.getListOrEmpty(k); for (int i = 0; i < l.size(); i++) o.add(l.getCompoundOrEmpty(i)); return o; }
    private RaceClient() { }
}
