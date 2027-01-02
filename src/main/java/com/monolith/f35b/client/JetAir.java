package com.monolith.f35b.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.JetFire;
import com.monolith.f35b.client.mesh.MeshRenderer;
import com.monolith.f35b.client.mesh.Packs;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.physics.FlightModel;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * What an aircraft does to the air: the cloud over a wing that is pulled hard and the two threads off its tips, the cone about it when it comes close to the sound, the white
 * lines it draws high up, and the clap when it has gone by faster than its own noise. Every client works it out for himself from what he sees of the machine.
 */
public final class JetAir {
    /** Ticks a thread off a wing tip lasts; places of a white line high up and ticks from one to the next. */
    private static final int THREAD = 30, LINE = 84, STEP = 3;
    /** From this height on it is cold enough for white lines. */
    private static final double COLD = 205;

    private static final class Wake {
        AircraftEntity of; int id; double half; Vector3f[] tips, pipes; V3 p, was; Quat q, before;
        final V3[][] thread = new V3[2][THREAD]; final float[] pull = new float[THREAD];
        V3[][] line; float[] white; int lines, beat; float mist, mistWas, cone, coneWas; double mach; boolean passed, known; int idle;
        void shift(V3 l, V3 r, float a) { System.arraycopy(thread[0], 0, thread[0], 1, THREAD - 1); System.arraycopy(thread[1], 0, thread[1], 1, THREAD - 1); System.arraycopy(pull, 0, pull, 1, THREAD - 1); thread[0][0] = l; thread[1][0] = r; pull[0] = a; }
        void draw(V3[] now, float a) { if (line == null) { if (a <= 0) return; line = new V3[now.length][LINE]; white = new float[LINE]; } for (V3[] w : line) System.arraycopy(w, 0, w, 1, LINE - 1); System.arraycopy(white, 0, white, 1, LINE - 1); for (int i = 0; i < line.length; i++) line[i][0] = now == null ? line[i][1] : now[i]; white[0] = a; }
        boolean empty() { for (float f : pull) if (f > 0) return false; if (white != null) for (float f : white) if (f > 0) return false; return mist < 0.01f && cone < 0.01f; }
    }
    private static final Map<Integer, Wake> ALL = new HashMap<>();
    private static ClientLevel here;
    /** Microseconds all of it takes in a picture, and how often somebody has gone by faster than his noise. */
    public static double cost; public static int claps;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(JetAir::tick); com.monolith.f35b.client.light.Shine.init(); com.monolith.f35b.block.Searchlight.clientTick = com.monolith.f35b.client.light.HeadRenderer::tick; net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(com.monolith.f35b.block.Searchlight.HEAD, com.monolith.f35b.client.light.HeadRenderer::new); com.monolith.f35b.client.light.Sun.init(); com.monolith.f35b.client.light.Proof.init();
        ShellEntity.smoke = JetAir::smoke;
        WorldRenderEvents.END_MAIN.register(c -> { long t = System.nanoTime(); com.monolith.f35b.client.light.Shine.draw(c); com.monolith.f35b.client.light.Sun.draw(c); draw(c); ShowClient.draw(c); RaceClient.draw(c); MineClient.draw(c); JetFire.draw(c); cost += ((System.nanoTime() - t) / 1000.0 - cost) * 0.05; });
    }

    private static double clamp(double x) { return Math.max(0, Math.min(1, x)); }
    /** How fast it is in its own air, from how fast it goes over the ground of the game: at speed the ground goes by slower than it should. */
    private static double airspeed(double seen) { double lo = 0, hi = 1200; if (seen < 1) return seen; for (int i = 0; i < 22; i++) { double m = (lo + hi) / 2; if (m * FlightModel.worldScale(m) < seen) lo = m; else hi = m; } return (lo + hi) / 2; }

    // ------------------------------------------------------------------ every tick
    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { ALL.clear(); here = null; return; }
        if (here != mc.level) { ALL.clear(); TRAILS.clear(); here = mc.level; }
        if (mc.isPaused()) return; TRAILS.removeIf(s -> !s.tick());
        for (AircraftEntity e : mc.level.getEntitiesOfClass(AircraftEntity.class, mc.player.getBoundingBox().inflate(420))) if (!ALL.containsKey(e.getId()) || ALL.get(e.getId()).of != e) { Wake w = new Wake(); w.of = e; w.id = e.getId(); w.half = e.airframe().span * 0.5; ALL.put(e.getId(), w); }
        for (Iterator<Wake> it = ALL.values().iterator(); it.hasNext(); ) {
            Wake w = it.next(); AircraftEntity e = w.of; boolean gone = e == null || e.isRemoved() || e.level() != mc.level;
            w.mistWas = w.mist; w.coneWas = w.cone; w.beat++;
            if (gone) { w.of = null; w.mist *= 0.6f; w.cone *= 0.5f; w.shift(w.thread[0][0], w.thread[1][0], 0); if (w.beat % STEP == 0 && w.line != null) w.draw(null, 0); if (w.empty()) it.remove(); continue; }
            if (w.tips == null) { MeshRenderer.Air a = MeshRenderer.air(e); if (a != null) { w.tips = a.tips(); w.pipes = a.pipes(); } }
            w.was = w.p; w.before = w.q; w.p = new V3(e.getX(), e.getY(), e.getZ()); w.q = e.st.q; if (w.was == null) { w.was = w.p; w.before = w.q; }
            V3 go = w.p.sub(w.was); double seen = go.len() * 20, v = airspeed(seen); if (e == F35BClient.localJet && e.st.tas > 1) { v = e.st.tas; w.mach = e.st.mach; } else w.mach = v / 335; if (seen > 900) { w.was = w.p; v = 0; w.mach = 0; for (int i = 0; i < THREAD; i++) w.pull[i] = 0; w.known = false; }                     // it was carried somewhere else
            boolean flies = !e.st.onGround && !e.isRemoved() && w.tips != null; float steep = e.vis[AircraftEntity.LEF]; double fast = clamp((v - 48) / 38), hard = clamp((steep - 0.34) / 0.44);
            float thread = flies ? (float) (hard * fast) : 0, mist = flies ? (float) (clamp((steep - 0.62) / 0.33) * clamp((v - 55) / 35)) : 0, cone = flies && w.half < 14 ? (float) Math.exp(-Math.pow((w.mach - 0.985) / 0.036, 2)) : 0; if (cone < 0.06f) cone = 0;
            w.mist += (mist - w.mist) * 0.45f; w.cone += (cone - w.cone) * 0.35f;
            if (w.tips != null) w.shift(at(w.p, w.q, w.tips[0]), at(w.p, w.q, w.tips[1]), thread);
            if (w.pipes != null && w.beat % STEP == 0) { float a = flies && v > 70 && e.vis[AircraftEntity.N1] > 0.3f ? (float) clamp((w.p.y - COLD) / 25) : 0; if (a > 0 || w.line != null) { V3[] n = new V3[w.pipes.length]; for (int i = 0; i < n.length; i++) n[i] = at(w.p, w.q, w.pipes[i]); w.draw(n, a); } }
            clap(mc, w, go);
        }
    }
    /** Its noise comes all at once, when the edge of the wedge it drags behind it goes over the one who listens. */
    private static void clap(Minecraft mc, Wake w, V3 go) {
        double g = go.len(); if (w.mach < 1.02 || g < 2 || w.of == F35BClient.localJet || w.of.hasPassenger(mc.player)) { w.known = false; return; }
        V3 d = new V3(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ()).sub(w.p), u = go.mul(1 / g); double behind = -d.dot(u), off = d.add(u.mul(behind)).len(), m = Math.min(w.mach, 2.2); boolean in = behind > 0 && off < behind / Math.sqrt(m * m - 1);
        if (w.known && in && !w.passed) { double far = d.len(); if (far < 380) { claps++; double run = off / Math.sqrt(1 - 1 / (m * m)); V3 side = off < 0.5 ? new V3(0, 1, 0) : d.add(u.mul(behind)).mul(1 / off), from = new V3(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ()).sub(u.mul(run / m)).sub(side.mul(run * Math.sqrt(1 - 1 / (m * m)))); com.monolith.f35b.client.sound.Ear.boom(from.x, from.y, from.z, Math.max(0.25, 1.15 - far / 400)); BlastClient.shake = Math.max(BlastClient.shake, (float) Math.max(0, 2.2 - far / 70)); } }
        w.passed = in; w.known = true;
    }
    static V3 at(V3 p, Quat q, Vector3f m) { return p.add(q.rot(new V3(m.x, m.y, m.z))); }

    // ------------------------------------------------------------------ every picture
    static VertexConsumer buf; static PoseStack.Pose pose; static Vec3 eye;
    static Vector3f from(V3 p) { return new Vector3f((float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z)); }
    /** With a shader pack: half of the thinness goes into the colour, for what is thinner than a tenth a pack does not draw at all; where light is only added it comes to the same. */
    static boolean lit; static float tone = 1;
    private static void mote(Vector3f p, float u, float v, float a) { a = Math.max(0, Math.min(1, a)); float t = lit ? (float) Math.sqrt(a) : a, k = lit ? tone * t : tone; buf.addVertex(pose, p.x, p.y, p.z).setUv(u, v).setColor(k, k, k, t).setLight(JetFire.SKY); }
    /** One edge of a band, or a place on the skin of a cone. */
    private static void rim(Vector3f p, float v, float a) { a = Math.max(0, Math.min(1, a)); if (!lit) { mote(p, 0.5f, v, a); return; } buf.addVertex(pose, p.x, p.y, p.z).setUv((0.5f + 63 * (float) Math.sqrt(a)) / 64, v).setColor(tone, tone, tone, 1f).setLight(JetFire.SKY); }
    /** What is right before the eye is not a wall: it thins out there. */
    static float near(Vector3f p) { float d = Math.max(0, Math.min(1, (p.length() - 2.5f) / 11)); return 0.12f + 0.88f * d * d * (3 - 2 * d); }

    /** A band that always shows its flat side; its places from the newest to the oldest. */
    private static void band(Vector3f[] q, float[] a, int n, float w0, float w1, float strong) {
        Vector3f[] side = new Vector3f[n]; for (int i = 0; i < n; i++) { Vector3f d = new Vector3f(q[Math.max(0, i - 1)]).sub(q[Math.min(n - 1, i + 1)]); if (d.lengthSquared() < 1e-8f) d.set(0, 1, 0); side[i] = d.cross(new Vector3f(q[i]).negate()); if (side[i].lengthSquared() < 1e-10f) side[i].set(0, 1, 0); side[i].normalize(); }
        for (int i = 0; i < n - 1; i++) {
            float t0 = i / (n - 1f), t1 = (i + 1) / (n - 1f), a0 = a[i] * strong * (1 - t0) * (1 - 0.4f * t0) * near(q[i]), a1 = a[i + 1] * strong * (1 - t1) * (1 - 0.4f * t1) * near(q[i + 1]); if (a0 + a1 < 0.012f) continue;
            float h0 = Math.max(w0 + (w1 - w0) * t0, q[i].length() * 0.0009f), h1 = Math.max(w0 + (w1 - w0) * t1, q[i + 1].length() * 0.0009f);
            rim(new Vector3f(side[i]).mul(-h0).add(q[i]), 0, a0); rim(new Vector3f(side[i]).mul(h0).add(q[i]), 1, a0); rim(new Vector3f(side[i + 1]).mul(h1).add(q[i + 1]), 1, a1); rim(new Vector3f(side[i + 1]).mul(-h1).add(q[i + 1]), 0, a1);
        }
    }
    /** One place between every two, on the bend and not on the string. */
    private static int bend(Vector3f[] p, float[] a, int n, Vector3f[] q, float[] b) {
        for (int i = 0; i < n; i++) { q[2 * i] = p[i]; b[2 * i] = a[i]; }
        for (int i = 0; i < n - 1; i++) { Vector3f k = p[Math.max(0, i - 1)], l = p[i], m = p[i + 1], o = p[Math.min(n - 1, i + 2)]; q[2 * i + 1] = new Vector3f(l).add(m).mul(0.5625f).sub(new Vector3f(k).add(o).mul(0.0625f)); b[2 * i + 1] = (a[i] + a[i + 1]) / 2; } return 2 * n - 1;
    }
    private static void blob(Vector3f p, float r, float a) {
        float far = p.length(); a *= Math.max(0, Math.min(1, (far - r * 0.5f) / (r * 2 + 1))); if (far < 0.01f || a < 0.008f) return; Vector3f to = new Vector3f(p).div(-far), u = Math.abs(to.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), x = new Vector3f(u).cross(to).normalize().mul(r), y = new Vector3f(to).cross(x).normalize().mul(r);
        mote(new Vector3f(p).sub(x).sub(y), 0, 0, a); mote(new Vector3f(p).add(x).sub(y), 1, 0, a); mote(new Vector3f(p).add(x).add(y), 1, 1, a); mote(new Vector3f(p).sub(x).add(y), 0, 1, a);
    }
    /** A shine that turns to the eye. */
    static void spark(Vector3f p, float r, float cr, float cg, float cb, float a) {
        float far = p.length(), s = (float) Math.sqrt(Math.max(0, Math.min(1, a * JetFire.reach(far)))); if (far < 0.5f || s < 0.1f) return; r += far * 0.004f; Vector3f to = new Vector3f(p).div(-far), u = Math.abs(to.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), x = new Vector3f(u).cross(to).normalize().mul(r), y = new Vector3f(to).cross(x).normalize().mul(r);
        for (int i = 0; i < 4; i++) { int h = i == 1 || i == 2 ? 1 : -1, v = i > 1 ? 1 : -1; buf.addVertex(pose, p.x + x.x * h + y.x * v, p.y + x.y * h + y.y * v, p.z + x.z * h + y.z * v).setUv(h > 0 ? 1 : 0, v > 0 ? 1 : 0).setColor(cr * s, cg * s, cb * s, s).setLight(JetFire.FULL); }
    }
    static double any(int i, int k) { double x = Math.sin(i * 127.1 + k * 311.7) * 43758.5453; return x - Math.floor(x); }

    private static void draw(WorldRenderContext c) {
        if (ALL.isEmpty() && TRAILS.isEmpty() || c.consumers() == null) return; Minecraft mc = Minecraft.getInstance(); eye = mc.gameRenderer.getMainCamera().position(); float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true); double t = Util.getMillis() % 1000000 / 1000.0; pose = c.matrices() == null ? new PoseStack().last() : c.matrices().last(); lit = Packs.inUse(); tone = 1; boolean few = mc.options.particles().get().name().equals("MINIMAL");
        for (Wake w : ALL.values()) {
            V3 p = w.p; Quat q = w.q; if (w.of != null) { p = new V3(net.minecraft.util.Mth.lerp(pt, w.of.xOld, w.of.getX()), net.minecraft.util.Mth.lerp(pt, w.of.yOld, w.of.getY()), net.minecraft.util.Mth.lerp(pt, w.of.zOld, w.of.getZ())); var o = w.of.renderQuat(pt); q = new Quat(o.x, o.y, o.z, o.w); } if (p == null) continue;
            double far = Math.sqrt(p.sub(new V3(eye.x, eye.y, eye.z)).len()); far *= far; boolean wet = false; for (int i = 0; i < THREAD && !wet; i++) wet = w.pull[i] > 0.02f;
            boolean own = w.of != null && w.of.hasPassenger(mc.player) && mc.options.getCameraType().isFirstPerson() && !com.monolith.f35b.client.os.Shots.lens;
            if (wet && w.tips != null) { buf = c.consumers().getBuffer(JetFire.ribbon()); for (int k = 0; k < 2; k++) { int n = 0; Vector3f[] s = new Vector3f[THREAD + 1]; float[] a = new float[THREAD + 1]; if (w.of != null) { s[0] = from(at(p, q, w.tips[k])); a[0] = w.pull[0]; n = 1; } for (int i = 0; i < THREAD && w.thread[k][i] != null; i++) { s[n] = from(w.thread[k][i]); a[n++] = w.pull[i]; } if (w.of != null && n > 2) { s[1] = new Vector3f(s[0]).lerp(s[2], 0.5f); } if (n < 3) continue; if (far < 110 && !few) { Vector3f[] g = new Vector3f[2 * n]; float[] b = new float[2 * n]; n = bend(s, a, n, g, b); s = g; a = b; } band(s, a, n, 0.05f, 0.32f, lit ? 0.62f : 0.74f); } }
            if (w.line != null) for (int pass = 0; pass < (lit ? 1 : 2); pass++) { buf = c.consumers().getBuffer(pass == 0 ? JetFire.ribbon() : JetFire.shape()); for (V3[] l : w.line) { int n = 0; Vector3f[] s = new Vector3f[LINE]; float[] a = new float[LINE]; for (int i = 0; i < LINE && l[i] != null; i++) { s[n] = from(l[i]); a[n++] = w.white[i] * Math.min(1, i / 3f) * (0.78f + 0.22f * (float) any((int) Math.floor(l[i].x * 4), (int) Math.floor(l[i].z * 4))) * (pass == 0 ? 1 : 0.6f); } if (n > 2) band(s, a, n, 0.26f, 2.9f, lit ? 0.62f : 0.76f); } }
            float mist = w.mistWas + (w.mist - w.mistWas) * pt;
            if (mist > 0.04f && far < 260) { buf = c.consumers().getBuffer(JetFire.puff()); int n = few ? 8 : 20; double h = w.half; for (int i = 0; i < n; i++) { double way = t * (3.4 + 1.6 * any(i, 1)) + any(i, 2); int turn = (int) Math.floor(way); double f = way - turn; int j = i * 31 + turn; double side = i % 2 == 0 ? -1 : 1; V3 m = p.add(q.rot(new V3(side * h * (0.12 + 0.50 * any(j, 3)), 0.25 + 0.75 * any(j, 4), -1.0 + 5.4 * f))); blob(from(m), (float) ((0.6 + 0.9 * any(j, 5)) * (0.7 + 0.7 * f) * Math.min(1.6, h / 6.5)), (float) (mist * (lit ? 1 : 1.5) * (0.20 + 0.16 * any(j, 6)) * Math.sin(Math.PI * f) * (own ? 0.35 : 1))); } }
            float cone = w.coneWas + (w.cone - w.coneWas) * pt; if (cone > 0.05f && far < 320 && !own) { buf = c.consumers().getBuffer(JetFire.ribbon()); cone(p, q, cone, (float) (w.half / 7.0), t, lit); }
        }
        if (!TRAILS.isEmpty()) { buf = c.consumers().getBuffer(JetFire.ribbon()); for (Trail s : TRAILS) s.draw(pt); tone = 1; buf = c.consumers().getBuffer(JetFire.shine()); for (Trail s : TRAILS) s.burn(pt, t); }
    }
    private static final float[] CZ = {3.4f, 1.6f, -0.4f, -2.6f, -4.6f, -5.4f}, CR = {1.1f, 2.6f, 4.2f, 5.7f, 6.7f, 7.0f}, CA = {0, 0.30f, 0.42f, 0.50f, 0.42f, 0};
    /** A thin skin of cloud, seen best where one looks along it, and torn off sharply behind. */
    private static void cone(V3 p, Quat q, float much, float size, double t, boolean fine) {
        int F = fine ? 4 : 2, S = fine ? 48 : 28, n = (CZ.length - 1) * F + 1; Vector3f[][] v = new Vector3f[n][S + 1]; float[][] w = new float[n][S + 1];
        for (int i = 0; i < n; i++) for (int k = 0; k <= S; k++) {
            int o = Math.min(i / F, CZ.length - 2); double f = i / (double) F - o, z = CZ[o] + (CZ[o + 1] - CZ[o]) * f, r = CR[o] + (CR[o + 1] - CR[o]) * f, a = CA[o] + (CA[o + 1] - CA[o]) * f, g = k * 2 * Math.PI / S, j = 1 + 0.035 * Math.sin(g * 5 + t * 60 + i * 0.2) + 0.03 * Math.sin(g * 9 - t * 83);
            V3 m = p.add(q.rot(new V3(Math.cos(g) * r * j * size, Math.sin(g) * r * 0.82 * j * size, -z * size))), nn = q.rot(new V3(Math.cos(g), Math.sin(g), -0.65)).norm(); Vector3f e = from(m), look = new Vector3f(e).negate().normalize();
            float face = Math.abs((float) (nn.x * look.x + nn.y * look.y + nn.z * look.z)); v[i][k] = e; w[i][k] = (float) (a * much * (0.20f + 1.1f * (1 - face) * (1 - face)) * (0.85 + 0.15 * Math.sin(g * 11 + t * 40)));
        }
        for (int i = 0; i < n - 1; i++) for (int k = 0; k < S; k++) { if (w[i][k] + w[i][k + 1] + w[i + 1][k + 1] + w[i + 1][k] < 0.016f) continue; rim(v[i][k], 0.5f, w[i][k]); rim(v[i][k + 1], 0.5f, w[i][k + 1]); rim(v[i + 1][k + 1], 0.5f, w[i + 1][k + 1]); rim(v[i + 1][k], 0.5f, w[i + 1][k]); }
    }
    /** Where the thing is that draws it, between two ticks; nothing when it is gone. */
    public interface Head { V3 at(float pt); }
    /** The smoke one burning thing draws behind it: a thread that grows wide and thins out. */
    public static final class Trail {
        private final V3[] p; private final float[] a; private final float thin, wide, strong, shade; private final Head head; private boolean fresh, fire; private int idle;
        private Trail(int places, float thin, float wide, float strong, float shade, Head head) { p = new V3[places]; a = new float[places]; this.thin = thin; this.wide = wide; this.strong = strong; this.shade = shade; this.head = head; }
        /** Once a tick: where it was when the tick began. */
        public void put(double x, double y, double z, float much) { fresh = true; shift(new V3(x, y, z), much); }
        private void shift(V3 n, float much) { System.arraycopy(p, 0, p, 1, p.length - 1); System.arraycopy(a, 0, a, 1, a.length - 1); p[0] = n; a[0] = much; }
        /** Is there still something of it in the air? */
        private boolean tick() { if (!fresh && p[0] != null) shift(p[0], 0); if (!fresh && idle++ > 6) { boolean any = false; for (float f : a) any |= f > 0; if (!any) return false; } fresh = false; return true; }
        private void draw(float pt) {
            int n = 0; Vector3f[] v = new Vector3f[p.length + 1]; float[] b = new float[v.length]; V3 h = head.at(pt); if (h != null && p[0] != null) { v[0] = from(h); b[0] = a[0]; n = 1; }
            for (int i = 0; i < p.length && p[i] != null; i++) { v[n] = from(p[i]).add(0, 0.011f * i, 0); b[n++] = a[i] * (0.80f + 0.20f * (float) any((int) Math.floor(p[i].x * 9), (int) Math.floor(p[i].z * 9))); }
            if (n < 3 || v[0].length() > 480) return; if (v[0].length() < 140) { Vector3f[] g = new Vector3f[2 * n]; float[] c = new float[2 * n]; n = bend(v, b, n, g, c); v = g; b = c; } tone = shade; band(v, b, n, thin, wide, lit ? strong * 0.6f : strong);
        }
        /** The motor at the end of a missile. */
        private void burn(float pt, double t) { V3 h = fire ? head.at(pt) : null; if (h == null) return; Vector3f q = from(h); if (q.length() > 480) return; float k = 0.9f + 0.1f * (float) Math.sin(t * 90 + thin * 700), s = (0.8f + thin) * k; spark(q, 2.3f * s, 1, 0.50f, 0.20f, 0.42f * (1 - 0.45f * JetFire.day())); spark(q, 0.75f * s, 1, 0.86f, 0.62f, 0.95f); }
    }
    private static final java.util.List<Trail> TRAILS = new java.util.ArrayList<>();
    public static Trail trail(int places, float thin, float wide, float strong, float shade, Head head) { Trail t = new Trail(places, thin, wide, strong, shade, head); if (TRAILS.size() > 95) TRAILS.remove(0); TRAILS.add(t); return t; }
    private static final Map<ShellEntity, Trail> SMOKE = new java.util.WeakHashMap<>();
    /** What flies on a motor of its own draws a thread too, thick while the motor burns. */
    private static boolean smoke(ShellEntity e) {
        int k = e.kind(); Trail t = SMOKE.get(e); var it = new java.lang.ref.WeakReference<>(e);
        if (t == null) SMOKE.put(e, t = trail(60, k == ShellEntity.SAM4 ? 0.60f : 0.34f, k == ShellEntity.SAM4 ? 3.6f : 2.3f, 0.92f, 0.84f, pt -> { ShellEntity m = it.get(); return m == null || m.isRemoved() ? null : new V3(net.minecraft.util.Mth.lerp(pt, m.xo, m.getX()), net.minecraft.util.Mth.lerp(pt, m.yo, m.getY()), net.minecraft.util.Mth.lerp(pt, m.zo, m.getZ())); }));
        t.fire = e.burns(); t.put(e.getX(), e.getY(), e.getZ(), t.fire ? 1 : 0.16f); return true;
    }

    /** For the trials: how many machines leave something in the air, and how much. */
    public static String told(int id) { Wake w = ALL.get(id); return w == null ? "nothing is known of it" : String.format(java.util.Locale.ROOT, "pull %.2f mist %.2f cone %.2f mach %.2f line %s tips %s", w.pull[0], w.mist, w.cone, w.mach, w.white == null ? "none" : String.format(java.util.Locale.ROOT, "%.2f", w.white[0]), w.tips == null ? "?" : w.tips[1]); }
    private JetAir() { }
}
