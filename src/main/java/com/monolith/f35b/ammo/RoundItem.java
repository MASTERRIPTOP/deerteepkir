package com.monolith.f35b.ammo;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;
import java.util.function.Consumer;

/** Something to be fired: under its name stands who takes it and how to load it. */
public class RoundItem extends Item {
    public final Rounds.Round round;
    public RoundItem(Properties p, Rounds.Round r) { super(p); round = r; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        List<String> l = Rounds.users(round.id());
        if (!l.isEmpty()) {
            out.accept(Component.translatable("hud.monolith_f35b.round_for").withStyle(ChatFormatting.GRAY));
            MutableComponent row = Component.empty(); int n = 0, shown = 0;
            for (String m : l) {
                if (shown == 9 && l.size() > 10) { out.accept(row.append(Component.translatable("hud.monolith_f35b.round_more", l.size() - shown)).withStyle(ChatFormatting.DARK_GREEN)); row = null; break; }
                if (n > 0) row.append(", "); row.append(Component.translatable("entity.monolith_f35b." + m)); shown++;
                if (++n == 3) { out.accept(row.withStyle(ChatFormatting.DARK_GREEN)); row = Component.empty(); n = 0; }
            }
            if (row != null && n > 0) out.accept(row.withStyle(ChatFormatting.DARK_GREEN));
        }
        out.accept(Component.translatable("hud.monolith_f35b.round_how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
