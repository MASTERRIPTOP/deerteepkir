package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.suit.Exo;
import com.monolith.f35b.suit.ExoItem;
import com.monolith.f35b.suit.Gear;
import com.monolith.f35b.suit.Gears;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.suit.Style;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Hangs accessories and the frame of an exoskeleton on whoever wears them, over any armour; and the small things around: trails, the whirr of the motors, the second jump. */
public final class Dress {
    /** What the own soldier tries on in the shop; null: nothing but his own. */
    public static String trying;
    static String worn(Entity e) { return trying != null && e == Minecraft.getInstance().player ? trying : e.getAttached(Style.TYPE); }

    /** How far things stand off the skin, in sixteenths: on the body, on the arms, on the legs. */
    private record Pad(float body, float arm, float leg) {
        static Pad of(HumanoidRenderState s) {
            ItemStack c = s.chestEquipment; Gear g = Gear.of(c); if (g != null) return g.vest() ? new Pad(2.1f, .35f, .3f) : new Pad(2.2f, 1, .7f);
            boolean bare = c.isEmpty() || c.getItem() instanceof ExoItem; return new Pad(bare ? 0 : 1.05f, bare ? 0 : 1, s.legsEquipment.isEmpty() ? 0 : .5f);
        }
    }

    // ================================================================== accessories
    private static final Identifier WHITE = MonolithF35B.id("textures/block/canvas_white.png");
    /** Three bars over the head of whoever speaks. */
    private static void bars(Worn w, HumanoidRenderState s, PoseStack ps, SubmitNodeCollector out) {
        ps.pushPose(); ps.mulPose(new Quaternionf().rotationZ(Mth.PI)); ps.translate(0, -1.5f + (s.isCrouching ? 2.42f : 2.62f), 0); float t = s.ageInTicks, v = Math.min(1, w.voice());
        out.submitCustomGeometry(ps, RenderTypes.eyes(WHITE), (po, b) -> { for (int i = 0; i < 3; i++) { float h = .08f + .24f * v * (.6f + .4f * Mth.sin(t * 1.3f + i * 1.9f)), x = (i - 1) * .11f; box(po, b, x - .036f, 0, -.036f, x + .036f, h, .036f); } }); ps.popPose();
    }
    private static void box(PoseStack.Pose po, VertexConsumer v, float x0, float y0, float z0, float x1, float y1, float z1) {
        float[][][] f = {{{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}}, {{x1, y0, z1}, {x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}}, {{x0, y0, z1}, {x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}}, {{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}}, {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}};
        for (float[][] q : f) for (int i = 0; i < 4; i++) v.addVertex(po, q[i][0], q[i][1], q[i][2]).setColor(.45f, 1f, .70f, 1f).setUv(i == 0 || i == 3 ? .4f : .6f, i < 2 ? .6f : .4f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(po, 0, 1, 0);
    }
    static void draw(Worn w, HumanoidRenderState s, HumanoidModel<?> m, PoseStack ps, SubmitNodeCollector out, int light) {
        Crew.Pose seat = ((Crew.Posed) s).monolith$pose(); boolean eyes = GearRenderer.ownEyes(m, seat), cabin = seat != null && seat.headless();        // his own body seen with his own eyes: on foot, or at the controls
        if (w.voice() > 0 && !s.isInvisible && !eyes && !cabin) bars(w, s, ps, out); Map<String, Style.Worn> l = Style.read(w.style()); if (l.isEmpty() || s.isInvisible || cabin) return;
        Pad pad = Pad.of(s); Gear h = Gear.of(s.headEquipment); boolean bare = s.headEquipment.isEmpty(), face = bare || h != null && h.nation != null, sit = s.isPassenger || seat != null, wings = s.chestEquipment.has(net.minecraft.core.component.DataComponents.GLIDER); Exo.Frame f = Exo.of(s.chestEquipment).body(); Gear suit = Gear.of(s.chestEquipment);
        for (Style.Worn q : l.values()) {
            String id = q.piece().id(), slot = q.piece().slot(); if (slot.equals("trail") || slot.equals("hat") && !bare || slot.equals("face") && !face && !id.equals("shemagh")) continue;
            if (eyes && (slot.equals("hat") || slot.equals("face") || slot.equals("neck") || slot.equals("pal"))) continue;                // nothing may hang before his own eyes: what sits on the head and round the neck is for the others to see if (slot.equals("back") && (sit || wings || f != null || w.pack() != null || suit != null && !suit.vest())) continue;
            if (slot.equals("cloak")) { if (seat != null && !seat.free() || wings) continue; Cloak.draw(q, w, s, m, ps, out, light, GearRenderer.deep(s.chestEquipment), pad.arm, w.pack() != null || l.containsKey("back")); }
            piece(id, slot, Style.DYE[q.colour()], w, s, m, ps, out, light, pad, f != null, eyes);
        }
    }
    private static final Quaternionf NONE = new Quaternionf();
    private static void piece(String id, String slot, int dye, Worn w, HumanoidRenderState s, HumanoidModel<?> m, PoseStack ps, SubmitNodeCollector out, int light, Pad pad, boolean framed, boolean eyes) {
        if (id.equals("handset") && air(s) >= .35f) return;                                                                                // it is in his hand
        ObjMesh o = GearRenderer.mesh("suit_a_" + id); if (o.parts.isEmpty()) return; Identifier tx = GearRenderer.tex("suit_a_" + id, null); RenderType rt = RenderTypes.entityCutoutNoCull(tx), lamp = RenderTypes.eyes(tx); float t = s.ageInTicks, pace = Math.min(1, s.walkAnimationSpeed);
        for (ObjMesh.Part p : o.parts.values()) {
            String n = p.name; boolean glow = n.endsWith("Glow"); if (glow) n = n.substring(0, n.length() - 4); boolean tint = n.endsWith("Tint"); if (tint) n = n.substring(0, n.length() - 4);
            if (eyes && (n.equals("head") || n.equals("spin"))) continue;                                                              // a handset on the chest may have its earpiece on the head
            switch (n) {
                case "head", "spin" -> { GearRenderer.bone(ps, m.head, 0, 1.5f); if (n.equals("spin")) GearRenderer.at(ps, p, new Quaternionf().rotationY(t * (.25f + pace * .9f))); }
                case "armR" -> ring(ps, m.rightArm, .3125f, .375f, pad.arm);
                case "armL" -> ring(ps, m.leftArm, -.3125f, -.375f, pad.arm);
                case "thighR" -> { GearRenderer.bone(ps, m.rightLeg, .119f, .75f); ps.translate(pad.leg / 16, 0, 0); }
                case "torso", "wingR", "wingL", "keyTurn" -> {
                    GearRenderer.bone(ps, m.body, 0, 1.5f);
                    if (slot.equals("back")) {
                        ps.translate(0, 0, (Math.max(pad.body, GearRenderer.deep(s.chestEquipment).rear() - 2) + (w.style().contains(",") && Style.read(w.style()).containsKey("cloak") ? 2.1f : 0)) / 16);           // over the cloak, not under it
                        switch (id) {
                            case "guitar", "katana", "shovel" -> { ps.translate(0, 1.1f, 0); ps.mulPose(new Quaternionf().rotationZ(id.equals("guitar") ? -.62f : id.equals("katana") ? .72f : -.55f)); ps.translate(0, -1.1f, 0); }
                            case "flagpole" -> { ps.translate(0, .8f, .2f); ps.mulPose(new Quaternionf().rotationX(.12f + pace * .06f)); ps.translate(0, -.8f, -.2f); }
                            case "wings" -> { if (!n.equals("torso")) { float a = .28f + .10f * Mth.sin(t * .07f) + pace * .18f * (1 + Mth.sin(t * .5f)) + (s.isCrouching ? -.2f : 0); GearRenderer.at(ps, p, new Quaternionf().rotationY(n.equals("wingR") ? -a : a)); } }
                            case "windup" -> { if (n.equals("keyTurn")) GearRenderer.at(ps, p, new Quaternionf().rotationZ(t * (.05f + pace * .25f))); }
                            default -> { }
                        }
                    } else if (slot.equals("cloak")) { GearRenderer.Deep d = GearRenderer.deep(s.chestEquipment); ps.translate(0, 1.45f, 0); ps.scale(1 + pad.arm * .06f, 1, 1 + Math.max(0, Math.max(d.front(), d.rear()) - 2) * .10f); ps.translate(0, -1.45f + (d.front() > 2.2f ? .03f : 0), 0); }
                    else if (id.equals("scarf") || id.equals("shemagh")) { ps.translate(0, 1.45f, 0); ps.scale(1 + pad.body * .05f, 1, 1 + pad.body * .24f); ps.translate(0, -1.45f, 0); }
                    else if (slot.equals("belt")) ps.scale(1 + pad.body * .06f, 1, 1 + pad.body * .13f);
                    else ps.translate(0, 0, -(pad.body + (framed ? 1.1f : 0)) / 16);
                }
                default -> {                                                                      // the companion: on the shoulder or in the air beside it
                    ps.pushPose(); ps.mulPose(new Quaternionf().rotationZ(Mth.PI)); ps.translate(0, -1.5f, 0); float up = pad.arm / 16 + (framed ? 2 / 16f : 0), low = s.isCrouching ? -.18f : 0;
                    switch (id) {
                        case "crow" -> { ps.translate(-.37f, 1.62f + up + low, .02f); if (!n.equals("pal")) GearRenderer.at(ps, p, new Quaternionf().rotationZ((n.equals("flapR") ? 1 : -1) * (pace > .6f ? .9f + .7f * Mth.sin(t * 1.1f) : Math.max(0, Mth.sin(t * .031f) - .985f) * 60 * (1 + Mth.sin(t))))); }
                        case "kitten" -> { ps.translate(.37f, 1.62f + up + low + .006f * Mth.sin(t * .1f), 0); ps.mulPose(new Quaternionf().rotationY(-.25f)); }
                        default -> {
                            float a = t * .045f; ps.translate(.68f + .05f * Mth.sin(a * 1.3f), 1.86f + .07f * Mth.sin(a * 2.1f) + low, .12f + .05f * Mth.cos(a) + pace * .16f); ps.mulPose(new Quaternionf().rotationX(-pace * .22f).rotateZ(.06f * Mth.sin(a * 1.7f))); if (id.equals("ufo")) ps.mulPose(new Quaternionf().rotationY(t * .06f));
                            if (n.startsWith("rotor")) GearRenderer.at(ps, p, new Quaternionf().rotationY(t * (n.equals("rotorA") ? 1.9f : -1.9f)));
                        }
                    }
                }
            }
            float r = tint ? (dye >> 16 & 255) / 255f : 1, g = tint ? (dye >> 8 & 255) / 255f : 1, b = tint ? (dye & 255) / 255f : 1; int li = glow ? LightTexture.FULL_BRIGHT : light; float fold = n.equals("armR") ? -GearRenderer.joint(m.rightArm) : n.equals("armL") ? -GearRenderer.joint(m.leftArm) : 0; out.submitCustomGeometry(ps, glow ? lamp : rt, (po, v) -> p.emitBent(po, v, li, r, g, b, 1, GearRenderer.ELBOW, fold)); ps.popPose();
        }
        if (id.equals("flagpole")) flag(w, s, m, ps, out, light, pad, pace);
    }
    /** How far the radio of a man is at his mouth. */
    private static float air(HumanoidRenderState s) { var q = ((com.monolith.f35b.client.act.ActClient.Has) s).monolith$mien(); return q == null || !s.leftHandItemState.isEmpty() ? 0 : q.air; }
    /** The radio in the left hand of whoever speaks into it: upright whatever the arm does, its face to his mouth. */
    static void radio(HumanoidRenderState s, HumanoidModel<?> m, PoseStack ps, SubmitNodeCollector out, int light) {
        if (s.isInvisible || air(s) < .35f || com.monolith.f35b.client.act.Lie.of(s) != null) return; Crew.Pose seat = ((Crew.Posed) s).monolith$pose(); if (seat != null || GearRenderer.ownEyes(m, seat)) return;
        ObjMesh o = GearRenderer.mesh("suit_a_handset"); if (o.parts.isEmpty()) return; Identifier tx = GearRenderer.tex("suit_a_handset", null); ModelPart a = m.leftArm;
        for (ObjMesh.Part p : o.parts.values()) {
            boolean glow = p.name.endsWith("Glow"); GearRenderer.bone(ps, a, -.3125f, 1.375f); ps.translate(-.375f, .875f, 0); ps.mulPose(new Quaternionf().rotationX(a.xRot).rotateY(a.yRot + .4f + Mth.PI)); ps.translate(-.172f, -.99f, .187f);
            out.submitCustomGeometry(ps, glow ? RenderTypes.eyes(tx) : RenderTypes.entityCutoutNoCull(tx), (po, v) -> p.emit(po, v, glow ? LightTexture.FULL_BRIGHT : light, 1, 1, 1, 1)); ps.popPose();
        }
    }
    /** Round a limb: grows with the thickness of the sleeve. */
    private static void ring(PoseStack ps, ModelPart arm, float px, float middle, float pad) { GearRenderer.bone(ps, arm, px, 1.375f); float k = 1 + pad * .24f; ps.translate(middle, 0, 0); ps.scale(k, 1, k); ps.translate(-middle, 0, 0); }

    /** The flag somebody has chosen, or his own picture: where on which sheet. */
    record Flag(Identifier tx, float u0, float v0, float u1, float v1) { }
    static Flag flagOf(Worn w) {
        Look k = w.look() == null ? Look.PLAIN : w.look(); Identifier tx; float u0 = 0, v0 = 0, u1 = 1, v1 = 1; Identifier own = k.flag().equals(Look.CUSTOM) ? Chevrons.texture(w.banner()) : null;
        if (own != null) tx = own; else { int i = Math.max(0, Look.FLAGS.indexOf(k.flag().isEmpty() || k.flag().equals(Look.NONE) || k.flag().equals(Look.CUSTOM) ? "mono" : k.flag())); tx = Marks.SHEET; u0 = (i % 8 * 12 + 1.02f) / Marks.SW; v0 = (Marks.v(i) + 1.02f) / Marks.SH; u1 = (i % 8 * 12 + 10.98f) / Marks.SW; v1 = (Marks.v(i) + 1 + Marks.ROWS[i] - .02f) / Marks.SH; }
        return new Flag(tx, u0, v0, u1, v1);
    }
    /** The own flag streams back from the pole. */
    private static void flag(Worn w, HumanoidRenderState s, HumanoidModel<?> m, PoseStack ps, SubmitNodeCollector out, int light, Pad pad, float pace) {
        Flag f = flagOf(w); Identifier tx = f.tx; float u0 = f.u0, v0 = f.v0, u1 = f.u1, v1 = f.v1;
        GearRenderer.bone(ps, m.body, 0, 1.5f); ps.translate(0, .8f, .2f + pad.body / 16); ps.mulPose(new Quaternionf().rotationX(.12f + pace * .06f)); ps.translate(0, -.8f, -.2f);
        float t = s.ageInTicks * (.14f + .1f * pace), long_ = 1.05f, high = .63f, top = 2.42f, sag = .22f * (1 - pace), a0 = u0, b0 = v0, a1 = u1, b1 = v1; int nx = 10, ny = 3;
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(tx), (po, v) -> { for (int side = 0; side < 2; side++) for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) { float a = i / (float) nx, c = (i + 1) / (float) nx, d = j / (float) ny, e = (j + 1) / (float) ny; float[][] q = side == 0 ? new float[][]{{a, d}, {a, e}, {c, e}, {c, d}} : new float[][]{{a, d}, {c, d}, {c, e}, {a, e}}; for (float[] z : q) cloth(po, v, z[0], z[1], top, long_, high, sag, t, side == 0 ? 1 : -1, a0 + (a1 - a0) * z[0], b0 + (b1 - b0) * z[1], light); } });
        ps.popPose();
    }
    private static void cloth(com.mojang.blaze3d.vertex.PoseStack.Pose po, VertexConsumer v, float a, float d, float top, float len, float high, float sag, float t, int side, float u, float w, int l) {
        float k = .10f * Math.min(1, a * 1.5f), f = a * 5.2f - t + d * .7f, x = k * Mth.sin(f), shade = .86f + .14f * Mth.cos(f + .5f); v.addVertex(po, x + side * .002f, top - d * high - sag * a * a, .28f + a * len * (1 - sag * .25f)).setColor(shade, shade, shade, 1f).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(po, side * .4f, .85f, -k * Mth.cos(f) * 3 * side * .3f);
    }

    // ================================================================== the exoskeleton
    static void exo(HumanoidRenderState s, HumanoidModel<?> m, PoseStack ps, SubmitNodeCollector out, int light) {
        Exo x = Exo.of(s.chestEquipment); Exo.Frame f = x.body(); if (f == null || s.isInvisible) return; ObjMesh o = GearRenderer.mesh("suit_x_" + f.key); if (o.parts.isEmpty()) return; Crew.Pose seat = ((Crew.Posed) s).monolith$pose(); boolean own = seat != null && seat.headless(), sit = s.isPassenger || seat != null;
        Part d = new Part(o, ps, out, GearRenderer.tex("suit_x_" + f.key, null), light, x.charge() > 0); Pad pad = Pad.of(s); Gear g = Gear.of(s.chestEquipment); boolean knees = g != null && !g.vest() || Gear.of(s.legsEquipment) != null; float pace = Math.min(1, s.walkAnimationSpeed);
        if (!own) { GearRenderer.bone(ps, m.body, 0, 1.5f); ps.pushPose(); ps.translate(0, 0, pad.body / 16); if (!sit) d.part("torso"); ps.popPose(); ps.translate(0, 0, -pad.body / 16); d.part("front"); ps.popPose(); }
        if (!GearRenderer.ownEyes(m, seat)) { GearRenderer.bone(ps, m.rightArm, .3125f, 1.375f); ps.translate(pad.arm / 16, 0, 0); d.part("armR", -GearRenderer.joint(m.rightArm)); ps.popPose(); GearRenderer.bone(ps, m.leftArm, -.3125f, 1.375f); ps.translate(-pad.arm / 16, 0, 0); d.part("armL", -GearRenderer.joint(m.leftArm)); ps.popPose(); }
        for (int i = 0; i < 2; i++) {
            ModelPart leg = i == 0 ? m.rightLeg : m.leftLeg; String n = i == 0 ? "R" : "L"; GearRenderer.bone(ps, leg, i == 0 ? .119f : -.119f, .75f); ps.translate((i == 0 ? pad.leg : -pad.leg) / 16, 0, 0); d.part("thigh" + n);
            ObjMesh.Part shin = o.get("shin" + n); if (shin != null) GearRenderer.at(ps, shin, new Quaternionf().rotationX(-GearRenderer.knee(leg, s, pace, knees))); d.part("shin" + n); ps.popPose();
        }
    }
    private record Part(ObjMesh o, PoseStack ps, SubmitNodeCollector out, Identifier tx, int light, boolean lit) {
        void part(String n) { part(n, 0); }
        void part(String n, float fold) { ObjMesh.Part p = o.get(n), g = o.get(n + "Glow"); if (p != null) out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(tx), (po, b) -> p.emitBent(po, b, light, 1, 1, 1, 1, GearRenderer.ELBOW, fold)); if (g != null && lit) out.submitCustomGeometry(ps, RenderTypes.eyes(tx), (po, b) -> g.emitBent(po, b, LightTexture.FULL_BRIGHT, 1, 1, 1, 1, GearRenderer.ELBOW, fold)); }
    }
    /** What the own hand wears in the first person: watch, glove, the arm of the frame. */
    public static void hand(PoseStack ps, SubmitNodeCollector out, int light, ModelPart arm, boolean right) {
        LocalPlayer me = Minecraft.getInstance().player; if (me == null || me.isInvisible()) return; GearRenderer.on(null); ItemStack c = Exo.chest(me); Gear g = Gear.of(c); float pad = g != null ? g.vest() ? .35f : 1 : 0; arm.resetPose(); arm.zRot = right ? .1f : -.1f; Exo x = Exo.of(c); String side = right ? "armR" : "armL";
        if (x.body() != null) { ObjMesh o = GearRenderer.mesh("suit_x_" + x.frame()); GearRenderer.bone(ps, arm, right ? .3125f : -.3125f, 1.375f); ps.translate((right ? pad : -pad) / 16, 0, 0); new Part(o, ps, out, GearRenderer.tex("suit_x_" + x.frame(), null), light, x.charge() > 0).part(side); ps.popPose(); }
        Style.Worn q = Style.read(worn(me)).get("arm"); if (q == null) return; String id = "suit_a_" + q.piece().id(); ObjMesh o = GearRenderer.mesh(id); Identifier tx = GearRenderer.tex(id, null); int dye = Style.DYE[q.colour()];
        for (ObjMesh.Part p : o.parts.values()) if (p.name.startsWith(side)) { boolean glow = p.name.endsWith("Glow"), tint = p.name.contains("Tint"); ring(ps, arm, right ? .3125f : -.3125f, right ? .375f : -.375f, pad); float r = tint ? (dye >> 16 & 255) / 255f : 1, gr = tint ? (dye >> 8 & 255) / 255f : 1, b = tint ? (dye & 255) / 255f : 1; out.submitCustomGeometry(ps, glow ? RenderTypes.eyes(tx) : RenderTypes.entityCutoutNoCull(tx), (po, v) -> p.emit(po, v, glow ? LightTexture.FULL_BRIGHT : light, r, gr, b, 1)); ps.popPose(); }
    }

    // ================================================================== every tick
    private static boolean held, ready; private static int hot; private static final Map<Player, double[]> STEPS = new WeakHashMap<>();
    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Dress::tick);
        ItemTooltipCallback.EVENT.register((s, c, f, l) -> { if (s.has(Exo.TYPE) && !(s.getItem() instanceof ExoItem)) { java.util.ArrayList<net.minecraft.network.chat.Component> q = new java.util.ArrayList<>(); ExoItem.lines(s, q::add); l.addAll(Math.min(1, l.size()), q); } });
    }
    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player; if (p == null || mc.level == null) { trying = null; return; } if (!(mc.screen instanceof com.monolith.f35b.client.os.OsScreen)) trying = null; if (mc.isPaused()) return;
        while (KeyBinds.INJECT.consumeClick()) ClientPlayNetworking.send(new ModNetwork.SuitAct(Gears.SHOT));
        // the second jump
        boolean j = mc.options.keyJump.isDown(); if (hot > 0) hot--; if (p.onGround() || p.isInWater() || p.onClimbable()) ready = true;
        if (j && !held && !p.onGround() && ready && hot == 0 && !p.getAbilities().flying && !p.isPassenger() && !p.isFallFlying() && !p.isInWater() && !p.isSpectator() && !p.getAbilities().mayfly && Exo.of(p).works(Exo.Mod.JUMP)) { ready = false; hot = 8; Vec3 v = p.getDeltaMovement(), a = p.getLookAngle(); double k = p.zza > 0 ? .22 : 0; p.setDeltaMovement(v.x * 1.1 + a.x * k, .58, v.z * 1.1 + a.z * k); p.resetFallDistance(); ClientPlayNetworking.send(new ModNetwork.SuitAct(Gears.HOP)); }
        held = j;
        for (Player o : mc.level.players()) {
            if (o.isSpectator() || o.isInvisible() || o.distanceToSqr(p) > 48 * 48) continue; double[] q = STEPS.computeIfAbsent(o, k -> new double[]{o.getX(), o.getZ(), 0, 0}); double far = Math.min(1, Math.hypot(o.getX() - q[0], o.getZ() - q[1])); q[0] = o.getX(); q[1] = o.getZ(); q[2] += far; q[3] += far; Exo x = Exo.of(o);
            if (q[2] > (x.frame().equals("heavy") ? 1.7 : 2.2)) { q[2] = 0; if (x.live() && o.onGround() && !o.isPassenger() && !o.isCrouching()) mc.level.playLocalSound(o.getX(), o.getY() + .5, o.getZ(), MonolithF35B.SND_SERVO, SoundSource.PLAYERS, x.frame().equals("heavy") ? .10f : .05f, (x.frame().equals("heavy") ? 1.25f : 1.7f) + mc.level.random.nextFloat() * .2f, false); }
            if (q[3] < .55 || o.isCrouching() || o.isPassenger()) continue; q[3] = 0; Style.Worn w = Style.read(worn(o)).get("trail"); if (w == null || o == p && mc.options.getCameraType().isFirstPerson() && !p.isSprinting()) continue; trail(mc, o, w.piece().id());
        }
    }
    private static void trail(Minecraft mc, Player o, String id) {
        var r = mc.level.random; Vec3 v = o.getDeltaMovement(); double x = o.getX() - v.x * 1.5 + (r.nextDouble() - .5) * .4, z = o.getZ() - v.z * 1.5 + (r.nextDouble() - .5) * .4, y = o.getY();
        ParticleOptions t = switch (id) { case "snow" -> ParticleTypes.SNOWFLAKE; case "leaves" -> ParticleTypes.CHERRY_LEAVES; case "notes" -> ParticleTypes.NOTE; case "sparks" -> ParticleTypes.ELECTRIC_SPARK; case "hearts" -> ParticleTypes.HEART; default -> ParticleTypes.SMALL_FLAME; };
        switch (id) { case "notes" -> mc.level.addParticle(t, x, y + .9 + r.nextDouble() * .5, z, r.nextInt(25) / 24.0, 0, 0); case "leaves" -> { for (int i = 0; i < 2; i++) mc.level.addParticle(t, x + (r.nextDouble() - .5) * .5, y + 1 + r.nextDouble() * .8, z + (r.nextDouble() - .5) * .5, 0, 0, 0); } case "hearts" -> mc.level.addParticle(t, x, y + .5 + r.nextDouble() * .6, z, 0, .02, 0); case "snow" -> { for (int i = 0; i < 2; i++) mc.level.addParticle(t, x, y + .2 + r.nextDouble() * 1.1, z, (r.nextDouble() - .5) * .03, .01, (r.nextDouble() - .5) * .03); } default -> { for (int i = 0; i < 2; i++) mc.level.addParticle(t, x, y + .08 + r.nextDouble() * .15, z, (r.nextDouble() - .5) * .04, .02 + r.nextDouble() * .03, (r.nextDouble() - .5) * .04); } }
    }
    private Dress() { }
}
