package com.monolith.f35b.item;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.Posts;
import com.monolith.f35b.entity.ShellEntity;
import net.minecraft.server.level.ServerLevel;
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

/** The anti-drone gun: a beam that takes away control and navigation. Hold it on a drone and it falls without going off. */
public class EwItem extends Item {
    public static final double RANGE = 170, CONE = Math.cos(Math.toRadians(11));

    public EwItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return LauncherItem.ownEyes.getAsBoolean() ? ItemUseAnimation.NONE : ItemUseAnimation.BOW; }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (!(level instanceof ServerLevel l)) return;
        beam(l, user, user.getEyePosition(), user.getLookAngle());
        if (left % 10 == 0) l.playSound(null, user.getX(), user.getY(), user.getZ(), MonolithF35B.SND_EW, SoundSource.PLAYERS, 0.5f, 1f);
    }

    public static boolean inBeam(Level l, Entity user, Vec3 eye, Vec3 dir, Entity e) {
        Vec3 d = e.position().subtract(eye);
        return d.length() < RANGE && d.normalize().dot(dir) > CONE && Posts.sees(l, user, eye, e.position());
    }

    /** One tick of radiation. */
    public static void beam(ServerLevel l, Entity user, Vec3 eye, Vec3 dir) {
        for (Entity e : l.getEntities(user, user.getBoundingBox().inflate(RANGE), e -> e instanceof DroneEntity || e instanceof ShellEntity)) {
            if (e instanceof DroneEntity d) { if (d.flying() && !d.dud && inBeam(l, user, eye, dir, e)) d.jam(user, 0.05 * (1.5 - e.distanceTo(user) / RANGE)); }
            else if (e instanceof ShellEntity s && s.guided() && s.vehicle() != user && e.distanceTo(user) < 80 && inBeam(l, user, eye, dir, e)) s.blind();
        }
    }
}
