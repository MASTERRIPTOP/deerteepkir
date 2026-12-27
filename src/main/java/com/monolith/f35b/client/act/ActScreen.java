package com.monolith.f35b.client.act;

import com.monolith.f35b.act.Acts;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Every drill, pose and gesture as a button, for whoever plays on a phone and would rather not type. Four columns, one for each kind. */
public final class ActScreen extends Screen {
    private static final String[] HEAD = {"act.monolith_f35b.group_drill", "act.monolith_f35b.group_fight", "act.monolith_f35b.group_signs", "act.monolith_f35b.group_more"};
    private final Screen back; private int x0, cw;
    public ActScreen(Screen back) { super(Component.translatable("act.monolith_f35b.title")); this.back = back; }

    @Override
    protected void init() {
        cw = Math.min(150, (width - 8) / 4); x0 = (width - cw * 4) / 2;
        int y0 = 20, rh = Math.max(13, Math.min(20, (height - y0 - 22) / 10)); int[] row = new int[4];
        for (Acts.Act a : Acts.ALL) {
            int g = a.group(), r = row[g]++;
            addRenderableWidget(Button.builder(Component.translatable("act.monolith_f35b.name." + a.id()), b -> { if (minecraft.player != null) minecraft.player.connection.sendCommand("anim " + a.id()); minecraft.setScreen(null); }).bounds(x0 + g * cw + 1, y0 + r * rh, cw - 2, rh - 1).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("act.monolith_f35b.stop"), b -> { if (minecraft.player != null) minecraft.player.connection.sendCommand("anim stop"); minecraft.setScreen(null); }).bounds(width / 2 - 102, height - 20, 100, 17).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose()).bounds(width / 2 + 2, height - 20, 100, 17).build());
    }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        for (int i = 0; i < 4; i++) g.drawCenteredString(font, Component.translatable(HEAD[i]), x0 + i * cw + cw / 2, 7, 0xFFE8F0EC);
    }
    @Override public void onClose() { minecraft.setScreen(back); }
    @Override public boolean isPauseScreen() { return false; }
}
