package com.monolith.f35b.war;

import com.monolith.f35b.os.Paint;

import java.util.List;
import java.util.Map;

/** The front as a picture and in a few words, for those who look at it from Discord or Telegram. */
public final class Chart {
    private static final int W = 960, MAP = 928, PAD = 16;
    private static final int[] GROUND = {0x20302A, 0x2A343C, 0x33291E, 0x38342A, 0x2E283A};
    public static boolean on() { return War.server != null && Conf.main.enabled; }

    /** Only that part of the map where something is, with some room around. */
    public static Paint draw(boolean ru) {
        int n = War.side(), a0 = n, b0 = n, a1 = -1, b1 = -1; Map<Integer, War.Region> r = War.st.regions; for (War.Region q : r.values()) { if (q.own.isEmpty() && q.by.isEmpty()) continue; a0 = Math.min(a0, q.cell % n); a1 = Math.max(a1, q.cell % n); b0 = Math.min(b0, q.cell / n); b1 = Math.max(b1, q.cell / n); }
        if (a1 < 0) { a0 = b0 = Math.max(0, n / 2 - 6); a1 = b1 = Math.min(n - 1, n / 2 + 5); } int k = Math.min(n, Math.max(10, Math.max(a1 - a0, b1 - b0) + 5)); int A = Math.max(0, Math.min(n - k, (a0 + a1 + 1 - k) / 2)), B = Math.max(0, Math.min(n - k, (b0 + b1 + 1 - k) / 2)), s = MAP / k, side = s * k, x0 = (W - side) / 2;
        List<War.Nation> all = Seasons.order(); List<War.Nation> l = all.subList(0, Math.min(12, all.size())); int rows = Math.max(1, l.size()), top = 76, row = 48; Paint p = new Paint(W, top + side + 56 + rows * row + 14, 0x12181A);
        p.text(ru ? "ФРОНТ" : "THE FRONT", PAD, 20, Paint.LARGE, 0x4CD08C); String h = hours(ru, true); p.text(h, W - PAD - Paint.width(h, Paint.SMALL), 28, Paint.SMALL, War.open(War.now()) ? 0xE8605A : 0x8FA09A);
        for (int j = 0; j < k; j++) for (int i = 0; i < k; i++) {
            int c = (B + j) * n + A + i, x = x0 + i * s, y = top + j * s; War.Region q = r.get(c); p.box(x, y, s, s, GROUND[War.kind(c)], 255); p.box(x, y, s, 1, 0xC8D8D0, 34); p.box(x, y, 1, s, 0xC8D8D0, 34); War.Nation o = q == null ? null : War.st.nations.get(q.own); if (o != null) { int rgb = War.COLOURS[o.color], e = Math.max(2, s / 18); p.box(x, y, s, s, rgb, 118); if (!same(o.id, c, -1, 0, n)) p.box(x, y, e, s, rgb, 255); if (!same(o.id, c, 1, 0, n)) p.box(x + s - e, y, e, s, rgb, 255); if (!same(o.id, c, 0, -1, n)) p.box(x, y, s, e, rgb, 255); if (!same(o.id, c, 0, 1, n)) p.box(x, y + s - e, s, e, rgb, 255); }
            if (q != null && !q.by.isEmpty()) { War.Nation e = War.st.nations.get(q.by); int m = Math.max(4, (int) (s * q.prog)); p.hatch(x + 2, y + 2, s - 4, s - 4, e == null ? 0xFFFFFF : War.COLOURS[e.color], 150); p.box(x, y + s - m, s, m, e == null ? 0xFFFFFF : War.COLOURS[e.color], 150); }
        }
        if (s >= 56) for (int j = 0; j < k; j++) for (int i = 0; i < k; i++) { int c = (B + j) * n + A + i; if (!War.owner(c).isEmpty()) p.text(War.code(c), x0 + i * s + 6, top + j * s + 4, Paint.SMALL, 0xF0F6F2); }
        for (War.Nation o : all) { int c = o.capital; if (c < 0) continue; int i = c % n - A, j = c / n - B; if (i < 0 || j < 0 || i >= k || j >= k) continue; boolean room = s >= 110; double q = Math.max(8, s * 0.19); int x = x0 + i * s + s / 2, y = top + j * s + (int) (s * (s >= 56 ? 0.52 : 0.4)); p.star(x, y, q + 2, 0x10181A); p.star(x, y, q, 0xFFE27A); p.rimmed(o.tag, x, Math.min(top + side - 28, y + (int) q), room ? Paint.LARGE : Paint.SMALL, 0xFFFFFF); }
        p.box(x0 - 2, top - 2, side + 4, 2, 0x33464A, 255); p.box(x0 - 2, top + side, side + 4, 2, 0x33464A, 255); p.box(x0 - 2, top, 2, side, 0x33464A, 255); p.box(x0 + side, top, 2, side, 0x33464A, 255);
        int y = top + side + 14, kx = PAD; for (int i = 0; i < GROUND.length; i++) { String w = (ru ? War.KIND : War.KINDS)[i].toLowerCase(java.util.Locale.ROOT); p.box(kx, y + 4, 18, 18, 0x4A5A5C, 255); p.box(kx + 1, y + 5, 16, 16, light(GROUND[i]), 255); kx = p.text(w, kx + 25, y + 1, Paint.SMALL, 0x8FA09A) + 26; } y += 42; if (l.isEmpty()) p.mid(ru ? "Стран пока нет" : "No countries yet", W / 2, y, Paint.LARGE, 0x8FA09A);
        for (War.Nation o : l) { p.box(PAD, y + 6, 26, 26, War.COLOURS[o.color], 255); String v = War.held(o.id) + (ru ? " обл." : " reg."); int vw = Paint.width(v, Paint.LARGE); p.text(Paint.cut("[" + o.tag + "] " + o.name, Paint.LARGE, W - PAD * 3 - 42 - vw), PAD + 42, y, Paint.LARGE, 0xE4ECE8); p.text(v, W - PAD - vw, y, Paint.LARGE, 0xF0B04A); y += row; }
        return p;
    }
    /** As it looks beside something dark. */
    private static int light(int c) { int o = 0; for (int i = 0; i < 24; i += 8) o |= Math.min(255, (c >> i & 255) * 17 / 10) << i; return o; }
    private static boolean same(String o, int c, int da, int db, int n) { int a = c % n + da, b = c / n + db; return a >= 0 && b >= 0 && a < n && b < n && War.owner(b * n + a).equals(o); }

    /** Whether the war is on now, and till when. */
    public static String hours(boolean ru, boolean brief) {
        if (War.always()) return ru ? "война открыта всегда" : "war at any hour"; boolean o = War.open(War.now()); long t = War.turn(); if (t == 0) return o ? ru ? "окно войны открыто" : "the hours of war are on" : ru ? "окно войны закрыто" : "the hours of war are over"; String in = Duty.span(t - War.now(), ru);
        return o ? (ru ? "окно войны открыто, ещё " : "the hours of war are on, for ") + in : (ru ? brief ? "до окна войны " : "окно войны откроется через " : brief ? "hours of war in " : "the hours of war begin in ") + in;
    }
    /** The countries and the best fighters. */
    public static String top(boolean ru) {
        StringBuilder b = new StringBuilder(); int i = 0; for (War.Nation n : Seasons.order()) { if (++i > 8) break; b.append(i).append(". [").append(n.tag).append("] ").append(n.name).append(": ").append(War.held(n.id)).append(ru ? " обл., взято " : " regions, taken ").append(n.taken).append('\n'); } if (i == 0) b.append(ru ? "Стран пока нет\n" : "No countries yet\n");
        List<String> m = Seasons.men(8); if (!m.isEmpty()) { b.append(ru ? "\nБойцы:\n" : "\nFighters:\n"); i = 0; for (String s : m) { String[] w = s.split("\\|"); b.append(++i).append(". ").append(w[0]).append(ru ? ": областей " : ": regions ").append(w[1]).append(ru ? ", уровень " : ", level ").append(Jobs.level(Integer.parseInt(w[2]))).append('\n'); } } return b.toString().strip();
    }
    private Chart() { }
}
