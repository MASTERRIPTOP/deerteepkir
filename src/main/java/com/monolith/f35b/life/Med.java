package com.monolith.f35b.life;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** What a wounded man is treated with. Held and used, it goes on oneself; used on another player, on him: that takes as long and both see how far it is. */
public final class Med extends Item {
    public enum Kind {
        BANDAGE("bandage", 16, 0, 50, 40, true), TOURNIQUET("tourniquet", 4, 0, 20, 20, true), SPLINT("splint", 8, 0, 60, 50, false),
        MEDKIT("medkit", 1, 5, 80, 80, false), MEDBAG("medbag", 1, 12, 50, 50, false),
        PAIN("syringe_pain", 8, 0, 20, 20, true), ADRENALINE("syringe_adrenaline", 8, 0, 16, 16, true), STIM("syringe_stim", 8, 0, 20, 20, false), CLOT("syringe_clot", 8, 0, 20, 20, true), SALINE("saline", 4, 0, 100, 80, false);
        public final String id; final int stack, uses, self;
        /** Ticks it takes on another; whether a man who lies wounded can still use it on himself. */
        public final int other; public final boolean lying;
        Kind(String id, int stack, int uses, int self, int other, boolean lying) { this.id = id; this.stack = stack; this.uses = uses; this.self = self; this.other = other; this.lying = lying; }
        boolean syringe() { return this == PAIN || this == ADRENALINE || this == STIM || this == CLOT; }
        /** Whether there is anything for it to do. {@code other}: in the hands of somebody else. */
        public boolean fits(Body b, boolean other) {
            return switch (this) {
                case BANDAGE -> b.bleeding();
                case TOURNIQUET -> { boolean any = false; for (int z = Body.ARM_L; z < Body.ZONES; z++) any |= b.bleed[z] > 0 && !b.strap[z]; yield any; }
                case SPLINT -> { boolean any = false; for (int z = Body.ARM_L; z < Body.ZONES; z++) any |= b.broken[z] && !b.splint[z]; yield any; }
                case MEDKIT, MEDBAG -> other ? !b.whole() : !b.down && !b.whole();
                case PAIN -> b.pain > 10 && b.numb == 0;
                case ADRENALINE -> b.rush == 0;
                case STIM -> !b.down && b.stim == 0;
                case CLOT -> b.bleeding() && b.clotting == 0;
                case SALINE -> b.needsBlood() && b.drip == 0 && (other || !b.down);
            };
        }
        /** Why not, as the end of a line of the language file. */
        public String why(Body b) { return (this == MEDKIT || this == MEDBAG) && b.down ? "self" : id; }
        public void apply(ServerPlayer on, Body b, ServerPlayer by) {
            SoundEvent s = SoundEvents.WOOL_PLACE;
            switch (this) {
                case BANDAGE -> b.bandage();
                case TOURNIQUET -> { b.tie(); s = SoundEvents.ARMOR_EQUIP_LEATHER.value(); }
                case SPLINT -> { b.set(); s = SoundEvents.LADDER_STEP; }
                case MEDKIT -> { b.kit(); if (b.down) Life.rise(on, 6); on.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 0, true, false, true)); s = SoundEvents.BUNDLE_INSERT; }
                case MEDBAG -> { b.kit(); b.pain = Math.max(0, b.pain - 20); if (b.down) Life.rise(on, 10); on.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1, true, false, true)); s = SoundEvents.BUNDLE_INSERT; }
                case PAIN -> { b.painkiller(); s = SoundEvents.BEE_STING; }
                case ADRENALINE -> { if (b.down) Life.rise(on, 3); b.adrenaline(Life.conf); s = SoundEvents.BEE_STING; }
                case STIM -> { b.stimulant(); on.causeFoodExhaustion(4); s = SoundEvents.BEE_STING; }
                case CLOT -> { b.clotter(); s = SoundEvents.BEE_STING; }
                case SALINE -> { b.saline(); s = SoundEvents.BOTTLE_FILL; }
            }
            Life.sound(on, s, .8f, 1);
            if (b.freed > 0) { Life.give(by, new ItemStack(of("tourniquet"), b.freed)); b.freed = 0; }
            Life.bar(on, "life.monolith_f35b.done_" + id);
            if (by != on) Life.bar(by, "life.monolith_f35b.done_" + id);
        }
    }

    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public final Kind kind;
    private Med(Properties p, Kind k) { super(p); kind = k; }

    static void init() {
        for (Kind k : Kind.values()) { ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MonolithF35B.id(k.id)); Properties p = new Properties().setId(key); ITEMS.put(k.id, Registry.register(BuiltInRegistries.ITEM, key, new Med(k.uses > 0 ? p.durability(k.uses) : p.stacksTo(k.stack), k))); }
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MonolithF35B.id("syringe")); ITEMS.put("syringe", Registry.register(BuiltInRegistries.ITEM, key, new Item(new Properties().setId(key).stacksTo(16))));
    }
    public static Item of(String id) { return ITEMS.get(id); }
    public static List<Item> all() { return new ArrayList<>(ITEMS.values()); }
    /** One use gone: a bandage less, or a kit a little emptier. */
    static void spend(ServerPlayer p, ItemStack s, InteractionHand hand) { if (p.isCreative()) return; if (s.isDamageableItem()) s.hurtAndBreak(1, p, hand); else s.shrink(1); }

    @Override
    public InteractionResult use(Level l, Player p, InteractionHand hand) {
        Body b = p instanceof ServerPlayer q ? (Life.on(q) ? Life.body(q) : null) : Life.mine;
        if (b == null) return InteractionResult.PASS;
        if (b.down && !kind.lying || !kind.fits(b, false)) { if (p instanceof ServerPlayer q) Life.bar(q, "life.monolith_f35b.no_need_" + kind.why(b)); return InteractionResult.FAIL; }
        p.startUsingItem(hand); return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return kind.self; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return kind.syringe() || kind == Kind.SALINE ? ItemUseAnimation.DRINK : ItemUseAnimation.BRUSH; }
    @Override
    public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
        if (e instanceof ServerPlayer p && Life.on(p)) {
            Body b = Life.body(p);
            if (kind.fits(b, false) && (!b.down || kind.lying)) { kind.apply(p, b, p); spend(p, s, p.getUsedItemHand()); Life.touched(p); }
        }
        return s;
    }
    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        out.accept(Component.translatable("item.monolith_f35b." + kind.id + ".tip").withStyle(ChatFormatting.GRAY));
        if (kind.lying) out.accept(Component.translatable("life.monolith_f35b.tip_lying").withStyle(ChatFormatting.DARK_GREEN));
    }
}
