package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the assembly shop can make and what it takes. The same table is read on both sides, from data/monolith_f35b/factory.txt. */
public final class Workshop {
    public record Recipe(String id, String tab, int seconds, int count, Item item, Map<Item, Integer> cost) { }
    /** What to take from the chests, what to give back in change of a broken block, what it comes to in the end, and what is not there. */
    public record Plan(Map<Item, Integer> take, Map<Item, Integer> change, Map<Item, Integer> paid, Map<Item, Integer> missing) { public boolean ok() { return missing.isEmpty(); } }

    public static final Map<String, Recipe> ALL = new LinkedHashMap<>();
    private static final Map<Item, Recipe> OF = new LinkedHashMap<>();
    /** Nine of the first are one of the second. */
    private static final Map<Item, Item> BLOCKS = Map.of(Items.IRON_INGOT, Items.IRON_BLOCK, Items.COPPER_INGOT, Items.COPPER_BLOCK, Items.GOLD_INGOT, Items.GOLD_BLOCK, Items.COAL, Items.COAL_BLOCK,
            Items.REDSTONE, Items.REDSTONE_BLOCK, Items.DIAMOND, Items.DIAMOND_BLOCK, Items.NETHERITE_INGOT, Items.NETHERITE_BLOCK);
    private static final List<Item> USED = new ArrayList<>();

    private Workshop() { }

    /** Once, when every item is registered. */
    public static void load() {
        ALL.clear(); OF.clear(); USED.clear();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(Workshop.class.getResourceAsStream("/data/monolith_f35b/factory.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.isBlank() || line.charAt(0) == '#') continue;
                String[] w = line.trim().split("\\s+");
                Item made = find(w[0]);
                if (made == null) continue;                                              // a machine that this build does not have
                int count = 1;
                Map<Item, Integer> cost = new LinkedHashMap<>();
                for (int i = 3; i < w.length; i++) {
                    if (w[i].startsWith("x")) { count = Integer.parseInt(w[i].substring(1)); continue; }
                    int e = w[i].indexOf('=');
                    Item what = find(w[i].substring(0, e));
                    if (what == null) throw new IllegalStateException("no such material: " + w[i]);
                    cost.merge(what, Integer.parseInt(w[i].substring(e + 1)), Integer::sum);
                }
                Recipe r = new Recipe(w[0], w[1], Integer.parseInt(w[2]), count, made, cost);
                ALL.put(r.id, r); OF.put(made, r);
            }
        } catch (Exception e) { throw new IllegalStateException("factory.txt", e); }
        for (Recipe r : ALL.values()) for (Item i : r.cost.keySet()) if (!USED.contains(i)) USED.add(i);
        for (Item i : List.copyOf(USED)) if (BLOCKS.containsKey(i)) USED.add(BLOCKS.get(i));
    }

    private static Item find(String name) {
        Identifier id = name.indexOf(':') < 0 ? MonolithF35B.id(name) : Identifier.parse(name);
        return BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }

    /** Everything that is worth counting in a chest. */
    public static List<Item> materials() { return USED; }

    public static Map<Item, Integer> count(Iterable<Container> from) {
        Map<Item, Integer> m = new LinkedHashMap<>();
        for (Container c : from) for (int i = 0, n = size(c); i < n; i++) { ItemStack s = c.getItem(i); if (!s.isEmpty() && USED.contains(s.getItem())) m.merge(s.getItem(), s.getCount(), Integer::sum); }
        return m;
    }
    /** Armour that is worn and the thing in the other hand are not material. */
    private static int size(Container c) { return c instanceof net.minecraft.world.entity.player.Inventory ? 36 : c.getContainerSize(); }

    /** Finished parts first; the ones that are short are made on the way from raw material, blocks are broken into ingots. */
    public static Plan plan(Map<Item, Integer> have, Recipe r, int times) {
        Map<Item, Integer> left = new LinkedHashMap<>(have), take = new LinkedHashMap<>(), change = new LinkedHashMap<>(), paid = new LinkedHashMap<>(), missing = new LinkedHashMap<>(), raw = new LinkedHashMap<>();
        r.cost.forEach((item, n) -> {
            int need = n * times, got = Math.min(need, left.getOrDefault(item, 0));
            Recipe part = OF.get(item);
            if (part == null) { raw.merge(item, need, Integer::sum); return; }
            if (got > 0) { take.merge(item, got, Integer::sum); paid.merge(item, got, Integer::sum); left.merge(item, -got, Integer::sum); }
            int more = need - got;
            if (more > 0) part.cost.forEach((i, k) -> raw.merge(i, k * more, Integer::sum));
        });
        raw.forEach((item, need) -> {
            int got = Math.min(need, left.getOrDefault(item, 0)), more = need - got;
            if (got > 0) { take.merge(item, got, Integer::sum); paid.merge(item, got, Integer::sum); }
            Item block = BLOCKS.get(item);
            if (more > 0 && block != null) {
                int b = Math.min(left.getOrDefault(block, 0), (more + 8) / 9);
                if (b > 0) {
                    int over = Math.max(0, b * 9 - more), whole = over > 0 ? b - 1 : b;
                    take.merge(block, b, Integer::sum);
                    if (whole > 0) paid.merge(block, whole, Integer::sum);
                    if (over > 0) { change.merge(item, over, Integer::sum); paid.merge(item, 9 - over, Integer::sum); }
                    more = Math.max(0, more - b * 9);
                }
            }
            if (more > 0) missing.merge(item, more, Integer::sum);
        });
        return new Plan(take, change, paid, missing);
    }

    public static void take(Iterable<Container> from, Map<Item, Integer> what) {
        Map<Item, Integer> left = new LinkedHashMap<>(what);
        for (Container c : from) {
            boolean touched = false;
            for (int i = 0, n = size(c); i < n; i++) {
                ItemStack s = c.getItem(i);
                int need = s.isEmpty() ? 0 : left.getOrDefault(s.getItem(), 0);
                if (need <= 0) continue;
                int k = Math.min(need, s.getCount());
                left.put(s.getItem(), need - k);
                c.removeItem(i, k);
                touched = true;
            }
            if (touched) c.setChanged();
        }
    }
}
