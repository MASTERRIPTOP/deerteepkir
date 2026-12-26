package com.monolith.f35b.client.suit;

import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.suit.Gears;
import com.monolith.f35b.suit.Look;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import java.util.function.IntFunction;

/** "My soldier": the country first, then camouflage, rank, armband and where the flag goes. Every click is worn at once. */
public class LookScreen extends Screen {
    /** Comes up by itself until the choice has been made once; the test run answers for itself. */
    public static boolean ask = true;
    private static final int W = 316, H = 196, CELL = 18, HIGH = 13;
    private Look look;
    private boolean sent;

    public LookScreen() { super(t("title")); Look l = Minecraft.getInstance().player.getAttached(Look.TYPE); sent = l != null; look = l == null ? Look.PLAIN : l; }
    private static Component t(String k, Object... a) { return Component.translatable("look.monolith_f35b." + k, a); }
    public Look look() { return look; }
    public void choose(Look l) { look = l; sent = true; ClientPlayNetworking.send(new ModNetwork.LookPick(l)); rebuildWidgets(); }

    private int left() { return (width - W) / 2; }
    private int top() { return Math.max(2, (height - H) / 2); }

    @Override
    protected void init() {
        int x = left() + 112, y = top() + 26;
        for (int i = 0; i < Look.FLAGS.size(); i++) {
            String f = Look.FLAGS.get(i);
            addRenderableWidget(Button.builder(Component.empty(), b -> choose(look.flag(f))).bounds(x + i % 11 * CELL, y + i / 11 * HIGH, CELL, HIGH).tooltip(Tooltip.create(t("flag_" + f))).build());
        }
        addRenderableWidget(Button.builder(Component.empty(), b -> { if (minecraft.player.hasAttached(Look.BANNER)) choose(look.flag(Look.CUSTOM)); else draw(); }).bounds(x + 10 * CELL, y + 2 * HIGH, CELL, HIGH).tooltip(Tooltip.create(t("flag_custom"))).build());
        cycle(x, y + 42, Look.CAMOS.indexOf(look.camo()), Look.CAMOS.size(), i -> look.camo(Look.CAMOS.get(i)));
        if (boss()) put(x + 112, y + 82, 87, t("ranks"), () -> ClientPlayNetworking.send(new ModNetwork.SuitAct(Gears.ROSTER)));
        cycle(x, y + 62, look.band(), Look.BANDS + 1, i -> look.band(i));
        String[] at = {"shoulders", "chest", "back"};
        for (int i = 0; i < 2; i++) { int bit = 1 << i; put(x + i * 67, y + 102, 65, t((look.places() & bit) != 0 ? "on" : "off", t(at[i])), () -> choose(look.places(look.places() ^ bit))); }
        boolean own = minecraft.player.hasAttached(Look.CHEVRON); int p = look.places(), b = p & ~12;                       // the back: flag, own chevron, nothing
        put(x + 134, y + 102, 65, t((p & 12) == 0 ? "off" : "on", t(own && (p & 8) != 0 ? "back_own" : "back")), () -> choose(look.places((p & 12) == 0 ? b | 4 : own && (p & 8) == 0 ? b | 12 : b)));
        put(x, y + 122, 65, t(look.flag().equals(Look.NONE) ? "flag_back" : "flag_none"), () -> choose(look.flag(look.flag().equals(Look.NONE) ? "" : Look.NONE)));
        put(x + 134, y + 122, 65, t("flag_draw"), this::draw);
        if (minecraft.player.hasInfiniteMaterials()) put(x + 67, y + 122, 65, t("dress"), () -> { choose(look); ClientPlayNetworking.send(new ModNetwork.SuitAct(Gears.DRESS)); });
        put(x, y + 146, 99, t("chevron_open"), () -> { if (!sent) choose(look); minecraft.setScreen(new ChevronScreen(this)); });
        put(x + 101, y + 146, 98, t("done"), this::onClose);
    }
    /** On the way back the choice is the own flag, if there is one now. */
    private void draw() { if (!sent) choose(look); minecraft.setScreen(ChevronScreen.flag(this, () -> look = look.flag(Look.CUSTOM))); }
    private boolean boss() { return Boolean.TRUE.equals(minecraft.player.getAttached(Look.BOSS)); }
    private void put(int x, int y, int w, Component c, Runnable r) { addRenderableWidget(Button.builder(c, b -> r.run()).bounds(x, y, w, 19).build()); }
    private void cycle(int x, int y, int now, int n, IntFunction<Look> set) { put(x, y, 20, Component.literal("<"), () -> choose(set.apply((now + n - 1) % n))); put(x + 179, y, 20, Component.literal(">"), () -> choose(set.apply((now + 1) % n))); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int l = left(), x = l + 112, y = top() + 26;
        g.drawCenteredString(font, title, l + W / 2, top() + 2, 0xFFE8E4D0);
        g.drawCenteredString(font, sent ? t("flag_now", look.flag().isEmpty() ? t("flag_own") : look.flag().equals(Look.NONE) ? t("flag_none") : t("flag_" + look.flag())) : t("first"), l + W / 2, top() + 14, sent ? 0xFFB8B8A8 : 0xFFF0C04A);
        for (int i = 0; i <= Look.FLAGS.size(); i++) {
            int fx = x + i % 11 * CELL, fy = y + i / 11 * HIGH; boolean own = i == Look.FLAGS.size();
            if ((own ? Look.CUSTOM : Look.FLAGS.get(i)).equals(look.flag())) g.fill(fx, fy, fx + CELL, fy + HIGH, 0xFFF0C04A);
            if (!own) g.blit(RenderPipelines.GUI_TEXTURED, Marks.SHEET, fx + 2, fy + 2, i % 8 * 12 + 1f, Marks.v(i) + 1f, CELL - 4, HIGH - 4, 10, Marks.ROWS[i], Marks.SW, Marks.SH);
            else { var pic = Chevrons.texture(minecraft.player.getAttached(Look.BANNER)); if (pic != null) g.blit(RenderPipelines.GUI_TEXTURED, pic, fx + 2, fy + 2, 0f, 0f, CELL - 4, HIGH - 4, CELL - 4, HIGH - 4); else g.drawCenteredString(font, "+", fx + CELL / 2, fy + 3, 0xFFF0C04A); }
        }
        row(g, x, y + 42, t("camo", t("camo_" + (look.camo().isEmpty() ? "own" : look.camo()))));
        int r = Look.rank(minecraft.player);                                                         // given by the commander, only shown here
        g.fill(x, y + 82, x + (boss() ? 110 : 199), y + 101, 0x90101312);
        if (r > 0) g.blit(RenderPipelines.GUI_TEXTURED, Marks.SHEET, x + 3, y + 85, (r - 1) * 8f, 24f, 11, 13, 7, 8, Marks.SW, Marks.SH);
        g.drawString(font, boss() ? t("rank_" + r) : t("rank", t("rank_" + r)), x + 19, y + 88, 0xFFFFFFFF);
        row(g, x, y + 62, t("band", t("band_" + look.band())));
        g.fill(l, y, l + 104, y + 165, 0x90101312);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, l + 2, y + 2, l + 102, y + 163, 68, .0625f, mx, my, minecraft.player);
    }
    private void row(GuiGraphics g, int x, int y, Component c) { g.fill(x + 21, y, x + 178, y + 19, 0x90101312); g.drawString(font, c, x + 26, y + 6, 0xFFFFFFFF); }

    /** Closed without a word: the pieces keep their own flags, and nobody asks again. */
    @Override public void onClose() { if (!sent) ClientPlayNetworking.send(new ModNetwork.LookPick(Look.PLAIN)); super.onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
