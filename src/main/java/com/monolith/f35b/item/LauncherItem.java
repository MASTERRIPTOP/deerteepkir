package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Posts;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.physics.V3;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** Javelin and Igla: hold to aim, wait for the lock, pull the trigger. The client finds the target, the server checks it. */
public class LauncherItem extends Item {
    /** In the first person the vanilla bow pose would twist the weapon; set by the client. */
    public static java.util.function.BooleanSupplier ownEyes = () -> false;
    public final boolean air;
    public final double range;
    private final int reload;
    public final Supplier<Item> missile;

    public LauncherItem(Properties p, boolean air, double range, int reload, Supplier<Item> missile) { super(p); this.air = air; this.range = range; this.reload = reload; this.missile = missile; }

    public boolean suits(Entity e) { return e.isAlive() && (air ? Sides.air(e) : Sides.armour(e)); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ownEyes.getAsBoolean() ? ItemUseAnimation.NONE : ItemUseAnimation.BOW; }

    public static int count(Player p, Item what) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(what)) n += p.getInventory().getItem(i).getCount();
        return n;
    }

    /** @param at where to hit when there is no target; only the Javelin accepts that */
    public static void fire(ServerPlayer p, int target, Vec3 at) {
        ItemStack held = p.getMainHandItem();
        if (!(held.getItem() instanceof LauncherItem k) || !p.isUsingItem() || p.getCooldowns().isOnCooldown(held) || !(p.level() instanceof ServerLevel l)) return;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Entity e = target < 0 ? null : l.getEntity(target);
        if (e != null && (!k.suits(e) || e.distanceTo(p) > k.range + 20 || e.position().subtract(eye).normalize().dot(look) < 0.85 || !Posts.sees(l, p, eye, e.position().add(0, e.getBbHeight() * 0.45, 0)))) e = null;
        if (e == null && (k.air || !Double.isFinite(at.x + at.y + at.z) || at.distanceTo(eye) > k.range + 20)) return;
        if (!p.hasInfiniteMaterials()) {
            if (count(p, k.missile.get()) == 0) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.arm_empty", new ItemStack(k.missile.get()).getHoverName()), true); return; }
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.is(k.missile.get())) { s.shrink(1); break; } }
        }
        V3 d = new V3(look.x, look.y, look.z), from = new V3(eye.x, eye.y, eye.z).add(d.mul(1.1)).add(new V3(-look.z, 0, look.x).norm().mul(0.2));
        if (k.air) ShellEntity.sam(l, p, p, from, d.add(new V3(0, 0.06, 0)), e); else ShellEntity.javelin(l, p, from, d, e, at);
        l.playSound(null, p.getX(), p.getY(), p.getZ(), MonolithF35B.SND_ATGM, SoundSource.PLAYERS, 1f, k.air ? 1.15f : 0.9f);
        p.getCooldowns().addCooldown(held, k.reload);
        p.stopUsingItem();
    }
}
