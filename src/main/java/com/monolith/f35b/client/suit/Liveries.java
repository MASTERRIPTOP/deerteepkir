package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.suit.Camo;
import com.monolith.f35b.suit.Livery;
import com.monolith.f35b.suit.Look;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Flags and paint of the vehicles. The renderers call {@link #begin} before they draw one; decals are cut out of the hulls beforehand by tools/gen_decals.py. */
public final class Liveries {
    /** What is on this one: number of the flag or -1, the own picture or null, the camouflage, and whose it is. */
    public record Coat(int flag, Identifier own, String camo, int who) { }
    public interface Has { Coat monolith$coat(); void monolith$coat(Coat c); }

    public static Coat of(Entity e) {
        Livery l = e.getAttached(Livery.TYPE); if (l == null) return null;
        return new Coat(Look.FLAGS.indexOf(l.flag()), l.flag().equals(Look.CUSTOM) ? Chevrons.texture(e.getAttached(Look.BANNER)) : null, Camo.known(l.camo()) ? l.camo() : "", e.getId());
    }
    private static Coat now;
    public static void begin(EntityRenderState s) { begin(((Has) s).monolith$coat()); com.monolith.f35b.client.mesh.GlassClient.begin(s); com.monolith.f35b.client.mesh.WheelClient.begin(s); }
    public static void begin(Coat c) { now = c; com.monolith.f35b.client.mesh.GlassClient.begin(null); com.monolith.f35b.client.mesh.WheelClient.begin(null); }

    /** The flag on this part, if there is a place for one; to be drawn under the same pose. */
    public static void decal(ObjMesh.Part p, PoseStack ps, SubmitNodeCollector out, int light) {
        Coat c = now; ObjMesh.Part d = p == null ? null : p.decal; if (c == null || d == null || c.flag < 0 && c.own == null) return;
        float u0 = 0, v0 = 0, uw = 1, vh = 1;
        if (c.own == null) { u0 = (c.flag % 8 * 12 + 1.02f) / Marks.SW; v0 = (Marks.v(c.flag) + 1.02f) / Marks.SH; uw = 9.96f / Marks.SW; vh = (Marks.ROWS[c.flag] - .04f) / Marks.SH; }
        float a = u0, b = v0, w = uw, h = vh;
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(c.own == null ? Marks.SHEET : c.own), (po, buf) -> {
            float k = ObjMesh.soot(), off = p.from(po) == p ? 0 : 0.06f;                    // the hull is coarser from afar and must not swallow the flag
            for (int i = 0, n = d.quads * 4; i < n; i++) buf.addVertex(po, d.pos[i * 3] + d.nrm[i * 3] * off, d.pos[i * 3 + 1] + d.nrm[i * 3 + 1] * off, d.pos[i * 3 + 2] + d.nrm[i * 3 + 2] * off).setColor(k, k, k, 1f).setUv(a + d.uv[i * 2] * w, b + d.uv[i * 2 + 1] * h).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, d.nrm[i * 3], d.nrm[i * 3 + 1], d.nrm[i * 3 + 2]);
        });
    }

    // ------------------------------------------------------------------ paint
    private static final class Skin { Identifier id; volatile long used; volatile boolean asked, failed; int bytes; }
    private static final Map<String, Skin> SKINS = new HashMap<>();
    /** A phone gets smaller sheets and fewer of them, and one painter. */
    private static final boolean SMALL = Runtime.getRuntime().maxMemory() < 3300L << 20;
    private static final ExecutorService SHOP = Executors.newFixedThreadPool(SMALL ? 1 : 2, r -> { Thread t = new Thread(r, "monolith-paint"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; });
    private static final int LARGEST = SMALL ? 1024 : 2048; private static final long ROOM = (SMALL ? 60L : 330L) << 20;
    private static long taken; private static int count;
    /** What each one wore last, shown until the new paint is dry. */
    private static final Map<String, Skin> WORN = new HashMap<>();

    /** The sheet to draw this vehicle with. The new paint takes a second or so to dry; until then the old one shows. */
    public static Identifier skin(ObjMesh m, Identifier base) {
        Coat c = now; if (c == null || c.camo.isEmpty() || m == null || com.monolith.f35b.guard.Guard.shut(base) || m.parts.isEmpty()) return base;
        Skin s = SKINS.computeIfAbsent(base.getPath() + "|" + c.camo, k -> new Skin()); s.used = System.currentTimeMillis();
        String who = c.who + base.getPath(); if (s.id != null) { if (WORN.get(who) != s) { if (WORN.size() > 400) WORN.clear(); WORN.put(who, s); } return s.id; }
        if (!s.asked && !s.failed) { int most = taken > ROOM * 3 / 4 ? LARGEST / 2 : LARGEST; if (fits(most)) { s.asked = true; String camo = c.camo; SHOP.execute(() -> work(s, m, base, camo, most)); } }      // many at once: finer sheets for the first ones only
        Skin old = WORN.get(who); if (old == null || old.id == null) return base; old.used = s.used; return old.id;
    }
    public static boolean busy() { return SKINS.values().stream().anyMatch(s -> s.asked && s.id == null && !s.failed && System.currentTimeMillis() - s.used < 2500); }
    private static boolean fits(int most) {
        if (taken + most * most * 4L <= ROOM) return true;
        long t = System.currentTimeMillis(); Skin old = null; String key = null;
        for (var e : SKINS.entrySet()) if (e.getValue().id != null && t - e.getValue().used > 5000 && (old == null || e.getValue().used < old.used)) { old = e.getValue(); key = e.getKey(); }
        if (old == null) return false;
        Minecraft.getInstance().getTextureManager().release(old.id); old.id = null; taken -= old.bytes; SKINS.remove(key); return taken + most * most * 4L <= ROOM;
    }
    private static void work(Skin s, ObjMesh m, Identifier base, String camo, int most) {
        if (System.currentTimeMillis() - s.used > 2500) { s.asked = false; return; }                             // somebody has leafed on, or it is out of sight
        try {
            int w, h; int[] px;
            try (var in = com.monolith.f35b.guard.Guard.read(com.monolith.f35b.guard.Guard.source(base)); NativeImage im = com.monolith.f35b.guard.Skins.read(in.readAllBytes())) {
                int k = 1; while (Math.max(im.getWidth(), im.getHeight()) / k > most) k++;
                w = im.getWidth() / k; h = im.getHeight() / k; px = new int[w * h];
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                    if (k == 1) { px[y * w + x] = im.getPixel(x, y); continue; }
                    int a = 0, r = 0, g = 0, b = 0; for (int j = 0; j < k; j++) for (int i = 0; i < k; i++) { int c = im.getPixel(x * k + i, y * k + j); a += c >>> 24; r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; }
                    px[y * w + x] = a / k / k << 24 | r / k / k << 16 | g / k / k << 8 | b / k / k;
                }
            }
            List<float[]> pos = new ArrayList<>(), uv = new ArrayList<>(); List<Float> rims = new ArrayList<>(); for (ObjMesh.Part n : m.parts.values()) for (ObjMesh.Part p = n; p != null; p = p.afar) { pos.add(p.pos); uv.add(p.uv); rims.add(Paint.rim(n.name, p.pos)); }
            float[] rim = new float[rims.size()]; for (int i = 0; i < rim.length; i++) rim[i] = rims.get(i);
            int[] done = Paint.coat(px, w, h, pos.toArray(new float[0][]), uv.toArray(new float[0][]), rim, camo);
            NativeImage out = new NativeImage(w, h, false); for (int i = 0; i < done.length; i++) out.setPixel(i % w, i / w, done[i]);
            Minecraft.getInstance().execute(() -> { Identifier id = MonolithF35B.id("paint/" + count++); Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "monolith paint", out)); s.bytes = w * h * 4; taken += s.bytes; s.id = id; });
        } catch (Exception | OutOfMemoryError e) { s.failed = true; System.err.println("[monolith_f35b] paint " + base + " " + camo + ": " + e); }
    }
    private Liveries() { }
}
