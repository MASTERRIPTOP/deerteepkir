package com.monolith.f35b.client.life;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.life.Almanac;
import com.monolith.f35b.life.Body;
import com.monolith.f35b.life.DragEntity;
import com.monolith.f35b.life.Evac;
import com.monolith.f35b.life.Farm;
import com.monolith.f35b.life.Life;
import com.monolith.f35b.life.Year;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;

import static com.monolith.f35b.client.os.Os.L;

/**
 * The body as its owner sees it: a small figure with what is wrong with it, the breath, the cold at the edges of the screen, and the long wait
 * of a man who lies wounded. Also the part of the year a client has to do itself: draw the leaves in the colour of the season.
 */
public final class LifeClient {
    /** The body as the server last described it, and what it said besides. */
    public static Body me = new Body();
    public static int air = 18, feels = 18, total = 120, rules = 31;
    public static boolean dragging;
    private static long got, changed;
    private static int giveUp, step = -99, ticks;
    private static long seen;
    /** Sections of the world still to be drawn in the new colours, nearest first. */
    private static final ArrayDeque<int[]> REDRAW = new ArrayDeque<>();
    public static final String[] ZONE_RU = {"Голова", "Грудь", "Левая рука", "Правая рука", "Левая нога", "Правая нога"}, ZONE_EN = {"Head", "Chest", "Left arm", "Right arm", "Left leg", "Right leg"};
    public static final String[] STAT_RU = {"Сила", "Выносливость", "Ловкость", "Закалка"}, STAT_EN = {"Strength", "Stamina", "Agility", "Hardiness"};

    private LifeClient() { }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(LifeClient::tick);
        HudElementRegistry.addLast(MonolithF35B.id("life_hud"), LifeClient::hud);
        EntityRendererRegistry.register(DragEntity.TYPE, NoopRenderer::new);
        Farm.BLOCKS.values().forEach(b -> BlockRenderLayerMap.putBlock(b, ChunkSectionLayer.CUTOUT));
        ClientPlayConnectionEvents.JOIN.register((h, out, mc) -> Year.know(h.registryAccess()));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> { Life.mine = null; Evac.pulling = false; Life.downHere.clear(); Life.looks.clear(); me = new Body(); REDRAW.clear(); step = -99; if (mc.getSingleplayerServer() == null) { Year.on = false; Year.frost = false; } }));
    }

    // ------------------------------------------------------------------ what the server says
    public static void life(CompoundTag t) {
        Body b = Life.read(t); long h = hash(b);
        if (h != seen) { seen = h; changed = System.currentTimeMillis(); }
        me = b; got = System.currentTimeMillis(); air = t.getIntOr("air", 18); feels = t.getIntOr("feels", 18); total = Math.max(1, t.getIntOr("total", 120)); rules = t.getIntOr("rules", 31); dragging = Evac.pulling = t.getBooleanOr("drag", false);
        Life.mine = t.getBooleanOr("on", true) ? b : null;
    }
    private static long hash(Body b) { long h = Math.round(b.blood) + (b.down ? 1000 : 0); for (int z = 0; z < Body.ZONES; z++) h = h * 31 + b.bleed[z] + (b.broken[z] ? 4 : 0) + (b.splint[z] ? 8 : 0) + (b.strap[z] ? 16 : 0); return h; }
    public static void down(CompoundTag t) { Life.downHere.clear(); for (int i : t.getIntArray("ids").orElse(new int[0])) Life.downHere.add(i); int[] w = t.getIntArray("who").orElse(new int[0]), l = t.getIntArray("look").orElse(new int[0]); Life.looks.clear(); for (int i = 0; i < w.length && i < l.length; i++) Life.looks.put(w[i], l[i]); }
    public static void year(CompoundTag t) { Year.on = t.getBooleanOr("on", false); Year.frost = t.getBooleanOr("frost", false); Year.seasonDays = Math.max(1, t.getIntOr("days", 7)); Year.shift = t.getLongOr("shift", 0); Year.swing = t.getDoubleOr("swing", .15); }
    public static void fit(CompoundTag t) {
        int s = Mth.clamp(t.getIntOr("stat", 0), 0, Body.STATS - 1), l = t.getIntOr("level", 1);
        String what = switch (s) { case Body.STRENGTH -> L("Удары сильнее, копаешь быстрее, груз легче.", "Blows hit harder, digging is faster, loads weigh less."); case Body.STAMINA -> L("Дыхания хватает дольше, оно быстрее возвращается.", "Breath lasts longer and comes back sooner.");
            case Body.AGILITY -> L("Быстрее шаг, выше прыжок, мягче падение.", "A quicker step, a higher jump, a softer fall."); default -> L("Холод и жара переносятся легче, здоровья больше.", "Cold and heat are easier to bear, and there is more health."); };
        Os.card(L(STAT_RU[s], STAT_EN[s]).toUpperCase() + L(": УРОВЕНЬ ", ": LEVEL ") + l, what, 0xFF4CD08C);
    }
    /** Breath now: the bar moves between two messages of the server. */
    public static float wind() { return Mth.clamp(me.wind + me.windRate * Math.min(.6f, (System.currentTimeMillis() - got) / 1000f), 0, me.windMax()); }

    // ------------------------------------------------------------------ every tick
    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        ticks++;
        if (Year.on && mc.getSingleplayerServer() == null) Year.y = Year.of(mc.level.getDayTime());
        int now = Year.on && mc.level.dimension() == Level.OVERWORLD ? Almanac.step(Year.y) : -1;
        if (now != step) { step = now; redraw(mc); }
        for (int i = 0; i < 160 && !REDRAW.isEmpty(); i++) { int[] s = REDRAW.poll(); mc.levelRenderer.setSectionDirty(s[0], s[1], s[2]); }
        if (Life.mine == null || mc.isPaused()) { giveUp = 0; return; }
        // nobody came: holding the jump key is the end of the wait
        if (me.down && mc.screen == null && mc.options.keyJump.isDown()) { if (++giveUp >= 50) { Os.send("life.giveup"); giveUp = 0; } } else giveUp = 0;
        // hands that shake move what they aim
        double s = me.down ? 0 : me.shake();
        if (s > .02 && mc.screen == null) {
            double t = ticks, a = 1.1 * s;
            mc.player.setYRot(mc.player.getYRot() + (float) (a * (Math.sin((t + 1) * .31) - Math.sin(t * .31)) + a * .5 * (Math.sin((t + 1) * .83 + 1) - Math.sin(t * .83 + 1))));
            mc.player.setXRot(Mth.clamp(mc.player.getXRot() + (float) (a * .8 * (Math.sin((t + 1) * .27 + 2) - Math.sin(t * .27 + 2)) + a * .4 * (Math.sin((t + 1) * .71) - Math.sin(t * .71))), -90, 90));
        }
    }
    /** New colours for grass and leaves: forget the old ones and draw every section in sight again, a few each tick so that nothing stutters. */
    private static void redraw(Minecraft mc) {
        REDRAW.clear(); mc.level.clearTintCaches();
        int r = mc.options.getEffectiveRenderDistance(), cx = mc.player.chunkPosition().x, cz = mc.player.chunkPosition().z, lo = mc.level.getMinSectionY(), hi = mc.level.getMaxSectionY();
        for (int d = 0; d <= r; d++) for (int x = -d; x <= d; x++) for (int z = -d; z <= d; z++) { if (Math.max(Math.abs(x), Math.abs(z)) != d) continue; for (int y = lo; y <= hi; y++) REDRAW.add(new int[]{cx + x, y, cz + z}); }
    }

    // ------------------------------------------------------------------ on the screen
    private static final int OK = 0xFF46544E, YELLOW = 0xFFE0C040, ORANGE = 0xFFE08030, RED = 0xFFD03030, INK = 0xFFF0F4F0, DIM = 0xFFA8B4AE;
    /** Where each zone is in the little figure, seen from behind: x, y, width, height. */
    private static final int[][] FIG = {{8, 0, 7, 7}, {6, 8, 11, 13}, {2, 8, 3, 13}, {18, 8, 3, 13}, {6, 22, 5, 14}, {12, 22, 5, 14}};
    public static int tone(Body b, int z) { return b.hurt[z] > .66f || b.bleed[z] == Body.HEAVY ? RED : b.hurt[z] > .33f || b.bleed[z] == Body.MEDIUM ? ORANGE : b.hurt[z] > .05f || b.bleed[z] > 0 || b.broken[z] ? YELLOW : OK; }
    /** The figure with everything that is wrong with it; {@code k} pixels to one of its own. */
    public static void figure(GuiGraphics g, Body b, int x, int y, int k, long ms) {
        boolean beat = ms / 400 % 2 == 0;
        for (int z = 0; z < Body.ZONES; z++) {
            int[] f = FIG[z]; int a = x + f[0] * k, c = y + f[1] * k, w = f[2] * k, h = f[3] * k;
            g.fill(a - 1, c - 1, a + w + 1, c + h + 1, 0xC0101614); g.fill(a, c, a + w, c + h, tone(b, z));
            if (b.splint[z]) { g.fill(a, c + h / 2 - k, a + w, c + h / 2, 0xFFE8E4D8); g.fill(a, c + h / 2 + k, a + w, c + h / 2 + 2 * k, 0xFFE8E4D8); }
            else if (b.broken[z]) { g.fill(a, c + h / 2 - 1, a + w, c + h / 2 + 1, 0xFF101010); }
            if (b.strap[z]) g.fill(a - 1, c + k, a + w + 1, c + 2 * k, 0xFF7A4A22);
            if (b.bleed[z] > 0 && !b.strap[z] && (beat || b.bleed[z] == Body.LIGHT)) for (int i = 0; i < b.bleed[z]; i++) g.fill(a + w / 2 - k / 2 - 1, c + h - 2 - i * (k + 1) * 2, a + w / 2 + k / 2 + 1, c + h - i * (k + 1) * 2, 0xFFFF2020);
        }
    }
    private static void edges(GuiGraphics g, int w, int h, int rgb, float k) {
        if (k <= .01f) return; int a = (int) (Mth.clamp(k, 0, 1) * 150) << 24 | rgb & 0xFFFFFF, none = rgb & 0xFFFFFF, d = Math.min(h / 3, 70);
        g.fillGradient(0, 0, w, d, a, none); g.fillGradient(0, h - d, w, h, none, a);
        for (int i = 0; i < 10; i++) { int c = (int) (Mth.clamp(k, 0, 1) * 150 * (10 - i) / 10f) << 24 | rgb & 0xFFFFFF, s = d / 2 / 10; g.fill(i * s, d / 2, i * s + s, h - d / 2, c); g.fill(w - i * s - s, d / 2, w - i * s, h - d / 2, c); }
    }
    /** Seconds until the last of his wounds closes by itself, counted on between two words of the server. */
    private static int dry(Body b) { int n = b.closes(); return n == 0 ? 0 : Math.max(1, n - (int) ((System.currentTimeMillis() - got) / 1000)); }
    public static String clock(int s) { return s / 60 + ":" + String.format("%02d", s % 60); }
    private static void hud(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance(); Body b = me;
        if (mc.player == null || Life.mine == null || mc.options.hideGui || mc.player.isSpectator()) return;
        int w = g.guiWidth(), h = g.guiHeight(); long ms = System.currentTimeMillis(); var font = mc.font; boolean wounds = (rules & 1) != 0, breath = (rules & 2) != 0, warmth = (rules & 8) != 0;
        if (wounds) {
            float pulse = .6f + .4f * (float) Math.sin(ms / (b.weak() == 2 ? 260.0 : 420.0));
            if (b.weak() > 0) edges(g, w, h, 0x8A0000, (b.weak() == 2 ? .85f : .45f) * pulse);
            else if (b.pain() > 55) edges(g, w, h, 0xA01010, (b.pain() - 55) / 90f * pulse);
            if (b.dazed > 0) g.fill(0, 0, w, h, (int) (Math.min(1, b.dazed / 10f) * 110) << 24 | 0xFFFFFF);
        }
        if (warmth) { int c = b.climate(); if (c < 0) edges(g, w, h, 0xC8E8FF, -c * .22f + (b.heat < -20 ? .08f : 0)); else if (c > 0) edges(g, w, h, 0xFF8A20, c * .2f); }
        if (b.down) {
            g.fill(0, 0, w, h, 0x70180000);
            String t = L("ТЫ РАНЕН", "YOU ARE DOWN"); g.pose().pushMatrix(); g.pose().translate(w / 2f, h / 2f - 54); g.pose().scale(2, 2); g.drawCenteredString(font, t, 0, 0, 0xFFFF5548); g.pose().popMatrix();
            int bw = 160, bx = w / 2 - bw / 2, by = h / 2 - 28; float left = Mth.clamp(b.downLeft / total, 0, 1);
            g.fill(bx - 1, by - 1, bx + bw + 1, by + 7, 0xC0000000); g.fill(bx, by, bx + (int) (bw * left), by + 6, b.worst() >= Body.MEDIUM ? RED : ORANGE);
            g.drawCenteredString(font, (b.worst() > Body.DRY ? L("Истекаешь кровью: ", "Bleeding out: ") : L("Осталось: ", "Left: ")) + (int) Math.max(0, b.downLeft) + L(" с", " s"), w / 2, by + 11, INK);
            boolean car = mc.player.getVehicle() instanceof com.monolith.f35b.entity.MonolithVehicle, care = car && Evac.ambulance(mc.player.getVehicle());
            g.drawCenteredString(font, care ? L("Ты в скорой: тебя перевязывают, сейчас встанешь", "You are in an ambulance: they are dressing you, soon you will be up") : car ? L("Тебя везут: время идёт вдвое медленнее", "You are being driven: your time runs half as fast") : L("Тебя могут поднять: аптечкой, адреналином или просто рукой", "Others can get you up: a kit, adrenaline or a bare hand"), w / 2, by + 27, care ? 0xFF7CE0A0 : DIM);
            g.drawCenteredString(font, L("Бинт, жгут и шприцы работают и лёжа", "A bandage, a strap and syringes work lying down too"), w / 2, by + 38, DIM);
            String key = mc.options.keyJump.getTranslatedKeyMessage().getString();
            g.drawCenteredString(font, L("Удерживай [" + key + "], чтобы сдаться", "Hold [" + key + "] to give up"), w / 2, by + 56, giveUp > 0 ? 0xFFFFE9B0 : DIM);
            if (giveUp > 0) g.fill(bx, by + 67, bx + bw * giveUp / 50, by + 69, 0xFFFFE9B0);
        }
        // the figure at the left edge: only while something is wrong with it, or has just changed
        boolean show = wounds && (!b.whole() || ms - changed < 4000);
        int x = 6, y = h / 2 - 20;
        if (show) {
            figure(g, b, x, y, 1, ms);
            int ty = y; String blood = Math.round(b.blood) + "%";
            if (b.blood < 99.5f) { g.fill(x + 27, ty + 1, x + 31, ty + 7, 0xFFC01818); g.fill(x + 28, ty, x + 30, ty + 1, 0xFFC01818); g.drawString(font, blood, x + 34, ty, b.weak() == 2 ? RED : b.weak() == 1 ? ORANGE : INK, true); ty += 10; }
            int dry = dry(b); if (dry > 0 && !b.down) { g.drawString(font, L("остановится ", "stops in ") + clock(dry), x + 27, ty, 0xFFE8A0A0, true); ty += 10; }
            if (b.pain() > 35) { g.drawString(font, L("боль", "pain"), x + 27, ty, b.pain() > 70 ? RED : ORANGE, true); ty += 10; }
            if (b.numb > 0) { g.drawString(font, L("обезбол ", "numb ") + b.numb / 60 + ":" + String.format("%02d", b.numb % 60), x + 27, ty, 0xFF8CC8F0, true); ty += 10; }
            int br = b.breaks(true) + b.breaks(false); if (br > 0) { g.drawString(font, L("перелом", "fracture"), x + 27, ty, YELLOW, true); ty += 10; }
        }
        if (warmth && b.climate() != 0) {
            int c = b.climate(), col = c < 0 ? 0xFF8CD0FF : 0xFFFF9A40, ty = y + 40;
            g.fill(x + 3, ty, x + 6, ty + 9, 0xC0101614); g.fill(x + 4, ty + 9 - Math.abs(c) * 3, x + 5, ty + 9, col); g.fill(x + 2, ty + 8, x + 7, ty + 11, col);
            g.drawString(font, (c < 0 ? L("холодно", "cold") : L("жарко", "hot")) + (Math.abs(c) >= 2 ? "!" : ""), x + 11, ty + 2, col, true);
        }
        // breath: a thin bar over the hearts while it is not full
        if (breath && !b.down) {
            float max = b.windMax(), now = wind();
            if (now < max - .5f || b.winded) {
                int bw = 81, bx = w / 2 - 91, by = h - 59 - (mc.player.getArmorValue() > 0 ? 10 : 0);
                g.fill(bx - 1, by - 1, bx + bw + 1, by + 3, 0xA0000000); g.fill(bx, by, bx + (int) (bw * now / max), by + 2, b.winded ? RED : now < max * .3f ? 0xFFE0A030 : 0xFF9AD8E8);
            }
        }
    }
}
