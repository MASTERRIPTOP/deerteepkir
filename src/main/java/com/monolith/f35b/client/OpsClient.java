package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.war.Ops;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;

import static com.monolith.f35b.client.os.Os.L;

/** What an operation shows over the game: its name, the clock, what is to be done now and how many are left. */
public final class OpsClient {
    /** The board, the squads and the plan of one's own, as the server has told them last. */
    public static CompoundTag all = new CompoundTag(); public static long at;
    private OpsClient() { }
    public static void init() { HudElementRegistry.addLast(MonolithF35B.id("ops_hud"), (g, dt) -> hud(g)); }
    public static void leave() { all = new CompoundTag(); }
    public static void hear(String op, CompoundTag t) {
        if (op.equals("ops")) { all = t; at = System.currentTimeMillis(); return; }
        if (t.getBooleanOr("end", false)) { all.remove("mine"); Os.route = null; return; } Os.lead(t.getIntOr("x", 0), t.getIntOr("y", 0), t.getIntOr("z", 0), L(t.getStringOr("ru", ""), t.getStringOr("en", "")));
    }
    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); CompoundTag o = all.getCompoundOrEmpty("mine"); if (o.isEmpty() || mc.player == null || mc.options.hideGui || mc.screen != null) return; int st = o.getIntOr("stage", 0), k = o.getIntOr("kind", 0); if (st == Ops.GATHER || st >= Ops.OVER) return;
        var f = mc.font; long left = o.getLongOr("left", 0) - (System.currentTimeMillis() - at); int need = o.getIntOr("need", 0), have = o.getIntOr("have", 0), x = o.getIntOr("x", 0), z = o.getIntOr("z", 0), ox = o.getIntOr("ox", 0), oz = o.getIntOr("oz", 0); double d = Math.hypot(mc.player.getX() - x, mc.player.getZ() - z);
        String line = switch (st) {
            case Ops.ROAD -> L("До лагеря ", "To the camp ") + (int) d + L(" м", " m");
            case Ops.FIGHT -> switch (k) { case Ops.RAID -> o.getIntOr("fuse", -1) >= 0 ? L("Заряд стоит, назад!", "The charge is set, get back!") : L("Нажми на ящики склада", "Click the crates of the store"); case Ops.HEIST -> L("Сядь за управление", "Take the controls"); case Ops.HUNT -> L("Сними командира в палатке", "Take out the commander in the tent"); default -> L("Волна ", "Wave ") + o.getIntOr("wave", 0) + L(" из ", " of ") + o.getIntOr("guard", 0) + (d > 30 ? L(". Вернись на высоту!", ". Back to the hill!") : ""); };
            default -> k == Ops.HEIST ? L("Сдать технику: ", "Hand it over: ") + (int) Math.hypot(mc.player.getX() - ox, mc.player.getZ() - oz) + L(" м", " m") : L("Уходи: ", "Get away: ") + (int) Math.max(0, 110 - d) + L(" м", " m"); };
        String men = st == Ops.FIGHT && need > 0 ? k == Ops.HOLD ? L("Врагов ", "Foes ") + have : L("Охраны ", "Guards ") + have + "/" + need : "", name = "«" + o.getStringOr("n", "") + "»", time = clock(left); int w = Math.max(116, Math.max(f.width(line), f.width(name) + f.width(time) + 14) + 12), h = men.isEmpty() ? 25 : 35, X = 4, y = Math.max(92, g.guiHeight() / 2 - 48);
        int c = switch (k) { case Ops.RAID -> 0xFFF0904A; case Ops.HEIST -> 0xFF4CD08C; case Ops.HUNT -> 0xFFE8605A; default -> 0xFF5AB4F0; }; g.fill(X, y, X + w, y + h, 0xA00C1414); g.fill(X, y, X + 2, y + h, c); g.drawString(f, name, X + 7, y + 4, c); g.drawString(f, time, X + w - 5 - f.width(time), y + 4, left < 120_000 ? 0xFFFF7A6A : 0xFFE8F0EC); g.drawString(f, line, X + 7, y + 15, 0xFFE8F0EC); if (!men.isEmpty()) g.drawString(f, men, X + 7, y + 25, 0xFF9FB0AA);
    }
    private static String clock(long ms) { long s = Math.max(0, ms / 1000); return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60; }
}
