package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.ChargeEntity;
import com.monolith.f35b.item.ChargeItem;
import com.monolith.f35b.item.DetonatorItem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * What the man with the button sees: a mark on every charge of his, how far it is, whether it listens yet and whether his signal reaches it.
 * The server says where they are; a charge that is in sight is followed by its own picture, so the mark rides on a moving tank.
 */
public final class ChargeClient {
    /** flags: 1 a sticky grenade, 2 armed, 4 in this world, 8 already going */
    public record Mark(int id, double x, double y, double z, int flags) { }
    private static List<Mark> marks = List.of();
    private static int max = 12, reach = 250;

    private ChargeClient() { }

    public static void init() {
        EntityRendererRegistry.register(MonolithF35B.CHARGE, ChargeRenderer::new);
        HudElementRegistry.addLast(MonolithF35B.id("charge_hud"), ChargeClient::hud);
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> marks = List.of()));
    }

    /** A charge or the button is in his hand: the use key is theirs, and must not open the hatch of the machine he is looking at. */
    public static boolean busy(Player p) {
        return p.getMainHandItem().getItem() instanceof ChargeItem || p.getMainHandItem().getItem() instanceof DetonatorItem || DetonatorItem.asked(p, InteractionHand.MAIN_HAND);
    }

    /** How many of his charges are out, as the server last said. */
    public static int count() { return marks.size(); }
    public static List<Mark> marks() { return marks; }

    public static void told(CompoundTag t) {
        int[] q = t.getIntArray("c").orElse(new int[0]);
        List<Mark> l = new ArrayList<>();
        for (int i = 0; i + 4 < q.length; i += 5) l.add(new Mark(q[i], q[i + 1] / 4.0, q[i + 2] / 4.0, q[i + 3] / 4.0, q[i + 4]));
        marks = List.copyOf(l); max = t.getIntOr("max", 12); reach = t.getIntOr("reach", 250);
    }

    private static final int GREEN = 0xFF7CFFB4, AMBER = 0xFFFFC24A, RED = 0xFFFF5A4A, DIM = 0xFF9AA7A0, BACK = 0x90101418;

    private static void hud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) return;
        boolean button = mc.player.getMainHandItem().getItem() instanceof DetonatorItem || mc.player.getOffhandItem().getItem() instanceof DetonatorItem;
        boolean block = mc.player.getMainHandItem().getItem() instanceof ChargeItem;
        if (!button && !block) return;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), h = g.guiHeight(), ready = 0;
        Vec3 eye = mc.player.getEyePosition(pt);
        for (Mark m : marks) {
            if ((m.flags & 4) == 0) continue;
            Vec3 at = mc.level.getEntity(m.id) instanceof ChargeEntity c ? c.getPosition(pt).add(0, ChargeEntity.MID, 0) : new Vec3(m.x, m.y, m.z);
            double far = at.distanceTo(eye);
            boolean in = far <= reach, armed = (m.flags & 2) != 0, going = (m.flags & 8) != 0;
            if (in && armed && !going) ready++;
            if (!button) continue;
            int[] s = HullClient.screen(mc, at, pt);
            if (s == null) continue;
            int c = going ? 0xFFFFFFFF : !in ? DIM : !armed ? AMBER : RED, x = s[0], y = s[1];
            for (int i = 0; i <= 4; i++) { g.fill(x - 4 + i, y - i, x - 3 + i, y - i + 1, c); g.fill(x + 4 - i, y - i, x + 5 - i, y - i + 1, c); g.fill(x - 4 + i, y + i, x - 3 + i, y + i + 1, c); g.fill(x + 4 - i, y + i, x + 5 - i, y + i + 1, c); }   // a diamond
            if (in && armed) g.fill(x, y, x + 1, y + 1, c);
            String d = (int) Math.round(far) + com.monolith.f35b.client.os.Os.L(" м", " m");
            g.drawString(mc.font, d, x + 8, y - 4, c, true);
        }
        // the panel in the corner, above the one of the launcher
        Component top = Component.translatable("hud.monolith_f35b.det_count", marks.size() + "/" + max, ready);
        Component key = button ? Component.translatable("hud.monolith_f35b.det_keys", mc.options.keyUse.getTranslatedKeyMessage()) : Component.translatable("hud.monolith_f35b.c4_keys", mc.options.keyUse.getTranslatedKeyMessage());
        int right = w - 8, y0 = h - 96, wide = Math.max(mc.font.width(top), mc.font.width(key));
        g.fill(right - wide - 5, y0 - 4, right + 3, y0 + 24, BACK);
        g.drawString(mc.font, top, right - mc.font.width(top), y0, ready > 0 ? GREEN : marks.isEmpty() ? DIM : AMBER, true);
        g.drawString(mc.font, key, right - mc.font.width(key), y0 + 12, DIM, true);
    }
}
