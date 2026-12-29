package com.monolith.f35b.oil;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What lies under the ground and what is made of it: nine metals and sulphur, oil, the pump, the refinery and the canisters. */
public final class Oil {
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static final Block ROCK = block("oil_rock", 2.4f, SoundType.STONE);
    /** The second lot of ores, found by the same names in the ground, in the hand and in the bar; sulphur has no bar. */
    public static final String[] MORE = {"nickel", "chromium", "lead", "lithium", "uranium", "sulfur"};
    static {
        for (String m : new String[]{"bauxite", "titanium", "tungsten"}) { block(m + "_ore", 3, SoundType.STONE); block("deepslate_" + m + "_ore", 4.5f, SoundType.DEEPSLATE); }
        for (String i : new String[]{"raw_bauxite", "raw_titanium", "raw_tungsten", "aluminium_ingot", "titanium_ingot", "tungsten_ingot"}) item(i, new Item(props(i)));
        for (String m : MORE) { int glow = m.equals("uranium") ? 5 : 0; block(m + "_ore", m.equals("uranium") ? 4 : 3, SoundType.STONE, glow); block("deepslate_" + m + "_ore", m.equals("uranium") ? 5.5f : 4.5f, SoundType.DEEPSLATE, glow); }
        for (String m : MORE) { item("raw_" + m, new Item(props("raw_" + m))); if (!m.equals("sulfur")) item(m + "_ingot", new Item(props(m + "_ingot"))); }
        for (String i : new String[]{"can_empty", "can_oil", "can_gasoline", "can_diesel", "can_kerosene"}) item(i, new Item(props(i).stacksTo(16)));
        item("oil_probe", new ProbeItem(props("oil_probe").stacksTo(1)));
        item("pumpjack", new PlantItem(props("pumpjack").stacksTo(1), false)); item("refinery", new PlantItem(props("refinery").stacksTo(1), true));
    }
    public static final EntityType<PlantEntity> PUMP = plant("pumpjack", 3.6f, 4.0f), REFINERY = plant("refinery", 4.6f, 5.0f);

    public static Item of(String id) { return ITEMS.get(id); }
    public static Item can(int kind) { return ITEMS.get(kind == Fuel.NONE ? "can_empty" : "can_" + Fuel.NAMES[kind]); }

    private static Item.Properties props(String id) { return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, MonolithF35B.id(id))); }
    private static void item(String id, Item i) { ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM, MonolithF35B.id(id), i)); }
    private static Block block(String id, float hard, SoundType sound) { return block(id, hard, sound, 0); }
    private static Block block(String id, float hard, SoundType sound, int glow) {
        Block b = Registry.register(BuiltInRegistries.BLOCK, MonolithF35B.id(id),
                new Block(BlockBehaviour.Properties.of().strength(hard, 3f).requiresCorrectToolForDrops().sound(sound).lightLevel(s -> glow).setId(ResourceKey.create(Registries.BLOCK, MonolithF35B.id(id)))));
        BLOCKS.put(id, b);
        item(id, new BlockItem(b, props(id).useBlockDescriptionPrefix()));
        return b;
    }
    private static EntityType<PlantEntity> plant(String id, float w, float h) {
        ResourceKey<EntityType<?>> k = ResourceKey.create(Registries.ENTITY_TYPE, MonolithF35B.id(id));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, k, EntityType.Builder.<PlantEntity>of(PlantEntity::new, MobCategory.MISC).sized(w, h).fireImmune().clientTrackingRange(12).updateInterval(20).build(k));
    }

    public static void init() {
        for (String f : new String[]{"bauxite_ore", "titanium_ore", "tungsten_ore", "oil_rock", "oil_rock_deep", "nickel_ore", "chromium_ore", "lead_ore", "lithium_ore", "uranium_ore", "sulfur_ore"})
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld().or(BiomeSelectors.tag(net.minecraft.tags.BiomeTags.IS_OVERWORLD)), GenerationStep.Decoration.UNDERGROUND_ORES, ResourceKey.create(Registries.PLACED_FEATURE, MonolithF35B.id(f)));
        PayloadTypeRegistry.playS2C().register(ModNetwork.FuelState.TYPE, ModNetwork.FuelState.CODEC);
        PayloadTypeRegistry.playC2S().register(ModNetwork.PlantAsk.TYPE, ModNetwork.PlantAsk.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ModNetwork.PlantAsk.TYPE, (p, ctx) -> { if (ctx.player().level().getEntity(p.id()) instanceof PlantEntity e) e.ask(ctx.player(), p.what()); });
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            ItemStack s = p.getItemInHand(hand);
            int kind = Fuel.NONE;
            for (int k = 1; k <= 3; k++) if (s.is(can(k))) kind = k;
            if (kind == Fuel.NONE || p.isSpectator() || p.isPassenger() || !(e instanceof Heavy h) || Fuel.kind(e) == Fuel.NONE) return InteractionResult.PASS;
            if (!(l instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
            int r = Fuel.pour(e, kind);
            Component c = r == Fuel.OK ? Component.translatable("hud.monolith_f35b.fuel_poured", name(kind), Math.round(h.solid().fuel.left() * 100))
                    : r == Fuel.FULL ? Component.translatable("hud.monolith_f35b.fuel_full") : r == Fuel.BUSY ? Component.translatable("hud.monolith_f35b.fuel_busy") : Component.translatable("hud.monolith_f35b.fuel_wrong", name(Fuel.kind(e)));
            p.displayClientMessage(c, true);
            if (r == Fuel.OK) {
                if (p instanceof net.minecraft.server.level.ServerPlayer q) com.monolith.f35b.war.Jobs.did(q, "fuel", "", 1);
                sl.playSound(null, e.getX(), e.getY() + 1, e.getZ(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 1f, 0.7f);
                if (!p.hasInfiniteMaterials()) { s.shrink(1); give(p, new ItemStack(can(Fuel.NONE))); }
            }
            return InteractionResult.SUCCESS;
        });
    }
    public static Component name(int kind) { return Component.translatable("fuel.monolith_f35b." + Fuel.NAMES[kind]); }
    static void give(Player p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }

    /** How much of a block lies within reach under a place, and where the nearest of it is. */
    public record Find(int below, int all, BlockPos near) { }
    public static Find seek(ServerLevel l, BlockPos at, Block what, int chunks, int reach) {
        int cx = at.getX() >> 4, cz = at.getZ() >> 4, below = 0, all = 0;
        BlockPos near = null;
        double best = 1e18;
        for (int a = -chunks; a <= chunks; a++) for (int b = -chunks; b <= chunks; b++) {
            if (!l.hasChunk(cx + a, cz + b)) continue;
            var c = l.getChunk(cx + a, cz + b);
            var s = c.getSections();
            for (int i = 0; i < s.length; i++) {
                if (s[i].hasOnlyAir() || !s[i].maybeHas(q -> q.is(what))) continue;
                int y0 = c.getSectionYFromSectionIndex(i) << 4;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    if (!s[i].getBlockState(x, y, z).is(what)) continue;
                    int px = (cx + a << 4) + x, pz = (cz + b << 4) + z, dx = px - at.getX(), dz = pz - at.getZ();
                    all++;
                    if (Math.abs(dx) <= reach && Math.abs(dz) <= reach && y0 + y <= at.getY()) below++;
                    double d = dx * (double) dx + dz * (double) dz;
                    if (d < best) { best = d; near = new BlockPos(px, y0 + y, pz); }
                }
            }
        }
        return new Find(below, all, near);
    }
    public static List<Item> all() { return new ArrayList<>(ITEMS.values()); }
    private Oil() { }
}
