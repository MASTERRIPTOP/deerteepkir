package com.monolith.f35b.client.act;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Mines;
import com.monolith.f35b.garage.Garage;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** Hands at work: who does what with a thing just now, both hands of it before one's own eyes, and the same seen on the others. What they do is in {@link Handwork}. */
public final class HandsClient {
    private HandsClient() { }
    /** What one man does: since when, for how long, with which thing, and with which arm. */
    public static final class State { Handwork.Kind kind; long since; double all; ItemStack thing = ItemStack.EMPTY; boolean left, off, loop; float walk, walkO; int swing = 9; }
    private static final Map<Integer, State> ALL = new HashMap<>();
    /** For the trials: what this man's hands do, and whether both were drawn before his own eyes in the last picture. */
    public static String doing(int id) { State s = ALL.get(id); return s == null || s.kind == null ? "" : s.kind.name(); }
    public static long drawn;
    private static double stood = -1;
    /** For the trials: his hands stand still in the middle of something. */
    public static void stand(AbstractClientPlayer p, Handwork.Kind k, ItemStack i, double t, double all) { State s = ALL.computeIfAbsent(p.getId(), q -> new State()); s.kind = k; s.thing = i; s.all = all; s.loop = false; s.off = false; s.left = p.getMainArm() == HumanoidArm.LEFT; stood = k == null ? -1 : t; }

    public static void init() { ClientTickEvents.END_CLIENT_TICK.register(HandsClient::tick); }

    private static String name(ItemStack s) { var k = BuiltInRegistries.ITEM.getKey(s.getItem()); return k.getNamespace().equals("monolith_f35b") ? k.getPath() : ""; }
    /** What is held down: our own things by their names, whatever else is eaten or drunk the way it is eaten or drunk. */
    private static Handwork.Kind held(ItemStack s) { Handwork.Kind k = Handwork.used(name(s)); if (k != null) return k; ItemUseAnimation a = s.getUseAnimation(); return a == ItemUseAnimation.EAT ? Handwork.Kind.EAT : a == ItemUseAnimation.DRINK ? Handwork.Kind.DRINK : null; }

    private static void tick(Minecraft mc) {
        if (stood >= 0 && mc.level != null) return; if (mc.level == null) { ALL.clear(); return; } long now = mc.level.getGameTime(); ALL.keySet().removeIf(i -> !(mc.level.getEntity(i) instanceof AbstractClientPlayer));
        for (AbstractClientPlayer p : mc.level.players()) {
            State s = ALL.get(p.getId()); if (s == null) ALL.put(p.getId(), s = new State()); boolean first = p.swinging && (p.swingTime <= 0 || s.swing > p.swingTime); s.swing = p.swinging ? p.swingTime : 9;
            s.walkO = s.walk; double dx = p.getX() - p.xo, dz = p.getZ() - p.zo; s.walk += (Math.min(1, (float) Math.sqrt(dx * dx + dz * dz) * 5) - s.walk) * 0.25f; if (p.isPassenger() || p.isSpectator() || !p.isAlive()) { s.kind = null; continue; }
            if (p.isUsingItem()) { ItemStack i = p.getUseItem(); if (i.isEmpty()) i = p.getItemInHand(p.getUsedItemHand()); Handwork.Kind k = held(i); if (k != s.kind || s.loop || now - s.since < p.getTicksUsingItem() - 3) { s.kind = k; s.loop = false; s.since = now - p.getTicksUsingItem(); s.all = i.getUseDuration(p); s.thing = i.copy(); arm(s, p, p.getUsedItemHand()); } if (k != null) sound(mc, p, k, (int) (now - s.since), s.all); continue; }
            if (s.kind == Handwork.Kind.PIN) { s.kind = Handwork.Kind.THROW; s.since = now; s.all = 0; continue; }                    // he has let go of it
            if (s.kind != null && !s.loop && (s.kind.stroke == 0 || now - s.since > s.kind.stroke)) s.kind = null;
            if (first) { InteractionHand h = p.swingingArm == null ? InteractionHand.MAIN_HAND : p.swingingArm; ItemStack i = p.getItemInHand(h); if (i.isEmpty() && s.kind == null && !s.thing.isEmpty() && s.off == (h == InteractionHand.OFF_HAND) && now - s.since < 40) i = s.thing; Handwork.Kind k = Handwork.stroke(name(i)); if (k == null && i.is(ItemTags.SHOVELS) && atMine(mc, p)) k = Handwork.Kind.SPADE; if (k != null && !(s.kind == k && now - s.since < k.stroke * 2 / 3)) { s.kind = k; s.loop = false; s.since = now; s.all = 0; s.thing = i.copy(); arm(s, p, h); sound(mc, p, k, 0, 0); continue; } }
            if (s.kind == null || s.loop) { ItemStack i = p.getMainHandItem(); if (i.is(Mines.DETECTOR)) { if (s.kind == null) { s.kind = Handwork.Kind.SWEEP; s.loop = true; s.since = now; s.all = 0; arm(s, p, InteractionHand.MAIN_HAND); } s.thing = i; } else { s.kind = null; s.loop = false; } }
            if (s.kind == null && !p.getMainHandItem().isEmpty()) { s.thing = p.getMainHandItem().copy(); s.off = false; s.since = now; }                             // the last thing of a stack is gone from the hand before the arm has moved
        }
    }
    private static void arm(State s, AbstractClientPlayer p, InteractionHand h) { s.off = h == InteractionHand.OFF_HAND; s.left = (p.getMainArm() == HumanoidArm.LEFT) != s.off; }
    private static boolean mine(net.minecraft.core.BlockPos b) { return Minecraft.getInstance().level.getBlockState(b).getBlock() instanceof com.monolith.f35b.block.Army.Mine; }
    private static boolean atMine(Minecraft mc, AbstractClientPlayer p) { return (p == mc.player ? mc.hitResult : p.pick(5, 1, false)) instanceof BlockHitResult q && (mine(q.getBlockPos()) || mine(q.getBlockPos().above())); }

    /** Small noises of the work, for whoever stands near. */
    private static void sound(Minecraft mc, AbstractClientPlayer p, Handwork.Kind k, int t, double all) {
        SoundEvent e = null; float v = 0.35f, h = 1;
        switch (k) {
            case WRAP -> { if (t % 10 == 4) { e = SoundEvents.WOOL_HIT; h = 1.3f; } } case BELT -> { if (t % 9 == 5) { e = SoundEvents.LEAD_TIED; h = 1.4f; v = 0.25f; } } case SPLINT -> { if (t % 14 == 6) { e = SoundEvents.LADDER_HIT; h = 1.2f; } }
            case KIT -> { if (t % 24 == 3) { e = SoundEvents.BUNDLE_REMOVE_ONE; v = 0.6f; } else if (t % 24 == 13) { e = SoundEvents.WOOL_HIT; h = 1.4f; } } case JAB -> { if (t == (int) (all * 0.33)) { e = SoundEvents.TRIPWIRE_CLICK_ON; h = 1.8f; } }
            case PLATE -> { if (t == (int) (all * 0.62)) { e = SoundEvents.ARMOR_EQUIP_IRON.value(); v = 0.6f; } } case SEW -> { if (t % 15 == 4) { e = SoundEvents.WOOL_HIT; h = 1.7f; } } case PIN -> { if (t == 8) { e = SoundEvents.TRIPWIRE_CLICK_OFF; v = 0.6f; h = 1.7f; } }
            case PRESS -> { e = SoundEvents.STONE_BUTTON_CLICK_ON; h = 1.4f; } case CUFF -> { e = SoundEvents.CHAIN_PLACE; h = 1.5f; v = 0.5f; } case POUR -> { e = SoundEvents.BUCKET_EMPTY; h = 0.8f; } default -> { }
        }
        if (e != null) mc.level.playLocalSound(p.getX(), p.getY() + 1.1, p.getZ(), e, SoundSource.PLAYERS, v, h, false);
    }

    private static Handwork.Hands now(State s, float pt) { double t = stood >= 0 ? stood : Minecraft.getInstance().level.getGameTime() - s.since + pt; return s.kind.stroke > 0 && t > s.kind.stroke ? null : Handwork.at(s.kind, Math.max(0, t), s.all, Mth.lerp(pt, s.walkO, s.walk)); }

    // ------------------------------------------------------------------ before one's own eyes
    /** Both hands instead of the one the game would draw; false when they do nothing of ours. */
    public static boolean draw(InteractionHand hand, PoseStack ps, SubmitNodeCollector out, int light) {
        Minecraft mc = Minecraft.getInstance(); var p = mc.player; State s = p == null || mc.level == null ? null : ALL.get(p.getId()); if (s == null || s.kind == null || p.isScoping()) return false; float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false); Handwork.Hands h = now(s, pt); if (h == null) return false;
        if ((hand == InteractionHand.OFF_HAND) != s.off) return true; drawn = mc.level.getGameTime(); int f = s.left ? -1 : 1; Quaternionf qr = frame(h.rf, h.re, h.rr, f), ql = frame(h.lf, h.le, h.lr, f);
        if (h.right) { arm(mc, p, ps, out, light, h.rf, qr, f, !s.left); if (h.item == 1) inFist(mc, p, s.thing, ps, out, light, h.rf, qr, f, h.turn, !s.left); if (h.prop == 1) inFist(mc, p, new ItemStack(Garage.WRENCH), ps, out, light, h.rf, qr, f, new double[3], !s.left); if (h.prop == 2 || h.prop == 3) small(ps, out, light, h.rf, qr, f, h.prop); }
        if (h.left) { arm(mc, p, ps, out, light, h.lf, ql, f, s.left); if (h.item == 2) inFist(mc, p, s.thing, ps, out, light, h.lf, ql, f, h.turn, s.left); if (h.wrapB > h.wrapA) { ps.pushPose(); ps.translate(h.lf[0] * f, h.lf[1], h.lf[2]); ps.mulPose(ql); float r = 2.42f / 16, a = (float) h.wrapA, b = (float) h.wrapB; int c = h.wrap; out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(WHITE), (o, buf) -> box(o, buf, -r, -b, -r, r, -a, r, c, light)); ps.popPose(); } }
        if (h.item == 3) { ps.pushPose(); ps.translate(h.at[0] * f, h.at[1], h.at[2]); turn(ps, h.turn, f); float k = (float) h.size; ps.scale(k, k, k); mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(p, s.thing, ItemDisplayContext.NONE, ps, out, light); ps.popPose(); }
        if (h.pole != null) shovel(ps, out, light, h.pole, f, s.thing); if (h.hose != null) line(ps, out, light, h, f); return true;
    }
    /** The arm's own space in the eyes': its length runs along the forearm to the knuckles, its front looks up. */
    private static Quaternionf frame(double[] f, double[] e, double roll, int m) {
        Vector3f y = new Vector3f((float) (f[0] - e[0]) * m, (float) (f[1] - e[1]), (float) (f[2] - e[2])).normalize(), n = new Vector3f(0, 1, 0.25f); n.sub(new Vector3f(y).mul(n.dot(y))).normalize(); if (roll != 0) n.rotateAxis((float) Math.toRadians(roll * m), y.x, y.y, y.z); Vector3f z = new Vector3f(n).negate(), x = new Vector3f(y).cross(z); return new Quaternionf().setFromNormalized(new Matrix3f(x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z));
    }
    private static void turn(PoseStack ps, double[] t, int m) { ps.mulPose(new Quaternionf().rotationZ((float) Math.toRadians(t[2] * m)).rotateY((float) Math.toRadians(t[1] * m)).rotateX((float) Math.toRadians(t[0]))); }
    /** One's own arm, three of them one behind the other so that the sleeve goes on out of the picture. */
    private static void arm(Minecraft mc, AbstractClientPlayer p, PoseStack ps, SubmitNodeCollector out, int light, double[] f, Quaternionf q, int m, boolean right) {
        AvatarRenderer<AbstractClientPlayer> r = mc.getEntityRenderDispatcher().getPlayerRenderer(p); Identifier skin = p.getSkin().body().texturePath(); int o = right ? 1 : -1;
        for (int k = 0; k < 3; k++) { ps.pushPose(); ps.translate(f[0] * m, f[1], f[2]); ps.mulPose(q); if (k > 0) { ps.translate(0, -k * 0.5f, 0); ps.scale(0.985f - 0.01f * k, 1, 0.985f - 0.01f * k); } ps.translate(o / 16f, -10 / 16f, 0); ps.mulPose(new Quaternionf().rotationZ(-0.1f * o)); ps.translate(o * 5 / 16f, -2 / 16f, 0); if (right) r.renderRightHand(ps, out, light, skin, p.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE)); else r.renderLeftHand(ps, out, light, skin, p.isModelPartShown(PlayerModelPart.LEFT_SLEEVE)); ps.popPose(); }
    }
    /** A thing in a fist lies as it does in the hand of a man one looks at. */
    private static void inFist(Minecraft mc, AbstractClientPlayer p, ItemStack i, PoseStack ps, SubmitNodeCollector out, int light, double[] f, Quaternionf q, int m, double[] turn, boolean right) {
        ps.pushPose(); ps.translate(f[0] * m, f[1], f[2]); ps.mulPose(q); ps.mulPose(new Quaternionf().rotationX((float) -Math.PI / 2)); ps.mulPose(new Quaternionf().rotationY((float) Math.PI)); ps.translate(0, 0.125f, 0); if (turn[0] != 0 || turn[1] != 0 || turn[2] != 0) { ps.translate(0, -0.125f, 0.094f); turn(ps, turn, m); ps.translate(0, 0.125f, -0.094f); }
        mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(p, i, right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, ps, out, light); ps.popPose();
    }
    private static final Identifier WHITE = MonolithF35B.id("textures/misc/white.png");
    /** A spoon, or a needle with its thread. */
    private static void small(PoseStack ps, SubmitNodeCollector out, int light, double[] f, Quaternionf q, int m, int what) {
        ps.pushPose(); ps.translate(f[0] * m, f[1], f[2]); ps.mulPose(q); out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(WHITE), (o, b) -> { if (what == 2) { box(o, b, -0.014f, -0.03f, -0.10f, 0.014f, 0.17f, -0.085f, 0xB9C0C6, light); box(o, b, -0.04f, 0.16f, -0.115f, 0.04f, 0.27f, -0.08f, 0xC9D0D6, light); } else { box(o, b, -0.007f, -0.02f, -0.02f, 0.007f, 0.15f, -0.006f, 0xD6DCE2, light); box(o, b, -0.004f, -0.02f, -0.20f, 0.004f, -0.012f, -0.01f, 0x3C4A2A, light); } }); ps.popPose();
    }
    /** A shovel from its handle to its edge, the blade in the colour of what it is made of. */
    private static void shovel(PoseStack ps, SubmitNodeCollector out, int light, double[] a, int m, ItemStack i) {
        float dx = (float) (a[3] - a[0]) * m, dy = (float) (a[4] - a[1]), dz = (float) (a[5] - a[2]), len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz); String n = BuiltInRegistries.ITEM.getKey(i.getItem()).getPath();
        int c = n.startsWith("wooden") ? 0x8A6A3C : n.startsWith("stone") ? 0x8C8C8C : n.startsWith("copper") ? 0xD07A54 : n.startsWith("golden") ? 0xF0CF4A : n.startsWith("diamond") ? 0x5FE0D2 : n.startsWith("netherite") ? 0x4C444A : 0xD2D6D8, d = (c >> 1 & 0x7F7F7F) + (c >> 2 & 0x3F3F3F);
        Vector3f y = new Vector3f(dx, dy, dz).normalize(), z = new Vector3f(0, 1, 0); z.sub(new Vector3f(y).mul(z.dot(y))).normalize(); Vector3f x = new Vector3f(y).cross(z);
        ps.pushPose(); ps.translate(a[0] * m, a[1], a[2]); ps.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z))); out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(WHITE), (o, b) -> {
            box(o, b, -0.024f, 0, -0.024f, 0.024f, len - 0.34f, 0.024f, 0x7A5A33, light); box(o, b, -0.09f, -0.03f, -0.026f, 0.09f, 0.022f, 0.026f, 0x5E4426, light); box(o, b, -0.038f, len - 0.42f, -0.038f, 0.038f, len - 0.28f, 0.038f, d, light);
            box(o, b, -0.15f, len - 0.34f, -0.016f, 0.15f, len - 0.09f, 0.016f, c, light); box(o, b, -0.11f, len - 0.09f, -0.014f, 0.11f, len - 0.03f, 0.014f, c, light); box(o, b, -0.06f, len - 0.03f, -0.012f, 0.06f, len, 0.012f, c, light); box(o, b, -0.022f, len - 0.32f, 0.016f, 0.022f, len - 0.12f, 0.030f, d, light); box(o, b, -0.15f, len - 0.345f, 0.016f, 0.15f, len - 0.325f, 0.030f, d, light); }); ps.popPose();
    }
    /** A tube that hangs a little, and what is at the end of it. */
    private static void line(PoseStack ps, SubmitNodeCollector out, int light, Handwork.Hands h, int m) {
        int n = 12; float[][] c = new float[n + 1][]; for (int i = 0; i <= n; i++) { double k = i / (double) n, sag = 0.14 * Math.sin(k * Math.PI); c[i] = new float[]{(float) Mth.lerp(k, h.from[0], h.hose[0]) * m, (float) (Mth.lerp(k, h.from[1], h.hose[1]) - sag), (float) Mth.lerp(k, h.from[2], h.hose[2])}; } float r = h.prop == 0 ? 0.008f : 0.018f; int col = h.hoseColour, prop = h.prop; float ex = (float) h.hose[0] * m, ey = (float) h.hose[1], ez = (float) h.hose[2];
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(WHITE), (o, b) -> {
            for (int i = 0; i < n; i++) { float[] a = c[i], z = c[i + 1]; quad(o, b, a[0], a[1] - r, a[2], z[0], z[1] - r, z[2], z[0], z[1] + r, z[2], a[0], a[1] + r, a[2], col, light, 0, 0, 1); quad(o, b, a[0] - r, a[1], a[2] - r, z[0] - r, z[1], z[2] - r, z[0] + r, z[1], z[2] + r, a[0] + r, a[1], a[2] + r, col, light, 0, 1, 0); }
            if (prop == 4) { box(o, b, ex - 0.03f, ey - 0.03f, ez - 0.12f, ex + 0.03f, ey + 0.03f, ez + 0.08f, 0x1C1E21, light); box(o, b, ex - 0.055f, ey - 0.055f, ez - 0.26f, ex + 0.055f, ey + 0.055f, ez - 0.12f, 0x26292D, light); }
            if (prop == 5) { box(o, b, ex - 0.022f, ey - 0.022f, ez - 0.20f, ex + 0.022f, ey + 0.022f, ez + 0.05f, 0xA9B0B6, light); box(o, b, ex - 0.034f, ey - 0.034f, ez - 0.04f, ex + 0.034f, ey + 0.034f, ez + 0.05f, 0xB8342C, light); }
        });
    }
    private static void box(PoseStack.Pose o, VertexConsumer b, float x0, float y0, float z0, float x1, float y1, float z1, int c, int light) {
        quad(o, b, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, c, light, 0, 0, 1); quad(o, b, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, c, light, 0, 0, -1); quad(o, b, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, c, light, 1, 0, 0); quad(o, b, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, c, light, -1, 0, 0); quad(o, b, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, c, light, 0, 1, 0); quad(o, b, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, c, light, 0, -1, 0);
    }
    private static void quad(PoseStack.Pose o, VertexConsumer b, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int c, int light, float nx, float ny, float nz) { v(o, b, ax, ay, az, 0, 0, c, light, nx, ny, nz); v(o, b, bx, by, bz, 1, 0, c, light, nx, ny, nz); v(o, b, cx, cy, cz, 1, 1, c, light, nx, ny, nz); v(o, b, dx, dy, dz, 0, 1, c, light, nx, ny, nz); }
    private static void v(PoseStack.Pose o, VertexConsumer b, float x, float y, float z, float u, float w, int c, int light, float nx, float ny, float nz) { b.addVertex(o, x, y, z).setColor(0xFF000000 | c).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(o, nx, ny, nz); }

    // ------------------------------------------------------------------ on a body one looks at
    static void fill(net.minecraft.world.entity.Entity e, ActClient.Mien q, float pt) { State s = ALL.get(e.getId()); if (s == null || s.kind == null) return; q.hands = now(s, pt); q.lefty = s.left; double t = stood >= 0 ? stood : e.level().getGameTime() - s.since + pt; q.handsK = (float) (Handwork.s(t, 0, 5) * (s.kind.stroke > 0 ? 1 - Handwork.s(t, s.kind.stroke - 4, s.kind.stroke) : s.all > 0 && s.all < 2000 ? 1 - Handwork.s(t, s.all - 4, s.all) : 1)); }
    static boolean busy(net.minecraft.world.entity.Entity e) { State s = ALL.get(e.getId()); return s != null && s.kind != null; }
    /** The thing is drawn in the other hand than the one that holds it for the game: a case on the left arm while the right one is in it. */
    public static boolean other(ActClient.Mien q) { return q != null && q.hands != null && q.handsK > 0.3f && q.hands.left && (q.hands.item == 2 || q.hands.prop == 2 || q.hands.prop == 3 || q.hands.prop == 1 || q.hands.prop == 5); }

    /** From his shoulders the same hands point where they were before his eyes, a little lower and nearer. */
    static void pose(HumanoidModel<?> m, ActClient.Mien q) {
        Handwork.Hands h = q.hands; float k = q.handsK; ModelPart r = q.lefty ? m.leftArm : m.rightArm, l = q.lefty ? m.rightArm : m.leftArm; int f = q.lefty ? -1 : 1; m.body.xRot += (float) h.lean * k * 0.7f; m.body.yRot += (float) h.twist * f * k;
        if (h.right) point(r, h.seen != null ? h.seen : h.rf, f, k); if (h.left) point(l, h.lf, f, k); m.head.xRot += (float) h.down * k * 0.8f; m.head.yRot += (float) h.aside * f * k * 0.8f;
    }
    private static void point(ModelPart a, double[] p, int f, float k) {
        double x = -p[0] * f * 16 * 1.15 - a.x, y = 1.2 - (p[1] - Handwork.UP) * 16 - a.y, z = (p[2] + 0.36) * 16 - a.z, d = Math.sqrt(x * x + y * y + z * z); if (d < 1) return; float ax = -(float) Math.acos(Mth.clamp(y / d, -1, 1)), ay = (float) Mth.atan2(-x, -z); a.xRot = Mth.lerp(k, a.xRot, ax); a.yRot = Mth.lerp(k, a.yRot, ay); a.zRot = Mth.lerp(k, a.zRot, 0);
    }
}
