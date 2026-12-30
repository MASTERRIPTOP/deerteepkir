package com.monolith.f35b.client.os;

/** Hands of the tests inside the films of the pocket computer. */
public final class Rushes {
    /** A film made to fit into so many bytes; told[0] is how far it said it was. */
    public static Object[] slim(byte[] avi, int most, int[] told) { try { Slim.Made m = Slim.film(avi, most, k -> told[0] = Math.max(told[0], k)); return m == null ? new Object[]{new byte[0], "not made"} : new Object[]{m.data(), m.secs() + " s" + (m.cut() ? ", cut" : ", whole")}; } catch (java.io.IOException e) { return new Object[]{new byte[0], e.toString()}; } }
    /** The player of the game opens it, and every picture of it is one. */
    public static boolean reads(byte[] avi) { try { Reel.Film f = new Reel.Film(avi); for (int k : new int[]{0, f.frames / 2, f.frames - 1}) try (var im = Pics.load(java.util.Arrays.copyOfRange(f.data, f.at[k], f.at[k] + f.len[k]), 2048)) { if (im.getWidth() != f.w || im.getHeight() != f.h) return false; } return f.frames > 5; } catch (java.io.IOException | RuntimeException e) { return false; } }
    private Rushes() { }
}
