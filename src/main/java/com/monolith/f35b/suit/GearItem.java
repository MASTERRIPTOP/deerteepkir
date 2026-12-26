package com.monolith.f35b.suit;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** One piece of armour and what it can do, in green. */
public class GearItem extends Item {
    public final Gear gear;
    public GearItem(Properties p, Gear g) { super(p); gear = g; }

    /** In the inventory, as with a bundle: a plate on the cursor goes in, an empty cursor takes one out. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack suit, ItemStack other, Slot slot, ClickAction act, Player p, SlotAccess cursor) {
        if (act != ClickAction.SECONDARY || Plate.limit(gear) == 0) return false;
        Plate.Set s = Plate.in(suit);
        if (other.isEmpty()) {
            boolean front = s.chest() != 0;
            if (!front && s.back() == 0) return false;
            cursor.set(PlateItem.take(s, front)); suit.set(Plate.PLATES, s.with(front, null, 0));
        } else {
            if (!(other.getItem() instanceof PlateItem i) || i.plate == null || i.plate.ordinal() + 1 > Plate.limit(gear) || s.chest() != 0 && s.back() != 0) return false;
            suit.set(Plate.PLATES, s.with(s.chest() == 0, i.plate, Math.round((float) other.getDamageValue() / Math.max(1, other.getMaxDamage()) * i.plate.life))); other.shrink(1);
        }
        p.playSound(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_GENERIC.value(), .8f, .9f);
        return true;
    }

    private static Component line(ChatFormatting c, String k, Object... a) { return Component.translatable("info.monolith_f35b.suit_" + k, a).withStyle(c); }
    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        Gear g = gear; ChatFormatting ok = ChatFormatting.GREEN;
        out.accept(line(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.AQUA, ChatFormatting.LIGHT_PURPLE, ChatFormatting.RED, ChatFormatting.GOLD}[g.rank], g.nation != null ? "nation_" + g.nation : "rank" + g.rank));
        out.accept(line(ChatFormatting.YELLOW, g.helmet ? "head" : g.slot == net.minecraft.world.entity.EquipmentSlot.CHEST ? "points" : "more", g.points));
        if (g.slot == net.minecraft.world.entity.EquipmentSlot.LEGS) out.accept(line(ok, "camo"));
        if (g.slot == net.minecraft.world.entity.EquipmentSlot.FEET) out.accept(line(ok, "soft"));
        if (g.nation != null) out.accept(line(ChatFormatting.DARK_GREEN, "full"));
        if (Plate.limit(g) > 0) {
            Plate.Set p = Plate.in(s);
            for (boolean f1 : new boolean[]{true, false}) out.accept(p.plate(f1) == null ? line(ChatFormatting.DARK_GRAY, f1 ? "chest_empty" : "back_empty") : line(ChatFormatting.AQUA, f1 ? "chest" : "back", p.plate(f1).title(), p.left(f1)));
        }
        if (g.heat) out.accept(line(ok, "nt")); else if (g.night) out.accept(line(ok, "n"));
        if (g.cloak != 0) out.accept(g.cloak < 0 ? line(ok, "cloak") : line(ok, "cloak_for", g.cloak));
        if (g.flight) out.accept(line(ok, "flight"));
        if (g.regen > 0) out.accept(line(ok, "regen", g.regen == 2 ? "II" : "I"));
        if (g.markers) out.accept(line(ok, "markers"));
        if (g.speed > 0) out.accept(line(ok, "speed", Math.round(g.speed * 100)));
        if (g.blast > 0) out.accept(line(ok, "blast", Math.round(g.blast * 100)));
        if (g.jam > 0) out.accept(line(ok, "jam", Math.round(g.jam)));
        if (g.shield > 0) out.accept(line(ok, "shield", g.shield));
        if (g.pulse) out.accept(line(ok, "pulse"));
        if (g.wave) out.accept(line(ok, "wave"));
        if (g.medic > 0) out.accept(line(ok, "medic", g.medic));
        if (g.strong) out.accept(line(ok, "strong"));
        if (g.sealed) out.accept(line(ok, "sealed"));
        if (g.chute) out.accept(line(ok, "chute"));
    }
}
