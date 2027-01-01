package com.monolith.f35b.kit;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import com.monolith.f35b.os.OsServer;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * What a man takes along besides arms and armour: a parachute rig with a main canopy and a reserve, an aqualung and a headlamp.
 * None of it needs a place on the body: carried anywhere in the pockets it is worn, like the pack. What each one is doing is one number
 * that every eye is told, so the canopy over a man, the tank on his back and the light on his forehead are there for everybody.
 */
public final class Kit {
    /** The bits of {@link #STATE}. The lowest two are the canopy overhead: none, the main, the reserve, a main that has not opened. */
    public static final int CANOPY = 3, RIG = 4, SCUBA = 8, BREATH = 16, LAMP = 32, LIT = 64, FALL = 128, BRAKE = 0x300, SEAT = 0x400;
    public static final AttachmentType<Integer> STATE = AttachmentRegistry.create(MonolithF35B.id("kit"), b -> b.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));
    /** What a thing remembers about itself: a rig which of its canopies are out, an aqualung its air, a lamp whether it is on. */
    public static final DataComponentType<Integer> DATA = DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();
    public static Item PARACHUTE, AQUALUNG, HEADLAMP;
    public static Block COMPRESSOR, GLOW;
    private static final List<Item> ITEMS = new ArrayList<>();

    private Kit() { }

    public static List<Item> all() { return new ArrayList<>(ITEMS); }
    public static int state(net.minecraft.world.entity.Entity e) { return e.getAttachedOrElse(STATE, 0); }
    public static int canopy(net.minecraft.world.entity.Entity e) { return state(e) & CANOPY; }
    /** Belly to the ground with a rig on his back and nothing open over him. */
    public static boolean freefall(net.minecraft.world.entity.Entity e) { int s = state(e); return (s & FALL) != 0 && (s & CANOPY) == 0; }

    private static <T extends Item> T item(String id, java.util.function.Function<Item.Properties, T> make, int data) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id(id));
        T i = Registry.register(BuiltInRegistries.ITEM, k, make.apply(new Item.Properties().stacksTo(1).component(DATA, data).setId(k)));
        ITEMS.add(i);
        return i;
    }

    public static void init() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MonolithF35B.id("kit"), DATA);
        PARACHUTE = item("parachute", Rig::new, 0);
        AQUALUNG = item("aqualung", Tank::new, Scuba.FULL);
        HEADLAMP = item("headlamp", Torch::new, 0);
        ResourceKey<Block> ck = ResourceKey.create(Registries.BLOCK, MonolithF35B.id("compressor")); ResourceKey<Item> cik = ResourceKey.create(Registries.ITEM, MonolithF35B.id("compressor"));
        COMPRESSOR = Registry.register(BuiltInRegistries.BLOCK, ck, new Compressor(BlockBehaviour.Properties.of().strength(3f, 6f).sound(SoundType.METAL).setId(ck)));
        ITEMS.add(Registry.register(BuiltInRegistries.ITEM, cik, new BlockItem(COMPRESSOR, new Item.Properties().setId(cik).useBlockDescriptionPrefix())));
        ResourceKey<Block> gk = ResourceKey.create(Registries.BLOCK, MonolithF35B.id("glow"));
        GLOW = Registry.register(BuiltInRegistries.BLOCK, gk, new Lamp.Glow(BlockBehaviour.Properties.of().replaceable().strength(-1f, 3600000.8f).noLootTable().noOcclusion().noCollision().lightLevel(net.minecraft.world.level.block.LightBlock.LIGHT_EMISSION).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).setId(gk)));
        ServerTickEvents.END_SERVER_TICK.register(s -> { for (ServerPlayer p : s.getPlayerList().getPlayers()) tick(p); });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> s.execute(() -> { Lamp.clear(s, h.player.getUUID()); Chute.forget(h.player.getUUID()); }));
        ServerLifecycleEvents.SERVER_STOPPING.register(Lamp::clearAll);
    }

    /** The first of its kind in the pockets, the hands included; of several the one that is of most use. */
    private static void tick(ServerPlayer p) {
        ItemStack rig = ItemStack.EMPTY, tank = ItemStack.EMPTY, lamp = ItemStack.EMPTY;
        Inventory v = p.getInventory();
        for (int i = 0, n = v.getContainerSize(); i < n; i++) {
            ItemStack s = v.getItem(i); if (s.isEmpty()) continue;
            Item it = s.getItem();
            if (it == PARACHUTE) { if (rig.isEmpty() || s.getOrDefault(DATA, 0) < rig.getOrDefault(DATA, 0)) rig = s; }
            else if (it == AQUALUNG) { if (tank.isEmpty() || s.getOrDefault(DATA, 0) > tank.getOrDefault(DATA, 0)) tank = s; }
            else if (it == HEADLAMP) { if (lamp.isEmpty() || (s.getOrDefault(DATA, 0) & 1) != 0) lamp = s; }
        }
        boolean here = p.isAlive() && !p.isSpectator();
        int bits = here ? Chute.tick(p, rig) | Scuba.tick(p, tank) : 0;
        if (!here) { Chute.forget(p.getUUID()); Chute.far(p, false); Scuba.off(p); }
        boolean lit = here && !lamp.isEmpty() && (lamp.getOrDefault(DATA, 0) & 1) != 0;
        if (!lamp.isEmpty()) bits |= LAMP;
        if (lit) bits |= LIT;
        Lamp.tick(p, lit);
        if (bits != state(p)) p.setAttached(STATE, bits);
    }

    static ItemStack find(Player p, Item what) {
        Inventory v = p.getInventory();
        for (int i = 0, n = v.getContainerSize(); i < n; i++) if (v.getItem(i).is(what)) return v.getItem(i);
        return ItemStack.EMPTY;
    }

    /** What the hands ask for: the handle of the main, the cutaway, the brakes, the switch of the lamp. */
    public static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("kit.")) return false;
        switch (op) {
            case "kit.pull" -> Chute.pull(p);
            case "kit.cut" -> Chute.cut(p);
            case "kit.brake" -> Chute.brake(p, t.getIntOr("n", 0));
            case "kit.lamp" -> { ItemStack s = find(p, HEADLAMP); if (!s.isEmpty()) Torch.flip(p, s); }
            default -> { }
        }
        return true;
    }
    static void say(Player p, String key, Object... a) { p.displayClientMessage(Component.translatable("hud.monolith_f35b." + key, a), true); }

    // ------------------------------------------------------------------ the three things
    /** The rig: a main canopy that flies and a round reserve. After a jump it has to be packed again, on the ground, with both hands. */
    public static class Rig extends Item {
        /** Ticks of packing: the main alone, and with the reserve. */
        public static final int PACK = 80, PACK_BOTH = 160;
        public Rig(Properties p) { super(p); }
        @Override
        public InteractionResult use(Level l, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (s.getOrDefault(DATA, 0) == 0) { if (!l.isClientSide()) say(p, "rig_ready"); return InteractionResult.SUCCESS; }
            if (!p.onGround() || canopy(p) != 0) { if (!l.isClientSide()) say(p, "rig_ground"); return InteractionResult.FAIL; }
            p.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        @Override public int getUseDuration(ItemStack s, LivingEntity e) { return (s.getOrDefault(DATA, 0) & 2) != 0 ? PACK_BOTH : PACK; }
        @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.BRUSH; }
        @Override
        public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
            if (!l.isClientSide()) { s.set(DATA, 0); l.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1f, 0.8f); if (e instanceof Player p) say(p, "rig_packed"); }
            return s;
        }
        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            int n = s.getOrDefault(DATA, 0);
            out.accept(Component.translatable("info.monolith_f35b.rig_" + (n == 0 ? "packed" : (n & 2) != 0 ? "both" : "main")).withStyle(n == 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
            out.accept(Component.translatable(getDescriptionId() + ".tip").withStyle(ChatFormatting.GRAY));
        }
    }

    /** The aqualung: a tank with its regulator, a mask and fins. The bar under it is the air that is left. */
    public static class Tank extends Item {
        public Tank(Properties p) { super(p); }
        @Override public boolean isBarVisible(ItemStack s) { return s.getOrDefault(DATA, Scuba.FULL) < Scuba.FULL; }
        @Override public int getBarWidth(ItemStack s) { return Math.round(13f * Math.max(0, Math.min(Scuba.FULL, s.getOrDefault(DATA, Scuba.FULL))) / Scuba.FULL); }
        @Override public int getBarColor(ItemStack s) { int a = s.getOrDefault(DATA, Scuba.FULL); return a * 10 < Scuba.FULL ? 0xE8503C : a * 4 < Scuba.FULL ? 0xF0B040 : 0x4CC0E8; }
        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            int a = Math.max(0, s.getOrDefault(DATA, Scuba.FULL));
            out.accept(Component.translatable("info.monolith_f35b.air", a * 100 / Scuba.FULL, a / 600).withStyle(a * 10 < Scuba.FULL ? ChatFormatting.RED : ChatFormatting.AQUA));
            out.accept(Component.translatable(getDescriptionId() + ".tip").withStyle(ChatFormatting.GRAY));
        }
    }

    /** The headlamp: a use of it, or its key, switches it. */
    public static class Torch extends Item {
        public Torch(Properties p) { super(p); }
        static void flip(Player p, ItemStack s) {
            boolean on = (s.getOrDefault(DATA, 0) & 1) == 0;
            s.set(DATA, on ? 1 : 0);
            p.level().playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.5f, on ? 1.7f : 1.3f);
        }
        @Override
        public InteractionResult use(Level l, Player p, InteractionHand hand) {
            if (!l.isClientSide()) { ItemStack s = p.getItemInHand(hand); flip(p, s); p.getCooldowns().addCooldown(s, 12); }          // a long touch is one touch
            return InteractionResult.SUCCESS;
        }
        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            boolean on = (s.getOrDefault(DATA, 0) & 1) != 0;
            out.accept(Component.translatable("info.monolith_f35b.lamp_" + (on ? "on" : "off")).withStyle(on ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
            out.accept(Component.translatable(getDescriptionId() + ".tip", Component.keybind("key.monolith_f35b.headlamp")).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Fills an aqualung with air: every touch with the tank in hand gives a quarter. */
    public static class Compressor extends Army.Turned {
        public Compressor(Properties p) { super(p, null); }
        @Override
        protected InteractionResult useItemOn(ItemStack s, BlockState st, Level l, BlockPos at, Player p, InteractionHand hand, BlockHitResult h) {
            if (!s.is(AQUALUNG)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (l instanceof ServerLevel sl) {
                int a = s.getOrDefault(DATA, Scuba.FULL);
                if (a >= Scuba.FULL) say(p, "air_full");
                else {
                    a = Math.min(Scuba.FULL, a + Scuba.FULL / 4); s.set(DATA, a);
                    sl.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.6f); sl.playSound(null, at, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5f, 0.7f);
                    say(p, "air_filled", a * 100 / Scuba.FULL);
                }
            }
            return InteractionResult.SUCCESS;
        }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult h) {
            if (p instanceof ServerPlayer q) OsServer.note(q, "Компрессор: возьми акваланг в руку и коснись", "Compressor: touch it with the aqualung in hand");
            return InteractionResult.SUCCESS;
        }
    }
}
