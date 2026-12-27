package com.monolith.world;

import com.monolith.world.core.Geo;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.WeakHashMap;

/** The peaceful towns: nobody is hurt there, nothing is blown up or set on fire, only the staff builds. And nobody builds past the edge of the world, where the land is only a picture of the other side. */
public final class Peace {
    private Peace() { }
    public static boolean guards(Level l) { return Conf.now.peace && l instanceof ServerLevel s && WorldMod.on(s); }
    /** Is this place inside a peaceful town? */
    public static boolean at(int x, int z) { Site s = Planet.get().layout.at(x, z); return s != null && s.peace; }
    public static boolean beyond(int x, int z) { return x >= Geo.HALF || x < -Geo.HALF || z >= Geo.HALF || z < -Geo.HALF; }
    static boolean staff(Player p) { return p instanceof ServerPlayer q && (q.isCreative() || q.level().getServer().isSingleplayerOwner(q.nameAndId()) || q.level().getServer().getPlayerList().isOp(q.nameAndId())); }
    private static final Map<Player, Long> TOLD = new WeakHashMap<>();
    private static void tell(Player p, String s) { long now = System.currentTimeMillis(); if (now - TOLD.getOrDefault(p, 0L) > 2500) { TOLD.put(p, now); p.displayClientMessage(Component.literal(s), true); } }

    static void init() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((who, src, amount) -> {
            if (!guards(who.level())) return true;
            Entity by = src.getEntity(); boolean safe = at(who.getBlockX(), who.getBlockZ());
            if (who instanceof Player) { if (safe && (by != null || src.is(DamageTypeTags.IS_EXPLOSION) || src.is(DamageTypeTags.IS_PROJECTILE) || src.is(DamageTypeTags.IS_FIRE))) return false; if (by != null && by != who && at(by.getBlockX(), by.getBlockZ())) return false; }
            else if (safe && by instanceof Player p && !staff(p)) { tell(p, "Мирная зона: здесь не воюют"); return false; }
            else if (safe && src.is(DamageTypeTags.IS_EXPLOSION)) return false;
            return true;
        });
        PlayerBlockBreakEvents.BEFORE.register((l, p, pos, state, be) -> {
            if (!guards(l) || staff(p)) return true;
            if (beyond(pos.getX(), pos.getZ())) { tell(p, "Край мира: здесь не строят, пройди дальше"); return false; }
            if (at(pos.getX(), pos.getZ())) { tell(p, "Мирная зона: здесь ничего не ломают"); return false; }
            return true;
        });
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> {
            if (!guards(l) || staff(p) || p.isSpectator()) return InteractionResult.PASS;
            var i = p.getItemInHand(hand).getItem(); if (!(i instanceof BlockItem || i instanceof BucketItem || i instanceof FlintAndSteelItem)) return InteractionResult.PASS;
            BlockPos at = hit.getBlockPos().relative(hit.getDirection());
            if (beyond(at.getX(), at.getZ())) { tell(p, "Край мира: здесь не строят, пройди дальше"); return InteractionResult.FAIL; }
            if (at(at.getX(), at.getZ()) && l.getBlockState(hit.getBlockPos()).getMenuProvider(l, hit.getBlockPos()) == null) { tell(p, "Мирная зона: здесь не строят"); return InteractionResult.FAIL; }
            return InteractionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            if (!guards(l) || staff(p) || !at(e.getBlockX(), e.getBlockZ())) return InteractionResult.PASS;
            tell(p, "Мирная зона: здесь не воюют"); return InteractionResult.FAIL;
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e instanceof Monster && guards(l) && at(e.getBlockX(), e.getBlockZ())) e.discard(); });
    }
}
