package com.monolith.f35b.client.os;

import net.minecraft.client.input.KeyEvent;

import java.util.ArrayDeque;
import java.util.Random;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** For the long watch. */
public final class AppsGames {
    private static int best(String k) { return Os.set.best.getOrDefault(k, 0); }
    private static void best(String k, int v) { if (v > best(k)) { Os.set.best.put(k, v); Os.changed(); } }

    // ================================================================== mines
    public static final class Mines extends App {
        private static final int[] INKS = {0, 0xFF5AA8F4, 0xFF4CD08C, 0xFFF07068, 0xFFB07CF0, 0xFFF0B04A, 0xFF50D8D8, 0xFFF0F0F0, 0xFF909090};
        private int W = 14, H = 9, N = 18; private boolean[][] mine, open, flag; private boolean over, won, marking; private long begun, ended; private final Random r = new Random();
        public Mines() { wide = 270; high = 204; fresh(); }
        private void fresh() { mine = null; open = new boolean[H][W]; flag = new boolean[H][W]; over = won = false; begun = ended = 0; }
        private void lay(int cx, int cy) { mine = new boolean[H][W]; for (int k = 0; k < N; ) { int x = r.nextInt(W), y = r.nextInt(H); if (mine[y][x] || Math.abs(x - cx) < 2 && Math.abs(y - cy) < 2) continue; mine[y][x] = true; k++; } begun = System.currentTimeMillis(); }
        private int near(int x, int y) { int n = 0; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (x + a >= 0 && y + b >= 0 && x + a < W && y + b < H && mine[y + b][x + a]) n++; return n; }
        void dig(int x, int y) {
            if (over || won || flag[y][x]) return; if (mine == null) lay(x, y); if (mine[y][x]) { over = true; ended = System.currentTimeMillis(); open[y][x] = true; Os.sound(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), 0.3f); return; }
            ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[]{x, y}); while (!q.isEmpty()) { int[] c = q.poll(); if (c[0] < 0 || c[1] < 0 || c[0] >= W || c[1] >= H || open[c[1]][c[0]] || flag[c[1]][c[0]]) continue; open[c[1]][c[0]] = true; if (near(c[0], c[1]) == 0) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) q.add(new int[]{c[0] + a, c[1] + b}); }
            int left = 0; for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) if (!open[j][i]) left++; if (left == N) { won = true; ended = System.currentTimeMillis(); best("mines", 1000 - (int) Math.min(999, (ended - begun) / 1000)); }
        }
        @Override
        public void frame(Ui u) {
            int flags = 0; for (boolean[] a : flag) for (boolean f : a) if (f) flags++; long t = begun == 0 ? 0 : ((ended == 0 ? System.currentTimeMillis() : ended) - begun) / 1000; u.text(L("Мины ", "Mines ") + (N - flags), u.x + 6, u.y + 6, AMBER); u.text(won ? L("Чисто! ", "Clear! ") + t + L(" с", " s") : over ? L("Подорвался", "Blown up") : t + L(" с", " s"), u.x + 66, u.y + 6, won ? GREEN : over ? RED : DIM); if (u.button(L("Флажок", "Flag"), u.x + u.w - 112, u.y + 3, 50, 14, true, marking)) marking = !marking; if (u.button(L("Заново", "Again"), u.x + u.w - 58, u.y + 3, 54, 14)) fresh();
            int s = Math.min((u.w - 8) / W, (u.h - 24) / H), x0 = u.x + (u.w - s * W) / 2, y0 = u.y + 20 + (u.h - 22 - s * H) / 2;
            for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {
                int x = x0 + i * s, y = y0 + j * s; boolean o = open[j][i], m = mine != null && mine[j][i]; if (!o) { u.box(x, y, s - 1, s - 1, u.in(x, y, s - 1, s - 1) ? 0xFF6A8078 : 0xFF50645E); u.box(x, y, s - 1, 1, 0xFF7C948A); u.box(x, y, 1, s - 1, 0xFF7C948A); } else u.box(x, y, s - 1, s - 1, m ? 0xFF8A2A24 : 0xFF1C2628);
                if (flag[j][i]) { u.box(x + s / 2, y + 3, 1, s - 7, INK); u.box(x + s / 2 - 4, y + 3, 4, 4, RED); } else if (m && (o || over)) { u.soft(x + s / 2 - 3, y + s / 2 - 3, 6, 6, 0xFF0A0E0E); u.box(x + s / 2 - 1, y + s / 2 - 2, 1, 1, INK); } else if (o && near(i, j) > 0) { int n = near(i, j); u.text("" + n, x + (s - 6) / 2, y + (s - 8) / 2, INKS[n]); }
                if (u.tapped(x, y, s, s)) { if (marking || u.right) { if (!o && !over && !won) flag[j][i] = !flag[j][i]; } else dig(i, j); }
            }
        }
    }

    // ================================================================== snake
    public static final class Snake extends App {
        private static final int W = 22, H = 13; private final ArrayDeque<int[]> body = new ArrayDeque<>(); private int dx, dy, nx, ny; private int[] food; private boolean over, going; private long step; private final Random r = new Random();
        public Snake() { wide = 280; high = 200; fresh(); }
        private void fresh() { body.clear(); for (int i = 0; i < 3; i++) body.addLast(new int[]{8 - i, 6}); dx = nx = 1; dy = ny = 0; over = going = false; food(); }
        private void food() { do food = new int[]{r.nextInt(W), r.nextInt(H)}; while (on(food[0], food[1])); }
        private boolean on(int x, int y) { for (int[] b : body) if (b[0] == x && b[1] == y) return true; return false; }
        private void turn(int x, int y) { if (over) return; going = true; if (x != -dx || y != -dy) { nx = x; ny = y; } }
        @Override public boolean key(KeyEvent e) { switch (e.key()) { case 262, 68 -> turn(1, 0); case 263, 65 -> turn(-1, 0); case 264, 83 -> turn(0, 1); case 265, 87 -> turn(0, -1); case 257, 32 -> { if (over) fresh(); } default -> { return false; } } return true; }
        @Override
        public void frame(Ui u) {
            long now = System.currentTimeMillis(); int score = body.size() - 3; if (going && !over && now - step > Math.max(70, 150 - score * 2)) { step = now; dx = nx; dy = ny; int[] h = body.peekFirst(); int x = Math.floorMod(h[0] + dx, W), y = Math.floorMod(h[1] + dy, H); int[] tail = body.peekLast(); if (on(x, y) && !(tail[0] == x && tail[1] == y)) { over = true; best("snake", score); } else { body.addFirst(new int[]{x, y}); if (x == food[0] && y == food[1]) { food(); Os.sound(net.minecraft.sounds.SoundEvents.ITEM_PICKUP, 0.3f); } else body.removeLast(); } }
            int pad = 58, s = Math.min((u.w - pad - 8) / W, (u.h - 22) / H), x0 = u.x + 4, y0 = u.y + 18; u.text(L("Счёт ", "Score ") + score, x0, u.y + 5, INK); u.text(L("Рекорд ", "Best ") + best("snake"), x0 + 70, u.y + 5, AMBER); u.box(x0, y0, W * s, H * s, 0xFF10201A); for (int j = 0; j < H; j++) for (int i = j % 2; i < W; i += 2) u.box(x0 + i * s, y0 + j * s, s, s, 0xFF13261E);
            int k = 0; for (int[] b : body) { u.soft(x0 + b[0] * s, y0 + b[1] * s, s - 1, s - 1, mix(0xFFD4F48A, 0xFF3A9A5A, Math.min(1, k++ / 14f))); } u.soft(x0 + food[0] * s + 1, y0 + food[1] * s + 1, s - 2, s - 2, RED); if (over || !going) u.mid(over ? L("Конец. Нажми, чтобы заново", "Over. Tap to start again") : L("Крути в любую сторону", "Turn any way to start"), x0, y0 + H * s / 2 + (over ? -4 : s + 4), W * s, 0xFFFFFFFF); if (over && u.tapped(x0, y0, W * s, H * s)) fresh();
            int px = u.x + u.w - pad + 2, py = u.y + u.h / 2 - 27; if (u.button("▲", px + 18, py, 17, 17)) turn(0, -1); if (u.button("◄", px, py + 18, 17, 17)) turn(-1, 0); if (u.button("►", px + 36, py + 18, 17, 17)) turn(1, 0); if (u.button("▼", px + 18, py + 36, 17, 17)) turn(0, 1);
            if (u.live && u.held && (Math.abs(u.dx) > 2 || Math.abs(u.dy) > 2)) { if (Math.abs(u.dx) > Math.abs(u.dy)) turn(u.dx > 0 ? 1 : -1, 0); else turn(0, u.dy > 0 ? 1 : -1); }
        }
    }

    // ================================================================== 2048
    public static final class Twos extends App {
        private final int[] c = new int[16]; private int score; private double sx, sy; private boolean moved; private final Random r = new Random();
        private static final int[] COL = {0xFF2A3436, 0xFFE8DED0, 0xFFE6D8B8, 0xFFECB07A, 0xFFF0945E, 0xFFF07A5A, 0xFFEE5C3A, 0xFFECCE70, 0xFFECCA5E, 0xFFECC64A, 0xFFECC236, 0xFF4CD08C, 0xFF3FB0E0, 0xFF8A6CF0};
        public Twos() { wide = 230; high = 200; fresh(); }
        private void fresh() { java.util.Arrays.fill(c, 0); score = 0; add(); add(); }
        private void add() { int n = 0; for (int v : c) if (v == 0) n++; if (n == 0) return; int k = r.nextInt(n); for (int i = 0; i < 16; i++) if (c[i] == 0 && k-- == 0) c[i] = r.nextInt(10) == 0 ? 2 : 1; }
        private boolean stuck() { for (int i = 0; i < 16; i++) if (c[i] == 0 || i % 4 < 3 && c[i] == c[i + 1] || i < 12 && c[i] == c[i + 4]) return false; return true; }
        /** 0 left, 1 up, 2 right, 3 down. */
        void push(int d) {
            boolean ch = false; for (int l = 0; l < 4; l++) { int[] at = new int[4]; for (int k = 0; k < 4; k++) at[k] = switch (d) { case 0 -> l * 4 + k; case 1 -> k * 4 + l; case 2 -> l * 4 + 3 - k; default -> (3 - k) * 4 + l; }; int to = 0, last = 0; int[] o = new int[4]; for (int k = 0; k < 4; k++) { int v = c[at[k]]; if (v == 0) continue; if (v == last) { o[to - 1] = v + 1; score += 1 << v + 1; last = 0; } else { o[to++] = v; last = v; } } for (int k = 0; k < 4; k++) { if (c[at[k]] != o[k]) ch = true; c[at[k]] = o[k]; } } if (ch) { add(); best("twos", score); }
        }
        @Override public boolean key(KeyEvent e) { switch (e.key()) { case 263, 65 -> push(0); case 265, 87 -> push(1); case 262, 68 -> push(2); case 264, 83 -> push(3); default -> { return false; } } return true; }
        @Override
        public void frame(Ui u) {
            u.text(L("Счёт ", "Score ") + score, u.x + 6, u.y + 6, INK); u.text(L("Рекорд ", "Best ") + best("twos"), u.x + 78, u.y + 6, AMBER); if (u.button(L("Заново", "Again"), u.x + u.w - 56, u.y + 3, 52, 14)) fresh(); int s = Math.min(u.w - 8, u.h - 24) / 4, x0 = u.x + (u.w - s * 4) / 2, y0 = u.y + 20; u.soft(x0 - 2, y0 - 2, s * 4 + 3, s * 4 + 3, 0xFF1A2224);
            for (int i = 0; i < 16; i++) { int x = x0 + i % 4 * s, y = y0 + i / 4 * s, v = c[i]; u.soft(x, y, s - 1, s - 1, COL[Math.min(v, COL.length - 1)]); if (v > 0) { String t = "" + (1 << v); float k = t.length() > 3 ? 1 : 1.5f; u.big(t, x + (int) ((s - u.font.width(t) * k) / 2), y + (int) ((s - 8 * k) / 2), k, v < 3 ? 0xFF6A5E50 : 0xFFFFFFFF); } }
            if (stuck()) { u.box(x0, y0 + s * 2 - 12, s * 4 - 1, 24, 0xE0101617); u.mid(L("Ходов нет", "No moves left"), x0, y0 + s * 2 - 4, s * 4, INK); }
            if (!u.held) { sx = sy = 0; moved = false; } else if (u.live && !moved) { sx += u.dx; sy += u.dy; if (Math.max(Math.abs(sx), Math.abs(sy)) > 14) { push(Math.abs(sx) > Math.abs(sy) ? sx < 0 ? 0 : 2 : sy < 0 ? 1 : 3); moved = true; } }
        }
    }
    private AppsGames() { }
}
