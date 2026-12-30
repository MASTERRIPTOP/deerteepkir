package com.monolith.f35b.relic;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.SoldierEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Consumer;

/**
 * The four keys of the vault of the Citadel and the shard the Warden leaves behind. A key has as many teeth as its number and shines in its own colour. It does not
 * burn, does not go out of the world while it lies about, and is seen from afar. Who hands the keys out and where they go in is the business of the map mod, which asks
 * for them by name; without that mod they are something to look at.
 */
public final class Relics {
    public static final String[] ROMAN = {"I", "II", "III", "IV"};
    public static final int[] TINT = {0x6FD0FF, 0x7CE08A, 0xF0B04A, 0xE8605A};
    public static final Item[] KEYS = new Item[4];
    public static Item SHARD;
    private Relics() { }

    private static <T extends Item> T item(String id, java.util.function.Function<Item.Properties, T> f, Item.Properties p) { ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id(id)); return Registry.register(BuiltInRegistries.ITEM, k, f.apply(p.setId(k))); }
    public static void init() {
        for (int i = 0; i < 4; i++) { int k = i + 1; KEYS[i] = item("monolith_key_" + k, p -> new Key(p, k), new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()); }
        SHARD = item("monolith_shard", Shard::new, new Item.Properties().stacksTo(4).rarity(Rarity.EPIC).fireResistant());
        // what lies on the ground does not vanish after five minutes, is not blown up and is seen through the grass
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e instanceof ItemEntity i && (of(i.getItem()) > 0 || i.getItem().is(SHARD))) { i.setUnlimitedLifetime(); i.setInvulnerable(true); i.setGlowingTag(true); } });
        Scenes.init();
    }
    /** Which key it is, 1 to 4; 0: none. */
    public static int of(ItemStack s) { if (!s.isEmpty()) for (int i = 0; i < 4; i++) if (s.is(KEYS[i])) return i + 1; return 0; }

    public static final class Key extends Item {
        public final int k;
        Key(Properties p, int k) { super(p); this.k = k; }
        @Override public Component getName(ItemStack s) { return Component.translatable(getDescriptionId()).withColor(TINT[k - 1]); }
        @Override public boolean isFoil(ItemStack s) { return true; }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { for (int i = 1; i <= 3; i++) out.accept(Component.translatable("hud.monolith_f35b.key_" + i).withColor(i < 3 ? 0xB8C0C8 : 0x808890)); }
    }
    /** Clenched in the fist it makes the armour hard and shows the men of the Monolith through the walls, for twelve seconds; then it rests. */
    public static final class Shard extends Item {
        private static final int LASTS = 240, RESTS = 4800;
        Shard(Properties p) { super(p); }
        @Override public boolean isFoil(ItemStack s) { return true; }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { for (int i = 1; i <= 3; i++) out.accept(Component.translatable("hud.monolith_f35b.shard_" + i).withStyle(i < 3 ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY)); }
        @Override
        public InteractionResult use(Level w, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand); if (p.getCooldowns().isOnCooldown(s)) return InteractionResult.PASS; if (!(w instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            p.getCooldowns().addCooldown(s, RESTS); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, LASTS, 1)); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, LASTS, 0)); p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, LASTS + 100, 0));
            List<SoldierEntity> foes = l.getEntitiesOfClass(SoldierEntity.class, p.getBoundingBox().inflate(48), e -> e.isAlive() && e.raider()); for (SoldierEntity e : foes) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, LASTS, 0));
            l.sendParticles(Fx.SOUL, p.getX(), p.getY() + 1, p.getZ(), 60, 0.5, 0.9, 0.5, 0.05); l.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 1.5f);
            p.displayClientMessage(Component.translatable("hud.monolith_f35b.shard_on", foes.size()).withColor(0x8AE6FF), true); return InteractionResult.SUCCESS;
        }
    }
}
