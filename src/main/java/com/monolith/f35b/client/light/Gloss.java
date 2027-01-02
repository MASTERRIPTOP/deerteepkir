package com.monolith.f35b.client.light;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.Packs;
import com.monolith.f35b.client.os.Os;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Steel that looks like steel: the sky and the land are mirrored in the paint and in the glass, the sun and the moon leave a glint, rivets and seams of the picture
 * stand out, and in the rain everything shines with wet. No more is drawn than before, only each point of it is reckoned better. With a shader pack the pack does
 * it, and where a graphics card does not take to our shader the game's own is used.
 */
public final class Gloss {
    private Gloss() { }
    private static final Identifier CODE = MonolithF35B.id("core/gloss");
    private static final RenderPipeline STEEL = pipe("gloss_steel").withShaderDefine("RELIEF", 0.022F).build(), ROOM = pipe("gloss_room").withShaderDefine("RELIEF", 0.022F).withShaderDefine("INDOORS").build(), ARMS = pipe("gloss_arms").withShaderDefine("RELIEF", 0.006F).build(), GEAR = pipe("gloss_gear").withShaderDefine("RELIEF", 0.007F).withShaderDefine("SOFTEN", 0.5F).build(),
            PANE = pipe("gloss_pane").withShaderDefine("RELIEF", 0F).withShaderDefine("GLASS").withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false).build();
    private static RenderPipeline.Builder pipe(String n) { return RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET).withLocation(MonolithF35B.id("pipeline/" + n)).withVertexShader(CODE).withFragmentShader(CODE).withSampler("Sampler1").withCull(false); }
    private static final Map<Identifier, RenderType> HULLS = new ConcurrentHashMap<>(), ROOMS = new ConcurrentHashMap<>(), GUNS = new ConcurrentHashMap<>(), GEARS = new ConcurrentHashMap<>(), PANES = new ConcurrentHashMap<>();
    private static final TextureTransform SKY = new TextureTransform("monolith_sky", Gloss::sky);
    private static final Matrix4f NOW = new Matrix4f(); private static long when = -1;

    /** What is laid over the finished picture of the world: nothing, a little of it, or all of it. A shader pack has its own. */
    public static Identifier film() { int s = Os.set.film; return s <= 0 || Packs.inUse() || !Proof.begin() ? null : s == 1 ? SOFTLY : WHOLLY; }
    private static final Identifier SOFTLY = MonolithF35B.id("film_1"), WHOLLY = MonolithF35B.id("film_2");

    /** The same over a picture that is taken beside the screen: a photograph, a film out of the tripod. */
    public static void lay(Minecraft mc) {
        Identifier id = film(); if (id == null) return;
        try { var chain = mc.getShaderManager().getPostChain(id, net.minecraft.client.renderer.LevelTargetBundle.MAIN_TARGETS); if (chain != null) chain.process(mc.getMainRenderTarget(), com.mojang.blaze3d.resource.GraphicsResourceAllocator.UNPOOLED); } catch (RuntimeException | LinkageError e) { System.err.println("[monolith_f35b] gloss: the picture stays as it is: " + e); }
    }

    private static Boolean takes;
    /** Asked once: does this graphics card build it? */
    private static boolean takes() {
        if (takes == null) { if (!RenderSystem.isOnRenderThread()) return false; try { var d = RenderSystem.getDevice(); takes = d.precompilePipeline(STEEL).isValid() && d.precompilePipeline(ROOM).isValid() && d.precompilePipeline(ARMS).isValid() && d.precompilePipeline(GEAR).isValid() && d.precompilePipeline(PANE).isValid(); } catch (RuntimeException | LinkageError e) { takes = false; } if (!takes) System.err.println("[monolith_f35b] gloss: this graphics card does not take it, the game's own shader is used"); }
        return takes;
    }
    public static boolean on() { return Os.set.gloss && !Packs.inUse() && Proof.begin() && takes(); }

    /** The outside of a machine. */
    public static RenderType hull(Identifier t) { return on() ? HULLS.computeIfAbsent(t, k -> RenderType.create("monolith_steel", RenderSetup.builder(STEEL).withTexture("Sampler0", k).setTextureTransform(SKY).useLightmap().useOverlay().affectsCrumbling().createRenderSetup())) : RenderTypes.entityCutoutNoCull(t); }
    /** The same to one who sits in it: the lining and the doors round him mirror no sky, the bonnet beyond the glass does. */
    public static RenderType hull(Identifier t, boolean within) { return within && on() ? ROOMS.computeIfAbsent(t, k -> RenderType.create("monolith_room", RenderSetup.builder(ROOM).withTexture("Sampler0", k).setTextureTransform(SKY).useLightmap().useOverlay().affectsCrumbling().createRenderSetup())) : hull(t); }
    /** What is held in the hand: finer, and looked at from close by. */
    public static RenderType arm(Identifier t) { return on() ? GUNS.computeIfAbsent(t, k -> RenderType.create("monolith_arms", RenderSetup.builder(ARMS).withTexture("Sampler0", k).setTextureTransform(SKY).useLightmap().useOverlay().createRenderSetup())) : RenderTypes.entityCutoutNoCull(t); }
    /** Suits, helmets, frames and packs. */
    public static RenderType gear(Identifier t) { return on() ? GEARS.computeIfAbsent(t, k -> RenderType.create("monolith_gear", RenderSetup.builder(GEAR).withTexture("Sampler0", k).setTextureTransform(SKY).useLightmap().useOverlay().createRenderSetup())) : RenderTypes.entityCutoutNoCull(t); }
    /** A pane, or null: then it is drawn as before. */
    public static RenderType pane(Identifier t) { return on() ? PANES.computeIfAbsent(t, k -> RenderType.create("monolith_pane", RenderSetup.builder(PANE).withTexture("Sampler0", k).setTextureTransform(SKY).useLightmap().useOverlay().sortOnUpload().createRenderSetup())) : null; }

    /** Where the sun stands, along the axes of the world: east, up, south. Below the land it is the moon that shines, from the other side. */
    public static float[] sun() {
        var l = Minecraft.getInstance().level; if (l == null) return new float[]{0, 1, 0, 0}; double d = Mth.frac(l.getDayTime() / 24000.0 - 0.25), e = 0.5 - Math.cos(d * Math.PI) / 2, a = (d * 2 + e) / 3 * Math.PI * 2;
        return new float[]{(float) -Math.sin(a), (float) Math.cos(a), 0, 1};
    }
    private static Matrix4f sky() {
        Minecraft mc = Minecraft.getInstance(); long t = System.nanoTime() / 4_000_000L; if (t == when) return NOW; when = t; var l = mc.level; NOW.identity();
        if (l == null) { NOW.m00(0).m01(1).m02(0).m03(0).m10(1).m11(1).m12(1).m13(0); return NOW; }
        float[] s = sun(); boolean open = l.dimensionType().hasSkyLight(); float rain = open ? l.getRainLevel(1) : 0, x = s[0], y = s[1], z = 0.28f, r, g, b, p;
        if (y > -0.06f) { float low = Mth.clamp(1 - y / 0.45f, 0, 1); p = Mth.clamp((y + 0.06f) / 0.2f, 0, 1) * (1 - 0.8f * rain); r = 1; g = 0.97f - 0.35f * low; b = 0.90f - 0.55f * low; }
        else { x = -x; y = -y; p = Mth.clamp((y - 0.06f) / 0.3f, 0, 1) * 0.3f * (1 - 0.9f * rain); r = 0.62f; g = 0.74f; b = 1; }
        if (!open) { x = 0.3f; y = 0.9f; p = 0.15f; r = 1; g = 0.8f; b = 0.65f; } float n = Mth.sqrt(x * x + y * y + z * z);
        return NOW.m00(x / n).m01(y / n).m02(z / n).m03(p).m10(r).m11(g).m12(b).m13(rain);
    }
    public static void tell() { Packs.tell(STEEL, "ENTITIES"); Packs.tell(ARMS, "ENTITIES"); Packs.tell(GEAR, "ENTITIES"); Packs.tell(PANE, "ENTITIES_TRANSLUCENT", "ENTITIES"); }
}
