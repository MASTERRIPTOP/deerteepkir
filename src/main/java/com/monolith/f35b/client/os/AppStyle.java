package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.suit.Dress;
import com.monolith.f35b.suit.Style;
import com.monolith.f35b.war.War;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The wardrobe: accessories by place, tried on at once, in any colour; and the callsign. */
public final class AppStyle extends App {
    private static String slot = "hat"; private Map<String, Style.Worn> on = new LinkedHashMap<>(); private String pick = "", was = ""; private final Ui.Field call = new Ui.Field(L("например, Лис", "Fox, say"), 14); private float turn = -25; private int drag = -1; private boolean asked;
    public AppStyle() { wide = 372; high = 220; was = own(); on = new LinkedHashMap<>(Style.read(was)); }
    private static String own() { var p = Minecraft.getInstance().player; String s = p == null ? null : p.getAttached(Style.TYPE); return s == null ? "" : s; }
    @Override public void closed() { Dress.trying = null; }

    private static String slotName(String s) { return switch (s) { case "hat" -> L("Голова", "Head"); case "face" -> L("Лицо", "Face"); case "neck" -> L("Шея", "Neck"); case "chest" -> L("Грудь", "Chest"); case "cloak" -> L("Плащ", "Cloak"); case "back" -> L("Спина", "Back"); case "arm" -> L("Руки", "Hands"); case "belt" -> L("Пояс", "Belt"); case "pal" -> L("Спутник", "Buddy"); default -> L("След", "Trail"); }; }
    private static String tier(String t) { return switch (t) { case "volunteer" -> L("Доброволец", "Volunteer"); case "veteran" -> L("Ветеран", "Veteran"); case "guard" -> L("Гвардеец", "Guard"); default -> L("Легенда", "Legend"); }; }
    private static boolean open(Style.Piece p) { var me = Minecraft.getInstance().player; return Style.open(p, me.getAttached(Style.OWNED), Lands.level(), Lands.tier(), me.hasInfiniteMaterials() || Os.boss); }
    private void send() { Map<String, Style.Worn> m = new LinkedHashMap<>(); on.forEach((k, w) -> { if (open(w.piece())) m.put(k, w); }); was = Style.write(m); Os.send("s.wear", "s", was); }
    static Identifier icon(String id) { return MonolithF35B.id("textures/os/style/" + id + ".png"); }

    @Override
    public void frame(Ui u) {
        if (!asked) { asked = true; Os.send("w.open", "w", "mine"); call.set(Lands.call()); }
        if (Dress.trying == null && !own().equals(was)) { was = own(); on = new LinkedHashMap<>(Style.read(was)); pick = ""; }                     // the screen has been away, and something may have changed
        int X = u.x + 4, Y = u.y + 3, W = u.w - 8, H = u.h - 6, side = Math.min(112, W / 3); Dress.trying = Style.write(on); var me = Minecraft.getInstance().player;
        // the mirror: turned with a finger, or by itself to show the back
        u.soft(X, Y, side, H - 34, 0xFF161F22); if (u.press && u.in(X, Y, side, H - 34)) drag = u.mx; if (!u.held) drag = -1; if (drag >= 0) { turn += (u.mx - drag) * 2.2f; drag = u.mx; } else { float to = slot.equals("back") || slot.equals("cloak") || slot.equals("trail") ? 155 : slot.equals("belt") || slot.equals("arm") ? 40 : -25; turn += Mth.wrapDegrees(to - turn) * 0.06f * (idle(u) ? 1 : 0); }
        doll(u.g, X + 2, Y + 2, X + side - 2, Y + H - 36, (H - 40) * 0.40f, turn, me); u.text(L("Позывной", "Callsign"), X, Y + H - 31, DIM); if (u.field(call, X, Y + H - 21, side - 30, 16) | u.button("OK", X + side - 28, Y + H - 21, 28, 16)) { Os.send("s.name", "n", call.get()); u.focus = null; }
        int x = X + side + 6, w = W - side - 6, n = Style.SLOTS.size(), cols = 5, bw = (w + 2) / cols; for (int i = 0; i < n; i++) if (u.button(slotName(Style.SLOTS.get(i)), x + i % cols * bw, Y + i / cols * 15, bw - 2, 13, true, slot.equals(Style.SLOTS.get(i)))) { slot = Style.SLOTS.get(i); pick = on.containsKey(slot) ? on.get(slot).piece().id() : ""; touched = System.currentTimeMillis() - 9999; }
        int y = Y + 32; List<Style.Piece> l = new ArrayList<>(); for (Style.Piece p : Style.ALL.values()) if (p.slot().equals(slot)) l.add(p); int cell = 30, per = Math.max(1, (w - 4) / cell), area = H - 32 - 46, o = u.roll("style" + slot, x, y, w, area, (l.size() + per) / per * cell);
        for (int i = 0; i <= l.size(); i++) {
            int a = x + i % per * cell, b = y + i / per * cell - o; Style.Piece p = i == 0 ? null : l.get(i - 1); Style.Worn now = on.get(slot); boolean sel = p == null ? now == null : now != null && now.piece() == p, may = p == null || open(p); u.soft(a, b, cell - 2, cell - 2, sel ? mix(CARD2, Os.accent(), 0.45f) : u.in(a, b, cell - 2, cell - 2) ? CARD2 : CARD);
            if (p == null) { u.box(a + 9, b + 13, 10, 2, DIM); } else { if (slot.equals("trail")) u.mid(switch (p.id()) { case "snow" -> "❄"; case "hearts" -> "❤"; case "notes" -> "♪"; case "sparks" -> "✦"; case "leaves" -> "♣"; default -> "▲"; }, a, b + 10, cell - 2, switch (p.id()) { case "hearts" -> 0xFFE8605A; case "leaves" -> 0xFFE89ABA; case "sparks" -> 0xFF8AC8F0; case "ember" -> 0xFFF09A3A; case "notes" -> 0xFF7FD7A0; default -> INK; }); else u.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, icon(p.id()), a + 2, b + 2, 0f, 0f, 24, 24, 48, 48, 48, 48, may ? 0xFFFFFFFF : 0xFF70787A); if (!may) { u.box(a + cell - 11, b + cell - 10, 7, 6, 0xFFF0B04A); u.box(a + cell - 10, b + cell - 13, 1, 3, 0xFFF0B04A); u.box(a + cell - 6, b + cell - 13, 1, 3, 0xFFF0B04A); u.box(a + cell - 10, b + cell - 13, 5, 1, 0xFFF0B04A); } }
            u.spot(p == null ? "none" : "st:" + p.id(), a, b, cell - 2, cell - 2);
            if (u.tapped(a, b, cell - 2, cell - 2)) { if (p == null) { on.remove(slot); pick = ""; send(); } else { pick = p.id(); on.put(slot, new Style.Worn(p, now != null && now.piece() == p ? now.colour() : Math.max(0, p.dye()))); if (may) send(); } }
        }
        u.rolled(); int fy = Y + H - 42; Style.Piece p = Style.ALL.get(pick); if (p == null || !p.slot().equals(slot)) { u.text(L("Выбери вещь, она сразу появится на тебе", "Choose a thing and you will wear it at once"), x, fy + 12, DIM, w); return; }
        Style.Worn now = on.get(slot); if (p.dye() >= 0 && now != null) { int k = Math.min(15, (w - 1) / Style.DYE.length); for (int i = 0; i < Style.DYE.length; i++) { int a = x + i * k; if (now.colour() == i) u.box(a - 1, fy - 1, k, 13, 0xFFF4FAF6); u.box(a, fy, k - 2, 11, 0xFF000000 | Style.DYE[i]); u.spot("dye:" + i, a, fy, k - 2, 11); if (u.tapped(a, fy, k - 1, 12)) { on.put(slot, new Style.Worn(p, i)); if (open(p)) send(); } } }
        boolean may = open(p); u.text(L(p.ru(), p.en()), x, fy + 20, INK, w - 96); String how = may ? p.free() ? L("для всех", "for everybody") : Style.season(p) && p.price() > 0 ? L("бесплатно до 15 января", "free until the 15th of January") : L("твоё", "yours") : p.price() > 0 ? L("у тебя ", "you have ") + Lands.num(Lands.money()) + L(" кр", " cr") : p.level() > 0 ? L("откроется на уровне ", "opens at level ") + p.level() : L("статус: ", "status: ") + tier(p.tier()); u.text(how, x, fy + 31, may ? GREEN : AMBER, w - 96);
        if (!may && p.price() > 0) { if (u.button(L("Купить ", "Buy ") + Lands.num(p.price()), x + w - 92, fy + 21, 92, 17, Lands.money() >= p.price(), true)) { Os.send("s.buy", "id", p.id()); buying = p.id(); } } else if (may && now != null && now.piece() == p && u.button(L("Снять", "Take off"), x + w - 92, fy + 21, 92, 17)) { on.remove(slot); pick = ""; send(); }
        if (!buying.isEmpty() && Style.ALL.get(buying) != null && open(Style.ALL.get(buying))) { buying = ""; send(); }
    }
    private String buying = ""; private long touched; private boolean idle(Ui u) { if (drag >= 0) touched = System.currentTimeMillis(); return System.currentTimeMillis() - touched > 2500; }

    /** A figure in a window, turned as one likes. */
    static void doll(GuiGraphics g, int x0, int y0, int x1, int y1, float size, float turn, LivingEntity e) {
        @SuppressWarnings("unchecked") EntityRenderer<LivingEntity, EntityRenderState> r = (EntityRenderer<LivingEntity, EntityRenderState>) (EntityRenderer<?, ?>) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e); EntityRenderState s = r.createRenderState(e, 1f); s.lightCoords = 0xF000F0; s.shadowPieces.clear(); s.outlineColor = 0; s.nameTag = null;
        if (s instanceof LivingEntityRenderState l) { l.bodyRot = 180 + turn; l.yRot = 0; l.xRot = 0; l.boundingBoxWidth /= l.scale; l.boundingBoxHeight /= l.scale; l.scale = 1; } Quaternionf q = new Quaternionf().rotateZ(Mth.PI), tilt = new Quaternionf().rotateX(0.10f); q.mul(tilt);
        g.submitEntityRenderState(s, size, new Vector3f(0, s.boundingBoxHeight / 2 + 0.0625f, 0), q, tilt, x0, y0, x1, y1);
    }
}
