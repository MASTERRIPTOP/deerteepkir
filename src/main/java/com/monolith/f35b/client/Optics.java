package com.monolith.f35b.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.*;
import com.monolith.f35b.physics.Rig;
import com.monolith.f35b.physics.Ship;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The sight as the gunner sees it: the housing in front of his face, the glass or the screen in it, the reticle, the lamps, and the day,
 * night and heat channels. Everything is laid out in the pixels of the housing's picture, 1920 by 864, whose middle is the middle of the screen.
 * The figures that a vehicle writes into the corner of the screen are caught by {@link TankHud#text} and written into the sight instead.
 */
public final class Optics {
    public static final int W = 1920, H = 864, DAY = 0, NIGHT = 1, HEAT = 2;

    /** One make of sight: housing, reticle, magnifications, channels, colour of its writing. */
    public enum Make {
        SOSNA("sosna", "sosna", true, 0xFF7CFFB4, "heat_white", 4, 12), NATO("nato", "nato", true, 0xFF9CFF7C, "heat_green", 3, 10),
        WW2("ww2", "ww2", false, 0xFF141210, null, 2.5f, 5), SOVIET("soviet", "soviet", false, 0xFF141210, null, 2.5f, 4),
        HELI_RU("mfd_ru", "heli", true, 0xFF7CFFC8, "heat_white", 4, 10, 20), HELI_EN("mfd_en", "heli", true, 0xFF8CFF8C, "heat_green", 4, 10, 20),
        POD_RU("mfd_ru", "pod", true, 0xFF7CFFC8, "heat_white", 4, 10, 20), POD_EN("mfd_en", "pod", true, 0xFF8CFF8C, "heat_white", 4, 10, 20),
        PULT_RU("pult_ru", "flak", true, 0xFF7CFFB4, "heat_white", 4, 10), PULT_EN("pult_en", "flak", true, 0xFFFFC87C, "heat_green", 4, 10),
        PERI("peri", "naval", false, 0xFFBFE8E0, null, 1.5f, 6), BINO("bino", "naval", false, 0xFFBFE8E0, null, 7, 15),
        CLU("nato", "nato", true, 0xFF9CFF7C, "heat_green", 4, 9);

        final Identifier housing, reticle; final boolean digital; final int ink; final String heat; final float[] powers; final String key;
        Make(String housing, String reticle, boolean digital, int ink, String heat, float... powers) {
            key = housing; this.housing = tex(housing); this.reticle = tex("r_" + reticle); this.digital = digital; this.ink = ink; this.heat = heat; this.powers = powers;
        }
        int modes() { return heat != null ? 3 : this == BINO ? 1 : 2; }
        boolean paper() { return this == WW2 || this == SOVIET; }
    }
    private static Identifier tex(String n) { return MonolithF35B.id("textures/gui/optic/" + n + ".png"); }
    private static final Identifier RING = tex("ring"), GLOW = tex("glow"), CRACK = tex("crack"), DIRT = tex("dirt");
    public static final FontDescription UI = new FontDescription.Resource(MonolithF35B.id("ui")), HEAD = new FontDescription.Resource(MonolithF35B.id("head"));

    /** The sight of the place I sit in, or null; what it is set to. */
    public static Make set;
    public static int mode;
    private static final Map<Make, int[]> LEFT = new HashMap<>();                    // how each make was left: {step, channel}
    private static int step, lit;
    private static float swing, swingOld, knock, dirt;
    private static double wheel;

    // ---- what the vehicle has to say this frame
    private record Line(int x, int y, Component c, int col) { }
    private static final List<Line> LINES = new ArrayList<>();
    static boolean taking;
    private static Component said; private static int saidCol;
    private static double load = 1, lock = -1, hull = Double.NaN, tower, hurt; private static int range = -1, far; private static float rangeAge;

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(Optics::before);
        ClientTickEvents.END_CLIENT_TICK.register(Optics::after);
        HudElementRegistry.addLast(MonolithF35B.id("optics"), Optics::render);
        for (var e : new Identifier[]{VanillaHudElements.CROSSHAIR, VanillaHudElements.HOTBAR, VanillaHudElements.HELD_ITEM_TOOLTIP, VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL, VanillaHudElements.HEALTH_BAR, VanillaHudElements.ARMOR_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.MOUNT_HEALTH, VanillaHudElements.STATUS_EFFECTS})
            HudElementRegistry.replaceElement(e, old -> (g, d) -> { if (!on()) old.render(g, d); });      // what the game itself writes is not in the glass
    }

    /** Which sight belongs to what I sit in. */
    private static Make of(Minecraft mc) {
        var p = mc.player;
        if (p == null) return null;
        if (ArmsClient.scoped) return Make.CLU;
        Entity v = p.getVehicle();
        if (v instanceof FleetTank f) return switch (f.kind().id) {
            case "tiger2", "tiger1", "panther", "pz4", "maus", "sherman", "ft17", "ferdinand" -> Make.WW2;
            case "t34", "malka", "is3", "kv2", "t55a", "t62m", "t64bv", "akatsiya", "gvozdika", "kv1", "t35", "isu152", "obj279" -> Make.SOVIET;
            case "t72b3", "t80bvm", "msta", "koalitsiya", "t14", "terminator", "oplot", "type99a", "type99sp", "plz05" -> Make.SOSNA;
            default -> Make.NATO;
        };
        if (v instanceof DestroyerEntity d) return d.sprut() ? Make.SOSNA : Make.WW2;
        if (v instanceof IfvEntity) return switch (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(v.getType()).getPath()) { case "m2a3", "cv90", "puma", "marder", "warrior", "lynx", "stryker", "lav25", "boxer", "rosomak", "m113" -> Make.NATO; default -> Make.SOSNA; };
        if (v instanceof BradleyEntity) return Make.NATO;
        if (v instanceof TankEntity) return Make.SOSNA;
        if (v instanceof HeliEntity h) return switch (h.spec().id) { case "ah64", "rah66", "ec665", "uh60", "ch47", "ah1z", "uh1", "ah6" -> Make.HELI_EN; default -> Make.HELI_RU; };
        if (v instanceof RigEntity r) return r.spec.kin == Rig.GEPARD || r.spec.kin == Rig.DOME || r.spec.kin == Rig.FUCHS || r.spec.kin == Rig.PATRIOT ? Make.PULT_EN : Make.PULT_RU;
        if (v instanceof TruckEntity) return Make.PULT_EN;
        if (v instanceof LunEntity) return Make.PULT_RU;
        if (v instanceof ShipEntity s) return s.spec().type == Ship.SUB ? Make.PERI : Make.BINO;
        if (v instanceof PickupEntity) return Make.BINO;
        if (v instanceof AircraftEntity a) { String n = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(a.getType()).getPath(); return n.startsWith("su") || n.startsWith("mig") || n.startsWith("tu") || n.startsWith("il") || n.startsWith("an") ? Make.POD_RU : Make.POD_EN; }
        return null;
    }

    /** I am looking through a sight that has a picture of its own. */
    public static boolean on() { return set != null && Sight.zoomed; }
    static float power() { return set.powers[Math.min(step, set.powers.length - 1)]; }
    /** So many times larger than with the bare eye, whatever field of view the player has chosen. */
    static float factor() {
        double f = Math.toRadians(Minecraft.getInstance().options.fov().get()) / 2;
        return (float) (Math.atan(Math.tan(f) / power()) / f);
    }
    /** Heat is seen as heat: whatever is warm is drawn in a colour that nothing else has, and the shader knows it. */
    public static boolean heat() { return on() && mode == HEAT || DroneClient.drone != null && DroneClient.thermal; }

    /** The mouse wheel, while in the sight: magnification. */
    public static boolean wheel(double by) {
        if (!on() || Minecraft.getInstance().screen != null) return false;
        wheel += by;
        int to = Mth.clamp(step + (wheel >= 1 ? 1 : wheel <= -1 ? -1 : 0), 0, set.powers.length - 1);
        if (Math.abs(wheel) >= 1) wheel = 0;
        if (to != step) { step = to; click(1.5f + step * 0.2f); }
        return true;
    }
    private static void click(float pitch) { var p = Minecraft.getInstance().player; if (p != null) p.playSound(MonolithF35B.SND_SERVO, 0.35f, pitch); }

    private static void before(Minecraft mc) {
        Make m = of(mc);
        if (m != set) {
            if (set != null) LEFT.put(set, new int[]{step, mode});
            set = m; swing = swingOld = 0; wheel = 0;
            int[] was = m == null ? null : LEFT.get(m);
            step = was == null ? 0 : was[0]; mode = was == null ? m == Make.CLU ? HEAT : DAY : was[1];
        }
        if (on() && mc.screen == null) while (KeyBinds.VISION.consumeClick()) if (set.modes() > 1) { mode = (mode + 1) % set.modes(); click(mode == DAY ? 1.2f : 1.7f); }
        light(mc, on() && mode != DAY);
    }

    private static void after(Minecraft mc) {
        if (!Sight.ticked && (Sight.zoomed || Sight.fov < 1)) Sight.tick(false);           // left the seat with the eye still at the glass
        Sight.ticked = false;
        swingOld = swing; swing = on() ? Math.min(1, swing + 0.2f) : 0;
        knock = Math.max(knock * 0.72f, Math.min(1.2f, BlastClient.shake * 0.55f));
        rangeAge += 1;
        if (!on()) { said = null; LINES.clear(); range = -1; }
    }

    /** Night vision for this screen only; a real potion is left alone. */
    private static void light(Minecraft mc, boolean on) {
        if (mc.player == null) { lit = 0; return; }
        if (DroneClient.drone != null) return;                                             // the drone minds its own
        var fx = MobEffects.NIGHT_VISION;
        if (on && (lit > 0 ? ++lit % 100 == 0 : !mc.player.hasEffect(fx))) { mc.player.addEffect(new MobEffectInstance(fx, 600, 0, false, false, false)); lit = Math.max(1, lit); }
        else if (!on && lit > 0) { mc.player.removeEffect(fx); lit = 0; }
    }

    // ------------------------------------------------------------------ told by the displays of the vehicles
    /** From here on what the display writes goes into the sight. Returns whether there is one. */
    static boolean take() { taking = on(); return taking; }
    /** Another display begins, one that has nothing to say in a sight. */
    static boolean quiet() { taking = false; return on(); }
    static boolean line(GuiGraphics g, int x, int y, Component c, int col) {
        if (!taking) return false;
        int w = Minecraft.getInstance().font.width(c);
        if (Math.abs(x + w / 2 - g.guiWidth() / 2) <= 2) { said = c; saidCol = col; } else LINES.add(new Line(x, y, c, col));
        return true;
    }
    static void say(Component c, int col) { said = c; saidCol = col; }
    static void range(int m) { if (Math.abs(m - range) > 1) rangeAge = 0; range = m; }
    /** How far the gun is loaded, how sure the lock is (below nought: nothing to lock), how badly the vehicle is hurt. All 0 to 1. */
    static void state(double loaded, double locked, double damage) { load = loaded; lock = locked; hurt = damage; }
    /** Where the hull and the gun point, seen from above, clockwise from where I look, in radians. */
    static void hull(double h, double gun) { hull = h; tower = gun; }

    // ------------------------------------------------------------------ drawing
    private record Box(int x0, int y0, int x1, int y1, Map<String, int[]> lamps) { }
    private static Map<String, Box> boxes;
    private static Box box(String n) {
        if (boxes == null) {
            boxes = new HashMap<>();
            try (var in = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(MonolithF35B.id("textures/gui/optic/optics.json")), StandardCharsets.UTF_8)) {
                JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
                for (String k : o.keySet()) {
                    var a = o.getAsJsonObject(k).getAsJsonArray("hole"); Map<String, int[]> l = new HashMap<>(); var q = o.getAsJsonObject(k).getAsJsonObject("lamps");
                    for (String i : q.keySet()) { var e = q.getAsJsonArray(i); l.put(i, new int[]{e.get(0).getAsInt(), e.get(1).getAsInt(), e.get(2).getAsInt()}); }
                    boxes.put(k, new Box(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), l));
                }
            } catch (Exception e) { System.err.println("[monolith_f35b] sights: " + e); }
        }
        return boxes.getOrDefault(n, new Box(420, 76, 1500, 788, Map.of()));
    }

    /** Text of our own fonts: {@code px} is the size of the type, y the line it stands on, align 0 left, 0.5 middle, 1 right. Returns the width. */
    public static float write(GuiGraphics g, FontDescription f, Component c, float px, float x, float y, float align, int col) {
        var font = Minecraft.getInstance().font;
        Component t = c.copy().withStyle(s -> s.withFont(f));
        float k = px / 16f, w = font.width(t) * k;
        g.pose().pushMatrix(); g.pose().translate(x - w * align, y); g.pose().scale(k, k);
        g.drawString(font, t, 0, -7, col, shade);
        g.pose().popMatrix();
        return w;
    }
    /** A dark edge under the writing, for a bright picture behind it. */
    static boolean shade;
    static float write(GuiGraphics g, String s, float px, float x, float y, float align, int col) { return write(g, UI, Component.literal(s), px, x, y, align, col); }
    private static void pic(GuiGraphics g, Identifier id, int x, int y, int w, int h, int tw, int th, int col) { g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, tw, th, tw, th, col); }
    private static int fade(int col, float a) { return (int) ((col >>> 24) * Mth.clamp(a, 0, 1)) << 24 | col & 0xFFFFFF; }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        taking = false;
        Minecraft mc = Minecraft.getInstance();
        if (!on() || mc.player == null || mc.options.hideGui) { LINES.clear(); said = null; return; }
        float pt = delta.getGameTimeDeltaPartialTick(false), in = Mth.clamp(swingOld + (swing - swingOld) * pt, 0, 1), ease = 1 - (1 - in) * (1 - in) * (1 - in);
        Make m = set; Box b = box(m.key);
        float s = g.guiHeight() / (float) H, wide = g.guiWidth() / s;
        g.pose().pushMatrix(); g.pose().scale(s, s); g.pose().translate((wide - W) / 2, 0);                      // now a unit is a pixel of the picture
        int c = m.paper() ? 0xFF10120E : m.ink;

        // the reticle belongs to the picture, not to the housing: it does not move with the blow
        int r = m == Make.WW2 || m == Make.SOVIET ? 760 : m == Make.PERI ? 740 : 800;
        boolean dark = mode != DAY;
        int line = m.digital ? c : dark ? 0xFFFF9A4C : 0xF0080A08;
        pic(g, m.reticle, W / 2 - r / 2, H / 2 - r / 2, r, r, 1024, 1024, fade(line, ease));
        if (m == Make.PERI) {
            g.pose().pushMatrix(); g.pose().translate(W / 2f, H / 2f); g.pose().rotate((float) -Math.toRadians(mc.player.getViewYRot(pt) + 180));
            pic(g, RING, -352, -352, 704, 704, 1024, 1024, fade(dark ? 0xFFFF9A4C : 0xE0080A08, ease)); g.pose().popMatrix();
            g.fill(W / 2 - 1, b.y0 + 4, W / 2 + 1, b.y0 + 46, 0xFFFF9A4C);
        }
        if (load < 1) {                                                                                     // the loader at work
            int n = (int) (150 * Mth.clamp(load, 0, 1)), y = H / 2 + (m.digital ? 60 : 92);
            g.fill(W / 2 - 76, y - 1, W / 2 + 76, y + 7, 0x80000000); g.fill(W / 2 - 75, y, W / 2 - 75 + n, y + 6, 0xFFFFC14C);
        }
        if (m.digital) {
            if (mode != HEAT) { g.fillGradient(b.x0, b.y0, b.x1, b.y0 + 130, 0x90061008, 0x00061008); g.fillGradient(b.x0, b.y1 - 150, b.x1, b.y1, 0x00061008, 0x90061008); }
            shade = mode != HEAT; screen(g, mc, m, b, pt, c); shade = false;
        }
        pic(g, DIRT, 0, 0, W, H, W, H, m.digital ? 0x50FFFFFF : 0xB0FFFFFF);
        if (hurt > 0.45) pic(g, CRACK, 0, 0, W, H, W, H, fade(0xFFFFFFFF, (float) (hurt - 0.3) * 1.3f));

        // the housing jumps with every shot and comes up to the face when the sight is raised
        float t = (System.nanoTime() / 1000000L % 100000L) * 0.001f, jx = knock * 16 * (float) (Math.sin(t * 61) + 0.5 * Math.sin(t * 97)), jy = knock * 13 * (float) Math.sin(t * 73), k = 1.012f + 0.30f * (1 - ease) + 0.02f * knock;
        if (in < 1) g.fill((int) ((W - wide) / 2) - 2, 0, (int) ((W + wide) / 2) + 2, H, (int) (255 * (1 - ease)) << 24);
        g.pose().pushMatrix(); g.pose().translate(W / 2f + jx, H / 2f + jy); g.pose().scale(k, k); g.pose().translate(-W / 2f, -H / 2f);
        int side = (int) ((wide - W) / 2) + 60;
        if (side > 0) { g.fill(-side, -40, 1, H + 40, 0xFF060707); g.fill(W - 1, -40, W + side, H + 40, 0xFF060707); }
        g.fill(-side, -40, W + side, 1, 0xFF060707); g.fill(-side, H - 1, W + side, H + 40, 0xFF060707);
        pic(g, m.housing, 0, 0, W, H, W, H, 0xFFFFFFFF);
        boolean blink = mc.player.tickCount % 10 < 5;
        lamp(g, b, "ready", load >= 1, 0xFF58FF6C); lamp(g, b, "lase", range > 0 && rangeAge < 8, 0xFFFFB43C); lamp(g, b, "heat", mode == HEAT, 0xFFBFD8FF);
        lamp(g, b, "lock", lock >= 1 || lock > 0 && blink, 0xFFFF6A3C); lamp(g, b, "warn", hurt > 0.5 && (blink || hurt < 0.75), 0xFFFF3020);
        if (m.paper()) card(g, m); else if (!m.digital) slate(g, m, b, c);
        g.pose().popMatrix();
        if (!m.digital && said != null) { float w = Math.min(560, Minecraft.getInstance().font.width(said) * 1.6f); write(g, UI, said, 26, W / 2f, b.y1 - 88, 0.5f, bright(saidCol)); }
        g.pose().popMatrix();
        LINES.clear(); said = null; hull = Double.NaN;
    }

    /** A mark on the picture, as the sight draws it: a clean ring, not a row of dots. */
    static void ring(GuiGraphics g, double x, double y, double r, int c) {
        float k = (float) (r * 2 / 104);                                                                   // the ring of the picture is 104 of its 128 pixels wide
        g.pose().pushMatrix(); g.pose().translate((float) x + 0.5f, (float) y + 0.5f); g.pose().scale(k, k);
        pic(g, r > 14 ? RINGS[1] : RINGS[0], -64, -64, 128, 128, 128, 128, c); g.pose().popMatrix();
    }
    private static final Identifier[] RINGS = {tex("mark"), tex("mark_thin")};
    private static int bright(int c) { return c | 0xFF000000; }
    private static void lamp(GuiGraphics g, Box b, String key, boolean on, int col) {
        int[] l = b.lamps.get(key);
        if (l == null || !on) return;
        int r = l[2] * 3;
        pic(g, GLOW, l[0] - r, l[1] - r, 2 * r, 2 * r, 128, 128, col); pic(g, GLOW, l[0] - l[2], l[1] - l[2], 2 * l[2], 2 * l[2], 128, 128, 0xE0FFFFFF);
    }

    /** Lines that stand side by side in the corner of the screen are one line here. */
    private static List<List<Line>> rows() {
        Map<Integer, List<Line>> by = new java.util.TreeMap<>();
        for (Line l : LINES) by.computeIfAbsent(l.y, q -> new ArrayList<>()).add(l);
        for (List<Line> l : by.values()) l.sort(java.util.Comparator.comparingInt(q -> q.x));
        return new ArrayList<>(by.values());
    }
    private static final String[] WINDS = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"}, WINDS_EN = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    /** The writing on an electronic picture. */
    private static void screen(GuiGraphics g, Minecraft mc, Make m, Box b, float pt, int c) {
        boolean ru = m == Make.SOSNA || m.key.endsWith("_ru") || mc.options.languageCode.startsWith("ru");
        int dim = fade(c, 0.55f), x0 = b.x0 + (m.key.equals("nato") ? 62 : 30), x1 = b.x1 - (m.key.equals("nato") ? 62 : 30), y0 = b.y0 + 26, y1 = b.y1 - 26;
        // a tape of bearings along the top
        float yaw = Mth.positiveModulo(mc.player.getViewYRot(pt) + 180, 360), per = 7.2f;
        int cx = W / 2, half = 230;
        for (int a = (int) Math.ceil((yaw - half / per) / 5) * 5; a <= yaw + half / per; a += 5) {
            int x = Math.round(cx + (a - yaw) * per), q = Math.floorMod(a, 360); boolean big = q % 15 == 0;
            g.fill(x - 1, y0 + 2, x + 1, y0 + (big ? 16 : 9), c);
            if (big) write(g, q % 45 == 0 ? (ru ? WINDS : WINDS_EN)[q / 45] : String.format("%03d", q), q % 45 == 0 ? 24 : 18, x, y0 + 38, 0.5f, q % 45 == 0 ? c : dim);
        }
        g.fill(cx - half, y0, cx + half, y0 + 2, dim); g.fill(cx - 1, y0 - 10, cx + 1, y0, c); g.fill(cx - 4, y0 - 12, cx + 4, y0 - 9, c);
        // channel and magnification
        write(g, HEAD, Component.translatable("hud.monolith_f35b.optic_" + (mode == DAY ? "tv" : mode == NIGHT ? "night" : "heat")), 34, x0, y0 + 24, 0, c);
        float w = write(g, HEAD, Component.literal("×" + (power() % 1 == 0 ? String.valueOf((int) power()) : String.valueOf(power()))), 34, x0, y0 + 64, 0, c);
        for (int i = 0; i < m.powers.length; i++) g.fill((int) (x0 + w + 14 + i * 16), y0 + 48, (int) (x0 + w + 26 + i * 16), y0 + 54, i <= step ? c : fade(c, 0.25f));
        if (m.modes() > 1) write(g, UI, Component.translatable("hud.monolith_f35b.optic_keys", KeyBinds.VISION.getTranslatedKeyMessage()), 17, x0, y0 + 92, 0, dim);
        // range
        if (range > 0) { write(g, HEAD, Component.literal(String.valueOf(range)), 52, x1 - 26, y0 + 36, 1, rangeAge < 6 ? 0xFFFFC14C : c); write(g, UI, Component.translatable("hud.monolith_f35b.optic_m"), 24, x1 - 20, y0 + 36, 0, dim); }
        else write(g, HEAD, Component.literal("– – – –"), 36, x1, y0 + 32, 1, dim);
        // everything the corner of the screen would have said
        List<List<Line>> rows = rows(); int y = y1 - (rows.size() - 1) * 27;
        for (List<Line> l : rows) { float x = x0; for (Line q : l) x += write(g, UI, q.c, 22, x, y, 0, tint(q.col, c)) + 22; y += 27; }
        // the vehicle from above
        if (!Double.isNaN(hull)) {
            int ox = x1 - 48, oy = y1 - 58;
            g.pose().pushMatrix(); g.pose().translate(ox, oy); g.pose().rotate((float) hull);
            frame(g, -19, -34, 19, 34, c); g.fill(-19, -30, 19, -28, dim); g.fill(-14, -33, -13, 33, dim); g.fill(13, -33, 14, 33, dim); g.pose().popMatrix();
            g.pose().pushMatrix(); g.pose().translate(ox, oy); g.pose().rotate((float) tower); g.fill(-9, -9, 9, 11, fade(c, 0.35f)); frame(g, -9, -9, 9, 11, c); g.fill(-1, -46, 2, -9, c); g.pose().popMatrix();
            int hp = (int) Math.max(0, Math.round(100 * (1 - hurt)));
            write(g, HEAD, Component.literal(hp + "%"), 24, ox - 60, y1, 1, hp > 55 ? c : hp > 25 ? 0xFFFFC14C : 0xFFFF5A4C);
        }
        if (said != null) {
            float q = write(g, UI, said, 26, cx, y1 - 6, 0.5f, bright(tint(saidCol, c)));
            g.fill((int) (cx - q / 2 - 12), y1 + 4, (int) (cx + q / 2 + 12), y1 + 6, fade(tint(saidCol, c), 0.6f));
        }
    }
    /** Green writing takes the colour of the screen; what is amber or red stays so. */
    private static int tint(int col, int c) { return col == TankHud.GREEN ? c : col == TankHud.DIM ? fade(c, 0.55f) : col; }
    private static void frame(GuiGraphics g, int x0, int y0, int x1, int y1, int c) { g.fill(x0, y0, x1, y0 + 2, c); g.fill(x0, y1 - 2, x1, y1, c); g.fill(x0, y0, x0 + 2, y1, c); g.fill(x1 - 2, y0, x1, y1, c); }

    /** The loader's card on the wall of an old tank. */
    private static void card(GuiGraphics g, Make m) {
        int ink = 0xE62A221C, red = 0xF08E1C14, x = 242; List<List<Line>> rows = rows(); int all = rows.size() + (range > 0 ? 1 : 0); float y = 534, gap = all > 6 ? 228f / all : 38;
        write(g, HEAD, Component.translatable("hud.monolith_f35b.optic_card"), 24, 347, 503, 0.5f, ink);
        for (List<Line> l : rows) {
            if (y > 762) break;
            float q = x; for (Line z : l) q += write(g, UI, z.c, 20, q, y, 0, z.col == TankHud.RED || z.col == TankHud.AMBER ? red : z.col == TankHud.DIM ? 0x902A221C : ink) + 14;
            y += gap;
        }
        if (range > 0 && y < 764) write(g, UI, Component.translatable("hud.monolith_f35b.range", range), 20, x, y, 0, red);
        write(g, HEAD, Component.literal("×" + (power() % 1 == 0 ? String.valueOf((int) power()) : String.valueOf(power()))), 30, 1560, 338, 0.5f, 0xD0201C18);
    }
    /** Periscope and binoculars: a small lit board beside the glass. */
    private static void slate(GuiGraphics g, Make m, Box b, int c) {
        List<List<Line>> rows = rows(); int n = rows.size() + 2, x = 214, y = m == Make.PERI ? 190 : H - 40 - n * 27, w = m == Make.PERI ? 290 : 250;
        if (m == Make.PERI) { g.fill(x - 12, y - 26, x + w, y + n * 27 - 14, 0xFF0A0D0E); frame(g, x - 12, y - 26, x + w, y + n * 27 - 14, 0xFF3C464A); }
        write(g, HEAD, Component.literal("×" + (power() % 1 == 0 ? String.valueOf((int) power()) : String.valueOf(power())) + (range > 0 ? "   " + range + " " + Component.translatable("hud.monolith_f35b.optic_m").getString() : "")), 24, x, y, 0, c); y += 30;
        for (List<Line> l : rows) { float q = x; for (Line z : l) q += write(g, UI, z.c, 20, q, y, 0, tint(z.col, c)) + 14; y += 27; }
    }

    /** The picture itself: what the glass, the tube or the matrix makes of the world. Null: as the eye sees it. */
    public static Identifier effect() {
        if (DroneClient.drone != null && DroneClient.thermal) return HEATS[0];
        if (!on() || swing < 0.35f) return null;
        if (mode == NIGHT) return NIGHTS; if (mode == HEAT) return "heat_green".equals(set.heat) ? HEATS[1] : HEATS[0];
        return set.digital ? SCREEN : GLASS;
    }
    private static final Identifier NIGHTS = MonolithF35B.id("night"), SCREEN = MonolithF35B.id("screen"), GLASS = MonolithF35B.id("glass");
    private static final Identifier[] HEATS = {MonolithF35B.id("heat_white"), MonolithF35B.id("heat_green")};

    private Optics() { }
}
