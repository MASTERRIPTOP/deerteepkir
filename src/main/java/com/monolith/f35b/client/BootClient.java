package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Trunks;
import com.monolith.f35b.physics.Boots;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;

/** The buttons beside the window of a boot, so that no thing has to be dragged across a small screen; and what somebody sees who lies in one. */
public final class BootClient {
    /** The boot I lie in, or null. */
    public static PickupEntity in;
    /** What the server has said about the window that is just being opened, see {@link Trunks#CAR}. */
    private static int about;
    private static float gap, gapOld;

    private BootClient() { }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Trunks.Window.TYPE, (p, ctx) -> about = p.what());
        ScreenEvents.AFTER_INIT.register((mc, s, w, h) -> buttons(mc, s, w, h));
        ClientTickEvents.END_CLIENT_TICK.register(BootClient::tick);
        HudElementRegistry.addFirst(MonolithF35B.id("boot_dark"), (g, dt) -> dark(g, dt.getGameTimeDeltaPartialTick(false)));
    }

    // ------------------------------------------------------------------ buttons
    private static boolean titled(Screen s, String key) { return s.getTitle().getContents() instanceof TranslatableContents t && t.getKey().equals(key); }
    public static void press(int what) { ClientPlayNetworking.send(new Trunks.Press(what)); }
    private static Button button(String key, int what, int x, int y, int w) { return Button.builder(Component.translatable("hud.monolith_f35b." + key), b -> press(what)).bounds(x, y, w, 20).build(); }

    private static void buttons(Minecraft mc, Screen s, int w, int h) {
        if (mc.player == null) return;
        if (s instanceof ContainerScreen c && (titled(s, "hud.monolith_f35b.trunk") || titled(s, "hud.monolith_f35b.locker"))) {
            int high = 114 + c.getMenu().getRowCount() * 18, top = (h - high) / 2, right = (w + 176) / 2 + 4, bw = Math.min(98, w - right - 4);
            var l = Screens.getButtons(s);
            java.util.List<Object[]> want = new java.util.ArrayList<>(java.util.List.of(new Object[]{"trunk_in", Trunks.ALL_IN}, new Object[]{"trunk_out", Trunks.ALL_OUT}, new Object[]{"trunk_sort", Trunks.SORT}));
            if (titled(s, "hud.monolith_f35b.trunk")) { if ((about & Trunks.MAN) != 0) want.add(new Object[]{"trunk_pull", Trunks.PULL}); else if ((about & Trunks.ROOM) != 0) want.add(new Object[]{"trunk_hide", Trunks.HIDE}); }
            int n = want.size();
            if (bw >= 60) for (int i = 0; i < n; i++) l.add(button((String) want.get(i)[0], (Integer) want.get(i)[1], right, Math.max(4, top + 4) + i * 23 + (i == 3 ? 8 : 0), bw));
            else for (int i = 0; i < n; i++) l.add(button((String) want.get(i)[0], (Integer) want.get(i)[1], w / 2 - 110 + i * (222 / n), Math.max(0, top - 22), 222 / n - 2));      // a narrow screen: in a row above the window
        } else if ((s instanceof InventoryScreen || s instanceof CreativeModeInventoryScreen) && mc.player.getVehicle() instanceof Heavy v && Trunks.has(v) && in == null) {
            boolean car = v instanceof PickupEntity; int tall = s instanceof InventoryScreen ? 166 : 136 + 56;
            Screens.getButtons(s).add(button(car ? "trunk_open" : "locker_open", Trunks.OPEN, w / 2 - 55, Math.max(0, (h - tall) / 2 - 22), 110));
        }
    }

    // ------------------------------------------------------------------ in the dark
    private static void tick(Minecraft mc) {
        PickupEntity t = mc.player != null && mc.player.getVehicle() instanceof PickupEntity k && k.stowed(mc.player) ? k : null;
        if (t != in) {
            in = t;
            if (t != null) { boolean front = Boots.of(t.spec.id) != null && Boots.of(t.spec.id).front(); mc.player.setYRot(t.st.q.mcYaw() + (front ? 0 : 180)); mc.player.setXRot(0); gap = gapOld = 1; }
        }
        if (t == null) return;
        if (!mc.options.getCameraType().isFirstPerson()) mc.options.setCameraType(CameraType.FIRST_PERSON);      // from in there nobody sees the car from outside
        gapOld = gap; gap = Mth.clamp(t.vis[PickupEntity.GATE], gap - 0.12f, gap + 0.12f);
    }

    /** Black but for the gap under the lid; when somebody lifts it the light comes in. */
    private static void dark(GuiGraphics g, float pt) {
        if (in == null || Minecraft.getInstance().player == null) return;
        float t = Mth.lerp(pt, gapOld, gap); t = t * t * (3 - 2 * t);
        int w = g.guiWidth(), h = g.guiHeight(), mid = Math.round(h * 0.42f), half = Math.round(h * Mth.lerp(t, 0.052f, 1f)), soft = Math.max(3, h / 28), side = Math.round(w * 0.16f * (1 - t));
        int up = mid - half, down = mid + half, black = 0xFF040405;
        if (up > 0) { g.fill(0, 0, w, up, black); g.fillGradient(0, up, w, up + soft, black, 0x00040405); }
        if (down < h) { g.fill(0, down, w, h, black); g.fillGradient(0, down - soft, w, down, 0x00040405, black); }
        for (int i = 0; i < side; i++) { int a = Math.round(255 * (1 - i / (float) side)); g.fill(i, Math.max(0, up), i + 1, Math.min(h, down), a << 24 | 0x040405); g.fill(w - i - 1, Math.max(0, up), w - i, Math.min(h, down), a << 24 | 0x040405); }
    }
}
