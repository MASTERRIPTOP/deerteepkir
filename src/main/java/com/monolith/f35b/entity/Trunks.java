package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.act.Captive;
import com.monolith.f35b.garage.Keys;
import com.monolith.f35b.life.DragEntity;
import com.monolith.f35b.life.Life;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What the machines carry along: the boot of a car, and the box that everything else has on it for the crew's belongings. The buttons beside its window,
 * so that nobody has to drag every single thing across a small screen, and the man who lies down in a boot or is laid there.
 */
public final class Trunks {
    /** What the buttons ask for. */
    public static final int ALL_IN = 0, ALL_OUT = 1, SORT = 2, HIDE = 3, PULL = 4, /* from inside, out of one's own pockets */ OPEN = 5;
    /** What the window is told: a car, a man can lie in there, somebody does. */
    public static final int CAR = 1, ROOM = 2, MAN = 4;
    /** How many things are shown lying there. */
    public static final int SHOWN = 8;

    private Trunks() { }

    /** A box of a machine. It closes for whoever goes away from it. */
    public static class Box extends SimpleContainer {
        public final Heavy h;
        public Box(Heavy h, int n) { super(n); this.h = h; }
        @Override public boolean stillValid(Player p) { Entity e = h.self(); return !e.isRemoved() && (p.getVehicle() == e || e.getBoundingBox().inflate(6).contains(p.position())); }
    }

    /** Has a box: whatever carries a crew. */
    /** He lies in a boot: a hand or a fist from outside meets the car and never him. */
    public static boolean hidden(Entity e) { return e != null && e.getVehicle() instanceof PickupEntity t && t.stowed() == e; }
    public static boolean has(Heavy h) { return h instanceof PickupEntity t ? t.spec.trunk > 0 : h instanceof TankEntity || h instanceof RigEntity || h instanceof TruckEntity || h instanceof HeliEntity || h instanceof AircraftEntity || h instanceof ShipEntity || h instanceof LunEntity; }
    /** Shift and a hand on it mean something else: the squad is sent out or called back. Its box is opened from inside. */
    public static boolean orders(Heavy h) { return h instanceof BradleyEntity || h instanceof HeliEntity t && t.spec().troops > 0; }
    /** The large ones take twice as much. */
    static int size(Heavy h) { return h instanceof ShipEntity || h instanceof LunEntity || h instanceof Holder ? 54 : 27; }

    public static void open(ServerPlayer p, Heavy h) {
        Entity e = h.self();
        if (!has(h) || !e.isAlive() || Captive.held(p) || Life.down(p)) return;
        if (!Keys.open(p, e)) { Keys.refuse(p, e); return; }
        tell(p, h);
        if (h instanceof PickupEntity t) { t.openTrunk(p); return; }
        SimpleContainer c = h.solid().locker();
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> c.getContainerSize() > 27 ? ChestMenu.sixRows(id, inv, c) : ChestMenu.threeRows(id, inv, c), Component.translatable("hud.monolith_f35b.locker", e.getName())));
        e.playSound(MonolithF35B.SND_CAR_DOOR, 0.5f, 0.9f);
    }
    static void tell(ServerPlayer p, Heavy h) {
        int what = 0;
        if (h instanceof PickupEntity t) what = CAR | (t.berth() && p.getVehicle() != t ? ROOM : 0) | (t.stowed() != null && t.stowed() != p ? MAN : 0);
        ServerPlayNetworking.send(p, new Window(h.self().getId(), what));
    }

    // ------------------------------------------------------------------ the buttons
    static void act(ServerPlayer p, int what) {
        if (Captive.held(p) || Life.down(p)) return;
        if (what == OPEN) { if (p.getVehicle() instanceof Heavy h && !(h instanceof PickupEntity t && t.stowed(p))) open(p, h); return; }
        if (!(p.containerMenu instanceof ChestMenu m) || !(m.getContainer() instanceof Box b) || !b.stillValid(p)) return;
        Inventory own = p.getInventory();
        switch (what) {
            case ALL_IN -> { for (int i = 9; i < 36; i++) { ItemStack s = own.getItem(i); if (!s.isEmpty()) own.setItem(i, b.addItem(s)); } sound(b, 0.8f); }          // what he holds at the ready stays with him
            case ALL_OUT -> {
                for (int i = 0; i < b.getContainerSize(); i++) {
                    ItemStack s = b.getItem(i).copy();
                    while (!s.isEmpty() && (own.getFreeSlot() >= 0 || own.getSlotWithRemainingSpace(s) >= 0)) { int n = s.getCount(); own.add(s); if (s.getCount() == n) break; }
                    b.setItem(i, s);
                }
                sound(b, 1.1f);
            }
            case SORT -> { sort(b); sound(b, 1.4f); }
            case HIDE -> { if (b.h instanceof PickupEntity t && p.getVehicle() != t) { if (t.berth()) { p.closeContainer(); if (p.isPassenger()) p.stopRiding(); if (t.stow(p)) p.displayClientMessage(Component.translatable("hud.monolith_f35b.boot_in"), true); } else p.displayClientMessage(Component.translatable("hud.monolith_f35b.boot_full"), true); } }
            case PULL -> { if (b.h instanceof PickupEntity t && t.stowed() instanceof Entity o && o != p) { p.closeContainer(); if (o instanceof ServerPlayer q && Captive.bound(q) && !p.isPassenger()) { Captive.pull(p, q); break; } o.stopRiding(); if (o instanceof ServerPlayer q) q.displayClientMessage(Component.translatable("hud.monolith_f35b.boot_pulled", p.getDisplayName()), true); } }
            default -> { }
        }
        m.broadcastChanges();
    }
    private static void sound(Box b, float pitch) { b.h.self().playSound(SoundEvents.BUNDLE_INSERT, 0.8f, pitch); }
    /** Alike to alike, full stacks first; in the order of the creative inventory. */
    public static void sort(SimpleContainer b) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < b.getContainerSize(); i++) {
            ItemStack s = b.getItem(i).copy();
            for (ItemStack o : l) { if (s.isEmpty()) break; if (!ItemStack.isSameItemSameComponents(o, s)) continue; int n = Math.min(s.getCount(), o.getMaxStackSize() - o.getCount()); if (n > 0) { o.grow(n); s.shrink(n); } }
            if (!s.isEmpty()) l.add(s);
        }
        l.sort(Comparator.<ItemStack>comparingInt(s -> BuiltInRegistries.ITEM.getId(s.getItem())).thenComparing(s -> -s.getCount()));
        for (int i = 0; i < b.getContainerSize(); i++) b.setItem(i, i < l.size() ? l.get(i) : ItemStack.EMPTY);
    }

    // ------------------------------------------------------------------ what lies there
    /** The first eight kinds of things, alike ones together. What is inside of a thing nobody is told: he sees a box, no more. */
    static ItemStack[] shown(SimpleContainer c) {
        ItemStack[] o = new ItemStack[SHOWN]; int n = 0;
        next:
        for (int i = 0; i < c.getContainerSize() && n < SHOWN; i++) {
            ItemStack s = c.getItem(i); if (s.isEmpty()) continue;
            for (int k = 0; k < n; k++) if (o[k].is(s.getItem())) { o[k].setCount(Math.min(o[k].getMaxStackSize(), o[k].getCount() + s.getCount())); continue next; }
            ItemStack q = s.copy();
            q.remove(DataComponents.CONTAINER); q.remove(DataComponents.BUNDLE_CONTENTS); q.remove(DataComponents.BLOCK_ENTITY_DATA); q.remove(DataComponents.WRITTEN_BOOK_CONTENT); q.remove(DataComponents.WRITABLE_BOOK_CONTENT); q.remove(DataComponents.CUSTOM_NAME); q.remove(DataComponents.LORE);
            o[n++] = q;
        }
        for (; n < SHOWN; n++) o[n] = ItemStack.EMPTY;
        return o;
    }

    /** The hand on a boot: the captive he leads is laid in, or the lid goes up. */
    static void hand(ServerPlayer p, PickupEntity t) {
        if (Captive.held(p)) return;
        ServerPlayer o = Captive.led(p);
        if (o == null) { open(p, t); return; }
        if (!t.berth()) { p.displayClientMessage(Component.translatable(t.stowed() != null ? "hud.monolith_f35b.boot_full" : "hud.monolith_f35b.boot_none"), true); return; }
        DragEntity.free(o);
        if (t.stow(o)) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.boot_laid", o.getGameProfile().name()), true); o.displayClientMessage(Component.translatable("captive.monolith_f35b.boot"), true); }
    }

    // ------------------------------------------------------------------ the wire
    public record Press(int what) implements CustomPacketPayload {
        public static final Type<Press> TYPE = new Type<>(MonolithF35B.id("trunk_press"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Press> CODEC = StreamCodec.of((b, p) -> b.writeByte(p.what), b -> new Press(b.readByte()));
        @Override public Type<Press> type() { return TYPE; }
    }
    public record Window(int id, int what) implements CustomPacketPayload {
        public static final Type<Window> TYPE = new Type<>(MonolithF35B.id("trunk_window"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Window> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeByte(p.what); }, b -> new Window(b.readVarInt(), b.readByte()));
        @Override public Type<Window> type() { return TYPE; }
    }
    public static void init() {
        PayloadTypeRegistry.playC2S().register(Press.TYPE, Press.CODEC);
        PayloadTypeRegistry.playS2C().register(Window.TYPE, Window.CODEC);
        com.monolith.f35b.net.Hands.on(Press.TYPE, (p, ctx) -> act(ctx.player(), p.what()));
    }
}
