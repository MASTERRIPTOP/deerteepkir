package com.monolith.f35b.client;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Where the instruments of a machine stand on the screen. They were drawn for the lower left corner, and on a phone that corner is under
 * the thumb: the launcher lays its buttons over the whole left side. So the panel can stand elsewhere, and on a phone it does from the
 * first start. Nothing else moves: sights, marks and notes in the middle stay where they are.
 */
public final class Layout {
    public static final int LEFT = 0, RIGHT = 1, RIGHT_LOW = 2, TOP = 3, SIDES = 4;
    /** Chosen in the field menu and kept with the other settings of the menu. */
    public static int side = LEFT;

    /** A game that runs on a phone: the launchers there are Linux with Android's own files beside it. */
    public static boolean phone() {
        try { return new java.io.File("/system/build.prop").exists() || System.getenv("POJAV_NATIVEDIR") != null || System.getenv("POJAV_RENDERER") != null || System.getProperty("java.vendor", "").toLowerCase(java.util.Locale.ROOT).contains("android") || System.getProperty("os.version", "").toLowerCase(java.util.Locale.ROOT).contains("android"); }
        catch (RuntimeException e) { return false; }
    }
    /** In the corner the panels were drawn for. */
    private static boolean corner(GuiGraphics g, int x, int y) { return side != LEFT && x < 176 && y > g.guiHeight() - 152; }
    /** How far a thing drawn at that place of the old corner stands to the side now, and how far up. */
    public static int dx(GuiGraphics g, int x, int y) { return !corner(g, x, y) ? 0 : side == TOP ? g.guiWidth() / 2 - 150 : g.guiWidth() - 152; }
    /** On the right it stands straight under the list of the crew and the fuel, which end a hundred and ten points down: a phone's screen is low, and lower down the launcher has a button again. At the top it stands left of them. */
    public static int dy(GuiGraphics g, int x, int y) { return !corner(g, x, y) || side == RIGHT_LOW ? 0 : (side == TOP ? 106 : 224) - g.guiHeight(); }
    private Layout() { }
}
