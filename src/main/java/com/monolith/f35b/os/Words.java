package com.monolith.f35b.os;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** The ready phrases of the chat, and the names of our things in both languages: for the server, which by itself knows neither. */
public final class Words {
    /** So many of the first phrases say where one is. */
    public static final int PLACED = 14;
    public static final String[][] ALL = {{"Нужна помощь!", "I need help!"}, {"Прикройте меня", "Cover me"}, {"Атакую", "Attacking"}, {"Отхожу", "Falling back"}, {"Вижу врага", "Enemy in sight"}, {"Воздух!", "Enemy in the air!"}, {"Осторожно, мины", "Watch out, mines"}, {"Нужен ремонт", "I need repairs"}, {"Нужно топливо", "I need fuel"}, {"Нужен медик", "I need a medic"}, {"Все ко мне", "Everybody to me"}, {"Сбор у штандарта", "Gather at the standard"}, {"Еду к вам", "On my way"}, {"Ждите меня", "Wait for me"},
            {"Готов", "Ready"}, {"Понял", "Got it"}, {"Да", "Yes"}, {"Нет", "No"}, {"Спасибо!", "Thank you!"}, {"Привет!", "Hello!"}, {"Отличный выстрел!", "Nice shot!"}, {"Извини", "Sorry"}, {"Не стреляй, свои!", "Hold fire, friend!"}, {"Давай союз", "Let us be allies"}, {"Давай мир", "Let us make peace"}, {"Продаю технику", "Selling a vehicle"}, {"Куплю технику", "Buying a vehicle"}, {"Хорошая игра", "Good game"}};
    /** "@p:3|B-4, 120 / 40" in words. */
    public static String say(String s, boolean ru) { try { String[] w = s.substring(3).split("\\|", 2); int i = Integer.parseInt(w[0]); return i < 0 || i >= ALL.length ? s : ALL[i][ru ? 0 : 1] + (w.length > 1 ? "  ·  " + w[1] : ""); } catch (NumberFormatException e) { return s; } }

    private static JsonObject russian, english;
    private static JsonObject read(String f) { try (var in = Words.class.getResourceAsStream("/assets/monolith_f35b/lang/" + f + ".json")) { if (in != null) return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(); } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] words: " + e); } return new JsonObject(); }
    /** A name by its key, say "entity.monolith_f35b.t90m". */
    public static synchronized String name(String key, boolean ru) { if (russian == null) { russian = read("ru_ru"); english = read("en_us"); } JsonObject o = ru ? russian : english; return o.has(key) ? o.get(key).getAsString() : key.substring(key.lastIndexOf('.') + 1); }
    private Words() { }
}
