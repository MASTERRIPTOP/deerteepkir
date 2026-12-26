package com.monolith.f35b.life;

import com.monolith.f35b.MonolithF35B;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * What is sown and what is cooked of it. Eight plants, each with its season ({@link Almanac#PLANTS}): flax for bandages, tea against the cold,
 * buckwheat for strength, tomatoes, cucumbers, cabbage and onions for the table, and a herb the medicines are made of.
 */
public final class Farm {
    /** The plants; with a true the harvest itself is what is sown, like a potato. */
    public static final String[] CROPS = {"flax", "tea", "buckwheat", "tomato", "cucumber", "cabbage", "onion", "herb"};
    private static final boolean[] SELF = {false, false, true, false, false, false, true, false};
    /** What the harvest of each is called. */
    public static final String[] YIELD = {"flax_fibre", "tea_leaves", "buckwheat", "tomato", "cucumber", "cabbage", "onion", "herb"};
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static final List<Item> SEEDS = new ArrayList<>();

    /** A plant of the field: eight ages in four looks, as carrots have them. */
    public static final class Plant extends CropBlock {
        private final String seed;
        Plant(Properties p, String seed) { super(p); this.seed = seed; }
        @Override protected ItemLike getBaseSeedId() { return ITEMS.get(seed); }
    }
    /** Something eaten or drunk that does more than fill the stomach. */
    public static final class Dish extends Item {
        private final String id;
        Dish(Properties p, String id) { super(p); this.id = id; }
        @Override
        public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
            ItemStack r = super.finishUsingItem(s, l, e);
            if (e instanceof ServerPlayer p && Life.on(p)) { ate(p, id); Life.live(p).fresh = true; Life.dirty = true; }
            return r;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { out.accept(Component.translatable("item.monolith_f35b." + id + ".tip").withStyle(ChatFormatting.GRAY)); }
    }

    static void init() {
        for (int i = 0; i < CROPS.length; i++) {
            String id = CROPS[i], seed = SELF[i] ? YIELD[i] : id + "_seeds"; ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, MonolithF35B.id(id));
            Block b = Registry.register(BuiltInRegistries.BLOCK, bk, new Plant(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY).setId(bk), seed));
            BLOCKS.put(id, b);
            FoodProperties food = id.equals("onion") ? food(1, .2f) : null;
            Item.Properties p = props(seed).useItemDescriptionPrefix(); if (food != null) p = p.food(food);
            Item s = Registry.register(BuiltInRegistries.ITEM, key(seed), food != null ? new Sown(b, p, seed) : new BlockItem(b, p)); ITEMS.put(seed, s); SEEDS.add(s);
            if (!SELF[i]) { String y = YIELD[i]; int n = y.equals("tomato") || y.equals("cucumber") || y.equals("cabbage") ? 2 : 0; if (n > 0) dish(y, n, .3f, 64, false, null); else plain(y); }
        }
        plain("tea_brew"); plain("kasha_raw");
        dish("hot_tea", 1, .2f, 16, true, Items.GLASS_BOTTLE); dish("herbal_tea", 1, .2f, 16, true, Items.GLASS_BOTTLE);
        dish("kasha", 8, .8f, 16, false, Items.BOWL); dish("salad", 6, .6f, 16, false, Items.BOWL); dish("borscht", 10, .9f, 16, false, Items.BOWL); dish("ration", 9, .7f, 16, false, null);
        for (Item s : SEEDS) CompostingChanceRegistry.INSTANCE.add(s, .3f);
        for (String y : YIELD) CompostingChanceRegistry.INSTANCE.add(ITEMS.get(y), y.equals("cabbage") ? .65f : .4f);
        // now and then grass hides a seed of something that is not wheat
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (!source.isBuiltin() || Blocks.SHORT_GRASS.getLootTable().filter(key::equals).isEmpty() && Blocks.FERN.getLootTable().filter(key::equals).isEmpty()) return;
            LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1)).when(LootItemRandomChanceCondition.randomChance(.07f));
            for (Item s : SEEDS) pool.add(LootItem.lootTableItem(s));
            table.withPool(pool);
        });
    }
    /** An onion is eaten and planted with the same hand, as a carrot is. */
    private static final class Sown extends BlockItem {
        private final String id;
        Sown(Block b, Properties p, String id) { super(b, p); this.id = id; }
        @Override
        public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
            ItemStack r = super.finishUsingItem(s, l, e);
            if (e instanceof ServerPlayer p && Life.on(p)) { ate(p, id); Life.live(p).fresh = true; }
            return r;
        }
    }
    private static ResourceKey<Item> key(String id) { return ResourceKey.create(Registries.ITEM, MonolithF35B.id(id)); }
    private static Item.Properties props(String id) { return new Item.Properties().setId(key(id)); }
    private static FoodProperties food(int n, float sat) { return new FoodProperties.Builder().nutrition(n).saturationModifier(sat).build(); }
    private static void plain(String id) { ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM, key(id), new Item(props(id)))); }
    private static void dish(String id, int n, float sat, int stack, boolean drink, Item left) {
        Item.Properties p = props(id).stacksTo(stack); FoodProperties f = drink ? new FoodProperties.Builder().nutrition(n).saturationModifier(sat).alwaysEdible().build() : food(n, sat);
        p = drink ? p.food(f, Consumables.DEFAULT_DRINK) : p.food(f); if (left != null) p = p.usingConvertsTo(left);
        ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM, key(id), new Dish(p, id)));
    }
    public static Item of(String id) { return ITEMS.get(id); }
    public static List<Item> all() { return new ArrayList<>(ITEMS.values()); }

    /** What a meal does besides feeding. */
    static void ate(ServerPlayer p, String id) {
        Body b = Life.body(p);
        switch (id) {
            case "tomato", "cucumber" -> b.cool = Math.max(b.cool, 40);
            case "onion" -> b.warm = Math.max(b.warm, 30);
            case "hot_tea" -> { b.warm = Math.max(b.warm, 180); b.wet = Math.max(0, b.wet - .3f); }
            case "herbal_tea" -> { b.pain = Math.max(0, b.pain - 30); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0, true, false, true)); }
            case "kasha", "ration" -> b.fed = Math.max(b.fed, 600);
            case "salad" -> b.cool = Math.max(b.cool, 120);
            case "borscht" -> { b.warm = Math.max(b.warm, 240); b.fed = Math.max(b.fed, 300); }
            default -> { }
        }
    }
    private Farm() { }
}
