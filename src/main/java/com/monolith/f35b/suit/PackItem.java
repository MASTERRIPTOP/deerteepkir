package com.monolith.f35b.suit;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A soldier's pack. Carried anywhere in the inventory it hangs on the back, taken in the hand it is in the hand, thrown away it lies on the ground; the things inside travel with the item. */
public class PackItem extends Item {
    public final String nation;
    /** Rows of nine. */
    public final int rows;
    public PackItem(Properties p, String n, int rows) { super(p); nation = n; this.rows = rows; }

    /** The first pack somebody carries, the one in the off hand last. */
    public static ItemStack carried(Player p) {
        Inventory v = p.getInventory();
        for (int i = 0; i < v.getContainerSize(); i++) if (v.getItem(i).getItem() instanceof PackItem) return v.getItem(i);
        return ItemStack.EMPTY;
    }
    /** The one that hangs on his back: the first that he carries and does not hold in his hands. */
    public static ItemStack worn(Player p) {
        Inventory v = p.getInventory(); ItemStack held = p.getMainHandItem(), off = p.getOffhandItem();
        for (int i = 0; i < v.getContainerSize(); i++) { ItemStack s = v.getItem(i); if (s.getItem() instanceof PackItem && s != held && s != off) return s; }
        return ItemStack.EMPTY;
    }
    /** What is seen on his back, or null. */
    public static String seen(Player p) { return worn(p).getItem() instanceof PackItem i ? i.nation : null; }
    private static boolean holds(Player p, ItemStack s) {
        Inventory v = p.getInventory();
        for (int i = 0; i < v.getContainerSize(); i++) if (v.getItem(i) == s) return true;
        return false;
    }

    public static void open(Player p, ItemStack s) {
        if (!(s.getItem() instanceof PackItem i) || p.level().isClientSide() || !p.isAlive() || p.isSpectator()) return;
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new Menu(id, inv, new Bag(s, i.rows), i.rows), s.getHoverName()));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, .8f, .9f);
    }

    /** Whatever changes inside is written to the item at once, so nothing can be lost or doubled when the window closes in an unusual way. */
    private static final class Bag extends SimpleContainer {
        private final ItemStack pack; private final boolean ready;
        Bag(ItemStack s, int rows) { super(rows * 9); pack = s; s.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(getItems()); ready = true; }
        @Override public void setChanged() { super.setChanged(); if (ready) pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems())); }
        @Override public boolean stillValid(Player p) { return p.isAlive() && holds(p, pack); }
    }
    private static MenuType<ChestMenu> type(int rows) { return rows == 3 ? MenuType.GENERIC_9x3 : rows == 4 ? MenuType.GENERIC_9x4 : rows == 5 ? MenuType.GENERIC_9x5 : MenuType.GENERIC_9x6; }
    private static final class Menu extends ChestMenu {
        Menu(int id, Inventory inv, Bag bag, int rows) { super(type(rows), id, inv, bag, rows); }
        /** No box and no pack goes into a pack; a pack stays where it is while one is open. */
        @Override protected Slot addSlot(Slot s) {
            if (s.container instanceof Bag) return super.addSlot(new Slot(s.container, s.getContainerSlot(), s.x, s.y) { @Override public boolean mayPlace(ItemStack i) { return i.getItem().canFitInsideContainerItems(); } });
            return super.addSlot(new Slot(s.container, s.getContainerSlot(), s.x, s.y) { @Override public boolean mayPickup(Player p) { return !(getItem().getItem() instanceof PackItem); } });
        }
    }

    @Override public InteractionResult use(Level l, Player p, InteractionHand hand) { open(p, p.getItemInHand(hand)); return InteractionResult.SUCCESS; }
    @Override public boolean canFitInsideContainerItems() { return false; }
    /** Left on the ground it stays twice as long as other things: a man's whole belongings are in it. */
    public static void lies(ItemEntity e) { if (e.getItem().getItem() instanceof PackItem && e.getAge() >= 0 && e.getAge() < 20) e.setExtendedLifetime(); }
    /** Burnt or blown up on the ground: what was inside falls out. */
    @Override public void onDestroyed(ItemEntity e) {
        ItemContainerContents c = e.getItem().set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        if (c != null) ItemUtils.onContainerDestroyed(e, c.nonEmptyItemsCopy());
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        out.accept(Component.translatable("info.monolith_f35b.suit_nation_" + nation).withStyle(ChatFormatting.AQUA));
        out.accept(Component.translatable("info.monolith_f35b.pack_room", rows * 9).withStyle(ChatFormatting.YELLOW));
        out.accept(Component.translatable("info.monolith_f35b.pack_use", Component.keybind("key.monolith_f35b.pack")).withStyle(ChatFormatting.GRAY));
    }
}
