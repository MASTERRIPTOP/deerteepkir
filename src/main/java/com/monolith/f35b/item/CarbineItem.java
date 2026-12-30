package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a soldier holds in his hands: a prop, it has no trigger. The crates of older maps gave it out as if it were a gun, and players have carried it home.
 * In a player's pocket it turns into a gun that fires, with a full magazine; where the mod has no guns at all it stays what it is.
 */
public class CarbineItem extends Item {
    public CarbineItem(Properties p) { super(p); }

    @Override
    public void inventoryTick(ItemStack s, ServerLevel l, Entity e, EquipmentSlot at) {
        if (!(e instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        ItemStack gun = gun("ak12", 30); if (gun.isEmpty()) return;
        var pockets = p.getInventory();
        for (int i = 0; i < pockets.getContainerSize(); i++) if (pockets.getItem(i) == s) { pockets.setItem(i, gun); p.displayClientMessage(Component.translatable("hud.monolith_f35b.carbine_real"), true); return; }
    }

    /** A gun of the mod by its name, loaded; an empty stack where there is no such gun. */
    @SuppressWarnings("unchecked")
    public static ItemStack gun(String id, int rounds) {
        Item it = BuiltInRegistries.ITEM.getOptional(MonolithF35B.id(id)).orElse(null); var c = BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(MonolithF35B.id("gun_ammo")).orElse(null);
        if (it == null || c == null) return ItemStack.EMPTY;
        ItemStack s = new ItemStack(it); s.set((DataComponentType<Integer>) c, rounds); return s;
    }
}
