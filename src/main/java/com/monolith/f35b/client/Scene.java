package com.monolith.f35b.client;

import com.monolith.f35b.client.os.Os;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The warlord comes, or falls, and whoever is near sees it through the eye of a film: boots in the smoke, a visor that lights up, the whole man with his men behind him. Any key or tap gives the player his own eyes back. */
public final class Scene extends Screen {
    /** Read by CameraMixin. */
    public static Scene now;
    public static final int COMES = 1, FALLS = 2; private static final int[] LONG = {0, 150, 76};
    private final int kind, id; /** The Warden of the Citadel has the same film with words of his own. */ private final boolean warden; private final Vec3 spot, f, r; private int tick; private boolean hid; public Vec3 eye; public float yaw, pitch;

    public static void play(CompoundTag t) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || now != null || mc.player.isDeadOrDying() || mc.player.getVehicle() != null) return;          // nobody is torn from the controls of a machine
        if (mc.screen == null) mc.setScreen(new Scene(t));
    }
    private Scene(CompoundTag t) {
        super(Component.literal("scene")); kind = Mth.clamp(t.getIntOr("k", COMES), 1, 2); warden = t.getStringOr("who", "").equals("warden"); id = t.getIntOr("id", 0); spot = new Vec3(t.getDoubleOr("x", 0), t.getDoubleOr("y", 0), t.getDoubleOr("z", 0));
        double a = Math.toRadians(t.getFloatOr("yaw", 0)); f = new Vec3(-Math.sin(a), 0, Math.cos(a)); r = new Vec3(-f.z, 0, f.x); look(0);
    }
    private static float ease(float t, float a, float b) { float u = Mth.clamp((t - a) / (b - a), 0, 1); return u * u * (3 - 2 * u); }
    private Vec3 at(double ahead, double side, double up) { return spot.add(f.scale(ahead)).add(r.scale(side)).add(0, up, 0); }
    private Vec3 him(float pt) { Entity e = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(id); return e == null ? spot : e.getPosition(pt); }

    /** Called for every picture. */
    public void look(float pt) {
        float s = tick + pt; Vec3 to, on;
        if (kind == FALLS) { double a = 0.7 + s * 0.016; eye = spot.add(f.scale(Math.cos(a) * 5.2)).add(r.scale(Math.sin(a) * 5.2)).add(0, 1.1 + s * 0.012, 0); to = spot.add(0, 1.25, 0); on = to; }
        else if (s < 62) { Vec3 p = him(pt); eye = at(1.7 + s * 0.010, 1.9 - s * 0.012, 0.32); to = p.add(0, 0.35 + ease(s, 18, 62) * 1.15, 0); on = at(0.6, 0.5, 0.6); }                              // at the height of his boots
        else if (s < 86) { eye = at(2.15 - (s - 62) * 0.010, 0.42 - (s - 62) * 0.012, 1.75 + ease(s, 62, 84) * 0.62); to = him(pt).add(0, 1.9 + ease(s, 62, 80) * 0.5, 0); on = at(0.8, 0.2, 2.2); }        // up to the visor
        else { float k = s - 86; eye = at(8.8 + k * 0.022, -2.9 + k * 0.045, 1.05 + k * 0.004); to = at(0, 0, 1.95); on = to; }                                                                     // all of him, and those behind
        if (minecraft != null && minecraft.level != null && minecraft.player != null) {                                          // not through a wall
            var h = minecraft.level.clip(new ClipContext(on, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, minecraft.player)); if (h.getType() != HitResult.Type.MISS) eye = h.getLocation().add(on.subtract(eye).normalize().scale(0.25));
        }
        Vec3 v = to.subtract(eye); yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z)); pitch = (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
    }

    @Override protected void init() { if (now == null) hid = minecraft.options.hideGui; now = this; minecraft.options.hideGui = true; }
    @Override public void removed() { now = null; minecraft.options.hideGui = hid; }
    @Override public void tick() { if (minecraft.level == null || ++tick >= LONG[kind]) onClose(); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float s = tick + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), in = ease(s, 0, 8) * (1 - ease(s, LONG[kind] - 8, LONG[kind])); int h = (int) (Math.max(20, height / 7.5f) * in); g.fill(0, 0, width, h, 0xFF000000); g.fill(0, height - h, width, height, 0xFF000000);
        float from = kind == COMES ? 92 : 14, k = ease(s, from, from + 7) * (1 - ease(s, LONG[kind] - 10, LONG[kind] - 2)); if (k > 0.02f) {
            String a = warden ? Os.L("ХРАНИТЕЛЬ", "THE WARDEN") : kind == COMES ? Os.L("ВОЕНАЧАЛЬНИК", "THE WARLORD") : Os.L("ВОЕНАЧАЛЬНИК УБИТ", "THE WARLORD IS DEAD"), b = warden ? Os.L("он стережёт Монолит", "he guards the Monolith") : kind == COMES ? Os.L("командир чёрной роты", "commander of the black company") : Os.L("добыча тем, кто его взял", "the spoils to those who took him"); int al = (int) (255 * k) << 24;
            float big = Math.min(4f, width * 0.62f / font.width(a)) * (1 + 0.5f * (1 - ease(s, from, from + 7))); var m = g.pose(); m.pushMatrix(); m.translate(width / 2f, height * 0.62f); m.scale(big, big); int w = font.width(a); g.drawString(font, a, -w / 2 + 1, -3, al, false); g.drawString(font, a, -w / 2, -4, al | (kind == COMES ? 0xE8483C : 0xF0C94A), false); m.popMatrix();
            int y = (int) (height * 0.62f + big * 7); int half = (int) (width * 0.16f * k); g.fill(width / 2 - half, y, width / 2 + half, y + 1, al | 0xE8483C); g.drawCenteredString(font, b, width / 2, y + 6, al | 0xE8ECEA);
        }
        if (s > 20) { String t = Os.L("Нажми, чтобы пропустить", "Tap to skip"); g.drawString(font, t, width - 8 - font.width(t), Math.max(4, h / 2 - 4), 0x80F0F4F0); }
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { if (tick > 20) onClose(); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (tick > 20) onClose(); return true; }
    @Override public void onClose() { if (minecraft.screen == this) minecraft.setScreen(null); }
    @Override public boolean isPauseScreen() { return false; }
}
