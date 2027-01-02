package com.monolith.f35b.test;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** What the figures of a film wear and carry: the armour and the arms of the mod itself, its own shapes in its own colours, laid on their bones. Plain numbers, so that it can be looked at without the game as well. */
public final class Wear {
    private Wear() { }
    /** Where a shape is read from; the game puts its own resources here. */
    public static Function<String, InputStream> from = n -> Wear.class.getResourceAsStream("/assets/monolith_f35b/" + n);
    /** Or, in the game, whoever reads its shapes for it: by their groups every face, four corners with what of the picture lies on them, and the way it looks. */
    public static Function<String, Map<String, List<double[]>>> ready;
    /** One box of it: its faces (four corners with what of the picture lies on them, the way they look), how large it is, its middle. */
    private static final class Piece { final List<double[]> faces = new ArrayList<>(); double size; V3 mid = V3.ZERO; }
    private static final Map<String, Map<String, List<Piece>>> SHAPES = new HashMap<>();
    private static synchronized Map<String, List<Piece>> shape(String n) {
        Map<String, List<Piece>> o = SHAPES.get(n); if (o != null) return o; o = new LinkedHashMap<>(); SHAPES.put(n, o);
        List<double[]> v = new ArrayList<>(), t = new ArrayList<>(), w = new ArrayList<>(); Map<String, List<double[]>> g = new LinkedHashMap<>(); String at = "mesh";
        if (ready != null) g = ready.apply(n); else try (InputStream in = from.apply("meshes/" + n + ".obj")) {
            if (in == null) { System.err.println("nothing to wear: " + n); return o; }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)); String l; while ((l = r.readLine()) != null) {
                if (l.startsWith("v ")) v.add(three(l, 2)); else if (l.startsWith("vt ")) t.add(three(l, 3)); else if (l.startsWith("vn ")) w.add(three(l, 3)); else if (l.startsWith("g ")) at = l.substring(2).trim();
                else if (l.startsWith("f ")) {
                    String[] q = l.trim().split(" +"); int k = q.length - 1; if (k < 3) continue; double[] f = new double[23];
                    for (int i = 0; i < 4; i++) { String[] e = q[1 + Math.min(i, k - 1)].split("/"); double[] a = v.get(Integer.parseInt(e[0]) - 1), b = t.get(Integer.parseInt(e[1]) - 1), c = w.get(Integer.parseInt(e[2]) - 1); f[i * 5] = a[0]; f[i * 5 + 1] = a[1]; f[i * 5 + 2] = a[2]; f[i * 5 + 3] = b[0]; f[i * 5 + 4] = 1 - b[1]; for (int j = 0; j < 3; j++) f[20 + j] += c[j] / 4; }
                    g.computeIfAbsent(at, x -> new ArrayList<>()).add(f);
                }
            }
        } catch (Exception e) { throw new IllegalStateException("the shape " + n, e); }
        boolean whole = n.startsWith("arms/"); for (var e : g.entrySet()) { if (e.getKey().startsWith("hands") || e.getKey().startsWith("lhand")) continue; o.put(e.getKey(), whole ? List.of(one(e.getValue())) : boxes(e.getValue())); }
        // from afar: what was made for that, and where nothing was, its larger boxes alone
        if (whole && !n.endsWith("/mods")) for (var e : g.entrySet()) if (o.containsKey(e.getKey()) && !e.getKey().endsWith("~") && !g.containsKey(e.getKey() + "~") && e.getValue().size() > 500) { List<Piece> l = new ArrayList<>(); for (Piece p : boxes(e.getValue())) if (p.size > .052) l.add(p); o.put(e.getKey() + "~", l); } return o;
    }
    private static double[] three(String l, int from) { String[] q = l.substring(from).trim().split(" +"); double[] o = new double[3]; for (int i = 0; i < Math.min(3, q.length); i++) o[i] = Double.parseDouble(q[i]); return o; }
    private static Piece one(List<double[]> f) {
        Piece p = new Piece(); p.faces.addAll(f); double[] a = {1e9, 1e9, 1e9}, b = {-1e9, -1e9, -1e9}; for (double[] q : f) for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) { a[j] = Math.min(a[j], q[i * 5 + j]); b[j] = Math.max(b[j], q[i * 5 + j]); }
        p.mid = new V3((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2); double[] d = {b[0] - a[0], b[1] - a[1], b[2] - a[2]}; Arrays.sort(d); p.size = d[1]; return p;
    }
    /** Faces that share a corner belong to one box. */
    private static List<Piece> boxes(List<double[]> f) {
        int[] up = new int[f.size()]; for (int i = 0; i < up.length; i++) up[i] = i; Map<Long, Integer> at = new HashMap<>();
        for (int i = 0; i < f.size(); i++) for (int c = 0; c < 4; c++) { double[] q = f.get(i); long k = Math.round(q[c * 5] * 2000) * 73856093L ^ Math.round(q[c * 5 + 1] * 2000) * 19349663L ^ Math.round(q[c * 5 + 2] * 2000) * 83492791L; Integer j = at.putIfAbsent(k, i); if (j != null) { int a = root(up, i), b = root(up, j); if (a != b) up[a] = b; } }
        Map<Integer, List<double[]>> o = new LinkedHashMap<>(); for (int i = 0; i < f.size(); i++) o.computeIfAbsent(root(up, i), x -> new ArrayList<>()).add(f.get(i)); List<Piece> l = new ArrayList<>(); for (var q : o.values()) l.add(one(q)); return l;
    }
    private static int root(int[] up, int i) { while (up[i] != i) i = up[i] = up[up[i]]; return i; }

    /** One part of a suit in the frame of the bone it hangs on. joint: where that bone begins, in sixteenths as the suit is drawn; over and under: only boxes whose middle lies between these heights; least: nothing smaller than this, in sixteenths. */
    static void part(Ink i, String suit, String part, V3 joint, double over, double under, double least, boolean dim) {
        var s = shape("suit_" + suit); Ink.Sheet was = i.sheet();
        for (int lit = 0; lit < (dim ? 1 : 2); lit++) {
            List<Piece> l = s.get(part + (lit == 1 ? "Glow" : "")); if (l == null) continue; boolean open = false;
            for (Piece p : l) { double y = p.mid.y * 16; if (y < over || y > under || lit == 0 && p.size * 16 < least) continue; if (!open) { i.on("suit_" + suit, i.out(V3.ZERO), lit == 1); open = true; } lay(i, p, joint, 16); }
        }
        if (was != null) i.use(was);
    }
    private static void lay(Ink i, Piece p, V3 joint, double k) {
        double[] uv = new double[8]; for (double[] f : p.faces) { V3[] c = new V3[4]; for (int j = 0; j < 4; j++) { c[j] = new V3(f[j * 5] * k - joint.x, f[j * 5 + 1] * k - joint.y, f[j * 5 + 2] * k - joint.z); uv[j * 2] = f[j * 5 + 3]; uv[j * 2 + 1] = f[j * 5 + 4]; } i.quad(c[0], c[1], c[2], c[3], uv, new V3(f[20], f[21], f[22]), 0xFFFFFF); }
    }

    /** An arm as it is held: which one, what is screwed to it, how large, where its grip lies from the hips of the man in sixteenths, which way it points there. */
    public static final class Arm {
        public final String id; public final String[] with; public double k = 1.25; /** He stands far off. */ public boolean far; public V3 at = new V3(2.6, 9.0, -4.2); public Quat q = Quat.ID;
        /** After it has been drawn: where its lamp, its beam and its mouth are in the world, and the way it points. */
        public V3 beam, mouth, way;
        public Arm(String id, String... with) { this.id = id; this.with = with; }
        /** Raised to the eye; degrees to his left and up. */
        public Arm aim(double left, double up) { at = new V3(2.5, 8.9, -3.9); q = yaw(left).mul(tip(up)); return this; }
        /** Before the chest, its mouth to the ground. */
        public Arm low(double left, double down) { at = new V3(3.0, 5.4, -4.2); q = yaw(left).mul(tip(-down)); return this; }
    }
    private static Quat yaw(double d) { return Quat.axisAngle(new V3(0, 1, 0), Math.toRadians(d)); }
    private static Quat tip(double d) { return Quat.axisAngle(new V3(1, 0, 0), Math.toRadians(d)); }
    /** Where the two hands lie on it, where things are screwed on: its mouth, the rail over it, the one under it (how high, how far behind the grip, how large). */
    private record Kind(V3 right, V3 left, double[] mouth, double[] rail, double[] under) { }
    private static final Map<String, Kind> KINDS = Map.of(
            "ak12", new Kind(new V3(0, -.055, .010), new V3(0, -.020, -.300), new double[]{.052, -.585, 1}, new double[]{.104, -.06, 1}, new double[]{-.008, -.295, 1}),
            "gauss", new Kind(new V3(0, -.060, .010), new V3(0, -.010, -.235), new double[]{.060, -.660, 1}, null, new double[]{.007, -.235, 1}),
            "val", new Kind(new V3(0, -.055, .010), new V3(0, -.005, -.250), new double[]{.050, -.60, 1}, null, null));
    /** Draws it; the ink stands in the frame of his hips, upright, in sixteenths. Gives back where his hands have to be. */
    static V3[] arm(Ink i, Arm a) {
        Kind k = KINDS.get(a.id); Ink.Sheet was = i.sheet(); i.push().move(a.at).turn(a.q).size(16 * a.k * 1.0667); var s = shape("arms/" + a.id); boolean longer = Arrays.asList(a.with).contains("extmag"), quiet = Arrays.asList(a.with).contains("suppressor"); String tex = "arms/" + a.id;
        for (var e : s.entrySet()) { String g = e.getKey(); boolean rough = g.endsWith("~"); if (rough != (a.far && s.containsKey(rough ? g : g + "~"))) continue; if (rough) g = g.substring(0, g.length() - 1); if (g.equals("muzzle") || quiet && g.equals("mdev") || g.equals("sight") && Arrays.asList(a.with).contains("reddot")) continue; i.on(tex, i.out(V3.ZERO), e.getKey().equals("glow")); i.push(); for (Piece p : e.getValue()) { if (longer && g.equals("mag")) { V3 top = new V3(0, .04, 0); laid(i, p, top, 1.32); } else lay(i, p, V3.ZERO, 1); } i.pop(); }
        var m = shape("arms/mods"); for (String w : a.with) { double[] o = switch (w) { case "suppressor", "compensator" -> k.mouth; case "reddot", "scope4", "thermal" -> k.rail; case "laser", "foregrip" -> k.under; default -> null; }; if (o == null || a.far && !w.equals("suppressor")) continue; if (a.far) { i.on(Ink.PLAIN, i.out(V3.ZERO), false); i.box(-.019, o[0] - .019, o[1] - .19, .019, o[0] + .019, o[1], 0x1C1E20); continue; } double z = w.equals("laser") ? o[1] - .085 : o[1];
            for (String n : new String[]{w, w + "_glow"}) { List<Piece> l = m.get(n); if (l == null) continue; i.on("arms/mods", i.out(V3.ZERO), n.endsWith("glow")); i.push().move(0, o[0], z).size(o[2]); for (Piece p : l) lay(i, p, V3.ZERO, 1); i.pop(); } }
        V3 fore = k.left; if (Arrays.asList(a.with).contains("foregrip") && k.under != null) fore = new V3(0, k.under[0] - .05, k.under[1] + .01);
        a.beam = i.out(new V3(0, (k.under == null ? .02 : k.under[0]) - .012, (k.under == null ? -.3 : k.under[1]) - .135)); a.mouth = i.out(new V3(0, k.mouth[0], k.mouth[1] - (quiet ? .16 : .02))); a.way = i.way(new V3(0, 0, -1)); V3[] o = {i.out(k.right), i.out(fore)}; i.pop(); if (was != null) i.use(was); return o;
    }
    /** A longer magazine: stretched down from where it goes in. */
    private static void laid(Ink i, Piece p, V3 top, double k) { i.push().move(top); double[] uv = new double[8]; for (double[] f : p.faces) { V3[] c = new V3[4]; for (int j = 0; j < 4; j++) { c[j] = new V3(f[j * 5], (f[j * 5 + 1] - top.y) * k, f[j * 5 + 2]); uv[j * 2] = f[j * 5 + 3]; uv[j * 2 + 1] = f[j * 5 + 4]; } i.quad(c[0], c[1], c[2], c[3], uv, new V3(f[20], f[21], f[22]), 0xFFFFFF); } i.pop(); }
}
