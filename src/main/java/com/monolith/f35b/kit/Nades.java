package com.monolith.f35b.kit;

import com.monolith.f35b.entity.GrenadeEntity;
import com.monolith.f35b.item.HandGrenadeItem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Hand grenades in the hand. The fuse burns from the moment the pin is out, four seconds: holding it a while and throwing late leaves the other side
 * no time to run, holding it too long ends in one's own hand. The longer the arm is drawn back, up to half a second, the further it goes; sneaking, it is
 * lobbed underhand, round a corner or through a door.
 */
public final class Nades {
    /** Ticks from the pin to the burst. */
    public static final int FUSE = 80;
    private record Held(long since, int kind, InteractionHand hand) { }
    private static final Map<UUID, Held> HELD = new HashMap<>();
    /** How many have left a hand, and how many went off in one: for whoever counts. */
    public static int thrown, inHand;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Nades::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> HELD.clear());
    }

    public static void pull(ServerPlayer p, InteractionHand hand, int kind) {
        if (HELD.containsKey(p.getUUID())) return;
        HELD.put(p.getUUID(), new Held(p.level().getGameTime(), kind, hand));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.5f, 1.9f);
    }
    /** Ticks its fuse has burnt in his hand, or -1. */
    public static int burning(ServerPlayer p) { Held h = HELD.get(p.getUUID()); return h == null ? -1 : (int) (p.level().getGameTime() - h.since); }

    private static void tick(MinecraftServer server) {
        if (HELD.isEmpty()) return;
        for (Iterator<Map.Entry<UUID, Held>> i = HELD.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<UUID, Held> e = i.next(); Held h = e.getValue(); ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) { i.remove(); continue; }
            ServerLevel l = (ServerLevel) p.level(); int age = (int) (l.getGameTime() - h.since);
            ItemStack st = p.getItemInHand(h.hand); boolean his = st.getItem() instanceof HandGrenadeItem g && g.kind == h.kind;
            if (p.isAlive() && his && p.isUsingItem() && p.getUsedItemHand() == h.hand && age < FUSE) continue;
            i.remove();
            // the pin is out whatever he does next: it leaves the hand that held it, or the pocket it went back into
            if (!p.hasInfiniteMaterials()) {
                if (his) st.shrink(1);
                else for (int k = 0; k < p.getInventory().getContainerSize(); k++) { ItemStack o = p.getInventory().getItem(k); if (o.getItem() instanceof HandGrenadeItem g && g.kind == h.kind) { o.shrink(1); break; } }
            }
            p.stopUsingItem();
            Vec3 look = p.getLookAngle(), eye = p.getEyePosition(), right = new Vec3(-look.z, 0, look.x).normalize();
            if (age >= FUSE) {                                                   // held too long
                inHand++; GrenadeEntity.toss(l, p, eye.add(look.scale(0.35)).add(0, -0.2, 0), Vec3.ZERO, h.kind, 1);
                continue;
            }
            boolean thrownByHand = p.isAlive() && his;
            // a full swing of the arm sends it some thirty blocks at the best angle, a flick of the wrist ten
            double power = !thrownByHand ? 0.08 : p.isShiftKeyDown() ? 0.36 : 0.5 + 0.35 * Math.min(1, age / 10.0);
            Vec3 v = look.scale(power).add(0, thrownByHand ? 0.10 : 0, 0).add(p.getDeltaMovement().multiply(0.6, 0, 0.6));
            Vec3 from = eye.add(look.scale(0.45)).add(right.scale(h.hand == InteractionHand.MAIN_HAND ? 0.22 : -0.22)).add(0, -0.12, 0);
            var wall = l.clip(new net.minecraft.world.level.ClipContext(eye, from, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            if (wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS) from = eye.add(wall.getLocation().subtract(eye).scale(0.6));       // nose to a wall: it leaves the hand on this side of it
            GrenadeEntity.toss(l, p, from, v, h.kind, Math.max(1, FUSE - age));
            thrown++;
            if (thrownByHand) { p.swing(h.hand, true); l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.6f, 0.7f); }
        }
    }

    private Nades() { }
}
