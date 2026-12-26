package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.suit.Gear;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;

/** The pack on the back of whoever carries one, his accessories and the frame of his exoskeleton. */
public class PackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public PackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> r) { super(r); }

    @Override
    public void submit(PoseStack ps, SubmitNodeCollector out, int light, AvatarRenderState s, float yaw, float pitch) {
        Worn w = ((Worn.Has) s).monolith$worn(); if (s.isSpectator) return;
        Dress.exo(s, getParentModel(), ps, out, light); if (w != null) Dress.draw(w, s, getParentModel(), ps, out, light);
        if (w != null && w.kit() != 0 && !s.isPassenger && ((Crew.Posed) s).monolith$pose() == null) { Gear worn = Gear.of(s.chestEquipment); com.monolith.f35b.client.kit.KitDraw.draw(w.kit(), s, getParentModel(), ps, out, light, worn != null ? 2.1f / 16 : s.chestEquipment.isEmpty() ? .02f : 1.05f / 16); }
        if (w != null && (w.kit() & (com.monolith.f35b.kit.Kit.RIG | com.monolith.f35b.kit.Kit.BREATH | com.monolith.f35b.kit.Kit.CANOPY)) != 0) return;      // the rig or the tank has the back: the pack is under it
        if (w == null || w.pack() == null || s.isInvisible || s.isPassenger || s.isSpectator || ((Crew.Posed) s).monolith$pose() != null) return;
        var chest = s.chestEquipment; Gear g = Gear.of(chest);
        if (g != null && !g.vest() || chest.has(DataComponents.GLIDER) || com.monolith.f35b.suit.Exo.of(chest).body() != null) return;                   // a full suit has a back of its own, wings need theirs free
        GearRenderer.pack(w, ps, out, light, getParentModel().body, g != null ? 2.1f / 16 : chest.isEmpty() ? .02f : 1.05f / 16);
    }
}
