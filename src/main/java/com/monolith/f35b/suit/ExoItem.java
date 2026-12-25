package com.monolith.f35b.suit;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A folded exoskeleton: used, it closes round whatever is worn on the chest, or is worn by itself. Modules, batteries and injectors are its brothers: all of them go into the worn piece by a use, or into any piece in the inventory by a right click. */
public class ExoItem extends Item {
    public final Exo.Frame frame;
    public ExoItem(Properties p, Exo.Frame f) { super(p); frame = f; }

    private static Component line(ChatFormatting c, String k, Object... a) { return Component.translatable("info.monolith_f35b.exo_" + k, a).withStyle(c); }
    @Override
    public InteractionResult use(Level l, Player p, InteractionHand hand) { if (!l.isClientSide()) Exos.wear(p, hand); return InteractionResult.SUCCESS; }
    @Override public boolean overrideStackedOnOther(ItemStack held, Slot slot, ClickAction act, Player p) { return act == ClickAction.SECONDARY && slot.hasItem() && slot.allowModification(p) && Exos.fit(held, slot.getItem(), p, true) != null && done(slot, p); }
    @Override public boolean overrideOtherStackedOnMe(ItemStack me, ItemStack other, Slot slot, ClickAction act, Player p, SlotAccess cursor) { return false; }
    static boolean done(Slot slot, Player p) { slot.setChanged(); p.playSound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), .8f, 1.1f); return true; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { out.accept(line(ChatFormatting.GRAY, "what_" + frame.key)); lines(s, out); out.accept(line(ChatFormatting.DARK_GRAY, "use")); }
    /** The state of whatever is fastened to a piece; other armour shows it too. */
    public static void lines(ItemStack s, Consumer<Component> out) {
        Exo x = s.get(Exo.TYPE); if (x == null) return; Exo.Frame b = x.body(); ChatFormatting ok = ChatFormatting.GREEN;
        if (b != null) {
            if (!(s.getItem() instanceof ExoItem)) out.accept(line(ChatFormatting.GOLD, "frame", new ItemStack(b.item).getHoverName())); out.accept(line(x.charge() > 2000 ? ChatFormatting.AQUA : ChatFormatting.RED, "charge", x.charge() / 100));
            if (b.speed != 0) out.accept(line(b.speed > 0 ? ok : ChatFormatting.RED, "speed", (b.speed > 0 ? "+" : "") + Math.round(b.speed * 100))); if (b.armour > 0) out.accept(line(ok, "armour", b.armour)); if (b.might > 0) out.accept(line(ok, "might", Math.round(b.might))); if (b.dig > 0) out.accept(line(ok, "dig", Math.round(b.dig * 100))); out.accept(line(ok, "jump"));
        }
        var l = x.fitted(); if (b != null || !l.isEmpty()) out.accept(line(ChatFormatting.YELLOW, "mods", l.size(), x.places())); for (String m : l) { Exo.Mod q = Exo.mod(m); if (q != null) out.accept(Component.literal("• ").append(new ItemStack(q.item).getHoverName()).withStyle(ChatFormatting.GRAY)); }
        if (x.has(Exo.Mod.AUTO)) { var t = Component.empty(); var z = x.magazine(); for (int i = 0; i < Exo.ROOM; i++) { Exo.Shot q = i < z.size() ? Exo.shot(z.get(i)) : null; t.append(Component.literal(q == null ? "▯" : "▮").withColor(q == null ? 0x6A706C : q.colour)); } out.accept(line(ChatFormatting.YELLOW, "shots").copy().append(t)); }
    }

    /** One module. */
    public static class ModItem extends Item {
        public final Exo.Mod mod; public ModItem(Properties p, Exo.Mod m) { super(p); mod = m; }
        @Override public InteractionResult use(Level l, Player p, InteractionHand hand) { if (!l.isClientSide()) Exos.put(p, p.getItemInHand(hand)); return InteractionResult.SUCCESS; }
        @Override public boolean overrideStackedOnOther(ItemStack held, Slot slot, ClickAction act, Player p) { return act == ClickAction.SECONDARY && slot.hasItem() && slot.allowModification(p) && Exos.fit(held, slot.getItem(), p, true) != null && done(slot, p); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { out.accept(line(ChatFormatting.GRAY, "mod_" + mod.key)); out.accept(mod.power ? line(ChatFormatting.GOLD, "needs_frame") : line(ChatFormatting.GREEN, "any_armour")); out.accept(line(ChatFormatting.DARK_GRAY, "mod_use")); }
    }
    /** Half a charge for the frame. */
    public static class CellItem extends Item {
        public CellItem(Properties p) { super(p); }
        @Override public InteractionResult use(Level l, Player p, InteractionHand hand) { if (!l.isClientSide()) Exos.put(p, p.getItemInHand(hand)); return InteractionResult.SUCCESS; }
        @Override public boolean overrideStackedOnOther(ItemStack held, Slot slot, ClickAction act, Player p) { return act == ClickAction.SECONDARY && slot.hasItem() && slot.allowModification(p) && Exos.fit(held, slot.getItem(), p, true) != null && done(slot, p); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { out.accept(line(ChatFormatting.GRAY, "cell")); }
    }
    /** A filled injector: held for a moment it goes into the own leg, used on somebody else into his; crouching it is loaded into the automatic one. */
    public static class ShotItem extends Item {
        public final Exo.Shot shot; public ShotItem(Properties p, Exo.Shot s) { super(p); shot = s; }
        @Override
        public InteractionResult use(Level l, Player p, InteractionHand hand) {
            if (p.isSecondaryUseActive() && Exo.of(p).has(Exo.Mod.AUTO)) { if (!l.isClientSide()) Exos.put(p, p.getItemInHand(hand)); return InteractionResult.SUCCESS; }
            p.startUsingItem(hand); return InteractionResult.CONSUME;
        }
        @Override public int getUseDuration(ItemStack s, LivingEntity who) { return 14; }
        @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.BOW; }
        @Override public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity who) { if (!l.isClientSide()) { Exos.inject(who, shot, who); spent(s, who); } return s; }
        @Override public InteractionResult interactLivingEntity(ItemStack s, Player p, LivingEntity to, InteractionHand hand) {
            if (!(to instanceof Player) && !(to instanceof com.monolith.f35b.entity.SoldierEntity) && !(to instanceof net.minecraft.world.entity.animal.Animal)) return InteractionResult.PASS;
            if (!p.level().isClientSide()) { Exos.inject(to, shot, p); spent(s, p); p.getCooldowns().addCooldown(s, 12); } return InteractionResult.SUCCESS;
        }
        private static void spent(ItemStack s, LivingEntity who) { if (who instanceof Player p && !p.hasInfiniteMaterials()) { s.shrink(1); ItemStack e = new ItemStack(Exos.EMPTY); if (!p.getInventory().add(e)) p.drop(e, false); } }
        @Override public boolean overrideStackedOnOther(ItemStack held, Slot slot, ClickAction act, Player p) { return act == ClickAction.SECONDARY && slot.hasItem() && slot.allowModification(p) && Exos.fit(held, slot.getItem(), p, true) != null && done(slot, p); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { out.accept(line(ChatFormatting.GRAY, "shot_" + shot.key)); out.accept(line(ChatFormatting.DARK_GRAY, "shot_use")); }
    }
}
