package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.GrenadeEntity;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * RG-6 "Bulldog": six 40 mm grenades in a revolving cylinder. The use key brings it to the shoulder, the attack key fires,
 * one grenade for every pull. The cylinder is loaded from the front, one chamber at a time, with whatever kind is asked for.
 * What sits in which chamber travels with the item: three bits a chamber, then the chamber that is under the hammer.
 * The fifth kind of grenade does not burst: it sticks to what it hits and waits for the {@link DetonatorItem}.
 */
public class BulldogItem extends Item {
    public static final DataComponentType<Integer> DRUM = DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();
    public static final int CHAMBERS = 6, COOL = 9, LOAD = 11;
    /** Metres a second at the muzzle, as blocks a tick. */
    public static final double SPEED = 76.0 / 20;

    public BulldogItem(Properties p) { super(p); }

    public static int drum(ItemStack s) { Integer d = s.get(DRUM); return d == null ? 0 : d; }
    public static int at(int drum, int chamber) { return drum >> 3 * chamber & 7; }
    public static int cur(int drum) { return (drum >> 18 & 7) % CHAMBERS; }
    public static int with(int drum, int chamber, int kind) { return drum & ~(7 << 3 * chamber) | kind << 3 * chamber; }
    public static int turnedTo(int drum, int chamber) { return drum & 0x3FFFF | chamber % CHAMBERS << 18; }
    public static int loaded(int drum) { int n = 0; for (int i = 0; i < CHAMBERS; i++) if (at(drum, i) != 0) n++; return n; }
    /** The chamber that fires next: the one under the hammer, or the first loaded one after it. -1 if the cylinder is empty. */
    public static int next(int drum) { for (int k = 0, c = cur(drum); k < CHAMBERS; k++) if (at(drum, (c + k) % CHAMBERS) != 0) return (c + k) % CHAMBERS; return -1; }
    /** The chamber a grenade goes into next: the first empty one, counted from the hammer. -1 if it is full. */
    public static int free(int drum) { for (int k = 0, c = cur(drum); k < CHAMBERS; k++) if (at(drum, (c + k) % CHAMBERS) == 0) return (c + k) % CHAMBERS; return -1; }
    public static Item round(int kind) { return kind >= 1 && kind <= GrenadeEntity.KINDS ? MonolithF35B.VOG[kind - 1] : null; }
    public static int kind(ItemStack s) { for (int k = 1; k <= GrenadeEntity.KINDS; k++) if (s.is(MonolithF35B.VOG[k - 1])) return k; return 0; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        // the button for the sticky grenades is in the other hand: sneaking, the use key presses it instead of bringing the launcher up
        if (DetonatorItem.asked(player, hand)) { if (player instanceof ServerPlayer p) DetonatorItem.press(p, player.getOffhandItem(), false); return InteractionResult.SUCCESS; }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return LauncherItem.ownEyes.getAsBoolean() ? ItemUseAnimation.NONE : ItemUseAnimation.BOW; }
    /** The cylinder turning is not a new item in the hand. */
    @Override public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) { return false; }

    /** The trigger was pulled. */
    public static void fire(ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (!(held.getItem() instanceof BulldogItem) || p.isSpectator() || p.isPassenger() || p.getCooldowns().isOnCooldown(held) || !(p.level() instanceof ServerLevel l)) return;
        int d = drum(held), c = next(d);
        if (c < 0) {
            l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), MonolithF35B.SND_BULLDOG_LOAD, SoundSource.PLAYERS, 0.5f, 1.7f);
            p.displayClientMessage(Component.translatable("hud.monolith_f35b.bulldog_empty"), true);
            p.getCooldowns().addCooldown(held, 6);
            return;
        }
        int kind = at(d, c);
        held.set(DRUM, turnedTo(with(d, c, 0), c + 1));
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), right = new Vec3(-look.z, 0, look.x).normalize();
        boolean aimed = p.isUsingItem();
        Vec3 from = eye.add(look.scale(0.9)).add(right.scale(aimed ? 0.05 : 0.22)).add(0, aimed ? -0.06 : -0.16, 0);
        // from the hip it throws a little wider
        double wide = aimed ? 0.003 : 0.012;
        Vec3 dir = look.add(p.getRandom().nextGaussian() * wide, p.getRandom().nextGaussian() * wide, p.getRandom().nextGaussian() * wide).normalize();
        GrenadeEntity.launch(l, p, from, dir.scale(SPEED).add(p.getKnownMovement().scale(0.6)), kind);
        l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), MonolithF35B.SND_BULLDOG_SHOT, SoundSource.PLAYERS, 1f, 0.96f + p.getRandom().nextFloat() * 0.08f);
        p.getCooldowns().addCooldown(held, COOL);
    }

    /** One grenade into the first empty chamber: of the kind asked for, or of any kind there is. kind -1 empties the cylinder into the pockets. */
    public static void load(ServerPlayer p, int kind) {
        ItemStack held = p.getMainHandItem();
        if (!(held.getItem() instanceof BulldogItem) || p.isSpectator() || p.getCooldowns().isOnCooldown(held) || !(p.level() instanceof ServerLevel l)) return;
        int d = drum(held);
        if (kind < 0) {
            if (loaded(d) == 0) return;
            for (int i = 0; i < CHAMBERS; i++) { Item r = round(at(d, i)); if (r != null && !p.hasInfiniteMaterials() && !p.getInventory().add(new ItemStack(r))) p.drop(new ItemStack(r), false); }
            held.set(DRUM, turnedTo(0, cur(d)));
            l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), MonolithF35B.SND_BULLDOG_LOAD, SoundSource.PLAYERS, 0.8f, 0.8f);
            p.getCooldowns().addCooldown(held, LOAD);
            return;
        }
        int c = free(d);
        if (c < 0) return;
        int k = 0;
        if (p.hasInfiniteMaterials()) k = kind >= 1 && kind <= GrenadeEntity.KINDS ? kind : GrenadeEntity.FRAG;
        else {
            int slot = -1;
            for (int pass = 0; pass < 2 && slot < 0; pass++)
                for (int i = 0; i < p.getInventory().getContainerSize() && slot < 0; i++) { int q = kind(p.getInventory().getItem(i)); if (q != 0 && (pass == 1 || q == kind)) slot = i; }
            if (slot < 0) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.bulldog_none"), true); return; }
            k = kind(p.getInventory().getItem(slot));
            p.getInventory().getItem(slot).shrink(1);
        }
        held.set(DRUM, with(d, c, k));
        l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), MonolithF35B.SND_BULLDOG_LOAD, SoundSource.PLAYERS, 0.8f, 1f + 0.04f * loaded(d));
        p.getCooldowns().addCooldown(held, LOAD - 2);
    }
}
