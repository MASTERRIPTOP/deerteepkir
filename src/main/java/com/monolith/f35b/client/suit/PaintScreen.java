package com.monolith.f35b.client.suit;

import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.suit.Livery;
import com.monolith.f35b.suit.Look;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/** The paint shop for what one is driving: a strip along the lower edge, the vehicle itself is the picture. */
public class PaintScreen extends Screen {
    private static final int W = 384, CELL = 18, HIGH = 13;
    private final Entity v;
    private final CameraType before;
    private final boolean gui, still;
    private final float yaw, pitch;
    private int age;
    /** The view as it was, given back a few ticks after closing: a tank turns the head of its driver itself when the camera changes, and must be done with that first. */
    private static int wait; private static float yawBack, pitchBack;
    static void after(net.minecraft.client.player.LocalPlayer p) { if (wait > 0 && --wait == 0 && p.isPassenger()) { p.setYRot(yawBack); p.setXRot(pitchBack); } }
    private String flag, camo;

    public PaintScreen(Entity v) {
        super(t("paint")); this.v = v; Livery l = v.getAttachedOrElse(Livery.TYPE, new Livery(Look.NONE, "")); flag = l.flag(); camo = l.camo();
        var o = Minecraft.getInstance().options; before = o.getCameraType(); o.setCameraType(CameraType.THIRD_PERSON_BACK); gui = o.hideGui; o.hideGui = true;                       // no instruments over the picture
        var p = Minecraft.getInstance().player; yaw = p.getYRot(); pitch = p.getXRot(); still = v.position().distanceToSqr(v.xo, v.yo, v.zo) < 1e-4;
        wait = 0;
    }
    private static Component t(String k, Object... a) { return Component.translatable("look.monolith_f35b." + k, a); }
    public void choose(String f, String c) { flag = f; camo = c; ClientPlayNetworking.send(new ModNetwork.PaintPick(v.getId(), f, c)); rebuildWidgets(); }
    private int left() { return Math.max(2, (width - W) / 2); }
    private int top() { return height - 66; }

    @Override
    protected void init() {
        int x = left() + 4, y = top() + 18;
        for (int i = 0; i <= Look.FLAGS.size(); i++) {
            String f = i == Look.FLAGS.size() ? Look.CUSTOM : Look.FLAGS.get(i);
            Button b = Button.builder(Component.empty(), q -> choose(f, camo)).bounds(x + i % 11 * CELL, y + i / 11 * HIGH, CELL, HIGH).tooltip(Tooltip.create(t("flag_" + f))).build();
            b.active = !f.equals(Look.CUSTOM) || minecraft.player.hasAttached(Look.BANNER); addRenderableWidget(b);
        }
        int r = x + 11 * CELL + 6, n = Look.CAMOS.size(), k = Look.CAMOS.indexOf(camo);
        put(r, y, 20, Component.literal("<"), () -> choose(flag, Look.CAMOS.get((k + n - 1) % n))); put(r + 150, y, 20, Component.literal(">"), () -> choose(flag, Look.CAMOS.get((k + 1) % n)));
        put(r, y + 21, 84, t("flag_none"), () -> choose(Look.NONE, camo)); put(r + 86, y + 21, 84, t("done"), this::onClose);
    }
    private void put(int x, int y, int w, Component c, Runnable r) { addRenderableWidget(Button.builder(c, b -> r.run()).bounds(x, y, w, 19).build()); }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(left(), top(), left() + W, height - 2, 0xB0101312); }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = left() + 4, y = top() + 18, r = x + 11 * CELL + 6;
        g.drawString(font, title.copy().append(": ").append(v.getDisplayName()), x, top() + 5, 0xFFE8E4D0); if (Liveries.busy()) g.drawString(font, t("drying"), r, top() + 5, 0xFFF0C04A);
        for (int i = 0; i <= Look.FLAGS.size(); i++) {
            int fx = x + i % 11 * CELL, fy = y + i / 11 * HIGH; boolean own = i == Look.FLAGS.size();
            if ((own ? Look.CUSTOM : Look.FLAGS.get(i)).equals(flag)) g.fill(fx, fy, fx + CELL, fy + HIGH, 0xFFF0C04A);
            if (!own) g.blit(RenderPipelines.GUI_TEXTURED, Marks.SHEET, fx + 2, fy + 2, i % 8 * 12 + 1f, Marks.v(i) + 1f, CELL - 4, HIGH - 4, 10, Marks.ROWS[i], Marks.SW, Marks.SH);
            else { var pic = Chevrons.texture(minecraft.player.getAttached(Look.BANNER)); if (pic != null) g.blit(RenderPipelines.GUI_TEXTURED, pic, fx + 2, fy + 2, 0f, 0f, CELL - 4, HIGH - 4, CELL - 4, HIGH - 4); }
        }
        g.fill(r + 21, y, r + 149, y + 19, 0x90000000); g.drawCenteredString(font, t("camo_" + (camo.isEmpty() ? "factory" : camo)), r + 85, y + 6, 0xFFFFFFFF);
    }
    @Override public void tick() {
        if (++age == 4 && still) { minecraft.player.setYRot(yaw + 118); minecraft.player.setXRot(14); }         // standing: from the side, where the flag is; on the move the view belongs to the driver
        if (v.isRemoved() || minecraft.player == null || minecraft.player.getVehicle() != v) onClose(); }
    /** Pull at the picture to walk round it. */
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e, double dx, double dy) {
        if (e.y() > top() || !still) return super.mouseDragged(e, dx, dy);
        minecraft.player.setYRot(minecraft.player.getYRot() + (float) dx); minecraft.player.setXRot(Math.max(-20, Math.min(70, minecraft.player.getXRot() + (float) dy * .6f))); return true;
    }
    @Override public void removed() { var m = Minecraft.getInstance(); m.options.setCameraType(before); m.options.hideGui = gui; if (still) { wait = 4; yawBack = yaw; pitchBack = pitch; } }
    @Override public boolean isPauseScreen() { return false; }
}
