package com.monolith.f35b.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import com.monolith.f35b.block.Mines;
import com.monolith.f35b.client.mesh.JetFire;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GrassColor;

import static com.monolith.f35b.client.os.Os.L;

/** One's own minefield as small marks over the ground, and the detector: what it hears, how loud, and what lies under its ring. */
public final class MineClient {
    private MineClient() { }
    private static int[] ours = new int[0]; private static float loud, shown; private static int wait, asked; private static double near = 99; private static BlockPos under, last;
    /** For the trials: how loud the detector is, 0 nothing to 1 straight over it, and how many marks he sees. */
    public static float loud() { return loud; }
    public static int marks() { return ours.length / 4; }

    public static void init() {
        HudElementRegistry.addLast(MonolithF35B.id("mine_hud"), (g, dt) -> hud(g));
        ColorProviderRegistry.BLOCK.register((s, l, p, i) -> s.getValue(Army.Mine.SOIL) != Mines.GRASS ? -1 : l == null || p == null ? GrassColor.getDefaultColor() : BiomeColors.getAverageGrassColor(l, p), Army.BLOCKS.get("at_mine"), Army.BLOCKS.get("ap_mine"));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(MineClient::tick);
    }
    public static void hear(CompoundTag t) { ours = t.getIntArray("a").orElse(new int[0]); }
    public static void leave() { ours = new int[0]; loud = 0; last = null; }

    private static void tick(Minecraft mc) {
        var p = mc.player; boolean on = p != null && mc.level != null && (p.getMainHandItem().is(Mines.DETECTOR) || p.getOffhandItem().is(Mines.DETECTOR)) && !p.isPassenger(); shown += ((on ? 1 : 0) - shown) * 0.25f; if (!on) { loud = 0; near = 99; under = null; return; }
        // the ring is a step and a half before his feet
        double yaw = Math.toRadians(p.getYRot()), x = p.getX() - Math.sin(yaw) * 1.5, z = p.getZ() + Math.cos(yaw) * 1.5; int by = p.getBlockY(); near = 99; under = null; BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(); int r = (int) Mines.HEARS;
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) { double d = Math.hypot(Math.floor(x) + a + 0.5 - x, Math.floor(z) + b + 0.5 - z); if (d >= near || d > r) continue; for (int c = 1; c >= -2; c--) if (mc.level.getBlockState(q.set((int) Math.floor(x) + a, by + c, (int) Math.floor(z) + b)).getBlock() instanceof Army.Mine) { near = d; under = q.immutable(); break; } }
        loud = under == null ? 0 : (float) Mth.clamp(1 - near / Mines.HEARS, 0.04, 1); if (--wait > 0 || under == null) return; wait = Math.max(2, (int) Math.round(2 + near * 3.2)); mc.getSoundManager().play(new SimpleSoundInstance(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.25f + 0.5f * loud, 0.8f + 1.1f * loud, RandomSource.create(), p.getX(), p.getY() + 1, p.getZ()));
        if (near < Mines.SEEN && !under.equals(last) | ++asked % 20 == 0) { last = under; Os.send("mines", "x", under.getX(), "y", under.getY(), "z", under.getZ()); }
    }

    static void draw(WorldRenderContext c) {
        Minecraft mc = Minecraft.getInstance(); if (ours.length == 0 || mc.level == null || mc.player == null || mc.options.hideGui || c.consumers() == null) return; JetAir.eye = mc.gameRenderer.getMainCamera().position(); JetAir.pose = c.matrices() == null ? new PoseStack().last() : c.matrices().last(); JetAir.buf = c.consumers().getBuffer(JetFire.shine()); double t = System.currentTimeMillis() % 2400 / 2400.0; float pulse = 0.75f + 0.25f * (float) Math.sin(t * Math.PI * 2);
        for (int i = 0; i + 3 < ours.length; i += 4) {
            double x = ours[i] + 0.5, y = ours[i + 1] + 0.12, z = ours[i + 2] + 0.5, d = Math.sqrt(mc.player.distanceToSqr(x, y, z)); if (d > 40) continue; float a = (float) Mth.clamp((40 - d) / 12, 0, 1) * pulse; boolean found = ours[i + 3] == 1; float r = 1f, g = found ? 0.28f : 0.72f, b = found ? 0.2f : 0.2f;
            for (int k = 0; k < 10; k++) { double q = k * Math.PI / 5 + t * Math.PI / 5; JetAir.spark(JetAir.from(new V3(x + Math.cos(q) * 0.42, y, z + Math.sin(q) * 0.42)), 0.11f, r, g, b, 0.75f * a); } JetAir.spark(JetAir.from(new V3(x, y + 0.42, z)), 0.2f, r, g, b, 0.9f * a);
        }
    }

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); if (shown < 0.05f || mc.player == null || mc.options.hideGui || mc.screen != null) return; var f = mc.font; int w = 118, x = g.guiWidth() / 2 - w / 2, y = g.guiHeight() - 66, n = Math.round(loud * 14), a = (int) (shown * 0xB0) << 24; g.fill(x, y, x + w, y + 20, a | 0x0C1414);
        for (int i = 0; i < 14; i++) { int c = i < 7 ? 0x4CD08C : i < 11 ? 0xF0B04A : 0xE8605A; g.fill(x + 4 + i * 8, y + 12, x + 10 + i * 8, y + 17, (i < n ? (int) (shown * 255) << 24 : (int) (shown * 60) << 24) | c); } String s = under == null ? L("Чисто", "Clear") : near < 0.9 ? L("ПОД КОЛЬЦОМ: присядь и держи", "UNDER THE RING: crouch and hold") : near < Mines.SEEN ? L("Рядом, стой!", "Near, stop!") : L("Есть сигнал", "There is something"); g.drawCenteredString(f, f.plainSubstrByWidth(s, w - 4), x + w / 2, y + 2, (int) (shown * 255) << 24 | (under == null ? 0x9FB0AA : near < Mines.SEEN ? 0xFF8A7A : 0xE8F0EC));
    }
}
