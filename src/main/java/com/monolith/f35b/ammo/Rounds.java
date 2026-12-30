package com.monolith.f35b.ammo;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.tech.Machine;
import com.monolith.f35b.tech.Tech;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every shell, belt, missile and bomb of the mod as a thing that can be made, carried and laid into a machine, and which machine takes which.
 * All of it is written down in {@code rounds.txt}, which tools/gen_rounds.py makes together with the pictures; the same file on both sides.
 */
public final class Rounds {
    /** @param n rounds in one of these things  @param made how many a job of the press makes */
    public record Round(String id, String tab, int n, int stack, int made, int seconds, Map<String, Integer> cost, Item[] it) {
        public Item item() { return it[0]; }
        public ItemStack one() { return new ItemStack(it[0]); }
        public net.minecraft.network.chat.Component name() { return one().getHoverName(); }
    }
    /** The tabs of the press. */
    public static final List<String> TABS = List.of("shell", "belt", "missile", "bomb", "heavy");
    public static final Map<String, Round> ALL = new LinkedHashMap<>();
    private static final Map<String, Map<String, String>> TAKES = new LinkedHashMap<>();
    private static final Map<Item, Round> BY = new IdentityHashMap<>();
    private Rounds() { }

    static {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(Rounds.class.getResourceAsStream("/data/monolith_f35b/rounds.txt"), StandardCharsets.UTF_8))) {
            for (String l; (l = in.readLine()) != null; ) {
                if (l.isBlank() || l.charAt(0) == '#') continue;
                String[] w = l.trim().split("\\s+");
                Map<String, String> kv = new LinkedHashMap<>();
                for (String s : w) { int e = s.indexOf('='); if (e > 0) kv.put(s.substring(0, e), s.substring(e + 1)); }
                if (l.charAt(0) == '@') { TAKES.put(w[0].substring(1), kv); continue; }
                Map<String, Integer> cost = new LinkedHashMap<>(); kv.forEach((k, v) -> cost.put(k, Integer.parseInt(v)));
                ALL.put(w[0], new Round(w[0], w[1], Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4]), Integer.parseInt(w[5]), cost, new Item[1]));
            }
        } catch (IOException e) { throw new IllegalStateException("rounds.txt", e); }
    }

    /** The things themselves; the press learns to make them. */
    public static void init() {
        for (Round r : ALL.values()) {
            ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id("round_" + r.id));
            r.it[0] = Registry.register(BuiltInRegistries.ITEM, k, new RoundItem(new Item.Properties().stacksTo(r.stack).setId(k), r)); BY.put(r.it[0], r);
        }
    }
    public static void jobs() {
        for (Round r : ALL.values()) {
            Map<Item, Integer> cost = new LinkedHashMap<>();
            r.cost.forEach((k, n) -> { Identifier i = k.indexOf(':') < 0 ? MonolithF35B.id(k) : Identifier.parse(k); cost.put(BuiltInRegistries.ITEM.getOptional(i).orElseThrow(() -> new IllegalStateException("rounds.txt: no such thing: " + k)), n); });
            Tech.RECIPES.put("round_" + r.id, new Tech.Recipe("round_" + r.id, Machine.PRESS, r.it[0], r.made, r.seconds, cost));
        }
    }
    public static List<Item> items() { List<Item> l = new ArrayList<>(); for (Round r : ALL.values()) l.add(r.it[0]); return l; }

    public static Round get(String id) { return ALL.get(id); }
    public static Round of(ItemStack s) { return s.isEmpty() ? null : BY.get(s.getItem()); }
    /** What this machine takes there; null: nothing one could bring. */
    public static Round of(String machine, String slot) {
        Map<String, String> m = TAKES.get(machine); String r = m == null ? null : m.get(slot);
        if (r == null) { m = TAKES.get("*"); r = m == null ? null : m.get(slot); }
        return r == null ? null : ALL.get(r);
    }

    private static Map<String, List<String>> users;
    /** The machines that take it, by their names in the game. */
    public static List<String> users(String round) {
        if (users == null) {
            Map<String, List<String>> u = new HashMap<>();
            TAKES.forEach((m, kv) -> { if (!m.equals("*")) for (String r : kv.values()) { List<String> l = u.computeIfAbsent(r, k -> new ArrayList<>()); if (!l.contains(m)) l.add(m); } });
            com.monolith.f35b.entity.Shells.slots((m, slot) -> { Round r = of(m, slot); if (r != null) { List<String> l = u.computeIfAbsent(r.id, k -> new ArrayList<>()); if (!l.contains(m)) l.add(m); } });
            users = u;
        }
        return users.getOrDefault(round, List.of());
    }
}
