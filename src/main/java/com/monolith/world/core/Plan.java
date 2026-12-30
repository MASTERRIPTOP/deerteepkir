package com.monolith.world.core;

import com.monolith.world.core.sites.*;

import java.util.ArrayList;
import java.util.List;

/** The list of everything that stands in the world, and where. Places are named by hand and then set down where the land suits them. */
final class Plan {
    private Plan() { }
    private static final Layout.Col C = new Layout.Col();

    /** The land looked at from afar, a point every 32 blocks: enough to choose where things go. */
    static final class Coarse {
        static final int G = 32, N = Geo.SIZE / G; final float[] h = new float[N * N], m = new float[N * N]; final byte[] land = new byte[N * N]; final boolean[] river = new boolean[N * N];
        Coarse(Layout l) { java.util.stream.IntStream.range(0, N).parallel().forEach(j -> { Layout.Col c = new Layout.Col(); for (int i = 0; i < N; i++) { l.wild(-Geo.HALF + i * G + G / 2, -Geo.HALF + j * G + G / 2, c); int k = j * N + i; h[k] = (float) c.h; m[k] = c.mount; land[k] = (byte) c.land; river[k] = c.river < 0.9f; } }); }
        int k(int x, int z) { return Math.floorMod(Math.floorDiv(z + Geo.HALF, G), N) * N + Math.floorMod(Math.floorDiv(x + Geo.HALF, G), N); }
    }
    static Coarse K;
    static double h(Layout l, int x, int z) { return K.h[K.k(x, z)]; }
    /** How far the sea is from a point going one way: N, E, S, W; a big number if there is none within reach. */
    static int toSea(Layout l, int x, int z, int dir, int reach) { int dx = Canvas.du(dir), dz = Canvas.dv(dir); for (int d = 0; d <= reach; d += 16) if (h(l, x + dx * d, z + dz * d) < Geo.SEA - 2) { for (int e = Math.max(0, d - 16); e <= d; e += 4) if (l.wild(x + dx * e, z + dz * e, C).h < Geo.SEA - 2) return e; return d; } return 1 << 20; }
    /** The level a plot should be built at, and how rough the land under it is: {level, roughness, share of water in percent}. */
    static int[] ground(Layout l, int x, int z, int r) {
        double sum = 0, min = 1e9, max = -1e9; int n = 0, wet = 0, st = Math.max(16, r / 4);
        for (int j = -r; j <= r; j += st) for (int i = -r; i <= r; i += st) { double v = h(l, x + i, z + j); if (v < Geo.SEA - 1) wet++; v = Math.max(v, Geo.SEA); sum += v; min = Math.min(min, v); max = Math.max(max, v); n++; }
        return new int[]{Math.max(Geo.SEA + 3, (int) Math.round(sum / n)), (int) (max - min), wet * 100 / n};
    }

    /** A plot by the sea near a wished point: {x, z, quarter turns that put the sea to the south of the place, level}, or null. */
    static int[] coast(Layout l, int wx, int wz, int r, int search, int land) {
        int[] best = null; double bs = 1e18;
        for (int dz = -search; dz <= search; dz += 32) for (int dx = -search; dx <= search; dx += 32) {
            int x = Geo.wrap(wx + dx), z = Geo.wrap(wz + dz); int k = K.k(x, z); if (K.h[k] < Geo.SEA + 1 || land >= 0 && K.land[k] != land) continue;
            int[] g = ground(l, x, z, r); if (g[2] > 4 || g[1] > 14) continue;
            for (int d = 0; d < 4; d++) {
                int s = toSea(l, x, z, d, r + 150); if (s < r + 16 || s > r + 130) continue;
                int ox = x + Canvas.du(d) * (s + 260), oz = z + Canvas.dv(d) * (s + 260); if (h(l, ox, oz) > Geo.SEA - 6 || h(l, x + Canvas.du(d) * (s + 120), z + Canvas.dv(d) * (s + 120)) > Geo.SEA - 3) continue;       // open water beyond
                double score = Math.hypot(dx, dz) + g[1] * 20 + Math.abs(s - r - 50) * 1.5; if (score < bs && free(l, x, z, r + 120)) { bs = score; best = new int[]{x, z, (d + 2) & 3, Math.min(g[0], Geo.SEA + 5)}; }
            }
        }
        return best;
    }
    /** A level plot on dry land near a wished point: {x, z, level}, or null. */
    static int[] inland(Layout l, int wx, int wz, int r, int search, int land, int maxRough) {
        int[] best = null; double bs = 1e18; int st = search > 300 ? 48 : 32;
        for (int dz = -search; dz <= search; dz += st) for (int dx = -search; dx <= search; dx += st) {
            int x = Geo.wrap(wx + dx), z = Geo.wrap(wz + dz); int k = K.k(x, z); if (K.h[k] < Geo.SEA + 1 || land >= 0 && K.land[k] != land || K.river[k]) continue;
            double score = Math.hypot(dx, dz); if (score >= bs) continue;
            int[] g = ground(l, x, z, r); if (g[2] > 0 || g[1] > maxRough) continue;
            score += g[1] * 12; if (score < bs && free(l, x, z, r + 40)) { bs = score; best = new int[]{x, z, g[0]}; }
        }
        return best;
    }
    static boolean free(Layout l, int x, int z, int r) { for (Site s : l.sites) if (Geo.dist(x, z, s.x, s.z) < r + Math.hypot(s.hu, s.hv)) return false; return true; }

    /** name, land, wished x, wished z */
    private static final Object[][] CAPITALS = {
            {"ru", "Северск", Geo.RU, 500, -3600}, {"us", "Либерти", Geo.US, -2300, 3600}, {"ua", "Вольноград", Geo.UA, -2500, -2700}, {"de", "Айзенбург", Geo.DE, -4500, -2600},
            {"gb", "Туманный Порт", Geo.GB, -7200, -4700}, {"fr", "Сен-Люмьер", Geo.FR, -4700, -700}, {"cn", "Лунцзян", Geo.CN, 4300, -400}, {"il", "Тель-Нахар", Geo.IL, 2000, 2700}};

    private static final String[][] TOWNS = {
            {"Берёзовка", "Каменск", "Таёжный", "Белогорск", "Северный Яр", "Ледяной", "Сосновка", "Медвежий Кут", "Заимка"}, {"Спрингфилд", "Ред-Рок", "Оук-Ридж", "Дасти-Крик", "Нью-Хоуп", "Силвер-Лейк", "Форт-Пайн", "Блю-Вэлли", "Коппер-Хилл"}, {"Соняшное", "Вишнёвое", "Степное", "Золотая Нива", "Калиновка", "Тихий Яр", "Криничное"},
            {"Вальдхайм", "Штальберг", "Нойдорф", "Грюнфельд", "Айхенау", "Зильберталь"}, {"Эшфорд", "Рейвенмур", "Колдуотер", "Хайклифф"}, {"Монклер", "Бельвиль", "Розье", "Шато-Блан", "Виньоль", "Лавандье"},
            {"Байшань", "Чжулинь", "Хунхэ", "Цзиньша", "Лотосовый Пруд", "Юньган", "Тяньмэнь", "Цинхэ", "Байюнь"}, {"Нэве-Цур", "Эйн-Мидбар", "Бейт-Хол"}, {"Последний Колодец", "Ржавый Лог", "Пыльный", "Солончак", "Горелое"}, {"Полярный", "Ледокол", "Торос"}, {"Пальмира", "Коралловый", "Лагуна", "Жемчужный"}, {}, {}, {"Чаячий", "Якорный", "Маячный", "Тюлений", "Штормовой"}};
    private static final int[] N_TOWNS = {4, 4, 3, 3, 1, 3, 4, 1, 2, 1, 2, 0, 0, 2}, N_VILLAGES = {5, 5, 4, 3, 2, 3, 5, 2, 2, 1, 2, 0, 0, 3}, N_FARMS = {5, 6, 7, 4, 2, 5, 6, 1, 0, 0, 1, 0, 0, 1};

    /** The k-th of the points strewn over the world by chance: the same on every server. */
    private static int[] strewn(int k, int salt) { return new int[]{(Nz.hash(k, salt, 1001) >>> 4) % Geo.SIZE - Geo.HALF, (Nz.hash(k, salt, 2002) >>> 4) % Geo.SIZE - Geo.HALF}; }
    /** Points of one land, far enough from everything that stands already and from each other. */
    private static List<int[]> spots(Layout l, int land, int want, int r, int apart, int rough, int salt, boolean hills) {
        List<int[]> out = new ArrayList<>();
        for (int k = 0; k < 6000 && out.size() < want; k++) {
            int[] p = strewn(k, salt + land * 31); int q0 = K.k(p[0], p[1]); if (K.land[q0] != land || K.h[q0] < Geo.SEA + 2 || K.river[q0]) continue; if (hills != (K.m[q0] > 0.05f)) { if (hills) continue; if (K.m[q0] > 0.12f) continue; }
            if (!free(l, p[0], p[1], r + apart - 96)) continue; boolean near = false; for (int[] o : out) if (Geo.dist(o[0], o[1], p[0], p[1]) < 2 * r + apart - 96) near = true; if (near) continue;
            int[] q = inland(l, p[0], p[1], r, 96, land, rough); if (q == null) continue;
            boolean ok = free(l, q[0], q[1], r + apart); for (int[] o : out) if (Geo.dist(o[0], o[1], q[0], q[1]) < 2 * r + apart) ok = false; if (ok) out.add(q);
        }
        return out;
    }
    private static int turn(int x, int z) { return (Nz.hash(x, z, 77) >>> 8) & 3; }
    /** Which way a long place should lie so that the ground under it is most level: 0 or 1 quarter turns. */
    private static int lie(Layout l, int x, int z, int hu, int hv) {
        double a = 0, b = 0; for (int i = -4; i <= 4; i++) { a += Math.abs(h(l, x + i * hu / 4, z) - h(l, x, z)); b += Math.abs(h(l, x, z + i * hu / 4) - h(l, x, z)); } return a <= b ? 0 : 1;
    }

    static void sites(Layout l) {
        K = new Coarse(l);
        l.add(new Citadel());
        // the neutral town where everybody begins
        int[] p = coast(l, -1900, -700, 200, 420, Geo.HUB);
        if (p != null) { Town hub = new Town("hub", "Мирный", p[0], p[1], p[2], Geo.HUB, Town.CAPITAL, true, p[3]); l.add(hub); }
        for (Object[] c : CAPITALS) {
            int land = (Integer) c[2]; p = coast(l, (Integer) c[3], (Integer) c[4], 200, 900, land);
            if (p == null) { int[] q = inland(l, (Integer) c[3], (Integer) c[4], 210, 900, land, 12); if (q == null) { System.out.println("[monolith_world] no room for " + c[1]); continue; } l.add(new Town((String) c[0], (String) c[1], q[0], q[1], 0, land, Town.CAPITAL, false, q[2])); }
            else l.add(new Town((String) c[0], (String) c[1], p[0], p[1], p[2], land, Town.CAPITAL, true, p[3]));
        }
        // what the raiders hold: airfields, missile bases, radars
        Object[][] bases = {{"Аэродром «Пустошь»", Geo.WASTE, 3300, 5500}, {"Аэродром «Северный»", Geo.RU, 2600, -5200}, {"Аэродром «Каньон»", Geo.US, -4300, 5200}, {"Аэродром «Дракон»", Geo.CN, 5400, 1700}, {"Аэродром «Туман»", Geo.DE, -5300, -3700}};
        int n = 0; for (Object[] b : bases) { int[] q = inland(l, (Integer) b[2], (Integer) b[3], 300, 700, (Integer) b[1], 9); if (q == null) q = inland(l, (Integer) b[2], (Integer) b[3], 300, 1100, -1, 12); if (q == null) continue; int rot = lie(l, q[0], q[1], 300, 116) * 1 + 2 * ((Nz.hash(n, 5, 5) >>> 8) & 1); l.add(new AirBase("airbase" + ++n, (String) b[0], q[0], q[1], rot, (Integer) b[1], q[2])); }
        Object[][] silos = {{"Шахты «Полюс»", Geo.ARCTIC, -2600, -7900}, {"Шахты «Горелые»", Geo.WASTE, 2400, 6100}, {"Шахты «Тайга»", Geo.RU, -1500, -5500}};
        n = 0; for (Object[] b : silos) { int[] q = inland(l, (Integer) b[2], (Integer) b[3], 60, 500, (Integer) b[1], 8); if (q != null) l.add(new Silo("silo" + ++n, (String) b[0], q[0], q[1], (Integer) b[1], q[2])); }
        // towns and villages of every land
        for (int land = 0; land < TOWNS.length; land++) {
            String[] names = TOWNS[land]; int used = 0;
            for (int[] q : spots(l, land, N_TOWNS[land], 116, 520, 10, 11, false)) { if (used >= names.length) break; l.add(new Town("town_" + Geo.LAND[land] + (used + 1), names[used++], q[0], q[1], turn(q[0], q[1]), land, Town.TOWN, false, q[2])); }
            int v = 0; for (int[] q : spots(l, land, N_VILLAGES[land], 100, 340, 9, 23, false)) { v++; String nm = used < names.length ? names[used++] : "Хутор " + Geo.LAND_RU[land] + " " + v; l.add(new Town("village_" + Geo.LAND[land] + v, nm, q[0], q[1], turn(q[0], q[1]), land, Town.VILLAGE, false, q[2])); }
        }
        // oil, where the sand and the ice are
        int[][] oil = {{Geo.IL, 2}, {Geo.WASTE, 4}, {Geo.US, 2}, {Geo.RU, 2}, {Geo.ARCTIC, 1}, {Geo.CN, 1}, {Geo.TROPIC, 1}}; n = 0;
        for (int[] o : oil) for (int[] q : spots(l, o[0], o[1], 88, 600, 8, 37, false)) { n++; boolean sandy = l.wild(q[0], q[1], C).temp > 0.42f; l.add(new OilField("oil" + n, "Промысел «" + new String[]{"Чёрное золото", "Факел", "Вышки", "Скважина-7", "Баррель", "Пласт", "Фонтан", "Керн", "Буровая", "Жила", "Резерв", "Глубокий", "Северный"}[(n - 1) % 13] + "»", q[0], q[1], o[0], q[2], n % 2 == 0, sandy)); }
        Object[][] ref = {{"НПЗ «Пустошь»", Geo.WASTE, 2000, 5200}, {"НПЗ «Песок»", Geo.IL, 2900, 3100}, {"НПЗ «Север»", Geo.RU, 1700, -4400}, {"НПЗ «Запад»", Geo.US, -3600, 4300}, {"НПЗ «Восток»", Geo.CN, 5000, -1900}};
        n = 0; for (Object[] b : ref) { int[] q = inland(l, (Integer) b[2], (Integer) b[3], 106, 700, (Integer) b[1], 9); if (q != null) { n++; l.add(new Refinery("refinery" + n, (String) b[0], q[0], q[1], turn(q[0], q[1]), (Integer) b[1], q[2], n <= 2)); } }
        // works and mines
        int[][] works = {{Geo.RU, 1}, {Geo.US, 1}, {Geo.CN, 1}, {Geo.DE, 1}, {Geo.WASTE, 1}, {Geo.UA, 1}}; n = 0;
        for (int[] o : works) for (int[] q : spots(l, o[0], o[1], 106, 700, 9, 41, false)) { n++; l.add(new Factory("factory" + n, "Завод «" + new String[]{"Молот", "Прогресс", "Дракон", "Крупп", "Ржавый", "Заря"}[(n - 1) % 6] + "»", q[0], q[1], turn(q[0], q[1]), o[0], q[2], n % 2 == 1)); }
        int[][] mines = {{Geo.RU, 2}, {Geo.US, 2}, {Geo.CN, 2}, {Geo.DE, 1}, {Geo.FR, 1}, {Geo.WASTE, 1}}; n = 0;
        for (int[] o : mines) for (int[] q : spots(l, o[0], o[1], 68, 500, 16, 43, true)) { n++; l.add(new Mine("mine" + n, "Рудник «" + new String[]{"Глубокий", "Медный", "Титан", "Вольфрам", "Старый", "Карьер", "Северный", "Гранит", "Боксит"}[(n - 1) % 9] + "»", q[0], q[1], o[0], q[2], n % 3 == 0)); }
        int[][] radars = {{Geo.RU, 1}, {Geo.US, 1}, {Geo.CN, 1}, {Geo.WASTE, 1}, {Geo.FR, 1}, {Geo.ISLES, 1}}; n = 0;
        for (int[] o : radars) for (int[] q : spots(l, o[0], o[1], 46, 500, 14, 47, o[0] != Geo.ISLES && o[0] != Geo.WASTE)) { n++; l.add(new Radar("radar" + n, "РЛС «" + new String[]{"Зенит", "Око", "Купол", "Страж", "Горизонт", "Маяк"}[(n - 1) % 6] + "»", q[0], q[1], o[0], q[2])); }
        // camps of raiders on every land that is somebody's or nobody's
        int[] camps = {3, 3, 2, 2, 1, 2, 3, 1, 3, 1, 1, 0, 0, 2}; n = 0;
        for (int land = 0; land < camps.length; land++) for (int[] q : spots(l, land, camps[land], 48, 700, 10, 53, false)) { n++; l.add(new Outpost("outpost" + n, "Лагерь «" + new String[]{"Волк", "Шакал", "Ворон", "Кобра", "Гиена", "Стервятник", "Скорпион", "Барс", "Гюрза", "Росомаха", "Коршун", "Тарантул"}[(n - 1) % 12] + (n > 12 ? "-" + (n - 12) : "") + "»", q[0], q[1], turn(q[0], q[1]), land, q[2])); }
        // farms round the villages
        n = 0; for (int land = 0; land < N_FARMS.length; land++) for (int[] q : spots(l, land, N_FARMS[land], 74, 260, 7, 59, false)) { n++; l.add(new Farm("farm" + n, "Ферма", q[0], q[1], turn(q[0], q[1]) & 1, land, q[2])); }
        // platforms out at sea, lights on the capes
        int[][] rigs = {{1300, -1500}, {-1300, 1500}, {4200, 4300}, {-800, -7300}, {-6500, 2800}}; n = 0;
        for (int[] q : rigs) { for (int k = 0; k < 60; k++) { int x = q[0] + (k % 8) * 90, z = q[1] + (k / 8) * 90; double hh = h(l, x, z); if (hh < Geo.SEA - 14 && hh > Geo.SEA - 44 && free(l, x, z, 200)) { n++; l.add(new Rig("rig" + n, "Платформа «" + new String[]{"Нептун", "Шторм", "Риф", "Айсберг", "Бриз"}[n - 1] + "»", x, z, -1, n % 2 == 1)); break; } } }
        n = 0; for (int k = 0; k < 4000 && n < 10; k++) {
            int[] q = strewn(k, 71); if (K.h[K.k(q[0], q[1])] < Geo.SEA + 1 || K.h[K.k(q[0], q[1])] > Geo.SEA + 10) continue; Layout.Col c = l.wild(q[0], q[1], C); if (c.h < Geo.SEA + 1.5 || c.h > Geo.SEA + 9 || c.land == Geo.CITADEL) continue; int wet = 0; for (int d = 0; d < 4; d++) if (toSea(l, q[0], q[1], d, 64) < 64) wet++;
            if (wet < 2 || !free(l, q[0], q[1], 500)) continue; boolean far = true; for (Site s : l.sites) if (s instanceof Lighthouse && Geo.dist(s.x, s.z, q[0], q[1]) < 2200) far = false; if (!far) continue;
            n++; l.add(new Lighthouse("light" + n, "Маяк", q[0], q[1], c.land, (int) c.h));
        }
        // the bunker that opens at its hour. It comes last, and no road leads to it, so that everything else stands where it stood before there was one
        int[] bq = inland(l, 1200, 5600, 46, 900, Geo.WASTE, 9); if (bq == null) bq = inland(l, 1200, 5600, 46, 1500, -1, 12);
        if (bq != null) l.add(new Bunker("bunker1", "Бункер «Объект 17»", bq[0], bq[1], K.land[K.k(bq[0], bq[1])], bq[2])); else System.out.println("[monolith_world] no room for the bunker");
    }

    /** A plot as {@link #inland} finds it, but with no road on it or beside it. */
    private static int[] apart(Layout l, int wx, int wz, int r, int search, int land, int rough) {
        int[] best = null; double bs = 1e18;
        for (int dz = -search; dz <= search; dz += 32) for (int dx = -search; dx <= search; dx += 32) {
            int x = Geo.wrap(wx + dx), z = Geo.wrap(wz + dz); int k = K.k(x, z); if (K.h[k] < Geo.SEA + 2 || land >= 0 && K.land[k] != land || K.river[k]) continue;
            double score = Math.hypot(dx, dz); if (score >= bs) continue; int[] g = ground(l, x, z, r); if (g[2] > 0 || g[1] > rough) continue; score += g[1] * 12; if (score >= bs || !free(l, x, z, r + 60)) continue;
            boolean way = false; int q = r + 30; for (int b = -q; b <= q && !way; b += 12) for (int a = -q; a <= q && !way; a += 12) { double[] road = l.roads.by(Geo.wrap(x + a), Geo.wrap(z + b)); way = road != null && road[0] <= road[2] + 16; }
            if (!way) { bs = score; best = new int[]{x, z, g[0]}; }
        }
        return best;
    }
    /**
     * What has come with the map 1.4.0. It is set down when the roads are drawn already and where none of them runs, so that every place and every road
     * stands where it stood: more bunkers, one in every corner of the world, and the catacombs.
     */
    static void later(Layout l) {
        Object[][] b = {{"Бункер «Объект 4»", Geo.RU, -600, -4900}, {"Бункер «Объект 33»", Geo.US, -3500, 2600}, {"Бункер «Объект 58»", Geo.CN, 4900, -2300}, {"Бункер «Объект 101»", Geo.UA, -3300, -2000}}; int n = 1;
        for (Object[] q : b) { n++; int[] p = apart(l, (Integer) q[2], (Integer) q[3], 46, 900, (Integer) q[1], 10); if (p == null) p = apart(l, (Integer) q[2], (Integer) q[3], 46, 1400, -1, 12); if (p == null) { System.out.println("[monolith_world] no room for " + q[0]); continue; }
            Bunker s = new Bunker("bunker" + n, (String) q[0], p[0], p[1], K.land[K.k(p[0], p[1])], p[2]); s.rot = turn(p[0], p[1]); s.since = 2; l.add(s); }
        Object[][] c = {{"Катакомбы «Старый собор»", Geo.FR, -4900, 300}, {"Катакомбы «Чёрный склеп»", Geo.DE, -4000, -3400}, {"Катакомбы «Песчаные»", Geo.IL, 2700, 3300}}; n = 0;
        for (Object[] q : c) { n++; int[] p = apart(l, (Integer) q[2], (Integer) q[3], 62, 900, (Integer) q[1], 12); if (p == null) p = apart(l, (Integer) q[2], (Integer) q[3], 62, 1500, -1, 14); if (p == null) { System.out.println("[monolith_world] no room for " + q[0]); continue; }
            l.add(new Catacombs("catacombs" + n, (String) q[0], p[0], p[1], K.land[K.k(p[0], p[1])], p[2])); }
    }

    private interface Maker { Site make(String id, String name, int x, int z, int rot, int land, int y); }
    private static int put(Layout l, String id, int n, String name, int r, int rough, int land, int wx, int wz, Maker m) {
        int[] p = apart(l, wx, wz, r, 700, land, rough); if (p == null) p = apart(l, wx, wz, r, 1300, land, rough + 5); if (p == null) p = apart(l, wx, wz, r, 1500, -1, rough + 8); if (p == null) { System.out.println("[monolith_world] no room for " + name); return n; }
        Site s = m.make(id + (n + 1), name, p[0], p[1], turn(p[0], p[1]), K.land[K.k(p[0], p[1])], p[2]); return l.add(s) ? n + 1 : n;
    }
    /**
     * What has come with the map 1.5.0, set down like {@link #later}: nothing that stood before has moved. The largest go first, they are the hardest to find room for.
     */
    static void latest(Layout l) {
        int n = put(l, "station", 0, "АЭС «Монолит»", 200, 14, Geo.UA, -1500, -1900, Forts.Station::new);
        n = put(l, "ruins", 0, "Мёртвый район «Полесье»", 124, 13, Geo.DE, -5400, -2600, Forts.Ruins::new); put(l, "ruins", n, "Мёртвый район «Стекло»", 124, 12, Geo.WASTE, 4300, 4700, Forts.Ruins::new);
        Object[][] g = {{"Гарнизон «Гвардейский»", Geo.RU, 1700, -4900}, {"Форт «Либерти»", Geo.US, -3000, 4700}, {"Гарнизон «Лотос»", Geo.CN, 5600, -1200}, {"Казармы «Рейн»", Geo.DE, -4500, -3300}}; n = 0; for (Object[] q : g) n = put(l, "garrison", n, (String) q[0], 124, 12, (Integer) q[1], (Integer) q[2], (Integer) q[3], Forts.Garrison::new);
        Object[][] y = {{"Полигон «Капустник»", Geo.RU, 300, -5000}, {"Полигон «Мираж»", Geo.WASTE, 3000, 4500}}; n = 0; for (Object[] q : y) n = put(l, "range", n, (String) q[0], 128, 12, (Integer) q[1], (Integer) q[2], (Integer) q[3], Forts.Range::new);
        Object[][] d = {{"Арсенал «Сосна»", Geo.RU, 3200, -5900}, {"Арсенал «Каньон»", Geo.US, -4900, 4300}, {"Арсенал «Нефрит»", Geo.CN, 6100, 300}, {"Арсенал «Ржавый»", Geo.WASTE, 2700, 5900}, {"Арсенал «Степь»", Geo.UA, -2000, -3400}, {"Арсенал «Шварц»", Geo.DE, -5600, -2700}}; n = 0; for (Object[] q : d) n = put(l, "depot", n, (String) q[0], 70, 12, (Integer) q[1], (Integer) q[2], (Integer) q[3], Forts.Depot::new);
        Object[][] b = {{"Батарея «Гром»", Geo.RU, -300, -4000}, {"Батарея «Молния»", Geo.US, -2600, 6400}, {"Батарея «Тайфун»", Geo.CN, 4600, 1500}, {"Батарея «Кресси»", Geo.FR, -5700, -300}, {"Батарея «Пепел»", Geo.WASTE, 4800, 5200}}; n = 0; for (Object[] q : b) n = put(l, "battery", n, (String) q[0], 66, 12, (Integer) q[1], (Integer) q[2], (Integer) q[3], Forts.Battery::new);
        Object[][] a = {{"Позиция ПВО «Щит»", Geo.RU, 2100, -6200}, {"Позиция ПВО «Пэтриот»", Geo.US, -1500, 5000}, {"Позиция ПВО «Красный флаг»", Geo.CN, 5300, -2600}, {"Позиция ПВО «Купол»", Geo.IL, 2400, 3500}, {"Позиция ПВО «Чайка»", Geo.UA, -3300, -3300}}; n = 0; for (Object[] q : a) n = put(l, "sam", n, (String) q[0], 66, 12, (Integer) q[1], (Integer) q[2], (Integer) q[3], Forts.Sam::new);
        Object[][] t = {{"Укрепрайон «Рубеж»", Geo.RU, 500, -2200}, {"Укрепрайон «Аламо»", Geo.US, -3700, 3700}, {"Укрепрайон «Стена»", Geo.CN, 4100, -2700}, {"Укрепрайон «Запад»", Geo.DE, -4800, -3000}, {"Укрепрайон «Серый»", Geo.WASTE, 3600, 6000}, {"Укрепрайон «Нива»", Geo.UA, -2700, -2300}}; n = 0; for (Object[] q : t) n = put(l, "line", n, (String) q[0], 78, 12, (Integer) q[1], (Integer) q[2], (Integer) q[3], Forts.Line::new);
        // strewn over all lands: what has come down or was left behind
        String[] what = {"Упавший транспортник", "Сбитый вертолёт", "Разбитая колонна"}; n = 0;
        for (int k = 0; k < 4000 && n < 24; k++) {
            int[] p = strewn(k, 307); int q0 = K.k(p[0], p[1]); if (K.h[q0] < Geo.SEA + 3 || K.river[q0] || K.land[q0] == Geo.CITADEL || K.land[q0] == Geo.HUB) continue; boolean far = true; for (Site s : l.sites) if (s instanceof Forts.Crash && Geo.dist(s.x, s.z, p[0], p[1]) < 1700) far = false; if (!far) continue;
            int[] at = apart(l, p[0], p[1], 34, 128, -1, 9); if (at == null) continue; final int kind = n % 3; Site s = new Forts.Crash("crash" + (n + 1), what[kind], at[0], at[1], turn(at[0], at[1]), K.land[K.k(at[0], at[1])], at[2], kind); if (l.add(s)) n++;
        }
    }

    /** The net of roads: every place to its neighbours, the capitals by highways, the Citadel to the southern cape by the long bridge. */
    static void roads(Layout l, Roads r) {
        long t = System.nanoTime(); r.survey();
        List<Site> nodes = new ArrayList<>(); Site cit = null, hub = null; for (Site s : l.sites) { if (s instanceof Citadel) { cit = s; continue; } if (s.id.equals("hub")) hub = s; if (s.doors == null || s.doors.length > 0) nodes.add(s); }
        int n = nodes.size(); int[] comp = new int[n]; for (int i = 0; i < n; i++) comp[i] = i;
        List<double[]> pairs = new ArrayList<>();
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) { double d = Geo.dist(nodes.get(i).x, nodes.get(i).z, nodes.get(j).x, nodes.get(j).z); if (d < 3000) pairs.add(new double[]{d, i, j}); }
        pairs.sort((a, b) -> Double.compare(a[0], b[0]));
        for (double[] p : pairs) {
            int i = (int) p[1], j = (int) p[2], a = find(comp, i), b = find(comp, j); if (a == b) continue;
            Site x = nodes.get(i), y = nodes.get(j);
            int kind = big(x) && big(y) ? Roads.HIGHWAY : small(x) || small(y) ? Roads.TRACK : Roads.ROAD;
            if (r.connect(x, y, kind, 5)) comp[a] = b;
        }
        // a second way out of every capital
        for (int i = 0; i < n; i++) { Site x = nodes.get(i); if (!(x instanceof Town) || x.rank < 2 || x == hub) continue; int best = -1; double bd = 1e18; for (int j = 0; j < n; j++) { Site y = nodes.get(j); if (j == i || y.rank < 1 || !(y instanceof Town)) continue; double d = Geo.dist(x.x, x.z, y.x, y.z); if (d > 400 && d < bd && d < 2600 && !r.joined(x, y)) { bd = d; best = j; } } if (best >= 0) r.connect(x, nodes.get(best), Roads.HIGHWAY, 5); }
        // the town where everybody begins stands on an island: a highway over a long bridge takes them to the mainland
        if (hub != null && !r.touches(hub)) { final Site hb = hub; List<Site> near = new ArrayList<>(nodes); near.removeIf(s -> !(s instanceof Town) || s == hb || s.rank < 1); near.sort((a, b) -> Double.compare(Geo.dist(hb.x, hb.z, a.x, a.z), Geo.dist(hb.x, hb.z, b.x, b.z))); for (Site s : near) if (r.connect(hub, s, Roads.HIGHWAY, 18)) { System.out.println("[monolith_world] the bridge of the first town goes to " + s.name); break; } }
        // the Citadel: one long bridge from its southern gate to the nearest town of the mainland
        if (cit != null) { int[] g = cit.gate(cit.x, cit.z + 3000); List<Site> near = new ArrayList<>(nodes); near.removeIf(s -> !(s instanceof Town)); near.sort((a, b) -> Double.compare(Geo.dist(g[2], g[3], a.x, a.z), Geo.dist(g[2], g[3], b.x, b.z))); for (Site s : near) if (r.connect(cit, s, Roads.HIGHWAY, 26)) { System.out.println("[monolith_world] the bridge of the Citadel goes to " + s.name); break; } }
        int lone = 0; StringBuilder sb = new StringBuilder(); for (Site s : nodes) if (!r.touches(s)) { lone++; sb.append(' ').append(s.id); }
        System.out.println("[monolith_world] roads: " + r.count() + " in " + (System.nanoTime() - t) / 1000000 + " ms; no road to " + lone + ":" + sb);
    }
    private static boolean big(Site s) { return s.rank >= 2 || s instanceof Town && s.rank >= 1; }
    private static boolean small(Site s) { return s.rank == 0 || s instanceof Outpost || s instanceof Radar || s instanceof Mine || s instanceof OilField || s instanceof Silo; }
    private static int find(int[] c, int i) { while (c[i] != i) { c[i] = c[c[i]]; i = c[i]; } return i; }
}
