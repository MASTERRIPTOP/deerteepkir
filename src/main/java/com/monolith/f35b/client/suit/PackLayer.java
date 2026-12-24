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

/** The pack on the back of whoever carries one. */
public class PackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    /** Which pack, on the render state; null: none. */
    public interface Packed { String monolith$pack(); void monolith$pack(String nation); com.monolith.f35b.suit.Look monolith$look(); void monolith$look(com.monolith.f35b.suit.Look l); }
    public PackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> r) { super(r); }

    @Override
    public void submit(PoseStack ps, SubmitNodeCollector out, int light, AvatarRenderState s, float yaw, float pitch) {
        String n = ((Packed) s).monolith$pack();
        if (n == null || s.isInvisible || s.isPassenger || s.isSpectator || ((Crew.Posed) s).monolith$pose() != null) return;
        var chest = s.chestEquipment; Gear g = Gear.of(chest);
        if (g != null && !g.vest() || chest.has(DataComponents.GLIDER)) return;                   // a full suit has a back of its own, wings need theirs free
        GearRenderer.pack(n, ps, out, light, getParentModel().body, g != null ? 2.1f / 16 : chest.isEmpty() ? .02f : 1.05f / 16, ((Packed) s).monolith$look());
    }
}
