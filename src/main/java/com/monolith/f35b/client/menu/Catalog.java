package com.monolith.f35b.client.menu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Every machine of the mod with its figures, from menu/arsenal.json. */
public final class Catalog {
    public static final String[] GROUPS = {"tank", "gun", "ifv", "heli", "jet", "rocket", "sea", "car", "drone"};
    public record Arm(String key, int count) {
        /** The name as the displays write it, without the empty places for keys and spare rounds. */
        public String text() {
            String k = "hud.monolith_f35b." + key;
            if (key.startsWith("w_")) return I18n.get(k) + ": " + count;
            return I18n.get(k, count, "", "").replaceAll("\\s*[+/\\[]\\s*]?\\s*$", "").replaceAll("\\s*\\[\\s*]", "");
        }
    }
    public static final class Entry {
        public final String id, group; public final float[] box = new float[6]; public final int mass, kmh, seats; public final List<Arm> arms = new ArrayList<>();
        Entry(String id, JsonObject o) {
            this.id = id; group = o.get("group").getAsString(); mass = o.get("mass").getAsInt(); kmh = o.get("kmh").getAsInt(); seats = o.get("seats").getAsInt();
            for (int i = 0; i < 6; i++) box[i] = o.getAsJsonArray("box").get(i).getAsFloat();
            for (var a : o.getAsJsonArray("arms")) arms.add(new Arm(a.getAsJsonArray().get(0).getAsString(), a.getAsJsonArray().get(1).getAsInt()));
        }
        public Component name() { return Component.translatable("entity.monolith_f35b." + id); }
        /** In the list the family name goes without saying. */
        Component brief() { return Component.literal(name().getString().replaceFirst("^(МОНОЛИТ|MONOLITH) ", "").replaceFirst(",.*$", "")); }
        boolean moves() { return group.equals("heli") || group.equals("drone"); }
    }
    private static List<Entry> all;
    public static List<Entry> all() {
        if (all != null) return all;
        List<Entry> l = new ArrayList<>();
        try (var in = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(MonolithF35B.id("menu/arsenal.json")), StandardCharsets.UTF_8)) {
            JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
            for (String k : o.keySet()) if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(MonolithF35B.id(k))) l.add(new Entry(k, o.getAsJsonObject(k)));
        } catch (Exception e) { System.err.println("[monolith_f35b] arsenal: " + e); }
        return all = l;
    }
    public static List<Entry> of(String group) { return all().stream().filter(e -> e.group.equals(group)).toList(); }
    private Catalog() { }
}
