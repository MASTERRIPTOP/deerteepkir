package com.monolith.f35b.client.os;

import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** Ready phrases: one tap instead of typing, and everybody reads them in his own language to the letter. The first ones say where one is. */
final class Phrases {
    static final int PLACED = 14;
    static final String[][] ALL = {{"Нужна помощь!", "I need help!"}, {"Прикройте меня", "Cover me"}, {"Атакую", "Attacking"}, {"Отхожу", "Falling back"}, {"Вижу врага", "Enemy in sight"}, {"Воздух!", "Enemy in the air!"}, {"Осторожно, мины", "Watch out, mines"}, {"Нужен ремонт", "I need repairs"}, {"Нужно топливо", "I need fuel"}, {"Нужен медик", "I need a medic"}, {"Все ко мне", "Everybody to me"}, {"Сбор у штандарта", "Gather at the standard"}, {"Еду к вам", "On my way"}, {"Ждите меня", "Wait for me"},
            {"Готов", "Ready"}, {"Понял", "Got it"}, {"Да", "Yes"}, {"Нет", "No"}, {"Спасибо!", "Thank you!"}, {"Привет!", "Hello!"}, {"Отличный выстрел!", "Nice shot!"}, {"Извини", "Sorry"}, {"Не стреляй, свои!", "Hold fire, friend!"}, {"Давай союз", "Let us be allies"}, {"Давай мир", "Let us make peace"}, {"Продаю технику", "Selling a vehicle"}, {"Куплю технику", "Buying a vehicle"}, {"Хорошая игра", "Good game"}};
    static String of(int i) { return Os.L(ALL[i][0], ALL[i][1]); }
    /** What goes over the wire. */
    static String code(int i) {
        var p = Minecraft.getInstance().player; if (i >= PLACED || p == null) return "@p:" + i; int c = Lands.n > 0 ? Lands.cell(p.getX(), p.getZ()) : -1; return "@p:" + i + "|" + (c >= 0 ? com.monolith.f35b.war.War.code(c, Lands.n) + ", " : "") + p.getBlockX() + " / " + p.getBlockZ();
    }
    static String say(String s) { try { String[] w = s.substring(3).split("\\|", 2); int i = Integer.parseInt(w[0]); return i < 0 || i >= ALL.length ? s : of(i) + (w.length > 1 ? "  ·  " + w[1] : ""); } catch (NumberFormatException e) { return s; } }
    static List<Integer> order() { List<Integer> l = new ArrayList<>(); for (int i = 0; i < ALL.length; i++) l.add(i); return l; }
    private Phrases() { }
}
