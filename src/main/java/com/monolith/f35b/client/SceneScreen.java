package com.monolith.f35b.client;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.relic.Relics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Two short pictures with the eye outside of the player. All the keys are in one hand: they come out one after another, circle him faster and faster and run together over
 * his head. The vault opens: the sockets light up one by one, then the door. A tap or any key ends it.
 */
public final class SceneScreen extends Screen {
    /** Read by CameraMixin. */
    public static SceneScreen now;
    private static CompoundTag next;
    private static final int FLASH = 100, END = 160, CUT = 60;
    private final CompoundTag t; private final boolean vault; private final int have; private final ItemEntity[] keys = new ItemEntity[4]; private final Vec3 at; private final float yaw0;
    private Vec3[] sockets = new Vec3[0]; private Vec3 door = Vec3.ZERO, side = Vec3.ZERO, front = Vec3.ZERO;
    private int tick; private boolean hid, told; private double turn; public Vec3 eye; public float yaw, pitch;

    /** From the server. */
    public static void play(CompoundTag t) { next = t; }
    /** At the end of every tick of the client: after everything in the world has made its own step, so that what circles goes smoothly. */
    public static void step(Minecraft mc) {
        if (now != null) { if (mc.level == null || mc.player == null) return; now.go(mc); return; }
        if (next == null) return; CompoundTag t = next; if (mc.level == null || mc.player == null) { next = null; return; }
        if (mc.screen != null || KillCam.now != null || com.monolith.f35b.client.os.CamScreen.now != null) { if (!(mc.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) return; mc.setScreen(null); }
        next = null; mc.setScreen(new SceneScreen(t));
    }

    private SceneScreen(CompoundTag t) {
        super(Component.literal("scene")); this.t = t; vault = t.getStringOr("k", "").equals("vault"); have = t.getIntOr("have", 15); var p = Minecraft.getInstance().player; at = p.position(); yaw0 = p.getYRot();
        if (vault) {
            int[] s = t.getIntArray("p").orElse(new int[0]), f = t.getIntArray("f").orElse(new int[]{0, 1}), d = t.getIntArray("d").orElse(new int[]{0, 0, 0}), e = t.getIntArray("e").orElse(new int[]{0, 1}); sockets = new Vec3[s.length / 3];
            for (int i = 0; i < sockets.length; i++) sockets[i] = new Vec3(s[i * 3] + 0.5, s[i * 3 + 1] + 0.8, s[i * 3 + 2] + 0.5); side = new Vec3(f[0], 0, f[1]).normalize(); door = new Vec3(d[0] + 0.5, d[1] + 0.5, d[2] + 0.5); front = new Vec3(e[0], 0, e[1]).normalize();
        }
        look(0);
    }
    private static double ease(double v) { v = Mth.clamp(v, 0, 1); return v * v * (3 - 2 * v); }
    private static Vec3 way(Vec3 a, Vec3 b, double k) { return a.lerp(b, ease(k)); }
    private Vec3 middle() { if (sockets.length == 0) return door; Vec3 m = Vec3.ZERO; for (Vec3 v : sockets) m = m.add(v); return m.scale(1.0 / sockets.length); }

    /** Called for every picture. */
    public void look(float pt) {
        double s = tick + pt; Vec3 to, from;
        if (vault) {
            if (s < CUT) { Vec3 m = middle(); from = m.add(0, 0.6, 0); to = m.add(0, 0.5 + 0.8 * ease(s / CUT), 0); eye = m.add(side.scale(7.5 - 3.2 * ease(s / CUT))).add(0, 2.6 - 1.1 * ease(s / CUT), 0).add(new Vec3(-side.z, 0, side.x).scale(2.4 - 4.8 * ease(s / CUT))); }
            else { double k = (s - CUT) / (END - CUT); from = door.add(front.scale(1.5)).add(0, 1, 0); to = door.add(0, 0.6, 0); eye = door.add(front.scale(6.5 + 4.5 * ease(k))).add(0, 0.8 + 1.8 * ease(k), 0).add(new Vec3(-front.z, 0, front.x).scale(3.4 * (0.5 - ease(k)))); }
        } else {
            double k = ease(s / END), a = Math.toRadians(yaw0 - 90 + 205 * k), r = 3.6 - 1.1 * ease(s / FLASH) + 0.9 * ease((s - FLASH) / 50); to = at.add(0, 1.15 + 1.15 * ease((s - 70) / 34), 0); from = at.add(0, 1.5, 0); eye = at.add(Math.cos(a) * r, 1.9 - 0.9 * ease(s / FLASH) + 0.5 * ease((s - FLASH) / 50), Math.sin(a) * r);
            if (s < 14) { var p = Minecraft.getInstance().player; if (p != null) eye = way(p.getEyePosition(pt), eye, s / 14); }
        }
        var l = Minecraft.getInstance().level;
        if (l != null) { HitResult h = l.clip(new ClipContext(from, eye, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())); if (h.getType() != HitResult.Type.MISS) eye = h.getLocation().add(from.subtract(eye).normalize().scale(0.35)); }
        Vec3 v = to.subtract(eye); yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z)); pitch = (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
    }

    @Override protected void init() { if (now == null) hid = minecraft.options.hideGui; now = this; minecraft.options.hideGui = true; }
    @Override public void removed() { now = null; minecraft.options.hideGui = hid; for (ItemEntity e : keys) if (e != null) e.discard(); if (!told) { told = true; Os.send("scene.done"); } }

    private void ring(ClientLevel l, SoundEvent s, float v, float p) { l.playLocalSound(eye.x, eye.y, eye.z, s, SoundSource.PLAYERS, v, p, false); }
    private static void dust(ClientLevel l, int col, Vec3 p, double wide, int n, double up) { for (int i = 0; i < n; i++) l.addAlwaysVisibleParticle(new DustParticleOptions(col, 1.3f), true, p.x + (l.random.nextDouble() - .5) * wide, p.y + (l.random.nextDouble() - .5) * wide, p.z + (l.random.nextDouble() - .5) * wide, 0, up, 0); }
    private void go(Minecraft mc) {
        ClientLevel l = mc.level; tick++; if (vault) door(l); else circle(l); if (tick >= END) onClose();
    }
    private static final float[] TUNE = {0.8f, 1.0f, 1.2f, 1.6f};
    private void circle(ClientLevel l) {
        int n = 0, all = Integer.bitCount(have); turn += 0.05 + 0.34 * ease((tick - 54) / 44.0);
        for (int i = 0; i < 4; i++) {
            if ((have >> i & 1) == 0) continue; int born = 10 + n * 11; double a = turn + n * 2 * Math.PI / Math.max(1, all); n++; if (tick < born) continue;
            double in = ease((tick - born) / 10.0), run = ease((tick - 66) / 32.0), r = 1.45 * in * (1 - 0.86 * run), y = 0.75 + 0.2 * Math.sin(tick * 0.12 + i) * (1 - run) + 1.65 * run; Vec3 p = at.add(Math.cos(a) * r, y, Math.sin(a) * r);
            if (tick == born) {
                ItemEntity e = keys[i] = new ItemEntity(l, p.x, p.y, p.z, new ItemStack(Relics.KEYS[i]), 0, 0, 0); e.setId(-70_100 - i); e.setNoGravity(true); e.noPhysics = true; l.addEntity(e); e.setOldPosAndRot();
                ring(l, SoundEvents.AMETHYST_BLOCK_CHIME, 2.2f, TUNE[i]); ring(l, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.9f, TUNE[i]); dust(l, Relics.TINT[i], p, 0.7, 14, 0.02);
            }
            if (keys[i] != null) { keys[i].setPos(p); keys[i].setDeltaMovement(Vec3.ZERO); } dust(l, Relics.TINT[i], p.add(0, 0.25, 0), 0.12, run > 0.1 ? 3 : 1, 0.01);
        }
        if (tick == 56) ring(l, SoundEvents.BEACON_POWER_SELECT, 1.6f, 0.7f); if (tick == 74) ring(l, MonolithF35B.SND_RAIL_CHARGE, 1.2f, 0.9f);
        if (tick == FLASH) {
            for (ItemEntity e : keys) if (e != null) e.discard(); Vec3 p = at.add(0, 2.5, 0); ring(l, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.4f, 1f); ring(l, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7f, 1.5f);
            for (int i = 0; i < 90; i++) { double a = i * 2.4, u = 1 - 2 * (i + .5) / 90, r = Math.sqrt(1 - u * u); l.addAlwaysVisibleParticle(i % 3 == 0 ? Fx.ELECTRIC_SPARK : Fx.END_ROD, true, p.x, p.y, p.z, Math.cos(a) * r * 0.22, u * 0.22, Math.sin(a) * r * 0.22); }
        }
        if (tick > FLASH && tick < FLASH + 40) { double y = at.y + 2.5 + l.random.nextDouble() * 9; l.addAlwaysVisibleParticle(Fx.END_ROD, true, at.x + (l.random.nextDouble() - .5) * .5, y, at.z + (l.random.nextDouble() - .5) * .5, 0, 0.12, 0); }
    }
    private void door(ClientLevel l) {
        for (int i = 0; i < sockets.length; i++) {
            int born = 8 + i * 11; int col = Relics.TINT[i % 4]; if (tick == born) { ring(l, SoundEvents.END_PORTAL_FRAME_FILL, 2f, TUNE[i % 4]); ring(l, SoundEvents.AMETHYST_BLOCK_CHIME, 2f, TUNE[i % 4]); dust(l, col, sockets[i], 0.8, 26, 0.05); }
            if (tick > born && tick < CUT) for (int k = 0; k < 3; k++) dust(l, col, sockets[i].add(0, l.random.nextDouble() * 3, 0), 0.25, 1, 0.12);
        }
        if (tick == CUT - 6) ring(l, MonolithF35B.SND_RAIL_CHARGE, 1.2f, 0.8f); if (tick == CUT + 2) { ring(l, SoundEvents.VAULT_OPEN_SHUTTER, 2.5f, 0.6f); ring(l, SoundEvents.IRON_DOOR_OPEN, 2f, 0.5f); } if (tick == CUT + 34) ring(l, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.4f, 1f);
        if (tick > CUT && tick % 2 == 0) for (int k = 0; k < 5; k++) { Vec3 p = door.add(new Vec3(-front.z, 0, front.x).scale((l.random.nextDouble() - .5) * 5)).add(front.scale(l.random.nextDouble())); l.addAlwaysVisibleParticle(k == 0 ? Fx.ELECTRIC_SPARK : Fx.CLOUD, true, p.x, p.y - 1.5 + l.random.nextDouble() * 3, p.z, front.x * 0.04, 0.01, front.z * 0.04); }
    }

    // ------------------------------------------------------------------ over the picture
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }
    private static int fade(int rgb, double a) { return (int) (Mth.clamp(a, 0, 1) * 255) << 24 | rgb & 0xFFFFFF; }
    private void words(GuiGraphics g, String s, double cx, double y, float size, int rgb, double a) {
        if (a < 0.02) return; size = Math.min(size, (width - 24f) / Math.max(1, font.width(s))); g.pose().pushMatrix(); g.pose().translate((float) cx, (float) y); g.pose().scale(size, size); g.drawString(font, s, -font.width(s) / 2, 0, fade(rgb, a), true); g.pose().popMatrix();
    }
    /** The sign: a slab with a cut corner and a slit of light. */
    private static void slab(GuiGraphics g, int cx, int cy, int h, double a) {
        int w = Math.round(h * 0.42f), x = cx - w / 2, y = cy - h / 2, cut = Math.max(2, h / 7); for (int i = 6; i > 0; i--) g.fill(x - i, y - i, x + w + i, y + h + i, fade(0x6FD0FF, a * 0.035));
        for (int i = 0; i < cut; i++) g.fill(x + (cut - i) * w / (cut * 2), y + i, x + w, y + i + 1, fade(0x14161C, a)); g.fill(x, y + cut, x + w, y + h, fade(0x14161C, a)); g.fill(x + w - 1, y, x + w, y + h, fade(0x3A4150, a)); int sx = cx - Math.max(1, h / 30);
        g.fill(sx - 1, y + h / 4, sx + Math.max(2, h / 16) + 1, y + h - h / 6, fade(0x2A7F9E, a * 0.8)); g.fill(sx, y + h / 4, sx + Math.max(2, h / 16), y + h - h / 6, fade(0xD8F6FF, a));
    }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        double s = tick + pt, bars = ease(s / 10) * (1 - ease((s - END + 10) / 10)); int h = (int) (Math.max(18, height / 9) * bars); g.fill(0, 0, width, h, 0xF0000000); g.fill(0, height - h, width, height, 0xF0000000);
        double white = vault ? Math.max(0, 1 - Math.abs(s - CUT) / 6) : s < FLASH - 4 ? 0 : s < FLASH ? (s - FLASH + 4) / 4 : Math.max(0, 1 - (s - FLASH) / 14); if (white > 0) g.fill(0, 0, width, height, fade(0xF2FBFF, white * 0.92));
        int need = t.getIntOr("need", 4), n = 0, shown = vault ? sockets.length : Integer.bitCount(have), cell = 26, x0 = width / 2 - shown * cell / 2 + cell / 2, y = height - Math.max(18, height / 9) - 18; double out = vault ? 1 - ease((s - CUT + 6) / 6) : 1 - ease((s - FLASH + 6) / 6);
        for (int i = 0; i < 4; i++) { if (vault ? i >= sockets.length : (have >> i & 1) == 0) continue; double born = (vault ? 8 : 10) + n * 11; words(g, Relics.ROMAN[i], x0 + n * cell, y, 1.5f, Relics.TINT[i], (0.18 + 0.82 * ease((s - born) / 6)) * out * bars); n++; }
        double in = ease((s - (vault ? CUT + 30 : FLASH + 4)) / 10) * (1 - ease((s - END + 9) / 8));
        if (in > 0.02) {
            int top = (int) (height * 0.27); slab(g, width / 2, top, (int) (height * 0.2), in);
            String big = vault ? L("МОНОЛИТ ПРОЙДЕН", "THE MONOLITH IS DONE") : L("ВСЕ КЛЮЧИ СОБРАНЫ", "ALL THE KEYS ARE YOURS"), who = t.getStringOr("who", ""); int d = t.getIntOr("day", 0);
            words(g, big, width / 2.0, height * 0.70, 2.4f, 0xF4F8FA, in);
            words(g, vault ? (who.isEmpty() ? "" : L("Ключи принесли: ", "The keys were brought by ") + who) + (d > 0 ? (who.isEmpty() ? "" : "  ·  ") + L("день ", "day ") + d : "") : L("Хранилище Цитадели ждёт. Маркер уже стоит, иди по стрелке.", "The vault of the Citadel is waiting. Follow the arrow."), width / 2.0, height * 0.70 + 26, 1f, 0xF0B04A, in);
        }
        if (tick > 14 && tick < END - 20 && bars > 0.9) { String k = L("Нажми, чтобы пропустить", "Tap to skip"); g.drawString(font, k, width - 8 - font.width(k), h / 2 - 4, 0x90F0F4F0); }
    }
    private static String L(String ru, String en) { return Os.L(ru, en); }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { if (tick > 8) onClose(); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (tick > 8) onClose(); return true; }
    @Override public void onClose() { minecraft.setScreen(null); }
    @Override public boolean isPauseScreen() { return false; }
}
