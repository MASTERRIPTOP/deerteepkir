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
        Worn w = ((Worn.Has) s).monolith$worn(); if (s.isSpectator) return; GearRenderer.on(getParentModel()); Wounds.draw(s, getParentModel(), ps, out, light);
        Dress.exo(s, getParentModel(), ps, out, light); if (w != null) Dress.draw(w, s, getParentModel(), ps, out, light); Dress.radio(s, getParentModel(), ps, out, light);
        if (w != null && w.kit() != 0 && !s.isPassenger && ((Crew.Posed) s).monolith$pose() == null) { Gear worn = Gear.of(s.chestEquipment); com.monolith.f35b.client.kit.KitDraw.draw(w.kit(), s, getParentModel(), ps, out, light, worn != null ? Math.max(1.2f, GearRenderer.deep(s.chestEquipment).rear() - 1.9f) / 16 : s.chestEquipment.isEmpty() ? .02f : 1.05f / 16); }
        if (w != null && (w.kit() & (com.monolith.f35b.kit.Kit.RIG | com.monolith.f35b.kit.Kit.BREATH | com.monolith.f35b.kit.Kit.CANOPY)) != 0) return;      // the rig or the tank has the back: the pack is under it
        Crew.Pose seat = ((Crew.Posed) s).monolith$pose(); if (w == null || w.pack() == null || s.isInvisible || seat != null && (!seat.free() || seat.headless())) return;           // where there is a back to the seat there is no room for it
        var chest = s.chestEquipment; Gear g = Gear.of(chest); if (chest.has(DataComponents.GLIDER) || g != null && g.flight) return;                                                    // wings and jets need their back free
        GearRenderer.pack(w, s, ps, out, light, getParentModel().body, GearRenderer.deep(chest));
    }
}
