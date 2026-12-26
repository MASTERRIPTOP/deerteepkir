package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Words;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** Ready phrases: one tap instead of typing, and everybody reads them in his own language to the letter. The first ones say where one is. */
final class Phrases {
    static final int PLACED = Words.PLACED;
    static final String[][] ALL = Words.ALL;
    static String of(int i) { return Os.L(ALL[i][0], ALL[i][1]); }
    /** What goes over the wire. */
    static String code(int i) {
        var p = Minecraft.getInstance().player; if (i >= PLACED || p == null) return "@p:" + i; int c = Lands.n > 0 ? Lands.cell(p.getX(), p.getZ()) : -1; return "@p:" + i + "|" + (c >= 0 ? com.monolith.f35b.war.War.code(c, Lands.n) + ", " : "") + p.getBlockX() + " / " + p.getBlockZ();
    }
    static String say(String s) { return Words.say(s, Os.L("ru", "en").equals("ru")); }
    static List<Integer> order() { List<Integer> l = new ArrayList<>(); for (int i = 0; i < ALL.length; i++) l.add(i); return l; }
    private Phrases() { }
}
