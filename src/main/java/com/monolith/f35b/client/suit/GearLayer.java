package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.suit.Gear;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Our armour on somebody whom the game gives none: the soldiers of a garrison. */
public class GearLayer<S extends HumanoidRenderState> extends RenderLayer<S, HumanoidModel<S>> {
    private static final Map<Gear, GearRenderer> BY = new HashMap<>();
    public GearLayer(RenderLayerParent<S, HumanoidModel<S>> r) { super(r); }

    @Override
    @SuppressWarnings("unchecked")
    public void submit(PoseStack ps, SubmitNodeCollector out, int light, S s, float yaw, float pitch) {
        HumanoidModel<HumanoidRenderState> m = (HumanoidModel<HumanoidRenderState>) (HumanoidModel<?>) getParentModel(); GearRenderer.on(m); Wounds.draw(s, m, ps, out, light);
        piece(s.headEquipment, EquipmentSlot.HEAD, ps, out, light, s, m); piece(s.chestEquipment, EquipmentSlot.CHEST, ps, out, light, s, m); piece(s.legsEquipment, EquipmentSlot.LEGS, ps, out, light, s, m); piece(s.feetEquipment, EquipmentSlot.FEET, ps, out, light, s, m);
        Worn w = ((Worn.Has) s).monolith$worn();
        if (w != null && w.pack() != null && !s.isInvisible && !s.isPassenger && ((Crew.Posed) s).monolith$pose() == null) GearRenderer.pack(w, s, ps, out, light, m.body, GearRenderer.deep(s.chestEquipment));
        if (w != null && w.style() != null && !w.style().isEmpty()) Dress.draw(w, s, m, ps, out, light);          // a soldier may wear a hat of the wardrobe too: the general of the trailer does
    }
    private static void piece(ItemStack i, EquipmentSlot at, PoseStack ps, SubmitNodeCollector out, int light, HumanoidRenderState s, HumanoidModel<HumanoidRenderState> m) {
        Gear g = Gear.of(i); if (g != null) BY.computeIfAbsent(g, GearRenderer::new).render(ps, out, i, s, at, light, m);
    }
}
