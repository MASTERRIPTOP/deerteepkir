package com.monolith.f35b.test;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.client.mesh.RigRenderer;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Interaction;
import org.joml.Quaternionf;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the New Year's film draws by hand, drawn in the game: one creature without a shape that stands where the eye is and carries all of it, so that it is lit and throws
 * its shadow as everything else that lives there.
 */
final class SkyInk extends EntityRenderer<Interaction, SkyInk.State> {
    static final class State extends EntityRenderState { Ink ink; List<SkyScript.Act> things = List.of(); int light; }
    /** What is to be seen at this moment. */
    static volatile Ink ink; static volatile List<SkyScript.Act> things = List.of();
    private static List<double[]> faces(ObjMesh.Part p) { List<double[]> l = new ArrayList<>(); for (int q = 0; q < p.quads; q++) { double[] f = new double[23]; for (int i = 0; i < 4; i++) { int v = q * 4 + i; for (int j = 0; j < 3; j++) { f[i * 5 + j] = p.pos[v * 3 + j]; f[20 + j] += p.nrm[v * 3 + j] / 4; } f[i * 5 + 3] = p.uv[v * 2]; f[i * 5 + 4] = p.uv[v * 2 + 1]; } l.add(f); } return l; }
    static void init() { Wear.ready = n -> { Map<String, List<double[]>> g = new LinkedHashMap<>(); ObjMesh m = ObjMesh.load(MonolithF35B.id("meshes/" + n + ".obj"), MonolithF35B.id("meshes/" + n + "_parts.json")); for (ObjMesh.Part p : m.parts.values()) { g.put(p.name, faces(p)); if (p.afar != null) g.put(p.name + "~", faces(p.afar)); } Sky.say(g.isEmpty() ? "WRONG: nothing to wear: " + n : "to wear: " + n + ", " + m.totalQuads + " faces"); return g; }; net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(EntityType.INTERACTION, SkyInk::new); }

    SkyInk(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRender(Interaction e, Frustum f, double x, double y, double z) { return ink != null; }
    @Override public void extractRenderState(Interaction e, State s, float pt) { super.extractRenderState(e, s, pt); s.ink = ink; s.things = things; }

    // ------------------------------------------------------------------ the pictures on it
    private static final Map<String, Identifier> TEX = new LinkedHashMap<>();
    static Identifier texture(String n) {
        return TEX.computeIfAbsent(n, k -> k.equals(Ink.PLAIN) ? test("white") : k.startsWith("film/") ? test(k.substring(5)) : k.startsWith("suit_") ? MonolithF35B.id("textures/entity/" + k + ".png") : k.startsWith("arms/") ? com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + k + "_mesh.png")) : MonolithF35B.id("textures/entity/npc/" + k + ".png"));
    }
    private static Identifier test(String n) { return Identifier.fromNamespaceAndPath("monolith_f35b_test", "textures/film/" + n + ".png"); }
    /** His friend in his own clothes: laid beside the game by the build machine and kept nowhere. What shines in his face shines here too. */
    static void mate() {
        Path f = Minecraft.getInstance().gameDirectory.toPath().resolve("mate.png"); if (!Files.exists(f)) { Sky.say("no skin for the friend: the drawn one stands in"); return; }
        try (var in = Files.newInputStream(f)) {
            NativeImage im = NativeImage.read(in), eyes = new NativeImage(64, 64, true); int lit = 0;
            for (int l = 0; l < 64; l += 32) for (int x = 0; x < 32; x++) for (int y = 0; y < 16; y++) { int c = im.getPixel(x + l, y), a = c >>> 24, r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; boolean on = a > 200 && Math.max(g, b) > 150 && b > r + 30 && y >= 8 && x < 32 && (l == 32 || x >= 8 && x < 16); eyes.setPixel(x + l, y, on ? c : 0); if (on) lit++; }
            var t = Minecraft.getInstance().getTextureManager(); t.register(test("mate"), new DynamicTexture(() -> "film mate", im)); t.register(test("mate_eyes"), new DynamicTexture(() -> "film mate eyes", eyes));
            FeastShots.own = true; Sky.say("the friend wears his own skin, " + lit + " of it shines");
        } catch (Exception e) { Sky.say("WRONG: the friend's skin: " + e); }
    }

    // ------------------------------------------------------------------ the drawing
    static final int FULL = 0xF000F0;
    /** How light it is where every sheet lies; asked for once, when the moment is put up. */
    static void light(Ink i) { var l = Minecraft.getInstance().level; Map<BlockPos, Integer> known = new java.util.HashMap<>(); for (Ink.Sheet s : i.sheets) s.light = s.glow ? FULL : known.computeIfAbsent(BlockPos.containing(s.at.x, s.at.y, s.at.z), p -> LevelRenderer.getLightColor(l, p)); }
    private static void lay(Ink.Sheet s, PoseStack.Pose po, VertexConsumer b, V3 o, double k, int light) {
        double[] q = s.q; for (int i = 0; i < s.n; i += 9) { int c = (int) q[i + 8]; b.addVertex(po, (float) ((q[i] - o.x) * k), (float) ((q[i + 1] - o.y) * k), (float) ((q[i + 2] - o.z) * k)).setColor((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1f).setUv((float) q[i + 3], (float) q[i + 4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, (float) q[i + 5], (float) q[i + 6], (float) q[i + 7]); }
    }
    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        V3 o = new V3(s.x, s.y, s.z);
        if (s.ink != null) {
            Map<String, List<Ink.Sheet>> by = new LinkedHashMap<>(); for (Ink.Sheet h : s.ink.sheets) if (h.n > 0) by.computeIfAbsent((h.glow ? "*" : "") + h.tex, k -> new ArrayList<>()).add(h);
            for (var e : by.entrySet()) {
                boolean glow = e.getKey().startsWith("*"); Identifier tex = texture(glow ? e.getKey().substring(1) : e.getKey()); List<Ink.Sheet> l = e.getValue();
                out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(tex), (po, b) -> { for (Ink.Sheet h : l) lay(h, po, b, o, 1, h.light); });
                if (glow) out.order(1).submitCustomGeometry(ps, RenderTypes.eyes(tex), (po, b) -> { for (Ink.Sheet h : l) lay(h, po, b, o, 0.999, FULL); });                  // a hair nearer, so that the two do not fight for the same place
            }
        }
        for (SkyScript.Act a : s.things) {
            String n = a.id.substring(5); ObjMesh m = RigRenderer.mesh(n); if (m.parts.isEmpty()) continue; RenderType rt = RenderTypes.entityCutoutNoCull(RigRenderer.texture(n)); int light = LevelRenderer.getLightColor(Minecraft.getInstance().level, BlockPos.containing(a.p.x, a.p.y + 1, a.p.z));
            ps.pushPose(); ps.translate(a.p.x - o.x, a.p.y - o.y, a.p.z - o.z); ps.mulPose(new Quaternionf((float) a.q.x, (float) a.q.y, (float) a.q.z, (float) a.q.w)); float k = (float) a.size; ps.scale(k, k, k);
            for (ObjMesh.Part p : m.parts.values()) if (!p.name.startsWith("sat_") && !p.name.endsWith("~")) out.submitCustomGeometry(ps, rt, (po, b) -> p.emit(po, b, light, 1f, 1f, 1f, 1f)); ps.popPose();
        }
    }
}
