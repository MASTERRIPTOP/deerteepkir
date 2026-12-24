package com.monolith.f35b.client.suit;

import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.suit.Staff;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The list of the commander: everybody on the server, his rank, and whether his own chevron is allowed. */
public class RosterScreen extends Screen {
    private static final int W = 316, ROWS = 7;
    private final Screen back;
    private List<ModNetwork.Man> men;
    private int page;

    public RosterScreen(Screen back, List<ModNetwork.Man> men) { super(t("roster")); this.back = back; this.men = men; }
    private static Component t(String k, Object... a) { return Component.translatable("look.monolith_f35b." + k, a); }
    /** News from the server. The order stays, so that nobody slips away under the finger. */
    public void update(List<ModNetwork.Man> now) {
        List<ModNetwork.Man> l = new java.util.ArrayList<>();
        for (ModNetwork.Man m : men) for (ModNetwork.Man k : now) if (k.id().equals(m.id())) l.add(k);
        for (ModNetwork.Man k : now) if (l.stream().noneMatch(m -> m.id().equals(k.id()))) l.add(k);
        men = l; rebuildWidgets();
    }
    private int left() { return (width - W) / 2; }
    private int top() { return Math.max(2, (height - 206) / 2) + 20; }
    private int pages() { return Math.max(1, Math.ceilDiv(men.size(), ROWS)); }
    private static void send(ModNetwork.Man m, int what, int n) { ClientPlayNetworking.send(new ModNetwork.StaffOrder(m.id(), what, n)); }

    @Override
    protected void init() {
        page = Math.min(page, pages() - 1);
        for (int i = 0; i < ROWS && page * ROWS + i < men.size(); i++) {
            ModNetwork.Man m = men.get(page * ROWS + i); int y = top() + i * 22, x = left(), n = Look.RANKS + 1;
            put(x + 118, y, 18, Component.literal("<"), () -> send(m, Staff.GIVE_RANK, (m.rank() + n - 1) % n)); put(x + 224, y, 18, Component.literal(">"), () -> send(m, Staff.GIVE_RANK, (m.rank() + 1) % n));
            put(x + 246, y, 70, t(m.barred() ? "off" : "on", t("chevron")), () -> send(m, Staff.BAR_CHEVRON, m.barred() ? 0 : 1)).setTooltip(Tooltip.create(t(m.barred() ? "tip_allow" : "tip_bar")));
        }
        int y = top() + ROWS * 22 + 6;
        if (pages() > 1) { put(left(), y, 30, Component.literal("<"), () -> { page = (page + pages() - 1) % pages(); rebuildWidgets(); }); put(left() + 34, y, 30, Component.literal(">"), () -> { page = (page + 1) % pages(); rebuildWidgets(); }); }
        put(left() + W / 2 - 60, y, 120, t("done"), this::onClose);
    }
    private Button put(int x, int y, int w, Component c, Runnable r) { return addRenderableWidget(Button.builder(c, b -> r.run()).bounds(x, y, w, 19).build()); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, pages() > 1 ? title.copy().append(" " + (page + 1) + "/" + pages()) : title, width / 2, top() - 14, 0xFFE8E4D0);
        for (int i = 0; i < ROWS && page * ROWS + i < men.size(); i++) {
            ModNetwork.Man m = men.get(page * ROWS + i); int y = top() + i * 22, x = left(), f = Look.FLAGS.indexOf(m.flag());
            g.fill(x, y, x + 116, y + 19, 0x90101312); g.fill(x + 137, y, x + 223, y + 19, 0x90101312);
            if (f >= 0) g.blit(RenderPipelines.GUI_TEXTURED, Marks.SHEET, x + 3, y + 9 - Marks.ROWS[f], f % 8 * 12 + 1f, Marks.v(f) + 1f, 20, Marks.ROWS[f] * 2, 10, Marks.ROWS[f], Marks.SW, Marks.SH);
            g.drawString(font, font.plainSubstrByWidth(m.name(), 86), x + 27, y + 6, 0xFFFFFFFF);
            if (m.rank() > 0) g.blit(RenderPipelines.GUI_TEXTURED, Marks.SHEET, x + 139, y + 3, (m.rank() - 1) * 8f, 24f, 11, 13, 7, 8, Marks.SW, Marks.SH);
            g.drawString(font, t("rank_" + m.rank()), x + 153, y + 6, 0xFFFFFFFF);
        }
    }
    @Override public void onClose() { minecraft.setScreen(back); }
    @Override public boolean isPauseScreen() { return false; }
}
