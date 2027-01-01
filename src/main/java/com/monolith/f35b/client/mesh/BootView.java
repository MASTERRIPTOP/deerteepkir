package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Trunks;
import com.monolith.f35b.physics.Boots;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/** What lies in the boot of a car once the lid is up, and who. */
public final class BootView {
    /** The lids, whatever they are called. */
    static final java.util.Set<String> LIDS = java.util.Set.of("tailgate", "boot", "gate_l", "gate_r");
    /** From here on nobody makes out what lies there. */
    private static final double FAR = 40 * 40;

    public final ItemStackRenderState[] item = new ItemStackRenderState[Trunks.SHOWN];
    private final boolean[] block = new boolean[Trunks.SHOWN];
    private final int[] pile = new int[Trunks.SHOWN];
    private double[][] at;
    private int n;
    private Crew.Rider man;
    private Boots.Boot boot;
    BootView() { for (int i = 0; i < item.length; i++) item[i] = new ItemStackRenderState(); }

    void read(PickupEntity e, Quaternionf q, float gate, ItemModelResolver models, float pt) {
        n = 0; man = null; boot = Boots.of(e.spec.id);
        if (boot == null || !boot.open() && gate <= 0.01f) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.gameRenderer.getMainCamera().position().distanceToSqr(e.position()) > FAR * com.monolith.f35b.client.Sight.fov) return;
        for (int i = 0; i < Trunks.SHOWN; i++) {
            ItemStack s = e.goods(i); if (s.isEmpty()) continue;
            models.updateForNonLiving(item[n], s, ItemDisplayContext.GROUND, e);
            block[n] = s.getItem() instanceof BlockItem; pile[n] = Math.min(3, 1 + (s.getCount() - 1) * 3 / Math.max(3, s.getMaxStackSize())); n++;
        }
        at = Boots.places(boot, n);
        double tall = Boots.tall(e.spec.id); for (int i = 0; i < n; i++) if (block[i]) pile[i] = Math.max(1, Math.min(pile[i], (int) Math.floor((tall + .04) / (.3125 * at[i][3]))));
        Entity p = e.stowed();
        if (p != null && boot.man() != null && !Crew.own(p)) {
            float k = (float) boot.man()[3];
            Crew.Rider r = Crew.one(p, q, new Vector3f(0, 1.62f * k, 0), 0, k, null, null, null, new float[]{24, 6 + 3 * Mth.sin((p.tickCount + pt) * 0.06f)}, false, false, true, pt);
            if (r != null) man = new Crew.Rider(r.state(), new Vector3f(), 0, k, null, 0, 0, r.light());
        }
    }

    /** ps: at the origin of the model of the car. */
    void draw(PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, int light) {
        for (int i = 0; i < n; i++) {
            double[] c = at[i]; float k = (float) c[3];
            for (int j = 0; j < pile[i]; j++) {                                                     // a full stack is a pile of three
                ps.pushPose();
                float turn = 0.7f * Mth.sin(i * 2.7f + 0.4f) + j * 0.5f;
                ps.translate((float) c[0] + 0.05f * j * k * Mth.sin(i + j * 2f), (float) c[1] + (block[i] ? 0 : 0.03f * j) * k, (float) c[2] + 0.05f * j * k * Mth.cos(i + j * 2f));
                if (block[i]) { ps.translate(0, j * 0.25f * 1.25f * k - 0.1f * k, 0); ps.mulPose(new Quaternionf().rotateY(turn * 0.35f)); ps.scale(1.25f * k, 1.25f * k, 1.25f * k); }
                else { ps.translate(0, 0.025f, 0); ps.mulPose(new Quaternionf().rotateY(turn).rotateX(Mth.HALF_PI)); ps.scale(1.05f * k, 1.05f * k, 1.05f * k); }
                item[i].submit(ps, out, light, OverlayTexture.NO_OVERLAY, 0);
                ps.popPose();
            }
        }
        if (man == null) return;
        double[] m = boot.man(); float k = (float) m[3], half = 0.94f * k;
        ps.pushPose();
        ps.translate((float) m[0], (float) m[1] + 0.15f * k, (float) m[2]);
        if (m[4] == 0) ps.mulPose(new Quaternionf().rotateY(-Mth.HALF_PI));
        ps.mulPose(new Quaternionf().rotateX(Mth.HALF_PI).rotateY(0.45f));                          // on his back, half turned to the side
        ps.translate(0, -half, 0);
        Crew.draw(List.of(man), ps, out, cam);
        ps.popPose();
    }

    /** A lid at its hinge: up, down, aside, or rolled away under the roof. t: 0 shut .. 1 wide open. */
    static void lid(PoseStack ps, ObjMesh.Part p, float t) {
        if (t < 1e-4f) return;
        if (p.roll) { ps.translate(0, p.pivot.y, 0); ps.scale(1, 1 - 0.93f * t, 1); ps.translate(0, -p.pivot.y, 0); return; }
        ps.translate(p.pivot.x, p.pivot.y, p.pivot.z);
        ps.mulPose(new Quaternionf().rotateAxis((p.open == 0 ? 1.52f : p.open) * t, p.axis.x, p.axis.y, p.axis.z));
        ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z);
    }
}
