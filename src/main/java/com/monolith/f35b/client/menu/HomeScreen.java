package com.monolith.f35b.client.menu;

import com.monolith.f35b.MonolithF35B;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.storage.LevelSummary;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * The first screen of the game. A machine of the arsenal turns on its stand and gives way to the next one; the hand can turn it.
 * The way into the battle is one large button that says how many are there already; where the last world was left is one touch away;
 * everything else is tiles large enough for a thumb. Without the models (a weak telephone, a locked copy) the pictures of the old menu are behind it.
 */
public final class HomeScreen extends TitleScreen {
    /** Something that can be pressed, in units: where it is and what it does. */
    private record Hit(String id, float x, float y, float w, float h, Runnable go) { boolean has(float px, float py) { return px >= x && px < x + w && py >= y && py < y + h; } }
    private final List<Hit> hits = new ArrayList<>();
    private final float[] hot = new float[32];
    private int focus = -1, over = -1;
    private float shown, came, yaw = 0.62f, turn, heroAt = -1;
    private boolean grab; private long idle; private int hero, slow;
    private static final String[] STARS = {"f35b", "t90m", "ka52", "su57", "himars", "kf51", "b2", "m2a3", "taiga", "mi28", "m1a2", "su35", "btr82", "patrol"};
    private static List<Catalog.Entry> heroes;
    private static int firstHero = -1;
    // the server behind the large button and the world that was played last
    private static volatile ServerData answer; private static volatile long answerAt; private static volatile boolean failed;
    private static ServerStatusPinger pinger; private static long asked;
    private static volatile String worldId, worldName;
    private java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> face;

    /** For the tests: what can be pressed now, and what stands on the turntable. */
    public int buttons() { return hits.size(); }
    public String names() { StringBuilder b = new StringBuilder(); for (Hit h : hits) b.append(h.id).append(' '); return b.toString().trim(); }
    /** For the tests: where a button stands, in the units of the menu: left, top, right, bottom. Nothing when there is no such button. */
    public float[] where(String id) { for (Hit h : hits) if (h.id.equals(id)) return new float[]{h.x, h.y, h.x + h.w, h.y + h.h}; return null; }
    public boolean press(String id) { for (Hit h : hits) if (h.id.equals(id)) { h.go.run(); return true; } return false; }
    public String star() { Catalog.Entry e = star0(); return e == null ? "" : e.id; }
    public static boolean threeD() { return Menu.live && heroes != null && !heroes.isEmpty() && !com.monolith.f35b.guard.Guard.locked(); }

    @Override
    protected void init() {
        Menu.listed();
        if (heroes == null) { heroes = new ArrayList<>(); try { for (String id : STARS) for (Catalog.Entry e : Catalog.all()) if (e.id.equals(id)) heroes.add(e); } catch (RuntimeException e) { System.err.println("[monolith_f35b] menu: " + e); } }
        if (firstHero < 0) firstHero = heroes.isEmpty() ? 0 : (int) (System.currentTimeMillis() / 1000 % heroes.size());
        if (heroAt < 0) { hero = firstHero; heroAt = Menu.time(); }
        worlds();
        try { face = minecraft.getSkinManager().createLookup(minecraft.getGameProfile(), false); } catch (RuntimeException e) { face = null; }
    }
    @Override public void tick() { if (pinger != null) pinger.tick(); ping(); }
    @Override public void removed() { if (pinger != null) pinger.removeAll(); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) { }

    // ------------------------------------------------------------------ what is known of the world outside
    private void ping() {
        Minecraft mc = minecraft;
        if (Menu.server.isEmpty() || !mc.allowsMultiplayer()) return;
        long now = System.currentTimeMillis();
        if (now - asked < 30_000) return;
        asked = now; failed = false;
        if (pinger == null) pinger = new ServerStatusPinger();
        ServerStatusPinger pg = pinger; boolean fast = mc.options.useNativeTransport();
        ServerData d = new ServerData(Menu.serverName, Menu.server, ServerData.Type.OTHER);
        Util.ioPool().execute(() -> {
            try { pg.pingServer(d, () -> { }, () -> { answer = d; answerAt = System.currentTimeMillis(); }, EventLoopGroupHolder.remote(fast)); }
            catch (Exception | LinkageError e) { failed = true; }
        });
    }
    /** The line under "into battle": how many are on, or that nobody answers. */
    private Component status() {
        long now = System.currentTimeMillis(); ServerData d = answer;
        if (d != null && now - answerAt < 75_000) return d.players == null ? Menu.t("status.up", d.ping) : Menu.t("status.online", d.players.online(), d.players.max(), d.ping);
        if (failed || now - asked > 8_000) return Menu.t("status.off");
        return Menu.t("status.wait");
    }
    private void worlds() {
        try {
            Minecraft mc = minecraft; var found = mc.getLevelSource().findLevelCandidates();
            mc.getLevelSource().loadLevelSummaries(found).thenAccept(l -> {
                LevelSummary best = null;
                for (LevelSummary s : l) if (!s.isDisabled() && !s.isLocked() && !s.requiresManualConversion() && (best == null || s.getLastPlayed() > best.getLastPlayed())) best = s;
                worldId = best == null ? null : best.getLevelId(); worldName = best == null ? null : best.getLevelName();
            }).exceptionally(e -> { worldId = null; return null; });
        } catch (RuntimeException e) { worldId = null; }
    }

    // ------------------------------------------------------------------ what the buttons do
    private void click(float pitch) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(MonolithF35B.SND_SERVO, pitch, 0.55f)); }
    private void battle() { Minecraft mc = minecraft; ConnectScreen.startConnecting(this, mc, ServerAddress.parseString(Menu.server), new ServerData(Menu.serverName, Menu.server, ServerData.Type.OTHER), false, null); }
    private void resume() { String id = worldId; if (id == null) minecraft.setScreen(new SelectWorldScreen(this)); else minecraft.createWorldOpenFlows().openWorld(id, () -> minecraft.setScreen(this)); }
    private void web(String url) { if (url.startsWith("https://")) ConfirmLinkScreen.confirmLinkNow(this, URI.create(url)); }
    private Catalog.Entry star0() { return heroes == null || heroes.isEmpty() ? null : heroes.get(Math.floorMod(hero, heroes.size())); }
    private void arsenal() { ArsenalScreen a = new ArsenalScreen(this); Catalog.Entry e = star0(); if (e != null && threeD()) a.open(e.group, e.id); minecraft.setScreen(a); }

    private float unit() { return Menu.H / (float) height; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        Minecraft mc = minecraft;
        shown = Math.min(1, shown + dt * 0.05f); came = Math.min(1, came + dt * 0.07f);
        float t = Menu.time(), a = Mth.clamp(shown * 2, 0, 1), in = 1 - (1 - came) * (1 - came);
        int w = (int) Menu.wide(g) + 1; float ux = mx * unit(), uy = my * unit();
        float left = Math.max(48, w * 0.045f), col = Math.min(540, w - left - 40);
        boolean live = threeD();
        // a telephone that cannot keep up gets the pictures instead
        if (live && shown >= 1) { if (mc.getFps() > 0 && mc.getFps() < 14) { if (++slow > 240) Menu.live = false; } else slow = Math.max(0, slow - 2); }
        if (live) {
            if (t - heroAt > 14 && !grab && heroes.size() > 1) { hero++; heroAt = t; came = 0; }
            if (!grab && System.nanoTime() - idle > 1_500_000_000L) turn += (0.011f - turn) * 0.05f; else if (!grab) turn *= 0.94f;
            if (!grab) yaw += turn * dt * 1.6f;
            float shift = Math.min(w * 0.17f, 300);
            Menu.hall(g, 0.16f, shift);
            g.nextStratum();
            int dx = Math.round(shift / unit());
            g.guiRenderState.submitPicturesInPictureState(new Showcase.Shown(star0(), yaw + (1 - in) * 1.2f, 0.75f + 0.05f * in, t, dx, 0, dx + width, height, null, PictureInPictureRenderState.getBounds(dx, 0, dx + width, height, null)));
            g.nextStratum();
        } else Menu.backdrop(g, mx / (float) width, my / (float) height);
        Menu.begin(g);
        Menu.shade(g, 0, (int) (left + col + 330), false, 0xF4040506); g.fillGradient(0, 0, w, 150, 0xA0040506, 0x00040506); g.fillGradient(0, Menu.H - 200, w, Menu.H, 0x00040506, 0xE0040506);
        Menu.sparks(g, live ? 22 : 46, live ? 0.5f : 0.9f);
        int ink = (int) (a * 255) << 24;
        hits.clear(); over = -1;

        // the name, with a glint that runs over it now and then
        float x = left - 4, gap = 4 + 22 * (1 - a) * (1 - a); String name = "MONOLITH"; float run = t % 9 * 420 - 200;
        for (int i = 0; i < name.length(); i++) {
            float lit = Math.max(0, 1 - Math.abs(x - left + 40 - run) / 130);
            Menu.head(g, Component.literal(name.substring(i, i + 1)), 104, x + 3, 150 + 4, 0, (int) (a * 150) << 24);
            x += Menu.head(g, Component.literal(name.substring(i, i + 1)), 104, x, 150, 0, Menu.mix(0xF1EDE4, 0xFFC46A, lit) | ink) + gap;
        }
        g.fill((int) left, 170, (int) (left + (x - gap - left) * a), 174, 0xFFB03A | ink);
        Menu.spread(g, Menu.upper(Menu.t("subtitle")), 23, left, 204, 4.2f, 0xFFC87A | ink);

        // into battle: one button for the thumb
        boolean server = !Menu.server.isEmpty() && mc.allowsMultiplayer(), world = worldId != null;
        float y = 236;
        Component big = server ? Menu.t("battle") : world ? Menu.t("continue") : Menu.t("first");
        Component small = server ? Component.literal(Menu.serverName + "  ·  ").append(status()) : world ? Component.literal("«" + worldName + "»") : Menu.t("first.note");
        primary(g, "play", left, y, col, 98, big, small, server ? this::battle : world ? this::resume : () -> mc.setScreen(new SelectWorldScreen(this)), ux, uy, dt, a);
        y += 108;
        if (server && world) { slim(g, "resume", left, y, col, 42, 0, Component.literal(Menu.t("continue").getString() + ":  «" + worldName + "»"), this::resume, ux, uy, dt, a); y += 52; }

        // the rest: tiles
        record Tile(String key, int icon, Component note, Runnable go) { }
        List<Tile> tiles = new ArrayList<>();
        tiles.add(new Tile("single", 1, Menu.t("single.note"), () -> mc.setScreen(new SelectWorldScreen(this))));
        if (mc.allowsMultiplayer()) tiles.add(new Tile("multi", 2, Menu.t("multi.note"), () -> mc.setScreen(new JoinMultiplayerScreen(this))));
        tiles.add(new Tile("arsenal", 3, Menu.t("arsenal.note"), this::arsenal));
        tiles.add(new Tile("options", 4, Menu.t("options.note"), () -> mc.setScreen(new OptionsScreen(this, mc.options))));
        if (Menu.has("iris")) tiles.add(new Tile("shaders", 5, Menu.t("shaders.note"), () -> mc.setScreen(Menu.shaders(this))));
        if (Menu.has("modmenu")) tiles.add(new Tile("mods", 6, Menu.t("mods.note"), () -> mc.setScreen(Menu.mods(this))));
        tiles.add(new Tile("models", 7, Menu.t("far_" + Menu.detail()), Menu::nextDetail));
        // the small ones under them: the way out and where the others are. They are counted first: what does not fit the column goes to a second row, and the tiles give it the room.
        record Pill(String id, int icon, Component c, Runnable go) { }
        List<Pill> pills = new ArrayList<>();
        pills.add(new Pill("quit", 8, Menu.t("quit"), mc::stop));
        if (Menu.site.startsWith("https://")) pills.add(new Pill("site", 9, Menu.t("site"), () -> web(Menu.site)));
        if (Menu.discord.startsWith("https://")) pills.add(new Pill("discord", 10, Component.literal("Discord"), () -> web(Menu.discord)));
        if (Menu.telegram.startsWith("https://")) pills.add(new Pill("telegram", 11, Component.literal("Telegram"), () -> web(Menu.telegram)));
        if (Menu.instagram.startsWith("https://")) pills.add(new Pill("instagram", 14, Component.literal("Instagram"), () -> web(Menu.instagram)));
        if (Menu.facebook.startsWith("https://")) pills.add(new Pill("facebook", 15, Component.literal("Facebook"), () -> web(Menu.facebook)));
        int prows = 1; float taken = 0;
        for (Pill p : pills) { float pw = pillWide(p.c); if (taken > 0 && taken + pw > col) { prows++; taken = 0; } taken += pw + 8; }
        int rows = (tiles.size() + 1) / 2; float room = Menu.H - 96 - (prows - 1) * 52 - y, th = Math.min(88, (room - (rows - 1) * 10) / rows), tw = (col - 10) / 2;
        for (int i = 0; i < tiles.size(); i++) {
            Tile q = tiles.get(i);
            tile(g, q.key, left + i % 2 * (tw + 10), y + i / 2 * (th + 10), tw, th, q.icon, Menu.t(q.key), q.note, q.go, ux, uy, dt, a, i);
        }
        y += rows * (th + 10) + 2;
        float px = left;
        for (Pill p : pills) { if (px > left && px - left + pillWide(p.c) > col) { px = left; y += 52; } px += pill(g, p.id, px, y, p.icon, p.c, p.go, ux, uy, dt, a) + 8; }

        // who plays
        g.fill(w - 44 - 52, 30, w - 44, 82, 0x101214 | (int) (a * 190) << 24);
        if (face != null) { g.pose().pushMatrix(); g.pose().translate(w - 44 - 48, 34); g.pose().scale(44 / 8f, 44 / 8f); PlayerFaceRenderer.draw(g, face.get(), 0, 0, 8); g.pose().popMatrix(); }
        Menu.text(g, Component.literal(mc.getUser().getName()), 25, w - 44 - 64, 56, 1, 0xF4F1EA | ink); Menu.text(g, Menu.t("soldier"), 17, w - 44 - 64, 78, 1, 0xFFB03A | (int) (a * 200) << 24);

        // what is new, said once and briefly
        String mod = FabricLoader.getInstance().getModContainer("monolith_f35b").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
        if (w - (left + col) > 620) {
            float nx = w - 44, ny = 132; int na = (int) (a * 235) << 24;
            if (!live) { int x0 = (int) nx - 420, sh = (int) (a * 0x9C) << 24; g.fillGradient(x0, (int) ny - 26, w, (int) ny + 54, 0x00040506, 0x040506 | sh); g.fillGradient(x0, (int) ny + 54, w, (int) ny + 132, 0x040506 | sh, 0x00040506); }      // a photograph behind it may be bright
            Menu.head(g, Component.literal(Menu.upper(Menu.t("new_title", mod))), 19, nx, ny, 1, 0xFFB03A | na);
            for (int i = 1; i <= 4; i++) Menu.text(g, Menu.t("new_" + i), 18, nx, ny + 4 + i * 23, 1, 0xDAD6CC | (int) (a * 215) << 24);
        }

        // what stands on the turntable
        if (live) {
            Catalog.Entry e = star0(); int ea = (int) (in * a * 255) << 24; float sx = 30 * (1 - in), ex = w - 44 + sx, ey = Menu.H - 132;
            Component en = Component.literal(Menu.upper(e.brief()));
            float fw = font.width(en.copy().withStyle(q -> q.withFont(com.monolith.f35b.client.Optics.HEAD))) * 42 / 16f, k = Math.min(1, 520 / Math.max(1, fw));
            Menu.head(g, en, 42 * k, ex, ey, 1, 0xF4F1EA | ea);
            String facts = Menu.t("group." + e.group).getString() + (e.mass > 0 ? "  ·  " + (e.mass >= 1000 ? Menu.t("tons", String.valueOf(Math.round(e.mass / 1000f))).getString() : Menu.t("kilos", e.mass).getString()) : "") + (e.kmh > 0 ? "  ·  " + Menu.t("kmh", e.kmh).getString() : "");
            Menu.text(g, Component.literal(facts), 20, ex, ey + 28, 1, 0xFFB03A | ea);
            float bw = 236, bx = w - 44 - bw, by = Menu.H - 88; int n = hits.size(); boolean on = hit("star", bx, by, bw, 42, this::arsenal, ux, uy, dt);
            g.fill((int) bx, (int) by, (int) (bx + bw), (int) by + 42, Menu.mix(0x101214, 0xFFB03A, hot[n]) | (int) (a * (150 + 90 * hot[n])) << 24); g.fill((int) bx, (int) by + 40, (int) (bx + bw), (int) by + 42, 0xFFB03A | ink);
            Menu.head(g, Component.literal(Menu.upper(Menu.t("to_arsenal"))), 21, bx + bw / 2 - 10, by + 28, 0.5f, Menu.mix(0xF4F1EA, 0x14100A, hot[n]) | ink); Menu.icon(g, 12, bx + bw - 36, by + 9, 24, Menu.mix(0xFFB03A, 0x14100A, hot[n]) | ink);
            for (int i = 0; i < heroes.size(); i++) { boolean me = i == Math.floorMod(hero, heroes.size()); g.fill((int) (bx - 14 - (heroes.size() - i) * 14), (int) by + 18, (int) (bx - 14 - (heroes.size() - i) * 14) + (me ? 10 : 6), (int) by + 22, (me ? 0xFFB03A : 0x80A9A69D & 0xFFFFFF) | (int) (a * (me ? 255 : 130)) << 24); }
            if (on && !grab) over = n;
        }
        if (com.monolith.f35b.guard.Guard.locked() && Menu.live) Menu.text(g, Menu.t("locked"), 19, w - 44, Menu.H - 60, 1, 0xC0FFC87A);

        // the line at the bottom
        Menu.text(g, Component.literal("Minecraft " + SharedConstants.getCurrentVersion().name() + "   ·   MONOLITH " + mod + "   ·   " + Menu.t("mods_count", FabricLoader.getInstance().getAllMods().size()).getString()), 18, left, Menu.H - 22, 0, 0xB0C9C5BB);
        Menu.end(g);
        if (shown < 1) g.fill(0, 0, width, height, (int) (Math.max(0, 1 - shown * 2.4f) * 255) << 24);
    }

    /** Remembers a place that can be pressed and says whether the hand or the arrow keys are on it; its glow follows. */
    private boolean hit(String id, float x, float y, float w, float h, Runnable go, float ux, float uy, float dt) {
        int n = hits.size(); Hit q = new Hit(id, x, y, w, h, go); hits.add(q);
        boolean on = shown > 0.5f && (q.has(ux, uy) && !grab || focus == n);
        if (n < hot.length) { if (on && hot[n] < 0.02f && q.has(ux, uy)) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(MonolithF35B.SND_LOCK, 1.9f, 0.10f)); hot[n] += ((on ? 1 : 0) - hot[n]) * Math.min(1, dt * 0.35f + 0.08f); }
        if (on) over = n;
        return on;
    }
    private void primary(GuiGraphics g, String id, float x, float y, float w, float h, Component big, Component small, Runnable go, float ux, float uy, float dt, float a) {
        int n = hits.size(); hit(id, x, y, w, h, go, ux, uy, dt); float k = n < hot.length ? hot[n] : 0, grow = 4 * k; int ink = (int) (a * 255) << 24;
        g.fillGradient((int) (x - grow), (int) (y - grow), (int) (x + w + grow), (int) (y + h + grow), Menu.mix(0xFFB03A, 0xFFC860, k) | ink, Menu.mix(0xE08A1E, 0xFFB03A, k) | ink);
        g.fill((int) (x - grow), (int) (y + h + grow - 5), (int) (x + w + grow), (int) (y + h + grow), 0xB06A10 | ink);
        float pulse = 0.5f + 0.5f * Mth.sin(Menu.time() * 2.2f);
        Menu.icon(g, 0, x + 22, y + h / 2 - 27, 54, 0x14100A | ink);
        Menu.head(g, Component.literal(Menu.upper(big)), 50, x + 92, y + 56, 0, 0x14100A | ink);
        Menu.text(g, small, 19, x + 94, y + 82, 0, 0x3A2A10 | ink);
        Menu.icon(g, 12, x + w - 58 + 6 * k + 3 * pulse, y + h / 2 - 20, 40, 0x14100A | (int) (a * (170 + 85 * k)) << 24);
    }
    private void slim(GuiGraphics g, String id, float x, float y, float w, float h, int icon, Component c, Runnable go, float ux, float uy, float dt, float a) {
        int n = hits.size(); hit(id, x, y, w, h, go, ux, uy, dt); float k = n < hot.length ? hot[n] : 0; int ink = (int) (a * 255) << 24;
        g.fill((int) x, (int) y, (int) (x + w), (int) (y + h), Menu.mix(0x14171A, 0x2A2418, k) | (int) (a * 215) << 24); g.fill((int) x, (int) y, (int) x + 4, (int) (y + h), 0xFFB03A | (int) (a * (120 + 135 * k)) << 24);
        Menu.icon(g, icon, x + 16, y + h / 2 - 11, 22, Menu.mix(0xFFB03A, 0xFFD890, k) | ink);
        float fw = font.width(c.copy().withStyle(q -> q.withFont(com.monolith.f35b.client.Optics.UI))) * 22 / 16f, s = Math.min(1, (w - 70) / Math.max(1, fw));
        Menu.text(g, c, 22 * s, x + 52, y + h / 2 + 8, 0, Menu.mix(0xDAD6CC, 0xFFFFFF, k) | ink);
    }
    private void tile(GuiGraphics g, String id, float x, float y, float w, float h, int icon, Component name, Component note, Runnable go, float ux, float uy, float dt, float a, int order) {
        int n = hits.size(); hit(id, x, y, w, h, go, ux, uy, dt); float k = n < hot.length ? hot[n] : 0;
        float come = Mth.clamp(shown * 2.6f - 0.25f - order * 0.07f, 0, 1); come = 1 - (1 - come) * (1 - come); if (come <= 0.01f) return;
        float sx = x - 30 * (1 - come); int ink = (int) (come * a * 255) << 24;
        g.fill((int) sx, (int) y, (int) (sx + w), (int) (y + h), Menu.mix(0x101214, 0x262019, k) | (int) (come * a * (190 + 40 * k)) << 24);
        g.fill((int) sx, (int) (y + h * (0.5f - 0.5f * k)), (int) sx + 4, (int) (y + h * (0.5f + 0.5f * k)), 0xFFB03A | ink); g.fill((int) sx, (int) (y + h - 2), (int) (sx + w), (int) (y + h), 0xFFFFFF | (int) (come * a * 18) << 24);
        float is = Math.min(40, h - 30);
        Menu.icon(g, icon, sx + 18 + 4 * k, y + h / 2 - is / 2, is, Menu.mix(0xC9C5BB, 0xFFB03A, k) | ink);
        float tx = sx + 30 + is + 4 * k, room = w - (tx - sx) - 10, base = y + h / 2 + (note == null ? 9 : -1);
        Component up = Component.literal(Menu.upper(name)); float fw = font.width(up.copy().withStyle(q -> q.withFont(com.monolith.f35b.client.Optics.HEAD))) * 25 / 16f, s = Math.min(1, room / Math.max(1, fw));
        Menu.head(g, up, 25 * s, tx, base, 0, Menu.mix(0xDAD6CC, 0xFFFFFF, k) | ink);
        if (note != null) { float nw = font.width(note.copy().withStyle(q -> q.withFont(com.monolith.f35b.client.Optics.UI))) * 17 / 16f, ns = Math.min(1, room / Math.max(1, nw)); Menu.text(g, note, 17 * ns, tx, base + 22, 0, Menu.mix(0x8E8B83, 0xFFC87A, k) | ink); }
    }
    /** @return its width */
    /** How wide such a small button comes out with this word on it. */
    private float pillWide(Component c) { return font.width(c.copy().withStyle(q -> q.withFont(com.monolith.f35b.client.Optics.UI))) * 20 / 16f + 62; }
    private float pill(GuiGraphics g, String id, float x, float y, int icon, Component c, Runnable go, float ux, float uy, float dt, float a) {
        float w = pillWide(c), h = 44;
        int n = hits.size(); hit(id, x, y, w, h, go, ux, uy, dt); float k = n < hot.length ? hot[n] : 0; int ink = (int) (a * 255) << 24;
        g.fill((int) x, (int) y, (int) (x + w), (int) (y + h), Menu.mix(0x101214, 0x262019, k) | (int) (a * 190) << 24); g.fill((int) x, (int) (y + h - 2), (int) (x + w), (int) (y + h), 0xFFB03A | (int) (a * (70 + 185 * k)) << 24);
        Menu.icon(g, icon, x + 14, y + 11, 22, Menu.mix(0xA9A69D, 0xFFB03A, k) | ink);
        Menu.text(g, c, 20, x + 46, y + 29, 0, Menu.mix(0xC9C5BB, 0xFFFFFF, k) | ink);
        return w;
    }

    // ------------------------------------------------------------------ hands
    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        float x = (float) e.x() * unit(), y = (float) e.y() * unit();
        for (int i = hits.size() - 1; i >= 0; i--) if (hits.get(i).has(x, y)) { focus = -1; click(i == 0 ? 0.9f : 1.5f); hits.get(i).go().run(); return true; }
        grab = true; idle = System.nanoTime();
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (grab) { float d = (float) dx * unit() * 0.0052f; yaw += d; turn = d * 0.6f; idle = System.nanoTime(); heroAt = Menu.time() - 4; } return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { grab = false; idle = System.nanoTime(); return true; }
    @Override
    public boolean keyPressed(KeyEvent e) {
        int n = hits.size(); if (n == 0) return super.keyPressed(e);
        switch (e.key()) {
            case org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, org.lwjgl.glfw.GLFW.GLFW_KEY_TAB -> focus = Math.floorMod(focus + 1, n);
            case org.lwjgl.glfw.GLFW.GLFW_KEY_UP, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT -> focus = Math.floorMod(focus < 0 ? n - 1 : focus - 1, n);
            case org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER, org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE -> { if (focus >= 0 && focus < n) { click(1.2f); hits.get(focus).go().run(); } else focus = 0; }
            default -> { return super.keyPressed(e); }
        }
        return true;
    }
}
