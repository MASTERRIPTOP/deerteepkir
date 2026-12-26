package com.monolith.f35b.suit;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A plate, or the repair kit when the plate is null. Used in the hand it goes into the worn carrier: chest first, crouching the back. */
public class PlateItem extends Item {
    public final Plate plate;
    public PlateItem(Properties p, Plate k) { super(p); plate = k; }

    static void say(Player p, String k, Object... a) { p.displayClientMessage(Component.translatable("hud.monolith_f35b." + k, a), true); }

    @Override
    public InteractionResult use(Level l, Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand), suit = p.getItemBySlot(EquipmentSlot.CHEST);
        Gear g = Gear.of(suit);
        boolean here = !l.isClientSide();
        if (g == null || Plate.limit(g) == 0) { if (here) say(p, "plate_none"); return InteractionResult.FAIL; }
        if (plate != null && plate.ordinal() + 1 > Plate.limit(g)) { if (here) say(p, "plate_heavy", Plate.limit(g)); return InteractionResult.FAIL; }
        p.startUsingItem(hand);
        if (here) l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, .8f, .8f);
        return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack s, LivingEntity who) { return plate == null ? 40 : 22; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.BOW; }

    @Override
    public ItemStack finishUsingItem(ItemStack held, Level l, LivingEntity who) {
        ItemStack suit = who.getItemBySlot(EquipmentSlot.CHEST); Gear g = Gear.of(suit);
        if (!(who instanceof Player p) || l.isClientSide() || g == null || Plate.limit(g) == 0) return held;
        if (plate == null) { repair(l, p, held, suit); return held; }
        if (plate.ordinal() + 1 > Plate.limit(g)) return held;
        Plate.Set s = Plate.in(suit);
        boolean front = !p.isSecondaryUseActive();
        if (front && s.chest() != 0 && s.back() == 0) front = false;                                  // the empty pocket first
        ItemStack old = take(s, front);
        suit.set(Plate.PLATES, s.with(front, plate, Math.round((float) held.getDamageValue() / Math.max(1, held.getMaxDamage()) * plate.life)));
        if (!p.hasInfiniteMaterials()) { held.shrink(1); if (!old.isEmpty() && !p.getInventory().add(old)) p.drop(old, false); }
        l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.PLAYERS, 1f, .8f);
        say(p, front ? "plate_in_chest" : "plate_in_back", plate.title());
        return held;
    }

    /** The plate of a pocket as an item with its wear. */
    static ItemStack take(Plate.Set s, boolean front) {
        Plate p = s.plate(front);
        if (p == null) return ItemStack.EMPTY;
        ItemStack i = new ItemStack(p.item);
        i.setDamageValue(Math.min(i.getMaxDamage() - 1, Math.round((float) s.wear(front) / p.life * i.getMaxDamage())));
        return i;
    }

    /** Straightens steel, sews the carrier; cracked ceramics stay cracked. */
    private InteractionResult repair(Level l, Player p, ItemStack held, ItemStack suit) {
        Plate.Set s = Plate.in(suit), was = s;
        for (boolean f : new boolean[]{true, false}) { Plate k = s.plate(f); if (k != null && k.steel) s = s.with(f, k, 0); }
        if (s.equals(was) && !suit.isDamaged()) { say(p, "plate_ceramic"); return InteractionResult.FAIL; }
        suit.set(Plate.PLATES, s); suit.setDamageValue(Math.max(0, suit.getDamageValue() - suit.getMaxDamage() / 2));
        if (!p.hasInfiniteMaterials()) held.shrink(1);
        l.playSound(null, p.getX(), p.getY(), p.getZ(), MonolithF35B.SND_SERVO, SoundSource.PLAYERS, 1f, .8f);
        say(p, "plate_repaired");
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        if (plate == null) { out.accept(Component.translatable("info.monolith_f35b.plate_kit").withStyle(ChatFormatting.GRAY)); return; }
        out.accept(Component.translatable("info.monolith_f35b.plate_what_" + plate.key).withStyle(ChatFormatting.GRAY));
        out.accept(Component.translatable("info.monolith_f35b.plate_stops", plate.stops).withStyle(ChatFormatting.GREEN));
        out.accept(Component.translatable("info.monolith_f35b.plate_life", plate.life - Math.round((float) s.getDamageValue() / Math.max(1, s.getMaxDamage()) * plate.life), plate.life).withStyle(ChatFormatting.YELLOW));
        if (plate.weight > 0) out.accept(Component.translatable("info.monolith_f35b.plate_weight", String.format(java.util.Locale.ROOT, "%.0f", plate.weight * 100)).withStyle(ChatFormatting.RED));
        out.accept(Component.translatable("info.monolith_f35b.plate_use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
