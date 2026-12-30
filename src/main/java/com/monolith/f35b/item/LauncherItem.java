package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Posts;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.physics.V3;
import net.minecraft.nbt.CompoundTag;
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

/**
 * Javelin and Igla: hold to aim, wait for the lock, pull the trigger. The client finds the target, the server checks it, says whether it is one of his own and lets those in it know
 * that somebody has an eye on them. How well a thing is seen is in {@link Seeker}.
 */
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

    @Override public void appendHoverText(ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, java.util.function.Consumer<Component> out, net.minecraft.world.item.TooltipFlag f) {
        out.accept(Component.translatable("info.monolith_f35b." + (air ? "arm_air" : "arm_ground"), (int) range).withStyle(net.minecraft.ChatFormatting.YELLOW));
        out.accept(Component.translatable("info.monolith_f35b.arm_takes", new ItemStack(missile.get()).getHoverName()).withStyle(net.minecraft.ChatFormatting.GRAY));
        out.accept(Component.translatable("info.monolith_f35b.arm_keys", Component.keybind("key.use"), Component.keybind("key.attack")).withStyle(net.minecraft.ChatFormatting.GRAY));
        out.accept((air ? Component.translatable("info.monolith_f35b.arm_next", Component.keybind("key.monolith_f35b.vtol")) : Component.translatable("info.monolith_f35b.arm_ways", Component.keybind("key.swapOffhand"), Component.keybind("key.monolith_f35b.vtol"))).withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    // ------------------------------------------------------------------ whose it is, and who hears of it
    /** One of his own: he sits in it, somebody of his country or of an ally does, or it stands empty and belongs to one of them. */
    public static boolean friend(ServerPlayer p, Entity e) {
        boolean manned = false;
        for (Entity o : e.getIndirectPassengers()) { if (o instanceof Player q) { manned = true; if (com.monolith.f35b.war.War.friends(p.getUUID(), q.getUUID())) return true; } else if (o instanceof com.monolith.f35b.entity.SoldierEntity s) { manned = true; if (ours(p, s.side)) return true; } }
        if (e instanceof com.monolith.f35b.entity.DroneEntity d) return ours(p, d.side()); if (manned) return false;
        String key = com.monolith.f35b.garage.Keys.of(e).who(); java.util.UUID o = e.getAttached(com.monolith.f35b.suit.Livery.OWNER); if (!key.isEmpty()) return ours(p, "p:" + key); return o != null && com.monolith.f35b.war.War.friends(p.getUUID(), o);
    }
    private static boolean ours(ServerPlayer p, String side) { if (side == null || !side.startsWith("p:")) return false; try { return com.monolith.f35b.war.War.friends(p.getUUID(), java.util.UUID.fromString(side.substring(2))); } catch (IllegalArgumentException x) { return false; } }
    /** When the crew of a machine was last told of an eye on it. */
    private static final java.util.Map<Entity, Integer> WARNED = new java.util.WeakHashMap<>();
    /** Everybody aboard, and whoever flies it from afar, sees that it is being aimed at, with what and from where. @param state 1 it is taking hold, 2 it has it */
    public static void warn(ServerLevel l, Entity shooter, Entity e, boolean air, int state) {
        int now = l.getServer().getTickCount(); Integer was = WARNED.get(e); if (was != null && Math.abs(now - Math.abs(was)) < 8 && (was < 0) == (state > 1)) return; WARNED.put(e, state > 1 ? -now : now); CompoundTag t = new CompoundTag();
        t.putInt("k", air ? 0 : 1); t.putInt("s", state); t.putInt("x", shooter.blockPosition().getX()); t.putInt("y", shooter.blockPosition().getY()); t.putInt("z", shooter.blockPosition().getZ());
        for (Entity o : e.getIndirectPassengers()) if (o instanceof ServerPlayer q && q != shooter) com.monolith.f35b.os.OsServer.tell(q, "arm.aimed", t);
        if (e instanceof com.monolith.f35b.entity.Remote r && r.mission() != null && l.getServer().getPlayerList().getPlayer(r.mission().by) instanceof ServerPlayer q && q.getRootVehicle() != e) com.monolith.f35b.os.OsServer.tell(q, "arm.aimed", t);
    }
    /** From the one who aims. */
    public static void aim(ServerPlayer p, int target, int state) {
        if (!(p.getMainHandItem().getItem() instanceof LauncherItem k) || !p.isUsingItem() || !(p.level() instanceof ServerLevel l)) return; Entity e = l.getEntity(target); if (e == null || !k.suits(e) || e.distanceTo(p) > k.range * 1.1 + 20) return;
        if (state <= 0) { CompoundTag t = new CompoundTag(); t.putInt("id", target); t.putBoolean("f", friend(p, e)); t.putFloat("h", (float) com.monolith.f35b.suit.Hide.seen(e)); com.monolith.f35b.os.OsServer.tell(p, "arm.who", t); }
        else if (e.position().subtract(p.getEyePosition()).normalize().dot(p.getLookAngle()) > 0.85) warn(l, p, e, k.air, Math.min(2, state));
    }

    /** @param at where to hit when there is no target; only the Javelin accepts that  @param flat straight, not from above */
    public static void fire(ServerPlayer p, int target, Vec3 at, boolean flat) {
        ItemStack held = p.getMainHandItem();
        if (!(held.getItem() instanceof LauncherItem k) || !p.isUsingItem() || p.getCooldowns().isOnCooldown(held) || !(p.level() instanceof ServerLevel l)) return;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Entity e = target < 0 ? null : l.getEntity(target);
        if (e != null && (!k.suits(e) || e.distanceTo(p) > k.range * 1.1 + 20 || e.position().subtract(eye).normalize().dot(look) < 0.85 || !Posts.sees(l, p, eye, e.position().add(0, e.getBbHeight() * 0.45, 0)))) e = null;
        if (e != null && Seeker.at(l, eye, e, k.air, k.range, flat, com.monolith.f35b.suit.Hide.seen(e)).signal() < Seeker.LEAST * 0.5f) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.arm_slipped"), true); return; }
        if (e != null && !p.isShiftKeyDown() && friend(p, e)) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.arm_friend_shut").withStyle(net.minecraft.ChatFormatting.GREEN), true); return; }
        if (e == null && target >= 0) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.arm_slipped"), true); return; }                   // out of his sight on this side of the game
        if (e == null && (k.air || !Double.isFinite(at.x + at.y + at.z) || at.distanceTo(eye) > k.range + 20)) return;
        if (!p.hasInfiniteMaterials()) {
            if (count(p, k.missile.get()) == 0) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.arm_empty", new ItemStack(k.missile.get()).getHoverName()), true); return; }
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.is(k.missile.get())) { s.shrink(1); break; } }
        }
        V3 d = new V3(look.x, look.y, look.z), from = new V3(eye.x, eye.y, eye.z).add(d.mul(1.1)).add(new V3(-look.z, 0, look.x).norm().mul(0.2));
        ShellEntity s = k.air ? ShellEntity.sam(l, p, p, from, d.add(new V3(0, 0.06, 0)), e, ShellEntity.SAM) : ShellEntity.javelin(l, p, from, d, e, at, flat); s.tell(p);
        l.playSound(null, p.getX(), p.getY(), p.getZ(), MonolithF35B.SND_ATGM, SoundSource.PLAYERS, 1f, k.air ? 1.15f : 0.9f);
        p.getCooldowns().addCooldown(held, k.reload);
        p.stopUsingItem();
    }
}
