package com.monolith.f35b.client.os;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;

/** The keys beside a locked door. */
public final class CodeScreen extends UiScreen {
    private final BlockPos at; private String s = "";
    public CodeScreen(BlockPos at) { super("code"); this.at = at; }
    private static final String[] K = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "OK"};
    private void put(String k) { if (k.equals("⌫")) { if (!s.isEmpty()) s = s.substring(0, s.length() - 1); } else if (k.equals("OK")) { if (s.length() >= 3) { Os.send("code", "pos", at.asLong(), "pin", s); onClose(); } } else if (s.length() < 6) s += k; }
    @Override
    protected void paint(Ui u) {
        int w = 120, h = 168, x = (width - w) / 2, y = (height - h) / 2; u.soft(x - 3, y - 3, w + 6, h + 6, 0xFF4A5256); u.soft(x, y, w, h, 0xFF1A2022); u.mid(Os.L("Код двери", "Door code"), x, y + 6, w, Ui.DIM); u.soft(x + 10, y + 20, w - 20, 22, 0xFF0C1A12); String q = "●".repeat(s.length()); u.big(q, x + (w - (int) (u.font.width(q) * 1.4f)) / 2, y + 26, 1.4f, 0xFF6CF0A4);
        for (int i = 0; i < 12; i++) if (u.button(K[i], x + 10 + i % 3 * 34, y + 48 + i / 3 * 29, 32, 26, true, K[i].equals("OK"))) put(K[i]);
    }
    @Override protected boolean typed(KeyEvent e) { int k = e.key(); if (k >= 48 && k <= 57) put("" + (k - 48)); else if (k >= 320 && k <= 329) put("" + (k - 320)); else if (k == 259) put("⌫"); else if (k == 257 || k == 335) put("OK"); else return false; return true; }
    @Override public void tick() { if (minecraft.player == null || !at.closerToCenterThan(minecraft.player.position(), 12)) onClose(); }
}
