package com.monolith.f35b.client;

import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.item.Seeker;
import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * What the one with a launcher sees, and what the one it points at sees. The target stands in a frame of its own size that closes round it while the eye takes hold; beside it its
 * name, how far, how fast and how high, whose it is and how strongly it shows. Whoever is in that machine reads that he is being aimed at, with what and from which side, and how
 * the shot has ended comes back to him who has fired it. Drawn in pixels of a screen 1080 high, whatever the scale of the game's own writing.
 */
public final class SeekerHud {
    private static final int GREEN = 0xFF6CF08C, AMBER = 0xFFFFC14C, RED = 0xFFFF5A3C, GREY = 0xFFB8C4CC, PLATE = 0xA8080C0E;
    private static final int H = 1080;
    private SeekerHud() { }

    private static int alpha(int c, double a) { return (int) ((c >>> 24) * Mth.clamp(a, 0, 1)) << 24 | c & 0xFFFFFF; }
    private static float say(GuiGraphics g, FontDescription f, Component c, float px, double x, double y, float align, int col) { boolean was = Optics.shade; Optics.shade = true; float w = Optics.write(g, f, c, px, (float) x, (float) y, align, col); Optics.shade = was; return w; }
    private static float wide(Component c, FontDescription f, float px) { return Minecraft.getInstance().font.width(c.copy().withStyle(s -> s.withFont(f))) * px / 16f; }
    private static void bar(GuiGraphics g, double x0, double y0, double x1, double y1, int c) { g.fill((int) Math.round(x0), (int) Math.round(y0), (int) Math.round(x1), (int) Math.round(y1), c); }

    /** An arrow, turned so many degrees from straight up. */
    private static void arrow(GuiGraphics g, double x, double y, double size, double turn, int c) { g.pose().pushMatrix(); g.pose().translate((float) x, (float) y); g.pose().rotate((float) Math.toRadians(turn)); int n = (int) Math.round(size); for (int i = 0; i < n; i++) { double w = i * 0.62; bar(g, -w, i - n * 0.62, w, i + 1 - n * 0.62, c); } bar(g, -size * 0.2, n * 0.38, size * 0.2, n * 0.38 + size * 0.42, c); g.pose().popMatrix(); }

    /** Where a point of the world is on the screen, in our pixels from its middle, and how many of them a block is there; null: behind him. */
    private static double[] project(Minecraft mc, float pt, Vec3 at) {
        Vec3 look = mc.player.getViewVector(pt), eye = mc.player.getEyePosition(pt); if (!mc.options.getCameraType().isFirstPerson()) eye = eye.subtract(look.scale(4)); Vec3 d = at.subtract(eye); double yaw = Math.toRadians(mc.player.getViewYRot(pt));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)), up = right.cross(look); double f = d.dot(look); if (f < 0.5) return null; double k = H / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get() * Sight.at(pt)) / 2) / f; return new double[]{d.dot(right) * k, -d.dot(up) * k, k};
    }
    private static Vec3 between(Entity e, float pt) { return new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ())); }

    // ------------------------------------------------------------------ the one who aims
    /** @param msg what the line below says  @param c its colour */
    static void aiming(GuiGraphics g, Minecraft mc, float pt, boolean air, boolean scoped, Component msg, int c) {
        float s = g.guiHeight() / (float) H; g.pose().pushMatrix(); g.pose().scale(s, s); g.pose().translate(g.guiWidth() / s / 2, H / 2f); double half = g.guiWidth() / s / 2; Entity e = ArmsClient.target; float lock = ArmsClient.lock; boolean friend = ArmsClient.friend == 1, held = lock >= 1;
        int col = friend ? GREEN : e == null ? GREY : held ? RED : AMBER; double t = mc.player.tickCount + pt;
        if (!scoped) {
            // the ring of the seeker: what lights up in it is how far the lock has got
            int n = 60; double r = 128 + (e != null && !held && !friend ? 5 * Math.sin(t * 0.5) : 0); for (int i = 0; i < n; i++) { double a = (i + 0.5) / n * Math.PI * 2 - Math.PI / 2; if (i % 15 >= 14 || i % 15 < 1) continue; boolean on = e != null && (friend || i < lock * n); double w = on ? 3.2 : 1.6; bar(g, Math.cos(a) * r - w, Math.sin(a) * r - w, Math.cos(a) * r + w, Math.sin(a) * r + w, on ? col : alpha(GREY, 0.55)); }
            for (int i = 0; i < 4; i++) { double a = i * Math.PI / 2, q = r + (held && (int) t % 6 < 3 ? 4 : 0); bar(g, Math.cos(a) * (q + 10) - (i % 2 == 0 ? 9 : 1.5), Math.sin(a) * (q + 10) - (i % 2 == 0 ? 1.5 : 9), Math.cos(a) * (q + 10) + (i % 2 == 0 ? 9 : 1.5), Math.sin(a) * (q + 10) + (i % 2 == 0 ? 1.5 : 9), e == null ? alpha(GREY, 0.7) : col); }
            bar(g, -2, -2, 2, 2, e == null ? alpha(GREY, 0.8) : col);
        }
        if (e != null) frame(g, mc, pt, e, air, col, lock, friend, held, half, t); else if (!scoped && ArmsClient.range > 0) say(g, Optics.UI, Component.translatable("hud.monolith_f35b.range", (int) ArmsClient.range), 24, 150, 6, 0, GREY);
        if (!air) modes(g, scoped, half); if (ArmsClient.many > 1) { Component n = Component.translatable("hud.monolith_f35b.arm_next", ArmsClient.many, KeyBinds.VTOL.getTranslatedKeyMessage()); float w = wide(n, Optics.UI, 21); double y = scoped ? -296 : 196; bar(g, -w / 2 - 12, y - 20, w / 2 + 12, y + 8, PLATE); say(g, Optics.UI, n, 21, 0, y, 0.5f, 0xFFD4DEE4); }
        if (!scoped && msg != null) { float w = wide(msg, Optics.UI, 27) + 44; bar(g, -w / 2, 236, w / 2, 278, PLATE); bar(g, -w / 2, 276, w / 2, 278, c | 0xFF000000); say(g, Optics.UI, msg, 27, 0, 265, 0.5f, c | 0xFF000000); }
        g.pose().popMatrix();
    }
    /** Corners of its own size round the target, and what is known of it beside them. */
    private static void frame(GuiGraphics g, Minecraft mc, float pt, Entity e, boolean air, int col, float lock, boolean friend, boolean held, double half, double t) {
        double[] q = project(mc, pt, between(e, pt).add(Seeker.middle(e).subtract(e.position()))); if (q == null) return; double open = 1 + (friend ? 0.15 : 1.5 * (1 - lock) * (1 - lock)), w = Mth.clamp(Math.max(e.getBbWidth(), air ? 2.4 : 2) * 0.62 * q[2], 17, 330) * open, h = Mth.clamp(Math.max(e.getBbHeight(), 1.4) * 0.66 * q[2], 15, 280) * open, l = Math.max(10, Math.min(w, h) * 0.42), x = q[0], y = q[1], k = 2; if (Math.abs(x) > half + 60 || Math.abs(y) > H / 2.0 + 60) return;
        int c = held && !friend && (int) t % 8 < 3 ? 0xFFFFD0C4 : col;
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) { double cx = x + i * w, cy = y + j * h; bar(g, Math.min(cx, cx - i * l), cy - k / 2 - 0.5, Math.max(cx, cx - i * l), cy + k / 2 + 0.5, c); bar(g, cx - k / 2 - 0.5, Math.min(cy, cy - j * l), cx + k / 2 + 0.5, Math.max(cy, cy - j * l), c); }
        if (held && !friend) { double b = Math.min(w, h) * 0.5; for (int i = 0; i <= 20; i++) { double f = i / 20.0 * b; for (int j = 0; j < 4; j++) { double a = j < 2 ? f : -f, o = b - f; bar(g, x + a - 1, y + (j % 2 == 0 ? o : -o) - 1, x + a + 1, y + (j % 2 == 0 ? o : -o) + 1, c); } } }       // it has it: a diamond inside
        // the table
        double far = e.distanceTo(mc.player), up = e.getY() - mc.player.getY(); int kmh = (int) Math.round(ArmsClient.pace * 72 / 5) * 5; Component name = Component.literal(e.getName().getString()), nums = Component.literal((int) far + " ").append(Component.translatable("hud.monolith_f35b.optic_m")).append(Component.literal(kmh < 5 ? "" : "  " + kmh)).append(kmh < 5 ? Component.empty() : Component.translatable("hud.monolith_f35b.arm_kmh")).append(air ? Component.translatable("hud.monolith_f35b.arm_high", (int) up) : Component.empty());
        Component whose = Component.translatable("hud.monolith_f35b." + (friend ? "arm_own" : ArmsClient.friend == 0 ? "arm_foe" : "arm_asks")); float a = Math.max(wide(name, Optics.HEAD, 27), Math.max(wide(nums, Optics.UI, 23), wide(whose, Optics.UI, 19) + 96)) + 22; boolean left = x + w + 14 + a > half - 10; double tx = left ? x - w - 14 - a : x + w + 14, ty = Mth.clamp(y - 40, -H / 2.0 + 20, H / 2.0 - 180); if (!air && ty < 10 && ty > -98) ty = -100;      // clear of the long bars of the sight
        bar(g, tx, ty, tx + a, ty + 88, PLATE); bar(g, left ? tx + a - 3 : tx, ty, left ? tx + a : tx + 3, ty + 88, col); say(g, Optics.HEAD, name, 27, tx + 11, ty + 25, 0, 0xFFF2F6F8); say(g, Optics.UI, nums, 23, tx + 11, ty + 52, 0, 0xFFD4DEE4); say(g, Optics.UI, whose, 19, tx + 11, ty + 77, 0, friend ? GREEN : ArmsClient.friend == 0 ? RED : GREY);
        // how strongly it shows: five steps
        float sig = ArmsClient.signal; for (int i = 0; i < 5; i++) { double bx = tx + a - 78 + i * 13, bh = 6 + i * 3.4; bar(g, bx, ty + 77 - bh, bx + 9, ty + 77, sig * 5 > i + 0.15 ? sig > 0.55 ? GREEN : sig > 0.28 ? AMBER : RED : 0x40FFFFFF); }
    }
    /** From above or straight: two fields, the chosen one lit. */
    private static void modes(GuiGraphics g, boolean scoped, double half) {
        double x = scoped ? -300 : -half + 40, y = scoped ? 250 : 60; Component[] n = {Component.translatable("hud.monolith_f35b.arm_top"), Component.translatable("hud.monolith_f35b.arm_flat")};
        for (int i = 0; i < 2; i++) { boolean on = ArmsClient.flat == (i == 1); float w = wide(n[i], Optics.HEAD, 23) + 26; bar(g, x, y, x + w, y + 34, on ? 0xD0FFC14C : PLATE); say(g, Optics.HEAD, n[i], 23, x + 13, y + 25, 0, on ? 0xFF14181A : GREY); x += w + 6; }
        say(g, Optics.UI, Component.literal("[").append(Minecraft.getInstance().options.keySwapOffhand.getTranslatedKeyMessage()).append("]"), 20, x + 4, y + 24, 0, GREY);
    }

    // ------------------------------------------------------------------ the one who is aimed at
    private static CompoundTag eye; private static long seen; private static CompoundTag end; private static long ended;
    private static Entity near; private static int rings;
    /** From the server: somebody has an eye on the machine I sit in. */
    public static void aimed(CompoundTag t) { eye = t; seen = System.currentTimeMillis(); }
    /** From the server: how my shot has ended. */
    public static void over(CompoundTag t) {
        end = t; ended = System.currentTimeMillis(); var mc = Minecraft.getInstance(); boolean hit = t.getStringOr("r", "").equals("hit"); if (mc.player != null) mc.player.playSound(hit ? net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP : net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), hit ? 0.7f : 0.6f, hit ? 0.8f : 0.7f);
    }
    /** Every tick: is one of the missiles in the air coming at me? Helicopters and jets have instruments of their own for that. */
    static void watch(Minecraft mc) {
        near = null; if (mc.player == null || mc.level == null) { sent = 0; return; } follow(mc); Entity v = mc.player.getRootVehicle(); if (!(v instanceof MonolithVehicle) && !Sides.armour(v)) return; double best = 170;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof ShellEntity s && (s.kind() == ShellEntity.JAVELIN || s.kind() == ShellEntity.SAM || s.kind() == ShellEntity.ATGM) && s.tickCount > 4) {
            Vec3 to = v.position().subtract(e.position()), f = s.flight(); double d = to.length(); if (d > best || d < 5) continue; Vec3 flat = new Vec3(to.x, 0, to.z), way = new Vec3(f.x, 0, f.z); if (d > 14 && flat.length() > 4 && way.length() > 0.2 && flat.normalize().dot(way.normalize()) < 0.965) continue; best = d; near = e;
        }
        boolean told = System.currentTimeMillis() - seen < 700; int every = near != null ? 3 : told ? eye.getIntOr("s", 1) > 1 ? 5 : 11 : 0; if (every > 0 && ++rings % every == 0) mc.level.playLocalSound(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(), MonolithF35B.SND_LOCK, SoundSource.PLAYERS, near != null ? 0.6f : 0.4f, near != null ? 1.7f : 0.7f, false);
    }
    // ------------------------------------------------------------------ my own missile on its way
    private static Entity goal; private static Vec3 spot; private static long sent; private static ShellEntity mine;
    /** It has left the tube: after what, or to which point. */
    static void sent(Entity at, Vec3 to) { goal = at; spot = to; sent = System.currentTimeMillis(); mine = null; end = null; }
    private static void follow(Minecraft mc) {
        if (sent == 0) return; long now = System.currentTimeMillis(); if (end != null && ended >= sent || now - sent > 45_000 || goal != null && goal.isRemoved() || goal == null && spot == null) { sent = 0; mine = null; return; }
        if (mine != null && !mine.isRemoved() || now - sent > 1500) return; double best = 50;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof ShellEntity s && (s.kind() == ShellEntity.JAVELIN || s.kind() == ShellEntity.SAM) && s.tickCount < 25 && s.distanceTo(mc.player) < best) { best = s.distanceTo(mc.player); mine = s; }
    }
    /** Is my missile still in the air, and do I see it? For the trials. */
    public static boolean flying() { return sent != 0 && mine != null && !mine.isRemoved(); }
    /** Four corners stay on the target until the server says how it has ended, with how far the missile has still to go; a small mark goes with the missile. */
    static void way(GuiGraphics g, Minecraft mc, float pt) {
        if (sent == 0 || System.currentTimeMillis() - sent < 200) return; Vec3 at = goal != null ? between(goal, pt).add(Seeker.middle(goal).subtract(goal.position())) : spot; float s = g.guiHeight() / (float) H; g.pose().pushMatrix(); g.pose().scale(s, s); g.pose().translate(g.guiWidth() / s / 2, H / 2f);
        double[] q = project(mc, pt, at); boolean see = flying();
        if (q != null && Math.abs(q[1]) < H / 2.0 - 60) {
            double w = goal == null ? 20 : Mth.clamp(Math.max(goal.getBbWidth(), 2) * 0.62 * q[2], 16, 240), h = goal == null ? 20 : Mth.clamp(Math.max(goal.getBbHeight(), 1.4) * 0.66 * q[2], 14, 200);
            for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) { double cx = q[0] + i * w, cy = q[1] + j * h; bar(g, Math.min(cx, cx - i * 9), cy - 1, Math.max(cx, cx - i * 9), cy + 1, AMBER); bar(g, cx - 1, Math.min(cy, cy - j * 9), cx + 1, Math.max(cy, cy - j * 9), AMBER); }
            if (see) { Component c = Component.translatable("hud.monolith_f35b.arm_way", (int) between(mine, pt).distanceTo(at)); float l = wide(c, Optics.UI, 22) + 20; bar(g, q[0] - l / 2, q[1] + h + 8, q[0] + l / 2, q[1] + h + 36, PLATE); say(g, Optics.UI, c, 22, q[0], q[1] + h + 28, 0.5f, AMBER); }
        }
        if (see) { double[] m = project(mc, pt, between(mine, pt)); if (m != null) for (int i = 0; i <= 7; i++) for (int j = 0; j < 4; j++) { double f = j < 2 ? i : -i, o = 7 - i; bar(g, m[0] + f - 1, m[1] + (j % 2 == 0 ? o : -o) - 1, m[0] + f + 1, m[1] + (j % 2 == 0 ? o : -o) + 1, AMBER); } }
        g.pose().popMatrix();
    }
    /** For the trials. */
    public static CompoundTag last() { return end; } public static void forget() { end = null; } public static boolean told() { return eye != null && System.currentTimeMillis() - seen < 700; } public static boolean coming() { return near != null; }
    /** How far I have to turn to look at it. */
    private static double turn(Minecraft mc, float pt, double x, double z) { return Math.toDegrees(Math.atan2(-(x - mc.player.getX()), z - mc.player.getZ())) - mc.player.getViewYRot(pt); }
    static void warnings(GuiGraphics g, Minecraft mc, float pt) {
        long now = System.currentTimeMillis(); boolean told = eye != null && now - seen < 700, back = end != null && now - ended < 3600; if (!told && near == null && !back) return; float s = g.guiHeight() / (float) H; g.pose().pushMatrix(); g.pose().scale(s, s); g.pose().translate(g.guiWidth() / s / 2, 0);
        if (near != null || told) {
            boolean hard = near != null || eye.getIntOr("s", 1) > 1, blink = now / (hard ? 130 : 260) % 2 == 0; Component c = near != null ? Component.translatable("hud.monolith_f35b.arm_incoming", (int) near.distanceTo(mc.player)) : Component.translatable("hud.monolith_f35b.arm_aimed_" + (hard ? "held" : "seek"), Component.translatable("hud.monolith_f35b.arm_kind_" + eye.getIntOr("k", 0))); double to = near != null ? turn(mc, pt, near.getX(), near.getZ()) : turn(mc, pt, eye.getIntOr("x", 0) + 0.5, eye.getIntOr("z", 0) + 0.5);
            int col = hard ? RED : AMBER; float w = wide(c, Optics.HEAD, 34) + 124; int y = 288; bar(g, -w / 2, y, w / 2, y + 56, blink ? alpha(col, 0.55) : PLATE); bar(g, -w / 2, y, w / 2, y + 3, col); bar(g, -w / 2, y + 53, w / 2, y + 56, col); arrow(g, -w / 2 + 36, y + 28, 24, to, 0xFFFFFFFF); say(g, Optics.HEAD, c, 34, 32, y + 40, 0.5f, 0xFFFFFFFF);
        }
        if (back) {
            String r = end.getStringOr("r", "miss"); boolean hit = r.equals("hit"); double age = (now - ended) / 3600.0, a = age < 0.8 ? 1 : (1 - age) / 0.2; String id = end.getStringOr("n", ""); int k = id.indexOf(':'); Component n = id.isEmpty() ? Component.empty() : Component.translatable("entity." + id.replace(':', '.')); if (a > 0.03) {
            Component c = Component.translatable("hud.monolith_f35b.arm_over_" + r).append(hit && k > 0 ? Component.literal(": ").append(n).append(Component.literal("  " + end.getIntOr("m", 0) + " ")).append(Component.translatable("hud.monolith_f35b.optic_m")) : Component.empty()); float w = wide(c, Optics.HEAD, 30) + 48; int col = hit ? GREEN : AMBER;
            bar(g, -w / 2, 690, w / 2, 736, alpha(PLATE, a)); bar(g, -w / 2, 690, -w / 2 + 4, 736, alpha(col, a)); say(g, Optics.HEAD, c, 30, 0, 724, 0.5f, alpha(col, a)); }
        }
        g.pose().popMatrix();
    }
}
