package com.monolith.f35b.client.menu;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.Optics;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.nio.file.Files;
import java.nio.file.Path;

/** What the screens of the menu share: the pictures behind them, sparks, buttons, the config file. A unit is 1/864 of the height of the screen. */
public final class Menu {
    public static final int H = 864, AMBER = 0xFFFFB03A, WHITE = 0xFFF4F1EA, GREY = 0xFFA9A69D, FAINT = 0x80A9A69D;
    /** On or off, the server behind the first button (empty: no such button), its name, the site. From config/monolith_menu.json. */
    public static boolean on = true;
    public static String server = "", serverName = "MONOLITH", site = "https://monolith-arsenal.com";
    /** Where the players talk: links for two more buttons, nothing for none. And whether a machine turns in the first screen, or only pictures change. */
    public static String discord = "", telegram = "";
    /** Two more of the same kind. The first is the page the owner has named; the second waits for the address of his page there. */
    public static String instagram = "https://www.instagram.com/monolitharsenal", facebook = "";
    public static boolean live = true;
    private static final String[] SCENES = {"hangar", "field", "strip"};
    private static final Identifier SHADE = pic("shade"), GLOW = MonolithF35B.id("textures/gui/optic/glow.png");
    private static final long START = System.nanoTime();
    /** The picture of the day: every start of the game begins with another one. */
    private static final int FIRST = (int) (System.currentTimeMillis() / 1000 % SCENES.length);

    static Identifier pic(String n) { return MonolithF35B.id("textures/gui/menu/" + n + ".png"); }
    public static float time() { return (System.nanoTime() - START) / 1e9f; }

    public static void init() {
        com.monolith.f35b.client.Layout.side = com.monolith.f35b.client.Layout.phone() ? com.monolith.f35b.client.Layout.RIGHT : com.monolith.f35b.client.Layout.LEFT;      // on a phone the left side is the launcher's
        Path f = FabricLoader.getInstance().getConfigDir().resolve("monolith_menu.json");
        try {
            if (Files.exists(f)) {
                JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
                if (o.has("menu")) on = o.get("menu").getAsBoolean();
                if (o.has("server")) server = o.get("server").getAsString().trim();
                if (o.has("server_name")) serverName = o.get("server_name").getAsString();
                if (o.has("site")) site = o.get("site").getAsString();
                if (o.has("far_models")) detail(o.get("far_models").getAsInt());
                if (o.has("instruments")) com.monolith.f35b.client.Layout.side = Math.floorMod(o.get("instruments").getAsInt(), com.monolith.f35b.client.Layout.SIDES);
                if (o.has("discord")) discord = o.get("discord").getAsString().trim();
                if (o.has("telegram")) telegram = o.get("telegram").getAsString().trim();
                if (o.has("instagram")) instagram = o.get("instagram").getAsString().trim();
                if (o.has("facebook")) facebook = o.get("facebook").getAsString().trim();
                if (o.has("live_menu")) live = o.get("live_menu").getAsBoolean();
            } else {
                JsonObject o = new JsonObject(); o.addProperty("menu", true); o.addProperty("server", ""); o.addProperty("server_name", serverName); o.addProperty("site", site); o.addProperty("discord", ""); o.addProperty("telegram", ""); o.addProperty("instagram", instagram); o.addProperty("facebook", ""); o.addProperty("live_menu", true);
                Files.createDirectories(f.getParent()); Files.writeString(f, new GsonBuilder().setPrettyPrinting().create().toJson(o));
            }
        } catch (Exception e) { System.err.println("[monolith_f35b] menu config: " + e); }
        SpecialGuiElementRegistry.register(c -> new Showcase(c.vertexConsumers()));
    }

    /** The list of the game has been looked through. */
    public static boolean looked;
    /** The settings name no server: then it is the one that came with the pack from the site, in the list of the game. */
    static void listed() {
        if (looked) return;
        looked = true;
        if (server.isEmpty()) try {
            var l = new net.minecraft.client.multiplayer.ServerList(Minecraft.getInstance()); l.load();
            for (int i = 0; i < l.size() && server.isEmpty(); i++) {
                var d = l.get(i); String host = d.ip.trim().toLowerCase(java.util.Locale.ROOT).replaceAll(":\\d+$", "");
                if (host.equals("monolith-arsenal.com") || host.endsWith(".monolith-arsenal.com") || d.name.toUpperCase(java.util.Locale.ROOT).contains("MONOLITH")) { server = d.ip.trim(); serverName = "MONOLITH"; }
            }
        } catch (RuntimeException e) { System.err.println("[monolith_f35b] menu servers: " + e); }
    }

    /** How far the whole models of machines reach before the light ones take over: 0 for a phone or an old card, 1 as meant, 2 for a strong one. */
    static int detail = 1;
    private static void detail(int v) { detail = Math.floorMod(v, 3); com.monolith.f35b.client.mesh.ObjMesh.stretch = new float[]{0.35f, 1, 2.2f}[detail]; }
    static void nextDetail() {
        detail(detail + 1); Path f = FabricLoader.getInstance().getConfigDir().resolve("monolith_menu.json");
        try { JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject(); o.addProperty("far_models", detail); Files.writeString(f, new GsonBuilder().setPrettyPrinting().create().toJson(o)); } catch (Exception e) { System.err.println("[monolith_f35b] menu config: " + e); }
    }

    /** The corner the instruments of a machine stand in: the next one, and it is kept. */
    static void nextSide() {
        com.monolith.f35b.client.Layout.side = (com.monolith.f35b.client.Layout.side + 1) % com.monolith.f35b.client.Layout.SIDES; Path f = FabricLoader.getInstance().getConfigDir().resolve("monolith_menu.json");
        try { JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject(); o.addProperty("instruments", com.monolith.f35b.client.Layout.side); Files.writeString(f, new GsonBuilder().setPrettyPrinting().create().toJson(o)); } catch (Exception e) { System.err.println("[monolith_f35b] menu config: " + e); }
    }

    /** Called with every screen the game is about to open. */
    public static Screen swap(Screen s, boolean nowhere) {
        if (!on) return s;
        if (s == null && nowhere || s != null && s.getClass() == TitleScreen.class) return new HomeScreen();
        return s != null && s.getClass() == PauseScreen.class && ((PauseScreen) s).showsPauseMenu() ? new FieldMenu() : s;
    }

    // ------------------------------------------------------------------ pictures
    /** How many units fit into the width; and the start of drawing in units. */
    static float wide(GuiGraphics g) { return g.guiWidth() * (float) H / g.guiHeight(); }
    static void begin(GuiGraphics g) { float s = g.guiHeight() / (float) H; g.pose().pushMatrix(); g.pose().scale(s, s); }
    static void end(GuiGraphics g) { g.pose().popMatrix(); }

    private static void cover(GuiGraphics g, Identifier id, float zoom, float dx, float dy, float a) {
        float w = wide(g), k = Math.max(1, w / 1920) * zoom;
        g.pose().pushMatrix(); g.pose().translate(w / 2 + dx, H / 2f + dy); g.pose().scale(k, k);
        g.blit(RenderPipelines.GUI_TEXTURED, id, -960, -432, 0f, 0f, 1920, H, 1920, H, 1920, H, (int) (Mth.clamp(a, 0, 1) * 255) << 24 | 0xFFFFFF);
        g.pose().popMatrix();
    }
    /** Which picture is up and how far the next one has come: 16 seconds each, two to change. */
    static int scene() { return ((int) (time() / 16) + FIRST) % SCENES.length; }

    /** The living picture: it drifts, follows the mouse a little and gives way to the next one. */
    static void backdrop(GuiGraphics g, float mx, float my) {
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF050607);
        begin(g);
        float t = time(), in = t % 16, px = (mx - 0.5f) * -26, py = (my - 0.5f) * -14; int n = scene();
        cover(g, pic(SCENES[n]), 1.045f + in * 0.0028f, px + (in - 8) * -0.9f, py, 1);
        if (in > 14) cover(g, pic(SCENES[(n + 1) % SCENES.length]), 1.045f, px + 7.2f, py, (in - 14) / 2);
        float flicker = 0.03f + 0.02f * (float) Math.sin(t * 7.3) * (float) Math.sin(t * 2.1);
        g.fill(0, 0, (int) wide(g) + 1, H, (int) (flicker * 255) << 24);
        end(g);
    }
    /** The hall of the arsenal; dim is how much of it is lost in the dark. */
    static void hall(GuiGraphics g, float dim) { hall(g, dim, 0); }
    /** The same with the turntable moved to the right by so many units. */
    static void hall(GuiGraphics g, float dim, float dx) {
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF050607);
        begin(g); cover(g, pic("stand"), 1, dx, 0, 1);
        float bare = wide(g) / 2 + dx - 960 * Math.max(1, wide(g) / 1920);                      // what the moved picture leaves open at the left is its own edge drawn out
        if (bare > 0) g.blit(RenderPipelines.GUI_TEXTURED, pic("stand"), 0, 0, 2f, 0f, (int) Math.ceil(bare) + 1, H, 3, H, 1920, H, 0xFFFFFFFF);
        if (dim > 0) g.fill(0, 0, (int) wide(g) + 1, H, (int) (dim * 255) << 24 | 0x050607); end(g);
    }
    private static final Identifier ICONS = pic("icons");
    /** One of the little signs of tools/gen_menu_icons.py, so many units large. */
    static void icon(GuiGraphics g, int n, float x, float y, float size, int col) {
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(size / 64f, size / 64f);
        g.blit(RenderPipelines.GUI_TEXTURED, ICONS, 0, 0, n % 8 * 64f, n / 8 * 64f, 64, 64, 64, 64, 512, 128, col); g.pose().popMatrix();
    }
    static int detail() { return detail; }
    /** For the tests. */
    public static int farModels() { return detail; }
    /** Behind the ordinary screens of the game: the same picture, quieter. */
    public static void quiet(GuiGraphics g) { backdrop(g, 0.5f, 0.5f); g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x66050607); }
    /** Darkness that comes from the left (or from the right). */
    static void shade(GuiGraphics g, int x, int w, boolean right, int col) {
        g.pose().pushMatrix(); g.pose().translate(right ? x + w : x, 0); g.pose().scale(right ? -w / 256f : w / 256f, H / 16f);
        g.blit(RenderPipelines.GUI_TEXTURED, SHADE, 0, 0, 0f, 0f, 256, 16, 256, 16, 256, 16, col); g.pose().popMatrix();
    }
    /** Sparks from the fires outside, carried by the draught. */
    static void sparks(GuiGraphics g, int n, float a) {
        float t = time(), w = wide(g);
        for (int i = 0; i < n; i++) {
            float seed = Mth.frac(i * 0.61803f), life = 7 + 6 * Mth.frac(i * 0.7548f), k = Mth.frac(t / life + seed), s = 2.5f + 4.5f * Mth.frac(i * 0.3719f);
            float x = Mth.frac(seed * 7.13f + 0.13f * k) * (w + 80) - 40 + 26 * (float) Math.sin(t * 0.9 + i * 1.7), y = H + 20 - k * (H * 0.9f) - 18 * (float) Math.sin(t * 0.6 + i);
            float b = Math.min(1, k * 8) * (1 - k) * (0.6f + 0.4f * (float) Math.sin(t * 9 + i * 5)) * a;
            if (b < 0.02f) continue;
            int c = (int) (b * 255) << 24 | (i % 3 == 0 ? 0xFFD08A : 0xFF8A2E);
            g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(s / 32f, s / 32f);
            g.blit(RenderPipelines.GUI_TEXTURED, GLOW, -64, -64, 0f, 0f, 128, 128, 128, 128, 128, 128, c); g.pose().popMatrix();
        }
    }

    // ------------------------------------------------------------------ writing
    static float head(GuiGraphics g, Component c, float px, float x, float y, float al, int col) { return Optics.write(g, Optics.HEAD, c, px, x, y, al, col); }
    static float text(GuiGraphics g, Component c, float px, float x, float y, float al, int col) { return Optics.write(g, Optics.UI, c, px, x, y, al, col); }
    /** A word with air between its letters; returns its width. */
    static float spread(GuiGraphics g, String s, float px, float x, float y, float gap, int col) { for (int i = 0; i < s.length(); i++) x += head(g, Component.literal(s.substring(i, i + 1)), px, x, y, 0, col) + gap; return x; }
    static Component t(String k, Object... a) { return Component.translatable("menu.monolith_f35b." + k, a); }
    static String upper(Component c) { return c.getString().toUpperCase(java.util.Locale.ROOT); }

    /** A line of the menu: large type, an amber bar that grows beside it, a word of explanation. */
    static class Line extends AbstractButton {
        final Runnable go; final Component note; final float size; float hot, shown; final int order;
        Line(int order, float x, float y, float w, float h, float size, Component c, Component note, Runnable go, int guiHeight) {
            super(Math.round(x * guiHeight / H), Math.round(y * guiHeight / H), Math.round(w * guiHeight / H), Math.max(8, Math.round(h * guiHeight / H)), c);
            this.go = go; this.note = note; this.size = size; this.order = order;
        }
        @Override public void onPress(InputWithModifiers i) { go.run(); }
        @Override public void playDownSound(SoundManager m) { m.play(SimpleSoundInstance.forUI(MonolithF35B.SND_SERVO, 1.5f, 0.55f)); }
        @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
        @Override
        protected void renderContents(GuiGraphics g, int mx, int my, float dt) {
            boolean on = isHoveredOrFocused() && active;
            if (on && hot < 0.02f) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(MonolithF35B.SND_LOCK, 1.9f, 0.10f));
            float step = Math.min(1, dt * 0.35f + 0.08f); hot += ((on ? 1 : 0) - hot) * step; shown = Math.min(1, shown + dt * 0.09f);
            float in = Mth.clamp(shown * 2.2f - order * 0.12f, 0, 1); in = 1 - (1 - in) * (1 - in);
            if (in <= 0.01f) return;
            float s = g.guiHeight() / (float) H; g.pose().pushMatrix(); g.pose().scale(s, s);
            float x = getX() / s - 40 * (1 - in), y = getY() / s, h = getHeight() / s, base = y + h / 2 + size * 0.36f; int a = (int) (in * 255) << 24;
            if (hot > 0.02f) { shade(g, (int) x - 26, (int) (420 * hot) + 1, y, h, 0x40FFB03A); g.fill((int) x - 26, (int) (y + h * 0.5f - h * 0.42f * hot), (int) x - 20, (int) (y + h * 0.5f + h * 0.42f * hot), AMBER & 0xFFFFFF | a); }
            float w = head(g, Component.literal(upper(getMessage())), size, x + 18 * hot, base, 0, (active ? mix(0xDAD6CC, 0xFFFFFF, hot) : 0x6A6862) | a);
            if (note != null && hot > 0.05f) text(g, note, size * 0.48f, x + 18 * hot + w + 20, base - size * 0.04f, 0, (int) (hot * 200) << 24 | 0xFFC87A);
            g.pose().popMatrix();
        }
        private static void shade(GuiGraphics g, int x, int w, float y, float h, int col) {
            g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(w / 256f, h / 16f);
            g.blit(RenderPipelines.GUI_TEXTURED, SHADE, 0, 0, 0f, 0f, 256, 16, 256, 16, 256, 16, col); g.pose().popMatrix();
        }
    }
    static int mix(int a, int b, float k) { int r = 0; for (int s = 0; s < 24; s += 8) r |= (int) Mth.lerp(k, a >> s & 255, b >> s & 255) << s; return r; }

    // ------------------------------------------------------------------ neighbours
    static boolean has(String mod) { return FabricLoader.getInstance().isModLoaded(mod); }
    /** The list of shader packs of Iris and the list of mods of Mod Menu, if they are there; both are asked by name, so neither is needed. */
    static Screen shaders(Screen back) {
        try { Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi"); Object api = c.getMethod("getInstance").invoke(null); return (Screen) c.getMethod("openMainIrisScreenObj", Object.class).invoke(api, back); }
        catch (ReflectiveOperationException | LinkageError e) { System.err.println("[monolith_f35b] iris: " + e); return back; }
    }
    static Screen mods(Screen back) {
        try { return (Screen) Class.forName("com.terraformersmc.modmenu.api.ModMenuApi").getMethod("createModsScreen", Screen.class).invoke(null, back); }
        catch (ReflectiveOperationException | LinkageError e) { System.err.println("[monolith_f35b] mod menu: " + e); return back; }
    }
    private Menu() { }
}
