package com.monolith.f35b.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.client.mesh.JetFire;
import com.monolith.f35b.client.mesh.MeshRenderer;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.show.Smoke;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * An air show for the eye: the coloured threads behind the machines, half a minute long, that bend and thicken and stand in the sky after the machine has gone, and the lamps
 * on wings and tails. Every game draws for itself what it sees of the machines, so whoever comes too late for a loop still sees the ring of it.
 */
public final class ShowClient {
    /** Ticks a place of a thread lasts, and how many places a thread has at most. */
    private static final int LIFE = 520, PLACES = 300;
    private static final class Thread {
        Entity of; int id, k; boolean on; int n; final V3[] p = new V3[PLACES]; final int[] c = new int[PLACES], born = new int[PLACES]; final float[] a = new float[PLACES]; int life = LIFE;
        void put(V3 at, int colour, int tick, float much) {
            if (n > 1 && a[0] > 0 && much > 0 && p[0].sub(p[1]).len() < 3.2) { p[0] = at; return; }               // the newest place goes with the machine until it is far enough from the last
            if (n == PLACES) n--; System.arraycopy(p, 0, p, 1, n); System.arraycopy(c, 0, c, 1, n); System.arraycopy(born, 0, born, 1, n); System.arraycopy(a, 0, a, 1, n); p[0] = at; c[0] = colour; born[0] = tick; a[0] = much; n++;
        }
    }
    private static final Map<Long, Thread> ALL = new HashMap<>(); private static ClientLevel here; private static int tick;
    /** A shader pack lets the sky through whatever floats in it: with one the smoke is laid on thicker. */
    private static boolean pack; private static float thick(float a) { return pack ? 1 - (float) Math.pow(1 - Math.max(0, Math.min(1, a)), 2.6) : a; }
    /** For the trials: how many threads stand in the sky and how many places they have together; how many lamps burned in the last picture. */
    public static int lamps; public static String told() { int n = 0; for (Thread t : ALL.values()) n += t.n; return ALL.size() + " threads, " + n + " places, " + lamps + " lamps"; }

    public static void init() { ClientTickEvents.END_CLIENT_TICK.register(ShowClient::tick); RaceClient.init(); OpsClient.init(); StoryScene.wire(); MineClient.init(); }

    /** "~" and ticks behind the colours: how long the thread stands in the sky. */
    private static int life(String s) { int i = s.indexOf('~'); try { return i < 0 ? LIFE : Math.max(40, Math.min(LIFE, Integer.parseInt(s.substring(i + 1)))); } catch (NumberFormatException e) { return LIFE; } }
    private static int[] colours(String s, int t) {
        int cut = s.indexOf('~'); if (cut >= 0) s = s.substring(0, cut);
        if (s.equals("rainbow")) { int[] o = new int[3]; for (int i = 0; i < 3; i++) o[i] = Mth.hsvToRgb(Mth.positiveModulo(t / 160f + i * 0.09f, 1f), 0.86f, 1f) & 0xFFFFFF; return o; }
        String[] w = s.split("/"); int[] o = new int[w.length]; try { for (int i = 0; i < o.length; i++) o[i] = Integer.parseInt(w[i], 16) & 0xFFFFFF; } catch (NumberFormatException e) { return new int[]{0xF4F6F8}; } return o;
    }
    /** Where the threads begin, in the axes of the machine: one behind the tail, or the two wings with the tail between them. */
    private static Vector3f[] mouths(Entity e, int n) {
        if (e instanceof AircraftEntity j) { MeshRenderer.Air a = MeshRenderer.air(j); if (a == null) return null; Vector3f mid = new Vector3f(); for (Vector3f q : a.pipes()) mid.add(q); mid.div(a.pipes().length).add(0, 0, 0.6f); if (n < 3) return new Vector3f[]{mid}; Vector3f l = new Vector3f(a.tips()[0]).mul(0.9f, 1, 1), r = new Vector3f(a.tips()[1]).mul(0.9f, 1, 1); return new Vector3f[]{l, mid, r}; }
        if (e instanceof HeliEntity h) { V3 t = h.spec().tail; float z = t == null ? 3.4f : (float) t.z * 0.62f; Vector3f mid = new Vector3f(0, 0.5f, z); return n < 3 ? new Vector3f[]{mid} : new Vector3f[]{new Vector3f(-1.5f, 0.2f, z * 0.5f), mid, new Vector3f(1.5f, 0.2f, z * 0.5f)}; } return null;
    }
    private static Quat lies(Entity e) { return e instanceof AircraftEntity j ? j.st.q : e instanceof HeliEntity h ? h.st.q : Quat.ID; }
    private static boolean runs(Entity e) { return e instanceof AircraftEntity j ? j.vis[AircraftEntity.N1] > 0.12f || j.vis[AircraftEntity.ENGINE] > 0.5f : e instanceof HeliEntity h && h.vis[HeliEntity.ROTOR] > 0.15f; }

    private static void tick(Minecraft mc) {
        LocalPlayer me = mc.player; if (mc.level == null || me == null) { ALL.clear(); here = null; RaceClient.leave(); OpsClient.leave(); StoryScene.leave(); MineClient.leave(); return; } if (here != mc.level) { ALL.clear(); here = mc.level; } if (mc.isPaused()) return; tick++;
        while (KeyBinds.SMOKE.consumeClick()) press(mc, me);
        for (Thread t : ALL.values()) t.on = false;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!Smoke.fit(e)) continue; String s = Smoke.of(e); if (s.isEmpty() || !runs(e)) continue; int[] c = colours(s, tick); Vector3f[] m = mouths(e, c.length); if (m == null) continue; V3 p = new V3(e.getX(), e.getY(), e.getZ()); Quat q = lies(e);
            for (int k = 0; k < m.length; k++) { long id = e.getId() * 4L + k; Thread t = ALL.get(id); if (t == null || t.of != e) { if (t != null) ALL.put(-(long) tick * 8 - k - 1, t); t = new Thread(); t.of = e; t.id = e.getId(); t.k = k; ALL.put(id, t); } t.on = true; t.life = life(s); t.put(JetAir.at(p, q, m[k]), c[Math.min(k, c.length - 1)], tick, 1); }
        }
        for (Iterator<Thread> it = ALL.values().iterator(); it.hasNext(); ) { Thread t = it.next(); if (!t.on && t.n > 0 && t.a[0] > 0) t.put(t.p[0], t.c[0], tick, 0); while (t.n > 0 && tick - t.born[t.n - 1] > t.life) t.n--; if (t.n == 0 && !t.on) it.remove(); }
    }
    /** The key of the smoke: on in the colours that were chosen last, and off. */
    private static void press(Minecraft mc, LocalPlayer me) {
        Entity e = me.getVehicle(); if (e == null || !Smoke.fit(e)) return; boolean on = Smoke.of(e).isEmpty(); int n = Math.max(0, Math.min(Smoke.ALL.size() - 1, Os.set.smoke)); Os.send("show", "what", "smoke", "n", on ? n : -1);
        me.displayClientMessage(Component.literal(on ? Os.L("Дым: ", "Smoke: ") + Os.L(Smoke.ALL.get(n).ru(), Smoke.ALL.get(n).en()) : Os.L("Дым выключен", "Smoke off")), true);
    }

    // ------------------------------------------------------------------ every picture
    static void draw(WorldRenderContext c) {
        Minecraft mc = Minecraft.getInstance(); lamps = 0; if (mc.level == null || c.consumers() == null) return; pack = com.monolith.f35b.client.mesh.Packs.inUse(); JetAir.eye = mc.gameRenderer.getMainCamera().position(); float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true); JetAir.pose = c.matrices() == null ? new PoseStack().last() : c.matrices().last(); boolean few = mc.options.particles().get() == net.minecraft.server.level.ParticleStatus.MINIMAL;
        if (!ALL.isEmpty()) {
            VertexConsumer b = c.consumers().getBuffer(JetFire.stream()); List<Vector3f[]> way = new ArrayList<>(); List<Thread> who = new ArrayList<>();
            for (Thread t : ALL.values()) { Vector3f[] q = places(t, pt); if (q == null) continue; way.add(q); who.add(t); band(b, t, q, pt, 1f, 0.62f); }
            if (!few) for (int i = 0; i < way.size(); i++) band(b, who.get(i), way.get(i), pt, 0.52f, 0.5f);
            if (!few) { b = c.consumers().getBuffer(JetFire.billow()); int left = 420; for (int i = 0; i < way.size() && left > 0; i++) left = billows(b, who.get(i), way.get(i), pt, left); }
        }
        lights(mc, c, pt);
    }
    /** Where the thread runs now: the wind has bent it, each place in its own way, the more the older it is. */
    private static Vector3f[] places(Thread t, float pt) {
        if (t.n < 2) return null; Vector3f[] q = new Vector3f[t.n]; float near = 1e9f;
        for (int i = 0; i < t.n; i++) { double age = tick - t.born[i] + pt, w = Math.min(2.4, age * 0.0072), h = t.born[i] * 0.62 + t.k * 131 + t.id * 7; V3 p = t.p[i]; if (i == 0 && t.on && t.of != null && !t.of.isRemoved()) p = head(t, pt); q[i] = JetAir.from(new V3(p.x + (Math.sin(h * 0.13 + age * 0.011) + 0.45 * Math.sin(h * 0.37)) * w + age * 0.006, p.y + (Math.sin(h * 0.19 + 2) * 0.7 + 0.3 * Math.sin(h * 0.41)) * w + age * 0.0045, p.z + (Math.cos(h * 0.11 + age * 0.009) + 0.45 * Math.cos(h * 0.31)) * w)); near = Math.min(near, q[i].lengthSquared()); }
        return near > 520 * 520 ? null : q;
    }
    private static V3 head(Thread t, float pt) {
        Entity e = t.of; Quaternionf o = e instanceof AircraftEntity j ? j.renderQuat(pt) : ((HeliEntity) e).renderQuat(pt); Vector3f[] m = mouths(e, 3); if (m == null) return t.p[0]; String s = Smoke.of(e); boolean three = s.startsWith("rainbow") || s.indexOf('/') > 0; Vector3f at = three ? m[Math.min(2, t.k)] : m[1];
        return new V3(Mth.lerp(pt, e.xOld, e.getX()), Mth.lerp(pt, e.yOld, e.getY()), Mth.lerp(pt, e.zOld, e.getZ())).add(new Quat(o.x, o.y, o.z, o.w).rot(new V3(at.x, at.y, at.z)));
    }
    private static float strong(Thread t, int i, float pt) { float age = tick - t.born[i] + pt, x = Math.max(0, 1 - age / t.life); return t.a[i] * Math.min(1, x * 2.1f) * (0.82f + 0.18f * (float) JetAir.any(t.born[i], t.k + 3)); }
    private static float wide(Thread t, int i, float pt) { float age = Math.max(0, tick - t.born[i] + pt); return (float) (0.55 + 2.9 * (1 - Math.exp(-age / 75)) + age * 0.005); }
    private static void band(VertexConsumer b, Thread t, Vector3f[] q, float pt, float share, float much) {
        int n = q.length, step = q[0].length() > 260 ? 2 : 1; Vector3f lastL = null, lastR = null; float lastA = 0; int lastC = 0;
        for (int i = 0; i < n; i = i + step < n || i == n - 1 ? i + step : n - 1) {
            Vector3f d = new Vector3f(q[Math.max(0, i - 1)]).sub(q[Math.min(n - 1, i + 1)]); if (d.lengthSquared() < 1e-7f) d.set(0, 1, 0); Vector3f s = d.cross(new Vector3f(q[i]).negate()); if (s.lengthSquared() < 1e-9f) s.set(0, 1, 0); s.normalize();
            float w = Math.max(wide(t, i, pt) * share, q[i].length() * 0.0011f), a = thick(strong(t, i, pt) * much) * JetAir.near(q[i]); Vector3f l = new Vector3f(s).mul(-w).add(q[i]), r = new Vector3f(s).mul(w).add(q[i]);
            if (lastL != null && lastA + a > 0.01f) { edge(b, lastL, 0, lastC, lastA); edge(b, lastR, 1, lastC, lastA); edge(b, r, 1, t.c[i], a); edge(b, l, 0, t.c[i], a); }
            lastL = l; lastR = r; lastA = a; lastC = t.c[i];
        }
    }
    private static void edge(VertexConsumer b, Vector3f p, float v, int c, float a) { b.addVertex(JetAir.pose, p.x, p.y, p.z).setUv(0.5f, v).setColor((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, Math.max(0, Math.min(1, a))).setLight(JetFire.SKY); }
    /** Close by a thread is made of clouds. */
    private static int billows(VertexConsumer b, Thread t, Vector3f[] q, float pt, int left) {
        for (int i = 1; i < q.length && left > 0; i++) {
            float far = q[i].length(); if (far > 150 || far < 1.5f) continue; float r = wide(t, i, pt) * (0.95f + 0.5f * (float) JetAir.any(t.born[i], 11)), a = thick(strong(t, i, pt) * 0.34f) * Math.max(0, Math.min(1, (far - r * 0.6f) / (r * 2 + 1))) * Math.min(1, (150 - far) / 40); if (a < 0.02f) continue; left--;
            Vector3f to = new Vector3f(q[i]).div(-far), u = Math.abs(to.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), x = u.cross(to).normalize().mul(r), y = new Vector3f(to).cross(x).normalize().mul(r); double g = JetAir.any(t.born[i], 5) - 0.5; Vector3f m = new Vector3f(x).mul((float) g * 0.5f).add(new Vector3f(y).mul((float) (JetAir.any(t.born[i], 6) - 0.5) * 0.5f)).add(q[i]); int c = t.c[i]; float k = 0.88f + 0.24f * (float) JetAir.any(t.born[i], 9);
            for (int v = 0; v < 4; v++) { int h = v == 1 || v == 2 ? 1 : -1, w = v > 1 ? 1 : -1; b.addVertex(JetAir.pose, m.x + x.x * h + y.x * w, m.y + x.y * h + y.y * w, m.z + x.z * h + y.z * w).setUv(h > 0 ? 1 : 0, w > 0 ? 1 : 0).setColor(Math.min(1, (c >> 16 & 255) / 255f * k), Math.min(1, (c >> 8 & 255) / 255f * k), Math.min(1, (c & 255) / 255f * k), a).setLight(JetFire.SKY); }
        }
        return left;
    }

    // ------------------------------------------------------------------ the lamps of the machines
    /** Red on the left wing, green on the right one, white behind; a red one that breathes over the back, two white flashes on the tips, and with the wheels out two strong ones ahead. */
    private static void lights(Minecraft mc, WorldRenderContext c, float pt) {
        float day = JetFire.day(), dim = 1 - 0.55f * day; boolean started = false; double now = tick + pt;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!Smoke.fit(e) || e.isRemoved()) continue; int mode = Smoke.lamps(e); if (mode == Smoke.NEVER || !runs(e)) continue; boolean jet = e instanceof AircraftEntity, down = jet ? ((AircraftEntity) e).vis[AircraftEntity.GEAR] > 0.6f : ((HeliEntity) e).st.onGround || e.getY() - ground(mc, e) < 26; if (mode == Smoke.AUTO && !down && Smoke.of(e).isEmpty()) continue;
            Vector3f[] m = mouths(e, 3); if (m == null) continue; if (!started) { JetAir.buf = c.consumers().getBuffer(JetFire.shine()); started = true; }
            Quaternionf o = jet ? ((AircraftEntity) e).renderQuat(pt) : ((HeliEntity) e).renderQuat(pt); Quat q = new Quat(o.x, o.y, o.z, o.w); V3 p = new V3(Mth.lerp(pt, e.xOld, e.getX()), Mth.lerp(pt, e.yOld, e.getY()), Mth.lerp(pt, e.zOld, e.getZ())); double t = now + e.getId() * 7; float size = jet ? 1 : 0.7f, wing = m[2].x / 0.9f;
            Vector3f left = JetAir.from(JetAir.at(p, q, new Vector3f(-wing, m[0].y, m[0].z))), right = JetAir.from(JetAir.at(p, q, new Vector3f(wing, m[2].y, m[2].z))), tail = JetAir.from(JetAir.at(p, q, new Vector3f(0, m[1].y + 0.5f, m[1].z + 0.3f))); if (left.length() > 640) continue;
            glow(left, size, 1f, 0.10f, 0.06f, dim); glow(right, size, 0.08f, 1f, 0.28f, dim); glow(tail, size * 0.8f, 1f, 0.95f, 0.85f, dim * 0.8f);
            double beat = t % 26; if (beat < 1.6 || beat > 4 && beat < 5.6) { flash(left, size, dim); flash(right, size, dim); } float breath = (float) Math.max(0, Math.sin(t * 0.24)); breath *= breath * breath; if (breath > 0.05f) { Vector3f back = JetAir.from(JetAir.at(p, q, new Vector3f(0, jet ? 1.5f : 1.9f, 0))); JetAir.spark(back, (pack ? 0.8f : 1.5f) * size, 1f, 0.12f, 0.06f, (pack ? 0.28f : 0.55f) * breath * dim); JetAir.spark(back, 0.4f * size, 1f, 0.6f, 0.5f, breath); lamps++; }
            if (down) { V3 f = q.forward(); for (int k = -1; k <= 1; k += 2) { Vector3f a = JetAir.from(JetAir.at(p, q, new Vector3f(k * (jet ? 1.3f : 0.6f), -0.7f, jet ? -4.2f : -2.6f))); float len = a.length(); if (len < 0.5f) continue; float to = (float) -(a.x * f.x + a.y * f.y + a.z * f.z) / len; if (to < 0.15f) continue; float s = (to - 0.15f) / 0.85f; s *= s * s; JetAir.spark(a, (1.2f + 5.4f * s) * size * (pack ? 0.42f : 1), 1f, 0.95f, 0.84f, (0.10f + 0.34f * s) * dim * (pack ? 0.30f : 1)); JetAir.spark(a, (0.6f + 1.5f * s) * size * (pack ? 0.6f : 1), 1f, 0.97f, 0.9f, (0.16f + 0.3f * s) * dim * (pack ? 0.45f : 1));             // a shader pack makes light of light: what is soft without one blinds with it
                 JetAir.spark(a, (0.28f + 0.3f * s) * size, 1f, 1f, 1f, 0.5f + 0.5f * s); lamps++; } }
        }
    }
    private static double ground(Minecraft mc, Entity e) { return mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, Mth.floor(e.getX()), Mth.floor(e.getZ())); }
    private static void glow(Vector3f p, float size, float r, float g, float b, float a) { JetAir.spark(p, (pack ? 0.62f : 1.15f) * size, r, g, b, (pack ? 0.26f : 0.5f) * a); JetAir.spark(p, 0.32f * size, 0.5f + 0.5f * r, 0.5f + 0.5f * g, 0.5f + 0.5f * b, Math.min(1, a + 0.3f)); lamps++; }
    private static void flash(Vector3f p, float size, float a) { JetAir.spark(p, (pack ? 1.1f : 2.3f) * size, 0.9f, 0.95f, 1f, (pack ? 0.18f : 0.42f) * a); JetAir.spark(p, 0.55f * size, 1f, 1f, 1f, 1f); lamps++; }
    private ShowClient() { }
}
