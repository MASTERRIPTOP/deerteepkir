package com.monolith.f35b.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.SoldierEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import com.mojang.math.Axis;
import com.monolith.f35b.client.trailer.Film;
import com.monolith.f35b.trailer.UltraScript;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** Soldiers are Minecraft players: the ordinary player model with a skin, a nickname and a real item in the hands. */
public class SoldierRenderer extends HumanoidMobRenderer<SoldierEntity, SoldierRenderer.State, HumanoidModel<SoldierRenderer.State>> {
    private static final int SKINS = 6;
    private static final Identifier[][] TEX = new Identifier[2][SKINS];
    static { for (int i = 0; i < SKINS; i++) { TEX[0][i] = MonolithF35B.id("textures/entity/npc/friend_" + i + ".png"); TEX[1][i] = MonolithF35B.id("textures/entity/npc/enemy_" + i + ".png"); } }

    /** The man of the second trailer wears his own skin: as he is, with his eyes shut, and his eyes alone, which burn. */
    private static final Identifier RIP = MonolithF35B.id("textures/entity/npc/rip.png"), RIP_SHUT = MonolithF35B.id("textures/entity/npc/rip_shut.png"), RIP_EYES = MonolithF35B.id("textures/entity/npc/rip_eyes.png"), HOLSTER = MonolithF35B.id("textures/entity/npc/rip_holster.png");

    public static class State extends HumanoidRenderState {
        public Identifier skin = TEX[0][0]; public float stoop; /** What an actor does with his hands, see the script of the trailer. */ public int act; /** He wears a hat of the wardrobe: the one painted on his skin stays under it. */ public boolean capped;
        /** The man of the second trailer: his eyes open, his arms where the script holds them, and the pistol at his thigh when it is not in his hand. */
        /** In a company: which part of a pair of steps all of them are in, and the flag its bearer carries: number of the country, or a picture of its own. */
        public float step, wind; public int cloth = -1; public Identifier own; public boolean raider;
        /** The warlord: which of his films or fights he is in, his shield, his eyes, how long he has been at what he does now. */
        public boolean lord, shield, burns; public float acting;
        public boolean star, eyes, holdsRight, holdsLeft; public final float[] right = new float[3], left = new float[3]; public final ItemStackRenderState holster = new ItemStackRenderState();
    }

    public SoldierRenderer(EntityRendererProvider.Context c) { super(c, new Body(c.bakeLayer(ModelLayers.PLAYER)), 0.5f); addLayer(new com.monolith.f35b.client.suit.GearLayer<>(this)); addLayer(new Eyes(this)); addLayer(new Colours(this)); addLayer(new Lord(this)); addLayer(new Holster(this)); }

    /** The flag of the base, carried before the ranks: the pole in both hands, the cloth blown back over them. */
    private static final class Colours extends RenderLayer<State, HumanoidModel<State>> {
        private static com.monolith.f35b.client.mesh.ObjMesh mesh; private static float[][] pole;
        Colours(RenderLayerParent<State, HumanoidModel<State>> p) { super(p); }
        @Override public void submit(PoseStack ps, SubmitNodeCollector out, int light, State s, float yaw, float pitch) {
            if (s.act != com.monolith.f35b.army.Company.COLOURS || s.isInvisible) return;
            if (mesh == null) mesh = com.monolith.f35b.client.mesh.ObjMesh.load(MonolithF35B.id("meshes/flag.obj"), MonolithF35B.id("meshes/flag_parts.json")); var base = mesh.get("base"); if (base == null || mesh.get("cloth") == null) return;
            if (pole == null) pole = shaft(base);
            ps.pushPose(); ps.scale(-1, -1, 1); ps.translate(-0.02f, -2.02f, -0.42f); ps.mulPose(Axis.XP.rotationDegrees(-7 + 1.6f * Mth.sin(s.step * 2)));                                // up is up again; the foot of the pole at his belt
            RenderType rt = RenderTypes.entityCutoutNoCull(com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/flag_mesh.skin")));
            out.submitCustomGeometry(ps, rt, (p, b) -> { for (float[] v : pole) b.addVertex(p, v[0], v[1], v[2]).setColor(1f, 1f, 1f, 1f).setUv(v[3], v[4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, v[5], v[6], v[7]); });
            ps.mulPose(Axis.YP.rotationDegrees(-90 + 7 * Mth.sin(s.wind * 0.6f)));
            com.monolith.f35b.client.mesh.GarrisonRenderer.cloth(ps, out, rt, mesh.get("cloth"), light, s.wind * 1.5f, 0, s.own, s.cloth, s.raider); ps.popPose();
        }
        /** Of the pole of a base only the pole: no bags, no foot. */
        private static float[][] shaft(com.monolith.f35b.client.mesh.ObjMesh.Part p) {
            java.util.List<float[]> r = new java.util.ArrayList<>(); int n = p.pos.length / 12;
            for (int q = 0; q < n; q++) { boolean in = true; for (int k = 0; k < 4; k++) { int i = (q * 4 + k) * 3; if (Math.hypot(p.pos[i], p.pos[i + 2]) > 0.075 || p.pos[i + 1] < -0.01) in = false; } if (!in) continue;
                for (int k = 0; k < 4; k++) { int i = q * 4 + k; r.add(new float[]{p.pos[i * 3], Math.max(1.15f, p.pos[i * 3 + 1]), p.pos[i * 3 + 2], p.uv[i * 2], p.uv[i * 2 + 1], p.nrm[i * 3], p.nrm[i * 3 + 1], p.nrm[i * 3 + 2]}); } }
            return r.toArray(new float[0][]);
        }
    }

    /** The slit of the warlord's helmet, which burns, and the shell of light about him while his guard lives. */
    private static final class Lord extends RenderLayer<State, HumanoidModel<State>> {
        Lord(RenderLayerParent<State, HumanoidModel<State>> p) { super(p); }
        @Override public void submit(PoseStack ps, SubmitNodeCollector out, int light, State s, float yaw, float pitch) {
            if (!s.lord || s.isInvisible) return;
            if (s.burns) {
                ps.pushPose(); getParentModel().head.translateAndRotate(ps); float f = 0.85f + 0.15f * Mth.sin(s.wind * 0.35f);
                out.submitCustomGeometry(ps, RenderTypes.lightning(), (p, b) -> { for (int i = 0; i < 2; i++) { float z = (-6.15f - i * 0.5f) / 16, w = (3.3f + i * 1.3f) / 16, y0 = (-5.0f - i * 0.8f) / 16, y1 = (-3.4f + i * 0.8f) / 16, a = (i == 0 ? 0.95f : 0.28f) * f; b.addVertex(p, -w, y0, z).setColor(1f, 0.10f, 0.05f, a); b.addVertex(p, -w, y1, z).setColor(1f, 0.10f, 0.05f, a); b.addVertex(p, w, y1, z).setColor(1f, 0.10f, 0.05f, a); b.addVertex(p, w, y0, z).setColor(1f, 0.10f, 0.05f, a); } });
                ps.popPose();
            }
            if (s.shield) {
                float t = s.wind; out.submitCustomGeometry(ps, RenderTypes.lightning(), (p, b) -> {
                    int n = 20, m = 12; float r = 1.18f; for (int i = 0; i < m; i++) for (int j = 0; j < n; j++) {
                        float glow = 0.10f + 0.16f * Math.max(0, Mth.sin(i * 1.1f - t * 0.22f)) + ((i + j) % 2 == 0 ? 0.05f : 0); for (int side = 0; side < 2; side++) for (int k = 0; k < 4; k++) {
                            int q = side == 0 ? k : 3 - k; float la = (float) Math.PI * (i + (q == 1 || q == 2 ? 1 : 0)) / m, lo = (float) Math.PI * 2 * (j + (q >= 2 ? 1 : 0)) / n; b.addVertex(p, r * Mth.sin(la) * Mth.cos(lo), 0.52f - r * 1.12f * Mth.cos(la), r * Mth.sin(la) * Mth.sin(lo)).setColor(0.30f, 0.62f, 1f, glow); } } });
            }
        }
    }

    /** His eyes, drawn once more over his face at full brightness: the dark does not reach them. */
    private static final class Eyes extends EyesLayer<State, HumanoidModel<State>> {
        private static final RenderType GLOW = RenderTypes.eyes(RIP_EYES);
        Eyes(RenderLayerParent<State, HumanoidModel<State>> p) { super(p); }
        @Override public void submit(PoseStack ps, SubmitNodeCollector out, int light, State s, float yaw, float pitch) { if (s.star && s.eyes && !s.isInvisible) super.submit(ps, out, light, s, yaw, pitch); }
        @Override public RenderType renderType() { return GLOW; }
    }
    /** The holster on his right thigh with its strap, and the pistol in it, muzzle down, as it will lie in his hand. */
    private static final class Holster extends RenderLayer<State, HumanoidModel<State>> {
        private final ModelPart leather;
        Holster(RenderLayerParent<State, HumanoidModel<State>> p) {
            super(p); MeshDefinition m = new MeshDefinition();
            m.getRoot().addOrReplaceChild("holster", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, 2.6f, -2.9f, 2.1f, 5.2f, 4.4f).texOffs(0, 10).addBox(-2.15f, 4.4f, -2.15f, 4.3f, 1.1f, 4.3f), PartPose.ZERO);
            leather = LayerDefinition.create(m, 32, 16).bakeRoot();
        }
        @Override public void submit(PoseStack ps, SubmitNodeCollector out, int light, State s, float yaw, float pitch) {
            if (!s.star || s.isInvisible) return;
            ps.pushPose(); getParentModel().rightLeg.translateAndRotate(ps);
            out.submitModelPart(leather, ps, RenderTypes.entityCutoutNoCull(HOLSTER), light, OverlayTexture.NO_OVERLAY, null);
            if (!s.holster.isEmpty()) {                                                           // turned as a thing in a hanging hand is, then set against the outside of the thigh
                ps.mulPose(Axis.XP.rotationDegrees(-90)); ps.mulPose(Axis.YP.rotationDegrees(180)); ps.translate(3.0f / 16, 0.3f / 16, -2.5f / 16);
                s.holster.submit(ps, out, light, OverlayTexture.NO_OVERLAY, s.outlineColor);
            }
            ps.popPose();
        }
    }

    /** Under a uniform there is no other body, and no hair above a helmet. */
    private static final class Body extends HumanoidModel<State> {
        Body(net.minecraft.client.model.geom.ModelPart p) { super(p); }
        private boolean sunk;
        @Override public void setupAnim(State s) {
            if (sunk) { root().resetPose(); sunk = false; }
            super.setupAnim(s);
            if (s.lord) { lord(s); show(s); return; }
            if (s.star) {
                if (s.holdsRight) { rightArm.xRot = s.right[0]; rightArm.yRot = s.right[1]; rightArm.zRot = s.right[2]; }
                if (s.holdsLeft) { leftArm.xRot = s.left[0]; leftArm.yRot = s.left[1]; leftArm.zRot = s.left[2]; }
            } else
            if (s.act == 1) { rightArm.xRot = 0.5f; rightArm.yRot = 0; rightArm.zRot = -0.3f; leftArm.xRot = 0.5f; leftArm.yRot = 0; leftArm.zRot = 0.3f; }                 // hands behind his back
            else if (s.act == 2) { rightArm.xRot = -1.05f; leftArm.xRot = -0.8f; rightArm.yRot = -0.15f; leftArm.yRot = 0.15f; rightArm.zRot = leftArm.zRot = 0; }           // on the thing in front of him
            else if (s.act == 3) { rightArm.xRot = leftArm.xRot = -2.7f; rightArm.yRot = leftArm.yRot = 0; rightArm.zRot = -0.14f; leftArm.zRot = 0.14f; }                  // up, with the thing that is to fly
            else if (s.act >= com.monolith.f35b.army.Company.RANK && s.act <= com.monolith.f35b.army.Company.SALUTE) ranks(s);
            show(s);
        }
        private void show(State s) {
            body.visible = leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = com.monolith.f35b.suit.Gear.of(s.legsEquipment) == null;
            hat.visible = com.monolith.f35b.suit.Gear.of(s.headEquipment) == null && !s.capped;
            // his head stays on his shoulders, whatever somebody else has made of the pose: one was seen without any
            head.visible = true; if (!(Math.abs(head.x) < 4)) head.x = 0; if (!(Math.abs(head.y) < 6)) head.y = 0; if (!(Math.abs(head.z) < 6)) head.z = 0;
            if (!Float.isFinite(head.xRot)) head.xRot = 0; if (!Float.isFinite(head.yRot)) head.yRot = 0; if (!Float.isFinite(head.zRot)) head.zRot = 0;
        }
        private static float ease(float t, float a, float b) { float u = Mth.clamp((t - a) / (b - a), 0, 1); return u * u * (3 - 2 * u); }
        /** The warlord: heavy, wide, and every blow drawn back before it falls. */
        private void lord(State s) {
            float t = s.acting, br = Mth.sin(s.wind * 0.07f) * 0.03f, w = s.walkAnimationPos * 0.6662f * 0.8f, go = Math.min(1, s.walkAnimationSpeed); rightLeg.xRot = Mth.cos(w) * 1.05f * go; leftLeg.xRot = -Mth.cos(w) * 1.05f * go; rightLeg.zRot = 0.07f; leftLeg.zRot = -0.07f; rightLeg.yRot = leftLeg.yRot = 0;
            float rx = -0.55f + br, ry = -0.25f, rz = 0.10f, lx = -Mth.cos(w) * 0.35f * go - 0.12f + br, ly = 0, lz = -0.24f; body.xRot = 0.06f + br * 0.5f;
            switch (s.act) {
                case com.monolith.f35b.entity.WarlordEntity.AIM -> { float k = ease(t, 0, 7), j = t > 26 ? Mth.sin(s.wind * 2.6f) * 0.025f : 0; rx = Mth.lerp(k, rx, -1.5708f + head.xRot + j); ry = Mth.lerp(k, ry, head.yRot - 0.06f); lx = Mth.lerp(k, lx, -1.45f + head.xRot + j); ly = Mth.lerp(k, ly, head.yRot + 0.55f); lz = 0; rz = 0; body.xRot = 0.1f; }
                case com.monolith.f35b.entity.WarlordEntity.THROW -> { float q = (t - 6) % 8 / 8f; lx = t < 6 ? Mth.lerp(ease(t, 0, 6), lx, 0.9f) : t < 31 ? Mth.lerp(ease(q, 0, 0.55f), 0.9f, -2.7f) : Mth.lerp(ease(t, 31, 42), -2.7f, lx); lz = -0.3f; body.yRot = t < 31 ? 0.25f : 0; }
                case com.monolith.f35b.entity.WarlordEntity.LIFT -> { float k = ease(t, 0, 12); rightLeg.xRot = -1.25f * k; rx = Mth.lerp(k, rx, -2.5f); lx = Mth.lerp(k, lx, -2.5f); rz = 0.35f; lz = -0.35f; body.xRot = -0.16f * k; }
                case com.monolith.f35b.entity.WarlordEntity.SLAM -> { float k = 1 - ease(t, 9, 18); down(3.2f * k); rightLeg.xRot = -0.55f * k; leftLeg.xRot = 0.5f * k; rx = Mth.lerp(k, rx, -0.35f); lx = Mth.lerp(k, lx, -0.35f); body.xRot = 0.55f * k; }
                case com.monolith.f35b.entity.WarlordEntity.CALL -> { float k = ease(t, 0, 6) * (1 - ease(t, 28, 38)); lx = Mth.lerp(k, lx, -2.95f + Mth.sin(s.wind * 0.5f) * 0.05f); lz = Mth.lerp(k, lz, -0.12f); head.xRot = Mth.lerp(k, head.xRot, -0.32f); }
                case com.monolith.f35b.entity.WarlordEntity.CROUCH -> { float k = t < 14 ? ease(t, 0, 10) : 0; down(4.5f * k); rightLeg.xRot = -0.95f * k; leftLeg.xRot = 0.75f * k; body.xRot = 0.45f * k; if (t >= 14) { rx = lx = -2.4f; rightLeg.xRot = -0.5f; leftLeg.xRot = 0.45f; } else { rx = Mth.lerp(k, rx, 0.7f); lx = Mth.lerp(k, lx, 0.7f); } }
                case com.monolith.f35b.entity.WarlordEntity.KNEEL -> { float k = ease(t, 0, 16); down(6.2f * k); rightLeg.xRot = -1.35f * k; leftLeg.xRot = 0.95f * k; body.xRot = 0.5f * k; head.xRot = 0.55f * k; rx = Mth.lerp(k, rx, -0.2f); lx = Mth.lerp(k, lx, -0.95f); lz = -0.1f; }
                default -> { }
            }
            rightArm.xRot = rx; rightArm.yRot = ry; rightArm.zRot = rz; leftArm.xRot = lx; leftArm.yRot = ly; leftArm.zRot = lz;
        }
        private void down(float px) { root().y += px; sunk = true; }
        /** In the ranks: straight legs all in one step, the rifle across the chest; the officer swings his arms; whoever carries the flag holds it with both. */
        private void ranks(State s) {
            float go = Math.min(1, s.walkAnimationSpeed * 3.2f), c = Mth.cos(s.step) * 0.72f * go; rightLeg.xRot = c; leftLeg.xRot = -c; rightLeg.yRot = leftLeg.yRot = 0; rightLeg.zRot = 0.02f; leftLeg.zRot = -0.02f; float bob = Mth.sin(s.step * 2) * 0.02f * go;
            switch (s.act) {
                case com.monolith.f35b.army.Company.RANK, com.monolith.f35b.army.Company.EASE -> { rightArm.xRot = -0.92f + bob; rightArm.yRot = -0.42f; rightArm.zRot = 0; leftArm.xRot = -1.12f + bob; leftArm.yRot = 0.62f; leftArm.zRot = 0; }
                case com.monolith.f35b.army.Company.COLOURS -> { rightArm.xRot = -0.95f; rightArm.yRot = -0.42f; leftArm.xRot = -1.42f; leftArm.yRot = 0.46f; rightArm.zRot = leftArm.zRot = 0; }
                case com.monolith.f35b.army.Company.SALUTE -> { rightArm.xRot = -2.36f; rightArm.yRot = -0.5f; rightArm.zRot = -0.28f; leftArm.xRot = 0; leftArm.yRot = 0; leftArm.zRot = -0.04f; }
                default -> { rightArm.xRot = -c * 1.05f; leftArm.xRot = c * 1.05f; rightArm.yRot = leftArm.yRot = 0; rightArm.zRot = 0.06f; leftArm.zRot = -0.06f; }
            }
        }
    }

    /** The clock of the world gives the step, so the whole company sets down the same foot. */
    private static void march(SoldierEntity e, State s, float pt) {
        s.step = (float) ((e.level().getGameTime() % 24000 + pt) * Math.PI / 10); s.wind = e.tickCount + pt; if (s.act != com.monolith.f35b.army.Company.COLOURS) return;
        com.monolith.f35b.suit.Look l = e.getAttached(com.monolith.f35b.suit.Look.TYPE); byte[] b = e.banner(); String f = l == null ? "" : l.flag().isEmpty() ? l.army() : l.flag();
        s.raider = e.raider(); s.own = f.equals(com.monolith.f35b.suit.Look.CUSTOM) && b != null ? com.monolith.f35b.client.suit.Chevrons.texture(b) : null; s.cloth = com.monolith.f35b.suit.Look.FLAGS.indexOf(f);
    }

    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State s) { return s.skin; }

    @Override
    public void extractRenderState(SoldierEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        ((com.monolith.f35b.client.suit.Worn.Has) s).monolith$worn(com.monolith.f35b.client.suit.Worn.of(e)); com.monolith.f35b.client.suit.Wounds.extract(e, s);
        if (!(e.act() >= SoldierEntity.STAR)) s.skin = TEX[e.raider() ? 1 : 0][Math.floorMod(e.getUUID().hashCode(), SKINS)];
        s.stoop = Mth.lerp(0.35f, s.stoop, e.crouch());
        star(e, s);
        s.isCrouching = e.crouch() > 0.5f; s.act = e.act(); march(e, s, pt); s.lord = e instanceof com.monolith.f35b.entity.WarlordEntity; if (e instanceof com.monolith.f35b.entity.WarlordEntity b) { s.shield = b.shielded(); s.burns = b.burns(); s.acting = e.tickCount + pt - e.acted; } String style = e.getAttached(com.monolith.f35b.suit.Style.TYPE); s.capped = style != null && com.monolith.f35b.suit.Style.read(style).containsKey("hat");
    }

    private static final UltraScript.Man MAN = new UltraScript.Man();
    private static ItemStack pistol(float glint) {
        ItemStack i = new ItemStack(MonolithF35B.DEAGLE_ITEM);
        if (glint >= 0) i.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(java.util.List.of(1 + Math.min(5f, (float) Math.floor(glint * 6))), java.util.List.of(), java.util.List.of(), java.util.List.of()));
        return i;
    }
    /**
     * The man of the second trailer. While that film runs, everything about him is the script's, reckoned for the very moment the picture shows: where his body and
     * his head look, how his legs go, what his arms do, whether his eyes are open, and whether the pistol is at his thigh or in his hand. So nothing of him
     * waits for the server, and a picture taken twice is the same picture. Outside the film he stands as he is, eyes open, the pistol in its holster.
     */
    private void star(SoldierEntity e, State s) {
        s.star = e.act() >= SoldierEntity.STAR; s.holdsRight = s.holdsLeft = false; s.eyes = true; if (!s.star) { s.holster.clear(); return; }
        boolean armed = false; float glint = -1;
        if (Film.ultra()) {
            UltraScript.Man m = MAN; UltraScript.man(Film.plan(), Film.time(), m);
            s.bodyRot = m.yaw; s.yRot = m.headYaw; s.xRot = m.headPitch; s.walkAnimationPos = (float) (m.walked * 4.6); s.walkAnimationSpeed = (float) Math.min(1, m.pace * 4.2);
            s.eyes = m.eyes > 0.5f; armed = m.armed; glint = m.glint; s.isInvisible = s.isInvisibleToPlayer = !m.shown;
            if (s.holdsRight = m.holdsRight) System.arraycopy(m.right, 0, s.right, 0, 3);
            if (s.holdsLeft = m.holdsLeft) System.arraycopy(m.left, 0, s.left, 0, 3);
        }
        s.skin = s.eyes ? RIP : RIP_SHUT;
        if (armed) { ItemStack i = pistol(glint); itemModelResolver.updateForLiving(s.rightHandItemState, i, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, e); s.rightHandItemStack = i; s.holster.clear(); }
        else itemModelResolver.updateForLiving(s.holster, pistol(-1), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, e);
    }

    /** Both hands on the weapon. The guns of Monolith Arsenal bring their own pose on top of this. */
    @Override
    protected HumanoidModel.ArmPose getArmPose(SoldierEntity e, HumanoidArm arm) {
        if (arm != HumanoidArm.RIGHT || e.getMainHandItem().isEmpty()) return HumanoidModel.ArmPose.EMPTY; if (e.act() == com.monolith.f35b.army.Company.RANK || e.act() == com.monolith.f35b.army.Company.EASE) return HumanoidModel.ArmPose.ITEM;
        return HumanoidModel.ArmPose.BOW_AND_ARROW;                        // the other two-handed pose turns the muzzle aside
    }

    /** The troop bay of the Bradley is lower than a player is tall. */
    @Override
    protected void scale(State s, PoseStack ps) { float k = 0.9375f * (1 - 0.24f * s.stoop); ps.scale(k, k, k); }
}
