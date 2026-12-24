package com.monolith.f35b.suit;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** One piece of armour and what it can do, in green. */
public class GearItem extends Item {
    public final Gear gear;
    public GearItem(Properties p, Gear g) { super(p); gear = g; }

    private static Component line(ChatFormatting c, String k, Object... a) { return Component.translatable("info.monolith_f35b.suit_" + k, a).withStyle(c); }
    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        Gear g = gear; ChatFormatting ok = ChatFormatting.GREEN;
        out.accept(line(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.AQUA, ChatFormatting.LIGHT_PURPLE, ChatFormatting.RED, ChatFormatting.GOLD}[g.rank], "rank" + g.rank));
        out.accept(line(ChatFormatting.YELLOW, g.helmet ? "head" : "points", g.points));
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
