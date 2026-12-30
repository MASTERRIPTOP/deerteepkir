package com.monolith.f35b.tech;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.item.TipItem;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Electronics and metal. Three machines turn quartz into wafers, wafers into microchips and chips into the parts of a computer; a fourth, the smelter, turns raw ore into twice the metal and into alloyed parts;
 * the parts go into a system unit beside a desk, and what the unit is made of decides how much the desk can do:
 * how many devices it reaches and how far, how fast and how full its radar picture is, how much it keeps.
 * The list of what each machine makes is {@code tech.txt}, read the same on both sides.
 */
public final class Tech {
    /** The four parts of a computer, and how good a part can be. */
    public static final String[] PARTS = {"cpu", "ram", "ssd", "netcard"};
    public static final int CPU = 0, RAM = 1, SSD = 2, NET = 3, TOP = 3;
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static BlockEntityType<Machine.Works> WORKS;
    public static BlockEntityType<Unit.Box> BOX;
    public static BlockEntityType<Radar.Dish> DISH;
    public static Item CABLE;

    /** @param machine which of {@link Machine#ID} makes it */
    public record Recipe(String id, int machine, Item out, int count, int seconds, Map<Item, Integer> cost) { }
    public static final Map<String, Recipe> RECIPES = new LinkedHashMap<>();

    /** Set by the client: the windows of a machine and of a system unit. */
    public static Consumer<BlockPos> openMachine = p -> { }, openUnit = p -> { };

    private Tech() { }

    public static Item item(String id) { return ITEMS.get(id); }
    public static List<Item> all() { return new ArrayList<>(ITEMS.values()); }
    /** A part of the computer by its place and grade, null for none. */
    public static Item part(int slot, int grade) { return grade < 1 || grade > TOP ? null : ITEMS.get(PARTS[slot] + "_" + grade); }
    /** Which part this is: {place, grade}, or null. */
    public static int[] part(Item i) { for (int s = 0; s < PARTS.length; s++) for (int g = 1; g <= TOP; g++) if (ITEMS.get(PARTS[s] + "_" + g) == i) return new int[]{s, g}; return null; }

    private static Item plain(String id, int stack) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id(id));
        Item i = Registry.register(BuiltInRegistries.ITEM, k, new TipItem(new Item.Properties().stacksTo(stack).setId(k)));
        ITEMS.put(id, i);
        return i;
    }
    private static Block block(String id, float hard, VoxelShape[] shape, Function<BlockBehaviour.Properties, Block> make) {
        ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, MonolithF35B.id(id)); ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, MonolithF35B.id(id));
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().strength(hard, 6f).sound(SoundType.METAL).setId(bk);
        if (shape != null) p.noOcclusion();
        Block b = Registry.register(BuiltInRegistries.BLOCK, bk, make.apply(p));
        BLOCKS.put(id, b);
        ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(b, new Item.Properties().setId(ik).useBlockDescriptionPrefix())));
        return b;
    }
    /** A box in sixteenths, drawn for a block that looks north, and the same turned by one, two and three quarters. */
    static VoxelShape[] four(double x0, double y0, double z0, double x1, double y1, double z1) {
        VoxelShape[] o = new VoxelShape[4]; double[] v = {x0, y0, z0, x1, y1, z1};
        for (int k = 0; k < 4; k++) { o[k] = Block.box(v[0], v[1], v[2], v[3], v[4], v[5]); v = new double[]{16 - v[5], v[1], v[0], 16 - v[2], v[4], v[3]}; }
        return o;
    }

    public static void init() {
        for (int k = 0; k < Machine.ID.length; k++) { int kind = k; block(Machine.ID[k], 3.5f, null, p -> new Machine.Stand(p.lightLevel(s -> s.getValue(com.monolith.f35b.block.Army.LIT) ? (kind == Machine.SMELTER ? 14 : 9) : 0), kind)); }      // a machine at work is a light in the dark
        block("pc_unit", 2.5f, four(4, 0, 1, 12, 15, 15), p -> new Unit.Case(p, four(4, 0, 1, 12, 15, 15)));
        VoxelShape[] mast = {Shapes.or(Block.box(1, 0, 1, 15, 6, 15), Block.box(6, 6, 6, 10, 16, 10))};
        block("radar_station", 4f, new VoxelShape[]{mast[0], mast[0], mast[0], mast[0]}, p -> new Radar.Tower(p, new VoxelShape[]{mast[0], mast[0], mast[0], mast[0]}));
        plain("wafer", 64);
        for (int g = 1; g <= TOP; g++) plain("chip_" + g, 64);
        for (String part : PARTS) for (int g = 1; g <= TOP; g++) plain(part + "_" + g, 16);
        ResourceKey<Item> ck = ResourceKey.create(Registries.ITEM, MonolithF35B.id("net_cable"));
        CABLE = Registry.register(BuiltInRegistries.ITEM, ck, new Unit.Cable(new Item.Properties().stacksTo(1).setId(ck)));
        ITEMS.put("net_cable", CABLE);
        WORKS = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MonolithF35B.id("works"), FabricBlockEntityTypeBuilder.create(Machine.Works::new, BLOCKS.values().stream().filter(b -> b instanceof Machine.Stand).toArray(Block[]::new)).build());
        BOX = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MonolithF35B.id("pc_box"), FabricBlockEntityTypeBuilder.create(Unit.Box::new, BLOCKS.get("pc_unit")).build());
        DISH = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MonolithF35B.id("radar_dish"), FabricBlockEntityTypeBuilder.create(Radar.Dish::new, BLOCKS.get("radar_station")).build());
        load();
        Unit.init();
        Dispatch.init();
    }

    /** tech.txt: machine, name of the recipe, what comes out, how many, seconds, what goes in. Names without a colon are things of this mod. */
    private static void load() {
        RECIPES.clear();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(Tech.class.getResourceAsStream("/data/monolith_f35b/tech.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.isBlank() || line.charAt(0) == '#') continue;
                String[] w = line.trim().split("\\s+");
                int machine = List.of(Machine.ID).indexOf(w[0]);
                Item out = find(w[2]);
                if (machine < 0 || out == null) throw new IllegalStateException("no such machine or thing: " + line);
                Map<Item, Integer> cost = new LinkedHashMap<>();
                for (int i = 5; i < w.length; i++) {
                    int e = w[i].indexOf('=');
                    Item what = find(w[i].substring(0, e));
                    if (what == null) throw new IllegalStateException("no such material: " + w[i]);
                    cost.merge(what, Integer.parseInt(w[i].substring(e + 1)), Integer::sum);
                }
                RECIPES.put(w[1], new Recipe(w[1], machine, out, Integer.parseInt(w[3]), Integer.parseInt(w[4]), cost));
            }
        } catch (java.io.IOException | RuntimeException e) { throw new IllegalStateException("tech.txt", e); }
        com.monolith.f35b.ammo.Rounds.jobs();
    }
    private static Item find(String name) {
        Identifier id = name.indexOf(':') < 0 ? MonolithF35B.id(name) : Identifier.parse(name);
        return BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }
    /**
     * May this man change what that one has set up? Its owner, his countrymen and allies, and a commander of the server.
     * What nobody owns (set by a command, built before owners were kept) is anybody's. Whoever may not can still break the block where the land lets him.
     */
    public static boolean may(ServerPlayer p, String owner) {
        if (owner == null || owner.isEmpty() || owner.equals(p.getStringUUID()) || com.monolith.f35b.suit.Staff.commander(p)) return true;
        try { return com.monolith.f35b.war.War.friends(java.util.UUID.fromString(owner), p.getUUID()); } catch (IllegalArgumentException e) { return true; }
    }
    static void notYours(ServerPlayer p) { com.monolith.f35b.os.OsServer.note(p, "Это чужое: менять может хозяин, его страна и союзники", "Not yours: the owner, his country and allies may change it"); }
    public static List<Recipe> of(int machine) { List<Recipe> l = new ArrayList<>(); for (Recipe r : RECIPES.values()) if (r.machine == machine) l.add(r); return l; }

    /** What the screens ask for. */
    public static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (op.startsWith("works.")) { Machine.hear(p, op.substring(6), t); return true; }
        if (op.startsWith("unit.")) { Unit.hear(p, op.substring(5), t); return true; }
        if (op.startsWith("radar.")) { Radar.hear(p, op.substring(6), t); return true; }
        if (op.startsWith("call.")) { Dispatch.hear(p, op.substring(5), t); return true; }
        return false;
    }
}
