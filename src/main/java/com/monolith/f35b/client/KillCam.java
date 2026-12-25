package com.monolith.f35b.client;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.os.Os;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The last seconds once more, from behind the round that did it: who, with what, from how far. Any key or tap skips it. */
public final class KillCam extends Screen {
    /** Read by CameraMixin. */
    public static KillCam now;
    private static final int FLY = 46, STAY = 44;
    private static CompoundTag next; private static int wait;
    private final CompoundTag t; private final List<Vec3> way = new ArrayList<>(); private final double[] far; private final Vec3 at;
    private int tick; private boolean hid; public Vec3 eye; public float yaw, pitch;

    /** From the server, a moment after the end. */
    public static void play(CompoundTag t) { next = t; wait = 14; }
    /** Every tick of the client. */
    public static void tick(Minecraft mc) {
        if (next == null || --wait > 0) return; CompoundTag t = next; next = null;
        if (mc.level == null || mc.player == null || now != null) return;
        if (mc.screen == null || mc.screen instanceof DeathScreen) mc.setScreen(new KillCam(t));
    }

    private KillCam(CompoundTag t) {
        super(Component.literal("replay")); this.t = t; at = new Vec3(t.getDoubleOr("x", 0), t.getDoubleOr("y", 0), t.getDoubleOr("z", 0)); int[] w = t.getIntArray("w").orElse(new int[0]);
        for (int i = 0; i + 2 < w.length; i += 3) way.add(at.add(w[i] / 16.0, w[i + 1] / 16.0, w[i + 2] / 16.0));
        if (way.isEmpty()) way.add(at.add(0, 3, 8)); if (way.size() == 1) way.add(at);
        far = new double[way.size()]; for (int i = 1; i < far.length; i++) far[i] = far[i - 1] + way.get(i).distanceTo(way.get(i - 1)); look(0);
    }
    /** Where the round was after so many blocks. */
    private Vec3 spot(double d) { if (d <= 0) return way.get(0).add(way.get(0).subtract(way.get(1)).normalize().scale(-d)); for (int i = 1; i < far.length; i++) if (d <= far[i]) return way.get(i - 1).lerp(way.get(i), (d - far[i - 1]) / Math.max(1e-6, far[i] - far[i - 1])); return at; }
    private double run(float s) { float k = Mth.clamp(s / FLY, 0, 1); return far[far.length - 1] * k; }

    /** Called for every picture. */
    public void look(float pt) {
        float s = tick + pt; Vec3 to;
        if (s < FLY) {
            double d = run(s); to = spot(d + 6); Vec3 head = spot(d), dir = to.subtract(head); if (dir.lengthSqr() < 1e-4) dir = at.subtract(way.get(0)); dir = dir.normalize();
            eye = head.subtract(dir.scale(5)).add(0, 1.4, 0); to = head.add(dir.scale(14));
        } else {
            double a = (s - FLY) * 0.022 + Math.atan2(way.get(0).z - at.z, way.get(0).x - at.x), r = 11; eye = at.add(Math.cos(a) * r, 5, Math.sin(a) * r); to = at;
        }
        if (minecraft != null && minecraft.level != null) {                                       // not from under the turf, not through a wall
            var h = minecraft.level.clip(new net.minecraft.world.level.ClipContext(s < FLY ? spot(run(s)) : at.add(0, 2, 0), eye, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
            if (h.getType() != net.minecraft.world.phys.HitResult.Type.MISS) eye = h.getLocation().add(to.subtract(eye).normalize().scale(0.3));
        }
        Vec3 v = to.subtract(eye); yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z)); pitch = (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
    }

    @Override protected void init() { if (now == null) hid = minecraft.options.hideGui; now = this; minecraft.options.hideGui = true; }
    @Override public void removed() { now = null; minecraft.options.hideGui = hid; }
    @Override
    public void tick() {
        if (minecraft.level == null) return; tick++; var l = minecraft.level;
        if (tick < FLY) {
            double a = run(tick - 1), b = run(tick); boolean big = t.getIntOr("k", 0) != -2;
            for (int i = 0; i < 6; i++) { Vec3 p = spot(a + (b - a) * i / 6); if (big) l.addAlwaysVisibleParticle(i % 2 == 0 ? Fx.FLAME : Fx.CAMPFIRE_COSY_SMOKE, true, p.x, p.y, p.z, 0, 0.004, 0); else l.addAlwaysVisibleParticle(Fx.CRIT, true, p.x, p.y, p.z, 0, 0, 0); }
        } else if (tick == FLY && t.getIntOr("k", 0) != -2) {
            l.addAlwaysVisibleParticle(Fx.EXPLOSION_EMITTER, true, at.x, at.y, at.z, 0, 0, 0); l.playLocalSound(at.x, at.y, at.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, 1.5f, 0.8f, false);
        }
        if (tick >= FLY + STAY) onClose();
    }

    private String weapon() {
        int k = t.getIntOr("k", 0); if (k == -1) return Os.L("дрон", "a drone"); if (k == -2) return t.getStringOr("i", "").isEmpty() ? "" : Component.translatable(t.getStringOr("i", "")).getString();
        return switch (k) {
            case 0, 12, 14 -> Os.L("бронебойный снаряд", "an armour-piercing shell"); case 1, 13, 15 -> Os.L("фугасный снаряд", "a high-explosive shell"); case 2, 21 -> Os.L("пулемёт", "a machine gun"); case 3, 11, 16, 26 -> Os.L("автопушка", "an autocannon");
            case 4, 9 -> Os.L("неуправляемая ракета", "a rocket"); case 5, 19, 22 -> Os.L("противотанковая ракета", "an anti-tank missile"); case 6, 7, 8 -> Os.L("ракетный удар", "a missile strike"); case 10, 17, 18 -> Os.L("зенитная ракета", "an anti-aircraft missile");
            case 20, 29 -> Os.L("крылатая ракета", "a cruise missile"); case 23, 24, 25, 27, 28 -> Os.L("авиабомба", "a bomb"); case 30 -> Os.L("рельсотрон", "a rail gun"); case 31 -> Os.L("торпеда", "a torpedo"); default -> Os.L("снаряд", "a shell");
        };
    }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int h = Math.max(18, height / 9); g.fill(0, 0, width, h, 0xE8000000); g.fill(0, height - h, width, height, 0xE8000000);
        if (tick / 8 % 2 == 0) g.fill(8, h / 2 - 3, 14, h / 2 + 3, 0xFFE8605A); g.drawString(font, Os.L("ПОВТОР", "REPLAY"), 18, h / 2 - 4, 0xFFF0F4F0);
        String who = t.getStringOr("who", ""), m = t.getStringOr("m", ""), w = weapon(); if (who.isEmpty()) who = m.isEmpty() ? Os.L("Противник", "The enemy") : Os.vehicle(m);
        String line = who + (m.isEmpty() || who.equals(Os.vehicle(m)) ? "" : "  ·  " + Os.vehicle(m)), two = w + (w.isEmpty() ? "" : "  ·  ") + t.getIntOr("far", 0) + Os.L(" м", " m"); float hp = t.getFloatOr("hp", -1); if (hp > 0) two += "  ·  ♥ " + Math.round(hp / 2 * 10) / 10f;
        int y = height - h + (h - 20) / 2; g.drawCenteredString(font, line, width / 2, y, 0xFFFFE9B0); g.drawCenteredString(font, two, width / 2, y + 11, 0xFFC8D4CE);
        String s = Os.L("Нажми, чтобы пропустить", "Tap to skip"); g.drawString(font, s, width - 8 - font.width(s), h / 2 - 4, 0x90F0F4F0);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { if (tick > 6) onClose(); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (tick > 6) onClose(); return true; }
    /** Without a screen a dead man gets the usual one by himself. */
    @Override public void onClose() { minecraft.setScreen(null); }
    @Override public boolean isPauseScreen() { return false; }
}
