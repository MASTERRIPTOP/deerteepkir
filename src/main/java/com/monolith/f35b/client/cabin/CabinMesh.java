package com.monolith.f35b.client.cabin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.Aside;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Cabin made by tools/gen_cabins.py: quads with the shade baked in, seats, screens, needles, and how the controls move. */
public final class CabinMesh {
    /** The place on a control that a hand holds. */
    public record Hand(String part, Vector3f at) { }
    /** Eyes of the one who sits here in model space, where he faces (radians to the left), his size and head-gear. */
    public record Seat(Vector3f eye, float yaw, float scale, String helmet, Hand right, Hand left) { }
    /** A flat thing on the panel: middle and half sides, to the right and up. */
    public record Plate(String kind, Vector3f c, Vector3f u, Vector3f v, int color) { }

    public static final class Part {
        public final String name;
        public final Vector3f pivot = new Vector3f(), axis = new Vector3f(1, 0, 0);
        final float[] d;
        Part(String name, float[] d) { this.name = name; this.d = d; }

        private float[] face;
        /** Which way every quad looks: square to its diagonals, on the side its corners' normals are. */
        private float[] faces() {
            if (face != null) return face;
            float[] f = new float[d.length / 12];
            for (int i = 0, q = 0; i + 35 < d.length; i += 36, q += 3) {
                float ax = d[i + 18] - d[i], ay = d[i + 19] - d[i + 1], az = d[i + 20] - d[i + 2], bx = d[i + 27] - d[i + 9], by = d[i + 28] - d[i + 10], bz = d[i + 29] - d[i + 11];
                float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx, n = 0;
                for (int k = 0; k < 36; k += 9) n += x * d[i + k + 5] + y * d[i + k + 6] + z * d[i + k + 7];
                float s = n < 0 ? -1 : 1;
                f[q] = x * s; f[q + 1] = y * s; f[q + 2] = z * s;
            }
            return face = f;
        }
        private float[] ball;
        /** The middle of every quad and how far its corners reach from there. */
        private float[] balls() {
            if (ball != null) return ball;
            float[] b = new float[d.length / 9];
            for (int i = 0, q = 0; i + 35 < d.length; i += 36, q += 4) {
                for (int j = 0; j < 3; j++) b[q + j] = (d[i + j] + d[i + 9 + j] + d[i + 18 + j] + d[i + 27 + j]) / 4;
                float r = 0;
                for (int k = 0; k < 36; k += 9) { float x = d[i + k] - b[q], y = d[i + k + 1] - b[q + 1], z = d[i + k + 2] - b[q + 2]; r = Math.max(r, x * x + y * y + z * z); }
                b[q + 3] = (float) Math.sqrt(r);
            }
            return ball = b;
        }
        public boolean empty() { return d.length == 0; }
        public void emit(PoseStack.Pose pose, VertexConsumer buf, int light, float a) { emit(pose, buf, light, a, 1, null); }
        /** The first so many of a row of like things ("rounds*22"): as many as are left. */
        public void emit(PoseStack.Pose pose, VertexConsumer buf, int light, float a, float share, Gaze g) {
            int star = name.indexOf('*'), all = star < 0 ? 1 : Integer.parseInt(name.substring(star + 1)), end = star < 0 ? d.length : d.length / 36 / all * 36 * Math.clamp((int) Math.ceil(share * all - 1e-4), 0, all);          // whole faces only: half of one would shift all that is written after it
            float[] f = g == null ? null : faces();
            if (g == null) g = Gaze.of(pose);                                          // a cockpit, or a part that moves: only what lies beside the picture is left out
            float[] b = g == null || !g.narrow() ? null : balls(); Vector3f eye = g == null ? null : g.eye;
            for (int i = 0; i < end; i += 9) {
                if (i % 36 == 0) {
                    int q = i / 12;
                    if (f != null && f[q] * (eye.x - d[i]) + f[q + 1] * (eye.y - d[i + 1]) + f[q + 2] * (eye.z - d[i + 2]) < 0) { i += 27; continue; }       // its back is turned to him
                    if (b != null && g.misses(b, i / 9)) { i += 27; continue; }       // it lies beside or behind him
                }
                float s = d[i + 8];
                buf.addVertex(pose, d[i], d[i + 1], d[i + 2]).setColor(s, s, s, a).setUv(d[i + 3], d[i + 4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, d[i + 5], d[i + 6], d[i + 7]);
            }
        }
    }

    /** Somebody sits in the middle of it: where his eyes are in the frame of the mesh, which way he looks and how wide his picture is from the middle to the corner. */
    public record Gaze(Vector3f eye, Vector3f look, float cos, float sin) {
        boolean narrow() { return cos > 0.08f && !com.monolith.f35b.client.mesh.Gaze.whole; }
        /** For what stands in the world as large as it is, seen by whoever has the picture just now; null: write all of it. */
        static Gaze of(PoseStack.Pose pose) {
            var c = com.monolith.f35b.client.mesh.ObjMesh.cone;
            if (c == null || com.monolith.f35b.client.mesh.Packs.inUse()) return null;
            var m = pose.pose(); float s = m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02();
            if (s < 0.97f || s > 1.03f) return null;
            return new Gaze(new Vector3f(-(m.m00() * m.m30() + m.m01() * m.m31() + m.m02() * m.m32()) / s, -(m.m10() * m.m30() + m.m11() * m.m31() + m.m12() * m.m32()) / s, -(m.m20() * m.m30() + m.m21() * m.m31() + m.m22() * m.m32()) / s),
                    com.monolith.f35b.client.mesh.Gaze.into(c, m.m00(), m.m01(), m.m02(), m.m10(), m.m11(), m.m12(), m.m20(), m.m21(), m.m22(), s), c.cos(), c.sin());
        }
        /** Does this ball lie wholly outside the cone of his picture? */
        boolean misses(float[] b, int q) {
            float x = b[q] - eye.x, y = b[q + 1] - eye.y, z = b[q + 2] - eye.z, along = x * look.x + y * look.y + z * look.z, t = along * sin + b[q + 3];
            return t < 0 || (x * x + y * y + z * z - along * along) * cos * cos > t * t;
        }
    }

    public final Map<String, Part> parts = new LinkedHashMap<>();
    public final List<Seat> crew = new ArrayList<>();
    /** How many of the seats are for the crew; behind them those of the men in the hold. */
    public int hold;
    public final List<Plate> screens = new ArrayList<>(), dials = new ArrayList<>(), lamps = new ArrayList<>();
    private static final CabinMesh NONE = new CabinMesh();

    /** The box all of it lies in: the least and the greatest x, y, z. */
    public float[] span() {
        float[] b = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f};
        for (Part p : parts.values()) for (int i = 0; i < p.d.length; i += 9) for (int j = 0; j < 3; j++) { b[j] = Math.min(b[j], p.d[i + j]); b[j + 3] = Math.max(b[j + 3], p.d[i + j]); }
        return b;
    }
    /** The cabin of a vehicle, or null if it has none. */
    public static CabinMesh of(String key) {
        if (EMPTY.contains(key)) return null;
        Kept k = KEPT.get(key);
        if (k == null) {
            var id = MonolithF35B.id("cabins/" + key + ".bin");
            if (com.monolith.f35b.guard.Guard.shut(id)) return null;                                              // a locked one is asked for again
            if (!com.monolith.f35b.guard.Guard.has(id)) { EMPTY.add(key); return null; }
            KEPT.put(key, k = new Kept(Aside.atOnce ? java.util.concurrent.CompletableFuture.completedFuture(Aside.here(() -> load(key))) : Aside.read(() -> load(key))));
        }
        k.used = Aside.clock;
        if (k.here == null) {
            if (!k.f.isDone() && !Aside.atOnce) return null;
            try { k.here = k.f.join(); } catch (RuntimeException e) { k.here = NONE; }
            Aside.came();
        }
        return k.here == NONE ? null : k.here;
    }
    /** One that is read beside the game and stays as long as somebody looks at it now and then. */
    private static final class Kept { final java.util.concurrent.CompletableFuture<CabinMesh> f; CabinMesh here; int used; Kept(java.util.concurrent.CompletableFuture<CabinMesh> f) { this.f = f; } }
    private static final Map<String, Kept> KEPT = new HashMap<>();
    private static final java.util.Set<String> EMPTY = new java.util.HashSet<>();
    /** The great rooms under the armour: the same. */
    public static CabinMesh soon(String key) { return of(key); }

    /** Is it being read just now? */
    public static boolean coming(String key) { var k = KEPT.get(key); return k != null && !k.f.isDone(); }
    /** So many stay ready; of the others those go that nobody has looked at for so many ticks. */
    public static void thin(int most, int idle) {
        while (KEPT.size() > most) {
            String old = null; for (var e : KEPT.entrySet()) if (e.getValue().f.isDone() && Aside.clock - e.getValue().used > idle && !e.getKey().equals("crew") && (old == null || e.getValue().used < KEPT.get(old).used)) old = e.getKey();
            if (old == null) return;
            KEPT.remove(old);
        }
    }

    private static CabinMesh load(String key) {
        var rm = Minecraft.getInstance().getResourceManager();
        if (!com.monolith.f35b.guard.Guard.has(MonolithF35B.id("cabins/" + key + ".bin"))) return NONE;
        CabinMesh m = new CabinMesh();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(com.monolith.f35b.guard.Guard.read(MonolithF35B.id("cabins/" + key + ".bin")), 1 << 16));
             InputStreamReader js = new InputStreamReader(rm.open(MonolithF35B.id("cabins/" + key + ".json")), StandardCharsets.UTF_8)) {
            int count = in.readUnsignedShort();
            float unit = (count >> 8 & 1) != 0 ? 1000f : 4000f;                  // the long ones (An-225) are measured in millimetres
            boolean columns = (count >> 8 & 2) != 0;                             // packed: see pack_cabin
            count &= 255;
            float ox = in.readFloat(), oy = in.readFloat(), oz = in.readFloat();
            for (; count > 0; count--) {                                       // see write_cabin in tools/preview_cabin.py
                byte[] name = new byte[in.readUnsignedShort()];
                in.readFully(name);
                int vertices = in.readInt() * 4;
                byte[] raw = new byte[vertices * 14];
                in.readFully(raw);
                if (columns) raw = rows(raw, vertices / 4);
                java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(raw);
                float[] d = new float[vertices * 9];
                for (int i = 0; i < d.length; i += 9) {
                    d[i] = ox + b.getShort() / unit; d[i + 1] = oy + b.getShort() / unit; d[i + 2] = oz + b.getShort() / unit;
                    d[i + 3] = (b.getShort() & 0xFFFF) / 65535f; d[i + 4] = (b.getShort() & 0xFFFF) / 65535f;
                    d[i + 5] = b.get() / 127f; d[i + 6] = b.get() / 127f; d[i + 7] = b.get() / 127f; d[i + 8] = (b.get() & 0xFF) / 255f;
                }
                Part p = new Part(new String(name, StandardCharsets.UTF_8), d);
                m.parts.put(p.name, p);
            }
            JsonObject j = JsonParser.parseReader(js).getAsJsonObject();
            for (var e : j.getAsJsonObject("parts").entrySet()) {
                Part p = m.parts.get(e.getKey());
                if (p == null) m.parts.put(e.getKey(), p = new Part(e.getKey(), new float[0]));       // hinge of a thing the hull has
                p.pivot.set(vec(e.getValue().getAsJsonObject().get("pivot"))); p.axis.set(vec(e.getValue().getAsJsonObject().get("axis")));
            }
            m.hold = j.has("hold") ? j.get("hold").getAsInt() : j.getAsJsonArray("crew").size();
            for (JsonElement e : j.getAsJsonArray("crew")) {
                JsonObject o = e.getAsJsonObject();
                m.crew.add(new Seat(vec(o.get("eye")), o.get("yaw").getAsFloat(), o.get("scale").getAsFloat(), o.get("helmet").getAsString(), hand(o.get("r")), hand(o.get("l"))));
            }
            plates(j.getAsJsonArray("screens"), m.screens, "page"); plates(j.getAsJsonArray("gauges"), m.dials, "kind"); plates(j.getAsJsonArray("lamps"), m.lamps, "kind");
        } catch (Exception e) {
            System.out.println("[monolith_f35b] cabin " + key + ": " + e);
            return NONE;
        }
        return m;
    }

    /** Undoes pack_cabin of tools/preview_cabin.py: every value has a row of its own there, the first corner of a quad as the step from the quad before, the others as steps from the first; so they pack three times as small. */
    private static byte[] rows(byte[] c, int quads) {
        byte[] r = new byte[c.length];
        int at = 0;
        for (int f = 0; f < 5; f++) for (int k = 0; k < 4; k++, at += 2 * quads) for (int i = 0, was = 0; i < quads; i++) {
            int to = i * 56 + k * 14 + f * 2, from = k == 0 ? was : (r[i * 56 + f * 2] & 255) << 8 | r[i * 56 + f * 2 + 1] & 255, v = from + ((c[at + i] & 255) << 8 | c[at + quads + i] & 255);
            r[to] = (byte) (v >> 8); r[to + 1] = (byte) v; was = v;
        }
        for (int f = 10; f < 14; f++) for (int k = 0; k < 4; k++, at += quads) for (int i = 0, was = 0; i < quads; i++) {
            int v = (k == 0 ? was : r[i * 56 + f]) + c[at + i];
            r[i * 56 + k * 14 + f] = (byte) v; was = v;
        }
        return r;
    }

    private static void plates(JsonArray a, List<Plate> to, String kind) {
        for (JsonElement e : a) {
            JsonObject o = e.getAsJsonObject();
            int col = 0xFFFFFF;
            if (o.has("col")) { JsonArray c = o.getAsJsonArray("col"); col = c.get(0).getAsInt() << 16 | c.get(1).getAsInt() << 8 | c.get(2).getAsInt(); }
            to.add(new Plate(o.get(kind).getAsString(), vec(o.get("c")), vec(o.get("u")), vec(o.get("v")), col));
        }
    }
    private static Vector3f vec(JsonElement e) { JsonArray a = e.getAsJsonArray(); return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()); }
    private static Hand hand(JsonElement e) { return e == null ? null : new Hand(e.getAsJsonObject().get("part").getAsString(), vec(e.getAsJsonObject().get("at"))); }

    // ------------------------------------------------------------------ movement
    /** A turn about a point, then a shift. */
    public record Motion(Vector3f pivot, Quaternionf q, Vector3f shift) {
        public void apply(PoseStack ps) {
            ps.translate(shift.x + pivot.x, shift.y + pivot.y, shift.z + pivot.z);
            ps.mulPose(q);
            ps.translate(-pivot.x, -pivot.y, -pivot.z);
        }
        public Vector3f apply(Vector3f p) { return q.transform(p.sub(pivot)).add(pivot).add(shift); }
    }
    private static final Vector3f ZERO = new Vector3f();

    /** How a part stands now, outermost movement first; empty for what never moves. hand: a hand lets go of the wheel in time. */
    public List<Motion> motion(String n, Live l, boolean hand) {
        Part p = parts.get(n);
        if (p == null) return List.of();
        String k = n.endsWith("_l") || n.endsWith("_r") ? n.substring(0, n.length() - 2) : n;
        return switch (k) {
            case "stick" -> List.of(new Motion(p.pivot, new Quaternionf().rotationX(0.20f * l.stickY).rotateZ(-0.20f * l.stickX), ZERO));
            case "coll" -> List.of(new Motion(p.pivot, new Quaternionf().rotationX(-0.10f + 0.34f * l.coll), ZERO));
            case "thr" -> List.of(new Motion(p.pivot, new Quaternionf().rotationX(0.36f - 0.72f * l.throttle), ZERO));
            case "pedal" -> List.of(new Motion(p.pivot, new Quaternionf(), new Vector3f(0, 0, (n.endsWith("r") ? -0.045f : 0.045f) * l.yaw)));
            case "swheel" -> List.of(new Motion(p.pivot, new Quaternionf().rotationAxis(hand ? Math.max(-0.55f, Math.min(0.55f, l.steer * 4.2f)) : l.steer * 4.2f, p.axis), ZERO));
            case "yoke" -> List.of(new Motion(p.pivot, new Quaternionf().rotationX(0.16f * l.stickY), ZERO));
            case "yoke_lh", "yoke_rh" -> {
                Part column = parts.get(n.substring(0, n.length() - 1));
                yield List.of(new Motion(column.pivot, new Quaternionf().rotationX(0.16f * l.stickY), ZERO), new Motion(p.pivot, new Quaternionf().rotationZ(-0.85f * l.stickX), ZERO));
            }
            case "tlev" -> List.of(new Motion(p.pivot, new Quaternionf().rotationX(0.34f * Math.clamp((n.endsWith("l") ? -l.stickX : l.stickX) + (l.brake ? 1 : 0), 0, 1) - 0.05f), ZERO));       // the lever on the side he turns to is pulled
            case "gun" -> List.of(new Motion(p.pivot, new Quaternionf().rotationX(l.aimEl), ZERO));
            case "breech" -> List.of(new Motion(p.pivot, new Quaternionf().rotationX(l.aimEl), ZERO), new Motion(ZERO, new Quaternionf(), new Vector3f(0, 0, l.recoil)));
            case "stern" -> List.of(new Motion(p.pivot, new Quaternionf().rotationY((n.endsWith("l") ? -1.85f : 1.85f) * ease(Math.clamp(l.ramp, 0, 1))), ZERO));      // the doors behind the squad
            case "wedge" -> { Vector3f to = parts.get("wedge_to").pivot; float o = l.open(); yield List.of(new Motion(p.pivot, new Quaternionf().rotationX(l.aimEl), ZERO), new Motion(ZERO, new Quaternionf(), new Vector3f(to.x * o, to.y * o, to.z * o + l.recoil))); }
            case "load", "tray", "case" -> {                                       // from where it lies to behind the breech, then in; the empty one falls out
                Vector3f a = parts.get("load_0").pivot, b = parts.get("load_1").pivot, c = parts.get("load_2").pivot, at = new Vector3f(); float t = l.load, laid;
                if (k.equals("case")) { float u = Math.clamp((t - 0.03f) / 0.13f, 0, 1); laid = 1 - u; at.set(c).lerp(b, Math.min(1, u * 1.6f)); at.y -= Math.max(0, u - 0.45f) * Math.max(0, u - 0.45f) * 2.6f; }
                else if (t < 0.50f || k.equals("tray") && t < 0.80f) { laid = ease(Math.clamp((t - 0.18f) / 0.32f, 0, 1)); at.set(a).lerp(b, laid); }
                else if (k.equals("tray")) { laid = 1 - ease(Math.clamp((t - 0.80f) / 0.16f, 0, 1)); at.set(a).lerp(b, laid); }
                else { laid = 1; at.set(b).lerp(c, ease(Math.clamp((t - 0.55f) / 0.20f, 0, 1))); }
                Part g = parts.get("gun");
                yield List.of(new Motion(g == null ? ZERO : g.pivot, new Quaternionf().rotationX(l.aimEl * laid), ZERO), new Motion(ZERO, new Quaternionf(), at));
            }
            case "door" -> List.of(new Motion(p.pivot, new Quaternionf().rotationY(n.endsWith("l") ? -1.15f * l.door : 1.15f * l.doorR), ZERO));
            case "rdoor" -> List.of(new Motion(p.pivot, new Quaternionf().rotationY(n.endsWith("l") ? -1.15f * l.rear : 1.15f * l.rearR), ZERO));       // those of the second row
            default -> List.of();
        };
    }

    private static float ease(float t) { return t * t * (3 - 2 * t); }
    /** Is it to be seen at all now? */
    public static boolean away(String n, Live l) { return switch (n) { case "load" -> l.load < 0.18f || l.load > 0.78f; case "case" -> l.load < 0.03f || l.load > 0.30f; case "tray" -> l.load < 0.16f || l.load > 0.97f; default -> false; }; }

    /** The held point of a control as it stands now, model space. */
    public Vector3f held(Hand h, Live l) {
        if (h == null) return null;
        Vector3f p = new Vector3f(h.at);
        List<Motion> m = motion(h.part, l, true);
        for (int i = m.size() - 1; i >= 0; i--) m.get(i).apply(p);
        return p;
    }
}
